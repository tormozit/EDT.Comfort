package tormozit;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.EventSubscription;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.metadata.mdclass.ScheduledJob;
import com._1c.g5.v8.dt.refactoring.core.CleanReferenceProblem;
import com._1c.g5.v8.dt.refactoring.core.IDeleteRefactoringContributor;
import com._1c.g5.v8.dt.refactoring.core.RefactoringOperationDescriptor;
import com._1c.g5.v8.dt.refactoring.core.RefactoringSettings;
import com._1c.g5.v8.dt.refactoring.core.RefactoringStatus;

/** Добавляет в мастер удаления ссылки на методы общего модуля из свойств метаданных. */
public final class CommonModuleDeleteContributor implements IDeleteRefactoringContributor
{
    @Override
    public RefactoringOperationDescriptor createParticipatingOperation(EObject object,
        RefactoringSettings settings, RefactoringStatus status)
    {
        if (!(object instanceof CommonModule module) || !(object instanceof IBmObject target))
            return null;

        Configuration configuration = findConfiguration(target.bmGetUri());
        if (configuration == null)
            return null;

        // «Имя метода» и «Обработчик» хранят строку CommonModule.ИмяМодуля.ИмяМетода.
        // Эти свойства не попадают в индекс ссылок BM, который использует мастер удаления.
        String moduleName = module.getName();
        for (ScheduledJob job : configuration.getScheduledJobs())
            addProblem(target, moduleName, job, MdClassPackage.Literals.SCHEDULED_JOB__METHOD_NAME,
                job.getMethodName(), status);
        for (EventSubscription subscription : configuration.getEventSubscriptions())
            addProblem(target, moduleName, subscription, MdClassPackage.Literals.EVENT_SUBSCRIPTION__HANDLER,
                subscription.getHandler(), status);
        return null;
    }

    @Override
    public RefactoringOperationDescriptor createCleanReferenceOperation(IBmObject target, IBmObject owner,
        EStructuralFeature feature, RefactoringSettings settings, RefactoringStatus status)
    {
        return null;
    }

    private static Configuration findConfiguration(URI targetUri)
    {
        if (targetUri == null || targetUri.authority() == null)
            return null;

        IV8ProjectManager manager = Global.getOsgiService(IV8ProjectManager.class);
        if (manager == null)
            return null;

        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(targetUri.authority());
        return manager.getProject(project) instanceof IConfigurationAware aware ? aware.getConfiguration() : null;
    }

    private static void addProblem(IBmObject target, String moduleName, EObject owner, EStructuralFeature feature,
        String value, RefactoringStatus status)
    {
        String[] parts = value == null ? null : value.split("\\.", -1); //$NON-NLS-1$
        boolean matches = parts != null && parts.length == 3 && "CommonModule".equalsIgnoreCase(parts[0]) //$NON-NLS-1$
            && parts[1].equalsIgnoreCase(moduleName) && !parts[2].isEmpty();
        if (matches && owner instanceof IBmObject bm)
            status.addProblem(new CleanReferenceProblem(target, bm, feature));
    }
}
