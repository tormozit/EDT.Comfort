package tormozit;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.InputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.instrument.ClassFileTransformer;
import java.lang.reflect.Field;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.Tuples;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com._1c.g5.v8.bm.core.IBmBlob;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BslContextDef;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainer;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;

/** Доработки TypesComputer из EDT bsl 28.0.1.v202605050943; общий адаптер возвратов также для свойств формы. */
final class BslTypesComputerHook
{
    private static final String TARGET = "com._1c.g5.v8.dt.bsl.resource.TypesComputer"; //$NON-NLS-1$
    private static final String CALLBACK = "tormozit.expression.plusTypes"; //$NON-NLS-1$
    /** Подготавливает типы, прочитанные из экспортного индекса. */
    private static final String EXPORT_CALLBACK = "tormozit.export.methodTypes"; //$NON-NLS-1$
    private static final String RETURN_INDEX_CALLBACK = "tormozit.export.returnIndexSignature"; //$NON-NLS-1$
    private static final String EXPORT_INDEX_PUBLISHED = "tormozit.export.indexPublished";
    private static final String EXPORT_INDEX_DELTA = "tormozit.export.indexDelta";
    private static final String EXPORT_INDEX_STORE = "tormozit.export.indexStore";
    private static final String EXPORT_INDEX_INPUT = "tormozit.export.indexInput";
    private static final String DESCRIPTOR =
        "(Lcom/_1c/g5/v8/dt/bsl/model/BinaryExpression;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
    private static final String EXPORT_DESCRIPTOR =
        "(Lcom/_1c/g5/v8/dt/mcore/Method;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
    private static final AtomicBoolean installed = new AtomicBoolean();
    private static final ThreadLocal<Boolean> EXPORT_REENTRY = new ThreadLocal<>();

    private BslTypesComputerHook() {}

    static void install()
    {
        if (!installed.compareAndSet(false, true))
            return;
        BslInvocationTypeRules.installTabularUnload();
        BslInvocationTypeRules.installAttributesValues();
        System.getProperties().put(CALLBACK, (Function<Object[], Object>) BslTypesComputerHook::afterBinaryTypes);
        System.getProperties().put(EXPORT_CALLBACK, (Function<Object[], Object>) BslTypesComputerHook::afterExportMethodTypes);
        System.getProperties().put(RETURN_INDEX_CALLBACK,
            (BiFunction<String, Object, String>) BslDocCommentComputedTypes::withReturnIndexSignature);
        System.getProperties().put(EXPORT_INDEX_PUBLISHED, (BiConsumer<Object, Object>) PublishedReturns::accept);
        System.getProperties().put(EXPORT_INDEX_DELTA, (Function<Object[], Object>) PublishedReturns::indexDelta);
        System.getProperties().put(EXPORT_INDEX_STORE, (Function<Object[], Object>) PublishedReturns::storeIndex);
        System.getProperties().put(EXPORT_INDEX_INPUT, (BiConsumer<Object, Object>) PublishedReturns::traceInput);
        registerIndexPublicationHook();
        if (Boolean.TRUE.equals(System.getProperties().get("tormozit.typeComputation.early"))) //$NON-NLS-1$
        {
            return;
        }
        boolean ok = BslDocCommentDescriptionFix.registerExtraTransformer(new ComputerTransformer(), TARGET);
        if (!ok)
            installed.set(false);
    }

    private static void registerIndexPublicationHook()
    {
        String target = ExportMethodTypeProvider.class.getName();
        String earlyStatus = "tormozit.typeComputation.early." + target;
        if (Boolean.TRUE.equals(System.getProperties().get(earlyStatus)))
            return;
        boolean registered = BslDocCommentDescriptionFix.registerExtraTransformer(new ClassFileTransformer()
        {
            @Override
            public byte[] transform(ClassLoader loader, String name, Class<?> redefinedClass,
                ProtectionDomain domain, byte[] bytes)
            {
                if (redefinedClass != ExportMethodTypeProvider.class)
                    return null;
                byte[] woven = tormozit.early.Activator.weaveExportIndexPublication(bytes);
                Global.tempLog(PublishedReturns.LOG, "publication-hook transformed=" + (woven != null));
                return woven;
            }
        }, target);
        Global.tempLog(PublishedReturns.LOG, "publication-hook registered=" + registered);
    }

    private static final class PublishedReturns
    {
        private static final String LOG = "bsl-export-index-editor-refresh";
        private static final String RESTART_LOG = "bsl-export-index-restart";
        private static final Map<URI, Map<URI, Export>> KNOWN = new HashMap<>();
        private static final Map<URI, String> PENDING = new LinkedHashMap<>();
        private static final Job REFRESH = Job.createSystem("Комфорт: обновление типов из экспортного индекса",
            PublishedReturns::refresh);
        private static boolean scheduled;

        private record Export(String name, String type) {}

        private record IndexDelta(Set<String> changedKeys, boolean identical) {}

        private static void traceInput(Object input, Object phase)
        {
            if (!(input instanceof BslContextDef context) || context.getModuleUri() == null
                || !context.getModuleUri().trimFragment().toString()
                    .endsWith("/CommonModules/УправлениеДоступомСлужебный/Module.bsl"))
                return;
            try
            {
                var shapes = new LinkedHashMap<String, List<String>>();
                for (var method : context.getMethods())
                {
                    if (!method.isRetVal())
                        continue;
                    List<TypeItem> returned = method.getRetValType();
                    String name = method.getName();
                    if ("РазобранноеОграничение".equals(name))
                        shapes.put(name, tableFields(propertyTypes(returned,
                            "ВнутренниеДанные", "СинтаксисЯзыка", "ТипыТаблиц", "ПоИменам")));
                    if ("СтруктураОграничения".equals(name))
                        shapes.put(name, tableFields(propertyTypes(returned,
                            "ВнутренниеДанные", "ТипыТаблицПоИменам")));
                    if ("ПараметрыОграничения".equals(name))
                        shapes.put(name, limitationTableFields(returned));
                    if ("РассчитанныеПараметрыОграничения".equals(name))
                        for (String branch : List.of("ДляПользователей", "ДляВнешнихПользователей"))
                            shapes.put(name + "." + branch, limitationTableFields(propertyTypes(returned, branch)));
                }
                Global.tempLog(RESTART_LOG, "index-input phase=" + phase
                    + " context=" + Integer.toHexString(System.identityHashCode(context))
                    + " thread=" + Thread.currentThread().getName() + " maps=" + shapes);
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(RESTART_LOG, "index-input phase=" + phase, failure);
            }
        }

        private static List<String> limitationTableFields(List<TypeItem> types)
        {
            return tableFields(propertyTypes(types, "Контекст", "ИсходнаяСтруктураОграничения",
                "ВнутренниеДанные", "ТипыТаблицПоИменам"));
        }

        private static List<TypeItem> propertyTypes(List<TypeItem> types, String... path)
        {
            for (String name : path)
                types = types.stream().filter(Type.class::isInstance).map(Type.class::cast)
                    .filter(type -> !type.eIsProxy() && type.getContextDef() != null
                        && !type.getContextDef().eIsProxy())
                    .flatMap(type -> type.getContextDef().allProperties().stream())
                    .filter(property -> name.equals(property.getName()) || name.equals(property.getNameRu()))
                    .flatMap(property -> property.getTypes().stream()).distinct().toList();
            return types;
        }

        private static List<String> tableFields(List<TypeItem> maps)
        {
            var result = new TreeSet<String>();
            for (TypeItem item : maps)
            {
                result.add("map=" + item.eClass().getName() + "/" + item.getName());
                if (!(item instanceof Type map) || map.eIsProxy() || map.getCollectionElementTypes() == null)
                    continue;
                var entries = map.getCollectionElementTypes().allTypes();
                for (String value : List.of("Value", "Значение"))
                    for (TypeItem type : propertyTypes(entries, value))
                    {
                        result.add("value=" + type.eClass().getName() + "/" + type.getName());
                        if (type instanceof Type structure && !structure.eIsProxy() && structure.getContextDef() != null
                            && !structure.getContextDef().eIsProxy())
                            structure.getContextDef().getProperties().forEach(p -> result.add("field=" + p.getName()));
                    }
            }
            return List.copyOf(result);
        }

        private static IndexDelta storeIndex(Object[] args)
        {
            IndexDelta delta = indexDelta(args);
            if (delta == null || !delta.identical())
                ((IBmBlob)args[1]).setContent((String)args[5], (InputStream)args[3]);
            return delta;
        }

        /** Сравниваем в той же транзакции данные до записи и то, что EDT собирается записать. */
        private static IndexDelta indexDelta(Object[] args)
        {
            if (!(args[0] instanceof ExportMethodTypeProvider provider) || !(args[1] instanceof IBmBlob blob)
                || !(args[2] instanceof BslContextDef context) || !(args[3] instanceof ByteArrayInputStream stream)
                || !(args[4] instanceof CancelIndicator monitor) || monitor.isCanceled()
                || !ForeignModuleModel.isBslResource(context.getModuleUri()) || BslQueryResultTypes.openDocuments().isEmpty())
                return null;
            try
            {
                byte[] previous;
                if (blob.getLength() == 0)
                    previous = new byte[0];
                else
                    try (var input = blob.getContent())
                    {
                        previous = input.readAllBytes();
                    }
                byte[] current;
                stream.mark(0);
                try
                {
                    current = stream.readAllBytes();
                }
                finally
                {
                    stream.reset();
                }
                boolean traceMainNode = context.getModuleUri().trimFragment().toPlatformString(true)
                    .endsWith("/CommonModules/ОбменДаннымиСервер/Module.bsl");
                String modulePath = context.getModuleUri().trimFragment().toPlatformString(true);
                boolean traceRestart = traceMainNode
                    || modulePath.endsWith("/CommonModules/УправлениеДоступомСлужебный/Module.bsl")
                    || modulePath.endsWith("/CommonModules/УправлениеДоступомСлужебныйПовтИсп/Module.bsl")
                    || modulePath.endsWith("/CommonModules/ВыгрузкаЗагрузкаДанныхПереопределяемый/Module.bsl");
                // Нулевой размер бывает и у только что созданного BLOB. Сохраняем его тип штатно.
                boolean sameIndex = previous.length != 0 && Arrays.equals(previous, current);
                if (traceRestart)
                    Global.tempLog(RESTART_LOG, "module=" + modulePath + " previousBytes=" + previous.length
                        + " currentBytes=" + current.length + " sameIndex=" + sameIndex
                        + " context=" + Integer.toHexString(System.identityHashCode(context))
                        + " thread=" + Thread.currentThread().getName());
                if (sameIndex)
                {
                    if (traceMainNode)
                        Global.tempLog("bsl-main-node-index", "module=" + context.getModuleUri()
                            + " entireIndexUnchanged=true thread=" + Thread.currentThread().getName());
                    return new IndexDelta(Set.of(), true);
                }

                var deserialize = ExportMethodTypeProvider.class.getDeclaredMethod("deserializeInfos", DataInput.class, String.class);
                deserialize.setAccessible(true);
                String project = context.getModuleUri().segment(1);
                var oldMethods = deserializeIndex(provider, deserialize, previous, project);
                var newMethods = deserializeIndex(provider, deserialize, current, project);
                if (traceMainNode)
                {
                    for (Object variant : java.util.stream.Stream.concat(oldMethods.keySet().stream(),
                        newMethods.keySet().stream()).distinct().toList())
                    {
                        if (variant instanceof String key && key.startsWith("ГлавныйУзел$"))
                        {
                            Object old = oldMethods.get(key);
                            Object next = newMethods.get(key);
                            var hex = java.util.HexFormat.of();
                            Global.tempLog("bsl-main-node-index", "module=" + context.getModuleUri() + " method="
                                + key + " before=" + (old == null ? "missing" : hex.formatHex(serializedReturn(old)))
                                + " after=" + (next == null ? "missing" : hex.formatHex(serializedReturn(next)))
                                + " thread=" + Thread.currentThread().getName());
                        }
                    }
                }
                Set<String> changed = new HashSet<>();
                Set<String> sameReturnType = new TreeSet<>();
                ReturnIndexShape shape = null;
                for (var entry : newMethods.entrySet())
                {
                    if (monitor.isCanceled())
                        return null;
                    String key = (String)entry.getKey();
                    Object old = oldMethods.get(key);
                    Object next = entry.getValue();
                    if (old == null)
                    {
                        changed.add(key);
                        if (traceRestart)
                            logRestartDelta(modulePath, key, null, serializedReturn(next));
                    }
                    else if (!Arrays.equals(serializedReturn(old), serializedReturn(next)))
                    {
                        if (shape == null)
                            shape = new ReturnIndexShape(old.getClass());
                        byte[] previousReturn = shape.normalizedReturn(old);
                        byte[] currentReturn = shape.normalizedReturn(next);
                        if (Arrays.equals(previousReturn, currentReturn))
                            sameReturnType.add(key);
                        else
                        {
                            changed.add(key);
                            if (traceRestart)
                                logRestartDelta(modulePath, key, previousReturn, currentReturn);
                        }
                    }
                }
                if (traceRestart)
                {
                    for (var entry : oldMethods.entrySet())
                        if (!newMethods.containsKey(entry.getKey()))
                            logRestartDelta(modulePath, (String)entry.getKey(), serializedReturn(entry.getValue()), null);
                    Global.tempLog(RESTART_LOG, "module=" + modulePath + " previousMethods=" + oldMethods.size()
                        + " currentMethods=" + newMethods.size() + " returnChanged=" + changed.size()
                        + " sameReturnType=" + sameReturnType);
                }
                Global.tempLog(LOG, "index-delta module=" + context.getModuleUri() + " sameReturnType=" + sameReturnType
                    + " returnChanged=" + changed.size());
                return new IndexDelta(changed, false);
            }
            catch (IOException | ReflectiveOperationException | RuntimeException | LinkageError failure)
            {
                Global.tempLogException(LOG, "previous-index module=" + context.getModuleUri(), failure);
                return null;
            }
        }

        private static void logRestartDelta(String modulePath, String method, byte[] previous, byte[] current)
        {
            var hex = java.util.HexFormat.of();
            Global.tempLog(RESTART_LOG, "module=" + modulePath + " method=" + method
                + " before=" + (previous == null ? "missing" : hex.formatHex(previous))
                + " after=" + (current == null ? "missing" : hex.formatHex(current)));
        }

        private static Map<?, ?> deserializeIndex(ExportMethodTypeProvider provider, java.lang.reflect.Method deserialize,
            byte[] data, String project) throws ReflectiveOperationException
        {
            return data.length == 0 ? Map.of()
                : (Map<?, ?>)deserialize.invoke(provider, new DataInputStream(new ByteArrayInputStream(data)), project);
        }

        private static byte[] serializedReturn(Object method) throws IOException, ReflectiveOperationException
        {
            var serialize = method.getClass().getDeclaredMethod("serializeReturnTypes", DataOutput.class);
            serialize.setAccessible(true);
            var buffer = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(buffer))
            {
                serialize.invoke(method, out);
            }
            return buffer.toByteArray();
        }

        /**
         * Сравнивает копии, прочитанные десериализатором EDT. Координаты перехода и порядок вариантов
         * типа не влияют на результат, порядок и имена полей структуры сохраняются.
         */
        private static final class ReturnIndexShape
        {
            private final Field simpleTypeUri = field(indexClass("SimpleTypeContainer"), "uri");
            private final Field properties = field(indexClass("StructureTypeContainer"), "derivedProperties");
            private final Field extendedElements = field(indexClass("ExtendedCollectionTypeContainer"), "collectionTypes");
            private final Field valueListElements = field(indexClass("ValueListTypeContainer"), "collectionTypes");
            private final Field mapKeys = field(indexClass("MapTypeContainer"), "keyTypes");
            private final Field mapValues = field(mapKeys.getDeclaringClass(), "valueTypes");
            private final Field returns;
            private final Field serializer;
            private final java.lang.reflect.Method serializeType;

            private record EncodedType(Object type, byte[] bytes) {}

            ReturnIndexShape(Class<?> methodTypes) throws ReflectiveOperationException
            {
                returns = field(methodTypes, "returnTypes");
                serializer = field(methodTypes, "serializer");
                serializeType = serializer.getType().getDeclaredMethod("serialize", indexClass("ITypeContainer"),
                    int.class, DataOutput.class);
                serializeType.setAccessible(true);
            }

            byte[] normalizedReturn(Object method) throws IOException, ReflectiveOperationException
            {
                normalize((Collection<?>)returns.get(method), serializer.get(method));
                return serializedReturn(method);
            }

            @SuppressWarnings("unchecked")
            private void normalize(Collection<?> types, Object typeSerializer) throws IOException, ReflectiveOperationException
            {
                if (types == null)
                    return;
                for (Object type : types)
                {
                    if (simpleTypeUri.getDeclaringClass().isInstance(type))
                    {
                        URI uri = (URI)simpleTypeUri.get(type);
                        simpleTypeUri.set(type, BslDocCommentComputedTypes.canonicalPlatformTypeUri(uri));
                    }
                    else if (properties.getDeclaringClass().isInstance(type))
                    {
                        var fields = (List<Triple<String, Collection<?>, Object>>)properties.get(type);
                        for (var it = fields.listIterator(); it.hasNext();)
                        {
                            var field = it.next();
                            normalize(field.getSecond(), typeSerializer);
                            if (field.getThird() != null)
                                it.set(Tuples.create(field.getFirst(), field.getSecond(), null));
                        }
                    }
                    else if (mapKeys.getDeclaringClass().isInstance(type))
                    {
                        normalize((Collection<?>)mapKeys.get(type), typeSerializer);
                        normalize((Collection<?>)mapValues.get(type), typeSerializer);
                    }
                    else if (extendedElements.getDeclaringClass().isInstance(type))
                        normalize((Collection<?>)extendedElements.get(type), typeSerializer);
                    else if (valueListElements.getDeclaringClass().isInstance(type))
                        normalize((Collection<?>)valueListElements.get(type), typeSerializer);
                }
                if (types.size() > 1)
                    normalizeAlternatives((Collection<Object>)types, typeSerializer);
            }

            private void normalizeAlternatives(Collection<Object> types, Object typeSerializer)
                throws IOException, ReflectiveOperationException
            {
                var ordered = new ArrayList<EncodedType>(types.size());
                var buffer = new ByteArrayOutputStream();
                try (var out = new DataOutputStream(buffer))
                {
                    for (Object type : types)
                    {
                        serializeType.invoke(typeSerializer, type, 0, out);
                        ordered.add(new EncodedType(type, buffer.toByteArray()));
                        buffer.reset();
                    }
                }
                ordered.sort((first, second) -> Arrays.compareUnsigned(first.bytes(), second.bytes()));
                types.clear();
                byte[] previous = null;
                for (EncodedType type : ordered)
                {
                    if (!Arrays.equals(previous, type.bytes()))
                        types.add(type.type());
                    previous = type.bytes();
                }
            }

            private static Class<?> indexClass(String name) throws ClassNotFoundException
            {
                Class<?> provider = ExportMethodTypeProvider.class;
                return Class.forName(provider.getName() + "$" + name, false, provider.getClassLoader());
            }

            private static Field field(Class<?> owner, String name) throws NoSuchFieldException
            {
                var field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            }
        }

        private static void accept(Object context, Object publication)
        {
            if (!(context instanceof BslContextDef exported) || !(publication instanceof Object[] values)
                || !(values[0] instanceof CancelIndicator monitor)
                || monitor.isCanceled() || !ForeignModuleModel.isBslResource(exported.getModuleUri())
                || BslQueryResultTypes.openDocuments().isEmpty())
                return;
            URI module = exported.getModuleUri().trimFragment();
            try
            {
                Map<URI, Export> current = new HashMap<>();
                IndexDelta delta = values[1] instanceof IndexDelta compared ? compared : null;
                if (delta != null && delta.identical())
                    return;
                Set<URI> indexedChanges = delta == null ? null : new HashSet<>();
                for (var entry : exported.getMethods())
                    if (entry instanceof BslContextDefMethod method && method.isRetVal()
                        && method.getSourceUri() != null && method.getName() != null)
                    {
                        current.put(method.getSourceUri(), new Export(method.getName().toLowerCase(Locale.ROOT),
                            BslDocCommentComputedTypes.exportReturnFingerprint(method.getRetValType())));
                        if (delta != null && delta.changedKeys().contains(method.getName() + "$" + method.environments()))
                            indexedChanges.add(method.getSourceUri());
                    }
                if (!monitor.isCanceled())
                    published(module, current, indexedChanges);
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(LOG, "publication module=" + module, failure);
            }
        }

        private static synchronized void published(URI module, Map<URI, Export> current, Set<URI> indexedChanges)
        {
            Map<URI, Export> previous = KNOWN.put(module, current);
            Map<URI, String> changed = new LinkedHashMap<>();
            current.forEach((uri, entry) -> {
                if (indexedChanges != null ? indexedChanges.contains(uri) : previous == null || !entry.equals(previous.get(uri)))
                    changed.put(uri, entry.name());
            });
            if (previous != null)
                previous.forEach((uri, entry) -> {
                    if (!current.containsKey(uri))
                        changed.put(uri, entry.name());
                });
            Global.tempLog(LOG, "publication module=" + module + " exports=" + current.size()
                + " source=" + (indexedChanges == null ? "snapshot" : "index") + " changed=" + changed.keySet());
            PENDING.putAll(changed);
            if (!scheduled && !PENDING.isEmpty())
            {
                scheduled = true;
                REFRESH.schedule();
            }
        }

        private static void refresh(IProgressMonitor monitor)
        {
            Map<URI, String> changed;
            synchronized (PublishedReturns.class)
            {
                changed = new LinkedHashMap<>(PENDING);
                PENDING.clear();
            }
            try
            {
                Set<URI> exports = changed.keySet();
                Set<String> names = new java.util.HashSet<>(changed.values());
                Set<String> projects = new java.util.HashSet<>();
                exports.forEach(uri -> projects.add(uri.segment(1)));
                for (var document : BslQueryResultTypes.openDocuments())
                {
                    if (monitor.isCanceled())
                        break;
                    URI caller = document.getResourceURI();
                    if (!ForeignModuleModel.isBslResource(caller) || !projects.contains(caller.segment(1)))
                        continue;
                    try
                    {
                        long started = System.nanoTime();
                        Set<URI> used = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                            resource instanceof BslResource bsl && caller.equals(bsl.getURI())
                                ? BslStructureInsertCommentTypes.calledChangedExports(bsl, exports, names,
                                    monitor::isCanceled) : Set.of());
                        boolean matched = used != null && !used.isEmpty();
                        if (matched)
                            BslDocCommentComputedTypes.prepareLiveExportedCompositions(used, monitor::isCanceled);
                        boolean modify = matched && !monitor.isCanceled();
                        Set<URI> scope = modify ? document.internalModify(resource ->
                        {
                            if (!(resource instanceof BslResource bsl) || !caller.equals(bsl.getURI()))
                                return Set.<URI>of();
                            Set<URI> affected = BslStructureInsertCommentTypes.refreshCallsAfterExportIndex(bsl, exports,
                                names, monitor::isCanceled);
                            // EDT сама ставит проверку при выходе из internalModify.
                            BslXtextDocumentHook.prepareTypeRefreshValidation(document, affected);
                            return affected;
                        }) : Set.of();
                        Global.tempLog(LOG, "consumer module=" + caller + " updated=" + (scope != null && !scope.isEmpty())
                            + " validationScope=" + scope + " matched=" + matched + " internalModify=" + modify
                            + " refreshUs=" + (System.nanoTime() - started) / 1000);
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        Global.tempLogException(LOG, "consumer module=" + caller, failure);
                    }
                }
            }
            finally
            {
                synchronized (PublishedReturns.class)
                {
                    if (PENDING.isEmpty())
                        scheduled = false;
                    else
                        REFRESH.schedule();
                }
            }
        }
    }

    /**
     * Восстанавливает состав элементов коллекций данных формы и объединяет колонки таблиц одного свойства.
     */
    private static Object afterExportMethodTypes(Object[] args)
    {
        if (!(args[0] instanceof List<?> indexed) || !(args[1] instanceof BslContextDefMethod exported)
            || Boolean.TRUE.equals(EXPORT_REENTRY.get()))
            return args[0];
        EXPORT_REENTRY.set(Boolean.TRUE);
        try
        {
            if (BslDocCommentComputedTypes.traceExchangeReturn(exported.getName()))
                logIndexedExchangeReturn(indexed, exported);
            refineExportedTypes(indexed, exported);
            return args[0];
        }
        catch (RuntimeException ignored)
        {
            return args[0];
        }
        finally
        {
            EXPORT_REENTRY.remove();
        }
    }

    private static void logIndexedExchangeReturn(List<?> indexed, BslContextDefMethod exported)
    {
        List<List<String>> fieldTypes = new ArrayList<>();
        for (Object item : indexed)
        {
            if (!(item instanceof Type type) || type.eIsProxy() || type.getContextDef() == null)
                continue;
            for (Property property : type.getContextDef().getProperties())
                if ("ОбработкаТранспортаСообщенийОбмена".equalsIgnoreCase(property.getName()))
                    fieldTypes.add(property.getTypes().stream().map(McoreUtil::getTypeName).toList());
        }
        Global.tempLog("bsl-exchange-return-refresh", "index module=" + exported.getSourceUri()
            + " method=" + exported.getName() + " variants=" + indexed.size() + " fieldTypes=" + fieldTypes);
    }

    /**
     * Таблицы значений одного свойства (и одноимённые свойства альтернативных структур) становятся одной.
     * Живую модель с ресурсом не меняет.
     */
    private static void refineExportedTypes(Iterable<?> types, EObject context)
    {
        mergeLevel(types, context, Collections.newSetFromMap(new IdentityHashMap<>()), 0);
    }

    private static void mergeLevel(Iterable<?> types, EObject context, Set<EObject> seen, int depth)
    {
        if (types == null || depth > 5)
            return;
        List<Type> owned = new ArrayList<>();
        for (Object item : types)
        {
            Type type = asType(item, context);
            if (type == null || type.getContextDef() == null || !seen.add(type))
                continue;
            if (type.eResource() != null)
            {
                for (Property property : type.getContextDef().getProperties())
                    mergeLevel(property.getTypes(), context, seen, depth + 1);
                continue;
            }
            BslDocCommentTypeMerge.restoreExportedCollectionElements(type, context);
            owned.add(type);
        }
        Map<String, List<Property>> sameName = new LinkedHashMap<>();
        for (Type type : owned)
            for (Property property : type.getContextDef().getProperties())
            {
                if (property.eResource() != null || property.getName() == null)
                    continue;
                sameName.computeIfAbsent(property.getName().toLowerCase(Locale.ROOT), key -> new ArrayList<>()).add(property);
            }
        for (List<Property> properties : sameName.values())
        {
            List<Type> tables = new ArrayList<>();
            for (Property property : properties)
                for (TypeItem item : property.getTypes())
                {
                    Type table = asType(item, context);
                    if (table != null && "ValueTable".equals(McoreUtil.getTypeName(table))) //$NON-NLS-1$
                        tables.add(table);
                }
            Type combined = tables.size() < 2 ? null : combineValueTables(tables, context);
            if (combined != null)
            {
                boolean placed = false;
                for (Property property : properties)
                {
                    if (valueTableCount(property, context) == 0)
                        continue;
                    Type target = placed ? (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(combined) : combined;
                    placed = true;
                    replaceValueTables(property, target, context);
                }
            }
            for (Property property : properties)
            {
                Iterable<?> nested = combined != null && valueTableCount(property, context) > 0
                    ? List.of(combined) : property.getTypes();
                mergeLevel(nested, context, seen, depth + 1);
            }
        }
    }

    private static int valueTableCount(Property property, EObject context)
    {
        int count = 0;
        for (TypeItem item : property.getTypes())
        {
            Type table = asType(item, context);
            if (table != null && "ValueTable".equals(McoreUtil.getTypeName(table))) //$NON-NLS-1$
                count++;
        }
        return count;
    }

    /** Копия самой полной таблицы плюс колонки остальных. {@code null} — строка осталась общим объектом платформы. */
    private static Type combineValueTables(List<Type> tables, EObject context)
    {
        Type primary = tables.get(0);
        int best = rowPropertyNames(primary).length();
        for (int i = 1; i < tables.size(); i++)
        {
            int length = rowPropertyNames(tables.get(i)).length();
            if (length > best)
            {
                best = length;
                primary = tables.get(i);
            }
        }
        Type copy = (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(primary);
        Type row = ownedRow(copy);
        if (row == null || row.getContextDef() == null || row.getContextDef().eResource() != null)
            return null;
        Type columns = columnCollection(copy);
        BslQueryResultTypes.stripColumnNameTemplate(row);
        BslQueryResultTypes.stripColumnNameTemplate(columns);
        Set<String> present = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Property property : row.getContextDef().getProperties())
            if (property.getName() != null)
                present.add(property.getName());
        for (Type table : tables)
        {
            Type sourceRow = rowOf(table, context);
            if (sourceRow == null || sourceRow.getContextDef() == null)
                continue;
            for (Property property : sourceRow.getContextDef().getProperties())
            {
                if (property.getName() == null || BslLiteralValues.isPropertyNameTemplate(property)
                    || !present.add(property.getName()))
                    continue;
                DerivedProperty added = copyColumn(property, context);
                row.getContextDef().getProperties().add(added);
                if (columns != null && columns.getContextDef() != null && columns.eResource() == null
                    && org.eclipse.emf.ecore.util.EcoreUtil.isAncestor(copy, columns))
                    columns.getContextDef().getProperties().add(columnMember(added, columns));
            }
        }
        return copy;
    }

    private static Type ownedRow(Type table)
    {
        Type row = rowOf(table, table);
        if (row == null)
            return null;
        if (org.eclipse.emf.ecore.util.EcoreUtil.isAncestor(table, row) && row.eResource() == null)
            return row;
        Type copy = (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(row);
        com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
        def.getTypes().add(copy);
        table.setCollectionElementTypes(def);
        return copy.eResource() == null ? copy : null;
    }

    private static Type rowOf(Type table, EObject context)
    {
        TypeContainer elements = table.getCollectionElementTypes();
        if (elements == null)
            return null;
        for (TypeItem item : elements.allTypes())
        {
            Type row = asType(item, context);
            if (row != null && row.getContextDef() != null)
                return row;
        }
        return null;
    }

    private static Type columnCollection(Type table)
    {
        TypeContainer container = com._1c.g5.v8.dt.bsl.typesystem.ValueTableDynamicContextDefProvider
            .getColumnCollectionType(table);
        if (container == null || container.allTypes().isEmpty() || !(container.allTypes().get(0) instanceof Type columns))
            return null;
        if (org.eclipse.emf.ecore.util.EcoreUtil.isAncestor(table, columns) && columns.eResource() == null)
            return columns;
        Type copy = (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(
            columns.eIsProxy() ? asType(columns, table) : columns);
        if (copy == null || copy.eResource() != null || table.getContextDef() == null)
            return null;
        com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
        def.getTypes().add(copy);
        for (Property property : table.getContextDef().getProperties())
            if ("Columns".equals(property.getName())) //$NON-NLS-1$
                property.setTypeContainer(def);
        return copy;
    }

    private static DerivedProperty copyColumn(Property source, EObject context)
    {
        DerivedProperty copy = McoreFactory.eINSTANCE.createDerivedProperty();
        copy.setName(source.getName());
        copy.setNameRu(source.getNameRu() == null ? source.getName() : source.getNameRu());
        copy.setReadable(true);
        copy.setWritable(true);
        com._1c.g5.v8.dt.mcore.TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
        for (TypeItem item : source.getTypes())
        {
            Type resolved = asType(item, context);
            if (resolved != null)
            {
                try
                {
                    types.getTypes().add((TypeItem)EcoreUtil.copy(resolved));
                }
                catch (RuntimeException ignored)
                {
                    // Тип колонки не копируется — колонка остаётся без типа, имя сохраняется.
                }
            }
        }
        copy.setTypeContainer(types);
        if (source instanceof DerivedProperty derived && derived.getSource() != null)
            copy.setSource(derived.getSource());
        return copy;
    }

    private static DerivedProperty columnMember(DerivedProperty column, Type columns)
    {
        DerivedProperty member = EcoreUtil.copy(column);
        TypeItem sample = null;
        for (Property property : columns.getContextDef().getProperties())
            if (!property.getTypes().isEmpty())
            {
                sample = property.getTypes().get(0);
                break;
            }
        if (sample != null)
        {
            com._1c.g5.v8.dt.mcore.TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
            EObject resolved = sample.eIsProxy() ? EcoreUtil.resolve(sample, columns) : sample;
            if (resolved instanceof TypeItem typeItem && !typeItem.eIsProxy())
                types.getTypes().add((TypeItem)EcoreUtil.copy(typeItem));
            member.setTypeContainer(types);
        }
        member.setWritable(false);
        return member;
    }

    private static void replaceValueTables(Property property, Type table, EObject context)
    {
        com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
        boolean placed = false;
        for (TypeItem item : new ArrayList<>(property.getTypes()))
        {
            Type type = asType(item, context);
            if (type != null && "ValueTable".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
            {
                if (!placed)
                {
                    def.getTypes().add(table);
                    placed = true;
                }
                continue;
            }
            if (item.eIsProxy())
                continue;
            def.getTypes().add(item);
        }
        if (!placed)
            def.getTypes().add(table);
        property.setTypeContainer(def);
    }

    private static Type asType(Object item, EObject context)
    {
        if (!(item instanceof TypeItem typeItem))
            return null;
        EObject resolved = typeItem;
        if (typeItem.eIsProxy() && context != null && context.eResource() != null)
        {
            EObject next = EcoreUtil.resolve(typeItem, context);
            if (next != null)
                resolved = next;
        }
        return resolved instanceof Type type && !type.eIsProxy() ? type : null;
    }

    private static String rowPropertyNames(Type table)
    {
        TreeSet<String> columns = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (table.getCollectionElementTypes() == null)
            return ""; //$NON-NLS-1$
        for (TypeItem rowItem : table.getCollectionElementTypes().allTypes())
        {
            if (!(rowItem instanceof Type row) || row.eIsProxy() || row.getContextDef() == null)
                continue;
            for (Property property : row.getContextDef().getProperties())
                if (property.getName() != null)
                    columns.add(property.getName());
        }
        return String.join(",", columns); //$NON-NLS-1$
    }

    private static Object afterBinaryTypes(Object[] args)
    {
        BinaryExpression expression = (BinaryExpression)args[1];
        // Штатный _compute уже вычислил левую часть выражения.
        @SuppressWarnings("unchecked")
        List<TypeItem> left = (List<TypeItem>)args[0];
        if (expression.getOperation() == BinaryOperation.MINUS)
            return subtractionTypes(left, expression, (TypesComputer)args[3], (Environments)args[4],
                (IRuntimeVersionSupport)args[2]);
        if (expression.getOperation() != BinaryOperation.PLUS)
            return left;

        // Для пустой левой части или Arbitrary EDT теряет строковый вариант.
        boolean unknown = left.isEmpty();
        for (TypeItem item : left)
        {
            String name = McoreUtil.getTypeName(item);
            unknown |= name == null || "Arbitrary".equals(name); //$NON-NLS-1$
        }
        if (!unknown)
            return args[0];
        List<TypeItem> result = new ArrayList<>(left);
        IEObjectProvider provider = typeProvider(expression, (IRuntimeVersionSupport)args[2]);
        for (String name : List.of("Number", "String")) //$NON-NLS-1$ //$NON-NLS-2$
            if (result.stream().noneMatch(item -> name.equals(McoreUtil.getTypeName(item))))
                result.addAll(BslUtil.getTypeByName(name, provider));
        return result;
    }

    private static List<TypeItem> subtractionTypes(List<TypeItem> left, BinaryExpression expression,
        TypesComputer computer, Environments environments, IRuntimeVersionSupport versions)
    {
        if (left.stream().noneMatch(BslTypesComputerHook::isDate))
            return left;

        List<TypeItem> right = computer.computeTypes(expression.getRight(), environments);
        if (right.stream().noneMatch(BslTypesComputerHook::isDate))
            return left;

        // Для вычитания EDT выводит Number из пустого набора или из любого типа кроме Date.
        if (right.stream().allMatch(BslTypesComputerHook::isDate))
            return left.stream().filter(item -> !isDate(item)).toList();

        List<TypeItem> result = new ArrayList<>(left);
        if (left.stream().allMatch(BslTypesComputerHook::isDate))
            result.addAll(BslUtil.getTypeByName("Number", typeProvider(expression, versions))); //$NON-NLS-1$
        return result;
    }

    private static boolean isDate(TypeItem item)
    {
        return "Date".equals(McoreUtil.getTypeName(item)); //$NON-NLS-1$
    }

    private static IEObjectProvider typeProvider(BinaryExpression expression, IRuntimeVersionSupport versions)
    {
        Version version = versions.getRuntimeVersionOrDefault(expression, Version.LATEST);
        return IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
    }

    /**
     * Возврат метода EDT → Function({результат, аргумент 1, versionSupport, this, аргумент 2}).
     * Для бинарного выражения перехватывается результат штатного computeTypes левой части.
     * У метода с единственным аргументом последний элемент массива — null.
     */
    static byte[] transformReturnCallback(String className, byte[] bytes, String method, String descriptor,
        String callback)
    {
        return transformReturnCallback(className, bytes, method, descriptor, callback, 1);
    }

    static byte[] transformReturnCallback(String className, byte[] bytes, String method, String descriptor,
        String callback, int contextSlot)
    {
        String owner = className.replace('.', '/');
        String cast = org.objectweb.asm.Type.getReturnType(descriptor).getInternalName();
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (!method.equals(name) || !descriptor.equals(desc))
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String calledOwner, String calledName,
                        String calledDescriptor, boolean isInterface)
                    {
                        super.visitMethodInsn(opcode, calledOwner, calledName, calledDescriptor, isInterface);
                        if (CALLBACK.equals(callback) && owner.equals(calledOwner)
                            && "computeTypes".equals(calledName) //$NON-NLS-1$
                            && "(Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(calledDescriptor)) //$NON-NLS-1$
                            emitCallback();
                    }

                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN && !CALLBACK.equals(callback))
                            emitCallback();
                        super.visitInsn(opcode);
                    }

                    private void emitCallback()
                    {
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        super.visitLdcInsn(callback);
                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                        super.visitInsn(Opcodes.SWAP);
                        super.visitInsn(Opcodes.ICONST_5);
                        super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                        super.visitInsn(Opcodes.DUP_X1);
                        super.visitInsn(Opcodes.SWAP);
                        super.visitInsn(Opcodes.ICONST_0);
                        super.visitInsn(Opcodes.SWAP);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_1);
                        super.visitVarInsn(Opcodes.ALOAD, contextSlot);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_2);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(Opcodes.GETFIELD, owner, "versionSupport", "Lcom/_1c/g5/v8/dt/platform/version/IRuntimeVersionSupport;"); //$NON-NLS-1$ //$NON-NLS-2$
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_3);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_4);
                        if (org.objectweb.asm.Type.getArgumentTypes(descriptor).length > 1)
                            super.visitVarInsn(Opcodes.ALOAD, 2);
                        else
                            super.visitInsn(Opcodes.ACONST_NULL);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        super.visitTypeInsn(Opcodes.CHECKCAST, cast);
                        touched.set(true);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static final class ComputerTransformer implements ClassFileTransformer
    {
        @Override
        public byte[] transform(ClassLoader loader, String name, Class<?> redefining, ProtectionDomain domain, byte[] bytes)
        {
            if (!TARGET.replace('.', '/').equals(name))
                return null;
            byte[] binary = transformReturnCallback(TARGET, bytes, "_compute", DESCRIPTOR, CALLBACK); //$NON-NLS-1$
            byte[] exported = transformReturnCallback(TARGET, binary != null ? binary : bytes, "_compute", //$NON-NLS-1$
                EXPORT_DESCRIPTOR, EXPORT_CALLBACK);
            return exported != null ? exported : binary;
        }
    }
}
