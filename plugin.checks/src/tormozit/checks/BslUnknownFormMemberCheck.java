package tormozit.checks;

import static tormozit.BslFormDynamicNames.collection;
import static tormozit.BslFormDynamicNames.collectionName;
import static tormozit.BslFormDynamicNames.currentForm;
import static tormozit.BslFormDynamicNames.currentFormName;
import static tormozit.BslFormDynamicNames.knownProperty;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.util.BslUtil;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.mcore.Environmental;
import com.e1c.g5.v8.dt.check.BslDirectLocationIssue;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.DirectLocation;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslFormDynamicNames;
import tormozit.BslFormDynamicNames.FormMembers;
import tormozit.BslFormDynamicNames.Reference;
import tormozit.BslLiteralValues;
import tormozit.BslStructureInsertCommentTypes;
import tormozit.ComfortCheckIds;
import tormozit.ComfortCheckIds.FormMemberCollection;
import tormozit.early.BslSyntaxErrors;

public final class BslUnknownFormMemberCheck extends BasicCheck<Object>
{
    static final String TITLE = "Неизвестный элемент формы"; //$NON-NLS-1$

    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER;
    }

    @Override
    protected void configureCheck(CheckConfigurer builder)
    {
        builder.title(TITLE)
            .description("Проверяет обращения через точку и строковый индекс к реквизитам, элементам и командам текущей формы. "
                + "Проверяет обращения через точку к дочерним реквизитам при подтверждённой полноте их состава. "
                + "Учитывает программное пополнение коллекций формы и неизвестные имена, общие для нескольких форм.")
            .complexity(CheckComplexity.NORMAL)
            .severity(IssueSeverity.MINOR)
            .issueType(IssueType.WARNING)
            .module()
            .checkedObjectType(BslPackage.Literals.MODULE);
    }

    @Override
    protected void check(Object object, ResultAcceptor acceptor, ICheckParameters parameters, IProgressMonitor monitor)
    {
        if (!(object instanceof Module module) || !(module.getOwner() instanceof Form form) || form.eIsProxy()
            || !(module.eResource() instanceof XtextResource resource) || monitor.isCanceled())
            return;
        var parsed = resource.getParseResult();
        var services = resource.getResourceServiceProvider();
        if (parsed == null || BslSyntaxErrors.hasErrors(parsed) || services == null)
            return;
        var preferences = services.get(IBslPreferences.class);
        var computer = services.get(DynamicFeatureAccessComputer.class);
        var types = services.get(TypesComputer.class);
        if (preferences == null || computer == null)
            return;

        boolean suppressed = BslFormDynamicNames.isFormMemberCheckSuppressed(module, parsed.getRootNode(), monitor::isCanceled);
        if (monitor.isCanceled())
            return;

        var members = new FormMembers(form);
        var literalPass = new BslLiteralValues.Pass();
        List<Reference> candidates = new ArrayList<>();
        List<DynamicFeatureAccess> childAccesses = new ArrayList<>();
        Set<String> unclassified = new HashSet<>();
        var contents = module.eAllContents();
        while (contents.hasNext())
        {
            if (monitor.isCanceled())
                return;
            EObject next = contents.next();
            if (next instanceof Invocation call)
                members.observe(call, computer);
            if (next instanceof StringLiteral literal)
                BslFormDynamicNames.clearObservation(literal);
            if (next instanceof IndexAccess index && index.getIndex() != null)
            {
                BslFormDynamicNames.clearObservation(index.getIndex());
                Reference candidate = indexedReference(index, literalPass, computer, preferences, members, monitor);
                if (candidate != null)
                    candidates.add(candidate);
            }
            if (!(next instanceof DynamicFeatureAccess access))
                continue;
            BslFormDynamicNames.clearObservation(access);
            if (BslUtil.getInvocation(access) != null
                || access.getName() == null || access.getName().isBlank())
                continue;
            FormMemberCollection collection = collection(access.getSource(), computer);
            if (collection == null && currentForm(access.getSource()))
                collection = FormMemberCollection.ATTRIBUTES;
            if (collection == null && access.getSource() instanceof FeatureAccess receiver
                && (collectionName(receiver.getName()) != null || currentFormName(receiver.getName())))
                unclassified.add(receiver.getName());
            if (collection == null)
            {
                if (types != null && !suppressed && access.getSource() != null
                    && !knownProperty(access.getFeatureEntries(), access.getName()))
                    childAccesses.add(access);
                continue;
            }
            if (members.isDeclared(collection, access.getName()))
                continue;
            Environmental context = EcoreUtil2.getContainerOfType(access, Environmental.class);
            if (context == null)
                continue;
            var environments = preferences.getLoadEnvs(access).intersect(context.environments());
            if (!environments.isEmpty()
                && !knownProperty(computer.getLastObject(access, environments, true), access.getName()))
                candidates.add(new Reference(access, collection, access.getName(), null));
        }

        if (monitor.isCanceled())
            return;
        var mdForm = form.getMdForm();
        UUID formId = mdForm == null || mdForm.eIsProxy() ? null : mdForm.getUuid();
        var project = BslStructureInsertCommentTypes.projectOf(module);
        Set<Reference> common = BslFormDynamicNames.observe(project, formId, resource.getURI(), candidates);
        if (suppressed)
            return;
        Set<LiteralProblem> reportedLiterals = new HashSet<>();
        for (Reference candidate : candidates)
        {
            if (monitor.isCanceled())
                return;
            FormMemberCollection collection = candidate.collection();
            if (!members.isComplete(collection) || common.contains(candidate))
                continue;
            String message = collection.problem(candidate.name());
            if (candidate.literal() != null)
            {
                if (reportedLiterals.add(new LiteralProblem(candidate.literal(), collection)))
                {
                    if (candidate.target() == candidate.literal())
                        members.prepareCorrection(candidate.literal(), collection, candidate.name());
                    reportLiteral(acceptor, parsed.getRootNode(), candidate.literal(), message);
                }
            }
            else if (candidate.target() instanceof DynamicFeatureAccess access)
            {
                members.prepareCorrection(access, collection, candidate.name());
                acceptor.addIssue(message, access, BslPackage.Literals.FEATURE_ACCESS__NAME);
            }
        }
        for (DynamicFeatureAccess access : childAccesses)
        {
            if (monitor.isCanceled())
                return;
            Environmental context = EcoreUtil2.getContainerOfType(access, Environmental.class);
            if (context == null)
                continue;
            var environments = preferences.getLoadEnvs(access).intersect(context.environments());
            if (!environments.isEmpty()
                && BslLiteralValues.missingFormDataProperty(access, resource, members, computer, types, environments))
                acceptor.addIssue(FormMemberCollection.ATTRIBUTES.problem(access.getName()),
                    access, BslPackage.Literals.FEATURE_ACCESS__NAME);
        }
    }

    private record LiteralProblem(StringLiteral literal, FormMemberCollection collection) {}

    /** Диапазон содержимого строки, как у comfort-bsl-unknown-column. */
    private static void reportLiteral(ResultAcceptor acceptor, INode root, StringLiteral literal, String message)
    {
        var lines = NodeModelUtils.findNodesForFeature(literal, BslPackage.Literals.STRING_LITERAL__LINES);
        if (!lines.isEmpty())
        {
            var provider = new DefaultStringLiteralTextProvider(literal);
            var from = provider.getLocation(0);
            var to = provider.getLocation(provider.getText().length());
            if (from != null && to != null && from.getSecond() < to.getSecond())
            {
                int offset = lines.get(0).getOffset() + from.getSecond();
                int length = to.getSecond() - from.getSecond();
                int line = NodeModelUtils.getLineAndColumn(root, offset).getLine();
                acceptor.addIssue(new BslDirectLocationIssue(message, new DirectLocation(offset, length, line, literal)));
                return;
            }
        }
        acceptor.addIssue(message, literal);
    }

    private static Reference indexedReference(IndexAccess index, BslLiteralValues.Pass literalPass,
        DynamicFeatureAccessComputer computer, IBslPreferences preferences,
        FormMembers members, IProgressMonitor monitor)
    {
        FormMemberCollection collection = collection(index.getSource(), computer);
        if (collection == null && currentForm(index.getSource()))
            collection = FormMemberCollection.ATTRIBUTES;
        if (collection == null)
            return null;
        Expression key = index.getIndex();
        StringLiteral literal = BslLiteralValues.assignedStringLiteral(key, literalPass, monitor::isCanceled);
        String name = literal == null ? null : new DefaultStringLiteralTextProvider(literal).getText();
        Environmental context = EcoreUtil2.getContainerOfType(index, Environmental.class);
        boolean unknown = name != null && !name.isBlank() && name.chars().noneMatch(c -> c == '\t' || c == '\r' || c == '\n')
            && context != null && !members.isDeclared(collection, name);
        if (unknown)
        {
            var environments = preferences.getLoadEnvs(index).intersect(context.environments());
            unknown = !environments.isEmpty() && !knownProperty(computer.getLastObject(index, environments, true), name);
        }
        if (literal != null && literal.eResource() != index.eResource())
            literal = null;
        return unknown ? new Reference(key, collection, name, literal) : null;
    }

}
