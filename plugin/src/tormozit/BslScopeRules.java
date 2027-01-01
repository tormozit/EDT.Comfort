package tormozit;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.scoping.IScope;

import com._1c.g5.v8.dt.bsl.model.Block;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.PreprocessorConditional;
import com._1c.g5.v8.dt.bsl.model.util.BslUtil;
import com._1c.g5.v8.dt.bsl.scoping.BslCachedScopeProvider;
import com._1c.g5.v8.dt.bsl.scoping.BslCachedScopeProvider.BslCachedScopeType;
import com._1c.g5.v8.dt.mcore.util.Environments;

/** Правила для вплетений в {@code BslScopeProvider}. */
public final class BslScopeRules
{
    private static final String[] CLIENT_SERVER_NO_CONTEXT =
        { "AtClientAtServerNoContext", "НаКлиентеНаСервереБезКонтекста" }; //$NON-NLS-1$ //$NON-NLS-2$

    private BslScopeRules()
    {
    }

    public static IScope getContextPropertiesScope(BslCachedScopeProvider cache, Block block,
        Environments environments, BslCachedScopeType type, boolean ignoreModuleItems)
    {
        IScope cached = cache.getScope(block, environments, type);
        if (cached instanceof ContextPropertiesScopes scopes)
            return ignoreModuleItems ? scopes.external() : scopes.regular();
        return ignoreModuleItems ? null : cached;
    }

    public static void cacheContextPropertiesScope(BslCachedScopeProvider cache, Block block,
        Environments environments, BslCachedScopeType type, IScope scope, boolean ignoreModuleItems)
    {
        // Оба варианта сбрасываются штатным clearScopes. Сборка одного не должна затереть другой.
        synchronized (cache)
        {
            IScope cached = cache.getScope(block, environments, type);
            IScope regular = cached instanceof ContextPropertiesScopes scopes ? scopes.regular() : cached;
            IScope external = cached instanceof ContextPropertiesScopes scopes ? scopes.external() : null;
            cache.addScope(block, environments, type, ignoreModuleItems
                ? new ContextPropertiesScopes(regular, scope) : new ContextPropertiesScopes(scope, external));
        }
        if (ignoreModuleItems && block.eResource() != null && block.eResource().getURI().toString()
            .endsWith("/DataProcessors/КонвертацияОбъектовИнформационныхБаз/ObjectModule.bsl"))
            Global.tempLog("bsl-external-variable-scope", "external scope cached module="
                + block.eResource().getURI() + " environments=" + environments);
    }

    private record ContextPropertiesScopes(IScope regular, IScope external) implements IScope
    {
        private IScope defaultScope()
        {
            return regular != null ? regular : external;
        }

        @Override
        public IEObjectDescription getSingleElement(QualifiedName name)
        {
            return defaultScope().getSingleElement(name);
        }

        @Override
        public Iterable<IEObjectDescription> getElements(QualifiedName name)
        {
            return defaultScope().getElements(name);
        }

        @Override
        public IEObjectDescription getSingleElement(EObject object)
        {
            return defaultScope().getSingleElement(object);
        }

        @Override
        public Iterable<IEObjectDescription> getElements(EObject object)
        {
            return defaultScope().getElements(object);
        }

        @Override
        public Iterable<IEObjectDescription> getAllElements()
        {
            return defaultScope().getAllElements();
        }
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
