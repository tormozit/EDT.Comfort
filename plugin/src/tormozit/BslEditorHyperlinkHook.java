package tormozit;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.eclipse.core.filebuffers.FileBuffers;
import org.eclipse.core.filebuffers.LocationKind;
import org.eclipse.core.resources.IContainer;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.jobs.ISchedulingRule;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListenerWithChecks;
import org.eclipse.core.commands.IHandler;
import org.eclipse.core.commands.NotEnabledException;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.commands.common.NotDefinedException;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.text.AbstractInformationControl;
import org.eclipse.jface.text.AbstractInformationControlManager;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.JFaceTextUtil;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.hyperlink.IHyperlink;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetector;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetectorExtension;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetectorExtension2;
import org.eclipse.jface.text.hyperlink.IHyperlinkPresenterExtension2;
import org.eclipse.jface.text.hyperlink.MultipleHyperlinkPresenter;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.eclipse.xtext.naming.IQualifiedNameConverter;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ILeafNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.ui.editor.hyperlinking.XtextHyperlink;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;

import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FantomVariableOccurrence;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormParameter;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.FieldSource;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.SourceType;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.md.resource.MdTypeUtil;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.EditorPageDescriptor;
import com._1c.g5.v8.dt.md.ui.editor.base.IEditorPagesRegistry;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicRegister;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.DefinedType;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.ui.util.OpenHelper;

/**
 * История переходов по ссылкам BSL-редактора (Ctrl+клик), issue 664.
 * Для свойств структуры и колонок команда ведёт туда же, куда ссылка в подсказке.
 * Дополнительно: переход по имени типа объекта метаданных в комментарии
 * (Ctrl+клик и команда «Перейти к определению»).
 * По Ctrl+наведению на объект метаданных предлагает его модули, issue 708.
 * Полное имя объекта метаданных в строковом литерале («РегистрСведений.КурсыВалют»
 * в тексте запроса) — такая же ссылка, issue 825.
 * Одноимённые цели вызова («Имя() - модуль») в списке идут по пути модуля.
 */
public final class BslEditorHyperlinkHook implements IStartup
{
    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() ->
        {
            Display display = Display.getDefault();
            display.addFilter(SWT.MouseMove, BslEditorHyperlinkHook::attach);
            display.addFilter(SWT.MouseDown, BslEditorHyperlinkHook::attach);
            display.addFilter(SWT.MouseDown, BslEditorHyperlinkHook::armCtrlClick);
            display.addFilter(SWT.MouseUp, event -> CTRL_CLICK.set(Boolean.FALSE));
            display.addFilter(SWT.Show, BslEditorHyperlinkHook::hidePrimaryLink);
            display.addFilter(SWT.Show, BslEditorHyperlinkHook::showVariableLinks);
            ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commands != null)
                commands.addExecutionListener(new OpenDeclarationListener());
        });
    }

    private static final String OPEN_DECLARATION_COMMAND =
        "org.eclipse.xtext.ui.editor.hyperlinking.OpenDeclaration"; //$NON-NLS-1$

    /**
     * {@link #fullNameLink} увидел путь через форму к реквизиту: штатную ссылку на форму
     * для этого места не берём (иначе Ctrl+наведение предлагает «Модуль формы»/«В навигаторе»).
     */
    private static final ThreadLocal<Boolean> FORM_MEMBER_PATH = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /**
     * Ctrl+клик: фильтр мыши ставит флаг до {@code HyperlinkManager.mouseDown},
     * который синхронно запрашивает ссылки, чтобы открыть первую в {@code mouseUp}.
     */
    private static final ThreadLocal<Boolean> CTRL_CLICK = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static void armCtrlClick(Event event)
    {
        boolean click = event.button == 1 && (event.stateMask & SWT.MOD1) != 0;
        CTRL_CLICK.set(Boolean.valueOf(click));
        if (!click || !(event.widget instanceof StyledText text) || !PlatformUI.isWorkbenchRunning())
            return;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window == null ? null : window.getActivePage();
        BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActivePart());
        ITextViewer viewer = editor == null ? null : editor.getInternalSourceViewer();
        if (viewer == null || viewer.getTextWidget() != text)
            return;
        var manager = linkMenuManager(Global.getField(viewer, "fHyperlinkPresenter"));
        Object popup = Global.getField(manager, "fInformationControl");
        // HyperlinkManager.mouseDown пропускает клик, пока MultipleHyperlinkPresenter держит видимое меню.
        if (popup instanceof AbstractInformationControl control && control.isVisible()
            && Global.getField(popup, "fInput") instanceof IHyperlink[] links
            && java.util.Arrays.stream(links).anyMatch(VariableHyperlink.class::isInstance))
            manager.disposeInformationControl();
    }

    /**
     * Команда «Перейти к определению» берёт свой экземпляр детектора (не из массива
     * просмотрщика). Для свойства подменяем обработчик одного вызова, как в LwtTextSaveHook;
     * для ссылки на тип в комментарии сохраняем дополнение после штатного обработчика.
     */
    private static final class OpenDeclarationListener implements IExecutionListenerWithChecks
    {
        private IHyperlink pending;
        private PropertyDefinitionHandler propertyHandler;

        @Override
        public void preExecute(String commandId, ExecutionEvent event)
        {
            pending = null;
            if (!OPEN_DECLARATION_COMMAND.equals(commandId))
                return;
            try
            {
                IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
                IWorkbenchPage page = window == null ? null : window.getActivePage();
                BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActivePart());
                ITextViewer viewer = editor == null ? null : editor.getInternalSourceViewer();
                if (viewer == null)
                    return;
                // getSelectedRange — координаты модели (не виджета), см. правило про folding.
                int offset = viewer.getSelectedRange().x;
                IHyperlink property = propertyLink(editor, page, viewer, offset);
                if (property == null)
                {
                    IHyperlink[] parameters = formParameterLinks(editor, page, viewer, offset);
                    if (parameters != null)
                        property = chooseFormParameterLink(editor, parameters);
                }
                StockLinks stock = stockLinks(viewer, offset);
                if (property == null && stock.commentParameter() != null)
                    property = new HistoryHyperlink(stock.commentParameter(), editor, page);
                // Объявление параметра штатно никуда не ведёт (это и есть определение)
                // либо ссылается само на себя. Команда открывает описание в комментарии.
                if (property == null && (!stock.any() || stock.formalParam()))
                {
                    ParameterDescriptionLink described = parameterDescriptionLink(editor, page, viewer, offset);
                    if (described != null && described.declaration())
                        property = described.link();
                }
                if (property == null && !stock.any())
                {
                    pending = textLink(editor, page, viewer, offset);
                    if (pending == null)
                        property = deferredPropertyDefinition(editor, page, viewer, offset);
                }
                Global.tempLog("bsl-property-definition", "command offset=" + offset + " stock=" + stock
                    + " link=" + (property == null ? null : property.getClass().getSimpleName())
                    + " textLink=" + (pending == null ? null : pending.getClass().getSimpleName()));
                if (property != null)
                {
                    Command command = event.getCommand();
                    if (command.getHandler() instanceof PropertyDefinitionHandler)
                        return;
                    propertyHandler = new PropertyDefinitionHandler(command, property);
                    command.setHandler(propertyHandler);
                    return;
                }
            }
            catch (RuntimeException | LinkageError e)
            {
                Global.tempLogException("bsl-property-definition", "command", e);
                pending = null;
                restorePropertyHandler(commandId);
            }
        }

        @Override
        public void postExecuteSuccess(String commandId, Object returnValue)
        {
            restorePropertyHandler(commandId);
            IHyperlink link = pending;
            pending = null;
            if (link != null && OPEN_DECLARATION_COMMAND.equals(commandId))
                link.open();
        }

        @Override
        public void notHandled(String commandId, NotHandledException exception)
        {
            restorePropertyHandler(commandId);
            pending = null;
        }

        @Override
        public void postExecuteFailure(String commandId, ExecutionException exception)
        {
            restorePropertyHandler(commandId);
            pending = null;
        }

        @Override
        public void notEnabled(String commandId, NotEnabledException exception)
        {
            restorePropertyHandler(commandId);
            pending = null;
        }

        @Override
        public void notDefined(String commandId, NotDefinedException exception)
        {
            restorePropertyHandler(commandId);
            pending = null;
        }

        private void restorePropertyHandler(String commandId)
        {
            if (OPEN_DECLARATION_COMMAND.equals(commandId) && propertyHandler != null)
            {
                propertyHandler.restore();
                propertyHandler = null;
            }
        }

        /** Штатные ссылки под кареткой. Детектор команды — не наш, поэтому смотрим делегат. */
        private static StockLinks stockLinks(ITextViewer viewer, int offset)
        {
            if (!(Global.getField(viewer, "fHyperlinkDetectors") instanceof IHyperlinkDetector[] detectors))
                return StockLinks.NONE;
            boolean any = false;
            boolean formalParam = false;
            CommentParameterHyperlink commentParameter = null;
            IRegion region = new Region(offset, 0);
            for (IHyperlinkDetector detector : detectors)
            {
                IHyperlinkDetector stock = detector instanceof HistoryDetector history ? history.delegate : detector;
                if (stock == null)
                    continue;
                IHyperlink[] links = HistoryDetector.coveringOnly(stock.detectHyperlinks(viewer, region, false), region);
                if (links == null || links.length == 0)
                    continue;
                any = true;
                if (linksFormalParam(links))
                    formalParam = true;
                if (commentParameter == null && links[0] instanceof XtextHyperlink link)
                {
                    CommentParameterHyperlink candidate = commentParameterLink(link, stock, viewer, offset);
                    if (candidate != null && candidate.methodUri() != null)
                        commentParameter = candidate;
                }
            }
            return new StockLinks(any, formalParam, commentParameter);
        }
    }

    /** Один вызов команды: тот же адрес и открытие, что у обеих подсказок. */
    private static final class PropertyDefinitionHandler extends AbstractHandler
    {
        private final Command command;
        private final IHandler original;
        private final IHyperlink link;

        PropertyDefinitionHandler(Command command, IHyperlink link)
        {
            this.command = command;
            this.original = command.getHandler();
            this.link = link;
        }

        @Override
        public Object execute(ExecutionEvent event)
        {
            try
            {
                link.open();
                return null;
            }
            finally
            {
                restore();
            }
        }

        void restore()
        {
            if (command.getHandler() == this)
                command.setHandler(original);
        }
    }

    /** Один и тот же переход для команды и Ctrl+клика на имени свойства. */
    private static IHyperlink propertyLink(BslXtextEditor editor, IWorkbenchPage page,
        ITextViewer viewer, int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        try
        {
            return readModel(document, false, resource ->
            {
                Property property = BslStructureInsertCommentTypes.propertyAt(resource, offset);
                var target = BslStructureInsertCommentTypes.propertySourceUriFor(property, resource);
                if (resource.getParseResult() == null)
                    return null;
                ILeafNode leaf = BslNodeLookup.findLeafNodeAtOffset(resource.getParseResult().getRootNode(), offset);
                if (leaf == null || leaf.isHidden())
                    return null;
                IRegion region = new Region(leaf.getOffset(), leaf.getLength());
                if (target != null)
                    return new PropertyHyperlink(region, target, editor, page);
                IHyperlink member = tableMemberLink(property, resource, region, editor, page);
                if (member != null)
                    return member;
                return BslQueryResultTypes.isQueryFieldAt(resource, offset)
                    ? new DeferredPropertyHyperlink(region, document, offset, editor, page, true) : null;
            });
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    /**
     * Общий или стандартный реквизит объекта ({@code Объект.Комментарий}, {@code Объект.Код}): штатная
     * ссылка общего реквизита открывает его собственный редактор, у стандартного ссылки нет вовсе.
     * Ведём в редактор объекта метаданных таблицы на строку реквизита — как из окон запросов
     * ({@link BslQueryLiteralSupport#openTableMember}). Таблица — владелец типа, которому принадлежит свойство.
     */
    private static IHyperlink tableMemberLink(Property property, XtextResource resource, IRegion region,
        BslXtextEditor editor, IWorkbenchPage page)
    {
        if (property == null || property.getName() == null)
            return null;
        EObject origin = property instanceof DerivedProperty derived ? derived.getSource() : null;
        if (origin != null && origin.eIsProxy())
            origin = EcoreUtil.resolve(origin, resource);
        TypeItem ownerType = org.eclipse.xtext.EcoreUtil2.getContainerOfType(property, TypeItem.class);
        MdObject table = ownerType == null ? null : typeProducer(ownerType);
        boolean common = origin != null && "CommonAttribute".equals(origin.eClass().getName()); //$NON-NLS-1$
        boolean standard = false;
        String fieldName = property.getName();
        // Стандартные поля таблицы — поля FieldSource с SourceType.STANDARD_FIELDS (тот же признак, что у
        // MdStandardObjectsInferrer); StandardAttributeUtil.getStandardAttributes хранит только изменённые.
        if (!common && table instanceof FieldSource fields && (origin == null || origin == table
            || "StandardAttribute".equals(origin.eClass().getName()))) //$NON-NLS-1$
            for (com._1c.g5.v8.dt.mcore.Field field : fields.getFields())
                if (field != null && field.getSourceTypes().contains(SourceType.STANDARD_FIELDS)
                    && (property.getName().equalsIgnoreCase(field.getName())
                        || property.getNameRu() != null && property.getNameRu().equalsIgnoreCase(field.getNameRu())))
                {
                    standard = true;
                    fieldName = field.getName();
                    break;
                }
        if (table == null || !common && !standard)
            return null;
        return new TableMemberHyperlink(region, table, common ? origin : null, fieldName, editor, page);
    }

    private static final class TableMemberHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final MdObject table;
        private final EObject common;
        private final String fieldName;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        TableMemberHyperlink(IRegion region, MdObject table, EObject common, String fieldName,
            BslXtextEditor source, IWorkbenchPage page)
        {
            this.region = region;
            this.table = table;
            this.common = common;
            this.fieldName = fieldName;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "Перейти к определению реквизита"; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                BslQueryLiteralSupport.openTableMember(table, common, fieldName, source, source.getSite().getShell());
                scope.markOpened();
            }
        }
    }

    /**
     * Описание формального параметра в разделе «Параметры» комментария метода.
     * Доступно и из объявления, и из обращения в теле. {@code declaration} — каретка
     * на самом объявлении: тогда это первая ссылка (Ctrl+клик и «Перейти к определению»).
     */
    private record ParameterDescriptionLink(IHyperlink link, boolean declaration) {}

    private record DocumentedMethod(URI uri, String name) {}

    /** Для унаследованного описания смещение вычисляется в целевом редакторе при переходе. */
    private record ParameterDocumentation(DocumentedMethod method, int offset) {}

    private record ParameterDocumentationAt(IRegion region, String name, boolean declaration,
        ParameterDocumentation documentation) {}

    private record StockLinks(boolean any, boolean formalParam, CommentParameterHyperlink commentParameter)
    {
        static final StockLinks NONE = new StockLinks(false, false, null);
    }

    /** Штатная ссылка ведёт на формальный параметр (объявление или обращение). */
    private static boolean linksFormalParam(IHyperlink[] links)
    {
        if (links == null)
            return false;
        for (IHyperlink link : links)
        {
            IHyperlink current = link;
            if (current instanceof HistoryHyperlink history)
                current = history.delegate;
            if (current instanceof XtextHyperlink xtext && isFormalParamUri(xtext.getURI()))
                return true;
        }
        return false;
    }

    private static boolean isFormalParamUri(URI uri)
    {
        String fragment = uri == null ? null : uri.fragment();
        return fragment != null && fragment.toLowerCase(Locale.ROOT).contains("formalparam"); //$NON-NLS-1$
    }

    /** На объявлении описания становится единственной или первой ссылкой — её открывает Ctrl+клик. */
    private static IHyperlink[] descriptionFirst(IHyperlink[] links, IHyperlink description, boolean multiple)
    {
        if (!multiple || links == null || links.length == 0)
            return new IHyperlink[] { description };
        IHyperlink[] extended = new IHyperlink[links.length + 1];
        extended[0] = description;
        System.arraycopy(links, 0, extended, 1, links.length);
        return extended;
    }

    private static IHyperlink[] appendLink(IHyperlink[] links, IHyperlink link)
    {
        IHyperlink[] extended = java.util.Arrays.copyOf(links, links.length + 1);
        extended[links.length] = link;
        return extended;
    }

    /**
     * Формальный параметр под кареткой. В теле метода ссылка часто ещё без записей
     * {@code featureEntries} либо завёрнута в {@code FantomVariableOccurrence}: тогда
     * берём одноимённый параметр текущего метода.
     */
    private static com._1c.g5.v8.dt.bsl.model.FormalParam formalParamAt(XtextResource resource, EObject target,
        ILeafNode leaf, int offset)
    {
        if (leaf == null || leaf.isHidden() || leaf.getText() == null || leaf.getText().isBlank())
            return null;
        com._1c.g5.v8.dt.bsl.model.FormalParam direct = asFormalParam(target, resource);
        if (direct != null && direct.getName() != null && direct.getName().equalsIgnoreCase(leaf.getText()))
            return direct;
        if (!(target instanceof StaticFeatureAccess) && leaf.getSemanticElement() instanceof StaticFeatureAccess semantic)
        {
            com._1c.g5.v8.dt.bsl.model.FormalParam fromLeaf = formalParamAt(resource, semantic, leaf, offset);
            if (fromLeaf != null)
                return fromLeaf;
        }
        if (target instanceof StaticFeatureAccess access)
        {
            boolean otherFeature = false;
            for (var entry : access.getFeatureEntries())
            {
                EObject feature = entry == null ? null : resource != null ? entry.getFeature()
                    : (EObject)entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
                com._1c.g5.v8.dt.bsl.model.FormalParam fromEntry = asFormalParam(feature, resource);
                if (fromEntry != null && fromEntry.getName() != null
                    && fromEntry.getName().equalsIgnoreCase(leaf.getText()))
                    return fromEntry;
                if (feature != null && (resource != null || !feature.eIsProxy()))
                    otherFeature = true;
            }
            if (otherFeature)
                return null;
        }
        com._1c.g5.v8.dt.bsl.model.Method method = EcoreUtil2.getContainerOfType(target,
            com._1c.g5.v8.dt.bsl.model.Method.class);
        if (method == null)
            return null;
        com._1c.g5.v8.dt.bsl.model.FormalParam byName = null;
        for (com._1c.g5.v8.dt.bsl.model.FormalParam parameter : method.getFormalParams())
        {
            if (parameter == null || parameter.getName() == null
                || !parameter.getName().equalsIgnoreCase(leaf.getText()))
                continue;
            INode node = NodeModelUtils.findActualNodeFor(parameter);
            if (node != null && offset >= node.getOffset() && offset < node.getOffset() + node.getLength())
                return parameter;
            if (byName == null)
                byName = parameter;
        }
        // Записи ссылки пусты: голое имя в теле метода — это параметр.
        return target instanceof StaticFeatureAccess ? byName : null;
    }

    private static com._1c.g5.v8.dt.bsl.model.FormalParam asFormalParam(EObject feature, XtextResource resource)
    {
        if (resource != null)
            feature = resolvedAssignmentFeature(feature, resource);
        else if (feature instanceof FantomVariableOccurrence && !feature.eIsProxy())
            feature = (EObject)feature.eGet(BslPackage.Literals.FANTOM_VARIABLE_OCCURRENCE__VARIABLE, false);
        return feature instanceof com._1c.g5.v8.dt.bsl.model.FormalParam parameter && !parameter.eIsProxy()
            ? parameter : null;
    }

    /** Параметр из готового AST для подсказки, без разрешения прокси. */
    static com._1c.g5.v8.dt.bsl.model.FormalParam readyFormalParamAt(EObject target, ILeafNode leaf, int offset)
    {
        return formalParamAt(null, target, leaf, offset);
    }

    private static EObject resolvedAssignmentFeature(EObject feature, XtextResource resource)
    {
        if (feature != null && feature.eIsProxy())
            feature = EcoreUtil.resolve(feature, resource);
        if (feature instanceof FantomVariableOccurrence occurrence)
            feature = occurrence.getVariable();
        if (feature != null && feature.eIsProxy())
            feature = EcoreUtil.resolve(feature, resource);
        return feature;
    }

    private static ParameterDescriptionLink parameterDescriptionLink(BslXtextEditor editor, IWorkbenchPage page,
        ITextViewer viewer, int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        boolean allowInherited = Display.getCurrent() == null;
        try
        {
            ParameterDocumentationAt at = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                BslNodeLookup.read(parsed -> parameterDocumentationAt(parsed, offset, allowInherited), resource));
            if (at == null)
                return null;
            ParameterDocumentation documentation = at.documentation();
            if (documentation.offset() >= 0)
            {
                var place = new BslStructureInsertCommentTypes.PropertySourceTarget(documentation.method().uri(),
                    documentation.offset(), at.name().length());
                return new ParameterDescriptionLink(
                    new PropertyHyperlink(at.region(), place, editor, page, "Описание"), at.declaration());
            }
            return new ParameterDescriptionLink(
                new InheritedParameterHyperlink(at.region(), documentation.method(), at.name(), editor, page),
                at.declaration());
        }
        catch (OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
    }

    private static ParameterDocumentationAt parameterDocumentationAt(XtextResource resource, int offset,
        boolean allowInherited)
    {
        var parse = resource == null ? null : resource.getParseResult();
        if (parse == null)
            return null;
        INode root = parse.getRootNode();
        ILeafNode leaf = BslNodeLookup.findLeafNodeAtOffset(root, offset);
        if (leaf == null || leaf.isHidden())
            return null;
        EObject target = BslNodeLookup.resolveElementAt(root, leaf, offset);
        var parameter = formalParamAt(resource, target, leaf, offset);
        Method method = parameter == null ? null : EcoreUtil2.getContainerOfType(parameter, Method.class);
        if (method == null)
            return null;
        INode paramNode = NodeModelUtils.findActualNodeFor(parameter);
        boolean declaration = paramNode != null && leaf.getOffset() >= paramNode.getOffset()
            && leaf.getOffset() < paramNode.getOffset() + paramNode.getLength();
        String name = parameter.getName();
        ParameterDocumentation description = parameterDocumentation(method, name, allowInherited);
        return description == null ? null : new ParameterDocumentationAt(
            new Region(leaf.getOffset(), leaf.getLength()), name, declaration, description);
    }

    private static ParameterDocumentation parameterDocumentation(Method method, String name, boolean allowInherited)
    {
        Module module = EcoreUtil2.getContainerOfType(method, Module.class);
        if (module == null)
            return null;
        boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
        var comment = BslStructureInsertCommentTypes.parseMethodComment(method, module, oldFormat);
        int offset = parameterDescriptionOffset(method, name, comment);
        if (offset >= 0)
            return new ParameterDocumentation(new DocumentedMethod(EcoreUtil.getURI(method), method.getName()), offset);
        if (!allowInherited || comment == null || comment.getParametersSection() != null
            || comment.getReturnSection() != null || comment.getDescription() == null)
            return null;
        DocumentedMethod target = inheritedParameterTarget(method, module, name, oldFormat);
        if (target == null && !oldFormat)
            target = inheritedParameterTarget(method, module, name, true);
        return target == null ? null : new ParameterDocumentation(target, -1);
    }

    private static DocumentedMethod inheritedParameterTarget(Method method, Module module, String name, boolean oldFormat)
    {
        var documentation = BslStructureInsertCommentTypes.parameterDocumentation(method, module, oldFormat);
        URI uri = documentation.methodUri();
        if (!ForeignModuleModel.isBslResource(uri) || !uri.hasFragment() || uri.equals(EcoreUtil.getURI(method)))
            return null;
        var comment = documentation.comment();
        var parameters = comment == null ? null : comment.getParametersSection();
        return parameters != null && parameters.getParameterByName(name) != null
            ? new DocumentedMethod(uri, documentation.methodName()) : null;
    }

    private static Method documentedMethod(Resource resource, DocumentedMethod target)
    {
        return resource != null && resource.getEObject(target.uri().fragment()) instanceof Method method
            && target.name().equalsIgnoreCase(method.getName()) ? method : null;
    }

    static int parameterDescriptionOffset(Method method, Module module, String parameterName)
    {
        boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
        int offset = parameterDescriptionOffset(method, parameterName,
            BslStructureInsertCommentTypes.parseMethodComment(method, module, oldFormat));
        return offset >= 0 || oldFormat ? offset : parameterDescriptionOffset(method, parameterName,
            BslStructureInsertCommentTypes.parseMethodComment(method, module, true));
    }

    private static int parameterDescriptionOffset(Method method, String parameterName, BslDocumentationComment comment)
    {
        var definition = comment == null || comment.getParametersSection() == null ? null
            : comment.getParametersSection().getParameterByName(parameterName);
        INode node = NodeModelUtils.findActualNodeFor(method);
        int[] lines = comment == null ? null : comment.getLineGlobalOffsets();
        int line = definition == null ? -1 : definition.getLineNumber();
        if (node == null || lines == null || line < 0 || line >= lines.length)
            return -1;
        int offset = node.getTotalOffset() + lines[line] + definition.getNameOffset();
        return node.getRootNode().getText().regionMatches(true, offset, parameterName, 0, parameterName.length())
            ? offset : -1;
    }

    private static CommentParameterHyperlink commentParameterLink(XtextHyperlink link, IHyperlinkDetector detector,
        ITextViewer viewer, int offset)
    {
        URI target = link.getURI();
        IRegion area = link.getHyperlinkRegion();
        if (!ForeignModuleModel.isBslResource(target) || !target.hasFragment()
            || area == null || !SmartContentAssistProcessor.isCommentAssistContext(viewer, offset))
            return null;
        try
        {
            String text = viewer.getDocument().get(area.getOffset(), area.getLength());
            int dot = text.lastIndexOf('.');
            int start = area.getOffset() + dot + 1;
            if (dot <= 0 || offset < start || offset > area.getOffset() + area.getLength()
                || dot == text.length() - 1)
                return null;
            String name = text.substring(dot + 1);
            if (!name.codePoints().allMatch(c -> Character.isLetterOrDigit(c) || c == '_'))
                return null;
            return new CommentParameterHyperlink(link, detector, viewer, new Region(start, name.length()), name);
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return null;
        }
    }

    private record CommentParameterHyperlink(XtextHyperlink delegate, IHyperlinkDetector detector,
        ITextViewer viewer, IRegion parameterRegion, String name) implements IHyperlink
    {
        @Override public IRegion getHyperlinkRegion() { return delegate.getHyperlinkRegion(); }
        @Override public String getTypeLabel() { return delegate.getTypeLabel(); }
        @Override public String getHyperlinkText() { return delegate.getHyperlinkText(); }

        @Override
        public void open()
        {
            URI target = delegate.getURI();
            try
            {
                URI method = methodUri();
                IFile file = method == null ? null : ForeignModuleModel.fileOf(method);
                if (GoToDefinition.openBslModuleInBackground(Global.getActivePage(), file, editor ->
                {
                    if (!reveal(editor, method, target))
                        openLinkWithBackgroundModule(delegate);
                }))
                    return;
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Если адрес описания недоступен, открываем штатную ссылку.
            }
            openLinkWithBackgroundModule(delegate);
        }

        private URI methodUri()
        {
            // EDT даёт ссылке область от начала пути до текущего сегмента. Для параметра
            // экспортного метода оба последних сегмента ведут на один метод, для локального
            // метода последний сегмент может вести на FormalParam.
            URI target = delegate.getURI();
            IRegion previous = new Region(parameterRegion.getOffset() - 1, 0);
            IHyperlink[] links = HistoryDetector.coveringOnly(detector.detectHyperlinks(viewer, previous, false),
                previous);
            if (links != null)
                for (IHyperlink link : links)
                    if (link instanceof XtextHyperlink xtext && xtext.getURI() != null && xtext.getURI().hasFragment()
                        && (target.equals(xtext.getURI()) || isFormalParamUri(target)
                            && target.trimFragment().equals(xtext.getURI().trimFragment())))
                        return xtext.getURI();
            return null;
        }

        private boolean reveal(org.eclipse.xtext.ui.editor.XtextEditor editor, URI methodUri, URI target)
        {
            try
            {
                IXtextDocument document = editor.getDocument();
                int offset = document == null ? -1 : document.readOnly(resource ->
                {
                    if (resource == null || !(resource.getEObject(methodUri.fragment()) instanceof Method method))
                        return -1;
                    if (!methodUri.equals(target)
                        && (!(resource.getEObject(target.fragment()) instanceof com._1c.g5.v8.dt.bsl.model.FormalParam param)
                            || param.eContainer() != method || !name.equalsIgnoreCase(param.getName())))
                        return -1;
                    Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                    return module == null ? -1 : parameterDescriptionOffset(method, module, name);
                });
                if (offset >= 0)
                    editor.selectAndReveal(offset, name.length());
                return offset >= 0;
            }
            catch (RuntimeException | LinkageError ignored)
            {
                return false;
            }
        }
    }

    private record InheritedParameterHyperlink(IRegion region, DocumentedMethod target, String name,
        BslXtextEditor source, IWorkbenchPage page) implements IHyperlink
    {
        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "Описание"; }

        @Override
        public void open()
        {
            IFile file = ForeignModuleModel.fileOf(target.uri());
            if (file == null)
                return;
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                boolean opened = GoToDefinition.openBslModuleInBackground(page, file, editor -> {
                    IXtextDocument document = editor.getDocument();
                    int offset = document == null ? -1 : document.readOnly(resource -> {
                        Method method = documentedMethod(resource, target);
                        Module module = method == null ? null : EcoreUtil2.getContainerOfType(method, Module.class);
                        return module == null ? -1 : parameterDescriptionOffset(method, module, name);
                    });
                    if (offset >= 0)
                        editor.selectAndReveal(offset, name.length());
                });
                if (opened)
                    scope.markOpened();
            }
        }
    }

    private static DeferredPropertyHyperlink deferredPropertyDefinition(BslXtextEditor editor, IWorkbenchPage page,
        ITextViewer viewer, int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        return ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
        {
            if (!BslStructureInsertCommentTypes.isDynamicPropertyNameAt(resource, offset))
                return null;
            var parsed = resource.getParseResult();
            ILeafNode leaf = parsed == null ? null : BslNodeLookup.leafAt(parsed.getRootNode(), offset);
            if (leaf == null || leaf.isHidden())
                return null;
            return new DeferredPropertyHyperlink(new Region(leaf.getOffset(), leaf.getLength()), document,
                offset, editor, page, false);
        });
    }

    /** Первый переход запускает общий расчёт в фоне, если готовой ссылки ещё нет. */
    private static final class DeferredPropertyHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final IXtextDocument document;
        private final int offset;
        private final BslXtextEditor editor;
        private final IWorkbenchPage page;

        private final boolean queryField;

        DeferredPropertyHyperlink(IRegion region, IXtextDocument document, int offset,
            BslXtextEditor editor, IWorkbenchPage page, boolean queryField)
        {
            this.region = region;
            this.document = document;
            this.offset = offset;
            this.editor = editor;
            this.page = page;
            this.queryField = queryField;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText()
        {
            return queryField ? "Перейти к определению поля запроса" : "Перейти к определению свойства"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        @Override
        public void open()
        {
            long stamp = ((org.eclipse.jface.text.IDocumentExtension4)document).getModificationStamp();
            org.eclipse.core.runtime.jobs.Job job = org.eclipse.core.runtime.jobs.Job.create(
                getHyperlinkText(), monitor ->
                {
                    try
                    {
                        java.util.function.BooleanSupplier canceled = () -> monitor.isCanceled() || !unchanged(stamp);
                        var resolved = resolveSource(canceled);
                        var target = resolved == null && !queryField && !canceled.getAsBoolean()
                            ? resolveQuerySource(canceled) : resolved;
                        if (target != null && !monitor.isCanceled())
                            Display.getDefault().asyncExec(() ->
                            {
                                if (unchanged(stamp) && editor.getInternalSourceViewer() != null
                                    && editor.getInternalSourceViewer().getTextWidget() != null
                                    && !editor.getInternalSourceViewer().getTextWidget().isDisposed())
                                    new PropertyHyperlink(region, target, editor, page).open();
                            });
                    }
                    catch (org.eclipse.core.runtime.OperationCanceledException canceled)
                    {
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        Global.tempLogException("bsl-property-definition", "deferred offset=" + offset, failure);
                    }
                });
            job.setSystem(true);
            job.schedule();
        }

        private BslStructureInsertCommentTypes.PropertySourceTarget resolveSource(
            java.util.function.BooleanSupplier canceled)
        {
            if (queryField)
                return resolveQuerySource(canceled);
            try (var external = new BslStructureInsertCommentTypes.ExportedMemberTypesPreparation(new HashSet<>()))
            {
                var target = readSource(canceled);
                boolean retry = target == null && external.hasSources() && !canceled.getAsBoolean();
                if (retry)
                {
                    external.prepare(canceled);
                    target = readSource(canceled);
                }
                Global.tempLog("bsl-property-definition", "deferred offset=" + offset + " retry=" + retry
                    + " target=" + target + " canceled=" + canceled.getAsBoolean());
                return target;
            }
        }

        private BslStructureInsertCommentTypes.PropertySourceTarget resolveQuerySource(
            java.util.function.BooleanSupplier canceled)
        {
            var target = document.readOnly(resource ->
            {
                if (canceled.getAsBoolean() || resource == null
                    || !queryField && !BslQueryResultTypes.isQueryFieldAt(resource, offset))
                    return null;
                BslStructureInsertCommentTypes.refreshTypesForAssist(resource, offset, status -> {});
                return BslStructureInsertCommentTypes.propertySourceUriAt(resource, offset);
            });
            Global.tempLog("bsl-property-definition", "query offset=" + offset + " target=" + target);
            return target;
        }

        private IHyperlink resolveLink(java.util.function.BooleanSupplier canceled)
        {
            var target = resolveSource(canceled);
            return target == null || canceled.getAsBoolean() ? null : new PropertyHyperlink(region, target, editor, page);
        }

        private BslStructureInsertCommentTypes.PropertySourceTarget readSource(
            java.util.function.BooleanSupplier canceled)
        {
            return ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                BslNodeLookup.read(parsed -> canceled.getAsBoolean() ? null
                    : BslStructureInsertCommentTypes.resolvePropertySourceAt(parsed, offset, canceled), resource));
        }

        private boolean unchanged(long stamp)
        {
            return ((org.eclipse.jface.text.IDocumentExtension4)document).getModificationStamp() == stamp;
        }
    }

    private static final class PropertyHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final BslStructureInsertCommentTypes.PropertySourceTarget target;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;
        private final String text;

        PropertyHyperlink(IRegion region, BslStructureInsertCommentTypes.PropertySourceTarget target,
            BslXtextEditor source, IWorkbenchPage page)
        {
            this(region, target, source, page, "Перейти к определению свойства");
        }

        PropertyHyperlink(IRegion region, BslStructureInsertCommentTypes.PropertySourceTarget target,
            BslXtextEditor source, IWorkbenchPage page, String text)
        {
            this.region = region;
            this.target = target;
            this.source = source;
            this.page = page;
            this.text = text;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return text; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                BslStructureInsertCommentTypes.openPropertySource(target, page);
                scope.markOpened();
            }
        }
    }

    private static IHyperlink textLink(BslXtextEditor editor, IWorkbenchPage page, ITextViewer viewer, int offset)
    {
        IHyperlink link = typeLink(editor, page, viewer, offset);
        if (link == null)
            link = fullNameLink(editor, page, viewer, offset, false, false);
        if (link == null)
            link = fullNameLink(editor, page, viewer, offset, true, false);
        if (link == null)
            link = commonModuleMethodLink(editor, page, viewer, offset);
        if (link == null)
            link = tempTableLink(editor, page, viewer, offset);
        if (link == null)
        {
            // Поля, псевдонимы, виртуальные таблицы в литерале-запросе — как в «Редакторе запроса».
            IHyperlink query = BslQueryLiteralSupport.queryLink(editor, viewer, offset);
            link = query == null ? null : new HistoryHyperlink(query, editor, page);
        }
        return link;
    }

    private static IHyperlink[] formParameterLinks(BslXtextEditor editor, IWorkbenchPage page,
        ITextViewer viewer, int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        try
        {
            return ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> BslNodeLookup.read(parsed ->
            {
                if (parsed == null || parsed.getParseResult() == null)
                    return null;
                ILeafNode leaf = literalLeaf(parsed, offset);
                if (leaf == null)
                    return null;
                String text = leaf.getText();
                int start = offset - leaf.getOffset();
                int end = start;
                while (start > 0 && isTypeNameChar(text.charAt(start - 1)))
                    start--;
                while (end < text.length() && isTypeNameChar(text.charAt(end)))
                    end++;
                if (start == end)
                    return null;
                IRegion region = new Region(leaf.getOffset() + start, end - start);
                StringLiteral literal = (StringLiteral)NodeModelUtils.findActualSemanticObjectFor(leaf);
                List<IHyperlink> links = new ArrayList<>();
                BslLiteralValues.formParameterTargets(parsed, literal, text.substring(start, end)).forEach((form, target) ->
                {
                    String label = "Параметр формы " + form;
                    if (target instanceof FormParameter)
                        links.add(new FormElementHyperlink(region, target, editor, page, label));
                    else if (target.eResource() != null)
                    {
                        var source = new BslStructureInsertCommentTypes.PropertySourceTarget(
                            EcoreUtil.getURI(target), -1, 0);
                        links.add(new PropertyHyperlink(region, source, editor, page, label));
                    }
                });
                return links.isEmpty() ? null : links.toArray(IHyperlink[]::new);
            }, resource));
        }
        catch (OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
    }

    /** При одиночном переходе к общему параметру выбор формы откладывается до открытия ссылки. */
    private static IHyperlink chooseFormParameterLink(BslXtextEditor editor, IHyperlink[] links)
    {
        if (links.length == 1)
            return links[0];
        return new IHyperlink()
        {
            @Override public IRegion getHyperlinkRegion() { return links[0].getHyperlinkRegion(); }
            @Override public String getTypeLabel() { return null; }
            @Override public String getHyperlinkText() { return "Перейти к параметру формы"; } //$NON-NLS-1$

            @Override
            public void open()
            {
                ElementListSelectionDialog dialog = new ElementListSelectionDialog(editor.getSite().getShell(),
                    new LabelProvider()
                    {
                        @Override
                        public String getText(Object element)
                        {
                            return ((IHyperlink)element).getHyperlinkText();
                        }
                    });
                dialog.setTitle(Global.withPluginWindowTitle("Переход к параметру формы"));
                dialog.setMessage("Выберите форму");
                dialog.setElements(links);
                if (dialog.open() == Window.OK && dialog.getFirstResult() instanceof IHyperlink selected)
                    selected.open();
            }
        };
    }

    /** Ссылка из закомментированного вызова досчитывается в фоне вместе с остальными ссылками. */
    private static IHyperlink commentedCallLink(ITextViewer viewer, int offset)
    {
        if (Display.getCurrent() != null || !(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        try
        {
            return ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> BslNodeLookup.read(parsed ->
            {
                if (parsed == null || parsed.getParseResult() == null)
                    return null;
                ILeafNode leaf = commentLeaf(parsed, offset);
                if (leaf == null && offset > 0)
                    leaf = commentLeaf(parsed, offset - 1);
                if (leaf == null)
                    return null;
                var call = CallHierarchyViewHook.commentCallAt(document, parsed.getParser(), offset,
                    leaf.getOffset(), leaf.getText());
                URI target = call != null ? commentedCallTarget(NodeModelUtils.findActualSemanticObjectFor(leaf), call.name())
                    : null;
                IResourceServiceProvider services = parsed.getResourceServiceProvider();
                XtextHyperlink link = target != null && services != null ? services.get(XtextHyperlink.class) : null;
                if (link != null)
                {
                    link.setURI(target);
                    link.setHyperlinkRegion(call.nameRegion());
                    link.setHyperlinkText(call.name());
                }
                return link;
            }, resource));
        }
        catch (OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
    }

    private static URI commentedCallTarget(EObject context, String name)
    {
        if (context == null)
            return null;
        if (name.indexOf('.') < 0)
        {
            Module module = EcoreUtil2.getContainerOfType(context, Module.class);
            if (module == null)
                return null;
            for (Method method : module.allMethods())
            {
                if (name.equalsIgnoreCase(method.getName()))
                    return EcoreUtil.getURI(method);
            }
            return null;
        }
        // Для квалифицированного имени используем то же разрешение экспортных методов, что для «См.».
        EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveTarget(new LinkPart(null, 0, 0, name, name),
            context);
        if (target instanceof Method method)
            return EcoreUtil.getURI(method);
        return target instanceof BslContextDefMethod exported ? exported.getSourceUri() : null;
    }

    /**
     * Имя временной таблицы или её колонки в литерале {@code М.Таблицы["Вт"]}, {@code М.Таблицы.Найти("Вт")},
     * {@code ….Колонки.Найти("Поле")} — переход к {@code ПОМЕСТИТЬ} или полю пакета-источника (ИР: переходы
     * {@code ВременныеТаблицыЗапроса}, issue 889).
     */
    private static IHyperlink tempTableLink(BslXtextEditor editor, IWorkbenchPage page, ITextViewer viewer, int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        try
        {
            return readModel(document, false, resource ->
            {
                if (resource == null || resource.getParseResult() == null)
                    return null;
                EObject object = BslNodeLookup.resolveContainedElementAt(resource, offset);
                StringLiteral literal = org.eclipse.xtext.EcoreUtil2.getContainerOfType(object, StringLiteral.class);
                var target = literal == null ? null
                    : BslTempTableSessions.literalNameTarget(literal, org.eclipse.xtext.util.CancelIndicator.NullImpl);
                var node = target == null ? null : NodeModelUtils.findActualNodeFor(literal);
                return node == null ? null
                    : new PropertyHyperlink(new Region(node.getOffset(), node.getLength()), target, editor, page);
            });
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    /** Полное имя объекта метаданных в литерале или комментарии — ссылка на фрагмент под указателем. */
    private static IHyperlink segmentLink(BslXtextEditor editor, IWorkbenchPage page, ITextViewer viewer, int offset)
    {
        IHyperlink link = fullNameLink(editor, page, viewer, offset, false, true);
        return link != null ? link : fullNameLink(editor, page, viewer, offset, true, true);
    }

    /**
     * Ссылка на объект метаданных по полному имени «Тип.Имя» под {@code offset} в строковом
     * литерале (текст запроса, аргумент НайтиПоПолномуИмени и т.п.). Дальние сегменты
     * («…КурсыВалют.СрезПоследних») не мешают — ссылка ведёт на объект верхнего уровня.
     * Первый сегмент может быть и во множественном числе («Справочники.Имя.Метод»).
     * {@code inComment} — то же для комментария {@code //}.
     * Ссылка ведёт на объект того фрагмента, что под указателем: на «Обработка1» в
     * «Обработка.Обработка1.Форма.Форма1» — на обработку, на «Форма1» — на форму.
     * {@code segmentOnly} — только когда фрагмент под указателем найден в конфигурации
     * (без хвоста). tryReadOnly, как и readOnly, может ждать синхронизации модели EDT.
     */
    private static IHyperlink fullNameLink(BslXtextEditor editor, IWorkbenchPage page, ITextViewer viewer,
        int offset, boolean inComment, boolean segmentOnly)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document) || document.getResourceURI() == null)
            return null;
        try
        {
            IUnitOfWork<Object[], XtextResource> work = resource ->
            {
                if (resource == null || resource.getParseResult() == null)
                    return null;
                ILeafNode leaf = inComment ? commentLeaf(resource, offset) : literalLeaf(resource, offset);
                // Каретка сразу за именем перед закрывающей кавычкой или концом строки.
                if (leaf == null && offset > 0)
                    leaf = inComment ? commentLeaf(resource, offset - 1) : literalLeaf(resource, offset - 1);
                if (leaf == null)
                    return null;
                String text = leaf.getText();
                int position = Math.max(0, Math.min(text.length(), offset - leaf.getOffset()));
                int start = position;
                while (start > 0 && isTypeNameChar(text.charAt(start - 1)))
                    start--;
                while (start < position && text.charAt(start) == '.')
                    start++;
                // Глобальное свойство «Метаданные.Справочники.Имя» — имя объекта идёт после него.
                int skip = text.regionMatches(true, start, METADATA_PREFIX, 0, METADATA_PREFIX.length())
                    ? METADATA_PREFIX.length() : 0;
                int typeEnd = text.indexOf('.', start + skip);
                if (typeEnd < 0)
                    return null;
                String typeWord = text.substring(start + skip, typeEnd);
                if (!MdTypeMapping.isKnownMdRootType(typeWord) && MdTypeMapping.ruPluralToRu(typeWord) == null
                    && !GoToDefinition.TYPE_SUFFIX_MAP.containsKey(typeWord))
                    return null;
                int end = start;
                while (end < text.length() && isTypeNameChar(text.charAt(end)))
                    end++;
                while (end > start && text.charAt(end - 1) == '.')
                    end--;
                // Под указателем — само имя, а не пробел или знак после него.
                if (end <= typeEnd + 1 || position > end)
                    return null;
                int hovered = 0;
                for (int i = start + skip; i < position; i++)
                    if (text.charAt(i) == '.')
                        hovered++;
                String path = text.substring(start + skip, end);
                int memberStart = formMemberStart(path.split("\\.", -1)); //$NON-NLS-1$
                if (memberStart >= 0 && hovered >= memberStart)
                    FORM_MEMBER_PATH.set(Boolean.TRUE);
                return new Object[] { path, Integer.valueOf(leaf.getOffset() + start),
                    Integer.valueOf(skip), Integer.valueOf(hovered) };
            };
            Object[] found = readModel(document, segmentOnly, work);
            if (found == null)
                return null;
            IV8ProjectManager manager = (IV8ProjectManager) Global.getServiceByClass(IV8ProjectManager.class);
            IV8Project project = manager == null ? null : manager.getProject(document.getResourceURI());
            if (project == null)
                return null;
            // Поиск в BM — вне блокировки документа. Берём самую длинную начальную часть имени,
            // которая есть в конфигурации: хвост («.Метод», опечатка) ссылку не отменяет.
            String[] segments = ((String) found[0]).split("\\.", -1); //$NON-NLS-1$
            int regionStart = (Integer) found[1];
            int skip = (Integer) found[2];
            int fullLength = skip + ((String) found[0]).length();
            // Дочерние объекты правее фрагмента под указателем не рассматриваем:
            // «Тип.Имя» — сегменты 0–1, далее пары «Вид.Имя».
            int hovered = (Integer) found[3];
            // Путь через форму к реквизиту: цель — сам реквизит (формы или метаданных),
            // а не форма. Если не разрешился — ссылки нет, на форму не откатываемся.
            int memberStart = formMemberStart(segments);
            if (memberStart >= 0 && hovered >= memberStart)
                return formPathMemberLink(editor, page, project, segments, memberStart, hovered,
                    regionStart, skip);
            int limit = hovered < 2 ? 2 : hovered + 2 - hovered % 2;
            for (int count = Math.min(segments.length, limit); count >= 2; count--)
            {
                if (count > 2 && count % 2 != 0)
                    continue; // после «Тип.Имя» идут пары «Вид.Имя»
                String raw = String.join(".", java.util.Arrays.copyOf(segments, count)); //$NON-NLS-1$
                if (GoToDefinition.resolveEObjectByQualifiedName(normalizeFullName(segments, count), project)
                    instanceof MdObject target)
                {
                    boolean onTail = offset - regionStart > skip + raw.length();
                    // «Обработка.Имя.Форма» с указателем на роли формы — переходы к основной форме,
                    // а не к объекту.
                    if (onTail && count == 2 && segments.length == 3 && hovered == 2)
                    {
                        BasicForm roleForm = BslLiteralValues.roleForm(target, segments[2]);
                        if (roleForm != null)
                            return new TypeHyperlink(new Region(regionStart, fullLength), "Форма", roleForm, editor,
                                page);
                    }
                    if (segmentOnly && onTail)
                        return null;
                    // «Справочники.Имя.Метод» с указателем на методе — в метод модуля менеджера,
                    // а не в меню объекта.
                    if (onTail && count == 2 && segments.length == 3 && MdTypeMapping.ruPluralToRu(segments[0]) != null)
                        return new ManagerMethodHyperlink(new Region(regionStart, fullLength),
                            String.join(".", segments), project.getProject(), editor, page); //$NON-NLS-1$
                    // Иной хвост — ссылкой подсвечиваем имя целиком.
                    int length = onTail ? fullLength : skip + raw.length();
                    return new TypeHyperlink(new Region(regionStart, length), raw, target, editor, page);
                }
            }
            return null;
        }
        catch (RuntimeException | LinkageError e)
        {
            return null;
        }
    }

    /** Начало сегментов-реквизитов после «…Форма.<Имя>.» / «ОбщаяФорма.<Имя>.»; иначе -1. */
    private static int formMemberStart(String[] segments)
    {
        if (segments == null || segments.length < 3)
            return -1;
        if (isRuOrEn(segments[0], "ОбщаяФорма", "CommonForm")) //$NON-NLS-1$ //$NON-NLS-2$
            return 2;
        for (int i = 0; i + 1 < segments.length; i += 2)
            if (isRuOrEn(segments[i], "Форма", "Form")) //$NON-NLS-1$ //$NON-NLS-2$
                return i + 2;
        return -1;
    }

    private static boolean isRuOrEn(String value, String ru, String en)
    {
        return ru.equalsIgnoreCase(value) || en.equalsIgnoreCase(value);
    }

    /**
     * Реквизит формы или вложенный реквизит в пути «…Форма.<Имя>.<Реквизит>…»: переход на сам
     * реквизит, а не на форму. {@code null} — цель не найдена; форму в этом случае не подставляем.
     */
    private static IHyperlink formPathMemberLink(BslXtextEditor editor, IWorkbenchPage page,
        IV8Project project, String[] segments, int memberStart, int hovered, int regionStart, int skip)
    {
        if (project == null || memberStart <= 0 || hovered < memberStart)
            return null;
        if (!(GoToDefinition.resolveEObjectByQualifiedName(
            normalizeFullName(segments, memberStart), project) instanceof BasicForm basicForm))
            return null;
        com._1c.g5.v8.dt.metadata.mdclass.AbstractForm abstractForm = basicForm.getForm();
        if (abstractForm != null && abstractForm.eIsProxy())
            abstractForm = (com._1c.g5.v8.dt.metadata.mdclass.AbstractForm)EcoreUtil.resolve(abstractForm,
                basicForm);
        if (!(abstractForm instanceof com._1c.g5.v8.dt.form.model.Form form) || form.eIsProxy())
            return null;
        com._1c.g5.v8.dt.form.model.AbstractFormAttribute attribute =
            formAttribute(form, segments[memberStart]);
        if (attribute == null)
            return null;
        IRegion region = memberRegion(regionStart + skip, segments, hovered);
        if (hovered == memberStart)
            return new FormElementHyperlink(region, attribute, editor, page);
        java.util.List<String> dataPath = new java.util.ArrayList<>();
        for (int i = memberStart; i <= hovered; i++)
            dataPath.add(segments[i]);
        // Вложенный реквизит: родные типы формы (с дополнительными реквизитами), затем источник
        // найденного свойства — реквизит/колонка формы или строка данных формы.
        EObject contextProperty = formContextProperty(form, attribute);
        IHyperlink link = contextProperty == null ? null
            : nestedMemberLink(contextProperty, segments, memberStart, hovered, region, basicForm, dataPath,
                editor, page);
        // Тип данных формы может быть без источника — тогда цель ищем по объявленному типу.
        return link != null ? link
            : nestedMemberLink(attribute, segments, memberStart, hovered, region, basicForm, dataPath,
                editor, page);
    }

    /** Проход по вложенным сегментам от {@code start} до {@code hovered} и ссылка на цель. */
    private static IHyperlink nestedMemberLink(EObject start, String[] segments, int memberStart,
        int hovered, IRegion region, BasicForm basicForm, java.util.List<String> dataPath,
        BslXtextEditor editor, IWorkbenchPage page)
    {
        EObject current = start;
        java.util.List<TypeItem> types = Activator.docCommentMemberTypes(current);
        for (int i = memberStart + 1; i <= hovered; i++)
        {
            Property found = Activator.docCommentMember(types, segments[i]);
            if (found == null)
                return null;
            current = found;
            types = Activator.docCommentMemberTypes(found);
        }
        return memberHyperlink(current, region, basicForm, dataPath, editor, page);
    }

    private static com._1c.g5.v8.dt.form.model.AbstractFormAttribute formAttribute(
        com._1c.g5.v8.dt.form.model.Form form, String name)
    {
        if (name == null || form.getAttributes() == null)
            return null;
        for (com._1c.g5.v8.dt.form.model.FormAttribute attribute : form.getAttributes())
            if (attribute != null && attribute.getName() != null
                && name.equalsIgnoreCase(attribute.getName()))
                return attribute;
        return null;
    }

    /** Свойство контекста формы для реквизита — носитель родного типа данных формы. */
    private static EObject formContextProperty(com._1c.g5.v8.dt.form.model.Form form,
        com._1c.g5.v8.dt.form.model.AbstractFormAttribute attribute)
    {
        if (form.getFormContext() == null)
            return null;
        for (Property property : form.getFormContext().getProperties())
            if (property instanceof DerivedProperty derived && derived.getSource() == attribute)
                return property;
        String uri = EcoreUtil.getURI(attribute).toString();
        for (Property property : form.getFormContext().getProperties())
            if (property instanceof DerivedProperty derived && derived.getSource() != null
                && uri.equals(EcoreUtil.getURI(derived.getSource()).toString()))
                return property;
        return null;
    }

    private static IHyperlink memberHyperlink(EObject member, IRegion region, BasicForm basicForm,
        java.util.List<String> dataPath, BslXtextEditor editor, IWorkbenchPage page)
    {
        if (member instanceof com._1c.g5.v8.dt.form.model.AbstractFormAttribute
            || member instanceof com._1c.g5.v8.dt.form.model.FormItem)
            return new FormElementHyperlink(region, member, editor, page);
        if (member instanceof Property property)
        {
            EObject source = property instanceof DerivedProperty derived ? derived.getSource() : null;
            if (source instanceof com._1c.g5.v8.dt.form.model.AbstractFormAttribute
                || source instanceof com._1c.g5.v8.dt.form.model.FormItem)
                return new FormElementHyperlink(region, source, editor, page);
            return new FormDataMemberHyperlink(region, basicForm, dataPath, page);
        }
        return null;
    }

    private static IRegion memberRegion(int pathStart, String[] segments, int hovered)
    {
        int offset = pathStart;
        for (int i = 0; i < hovered; i++)
            offset += segments[i].length() + 1;
        return new Region(offset, segments[hovered].length());
    }

    /**
     * Готовая ссылка на сегмент пути через форму по тексту документа: нужна в UI-потоке,
     * где читать модель нельзя. Иначе штатная ссылка EDT открывает объект метаданных раньше,
     * чем фоновая проверка заменит её.
     */
    private static DeferredFormMemberHyperlink deferredFormMemberLink(BslXtextEditor editor,
        IWorkbenchPage page, ITextViewer viewer, IRegion region)
    {
        if (editor == null || page == null || region == null
            || !(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        Object[] found = formMemberPathAtDocument(document, region.getOffset());
        if (found == null)
            return null;
        String[] segments = (String[])found[0];
        int memberStart = ((Integer)found[1]).intValue();
        int hovered = ((Integer)found[2]).intValue();
        int pathStart = ((Integer)found[3]).intValue();
        IV8ProjectManager manager = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
        IV8Project project = manager == null ? null : manager.getProject(document.getResourceURI());
        if (project == null)
            return null;
        return new DeferredFormMemberHyperlink(memberRegion(pathStart, segments, hovered), segments,
            memberStart, hovered, pathStart, project, editor, page);
    }

    /** Путь к реквизиту через форму в строке документа; {@code null} — это не такой путь. */
    private static Object[] formMemberPathAtDocument(org.eclipse.jface.text.IDocument document, int offset)
    {
        try
        {
            int line = document.getLineOfOffset(offset);
            int lineStart = document.getLineOffset(line);
            String text = document.get(lineStart, document.getLineLength(line));
            int position = offset - lineStart;
            int left = position;
            int right = position;
            while (left > 0 && isTypeNameChar(text.charAt(left - 1)))
                left--;
            while (right < text.length() && isTypeNameChar(text.charAt(right)))
                right++;
            while (left < right && text.charAt(left) == '.')
                left++;
            while (right > left && text.charAt(right - 1) == '.')
                right--;
            if (left >= right)
                return null;
            String path = text.substring(left, right);
            String[] segments = path.split("\\.", -1); //$NON-NLS-1$
            if (segments.length < 4)
                return null;
            String first = segments[0];
            if (!MdTypeMapping.isKnownMdRootType(first) && MdTypeMapping.ruPluralToRu(first) == null
                && !GoToDefinition.TYPE_SUFFIX_MAP.containsKey(first))
                return null;
            int memberStart = formMemberStart(segments);
            if (memberStart < 0 || segments.length <= memberStart)
                return null;
            int local = Math.max(0, Math.min(path.length(), position - left));
            int hovered = 0;
            for (int i = 0; i < local; i++)
                if (path.charAt(i) == '.')
                    hovered++;
            if (hovered < memberStart || hovered >= segments.length)
                return null;
            return new Object[] { segments, Integer.valueOf(memberStart), Integer.valueOf(hovered),
                Integer.valueOf(lineStart + left), Integer.valueOf(segments[hovered].length()) };
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return null;
        }
    }

    /** Отложенная ссылка: путь уже разобран, форма и строка разрешаются при открытии. */
    private static final class DeferredFormMemberHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final String[] segments;
        private final int memberStart;
        private final int hovered;
        private final int pathStart;
        private final IV8Project project;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        DeferredFormMemberHyperlink(IRegion region, String[] segments, int memberStart, int hovered,
            int pathStart, IV8Project project, BslXtextEditor source, IWorkbenchPage page)
        {
            this.region = region;
            this.segments = segments;
            this.memberStart = memberStart;
            this.hovered = hovered;
            this.pathStart = pathStart;
            this.project = project;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return segments[hovered]; }

        @Override
        public void open()
        {
            IHyperlink link = formPathMemberLink(source, page, project, segments, memberStart, hovered,
                pathStart, 0);
            if (link != null)
                link.open();
        }
    }

    private static final class FormElementHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final EObject target;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        private final String text;

        FormElementHyperlink(IRegion region, EObject target, BslXtextEditor source, IWorkbenchPage page)
        {
            this(region, target, source, page, "Перейти к реквизиту формы"); //$NON-NLS-1$
        }

        FormElementHyperlink(IRegion region, EObject target, BslXtextEditor source, IWorkbenchPage page, String text)
        {
            this.region = region;
            this.target = target;
            this.source = source;
            this.page = page;
            this.text = text;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return text; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                if (FormEditorHook.openFormElement(page, target) != null)
                    scope.markOpened();
            }
        }
    }

    /**
     * Строка данных формы для вложенного реквизита в ссылке комментария. Открывается редактор
     * формы и выделяется путь в дереве реквизитов формы ({@code Объект → Команды}) — той же
     * механикой, что и остальные переходы к реквизитам формы, без редактора метаданных.
     */
    private static final class FormDataMemberHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final BasicForm form;
        private final java.util.List<String> dataPath;
        private final IWorkbenchPage page;

        FormDataMemberHyperlink(IRegion region, BasicForm form, java.util.List<String> dataPath,
            IWorkbenchPage page)
        {
            this.region = region;
            this.form = form;
            this.dataPath = dataPath;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText()
        {
            return dataPath == null || dataPath.isEmpty() ? "Перейти к реквизиту формы" //$NON-NLS-1$
                : dataPath.get(dataPath.size() - 1);
        }

        @Override
        public void open()
        {
            FormEditorHook.openFormDataPath(page, form, dataPath);
        }
    }

    /**
     * В комментарии всё имя «ОбщийМодуль.Метод» ведёт к методу.
     * В литерале имя модуля открывает меню объекта метаданных, имя метода ведёт к методу.
     */
    private static IHyperlink commonModuleMethodLink(BslXtextEditor editor, IWorkbenchPage page, ITextViewer viewer,
        int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document) || document.getResourceURI() == null)
            return null;
        try
        {
            CommonModuleMethodName found = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                BslNodeLookup.read(parsed ->
                {
                    if (parsed == null || parsed.getParseResult() == null)
                        return null;
                    ILeafNode leaf = literalLeaf(parsed, offset);
                    if (leaf == null && offset > 0)
                        leaf = literalLeaf(parsed, offset - 1);
                    boolean inComment = leaf == null;
                    if (inComment)
                    {
                        leaf = commentLeaf(parsed, offset);
                        if (leaf == null && offset > 0)
                            leaf = commentLeaf(parsed, offset - 1);
                    }
                    if (leaf == null)
                        return null;
                    String text = leaf.getText();
                    int leafStart = leaf.getOffset();
                    if (inComment && (leafStart + text.length() > document.getLength()
                        || !text.equals(document.get(leafStart, text.length()))))
                        return null;
                    return commonModuleMethodName(text, leafStart, offset, inComment);
                }, resource));
            // #region agent log
            // #endregion
            if (found == null)
                return null;
            String name = document.get(found.start(), found.length());
            String moduleName = name.substring(0, found.moduleLength());
            String methodName = name.substring(found.moduleLength() + 1);
            IV8ProjectManager manager = (IV8ProjectManager) Global.getServiceByClass(IV8ProjectManager.class);
            IV8Project project = manager == null ? null : manager.getProject(document.getResourceURI());
            EObject resolved = project == null ? null
                : GoToDefinition.resolveEObjectByQualifiedName("ОбщийМодуль." + moduleName, project); //$NON-NLS-1$
            // #region agent log
            // #endregion
            if (!(resolved instanceof CommonModule module))
                return null;
            if (!found.inComment() && offset <= found.start() + found.moduleLength())
                return new TypeHyperlink(new Region(found.start(), found.moduleLength()), moduleName, module, editor, page);
            // Метода в модуле нет — ссылки нет (как у обычного вызова).
            IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
            IFile file = lookup == null || module.getModule() == null ? null
                : lookup.getPlatformResource(module.getModule());
            String moduleText = file == null ? null : BslModuleMethodResolver.moduleText(file);
            int declarationLine = moduleText == null ? -1
                : GetRef.findMethodDeclarationLine(new org.eclipse.jface.text.Document(moduleText), methodName);
            // #region agent log
            // #endregion
            if (declarationLine < 0)
                return null;
            return new ManagerMethodHyperlink(new Region(found.start(), found.length()), name,
                project.getProject(), editor, page);
        }
        catch (RuntimeException | LinkageError | org.eclipse.jface.text.BadLocationException e)
        {
            // #region agent log
            // #endregion
            return null;
        }
    }

    private record CommonModuleMethodName(int start, int length, int moduleLength, boolean inComment) {}

    private static CommonModuleMethodName commonModuleMethodName(String text, int leafStart, int offset,
        boolean inComment)
    {
        int position = Math.max(0, Math.min(text.length(), offset - leafStart));
        int start = position;
        while (start > 0 && isTypeNameChar(text.charAt(start - 1)))
            start--;
        int end = position;
        while (end < text.length() && isTypeNameChar(text.charAt(end)))
            end++;
        if (inComment && end > start && text.charAt(end - 1) == '.')
            end--;
        int dot = text.indexOf('.', start);
        int secondDot = dot < 0 ? -1 : text.indexOf('.', dot + 1);
        // Ровно «Модуль.Метод»: оба имени непустые, вторая точка не допускается.
        if (position > end || dot <= start || dot >= end - 1 || secondDot >= 0 && secondDot < end)
            return null;
        return new CommonModuleMethodName(leafStart + start, end - start, dot - start, inComment);
    }

    private static final String METADATA_PREFIX = "Метаданные."; //$NON-NLS-1$

    /** «Справочники.Имя.Формы.Ф» /«СправочникСсылка.Имя» → «Справочник.Имя.Форма.Ф» (первые {@code count} сегментов). */
    private static String normalizeFullName(String[] segments, int count)
    {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++)
        {
            String segment = segments[i];
            if (i == 0)
            {
                String base = MdTypeMapping.ruPluralToRu(segment);
                if (base == null)
                    base = GoToDefinition.TYPE_SUFFIX_MAP.get(segment);
                if (base != null)
                    segment = base;
            }
            else if (i >= 2 && i % 2 == 0)
            {
                String singular = MdTypeMapping.systemLabelToSingular(segment);
                if (singular != null)
                    segment = singular;
            }
            if (i > 0)
                sb.append('.');
            sb.append(segment);
        }
        return sb.toString();
    }

    private static ILeafNode literalLeaf(XtextResource resource, int offset)
    {
        ILeafNode leaf = BslNodeLookup.findLeafNodeAtOffset(resource.getParseResult().getRootNode(), offset);
        return leaf != null && !leaf.isHidden()
            && NodeModelUtils.findActualSemanticObjectFor(leaf) instanceof StringLiteral ? leaf : null;
    }

    /**
     * Ссылка на объект метаданных по имени типа под {@code offset} в комментарии
     * (EDT делает ссылками только «см. …»). Вызывается лишь по Ctrl+наведению и по
     * команде перехода — при отрисовке модуля не участвует.
     */
    private static IHyperlink typeLink(BslXtextEditor editor, IWorkbenchPage page, ITextViewer viewer, int offset)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        try
        {
            return readModel(document, false, new IUnitOfWork<IHyperlink, XtextResource>()
            {
                @Override
                public IHyperlink exec(XtextResource resource) throws Exception
                {
                    if (resource == null || resource.getParseResult() == null || resource.getContents().isEmpty())
                        return null;
                    ILeafNode leaf = commentLeaf(resource, offset);
                    // Каретка сразу за именем в конце строки стоит уже на переводе строки.
                    if (leaf == null && offset > 0)
                        leaf = commentLeaf(resource, offset - 1);
                    if (leaf == null)
                        return null;
                    String text = leaf.getText();
                    int position = Math.max(0, Math.min(text.length(), offset - leaf.getOffset()));
                    int start = position;
                    while (start > 0 && isTypeNameChar(text.charAt(start - 1)))
                        start--;
                    int end = position;
                    while (end < text.length() && isTypeNameChar(text.charAt(end)))
                        end++;
                    while (start < end && text.charAt(start) == '.')
                        start++;
                    while (end > start && text.charAt(end - 1) == '.')
                        end--;
                    if (start >= end)
                        return null;
                    String name = text.substring(start, end);
                    IResourceServiceProvider services = resource.getResourceServiceProvider();
                    IScopeProvider scopes = services.get(IScopeProvider.class);
                    IQualifiedNameConverter converter = services.get(IQualifiedNameConverter.class);
                    if (scopes == null || converter == null)
                        return null;
                    // Тот же поиск типа по имени, что в BslDocumentationComment.computeType.
                    IScope scope = scopes.getScope(resource.getContents().get(0),
                        McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
                    IEObjectDescription description = scope == null ? null
                        : scope.getSingleElement(converter.toQualifiedName(name));
                    EObject object = description == null ? null : description.getEObjectOrProxy();
                    if (object != null && object.eIsProxy())
                        object = EcoreUtil.resolve(object, resource);
                    MdObject producer = object instanceof TypeItem type ? typeProducer(type) : null;
                    return producer == null ? null
                        : new TypeHyperlink(new Region(leaf.getOffset() + start, end - start), name, producer,
                            editor, page);
                }
            });
        }
        catch (RuntimeException | LinkageError e)
        {
            return null;
        }
    }

    /** Для TypeSet (в том числе определяемого типа) EDT хранит владельца через MdTypeSet. */
    static MdObject typeProducer(TypeItem type)
    {
        MdObject producer = MdTypeUtil.getTypeProducer(type);
        if (producer == null && type instanceof TypeSet)
            producer = org.eclipse.xtext.EcoreUtil2.getContainerOfType(type, MdObject.class);
        return producer;
    }

    /** Те же переходы, что у Ctrl-ссылки, для меню типа внутри подсказки. */
    static IHyperlink[] metadataTypeLinks(TypeItem type, BslXtextEditor source)
    {
        return metadataObjectLinks(typeProducer(type), source);
    }

    /** Имя таблицы запроса ведёт к тому же объекту метаданных и его модулям. */
    static IHyperlink[] metadataObjectLinks(MdObject target, BslXtextEditor source)
    {
        if (source == null || source.getSite() == null || source.getInternalSourceViewer() == null)
            return new IHyperlink[0];
        if (target == null)
            return new IHyperlink[0];
        if (target instanceof CommonModule)
            return new IHyperlink[] { new NavigatorHyperlink(new Region(0, 0), target) };
        IWorkbenchPage page = source.getSite().getPage();
        return metadataLinks(source.getInternalSourceViewer(), new IHyperlink[] {
            new TypeHyperlink(new Region(0, 0), "Объект", target, source, page) }, source, page);
    }

    static void openCommonModule(CommonModule target, BslXtextEditor source)
    {
        IFile file = null;
        boolean opened = false;
        try
        {
            IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
            var module = target.getModule();
            file = lookup == null || module == null ? null : lookup.getPlatformResource(module);
            if (file == null)
                return;
            IWorkbenchPage page = source != null && source.getSite() != null
                ? source.getSite().getPage() : Global.getActivePage();
            IEditorPart origin = source != null ? source : page == null ? null : page.getActiveEditor();
            try (HistoryScope scope = new HistoryScope(page, origin))
            {
                opened = GoToDefinition.openBslModuleInBackground(page, file, null);
                if (opened)
                    scope.markOpened();
            }
        }
        finally
        {
            Global.tempLog("common-module-hyperlink", "module=" + target.getName() + " file=" + file //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " opened=" + opened); //$NON-NLS-1$
        }
    }

    private static ILeafNode commentLeaf(XtextResource resource, int offset)
    {
        ILeafNode leaf = BslNodeLookup.findLeafNodeAtOffset(resource.getParseResult().getRootNode(), offset);
        return leaf != null && leaf.isHidden() && leaf.getText().startsWith("//") ? leaf : null;
    }

    private static boolean isTypeNameChar(char c)
    {
        return Character.isLetterOrDigit(c) || c == '_' || c == '.';
    }

    /**
     * Расширяем только список выбора ссылок: одиночный переход и штатные ссылки
     * форм/методов сохраняются. URI объекта разрешаем в ResourceSet документа,
     * как в BslSideHintOutlineInstall.resolveHandlerTargetInResourceSet.
     */
    private static <T> T readModel(IXtextDocument document, boolean tryOnly,
        IUnitOfWork<T, XtextResource> work)
    {
        IUnitOfWork<T, XtextResource> indexed = resource -> BslNodeLookup.read(work, resource);
        return tryOnly ? document.tryReadOnly(indexed) : document.readOnly(indexed);
    }

    private static IHyperlink[] metadataLinks(ITextViewer viewer, IHyperlink[] links,
        BslXtextEditor source, IWorkbenchPage page)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return links;
        try
        {
            // tryReadOnly делегирует в readOnly (IReadAccess, Xtext 2.33): это не tryLock.
            // Синхронизация BSL-документа может ждать задания разрешения ссылок модуля.
            IHyperlink[] extended = readModel(document, true, resource ->
            {
                if (resource == null)
                    return links;
                List<IHyperlink> result = new ArrayList<>();
                for (IHyperlink link : links)
                {
                    EObject target = null;
                    if (link instanceof TypeHyperlink type)
                        target = type.target;
                    else if (link instanceof XtextHyperlink xtext && xtext.getURI() != null
                        && !"bsl".equalsIgnoreCase(xtext.getURI().fileExtension())) //$NON-NLS-1$
                        target = resource.getResourceSet().getEObject(xtext.getURI(), true);
                    // EDT ссылается на producedTypes/managerType/type, а не на корень МД.
                    // Как для имени типа в комментарии, берём объект — производитель типа.
                    boolean typeTarget = target instanceof TypeItem;
                    if (target instanceof TypeItem type)
                        target = typeProducer(type);
                    if (!(target instanceof MdObject object))
                    {
                        result.add(link);
                        continue;
                    }
                    String title = object instanceof BasicForm ? "Форма" : "Объект";
                    // Основной переход (Ctrl+клик, клик в подсказке) открывает редактор объекта;
                    // в списке выбора его строки нет. У штатной ссылки сохраняем её обработчик.
                    result.add(new PrimaryHyperlink(!typeTarget && link instanceof XtextHyperlink xtext
                        ? new HistoryHyperlink(xtext, source, page, title)
                        : new TypeHyperlink(link.getHyperlinkRegion(), title, object, source, page)));
                    if (object instanceof BasicForm form)
                    {
                        // Страница «Данные» редактора формы — это страница владельца, её не предлагаем.
                        IFile module = formModuleFile(form);
                        if (module != null && fileHasContent(module))
                            result.add(new FileHyperlink(link.getHyperlinkRegion(), "Модуль формы", module,
                                source, page));
                    }
                    else if (object instanceof BasicTemplate)
                    {
                        result.add(new TypeHyperlink(link.getHyperlinkRegion(), "Макет", object, source, page));
                    }
                    else
                    {
                        boolean register = object instanceof BasicRegister;
                        // Имена и типы свойств подтверждены в .tmp/bundles/mdclass/model/MdClass.xcore.
                        EStructuralFeature instanceModule =
                            object.eClass().getEStructuralFeature(register ? "recordSetModule" : "objectModule"); //$NON-NLS-1$ //$NON-NLS-2$
                        EStructuralFeature managerModule = object.eClass().getEStructuralFeature("managerModule"); //$NON-NLS-1$
                        String dataPage = dataPageId(object, page);
                        if (instanceModule != null && moduleHasContent(object, instanceModule))
                            result.add(new TypeHyperlink(link.getHyperlinkRegion(),
                                register ? "Модуль набора записей" : "Модуль объекта",
                                object, instanceModule, source, page));
                        if (managerModule != null && moduleHasContent(object, managerModule))
                            result.add(new TypeHyperlink(link.getHyperlinkRegion(), "Модуль менеджера",
                                object, managerModule, source, page));
                        if (dataPage != null)
                            result.add(new DataHyperlink(link.getHyperlinkRegion(), object, dataPage, source, page));
                    }
                    if (object instanceof DefinedType definedType && definedType.getType() != null
                        && !definedType.getType().getTypes().isEmpty())
                        result.add(new CompositionHyperlink(link.getHyperlinkRegion(), definedType, source));
                    result.add(new NavigatorHyperlink(link.getHyperlinkRegion(), object));
                }
                return result.toArray(IHyperlink[]::new);
            });
            return extended != null ? extended : links;
        }
        catch (RuntimeException | LinkageError e)
        {
            return links;
        }
    }

    /** Не разрешаем ссылку на Module: для меню достаточно файла и открытого буфера. */
    private static boolean moduleHasContent(EObject target, EStructuralFeature feature)
    {
        Object value = target.eGet(feature, false);
        if (!(value instanceof EObject module))
            return false;
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        if (lookup == null)
            return true;
        IFile file = lookup.getPlatformResource(module);
        return file == null || fileHasContent(file);
    }

    private static boolean fileHasContent(IFile file)
    {
        var buffer = FileBuffers.getTextFileBufferManager().getTextFileBuffer(file.getFullPath(), LocationKind.IFILE);
        if (buffer != null && buffer.getDocument() != null)
            return !buffer.getDocument().get().isBlank();
        if (!file.exists())
            return false;
        String text = BslModuleMethodResolver.moduleText(file);
        // При ошибке чтения не считаем модуль пустым.
        return text == null || !text.isBlank();
    }

    /** Модуль формы лежит в папке формы (у общей формы — в папке объекта). */
    private static IFile formModuleFile(BasicForm form)
    {
        IResource folder = NavigatorResourceResolver.resolve(form);
        return folder instanceof IContainer container ? container.getFile(new Path("Module.bsl")) : null; //$NON-NLS-1$
    }

    private static String dataPageId(EObject target, IWorkbenchPage page)
    {
        EditorPageDescriptor descriptor = dataPageDescriptor(target, page);
        return descriptor == null ? null : descriptor.getPageId();
    }

    private static EditorPageDescriptor dataPageDescriptor(EObject target, IWorkbenchPage page)
    {
        OpenHelper helper = new OpenHelper(page);
        var input = helper.getEditorInput(target, null, null);
        if (input == null)
            return null;
        String editorId = helper.getEditorId(input);
        if (editorId == null)
            return null;
        // Тот же реестр, которым DtGranularEditor.addPages наполняет редактор.
        for (EditorPageDescriptor descriptor : IEditorPagesRegistry.INSTANCE.getEditorPages(editorId, target))
            if (descriptor.getPageId().endsWith(".pages.data")) //$NON-NLS-1$
                return descriptor;
        return null;
    }

    private static final class DataHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final MdObject target;
        private final String pageId;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        DataHyperlink(IRegion region, MdObject target, String pageId, BslXtextEditor source, IWorkbenchPage page)
        {
            this.region = region;
            this.target = target;
            this.pageId = pageId;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "Данные"; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                // Редактор выбирает начальную страницу по свойству во входе
                // (DtGranularEditor.getPageForFeatureOrDefault), поэтому передаём свойство
                // страницы «Данные» — тогда первая страница не мелькает.
                EditorPageDescriptor descriptor = dataPageDescriptor(target, page);
                List<EStructuralFeature> features = descriptor == null ? null : descriptor.getFeatures();
                EStructuralFeature feature = features == null || features.isEmpty() ? null : features.get(0);
                IEditorPart editor = feature != null ? new OpenHelper(page).openEditor(target, feature)
                    : new OpenHelper(page).openEditor(target);
                if (editor instanceof DtGranularEditor<?> granular)
                {
                    scope.markOpened();
                    // Только что открытый редактор сначала показывает страницу загрузки и
                    // добавляет свои страницы позже — до этого setActivePage возвращает null.
                    if (granular.setActivePage(pageId) == null)
                        retryActivatePage(granular, pageId, 1);
                }
            }
        }

        private static void retryActivatePage(DtGranularEditor<?> editor, String pageId, int attempt)
        {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed() || attempt > 40)
                return;
            display.timerExec(100, () ->
            {
                if (editor.getSite() == null || editor.getSite().getPage() == null
                    || editor.getSite().getPage().findEditor(editor.getEditorInput()) != editor)
                    return;
                if (editor.setActivePage(pageId) == null)
                    retryActivatePage(editor, pageId, attempt + 1);
            });
        }
    }

    /** Переход по клику на саму ссылку; в списке выбора ссылок не показывается. */
    static boolean isPrimary(IHyperlink link)
    {
        return link instanceof PrimaryHyperlink;
    }

    private static final class PrimaryHyperlink implements IHyperlink
    {
        private final IHyperlink delegate;

        PrimaryHyperlink(IHyperlink delegate)
        {
            this.delegate = delegate;
        }

        @Override public IRegion getHyperlinkRegion() { return delegate.getHyperlinkRegion(); }
        @Override public String getTypeLabel() { return delegate.getTypeLabel(); }
        @Override public String getHyperlinkText() { return delegate.getHyperlinkText(); }
        @Override public void open() { delegate.open(); }
    }

    private static final class NavigatorHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final MdObject target;

        NavigatorHyperlink(IRegion region, MdObject target)
        {
            this.region = region;
            this.target = target;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "В навигаторе"; }
        @Override public void open() { NavigatorReveal.revealAndActivateIfHidden(target); }
    }

    /** Состав определяемого типа — тот же просмотр, что «Открыть типы» в меню ячейки типа. */
    private static final class CompositionHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final DefinedType target;
        private final BslXtextEditor source;

        CompositionHyperlink(IRegion region, DefinedType target, BslXtextEditor source)
        {
            this.region = region;
            this.target = target;
            this.source = source;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "Состав"; }
        @Override public void open() { SelectTypeDialogHook.openReadOnly(source.getSite().getShell(), target.getType(), target); }
    }

    private static final class FileHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final String name;
        private final IFile file;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        FileHyperlink(IRegion region, String name, IFile file, BslXtextEditor source, IWorkbenchPage page)
        {
            this.region = region;
            this.name = name;
            this.file = file;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return name; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                if (GoToDefinition.openBslModuleInBackground(page, file, null))
                    scope.markOpened();
            }
        }
    }

    private static IHyperlink[] callingModuleLinks(ITextViewer viewer, IHyperlink[] links,
        BslXtextEditor source, IWorkbenchPage page, CallingModuleContext context)
    {
        if (context == null)
            return links;
        IFile caller = source.getEditorInput().getAdapter(IFile.class);
        String name = BslCallingModules.moduleName(caller);
        if (name == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return links;
        List<CallingModuleCandidate> candidates = ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
            if (resource == null || resource.getResourceSet() == null)
                return null;
            var parse = resource.getParseResult();
            if (parse == null || !parse.getRootNode().getText().equals(document.get()))
                return null;
            List<CallingModuleCandidate> found = new ArrayList<>();
            for (IHyperlink link : links)
            {
                IHyperlink original = link instanceof HistoryHyperlink history ? history.delegate : link;
                if (!(original instanceof XtextHyperlink xtext) || xtext.getURI() == null
                    || xtext.getURI().trimFragment().equals(resource.getURI().trimFragment()))
                    continue;
                // Команда предлагается только на самом вызове, а не на имени в комментарии.
                EObject at = BslNodeLookup.resolveContainedElementAt(resource, link.getHyperlinkRegion().getOffset());
                Invocation call = org.eclipse.xtext.EcoreUtil2.getContainerOfType(at, Invocation.class);
                if (call == null || call.getParams().stream().noneMatch(java.util.Objects::nonNull))
                    continue;
                EObject target = resource.getResourceSet().getEObject(xtext.getURI(), true);
                var method = ParamHintHtmlModifier.ParameterSeeLinks.sourceMethod(target);
                if (method == null || method.eIsProxy() || method.eResource() == null)
                    continue;
                List<Integer> knownArguments = new ArrayList<>();
                for (int index = 0; index < call.getParams().size(); index++)
                {
                    BslNodeLookup.checkCanceled();
                    var argument = call.getParams().get(index);
                    if (argument != null
                        && BslCallingModules.hasKnownType(BslStructureInsertCommentTypes.editorExpressionTypes(argument)))
                        knownArguments.add(index);
                }
                if (!knownArguments.isEmpty())
                    found.add(new CallingModuleCandidate(link, xtext, method.eResource().getURI().trimFragment(),
                        method.getName(), List.copyOf(knownArguments)));
            }
            return found;
        });
        // Модель исходного модуля уже отпущена: чтение цели не задерживает штатный переход.
        if (candidates == null)
        {
            context.incomplete = true;
            return links;
        }
        if (candidates.isEmpty())
            return links;
        List<IHyperlink> result = new ArrayList<>(List.of(links));
        java.util.Set<String> added = new java.util.HashSet<>();
        for (CallingModuleCandidate candidate : candidates)
        {
            BslNodeLookup.checkCanceled();
            IFile targetFile = ForeignModuleModel.fileOf(candidate.moduleUri());
            if (targetFile == null)
                continue;
            IXtextDocument targetDocument = context.document(targetFile);
            Boolean eligible;
            if (targetDocument != null)
                eligible = ContentAssistSessionReloader.readOnlyPeekAst(targetDocument, resource -> {
                    var parse = resource == null ? null : resource.getParseResult();
                    if (parse == null || !parse.getRootNode().getText().equals(targetDocument.get()))
                        return null;
                    return callingModuleAvailable(resource, candidate, name, context);
                });
            else
                eligible = ForeignModuleModel.readShared(candidate.moduleUri(), targetFile, BslNodeLookup::checkCanceled,
                    resource -> callingModuleAvailable(resource, candidate, name, context)).value();
            if (eligible == null)
            {
                context.incomplete = true;
                Global.tempLog("bsl-add-calling-module", "model unavailable: " + candidate.moduleUri());
            }
            else if (eligible && added.add(candidate.moduleUri() + "#" + candidate.methodName()))
            {
                IHyperlink link = candidate.link();
                result.set(result.indexOf(link), new HistoryHyperlink(candidate.xtext(), source, page, "Перейти"));
                result.add(new AddCallingModuleHyperlink(link.getHyperlinkRegion(),
                    candidate.moduleUri(), candidate.methodName(), name, context, source, page));
            }
        }
        IHyperlink[] sorted = result.toArray(IHyperlink[]::new);
        sortQualifiedMethodLinks(sorted);
        return sorted;
    }

    private static Boolean callingModuleAvailable(Resource resource, CallingModuleCandidate candidate,
        String caller, CallingModuleContext context)
    {
        if (resource.getContents().isEmpty() || !(resource.getContents().get(0) instanceof Module module))
            return null;
        for (Method method : module.allMethods())
            if (candidate.methodName().equalsIgnoreCase(method.getName()))
                return BslCallingModules.names(method).stream().noneMatch(caller::equalsIgnoreCase)
                    && BslCallingModules.canAdd(method, candidate.knownArguments(), context::observe);
        return null;
    }

    private record CallingModuleCandidate(IHyperlink link, XtextHyperlink xtext, URI moduleUri, String methodName,
        List<Integer> knownArguments) {}

    /** Документы захватываются в UI, фон читает готовую модель настоящего редактора. */
    private static final class CallingModuleContext
    {
        private record Dependency(IFile file, IXtextDocument document, String stamp) {}
        private final java.util.Map<IFile, Dependency> open;
        private final java.util.Map<IFile, Dependency> used = new java.util.concurrent.ConcurrentHashMap<>();
        private volatile boolean incomplete;
        private volatile BslCallingModules.CallSources parameterCalls;

        private CallingModuleContext(java.util.Map<IFile, Dependency> open)
        {
            this.open = open;
        }

        static CallingModuleContext capture()
        {
            java.util.Map<IFile, Dependency> open = new java.util.HashMap<>();
            for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
                for (IWorkbenchPage page : window.getPages())
                    for (var reference : page.getEditorReferences())
                    {
                        IEditorPart part = reference.getEditor(false);
                        BslXtextEditor editor = part == null ? null : GetRef.getActiveBslEditor(part);
                        if (editor == null || editor.getEditorInput() == null)
                            continue;
                        IFile file = editor.getEditorInput().getAdapter(IFile.class);
                        IXtextDocument document = editor.getDocument();
                        if (file != null && document != null)
                            open.put(file, new Dependency(file, document, ForeignModuleModel.stamp(file, document)));
                    }
            return new CallingModuleContext(open);
        }

        IXtextDocument document(IFile file)
        {
            if (file == null)
                return null;
            return used.computeIfAbsent(file, key -> {
                Dependency dependency = open.get(key);
                return dependency != null ? dependency : new Dependency(key, null, ForeignModuleModel.stamp(key, null));
            }).document();
        }

        void observe(EObject object)
        {
            if (object instanceof Module && object.eResource() != null)
                document(ForeignModuleModel.fileOf(object.eResource().getURI()));
        }

        /** Только UI. Проверяется также открытие/закрытие редакторов использованных модулей. */
        boolean isCurrent()
        {
            var calls = parameterCalls;
            if (incomplete || calls != null && !calls.isCurrent())
                return false;
            for (Dependency dependency : used.values())
            {
                IXtextDocument document = ForeignModuleModel.openDocument(dependency.file());
                String stamp = ForeignModuleModel.stamp(dependency.file(), document);
                if (document != dependency.document() || !stamp.equals(dependency.stamp()))
                {
                    return false;
                }
            }
            return true;
        }
    }

    private static final class AddCallingModuleHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final org.eclipse.emf.common.util.URI target;
        private final String methodName;
        private final String caller;
        private final CallingModuleContext context;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        AddCallingModuleHyperlink(IRegion region, URI target, String methodName,
            String caller, CallingModuleContext context, BslXtextEditor source, IWorkbenchPage page)
        {
            this.region = region;
            this.target = target;
            this.methodName = methodName;
            this.caller = caller;
            this.context = context;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "Добавить в вызывающие модули"; }

        @Override
        public void open()
        {
            try (HistoryScope history = new HistoryScope(page, source))
            {
                if (!context.isCurrent())
                    return;
                IFile file = ForeignModuleModel.fileOf(target);
                if (GoToDefinition.editBslModule(page, file, this::addCallingModule))
                    history.markOpened();
            }
            catch (RuntimeException error)
            {
                ToastNotification.show("Вызывающие модули", "Не удалось изменить комментарий: " + error.getMessage(), 5000);
            }
        }

        private void addCallingModule(BslXtextEditor editor)
        {
            try
            {
                if (!editor.isEditable())
                    return;
                IXtextDocument document = editor.getDocument();
                BslCallingModules.Edit edit = document.readOnly(resource -> {
                    if (resource == null || resource.getContents().isEmpty()
                        || !(resource.getContents().get(0) instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                        return null;
                    for (var method : module.allMethods())
                        if (methodName.equalsIgnoreCase(method.getName()))
                            return BslCallingModules.addition(method, document, caller);
                    return null;
                });
                if (edit != null)
                {
                    document.replace(edit.offset(), 0, edit.text());
                    editor.selectAndReveal(edit.offset(), edit.text().length());
                }
            }
            catch (Exception error)
            {
                ToastNotification.show("Вызывающие модули", "Не удалось изменить комментарий: " + error.getMessage(), 5000);
            }
        }
    }

    /**
     * Метод модуля менеджера по тексту «Справочники.Имя.Метод» или общего модуля «Модуль.Метод» —
     * тот же переход, что Ctrl+F12.
     */
    private static final class ManagerMethodHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final String name;
        private final IProject project;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        ManagerMethodHyperlink(IRegion region, String name, IProject project, BslXtextEditor source,
            IWorkbenchPage page)
        {
            this.region = region;
            this.name = name;
            this.project = project;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return name; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                if (DtGranularEditorHook.openModuleInBackground(() ->
                    GoToDefinition.jump(name, source.getSite().getShell(), page, project, false)))
                    scope.markOpened();
            }
        }
    }

    private static final class TypeHyperlink implements IHyperlink
    {
        private final IRegion region;
        private final String name;
        private final MdObject target;
        private final EStructuralFeature moduleFeature;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        TypeHyperlink(IRegion region, String name, MdObject target, BslXtextEditor source, IWorkbenchPage page)
        {
            this(region, name, target, null, source, page);
        }

        TypeHyperlink(IRegion region, String name, MdObject target, EStructuralFeature moduleFeature,
            BslXtextEditor source, IWorkbenchPage page)
        {
            this.region = region;
            this.name = name;
            this.target = target;
            this.moduleFeature = moduleFeature;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return name; }

        @Override
        public void open()
        {
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                // OpenHelper.getFile использует feature именно для открытия BSL-модуля
                // (подтверждено в .tmp/bundles/dt-ui/OpenHelper.bytecode.javap.txt).
                if (moduleFeature != null)
                {
                    OpenHelper helper = new OpenHelper(page);
                    IEditorPart editor = DtGranularEditorHook.openModuleInBackground(() ->
                        helper.openEditor(target, moduleFeature));
                    if (editor != null)
                        scope.markOpened();
                }
                else
                {
                    CompareConfigOpenObjectHandler.openInEditor(target, source, source.getSite().getShell());
                    scope.markOpened();
                }
            }
        }
    }

    private static void attach(Event event)
    {
        if (!(event.widget instanceof StyledText text) || text.isDisposed()
            || (event.stateMask & SWT.MOD1) == 0 || !PlatformUI.isWorkbenchRunning())
            return;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window == null ? null : window.getActivePage();
        BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActivePart());
        if (editor == null)
            return;
        ITextViewer viewer = editor.getInternalSourceViewer();
        if (viewer == null || viewer.getTextWidget() != text)
            return;
        Object value = Global.getField(viewer, "fHyperlinkDetectors");
        if (!(value instanceof IHyperlinkDetector[] detectors))
            return;
        // TextViewer и HyperlinkManager используют один массив (проверено в
        // .tmp/bundles/jface-text/). setHyperlinkDetectors вызвал бы dispose
        // действующих детекторов. Меняем только элементы общего массива.
        synchronized (detectors)
        {
            for (int i = 0; i < detectors.length; i++)
            {
                IHyperlinkDetector detector = detectors[i];
                if (detector == null || detector instanceof HistoryDetector
                    || !"com._1c.g5.v8.dt.bsl.ui.editor.CustomHyperlinkDetector"
                        .equals(detector.getClass().getName()))
                    continue;
                detectors[i] = detector instanceof IHyperlinkDetectorExtension2
                    ? new ModifiedHistoryDetector(detector, editor, page)
                    : new HistoryDetector(detector, editor, page);
            }
        }
    }

    private static class HistoryDetector implements IHyperlinkDetector, IHyperlinkDetectorExtension
    {
        final IHyperlinkDetector delegate;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        HistoryDetector(IHyperlinkDetector delegate, BslXtextEditor source, IWorkbenchPage page)
        {
            this.delegate = delegate;
            this.source = source;
            this.page = page;
        }

        /** Ссылки, досчитанные в фоне для последнего положения указателя. */
        private volatile DetectedLinks detected;
        /** Готовый основной переход до расчёта меню. Только UI-поток. */
        private DetectedLinks primaryTransition;
        /** Только UI-поток. */
        private Job pendingJob;
        private long pendingStamp;
        private int pendingOffset;
        private boolean pendingMultiple;
        private CallingModuleContext pendingContext;
        private volatile long generation;
        private volatile boolean disposed;
        /** Только UI-поток: описание параметра для текущего смещения, чтобы Ctrl+клик не ждал фон. */
        private long describedStamp = Long.MIN_VALUE;
        private int describedOffset = -2;
        private ParameterDescriptionLink describedLink;
        private final ISchedulingRule detectionRule = new ISchedulingRule()
        {
            @Override public boolean contains(ISchedulingRule rule) { return rule == this; }
            @Override public boolean isConflicting(ISchedulingRule rule) { return rule == this; }
        };

        @Override
        public IHyperlink[] detectHyperlinks(ITextViewer viewer, IRegion region, boolean multiple)
        {
            // Наведение с Ctrl идёт в UI-потоке, а блокировку документа секундами держат
            // проверки и раскраска (и tryReadOnly её ждёт). Свои ссылки читают модель модуля —
            // в UI берём только готовый результат, промах досчитываем в фоне.
            boolean click = Boolean.TRUE.equals(CTRL_CLICK.get());
            if (region == null || Display.getCurrent() == null
                || !(viewer.getDocument() instanceof IDocumentExtension4 document))
                return detectBase(viewer, region, multiple && !click,
                    () -> coveringOnly(delegate.detectHyperlinks(viewer, region, multiple && !click), region));
            long stamp = document.getModificationStamp();
            if (click)
            {
                DetectedLinks primary = primaryTransition;
                cancelPending();
                if (primary != null && primary.stamp() == stamp && primary.covers(region.getOffset()))
                    return primary.links().clone();
            }
            DetectedLinks ready = detected;
            if (!click && ready != null && ready.stamp() == stamp && ready.multiple() == multiple
                && ready.covers(region.getOffset()) && (ready.context() == null || ready.context().isCurrent()))
                return ready.links() == null ? null : ready.links().clone();
            IHyperlink[] stock = coveringOnly(delegate.detectHyperlinks(viewer, region, multiple), region);
            DeferredFormMemberHyperlink deferred = deferredFormMemberLink(source, page, viewer, region);
            IHyperlink[] result = deferred != null ? new IHyperlink[] { deferred }
                : stock == null ? null : stock.clone();
            if (deferred == null && result != null)
                for (int i = 0; i < result.length; i++)
                    if (result[i] instanceof XtextHyperlink link)
                        result[i] = withHistory(link, viewer, region);
            sortQualifiedMethodLinks(result);
            // Наведение не читает модель: ссылку дописывает фон. Ctrl+клик (mouseDown)
            // запрашивает ссылки один раз и сразу открывает первую — здесь описание нужно сразу.
            // Готовая модель читается без ожидания; если её нет, остаётся штатный переход.
            if (linksFormalParam(stock) || click && (stock == null || stock.length == 0))
            {
                ParameterDescriptionLink described = parameterDescriptionAt(viewer, stamp, region.getOffset());
                if (described != null && described.declaration())
                    result = descriptionFirst(result, described.link(), multiple);
            }
            // Для клика отдаём одну ссылку; при отсутствии готовой цели свойства
            // само открытие может разрешить её штатным отложенным переходом.
            if (click)
            {
                if (result != null && result.length > 0)
                    return new IHyperlink[] { result[0] };
                DeferredPropertyHyperlink property = deferredPropertyDefinition(source, page, viewer, region.getOffset());
                Global.tempLog("bsl-property-definition", "ctrl-click offset=" + region.getOffset()
                    + " deferred=" + (property != null));
                return property != null ? new IHyperlink[] { property } : null;
            }
            DetectedLinks primary = primaryTransition;
            if (result != null && result.length > 0
                && (primary == null || primary.stamp() != stamp || !primary.covers(region.getOffset())))
                rememberPrimaryTransition(stamp, region.getOffset(), result[0]);
            // Список переходов к присваиваниям показываем только после формирования подписей и сортировки.
            boolean assignmentMenu = multiple && result != null && result.length > 1
                && viewer.getDocument() instanceof IXtextDocument xtext && stockVariableMenu(xtext, result);
            IHyperlink[] shown = assignmentMenu ? null : result;
            scheduleDetect(viewer, region, multiple, stock, shown, document, stamp, assignmentMenu);
            return shown;
        }

        private ParameterDescriptionLink parameterDescriptionAt(ITextViewer viewer, long stamp, int offset)
        {
            if (describedStamp == stamp && describedOffset == offset)
                return describedLink;
            describedStamp = stamp;
            describedOffset = offset;
            describedLink = parameterDescriptionLink(source, page, viewer, offset);
            return describedLink;
        }

        private IHyperlink withHistory(XtextHyperlink link, ITextViewer viewer, IRegion region)
        {
            IHyperlink parameter = region == null ? null : commentParameterLink(link, delegate, viewer, region.getOffset());
            return new HistoryHyperlink(parameter == null ? link : parameter, source, page);
        }

        /**
         * Штатная ссылка литерала «Обработка.Имя.Форма» на «Форма» ведёт на объект, но её
         * область — только «Обработка.Имя»: подчёркнуто не то, что под указателем, и список
         * выбора закрывается при движении к нему. Такие ссылки отбрасываем — тогда работает
         * {@link #textLink} с подсветкой имени целиком.
         */
        private static IHyperlink[] coveringOnly(IHyperlink[] links, IRegion region)
        {
            if (links == null || region == null)
                return links;
            List<IHyperlink> result = new ArrayList<>(links.length);
            int offset = region.getOffset();
            for (IHyperlink link : links)
            {
                IRegion area = link == null ? null : link.getHyperlinkRegion();
                if (link != null && (area == null
                    || offset >= area.getOffset() && offset <= area.getOffset() + area.getLength()))
                    result.add(link);
            }
            return result.size() == links.length ? links : result.toArray(IHyperlink[]::new);
        }

        private void scheduleDetect(ITextViewer viewer, IRegion region, boolean multiple, IHyperlink[] stock,
            IHyperlink[] shown, IDocumentExtension4 document, long stamp, boolean assignmentMenu)
        {
            if (disposed)
                return;
            if (pendingJob != null && pendingJob.getState() != Job.NONE && pendingStamp == stamp
                && pendingOffset == region.getOffset() && pendingMultiple == multiple
                && (pendingContext == null || pendingContext.isCurrent()))
            {
                return;
            }
            if (pendingJob != null)
                pendingJob.cancel();
            long requestedGeneration = ++generation;
            CallingModuleContext context = multiple ? CallingModuleContext.capture() : null;
            Job job = Job.create("Ссылки BSL-редактора", monitor -> //$NON-NLS-1$
            {
                if (monitor.isCanceled() || document.getModificationStamp() != stamp)
                    return;
                IHyperlink[] links;
                try
                {
                    links = BslNodeLookup.compute(monitor, () ->
                    {
                        IHyperlink[] base = assignmentMenu ? null : detectBase(viewer, region, multiple, () -> stock);
                        if (base != null && base.length > 0)
                            queuePrimaryTransition(document, stamp, region.getOffset(), base[0], requestedGeneration);
                        if (multiple && viewer.getDocument() instanceof IXtextDocument xtext)
                            return withAssignmentLinks(xtext, region.getOffset(), base, source, page, context);
                        return base;
                    });
                    if (monitor.isCanceled() || document.getModificationStamp() != stamp)
                        return;
                    if (!assignmentMenu && (links == null || links.length == 0))
                    {
                        DeferredPropertyHyperlink property =
                            deferredPropertyDefinition(source, page, viewer, region.getOffset());
                        if (property != null)
                        {
                            IHyperlink resolved = property.resolveLink(
                                () -> monitor.isCanceled() || document.getModificationStamp() != stamp);
                            if (resolved != null)
                            {
                                queuePrimaryTransition(document, stamp, region.getOffset(), resolved, requestedGeneration);
                                links = new IHyperlink[] { resolved };
                            }
                        }
                    }
                    if (monitor.isCanceled() || document.getModificationStamp() != stamp)
                        return;
                    if (!assignmentMenu && context != null && links != null && links.length > 0)
                    {
                        queuePublish(viewer, document,
                            new DetectedLinks(stamp, region.getOffset(), multiple, links, context),
                            shown, requestedGeneration, true);
                        IHyperlink[] primary = links;
                        try
                        {
                            links = BslNodeLookup.compute(monitor,
                                () -> callingModuleLinks(viewer, primary, source, page, context));
                        }
                        catch (BslStructureInsertCommentTypes.ExpressionTypesPending busy)
                        {
                            context.incomplete = true;
                            return;
                        }
                        catch (OperationCanceledException canceled)
                        {
                            throw canceled;
                        }
                        catch (RuntimeException | LinkageError failure)
                        {
                            context.incomplete = true;
                            Global.tempLogException("bsl-add-calling-module", "offset=" + region.getOffset(), failure);
                            return;
                        }
                    }
                }
                catch (OperationCanceledException canceled)
                {
                    return;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    return;
                }
                finally
                {
                    if (context != null)
                        context.open.clear();
                }
                if (monitor.isCanceled() || document.getModificationStamp() != stamp)
                    return;
                DetectedLinks result = new DetectedLinks(stamp, region.getOffset(), multiple, links, context);
                queuePublish(viewer, document, result, shown, requestedGeneration, false);
            });
            job.setSystem(true);
            job.setRule(detectionRule);
            pendingJob = job;
            pendingStamp = stamp;
            pendingOffset = region.getOffset();
            pendingMultiple = multiple;
            pendingContext = context;
            job.schedule();
        }

        private void rememberPrimaryTransition(long stamp, int offset, IHyperlink link)
        {
            primaryTransition = new DetectedLinks(stamp, offset, false, new IHyperlink[] { link }, null);
        }

        private void queuePrimaryTransition(IDocumentExtension4 document, long stamp, int offset, IHyperlink link,
            long requestedGeneration)
        {
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
                display.asyncExec(() ->
                {
                    if (!disposed && generation == requestedGeneration && document.getModificationStamp() == stamp)
                        rememberPrimaryTransition(stamp, offset, link);
                });
        }

        private void queuePublish(ITextViewer viewer, IDocumentExtension4 document, DetectedLinks result,
            IHyperlink[] shown, long requestedGeneration, boolean primary)
        {
            Display display = Display.getDefault();
            if (display != null && !display.isDisposed())
                display.asyncExec(() -> {
                    if (!disposed && generation == requestedGeneration)
                        publish(viewer, document, result, shown, primary);
                });
        }

        /**
         * Готовое меню — в кэш и синтетическое движение указателя, чтобы менеджер его показал.
         * При уже открытом списке менеджер движение указателя не обрабатывает:
         * обновляем открытый список по {@code shown}.
         */
        private void publish(ITextViewer viewer, IDocumentExtension4 document, DetectedLinks result,
            IHyperlink[] shown, boolean primary)
        {
            if (document.getModificationStamp() != result.stamp()
                || !primary && result.context() != null && !result.context().isCurrent())
                return;
            StyledText text = viewer.getTextWidget();
            if (text == null || text.isDisposed())
                return;
            IHyperlink[] links = result.links();
            if (links == null || links.length == 0)
            {
                // Разбор литерала-запроса идёт в скрытом редакторе запроса — только в UI-потоке
                // (в фоне queryLink возвращает null), как и до досчёта в фоне.
                IHyperlink query = BslQueryLiteralSupport.queryLink(source, viewer, result.offset());
                if (query != null)
                {
                    IHyperlink link = new HistoryHyperlink(query, source, page);
                    rememberPrimaryTransition(result.stamp(), result.offset(), link);
                    result = new DetectedLinks(result.stamp(), result.offset(), result.multiple(),
                        new IHyperlink[] { link }, result.context());
                }
            }
            DetectedLinks primaryLink = primaryTransition;
            if (result.links() != null && result.links().length > 0
                && result.links()[0] instanceof VariableHyperlink variable
                && variable.delegate instanceof PropertyHyperlink
                && (primaryLink == null || primaryLink.stamp() != result.stamp() || !primaryLink.covers(result.offset())))
                rememberPrimaryTransition(result.stamp(), result.offset(), variable.delegate);
            detected = result;
            if (publishAssignmentLinks(viewer, text, shown, result))
                return;
            if (!text.isFocusControl())
            {
                return;
            }
            relabelShownLinks(text, shown, result.links());
            TextEditorCtrlClickSelectWordHook.pokeHyperlinkManager(text);
        }

        private IHyperlink[] detectBase(ITextViewer viewer, IRegion region, boolean multiple,
            Supplier<IHyperlink[]> stock)
        {
            BslNodeLookup.checkCanceled();
            IHyperlink property = region == null ? null : propertyLink(source, page, viewer, region.getOffset());
            if (property != null)
                return new IHyperlink[] { property };
            if (region != null)
            {
                IHyperlink[] parameters = formParameterLinks(source, page, viewer, region.getOffset());
                if (parameters != null)
                    return multiple ? parameters : new IHyperlink[] { chooseFormParameterLink(source, parameters) };
            }
            BslNodeLookup.checkCanceled();
            // Штатные ссылки литерала («ПолучитьФорму») ведут на имя целиком: на «Обработка1»
            // в имени формы предложили бы форму.
            FORM_MEMBER_PATH.set(Boolean.FALSE);
            IHyperlink segment = region == null ? null : segmentLink(source, page, viewer, region.getOffset());
            boolean formMember = Boolean.TRUE.equals(FORM_MEMBER_PATH.get());
            FORM_MEMBER_PATH.remove();
            // Путь «…Форма.<Имя>.<Реквизит>…»: штатная ссылка ведёт на форму — её не берём,
            // даже если наш переход не разрешился.
            IHyperlink[] links = segment != null ? new IHyperlink[] { segment }
                : formMember ? null : stock.get();
            // #region agent log
            StringBuilder linksLog = new StringBuilder();
            if (links != null)
                for (IHyperlink link : links)
                    linksLog.append(link == null ? "null" : link.getClass().getName() + "'" + link.getHyperlinkText() //$NON-NLS-1$ //$NON-NLS-2$
                        + "'@" + link.getHyperlinkRegion()).append(' '); //$NON-NLS-1$
            // #endregion
            BslNodeLookup.checkCanceled();
            ParameterDescriptionLink described = region == null ? null
                : parameterDescriptionLink(source, page, viewer, region.getOffset());
            IHyperlink description = described == null ? null : described.link();
            // Одна ссылка (клик без меню): на объявлении это описание, а не переход на то же место.
            if (described != null && described.declaration() && !multiple)
                return new IHyperlink[] { description };
            if (links == null || links.length == 0)
            {
                IHyperlink type = region == null ? null : commentedCallLink(viewer, region.getOffset());
                if (type == null && region != null)
                    type = textLink(source, page, viewer, region.getOffset());
                if (type == null)
                    return description == null ? links : new IHyperlink[] { description };
                links = new IHyperlink[] { type };
            }
            IHyperlink[] result = multiple ? metadataLinks(viewer, links, source, page) : links.clone();
            if (description != null)
                result = described.declaration()
                    ? descriptionFirst(result, description, true)
                    : appendLink(result, description);
            BslNodeLookup.checkCanceled();
            if (multiple)
                compactVariableLinks(viewer, region, result);
            for (int i = 0; i < result.length; i++)
            {
                // Исходную позицию сохраняем и для BSL: при открытии другого модуля
                // selectAndReveal отмечает уже его, а не редактор, из которого ушли.
                if (result[i] instanceof XtextHyperlink link)
                    result[i] = withHistory(link, viewer, region);
                else if (result[i] instanceof VariableHyperlink variable)
                    result[i] = new VariableHyperlink(
                        new HistoryHyperlink(variable.delegate, source, page), variable.text);
            }
            sortQualifiedMethodLinks(result);
            return result;
        }

        @Override
        public void dispose()
        {
            disposed = true;
            cancelPending();
            if (delegate instanceof IHyperlinkDetectorExtension extension)
                extension.dispose();
        }

        private void cancelPending()
        {
            generation++;
            if (pendingJob != null)
                pendingJob.cancel();
            pendingJob = null;
            detected = null;
            primaryTransition = null;
        }
    }

    private record DetectedLinks(long stamp, int offset, boolean multiple, IHyperlink[] links,
        CallingModuleContext context)
    {
        /**
         * Ссылки покрывают всё слово под указателем, а не одно смещение: указатель на другой
         * букве того же слова — тот же результат. Без ссылок области нет — только то же смещение.
         */
        boolean covers(int at)
        {
            if (at == offset)
                return true;
            if (links == null)
                return false;
            for (IHyperlink link : links)
            {
                IRegion area = link instanceof HistoryHyperlink history
                    && history.delegate instanceof CommentParameterHyperlink parameter ? parameter.parameterRegion()
                        : link == null ? null : link.getHyperlinkRegion();
                if (area == null || at < area.getOffset() || at > area.getOffset() + area.getLength())
                    return false;
            }
            return links.length > 0;
        }
    }

    /** Подписи EDT обрезаны до 25 символов: восстанавливаем выражение из AST, issue 848. */
    private static void compactVariableLinks(ITextViewer viewer, IRegion region, IHyperlink[] links)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return;
        try
        {
            ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
            {
                if (resource == null)
                    return null;
                var parsed = resource.getParseResult();
                ILeafNode reference = region == null || parsed == null ? null
                    : BslNodeLookup.leafAt(parsed.getRootNode(), region.getOffset());
                int referenceLine = reference == null ? 0 : reference.getStartLine();
                Method referenceMethod = reference == null ? null
                    : EcoreUtil2.getContainerOfType(NodeModelUtils.findActualSemanticObjectFor(reference), Method.class);
                for (int i = 0; i < links.length; i++)
                {
                    if (!(links[i] instanceof XtextHyperlink link) || link.getURI() == null
                        || !resource.getURI().equals(link.getURI().trimFragment()))
                        continue;
                    EObject target = resource.getEObject(link.getURI().fragment());
                    if (target instanceof com._1c.g5.v8.dt.bsl.model.FormalParam)
                    {
                        links[i] = new VariableHyperlink(link, "Объявление");
                        continue;
                    }
                    if (!(target instanceof StaticFeatureAccess access))
                        continue;
                    Statement statement = org.eclipse.xtext.EcoreUtil2.getContainerOfType(access, Statement.class);
                    if (!(statement instanceof SimpleStatement assignment) || assignment.getLeft() != access
                        || assignment.getRight() == null)
                        continue;
                    String label = assignmentLabel(assignment, NodeModelUtils.findActualNodeFor(statement),
                        referenceLine, referenceMethod);
                    if (label != null)
                        links[i] = new VariableHyperlink(link, label);
                }
                return null;
            });
        }
        catch (RuntimeException e)
        {
            // При изменении модели во время наведения сохраняем штатные подписи.
        }
    }

    /** Для ссылок на операторы достаточно адресов из штатного детектора, чтение не синхронизирует AST. */
    private static boolean stockVariableMenu(IXtextDocument document, IHyperlink[] links)
    {
        try
        {
            return Boolean.TRUE.equals(ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
            {
                if (resource == null)
                    return false;
                for (IHyperlink link : links)
                    if (stockDestination(resource, link) instanceof StaticFeatureAccess access
                        && EcoreUtil2.getContainerOfType(access, Statement.class) != null)
                        return true;
                return false;
            }));
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return false;
        }
    }

    private static IHyperlink[] withAssignmentLinks(IXtextDocument document, int offset, IHyperlink[] links,
        BslXtextEditor editor, IWorkbenchPage page, CallingModuleContext context)
    {
        try
        {
            IHyperlink[] result = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
            {
                if (resource == null || resource.getParseResult() == null)
                    return links;
                INode root = resource.getParseResult().getRootNode();
                ILeafNode leaf = BslNodeLookup.leafAt(root, offset);
                if (leaf == null || leaf.isHidden())
                    return links;
                EObject element = NodeModelUtils.findActualSemanticObjectFor(leaf);
                String name = leaf.getText();
                FormalParam parameter = formalParamAt(resource, BslNodeLookup.resolveElementAt(root, leaf, offset),
                    leaf, offset);
                if (parameter == null && element instanceof StaticFeatureAccess access
                    && name.equalsIgnoreCase(access.getName()))
                    parameter = formalParamAt(resource, access, leaf, offset);
                EObject target = parameter;
                if (target == null && element instanceof FeatureAccess access && name.equalsIgnoreCase(access.getName()))
                    target = assignmentTarget(resource, access);
                else if (target == null && element instanceof Variable declaration && name.equalsIgnoreCase(declaration.getName()))
                    target = declaration;
                Module module = target == null ? null : EcoreUtil2.getContainerOfType(element, Module.class);
                Method method = target == null ? null : EcoreUtil2.getContainerOfType(
                    target instanceof FormalParam ? target : element, Method.class);
                boolean wholeModule = target instanceof DerivedProperty || target instanceof Variable
                    && EcoreUtil2.getContainerOfType(target, Module.class) == module
                    && EcoreUtil2.getContainerOfType(target, Method.class) == null;
                boolean memberAtModuleLevel = target instanceof DynamicFeatureAccess && method == null;
                EObject scope = wholeModule || memberAtModuleLevel ? module : method;
                if (target == null || scope == null)
                    return links;

                IRegion region = new Region(leaf.getOffset(), leaf.getLength());
                TreeMap<Integer, IHyperlink> assignments = new TreeMap<>();
                for (var contents = scope.eAllContents(); contents.hasNext();)
                {
                    BslNodeLookup.checkCanceled();
                    EObject object = contents.next();
                    if (object instanceof Expression || object instanceof SimpleStatement
                        || memberAtModuleLevel && object instanceof Method)
                        contents.prune();
                    if (!(object instanceof SimpleStatement statement) || statement.getRight() == null)
                        continue;
                    if (!writesAssignmentTarget(statement.getLeft(), target, resource)
                        && !(target instanceof Variable variable && !wholeModule
                            && statement.getLeft() instanceof StaticFeatureAccess bare
                            && bare.getImplicitVariable() == null && bare.getFeatureEntries().isEmpty()
                            && variable.getName() != null && variable.getName().equalsIgnoreCase(bare.getName())))
                        continue;
                    INode node = NodeModelUtils.findActualNodeFor(statement);
                    INode left = NodeModelUtils.findActualNodeFor(statement.getLeft());
                    if (node == null || left == null
                        || assignments.size() == 10 && left.getOffset() >= assignments.lastKey())
                        continue;
                    String label = assignmentLabel(statement, node, leaf.getStartLine(), method);
                    if (label == null)
                        continue;
                    var place = new BslStructureInsertCommentTypes.PropertySourceTarget(
                        EcoreUtil.getURI(statement.getLeft()), left.getOffset(), left.getLength());
                    assignments.put(left.getOffset(), new VariableHyperlink(
                        new PropertyHyperlink(region, place, editor, page, label), label,
                        EcoreUtil.getURI(statement.getRight()), null));
                    if (assignments.size() > 10)
                        assignments.pollLastEntry();
                }

                List<IHyperlink> resultLinks = new ArrayList<>();
                if (links != null)
                    for (IHyperlink link : links)
                        if (!isStockAssignment(link, resource, target))
                            resultLinks.add(link);
                resultLinks.addAll(assignments.values());
                if (context != null && method != null && target instanceof FormalParam formal)
                    addParameterCallLinks(resultLinks, region, leaf.getStartLine(), formal, method, editor, page, context);
                return resultLinks.isEmpty() ? links : resultLinks.toArray(IHyperlink[]::new);
            });
            return result == null ? links : result;
        }
        catch (OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return links;
        }
    }

    private static void addParameterCallLinks(List<IHyperlink> links, IRegion region, int referenceLine,
        FormalParam parameter, Method method, BslXtextEditor editor, IWorkbenchPage page, CallingModuleContext context)
    {
        int index = method.getFormalParams().indexOf(parameter);
        if (index < 0)
            return;
        try
        {
            var local = BslStructureInsertCommentTypes.localParameterCallSources(method, index);
            boolean canShowMenu = !local.isEmpty() || links.stream()
                .anyMatch(link -> link instanceof VariableHyperlink variable && variable.typeExpression != null);
            var external = BslCallingModules.callSources(method, index, !canShowMenu);
            context.parameterCalls = external;
            var foreignCalls = external == null ? List.<BslCallingModules.CallSource>of() : external.forParameter();
            var calls = new java.util.LinkedHashSet<>(local);
            calls.addAll(foreignCalls);
            URI methodUri = EcoreUtil.getURI(method);
            URI module = method.eResource().getURI().trimFragment();
            for (var call : calls)
            {
                BslNodeLookup.checkCanceled();
                URI caller = call.argument().trimFragment();
                boolean localCall = module.equals(caller);
                String callerModule = null;
                if (!localCall)
                {
                    IFile file = ForeignModuleModel.fileOf(caller);
                    callerModule = BslCallingModules.moduleName(file);
                    if (callerModule == null)
                        callerModule = file == null ? caller.toString() : file.getProjectRelativePath().toPortableString();
                }
                String label = expressionLinkLabel(call.argumentText(), "", callerModule, call.callerMethod(),
                    call.line(), referenceLine, localCall && methodUri.equals(call.callerMethodUri()));
                var target = new BslStructureInsertCommentTypes.PropertySourceTarget(
                    call.argument(), call.offset(), call.length());
                URI expression = localCall ? call.argument() : null;
                links.add(new VariableHyperlink(new PropertyHyperlink(region, target, editor, page, label), label,
                    expression, call.argumentType()));
            }
            if (canShowMenu && external != null && external.parameters().isEmpty())
                for (IHyperlink link : links)
                    if (link instanceof VariableHyperlink variable && variable.typeExpression != null)
                    {
                        variable.pendingCallSources = external;
                        break;
                    }
        }
        catch (OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            // Основные ссылки и переходы к присваиваниям уже собраны.
        }
    }

    /** Если внешние источники рассчитались после первого показа, перечитываем ссылки под указателем. */
    static void callingModuleTypesReady(URI target)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() ->
        {
            if (!PlatformUI.isWorkbenchRunning() || !KeyStateProbe.isCtrlOnlyPressed())
                return;
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IWorkbenchPage page = window == null ? null : window.getActivePage();
            BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActivePart());
            if (editor == null || !java.util.Objects.equals(ForeignModuleModel.fileOf(target),
                editor.getEditorInput().getAdapter(IFile.class)))
                return;
            ITextViewer viewer = editor.getInternalSourceViewer();
            StyledText text = viewer == null ? null : viewer.getTextWidget();
            if (text != null && !text.isDisposed() && display.getCursorControl() == text)
                TextEditorCtrlClickSelectWordHook.pokeHyperlinkManager(text);
        });
    }

    private static EObject assignmentTarget(XtextResource resource, FeatureAccess access)
    {
        List<FeatureEntry> entries = access instanceof StaticFeatureAccess bare ? bare.getFeatureEntries()
            : access instanceof DynamicFeatureAccess member ? member.getFeatureEntries() : List.of();
        for (FeatureEntry entry : entries)
        {
            EObject feature = resolvedAssignmentFeature(entry.getFeature(), resource);
            if (feature instanceof Variable && access instanceof StaticFeatureAccess)
                return feature;
            if (feature instanceof DerivedProperty property && property.getSource() instanceof FormAttribute attribute
                && attribute.getValueType() != null && attribute.getValueType().getTypes().stream()
                    .allMatch(type -> "Arbitrary".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
                && BslFormTypeContextEnrichment.refersToAttribute(access, property))
                return property;
        }
        if (access instanceof DynamicFeatureAccess
            && !(access.eContainer() instanceof Invocation call && call.getMethodAccess() == access))
            return access;
        return access instanceof StaticFeatureAccess bare ? bare.getImplicitVariable() : null;
    }

    private static boolean writesAssignmentTarget(Expression left, EObject target, XtextResource resource)
    {
        if (target instanceof DerivedProperty property)
            return BslFormTypeContextEnrichment.refersToAttribute(left, property);
        if (target instanceof DynamicFeatureAccess access)
            return BslStructureInsertCommentTypes.sameAccessPath(left, access);
        return target instanceof Variable variable && left instanceof StaticFeatureAccess access
            && (variable.getName() == null || variable.getName().equalsIgnoreCase(access.getName()))
            && (access.getImplicitVariable() == target
            || access.getFeatureEntries().stream()
                .anyMatch(entry -> resolvedAssignmentFeature(entry.getFeature(), resource) == target));
    }

    private static boolean isStockAssignment(IHyperlink link, XtextResource resource, EObject target)
    {
        EObject destination = stockDestination(resource, link);
        return destination instanceof Expression left && left.eContainer() instanceof SimpleStatement statement
            && statement.getLeft() == left && statement.getRight() != null
            && writesAssignmentTarget(left, target, resource);
    }

    private static EObject stockDestination(XtextResource resource, IHyperlink link)
    {
        XtextHyperlink xtext = stockXtextLink(link);
        if (xtext == null || xtext.getURI() == null || !resource.getURI().equals(xtext.getURI().trimFragment()))
            return null;
        return resource.getEObject(xtext.getURI().fragment());
    }

    private static XtextHyperlink stockXtextLink(IHyperlink link)
    {
        if (link instanceof VariableHyperlink variable)
            link = variable.delegate;
        if (link instanceof HistoryHyperlink history)
            link = history.delegate;
        return link instanceof XtextHyperlink xtext ? xtext : null;
    }

    private static String assignmentLabel(SimpleStatement statement, INode statementNode, int referenceLine,
        Method referenceMethod)
    {
        INode expression = NodeModelUtils.findActualNodeFor(statement.getRight());
        if (expression == null || statementNode == null)
            return null;
        Method method = EcoreUtil2.getContainerOfType(statement, Method.class);
        return expressionLinkLabel(expression.getText(), assignmentTerminator(statementNode), null,
            method == null ? null : method.getName(), statementNode.getStartLine(), referenceLine,
            method != null && method == referenceMethod);
    }

    private static String expressionLinkLabel(String expression, String terminator, String moduleName,
        String methodName, int line, int referenceLine, boolean sameMethod)
    {
        String prefix = "= ";
        if (moduleName == null && referenceLine > 0)
        {
            if (line < referenceLine)
                prefix = "^ " + prefix;
            else if (line > referenceLine)
                prefix = "˅ " + prefix;
        }
        String scope = methodName == null || methodName.isEmpty() ? "<Вне методов>" : methodName;
        if (moduleName != null)
            scope = moduleName + "." + scope;
        String location = sameMethod ? Integer.toString(line) : scope + ":" + line;
        String suffix = terminator + " (" + location + ")";
        int expressionLimit = Math.max(25, 100 - prefix.length() - suffix.codePointCount(0, suffix.length()));
        String text = expression.strip().replaceAll("\\R\\h*", " ");
        return prefix + limitAssignmentLabel(text, expressionLimit) + suffix;
    }

    private static String withExpressionType(String label, String type)
    {
        return type == null ? label : label + " <" + type + ">";
    }

    private static String limitAssignmentLabel(String text, int limit)
    {
        if (text.codePointCount(0, text.length()) <= limit)
            return text;
        return text.substring(0, text.offsetByCodePoints(0, limit - 1)).stripTrailing() + "…";
    }

    private static String assignmentTerminator(INode statementNode)
    {
        // Bsl.xtext: statements += Statement SEMICOLON; SimpleStatement не включает «;».
        for (INode node = statementNode; node != null;)
        {
            if (!node.hasNextSibling())
            {
                node = node.getParent();
                continue;
            }
            node = node.getNextSibling();
            for (ILeafNode leaf : node.getLeafNodes())
            {
                if (leaf.isHidden())
                    continue;
                return ";".equals(leaf.getText()) ? ";" : ""; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
        }
        return ""; //$NON-NLS-1$
    }

    /**
     * LinkListInformationControl заполняет таблицу до Shell.setVisible(true)
     * (проверено в .tmp/bundles/jface-text/). Измеряем штатные подписи до показа.
     * Полосы прокрутки остаются под управлением штатного контрола JFace.
     */
    private static void showVariableLinks(Event event)
    {
        if (!(event.widget instanceof Shell shell) || shell.isDisposed() || (shell.getStyle() & SWT.TOOL) == 0)
            return;
        Table table = variableLinksTable(shell);
        if (table == null)
            return;
        int stockTextWidth = 0;
        int contentTextWidth = 0;
        GC gc = new GC(table);
        try
        {
            gc.setFont(table.getFont());
            for (TableItem item : table.getItems())
            {
                String original = item.getData() instanceof VariableHyperlink link
                    ? link.delegate.getHyperlinkText() : item.getText();
                stockTextWidth = Math.max(stockTextWidth,
                    gc.textExtent(original == null ? "" : original, SWT.DRAW_TRANSPARENT).x); //$NON-NLS-1$
                contentTextWidth = Math.max(contentTextWidth,
                    gc.textExtent(item.getText(), SWT.DRAW_TRANSPARENT).x);
            }
        }
        finally
        {
            gc.dispose();
        }
        int contentWidth = shell.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x;
        // Рамка и отступы одинаковы для исходных и новых подписей. Не меняем текст
        // TableItem ради замера: нативная таблица сохраняет прежнюю ширину элементов.
        int stockWidth = Math.max(1, contentWidth - contentTextWidth + stockTextWidth);
        placeVariableLinks(shell, table, Math.min(contentWidth, stockWidth * 2));
        // SWT.Show приходит до смены видимости. Запускаем досчёт после возврата в очередь UI.
        shell.getDisplay().asyncExec(() ->
        {
            if (!table.isDisposed() && shell.isVisible())
                scheduleMenuExpressionTypes(shell, table);
        });
    }

    private static void scheduleMenuExpressionTypes(Shell shell, Table table)
    {
        List<VariableHyperlink> candidates = new ArrayList<>();
        IXtextDocument sourceDocument = null;
        for (TableItem item : table.getItems())
            if (item.getData() instanceof VariableHyperlink link && link.delegate instanceof PropertyHyperlink property
                && (link.typeExpression != null || link.readyType != null || link.pendingCallSources != null))
            {
                sourceDocument = property.source.getDocument();
                candidates.add(link);
            }
        if (!(sourceDocument instanceof IDocumentExtension4 versioned))
            return;

        IXtextDocument document = sourceDocument;
        long stamp = versioned.getModificationStamp();
        Display display = table.getDisplay();
        Job job = Job.create("Типы выражений в меню переходов", monitor ->
        {
            if (monitor.isCanceled() || versioned.getModificationStamp() != stamp)
                return;
            try
            {
                var labels = BslNodeLookup.compute(monitor, () ->
                    ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                    {
                        java.util.Map<VariableHyperlink, String> result = new java.util.IdentityHashMap<>();
                        if (resource != null)
                            for (VariableHyperlink link : candidates)
                            {
                                BslNodeLookup.checkCanceled();
                                var pending = link.pendingCallSources;
                                if (pending != null && resource.getURI().equals(pending.target().trimFragment())
                                    && resource.getEObject(pending.target().fragment()) instanceof Method method
                                    && pending.index() < method.getFormalParams().size())
                                    BslCallingModules.callSources(method, pending.index(), true);
                                String type = menuExpressionType(resource, link);
                                if (type != null)
                                    result.put(link, withExpressionType(link.text, type));
                            }
                        return result;
                    }));
                if (labels == null || labels.isEmpty() || monitor.isCanceled() || display.isDisposed())
                    return;
                display.asyncExec(() ->
                {
                    if (table.isDisposed() || !shell.isVisible() || monitor.isCanceled()
                        || versioned.getModificationStamp() != stamp)
                        return;
                    boolean changed = false;
                    for (TableItem item : table.getItems())
                    {
                        String label = labels.get(item.getData());
                        if (label != null && !label.equals(item.getText()))
                        {
                            item.setText(label);
                            changed = true;
                        }
                    }
                    if (changed)
                        placeVariableLinks(shell, table,
                            Math.max(shell.getBounds().width, shell.computeSize(SWT.DEFAULT, SWT.DEFAULT, true).x));
                });
            }
            catch (OperationCanceledException canceled)
            {
                // Меню закрыто или редактор изменился.
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Уже открытое меню доступно с исходными подписями.
            }
        });
        job.setSystem(true);
        job.setPriority(Job.DECORATE);
        org.eclipse.swt.widgets.Listener hide = event -> job.cancel();
        shell.addListener(SWT.Hide, hide);
        table.addDisposeListener(event ->
        {
            job.cancel();
            if (!shell.isDisposed())
                shell.removeListener(SWT.Hide, hide);
        });
        job.schedule();
    }

    private static String menuExpressionType(XtextResource resource, VariableHyperlink link)
    {
        URI expression = link.typeExpression;
        if (expression == null)
            return link.readyType;
        try
        {
            if (resource.getURI().equals(expression.trimFragment())
                && resource.getEObject(expression.fragment()) instanceof Expression value)
            {
                var types = BslStructureInsertCommentTypes.editorExpressionTypes(value);
                return BslStructureInsertCommentTypes.firstExpressionTypeName(types);
            }
            return null;
        }
        catch (OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return null;
        }
    }

    /**
     * Список, уже открытый из штатных ссылок {@code shown} (до досчёта в фоне):
     * строки, чьи ссылки досчитаны, получают подписи {@link VariableHyperlink}. Данные строк
     * не меняем — ими владеет TableViewer списка, а открытие у ссылок одно и то же.
     */
    private static void relabelShownLinks(StyledText text, IHyperlink[] shown, IHyperlink[] links)
    {
        if (shown == null || shown.length == 0 || links == null)
            return;
        java.util.Map<IHyperlink, String> labels = new java.util.IdentityHashMap<>();
        for (IHyperlink link : links)
            if (link instanceof VariableHyperlink variable && variable.delegate instanceof HistoryHyperlink history)
                labels.put(history.delegate, variable.text);
        if (labels.isEmpty())
            return;
        for (Shell shell : text.getShell().getShells())
        {
            if (shell.isDisposed() || !shell.isVisible() || (shell.getStyle() & SWT.TOOL) == 0)
                continue;
            Table table = shownLinksTable(shell, shown);
            if (table == null)
                continue;
            int stockTextWidth = 0;
            int contentTextWidth = 0;
            int changed = 0;
            GC gc = new GC(table);
            try
            {
                gc.setFont(table.getFont());
                for (TableItem item : table.getItems())
                {
                    String stockText = item.getText();
                    String label = item.getData() instanceof HistoryHyperlink history
                        ? labels.get(history.delegate) : null;
                    if (label != null && !label.equals(stockText))
                    {
                        item.setText(label);
                        changed++;
                    }
                    stockTextWidth = Math.max(stockTextWidth, gc.textExtent(stockText, SWT.DRAW_TRANSPARENT).x);
                    contentTextWidth = Math.max(contentTextWidth,
                        gc.textExtent(item.getText(), SWT.DRAW_TRANSPARENT).x);
                }
            }
            finally
            {
                gc.dispose();
            }
            if (changed == 0)
                return;
            // Окно уже подогнано под штатные подписи. Не сужаем: нативная таблица
            // не уменьшает ширину строк после setText — сужение дало бы прокрутку.
            int width = shell.getBounds().width;
            placeVariableLinks(shell, table,
                Math.max(width, Math.min(width - stockTextWidth + contentTextWidth, width * 2)));
            return;
        }
    }

    /** JFace создаёт таблицу в setInput: перед показом готового результата освобождаем старый контрол. */
    private static boolean publishAssignmentLinks(ITextViewer viewer, StyledText text, IHyperlink[] shown,
        DetectedLinks result)
    {
        IHyperlink[] links = result.links();
        if (links == null
            || java.util.Arrays.stream(links).noneMatch(link -> link instanceof VariableHyperlink variable
                && variable.delegate instanceof PropertyHyperlink))
            return false;
        Object presenter = Global.getField(viewer, "fHyperlinkPresenter"); //$NON-NLS-1$
        var manager = linkMenuManager(presenter);
        Object popup = Global.getField(manager, "fInformationControl"); //$NON-NLS-1$
        IHyperlink[] input = Global.getField(popup, "fInput") instanceof IHyperlink[] actual ? actual : null; //$NON-NLS-1$
        boolean matches = shown != null && sameShownLinks(input, shown);
        boolean visible = popup instanceof AbstractInformationControl control && control.isVisible();
        boolean ctrl = KeyStateProbe.isCtrlOnlyPressed();
        int cursor = text.getDisplay().getCursorControl() == text ? JFaceTextUtil.getOffsetForCursorLocation(viewer) : -1;
        boolean hovering = ctrl && cursor >= 0 && result.covers(cursor);
        if (!(visible ? matches : hovering) || manager == null
            || !(presenter instanceof IHyperlinkPresenterExtension2 active))
            return false;
        boolean takesFocus = visible && ((AbstractInformationControl)popup).isFocusControl();
        manager.disposeInformationControl();
        active.showHyperlinks(links, takesFocus);
        return true;
    }

    private static AbstractInformationControlManager linkMenuManager(Object presenter)
    {
        Object delegate = presenter;
        // XtextSourceViewerConfiguration оборачивает MultipleHyperlinkPresenter в Proxy.
        if (presenter != null && Proxy.isProxyClass(presenter.getClass()))
        {
            var handler = Proxy.getInvocationHandler(presenter);
            if (handler.getClass().getName().equals(
                "org.eclipse.xtext.ui.editor.hyperlinking.SingleHoverShowingHyperlinkPresenter")) //$NON-NLS-1$
                delegate = Global.getField(handler, "delegate"); //$NON-NLS-1$
        }
        return delegate instanceof MultipleHyperlinkPresenter
            && Global.getField(delegate, "fManager") instanceof AbstractInformationControlManager manager ? manager : null;
    }

    /** Повторный запрос с той же позиции создаёт новые экземпляры штатных ссылок. */
    private static boolean sameShownLinks(IHyperlink[] input, IHyperlink[] shown)
    {
        if (input == null || input.length != shown.length)
            return false;
        for (int i = 0; i < input.length; i++)
        {
            if (input[i] == shown[i])
                continue;
            XtextHyperlink actual = stockXtextLink(input[i]);
            XtextHyperlink expected = stockXtextLink(shown[i]);
            if (actual == null || expected == null || actual.getURI() == null
                || !actual.getURI().equals(expected.getURI())
                || !java.util.Objects.equals(actual.getHyperlinkRegion(), expected.getHyperlinkRegion()))
                return false;
        }
        return true;
    }

    /** Таблица открытого списка, все строки которого — ссылки {@code shown} (по экземпляру). */
    private static Table shownLinksTable(Composite parent, IHyperlink[] shown)
    {
        for (Control child : parent.getChildren())
        {
            if (child instanceof Table table)
            {
                if (table.getItemCount() == 0)
                    continue;
                boolean all = true;
                for (TableItem item : table.getItems())
                {
                    boolean found = false;
                    for (IHyperlink link : shown)
                        found |= item.getData() == link;
                    all &= found;
                }
                if (all)
                    return table;
            }
            else if (child instanceof Composite composite)
            {
                Table found = shownLinksTable(composite, shown);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static void placeVariableLinks(Shell shell, Table table, int desiredWidth)
    {
        if (table.getLayoutData() instanceof GridData data)
            data.horizontalAlignment = SWT.FILL;
        Rectangle bounds = shell.getBounds();
        Rectangle screen = shell.getMonitor().getClientArea();
        int viewportHeight = table.getClientArea().height;
        int width = Math.min(desiredWidth, screen.width);
        int x = Math.max(screen.x, Math.min(bounds.x, screen.x + screen.width - width));
        shell.setBounds(x, bounds.y, width, bounds.height);
        shell.layout(true, true);
        // Сужение добавляет горизонтальную полосу уже после штатного расчёта высоты.
        // Сохраняем прежнюю область строк, компенсируя только занятое полосой место.
        int lostViewportHeight = Math.max(0, viewportHeight - table.getClientArea().height);
        int height = Math.min(screen.height, bounds.height + lostViewportHeight);
        if (height != bounds.height)
        {
            int y = Math.max(screen.y, Math.min(bounds.y, screen.y + screen.height - height));
            shell.setBounds(x, y, width, height);
            shell.layout(true, true);
        }
    }

    /**
     * Штатный список целей одного вызова («Имя() - модуль») идёт в порядке обнаружения.
     * Такие пункты сортируются по подписи; остальные остаются на своих местах.
     */
    private static void sortQualifiedMethodLinks(IHyperlink[] links)
    {
        if (links == null || links.length < 2)
            return;
        List<Integer> slots = new ArrayList<>();
        List<IHyperlink> qualified = new ArrayList<>();
        for (int i = 0; i < links.length; i++)
        {
            if (qualifiedMethodLinkKey(links[i]) != null)
            {
                slots.add(Integer.valueOf(i));
                qualified.add(links[i]);
            }
        }
        if (qualified.size() < 2)
            return;
        qualified.sort((left, right) -> qualifiedMethodLinkKey(left)
            .compareToIgnoreCase(qualifiedMethodLinkKey(right)));
        for (int i = 0; i < slots.size(); i++)
            links[slots.get(i).intValue()] = qualified.get(i);
    }

    /** Подпись «Имя(…) - модуль»; {@code null}, если пункт другого вида. */
    private static String qualifiedMethodLinkKey(IHyperlink link)
    {
        String text = link == null ? null : link.getHyperlinkText();
        if (text == null)
            return null;
        int dash = text.indexOf(" - "); //$NON-NLS-1$
        if (dash < 0)
            return null;
        int close = dash - 1;
        while (close >= 0 && Character.isWhitespace(text.charAt(close)))
            close--;
        if (close < 1 || text.charAt(close) != ')')
            return null;
        int open = text.lastIndexOf('(', close);
        if (open <= 0)
            return null;
        return text;
    }

    /**
     * Ctrl+клик открывает первую ссылку (HyperlinkManager), а список показывает все
     * (MultipleHyperlinkPresenter, .tmp/bundles/jface-text/). Строку основного перехода
     * убираем из уже заполненной таблицы до показа и укорачиваем окно на эту строку.
     */
    private static void hidePrimaryLink(Event event)
    {
        if (!(event.widget instanceof Shell shell) || shell.isDisposed() || (shell.getStyle() & SWT.TOOL) == 0)
            return;
        Table table = primaryLinksTable(shell);
        if (table == null)
            return;
        int itemHeight = table.getItemHeight();
        // Без прокрутки все строки видны — окно короче на одну строку; с прокруткой высота прежняя.
        boolean fits = table.getItemCount() * itemHeight <= table.getClientArea().height;
        table.getItem(0).dispose();
        table.setSelection(0);
        if (fits)
        {
            Rectangle bounds = shell.getBounds();
            shell.setSize(bounds.width, bounds.height - itemHeight);
            shell.layout(true, true);
        }
    }

    private static Table primaryLinksTable(Composite parent)
    {
        for (Control child : parent.getChildren())
        {
            if (child instanceof Table table)
            {
                if (table.getItemCount() > 1 && table.getItem(0).getData() instanceof PrimaryHyperlink)
                    return table;
            }
            else if (child instanceof Composite composite)
            {
                Table found = primaryLinksTable(composite);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static Table variableLinksTable(Composite parent)
    {
        for (Control child : parent.getChildren())
        {
            if (child instanceof Table table)
            {
                if (table.getItemCount() > 0 && table.getItem(0).getData() instanceof IHyperlink)
                    for (TableItem item : table.getItems())
                        if (item.getData() instanceof VariableHyperlink)
                            return table;
            }
            else if (child instanceof Composite composite)
            {
                Table found = variableLinksTable(composite);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static final class VariableHyperlink implements IHyperlink
    {
        private final IHyperlink delegate;
        private final String text;
        private final URI typeExpression;
        private final String readyType;
        private BslCallingModules.CallSources pendingCallSources;

        VariableHyperlink(IHyperlink delegate, String text)
        {
            this(delegate, text, null, null);
        }

        VariableHyperlink(IHyperlink delegate, String text, URI typeExpression, String readyType)
        {
            this.delegate = delegate;
            this.text = text;
            this.typeExpression = typeExpression;
            this.readyType = readyType;
        }

        @Override public IRegion getHyperlinkRegion() { return delegate.getHyperlinkRegion(); }

        @Override
        public String getTypeLabel()
        {
            // SingleHoverShowingHyperlinkPresenter проверяет этот маркер при одной ссылке.
            return delegate instanceof PropertyHyperlink ? "SHOW_ALWAYS" : delegate.getTypeLabel(); //$NON-NLS-1$
        }

        @Override public String getHyperlinkText() { return text; }
        @Override public void open() { delegate.open(); }
    }

    private static final class ModifiedHistoryDetector extends HistoryDetector
        implements IHyperlinkDetectorExtension2
    {
        ModifiedHistoryDetector(IHyperlinkDetector delegate, BslXtextEditor source, IWorkbenchPage page)
        {
            super(delegate, source, page);
        }

        @Override
        public int getStateMask()
        {
            return ((IHyperlinkDetectorExtension2) delegate).getStateMask();
        }
    }

    private static final class HistoryHyperlink implements IHyperlink
    {
        private final IHyperlink delegate;
        private final String text;
        private final BslXtextEditor source;
        private final IWorkbenchPage page;

        HistoryHyperlink(IHyperlink delegate, BslXtextEditor source, IWorkbenchPage page)
        {
            this(delegate, source, page, delegate.getHyperlinkText());
        }

        HistoryHyperlink(IHyperlink delegate, BslXtextEditor source, IWorkbenchPage page, String text)
        {
            this.delegate = delegate;
            this.text = text;
            this.source = source;
            this.page = page;
        }

        @Override public IRegion getHyperlinkRegion() { return delegate.getHyperlinkRegion(); }
        @Override public String getTypeLabel() { return delegate.getTypeLabel(); }
        @Override public String getHyperlinkText() { return text; }

        @Override
        public void open()
        {
            boolean formTarget = isFormTargetLink(delegate);
            try (HistoryScope scope = new HistoryScope(page, source))
            {
                openLinkWithBackgroundModule(delegate);
                scope.markOpened();
                // Как двойной клик по реквизиту в навигаторе: EDT уже выделил строку в списке
                // формы, остаётся только активировать панель «Свойства» после события UI.
                if (formTarget)
                    OpenHelperAttributePropertiesHook.scheduleActivateProperties();
            }
        }

        /**
         * URI перехода внутри формы: {@code bm://…Form#/parameters:Имя},
         * {@code #/formCommands:Имя}, {@code #/items:Группа/items:Элемент} или
         * {@code #/attributes:Реквизит} (набор фрагментов EDT — BslBmReferenceFinder).
         * EDT сам выделяет строку, остаётся активировать панель «Свойства».
         */
        private static boolean isFormTargetLink(IHyperlink link)
        {
            if (!(link instanceof XtextHyperlink xtext) || xtext.getURI() == null)
                return false;
            String fragment = xtext.getURI().fragment();
            return fragment != null && (fragment.startsWith("/parameters:") //$NON-NLS-1$
                || fragment.startsWith("/formCommands:") //$NON-NLS-1$
                || fragment.startsWith("/items:") //$NON-NLS-1$
                || fragment.startsWith("/attributes:")); //$NON-NLS-1$
        }
    }

    private static void openLinkWithBackgroundModule(IHyperlink link)
    {
        Global.tempLog("bsl-module-navigation", "open hyperlink=" + link.getClass().getName() //$NON-NLS-1$ //$NON-NLS-2$
            + (link instanceof XtextHyperlink xtext ? " uri=" + xtext.getURI() : "")); //$NON-NLS-1$ //$NON-NLS-2$
        DtGranularEditorHook.openModuleInBackground(() ->
        {
            link.open();
            return null;
        });
    }

    /** История переходов плюс гашение popup и фоновой детекции ссылок BSL-редактора. */
    private static final class HistoryScope extends NavigationHistoryScope
    {
        HistoryScope(IWorkbenchPage page, IEditorPart source)
        {
            super(page, source);
            deactivateHyperlinks(source);
        }
    }

    private static void deactivateHyperlinks(IEditorPart source)
    {
        BslXtextEditor editor = GetRef.getActiveBslEditor(source);
        ITextViewer viewer = editor == null ? null : editor.getInternalSourceViewer();
        if (viewer == null)
            return;
        if (Global.getField(viewer, "fHyperlinkDetectors") instanceof IHyperlinkDetector[] detectors)
            for (IHyperlinkDetector detector : detectors)
                if (detector instanceof HistoryDetector pending)
                    pending.cancelPending();
        // TextViewer.fHyperlinkManager и HyperlinkManager.deactivate() проверены
        // в .tmp/bundles/jface-text/: скрывает presenter и сбрасывает fActive.
        Object manager = Global.getField(viewer, "fHyperlinkManager");
        if (manager != null)
            Global.invoke(manager, "deactivate");
    }
}
