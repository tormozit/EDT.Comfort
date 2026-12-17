package tormozit.checks;

import static tormozit.BslFormDynamicNames.collection;
import static tormozit.BslFormDynamicNames.collectionName;
import static tormozit.BslFormDynamicNames.currentForm;
import static tormozit.BslFormDynamicNames.currentFormName;
import static tormozit.BslFormDynamicNames.knownProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.util.BslUtil;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormItemContainer;
import com._1c.g5.v8.dt.mcore.Environmental;
import com.e1c.g5.v8.dt.check.BslDirectLocationIssue;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.DirectLocation;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslFormDynamicNames;
import tormozit.BslFormDynamicNames.Reference;
import tormozit.BslLiteralValues;
import tormozit.BslStructureInsertCommentTypes;
import tormozit.ComfortCheckIds;
import tormozit.ComfortCheckIds.FormMemberCollection;
import tormozit.Global;

public final class BslUnknownFormMemberCheck extends BasicCheck<Object>
{
    private static final String LOG = "unknown-form-members"; //$NON-NLS-1$

    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER;
    }

    @Override
    protected void configureCheck(CheckConfigurer builder)
    {
        builder.title("Неизвестный реквизит, элемент или команда формы")
            .description("Проверяет обращения через точку и строковый индекс к реквизитам, элементам и командам текущей формы. "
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
        if (parsed == null || parsed.hasSyntaxErrors() || services == null)
            return;
        var preferences = services.get(IBslPreferences.class);
        var computer = services.get(DynamicFeatureAccessComputer.class);
        if (preferences == null || computer == null)
            return;

        var suppressed = EnumSet.noneOf(FormMemberCollection.class);
        for (var leaf : parsed.getRootNode().getLeafNodes())
        {
            if (monitor.isCanceled())
                return;
            if (leaf.isHidden() && leaf.getText().startsWith("//")) //$NON-NLS-1$
                for (FormMemberCollection collection : FormMemberCollection.values())
                    if (collection.isSuppression(leaf.getText()))
                        suppressed.add(collection);
        }

        var dynamic = EnumSet.noneOf(FormMemberCollection.class);
        Map<FormMemberCollection, Set<String>> declared = declaredMembers(form);
        var literalPass = new BslLiteralValues.Pass();
        List<Reference> candidates = new ArrayList<>();
        Set<String> unclassified = new HashSet<>();
        var contents = module.eAllContents();
        while (contents.hasNext())
        {
            if (monitor.isCanceled())
                return;
            EObject next = contents.next();
            if (next instanceof Invocation call)
            {
                FormMemberCollection modified = modifiedCollection(call, computer);
                if (modified != null)
                    dynamic.add(modified);
            }
            if (next instanceof StringLiteral literal)
                BslFormDynamicNames.clearObservation(literal);
            if (next instanceof IndexAccess index && index.getIndex() != null)
            {
                BslFormDynamicNames.clearObservation(index.getIndex());
                Reference candidate = indexedReference(index, literalPass, computer, preferences, declared, monitor);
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
            if (collection == null || declared.get(collection).contains(normalize(access.getName())))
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
        Global.tempLog(LOG, "module=" + resource.getURI() + " formUuid=" + formId + " dynamic=" + dynamic //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " suppressed=" + suppressed + " unclassifiedReceivers=" + unclassified //$NON-NLS-1$ //$NON-NLS-2$
            + " candidates=" + candidates.stream() //$NON-NLS-1$
                .map(entry -> entry.collection() + "." + entry.name()).distinct().toList() //$NON-NLS-1$
            + " common=" + common.stream().map(Reference::name).distinct().toList()); //$NON-NLS-1$
        Set<LiteralProblem> reportedLiterals = new HashSet<>();
        for (Reference candidate : candidates)
        {
            if (monitor.isCanceled())
                return;
            FormMemberCollection collection = candidate.collection();
            if (suppressed.contains(collection) || dynamic.contains(collection) || common.contains(candidate))
                continue;
            String message = collection.problem(candidate.name());
            if (candidate.literal() != null)
            {
                if (reportedLiterals.add(new LiteralProblem(candidate.literal(), collection)))
                    reportLiteral(acceptor, parsed.getRootNode(), candidate.literal(), message);
            }
            else if (candidate.target() instanceof DynamicFeatureAccess access)
                acceptor.addIssue(message, access, BslPackage.Literals.FEATURE_ACCESS__NAME);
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
                Global.tempLog(LOG, "literal problem module=" + literal.eResource().getURI() //$NON-NLS-1$
                    + " offset=" + offset + " length=" + length + " line=" + line); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                acceptor.addIssue(new BslDirectLocationIssue(message, new DirectLocation(offset, length, line, literal)));
                return;
            }
        }
        Global.tempLog(LOG, "literal problem fallback module=" + literal.eResource().getURI()); //$NON-NLS-1$
        acceptor.addIssue(message, literal);
    }

    private static Reference indexedReference(IndexAccess index, BslLiteralValues.Pass literalPass,
        DynamicFeatureAccessComputer computer, IBslPreferences preferences,
        Map<FormMemberCollection, Set<String>> declared, IProgressMonitor monitor)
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
            && context != null && !declared.get(collection).contains(normalize(name));
        if (unknown)
        {
            var environments = preferences.getLoadEnvs(index).intersect(context.environments());
            unknown = !environments.isEmpty() && !knownProperty(computer.getLastObject(index, environments, true), name);
        }
        if (literal != null && literal.eResource() != index.eResource())
            literal = null;
        Global.tempLog(LOG, "indexed module=" + index.eResource().getURI() + " collection=" + collection //$NON-NLS-1$ //$NON-NLS-2$
            + " key=" + key.eClass().getName() + " name=" + name + " unknown=" + unknown //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            + " hasLocalLiteral=" + (literal != null)); //$NON-NLS-1$
        return unknown ? new Reference(key, collection, name, literal) : null;
    }

    private static FormMemberCollection modifiedCollection(Invocation call, DynamicFeatureAccessComputer computer)
    {
        if (call.getMethodAccess() instanceof StaticFeatureAccess access
            && matches(access.getName(), "ИзменитьРеквизиты", "ChangeAttributes") //$NON-NLS-1$
            && access.getFeatureEntries().stream().noneMatch(entry ->
                entry.getFeature() instanceof com._1c.g5.v8.dt.bsl.model.Method))
            return FormMemberCollection.ATTRIBUTES;
        if (call.getMethodAccess() instanceof DynamicFeatureAccess access)
        {
            if (matches(access.getName(), "ИзменитьРеквизиты", "ChangeAttributes") && currentForm(access.getSource())) //$NON-NLS-1$
                return FormMemberCollection.ATTRIBUTES;
            if (matches(access.getName(), "Добавить", "Add") || matches(access.getName(), "Вставить", "Insert")) //$NON-NLS-1$ //$NON-NLS-2$
                return collection(access.getSource(), computer);
        }
        return null;
    }

    private static Map<FormMemberCollection, Set<String>> declaredMembers(Form form)
    {
        Map<FormMemberCollection, Set<String>> names = new EnumMap<>(FormMemberCollection.class);
        for (FormMemberCollection collection : FormMemberCollection.values())
            names.put(collection, new HashSet<>());
        Set<Form> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Form current = form; current != null && !current.eIsProxy() && visited.add(current);
            current = current.getBaseForm())
        {
            addItems(current, names.get(FormMemberCollection.ELEMENTS));
            for (var command : current.getFormCommands())
                names.get(FormMemberCollection.COMMANDS).add(normalize(command.getName()));
            for (FormAttribute attribute : current.getAttributes())
                names.get(FormMemberCollection.ATTRIBUTES).add(normalize(attribute.getName()));
        }
        return names;
    }

    private static void addItems(FormItemContainer container, Set<String> names)
    {
        for (var item : container.getItems())
        {
            names.add(normalize(item.getName()));
            if (item instanceof FormItemContainer nested)
                addItems(nested, names);
        }
    }

    private static boolean matches(String name, String russian, String english)
    {
        return name != null && (name.equalsIgnoreCase(russian) || name.equalsIgnoreCase(english));
    }

    private static String normalize(String name)
    {
        return name == null ? "" : name.toLowerCase(Locale.ROOT); //$NON-NLS-1$
    }

}
