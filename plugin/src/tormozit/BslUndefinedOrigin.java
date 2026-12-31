package tormozit;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.InternalEList;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslContextDefProperty;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.ExecuteStatement;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.ForStatement;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.UndefinedLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeStateWithSubStates;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;

import tormozit.early.BslSyntaxErrors;

/** Определяет, означает ли тип Undefined конкретное значение Неопределено. */
public final class BslUndefinedOrigin
{
    private BslUndefinedOrigin()
    {
    }

    /**
     * Все происхождения значения — платформа: литерал {@code Неопределено}, методы и свойства
     * платформы, а у переменной метода — правые части всех её присваиваний. Иначе (метод модуля,
     * параметр, переменная модуля, свойство из комментария) {@code Неопределено} может значить «что угодно».
     */
    public static boolean isKnownValue(Expression expression)
    {
        return isPlatformOnly(expression, new HashSet<>(), BslUndefinedOrigin::isPlatformFeature);
    }

    /** Проверка члена строки может сама разрешить метод, если EDT ещё не сохранила результат поиска. */
    static boolean isKnownColumnReceiverValue(Expression expression)
    {
        boolean known = isPlatformOnly(expression, new HashSet<>(), BslUndefinedOrigin::hasPlatformColumnReceiverSignature);
        var node = NodeModelUtils.getNode(expression);
        Global.tempLog("bsl-column-undefined-origin", "module=" + expression.eResource().getURI()
            + " offset=" + (node == null ? -1 : node.getOffset()) + " known=" + known);
        return known;
    }

    private static boolean isPlatformOnly(Expression expression, Set<EObject> visiting,
        Predicate<FeatureAccess> isPlatform)
    {
        if (expression == null || !visiting.add(expression))
            return false;
        if (expression instanceof UndefinedLiteral)
            return true;
        if (expression instanceof Invocation invocation)
            return isPlatform.test(invocation.getMethodAccess());
        if (expression instanceof DynamicFeatureAccess access)
            return isPlatform.test(access);
        if (!(expression instanceof StaticFeatureAccess access))
            return false;
        Variable variable = variable(access);
        if (variable == null)
            return isPlatform.test(access);
        Method method = variable instanceof FormalParam ? null
            : EcoreUtil2.getContainerOfType(variable, Method.class);
        if (method == null)
            return false;
        // Перепривязка аргумента меняет происхождение значения. Запись свойств объекта его сохраняет.
        for (Invocation invocation : EcoreUtil2.getAllContentsOfType(method, Invocation.class))
            for (int i = 0; i < invocation.getParams().size(); i++)
                if (invocation.getParams().get(i) instanceof StaticFeatureAccess argument
                    && refersTo(argument, variable) && mayReplaceArgumentValue(invocation, i))
                    return false;
        boolean assigned = false;
        for (SimpleStatement assignment : EcoreUtil2.getAllContentsOfType(method, SimpleStatement.class))
        {
            if (!(assignment.getLeft() instanceof StaticFeatureAccess left) || !refersTo(left, variable))
                continue;
            if (!isPlatformOnly(assignment.getRight(), visiting, isPlatform))
                return false;
            assigned = true;
        }
        return assigned;
    }

    /** Направление параметра берём из сигнатуры, включая передачу без Знач в BSL. */
    private static boolean mayReplaceArgumentValue(Invocation invocation, int index)
    {
        List<FeatureEntry> entries = featureEntries(invocation.getMethodAccess());
        if (!isOutputArgument(invocation, index, entries))
            return false;
        return entries.stream().anyMatch(entry -> {
            EObject feature = entry.getFeature();
            if (feature instanceof Method method && index < method.getFormalParams().size())
            {
                FormalParam formal = method.getFormalParams().get(index);
                return !formal.isByValue() && !keepsLocalParameterValue(invocation, method, formal);
            }
            if (feature instanceof com._1c.g5.v8.dt.mcore.Method method && isPlatformDeclaration(method)
                && method.getCode() == 2304 && "FillPropertyValues".equals(method.getName())) //$NON-NLS-1$
                return false;
            return isOutputArgument(invocation, index, List.of(entry));
        });
    }

    private static boolean keepsLocalParameterValue(Invocation invocation, Method method, FormalParam parameter)
    {
        if (!(method.eResource() instanceof XtextResource resource) || invocation.eResource() != resource
            || resource.getParseResult() == null || BslSyntaxErrors.hasErrors(resource.getParseResult()))
            return false;
        for (var nodes = method.eAllContents(); nodes.hasNext();)
        {
            BslNodeLookup.checkCanceled();
            EObject node = nodes.next();
            if (node instanceof ExecuteStatement || node instanceof Invocation call
                && call.getMethodAccess() instanceof StaticFeatureAccess target
                && ("Eval".equalsIgnoreCase(target.getName()) || "Вычислить".equalsIgnoreCase(target.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            if (!(node instanceof StaticFeatureAccess access) || !parameter.getName().equalsIgnoreCase(access.getName()))
                continue;
            EObject parent = access.eContainer();
            if (parent instanceof SimpleStatement assignment && assignment.getLeft() == access && assignment.getRight() != null
                || parent instanceof ForEachStatement loop && loop.getVariableAccess() == access
                || parent instanceof ForStatement loop && loop.getVariableAccess() == access
                || parent instanceof Invocation call && call.getParams().contains(access))
                return false;
        }
        return true;
    }

    static boolean isKnownInputArgument(Invocation invocation, int index)
    {
        List<FeatureEntry> entries = featureEntries(invocation.getMethodAccess());
        if (invocation.getMethodAccess() instanceof DynamicFeatureAccess member
            && ("Insert".equalsIgnoreCase(member.getName()) || "Вставить".equalsIgnoreCase(member.getName())) //$NON-NLS-1$ //$NON-NLS-2$
            && invocation.getParams().size() <= 2)
        {
            boolean mapInsert = entries.isEmpty() ? isReadyMapReceiver(member.getSource())
                : entries.stream().allMatch(entry -> isMapInsert(entry.getFeature()));
            if (mapInsert)
                return true;
        }
        return !entries.isEmpty() && entries.stream().allMatch(entry -> {
            EObject feature = entry.getFeature();
            return (feature instanceof Method || feature instanceof com._1c.g5.v8.dt.mcore.Method)
                && !feature.eIsProxy();
        }) && !isOutputArgument(invocation, index, entries);
    }

    /** У Map.Insert оба аргумента входные по документации платформы, хотя EDT ставит обоим out=true. */
    private static boolean isMapInsert(EObject feature)
    {
        return isPlatformDeclaration(feature) && feature instanceof com._1c.g5.v8.dt.mcore.Method method
            && "Insert".equals(method.getName()) && method.eContainer() instanceof ContextDef context //$NON-NLS-1$
            && context.eContainer() instanceof Type owner && "Map".equals(McoreUtil.getTypeName(owner)); //$NON-NLS-1$
    }

    /** Сигнатура может ещё отсутствовать в AST. Читаем готовые состояния получателя без расчёта типов. */
    private static boolean isReadyMapReceiver(Expression source)
    {
        if (!(source instanceof StaticFeatureAccess access))
            return false;
        Variable receiver = variable(access);
        if (receiver == null || access.getFeatureEntries().isEmpty()
            || access.getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() != receiver))
            return false;
        Method block = EcoreUtil2.getContainerOfType(access, Method.class);
        var node = NodeModelUtils.findActualNodeFor(access);
        var collector = receiver.getTypeStateProvider();
        if (block == null || node == null || collector == null
            || EcoreUtil2.getContainerOfType(receiver, Method.class) != block)
            return false;
        var environments = block.environments();
        Boolean light = mapReceiverState(collector.get(TypeSystemMode.LIGHT), environments, node.getOffset());
        Boolean normal = light == null
            ? mapReceiverState(collector.get(TypeSystemMode.NORMAL), environments, node.getOffset()) : null;
        return Boolean.TRUE.equals(light == null ? normal : light);
    }

    private static Boolean mapReceiverState(VariableTypeStateProvider provider, Environments environments, int offset)
    {
        if (provider == null)
            return null;
        List<Boolean> states = provider.getNearestByOffset(environments, offset).stream().flatMap(state -> {
            if (state instanceof VariableTreeTypeStateWithSubStates composite)
            {
                var substates = composite.getSubStates(environments);
                if (!substates.isEmpty())
                    return substates.stream().map(substate -> mapTypesOnly(substate.getTypes()));
            }
            return java.util.stream.Stream.of(mapTypesOnly(state.getTypes()));
        }).toList();
        if (states.contains(Boolean.FALSE))
            return false;
        return states.isEmpty() || states.contains(null) ? null : Boolean.TRUE;
    }

    private static Boolean mapTypesOnly(Iterable<TypeItem> types)
    {
        Iterable<TypeItem> ready = types instanceof InternalEList<TypeItem> raw ? raw.basicList() : types;
        Boolean found = null;
        for (TypeItem item : ready)
        {
            if (item.eIsProxy() || "Arbitrary".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                return null;
            if ("Undefined".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                continue;
            if (!(item instanceof Type type) || !"Map".equals(McoreUtil.getTypeName(type)) //$NON-NLS-1$
                || type.getContextDef() == null
                || type.getContextDef().getMethods().stream().noneMatch(BslUndefinedOrigin::isMapInsert))
                return false;
            found = true;
        }
        return found;
    }

    private static boolean isOutputArgument(Invocation invocation, int index, List<FeatureEntry> entries)
    {
        for (FeatureEntry entry : entries)
        {
            if (entry.getFeature() instanceof Method method)
            {
                if (index < method.getFormalParams().size() && !method.getFormalParams().get(index).isByValue())
                    return true;
            }
            else if (entry.getFeature() instanceof com._1c.g5.v8.dt.mcore.Method method)
                for (var set : method.getParamSet())
                {
                    int count = invocation.getParams().size();
                    if (count >= set.getMinParams() && (set.getMaxParams() == -1 || count <= set.getMaxParams())
                        && index < set.getParams().size() && set.getParams().get(index).isOut())
                        return true;
                }
        }
        return false;
    }

    private static Variable variable(StaticFeatureAccess access)
    {
        if (access.getImplicitVariable() != null)
            return access.getImplicitVariable();
        for (FeatureEntry entry : access.getFeatureEntries())
            if (entry.getFeature() instanceof Variable variable)
                return variable;
        return null;
    }

    private static boolean refersTo(StaticFeatureAccess access, Variable variable)
    {
        if (access.getImplicitVariable() == variable)
            return true;
        for (FeatureEntry entry : access.getFeatureEntries())
            if (entry.getFeature() == variable)
                return true;
        return false;
    }

    private static boolean hasPlatformColumnReceiverSignature(FeatureAccess access)
    {
        if (access == null)
            return false;
        List<FeatureEntry> entries = featureEntries(access);
        if (entries.isEmpty() && access instanceof DynamicFeatureAccess
            && access.eResource() instanceof XtextResource resource && resource.getResourceServiceProvider() != null)
        {
            var computer = resource.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class);
            if (computer != null)
                entries = DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(access, computer);
        }
        boolean allPlatform = !entries.isEmpty();
        for (FeatureEntry entry : entries)
        {
            EObject feature = entry.getFeature();
            boolean platform = isCopiedColumnFind(feature) || isPlatformDeclaration(feature)
                && !(feature instanceof BslContextDefMethod) && !(feature instanceof BslContextDefProperty);
            allPlatform &= platform;
        }
        return allPlatform;
    }

    /**
     * EDT уточняет тип строки в копии платформенного Find таблицы или коллекции строк дерева.
     * У метода в производном контексте может не быть собственного ресурса.
     */
    private static boolean isCopiedColumnFind(EObject feature)
    {
        return feature instanceof com._1c.g5.v8.dt.mcore.Method method
            && method.eClass() == McorePackage.Literals.METHOD && !method.eIsProxy()
            && "Find".equals(method.getName()) //$NON-NLS-1$
            && method.eContainer() instanceof ContextDef context && context.eContainer() instanceof Type owner
            && ("ValueTable".equals(McoreUtil.getTypeName(owner)) //$NON-NLS-1$
                || "ValueTreeRowCollection".equals(McoreUtil.getTypeName(owner))) //$NON-NLS-1$
            && method.getRetValType().stream().anyMatch(type -> "Undefined".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
    }

    private static boolean isPlatformFeature(FeatureAccess access)
    {
        List<FeatureEntry> entries = featureEntries(access);
        return !entries.isEmpty() && entries.stream().allMatch(entry -> isPlatformDeclaration(entry.getFeature()));
    }

    private static List<FeatureEntry> featureEntries(FeatureAccess access)
    {
        if (access instanceof StaticFeatureAccess staticAccess)
            return staticAccess.getFeatureEntries();
        if (access instanceof DynamicFeatureAccess dynamicAccess)
            return dynamicAccess.getFeatureEntries();
        return List.of();
    }

    /** Метод или свойство из модели платформы с ресурсом объявления. */
    private static boolean isPlatformDeclaration(EObject feature)
    {
        if (feature == null || feature.eIsProxy() || feature instanceof Method || feature instanceof Variable
            || !(feature instanceof com._1c.g5.v8.dt.mcore.Method) && !(feature instanceof Property))
            return false;
        Resource resource = feature.eResource();
        return resource != null && !(resource instanceof XtextResource);
    }
}
