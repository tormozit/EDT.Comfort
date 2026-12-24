package tormozit.checks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com.e1c.g5.v8.dt.check.CheckComplexity;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.components.BasicCheck;
import com.e1c.g5.v8.dt.check.settings.IssueSeverity;
import com.e1c.g5.v8.dt.check.settings.IssueType;

import tormozit.BslNumericIndexTypes;
import tormozit.BslStructureInsertCommentTypes;
import tormozit.BslUndefinedOrigin;
import tormozit.ComfortCheckIds;
import tormozit.MdTypeMapping;

/**
 * Условие «НедопустимыйИндекс» из ИР, задача #892. Реестр 8.3.27 взят из выгрузки ИР;
 * для типов, появившихся с 8.5, применяется указанная в задаче формула по русскому HTML.
 * Общий Type.isIndexAccessible() не различает числовой индекс и ключ свойства.
 */
public final class BslNumericIndexCheck extends BasicCheck<Object>
{
    @Override
    public String getCheckId()
    {
        return ComfortCheckIds.BSL_NUMERIC_INDEX;
    }

    @Override
    protected void configureCheck(CheckConfigurer configurer)
    {
        configurer.title("Обращение по числовому индексу")
            .description("Обращение по числовому индексу к значению, типы которого не разрешают такой доступ. "
                + "Проверка срабатывает, когда среди типов индекса есть Число и нет Строка. "
                + "Соответствия и недостаточно определённые типы не ограничивают доступ.")
            .complexity(CheckComplexity.NORMAL).severity(IssueSeverity.MAJOR).issueType(IssueType.WARNING)
            .module().checkedObjectType(BslPackage.Literals.MODULE);
    }

    @Override
    protected void check(Object object, ResultAcceptor acceptor, ICheckParameters parameters,
        IProgressMonitor monitor)
    {
        if (!(object instanceof Module module) || !(module.eResource() instanceof XtextResource resource))
            return;
        IBslPreferences preferences = resource.getResourceServiceProvider().get(IBslPreferences.class);
        TreeIterator<EObject> all = tormozit.BslXtextDocumentHook.validationContents(module);
        while (all.hasNext() && !monitor.isCanceled())
        {
            if (!(all.next() instanceof IndexAccess access) || access.getSource() == null || access.getIndex() == null)
                continue;
            Environmental owner = EcoreUtil2.getContainerOfType(access, Environmental.class);
            if (owner == null)
                continue;
            Environments envs = preferences.getLoadEnvs(access).intersect(owner.environments());
            Environments invalid = Environments.EMPTY;
            List<TypeItem> invalidTypes = new ArrayList<>();
            for (Environment environment : envs.toArray())
            {
                List<TypeItem> unsupported = unsupportedTypes(access, new Environments(environment), monitor);
                if (!unsupported.isEmpty())
                {
                    invalid = invalid.add(environment);
                    invalidTypes.addAll(unsupported);
                }
            }
            if (!invalid.isEmpty())
            {
                String typeName = MdTypeMapping.diagnosticTypeName(invalidTypes);
                StringBuilder message = new StringBuilder("Обращение по числовому индексу не поддерживается ");
                if (typeName == null)
                    message.append("типами значения");
                else
                    message.append("типом '").append(typeName).append('\'');
                message.append(". ["); //$NON-NLS-1$
                for (Environment environment : invalid.toArray())
                {
                    if (message.charAt(message.length() - 1) != '[')
                        message.append(", "); //$NON-NLS-1$
                    message.append(McoreUtil.getEnvironmentText(environment));
                }
                acceptor.addIssue(message.append(']').toString(), access, BslPackage.Literals.INDEX_ACCESS__INDEX);
            }
        }
    }

    private static List<TypeItem> unsupportedTypes(IndexAccess access, Environments envs, IProgressMonitor monitor)
    {
        Expression source = access.getSource();
        List<TypeItem> parents = BslStructureInsertCommentTypes.expressionTypes(source, envs, monitor::isCanceled);
        List<TypeItem> unsupported = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        for (TypeItem item : parents)
        {
            EObject resolved = EcoreUtil.resolve(item, access);
            if (!(resolved instanceof Type type) || type.eIsProxy() || type.getNameRu() == null)
                continue;
            String category = McoreUtil.getTypeCategoryRu(type);
            String name = McoreUtil.getTypeName(type);
            if ("Arbitrary".equals(name) || category.endsWith("Соответствие") || !visited.add(category)) //$NON-NLS-1$
                continue;
            if ("Undefined".equals(name) && !BslUndefinedOrigin.isKnownValue(source)) //$NON-NLS-1$
                continue;
            Boolean current = BslNumericIndexTypes.allows(type, access.eResource());
            if (Boolean.TRUE.equals(current))
                return List.of();
            if (Boolean.FALSE.equals(current))
                unsupported.add(type);
        }
        if (unsupported.isEmpty())
            return unsupported;
        List<TypeItem> indexTypes = BslStructureInsertCommentTypes.expressionTypes(access.getIndex(), envs, monitor::isCanceled);
        boolean number = false;
        boolean string = false;
        for (TypeItem item : indexTypes)
        {
            EObject resolved = EcoreUtil.resolve(item, access);
            if (resolved instanceof TypeItem type && !type.eIsProxy())
            {
                number |= "Number".equals(McoreUtil.getTypeName(type)); //$NON-NLS-1$
                string |= "String".equals(McoreUtil.getTypeName(type)); //$NON-NLS-1$
            }
        }
        return number && !string ? unsupported : List.of();
    }

}
