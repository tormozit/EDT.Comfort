package tormozit;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.form.model.AbstractFormAttribute;
import com._1c.g5.v8.dt.form.model.FormPackage;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.refactoring.core.CleanReferenceProblem;
import com._1c.g5.v8.dt.refactoring.core.IDeleteRefactoringContributor;
import com._1c.g5.v8.dt.refactoring.core.RefactoringOperationDescriptor;
import com._1c.g5.v8.dt.refactoring.core.RefactoringSettings;
import com._1c.g5.v8.dt.refactoring.core.RefactoringStatus;

/** Добавляет ссылки из реквизитов форм в список проблем штатного мастера удаления EDT. */
public final class FormAttributeDeleteContributor implements IDeleteRefactoringContributor
{
    @Override
    public RefactoringOperationDescriptor createParticipatingOperation(EObject object,
        RefactoringSettings settings, RefactoringStatus status)
    {
        return null;
    }

    @Override
    public RefactoringOperationDescriptor createCleanReferenceOperation(IBmObject target, IBmObject owner,
        EStructuralFeature feature, RefactoringSettings settings, RefactoringStatus status)
    {
        EObject container = owner.eContainer();
        if (!(owner instanceof AbstractFormAttribute) && !(container instanceof AbstractFormAttribute))
            return null;

        // BM индексирует список типов на TypeDescription. Мастеру нужны сам реквизит и его свойство «Тип».
        EStructuralFeature containment = owner.eContainingFeature();
        boolean inValueType = feature == McorePackage.Literals.TYPE_DESCRIPTION__TYPES
            && containment == FormPackage.Literals.ABSTRACT_FORM_ATTRIBUTE__VALUE_TYPE;
        boolean direct = owner instanceof AbstractFormAttribute && target instanceof MdObject;
        if (inValueType && container instanceof IBmObject attribute)
            status.addProblem(new CleanReferenceProblem(target, attribute, containment));
        else if (direct)
            status.addProblem(new CleanReferenceProblem(target, owner, feature));
        return null;
    }
}
