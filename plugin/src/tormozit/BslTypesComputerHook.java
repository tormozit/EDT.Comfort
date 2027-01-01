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
import java.nio.ByteBuffer;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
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
import com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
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
    private static final String INDEX_TRACE_MODULE = "/CommonModules/УправлениеДоступомСлужебный/Module.bsl";
    private static final String RETURN_TRACE_LOG = "bsl-export-return-origin";
    private static final Set<String> FORM_ASSIGNMENT_RETURNS = Set.of("ПрочитатьДанныеИзБезопасногоХранилища",
        "АдресВнешнегоАнонимногоИнтерфейсаУСП", "АдресПочтыАбонентаДляИнтеграцииСУСП", "КодРегистрацииВУСП",
        "ДанныеНастроекИнтеграцииСУСП", "ЭтоПланОбменаXDTO", "КонтактнаяИнформацияВJSON");
    private static final Set<String> TRACED_RETURNS = Set.of("СинтаксисЯзыка", "СимволыЯзыка", "СимволыЦифр",
        "ОперацииЯзыка", "СловаЯзыка", "ТипыТаблиц", "РазобранноеОграничение", "СтруктураОграничения",
        "ПостоянныеВидыОграниченийПравОбъектовМетаданных");
    private static final String DESCRIPTOR =
        "(Lcom/_1c/g5/v8/dt/bsl/model/BinaryExpression;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
    private static final String EXPORT_DESCRIPTOR =
        "(Lcom/_1c/g5/v8/dt/mcore/Method;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
    private static final AtomicBoolean installed = new AtomicBoolean();
    private static final ThreadLocal<Boolean> EXPORT_REENTRY = new ThreadLocal<>();

    private BslTypesComputerHook() {}

    static void traceInitialFunctionReturn(com._1c.g5.v8.dt.bsl.model.Function function, Environments environments,
        List<TypeItem> types, String stage)
    {
        if (!TRACED_RETURNS.contains(function.getName()) || !(function.eResource() instanceof BslResource resource)
            || resource.isLinkedBatch() || !tracedModule(resource.getURI()))
            return;
        try
        {
            var state = function.getFinalReturnState();
            boolean normal = state != null && state.get(TypeSystemMode.NORMAL) != null;
            boolean light = state != null && state.get(TypeSystemMode.LIGHT) != null;
            Global.tempLog(RETURN_TRACE_LOG, "module=" + resource.getURI()
                + " resource=" + Integer.toHexString(System.identityHashCode(resource)) + " method=" + function.getName()
                + " stage=" + stage + " environments=" + environments + " linkedBatch=false"
                + " normal=" + normal + " light=" + light + " preferredMode=" + (light ? "LIGHT" : "NORMAL")
                + " thread=" + Thread.currentThread().getName() + " " + returnShape(types));
        }
        catch (RuntimeException | LinkageError failure)
        {
            Global.tempLogException(RETURN_TRACE_LOG, "stage=" + stage + " method=" + function.getName(), failure);
        }
    }

    private static boolean tracedModule(URI module)
    {
        String path = module == null ? null : module.toPlatformString(true);
        return path != null && path.endsWith(INDEX_TRACE_MODULE);
    }

    private static String returnShape(List<TypeItem> types)
    {
        return "variants=" + types.size() + " names=" + types.stream().map(McoreUtil::getTypeName).toList()
            + " signature=" + BslDocCommentComputedTypes.exportReturnFingerprint(types);
    }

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
        System.getProperties().put("tormozit.formAttributeAssignment.traceRightTypes",
            (BiConsumer<Object, Object>) BslTypesComputerHook::traceFormAttributeAssignment);
        registerIndexPublicationHook();
        if (Boolean.TRUE.equals(System.getProperties().get("tormozit.typeComputation.early"))) //$NON-NLS-1$
        {
            return;
        }
        boolean ok = BslDocCommentDescriptionFix.registerExtraTransformer(new ComputerTransformer(), TARGET);
        if (!ok)
            installed.set(false);
    }

    private static void traceFormAttributeAssignment(Object statement, Object valueTypes)
    {
        if (!(statement instanceof SimpleStatement assignment) || !(assignment.eResource() instanceof BslResource resource)
            || resource.getURI() == null || !resource.getURI().isPlatformResource())
            return;
        var uri = resource.getURI();
        int segments = uri.segmentCount();
        if (segments < 4 || !"Module.bsl".equals(uri.lastSegment()))
            return;
        String form = URI.decode(uri.segment(segments - 2));
        int targetLine = switch (form)
        {
            case "ФормаВводаКодаПользователя", "ФормаПодключенияКСлужбеПоддержки" -> 0;
            case "НастройкаДоступаКСервисуMorpher" -> 16;
            case "СведенияОВладельцеСертификата" -> 466;
            case "НастройкаПодключения" -> 1733;
            case "НастройкаСинхронизации" -> 821;
            case "Форма" -> segments > 4 && "ГрупповоеИзменениеРеквизитов".equals(URI.decode(uri.segment(segments - 4)))
                ? 888 : -1;
            default -> -1;
        };
        if (targetLine < 0)
            return;
        try
        {
            var node = NodeModelUtils.findActualNodeFor(assignment);
            int line = node == null ? -1 : node.getStartLine();
            if (targetLine > 0 && targetLine != line)
                return;
            var names = valueTypes instanceof List<?> list
                ? list.stream().filter(TypeItem.class::isInstance).map(TypeItem.class::cast).map(McoreUtil::getTypeName).toList()
                : List.of();
            Global.tempLog("bsl-form-attribute-assignment", "module=" + uri + " line=" + line
                + " projectValidation=" + BslLiteralValues.isProjectValidation(resource) + " linkedBatch=" + resource.isLinkedBatch()
                + " types=" + names + " thread=" + Thread.currentThread().getName());
        }
        catch (RuntimeException | LinkageError failure)
        {
            Global.tempLogException("bsl-form-attribute-assignment", "module=" + uri, failure);
        }
    }

    static byte[] exportIndexSignature(ExportMethodTypeProvider provider, URI module, InputStream index,
        CancelIndicator monitor) throws ReflectiveOperationException, IOException, NoSuchAlgorithmException
    {
        return PublishedReturns.indexSignature(provider, module, new DataInputStream(index), monitor);
    }

    private static void registerIndexPublicationHook()
    {
        String target = ExportMethodTypeProvider.class.getName();
        String earlyStatus = "tormozit.typeComputation.early." + target;
        if (Boolean.TRUE.equals(System.getProperties().get(earlyStatus)))
            return;
        BslDocCommentDescriptionFix.registerExtraTransformer(new ClassFileTransformer()
        {
            @Override
            public byte[] transform(ClassLoader loader, String name, Class<?> redefinedClass,
                ProtectionDomain domain, byte[] bytes)
            {
                if (redefinedClass != ExportMethodTypeProvider.class)
                    return null;
                return tormozit.early.Activator.weaveExportIndexPublication(bytes);
            }
        }, target);
    }

    static void refreshEditorExportPresence(Map<URI, String> changed)
    {
        Map<URI, String> names = new LinkedHashMap<>();
        changed.forEach((uri, name) -> names.put(uri, name.toLowerCase(Locale.ROOT)));
        PublishedReturns.enqueue(names);
    }

    private static final class PublishedReturns
    {
        private static final Map<URI, Map<URI, Export>> KNOWN = new HashMap<>();
        private static final Map<URI, String> PENDING = new LinkedHashMap<>();
        private static final String INDEX_TRACE_LOG = "bsl-export-index-difference";
        private static final Job REFRESH = BackgroundJobsStatusLineHook.showSlowTypeJob(
            Job.createSystem("Комфорт: обновление типов из экспортного индекса", PublishedReturns::refresh), null);
        private static boolean scheduled;

        private record Export(String name, String indexSignature, String typeShape) {}

        private record IndexDelta(Set<String> changedKeys, Map<String, String> returnSignatures,
            Map<String, String> previousReturnSignatures, boolean identical, byte[] draftBaseline, boolean draftRestored)
        {
            IndexDelta(Set<String> changedKeys, Map<String, String> returnSignatures,
                Map<String, String> previousReturnSignatures, boolean identical)
            {
                this(changedKeys, returnSignatures, previousReturnSignatures, identical, null, false);
            }
        }

        private static IndexDelta storeIndex(Object[] args)
        {
            long compareStarted = System.nanoTime();
            IndexDelta delta = indexDelta(args);
            long compareNs = System.nanoTime() - compareStarted;
            boolean write = delta == null || !delta.identical();
            URI module = args[2] instanceof BslContextDef context ? context.getModuleUri() : null;
            Global.tempLog("bsl-export-index-store", "module=" + module
                + " write=" + write + " compared=" + (delta != null)
                + " compareUs=" + compareNs / 1_000 + " thread=" + Thread.currentThread().getName()
                + " cacheByDepth=" + System.getProperties().get("tormozit.export.typeCacheByDepth")
                + " changedReturnKeys=" + (delta == null ? "-" : delta.changedKeys()));
            if (write)
            {
                long writeStarted = System.nanoTime();
                boolean written = false;
                try
                {
                    ((IBmBlob)args[1]).setContent((String)args[5], (InputStream)args[3]);
                    written = true;
                }
                finally
                {
                    Global.tempLog("bsl-export-index-store", "module=" + module + " phase=write"
                        + " elapsedUs=" + (System.nanoTime() - writeStarted) / 1_000 + " written=" + written
                        + " thread=" + Thread.currentThread().getName());
                }
            }
            if (module != null && delta != null && delta.draftBaseline() != null)
                BslXtextDocumentHook.openingDraftIndexCompared(module.trimFragment(), delta.draftBaseline(),
                    delta.draftRestored());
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
            URI module = context.getModuleUri().trimFragment();
            boolean traceIndex = tracedModule(module);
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
                // У нового BLOB нулевая длина тоже возможна, но EDT ещё должна задать его тип.
                if (previous.length == 0 && current.length == 0 && args[5].equals(blob.getType()))
                {
                    Global.tempLog("bsl-export-index-store", "module=" + module + " emptyIndexReused=true");
                    return new IndexDelta(Set.of(), Map.of(), Map.of(), true);
                }
                if (traceIndex)
                {
                    traceContextReturns(context, module);
                    IndexWireTrace.compare(provider, module, previous, current);
                }
                boolean traceMainNode = context.getModuleUri().trimFragment().toPlatformString(true)
                    .endsWith("/CommonModules/ОбменДаннымиСервер/Module.bsl");
                // Нулевой размер бывает и у только что созданного BLOB. Сохраняем его тип штатно.
                boolean sameIndex = previous.length != 0 && Arrays.equals(previous, current);
                byte[] baseline = BslXtextDocumentHook.openingDraftIndex(module);
                if (baseline == null && previous.length != 0 && !sameIndex
                    && BslXtextDocumentHook.needsOpeningDraftIndex(module))
                {
                    byte[] signature = indexSignature(provider, module, previous, monitor);
                    if (signature != null)
                        baseline = BslXtextDocumentHook.rememberOpeningDraftIndex(module, signature);
                }
                if (sameIndex)
                {
                    if (traceMainNode)
                        Global.tempLog("bsl-main-node-index", "module=" + context.getModuleUri()
                            + " entireIndexUnchanged=true thread=" + Thread.currentThread().getName());
                    if (!needsTypeBaseline(module))
                        return withDraftComparison(new IndexDelta(Set.of(), Map.of(), Map.of(), true),
                            provider, module, baseline, previous, monitor);
                }

                var deserialize = ExportMethodTypeProvider.class.getDeclaredMethod("deserializeInfos", DataInput.class, String.class);
                deserialize.setAccessible(true);
                String project = context.getModuleUri().segment(1);
                var newMethods = deserializeIndex(provider, deserialize, current, project);
                var oldMethods = sameIndex ? newMethods : deserializeIndex(provider, deserialize, previous, project);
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
                IndexDelta delta = compareIndex(oldMethods, newMethods, monitor);
                if (traceIndex)
                    Global.tempLog(INDEX_TRACE_LOG, "module=" + module + " normalizedReturnChanges="
                        + (delta == null ? "canceled" : delta.changedKeys()));
                return withDraftComparison(delta, provider, module, baseline,
                    delta != null && delta.identical() ? previous : current, monitor);
            }
            catch (IOException | ReflectiveOperationException | NoSuchAlgorithmException | RuntimeException | LinkageError failure)
            {
                if (traceIndex)
                    Global.tempLogException(INDEX_TRACE_LOG, "compare failed module=" + module, failure);
                if (BslXtextDocumentHook.needsOpeningDraftIndex(module)
                    || BslXtextDocumentHook.openingDraftIndex(module) != null)
                    Global.tempLogException("bsl-opening-index-restore", "compare failed module=" + module, failure);
                return null;
            }
        }

        private static boolean needsTypeBaseline(URI module)
        {
            synchronized (PublishedReturns.class)
            {
                if (KNOWN.containsKey(module))
                    return false;
            }
            return !BslQueryResultTypes.openDocuments(module).isEmpty();
        }

        private static IndexDelta withDraftComparison(IndexDelta delta, ExportMethodTypeProvider provider,
            URI module, byte[] baseline, byte[] effective, CancelIndicator monitor)
            throws ReflectiveOperationException, IOException, NoSuchAlgorithmException
        {
            if (delta == null || baseline == null)
                return delta;
            boolean restored = Arrays.equals(baseline, indexSignature(provider, module, effective, monitor));
            Global.tempLog("bsl-opening-index-restore", "module=" + module + " restored=" + restored);
            return new IndexDelta(delta.changedKeys(), delta.returnSignatures(), delta.previousReturnSignatures(),
                delta.identical(), baseline, restored);
        }

        private static byte[] indexSignature(ExportMethodTypeProvider provider, URI module, byte[] index,
            CancelIndicator monitor) throws ReflectiveOperationException, IOException, NoSuchAlgorithmException
        {
            return indexSignature(provider, module, new DataInputStream(new ByteArrayInputStream(index)), monitor);
        }

        private static byte[] indexSignature(ExportMethodTypeProvider provider, URI module, DataInput index,
            CancelIndicator monitor) throws ReflectiveOperationException, IOException, NoSuchAlgorithmException
        {
            var deserialize = ExportMethodTypeProvider.class.getDeclaredMethod("deserializeInfos", DataInput.class, String.class);
            deserialize.setAccessible(true);
            var methods = (Map<?, ?>)deserialize.invoke(provider, index, module.segment(1));
            var digest = MessageDigest.getInstance("SHA-256");
            try (var out = new DataOutputStream(new DigestOutputStream(java.io.OutputStream.nullOutputStream(), digest)))
            {
                ReturnIndexShape shape = null;
                out.writeInt(methods.size());
                for (String key : methods.keySet().stream().map(String.class::cast).sorted().toList())
                {
                    if (monitor.isCanceled())
                        return null;
                    Object method = methods.get(key);
                    if (shape == null)
                        shape = new ReturnIndexShape(method.getClass());
                    writeIndexPart(out, key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    writeIndexPart(out, serializeTypes(method, "serializeParamTypes"));
                    writeIndexPart(out, shape.normalizedReturn(method, true));
                }
            }
            return digest.digest();
        }

        private static void writeIndexPart(DataOutputStream out, byte[] bytes) throws IOException
        {
            out.writeInt(bytes.length);
            out.write(bytes);
        }

        private static void traceContextReturns(BslContextDef context, URI module)
        {
            try
            {
                for (var method : context.getMethods())
                    if (method.isRetVal() && TRACED_RETURNS.contains(method.getName()))
                        Global.tempLog(RETURN_TRACE_LOG, "module=" + module + " method=" + method.getName()
                            + " stage=export-context environments=" + method.environments()
                            + " thread=" + Thread.currentThread().getName() + " " + returnShape(method.getRetValType()));
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(RETURN_TRACE_LOG, "stage=export-context module=" + module, failure);
            }
        }

        /** Границы возвращаемого типа и параметров определяют те же декодеры, которыми EDT читает индекс. */
        private static final class IndexWireTrace
        {
            private record MethodBytes(byte[] returns, byte[] parameters) {}

            static void compare(ExportMethodTypeProvider provider, URI module, byte[] previous, byte[] current)
            {
                boolean identical = Arrays.equals(previous, current);
                Global.tempLog(INDEX_TRACE_LOG, "module=" + module + " previousBytes=" + previous.length
                    + " currentBytes=" + current.length + " identical=" + identical);
                if (identical)
                    return;
                try
                {
                    Field serializerField = ExportMethodTypeProvider.class.getDeclaredField("serializer");
                    serializerField.setAccessible(true);
                    Object serializer = serializerField.get(provider);
                    Class<?> methodTypes = Class.forName(ExportMethodTypeProvider.class.getName() + "$MethodTypes",
                        false, ExportMethodTypeProvider.class.getClassLoader());
                    var constructor = methodTypes.getDeclaredConstructor(serializerField.getType());
                    constructor.setAccessible(true);
                    Object types = constructor.newInstance(serializer);
                    var readReturn = methodTypes.getDeclaredMethod("deserializeReturnTypes", DataInput.class, String.class);
                    var readParameters = methodTypes.getDeclaredMethod("deserializeParamTypes", DataInput.class, String.class);
                    readReturn.setAccessible(true);
                    readParameters.setAccessible(true);
                    String project = module.segment(1);
                    var before = read(previous, project, types, readReturn, readParameters);
                    var after = read(current, project, types, readReturn, readParameters);
                    Set<String> added = new TreeSet<>(after.keySet());
                    added.removeAll(before.keySet());
                    Set<String> removed = new TreeSet<>(before.keySet());
                    removed.removeAll(after.keySet());
                    var oldOrder = before.keySet().stream().filter(after::containsKey).toList();
                    var newOrder = after.keySet().stream().filter(before::containsKey).toList();
                    int changedMethods = 0;
                    for (String key : oldOrder)
                    {
                        MethodBytes old = before.get(key);
                        MethodBytes next = after.get(key);
                        String returnsDiff = difference(old.returns(), next.returns());
                        String paramsDiff = difference(old.parameters(), next.parameters());
                        if (!returnsDiff.isEmpty() || !paramsDiff.isEmpty())
                        {
                            changedMethods++;
                            Global.tempLog(INDEX_TRACE_LOG, "module=" + module + " method=" + key
                                + " returns=" + returnsDiff + " parameters=" + paramsDiff);
                        }
                    }
                    Global.tempLog(INDEX_TRACE_LOG, "module=" + module + " methodOrderChanged=" + !oldOrder.equals(newOrder)
                        + " changedMethods=" + changedMethods + " added=" + added + " removed=" + removed);
                }
                catch (ReflectiveOperationException | IOException | RuntimeException | LinkageError failure)
                {
                    Global.tempLogException(INDEX_TRACE_LOG, "wire trace failed module=" + module, failure);
                }
            }

            private static Map<String, MethodBytes> read(byte[] bytes, String project, Object types,
                java.lang.reflect.Method readReturn, java.lang.reflect.Method readParameters)
                throws IOException, ReflectiveOperationException
            {
                Map<String, MethodBytes> methods = new LinkedHashMap<>();
                if (bytes.length == 0)
                    return methods;
                var stream = new ByteArrayInputStream(bytes);
                try (var input = new DataInputStream(stream))
                {
                    int count = input.readInt();
                    if (count < 0)
                        throw new IOException("Negative export method count: " + count);
                    for (int i = 0; i < count; i++)
                    {
                        String key = input.readUTF();
                        int start = bytes.length - stream.available();
                        readReturn.invoke(types, input, project);
                        int split = bytes.length - stream.available();
                        readParameters.invoke(types, input, project);
                        int end = bytes.length - stream.available();
                        if (methods.put(key, new MethodBytes(Arrays.copyOfRange(bytes, start, split),
                            Arrays.copyOfRange(bytes, split, end))) != null)
                            throw new IOException("Duplicate method key: " + key);
                    }
                    if (stream.available() != 0)
                        throw new IOException("Unread export index bytes: " + stream.available());
                }
                return methods;
            }

            private static String difference(byte[] before, byte[] after)
            {
                int offset = Arrays.mismatch(before, after);
                if (offset == -1)
                    return "";
                int end = offset + 16;
                var hex = HexFormat.of();
                return "offset=" + offset + " lengths=" + before.length + "/" + after.length
                    + " previous=" + hex.formatHex(before, offset, Math.min(end, before.length))
                    + " current=" + hex.formatHex(after, offset, Math.min(end, after.length));
            }
        }

        private static IndexDelta compareIndex(Map<?, ?> oldMethods, Map<?, ?> newMethods, CancelIndicator monitor)
            throws ReflectiveOperationException, IOException, NoSuchAlgorithmException
        {
            Set<String> changed = new HashSet<>();
            Map<String, String> returnSignatures = new HashMap<>();
            Map<String, String> previousReturnSignatures = new HashMap<>();
            var digest = MessageDigest.getInstance("SHA-256");
            boolean sameIndex = !oldMethods.isEmpty() && oldMethods.keySet().equals(newMethods.keySet());
            ReturnIndexShape shape = null;
            for (var entry : newMethods.entrySet())
            {
                if (monitor.isCanceled())
                    return null;
                String key = (String)entry.getKey();
                Object old = oldMethods.get(key);
                Object next = entry.getValue();
                byte[] currentReturn = serializedReturn(next);
                returnSignatures.put(key, HexFormat.of().formatHex(digest.digest(currentReturn)));
                if (sameIndex && old != next && !Arrays.equals(serializeTypes(old, "serializeParamTypes"),
                    serializeTypes(next, "serializeParamTypes")))
                    sameIndex = false;
                if (old == null)
                    changed.add(key);
                else
                {
                    byte[] previousReturn = old == next ? currentReturn : serializedReturn(old);
                    if (Arrays.equals(previousReturn, currentReturn))
                        continue;
                    previousReturnSignatures.put(key, HexFormat.of().formatHex(digest.digest(previousReturn)));
                    if (shape == null)
                        shape = new ReturnIndexShape(old.getClass());
                    // При записи учитываем источник поля. Нормализация для перепроверки
                    // вызывающих дополнительно убирает координаты перехода.
                    boolean sameStoredReturn = sameIndex && Arrays.equals(shape.normalizedReturn(old, true),
                        shape.normalizedReturn(next, true));
                    sameIndex &= sameStoredReturn;
                    if (!sameStoredReturn && !Arrays.equals(shape.normalizedReturn(old), shape.normalizedReturn(next)))
                        changed.add(key);
                }
            }
            if (sameIndex)
                returnSignatures.putAll(previousReturnSignatures);
            return new IndexDelta(changed, returnSignatures, previousReturnSignatures, sameIndex);
        }

        private static Map<?, ?> deserializeIndex(ExportMethodTypeProvider provider, java.lang.reflect.Method deserialize,
            byte[] data, String project) throws ReflectiveOperationException
        {
            return data.length == 0 ? Map.of()
                : (Map<?, ?>)deserialize.invoke(provider, new DataInputStream(new ByteArrayInputStream(data)), project);
        }

        private static byte[] serializedReturn(Object method) throws IOException, ReflectiveOperationException
        {
            return serializeTypes(method, "serializeReturnTypes");
        }

        private static byte[] serializeTypes(Object method, String name) throws IOException, ReflectiveOperationException
        {
            var serialize = method.getClass().getDeclaredMethod(name, DataOutput.class);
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

            private record PropertySource(String module, String method, int offset)
            {
                static PropertySource of(Object value)
                {
                    return value instanceof BslDerivedPropertySource source
                        ? new PropertySource(source.getModuleUri(), source.getMethodName(), source.getLocalOffset()) : null;
                }
            }

            private record PropertyShape(String name, ByteBuffer types, PropertySource source) {}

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
                return normalizedReturn(method, false);
            }

            byte[] normalizedReturn(Object method, boolean keepSource) throws IOException, ReflectiveOperationException
            {
                normalize((Collection<?>)returns.get(method), serializer.get(method), keepSource);
                return serializedReturn(method);
            }

            @SuppressWarnings("unchecked")
            private void normalize(Collection<?> types, Object typeSerializer, boolean keepSource)
                throws IOException, ReflectiveOperationException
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
                        normalizeProperties(fields, typeSerializer, keepSource);
                    }
                    else if (mapKeys.getDeclaringClass().isInstance(type))
                    {
                        normalize((Collection<?>)mapKeys.get(type), typeSerializer, keepSource);
                        normalize((Collection<?>)mapValues.get(type), typeSerializer, keepSource);
                    }
                    else if (extendedElements.getDeclaringClass().isInstance(type))
                        normalize((Collection<?>)extendedElements.get(type), typeSerializer, keepSource);
                    else if (valueListElements.getDeclaringClass().isInstance(type))
                        normalize((Collection<?>)valueListElements.get(type), typeSerializer, keepSource);
                }
                if (types.size() > 1)
                    normalizeAlternatives((Collection<Object>)types, typeSerializer);
            }

            private void normalizeProperties(List<Triple<String, Collection<?>, Object>> fields,
                Object typeSerializer, boolean keepSource) throws IOException, ReflectiveOperationException
            {
                Set<String> names = new HashSet<>();
                Set<String> repeatedNames = new HashSet<>();
                for (var field : fields)
                    if (!names.add(field.getFirst()))
                        repeatedNames.add(field.getFirst());

                Set<PropertyShape> seen = new HashSet<>();
                for (var it = fields.listIterator(); it.hasNext();)
                {
                    var field = it.next();
                    String name = field.getFirst();
                    Collection<?> types = field.getSecond();
                    normalize(types, typeSerializer, keepSource);
                    Object source = keepSource ? field.getThird() : null;
                    if (repeatedNames.contains(name)
                        && !seen.add(new PropertyShape(name, encodedPropertyTypes(types, typeSerializer), PropertySource.of(source))))
                        it.remove();
                    else if (!keepSource && field.getThird() != null)
                        it.set(Tuples.create(name, types, null));
                }
            }

            private ByteBuffer encodedPropertyTypes(Collection<?> types, Object typeSerializer)
                throws IOException, ReflectiveOperationException
            {
                if (types == null)
                    return null;
                var buffer = new ByteArrayOutputStream();
                try (var out = new DataOutputStream(buffer))
                {
                    for (Object type : types)
                        serializeType.invoke(typeSerializer, type, 0, out);
                }
                return ByteBuffer.wrap(buffer.toByteArray());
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
            long started = System.nanoTime();
            try
            {
                Map<URI, Export> current = new HashMap<>();
                IndexDelta delta = values[1] instanceof IndexDelta compared ? compared : null;
                if (delta != null && delta.identical() && delta.returnSignatures().isEmpty())
                    return;
                Map<URI, String> indexedChanges = new HashMap<>();
                var typeShape = BslDocCommentComputedTypes.typeShapeSignatureReader();
                int reused = 0;
                int calculated = 0;
                for (var entry : exported.getMethods())
                    if (entry instanceof BslContextDefMethod method && method.isRetVal()
                        && method.getSourceUri() != null && method.getName() != null)
                    {
                        String key = method.getName() + "$" + method.environments();
                        List<TypeItem> types = method.getRetValType();
                        String wire = delta == null ? null : delta.returnSignatures().get(key);
                        Export value = new Export(method.getName().toLowerCase(Locale.ROOT), wire,
                            types.isEmpty() ? null : typeShape.apply(types));
                        current.put(method.getSourceUri(), value);
                        if (wire != null)
                        {
                            reused++;
                            if (delta.changedKeys().contains(key))
                            {
                                indexedChanges.put(method.getSourceUri(), delta.previousReturnSignatures().get(key));
                                Global.tempLog("bsl-export-type-comparison", "method=" + method.getSourceUri()
                                    + " types=" + types.stream().map(type -> typeShape.apply(List.of(type))
                                        + "=" + type.eClass().getName() + "/" + type.getName()).toList());
                            }
                        }
                        else
                            calculated++;
                    }
                Global.tempLog("bsl-export-publication-signatures", "module=" + module
                    + " reused=" + reused + " calculated=" + calculated + " hasIndex=" + (delta != null)
                    + " collectUs=" + (System.nanoTime() - started) / 1_000);
                if (!monitor.isCanceled())
                {
                    long publishStarted = System.nanoTime();
                    try
                    {
                        published(module, current, indexedChanges);
                    }
                    finally
                    {
                        Global.tempLog("bsl-export-publication-signatures", "module=" + module + " phase=publish"
                            + " elapsedUs=" + (System.nanoTime() - publishStarted) / 1_000
                            + " thread=" + Thread.currentThread().getName());
                    }
                }
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // Индекс EDT уже опубликован.
            }
        }

        private static boolean sameReturnedTypes(Export current, Export previous, String previousWire)
        {
            return previous != null && previousWire != null && previousWire.equals(previous.indexSignature())
                && current.typeShape() != null && current.typeShape().equals(previous.typeShape());
        }

        private static synchronized void published(URI module, Map<URI, Export> current, Map<URI, String> indexedChanges)
        {
            Map<URI, Export> previous = KNOWN.put(module, current);
            Map<URI, String> changed = new LinkedHashMap<>();
            Set<URI> sameTypes = new LinkedHashSet<>();
            current.forEach((uri, entry) -> {
                Export old = previous == null ? null : previous.get(uri);
                // Один граф типов может дать разные представления в индексе EDT. Сравнение
                // с предыдущим графом допустимо, только если он относится к прочитанной версии индекса.
                if (indexedChanges.containsKey(uri))
                {
                    String previousWire = indexedChanges.get(uri);
                    boolean same = sameReturnedTypes(entry, old, previousWire);
                    Global.tempLog("bsl-export-type-comparison", "method=" + uri + " same=" + same
                        + " previousIndex=" + previousWire + " cachedIndex=" + (old == null ? null : old.indexSignature())
                        + " currentIndex=" + entry.indexSignature()
                        + " oldShape=" + (old == null ? null : old.typeShape()) + " newShape=" + entry.typeShape());
                    if (same)
                        sameTypes.add(uri);
                    else
                        changed.put(uri, entry.name());
                }
                else if (entry.indexSignature() == null
                    && (old == null || !java.util.Objects.equals(entry.typeShape(), old.typeShape())))
                    changed.put(uri, entry.name());
            });
            if (previous != null)
                previous.forEach((uri, entry) -> {
                    if (!current.containsKey(uri))
                        changed.put(uri, entry.name());
                });
            Global.tempLog("bsl-export-publication-signatures", "module=" + module + " sameTypes=" + sameTypes
                + " notify=" + changed.keySet());
            enqueue(changed);
        }

        private static synchronized void enqueue(Map<URI, String> changed)
        {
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
                        Set<URI> used = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                            resource instanceof BslResource bsl && caller.equals(bsl.getURI())
                                ? BslStructureInsertCommentTypes.calledChangedExports(bsl, exports, names,
                                    monitor::isCanceled) : Set.of());
                        boolean matched = used != null && !used.isEmpty();
                        if (matched)
                            BslDocCommentComputedTypes.prepareLiveExportedCompositions(used, monitor::isCanceled);
                        if (matched && !monitor.isCanceled())
                            document.internalModify(resource ->
                            {
                                if (!(resource instanceof BslResource bsl) || !caller.equals(bsl.getURI()))
                                    return Set.<URI>of();
                                Set<URI> affected = BslStructureInsertCommentTypes.refreshCallsAfterExportIndex(bsl, exports,
                                    names, monitor::isCanceled);
                                // EDT сама ставит проверку при выходе из internalModify.
                                BslXtextDocumentHook.prepareTypeRefreshValidation(document, affected);
                                return affected;
                            });
                    }
                    catch (RuntimeException | LinkageError ignored)
                    {
                        // Недоступный редактор не мешает обновить остальные.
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
            if (exported.getName() != null && FORM_ASSIGNMENT_RETURNS.contains(exported.getName()))
                Global.tempLog("bsl-form-assignment-export-types", "method=" + exported.getSourceUri() + " names="
                    + indexed.stream().filter(TypeItem.class::isInstance).map(TypeItem.class::cast)
                        .map(McoreUtil::getTypeName).toList()
                    + " thread=" + Thread.currentThread().getName());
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
