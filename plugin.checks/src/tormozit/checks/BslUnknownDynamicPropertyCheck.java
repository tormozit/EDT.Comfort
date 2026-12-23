package tormozit.checks;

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
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.validation.IMessages;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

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
        var services = resource.getResourceServiceProvider();
        if (services == null)
            return;
        IBslPreferences preferences = services.get(IBslPreferences.class);
        TypesComputer types = services.get(TypesComputer.class);
        DynamicFeatureAccessComputer members = services.get(DynamicFeatureAccessComputer.class);
        if (preferences == null || types == null || members == null)
            return;

        var contents = BslXtextDocumentHook.validationContents(module);
        while (contents.hasNext() && !monitor.isCanceled())
        {
            if (!(contents.next() instanceof DynamicFeatureAccess access) || access.getSource() == null
                || access.getName() == null || access.getName().isBlank()
                || access.eContainer() instanceof Invocation call && call.getMethodAccess() == access
                || hasResolvedProperty(access, access.getFeatureEntries()))
                continue;
            Environmental scope = EcoreUtil2.getContainerOfType(access, Environmental.class);
            if (scope == null)
                continue;
            Environments environments = preferences.getLoadEnvs(access).intersect(scope.environments());
            if (environments.isEmpty())
                continue;
            var receivers = types.computeTypes(access.getSource(), environments);
            String message = DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(access,
                IMessages.INSTANCE.unknown_feature_for_left_part_of_expression(), environments,
                receivers == null ? List.of() : receivers);
            if (message != null && !hasResolvedProperty(access, members.getLastObject(access, environments, true)))
            {
                var suffix = new StringBuilder(" ["); //$NON-NLS-1$
                for (Environment environment : environments.toArray())
                {
                    if (suffix.length() > 2)
                        suffix.append(", "); //$NON-NLS-1$
                    suffix.append(McoreUtil.getEnvironmentText(environment));
                }
                acceptor.addIssue(message + suffix.append(']'), access, BslPackage.Literals.FEATURE_ACCESS__NAME);
            }
        }
    }

    private static boolean hasResolvedProperty(DynamicFeatureAccess access, List<FeatureEntry> entries)
    {
        for (FeatureEntry entry : entries)
            if (entry.getFeature() instanceof Property property && !property.eIsProxy()
                && !(property instanceof DerivedProperty derived && derived.getSource() == null
                    && derived.eContainer() == null)
                && (access.getName().equalsIgnoreCase(property.getName()) || access.getName().equalsIgnoreCase(property.getNameRu())))
                return true;
        return false;
    }
}
