package tormozit;

import java.util.List;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.TextSelection;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.IContextInformation;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.validation.XtextAnnotation;
import org.eclipse.xtext.validation.Issue;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.ui.util.OpenHelper;
import com.e1c.g5.v8.dt.check.settings.CheckUid;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;

/**
 * Быстрые исправления для несовместимости типов из проверки Комфорта.
 * Используется и предложением редактора, и framework-исправлением маркера проверки.
 */
public final class BslExpectedTypeQuickFix
{
    public enum Kind
    {
        EXPECTED("Редактировать ожидаемый тип",
            "Открыть объявление ожидаемого типа и выделить его. Для ключа структуры или колонки таблицы или дерева значений "
                + "при необходимости создаётся боковой комментарий."),
        RECEIVED("Редактировать полученный тип",
            "Выделить документирующий тип переданного параметра. При необходимости добавить описание и тип.");

        public final String title;
        public final String description;

        Kind(String title, String description)
        {
            this.title = title;
            this.description = description;
        }
    }

    private static final String CHECK_ID = ComfortCheckIds.BSL_VALUE_TYPE;
    static final String LOG_TOPIC = "expected-type-quick-fix"; //$NON-NLS-1$
    private static final String CHECK_BUNDLE = "tormozit.comfort.checks"; //$NON-NLS-1$
    private static final String FIX_MODEL_BUNDLE = "com.e1c.g5.v8.dt.bsl.check"; //$NON-NLS-1$
    private static final String FIX_MODEL_API =
        "com.e1c.g5.v8.dt.bsl.check.qfix.IXtextBslModuleFixModel"; //$NON-NLS-1$

    private BslExpectedTypeQuickFix()
    {
    }

    /** Место объявленного типа или данные для его добавления. */
    public record Target(URI uri, int offset, int length, String typeText, SideComment sideComment,
        ParameterEdit parameterEdit)
    {
        public Target(URI uri, int offset, int length, String typeText)
        {
            this(uri, offset, length, typeText, null, null);
        }

        boolean selectsExistingType()
        {
            return length > 0 || sideComment != null && sideComment.edit().text().isEmpty()
                && sideComment.edit().length() > 0;
        }
    }

    private record SideComment(String statementText, DeclareExpressionTypeHandler.Edit edit) {}

    private record ParameterEdit(URI parameterUri, String argumentText) {}

    /** Предложение Ctrl+1 для аннотации редактора модуля. */
    public static ICompletionProposal proposal(XtextAnnotation annotation, Image icon, Kind kind)
    {
        Issue issue = annotation == null ? null : annotation.getIssue();
        IXtextDocument document = annotation == null ? null : annotation.getDocument();
        if (issue == null || document == null || issue.getCode() == null)
            return null;
        Target target = locate(issue, document, kind);
        return target == null ? null : new Proposal(target, icon, kind);
    }

    /** Поиск явного типа по документу проверки, в том числе из модели framework-исправления. */
    private static Target locate(Issue issue, IDocument document, Kind kind)
    {
        if (!(document instanceof IXtextDocument xtext) || issue == null)
            return null;
        String context = "code=" + issue.getCode() + " problem=" + issue.getUriToProblem()
            + " offset=" + issue.getOffset(); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        try
        {
            return ContentAssistSessionReloader.readOnlyPeekAst(xtext, resource ->
            {
                if (resource == null || !isThisCheck(issue, resource))
                    return null;
                Target target = locate(issue, resource, kind);
                if (kind == Kind.EXPECTED)
                    Global.tempLog(LOG_TOPIC, context + " target=" + (target == null ? null //$NON-NLS-1$
                        : target.uri() + "@" + target.offset() + "+" + target.length())); //$NON-NLS-1$ //$NON-NLS-2$
                return target;
            });
        }
        catch (RuntimeException e)
        {
            if (kind == Kind.EXPECTED)
                Global.tempLog(LOG_TOPIC, context + " error=" + e); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Получение issue и документа из модели {@code SingleVariantXtextBslModuleFixContext} без зависимости
     * бандла проверок от внутренних API EDT: модель приходит сюда уже из бандла проверок.
     */
    public static Target locateFromFixModel(Object model, Kind kind)
    {
        if (model == null)
            return null;
        try
        {
            var bundle = Platform.getBundle(FIX_MODEL_BUNDLE);
            if (bundle == null)
                return null;
            Class<?> api = bundle.loadClass(FIX_MODEL_API);
            Object issue = api.getMethod("getIssue").invoke(model); //$NON-NLS-1$
            Object document = api.getMethod("getDocument").invoke(model); //$NON-NLS-1$
            return issue instanceof Issue xtextIssue ? locate(xtextIssue, (IDocument)document, kind) : null;
        }
        catch (ReflectiveOperationException | ClassCastException e)
        {
            // Контекст маркера не дал Xtext-модель — исправление не предлагается.
            return null;
        }
    }

    /** Открывает объявление типа для редактирования, сохраняя позицию в истории переходов. */
    public static void reveal(Target target)
    {
        reveal(target, Kind.EXPECTED);
    }

    public static void reveal(Target target, Kind kind)
    {
        if (target == null)
            return;
        IWorkbenchPage page = Global.getActivePage();
        if (page == null)
            return;
        // Исправление можно вызвать и из панели «Проблемы»: историю сохраняем, только
        // когда переход идёт из модуля — в остальных случаях отмечать нечего.
        IWorkbenchPart part = page.getActivePart();
        IEditorPart source = part == null ? null : GetRef.getActiveBslEditor(part);
        if (source == null)
        {
            open(page, target, kind);
            return;
        }
        try (NavigationHistoryScope history = new NavigationHistoryScope(page, source))
        {
            open(page, target, kind);
            history.markOpened();
        }
    }

    private static void open(IWorkbenchPage page, Target target, Kind kind)
    {
        if (kind == Kind.RECEIVED)
        {
            var file = ResourcesPlugin.getWorkspace().getRoot()
                .getFile(new Path(target.uri().toPlatformString(true)));
            GoToDefinition.openBslModuleGranularEditor(file, editor ->
            {
                if (target.parameterEdit() == null)
                    editor.selectAndReveal(target.offset(), target.length());
                else
                    declareReceivedType(editor, target);
                return true;
            });
            return;
        }
        IEditorPart part = new OpenHelper(page).openEditor(target.uri(),
            new TextSelection(target.offset(), Math.max(target.length(), 0)));
        if (target.sideComment() == null)
            return;
        var editor = GetRef.getActiveBslEditor(part);
        if (editor == null || editor.getDocument() == null)
            return;
        var document = editor.getDocument();
        var sideComment = target.sideComment();
        try
        {
            // Маркер мог устареть, пока исходный модуль был открыт или изменён.
            int length = sideComment.statementText().length();
            int end = target.offset() + length;
            var line = document.getLineInformationOfOffset(end);
            if (line.getOffset() + line.getLength() != end
                || !sideComment.statementText().equals(document.get(target.offset(), length)))
                return;
            DeclareExpressionTypeHandler.applyEdit(editor, sideComment.edit());
        }
        catch (BadLocationException ignored)
        {
            // Место правки уже недоступно в текущей версии документа.
        }
    }

    private static void declareReceivedType(IEditorPart part, Target target)
    {
        var editor = GetRef.getActiveBslEditor(part);
        if (editor == null || editor.getDocument() == null || !editor.isEditable())
            return;
        var document = editor.getDocument();
        ParameterEdit pending = target.parameterEdit();
        try
        {
            DeclareExpressionTypeHandler.Edit edit = document.readOnly(resource ->
            {
                EObject argument = resource == null ? null : resource.getEObject(target.uri().fragment());
                FormalParam parameter = receivedParameter(argument);
                ICompositeNode node = argument == null ? null : NodeModelUtils.findActualNodeFor(argument);
                if (parameter == null || !pending.parameterUri().equals(EcoreUtil.getURI(parameter))
                    || node == null || node.getOffset() != target.offset()
                    || !pending.argumentText().equals(document.get(node.getOffset(), node.getLength())))
                    return null;
                Method method = (Method)parameter.eContainer();
                Target existing = commentTarget(method, parameter);
                if (existing != null)
                    return new DeclareExpressionTypeHandler.Edit(0, "", existing.offset(), existing.length()); //$NON-NLS-1$
                return DeclareExpressionTypeHandler.planParameterType(resource, document, method, parameter, argument);
            });
            if (edit != null)
                DeclareExpressionTypeHandler.applyEdit(editor, edit);
        }
        catch (RuntimeException | BadLocationException ignored)
        {
            // Объявление или диапазон правки уже недоступны в документе.
        }
    }

    private static boolean isThisCheck(Issue issue, XtextResource resource)
    {
        if (issue.getCode() == null)
            return false;
        if (CHECK_ID.equals(issue.getCode()))
            return true;
        URI uri = resource.getURI();
        if (uri == null || !uri.isPlatformResource())
            return false;
        IProject project = ResourcesPlugin.getWorkspace().getRoot()
            .getFile(new Path(uri.toPlatformString(true))).getProject();
        ICheckRepository repository = Global.getOsgiService(ICheckRepository.class);
        CheckUid uid = repository == null ? null : repository.getUidForShortUid(issue.getCode(), project);
        return uid != null && CHECK_ID.equals(uid.getCheckId());
    }

    private static Target locate(Issue issue, XtextResource resource, Kind kind)
    {
        URI problem = issue.getUriToProblem();
        if (problem == null || problem.fragment() == null)
            return null;
        EObject element = resource.getEObject(problem.fragment());
        if (element == null)
            return null;
        if (kind == Kind.RECEIVED)
            return receivedTarget(element, resource);
        if (element.eContainer() instanceof SimpleStatement assignment
            && assignment.getRight() == element && assignment.getLeft() instanceof DynamicFeatureAccess access)
            return assignmentTarget(access, assignment, resource, false);
        // Проверка ставит предупреждение на выражение аргумента целиком.
        // Если аргумент сам является вызовом, его ожидаемый тип задаёт внешний вызов.
        if (!(element.eContainer() instanceof Invocation invocation))
            return null;
        int index = invocation.getParams().indexOf(element);
        if (index < 0)
            return null;
        FeatureAccess access = invocation.getMethodAccess();
        if (access == null)
            return null;
        for (FeatureEntry entry : entries(access, invocation, resource))
        {
            EObject feature = entry.getFeature();
            if (feature != null && feature.eIsProxy())
                feature = EcoreUtil.resolve(feature, invocation);
            if (feature instanceof BslContextDefMethod exported)
                feature = sourceMethod(exported, invocation);
            if (!(feature instanceof Method method) || method.eIsProxy()
                || index >= method.getFormalParams().size())
                continue;
            Target target = commentTarget(method, method.getFormalParams().get(index));
            if (target != null)
                return target;
        }
        return null;
    }

    private static Target receivedTarget(EObject argument, XtextResource resource)
    {
        FormalParam parameter = receivedParameter(argument);
        if (parameter == null || resource.getURI() == null || !resource.getURI().isPlatformResource())
            return null;
        Target existing = commentTarget((Method)parameter.eContainer(), parameter);
        if (existing != null)
            return existing;
        ICompositeNode node = NodeModelUtils.findActualNodeFor(argument);
        if (node == null)
            return null;
        int startInNode = node.getOffset() - node.getTotalOffset();
        String argumentText = node.getText().substring(startInNode, startInNode + node.getLength());
        return new Target(EcoreUtil.getURI(argument), node.getOffset(), 0, null,
            null, new ParameterEdit(EcoreUtil.getURI(parameter), argumentText));
    }

    /** Полученный тип берётся у параметра текущего метода, переданного отдельным аргументом. */
    private static FormalParam receivedParameter(EObject argument)
    {
        if (!(argument instanceof StaticFeatureAccess access)
            || !(access.eContainer() instanceof Invocation call) || !call.getParams().contains(access))
            return null;
        Method caller = EcoreUtil2.getContainerOfType(access, Method.class);
        if (caller == null)
            return null;
        FormalParam result = null;
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            if (!(entry.getFeature() instanceof FormalParam parameter) || parameter.eIsProxy()
                || parameter.eContainer() != caller || (result != null && result != parameter))
                return null;
            result = parameter;
        }
        return result;
    }

    static Target assignmentTarget(DynamicFeatureAccess access, SimpleStatement assignment,
        XtextResource resource, boolean columnsOnly)
    {
        IBslPreferences preferences = resource.getResourceServiceProvider().get(IBslPreferences.class);
        Environments envs = preferences == null ? Environments.EMPTY : environments(assignment, preferences);
        List<FeatureEntry> members = entries(access, assignment, resource);
        Global.tempLog(LOG_TOPIC, "assignment=" + EcoreUtil.getURI(assignment) + " member=" + access.getName() //$NON-NLS-1$ //$NON-NLS-2$
            + " environments=" + envs + " entries=" + members.size()); //$NON-NLS-1$ //$NON-NLS-2$
        Target result = null;
        for (FeatureEntry entry : members)
        {
            if (!envs.containsAny(entry.getEnvironments()))
                continue;
            if (!(entry.getFeature() instanceof Property property) || property.eIsProxy())
                return null;
            // Инициализация ключа «Неопределено» может прийти отдельным свойством вместе с объявлением из
            // комментария. Такой вариант не ограничивает тип значения в проверке совместимости.
            List<String> types = property.getTypes().stream().map(McoreUtil::getTypeName).toList();
            boolean undefinedOnly = !types.isEmpty() && types.stream().allMatch("Undefined"::equals); //$NON-NLS-1$
            Global.tempLog(LOG_TOPIC, "member=" + property.getName() + " environments=" + entry.getEnvironments() //$NON-NLS-1$ //$NON-NLS-2$
                + " types=" + types + " ignored=" + (!columnsOnly && undefinedOnly)); //$NON-NLS-1$ //$NON-NLS-2$
            if (!columnsOnly && undefinedOnly)
                continue;
            Target target = BslStructureInsertCommentTypes.expectedPropertyTypeTarget(property, assignment, columnsOnly);
            if (target == null || (result != null && !result.equals(target)))
                return null;
            result = target;
        }
        return result;
    }

    static Target sideCommentTarget(Statement statement, List<TypeItem> types)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(statement);
        if (node == null)
            return null;
        int start = node.getOffset();
        int end = node.getEndOffset();
        String source = node.getRootNode().getText();
        int lineEnd = source.indexOf('\n', end);
        if (lineEnd < 0)
            lineEnd = source.length();
        if (lineEnd > end && source.charAt(lineEnd - 1) == '\r')
            lineEnd--;
        var edit = DeclareExpressionTypeHandler.planSideComment(source.substring(end, lineEnd), end, types);
        if (edit == null)
            return null;
        return new Target(EcoreUtil.getURI(statement), start, 0, null,
            new SideComment(source.substring(start, lineEnd), edit), null);
    }

    /** Разрешение обращения так же, как в самой проверке. */
    private static List<FeatureEntry> entries(FeatureAccess access, EObject context, XtextResource resource)
    {
        if (access instanceof StaticFeatureAccess stat)
            return stat.getFeatureEntries();
        if (access instanceof DynamicFeatureAccess dyn)
        {
            var services = resource.getResourceServiceProvider();
            DynamicFeatureAccessComputer dynamic = services.get(DynamicFeatureAccessComputer.class);
            IBslPreferences preferences = services.get(IBslPreferences.class);
            if (dynamic == null || preferences == null)
                return List.of();
            Environments envs = environments(context, preferences);
            return dynamic.getLastObject(dyn, envs, true);
        }
        return List.of();
    }

    private static Environments environments(EObject object, IBslPreferences preferences)
    {
        Environmental owner = EcoreUtil2.getContainerOfType(object, Environmental.class);
        return owner == null ? Environments.EMPTY
            : preferences.getLoadEnvs(object).intersect(owner.environments());
    }

    /** Экспортный метод модуля приходит методом контекста; исходный BSL-метод лежит по sourceUri. */
    private static Method sourceMethod(BslContextDefMethod exported, EObject context)
    {
        URI uri = exported.getSourceUri();
        if (uri == null)
            return null;
        Resource contextResource = context.eResource();
        if (uri.isRelative() && contextResource != null)
            uri = uri.resolve(contextResource.getURI());
        EObject proxy = EcoreFactory.eINSTANCE.createEObject();
        ((InternalEObject)proxy).eSetProxyURI(uri);
        try
        {
            EObject resolved = EcoreUtil.resolve(proxy, context);
            return resolved instanceof Method method && !method.eIsProxy() ? method : null;
        }
        catch (RuntimeException e)
        {
            // Контекст модели недоступен: явный тип из другого модуля не находится.
            return null;
        }
    }

    /** Диапазон типа или ссылки на него в комментарии параметра. */
    private static Target commentTarget(Method method, FormalParam parameter)
    {
        Module module = EcoreUtil2.getContainerOfType(method, Module.class);
        if (module == null)
            return null;
        BslDocumentationComment comment = BslStructureInsertCommentTypes.parseMethodComment(method, module);
        if (comment == null || comment.getParametersSection() == null)
            return null;
        TypeSection.FieldDefinition definition =
            comment.getParametersSection().getParameterByName(parameter.getName());
        return commentFieldTarget(method, comment, definition);
    }

    /** Диапазон типа поля или параметра, найденного в документирующем комментарии. */
    static Target commentFieldTarget(Method method, BslDocumentationComment comment,
        TypeSection.FieldDefinition definition)
    {
        ICompositeNode methodNode = NodeModelUtils.findActualNodeFor(method);
        if (definition == null || methodNode == null)
            return null;
        int[] lines = comment.getLineGlobalOffsets();
        int start = Integer.MAX_VALUE;
        int end = -1;
        StringBuilder names = new StringBuilder();
        String source = methodNode.getRootNode().getText();
        for (TypeSection section : definition.getTypeSections())
        {
            List<TypeSection.TypeDefinition> types = section.getTypeDefinitions();
            for (TypeSection.TypeDefinition type : types)
            {
                String name = type.getTypeName();
                int line = type.getLineNumber();
                if (name == null || name.isBlank() || lines == null || line < 0 || line >= lines.length)
                    continue;
                int offset = methodNode.getTotalOffset() + lines[line] + type.getNameOffset();
                int finish = offset + name.length();
                if (offset < 0 || finish > source.length()
                    || !source.regionMatches(true, offset, name, 0, name.length()))
                    continue;
                start = Math.min(start, offset);
                end = Math.max(end, finish);
                if (names.length() > 0)
                    names.append(", "); //$NON-NLS-1$
                names.append(name);
            }
        }
        if (end >= 0)
            return new Target(EcoreUtil.getURI(method), start, end - start, names.toString());

        int line = definition.getLineNumber();
        if (lines == null || line < 0 || line >= lines.length)
            return null;
        String name = definition.getName();
        int nameStart = methodNode.getTotalOffset() + lines[line] + definition.getNameOffset();
        if (!source.regionMatches(true, nameStart, name, 0, name.length()))
            return null;
        int nameEnd = nameStart + name.length();
        int lineEnd = source.indexOf('\n', nameEnd);
        if (lineEnd < 0)
            lineEnd = source.length();
        var link = DeclareExpressionTypeHandler.linkTypeEdit(source.substring(nameEnd, lineEnd), nameEnd);
        if (link == null)
            return null;
        String text = source.substring(link.selection(), link.selection() + link.length());
        return new Target(EcoreUtil.getURI(method), link.selection(), link.length(), text);
    }

    private static final class Proposal implements ICompletionProposal
    {
        private final Target target;
        private final Image icon;
        private final Kind kind;

        Proposal(Target target, Image icon, Kind kind)
        {
            this.target = target;
            this.icon = icon;
            this.kind = kind;
        }

        @Override
        public void apply(IDocument document)
        {
            reveal(target, kind);
        }

        @Override
        public String getDisplayString()
        {
            return kind.title;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return kind.description + Global.pluginSignForTooltip();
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
