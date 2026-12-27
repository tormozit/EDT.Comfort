import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.validation.BslJavaValidator.ErrorDescr;
import com._1c.g5.v8.dt.bsl.validation.TypesChecker;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.ICheckResultAcceptor;
import com.e1c.g5.v8.dt.check.Issue;

import tormozit.BslStructureInsertCommentTypes;
import tormozit.Global;
import tormozit.checks.BslValueTypeCheck;

/** Запускает проверку модуля и считает обращения к сервисам типов и членов EDT. */
public final class BslValueTypeCheckTest
{
    private static final BslFactory BSL = BslFactory.eINSTANCE;
    private static final McoreFactory MCORE = McoreFactory.eINSTANCE;
    private static final Environments SERVER = new Environments(Environment.SERVER);
    private static final String LEGACY_WARNING = "Диагностика EDT для вызова без аргументов";

    private final Module module = BSL.createModule();
    private final Map<EObject, TypeItem> types = new IdentityHashMap<>();
    private final Map<EObject, Integer> typeReads = new IdentityHashMap<>();
    private final Map<DynamicFeatureAccess, FeatureEntry> signatures = new IdentityHashMap<>();
    private final Map<DynamicFeatureAccess, Integer> signatureReads = new IdentityHashMap<>();
    private final Map<SimpleStatement, ErrorDescr> legacyErrors = new IdentityHashMap<>();
    private final List<Reported> reported = new ArrayList<>();

    public static void main(String[] args) throws Exception
    {
        var logDirectory = Global.class.getDeclaredField("tempLogDir");
        logDirectory.setAccessible(true);
        logDirectory.set(null, Path.of(args[0]).toFile());
        try
        {
            new BslValueTypeCheckTest().verify();
        }
        finally
        {
            Global.stopTempLogFlusher();
        }
    }

    private void verify() throws ReflectiveOperationException
    {
        Type date = type("Date");
        Type bool = type("Boolean");
        var noArgs = call(null, null);
        legacyErrors.put(noArgs, new ErrorDescr(noArgs.getLeft(), LEGACY_WARNING, null, "other-legacy-warning"));

        Expression stringArgument = value(date);
        var toString = call(stringArgument, type("String"));
        legacyErrors.put(toString, new ErrorDescr(stringArgument, "Штатная диагностика заменена проверкой аргумента"));
        Expression arbitraryArgument = value(date);
        call(arbitraryArgument, type("Arbitrary"));
        Expression wrongArgument = value(date);
        call(wrongArgument, bool);

        var property = MCORE.createProperty();
        property.setName("Flag");
        var left = BSL.createStaticFeatureAccess();
        left.getFeatureEntries().add(entry(property));
        types.put(left, bool);
        Expression wrongAssignment = value(date);
        var assignment = BSL.createSimpleStatement();
        assignment.setLeft(left);
        assignment.setRight(wrongAssignment);
        module.getStatements().add(assignment);

        runCheck();
        var targets = reported.stream().map(Reported::target).toList();
        if (!targets.equals(List.of(noArgs.getLeft(), wrongArgument, wrongAssignment))
            || !reported.get(0).message().contains(LEGACY_WARNING))
            throw new AssertionError("Ожидались штатная диагностика, ошибка аргумента и ошибка присваивания. Получено "
                + reported);

        int noArgLookups = signatureReads.getOrDefault(
            (DynamicFeatureAccess)((com._1c.g5.v8.dt.bsl.model.Invocation)noArgs.getLeft()).getMethodAccess(), 0);
        int stringLookups = typeReads.getOrDefault(stringArgument, 0);
        int arbitraryLookups = typeReads.getOrDefault(arbitraryArgument, 0);
        if (noArgLookups != 0 || stringLookups != 0 || arbitraryLookups != 0)
            throw new AssertionError("Лишние запросы к EDT: сигнатура вызова без аргументов=" + noArgLookups
                + ", тип аргумента для Строки=" + stringLookups + ", для Произвольного=" + arbitraryLookups);
        if (typeReads.getOrDefault(wrongArgument, 0) != 1 || typeReads.getOrDefault(wrongAssignment, 0) != 1)
            throw new AssertionError("Ограниченные значения должны быть проверены однократно.");
        verifyStructurePredicate();
        verifyReferenceTypes();
        System.out.println("Диагностики совпали, лишних запросов типов и сигнатуры нет.");
    }

    private void verifyReferenceTypes() throws ReflectiveOperationException
    {
        var session = Class.forName(BslValueTypeCheck.class.getName() + "$Session");
        var conversions = Class.forName(session.getName() + "$ImplicitConversions");
        var disallowed = conversions.getDeclaredField("DISALLOWED");
        disallowed.setAccessible(true);
        var compare = session.getDeclaredMethod("compatibleTypes", List.class, List.class, EObject.class,
            conversions, Map.class);
        compare.setAccessible(true);

        var catalogRef = MCORE.createTypeSet();
        catalogRef.setName("CatalogRef");
        var partners = type("CatalogRef.Партнеры");
        var users = type("CatalogRef.Пользователи");
        var document = type("DocumentRef.Заказ");
        var catalogObject = type("CatalogObject.Партнеры");
        var allowed = List.of(partners, users);
        var strict = disallowed.get(null);
        if (!(boolean)compare.invoke(null, allowed, List.of(catalogRef), module, strict, new IdentityHashMap<>())
            || !(boolean)compare.invoke(null, List.of(catalogRef), allowed, module, strict, new IdentityHashMap<>()))
            throw new AssertionError("Общий и конкретный типы ссылок справочников совместимы в обе стороны.");
        if ((boolean)compare.invoke(null, List.of(partners), List.of(users), module, strict, new IdentityHashMap<>())
            || (boolean)compare.invoke(null, List.of(document), List.of(catalogRef), module, strict, new IdentityHashMap<>())
            || (boolean)compare.invoke(null, List.of(catalogObject), List.of(catalogRef), module, strict,
                new IdentityHashMap<>()))
            throw new AssertionError("Разные конкретные ссылки, ссылки другой категории и объекты несовместимы.");
    }

    private void verifyStructurePredicate() throws ReflectiveOperationException
    {
        Type booleanType = type("Boolean");
        Type date = type("Date");
        Invocation structure = propertyPredicate("Structure", booleanType, date);
        Invocation other = propertyPredicate("OtherType", booleanType, date);
        Invocation unresolved = propertyPredicate("Structure", booleanType, date);
        ((DynamicFeatureAccess)unresolved.getMethodAccess()).getFeatureEntries().clear();
        var compute = BslStructureInsertCommentTypes.class.getDeclaredMethod(
            "typesForPlatform", EObject.class, Environments.class);
        compute.setAccessible(true);

        BslStructureInsertCommentTypes.withValidationTypes(module, () -> false, () ->
        {
            try
            {
                if (!List.of(date).equals(compute.invoke(null, other, SERVER))
                    || !List.of(date).equals(compute.invoke(null, unresolved, SERVER)))
                    throw new AssertionError("Без подтверждённой сигнатуры нужен штатный расчёт.");
                if (!List.of(booleanType).equals(compute.invoke(null, structure, SERVER))
                    || typeReads.containsKey(structure)
                    || typeReads.containsKey(((DynamicFeatureAccess)structure.getMethodAccess()).getSource()))
                    throw new AssertionError("Тип условия должен браться из сигнатуры Структура.Свойство().");
            }
            catch (ReflectiveOperationException failure)
            {
                throw new AssertionError(failure);
            }
            return null;
        });
    }

    private Invocation propertyPredicate(String ownerName, Type returnType, Type inferredType)
    {
        Type owner = type(ownerName);
        owner.setContextDef(MCORE.createContextDefWithRefItem());
        var property = MCORE.createMethod();
        property.setName("Property");
        property.setRetVal(true);
        property.getRetValType().add(returnType);
        owner.getContextDef().getMethods().add(property);
        var access = BSL.createDynamicFeatureAccess();
        access.setName("Свойство");
        access.setSource(BSL.createStaticFeatureAccess());
        access.getFeatureEntries().add(entry(property));
        var call = BSL.createInvocation();
        call.setMethodAccess(access);
        call.getParams().add(BSL.createStringLiteral());
        types.put(call, inferredType);

        var conditional = BSL.createConditional();
        conditional.setPredicate(call);
        var statement = BSL.createIfStatement();
        statement.setIfPart(conditional);
        module.getStatements().add(statement);
        return call;
    }

    private void runCheck()
    {
        var resource = new XtextResource();
        resource.setURI(URI.createURI("memory:/ValueTypeRegression.bsl"));
        resource.getContents().add(module);
        module.setEnvironments(SERVER);
        var legacy = new TypesChecker()
        {
            @Override
            public List<ErrorDescr> checkTypes(EObject object, Environments environments)
            {
                ErrorDescr error = legacyErrors.get(object);
                return error == null ? List.of() : List.of(error);
            }
        };
        var nativeTypes = new TypesComputer()
        {
            @Override
            public List<TypeItem> computeTypes(EObject object, Environments environments)
            {
                typeReads.merge(object, 1, Integer::sum);
                TypeItem type = types.get(object);
                return type == null ? List.of() : List.of(type);
            }
        };
        var members = new DynamicFeatureAccessComputer()
        {
            @Override
            public List<FeatureEntry> getLastObject(DynamicFeatureAccess access, Environments envs, boolean resolve)
            {
                signatureReads.merge(access, 1, Integer::sum);
                FeatureEntry entry = signatures.get(access);
                return entry == null ? List.of() : List.of(entry);
            }
        };
        var preferences = proxy(IBslPreferences.class, Map.of("getLoadEnvs", SERVER));
        Map<Class<?>, Object> services = Map.of(TypesChecker.class, legacy, TypesComputer.class, nativeTypes,
            DynamicFeatureAccessComputer.class, members, IBslPreferences.class, preferences);
        resource.setResourceServiceProvider((IResourceServiceProvider)Proxy.newProxyInstance(
            IResourceServiceProvider.class.getClassLoader(), new Class<?>[] {IResourceServiceProvider.class},
            (object, method, args) -> method.getName().equals("get") ? services.get(args[0]) : null));
        new BslValueTypeCheck().check(module, new ICheckResultAcceptor()
        {
            @Override
            public void addIssue(Object target, Issue issue)
            {
                reported.add(new Reported(target, issue.getMessage()));
            }

            @Override
            public void delegateChecks(Iterable<?> objects)
            {
                throw new AssertionError("Неожиданный запуск дополнительных проверок.");
            }
        }, proxy(ICheckParameters.class, Map.of("getBoolean", false)), null, new NullProgressMonitor());
    }

    private SimpleStatement call(Expression argument, Type expected)
    {
        var method = MCORE.createMethod();
        method.setName("Accept");
        var signature = MCORE.createParamSet();
        if (argument != null)
        {
            var parameter = MCORE.createParameter();
            parameter.setName("Value");
            parameter.getType().add(expected);
            signature.getParams().add(parameter);
            signature.setMinParams(1);
            signature.setMaxParams(1);
        }
        method.getParamSet().add(signature);
        var access = BSL.createDynamicFeatureAccess();
        access.setName(method.getName());
        access.setSource(BSL.createStaticFeatureAccess());
        signatures.put(access, entry(method));
        var invocation = BSL.createInvocation();
        invocation.setMethodAccess(access);
        if (argument != null)
            invocation.getParams().add(argument);
        var statement = BSL.createSimpleStatement();
        statement.setLeft(invocation);
        module.getStatements().add(statement);
        return statement;
    }

    private Expression value(Type type)
    {
        var expression = BSL.createDateLiteral();
        types.put(expression, type);
        return expression;
    }

    private static FeatureEntry entry(EObject feature)
    {
        var entry = BSL.createFeatureEntry();
        entry.setFeature(feature);
        entry.setEnvironments(SERVER);
        return entry;
    }

    private static Type type(String name)
    {
        var type = MCORE.createType();
        type.setName(name);
        type.setNameRu(name);
        return type;
    }

    private static <T> T proxy(Class<T> service, Map<String, Object> results)
    {
        return service.cast(Proxy.newProxyInstance(service.getClassLoader(), new Class<?>[] {service},
            (object, method, args) -> results.get(method.getName())));
    }

    private record Reported(Object target, String message) {}
}
