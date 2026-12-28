package tormozit;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiPredicate;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.TextUtilities;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.IContextInformation;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Display;
import org.eclipse.text.edits.InsertEdit;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.Keyword;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.ILeafNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.edit.IModificationContext;
import org.eclipse.xtext.ui.editor.quickfix.Fix;
import org.eclipse.xtext.ui.editor.quickfix.IssueResolutionAcceptor;
import org.eclipse.xtext.ui.editor.validation.XtextAnnotation;
import org.eclipse.xtext.validation.Issue;

import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DeclareStatement;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.ui.quickfix.AbstractExternalQuickfixProvider;
import com._1c.g5.v8.dt.bsl.ui.quickfix.BslQuickFixUtil;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;

import tormozit.early.BslSyntaxErrors;

/**
 * Добавление параметров в сигнатуру метода: по неопределённой переменной в теле метода (issue #846)
 * и по лишним фактическим параметрам вызова метода того же модуля (issue #861).
 */
public final class CreateParameterQuickfixProvider extends AbstractExternalQuickfixProvider
{
    /**
     * «Слишком много параметров» выдаёт проверка «Комфорта», заменяющая штатную: код аннотации короткий SU…,
     * штатный {@code @Fix} по коду её не находит. Та же проверка выдаёт и другие проблемы параметров вызова —
     * отбор по модели.
     */
    private static final String MANY_PARAMETERS_CHECK_ID = ComfortCheckIds.STATIC_ACCESS_PARAMETERS;
    /** Код той же проблемы в штатном валидаторе — на случай, когда реестр не подменил его коротким. */
    private static final String MANY_PARAMETERS_CODE = "many-actual-parameters"; //$NON-NLS-1$
    private static final String VARIABLE_QUICKFIX = "tormozit.quickFixPresentation.createVariable"; //$NON-NLS-1$
    private static final String PARAMETER_PREPARATION_LOG = "bsl-parameter-quick-fix"; //$NON-NLS-1$

    static void installVariableQuickfix()
    {
        System.getProperties().put(VARIABLE_QUICKFIX,
            (BiPredicate<Object, Object>)CreateParameterQuickfixProvider::replaceVariableQuickfix);
    }

    static void uninstallVariableQuickfix()
    {
        System.getProperties().remove(VARIABLE_QUICKFIX);
    }

    private static boolean replaceVariableQuickfix(Object problem, Object target)
    {
        if (!(problem instanceof Issue issue) || !(target instanceof IssueResolutionAcceptor acceptor))
            return false;
        String[] data = issue.getData();
        URI uri = issue.getUriToProblem();
        boolean available = data != null && data.length >= 2 && data[1] != null && !data[1].isBlank()
            && uri != null && uri.fragment() != null;
        if (!available)
            return false;

        String name = data[1];
        acceptor.accept(issue, "Создать переменную",
            "Вставить присваивание перед инструкцией, в которой используется переменная."
                + Global.pluginSignForTooltip(),
            null, (IModificationContext context) -> {
                IXtextDocument document = context.getXtextDocument();
                if (document == null)
                    return;
                AtomicReference<InsertEdit> insertion = new AtomicReference<>();
                new ExternalQuickfixModification<EObject>(issue, EObject.class, element -> {
                    InsertEdit edit = variableInsertion(document, issue.getOffset(), name, element);
                    insertion.set(edit);
                    return edit;
                }).apply(context);
                moveToVariableValue(context, document, insertion.get());
            });
        return true;
    }

    private static void moveToVariableValue(IModificationContext context, IXtextDocument document, InsertEdit edit)
    {
        ITextViewer viewer = BslQuickFixUtil.getTextViewer(context);
        StyledText widget = viewer == null ? null : viewer.getTextWidget();
        if (edit == null || widget == null || widget.isDisposed())
            return;

        int offset = edit.getOffset();
        String text = edit.getText();
        int caret = offset + text.indexOf(';');
        // Xtext ставит выделение предложения после apply, поэтому переносим каретку после него.
        widget.getDisplay().asyncExec(() -> {
            try
            {
                boolean current = !widget.isDisposed() && viewer.getDocument() == document
                    && text.equals(document.get(offset, text.length()));
                if (!current)
                    return;
                viewer.setSelectedRange(caret, 0);
                viewer.revealRange(caret, 0);
                boolean focused = widget.setFocus();
            }
            catch (BadLocationException e)
            {
            }
        });
    }

    private static InsertEdit variableInsertion(IXtextDocument document, Integer problemOffset, String name,
        EObject element)
    {
        StaticFeatureAccess access = access(element);
        ICompositeNode accessNode = access == null ? null : NodeModelUtils.findActualNodeFor(access);
        Statement statement = EcoreUtil2.getContainerOfType(access, Statement.class);
        ICompositeNode statementNode = statement == null ? null : NodeModelUtils.findActualNodeFor(statement);
        boolean matches = accessNode != null && name.equalsIgnoreCase(access.getName()) && isUnresolved(access)
            && problemOffset != null && problemOffset >= accessNode.getOffset()
            && problemOffset < accessNode.getEndOffset();
        if (!matches || statementNode == null)
            return null;

        int offset = statementNode.getOffset();
        try
        {
            int line = document.getLineOfOffset(offset);
            int start = document.getLineOffset(line);
            String prefix = document.get(start, offset - start);
            String delimiter = document.getLineDelimiter(line);
            if (delimiter == null)
                delimiter = TextUtilities.getDefaultLineDelimiter(document);
            String separator = prefix.isBlank() ? delimiter + prefix : " "; //$NON-NLS-1$
            return new InsertEdit(offset, access.getName() + " = ;" + separator); //$NON-NLS-1$
        }
        catch (BadLocationException e)
        {
            return null;
        }
    }

    @Fix("undefined-variable")
    public void createParameter(Issue issue, IssueResolutionAcceptor acceptor)
    {
        URI uri = issue.getUriToProblem();
        Integer offset = issue.getOffset();
        Integer length = issue.getLength();
        String[] data = issue.getData();
        String issueName = data == null || data.length < 2 ? null : data[1];
        String detail = "invalid-issue"; //$NON-NLS-1$
        try
        {
            if (uri == null || uri.fragment() == null || offset == null || offset < 0 || length == null || length <= 0
                || issueName == null || issueName.isBlank())
                return;
            URI module = uri.trimFragment();
            IXtextDocument document = openParameterDocument(module);
            detail = "document-unavailable"; //$NON-NLS-1$
            if (!(document instanceof IDocumentExtension4 stamped))
                return;
            long stamp = stamped.getModificationStamp();
            ParameterPreparation preparation = ContentAssistSessionReloader.readOnlyPeekAst(document,
                resource -> prepareParameter(resource, module, document, stamped, stamp, offset, length, issueName));
            detail = "stamp=" + stamp + " result=" + (preparation == null ? "model-unavailable" : preparation.detail());
            if (preparation == null || preparation.name() == null)
                return;
            if (stamped.getModificationStamp() != stamp)
            {
                detail += " changed-before-publication=true"; //$NON-NLS-1$
                return;
            }
            String name = preparation.name();
            acceptor.accept(issue, "Создать параметр метода",
                "Добавить параметр со Знач в конец списка параметров текущей процедуры или функции."
                    + Global.pluginSignForTooltip(),
                null, (IModificationContext modificationContext) -> {
                    new ExternalQuickfixModification<EObject>(issue,
                        EObject.class, element -> {
                            // Аннотация могла устареть, пока список исправлений был открыт.
                            StaticFeatureAccess current = access(element);
                            return current != null && name.equals(current.getName()) && isUnresolved(current)
                                ? insertion(current) : null;
                        }).apply(modificationContext);
                }, -1); // Штатное создание переменной имеет приоритет 0 и идёт раньше.
        }
        catch (RuntimeException | LinkageError failure)
        {
            detail = "failure=" + failure.getClass().getSimpleName(); //$NON-NLS-1$
        }
        finally
        {
            Global.tempLog(PARAMETER_PREPARATION_LOG, "module=" + (uri == null ? null : uri.trimFragment())
                + " offset=" + offset + " length=" + length + " issueName=" + issueName
                + " thread=" + Thread.currentThread().getName() + " " + detail);
        }
    }

    private record ParameterPreparation(String name, String detail) {}

    private static IXtextDocument openParameterDocument(URI module)
    {
        // IssueModificationContext открывает редактор по URI проблемы. Для показа исправления нужен уже открытый.
        if (Display.getCurrent() != null)
        {
            var file = ForeignModuleModel.fileOf(module);
            IXtextDocument document = file == null ? null : ForeignModuleModel.openDocument(file);
            if (document != null)
                return document;
        }
        var documents = BslQueryResultTypes.openDocuments(module);
        return documents.size() == 1 ? documents.get(0) : null;
    }

    private static ParameterPreparation prepareParameter(XtextResource resource, URI module, IXtextDocument document,
        IDocumentExtension4 stamped, long stamp, int offset, int length, String issueName) throws BadLocationException
    {
        if (!(resource instanceof BslResource bsl) || !module.equals(bsl.getURI()))
            return new ParameterPreparation(null, "resource-mismatch"); //$NON-NLS-1$
        var parse = bsl.getParseResult();
        boolean pending = Boolean.TRUE.equals(Global.invoke(document, "needsReconciling")); //$NON-NLS-1$
        boolean initialized = bsl.isFullyInitialized();
        boolean resolved = bsl.isResolveCrossReference();
        boolean linked = bsl.isLinkedBatch();
        String model = " ast=" + Integer.toHexString(System.identityHashCode(parse)) + " modelStamp="
            + bsl.getModificationStamp() + " pending=" + pending + " initialized=" + initialized
            + " resolved=" + resolved + " linked=" + linked;
        if (parse == null || parse.getRootNode() == null || pending || !initialized || !resolved || !linked)
            return new ParameterPreparation(null, "model-not-ready" + model); //$NON-NLS-1$
        if (offset > document.getLength() || length > document.getLength() - offset
            || !issueName.equalsIgnoreCase(document.get(offset, length)))
            return new ParameterPreparation(null, "stale-issue" + model); //$NON-NLS-1$
        ILeafNode leaf = BslNodeLookup.leafAt(parse.getRootNode(), offset);
        StaticFeatureAccess access = leaf == null || leaf.isHidden() || leaf.getOffset() != offset
            || leaf.getLength() != length ? null : access(NodeModelUtils.findActualSemanticObjectFor(leaf));
        if (access == null || !issueName.equalsIgnoreCase(access.getName()))
            return new ParameterPreparation(null, "access-mismatch" + model); //$NON-NLS-1$

        // Даже внутри readOnlyPeekAst обычный FeatureEntry.getFeature() разрешает прокси.
        boolean implicit = access.eGet(BslPackage.Literals.STATIC_FEATURE_ACCESS__IMPLICIT_VARIABLE, false) != null;
        int entries = 0;
        int proxies = 0;
        int missing = 0;
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            EObject feature = (EObject)entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
            entries++;
            if (feature == null)
                missing++;
            else if (feature.eIsProxy())
                proxies++;
        }
        String links = " entries=" + entries + " proxies=" + proxies + " missing=" + missing + " implicit=" + implicit;
        if (implicit || entries > 0 && proxies == 0 && missing == 0)
            return new ParameterPreparation(null, "bound" + model + links); //$NON-NLS-1$
        boolean insertable = insertion(access) != null;
        if (bsl.getParseResult() != parse || !bsl.isLinkedBatch() || !bsl.isResolveCrossReference()
            || stamped.getModificationStamp() != stamp)
            return new ParameterPreparation(null, "model-changed" + model + links); //$NON-NLS-1$
        return new ParameterPreparation(insertable ? access.getName() : null,
            (insertable ? "offered" : "no-insertion") + model + links);
    }

    /** «Добавить параметр» для аннотации «Слишком много параметров» в подсказке редактора модуля. */
    static ICompletionProposal addParameterProposal(XtextAnnotation annotation, Image icon)
    {
        Issue issue = annotation.getIssue();
        IXtextDocument document = annotation.getDocument();
        if (issue == null || document == null || issue.getOffset() == null || issue.getCode() == null)
            return null;
        int offset = issue.getOffset();
        String code = issue.getCode();
        try
        {
            List<String> names = ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
                if (resource == null || resource.getParseResult() == null || !isManyParametersCheck(resource, code))
                    return null;
                ILeafNode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset);
                Invocation invocation = leaf == null ? null
                    : invocation(NodeModelUtils.findActualSemanticObjectFor(leaf));
                return addedParameterNames(invocation);
            });
            return names == null ? null : new AddParameterProposal(document, issue, names, icon);
        }
        catch (RuntimeException e)
        {
            // Документ или аннотация уже недоступны — исправление не предлагается.
            return null;
        }
    }

    private static boolean isManyParametersCheck(XtextResource resource, String code)
    {
        if (MANY_PARAMETERS_CODE.equals(code))
            return true;
        URI uri = resource.getURI();
        if (uri == null || !uri.isPlatformResource())
            return false;
        IProject project = ResourcesPlugin.getWorkspace().getRoot()
            .getFile(new Path(uri.toPlatformString(true))).getProject();
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        CheckUid uid = repository == null ? null : repository.getUidForShortUid(code, project);
        return uid != null && MANY_PARAMETERS_CHECK_ID.equals(uid.getCheckId());
    }

    private static StaticFeatureAccess access(EObject element)
    {
        // Ошибка указывает на само обращение либо на FeatureEntry внутри него.
        return EcoreUtil2.getContainerOfType(element, StaticFeatureAccess.class);
    }

    /** Вызов по элементу проблемы: сам вызов (так его отдаёт применение) или обращение к методу — имя слева от скобок. */
    private static Invocation invocation(EObject element)
    {
        if (element instanceof Invocation invocation)
            return invocation;
        StaticFeatureAccess access = access(element);
        return access != null && access.eContainer() instanceof Invocation invocation
            && invocation.getMethodAccess() == access ? invocation : null;
    }

    /** Смещения берутся из модели узлов: свёртки редактора на них не влияют. */
    private static InsertEdit insertion(StaticFeatureAccess access)
    {
        if (access == null || access.getName() == null || access.getName().isBlank())
            return null;
        Method method = EcoreUtil2.getContainerOfType(access, Method.class);
        if (method == null)
            return null;
        for (FormalParam parameter : method.getFormalParams())
        {
            if (access.getName().equalsIgnoreCase(parameter.getName()))
                return null;
        }
        ICompositeNode accessNode = NodeModelUtils.findActualNodeFor(access);
        ILeafNode[] parens = signatureParens(method);
        if (accessNode == null || parens == null || accessNode.getOffset() <= parens[1].getOffset())
            return null;
        return appendParameters(method, List.of(access.getName()));
    }

    private static boolean isUnresolved(StaticFeatureAccess access)
    {
        // Для undefined-variable EDT может вернуть обращение без единого FeatureEntry.
        return access.getImplicitVariable() == null && (access.getFeatureEntries().isEmpty()
            || access.getFeatureEntries().stream().anyMatch(entry ->
                entry.getFeature() == null || entry.getFeature().eIsProxy()));
    }

    /** Вызываемый метод, только если он из того же модуля: правка вносится в документ вызова. */
    private static Method target(Invocation invocation)
    {
        if (invocation == null || !(invocation.getMethodAccess() instanceof StaticFeatureAccess access))
            return null;
        Method target = null;
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            if (!(entry.getFeature() instanceof Method method) || method.eIsProxy()
                || method.eResource() != invocation.eResource())
                continue;
            if (target != null && target != method)
                return null;
            target = method;
        }
        return target;
    }

    /**
     * Имена параметров, которых не хватает вызываемому методу, — имена переменных из лишних фактических
     * параметров; совпадения с параметрами и переменными метода получают числовой суффикс. Если хоть один
     * лишний параметр не чистое имя переменной, исправление не предлагается.
     */
    private static List<String> addedParameterNames(Invocation invocation)
    {
        Method method = target(invocation);
        if (method == null || signatureParens(method) == null)
            return null;
        int formalCount = method.getFormalParams().size();
        List<Expression> actual = invocation.getParams();
        if (actual.size() <= formalCount)
            return null;
        List<String> taken = new ArrayList<>();
        method.getFormalParams().forEach(parameter -> taken.add(parameter.getName()));
        for (DeclareStatement declare : method.getDeclareStatements())
            declare.getVariables().forEach(variable -> taken.add(variable.getName()));
        method.getImplicitVariables().forEach(variable -> taken.add(variable.getName()));
        List<String> names = new ArrayList<>();
        for (int i = formalCount; i < actual.size(); i++)
        {
            if (!(actual.get(i) instanceof StaticFeatureAccess access) || access.getName() == null
                || access.getName().isBlank())
                return null;
            String base = access.getName();
            String name = base;
            for (int n = 2; containsIgnoreCase(taken, name); n++)
                name = base + n;
            taken.add(name);
            names.add(name);
        }
        return names;
    }

    private static boolean containsIgnoreCase(List<String> names, String name)
    {
        return names.stream().anyMatch(name::equalsIgnoreCase);
    }

    private static InsertEdit appendParameters(Method method, List<String> names)
    {
        ILeafNode[] parens = method == null ? null : signatureParens(method);
        if (parens == null)
            return null;
        String text = String.join(", ", names.stream().map(name -> "Знач " + name).toList());
        if (method.getFormalParams().isEmpty())
            return new InsertEdit(parens[0].getEndOffset(), text);
        FormalParam last = method.getFormalParams().get(method.getFormalParams().size() - 1);
        ICompositeNode lastNode = NodeModelUtils.findActualNodeFor(last);
        if (lastNode == null || lastNode.getEndOffset() > parens[1].getOffset())
            return null;
        return new InsertEdit(lastNode.getEndOffset(), ", " + text);
    }

    /** Открывающая и закрывающая скобки сигнатуры; null при синтаксической ошибке в методе. */
    private static ILeafNode[] signatureParens(Method method)
    {
        ICompositeNode methodNode = NodeModelUtils.findActualNodeFor(method);
        if (methodNode == null)
            return null;
        for (INode node : methodNode.getAsTreeIterable())
        {
            if (BslSyntaxErrors.message(node) != null)
                return null;
        }
        // Ищем скобки именно сигнатуры, не текст в директивах, строках и комментариях.
        ILeafNode open = null;
        for (ILeafNode leaf : methodNode.getLeafNodes())
        {
            if (leaf.isHidden() || !(leaf.getGrammarElement() instanceof Keyword keyword)
                || NodeModelUtils.findActualSemanticObjectFor(leaf) != method)
                continue;
            if ("(".equals(keyword.getValue()) && open == null)
                open = leaf;
            else if (")".equals(keyword.getValue()) && open != null)
                return new ILeafNode[] { open, leaf };
        }
        return null;
    }

    private static final class AddParameterProposal implements ICompletionProposal
    {
        private final IXtextDocument document;
        private final Issue issue;
        private final List<String> names;
        private final Image icon;

        AddParameterProposal(IXtextDocument document, Issue issue, List<String> names, Image icon)
        {
            this.document = document;
            this.issue = issue;
            this.names = names;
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
                    // Вызов или сигнатура могли измениться, пока список исправлений был открыт.
                    Invocation current = invocation(element);
                    return names.equals(addedParameterNames(current))
                        ? appendParameters(target(current), names) : null;
                }).apply(new IModificationContext() {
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
            return (names.size() == 1 ? "Добавить параметр " : "Добавить параметры ")
                + String.join(", ", names.stream().map(name -> "«" + name + "»").toList());
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return "Добавить недостающие параметры со Знач в конец списка параметров вызываемой "
                + "процедуры или функции этого модуля." + Global.pluginSignForTooltip();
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
