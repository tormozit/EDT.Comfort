package tormozit.early;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.BundleContext;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import tormozit.early.Activator.WeavingFailures;

/** Точечные поправки к документации и модели платформы при загрузке ресурсов EDT. */
public final class PlatformDocWeaving implements WeavingHook
{
    private static final String MODEL = "org.eclipse.emf.ecore.xmi.impl.XMLResourceImpl";
    private static final String CACHED_SCOPE = "com._1c.g5.modeling.xtext.scoping.CachedLightSimpleScope";
    private static final String DOCUMENTATION = "com._1c.g5.v8.dt.internal.platform.doc.PlatformDocLoader";
    private static final String BSL_DOCUMENTATION = "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider";
    private static final String FORM_CONTEXT = "com._1c.g5.v8.dt.form.resource.FormItemPropertyContextDefInferrer";
    private static final String INTERNAL_FORM_CONTEXT =
        "com._1c.g5.v8.dt.internal.form.resource.FormItemPropertyContextDefInferrer";
    private static final String PLATFORM_DOC_NODE_ID = "com/_1c/g5/v8/dt/platform/doc/PlatformDocTreeNodeId";
    private static final String SYNTAX_SEARCH =
        "com._1c.g5.v8.dt.internal.bsl.ui.syntaxassist.navigation.search.SearchResultsPageDescriptor";
    private static final String SYNTAX_SEARCH_JOB = SYNTAX_SEARCH + "$SearchJob";
    private static final String SEARCH_RESULTS = "com/_1c/g5/v8/dt/platform/doc/IFullTextSearchResults";
    private static final String PROGRESS_MONITOR = "Lorg/eclipse/core/runtime/IProgressMonitor;";
    private static final String BRIDGE = "tormozit/early/PlatformDocWeaving";
    private static final String STREAM = "Ljava/io/InputStream;";
    private static final String PLATFORM_MODEL_PREFIX = "platform:/plugin/com._1c.g5.v8.dt.platform_";
    // Специализированный массив используется только в результате FindMarkedForDeletion.
    private static final String MARKED_FOR_DELETION_ARRAY = "$Array__String_MetadataObject$Array.type";
    private static final String MARKED_FOR_DELETION_PAGE =
        "/Global_context/methods/catalog570/FindMarkedForDeletion571.html";
    private static final Pattern MARKED_FOR_DELETION_DOC_TYPE = Pattern.compile(
        "(<a [^>]*\\bid=\"type-0\">(Массив|Array)</a>)\\.");
    private static final String DYNAMIC_LIST_ROW_PAIR = "$Arbitrary_DynamicListRow$KeyAndValue.type";
    private static final Map<String, String> COLLECTION_NODE_TYPES = Map.of(
        "HTMLCollection.type", "HTMLNode",
        "DOMElementList.type", "DOMNode");
    private static final Pattern COLLECTION_ELEMENT_TYPES = Pattern.compile(
        "(<collectionElementTypes\\s[^>]*?\\btypes=\")([^\"]+)(\")");
    private static final Pattern COLLECTION_ELEMENT_LINKS = Pattern.compile(
        "<div[^>]*\\bid=\"collectionelems\"[^>]*><a href=\"(v8help://|(?:\\.\\./)+)SyntaxHelperContext/"
            + "[^<]+</a>(?:, <a href=\"[^\"]+\">[^<]+</a>)*(?=<br>)");
    private static final Pattern XDTO_CREATE_RESULT = Pattern.compile(
        "(<methods\\s[^>]*?\\bcode=\"2390\"[^>]*?\\bretValType=\")([^\"]+)(\")");
    private static final String CHOICE_PARAMETER_LINK_MODEL = "/types/DataCompositionChoiceParameterLink.type";
    private static final String USER_SETTINGS_ITEMS_MODEL = "DataCompositionUserSettingsItemCollection.type";
    private static final String USER_SETTINGS_DELETE_PAGE =
        "/DataCompositionUserSettingsItemCollection/methods/Delete3731.html";
    private static final Pattern USER_SETTINGS_DELETE_PARAMETER = Pattern.compile(
        "(<params name=\"Item\"[^>]* code=\"3438\" type=\")([^\"]+)(\")");
    private static final Pattern USER_SETTINGS_DELETE_DOC_TYPES = Pattern.compile(
        "(id=\"parameter-0-type-14\">[^<]+</a>)\\.(</div><div class=\"description\" id=\"parameter-0-description\">)");
    private static final Pattern SERVER_ENVIRONMENTS = Pattern.compile(
        "(<(?:core:Type|contextDef|properties|methods)\\s[^>]*?\\benvironments=\"\\[)(?![^\\]]*\\bSERVER\\b)([^\\]]*)(\\]\")");
    private static final List<String> THIN_AND_WEB_CLIENTS = List.of("THIN_CLIENT", "WEB_CLIENT");
    private static final Map<String, List<String>> CLIENT_ENVIRONMENTS = Map.ofEntries(
        Map.entry("COMSafeArray.type", List.of("THIN_CLIENT")),
        Map.entry("ChartPoints.type", THIN_AND_WEB_CLIENTS),
        Map.entry("ChartSeriesCollection.type", THIN_AND_WEB_CLIENTS),
        Map.entry("DataCompositionChartGroup.type", THIN_AND_WEB_CLIENTS),
        Map.entry("DataCompositionChartStructureItemCollection.type", THIN_AND_WEB_CLIENTS),
        Map.entry("DataCompositionGroup.type", THIN_AND_WEB_CLIENTS),
        Map.entry("DataCompositionSettingStructureItemCollection.type", THIN_AND_WEB_CLIENTS),
        Map.entry("DataCompositionTableGroup.type", THIN_AND_WEB_CLIENTS),
        Map.entry("DataCompositionTableStructureItemCollection.type", THIN_AND_WEB_CLIENTS),
        Map.entry(USER_SETTINGS_ITEMS_MODEL, THIN_AND_WEB_CLIENTS),
        Map.entry("JobSchedule.type", THIN_AND_WEB_CLIENTS));
    private static final Pattern CLIENT_ENVIRONMENT_PAGE = Pattern.compile(
        "nl/(?:ru|en)/html/SyntaxHelperContext/objects/(?:catalog\\d+/)+"
            + "([A-Za-z][A-Za-z0-9]*)(?:/(?:methods|properties)/[^/]+)?\\.html");
    private static final Pattern DOCUMENTATION_AVAILABILITY = Pattern.compile(
        "(<div id=\"availability\" data-envs=\")([^\"]+)(\">)([^<]+)");
    private static final Pattern TYPE_AND_MEMBER_ENVIRONMENTS = Pattern.compile(
        "(<(?:core:Type|contextDef|properties|methods)\\s[^>]*?\\benvironments=\"\\[)([^\\]]*)(\\]\")");
    private static final List<String> SET_HTML_CLIENTS = List.of("THIN_CLIENT", "WEB_CLIENT", "MNG_CLIENT", "CLIENT");
    private static final Pattern SET_HTML_ENVIRONMENTS = Pattern.compile(
        "(<methods\\s[^>]*?\\bcode=\"4083\"[^>]*?\\benvironments=\"\\[)([^\\]]*)(\\]\")");
    private static final String SET_HTML_PAGE =
        "/html/SyntaxHelperContext/objects/catalog63/catalog1934/FormattedDocument/methods/SetHTML4083.html";
    private static final Pattern DOM_MEMBER_ENVIRONMENTS = Pattern.compile(
        "(<(?:properties|methods)\\s[^>]*?\\benvironments=\"\\[)(?![^\\]]*\\bTHIN_CLIENT\\b)(?=[A-Z])");
    private static final Pattern DOM_MEMBER_PAGE = Pattern.compile(
        "nl/(?:ru|en)/html/SyntaxHelperContext/objects/catalog63/catalog1055/"
            + "(?:DOM|XPath)[^/]+/(?:methods|properties)/[^/]+\\.html");
    private static final Pattern DOM_MEMBER_AVAILABILITY = Pattern.compile(
        "(<div id=\"availability\" data-envs=\")(?![^\"]*\\bthinclient\\b)([^\"]+)(\">)([^<]+)");
    private static final String POINT_IN_TIME_REF_PAGE = "/PointInTime/properties/Ref1023.html";
    private static final Pattern POINT_IN_TIME_REF_TYPES = Pattern.compile(
        "(<properties\\s[^>]*\\bname=\"Ref\"[^>]*\\bcode=\"1023\"[^>]*>\\s*<typeContainer\\s[^>]*\\btypes=\")[^\"]+(\")");
    private static final Pattern POINT_IN_TIME_REF_DOC_TYPES = Pattern.compile(
        "(<div class=\"types\">[^<]*<span id=\"type-0\">).*?(</div>)", Pattern.DOTALL);
    private static final Map<String, String> DATA_PARAMETERS = Map.of(
        "RecordChanges1831.html", "1731",
        "DeleteChangeRecords1832.html", "1733");
    // Базовые типы из mdTypeSets.xml для объектов, входящих в состав плана обмена.
    private static final List<String> DATA_OBJECT_TYPES = List.of(
        "$CatalogObject$",
        "$DocumentObject$",
        "$BusinessProcessObject$",
        "$TaskObject$",
        "$ChartOfCharacteristicTypesObject$",
        "$ChartOfAccountsObject$",
        "$ChartOfCalculationTypesObject$",
        "$InformationRegisterRecordSet$",
        "$AccumulationRegisterRecordSet$",
        "$AccountingRegisterRecordSet$",
        "$CalculationRegisterRecordSet$",
        "$SequenceRecordSet$",
        "$RecalculationRecordSet$");
    // Типы свойства Ref у объектов из DATA_OBJECT_TYPES.
    private static final List<String> DATA_REFERENCE_TYPES = List.of(
        "$CatalogRef$",
        "$DocumentRef$",
        "$BusinessProcessRef$",
        "$TaskRef$",
        "$ChartOfCharacteristicTypesRef$",
        "$ChartOfAccountsRef$",
        "$ChartOfCalculationTypesRef$");
    private static final Pattern DATA_PARAMETER = Pattern.compile(
        "(<params\\s[^>]*?\\bcode=\"(?:1731|1733)\"[^>]*?\\btype=\")([^\"]+)(\")");
    private static final Pattern DATA_SELECTION_RESULT = Pattern.compile(
        "(<methods\\s[^>]*?\\bcode=\"1838\"[^>]*?\\bretValType=\")([^\"]+)(\")");
    private static final Pattern UNDEFINED_REFERENCE = Pattern.compile(
        "(core:Type platform:/plugin/com\\._1c\\.g5\\.v8\\.dt\\.platform_v[^\\s]+/types/)Undefined\\.type#/0");

    static void install(BundleContext context)
    {
        context.registerService(WeavingHook.class, new PlatformDocWeaving(), null);
        context.registerService(WeavingHook.class, new ReferenceObjectWeaving(), null);
    }

    static void installTypeReferences(BundleContext context)
    {
        ArrayTypeReferenceWeaving.install(context);
    }

    static void installMemberCorrections(BundleContext context)
    {
        StructureKeyWeaving.install(context);
        SystemEnumEnvironmentWeaving.install(context);
    }


    @Override
    public void weave(WovenClass woven)
    {
        String name = woven.getClassName();
        if (woven.getState() != WovenClass.TRANSFORMING
            || (!MODEL.equals(name) && !CACHED_SCOPE.equals(name) && !DOCUMENTATION.equals(name) && !BSL_DOCUMENTATION.equals(name)
                && !SYNTAX_SEARCH_JOB.equals(name) && !FORM_CONTEXT.equals(name) && !INTERNAL_FORM_CONTEXT.equals(name)))
            return;

        try
        {
            byte[] transformed = transform(name, woven.getBytes());
            if (transformed == null)
            {
                WeavingFailures.unmatched(woven, getClass());
                return;
            }
            if (!CACHED_SCOPE.equals(name))
                woven.getDynamicImports().add("tormozit.early");
            woven.setBytes(transformed);
        }
        catch (RuntimeException | LinkageError failure)
        {
            WeavingFailures.failed(woven, getClass(), failure);
        }
    }

    private static byte[] transformCachedScope(byte[] bytes)
    {
        String owner = CACHED_SCOPE.replace('.', '/');
        String names = "allElementsByName";
        String map = "Ljava/util/Map;";
        String elements = "[Lorg/eclipse/xtext/resource/IEObjectDescription;";
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] volatileNames = { false };
        int[] stores = { 0, 0 };
        boolean[] straightLine = { true };
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value)
            {
                if (names.equals(name) && map.equals(descriptor))
                    volatileNames[0] = (access & Opcodes.ACC_VOLATILE) != 0;
                return super.visitField(access, name, descriptor, signature, value);
            }

            @Override public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
            {
                MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"initializeAllElementsNames".equals(name) || !"()V".equals(descriptor))
                    return method;
                return new MethodVisitor(Opcodes.ASM9, method)
                {
                    private boolean publishPending;

                    @Override public void visitFieldInsn(int opcode, String fieldOwner, String field, String type)
                    {
                        boolean store = opcode == Opcodes.PUTFIELD && owner.equals(fieldOwner);
                        if (store && names.equals(field) && map.equals(type))
                        {
                            stores[0]++;
                            // Оставляем получатель и индекс на стеке до записи массива элементов.
                            publishPending = true;
                            return;
                        }
                        super.visitFieldInsn(opcode, fieldOwner, field, type);
                        if (store && "elements".equals(field) && elements.equals(type))
                        {
                            stores[1]++;
                            if (!publishPending)
                                straightLine[0] = false;
                            else
                            {
                                // Volatile-запись публикует и массив для читателей, которые обходят монитор.
                                super.visitFieldInsn(Opcodes.PUTFIELD, owner, names, map);
                                publishPending = false;
                            }
                        }
                    }

                    @Override public void visitJumpInsn(int opcode, Label label)
                    {
                        if (publishPending)
                            straightLine[0] = false;
                        super.visitJumpInsn(opcode, label);
                    }

                    @Override public void visitFrame(int type, int localCount, Object[] locals, int stackCount, Object[] stack)
                    {
                        if (publishPending)
                            straightLine[0] = false;
                        super.visitFrame(type, localCount, locals, stackCount, stack);
                    }
                };
            }
        }, 0);
        return volatileNames[0] && straightLine[0] && stores[0] == 1 && stores[1] == 1 ? writer.toByteArray() : null;
    }

    static byte[] transform(String className, byte[] bytes)
    {
        if (CACHED_SCOPE.equals(className))
            return transformCachedScope(bytes);
        if (SYNTAX_SEARCH_JOB.equals(className))
            return transformSearchJob(bytes);
        if (FORM_CONTEXT.equals(className) || INTERNAL_FORM_CONTEXT.equals(className))
            return TableCommandBars.transform(className, bytes);
        boolean model = MODEL.equals(className);
        boolean bsl = BSL_DOCUMENTATION.equals(className);
        String owner = className.replace('.', '/');
        String methodName = model ? "doLoad" : bsl ? "getTypeItemCode" : "getInputStream";
        String descriptor = model ? "(" + STREAM + "Ljava/util/Map;)V"
            : bsl ? "(Lcom/_1c/g5/v8/dt/mcore/TypeItem;Lorg/eclipse/emf/ecore/resource/Resource;)I"
            : "(Lcom/_1c/g5/v8/dt/platform/version/Version;Ljava/lang/String;)" + STREAM;
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean changed = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                String[] exceptions)
            {
                MethodVisitor original = super.visitMethod(access, name, desc, signature, exceptions);
                if (bsl && "getDocByNotEventFormalParam".equals(name)
                    && ("(Lcom/_1c/g5/v8/dt/bsl/model/FormalParam;Ljava/lang/String;Lorg/eclipse/emf/ecore/EObject;"
                        + "Ljava/lang/Integer;)Lcom/_1c/g5/v8/dt/internal/bsl/ui/documentation/page/"
                        + "ParameterLikeBslDocumentationPage;").equals(desc))
                    return guardFormalParameterDocumentation(original, changed);
                if (bsl && "getDocByNotDerivedProperty".equals(name)
                    && ("(Lcom/_1c/g5/v8/dt/mcore/Property;Ljava/lang/String;)"
                        + "Lcom/_1c/g5/v8/dt/internal/bsl/ui/documentation/page/IBslDocumentationViewPage;").equals(desc))
                    return correctPropertyDocumentationLookup(original, changed);
                if (!methodName.equals(name) || !descriptor.equals(desc))
                    return original;

                return new MethodVisitor(Opcodes.ASM9, original)
                {
                    @Override
                    public void visitCode()
                    {
                        super.visitCode();
                        if (model)
                        {
                            mv.visitVarInsn(Opcodes.ALOAD, 1);
                            mv.visitVarInsn(Opcodes.ALOAD, 0);
                            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "getURI",
                                "()Lorg/eclipse/emf/common/util/URI;", false);
                            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf",
                                "(Ljava/lang/Object;)Ljava/lang/String;", false);
                            emitCorrection(mv);
                            mv.visitVarInsn(Opcodes.ASTORE, 1);
                            changed.set(true);
                        }
                        else if (bsl)
                        {
                            emitVirtualTypeCode(mv);
                            changed.set(true);
                        }
                        else
                        {
                            emitVirtualTypePage(mv);
                            changed.set(true);
                        }
                    }

                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (!model && !bsl && opcode == Opcodes.ARETURN)
                        {
                            mv.visitVarInsn(Opcodes.ALOAD, 2);
                            emitCorrection(mv);
                            changed.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return changed.get() ? writer.toByteArray() : null;
    }

    private static MethodVisitor guardFormalParameterDocumentation(MethodVisitor original, AtomicBoolean changed)
    {
        return new MethodVisitor(Opcodes.ASM9, original)
        {
            private boolean methodResourceOnStack;
            private Label missingResource;

            @Override
            public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean isInterface)
            {
                if (missingResource == null && methodResourceOnStack && opcode == Opcodes.INVOKEINTERFACE
                    && "org/eclipse/emf/ecore/resource/Resource".equals(owner) && "getURI".equals(name)
                    && "()Lorg/eclipse/emf/common/util/URI;".equals(desc))
                {
                    // Проверяем тот же экземпляр ресурса, который EDT использует для ссылки.
                    Label start = new Label();
                    Label end = new Label();
                    missingResource = new Label();
                    mv.visitTryCatchBlock(start, end, missingResource, "java/lang/NullPointerException");
                    mv.visitInsn(Opcodes.DUP);
                    mv.visitLabel(start);
                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "requireFormalParameterMethodResource",
                        "(Ljava/lang/Object;)V", false);
                    mv.visitLabel(end);
                    changed.set(true);
                }
                methodResourceOnStack = opcode == Opcodes.INVOKEINTERFACE
                    && "com/_1c/g5/v8/dt/bsl/model/Method".equals(owner) && "eResource".equals(name)
                    && "()Lorg/eclipse/emf/ecore/resource/Resource;".equals(desc);
                super.visitMethodInsn(opcode, owner, name, desc, isInterface);
            }

            @Override
            public void visitMaxs(int maxStack, int maxLocals)
            {
                if (missingResource != null)
                {
                    mv.visitLabel(missingResource);
                    mv.visitFrame(Opcodes.F_FULL, 0, null, 1, new Object[] { "java/lang/NullPointerException" });
                    mv.visitInsn(Opcodes.POP);
                    // EDT принимает null как отсутствие страницы для этого параметра.
                    mv.visitInsn(Opcodes.ACONST_NULL);
                    mv.visitInsn(Opcodes.ARETURN);
                }
                super.visitMaxs(maxStack, maxLocals);
            }
        };
    }

    public static void requireFormalParameterMethodResource(Object resource)
    {
        writePlatformCorrectionLog("temp-logs/bsl-formal-parameter-documentation.log",
            "methodResourcePresent=" + (resource != null) + " thread=" + Thread.currentThread().getName());
        java.util.Objects.requireNonNull(resource);
    }

    private static MethodVisitor correctPropertyDocumentationLookup(MethodVisitor original, AtomicBoolean changed)
    {
        return new MethodVisitor(Opcodes.ASM9, original)
        {
            @Override
            public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean isInterface)
            {
                if (opcode == Opcodes.INVOKESTATIC && PLATFORM_DOC_NODE_ID.equals(owner) && "fromProperty".equals(name)
                    && ("(Lcom/_1c/g5/v8/dt/platform/version/Version;II)L" + PLATFORM_DOC_NODE_ID + ";").equals(desc))
                {
                    // version, ownerCode, propertyCode -> version, propertyCode, ownerCode, propertyCode
                    mv.visitInsn(Opcodes.DUP_X1);
                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "propertyDocumentationOwner", "(II)I", false);
                    mv.visitInsn(Opcodes.SWAP);
                    changed.set(true);
                }
                super.visitMethodInsn(opcode, owner, name, desc, isInterface);
            }
        };
    }

    public static int propertyDocumentationOwner(int ownerCode, int propertyCode)
    {
        // У MetadataObjectWithStandardPropertiesAndTabularSections (1730) статьи нет.
        // Описание общего свойства совпадает со статьёй метаданных плана счетов (1532).
        return ownerCode == 1730 && propertyCode == 7524 ? 1532 : ownerCode;
    }

    private static byte[] transformSearchJob(byte[] bytes)
    {
        String provider = "com/_1c/g5/v8/dt/platform/doc/PlatformDocProvider";
        String search = "(Ljava/lang/String;" + PROGRESS_MONITOR
            + "Lcom/_1c/g5/v8/dt/platform/version/Version;Ljava/lang/String;Z)L" + SEARCH_RESULTS + ";";
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean changed = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                String[] exceptions)
            {
                MethodVisitor visitor = super.visitMethod(access, name, desc, signature, exceptions);
                if (!"run".equals(name) || !("(" + PROGRESS_MONITOR + ")Lorg/eclipse/core/runtime/IStatus;").equals(desc))
                    return visitor;
                return new MethodVisitor(Opcodes.ASM9, visitor)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String desc, boolean isInterface)
                    {
                        super.visitMethodInsn(opcode, owner, name, desc, isInterface);
                        if (opcode != Opcodes.INVOKEVIRTUAL || !provider.equals(owner)
                            || !"doFullTextSearch".equals(name) || !search.equals(desc))
                            return;
                        mv.visitVarInsn(Opcodes.ALOAD, 0);
                        mv.visitFieldInsn(Opcodes.GETFIELD, SYNTAX_SEARCH_JOB.replace('.', '/'), "this$0",
                            "L" + SYNTAX_SEARCH.replace('.', '/') + ";");
                        mv.visitVarInsn(Opcodes.ALOAD, 1);
                        mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "rankSyntaxSearchResults",
                            "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false);
                        mv.visitTypeInsn(Opcodes.CHECKCAST, SEARCH_RESULTS);
                        changed.set(true);
                    }
                };
            }
        }, 0);
        return changed.get() ? writer.toByteArray() : null;
    }

    @SuppressWarnings("unchecked")
    public static Object rankSyntaxSearchResults(Object results, Object descriptor, Object monitor)
    {
        Object callback = System.getProperties().get("tormozit.syntaxAssist.searchResultOrder");
        return callback instanceof Function<?, ?> function
            ? ((Function<Object[], Object>)function).apply(new Object[] { results, descriptor, monitor }) : results;
    }

    private static void emitCorrection(MethodVisitor mv)
    {
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/PlatformDocWeaving", "correctPlatformParameterTypes",
            "(" + STREAM + "Ljava/lang/String;)" + STREAM, false);
    }

    private static void emitVirtualTypeCode(MethodVisitor mv)
    {
        Label stock = new Label();
        Label missing = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitTypeInsn(Opcodes.INSTANCEOF, "com/_1c/g5/v8/dt/mcore/TypeSet");
        mv.visitJumpInsn(Opcodes.IFEQ, stock);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "com/_1c/g5/v8/dt/mcore/util/McoreUtil",
            "getTypeName", "(Lcom/_1c/g5/v8/dt/mcore/TypeItem;)Ljava/lang/String;", false);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "virtualTypeDocCode", "(Ljava/lang/String;)I", false);
        mv.visitInsn(Opcodes.DUP);
        mv.visitJumpInsn(Opcodes.IFEQ, missing);
        mv.visitInsn(Opcodes.IRETURN);
        mv.visitLabel(missing);
        mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { Opcodes.INTEGER });
        mv.visitInsn(Opcodes.POP);
        mv.visitLabel(stock);
        mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
    }

    private static void emitVirtualTypePage(MethodVisitor mv)
    {
        Label stock = new Label();
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "virtualTypeDocStream",
            "(Ljava/lang/String;)" + STREAM, false);
        mv.visitInsn(Opcodes.DUP);
        mv.visitJumpInsn(Opcodes.IFNULL, stock);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(stock);
        mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { "java/io/InputStream" });
        mv.visitInsn(Opcodes.POP);
    }

    public static InputStream correctPlatformParameterTypes(InputStream stream, String resource) throws IOException
    {
        if ("satree.xml".equals(resource) && stream != null)
            return VirtualTypeDocumentation.addToTree(stream);
        boolean selection = resource.endsWith("/DataSelection.type");
        boolean pointInTimeModel = resource.endsWith("/PointInTime.type");
        int fileStart = resource.lastIndexOf('/') + 1;
        String file = resource.substring(fileStart);
        boolean markedForDeletionArray = file.equals(MARKED_FOR_DELETION_ARRAY);
        String nodeType = COLLECTION_NODE_TYPES.get(file);
        boolean choiceParameterLink = resource.endsWith(CHOICE_PARAMETER_LINK_MODEL);
        boolean usersSeparation = file.equals("CommonAttributeUsersSeparation.type")
            || file.equals("$Enum$CommonAttributeUsersSeparation.type");
        boolean domModel = file.endsWith(".type") && (file.startsWith("DOM") || file.startsWith("XPath"));
        boolean xmlReaderModel = file.equals("XMLReader.type");
        boolean xmlStringProcessingModel = file.equals(XmlCharacterDeletion.MANAGER_MODEL)
            || file.equals("GlobalContext.type");
        boolean xdtoFactory = file.equals("XDTOFactory.type");
        boolean valueTree = file.equals("ValueTree.type");
        boolean cellAppearances = file.equals("DynamicListCellAppearances.type");
        boolean dynamicListRowPair = file.equals(DYNAMIC_LIST_ROW_PAIR);
        boolean formattedDocument = file.equals("FormattedDocument.type");
        List<String> clientEnvironments = formattedDocument ? SET_HTML_CLIENTS : CLIENT_ENVIRONMENTS.get(file);
        boolean model = (nodeType != null || pointInTimeModel || markedForDeletionArray || selection || choiceParameterLink || usersSeparation
            || domModel || xmlReaderModel || xmlStringProcessingModel || xdtoFactory || valueTree || cellAppearances || dynamicListRowPair
            || clientEnvironments != null
            || resource.endsWith("/ExchangePlansManager.type"))
            && resource.startsWith(PLATFORM_MODEL_PREFIX + "v");
        boolean russian = resource.startsWith("nl/ru/html/");
        String code = null;
        VirtualTypeDocumentation collectionNode = null;
        boolean pointInTime = pointInTimeModel && model;
        boolean markedForDeletion = markedForDeletionArray && model;
        boolean domMemberPage = false;
        boolean xmlReaderPage = false;
        boolean xmlStringProcessingPage = false;
        boolean userSettingsDeletePage = false;
        if (!model)
        {
            if (!russian && !resource.startsWith("nl/en/html/"))
                return stream;
            pointInTime = resource.endsWith(POINT_IN_TIME_REF_PAGE);
            markedForDeletion = resource.endsWith(MARKED_FOR_DELETION_PAGE);
            userSettingsDeletePage = resource.endsWith(USER_SETTINGS_DELETE_PAGE);
            collectionNode = switch (resource.substring("nl/ru/html/".length()))
            {
                case "SyntaxHelperContext/objects/catalog63/catalog1781/HTMLCollection.html" ->
                    VirtualTypeDocumentation.HTML_NODE;
                case "SyntaxHelperContext/objects/catalog63/catalog1055/DOMElementList.html" ->
                    VirtualTypeDocumentation.DOM_NODE;
                default -> null;
            };
            domMemberPage = DOM_MEMBER_PAGE.matcher(resource).matches();
            xmlReaderPage = resource.endsWith(XmlReaderNamespaceLookup.TYPE_PAGE);
            xmlStringProcessingPage = resource.endsWith(XmlCharacterDeletion.MANAGER_PAGE);
            var clientPage = CLIENT_ENVIRONMENT_PAGE.matcher(resource);
            if (resource.endsWith(SET_HTML_PAGE))
                clientEnvironments = SET_HTML_CLIENTS;
            else
                clientEnvironments = clientPage.matches() ? CLIENT_ENVIRONMENTS.get(clientPage.group(1) + ".type") : null;
            if (!pointInTime && !markedForDeletion && collectionNode == null && !domMemberPage && !xmlReaderPage
                && !xmlStringProcessingPage && !userSettingsDeletePage && clientEnvironments == null)
            {
                code = DATA_PARAMETERS.get(file);
                if (code == null || !resource.endsWith("/ExchangePlansManager/methods/" + file))
                    return stream;
            }
        }
        if (stream == null)
            return null;

        byte[] original;
        if (model)
        {
            // ResourceImpl закрывает исходный поток после doLoad.
            original = stream.readAllBytes();
        }
        else
        {
            try (stream)
            {
                original = stream.readAllBytes();
            }
        }
        var utf8 = StandardCharsets.UTF_8;
        String content = new String(original, utf8);
        String corrected;
        if (pointInTime)
        {
            corrected = correctPointInTimeRef(content, resource, model, russian);
            logPlatformCorrection("platform-type-corrections.log", resource, !content.equals(corrected));
        }
        else if (markedForDeletion)
        {
            corrected = correctMarkedForDeletion(content, resource, model, fileStart);
            writePlatformCorrectionLog("temp-logs/find-marked-for-deletion.log",
                "resource=" + resource + " changed=" + !content.equals(corrected));
        }
        else if (model && (choiceParameterLink || usersSeparation))
        {
            // В Метаданные.СвойстваОбъектов перечисление доступно на сервере, но в его типах SERVER пропущен.
            corrected = addServerEnvironment(content);
            if (usersSeparation)
                logPlatformCorrection("temp-logs/common-attribute-users-separation.log", resource, !content.equals(corrected));
        }
        else if (model && xmlReaderModel)
            corrected = XmlReaderNamespaceLookup.addToModel(content, resource.substring(0, fileStart));
        else if (xmlReaderPage)
            corrected = XmlReaderNamespaceLookup.addTypePageLink(content, russian);
        else if (model && xmlStringProcessingModel)
            corrected = XmlCharacterDeletion.correctModel(content, resource, file.equals(XmlCharacterDeletion.MANAGER_MODEL));
        else if (xmlStringProcessingPage)
            corrected = XmlCharacterDeletion.addManagerPageLink(content, resource, russian);
        else if (userSettingsDeletePage)
        {
            String numberLink = "<a href=\"../../../../../../../SyntaxHelperLanguage/def_Number.html\""
                + " id=\"parameter-0-type-15\">" + (russian ? "Число" : "Number") + "</a>";
            corrected = USER_SETTINGS_DELETE_DOC_TYPES.matcher(content).replaceFirst("$1, " + numberLink + ".$2");
        }
        else if (clientEnvironments != null)
        {
            var modelAvailability = formattedDocument ? SET_HTML_ENVIRONMENTS : TYPE_AND_MEMBER_ENVIRONMENTS;
            corrected = model ? addClientEnvironments(modelAvailability, content, clientEnvironments)
                : correctClientAvailability(content, russian, clientEnvironments);
            if (model && file.equals(USER_SETTINGS_ITEMS_MODEL))
                corrected = appendModelTypeReference(USER_SETTINGS_DELETE_PARAMETER, corrected,
                    resource.substring(0, fileStart), "Number");
        }
        else if (model && xdtoFactory)
            corrected = appendModelTypeReference(XDTO_CREATE_RESULT, content, resource.substring(0, fileStart),
                "XDTODataObject");
        else if (model && valueTree)
            // Обход поддерживает только коллекция ДеревоЗначений.Строки.
            corrected = content.replace(" iterable=\"true\"", " iterable=\"false\"");
        else if (model && (cellAppearances || dynamicListRowPair))
        {
            String typeDirectory = resource.substring(0, fileStart);
            corrected = cellAppearances ? correctDynamicListCellAppearances(content, typeDirectory)
                : correctDynamicListRowPair(content, typeDirectory);
        }
        else if (model && (domModel || nodeType != null))
        {
            corrected = domModel ? DOM_MEMBER_ENVIRONMENTS.matcher(content).replaceAll("$1THIN_CLIENT,") : content;
            if (domModel)
                logPlatformCorrection("temp-logs/dom-thin-client.log", resource, !content.equals(corrected));
            if (nodeType != null)
                corrected = appendModelTypeReference(COLLECTION_ELEMENT_TYPES, corrected,
                    resource.substring(0, fileStart), nodeType);
        }
        else if (domMemberPage)
        {
            corrected = correctDomMemberAvailability(content, russian);
            logPlatformCorrection("temp-logs/dom-thin-client.log", resource, !content.equals(corrected));
        }
        else if (collectionNode != null)
            corrected = correctCollectionDocumentation(content, resource, collectionNode, russian);
        else
            corrected = model ? correctModel(content, selection) : correctDocumentation(content, code, russian);
        return new ByteArrayInputStream(content.equals(corrected) ? original : corrected.getBytes(utf8));
    }

    public static int virtualTypeDocCode(String name)
    {
        var page = VirtualTypeDocumentation.byName(name);
        return page != null ? page.code() : 0;
    }

    public static InputStream virtualTypeDocStream(String resource)
    {
        if (resource == null)
            return null;
        boolean russian = resource.startsWith("nl/ru/html/");
        String prefix = russian ? "nl/ru/html/" : "nl/en/html/";
        if (resource.equals(prefix + XmlReaderNamespaceLookup.METHOD_PAGE))
            return XmlReaderNamespaceLookup.methodPage(russian);
        if (resource.equals(prefix + XmlCharacterDeletion.METHOD_PAGE))
            return XmlCharacterDeletion.methodPage(russian);
        if (!resource.startsWith(prefix + VirtualTypeDocumentation.DIRECTORY))
            return null;
        String path = resource.substring(prefix.length() + VirtualTypeDocumentation.DIRECTORY.length());
        var page = path.endsWith(".html") ? VirtualTypeDocumentation.byName(path.substring(0, path.length() - 5)) : null;
        VirtualTypeDocumentation.log("page=" + resource + " found=" + (page != null));
        return page != null ? page.stream(russian) : null;
    }

    private record VirtualTypeDocumentation(int code, String en, String ru, String descriptionEn, String descriptionRu)
    {
        private static final String DIRECTORY = "SyntaxHelperContext/objects/comfort/";
        private static final String DOM_NODE_ITEM = "../catalog63/catalog1055/DOMNodeList/methods/Item2486.html";
        private static final String HTML_NODE_ITEM = "../catalog63/catalog1781/HTMLNodeList/methods/Item3771.html";
        private static final String FIND_METADATA_BY_FULL_NAME =
            "../catalog63/catalog272/ConfigurationMetadataObject/methods/FindByFullName2374.html";
        private static final String CATALOG_METADATA = "../catalog63/catalog272/catalog1506/object1542.html";
        private static final String DOCUMENT_METADATA = "../catalog63/catalog272/catalog1506/object1510.html";
        private static final VirtualTypeDocumentation REFERENCE = new VirtualTypeDocumentation(
            99001, "AnyRef", "ЛюбаяСсылка",
            """
            <p>A composite type for references in the configuration. The set of concrete reference types depends on the configuration.</p>
            <ul>
                <li><a href="../catalog125/catalog126/object129.html">CatalogRef.&lt;Catalog name&gt;</a></li>
                <li><a href="../catalog125/catalog143/object147.html">DocumentRef.&lt;Document name&gt;</a></li>
                <li><a href="../catalog125/catalog132/object135.html">EnumRef.&lt;Enumeration name&gt;</a></li>
                <li><a href="../catalog125/catalog676/object680.html">ExchangePlanRef.&lt;Exchange plan name&gt;</a></li>
                <li><a href="../catalog125/catalog433/object444.html">ChartOfCharacteristicTypesRef.&lt;Chart of characteristic types name&gt;</a></li>
                <li><a href="../catalog125/catalog445/object456.html">ChartOfAccountsRef.&lt;Chart of accounts name&gt;</a></li>
                <li><a href="../catalog125/catalog474/object478.html">ChartOfCalculationTypesRef.&lt;Chart of calculation types name&gt;</a></li>
                <li><a href="../catalog125/catalog702/object706.html">BusinessProcessRef.&lt;Business process name&gt;</a></li>
                <li><a href="../catalog125/catalog702/object715.html">BusinessProcessRoutePointRef.&lt;Business process name&gt;</a></li>
                <li><a href="../catalog125/catalog719/object723.html">TaskRef.&lt;Task name&gt;</a></li>
            </ul>
            """
                + "<p>Use AnyRef in a documentation comment when a value can be a reference of an unspecified kind. "
                + "For reference types that support <code>GetObject()</code>, the result is "
                + "<a href=\"AnyObject.html\">AnyObject</a> or Undefined. Enumeration references do not provide "
                + "<code>GetObject()</code>.</p>",
            """
            <p>Составной тип ссылок конфигурации. Состав конкретных типов ссылок зависит от конфигурации.</p>
            <ul>
                <li><a href="../catalog125/catalog126/object129.html">СправочникСсылка.&lt;Имя справочника&gt;</a></li>
                <li><a href="../catalog125/catalog143/object147.html">ДокументСсылка.&lt;Имя документа&gt;</a></li>
                <li><a href="../catalog125/catalog132/object135.html">ПеречислениеСсылка.&lt;Имя перечисления&gt;</a></li>
                <li><a href="../catalog125/catalog676/object680.html">ПланОбменаСсылка.&lt;Имя плана обмена&gt;</a></li>
                <li><a href="../catalog125/catalog433/object444.html">ПланВидовХарактеристикСсылка.&lt;Имя плана видов характеристик&gt;</a></li>
                <li><a href="../catalog125/catalog445/object456.html">ПланСчетовСсылка.&lt;Имя плана счетов&gt;</a></li>
                <li><a href="../catalog125/catalog474/object478.html">ПланВидовРасчетаСсылка.&lt;Имя плана видов расчета&gt;</a></li>
                <li><a href="../catalog125/catalog702/object706.html">БизнесПроцессСсылка.&lt;Имя бизнес-процесса&gt;</a></li>
                <li><a href="../catalog125/catalog702/object715.html">ТочкаМаршрутаБизнесПроцессаСсылка.&lt;Имя бизнес-процесса&gt;</a></li>
                <li><a href="../catalog125/catalog719/object723.html">ЗадачаСсылка.&lt;Имя задачи&gt;</a></li>
            </ul>
            """
                + "<p>Используйте ЛюбаяСсылка в документирующем комментарии, если значение может быть ссылкой "
                + "неизвестного вида. Если тип ссылки поддерживает <code>ПолучитьОбъект()</code>, "
                + "результат имеет тип <a href=\"AnyObject.html\">СсылочныйОбъект</a> или Неопределено. "
                + "У ссылок на значения перечислений метода <code>ПолучитьОбъект()</code> нет.</p>");
        private static final VirtualTypeDocumentation OBJECT = new VirtualTypeDocumentation(
            99002, "AnyObject", "СсылочныйОбъект",
            """
            <p>A virtual type provided by Comfort for BSL code analysis. It combines the following object types.</p>
            <ul>
                <li><a href="../catalog125/catalog126/object130.html">CatalogObject.&lt;Catalog name&gt;</a></li>
                <li><a href="../catalog125/catalog143/object146.html">DocumentObject.&lt;Document name&gt;</a></li>
                <li><a href="../catalog125/catalog676/object679.html">ExchangePlanObject.&lt;Exchange plan name&gt;</a></li>
                <li><a href="../catalog125/catalog433/object460.html">ChartOfCharacteristicTypesObject.&lt;Chart of characteristic types name&gt;</a></li>
                <li><a href="../catalog125/catalog445/object454.html">ChartOfAccountsObject.&lt;Chart of accounts name&gt;</a></li>
                <li><a href="../catalog125/catalog474/object477.html">ChartOfCalculationTypesObject.&lt;Chart of calculation types name&gt;</a></li>
                <li><a href="../catalog125/catalog702/object707.html">BusinessProcessObject.&lt;Business process name&gt;</a></li>
                <li><a href="../catalog125/catalog719/object724.html">TaskObject.&lt;Task name&gt;</a></li>
            </ul>
            """
                + "<p>Use AnyObject in a documentation comment for a value that can be an object of any of those kinds. "
                + "The available properties and methods depend on the concrete object type. "
                + "<code>GetObject()</code> on <a href=\"AnyRef.html\">AnyRef</a> has the inferred return type "
                + "AnyObject or Undefined.</p>",
            """
            <p>Виртуальный тип Комфорта для анализа BSL. Объединяет следующие объектные типы.</p>
            <ul>
                <li><a href="../catalog125/catalog126/object130.html">СправочникОбъект.&lt;Имя справочника&gt;</a></li>
                <li><a href="../catalog125/catalog143/object146.html">ДокументОбъект.&lt;Имя документа&gt;</a></li>
                <li><a href="../catalog125/catalog676/object679.html">ПланОбменаОбъект.&lt;Имя плана обмена&gt;</a></li>
                <li><a href="../catalog125/catalog433/object460.html">ПланВидовХарактеристикОбъект.&lt;Имя плана видов характеристик&gt;</a></li>
                <li><a href="../catalog125/catalog445/object454.html">ПланСчетовОбъект.&lt;Имя плана счетов&gt;</a></li>
                <li><a href="../catalog125/catalog474/object477.html">ПланВидовРасчетаОбъект.&lt;Имя плана видов расчета&gt;</a></li>
                <li><a href="../catalog125/catalog702/object707.html">БизнесПроцессОбъект.&lt;Имя бизнес-процесса&gt;</a></li>
                <li><a href="../catalog125/catalog719/object724.html">ЗадачаОбъект.&lt;Имя задачи&gt;</a></li>
            </ul>
            """
                + "<p>Используйте СсылочныйОбъект в документирующем комментарии, если значение может быть объектом "
                + "любого из этих видов. Свойства и методы зависят от конкретного типа объекта. "
                + "Для <code>ПолучитьОбъект()</code> у <a href=\"AnyRef.html\">ЛюбаяСсылка</a> "
                + "Комфорт определяет тип результата СсылочныйОбъект или Неопределено.</p>");
        private static final VirtualTypeDocumentation MANAGER = new VirtualTypeDocumentation(
            99003, "AnyManager", "СсылочныйМенеджер",
            """
            <p>A virtual type provided by Comfort for BSL code analysis. It combines managers of the following reference types.</p>
            <ul>
                <li><a href="../catalog125/catalog126/object128.html">CatalogManager.&lt;Catalog name&gt;</a></li>
                <li><a href="../catalog125/catalog143/object145.html">DocumentManager.&lt;Document name&gt;</a></li>
                <li><a href="../catalog125/catalog132/object134.html">EnumManager.&lt;Enumeration name&gt;</a></li>
                <li><a href="../catalog125/catalog676/object678.html">ExchangePlanManager.&lt;Exchange plan name&gt;</a></li>
                <li><a href="../catalog125/catalog433/object441.html">ChartOfCharacteristicTypesManager.&lt;Chart of characteristic types name&gt;</a></li>
                <li><a href="../catalog125/catalog445/object453.html">ChartOfAccountsManager.&lt;Chart of accounts name&gt;</a></li>
                <li><a href="../catalog125/catalog474/object476.html">ChartOfCalculationTypesManager.&lt;Chart of calculation types name&gt;</a></li>
                <li><a href="../catalog125/catalog702/object705.html">BusinessProcessManager.&lt;Business process name&gt;</a></li>
                <li><a href="../catalog125/catalog719/object722.html">TaskManager.&lt;Task name&gt;</a></li>
            </ul>
            """
                + "<p>Use AnyManager in a documentation comment when the concrete manager type is unknown. "
                + "The available properties and methods depend on the concrete manager type.</p>",
            """
            <p>Виртуальный тип Комфорта для анализа BSL. Объединяет менеджеры следующих видов ссылочных объектов.</p>
            <ul>
                <li><a href="../catalog125/catalog126/object128.html">СправочникМенеджер.&lt;Имя справочника&gt;</a></li>
                <li><a href="../catalog125/catalog143/object145.html">ДокументМенеджер.&lt;Имя документа&gt;</a></li>
                <li><a href="../catalog125/catalog132/object134.html">ПеречислениеМенеджер.&lt;Имя перечисления&gt;</a></li>
                <li><a href="../catalog125/catalog676/object678.html">ПланОбменаМенеджер.&lt;Имя плана обмена&gt;</a></li>
                <li><a href="../catalog125/catalog433/object441.html">ПланВидовХарактеристикМенеджер.&lt;Имя плана видов характеристик&gt;</a></li>
                <li><a href="../catalog125/catalog445/object453.html">ПланСчетовМенеджер.&lt;Имя плана счетов&gt;</a></li>
                <li><a href="../catalog125/catalog474/object476.html">ПланВидовРасчетаМенеджер.&lt;Имя плана видов расчета&gt;</a></li>
                <li><a href="../catalog125/catalog702/object705.html">БизнесПроцессМенеджер.&lt;Имя бизнес-процесса&gt;</a></li>
                <li><a href="../catalog125/catalog719/object722.html">ЗадачаМенеджер.&lt;Имя задачи&gt;</a></li>
            </ul>
            """
                + "<p>Указывайте СсылочныйМенеджер в документирующем комментарии, если конкретный тип менеджера "
                + "неизвестен. Свойства и методы зависят от конкретного типа менеджера.</p>");
        // Коды DOMNode и HTMLNode из модели платформы. EDT использует их в ссылках на типы.
        private static final VirtualTypeDocumentation DOM_NODE = new VirtualTypeDocumentation(
            1056, "DOMNode", "УзелDOM",
            "<p>A generic node in a DOM tree, such as a document, an element, text, or a comment. "
                + "For example, <a href=\"" + DOM_NODE_ITEM + "\">DOMNodeList.Item()</a> "
                + "returns a <a href=\"DOMNode.html\">DOMNode</a>. Use the <code>NodeType</code> property "
                + "to determine the kind of node.</p>"
                + "<p>Use DOMNode in a documentation comment when the concrete node kind is unknown. "
                + "Comfort includes members of the possible node kinds in completion. "
                + "The available members at runtime depend on the concrete node kind. "
                + "For a node of an HTML document, see <a href=\"HTMLNode.html\">HTMLNode</a>.</p>",
            "<p>Общий тип узла дерева DOM. Узлом может быть, например, документ, элемент, текст или комментарий. "
                + "Метод <a href=\"" + DOM_NODE_ITEM + "\">СписокУзловDOM.Элемент()</a> "
                + "возвращает <a href=\"DOMNode.html\">УзелDOM</a>. Вид узла можно узнать по свойству "
                + "<code>ТипУзла</code>.</p>"
                + "<p>Указывайте УзелDOM в документирующем комментарии, если конкретный вид узла неизвестен. "
                + "Комфорт предлагает в автодополнении свойства и методы возможных видов узлов. "
                + "При выполнении доступные члены зависят от вида узла. "
                + "Для узлов HTML-документа см. <a href=\"HTMLNode.html\">УзелHTML</a>.</p>");
        private static final VirtualTypeDocumentation HTML_NODE = new VirtualTypeDocumentation(
            1763, "HTMLNode", "УзелHTML",
            "<p>A generic node in an HTML document tree, such as an element, text, or a comment. "
                + "For example, <a href=\"" + HTML_NODE_ITEM + "\">HTMLNodeList.Item()</a> "
                + "returns an <a href=\"HTMLNode.html\">HTMLNode</a>. Use the <code>NodeType</code> property "
                + "to determine the kind of node.</p>"
                + "<p>Use HTMLNode in a documentation comment when the concrete node kind is unknown. "
                + "Comfort includes members of the possible node kinds in completion. "
                + "The available members at runtime depend on the concrete node kind. "
                + "For a node of a DOM tree, see <a href=\"DOMNode.html\">DOMNode</a>.</p>",
            "<p>Общий тип узла дерева HTML-документа. Узлом может быть, например, элемент, текст или комментарий. "
                + "Метод <a href=\"" + HTML_NODE_ITEM + "\">СписокУзловHTML.Элемент()</a> "
                + "возвращает <a href=\"HTMLNode.html\">УзелHTML</a>. Вид узла можно узнать по свойству "
                + "<code>ТипУзла</code>.</p>"
                + "<p>Указывайте УзелHTML в документирующем комментарии, если конкретный вид узла неизвестен. "
                + "Комфорт предлагает в автодополнении свойства и методы возможных видов узлов. "
                + "При выполнении доступные члены зависят от вида узла. "
                + "Для узлов дерева DOM см. <a href=\"DOMNode.html\">УзелDOM</a>.</p>");
        private static final VirtualTypeDocumentation METADATA_OBJECT = new VirtualTypeDocumentation(
            194, "MetadataObject", "ОбъектМетаданных",
            "<p>A common type for configuration metadata objects, such as a "
                + "<a href=\"" + CATALOG_METADATA + "\">catalog metadata object</a> or a "
                + "<a href=\"" + DOCUMENT_METADATA + "\">document metadata object</a>. "
                + "For example, <a href=\"" + FIND_METADATA_BY_FULL_NAME + "\">Metadata.FindByFullName()</a> "
                + "returns a <a href=\"MetadataObject.html\">MetadataObject</a>.</p>"
                + "<p>Use MetadataObject in a documentation comment when the concrete kind is unknown. "
                + "Comfort offers properties and methods of possible metadata types in completion. "
                + "At runtime, the available members depend on the kind of metadata object.</p>",
            "<p>Общий тип объектов метаданных конфигурации, например "
                + "<a href=\"" + CATALOG_METADATA + "\">метаданных справочника</a> или "
                + "<a href=\"" + DOCUMENT_METADATA + "\">метаданных документа</a>. "
                + "Метод <a href=\"" + FIND_METADATA_BY_FULL_NAME + "\">Метаданные.НайтиПоПолномуИмени()</a> "
                + "возвращает <a href=\"MetadataObject.html\">ОбъектМетаданных</a>.</p>"
                + "<p>Указывайте ОбъектМетаданных в документирующем комментарии, если конкретный вид метаданных "
                + "неизвестен. Комфорт предлагает в автодополнении свойства и методы возможных типов метаданных. "
                + "При выполнении доступные члены зависят от вида объекта метаданных.</p>");
        private static final List<VirtualTypeDocumentation> PAGES =
            List.of(REFERENCE, OBJECT, MANAGER, DOM_NODE, HTML_NODE, METADATA_OBJECT);

        private static VirtualTypeDocumentation byName(String name)
        {
            for (var page : PAGES)
                if (page.en().equals(name))
                    return page;
            return null;
        }

        private String path()
        {
            return DIRECTORY + en + ".html";
        }

        private String treeNode(String pathAttribute)
        {
            return "<node id=\"00057O" + String.format(Locale.ROOT, "%05d", code) + "\" ru-name=\"" + ru + "\" en-name=\"" + en
                + "\" ru-element=\"" + ru + "\" en-element=\"" + en + "\" "
                + pathAttribute + "=\"" + path() + "\" catalog=\"false\"/>";
        }

        private InputStream stream(boolean russian)
        {
            String first = russian ? ru : en;
            String second = russian ? en : ru;
            String title = first + " (" + second + ")";
            String page = "<!DOCTYPE html><html lang=\"" + (russian ? "ru" : "en")
                + "\"><head><meta charset=\"utf-8\"><title>" + title + "</title></head><body>"
                + "<div class=\"pagetitle\">" + title + "</div><div id=\"title\" class=\"title\">"
                + "<span id=\"title:1\">" + first + "</span> (<span id=\"title:2\">" + second + "</span>)</div>"
                + "<div id=\"content\" class=\"content\" data-type=\"type\"><div class=\"chapter\">"
                + "<div class=\"chapter-title\">" + (russian ? "Описание:" : "Description:") + "</div>"
                + "<div id=\"description\" class=\"chapter-content\">"
                + (russian ? descriptionRu : descriptionEn) + "</div></div></div></body></html>";
            return new ByteArrayInputStream(page.getBytes(StandardCharsets.UTF_8));
        }

        private static InputStream addToTree(InputStream stream) throws IOException
        {
            byte[] original;
            try (stream)
            {
                original = stream.readAllBytes();
            }
            String originalContent = new String(original, StandardCharsets.UTF_8);
            // EDT 2026.1 читает href. Прежние версии читают v8uri.
            String pathAttribute = originalContent.contains(" v8uri=\"") ? "v8uri" : "href";
            String content = XmlReaderNamespaceLookup.addToTree(originalContent, pathAttribute);
            content = XmlCharacterDeletion.moveTreeNode(content);
            int closing = content.lastIndexOf("</root>");
            boolean added = closing >= 0 && !content.contains(DIRECTORY);
            log("satree.xml added=" + added + " pathAttribute=" + pathAttribute);
            if (!added)
                return new ByteArrayInputStream(content.equals(originalContent) ? original
                    : content.getBytes(StandardCharsets.UTF_8));
            var nodes = new StringBuilder("<node ru-name=\"Типы Комфорта\" en-name=\"Comfort types\">");
            for (var page : PAGES)
                nodes.append(page.treeNode(pathAttribute));
            nodes.append("</node>");
            return new ByteArrayInputStream((content.substring(0, closing) + nodes + content.substring(closing))
                .getBytes(StandardCharsets.UTF_8));
        }

        private static synchronized void log(String message)
        {
            if (!Activator.isWeavingAudit())
                return;
            try
            {
                var file = Activator.diagnosticPath("reference-object-documentation.log");
                Files.createDirectories(file.getParent());
                Files.writeString(file, OffsetDateTime.now() + " " + message + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
            catch (IOException | RuntimeException ignored)
            {
                // Ошибка записи диагностики не должна прерывать загрузку справки.
            }
        }
    }

    private static final class XmlCharacterDeletion
    {
        private static final String LOG = "temp-logs/xml-character-deletion.log";
        private static final String EN = "DeleteDisallowedXMLCharacters";
        private static final String RU = "УдалитьНедопустимыеСимволыXML";
        private static final String MANAGER_MODEL = "XMLStringProcessingManager.type";
        private static final String MANAGER_PAGE =
            "SyntaxHelperContext/objects/catalog63/catalog565/XMLStringProcessingManager.html";
        // Сохраняем адрес статьи для существующих ссылок и индекса поиска справки.
        private static final String METHOD_PAGE =
            "SyntaxHelperContext/objects/Global_context/methods/catalog1566/" + EN + "6255.html";
        private static final Pattern METHOD = Pattern.compile(
            "<methods name=\"" + EN + "\"[^>]*>.*?</methods>", Pattern.DOTALL);
        private static final Pattern GLOBAL_NODE = Pattern.compile(
            "<node id=\"(\\d{5})O00053M06255\"[^>]*>(?:</node>)?");
        private static final Pattern FIND_NODE = Pattern.compile("<node id=\"\\d{5}O02836M06281\"[^>]*>");
        private static final Pattern FIND_LINK = Pattern.compile(
            "<a [^>]+/FindDisallowedXMLCharacters6281\\.html\" id=\"method-0\">.*?</a>", Pattern.DOTALL);

        private static String correctModel(String content, String resource, boolean manager)
        {
            var method = METHOD.matcher(content);
            boolean present = method.find();
            String corrected = content;
            if (present)
            {
                if (manager)
                {
                    // Справка и подсказки EDT используют коды метода и параметров.
                    String member = method.group()
                        .replaceFirst("(<methods name=\"" + EN + "\")(?![^>]*\\bcode=)", "$1 code=\"6255\"")
                        .replaceFirst("(<params name=\"CharacterString\")(?![^>]*\\bcode=)", "$1 code=\"6070\"")
                        .replaceFirst("(<params name=\"Version\")(?![^>]*\\bcode=)", "$1 code=\"3033\"");
                    corrected = content.substring(0, method.start()) + member + content.substring(method.end());
                }
                else
                    corrected = content.substring(0, method.start()) + content.substring(method.end());
            }
            writePlatformCorrectionLog(LOG, "model=" + resource + " present=" + present
                + " changed=" + !content.equals(corrected));
            return corrected;
        }

        private static String moveTreeNode(String content)
        {
            var global = GLOBAL_NODE.matcher(content);
            var sibling = FIND_NODE.matcher(content);
            boolean hasGlobal = global.find();
            boolean hasSibling = sibling.find();
            writePlatformCorrectionLog(LOG, "satree.xml globalNode=" + hasGlobal + " managerMethods=" + hasSibling);
            if (!hasGlobal || !hasSibling)
                return content;

            String moved = global.group().replace("O00053M06255", "O02836M06255");
            StringBuilder tree = new StringBuilder(content);
            // Сначала редактируем правую позицию, чтобы левая не сместилась.
            if (global.start() < sibling.start())
                tree.insert(sibling.start(), moved).delete(global.start(), global.end());
            else
                tree.delete(global.start(), global.end()).insert(sibling.start(), moved);
            return tree.toString();
        }

        private static String addManagerPageLink(String content, String resource, boolean russian)
        {
            var find = FIND_LINK.matcher(content);
            boolean added = !content.contains(EN) && find.find();
            writePlatformCorrectionLog(LOG, "manager-page=" + resource + " added=" + added);
            if (!added)
                return content;

            String label = russian ? "<span id=\"method-1:1\">" + RU + "</span> (<span id=\"method-1:2\">"
                + EN + "</span>)" : EN;
            String link = "<br><a href=\"../../../../" + METHOD_PAGE + "\" id=\"method-1\">" + label + "</a>";
            return content.substring(0, find.end()) + link + content.substring(find.end());
        }

        private static InputStream methodPage(boolean russian)
        {
            String owner = russian ? "ОбработкаСтрокиXML" : "XMLStringProcessing";
            String name = russian ? RU : EN;
            String qualifiedName = owner + "." + name;
            String source = russian ? "СтрокаСимволов" : "CharacterString";
            String version = russian ? "Версия" : "Version";
            String string = russian ? "Строка" : "String";
            String page = """
                <!DOCTYPE html><html lang="%s"><head><meta charset="utf-8">
                <link href="../../../../../style.css" rel="stylesheet"><title>%s</title></head><body>
                <div class="pagetitle">%s</div>
                <div id="title" class="title">%s</div><div id="heading" class="heading">%s</div>
                <div class="since">%s</div>
                <div id="content" class="content" data-type="function">
                <div class="chapter"><div class="chapter-title">%s</div>
                <div class="chapter-content">%s(&lt;%s&gt;, &lt;%s&gt;)</div></div>
                <div class="chapter"><div class="chapter-title">%s</div><div class="chapter-content">
                <div class="parameter"><div class="parameter-title"><span id="parameter-0" data-optional="0" data-code="6070">%s</span> (%s)</div>
                <div class="parameter-content"><div class="types"><a href="../../../../../SyntaxHelperLanguage/def_String.html" id="parameter-0-type-0">%s</a></div>
                <div class="description" id="parameter-0-description">%s</div></div></div>
                <div class="parameter"><div class="parameter-title"><span id="parameter-1" data-optional="1" data-code="3033">%s</span> (%s)</div>
                <div class="parameter-content"><div class="types"><a href="../../../../../SyntaxHelperLanguage/def_String.html" id="parameter-1-type-0">%s</a></div>
                <div class="description" id="parameter-1-description">%s</div></div></div></div></div>
                <div class="chapter"><div class="chapter-title">%s</div><div class="chapter-content">
                <div class="types"><a href="../../../../../SyntaxHelperLanguage/def_String.html" id="type-0">%s</a></div>
                <div class="description" id="return">%s</div></div></div>
                <div class="chapter"><div class="chapter-title">%s</div><div class="chapter-content" id="description">%s</div></div>
                <div class="chapter"><div class="chapter-title">%s</div><div class="chapter-content">
                <div id="availability" data-envs="thinclient mobilethinclient server thickclient externalconn mobilethickclient mobileserver mobilestandaloneserver">%s</div>
                </div></div></div></body></html>
                """.formatted(russian ? "ru" : "en", qualifiedName, qualifiedName,
                    russian ? "<span id=\"title:1\">" + owner + "</span> (<span id=\"title:2\">XMLStringProcessing</span>)" : owner,
                    russian ? "<span id=\"heading:1\">" + RU + "</span> (<span id=\"heading:2\">" + EN + "</span>)" : name,
                    russian ? "Доступен, начиная с версии 8.3.20." : "Available since version 8.3.20.",
                    russian ? "Синтаксис:" : "Syntax:", qualifiedName, source, version,
                    russian ? "Параметры:" : "Parameters:", source, russian ? "обязательный" : "required", string,
                    russian ? "Строка, из которой удаляются недопустимые символы." : "The string to clean.",
                    version, russian ? "необязательный" : "optional", string,
                    russian ? "Версия XML для проверки символов. Допустимые значения: «1.0» и «1.1»."
                        : "The XML version used to check characters. Accepted values are \"1.0\" and \"1.1\".",
                    russian ? "Возвращаемое значение:" : "Return value:", string,
                    russian ? "Строка после удаления недопустимых символов." : "The string with disallowed characters removed.",
                    russian ? "Описание:" : "Description:",
                    russian ? "Удаляет из строки символы, недопустимые в указанной версии XML."
                        : "Removes characters that the specified XML version does not allow.",
                    russian ? "Доступность:" : "Availability:",
                    russian ? "Тонкий клиент, мобильный клиент, сервер, толстый клиент, внешнее соединение, "
                        + "мобильное приложение (клиент), мобильное приложение (сервер), мобильный автономный сервер."
                        : "Thin client, mobile client, server, thick client, external connection, mobile application (client), "
                            + "mobile application (server), mobile standalone server.");
            writePlatformCorrectionLog(LOG, "method-page russian=" + russian);
            return new ByteArrayInputStream(page.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static final class XmlReaderNamespaceLookup
    {
        private static final String LOG = "temp-logs/xml-reader-lookup-namespace.log";
        private static final String DIRECTORY = "SyntaxHelperContext/objects/catalog63/catalog565/";
        private static final String EN = "LookupNamespaceURI";
        private static final String RU = "НайтиURIПространстваИмен";
        private static final String CODE = "2628";
        private static final String PARAMETER_CODE = "2482";
        private static final String TYPE_PAGE = DIRECTORY + "XMLReader.html";
        private static final String METHOD_LINK = "XMLReader/methods/" + EN + CODE + ".html";
        private static final String METHOD_PAGE = DIRECTORY + METHOD_LINK;
        private static final Pattern ENVIRONMENTS = Pattern.compile("<contextDef environments=\"([^\"]+)\"");
        private static final Pattern READER_METHOD_ID = Pattern.compile("<node id=\"(\\d{5})O00566M\\d{5}\"");
        private static final Pattern METHOD_LINK_ID = Pattern.compile("id=\"method-(\\d+)\">");

        private static String addToModel(String content, String typeDirectory)
        {
            if (content.contains("name=\"" + EN + "\""))
            {
                writePlatformCorrectionLog(LOG, "model=" + typeDirectory + " result=already-present");
                return content;
            }
            var environments = ENVIRONMENTS.matcher(content);
            int contextEnd = content.lastIndexOf("  </contextDef>");
            if (!environments.find() || contextEnd < 0)
            {
                writePlatformCorrectionLog(LOG, "model=" + typeDirectory + " result=context-not-found");
                return content;
            }

            String stringType = "core:Type " + typeDirectory + "String.type#/0";
            // Сигнатура по образцу DOMDocument и XMLNamespaceContext. Код метода в справке привязан к типу-владельцу.
            String method = """
                    <methods name="%s" nameRu="%s" code="%s" retVal="true" retValType="%s core:Type %sUndefined.type#/0" environments="%s">
                      <paramSet minParams="1" maxParams="1">
                        <params name="Prefix" nameRu="Префикс" code="%s" type="%s" out="true"/>
                      </paramSet>
                    </methods>
                """.formatted(EN, RU, CODE, stringType, typeDirectory, environments.group(1), PARAMETER_CODE, stringType);
            writePlatformCorrectionLog(LOG, "model=" + typeDirectory + " result=added environments=" + environments.group(1));
            return content.substring(0, contextEnd) + method + content.substring(contextEnd);
        }

        private static String addToTree(String content, String pathAttribute)
        {
            var firstMethod = READER_METHOD_ID.matcher(content);
            if (content.contains(METHOD_PAGE) || !firstMethod.find())
            {
                writePlatformCorrectionLog(LOG, "satree.xml result=" + (content.contains(METHOD_PAGE)
                    ? "already-present" : "reader-methods-not-found"));
                return content;
            }
            String id = firstMethod.group(1) + "O00566M0" + CODE;
            String node = """
                <node id="%s" ru-name="%s" en-name="%s" ru-element="%s" en-element="%s" %s="%s" catalog="false"></node>
                """.formatted(id, RU, EN, RU, EN, pathAttribute, METHOD_PAGE).stripTrailing();
            writePlatformCorrectionLog(LOG, "satree.xml result=added id=" + id + " pathAttribute=" + pathAttribute);
            return content.substring(0, firstMethod.start()) + node + content.substring(firstMethod.start());
        }

        private static String addTypePageLink(String content, boolean russian)
        {
            var matches = METHOD_LINK_ID.matcher(content);
            int maxId = -1;
            int lastLink = -1;
            while (matches.find())
            {
                maxId = Math.max(maxId, Integer.parseInt(matches.group(1)));
                lastLink = matches.end();
            }
            int linkEnd = lastLink < 0 ? -1 : content.indexOf("</a>", lastLink);
            boolean alreadyPresent = content.contains(EN);
            writePlatformCorrectionLog(LOG, "type-page russian=" + russian + " result="
                + (alreadyPresent ? "already-present" : linkEnd < 0 ? "method-link-not-found" : "added"));
            if (alreadyPresent || linkEnd < 0)
                return content;

            String id = "method-" + (maxId + 1);
            String label = russian ? "<span id=\"" + id + ":1\">" + RU + "</span> (<span id=\"" + id + ":2\">"
                + EN + "</span>)" : EN;
            String link = "<br><a href=\"" + METHOD_LINK + "\" id=\"" + id + "\">" + label + "</a>";
            int insertAt = linkEnd + "</a>".length();
            return content.substring(0, insertAt) + link + content.substring(insertAt);
        }

        private static InputStream methodPage(boolean russian)
        {
            String namespaceMethod = russian ? RU : EN;
            String type = russian ? "ЧтениеXML" : "XMLReader";
            String title = type + "." + namespaceMethod + (russian ? " (XMLReader." + EN + ")" : "");
            String prefix = russian ? "Префикс" : "Prefix";
            String page = """
                <!DOCTYPE html><html lang="%s"><head><meta charset="utf-8">
                <link href="../../../../../../style.css" rel="stylesheet"><title>%s</title></head><body>
                <div class="pagetitle">%s</div>
                <div id="title" class="title">%s</div>
                <div id="heading" class="heading">%s</div>
                <div id="content" class="content" data-type="function">
                <div class="chapter"><div class="chapter-title">%s</div>
                <div class="chapter-content">%s(&lt;%s&gt;)</div></div>
                <div class="chapter"><div class="chapter-title">%s</div><div class="chapter-content">
                <div class="parameter"><div class="parameter-title"><span id="parameter-0" data-optional="0" data-code="%s">%s</span> (%s)</div>
                <div class="parameter-content"><div class="types">%s <a href="../../../../../../SyntaxHelperLanguage/def_String.html" id="parameter-0-type-0">%s</a>.</div>
                <div class="description" id="parameter-0-description">%s</div></div></div></div></div>
                <div class="chapter"><div class="chapter-title">%s</div><div class="chapter-content">
                <div class="types">%s <a href="../../../../../../SyntaxHelperLanguage/def_String.html" id="type-0">%s</a>,
                <a href="../../../../../../SyntaxHelperLanguage/def_Undefined.html" id="type-1">%s</a>.</div>
                <div class="description" id="return">%s</div></div></div>
                <div class="chapter"><div class="chapter-title">%s</div>
                <div class="chapter-content" id="description">%s</div></div></div></body></html>
                """.formatted(russian ? "ru" : "en", title, title,
                    russian ? "<span id=\"title:1\">ЧтениеXML</span> (<span id=\"title:2\">XMLReader</span>)" : type,
                    russian ? "<span id=\"heading:1\">" + RU + "</span> (<span id=\"heading:2\">" + EN + "</span>)"
                        : namespaceMethod,
                    russian ? "Синтаксис:" : "Syntax:", namespaceMethod, prefix, russian ? "Параметры:" : "Parameters:",
                    PARAMETER_CODE, prefix, russian ? "обязательный" : "required", russian ? "Тип:" : "Type:",
                    russian ? "Строка" : "String", russian ? "Префикс пространства имён." : "The namespace prefix.",
                    russian ? "Возвращаемое значение:" : "Return value:", russian ? "Тип:" : "Type:",
                    russian ? "Строка" : "String", russian ? "Неопределено" : "Undefined",
                    russian ? "URI пространства имён. Если префикс не найден, возвращается Неопределено."
                        : "The namespace URI, or Undefined if the prefix is not found.",
                    russian ? "Описание:" : "Description:",
                    russian ? "Ищет URI пространства имён по префиксу в текущем контексте чтения XML."
                        : "Looks up the namespace URI for the prefix in the current XML reader context.");
            writePlatformCorrectionLog(LOG, "method-page russian=" + russian + " result=generated");
            return new ByteArrayInputStream(page.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String correctPointInTimeRef(String content, String resource, boolean model, boolean russian)
    {
        if (model)
        {
            int versionStart = PLATFORM_MODEL_PREFIX.length();
            String version = resource.substring(versionStart, resource.indexOf('/', versionStart));
            return POINT_IN_TIME_REF_TYPES.matcher(content).replaceFirst("$1core:TypeSet v8:/TypeSets/AnyRef/"
                + Matcher.quoteReplacement(version) + "#/AnyRef$2");
        }
        return POINT_IN_TIME_REF_DOC_TYPES.matcher(content).replaceFirst("$1" + (russian ? "ЛюбаяСсылка" : "AnyRef")
            + "</span>.$2");
    }

    private static String correctMarkedForDeletion(String content, String resource, boolean model, int fileStart)
    {
        if (model)
        {
            int versionStart = PLATFORM_MODEL_PREFIX.length();
            String version = resource.substring(versionStart, resource.indexOf('/', versionStart));
            String original = "core:Type " + resource.substring(0, fileStart) + "$String_MetadataObject$Array.type#/0";
            return content.replace(original, "core:TypeSet v8:/TypeSets/AnyRef/" + version + "#/AnyRef");
        }
        return MARKED_FOR_DELETION_DOC_TYPE.matcher(content).replaceFirst(match ->
            Matcher.quoteReplacement(match.group(1) + ("Массив".equals(match.group(2)) ? " из " : " of ")
                + "<a href=\"../../../../../" + VirtualTypeDocumentation.DIRECTORY + "AnyRef.html\">"
                + ("Массив".equals(match.group(2)) ? "ЛюбаяСсылка" : "AnyRef") + "</a>."));
    }

    private static String correctDomMemberAvailability(String content, boolean russian)
    {
        return DOM_MEMBER_AVAILABILITY.matcher(content).replaceFirst(match ->
        {
            String description = match.group(4);
            // В некоторых версионных бандлах страницы по пути nl/en содержат русский текст.
            String label = russian || description.startsWith("Сервер") ? "Тонкий клиент" : "Thin client";
            return Matcher.quoteReplacement(match.group(1) + "thinclient " + match.group(2) + match.group(3)
                + label + ", " + description);
        });
    }

    private static String correctClientAvailability(String content, boolean russian, List<String> clients)
    {
        return DOCUMENTATION_AVAILABILITY.matcher(content).replaceFirst(match ->
        {
            List<String> environments = List.of(match.group(2).split(" "));
            boolean addThin = clients.contains("THIN_CLIENT") && !environments.contains("thinclient");
            boolean addWeb = clients.contains("WEB_CLIENT") && !environments.contains("webclient");
            boolean addThick = clients.contains("MNG_CLIENT") && clients.contains("CLIENT")
                && !environments.contains("thickclient");
            if (!addThin && !addWeb && !addThick)
                return Matcher.quoteReplacement(match.group());

            String prefix = (addThin ? "thinclient " : "") + (addWeb ? "webclient " : "")
                + (addThick ? "thickclient " : "");
            String labels = (addThin ? (russian ? "тонкий клиент, " : "thin client, ") : "")
                + (addWeb ? (russian ? "веб-клиент, " : "web-client, ") : "")
                + (addThick ? (russian ? "толстый клиент, " : "thick client, ") : "");
            String description = match.group(4);
            return Matcher.quoteReplacement(match.group(1) + prefix + match.group(2) + match.group(3)
                + Character.toUpperCase(labels.charAt(0)) + labels.substring(1)
                + Character.toLowerCase(description.charAt(0)) + description.substring(1));
        });
    }

    private static void logPlatformCorrection(String logName, String resource, boolean changed)
    {
        if (Activator.isWeavingAudit())
            writePlatformCorrectionLog(logName, "resource=" + resource + " changed=" + changed);
    }

    private static synchronized void writePlatformCorrectionLog(String logName, String detail)
    {
        try
        {
            var file = Activator.diagnosticPath(logName);
            Files.createDirectories(file.getParent());
            Files.writeString(file, OffsetDateTime.now() + " " + detail + "\r\n",
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException | RuntimeException ignored)
        {
            // Ошибка записи диагностики не должна прерывать загрузку платформы.
        }
    }

    private static String correctCollectionDocumentation(String content, String resource, VirtualTypeDocumentation node,
        boolean russian)
    {
        var links = COLLECTION_ELEMENT_LINKS.matcher(content);
        if (!links.find())
        {
            logCollectionDocumentation(resource, "section not matched");
            return content;
        }

        String href = links.group(1) + node.path();
        if (links.group().contains("\"" + href + "\""))
        {
            logCollectionDocumentation(resource, "already linked: " + href);
            return content;
        }

        logCollectionDocumentation(resource, "added link: " + href);
        String label = russian ? node.ru() : node.en();
        return content.substring(0, links.end()) + ", <a href=\"" + href + "\">" + label + "</a>"
            + content.substring(links.end());
    }

    private static synchronized void logCollectionDocumentation(String resource, String result)
    {
        if (!Activator.isWeavingAudit())
            return;
        try
        {
            var file = Activator.diagnosticPath("temp-logs/platform-collection-documentation.log");
            Files.createDirectories(file.getParent());
            Files.writeString(file, OffsetDateTime.now() + " resource=" + resource + " " + result
                + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException | RuntimeException ignored)
        {
            // Ошибка записи диагностики не должна прерывать загрузку справки.
        }
    }

    private static String addServerEnvironment(String content)
    {
        return SERVER_ENVIRONMENTS.matcher(content).replaceAll(match ->
        {
            String environments = match.group(2);
            return Matcher.quoteReplacement(match.group(1) + "SERVER"
                + (environments.isEmpty() ? "" : "," + environments) + match.group(3));
        });
    }

    // Для коллекции настройки штатных сред исправлены в EDT 2027.1.
    private static String addClientEnvironments(Pattern availability, String content, List<String> clients)
    {
        return availability.matcher(content).replaceAll(match ->
        {
            String value = match.group(2);
            var environments = new ArrayList<String>();
            if (!value.isEmpty())
                environments.addAll(List.of(value.split(",")));
            for (String client : clients)
            {
                if (!environments.contains(client))
                    environments.add(client);
            }
            return Matcher.quoteReplacement(match.group(1) + String.join(",", environments) + match.group(3));
        });
    }

    private static String correctDynamicListRowPair(String content, String typeDirectory)
    {
        // Ссылочный контекст добавляет вторые определения Ключ и Значение с типом Произвольный.
        String contextRef = " refContextDefs=\"" + typeDirectory + "KeyAndValue.type#//@contextDef\"";
        if (!content.contains(contextRef))
            return content;
        return content.replace(contextRef, "")
            .replace("<properties name=\"Key\"", "<properties code=\"1387\" name=\"Key\"")
            .replace("<properties name=\"Value\"", "<properties code=\"1386\" name=\"Value\"");
    }

    private static String correctDynamicListCellAppearances(String content, String typeDirectory)
    {
        // Состав пары задаётся внутри коллекции, как у специализации КлючИЗначение для строк списка.
        String element = "core:Type " + typeDirectory + "DynamicListCellAppearance.type#/0";
        String original = "<collectionElementTypes xsi:type=\"core:TypeContainerRef\" types=\"" + element + "\"/>";
        String specializedPair = """
            <collectionElementTypes xsi:type="core:TypeContainerDef">
              <types xsi:type="core:Type" name="KeyAndValue" nameRu="КлючИЗначение" environments="[SERVER,MOBILE_SERVER]"
                     createdByNewOperator="false" parentType="core:Type %1$sKeyAndValue.type#/0">
                <contextDef environments="[SERVER,MOBILE_SERVER]">
                  <properties name="Key" nameRu="Ключ" environments="[SERVER,MOBILE_SERVER]" code="1387" readable="true">
                    <typeContainer xsi:type="core:TypeContainerRef" types="core:Type %1$sArbitrary.type#/0"/>
                  </properties>
                  <properties name="Value" nameRu="Значение" environments="[SERVER,MOBILE_SERVER]" code="1386"
                              readable="true" writable="true">
                    <typeContainer xsi:type="core:TypeContainerRef" types="%2$s"/>
                  </properties>
                </contextDef>
              </types>
            </collectionElementTypes>""".formatted(typeDirectory, element);
        return content.replace(original, specializedPair);
    }

    private static String appendModelTypeReference(Pattern attribute, String content, String typeDirectory, String type)
    {
        return attribute.matcher(content).replaceFirst(match ->
        {
            String types = match.group(2);
            StringBuilder additional = new StringBuilder();
            appendModelType(additional, types, "core:Type " + typeDirectory, type);
            return Matcher.quoteReplacement(match.group(1) + types + additional + match.group(3));
        });
    }

    private static String correctModel(String content, boolean selection)
    {
        var signatures = (selection ? DATA_SELECTION_RESULT : DATA_PARAMETER).matcher(content);
        return signatures.replaceAll(signature ->
        {
            String types = signature.group(2);
            var reference = UNDEFINED_REFERENCE.matcher(types);
            if (!reference.find())
                return Matcher.quoteReplacement(signature.group());
            String prefix = reference.group(1);
            StringBuilder additional = new StringBuilder();
            if (!selection)
                appendModelType(additional, types, prefix, "MetadataObject");
            for (String type : DATA_OBJECT_TYPES)
                appendModelType(additional, types, prefix, type);
            for (String type : DATA_REFERENCE_TYPES)
                appendModelType(additional, types, prefix, type);
            return Matcher.quoteReplacement(signature.group(1) + types + additional + signature.group(3));
        });
    }

    private static void appendModelType(StringBuilder additional, String existing, String prefix, String type)
    {
        String reference = prefix + type + ".type#/0";
        if (!existing.contains(reference))
            additional.append(' ').append(reference);
    }

    private static String correctDocumentation(String content, String code, boolean russian)
    {
        String parameter = "id=\"parameter-1\" data-optional=\"1\" data-code=\"" + code + "\"";
        if (!content.contains(parameter))
            return content;
        String type = "<span id=\"parameter-1-type-0\">";
        return content.replace(type + (russian ? "Метаданные" : "Metadata") + "</span>",
            type + (russian ? "ОбъектМетаданных" : "MetadataObject") + "</span>");
    }

    /** Состав виртуальных наборов метаданных берётся из индекса типов проекта. */
    public static String tableCommandBarName(String tableName, Enum<?> location, Boolean showCommandBar)
    {
        return tableName == null || tableName.isBlank() || Boolean.FALSE.equals(showCommandBar)
            || (location != null && "NONE".equals(location.name())) ? null : tableName + "КоманднаяПанель";
    }

    public static void addTableCommandBars(Object items, Object inferrer, Object form, Object creator,
        Object provider, Object version, MethodHandle resolveType, MethodHandle createProperty)
    {
        try
        {
            // Ранний бандл не импортирует модель формы. Методы модели берём из загрузчика EDT.
            var itemProperties = (Map<?, ?>) creator.getClass()
                .getMethod("getPropertiesOfFormItemWithChildrenItems").invoke(creator);
            if (itemProperties.isEmpty())
                return;
            var panelContexts = (Map<?, ?>) creator.getClass().getMethod("formItemCommandBarContextDef").invoke(creator);
            ClassLoader loader = resolveType.type().parameterType(0).getClassLoader();
            Class<?> tableClass = loader.loadClass("com._1c.g5.v8.dt.form.model.Table");
            Class<?> propertyClass = loader.loadClass("com._1c.g5.v8.dt.mcore.Property");
            Method getName = propertyClass.getMethod("getName");
            Method getNameRu = propertyClass.getMethod("getNameRu");
            var names = new HashSet<String>();
            for (Object property : itemProperties.values())
            {
                for (Method getter : List.of(getName, getNameRu))
                    if (getter.invoke(property) instanceof String name)
                        names.add(name.toLowerCase(Locale.ROOT));
            }

            var typeClass = loader.loadClass("com._1c.g5.v8.dt.mcore.Type");
            var contextClass = loader.loadClass("com._1c.g5.v8.dt.mcore.ContextDef");
            var types = (List<?>) propertyClass.getMethod("getTypes").invoke(items);
            Object itemsContext = typeClass.getMethod("getContextDef").invoke(types.get(0));
            @SuppressWarnings("unchecked")
            var properties = (List<Object>) contextClass.getMethod("getProperties").invoke(itemsContext);

            var formClass = loader.loadClass("com._1c.g5.v8.dt.form.model.Form");
            Object resource = formClass.getMethod("eResource").invoke(form);
            var eObjectClass = loader.loadClass("org.eclipse.emf.ecore.EObject");
            Method setSource = loader.loadClass("com._1c.g5.v8.dt.mcore.DerivedProperty")
                .getMethod("setSource", eObjectClass);
            Method getLocation = tableClass.getMethod("getCommandBarLocation");
            Method getShowCommandBar = tableClass.getMethod("getShowCommandBar");
            Method getAutoCommandBar = tableClass.getMethod("getAutoCommandBar");
            Object panelType = null;
            var additions = new ArrayList<>();
            for (var entry : itemProperties.entrySet())
            {
                Object table = entry.getKey();
                if (!tableClass.isInstance(table))
                    continue;
                String tableName = (String) getName.invoke(entry.getValue());
                var location = (Enum<?>) getLocation.invoke(table);
                var show = (Boolean) getShowCommandBar.invoke(table);
                String name = tableCommandBarName(tableName, location, show);
                if (name == null || !names.add(name.toLowerCase(Locale.ROOT)))
                    continue;
                if (panelType == null)
                    panelType = resolveType.invoke(inferrer, "FormGroupExtensionForACommandBar", provider, version, resource);
                Object panelContext = panelContexts.get(table);
                if (panelContext == null)
                {
                    Class<?> factory = loader.loadClass("com._1c.g5.v8.dt.mcore.McoreFactory");
                    panelContext = factory.getMethod("createContextDef").invoke(factory.getField("eINSTANCE").get(null));
                }
                Object property = createProperty.invoke(inferrer, resource, panelType, name, name, panelContext,
                    provider, version);
                Object panel = getAutoCommandBar.invoke(table);
                if (panel != null)
                    setSource.invoke(property, panel);
                additions.add(property);
            }
            properties.addAll(additions);
        }
        catch (Throwable failure)
        {
            if (failure instanceof Error error && !(error instanceof LinkageError))
                throw error;
            // При отсутствии совместимой модели сохраняем штатные элементы формы.
        }
    }

    private static final class TableCommandBars
    {
        private static final String TYPE = "Lcom/_1c/g5/v8/dt/mcore/Type;";
        private static final String PROPERTY = "Lcom/_1c/g5/v8/dt/mcore/Property;";
        private static final String CONTEXT = "Lcom/_1c/g5/v8/dt/mcore/ContextDef;";
        private static final String RESOURCE = "Lorg/eclipse/emf/ecore/resource/Resource;";
        private static final String PROVIDER = "Lcom/_1c/g5/v8/dt/platform/IEObjectProvider;";
        private static final String VERSION = "Lcom/_1c/g5/v8/dt/platform/version/Version;";
        private static final String STRING = "Ljava/lang/String;";
        private static final String CREATE_ITEMS =
            "(" + TYPE + STRING + STRING + CONTEXT + "Ljava/util/Collection;)" + PROPERTY;

        private static byte[] transform(String className, byte[] bytes)
        {
            String owner = className.replace('.', '/');
            var reader = new ClassReader(bytes);
            var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            var matched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    var original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    String arguments = "(Lcom/_1c/g5/v8/dt/form/model/Form;" + TYPE
                        + "Lcom/_1c/g5/v8/dt/internal/form/item/command/ContextDefPropertyByFormItemCreator;"
                        + PROVIDER + VERSION + ")";
                    if (!"addDynamicPropertyToForm".equals(name)
                        || !(descriptor.equals(arguments + "Z") || descriptor.equals(arguments + "V")))
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String target, String method, String desc,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, target, method, desc, isInterface);
                            if (!owner.equals(target) || !"createDynamicProperties".equals(method)
                                || !CREATE_ITEMS.equals(desc))
                                return;
                            // На стеке уже готовое свойство Items, которое EDT затем добавит в контекст формы.
                            super.visitInsn(Opcodes.DUP);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitVarInsn(Opcodes.ALOAD, 3);
                            super.visitVarInsn(Opcodes.ALOAD, 4);
                            super.visitVarInsn(Opcodes.ALOAD, 5);
                            super.visitLdcInsn(new Handle(Opcodes.H_INVOKESPECIAL, owner, "getResolvedType",
                                "(" + STRING + PROVIDER + VERSION + RESOURCE + ")" + TYPE, false));
                            super.visitLdcInsn(new Handle(Opcodes.H_INVOKESPECIAL, owner, "createDynamicPropertyWithName",
                                "(" + RESOURCE + TYPE + STRING + STRING + CONTEXT + PROVIDER + VERSION + ")"
                                    + PROPERTY, false));
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "addTableCommandBars",
                                "(" + "Ljava/lang/Object;".repeat(6) + "Ljava/lang/invoke/MethodHandle;".repeat(2)
                                    + ")V", false);
                            matched.set(true);
                        }
                    };
                }
            }, 0);
            return matched.get() ? writer.toByteArray() : null;
        }

    }

    private static final class ReferenceObjectWeaving implements WeavingHook
    {
        private static final String RESOURCE = "com._1c.g5.v8.dt.platform.resource.PlatformElementResource";
        private static final String FILTER = "com._1c.g5.v8.dt.md.MdTypeSetTypesProvider$FilterByCategory";
        private static final String SCOPE_PROVIDER = "com._1c.g5.v8.dt.bsl.scoping.BslGlobalScopeProvider";
        private static final String SCOPE_TYPE = "org/eclipse/xtext/scoping/IScope";
        private static final String BRIDGE = "tormozit/early/PlatformDocWeaving";
        private static final String TYPE_SCOPE = "tormozit.referenceObject.scope";
        private static final String SETS_PREFIX = "v8:/TypeSets/Md/";
        private static final Set<String> OBJECT_CATEGORIES = Set.of("CatalogObject", "DocumentObject", "ExchangePlanObject",
            "ChartOfCharacteristicTypesObject", "ChartOfAccountsObject", "ChartOfCalculationTypesObject",
            "BusinessProcessObject", "TaskObject");
        private static final Set<String> MANAGER_CATEGORIES = Set.of("CatalogManager", "DocumentManager", "EnumManager",
            "ExchangePlanManager", "ChartOfCharacteristicTypesManager", "ChartOfAccountsManager",
            "ChartOfCalculationTypesManager", "BusinessProcessManager", "TaskManager");
        private static final Pattern TYPE_SET = Pattern.compile(
            "<core:TypeSet\\s+name=\"([^\"]+)\"[^>]*?\\bbaseTypes=\"([^\"]+)\"[^>]*>");

        @Override
        public void weave(WovenClass woven)
        {
            String target = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING
                || (!RESOURCE.equals(target) && !FILTER.equals(target) && !SCOPE_PROVIDER.equals(target)))
                return;
            try
            {
                byte[] result = transform(target, woven.getBytes());
                log("weave class=" + target + " matched=" + (result != null));
                if (result == null)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(result);
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static byte[] transform(String target, byte[] bytes)
        {
            boolean resource = RESOURCE.equals(target);
            boolean filter = FILTER.equals(target);
            String method = resource ? "getInputStream" : filter ? "test" : "getScope";
            String descriptor = resource ? "()" + STREAM : filter
                ? "(Lorg/eclipse/xtext/resource/IEObjectDescription;)Z"
                : "(Lorg/eclipse/emf/ecore/resource/Resource;Lorg/eclipse/emf/ecore/EReference;"
                    + "Lcom/google/common/base/Predicate;)L" + SCOPE_TYPE + ";";
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean changed = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                    if (!method.equals(name) || !descriptor.equals(desc))
                        return mv;

                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String desc,
                            boolean isInterface)
                        {
                            if (filter && opcode == Opcodes.INVOKEVIRTUAL && "java/lang/String".equals(owner)
                                && "equals".equals(called) && "(Ljava/lang/Object;)Z".equals(desc))
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "matchesReferenceObjectCategory",
                                    "(Ljava/lang/String;Ljava/lang/Object;)Z", false);
                                changed.set(true);
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN && !filter)
                            {
                                if (resource)
                                {
                                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                                    mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, RESOURCE.replace('.', '/'), "getURI",
                                        "()Lorg/eclipse/emf/common/util/URI;", false);
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/String", "valueOf",
                                        "(Ljava/lang/Object;)Ljava/lang/String;", false);
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "addReferenceObjectType",
                                        "(" + STREAM + "Ljava/lang/String;)" + STREAM, false);
                                }
                                else
                                {
                                    mv.visitVarInsn(Opcodes.ALOAD, 2);
                                    mv.visitVarInsn(Opcodes.ALOAD, 3);
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "addReferenceObjectScope",
                                        "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false);
                                    mv.visitTypeInsn(Opcodes.CHECKCAST, SCOPE_TYPE);
                                }
                                changed.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return changed.get() ? writer.toByteArray() : null;
        }

        private static synchronized void log(String message)
        {
            if (!Activator.isWeavingAudit())
                return;
            try
            {
                var file = Activator.diagnosticPath("reference-object-weaving.log");
                Files.createDirectories(file.getParent());
                Files.writeString(file, OffsetDateTime.now() + " " + message + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
            catch (IOException | RuntimeException ignored)
            {
                // Ошибка записи диагностики не должна прерывать загрузку платформы.
            }
        }
    }

    public static InputStream addReferenceObjectType(InputStream stream, String resource) throws IOException
    {
        if (stream == null || !resource.startsWith(ReferenceObjectWeaving.SETS_PREFIX))
            return stream;
        byte[] original;
        try (stream)
        {
            original = stream.readAllBytes();
        }
        String content = new String(original, StandardCharsets.UTF_8);
        var typeSets = ReferenceObjectWeaving.TYPE_SET.matcher(content);
        var bases = new java.util.LinkedHashMap<String, String>();
        while (typeSets.find())
            bases.put(typeSets.group(1), typeSets.group(2));
        int closing = content.lastIndexOf("</xmi:XMI>");
        if (closing < 0)
        {
            ReferenceObjectWeaving.log("resource=" + resource + " missing closing XMI tag");
            return new ByteArrayInputStream(original);
        }
        String rows = virtualTypeSetRow(resource, content, bases, VirtualTypeDocumentation.OBJECT,
            ReferenceObjectWeaving.OBJECT_CATEGORIES)
            + virtualTypeSetRow(resource, content, bases, VirtualTypeDocumentation.MANAGER,
                ReferenceObjectWeaving.MANAGER_CATEGORIES);
        if (rows.isEmpty())
            return new ByteArrayInputStream(original);
        String corrected = content.substring(0, closing) + rows + content.substring(closing);
        return new ByteArrayInputStream(corrected.getBytes(StandardCharsets.UTF_8));
    }

    private static String virtualTypeSetRow(String resource, String content, Map<String, String> bases,
        VirtualTypeDocumentation type, Set<String> categories)
    {
        var matchingBases = bases.entrySet().stream().filter(entry -> categories.contains(entry.getKey())).toList();
        boolean added = matchingBases.size() == categories.size() && !content.contains("name=\"" + type.en() + "\"");
        ReferenceObjectWeaving.log("resource=" + resource + " type=" + type.en() + " categories="
            + matchingBases.stream().map(Map.Entry::getKey).toList() + " added=" + added);
        if (!added)
            return "";
        String baseTypes = String.join(" ", matchingBases.stream().map(Map.Entry::getValue).toList());
        return "  <core:TypeSet name=\"" + type.en() + "\" nameRu=\"" + type.ru()
            + "\" baseTypes=\"" + baseTypes + "\"/>\r\n";
    }

    public static boolean matchesReferenceObjectCategory(String category, Object actual)
    {
        if (VirtualTypeDocumentation.OBJECT.en().equals(category))
            return actual instanceof String name && ReferenceObjectWeaving.OBJECT_CATEGORIES.contains(name);
        if (VirtualTypeDocumentation.MANAGER.en().equals(category))
            return actual instanceof String name && ReferenceObjectWeaving.MANAGER_CATEGORIES.contains(name);
        return category.equals(actual);
    }

    @SuppressWarnings("unchecked")
    public static Object addReferenceObjectScope(Object result, Object reference, Object filter)
    {
        Object callback = System.getProperties().get(ReferenceObjectWeaving.TYPE_SCOPE);
        return callback instanceof Function<?, ?> function
            ? ((Function<Object[], Object>)function).apply(new Object[] { result, reference, filter }) : result;
    }

    /** Полный тип массива в штатных ссылках документации — общий для наведения и автодополнения. */
    private static final class ArrayTypeReferenceWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.arrayElementTypes.reference"; //$NON-NLS-1$
        private static final String STATUS = "tormozit.arrayTypeReference.early"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK,
                (Function<Object, Object>) payload -> ((Object[])payload)[0]);
            context.registerService(WeavingHook.class, new ArrayTypeReferenceWeaving(), null);
            System.getProperties().put(STATUS, Boolean.TRUE);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] transformed = transform(woven.getBytes());
                System.getProperties().put(STATUS + ".woven", transformed != null); //$NON-NLS-1$
                if (transformed != null)
                    woven.setBytes(transformed);
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                throw failure;
            }
        }

        static byte[] transform(byte[] bytes)
        {
            var reader = new ClassReader(bytes);
            var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean changed = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"convertTypeItemToReference".equals(name) || !descriptor.equals( //$NON-NLS-1$
                        "(Lcom/_1c/g5/v8/dt/mcore/TypeItem;Lorg/eclipse/emf/ecore/resource/Resource;ZLcom/_1c/g5/v8/dt/platform/version/Version;Z)Lcom/_1c/g5/v8/dt/internal/bsl/ui/documentation/page/IPageReference;")) //$NON-NLS-1$
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                super.visitVarInsn(Opcodes.ASTORE, 6);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitLdcInsn(6);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                for (int index = 0; index < 6; index++)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(index);
                                    int slot = index == 0 ? 6 : index == 5 ? 0 : index;
                                    super.visitVarInsn(index == 3 ? Opcodes.ILOAD : Opcodes.ALOAD, slot);
                                    if (index == 3)
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                            "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.AASTORE);
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST,
                                    "com/_1c/g5/v8/dt/internal/bsl/ui/documentation/page/IPageReference"); //$NON-NLS-1$
                                changed.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return changed.get() ? writer.toByteArray() : null;
        }
    }

    /**
     * ContextDefImpl.allProperties в mcore 8.6.0.v202607090722 добавляет наследуемый Key вторым. Результат
     * allMethods проходит через свою функцию: члены типов-наследников абстрактного типа («ОбъектМетаданных»)
     * добавляет основной бандл.
     */
    private static final class StructureKeyWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.platform.structureKey"; //$NON-NLS-1$
        private static final String METHODS_CALLBACK = "tormozit.platform.contextMethods"; //$NON-NLS-1$
        private static final String UTIL_METHODS_DESC = "(Lcom/_1c/g5/v8/dt/mcore/ContextDef;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/bsl/model/Module;Lcom/e1c/g5/dt/core/api/naming/INamingService;)Ljava/util/List;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(METHODS_CALLBACK, (Function<Object[], Object>) args -> args[0]);
            context.registerService(WeavingHook.class, new StructureKeyWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            boolean util = "com._1c.g5.v8.dt.bsl.util.BslUtil".equals(woven.getClassName()); //$NON-NLS-1$
            if (woven.getState() != WovenClass.TRANSFORMING
                || !util && !"com._1c.g5.v8.dt.mcore.impl.ContextDefImpl".equals(woven.getClassName())) //$NON-NLS-1$
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                AtomicBoolean touched = new AtomicBoolean();
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        // Редактор ищет члены не через ContextDef.allMethods, а через BslUtil.allMethods: у типа берутся
                        // только собственные методы и ссылочные контексты — наследники абстрактного типа не видны.
                        String callback = util ? "allMethods".equals(name) ? METHODS_CALLBACK : null //$NON-NLS-1$
                            : "allProperties".equals(name) ? CALLBACK //$NON-NLS-1$
                            : "allMethods".equals(name) ? METHODS_CALLBACK : null; //$NON-NLS-1$
                        if (callback == null || !(util ? UTIL_METHODS_DESC : "()Lorg/eclipse/emf/common/util/EList;") //$NON-NLS-1$
                            .equals(descriptor))
                            return mv;
                        String resultType = util ? "java/util/List" : "org/eclipse/emf/common/util/EList"; //$NON-NLS-1$ //$NON-NLS-2$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                        "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                    super.visitLdcInsn(callback);
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.ICONST_2);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.DUP_X1);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.ICONST_0);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_1);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, resultType);
                                    touched.set(true);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (touched.get())
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                if (!util)
                    System.getProperties().put(CALLBACK + ".woven", touched.get()); //$NON-NLS-1$
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                throw failure;
            }
        }
    }

    /**
     * {@code EnvironmentalExtension.environments(EObject)} — окружение любого члена платформенного типа: им
     * пользуются проверки, подсказки и переход к определению. В данных платформы у значений части системных
     * перечислений окружение уже окружения самого перечисления (в справке доступность одна на всё
     * перечисление), и проверка членов после точки выдаёт ложную ошибку. Каждый возврат метода проходит через
     * функцию основного бандла {@code {окружение, член}}; до основного бандла она возвращает окружение без
     * изменений.
     */
    private static final class SystemEnumEnvironmentWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.platform.environments"; //$NON-NLS-1$
        private static final String ENVIRONMENTS = "com/_1c/g5/v8/dt/mcore/util/Environments"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object[], Object>) args -> args[0]);
            context.registerService(WeavingHook.class, new SystemEnumEnvironmentWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING
                || !"com._1c.g5.v8.dt.mcore.impl.EnvironmentalExtension".equals(woven.getClassName())) //$NON-NLS-1$
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                AtomicBoolean touched = new AtomicBoolean();
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (mv == null || !"environments".equals(name) //$NON-NLS-1$
                            || !("(Lorg/eclipse/emf/ecore/EObject;)L" + ENVIRONMENTS + ";").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                        "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                    super.visitLdcInsn(CALLBACK);
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.ICONST_2);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.DUP_X1);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.ICONST_0);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_1);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, ENVIRONMENTS);
                                    touched.set(true);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (touched.get())
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put(CALLBACK + ".woven", touched.get()); //$NON-NLS-1$
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                throw failure;
            }
        }
    }
}
