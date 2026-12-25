package tormozit.checks;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.validation.IMessages;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslUndefinedOrigin;
import tormozit.BslStructureInsertCommentTypes;
import tormozit.ComfortCheckIds;
import tormozit.MdTypeMapping;

/**
 * Копия {@code BslJavaValidator.checkForEachStatetementCollection} из бандла
 * {@code com._1c.g5.v8.dt.bsl 28.0.1.v202605050943} (в {@code 28.0.1.v202607090722} метод тот же).
 * Штатная считает {@code Неопределено} среди типов выражения неизвестным типом и молчит. Но в методах
 * и свойствах платформы оно указывается только как конечное значение, которое обойти нельзя;
 * неизвестным (предварительным) оно бывает только в методах модулей. Поэтому здесь {@code Неопределено}
 * считается неизвестным, лишь если хоть одно происхождение выражения — не платформа.
 */
public final class BslForEachCollectionCheck extends BasicCheck<Object>
{
    /** Типы, которые штатная проверка тоже пропускает: произвольный и наборы записей (в модели не перечисляемые). */
    private static final Set<String> COLLECTION_NAMES = Set.of("Arbitrary", //$NON-NLS-1$
        "InformationRegisterRecordSet", "AccumulationRegisterRecordSet", //$NON-NLS-1$ //$NON-NLS-2$
        "CalculationRegisterRecordSet", "AccountingRegisterRecordSet"); //$NON-NLS-1$ //$NON-NLS-2$

    private static final String REPLACEMENT_NOTE = "<br><br>Динамически замещает штатную проверку "
        + ComfortCheckIds.builtinCheckLink("bsl-legacy-check-for-each-statetement-collection") + "."; //$NON-NLS-1$ //$NON-NLS-2$

    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_FOR_EACH_COLLECTION;
    }

    @Override
    protected void configureCheck(CheckConfigurer configurer)
    {
        configurer.title("Обход «Для каждого» не коллекции")
            .description("Выражение после «Из» в операторе «Для каждого» не является коллекцией. "
                + "Неопределено из методов и свойств платформы считается значением, а не неизвестным типом."
                + REPLACEMENT_NOTE)
            .complexity(CheckComplexity.NORMAL).severity(IssueSeverity.MINOR).issueType(IssueType.WARNING)
            .module().checkedObjectType(BslPackage.Literals.MODULE);
    }

    @Override
    protected void check(Object object, ResultAcceptor acceptor, ICheckParameters parameters,
        IProgressMonitor monitor)
    {
        if (!(object instanceof Module module) || !(module.eResource() instanceof XtextResource))
            return;
        TreeIterator<EObject> all = tormozit.BslXtextDocumentHook.validationContents(module);
        while (all.hasNext() && !monitor.isCanceled())
        {
            if (all.next() instanceof ForEachStatement loop && loop.getCollection() != null)
            {
                String message = collectionIssue(loop, monitor);
                if (message != null)
                    acceptor.addIssue(message, loop.getCollection());
            }
        }
    }

    private static String collectionIssue(ForEachStatement loop, IProgressMonitor monitor)
    {
        Expression collection = loop.getCollection();
        Environmental environmental = EcoreUtil2.getContainerOfType(loop, Environmental.class);
        Environments environments = environmental == null ? null : environmental.environments();
        List<TypeItem> light = BslStructureInsertCommentTypes.expressionTypes(collection, environments, monitor::isCanceled, true);
        for (TypeItem item : light)
        {
            TypeItem resolved = (TypeItem)EcoreUtil.resolve(item, loop);
            String name = McoreUtil.getTypeName(resolved);
            if (!"Arbitrary".equals(name) && acceptsCollection(resolved, name))
                return null;
        }
        List<TypeItem> computed = BslStructureInsertCommentTypes.expressionTypes(collection, environments, monitor::isCanceled);
        if (computed.isEmpty())
            return null;
        List<TypeItem> candidates = new ArrayList<>(computed.size());
        for (TypeItem item : computed)
        {
            TypeItem resolved = (TypeItem)EcoreUtil.resolve(item, loop);
            String name = McoreUtil.getTypeName(resolved);
            if (acceptsCollection(resolved, name))
                return null;
            if ("Undefined".equals(name) && !BslUndefinedOrigin.isKnownValue(collection)) //$NON-NLS-1$
                return null;
            candidates.add(resolved);
        }
        String typeName = MdTypeMapping.diagnosticTypeName(candidates);
        return typeName == null ? IMessages.INSTANCE.possible_expression_is_not_collection()
            : "Тип '" + typeName + "' не является коллекцией";
    }

    private static boolean acceptsCollection(TypeItem type, String name)
    {
        return type instanceof Type concrete && concrete.isIterable() || name != null && COLLECTION_NAMES.contains(name);
    }
}
