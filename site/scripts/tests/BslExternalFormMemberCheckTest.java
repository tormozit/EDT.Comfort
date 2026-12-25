import java.io.StringReader;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.RegistryFactory;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import org.eclipse.swt.graphics.Image;
import org.eclipse.ui.internal.editors.text.EditorsPlugin;
import org.eclipse.xtext.parser.IParser;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.form.model.FormFactory;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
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
            var apply = type.getDeclaredMethod("applyTo", IDocument.class, Function.class, BiConsumer.class);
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
            Function<URI, IDocument> open = uri ->
            {
                if (!FORM_MODULE.equals(uri.toString()))
                    throw new AssertionError("Исправление открыло неверный модуль: " + uri);
                return destination;
            };
            apply.invoke(proposal, current, open, refresh);
            apply.invoke(proposal, current, open, refresh);
            apply.invoke(proposal, current, (Function<URI, IDocument>)uri -> null, refresh);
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
            apply.invoke(local, formDocument, (Function<URI, IDocument>)uri ->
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
