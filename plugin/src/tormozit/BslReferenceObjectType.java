package tormozit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.EObjectDescription;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.scoping.IScope;

import com._1c.g5.modeling.xtext.scoping.CompositeScope;
import com._1c.g5.modeling.xtext.scoping.ISlicedScope;
import com._1c.g5.modeling.xtext.scoping.LightSimpleScope;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.mcore.ITypeNameMapping;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com.google.common.base.Predicate;

/** Набор объектных типов метаданных для анализа BSL (#1240). */
public final class BslReferenceObjectType
{
    static final String NAME = "AnyObject"; //$NON-NLS-1$
    static final String NAME_RU = "СсылочныйОбъект"; //$NON-NLS-1$
    static final String LOG = "reference-object-type"; //$NON-NLS-1$
    private static final Set<String> CATEGORIES = Set.of("CatalogObject", "DocumentObject", "ExchangePlanObject", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "ChartOfCharacteristicTypesObject", "ChartOfAccountsObject", "ChartOfCalculationTypesObject", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "BusinessProcessObject", "TaskObject"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final String CATALOG = "CatalogObject"; //$NON-NLS-1$
    private static final String CATALOG_RU = "СправочникОбъект"; //$NON-NLS-1$
    private static final String SCOPE_CALLBACK = "tormozit.referenceObject.scope"; //$NON-NLS-1$

    private BslReferenceObjectType() {}

    static void install()
    {
        ITypeNameMapping.DEFAULT.addMappingFor(NAME, NAME_RU);
        System.getProperties().put(SCOPE_CALLBACK, (Function<Object[], Object>)BslReferenceObjectType::addToScope);
        Global.tempLog(LOG, "BSL scope callback installed"); //$NON-NLS-1$
    }

    static boolean isObjectCategory(String typeName)
    {
        return typeName != null && CATEGORIES.contains(MdTypeMapping.firstSegment(typeName));
    }

    /** Пересечение набора СсылочныйОбъект с объектными типами, из которых он состоит. */
    public static boolean intersects(TypeItem expected, TypeItem actual)
    {
        boolean expectedSet = expected instanceof TypeSet && NAME.equals(McoreUtil.getTypeName(expected));
        boolean actualSet = actual instanceof TypeSet && NAME.equals(McoreUtil.getTypeName(actual));
        if (!expectedSet && !actualSet)
            return false;
        String other = McoreUtil.getTypeName(expectedSet ? actual : expected);
        boolean compatible = expectedSet && actualSet || isObjectCategory(other);
        Global.tempLog("reference-object-type-compatibility", "expected=" + McoreUtil.getTypeName(expected) //$NON-NLS-1$ //$NON-NLS-2$
            + " actual=" + McoreUtil.getTypeName(actual) + " compatible=" + compatible); //$NON-NLS-1$ //$NON-NLS-2$
        return compatible;
    }

    static boolean isGetObject(String method)
    {
        return "ПолучитьОбъект".equalsIgnoreCase(method) || "GetObject".equalsIgnoreCase(method); //$NON-NLS-1$ //$NON-NLS-2$
    }

    static boolean isAnyRefReceiver(List<String> receiverTypes)
    {
        if (receiverTypes == null)
            return false;
        boolean anyRef = false;
        for (String type : receiverTypes)
        {
            if ("AnyRef".equalsIgnoreCase(type) || "ЛюбаяСсылка".equalsIgnoreCase(type)) //$NON-NLS-1$ //$NON-NLS-2$
                anyRef = true;
            else if (!"Undefined".equalsIgnoreCase(type) && !"Неопределено".equalsIgnoreCase(type)) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
        }
        return anyRef;
    }

    static CallPresentation callPresentation(String method, List<String> receiverTypes)
    {
        if (!isGetObject(method) || !isAnyRefReceiver(receiverTypes))
            return null;
        return "ПолучитьОбъект".equalsIgnoreCase(method) //$NON-NLS-1$
            ? new CallPresentation(method, "ЛюбаяСсылка", "<" + NAME_RU + " | Неопределено>") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            : new CallPresentation(method, "AnyRef", "<" + NAME + " | Undefined>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    record CallPresentation(String method, String parent, String returnType) {}

    private static boolean isMdResource(URI uri)
    {
        return uri != null && "v8".equals(uri.scheme()) && uri.segmentCount() >= 2 //$NON-NLS-1$
            && "TypeSets".equals(uri.segment(0)) && "Md".equals(uri.segment(1)); //$NON-NLS-1$ //$NON-NLS-2$
    }

    @SuppressWarnings("unchecked")
    private static IScope addToScope(Object[] args)
    {
        // Штатный список для документирующего комментария ищет типы через ссылку конструктора.
        IScope scope = (IScope)args[0];
        if (!(scope instanceof ISlicedScope)
            || (args[1] != McorePackage.Literals.TYPE_DESCRIPTION__TYPES
                && args[1] != BslPackage.Literals.OPERATOR_STYLE_CREATOR__TYPE))
            return scope;
        IEObjectDescription catalog = scope.getSingleElement(QualifiedName.create(CATALOG));
        if (catalog == null)
            catalog = scope.getSingleElement(QualifiedName.create(CATALOG_RU));
        Global.tempLog(LOG, "type scope catalog=" + (catalog == null ? null : catalog.getEObjectURI())); //$NON-NLS-1$
        if (catalog == null || !isMdResource(catalog.getEObjectURI()))
            return scope;

        TypeSet proxy = McoreFactory.eINSTANCE.createTypeSet();
        ((InternalEObject)proxy).eSetProxyURI(catalog.getEObjectURI().trimFragment().appendFragment("/" + NAME)); //$NON-NLS-1$
        Map<String, String> english = new HashMap<>();
        for (String key : catalog.getUserDataKeys())
            english.put(key, catalog.getUserData(key));
        english.put("ru_name", NAME_RU); //$NON-NLS-1$
        english.put("script", "intnl"); //$NON-NLS-1$ //$NON-NLS-2$
        english.put("no_ctor", "true"); //$NON-NLS-1$ //$NON-NLS-2$
        english.remove("containsType"); //$NON-NLS-1$
        Map<String, String> russian = new HashMap<>(english);
        russian.put("script", "ru"); //$NON-NLS-1$ //$NON-NLS-2$
        russian.remove("ru_name"); //$NON-NLS-1$
        var descriptions = List.of(
            EObjectDescription.create(QualifiedName.create(NAME), proxy, english),
            EObjectDescription.create(QualifiedName.create(NAME_RU), proxy, russian));
        Predicate<IEObjectDescription> filter = (Predicate<IEObjectDescription>)args[2];
        List<IEObjectDescription> visible = new ArrayList<>(descriptions.size());
        for (IEObjectDescription description : descriptions)
            if (filter == null || filter.apply(description))
                visible.add(description);
        if (visible.isEmpty())
            return scope;
        CompositeScope result = new CompositeScope(ISlicedScope.NULLSCOPE, true);
        result.addScope(scope);
        result.addScope(new LightSimpleScope(visible, true));
        return result;
    }
}
