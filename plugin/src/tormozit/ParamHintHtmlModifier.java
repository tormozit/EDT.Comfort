// ParamHintHtmlModifier.java
package tormozit;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.TextUtilities;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.link.LinkedModeModel;
import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.browser.BrowserFunction;
import org.eclipse.swt.browser.ProgressEvent;
import org.eclipse.swt.browser.ProgressListener;
import org.eclipse.swt.custom.CaretEvent;
import org.eclipse.swt.custom.CaretListener;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Monitor;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.framework.Bundle;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.ILeafNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.IURIEditorOpener;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal;
import org.eclipse.xtext.util.Pair;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.scoping.IScopeProvider;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMockMethod;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.ui.util.OpenHelper;
import com.e1c.g5.dt.core.api.naming.INamingService;
import com.e1c.g5.dt.core.api.platform.BmOperationContext;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils;
import com._1c.g5.v8.dt.bsl.model.BooleanLiteral;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DateLiteral;
import com._1c.g5.v8.dt.bsl.model.DeclareStatement;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.EmptyExpression;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.ProposalElement;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.NullLiteral;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.UndefinedLiteral;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.mcore.Ctor;
import com._1c.g5.v8.dt.mcore.DuallyNamedElement;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.FakeCtor;
import com._1c.g5.v8.dt.mcore.FakeParameter;
import com._1c.g5.v8.dt.mcore.Method;
import com._1c.g5.v8.dt.mcore.ParamSet;
import com._1c.g5.v8.dt.mcore.Parameter;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNodeId;
import com._1c.g5.v8.dt.platform.version.Version;

/**
 * Подсказка параметров метода (CTRL+SHIFT+Space / LinkedMode):
 * заголовок {@code Владелец : Метод : Типы<br>(…)}; строка типа
 * {@code Вх.|Вых. - типы [=default] - описание}; выбор сигнатуры
 * по числу фактических аргументов и пересечению типов.
 */
public final class ParamHintHtmlModifier
{
    private static final String CREATE_VARIABLE_LABEL = "Создать через переменную";
    private static final String CONSTRUCTOR_VARIABLE_ACTION = "constructorVariable:"; //$NON-NLS-1$
    private static final String HEADING_CLASS = "contentassist-heading-content"; //$NON-NLS-1$
    /** Маркер окрашенной части заголовка до списка параметров. */
    private static final String HEADING_PREFIX_CLASS = "comfort-heading-prefix"; //$NON-NLS-1$
    private static final String OVERFLOW_STYLE_ID = "comfort-param-hint-overflow"; //$NON-NLS-1$
    /** Оформление кликабельных имён параметров без изменения их обычного вида. */
    private static final String PARAM_LINK_STYLE_ID = "comfort-param-hint-links"; //$NON-NLS-1$
    private static final String PARAM_LINK_CLASS = "comfort-param-link"; //$NON-NLS-1$
    private static final String PARAM_ENTRY_CLASS = "comfort-param-entry"; //$NON-NLS-1$
    private static final String PARAM_MENU_CLASS = "comfort-param-menu"; //$NON-NLS-1$
    private static final String PARAM_MENU_ITEM_CLASS = "comfort-param-menu-item"; //$NON-NLS-1$
    /** Фиолетовый цвет текста параметра с пустым фактическим аргументом (фон слишком броский). */
    private static final String PARAM_EMPTY_ACTUAL_CLASS = "comfort-param-empty-actual"; //$NON-NLS-1$
    private static final String PARAM_BROWSER_FUNCTION_NAME = "comfortParamAction"; //$NON-NLS-1$
    private static final int PARAM_MENU_TEXT_MAX_LENGTH = 50;
    /** Границы перестраиваемого списка: содержимое меню тоже может содержать ')'. */
    private static final String PARAM_LIST_START_MARK = "<!--comfort-param-list-start-->"; //$NON-NLS-1$
    private static final String PARAM_LIST_END_MARK = "<!--comfort-param-list-end-->"; //$NON-NLS-1$
    /** BrowserFunction действий параметра (одна на Browser). */
    private static final String PARAM_BROWSER_FUNCTION_MARK =
        "tormozit.paramHintBrowserFunction"; //$NON-NLS-1$
    /** Наш LocationListener вместо закрывающего {@code CustomLocationListener} EDT. */
    private static final String PARAM_LINK_LOCATION_MARK =
        "tormozit.paramHintLinkLocationListener"; //$NON-NLS-1$
    /** Доля цвета текста в приглушённом цвете заголовка (остальное — фон). */
    private static final double HEADING_PREFIX_TEXT_WEIGHT = 0.55;
    /** Макс. число типов возврата в заголовке (через запятую); дальше — "...". */
    private static final int MAX_HEADING_RETURN_TYPE_ELEMENTS = 10;
    private static final String TYPE_CLASS = "contentassist-type"; //$NON-NLS-1$
    private static final String DESC_CLASS = "contentassist-description"; //$NON-NLS-1$
    private static final String COMFORT_META_MARKER = "comfort-param-meta"; //$NON-NLS-1$
    private static final String PARAM_DIRECTION_LINK_OPEN = "<span class=\"comfort-param-direction\">"; //$NON-NLS-1$
    private static final java.util.regex.Pattern CONTENT_PARAM_INDEX =
        java.util.regex.Pattern.compile(" data-comfort-param-index=[\"'](-?\\d+)[\"']"); //$NON-NLS-1$
    private static final java.util.regex.Pattern CONSTRUCTOR_PARAMETER_INDEX =
        java.util.regex.Pattern.compile(" " + MetadataTypeMenu.CONSTRUCTOR_PARAMETER_ATTRIBUTE + "=[\"']\\d+[\"']"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final String INVOCATION_PARAMETERS_HOVER_COMMAND =
        "com._1c.g5.v8.dt.bsl.ui.hover.InvocationParametersHover"; //$NON-NLS-1$
    private static final String PARAMETERS_HOVER_CLASS =
        "com._1c.g5.v8.dt.bsl.ui.contentassist.ParametersHoverInfoControl"; //$NON-NLS-1$
    private static final String BSL_SELECTION_LISTENER_CLASS =
        "com._1c.g5.v8.dt.bsl.ui.contentassist.BslSelectionChangedListener"; //$NON-NLS-1$
    /** Только для Find-miss fallback (unwrap), общий resolve не меняем. */
    private static final String PARAM_HOVER_HANDLER_CLASS =
        "com._1c.g5.v8.dt.bsl.ui.contentassist.InvocationParametersHoverHandler"; //$NON-NLS-1$
    /** Маркер ProgressListener только для Find-miss browser. */
    private static final String FIND_MISS_COMFORT_PROGRESS =
        "tormozit.findMissComfortProgress"; //$NON-NLS-1$
    /** Маркер ProgressListener основного SWT.Show фильтра (один на browser). */
    private static final String SHOW_COMFORT_PROGRESS =
        "tormozit.paramHintShowProgress"; //$NON-NLS-1$
    private static final int SIZE_TOLERANCE_PX = 24;
    /** Настройки EDT, где живёт сохранённый размер окна подсказки. */
    private static final String HOVER_BOUNDS_SECTION =
        "PARAMETERS_HOVER_INFO_CONTROL_SETTINGS"; //$NON-NLS-1$
    private static final String HOVER_BOUNDS_WIDTH = "CONTROL_WIDTH"; //$NON-NLS-1$
    private static final String HOVER_BOUNDS_HEIGHT = "CONTROL_HEIGHT"; //$NON-NLS-1$
    /** Размер окна подсказки, когда посчитать по шрифту ещё нечем (до первого показа). */
    private static final Point HOVER_FALLBACK_SIZE = new Point(360, 105);
    private static final String SAVED_BOUNDS_CLOSE_MARK =
        "tormozit.paramHintSavedBoundsClose"; //$NON-NLS-1$
    /** Маркер кнопки закрытия на нижней панели ParametersHoverInfoControl. */
    private static final String CLOSE_TOOLBAR_MARK = "tormozit.paramHintClose"; //$NON-NLS-1$
    private static final String PARAM_HINT_OWNER_KEY = "tormozit.paramHintOwner"; //$NON-NLS-1$
    /** Автовыбор сигнатуры: только при открытии (не на каждый Progress). */
    private static final int SIG_PICK_STRONG_SCORE = 10;
    private static final String SIG_PICK_DONE_MARK = "tormozit.sigPickDone"; //$NON-NLS-1$
    /** Показанная сигнатура ({@link ShownSignature}) — вернуть после штатного сброса на 0. */
    private static final String SHOWN_SIGNATURE_MARK = "tormozit.paramHintShownSignature"; //$NON-NLS-1$
    /** Ключи {@code Новый Структура("а,б", …)} ({@link StructureKeysOfHint}) — на время сломанного AST. */
    private static final String STRUCTURE_KEYS_MARK = "tormozit.paramHintStructureKeys"; //$NON-NLS-1$
    /** Уже патчили HTML этого browser — не трогать до смены документа EDT. */
    private static final String HTML_PATCHED_MARK = "tormozit.paramHintHtmlPatched"; //$NON-NLS-1$
    private static final String CONSTRUCTOR_PAGE_MARK = "tormozit.paramHintConstructorPage"; //$NON-NLS-1$
    /** CaretListener на редакторе, пока открыт этот Browser подсказки. */
    private static final String CURRENT_PARAM_CARET_MARK = "tormozit.paramHintCaretSync"; //$NON-NLS-1$
    /** Точный слот после изменения документа, рассчитанный по ParameterInfo EDT. */
    private static final String PENDING_PARAM_INDEX_MARK = "tormozit.paramHintPendingIndex"; //$NON-NLS-1$
    /** Точный слот для ближайшей перегенерации HTML через showPage. */
    private static final String CURRENT_PARAM_INDEX_MARK = "tormozit.paramHintCurrentIndex"; //$NON-NLS-1$
    /** Пачка setText за короткий интервал: стоп цикла Progress → modify. */
    private static final String MODIFY_BURST_MARK = "tormozit.paramHintModifyBurst"; //$NON-NLS-1$
    private static final AtomicBoolean sigPickOnOpenPending = new AtomicBoolean(false);
    private static final long SELECTED_CTOR_MAX_AGE_MS = 5_000L;
    private static volatile SelectedConstructorSignature selectedConstructorSignature;
    /** Реентрабельность tryModifyBrowserHtml (setText → Progress → снова modify). */
    private static final ThreadLocal<Boolean> MODIFY_IN_PROGRESS =
        ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static volatile boolean installed;
    private static IExecutionListener paramHoverCommandListener;

    private ParamHintHtmlModifier() {}

    public static boolean isInstalled()
    {
        return installed;
    }

    /** Установить глобальный перехватчик HTML подсказки параметров. */
    public static void install(Display display)
    {
        if (installed)
            return;
        installed = true;
        System.getProperties().put("tormozit.bslParamHint.projectionReset", (Runnable) () -> //$NON-NLS-1$
            Global.tempLog("bsl-insert-caret", "paramHint ignored transient projection caret at 0")); //$NON-NLS-1$ //$NON-NLS-2$

        ContentAssistDebug.log("ParamHintHtmlModifier: install SWT.Show filter"); //$NON-NLS-1$

        // Гигант, сохранённый в настройках EDT прошлым сеансом, раздувает окно подсказки
        // при каждом штатном updateSize. Убираем его до первого показа.
        SavedBounds.repair(null);

        display.addFilter(SWT.Show, event ->
        {
            if (!(event.widget instanceof Shell shell))
                return;
            if (shell.isDisposed())
                return;
            // Боковая подсказка быстрой схемы — не подсказка параметров: её место считает сама схема.
            if (shell.getData(BslSideHintOutlineInstall.SIDE_HINT_SHELL_MARK) != null)
                return;

            Browser browser = IrBslHoverHtml.findControlBrowser(shell);
            if (browser == null || browser.isDisposed())
                return;

            IrBslHoverHtml.installHtmlDecorationForBrowser(browser);

            LinkedModeParamHintCloser.ensureInstalled();
            StockParamNumberClampFix.ensureInstalled();

            // Точная починка сохранённого размера: здесь EDT уже может посчитать его сам
            // по шрифту подсказки. И тот же размер запишем при закрытии окна — иначе
            // штатный saveBounds() вернёт гигант в настройки.
            Object hoverForBounds = findParametersHover(browser);
            StyledText anchor = paramHintAnchorWidget(hoverForBounds);
            shell.setData(PARAM_HINT_OWNER_KEY, anchor);
            SavedBounds.repair(hoverForBounds);
            ensureSavedBoundsRepairOnClose(shell, hoverForBounds);

            // BrowserInformationControl.setVisible крутит readAndDispatch до Progress.
            // Наш Comfort-патч HTML раньше вызывал updateSize в этом окне — повторный
            // computeLocation мог посадить shell в (0,y) ещё до Show → вспышка в навигаторе.
            // Если всё же у левого края / гигант: сначала alpha=0, потом геометрия, потом показать.
            Point showLoc = shell.getLocation();
            Point showSize = shell.getSize();
            Rectangle mon = paramHintMonitorClient(shell);
            boolean giant = isGiantParamHintSize(showSize, HOVER_FALLBACK_SIZE, mon);
            if (showLoc.x <= 8 || giant)
            {
                int prevAlpha = 255;
                boolean alphaHidden = false;
                try
                {
                    prevAlpha = shell.getAlpha();
                    shell.setAlpha(0);
                    alphaHidden = true;
                }
                catch (Exception ignored)
                {
                }
                ensureParamHintShellGeometry(shell, anchor);
                if (alphaHidden)
                {
                    try
                    {
                        shell.setAlpha(prevAlpha <= 0 ? 255 : prevAlpha);
                    }
                    catch (Exception ignored)
                    {
                    }
                }
            }

            ensureParamHintCloseButton(browser);

            if (browser.getData(SHOW_COMFORT_PROGRESS) == null
                && browser.getData(FIND_MISS_COMFORT_PROGRESS) == null)
            {
                browser.setData(SHOW_COMFORT_PROGRESS, Boolean.TRUE);
                browser.addProgressListener(new ProgressListener()
                {
                    @Override
                    public void completed(ProgressEvent event)
                    {
                        tryModifyBrowserHtml(browser);
                    }

                    @Override
                    public void changed(ProgressEvent event)
                    {
                        // не используется
                    }
                });
            }

            tryModifyBrowserHtml(browser);
        });

        // Автооткрытие подсказки после вставки предложения (BslSelectionChangedListener)
        // создаёт своё окно и при промахе EDT (Найти()) уничтожает его, так и не показав.
        // Штатный слушатель закрытия при этом сохраняет размер непоказанного окна —
        // размер окна Windows по умолчанию, почти весь экран. Возвращаем размер
        // пользователя сразу, до следующего показа: иначе окно открывается гигантом.
        display.addFilter(SWT.Dispose, event ->
        {
            if (event.widget instanceof Shell && SavedBounds.isSectionKnown())
                display.asyncExec(() -> SavedBounds.repair(null));
        });

        installParamHoverCommandProbe(display);

        ContentAssistDebug.log("ParamHintHtmlModifier: SWT.Show filter installed"); //$NON-NLS-1$
    }

    /**
     * Fallback Ctrl+Shift+Space при промахе EDT (нет popup).
     */
    private static void installParamHoverCommandProbe(Display display)
    {
        if (paramHoverCommandListener != null)
            return;
        try
        {
            ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commands == null)
                return;
            paramHoverCommandListener = new IExecutionListener()
            {
                @Override
                public void preExecute(String commandId, ExecutionEvent event)
                {
                    if (!INVOCATION_PARAMETERS_HOVER_COMMAND.equals(commandId))
                        return;
                    sigPickOnOpenPending.set(true);
                    // TypesComputer — только при нескольких сигнатурах (иначе сразу выход).
                    ensureFirstActualArgTypesComputed();
                }

                @Override
                public void notHandled(String commandId, NotHandledException exception)
                {
                }

                @Override
                public void postExecuteFailure(String commandId, ExecutionException exception)
                {
                }

                @Override
                public void postExecuteSuccess(String commandId, Object returnValue)
                {
                    if (!INVOCATION_PARAMETERS_HOVER_COMMAND.equals(commandId))
                        return;
                    boolean alreadyVisible = isParamHintAlreadyVisible();
                    // Синхронно и только при реальном промахе — без asyncExec (иначе
                    // подмена comfort→EDT через ~50мс в основном режиме).
                    if (!alreadyVisible)
                        tryOpenParamHintAfterEdtMiss();
                }
            };
            commands.addExecutionListener(paramHoverCommandListener);
        }
        catch (Exception ignored)
        {
        }
    }

    /**
     * Закрытие подсказки параметров, открытой автоматически из LinkedMode.
     * <p>
     * Дефект EDT. Автоподсказку показывает
     * {@code com._1c.g5.v8.dt.bsl.ui.contentassist.BslSelectionChangedListener} — свой
     * {@code ParametersHoverInfoControl}, мимо {@code InvocationParametersHoverHandler},
     * поэтому штатного {@code CustomCaretListener} (он закрывает подсказку при выходе
     * каретки) здесь нет вовсе. Закрытие у EDT одно — в {@code textChanged}, когда
     * {@code model.anyPositionContains(caret)} ложно, но {@code textChanged} — это
     * {@link org.eclipse.jface.text.ITextListener}: перемещение каретки его не вызывает.
     * Методы {@code left}/{@code suspend}/{@code resume} у него пустые. Итог: каретка
     * давно вне параметров, а подсказка висит до ближайшей правки текста.
     * <p>
     * Здесь добавляется недостающий триггер: на движение каретки закрываем, если
     * она вышла за весь список аргументов (от первой до последней позиции
     * LinkedMode, включая запятые между пустыми слотами). Штатное
     * {@code anyPositionContains} для стрелок слишком узкое: запятая — не слот,
     * «Вправо» с первого параметра туда попадало и окно снималось.
     * Снос — его же {@code removeListenersDispose()}.
     * <p>
     * Две грабли, каждая стоила прогона.
     * <ol>
     * <li>Закрывать можно только уже показанную подсказку. Листенер живёт с момента
     * вставки предложения, а окно показывает позже, из {@code textChanged}; до первого
     * показа каретка законно вне позиций, и снос листенера просто лишает пользователя
     * подсказки.</li>
     * <li>Позицию каретки брать из события, а не из {@code viewer.getSelectedRange()}:
     * в момент {@code caretMoved} выделение viewer'а ещё старое (отстаёт ровно на один
     * шаг), и условие получается инвертированным — закрывает при возврате внутрь и
     * молчит при выходе.</li>
     * </ol>
     */
    private static final class LinkedModeParamHintCloser
        implements CaretListener
    {
        private static final String LISTENER_CLASS =
            "com._1c.g5.v8.dt.bsl.ui.contentassist.BslSelectionChangedListener"; //$NON-NLS-1$

        /** Один слушатель на виджет редактора — маркер, чтобы не вешать повторно. */
        private static final String INSTALLED_MARK = "tormozit.paramHintLinkedCloser"; //$NON-NLS-1$

        private final ITextViewer viewer;

        private LinkedModeParamHintCloser(ITextViewer viewer)
        {
            this.viewer = viewer;
        }

        /** Активный редактор BSL: поставить слушатель каретки, если его ещё нет. */
        static void ensureInstalled()
        {
            try
            {
                IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
                if (window == null || window.getActivePage() == null)
                    return;
                BslXtextEditor editor =
                    GetRef.getActiveBslEditor(window.getActivePage().getActiveEditor());
                if (editor == null)
                    return;
                ITextViewer viewer = editor.getInternalSourceViewer();
                if (viewer == null)
                    return;
                StyledText widget = viewer.getTextWidget();
                if (widget == null || widget.isDisposed())
                    return;
                if (widget.getData(INSTALLED_MARK) != null)
                    return;
                widget.setData(INSTALLED_MARK, Boolean.TRUE);
                widget.addCaretListener(new LinkedModeParamHintCloser(viewer));
            }
            catch (Exception ignored)
            {
                // отсутствие закрытия по каретке не должно ломать сам редактор
            }
        }

        @Override
        public void caretMoved(CaretEvent event)
        {
            try
            {
                Object listener = findListener();
                if (listener == null || !isHintShown(listener))
                    return;
                if (!(Global.getField(listener, "model") instanceof LinkedModeModel linked)) //$NON-NLS-1$
                    return;
                // Смещение модели, как в штатном textChanged, но из события: выделение
                // viewer'а на этот момент ещё не обновлено (см. грабли 2 в javadoc).
                int caret = SmartContentAssistProcessor.widgetToModelOffset(viewer,
                    event.caretOffset);
                if (caret < 0 || isInsideLinkedArgumentSpan(linked, caret))
                    return;
                Global.invokeVoid(listener, "removeListenersDispose"); //$NON-NLS-1$
            }
            catch (Exception ignored)
            {
                // см. выше
            }
        }

        /**
         * Каретка ещё в списке аргументов LinkedMode, включая запятые и пробелы
         * между пустыми слотами. {@code anyPositionContains} их не считает:
         * слоты нулевой длины, запятая — дырка, «Вправо» туда попадает и
         * штатное условие ложно закрывало бы подсказку.
         */
        private static boolean isInsideLinkedArgumentSpan(LinkedModeModel linked, int caret)
        {
            if (linked.anyPositionContains(caret))
                return true;
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            boolean any = false;
            List<?> seq = linked.getTabStopSequence();
            if (seq == null)
                return false;
            for (Object next : seq)
            {
                if (!(next instanceof Position pos))
                    continue;
                any = true;
                int start = pos.getOffset();
                int end = start + pos.getLength();
                if (start < min)
                    min = start;
                if (end > max)
                    max = end;
            }
            if (!any)
                return false;
            return caret >= min && caret <= max;
        }

        /**
         * Окно подсказки этого листенера действительно показано. Признак тот же,
         * что использует сама EDT в {@code textChanged}: {@code getControl()} у
         * {@code ParametersHoverInfoControl} не {@code null}; дополнительно
         * требуем видимости, если контрол умеет об этом сказать.
         */
        private static boolean isHintShown(Object listener)
        {
            Object infoControl = Global.getField(listener, "infoControl"); //$NON-NLS-1$
            if (infoControl == null)
                return false;
            Object control = Global.invoke(infoControl, "getControl"); //$NON-NLS-1$
            if (control == null)
                return false;
            Object visible = Global.invoke(control, "isVisible"); //$NON-NLS-1$
            return !(visible instanceof Boolean shown) || shown.booleanValue();
        }

        /** Живой экземпляр EDT — он подписан текстовым слушателем этого же viewer. */
        private Object findListener()
        {
            Object listeners = Global.getField(viewer, "fTextListeners"); //$NON-NLS-1$
            if (!(listeners instanceof List<?> list))
                return null;
            for (Object listener : list)
            {
                if (listener != null && LISTENER_CLASS.equals(listener.getClass().getName()))
                    return listener;
            }
            return null;
        }
    }

    /**
     * Обход дефекта EDT (issue 560): штатный {@code CustomCaretListener} перерисовывает
     * подсказку на каждое движение каретки, если она стоит в аргументе с номером
     * {@code >= paramSize}.
     * <p>
     * Штатный {@code caretMoved} сравнивает номер параметра под кареткой
     * ({@code computeParameterNumber}) с {@code info.paramNumber}, а при несовпадении
     * записывает номер, зажатый до {@code paramSize - 1}, и зовёт {@code showControlInfo}.
     * За последним формальным параметром (хвост с переменным числом параметров, лишние
     * фактические аргументы) незажатый номер никогда не равен зажатому — {@code showPage}
     * и полная перезагрузка {@code Browser} идут на каждый шаг каретки (20–30 раз в
     * секунду при удержании стрелки). Сама перезагрузка дешёвая, но на каждую срабатывает
     * наш {@code Progress.completed} с патчем HTML — вторая загрузка и синхронные обращения
     * к браузеру, и каретка перестаёт успевать перерисовываться.
     * <p>
     * Здесь в {@code info.paramNumber} кладётся незажатый номер, пока каретка за последним
     * параметром: при движении внутри одного аргумента штатное сравнение даёт равенство, и
     * лишнего показа нет. Перед любым показом EDT зажимает номер заново, а кроме этого
     * сравнения {@code paramNumber} читает только {@code showControlInfo}.
     * <p>
     * Переход в другой аргумент показ давать обязан: наша страница зависит от активного
     * аргумента и числа фактических (виртуальные параметры). Порядок слушателей не
     * гарантирован (штатный ставится на каждое новое окно подсказки, наш — один раз на
     * виджет), поэтому номер считается для уже обработанного штатным смещения
     * ({@code lastOffset}), а не для новой каретки — иначе, сработав раньше штатного, мы
     * подставили бы ему номер нового аргумента и показ бы пропал.
     */
    private static final class StockParamNumberClampFix
        implements CaretListener
    {
        /** Один слушатель на виджет — маркер, чтобы не вешать повторно. */
        private static final String INSTALLED_MARK = "tormozit.paramHintClampFix"; //$NON-NLS-1$

        private final StyledText widget;

        private StockParamNumberClampFix(StyledText widget)
        {
            this.widget = widget;
        }

        static void ensureInstalled()
        {
            try
            {
                ActiveEditor active = resolveParamHintEditor();
                if (active == null || active.widget == null || active.widget.isDisposed())
                    return;
                StyledText widget = active.widget;
                if (widget.getData(INSTALLED_MARK) != null)
                    return;
                widget.setData(INSTALLED_MARK, Boolean.TRUE);
                widget.addCaretListener(new StockParamNumberClampFix(widget));
            }
            catch (Exception | LinkageError ignored)
            {
                // без обхода подсказка работает, только перерисовывается чаще нужного
            }
        }

        @Override
        public void caretMoved(CaretEvent event)
        {
            try
            {
                for (org.eclipse.swt.widgets.Listener listener
                    : widget.getListeners(org.eclipse.swt.custom.ST.CaretMoved))
                {
                    Object typed = Global.unwrapTypedListener(listener);
                    if (typed == null
                        || !typed.getClass().getName().endsWith("CustomCaretListener")) //$NON-NLS-1$
                        continue;
                    keepUnclampedParamNumber(typed);
                }
            }
            catch (Exception | LinkageError ignored)
            {
                // см. ensureInstalled
            }
        }

        private static void keepUnclampedParamNumber(Object stock)
        {
            Object info = Global.getField(stock, "info"); //$NON-NLS-1$
            if (info == null
                || !(Global.getField(info, "commaPosition") instanceof List<?> commas) //$NON-NLS-1$
                || !(Global.getField(stock, "lastOffset") instanceof Integer lastOffset) //$NON-NLS-1$
                ||!(Global.getField(info, "firstAvailablePosition") instanceof Integer first) //$NON-NLS-1$
                || !(Global.getField(info, "lastAvailablePosition") instanceof Integer last) //$NON-NLS-1$
                || !(Global.getField(info, "paramNumber") instanceof Integer paramNumber) //$NON-NLS-1$
                || !(Global.getField(info, "paramSize") instanceof Integer paramSize)) //$NON-NLS-1$
                return;
            // Номер берётся для смещения, которое штатный уже обработал (его lastOffset), а не
            // для новой каретки: отработал он на этом событии или ещё нет — сравнение пойдёт
            // с номером прошлого шага. Внутри одного аргумента номера равны и показа нет;
            // переход в другой аргумент (в т.ч. ввод «,») даёт показ — наша страница зависит
            // от активного аргумента и числа фактических (виртуальные параметры).
            int offset = lastOffset.intValue();
            // Вне вызова штатный закрывает подсказку сам.
            if (offset < first.intValue() || offset >= last.intValue())
                return;
            int raw = stockParameterNumber(commas, offset);
            int size = paramSize.intValue();
            int current = paramNumber.intValue();
            // current >= size - 1: номер уже зажат (или это последний формальный параметр) —
            // показанная страница та же, что будет после зажима raw.
            if (raw >= size && current >= size - 1 && current != raw)
                Global.setFieldForce(info, "paramNumber", Integer.valueOf(raw)); //$NON-NLS-1$
        }

        /** Копия штатного {@code computeParameterNumber}: первая запятая не левее смещения. */
        private static int stockParameterNumber(List<?> commas, int offset)
        {
            for (int i = 0; i < commas.size(); i++)
            {
                if (commas.get(i) instanceof Integer comma && offset <= comma.intValue())
                    return i;
            }
            return commas.size();
        }
    }

    /**
     * Ждёт/считает тип 1-го аргумента ТОЛЬКО при нескольких сигнатурах.
     * Одна сигнатура — сразу return, без {@link TypesComputer}.
     */
    public static void ensureFirstActualArgTypesComputed()
    {
        ActiveEditor active = resolveParamHintEditor();
        if (active == null || !(active.document instanceof IXtextDocument xdoc) || active.caret < 0)
            return;
        try
        {
            ContentAssistSessionReloader.readOnlyPeekAst(xdoc,
                (IUnitOfWork<Void, XtextResource>) resource -> {
                if (resource == null)
                    return null;
                EObject invocationLike = findInvocationLikeAt(resource, active.caret);
                if (invocationLike == null)
                    return null;
                if (!callSiteHasMultipleSignatures(resource, invocationLike))
                    return null;
                EList<Expression> params = paramsOfInvocationLike(invocationLike);
                if (params == null || params.isEmpty())
                    return null;
                Expression firstArg = params.get(0);
                if (firstArg == null)
                    return null;
                forceComputeExpressionTypes(resource, firstArg, invocationLike);
                return null;
            });
        }
        catch (Exception ignored)
        {
        }
    }

    /**
     * Автооткрытие по {@code ,}/{@code (} без штатного {@code execute()}: тот зовёт
     * {@code IXtextDocument.readOnly} и тем самым переподсветку всего модуля.
     * {@code ParameterInfo} считается тем же {@code UnitOfWork} EDT через
     * {@code readOnlyPeekAst} (без переподсветки и без отмены reconciler),
     * показ — штатный {@code showControlInfo}. Если e4-обёртка не разворачивается —
     * запасной Direct-показ.
     */
    /** UI захватывает handler/site; фон считает только модель, UI показывает готовые pages. */
    static PreparedParamHint captureParamHint(ITextViewer viewer)
    {
        Object handler = resolveParamHoverHandlerForMiss();
        if (handler == null || !PARAM_HOVER_HANDLER_CLASS.equals(handler.getClass().getName()))
            return null;
        ensureHandlerUiServices(handler);
        org.eclipse.ui.IWorkbenchSite site = null;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window != null && window.getActivePage() != null
            && window.getActivePage().getActivePart() != null)
            site = window.getActivePage().getActivePart().getSite();
        return new PreparedParamHint(handler, site, inspectExpressionStart(viewer));
    }

    static final class PreparedParamHint
    {
        private final Object handler;
        private final org.eclipse.ui.IWorkbenchSite site;
        private Object info;
        private InvocationSnapshot invocationSnapshot;
        private final int expressionStart;

        private PreparedParamHint(Object handler, org.eclipse.ui.IWorkbenchSite site, int expressionStart)
        {
            this.handler = handler;
            this.site = site;
            this.expressionStart = expressionStart;
        }

        void compute(XtextResource resource, int caret)
        {
            // Та же подготовка первого аргумента, что у openParamHintWithoutHighlight,
            // но по уже захваченному ресурсу: без обращения к активному SWT-редактору.
            EObject invocation = findInvocationLikeAt(resource, caret);
            if (invocation != null && callSiteHasMultipleSignatures(resource, invocation))
            {
                EList<Expression> params = paramsOfInvocationLike(invocation);
                if (params != null && !params.isEmpty() && params.get(0) != null)
                    forceComputeExpressionTypes(resource, params.get(0), invocation);
            }
            info = stockParameterInfo(handler, resource, caret);
            if (info == null || !hasParamInfoPages(info))
            {
                try
                {
                    RecoveredParamHint recovered = recoverParamHint(resource, caret, expressionStart,
                        Global.getField(handler, "documentation"), //$NON-NLS-1$
                        Global.getField(handler, "languageProvider")); //$NON-NLS-1$
                    info = recovered != null ? recovered.info : null;
                }
                catch (Exception | LinkageError ex)
                {
                }
            }
            if (info != null)
                invocationSnapshot = resolveInvocationSnapshot(resource, caret, null);
        }

        boolean isReady()
        {
            return info != null;
        }

        List<Object> readInsertionPages(EObject signature)
        {
            Object documentation = Global.getField(handler, "documentation"); //$NON-NLS-1$
            Object languageProvider = Global.getField(handler, "languageProvider"); //$NON-NLS-1$
            String lang = asString(Global.invoke(languageProvider, "getLanguage")); //$NON-NLS-1$
            if (lang == null || lang.isBlank())
                lang = "ru"; //$NON-NLS-1$
            List<Object> pages = new ArrayList<>();
            FindMissSupport.collectContentAssistPages(
                Global.invoke(documentation, "getHoverDocumentationPages", signature, lang), pages); //$NON-NLS-1$
            return pages;
        }

        boolean show(ITextViewer viewer)
        {
            if (info == null)
                return false;
            var previous = preparedInvocation.get();
            preparedInvocation.set(java.util.Optional.ofNullable(invocationSnapshot));
            try
            {
                // Предварительная подсказка видна — уточняем её в том же окне, без закрытия.
                if (refineProvisionalInPlace(handler, viewer, info, site))
                    return true;
                Object oldControl = Global.getField(handler, "infoControl"); //$NON-NLS-1$
                if (oldControl != null)
                    Global.invoke(oldControl, "dispose"); //$NON-NLS-1$
                Global.setFieldForce(handler, "infoControl", null); //$NON-NLS-1$
                sigPickOnOpenPending.set(true);
                return showParamInfoViaHandler(handler, viewer, info, site, true, false);
            }
            finally
            {
                preparedInvocation.set(previous);
            }
        }
    }

    static String linkToParameterHint(String nameHtml, IDocument document, int offset)
    {
        if (!(document instanceof org.eclipse.jface.text.IDocumentExtension4 versioned))
            return nameHtml;
        long stamp = versioned.getModificationStamp();
        return BslEditorHoverHook.parameterHintLink(nameHtml, () ->
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage page = window != null ? window.getActivePage() : null;
            BslXtextEditor editor = page != null ? GetRef.getActiveBslEditor(page.getActiveEditor()) : null;
            ITextViewer viewer = editor != null ? editor.getInternalSourceViewer() : null;
            StyledText widget = viewer != null ? viewer.getTextWidget() : null;
            if (widget == null || widget.isDisposed() || viewer.getDocument() != document
                || versioned.getModificationStamp() != stamp || offset < 0 || offset > document.getLength())
                return;

            try
            {
                var handlers = editor.getSite().getService(org.eclipse.ui.handlers.IHandlerService.class);
                if (handlers == null)
                    return;
                ContentAssistSessionReloader reloader = ContentAssistSessionReloader.getActiveReloader();
                if (reloader != null && reloader.getBslEditor() == editor)
                    ContentAssistPopupSync.hideProposalPopup(reloader.getAssistant());
                widget.setFocus();
                viewer.setSelectedRange(offset, 0);
                viewer.revealRange(offset, 0);
                handlers.executeCommand(INVOCATION_PARAMETERS_HOVER_COMMAND, null);
            }
            catch (Exception ignored)
            {
            }
        });
    }

    static boolean openParamHintWithoutHighlight(ITextViewer viewer, int caret)
    {
        try
        {
            if (viewer == null || caret < 0)
                return false;
            IDocument document = viewer.getDocument();
            if (!(document instanceof IXtextDocument xdoc))
                return false;
            Object handler = resolveParamHoverHandlerForMiss();
            String handlerCls = handler == null ? "null" : handler.getClass().getName(); //$NON-NLS-1$
            boolean realHandler = PARAM_HOVER_HANDLER_CLASS.equals(handlerCls);
            if (!realHandler)
                return tryOpenParamHintAfterEdtMiss();
            ensureFirstActualArgTypesComputed();
            // Синхронизированное чтение (то же, которым EDT считает список
            // автодополнения): без него модель не знает только что вставленного вызова.
            Object info = ContentAssistSessionReloader.readOnlyForContentAssist(xdoc,
                (IUnitOfWork<Object, XtextResource>) resource -> stockParameterInfo(handler,
                    resource, caret));
            if (info == null)
            {
                return false;
            }
            Object oldControl = Global.getField(handler, "infoControl"); //$NON-NLS-1$
            if (oldControl != null)
                Global.invoke(oldControl, "dispose"); //$NON-NLS-1$
            Global.setFieldForce(handler, "infoControl", null); //$NON-NLS-1$
            org.eclipse.ui.IWorkbenchSite site = null;
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window != null && window.getActivePage() != null
                && window.getActivePage().getActivePart() != null)
                site = window.getActivePage().getActivePart().getSite();
            boolean shownFast = showParamInfoViaHandler(handler, viewer, info, site, true, false);
            return shownFast;
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    /**
     * Вызов у каретки: при вложенности берём внешний с несколькими сигнатурами
     * (иначе каретка на {@code ФиксированнаяСтруктура} внутри {@code Структура(...)} даёт внутренний ctor).
     */
    private static EObject findInvocationLikeAt(XtextResource resource, int caret)
    {
        return findInvocationLikeAt(resource, caret, null);
    }

    /**
     * То же, но с именем метода показанной подсказки: берётся ближайший к каретке
     * вызов именно этого метода.
     * <p>
     * Вложенный в аргумент вызов у каретки — не обязательно тот, о котором
     * подсказка: {@code ?(…)} в модели тоже {@link Invocation} (метод
     * {@code "?"}), и штатная EDT её пропускает, показывая внешний вызов. Если
     * ни один вызов в цепочке не совпал с подсказкой — {@code null}: тогда
     * номер параметра остаётся штатным, а не считается по чужому вызову.
     */
    private static EObject findInvocationLikeAt(XtextResource resource, int caret, String hintName)
    {
        EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
        EObject obj = BslNodeLookup.containedAt(helper, resource, caret);
        EObject innermost = null;
        EObject outermostMulti = null;
        for (EObject cur = obj; cur != null; cur = cur.eContainer())
        {
            if (!(cur instanceof Invocation || cur instanceof OperatorStyleCreator))
                continue;
            if (hintName != null)
            {
                if (matchesHintMethod(cur, hintName))
                    return cur;
                continue;
            }
            if (innermost == null)
                innermost = cur;
            if (callSiteHasMultipleSignatures(resource, cur))
                outermostMulti = cur;
        }
        if (hintName != null)
            return null;
        return outermostMulti != null ? outermostMulti : innermost;
    }

    /** Имя метода (или типа конструктора) из показанной подсказки. */
    private static String hintMethodName(HoverContext ctx)
    {
        Object viewPage = resolveViewPage(ctx);
        String name = viewPage != null
            ? asString(Global.invoke(viewPage, "getFirstName")) : null; //$NON-NLS-1$
        Object page = pageAt(ctx);
        // ConstructorBslDocumentationPage сам CA-страница: getName — вариант
        // сигнатуры («По типам»…), а не тип. Тип — в typeReference/container.
        if (name == null || name.isBlank())
            name = constructorTypeHintName(page != null ? page : viewPage);
        if ((name == null || name.isBlank()) && page != null)
            name = asString(Global.invoke(page, "getName")); //$NON-NLS-1$
        return name != null && !name.isBlank() ? name.trim() : null;
    }

    private static Object pageAt(HoverContext ctx)
    {
        if (ctx == null || ctx.pages == null || ctx.pageIndex < 0
            || ctx.pageIndex >= ctx.pages.size())
            return null;
        return ctx.pages.get(ctx.pageIndex);
    }

    /**
     * Имя типа конструктора из {@code typeReference}/{@code getContainer}
     * ({@code PlatformReference.firstName} или {@code toShortString}).
     */
    private static String constructorTypeHintName(Object page)
    {
        if (page == null)
            return null;
        Object typeRef = Global.getField(page, "typeReference"); //$NON-NLS-1$
        if (typeRef == null)
            typeRef = Global.invoke(page, "getContainer"); //$NON-NLS-1$
        if (typeRef == null)
            return null;
        String first = asString(Global.getField(typeRef, "firstName")); //$NON-NLS-1$
        if (first != null && !first.isBlank())
            return first.trim();
        String shortName = asString(Global.invoke(typeRef, "toShortString")); //$NON-NLS-1$
        return shortName != null && !shortName.isBlank() ? shortName.trim() : null;
    }

    /** Вызов относится к методу/типу подсказки: сверяем имя в коде и рус./англ. имена. */
    private static boolean matchesHintMethod(EObject invocationLike, String hintName)
    {
        if (hintName == null)
            return true;
        if (invocationLike instanceof Invocation invocation)
        {
            FeatureAccess access = invocation.getMethodAccess();
            if (access != null && hintName.equalsIgnoreCase(access.getName()))
                return true;
            return matchesDuallyNamed(resolveMethod(access), hintName);
        }
        if (invocationLike instanceof OperatorStyleCreator ctor)
            return matchesDuallyNamed(ctor.getType(), hintName);
        return false;
    }

    private static boolean matchesDuallyNamed(DuallyNamedElement element, String hintName)
    {
        if (element == null)
            return false;
        return hintName.equalsIgnoreCase(element.getName())
            || hintName.equalsIgnoreCase(element.getNameRu());
    }

    private static EList<Expression> paramsOfInvocationLike(EObject invocationLike)
    {
        if (invocationLike instanceof Invocation invocation)
            return invocation.getParams();
        if (invocationLike instanceof OperatorStyleCreator ctor)
            return ctor.getParams();
        return null;
    }

    /** {@code true} только если у вызова реально больше одной сигнатуры/ParamSet/Ctor. */
    private static boolean callSiteHasMultipleSignatures(XtextResource resource,
        EObject invocationLike)
    {
        if (invocationLike instanceof OperatorStyleCreator ctor)
        {
            Type type = ctor.getType();
            if (type == null)
                return false;
            return Global.typeConstructors(type).size() > 1;
        }
        if (!(invocationLike instanceof Invocation invocation))
            return false;
        FeatureAccess methodAccess = invocation.getMethodAccess();
        if (methodAccess == null || resource.getURI() == null)
            return false;
        try
        {
            IResourceServiceProvider rsp =
                IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(
                    resource.getURI());
            if (rsp == null)
                return false;
            DynamicFeatureAccessComputer computer = rsp.get(DynamicFeatureAccessComputer.class);
            Environmental envOwner = EcoreUtil2.getContainerOfType(methodAccess,
                Environmental.class);
            Environments environments = envOwner != null ? envOwner.environments() : null;
            if (computer == null || environments == null)
                return false;
            Object plain = Global.invoke(computer, "resolveObject", //$NON-NLS-1$
                methodAccess, environments);
            if (!(plain instanceof List<?> entries) || entries.isEmpty())
                return false;
            int signatureCount = 0;
            for (Object entry : entries)
            {
                Object feature = entry instanceof FeatureEntry fe
                    ? fe.getFeature()
                    : Global.invoke(entry, "getFeature"); //$NON-NLS-1$
                if (!(feature instanceof Method method))
                    continue;
                EList<ParamSet> sets = method.getParamSet();
                if (sets == null || sets.isEmpty())
                    signatureCount++;
                else
                    signatureCount += sets.size();
                if (signatureCount > 1)
                    return true;
            }
            return false;
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    private static void forceComputeExpressionTypes(XtextResource resource, Expression arg,
        EObject invocationLike)
    {
        if (resource == null || arg == null || resource.getURI() == null)
            return;
        try
        {
            IResourceServiceProvider rsp =
                IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(
                    resource.getURI());
            if (rsp == null)
                return;
            TypesComputer typesComputer = rsp.get(TypesComputer.class);
            if (typesComputer == null)
                return;
            EObject envFrom = invocationLike != null ? invocationLike : arg;
            Environmental envOwner = EcoreUtil2.getContainerOfType(envFrom, Environmental.class);
            Environments environments = envOwner != null ? envOwner.environments() : null;
            if (environments == null)
                return;
            typesComputer.computeTypes(arg, environments);
        }
        catch (Exception ignored)
        {
        }
    }

    /**
     * Gate Find-miss: popup уже виден как реальный Shell с Browser подсказки.
     * Поле handler.infoControl после dispose остаётся ненулевым и здесь непригодно.
     */
    private static boolean isParamHintAlreadyVisible()
    {
        return isParamHintShellVisible();
    }

    static boolean isParamHintFor(Shell shell, StyledText text)
    {
        return shell.getData(PARAM_HINT_OWNER_KEY) == text;
    }

    /**
     * Видимое окно подсказки параметров — по самим shell, а не по полю обработчика:
     * штатный {@code dispose} поле {@code infoControl} не обнуляет, и проверка по нему
     * «залипает» на всю жизнь обработчика.
     */
    static boolean isParamHintShellVisible()
    {
        try
        {
            Display display = Display.getCurrent();
            if (display == null)
                display = Display.getDefault();
            if (display == null || display.isDisposed())
                return false;
            for (Shell shell : display.getShells())
            {
                if (shell == null || shell.isDisposed() || !shell.isVisible())
                    continue;
                Browser browser = IrBslHoverHtml.findControlBrowser(shell);
                if (browser == null || browser.isDisposed())
                    continue;
                String text = browser.getText();
                if (text != null && text.indexOf(HEADING_CLASS) >= 0)
                    return true;
            }
        }
        catch (Exception ignored)
        {
        }
        return false;
    }

    /**
     * Штатный разбор вызова: {@code InvocationParametersHoverHandler$1} — обычный
     * {@code IUnitOfWork}, ему не нужны ни команда, ни редактор, только ресурс и
     * смещение. Поэтому и в поле выражения (инспектор, точка останова) считать вызов
     * самим не надо: вложенные вызовы, {@code Новый Тип(…)}, границы и позиции запятых
     * он разбирает сам.
     *
     * @param handler реальный {@code InvocationParametersHoverHandler} (с инъекцией)
     * @return штатный {@code ParameterInfo} или {@code null}
     */
    private static Object stockParameterInfo(Object handler, XtextResource resource, int caret)
    {
        if (handler == null || resource == null
            || !PARAM_HOVER_HANDLER_CLASS.equals(handler.getClass().getName()))
            return null;
        try
        {
            ensureHandlerInjections(handler, resource);
            Class<?> workClass = Class.forName(PARAM_HOVER_HANDLER_CLASS + "$1"); //$NON-NLS-1$
            java.lang.reflect.Constructor<?> ctor = workClass.getDeclaredConstructors()[0];
            ctor.setAccessible(true);
            Object unit = ctor.newInstance(handler, Integer.valueOf(caret));
            // exec(XtextResource) — чтение ресурса уже открыто вызывающим.
            // Прямой вызов интерфейса сохраняет исключение; Global.invoke мог вернуть
            // null из-за ошибки рефлексии, не отличая её от штатного отсутствия подсказки.
            @SuppressWarnings("unchecked")
            IUnitOfWork<Object, XtextResource> work = (IUnitOfWork<Object, XtextResource>) unit;
            return work.exec(resource);
        }
        catch (Exception | LinkageError ex)
        {
            return null;
        }
    }

    /**
     * Заполняет инъекции обработчика, если он создан не контейнером EDT: наш экземпляр
     * приходит из {@code ContextInjectionFactory} (e4), а {@code helper} и
     * {@code dynamicComputer} у EDT инъектируются Guice и остаются {@code null} —
     * штатный расчёт падал на них с NPE (лог 08:28:21).
     */
    private static void ensureHandlerInjections(Object handler, XtextResource resource)
    {
        ensureHandlerUiServices(handler);
        IResourceServiceProvider rsp = resource.getURI() != null
            ? IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(
                resource.getURI())
            : null;
        StringBuilder filled = new StringBuilder();
        if (Global.getField(handler, "helper") == null) //$NON-NLS-1$
        {
            Object helper = rsp != null ? rsp.get(EObjectAtOffsetHelper.class) : null;
            if (helper == null)
                helper = new EObjectAtOffsetHelper();
            Global.setFieldForce(handler, "helper", helper); //$NON-NLS-1$
            filled.append("helper "); //$NON-NLS-1$
        }
        if (rsp == null)
            return;
        if (Global.getField(handler, "dynamicComputer") == null) //$NON-NLS-1$
        {
            Object computer = rsp.get(DynamicFeatureAccessComputer.class);
            if (computer != null)
            {
                Global.setFieldForce(handler, "dynamicComputer", computer); //$NON-NLS-1$
                filled.append("dynamicComputer "); //$NON-NLS-1$
            }
        }
        fillHandlerService(handler, rsp, "documentation", //$NON-NLS-1$
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider", filled); //$NON-NLS-1$
        fillHandlerService(handler, rsp, "languageProvider", //$NON-NLS-1$
            "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.SyntaxAssistLanguageProvider", filled); //$NON-NLS-1$
    }

    /** UI-сервисы отсутствуют в ресурсном инжекторе; источник — UI-инжектор языка BSL. */
    private static void ensureHandlerUiServices(Object handler)
    {
        if (Global.getField(handler, "documentation") == null) //$NON-NLS-1$
        {
            Object provider = BslSyntaxAssist.documentationProvider();
            if (provider != null)
                Global.setFieldForce(handler, "documentation", provider); //$NON-NLS-1$
        }
        if (Global.getField(handler, "languageProvider") == null) //$NON-NLS-1$
        {
            Object provider = BslSyntaxAssist.languageProvider();
            if (provider != null)
                Global.setFieldForce(handler, "languageProvider", provider); //$NON-NLS-1$
        }
    }

    private static void fillHandlerService(Object handler, IResourceServiceProvider rsp,
        String field, String className, StringBuilder filled)
    {
        if (Global.getField(handler, field) != null)
            return;
        try
        {
            Object service = rsp.get(Class.forName(className));
            if (service != null)
            {
                Global.setFieldForce(handler, field, service);
                filled.append(field).append(' ');
            }
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /** Есть ли в {@code ParameterInfo} страницы: без них показывать нечего. */
    private static boolean hasParamInfoPages(Object info)
    {
        Object pages = Global.getField(info, "pages"); //$NON-NLS-1$
        return pages instanceof List<?> list && !list.isEmpty();
    }

    /** Передаёт выбранный в completion {@link FakeCtor} в наше повторное открытие подсказки. */
    static void rememberSelectedConstructorSignature(ICompletionProposal proposal,
        IDocument document, int caret)
    {
        selectedConstructorSignature = null;
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        if (!(raw instanceof ConfigurableCompletionProposal configurable))
            return;
        Object additional = Global.getField(configurable, "additionalProposalInfo"); //$NON-NLS-1$
        if (!(additional instanceof FakeCtor fake) || fake.getParams() == null)
            return;
        List<String> names = new ArrayList<>(fake.getParams().size());
        for (FakeParameter parameter : fake.getParams())
        {
            String name = parameter != null ? parameter.getName() : null;
            names.add(name != null ? name : ""); //$NON-NLS-1$
        }
        selectedConstructorSignature = new SelectedConstructorSignature(document, caret,
            names, System.currentTimeMillis());
    }

    /**
     * Показ штатным {@code showControlInfo}. Только этот путь ставит
     * {@code CustomCaretListener} штатного handler: от него зависят подсветка текущего
     * параметра и автозакрытие подсказки при уходе каретки из вызова.
     */
    private static boolean showParamInfoViaHandler(Object handler, ITextViewer viewer, Object info,
        org.eclipse.ui.IWorkbenchSite site, boolean realHandlerClass, boolean findMissHtml)
    {
        boolean shown = false;
        String showErr = ""; //$NON-NLS-1$
        if (realHandlerClass)
        {
            try
            {
                java.lang.reflect.Method show = null;
                for (java.lang.reflect.Method m : handler.getClass().getDeclaredMethods())
                {
                    if ("showControlInfo".equals(m.getName()) && m.getParameterCount() == 4) //$NON-NLS-1$
                    {
                        show = m;
                        break;
                    }
                }
                if (show == null)
                    showErr = "noMethod"; //$NON-NLS-1$
                else
                {
                    show.setAccessible(true);
                    show.invoke(handler, viewer, info, Integer.valueOf(0), site);
                    shown = true;
                }
            }
            catch (Exception | LinkageError ex)
            {
                Throwable cause = ex instanceof java.lang.reflect.InvocationTargetException ite
                    && ite.getCause() != null ? ite.getCause() : ex;
                showErr = cause.getClass().getSimpleName() + ": " + cause.getMessage(); //$NON-NLS-1$
            }
            if (shown)
            {
                // Патч HTML этого browser нужен только пути промаха: в основном режиме
                // его ставит фильтр SWT.Show, два слушателя дают гонку.
                if (findMissHtml)
                    tryModifyFindMissBrowser(Global.getField(handler, "infoControl")); //$NON-NLS-1$
                repositionParamHintWhenReady(handler);
            }
        }
        return shown;
    }

    /**
     * Только промах EDT (нет popup): Error-страницы вместо CA, напр. Найти().
     * Основной modifyHtml/Esc не меняем. HTML — через tryModifyBrowserHtml этого control.
     */
    private static boolean tryOpenParamHintAfterEdtMiss()
    {
        try
        {
            if (isParamHintAlreadyVisible())
                return true;
            // Реальный handler с инъекцией (e4). Command.getHandler() — оболочка без полей.
            Object handler = resolveParamHoverHandlerForMiss();
            if (handler == null)
            {
                return false;
            }
            Object documentation = Global.getField(handler, "documentation"); //$NON-NLS-1$
            Object languageProvider = Global.getField(handler, "languageProvider"); //$NON-NLS-1$

            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null || window.getActivePage() == null)
                return false;
            BslXtextEditor editor = GetRef.getActiveBslEditor(window.getActivePage().getActiveEditor());
            if (editor == null)
                return false;
            ITextViewer viewer = editor.getInternalSourceViewer();
            return tryOpenParamHintForViewer(viewer);
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    /**
     * Начало редактируемого выражения в поле инспектора (окно видимости) или {@code -1},
     * если это обычный редактор. Вызовы, чьё имя метода кончается раньше этой границы,
     * принадлежат служебной обёртке {@code Строка(…)}, а не тексту пользователя.
     */
    private static int inspectExpressionStart(ITextViewer viewer)
    {
        try
        {
            if (!DebugInspectorHook.isInspectExpressionViewer(viewer))
                return -1;
            org.eclipse.jface.text.IRegion visible = viewer.getVisibleRegion();
            return visible == null ? -1 : visible.getOffset();
        }
        catch (Exception ignored)
        {
            return -1;
        }
    }

    static boolean needsMemberDocumentationRecovery(Object input)
    {
        if (!IrBslHoverHtml.isBslBrowserInput(input))
            return false;
        Object group = Global.getField(input, "pageGroup"); //$NON-NLS-1$
        List<?> pages = BslSyntaxAssist.pagesOf(group);
        if (group != null && pages.isEmpty())
            return true;
        for (Object page : pages)
        {
            Object view = Global.invoke(page, "getViewPage"); //$NON-NLS-1$
            if (page.getClass().getName().endsWith(".ErrorBslDocumentationPage") //$NON-NLS-1$
                || view != null && view.getClass().getName().endsWith(".ErrorBslDocumentationPage")) //$NON-NLS-1$
                return true;
        }
        return false;
    }

    /** Один запасной источник страниц для боковой подсказки и подсказки при наведении. */
    static Object recoverMemberDocumentation(Object input, EObject source, Resource contextResource)
    {
        if (source == null || !needsMemberDocumentationRecovery(input))
            return input;
        Object group = Global.getField(input, "pageGroup"); //$NON-NLS-1$
        try
        {
            List<Object> recovered = collectRecoveredPages(source, contextResource);
            if (recovered.isEmpty())
            {
                return input;
            }
            // Конструктор группы и setIndex подтверждены в bsl-ui/*.javap.txt.
            Object replacement = group.getClass().getConstructor(List.class, String.class)
                .newInstance(recovered, BslSyntaxAssist.searchQueryOf(group));
            Global.setFieldForce(input, "pageGroup", replacement); //$NON-NLS-1$
            Global.invoke(input, "setIndex", Integer.valueOf(0)); //$NON-NLS-1$
        }
        catch (Exception | LinkageError ignored)
        {
            // Штатная страница остаётся.
        }
        return input;
    }

    /**
     * Страницы членов выражения (или поля структуры): общий запасной сбор для подсказки при
     * наведении, боковой подсказки и Синтакс-помощника. Пустой список — ничего не нашлось.
     */
    static List<Object> collectRecoveredPages(EObject source, Resource contextResource)
    {
        List<Object> recovered = new ArrayList<>();
        try
        {
            if (source == null)
                return recovered;
            List<EObject> members = new ArrayList<>();
            collectDocumentationMembers(source, members);
            Object provider = BslSyntaxAssist.documentationProvider();
            String language = BslSyntaxAssist.language();
            if (provider == null)
                return recovered;
            if (contextResource == null)
                contextResource = source instanceof ProposalElement proposal && proposal.getModel() != null
                    ? proposal.getModel().eResource() : source.eResource();
            for (EObject member : members)
            {
                List<Object> memberPages = new ArrayList<>();
                if (member instanceof Method method)
                {
                    FindMissSupport.collectContentAssistPages(Global.invoke(provider,
                        "getHoverDocumentationPages", method, language), memberPages); //$NON-NLS-1$
                    if (memberPages.isEmpty())
                        FindMissSupport.collectCaPagesFromMethodPlatformId(provider, method, language, memberPages,
                            contextResource);
                    if (memberPages.isEmpty())
                        FindMissSupport.collectCaFromViewDocumentation(provider, method, language, memberPages);
                }
                else if (member instanceof com._1c.g5.v8.dt.mcore.Property property)
                    memberPages.addAll(recoverPropertyDocumentation(provider, property, contextResource, language));
                if (memberPages.isEmpty())
                    return List.of();
                recovered.addAll(memberPages);
            }
        }
        catch (Exception | LinkageError ignored)
        {
            // Штатная страница остаётся.
        }
        return recovered;
    }

    /** Копии платформенных свойств и вычисленные колонки; исходную модель не меняем. */
    private static List<Object> recoverPropertyDocumentation(Object provider,
        com._1c.g5.v8.dt.mcore.Property property, Resource contextResource, String language)
    {
        Type owner = EcoreUtil2.getContainerOfType(property, Type.class);
        if ("StandardTabularSections".equalsIgnoreCase(property.getName()) //$NON-NLS-1$
            || "СтандартныеТабличныеЧасти".equalsIgnoreCase(property.getName()) //$NON-NLS-1$
            || "СтандартныеТабличныеЧасти".equalsIgnoreCase(property.getNameRu())) //$NON-NLS-1$
        {
            List<Object> sections = standardTabularSectionsDocumentation(provider, property, contextResource, language);
            if (!sections.isEmpty())
                return sections;
        }
        if (owner != null && DynamicFeatureAccessComputerHook.isRowsPropertyName(property.getName())
            && property.getTypes().stream().anyMatch(type -> "ValueTreeRowCollection".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
        {
            List<Object> rows = treeRowsDocumentation(provider, owner.getName(), contextResource, language);
            if (!rows.isEmpty())
                return rows;
        }
        if (owner != null && property.getCode() == -1 && "StandardAttributeDescriptions".equals(owner.getName())) //$NON-NLS-1$
        {
            // Именованные элементы коллекции не имеют собственных статей. Открываем статью типа элемента.
            List<Object> pages = new ArrayList<>();
            Object version = Global.invoke(provider, "getVersion", property); //$NON-NLS-1$
            for (TypeItem item : property.getTypes())
            {
                if (version instanceof Version runtime && item instanceof Type type && type.getCode() > 0
                    && "StandardAttributeDescription".equals(type.getName())) //$NON-NLS-1$
                {
                    var node = PlatformDocTreeNodeId.fromType(runtime, type.getCode());
                    Object view = Global.invoke(provider, "getPlatformDocumentationPage", node, runtime, language); //$NON-NLS-1$
                    Object hoverPages = Global.invoke(view, "getHoverPages"); //$NON-NLS-1$
                    if (hoverPages instanceof List<?> list)
                        for (Object page : list)
                            addDocumentationPage(pages, page);
                }
            }
            return pages;
        }
        ProposalElement column = documentationColumn(property, contextResource);
        if (column != null)
        {
            List<Object> pages = new ArrayList<>();
            Object group = Global.invoke(provider, "getHoverDocumentationPages", column, language); //$NON-NLS-1$
            for (Object page : BslSyntaxAssist.pagesOf(group))
            {
                Object view = Global.invoke(page, "getViewPage"); //$NON-NLS-1$
                if (page.getClass().getName().endsWith(".ErrorBslDocumentationPage") //$NON-NLS-1$
                    || view != null && view.getClass().getName().endsWith(".ErrorBslDocumentationPage")) //$NON-NLS-1$
                    return List.of();
                pages.add(page);
            }
            return pages;
        }
        // Составной платформенный тип (ОтчетОбъект) кодов документации не имеет, поэтому у его
        // свойства страницы нет. BslFormDataTypes подставляет свойство именованного двойника
        // (ОтчетОбъектИмяОтчета), где коды есть.
        com._1c.g5.v8.dt.mcore.Property documented = BslFormDataTypes.documentationProperty(property,
            contextResource != null && !contextResource.getContents().isEmpty()
                ? contextResource.getContents().get(0) : null);
        if (documented != property)
        {
            List<Object> pages = pagesOfProperty(provider, documented, language);
            if (!pages.isEmpty())
                return pages;
        }
        List<Object> formParameter = informationRegisterFormParameterPages(provider, property, language);
        if (!formParameter.isEmpty())
            return formParameter;
        if (property instanceof com._1c.g5.v8.dt.mcore.DerivedProperty)
        {
            if (contextResource == null || contextResource.getContents().isEmpty())
                return List.of();
            // Тот же вызов поставщика EDT, который обрабатывает члены выражения и ProposalElement.
            Object pages = Global.invoke(provider, "getHoverDocBySemanticObject", property, language, //$NON-NLS-1$
                contextResource.getContents().get(0));
            if (!(pages instanceof List<?> list))
                return List.of();
            List<Object> documentedPages = new ArrayList<>();
            // PropertyLikeBslDocumentationPage.getHoverPages() возвращает саму страницу свойства.
            for (Object page : list)
                if (BslStructureInsertCommentTypes.completePropertyPage(page, property, contextResource))
                    documentedPages.add(page);
            return documentedPages;
        }
        if (owner == null || owner.getCode() != -1 || contextResource == null)
            return List.of();
        try
        {
            // getTypeItemCode в EDT ищет исходный платформенный тип через тот же API.
            // Ресурс берём у исходного выражения: копия типа может не иметь ресурса.
            Object item = Global.invoke(provider, "getTypeItemByName", owner.getName(), contextResource); //$NON-NLS-1$
            if (item instanceof EObject object && object.eIsProxy())
                item = org.eclipse.emf.ecore.util.EcoreUtil.resolve(object, contextResource);
            if (!(item instanceof Type platformType) || platformType.getCode() <= 0
                || platformType.getContextDef() == null)
            {
                return List.of();
            }
            for (com._1c.g5.v8.dt.mcore.Property candidate : platformType.getContextDef().allProperties())
            {
                if (property.getName() == null || candidate.getName() == null
                    || !property.getName().equalsIgnoreCase(candidate.getName()))
                    continue;
                Object group = Global.invoke(provider, "getHoverDocumentationPages", candidate, language); //$NON-NLS-1$
                List<Object> pages = new ArrayList<>();
                for (Object page : BslSyntaxAssist.pagesOf(group))
                {
                    Object view = Global.invoke(page, "getViewPage"); //$NON-NLS-1$
                    if (page.getClass().getName().endsWith(".ErrorBslDocumentationPage") //$NON-NLS-1$
                        || view != null && view.getClass().getName().endsWith(".ErrorBslDocumentationPage")) //$NON-NLS-1$
                    {
                        return List.of();
                    }
                    pages.add(page);
                }
                return pages;
            }
        }
        catch (Exception | LinkageError ex)
        {
            // Штатная страница остаётся.
        }
        return List.of();
    }

    /** В satree.xml статья свойства 7524 есть только у метаданных плана счетов и плана видов расчёта. */
    private static List<Object> standardTabularSectionsDocumentation(Object provider,
        com._1c.g5.v8.dt.mcore.Property property, Resource context, String language)
    {
        boolean platformProperty = property.getCode() == 7524 || property.getTypes().stream()
            .anyMatch(type -> "StandardTabularSectionDescriptions".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
        Resource declared = property.eResource();
        URI uri = declared == null ? null : declared.getURI();
        EObject versionContext = context != null && !context.getContents().isEmpty() ? context.getContents().get(0) : property;
        Object version = platformProperty ? Global.invoke(provider, "getVersion", versionContext) : null; //$NON-NLS-1$
        List<Object> pages = new ArrayList<>();
        if (version instanceof Version runtime)
        {
            // У обеих статей одинаковые описание и тип. Для общего свойства берём статью плана счетов.
            int ownerCode = uri != null && uri.lastSegment() != null && uri.lastSegment().startsWith("$ChartOfCalculationTypes$") //$NON-NLS-1$
                ? 1529 : 1532;
            var node = PlatformDocTreeNodeId.fromProperty(runtime, ownerCode, 7524);
            Object view = Global.invoke(provider, "getPlatformDocumentationPage", node, runtime, language); //$NON-NLS-1$
            if (Global.invoke(view, "getHoverPages") instanceof List<?> hoverPages) //$NON-NLS-1$
                for (Object page : hoverPages)
                    addDocumentationPage(pages, page);
        }
        return pages;
    }

    /** Идентификаторы штатных статей Строки в platform-doc/satree.xml. */
    private static List<Object> treeRowsDocumentation(Object provider, String owner, Resource context, String language)
    {
        boolean tree = "ValueTree".equals(owner); //$NON-NLS-1$
        if ((!tree && !"ValueTreeRow".equals(owner)) || context == null || context.getContents().isEmpty()) //$NON-NLS-1$
            return List.of();
        Object version = Global.invoke(provider, "getVersion", context.getContents().get(0)); //$NON-NLS-1$
        List<Object> pages = new ArrayList<>();
        if (version instanceof Version runtime)
        {
            var node = tree ? PlatformDocTreeNodeId.fromProperty(runtime, 265, 1186)
                : PlatformDocTreeNodeId.fromProperty(runtime, 266, 1174);
            Object view = Global.invoke(provider, "getPlatformDocumentationPage", node, runtime, language); //$NON-NLS-1$
            if (Global.invoke(view, "getHoverPages") instanceof List<?> hoverPages) //$NON-NLS-1$
                for (Object page : hoverPages)
                    addDocumentationPage(pages, page);
        }
        return pages;
    }

    /**
     * «Ключ» и «ЗначениеКопирования» формы записи регистра сведений лежат в контексте формы с кодом -1.
     * Статья синтакс-помощника — параметр формы расширения записи ({@code O01653P…} в дереве platform.doc).
     */
    private static List<Object> informationRegisterFormParameterPages(Object provider,
        com._1c.g5.v8.dt.mcore.Property property, String language)
    {
        if (!isInformationRegisterFormParameter(property))
            return List.of();
        try
        {
            Object version = Global.invoke(provider, "getVersion", property); //$NON-NLS-1$
            Object documentation = Global.getField(provider, "platformDocumentationProvider"); //$NON-NLS-1$
            if (documentation == null || version == null)
                return List.of();
            Object tree = Global.invoke(documentation, "getTree", version); //$NON-NLS-1$
            Object root = tree == null ? null : Global.invoke(tree, "getRootNode"); //$NON-NLS-1$
            Object typeNode = FindMissSupport.findDocTreeNodeByNames(root, INFORMATION_REGISTER_FORM_EXTENSION, 0, 16);
            Object parameterNode = typeNode == null ? null : FindMissSupport.findDocTreeNodeByNames(typeNode,
                new String[] { property.getName(), property.getNameRu() }, 0, 4);
            List<Object> pages = new ArrayList<>();
            if (parameterNode != null)
            {
                String lang = language != null && !language.isBlank() ? language : "ru"; //$NON-NLS-1$
                Object nodeId = Global.invoke(parameterNode, "getId"); //$NON-NLS-1$
                Object viewPage = nodeId == null ? null
                    : Global.invoke(provider, "getPlatformDocumentationPage", nodeId, version, lang); //$NON-NLS-1$
                addDocumentationPage(pages, viewPage);
                if (pages.isEmpty())
                {
                    String path = asString(Global.invoke(parameterNode, "getPath")); //$NON-NLS-1$
                    if (path != null && !path.isBlank())
                    {
                        for (Object page : BslSyntaxAssist.pagesOf(
                            Global.invoke(provider, "getHoverDocumentationPages", path, lang))) //$NON-NLS-1$
                            addDocumentationPage(pages, page);
                    }
                }
            }
            return pages;
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Штатная страница остаётся.
            return List.of();
        }
    }

    private static final String[] INFORMATION_REGISTER_FORM_EXTENSION = {
        "ManagedFormExtensionForInformationRegisterRecords", //$NON-NLS-1$
        "ClientApplicationFormExtensionForInformationRegisterRecords", //$NON-NLS-1$
        "РасширениеУправляемойФормыДляЗаписиРегистраСведений", //$NON-NLS-1$
        "Расширение записи регистра сведений", //$NON-NLS-1$
        "Client application form extension for information register records" //$NON-NLS-1$
    };

    /** Статья синтакс-помощника, без страницы ошибки загрузки. */
    private static void addDocumentationPage(List<Object> pages, Object page)
    {
        if (page == null || pages.contains(page))
            return;
        if (page.getClass().getName().endsWith(".ErrorBslDocumentationPage")) //$NON-NLS-1$
            return;
        pages.add(page);
    }

    private static boolean isInformationRegisterFormParameter(com._1c.g5.v8.dt.mcore.Property property)
    {
        if (property == null || !isRecordFormParameterName(property.getName())
            && !isRecordFormParameterName(property.getNameRu()))
            return false;
        for (TypeItem type : property.getTypes())
        {
            String name = McoreUtil.getTypeName(type);
            if (name == null)
                continue;
            if (startsWithTypeName(name, "InformationRegisterRecordKey")) //$NON-NLS-1$
                return true;
            if (startsWithTypeName(name, "InformationRegisterRecord") //$NON-NLS-1$
                && !startsWithTypeName(name, "InformationRegisterRecordSet") //$NON-NLS-1$
                && !startsWithTypeName(name, "InformationRegisterRecordManager")) //$NON-NLS-1$
                return true;
        }
        return false;
    }

    private static boolean isRecordFormParameterName(String name)
    {
        return "Key".equalsIgnoreCase(name) || "Ключ".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
            || "CopyingValue".equalsIgnoreCase(name) || "ЗначениеКопирования".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean startsWithTypeName(String name, String category)
    {
        return name.equalsIgnoreCase(category)
            || name.regionMatches(true, 0, category + ".", 0, category.length() + 1); //$NON-NLS-1$
    }

    /**
     * Страницы свойства без страницы-ошибки; пусто — документация по этому свойству не нашлась.
     * Общий фильтр для подстановленного свойства и для найденного кандидата.
     */
    private static List<Object> pagesOfProperty(Object provider, com._1c.g5.v8.dt.mcore.Property property,
        String language)
    {
        List<Object> pages = new ArrayList<>();
        for (Object page : BslSyntaxAssist.pagesOf(Global.invoke(provider, "getHoverDocumentationPages", //$NON-NLS-1$
            property, language)))
        {
            if (page == null)
                return List.of();
            Object view = Global.invoke(page, "getViewPage"); //$NON-NLS-1$
            if (page.getClass().getName().endsWith(".ErrorBslDocumentationPage") //$NON-NLS-1$
                || view != null && view.getClass().getName().endsWith(".ErrorBslDocumentationPage")) //$NON-NLS-1$
                return List.of();
            pages.add(page);
        }
        return pages;
    }

    /**
     * UnloadRecordSetInvocationTypesComputer (BSL 28.0.1.v202605050943) копирует свойства записи
     * в ValueTableRow вместе с платформенными кодами. Страницы «ValueTableRow + код поля записи»
     * нет: колонку документируем штатным путём DerivedProperty, сохранив тип и контекст модуля.
     */
    private static ProposalElement documentationColumn(com._1c.g5.v8.dt.mcore.Property property,
        Resource contextResource)
    {
        Type owner = EcoreUtil2.getContainerOfType(property, Type.class);
        if (owner == null || !"ValueTableRow".equals(owner.getName()) || owner.eResource() != null //$NON-NLS-1$
            || property instanceof com._1c.g5.v8.dt.mcore.DerivedProperty || property.isDependsOnMetadata()
            || contextResource == null || contextResource.getContents().isEmpty())
            return null;
        var column = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createDerivedProperty();
        column.setName(property.getName());
        column.setNameRu(property.getNameRu());
        column.setReadable(property.isReadable());
        column.setWritable(property.isWritable());
        column.setEnvironments(property.environments());
        var types = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createTypeContainerRef();
        types.getTypes().addAll(property.getTypes());
        column.setTypeContainer(types);
        var proposal = com._1c.g5.v8.dt.bsl.model.BslFactory.eINSTANCE.createProposalElement();
        proposal.setModel(contextResource.getContents().get(0));
        proposal.getList().add(column);
        return proposal;
    }

    private static void collectDocumentationMembers(EObject source, List<EObject> members)
    {
        if (source instanceof ProposalElement proposal)
        {
            for (EObject element : proposal.getList())
                collectDocumentationMembers(element, members);
        }
        else if (source instanceof Method || source instanceof com._1c.g5.v8.dt.mcore.Property)
        {
            if (!members.contains(source))
                members.add(source);
        }
        else if (source instanceof ParamSet && source.eContainer() instanceof Method method)
        {
            collectDocumentationMembers(method, members);
        }
        else if (source instanceof FeatureAccess access && source.eResource() instanceof XtextResource resource)
        {
            if (access instanceof DynamicFeatureAccess dynamic && BslStructureInsertCommentTypes.interactiveTypesActive())
            {
                List<EObject> computed = BslStructureInsertCommentTypes.interactiveDocumentationMembers(dynamic);
                for (EObject member : computed)
                    collectDocumentationMembers(member, members);
            }
            Environmental owner = EcoreUtil2.getContainerOfType(access, Environmental.class);
            IResourceServiceProvider rsp = resource.getURI() != null
                ? IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(resource.getURI()) : null;
            DynamicFeatureAccessComputer computer = rsp != null ? rsp.get(DynamicFeatureAccessComputer.class) : null;
            if (owner != null && computer != null)
            {
                for (FeatureEntry entry : computer.resolveObject(access, owner.environments()))
                {
                    if (entry.getFeature() instanceof Method || entry.getFeature() instanceof com._1c.g5.v8.dt.mcore.Property)
                        collectDocumentationMembers(entry.getFeature(), members);
                }
            }
        }
        else if (source instanceof Invocation invocation && invocation.getMethodAccess() != null)
        {
            collectDocumentationMembers(invocation.getMethodAccess(), members);
        }
    }

    /** Сбор страниц при промахе EDT; работает внутри уже открытого чтения модели. */
    private static RecoveredParamHint recoverParamHint(XtextResource resource, int caret,
        int expressionStart, Object documentation, Object languageProvider) throws Exception
    {
        // Дальше — запасной сбор при промахе EDT.
        CallSiteInfo siteInfo = findCallSiteAt(resource, caret);
        if (siteInfo == null)
        {
            return null;
        }
        if (expressionStart >= 0 && siteInfo.methodAccessEnd < expressionStart)
        {
            return null;
        }
        // Вызов берём тот же, чьи границы посчитаны в siteInfo: отдельный
        // поиск по каретке давал вложенный вызов, начинающийся ровно у неё,
        // и подсказка расходилась с границами.
        Invocation invocation = siteInfo.owner instanceof Invocation own ? own : null;
        // «Новый Тип(…)» — это OperatorStyleCreator, а не Invocation. Без
        // отдельной ветки для него findInvocationNear уходил вверх по дереву и
        // подсказка показывалась по ВНЕШНЕМУ вызову: для
        // «ВнешнийМетод(Новый Массив(|))» — по ВнешнийМетод.
        OperatorStyleCreator ctorOwner =
            siteInfo.owner instanceof OperatorStyleCreator osc ? osc : null;
        EObject resolved = siteInfo.owner;
        if (invocation == null && ctorOwner == null)
        {
            EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
            resolved = BslNodeLookup.containedAt(helper, resource, caret);
            invocation = findInvocationNear(resolved);
        }
        if (ctorOwner == null && (invocation == null || invocation.getMethodAccess() == null))
            return null;
        FeatureAccess methodAccess = invocation != null ? invocation.getMethodAccess() : null;
        IResourceServiceProvider rsp = resource.getURI() != null
            ? IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(
                resource.getURI())
            : null;
        Object computer = rsp != null ? rsp.get(DynamicFeatureAccessComputer.class) : null;
        Environmental envOwner = EcoreUtil2.getContainerOfType(methodAccess,
            Environmental.class);
        Object environments = envOwner != null ? envOwner.environments() : null;
        // Конструктору ни computer, ни environments не нужны: сигнатуры лежат
        // прямо в типе (Type.getCtors), как и у штатного обработчика.
        if (ctorOwner == null && (computer == null || environments == null))
        {
            return null;
        }

        Object documentationLocal = documentation;
        Object languageProviderLocal = languageProvider;
        if (documentationLocal == null && rsp != null)
        {
            try
            {
                Class<?> docClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"); //$NON-NLS-1$
                documentationLocal = rsp.get(docClass);
            }
            catch (Exception ignored)
            {
            }
        }
        if (languageProviderLocal == null && rsp != null)
        {
            try
            {
                Class<?> langClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.SyntaxAssistLanguageProvider"); //$NON-NLS-1$
                languageProviderLocal = rsp.get(langClass);
            }
            catch (Exception ignored)
            {
            }
        }
        if (documentationLocal == null)
        {
            return null;
        }
        String lang = asString(Global.invoke(languageProviderLocal, "getLanguage")); //$NON-NLS-1$
        if (lang == null || lang.isBlank())
            lang = "ru"; //$NON-NLS-1$

        List<Object> caPages = new ArrayList<>();
        int paramSize = 0;
        int maxParam = 0;
        List<?> entries;
        if (ctorOwner != null)
        {
            // Как штатный computeDocumentationInformation для feature типа Type:
            // страницы берутся у каждого Ctor типа, размеры — из его параметров.
            Type ctorType = ctorOwner.getType();
            List<Ctor> ctors = Global.typeConstructors(ctorType);
            if (ctors.isEmpty())
            {
                return null;
            }
            for (Ctor ctorDef : ctors)
            {
                if (ctorDef == null)
                    continue;
                int n = ctorDef.getParams() != null ? ctorDef.getParams().size() : 0;
                if (n > paramSize)
                    paramSize = n;
                if (n > maxParam)
                    maxParam = n;
                if (ctorDef.getMaxParams() > maxParam)
                    maxParam = ctorDef.getMaxParams();
                Object group = Global.invoke(documentationLocal,
                    "getHoverDocumentationPages", ctorDef, lang); //$NON-NLS-1$
                FindMissSupport.collectContentAssistPages(group, caPages);
            }
            entries = Collections.emptyList();
        }
        else
        {
            Object plain = Global.invoke(computer, "resolveObject", //$NON-NLS-1$
                methodAccess, environments);
            if (!(plain instanceof List<?> resolvedEntries) || resolvedEntries.isEmpty())
            {
                return null;
            }
            entries = resolvedEntries;
        }
        for (Object entry : entries)
        {
            Object feature = entry instanceof FeatureEntry fe
                ? fe.getFeature()
                : Global.invoke(entry, "getFeature"); //$NON-NLS-1$
            if (!(feature instanceof Method method))
                continue;
            collectMethodPages(documentationLocal, method, lang, caPages);
            EList<ParamSet> sets = method.getParamSet();
            if (sets != null)
            {
                for (ParamSet set : sets)
                {
                    if (set == null || set.getParams() == null)
                        continue;
                    int n = set.getParams().size();
                    if (n > paramSize)
                        paramSize = n;
                    int max = set.getMaxParams();
                    if (max > maxParam)
                        maxParam = max;
                    if (n > maxParam)
                        maxParam = n;
                }
            }
        }
        if (caPages.isEmpty())
        {
            return null;
        }

        Class<?> infoClass = Class.forName(
            "com._1c.g5.v8.dt.bsl.ui.contentassist.InvocationParametersHoverHandler$ParameterInfo"); //$NON-NLS-1$
        java.lang.reflect.Constructor<?> ctor = infoClass.getDeclaredConstructor();
        ctor.setAccessible(true);
        Object info = ctor.newInstance();
        int paramNumber = paramNumberLikeEdt(siteInfo, caret);
        if (paramNumber < 0)
            paramNumber = 0;
        if (paramSize > 0 && paramNumber >= paramSize)
            paramNumber = paramSize - 1;
        Global.setFieldForce(info, "pages", caPages); //$NON-NLS-1$
        Global.setFieldForce(info, "paramNumber", Integer.valueOf(paramNumber)); //$NON-NLS-1$
        Global.setFieldForce(info, "paramSize", Integer.valueOf(paramSize)); //$NON-NLS-1$
        Global.setFieldForce(info, "maxParam", Integer.valueOf(maxParam)); //$NON-NLS-1$
        // commaPosition == null → штатный CustomCaretListener закрывает подсказку;
        // пустой список → он же всегда считает первый параметр (issue 437).
        Global.setFieldForce(info, "commaPosition", //$NON-NLS-1$
            new ArrayList<>(siteInfo.separatorOffsets));
        Global.setFieldForce(info, "initialOffset", //$NON-NLS-1$
            Integer.valueOf(siteInfo.initialOffset));
        Global.setFieldForce(info, "firstAvailablePosition", //$NON-NLS-1$
            Integer.valueOf(siteInfo.methodAccessEnd));
        Global.setFieldForce(info, "lastAvailablePosition", //$NON-NLS-1$
            Integer.valueOf(siteInfo.callEnd));

        return new RecoveredParamHint(info, documentationLocal, languageProviderLocal,
            caPages, paramNumber, siteInfo);
    }

    /** Страницы описания метода для подсказки: штатные, а при их отсутствии — восстановленные. */
    private static void collectMethodPages(Object documentation, Method method, String lang,
        List<Object> caPages)
    {
        Object group = Global.invoke(documentation, "getHoverDocumentationPages", //$NON-NLS-1$
            method, lang);
        int before = caPages.size();
        FindMissSupport.collectContentAssistPages(group, caPages);
        // Реальные CA платформы: PlatformDocTreeNodeId.fromMethod → getHoverPages
        // (Error от getHoverDocumentationPages(Method) часто без link/platformId)
        if (caPages.size() == before)
            FindMissSupport.collectCaPagesFromMethodPlatformId(documentation,
                method, lang, caPages);
        if (caPages.size() == before)
            FindMissSupport.recoverCaPagesFromErrorGroup(documentation, group,
                lang, caPages);
        if (caPages.size() == before)
            FindMissSupport.collectCaFromViewDocumentation(documentation, method,
                lang, caPages);
        if (caPages.size() == before)
        {
            EList<ParamSet> setsDirect = method.getParamSet();
            if (setsDirect != null)
            {
                for (ParamSet set : setsDirect)
                {
                    if (set == null)
                        continue;
                    Object setGroup = Global.invoke(documentation,
                        "getHoverDocumentationPages", set, lang); //$NON-NLS-1$
                    FindMissSupport.collectContentAssistPages(setGroup, caPages);
                    if (caPages.size() == before)
                        FindMissSupport.recoverCaPagesFromErrorGroup(
                            documentation, setGroup, lang, caPages);
                }
            }
        }
        if (caPages.size() == before)
            FindMissSupport.collectSyntheticCaPages(documentation, method, lang,
                caPages);
    }

    /** Окно подсказки, показанное по сигнатуре выбранного пункта до готовности модели. */
    private static java.lang.ref.WeakReference<Object> provisionalControl =
        new java.lang.ref.WeakReference<>(null);
    private static final ThreadLocal<java.util.Optional<InvocationSnapshot>> preparedInvocation = new ThreadLocal<>();

    static EObject insertionSignature(ICompletionProposal proposal)
    {
        EObject signature = SmartContentAssistProcessor.selectedSignature(proposal);
        if (signature != null)
            return signature;
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        if (raw instanceof ConfigurableCompletionProposal configurable)
        {
            Object info = Global.getField(configurable, "additionalProposalInfo"); //$NON-NLS-1$
            if (info instanceof Method method && !method.eIsProxy())
                return method;
            if (info instanceof com._1c.g5.v8.dt.bsl.model.Method method && !method.eIsProxy())
                return method;
        }
        return null;
    }

    static boolean hasInsertionParameters(EObject signature)
    {
        if (signature instanceof FakeCtor ctor)
            return !ctor.getParams().isEmpty();
        if (signature instanceof com._1c.g5.v8.dt.bsl.model.Method method)
            return !method.getFormalParams().isEmpty();
        if (signature instanceof ParamSet set)
            return !set.getParams().isEmpty();
        return signature instanceof Method method
            && method.getParamSet().stream().anyMatch(set -> !set.getParams().isEmpty());
    }

    /**
     * Штатные страницы выбранного пункта уже готовы. До разбора нужны только границы
     * вызова из вставленного текста. Данные готового AST уточняют это же окно.
     *
     * @param openParen смещение «(» вставленного вызова
     */
    static boolean showProvisionalParamHint(ITextViewer viewer, int openParen, List<?> pages)
    {
        try
        {
            if (viewer == null || pages.isEmpty())
                return false;
            IDocument document = viewer.getDocument();
            if (document == null || openParen < 0 || openParen >= document.getLength()
                || document.getChar(openParen) != '(')
                return false;
            int close = openParen + 1;
            int depth = 0;
            char quote = 0;
            List<Integer> commas = new ArrayList<>();
            for (; close < document.getLength(); close++)
            {
                char ch = document.getChar(close);
                if (quote != 0)
                {
                    if (ch == quote)
                        quote = 0;
                    continue;
                }
                if (ch == '"' || ch == '\'')
                    quote = ch;
                else if (ch == '/' && close + 1 < document.getLength() && document.getChar(close + 1) == '/')
                    while (close + 1 < document.getLength() && document.getChar(close + 1) != '\n')
                        close++;
                else if (ch == ')' && depth == 0)
                    break;
                else if (ch == '(' || ch == '[')
                    depth++;
                else if (ch == ')' || ch == ']')
                    depth--;
                else if (ch == ',' && depth == 0)
                    commas.add(close);
            }
            if (close >= document.getLength())
                return false;
            Object handler = resolveParamHoverHandlerForMiss();
            if (handler == null || !PARAM_HOVER_HANDLER_CLASS.equals(handler.getClass().getName()))
                return false;
            int paramSize = pages.stream().mapToInt(ParamHintHtmlModifier::countPageParams).max().orElse(0);
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            org.eclipse.ui.IWorkbenchPart part = window != null && window.getActivePage() != null
                ? window.getActivePage().getActivePart() : null;
            org.eclipse.ui.IWorkbenchSite site = part != null ? part.getSite() : null;
            if (site == null)
                return false;
            Class<?> infoClass = Class.forName(
                "com._1c.g5.v8.dt.bsl.ui.contentassist.InvocationParametersHoverHandler$ParameterInfo"); //$NON-NLS-1$
            java.lang.reflect.Constructor<?> ctor = infoClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            Object info = ctor.newInstance();
            Global.setFieldForce(info, "pages", pages); //$NON-NLS-1$
            Global.setFieldForce(info, "paramNumber", Integer.valueOf(0)); //$NON-NLS-1$
            Global.setFieldForce(info, "paramSize", Integer.valueOf(paramSize)); //$NON-NLS-1$
            Global.setFieldForce(info, "maxParam", Integer.valueOf(paramSize)); //$NON-NLS-1$
            Global.setFieldForce(info, "commaPosition", commas); //$NON-NLS-1$
            Global.setFieldForce(info, "initialOffset", Integer.valueOf(openParen)); //$NON-NLS-1$
            Global.setFieldForce(info, "firstAvailablePosition", Integer.valueOf(openParen)); //$NON-NLS-1$
            Global.setFieldForce(info, "lastAvailablePosition", Integer.valueOf(close + 1)); //$NON-NLS-1$
            Object oldControl = Global.getField(handler, "infoControl"); //$NON-NLS-1$
            if (oldControl != null)
                Global.invoke(oldControl, "dispose"); //$NON-NLS-1$
            Global.setFieldForce(handler, "infoControl", null); //$NON-NLS-1$
            sigPickOnOpenPending.set(true);
            var previous = preparedInvocation.get();
            boolean shown;
            preparedInvocation.set(java.util.Optional.empty());
            try
            {
                shown = showParamInfoViaHandler(handler, viewer, info, site, true, false);
            }
            finally
            {
                preparedInvocation.set(previous);
            }
            if (shown)
            {
                provisionalControl = new java.lang.ref.WeakReference<>(Global.getField(handler, "infoControl")); //$NON-NLS-1$
                provisionalInfo = new java.lang.ref.WeakReference<>(info);
            }
            return shown;
        }
        catch (Exception | LinkageError ex)
        {
            Global.tempLogException("bsl-insert-caret", "provisional parameter hint", ex); //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        }
    }

    /** {@code ParameterInfo} предварительной подсказки: его держат её слушатели каретки и позиций. */
    private static java.lang.ref.WeakReference<Object> provisionalInfo =
        new java.lang.ref.WeakReference<>(null);

    /**
     * Уточняет предварительную подсказку в том же окне. Штатный {@code showControlInfo} при
     * существующем {@code infoControl} окно не пересоздаёт, а только перерисовывает страницу
     * ({@code showPage}); слушатели при этом остаются со старым {@code ParameterInfo} — поэтому
     * точные данные переписываются в него же.
     *
     * @return {@code false} — предварительной подсказки уже нет, показывать обычным путём
     */
    private static boolean refineProvisionalInPlace(Object handler, ITextViewer viewer, Object fresh,
        org.eclipse.ui.IWorkbenchSite site)
    {
        Object target = provisionalInfo.get();
        Object control = provisionalControl.get();
        if (target == null || control == null || fresh == null || target.getClass() != fresh.getClass()
            || !isParamHintShellVisible())
            return false;
        if (Global.getField(handler, "infoControl") != control) //$NON-NLS-1$
        {
            // Окно принадлежит другому экземпляру обработчика — уточнить на месте нельзя,
            // а оставлять его рядом с новым нельзя тем более.
            Global.invoke(control, "dispose"); //$NON-NLS-1$
            provisionalControl = new java.lang.ref.WeakReference<>(null);
            provisionalInfo = new java.lang.ref.WeakReference<>(null);
            return false;
        }
        try
        {
            for (java.lang.reflect.Field field : target.getClass().getDeclaredFields())
            {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers()))
                    continue;
                field.setAccessible(true);
                field.set(target, field.get(fresh));
            }
            sigPickOnOpenPending.set(true);
            boolean shown = showParamInfoViaHandler(handler, viewer, target, site, true, false);
            return shown;
        }
        catch (Exception | LinkageError ex)
        {
            return false;
        }
        finally
        {
            provisionalControl = new java.lang.ref.WeakReference<>(null);
            provisionalInfo = new java.lang.ref.WeakReference<>(null);
        }
    }

    /** Видна ли ещё подсказка, показанная по сигнатуре пункта, а не по модели. */
    static boolean isProvisionalParamHintVisible()
    {
        Object control = provisionalControl.get();
        if (control == null || !isParamHintShellVisible())
            return false;
        Object handler = resolveParamHoverHandlerForMiss();
        return handler != null && Global.getField(handler, "infoControl") == control; //$NON-NLS-1$
    }

    private static final class RecoveredParamHint
    {
        final Object info;
        final Object documentation;
        final Object languageProvider;
        final List<Object> pages;
        final int paramNumber;
        final CallSiteInfo siteInfo;

        RecoveredParamHint(Object info, Object documentation, Object languageProvider,
            List<Object> pages, int paramNumber, CallSiteInfo siteInfo)
        {
            this.info = info;
            this.documentation = documentation;
            this.languageProvider = languageProvider;
            this.pages = pages;
            this.paramNumber = paramNumber;
            this.siteInfo = siteInfo;
        }
    }

    static boolean tryOpenParamHintForViewer(ITextViewer viewer)
    {
        try
        {
            if (isParamHintAlreadyVisible())
            {
                return true;
            }
            if (viewer == null || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed())
                return false;
            Object handler = resolveParamHoverHandlerForMiss();
            if (handler == null)
            {
                return false;
            }
            Object documentation = Global.getField(handler, "documentation"); //$NON-NLS-1$
            Object languageProvider = Global.getField(handler, "languageProvider"); //$NON-NLS-1$
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null || window.getActivePage() == null)
                return false;
            org.eclipse.ui.IWorkbenchPart part = window.getActivePage().getActivePart();
            org.eclipse.ui.IWorkbenchSite site = part != null ? part.getSite() : null;
            if (site == null)
                return false;
            IDocument document = viewer.getDocument();
            if (!(document instanceof IXtextDocument xdoc))
                return false;
            int caret = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
            // Поле «Выражение» инспектора: текст выражения обёрнут искусственным
            // вызовом Строка(…), и он же — самый внешний Invocation у каретки.
            // Подсказку по нему показывать нельзя: пользователь его не писал.
            final int expressionStart = inspectExpressionStart(viewer);

            final Object handlerRef = handler;
            Boolean opened = ContentAssistSessionReloader.readOnlyForContentAssist(xdoc,
                (IUnitOfWork<Boolean, XtextResource>) resource -> {
                if (resource == null)
                    return Boolean.FALSE;
                // Разбор вызова — штатный: тот же UnitOfWork, которым EDT считает
                // подсказку в редакторе модуля. Он знает и вложенные вызовы, и
                // «Новый Тип(…)» (OperatorStyleCreator), и позиции запятых с учётом
                // вложенности, строк и комментариев. Свой сбор ниже — только для промаха
                // EDT (Error-страницы вместо страниц автодополнения, напр. Найти()).
                Object stockInfo = stockParameterInfo(handlerRef, resource, caret);
                if (stockInfo != null)
                {
                    // Поле «Выражение» инспектора: текст обёрнут искусственным вызовом
                    // Строка(…). Проверяем по границам самого показа, а не по своему
                    // разбору — показывать собираемся именно его.
                    Object firstPos = Global.getField(stockInfo, "firstAvailablePosition"); //$NON-NLS-1$
                    if (expressionStart >= 0 && firstPos instanceof Integer first
                        && first.intValue() < expressionStart)
                    {
                        return Boolean.FALSE;
                    }
                    if (hasParamInfoPages(stockInfo))
                    {
                        boolean stockShown = showParamInfoViaHandler(handlerRef, viewer, stockInfo,
                            site, true, true);
                        if (stockShown)
                            return Boolean.TRUE;
                    }
                }

                RecoveredParamHint recovered = recoverParamHint(resource, caret, expressionStart,
                    documentation, languageProvider);
                if (recovered == null)
                    return Boolean.FALSE;
                Object info = recovered.info;
                boolean realHandlerClass = PARAM_HOVER_HANDLER_CLASS.equals(
                    handlerRef.getClass().getName());
                boolean shown = showParamInfoViaHandler(handlerRef, viewer, info, site,
                    realHandlerClass, true);
                boolean viaHandler = shown;
                if (!shown)
                {
                    shown = showParamHintControlDirect(viewer, recovered.documentation,
                        recovered.languageProvider, site, recovered.pages, recovered.paramNumber,
                        recovered.siteInfo);
                }
                return Boolean.valueOf(shown);
            });
            return Boolean.TRUE.equals(opened);
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    /**
     * Только Find-miss: e4 {@code lookUpHandler} → реальный handler с полями.
     * Общий {@link #resolveInvocationParametersHoverHandler} не меняем.
     */
    private static Object resolveParamHoverHandlerForMiss()
    {
        try
        {
            Object context = null;
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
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
                Object leaf = Global.invoke(context, "getActiveLeaf"); //$NON-NLS-1$
                Object fromType = findHandlerInEclipseContext(leaf != null ? leaf : context);
                if (fromType != null)
                    return fromType;
                Class<?> impl = Class.forName(
                    "org.eclipse.e4.core.commands.internal.HandlerServiceImpl"); //$NON-NLS-1$
                java.lang.reflect.Method lookUp = impl.getMethod("lookUpHandler", //$NON-NLS-1$
                    Class.forName("org.eclipse.e4.core.contexts.IEclipseContext"), //$NON-NLS-1$
                    String.class);
                Object lookupCtx = leaf != null ? leaf : context;
                Object h = lookUp.invoke(null, lookupCtx, INVOCATION_PARAMETERS_HOVER_COMMAND);
                Object unwrapped = unwrapParamHoverHandler(h);
                if (isRealParamHoverHandler(unwrapped))
                    return unwrapped;
                java.lang.reflect.Method get =
                    context.getClass().getMethod("get", String.class); //$NON-NLS-1$
                Object direct = get.invoke(lookupCtx,
                    "handler::" + INVOCATION_PARAMETERS_HOVER_COMMAND); //$NON-NLS-1$
                unwrapped = unwrapParamHoverHandler(direct);
                if (isRealParamHoverHandler(unwrapped))
                    return unwrapped;
            }
        }
        catch (Exception ignored)
        {
        }
        Object stock = unwrapParamHoverHandler(resolveInvocationParametersHoverHandler());
        if (isRealParamHoverHandler(stock))
            return stock;
        // В диалоге (инспектор, свойства точки останова) у команды нет активного
        // контекста, и e4 отдаёт обёртку либо ничего. Настоящий экземпляр создаём сами
        // тем же механизмом, что и платформа — с внедрением зависимостей из контекста.
        Object made = makeParamHoverHandler();
        return made != null ? made : stock;
    }


    /**
     * Двигает границы показанной подсказки параметров вслед за правкой текста.
     *
     * <p>Штатный {@code ParameterInfo} считается один раз в момент показа:
     * {@code firstAvailablePosition}, {@code lastAvailablePosition} и позиции запятых
     * фиксированы. Пока пользователь набирает аргументы, вызов растёт, а границы — нет,
     * и {@code CustomCaretListener} на первой же запятой видит каретку за
     * {@code lastAvailablePosition} и закрывает подсказку. В редакторе модуля этого не
     * заметно: там висит подсказка LinkedMode, чьи позиции двигает position updater.
     *
     * @param offset смещение правки в документе
     * @param removed сколько символов удалено
     * @param inserted вставленный текст (может быть пустым)
     */
    /**
     * То же, но с виджетом: границы правим у того {@code CustomCaretListener}, который
     * реально висит на этом редакторе. Через обработчик их не найти — в диалоге точки
     * останова подсказку ведёт экземпляр EDT, а не наш (в логе это было видно как полное
     * отсутствие {@code bounds.adjust}).
     */
    static void adjustParamHintBounds(org.eclipse.swt.custom.StyledText widget, int offset,
        int removed, String inserted)
    {
        adjustParamHintBounds(widget, null, offset, removed, inserted);
    }

    static void adjustParamHintBounds(org.eclipse.swt.custom.StyledText widget, IDocument document,
        int offset, int removed, String inserted)
    {
        int adjusted = 0;
        try
        {
            if (widget != null && !widget.isDisposed())
            {
                for (org.eclipse.swt.widgets.Listener listener
                    : widget.getListeners(org.eclipse.swt.custom.ST.CaretMoved))
                {
                    Object typed = Global.unwrapTypedListener(listener);
                    if (typed == null
                        || !typed.getClass().getName().endsWith("CustomCaretListener")) //$NON-NLS-1$
                        continue;
                    Object info = Global.getField(typed, "info"); //$NON-NLS-1$
                    if (shiftParamInfoBounds(info, document, offset, removed, inserted))
                    {
                        adjusted++;
                        includeClosingParen(info, document);
                        rememberParamIndexAfterEdit(widget, info,
                            offset + (inserted != null ? inserted.length() : 0));
                    }
                }
            }
        }
        catch (Exception | LinkageError ignored)
        {
        }
        if (adjusted == 0)
            adjustParamHintBounds(offset, removed, inserted);
    }

    private static void rememberParamIndexAfterEdit(StyledText widget, Object info, int caret)
    {
        if (widget == null || widget.isDisposed() || info == null)
            return;
        Object commasObj = Global.getField(info, "commaPosition"); //$NON-NLS-1$
        if (!(commasObj instanceof List<?> commas))
            return;
        int index = 0;
        for (Object value : commas)
        {
            if (value instanceof Integer comma && comma.intValue() < caret)
                index++;
        }
        widget.setData(PENDING_PARAM_INDEX_MARK, new ParamIndexAtCaret(caret, index));
    }

    /**
     * Приводит {@code lastAvailablePosition} к позиции сразу ЗА закрывающей скобкой.
     *
     * <p>Штатный {@code CustomCaretListener} держит подсказку, пока
     * {@code first <= каретка < last}. Значит последняя допустимая позиция каретки —
     * ровно перед {@code )}, и граница-исключение должна быть на единицу больше, чем
     * смещение самой {@code )}. Показанная подсказка приходит с границей, указывающей
     * НА скобку: в логе 13.09 для {@code Добавить("сол",)} было {@code [209,215)} при
     * {@code )} на 215 — то есть каретка между {@code ,} и {@code )} уже считалась
     * вышедшей за вызов, и подсказка закрывалась на первом же движении каретки.
     * Удаление запятой этот случай и ловило: границы уезжали на 214, каретка вставала
     * ровно на 214, и {@code caretMoved} звал {@code dispose}.
     *
     * @param info штатный {@code ParameterInfo} показанной подсказки
     * @param document модельный документ редактора или {@code null}, если он недоступен
     */
    private static void includeClosingParen(Object info, IDocument document)
    {
        if (info == null || document == null)
            return;
        try
        {
            if (!(Global.getField(info, "lastAvailablePosition") instanceof Integer last)) //$NON-NLS-1$
                return;
            int at = last.intValue();
            if (at < 0 || at >= document.getLength() || document.getChar(at) != ')')
                return;
            Global.setFieldForce(info, "lastAvailablePosition", Integer.valueOf(at + 1)); //$NON-NLS-1$
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /**
     * То же для только что показанной подсказки: границы считает EDT, и каретка сразу
     * после показа может стоять ровно на {@code lastAvailablePosition}.
     */
    static void includeClosingParen(org.eclipse.swt.custom.StyledText widget, IDocument document)
    {
        if (widget == null || widget.isDisposed() || document == null)
            return;
        try
        {
            for (org.eclipse.swt.widgets.Listener listener
                : widget.getListeners(org.eclipse.swt.custom.ST.CaretMoved))
            {
                Object typed = Global.unwrapTypedListener(listener);
                if (typed == null
                    || !typed.getClass().getName().endsWith("CustomCaretListener")) //$NON-NLS-1$
                    continue;
                includeClosingParen(Global.getField(typed, "info"), document); //$NON-NLS-1$
            }
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    static void adjustParamHintBounds(int offset, int removed, String inserted)
    {
        try
        {
            // Показать подсказку мог как наш экземпляр обработчика, так и штатный
            // (в диалоге точки останова команду выполняет EDT). Берём тот, у которого
            // окно действительно открыто, иначе границы правились бы у чужого.
            Object handler = madeParamHoverHandler;
            if (!isRealParamHoverHandler(handler)
                || Global.getField(handler, "infoControl") == null) //$NON-NLS-1$
                handler = resolveParamHoverHandlerForMiss();
            if (!isRealParamHoverHandler(handler)
                || Global.getField(handler, "infoControl") == null) //$NON-NLS-1$
                return;
            Object listener = Global.getField(handler, "caretListener"); //$NON-NLS-1$
            Object info = listener == null ? null : Global.getField(listener, "info"); //$NON-NLS-1$
            shiftParamInfoBounds(info, null, offset, removed, inserted);
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /** Сдвигает границы вызова и позиции запятых в {@code ParameterInfo}. */
    private static boolean shiftParamInfoBounds(Object info, IDocument document, int offset,
        int removed, String inserted)
    {
        if (info == null)
            return false;
        if (stockPositionUpdaterOwns(info, document))
        {
            // Штатный CustomPositionUpdater (его ставит showControlInfo на документ)
            // уже сдвинул lastAvailablePosition и пересчитал commaPosition по тексту.
            // Свой сдвиг поверх давал двойной: при вставке границы расползались, при
            // удалении сжимались вдвое — каретка попадала ровно в lastAvailablePosition,
            // и штатный CustomCaretListener закрывал подсказку.
            return true;
        }
        if (!(Global.getField(info, "firstAvailablePosition") instanceof Integer first) //$NON-NLS-1$
            || !(Global.getField(info, "lastAvailablePosition") instanceof Integer last)) //$NON-NLS-1$
            return false;
        int added = inserted == null ? 0 : inserted.length();
        int delta = added - removed;
        if (offset > last.intValue())
            return false;
        int newFirst = offset < first.intValue() ? first.intValue() + delta : first.intValue();
        int newLast = last.intValue() + delta;
        Global.setFieldForce(info, "firstAvailablePosition", Integer.valueOf(newFirst)); //$NON-NLS-1$
        Global.setFieldForce(info, "lastAvailablePosition", Integer.valueOf(newLast)); //$NON-NLS-1$
        shiftCommaPositions(info, offset, removed, inserted, delta);
        return true;
    }

    /**
     * Есть ли у этого {@code ParameterInfo} штатный {@code CustomPositionUpdater}.
     * Он зарегистрирован на документе и сам ведёт границы вызова, поэтому наш сдвиг для
     * такой подсказки не нужен — он был бы вторым.
     *
     * <p>Сначала ищем прямо среди position updater'ов документа: подсказку мог показать
     * не тот экземпляр обработчика, до которого мы дотягиваемся (команда через
     * {@code WorkbenchHandlerServiceHandler}), и проверка только по обработчику
     * отвечала «нет» — границы сдвигались дважды на каждый символ, и подсказка
     * переставала закрываться при выходе каретки из вызова (issue 609).
     */
    private static boolean stockPositionUpdaterOwns(Object info, IDocument document)
    {
        if (info == null)
            return false;
        if (document != null)
        {
            try
            {
                for (org.eclipse.jface.text.IPositionUpdater updater : document.getPositionUpdaters())
                {
                    if (updater != null
                        && updater.getClass().getName().endsWith("CustomPositionUpdater") //$NON-NLS-1$
                        && Global.getField(updater, "info") == info) //$NON-NLS-1$
                        return true;
                }
            }
            catch (Exception | LinkageError ignored)
            {
            }
        }
        Object handler = madeParamHoverHandler;
        if (stockUpdaterInfo(handler) == info)
            return true;
        return stockUpdaterInfo(resolveParamHoverHandlerForMiss()) == info;
    }

    private static Object stockUpdaterInfo(Object handler)
    {
        if (!isRealParamHoverHandler(handler))
            return null;
        Object updater = Global.getField(handler, "updater"); //$NON-NLS-1$
        return updater == null ? null : Global.getField(updater, "info"); //$NON-NLS-1$
    }

    private static void shiftCommaPositions(Object info, int offset, int removed, String inserted,
        int delta)
    {
        if (!(Global.getField(info, "commaPosition") instanceof java.util.List<?> raw)) //$NON-NLS-1$
            return;
        @SuppressWarnings("unchecked")
        java.util.List<Integer> commas = (java.util.List<Integer>)raw;
        for (int i = 0; i < commas.size(); i++)
        {
            Integer at = commas.get(i);
            if (at == null)
                continue;
            if (at.intValue() >= offset + removed)
                commas.set(i, Integer.valueOf(at.intValue() + delta));
        }
        if (removed > 0)
            commas.removeIf(at -> at != null && at.intValue() >= offset && at.intValue() < offset + removed);
        if (inserted == null)
            return;
        for (int i = 0; i < inserted.length(); i++)
        {
            if (inserted.charAt(i) != ',')
                continue;
            int at = offset + i;
            if (!commas.contains(Integer.valueOf(at)))
                commas.add(Integer.valueOf(at));
        }
        commas.sort(null);
    }

    /**
     * Ставит окно подсказки на место после загрузки содержимого.
     *
     * <p>{@code ParametersHoverInfoControl.updateSize()} считает точку как
     * {@code anchor.y - size.y}, то есть поднимает окно над кареткой на его собственную
     * высоту. При нашем показе окно создаётся заново, и в момент расчёта {@code Browser}
     * ещё пуст: высота почти нулевая, окно оказывается у каретки снизу. При Ctrl+Shift+Space
     * окно к этому моменту уже с содержимым, поэтому встаёт сверху. Повторяем расчёт, когда
     * содержимое загружено.
     */
    /**
     * Пересчитать положение уже показанной подсказки, кем бы она ни была показана —
     * нашим путём или штатной командой. Без этого окно остаётся там, где его поставили
     * при нулевой высоте пустого {@code Browser}, то есть снизу от каретки.
     */
    static void repositionShownParamHint()
    {
        Object handler = madeParamHoverHandler;
        if (!isRealParamHoverHandler(handler)
            || Global.getField(handler, "infoControl") == null) //$NON-NLS-1$
            handler = resolveParamHoverHandlerForMiss();
        if (isRealParamHoverHandler(handler))
            repositionParamHintWhenReady(handler);


    }

    static void repositionParamHintWhenReady(Object handler)
    {
        try
        {
            Object control = handler == null ? null : Global.getField(handler, "infoControl"); //$NON-NLS-1$
            if (control == null)
                return;
            Display display = Display.getCurrent();
            if (display == null || display.isDisposed())
                return;
            Browser browser = findParamHintBrowser(control);
            if (browser != null && !browser.isDisposed())
            {
                browser.addProgressListener(org.eclipse.swt.browser.ProgressListener
                    .completedAdapter(event -> updateParamHintSize(control)));
            }
            // Запасные такты: completed мог уже пройти, а размер ещё не применён.
            display.timerExec(0, () -> updateParamHintSize(control));
            display.timerExec(80, () -> updateParamHintSize(control));
            display.timerExec(200, () -> updateParamHintSize(control));
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /**
     * Замена штатному {@code ParametersHoverInfoControl.updateSize()}.
     * <p>
     * Штатный метод ставит размер (сохранённые границы либо
     * {@code computeSizeConstraints}) и тут же пересчитывает по нему положение. Пока
     * {@code Browser} не готов (холодный WebView2) или в настройках лежит гигант прошлого
     * сеанса, размер выходит гигантским, и штатный {@code computeLocation} не находит
     * места ни сверху, ни справа — окно уезжает к левому краю монитора, то есть в
     * навигатор. Окно к этому моменту уже видимо, а зовём мы пересчёт несколько раз
     * (такты после показа, каждый Progress) — отсюда гигантское мигающее окно в
     * навигаторе при вводе в поле выражения.
     * <p>
     * Считаем то же самое сами: размер по тем же правилам, но с ограничением гиганта,
     * положение — у каретки поля выражения или редактора. Промежуточной (неверной)
     * геометрии не возникает вовсе.
     */
    private static void updateParamHintSize(Object control)
    {
        try
        {
            if (control == null)
                return;
            Object shown = Global.invoke(control, "isVisible"); //$NON-NLS-1$
            if (shown instanceof Boolean visible && !visible.booleanValue())
                return;
            Object infoControl = Global.invoke(control, "getControl"); //$NON-NLS-1$
            if (infoControl == null)
                return;
            Object shellObj = Global.invoke(infoControl, "getShell"); //$NON-NLS-1$
            if (!(shellObj instanceof Shell shell) || shell.isDisposed())
                return;
            Point intended = resolveParamHintIntendedSize(control, infoControl, shell);
            boolean resized = false;
            if (intended != null && intended.x > 0 && intended.y > 0)
            {
                // Размер сверяем тем же способом, что и size-guard (getBounds контрола,
                // не shell): иначе расхождение в рамку окна давало бы setSize на каждый
                // Progress, то есть вспышку при каждой смене параметра.
                Object boundsObj = Global.invoke(infoControl, "getBounds"); //$NON-NLS-1$
                Rectangle bounds = boundsObj instanceof Rectangle rect ? rect : shell.getBounds();
                Point current = new Point(bounds.width, bounds.height);
                if (Math.abs(current.x - intended.x) > SIZE_TOLERANCE_PX
                    || Math.abs(current.y - intended.y) > SIZE_TOLERANCE_PX)
                {
                    Global.invokeVoid(infoControl, "setSize", //$NON-NLS-1$
                        Integer.valueOf(intended.x), Integer.valueOf(intended.y));
                    resized = true;
                }
            }
            // Принудительно переносим только если сами меняли размер: тогда прежнее
            // положение посчитано по другому размеру. Иначе — по обычным правилам, иначе
            // окно ездило бы за кареткой при каждой смене параметра (вспышки в модуле).
            relocateNearParamHintAnchor(shell, paramHintAnchorWidget(control), resized);
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /**
     * Виджет, по каретке которого подсказку ставит штатный расчёт: поле {@code textViewer}
     * самого {@code ParametersHoverInfoControl}.
     * <p>
     * Брать «последнее активное поле выражения» здесь нельзя: инспектор отладки — панель,
     * а не диалог, и живёт рядом с редактором. Подсказка редактора модуля тогда встала бы
     * по каретке поля инспектора.
     */
    private static StyledText paramHintAnchorWidget(Object parametersHover)
    {
        if (parametersHover == null)
            return null;
        Object viewer = Global.getField(parametersHover, "textViewer"); //$NON-NLS-1$
        if (viewer instanceof ITextViewer textViewer)
        {
            StyledText st = textViewer.getTextWidget();
            if (st != null && !st.isDisposed())
                return st;
        }
        return null;
    }

    /** Перенос к каретке владельца подсказки; без него — к каретке активного поля/редактора. */
    private static boolean relocateNearParamHintAnchor(Shell shell, StyledText anchor,
        boolean force)
    {
        if (anchor != null && !anchor.isDisposed())
            return relocateParamHintShellNearCaret(shell, anchor, force);
        return relocateParamHintShellNearCaret(shell, force);
    }

    private static Browser findParamHintBrowser(Object control)
    {
        Object inner = Global.getField(control, "infoControl"); //$NON-NLS-1$
        if (inner instanceof org.eclipse.jface.text.IInformationControl information)
            return IrBslHoverHtml.findControlBrowser(information);
        return null;
    }

    /**
     * Показана ли подсказка, открытая через штатный {@code InvocationParametersHoverHandler}
     * — то есть с его {@code CustomCaretListener} (подсветка параметра и автозакрытие).
     * Подсказку LinkedMode снимаем только когда эта уже на экране, иначе пользователь
     * остаётся вообще без подсказки.
     */
    static boolean isHandlerParamHintVisible()
    {
        try
        {
            Object handler = madeParamHoverHandler;
            if (isRealParamHoverHandler(handler)
                && Global.getField(handler, "infoControl") != null) //$NON-NLS-1$
                return true;
            handler = resolveParamHoverHandlerForMiss();
            return isRealParamHoverHandler(handler)
                && Global.getField(handler, "infoControl") != null; //$NON-NLS-1$
        }
        catch (Exception | LinkageError e)
        {
            return false;
        }
    }

    /** Созданный нами экземпляр штатного обработчика подсказки параметров. */
    private static volatile Object madeParamHoverHandler;

    private static Object makeParamHoverHandler()
    {
        Object cached = madeParamHoverHandler;
        if (cached != null)
            return cached;
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null)
                return null;
            Class<?> ctxClass = Class.forName("org.eclipse.e4.core.contexts.IEclipseContext"); //$NON-NLS-1$
            Object context = window.getService(ctxClass);
            if (context == null)
                return null;
            Class<?> factory =
                Class.forName("org.eclipse.e4.core.contexts.ContextInjectionFactory"); //$NON-NLS-1$
            java.lang.reflect.Method make = factory.getMethod("make", Class.class, ctxClass); //$NON-NLS-1$
            Object handler = make.invoke(null, Class.forName(PARAM_HOVER_HANDLER_CLASS), context);
            if (!isRealParamHoverHandler(handler))
                return null;
            madeParamHoverHandler = handler;
            return handler;
        }
        catch (Exception | LinkageError e)
        {
            return null;
        }
    }

    /** e4/Command часто отдают обёртку — достаём реальный handler (только Find-miss). */
    private static Object unwrapParamHoverHandler(Object handler)
    {
        if (handler == null)
            return null;
        Object cur = handler;
        for (int depth = 0; depth < 8 && cur != null; depth++)
        {
            if (PARAM_HOVER_HANDLER_CLASS.equals(cur.getClass().getName()))
                return cur;
            Object next = Global.getField(cur, "handler"); //$NON-NLS-1$
            if (next == null)
                next = Global.getField(cur, "delegate"); //$NON-NLS-1$
            if (next == null)
                next = Global.getField(cur, "proxiedHandler"); //$NON-NLS-1$
            if (next == null)
                next = Global.getField(cur, "object"); //$NON-NLS-1$
            if (next == null)
                next = Global.getField(cur, "instance"); //$NON-NLS-1$
            if (next == null || next == cur)
                break;
            cur = next;
        }
        for (Class<?> c = handler.getClass(); c != null && c != Object.class; c = c.getSuperclass())
        {
            java.lang.reflect.Field[] fields;
            try
            {
                fields = c.getDeclaredFields();
            }
            catch (Exception ex)
            {
                break;
            }
            for (java.lang.reflect.Field f : fields)
            {
                try
                {
                    f.setAccessible(true);
                    Object v = f.get(handler);
                    if (v != null && PARAM_HOVER_HANDLER_CLASS.equals(v.getClass().getName()))
                        return v;
                }
                catch (Exception ignored)
                {
                }
            }
        }
        return handler;
    }

    private static boolean isRealParamHoverHandler(Object handler)
    {
        return handler != null && PARAM_HOVER_HANDLER_CLASS.equals(handler.getClass().getName());
    }

    /** Реальный handler живёт в e4-контексте, не в поле WorkbenchHandlerServiceHandler. */
    private static Object findHandlerInEclipseContext(Object context)
    {
        if (context == null)
            return null;
        try
        {
            Class<?> handlerClass = Class.forName(PARAM_HOVER_HANDLER_CLASS);
            Object cur = context;
            for (int depth = 0; depth < 10 && cur != null; depth++)
            {
                Object byType = Global.invoke(cur, "get", handlerClass); //$NON-NLS-1$
                if (isRealParamHoverHandler(byType))
                    return byType;
                Object byName = Global.invoke(cur, "get", PARAM_HOVER_HANDLER_CLASS); //$NON-NLS-1$
                if (isRealParamHoverHandler(byName))
                    return byName;
                cur = Global.invoke(cur, "getParent"); //$NON-NLS-1$
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /**
     * Запасной показ без showControlInfo. Esc — Browser/Shell + KeyAdapter на редакторе.
     * <p>
     * Контрол создаём сами, поэтому штатных {@code CustomCaretListener} и
     * {@code CustomPositionUpdater} у него нет: закрытие по выходу каретки надо
     * ставить здесь же, иначе подсказка висит до Esc.
     */
    private static boolean showParamHintControlDirect(ITextViewer viewer, Object documentation,
        Object languageProvider, org.eclipse.ui.IWorkbenchSite site, List<Object> pages,
        int paramNumber, CallSiteInfo siteInfo)
    {
        try
        {
            if (viewer == null || documentation == null || pages == null || pages.isEmpty())
                return false;
            Class<?> controlClass = Class.forName(PARAMETERS_HOVER_CLASS);
            Object control = null;
            for (java.lang.reflect.Constructor<?> ctor : controlClass.getDeclaredConstructors())
            {
                if (ctor.getParameterCount() != 4)
                    continue;
                try
                {
                    ctor.setAccessible(true);
                    control = ctor.newInstance(viewer, documentation, languageProvider, site);
                    break;
                }
                catch (Exception ignored)
                {
                }
            }
            if (control == null)
                return false;
            Global.invoke(control, "showPage", pages, //$NON-NLS-1$
                Integer.valueOf(paramNumber), Integer.valueOf(0));
            Object handler = resolveParamHoverHandlerForMiss();
            if (handler != null && PARAM_HOVER_HANDLER_CLASS.equals(handler.getClass().getName()))
                Global.setFieldForce(handler, "infoControl", control); //$NON-NLS-1$
            installDirectParamHintCaretClose(viewer, control, siteInfo);
            installDirectParamHintEscClose(viewer, control);
            ensureParamHintCloseButtonOnHover(control);
            tryModifyFindMissBrowser(control);
            return true;
        }
        catch (Exception ex)
        {
            return false;
        }
    }

    /**
     * Find-miss only: один immediate tryModify + ProgressListener на этот browser
     * (без Display.timerExec — иначе гонка с основным режимом).
     */
    private static void tryModifyFindMissBrowser(Object parametersHover)
    {
        Browser browser = findFindMissBrowser(parametersHover);
        if (browser == null || browser.isDisposed())
            return;
        if (browser.getData(FIND_MISS_COMFORT_PROGRESS) == null)
        {
            browser.setData(FIND_MISS_COMFORT_PROGRESS, Boolean.TRUE);
            browser.addProgressListener(new ProgressListener()
            {
                @Override
                public void completed(ProgressEvent event)
                {
                    tryModifyBrowserHtml(browser);
                }

                @Override
                public void changed(ProgressEvent event)
                {
                }
            });
        }
        tryModifyBrowserHtml(browser);
    }

    /**
     * Размер сохраняем сразу при скрытии/закрытии, в том числе при выходе из EDT.
     * После штатного сохранения также проверяем границы в настройках EDT.
     */
    private static void ensureSavedBoundsRepairOnClose(Shell shell, Object hover)
    {
        if (shell == null || shell.isDisposed() || hover == null
            || shell.getData(SAVED_BOUNDS_CLOSE_MARK) != null)
            return;
        shell.setData(SAVED_BOUNDS_CLOSE_MARK, Boolean.TRUE);
        SavedBounds.restoreSize(hover);
        Display display = shell.getDisplay();
        shell.addListener(SWT.Hide, event -> SavedBounds.remember(hover, shell));
        shell.addListener(SWT.Dispose, event ->
        {
            SavedBounds.remember(hover, shell);
            if (display != null && !display.isDisposed())
                display.asyncExec(() -> SavedBounds.repair(null));
        });
    }

    /** @return {@code true}, если размер действительно уменьшили */
    private static boolean constrainParamHintSize(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return false;
        Object hover = findParametersHover(browser);
        if (hover == null)
            return false;
        Object infoControl = Global.invoke(hover, "getControl"); //$NON-NLS-1$
        if (infoControl == null)
            return false;
        Object shellObj = Global.invoke(infoControl, "getShell"); //$NON-NLS-1$
        if (!(shellObj instanceof Shell shell) || shell.isDisposed())
            return false;
        Point intended = resolveParamHintIntendedSize(hover, infoControl, shell);
        if (intended == null || intended.x <= 0 || intended.y <= 0)
            return false;
        Rectangle current;
        Object boundsObj = Global.invoke(infoControl, "getBounds"); //$NON-NLS-1$
        if (boundsObj instanceof Rectangle rect)
            current = rect;
        else
            current = shell.getBounds();
        if (current.width <= intended.x + SIZE_TOLERANCE_PX
            && current.height <= intended.y + SIZE_TOLERANCE_PX)
        {
            return false;
        }
        Global.invokeVoid(infoControl, "setSize", //$NON-NLS-1$
            Integer.valueOf(intended.x), Integer.valueOf(intended.y));
        return true;
    }

    private static Point resolveParamHintIntendedSize(Object hover, Object infoControl,
        Shell shell)
    {
        Point def = computeParamHintDefaultSize(infoControl);
        Point saved = null;
        Object loaded = Global.invoke(hover, "loadBounds"); //$NON-NLS-1$
        if (loaded instanceof Point point && point.x > 0 && point.y > 0)
            saved = point;
        Rectangle monitor = paramHintMonitorClient(shell);
        Point intended = saved != null ? saved : def;
        if (intended != null && isGiantParamHintSize(intended, def, monitor))
            intended = def;
        if (intended != null && isGiantParamHintSize(intended, def, monitor))
            intended = clampParamHintToMonitor(intended, monitor);
        return intended;
    }

    private static Point computeParamHintDefaultSize(Object infoControl)
    {
        int widthChars = 60;
        int heightChars = 7;
        try
        {
            Class<?> type = Class.forName(PARAMETERS_HOVER_CLASS);
            Object widthObj = type.getField("WIDTH_IN_CHAR").get(null); //$NON-NLS-1$
            Object heightObj = type.getField("HEIGHT_IN_CHAR").get(null); //$NON-NLS-1$
            if (widthObj instanceof Integer width)
                widthChars = width.intValue();
            if (heightObj instanceof Integer height)
                heightChars = height.intValue();
        }
        catch (Exception ignored)
        {
        }
        Object computed = Global.invoke(infoControl, "computeSizeConstraints", //$NON-NLS-1$
            Integer.valueOf(widthChars), Integer.valueOf(heightChars));
        if (computed instanceof Point point && point.x > 0 && point.y > 0)
            return point;
        return new Point(Math.max(80, widthChars * 8), Math.max(50, heightChars * 18));
    }

    private static boolean isGiantParamHintSize(Point size, Point def, Rectangle monitor)
    {
        if (size == null)
            return false;
        if (SavedBounds.isRemembered(size))
            return false;
        int maxW = 900;
        int maxH = 500;
        if (def != null)
        {
            maxW = def.x * 3;
            maxH = def.y * 5;
        }
        if (monitor != null && monitor.width > 0 && monitor.height > 0)
        {
            maxW = Math.min(maxW, monitor.width / 2);
            maxH = Math.min(maxH, monitor.height * 2 / 5);
        }
        if (def != null)
        {
            maxW = Math.max(maxW, def.x);
            maxH = Math.max(maxH, def.y);
        }
        return size.x > maxW || size.y > maxH;
    }

    private static Point clampParamHintToMonitor(Point size, Rectangle monitor)
    {
        if (size == null)
            return null;
        if (monitor == null || monitor.width <= 0 || monitor.height <= 0)
            return new Point(Math.min(size.x, 900), Math.min(size.y, 500));
        return new Point(
            Math.min(size.x, Math.max(80, monitor.width / 2)),
            Math.min(size.y, Math.max(50, monitor.height * 2 / 5)));
    }

    private static Rectangle paramHintMonitorClient(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return null;
        Monitor monitor = shell.getMonitor();
        if (monitor == null)
        {
            Display display = shell.getDisplay();
            if (display != null && !display.isDisposed())
                monitor = display.getPrimaryMonitor();
        }
        return monitor != null ? monitor.getClientArea() : null;
    }

    private static Browser findFindMissBrowser(Object parametersHover)
    {
        if (parametersHover == null)
            return null;
        try
        {
            Object b = Global.invoke(parametersHover, "getBrowser"); //$NON-NLS-1$
            if (b instanceof Browser br)
                return br;
            Object control = Global.invoke(parametersHover, "getControl"); //$NON-NLS-1$
            Object fb = Global.getField(control, "fBrowser"); //$NON-NLS-1$
            if (fb instanceof Browser br2)
                return br2;
            Object shell = Global.invoke(parametersHover, "getShell"); //$NON-NLS-1$
            if (shell instanceof Shell s)
                return IrBslHoverHtml.findControlBrowser(s);
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /**
     * Закрытие подсказки запасного пути при выходе каретки за скобки её вызова —
     * то, что штатно делает {@code CustomCaretListener}, которого у самодельного
     * контрола нет.
     * <p>
     * Границы держим в {@link Position} документа: документ сам сдвигает её при
     * правке текста, поэтому отдельный аналог {@code CustomPositionUpdater} не
     * нужен. Смещение каретки берём из события и переводим виджет→модель:
     * {@code viewer.getSelectedRange()} в этот момент ещё показывает прошлую
     * позицию.
     */
    private static void installDirectParamHintCaretClose(ITextViewer viewer, Object control,
        CallSiteInfo siteInfo)
    {
        if (viewer == null || control == null || siteInfo == null)
            return;
        StyledText widget = viewer.getTextWidget();
        IDocument document = viewer.getDocument();
        if (widget == null || widget.isDisposed() || document == null)
            return;
        int first = Math.max(0, siteInfo.methodAccessEnd);
        Position area = new Position(first, Math.max(0, siteInfo.callEnd - first));
        try
        {
            document.addPosition(area);
        }
        catch (BadLocationException ex)
        {
            return;
        }
        AtomicBoolean closed = new AtomicBoolean();
        CaretListener caretListener = new CaretListener()
        {
            @Override
            public void caretMoved(CaretEvent event)
            {
                if (closed.get() || tormozit.early.Activator.isProjectionCaretReset(event.caretOffset))
                    return;
                int caret = SmartContentAssistProcessor.widgetToModelOffset(viewer,
                    event.caretOffset);
                boolean inside = !area.isDeleted() && caret >= area.getOffset()
                    && caret < area.getOffset() + area.getLength();
                if (inside)
                    return;
                closed.set(true);
                Global.invoke(control, "dispose"); //$NON-NLS-1$
            }
        };
        widget.addCaretListener(caretListener);
        DisposeListener cleanup = e ->
        {
            closed.set(true);
            document.removePosition(area);
            if (!widget.isDisposed())
                widget.removeCaretListener(caretListener);
        };
        if (!Global.invokeVoid(control, "addDisposeListener", cleanup)) //$NON-NLS-1$
        {
            document.removePosition(area);
            widget.removeCaretListener(caretListener);
        }
    }

    private static void installDirectParamHintEscClose(ITextViewer viewer, Object control)
    {
        if (viewer == null || control == null)
            return;
        StyledText textWidget = viewer.getTextWidget();
        if (textWidget == null || textWidget.isDisposed())
            return;
        AtomicBoolean closed = new AtomicBoolean();
        Runnable disposeHint = () ->
        {
            if (!closed.compareAndSet(false, true))
                return;
            try
            {
                Global.invoke(control, "dispose"); //$NON-NLS-1$
            }
            catch (Exception ignored)
            {
            }
            try
            {
                Object handler = resolveParamHoverHandlerForMiss();
                if (handler != null)
                {
                    Object current = Global.getField(handler, "infoControl"); //$NON-NLS-1$
                    if (current == control)
                        Global.setFieldForce(handler, "infoControl", null); //$NON-NLS-1$
                }
            }
            catch (Exception ignored)
            {
            }
        };
        KeyAdapter editorEsc = new KeyAdapter()
        {
            @Override
            public void keyPressed(KeyEvent e)
            {
                if (e.keyCode != SWT.ESC)
                    return;
                disposeHint.run();
                e.doit = false;
            }
        };
        // Фокус обычно в Browser popup — KeyAdapter на редакторе не получает Esc.
        Listener popupEsc = (Event e) ->
        {
            if (e.type == SWT.KeyDown && e.keyCode == SWT.ESC)
            {
                disposeHint.run();
                e.doit = false;
            }
            else if (e.type == SWT.Traverse && e.detail == SWT.TRAVERSE_ESCAPE)
            {
                disposeHint.run();
                e.detail = SWT.TRAVERSE_NONE;
                e.doit = false;
            }
        };
        textWidget.addKeyListener(editorEsc);
        Browser browser = findFindMissBrowser(control);
        Shell shell = null;
        if (browser != null && !browser.isDisposed())
        {
            browser.addListener(SWT.KeyDown, popupEsc);
            browser.addListener(SWT.Traverse, popupEsc);
            shell = browser.getShell();
        }
        if (shell == null)
        {
            Object sh = Global.invoke(control, "getShell"); //$NON-NLS-1$
            if (sh instanceof Shell s)
                shell = s;
        }
        if (shell != null && !shell.isDisposed())
        {
            shell.addListener(SWT.KeyDown, popupEsc);
            shell.addListener(SWT.Traverse, popupEsc);
        }
        final Shell shellRef = shell;
        final Browser browserRef = browser;
        DisposeListener cleanup = e ->
        {
            closed.set(true);
            if (!textWidget.isDisposed())
                textWidget.removeKeyListener(editorEsc);
            if (browserRef != null && !browserRef.isDisposed())
            {
                browserRef.removeListener(SWT.KeyDown, popupEsc);
                browserRef.removeListener(SWT.Traverse, popupEsc);
            }
            if (shellRef != null && !shellRef.isDisposed())
            {
                shellRef.removeListener(SWT.KeyDown, popupEsc);
                shellRef.removeListener(SWT.Traverse, popupEsc);
            }
        };
        if (!Global.invokeVoid(control, "addDisposeListener", cleanup)) //$NON-NLS-1$
        {
            textWidget.removeKeyListener(editorEsc);
            if (browserRef != null && !browserRef.isDisposed())
            {
                browserRef.removeListener(SWT.KeyDown, popupEsc);
                browserRef.removeListener(SWT.Traverse, popupEsc);
            }
            if (shellRef != null && !shellRef.isDisposed())
            {
                shellRef.removeListener(SWT.KeyDown, popupEsc);
                shellRef.removeListener(SWT.Traverse, popupEsc);
            }
        }
    }

    private static Invocation findInvocationNear(EObject resolved)
    {
        for (EObject cur = resolved; cur != null; cur = cur.eContainer())
        {
            if (cur instanceof Invocation invocation)
                return invocation;
        }
        return null;
    }

    /**
     * Номер параметра у каретки для synthetic {@code ParameterInfo}: как EDT,
     * но по разделителям аргументов из узловой модели ({@link #argSeparatorOffsets}).
     */
    static int paramNumberLikeEdt(CallSiteInfo site, int caret)
    {
        if (site == null || caret < site.methodAccessEnd || caret >= site.callEnd)
            return -1;
        return paramNumberAt(site.separatorOffsets, caret);
    }

    /**
     * Вызов, к параметрам которого относится каретка.
     * <p>
     * Кандидат годится только если каретка внутри его скобок
     * ({@link CallSiteInfo#contains}) — то же условие, что у штатных
     * {@code inInvocationParameters}/{@code inCtorParameters}. Без этой проверки
     * каретка сразу после {@code Найти(} попадала на начало вложенного вызова
     * ({@code Найти(|ПолучитьСклонения…(…))}), Xtext резолвил именно вложенный, и
     * подсказка показывалась не для того метода. Первый найденный вызов остаётся
     * запасным ответом — на случай, когда границы посчитать не удалось.
     */
    static CallSiteInfo findCallSiteAt(XtextResource resource, int caret)
    {
        EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
        EObject obj = BslNodeLookup.containedAt(helper, resource, caret);
        if (obj == null && caret > 0)
            obj = BslNodeLookup.containedAt(helper, resource, caret - 1);
        CallSiteInfo fallback = null;
        for (EObject cur = obj; cur != null; cur = cur.eContainer())
        {
            CallSiteInfo site = null;
            if (cur instanceof Invocation invocation)
                site = callSiteForInvocation(invocation);
            else if (cur instanceof OperatorStyleCreator ctor)
                site = callSiteForOperatorCtor(ctor);
            if (site == null)
                continue;
            if (site.contains(caret))
                return site;
            if (fallback == null)
                fallback = site;
        }
        if (obj instanceof FeatureAccess && obj.eContainer() instanceof Invocation parentCall)
        {
            CallSiteInfo site = callSiteForInvocation(parentCall);
            if (site != null && site.contains(caret))
                return site;
            if (site != null && fallback == null)
                fallback = site;
        }
        CallSiteInfo fromNode = findCallSiteFromNodeModel(resource, caret);
        if (fromNode != null && fromNode.contains(caret))
            return fromNode;
        if (fallback != null)
            return fallback;
        return fromNode;
    }

    private static CallSiteInfo findCallSiteFromNodeModel(XtextResource resource, int caret)
    {
        if (resource.getParseResult() == null)
            return null;
        ICompositeNode root = resource.getParseResult().getRootNode();
        if (root == null)
            return null;
        INode leaf = BslNodeLookup.leafAt(root, caret);
        if (leaf == null && caret > 0)
            leaf = BslNodeLookup.leafAt(root, caret - 1);
        CallSiteInfo fallback = null;
        for (INode node = leaf; node != null; node = node.getParent())
        {
            EObject sem = node.getSemanticElement();
            CallSiteInfo site = null;
            if (sem instanceof Invocation invocation)
                site = callSiteForInvocation(invocation);
            else if (sem instanceof OperatorStyleCreator ctor)
                site = callSiteForOperatorCtor(ctor);
            if (site == null)
                continue;
            // См. findCallSiteAt: вложенный вызов, начинающийся ровно у каретки,
            // не должен перебивать внешний, в чьих скобках каретка стоит.
            if (site.contains(caret))
                return site;
            if (fallback == null)
                fallback = site;
        }
        return fallback;
    }

    private static CallSiteInfo callSiteForInvocation(Invocation invocation)
    {
        if (invocation == null)
            return null;
        List<INode> methodNodes = NodeModelUtils.findNodesForFeature(invocation,
            BslPackage.Literals.INVOCATION__METHOD_ACCESS);
        if (methodNodes == null || methodNodes.isEmpty())
            return null;
        ICompositeNode invNode = NodeModelUtils.findActualNodeFor(invocation);
        if (invNode == null)
            return null;
        // initialOffset как у штатного обработчика: смещение «(» самого вызова.
        return new CallSiteInfo(invocation, methodNodes.get(0).getTotalEndOffset(),
            invNode.getTotalEndOffset(), argSeparatorOffsets(invocation),
            methodNodes.get(0).getTotalEndOffset() - 1);
    }

    private static CallSiteInfo callSiteForOperatorCtor(OperatorStyleCreator ctor)
    {
        if (ctor == null)
            return null;
        List<INode> typeNodes = NodeModelUtils.findNodesForFeature(ctor,
            BslPackage.Literals.OPERATOR_STYLE_CREATOR__TYPE);
        if (typeNodes == null || typeNodes.isEmpty())
            return null;
        ICompositeNode ctorNode = NodeModelUtils.findActualNodeFor(ctor);
        if (ctorNode == null)
            return null;
        // У конструктора штатный обработчик берёт начало всего «Новый Тип(…)».
        return new CallSiteInfo(ctor, typeNodes.get(0).getTotalEndOffset(),
            ctorNode.getTotalEndOffset(), argSeparatorOffsets(ctor),
            ctorNode.getTotalOffset());
    }

    static final class CallSiteInfo
    {
        final int methodAccessEnd;
        final int callEnd;
        /** Смещения запятых самого вызова (узловая модель), для {@code commaPosition}. */
        final List<Integer> separatorOffsets;
        /** Сам вызов: подсказку строим по нему же, а не по отдельному поиску. */
        final EObject owner;
        /** {@code ParameterInfo.initialOffset}: у вызова «(», у конструктора — «Новый». */
        final int initialOffset;

        CallSiteInfo(EObject owner, int methodAccessEnd, int callEnd,
            List<Integer> separatorOffsets, int initialOffset)
        {
            this.owner = owner;
            this.methodAccessEnd = methodAccessEnd;
            this.callEnd = callEnd;
            this.initialOffset = initialOffset;
            this.separatorOffsets = separatorOffsets != null
                ? separatorOffsets : Collections.emptyList();
        }

        boolean contains(int offset)
        {
            return offset >= methodAccessEnd && offset < callEnd;
        }
    }

    /**
     * Кнопка закрытия на нижней ToolBarManager popup (иконка close_view Eclipse).
     * Идемпотентно: маркер на {@link ToolBar}.
     */
    private static void ensureParamHintCloseButton(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return;
        Object hover = findParametersHover(browser);
        if (hover != null)
            ensureParamHintCloseButtonOnHover(hover);
    }

    private static void ensureParamHintCloseButtonOnHover(Object parametersHover)
    {
        if (parametersHover == null)
            return;
        if (!PARAMETERS_HOVER_CLASS.equals(parametersHover.getClass().getName()))
            return;
        try
        {
            Object infoControl = Global.invoke(parametersHover, "getControl"); //$NON-NLS-1$
            if (infoControl == null)
                return;
            Object tbmObj = Global.getField(infoControl, "fToolBarManager"); //$NON-NLS-1$
            if (!(tbmObj instanceof ToolBarManager tbm))
                return;
            ToolBar toolBar = tbm.getControl();
            if (toolBar == null || toolBar.isDisposed())
                return;
            if (Boolean.TRUE.equals(toolBar.getData(CLOSE_TOOLBAR_MARK)))
                return;
            toolBar.setData(CLOSE_TOOLBAR_MARK, Boolean.TRUE);

            Action close = new Action()
            {
                @Override
                public void run()
                {
                    disposeParamHintControl(parametersHover);
                }
            };
            close.setImageDescriptor(closeViewImageDescriptor());
            close.setToolTipText("Закрыть" + Global.pluginSignForTooltip()); //$NON-NLS-1$
            tbm.add(new Separator());
            tbm.add(close);
            tbm.update(true);
        }
        catch (Exception ignored)
        {
        }
    }

    private static ImageDescriptor closeViewImageDescriptor()
    {
        try
        {
            Bundle bundle = Platform.getBundle("org.eclipse.ui"); //$NON-NLS-1$
            if (bundle != null)
            {
                URL url = FileLocator.find(bundle,
                    new Path("icons/full/elcl16/close_view.png"), null); //$NON-NLS-1$
                if (url != null)
                    return ImageDescriptor.createFromURL(url);
            }
        }
        catch (Exception ignored)
        {
        }
        return PlatformUI.getWorkbench().getSharedImages()
            .getImageDescriptor(ISharedImages.IMG_TOOL_DELETE);
    }

    private static void disposeParamHintControl(Object parametersHover)
    {
        if (parametersHover == null)
            return;
        try
        {
            Global.invoke(parametersHover, "dispose"); //$NON-NLS-1$
        }
        catch (Exception ignored)
        {
        }
        try
        {
            Object handler = resolveParamHoverHandlerForMiss();
            if (handler == null)
                handler = resolveInvocationParametersHoverHandler();
            if (handler != null)
            {
                Object current = Global.getField(handler, "infoControl"); //$NON-NLS-1$
                if (current == parametersHover)
                    Global.setFieldForce(handler, "infoControl", null); //$NON-NLS-1$
            }
        }
        catch (Exception ignored)
        {
        }
    }

    /** Закрыть видимые popup подсказки параметров (preShutdown). */
    public static void dismissAllVisible()
    {
        try
        {
            Object handler = resolveParamHoverHandlerForMiss();
            if (handler != null)
            {
                Object infoControl = Global.getField(handler, "infoControl"); //$NON-NLS-1$
                if (infoControl != null)
                    disposeParamHintControl(infoControl);
            }
        }
        catch (Exception ignored)
        {
        }
        try
        {
            Object handler = resolveInvocationParametersHoverHandler();
            if (handler != null)
            {
                Object infoControl = Global.getField(handler, "infoControl"); //$NON-NLS-1$
                if (infoControl != null)
                    disposeParamHintControl(infoControl);
            }
        }
        catch (Exception ignored)
        {
        }
        try
        {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            for (Shell shell : display.getShells())
            {
                if (shell == null || shell.isDisposed() || !shell.isVisible())
                    continue;
                Browser browser = IrBslHoverHtml.findControlBrowser(shell);
                if (browser == null || browser.isDisposed())
                    continue;
                String text = browser.getText();
                if (text != null && text.indexOf(HEADING_CLASS) >= 0)
                    shell.dispose();
            }
        }
        catch (Exception ignored)
        {
        }
    }

    /**
     * Координаты каретки в display уже согласованы с {@link StyledText} (не «левый край
     * экрана» при живом редакторе справа). Иначе штатный computeLocation сажает окно в
     * {@code (0,y)} — вспышка в навигаторе.
     */
    public static boolean isCaretDisplayReady(StyledText st)
    {
        Point caret = caretDisplayLocation(st);
        if (caret == null)
            return false;
        try
        {
            Point origin = st.toDisplay(0, 0);
            Rectangle client = st.getClientArea();
            if (client.width <= 0 || client.height <= 0)
                return false;
            // Каретка должна попадать в полосу виджета (± небольшой запас на строку).
            if (caret.x < origin.x - 20 || caret.x > origin.x + client.width + 40)
                return false;
            if (caret.y < origin.y - 20 || caret.y > origin.y + client.height + 40)
                return false;
            return true;
        }
        catch (Exception ignored)
        {
            return false;
        }
    }

    /**
     * Сжать гигантский shell (если раздут) и при необходимости перенести к каретке.
     * Порядок важен: relocate по гигантскому size уводит окно на левый край монитора.
     *
     * @return {@code true}, если размер или положение изменили
     */
    public static boolean ensureParamHintShellGeometry(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return false;
        ActiveEditor active = resolveParamHintEditor();
        StyledText st = active != null ? active.widget : null;
        return ensureParamHintShellGeometry(shell, st);
    }

    public static boolean ensureParamHintShellGeometry(Shell shell, StyledText st)
    {
        if (shell == null || shell.isDisposed())
            return false;
        // Сжали гиганта — прежнее положение считалось по гигантскому размеру и теперь
        // недействительно: окно стоит под кареткой (штатный computeLocation не нашёл
        // места сверху для гиганта). Переносим принудительно, не по признаку «далеко».
        boolean shrunk = constrainParamHintShellIfGiant(shell);
        boolean changed = shrunk;
        if (st != null && !st.isDisposed())
            changed |= relocateParamHintShellNearCaret(shell, st, shrunk);
        else
            changed |= relocateParamHintShellNearCaret(shell, shrunk);
        return changed;


    }

    /** Сжать shell подсказки, если он больше допустимого. Без продления size-guard. */
    public static boolean constrainParamHintShellIfGiant(Shell shell)
    {
        if (shell == null || shell.isDisposed())
            return false;
        Browser browser = IrBslHoverHtml.findControlBrowser(shell);
        if (browser != null && !browser.isDisposed())
        {
            Point before = shell.getSize();
            constrainParamHintSize(browser);
            Point after = shell.getSize();
            return after.x != before.x || after.y != before.y;
        }
        Point size = shell.getSize();
        Rectangle monitor = paramHintMonitorClient(shell);
        Point def = new Point(360, 105);
        if (!isGiantParamHintSize(size, def, monitor))
            return false;
        Point clamped = clampParamHintToMonitor(def, monitor);
        if (clamped == null)
            return false;
        shell.setSize(clamped);
        return true;
    }

    /**
     * Если shell подсказки далеко от каретки — перенести к каретке (как EDT
     * {@code ParametersHoverInfoControl.computeLocation}, но монитор от {@code StyledText}).
     *
     * @return {@code true}, если положение изменили
     */
    public static boolean relocateParamHintShellNearCaret(Shell shell)
    {
        return relocateParamHintShellNearCaret(shell, false);
    }

    public static boolean relocateParamHintShellNearCaret(Shell shell, boolean force)
    {
        if (shell == null || shell.isDisposed())
            return false;
        ActiveEditor active = resolveParamHintEditor();
        StyledText st = active != null ? active.widget : null;
        if (st == null || st.isDisposed())
            return false;
        return relocateParamHintShellNearCaret(shell, st, force);
    }

    public static boolean relocateParamHintShellNearCaret(Shell shell, StyledText st)
    {
        return relocateParamHintShellNearCaret(shell, st, false);
    }

    /**
     * @param force переносить, даже если окно рядом с кареткой: после сжатия гиганта и
     *            после штатного {@code updateSize} положение посчитано по чужому размеру
     *            — окно оказывается под кареткой вместо «над» или у левого края монитора
     */
    public static boolean relocateParamHintShellNearCaret(Shell shell, StyledText st,
        boolean force)
    {
        if (shell == null || shell.isDisposed() || st == null || st.isDisposed())
            return false;
        Point caret = caretDisplayLocation(st);
        if (caret == null)
        {
            return false;
        }
        Point size = shell.getSize();
        if (size.x < 50 || size.y < 20)
            size = new Point(360, 105);
        // Позицию считаем по нормальному размеру, не по гиганту — иначе x→левый край.
        // Размер здесь не трогаем (это не size-guard).
        Rectangle monitor = paramHintMonitorClient(shell);
        Point def = new Point(360, 105);
        if (isGiantParamHintSize(size, def, monitor))
        {
            Point clamped = clampParamHintToMonitor(def, monitor);
            if (clamped != null)
                size = clamped;
        }
        Point target = computeParamHintLocation(caret, size, st);
        if (target == null)
            return false;
        Point now = shell.getLocation();
        if (Math.abs(now.x - target.x) <= 8 && Math.abs(now.y - target.y) <= 8)
        {
            return false;
        }
        boolean far = Math.abs(now.x - caret.x) > 200 || Math.abs(now.y - caret.y) > 200
            || now.x <= 8;
        // Окно под кареткой, хотя место над ней есть: так штатный computeLocation сажает
        // подсказку, когда считает положение по ещё гигантскому размеру Browser.
        boolean wrongSide = now.y > caret.y && target.y + size.y <= caret.y;
        if (!far && !wrongSide && !force)
        {
            return false;
        }
        shell.setLocation(target);
        return true;
    }

    private static Point caretDisplayLocation(StyledText st)
    {
        if (st == null || st.isDisposed())
            return null;
        try
        {
            int caret = st.getCaretOffset();
            int len = st.getCharCount();
            if (caret < 0)
                return null;
            if (caret > len)
                caret = len;
            return st.toDisplay(st.getLocationAtOffset(caret));
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /** Как EDT {@code ParametersHoverInfoControl.computeLocation}, монитор — у виджета. */
    private static Point computeParamHintLocation(Point caretDisp, Point size, StyledText st)
    {
        if (caretDisp == null || size == null || st == null || st.isDisposed())
            return null;
        Point loc = new Point(caretDisp.x, caretDisp.y - size.y);
        Monitor monitor = st.getMonitor();
        if (monitor == null)
            return loc;
        Rectangle bounds = monitor.getClientArea();
        if (caretDisp.x + size.x > bounds.x + bounds.width)
        {
            int x = caretDisp.x > bounds.x + bounds.width
                ? bounds.x + bounds.width - size.x
                : caretDisp.x - size.x;
            loc = new Point(x, loc.y);
        }
        if (loc.x < bounds.x)
            loc = new Point(bounds.x, loc.y);
        if (caretDisp.y - size.y < bounds.y)
        {
            int line = 16;
            try
            {
                org.eclipse.swt.graphics.GC gc = new org.eclipse.swt.graphics.GC(st);
                try
                {
                    line = Math.max(12, gc.getFontMetrics().getHeight());
                }
                finally
                {
                    gc.dispose();
                }
            }
            catch (Exception ignored)
            {
            }
            loc = new Point(loc.x, caretDisp.y + line);
        }
        if (loc.y + size.y > bounds.y + bounds.height)
            loc = new Point(loc.x, Math.max(bounds.y, bounds.y + bounds.height - size.y));
        return loc;
    }

    /** Модифицировать HTML в браузере (сигнатура + формат строки типа). */
    private static void tryModifyBrowserHtml(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return;
        if (Boolean.TRUE.equals(MODIFY_IN_PROGRESS.get()))
            return;

        MODIFY_IN_PROGRESS.set(Boolean.TRUE);
        try
        {
            String html = browser.getText();
            if (browser.getData(CONSTRUCTOR_PAGE_MARK) != null)
            {
                Global.tempLog("bsl-parameter-variable", "browser=" + browser.getBrowserType() //$NON-NLS-1$ //$NON-NLS-2$
                    + " visible=" + browser.isVisible() //$NON-NLS-1$
                    + " htmlAfterLoad=" + (html != null && html.contains(CONSTRUCTOR_VARIABLE_ACTION)) //$NON-NLS-1$
                    + " parameterMarker=" + (html != null && html.contains(MetadataTypeMenu.CONSTRUCTOR_PARAMETER_ATTRIBUTE))); //$NON-NLS-1$
            }
            if (html == null || html.indexOf(HEADING_CLASS) < 0 || findParametersHover(browser) == null)
                return;

            ensureParamHintCloseButton(browser);
            ensureCurrentParamCaretSync(browser);
            ensureParameterBrowserFunction(browser);
            MetadataTypeMenu.installBrowser(browser);
            BslEditorHoverHook.installMethodDefinitionFunction(browser);
            ensureParamHintLinkLocationListener(browser);

            boolean hasMeta = html.indexOf(COMFORT_META_MARKER) >= 0
                || html.indexOf("data-comfort=\"1\"") >= 0; //$NON-NLS-1$
            boolean headingDone = isHeadingAlreadyRewritten(html);
            if (hasMeta || headingDone)
            {
                // showPage уже поставил новый точный индекс, но Browser может ещё
                // показывать предыдущее размеченное HTML. Его нельзя просто пропустить:
                // обновляем выбранный параметр непосредственно в этом документе.
                Object exactParamIndex = browser.getData(CURRENT_PARAM_INDEX_MARK);
                if (exactParamIndex instanceof Integer exact)
                {
                    HoverContext ctx = resolveHoverContext(browser);
                    if (ctx != null)
                    {
                        ctx.currentArgIndex = exact.intValue();
                        browser.setData(CURRENT_PARAM_INDEX_MARK, null);
                        refreshVirtualParamHtml(browser, ctx);
                    }
                }
                return;
            }

            HoverContext ctx = resolveHoverContext(browser);
            Object exactParamIndex = browser.getData(CURRENT_PARAM_INDEX_MARK);
            if (ctx != null && exactParamIndex instanceof Integer exact)
            {
                ctx.currentArgIndex = exact.intValue();
            }
            browser.setData(CURRENT_PARAM_INDEX_MARK, null);

            // Автовыбор сигнатуры — ТОЛЬКО при реальном открытии команды, не на Progress.
            // strongChanged на Progress давал цикл: setInput → Progress → showPage → …
            boolean onOpen = sigPickOnOpenPending.getAndSet(false);
            if (onOpen && ctx != null && ctx.pages != null && ctx.pages.size() > 1
                && !Boolean.TRUE.equals(browser.getData(SIG_PICK_DONE_MARK)))
            {
                browser.setData(SIG_PICK_DONE_MARK, Boolean.TRUE);
                if (ctx.pages.size() <= 50)
                {
                    SelectedConstructorSignature selected = consumeSelectedConstructorSignature();
                    int selectedIndex = selectedConstructorPageIndex(ctx.pages, selected);
                    SigPickResult pick = selectedIndex >= 0
                        ? new SigPickResult(selectedIndex, SIG_PICK_STRONG_SCORE)
                        : pickBestSignature(ctx);
                    if (pick.index >= 0 && pick.index != ctx.pageIndex)
                    {
                        boolean shown = Global.invokeVoid(ctx.parametersHover, "showPage", //$NON-NLS-1$
                            ctx.pages, Integer.valueOf(pick.index),
                            Integer.valueOf(ctx.paramIndex));
                        if (shown)
                        {
                            Display display = browser.getDisplay();
                            if (display != null && !display.isDisposed())
                            {
                                display.asyncExec(() -> {
                                    if (!browser.isDisposed())
                                        tryModifyBrowserHtml(browser);
                                });
                            }
                            return;
                        }
                    }
                }
            }

            if (restoreShownSignature(browser, ctx))
                return;

            String modified = modifyHtml(html, ctx);
            if (modified == null || modified.equals(html))
            {
                browser.setData(HTML_PATCHED_MARK, Boolean.TRUE);
                return;
            }

            if (abortIfModifyBurst(browser))
                return;

            browser.setData(HTML_PATCHED_MARK, Boolean.TRUE);
            setBrowserTextKeepGeometry(browser, modified);
            scheduleScrollParamNameIntoView(browser);
        }
        catch (RuntimeException failure)
        {
            throw failure;
        }
        finally
        {
            MODIFY_IN_PROGRESS.set(Boolean.FALSE);
        }
    }

    /** Заголовок уже с {@code <br>(} — повторный modifyHeading не нужен. */
    private static boolean isHeadingAlreadyRewritten(String html)
    {
        if (html == null)
            return false;
        // Браузер сериализует color:#737373 как rgb(115,115,115) — класс надёжнее <br>(.
        if (html.indexOf(HEADING_PREFIX_CLASS) >= 0)
            return true;
        String marker = "<span class=\"" + HEADING_CLASS + "\">"; //$NON-NLS-1$ //$NON-NLS-2$
        int spanStart = html.indexOf(marker);
        if (spanStart < 0)
            return false;
        int contentStart = spanStart + marker.length();
        int brPos = html.indexOf("<br>", contentStart); //$NON-NLS-1$
        int firstParen = indexOfHeadingSignatureParen(html, contentStart);
        return brPos >= 0 && (firstParen < 0 || brPos < firstParen);
    }

    /**
     * Первая {@code '('} списка параметров: скобки внутри тегов
     * ({@code style="color: rgb(...)"} ) не считаются.
     */
    private static int indexOfHeadingSignatureParen(String html, int from)
    {
        if (html == null || from < 0 || from >= html.length())
            return -1;
        int i = from;
        int n = html.length();
        while (i < n)
        {
            char c = html.charAt(i);
            if (c == '<')
            {
                int gt = html.indexOf('>', i + 1);
                if (gt < 0)
                    return -1;
                i = gt + 1;
                continue;
            }
            if (c == '(')
                return i;
            i++;
        }
        return -1;
    }

    /**
     * Стоп цикла setText → Progress → modify. Пачка за 250 мс больше порога —
     * уже не штатное открытие.
     */
    private static boolean abortIfModifyBurst(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return true;
        long now = System.currentTimeMillis();
        int count = 1;
        Object data = browser.getData(MODIFY_BURST_MARK);
        if (data instanceof long[] burst && burst.length >= 2)
        {
            long last = burst[0];
            int prev = (int) burst[1];
            count = (now - last) < 250L ? prev + 1 : 1;
        }
        browser.setData(MODIFY_BURST_MARK, new long[] { now, count });
        if (count > 6)
            return true;
        return false;
    }

    /** После setText — прокрутить к {@code <b>} имени текущего параметра. */
    private static void scheduleScrollParamNameIntoView(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return;
        Display display = browser.getDisplay();
        if (display == null || display.isDisposed())
            return;
        class ScrollOnLoad implements ProgressListener, Runnable
        {
            private boolean handled;

            @Override
            public void completed(ProgressEvent event)
            {
                run();
            }

            @Override
            public void changed(ProgressEvent event)
            {
                // не используется
            }

            @Override
            public void run()
            {
                if (handled || browser.isDisposed())
                    return;
                handled = true;
                browser.removeProgressListener(this);
                display.timerExec(-1, this);
                scrollParamNameIntoView(browser);
            }
        }
        ScrollOnLoad once = new ScrollOnLoad();
        browser.addProgressListener(once);
        display.timerExec(120, once);
    }

    private static void scrollParamNameIntoView(Browser browser)
    {
        if (browser == null || browser.isDisposed() || findParametersHover(browser) == null)
            return;
        try
        {
            browser.execute(
                "try{" //$NON-NLS-1$
                    + "var b=document.querySelector('.contentassist-heading-content b');" //$NON-NLS-1$
                    + "if(b){" //$NON-NLS-1$
                    + "b.scrollIntoView(true);" //$NON-NLS-1$
                    + "document.documentElement.scrollLeft=0;" //$NON-NLS-1$
                    + "document.body.scrollLeft=0;" //$NON-NLS-1$
                    + "}" //$NON-NLS-1$
                    + "}catch(e){}"); //$NON-NLS-1$
        }
        catch (Exception ignored)
        {
        }
    }

    /**
     * Прямой мост JavaScript → Java для кликов в подсказке. В отличие от {@code href}
     * он не создаёт навигацию, поэтому штатный обработчик ссылок Xtext не открывает
     * несуществующую страницу синтакс-помощника.
     */
    private static void ensureParameterBrowserFunction(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return;
        if (browser.getData(PARAM_BROWSER_FUNCTION_MARK) != null)
            return;
        Object parametersHover = findParametersHover(browser);
        Object viewerObj = parametersHover != null
            ? Global.getField(parametersHover, "textViewer") : null; //$NON-NLS-1$
        if (!(viewerObj instanceof ITextViewer viewer))
            return;
        BrowserFunction function = new BrowserFunction(browser, PARAM_BROWSER_FUNCTION_NAME)
        {
            @Override
            public Object function(Object[] arguments)
            {
                String action = arguments != null && arguments.length > 0
                    ? String.valueOf(arguments[0]) : ""; //$NON-NLS-1$
                int paramIndex = browserFunctionParamIndex(arguments);
                if (paramIndex < 0)
                    return Boolean.FALSE;
                Display display = browser.getDisplay();
                if (display == null || display.isDisposed())
                    return Boolean.FALSE;
                display.asyncExec(() ->
                {
                    if ("activate".equals(action)) //$NON-NLS-1$
                        activateParameter(browser, paramIndex);
                    else if ("copy".equals(action)) //$NON-NLS-1$
                        copyParameterName(browser, paramIndex);
                    else if ("actual".equals(action)) //$NON-NLS-1$
                        jumpToActualParameter(browser, viewer, paramIndex, false);
                    else if ("actualSelect".equals(action)) //$NON-NLS-1$
                        jumpToActualParameter(browser, viewer, paramIndex, true);
                    else if (action.startsWith("seeOpen:") || action.startsWith("seeInsert:")) //$NON-NLS-1$ //$NON-NLS-2$
                        ParameterSeeLinks.perform(browser, viewer, paramIndex, action);
                    else if (action.startsWith(CONSTRUCTOR_VARIABLE_ACTION))
                    {
                        var constructor = MetadataTypeMenu.constructorRequest(
                            action.substring(CONSTRUCTOR_VARIABLE_ACTION.length()), viewer, paramIndex);
                        if (constructor != null && !browser.isDisposed())
                            createConstructorVariable(browser, viewer, constructor);
                    }
                });
                return Boolean.TRUE;
            }
        };
        browser.setData(PARAM_BROWSER_FUNCTION_MARK, function);
    }

    /**
     * Заменяет штатный listener EDT: он открывает страницу синтакс-помощника и сразу
     * уничтожает popup. Наш открывает ту же страницу, но оставляет popup на месте.
     */
    private static void ensureParamHintLinkLocationListener(Browser browser)
    {
        if (browser == null || browser.isDisposed()
            || browser.getData(PARAM_LINK_LOCATION_MARK) != null)
            return;
        try
        {
            Object webBrowser = Global.getField(browser, "webBrowser"); //$NON-NLS-1$
            Object listeners = Global.getField(webBrowser, "locationListeners"); //$NON-NLS-1$
            if (listeners instanceof org.eclipse.swt.browser.LocationListener[] array)
            {
                for (org.eclipse.swt.browser.LocationListener listener : array)
                {
                    if (listener != null && listener.getClass().getName().endsWith(
                        "ParametersHoverInfoControl$CustomLocationListener")) //$NON-NLS-1$
                        browser.removeLocationListener(listener);
                    else if (listener != null && listener.getClass().getName().endsWith(
                        "BslLocationListener")) //$NON-NLS-1$
                    {
                        browser.removeLocationListener(listener);
                        browser.addLocationListener(new org.eclipse.swt.browser.LocationListener()
                        {
                            @Override
                            public void changing(org.eclipse.swt.browser.LocationEvent event)
                            {
                                forwardNormalizedBslLocation(listener, event);
                            }

                            @Override
                            public void changed(org.eclipse.swt.browser.LocationEvent event)
                            {
                                listener.changed(event);
                            }
                        });
                    }
                }
            }
            org.eclipse.swt.browser.LocationListener listener =
                new org.eclipse.swt.browser.LocationListener()
                {
                    @Override
                    public void changing(org.eclipse.swt.browser.LocationEvent event)
                    {
                        openParamHintLink(browser, event);
                    }

                    @Override
                    public void changed(org.eclipse.swt.browser.LocationEvent event)
                    {
                    }
            };
            browser.addLocationListener(listener);
            browser.setData(PARAM_LINK_LOCATION_MARK, listener);
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    private static void openParamHintLink(Browser browser,
        org.eclipse.swt.browser.LocationEvent event)
    {
        try
        {
            String location = event != null ? event.location : null;
            int marker = location != null ? location.lastIndexOf("?u=") : -1; //$NON-NLS-1$
            if (marker < 0)
                return;
            String link = java.net.URLDecoder.decode(location.substring(marker + 3),
                java.nio.charset.StandardCharsets.UTF_8);
            link = normalizeNestedBrowserLink(link);
            Object parametersHover = findParametersHover(browser);
            if (parametersHover == null)
                return;
            Object infoControl = parametersHover != null
                ? Global.invoke(parametersHover, "getControl") : null; //$NON-NLS-1$
            Object input = infoControl != null ? Global.invoke(infoControl, "getInput") : null; //$NON-NLS-1$
            if (Global.invoke(input, "getVersion") == null) //$NON-NLS-1$
                return;
            event.doit = false;
            // Открытие панели описания переводит фокус из popup. Снимаем ровно
            // штатный одноразовый закрыватель этого popup до перевода фокуса.
            removeStockPopupFocusClose(browser);
            Object page = Global.invoke(input, "getViewPage"); //$NON-NLS-1$
            Object provider = Global.getField(parametersHover, "documentationProvider"); //$NON-NLS-1$
            Object languageProvider = Global.getField(parametersHover, "languageProvider"); //$NON-NLS-1$
            Object language = Global.invoke(languageProvider, "getLanguage"); //$NON-NLS-1$
            Object targetPage = Global.invoke(provider, "resolveViewDocumentationPage", //$NON-NLS-1$
                page, link, language);
            if (targetPage == null)
                return;
            ClassLoader loader = parametersHover.getClass().getClassLoader();
            Class<?> viewUtil = Class.forName(
                "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.SyntaxAssistViewUtil", //$NON-NLS-1$
                true, loader);
            Object view = Global.invoke(viewUtil, "showOrGetShowedView"); //$NON-NLS-1$
            Object panel = Global.invoke(view, "getDescriptionPanel"); //$NON-NLS-1$
            Object descriptionBrowser = Global.invoke(panel, "getBrowser"); //$NON-NLS-1$
            Object descriptor = Global.newInstance(
                "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.description.DocumentationPageDescriptor", //$NON-NLS-1$
                loader, targetPage, provider);
            Global.invokeVoid(descriptionBrowser, "openPage", descriptor); //$NON-NLS-1$
        }
        catch (Exception | LinkageError ignored)
        {
            if (event != null)
                event.doit = false;
        }
    }

    /**
     * Снимает оставшиеся оболочки {@code ?u=} с адреса, уже полученного обработчиком
     * клика. В HTML исходный href сохраняется, как в PageUtil EDT.
     */
    private static String normalizeNestedBrowserLink(String link)
    {
        String result = link;
        for (int i = 0; result != null && i < 3; i++)
        {
            while (result.startsWith("?u=")) //$NON-NLS-1$
                result = result.substring(3);
            String decoded = java.net.URLDecoder.decode(result,
                java.nio.charset.StandardCharsets.UTF_8);
            if (decoded.equals(result))
                break;
            result = decoded;
        }
        while (result != null && result.startsWith("?u=")) //$NON-NLS-1$
            result = result.substring(3);
        return result;
    }

    /** Передаёт ссылку боковой подсказки штатному EDT listener после снятия лишнего {@code ?u=}. */
    private static void forwardNormalizedBslLocation(
        org.eclipse.swt.browser.LocationListener listener,
        org.eclipse.swt.browser.LocationEvent event)
    {
        if (event == null || event.location == null)
        {
            listener.changing(event);
            return;
        }
        int marker = event.location.lastIndexOf("?u="); //$NON-NLS-1$
        if (marker < 0)
        {
            listener.changing(event);
            return;
        }
        String decoded = java.net.URLDecoder.decode(event.location.substring(marker + 3),
            java.nio.charset.StandardCharsets.UTF_8);
        String normalized = normalizeNestedBrowserLink(decoded);
        if (!normalized.equals(decoded))
        {
            event.location = event.location.substring(0, marker + 3)
                + java.net.URLEncoder.encode(normalized,
                    java.nio.charset.StandardCharsets.UTF_8);
        }
        listener.changing(event);
    }

    private static int browserFunctionParamIndex(Object[] arguments)
    {
        if (arguments == null || arguments.length < 2)
            return -1;
        Object raw = arguments[1];
        if (raw instanceof Number number)
            return number.intValue();
        try
        {
            return Integer.parseInt(String.valueOf(raw));
        }
        catch (NumberFormatException ignored)
        {
            return -1;
        }
    }

    /** Делает формальный параметр активным, не перемещая каретку редактора. */
    private static void activateParameter(Browser browser, int paramIndex)
    {
        if (browser == null || browser.isDisposed() || paramIndex < 0)
            return;
        HoverContext ctx = resolveHoverContext(browser);
        if (ctx == null || ctx.parametersHover == null || ctx.pages == null
            || ctx.pages.isEmpty() || ctx.pageIndex < 0 || ctx.pageIndex >= ctx.pages.size())
            return;
        int formalCount = countPageParams(ctx.pages.get(ctx.pageIndex));
        if (paramIndex >= formalCount)
        {
            if (isStructureKeysPage(ctx, ctx.pages.get(ctx.pageIndex)))
            {
                // Ключ структуры за последним формальным — жирным его, описание остаётся от «Значения».
                browser.setData(LAST_SHOW_ARG_MARK, Integer.valueOf(paramIndex));
                ctx.currentArgIndex = paramIndex;
                refreshVirtualParamHtml(browser, ctx);
                return;
            }
            // Виртуальный слот за последним формальным — переход к соответствующему
            // фактическому аргументу, как команда «Факт=…» его подменю.
            Object viewerObj = ctx.parametersHover != null
                ? Global.getField(ctx.parametersHover, "textViewer") : null; //$NON-NLS-1$
            if (viewerObj instanceof ITextViewer viewer)
                jumpToActualParameter(browser, viewer, paramIndex, false);
            return;
        }
        browser.setData(LAST_SHOW_ARG_MARK, Integer.valueOf(paramIndex));
        browser.setData(CURRENT_PARAM_INDEX_MARK, Integer.valueOf(paramIndex));
        showPageKeepingCurrentBounds(ctx.parametersHover, ctx.pages,
            ctx.pageIndex, paramIndex);
    }

    /**
     * EDT {@code showPage()} вызывает {@code updateSize()}, который загружает последние
     * сохранённые границы. Синхронизируем их с текущими до обновления, чтобы окно не
     * сужалось на промежуточный кадр и Browser не оставлял следы полосы прокрутки.
     */
    private static boolean showPageKeepingCurrentBounds(Object parametersHover,
        List<?> pages, int pageIndex, int paramIndex)
    {
        if (parametersHover == null || pages == null)
            return false;
        Global.invokeVoid(parametersHover, "saveBounds"); //$NON-NLS-1$
        return Global.invokeVoid(parametersHover, "showPage", pages, //$NON-NLS-1$
            Integer.valueOf(pageIndex), Integer.valueOf(paramIndex));
    }

    private static void copyParameterName(Browser browser, int paramIndex)
    {
        if (browser == null || browser.isDisposed() || paramIndex < 0)
            return;
        HoverContext ctx = resolveHoverContext(browser);
        if (ctx == null || ctx.pages == null || ctx.pageIndex < 0
            || ctx.pageIndex >= ctx.pages.size())
            return;
        Object page = ctx.pages.get(ctx.pageIndex);
        String name;
        if (paramIndex >= 1 && isStrTemplatePage(ctx))
        {
            name = String.valueOf(paramIndex);
        }
        else if (paramIndex >= 1 && isStructureKeysPage(ctx, page))
        {
            name = paramIndex - 1 < ctx.structureKeys.size()
                ? ctx.structureKeys.get(paramIndex - 1) : null;
        }
        else
        {
            Object paramsObj = Global.getField(page, "params"); //$NON-NLS-1$
            if (!(paramsObj instanceof List<?> params) || paramIndex >= params.size())
                return;
            Object param = params.get(paramIndex);
            name = param != null ? asString(Global.invoke(param, "getName")) : null; //$NON-NLS-1$
        }
        if (name == null || name.isBlank())
            return;
        name = name.trim();
        org.eclipse.swt.dnd.Clipboard clipboard =
            new org.eclipse.swt.dnd.Clipboard(browser.getDisplay());
        try
        {
            clipboard.setContents(new Object[] { name },
                new org.eclipse.swt.dnd.Transfer[] { org.eclipse.swt.dnd.TextTransfer.getInstance() });
        }
        finally
        {
            clipboard.dispose();
        }
        ToastNotification.show("Скопировано в буфер обмена", name, 3_000); //$NON-NLS-1$
    }

    /** Переносит каретку в фактический аргумент или создаёт отсутствующий слот. */
    private static void jumpToActualParameter(Browser browser, ITextViewer viewer, int paramIndex,
        boolean selectActual)
    {
        if (viewer == null || paramIndex < 0)
            return;
        IDocument document = viewer.getDocument();
        StyledText widget = viewer.getTextWidget();
        if (!(document instanceof IXtextDocument xdoc) || widget == null || widget.isDisposed())
            return;
        try
        {
            int caret = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
            ParameterJumpTarget target = ContentAssistSessionReloader.readOnlyPeekAst(xdoc,
                (IUnitOfWork<ParameterJumpTarget, XtextResource>) resource -> {
                    if (resource == null)
                        return null;
                    CallSiteInfo site = findCallSiteAt(resource, caret);
                    return parameterJumpTarget(site, paramIndex);
                });
            if (target == null)
                return;

            int targetOffset;
            if (target.missingCommas > 0)
            {
                int close = closingParenOffset(document, target.callEnd,
                    target.minimumOffset);
                if (close < 0)
                    return;
                String commas = ",".repeat(target.missingCommas); //$NON-NLS-1$
                document.replace(close, 0, commas);
                targetOffset = close + commas.length();
            }
            else
            {
                targetOffset = target.argumentOffset >= 0
                    ? target.argumentOffset
                    : skipWhitespace(document, target.slotStart, target.slotEnd);
            }

            targetOffset = Math.max(0, Math.min(targetOffset, document.getLength()));
            Point selection = selectActual && target.argumentOffset >= 0
                ? printableRange(document, target.argumentOffset, target.argumentEndOffset)
                : null;
            int selectionOffset = selection != null ? selection.x : targetOffset;
            int selectionLength = selection != null ? selection.y : 0;
            int caretOffset = selectionOffset + selectionLength;
            widget.setData(PENDING_PARAM_INDEX_MARK,
                new ParamIndexAtCaret(caretOffset, paramIndex));
            synchronizeStockCaretListener(browser, viewer, widget, caretOffset, paramIndex);
            removeStockPopupFocusClose(browser);
            widget.setFocus();
            viewer.setSelectedRange(selectionOffset, selectionLength);
            viewer.revealRange(selectionOffset, selectionLength);
            restoreViewerFocusAfterParamHint(widget);
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /** Диапазон без крайних пробельных, управляющих и форматирующих символов. */
    private static Point printableRange(IDocument document, int start, int end)
        throws BadLocationException
    {
        int limit = document != null ? document.getLength() : 0;
        int left = Math.max(0, Math.min(start, limit));
        int right = Math.max(left, Math.min(end, limit));
        while (left < right && isNonPrintingEdgeChar(document.getChar(left)))
            left++;
        while (right > left && isNonPrintingEdgeChar(document.getChar(right - 1)))
            right--;
        return new Point(left, right - left);
    }

    private static boolean isNonPrintingEdgeChar(char ch)
    {
        int type = Character.getType(ch);
        return Character.isWhitespace(ch) || Character.isSpaceChar(ch)
            || Character.isISOControl(ch) || type == Character.FORMAT;
    }

    /**
     * Штатный {@code CustomCaretListener} при смене номера параметра вызывает новый
     * {@code showControlInfo} и уничтожает текущее окно. Переход по нашей команде уже
     * знает точный слот, поэтому заранее синхронизируем состояние listener: его
     * событие перемещения только проверит границы, а содержимое обновит наш listener
     * через {@code showPage}.
     */
    private static void synchronizeStockCaretListener(Browser browser, ITextViewer viewer,
        StyledText widget, int targetOffset, int paramIndex)
    {
        if (widget == null || widget.isDisposed())
            return;
        int targetWidgetOffset = targetOffset;
        if (viewer instanceof org.eclipse.jface.text.ITextViewerExtension5 extension)
        {
            int mapped = extension.modelOffset2WidgetOffset(targetOffset);
            if (mapped >= 0)
                targetWidgetOffset = mapped;
        }
        try
        {
            for (org.eclipse.swt.widgets.Listener listener
                : widget.getListeners(org.eclipse.swt.custom.ST.CaretMoved))
            {
                Object typed = Global.unwrapTypedListener(listener);
                if (typed == null
                    || !typed.getClass().getName().endsWith("CustomCaretListener")) //$NON-NLS-1$
                    continue;
                Object infoControl = Global.getField(typed, "infoControl"); //$NON-NLS-1$
                if (browser != null && !browser.isDisposed()
                    && !browserMatches(infoControl, browser))
                    continue;
                Object info = Global.getField(typed, "info"); //$NON-NLS-1$
                if (info == null)
                    continue;
                Global.setFieldForce(typed, "lastCaretPos", //$NON-NLS-1$
                    Integer.valueOf(targetWidgetOffset));
                Global.setFieldForce(typed, "lastOffset", Integer.valueOf(targetOffset)); //$NON-NLS-1$
                Global.setFieldForce(info, "paramNumber", Integer.valueOf(paramIndex)); //$NON-NLS-1$
            }
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /**
     * Когда редактор потерял фокус в пользу подсказки, EDT добавляет на её
     * {@code AbstractInformationControl} одноразовый {@code CustomFocusListener$1}.
     * При возврате фокуса в редактор он уничтожает окно. Для перехода к фактическому
     * параметру снимаем только этот экземпляр; основной listener редактора остаётся и
     * снова поставит штатное закрытие при следующем самостоятельном входе в popup.
     */
    private static void removeStockPopupFocusClose(Browser browser)
    {
        try
        {
            Object hover = findParametersHover(browser);
            Object control = hover != null ? Global.invoke(hover, "getControl") : null; //$NON-NLS-1$
            if (control instanceof org.eclipse.jface.text.AbstractInformationControl information)
            {
                Iterable<?> listeners = asIterable(Global.getField(information,
                    "fFocusListeners")); //$NON-NLS-1$
                if (listeners != null)
                {
                    List<org.eclipse.swt.events.FocusListener> toRemove = new ArrayList<>();
                    for (Object listener : listeners)
                    {
                        if (listener instanceof org.eclipse.swt.events.FocusListener focus
                            && listener.getClass().getName().endsWith("CustomFocusListener$1")) //$NON-NLS-1$
                            toRemove.add(focus);
                    }
                    for (org.eclipse.swt.events.FocusListener focus : toRemove)
                        information.removeFocusListener(focus);
                }
            }
        }
        catch (Exception | LinkageError ignored)
        {
        }
    }

    /**
     * Передача фокуса из popup заканчивается уже после первого {@code setFocus()} и
     * может оставить workbench без сфокусированного контрола. Повторяем фокус в
     * следующем UI-такте, когда обработка клика в подсказке завершена.
     */
    private static void restoreViewerFocusAfterParamHint(StyledText widget)
    {
        if (widget == null || widget.isDisposed())
            return;
        Display display = widget.getDisplay();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() ->
        {
            if (widget.isDisposed())
                return;
            Shell shell = widget.getShell();
            shell.forceActive();
            widget.forceFocus();
        });
    }

    private static ParameterJumpTarget parameterJumpTarget(CallSiteInfo site, int paramIndex)
    {
        if (site == null || paramIndex < 0)
            return null;
        List<Integer> separators = site.separatorOffsets;
        int separatorCount = separators.size();
        if (paramIndex > separatorCount)
        {
            return new ParameterJumpTarget(-1, -1, -1, -1, site.callEnd,
                site.methodAccessEnd, paramIndex - separatorCount);
        }

        int slotStart = paramIndex == 0
            ? site.methodAccessEnd : separators.get(paramIndex - 1).intValue() + 1;
        int slotEnd = paramIndex < separatorCount
            ? separators.get(paramIndex).intValue() : site.callEnd;
        Point argumentRange = actualArgumentRange(site.owner, slotStart, slotEnd);
        int argumentOffset = argumentRange != null ? argumentRange.x : -1;
        int argumentEndOffset = argumentRange != null ? argumentRange.x + argumentRange.y : -1;
        return new ParameterJumpTarget(argumentOffset, argumentEndOffset,
            slotStart, slotEnd, site.callEnd,
            site.methodAccessEnd, 0);
    }

    /** Диапазон выражения именно в нужном слоте; пустой слот возвращает {@code null}. */
    private static Point actualArgumentRange(EObject invocationLike, int slotStart, int slotEnd)
    {
        EList<Expression> params = paramsOfInvocationLike(invocationLike);
        if (params == null)
            return null;
        for (Expression param : params)
        {
            // EDT создаёт узел нулевой длины для явно пропущенного аргумента.
            if (param instanceof EmptyExpression)
                continue;
            ICompositeNode node = param != null ? NodeModelUtils.findActualNodeFor(param) : null;
            if (node == null)
                continue;
            int offset = node.getTotalOffset();
            if (offset >= slotStart && offset < slotEnd)
                return new Point(node.getOffset(), node.getLength());
        }
        return null;
    }

    private static int closingParenOffset(IDocument document, int callEnd, int minimumOffset)
        throws BadLocationException
    {
        if (document == null || document.getLength() == 0)
            return -1;
        int offset = Math.min(callEnd - 1, document.getLength() - 1);
        while (offset >= minimumOffset && Character.isWhitespace(document.getChar(offset)))
            offset--;
        return offset >= minimumOffset && document.getChar(offset) == ')' ? offset : -1;
    }

    private static int skipWhitespace(IDocument document, int start, int end)
        throws BadLocationException
    {
        int limit = Math.min(Math.max(start, end), document.getLength());
        int offset = Math.max(0, Math.min(start, limit));
        while (offset < limit && Character.isWhitespace(document.getChar(offset)))
            offset++;
        return offset;
    }

    /**
     * Пока подсказка открыта — при движении каретки обновлять параметр через штатный
     * {@code ParametersHoverInfoControl.showPage} (как LinkedMode), а не через
     * {@code Browser.setText}. EDT после последнего формального зажимает индекс и
     * иногда не зовёт showPage — догоняем здесь.
     */
    private static void ensureCurrentParamCaretSync(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return;
        if (Boolean.TRUE.equals(browser.getData(CURRENT_PARAM_CARET_MARK)))
            return;
        ActiveEditor active = resolveParamHintEditor();
        if (active == null || active.widget == null || active.widget.isDisposed())
            return;
        StyledText widget = active.widget;
        browser.setData(CURRENT_PARAM_CARET_MARK, Boolean.TRUE);
        CaretListener listener = new CaretListener()
        {
            @Override
            public void caretMoved(CaretEvent event)
            {
                if (browser.isDisposed())
                {
                    if (!widget.isDisposed())
                        widget.removeCaretListener(this);
                    return;
                }
                int caretOffset = event.caretOffset;
                Display display = widget.getDisplay();
                if (display == null || display.isDisposed())
                    return;
                // EDT может вызвать свой listener после нашего и затереть страницу.
                // Выполняемся следующим UI-тактом, когда все listener этого движения
                // уже закончили работу.
                display.asyncExec(() -> {
                    if (!browser.isDisposed() && !widget.isDisposed()
                        && widget.getCaretOffset() == caretOffset)
                    {
                        refreshParamHintViaShowPage(browser, widget, caretOffset);
                    }
                });
            }
        };
        widget.addCaretListener(listener);
        browser.addDisposeListener(e ->
        {
            if (!widget.isDisposed())
                widget.removeCaretListener(listener);
        });
    }

    private static final String LAST_SHOW_ARG_MARK = "tormozit.paramHintLastShowArg"; //$NON-NLS-1$

    /**
     * Смена активного параметра — только {@code showPage} → {@code setInput} →
     * {@code updateSize}, как у LinkedMode. Без прямого {@code Browser.setText}.
     */
    private static void refreshParamHintViaShowPage(Browser browser, StyledText widget,
        int eventCaret)
    {
        if (browser == null || browser.isDisposed())
            return;
        if (Boolean.TRUE.equals(MODIFY_IN_PROGRESS.get()))
            return;
        Object pending = widget != null && !widget.isDisposed()
            ? widget.getData(PENDING_PARAM_INDEX_MARK) : null;
        Integer exactIndex = pending instanceof ParamIndexAtCaret exact
            && exact.caret == eventCaret
                ? Integer.valueOf(exact.index) : null;
        HoverContext ctx = resolveHoverContext(browser);
        if (ctx == null || ctx.parametersHover == null || ctx.pages == null || ctx.pages.isEmpty())
            return;
        if (ctx.pageIndex < 0 || ctx.pageIndex >= ctx.pages.size())
            return;
        int desired = exactIndex != null ? exactIndex.intValue()
            : (ctx.currentArgIndex >= 0 ? ctx.currentArgIndex : ctx.paramIndex);
        if (desired < 0)
            desired = 0;
        Object prev = browser.getData(LAST_SHOW_ARG_MARK);
        if (prev instanceof Integer last && last.intValue() == desired)
        {
            // Ввод в тот же параметр подсказку не обновляет: снимок AST отстаёт на шаг,
            // и его пересборка в переходном состоянии ломает описание и мигает. Подсказка
            // перерисуется штатным showPage при переходе каретки в другой параметр.
            return;
        }
        Object page = ctx.pages.get(ctx.pageIndex);
        Object paramsObj = Global.getField(page, "params"); //$NON-NLS-1$
        List<?> params = paramsObj instanceof List<?> typed ? typed : Collections.emptyList();
        int formalCount = params.size();
        if (desired >= formalCount)
        {
            browser.setData(LAST_SHOW_ARG_MARK, Integer.valueOf(desired));
            ctx.currentArgIndex = desired;
            refreshVirtualParamHtml(browser, ctx);
            return;
        }
        int showIdx = desired;
        if (formalCount > 0 && showIdx >= formalCount)
            showIdx = formalCount - 1;
        browser.setData(LAST_SHOW_ARG_MARK, Integer.valueOf(desired));
        browser.setData(CURRENT_PARAM_INDEX_MARK, Integer.valueOf(desired));
        showPageKeepingCurrentBounds(ctx.parametersHover, ctx.pages,
            ctx.pageIndex, showIdx);
    }

    private static void refreshVirtualParamHtml(Browser browser, HoverContext ctx)
    {
        // Перерисовка уже применяет номер из ctx. Не оставлять от предыдущего showPage
        // отложенную пометку: следующий Progress иначе вернёт старый формальный параметр.
        browser.setData(CURRENT_PARAM_INDEX_MARK, null);
        String html = browser.getText();
        String heading = rewriteHeadingOptionalParams(html, ctx);
        if (heading == null)
            heading = html;
        String content = modifyContentHtml(heading, ctx);
        String modified = content != null ? content : heading;
        if (!modified.equals(html))
        {
            setBrowserTextKeepGeometry(browser, modified);
            scheduleScrollParamNameIntoView(browser);
        }
    }

    /**
     * Comfort-патч HTML без {@code updateSize}. Размер/место уже выставил
     * {@code showPage}; повторный {@code updateSize} во время
     * {@code BrowserInformationControl.setVisible} (цикл readAndDispatch до
     * Progress) может пересчитать location в {@code (0,y)} → вспышка в навигаторе.
     */
    private static void setBrowserTextKeepGeometry(Browser browser, String html)
    {
        if (browser == null || browser.isDisposed() || html == null)
            return;
        String decorated = decorateTypeLinks(html);
        boolean hasConstructor = decorated.contains(CONSTRUCTOR_VARIABLE_ACTION);
        if (hasConstructor)
            browser.setData(CONSTRUCTOR_PAGE_MARK, Boolean.TRUE);
        boolean loaded = browser.setText(decorated);
        if (html.contains(MetadataTypeMenu.CONSTRUCTOR_PARAMETER_ATTRIBUTE))
        {
            Global.tempLog("bsl-parameter-variable", "browser=" + browser.getBrowserType() //$NON-NLS-1$ //$NON-NLS-2$
                + " parameter page submitted=" + loaded + " actionInHtml=" + hasConstructor //$NON-NLS-1$ //$NON-NLS-2$
                + " javascript=" + browser.getJavascriptEnabled()); //$NON-NLS-1$
        }
    }

    /** Меню у ссылок на типы — как в подсказке при наведении ({@link MetadataTypeMenu}). */
    private static String decorateTypeLinks(String html)
    {
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage page = window == null ? null : window.getActivePage();
            BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActiveEditor());
            if (editor == null)
                return html;
            // Определяемые типы EDT выводит текстом — ссылка как в подсказке при наведении.
            Set<String> definedTypes = DefinedTypeLinks.names(html);
            if (!definedTypes.isEmpty() && editor.getDocument() instanceof IXtextDocument document)
            {
                Map<String, DefinedTypeLinks.Link> links = ContentAssistSessionReloader.readOnlyPeekAst(document,
                    resource -> DefinedTypeLinks.resolve(definedTypes, resource));
                html = DefinedTypeLinks.inject(html, links);
            }
            return MetadataTypeMenu.decorate(html, editor.getInternalSourceViewer(), editor);
        }
        catch (RuntimeException | LinkageError error)
        {
            return html;
        }
    }

    /**
     * Патч заголовка + строки типа. {@code ctx} может быть {@code null}
     * (тогда только {@code <br>(} и разворот уже раскрытого описания).
     */
    static String modifyHtml(String html, HoverContext ctx)
    {
        if (html == null || html.isEmpty())
            return null;

        String result = html;
        String withParen = modifyHeadingHtml(result, ctx);
        if (withParen != null)
            result = withParen;

        String withAutomaticOverflow = useAutomaticHorizontalOverflow(result);
        if (withAutomaticOverflow != null)
            result = withAutomaticOverflow;

        String withParameterLinks = useClickableParameterStyle(result);
        if (withParameterLinks != null)
            result = withParameterLinks;

        if (result.contains(COMFORT_META_MARKER) || result.contains("data-comfort=\"1\"")) //$NON-NLS-1$
            return result.equals(html) ? null : result;

        String withContent = modifyContentHtml(result, ctx);
        if (withContent != null)
            result = withContent;

        return result.equals(html) ? null : result;


    }

    /**
     * Штатная страница задаёт {@code overflow-x: scroll} и рисует неактивную
     * горизонтальную полосу даже без переполнения. {@code auto} сохраняет полосу,
     * когда содержимое действительно не помещается.
     */
    private static String useAutomaticHorizontalOverflow(String html)
    {
        if (html == null || html.contains("id=\"" + OVERFLOW_STYLE_ID + "\"")) //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        int headEnd = html.indexOf("</head>"); //$NON-NLS-1$
        if (headEnd < 0)
            return null;
        String style = "<style id=\"" + OVERFLOW_STYLE_ID //$NON-NLS-1$
            + "\">body{overflow-x:auto!important;}</style>"; //$NON-NLS-1$
        return html.substring(0, headEnd) + style + html.substring(headEnd);
    }

    record MemberSeeLink(String sourceHtml, String inlineHtml, String headingHtml) {}

    /** Готовые ссылки для описания параметра и заголовка подсказки члена. */
    static List<MemberSeeLink> memberSeeLinks(List<BslStructureInsertCommentTypes.PropertySeeLink> links,
        URI documentUri, java.util.function.Function<Runnable, String> register)
    {
        return ParameterSeeLinks.memberLinks(links, documentUri, register);
    }

    /**
     * Источник берём из показанной страницы EDT, а не из записей обращения в AST:
     * EDT может построить документацию и при пустых FeatureEntry.
     * Формат ссылки и индекс одноимённых методов — из BslDocumentationProvider / Util (EDT 22).
     */
    static Map<String, String> methodDescriptionLinksForInput(Object input, URI documentUri,
        java.util.function.Function<Runnable, String> register)
    {
        Object page = Global.invoke(input, "getViewPage"); //$NON-NLS-1$
        String link = asString(Global.invoke(page, "getLink")); //$NON-NLS-1$
        if (link == null || link.isBlank())
            return Map.of();
        try
        {
            Object provider = BslSyntaxAssist.documentationProvider();
            if (provider == null)
                return Map.of();
            Class<?> util = provider.getClass().getClassLoader().loadClass(
                "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationUtil"); //$NON-NLS-1$
            Object parts = util.getMethod("splitLink", String.class).invoke(null, link); //$NON-NLS-1$
            String external = asString(Global.invoke(parts, "getFirst")); //$NON-NLS-1$
            String internal = asString(Global.invoke(parts, "getSecond")); //$NON-NLS-1$
            if (external == null || internal == null || internal.isEmpty())
                return Map.of();
            URI uri = URI.createURI(java.net.URLDecoder.decode(external, java.nio.charset.StandardCharsets.UTF_8));
            if (!uri.isPlatformResource())
                return Map.of();
            Object loaded = Global.invoke(provider, "loadBslResource", external); //$NON-NLS-1$
            Object source = loaded instanceof Resource resource && !resource.getContents().isEmpty()
                ? resource.getContents().get(0) : null;
            if (!(source instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                return Map.of();
            var construct = util.getMethod("constructMethodLinkInternalPart", String.class, int.class); //$NON-NLS-1$
            for (var method : module.allMethods())
            {
                Object index = Global.invoke(provider, "getMethodIndex", method); //$NON-NLS-1$
                if (index instanceof Integer ordinal
                    && internal.equals(construct.invoke(null, method.getName(), ordinal)))
                    return methodDescriptionLinks(method, documentUri, register);
            }
        }
        catch (Exception | LinkageError ex)
        {
        }
        return Map.of();
    }

    /** Ссылки из описания метода, разобранные штатным парсером комментария EDT. */
    static Map<String, String> methodDescriptionLinks(EObject member, URI documentUri,
        java.util.function.Function<Runnable, String> register)
    {
        try
        {
            return collectMethodDescriptionLinks(member, documentUri, register);
        }
        catch (RuntimeException | LinkageError ex)
        {
            return Map.of();
        }
    }

    private static Map<String, String> collectMethodDescriptionLinks(EObject member, URI documentUri,
        java.util.function.Function<Runnable, String> register)
    {
        if (member instanceof ProposalElement proposal)
        {
            for (EObject candidate : proposal.getList())
            {
                Map<String, String> links = methodDescriptionLinks(candidate, documentUri, register);
                if (!links.isEmpty())
                    return links;
            }
            return Map.of();
        }
        var method = ParameterSeeLinks.sourceMethod(member);
        var module = method == null ? null : org.eclipse.xtext.EcoreUtil2.getContainerOfType(method,
            com._1c.g5.v8.dt.bsl.model.Module.class);
        if (module == null)
            return Map.of();
        var comment = BslStructureInsertCommentTypes.parseMethodComment(method, module);
        if (comment == null || comment.getDescription() == null)
            return Map.of();
        Map<String, String> result = new java.util.LinkedHashMap<>();
        for (var part : comment.getDescription().getParts())
        {
            if (!(part instanceof LinkPart link) || link.getLinkText().isBlank())
                continue;
            EObject target = ParameterSeeLinks.resolveTarget(link, method);
            if (target == null || target.eIsProxy())
                continue;
            String text = link.getLinkText();
            String call = ParameterSeeLinks.hoverCallText(target, documentUri);
            result.put(escapeHtml(text), ParameterSeeLinks.memberLinkHtml(text, target, call, register));
        }
        return result;
    }

    /** Меняем только текст HTML: готовые ссылки, скрипты и стили остаются целыми. */
    static String injectMethodDescriptionLinks(String html, Map<String, String> links)
    {
        if (html == null || links == null || links.isEmpty() || html.contains("<!--comfort-description-links-->")) //$NON-NLS-1$
            return html;
        String alternatives = links.keySet().stream()
            .sorted(java.util.Comparator.comparingInt(String::length).reversed())
            .map(java.util.regex.Pattern::quote).collect(java.util.stream.Collectors.joining("|")); //$NON-NLS-1$
        var references = java.util.regex.Pattern.compile("(?<![\\p{L}\\p{N}_.])(?:" + alternatives //$NON-NLS-1$
            + ")(?![\\p{L}\\p{N}_])"); //$NON-NLS-1$
        var fragments = java.util.regex.Pattern.compile("<[^>]*>|[^<]+", java.util.regex.Pattern.DOTALL).matcher(html); //$NON-NLS-1$
        StringBuilder result = new StringBuilder();
        String protectedTag = null;
        int menuDepth = 0;
        boolean changed = false;
        while (fragments.find())
        {
            String fragment = fragments.group();
            if (fragment.startsWith("<")) //$NON-NLS-1$
            {
                String tag = fragment.toLowerCase(Locale.ROOT);
                if (tag.matches("<span(?:\\s.*|>)")) //$NON-NLS-1$
                {
                    if (menuDepth > 0 || tag.contains(PARAM_ENTRY_CLASS))
                        menuDepth++;
                }
                else if (menuDepth > 0 && tag.matches("</span\\s*>")) //$NON-NLS-1$
                    menuDepth--;
                if (protectedTag != null && tag.matches("</" + protectedTag + "\\s*>")) //$NON-NLS-1$ //$NON-NLS-2$
                    protectedTag = null;
                else if (protectedTag == null)
                    for (String name : List.of("a", "script", "style", "head")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                        if (tag.matches("<" + name + "(?:\\s.*|>)")) //$NON-NLS-1$ //$NON-NLS-2$
                            protectedTag = name;
                result.append(fragment);
            }
            else if (protectedTag != null || menuDepth > 0)
                result.append(fragment);
            else
            {
                var reference = references.matcher(fragment);
                StringBuilder replaced = new StringBuilder();
                while (reference.find())
                {
                    reference.appendReplacement(replaced,
                        java.util.regex.Matcher.quoteReplacement(links.get(reference.group())));
                    changed = true;
                }
                reference.appendTail(replaced);
                result.append(replaced);
            }
        }
        return changed ? withLinkStyle(result + "<!--comfort-description-links-->") : html; //$NON-NLS-1$
    }

    /**
     * Ссылку в описании параметра оформляем на её месте. Для остальных ссылок используем заголовок.
     */
    static String injectMemberSeeLinks(String html, List<MemberSeeLink> links)
    {
        // Уже есть элемент записи (подсказка параметров или вставленный блок) — не вставляем. Ищем
        // сам элемент, а не имя класса: стиль ссылок (withLinkStyle у ссылки на имя в заголовке)
        // кладёт в <head> «span.comfort-param-entry{…}», и конструктор не вставлялся (18.10 10:44).
        if (html == null || links.isEmpty() || html.contains("class=\"" + PARAM_ENTRY_CLASS)) //$NON-NLS-1$
            return html;
        String result = html;
        List<String> headingLinks = new ArrayList<>();
        for (MemberSeeLink link : links)
        {
            String decorated = injectParameterSeeLink(result, link);
            if (decorated.equals(result))
                headingLinks.add(link.headingHtml());
            result = decorated;
        }
        if (headingLinks.isEmpty())
            return withLinkStyle(result);
        int heading = result.indexOf("infocontrol-heading"); //$NON-NLS-1$
        if (heading < 0)
            heading = result.indexOf("contentassist-heading-content"); //$NON-NLS-1$
        int headingStart = heading < 0 ? -1 : result.indexOf('>', heading);
        int headingEnd = headingStart < 0 ? -1 : result.indexOf("</div>", headingStart); //$NON-NLS-1$
        if (headingEnd < 0)
            return result.equals(html) ? html : withLinkStyle(result);
        // «Параметр <Тип> Имя»: конструктор — внутри угловых скобок, сразу после типа.
        int insertAt = headingEnd;
        int closing = result.indexOf("&gt;", headingStart); //$NON-NLS-1$
        if (closing > headingStart && closing < headingEnd)
            insertAt = closing;
        return withLinkStyle(result.substring(0, insertAt) + " : " + String.join(", ", headingLinks) //$NON-NLS-1$ //$NON-NLS-2$
            + result.substring(insertAt));
    }

    private static String injectParameterSeeLink(String html, MemberSeeLink link)
    {
        String source = link.sourceHtml();
        if (source == null)
            return html;
        // Лишняя скобка может быть уже в LinkPart.getInitialContent() или только в HTML EDT.
        boolean hasOpening = source.indexOf('(') >= 0;
        String extraClosing = hasOpening || source.endsWith(")") ? "" : "\\)?"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        var description = java.util.regex.Pattern.compile(">\\s*" + java.util.regex.Pattern.quote(source) //$NON-NLS-1$
            + extraClosing + "\\s*<").matcher(html); //$NON-NLS-1$
        if (!description.find())
            return html;
        return html.substring(0, description.start() + 1) + link.inlineHtml()
            + html.substring(description.end() - 1);
    }

    /**
     * Добавляет стиль ссылок {@code comfort-param-link} (без подчёркивания, подчёркивание при наведении).
     * Цвета читаются из SWT, а подсказку считает фоновый поток TextViewerHoverManager.
     */
    static String withLinkStyle(String html)
    {
        Display display = Display.getDefault();
        String[] styled = new String[1];
        if (display.getThread() == Thread.currentThread())
            styled[0] = useClickableParameterStyle(html);
        else
            display.syncExec(() -> styled[0] = useClickableParameterStyle(html));
        return styled[0] != null ? styled[0] : html;
    }

    /** Класс ссылки в стиле ссылки на конструктор в подсказке члена. */
    static final String LINK_CLASS = PARAM_LINK_CLASS;

    /** Имена параметров и появляющееся при наведении меню действий. */
    private static String useClickableParameterStyle(String html)
    {
        if (html == null || html.contains("id=\"" + PARAM_LINK_STYLE_ID + "\"")) //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        int headEnd = html.indexOf("</head>"); //$NON-NLS-1$
        if (headEnd < 0)
            return null;
        String background = systemColorHex(SWT.COLOR_LIST_BACKGROUND);
        String foreground = systemColorHex(SWT.COLOR_LIST_FOREGROUND);
        String selectedBackground = systemColorHex(SWT.COLOR_LIST_SELECTION);
        String selectedForeground = systemColorHex(SWT.COLOR_LIST_SELECTION_TEXT);
        String style = "<style id=\"" + PARAM_LINK_STYLE_ID + "\">" //$NON-NLS-1$ //$NON-NLS-2$
            + "span." + PARAM_ENTRY_CLASS + "{position:relative;}" //$NON-NLS-1$ //$NON-NLS-2$
            + "span." + PARAM_EMPTY_ACTUAL_CLASS //$NON-NLS-1$
            + "{color:" + paramEmptyActualTextColorHex() + ";}" //$NON-NLS-1$
            + "span." + PARAM_LINK_CLASS //$NON-NLS-1$
            + "{color:inherit;text-decoration:none;cursor:pointer;}" //$NON-NLS-1$
            + "span." + PARAM_LINK_CLASS + ":hover,span." + PARAM_LINK_CLASS //$NON-NLS-1$ //$NON-NLS-2$
            + ":active{text-decoration:underline;}" //$NON-NLS-1$
            + "span." + PARAM_MENU_CLASS //$NON-NLS-1$
            + "{display:none;position:fixed;z-index:2147483647;width:max-content;" //$NON-NLS-1$
            + "max-width:calc(100vw - 8px);box-sizing:border-box;overflow:hidden;" //$NON-NLS-1$
            // text-indent наследуется от штатного «.parameter{text-indent:-2em}» и сдвигает пункты влево.
            + "padding:2px 0;white-space:nowrap;text-indent:0;" //$NON-NLS-1$
            + "font-weight:normal;color:" + foreground + ";background:" + background //$NON-NLS-1$ //$NON-NLS-2$
            + ";border:1px solid " + headingPrefixColorHex() //$NON-NLS-1$
            + ";box-shadow:1px 2px 4px rgba(0,0,0,.25);}" //$NON-NLS-1$
            + "span." + PARAM_MENU_ITEM_CLASS //$NON-NLS-1$
            + "{display:block;max-width:100%;box-sizing:border-box;overflow:hidden;" //$NON-NLS-1$
            + "text-overflow:ellipsis;padding:2px 7px;cursor:pointer;text-decoration:none;}" //$NON-NLS-1$
            + "span." + PARAM_MENU_ITEM_CLASS + ":hover" //$NON-NLS-1$ //$NON-NLS-2$
            + "{color:" + selectedForeground + ";background:" + selectedBackground + ";}" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + "</style>"; //$NON-NLS-1$
        // HTML2TextReader в штатном расчёте размера принимает даже внутри head
        // оператор «меньше» за начало тега и включает JavaScript в измеряемый текст.
        // В теле скрипта используем равнозначные сравнения через «больше».
        String script = "<script>" //$NON-NLS-1$
            + "window.comfortParamSelecting=false;" //$NON-NLS-1$
            + "function comfortParamMenuBlocked(e){if(window.comfortParamSelecting)return true;" //$NON-NLS-1$
            + "var s=window.getSelection?window.getSelection():null;if(!s||s.isCollapsed)return false;" //$NON-NLS-1$
            + "var sourceStart=document.createRange();sourceStart.selectNodeContents(e);" //$NON-NLS-1$
            + "sourceStart.setEndBefore(e.lastElementChild);var sourceEnd=sourceStart.cloneRange();" //$NON-NLS-1$
            + "sourceStart.collapse(true);sourceEnd.collapse(false);" //$NON-NLS-1$
            + "for(var i=0;s.rangeCount>i;i++){var start=s.getRangeAt(i).cloneRange(),end=start.cloneRange();" //$NON-NLS-1$
            + "start.collapse(true);end.collapse(false);" //$NON-NLS-1$
            + "if(0>start.compareBoundaryPoints(0,sourceEnd)&&end.compareBoundaryPoints(0,sourceStart)>0)return true;}" //$NON-NLS-1$
            + "return false;}" //$NON-NLS-1$
            + "if(document.addEventListener)document.addEventListener('selectionchange',function(){" //$NON-NLS-1$
            + "var menus=document.querySelectorAll('span." + PARAM_MENU_CLASS + "');" //$NON-NLS-1$ //$NON-NLS-2$
            + "for(var i=0;menus.length>i;i++)if(comfortParamMenuBlocked(menus[i].parentNode))" //$NON-NLS-1$
            + "menus[i].style.display='none';},true);" //$NON-NLS-1$
            + "function comfortParamMenuTarget(e){for(var n=e.target;n&&n!==document;n=n.parentNode)" //$NON-NLS-1$
            + "if(n.nodeType===1&&(' '+n.className+' ').indexOf(' " + PARAM_MENU_CLASS + " ')>=0)return true;" //$NON-NLS-1$ //$NON-NLS-2$
            + "return false;}" //$NON-NLS-1$
            + "function comfortTrackParamSelection(e){" //$NON-NLS-1$
            + "if(!window.comfortParamSelecting&&comfortParamMenuTarget(e))return;" //$NON-NLS-1$
            + "var down=!!(e.buttons&1);" //$NON-NLS-1$
            + "if(window.comfortParamSelecting===down)return;window.comfortParamSelecting=down;" //$NON-NLS-1$
            + "if(down){var menus=document.querySelectorAll('span." + PARAM_MENU_CLASS + "');" //$NON-NLS-1$ //$NON-NLS-2$
            + "for(var i=0;menus.length>i;i++)menus[i].style.display='none';}}" //$NON-NLS-1$
            + "if(document.addEventListener)['mousedown','mouseup','mousemove','mouseover'].forEach(function(t){" //$NON-NLS-1$
            + "document.addEventListener(t,comfortTrackParamSelection,true);});" //$NON-NLS-1$
            + "function comfortShowParamMenu(e){var m=e.lastChild,g=4;" //$NON-NLS-1$
            + "if(comfortParamMenuBlocked(e)){m.style.display='none';" //$NON-NLS-1$
            + "return;}" //$NON-NLS-1$
            + "m.style.fontSize=(window.getComputedStyle?window.getComputedStyle(e):e.currentStyle).fontSize;" //$NON-NLS-1$
            + "m.style.display='block';m.style.left='0px';m.style.top='0px';" //$NON-NLS-1$
            + "var r=e.getBoundingClientRect(),w=m.offsetWidth,h=m.offsetHeight;" //$NON-NLS-1$
            + "var vw=window.innerWidth||document.documentElement.clientWidth, vh=window.innerHeight||document.documentElement.clientHeight;" //$NON-NLS-1$
            + "m.style.left=Math.max(g,Math.min(r.left,vw-w-g))+'px';" //$NON-NLS-1$
            + "m.style.top=Math.max(g,Math.min(r.bottom,vh-h-g))+'px';" //$NON-NLS-1$
            + "}" //$NON-NLS-1$
            + "function comfortHideParamMenu(e){var m=e.lastChild;" //$NON-NLS-1$
            + "m.style.display='';m.style.left='';m.style.top='';}" //$NON-NLS-1$
            + "</script>"; //$NON-NLS-1$
        return html.substring(0, headEnd) + style + script + html.substring(headEnd);
    }

    private static String systemColorHex(int colorId)
    {
        Display display = Display.getCurrent() != null ? Display.getCurrent() : Display.getDefault();
        Color color = display.getSystemColor(colorId);
        return String.format(Locale.ROOT, "#%02X%02X%02X", //$NON-NLS-1$
            Integer.valueOf(color.getRed()), Integer.valueOf(color.getGreen()),
            Integer.valueOf(color.getBlue()));
    }

    /** Цвет текста слота без заполненного фактического аргумента: фиолетовый, читаемый и в тёмной теме. */
    private static String paramEmptyActualTextColorHex()
    {
        return ThemeAwareColors.isDarkTheme() ? "#B39DDB" : "#7E57C2"; //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Заголовок: {@code Владелец : Метод : Типы<br>(…параметры…)} вместо
     * {@code Функция|Процедура Типы Имя(…)}.
     */
    static String modifyHeadingHtml(String html, HoverContext ctx)
    {
        if (html == null || html.isEmpty())
            return null;

        String marker = "<span class=\"" + HEADING_CLASS + "\">"; //$NON-NLS-1$ //$NON-NLS-2$
        int spanStart = html.indexOf(marker);
        if (spanStart < 0)
            return null;

        int contentStart = spanStart + marker.length();
        if (html.indexOf(HEADING_PREFIX_CLASS, contentStart) >= 0)
            return null;

        int brPos = html.indexOf("<br>", contentStart); //$NON-NLS-1$
        int firstParen = indexOfHeadingSignatureParen(html, contentStart);
        if (firstParen < 0)
            return null;
        if (brPos >= 0 && brPos < firstParen)
            return null;

        int spanEnd = html.indexOf("</span>", contentStart); //$NON-NLS-1$
        if (spanEnd >= 0 && firstParen > spanEnd)
            return null;

        String before = html.substring(contentStart, firstParen);
        String rebuilt = rebuildHeadingPrefix(before, ctx);
        String prefix = colorizeHeadingPrefix(rebuilt != null ? rebuilt : before);
        String withParen = html.substring(0, contentStart) + prefix + "<br>(" //$NON-NLS-1$
            + html.substring(firstParen + 1);
        String withOptional = rewriteHeadingOptionalParams(withParen, ctx);
        return withOptional != null ? withOptional : withParen;


    }

    /**
     * Часть заголовка до списка параметров ({@code Владелец : Метод : Типы}) —
     * приглушённым цветом: так сразу видно, где начинаются параметры.
     */
    private static String colorizeHeadingPrefix(String prefixHtml)
    {
        if (prefixHtml == null || prefixHtml.isBlank()
            || prefixHtml.contains(HEADING_PREFIX_CLASS))
            return prefixHtml;
        return "<span class=\"" + HEADING_PREFIX_CLASS + "\" style=\"color:" //$NON-NLS-1$ //$NON-NLS-2$
            + headingPrefixColorHex() + "\">" + prefixHtml + "</span>"; //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Цвет приглушённого текста: смесь цвета текста и фона списка текущей темы —
     * тише основного текста и читаем и в светлой, и в тёмной теме.
     */
    private static String headingPrefixColorHex()
    {
        Display display = Display.getCurrent() != null ? Display.getCurrent() : Display.getDefault();
        Color foreground = display.getSystemColor(SWT.COLOR_LIST_FOREGROUND);
        Color background = display.getSystemColor(SWT.COLOR_LIST_BACKGROUND);
        return String.format(Locale.ROOT, "#%02X%02X%02X", //$NON-NLS-1$
            Integer.valueOf(mixChannel(foreground.getRed(), background.getRed())),
            Integer.valueOf(mixChannel(foreground.getGreen(), background.getGreen())),
            Integer.valueOf(mixChannel(foreground.getBlue(), background.getBlue())));
    }

    private static int mixChannel(int foreground, int background)
    {
        double mixed = foreground * HEADING_PREFIX_TEXT_WEIGHT
            + background * (1 - HEADING_PREFIX_TEXT_WEIGHT);
        return Math.max(0, Math.min(255, (int)Math.round(mixed)));
    }

    /**
     * Необязательные параметры в сигнатуре: {@code (Колонки, Строки?)} вместо
     * штатных {@code [Строки]}. Виртуальные слоты за последним формальным — как {@code ?}:
     * и уже присутствующие в тексте вызова {@link #extraSlotsAlreadyTyped} (запятая после
     * формальных, независимо от каретки), и до каретки. Текущий из них жирный
     * (прокрутка к {@code <b>}). Слот несёт подменю «Факт=…» и переход к аргументу вызова,
     * как реальный параметр, а при пустом фактическом аргументе — фиолетовый цвет текста
     * (фон слишком броский).
     */
    private static String rewriteHeadingOptionalParams(String html, HoverContext ctx)
    {
        if (html == null || ctx == null || ctx.pages == null || ctx.pages.isEmpty()
            || ctx.pageIndex < 0 || ctx.pageIndex >= ctx.pages.size())
            return null;
        int open = html.indexOf("<br>("); //$NON-NLS-1$
        if (open < 0)
            return null;
        open += "<br>".length(); //$NON-NLS-1$
        // open указывает на '('
        int markedStart = html.indexOf(PARAM_LIST_START_MARK, open + 1);
        int markedEnd = markedStart >= 0
            ? html.indexOf(PARAM_LIST_END_MARK, markedStart + PARAM_LIST_START_MARK.length()) : -1;
        int close = markedStart < 0 ? html.indexOf(')', open + 1) : -1;
        if ((markedStart < 0 && close < 0) || (markedStart >= 0 && markedEnd < 0))
            return null;
        Object page = ctx.pages.get(ctx.pageIndex);
        Object paramsObj = Global.getField(page, "params"); //$NON-NLS-1$
        List<?> params = paramsObj instanceof List<?> typed ? typed : Collections.emptyList();
        int formalCount = params.size();
        int highlight = currentParamHighlightIndex(ctx, formalCount);
        int extraByCaret = extraUnknownParamCount(ctx, formalCount);
        int extraUnknown = Math.max(extraByCaret, extraSlotsAlreadyTyped(ctx, formalCount));
        if (params.isEmpty() && extraUnknown == 0)
            return null;
        StringBuilder list = new StringBuilder();
        if (isStrTemplatePage(ctx))
        {
            // СтрШаблон: со второго параметра слоты — номера «1», «2», … (по плейсхолдерам
            // %1, %2 в шаблоне), вместо формального «Значение1-Значение10». Вся сигнатура
            // рисуется здесь, хвостовой цикл ниже для неё не запускается.
            appendStrTemplateParams(list, ctx, params);
        }
        else if (!params.isEmpty() && isStructureKeysPage(ctx, page))
        {
            // Страница «По ключу и значениям» сама рисует и все ключи, и виртуальные слоты
            // (до каретки и по факту вызова) — хвостовой цикл ниже для неё не запускается,
            // иначе слот за последним ключом выходил бы дважды.
            appendStructureKeyParams(list, ctx, params.get(0));
        }
        else
        {
            for (int i = 0; i < params.size(); i++)
            {
                Object paramContent = params.get(i);
                if (paramContent == null)
                    continue;
                String name = asString(Global.invoke(paramContent, "getName")); //$NON-NLS-1$
                if (name == null || name.isBlank())
                    continue;
                appendParamEntry(list, ctx, i,
                    name.trim() + (isParamOptional(paramContent) ? "?" : ""), //$NON-NLS-1$ //$NON-NLS-2$
                    i == highlight, true);
            }
            for (int e = 0; e < extraUnknown; e++)
            {
                // Слоты за кареточным здесь только докручиваются: жирный всегда на слоте каретки,
                // а не на последнем из уже набранных (запятые после каретки). Как у реального
                // параметра — подменю «Факт=…», ссылка перехода к аргументу и фиолетовый цвет
                // текста пустого фактического аргумента.
                boolean current = highlight < 0 && e == extraByCaret - 1;
                appendParamEntry(list, ctx, formalCount + e, "?", current, true); //$NON-NLS-1$
            }
        }
        if (list.length() == 0)
            return null;
        if (markedStart >= 0)
            return html.substring(0, markedStart + PARAM_LIST_START_MARK.length()) + list
                + html.substring(markedEnd);
        return html.substring(0, open + 1) + PARAM_LIST_START_MARK + list
            + PARAM_LIST_END_MARK + html.substring(close);
    }

    /** Имя параметра с меню действий; {@code label} уже с признаком необязательности. */
    private static void appendParamEntry(StringBuilder list, HoverContext ctx, int index,
        String label, boolean current, boolean tintWhenEmptyActual)
    {
        if (list.length() > 0)
            list.append(", "); //$NON-NLS-1$
        if (current)
            list.append("<b>"); //$NON-NLS-1$
        list.append("<span class=\"").append(PARAM_ENTRY_CLASS); //$NON-NLS-1$
        if (tintWhenEmptyActual && actualArgTextBlank(ctx, index))
            list.append(' ').append(PARAM_EMPTY_ACTUAL_CLASS);
        list.append("\" onmouseenter=\"comfortShowParamMenu(this)\"") //$NON-NLS-1$
            .append(" onmouseleave=\"comfortHideParamMenu(this)\">"); //$NON-NLS-1$
        list.append("<span class=\"").append(PARAM_LINK_CLASS) //$NON-NLS-1$
            .append("\" onmousedown=\"if(event.ctrlKey)event.preventDefault();\"") //$NON-NLS-1$
            .append(" onclick=\"").append(PARAM_BROWSER_FUNCTION_NAME) //$NON-NLS-1$
            .append("(event.ctrlKey?'copy':'activate',").append(index) //$NON-NLS-1$
            .append(");return false;\">"); //$NON-NLS-1$
        list.append(escapeHtml(label));
        list.append("</span>"); //$NON-NLS-1$
        appendParameterMenu(list, ctx, index);
        list.append("</span>"); //$NON-NLS-1$
        if (current)
            list.append("</b>"); //$NON-NLS-1$
    }

    /** {@code true} — фактический аргумент слота отсутствует или пуст (формальный параметр не заполнен). */
    private static boolean actualArgTextBlank(HoverContext ctx, int index)
    {
        if (ctx == null || ctx.actualArgTexts == null || index < 0
            || index >= ctx.actualArgTexts.size())
            return true;
        String actual = ctx.actualArgTexts.get(index);
        return actual == null || actual.isBlank();
    }

    /**
     * {@code Новый Структура("а, б", …)}: {@code (Ключи, а?, б?)} вместо {@code (Ключи, Значения?)}.
     * Аргументы сверх ключей, уже набранные в вызове или до каретки, — {@code ?},
     * как у прочих лишних слотов, с подменю «Факт=…» и переходом к аргументу.
     */
    private static void appendStructureKeyParams(StringBuilder list, HoverContext ctx,
        Object keysParam)
    {
        int current = ctx.currentArgIndex >= 0 ? ctx.currentArgIndex : ctx.paramIndex;
        String keysName = keysParam != null
            ? asString(Global.invoke(keysParam, "getName")) : null; //$NON-NLS-1$
        if (keysName == null || keysName.isBlank())
            keysName = "Ключи"; //$NON-NLS-1$
        appendParamEntry(list, ctx, 0, keysName.trim(), current == 0, false);
        List<String> keys = ctx.structureKeys;
        for (int k = 0; k < keys.size(); k++)
        {
            String key = keys.get(k);
            appendParamEntry(list, ctx, k + 1, key.isEmpty() ? "?" : key + "?", //$NON-NLS-1$ //$NON-NLS-2$
                current == k + 1, true);
        }
        // Слоты за последним ключом — показывать сразу по факту вызова (запятые),
        // а не только до каретки; жирный остаётся на слоте каретки. Как у прочих слотов
        // с пустым фактическим аргументом — фиолетовый цвет текста.
        int lastSlot = Math.max(current, actualSlotsInCall(ctx) - 1);
        for (int slot = keys.size() + 1; slot <= lastSlot; slot++)
        {
            appendParamEntry(list, ctx, slot, "?", slot == current, true); //$NON-NLS-1$
        }
    }

    /**
     * {@code СтрШаблон(Шаблон, 1, 2, …)}: значение параметра 1 — плейсхолдер {@code %1},
     * параметра 2 — {@code %2} и т.д. Одинаковая строка в обоих синтаксисах (устаревшем
     * 1С:Предприятие 8.3 и двойном именовании).
     */
    private static void appendStrTemplateParams(StringBuilder list, HoverContext ctx,
        List<?> params)
    {
        int current = ctx.currentArgIndex >= 0 ? ctx.currentArgIndex : ctx.paramIndex;
        Object templateParam = params.isEmpty() ? null : params.get(0);
        String templateName = templateParam != null
            ? asString(Global.invoke(templateParam, "getName")) : null; //$NON-NLS-1$
        if (templateName == null || templateName.isBlank())
            templateName = "Шаблон"; //$NON-NLS-1$
        appendParamEntry(list, ctx, 0, templateName.trim(), current == 0, false);
        // Слоты с 1-й позиции — номера значений: первый параметр — %1, второй — %2 и т.д.
        // Показывать и по факту вызова (запятые), а не только до каретки; жирный — на слоте
        // каретки. Пустой фактический аргумент — фиолетовым цветом текста, как у прочих
        // лишних слотов.
        int lastSlot = Math.max(current, actualSlotsInCall(ctx) - 1);
        for (int slot = 1; slot <= lastSlot; slot++)
        {
            appendParamEntry(list, ctx, slot, String.valueOf(slot), slot == current, true);
        }
    }

    private static void appendParameterMenu(StringBuilder html, HoverContext ctx, int paramIndex)
    {
        String actual = paramIndex >= 0 && paramIndex < ctx.actualArgTexts.size()
            ? ctx.actualArgTexts.get(paramIndex) : ""; //$NON-NLS-1$
        html.append("<span class=\"").append(PARAM_MENU_CLASS).append("\">"); //$NON-NLS-1$ //$NON-NLS-2$
        appendParameterMenuItem(html, "actual", paramIndex, //$NON-NLS-1$
            abbreviateParameterMenuText("Факт=" + (actual != null ? actual : "")), true); //$NON-NLS-1$ //$NON-NLS-2$
        html.append("</span>"); //$NON-NLS-1$
    }

    private static String abbreviateParameterMenuText(String text)
    {
        if (text == null)
            return ""; //$NON-NLS-1$
        int codePoints = text.codePointCount(0, text.length());
        if (codePoints <= PARAM_MENU_TEXT_MAX_LENGTH)
            return text;
        int prefixLength = PARAM_MENU_TEXT_MAX_LENGTH - 3;
        int end = text.offsetByCodePoints(0, prefixLength);
        return text.substring(0, end) + "..."; //$NON-NLS-1$
    }

    private static void appendParameterMenuItem(StringBuilder html, String action,
        int paramIndex, String text, boolean selectWithCtrl)
    {
        html.append("<span class=\"").append(PARAM_MENU_ITEM_CLASS) //$NON-NLS-1$
            .append("\" onmousedown=\"if(event.ctrlKey)event.preventDefault();\"") //$NON-NLS-1$
            .append(" onclick=\"").append(PARAM_BROWSER_FUNCTION_NAME); //$NON-NLS-1$
        if (selectWithCtrl)
            html.append("(event.ctrlKey?'actualSelect':'").append(action).append("',"); //$NON-NLS-1$ //$NON-NLS-2$
        else
            html.append("('").append(action).append("',"); //$NON-NLS-1$ //$NON-NLS-2$
        html.append(paramIndex).append(");return false;\">") //$NON-NLS-1$
            .append(escapeHtml(text)).append("</span>"); //$NON-NLS-1$
    }

    static void appendConstructorVariableMenuItem(StringBuilder html, String token, int index)
    {
        appendParameterMenuItem(html, CONSTRUCTOR_VARIABLE_ACTION + token, index, CREATE_VARIABLE_LABEL, false);
    }

    /**
     * Индекс жирного формального параметра. {@code -1} — каретка за последним
     * (EDT зажимает {@code paramIndex}): в заголовке жирный слот {@code ?}.
     */
    private static int currentParamHighlightIndex(HoverContext ctx, int formalCount)
    {
        if (ctx == null || formalCount <= 0)
            return -1;
        if (ctx.currentArgIndex >= 0)
        {
            if (ctx.currentArgIndex >= formalCount)
            {
                if (signatureAllowsExtraArgs(ctx, formalCount))
                    return formalCount - 1;
                return -1;
            }
            return ctx.currentArgIndex;
        }
        return ctx.paramIndex;
    }

    /**
     * Несуществующие слоты от первого сверх формальных до каретки включительно.
     * Для сигнатуры с неограниченным хвостом ({@code maxParams < 0}) — 0.
     */
    private static int extraUnknownParamCount(HoverContext ctx, int formalCount)
    {
        if (ctx == null || ctx.currentArgIndex < 0 || formalCount < 0)
            return 0;
        if (ctx.currentArgIndex < formalCount)
            return 0;
        if (formalCount > 0 && signatureAllowsExtraArgs(ctx, formalCount))
            return 0;
        return ctx.currentArgIndex - formalCount + 1;
    }

    private static boolean signatureAllowsExtraArgs(HoverContext ctx, int formalCount)
    {
        if (ctx == null)
            return false;
        if (ctx.method != null)
        {
            EList<ParamSet> sets = ctx.method.getParamSet();
            if (sets != null && !sets.isEmpty())
            {
                ParamSet matched = null;
                for (ParamSet set : sets)
                {
                    if (set == null || set.getParams() == null)
                        continue;
                    if (set.getParams().size() != formalCount)
                        continue;
                    if (set.getMaxParams() < 0)
                        return true;
                    matched = set;
                }
                if (matched != null)
                    return matched.getMaxParams() < 0;
                ParamSet first = sets.get(0);
                return first != null && first.getMaxParams() < 0;
            }
        }
        return constructorAllowsExtraArgs(ctx.constructorType, formalCount);
    }

    private static boolean constructorAllowsExtraArgs(Type type, int formalCount)
    {
        if (type == null || formalCount < 0)
            return false;
        List<Ctor> ctors = Global.typeConstructors(type);
        if (ctors.isEmpty())
            return false;
        Ctor matched = null;
        for (Ctor ctor : ctors)
        {
            if (ctor == null || ctor.getParams() == null)
                continue;
            if (ctor.getParams().size() != formalCount)
                continue;
            if (ctor.getMaxParams() < 0)
                return true;
            matched = ctor;
        }
        if (matched != null)
            return matched.getMaxParams() < 0;
        Ctor first = ctors.get(0);
        return first != null && first.getMaxParams() < 0;
    }

    private static boolean isParamOptional(Object paramContent)
    {
        if (paramContent == null)
            return false;
        Object required = Global.invoke(paramContent, "isRequired"); //$NON-NLS-1$
        if (required instanceof Boolean req)
            return !req.booleanValue();
        Object optional = Global.invoke(paramContent, "getOptional"); //$NON-NLS-1$
        if (optional instanceof Boolean opt && opt.booleanValue())
            return true;
        String def = asString(Global.invoke(paramContent, "getDefaultDescription")); //$NON-NLS-1$
        return def != null && !def.isBlank();
    }

    /** {@code Владелец : Метод : Типы} (типы — HTML со ссылками, если есть). */
    private static String rebuildHeadingPrefix(String beforeHtml, HoverContext ctx)
    {
        String methodName = resolveHeadingMethodName(ctx, beforeHtml);
        if (methodName == null || methodName.isEmpty())
            return null;
        String owner = resolveHeadingOwner(ctx);
        String returnTypes = resolveHeadingReturnTypes(ctx, beforeHtml, methodName);
        StringBuilder sb = new StringBuilder();
        if (ctx != null && ctx.directive != null && !ctx.directive.isBlank())
        {
            sb.append("<span class=\"comfort-directive\">"); //$NON-NLS-1$
            sb.append(escapeHtml(ctx.directive));
            sb.append("</span> "); //$NON-NLS-1$
        }
        if (owner != null && !owner.isEmpty())
        {
            sb.append(escapeHtml(owner));
            sb.append(" : "); //$NON-NLS-1$
        }
        sb.append(escapeHtml(methodName));
        if (returnTypes != null && !returnTypes.isBlank())
        {
            sb.append(" : "); //$NON-NLS-1$
            sb.append(returnTypes.trim());
        }
        return sb.toString();
    }

    private static Object resolveViewPage(HoverContext ctx)
    {
        Object page = pageAt(ctx);
        if (page == null)
            return null;
        Object viewPage = Global.invoke(page, "getViewPage"); //$NON-NLS-1$
        if (viewPage != null)
            return viewPage;
        viewPage = Global.getField(page, "viewPage"); //$NON-NLS-1$
        if (viewPage != null)
            return viewPage;
        // ConstructorBslDocumentationPage — сама CA-страница с typeReference
        if (Global.getField(page, "typeReference") != null) //$NON-NLS-1$
            return page;
        return null;
    }

    private static String resolveHeadingMethodName(HoverContext ctx, String beforeHtml)
    {
        Object viewPage = resolveViewPage(ctx);
        if (viewPage != null)
        {
            String name = asString(Global.invoke(viewPage, "getFirstName")); //$NON-NLS-1$
            if (name != null && !name.isBlank())
                return name.trim();
        }
        if (ctx != null && ctx.method != null)
        {
            String fromMethod = duallyNamedText(ctx.method);
            if (fromMethod != null && !fromMethod.isEmpty())
                return fromMethod;
        }
        if (ctx != null && ctx.pages != null && ctx.pageIndex >= 0
            && ctx.pageIndex < ctx.pages.size())
        {
            String name = asString(Global.invoke(ctx.pages.get(ctx.pageIndex), "getName")); //$NON-NLS-1$
            if (name != null && !name.isBlank())
                return name.trim();
        }
        return extractMethodNameFromHeading(beforeHtml);
    }

    private static String resolveHeadingOwner(HoverContext ctx)
    {
        String link = null;
        String moduleOwner = null;
        String fromTitle = null;
        String typeName = null;
        String containerName = null;
        String fallback = null;
        String picked = null;

        Object viewPage = resolveViewPage(ctx);
        if (viewPage != null)
        {
            link = asString(Global.invoke(viewPage, "getLink")); //$NON-NLS-1$
            if (link != null && !link.isBlank())
            {
                moduleOwner = GetRef.moduleOwnerFromDocumentationLink(link.trim());
                if (moduleOwner != null && !moduleOwner.isBlank())
                {
                    picked = moduleOwner;
                }
            }
            if (picked == null)
            {
                fromTitle = ownerFromExternalTitle(viewPage);
                if (isHumanOwnerName(fromTitle))
                {
                    picked = fromTitle;
                }
            }
            if (picked == null)
            {
                Object typeRef = Global.getField(viewPage, "typeReference"); //$NON-NLS-1$
                typeName = shortStringIfHuman(typeRef);
                if (typeName != null)
                {
                    picked = typeName;
                }
            }
            if (picked == null)
            {
                Object container = Global.invoke(viewPage, "getContainer"); //$NON-NLS-1$
                containerName = shortStringIfHuman(container);
                if (containerName != null)
                {
                    picked = containerName;
                }
            }
        }
        if (picked == null)
        {
            fallback = resolveMethodOwnerName(ctx);
            if (fallback != null && !fallback.isBlank())
            {
                picked = fallback;
            }
        }
        return picked;
    }

    private static String ownerFromExternalTitle(Object viewPage)
    {
        String ext = asString(Global.invoke(viewPage, "getExternalTitle")); //$NON-NLS-1$
        if (ext == null || ext.isBlank())
            return null;
        String plain = stripHtml(ext).trim();
        int dot = plain.lastIndexOf('.');
        if (dot > 0)
            return plain.substring(0, dot).trim();
        return null;
    }

    private static String shortStringIfHuman(Object obj)
    {
        if (obj == null)
            return null;
        String shortName = asString(Global.invoke(obj, "toShortString")); //$NON-NLS-1$
        return isHumanOwnerName(shortName) ? shortName.trim() : null;
    }

    private static boolean isHumanOwnerName(String name)
    {
        if (name == null || name.isBlank())
            return false;
        String trimmed = name.trim();
        return !trimmed.contains(":/") //$NON-NLS-1$
            && !trimmed.startsWith("platform") //$NON-NLS-1$
            && !trimmed.startsWith("v8help") //$NON-NLS-1$
            && !trimmed.startsWith("http:") //$NON-NLS-1$
            && !trimmed.startsWith("https:"); //$NON-NLS-1$
    }

    private static String resolveHeadingReturnTypes(HoverContext ctx, String beforeHtml,
        String methodName)
    {
        Object viewPage = resolveViewPage(ctx);
        if (viewPage != null)
        {
            Object returned = Global.invoke(viewPage, "getReturnedValue"); //$NON-NLS-1$
            if (returned != null)
            {
                String html = formatValueContentTypesHtml(returned,
                    MAX_HEADING_RETURN_TYPE_ELEMENTS);
                if (html != null && !html.isBlank())
                    return html;
            }
        }
        if (ctx != null && ctx.method != null && ctx.method.isRetVal())
        {
            EList<TypeItem> types = ctx.method.getRetValType();
            if (types != null && !types.isEmpty())
            {
                StringBuilder sb = new StringBuilder();
                int count = 0;
                boolean truncated = false;
                for (TypeItem type : types)
                {
                    String name = formatTypeItem(type);
                    if (name == null || name.isEmpty())
                        continue;
                    if (count >= MAX_HEADING_RETURN_TYPE_ELEMENTS)
                    {
                        truncated = true;
                        break;
                    }
                    if (sb.length() > 0)
                        sb.append(','); //$NON-NLS-1$
                    sb.append(escapeHtml(name));
                    count++;
                }
                if (truncated)
                    sb.append("..."); //$NON-NLS-1$
                if (sb.length() > 0)
                    return sb.toString();
            }
        }
        return extractReturnTypesHtmlFromHeading(beforeHtml, methodName);
    }

    private static String extractReturnTypesHtmlFromHeading(String beforeHtml, String methodName)
    {
        if (beforeHtml == null || methodName == null || methodName.isBlank())
            return null;
        String plain = stripHtml(beforeHtml);
        if (plain == null)
            return null;
        plain = stripKindKeyword(plain.trim());
        int methodPos = plain.lastIndexOf(methodName);
        if (methodPos < 0)
            return null;
        plain = plain.substring(0, methodPos).trim();
        if (plain.isEmpty())
            return null;
        return escapeHtml(limitCommaSeparatedPlain(plain, MAX_HEADING_RETURN_TYPE_ELEMENTS));
    }

    /**
     * Оставляет первые {@code maxElements} фрагментов через запятую; при обрезке — "...".
     */
    private static String limitCommaSeparatedPlain(String plain, int maxElements)
    {
        if (plain == null || plain.isBlank() || maxElements <= 0)
            return plain;
        int count = 0;
        int cut = -1;
        for (int i = 0; i < plain.length(); i++)
        {
            if (plain.charAt(i) != ',')
                continue;
            count++;
            if (count == maxElements)
            {
                cut = i;
                break;
            }
        }
        if (cut < 0)
            return plain;
        return plain.substring(0, cut) + "..."; //$NON-NLS-1$
    }

    private static String resolveMethodDisplayName(HoverContext ctx, String beforeHtml)
    {
        return resolveHeadingMethodName(ctx, beforeHtml);
    }

    private static String resolveMethodOwnerName(HoverContext ctx)
    {
        if (ctx == null || ctx.method == null)
            return null;
        for (EObject cur = ctx.method.eContainer(); cur != null; cur = cur.eContainer())
        {
            if (cur instanceof TypeItem typeItem)
            {
                String name = formatTypeItem(typeItem);
                if (name != null && !name.isEmpty())
                    return name;
            }
        }
        return null;
    }

    private static String extractMethodNameFromHeading(String beforeHtml)
    {
        String plain = stripHtml(beforeHtml);
        if (plain == null)
            return null;
        plain = plain.trim();
        plain = stripKindKeyword(plain);
        int sp = plain.lastIndexOf(' ');
        if (sp >= 0)
            plain = plain.substring(sp + 1).trim();
        return plain.isEmpty() ? null : plain;
    }

    private static String stripKindKeyword(String plain)
    {
        if (plain == null || plain.isEmpty())
            return plain;
        String[] kinds = {
            "Функция", "Процедура", "Function", "Procedure" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        };
        for (String kind : kinds)
        {
            if (plain.length() >= kind.length()
                && plain.regionMatches(true, 0, kind, 0, kind.length()))
            {
                String rest = plain.substring(kind.length()).trim();
                return rest;
            }
        }
        return plain;
    }

    private static String duallyNamedText(DuallyNamedElement element)
    {
        if (element == null)
            return null;
        String ru = element.getNameRu();
        if (ru != null && !ru.isEmpty())
            return ru;
        String name = element.getName();
        return name != null && !name.isEmpty() ? name : null;
    }

    static String modifyContentHtml(String html, HoverContext ctx)
    {
        if (html == null || html.isEmpty())
            return null;

        int typeClassPos = indexOfClassAttribute(html, TYPE_CLASS);
        if (typeClassPos < 0)
            return null;

        int typeDivStart = html.lastIndexOf("<div", typeClassPos); //$NON-NLS-1$
        if (typeDivStart < 0)
            return null;
        int typeInnerStart = html.indexOf('>', typeClassPos);
        if (typeInnerStart < 0)
            return null;
        typeInnerStart++;
        int typeInnerEnd = html.indexOf("</div>", typeInnerStart); //$NON-NLS-1$
        if (typeInnerEnd < 0)
            return null;

        String oldTypeInner = html.substring(typeInnerStart, typeInnerEnd);
        String typeOpen = html.substring(typeDivStart, typeInnerStart);
        var previousIndex = CONTENT_PARAM_INDEX.matcher(typeOpen);
        // База — только типы (без «Тип:» / «Типы:»), со ссылками если есть
        String typeBase = stripTypeLabel(stripComfortMeta(oldTypeInner));

        String description = null;
        String defaultDescription = null;
        Boolean isOut = null;
        String paramName = null;
        Object paramContent = null;
        boolean currentParam = false;
        int parameterIndex = -1;
        boolean virtualParam = false;
        boolean staleContent = false;

        if (ctx != null && ctx.pages != null && !ctx.pages.isEmpty()
            && ctx.pageIndex >= 0 && ctx.pageIndex < ctx.pages.size())
        {
            Object page = ctx.pages.get(ctx.pageIndex);
            virtualParam = extraUnknownParamCount(ctx, countPageParams(page)) > 0;
            int highlight = currentParamHighlightIndex(ctx, countPageParams(page));
            // showPage и перерисовка заголовка могут опередить загрузку HTML браузером.
            String selectedIndex = Integer.toString(highlight);
            staleContent = previousIndex.find() ? !selectedIndex.equals(previousIndex.group(1))
                : highlight != ctx.paramIndex;
            if (staleContent)
                typeBase = ""; //$NON-NLS-1$
            typeOpen = previousIndex.replaceFirst(""); //$NON-NLS-1$
            typeOpen = typeOpen.substring(0, typeOpen.length() - 1)
                + " data-comfort-param-index=\"" + selectedIndex + "\">"; //$NON-NLS-1$ //$NON-NLS-2$
            currentParam = highlight >= 0;
            parameterIndex = highlight;
            paramContent = currentParam ? Global.invoke(page, "getParameter", //$NON-NLS-1$
                Integer.valueOf(highlight)) : null;
            if (paramContent != null)
            {
                paramName = asString(Global.invoke(paramContent, "getName")); //$NON-NLS-1$
                Object sourceParameter = ParameterSeeLinks.parameter(ctx, paramName);
                if (sourceParameter != null)
                {
                    paramContent = sourceParameter;
                    typeBase = formatParamContentTypesHtml(sourceParameter);
                }
                defaultDescription = asString(Global.invoke(paramContent, "getDefaultDescription")); //$NON-NLS-1$
                if (defaultDescription == null || defaultDescription.isBlank())
                    defaultDescription = keptDefaultValueText(ctx, paramName);
                Object value = Global.invoke(paramContent, "getValue"); //$NON-NLS-1$
                description = resolveParamDescription(value, ctx.method, paramName);
                // Если в HTML типов нет <a>, пересобрать ссылки из IPageReference
                if (!typeBase.contains("<a ")) //$NON-NLS-1$
                {
                    String linkedTypes = formatParamContentTypesHtml(paramContent);
                    if (linkedTypes != null && !linkedTypes.isEmpty())
                        typeBase = linkedTypes;
                    else if (stripHtml(typeBase).isEmpty())
                    {
                        String fallbackTypes = formatParamContentTypes(paramContent);
                        if (fallbackTypes != null && !fallbackTypes.isEmpty())
                            typeBase = escapeHtml(fallbackTypes);
                    }
                }
                // Метод чужого модуля: в копии модуля у вызывающего редактора типы не рассчитаны.
                if (!virtualParam && stripHtml(typeBase).isEmpty())
                {
                    ForeignParamTypes.ParamInfo foreign = ForeignParamTypes.info(ctx, paramName);
                    if (foreign != null)
                    {
                        // Обе части — из одной модели цели: копия у вызывающего редактора
                        // не видит несохранённых правок целевого модуля.
                        if (foreign.types() != null && !foreign.types().isEmpty())
                            typeBase = foreign.types();
                        defaultDescription = foreign.defaultValue();
                    }
                }
            }
            isOut = resolveIsOut(ctx, paramName, paramContent);
        }

        if (currentParam && !staleContent && (description == null || description.isEmpty()))
            description = normalizeDescription(extractExpandedDescription(html));

        if (virtualParam)
        {
            // Каретка стоит на несуществующем параметре (в заголовке он показан как «?»).
            // Тип и описание в штатном HTML — от последнего формального параметра: EDT
            // прижимает номер параметра к paramSize-1. К введённому значению они
            // отношения не имеют, поэтому гасим их, а не оставляем как есть.
            typeBase = ""; //$NON-NLS-1$
            description = null;
            defaultDescription = null;
            isOut = null;
        }
        // Слот значения ключа структуры: тип этого ключа вместо «Произвольный» (issue 888).
        String keyType = structureKeyTypeHtml(ctx);
        if (keyType != null)
            typeBase = keyType;

        String directionPrefix = buildDirectionPrefix(ctx, paramName, isOut);
        String descriptionHtml = currentParam && !virtualParam && paramName != null
            && description != null && !description.isBlank()
                ? ParameterSeeLinks.descriptionHtml(ctx, paramName, description) : null;
        String suffix = buildMetaSuffix(defaultDescription, description, descriptionHtml);
        String seeLinks = !virtualParam && paramName != null
            ? ParameterSeeLinks.html(ctx, paramName) : ""; //$NON-NLS-1$
        typeOpen = CONSTRUCTOR_PARAMETER_INDEX.matcher(typeOpen).replaceFirst(""); //$NON-NLS-1$
        if (!virtualParam && paramName != null && parameterIndex >= 0 && actualArgTextBlank(ctx, parameterIndex))
        {
            typeBase = MetadataTypeMenu.markParameterTypes(typeBase, parameterIndex);
            typeOpen = typeOpen.substring(0, typeOpen.length() - 1) + " " //$NON-NLS-1$
                + MetadataTypeMenu.CONSTRUCTOR_PARAMETER_ATTRIBUTE + "=\"" + parameterIndex + "\">"; //$NON-NLS-1$ //$NON-NLS-2$
        }
        // Единый вид с подсказкой члена: «<Типы : Конструктор()>».
        String newTypeInner = directionPrefix
            + (stripHtml(typeBase).isEmpty() && seeLinks.isEmpty() ? "" //$NON-NLS-1$
                : "&lt;" + typeBase + seeLinks + "&gt;") + suffix; //$NON-NLS-1$ //$NON-NLS-2$
        if (!virtualParam && !staleContent && newTypeInner.isEmpty())
            return null;
        boolean hasEnrichment = virtualParam || staleContent
            || !stripHtml(typeBase).isEmpty()
            || !seeLinks.isEmpty()
            || isOut != null
            || (defaultDescription != null && !defaultDescription.isBlank())
            || (description != null && !description.isBlank());
        if (!hasEnrichment)
            return null;

        if (!typeOpen.contains(COMFORT_META_MARKER))
        {
            String replaced = replaceClassAttribute(typeOpen, TYPE_CLASS,
                TYPE_CLASS + " " + COMFORT_META_MARKER); //$NON-NLS-1$
            if (replaced != null)
                typeOpen = replaced;
            else
            {
                int gt = typeOpen.lastIndexOf('>');
                if (gt >= 0)
                    typeOpen = typeOpen.substring(0, gt) + " data-comfort=\"1\"" //$NON-NLS-1$
                        + typeOpen.substring(gt);
            }
        }

        StringBuilder out = new StringBuilder(html.length() + 64);
        out.append(html, 0, typeDivStart);
        out.append(typeOpen);
        out.append(newTypeInner);
        out.append("</div>"); //$NON-NLS-1$

        int afterTypeDiv = typeInnerEnd + "</div>".length(); //$NON-NLS-1$
        // Убирать пустой блок и описание, уже перенесённое в строку типа.
        // Непустое описание, которое не удалось перенести, оставляем раскрываемым.
        // На виртуальном параметре блок «Описание» тоже от последнего формального —
        // убираем вместе с типом.
        boolean inlinedDescription = description != null && !description.isBlank();
        boolean emptyDescription = isEmptyParamDescription(paramContent);
        int descClassPos = inlinedDescription || virtualParam || emptyDescription || staleContent
            ? indexOfClassAttribute(html, DESC_CLASS, afterTypeDiv)
            : -1;
        if (descClassPos >= 0)
        {
            int descDivStart = html.lastIndexOf("<div", descClassPos); //$NON-NLS-1$
            int descDivEnd = findMatchingDivEnd(html, descDivStart);
            if (descDivStart >= afterTypeDiv && descDivEnd > descDivStart)
            {
                out.append(html, afterTypeDiv, descDivStart);
                out.append(html, descDivEnd, html.length());
                return out.toString();
            }
        }

        out.append(html, afterTypeDiv, html.length());
        return out.toString();


    }

    /** Тот же выбор содержимого, что в PageUtil.generateSimpleHoverValueHtml EDT. */
    private static boolean isEmptyParamDescription(Object paramContent)
    {
        if (paramContent == null)
            return false;
        Object value = Global.invoke(paramContent, "getValue"); //$NON-NLS-1$
        if (value == null)
            return false;
        Object groups = Global.invoke(value, "getGroups"); //$NON-NLS-1$
        if (!(groups instanceof List<?> list))
            return false;
        if (list.size() == 1)
        {
            String valueDescription = asString(Global.invoke(value, "getDescription")); //$NON-NLS-1$
            String groupDescription = asString(Global.invoke(list.get(0), "getDescription")); //$NON-NLS-1$
            return stripHtml(valueDescription).isBlank() && stripHtml(groupDescription).isBlank();
        }
        Object content = Global.invoke(value, "toHoverHtml", //$NON-NLS-1$
            "simple-typegroup", "simple-value-typegroups"); //$NON-NLS-1$ //$NON-NLS-2$
        return content instanceof String text && stripHtml(text).isBlank();
    }

    /** Получает результат уже выполняемого разбора EDT, сам разбор здесь не запускается. */
    static void rememberNativeDocumentationComment(Object comment, EObject method)
    {
        ParameterSeeLinks.capture(comment, method);
    }

    /** Штатная документация исходного метода, включая типы и ссылки параметров. */
    static final class ParameterSeeLinks
    {
        /**
         * «: Конструктор()» с меню «Открыть / Скопировать вызов» для подсказки члена в редакторе.
         * Действия меню регистрирует вызывающий: подсказка живёт в своём браузере со своим мостом.
         *
         * @return пустой список, если ссылок нет или ни одну не удалось разрешить
         */
        static List<MemberSeeLink> memberLinks(List<BslStructureInsertCommentTypes.PropertySeeLink> links, URI documentUri,
            java.util.function.Function<Runnable, String> register)
        {
            List<MemberSeeLink> result = new ArrayList<>();
            for (var seeLink : links)
            {
                try
                {
                    EObject target = resolveTarget(seeLink.link(), seeLink.method());
                    if (target == null || target.eIsProxy())
                        continue;
                    String call = hoverCallText(target, documentUri);
                    String name = seeLink.link().getLinkText().strip();
                    String label = call != null ? call : name;
                    if (call == null && target instanceof Function)
                        label += "()"; //$NON-NLS-1$
                    String heading = memberLinkHtml(label, target, call, register);
                    String source = seeLink.parameter() ? seeLink.link().getInitialContent().strip() : ""; //$NON-NLS-1$
                    int nameStart = name.isEmpty() ? -1 : source.lastIndexOf(name);
                    if (nameStart < 0)
                    {
                        result.add(new MemberSeeLink(null, null, heading));
                        continue;
                    }
                    String suffix = source.substring(nameStart + name.length());
                    if (suffix.equals(")") && source.substring(0, nameStart).indexOf('(') < 0) //$NON-NLS-1$
                        suffix = ""; //$NON-NLS-1$
                    String inline = escapeHtml(source.substring(0, nameStart))
                        + heading + escapeHtml(suffix);
                    result.add(new MemberSeeLink(escapeHtml(source), inline, heading));
                }
                catch (Exception | LinkageError ignored)
                {
                }
            }
            return result;
        }

        /** Общее меню ссылки в типах и в тексте описания метода. */
        private static String memberLinkHtml(String label, EObject target, String call,
            java.util.function.Function<Runnable, String> register)
        {
            String openToken = target != null && !target.eIsProxy()
                ? register.apply(() -> openTarget(target)) : null;
            StringBuilder html = new StringBuilder();
            html.append("<span class=\"").append(PARAM_ENTRY_CLASS) //$NON-NLS-1$
                .append("\" onmouseenter=\"comfortShowParamMenu(this)\"") //$NON-NLS-1$
                .append(" onmouseleave=\"comfortHideParamMenu(this)\">") //$NON-NLS-1$
                .append("<span class=\"").append(PARAM_LINK_CLASS).append('"'); //$NON-NLS-1$
            if (openToken != null)
                html.append(" onclick=\"if(!comfortParamMenuBlocked(this.parentNode))comfortOpenMethodDefinition('") //$NON-NLS-1$
                    .append(openToken).append("',true);return false;\""); //$NON-NLS-1$
            html.append('>').append(escapeHtml(label)).append("</span><span class=\"") //$NON-NLS-1$
                .append(PARAM_MENU_CLASS).append("\">"); //$NON-NLS-1$
            if (openToken != null)
                appendMemberMenuItem(html, openToken, "Открыть", true); //$NON-NLS-1$
            if (call != null)
                appendMemberMenuItem(html, register.apply(() -> copyText(call)), "Скопировать вызов", false); //$NON-NLS-1$
            html.append("</span></span>"); //$NON-NLS-1$
            return html.toString();
        }

        private static void appendMemberMenuItem(StringBuilder html, String token, String text, boolean closeWindow)
        {
            html.append("<span class=\"").append(PARAM_MENU_ITEM_CLASS) //$NON-NLS-1$
                .append("\" onclick=\"comfortOpenMethodDefinition('").append(token) //$NON-NLS-1$
                .append("',").append(closeWindow).append(");return false;\">") //$NON-NLS-1$ //$NON-NLS-2$
                .append(escapeHtml(text)).append("</span>"); //$NON-NLS-1$
        }

        private static void copyText(String text)
        {
            Display display = Display.getDefault();
            org.eclipse.swt.dnd.Clipboard clipboard = new org.eclipse.swt.dnd.Clipboard(display);
            try
            {
                clipboard.setContents(new Object[] { text },
                    new org.eclipse.swt.dnd.Transfer[] { org.eclipse.swt.dnd.TextTransfer.getInstance() });
            }
            finally
            {
                clipboard.dispose();
            }
        }

        private static void openTarget(EObject target)
        {
            var uri = EcoreUtil.getURI(target);
            Global.tempLog("bsl-hover-see-link", "open target=" + uri);
            if (target instanceof com._1c.g5.v8.dt.bsl.model.Method)
            {
                // Как в perform: OpenHelper(EObject) для BSL Method может создать вход без документа.
                var provider = IResourceServiceProvider.Registry.INSTANCE
                    .getResourceServiceProvider(uri.trimFragment());
                IURIEditorOpener opener = provider != null ? provider.get(IURIEditorOpener.class) : null;
                Global.tempLog("bsl-hover-see-link", "method opener=" + (opener != null) + " target=" + uri);
                if (opener != null)
                    opener.open(uri, true);
            }
            else
                new OpenHelper().openEditor(target);
        }

        /** Вызов функции этого же модуля или экспортной функции модуля со стабильным именем ({@link #exportCallPrefix}). */
        private static String hoverCallText(EObject target, URI documentUri)
        {
            if (!(target instanceof Function function) || target.eResource() == null || documentUri == null)
                return null;
            var targetUri = target.eResource().getURI();
            if (targetUri.trimFragment().equals(documentUri.trimFragment()))
                return function.getName() + "()"; //$NON-NLS-1$
            if (!function.isExport())
                return null;
            String prefix = exportCallPrefix(targetUri);
            return prefix != null ? prefix + function.getName() + "()" : null; //$NON-NLS-1$
        }

        private static final ThreadLocal<DocumentationCapture> CAPTURE = new ThreadLocal<>();
        private static final Map<Object, NativeDocumentation> DOCUMENTATION =
            Collections.synchronizedMap(new WeakHashMap<>());

        static void capture(Object comment, EObject method)
        {
            DocumentationCapture capture = CAPTURE.get();
            if (capture != null && comment instanceof BslDocumentationComment parsed
                && capture.methodUri.equals(EcoreUtil.getURI(method)))
                capture.comment = parsed;
        }

        private static NativeDocumentation documentation(HoverContext ctx)
        {
            Object key = pageAt(ctx);
            if (key == null)
                return null;
            NativeDocumentation cached = DOCUMENTATION.get(key);
            if (cached != null)
                return cached;
            var method = documentedMethod(ctx);
            if (method == null || ctx.parametersHover == null)
                return null;
            Object provider = Global.getField(ctx.parametersHover, "documentationProvider"); //$NON-NLS-1$
            Object languageProvider = Global.getField(ctx.parametersHover, "languageProvider"); //$NON-NLS-1$
            String language = asString(Global.invoke(languageProvider, "getLanguage")); //$NON-NLS-1$
            DocumentationCapture capture = new DocumentationCapture(EcoreUtil.getURI(method));
            DocumentationCapture previous = CAPTURE.get();
            CAPTURE.set(capture);
            try
            {
                // Готовые страницы строит сам EDT: типы параметра считаются в модуле объявления.
                Object group = Global.invoke(provider, "getHoverDocumentationPages", method, //$NON-NLS-1$
                    language != null ? language : "ru"); //$NON-NLS-1$
                List<Object> pages = new ArrayList<>();
                FindMissSupport.collectContentAssistPages(group, pages);
                if (pages.isEmpty())
                    return null;
                NativeDocumentation result = new NativeDocumentation(capture.comment, pages.get(0));
                DOCUMENTATION.put(key, result);
                return result;
            }
            finally
            {
                if (previous != null)
                    CAPTURE.set(previous);
                else
                    CAPTURE.remove();
            }


    }

        static Object parameter(HoverContext ctx, String name)
        {
            NativeDocumentation documentation = documentation(ctx);
            Object params = documentation != null ? Global.getField(documentation.page, "params") : null; //$NON-NLS-1$
            if (name != null && params instanceof List<?> list)
                for (Object parameter : list)
                    if (name.equalsIgnoreCase(asString(Global.invoke(parameter, "getName")))) //$NON-NLS-1$
                    {
                        return parameter;
                    }
            return null;
        }

        private static final class DocumentationCapture
        {
            final URI methodUri;
            BslDocumentationComment comment;

            DocumentationCapture(URI methodUri)
            {
                this.methodUri = methodUri;
            }
        }

        private static final class NativeDocumentation
        {
            final BslDocumentationComment comment;
            final Object page;

            NativeDocumentation(BslDocumentationComment comment, Object page)
            {
                this.comment = comment;
                this.page = page;
            }
        }

        /** BSL Method не наследует mcore.Method: локальный вызов хранит именно первый. */
        static EObject fromAccess(FeatureAccess access)
        {
            EList<FeatureEntry> entries;
            if (access instanceof StaticFeatureAccess staticAccess)
                entries = staticAccess.getFeatureEntries();
            else if (access instanceof DynamicFeatureAccess dynamic)
                entries = dynamic.getFeatureEntries();
            else
                return null;
            for (FeatureEntry entry : entries)
            {
                EObject feature = entry != null ? entry.getFeature() : null;
                if (feature instanceof com._1c.g5.v8.dt.bsl.model.Method
                    || feature instanceof BslContextDefMethod)
                    return feature;
            }
            return null;
        }

        /**
         * Значение по умолчанию параметра метода конфигурации — текстом объявления.
         * EDT для таких методов кладёт в {@code ParamContent} только признак необязательности.
         */
        static String defaultValueText(EObject method, String paramName)
        {
            com._1c.g5.v8.dt.bsl.model.Method source = sourceMethod(method);
            if (source == null || paramName == null)
                return null;
            for (FormalParam param : source.getFormalParams())
            {
                if (param == null || !paramName.equalsIgnoreCase(param.getName()))
                    continue;
                Expression value = param.getDefaultValue();
                if (value == null)
                    return null;
                ICompositeNode node = NodeModelUtils.findActualNodeFor(value);
                String text = node != null ? NodeModelUtils.getTokenText(node) : null;
                if (text != null && !text.isBlank())
                    return text.trim();
                if (value instanceof BooleanLiteral bool)
                    return bool.isIsTrue() ? "Истина" : "Ложь"; //$NON-NLS-1$ //$NON-NLS-2$
                if (value instanceof UndefinedLiteral)
                    return "Неопределено"; //$NON-NLS-1$
                if (value instanceof NullLiteral)
                    return "Null"; //$NON-NLS-1$
                return null;
            }
            return null;
        }

        private static com._1c.g5.v8.dt.bsl.model.Method documentedMethod(HoverContext ctx)
        {
            return sourceMethod(ctx.documentationMethod != null ? ctx.documentationMethod : ctx.method);
        }

        static com._1c.g5.v8.dt.bsl.model.Method sourceMethod(EObject method)
        {
            if (method instanceof com._1c.g5.v8.dt.bsl.model.Method source)
                return source;
            if (method instanceof BslContextDefMethod exported
                && exported.getSourceUri() != null)
            {
                // createMockMethod не помещает временный метод в ресурс.
                // Как ExportMethodTypeProvider EDT, используем его исходный context.
                EObject context = method instanceof BslContextDefMockMethod mock && mock.getContext() != null
                    ? mock.getContext() : method;
                EObject resolved = ForeignModuleModel.peekObject(exported.getSourceUri(), context.eResource());
                if (resolved instanceof com._1c.g5.v8.dt.bsl.model.Method source)
                    return source;
            }
            return null;
        }

        private static List<LinkPart> links(HoverContext ctx, String name)
        {
            return links(ctx, name, false);
        }

        /**
         * Ссылки параметра: сначала из секций типов, затем (при {@code includeDescription})
         * из текста описания — индексы первых от этого не меняются.
         */
        private static List<LinkPart> links(HoverContext ctx, String name, boolean includeDescription)
        {
            List<LinkPart> result = new ArrayList<>();
            NativeDocumentation documentation = documentation(ctx);
            BslDocumentationComment comment = documentation != null ? documentation.comment : null;
            if (comment == null || comment.getParametersSection() == null)
                return result;
            var parameter = comment.getParametersSection().getParameterByName(name);
            if (parameter == null)
                return result;
            Set<String> seen = new LinkedHashSet<>();
            for (var section : parameter.getTypeSections())
            {
                if (section.getSourceDescription() == null)
                    continue;
                for (var part : section.getSourceDescription().getParts())
                {
                    if (part instanceof LinkPart link && seen.add(link.getLinkText()))
                        result.add(link);
                }
            }
            if (includeDescription && parameter.getDescription() != null)
            {
                for (var part : parameter.getDescription().getParts())
                {
                    if (part instanceof LinkPart link && !link.getLinkText().isBlank()
                        && seen.add(link.getLinkText()))
                        result.add(link);
                }
            }
            return result;
        }

        /** Индекс ссылки меню — в {@link #links(HoverContext, String, boolean)}. */
        private static String entryHtml(String label, int linkIndex, int paramIndex, boolean open, boolean insert)
        {
            StringBuilder html = new StringBuilder();
            html.append("<span class=\"").append(PARAM_ENTRY_CLASS) //$NON-NLS-1$
                .append("\" onmouseenter=\"comfortShowParamMenu(this)\"") //$NON-NLS-1$
                .append(" onmouseleave=\"comfortHideParamMenu(this)\">") //$NON-NLS-1$
                .append("<span class=\"").append(PARAM_LINK_CLASS).append("\">") //$NON-NLS-1$ //$NON-NLS-2$
                .append(escapeHtml(label)).append("</span><span class=\"") //$NON-NLS-1$
                .append(PARAM_MENU_CLASS).append("\">"); //$NON-NLS-1$
            if (open)
                appendParameterMenuItem(html, "seeOpen:" + linkIndex, paramIndex, "Открыть", false); //$NON-NLS-1$ //$NON-NLS-2$
            if (insert)
                appendParameterMenuItem(html, "seeInsert:" + linkIndex, paramIndex, CREATE_VARIABLE_LABEL, false); //$NON-NLS-1$
            return html.append("</span></span>").toString(); //$NON-NLS-1$
        }

        /**
         * Описание параметра с меню на ссылках «см. …»: штатный текст описания ссылок не несёт,
         * а у ссылок в типах меню уже есть.
         */
        static String descriptionHtml(HoverContext ctx, String name, String description)
        {
            String escaped = escapeHtml(description);
            try
            {
                var links = links(ctx, name, true);
                if (links.isEmpty())
                    return escaped;
                int paramIndex = currentParamHighlightIndex(ctx,
                    countPageParams(ctx.pages.get(ctx.pageIndex)));
                Map<String, String> entries = new HashMap<>();
                for (int i = 0; i < links.size(); i++)
                {
                    String text = escapeHtml(links.get(i).getLinkText());
                    if (entries.containsKey(text))
                        continue;
                    EObject target = target(ctx, links.get(i));
                    boolean open = target != null && !target.eIsProxy();
                    boolean insert = callText(ctx, target) != null;
                    if (open || insert)
                        entries.put(text, entryHtml(links.get(i).getLinkText(), i, paramIndex, open, insert));
                }
                if (entries.isEmpty())
                    return escaped;
                String alternatives = entries.keySet().stream()
                    .sorted(java.util.Comparator.comparingInt(String::length).reversed())
                    .map(java.util.regex.Pattern::quote).collect(java.util.stream.Collectors.joining("|")); //$NON-NLS-1$
                var matcher = java.util.regex.Pattern.compile("(?<![\\p{L}\\p{N}_.])(?:" + alternatives //$NON-NLS-1$
                    + ")(?![\\p{L}\\p{N}_])").matcher(escaped); //$NON-NLS-1$
                return matcher.replaceAll(match -> java.util.regex.Matcher.quoteReplacement(entries.get(match.group())));
            }
            catch (Exception | LinkageError ex)
            {
                return escaped;
            }
        }

        private static EObject target(HoverContext ctx, LinkPart link)
        {
            return resolveTarget(link, documentedMethod(ctx));
        }

        static EObject resolveTarget(LinkPart link, EObject source)
        {
            if (source == null || source.eResource() == null)
                return null;
            var services = IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(source.eResource().getURI());
            return resolveTarget(link, source, services, true);
        }

        static EObject resolveIndexedTarget(LinkPart link, EObject source, IResourceServiceProvider services)
        {
            return resolveTarget(link, source, services, false);
        }

        private static EObject resolveTarget(LinkPart link, EObject source, IResourceServiceProvider services,
            boolean resolveSource)
        {
            if (services == null)
                return null;
            var scope = services.get(IScopeProvider.class);
            var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
            var models = (IBmModelManager)Global.getServiceByClass(IBmModelManager.class);
            var naming = services.get(INamingService.class);
            var model = models != null ? models.getModel(source) : null;
            if (scope == null || projects == null || naming == null || model == null)
                return null;
            if (Global.invoke(model.getEngine(), "getCurrentTransaction") //$NON-NLS-1$
                instanceof IBmTransaction current)
                return resolve(link, scope, source, projects,
                    new BmOperationContext(naming, models, current), resolveSource);
            return model.executeReadonlyTask(
                new AbstractBmTask<EObject>("comfort.paramSeeLink") //$NON-NLS-1$
                {
                    @Override
                    public EObject execute(IBmTransaction transaction,
                        IProgressMonitor monitor)
                    {
                        return resolve(link, scope, source, projects,
                            new BmOperationContext(naming, models, transaction), resolveSource);
                    }
                }, true);
        }

        private static EObject resolve(LinkPart link, IScopeProvider scope, EObject contextObject,
            IV8ProjectManager projects, BmOperationContext context, boolean resolveSource)
        {
            EObject resolved = BslCommentUtils.getObjectByLinkPart(link, scope, contextObject, projects, context);
            Function live = resolveSource ? BslDocCommentComputedTypes.liveExportedFunction(resolved) : null;
            if (live != null)
                return live;
            var source = resolveSource ? sourceMethod(resolved) : null;
            return source != null ? source : resolved;
        }

        /** Внешнюю локальную ссылку квалифицируем получателем исходного вызова. */
        private static String callText(HoverContext ctx, EObject target)
        {
            if (!(target instanceof Function function)
                || target.eResource() == null)
                return null;
            ActiveEditor active = resolveParamHintEditor();
            if (active == null || !(active.document instanceof IXtextDocument document))
                return null;
            var targetUri = target.eResource().getURI();
            if (targetUri.equals(document.getResourceURI()))
                return function.getName() + "()"; //$NON-NLS-1$
            if (!function.isExport())
                return null;
            var source = documentedMethod(ctx);
            if (source != null && source.eResource() != null
                && targetUri.equals(source.eResource().getURI()))
            {
                String receiver = ContentAssistSessionReloader.readOnlyPeekAst(document,
                    (IUnitOfWork<String, XtextResource>) resource -> {
                        EObject call = findInvocationLikeAt(resource, active.caret, hintMethodName(ctx));
                        if (call instanceof Invocation invocation
                            && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                        {
                            INode node = NodeModelUtils.findActualNodeFor(access.getSource());
                            String sourceText = node != null ? NodeModelUtils.getTokenText(node).trim() : null;
                            return sourceText;
                        }
                        return null;
                    });
                if (receiver != null && !receiver.isBlank())
                    return receiver + "." + function.getName() + "()"; //$NON-NLS-1$ //$NON-NLS-2$
            }
            String prefix = exportCallPrefix(targetUri);
            return prefix != null ? prefix + function.getName() + "()" : null; //$NON-NLS-1$
        }

        /**
         * Получатель вызова экспортного метода чужого модуля, у которого есть стабильное имя:
         * общий модуль — «ИмяМодуля.» (глобальный — без префикса), модуль менеджера —
         * «Справочники.Имя.» / «Catalogs.Имя.» по варианту встроенного языка проекта.
         * У модуля объекта, набора записей, формы получателя без экземпляра нет — {@code null}.
         */
        private static String exportCallPrefix(URI targetUri)
        {
            if (!targetUri.isPlatformResource())
                return null;
            // platform:/resource/<проект>/src/<Папка типа>/<Имя объекта>/<Файл модуля>
            String[] segments = targetUri.segments();
            if (segments.length < 3)
                return null;
            String folder = segments[segments.length - 3];
            String objectName = segments[segments.length - 2];
            String file = segments[segments.length - 1];
            var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
            var project = projects != null ? projects.getProject(targetUri) : null;
            if ("CommonModules".equals(folder)) //$NON-NLS-1$
            {
                if (project instanceof IConfigurationAware aware && aware.getConfiguration() != null)
                    for (var module : aware.getConfiguration().getCommonModules())
                        if (objectName.equalsIgnoreCase(module.getName()))
                            return module.isGlobal() ? "" : module.getName() + "."; //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            if (!"ManagerModule.bsl".equals(file)) //$NON-NLS-1$
                return null;
            // Имя папки EDT совпадает с английским именем менеджера («Catalogs», «InformationRegisters»).
            String manager = project != null
                && project.getScriptVariant() == com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant.ENGLISH
                    ? folder : MdTypeMapping.ruToRuPlural(MdTypeMapping.folderToRu(folder));
            return manager != null ? manager + "." + objectName + "." : null; //$NON-NLS-1$ //$NON-NLS-2$
        }

        static String html(HoverContext ctx, String name)
        {
            StringBuilder html = new StringBuilder();
            try
            {
                var links = links(ctx, name);
                for (int i = 0; i < links.size(); i++)
                {
                    var link = links.get(i);
                    EObject target = target(ctx, link);
                    String call = callText(ctx, target);
                    String label = call != null ? call : link.getLinkText();
                    if (call == null && target instanceof Function)
                        label += "()"; //$NON-NLS-1$
                    int index = currentParamHighlightIndex(ctx,
                        countPageParams(ctx.pages.get(ctx.pageIndex)));
                    html.append("<!--comfort-param-see-->").append(i == 0 ? " : " : ", ") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        .append(entryHtml(label, i, index, target != null && !target.eIsProxy(), call != null))
                        .append("<!--comfort-param-see-end-->"); //$NON-NLS-1$
                }
            }
            catch (Exception | LinkageError ex)
            {
            }
            return html.toString();
        }

        static void perform(Browser browser, ITextViewer viewer, int index, String action)
        {
            try
            {
                if (browser.isDisposed())
                    return;
                int insertionOffset = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
                HoverContext ctx = resolveHoverContext(browser);
                if (ctx == null || ctx.pages == null || ctx.pageIndex < 0 || ctx.pageIndex >= ctx.pages.size())
                    return;
                Object parameter = Global.invoke(ctx.pages.get(ctx.pageIndex), "getParameter", index); //$NON-NLS-1$
                String name = asString(Global.invoke(parameter, "getName")); //$NON-NLS-1$
                var links = links(ctx, name, true);
                int linkIndex = Integer.parseInt(action.substring(action.indexOf(':') + 1));
                if (linkIndex < 0 || linkIndex >= links.size())
                    return;
                var link = links.get(linkIndex);
                EObject target = target(ctx, link);
                if (action.startsWith("seeOpen:")) //$NON-NLS-1$
                {
                    NavigationHistoryScope.runFromActiveEditor(() -> {
                        if (target != null && !target.eIsProxy())
                        {
                            if (target instanceof com._1c.g5.v8.dt.bsl.model.Method)
                            {
                                // Тот же путь, что у штатного OpenObjectHandler.openMethodEditor.
                                // OpenHelper(EObject) предназначен для объектов метаданных,
                                // а для BSL Method может создать вход редактора без документа.
                                var uri = EcoreUtil.getURI(target);
                                var provider = IResourceServiceProvider.Registry.INSTANCE
                                    .getResourceServiceProvider(uri.trimFragment());
                                IURIEditorOpener opener = provider != null ? provider.get(IURIEditorOpener.class) : null;
                                if (opener != null)
                                {
                                    removeStockPopupFocusClose(browser);
                                    opener.open(uri, true);
                                }
                            }
                            else
                            {
                                removeStockPopupFocusClose(browser);
                                new OpenHelper().openEditor(target);
                            }
                        }
                    });
                    return;
                }
                if (!(target instanceof Function function))
                    return;
                String call = callText(ctx, function);
                if (call == null || !viewer.isEditable())
                    return;
                if (!(viewer.getDocument() instanceof IXtextDocument document))
                    return;
                if (insertionOffset < 0 || insertionOffset > document.getLength())
                    return;
                if (name == null || name.isBlank())
                    return;
                boolean requiresArgument = function.getFormalParams().stream().anyMatch(param -> param.getDefaultValue() == null);
                int firstArgumentOffset = requiresArgument ? call.length() - 1 : -1;
                insertParameterVariable(browser, viewer, document, index, insertionOffset, name, call,
                    firstArgumentOffset, null, null);
            }
            catch (Exception | LinkageError ex)
            {
            }
        }
    }

    record ConstructorVariable(int index, String head, String placeholder, int required)
    {
        String expression()
        {
            return head + String.join(", ", Collections.nCopies(required, placeholder)) + ")"; //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    static ConstructorVariable constructorVariable(XtextResource resource, TypeItem item, int index)
    {
        if (!(item instanceof Type type))
            return null;
        int required = Global.typeConstructors(type).stream()
            .filter(ctor -> ctor != null && !ctor.eIsProxy())
            .mapToInt(ctor -> Math.max(0, ctor.getMinParams())).min().orElse(-1);
        if (required < 0)
            return null;
        var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
        var project = projects == null ? null : projects.getProject(resource.getURI());
        boolean english = project != null && project.getScriptVariant() == ScriptVariant.ENGLISH;
        String typeName = english ? type.getName() : formatTypeItem(type);
        if (typeName == null || typeName.isBlank())
            return null;
        return new ConstructorVariable(index, (english ? "New " : "Новый ") + typeName + "(", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            english ? "Undefined" : "Неопределено", required); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static void createConstructorVariable(Browser browser, ITextViewer viewer, ConstructorVariable constructor)
    {
        try
        {
            HoverContext ctx = resolveHoverContext(browser);
            int index = constructor.index();
            if (viewer == null || !viewer.isEditable() || !(viewer.getDocument() instanceof IXtextDocument document)
                || ctx == null || ctx.pageIndex < 0 || ctx.pageIndex >= ctx.pages.size()
                || !(Global.getField(ctx.parametersHover, "textViewer") instanceof ITextViewer hoverViewer) //$NON-NLS-1$
                || hoverViewer.getDocument() != document
                || !actualArgTextBlank(ctx, index)
                || currentParamHighlightIndex(ctx, countPageParams(ctx.pages.get(ctx.pageIndex))) != index)
            {
                Global.tempLog("bsl-parameter-variable", "constructor unavailable at index=" + index); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            Object parameter = Global.invoke(ctx.pages.get(ctx.pageIndex), "getParameter", index); //$NON-NLS-1$
            String name = asString(Global.invoke(parameter, "getName")); //$NON-NLS-1$
            int caret = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
            int firstArgumentOffset = constructor.required() > 0 ? constructor.head().length() : -1;
            insertParameterVariable(browser, hoverViewer, document, index, caret, name, constructor.expression(),
                firstArgumentOffset, constructor, hintMethodName(ctx));
        }
        catch (Exception | LinkageError error)
        {
            Global.tempLog("bsl-parameter-variable", "constructor insertion failed: " + error); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private record ParameterVariableEdit(int statement, int argument, int missingCommas, String name)
    {
    }

    private static void insertParameterVariable(Browser browser, ITextViewer viewer, IXtextDocument document,
        int index, int caret, String baseName, String expression, int firstArgumentOffset,
        ConstructorVariable constructor, String hintName)
        throws BadLocationException
    {
        StyledText widget = viewer.getTextWidget();
        if (widget == null || widget.isDisposed() || caret < 0 || caret > document.getLength()
            || baseName == null || !baseName.matches("[\\p{L}_][\\p{L}\\p{N}_]*")) //$NON-NLS-1$
            return;
        ParameterVariableEdit edit = document.readOnly((IUnitOfWork<ParameterVariableEdit, XtextResource>) resource -> {
            ICompositeNode root = resource != null && resource.getParseResult() != null
                ? resource.getParseResult().getRootNode() : null;
            boolean current = root != null && document.get().equals(root.getText());
            CallSiteInfo site = current ? findCallSiteAt(resource, caret) : null;
            Statement statement = site != null ? EcoreUtil2.getContainerOfType(site.owner, Statement.class) : null;
            ICompositeNode node = statement != null ? NodeModelUtils.findActualNodeFor(statement) : null;
            ParameterJumpTarget target = constructor != null ? parameterJumpTarget(site, index) : null;
            boolean matchingCall = site != null && (hintName == null || matchesHintMethod(site.owner, hintName));
            Global.tempLog("bsl-parameter-variable", "index=" + index + " caret=" + caret + " currentAst=" + current //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                + " hint=" + hintName + " matchingCall=" + matchingCall //$NON-NLS-1$ //$NON-NLS-2$
                + " statement=" + (node != null ? node.getOffset() : -1) //$NON-NLS-1$
                + " slot=" + (target != null ? target.slotStart : -1) //$NON-NLS-1$
                + " actual=" + (target != null ? target.argumentOffset : -1) //$NON-NLS-1$
                + " actualEnd=" + (target != null ? target.argumentEndOffset : -1)); //$NON-NLS-1$
            if (node == null || constructor != null && (!matchingCall || target == null || target.argumentOffset >= 0))
                return null;
            int argument = caret;
            int missingCommas = 0;
            if (target != null)
            {
                missingCommas = target.missingCommas;
                if (missingCommas > 0)
                    argument = closingParenOffset(document, target.callEnd, target.minimumOffset);
                else
                {
                    int slotStart = target.slotStart;
                    if (index == 0 && slotStart < target.slotEnd && document.getChar(slotStart) == '(')
                        slotStart++;
                    argument = caret >= slotStart && caret <= target.slotEnd
                        ? caret : skipWhitespace(document, slotStart, target.slotEnd);
                }
            }
            if (argument < node.getOffset() || argument > document.getLength())
                return null;
            return new ParameterVariableEdit(node.getOffset(), argument, missingCommas,
                freeParameterVariableName(statement, baseName));
        });
        if (edit == null)
            return;
        int line = document.getLineOfOffset(edit.statement());
        int lineStart = document.getLineOffset(line);
        String linePrefix = document.get(lineStart, edit.statement() - lineStart);
        int indentEnd = 0;
        while (indentEnd < linePrefix.length()
            && (linePrefix.charAt(indentEnd) == ' ' || linePrefix.charAt(indentEnd) == '\t'))
            indentEnd++;
        String indent = linePrefix.substring(0, indentEnd);
        String declarationStart = edit.name() + " = "; //$NON-NLS-1$
        String assignment = declarationStart + expression + ";" //$NON-NLS-1$
            + TextUtilities.getDefaultLineDelimiter(document) + indent;
        String prefix = document.get(edit.statement(), edit.argument() - edit.statement());
        String commas = ", ".repeat(edit.missingCommas()); //$NON-NLS-1$
        // Одно изменение документа, которое штатная отмена применяет целиком.
        document.replace(edit.statement(), prefix.length(), assignment + prefix + commas + edit.name());
        int afterArgument = edit.argument() + assignment.length() + commas.length() + edit.name().length();
        int selectionOffset = firstArgumentOffset >= 0
            ? edit.statement() + declarationStart.length() + firstArgumentOffset : afterArgument;
        if (firstArgumentOffset < 0)
        {
            widget.setData(PENDING_PARAM_INDEX_MARK, new ParamIndexAtCaret(afterArgument, index));
            synchronizeStockCaretListener(browser, viewer, widget, afterArgument, index);
        }
        removeStockPopupFocusClose(browser);
        if (firstArgumentOffset >= 0 && !browser.isDisposed())
            browser.getShell().setVisible(false);
        widget.setFocus();
        viewer.setSelectedRange(selectionOffset, 0);
        viewer.revealRange(selectionOffset, 0);
        Global.tempLog("bsl-parameter-variable", "inserted=" + edit.name() + " index=" + index //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " statement=" + edit.statement() + " argument=" + edit.argument() //$NON-NLS-1$ //$NON-NLS-2$
            + " selection=" + viewer.getSelectedRange()); //$NON-NLS-1$
        restoreViewerFocusAfterParamHint(widget);
    }

    private static String freeParameterVariableName(Statement statement, String baseName)
    {
        Set<String> names = new java.util.TreeSet<>(java.util.Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
        var method = EcoreUtil2.getContainerOfType(statement, com._1c.g5.v8.dt.bsl.model.Method.class);
        if (method != null)
        {
            method.getFormalParams().forEach(param -> names.add(param.getName()));
            method.getImplicitVariables().forEach(variable -> names.add(variable.getName()));
            addDeclaredVariableNames(names, method.getDeclareStatements());
        }
        var module = EcoreUtil2.getContainerOfType(statement, com._1c.g5.v8.dt.bsl.model.Module.class);
        if (module != null)
            addDeclaredVariableNames(names, module.getDeclareStatements());
        String name = baseName;
        for (int suffix = 1; names.contains(name); suffix++)
            name = baseName + suffix;
        return name;
    }

    private static void addDeclaredVariableNames(Set<String> names, List<DeclareStatement> declarations)
    {
        for (DeclareStatement declaration : declarations)
            declaration.getVariables().forEach(variable -> names.add(variable.getName()));
    }

    /**
     * Описание параметра как в {@code PageUtil.generateSimpleHoverValueHtml}:
     * {@code ValueContent.getDescription()} и/или {@code TypeGroupContent.getDescription()}.
     */
    private static String resolveParamDescription(Object value, Object method, String paramName)
    {
        if (value == null)
            return null;
        String valueDesc = normalizeDescription(
            stripHtml(asString(Global.invoke(value, "getDescription")))); //$NON-NLS-1$
        Object groups = Global.invoke(value, "getGroups"); //$NON-NLS-1$
        if (groups instanceof List<?> groupList && !groupList.isEmpty())
        {
            if (groupList.size() == 1)
            {
                String groupDesc = normalizeDescription(
                    stripHtml(asString(Global.invoke(groupList.get(0), "getDescription")))); //$NON-NLS-1$
                if (valueDesc == null)
                    valueDesc = groupDesc;
                else if (groupDesc != null && !groupDesc.isEmpty()
                    && !valueDesc.contains(groupDesc))
                    valueDesc = valueDesc + " " + groupDesc; //$NON-NLS-1$
            }
            else if (valueDesc == null)
            {
                String hoverHtml = asString(Global.invoke(value, "toHoverHtml", //$NON-NLS-1$
                    "simple-typegroup", "simple-value-typegroups")); //$NON-NLS-1$ //$NON-NLS-2$
                valueDesc = normalizeDescription(stripHtml(hoverHtml));
            }
        }
        if (valueDesc == null && method != null && paramName != null)
        {
            valueDesc = normalizeDescription(
                BslDocCommentDescriptionFix.recoverParamDescription(method, paramName, value));
        }
        return valueDesc;
    }

    /** Значения по умолчанию параметров для списка сигнатур открытой подсказки. */
    private record KeptDefaults(List<Object> pages, Map<String, String> values)
    {
    }

    private static final String KEPT_DEFAULTS_MARK = "tormozit.paramHintDefaultValues"; //$NON-NLS-1$

    /**
     * Значение по умолчанию из объявления. Сразу после правки модель вызова отстаёт и метод
     * под кареткой не найден — тогда берём значение, запомненное на окне подсказки для этого же
     * списка сигнатур (как {@code keepStructureKeys}).
     */
    private static String keptDefaultValueText(HoverContext ctx, String paramName)
    {
        if (paramName == null)
            return null;
        String name = paramName.toLowerCase(Locale.ROOT);
        Browser browser = ctx.browser != null && !ctx.browser.isDisposed() ? ctx.browser : null;
        KeptDefaults kept = browser != null && browser.getData(KEPT_DEFAULTS_MARK) instanceof KeptDefaults data
            && data.pages() == ctx.pages ? data : null;
        EObject method = ctx.documentationMethod != null ? ctx.documentationMethod : ctx.method;
        if (method == null)
            return kept != null ? kept.values().get(name) : null;
        String text = ParameterSeeLinks.defaultValueText(method, paramName);
        if (browser != null && ctx.pages != null)
        {
            if (kept == null)
            {
                kept = new KeptDefaults(ctx.pages, new HashMap<>());
                browser.setData(KEPT_DEFAULTS_MARK, kept);
            }
            kept.values().put(name, text);
        }
        return text;
    }

    /** Булево значение по умолчанию из объявления или штатной документации параметра. */
    static Boolean booleanParameterDefault(EObject method, int index, String name)
    {
        com._1c.g5.v8.dt.bsl.model.Method source = ParameterSeeLinks.sourceMethod(method);
        ForeignParamTypes.ParamInfo foreign = source != null
            ? ForeignParamTypes.expectedInfo(source, name, index) : null;
        String text = ParameterSeeLinks.defaultValueText(method, name);
        if (foreign != null)
            text = foreign.defaultValue();
        if (text == null || text.isBlank())
        {
            Object page = firstContentAssistPage(method);
            Object parameter = page != null ? Global.invoke(page, "getParameter", Integer.valueOf(index)) : null; //$NON-NLS-1$
            text = parameter != null ? asString(Global.invoke(parameter, "getDefaultDescription")) : null; //$NON-NLS-1$
        }
        if (text == null)
            return null;
        String value = formatDefaultValue(text);
        if ("Истина".equalsIgnoreCase(value) || "True".equalsIgnoreCase(value)) //$NON-NLS-1$ //$NON-NLS-2$
            return Boolean.TRUE;
        if ("Ложь".equalsIgnoreCase(value) || "False".equalsIgnoreCase(value)) //$NON-NLS-1$ //$NON-NLS-2$
            return Boolean.FALSE;
        return null;
    }

    private static String normalizeDescription(String text)
    {
        if (text == null)
            return null;
        text = text.trim();
        return text.isEmpty() ? null : text;
    }

    /**
     * Текст подсказки параметра как при вводе в модуле, обычной строкой:
     * {@code Вх.|Вых. - типы [=значение] - описание}.
     */
    static List<String> plainParamDescriptions(EObject method, List<String> paramNames)
    {
        int count = paramNames != null ? paramNames.size() : 0;
        List<String> texts = new ArrayList<>(count);
        if (method == null || count == 0)
            return texts;
        Object page = firstContentAssistPage(method);
        Method mcore = method instanceof Method typed ? typed : null;
        for (int i = 0; i < count; i++)
            texts.add(paramHintTypeLine(mcore, method, page, i, paramNames.get(i)));
        return texts;
    }

    private static String paramHintTypeLine(Method mcore, EObject method, Object page, int paramIndex,
        String paramName)
    {
        Object paramContent = page != null
            ? Global.invoke(page, "getParameter", Integer.valueOf(paramIndex)) //$NON-NLS-1$
            : null;
        String types = ""; //$NON-NLS-1$
        String def = null;
        String desc = null;
        if (paramContent != null)
        {
            types = formatParamContentTypes(paramContent);
            if (types == null)
                types = ""; //$NON-NLS-1$
            def = asString(Global.invoke(paramContent, "getDefaultDescription")); //$NON-NLS-1$
            Object value = Global.invoke(paramContent, "getValue"); //$NON-NLS-1$
            desc = resolveParamDescription(value, method, paramName);
        }
        if (def == null || def.isBlank())
            def = ParameterSeeLinks.defaultValueText(method, paramName);
        if (desc == null)
            desc = normalizeDescription(
                BslDocCommentDescriptionFix.recoverParamDescription(method, paramName));
        Boolean isOut = resolveIsOutForTooltip(mcore, paramIndex, paramName, paramContent);
        StringBuilder sb = new StringBuilder();
        if (isOut != null)
            sb.append(isOut.booleanValue() ? "Вых." : "Вх."); //$NON-NLS-1$ //$NON-NLS-2$
        if (!types.isBlank())
        {
            if (sb.length() > 0)
                sb.append(" - "); //$NON-NLS-1$
            sb.append(types);
        }
        if (def != null && !def.isBlank())
        {
            String formatted = formatDefaultValue(def);
            if (formatted != null && !formatted.isBlank())
            {
                sb.append(" [="); //$NON-NLS-1$
                sb.append(formatted);
                sb.append(']');
            }
        }
        if (desc != null && !desc.isBlank())
        {
            if (sb.length() > 0)
                sb.append(" - "); //$NON-NLS-1$
            sb.append(desc);
        }
        String line = sb.toString().trim();
        return line.isEmpty() ? null : line;
    }

    private static Boolean resolveIsOutForTooltip(Method method, int paramIndex, String paramName,
        Object paramContent)
    {
        // Платформенные методы: признак Вх/Вых не документирован — префикс не показываем.
        return resolveIsOut(null, paramName, paramContent);
    }

    private static Object firstContentAssistPage(EObject method)
    {
        try
        {
            return firstContentAssistPageUnsafe(method);
        }
        catch (RuntimeException ex)
        {
            return null;
        }
    }

    private static Object firstContentAssistPageUnsafe(EObject method)
    {
        if (!(method instanceof Method mcoreMethod))
            return null;
        Resource res = mcoreMethod.eResource();
        if (res == null || res.getURI() == null)
            return null;
        IResourceServiceProvider rsp =
            IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(res.getURI());
        if (rsp == null)
            return null;
        Object provider = documentationProvider(rsp);
        if (provider == null)
            return null;
        String lang = documentationLanguage(rsp);
        List<Object> caPages = new ArrayList<>();
        Object group = Global.invoke(provider, "getHoverDocumentationPages", mcoreMethod, lang); //$NON-NLS-1$
        FindMissSupport.collectContentAssistPages(group, caPages);
        if (caPages.isEmpty())
            FindMissSupport.collectCaPagesFromMethodPlatformId(provider, mcoreMethod, lang, caPages);
        if (caPages.isEmpty())
            FindMissSupport.recoverCaPagesFromErrorGroup(provider, group, lang, caPages);
        if (caPages.isEmpty())
            FindMissSupport.collectCaFromViewDocumentation(provider, mcoreMethod, lang, caPages);
        if (caPages.isEmpty())
        {
            EList<ParamSet> sets = mcoreMethod.getParamSet();
            if (sets != null)
            {
                for (ParamSet set : sets)
                {
                    Object setGroup = Global.invoke(provider, "getHoverDocumentationPages", //$NON-NLS-1$
                        set, lang);
                    FindMissSupport.collectContentAssistPages(setGroup, caPages);
                    if (!caPages.isEmpty())
                        break;
                }
            }
        }
        return caPages.isEmpty() ? null : caPages.get(0);
    }

    /** Штатный {@code BslDocumentationProvider} языка ресурса. */
    private static Object documentationProvider(IResourceServiceProvider rsp)
    {
        try
        {
            Class<?> docClass = Class.forName(
                "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"); //$NON-NLS-1$
            return rsp.get(docClass);
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /** Язык синтаксис-помощника (по умолчанию {@code ru}). */
    private static String documentationLanguage(IResourceServiceProvider rsp)
    {
        try
        {
            Class<?> langClass = Class.forName(
                "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.SyntaxAssistLanguageProvider"); //$NON-NLS-1$
            Object languageProvider = rsp.get(langClass);
            String fromProvider = asString(Global.invoke(languageProvider, "getLanguage")); //$NON-NLS-1$
            if (fromProvider != null && !fromProvider.isBlank())
                return fromProvider;
        }
        catch (Exception ignored)
        {
        }
        return "ru"; //$NON-NLS-1$
    }

    /** Позиция атрибута {@code class="…className…"}, не вхождения в CSS. */
    private static int indexOfClassAttribute(String html, String className)
    {
        return indexOfClassAttribute(html, className, 0);
    }

    private static int indexOfClassAttribute(String html, String className, int fromIndex)
    {
        if (html == null || className == null || className.isEmpty())
            return -1;
        String[] needles = {
            "class=\"" + className + "\"", //$NON-NLS-1$ //$NON-NLS-2$
            "class='" + className + "'", //$NON-NLS-1$ //$NON-NLS-2$
            "class=\"" + className + " ", //$NON-NLS-1$ //$NON-NLS-2$
            "class='" + className + " ", //$NON-NLS-1$ //$NON-NLS-2$
            "class=\"" + className + "\t", //$NON-NLS-1$ //$NON-NLS-2$
            "class=\"" + className + "\n" //$NON-NLS-1$ //$NON-NLS-2$
        };
        int best = -1;
        for (String needle : needles)
        {
            int pos = html.indexOf(needle, fromIndex);
            if (pos >= 0 && (best < 0 || pos < best))
                best = pos;
        }
        return best;
    }

    private static String replaceClassAttribute(String tagOpen, String className, String newClassValue)
    {
        if (tagOpen == null || className == null || newClassValue == null)
            return null;
        String[] patterns = {
            "class=\"" + className + "\"", //$NON-NLS-1$ //$NON-NLS-2$
            "class='" + className + "'" //$NON-NLS-1$ //$NON-NLS-2$
        };
        String[] replacements = {
            "class=\"" + newClassValue + "\"", //$NON-NLS-1$ //$NON-NLS-2$
            "class='" + newClassValue + "'" //$NON-NLS-1$ //$NON-NLS-2$
        };
        for (int i = 0; i < patterns.length; i++)
        {
            if (tagOpen.contains(patterns[i]))
                return tagOpen.replace(patterns[i], replacements[i]);
        }
        return null;
    }

    private static String contentAssistIndexJson(String html)
    {
        if (html == null)
            html = ""; //$NON-NLS-1$
        return "\"idxHeading\":" + html.indexOf(HEADING_CLASS) //$NON-NLS-1$
            + ",\"idxTypeRaw\":" + html.indexOf(TYPE_CLASS) //$NON-NLS-1$
            + ",\"idxTypeAttr\":" + indexOfClassAttribute(html, TYPE_CLASS) //$NON-NLS-1$
            + ",\"idxDescRaw\":" + html.indexOf(DESC_CLASS) //$NON-NLS-1$
            + ",\"idxDescAttr\":" + indexOfClassAttribute(html, DESC_CLASS); //$NON-NLS-1$
    }

    private static String buildDirectionPrefix(HoverContext ctx, String paramName, Boolean isOut)
    {
        if (isOut == null)
            return ""; //$NON-NLS-1$
        String label = isOut.booleanValue() ? "Вых." : "Вх."; //$NON-NLS-1$ //$NON-NLS-2$
        String direction = formalParameterLink(ctx, paramName, label);
        boolean copy = isOut.booleanValue() && ctx.serverCall;
        if (isOut.booleanValue() && paramName != null
            && ctx.assignedParamNames.contains(paramName.toLowerCase(Locale.ROOT)))
        {
            RGB color = ThemeAwareColors.toEffectiveRgb(new RGB(198, 40, 40));
            String cssColor = String.format(Locale.ROOT, "#%02X%02X%02X", //$NON-NLS-1$
                color.red, color.green, color.blue);
            return direction + " (<span class=\"comfort-param-assigned\" style=\"color:" //$NON-NLS-1$
                + cssColor + "\">присвоение</span>" //$NON-NLS-1$
                + (copy ? ", копия" : "") + ") - "; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }
        return direction + (copy ? " (копия) - " : " - "); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String formalParameterLink(HoverContext ctx, String paramName, String label)
    {
        EObject method = ctx.documentationMethod != null ? ctx.documentationMethod : ctx.method;
        URI uri = null;
        String methodName = null;
        if (method instanceof com._1c.g5.v8.dt.bsl.model.Method source)
        {
            uri = EcoreUtil.getURI(source);
            methodName = source.getName();
        }
        else if (method instanceof BslContextDefMethod exported)
        {
            uri = exported.getSourceUri();
            EObject context = exported instanceof BslContextDefMockMethod mock && mock.getContext() != null
                ? mock.getContext() : exported;
            if (uri != null && uri.isRelative() && context.eResource() != null)
                uri = uri.resolve(context.eResource().getURI());
            methodName = exported.getName();
        }
        if (paramName == null || methodName == null || !ForeignModuleModel.isBslResource(uri) || !uri.hasFragment())
            return label;
        URI targetUri = uri;
        String targetMethodName = methodName;
        return PARAM_DIRECTION_LINK_OPEN + BslEditorHoverHook.parameterHintLink(label,
            () -> openFormalParameter(targetUri, targetMethodName, paramName)) + "</span>"; //$NON-NLS-1$
    }

    private static void openFormalParameter(URI uri, String methodName, String paramName)
    {
        try
        {
            var editor = GoToDefinition.openBslModuleGranularEditor(ForeignModuleModel.fileOf(uri));
            if (editor == null || editor.getDocument() == null)
                return;
            // Переход запрошен явно. Смещение берём из текущей модели открытого модуля.
            Point range = editor.getDocument().readOnly(
                resource -> formalParameterRange(resource, uri, methodName, paramName));
            if (range != null)
                editor.selectAndReveal(range.x, range.y);
        }
        catch (RuntimeException | LinkageError ignored)
        {
        }
    }

    private static Point formalParameterRange(XtextResource resource, URI uri, String methodName, String paramName)
    {
        if (resource == null || !(resource.getEObject(uri.fragment())
            instanceof com._1c.g5.v8.dt.bsl.model.Method method)
            || !methodName.equalsIgnoreCase(method.getName()))
            return null;
        for (FormalParam parameter : method.getFormalParams())
        {
            String name = parameter.getName();
            if (!paramName.equalsIgnoreCase(name))
                continue;
            var module = EcoreUtil2.getContainerOfType(method, com._1c.g5.v8.dt.bsl.model.Module.class);
            int descriptionOffset = module == null ? -1
                : BslEditorHyperlinkHook.parameterDescriptionOffset(method, module, name);
            if (descriptionOffset >= 0)
                return new Point(descriptionOffset, name.length());
            for (INode node : NodeModelUtils.findNodesForFeature(parameter, McorePackage.Literals.NAMED_ELEMENT__NAME))
                if (name.equalsIgnoreCase(node.getText()))
                    return new Point(node.getOffset(), node.getLength());
            return null;
        }
        return null;
    }

    /** {@code descriptionHtml} — готовый HTML описания (со ссылками); {@code null} — просто экранированный текст. */
    private static String buildMetaSuffix(String defaultDescription, String description, String descriptionHtml)
    {
        StringBuilder sb = new StringBuilder();
        if (defaultDescription != null && !defaultDescription.isBlank())
        {
            sb.append(" [="); //$NON-NLS-1$
            sb.append(escapeHtml(formatDefaultValue(defaultDescription)));
            sb.append(']');
        }
        if (description != null && !description.isBlank())
        {
            sb.append(" - "); //$NON-NLS-1$
            sb.append(descriptionHtml != null ? descriptionHtml : escapeHtml(description));
        }
        return sb.toString();
    }

    /** Штатное «Пустая строка.» → {@code ""}; хвостовая «.» у значения убирается. */
    private static String formatDefaultValue(String defaultDescription)
    {
        String plain = stripHtml(defaultDescription).trim();
        if (plain.equalsIgnoreCase("Пустая строка.") //$NON-NLS-1$
            || plain.equalsIgnoreCase("Пустая строка") //$NON-NLS-1$
            || plain.equalsIgnoreCase("Empty string.") //$NON-NLS-1$
            || plain.equalsIgnoreCase("Empty string")) //$NON-NLS-1$
            return "\"\""; //$NON-NLS-1$
        while (plain.endsWith(".")) //$NON-NLS-1$
            plain = plain.substring(0, plain.length() - 1).trim();
        return plain;
    }

    /** Убирает подпись «Тип:» / «Типы:» / Type:, оставляя только перечень типов. */
    private static String stripTypeLabel(String typeInnerHtml)
    {
        if (typeInnerHtml == null || typeInnerHtml.isEmpty())
            return ""; //$NON-NLS-1$
        String s = MetadataTypeMenu.unmarkParameterTypes(typeInnerHtml).trim();
        String plain = stripHtml(s);
        if (plain == null)
            return s;
        String[] labels = {
            "Типы:", "Тип:", "Types:", "Type:" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        };
        for (String label : labels)
        {
            if (plain.regionMatches(true, 0, label, 0, label.length()))
            {
                int colon = s.indexOf(':');
                if (colon >= 0)
                    return s.substring(colon + 1).trim();
            }
        }
        return s;
    }

    /** Срезает ранее дописанный Comfort-мета (префикс Вх/Вых и суффикс), сохраняя типы и ссылки. */
    private static String stripComfortMeta(String typeInnerHtml)
    {
        if (typeInnerHtml == null || typeInnerHtml.isEmpty())
            return ""; //$NON-NLS-1$
        String s = typeInnerHtml;
        if (s.startsWith(PARAM_DIRECTION_LINK_OPEN))
        {
            int end = s.indexOf("</span>", PARAM_DIRECTION_LINK_OPEN.length()); //$NON-NLS-1$
            if (end >= 0)
                s = stripHtml(s.substring(PARAM_DIRECTION_LINK_OPEN.length(), end))
                    + s.substring(end + "</span>".length()); //$NON-NLS-1$
        }
        if (s.startsWith("Вых. (<span class=\"comfort-param-assigned\"")) //$NON-NLS-1$
        {
            int end = s.indexOf(") - "); //$NON-NLS-1$
            if (end >= 0)
                s = s.substring(end + ") - ".length()); //$NON-NLS-1$
        }
        // Цвет зависит от темы; Browser также может сериализовать его как rgb(...).
        if (s.startsWith("<span class=\"comfort-param-assigned\"")) //$NON-NLS-1$
        {
            int end = s.indexOf("</span>"); //$NON-NLS-1$
            if (end >= 0)
                s = "Вых." + s.substring(end + "</span>".length()); //$NON-NLS-1$ //$NON-NLS-2$
        }
        if (s.startsWith("Вых. (копия) - ")) //$NON-NLS-1$
            s = s.substring("Вых. (копия) - ".length()); //$NON-NLS-1$
        else if (s.startsWith("Вх. (копия) - ")) //$NON-NLS-1$
            s = s.substring("Вх. (копия) - ".length()); //$NON-NLS-1$
        else if (s.startsWith("Вых. - ")) //$NON-NLS-1$
            s = s.substring("Вых. - ".length()); //$NON-NLS-1$
        else if (s.startsWith("Вх. - ")) //$NON-NLS-1$
            s = s.substring("Вх. - ".length()); //$NON-NLS-1$
        else if (s.startsWith("[Вых]")) //$NON-NLS-1$
        {
            s = s.substring("[Вых]".length()); //$NON-NLS-1$
            if (s.startsWith(" ")) //$NON-NLS-1$
                s = s.substring(1);
        }
        else if (s.startsWith("[Вх]")) //$NON-NLS-1$
        {
            s = s.substring("[Вх]".length()); //$NON-NLS-1$
            if (s.startsWith(" ")) //$NON-NLS-1$
                s = s.substring(1);
        }
        int cut = s.length();
        int see = s.indexOf("<!--comfort-param-see-->"); //$NON-NLS-1$
        if (see >= 0)
            cut = see;
        int idx = s.indexOf(" [Вх]"); //$NON-NLS-1$
        if (idx >= 0 && idx < cut)
            cut = idx;
        idx = s.indexOf(" [Вых]"); //$NON-NLS-1$
        if (idx >= 0 && idx < cut)
            cut = idx;
        idx = s.indexOf(" [="); //$NON-NLS-1$
        if (idx >= 0 && idx < cut)
            cut = idx;
        idx = s.indexOf("[="); //$NON-NLS-1$
        if (idx >= 0 && idx < cut)
            cut = idx;
        idx = s.indexOf(" - "); //$NON-NLS-1$
        if (idx >= 0 && idx < cut)
            cut = idx;
        s = s.substring(0, cut);
        // Снимаем обрамление «<Типы>»; перед ссылками «См.» закрывающая скобка уже срезана.
        if (s.startsWith("&lt;")) //$NON-NLS-1$
        {
            s = s.substring("&lt;".length()); //$NON-NLS-1$
            if (s.endsWith("&gt;")) //$NON-NLS-1$
                s = s.substring(0, s.length() - "&gt;".length()); //$NON-NLS-1$
        }
        return s;
    }

    /** HTML фрагмент типов (без подписи «Тип:»), со ссылками. */
    private static String extractTypesHtml(String typeInnerHtml)
    {
        if (typeInnerHtml == null || typeInnerHtml.isEmpty())
            return ""; //$NON-NLS-1$
        return stripTypeLabel(stripComfortMeta(typeInnerHtml)).trim();
    }

    private static String extractExpandedDescription(String html)
    {
        int descPos = indexOfClassAttribute(html, DESC_CLASS);
        if (descPos < 0)
            return ""; //$NON-NLS-1$
        // Раскрыто: ▼ / &#9660; и вложенный div.unnamed с текстом
        int unnamed = html.indexOf("class=\"unnamed\"", descPos); //$NON-NLS-1$
        if (unnamed < 0)
            unnamed = html.indexOf("class='unnamed'", descPos); //$NON-NLS-1$
        if (unnamed < 0)
            return ""; //$NON-NLS-1$
        int innerStart = html.indexOf('>', unnamed);
        if (innerStart < 0)
            return ""; //$NON-NLS-1$
        innerStart++;
        int innerEnd = html.indexOf("</div>", innerStart); //$NON-NLS-1$
        if (innerEnd < 0)
            return ""; //$NON-NLS-1$
        return stripHtml(html.substring(innerStart, innerEnd));
    }

    private static String formatParamContentTypes(Object paramContent)
    {
        Object value = Global.invoke(paramContent, "getValue"); //$NON-NLS-1$
        return formatValueContentTypesPlain(value);
    }

    private static String formatValueContentTypesPlain(Object value)
    {
        if (value == null)
            return ""; //$NON-NLS-1$
        Object groups = Global.invoke(value, "getGroups"); //$NON-NLS-1$
        if (!(groups instanceof List<?> groupList))
            return ""; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder();
        for (Object group : groupList)
        {
            Object types = Global.invoke(group, "getTypeRefs"); //$NON-NLS-1$
            if (!(types instanceof List<?> typeList))
                continue;
            for (Object typeRef : typeList)
            {
                String customHtml = typeReferencePresentation(typeRef);
                String name = customHtml != null ? stripHtml(customHtml)
                    : asString(Global.invoke(typeRef, "toShortString")); //$NON-NLS-1$
                if (name == null || name.isEmpty())
                    name = asString(Global.invoke(typeRef, "toFullString")); //$NON-NLS-1$
                if (name == null || name.isEmpty())
                    continue;
                if (sb.length() > 0)
                    sb.append(", "); //$NON-NLS-1$
                sb.append(name);
            }
        }
        return sb.toString();
    }

    /** Типы с {@code <a href>} как в PageUtil.generateReferenceShortHtml. */
    private static String formatParamContentTypesHtml(Object paramContent)
    {
        Object value = Global.invoke(paramContent, "getValue"); //$NON-NLS-1$
        return formatValueContentTypesHtml(value);
    }

    private static String formatValueContentTypesHtml(Object value)
    {
        return formatValueContentTypesHtml(value, Integer.MAX_VALUE);
    }

    /**
     * @param maxElements лимит элементов через запятую; при превышении хвост заменяется на "..."
     */
    private static String formatValueContentTypesHtml(Object value, int maxElements)
    {
        if (value == null)
            return ""; //$NON-NLS-1$
        Object groups = Global.invoke(value, "getGroups"); //$NON-NLS-1$
        if (!(groups instanceof List<?> groupList))
            return ""; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder();
        int count = 0;
        boolean truncated = false;
        outer:
        for (Object group : groupList)
        {
            Object types = Global.invoke(group, "getTypeRefs"); //$NON-NLS-1$
            if (!(types instanceof List<?> typeList))
                continue;
            for (Object typeRef : typeList)
            {
                String customHtml = typeReferencePresentation(typeRef);
                String name = customHtml != null ? customHtml
                    : asString(Global.invoke(typeRef, "toShortString")); //$NON-NLS-1$
                if (name == null || name.isEmpty())
                    name = asString(Global.invoke(typeRef, "toFullString")); //$NON-NLS-1$
                if (name == null || name.isEmpty())
                    continue;
                if (count >= maxElements)
                {
                    truncated = true;
                    break outer;
                }
                if (sb.length() > 0)
                    sb.append(", "); //$NON-NLS-1$
                if (customHtml != null)
                {
                    sb.append(customHtml);
                    count++;
                    continue;
                }
                String href = asString(Global.invoke(typeRef, "getHref")); //$NON-NLS-1$
                if (href != null && !href.isBlank())
                {
                    // Как PageUtil.generateReferenceShortHtml: адрес IPageReference
                    // переносится в HTML без декодирования. Префикс ?u= и кодирование
                    // нужны LocationListener EDT; снимаем их только при клике.
                    sb.append("<a href=\""); //$NON-NLS-1$
                    sb.append(escapeHtmlAttr(href));
                    sb.append("\">"); //$NON-NLS-1$
                    sb.append(escapeHtmlNormalized(name));
                    sb.append("</a>"); //$NON-NLS-1$
                }
                else
                    sb.append(escapeHtmlNormalized(name));
                count++;
            }
        }
        if (truncated)
            sb.append("..."); //$NON-NLS-1$
        return sb.toString();
    }

    private static String typeReferencePresentation(Object reference)
    {
        String module = BslFormDataTypes.commonModuleReferenceHtml(reference);
        return module != null ? module : BslStructureInsertCommentTypes.collectionReferenceHtml(reference);
    }

    private static String escapeHtmlAttr(String text)
    {
        if (text == null || text.isEmpty())
            return ""; //$NON-NLS-1$
        return escapeHtml(text).replace("\"", "&quot;"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static Boolean resolveIsOut(HoverContext ctx, String paramName, Object paramContent)
    {
        // Платформенные методы: признак Вх/Вых не документирован — префикс не показываем.
        // Методы модуля: FormalParam.isByValue() → ParamContent.getPassing()
        // Знач (byValue=true) = Вх; без Знач (byValue=false) = Вых
        if (paramContent != null)
        {
            Object passing = Global.invoke(paramContent, "getPassing"); //$NON-NLS-1$
            if (passing instanceof Boolean byValue)
                return Boolean.valueOf(!byValue.booleanValue());
        }
        return null;
    }

    private static int findMatchingDivEnd(String html, int divStart)
    {
        if (divStart < 0 || divStart >= html.length())
            return -1;
        int depth = 0;
        int i = divStart;
        while (i < html.length())
        {
            int nextOpen = html.indexOf("<div", i); //$NON-NLS-1$
            int nextClose = html.indexOf("</div>", i); //$NON-NLS-1$
            if (nextClose < 0)
                return -1;
            if (nextOpen >= 0 && nextOpen < nextClose)
            {
                depth++;
                i = nextOpen + 4;
                continue;
            }
            depth--;
            i = nextClose + "</div>".length(); //$NON-NLS-1$
            if (depth == 0)
                return i;
        }
        return -1;
    }

    private static HoverContext resolveHoverContext(Browser browser)
    {
        Object parametersHover = findParametersHover(browser);
        if (parametersHover == null)
        {
            return null;
        }
        Object input = Global.invoke(parametersHover, "getInput"); //$NON-NLS-1$
        if (input == null)
        {
            Object control = Global.invoke(parametersHover, "getControl"); //$NON-NLS-1$
            input = Global.getField(control, "fInput"); //$NON-NLS-1$
        }
        if (input == null)
        {
            return null;
        }

        Object pagesObj = Global.getField(input, "pages"); //$NON-NLS-1$
        if (!(pagesObj instanceof List<?> pages) || pages.isEmpty())
        {
            return null;
        }

        int pageIndex = 0;
        Object indexObj = Global.invoke(input, "getIndex"); //$NON-NLS-1$
        if (indexObj instanceof Integer idx)
            pageIndex = idx.intValue();

        int paramIndex = 0;
        Object paramIndexObj = Global.getField(input, "paramIndex"); //$NON-NLS-1$
        if (paramIndexObj instanceof Integer pidx)
            paramIndex = pidx.intValue();

        HoverContext ctx = new HoverContext();
        ctx.browser = browser;
        ctx.parametersHover = parametersHover;
        ctx.input = input;
        @SuppressWarnings("unchecked")
        List<Object> pageList = (List<Object>) pages;
        ctx.pages = pageList;
        ctx.pageIndex = pageIndex;
        ctx.paramIndex = paramIndex;

        fillInvocationContext(ctx);
        keepStructureKeys(browser, ctx);
        // AST может отставать и для обычного метода, где кэша ключей структуры нет.
        // Номер берём из живых запятых открытой подсказки, в том числе за последним
        // формальным параметром: такой слот рисуется как жирный «?».
        int liveArg = stockArgIndexAtCaret();
        if (liveArg >= 0)
            ctx.currentArgIndex = liveArg;
        return ctx;
    }

    /**
     * Снимок вызова читается через {@code readOnlyPeekAst} ({@code readOnlyDataModelWithoutSync}) —
     * модель без синхронизации с документом. Сразу после правки ({@code …, Новый Массив,)})
     * модель ещё старая, а каретка уже в новых смещениях: в старой модели на её месте
     * {@code ;} за вызовом, поиск по каретке уходит мимо {@code Новый Структура(…)}, и ключи
     * пропали бы из подсказки до её переоткрытия. Ключи запоминаются на окне подсказки для её
     * списка сигнатур (он живёт, пока подсказка этого вызова открыта) и подставляются, пока
     * вызов не найден. Номер аргумента в это время — по запятым, которые EDT ведёт для открытой
     * подсказки уже в новых смещениях.
     */
    private static void keepStructureKeys(Browser browser, HoverContext ctx)
    {
        if (browser == null || browser.isDisposed() || ctx == null || ctx.pages == null)
            return;
        if (ctx.invocationFound)
        {
            browser.setData(STRUCTURE_KEYS_MARK, ctx.structureKeys == null ? null
                : new StructureKeysOfHint(ctx.pages, ctx.structureKeys, ctx.constructorType, ctx.structureKeyTypes));
            // Та же модель без синхронизации: сразу после ввода «,» вызов в ней найден, но
            // запятой ещё нет — номер аргумента из AST на единицу меньше, и виртуальный
            // параметр не дорисовывается до следующего показа. Запятые EDT — уже в новых смещениях.
            int stockArg = stockArgIndexAtCaret();
            if (stockArg >= 0)
                ctx.currentArgIndex = stockArg;
            return;
        }
        if (!(browser.getData(STRUCTURE_KEYS_MARK) instanceof StructureKeysOfHint kept)
            || kept.pages != ctx.pages)
            return;
        ctx.structureKeys = kept.keys;
        ctx.structureKeyTypes = kept.keyTypes;
        // Без типа сигнатура считается без хвоста с переменным числом параметров,
        // и за «Значения» дорисовывался бы «?» на каждый аргумент (extraUnknownParamCount).
        ctx.constructorType = kept.constructorType;
        int stockArg = stockArgIndexAtCaret();
        if (stockArg >= 0)
            ctx.currentArgIndex = stockArg;
    }

    /**
     * Номер аргумента под кареткой по {@code ParameterInfo.commaPosition} штатного
     * {@code CustomCaretListener} (как его {@code computeParameterNumber}); {@code -1} — нет данных.
     */
    private static int stockArgIndexAtCaret()
    {
        ActiveEditor active = resolveParamHintEditor();
        if (active == null || active.caret < 0)
            return -1;
        List<?> commas = stockCommas();
        return commas != null
            ? StockParamNumberClampFix.stockParameterNumber(commas, active.caret)
            : -1;
    }

    /**
     * {@code commaPosition} штатного {@code CustomCaretListener} открытой подсказки —
     * запятые вызова в текущем тексте документа, не зависят от позиции каретки.
     * {@code null} — данных нет.
     */
    private static List<?> stockCommas()
    {
        ActiveEditor active = resolveParamHintEditor();
        if (active == null || active.widget == null || active.widget.isDisposed())
            return null;
        for (org.eclipse.swt.widgets.Listener listener
            : active.widget.getListeners(org.eclipse.swt.custom.ST.CaretMoved))
        {
            Object typed = Global.unwrapTypedListener(listener);
            if (typed == null || !typed.getClass().getName().endsWith("CustomCaretListener")) //$NON-NLS-1$
                continue;
            Object info = Global.getField(typed, "info"); //$NON-NLS-1$
            if (info != null && Global.getField(info, "commaPosition") instanceof List<?> commas) //$NON-NLS-1$
                return commas;
        }
        return null;
    }

    /**
     * Число фактических слотов аргументов в вызове под кареткой, независимо от её
     * позиции ({@code число запятых вызова + 1}, совпадает с {@code currentArgIndex}-нумерацией).
     * Живой источник — {@link #stockCommas()} (модель AST после правки отстаёт на шаг);
     * резерв — слоты снимка AST {@code actualArgTexts}. {@code 0} — данных нет.
     */
    private static int actualSlotsInCall(HoverContext ctx)
    {
        List<?> commas = stockCommas();
        if (commas != null)
            return commas.size() + 1;
        if (ctx != null && ctx.actualArgTexts != null)
            return ctx.actualArgTexts.size();
        return 0;
    }

    /**
     * Виртуальные слоты за последним формальным параметром, уже присутствующие в тексте
     * вызова независимо от каретки: {@code Тип("ТаблицаФормы",)} при каретке внутри первого
     * аргумента уже имеет лишний слот после запятой и показывает его как {@code ?}.
     * Для сигнатур с неограниченным хвостом ({@code maxParams < 0}) — {@code 0}, как
     * {@code extraUnknownParamCount}: их хвост не «?», а законные слоты.
     */
    private static int extraSlotsAlreadyTyped(HoverContext ctx, int formalCount)
    {
        if (ctx == null || formalCount < 0)
            return 0;
        if (signatureAllowsExtraArgs(ctx, formalCount))
            return 0;
        int slots = actualSlotsInCall(ctx);
        int minSlots = Math.max(1, formalCount);
        return slots > minSlots ? slots - formalCount : 0;
    }

    /** Ключи структуры, разобранные для открытой подсказки со списком сигнатур {@code pages}. */
    private static final class StructureKeysOfHint
    {
        final List<Object> pages;
        final List<String> keys;
        final Type constructorType;
        final Map<String, String> keyTypes;

        StructureKeysOfHint(List<Object> pages, List<String> keys, Type constructorType, Map<String, String> keyTypes)
        {
            this.pages = pages;
            this.keys = keys;
            this.constructorType = constructorType;
            this.keyTypes = keyTypes;
        }
    }

    private static Object findParametersHover(Browser browser)
    {
        if (browser == null || browser.isDisposed())
            return null;

        Object fromBrowser = findParametersHoverFromBrowserListeners(browser);
        if (fromBrowser != null)
            return fromBrowser;

        Object fromHandler = findParametersHoverFromHandler();
        if (fromHandler != null)
        {
            if (browserMatches(fromHandler, browser))
            {
                return fromHandler;
            }
        }

        Object fromLinked = findParametersHoverFromLinkedMode(browser);
        if (fromLinked != null)
            return fromLinked;

        return null;
    }

    /**
     * Штатный {@code ParametersHoverInfoControl} вешает на Browser dispose/key listeners
     * (inner-классы с {@code this$0}). По ним достаём владельца без handler/LinkedMode.
     */
    private static Object findParametersHoverFromBrowserListeners(Browser browser)
    {
        try
        {
            int[] events = { SWT.Dispose, SWT.KeyDown, SWT.Traverse, SWT.FocusIn, SWT.FocusOut };
            for (int eventType : events)
            {
                org.eclipse.swt.widgets.Listener[] listeners = browser.getListeners(eventType);
                if (listeners == null || listeners.length == 0)
                    continue;
                for (org.eclipse.swt.widgets.Listener listener : listeners)
                {
                    Object hover = extractParametersHoverFromListener(listener);
                    if (hover != null && browserMatches(hover, browser))
                    {
                        return hover;
                    }
                }
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    private static Object extractParametersHoverFromListener(Object listener)
    {
        if (listener == null)
            return null;
        Object cur = listener;
        Object typed = Global.getField(cur, "eventListener"); //$NON-NLS-1$
        if (typed != null)
            cur = typed;
        for (int depth = 0; depth < 6 && cur != null; depth++)
        {
            if (PARAMETERS_HOVER_CLASS.equals(cur.getClass().getName()))
                return cur;
            Object outer = Global.getField(cur, "this$0"); //$NON-NLS-1$
            if (outer == null)
                break;
            cur = outer;
        }
        return null;
    }

    private static Object findParametersHoverFromHandler()
    {
        try
        {
            org.eclipse.core.commands.IHandler handler = resolveInvocationParametersHoverHandler();
            if (handler == null)
            {
                return null;
            }
            Object infoControl = Global.getField(handler, "infoControl"); //$NON-NLS-1$
            if (infoControl == null)
            {
                return null;
            }
            if (!PARAMETERS_HOVER_CLASS.equals(infoControl.getClass().getName()))
            {
                return null;
            }
            return infoControl;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private static org.eclipse.core.commands.IHandler resolveInvocationParametersHoverHandler()
    {
        try
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null)
                return null;
            org.eclipse.ui.commands.ICommandService commands =
                window.getService(org.eclipse.ui.commands.ICommandService.class);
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

    private static Object findParametersHoverFromLinkedMode(Browser browser)
    {
        try
        {
            ActiveEditor active = resolveParamHintEditor();
            if (active == null || active.document == null)
            {
                return null;
            }
            LinkedModeModel model = null;
            if (active.caret >= 0)
                model = LinkedModeModel.getModel(active.document, active.caret);
            if (model == null && LinkedModeModel.hasInstalledModel(active.document))
            {
                int len = active.document.getLength();
                for (int probe : new int[] { active.caret, active.caret - 1, active.caret + 1,
                    Math.max(0, len - 1), 0 })
                {
                    if (probe < 0 || probe > len)
                        continue;
                    model = LinkedModeModel.getModel(active.document, probe);
                    if (model != null)
                        break;
                }
            }
            if (model == null)
            {
                return null;
            }
            Object listeners = Global.getField(model, "fListeners"); //$NON-NLS-1$
            Iterable<?> iterable = asIterable(listeners);
            if (iterable == null)
            {
                return null;
            }
            for (Object listener : iterable)
            {
                if (listener == null)
                    continue;
                String cls = listener.getClass().getName();
                if (!BSL_SELECTION_LISTENER_CLASS.equals(cls))
                    continue;
                Object infoControl = Global.getField(listener, "infoControl"); //$NON-NLS-1$
                if (infoControl == null)
                    continue;
                if (browserMatches(infoControl, browser))
                    return infoControl;
            }
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    private static boolean browserMatches(Object parametersHover, Browser browser)
    {
        if (parametersHover == null || browser == null)
            return false;
        Object owned = Global.invoke(parametersHover, "getBrowser"); //$NON-NLS-1$
        if (owned == browser)
            return true;
        Object control = Global.invoke(parametersHover, "getControl"); //$NON-NLS-1$
        Object fBrowser = Global.getField(control, "fBrowser"); //$NON-NLS-1$
        return fBrowser == browser;
    }

    private static void fillInvocationContext(HoverContext ctx)
    {
        try
        {
            var prepared = preparedInvocation.get();
            InvocationSnapshot snap;
            if (prepared != null)
                snap = prepared.orElse(null);
            else
            {
                if (browserMatches(provisionalControl.get(), ctx.browser))
                    return;
                ActiveEditor active = resolveParamHintEditor();
                if (active == null || !(active.document instanceof IXtextDocument xdoc) || active.caret < 0)
                    return;
                String hintName = hintMethodName(ctx);
                snap = ContentAssistSessionReloader.readOnlyPeekAst(xdoc,
                    resource -> resource == null ? null : resolveInvocationSnapshot(resource, active.caret, hintName));
            }
            if (snap == null)
                return;
            ctx.invocationFound = true;
            ctx.actualArgCount = snap.actualArgCount;
            ctx.actualArgTexts = snap.actualArgTexts;
            ctx.actualArgTypes = snap.actualArgTypes;
            ctx.actualArgTypeNames = snap.actualArgTypeNames;
            ctx.method = snap.method;
            ctx.documentationMethod = snap.documentationMethod;
            ctx.serverCall = snap.serverCall;
            ctx.assignedParamNames = snap.assignedParamNames;
            ctx.constructorType = snap.constructorType;
            ctx.directive = snap.directive;
            ctx.currentArgIndex = snap.currentArgIndex;
            ctx.structureKeys = snap.structureKeys;
            ctx.structureKeyTypes = snap.structureKeyTypes;
        }
        catch (Exception ignored)
        {
        }
    }

    private static InvocationSnapshot resolveInvocationSnapshot(XtextResource resource, int caret,
        String hintName)
    {
        EObject invocationLike = findInvocationLikeAt(resource, caret, hintName);
        // Подсказка конструктора раньше давала getName()≠тип → miss. Страховка:
        // без фильтра имени, если с именем ничего не нашли.
        if (invocationLike == null && hintName != null)
            invocationLike = findInvocationLikeAt(resource, caret, null);
        if (invocationLike == null)
            return null;

        InvocationSnapshot snap = new InvocationSnapshot();
        EList<Expression> params;
        if (invocationLike instanceof Invocation invocation)
        {
            params = invocation.getParams();
            snap.method = resolveMethod(invocation.getMethodAccess());
            snap.documentationMethod = ParameterSeeLinks.fromAccess(invocation.getMethodAccess());
            snap.serverCall = invocation.isIsServerCall();
            snap.assignedParamNames = assignedParamNames(invocation.getMethodAccess());
            snap.directive = extractMethodDirective(resource, invocation);
        }
        else
        {
            OperatorStyleCreator ctor = (OperatorStyleCreator) invocationLike;
            params = ctor.getParams();
            snap.constructorType = ctor.getType();
            snap.structureKeys = structureConstructorKeys(snap.constructorType, params);
        }
        // Структура.Вставить("Ключ", …): слот «Значение» подписывается ключом, как у конструктора.
        if (snap.structureKeys == null && invocationLike instanceof Invocation insert
            && isStructureInsert(insert, snap.method) && params != null && !params.isEmpty()
            && params.get(0) instanceof StringLiteral)
        {
            String key = literalValue(params.get(0));
            if (key != null && !key.isBlank())
                snap.structureKeys = List.of(key.trim());
        }
        if (snap.structureKeys != null)
            snap.structureKeyTypes = structureKeyTypesHtml(resource, invocationLike, params, snap.structureKeys);
        snap.actualArgCount = params != null ? params.size() : 0;
        snap.actualArgTexts = actualArgumentTexts(invocationLike);
        snap.currentArgIndex = resolveCurrentArgIndex(invocationLike, caret);
        Set<String> typeNames = new LinkedHashSet<>();
        boolean multiSig = callSiteHasMultipleSignatures(resource, invocationLike);
        if (multiSig && params != null && !params.isEmpty())
        {
            Expression firstArg = params.get(0);
            if (firstArg != null)
            {
                // новый ФиксированнаяСтруктура() — тип создаваемого объекта, не getTypes() выражения.
                if (firstArg instanceof OperatorStyleCreator created)
                {
                    Type createdType = created.getType();
                    if (createdType != null)
                    {
                        typeNames.addAll(typeItemNames(Collections.singletonList(createdType)));
                        if (snap.actualArgTypes == null || snap.actualArgTypes.isEmpty())
                            snap.actualArgTypes = Collections.singletonList(createdType);
                    }
                }
                forceComputeExpressionTypes(resource, firstArg, invocationLike);
                if (firstArg.getTypes() != null && !firstArg.getTypes().isEmpty())
                {
                    snap.actualArgTypes = new ArrayList<>(firstArg.getTypes());
                    typeNames.addAll(typeItemNames(snap.actualArgTypes));
                }
                typeNames.addAll(inferLiteralTypeNames(firstArg));
            }
        }
        if (snap.actualArgTypes == null)
            snap.actualArgTypes = Collections.emptyList();
        snap.actualArgTypeNames = typeNames;
        return snap;
    }

    /** Текст фактических аргументов, выровненный по слотам между запятыми вызова. */
    private static List<String> actualArgumentTexts(EObject invocationLike)
    {
        List<Integer> separators = argSeparatorOffsets(invocationLike);
        List<String> result = new ArrayList<>(separators.size() + 1);
        for (int i = 0; i <= separators.size(); i++)
            result.add(""); //$NON-NLS-1$
        EList<Expression> params = paramsOfInvocationLike(invocationLike);
        if (params == null)
            return result;
        for (Expression param : params)
        {
            ICompositeNode node = param != null ? NodeModelUtils.findActualNodeFor(param) : null;
            if (node == null)
                continue;
            int index = paramNumberAt(separators, node.getTotalOffset());
            if (index < 0 || index >= result.size())
                continue;
            String text = node.getText();
            result.set(index, text != null ? text.trim() : ""); //$NON-NLS-1$
        }
        return result;
    }

    /**
     * Слот аргумента у каретки по узловой модели Xtext: число разделителей
     * аргументов этого вызова до каретки. Запятая, на которой стоит каретка,
     * ещё не начинает следующий слот — как {@code computeParameterNumber} EDT,
     * без зажима по числу формальных параметров.
     */
    private static int resolveCurrentArgIndex(EObject invocationLike, int caret)
    {
        if (invocationLike == null || caret < 0)
            return -1;
        ICompositeNode invNode = NodeModelUtils.findActualNodeFor(invocationLike);
        if (invNode == null)
            return -1;
        if (caret < invNode.getTotalOffset() || caret > invNode.getTotalEndOffset())
            return -1;
        return paramNumberAt(argSeparatorOffsets(invocationLike), caret);
    }

    /**
     * Смещения разделителей аргументов вызова — только собственные запятые
     * {@code invocationLike}, по узловой модели.
     * <p>
     * Разбор идёт по листовым узлам, а не по тексту: строки, комментарии,
     * вложенные вызовы, {@code ?(…)}, индексы {@code […]} и незакрытые кавычки
     * уже разделены грамматикой. Своя запятая — та, что не попала внутрь узла
     * ни одного аргумента и узла обращения к методу; вложенные запятые лежат
     * внутри узла соответствующего аргумента.
     */
    private static List<Integer> argSeparatorOffsets(EObject invocationLike)
    {
        ICompositeNode invNode = invocationLike != null
            ? NodeModelUtils.findActualNodeFor(invocationLike) : null;
        if (invNode == null)
            return Collections.emptyList();
        List<INode> partNodes = callPartNodes(invocationLike);
        List<Integer> offsets = new ArrayList<>();
        for (ILeafNode leaf : invNode.getLeafNodes())
        {
            if (leaf == null || leaf.isHidden())
                continue;
            if (!",".equals(leaf.getText())) //$NON-NLS-1$
                continue;
            if (isInsideAnyNode(leaf.getOffset(), partNodes))
                continue;
            offsets.add(Integer.valueOf(leaf.getOffset()));
        }
        return offsets;
    }

    /** Узлы частей вызова, чьи запятые — не разделители аргументов. */
    private static List<INode> callPartNodes(EObject invocationLike)
    {
        List<INode> nodes = new ArrayList<>();
        EList<Expression> params = paramsOfInvocationLike(invocationLike);
        if (invocationLike instanceof Invocation invocation)
            addNodeFor(nodes, invocation.getMethodAccess());
        else if (invocationLike instanceof OperatorStyleCreator ctor)
        {
            List<INode> typeNodes = NodeModelUtils.findNodesForFeature(ctor,
                BslPackage.Literals.OPERATOR_STYLE_CREATOR__TYPE);
            if (typeNodes != null)
                nodes.addAll(typeNodes);
        }
        if (params != null)
        {
            for (Expression param : params)
                addNodeFor(nodes, param);
        }
        return nodes;
    }

    private static void addNodeFor(List<INode> nodes, EObject object)
    {
        if (object == null)
            return;
        ICompositeNode node = NodeModelUtils.findActualNodeFor(object);
        if (node != null)
            nodes.add(node);
    }

    private static boolean isInsideAnyNode(int offset, List<INode> nodes)
    {
        for (INode node : nodes)
        {
            if (offset >= node.getOffset() && offset < node.getEndOffset())
                return true;
        }
        return false;
    }

    /**
     * Номер параметра по смещениям запятых — семантика
     * {@code InvocationParametersHoverHandler.computeParameterNumber} EDT:
     * первый слот, чья запятая ещё не пройдена кареткой.
     */
    private static int paramNumberAt(List<Integer> separatorOffsets, int caret)
    {
        if (separatorOffsets == null)
            return 0;
        for (int i = 0; i < separatorOffsets.size(); i++)
        {
            Integer offset = separatorOffsets.get(i);
            if (offset != null && caret <= offset.intValue())
                return i;
        }
        return separatorOffsets.size();
    }

    /** Прямые присвоения формальным параметрам в теле вызываемого метода. */
    private static Set<String> assignedParamNames(FeatureAccess access)
    {
        EList<FeatureEntry> entries;
        if (access instanceof StaticFeatureAccess staticAccess)
            entries = staticAccess.getFeatureEntries();
        else if (access instanceof DynamicFeatureAccess dynamic)
            entries = dynamic.getFeatureEntries();
        else
            return Collections.emptySet();
        Set<String> names = new LinkedHashSet<>();
        for (FeatureEntry entry : entries)
        {
            if (!(entry.getFeature() instanceof com._1c.g5.v8.dt.bsl.model.Method method))
                continue;
            var contents = method.eAllContents();
            while (contents.hasNext())
            {
                EObject object = contents.next();
                if (!(object instanceof SimpleStatement statement) || statement.getRight() == null
                    || !(statement.getLeft() instanceof StaticFeatureAccess left))
                    continue;
                for (FeatureEntry target : left.getFeatureEntries())
                {
                    if (target.getFeature() instanceof FormalParam param
                        && param.eContainer() == method && param.getName() != null)
                        names.add(param.getName().toLowerCase(Locale.ROOT));
                }
            }
        }
        return names;
    }

    private static Method resolveMethod(FeatureAccess access)
    {
        if (access == null)
            return null;
        EList<FeatureEntry> entries = null;
        if (access instanceof DynamicFeatureAccess dynamic)
            entries = dynamic.getFeatureEntries();
        else if (access instanceof StaticFeatureAccess staticAccess)
            entries = staticAccess.getFeatureEntries();
        if (entries == null)
            return null;
        for (FeatureEntry entry : entries)
        {
            if (entry == null)
                continue;
            EObject feature = entry.getFeature();
            if (feature instanceof Method method)
                return method;
        }
        return null;
    }

    /**
     * Извлекает директиву компиляции метода ({@code &НаСервере}, {@code &НаКлиенте} и т.д.)
     * из объявления вызываемого метода.
     *
     * @return директива (напр. {@code &НаСервере}) или {@code null}
     */
    static String extractMethodDirective(XtextResource resource, Invocation invocation)
    {
        if (resource == null || invocation == null)
            return null;
        FeatureAccess access = invocation.getMethodAccess();
        if (access == null)
            return null;
        EList<FeatureEntry> entries = null;
        if (access instanceof DynamicFeatureAccess dynamic)
            entries = dynamic.getFeatureEntries();
        else if (access instanceof StaticFeatureAccess staticAccess)
            entries = staticAccess.getFeatureEntries();
        if (entries == null)
            return null;
        for (FeatureEntry entry : entries)
        {
            if (entry == null)
                continue;
            EObject feature = entry.getFeature();
            if (!(feature instanceof com._1c.g5.v8.dt.bsl.model.Method bslMethod))
                continue;
            return extractMethodDirective(bslMethod);
        }
        return null;
    }

    static String extractMethodDirective(com._1c.g5.v8.dt.bsl.model.Method method)
    {
        if (method.eIsProxy())
            return null;
        StringBuilder directive = new StringBuilder();
        for (var pragma : method.getPragmas())
        {
            String symbol = pragma.getSymbol();
            if (!CompileContextStatusHook.isCompilationDirective(symbol))
                continue;
            if (directive.length() > 0)
                directive.append('\n');
            directive.append('&').append(symbol);
        }
        return directive.length() > 0 ? directive.toString() : null;
    }

    static int pickBestSignatureIndex(HoverContext ctx)
    {
        return pickBestSignature(ctx).index;
    }

    private static SigPickResult pickBestSignature(HoverContext ctx)
    {
        if (ctx == null || ctx.pages == null || ctx.pages.isEmpty())
            return new SigPickResult(-1, 0);
        if (ctx.pages.size() == 1)
            return new SigPickResult(0, SIG_PICK_STRONG_SCORE);

        int required = Math.max(0, ctx.actualArgCount);
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < ctx.pages.size(); i++)
        {
            int paramCount = countPageParams(ctx.pages.get(i));
            if (paramCount >= required)
                candidates.add(Integer.valueOf(i));
        }
        if (candidates.isEmpty())
        {
            // Аргументов больше, чем параметров у любой сигнатуры (хвост с переменным
            // числом параметров: Новый Структура("а,б", 1, 2)) — решает тип первого
            // аргумента среди всех сигнатур; при равенстве — сигнатура с бОльшим числом параметров.
            for (int i = 0; i < ctx.pages.size(); i++)
                candidates.add(Integer.valueOf(i));
            candidates.sort((a, b) -> Integer.compare(countPageParams(ctx.pages.get(b.intValue())),
                countPageParams(ctx.pages.get(a.intValue()))));
        }

        List<TypeItem> actualTypes = ctx.actualArgTypes;
        Set<String> actualNames = ctx.actualArgTypeNames;
        if (actualNames == null || actualNames.isEmpty())
            actualNames = typeItemNames(actualTypes);
        if (actualNames == null || actualNames.isEmpty())
            return new SigPickResult(preferWildcardSignatureIndex(candidates, ctx.pages), 1);

        int bestIdx = -1;
        int bestScore = -1;
        for (Integer candidate : candidates)
        {
            int idx = candidate.intValue();
            Set<String> paramNames = resolveParamTypeNames(ctx.pages.get(idx), 0);
            int score = typeNamesMatchScore(actualNames, paramNames);
            if (score > bestScore)
            {
                bestScore = score;
                bestIdx = idx;
            }
        }
        int resultIdx = bestScore > 0 ? bestIdx : preferWildcardSignatureIndex(candidates, ctx.pages);
        int resultScore = bestScore > 0 ? bestScore : 1;
        return new SigPickResult(resultIdx, resultScore);
    }

    /**
     * Обход дефекта EDT: штатный {@code CustomCaretListener} при смене номера параметра
     * зовёт {@code showControlInfo(viewer, info, 0, null)}, а тот —
     * {@code showPage(pages, 0, paramNumber)}: номер сигнатуры всегда 0. Подобранная при
     * открытии (или выбранная стрелками) сигнатура сбрасывается на первую при любом
     * перемещении каретки по аргументам.
     * <p>
     * Запоминаем показанную сигнатуру для этого списка страниц. Штатный сброс отличаем по
     * объекту ввода: {@code showPage} каждый раз создаёт новый
     * {@code BslContentAssistBrowserInput}, а стрелки сигнатур меняют индекс в прежнем
     * ({@code setIndex} + {@code setInput} того же объекта) — это выбор пользователя, его и
     * запоминаем. Номер параметра признаком быть не может: EDT зажимает его до числа
     * параметров первой сигнатуры, и при переходе по хвосту аргументов он не меняется.
     *
     * @return {@code true}, если страница показана заново и патч HTML будет на её загрузке
     */
    private static boolean restoreShownSignature(Browser browser, HoverContext ctx)
    {
        if (ctx == null || ctx.pages == null || ctx.pages.size() < 2 || ctx.parametersHover == null
            || ctx.input == null)
            return false;
        Object stored = browser.getData(SHOWN_SIGNATURE_MARK);
        ShownSignature shown = stored instanceof ShownSignature s && s.pages == ctx.pages ? s : null;
        boolean stockReset = shown != null && ctx.pageIndex == 0 && shown.pageIndex > 0
            && shown.pageIndex < ctx.pages.size() && ctx.input != shown.input;
        if (!stockReset)
        {
            browser.setData(SHOWN_SIGNATURE_MARK,
                new ShownSignature(ctx.pages, ctx.input, ctx.pageIndex));
            return false;
        }
        if (!Global.invokeVoid(ctx.parametersHover, "showPage", ctx.pages, //$NON-NLS-1$
            Integer.valueOf(shown.pageIndex), Integer.valueOf(ctx.paramIndex)))
            return false;
        Display display = browser.getDisplay();
        if (display != null && !display.isDisposed())
        {
            display.asyncExec(() -> {
                if (!browser.isDisposed())
                    tryModifyBrowserHtml(browser);
            });
        }
        return true;
    }

    /** Сигнатура, показанная в окне подсказки, для списка страниц одного вызова. */
    private static final class ShownSignature
    {
        final List<Object> pages;
        final Object input;
        final int pageIndex;

        ShownSignature(List<Object> pages, Object input, int pageIndex)
        {
            this.pages = pages;
            this.input = input;
            this.pageIndex = pageIndex;
        }
    }

    private static final class SigPickResult
    {
        final int index;
        final int score;

        SigPickResult(int index, int score)
        {
            this.index = index;
            this.score = score;
        }
    }

    /**
     * Без фактического типа: первая сигнатура, у которой 1-й параметр «Произвольный»
     * (или тип в доке пуст); иначе — первый кандидат.
     */
    private static int preferWildcardSignatureIndex(List<Integer> candidates, List<Object> pages)
    {
        if (candidates == null || candidates.isEmpty())
            return 0;
        if (pages == null || pages.isEmpty())
            return candidates.get(0).intValue();
        for (Integer candidate : candidates)
        {
            int idx = candidate.intValue();
            if (idx < 0 || idx >= pages.size())
                continue;
            Set<String> paramNames = resolveParamTypeNames(pages.get(idx), 0);
            if (isWildcardParamTypeNames(paramNames))
                return idx;
        }
        return candidates.get(0).intValue();
    }

    private static int countPageParams(Object page)
    {
        if (page == null)
            return 0;
        int count = 0;
        try
        {
            while (true)
            {
                Object param = Global.invoke(page, "getParameter", Integer.valueOf(count)); //$NON-NLS-1$
                if (param == null)
                    break;
                count++;
                if (count > 64)
                    break;
            }
        }
        catch (RuntimeException ignored)
        {
            // getParameter / reflection
        }
        return count;
    }

    private static SelectedConstructorSignature consumeSelectedConstructorSignature()
    {
        SelectedConstructorSignature selected = selectedConstructorSignature;
        selectedConstructorSignature = null;
        if (selected == null
            || System.currentTimeMillis() - selected.createdAt > SELECTED_CTOR_MAX_AGE_MS)
            return null;
        ActiveEditor active = resolveParamHintEditor();
        if (active == null || active.document != selected.document || active.caret != selected.caret)
            return null;
        return selected;
    }

    private static int selectedConstructorPageIndex(List<Object> pages,
        SelectedConstructorSignature selected)
    {
        if (pages == null || selected == null)
            return -1;
        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++)
        {
            Object page = pages.get(pageIndex);
            if (countPageParams(page) != selected.paramNames.size())
                continue;
            boolean matches = true;
            for (int paramIndex = 0; paramIndex < selected.paramNames.size(); paramIndex++)
            {
                String expected = selected.paramNames.get(paramIndex);
                if (expected == null || expected.isBlank())
                    continue;
                Object parameter = Global.invoke(page, "getParameter", //$NON-NLS-1$
                    Integer.valueOf(paramIndex));
                String actual = asString(Global.invoke(parameter, "getName")); //$NON-NLS-1$
                if (actual == null || !expected.equalsIgnoreCase(actual))
                {
                    matches = false;
                    break;
                }
            }
            if (matches)
                return pageIndex;
        }
        return -1;
    }

    private static Set<String> resolveParamTypeNames(Object page, int paramIndex)
    {
        Object paramContent = Global.invoke(page, "getParameter", Integer.valueOf(paramIndex)); //$NON-NLS-1$
        if (paramContent == null)
            return wildcardParamTypeNames();
        String formatted = formatParamContentTypes(paramContent);
        if (formatted == null || formatted.isEmpty())
            return wildcardParamTypeNames();
        Set<String> names = new LinkedHashSet<>();
        for (String part : formatted.split(",")) //$NON-NLS-1$
        {
            String trimmed = part.trim();
            if (!trimmed.isEmpty())
                addTypeMatchName(names, trimmed);
        }
        if (names.isEmpty())
            return wildcardParamTypeNames();
        return names;
    }

    /** Нет типа у параметра в доке = «Произвольный». */
    private static Set<String> wildcardParamTypeNames()
    {
        Set<String> names = new LinkedHashSet<>();
        addTypeMatchName(names, "Произвольный"); //$NON-NLS-1$
        addTypeMatchName(names, "Arbitrary"); //$NON-NLS-1$
        return names;
    }

    private static Set<String> typeItemNames(List<TypeItem> types)
    {
        Set<String> names = new LinkedHashSet<>();
        if (types == null)
            return names;
        for (TypeItem type : types)
        {
            if (type instanceof DuallyNamedElement dually)
            {
                addTypeMatchName(names, dually.getNameRu());
                addTypeMatchName(names, dually.getName());
            }
            addTypeMatchName(names, formatTypeItem(type));
            if (type != null)
                addTypeMatchName(names, type.getName());
        }
        return names;
    }

    /**
     * Ключи {@code Новый Структура("а, б", …)} — для имён параметров со второго.
     * Разбор литерала — как у EDT в {@code BslTreeTypeSystem.fillColumnType}:
     * {@code lines(false)}, {@link BslCommentUtils#split} по запятой, {@link BslCommentUtils#trim}.
     *
     * @return ключи по порядку (пустой ключ между запятыми — пустая строка, слот сохраняется)
     *         или {@code null}, если это не конструктор структуры с литералом ключей
     */
    private static List<String> structureConstructorKeys(Type type, EList<Expression> params)
    {
        if (type == null || params == null || params.isEmpty()
            || !(params.get(0) instanceof StringLiteral literal))
            return null;
        Set<String> typeNames = typeItemNames(Collections.singletonList(type));
        if (!typeNames.contains("структура") && !typeNames.contains("structure")) //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        List<String> keys = new ArrayList<>();
        try
        {
            for (String line : literal.lines(false))
            {
                if (line == null)
                    continue;
                for (Object part : BslCommentUtils.split(line, ",")) //$NON-NLS-1$
                {
                    String raw = part instanceof Pair<?, ?> pair
                        && pair.getFirst() instanceof String text ? text : null;
                    Triple<String, Integer, Integer> trimmed =
                        raw != null ? BslCommentUtils.trim(raw) : null;
                    String key = trimmed != null ? trimmed.getFirst() : null;
                    keys.add(key != null ? key : ""); //$NON-NLS-1$
                }
            }
        }
        catch (RuntimeException | LinkageError e)
        {
            return null;
        }
        boolean any = false;
        for (String key : keys)
            any |= !key.isEmpty();
        return any ? keys : null;
    }

    /** Тип ключа под кареткой (слот значения на странице «По ключам и значениям»); иначе {@code null}. */
    private static String structureKeyTypeHtml(HoverContext ctx)
    {
        if (ctx == null || ctx.structureKeys == null || ctx.structureKeyTypes == null || ctx.pages == null
            || ctx.pageIndex < 0 || ctx.pageIndex >= ctx.pages.size()
            || !isStructureKeysPage(ctx, ctx.pages.get(ctx.pageIndex)))
            return null;
        int current = ctx.currentArgIndex >= 0 ? ctx.currentArgIndex : ctx.paramIndex;
        if (current < 1 || current > ctx.structureKeys.size())
            return null;
        String html = ctx.structureKeyTypes.get(ctx.structureKeys.get(current - 1).trim().toLowerCase(Locale.ROOT));
        if (html == null)
            return null;
        // Строка типа сама оборачивает типы в «<…>», а строка типов EDT уже несёт их у каждого типа.
        return html.replace("&lt;", "").replace("&gt;", "").trim(); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
    }

    /** {@code Вставить} у структуры: владелец метода платформы — тип {@code Структура}. */
    private static boolean isStructureInsert(Invocation invocation, Method method)
    {
        if (invocation.getMethodAccess() == null
            || !"вставить".equalsIgnoreCase(invocation.getMethodAccess().getName()) //$NON-NLS-1$
                && !"insert".equalsIgnoreCase(invocation.getMethodAccess().getName())) //$NON-NLS-1$
            return false;
        Type owner = method != null ? EcoreUtil2.getContainerOfType(method, Type.class) : null;
        return owner != null && "Structure".equals(owner.getName()); //$NON-NLS-1$
    }

    /** Значение строкового литерала (без кавычек, удвоенные кавычки — одна). */
    private static String literalValue(Expression expression)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(expression);
        String text = node != null ? NodeModelUtils.getTokenText(node) : null;
        if (text == null)
            return null;
        text = text.trim();
        if (text.length() < 2 || text.charAt(0) != '"' || text.charAt(text.length() - 1) != '"')
            return null;
        return text.substring(1, text.length() - 1).replace("\"\"", "\""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Типы ключей ссылками EDT (расчёт значений литерала ключей, issue 888); ключ в нижнем регистре. */
    private static Map<String, String> structureKeyTypesHtml(XtextResource resource, EObject call,
        List<Expression> params, List<String> keys)
    {
        Map<String, List<TypeItem>> types = BslLiteralValues.structureKeysTypes(resource, call, params);
        Map<String, String> result = new java.util.HashMap<>();
        for (String key : keys)
        {
            String lowerKey = key.trim().toLowerCase(Locale.ROOT);
            List<TypeItem> keyTypes = types.get(lowerKey);
            String html = keyTypes != null && !keyTypes.isEmpty()
                ? BslExpectedTypePremiums.typeItemsHtml(resource, keyTypes) : null;
            if (html != null)
                result.put(lowerKey, html);
        }
        return result;
    }

    /**
     * Страница «По ключу и значениям»: ключи известны, у страницы есть параметр «Значения»
     * (не меньше двух формальных) и первый параметр — не {@code ФиксированнаяСтруктура}.
     * Тип первого параметра этой сигнатуры EDT в документации не отдаёт («Произвольный»),
     * поэтому проверять его на «Строка» нельзя.
     */
    private static boolean isStructureKeysPage(HoverContext ctx, Object page)
    {
        if (ctx == null || ctx.structureKeys == null || page == null || countPageParams(page) < 2)
            return false;
        return !resolveParamTypeNames(page, 0).contains("фиксированнаяструктура"); //$NON-NLS-1$
    }

    /**
     * Страница глобальной функции {@code СтрШаблон} (объявлена в модели платформы как
     * {@code minParams=1, maxParams=-1} с единственным формальным параметром «Шаблон» —
     * значения в модель не входят, поэтому их имена «1», «2», … генерируются здесь).
     */
    private static boolean isStrTemplatePage(HoverContext ctx)
    {
        return ctx != null && ctx.method != null
            && ("СтрШаблон".equals(ctx.method.getNameRu()) //$NON-NLS-1$ //$NON-NLS-2$
                || "StrTemplate".equals(ctx.method.getName())); //$NON-NLS-1$
    }

    /** Имена типов литерала, если {@code Expression#getTypes()} ещё пуст. */
    private static Set<String> inferLiteralTypeNames(Expression arg)
    {
        Set<String> names = new LinkedHashSet<>();
        if (arg instanceof StringLiteral)
        {
            addTypeMatchName(names, "Строка"); //$NON-NLS-1$
            addTypeMatchName(names, "String"); //$NON-NLS-1$
        }
        else if (arg instanceof NumberLiteral)
        {
            addTypeMatchName(names, "Число"); //$NON-NLS-1$
            addTypeMatchName(names, "Number"); //$NON-NLS-1$
        }
        else if (arg instanceof BooleanLiteral)
        {
            addTypeMatchName(names, "Булево"); //$NON-NLS-1$
            addTypeMatchName(names, "Boolean"); //$NON-NLS-1$
        }
        else if (arg instanceof DateLiteral)
        {
            addTypeMatchName(names, "Дата"); //$NON-NLS-1$
            addTypeMatchName(names, "Date"); //$NON-NLS-1$
        }
        else if (arg instanceof UndefinedLiteral)
        {
            addTypeMatchName(names, "Неопределено"); //$NON-NLS-1$
            addTypeMatchName(names, "Undefined"); //$NON-NLS-1$
        }
        else if (arg instanceof NullLiteral)
            addTypeMatchName(names, "Null"); //$NON-NLS-1$
        return names;
    }

    private static void addTypeMatchName(Set<String> names, String name)
    {
        if (names == null || name == null || name.isBlank())
            return;
        String n = name.trim().toLowerCase();
        names.add(n);
        switch (n)
        {
            case "строка": //$NON-NLS-1$
                names.add("string"); //$NON-NLS-1$
                break;
            case "string": //$NON-NLS-1$
                names.add("строка"); //$NON-NLS-1$
                break;
            case "число": //$NON-NLS-1$
                names.add("number"); //$NON-NLS-1$
                break;
            case "number": //$NON-NLS-1$
                names.add("число"); //$NON-NLS-1$
                break;
            case "булево": //$NON-NLS-1$
                names.add("boolean"); //$NON-NLS-1$
                break;
            case "boolean": //$NON-NLS-1$
                names.add("булево"); //$NON-NLS-1$
                break;
            case "дата": //$NON-NLS-1$
                names.add("date"); //$NON-NLS-1$
                break;
            case "date": //$NON-NLS-1$
                names.add("дата"); //$NON-NLS-1$
                break;
            case "неопределено": //$NON-NLS-1$
                names.add("undefined"); //$NON-NLS-1$
                break;
            case "undefined": //$NON-NLS-1$
                names.add("неопределено"); //$NON-NLS-1$
                break;
            case "фиксированнаяструктура": //$NON-NLS-1$
                names.add("fixedstructure"); //$NON-NLS-1$
                break;
            case "fixedstructure": //$NON-NLS-1$
                names.add("фиксированнаяструктура"); //$NON-NLS-1$
                break;
            default:
                break;
        }
    }

    /**
     * Сопоставление типов аргумента с типами параметра сигнатуры.
     * Точное имя — 10; «Произвольный»/Any/пустой тип в доке — слабый матч 1.
     */
    private static int typeNamesMatchScore(Set<String> actual, Set<String> expected)
    {
        if (actual == null || actual.isEmpty())
            return 0;
        if (expected == null || expected.isEmpty())
            return 1;
        int score = 0;
        for (String name : actual)
        {
            if (expected.contains(name))
                score += 10;
        }
        if (score == 0 && isWildcardParamTypeNames(expected))
            score = 1;
        return score;
    }

    private static boolean isWildcardParamTypeNames(Set<String> expected)
    {
        if (expected == null || expected.isEmpty())
            return true;
        for (String name : expected)
        {
            if (name == null)
                continue;
            switch (name)
            {
                case "произвольный": //$NON-NLS-1$
                case "arbitrary": //$NON-NLS-1$
                case "any": //$NON-NLS-1$
                case "variant": //$NON-NLS-1$
                case "unknown": //$NON-NLS-1$
                    return true;
                default:
                    break;
            }
        }
        return false;
    }

    private static String formatTypeItem(TypeItem type)
    {
        if (type == null)
            return ""; //$NON-NLS-1$
        if (type instanceof DuallyNamedElement dually)
        {
            String ru = dually.getNameRu();
            if (ru != null && !ru.isEmpty())
                return ru;
        }
        String name = type.getName();
        return name != null ? name : ""; //$NON-NLS-1$
    }

    private static ActiveEditor resolveActiveBslEditor()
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
            BslXtextEditor bslEditor = GetRef.getActiveBslEditor(editor);
            if (bslEditor == null && page.getActivePart() instanceof IEditorPart activePart)
                bslEditor = GetRef.getActiveBslEditor(activePart);
            if (bslEditor == null)
                return null;
            IDocument document = bslEditor.getDocument();
            if (document == null)
                return null;
            ActiveEditor active = new ActiveEditor();
            active.document = document;
            active.caret = -1;
            active.fromExpressionField = false;
            ITextViewer viewer = bslEditor.getInternalSourceViewer();
            if (viewer != null)
            {
                active.caret = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
                active.widget = viewer.getTextWidget();
            }
            return active;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    /**
     * Документ и каретка для подсказки параметров: сначала поле выражения
     * (точка останова / инспектор), иначе активный редактор модуля. Иначе в диалоге
     * свойств слот аргумента считался по каретке модуля, а EDT {@code paramIndex}
     * зажат на последнем формальном — «?» для лишнего аргумента не появлялся.
     */
    private static ActiveEditor resolveParamHintEditor()
    {
        ActiveEditor fromField = activeFromExpressionField(BslExpressionField.focusedOrLastViewer());
        if (fromField != null)
            return fromField;
        return resolveActiveBslEditor();
    }

    private static ActiveEditor activeFromExpressionField(ITextViewer viewer)
    {
        if (viewer == null)
            return null;
        IDocument document = viewer.getDocument();
        if (document == null)
            return null;
        ActiveEditor active = new ActiveEditor();
        active.document = document;
        active.caret = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
        active.widget = viewer.getTextWidget();
        active.fromExpressionField = true;
        return active;
    }

    private static Iterable<?> asIterable(Object listeners)
    {
        if (listeners == null)
            return null;
        if (listeners instanceof Iterable<?> iterable)
            return iterable;
        Object array = Global.invoke(listeners, "getListeners"); //$NON-NLS-1$
        if (array instanceof Object[] objs)
        {
            List<Object> list = new ArrayList<>(objs.length);
            for (Object o : objs)
                list.add(o);
            return list;
        }
        return null;
    }

    private static String asString(Object value)
    {
        return value != null ? value.toString() : null;
    }

    private static String stripHtml(String html)
    {
        if (html == null || html.isEmpty())
            return ""; //$NON-NLS-1$
        String text = html
            .replaceAll("(?is)<br\\s*/?>", " ") //$NON-NLS-1$ //$NON-NLS-2$
            .replaceAll("(?is)</p>", " ") //$NON-NLS-1$ //$NON-NLS-2$
            .replaceAll("(?is)<[^>]+>", "") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&nbsp;", " ") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&#160;", " ") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&lt;", "<") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&gt;", ">") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&amp;", "&") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&quot;", "\"") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&#9660;", "") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&#9658;", "") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("▼", "") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("►", ""); //$NON-NLS-1$ //$NON-NLS-2$
        return text.replaceAll("\\s+", " ").trim(); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Имя типа от EDT ({@code toShortString}) может уже содержать сущности ({@code &lt;Имя регистра&gt;}).
     * Обычное экранирование превращает их в {@code &amp;lt;} и в подсказке видны литералы
     * "&amp;lt;" — сначала декодируем, потом экранируем один раз.
     */
    private static String escapeHtmlNormalized(String text)
    {
        if (text == null || text.isEmpty())
            return ""; //$NON-NLS-1$
        String decoded = text
            .replace("&lt;", "<") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&gt;", ">") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&quot;", "\"") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("&amp;", "&"); //$NON-NLS-1$ //$NON-NLS-2$
        return escapeHtml(decoded);
    }

    private static String escapeHtml(String text)
    {
        if (text == null || text.isEmpty())
            return ""; //$NON-NLS-1$
        return text
            .replace("&", "&amp;") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("<", "&lt;") //$NON-NLS-1$ //$NON-NLS-2$
            .replace(">", "&gt;") //$NON-NLS-1$ //$NON-NLS-2$
            .replace("\"", "&quot;"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Переносимое описание типа: объекты модели чужого редактора наружу не передаются. */
    record ParameterType(URI uri, String name)
    {
    }

    static List<ParameterType> expectedParameterTypes(com._1c.g5.v8.dt.bsl.model.Method method, String parameter)
    {
        return ForeignParamTypes.expected(method, parameter);
    }

    /**
     * Общий расчёт параметров чужого модуля для подсказки и автодополнения. Копия модуля
     * у вызывающего редактора не имеет рассчитанных состояний типов. Читаем модель открытого
     * редактора цели, иначе выполняем полный расчёт через ForeignModuleModel.
     */
    private static final class ForeignParamTypes
    {
        private static final String LOG = "param-hint-foreign-types"; //$NON-NLS-1$
        /** Типы и значение по умолчанию параметра — по одной модели целевого модуля. */
        record ParamInfo(String types, String defaultValue, List<ParameterType> expected, int index)
        {
        }

        /**
         * {@code uri#штамп#метод} → имя параметра (нижний регистр) → сведения. Штамп — документа
         * открытого редактора цели ({@code d…}, несохранённые правки), иначе файла ({@code f…}).
         */
        private static final Map<String, Map<String, ParamInfo>> RESULTS = new ConcurrentHashMap<>();
        private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();
        private record ExpectedRequest(IFile file, IXtextDocument document, String stamp, String key) {}
        private static final Map<String, ExpectedRequest> EXPECTED_REQUESTS = new ConcurrentHashMap<>();
        private static final Set<String> EXPECTED_UI = ConcurrentHashMap.newKeySet();

        /** Общий с подсказкой расчёт; UI выбирает живой документ, worker читает только готовый результат. */
        static List<ParameterType> expected(com._1c.g5.v8.dt.bsl.model.Method method, String parameter)
        {
            ParamInfo info = expectedInfo(method, parameter);
            return info != null ? info.expected() : null;
        }

        /** Готовые типы и дефолт из одного расчёта целевого модуля. */
        static ParamInfo expectedInfo(com._1c.g5.v8.dt.bsl.model.Method method, String parameter)
        {
            return expectedInfo(method, parameter, -1);
        }

        /** В mock-сигнатуре EDT имена могут быть Param1/Param2: позиция берётся из объявления цели. */
        static ParamInfo expectedInfo(com._1c.g5.v8.dt.bsl.model.Method method, String parameter, int index)
        {
            Resource resource = method.eResource();
            if (resource == null || resource.getURI() == null || method.getName() == null
                || resource instanceof BslResource bsl && bsl.isLinkedBatch() && BslCallingModules.names(method).isEmpty())
                return null;
            URI uri = resource.getURI().trimFragment();
            String methodName = method.getName();
            String target = uri + "#" + methodName.toLowerCase(Locale.ROOT); //$NON-NLS-1$
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed() && EXPECTED_UI.add(target))
                display.asyncExec(() -> {
                    try
                    {
                        IFile file = ForeignModuleModel.fileOf(uri);
                        if (file == null)
                            return;
                        IXtextDocument document = ForeignModuleModel.openDocument(file);
                        String stamp = ForeignModuleModel.stamp(file, document) + BslCallingModules.dependencyStamp(uri);
                        String key = uri + "#" + stamp + "#" + methodName.toLowerCase(Locale.ROOT); //$NON-NLS-1$ //$NON-NLS-2$
                        ExpectedRequest previous = EXPECTED_REQUESTS.put(target,
                            new ExpectedRequest(file, document, stamp, key));
                        if (!RESULTS.containsKey(key) && PENDING.add(key))
                            schedule(key, uri, file, methodName, document, null, null);
                        else if (RESULTS.containsKey(key) && (previous == null || !previous.key().equals(key)))
                        {
                            BslExpectedTypePremiums.hoverReceiverTargetReady(uri);
                            BslExpectedTypePremiums.foreignParameterTypesReady();
                        }
                    }
                    finally
                    {
                        EXPECTED_UI.remove(target);
                    }
                });
            ExpectedRequest request = EXPECTED_REQUESTS.get(target);
            Map<String, ParamInfo> ready = request != null
                && request.stamp().equals(ForeignModuleModel.stamp(request.file(), request.document())
                    + BslCallingModules.dependencyStamp(uri))
                ? RESULTS.get(request.key()) : null;
            ParamInfo info = null;
            if (ready != null)
            {
                if (index >= 0)
                    info = ready.values().stream().filter(value -> value.index() == index).findFirst().orElse(null);
                else
                    info = ready.get(parameter.toLowerCase(Locale.ROOT));
            }
            return info;
        }

        private ForeignParamTypes()
        {
        }

        /**
         * Готовые сведения о параметре или {@code null}; если расчёта для текущего состояния
         * целевого модуля ещё не было — запускает его. Только UI-поток.
         */
        static ParamInfo info(HoverContext ctx, String paramName)
        {
            if (ctx == null || paramName == null)
                return null;
            EObject documented = ctx.documentationMethod != null ? ctx.documentationMethod : ctx.method;
            com._1c.g5.v8.dt.bsl.model.Method source = ParameterSeeLinks.sourceMethod(documented);
            Resource resource = source != null ? source.eResource() : null;
            String methodName = source == null ? null : source.getName();
            URI origin = resource == null ? null : resource.getURI();
            if (origin == null && documented instanceof BslContextDefMethod exported && exported.getSourceUri() != null)
            {
                EObject context = exported instanceof BslContextDefMockMethod mock && mock.getContext() != null
                    ? mock.getContext() : exported;
                origin = exported.getSourceUri();
                if (origin.isRelative() && context.eResource() != null)
                    origin = origin.resolve(context.eResource().getURI());
                methodName = exported.getName();
            }
            if (origin == null || methodName == null)
            {
                // Сразу после правки модель вызова отстаёт и вызов под кареткой не найден:
                // берём ключ, запомненный на окне подсказки для этого же списка сигнатур.
                String kept = keptKey(ctx);
                Map<String, ParamInfo> ready = kept != null ? RESULTS.get(kept) : null;
                ParamInfo info = ready != null ? ready.get(paramName.toLowerCase(Locale.ROOT)) : null;
                return info;
            }
            URI uri = origin.trimFragment();
            // Пакетно связанный ресурс — модель самого редактора: типы уже рассчитаны штатно.
            if (resource instanceof BslResource bsl && bsl.isLinkedBatch() && BslCallingModules.names(source).isEmpty())
            {
                return null;
            }
            IFile file = ForeignModuleModel.fileOf(uri);
            if (file == null)
            {
                return null;
            }
            IXtextDocument document = ForeignModuleModel.openDocument(file);
            String stamp = ForeignModuleModel.stamp(file, document) + BslCallingModules.dependencyStamp(uri);
            String key = uri + "#" + stamp + "#" + methodName.toLowerCase(Locale.ROOT); //$NON-NLS-1$ //$NON-NLS-2$
            keepKey(ctx, key);
            Map<String, ParamInfo> ready = RESULTS.get(key);
            if (ready != null)
            {
                ParamInfo info = ready.get(paramName.toLowerCase(Locale.ROOT));
                return info;
            }
            if (PENDING.add(key))
            {
                schedule(key, uri, file, methodName, document, ctx.browser, ctx.pages);
            }
            return null;
        }

        /** Ключ расчёта для списка сигнатур открытой подсказки (как {@code keepStructureKeys}). */
        private record KeptKey(List<Object> pages, String key)
        {
        }

        private static final String KEPT_KEY_MARK = "tormozit.paramHintForeignTypesKey"; //$NON-NLS-1$

        private static void keepKey(HoverContext ctx, String key)
        {
            if (ctx.browser != null && !ctx.browser.isDisposed() && ctx.pages != null)
                ctx.browser.setData(KEPT_KEY_MARK, new KeptKey(ctx.pages, key));
        }

        private static String keptKey(HoverContext ctx)
        {
            if (ctx.browser == null || ctx.browser.isDisposed())
                return null;
            return ctx.browser.getData(KEPT_KEY_MARK) instanceof KeptKey kept && kept.pages() == ctx.pages
                ? kept.key() : null;
        }

        private static void schedule(String key, URI uri, IFile file, String methodName,
            IXtextDocument document, Browser browser, List<Object> pages)
        {
            Job job = new Job("Комфорт: типы параметров " + methodName) //$NON-NLS-1$
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    long start = System.nanoTime();
                    String source = null;
                    Map<String, ParamInfo> types = null;
                    try
                    {
                        ForeignModuleModel.Read<Map<String, ParamInfo>> read = ForeignModuleModel.read(
                            uri, file, document, resource -> typesOf(resource, methodName));
                        types = read.value();
                        source = read.source();
                    }
                    catch (Throwable error)
                    {
                    }
                    finally
                    {
                        RESULTS.put(key, types != null ? types : Collections.emptyMap());
                        PENDING.remove(key);
                    }
                    refresh(key, browser, pages);
                    BslExpectedTypePremiums.hoverReceiverTargetReady(uri);
                    Display display = Display.getDefault();
                    if (display != null && !display.isDisposed())
                        display.asyncExec(BslExpectedTypePremiums::foreignParameterTypesReady);
                    return Status.OK_STATUS;
                }
            };
            job.setSystem(true);
            job.setRule(ForeignModuleModel.SERIAL);
            job.schedule();
        }

        private static Map<String, ParamInfo> typesOf(Resource resource, String methodName)
        {
            var callingModulesMethod = resource != null && !resource.getContents().isEmpty()
                && resource.getContents().get(0) instanceof com._1c.g5.v8.dt.bsl.model.Module module
                ? module.allMethods().stream().filter(method -> methodName.equalsIgnoreCase(method.getName())
                    && !BslCallingModules.names(method).isEmpty()).findFirst().orElse(null)
                : null;
            if (callingModulesMethod == null || callingModulesMethod.getFormalParams().isEmpty())
                return typesOfInScope(resource, methodName);
            try (var scope = BslStructureInsertCommentTypes.interactiveTypes(() -> Thread.currentThread().isInterrupted()))
            {
                // Один проход собирает типы всех параметров. Готовый кэш нужен и без страницы документации EDT.
                BslStructureInsertCommentTypes.callingModuleParameterTypes(callingModulesMethod, 0);
                return typesOfInScope(resource, methodName);
            }
        }

        private static Map<String, ParamInfo> typesOfInScope(Resource resource, String methodName)
        {
            if (!(resource instanceof XtextResource xtext) || resource.getContents().isEmpty()
                || !(resource.getContents().get(0) instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                return null;
            for (com._1c.g5.v8.dt.bsl.model.Method method : module.allMethods())
            {
                if (!methodName.equalsIgnoreCase(method.getName()))
                    continue;
                IResourceServiceProvider rsp = xtext.getResourceServiceProvider();
                Object provider = rsp != null ? documentationProvider(rsp) : null;
                if (provider == null)
                    return null;
                Object group = Global.invoke(provider, "getHoverDocumentationPages", method, //$NON-NLS-1$
                    documentationLanguage(rsp));
                List<Object> pages = new ArrayList<>();
                FindMissSupport.collectContentAssistPages(group, pages);
                if (pages.isEmpty())
                    return null;
                Map<String, ParamInfo> types = new HashMap<>();
                if (Global.getField(pages.get(0), "params") instanceof List<?> params) //$NON-NLS-1$
                {
                    for (Object parameter : params)
                    {
                        String name = asString(Global.invoke(parameter, "getName")); //$NON-NLS-1$
                        if (name != null)
                        {
                            List<ParameterType> expected = new ArrayList<>();
                            List<TypeItem> callingTypes = List.of();
                            Set<String> nativeTypeNames = new java.util.HashSet<>();
                            int index = -1;
                            for (FormalParam formal : method.getFormalParams())
                                if (name.equalsIgnoreCase(formal.getName()))
                                {
                                    index = method.getFormalParams().indexOf(formal);
                                    List<TypeItem> items = BslMethodParameterTypes.fromComment(method, formal);
                                    if (items == null || items.isEmpty())
                                        items = TypeSystemUtil.getVariableTypesAfterModelObject(formal, formal);
                                    for (TypeItem item : items)
                                        nativeTypeNames.add(McoreUtil.getTypeName(item));
                                    callingTypes = BslStructureInsertCommentTypes.callingModuleParameterTypes(method, index);
                                    items = new ArrayList<>(items);
                                    for (TypeItem item : callingTypes)
                                        if (!items.contains(item))
                                            items.add(item);
                                    for (TypeItem item : items)
                                    {
                                        URI uri = EcoreUtil.getURI(item);
                                        expected.add(new ParameterType(uri != null && !uri.isRelative() ? uri : null,
                                            McoreUtil.getTypeName(item)));
                                    }
                                    break;
                                }
                            String typesHtml = formatParamContentTypesHtml(parameter);
                            if (!callingTypes.isEmpty())
                            {
                                String extra = callingTypes.stream().map(McoreUtil::getTypeName)
                                    .filter(java.util.Objects::nonNull).filter(type -> !nativeTypeNames.contains(type))
                                    .distinct().map(ParamHintHtmlModifier::escapeHtml)
                                    .collect(java.util.stream.Collectors.joining(", "));
                                if (!extra.isEmpty())
                                    typesHtml = typesHtml == null || typesHtml.isEmpty() ? extra : typesHtml + ", " + extra;
                            }
                            types.put(name.toLowerCase(Locale.ROOT), new ParamInfo(
                                typesHtml,
                                ParameterSeeLinks.defaultValueText(method, name), List.copyOf(expected), index));
                        }
                    }
                }
                return types;
            }
            return null;
        }

        /** Подсказка того же вызова ещё открыта — перерисовать текущий параметр штатным showPage. */
        private static void refresh(String key, Browser browser, List<Object> pages)
        {
            Display display = browser != null && !browser.isDisposed() ? browser.getDisplay() : null;
            if (display == null || display.isDisposed())
            {
                return;
            }
            display.asyncExec(() -> {
                if (browser.isDisposed() || !browser.isVisible())
                {
                    return;
                }
                HoverContext now = resolveHoverContext(browser);
                if (now == null || now.pages != pages || now.pageIndex < 0
                    || now.pageIndex >= now.pages.size())
                {
                    return;
                }
                int desired = now.currentArgIndex >= 0 ? now.currentArgIndex : now.paramIndex;
                Object params = Global.getField(now.pages.get(now.pageIndex), "params"); //$NON-NLS-1$
                int formalCount = params instanceof List<?> list ? list.size() : 0;
                if (desired < 0 || desired >= formalCount)
                {
                    return;
                }
                browser.setData(CURRENT_PARAM_INDEX_MARK, Integer.valueOf(desired));
                showPageKeepingCurrentBounds(now.parametersHover, now.pages,
                    now.pageIndex, desired);
            });
        }
    }

    static final class HoverContext
    {
        /** Браузер подсказки, по которому собран контекст; {@code null} — контекст не из подсказки. */
        Browser browser;
        Object parametersHover;
        Object input;
        List<Object> pages;
        int pageIndex;
        int paramIndex;
        int actualArgCount;
        List<String> actualArgTexts = Collections.emptyList();
        /** Слот аргумента у каретки (число запятых до неё); {@code -1} если неизвестен. */
        int currentArgIndex = -1;
        List<TypeItem> actualArgTypes = Collections.emptyList();
        Set<String> actualArgTypeNames = Collections.emptySet();
        Set<String> assignedParamNames = Collections.emptySet();
        boolean serverCall;
        Method method;
        /** Исходный BSL Method или экспортный BslContextDefMethod для документирующего комментария. */
        EObject documentationMethod;
        /** Тип {@code Новый Тип(...)} — для maxParams сигнатуры конструктора. */
        Type constructorType;
        String directive;
        /** Ключи из литерала {@code Новый Структура("а,б", …)}; {@code null} — не этот случай. */
        List<String> structureKeys;
        /** Типы ключей ссылками (ключ в нижнем регистре → HTML) — тип слота значения ключа (issue 888). */
        Map<String, String> structureKeyTypes;
        /** Вызов под кареткой найден в AST (поля выше заполнены из него). */
        boolean invocationFound;
    }

    private static final class ParamIndexAtCaret
    {
        final int caret;
        final int index;

        ParamIndexAtCaret(int caret, int index)
        {
            this.caret = caret;
            this.index = index;
        }
    }

    private static final class ParameterJumpTarget
    {
        final int argumentOffset;
        final int argumentEndOffset;
        final int slotStart;
        final int slotEnd;
        final int callEnd;
        final int minimumOffset;
        final int missingCommas;

        ParameterJumpTarget(int argumentOffset, int argumentEndOffset, int slotStart, int slotEnd,
            int callEnd, int minimumOffset, int missingCommas)
        {
            this.argumentOffset = argumentOffset;
            this.argumentEndOffset = argumentEndOffset;
            this.slotStart = slotStart;
            this.slotEnd = slotEnd;
            this.callEnd = callEnd;
            this.minimumOffset = minimumOffset;
            this.missingCommas = missingCommas;
        }
    }

    private static final class SelectedConstructorSignature
    {
        final IDocument document;
        final int caret;
        final List<String> paramNames;
        final long createdAt;

        SelectedConstructorSignature(IDocument document, int caret, List<String> paramNames,
            long createdAt)
        {
            this.document = document;
            this.caret = caret;
            this.paramNames = List.copyOf(paramNames);
            this.createdAt = createdAt;
        }
    }

    private static final class InvocationSnapshot
    {
        int actualArgCount;
        int currentArgIndex = -1;
        List<String> actualArgTexts = Collections.emptyList();
        List<TypeItem> actualArgTypes = Collections.emptyList();
        Set<String> actualArgTypeNames = Collections.emptySet();
        Set<String> assignedParamNames = Collections.emptySet();
        boolean serverCall;
        Method method;
        EObject documentationMethod;
        Type constructorType;
        String directive;
        List<String> structureKeys;
        Map<String, String> structureKeyTypes;
    }

    private static final class FindMissSupport
    {
        private static final String CA_PAGE =
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.IBslDocumentationContentAssistPage"; //$NON-NLS-1$

        private FindMissSupport() {}

        static void collectContentAssistPages(Object group, List<Object> out)
        {
            List<?> pages = pagesOf(group);
            if (pages == null || pages.isEmpty())
                return;
            Class<?> caClass = caPageClass();
            if (caClass == null)
                return;
            for (Object page : pages)
            {
                if (caClass.isInstance(page))
                    out.add(page);
            }
        }

        /**
         * Как EDT: {@code PlatformDocTreeNodeId.fromMethod(version, typeCode, methodCode)}
         * → {@code getPlatformDocumentationPage} → {@code getHoverPages()} (реальные CA).
         * Если у Method/Type {@code getCode()==-1} (часто у resolve из AST) —
         * переразрешаем через {@code getTypeItemByName} / дерево platform.doc по имени.
         */
        static void collectCaPagesFromMethodPlatformId(Object provider, Method method,
            String language, List<Object> out)
        {
            collectCaPagesFromMethodPlatformId(provider, method, language, out, null);
        }

        /**
         * @param contextResource ресурс редактора: у копии платформенного типа собственный ресурс может быть
         *            без load options, и {@code getTypeItemByName} падает NPE.
         */
        static void collectCaPagesFromMethodPlatformId(Object provider, Method method,
            String language, List<Object> out, Resource contextResource)
        {
            if (provider == null || method == null || out == null)
                return;
            String lang = language != null && !language.isBlank() ? language : "ru"; //$NON-NLS-1$
            int before = out.size();
            try
            {
                Type ownerType = ownerTypeOf(method);
                if (ownerType == null)
                {
                    // Глобальные методы лежат непосредственно в GeneralContextDef, не в Type.
                    // У части методов GlobalContext.type код -1: используем запись дерева документации.
                    if (method.eContainer() instanceof com._1c.g5.v8.dt.mcore.GeneralContextDef
                        && method.eResource() != null && method.eResource().getURI() != null
                        && method.eResource().getURI().isPlatformPlugin()
                        && "GlobalContext.type".equals(method.eResource().getURI().lastSegment()))
                    {
                        Object version = Global.invoke(provider, "getVersion", method); //$NON-NLS-1$
                        collectCaPagesFromDocTreeByName(provider, version, null,
                            method, lang, out);
                    }
                    return;
                }
                ClassLoader cl = provider.getClass().getClassLoader();
                Class<?> idClass = Class.forName(
                    "com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNodeId", true, cl); //$NON-NLS-1$
                java.lang.reflect.Method fromMethod = null;
                for (java.lang.reflect.Method m : idClass.getMethods())
                {
                    if ("fromMethod".equals(m.getName()) && m.getParameterCount() == 3) //$NON-NLS-1$
                    {
                        fromMethod = m;
                        break;
                    }
                }
                if (fromMethod == null)
                {
                    return;
                }
                Class<?> versionType = fromMethod.getParameterTypes()[0];
                Object version = Global.invoke(provider, "getVersion", method); //$NON-NLS-1$
                Object versionArg = coerceVersionArg(version, versionType);
                if (versionArg == null)
                {
                    return;
                }

                int typeCode = ownerType.getCode();
                int methodCode = method.getCode();
                if (typeCode <= 0 || methodCode <= 0)
                {
                    int[] resolved = resolvePlatformCodes(provider, method, ownerType,
                        contextResource);
                    if (resolved != null)
                    {
                        typeCode = resolved[0];
                        methodCode = resolved[1];
                    }
                }

                if (typeCode > 0 && methodCode > 0)
                {
                    Object nodeId;
                    try
                    {
                        nodeId = fromMethod.invoke(null, versionArg, Integer.valueOf(typeCode),
                            Integer.valueOf(methodCode));
                    }
                    catch (Exception ex)
                    {
                        nodeId = null;
                    }
                    if (nodeId != null
                        && tryCollectCaFromPlatformNode(provider, nodeId, versionArg, lang, out)
                        && out.size() > before)
                    {
                        return;
                    }
                }

                // Запасной путь: дерево platform.doc по именам владельца/метода
                if (collectCaPagesFromDocTreeByName(provider, versionArg, ownerType, method, lang,
                    out) && out.size() > before)
                {
                    return;
                }
            }
            catch (Exception ignored)
            {
            }
        }

        /** @return int[]{typeCode, methodCode} или null */
        private static int[] resolvePlatformCodes(Object provider, Method method, Type ownerType,
            Resource contextResource)
        {
            try
            {
                Resource res = contextResource != null ? contextResource : method.eResource();
                if (res == null)
                    res = ownerType.eResource();
                String[] typeNames = {
                    ownerType.getNameRu(), ownerType.getName()
                };
                String methodRu = method.getNameRu();
                String methodEn = method.getName();
                for (String typeName : typeNames)
                {
                    if (typeName == null || typeName.isBlank())
                        continue;
                    Object item = Global.invoke(provider, "getTypeItemByName", typeName, res); //$NON-NLS-1$
                    if (!(item instanceof Type platformType) || platformType.getCode() <= 0)
                        continue;
                    Object ctx = platformType.getContextDef();
                    if (ctx == null)
                        continue;
                    Object all = Global.invoke(ctx, "allMethods"); //$NON-NLS-1$
                    if (!(all instanceof List<?> methods))
                        all = Global.invoke(ctx, "getMethods"); //$NON-NLS-1$
                    if (!(all instanceof List<?> methodList))
                        continue;
                    for (Object raw : methodList)
                    {
                        if (!(raw instanceof Method cand) || cand.getCode() <= 0)
                            continue;
                        if (methodNameMatches(cand, methodRu, methodEn))
                            return new int[] { platformType.getCode(), cand.getCode() };
                    }
                }
                // compositeId типа как запасной typeCode
                Object composite = ownerType.getCompositeId();
                if (composite != null)
                {
                    Object idObj = Global.invoke(composite, "getId"); //$NON-NLS-1$
                    if (idObj instanceof Integer id && id.intValue() > 0 && method.getCode() > 0)
                        return new int[] { id.intValue(), method.getCode() };
                }
            }
            catch (Exception ignored)
            {
            }
            return null;
        }

        private static boolean methodNameMatches(Method cand, String ru, String en)
        {
            if (cand == null)
                return false;
            String cRu = cand.getNameRu();
            String cEn = cand.getName();
            if (ru != null && !ru.isBlank() && ru.equalsIgnoreCase(cRu))
                return true;
            if (en != null && !en.isBlank() && en.equalsIgnoreCase(cEn))
                return true;
            if (ru != null && !ru.isBlank() && ru.equalsIgnoreCase(cEn))
                return true;
            if (en != null && !en.isBlank() && en.equalsIgnoreCase(cRu))
                return true;
            return false;
        }

        private static boolean tryCollectCaFromPlatformNode(Object provider, Object nodeId,
            Object versionArg, String lang, List<Object> out)
        {
            try
            {
                Object viewPage = Global.invoke(provider, "getPlatformDocumentationPage", //$NON-NLS-1$
                    nodeId, versionArg, lang);
                if (viewPage == null)
                    return false;
                String viewCls = viewPage.getClass().getName();
                if (viewCls != null && viewCls.indexOf("ErrorBslDocumentationPage") >= 0) //$NON-NLS-1$
                {
                    String link = asString(Global.invoke(viewPage, "getLink")); //$NON-NLS-1$
                    if (link == null || link.isBlank())
                        link = extractLinkFromErrorEntries(viewPage);
                    if (link != null && !link.isBlank())
                    {
                        Object byLink = Global.invoke(provider, "getHoverDocumentationPages", //$NON-NLS-1$
                            link, lang);
                        int before = out.size();
                        collectContentAssistPages(byLink, out);
                        return out.size() > before;
                    }
                    return false;
                }
                int before = out.size();
                collectCaFromViewOrHoverPage(viewPage, out);
                return out.size() > before;
            }
            catch (Exception ex)
            {
                return false;
            }
        }

        private static boolean collectCaPagesFromDocTreeByName(Object provider, Object versionArg,
            Type ownerType, Method method, String lang, List<Object> out)
        {
            try
            {
                Object docProv = Global.getField(provider, "platformDocumentationProvider"); //$NON-NLS-1$
                if (docProv == null)
                    return false;
                Object tree = Global.invoke(docProv, "getTree", versionArg); //$NON-NLS-1$
                if (tree == null)
                    return false;
                Object root = Global.invoke(tree, "getRootNode"); //$NON-NLS-1$
                if (root == null)
                    return false;
                // Названия раздела подтверждены в platform-doc/satree.xml.
                String[] typeNames = ownerType != null
                    ? new String[] { ownerType.getNameRu(), ownerType.getName() }
                    : new String[] { "Глобальный контекст", "Global context" };
                String[] methodNames = { method.getNameRu(), method.getName() };
                Object typeNode = findDocTreeNodeByNames(root, typeNames, 0, 12);
                if (typeNode == null)
                    return false;
                Object methodNode = findDocTreeMethodNode(typeNode, methodNames);
                if (methodNode == null)
                    return false;
                Object nodeId = Global.invoke(methodNode, "getId"); //$NON-NLS-1$
                if (nodeId != null
                    && tryCollectCaFromPlatformNode(provider, nodeId, versionArg, lang, out))
                    return true;
                String path = asString(Global.invoke(methodNode, "getPath")); //$NON-NLS-1$
                if (path != null && !path.isBlank())
                {
                    int before = out.size();
                    Object byPath = Global.invoke(provider, "getHoverDocumentationPages", //$NON-NLS-1$
                        path, lang);
                    collectContentAssistPages(byPath, out);
                    return out.size() > before;
                }
            }
            catch (Exception ex)
            {
            }
            return false;
        }

        private static Object findDocTreeMethodNode(Object typeNode, String[] methodNames)
        {
            if (typeNode == null)
                return null;
            Object direct = findDocTreeNodeByNames(typeNode, methodNames, 0, 4);
            if (direct != null)
                return direct;
            Object children = Global.invoke(typeNode, "getChildren"); //$NON-NLS-1$
            if (!(children instanceof Iterable<?> it))
                return null;
            for (Object child : it)
            {
                if (child == null)
                    continue;
                String nameRu = asString(Global.invoke(child, "getName", "ru")); //$NON-NLS-1$ //$NON-NLS-2$
                String nameEn = asString(Global.invoke(child, "getName", "en")); //$NON-NLS-1$ //$NON-NLS-2$
                String elem = asString(Global.invoke(child, "getElementName", Boolean.TRUE)); //$NON-NLS-1$
                if (isMethodsFolderName(nameRu) || isMethodsFolderName(nameEn)
                    || isMethodsFolderName(elem))
                {
                    Object under = findDocTreeNodeByNames(child, methodNames, 0, 3);
                    if (under != null)
                        return under;
                }
            }
            return null;
        }

        private static boolean isMethodsFolderName(String name)
        {
            if (name == null || name.isBlank())
                return false;
            return "methods".equalsIgnoreCase(name) //$NON-NLS-1$
                || "методы".equalsIgnoreCase(name) //$NON-NLS-1$
                || name.toLowerCase().contains("method"); //$NON-NLS-1$
        }

        private static Object findDocTreeNodeByNames(Object node, String[] names, int depth,
            int maxDepth)
        {
            if (node == null || names == null || depth > maxDepth)
                return null;
            String nameRu = asString(Global.invoke(node, "getName", "ru")); //$NON-NLS-1$ //$NON-NLS-2$
            String nameEn = asString(Global.invoke(node, "getName", "en")); //$NON-NLS-1$ //$NON-NLS-2$
            String elem = asString(Global.invoke(node, "getElementName", Boolean.TRUE)); //$NON-NLS-1$
            for (String want : names)
            {
                if (want == null || want.isBlank())
                    continue;
                if (want.equalsIgnoreCase(nameRu) || want.equalsIgnoreCase(nameEn)
                    || want.equalsIgnoreCase(elem))
                    return node;
            }
            Object children = Global.invoke(node, "getChildren"); //$NON-NLS-1$
            if (!(children instanceof Iterable<?> it))
                return null;
            for (Object child : it)
            {
                Object hit = findDocTreeNodeByNames(child, names, depth + 1, maxDepth);
                if (hit != null)
                    return hit;
            }
            return null;
        }

        /** Version из provider и тип параметра fromMethod могут быть с разных CL. */
        private static Object coerceVersionArg(Object version, Class<?> versionType)
        {
            if (versionType == null)
                return version;
            if (version != null && versionType.isInstance(version))
                return version;
            try
            {
                if (version != null && versionType.isEnum())
                {
                    String name = version instanceof Enum<?> e ? e.name() : String.valueOf(version);
                    @SuppressWarnings({ "unchecked", "rawtypes" })
                    Object asEnum = Enum.valueOf((Class) versionType, name);
                    return asEnum;
                }
                java.lang.reflect.Field latest = versionType.getField("LATEST"); //$NON-NLS-1$
                return latest.get(null);
            }
            catch (Exception ignored)
            {
            }
            return version;
        }

        private static String extractLinkFromErrorEntries(Object errorPage)
        {
            if (errorPage == null)
                return null;
            try
            {
                Object entries = Global.getField(errorPage, "entries"); //$NON-NLS-1$
                if (!(entries instanceof List<?> list))
                    return null;
                for (Object entry : list)
                {
                    if (entry == null)
                        continue;
                    String key = asString(Global.invoke(entry, "getKey")); //$NON-NLS-1$
                    String value = asString(Global.invoke(entry, "getValue")); //$NON-NLS-1$
                    if (value != null && (value.contains(".html") || value.contains("v8help:") //$NON-NLS-1$ //$NON-NLS-2$
                        || value.contains("SyntaxHelper"))) //$NON-NLS-1$
                        return value.trim();
                    if (key != null && (key.contains("link") || key.contains("path") //$NON-NLS-1$ //$NON-NLS-2$
                        || key.contains("page")) && value != null && !value.isBlank()) //$NON-NLS-1$
                        return value.trim();
                }
                String description = asString(Global.getField(errorPage, "description")); //$NON-NLS-1$
                if (description != null && description.contains(".html")) //$NON-NLS-1$
                    return description.trim();
            }
            catch (Exception ignored)
            {
            }
            return null;
        }

        private static Type ownerTypeOf(Method method)
        {
            if (method == null)
                return null;
            for (EObject cur = method.eContainer(); cur != null; cur = cur.eContainer())
            {
                if (cur instanceof Type type)
                    return type;
            }
            return null;
        }

        /**
         * EDT для части платформенных Method отдаёт {@code ErrorBslDocumentationPage}
         * вместо CA. Достаём реальные CA: link → platformId/view → hoverPages.
         * Исключения глотаем — иначе NPE в resolveHover валит весь fallback.
         */
        static void recoverCaPagesFromErrorGroup(Object provider, Object group, String language,
            List<Object> out)
        {
            if (provider == null || out == null)
                return;
            List<?> pages = pagesOf(group);
            if (pages == null || pages.isEmpty())
                return;
            String lang = language != null && !language.isBlank() ? language : "ru"; //$NON-NLS-1$
            int before = out.size();
            for (Object page : pages)
            {
                if (page == null)
                    continue;
                String cls = page.getClass().getName();
                if (cls == null || cls.indexOf("ErrorBslDocumentationPage") < 0) //$NON-NLS-1$
                    continue;
                try
                {
                    String link = asString(Global.invoke(page, "getLink")); //$NON-NLS-1$
                if (link == null || link.isBlank())
                    link = extractLinkFromErrorEntries(page);
                if (link != null && !link.isBlank())
                {
                    try
                    {
                        Object byLink = Global.invoke(provider, "getHoverDocumentationPages", //$NON-NLS-1$
                            link, lang);
                        collectContentAssistPages(byLink, out);
                        if (out.size() > before)
                        {
                            return;
                        }
                    }
                    catch (Exception ex)
                    {
                    }
                    // resolveHover внутри EDT делает link.lastIndexOf — только при non-null link
                    try
                    {
                        // временно подставим link в Error, если поле пустое
                        if (asString(Global.invoke(page, "getLink")) == null //$NON-NLS-1$
                            || asString(Global.invoke(page, "getLink")).isBlank()) //$NON-NLS-1$
                            Global.setFieldForce(page, "link", link); //$NON-NLS-1$
                        Object resolved = Global.invoke(provider,
                            "resolveHoverDocumentationPages", page, lang); //$NON-NLS-1$
                        collectContentAssistPages(resolved, out);
                        if (out.size() > before)
                        {
                            return;
                        }
                    }
                    catch (Exception ex)
                    {
                    }
                }
                // 2) platformId → MethodLike view → getHoverPages() = реальные CA
                Object platformId = Global.invoke(page, "getPlatformId"); //$NON-NLS-1$
                if (platformId == null)
                    platformId = Global.getField(page, "nodeId"); //$NON-NLS-1$
                Object version = Global.invoke(page, "getVersion"); //$NON-NLS-1$
                if (platformId != null)
                {
                    try
                    {
                        Object viewPage = Global.invoke(provider, "getPlatformDocumentationPage", //$NON-NLS-1$
                            platformId, version, lang);
                        collectCaFromViewOrHoverPage(viewPage, out);
                        if (out.size() > before)
                        {
                            return;
                        }
                    }
                    catch (Exception ex)
                    {
                    }
                }
                }
                catch (Exception ex)
                {
                }
            }
        }

        /** View-страницы Method (не Error) → CA через {@code getHoverPages()}. */
        static void collectCaFromViewDocumentation(Object provider, Method method, String language,
            List<Object> out)
        {
            if (provider == null || method == null || out == null)
                return;
            String lang = language != null && !language.isBlank() ? language : "ru"; //$NON-NLS-1$
            int before = out.size();
            try
            {
                Object viewGroup = Global.invoke(provider, "getViewDocumentationPages", //$NON-NLS-1$
                    method, lang);
                List<?> pages = pagesOf(viewGroup);
                if (pages == null || pages.isEmpty())
                    return;
                for (Object page : pages)
                {
                    if (page == null)
                        continue;
                    String cls = page.getClass().getName();
                    if (cls != null && cls.indexOf("ErrorBslDocumentationPage") >= 0) //$NON-NLS-1$
                        continue;
                    collectCaFromViewOrHoverPage(page, out);
                }
            }
            catch (Exception ex)
            {
            }
        }

        private static void collectCaFromViewOrHoverPage(Object page, List<Object> out)
        {
            if (page == null || out == null)
                return;
            Class<?> caClass = caPageClass();
            if (caClass != null && caClass.isInstance(page))
            {
                out.add(page);
                return;
            }
            Object hoverPages = Global.invoke(page, "getHoverPages"); //$NON-NLS-1$
            if (!(hoverPages instanceof List<?> list) || list.isEmpty())
                return;
            if (caClass == null)
                return;
            for (Object hover : list)
            {
                if (caClass.isInstance(hover))
                    out.add(hover);
            }
        }

        static void collectSyntheticCaPages(Object provider, Method method, String language,
            List<Object> out)
        {
            if (method == null || out == null)
                return;
            EList<ParamSet> sets = method.getParamSet();
            if (sets == null || sets.isEmpty())
                return;
            try
            {
                Class<?> localeClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationLocale"); //$NON-NLS-1$
                Class<?> viewPageClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.MethodLikeBslDocumentationPage"); //$NON-NLS-1$
                Class<?> setPageClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.MethodLikeParamSetBslDocumentationPage"); //$NON-NLS-1$
                Class<?> paramContentClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.ParamContent"); //$NON-NLS-1$
                Class<?> valueContentClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.ValueContent"); //$NON-NLS-1$
                Class<?> versionClass = Class.forName(
                    "com._1c.g5.v8.dt.platform.version.Version"); //$NON-NLS-1$
                Class<?> typeGroupClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.TypeGroupContent"); //$NON-NLS-1$
                Class<?> footnoteClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.Footnote"); //$NON-NLS-1$
                Class<?> pageRefClass = Class.forName(
                    "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.IPageReference"); //$NON-NLS-1$

                String lang = language != null && !language.isBlank() ? language : "ru"; //$NON-NLS-1$
                boolean ru = "ru".equalsIgnoreCase(lang); //$NON-NLS-1$
                Object locale = null;
                if (provider != null)
                {
                    Object localeProvider = Global.getField(provider, "localeProvider"); //$NON-NLS-1$
                    if (localeProvider != null)
                        locale = Global.invoke(localeProvider, "getLocale", lang); //$NON-NLS-1$
                }
                if (locale == null)
                {
                    locale = localeClass.getConstructor(String.class, String.class, boolean.class)
                        .newInstance(lang, ru ? "Русский" : "English", Boolean.valueOf(ru)); //$NON-NLS-1$ //$NON-NLS-2$
                }
                Object version = provider != null
                    ? Global.invoke(provider, "getVersion", method) //$NON-NLS-1$
                    : null;
                if (version == null)
                    version = versionClass.getField("LATEST").get(null); //$NON-NLS-1$

                String nameRu = method.getNameRu();
                String nameEn = method.getName();
                String display = ru
                    ? (nameRu != null && !nameRu.isEmpty() ? nameRu : nameEn)
                    : (nameEn != null && !nameEn.isEmpty() ? nameEn : nameRu);
                if (display == null)
                    display = ""; //$NON-NLS-1$

                // kind = ключ LocalizedConstants (function/procedure), не язык
                String kind = method.isRetVal() ? "function" : "procedure"; //$NON-NLS-1$
                Object viewPage = viewPageClass
                    .getConstructor(localeClass, String.class, versionClass, String.class)
                    .newInstance(locale, null, version, kind);
                Global.invoke(viewPage, "setName", //$NON-NLS-1$
                    nameRu != null ? nameRu : display,
                    nameEn != null ? nameEn : display);

                // Владелец для comfort-заголовка (resolveHeadingOwner → container)
                String ownerName = ownerNameFromMethod(method, ru);
                if (ownerName != null && !ownerName.isEmpty())
                {
                    Object ownerRef = newPlainPageReference(pageRefClass, ownerName);
                    if (ownerRef != null)
                        Global.invoke(viewPage, "setContainer", ownerRef); //$NON-NLS-1$
                }

                Resource methodResource = method.eResource();
                Object returnedValue = buildSyntheticValueContent(provider, method.getRetValType(),
                    methodResource, version, ru, valueContentClass, typeGroupClass, footnoteClass,
                    pageRefClass);
                if (returnedValue != null)
                    Global.invoke(viewPage, "setReturnedValue", returnedValue); //$NON-NLS-1$

                int added = 0;
                for (ParamSet set : sets)
                {
                    if (set == null || set.getParams() == null || set.getParams().isEmpty())
                        continue;
                    Object setPage = setPageClass.getConstructor(viewPageClass).newInstance(viewPage);
                    Global.invoke(setPage, "setName", display); //$NON-NLS-1$
                    Global.invoke(setPage, "setCode", Integer.valueOf(set.getCode())); //$NON-NLS-1$

                    List<Object> paramContents = new ArrayList<>();
                    for (Object rawParam : set.getParams())
                    {
                        if (!(rawParam instanceof Parameter parameter))
                            continue;
                        String pRu = parameter.getNameRu();
                        String pEn = parameter.getName();
                        String pName = ru
                            ? (pRu != null && !pRu.isEmpty() ? pRu : pEn)
                            : (pEn != null && !pEn.isEmpty() ? pEn : pRu);
                        if (pName == null)
                            pName = ""; //$NON-NLS-1$

                        Object value = buildSyntheticValueContent(provider, parameter.getType(),
                            methodResource, version, ru, valueContentClass, typeGroupClass,
                            footnoteClass, pageRefClass);
                        if (value == null)
                        {
                            value = valueContentClass
                                .getConstructor(String.class, List.class)
                                .newInstance("", Collections.emptyList()); //$NON-NLS-1$
                        }
                        Object paramContent = paramContentClass
                            .getConstructor(String.class, valueContentClass, String.class,
                                Boolean.class, Boolean.class)
                            .newInstance(pName, value, null, Boolean.FALSE, null);
                        paramContents.add(paramContent);
                    }
                    Global.invoke(setPage, "setParams", paramContents); //$NON-NLS-1$
                    out.add(setPage);
                    added++;
                }
            }
            catch (Exception ex)
            {
                Throwable cause = ex instanceof java.lang.reflect.InvocationTargetException ite
                    && ite.getCause() != null ? ite.getCause() : ex;
            }
        }

        private static String ownerNameFromMethod(Method method, boolean ru)
        {
            if (method == null)
                return null;
            for (EObject cur = method.eContainer(); cur != null; cur = cur.eContainer())
            {
                if (cur instanceof TypeItem typeItem)
                {
                    String name = typeItem.getNameRu();
                    if (!ru || name == null || name.isEmpty())
                        name = typeItem.getName();
                    if (name != null && !name.isEmpty())
                        return name;
                }
                if (cur instanceof DuallyNamedElement dually)
                {
                    String name = dually.getNameRu();
                    if (!ru || name == null || name.isEmpty())
                        name = dually.getName();
                    if (name != null && !name.isEmpty())
                        return name;
                }
            }
            return null;
        }

        private static Object buildSyntheticValueContent(Object provider, EList<TypeItem> types,
            Resource resource, Object version, boolean ru, Class<?> valueContentClass,
            Class<?> typeGroupClass, Class<?> footnoteClass, Class<?> pageRefClass)
            throws Exception
        {
            if (types == null || types.isEmpty())
                return null;
            List<Object> refs = new ArrayList<>();
            for (TypeItem typeItem : types)
            {
                if (typeItem == null)
                    continue;
                String typeName = typeItem.getNameRu();
                if (!ru || typeName == null || typeName.isEmpty())
                    typeName = typeItem.getName();
                if (typeName == null || typeName.isEmpty())
                    continue;
                Object ref = null;
                if (provider != null)
                {
                    try
                    {
                        ref = Global.invoke(provider, "convertTypeItemToReference", //$NON-NLS-1$
                            typeItem, resource, Boolean.TRUE, version, Boolean.valueOf(ru));
                    }
                    catch (Exception ignored)
                    {
                    }
                }
                if (ref == null)
                    ref = newPlainPageReference(pageRefClass, typeName);
                if (ref != null)
                    refs.add(ref);
            }
            if (refs.isEmpty())
                return null;
            Object group = typeGroupClass
                .getConstructor(String.class, List.class, footnoteClass)
                .newInstance(null, refs, null);
            return valueContentClass
                .getConstructor(String.class, List.class)
                .newInstance(null, Collections.singletonList(group));
        }

        private static Object newPlainPageReference(Class<?> pageRefClass, String name)
        {
            if (pageRefClass == null || name == null)
                return null;
            final String label = name;
            return java.lang.reflect.Proxy.newProxyInstance(
                pageRefClass.getClassLoader(),
                new Class<?>[] { pageRefClass },
                (proxy, method, args) ->
                {
                    String m = method.getName();
                    if ("toShortString".equals(m) || "toFullString".equals(m) //$NON-NLS-1$ //$NON-NLS-2$
                        || "toString".equals(m)) //$NON-NLS-1$
                        return label;
                    if ("getHref".equals(m)) //$NON-NLS-1$
                        return null;
                    if ("hashCode".equals(m)) //$NON-NLS-1$
                        return Integer.valueOf(System.identityHashCode(proxy));
                    if ("equals".equals(m)) //$NON-NLS-1$
                        return Boolean.valueOf(proxy == args[0]);
                    Class<?> rt = method.getReturnType();
                    if (rt == boolean.class)
                        return Boolean.FALSE;
                    if (rt == int.class)
                        return Integer.valueOf(0);
                    return null;
                });
        }

        private static List<?> pagesOf(Object group)
        {
            Object pages = Global.invoke(group, "getPages"); //$NON-NLS-1$
            return pages instanceof List<?> list ? list : null;
        }

        private static Class<?> caPageClass()
        {
            try
            {
                return Class.forName(CA_PAGE);
            }
            catch (Exception ex)
            {
                return null;
            }
        }
    }

    /**
     * Сохранённый размер окна подсказки в настройках EDT
     * ({@code PARAMETERS_HOVER_INFO_CONTROL_SETTINGS} в {@code dialog_settings.xml}
     * бандла {@code com._1c.g5.v8.dt.bsl.ui}).
     * <p>
     * Это корень «гигантского окна». {@code ParametersHoverInfoControl.saveBounds()} при
     * закрытии подсказки пишет туда её фактический размер, а {@code loadBounds()} при
     * каждом {@code updateSize()} возвращает его обратно. Стоит окну один раз раздуться
     * (непрогретый WebView2) — гигант попадает в настройки и раздувает окно уже всегда,
     * в том числе на каждой смене активного параметра: в логе 13.09.2026
     * {@code saved=1920x1011}, и окно прыгало к этому размеру после каждой запятой.
     * <p>
     * Поэтому гигант в настройках не оставляем — ни при старте, ни при закрытии окна.
     * Размер, выставленный пользователем вручную, гигантом не считается и сохраняется
     * как прежде.
     */
    private static final class SavedBounds
    {
        private static final String PREF_WIDTH = "paramHint.window.width"; //$NON-NLS-1$
        private static final String PREF_HEIGHT = "paramHint.window.height"; //$NON-NLS-1$
        private static ScopedPreferenceStore preferences;
        private static Point rememberedSize;
        private static boolean restored;
        private static final String BSL_UI_PLUGIN =
            "com._1c.g5.v8.dt.internal.bsl.ui.BslUiPlugin"; //$NON-NLS-1$
        /** Последний размер, посчитанный самим EDT по шрифту подсказки. */
        private static volatile Point lastSane;
        /** Секция настроек, добытая у окна подсказки: пакет плагина EDT внутренний. */
        private static volatile Object cachedSection;

        private SavedBounds()
        {
        }

        private static ScopedPreferenceStore preferences()
        {
            if (preferences == null)
                preferences = new ScopedPreferenceStore(InstanceScope.INSTANCE, Activator.PLUGIN_ID);
            return preferences;
        }

        static boolean isSectionKnown()
        {
            return cachedSection != null;
        }

        static boolean isRemembered(Point size)
        {
            return rememberedSize != null && rememberedSize.equals(size);
        }

        static void restoreSize(Object hover)
        {
            if (rememberedSize == null)
                return;
            Object control = Global.invoke(hover, "getControl"); //$NON-NLS-1$
            if (control != null)
            {
                Global.invokeVoid(control, "setSize", //$NON-NLS-1$
                    Integer.valueOf(rememberedSize.x), Integer.valueOf(rememberedSize.y));
            }
        }

        /** Синхронная запись переживает закрытие EDT с открытой подсказкой. */
        static void remember(Object hover, Shell shell)
        {
            try
            {
                if (shell.isDisposed())
                    return;
                Object control = Global.invoke(hover, "getControl"); //$NON-NLS-1$
                Object bounds = control != null ? Global.invoke(control, "getBounds") : null; //$NON-NLS-1$
                Point size = bounds instanceof Rectangle rectangle
                    ? new Point(rectangle.width, rectangle.height) : shell.getSize();
                if (size.x <= 0 || size.y <= 0)
                    return;
                rememberedSize = size;
                ScopedPreferenceStore store = preferences();
                store.setValue(PREF_WIDTH, size.x);
                store.setValue(PREF_HEIGHT, size.y);
                store.save();
                Object section = section(hover);
                if (section != null)
                {
                    Global.invoke(section, "put", HOVER_BOUNDS_WIDTH, String.valueOf(size.x)); //$NON-NLS-1$
                    Global.invoke(section, "put", HOVER_BOUNDS_HEIGHT, String.valueOf(size.y)); //$NON-NLS-1$
                }
            }
            catch (Exception | LinkageError ex)
            {
            }
        }

        /**
         * @param hover {@code ParametersHoverInfoControl}, если он уже есть: у него же
         *            берём и секцию настроек, и размер, посчитанный EDT по шрифту
         *            ({@code computeSizeConstraints}); при {@code null} — последние
         *            известные или запасные
         */
        static void repair(Object hover)
        {
            try
            {
                Object infoControl = hover != null
                    ? Global.invoke(hover, "getControl") : null; //$NON-NLS-1$
                Point def = infoControl != null ? computeParamHintDefaultSize(infoControl) : null;
                if (def != null && def.x > 0 && def.y > 0)
                    lastSane = def;
                Object section = section(hover);
                if (section == null)
                    return;
                if (!restored)
                {
                    ScopedPreferenceStore store = preferences();
                    int width = store.getInt(PREF_WIDTH);
                    int height = store.getInt(PREF_HEIGHT);
                    if (width > 0 && height > 0)
                    {
                        rememberedSize = new Point(width, height);
                        Global.invoke(section, "put", HOVER_BOUNDS_WIDTH, String.valueOf(width)); //$NON-NLS-1$
                        Global.invoke(section, "put", HOVER_BOUNDS_HEIGHT, String.valueOf(height)); //$NON-NLS-1$
                    }
                    restored = true;
                }
                Point stored = read(section);
                if (stored == null)
                    return;
                Point sane = def != null ? def : lastSane != null ? lastSane : HOVER_FALLBACK_SIZE;
                Rectangle monitor = primaryMonitorClient();
                if (!isGiantParamHintSize(stored, sane, monitor))
                    return;
                // Размер пользователя важнее расчётного: гигант сюда пишет штатный
                // saveBounds непоказанного окна, а не пользователь.
                Point fixed = clampParamHintToMonitor(
                    rememberedSize != null ? rememberedSize : sane, monitor);
                if (fixed == null || fixed.x <= 0 || fixed.y <= 0)
                    fixed = sane;
                Global.invoke(section, "put", HOVER_BOUNDS_WIDTH, String.valueOf(fixed.x)); //$NON-NLS-1$
                Global.invoke(section, "put", HOVER_BOUNDS_HEIGHT, String.valueOf(fixed.y)); //$NON-NLS-1$
            }
            catch (Exception | LinkageError ex)
            {
            }
        }

        private static Object section(Object hover)
        {
            if (hover != null)
            {
                // Свой же приватный getBoundsSettings() — не зависит от видимости
                // внутреннего пакета плагина EDT.
                Object own = Global.invoke(hover, "getBoundsSettings"); //$NON-NLS-1$
                if (own != null)
                {
                    cachedSection = own;
                    return own;
                }
            }
            Object known = cachedSection;
            if (known != null)
                return known;
            try
            {
                Class<?> pluginClass = Class.forName(BSL_UI_PLUGIN);
                Object plugin = Global.invoke(pluginClass, "getInstance"); //$NON-NLS-1$
                if (plugin == null)
                    return null;
                Object settings = Global.invoke(plugin, "getDialogSettings"); //$NON-NLS-1$
                if (settings == null)
                    return null;
                Object section = Global.invoke(settings, "getSection", HOVER_BOUNDS_SECTION); //$NON-NLS-1$
                // Восстановить до первого показа, даже если EDT ещё не создала свою секцию.
                if (section == null && preferences().contains(PREF_WIDTH) && preferences().contains(PREF_HEIGHT))
                    section = Global.invoke(settings, "addNewSection", HOVER_BOUNDS_SECTION); //$NON-NLS-1$
                if (section != null)
                    cachedSection = section;
                return section;
            }
            catch (Exception | LinkageError ignored)
            {
                return null;
            }
        }

        private static Point read(Object section)
        {
            String width = asString(Global.invoke(section, "get", HOVER_BOUNDS_WIDTH)); //$NON-NLS-1$
            String height = asString(Global.invoke(section, "get", HOVER_BOUNDS_HEIGHT)); //$NON-NLS-1$
            if (width == null || height == null)
                return null;
            try
            {
                return new Point(Integer.parseInt(width.trim()), Integer.parseInt(height.trim()));
            }
            catch (NumberFormatException ignored)
            {
                return null;
            }
        }

        private static Rectangle primaryMonitorClient()
        {
            Display display = Display.getCurrent();
            if (display == null || display.isDisposed())
                return null;
            Monitor monitor = display.getPrimaryMonitor();
            return monitor != null ? monitor.getClientArea() : null;
        }
    }

    private static final class ActiveEditor
    {
        IDocument document;
        int caret;
        StyledText widget;
        /** {@code true}, если документ/каретка взяты из поля выражения, не из модуля. */
        boolean fromExpressionField;
    }
}
