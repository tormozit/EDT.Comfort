package tormozit.checks;

import static tormozit.BslFormDynamicNames.collection;
import static tormozit.BslFormDynamicNames.collectionName;
import static tormozit.BslFormDynamicNames.currentForm;
import static tormozit.BslFormDynamicNames.currentFormName;
import static tormozit.BslFormDynamicNames.knownProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParseResult;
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
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com.e1c.g5.v8.dt.check.BslDirectLocationIssue;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.DirectLocation;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.ISuppressSettingsManager;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslFormDynamicNames;
import tormozit.BslFormDynamicNames.FormMembers;
import tormozit.BslFormDynamicNames.Reference;
import tormozit.BslLiteralValues;
import tormozit.BslLiteralValues.ExternalFormAttribute;
import tormozit.BslStructureInsertCommentTypes;
import tormozit.ComfortCheckIds;
import tormozit.ComfortCheckIds.FormMemberCollection;
import tormozit.Global;
import tormozit.early.BslSyntaxErrors;

public final class BslUnknownFormMemberCheck extends BasicCheck<Object>
{
    static final String TITLE = "Неизвестный элемент формы"; //$NON-NLS-1$
    private static final String CONTRIBUTOR = "tormozit.comfort.checks"; //$NON-NLS-1$
    private final ISuppressSettingsManager suppressions;

    public BslUnknownFormMemberCheck()
    {
        this(null);
    }

    BslUnknownFormMemberCheck(ISuppressSettingsManager suppressions)
    {
        this.suppressions = suppressions;
    }

    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER;
    }

    @Override
    protected void configureCheck(CheckConfigurer builder)
    {
        builder.title(TITLE)
            .description("Проверяет обращения через точку и строковый индекс к реквизитам, элементам и командам конкретной формы из любого модуля. "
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
        if (!(object instanceof Module module) || !(module.eResource() instanceof XtextResource resource)
            || monitor.isCanceled())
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

        Form localForm = module.getOwner() instanceof Form form && !form.eIsProxy() ? form : null;
        if (localForm != null)
            checkLocalForm(module, localForm, resource, parsed, preferences, computer, types, acceptor, monitor);
        if (types != null && !monitor.isCanceled())
        {
            ISuppressSettingsManager settings = suppressions != null ? suppressions
                : Global.getOsgiService(ISuppressSettingsManager.class);
            new ExternalFormAccesses(localForm, preferences, computer, types, settings, monitor)
                .check(module, parsed, acceptor);
        }
    }

    private static void checkLocalForm(Module module, Form form, XtextResource resource, IParseResult parsed,
        IBslPreferences preferences, DynamicFeatureAccessComputer computer, TypesComputer types,
        ResultAcceptor acceptor, IProgressMonitor monitor)
    {
        var members = new FormMembers(form);
        boolean suppressed = members.observeAttributeModule(module, monitor::isCanceled);
        BslFormDynamicNames.rememberSavedFormStrictness(module, members.isComplete(FormMemberCollection.ATTRIBUTES));
        if (monitor.isCanceled())
            return;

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
                    reportLiteral(acceptor, parsed.getRootNode(), candidate.literal(), message, resource.getURI());
                }
            }
            else if (candidate.target() instanceof DynamicFeatureAccess access)
            {
                members.prepareCorrection(access, collection, candidate.name());
                reportMember(acceptor, access, message, resource.getURI());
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
                reportMember(acceptor, access, FormMemberCollection.ATTRIBUTES.problem(access.getName()),
                    resource.getURI());
        }
    }

    private static final class ExternalFormAccesses
    {
        private record Target(Form form, FormMemberCollection collection) {}

        private record CheckedForm(FormMembers members, URI moduleUri) {}

        private record Candidate(Target target, Expression access, String name, StringLiteral literal,
            Environments environments, ExternalFormAttribute child, List<TypeItem> receiverTypes) {}

        private final Form localForm;
        private final IBslPreferences preferences;
        private final DynamicFeatureAccessComputer computer;
        private final TypesComputer types;
        private final ISuppressSettingsManager suppressions;
        private final IProgressMonitor monitor;
        private final Map<Form, Optional<CheckedForm>> checkedForms = new IdentityHashMap<>();
        private final Map<Form, Set<FormMemberCollection>> modified = new IdentityHashMap<>();
        private final BslLiteralValues.Pass literalPass = new BslLiteralValues.Pass();

        ExternalFormAccesses(Form localForm, IBslPreferences preferences, DynamicFeatureAccessComputer computer,
            TypesComputer types, ISuppressSettingsManager suppressions, IProgressMonitor monitor)
        {
            this.localForm = localForm;
            this.preferences = preferences;
            this.computer = computer;
            this.types = types;
            this.suppressions = suppressions;
            this.monitor = monitor;
        }

        void check(Module module, IParseResult parsed, ResultAcceptor acceptor)
        {
            List<Candidate> candidates = new ArrayList<>();
            var contents = module.eAllContents();
            while (contents.hasNext() && !monitor.isCanceled())
            {
                EObject node = contents.next();
                if (node instanceof Invocation invocation && invocation.getMethodAccess() instanceof DynamicFeatureAccess call)
                    observe(call);
                Candidate candidate = candidate(node);
                if (candidate != null)
                    candidates.add(candidate);
            }
            if (candidates.isEmpty() || monitor.isCanceled())
                return;

            var project = BslStructureInsertCommentTypes.projectOf(module);
            Set<LiteralProblem> reportedLiterals = new HashSet<>();
            for (Candidate candidate : candidates)
            {
                if (monitor.isCanceled())
                    return;
                Target target = candidate.target();
                FormMemberCollection collection = target.collection();
                if (modified.getOrDefault(target.form(), Set.of()).contains(collection))
                    continue;
                CheckedForm checked = checkedForms.computeIfAbsent(target.form(),
                    form -> Optional.ofNullable(completeMembers(form))).orElse(null);
                if (checked == null)
                    continue;
                FormMembers members = checked.members();
                String name = candidate.name();
                Expression access = candidate.access();
                if (candidate.child() != null && access instanceof DynamicFeatureAccess member)
                {
                    if (BslLiteralValues.missingExternalFormDataProperty(member, candidate.child(), members, computer,
                        candidate.receiverTypes(), candidate.environments(), literalPass, monitor::isCanceled))
                        reportMember(acceptor, member, collection.problem(name), checked.moduleUri());
                    continue;
                }
                if (!members.isComplete(collection) || members.isDeclared(collection, name)
                    || BslFormDynamicNames.isCommonMember(project, collection, name))
                    continue;
                StringLiteral literal = candidate.literal();
                if (access instanceof DynamicFeatureAccess member
                    && !knownProperty(computer.getLastObject(member, candidate.environments(), true), name))
                {
                    members.prepareCorrection(member, collection, name);
                    reportMember(acceptor, member, collection.problem(name), checked.moduleUri());
                }
                else if (access instanceof IndexAccess index && literal != null
                    && !knownProperty(computer.getLastObject(index, candidate.environments(), true), name)
                    && reportedLiterals.add(new LiteralProblem(literal, collection)))
                {
                    members.prepareCorrection(literal, collection, name);
                    reportLiteral(acceptor, parsed.getRootNode(), literal, collection.problem(name), checked.moduleUri());
                }
            }
        }

        private Candidate candidate(EObject node)
        {
            Expression access;
            Expression receiver;
            String name;
            StringLiteral literal = null;
            if (node instanceof DynamicFeatureAccess member && BslUtil.getInvocation(member) == null)
            {
                access = member;
                receiver = member.getSource();
                name = member.getName();
                if (name == null || knownProperty(member.getFeatureEntries(), name))
                    return null;
            }
            else if (node instanceof IndexAccess index)
            {
                access = index;
                receiver = index.getSource();
                literal = BslLiteralValues.assignedStringLiteral(index.getIndex(), literalPass, monitor::isCanceled);
                name = literal == null ? null : new DefaultStringLiteralTextProvider(literal).getText();
                if (name == null || literal.eResource() != index.eResource()
                    || name.chars().anyMatch(ch -> ch == '\t' || ch == '\r' || ch == '\n'))
                    return null;
            }
            else
                return null;
            if (receiver == null || name.isBlank())
                return null;
            Environments environments = environments(access);
            Target target = target(receiver, environments);
            if (target == null && access instanceof DynamicFeatureAccess && !environments.isEmpty()
                && (receiver instanceof DynamicFeatureAccess || receiver instanceof IndexAccess))
            {
                List<TypeItem> receiverTypes = types.computeTypes(receiver, environments);
                if (receiverTypes == null || receiverTypes.isEmpty())
                    return null;
                var child = BslLiteralValues.externalFormAttribute(receiver,
                    owner -> types.computeTypes(owner, environments));
                if (child != null && child.form() != localForm)
                    return new Candidate(new Target(child.form(), FormMemberCollection.ATTRIBUTES), access, name,
                        null, environments, child, receiverTypes);
            }
            if (target == null || target.collection() == FormMemberCollection.ATTRIBUTES && collectionName(name) != null)
                return null;
            return new Candidate(target, access, name, literal, environments, null, List.of());
        }

        private Environments environments(Expression access)
        {
            Environmental context = EcoreUtil2.getContainerOfType(access, Environmental.class);
            return context == null ? Environments.EMPTY : preferences.getLoadEnvs(access).intersect(context.environments());
        }

        private Target target(Expression receiver, Environments environments)
        {
            if (receiver == null || environments.isEmpty() || currentForm(receiver) || collection(receiver, null) != null)
                return null;
            if (receiver instanceof DynamicFeatureAccess access)
            {
                FormMemberCollection collection = collectionName(access.getName());
                if (collection != null && access.getSource() != null)
                {
                    Form form = BslFormDynamicNames.concreteForm(types.computeTypes(access.getSource(), environments));
                    if (form == null || form == localForm)
                        return null;
                    var items = types.computeTypes(receiver, environments);
                    if (items == null || items.isEmpty() || items.stream().anyMatch(item ->
                    {
                        String name = McoreUtil.getTypeName(item);
                        return collection == FormMemberCollection.ELEMENTS
                            ? !"FormAllItems".equals(name) && !"FormItems".equals(name) //$NON-NLS-1$ //$NON-NLS-2$
                            : !"FormCommands".equals(name); //$NON-NLS-1$
                    }))
                        return null;
                    return new Target(form, collection);
                }
            }
            Form form = BslFormDynamicNames.concreteForm(types.computeTypes(receiver, environments));
            return form == null || form == localForm ? null : new Target(form, FormMemberCollection.ATTRIBUTES);
        }

        private void observe(DynamicFeatureAccess call)
        {
            String name = call.getName();
            boolean adds = "Добавить".equalsIgnoreCase(name) || "Вставить".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                || "Add".equalsIgnoreCase(name) || "Insert".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
            boolean changesAttributes = BslFormDynamicNames.changesAttributes(call);
            if (!adds && !changesAttributes)
                return;
            Target target = target(call.getSource(), environments(call));
            if (target != null && changesAttributes == (target.collection() == FormMemberCollection.ATTRIBUTES))
                modified.computeIfAbsent(target.form(), form -> EnumSet.noneOf(FormMemberCollection.class))
                    .add(target.collection());
        }

        private CheckedForm completeMembers(Form form)
        {
            if (suppressedInMetadata(form))
                return null;
            FormMembers members = new FormMembers(form);
            URI moduleUri = null;
            Set<Form> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Form current = form; current != null && !current.eIsProxy() && visited.add(current);
                current = current.getBaseForm())
            {
                Module owner = current.getModule();
                if (owner == null || owner.eIsProxy() || !(owner.eResource() instanceof XtextResource resource))
                    return null;
                if (current == form)
                    moduleUri = resource.getURI();
                var parsed = resource.getParseResult();
                if (parsed == null || BslSyntaxErrors.hasErrors(parsed))
                    return null;
                boolean suppressed = members.observeAttributeModule(owner, monitor::isCanceled);
                if (current == form)
                    BslFormDynamicNames.rememberSavedFormStrictness(owner, members.isComplete(FormMemberCollection.ATTRIBUTES));
                if (current == form && suppressed)
                    return null;
                var contents = owner.eAllContents();
                while (contents.hasNext() && !monitor.isCanceled())
                    if (contents.next() instanceof Invocation call)
                        members.observe(call, computer);
                if (monitor.isCanceled())
                    return null;
            }
            return new CheckedForm(members, moduleUri);
        }

        private boolean suppressedInMetadata(Form form)
        {
            if (suppressions == null)
                return false;
            var metadata = form.getMdForm();
            return metadata != null && !metadata.eIsProxy()
                && suppressions.isSuppressed(metadata, ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER, CONTRIBUTOR);
        }
    }

    private record LiteralProblem(StringLiteral literal, FormMemberCollection collection) {}

    private static void reportMember(ResultAcceptor acceptor, DynamicFeatureAccess access, String message, URI formModule)
    {
        var nodes = NodeModelUtils.findNodesForFeature(access, BslPackage.Literals.FEATURE_ACCESS__NAME);
        if (formModule == null || nodes.isEmpty())
        {
            acceptor.addIssue(message, access, BslPackage.Literals.FEATURE_ACCESS__NAME);
            return;
        }
        INode node = nodes.get(0);
        var location = new DirectLocation(node.getOffset(), node.getLength(), node.getStartLine(), access);
        acceptor.addIssue(new BslDirectLocationIssue(message, location,
            ComfortCheckIds.FORM_SUPPRESSION_MODULE_DATA, formModule.toString()));
    }

    /** Диапазон содержимого строки, как у comfort-bsl-unknown-column. */
    private static void reportLiteral(ResultAcceptor acceptor, INode root, StringLiteral literal, String message,
        URI formModule)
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
                var location = new DirectLocation(offset, length, line, literal);
                acceptor.addIssue(formModule == null ? new BslDirectLocationIssue(message, location)
                    : new BslDirectLocationIssue(message, location,
                        ComfortCheckIds.FORM_SUPPRESSION_MODULE_DATA, formModule.toString()));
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
