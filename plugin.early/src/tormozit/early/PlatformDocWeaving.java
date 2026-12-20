package tormozit.early;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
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
    private static final String DOCUMENTATION = "com._1c.g5.v8.dt.internal.platform.doc.PlatformDocLoader";
    private static final String STREAM = "Ljava/io/InputStream;";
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
    private static final Pattern DATA_PARAMETER = Pattern.compile(
        "(<params\\s[^>]*?\\bcode=\"(?:1731|1733)\"[^>]*?\\btype=\")([^\"]+)(\")");
    private static final Pattern DATA_SELECTION_RESULT = Pattern.compile(
        "(<methods\\s[^>]*?\\bcode=\"1838\"[^>]*?\\bretValType=\")([^\"]+)(\")");
    private static final Pattern UNDEFINED_REFERENCE = Pattern.compile(
        "(core:Type platform:/plugin/com\\._1c\\.g5\\.v8\\.dt\\.platform_v[^\\s]+/types/)Undefined\\.type#/0");

    static void install(BundleContext context)
    {
        context.registerService(WeavingHook.class, new PlatformDocWeaving(), null);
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
        if (woven.getState() != WovenClass.TRANSFORMING || (!MODEL.equals(name) && !DOCUMENTATION.equals(name)))
            return;

        try
        {
            byte[] transformed = transform(name, woven.getBytes());
            if (transformed == null)
            {
                WeavingFailures.unmatched(woven, getClass());
                return;
            }
            woven.getDynamicImports().add("tormozit.early");
            woven.setBytes(transformed);
        }
        catch (RuntimeException | LinkageError failure)
        {
            WeavingFailures.failed(woven, getClass(), failure);
        }
    }

    static byte[] transform(String className, byte[] bytes)
    {
        boolean model = MODEL.equals(className);
        String owner = className.replace('.', '/');
        String methodName = model ? "doLoad" : "getInputStream";
        String descriptor = model ? "(" + STREAM + "Ljava/util/Map;)V"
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
                    }

                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (!model && opcode == Opcodes.ARETURN)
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

    private static void emitCorrection(MethodVisitor mv)
    {
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/PlatformDocWeaving", "correctPlatformParameterTypes",
            "(" + STREAM + "Ljava/lang/String;)" + STREAM, false);
    }

    public static InputStream correctPlatformParameterTypes(InputStream stream, String resource) throws IOException
    {
        boolean selection = resource.endsWith("/DataSelection.type");
        boolean model = (selection || resource.endsWith("/ExchangePlansManager.type"))
            && resource.startsWith("platform:/plugin/com._1c.g5.v8.dt.platform_v");
        boolean russian = resource.startsWith("nl/ru/html/");
        String code = null;
        if (!model)
        {
            if (!russian && !resource.startsWith("nl/en/html/"))
                return stream;
            String file = resource.substring(resource.lastIndexOf('/') + 1);
            code = DATA_PARAMETERS.get(file);
            if (code == null || !resource.endsWith("/ExchangePlansManager/methods/" + file))
                return stream;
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
        String corrected = model ? correctModel(content, selection) : correctDocumentation(content, code, russian);
        return new ByteArrayInputStream(content.equals(corrected) ? original : corrected.getBytes(utf8));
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
