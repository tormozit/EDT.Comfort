package tormozit;

import org.eclipse.emf.ecore.EObject;

import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.PreprocessorConditional;
import com._1c.g5.v8.dt.bsl.model.util.BslUtil;
import com._1c.g5.v8.dt.mcore.util.Environments;

/** Фильтр методов для {@code BslScopeProvider} (#2500). */
public final class BslMethodScope
{
    private static final String[] CLIENT_SERVER_NO_CONTEXT =
        { "AtClientAtServerNoContext", "НаКлиентеНаСервереБезКонтекста" }; //$NON-NLS-1$ //$NON-NLS-2$

    private BslMethodScope()
    {
    }

    /** Вызывается из фильтра {@code ModuleMethodsScope} после штатных предикатов EDT. */
    public static boolean isVisibleInClientCompilation(Environments environments, Object candidate)
    {
        if (!(candidate instanceof Method method) || environments == null
            || !environments.containsAny(Environments.ALL_CLIENTS) || environments.containsAny(Environments.ALL_SERVERS)
            || !BslUtil.hasEffectivePragma(method, CLIENT_SERVER_NO_CONTEXT))
            return true;

        Environments visible = environments;
        boolean conditional = false;
        EObject parent = method.eContainer();
        for (; parent != null && !(parent instanceof Module); parent = parent.eContainer())
        {
            if (parent instanceof PreprocessorConditional branch && branch.getEnvironments() != null)
            {
                conditional = true;
                visible = visible.intersect(branch.getEnvironments());
            }
        }
        if (!conditional || !(parent instanceof Module module) || module.getModuleType() != ModuleType.FORM_MODULE)
            return true;

        return !visible.isEmpty();
    }
}
