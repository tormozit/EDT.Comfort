package tormozit.checks;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.stringliteral.contenttypes.TypeUtil;
import com.e1c.g5.v8.dt.check.BslDirectLocationIssue;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.DirectLocation;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslFormDynamicNames;
import tormozit.BslLiteralValues;
import tormozit.ComfortCheckIds;
import tormozit.Global;

/**
 * ПроверитьВыраженияУровня из ирКлсПолеТекстаПрограммы; список и полнота — общий анализатор.
 * Замещает bsl-legacy-check-string-literal; правила имён форм — по бандлу com._1c.g5.v8.dt.bsl.ui
 * 22.0.0.v202605050943 (DefaultFormsNameProvider, StringLiteralProposalProviderGetOrOpenForm).
 */
public final class BslUnknownLiteralCheck extends BasicCheck<Object>
{
    // Временный контрольный замер CPU: отключён весь анализ этой проверки.
    private static final boolean TEMPORARILY_DISABLED_FOR_CPU_COMPARISON = false;

    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_UNKNOWN_LITERAL;
    }

    @Override
    protected void configureCheck(CheckConfigurer configurer)
    {
        configurer.title("Неизвестный литерал (тяжелая)")
            .description("Проверяет литералы по полным спискам значений из кода и модели: колонки, ключи, "
                + "реквизиты, параметры форм и расширений. Неполные списки не проверяет."
                + "<br><br>Требует параметр «Включить расчет типов контента для строковых литералов» "
                + "(<a href=\"#\" onclick=\"comfortOpenBslPreferences();return false;\">"
                + "Параметры → V8 → Встроенный язык</a>). Анализ вызываемых методов может заметно "
                + "нагружать процессор при массовой проверке."
                + "<br><br>Проверяет также литералы вне вызовов, списки через запятую, пути через "
                + "точку и имена колонок во всех методах таблицы и дерева значений; полные имена форм в ОткрытьФорму, ПолучитьФорму и "
                + "ОткрытьФормуМодально. Колонки и ключи неизвестного состава не проверяет."
                + "<br><br>Динамически замещает штатную проверку "
                + ComfortCheckIds.builtinCheckLink("bsl-legacy-check-string-literal") + ".") //$NON-NLS-1$ //$NON-NLS-2$
            .complexity(CheckComplexity.NORMAL).severity(IssueSeverity.MINOR).issueType(IssueType.WARNING)
            .parameter(OpenModulesOnly.PARAMETER, Boolean.class, "true", OpenModulesOnly.TITLE) //$NON-NLS-1$
            .module().checkedObjectType(BslPackage.Literals.MODULE);
    }

    @Override
    protected void check(Object object, ResultAcceptor acceptor, ICheckParameters parameters,
        IProgressMonitor monitor)
    {
        if (TEMPORARILY_DISABLED_FOR_CPU_COMPARISON || !TypeUtil.isStringLiteralContentTypesEnabled())
            return;
        if (!(object instanceof Module module) || !(module.eResource() instanceof XtextResource resource)
            || monitor.isCanceled())
            return;
        if (OpenModulesOnly.skip(module, parameters))
            return;
        var parseResult = resource.getParseResult();
        var root = parseResult != null ? parseResult.getRootNode() : null;
        boolean formMemberCheckSuppressed = BslFormDynamicNames.isFormMemberCheckSuppressed(module, root, monitor::isCanceled);
        if (monitor.isCanceled())
            return;
        try (var analysis = BslLiteralValues.validationPass(module,
            () -> monitor.isCanceled() || !TypeUtil.isStringLiteralContentTypesEnabled()))
        {
            TreeIterator<EObject> all = tormozit.BslXtextDocumentHook.validationContents(module);
            while (all.hasNext() && !monitor.isCanceled() && TypeUtil.isStringLiteralContentTypesEnabled())
            {
                EObject next = all.next();
                if (!(next instanceof StringLiteral literal))
                    continue;
                var parts = BslLiteralValues.unknownLiteralParts(literal,
                    () -> monitor.isCanceled() || !TypeUtil.isStringLiteralContentTypesEnabled(), analysis.pass());
                if (formMemberCheckSuppressed && !parts.isEmpty())
                {
                    Global.tempLog("bsl-form-suppressions", "literal module=" + resource.getURI() //$NON-NLS-1$ //$NON-NLS-2$
                        + " candidates=" + parts.stream().map(part -> part.offset() + "=" + part.formCollection()).toList() //$NON-NLS-1$ //$NON-NLS-2$
                        + " suppressed=" + ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER); //$NON-NLS-1$
                    parts = parts.stream()
                        .filter(part -> part.formCollection() == null)
                        .toList();
                }
                if (!parts.isEmpty())
                {
                    var part = parts.get(0);
                    var names = parts.stream().map(unknown -> "«" + unknown.value() + "»").distinct().toList();
                    String message = names.size() == 1
                        ? "Литерал " + names.get(0) + " отсутствует в списке допустимых значений"
                        : "Литералы " + String.join(", ", names) + " отсутствуют в списке допустимых значений";
                    if (root == null || part.offset() < 0)
                        acceptor.addIssue(message, literal);
                    else
                    {
                        int line = NodeModelUtils.getLineAndColumn(root, part.offset()).getLine();
                        var location = new DirectLocation(part.offset(), part.length(), line, literal);
                        acceptor.addIssue(new BslDirectLocationIssue(message, location));
                    }
                }
                var stock = BslLiteralValues.stockOutsideMessages(literal);
                for (String message : stock)
                {
                    acceptor.addIssue(message, literal);
                }
            }
            analysis.complete();
        }
    }

}
