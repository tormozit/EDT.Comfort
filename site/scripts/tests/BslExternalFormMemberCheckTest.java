import java.io.StringReader;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.RegistryFactory;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import org.eclipse.swt.graphics.Image;
import org.eclipse.ui.internal.editors.text.EditorsPlugin;
import org.eclipse.xtext.parser.IParser;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.util.Pair;
import org.eclipse.xtext.util.Tuples;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormFactory;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassFactory;
import com.e1c.g5.v8.dt.check.BslDirectLocationIssue;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.ICheckResultAcceptor;
import com.e1c.g5.v8.dt.check.Issue;
import com.e1c.g5.v8.dt.check.settings.ISuppressSettingsManager;
import com.google.inject.Guice;

import tormozit.BslFormDynamicNames;
import tormozit.BslFormDynamicNames.FormMembers;
import tormozit.BslLiteralValues;
import tormozit.ComfortCheckIds.FormMemberCollection;
import tormozit.Global;
import tormozit.checks.BslUnknownFormMemberCheck;

/** Та же проверка, которую запускает EDT для общего модуля «Мурзик». */
public final class BslExternalFormMemberCheckTest
{
    private static final Environments CLIENT = new Environments(Environment.MNG_CLIENT);
    private static final String FORM_MODULE =
        "platform:/resource/Конфигурация/src/DataProcessors/ШаблоныФормАФВ/Forms/ФормаКнт/Module.bsl";
    private static final String SOURCE = """
        // Параметры:
        //   Форма - см. Обработка.ШаблоныФормАФВ.Форма.ФормаКнт -
        Процедура ОбновитьВидимостьВертикальнойПрокруткиВПанелиФильтров(Знач Форма) Экспорт
            Ф = Форма.Элементы.Куон;
            Ф = Форма.Элементы.Поле1;
            Ф = Форма.Элементы.ФормаОстановить;
            Ф = Форма.Элементы.ПроверитьСтатусыДоставки;
        КонецПроцедуры
        """;

    public static void main(String[] args) throws Exception
    {
        var registry = RegistryFactory.createRegistry(null, null, null);
        RegistryFactory.setDefaultRegistryProvider(() -> registry);
        new EditorsPlugin();
        var logs = Global.class.getDeclaredField("tempLogDir");
        logs.setAccessible(true);
        logs.set(null, Path.of(args[0]).toFile());
        try
        {
            verify();
        }
        finally
        {
            Global.stopTempLogFlusher();
        }
    }

    private static void verify() throws Exception
    {
        IParser parser = parser();
        var form = FormFactory.eINSTANCE.createForm();
        var field = FormFactory.eINSTANCE.createFormField();
        field.setName("Поле1");
        form.getItems().add(field);
        var autoCommandBar = FormFactory.eINSTANCE.createAutoCommandBar();
        form.setAutoCommandBar(autoCommandBar);
        var stopButton = FormFactory.eINSTANCE.createButton();
        stopButton.setName("ФормаОстановить");
        autoCommandBar.getItems().add(stopButton);
        var table = FormFactory.eINSTANCE.createTable();
        table.setName("Адресаты");
        form.getItems().add(table);
        var tableCommandBar = FormFactory.eINSTANCE.createAutoCommandBar();
        table.setAutoCommandBar(tableCommandBar);
        var deliveryButton = FormFactory.eINSTANCE.createButton();
        deliveryButton.setName("ПроверитьСтатусыДоставки");
        tableCommandBar.getItems().add(deliveryButton);
        var nativeModule = module(parser, "", FORM_MODULE);
        nativeModule.setOwner(form);
        form.setModule(nativeModule);
        var metadata = MdClassFactory.eINSTANCE.createDataProcessorForm();
        metadata.setName("ФормаКнт");
        form.setMdForm(metadata);
        var model = McoreFactory.eINSTANCE;
        form.setFormContext(model.createContextDef());
        var formType = model.createType();
        formType.setName("ClientApplicationForm");
        formType.setContextDef(model.createContextDef());
        formType.getContextDef().getRefContextDefs().add(form.getFormContext());
        var itemsType = model.createType();
        itemsType.setName("FormAllItems");
        var receiverTypes = new TypesComputer()
        {
            @Override
            public List<TypeItem> computeTypes(EObject object, Environments environments)
            {
                if (object instanceof StaticFeatureAccess access && "Форма".equalsIgnoreCase(access.getName()))
                    return List.of(formType);
                if (object instanceof DynamicFeatureAccess access && "Элементы".equalsIgnoreCase(access.getName()))
                    return List.of(itemsType);
                return List.of();
            }
        };
        var preferences = proxy(IBslPreferences.class, Map.of("getLoadEnvs", CLIENT));
        Map<Class<?>, Object> services = Map.of(TypesComputer.class, receiverTypes, IBslPreferences.class, preferences,
            DynamicFeatureAccessComputer.class, new DynamicFeatureAccessComputer()
            {
                @Override
                public List<com._1c.g5.v8.dt.bsl.model.FeatureEntry> getLastObject(DynamicFeatureAccess access,
                    Environments environments, boolean resolve)
                {
                    return List.of();
                }
            });
        var murzik = module(parser, SOURCE, "platform:/resource/Конфигурация/src/CommonModules/Мурзик/Module.bsl");
        ((XtextResource)murzik.eResource()).setResourceServiceProvider((IResourceServiceProvider)Proxy.newProxyInstance(
            IResourceServiceProvider.class.getClassLoader(), new Class<?>[] { IResourceServiceProvider.class },
            (object, method, args) -> method.getName().equals("get") ? services.get(args[0]) : null));

        List<String> problems = check(murzik);
        if (!problems.equals(List.of("Неизвестный элемент формы «Куон»")))
            throw new AssertionError("Мурзик: ожидалась диагностика для Форма.Элементы.Куон, получено " + problems);

        formType.getContextDef().getRefContextDefs().clear();
        if (!check(murzik).isEmpty())
            throw new AssertionError("Для формы без конкретных метаданных замечание не ожидается");
        formType.getContextDef().getRefContextDefs().add(form.getFormContext());

        var suppressedModule = module(parser, "//@skip-check comfort-bsl-unknown-form-member\n", FORM_MODULE);
        suppressedModule.setOwner(form);
        form.setModule(suppressedModule);
        if (!check(murzik).isEmpty())
            throw new AssertionError("Директива в модуле ФормаКнт должна подавить проверку в Мурзике");

        form.setModule(nativeModule);
        ISuppressSettingsManager settings = (ISuppressSettingsManager)Proxy.newProxyInstance(
            ISuppressSettingsManager.class.getClassLoader(), new Class<?>[] { ISuppressSettingsManager.class },
            (object, method, args) -> method.getName().equals("isSuppressed") && args[0] == metadata
                && "comfort-bsl-unknown-form-member".equals(args[1]) && "tormozit.comfort.checks".equals(args[2]));
        var constructor = BslUnknownFormMemberCheck.class.getDeclaredConstructor(ISuppressSettingsManager.class);
        constructor.setAccessible(true);
        var check = constructor.newInstance(settings);
        if (!check(murzik, check).isEmpty())
            throw new AssertionError("Подавление для объекта ФормаКнт должно действовать в Мурзике");
        form.setMdForm(MdClassFactory.eINSTANCE.createDataProcessorForm());
        if (!check(murzik, check).equals(problems))
            throw new AssertionError("Подавление ФормаКнт не должно действовать для другого объекта формы");
        System.out.println("Проверка Мурзика и оба способа подавления прошли.");
        verifyExternalFormData(parser);
        verifyFormSaveReferences();
    }

    private static void verifyExternalFormData(IParser parser) throws ReflectiveOperationException
    {
        String path = "platform:/resource/Конфигурация/src/Catalogs/Справочник1/Forms/ФормаЭлемента/Module.bsl";
        String source = """
            Процедура ЛитералыСтруктуры()
                Форма = ПолучитьФорму("Справочник.Справочник1.Форма.ФормаЭлемента");
                Форма.Объект.ТабличнаяЧасть921.Выгрузить(Новый Структура("Реквизит1"));
                Форма.Объект.ТабличнаяЧасть92.Выгрузить(Новый Структура("Реквизит1"));
            КонецПроцедуры
            """;
        var form = FormFactory.eINSTANCE.createForm();
        var attribute = FormFactory.eINSTANCE.createFormAttribute();
        attribute.setName("Объект");
        form.getAttributes().add(attribute);
        var nativeModule = module(parser, "", path);
        nativeModule.setOwner(form);
        form.setModule(nativeModule);
        var model = McoreFactory.eINSTANCE;
        form.setFormContext(model.createContextDef());
        var formType = model.createType();
        formType.setName("ClientApplicationForm");
        formType.setContextDef(model.createContextDef());
        formType.getContextDef().getRefContextDefs().add(form.getFormContext());
        var objectType = model.createType();
        objectType.setName("FormDataStructure");
        objectType.setContextDef(model.createContextDef());
        var object = model.createDerivedProperty();
        object.setName("Объект");
        object.setSource(attribute);
        var objectTypes = model.createTypeContainerRef();
        objectTypes.getTypes().add(objectType);
        object.setTypeContainer(objectTypes);
        form.getFormContext().getProperties().add(object);
        var self = model.createDerivedProperty();
        self.setName("ThisForm");
        self.setNameRu("ЭтаФорма");
        self.setSource(attribute);
        form.getFormContext().getProperties().add(self);
        var table = model.createProperty();
        table.setName("ТабличнаяЧасть92");
        objectType.getContextDef().getProperties().add(table);
        var receiverTypes = new TypesComputer()
        {
            @Override
            public List<TypeItem> computeTypes(EObject expression, Environments environments)
            {
                if (expression instanceof StaticFeatureAccess access && "Форма".equalsIgnoreCase(access.getName()))
                    return List.of(formType);
                if (expression instanceof DynamicFeatureAccess access && "Объект".equalsIgnoreCase(access.getName()))
                    return List.of(objectType);
                return List.of();
            }
        };
        var computer = new DynamicFeatureAccessComputer()
        {
            @Override
            public List<FeatureEntry> getLastObject(DynamicFeatureAccess access, Environments environments, boolean resolve)
            {
                if ("Объект".equals(access.getName()))
                {
                    var entry = BslFactory.eINSTANCE.createFeatureEntry();
                    entry.setFeature(object);
                    return List.of(entry);
                }
                return List.of();
            }

            @Override
            public Collection<Pair<Collection<Property>, TypeItem>> getAllProperties(Collection<TypeItem> owners,
                Resource context)
            {
                if (owners.contains(formType))
                    return List.of(Tuples.create(form.getFormContext().allProperties(), formType));
                return owners.contains(objectType)
                    ? List.of(Tuples.create(objectType.getContextDef().allProperties(), objectType)) : List.of();
            }
        };
        Map<Class<?>, Object> services = Map.of(TypesComputer.class, receiverTypes,
            IBslPreferences.class, proxy(IBslPreferences.class, Map.of("getLoadEnvs", CLIENT)),
            DynamicFeatureAccessComputer.class, computer);
        var caller = module(parser, source, "platform:/resource/Конфигурация/src/CommonModules/Мурзик/Module.bsl");
        ((XtextResource)caller.eResource()).setResourceServiceProvider((IResourceServiceProvider)Proxy.newProxyInstance(
            IResourceServiceProvider.class.getClassLoader(), new Class<?>[] { IResourceServiceProvider.class },
            (unused, method, args) -> method.getName().equals("get") ? services.get(args[0]) : null));
        for (var nodes = caller.eAllContents(); nodes.hasNext();)
            if (nodes.next() instanceof Expression expression)
            {
                expression.getTypes().addAll(receiverTypes.computeTypes(expression, CLIENT));
                if (expression instanceof DynamicFeatureAccess access && "Объект".equals(access.getName()))
                {
                    var binding = BslFactory.eINSTANCE.createFeatureEntry();
                    binding.setFeature(object);
                    binding.setEnvironments(CLIENT);
                    access.getFeatureEntries().add(binding);
                }
            }

        var expected = List.of("Неизвестный реквизит формы «ТабличнаяЧасть921»");
        if (!strictFormAttributes(form) || !formDataProblems(caller, source, path).equals(expected))
            throw new AssertionError("Первый проход должен отметить только ТабличнаяЧасть921");
        verifyDirectFormComposition(caller, formType, true);

        replaceFormSource(form, parser, "//@skip-check comfort-bsl-unknown-form-member\n");
        if (strictFormAttributes(form) || !formDataProblems(caller, source, path).isEmpty())
            throw new AssertionError("Директива должна сделать экспорт нестрогим и снять диагностику");
        verifyDirectFormComposition(caller, formType, false);

        replaceFormSource(form, parser, "");
        if (!strictFormAttributes(form) || !formDataProblems(caller, source, path).equals(expected))
            throw new AssertionError("Удаление директивы должно восстановить строгий экспорт и диагностику");
        verifyDirectFormComposition(caller, formType, true);

        replaceFormSource(form, parser, "Процедура Настроить()\n"
            + "    ИзменитьРеквизиты(Добавляемые);\nКонецПроцедуры\n");
        if (strictFormAttributes(form) || !formDataProblems(caller, source, path).isEmpty())
            throw new AssertionError("После ИзменитьРеквизиты старый флаг строгости не должен использоваться");
        verifyDirectFormComposition(caller, formType, false);
        System.out.println("Дочерние реквизиты: первый проход, добавление и удаление директивы, ИзменитьРеквизиты прошли.");
    }

    private static void verifyDirectFormComposition(Module caller, TypeItem type, boolean strict)
        throws ReflectiveOperationException
    {
        var resource = (XtextResource)caller.eResource();
        var form = BslFormDynamicNames.concreteForm(List.of(type));
        if (form == null)
            throw new AssertionError("Ожидался тип конкретной формы.");
        var pass = new BslLiteralValues.Pass();
        boolean missing = BslLiteralValues.missingFormMember(resource, form, FormMemberCollection.ATTRIBUTES,
            "НесуществующийРеквизит", pass, () -> false);
        boolean declaredMissing = BslLiteralValues.missingFormMember(resource, form, FormMemberCollection.ATTRIBUTES,
            "Объект", pass, () -> false);
        if (missing != strict || declaredMissing)
            throw new AssertionError("Проверка реквизитов должна использовать тот же полный состав, что и подсказка.");
        var hook = Class.forName("tormozit.DynamicFeatureAccessComputerHook");
        var describe = hook.getDeclaredMethod("describeDynamicProperties", EObject.class, Expression.class,
            Expression.class, List.class, XtextResource.class, Environments.class);
        describe.setAccessible(true);
        Expression receiver = null;
        var contents = caller.eAllContents();
        while (contents.hasNext())
            if (contents.next() instanceof DynamicFeatureAccess property && "Объект".equals(property.getName()))
            {
                receiver = property.getSource();
                break;
            }
        for (Expression expression : java.util.Arrays.asList(receiver, null))
        {
            Object composition = describe.invoke(null, receiver, expression, null, List.of(type), caller.eResource(), CLIENT);
            var complete = composition.getClass().getDeclaredMethod("complete");
            var names = composition.getClass().getDeclaredMethod("names");
            complete.setAccessible(true);
            names.setAccessible(true);
            if (!Boolean.valueOf(strict).equals(complete.invoke(composition))
                || !List.of("Объект").equals(names.invoke(composition)))
                throw new AssertionError("Состав самой формы должен содержать только Объект: " + composition);
        }
    }

    private static void verifyFormSaveReferences() throws ReflectiveOperationException
    {
        var type = Class.forName("tormozit.BslFormDynamicNames");
        var pattern = type.getDeclaredMethod("formReferencePattern", String.class);
        pattern.setAccessible(true);
        var child = (Pattern)pattern.invoke(null, "Справочник.Справочник1.Форма.ФормаЭлемента");
        if (!child.matcher("ПолучитьФорму(\"Справочник.Справочник1.ФормаСписка\")").find()
            || !child.matcher("// см. справочник.справочник1.форма.ФормаЭлемента").find()
            || child.matcher("ПолучитьФорму(\"Справочник.Справочник10.ФормаСписка\")").find())
            throw new AssertionError("Ролевые и явные ссылки должны совпадать только для нужного владельца");
        var common = (Pattern)pattern.invoke(null, "ОбщаяФорма.Настройки");
        if (!common.matcher("// см. ОбщаяФорма.Настройки.Параметры").find()
            || common.matcher("// см. ОбщаяФорма.НастройкиПользователя").find())
            throw new AssertionError("Общие формы должны совпадать по полному имени");

        var state = Class.forName("tormozit.BslFormDynamicNames$SavedFormStrictness");
        var constructor = state.getDeclaredConstructor(String.class, boolean.class, String.class);
        constructor.setAccessible(true);
        var changed = state.getDeclaredMethod("differsFrom", state);
        changed.setAccessible(true);
        Object strict = constructor.newInstance("f1", true, null);
        Object stillStrict = constructor.newInstance("f2", true, null);
        Object open = constructor.newInstance("f3", false, null);
        Object restored = constructor.newInstance("f4", true, null);
        if ((Boolean)changed.invoke(strict, (Object)null) || (Boolean)changed.invoke(stillStrict, strict)
            || !(Boolean)changed.invoke(open, stillStrict) || !(Boolean)changed.invoke(restored, open))
            throw new AssertionError("Перепроверка нужна только при смене строгости сохранённого модуля");
        System.out.println("Запись формы: смена строгости, ролевые ссылки и точное имя общей формы прошли.");
    }

    private static boolean strictFormAttributes(Form form)
    {
        var members = new FormMembers(form);
        members.observeAttributeModule(form.getModule(), () -> false);
        return members.isComplete(FormMemberCollection.ATTRIBUTES);
    }

    private static void replaceFormSource(Form form, IParser parser, String source)
    {
        var resource = (XtextResource)form.getModule().eResource();
        var parsed = parser.parse(new StringReader(source));
        var updated = (Module)parsed.getRootASTElement();
        resource.getContents().set(0, updated);
        resource.setParseResult(parsed);
        updated.setOwner(form);
        form.setModule(updated);
    }

    private static List<String> formDataProblems(Module caller, String source, String formPath)
    {
        List<String> problems = new ArrayList<>();
        new BslUnknownFormMemberCheck().check(caller, new ICheckResultAcceptor()
        {
            @Override
            public void addIssue(Object target, Issue issue)
            {
                String name = "ТабличнаяЧасть921";
                if (!(issue instanceof BslDirectLocationIssue located)
                    || !List.of(located.getIssueData()).equals(List.of("comfort-form-suppression-module", formPath))
                    || located.getDirectLocation().getOffset() != source.indexOf(name)
                    || located.getDirectLocation().getLength() != name.length())
                    throw new AssertionError("Диагностика вне имени " + name + ": " + issue.getMessage());
                problems.add(issue.getMessage());
            }

            @Override
            public void delegateChecks(Iterable<?> objects)
            {
                throw new AssertionError("Неожиданный запуск дополнительной проверки");
            }
        }, proxy(ICheckParameters.class, Map.of()), null, new NullProgressMonitor());
        return problems;
    }

    private static List<String> check(Module murzik)
    {
        return check(murzik, new BslUnknownFormMemberCheck());
    }

    private static List<String> check(Module murzik, BslUnknownFormMemberCheck check)
    {
        List<String> problems = new ArrayList<>();
        check.check(murzik, new ICheckResultAcceptor()
        {
            @Override
            public void addIssue(Object target, Issue issue)
            {
                if (!(issue instanceof BslDirectLocationIssue located) || located.getIssueData() == null
                    || !List.of(located.getIssueData()).equals(List.of("comfort-form-suppression-module", FORM_MODULE)))
                    throw new AssertionError("Исправление для Куон в Мурзике не получило модуль ФормаКнт");
                var location = located.getDirectLocation();
                if (!(location.getCauser() instanceof DynamicFeatureAccess access) || !"Куон".equals(access.getName())
                    || location.getOffset() != SOURCE.indexOf("Куон") || location.getLength() != "Куон".length())
                    throw new AssertionError("Диагностика вне имени Куон: " + issue.getMessage());
                verifyQuickFix(murzik, located);
                problems.add(issue.getMessage());
            }

            @Override
            public void delegateChecks(Iterable<?> objects)
            {
                throw new AssertionError("Неожиданный запуск дополнительной проверки");
            }
        }, proxy(ICheckParameters.class, Map.of()), null, new NullProgressMonitor());
        return problems;
    }

    private static void verifyQuickFix(Module murzik, BslDirectLocationIssue diagnostic)
    {
        var issue = new org.eclipse.xtext.validation.Issue.IssueImpl();
        issue.setMessage(diagnostic.getMessage());
        issue.setData(diagnostic.getIssueData());
        issue.setUriToProblem(murzik.eResource().getURI().appendFragment("/0"));
        var current = new Document(SOURCE);
        String oldForm = "// Модуль формы\r\n";
        var destination = new Document(oldForm);
        String expected = "//@skip-check comfort-bsl-unknown-form-member\r\n" + oldForm;
        try
        {
            var type = Class.forName("tormozit.BslModuleSpellCheckHook$FormCollectionSuppression");
            var fromIssue = type.getDeclaredMethod("fromIssue", org.eclipse.xtext.validation.Issue.class, Image.class);
            fromIssue.setAccessible(true);
            Object proposal = fromIssue.invoke(null, issue, null);
            if (proposal == null)
                throw new AssertionError("Исправление подавления отсутствует");
            var apply = type.getDeclaredMethod("applyTo", IDocument.class, BiConsumer.class, BiConsumer.class);
            apply.setAccessible(true);
            URI sourceUri = murzik.eResource().getURI();
            URI formUri = URI.createURI(FORM_MODULE);
            Class<?> names = Class.forName("tormozit.BslFormDynamicNames");
            var register = names.getDeclaredMethod("refreshSuppressionAfterSave", URI.class, URI.class);
            register.setAccessible(true);
            List<URI> refreshRequests = new ArrayList<>();
            BiConsumer<URI, URI> refresh = (form, source) ->
            {
                if (!formUri.equals(form) || !sourceUri.equals(source))
                    throw new AssertionError("Перепроверка должна связывать ФормаКнт с Мурзиком");
                refreshRequests.add(source);
                try
                {
                    register.invoke(null, form, source);
                }
                catch (ReflectiveOperationException exception)
                {
                    throw new AssertionError(exception);
                }
            };
            List<Consumer<IDocument>> editorReady = new ArrayList<>();
            BiConsumer<URI, Consumer<IDocument>> open = (uri, ready) ->
            {
                if (!FORM_MODULE.equals(uri.toString()))
                    throw new AssertionError("Исправление открыло неверный модуль: " + uri);
                editorReady.add(ready);
            };
            apply.invoke(proposal, current, open, refresh);
            if (!oldForm.equals(destination.get()) || !refreshRequests.isEmpty() || editorReady.size() != 1)
                throw new AssertionError("Подавление применилось до готовности редактора формы");
            editorReady.remove(0).accept(destination);
            apply.invoke(proposal, current, open, refresh);
            editorReady.remove(0).accept(destination);
            apply.invoke(proposal, current, (BiConsumer<URI, Consumer<IDocument>>)(uri, ready) -> {}, refresh);
            if (!SOURCE.equals(current.get()) || !expected.equals(destination.get()))
                throw new AssertionError("Директива должна появиться ровно один раз в модуле формы");
            if (!refreshRequests.equals(List.of(sourceUri)))
                throw new AssertionError("Вставка должна запланировать одну перепроверку Мурзика после сохранения формы");

            var savedSources = names.getDeclaredMethod("takeSuppressionRefresh", IResourceDelta.class);
            savedSources.setAccessible(true);
            if (!Set.of().equals(savedSources.invoke(null, delta(sourceUri, IResourceDelta.CONTENT)))
                || !Set.of().equals(savedSources.invoke(null, delta(formUri, IResourceDelta.MARKERS)))
                || !Set.of(sourceUri).equals(savedSources.invoke(null, delta(formUri, IResourceDelta.CONTENT)))
                || !Set.of().equals(savedSources.invoke(null, delta(formUri, IResourceDelta.CONTENT))))
                throw new AssertionError("Только сохранение ФормаКнт должно поставить Мурзик на перепроверку");

            issue.setUriToProblem(URI.createURI(FORM_MODULE).appendFragment("/0"));
            Object local = fromIssue.invoke(null, issue, null);
            var formDocument = new Document(oldForm);
            apply.invoke(local, formDocument, (BiConsumer<URI, Consumer<IDocument>>)(uri, ready) ->
            {
                throw new AssertionError("Исправление из своего модуля не должно открывать редактор заново");
            }, refresh);
            if (!expected.equals(formDocument.get()))
                throw new AssertionError("Подавление в собственном модуле формы перестало работать");
            if (!refreshRequests.equals(List.of(sourceUri)))
                throw new AssertionError("Собственный модуль проверяется штатно");
        }
        catch (ReflectiveOperationException exception)
        {
            throw new AssertionError(exception);
        }
    }

    private static IResourceDelta delta(URI module, int flags)
    {
        IPath path = org.eclipse.core.runtime.Path.fromPortableString(module.toPlatformString(true));
        var saved = proxy(IResourceDelta.class, Map.of("getKind", IResourceDelta.CHANGED, "getFlags", flags));
        return (IResourceDelta)Proxy.newProxyInstance(IResourceDelta.class.getClassLoader(),
            new Class<?>[] { IResourceDelta.class }, (object, method, args) ->
                method.getName().equals("findMember") && path.equals(args[0]) ? saved : null);
    }

    private static Module module(IParser parser, String source, String uri)
    {
        var parsed = parser.parse(new StringReader(source));
        var module = (Module)parsed.getRootASTElement();
        var resource = new XtextResource(URI.createURI(uri));
        resource.setParseResult(parsed);
        resource.getContents().add(module);
        module.setEnvironments(CLIENT);
        module.allMethods().forEach(method -> method.setEnvironments(CLIENT));
        return module;
    }

    private static <T> T proxy(Class<T> service, Map<String, Object> results)
    {
        return service.cast(Proxy.newProxyInstance(service.getClassLoader(), new Class<?>[] { service },
            (object, method, args) -> results.get(method.getName())));
    }

    private static IParser parser()
    {
        org.eclipse.xtext.common.TerminalsStandaloneSetup.doSetup();
        BslPackage.eINSTANCE.getName();
        return Guice.createInjector(binder ->
        {
            var runtime = new BslRuntimeModule();
            binder.bind(org.eclipse.xtext.IGrammarAccess.class).to(runtime.bindIGrammarAccess());
            binder.bind(IParser.class).to(runtime.bindIParser());
            binder.bind(org.eclipse.xtext.parser.antlr.IAntlrTokenFileProvider.class).to(runtime.bindIAntlrTokenFileProvider());
            binder.bind(org.eclipse.xtext.parser.antlr.ITokenDefProvider.class).to(runtime.bindITokenDefProvider());
            binder.bind(org.eclipse.xtext.parser.ITokenToStringConverter.class).to(runtime.bindITokenToStringConverter());
            binder.bindConstant().annotatedWith(com.google.inject.name.Names.named("languageName")).to("com._1c.g5.v8.dt.bsl.Bsl");
            binder.bind(org.eclipse.xtext.parser.IAstFactory.class).to(org.eclipse.xtext.parser.DefaultEcoreElementFactory.class);
            binder.bind(org.eclipse.xtext.conversion.IValueConverterService.class)
                .to(org.eclipse.xtext.common.services.DefaultTerminalConverters.class);
            binder.bind(org.eclipse.xtext.conversion.impl.AbstractIDValueConverter.class).to(runtime.bindAbstractIDValueConverter());
            runtime.configureRuntimeLexer(binder);
        }).getInstance(IParser.class);
    }
}
