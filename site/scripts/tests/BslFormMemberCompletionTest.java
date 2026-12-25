import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.util.Tuples;

import com._1c.g5.v8.bm.common.check.BmAssertionException;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.util.Environments;

/** Воспроизводит сбой перечисления членов Форма.Элементы из общего модуля. */
public final class BslFormMemberCompletionTest
{
    public static void main(String[] args) throws Throwable
    {
        ResourceImpl formResource = new ResourceImpl(URI.createURI("bm://Configuration/Form/Form1"))
        {
            @Override
            public String getURIFragment(EObject object)
            {
                throw new BmAssertionException("Failed to resolve container by its ID=274877907084");
            }
        };
        Type formItems = McoreFactory.eINSTANCE.createType();
        formItems.setName("FormAllItems");
        formResource.getContents().add(formItems);
        List<Type> receivers = new ArrayList<>(List.of(formItems));

        Class<?> hook = Class.forName("tormozit.DynamicFeatureAccessComputerHook$AbstractTypeMembers");
        var withNodeOwners = hook.getDeclaredMethod("withNodeOwners", Object.class, Object.class,
            Object.class, boolean.class);
        withNodeOwners.setAccessible(true);
        Object result;
        try
        {
            result = withNodeOwners.invoke(null, receivers, new XtextResource(), null, false);
        }
        catch (InvocationTargetException exception)
        {
            throw exception.getCause();
        }
        if (result != receivers)
            throw new AssertionError("Expected the form item collection to reach EDT's member enumeration unchanged");

        Class<?> formItemTypes = Class.forName("tormozit.FormItemTypes");
        var segmentOf = formItemTypes.getDeclaredMethod("segmentOf", com._1c.g5.v8.dt.mcore.TypeItem.class);
        segmentOf.setAccessible(true);
        ResourceImpl platformResource = new ResourceImpl(URI.createURI("classpath:/types/FormField.type"));
        Type formField = McoreFactory.eINSTANCE.createType();
        platformResource.getContents().add(formField);
        if (!"FormField".equals(segmentOf.invoke(null, formField)))
            throw new AssertionError("Expected the name of the resolved platform type");

        Type formGroup = McoreFactory.eINSTANCE.createType();
        ((InternalEObject)formGroup).eSetProxyURI(URI.createURI("classpath:/types/FormGroup.type#/"));
        if (!"FormGroup".equals(segmentOf.invoke(null, formGroup)))
            throw new AssertionError("Expected the name of the unresolved platform type");

        verifyFormMembersAfterSave();
        verifyCachedFormMembersAfterSave();
        System.out.println("Form member completion regression tests passed");
    }

    private static void verifyFormMembersAfterSave() throws Throwable
    {
        // После сохранения имя типа ещё доступно, но BM уже не разрешает его владельца.
        Type savedFormItems = (Type)Proxy.newProxyInstance(Type.class.getClassLoader(), new Class<?>[] { Type.class },
            (proxy, method, args) -> switch (method.getName())
            {
                case "getName" -> "FormAllItems";
                case "eContainer" -> throw new BmAssertionException("Failed to resolve container by its ID=274877907522");
                default -> throw new UnsupportedOperationException(method.getName());
            });
        var knownProperty = McoreFactory.eINSTANCE.createProperty();
        knownProperty.setName("Field1");
        var entries = List.of(Tuples.create(List.of(), List.of(knownProperty), savedFormItems));

        Class<?> templates = Class.forName("tormozit.DynamicFeatureAccessComputerHook$SpecialMemberTemplates");
        var withoutGenericFormItems = templates.getDeclaredMethod("withoutGenericFormItems", Object.class);
        withoutGenericFormItems.setAccessible(true);
        try
        {
            if (withoutGenericFormItems.invoke(null, entries) != entries)
                throw new AssertionError("Expected known form members to survive a missing owner after save");
        }
        catch (InvocationTargetException exception)
        {
            throw exception.getCause();
        }
    }

    @SuppressWarnings("unchecked")
    private static void verifyCachedFormMembersAfterSave() throws Exception
    {
        XtextResource module = new XtextResource();
        module.setURI(URI.createURI("platform:/resource/FormMemberCompletion/Module.bsl"));
        var receiver = BslFactory.eINSTANCE.createDynamicFeatureAccess();
        receiver.setName("Элементы");
        module.getContents().add(receiver);
        Type formItems = McoreFactory.eINSTANCE.createType();
        formItems.setName("FormAllItems");
        var context = McoreFactory.eINSTANCE.createContextDef();
        var field = McoreFactory.eINSTANCE.createProperty();
        field.setName("Поле1");
        context.getProperties().add(field);
        formItems.setContextDef(context);

        String owner = "tormozit.BslStructureInsertCommentTypes";
        Class<?> types = Class.forName(owner);
        Class<?> snapshots = Class.forName(owner + "$SharedExpressionTypes");
        var newSnapshot = snapshots.getDeclaredConstructor(URI.class);
        newSnapshot.setAccessible(true);
        Object snapshot = newSnapshot.newInstance(module.getURI());
        var cacheField = types.getDeclaredField("EXPRESSION_TYPES");
        cacheField.setAccessible(true);
        Object cache = cacheField.get(null);
        var getOrCreate = cache.getClass().getDeclaredMethod("getOrCreate", Object.class, Resource.class, Supplier.class);
        getOrCreate.setAccessible(true);
        getOrCreate.invoke(cache, snapshots, module, (Supplier<Object>)() -> snapshot);

        var newQuery = Class.forName(owner + "$TypeQuery").getDeclaredConstructor(EObject.class, Environments.class);
        newQuery.setAccessible(true);
        Object query = newQuery.newInstance(receiver, Environments.ALL);
        var newResolution = Class.forName(owner + "$ExpressionResolution").getDeclaredConstructor(List.class, List.class);
        newResolution.setAccessible(true);
        var results = snapshots.getDeclaredField("results");
        results.setAccessible(true);
        var values = results.getType().getDeclaredMethod("values");
        values.setAccessible(true);
        ((Map<Object, Object>)values.invoke(results.get(snapshot)))
            .put(query, newResolution.newInstance(List.of(formItems), List.of()));

        var interactiveTypes = types.getDeclaredMethod("interactiveTypes", BooleanSupplier.class, boolean.class);
        interactiveTypes.setAccessible(true);
        var current = types.getDeclaredField("INTERACTIVE_TYPES");
        current.setAccessible(true);
        var platformTypes = types.getDeclaredMethod("typesForPlatform", EObject.class, Environments.class);
        platformTypes.setAccessible(true);
        try (var scope = (AutoCloseable)interactiveTypes.invoke(null, (BooleanSupplier)() -> false, true))
        {
            Object request = ((ThreadLocal<?>)current.get(null)).get();
            var receiverField = request.getClass().getDeclaredField("receiver");
            receiverField.setAccessible(true);
            receiverField.set(request, receiver);
            var environmentsField = request.getClass().getDeclaredField("receiverEnvironments");
            environmentsField.setAccessible(true);
            environmentsField.set(request, Environments.ALL);

            if (!List.of(formItems).equals(platformTypes.invoke(null, receiver, Environments.ALL)))
                throw new AssertionError("Expected the cache to provide the form's named members before save");
            formItems.setContextDef(null);
            if (platformTypes.invoke(null, receiver, Environments.ALL) != null)
                throw new AssertionError("A saved form's obsolete member context still overrides EDT member resolution");
        }
    }
}
