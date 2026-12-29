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
import tormozit.Global;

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
        long started = System.nanoTime();
        var timings = new Timings();
        boolean complete = false;
        try
        {
            List<Problem> problems = BslStructureInsertCommentTypes.withStructureSyntaxCheckPass(resource,
                monitor::isCanceled, () -> checkModule(module, resource, monitor, timings));
            complete = problems != null && !monitor.isCanceled();
            if (complete)
                for (Problem problem : problems)
                    acceptor.addIssue(problem.message(), problem.access(), BslPackage.Literals.FEATURE_ACCESS__NAME);
        }
        finally
        {
            Global.tempLog("bsl-unknown-dynamic-property-performance", "module=" + resource.getURI()
                + " complete=" + (complete && !monitor.isCanceled()) + " totalUs=" + (System.nanoTime() - started) / 1_000
                + " accesses=" + timings.accesses + " known=" + timings.known
                + " recheckedKnown=" + timings.recheckedKnown
                + " environmentUs=" + timings.environmentNanos / 1_000 + " environmentCalls=" + timings.environmentCalls
                + " receiverUs=" + timings.receiverNanos / 1_000 + " receiverCalls=" + timings.receiverCalls
                + " diagnosticUs=" + timings.diagnosticNanos / 1_000 + " candidates=" + timings.candidates
                + " lastObjectUs=" + timings.lastObjectNanos / 1_000 + " issues=" + timings.issues);
        }
    }

    private record Problem(DynamicFeatureAccess access, String message) {}

    private static List<Problem> checkModule(Module module, XtextResource resource,
        IProgressMonitor monitor, Timings timings)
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
        java.util.function.Predicate<Property> recheckKnown = property -> {
            if (!editedColumns.test(property))
                return false;
            timings.recheckedKnown++;
            return true;
        };
        var contents = BslXtextDocumentHook.validationContents(module);
        while (contents.hasNext() && !monitor.isCanceled())
        {
            if (!(contents.next() instanceof DynamicFeatureAccess access) || access.getSource() == null
                || access.getName() == null || access.getName().isBlank()
                || access.eContainer() instanceof Invocation call && call.getMethodAccess() == access)
                continue;
            timings.accesses++;
            if (hasResolvedProperty(access, access.getFeatureEntries(), recheckKnown))
            {
                timings.known++;
                continue;
            }
            long phaseStarted = System.nanoTime();
            timings.environmentCalls++;
            Environments environments;
            try
            {
                Environmental scope = EcoreUtil2.getContainerOfType(access, Environmental.class);
                environments = scope == null ? null : preferences.getLoadEnvs(access).intersect(scope.environments());
            }
            finally
            {
                timings.environmentNanos += System.nanoTime() - phaseStarted;
            }
            if (environments == null || environments.isEmpty())
                continue;
            phaseStarted = System.nanoTime();
            timings.receiverCalls++;
            List<TypeItem> receivers;
            try
            {
                receivers = BslStructureInsertCommentTypes.expressionTypes(access.getSource(), environments, monitor::isCanceled);
            }
            finally
            {
                timings.receiverNanos += System.nanoTime() - phaseStarted;
            }
            phaseStarted = System.nanoTime();
            String message;
            try
            {
                message = DynamicFeatureAccessComputerHook.unknownDynamicPropertyDiagnostic(access, environments,
                    receivers == null ? List.of() : receivers);
            }
            finally
            {
                timings.diagnosticNanos += System.nanoTime() - phaseStarted;
            }
            if (message == null)
                continue;
            timings.candidates++;
            phaseStarted = System.nanoTime();
            try
            {
                if (hasResolvedProperty(access, members.getLastObject(access, environments, true),
                    property -> DynamicFeatureAccessComputerHook.confirmedObsoleteColumn(access, property)))
                    continue;
            }
            finally
            {
                timings.lastObjectNanos += System.nanoTime() - phaseStarted;
            }
            problems.add(new Problem(access, message));
        }
        timings.issues = problems.size();
        return problems;
    }

    private static final class Timings
    {
        private int accesses;
        private int known;
        private int recheckedKnown;
        private int environmentCalls;
        private long environmentNanos;
        private int receiverCalls;
        private long receiverNanos;
        private long diagnosticNanos;
        private int candidates;
        private long lastObjectNanos;
        private int issues;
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
