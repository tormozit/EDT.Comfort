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

/** Виртуальные типы ссылочных объектов и менеджеров для анализа BSL. */
public final class BslReferenceObjectType
{
    static final String NAME = "AnyObject"; //$NON-NLS-1$
    static final String NAME_RU = "СсылочныйОбъект"; //$NON-NLS-1$
    static final String MANAGER_NAME = "AnyManager"; //$NON-NLS-1$
    static final String MANAGER_NAME_RU = "СсылочныйМенеджер"; //$NON-NLS-1$
    private static final Set<String> OBJECT_CATEGORIES = Set.of("CatalogObject", "DocumentObject", "ExchangePlanObject", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "ChartOfCharacteristicTypesObject", "ChartOfAccountsObject", "ChartOfCalculationTypesObject", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "BusinessProcessObject", "TaskObject"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final Set<String> MANAGER_CATEGORIES = Set.of("CatalogManager", "DocumentManager", "EnumManager", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "ExchangePlanManager", "ChartOfCharacteristicTypesManager", "ChartOfAccountsManager", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "ChartOfCalculationTypesManager", "BusinessProcessManager", "TaskManager"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    private static final String CATALOG = "CatalogObject"; //$NON-NLS-1$
    private static final String CATALOG_RU = "СправочникОбъект"; //$NON-NLS-1$
    private static final String SCOPE_CALLBACK = "tormozit.referenceObject.scope"; //$NON-NLS-1$

    private BslReferenceObjectType() {}

    static void install()
    {
        ITypeNameMapping.DEFAULT.addMappingFor(NAME, NAME_RU);
        ITypeNameMapping.DEFAULT.addMappingFor(MANAGER_NAME, MANAGER_NAME_RU);
        System.getProperties().put(SCOPE_CALLBACK, (Function<Object[], Object>)BslReferenceObjectType::addToScope);
    }

    static boolean isObjectCategory(String typeName)
    {
        return typeName != null && OBJECT_CATEGORIES.contains(MdTypeMapping.firstSegment(typeName));
    }

    static boolean isVirtualSet(String name)
    {
        return NAME.equals(name) || MANAGER_NAME.equals(name);
    }

    /** Пересечение виртуального набора с типами, из которых он состоит. */
    public static boolean intersects(TypeItem expected, TypeItem actual)
    {
        return containsType(expected, actual) || containsType(actual, expected);
    }

    private static boolean containsType(TypeItem set, TypeItem other)
    {
        if (!(set instanceof TypeSet))
            return false;
        String name = McoreUtil.getTypeName(set);
        if (!isVirtualSet(name))
            return false;
        String otherName = McoreUtil.getTypeName(other);
        if (other instanceof TypeSet && name.equals(otherName))
            return true;
        Set<String> categories = NAME.equals(name) ? OBJECT_CATEGORIES : MANAGER_CATEGORIES;
        return otherName != null && categories.contains(MdTypeMapping.firstSegment(otherName));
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
        if (catalog == null || !isMdResource(catalog.getEObjectURI()))
            return scope;

        List<IEObjectDescription> descriptions = new ArrayList<>(4);
        addDescriptions(descriptions, catalog, NAME, NAME_RU);
        addDescriptions(descriptions, catalog, MANAGER_NAME, MANAGER_NAME_RU);
        Predicate<IEObjectDescription> filter = (Predicate<IEObjectDescription>)args[2];
        if (filter != null)
            descriptions.removeIf(description -> !filter.apply(description));
        if (descriptions.isEmpty())
            return scope;
        CompositeScope result = new CompositeScope(ISlicedScope.NULLSCOPE, true);
        result.addScope(scope);
        result.addScope(new LightSimpleScope(descriptions, true));
        return result;
    }

    private static void addDescriptions(List<IEObjectDescription> descriptions, IEObjectDescription catalog,
        String name, String nameRu)
    {
        TypeSet proxy = McoreFactory.eINSTANCE.createTypeSet();
        ((InternalEObject)proxy).eSetProxyURI(catalog.getEObjectURI().trimFragment().appendFragment("/" + name)); //$NON-NLS-1$
        Map<String, String> english = new HashMap<>();
        for (String key : catalog.getUserDataKeys())
            english.put(key, catalog.getUserData(key));
        english.put("ru_name", nameRu); //$NON-NLS-1$
        english.put("script", "intnl"); //$NON-NLS-1$ //$NON-NLS-2$
        english.put("no_ctor", "true"); //$NON-NLS-1$ //$NON-NLS-2$
        english.remove("containsType"); //$NON-NLS-1$
        Map<String, String> russian = new HashMap<>(english);
        russian.put("script", "ru"); //$NON-NLS-1$ //$NON-NLS-2$
        russian.remove("ru_name"); //$NON-NLS-1$
        descriptions.add(EObjectDescription.create(QualifiedName.create(name), proxy, english));
        descriptions.add(EObjectDescription.create(QualifiedName.create(nameRu), proxy, russian));
    }
}
