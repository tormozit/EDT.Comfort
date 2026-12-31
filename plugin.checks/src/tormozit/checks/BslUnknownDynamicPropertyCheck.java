package tormozit.checks;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslStructureInsertCommentTypes;
import tormozit.BslXtextDocumentHook;
import tormozit.ComfortCheckIds;
import tormozit.DynamicFeatureAccessComputerHook;

public final class BslUnknownDynamicPropertyCheck extends BasicCheck<Object>
{
    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_UNKNOWN_DYNAMIC_PROPERTY;
    }

    @Override
    protected void configureCheck(CheckConfigurer builder)
    {
        builder.title("Неизвестное динамическое свойство") //$NON-NLS-1$
            .description("Проверяет свойства, состав которых формируется во время выполнения, включая ключи структуры и колонки таблицы." //$NON-NLS-1$
                + " Замечание выдаётся при подтверждённой полноте состава свойств получателя." //$NON-NLS-1$
                + " Реквизиты, элементы и команды формы проверяет «<a href=\"#\" onclick=\"comfortOpenReplacementCheck('" //$NON-NLS-1$
                + ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER + "');return false;\">" //$NON-NLS-1$
                + BslUnknownFormMemberCheck.TITLE + "</a>».") //$NON-NLS-1$
            .complexity(CheckComplexity.NORMAL)
            .severity(IssueSeverity.MAJOR)
            .issueType(IssueType.WARNING)
            .module()
            .checkedObjectType(BslPackage.Literals.MODULE);
    }

    @Override
    protected void check(Object object, ResultAcceptor acceptor, ICheckParameters parameters, IProgressMonitor monitor)
    {
        if (!(object instanceof Module module) || !(module.eResource() instanceof XtextResource resource))
            return;
        List<Problem> problems = BslStructureInsertCommentTypes.withStructureSyntaxCheckPass(resource,
            monitor::isCanceled, () -> checkModule(module, resource, monitor));
        if (problems != null && !monitor.isCanceled())
            for (Problem problem : problems)
                acceptor.addIssue(problem.message(), problem.access(), BslPackage.Literals.FEATURE_ACCESS__NAME);
    }

    private record Problem(DynamicFeatureAccess access, String message) {}

    private static List<Problem> checkModule(Module module, XtextResource resource,
        IProgressMonitor monitor)
    {
        var services = resource.getResourceServiceProvider();
        if (services == null)
            return null;
        IBslPreferences preferences = services.get(IBslPreferences.class);
        DynamicFeatureAccessComputer members = services.get(DynamicFeatureAccessComputer.class);
        if (preferences == null || members == null)
            return null;

        List<Problem> problems = new ArrayList<>();
        var editedColumns = DynamicFeatureAccessComputerHook.editedColumnDocumentation(resource);
        var contents = BslXtextDocumentHook.validationContents(module);
        while (contents.hasNext() && !monitor.isCanceled())
        {
            if (!(contents.next() instanceof DynamicFeatureAccess access) || access.getSource() == null
                || access.getName() == null || access.getName().isBlank()
                || access.eContainer() instanceof Invocation call && call.getMethodAccess() == access)
                continue;
            if (hasResolvedProperty(access, access.getFeatureEntries(), editedColumns))
                continue;
            Environmental scope = EcoreUtil2.getContainerOfType(access, Environmental.class);
            Environments environments = scope == null ? null : preferences.getLoadEnvs(access).intersect(scope.environments());
            if (environments == null || environments.isEmpty())
                continue;
            List<TypeItem> receivers = BslStructureInsertCommentTypes.expressionTypes(access.getSource(), environments,
                monitor::isCanceled);
            String message = DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(access, environments,
                receivers == null ? List.of() : receivers);
            if (message == null || hasResolvedProperty(access, members.getLastObject(access, environments, true),
                property -> DynamicFeatureAccessComputerHook.confirmedObsoleteColumn(access, property)))
                continue;
            problems.add(new Problem(access, message));
        }
        return problems;
    }

    private static boolean hasResolvedProperty(DynamicFeatureAccess access, List<FeatureEntry> entries,
        java.util.function.Predicate<Property> needsRecheck)
    {
        for (FeatureEntry entry : entries)
            if (entry.getFeature() instanceof Property property && !property.eIsProxy()
                && !(property instanceof DerivedProperty derived && derived.getSource() == null
                    && derived.eContainer() == null)
                && (access.getName().equalsIgnoreCase(property.getName()) || access.getName().equalsIgnoreCase(property.getNameRu()))
                && !needsRecheck.test(property))
                return true;
        return false;
    }
}
