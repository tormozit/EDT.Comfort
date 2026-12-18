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
                + "<br><br>Динамически замещает штатную проверку bsl-legacy-check-string-literal.")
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
        long started = System.nanoTime();
        long analysisNanos = 0L;
        long stockNanos = 0L;
        long reportNanos = 0L;
        long maxAnalysisNanos = 0L;
        int maxAnalysisOffset = -1;
        int nodes = 0;
        int literals = 0;
        int issues = 0;
        try (var analysis = BslLiteralValues.validationPass(module,
            () -> monitor.isCanceled() || !TypeUtil.isStringLiteralContentTypesEnabled()))
        {
            TreeIterator<EObject> all = tormozit.BslXtextDocumentHook.validationContents(module);
            while (all.hasNext() && !monitor.isCanceled() && TypeUtil.isStringLiteralContentTypesEnabled())
            {
                EObject next = all.next();
                nodes++;
                if (!(next instanceof StringLiteral literal))
                    continue;
                literals++;
                long stage = System.nanoTime();
                var parts = BslLiteralValues.unknownLiteralParts(literal,
                    () -> monitor.isCanceled() || !TypeUtil.isStringLiteralContentTypesEnabled(), analysis.pass());
                long analysisElapsed = System.nanoTime() - stage;
                analysisNanos += analysisElapsed;
                if (analysisElapsed > maxAnalysisNanos)
                {
                    maxAnalysisNanos = analysisElapsed;
                    var node = NodeModelUtils.getNode(literal);
                    maxAnalysisOffset = node == null ? -1 : node.getOffset();
                }
                stage = System.nanoTime();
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
                    issues++;
                }
                reportNanos += System.nanoTime() - stage;
                stage = System.nanoTime();
                var stock = BslLiteralValues.stockOutsideMessages(literal);
                stockNanos += System.nanoTime() - stage;
                stage = System.nanoTime();
                for (String message : stock)
                {
                    acceptor.addIssue(message, literal);
                    issues++;
                }
                reportNanos += System.nanoTime() - stage;
            }
            analysis.complete();
        }
        finally
        {
            long total = System.nanoTime() - started;
            Global.tempLog("bsl-literal-timing", "check module=" + resource.getURI() //$NON-NLS-1$ //$NON-NLS-2$
                + " thread=" + Thread.currentThread().getName() + " nodes=" + nodes + " literals=" + literals //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " issues=" + issues + " canceled=" + monitor.isCanceled() + " totalUs=" + total / 1_000L //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " analysisUs=" + analysisNanos / 1_000L + " stockUs=" + stockNanos / 1_000L //$NON-NLS-1$ //$NON-NLS-2$
                + " maxAnalysisUs=" + maxAnalysisNanos / 1_000L + " maxAnalysisOffset=" + maxAnalysisOffset //$NON-NLS-1$ //$NON-NLS-2$
                + " reportUs=" + reportNanos / 1_000L //$NON-NLS-1$
                + " traversalAndSetupUs=" + (total - analysisNanos - stockNanos - reportNanos) / 1_000L); //$NON-NLS-1$
        }
    }

}
