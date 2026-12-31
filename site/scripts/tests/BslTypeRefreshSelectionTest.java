import java.io.StringReader;
import java.lang.ref.WeakReference;
import java.lang.reflect.Proxy;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.xtext.parser.IParser;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;

import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.typesytem.SingleTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeStateWithSubStates;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProviderCollector;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.internal.bsl.BslRuntimeModule;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com.google.inject.Guice;

/** Проверяет отбор и постановку в очередь на настоящей AST BSL без запуска рабочего места. */
public final class BslTypeRefreshSelectionTest
{
    public static void main(String[] args) throws Exception
    {
        System.getProperties().put("tormozit.weaving.auditLogRoot", java.nio.file.Path.of(args[0]));
        new BslTypeRefreshSelectionTest().run();
    }

    @SuppressWarnings("unchecked")
    private void run() throws Exception
    {
        StringBuilder text = new StringBuilder("""
            Процедура Измененный(Параметр)
            КонецПроцедуры
            Процедура Неизвестный(Параметр)
            КонецПроцедуры
            Процедура СсылкаВТеле()
                Значение = 1; // см. Источник
            КонецПроцедуры
            Процедура ПравкаОписания()
            КонецПроцедуры
            Процедура ПрямойВызов()
                СоздатьЗначение();
            КонецПроцедуры
            Функция СоздатьЗначение()
                Возврат "";
            КонецФункции
            Процедура КосвенныйВызов()
                ПрямойВызов();
            КонецПроцедуры
            """);
        for (int i = 0; i < 43; i++)
            text.append("Процедура Одинаковый").append(i).append("()\nКонецПроцедуры\n");
        var parsed = parser().parse(new StringReader(text.toString()));
        var resource = new BslResource()
        {
            @Override public org.eclipse.xtext.parser.IParseResult getParseResult() { return parsed; }
            @Override public String getURIFragment(EObject object)
            {
                return object instanceof Method method ? method.getName() : super.getURIFragment(object);
            }
        };
        resource.setURI(URI.createURI("platform:/resource/Тест/src/CommonModules/Тест/Module.bsl"));
        var module = (Module)parsed.getRootASTElement();
        resource.getContents().add(module);
        var methods = module.allMethods();
        Method changed = methods.get(0);
        Method unknown = methods.get(1);
        Method body = methods.get(2);
        Method documented = methods.get(3);
        Method caller = methods.get(4);
        Function function = (Function)methods.get(5);
        Method indirectCaller = methods.get(6);
        function.getCallers().add(caller);
        caller.getCallers().add(indirectCaller);
        URI unchanged = EcoreUtil.getURI(methods.get(7));
        var stamp = new java.util.concurrent.atomic.AtomicLong(1);
        var document = (IXtextDocument)Proxy.newProxyInstance(IXtextDocument.class.getClassLoader(),
            new Class<?>[] { IXtextDocument.class, IDocumentExtension4.class }, (proxy, method, values) -> switch (method.getName()) {
                case "readOnly" -> ((IUnitOfWork<?, XtextResource>)values[0]).exec(resource);
                case "getResourceURI" -> null;
                case "getModificationStamp" -> stamp.get();
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == values[0];
                default -> throw new AssertionError(method.getName());
            });

        Class<?> hook = Class.forName("tormozit.BslXtextDocumentHook");
        Class<?> validation = Class.forName(hook.getName() + "$IncrementalEditorValidation");
        var stateMethod = validation.getDeclaredMethod("state", BslResource.class);
        stateMethod.setAccessible(true);
        Object state = stateMethod.invoke(null, resource);
        field(state.getClass(), "baseline").set(state, true);
        field(state.getClass(), "validatedParse").set(state, new WeakReference<>(parsed));
        ((Map<Object, Object>)field(validation, "DOCUMENT_STATES").get(null)).put(document, new WeakReference<>(state));
        var snapshotType = Class.forName(validation.getName() + "$TypeSnapshot");
        var constructor = snapshotType.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object snapshot = constructor.newInstance();
        var read = snapshotType.getDeclaredMethod("read", Method.class);
        read.setAccessible(true);
        var known = (Map<String, Object>)field(state.getClass(), "validatedTypes").get(state);
        setInput(changed, "String");
        setInput(unknown, "String");
        function.setFinalReturnState(typeState("String"));
        for (Method method : methods)
            known.put(method.getName(), read.invoke(snapshot, method));
        var captureBefore = hook.getDeclaredMethod("captureBeforeDocumentationRefresh", Resource.class,
            Method.class, CancelIndicator.class);
        captureBefore.setAccessible(true);
        var edits = field(state.getClass(), "edits");
        edits.setInt(state, 1);
        require(captureBefore.invoke(null, resource, changed, CancelIndicator.NullImpl) == null,
            "Обновление должно дождаться проверки предыдущей правки");
        edits.setInt(state, 0);
        require(Set.of(EcoreUtil.getURI(changed)).equals(captureBefore.invoke(null, resource, changed, CancelIndicator.NullImpl)),
            "После проверки обновление должно получить область до пересчёта");
        setInput(changed, "Number");
        unknown.getFinalInParamState().clear();
        function.setFinalReturnState(typeState("Number"));

        var filter = validation.getDeclaredMethod("removeUnchangedTypes", Set.class, Method.class, state.getClass(),
            BslResource.class, boolean.class, Set.class, boolean.class, CancelIndicator.class);
        filter.setAccessible(true);
        Set<Method> smallScope = new LinkedHashSet<>(Set.of(function));
        filter.invoke(null, smallScope, function, state, resource, false, Set.of(), false, CancelIndicator.NullImpl);
        require(smallScope.equals(Set.of(function, caller)), "В малой области тоже добавляется прямой вызывающий");

        // Фоновый проход уже сменил вход типа с String на Number, но ещё не опубликовал проверку.
        // Правка тела приходит в этот промежуток и снимает промежуточный снимок Number.
        var previous = (Map<String, Object>)field(state.getClass(), "previousTypes").get(state);
        previous.put(changed.getName(), read.invoke(snapshot, changed));
        ((Set<String>)field(state.getClass(), "recomputedNames").get(state)).add(changed.getName());
        edits.setInt(state, 1);
        setInput(changed, "String");
        Set<Method> editScope = new LinkedHashSet<>(Set.of(changed));
        filter.invoke(null, editScope, body, state, resource, false, Set.of(), true, CancelIndicator.NullImpl);
        require(editScope.isEmpty(), "Возврат к проверенному String не меняет тип");
        setInput(changed, "Number");
        editScope.add(changed);
        filter.invoke(null, editScope, body, state, resource, false, Set.of(), true, CancelIndicator.NullImpl);
        require(editScope.equals(Set.of(changed)), "Непроверенный Number нужно проверить даже при совпадении с промежуточным");
        edits.setInt(state, 0);

        Class<?> selection = Class.forName(hook.getName() + "$TypeRefreshSelection");
        var select = hook.getDeclaredMethod("selectDocumentationRefresh", IXtextDocument.class, Set.class, Set.class, Set.class);
        select.setAccessible(true);
        var enqueue = hook.getDeclaredMethod("prepareTypeRefreshValidation", org.eclipse.jface.text.IDocument.class,
            Set.class, selection);
        enqueue.setAccessible(true);
        var selectedMethods = selection.getDeclaredMethod("methods");
        selectedMethods.setAccessible(true);
        require(select.invoke(null, document, Set.of(unchanged), Set.of(unchanged), Set.of()) == null,
            "Малая очередь в обычном режиме должна идти штатным путём");

        Set<URI> roots = new LinkedHashSet<>();
        methods.forEach(method -> roots.add(EcoreUtil.getURI(method)));
        Set<URI> mandatory = Set.of(EcoreUtil.getURI(documented), EcoreUtil.getURI(function));
        URI oldCallee = EcoreUtil.getURI(changed);
        Set<URI> refreshed = new LinkedHashSet<>(roots);
        refreshed.remove(oldCallee);
        require(select.invoke(null, document, refreshed, refreshed, mandatory) == null,
            "49 методов ещё проверяются в обычном режиме");
        Object plan = select.invoke(null, document, refreshed, roots, mandatory);
        require(plan != null, "При 50 методах включается отбор по изменившимся типам");
        Set<URI> expected = Set.of(EcoreUtil.getURI(changed), EcoreUtil.getURI(unknown), EcoreUtil.getURI(body),
            EcoreUtil.getURI(documented), EcoreUtil.getURI(function), EcoreUtil.getURI(caller));
        require(expected.equals(selectedMethods.invoke(plan)), "Отбор методов: " + selectedMethods.invoke(plan));
        require(Boolean.TRUE.equals(enqueue.invoke(null, document, roots, plan)), "Должна появиться точная очередь");
        Map<URI, Object> pending = (Map<URI, Object>)field(state.getClass(), "pendingTypeRefresh").get(state);
        require(expected.equals(pending.keySet()), "В точную очередь нельзя повторно добавить корневой граф");
        var expand = pending.values().iterator().next().getClass().getDeclaredMethod("expand");
        expand.setAccessible(true);
        for (Object entry : pending.values())
            require(Boolean.FALSE.equals(expand.invoke(entry)), "Методы уже отобраны и не должны расширять граф");

        pending.clear();
        ((Map<Object, Object>)field(validation, "LIMITED_DOCUMENTS").get(null)).put(document, Boolean.TRUE);
        plan = select.invoke(null, document, Set.of(unchanged), Set.of(unchanged), Set.of());
        require(Set.of().equals(selectedMethods.invoke(plan)), "Равные типы в быстром режиме должны дать пустой план");
        require(Boolean.FALSE.equals(enqueue.invoke(null, document, Set.of(unchanged), plan)) && pending.isEmpty(),
            "Пустой план не должен запускать проверку");
        stamp.incrementAndGet();
        require(Boolean.TRUE.equals(enqueue.invoke(null, document, Set.of(unchanged), plan)),
            "Пересчитанный на другом тексте план нельзя использовать");
        require(Boolean.TRUE.equals(expand.invoke(pending.get(unchanged))), "При изменении текста нужен прежний отбор");
        System.out.println("Проверки отбора методов для type-refresh прошли");
    }

    private static java.lang.reflect.Field field(Class<?> owner, String name) throws ReflectiveOperationException
    {
        var field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static void setInput(Method method, String name)
    {
        method.getFinalInParamState().clear();
        method.getFinalInParamState().add(typeState(name));
    }

    private static VariableTypeStateProviderCollector typeState(String name)
    {
        var type = McoreFactory.eINSTANCE.createType();
        type.setName(name);
        var state = new VariableTreeTypeStateWithSubStates(null, Environments.ALL, 0, null);
        state.getConcreteState(Environments.ALL).addTypes(java.util.List.of(type));
        var provider = new SingleTypeStateProvider();
        provider.addState(state);
        var collector = new VariableTypeStateProviderCollector();
        collector.add(TypeSystemMode.NORMAL, provider);
        return collector;
    }

    private static void require(boolean condition, String message)
    {
        if (!condition)
            throw new AssertionError(message);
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
