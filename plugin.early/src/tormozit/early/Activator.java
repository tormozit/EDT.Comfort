package tormozit.early;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.eclipse.emf.common.notify.NotificationChain;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.NotifyingInternalEListImpl;
import org.eclipse.osgi.framework.log.FrameworkLog;
import org.eclipse.osgi.framework.log.FrameworkLogEntry;
import org.eclipse.xtext.findReferences.TargetURIs;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.resource.IResourceDescription;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

/**
 * Ранний старт: регистрация вплетений в классы EDT и SWT до их загрузки — парсер BSL
 * (см. {@link BslParserHook}), провайдер свёрток BSL, область вкладок воркбенча. Перечень и причины —
 * в README бандла.
 *
 * <p>Бандл помечен запущенным ({@code META-INF/p2.inf}, в PDE — {@code bundles.info}) и стартует
 * вместе с фреймворком, до приложения и открытия проектов. Класс не касается типов Xtext:
 * иначе ранний старт активировал бы бандл Xtext. Вызовы {@link BslParserHook} — через лямбды,
 * класс грузится при первом разборе.
 */
public final class Activator
    implements BundleActivator
{
    private static final String BSL_UI_2026_1_3 = "23.0.1.v202609041212";
    private static final String BSL_UI_2026_2_2 = "24.0.0.v202610211527";

    static boolean isWeavingAudit()
    {
        return System.getProperties().get("tormozit.weaving.auditLogRoot") instanceof java.nio.file.Path;
    }

    static java.nio.file.Path diagnosticPath(String relativePath)
    {
        Object auditRoot = System.getProperties().get("tormozit.weaving.auditLogRoot");
        var root = auditRoot instanceof java.nio.file.Path path ? path : java.nio.file.Path.of("C:/VC/EDT.Comfort/.tmp");
        return root.resolve(relativePath);
    }

    @Override
    public void start(BundleContext context)
    {
        WeavingFailures.install();
        context.registerService(WeavingHook.class, new NavigationHistoryWeaving(), null);
        LocalModelNetworkGuard.install(context);
        PlatformModelUriWeaving.install(context);
        PlatformDocWeaving.install(context);
        StockTimingWeaving.install(context);
        InlineDebuggerWeaving.install(context);
        context.registerService(WeavingHook.class, new BslEditorTextDragWeaving(), null);
        context.registerService(WeavingHook.class, new BslEditorDragFoldingWeaving(), null);
        context.registerService(WeavingHook.class, new BslEditorClipboardFoldingWeaving(), null);
        BslPoolWeaving.install(context);
        ResourceAdapterWeaving.install(context);
        BslScopeWeaving.install(context);
        EventHandlerInsertWeaving.install(context);
        FormModuleDiagnostics.install(context);
        GlobalExportUriWeaving.install(context);
        context.registerService(WeavingHook.class, new GlobalPropertyScopeCacheWeaving(), null);
        UnpersistableReferenceDiagnostics.install(context);
        IncrementalEditorValidationWeaving.install(context);
        DocCommentLinkWeaving.install(context);
        CheckSchedulerWeaving.install(context);
        CompareSideOrderWeaving.install(context);
        context.registerService(WeavingHook.class, new CompareWhitespaceWeaving(), null);
        ComparisonFailureWeaving.install(context);
        AssistLeafLookupWeaving.install(context);
        ApplicationResetDiagnostics.install(context);
        ApplicationRestorationWeaving.install(context);
        context.registerService(WeavingHook.class, new ApplicationEditorTreeWeaving(), null);
        QueryNullCastWeaving.install(context);
        FormDataWeaving.install(context);
        BslDocCommentWeaving.install(context);
        TypeComputationWeaving.install(context);
        ColumnExportNameWeaving.install(context);
        ExpressionTypeContributionsWeaving.install(context);
        StructureExpansionTypeWeaving.install(context);
        AssistTypeCallersWeaving.install(context);
        VariableTypeStateChildrenWeaving.install(context);
        ArrayElementTypesWeaving.install(context);
        PlatformDocWeaving.installTypeReferences(context);
        StringLiteralTypeNamesWeaving.install(context);
        SetActionEventsWeaving.install(context);
        QuickFixPresentationWeaving.install(context);
        context.registerService(WeavingHook.class, new DynamicFeatureEntriesWeaving(), null);
        DynamicFeatureWeaving.install(context);
        PlatformDocWeaving.installMemberCorrections(context);
        UnknownMemberWeaving.install(context);
        UnknownMemberMessageWeaving.install(context);
        PreprocessorPartRangeWeaving.install(context);
        DeprecatedMethodWeaving.install(context);
        CheckRecomputeNotifications.install(context);
        EarlyWeaving.install(context);
        FindNextWeaving.install(context);
        FindReplaceWordBoundaryWeaving.install(context);
        OccurrenceAnnotationModelWeaving.install(context);
        context.registerService(WeavingHook.class, new OccurrenceLiteralWeaving(), null);
        context.registerService(WeavingHook.class, new NaparnikWeaving(), null);
        TextSearchInvocationWeaving.install(context);
        ReferenceSearchResultWeaving.install(context);
        context.registerService(WeavingHook.class, new LocalReferenceFinderWeaving(), null);
        DerivedProgressWeaving.install(context);
        DerivedCheckCancellation.install(context);
        CheckDurations.install(context);
        context.registerService(WeavingHook.class, new CommonModuleServerCallDiagnostics(), null);
        context.registerService(WeavingHook.class, new CommonModuleServerCallIndexWeaving(), null);
        context.registerService(WeavingHook.class, new CommonModuleDependencyWeaving(), null);
        CheckExecutorEnabledWeaving.install(context);
        EmptyExceptStatementWeaving.install(context);
        NstrEmptyLanguageWeaving.install(context);
        UnusedLocalVariableWeaving.install(context);
        RollbackTransactionWeaving.install(context);
        UnknownFormParameterAccessWeaving.install(context);
        context.registerService(WeavingHook.class, new QueryTemporaryTableScopeWeaving(), null);
        QlHubOpenModulesWeaving.install(context);
        QueryLiteralTypeWeaving.install(context);
        SuppressionRangesWeaving.install(context);
        LocationCellTextWeaving.install(context);
        ProblemSearchWeaving.install(context);
        P2InstallOperationWeaving.install(context);
        PortalLoginFacadeWeaving.install(context);
        DebugValueEditorDialogWeaving.install(context);
        FullRebuildContainmentChecksWeaving.install(context);
        MarkerCreationDateWeaving.install(context);
        DebugBreakpointsWeaving.install(context);
        DebugValueWeaving.install(context);
        FormAttributeSelectionWeaving.install(context);
    }

    /** Точка входа из вплетённого вызова URIHandlerImpl.createInputStream. */
    public static InputStream openResourceStream(URLConnection connection) throws IOException
    {
        if (connection instanceof HttpURLConnection http)
        {
            var url = http.getURL();
            PlatformModelUriWeaving.blockNetwork(url.getProtocol(), url.getHost(), url.getPath());
        }
        return connection.getInputStream();
    }

    /** Точка входа перед Resource.load в PlatformObjectManager.doCreateResource. */
    public static void checkPlatformResourceUri(Object resourceUri) throws IOException
    {
        try
        {
            var uri = java.net.URI.create(resourceUri.toString());
            PlatformModelUriWeaving.blockNetwork(uri.getScheme(), uri.getHost(), uri.getPath());
        }
        catch (RuntimeException ignored)
        {
            // Некорректный URI обработает штатный загрузчик ресурса.
        }
    }

    private static final class NavigationHistoryWeaving implements WeavingHook
    {
        private static final String TARGET = "org.eclipse.ui.internal.NavigationHistoryEntry"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.navigationHistory.restoreBsl"; //$NON-NLS-1$
        private static final String PREDICATE = "java/util/function/Predicate"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = { false };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"restoreLocation".equals(name) || !"()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            return mv;
                        patched[0] = true;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                EarlyWeaving.emitGetProperty(mv, CALLBACK, PREDICATE);
                                mv.visitInsn(Opcodes.DUP);
                                Label noCallback = new Label();
                                Label original = new Label();
                                mv.visitJumpInsn(Opcodes.IFNULL, noCallback);
                                mv.visitVarInsn(Opcodes.ALOAD, 0);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, PREDICATE, "test", //$NON-NLS-1$
                                    "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                                mv.visitJumpInsn(Opcodes.IFEQ, original);
                                mv.visitInsn(Opcodes.RETURN);
                                mv.visitLabel(noCallback);
                                mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { PREDICATE });
                                mv.visitInsn(Opcodes.POP);
                                mv.visitLabel(original);
                                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }
                        };
                    }
                }, 0);
                if (patched[0])
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    private static final class LocalModelNetworkGuard implements WeavingHook
    {
        private static final String URI_HANDLER = "org.eclipse.emf.ecore.resource.impl.URIHandlerImpl";
        private static final String PLATFORM_MANAGER = "com.e1c.g5.dt.core.legacy.internal.platform.PlatformObjectManager";
        private static final String CREATE_STREAM = "(Lorg/eclipse/emf/common/util/URI;Ljava/util/Map;)Ljava/io/InputStream;";
        private static final String CREATE_RESOURCE = "(Lorg/eclipse/emf/common/util/URI;)Lorg/eclipse/emf/ecore/resource/Resource;";
        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new LocalModelNetworkGuard(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String target = woven.getClassName();
            boolean platformManager = PLATFORM_MANAGER.equals(target);
            if (!platformManager && !URI_HANDLER.equals(target))
                return;

            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                AtomicBoolean matched = new AtomicBoolean();
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (platformManager ? !"doCreateResource".equals(name) || !CREATE_RESOURCE.equals(descriptor)
                            : !"createInputStream".equals(name) || !CREATE_STREAM.equals(descriptor))
                            return original;

                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name,
                                String descriptor, boolean isInterface)
                            {
                                if (platformManager && opcode == Opcodes.INVOKEINTERFACE
                                    && "org/eclipse/emf/ecore/resource/Resource".equals(owner)
                                    && "load".equals(name) && "(Ljava/util/Map;)V".equals(descriptor))
                                {
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "checkPlatformResourceUri", "(Ljava/lang/Object;)V", false);
                                    matched.set(true);
                                }
                                if (!platformManager && opcode == Opcodes.INVOKEVIRTUAL && "java/net/URLConnection".equals(owner)
                                    && "getInputStream".equals(name) && "()Ljava/io/InputStream;".equals(descriptor))
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "openResourceStream", "(Ljava/net/URLConnection;)Ljava/io/InputStream;", false);
                                    matched.set(true);
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (!matched.get())
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }

                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /**
     * PlatformObjectResourceSet делегирует разрешение прокси в PlatformObjectManager, который
     * загружает URI как ресурс. Для двух пространств имён из модели прав используем тот же
     * поиск в реестре пакетов, что и EcoreUtil.resolve при отсутствии ResourceSet.
     */
    private static final class PlatformModelUriWeaving implements WeavingHook
    {
        private static final String E_PACKAGE = "org/eclipse/emf/ecore/EPackage";
        private static final String REGISTRY = E_PACKAGE + "$Registry";
        private static final String RESOURCE = "org/eclipse/emf/ecore/resource/Resource";
        private static final String E_OBJECT = "org/eclipse/emf/ecore/EObject";
        private static final String MODEL_HOST = "g5.1c.ru";
        private static final String MCORE_PATH = "/v8/dt/mcore";
        private static final String MDCLASS_PATH = "/v8/dt/metadata/mdclass";
        private static final String MCORE = "http://" + MODEL_HOST + MCORE_PATH;
        private static final String MDCLASS = "http://" + MODEL_HOST + MDCLASS_PATH;

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new PlatformModelUriWeaving(), null);
        }

        static void blockNetwork(String scheme, String host, String path) throws IOException
        {
            if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                && MODEL_HOST.equalsIgnoreCase(host)
                && (MCORE_PATH.equals(path) || MDCLASS_PATH.equals(path)))
            {
                String address = scheme + "://" + host + path;
                throw new IOException("HTTP access to a local EDT model namespace: " + address);
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (!LocalModelNetworkGuard.PLATFORM_MANAGER.equals(woven.getClassName()))
                return;

            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                AtomicBoolean matched = new AtomicBoolean();
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"doGetEObject".equals(name)
                            || !descriptor.equals("(Ljava/lang/String;Ljava/lang/String;Z)L" + E_OBJECT + ";"))
                            return original;

                        matched.set(true);
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                emitLocalLookup(mv);
                            }
                        };
                    }
                }, 0);
                if (!matched.get())
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }

                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static void emitLocalLookup(MethodVisitor mv)
        {
            Label lookup = new Label();
            Label original = new Label();
            Label packageFound = new Label();
            Label resourceFound = new Label();
            Label result = new Label();

            emitNamespaceMatch(mv, MCORE);
            mv.visitJumpInsn(Opcodes.IFNE, lookup);
            emitNamespaceMatch(mv, MDCLASS);
            mv.visitJumpInsn(Opcodes.IFEQ, original);

            mv.visitLabel(lookup);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitFieldInsn(Opcodes.GETSTATIC, REGISTRY, "INSTANCE", "L" + REGISTRY + ";");
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, REGISTRY, "getEPackage",
                "(Ljava/lang/String;)L" + E_PACKAGE + ";", true);
            mv.visitInsn(Opcodes.DUP);
            mv.visitJumpInsn(Opcodes.IFNONNULL, packageFound);
            mv.visitInsn(Opcodes.POP);
            mv.visitInsn(Opcodes.ACONST_NULL);
            mv.visitJumpInsn(Opcodes.GOTO, result);

            mv.visitLabel(packageFound);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { E_PACKAGE });
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, E_PACKAGE, "eResource", "()L" + RESOURCE + ";", true);
            mv.visitInsn(Opcodes.DUP);
            mv.visitJumpInsn(Opcodes.IFNONNULL, resourceFound);
            mv.visitInsn(Opcodes.POP);
            mv.visitInsn(Opcodes.ACONST_NULL);
            mv.visitJumpInsn(Opcodes.GOTO, result);

            mv.visitLabel(resourceFound);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { RESOURCE });
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, RESOURCE, "getEObject",
                "(Ljava/lang/String;)L" + E_OBJECT + ";", true);

            mv.visitLabel(result);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { E_OBJECT });
            mv.visitInsn(Opcodes.ARETURN);

            mv.visitLabel(original);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
        }

        private static void emitNamespaceMatch(MethodVisitor mv, String namespace)
        {
            mv.visitLdcInsn(namespace);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "equals", "(Ljava/lang/Object;)Z", false);
        }
    }

    /** Области видимости переменных в циклах (#2485) и методов форм под {@code #Если} (#2500). */
    private static final class BslScopeWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.scoping.BslScopeProvider";
        private static final String MODEL = "com/_1c/g5/v8/dt/bsl/model/";
        private static final String LOOP = MODEL + "LoopStatement";
        private static final String STATEMENT = MODEL + "Statement";
        private static final String FIND_OWNER = "org/eclipse/xtext/EcoreUtil2";
        private static final String FIND_METHOD = "getContainerOfType";
        private static final String FIND_DESCRIPTOR =
            "(Lorg/eclipse/emf/ecore/EObject;Ljava/lang/Class;)Lorg/eclipse/emf/ecore/EObject;";
        private static final String MODULE = "L" + MODEL + "Module;";
        private static final String SPEC = MODEL + "MethodsScopeSpec";
        private static final String SCOPE = "Lorg/eclipse/xtext/scoping/IScope;";
        private static final String PREDICATE = "Lcom/google/common/base/Predicate;";
        private static final String ENV = "Lcom/_1c/g5/v8/dt/mcore/util/Environments;";
        private static final String METHOD_SCOPE = "com/_1c/g5/v8/dt/bsl/scoping/ModuleMethodsScope";
        private static final Handle LAMBDA = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory",
            "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;"
                + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)"
                + "Ljava/lang/invoke/CallSite;", false);

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new BslScopeWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] lookups = { 0 };
                int[] returns = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"getActualLastStatement".equals(name)
                            || !("(L" + MODEL + "FeatureEntry;)L" + STATEMENT + ";").equals(descriptor)
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                selectStatement(mv);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String desc,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKESTATIC && FIND_OWNER.equals(owner)
                                    && FIND_METHOD.equals(method) && FIND_DESCRIPTOR.equals(desc))
                                    lookups[0]++;
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            }

                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                    returns[0]++;
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (lookups[0] == 3 && returns[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                weaveMethodScopes(woven);
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private void weaveMethodScopes(WovenClass woven)
        {
            ClassReader reader = new ClassReader(woven.getBytes());
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] sites = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean local = "addModuleMethodsScope".equals(name)
                        && ("(" + SCOPE + "L" + SPEC + ";" + PREDICATE + ")" + SCOPE).equals(descriptor);
                    boolean extended = "addModuleExtensionMethodsScope".equals(name)
                        && ("(" + SCOPE + MODULE + "L" + SPEC + ";" + PREDICATE + ")" + SCOPE).equals(descriptor);
                    if (!(local || extended) || (access & Opcodes.ACC_STATIC) != 0)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKESPECIAL && METHOD_SCOPE.equals(owner) && "<init>".equals(method)
                                && ("(" + SCOPE + MODULE + PREDICATE + ")V").equals(desc))
                            {
                                addClientMethodFilter(mv, local ? 2 : 3);
                                sites[local ? 0 : 1]++;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }
                    };
                }
            }, 0);
            if (sites[0] == 1 && sites[1] == 1)
            {
                woven.getDynamicImports().add("tormozit");
                woven.setBytes(writer.toByteArray());
            }
            else
                WeavingFailures.unmatched(woven, getClass());
        }

        private static void addClientMethodFilter(MethodVisitor mv, int specSlot)
        {
            // На стеке уже объединённый предикат EDT, включая серверные методы, доступные с клиента.
            mv.visitVarInsn(Opcodes.ALOAD, specSlot);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, SPEC, "getEnvironments", "()" + ENV, true);
            Type test = Type.getMethodType("(Ljava/lang/Object;)Z");
            mv.visitInvokeDynamicInsn("apply", "(" + ENV + ")" + PREDICATE, LAMBDA, test,
                new Handle(Opcodes.H_INVOKESTATIC, "tormozit/BslMethodScope", "isVisibleInClientCompilation",
                    "(" + ENV + "Ljava/lang/Object;)Z", false), test);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "com/google/common/base/Predicates", "and",
                "(" + PREDICATE + PREDICATE + ")" + PREDICATE, false);
        }

        /** Берём начало текущего оператора для ссылок из тела цикла, включая вложенные циклы. */
        private static void selectStatement(MethodVisitor mv)
        {
            Label original = new Label();
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitLdcInsn(Type.getObjectType(STATEMENT));
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, FIND_OWNER, FIND_METHOD, FIND_DESCRIPTOR, false);
            mv.visitTypeInsn(Opcodes.CHECKCAST, STATEMENT);
            mv.visitInsn(Opcodes.DUP);
            mv.visitTypeInsn(Opcodes.INSTANCEOF, LOOP);
            mv.visitJumpInsn(Opcodes.IFNE, original);

            mv.visitInsn(Opcodes.ARETURN);

            // Для ссылок в заголовке цикла сохраняем штатный выбор.
            mv.visitLabel(original);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { STATEMENT });
            mv.visitInsn(Opcodes.POP);
        }
    }

    private static final class StockTimingWeaving implements WeavingHook
    {
        private static final String XTEXT_FORMATTER = "org/eclipse/xtext/ui/editor/formatting2/ContentFormatter"; //$NON-NLS-1$
        private static final String FORMAT_WORK = XTEXT_FORMATTER + "$FormattingUnitOfWork"; //$NON-NLS-1$
        private static final String BSL_FORMATTER = "com/e1c/g5/v8/dt/formatter/bsl/ui/BslContentFormatter"; //$NON-NLS-1$
        private static final String XTEXT_FORMATTER_CORE = "org/eclipse/xtext/formatting2/AbstractFormatter2"; //$NON-NLS-1$
        private static final String BSL_FORMATTER_RULES = "com/e1c/g5/v8/dt/formatter/bsl/BslFormatter2"; //$NON-NLS-1$
        private static final String HANDLY_DOCUMENT = "org/eclipse/handly/xtext/ui/editor/HandlyXtextDocument"; //$NON-NLS-1$
        private static final String HANDLY_PENDING = HANDLY_DOCUMENT + "$PendingChange"; //$NON-NLS-1$
        private static final String HANDLY_LISTENER = HANDLY_DOCUMENT + "$DocumentListener"; //$NON-NLS-1$
        private static final String HANDLY_SNAPSHOT = "org/eclipse/handly/snapshot/NonExpiringSnapshot"; //$NON-NLS-1$
        private static final String SNAPSHOT_BASE = "org/eclipse/handly/snapshot/Snapshot"; //$NON-NLS-1$
        private static final String SNAPSHOT_TYPE = "Lorg/eclipse/handly/snapshot/ISnapshot;"; //$NON-NLS-1$
        private static final String CONTENTS_TYPE = "Ljava/lang/String;"; //$NON-NLS-1$
        private static final String SNAPSHOT_CONSTRUCTOR = "(" + SNAPSHOT_TYPE + CONTENTS_TYPE + ")V"; //$NON-NLS-1$ //$NON-NLS-2$
        private static final String CALLBACK = "tormozit.bslFormat.stockTiming"; //$NON-NLS-1$
        private static final String RANGE_COMPARE = CALLBACK + ".rangeCompare"; //$NON-NLS-1$
        private static final String RANGE_ACTIVE = CALLBACK + ".rangeActive"; //$NON-NLS-1$
        private static final String SYNTAX_DIAGNOSTIC = CALLBACK + ".syntaxDiagnostic"; //$NON-NLS-1$
        private static final String BEGIN_HANDLY_BATCH = CALLBACK + ".beginHandlyBatch"; //$NON-NLS-1$
        private static final String BEFORE_CHANGE = CALLBACK + ".beforeChange"; //$NON-NLS-1$
        private static final String RECORD_CHANGE = CALLBACK + ".recordChange"; //$NON-NLS-1$
        private static final String FINISH_CHANGE = CALLBACK + ".finishChange"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (BiConsumer<String, Boolean>) (phase, entering) -> {});
            System.getProperties().putIfAbsent(RANGE_COMPARE, (BiFunction<Object, Object, Object>) (formatter, request) ->
                ((org.eclipse.xtext.formatting2.IFormatter2) formatter)
                    .format((org.eclipse.xtext.formatting2.FormatterRequest) request));
            System.getProperties().putIfAbsent(RANGE_ACTIVE, (java.util.function.BooleanSupplier) () -> false);
            System.getProperties().putIfAbsent(SYNTAX_DIAGNOSTIC, (BiConsumer<Object, Object>) (owner, diagnostic) -> {});
            System.getProperties().putIfAbsent(BEGIN_HANDLY_BATCH, (BiFunction<Object, Object, Object>) (document, edit) -> edit);
            System.getProperties().putIfAbsent(BEFORE_CHANGE, (Consumer<Object>) event -> {});
            System.getProperties().putIfAbsent(RECORD_CHANGE, (java.util.function.BiPredicate<Object, Object>) (pending, event) -> false);
            System.getProperties().putIfAbsent(FINISH_CHANGE, (Consumer<Object>) pending -> {});
            context.registerService(WeavingHook.class, new StockTimingWeaving(), null);
            System.setProperty(CALLBACK + ".registered", "true"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String type = woven.getClassName().replace('.', '/');
            int expected = switch (type)
            {
                case XTEXT_FORMATTER -> 5;
                case FORMAT_WORK -> 1;
                case BSL_FORMATTER -> 2;
                case XTEXT_FORMATTER_CORE -> 4;
                case BSL_FORMATTER_RULES -> 4;
                case HANDLY_DOCUMENT, HANDLY_PENDING, HANDLY_LISTENER, HANDLY_SNAPSHOT -> 1;
                default -> 0;
            };
            if (expected == 0)
                return;
            String statusKey = CALLBACK + "." + type.substring(type.lastIndexOf('/') + 1); //$NON-NLS-1$
            try
            {
                Set<String> phases = new HashSet<>();
                byte[] bytes = instrument(woven.getBytes(), type, phases);
                if (phases.size() == expected)
                {
                    woven.setBytes(bytes);
                    System.setProperty(statusKey, "applied"); //$NON-NLS-1$
                }
                else
                {
                    System.setProperty(statusKey, "phaseMismatch:" + phases); //$NON-NLS-1$
                }
            }
            catch (RuntimeException | LinkageError e)
            {
                System.setProperty(statusKey, "failed:" + e); //$NON-NLS-1$
            }
        }

        private static byte[] instrument(byte[] bytes, String type, Set<String> phases)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                private boolean snapshotWrapped;
                private boolean snapshotContents;
                private boolean snapshotConstructorExists;

                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value)
                {
                    if (HANDLY_SNAPSHOT.equals(type) && (access & (Opcodes.ACC_FINAL | Opcodes.ACC_STATIC)) == Opcodes.ACC_FINAL)
                    {
                        snapshotWrapped |= "wrapped".equals(name) && SNAPSHOT_TYPE.equals(descriptor); //$NON-NLS-1$
                        snapshotContents |= "contents".equals(name) && CONTENTS_TYPE.equals(descriptor); //$NON-NLS-1$
                    }
                    return super.visitField(access, name, descriptor, signature, value);
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    if (HANDLY_SNAPSHOT.equals(type))
                        snapshotConstructorExists |= "<init>".equals(name) && SNAPSHOT_CONSTRUCTOR.equals(descriptor); //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions))
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            if (BSL_FORMATTER_RULES.equals(type) && "formatMethod".equals(name) //$NON-NLS-1$
                                && ("(Lcom/_1c/g5/v8/dt/bsl/model/Method;" //$NON-NLS-1$
                                    + "Lorg/eclipse/xtext/formatting2/IFormattableDocument;)V").equals(descriptor)) //$NON-NLS-1$
                            {
                                phases.add("methodRangeGuard"); //$NON-NLS-1$
                                emitMethodRangeGuard();
                            }
                            if (HANDLY_PENDING.equals(type) && "add".equals(name) //$NON-NLS-1$
                                && "(Lorg/eclipse/jface/text/DocumentEvent;)V".equals(descriptor)) //$NON-NLS-1$
                            {
                                phases.add("recordHandlyChange"); //$NON-NLS-1$
                                emitRecordHandlyChange();
                            }
                            if (HANDLY_LISTENER.equals(type) && "documentAboutToBeChanged".equals(name) //$NON-NLS-1$
                                && "(Lorg/eclipse/jface/text/DocumentEvent;)V".equals(descriptor)) //$NON-NLS-1$
                            {
                                phases.add("beforeHandlyChange"); //$NON-NLS-1$
                                EarlyWeaving.emitGetProperty(mv, BEFORE_CHANGE, "java/util/function/Consumer"); //$NON-NLS-1$
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                            }
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field, String desc)
                        {
                            super.visitFieldInsn(opcode, owner, field, desc);
                            // getAndResetPendingChange читает поле под тем же монитором, что и add.
                            if (opcode == Opcodes.GETFIELD && HANDLY_DOCUMENT.equals(type)
                                && "getAndResetPendingChange".equals(name) && type.equals(owner) //$NON-NLS-1$
                                && "pendingChange".equals(field) && ("L" + HANDLY_PENDING + ";").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            {
                                phases.add("finishHandlyChange"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                EarlyWeaving.emitGetProperty(mv, FINISH_CHANGE, "java/util/function/Consumer"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean isInterface)
                        {
                            String phase = phase(type, name, owner, called);
                            if (BSL_FORMATTER_RULES.equals(type) && "findAllUnproducingAndErrors".equals(name) //$NON-NLS-1$
                                && "java/util/Set".equals(owner) && "add".equals(called) //$NON-NLS-1$ //$NON-NLS-2$
                                && "(Ljava/lang/Object;)Z".equals(desc)) //$NON-NLS-1$
                            {
                                // EDT кладёт в errors узел метода или модуля; в локальной переменной 13
                                // здесь уже проверенный XtextSyntaxDiagnostic (бандлы EDT 2026.1/2026.2).
                                super.visitInsn(Opcodes.DUP);
                                EarlyWeaving.emitGetProperty(mv, SYNTAX_DIAGNOSTIC, "java/util/function/BiConsumer"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, 13);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                            }
                            if ("applyEdits".equals(phase)) //$NON-NLS-1$
                                emitBeginHandlyBatch();
                            if (phase != null)
                            {
                                phases.add(phase);
                                emitProbe(phase, true);
                            }
                            if ("calculateEdits".equals(phase)) //$NON-NLS-1$
                                emitBiFunction(RANGE_COMPARE, "java/util/List"); //$NON-NLS-1$
                            else
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                            if (phase != null)
                                emitProbe(phase, false);
                        }

                        private void emitMethodRangeGuard()
                        {
                            Label format = new Label();
                            EarlyWeaving.emitGetProperty(mv, RANGE_ACTIVE, "java/util/function/BooleanSupplier"); //$NON-NLS-1$
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BooleanSupplier", //$NON-NLS-1$
                                "getAsBoolean", "()Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitJumpInsn(Opcodes.IFEQ, format);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitVarInsn(Opcodes.ALOAD, 2);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, XTEXT_FORMATTER_CORE, "shouldFormat", //$NON-NLS-1$
                                "(Ljava/lang/Object;Lorg/eclipse/xtext/formatting2/IFormattableDocument;)Z", false); //$NON-NLS-1$
                            super.visitJumpInsn(Opcodes.IFNE, format);
                            emitProbe("skipMethod", true); //$NON-NLS-1$
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(format);
                            super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                        }

                        private void emitRecordHandlyChange()
                        {
                            Label nativeAdd = new Label();
                            EarlyWeaving.emitGetProperty(mv, RECORD_CHANGE, "java/util/function/BiPredicate"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            super.visitJumpInsn(Opcodes.IFEQ, nativeAdd);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(nativeAdd);
                            super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                        }

                        private void emitBeginHandlyBatch()
                        {
                            super.visitInsn(Opcodes.DUP2);
                            emitBiFunction(BEGIN_HANDLY_BATCH, "org/eclipse/text/edits/TextEdit"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.SWAP);
                            super.visitInsn(Opcodes.POP);
                        }

                        private void emitBiFunction(String property, String resultType)
                        {
                            EarlyWeaving.emitGetProperty(mv, property, "java/util/function/BiFunction"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.DUP_X2);
                            super.visitInsn(Opcodes.POP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, resultType);
                        }

                        private void emitProbe(String phase, boolean entering)
                        {
                            EarlyWeaving.emitGetProperty(mv, CALLBACK, "java/util/function/BiConsumer"); //$NON-NLS-1$
                            super.visitLdcInsn(phase);
                            super.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/Boolean", entering ? "TRUE" : "FALSE", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                "Ljava/lang/Boolean;"); //$NON-NLS-1$
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                        }
                    };
                }

                @Override
                public void visitEnd()
                {
                    if (snapshotWrapped && snapshotContents && !snapshotConstructorExists
                        && SNAPSHOT_BASE.equals(reader.getSuperName()))
                    {
                        phases.add("snapshotFromContents"); //$NON-NLS-1$
                        MethodVisitor ctor = super.visitMethod(Opcodes.ACC_PUBLIC, "<init>", SNAPSHOT_CONSTRUCTOR, //$NON-NLS-1$
                            null, null);
                        ctor.visitCode();
                        ctor.visitVarInsn(Opcodes.ALOAD, 0);
                        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, SNAPSHOT_BASE, "<init>", "()V", false); //$NON-NLS-1$ //$NON-NLS-2$
                        ctor.visitVarInsn(Opcodes.ALOAD, 0);
                        ctor.visitVarInsn(Opcodes.ALOAD, 1);
                        ctor.visitFieldInsn(Opcodes.PUTFIELD, HANDLY_SNAPSHOT, "wrapped", SNAPSHOT_TYPE); //$NON-NLS-1$
                        ctor.visitVarInsn(Opcodes.ALOAD, 0);
                        ctor.visitVarInsn(Opcodes.ALOAD, 2);
                        ctor.visitFieldInsn(Opcodes.PUTFIELD, HANDLY_SNAPSHOT, "contents", CONTENTS_TYPE); //$NON-NLS-1$
                        ctor.visitInsn(Opcodes.RETURN);
                        ctor.visitMaxs(0, 0);
                        ctor.visitEnd();
                    }
                    super.visitEnd();
                }
            }, 0);
            return writer.toByteArray();
        }

        private static String phase(String type, String method, String owner, String called)
        {
            if (BSL_FORMATTER.equals(type) && "format".equals(method)) //$NON-NLS-1$
            {
                if ("org/eclipse/xtext/ui/editor/model/IXtextDocument".equals(owner) && "priorityReadOnly".equals(called)) //$NON-NLS-1$ //$NON-NLS-2$
                    return "priorityReadOnly"; //$NON-NLS-1$
                if (BSL_FORMATTER.equals(owner) && "performApply".equals(called)) //$NON-NLS-1$
                    return "applyEdits"; //$NON-NLS-1$
            }
            if (FORMAT_WORK.equals(type) && "exec".equals(method) && XTEXT_FORMATTER.equals(owner) && "exec".equals(called)) //$NON-NLS-1$ //$NON-NLS-2$
                return "modelWork"; //$NON-NLS-1$
            if (XTEXT_FORMATTER.equals(type) && "exec".equals(method)) //$NON-NLS-1$
            {
                if (XTEXT_FORMATTER.equals(owner) && "initRequest".equals(called)) //$NON-NLS-1$
                    return "initRequest"; //$NON-NLS-1$
                if ("org/eclipse/xtext/formatting2/IFormatter2".equals(owner) && "format".equals(called)) //$NON-NLS-1$ //$NON-NLS-2$
                    return "calculateEdits"; //$NON-NLS-1$
                if (XTEXT_FORMATTER.equals(owner) && "createTextEdit".equals(called)) //$NON-NLS-1$
                    return "createTextEdit"; //$NON-NLS-1$
            }
            if (XTEXT_FORMATTER.equals(type) && "initRequest".equals(method) //$NON-NLS-1$
                && "org/eclipse/xtext/formatting2/regionaccess/TextRegionAccessBuilder".equals(owner)) //$NON-NLS-1$
            {
                if ("forNodeModel".equals(called)) //$NON-NLS-1$
                    return "indexNodeModel"; //$NON-NLS-1$
                if ("create".equals(called)) //$NON-NLS-1$
                    return "createRegionAccess"; //$NON-NLS-1$
            }
            if (XTEXT_FORMATTER_CORE.equals(type) && "format".equals(method)) //$NON-NLS-1$
            {
                if (XTEXT_FORMATTER_CORE.equals(owner))
                    return switch (called)
                    {
                        case "initialize" -> "initializeFormatter"; //$NON-NLS-1$ //$NON-NLS-2$
                        case "format" -> "formatResource"; //$NON-NLS-1$ //$NON-NLS-2$
                        case "postProcess" -> "postProcessReplacements"; //$NON-NLS-1$ //$NON-NLS-2$
                        default -> null;
                    };
                if ("org/eclipse/xtext/formatting2/IFormattableDocument".equals(owner) //$NON-NLS-1$
                    && "renderToTextReplacements".equals(called)) //$NON-NLS-1$
                    return "renderReplacements"; //$NON-NLS-1$
            }
            if (BSL_FORMATTER_RULES.equals(type) && "formatXtextResource".equals(method)) //$NON-NLS-1$
            {
                if (BSL_FORMATTER_RULES.equals(owner))
                    return switch (called)
                    {
                        case "findAllUnproducingAndErrors" -> "scanProblemNodes"; //$NON-NLS-1$ //$NON-NLS-2$
                        case "format" -> "formatBslTree"; //$NON-NLS-1$ //$NON-NLS-2$
                        default -> null;
                    };
                if ("org/eclipse/xtext/resource/XtextResource".equals(owner) && "getErrors".equals(called)) //$NON-NLS-1$ //$NON-NLS-2$
                    return "readModelErrors"; //$NON-NLS-1$
            }
            return null;
        }
    }

    /** Отложенное обновление значений встроенной отладки и поддержка свёрток редактора. */
    private static final class InlineDebuggerWeaving implements WeavingHook
    {
        private static final String DEBUG_UI = "com/_1c/g5/v8/dt/internal/debug/ui/";
        private static final String INLINE = DEBUG_UI + "inlinedebug/InlineDebuggerService";
        private static final String PAINTER = "com/_1c/g5/v8/dt/common/ui/text/AtPainter";
        private static final String LINE_INFO = "Lcom/_1c/g5/v8/dt/common/ui/text/AtLineInfo;";
        private static final String TEXT = "org/eclipse/swt/custom/StyledText";
        private static final String COLOR = "Lorg/eclipse/swt/graphics/Color;";
        private static final String POINT = "Lorg/eclipse/swt/graphics/Point;";
        private static final String PAINTER_INT = "(L" + PAINTER + ";I)I";
        private static final String PAINTER_POINT = "(L" + PAINTER + ";" + POINT + ")" + POINT;
        private static final String EVENTS = "([Lorg/eclipse/debug/core/DebugEvent;)V";
        private static final String RENDER = "(Lcom/_1c/g5/v8/dt/bsl/ui/editor/BslXtextEditor;"
            + "Lcom/_1c/g5/v8/dt/debug/core/model/IBslStackFrame;)V";
        private static final String FOREGROUND = "(" + COLOR + "L" + PAINTER + ";Ljava/lang/Object;L" + TEXT + ";)" + COLOR;
        private static final Handle LAMBDA = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory",
            "metafactory", "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;"
                + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)"
                + "Ljava/lang/invoke/CallSite;", false);
        private static final String DEFERRED = "tormozit.inlineDebug.update";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(DEFERRED, (BiFunction<String, Object[], Object>) InlineDebuggerWeaving::stock);
            context.registerService(WeavingHook.class, new InlineDebuggerWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String type = woven.getClassName().replace('.', '/');
            if (!INLINE.equals(type) && !PAINTER.equals(type))
                return;
            try
            {
                Set<String> phases = new HashSet<>();
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    private boolean paintColor;
                    private boolean paintProjection;

                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        boolean inlineEntry = INLINE.equals(type) && "displayInlineDebugging".equals(name)
                            && RENDER.equals(descriptor);
                        boolean eventEntry = INLINE.equals(type) && "handleDebugEvents".equals(name)
                            && EVENTS.equals(descriptor);
                        boolean paintEntry = PAINTER.equals(type) && "paintControl".equals(name)
                            && "(Lorg/eclipse/swt/events/PaintEvent;)V".equals(descriptor);
                        String nativeName = name;
                        if (inlineEntry || eventEntry)
                        {
                            nativeName = "comfort$" + name;
                            emitDeferredEntry(super.visitMethod(access, name, descriptor, signature, exceptions),
                                nativeName, inlineEntry);
                            phases.add(inlineEntry ? "inline.deferRender" : "inline.deferContent");
                            access = Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC;
                        }
                        return new MethodVisitor(Opcodes.ASM9,
                            super.visitMethod(access, nativeName, descriptor, signature, exceptions))
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                if (paintEntry)
                                {
                                    phases.add("projectionLookupReset");
                                    emitProjectionLookupReset(this.mv);
                                }
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean iface)
                            {
                                boolean paintWidget = PAINTER.equals(type) && "drawText".equals(name) && TEXT.equals(owner);
                                if (paintWidget && "getLineCount".equals(called) && "()I".equals(desc))
                                {
                                    // Под приёмником getLineCount лежит индекс, который сравнит штатный if.
                                    super.visitInsn(Opcodes.SWAP);
                                    mapPaintCoordinate(this.mv, "comfort$widgetLine", PAINTER_INT);
                                    super.visitInsn(Opcodes.SWAP);
                                    paintProjection = true;
                                    phases.add("painter.projectionCoordinates");
                                }
                                if (paintWidget && (("getLine".equals(called) && "(I)Ljava/lang/String;".equals(desc))
                                    || ("getLinePixel".equals(called) && "(I)I".equals(desc))))
                                    mapPaintCoordinate(this.mv, "comfort$widgetLine", PAINTER_INT);
                                if (PAINTER.equals(type) && "show".equals(name)
                                    && ("(" + LINE_INFO + "Ljava/lang/String;)Z").equals(descriptor)
                                    && TEXT.equals(owner) && "redraw".equals(called) && "()V".equals(desc))
                                {
                                    phases.add("painter.deferRedraw");
                                    super.visitInsn(Opcodes.POP);
                                    emitDeferredRedraw(this.mv);
                                    return;
                                }
                                if (PAINTER.equals(type) && "drawText".equals(name) && "setForeground".equals(called)
                                    && "org/eclipse/swt/graphics/GC".equals(owner) && ("(" + COLOR + ")V").equals(desc))
                                {
                                    paintColor = true;
                                    phases.add("painter.freshnessColor");
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitVarInsn(Opcodes.ALOAD, 6);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Map$Entry", "getKey",
                                        "()Ljava/lang/Object;", true);
                                    loadText(this.mv);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, PAINTER, "comfort$foreground",
                                        FOREGROUND, false);
                                }
                                super.visitMethodInsn(opcode, owner, called, desc, iface);
                                if (paintWidget && "getCaretOffset".equals(called) && "()I".equals(desc))
                                    mapPaintCoordinate(this.mv, "comfort$modelOffset", PAINTER_INT);
                                if (paintWidget && "getSelection".equals(called) && ("()" + POINT).equals(desc))
                                    mapPaintCoordinate(this.mv, "comfort$modelSelection", PAINTER_POINT);
                            }
                        };
                    }

                    @Override
                    public void visitEnd()
                    {
                        if (paintProjection)
                        {
                            emitCoordinateBridge(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC
                                | Opcodes.ACC_SYNTHETIC, "comfort$widgetLine", PAINTER_INT, null, null), "widgetLine", true);
                            emitCoordinateBridge(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC
                                | Opcodes.ACC_SYNTHETIC, "comfort$modelOffset", PAINTER_INT, null, null), "modelOffset", true);
                            emitCoordinateBridge(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC
                                | Opcodes.ACC_SYNTHETIC, "comfort$modelSelection", PAINTER_POINT, null, null),
                                "modelSelection", false);
                        }
                        if (paintColor)
                        {
                            MethodVisitor mv = super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC
                                | Opcodes.ACC_SYNTHETIC, "comfort$foreground", FOREGROUND, null, null);
                            mv.visitCode();
                            emitDeferred(mv, "foreground", 4);
                            for (int i = 0; i < 4; i++)
                            {
                                int slot = i;
                                emitArg(mv, i, () -> mv.visitVarInsn(Opcodes.ALOAD, slot));
                            }
                            invokeDeferred(mv);
                            mv.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/swt/graphics/Color");
                            mv.visitInsn(Opcodes.ARETURN);
                            mv.visitMaxs(0, 0);
                            mv.visitEnd();
                        }
                        super.visitEnd();
                    }
                }, 0);
                int expected = INLINE.equals(type) ? 2 : 4;
                if (phases.size() == expected)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        @SuppressWarnings("unchecked")
        private static Object stock(String phase, Object[] args)
        {
            switch (phase)
            {
                case "events" -> ((Consumer<Object>) args[1]).accept(args[0]);
                case "render" -> ((Runnable) args[2]).run();
                case "redraw" -> ((Runnable) args[4]).run();
                case "foreground" -> { return args[0]; }
                case "widgetLine", "modelOffset", "modelSelection" -> { return args[1]; }
                case "resetProjectionLookup" -> {}
                default -> throw new IllegalArgumentException(phase);
            }
            return null;
        }

        private static void emitDeferredEntry(MethodVisitor mv, String nativeName, boolean render)
        {
            mv.visitCode();
            emitDeferred(mv, render ? "render" : "events", render ? 3 : 2);
            emitArg(mv, 0, () -> mv.visitVarInsn(Opcodes.ALOAD, 1));
            if (render)
            {
                emitArg(mv, 1, () -> mv.visitVarInsn(Opcodes.ALOAD, 2));
                emitArg(mv, 2, () ->
                {
                    for (int i = 0; i < 3; i++)
                        mv.visitVarInsn(Opcodes.ALOAD, i);
                    mv.visitInvokeDynamicInsn("run", "(L" + INLINE + ";" + RENDER.substring(1, RENDER.length() - 2)
                        + ")Ljava/lang/Runnable;", LAMBDA, Type.getMethodType("()V"),
                        new Handle(Opcodes.H_INVOKESPECIAL, INLINE, nativeName, RENDER, false), Type.getMethodType("()V"));
                });
            }
            else
                emitArg(mv, 1, () ->
                {
                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                    mv.visitInvokeDynamicInsn("accept", "(L" + INLINE + ";)Ljava/util/function/Consumer;", LAMBDA,
                        Type.getMethodType("(Ljava/lang/Object;)V"),
                        new Handle(Opcodes.H_INVOKESPECIAL, INLINE, nativeName, EVENTS, false), Type.getMethodType(EVENTS));
                });
            invokeDeferred(mv);
            mv.visitInsn(Opcodes.POP);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitDeferredRedraw(MethodVisitor mv)
        {
            emitDeferred(mv, "redraw", 5);
            emitArg(mv, 0, () -> mv.visitVarInsn(Opcodes.ALOAD, 0));
            emitArg(mv, 1, () -> mv.visitVarInsn(Opcodes.ALOAD, 1));
            emitArg(mv, 2, () ->
            {
                mv.visitVarInsn(Opcodes.ILOAD, 3);
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
            });
            emitArg(mv, 3, () -> loadText(mv));
            emitArg(mv, 4, () ->
            {
                loadText(mv);
                mv.visitInvokeDynamicInsn("run", "(L" + TEXT + ";)Ljava/lang/Runnable;", LAMBDA,
                    Type.getMethodType("()V"), new Handle(Opcodes.H_INVOKEVIRTUAL, TEXT, "redraw", "()V", false),
                    Type.getMethodType("()V"));
            });
            invokeDeferred(mv);
            mv.visitInsn(Opcodes.POP);
        }

        private static void loadText(MethodVisitor mv)
        {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitFieldInsn(Opcodes.GETFIELD, PAINTER, "textWidget", "L" + TEXT + ";");
        }

        private static void emitProjectionLookupReset(MethodVisitor mv)
        {
            emitDeferred(mv, "resetProjectionLookup", 1);
            emitArg(mv, 0, () -> mv.visitVarInsn(Opcodes.ALOAD, 0));
            invokeDeferred(mv);
            mv.visitInsn(Opcodes.POP);
        }

        private static void mapPaintCoordinate(MethodVisitor mv, String method, String descriptor)
        {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, PAINTER, method, descriptor, false);
        }

        private static void emitCoordinateBridge(MethodVisitor mv, String phase, boolean integer)
        {
            mv.visitCode();
            emitDeferred(mv, phase, 2);
            emitArg(mv, 0, () -> mv.visitVarInsn(Opcodes.ALOAD, 0));
            emitArg(mv, 1, () ->
            {
                if (integer)
                {
                    mv.visitVarInsn(Opcodes.ILOAD, 1);
                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf",
                        "(I)Ljava/lang/Integer;", false);
                }
                else
                    mv.visitVarInsn(Opcodes.ALOAD, 1);
            });
            invokeDeferred(mv);
            if (integer)
            {
                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Integer");
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Integer", "intValue", "()I", false);
                mv.visitInsn(Opcodes.IRETURN);
            }
            else
            {
                mv.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/swt/graphics/Point");
                mv.visitInsn(Opcodes.ARETURN);
            }
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitDeferred(MethodVisitor mv, String phase, int count)
        {
            EarlyWeaving.emitGetProperty(mv, DEFERRED, "java/util/function/BiFunction");
            mv.visitLdcInsn(phase);
            mv.visitLdcInsn(count);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
        }

        private static void emitArg(MethodVisitor mv, int index, Runnable value)
        {
            mv.visitInsn(Opcodes.DUP);
            mv.visitLdcInsn(index);
            value.run();
            mv.visitInsn(Opcodes.AASTORE);
        }

        private static void invokeDeferred(MethodVisitor mv)
        {
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
        }
    }

    /**
     * SWT проверяет исходную точку до начала жеста, EDT проверяет её ещё раз в dragStart.
     * Обе проверки используют одну поправку для выделенного конца строки.
     */
    private static final class BslEditorTextDragWeaving implements WeavingHook
    {
        private static final String TEXT = "org/eclipse/swt/custom/StyledText"; //$NON-NLS-1$
        private static final String SOURCE =
            "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor$InnerDragSourceAdapter"; //$NON-NLS-1$
        private static final String EVENT = "(Lorg/eclipse/swt/widgets/Event;)Z"; //$NON-NLS-1$
        private static final String POINT = "Lorg/eclipse/swt/graphics/Point;"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String target = woven.getClassName();
            boolean swt = TEXT.replace('/', '.').equals(target);
            if (!swt && !SOURCE.equals(target))
                return;

            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (swt ? !("checkDragDetect".equals(name) && EVENT.equals(descriptor)) //$NON-NLS-1$
                            : !("isLocationSelected".equals(name) && ("(" + POINT + ")Z").equals(descriptor))) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            return method;

                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean iface)
                            {
                                boolean lookup = TEXT.equals(owner) && "getOffsetAtPoint".equals(called) //$NON-NLS-1$
                                    && (swt ? "(II[IZ)I" : "(" + POINT + ")I").equals(desc); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                if (lookup && !swt)
                                    super.visitInsn(Opcodes.DUP2);
                                super.visitMethodInsn(opcode, owner, called, desc, iface);
                                if (!lookup)
                                    return;
                                if (swt)
                                {
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitInsn(Opcodes.SWAP);
                                }
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator", "bslTextDragOffset", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;I)I", false); //$NON-NLS-1$
                                sites[0]++;
                            }
                        };
                    }
                }, 0);
                if (sites[0] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early"); //$NON-NLS-1$
                woven.setBytes(writer.toByteArray());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static int bslTextDragOffset(Object text, Object location, int offset)
    {
        if (offset >= 0)
            return offset;
        Object callback = System.getProperties().get("tormozit.bslTextDragOffset"); //$NON-NLS-1$
        if (callback instanceof BiFunction<?, ?, ?>)
            return ((BiFunction<Object, Object, Integer>) callback).apply(text, location);
        return offset;
    }

    /** Снимок свёрток на старте жеста и точное место штатной вставки. */
    private static final class BslEditorDragFoldingWeaving implements WeavingHook
    {
        private static final String EDITOR = "com/_1c/g5/v8/dt/bsl/ui/editor/BslXtextEditor"; //$NON-NLS-1$
        private static final String SOURCE = EDITOR + "$InnerDragSourceAdapter"; //$NON-NLS-1$
        private static final String TARGET = EDITOR + "$InnerDropTargetAdapter"; //$NON-NLS-1$
        private static final String VIEWER = "Lorg/eclipse/jface/text/source/ISourceViewer;"; //$NON-NLS-1$
        private static final String DOCUMENT = "org/eclipse/jface/text/IDocument"; //$NON-NLS-1$
        private static final String REPLACE = "(IILjava/lang/String;)V"; //$NON-NLS-1$
        private static final String INSERT = "(L" + DOCUMENT + ";IILjava/lang/String;" + VIEWER + ")V"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        private static final String BRIDGE = "tormozit/early/Activator"; //$NON-NLS-1$
        private static final String DRAG_EVENT = "org/eclipse/swt/dnd/DragSourceEvent"; //$NON-NLS-1$
        private static final String DROP_EVENT = "org/eclipse/swt/dnd/DropTargetEvent"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String owner = woven.getClassName().replace('.', '/');
            if (!SOURCE.equals(owner) && !TARGET.equals(owner))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean source = SOURCE.equals(owner);
                Set<String> sites = new HashSet<>();
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                        String[] exceptions)
                    {
                        if (source && ("(L" + DRAG_EVENT + ";)V").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                        {
                            if ("dragStart".equals(name)) //$NON-NLS-1$
                                return startMethod(super.visitMethod(access, name, desc, signature, exceptions), sites);
                            if ("dragFinished".equals(name)) //$NON-NLS-1$
                            {
                                sites.add(name);
                                return wrapGestureEnd(access, name, desc, signature, exceptions, owner, DRAG_EVENT, true);
                            }
                        }
                        if (source || !"drop".equals(name) || !("(L" + DROP_EVENT + ";)V").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            return super.visitMethod(access, name, desc, signature, exceptions);
                        MethodVisitor nativeMethod = wrapGestureEnd(access, name, desc, signature, exceptions, owner,
                            DROP_EVENT, false);
                        return new MethodVisitor(Opcodes.ASM9, nativeMethod)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String callee, String called, String descriptor,
                                boolean iface)
                            {
                                if (DOCUMENT.equals(callee) && "replace".equals(called) && REPLACE.equals(descriptor)) //$NON-NLS-1$
                                {
                                    loadViewer(mv, TARGET);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, TARGET, "comfort$insertForDrag", INSERT, false); //$NON-NLS-1$
                                    sites.add(name);
                                    return;
                                }
                                super.visitMethodInsn(opcode, callee, called, descriptor, iface);
                            }
                        };
                    }

                    private MethodVisitor wrapGestureEnd(int access, String name, String desc, String signature,
                        String[] exceptions, String adapter, String event, boolean finish)
                    {
                        String renamed = "comfort$" + name; //$NON-NLS-1$
                        emitGestureEnd(super.visitMethod(access, name, desc, signature, exceptions),
                            adapter, renamed, desc, event, finish);
                        return super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, renamed, desc, signature, exceptions);
                    }

                    @Override
                    public void visitEnd()
                    {
                        if (sites.contains("drop")) //$NON-NLS-1$
                            emitInsert(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                                "comfort$insertForDrag", INSERT, null, null)); //$NON-NLS-1$
                        super.visitEnd();
                    }
                }, 0);
                if (sites.size() != (source ? 2 : 1))
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early"); //$NON-NLS-1$
                woven.setBytes(writer.toByteArray());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static MethodVisitor startMethod(MethodVisitor method, Set<String> sites)
        {
            return new MethodVisitor(Opcodes.ASM9, method)
            {
                @Override
                public void visitInsn(int opcode)
                {
                    if (opcode == Opcodes.RETURN)
                    {
                        loadViewer(mv, SOURCE);
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(Opcodes.GETFIELD, SOURCE, "selectedText", "Ljava/lang/String;"); //$NON-NLS-1$ //$NON-NLS-2$
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "bslDragFoldingStart", //$NON-NLS-1$
                            "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;)V", false); //$NON-NLS-1$
                        sites.add("dragStart"); //$NON-NLS-1$
                    }
                    super.visitInsn(opcode);
                }
            };
        }

        private static void loadViewer(MethodVisitor mv, String owner)
        {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitFieldInsn(Opcodes.GETFIELD, owner, "viewer", VIEWER); //$NON-NLS-1$
        }

        private static void emitGestureEnd(MethodVisitor mv, String owner, String nativeName, String desc,
            String event, boolean finish)
        {
            Label start = new Label();
            Label end = new Label();
            Label failed = new Label();
            mv.visitCode();
            mv.visitTryCatchBlock(start, end, failed, null);
            mv.visitLabel(start);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, nativeName, desc, false);
            mv.visitLabel(end);
            if (finish)
            {
                loadViewer(mv, owner);
                mv.visitVarInsn(Opcodes.ALOAD, 1);
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "bslDragFoldingFinish", //$NON-NLS-1$
                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
            }
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(failed);
            mv.visitFrame(Opcodes.F_FULL, 2, new Object[] { owner, event }, 1, new Object[] { "java/lang/Throwable" }); //$NON-NLS-1$
            loadViewer(mv, owner);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "bslDragFoldingAbort", "(Ljava/lang/Object;)V", false); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.ATHROW);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitInsert(MethodVisitor mv)
        {
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 4);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "bslDragFoldingBeforeDrop", //$NON-NLS-1$
                "(Ljava/lang/Object;Ljava/lang/String;)V", false); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitVarInsn(Opcodes.ILOAD, 2);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, DOCUMENT, "replace", REPLACE, true); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 4);
            mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "bslDragFoldingDrop", //$NON-NLS-1$
                "(Ljava/lang/Object;ILjava/lang/String;)V", false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    public static void bslDragFoldingStart(Object viewer, Object event, String text)
    {
        bslDragFolding("start", viewer, event, text); //$NON-NLS-1$
    }

    public static void bslDragFoldingDrop(Object viewer, int offset, String text)
    {
        bslDragFolding("drop", viewer, offset, text); //$NON-NLS-1$
    }

    public static void bslDragFoldingBeforeDrop(Object viewer, String text)
    {
        bslDragFolding("beforeDrop", viewer, text); //$NON-NLS-1$
    }

    public static void bslDragFoldingAbort(Object viewer)
    {
        bslDragFolding("abort", viewer); //$NON-NLS-1$
    }

    public static void bslDragFoldingFinish(Object viewer, Object event)
    {
        bslDragFolding("finish", viewer, event); //$NON-NLS-1$
    }

    @SuppressWarnings("unchecked")
    private static void bslDragFolding(String phase, Object... args)
    {
        Object callback = System.getProperties().get("tormozit.bslDragFolding"); //$NON-NLS-1$
        if (callback instanceof BiConsumer<?, ?>)
            ((BiConsumer<String, Object[]>) callback).accept(phase, args);
    }

    /** Служебный формат добавляется в ту же запись, которую делает штатная команда копирования. */
    private static final class BslEditorClipboardFoldingWeaving implements WeavingHook
    {
        private static final String PROJECTION = "org/eclipse/jface/text/source/projection/ProjectionViewer"; //$NON-NLS-1$
        private static final String TEXT = "org/eclipse/jface/text/TextViewer"; //$NON-NLS-1$
        private static final String CLIPBOARD = "org/eclipse/swt/dnd/Clipboard"; //$NON-NLS-1$
        private static final String TRANSFERS = "[Lorg/eclipse/swt/dnd/Transfer;"; //$NON-NLS-1$
        private static final String BRIDGE = "tormozit/early/Activator"; //$NON-NLS-1$
        private static final String RUNNABLE = "java/lang/Runnable"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String owner = woven.getClassName().replace('.', '/');
            boolean copy = PROJECTION.equals(owner);
            boolean clipboard = CLIPBOARD.equals(owner);
            if (!copy && !clipboard && !TEXT.equals(owner))
                return;

            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] matched = {false};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                        String[] exceptions)
                    {
                        if (clipboard && "setContents".equals(name) && ("([Ljava/lang/Object;" + TRANSFERS + "I)V").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        {
                            matched[0] = true;
                            return clipboardSetter(super.visitMethod(access, name, desc, signature, exceptions));
                        }

                        if (!clipboard && (copy ? "doOperation".equals(name) && "(I)V".equals(desc) //$NON-NLS-1$ //$NON-NLS-2$
                            : (access & Opcodes.ACC_PRIVATE) != 0 && "paste".equals(name) && "()V".equals(desc))) //$NON-NLS-1$ //$NON-NLS-2$
                        {
                            matched[0] = true;
                            String nativeName = "comfort$" + name; //$NON-NLS-1$
                            emitOperation(super.visitMethod(access, name, desc, signature, exceptions),
                                owner, nativeName, desc, copy);
                            return super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                                nativeName, desc, signature, exceptions);
                        }
                        return super.visitMethod(access, name, desc, signature, exceptions);
                    }
                }, 0);
                if (!matched[0])
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early"); //$NON-NLS-1$
                woven.setBytes(writer.toByteArray());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static MethodVisitor clipboardSetter(MethodVisitor method)
        {
            return new MethodVisitor(Opcodes.ASM9, method)
            {
                @Override
                public void visitCode()
                {
                    super.visitCode();
                    super.visitVarInsn(Opcodes.ALOAD, 1);
                    super.visitVarInsn(Opcodes.ALOAD, 2);
                    super.visitVarInsn(Opcodes.ILOAD, 3);
                    super.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "bslClipboardFoldingFormats", //$NON-NLS-1$
                        "([Ljava/lang/Object;[Ljava/lang/Object;I)[Ljava/lang/Object;", false); //$NON-NLS-1$
                    super.visitInsn(Opcodes.DUP);
                    super.visitInsn(Opcodes.ICONST_0);
                    super.visitInsn(Opcodes.AALOAD);
                    super.visitTypeInsn(Opcodes.CHECKCAST, "[Ljava/lang/Object;"); //$NON-NLS-1$
                    super.visitVarInsn(Opcodes.ASTORE, 1);
                    super.visitInsn(Opcodes.ICONST_1);
                    super.visitInsn(Opcodes.AALOAD);
                    super.visitTypeInsn(Opcodes.CHECKCAST, TRANSFERS);
                    super.visitVarInsn(Opcodes.ASTORE, 2);
                }
            };
        }

        private static void emitOperation(MethodVisitor mv, String owner, String nativeName, String desc, boolean copy)
        {
            int cleanup = copy ? 2 : 1;
            Label start = new Label();
            Label end = new Label();
            Label failed = new Label();
            mv.visitCode();
            mv.visitTryCatchBlock(start, end, failed, null);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            if (copy)
                mv.visitVarInsn(Opcodes.ILOAD, 1);
            else
                mv.visitInsn(Opcodes.ICONST_M1);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "beginBslClipboardFolding", //$NON-NLS-1$
                "(Ljava/lang/Object;I)Ljava/lang/Runnable;", false); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ASTORE, cleanup);
            mv.visitLabel(start);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            if (copy)
                mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, nativeName, desc, false);
            mv.visitLabel(end);
            runCleanup(mv, cleanup);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(failed);
            Object[] locals = copy ? new Object[] { owner, Opcodes.INTEGER, RUNNABLE }
                : new Object[] { owner, RUNNABLE };
            mv.visitFrame(Opcodes.F_FULL, locals.length, locals, 1, new Object[] { "java/lang/Throwable" }); //$NON-NLS-1$
            runCleanup(mv, cleanup);
            mv.visitInsn(Opcodes.ATHROW);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void runCleanup(MethodVisitor mv, int index)
        {
            mv.visitVarInsn(Opcodes.ALOAD, index);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, RUNNABLE, "run", "()V", true); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    @SuppressWarnings("unchecked")
    public static Runnable beginBslClipboardFolding(Object viewer, int operation)
    {
        Object callback = System.getProperties().get("tormozit.bslClipboardFolding.scope"); //$NON-NLS-1$
        if (callback instanceof BiFunction<?, ?, ?>)
            return ((BiFunction<Object, Integer, Runnable>) callback).apply(viewer, operation);
        return () -> {};
    }

    @SuppressWarnings("unchecked")
    public static Object[] bslClipboardFoldingFormats(Object[] data, Object[] types, int clipboards)
    {
        final int clipboard = 1; // DND.CLIPBOARD
        if ((clipboards & clipboard) != 0)
        {
            Object callback = System.getProperties().get("tormozit.bslClipboardFolding.formats"); //$NON-NLS-1$
            if (callback instanceof BiFunction<?, ?, ?>)
                return ((BiFunction<Object[], Object[], Object[]>) callback).apply(data, types);
        }
        return new Object[] { data, types };
    }

    /** Подтверждённые отказы вплетений за время работы EDT. */
    static final class WeavingFailures
    {
        private static final String REPORT = "tormozit.weaving.failures"; //$NON-NLS-1$
        private static final Set<String> FAILURES = new ConcurrentSkipListSet<>();

        static void install()
        {
            System.getProperties().put(REPORT, (Supplier<String>) () -> String.join("\n", FAILURES)); //$NON-NLS-1$
        }

        static void unmatched(WovenClass target, Class<?> hook)
        {
            record(target, hook, "Не найдены ожидаемые участки байткода"); //$NON-NLS-1$
        }

        static void failed(WovenClass target, Class<?> hook, Throwable failure)
        {
            record(target, hook, failure.toString());
        }

        static void record(WovenClass target, Class<?> hook, String reason)
        {
            var bundle = target.getBundleWiring().getBundle();
            FAILURES.add(hook.getSimpleName() + " — " + target.getClassName() //$NON-NLS-1$
                + " (" + bundle.getSymbolicName() + " " + bundle.getVersion() + "): " //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + reason.replace('\r', ' ').replace('\n', ' '));
        }
    }

    /** Пулы EDT остаются доступны заданиям, которые уже получили ссылку на них. */
    public static ForkJoinPool selectBslPool(int parallelism, ForkJoinPool.ForkJoinWorkerThreadFactory factory,
        Thread.UncaughtExceptionHandler handler, boolean asyncMode, Object provider, ForkJoinPool previous)
    {
        ForkJoinPool pool;
        synchronized (BslPoolWeaving.PROVIDER_POOLS)
        {
            var pools = BslPoolWeaving.PROVIDER_POOLS.computeIfAbsent(provider, key -> new java.util.HashMap<>());
            if (previous != null && !previous.isShutdown())
                pools.putIfAbsent(previous.getParallelism(), previous);
            pool = pools.get(parallelism);
            if (pool == null || pool.isShutdown())
            {
                pool = new ForkJoinPool(parallelism, factory, handler, asyncMode);
                pools.put(parallelism, pool);
            }
        }
        return pool;
    }

    private static final class BslPoolWeaving implements WeavingHook
    {
        private static final String PROVIDER = "com._1c.g5.v8.dt.bsl.bm.common.BslBmThreadPoolServiceProvider";
        private static final String POOL = "Ljava/util/concurrent/ForkJoinPool;";
        private static final String POOL_ARGS = "ILjava/util/concurrent/ForkJoinPool$ForkJoinWorkerThreadFactory;"
            + "Ljava/lang/Thread$UncaughtExceptionHandler;Z";
        private static final Map<Object, Map<Integer, ForkJoinPool>> PROVIDER_POOLS = new WeakHashMap<>();

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new BslPoolWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !PROVIDER.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = new int[4];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        var visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        boolean constructor = "<init>".equals(name) && "()V".equals(descriptor);
                        boolean start = "startActivity".equals(name) && ("(Ljava/lang/String;)" + POOL).equals(descriptor);
                        if (!constructor && !start)
                            return visitor;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            private boolean skipPoolDup;

                            @Override public void visitTypeInsn(int opcode, String type)
                            {
                                if (start && opcode == Opcodes.NEW && "java/util/concurrent/ForkJoinPool".equals(type))
                                {
                                    skipPoolDup = true;
                                    sites[1]++;
                                    return;
                                }
                                super.visitTypeInsn(opcode, type);
                            }

                            @Override public void visitInsn(int opcode)
                            {
                                if (skipPoolDup && opcode == Opcodes.DUP)
                                {
                                    skipPoolDup = false;
                                    sites[2]++;
                                    return;
                                }
                                super.visitInsn(opcode);
                            }

                            @Override public void visitMethodInsn(int opcode, String owner, String method,
                                String desc, boolean isInterface)
                            {
                                if (start && opcode == Opcodes.INVOKESPECIAL && "java/util/concurrent/ForkJoinPool".equals(owner)
                                    && "<init>".equals(method) && ("(" + POOL_ARGS + ")V").equals(desc))
                                {
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, reader.getClassName(), "pool", POOL);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator", "selectBslPool",
                                        "(" + POOL_ARGS + "Ljava/lang/Object;" + POOL + ")" + POOL, false);
                                    sites[3]++;
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            }

                            @Override public void visitFieldInsn(int opcode, String owner, String field, String desc)
                            {
                                if (constructor && opcode == Opcodes.PUTFIELD && reader.getClassName().equals(owner)
                                    && "pool".equals(field) && POOL.equals(desc))
                                    sites[0]++;
                                super.visitFieldInsn(opcode, owner, field, desc);
                            }
                        };
                    }
                }, 0);
                if (sites[0] != 1 || sites[1] != 1 || sites[2] != 1 || sites[3] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    private static final MethodHandle ADAPTER_TYPE_NONE = MethodHandles.dropArguments(
        MethodHandles.constant(boolean.class, false), 0, Object.class, Object.class);

    private static final ClassValue<MethodHandle> ADAPTER_TYPE_MATCH = new ClassValue<>()
    {
        @Override protected MethodHandle computeValue(Class<?> type)
        {
            try
            {
                var method = type.getMethod("isAdapterForType", Object.class);
                if (method.getReturnType() == boolean.class)
                    return MethodHandles.publicLookup().unreflect(method)
                        .asType(MethodType.methodType(boolean.class, Object.class, Object.class));
            }
            catch (Exception | LinkageError ignored)
            {
                // Класс без доступного метода не считается совпадением.
            }
            return ADAPTER_TYPE_NONE;
        }
    };

    /**
     * Подмена {@code Adapter.isAdapterForType} в {@code EAdapterList.getAdapterForType}.
     * Параллельный расчёт типов читает массив адаптеров, пока другой поток его меняет:
     * в ячейке оказывается {@code null}, и штатный вызов падает. Пустая ячейка никому не подходит.
     * Ранний бандл не импортирует EMF, поэтому метод ищется у класса адаптера.
     */
    public static boolean adapterMatches(Object adapter, Object type)
    {
        if (adapter == null)
            return false;
        try
        {
            return (boolean) ADAPTER_TYPE_MATCH.get(adapter.getClass()).invokeExact(adapter, type);
        }
        catch (RuntimeException | Error error)
        {
            throw error;
        }
        catch (Throwable error)
        {
            return false;
        }
    }

    /**
     * Поиск адаптера по индексу, без {@code getAdapterForType}.
     * Тот обходит внутренний массив и вызывает метод у пустой ячейки.
     * Класс списка загружается раньше вплетения, поэтому подмена стоит на вызове из кэша Xtext.
     */
    public static Object findAdapter(List<?> adapters, Object type)
    {
        if (adapters == null)
            return null;
        int size;
        try
        {
            size = adapters.size();
        }
        catch (RuntimeException error)
        {
            return null;
        }
        for (int index = 0; index < size; index++)
        {
            Object adapter;
            try
            {
                adapter = adapters.get(index);
            }
            catch (RuntimeException error)
            {
                return null;
            }
            if (adapterMatches(adapter, type))
                return adapter;
        }
        return null;
    }

    /**
     * Снимок списка перед обходом {@code getTypesForPartByIndex}.
     * Метод возвращает живой {@code featureEntries}. Параллельный расчёт того же обращения
     * очищает этот список, и штатный итератор EMF падает с {@code ConcurrentModificationException}.
     */
    public static java.util.Iterator<?> stableListIterator(java.util.List<?> list)
    {
        if (list == null || list.isEmpty())
            return java.util.Collections.emptyIterator();
        IndexOutOfBoundsException torn = null;
        for (int attempt = 0; attempt < 4; attempt++)
        {
            try
            {
                return java.util.Arrays.asList(list.toArray()).iterator();
            }
            catch (IndexOutOfBoundsException error)
            {
                torn = error;
            }
        }
        throw torn;
    }

    /** Синхронизирует добавление адаптера Xtext с остальными изменениями списка. */
    public static boolean addXtextCacheAdapter(List<Object> adapters, Object adapter)
    {
        if (adapters == null)
            return false;
        // Два потока считают один и тот же модуль и оба добавляют адаптер кэша.
        // grow копирует size элементов из массива, который другой поток уже укоротил.
        synchronized (adapters)
        {
            ArrayIndexOutOfBoundsException torn = null;
            for (int attempt = 0; attempt < 4; attempt++)
            {
                repairAdapterList(adapters);
                try
                {
                    return adapters.add(adapter);
                }
                catch (ArrayIndexOutOfBoundsException error)
                {
                    torn = error;
                }
            }
            throw torn;
        }
    }

    private static final ClassValue<java.lang.reflect.Field[]> ADAPTER_LIST_FIELDS = new ClassValue<>()
    {
        @Override protected java.lang.reflect.Field[] computeValue(Class<?> type)
        {
            java.lang.reflect.Field size = adapterListField(type, "size");
            java.lang.reflect.Field data = adapterListField(type, "data");
            try
            {
                if (size != null)
                    size.setAccessible(true);
                if (data != null)
                    data.setAccessible(true);
            }
            catch (RuntimeException ignored)
            {
                return new java.lang.reflect.Field[] {null, null};
            }
            return new java.lang.reflect.Field[] {size, data};
        }
    };

    private static java.lang.reflect.Field adapterListField(Class<?> type, String name)
    {
        for (Class<?> current = type; current != null; current = current.getSuperclass())
        {
            try
            {
                return current.getDeclaredField(name);
            }
            catch (NoSuchFieldException ignored)
            {
                // Поле лежит выше по иерархии BasicEList.
            }
        }
        return null;
    }

    /** size обогнал длину массива — grow падает на arraycopy. Лишние позиции ещё не записаны. */
    private static void repairAdapterList(List<?> adapters)
    {
        var fields = ADAPTER_LIST_FIELDS.get(adapters.getClass());
        java.lang.reflect.Field sizeField = fields[0];
        java.lang.reflect.Field dataField = fields[1];
        if (sizeField == null || dataField == null)
            return;
        try
        {
            int size = sizeField.getInt(adapters);
            Object[] data = (Object[]) dataField.get(adapters);
            int length = data == null ? 0 : data.length;
            if (size > length)
                sizeField.setInt(adapters, length);
        }
        catch (IllegalAccessException | RuntimeException ignored)
        {
            // Без полей остаётся штатный add.
        }
    }

    private static final class ResourceAdapterWeaving implements WeavingHook
    {
        private static final String TARGET = "org.eclipse.emf.common.notify.impl.BasicNotifierImpl$EAdapterList";
        private static final String CACHE = "org.eclipse.xtext.util.OnChangeEvictingCache";
        private static final String GET_OR_CREATE = "(Lorg/eclipse/emf/ecore/resource/Resource;)"
            + "Lorg/eclipse/xtext/util/OnChangeEvictingCache$CacheAdapter;";
        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new ResourceAdapterWeaving(), null);
        }

        private static boolean locksAdapterArray(String name)
        {
            return switch (name)
            {
                case "add", "addAll", "clear", "remove", "removeAll", "retainAll", "set", "move", "data",
                    "get", "getAdapterForType", "ensureSafety" -> true;
                default -> false;
            };
        }

        @Override public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            if (CACHE.equals(woven.getClassName()))
            {
                weaveCache(woven);
                return;
            }
            if (!TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                String owner = reader.getClassName();
                int[] sites = new int[5];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        // add и data гоняются за одним массивом. Замок на списке сериализует их.
                        if ((access & Opcodes.ACC_STATIC) == 0 && locksAdapterArray(name))
                            access |= Opcodes.ACC_SYNCHRONIZED;
                        var visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override public void visitCode()
                            {
                                super.visitCode();
                                if (("didAdd".equals(name) || "didRemove".equals(name)) && "(ILjava/lang/Object;)V".equals(descriptor))
                                    sites[0]++;
                            }

                            @Override public void visitMethodInsn(int opcode, String target, String method,
                                String desc, boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEINTERFACE && "getAdapterForType".equals(name)
                                    && "org/eclipse/emf/common/notify/Adapter".equals(target)
                                    && "isAdapterForType".equals(method) && "(Ljava/lang/Object;)Z".equals(desc))
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "adapterMatches", "(Ljava/lang/Object;Ljava/lang/Object;)Z", false);
                                    sites[4]++;
                                    return;
                                }
                                if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(target)
                                    && "ensureSafety".equals(method) && "()V".equals(desc))
                                    sites[1]++;
                                super.visitMethodInsn(opcode, target, method, desc, isInterface);
                            }

                            @Override public void visitFieldInsn(int opcode, String target, String field, String desc)
                            {
                                super.visitFieldInsn(opcode, target, field, desc);
                                if (opcode == Opcodes.PUTFIELD && owner.equals(target) && "data".equals(field)
                                    && ("data".equals(name) || "ensureSafety".equals(name)))
                                    sites[2]++;
                            }

                            @Override public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.AALOAD && "getAdapterForType".equals(name))
                                    sites[3]++;
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (sites[0] != 2 || sites[1] == 0 || sites[2] == 0 || sites[3] != 1 || sites[4] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }

        private void weaveCache(WovenClass woven)
        {
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = {0, 0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        var visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        boolean create = "getOrCreate".equals(name) && GET_OR_CREATE.equals(descriptor);
                        boolean find = "findCacheAdapter".equals(name);
                        if (!create && !find)
                            return visitor;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                if (create && opcode == Opcodes.INVOKEINTERFACE
                                    && "org/eclipse/emf/common/util/EList".equals(owner)
                                    && "add".equals(method) && "(Ljava/lang/Object;)Z".equals(descriptor))
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "addXtextCacheAdapter", "(Ljava/util/List;Ljava/lang/Object;)Z", false);
                                    sites[0]++;
                                    return;
                                }
                                if (find && opcode == Opcodes.INVOKESTATIC
                                    && "org/eclipse/emf/ecore/util/EcoreUtil".equals(owner)
                                    && "getAdapter".equals(method)
                                    && "(Ljava/util/List;Ljava/lang/Object;)Lorg/eclipse/emf/common/notify/Adapter;".equals(descriptor))
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "findAdapter", "(Ljava/util/List;Ljava/lang/Object;)Ljava/lang/Object;", false);
                                    sites[1]++;
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (sites[0] != 1 || sites[1] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    /** Частичная проверка редактора в EDT 2026.1 и 2026.2. */
    private static final class IncrementalEditorValidationWeaving implements WeavingHook
    {
        private static final String PREFIX = "tormozit.editorValidation.";
        private static final String RESOURCE = "com._1c.g5.v8.dt.bsl.resource.BslResource";
        private static final String JOB = "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocumentProvider$BslValidationJob";
        private static final String WORK = JOB + "$1";
        private static final String DIAGNOSTICIAN = "com._1c.g5.v8.dt.bsl.validation.BslCancelableDiagnostician";
        private static final String EXECUTOR = "com.e1c.g5.v8.dt.internal.check.CheckExecutor";
        private static final String VALIDATOR = "com._1c.g5.v8.dt.bsl.validation.BslNotifyingResourceValidator";
        private static final String DEEP_ANALYSIS =
            "com._1c.g5.v8.dt.internal.bsl.bm.ui.deepanalysis.BslDeepAnalisysService";
        private static final String PROVIDER = "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocumentProvider";
        private static final String HOLDER = "com/_1c/g5/v8/dt/bsl/validation/IBslValidationContributor$ContextHolderAdapter";
        private static final Set<String> TARGETS =
            Set.of(RESOURCE, JOB, WORK, DIAGNOSTICIAN, EXECUTOR, VALIDATOR, PROVIDER, DEEP_ANALYSIS);

        static void install(BundleContext context)
        {
            var properties = System.getProperties();
            properties.put(PREFIX + "revision", 4);
            properties.put(PREFIX + "before", (Consumer<Object[]>) event -> { });
            properties.put(PREFIX + "mark", (java.util.function.BiConsumer<Object, Object>) (holder, resource) -> { });
            properties.put(PREFIX + "filter", (BiFunction<Object, Object, Object>) (holder, resource) -> holder);
            properties.put(PREFIX + "finish", (java.util.function.BiConsumer<Object, Object>) (resource, cancel) -> { });
            properties.put(PREFIX + "module", (Consumer<Object[]>) event -> { });
            properties.put(PREFIX + "moduleTypeModel", (Consumer<Object[]>) event -> { });
            properties.put(PREFIX + "resourceTypeModel", (Consumer<Object[]>) event -> { });
            properties.put(PREFIX + "skipNativeMerge", (BiFunction<Object, Object, Object>) (original, document) -> original);
            properties.put(PREFIX + "stamp", (BiFunction<Object, Object, Object>) (original, resource) -> original);
            properties.put(PREFIX + "graph", (BiFunction<Object, Object, Object>) (original, resource) -> original);
            properties.put(PREFIX + "commentScope", (BiFunction<Object, Object, Object>) (original, resource) -> original);
            properties.put(PREFIX + "singleThreadValidation", (BiFunction<Object, Object, Object>) (original, module) -> original);
            properties.put(PREFIX + "diagnosticPhase", (java.util.function.BiConsumer<Object, Object>) (module, phase) -> { });
            properties.put(PREFIX + "issuesBegin", (java.util.function.BiConsumer<Object, Object>) (document, monitor) -> { });
            properties.put(PREFIX + "issuesEnd", (BiFunction<Object, Object, Object>) (issues, mergeContext) -> issues);
            properties.put(PREFIX + "automaticJob", (BiConsumer<Object, Object>) (document, job) -> { });
            context.registerService(WeavingHook.class, new IncrementalEditorValidationWeaving(), null);
        }

        private static void callback(MethodVisitor mv, String name, String type)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false);
            mv.visitLdcInsn(PREFIX + name);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/" + type);
        }

        @Override public void weave(WovenClass woven)
        {
            String target = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGETS.contains(target))
                return;
            try
            {
                String version = woven.getBundleWiring().getBundle().getVersion().toString();
                boolean provider = PROVIDER.equals(target);
                boolean editorJob = JOB.equals(target) || WORK.equals(target) || provider;
                boolean deepAnalysis = DEEP_ANALYSIS.equals(target);
                String originalVersion = EXECUTOR.equals(target) ? "6.0.100.v202605050943"
                    : deepAnalysis ? "9.1.600.v202605050943"
                    : editorJob ? "22.0.0.v202605050943" : "28.0.1.v202605050943";
                String releaseVersion = EXECUTOR.equals(target) ? "6.0.101.v202609041212"
                    : deepAnalysis ? "10.0.0.v202609041212"
                    : editorJob ? BSL_UI_2026_1_3 : "28.0.2.v202609041212";
                String nextReleaseVersion = EXECUTOR.equals(target) ? "6.0.102.v202610211527"
                    : deepAnalysis ? "10.0.1.v202610211527"
                    : editorJob ? BSL_UI_2026_2_2 : "28.1.0.v202610211527";
                boolean checkInfoLayout = EXECUTOR.equals(target) && nextReleaseVersion.equals(version);
                if (!originalVersion.equals(version) && !releaseVersion.equals(version) && !nextReleaseVersion.equals(version))
                {
                    WeavingFailures.record(woven, getClass(), "Ожидается одна из версий: "
                        + originalVersion + ", " + releaseVersion + ", " + nextReleaseVersion);
                    System.getProperties().put(PREFIX + "patch." + target, false);
                    return;
                }
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = new int[7];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                        if (provider && "registerAnnotationInfoProcessor".equals(name)
                            && "(Lorg/eclipse/ui/texteditor/AbstractDocumentProvider$ElementInfo;)V".equals(desc))
                        {
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override public void visitMethodInsn(int opcode, String owner, String method,
                                    String descriptor, boolean isInterface)
                                {
                                    if (opcode == Opcodes.INVOKEVIRTUAL && "setValidationJob".equals(method)
                                        && "(Lorg/eclipse/core/runtime/jobs/Job;)V".equals(descriptor)
                                        && "org/eclipse/xtext/ui/editor/model/XtextDocument".equals(owner))
                                    {
                                        // Сохраняем документ и задание для исходного вызова setValidationJob.
                                        mv.visitInsn(Opcodes.DUP2);
                                        callback(mv, "automaticJob", "BiConsumer");
                                        mv.visitInsn(Opcodes.DUP_X2);
                                        mv.visitInsn(Opcodes.POP);
                                        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer",
                                            "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                                        sites[0]++;
                                    }
                                    super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                                }
                            };
                        }
                        boolean update = RESOURCE.equals(target) && "update".equals(name) && "(IILjava/lang/String;)V".equals(desc);
                        boolean resolve = RESOURCE.equals(target) && "doResolveCrossReferences".equals(name)
                            && "(Lorg/eclipse/xtext/util/CancelIndicator;Lcom/_1c/g5/v8/bm/integration/IBmModel;)V".equals(desc);
                        boolean prepareDeep = deepAnalysis && "collectAndSaveDescriptions".equals(name)
                            && ("(Lorg/eclipse/emf/ecore/resource/Resource;"
                                + "Lorg/eclipse/xtext/builder/resourceloader/IResourceLoader$LoadOperation;"
                                + "Lorg/eclipse/xtext/resource/IResourceDescription$Manager;"
                                + "Lorg/eclipse/xtext/util/CancelIndicator;Z)Ljava/lang/Runnable;").equals(desc);
                        boolean work = WORK.equals(target) && "exec".equals(name)
                            && desc.startsWith("(Lorg/eclipse/xtext/resource/XtextResource;Lorg/eclipse/xtext/util/CancelIndicator;)");
                        boolean diagnostic = DIAGNOSTICIAN.equals(target) && "doValidateContents".equals(name);
                        boolean issues = JOB.equals(target) && "createIssues".equals(name);
                        boolean executor = EXECUTOR.equals(target) && "runLanguageChecks".equals(name);
                        boolean publication = VALIDATOR.equals(target) && "notifyListeners".equals(name)
                            && "(Lorg/eclipse/emf/ecore/resource/Resource;Ljava/util/List;)V".equals(desc);
                        if (mv == null || !(update || work || diagnostic || issues || executor || publication
                            || resolve || prepareDeep))
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            private void issues(String phase)
                            {
                                callback(this, phase, "BiConsumer"); super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, JOB.replace('.', '/'), "xtextDocument", "Lorg/eclipse/xtext/util/concurrent/IReadAccess;");
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                            }

                            private void resourceTypeModel(String phase, int resourceSlot, int detailSlot)
                            {
                                callback(this, "resourceTypeModel", "Consumer");
                                super.visitInsn(Opcodes.ICONST_3);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_0);
                                super.visitLdcInsn(phase); super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_1);
                                super.visitVarInsn(Opcodes.ALOAD, resourceSlot); super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_2);
                                super.visitVarInsn(Opcodes.ALOAD, detailSlot); super.visitInsn(Opcodes.AASTORE);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
                            }

                            private void diagnosticPhase(String phase)
                            {
                                callback(this, "diagnosticPhase", "BiConsumer");
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitLdcInsn(phase);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer",
                                    "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                            }

                            @Override public void visitCode()
                            {
                                super.visitCode();
                                if (diagnostic)
                                    diagnosticPhase("diagnostic.begin");
                                if (issues) { issues("issuesBegin"); sites[3]++; }
                                if (executor)
                                {
                                    callback(this, "moduleTypeModel", "Consumer");
                                    super.visitInsn(Opcodes.ICONST_3);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_0);
                                    super.visitVarInsn(Opcodes.ALOAD, 2); super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_1);
                                    super.visitVarInsn(Opcodes.ALOAD, 7); super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_2);
                                    super.visitVarInsn(Opcodes.ALOAD, 8); super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
                                    sites[3]++;
                                }
                            }

                            private void moduleCheck(boolean enter)
                            {
                                callback(this, "module", "Consumer");
                                super.visitInsn(Opcodes.ICONST_3); super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_0); super.visitVarInsn(Opcodes.ALOAD, 2); super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_1);
                                super.visitVarInsn(Opcodes.ALOAD, checkInfoLayout ? 14 : 16);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_2);
                                super.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/Boolean", enter ? "TRUE" : "FALSE", "Ljava/lang/Boolean;");
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
                            }

                            @Override public void visitMethodInsn(int opcode, String owner, String method, String descriptor, boolean itf)
                            {
                                if (resolve && opcode == Opcodes.INVOKEINTERFACE && "org/slf4j/Logger".equals(owner)
                                    && "error".equals(method) && "(Ljava/lang/String;Ljava/lang/Throwable;)V".equals(descriptor))
                                {
                                    // Слот 3 — исключение, которое EDT пишет в журнал и не передаёт вызывающему.
                                    resourceTypeModel("resolve.caught", 0, 3);
                                    sites[4]++;
                                }
                                if (prepareDeep && opcode == Opcodes.INVOKESTATIC
                                    && "com/_1c/g5/v8/dt/bsl/bm/ui/BmAwareBslUiPlugin".equals(owner)
                                    && "createErrorStatus".equals(method)
                                    && "(Ljava/lang/String;Ljava/lang/Throwable;)Lorg/eclipse/core/runtime/IStatus;".equals(descriptor))
                                {
                                    // Слот 8 — RuntimeException из подготовки описания модуля.
                                    resourceTypeModel("deep.prepare.caught", 1, 8);
                                    sites[4]++;
                                }
                                if (update && opcode == Opcodes.INVOKESPECIAL && "update".equals(method)
                                    && "org/eclipse/xtext/resource/DerivedStateAwareResource".equals(owner)
                                    && "(IILjava/lang/String;)V".equals(descriptor))
                                {
                                    callback(this, "before", "Consumer");
                                    super.visitInsn(Opcodes.ICONST_4); super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    for (int index = 0; index < 4; index++)
                                    {
                                        super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_0 + index);
                                        if (index == 0 || index == 3) super.visitVarInsn(Opcodes.ALOAD, index);
                                        else
                                        {
                                            super.visitVarInsn(Opcodes.ILOAD, index);
                                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false);
                                        }
                                        super.visitInsn(Opcodes.AASTORE);
                                    }
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
                                    sites[0]++;
                                }
                                boolean check = executor && "com/e1c/g5/v8/dt/check/ICheck".equals(owner) && "check".equals(method);
                                if (check)
                                {
                                    moduleCheck(true); sites[0]++;
                                }
                                boolean validationScope = (work || diagnostic) && RESOURCE.replace('.', '/').equals(owner)
                                    && opcode == Opcodes.INVOKEVIRTUAL;
                                boolean methodOnly = validationScope && "isOnlyMethodReparse".equals(method) && "()Z".equals(descriptor);
                                String methodType = "com/_1c/g5/v8/dt/bsl/model/Method";
                                boolean reparseMethod = validationScope && "getReparseMethod".equals(method)
                                    && ("()L" + methodType + ";").equals(descriptor);
                                if (methodOnly || reparseMethod)
                                    super.visitInsn(Opcodes.DUP);
                                boolean moduleValidation = diagnostic && opcode == Opcodes.INVOKEVIRTUAL
                                    && "com/_1c/g5/v8/dt/bsl/validation/ExternalValidatorServiceProvider".equals(owner)
                                    && "validate".equals(method);
                                if (moduleValidation)
                                    diagnosticPhase("moduleChecks.begin");
                                super.visitMethodInsn(opcode, owner, method, descriptor, itf);
                                if (moduleValidation)
                                    diagnosticPhase("moduleChecks.end");
                                if (methodOnly || reparseMethod)
                                {
                                    if (methodOnly)
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
                                    // [ресурс, штатный результат] → [функция, штатный результат, ресурс].
                                    callback(this, "commentScope", "BiFunction");
                                    super.visitInsn(Opcodes.DUP_X2);
                                    super.visitInsn(Opcodes.POP);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, methodOnly ? "java/lang/Boolean" : methodType);
                                    if (methodOnly)
                                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                    sites[5]++;
                                }
                                if (check) { moduleCheck(false); sites[0]++; }
                                if (diagnostic && opcode == Opcodes.INVOKESTATIC && RESOURCE.replace('.', '/').equals(owner)
                                    && "isSingleThreadMode".equals(method) && "()Z".equals(descriptor))
                                {
                                    // Меняем только выбор ветки диагностики. ThreadLocal EDT остаётся у вызывающего.
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
                                    callback(this, "singleThreadValidation", "BiFunction");
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean");
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                    sites[6]++;
                                }
                                if ((work || diagnostic) && "com/_1c/g5/v8/dt/bsl/util/BslUtil".equals(owner)
                                    && "getDependMethodsTree".equals(method) && descriptor.endsWith(")Ljava/util/Collection;"))
                                {
                                    callback(this, "graph", "BiFunction"); super.visitInsn(Opcodes.SWAP); super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Collection");
                                    sites[4]++;
                                }
                                if (publication && "org/eclipse/emf/ecore/resource/Resource".equals(owner)
                                    && "getTimeStamp".equals(method) && "()J".equals(descriptor))
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Long", "valueOf", "(J)Ljava/lang/Long;", false);
                                    callback(this, "stamp", "BiFunction"); super.visitInsn(Opcodes.SWAP);
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Long");
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Long", "longValue", "()J", false);
                                    sites[0]++;
                                }
                                if (work && opcode == Opcodes.INVOKESPECIAL && HOLDER.equals(owner)
                                    && "<init>".equals(method) && "(Ljava/util/Map;)V".equals(descriptor))
                                {
                                    super.visitInsn(Opcodes.DUP); callback(this, "mark", "BiConsumer"); super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.ICONST_2); super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_0); super.visitVarInsn(Opcodes.ALOAD, 1); super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_1); super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, WORK.replace('.', '/'), "this$1", "L" + JOB.replace('.', '/') + ";");
                                    super.visitFieldInsn(Opcodes.GETFIELD, JOB.replace('.', '/'), "xtextDocument", "Lorg/eclipse/xtext/util/concurrent/IReadAccess;");
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                                    sites[0]++;
                                }
                                if ((work || diagnostic) && opcode == Opcodes.INVOKESTATIC && HOLDER.equals(owner)
                                    && "getContextHolder".equals(method))
                                {
                                    callback(this, "filter", "BiFunction"); super.visitInsn(Opcodes.SWAP);
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, HOLDER);
                                    sites[1]++;
                                }
                                if (issues && "java/util/Collection".equals(owner) && "isEmpty".equals(method)
                                    && "()Z".equals(descriptor))
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
                                    callback(this, "skipNativeMerge", "BiFunction"); super.visitInsn(Opcodes.SWAP);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, JOB.replace('.', '/'), "xtextDocument", "Lorg/eclipse/xtext/util/concurrent/IReadAccess;");
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean");
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                    sites[0]++;
                                }
                            }

                            @Override public void visitInsn(int opcode)
                            {
                                if (diagnostic && opcode == Opcodes.IRETURN)
                                    diagnosticPhase("diagnostic.end");
                                if (issues && opcode == Opcodes.ARETURN)
                                {
                                    callback(this, "issuesEnd", "BiFunction");
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.ICONST_3);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_0);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, JOB.replace('.', '/'), "xtextDocument",
                                        "Lorg/eclipse/xtext/util/concurrent/IReadAccess;");
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_1);
                                    super.visitVarInsn(Opcodes.ALOAD, 1); super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP); super.visitInsn(Opcodes.ICONST_2);
                                    super.visitFieldInsn(Opcodes.GETSTATIC, JOB.replace('.', '/'), "ALWAYS_SAVE_ANNOTATION_ISSUE_CODE", "Ljava/util/Set;");
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/List");
                                    sites[2]++;
                                }
                                if (work && opcode == Opcodes.ARETURN)
                                {
                                    callback(this, "finish", "BiConsumer"); super.visitVarInsn(Opcodes.ALOAD, 1); super.visitVarInsn(Opcodes.ALOAD, 2);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                                    sites[2]++;
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                boolean complete = provider ? sites[0] == 1
                    : deepAnalysis ? sites[4] == 1
                    : VALIDATOR.equals(target) ? sites[0] == 2
                    : EXECUTOR.equals(target) ? sites[0] == 2
                    : RESOURCE.equals(target) ? sites[0] == 1
                    : DIAGNOSTICIAN.equals(target) ? sites[1] == 1 && sites[4] == 1 && sites[5] == 4 && sites[6] == 1
                    : JOB.equals(target) ? sites[0] == 1 && sites[2] == 2 && sites[3] == 1
                    : sites[0] == 1 && sites[1] == 1 && sites[2] == 3 && sites[4] == 1 && sites[5] == 2;
                System.getProperties().put(PREFIX + "patch." + target, complete);
                if (complete)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                System.getProperties().put(PREFIX + "patch." + target, false);
            }
        }
    }

    /** Передаёт наблюдателю готовые результаты связывания BSL и списки свойств области видимости. */
    private static final class FormModuleDiagnostics implements WeavingHook
    {
        private static final String LINKER = "com._1c.g5.v8.dt.bsl.linking.BslLinkingDiagnosticMessageProvider";
        private static final String PROPERTIES_SCOPE = "com._1c.g5.v8.dt.bsl.scoping.ContextPropertiesScope";
        private static final String ITEMS_SCOPE = "com._1c.g5.v8.dt.bsl.scoping.ContextItemsScope";
        private static final Set<String> TARGETS = Set.of(LINKER, PROPERTIES_SCOPE, ITEMS_SCOPE);
        private static final String LINK_EVENT = "tormozit.formModuleDiagnostic.link";
        private static final String RAW_SCOPE = "tormozit.formModuleDiagnostic.rawScope";
        private static final String FILTERED_SCOPE = "tormozit.formModuleDiagnostic.filteredScope";

        static void install(BundleContext context)
        {
            BiConsumer<Object, Object> noop = (result, input) -> { };
            System.getProperties().put(LINK_EVENT, noop);
            System.getProperties().put(RAW_SCOPE, noop);
            System.getProperties().put(FILTERED_SCOPE, noop);
            context.registerService(WeavingHook.class, new FormModuleDiagnostics(), null);
        }

        @Override public void weave(WovenClass woven)
        {
            String target = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGETS.contains(target))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] observations = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        var delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                        boolean linking = LINKER.equals(target) && name.equals("getUnresolvedProxyMessage")
                            && descriptor.equals("(Lorg/eclipse/xtext/linking/ILinkingDiagnosticMessageProvider$"
                                + "ILinkingDiagnosticContext;)Lorg/eclipse/xtext/diagnostics/DiagnosticMessage;");
                        boolean raw = PROPERTIES_SCOPE.equals(target) && name.equals("collectAllItems")
                            && descriptor.equals("()Ljava/util/List;");
                        boolean filtered = ITEMS_SCOPE.equals(target) && name.equals("getAllItems")
                            && descriptor.equals("()Ljava/util/List;");
                        if (!linking && !raw && !filtered)
                            return delegate;
                        return new MethodVisitor(Opcodes.ASM9, delegate)
                        {
                            @Override public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN && (linking || raw))
                                    observe(linking ? LINK_EVENT : RAW_SCOPE, linking ? 1 : 0);
                                super.visitInsn(opcode);
                            }

                            @Override public void visitFieldInsn(int opcode, String owner, String field, String desc)
                            {
                                super.visitFieldInsn(opcode, owner, field, desc);
                                if (filtered && opcode == Opcodes.PUTFIELD && ITEMS_SCOPE.replace('.', '/').equals(owner)
                                    && field.equals("allItems") && desc.equals("Ljava/util/List;"))
                                {
                                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                                    mv.visitFieldInsn(Opcodes.GETFIELD, owner, field, desc);
                                    observe(FILTERED_SCOPE, 0);
                                    mv.visitInsn(Opcodes.POP);
                                }
                            }

                            private void observe(String property, int inputSlot)
                            {
                                mv.visitInsn(Opcodes.DUP);
                                EarlyWeaving.emitGetProperty(mv, property, "java/util/function/BiConsumer");
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitVarInsn(Opcodes.ALOAD, inputSlot);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                                observations[0]++;
                            }
                        };
                    }
                }, 0);
                if (observations[0] > 0)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    /** EDT сохраняет в кэш проекта свойства BM до применения фильтра окружения. */
    private static final class GlobalPropertyScopeCacheWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.bm.scoping.BmAwareBslGlobalScopeProvider";
        private static final String SCOPE = "Lorg/eclipse/xtext/scoping/IScope;";
        private static final String METHOD = "(" + SCOPE + "Lorg/eclipse/emf/ecore/resource/Resource;"
            + "Lorg/eclipse/emf/ecore/EReference;Lcom/google/common/base/Predicate;)" + SCOPE;
        private static final String CACHE = "com/_1c/g5/v8/dt/bsl/scoping/BslCachedScopeProvider";
        private static final String RAW_SCOPE = "com/_1c/g5/modeling/xtext/scoping/CachedLightSimpleScope";
        private static final String STORE = "(Lorg/eclipse/core/resources/IProject;" + SCOPE + ")V";

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replacements = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        var delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"getDefaultGlobalScope".equals(name) || !METHOD.equals(descriptor))
                            return delegate;
                        return new MethodVisitor(Opcodes.ASM9, delegate)
                        {
                            private int rawScopeSlot = -1;
                            private boolean constructedRawScope;
                            private int loadedSlot = -1;

                            @Override
                            public void visitVarInsn(int opcode, int slot)
                            {
                                if (opcode == Opcodes.ASTORE && constructedRawScope)
                                    rawScopeSlot = slot;
                                constructedRawScope = false;
                                loadedSlot = opcode == Opcodes.ALOAD ? slot : -1;
                                super.visitVarInsn(opcode, slot);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String desc,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && CACHE.equals(owner)
                                    && "addPropertyScope".equals(method) && STORE.equals(desc)
                                    && loadedSlot == 5 && rawScopeSlot == 6)
                                {
                                    // Слот 5 — CompositeScope запроса, слот 6 — CachedLightSimpleScope без фильтра.
                                    mv.visitInsn(Opcodes.POP);
                                    mv.visitVarInsn(Opcodes.ALOAD, rawScopeSlot);
                                    replacements[0]++;
                                }
                                loadedSlot = -1;
                                constructedRawScope = opcode == Opcodes.INVOKESPECIAL && RAW_SCOPE.equals(owner)
                                    && "<init>".equals(method) && "(Ljava/lang/Iterable;ZLjava/util/Collection;)V".equals(desc);
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            }
                        };
                    }
                }, 0);
                if (replacements[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    private static final class GlobalExportUriWeaving implements WeavingHook
    {
        private static final String COPY = "org/eclipse/xtext/builder/clustering/CopiedResourceDescription";
        private static final String COPY_EXPORT = COPY + "$1";
        private static final String URI = "org/eclipse/emf/common/util/URI";
        private static final String DESCRIPTION = "org/eclipse/xtext/resource/IEObjectDescription";
        private static final String CALLBACK = "tormozit.globalExport.copyUri";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (BiFunction<Object, Object, Object>) (uri, base) -> uri);
            context.registerService(WeavingHook.class, new GlobalExportUriWeaving(), null);
        }

        @Override public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !COPY_EXPORT.replace('/', '.').equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        var delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"apply".equals(name) || !descriptor.equals("(L" + DESCRIPTION + ";)L" + DESCRIPTION + ";"))
                            return delegate;
                        return new MethodVisitor(Opcodes.ASM9, delegate)
                        {
                            @Override public void visitMethodInsn(int opcode, String owner, String called,
                                String desc, boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEINTERFACE && "org/eclipse/emf/ecore/InternalEObject".equals(owner)
                                    && "eSetProxyURI".equals(called) && desc.equals("(L" + URI + ";)V"))
                                {
                                    EarlyWeaving.emitGetProperty(mv, CALLBACK, "java/util/function/BiFunction");
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                                    mv.visitFieldInsn(Opcodes.GETFIELD, COPY_EXPORT, "this$0", "L" + COPY + ";");
                                    mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, COPY, "getURI", "()L" + URI + ";", false);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    mv.visitTypeInsn(Opcodes.CHECKCAST, URI);
                                    sites[0]++;
                                }
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                            }
                        };
                    }
                }, 0);
                if (sites[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    /** Сдвиг вставки обработчика после переменных с сохранением штатного оформления области. */
    private static final class EventHandlerInsertWeaving implements WeavingHook
    {
        private static final String PROVIDER = "com._1c.g5.v8.dt.bsl.ui.event.BslModuleTextInsertInfoServiceProvider";
        private static final String REGIONS_PROVIDER = "com._1c.g5.v8.dt.bsl.ui.event.BslModuleRegionsInfoServiceProvider";
        private static final String INFO = "com/_1c/g5/v8/dt/bsl/common/IBslModuleTextInsertInfo";
        private static final String INSERT = "(Lorg/eclipse/xtext/ui/editor/model/IXtextDocument;"
            + "ILcom/_1c/g5/v8/dt/bsl/common/IBslModuleEventData;)L" + INFO + ";";
        private static final String WRAP = "(L" + INFO + ";Ljava/lang/String;)Ljava/lang/String;";
        private static final String ADJUST = "tormozit.eventHandler.adjustInsertInfo";
        private static final String ORIGINAL = "tormozit.eventHandler.originalInsertInfo";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(ADJUST, (BiFunction<Object, Object, Object>) (info, document) -> info);
            System.getProperties().putIfAbsent(ORIGINAL, (Function<Object, Object>) info -> info);
            context.registerService(WeavingHook.class, new EventHandlerInsertWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String type = woven.getClassName();
            boolean adjust = PROVIDER.equals(type);
            if (woven.getState() != WovenClass.TRANSFORMING || (!adjust && !REGIONS_PROVIDER.equals(type)))
                return;
            try
            {
                byte[] bytes = transform(woven.getBytes(), adjust);
                if (bytes == null)
                    WeavingFailures.unmatched(woven, getClass());
                else
                    woven.setBytes(bytes);
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }

        private static byte[] transform(byte[] input, boolean adjust)
        {
            var reader = new ClassReader(input);
            var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] sites = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (adjust ? !("getEventHandlerTextInsertInfo".equals(name) && INSERT.equals(descriptor))
                        : !("wrap".equals(name) && WRAP.equals(descriptor)))
                        return delegate;
                    return new MethodVisitor(Opcodes.ASM9, delegate)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            if (adjust)
                                return;
                            EarlyWeaving.emitGetProperty(mv, ORIGINAL, "java/util/function/Function");
                            mv.visitVarInsn(Opcodes.ALOAD, 1);
                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                            mv.visitTypeInsn(Opcodes.CHECKCAST, INFO);
                            mv.visitVarInsn(Opcodes.ASTORE, 1);
                            sites[0]++;
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (adjust && opcode == Opcodes.ARETURN)
                            {
                                EarlyWeaving.emitGetProperty(mv, ADJUST, "java/util/function/BiFunction");
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitVarInsn(Opcodes.ALOAD, 1);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, INFO);
                                sites[0]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return sites[0] == (adjust ? 2 : 1) ? writer.toByteArray() : null;
        }
    }

    private static final class UnpersistableReferenceDiagnostics implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.bm.core.internal.transaction.TransactionService";
        private static final String CALLBACK = "tormozit.typeModel.unpersistableReference";
        private static final String OBJECT_DATA = "com/_1c/g5/v8/bm/core/internal/IObjectData";
        private static final String DESCRIPTOR = "(Lcom/_1c/g5/v8/bm/core/internal/transaction/TransactionService$TransactionHandle;"
            + "Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/bm/core/internal/IBmInternalNamespace;L"
            + OBJECT_DATA + ";Lorg/eclipse/emf/ecore/EStructuralFeature;)Lcom/_1c/g5/v8/bm/core/internal/IReferenceValue;";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Consumer<Object[]>) event -> { });
            context.registerService(WeavingHook.class, new UnpersistableReferenceDiagnostics(), null);
        }

        @Override public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        var delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"createPersistableReferenceValue".equals(name) || !DESCRIPTOR.equals(descriptor)
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return delegate;
                        return new MethodVisitor(Opcodes.ASM9, delegate)
                        {
                            @Override public void visitTypeInsn(int opcode, String type)
                            {
                                if (opcode == Opcodes.NEW
                                    && "com/_1c/g5/v8/bm/common/check/BmAssertionException".equals(type))
                                {
                                    // Слот 2 уже содержит результат привязки цели к транзакции.
                                    EarlyWeaving.emitGetProperty(mv, CALLBACK, "java/util/function/Consumer");
                                    mv.visitInsn(Opcodes.ICONST_3);
                                    mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    for (int i = 0; i < 3; i++)
                                    {
                                        mv.visitInsn(Opcodes.DUP);
                                        mv.visitInsn(Opcodes.ICONST_0 + i);
                                        mv.visitVarInsn(Opcodes.ALOAD, i == 0 ? 2 : i + 3);
                                        if (i == 1)
                                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, OBJECT_DATA, "getObject",
                                                "()Lcom/_1c/g5/v8/bm/core/BmObject;", true);
                                        mv.visitInsn(Opcodes.AASTORE);
                                    }
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept",
                                        "(Ljava/lang/Object;)V", true);
                                    sites[0]++;
                                }
                                super.visitTypeInsn(opcode, type);
                            }
                        };
                    }
                }, 0);
                if (sites[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    /**
     * Равные соседние переменные заставляют TreeViewer.replace очищать друг друга (#1077).
     * Списки контекстных свойств — общие для количества детей и их загрузки в деревья отладчика.
     * Индексируемые элементы коллекций не фильтруем: их позиции должны совпадать с getSize/getVariable.
     * Фильтр основного бандла сохраняет первое вхождение; до его старта список не меняется.
     * BslPrimitiveValue.updatePresentation вызывает valueStateChanged из конструктора BslValue,
     * до присваивания contextVariables = EMPTY_CHILDREN. Эти уведомления ещё не готового объекта
     * не отправляем: опубликованный результат родителя сам уведомит потребителей после расчёта.
     * При раскрытии одной уже заполненной строки-заглушки явно запрашиваем количество детей:
     * штатный TreeViewer делает это только для заглушки с data == null.
     */
    private static final class DebugValueWeaving implements WeavingHook
    {
        private static final String PREFIX = "com._1c.g5.v8.dt.internal.debug.core.model.values.";
        private static final String VIEWER = "org.eclipse.debug.internal.ui.viewers.model.InternalTreeModelViewer";
        private static final String WATCH_CONTAINER = "com._1c.g5.v8.dt.debug.ui.viewers.BslWatchExpressionModelProxyContainer";
        private static final String WATCH_RESULT_LISTENER = WATCH_CONTAINER + "$WatchExpressionResultListener";
        private static final String DEBUG_THREAD = "com._1c.g5.v8.dt.internal.debug.core.model.RuntimeDebugTargetThread";
        private static final String DEBUG_MODEL = "com/_1c/g5/v8/dt/debug/core/model/";
        private static final String FRAME = DEBUG_MODEL + "IBslStackFrame";
        private static final Set<String> TARGETS = Set.of(PREFIX + "BslValue", PREFIX + "BslContextValue",
            PREFIX + "BslIndexedValue", VIEWER, WATCH_RESULT_LISTENER, WATCH_CONTAINER, DEBUG_THREAD);
        private static final String ARRAY = "[Lcom/_1c/g5/v8/dt/debug/core/model/IBslVariable;";
        private static final String CALLBACK = "tormozit.debug.uniqueValueChildren";
        private static final String STATUS = "tormozit.debug.uniqueValueChildren.patch";
        private static final String EXPANDED = "tormozit.debug.valueTreeExpanded";
        private static final String WATCH_RESULT_PUBLISHED = "tormozit.debug.watchResultPublished";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object, Object>) value -> value);
            System.getProperties().putIfAbsent(EXPANDED,
                (java.util.function.BiConsumer<Object, Object>) (viewer, item) -> { });
            System.getProperties().putIfAbsent(WATCH_RESULT_PUBLISHED, (Consumer<Object>) expression -> { });
            WatchSuspensions.install();
            context.registerService(WeavingHook.class, new DebugValueWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGETS.contains(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = new int[1];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (WATCH_RESULT_LISTENER.equals(woven.getClassName()) && "watchEvaluationFinished".equals(name)
                            && "(Lorg/eclipse/debug/core/model/IWatchExpressionResult;)V".equals(descriptor))
                            return watchResultFallback(mv, patched);
                        if (DEBUG_THREAD.equals(woven.getClassName()) && "suspended".equals(name) && "(I)V".equals(descriptor))
                            return WatchSuspensions.threadSuspended(mv, patched);
                        if (WATCH_CONTAINER.equals(woven.getClassName()))
                            return WatchSuspensions.expressionContext(mv, name, descriptor, patched);
                        if (VIEWER.equals(woven.getClassName()) && "handleTreeExpand".equals(name)
                            && "(Lorg/eclipse/swt/events/TreeEvent;)V".equals(descriptor))
                        {
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override
                                public void visitInsn(int opcode)
                                {
                                    if (opcode == Opcodes.RETURN)
                                    {
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                            "()Ljava/util/Properties;", false);
                                        super.visitLdcInsn(EXPANDED);
                                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                            "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                        super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiConsumer");
                                        super.visitVarInsn(Opcodes.ALOAD, 0);
                                        super.visitVarInsn(Opcodes.ALOAD, 1);
                                        super.visitFieldInsn(Opcodes.GETFIELD, "org/eclipse/swt/events/TreeEvent", "item",
                                            "Lorg/eclipse/swt/widgets/Widget;");
                                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept",
                                            "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                                        patched[0]++;
                                    }
                                    super.visitInsn(opcode);
                                }
                            };
                        }
                        if ((PREFIX + "BslValue").equals(woven.getClassName())
                            && "valueStateChanged".equals(name) && "()V".equals(descriptor))
                        {
                            patched[0]++;
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override
                                public void visitCode()
                                {
                                    super.visitCode();
                                    String owner = PREFIX.replace('.', '/') + "BslValue";
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, owner, "contextVariables", ARRAY);
                                    Label initialized = new Label();
                                    super.visitJumpInsn(Opcodes.IFNONNULL, initialized);
                                    super.visitInsn(Opcodes.RETURN);
                                    super.visitLabel(initialized);
                                    super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                                }
                            };
                        }
                        String method = (PREFIX + "BslIndexedValue").equals(woven.getClassName())
                            ? "getContextVariables" : "getVariables";
                        if (!method.equals(name) || !("()" + ARRAY).equals(descriptor))
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                        "()Ljava/util/Properties;", false);
                                    super.visitLdcInsn(CALLBACK);
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function");
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, ARRAY);
                                    patched[0]++;
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (WATCH_RESULT_LISTENER.equals(woven.getClassName()) && patched[0] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                if (WATCH_CONTAINER.equals(woven.getClassName()) && patched[0] != 2)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                if (patched[0] > 0)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put(STATUS, woven.getClassName() + " sites=" + patched[0]);
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.getProperties().put(STATUS, "error " + failure);
            }
        }

        /** debug.ui 10.0.1.v202609041212 и 11.0.0.v202610211527: опубликовать результат,
         * если прежнее значение не сформировало запрос на обновление. */
        private static MethodVisitor watchResultFallback(MethodVisitor mv, int[] patched)
        {
            return new MethodVisitor(Opcodes.ASM9, mv)
            {
                private boolean readTypeChange;
                private boolean readReevaluation;
                private Label publishResult;

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                    boolean isInterface)
                {
                    if (opcode == Opcodes.INVOKEVIRTUAL && "org/eclipse/debug/internal/core/WatchExpression".equals(owner)
                        && "setResult".equals(name)
                        && "(Lorg/eclipse/debug/core/model/IWatchExpressionResult;)V".equals(descriptor))
                    {
                        super.visitInsn(Opcodes.DUP2);
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        super.visitInsn(Opcodes.POP);
                        EarlyWeaving.emitGetProperty(mv, WATCH_RESULT_PUBLISHED, "java/util/function/Consumer");
                        super.visitInsn(Opcodes.SWAP);
                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept",
                            "(Ljava/lang/Object;)V", true);
                        return;
                    }
                    super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    if (opcode == Opcodes.INVOKESTATIC && (DEBUG_MODEL + "ReevaluationMerger").equals(owner)
                        && "isTypeChanged".equals(name))
                        readTypeChange = true;
                    if (opcode == Opcodes.INVOKEINTERFACE && (DEBUG_MODEL + "values/IBslValue").equals(owner)
                        && "reevaluate".equals(name)
                        && ("()L" + DEBUG_MODEL + "evaluation/IEvaluationChain;").equals(descriptor))
                        readReevaluation = true;
                }

                @Override
                public void visitJumpInsn(int opcode, Label target)
                {
                    if (opcode == Opcodes.IFNE && readTypeChange)
                        publishResult = target;
                    if (opcode == Opcodes.IFNULL && readReevaluation && publishResult != null)
                    {
                        target = publishResult;
                        patched[0]++;
                    }
                    readTypeChange = false;
                    readReevaluation = false;
                    super.visitJumpInsn(opcode, target);
                }
            };
        }

        /** EDT переиспользует кадр стека. Совпадение кадра и строки имеет смысл только в пределах одной остановки. */
        private static final class WatchSuspensions
        {
            private static final String STOP = "tormozit.debug.watchSuspension";
            private static final String EVALUATION = STOP + ".evaluation";
            private static final String CHANGED = STOP + ".changed";
            private static final Map<Object, Long> stops = new WeakHashMap<>();
            private static final Map<Object, Long> evaluations = new WeakHashMap<>();
            private static long sequence;

            static void install()
            {
                var properties = System.getProperties();
                properties.put(STOP, (Consumer<Object>) WatchSuspensions::stopped);
                properties.put(EVALUATION, (BiConsumer<Object, Object>) WatchSuspensions::evaluating);
                properties.put(CHANGED, (BiPredicate<Object, Object>) WatchSuspensions::changed);
            }

            private static synchronized void stopped(Object thread)
            {
                stops.put(thread, ++sequence);
            }

            private static synchronized void evaluating(Object container, Object thread)
            {
                long stop = stops.getOrDefault(thread, 0L);
                evaluations.put(container, stop);
            }

            private static synchronized boolean changed(Object container, Object thread)
            {
                long stop = stops.getOrDefault(thread, 0L);
                long evaluated = evaluations.getOrDefault(container, 0L);
                return stop != 0 && stop != evaluated;
            }

            private static MethodVisitor threadSuspended(MethodVisitor mv, int[] patched)
            {
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                        boolean isInterface)
                    {
                        if (opcode == Opcodes.INVOKEVIRTUAL && DEBUG_THREAD.replace('.', '/').equals(owner)
                            && "fireSuspendEvent".equals(name) && "(I)V".equals(descriptor))
                        {
                            EarlyWeaving.emitGetProperty(mv, STOP, "java/util/function/Consumer");
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept",
                                "(Ljava/lang/Object;)V", true);
                            patched[0]++;
                        }
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }
                };
            }

            private static MethodVisitor expressionContext(MethodVisitor mv, String name, String descriptor, int[] patched)
            {
                if ("createEvaluationChain".equals(name)
                    && ("(Lcom/_1c/g5/v8/dt/debug/ui/viewers/BslWatchExpressionModelProxy;L" + FRAME + ";)L"
                        + DEBUG_MODEL + "evaluation/IEvaluationChain;").equals(descriptor))
                {
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            emitContext(mv, EVALUATION, "java/util/function/BiConsumer", 2);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", true);
                            patched[0]++;
                        }
                    };
                }
                if (!"debugContextChanged".equals(name) || !"(Lorg/eclipse/debug/ui/contexts/DebugContextEvent;)V".equals(descriptor))
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    private boolean readCachedLine;
                    private boolean readFrameLine;

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor)
                    {
                        readCachedLine = opcode == Opcodes.GETFIELD && WATCH_CONTAINER.replace('.', '/').equals(owner)
                            && "contextLineNumber".equals(name) && "I".equals(descriptor);
                        super.visitFieldInsn(opcode, owner, name, descriptor);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                        boolean isInterface)
                    {
                        readFrameLine = readCachedLine && FRAME.equals(owner)
                            && "getLineNumber".equals(name) && "()I".equals(descriptor);
                        readCachedLine = false;
                        super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    }

                    @Override
                    public void visitJumpInsn(int opcode, Label target)
                    {
                        if (opcode == Opcodes.IF_ICMPEQ && readFrameLine)
                        {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "compare", "(II)I", false);
                            emitContext(mv, CHANGED, "java/util/function/BiPredicate", 3);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z", true);
                            super.visitInsn(Opcodes.IOR);
                            opcode = Opcodes.IFEQ;
                            patched[0]++;
                        }
                        readCachedLine = false;
                        readFrameLine = false;
                        super.visitJumpInsn(opcode, target);
                    }
                };
            }

            private static void emitContext(MethodVisitor mv, String property, String type, int frameSlot)
            {
                EarlyWeaving.emitGetProperty(mv, property, type);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitVarInsn(Opcodes.ALOAD, frameSlot);
                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FRAME, "getThread",
                    "()L" + DEBUG_MODEL + "IRuntimeDebugTargetThread;", true);
            }
        }
    }

    /**
     * Переход к вложенной колонке реквизита формы. Штатный поздний переход страницы
     * ({@code FormEditorPage.createPageControls → gotoSelection}) берёт выделение и превращает
     * его в компонент через приватный {@code getEditorComponentDescriptor(Object)}; для колонки
     * ({@code FormAttributeColumn}) тот поднимается по контейнерам до {@code FormAttribute} и
     * возвращает ВНЕШНИЙ реквизит — в дереве реквизитов выделяется он, а не колонка.
     *
     * <p>Вплетаем проверку в начало метода: для любого {@code AbstractFormAttribute} возвращаем
     * сам объект, а не контейнер. Дерево реквизитов само превращает его в свою строку
     * ({@code IDataSourceInfoAssociationService.findPropertyInfo} поддерживает и
     * {@code FormAttribute.columns}, и {@code FormAttributeAdditionalColumns.columns}). Для
     * реквизита верхнего уровня результат прежний — {@code (ATTRIBUTES, реквизит)}.
     */
    private static final class FormAttributeSelectionWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.form.ui.editor.FormEditorPage"; //$NON-NLS-1$
        private static final String METHOD = "getEditorComponentDescriptor"; //$NON-NLS-1$
        private static final String DESCRIPTOR = "(Ljava/lang/Object;)Lcom/_1c/g5/v8/dt/common/Pair;"; //$NON-NLS-1$
        private static final String ATTRIBUTE = "com/_1c/g5/v8/dt/form/model/AbstractFormAttribute"; //$NON-NLS-1$
        private static final String DATA_ROW = "com/_1c/g5/v8/dt/form/model/PropertyInfo"; //$NON-NLS-1$
        private static final String COMPONENT = "com/_1c/g5/v8/dt/form/ui/editor/FormEditorComponent"; //$NON-NLS-1$
        private static final String PAIR = "com/_1c/g5/v8/dt/common/Pair"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new FormAttributeSelectionWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = transform(woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put("tormozit.formAttributeSelection.woven", bytes != null); //$NON-NLS-1$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.getProperties().put("tormozit.formAttributeSelection.failed", //$NON-NLS-1$
                    String.valueOf(failure));
            }
        }

        /** @return {@code null} — сигнатура метода не найдена (правка не применена) */
        static byte[] transform(byte[] classfileBuffer)
        {
            ClassReader reader = new ClassReader(classfileBuffer);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
            AtomicBoolean touched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (visitor == null || !METHOD.equals(name) || !DESCRIPTOR.equals(descriptor))
                        return visitor;
                    return new MethodVisitor(Opcodes.ASM9, visitor)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            Label stock = new Label();
                            Label attribute = new Label();
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitTypeInsn(Opcodes.INSTANCEOF, ATTRIBUTE);
                            super.visitJumpInsn(Opcodes.IFNE, attribute);
                            // Строка данных формы (Объект.Команды) тоже имеет свою строку дерева.
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitTypeInsn(Opcodes.INSTANCEOF, DATA_ROW);
                            super.visitJumpInsn(Opcodes.IFEQ, stock);
                            super.visitLabel(attribute);
                            super.visitFieldInsn(Opcodes.GETSTATIC, COMPONENT, "ATTRIBUTES", //$NON-NLS-1$
                                "L" + COMPONENT + ";"); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, PAIR, "newPair", //$NON-NLS-1$
                                "(Ljava/lang/Object;Ljava/lang/Object;)L" + PAIR + ";", false); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitInsn(Opcodes.ARETURN);
                            super.visitLabel(stock);
                            touched.set(true);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched.get() ? writer.toByteArray() : null;
        }
    }

    private static final class ComparisonFailureWeaving implements WeavingHook
    {
        private static final String PROVIDER =
            "com/e1c/g5/v8/dt/internal/distribution/index/DistributionSupportIndexProvider";
        private static final String TASK =
            "com/_1c/g5/v8/dt/internal/compare/run/RecompareOnChangedTopObjectsTask";
        private static final String SESSION = "com/_1c/g5/v8/dt/internal/compare/ComparisonSession";
        private static final String ENGINE = "com/_1c/g5/v8/bm/core/IBmEngine";
        private static final String NAMESPACE = "com/_1c/g5/v8/bm/core/IBmNamespace";
        private static final String MD_OBJECT = "com/_1c/g5/v8/dt/metadata/mdclass/MdObject";
        private static final String RUN = "(Lcom/_1c/g5/v8/dt/internal/compare/run/IBatchComparisonRunner;)Z";
        private static final String CLOSED_TREE = "tormozit.compare.failure.closedTree";

        static void install(BundleContext context)
        {
            System.getProperties().put(CLOSED_TREE, (java.util.function.BiPredicate<String, IllegalStateException>)
                ComparisonFailureWeaving::closedTreeFailure);
            context.registerService(WeavingHook.class, new ComparisonFailureWeaving(), null);
        }

        private static boolean closedTreeFailure(String namespace, IllegalStateException failure)
        {
            StackTraceElement[] stack = failure.getStackTrace();
            return stack.length != 0 && "checkNamespaceActive".equals(stack[0].getMethodName())
                && "com._1c.g5.v8.bm.core.internal.engine.BmEngineDelegate".equals(stack[0].getClassName())
                && ("The namespace '" + namespace + "' is inactive").equals(failure.getMessage());
        }

        @Override
        public void weave(WovenClass woven)
        {
            String owner = woven.getClassName().replace('.', '/');
            if (woven.getState() != WovenClass.TRANSFORMING || (!PROVIDER.equals(owner) && !TASK.equals(owner)))
                return;
            try
            {
                byte[] bytes = transform(owner, woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static byte[] transform(String owner, byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES);
            int[] patched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    if (TASK.equals(owner) && "run".equals(name) && RUN.equals(descriptor))
                    {
                        emitRecompare(super.visitMethod(access, name, descriptor, signature, exceptions));
                        patched[0]++;
                        return super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, "runWithActiveTree",
                            descriptor, signature, exceptions);
                    }
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!PROVIDER.equals(owner) || !"getDistributionItemSettings".equals(name)
                        || !descriptor.startsWith("(L" + MD_OBJECT + ";"))
                        return mv;
                    String result = Type.getReturnType(descriptor).getDescriptor();
                    if (!"Lcom/_1c/g5/v8/dt/common/Pair;".equals(result) && !"Ljava/util/Optional;".equals(result))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String target, String method, String desc, boolean itf)
                        {
                            super.visitMethodInsn(opcode, target, method, desc, itf);
                            if (!MD_OBJECT.equals(target) || !"getUuid".equals(method) || !"()Ljava/util/UUID;".equals(desc))
                                return;
                            Label hasUuid = new Label();
                            visitInsn(Opcodes.DUP);
                            visitJumpInsn(Opcodes.IFNONNULL, hasUuid);
                            visitInsn(Opcodes.POP);
                            if ("Ljava/util/Optional;".equals(result))
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Optional", "empty",
                                    "()Ljava/util/Optional;", false);
                            else
                                visitInsn(Opcodes.ACONST_NULL);
                            visitInsn(Opcodes.ARETURN);
                            visitLabel(hasUuid);
                            patched[0]++;
                        }
                    };
                }
            }, 0);
            return patched[0] == 1 ? writer.toByteArray() : null;
        }

        private static void emitRecompare(MethodVisitor mv)
        {
            Label start = new Label(), end = new Label(), caught = new Label(), rethrow = new Label();
            mv.visitCode();
            // Модель может закрыться и после проверки isActive().
            mv.visitTryCatchBlock(start, end, caught, "java/lang/IllegalStateException");
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitFieldInsn(Opcodes.GETFIELD, TASK, "session", "L" + SESSION + ";");
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, SESSION, "getBmEngine", "()L" + ENGINE + ";", false);
            mv.visitVarInsn(Opcodes.ASTORE, 2);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitJumpInsn(Opcodes.IFNULL, start);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, ENGINE, "isActive", "()Z", true);
            mv.visitJumpInsn(Opcodes.IFNE, start);
            // false позволяет штатному планировщику перейти к следующей задаче.
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitLabel(start);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, TASK, "runWithActiveTree", RUN, false);
            mv.visitLabel(end);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitLabel(caught);
            mv.visitVarInsn(Opcodes.ASTORE, 3);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitJumpInsn(Opcodes.IFNULL, rethrow);
            emitProperty(mv, CLOSED_TREE, "java/util/function/BiPredicate");
            emitNamespaceName(mv);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test",
                "(Ljava/lang/Object;Ljava/lang/Object;)Z", true);
            mv.visitJumpInsn(Opcodes.IFEQ, rethrow);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitLabel(rethrow);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitInsn(Opcodes.ATHROW);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitNamespaceName(MethodVisitor mv)
        {
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, ENGINE, "asNamespace", "()L" + NAMESPACE + ";", true);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, NAMESPACE, "getName", "()Ljava/lang/String;", true);
        }

        private static void emitProperty(MethodVisitor mv, String key, String type)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false);
            mv.visitLdcInsn(key);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
            mv.visitTypeInsn(Opcodes.CHECKCAST, type);
        }
    }

    /** Штатный IGNORE_WHITESPACE управляет построчным и посимвольным сравнением. */
    private static final class CompareWhitespaceWeaving implements WeavingHook
    {
        private static final String LINE = "org/eclipse/compare/internal/DocLineComparator"; //$NON-NLS-1$
        private static final String MERGER = "org/eclipse/compare/internal/merge/DocumentMerger"; //$NON-NLS-1$
        private static final String DIFF = MERGER + "$Diff"; //$NON-NLS-1$
        private static final String PROPERTY_ACTION = "org/eclipse/compare/internal/ChangePropertyAction"; //$NON-NLS-1$
        private static final String PREFERENCES = "org/eclipse/compare/internal/ComparePreferencePage"; //$NON-NLS-1$
        private static final String ADD_CHECK_BOX_DESC =
            "(Lorg/eclipse/swt/widgets/Composite;Ljava/lang/String;Ljava/lang/String;I)Lorg/eclipse/swt/widgets/Button;"; //$NON-NLS-1$
        private static final String INPUT = MERGER + "$IDocumentMergerInput"; //$NON-NLS-1$
        private static final String DOCUMENT = "Lorg/eclipse/jface/text/IDocument;"; //$NON-NLS-1$
        private static final String SUPPORT = "tormozit/CompareWhitespaceSupport"; //$NON-NLS-1$
        private static final String TOKEN_DESC =
            "(Ljava/lang/String;)Lorg/eclipse/compare/contentmergeviewer/ITokenComparator;"; //$NON-NLS-1$
        private static final String LINE_DESC = "(Ljava/lang/String;Ljava/lang/String;IIL" + LINE + ";)Z"; //$NON-NLS-1$ //$NON-NLS-2$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String target = woven.getClassName().replace('.', '/');
            if (!LINE.equals(target) && !MERGER.equals(target) && !PROPERTY_ACTION.equals(target) && !PREFERENCES.equals(target))
                return;
            try
            {
                byte[] bytes = transform(woven.getBytes(), target);
                if (bytes == null)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                woven.setBytes(bytes);
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static byte[] transform(byte[] bytes, String target)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            boolean[] replaced = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean fullDiff = "doDiff".equals(name) && "()V".equals(descriptor); //$NON-NLS-1$ //$NON-NLS-2$
                    boolean findDiff = "findDiff".equals(name) && ("(CI)L" + DIFF + ";").equals(descriptor); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    if (MERGER.equals(target) && (fullDiff || findDiff))
                    {
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf)
                            {
                                if (MERGER.equals(owner) && "isIgnoreWhitespace".equals(method) && "()Z".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    // Блоки строятся по исходному тексту. Расчёт токенов остаётся отдельным.
                                    super.visitInsn(Opcodes.POP);
                                    super.visitInsn(Opcodes.ICONST_0);
                                    replaced[0] = true;
                                    return;
                                }
                                if (fullDiff && MERGER.equals(owner) && "useChange".equals(method) //$NON-NLS-1$
                                    && ("(L" + DIFF + ";)Z").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, MERGER, "fInput", "L" + INPUT + ";"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                    // Документы уже получены в начале doDiff, до вложенного цикла SWT.
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitVarInsn(Opcodes.ALOAD, 2);
                                    super.visitVarInsn(Opcodes.ALOAD, 5);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, SUPPORT, "isIgnoredWhitespaceBlock", //$NON-NLS-1$
                                        "(L" + DIFF + ";L" + INPUT + ";" + DOCUMENT + DOCUMENT + DOCUMENT + ")Z", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                                    super.visitFieldInsn(Opcodes.PUTFIELD, DIFF, "fIsWhitespace", "Z"); //$NON-NLS-1$ //$NON-NLS-2$
                                }
                                super.visitMethodInsn(opcode, owner, method, desc, itf);
                            }
                        };
                    }
                    if (PROPERTY_ACTION.equals(target) && "setChecked".equals(name) && "(Z)V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        replaced[0] = true;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.RETURN)
                                {
                                    // Eclipse заново задаёт старый текст при каждом изменении состояния.
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, PROPERTY_ACTION, "fPropertyKey", "Ljava/lang/String;"); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, SUPPORT, "updateIgnoreWhitespaceActionTooltip", //$NON-NLS-1$
                                        "(Lorg/eclipse/jface/action/IAction;Ljava/lang/String;)V", false); //$NON-NLS-1$
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                    if (PREFERENCES.equals(target) && "addCheckBox".equals(name) && ADD_CHECK_BOX_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        replaced[0] = true;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitVarInsn(Opcodes.ALOAD, 3);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, SUPPORT, "updateIgnoreWhitespacePreferenceTooltip", //$NON-NLS-1$
                                        "(Lorg/eclipse/swt/widgets/Button;Ljava/lang/String;)V", false); //$NON-NLS-1$
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                    if (LINE.equals(target) && "compareIgnoreWhitespace".equals(name) && LINE_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        mv.visitCode();
                        mv.visitVarInsn(Opcodes.ALOAD, 1);
                        mv.visitVarInsn(Opcodes.ALOAD, 2);
                        mv.visitMethodInsn(Opcodes.INVOKESTATIC, SUPPORT, "equalIgnoringWhitespace", //$NON-NLS-1$
                            "(Ljava/lang/String;Ljava/lang/String;)Z", false); //$NON-NLS-1$
                        mv.visitInsn(Opcodes.IRETURN);
                    }
                    else if (MERGER.equals(target) && "createTokenComparator".equals(name) && TOKEN_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        mv.visitCode();
                        writeTokenComparator(mv);
                    }
                    else
                        return mv;

                    replaced[0] = true;
                    mv.visitMaxs(0, 0);
                    mv.visitEnd();
                    return null;
                }
            }, 0);
            return replaced[0] ? writer.toByteArray() : null;
        }

        private static void writeTokenComparator(MethodVisitor mv)
        {
            Label stock = new Label();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MERGER, "isIgnoreWhitespace", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitJumpInsn(Opcodes.IFEQ, stock);
            loadInputAndText(mv);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, SUPPORT, "createWhitespaceTokenComparator", //$NON-NLS-1$
                "(L" + INPUT + ";" + TOKEN_DESC.substring(1), false); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.ARETURN);

            mv.visitLabel(stock);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            loadInputAndText(mv);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, INPUT, "createTokenComparator", TOKEN_DESC, true); //$NON-NLS-1$
            mv.visitInsn(Opcodes.ARETURN);
        }

        private static void loadInputAndText(MethodVisitor mv)
        {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitFieldInsn(Opcodes.GETFIELD, MERGER, "fInput", "L" + INPUT + ";"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitVarInsn(Opcodes.ALOAD, 1);
        }
    }

    /**
     * Старое слева, новое справа — до создания виджетов окна сравнения.
     *
     * <p>EGit и Team кладут рабочую/индексную/новую ревизию в левый input, а старую — в правый.
     * Подмена в уже открытом вьюере даёт два кадра (сначала штатный порядок, потом наш), поэтому
     * вплетаемся в {@code CompareEditorInput.run}: там {@code prepareInput} уже заполнил
     * {@code fInput} и подписи, но {@code createContents} ещё не вызывался. Меняем стороны в
     * подготовленном {@code DiffNode} и в {@code CompareConfiguration}; поля editor input не
     * трогаем — EGit читает {@code left} при сохранении и поиске ресурса. Обычный тумблер
     * «Поменять местами» ({@code MIRRORED}) остаётся выключенным и работает штатно.
     *
     * <p>Сравнение двух произвольных коммитов ({@code GitCompareEditorInput}) не трогаем: порядок
     * задаёт пользователь, надёжного признака «кто новее» нет.
     */
    private static final class CompareSideOrderWeaving implements WeavingHook
    {
        private static final String TARGET = "org.eclipse.compare.CompareEditorInput"; //$NON-NLS-1$
        private static final String RUN_DESC = "(Lorg/eclipse/core/runtime/IProgressMonitor;)V"; //$NON-NLS-1$
        private static final String PROP_NORMALIZE = "tormozit.compare.sideOrder.normalize"; //$NON-NLS-1$
        private static final String PROP_IS_NORMALIZED = "tormozit.compare.sideOrder.isNormalized"; //$NON-NLS-1$
        private static final String PROP_PATCH = "tormozit.compare.sideOrder.patch"; //$NON-NLS-1$
        private static final String SUFFIX_MAIN = " (основной)"; //$NON-NLS-1$
        private static final String SUFFIX_PREVIOUS = " (предыдущий)"; //$NON-NLS-1$
        private static final String FILE_REVISION = "GitCompareFileRevisionEditorInput"; //$NON-NLS-1$
        private static final String LOCAL_HISTORY_SUFFIX = ".CompareFileRevisionEditorInput"; //$NON-NLS-1$
        /** Ключ — editor input, значение — подменённый результат; результат сравниваем только по идентичности. */
        private static final Map<Object, Object> NORMALIZED =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

        static void install(BundleContext context)
        {
            System.getProperties().put(PROP_NORMALIZE,
                (java.util.function.BiConsumer<Object, Object>) CompareSideOrderWeaving::normalize);
            System.getProperties().put(PROP_IS_NORMALIZED,
                (java.util.function.Predicate<Object>) CompareSideOrderWeaving::isNormalized);
            context.registerService(WeavingHook.class, new CompareSideOrderWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = transform(woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put(PROP_PATCH, bytes != null ? "run" : "no-run"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.getProperties().put(PROP_PATCH, "error " + failure); //$NON-NLS-1$
            }
        }

        /** Вызов после {@code fInput = prepareInput(...)}, до {@code return} и до создания UI. */
        private static byte[] transform(byte[] classfileBuffer)
        {
            ClassReader reader = new ClassReader(classfileBuffer);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"run".equals(name) || !RUN_DESC.equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", //$NON-NLS-1$
                                    "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitLdcInsn(PROP_NORMALIZE);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiConsumer"); //$NON-NLS-1$
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, TARGET.replace('.', '/'), "fInput", //$NON-NLS-1$
                                    "Ljava/lang/Object;"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", //$NON-NLS-1$
                                    "accept", "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
                                touched[0]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return touched[0] == 1 ? writer.toByteArray() : null;
        }

        /** Видимость факта ранней перестановки для основного бандла (подписи «основной/предыдущий»). */
        private static boolean isNormalized(Object editorInput)
        {
            if (editorInput == null)
                return false;
            synchronized (NORMALIZED)
            {
                return NORMALIZED.get(editorInput) != null;
            }
        }

        private static void normalize(Object editorInput, Object result)
        {
            if (editorInput == null || result == null)
                return;
            String name = editorInput.getClass().getName();
            if (!name.contains(FILE_REVISION) && !name.endsWith(LOCAL_HISTORY_SUFFIX))
                return;
            synchronized (NORMALIZED)
            {
                /* DiffNode.equals() структурная — WeakHashMap по result ложно считала повтор
                   тем же результатом и молча пропускала второе открытие. */
                if (NORMALIZED.get(editorInput) == result)
                    return;
                NORMALIZED.put(editorInput, result);
            }
            try
            {
                Object config = invoke(editorInput, "getCompareConfiguration"); //$NON-NLS-1$
                String leftLabel = config == null ? null : string(invoke(config, "getLeftLabel", (Object) null)); //$NON-NLS-1$
                String rightLabel = config == null ? null : string(invoke(config, "getRightLabel", (Object) null)); //$NON-NLS-1$
                /* В истории EGit слева выбранный коммит, справа предыдущий — тоже переставляем. */
                boolean twoCommit = isTwoCommit(editorInput, leftLabel, rightLabel);
                boolean wasLeftEditable = config == null ? false : bool(invoke(config, "isLeftEditable")); //$NON-NLS-1$
                boolean wasRightEditable = config == null ? false : bool(invoke(config, "isRightEditable")); //$NON-NLS-1$
                swapNode(result);
                /* Для пары коммитов левая сторона после подмены — предыдущая, правая — основная. */
                String newLeftLabel = twoCommit ? appendOnce(rightLabel, SUFFIX_PREVIOUS) : rightLabel;
                String newRightLabel = twoCommit ? appendOnce(leftLabel, SUFFIX_MAIN) : leftLabel;
                if (config != null)
                {
                    invoke(config, "setLeftLabel", newLeftLabel); //$NON-NLS-1$
                    invoke(config, "setRightLabel", newRightLabel); //$NON-NLS-1$
                    invoke(config, "setLeftEditable", wasRightEditable); //$NON-NLS-1$
                    invoke(config, "setRightEditable", wasLeftEditable); //$NON-NLS-1$
                }
                tryInvoke(result, "fireChange"); //$NON-NLS-1$
            }
            catch (Throwable ignored)
            {
                // Подмена не должна ломать открытие сравнения.
            }
        }

        /** Признак пары «выбранный коммит ↔ предыдущий» (не Local/Index и не GitCompareEditorInput). */
        private static boolean isTwoCommit(Object editorInput, String leftLabel, String rightLabel)
        {
            if (!editorInput.getClass().getName().contains(FILE_REVISION))
                return false;
            Object leftRev = tryInvokeResult(editorInput, "getLeftRevision"); //$NON-NLS-1$
            Object rightRev = tryInvokeResult(editorInput, "getRightRevision"); //$NON-NLS-1$
            if (leftRev == null && rightRev == null)
                return false;
            if (isLocalOrIndexLabel(leftLabel) || isLocalOrIndexLabel(rightLabel))
                return false;
            if (leftRev != null && rightRev != null)
                return true;
            String present = leftRev != null ? leftLabel : rightLabel;
            String absent = leftRev != null ? rightLabel : leftLabel;
            return present != null && !present.isBlank() && (absent == null || absent.isBlank());
        }

        private static boolean isLocalOrIndexLabel(String label)
        {
            if (label == null || label.isBlank())
                return false;
            return label.startsWith("Локальный") || label.startsWith("Local:") //$NON-NLS-1$ //$NON-NLS-2$
                || label.startsWith("Index:") || label.startsWith("Индекс:"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static Object tryInvokeResult(Object target, String method)
        {
            try
            {
                return invoke(target, method);
            }
            catch (Throwable failure)
            {
                return null;
            }
        }

        private static void swapNode(Object node) throws Exception
        {
            if (findMethod(node.getClass(), "setLeft", 1) == null //$NON-NLS-1$
                || findMethod(node.getClass(), "setRight", 1) == null) //$NON-NLS-1$
                return;
            Object left = invoke(node, "getLeft"); //$NON-NLS-1$
            Object right = invoke(node, "getRight"); //$NON-NLS-1$
            invoke(node, "setLeft", right); //$NON-NLS-1$
            invoke(node, "setRight", left); //$NON-NLS-1$
            Object children = invoke(node, "getChildren"); //$NON-NLS-1$
            if (children instanceof Object[] array)
                for (Object child : array)
                    if (child != null)
                        swapNode(child);
        }

        private static Object invoke(Object target, String method, Object... args) throws Exception
        {
            java.lang.reflect.Method found = findMethod(target.getClass(), method, args.length);
            if (found == null)
                throw new NoSuchMethodException(target.getClass().getName() + "." + method); //$NON-NLS-1$
            found.setAccessible(true);
            return found.invoke(target, args);
        }

        private static void tryInvoke(Object target, String method)
        {
            try
            {
                invoke(target, method);
            }
            catch (Throwable ignored)
            {
                // fireChange — не у всех реализаций ICompareInput.
            }
        }

        private static java.lang.reflect.Method findMethod(Class<?> type, String name, int argc)
        {
            for (Class<?> current = type; current != null; current = current.getSuperclass())
                for (java.lang.reflect.Method method : current.getDeclaredMethods())
                    if (method.getName().equals(name) && method.getParameterCount() == argc)
                        return method;
            return null;
        }

        private static String appendOnce(String label, String suffix)
        {
            if (label == null)
                return null;
            return label.endsWith(suffix) ? label : label + suffix;
        }

        private static String string(Object value)
        {
            return value instanceof String s ? s : null;
        }

        private static boolean bool(Object value)
        {
            return value instanceof Boolean b ? b : false;
        }

    }

    /**
     * Номера точек в командах и обратном поиске: debug.core 18.0.0.v202605050943,
     * 19.0.1.v202607090722.
     * Маркеры остаются в координатах редактора. Подмена IBslLineBreakpoint действует
     * только на время формирования команды; условия и остальные свойства делегируются оригиналу.
     */
    private static final class DebugBreakpointsWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.internal.debug.core.model.RuntimeDebugClientTarget";
        private static final String PREFIX = "com/_1c/g5/v8/dt/debug/core/model/breakpoints/";
        private static final String BREAKPOINT = PREFIX + "IBslBreakpoint";
        private static final String LINE = PREFIX + "IBslLineBreakpoint";
        private static final String OUT = "tormozit.debug.breakpoints.outgoing";
        private static final String LOOKUP = "tormozit.debug.breakpoints.lookup";

        static void install(BundleContext context)
        {
            BiFunction<Object, Object, Object> identity = (target, breakpoint) -> breakpoint;
            System.getProperties().put(OUT, identity);
            System.getProperties().put(LOOKUP, identity);
            context.registerService(WeavingHook.class, new DebugBreakpointsWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (!TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = transform(woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(OUT + ".status", bytes != null ? "woven" : "bytecode differs");
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(OUT + ".status", failure.toString());
            }
        }

        static byte[] transform(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] patched = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean outgoing = "getModulesBreakpoints".equals(name)
                        && "()Ljava/util/Map;".equals(descriptor);
                    boolean lookup = "getLineBreakpoint".equals(name)
                        && ("(Lcom/_1c/g5/v8/dt/debug/core/model/BslModuleReference;I)L" + LINE + ";").equals(descriptor);
                    if (!outgoing && !lookup)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private int loaded = -1;

                        @Override
                        public void visitVarInsn(int opcode, int variable)
                        {
                            loaded = opcode == Opcodes.ALOAD ? variable : -1;
                            super.visitVarInsn(opcode, variable);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean face)
                        {
                            if (outgoing && opcode == Opcodes.INVOKEINTERFACE && BREAKPOINT.equals(owner)
                                && "isEnabled".equals(method) && "()Z".equals(desc) && loaded > 0)
                            {
                                wrap(OUT, BREAKPOINT);
                                // Снимок номера один для проверки включённости и конструктора команды.
                                // В исходном байткоде здесь ALOAD локального IBslBreakpoint (слот 3).
                                mv.visitInsn(Opcodes.DUP);
                                mv.visitVarInsn(Opcodes.ASTORE, loaded);
                                patched[0]++;
                            }
                            else if (lookup && opcode == Opcodes.INVOKEINTERFACE && LINE.equals(owner)
                                && "getLineNumber".equals(method) && "()I".equals(desc))
                            {
                                wrap(LOOKUP, LINE);
                                patched[1]++;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, face);
                        }

                        /** Стек …, breakpoint → …, callback.apply(this, breakpoint). */
                        private void wrap(String key, String type)
                        {
                            EarlyWeaving.emitGetProperty(mv, key, "java/util/function/BiFunction");
                            mv.visitInsn(Opcodes.SWAP);
                            mv.visitVarInsn(Opcodes.ALOAD, 0);
                            mv.visitInsn(Opcodes.SWAP);
                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                            mv.visitTypeInsn(Opcodes.CHECKCAST, type);
                        }
                    };
                }
            }, 0);
            return patched[0] == 1 && patched[1] == 1 ? writer.toByteArray() : null;
        }
    }

    /**
     * Дата создания маркера переносится со старой проблемы (функции основного бандла).
     * <ul>
     * <li>bm.xtext 17.0.600.v202605050943 (и 18.0.0.v202610211527) {@code BmAwareResourceValidatorListener.onComplete}:
     * перед {@code IMarkerManager.setMarkers} — {@link #CALLBACK}(ресурс, маркеры).</li>
     * <li>form.check 1.0.1000.v202605050943 (и 1.0.1001.v202610211527) {@code BaseQlDelegatingCheck}: хаб запросов
     * СКД и динамических списков отбрасывает положение ошибки; перед {@code getMessage} ошибки разбора и проверки —
     * {@link #QUERY}(ресурс запроса, ошибка).</li>
     * <li>check 6.0.100.v202605050943 (и 6.0.102.v202610211527) {@code CheckExecutor}: вход {@code validateModel} —
     * {@link #RESET}(объект), выход {@code createMarker} — {@link #MARKER}(маркер).</li>
     * <li>validation 11.0.100.v202605050943 (и 12.0.0.v202610211527) {@code MarkerManagerV2}: вход
     * {@code setMarkers(IProject, MarkerUpdateBatch)} — {@link #BATCH}(проект, пакет).</li>
     * </ul>
     */
    private static final class MarkerCreationDateWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.markerCreatedAt.carry"; //$NON-NLS-1$
        static final String QUERY = "tormozit.markerCreatedAt.query"; //$NON-NLS-1$
        static final String RESET = "tormozit.markerCreatedAt.reset"; //$NON-NLS-1$
        static final String MARKER = "tormozit.markerCreatedAt.marker"; //$NON-NLS-1$
        static final String BATCH = "tormozit.markerCreatedAt.batch"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bm.xtext.validation.BmAwareResourceValidatorListener"; //$NON-NLS-1$
        private static final String HUB = "com.e1c.g5.v8.dt.internal.form.check.ql.BaseQlDelegatingCheck"; //$NON-NLS-1$
        private static final String EXECUTOR = "com.e1c.g5.v8.dt.internal.check.CheckExecutor"; //$NON-NLS-1$
        private static final String MANAGER_V2 = "com._1c.g5.v8.dt.internal.validation.marker.MarkerManagerV2"; //$NON-NLS-1$
        private static final String MANAGER = "com/_1c/g5/v8/dt/validation/marker/IMarkerManager"; //$NON-NLS-1$
        private static final String SET_MARKERS = "(Lorg/eclipse/core/resources/IProject;Ljava/lang/Object;" //$NON-NLS-1$
            + "[Lcom/_1c/g5/v8/dt/validation/marker/Marker;)V"; //$NON-NLS-1$
        private static final String BI_CONSUMER = "java/util/function/BiConsumer"; //$NON-NLS-1$
        private static final String CONSUMER = "java/util/function/Consumer"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (java.util.function.BiConsumer<Object, Object>) (resource, markers) -> {});
            System.getProperties().put(QUERY, (java.util.function.BiConsumer<Object, Object>) (resource, problem) -> {});
            System.getProperties().put(RESET, (Consumer<Object>) object -> {});
            System.getProperties().put(MARKER, (Consumer<Object>) marker -> {});
            System.getProperties().put(BATCH, (java.util.function.BiConsumer<Object, Object>) (project, batch) -> {});
            context.registerService(WeavingHook.class, new MarkerCreationDateWeaving(), null);
        }

        /** Стек {@code …, x} → {@code callback.accept(x)} → {@code …, x}. */
        private static void emitAcceptTop(MethodVisitor mv, String callback)
        {
            mv.visitInsn(Opcodes.DUP);
            EarlyWeaving.emitGetProperty(mv, callback, CONSUMER);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, CONSUMER, "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Стек {@code …, x} → {@code callback.accept(local, x)} → {@code …, x}. */
        private static void emitAcceptLocalAndTop(MethodVisitor mv, String callback, int local)
        {
            mv.visitInsn(Opcodes.DUP);
            EarlyWeaving.emitGetProperty(mv, callback, BI_CONSUMER);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitVarInsn(Opcodes.ALOAD, local);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, BI_CONSUMER, "accept", //$NON-NLS-1$
                "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
        }

        /** Правка одного класса; {@code expected} — сколько вставок даёт известная форма класса. */
        private static void patch(WovenClass woven, String status, int expected,
            java.util.function.BiFunction<int[], MethodVisitor, java.util.function.Function<Object[], MethodVisitor>> factory)
        {
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if ((access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        MethodVisitor patching = factory.apply(patched, mv).apply(new Object[] { name, descriptor });
                        return patching != null ? patching : mv;
                    }
                }, 0);
                boolean ok = patched[0] == expected;
                if (ok)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, MarkerCreationDateWeaving.class);
                System.setProperty(status, ok ? "woven " + patched[0] : "skipped: " + patched[0] + " of " + expected); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, MarkerCreationDateWeaving.class, failure);
                System.setProperty(status, "weave failed: " + failure); //$NON-NLS-1$
            }
        }

        private static void weaveHub(WovenClass woven)
        {
            patch(woven, QUERY + ".status", 3, (patched, mv) -> signature -> { //$NON-NLS-1$
                String name = (String)signature[0];
                String descriptor = (String)signature[1];
                // Номер параметра-ресурса: addResourceDiagnostics(acceptor, resource, feature), checkResourceValidator(resource, …).
                int resource;
                if ("addResourceDiagnostics".equals(name) && descriptor.startsWith( //$NON-NLS-1$
                    "(Lcom/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor;Lorg/eclipse/emf/ecore/resource/Resource;")) //$NON-NLS-1$
                    resource = 2;
                else if ("checkResourceValidator".equals(name) //$NON-NLS-1$
                    && descriptor.startsWith("(Lorg/eclipse/xtext/resource/XtextResource;")) //$NON-NLS-1$
                    resource = 1;
                else
                    return null;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean isInterface)
                    {
                        if (opcode == Opcodes.INVOKEINTERFACE && "getMessage".equals(called) //$NON-NLS-1$
                            && ("org/eclipse/emf/ecore/resource/Resource$Diagnostic".equals(owner) //$NON-NLS-1$
                                || "org/eclipse/xtext/validation/Issue".equals(owner))) //$NON-NLS-1$
                        {
                            emitAcceptLocalAndTop(mv, QUERY, resource);
                            patched[0]++;
                        }
                        super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                    }
                };
            });
        }

        private static void weaveExecutor(WovenClass woven)
        {
            patch(woven, MARKER + ".status", 2, (patched, mv) -> signature -> { //$NON-NLS-1$
                String name = (String)signature[0];
                String descriptor = (String)signature[1];
                if ("validateModel".equals(name) && descriptor.endsWith( //$NON-NLS-1$
                    "Lcom/_1c/g5/v8/dt/validation/marker/MarkerUpdateBatch;Lorg/eclipse/core/runtime/IProgressMonitor;)V")) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            mv.visitVarInsn(Opcodes.ALOAD, 1);
                            emitAcceptTop(mv, RESET);
                            mv.visitInsn(Opcodes.POP);
                            patched[0]++;
                        }
                    };
                if ("createMarker".equals(name) && descriptor.endsWith(")Lcom/_1c/g5/v8/dt/validation/marker/Marker;")) //$NON-NLS-1$ //$NON-NLS-2$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private boolean counted;

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                emitAcceptTop(mv, MARKER);
                                if (!counted)
                                    patched[0]++;
                                counted = true;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                return null;
            });
        }

        private static void weaveManager(WovenClass woven)
        {
            patch(woven, BATCH + ".status", 1, (patched, mv) -> signature -> { //$NON-NLS-1$
                if (!"setMarkers".equals(signature[0]) //$NON-NLS-1$
                    || !"(Lorg/eclipse/core/resources/IProject;Lcom/_1c/g5/v8/dt/validation/marker/MarkerUpdateBatch;)V" //$NON-NLS-1$
                        .equals(signature[1]))
                    return null;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitCode()
                    {
                        super.visitCode();
                        mv.visitVarInsn(Opcodes.ALOAD, 2);
                        emitAcceptLocalAndTop(mv, BATCH, 1);
                        mv.visitInsn(Opcodes.POP);
                        patched[0]++;
                    }
                };
            });
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String className = woven.getClassName();
            if (HUB.equals(className))
            {
                weaveHub(woven);
                return;
            }
            if (EXECUTOR.equals(className))
            {
                weaveExecutor(woven);
                return;
            }
            if (MANAGER_V2.equals(className))
            {
                weaveManager(woven);
                return;
            }
            if (!TARGET.equals(className))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0, 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"onComplete".equals(name) //$NON-NLS-1$
                            || !"(Lorg/eclipse/emf/ecore/resource/Resource;Ljava/util/List;)V".equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        patched[0]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            /** Стек {@code …, markers} → {@code callback.accept(resource, markers)} → {@code …, markers}; без ветвлений. */
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String desc,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEINTERFACE && MANAGER.equals(owner)
                                    && "setMarkers".equals(called) && SET_MARKERS.equals(desc)) //$NON-NLS-1$
                                {
                                    mv.visitInsn(Opcodes.DUP);
                                    EarlyWeaving.emitGetProperty(mv, CALLBACK, BI_CONSUMER);
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitVarInsn(Opcodes.ALOAD, 1);
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, BI_CONSUMER, "accept", //$NON-NLS-1$
                                        "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                    patched[1]++;
                                }
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                            }
                        };
                    }
                }, 0);
                // Публикуем только правку известной формы класса.
                boolean ok = patched[0] == 1 && patched[1] == 1;
                if (ok)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", ok //$NON-NLS-1$
                    ? "woven" : "skipped: method=" + patched[0] + " calls=" + patched[1]); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    /**
     * Обход бага EDT (check 6.0.100.v202605050943, 6.0.102.v202610211527): {@code ModelCheckObjectContext.setFullRebuild(true)}
     * выбрасывает контексты контейнеров, а {@code mergeUpdates} ещё и проверки объекта; в отбор полного пересчёта они
     * не попадают. Так при записи формы полный пересчёт {@code form-legacy-emf-check} вытесняет {@code form-ql-hub}
     * запроса динамического списка (#870). На входе {@code setFullRebuild(true)} у ещё не полного контекста его
     * проверки и проверки контейнеров запоминаются, на входе {@code ModelCheckDerivedDataComputer.doFullRebuild}
     * добавляются в непустой отбор. Пустой отбор — «все проверки», его не трогаем; сразу в отбор класть нельзя:
     * последующее слияние с пустым отбором сузило бы «все проверки».
     */
    private static final class FullRebuildContainmentChecksWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.checkFullRebuild.containment"; //$NON-NLS-1$
        private static final String STASH_CALLBACK = CALLBACK + ".stash"; //$NON-NLS-1$
        private static final String COMPUTER = "com.e1c.g5.v8.dt.internal.check.derived.ModelCheckDerivedDataComputer"; //$NON-NLS-1$
        private static final String CONTEXT = "com.e1c.g5.v8.dt.internal.check.context.ModelCheckObjectContext"; //$NON-NLS-1$
        private static final String DESCRIPTOR = "(Lcom/e1c/g5/v8/dt/internal/check/context/ModelCheckObjectContext;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/bm/integration/IBmModel;Lcom/_1c/g5/v8/bm/core/IBmTransaction;" //$NON-NLS-1$
            + "Lorg/eclipse/core/runtime/IProgressMonitor;)V"; //$NON-NLS-1$
        private static final String CONSUMER = "java/util/function/Consumer"; //$NON-NLS-1$
        private static final String BI_CONSUMER = "java/util/function/BiConsumer"; //$NON-NLS-1$
        /**
         * {@code {объект, сегмент}} → проверки, выброшенные переходом в полный пересчёт. Ключ — не сам контекст:
         * EDT сохраняет и заново загружает контексты очереди, полный пересчёт получает другой экземпляр.
         */
        private static final Map<Object, java.util.Set<Object>> STASH =
            java.util.Collections.synchronizedMap(new java.util.HashMap<>());

        private static Object key(Object context) throws ReflectiveOperationException
        {
            return List.of(String.valueOf(call(context, "getObjectId")), String.valueOf(call(context, "getSegmentId"))); //$NON-NLS-1$ //$NON-NLS-2$
        }

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (Consumer<Object>) FullRebuildContainmentChecksWeaving::widen);
            System.getProperties().put(STASH_CALLBACK,
                (java.util.function.BiConsumer<Object, Object>) FullRebuildContainmentChecksWeaving::stash);
            context.registerService(WeavingHook.class, new FullRebuildContainmentChecksWeaving(), null);
        }

        private static Object call(Object target, String method) throws ReflectiveOperationException
        {
            return target.getClass().getMethod(method).invoke(target);
        }

        /** Вход {@code setFullRebuild(full)}: проверки ещё не полного контекста — до их сброса. */
        private static void stash(Object context, Object full)
        {
            try
            {
                if (!Boolean.TRUE.equals(full) || Boolean.TRUE.equals(call(context, "isFullRebuild"))) //$NON-NLS-1$
                    return;
                java.util.Set<Object> checks = new java.util.HashSet<>();
                if (call(context, "getCheckIds") instanceof Collection<?> own) //$NON-NLS-1$
                    checks.addAll(own);
                if (call(context, "getContainmentContexts") instanceof Collection<?> list) //$NON-NLS-1$
                    for (Object containment : list)
                        if (call(containment, "getCheckIds") instanceof Collection<?> ids) //$NON-NLS-1$
                            checks.addAll(ids);
                if (!checks.isEmpty())
                    STASH.computeIfAbsent(key(context), key -> java.util.Collections.synchronizedSet(new java.util.HashSet<>()))
                        .addAll(checks);
            }
            catch (Throwable error)
            {
                // Отказ обхода не должен ломать штатный пересчёт.
            }
        }

        /** Вход {@code doFullRebuild(context, …)}: запомненное — в непустой отбор. */
        @SuppressWarnings("unchecked")
        private static void widen(Object context)
        {
            try
            {
                java.util.Set<Object> stashed = STASH.remove(key(context));
                if (!(call(context, "getFullRebuildCheckIdFilter") instanceof Collection<?> ids) || ids.isEmpty()) //$NON-NLS-1$
                    return;
                if (stashed != null)
                    synchronized (stashed)
                    {
                        ((Collection<Object>) ids).addAll(stashed);
                    }
            }
            catch (Throwable error)
            {
                // Отказ обхода не должен ломать штатный пересчёт.
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            boolean computer = COMPUTER.equals(woven.getClassName());
            if (woven.getState() != WovenClass.TRANSFORMING || !computer && !CONTEXT.equals(woven.getClassName()))
                return;
            String status = CALLBACK + ".status." + (computer ? "computer" : "context"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        boolean target = computer
                            ? "doFullRebuild".equals(name) && DESCRIPTOR.equals(descriptor) //$NON-NLS-1$
                            : "setFullRebuild".equals(name) && "(Z)V".equals(descriptor); //$NON-NLS-1$ //$NON-NLS-2$
                        if (!target || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        patched[0]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            /** {@code widen(context)} / {@code stash(this, Boolean.valueOf(full))} — без ветвлений. */
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                if (computer)
                                {
                                    EarlyWeaving.emitGetProperty(mv, CALLBACK, CONSUMER);
                                    mv.visitVarInsn(Opcodes.ALOAD, 1);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, CONSUMER, "accept", //$NON-NLS-1$
                                        "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                    return;
                                }
                                EarlyWeaving.emitGetProperty(mv, STASH_CALLBACK, BI_CONSUMER);
                                mv.visitVarInsn(Opcodes.ALOAD, 0);
                                mv.visitVarInsn(Opcodes.ILOAD, 1);
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, BI_CONSUMER, "accept", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(status, patched[0] == 1 ? "woven" : "skipped: " + patched[0]); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(status, "weave failed: " + failure); //$NON-NLS-1$
            }
        }
    }

    @Override
    public void stop(BundleContext context)
    {
        System.getProperties().put(CheckRecomputeNotifications.CALLBACK, (Consumer<Object[]>) event -> {});
        System.getProperties().put(CheckRecomputeNotifications.CALLBACK + ".full", //$NON-NLS-1$
            (java.util.function.Predicate<Object[]>) event -> false);
        System.getProperties().put(DerivedProgressWeaving.CALLBACK,
            (BiFunction<Object, String, String>) (manager, title) -> title);
        System.getProperties().put(CheckDurations.CALLBACK + ".begin", (Consumer<Object>) check -> {}); //$NON-NLS-1$
        System.getProperties().put(CheckDurations.CALLBACK + ".end", (Consumer<Object>) check -> {}); //$NON-NLS-1$
        System.getProperties().put(CheckDurations.CALLBACK + ".monitor", //$NON-NLS-1$
            (BiFunction<Object, Object, Object>) (check, monitor) -> monitor);
        System.getProperties().put(QlHubOpenModulesWeaving.CALLBACK,
            (java.util.function.BiPredicate<Object, Object>) (object, parameters) -> false);
        System.getProperties().put(QlHubOpenModulesWeaving.PREPARE_SCHEMA, (Consumer<Object[]>) args -> {});
        System.getProperties().put(QlHubOpenModulesWeaving.FILTER_ISSUES,
            (BiFunction<Object, Object, Object>) (resource, issues) -> issues);
        System.getProperties().put(QueryLiteralTypeWeaving.CALLBACK, (Predicate<Object>) literal -> false);
        System.getProperties().put(SuppressionRangesWeaving.CALLBACK,
            (BiFunction<Object, Object, Object>) (module, ranges) -> ranges);
        System.getProperties().put(LocationCellTextWeaving.CALLBACK,
            (BiFunction<Object, Object, Object>) (marker, text) -> text);
    }

    /** Перехватывает текстовый отбор до загрузки индекса и панели проблем. */
    private static final class ProblemSearchWeaving implements WeavingHook
    {
        private static final String QUERY = "com._1c.g5.v8.dt.internal.validation.marker.QueryBuilder"; //$NON-NLS-1$
        private static final String VIEW =
            "com._1c.g5.v8.dt.internal.ui.validation.lazytree.LazyProblemView"; //$NON-NLS-1$
        private static final String FILTER = "com/_1c/g5/v8/dt/validation/marker/MarkerFilter"; //$NON-NLS-1$
        private static final String QUERY_CALLBACK = "tormozit.problemView.searchQuery"; //$NON-NLS-1$
        private static final String PATTERN_CALLBACK = "tormozit.problemView.searchPattern"; //$NON-NLS-1$
        private static final String STATUS = QUERY_CALLBACK + ".status."; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(QUERY_CALLBACK, (BiFunction<Object, Object, Object>) (pattern, lookup) -> null);
            System.getProperties().put(PATTERN_CALLBACK, Function.<String>identity());
            context.registerService(WeavingHook.class, new ProblemSearchWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String name = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING || !(QUERY.equals(name) || VIEW.equals(name)))
                return;
            try
            {
                byte[] result = transform(woven.getBytes(), QUERY.equals(name));
                if (result != null)
                    woven.setBytes(result);
                System.getProperties().setProperty(STATUS + name, result == null ? "method missing" : "applied");
            }
            catch (RuntimeException | LinkageError failure)
            {
                System.getProperties().setProperty(STATUS + name, failure.toString());
            }
        }

        private static byte[] transform(byte[] original, boolean queryBuilder)
        {
            ClassReader reader = new ClassReader(original);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] sites = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (queryBuilder && "createSearchPatternQuery".equals(name) //$NON-NLS-1$
                        && "(Ljava/lang/String;)Lorg/apache/lucene/search/Query;".equals(descriptor)) //$NON-NLS-1$
                    {
                        sites[0]++;
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                Label stock = new Label();
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitJumpInsn(Opcodes.IFNULL, stock);
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitLdcInsn("\u0001"); //$NON-NLS-1$
                                visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "startsWith", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/String;)Z", false); //$NON-NLS-1$
                                visitJumpInsn(Opcodes.IFEQ, stock);
                                callback(this, QUERY_CALLBACK, "java/util/function/BiFunction"); //$NON-NLS-1$
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/invoke/MethodHandles", "lookup", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/lang/invoke/MethodHandles$Lookup;", false); //$NON-NLS-1$
                                visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                Label fallback = new Label();
                                visitInsn(Opcodes.DUP);
                                visitJumpInsn(Opcodes.IFNULL, fallback);
                                visitTypeInsn(Opcodes.CHECKCAST, "org/apache/lucene/search/Query"); //$NON-NLS-1$
                                visitInsn(Opcodes.ARETURN);
                                visitLabel(fallback);
                                visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
                                visitInsn(Opcodes.POP);
                                // При недоступном адаптере остаётся исходный запрос без служебной метки.
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitInsn(Opcodes.ICONST_1);
                                visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(I)Ljava/lang/String;", false); //$NON-NLS-1$
                                visitVarInsn(Opcodes.ASTORE, 1);
                                visitLabel(stock);
                                visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }
                        };
                    }
                    if (!queryBuilder && "buildTreeFilter".equals(name) && ("()L" + FILTER + ";").equals(descriptor)) //$NON-NLS-1$
                    {
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && FILTER.equals(owner)
                                    && "setSearchPattern".equals(name) //$NON-NLS-1$
                                    && ("(Ljava/lang/String;)L" + FILTER + ";").equals(descriptor)) //$NON-NLS-1$
                                {
                                    callback(this, PATTERN_CALLBACK, "java/util/function/Function"); //$NON-NLS-1$
                                    visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                    visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
                                    sites[0]++;
                                }
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            }
                        };
                    }
                    return method;
                }
            }, 0);
            return sites[0] == 1 ? writer.toByteArray() : null;
        }

        private static void callback(MethodVisitor method, String key, String type)
        {
            method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            method.visitLdcInsn(key);
            method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            method.visitTypeInsn(Opcodes.CHECKCAST, type);
        }
    }

    /**
     * ui.validation 5.0.300.v202605050943 (и 5.0.302.v202610211527): каждый вызов {@code Marker.getLocation()} в
     * {@code MarkerTreeElementLabelProvider} (ячейка и подсказка колонки «Положение» панели «Проблемы») и
     * {@code LocationField} (копирование, экспорт) проходит через функцию {@link #CALLBACK} основного бандла
     * (маркер, текст) → текст. Сам {@code Marker.getLocation} не трогается: его читают и другие места EDT.
     */
    private static final class LocationCellTextWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.problemView.locationText"; //$NON-NLS-1$
        private static final Set<String> TARGETS = Set.of(
            "com._1c.g5.v8.dt.internal.ui.validation.LocationField", //$NON-NLS-1$
            "com._1c.g5.v8.dt.internal.ui.validation.MarkerTreeElementLabelProvider"); //$NON-NLS-1$
        private static final String MARKER = "com/_1c/g5/v8/dt/validation/marker/Marker"; //$NON-NLS-1$
        private static final String FUNCTION = "java/util/function/BiFunction"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (BiFunction<Object, Object, Object>) (marker, text) -> text);
            context.registerService(WeavingHook.class, new LocationCellTextWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGETS.contains(woven.getClassName()))
                return;
            String status = CALLBACK + ".status." + woven.getClassName(); //$NON-NLS-1$
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            /**
                             * {@code marker.getLocation()} → {@code (String) callback.apply(marker, marker.getLocation())}.
                             * Стек до и после — как у исходного вызова; ветвлений нет, кадры не меняются.
                             */
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String methodName,
                                String methodDescriptor, boolean isInterface)
                            {
                                if (opcode != Opcodes.INVOKEVIRTUAL || !MARKER.equals(owner)
                                    || !"getLocation".equals(methodName) //$NON-NLS-1$
                                    || !"()Ljava/lang/String;".equals(methodDescriptor)) //$NON-NLS-1$
                                {
                                    super.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                                    return;
                                }
                                // [m] → [m, m] → [m, loc] → [m, loc, fn] → [fn, m, loc, fn] → [fn, m, loc]
                                mv.visitInsn(Opcodes.DUP);
                                mv.visitMethodInsn(opcode, owner, methodName, methodDescriptor, isInterface);
                                EarlyWeaving.emitGetProperty(mv, CALLBACK, FUNCTION);
                                mv.visitInsn(Opcodes.DUP_X2);
                                mv.visitInsn(Opcodes.POP);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FUNCTION, "apply", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
                                patched[0]++;
                            }
                        };
                    }
                }, 0);
                if (patched[0] > 0)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(status, patched[0] > 0 ? "woven calls=" + patched[0] : "skipped: no calls"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(status, "weave failed: " + failure); //$NON-NLS-1$
            }
        }
    }

    /**
     * bsl 28.0.1.v202605050943 (и 28.1.0.v202610211527) {@code BslSuppressionProvider.computeSuppressionRanges}:
     * результат проходит через функцию {@link #CALLBACK} основного бандла. Штатный расчёт растягивает
     * {@code //@skip-check} на оператор, только если комментарий попал в его узел; перед оператором с
     * ключевым словом ({@code Возврат}) не попадает, и многострочный литерал не подавляется ни одной проверкой.
     */
    private static final class SuppressionRangesWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.bslSuppression.ranges"; //$NON-NLS-1$
        private static final String ISSUE_NODE_CALLBACK = "tormozit.bslSuppression.issueNode"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.validation.BslSuppressionProvider"; //$NON-NLS-1$
        private static final String ACCEPTOR = "com.e1c.g5.v8.dt.internal.check.CheckResultAcceptor"; //$NON-NLS-1$
        private static final String DESCRIPTOR = "(Lcom/_1c/g5/v8/dt/bsl/model/Module;)Ljava/util/Map;"; //$NON-NLS-1$
        private static final String FUNCTION = "java/util/function/BiFunction"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (BiFunction<Object, Object, Object>) (module, ranges) -> ranges);
            System.getProperties().put(ISSUE_NODE_CALLBACK, (BiFunction<Object, Object, Object>) (node, issue) -> node);
            context.registerService(WeavingHook.class, new SuppressionRangesWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            if (ACCEPTOR.equals(woven.getClassName()))
            {
                weaveIssueNode(woven);
                return;
            }
            if (!TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0, 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"computeSuppressionRanges".equals(name) || !DESCRIPTOR.equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        patched[0]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            /** {@code return (Map) callback.apply(module, ranges);} — без ветвлений и кадров. */
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    EarlyWeaving.emitGetProperty(mv, CALLBACK, FUNCTION);
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitVarInsn(Opcodes.ALOAD, 1);
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FUNCTION, "apply", //$NON-NLS-1$
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                    mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Map"); //$NON-NLS-1$
                                    patched[1]++;
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                // Публикуем только правку известной формы класса.
                boolean ok = patched[0] == 1 && patched[1] >= 1;
                if (ok)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", ok //$NON-NLS-1$
                    ? "woven returns=" + patched[1] : "skipped: method=" + patched[0] + " returns=" + patched[1]); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /**
         * check 6.0.100.v202605050943–6.0.102.v202610211527: проверка подавления берёт первый
         * узел из addIssue. У замечания с точной позицией подставляем узел причины замечания.
         */
        private static void weaveIssueNode(WovenClass woven)
        {
            String status = ISSUE_NODE_CALLBACK + ".status"; //$NON-NLS-1$
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] nodeCalls = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"addIssue".equals(name) //$NON-NLS-1$
                            || !"(Ljava/lang/Object;Lcom/e1c/g5/v8/dt/check/Issue;)V".equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                if (opcode != Opcodes.INVOKESTATIC
                                    || !"org/eclipse/xtext/nodemodel/util/NodeModelUtils".equals(owner) //$NON-NLS-1$
                                    || !"getNode".equals(name) //$NON-NLS-1$
                                    || !"(Lorg/eclipse/emf/ecore/EObject;)Lorg/eclipse/xtext/nodemodel/ICompositeNode;" //$NON-NLS-1$
                                        .equals(descriptor)
                                    || ++nodeCalls[0] != 1)
                                    return;
                                EarlyWeaving.emitGetProperty(mv, ISSUE_NODE_CALLBACK, FUNCTION);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitVarInsn(Opcodes.ALOAD, 2);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FUNCTION, "apply", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/xtext/nodemodel/ICompositeNode"); //$NON-NLS-1$
                            }
                        };
                    }
                }, 0);
                boolean ok = nodeCalls[0] == 2;
                if (ok)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, SuppressionRangesWeaving.class);
                System.setProperty(status, ok ? "woven" : "skipped: getNode calls=" + nodeCalls[0]); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, SuppressionRangesWeaving.class, failure);
                System.setProperty(status, "weave failed: " + failure); //$NON-NLS-1$
            }
        }
    }

    /**
     * bsl.check 4.0.300.v202605050943 (и 4.0.302.v202610211527) {@code BslQlDelegatingCheck}
     * ({@code bsl-ql-hub}): параметр «Только в редакторах», как у тяжёлых проверок Комфорта (#870).
     * {@code configureCheck} получает параметр {@code onlyOpenModules} (по умолчанию включён), {@code check}
     * пропускает литерал, если функция {@link #CALLBACK} основного бандла вернула {@code true}.
     */
    private static final class QlHubOpenModulesWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.qlHub.skip"; //$NON-NLS-1$
        static final String PREPARE_SCHEMA = "tormozit.qlHub.prepareSchema"; //$NON-NLS-1$
        static final String FILTER_ISSUES = "tormozit.qlHub.filterIssues"; //$NON-NLS-1$
        private static final String TARGET = "com.e1c.g5.v8.dt.internal.bsl.check.BslQlDelegatingCheck"; //$NON-NLS-1$
        private static final String PARAMETER = "onlyOpenModules"; //$NON-NLS-1$
        private static final String TITLE = "Только в редакторах";
        private static final String BUILDER = "com/e1c/g5/v8/dt/check/components/BasicCheck$CheckParameterBuilder"; //$NON-NLS-1$
        private static final String PARAMETER_DESCRIPTOR =
            "(Ljava/lang/String;Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;)L" + BUILDER + ";"; //$NON-NLS-1$ //$NON-NLS-2$
        private static final String CHECK_DESCRIPTOR = "(Ljava/lang/Object;" //$NON-NLS-1$
            + "Lcom/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor;" //$NON-NLS-1$
            + "Lcom/e1c/g5/v8/dt/check/ICheckParameters;Lorg/eclipse/core/runtime/IProgressMonitor;)V"; //$NON-NLS-1$
        private static final String SCHEMA_DESCRIPTOR = "(Lcom/_1c/g5/v8/dt/bsl/model/StringLiteral;" //$NON-NLS-1$
            + "Lorg/eclipse/core/runtime/IProgressMonitor;)Lcom/_1c/g5/v8/dt/ql/model/QuerySchema;"; //$NON-NLS-1$
        private static final String VALIDATE_RESOURCE_DESCRIPTOR = "(Lorg/eclipse/emf/ecore/resource/Resource;" //$NON-NLS-1$
            + "Lorg/eclipse/xtext/validation/CheckMode;Lorg/eclipse/xtext/util/CancelIndicator;)Ljava/util/List;"; //$NON-NLS-1$
        private static final String PREDICATE = "java/util/function/BiPredicate"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK,
                (java.util.function.BiPredicate<Object, Object>) (object, parameters) -> false);
            System.getProperties().put(PREPARE_SCHEMA, (Consumer<Object[]>) args -> {});
            System.getProperties().put(FILTER_ISSUES,
                (BiFunction<Object, Object, Object>) (resource, issues) -> issues);
            context.registerService(WeavingHook.class, new QlHubOpenModulesWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0, 0, 0, 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if ("configureCheck".equals(name)) //$NON-NLS-1$
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                private boolean afterParameter;

                                @Override
                                public void visitMethodInsn(int opcode, String owner, String called, String desc,
                                    boolean isInterface)
                                {
                                    super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                    afterParameter = opcode == Opcodes.INVOKEVIRTUAL && "parameter".equals(called) //$NON-NLS-1$
                                        && desc.endsWith(")L" + BUILDER + ";"); //$NON-NLS-1$ //$NON-NLS-2$
                                }

                                /** Последний {@code .parameter(...)} цепочки: его результат отбрасывается. */
                                @Override
                                public void visitInsn(int opcode)
                                {
                                    if (opcode == Opcodes.POP && afterParameter)
                                    {
                                        mv.visitLdcInsn(PARAMETER);
                                        mv.visitLdcInsn(org.objectweb.asm.Type.getType("Ljava/lang/Boolean;")); //$NON-NLS-1$
                                        mv.visitLdcInsn("true"); //$NON-NLS-1$
                                        mv.visitLdcInsn(TITLE);
                                        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BUILDER, "parameter", //$NON-NLS-1$
                                            PARAMETER_DESCRIPTOR, false);
                                        patched[0]++;
                                    }
                                    afterParameter = false;
                                    super.visitInsn(opcode);
                                }
                            };
                        if ("checkResourceValidator".equals(name) //$NON-NLS-1$
                            && descriptor.startsWith("(Lorg/eclipse/xtext/resource/XtextResource;")) //$NON-NLS-1$
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override
                                public void visitMethodInsn(int opcode, String owner, String called, String desc,
                                    boolean isInterface)
                                {
                                    super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                    if (opcode != Opcodes.INVOKEINTERFACE || !"validate".equals(called) //$NON-NLS-1$
                                        || !"org/eclipse/xtext/validation/IResourceValidator".equals(owner) //$NON-NLS-1$
                                        || !VALIDATE_RESOURCE_DESCRIPTOR.equals(desc))
                                        return;
                                    // Список после валидатора заменяется до создания маркеров и записи их якорей.
                                    String function = "java/util/function/BiFunction"; //$NON-NLS-1$
                                    EarlyWeaving.emitGetProperty(mv, FILTER_ISSUES, function);
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitVarInsn(Opcodes.ALOAD, 1);
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, function, "apply", //$NON-NLS-1$
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                    mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/List"); //$NON-NLS-1$
                                    patched[3]++;
                                }
                            };
                        if (!"check".equals(name) || !CHECK_DESCRIPTOR.equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        patched[1]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            private boolean storeSchema;

                            /** {@code if (skip != null && skip.test(object, parameters)) return;} */
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                EarlyWeaving.emitGetProperty(mv, CALLBACK, PREDICATE);
                                mv.visitInsn(Opcodes.DUP);
                                Label missing = new Label();
                                Label original = new Label();
                                mv.visitJumpInsn(Opcodes.IFNULL, missing);
                                mv.visitVarInsn(Opcodes.ALOAD, 1);
                                mv.visitVarInsn(Opcodes.ALOAD, 3);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, PREDICATE, "test", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                                mv.visitJumpInsn(Opcodes.IFEQ, original);
                                mv.visitInsn(Opcodes.RETURN);
                                mv.visitLabel(missing);
                                mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { PREDICATE });
                                mv.visitInsn(Opcodes.POP);
                                mv.visitLabel(original);
                                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String desc,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                storeSchema = opcode == Opcodes.INVOKEVIRTUAL && TARGET.equals(owner.replace('/', '.'))
                                    && "getQuerySchema".equals(called) && SCHEMA_DESCRIPTOR.equals(desc); //$NON-NLS-1$
                            }

                            @Override
                            public void visitVarInsn(int opcode, int varIndex)
                            {
                                super.visitVarInsn(opcode, varIndex);
                                if (storeSchema && opcode == Opcodes.ASTORE)
                                {
                                    // Схема уже получена, штатные диагностики и делегированные проверки ещё не запущены.
                                    EarlyWeaving.emitGetProperty(mv, PREPARE_SCHEMA, "java/util/function/Consumer"); //$NON-NLS-1$
                                    mv.visitInsn(Opcodes.ICONST_3);
                                    mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    int[] locals = { 1, varIndex, 4 }; // Литерал, схема, монитор.
                                    for (int i = 0; i < locals.length; i++)
                                    {
                                        mv.visitInsn(Opcodes.DUP);
                                        mv.visitInsn(Opcodes.ICONST_0 + i);
                                        mv.visitVarInsn(Opcodes.ALOAD, locals[i]);
                                        mv.visitInsn(Opcodes.AASTORE);
                                    }
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", //$NON-NLS-1$
                                        "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
                                    patched[2]++;
                                }
                                storeSchema = false;
                            }
                        };
                    }
                }, 0);
                // Публикуем только полную правку известной формы класса.
                boolean complete = patched[0] == 1 && patched[1] == 1 && patched[2] == 1 && patched[3] == 1;
                if (complete)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", complete ? "woven" //$NON-NLS-1$ //$NON-NLS-2$
                    : "skipped: parameter=" + patched[0] + " check=" + patched[1] + " schema=" + patched[2] //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        + " issues=" + patched[3]); //$NON-NLS-1$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    /** Ограничивает поиск объявленных ВТ запросами перед текущим пакетом, в том числе для вложенной выборки. */
    private static final class QueryTemporaryTableScopeWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.ql.resource.QlDerivedStateComputer"; //$NON-NLS-1$
        private static final String MODEL = "com/_1c/g5/v8/dt/ql/model/"; //$NON-NLS-1$
        private static final String EOBJECT = "org/eclipse/emf/ecore/EObject"; //$NON-NLS-1$
        private static final String PACKAGE_QUERY = "comfort$findPackageQuery"; //$NON-NLS-1$
        private static final String PACKAGE_QUERY_DESC = "(L" + EOBJECT + ";)L" + EOBJECT + ";"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replacements = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"getAllNamesOfTempTables".equals(name) //$NON-NLS-1$
                            || !("(L" + MODEL + "QuerySchemaOperator;)Ljava/util/Collection;").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            private boolean selectQueryLiteral;

                            @Override
                            public void visitLdcInsn(Object value)
                            {
                                selectQueryLiteral = org.objectweb.asm.Type.getObjectType(MODEL + "QuerySchemaSelectQuery") //$NON-NLS-1$
                                    .equals(value);
                                super.visitLdcInsn(value);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String desc,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                if (selectQueryLiteral && opcode == Opcodes.INVOKESTATIC
                                    && "org/eclipse/xtext/EcoreUtil2".equals(owner) && "getContainerOfType".equals(called) //$NON-NLS-1$ //$NON-NLS-2$
                                    && ("(L" + EOBJECT + ";Ljava/lang/Class;)L" + EOBJECT + ";").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                {
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, reader.getClassName(),
                                        PACKAGE_QUERY, PACKAGE_QUERY_DESC, false);
                                    replacements[0]++;
                                }
                                selectQueryLiteral = false;
                            }
                        };
                    }
                }, 0);
                if (replacements[0] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                emitFindPackageQuery(writer);
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        /** Как QlScopeProvider, берём запрос, который непосредственно входит в QuerySchema. */
        private static void emitFindPackageQuery(ClassWriter writer)
        {
            MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                PACKAGE_QUERY, PACKAGE_QUERY_DESC, null, null);
            Label loop = new Label();
            Label ascend = new Label();
            Label original = new Label();
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ASTORE, 1);
            mv.visitLabel(loop);
            mv.visitFrame(Opcodes.F_APPEND, 1, new Object[] { EOBJECT }, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitJumpInsn(Opcodes.IFNULL, original);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, EOBJECT, "eContainer", "()L" + EOBJECT + ";", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitVarInsn(Opcodes.ASTORE, 2);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitTypeInsn(Opcodes.INSTANCEOF, MODEL + "QuerySchema"); //$NON-NLS-1$
            mv.visitJumpInsn(Opcodes.IFEQ, ascend);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitLabel(ascend);
            mv.visitFrame(Opcodes.F_APPEND, 1, new Object[] { EOBJECT }, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitVarInsn(Opcodes.ASTORE, 1);
            mv.visitJumpInsn(Opcodes.GOTO, loop);
            mv.visitLabel(original);
            mv.visitFrame(Opcodes.F_CHOP, 1, null, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /** QueryDcsTypeComputer вызывает этот же детектор через super. */
    private static final class QueryLiteralTypeWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.queryLiteral.skipReplaceFragment"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.stringliteral.contenttypes.QueryTypeComputer"; //$NON-NLS-1$
        private static final String DESCRIPTOR = "(Lcom/_1c/g5/v8/dt/bsl/model/StringLiteral;" //$NON-NLS-1$
            + "Ljava/util/List;Ljava/util/Collection;)Z"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (Predicate<Object>) literal -> false);
            context.registerService(WeavingHook.class, new QueryLiteralTypeWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = { false };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"computeIsValidForSupportedType".equals(name) || !DESCRIPTOR.equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) != 0)
                            return mv;
                        patched[0] = true;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                String predicate = "java/util/function/Predicate"; //$NON-NLS-1$
                                EarlyWeaving.emitGetProperty(mv, CALLBACK, predicate);
                                mv.visitVarInsn(Opcodes.ALOAD, 1);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, predicate, "test", "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                                Label original = new Label();
                                mv.visitJumpInsn(Opcodes.IFEQ, original);
                                mv.visitInsn(Opcodes.ICONST_0);
                                mv.visitInsn(Opcodes.IRETURN);
                                mv.visitLabel(original);
                                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }
                        };
                    }
                }, 0);
                if (patched[0])
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", patched[0] ? "woven" : "skipped: method missing"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    /** Общий резолвер ссылок bsl.comment 6.1.0.v202605050943, не отдельная проверка (#1026). */
    private static final class DocCommentLinkWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart";
        private static final String CALLBACK = "tormozit.docCommentLink.resolve";
        private static final String PROPOSAL_TARGET = "com._1c.g5.v8.dt.bsl.ui.contentassist.BslProposalProvider";
        private static final String PROPOSALS = "tormozit.docCommentLink.proposals";
        private static final String HYPERLINK_TARGET = "com._1c.g5.v8.dt.bsl.ui.editor.BslHyperlinkHelper";
        private static final String DOCUMENTATION_NODE = "tormozit.docCommentLink.documentationNode";

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK,
                (Function<Object[], Object>)args -> args[0]);
            System.setProperty(CALLBACK + ".status", "registered");
            System.getProperties().put(PROPOSALS, (Consumer<Object[]>)args -> {});
            System.setProperty(PROPOSALS + ".status", "registered");
            System.getProperties().put(DOCUMENTATION_NODE, (Function<Object[], Object>)args -> args[0]);
            System.setProperty(DOCUMENTATION_NODE + ".status", "registered");
            context.registerService(WeavingHook.class, new DocCommentLinkWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() == WovenClass.TRANSFORMING && HYPERLINK_TARGET.equals(woven.getClassName()))
            {
                weaveCommentClassification(woven);
                return;
            }
            if (woven.getState() == WovenClass.TRANSFORMING && PROPOSAL_TARGET.equals(woven.getClassName()))
            {
                weaveProposals(woven);
                return;
            }
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"getActualObjectForPart".equals(name)
                            || !("(ILorg/eclipse/xtext/scoping/IScopeProvider;Lorg/eclipse/emf/ecore/EObject;"
                                + "Lcom/_1c/g5/v8/dt/core/platform/IV8ProjectManager;"
                                + "Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;"
                                + ")Lorg/eclipse/emf/ecore/EObject;").equals(descriptor))
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode != Opcodes.ARETURN)
                                {
                                    super.visitInsn(opcode);
                                    return;
                                }
                                // Результат → [результат, LinkPart, part, scopes, source, projects, context].
                                // Только прямой код перед ARETURN; исходные кадры сохраняются.
                                mv.visitIntInsn(Opcodes.BIPUSH, 7);
                                mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                mv.visitInsn(Opcodes.DUP_X1);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitInsn(Opcodes.ICONST_0);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitInsn(Opcodes.AASTORE);
                                for (int i = 1; i <= 6; i++)
                                {
                                    mv.visitInsn(Opcodes.DUP);
                                    mv.visitIntInsn(Opcodes.BIPUSH, i);
                                    if (i == 2)
                                    {
                                        mv.visitVarInsn(Opcodes.ILOAD, 1);
                                        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf",
                                            "(I)Ljava/lang/Integer;", false);
                                    }
                                    else
                                        mv.visitVarInsn(Opcodes.ALOAD, i == 1 ? 0 : i - 1);
                                    mv.visitInsn(Opcodes.AASTORE);
                                }
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                    "()Ljava/util/Properties;", false);
                                mv.visitLdcInsn(CALLBACK);
                                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function");
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/emf/ecore/EObject");
                                super.visitInsn(opcode);
                                patched[0]++;
                            }
                        };
                    }
                }, 0);
                if (patched[0] > 0)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", patched[0] > 0 ? "woven returns=" + patched[0] : "bytecode differs");
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", failure.toString());
            }
        }

        /** Последний скрытый комментарий тела AST относит к Method, как и комментарий перед заголовком. */
        private static void weaveCommentClassification(WovenClass woven)
        {
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"createHyperliksFromCommentLinkPart".equals(name)
                            || !("(Lorg/eclipse/xtext/resource/XtextResource;I"
                                + "Lorg/eclipse/xtext/ui/editor/hyperlinking/IHyperlinkAcceptor;"
                                + "Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)Z").equals(descriptor))
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitTypeInsn(int opcode, String type)
                            {
                                super.visitTypeInsn(opcode, type);
                                if (opcode != Opcodes.INSTANCEOF || !"com/_1c/g5/v8/dt/bsl/model/Method".equals(type))
                                    return;
                                // [instanceof Method, semantic (6), comment node (5), helper (0)].
                                // Слоты подтверждены bsl.ui 22.0.0.v202605050943.
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf",
                                    "(Z)Ljava/lang/Boolean;", false);
                                mv.visitInsn(Opcodes.ICONST_4);
                                mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                mv.visitInsn(Opcodes.DUP_X1);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitInsn(Opcodes.ICONST_0);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitInsn(Opcodes.AASTORE);
                                int[] slots = { 6, 5, 0 };
                                for (int i = 0; i < slots.length; i++)
                                {
                                    mv.visitInsn(Opcodes.DUP);
                                    mv.visitIntInsn(Opcodes.BIPUSH, i + 1);
                                    mv.visitVarInsn(Opcodes.ALOAD, slots[i]);
                                    mv.visitInsn(Opcodes.AASTORE);
                                }
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                    "()Ljava/util/Properties;", false);
                                mv.visitLdcInsn(DOCUMENTATION_NODE);
                                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function");
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean");
                                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                patched[0]++;
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, DocCommentLinkWeaving.class);
                System.setProperty(DOCUMENTATION_NODE + ".status", patched[0] == 1 ? "woven" : "bytecode differs: " + patched[0]);
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, DocCommentLinkWeaving.class, failure);
                System.setProperty(DOCUMENTATION_NODE + ".status", failure.toString());
            }
        }

        private static void weaveProposals(WovenClass woven)
        {
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"createProposalsForLinkPartCommentContent".equals(name)
                            || !("(Lcom/_1c/g5/v8/dt/bsl/documentation/comment/LinkPart;I"
                                + "Lorg/eclipse/emf/ecore/EObject;"
                                + "Lorg/eclipse/xtext/ui/editor/contentassist/ContentAssistContext;"
                                + "Lorg/eclipse/xtext/ui/editor/contentassist/ICompletionProposalAcceptor;"
                                + "Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)V").equals(descriptor))
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.RETURN)
                                {
                                    mv.visitIntInsn(Opcodes.BIPUSH, 7);
                                    mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    for (int i = 0; i <= 6; i++)
                                    {
                                        mv.visitInsn(Opcodes.DUP);
                                        mv.visitIntInsn(Opcodes.BIPUSH, i);
                                        if (i == 2)
                                        {
                                            mv.visitVarInsn(Opcodes.ILOAD, i);
                                            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf",
                                                "(I)Ljava/lang/Integer;", false);
                                        }
                                        else
                                            mv.visitVarInsn(Opcodes.ALOAD, i);
                                        mv.visitInsn(Opcodes.AASTORE);
                                    }
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                        "()Ljava/util/Properties;", false);
                                    mv.visitLdcInsn(PROPOSALS);
                                    mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                    mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
                                    mv.visitInsn(Opcodes.SWAP);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept",
                                        "(Ljava/lang/Object;)V", true);
                                    patched[0]++;
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (patched[0] > 0)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, DocCommentLinkWeaving.class);
                System.setProperty(PROPOSALS + ".status", patched[0] > 0 ? "woven returns=" + patched[0] : "bytecode differs");
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, DocCommentLinkWeaving.class, failure);
                System.setProperty(PROPOSALS + ".status", failure.toString());
            }
        }
    }

    /** Уточнение штатной empty-except-statement без добавления второй проверки (#988). */
    private static final class EmptyExceptStatementWeaving implements WeavingHook
    {
        private static final String TARGET = "com.e1c.v8codestyle.bsl.check.EmptyExceptStatementCheck";
        private static final String CALLBACK = "tormozit.emptyExcept.issue";
        private static final String TITLE =
            "Конструкция \"Попытка…Исключение…КонецПопытки\" имеет пустое исключение";
        private static final String EMIT_DESCRIPTOR =
            "(Lcom/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor;"
            + "Lcom/_1c/g5/v8/dt/bsl/model/TryExceptStatement;Lorg/eclipse/emf/common/util/EList;)V";

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new EmptyExceptStatementWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0, 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if ("configureCheck".equals(name))
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override
                                public void visitFieldInsn(int opcode, String owner, String field, String desc)
                                {
                                    if (opcode == Opcodes.GETSTATIC
                                        && "com/e1c/v8codestyle/bsl/check/Messages".equals(owner)
                                        && ("EmptyExceptStatementCheck_title".equals(field)
                                            || "EmptyExceptStatementCheck_description".equals(field))
                                        && "Ljava/lang/String;".equals(desc))
                                    {
                                        mv.visitLdcInsn(TITLE);
                                        patched[0]++;
                                    }
                                    else
                                        super.visitFieldInsn(opcode, owner, field, desc);
                                }
                            };
                        if (!"lambda$2".equals(name) || !EMIT_DESCRIPTOR.equals(descriptor)
                            || (access & Opcodes.ACC_STATIC) == 0)
                            return mv;
                        patched[1]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                    "()Ljava/util/Properties;", false);
                                mv.visitLdcInsn(CALLBACK);
                                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
                                mv.visitInsn(Opcodes.DUP);
                                Label original = new Label();
                                mv.visitJumpInsn(Opcodes.IFNULL, original);
                                mv.visitInsn(Opcodes.ICONST_2);
                                mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                for (int i = 0; i < 2; i++)
                                {
                                    mv.visitInsn(Opcodes.DUP);
                                    mv.visitInsn(Opcodes.ICONST_0 + i);
                                    mv.visitVarInsn(Opcodes.ALOAD, i);
                                    mv.visitInsn(Opcodes.AASTORE);
                                }
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer",
                                    "accept", "(Ljava/lang/Object;)V", true);
                                mv.visitInsn(Opcodes.RETURN);
                                mv.visitLabel(original);
                                mv.visitFrame(Opcodes.F_SAME1, 0, null, 1,
                                    new Object[] { "java/util/function/Consumer" });
                                mv.visitInsn(Opcodes.POP);
                            }
                        };
                    }
                }, 0);
                // Публикуем только полную правку известной формы класса.
                if (patched[0] == 2 && patched[1] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());

            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /**
     * Уточнение {@code bsl-nstr-string-literal-format} из {@code com.e1c.v8codestyle.bsl}
     * 0.7.0.v20260515-0037 и 0.8.0.v20260915-2022 (#1071): пустой текст НСтр для неосновного
     * языка не ошибка — платформа подставляет основной. Байткод {@code check} у обеих версий
     * совпадает.
     *
     * <p>В {@code check} ветка «пустой текст языка» (второй {@code StringUtils.isBlank}, после
     * {@code checkcast CharSequence}) заменяется на «текст пуст И (основной язык ИЛИ штатный
     * флажок {@code checkEmptyInterface})». Пустоту проверяет основной бандл
     * ({@code Activator.NstrMainLanguageFix}), он же определяет основной язык
     * ({@code IV8Project.getDefaultLanguage()}) и читает флажок из переданного
     * {@code ICheckParameters}. Пустой текст основного языка сообщается всегда, неосновного —
     * только с флажком «Проверять пустой интерфейс для каждого языка». Заполненный текст
     * в заменённую ветку не попадает.
     */
    private static final class NstrEmptyLanguageWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.nstr.mainLanguage"; //$NON-NLS-1$
        private static final String TARGET = "com.e1c.v8codestyle.bsl.check.NstrStringLiteralFormatCheck";
        private static final String CHECK_DESCRIPTOR =
            "(Ljava/lang/Object;Lcom/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor;"
                + "Lcom/e1c/g5/v8/dt/check/ICheckParameters;Lorg/eclipse/core/runtime/IProgressMonitor;)V";
        private static final String STRING_UTILS = "com/_1c/g5/v8/dt/common/StringUtils"; //$NON-NLS-1$
        private static final String FUNCTION = "java/util/function/Function"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK,
                (Function<Object[], Boolean>)args -> Boolean.TRUE);
            context.registerService(WeavingHook.class, new NstrEmptyLanguageWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = { false };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"check".equals(name) || !CHECK_DESCRIPTOR.equals(descriptor)) //$NON-NLS-1$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            /** true сразу после {@code checkcast CharSequence} — это текст фрагмента языка. */
                            private boolean languageValue;

                            @Override
                            public void visitTypeInsn(int opcode, String type)
                            {
                                languageValue =
                                    opcode == Opcodes.CHECKCAST && "java/lang/CharSequence".equals(type); //$NON-NLS-1$
                                super.visitTypeInsn(opcode, type);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                if (languageValue && opcode == Opcodes.INVOKESTATIC && STRING_UTILS.equals(owner)
                                    && "isBlank".equals(method) //$NON-NLS-1$
                                    && "(Ljava/lang/CharSequence;)Z".equals(descriptor)) //$NON-NLS-1$
                                {
                                    languageValue = false;
                                    if (!patched[0])
                                    {
                                        patched[0] = true;
                                        // Значение уже на стеке — снимаем: пустоту решают основной язык и флажок.
                                        mv.visitInsn(Opcodes.POP);
                                        EarlyWeaving.emitGetProperty(mv, CALLBACK, FUNCTION);
                                        mv.visitInsn(Opcodes.ICONST_3);
                                        mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                        for (int i = 0; i < 3; i++)
                                        {
                                            mv.visitInsn(Opcodes.DUP);
                                            mv.visitInsn(Opcodes.ICONST_0 + i);
                                            // 0 — Map.Entry языка, 1 — Invocation, 2 — ICheckParameters.
                                            mv.visitVarInsn(Opcodes.ALOAD, i == 0 ? 11 : i == 1 ? 5 : 3);
                                            mv.visitInsn(Opcodes.AASTORE);
                                        }
                                        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FUNCTION, "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                            "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                                        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", //$NON-NLS-1$ //$NON-NLS-2$
                                            "booleanValue", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$
                                        return;
                                    }
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                // Публикуем только полную правку известной формы класса.
                if (patched[0])
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", patched[0] ? "woven" : "bytecode differs"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", failure.toString()); //$NON-NLS-1$
            }
        }
    }

    /**
     * Параметр проверки {@code module-unused-local-variable} из {@code com.e1c.v8codestyle.bsl}
     * 0.7.0.v20260515-0037 и 0.8.0.v20260915-2022 (#1203).
     */
    private static final class UnusedLocalVariableWeaving implements WeavingHook
    {
        private static final String TARGET = "com/e1c/v8codestyle/bsl/check/ModuleUnusedLocalVariableCheck";
        private static final String MESSAGE_OWNER = "com/e1c/v8codestyle/bsl/check/Messages";
        private static final String UNUSED_MESSAGE = "ModuleUnusedLocalVariableCheck_Unused_local_variable__0";
        private static final String CONFIGURER = "com/e1c/g5/v8/dt/check/components/BasicCheck$CheckConfigurer";
        private static final String ACCEPTOR = "com/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor";
        private static final String PARAMETERS = "Lcom/e1c/g5/v8/dt/check/ICheckParameters;";
        private static final String CHECK = "(Ljava/lang/Object;L" + ACCEPTOR + ";" + PARAMETERS
            + "Lorg/eclipse/core/runtime/IProgressMonitor;)V";
        private static final String ADD_ISSUE = "(Ljava/lang/String;Ljava/lang/Object;)V";
        private static final String REPORT = "(L" + ACCEPTOR + ";Ljava/lang/String;Ljava/lang/Object;" + PARAMETERS + ")V";
        private static final String BRIDGE = "comfort$reportUnusedLocalVariable";
        private static final String CALLBACK = "tormozit.unusedLocalVariable.excluded";
        private static final String PREDICATE = "java/util/function/BiPredicate";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (BiPredicate<Object, Object>)(parameters, target) -> false);
            context.registerService(WeavingHook.class, new UnusedLocalVariableWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.replace('/', '.').equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] parameterRegistrations = { 0 };
                int[] unusedReports = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if ("configureCheck".equals(name) && ("(L" + CONFIGURER + ";)V").equals(descriptor))
                        {
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override
                                public void visitInsn(int opcode)
                                {
                                    if (opcode == Opcodes.RETURN)
                                    {
                                        addParameter(mv);
                                        parameterRegistrations[0]++;
                                    }
                                    super.visitInsn(opcode);
                                }
                            };
                        }
                        if (!"check".equals(name) || !CHECK.equals(descriptor))
                            return mv;

                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            private boolean unusedMessage;

                            @Override
                            public void visitFieldInsn(int opcode, String owner, String field, String descriptor)
                            {
                                if (opcode == Opcodes.GETSTATIC && MESSAGE_OWNER.equals(owner))
                                    unusedMessage = UNUSED_MESSAGE.equals(field);
                                super.visitFieldInsn(opcode, owner, field, descriptor);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                if (unusedMessage && opcode == Opcodes.INVOKEVIRTUAL && ACCEPTOR.equals(owner)
                                    && "addIssue".equals(method) && ADD_ISSUE.equals(descriptor))
                                {
                                    unusedMessage = false;
                                    unusedReports[0]++;
                                    mv.visitVarInsn(Opcodes.ALOAD, 3);
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, TARGET, BRIDGE, REPORT, false);
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (parameterRegistrations[0] == 1 && unusedReports[0] == 3)
                {
                    addReportBridge(writer);
                    woven.setBytes(writer.toByteArray());
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static void addParameter(MethodVisitor mv)
        {
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitLdcInsn("comfortExcludedVariableNamePattern");
            mv.visitLdcInsn(Type.getType(String.class));
            mv.visitLdcInsn("");
            mv.visitLdcInsn("Шаблон имени исключаемых переменных (регулярное выражение)");
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, CONFIGURER, "parameter",
                "(Ljava/lang/String;Ljava/lang/Class;Ljava/lang/String;Ljava/lang/String;)"
                    + "Lcom/e1c/g5/v8/dt/check/components/BasicCheck$CheckParameterBuilder;", false);
            mv.visitLdcInsn("Шаблон сопоставляется с полным именем без учёта регистра. "
                + "Например, Пустышка.* исключает имена, начинающиеся с «Пустышка». "
                + "Пустой или некорректный шаблон оставляет проверку без исключений.");
            String builder = "com/e1c/g5/v8/dt/check/components/BasicCheck$CheckParameterBuilder";
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, builder, "description", "(Ljava/lang/String;)L" + builder + ";",
                false);
            mv.visitInsn(Opcodes.POP);
        }

        private static void addReportBridge(ClassWriter writer)
        {
            MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                BRIDGE, REPORT, null, null);
            mv.visitCode();
            EarlyWeaving.emitGetProperty(mv, CALLBACK, PREDICATE);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, PREDICATE, "test",
                "(Ljava/lang/Object;Ljava/lang/Object;)Z", true);
            Label done = new Label();
            mv.visitJumpInsn(Opcodes.IFNE, done);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ACCEPTOR, "addIssue", ADD_ISSUE, false);
            mv.visitLabel(done);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /**
     * {@code rollback-transaction} из {@code com.e1c.v8codestyle.bsl} 0.7.0.v20260515-0037 и
     * 0.8.0.v20260915-2022 (#1070). В {@code analyzeTryPart} завершением транзакции считаются и
     * фиксация, и отмена. Если завершение находится в {@code Если}, оно засчитывается только когда
     * каждая ветка {@code Если/ИначеЕсли/Иначе} завершает транзакцию; этот разбор делает основной
     * бандл ({@code Activator.RollbackTransactionFix}).
     */
    private static final class RollbackTransactionWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.rollbackTransaction.branches"; //$NON-NLS-1$
        private static final String TARGET = "com.e1c.v8codestyle.bsl.check.RollbackTransactionCheck"; //$NON-NLS-1$
        private static final String OWNER = TARGET.replace('.', '/');
        private static final String ANALYZE_DESCRIPTOR =
            "(Lcom/_1c/g5/v8/dt/bsl/model/Invocation;Ljava/util/List;"
                + "Lcom/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor;)V"; //$NON-NLS-1$
        private static final String STATEMENT_DESCRIPTOR =
            "(Lcom/_1c/g5/v8/dt/bsl/model/Statement;)Z"; //$NON-NLS-1$
        private static final String END_METHOD = "comfort$isTransactionEnd"; //$NON-NLS-1$
        private static final String FUNCTION = "java/util/function/Function"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK,
                (Function<Object[], Boolean>)args -> Boolean.FALSE);
            context.registerService(WeavingHook.class, new RollbackTransactionWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                boolean[] hasHelper = { false };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (END_METHOD.equals(name))
                            hasHelper[0] = true;
                        if (!"analyzeTryPart".equals(name) || !ANALYZE_DESCRIPTOR.equals(descriptor)) //$NON-NLS-1$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && OWNER.equals(owner)
                                    && "isCommitStatement".equals(method) //$NON-NLS-1$
                                    && STATEMENT_DESCRIPTOR.equals(descriptor))
                                {
                                    patched[0]++;
                                    super.visitMethodInsn(opcode, owner, END_METHOD, descriptor, isInterface);
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1 && !hasHelper[0])
                {
                    emitEndMethod(writer);
                    woven.setBytes(writer.toByteArray());
                }
                else if (!hasHelper[0] || patched[0] != 0)
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                // Байткод проверки не должен ломать загрузку класса: при ошибке остаётся штатный.
            }
        }

        /** Прямая фиксация или отмена либо полное условие, все ветки которого завершают транзакцию. */
        private static void emitEndMethod(ClassWriter writer)
        {
            MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                END_METHOD, STATEMENT_DESCRIPTOR, null, null);
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, OWNER, "isCommitStatement", //$NON-NLS-1$
                STATEMENT_DESCRIPTOR, false);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, OWNER, "isRollbackStatement", //$NON-NLS-1$
                STATEMENT_DESCRIPTOR, false);
            mv.visitInsn(Opcodes.IOR);
            EarlyWeaving.emitGetProperty(mv, CALLBACK, FUNCTION);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FUNCTION, "apply", //$NON-NLS-1$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", //$NON-NLS-1$
                "booleanValue", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.IOR);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /**
     * {@code unknown-form-parameter-access} из {@code com.e1c.v8codestyle.bsl}
     * 0.7.0.v20260515-0037, 0.7.0.v20260716-1337 и 0.8.0.v20260915-2022 (#1126).
     * Перед добавлением замечания проверяет список свойств «Комфорта».
     */
    private static final class UnknownFormParameterAccessWeaving implements WeavingHook
    {
        private static final String TARGET = "com.e1c.v8codestyle.bsl.check.UnknownFormParameterAccessCheck";
        private static final String OWNER = TARGET.replace('.', '/');
        private static final String ACCEPTOR = "com/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor";
        private static final String CHECK = "(Ljava/lang/Object;L" + ACCEPTOR
            + ";Lcom/e1c/g5/v8/dt/check/ICheckParameters;Lorg/eclipse/core/runtime/IProgressMonitor;)V";
        private static final String ISSUE_ARGS =
            "Ljava/lang/String;Ljava/lang/Object;Lorg/eclipse/emf/ecore/EStructuralFeature;";
        private static final String ADD_ISSUE = "(" + ISSUE_ARGS + ")V";
        private static final String REPORT = "(L" + ACCEPTOR + ";" + ISSUE_ARGS + ")V";
        private static final String BRIDGE = "comfort$reportUnknownFormParameter";
        private static final String CALLBACK = "tormozit.unknownFormParameterAccess.guard";
        private static final String PREDICATE = "java/util/function/Predicate";

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new UnknownFormParameterAccessWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                boolean[] hasBridge = { false };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (BRIDGE.equals(name) && REPORT.equals(descriptor))
                            hasBridge[0] = true;
                        if (!"check".equals(name) || !CHECK.equals(descriptor))
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String descriptor,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && ACCEPTOR.equals(owner)
                                    && "addIssue".equals(method) && ADD_ISSUE.equals(descriptor))
                                {
                                    patched[0]++;
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, BRIDGE, REPORT, false);
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1 && !hasBridge[0])
                {
                    addReportBridge(writer);
                    woven.setBytes(writer.toByteArray());
                }
                else if (patched[0] != 0 || !hasBridge[0])
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static void addReportBridge(ClassWriter writer)
        {
            MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                BRIDGE, REPORT, null, null);
            mv.visitCode();
            Label missing = new Label();
            Label report = new Label();
            EarlyWeaving.emitGetProperty(mv, CALLBACK, PREDICATE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitJumpInsn(Opcodes.IFNULL, missing);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, PREDICATE, "test", "(Ljava/lang/Object;)Z", true);
            mv.visitJumpInsn(Opcodes.IFNE, report);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(missing);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { PREDICATE });
            mv.visitInsn(Opcodes.POP);
            mv.visitLabel(report);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ACCEPTOR, "addIssue", ADD_ISSUE, false);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /**
     * debug.ui 9.3.400.v202605050943: у объектного значения тип ещё не выбран.
     * lambda$0 вызывает getSelectedDelegate().createContent без проверки на null (#986).
     */
    private static final class DebugValueEditorDialogWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.internal.debug.ui.values.modify.BslValueEditorDialog";
        private static final String OWNER = TARGET.replace('.', '/');
        private static final String DELEGATE =
            "com/_1c/g5/v8/dt/internal/debug/ui/values/modify/IBslValueTypeEditor";
        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent("tormozit.debugValueEditor.dialog",
                (Consumer<Object[]>) event -> {});
            context.registerService(WeavingHook.class, new DebugValueEditorDialogWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                boolean[] patched = { false };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        String phase = "<init>".equals(name) ? "types"
                            : "initializeBounds".equals(name) && "()V".equals(descriptor) ? "default"
                            : "okPressed".equals(name) && "()V".equals(descriptor) ? "ok" : null;
                        if (phase != null)
                        {
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                private void callback()
                                {
                                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                        "()Ljava/util/Properties;", false);
                                    mv.visitLdcInsn("tormozit.debugValueEditor.dialog");
                                    mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                    mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
                                    mv.visitInsn(Opcodes.ICONST_2);
                                    mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    mv.visitInsn(Opcodes.DUP);
                                    mv.visitInsn(Opcodes.ICONST_0);
                                    mv.visitLdcInsn(phase);
                                    mv.visitInsn(Opcodes.AASTORE);
                                    mv.visitInsn(Opcodes.DUP);
                                    mv.visitInsn(Opcodes.ICONST_1);
                                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                                    mv.visitInsn(Opcodes.AASTORE);
                                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer",
                                        "accept", "(Ljava/lang/Object;)V", true);
                                }

                                @Override
                                public void visitCode()
                                {
                                    super.visitCode();
                                    if ("ok".equals(phase))
                                        callback();
                                }

                                @Override
                                public void visitInsn(int opcode)
                                {
                                    if (opcode == Opcodes.RETURN && !"ok".equals(phase))
                                        callback();
                                    super.visitInsn(opcode);
                                }
                            };
                        }
                        if (!"lambda$0".equals(name)
                            || !"(Lorg/eclipse/jface/viewers/SelectionChangedEvent;)V".equals(descriptor))
                            return mv;
                        patched[0] = true;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                mv.visitVarInsn(Opcodes.ALOAD, 0);
                                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, OWNER, "getSelectedDelegate",
                                    "()L" + DELEGATE + ";", false);
                                Label selected = new Label();
                                mv.visitJumpInsn(Opcodes.IFNONNULL, selected);
                                mv.visitInsn(Opcodes.RETURN);
                                mv.visitLabel(selected);
                                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }
                        };
                    }
                }, 0);
                if (patched[0])
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty("tormozit.debugValueEditor.weaveFailure", failure.toString());
            }
        }
    }

    /**
     * #1025: cloud.auth.p2.ui 0.8.0.3 и 0.9.0.103, SwtDialogLoginFacade.obtainAuthUser.
     * Optional.empty() — штатный результат отмены LoginDialog; сохранённые токены не меняются.
     */
    private static final class PortalLoginFacadeWeaving implements WeavingHook
    {
        private static final String TARGET = "com.e1c.g5.dt.cloud.auth.p2.ui.SwtDialogLoginFacade";
        private static final String REQUEST = "tormozit.portalLogin.request";
        private static final String NOTIFY = "tormozit.portalLogin.notify";
        private static final String PENDING = "tormozit.portalLogin.pending";
        private static final String ORIGINAL = "comfort$obtainAuthUser";

        static void install(BundleContext context)
        {
            System.getProperties().put(REQUEST, (Consumer<Runnable>) PortalLoginFacadeWeaving::request);
            context.registerService(WeavingHook.class, new PortalLoginFacadeWeaving(), null);
        }

        @SuppressWarnings("unchecked")
        private static void request(Runnable login)
        {
            Object callback;
            var properties = System.getProperties();
            synchronized (properties)
            {
                callback = properties.get(NOTIFY);
                if (!(callback instanceof Consumer<?>))
                    properties.putIfAbsent(PENDING, login);
            }
            if (callback instanceof Consumer<?> consumer)
                ((Consumer<Runnable>) consumer).accept(login);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] matches = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        if (!"obtainAuthUser".equals(name) || !"()Ljava/util/Optional;".equals(descriptor)
                            || (access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0)
                            return super.visitMethod(access, name, descriptor, signature, exceptions);
                        matches[0]++;
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        mv.visitCode();
                        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                            "()Ljava/util/Properties;", false);
                        mv.visitLdcInsn(REQUEST);
                        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                            "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
                        mv.visitVarInsn(Opcodes.ALOAD, 0);
                        mv.visitInvokeDynamicInsn("run", "(L" + TARGET.replace('.', '/') + ";)Ljava/lang/Runnable;",
                            new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;"
                                + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;"
                                + "Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false),
                            org.objectweb.asm.Type.getMethodType("()V"),
                            new Handle(Opcodes.H_INVOKEVIRTUAL, TARGET.replace('.', '/'), ORIGINAL, descriptor, false),
                            org.objectweb.asm.Type.getMethodType("()V"));
                        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept",
                            "(Ljava/lang/Object;)V", true);
                        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Optional", "empty",
                            "()Ljava/util/Optional;", false);
                        mv.visitInsn(Opcodes.ARETURN);
                        mv.visitMaxs(0, 0);
                        mv.visitEnd();
                        // Штатное тело сохраняем для явного входа по ссылке уведомления.
                        return super.visitMethod(access, ORIGINAL, descriptor, signature, exceptions);
                    }
                }, 0);
                if (matches[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /**
     * p2.operations 2.7.200.v20231105-1139 / 2.7.700.v20250720-1530: InstallOperation
     * отбрасывает downgrade до планировщика. Только для группы Комфорта направляем его
     * в штатную ветку dealWithUpdates: remove установленной IU + add выбранной IU.
     * Проверка LOCK_UPDATE и разрешение зависимостей остаются штатными (#976).
     */
    private static final class P2InstallOperationWeaving implements WeavingHook
    {
        private static final String TARGET = "org.eclipse.equinox.p2.operations.InstallOperation";
        private static final String IU = "org/eclipse/equinox/p2/metadata/IInstallableUnit";
        private static final String VERSION = "org/eclipse/equinox/p2/metadata/Version";
        private static final String GROUP = "tormozit.comfort.feature.feature.group";
        private static final String CALLBACK = "tormozit.p2.install.replacementComparison";
        private static final java.nio.file.Path LOG = diagnosticPath("plugin-version-install/runtime.log");
        private final FrameworkLog fallback;

        private P2InstallOperationWeaving(BundleContext context)
        {
            var reference = context.getServiceReference(FrameworkLog.class);
            fallback = reference == null ? null : context.getService(reference);
        }

        static void install(BundleContext context)
        {
            var hook = new P2InstallOperationWeaving(context);
            System.getProperties().put(CALLBACK, (BiFunction<String, Integer, Integer>) hook::replacementComparison);
            context.registerService(WeavingHook.class, hook, null);
            hook.diagnostic("INSTALL pid=" + ProcessHandle.current().pid());
        }

        private int replacementComparison(String id, int comparison)
        {
            int result = GROUP.equals(id) && comparison < 0 ? 1 : comparison;
            diagnostic("COMPARE id=" + id + "; original=" + comparison + "; replacement=" + result);
            return result;
        }

        private synchronized void diagnostic(String text)
        {
            // Временная безусловная диагностика #976; сохранять до подтверждения исправления.
            try
            {
                java.nio.file.Files.createDirectories(LOG.getParent());
                java.nio.file.Files.writeString(LOG, java.time.OffsetDateTime.now() + " " + text + "\r\n",
                    java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
            }
            catch (Exception failure)
            {
                System.setProperty(CALLBACK + ".logFailure", failure.toString());
                if (fallback != null)
                    fallback.log(new FrameworkLogEntry("tormozit.comfort.early", FrameworkLogEntry.ERROR,
                        0, "P2 install diagnostic write failed: " + text, 0, failure, null));
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = instrument(woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
                diagnostic("WEAVE " + System.getProperty(CALLBACK + ".status"));
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "FAILED: " + failure);
                diagnostic("WEAVE FAILED " + failure);
            }
        }

        private static byte[] instrument(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] matches = {0, 0, 0, 0}; // Метод, getVersion, compareTo, dealWithUpdates.
            boolean[] compatible = {true};
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!name.equals("computeProfileChangeRequest") || !descriptor.equals(
                        "(Lorg/eclipse/core/runtime/MultiStatus;Lorg/eclipse/core/runtime/IProgressMonitor;)V"))
                        return original;
                    matches[0]++;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        private int lastLoad = -1;
                        private int entryLocal = -1;

                        @Override
                        public void visitVarInsn(int opcode, int local)
                        {
                            lastLoad = opcode == Opcodes.ALOAD ? local : -1;
                            super.visitVarInsn(opcode, local);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String type,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEINTERFACE && owner.equals(IU)
                                && called.equals("getVersion") && type.equals("()L" + VERSION + ";"))
                            {
                                if (matches[1]++ == 0)
                                    entryLocal = lastLoad;
                            }
                            super.visitMethodInsn(opcode, owner, called, type, isInterface);
                            if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(VERSION)
                                && called.equals("compareTo") && type.equals("(Ljava/lang/Object;)I"))
                            {
                                matches[2]++;
                                if (matches[1] != 2 || entryLocal < 0)
                                {
                                    compatible[0] = false;
                                    return;
                                }
                                // Стек: comparison -> callback, id, Integer(comparison).
                                // Новых переходов/локальных переменных нет: исходные stack frames сохраняются.
                                EarlyWeaving.emitGetProperty(mv, CALLBACK, "java/util/function/BiFunction");
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf",
                                    "(I)Ljava/lang/Integer;", false);
                                mv.visitVarInsn(Opcodes.ALOAD, entryLocal);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, IU, "getId", "()Ljava/lang/String;", true);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Integer");
                                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Integer", "intValue", "()I", false);
                            }
                            if (owner.equals(TARGET.replace('.', '/')) && called.equals("dealWithUpdates")
                                && type.equals("(Lorg/eclipse/core/runtime/MultiStatus;Lorg/eclipse/equinox/p2/engine/IProfile;L"
                                    + IU + ";L" + IU + ";)V"))
                                matches[3]++;
                            lastLoad = -1;
                        }
                    };
                }
            }, 0);
            boolean applied = compatible[0] && matches[0] == 1 && matches[1] == 2
                && matches[2] == 1 && matches[3] == 2;
            System.setProperty(CALLBACK + ".status", (applied ? "woven " : "NOT WOVEN ")
                + java.util.Arrays.toString(matches));
            return applied ? writer.toByteArray() : null;
        }
    }

    /**
     * check 6.0.100.v202605050943 / 6.0.101.v202607090722: scheduleModelScopedFullRebuild
     * запускает порции последовательно через runAsync(...).get(), удерживая исходную транзакцию.
     * Остановка связанного проекта запрещает открытие транзакции фоновой порции — цикл #972.
     * Прямой Executor сохраняет Future и обработку ошибок, а BmModel.executeReadonlyTask
     * использует уже открытую транзакцию текущего потока (dt.core 26.0.1.v202605050943).
     */
    private static final class CheckSchedulerWeaving implements WeavingHook
    {
        private static final String TARGET = "com.e1c.g5.v8.dt.internal.check.CheckScheduler";
        private static final String EXECUTOR = "tormozit.checkScheduler.fullRebuild.executor";
        private static final String LANGUAGE_FILTER = "tormozit.checkScheduler.fullRebuild.languageFilter";
        private static final String STATUS = EXECUTOR + ".status";
        private static final String METHOD = "scheduleModelScopedFullRebuild";
        private static final String DESCRIPTOR = "(Lorg/eclipse/core/resources/IProject;Ljava/util/Set;"
            + "Lcom/e1c/g5/v8/dt/check/CheckComplexity;Lcom/_1c/g5/v8/bm/core/IBmTransaction;"
            + "Lorg/eclipse/core/runtime/IProgressMonitor;)V";

        static void install(BundleContext context)
        {
            System.getProperties().put(EXECUTOR, (java.util.concurrent.Executor) Runnable::run);
            System.getProperties().put(LANGUAGE_FILTER, (java.util.function.BiPredicate<java.util.Set<?>,
                java.util.Collection<?>>) (checks, requested) -> !requested.isEmpty() && checks.retainAll(requested));
            System.setProperty(STATUS, "installed; waiting for CheckScheduler");
            context.registerService(WeavingHook.class, new CheckSchedulerWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = instrument(woven.getBytes());
                if (bytes == null)
                    WeavingFailures.unmatched(woven, getClass());
                byte[] languageScope = preserveAllLanguageChecks(bytes != null ? bytes : woven.getBytes());
                if (languageScope != null)
                    woven.setBytes(languageScope);
                else if (bytes != null)
                    woven.setBytes(bytes);
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(STATUS, "FAILED: " + failure);
            }
        }

        /**
         * В полном пересчёте EDT передаёт пустой набор для «всех проверок». В языковой части
         * безусловный retainAll очищает набор применимых проверок и пропускает обход файлов BSL.
         * Сохраняем набор только при пустом фильтре; для явно выбранных проверок остаётся пересечение.
         */
        private static byte[] preserveAllLanguageChecks(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] calls = {0};
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"scheduleScopedFullRebuild".equals(name) || !DESCRIPTOR.equals(descriptor))
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String type,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEINTERFACE && "java/util/Set".equals(owner)
                                && "retainAll".equals(method) && "(Ljava/util/Collection;)Z".equals(type))
                            {
                                calls[0]++;
                                EarlyWeaving.emitGetProperty(mv, LANGUAGE_FILTER, "java/util/function/BiPredicate");
                                // Перед аргументами фильтра должен стоять получатель вызова BiPredicate.test.
                                super.visitInsn(Opcodes.DUP_X2);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", true);
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, method, type, isInterface);
                        }
                    };
                }
            }, 0);
            System.setProperty(LANGUAGE_FILTER + ".status", "retainAll calls=" + calls[0]);
            return calls[0] == 1 ? writer.toByteArray() : null;
        }

        private static byte[] instrument(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] matches = {0, 0, 0}; // Метод, runAsync, get: только подтверждённая последовательная реализация.
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!METHOD.equals(name) || !DESCRIPTOR.equals(descriptor) || (access & Opcodes.ACC_STATIC) != 0)
                        return original;
                    matches[0]++;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String type, boolean isInterface)
                        {
                            if (owner.equals("java/util/concurrent/CompletableFuture"))
                            {
                                if (opcode == Opcodes.INVOKESTATIC && called.equals("runAsync")
                                    && type.equals("(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"))
                                {
                                    matches[1]++;
                                    EarlyWeaving.emitGetProperty(mv, EXECUTOR, "java/util/concurrent/Executor");
                                    super.visitMethodInsn(opcode, owner, called,
                                        "(Ljava/lang/Runnable;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;",
                                        isInterface);
                                    return;
                                }
                                if (opcode == Opcodes.INVOKEVIRTUAL && called.equals("get") && type.equals("()Ljava/lang/Object;"))
                                    matches[2]++;
                            }
                            super.visitMethodInsn(opcode, owner, called, type, isInterface);
                        }
                    };
                }
            }, 0);
            boolean compatible = matches[0] == 1 && matches[1] == 1 && matches[2] == 1;
            System.setProperty(STATUS, (compatible ? "woven; inline pages; " : "NOT WOVEN; incompatible implementation; ")
                + "methods=" + matches[0] + "; runAsync=" + matches[1] + "; get=" + matches[2]);
            return compatible ? writer.toByteArray() : null;
        }
    }

    /** Точная замена линейного CustomLeafNodeFinder; до основного бандла остаётся штатный код. */
    private static final class AssistLeafLookupWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.bsl.assistLeafLookup"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.ui.contentassist.antlr." //$NON-NLS-1$
            + "BslParserBasedContentAssistContextFactory$StatefulFactory$CustomLeafNodeFinder"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new AssistLeafLookupWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
                AtomicBoolean touched = new AtomicBoolean();
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions)
                    {
                        MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"searchIn".equals(name) //$NON-NLS-1$
                            || !"(Lorg/eclipse/xtext/nodemodel/INode;)Lorg/eclipse/xtext/nodemodel/ILeafNode;".equals(descriptor)) //$NON-NLS-1$
                            return visitor;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                Label stock = new Label();
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitLdcInsn(CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitInsn(Opcodes.DUP);
                                super.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitJumpInsn(Opcodes.IFEQ, stock);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.ICONST_3);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, TARGET.replace('.', '/'), "offset", "I"); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_2);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, TARGET.replace('.', '/'), "leading", "Z"); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/xtext/nodemodel/ILeafNode"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.ARETURN);
                                super.visitLabel(stock);
                                super.visitInsn(Opcodes.POP);
                                touched.set(true);
                            }
                        };
                    }
                }, ClassReader.EXPAND_FRAMES);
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

    /** EDT записывает неразрешённое имя как CommonModule.Имя и ждёт URI модуля при перепроверке. */
    private static final class CommonModuleDependencyWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.resource.BslResourceDescriptionManager";
        private static final Set<String> VERSIONS = Set.of(
            "28.0.1.v202605050943", "28.1.0.v202610211527");
        // BslAdditionalIndexInformationHelper пишет global, serverCall и имена Environment в user data модуля.
        private static final List<String> VISIBILITY_KEYS = List.of("global", "serverCall", "SERVER", "MOBILE_SERVER",
            "MOBILE_AUTONOMOUS_SERVER", "THIN_CLIENT", "MNG_CLIENT", "MOBILE_CLIENT", "WEB_CLIENT", "EXTERNAL_CONN",
            "MOBILE_THIN_CLIENT", "CLIENT");
        private static final String DESCRIPTOR = "(Ljava/util/Collection;Lorg/eclipse/xtext/resource/IResourceDescription;"
            + "Lorg/eclipse/xtext/resource/IResourceDescriptions;)Z";

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName())
                || !VERSIONS.contains(woven.getBundleWiring().getBundle().getVersion().toString()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] returns = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        var original = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"isAffected".equals(name) || !DESCRIPTOR.equals(descriptor))
                            return original;
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.IRETURN)
                                {
                                    returns[0]++;
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitVarInsn(Opcodes.ALOAD, 2);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "includeCommonModuleVisibilityDependency",
                                        "(ZLjava/util/Collection;Lorg/eclipse/xtext/resource/IResourceDescription;)Z",
                                        false);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                if (returns[0] != 0)
                {
                    woven.getDynamicImports().add("tormozit.early");
                    woven.setBytes(writer.toByteArray());
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static org.eclipse.xtext.resource.IEObjectDescription moduleDescription(IResourceDescription description)
        {
            if (description != null)
                for (var exported : description.getExportedObjects())
                    if ("Module".equals(exported.getEClass().getName()))
                        return exported;
            return null;
        }

        private static boolean importsModuleName(IResourceDescription candidate, String moduleName)
        {
            for (var imported : candidate.getImportedNames())
                if (imported.getSegmentCount() == 2 && "CommonModule".equalsIgnoreCase(imported.getFirstSegment())
                    && moduleName.equalsIgnoreCase(imported.getLastSegment()))
                    return true;
            return false;
        }
    }

    /** Точка входа из BslResourceDescriptionManager.isAffected. */
    public static boolean includeCommonModuleVisibilityDependency(boolean affected,
        Collection<IResourceDescription.Delta> deltas, IResourceDescription candidate)
    {
        if (affected)
            return true;
        try
        {
            for (var delta : deltas)
            {
                URI uri = delta.getUri();
                if (!uri.isPlatformResource() || uri.segmentCount() != 6 || !"src".equals(uri.segment(2))
                    || !"CommonModules".equals(uri.segment(3)) || !"Module.bsl".equals(uri.lastSegment())
                    || uri.equals(candidate.getURI()))
                    continue;
                var previous = CommonModuleDependencyWeaving.moduleDescription(delta.getOld());
                var current = CommonModuleDependencyWeaving.moduleDescription(delta.getNew());
                if (previous == null || current == null)
                    continue;
                boolean visibilityChanged = CommonModuleDependencyWeaving.VISIBILITY_KEYS.stream()
                    .anyMatch(key -> (previous.getUserData(key) != null) != (current.getUserData(key) != null));
                if (visibilityChanged && CommonModuleDependencyWeaving.importsModuleName(candidate, URI.decode(uri.segment(4))))
                    return true;
            }
        }
        catch (RuntimeException | LinkageError ignored)
        {
            // При недоступном описании оставляем штатный результат отбора.
        }
        return false;
    }

    /** Фильтр чтения сохранённых описаний для common-module-server-call (#1208). */
    private static final class CommonModuleServerCallIndexWeaving implements WeavingHook
    {
        private static final String REPOSITORY =
            "com/_1c/g5/v8/dt/bm/internal/xtext/ResourceDescriptionRepository";
        private static final String ITERATOR = REPOSITORY + "$ProjectResourceDescriptionsIterator";
        private static final String READ = "(JLjava/lang/String;ZLcom/_1c/g5/v8/bm/core/IBmNamespace;"
            + "Lcom/_1c/g5/v8/bm/core/IBmPlatformTransaction;)Lorg/eclipse/xtext/resource/IResourceDescription;";
        private static final String READER = "tormozit$readServerCallCandidate";
        private static final String READER_DESC = "(L" + REPOSITORY + ";" + READ.substring(1);

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !ITERATOR.replace('/', '.').equals(woven.getClassName())
                || !"18.0.0.v202610211527".equals(woven.getBundleWiring().getBundle().getVersion().toString()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replacements = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        var original = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"hasNext".equals(name) || !"()Z".equals(descriptor))
                            return original;
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && REPOSITORY.equals(owner)
                                    && "doGetResourceDescription".equals(name) && READ.equals(descriptor))
                                {
                                    replacements[0]++;
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, ITERATOR, READER, READER_DESC, false);
                                }
                                else
                                    super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            }
                        };
                    }

                    @Override
                    public void visitEnd()
                    {
                        if (replacements[0] == 1)
                            emitReader(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                                READER, READER_DESC, null, new String[] {"java/io/IOException"}));
                        super.visitEnd();
                    }
                }, 0);
                if (replacements[0] == 1)
                {
                    woven.getDynamicImports().add("tormozit.early");
                    woven.setBytes(writer.toByteArray());
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static void emitReader(MethodVisitor visitor)
        {
            var read = new Label();
            visitor.visitCode();
            visitor.visitVarInsn(Opcodes.ALOAD, 0);
            visitor.visitVarInsn(Opcodes.LLOAD, 1);
            visitor.visitVarInsn(Opcodes.ALOAD, 3);
            visitor.visitVarInsn(Opcodes.ALOAD, 5);
            visitor.visitVarInsn(Opcodes.ALOAD, 6);
            visitor.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator", "readServerCallCandidate",
                "(Ljava/lang/Object;JLjava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)Z", false);
            visitor.visitJumpInsn(Opcodes.IFNE, read);
            // Штатный итератор считает null отсутствием описания и читает следующий идентификатор.
            visitor.visitInsn(Opcodes.ACONST_NULL);
            visitor.visitInsn(Opcodes.ARETURN);
            visitor.visitLabel(read);
            visitor.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            visitor.visitVarInsn(Opcodes.ALOAD, 0);
            visitor.visitVarInsn(Opcodes.LLOAD, 1);
            visitor.visitVarInsn(Opcodes.ALOAD, 3);
            visitor.visitVarInsn(Opcodes.ILOAD, 4);
            visitor.visitVarInsn(Opcodes.ALOAD, 5);
            visitor.visitVarInsn(Opcodes.ALOAD, 6);
            visitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, REPOSITORY, "doGetResourceDescription", READ, false);
            visitor.visitInsn(Opcodes.ARETURN);
            visitor.visitMaxs(0, 0);
            visitor.visitEnd();
        }
    }

    /** Точка входа перед чтением описания в штатном порядке BM. */
    public static boolean readServerCallCandidate(Object repository, long id, String project, Object namespace,
        Object transaction)
    {
        var scan = CommonModuleServerCallDiagnostics.PERSISTENT_SCAN.get();
        return scan == null || scan.readCandidate(repository, id, project, namespace, transaction);
    }

    /** Подключает индекс после контрольного совпадения выборок common-module-server-call (#1208). */
    private static final class CommonModuleServerCallDiagnostics implements WeavingHook
    {
        private static final ThreadLocal<Scan> PERSISTENT_SCAN = new ThreadLocal<>();
        private static volatile boolean indexVerified;
        private static volatile boolean indexMismatch;
        private static final String FINDER =
            "com._1c.g5.v8.dt.bsl.bm.ui.refactoring.BslBmReferenceFinder";
        private static final String FINDER_VERSION = "10.0.1.v202610211527";
        private static final String CHECK_ACCEPTOR =
            "com.e1c.v8codestyle.bsl.check.CommonModuleServerCallCheck$2";
        private static final String CHECK_VERSION = "0.8.0.v20260915-2022";
        private static final String PERSISTENT_DESCRIPTION =
            "com._1c.g5.v8.dt.bm.internal.xtext.ResourceDescriptionRepository$PersistentResourceDescription";
        private static final String FIND_METHOD =
            "(Lorg/eclipse/xtext/findReferences/TargetURIs;Lorg/eclipse/emf/common/util/URI;"
                + "Lorg/eclipse/xtext/resource/IResourceDescriptions;Ljava/util/Set;"
                + "Lorg/eclipse/xtext/findReferences/IReferenceFinder$Acceptor;"
                + "Lcom/_1c/g5/v8/dt/core/platform/IV8Project;Lorg/eclipse/core/runtime/SubMonitor;)V";

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !FINDER.equals(woven.getClassName())
                || !FINDER_VERSION.equals(woven.getBundleWiring().getBundle().getVersion().toString()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replacements = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        var original = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"findAllReferencesForBslUri".equals(name) || !FIND_METHOD.equals(descriptor))
                            return original;
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                if (opcode != Opcodes.INVOKEINTERFACE
                                    || !"org/eclipse/xtext/resource/IResourceDescriptions".equals(owner)
                                    || !"getAllResourceDescriptions".equals(name)
                                    || !"()Ljava/lang/Iterable;".equals(descriptor))
                                    return;
                                replacements[0]++;
                                // Итератор штатного обхода оборачивается до первого чтения.
                                for (int slot : new int[] {1, 2, 4, 5, 8})
                                    super.visitVarInsn(Opcodes.ALOAD, slot);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                    "observeServerCallReferences",
                                    "(Ljava/lang/Iterable;Lorg/eclipse/xtext/findReferences/TargetURIs;"
                                        + "Lorg/eclipse/emf/common/util/URI;Ljava/util/Set;Ljava/lang/Object;"
                                        + "Lorg/eclipse/xtext/naming/QualifiedName;)Ljava/lang/Iterable;",
                                    false);
                            }
                        };
                    }
                }, 0);
                if (replacements[0] == 1)
                {
                    woven.getDynamicImports().add("tormozit.early");
                    woven.setBytes(writer.toByteArray());
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static boolean isCandidate(IResourceDescription description, URI module, QualifiedName importedName,
            Set<?> excluded)
        {
            if (excluded.contains(description))
                return false;
            if (module.equals(description.getURI().trimFragment()))
                return true;
            for (var name : description.getImportedNames())
                if (importedName.equals(name))
                    return true;
            return false;
        }

        private static void collectSources(IResourceDescription description, TargetURIs targets, Set<URI> sources)
        {
            for (var reference : description.getReferenceDescriptions())
            {
                URI target = reference.getTargetEObjectUri();
                URI source = reference.getSourceEObjectUri();
                if (targets.contains(target) && !source.path().equals(target.path()))
                    sources.add(source);
            }
        }

        private static final class Scan implements Iterator<IResourceDescription>
        {
            private final Iterator<IResourceDescription> delegate;
            private final TargetURIs targets;
            private final URI module;
            private final Set<?> excluded;
            private final QualifiedName importedName;
            private final List<IResourceDescription> persistedCandidates = new ArrayList<>();
            private final Map<String, Set<Long>> candidateIds = new LinkedHashMap<>();
            private final boolean useIndex;
            private IResourceDescription persistedSample;
            private boolean finished;
            private boolean observationFailed;
            private boolean indexFailed;

            Scan(Iterator<IResourceDescription> delegate, TargetURIs targets, URI target, Set<?> excluded,
                QualifiedName importedName)
            {
                this.delegate = delegate;
                this.targets = targets;
                this.module = target.trimFragment();
                this.excluded = excluded;
                this.importedName = importedName;
                this.useIndex = indexVerified && !indexMismatch && module.isPlatformResource();
            }

            @Override
            public boolean hasNext()
            {
                boolean more = read(delegate::hasNext);
                if (!more && !finished && !useIndex)
                {
                    finished = true;
                    compare();
                }
                return more;
            }

            @Override
            public IResourceDescription next()
            {
                var description = read(delegate::next);
                if (useIndex || observationFailed || description == null)
                    return description;
                try
                {
                    if (PERSISTENT_DESCRIPTION.equals(description.getClass().getName()))
                    {
                        persistedSample = description;
                        if (isCandidate(description, module, importedName, excluded))
                            persistedCandidates.add(description);
                    }
                }
                catch (RuntimeException | LinkageError failure)
                {
                    observationFailed = true;
                }
                return description;
            }

            private <T> T read(Supplier<T> operation)
            {
                if (!useIndex)
                    return operation.get();
                var previous = PERSISTENT_SCAN.get();
                PERSISTENT_SCAN.set(this);
                try
                {
                    return operation.get();
                }
                finally
                {
                    if (previous == null)
                        PERSISTENT_SCAN.remove();
                    else
                        PERSISTENT_SCAN.set(previous);
                }
            }

            private boolean readCandidate(Object repository, long id, String project, Object namespace, Object transaction)
            {
                if (indexFailed || indexMismatch)
                    return true;
                try
                {
                    Set<Long> candidates = candidateIds.get(project);
                    if (candidates == null)
                    {
                        candidates = readCandidateIds(repository, project, namespace, transaction);
                        candidateIds.put(project, candidates);
                    }
                    return candidates.contains(id);
                }
                catch (ReflectiveOperationException | RuntimeException | LinkageError failure)
                {
                    indexFailed = true;
                    return true;
                }
            }

            private Set<Long> readCandidateIds(Object repository, String project, Object namespace, Object transaction)
                throws ReflectiveOperationException
            {
                ClassLoader loader = repository.getClass().getClassLoader();
                Class<?> transactionType = loader.loadClass("com._1c.g5.v8.bm.core.IBmPlatformTransaction");
                Class<?> namespaceType = loader.loadClass("com._1c.g5.v8.bm.core.IBmNamespace");
                Class<?> literals = loader.loadClass("com._1c.g5.v8.dt.bsl.model.BslIndexPackage$Literals");
                var importedNames = literals.getField("MODULE_RESOURCE_DESCRIPTION_INDEX__IMPORTED_NAMES").get(null);
                var find = transactionType.getMethod("getObjectsByAttributeValue", namespaceType, EAttribute.class,
                    Object.class);
                var getId = loader.loadClass("com._1c.g5.v8.bm.core.IBmObject").getMethod("bmGetId");
                var evict = transactionType.getMethod("evict", namespaceType, long.class);
                var ids = new HashSet<Long>();
                var candidates = (Iterator<?>)find.invoke(transaction, namespace, importedNames, importedName.toString());
                while (candidates.hasNext())
                {
                    long id = (long)getId.invoke(candidates.next());
                    ids.add(id);
                    evict.invoke(transaction, namespace, id);
                }
                if (project.equals(URI.decode(module.segment(1))))
                {
                    // Свой ресурс штатный поиск рассматривает и без импорта.
                    var namingField = repository.getClass().getDeclaredField("namingService");
                    namingField.setAccessible(true);
                    Object naming = namingField.get(repository);
                    Class<?> service = loader.loadClass("com.e1c.g5.dt.core.api.naming.INamingService");
                    var indexClass = literals.getField("MODULE_RESOURCE_DESCRIPTION_INDEX").get(null);
                    String fqn = (String)service.getMethod("getDependentObjectFqnAsString", URI.class, EClass.class)
                        .invoke(naming, module, indexClass);
                    long localId = (long)transactionType.getMethod("getTopObjectIdByFqn", namespaceType, String.class)
                        .invoke(transaction, namespace, fqn);
                    if (localId <= 0)
                        throw new IllegalStateException("No persistent index entry for " + module);
                    ids.add(localId);
                }
                return ids;
            }

            private void compare()
            {
                if (observationFailed || persistedSample == null)
                    return;
                try
                {
                    var stockSources = new HashSet<URI>();
                    for (var description : persistedCandidates)
                        collectSources(description, targets, stockSources);

                    var repositoryField = persistedSample.getClass().getDeclaredField("repository");
                    repositoryField.setAccessible(true);
                    Object repository = repositoryField.get(persistedSample);
                    Class<?> type = repository.getClass();
                    Class<?> projectType = type.getClassLoader().loadClass("org.eclipse.core.resources.IProject");
                    var lookup = type.getMethod("getResourceDescriptionsByImportedName",
                        QualifiedName.class, projectType);
                    var projects = (List<?>)type.getMethod("getOpenProjects").invoke(repository);
                    var indexSources = new HashSet<URI>();
                    for (Object project : projects)
                        for (Object result : (Iterable<?>)lookup.invoke(repository, importedName, project))
                        {
                            var description = (IResourceDescription)result;
                            if (isCandidate(description, module, importedName, excluded))
                                collectSources(description, targets, indexSources);
                        }
                    // При ускорении остаётся порядок штатного итератора, а не порядок выдачи индекса.
                    if (stockSources.equals(indexSources))
                        indexVerified = true;
                    else
                        indexMismatch = true;
                }
                catch (ReflectiveOperationException | RuntimeException | LinkageError failure)
                {
                    // При невозможности сравнить выборки используется штатный поиск.
                }
            }
        }
    }

    /** Точка входа из BslBmReferenceFinder при переборе описаний ресурсов. */
    public static Iterable<IResourceDescription> observeServerCallReferences(Iterable<IResourceDescription> stock,
        TargetURIs targets, URI target, Set<?> excluded, Object acceptor, QualifiedName importedName)
    {
        if (acceptor == null || !CommonModuleServerCallDiagnostics.CHECK_ACCEPTOR.equals(acceptor.getClass().getName()))
            return stock;
        var bundle = org.osgi.framework.FrameworkUtil.getBundle(acceptor.getClass());
        if (bundle == null || !CommonModuleServerCallDiagnostics.CHECK_VERSION.equals(bundle.getVersion().toString()))
            return stock;
        return () -> new CommonModuleServerCallDiagnostics.Scan(stock.iterator(), targets, target, excluded, importedName);
    }

    /**
     * check 6.0.100.v202605050943 {@code CheckExecutor}: собственное время каждой проверки, сумма по
     * всем потокам. Три вызова {@code ICheck.check} заменены вызовом добавленного статического
     * метода, который зовёт тот же {@code check} между {@code .begin} и {@code .end}. Основной бандл
     * читает суммы из {@code .totals} ({проверка → нс}) до и после пересчёта. Монитор проверки
     * перед вызовом проходит через функцию {@code .monitor} (проверка, монитор) → монитор: основной
     * бандл откладывает свои проверки, пока UI ждёт поток проверки; по умолчанию монитор тот же.
     */
    private static final class CheckDurations implements WeavingHook
    {
        static final String CALLBACK = "tormozit.checkDuration"; //$NON-NLS-1$
        private static final String TARGET = "com.e1c.g5.v8.dt.internal.check.CheckExecutor"; //$NON-NLS-1$
        private static final String CHECK = "com/e1c/g5/v8/dt/check/ICheck"; //$NON-NLS-1$
        private static final String CHECK_DESCRIPTOR = "(Ljava/lang/Object;Lcom/e1c/g5/v8/dt/check/ICheckResultAcceptor;" //$NON-NLS-1$
            + "Lcom/e1c/g5/v8/dt/check/ICheckParameters;Ljava/lang/Object;Lorg/eclipse/core/runtime/IProgressMonitor;)V"; //$NON-NLS-1$
        private static final String WRAPPER = "tormozit$timedCheck"; //$NON-NLS-1$
        private static final String WRAPPER_DESCRIPTOR = "(L" + CHECK + ";" + CHECK_DESCRIPTOR.substring(1); //$NON-NLS-1$ //$NON-NLS-2$
        private static final int MAX_DEPTH = 64;

        private final Map<Object, java.util.concurrent.atomic.LongAdder> totals =
            new java.util.concurrent.ConcurrentHashMap<>();
        private final ThreadLocal<Calls> calls = ThreadLocal.withInitial(Calls::new);

        /** Идущие вызовы потока: вложенная проверка вычитается из собственного времени внешней. */
        private static final class Calls
        {
            final Object[] checks = new Object[MAX_DEPTH];
            final long[] starts = new long[MAX_DEPTH];
            final long[] nested = new long[MAX_DEPTH];
            int depth;
        }

        static void install(BundleContext context)
        {
            var hook = new CheckDurations();
            System.getProperties().put(CALLBACK + ".begin", (Consumer<Object>) hook::begin); //$NON-NLS-1$
            System.getProperties().put(CALLBACK + ".end", (Consumer<Object>) hook::end); //$NON-NLS-1$
            System.getProperties().put(CALLBACK + ".totals", //$NON-NLS-1$
                (java.util.function.Supplier<Map<Object, Long>>) hook::totals);
            System.getProperties().put(CALLBACK + ".monitor", //$NON-NLS-1$
                (BiFunction<Object, Object, Object>) (check, monitor) -> monitor);
            context.registerService(WeavingHook.class, hook, null);
        }

        private void begin(Object check)
        {
            Calls stack = calls.get();
            // Переполнение — только от исключений, пропустивших .end: начать заново
            if (stack.depth >= MAX_DEPTH)
                stack.depth = 0;
            stack.checks[stack.depth] = check;
            stack.nested[stack.depth] = 0;
            stack.starts[stack.depth++] = System.nanoTime();
        }

        private void end(Object check)
        {
            long now = System.nanoTime();
            Calls stack = calls.get();
            while (stack.depth > 0)
            {
                int top = --stack.depth;
                Object current = stack.checks[top];
                stack.checks[top] = null;
                if (current != check)
                    continue;
                long elapsed = now - stack.starts[top];
                totals.computeIfAbsent(check, key -> new java.util.concurrent.atomic.LongAdder())
                    .add(elapsed - stack.nested[top]);
                if (top > 0)
                    stack.nested[top - 1] += elapsed;
                return;
            }
        }

        private Map<Object, Long> totals()
        {
            Map<Object, Long> copy = new java.util.HashMap<>();
            totals.forEach((check, nanos) -> copy.put(check, Long.valueOf(nanos.sum())));
            return copy;
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            String owner = TARGET.replace('.', '/');
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replaced = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc,
                        String signature, String[] exceptions)
                    {
                        return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions))
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String called, String calledName,
                                String calledDescriptor, boolean isInterface)
                            {
                                if (opcode != Opcodes.INVOKEINTERFACE || !CHECK.equals(called)
                                    || !"check".equals(calledName) || !CHECK_DESCRIPTOR.equals(calledDescriptor)) //$NON-NLS-1$
                                {
                                    super.visitMethodInsn(opcode, called, calledName, calledDescriptor, isInterface);
                                    return;
                                }
                                // Стек тот же: проверка и пять аргументов -> пусто
                                replaced[0]++;
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, WRAPPER, WRAPPER_DESCRIPTOR, false);
                            }
                        };
                    }

                    @Override
                    public void visitEnd()
                    {
                        if (replaced[0] > 0)
                            emitWrapper(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                                WRAPPER, WRAPPER_DESCRIPTOR, null, null));
                        super.visitEnd();
                    }
                }, 0);
                if (replaced[0] == 3)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", replaced[0] == 3 //$NON-NLS-1$
                    ? "woven" : "skipped: check calls=" + replaced[0]); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /** {@code monitor = .monitor(check, monitor); begin(check); try { check.check(…); } finally { end(check); }} */
        private static void emitWrapper(MethodVisitor mv)
        {
            Label start = new Label();
            Label done = new Label();
            Label failed = new Label();
            mv.visitCode();
            mv.visitTryCatchBlock(start, done, failed, null);
            EarlyWeaving.emitGetProperty(mv, CALLBACK + ".monitor", "java/util/function/BiFunction"); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 5);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/core/runtime/IProgressMonitor"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ASTORE, 5);
            emitCallback(mv, ".begin"); //$NON-NLS-1$
            mv.visitLabel(start);
            for (int i = 0; i < 6; i++)
                mv.visitVarInsn(Opcodes.ALOAD, i);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, CHECK, "check", CHECK_DESCRIPTOR, true); //$NON-NLS-1$
            mv.visitLabel(done);
            emitCallback(mv, ".end"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(failed);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] {"java/lang/Throwable"}); //$NON-NLS-1$
            emitCallback(mv, ".end"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.ATHROW);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitCallback(MethodVisitor mv, String suffix)
        {
            EarlyWeaving.emitGetProperty(mv, CALLBACK + suffix, "java/util/function/Consumer"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
        }
    }

    /**
     * «Стоп» у задания производных данных в панели «Состояние» (derived 17.0.200.v202605050943,
     * check 6.0.100.v202605050943). Штатно {@code DerivedDataProgressReporter$ProgressIndicatingJob} —
     * только индикатор: отмену он никому не передаёт, и очередь дорабатывает. Отмена индикатора
     * пользователем (не из самого {@code DerivedDataProgressReporter}) останавливает его сегмент для
     * модели проекта: идущим расчётам проверок отменяется монитор задачи (с ним — транзакция BM), а
     * объекты, дошедшие до {@code compute}, не считаются и уходят в отложенные Комфорта — то же
     * предложение «Запустить», что у шлюза {@code MassChanges}. Монитор пропущенного объекта не
     * отменяется: отменённый {@code WorkerManager$TaskProcessor} не помечает рассчитанным, и конвейер
     * ставит объект в очередь снова. Открытые в редакторах объекты считаются, как в шлюзе.
     * Остановка снимается ручным запуском проекта, полным пересчётом и тишиной {@link #QUIET_END_MS}.
     */
    private static final class DerivedCheckCancellation implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.derivedCancel"; //$NON-NLS-1$
        private static final String REPORTER = "com._1c.g5.v8.internal.derived.DerivedDataProgressReporter"; //$NON-NLS-1$
        private static final String JOB = REPORTER + "$ProgressIndicatingJob"; //$NON-NLS-1$
        private static final List<String> COMPUTERS = List.of(
            "com.e1c.g5.v8.dt.internal.check.derived.LanguageCheckDerivedDataComputer", //$NON-NLS-1$
            "com.e1c.g5.v8.dt.internal.check.derived.ModelCheckDerivedDataComputer"); //$NON-NLS-1$
        private static final String COMPUTE_DESCRIPTOR = "(Lcom/_1c/g5/v8/derived/context/IObjectDerivedDataContext;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/bm/integration/IBmModel;Lorg/eclipse/core/runtime/IProgressMonitor;)V"; //$NON-NLS-1$
        private static final String SCHEDULE_JOB_DESCRIPTOR =
            "(Ljava/lang/String;Lcom/_1c/g5/v8/derived/pipeline/PipelineSegmentStatus;)V"; //$NON-NLS-1$
        /** Пропущенные объекты отдаются в отложенные, когда перестают приходить. */
        private static final long QUIET_FLUSH_MS = 2_000L;
        /**
         * Остановка кончается, когда объекты сегмента долго не приходят: очередь иссякла. Отменённые
         * идущие расчёты возвращаются в очередь не сразу — в первом прогоне через 11 с.
         */
        private static final long QUIET_END_MS = 30_000L;
        private static final String STOP_REASON = "проверка остановлена пользователем"; //$NON-NLS-1$

        static volatile DerivedCheckCancellation instance;

        private static final class Stop
        {
            final Object project;
            final java.util.Set<String> segments = java.util.concurrent.ConcurrentHashMap.newKeySet();
            /** «сегмент\nобъект» → {идентификатор объекта, EClass, сегмент, класс контекста}. */
            final Map<String, Object[]> skipped = new java.util.LinkedHashMap<>();
            volatile long last = System.currentTimeMillis();

            Stop(Object project)
            {
                this.project = project;
            }
        }

        private final BundleContext context;
        /** Индикатор → {менеджер производных данных, сегмент}. */
        private final Map<Object, Object[]> jobs = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        /** Модель проекта → остановка. */
        private final Map<Object, Stop> stops = new java.util.concurrent.ConcurrentHashMap<>();
        /** Менеджер производных данных → {модель, IProject} (находится при «Стоп»). */
        private final Map<Object, Object[]> models = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        /** Модель → сегмент → мониторы начатых расчётов. Монитор свой у каждой задачи; ссылки слабые. */
        private final Map<Object, Map<String, java.util.Set<Object>>> running =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
        private final Map<String, java.lang.reflect.Method> methods = new java.util.concurrent.ConcurrentHashMap<>();
        private java.util.concurrent.ScheduledExecutorService timer;

        private DerivedCheckCancellation(BundleContext context)
        {
            this.context = context;
        }

        static void install(BundleContext context)
        {
            var hook = new DerivedCheckCancellation(context);
            System.getProperties().put(CALLBACK + ".job", (Consumer<Object[]>) hook::registerJob); //$NON-NLS-1$
            System.getProperties().put(CALLBACK + ".canceling", (Consumer<Object[]>) hook::canceling); //$NON-NLS-1$
            System.getProperties().put(CALLBACK + ".gate", (Function<Object[], Object>) hook::gate); //$NON-NLS-1$
            instance = hook;
            context.registerService(WeavingHook.class, hook, null);
        }

        /** {индикатор, менеджер, сегмент}. */
        private void registerJob(Object[] args)
        {
            jobs.put(args[0], new Object[] {args[1], args[2]});
        }

        /** {индикатор}: {@code canceling()} индикатора — из панели «Состояние» или из самого отчётчика. */
        private void canceling(Object[] args)
        {
            try
            {
                Object job = args[0];
                String internal = reporterCaller();
                Object[] info = jobs.get(job);
                if (internal != null || info == null)
                    return;
                Object[] target = modelOf(info[0]);
                if (target == null)
                    return;
                Object model = target[0];
                String segment = (String) info[1];
                Stop stop = stops.computeIfAbsent(model, key -> new Stop(target[1]));
                stop.segments.add(segment);
                stop.last = System.currentTimeMillis();
                startTimer();
                List<Object> monitors = new java.util.ArrayList<>();
                Map<String, java.util.Set<Object>> bySegment = running.get(model);
                java.util.Set<Object> started = bySegment != null ? bySegment.get(segment) : null;
                if (started != null)
                    synchronized (started)
                    {
                        monitors.addAll(started);
                        started.clear();
                    }
                for (Object monitor : monitors)
                    cancel(monitor);
            }
            catch (Throwable failure)
            {
            }
        }

        /**
         * {контекст, модель, монитор} на входе {@code compute} вычислителя проверок.
         *
         * @return {@code TRUE} — сегмент остановлен: объект отложен, расчёт пропускается
         */
        private Object gate(Object[] args)
        {
            try
            {
                Object derivedContext = args[0];
                Object model = args[1];
                String segment = (String) call(derivedContext, "getSegmentId"); //$NON-NLS-1$
                Stop stop = stops.get(model);
                if (stop != null && stop.segments.contains(segment))
                {
                    Object objectId = call(derivedContext, "getObjectId"); //$NON-NLS-1$
                    // Открытое в редакторе считается и при остановке — как в шлюзе MassChanges
                    if (objectId != null && !CheckRecomputeNotifications.MassChanges.test(
                        CheckRecomputeNotifications.MassChanges.OPEN, objectId))
                    {
                        synchronized (stop)
                        {
                            stop.skipped.putIfAbsent(segment + '\n' + objectId, new Object[] {objectId,
                                call(derivedContext, "getEClass"), segment, derivedContext.getClass()}); //$NON-NLS-1$
                        }
                        stop.last = System.currentTimeMillis();
                        return Boolean.TRUE;
                    }
                }
                running.computeIfAbsent(model, key -> new java.util.concurrent.ConcurrentHashMap<>())
                    .computeIfAbsent(segment,
                        key -> java.util.Collections.synchronizedSet(
                            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>())))
                    .add(args[2]);
            }
            catch (Throwable failure)
            {
            }
            return Boolean.FALSE;
        }

        /** Ручной запуск проекта (шлюз {@code MassChanges}): остановка проекта снимается. */
        void resume(Object project)
        {
            if (stops.isEmpty() || project == null)
                return;
            for (var entry : stops.entrySet())
                if (project.equals(entry.getValue().project) && stops.remove(entry.getKey(), entry.getValue()))
                    end(entry.getValue(), "manual"); //$NON-NLS-1$
        }

        /** Полный пересчёт: остановки больше не действуют. */
        void reset(String reason)
        {
            for (var entry : stops.entrySet())
                if (stops.remove(entry.getKey(), entry.getValue()))
                    end(entry.getValue(), reason);
        }

        private void end(Stop stop, String reason)
        {
            flush(stop);
        }

        private synchronized void startTimer()
        {
            if (timer != null)
                return;
            timer = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(runnable ->
            {
                Thread thread = new Thread(runnable, "Комфорт: остановленные проверки"); //$NON-NLS-1$
                thread.setDaemon(true);
                return thread;
            });
            timer.scheduleWithFixedDelay(this::tick, 1, 1, java.util.concurrent.TimeUnit.SECONDS);
        }

        private void tick()
        {
            try
            {
                long now = System.currentTimeMillis();
                for (var entry : stops.entrySet())
                {
                    Stop stop = entry.getValue();
                    long quiet = now - stop.last;
                    if (quiet >= QUIET_END_MS)
                    {
                        if (stops.remove(entry.getKey(), stop))
                            end(stop, "quiet"); //$NON-NLS-1$
                    }
                    else if (quiet >= QUIET_FLUSH_MS)
                        flush(stop);
                }
            }
            catch (Throwable failure)
            {
            }
        }

        /** Пропущенные объекты — в отложенные основного бандла с предложением «Запустить». */
        private void flush(Stop stop)
        {
            List<Object[]> entries;
            synchronized (stop)
            {
                if (stop.skipped.isEmpty())
                    return;
                entries = List.copyOf(stop.skipped.values());
                stop.skipped.clear();
            }
            CheckRecomputeNotifications notifications = CheckRecomputeNotifications.instance;
            if (notifications != null && stop.project != null)
                notifications.publish(new Object[] {CheckRecomputeNotifications.PREFIX + "user-stop; project=" //$NON-NLS-1$
                    + stop.project + "; contexts=" + entries.size(), STOP_REASON, //$NON-NLS-1$
                    Long.valueOf(System.currentTimeMillis()), stop.project, entries, Boolean.FALSE});
        }

        /** Метод {@code DerivedDataProgressReporter}, из которого идёт отмена, или {@code null} — отменил пользователь. */
        private static String reporterCaller()
        {
            return StackWalker.getInstance().walk(frames -> frames
                .filter(frame -> REPORTER.equals(frame.getClassName()))
                .map(StackWalker.StackFrame::getMethodName)
                .findFirst().orElse(null));
        }

        private void cancel(Object monitor) throws ReflectiveOperationException
        {
            java.lang.reflect.Method method = method(monitor.getClass(), "setCanceled", boolean.class); //$NON-NLS-1$
            method.invoke(monitor, Boolean.TRUE);
        }

        private Object call(Object target, String name) throws ReflectiveOperationException
        {
            return method(target.getClass(), name).invoke(target);
        }

        private java.lang.reflect.Method method(Class<?> type, String name, Class<?>... parameters)
            throws ReflectiveOperationException
        {
            String key = type.getName() + '#' + name;
            java.lang.reflect.Method method = methods.get(key);
            if (method == null)
            {
                method = type.getMethod(name, parameters);
                method.setAccessible(true);
                methods.put(key, method);
            }
            return method;
        }

        /** {Модель BM, IProject} проекта менеджера производных данных: {@code getSupplierId} — ID проекта EDT. */
        private Object[] modelOf(Object manager)
        {
            Object[] known = models.get(manager);
            if (known != null)
                return known;
            var projects = context.getServiceReference("com._1c.g5.v8.dt.core.platform.IDtProjectManager"); //$NON-NLS-1$
            var bmModels = context.getServiceReference("com._1c.g5.v8.dt.core.platform.IBmModelManager"); //$NON-NLS-1$
            if (projects == null || bmModels == null)
            {
                return null;
            }
            try
            {
                Object projectService = context.getService(projects);
                Object modelService = context.getService(bmModels);
                String projectId = (String) call(manager, "getSupplierId"); //$NON-NLS-1$
                ClassLoader loader = projectService.getClass().getClassLoader();
                Class<?> projectApi = Class.forName("com._1c.g5.v8.dt.core.platform.IDtProjectManager", false, loader); //$NON-NLS-1$
                Object project = projectApi.getMethod("getDtProject", String.class).invoke(projectService, projectId); //$NON-NLS-1$
                if (project == null)
                    return null;
                Class<?> modelApi = Class.forName("com._1c.g5.v8.dt.core.platform.IBmModelManager", false, //$NON-NLS-1$
                    modelService.getClass().getClassLoader());
                Class<?> dtProject = Class.forName("com._1c.g5.v8.dt.core.platform.IDtProject", false, loader); //$NON-NLS-1$
                Object model = modelApi.getMethod("getModel", dtProject).invoke(modelService, project); //$NON-NLS-1$
                Object workspaceProject = dtProject.getMethod("getWorkspaceProject").invoke(project); //$NON-NLS-1$
                if (model == null)
                    return null;
                Object[] target = {model, workspaceProject};
                models.put(manager, target);
                return target;
            }
            catch (ReflectiveOperationException | RuntimeException failure)
            {
                return null;
            }
            finally
            {
                context.ungetService(projects);
                context.ungetService(bmModels);
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            String name = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING
                || !(REPORTER.equals(name) || JOB.equals(name) || COMPUTERS.contains(name)))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] points = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String method, String desc,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor original = super.visitMethod(access, method, desc, signature, exceptions);
                        if ((access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0)
                            return original;
                        if (REPORTER.equals(name) && "scheduleJob".equals(method) && SCHEDULE_JOB_DESCRIPTOR.equals(desc)) //$NON-NLS-1$
                            return new MethodVisitor(Opcodes.ASM9, original)
                            {
                                @Override
                                public void visitMethodInsn(int opcode, String owner, String called, String descriptor,
                                    boolean isInterface)
                                {
                                    if (opcode == Opcodes.INVOKEVIRTUAL && JOB.replace('.', '/').equals(owner)
                                        && "schedule".equals(called) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                    {
                                        points[0]++;
                                        // Стек: индикатор → индикатор, {индикатор, менеджер, сегмент} → accept.
                                        super.visitInsn(Opcodes.DUP);
                                        super.visitLdcInsn(3);
                                        super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                        super.visitInsn(Opcodes.DUP_X1);
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitLdcInsn(0);
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitInsn(Opcodes.AASTORE);
                                        super.visitInsn(Opcodes.DUP);
                                        super.visitLdcInsn(1);
                                        super.visitVarInsn(Opcodes.ALOAD, 0);
                                        super.visitFieldInsn(Opcodes.GETFIELD, REPORTER.replace('.', '/'),
                                            "derivedDataStatusManager", "Lcom/_1c/g5/v8/derived/IDerivedDataManager;"); //$NON-NLS-1$ //$NON-NLS-2$
                                        super.visitInsn(Opcodes.AASTORE);
                                        super.visitInsn(Opcodes.DUP);
                                        super.visitLdcInsn(2);
                                        super.visitVarInsn(Opcodes.ALOAD, 1);
                                        super.visitInsn(Opcodes.AASTORE);
                                        EarlyWeaving.emitGetProperty(this, CALLBACK + ".job", "java/util/function/Consumer"); //$NON-NLS-1$ //$NON-NLS-2$
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", //$NON-NLS-1$
                                            "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
                                    }
                                    super.visitMethodInsn(opcode, owner, called, descriptor, isInterface);
                                }
                            };
                        if (JOB.equals(name) && "canceling".equals(method) && "()V".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            return new MethodVisitor(Opcodes.ASM9, original)
                            {
                                @Override
                                public void visitCode()
                                {
                                    super.visitCode();
                                    points[0]++;
                                    EarlyWeaving.emitGetProperty(this, CALLBACK + ".canceling", "java/util/function/Consumer"); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitLdcInsn(1);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(0);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", //$NON-NLS-1$
                                        "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
                                }
                            };
                        if (COMPUTERS.contains(name) && "compute".equals(method) && COMPUTE_DESCRIPTOR.equals(desc)) //$NON-NLS-1$
                            return new MethodVisitor(Opcodes.ASM9, original)
                            {
                                @Override
                                public void visitCode()
                                {
                                    super.visitCode();
                                    points[0]++;
                                    EarlyWeaving.emitGetProperty(this, CALLBACK + ".gate", "java/util/function/Function"); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitLdcInsn(3);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    for (int i = 0; i < 3; i++)
                                    {
                                        super.visitInsn(Opcodes.DUP);
                                        super.visitLdcInsn(i);
                                        super.visitVarInsn(Opcodes.ALOAD, i + 1);
                                        super.visitInsn(Opcodes.AASTORE);
                                    }
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", //$NON-NLS-1$
                                        "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", //$NON-NLS-1$ //$NON-NLS-2$
                                        "()Z", false); //$NON-NLS-1$
                                    Label proceed = new Label();
                                    super.visitJumpInsn(Opcodes.IFEQ, proceed);
                                    super.visitInsn(Opcodes.RETURN);
                                    super.visitLabel(proceed);
                                    // Локальные — только параметры, как на входе; NOP не даёт кадру совпасть с кадром исходного кода.
                                    super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                                    super.visitInsn(Opcodes.NOP);
                                }
                            };
                        return original;
                    }
                }, 0);
                // В каждом классе — ровно одна точка: schedule() в scheduleJob, вход canceling(), вход compute.
                if (points[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }


    /**
     * derived 17.0.200.v202605050943: scheduleJob берёт имя сегмента без проекта.
     * Меняем только подпись создаваемого Job; getSupplierId менеджера — ID проекта EDT.
     */
    private static final class DerivedProgressWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.internal.derived.DerivedDataProgressReporter"; //$NON-NLS-1$
        private static final String JOB = TARGET + "$ProgressIndicatingJob";
        private static final String CALLBACK = "tormozit.derivedProgress.projectName"; //$NON-NLS-1$
        private static final String PROJECT_MANAGER =
            "com._1c.g5.v8.dt.core.platform.IDtProjectManager"; //$NON-NLS-1$
        private final BundleContext context;

        private DerivedProgressWeaving(BundleContext context)
        {
            this.context = context;
        }

        static void install(BundleContext context)
        {
            var hook = new DerivedProgressWeaving(context);
            System.getProperties().put(CALLBACK,
                (BiFunction<Object, String, String>) hook::withProjectName);
            context.registerService(WeavingHook.class, hook, null);
        }

        private String withProjectName(Object manager, String title)
        {
            var reference = context.getServiceReference(PROJECT_MANAGER);
            if (reference == null)
                return title;
            try
            {
                Object service = context.getService(reference);
                if (service == null)
                    return title;
                String projectId = (String) manager.getClass().getMethod("getSupplierId").invoke(manager); //$NON-NLS-1$
                ClassLoader loader = service.getClass().getClassLoader();
                Class<?> api = Class.forName(PROJECT_MANAGER, false, loader);
                Object project = api.getMethod("getDtProject", String.class).invoke(service, projectId); //$NON-NLS-1$
                if (project == null)
                    return title;
                Class<?> projectApi = Class.forName(
                    "com._1c.g5.v8.dt.core.platform.IDtProject", false, loader); //$NON-NLS-1$
                // getDtProjects возвращает активные контексты; внешние библиотеки не считаем проектами РМ.
                Collection<?> projects = (Collection<?>) api.getMethod("getDtProjects").invoke(service); //$NON-NLS-1$
                var workspaceProject = projectApi.getMethod("getWorkspaceProject"); //$NON-NLS-1$
                int activeProjects = 0;
                for (Object candidate : projects)
                {
                    if (workspaceProject.invoke(candidate) != null && ++activeProjects > 1)
                        break;
                }
                if (activeProjects <= 1)
                    return title;
                String name = (String) projectApi.getMethod("getName").invoke(project); //$NON-NLS-1$
                return name == null || name.isBlank() ? title : title + " (" + name + ")"; //$NON-NLS-1$
            }
            catch (ReflectiveOperationException | RuntimeException failure)
            {
                System.setProperty(CALLBACK + ".status", "name failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
                return title;
            }
            finally
            {
                context.ungetService(reference);
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            if (JOB.equals(woven.getClassName()))
            {
                weaveProgressJob(woven);
                return;
            }
            if (!TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] calls = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc,
                        String signature, String[] exceptions)
                    {
                        var original = super.visitMethod(access, name, desc, signature, exceptions);
                        if (!name.equals("scheduleJob") || !desc.equals( //$NON-NLS-1$
                            "(Ljava/lang/String;Lcom/_1c/g5/v8/derived/pipeline/PipelineSegmentStatus;)V")) //$NON-NLS-1$
                            return original;

                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                                if (opcode != Opcodes.INVOKEINTERFACE || !owner.equals(
                                    "com/_1c/g5/v8/internal/derived/IComputationTaskManager") //$NON-NLS-1$
                                    || !method.equals("getSegmentName") //$NON-NLS-1$
                                    || !descriptor.equals("(Ljava/lang/String;)Ljava/lang/String;")) //$NON-NLS-1$
                                    return;
                                // Стек: аргументы конструктора Job, title -> callback, manager, title.
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, TARGET.replace('.', '/'),
                                    "derivedDataStatusManager", "Lcom/_1c/g5/v8/derived/IDerivedDataManager;"); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
                                calls[0]++;
                            }
                        };
                    }
                }, 0);
                boolean applied = calls[0] == 1;
                if (applied)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", applied //$NON-NLS-1$
                    ? "woven" : "skipped: name=" + calls[0]); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private void weaveProgressJob(WovenClass woven)
        {
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                String job = reader.getClassName();
                int[] sites = new int[2];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        var visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        boolean run = "run".equals(name) && "(Lorg/eclipse/core/runtime/IProgressMonitor;)Lorg/eclipse/core/runtime/IStatus;"
                            .equals(descriptor);
                        if (!run)
                            return visitor;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEINTERFACE
                                    && "org/eclipse/core/runtime/IProgressMonitor".equals(owner)
                                    && "done".equals(method) && "()V".equals(descriptor))
                                    sites[1]++;
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }

                            @Override public void visitFieldInsn(int opcode, String owner, String field, String desc)
                            {
                                if (opcode == Opcodes.PUTFIELD && job.equals(owner) && "worked".equals(field)
                                    && "I".equals(desc))
                                {
                                    // worked хранит объём, уже переданный монитору. Пересчитать дельту из того же снимка.
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, job, "worked", "I");
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, job, "overallPartCount", "I");
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                        "reportedDerivedWork", "(III)I", false);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, job, "worked", "I");
                                    super.visitInsn(Opcodes.ISUB);
                                    super.visitVarInsn(Opcodes.ISTORE, 2);
                                    sites[0]++;
                                }
                                super.visitFieldInsn(opcode, owner, field, desc);
                            }
                        };
                    }
                }, 0);
                if (sites[0] != 1 || sites[1] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /** Повторная постановка задачи может уменьшить оценку выполненного объёма за этот проход. */
    public static int reportedDerivedWork(int computed, int reported, int total)
    {
        // Последнюю единицу передаёт done(): очередь может измениться между проверкой и чтением остатка.
        int lastInProgress = Math.max(total, 1) - 1;
        return Math.max(reported, Math.min(lastInProgress, computed));
    }

    /**
     * EDT core 26.0.1.v202605050943: DtRestorationJob.attemptToRestore останавливает все проекты
     * через DELETE, затем запускает CLEAN_IMPORT. Applications 6.0.0.v202605050943 воспринимает
     * DELETE как настоящее удаление приложений. При восстановлении оставляем только cleanup:
     * фоновой задаче сразу передаётся false, поэтому после перезапуска модели она не удалит привязки.
     */
    private static final class ApplicationRestorationWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.applicationRestoration.shouldDelete";
        private static final String TARGET = "com.e1c.g5.dt.internal.applications.ApplicationManager";
        private static final String CLEANER = TARGET.replace('.', '/') + "$AsynchronousApplicationCleaner";
        private static final String CLEANUP_DESC = "(Lorg/eclipse/core/resources/IProject;Z)V";
        private static final StackWalker WALKER = StackWalker.getInstance();

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (Function<Boolean, Boolean>) ApplicationRestorationWeaving::shouldDelete);
            context.registerService(WeavingHook.class, new ApplicationRestorationWeaving(), null);
        }

        private static boolean shouldDelete(boolean requested)
        {
            if (!requested)
                return false;
            // stopProject -> stopContext -> onProjectStorageClosing выполняются синхронно.
            // Проверяем инициатора до Job.schedule(): в фоновой задаче этого стека уже нет.
            boolean restoration = WALKER.walk(frames -> frames.anyMatch(frame -> frame.getClassName()
                .equals("com._1c.g5.v8.dt.core.lifecycle.DtRestorationJob")
                && frame.getMethodName().equals("attemptToRestore")));
            if (restoration)
                diagnostic("preserve applications during DtRestorationJob; shouldDelete=false", null);
            return !restoration;
        }

        private static void diagnostic(String text, Throwable failure)
        {
            Object callback = System.getProperties().get(ApplicationResetDiagnostics.CALLBACK);
            if (callback instanceof Consumer<?> consumer)
            {
                @SuppressWarnings("unchecked")
                Consumer<Object[]> sink = (Consumer<Object[]>) consumer;
                sink.accept(new Object[] {"APPLICATION RESTORATION " + text, failure});
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] calls = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc,
                        String signature, String[] exceptions)
                    {
                        var original = super.visitMethod(access, name, desc, signature, exceptions);
                        if (!name.equals("onProjectStorageClosing") || !desc.equals(
                            "(Lcom/_1c/g5/v8/dt/core/lifecycle/ProjectContext;)V"))
                            return original;
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && owner.equals(CLEANER)
                                    && method.equals("cleanupProjectApplications") && descriptor.equals(CLEANUP_DESC))
                                {
                                    // Стек cleaner, project, boolean; остальные аргументы сохраняются.
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf",
                                        "(Z)Ljava/lang/Boolean;", false);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                        "()Ljava/util/Properties;", false);
                                    super.visitLdcInsn(CALLBACK);
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function");
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean");
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                    calls[0]++;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (calls[0] == 2)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                diagnostic("weave cleanup calls=" + calls[0] + "/2; "
                    + (calls[0] == 2 ? "OK" : "NOT APPLIED"), null);
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                diagnostic("NOT APPLIED", failure);
            }
        }
    }

    /** Временная диагностика потери привязок; включена до активации проектов, переживает перезапуск. */
    private static final class ApplicationResetDiagnostics implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.applicationReset.diagnostic";
        private static final String CORE = "com._1c.g5.v8.dt.";
        private static final String APPS = "com.e1c.g5.dt.internal.applications.ApplicationManager";
        private static final String BASES = CORE + "internal.platform.services.core.infobases.";
        private static final String LIFECYCLE = CORE + "internal.lifecycle.";
        private static final String CRITICAL =
            "com._1c.g5.v8.bm.core.internal.lifecycle.CriticalErrorHandler";
        private static final String RECOVERY = CORE + "internal.core.platform.RecoveryOrchestrator";
        // Согласованная диагностика сохраняется между запусками основного бандла.
        private static final java.nio.file.Path FILE = diagnosticPath("application-reset/diagnostic.log");
        private final FrameworkLog fallback;

        private ApplicationResetDiagnostics(BundleContext context)
        {
            var reference = context.getServiceReference(FrameworkLog.class);
            fallback = reference == null ? null : context.getService(reference);
        }

        static void install(BundleContext context)
        {
            var diagnostics = new ApplicationResetDiagnostics(context);
            System.getProperties().put(CALLBACK, (Consumer<Object[]>) diagnostics::record);
            diagnostics.write("SESSION pid=" + ProcessHandle.current().pid()
                + " workspace=" + System.getProperty("osgi.instance.area"));
            context.registerService(WeavingHook.class, diagnostics, null);
            diagnostics.snapshot();
        }

        private void snapshot()
        {
            try
            {
                String area = System.getProperty("osgi.instance.area");
                var projects = java.nio.file.Path.of(java.net.URI.create(area)).resolve(
                    ".metadata/.plugins/org.eclipse.core.resources/.projects");
                try (var directories = java.nio.file.Files.list(projects))
                {
                    for (var project : directories.toList())
                    {
                        var settings = project.resolve("com._1c.g5.v8.dt.platform.services.core");
                        if (!java.nio.file.Files.isDirectory(settings))
                            continue;
                        try (var files = java.nio.file.Files.walk(settings))
                        {
                            for (var file : files.filter(path -> path.getFileName().toString()
                                .equals("AssociationData.properties")).toList())
                                write("SNAPSHOT " + projects.relativize(file) + " "
                                    + java.nio.file.Files.readString(file).replace('\r', ' ').replace('\n', ' '));
                        }
                    }
                }
            }
            catch (Exception failure)
            {
                write("SNAPSHOT FAILED " + failure);
            }
        }

        private void record(Object[] args)
        {
            try
            {
                String event = String.valueOf(args[0]);
                var text = new StringBuilder(event);
                for (int i = 1; i < args.length; i++)
                {
                    text.append(" arg").append(i).append('=').append(args[i]);
                    if (args[i] instanceof Throwable error)
                    {
                        var stack = new java.io.StringWriter();
                        error.printStackTrace(new java.io.PrintWriter(stack));
                        text.append('\n').append(stack);
                    }
                }
                // Стек только редких запросов очистки/записи, а не каждого открытия проекта.
                if (event.endsWith(" enter") && (event.contains("cleanupProjectApplications")
                    || event.contains("dissociate") || event.contains("storeAssociationProperties")
                    || event.contains("onProjectStorageClosing") || event.contains("reportFatalError")))
                    for (var frame : Thread.currentThread().getStackTrace())
                        if (!frame.getClassName().equals(Thread.class.getName())
                            && !frame.getClassName().equals(ApplicationResetDiagnostics.class.getName()))
                            text.append("\n  at ").append(frame);
                write(text.toString());
            }
            catch (Throwable failure)
            {
                write("RECORD FAILED " + failure);
            }
        }

        private synchronized void write(String text)
        {
            try
            {
                java.nio.file.Files.createDirectories(FILE.getParent());
                // Два файла по ~4 МБ: не обнулять на старте, не накапливать журнал без границ.
                if (java.nio.file.Files.exists(FILE) && java.nio.file.Files.size(FILE) >= 4 * 1024 * 1024)
                    java.nio.file.Files.move(FILE, FILE.resolveSibling("diagnostic.previous.log"),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                java.nio.file.Files.writeString(FILE, java.time.OffsetDateTime.now() + " ["
                    + Thread.currentThread().getName() + "] " + text + "\r\n",
                    java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
            }
            catch (Exception failure)
            {
                if (fallback != null)
                    try
                    {
                        fallback.log(new FrameworkLogEntry("tormozit.comfort.early", FrameworkLogEntry.ERROR,
                            0, "Application reset diagnostic write failed: " + text, 0, failure, null));
                    }
                    catch (Throwable ignored) { /* Отказ диагностики не прерывает EDT. */ }
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            String owner = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING || !(owner.equals(APPS)
                || owner.equals(APPS + "$AsynchronousApplicationCleaner")
                || owner.equals(BASES + "InfobaseAssociationManager")
                || owner.equals(BASES + "InfobaseProjectSettingsStore")
                || owner.equals(LIFECYCLE + "ServicesOrchestrator")
                || owner.equals(CORE + "lifecycle.LifecycleException")
                || owner.equals(CRITICAL) || owner.equals(RECOVERY)
                || owner.equals(LIFECYCLE + "LifecyclePlugin")))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] matches = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc,
                        String signature, String[] exceptions)
                    {
                        var original = super.visitMethod(access, name, desc, signature, exceptions);
                        String project = "Lorg/eclipse/core/resources/IProject;";
                        String context = "L" + CORE.replace('.', '/') + "core/lifecycle/ProjectContext;";
                        String association = "L" + BASES.replace('.', '/').replace("/internal/", "/")
                            + "InfobaseAssociationContext;";
                        String lifecycleContext = "Lcom/_1c/g5/v8/dt/lifecycle/ILifecycleContext;";
                        boolean selected = owner.equals(APPS) && name.equals("onProjectStorageClosing")
                            && desc.equals("(" + context + ")V")
                            || owner.equals(APPS + "$AsynchronousApplicationCleaner")
                                && name.equals("cleanupProjectApplications") && desc.equals("(" + project + "Z)V")
                            || owner.equals(BASES + "InfobaseAssociationManager") && name.equals("dissociate")
                                && desc.equals("(" + project
                                    + "Lcom/_1c/g5/v8/dt/platform/services/model/InfobaseReference;" + association + ")V")
                            || owner.equals(BASES + "InfobaseProjectSettingsStore")
                                && name.equals("storeAssociationProperties")
                                && desc.equals("(" + project + "Ljava/util/Map;" + association + ")V")
                            || owner.equals(LIFECYCLE + "ServicesOrchestrator")
                                && (name.equals("startServices") || name.equals("stopServices"))
                                && desc.equals("(" + lifecycleContext + "Lorg/eclipse/core/runtime/IProgressMonitor;)V")
                            || owner.equals(LIFECYCLE + "LifecyclePlugin") && name.equals("createErrorStatus")
                                && desc.equals("(Ljava/lang/String;Ljava/lang/Throwable;)Lorg/eclipse/core/runtime/IStatus;")
                            || owner.equals(CORE + "lifecycle.LifecycleException") && name.equals("<init>")
                                && desc.equals("(Ljava/lang/String;Ljava/lang/Throwable;)V")
                            || owner.equals(CRITICAL) && name.equals("handleCriticalError")
                                && desc.equals("(Ljava/lang/Exception;)V")
                            || owner.equals(RECOVERY) && name.equals("reportFatalError") && desc.equals("()V");
                        if (!selected)
                            return original;
                        matches[0]++;
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            private void emit(String phase)
                            {
                                var types = org.objectweb.asm.Type.getArgumentTypes(desc);
                                boolean stop = name.equals("onProjectStorageClosing");
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                    "()Ljava/util/Properties;", false);
                                super.visitLdcInsn(CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
                                super.visitLdcInsn(types.length + (stop ? 2 : 1));
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitLdcInsn(owner.substring(owner.lastIndexOf('.') + 1) + "." + name + phase);
                                super.visitInsn(Opcodes.AASTORE);
                                int local = (access & Opcodes.ACC_STATIC) == 0 ? 1 : 0;
                                for (int i = 0; i < types.length; i++)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(i + 1);
                                    super.visitVarInsn(types[i].getOpcode(Opcodes.ILOAD), local);
                                    if (types[i].getSort() == org.objectweb.asm.Type.BOOLEAN)
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf",
                                            "(Z)Ljava/lang/Boolean;", false);
                                    super.visitInsn(Opcodes.AASTORE);
                                    local += types[i].getSize();
                                }
                                if (stop)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(types.length + 1);
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                                        CORE.replace('.', '/') + "core/lifecycle/ProjectContext", "getStopType",
                                        "()Lcom/_1c/g5/v8/dt/core/lifecycle/ProjectStopType;", false);
                                    super.visitInsn(Opcodes.AASTORE);
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer",
                                    "accept", "(Ljava/lang/Object;)V", true);
                            }

                            @Override public void visitCode()
                            {
                                super.visitCode();
                                emit(" enter");
                            }

                            @Override public void visitInsn(int opcode)
                            {
                                if ((opcode == Opcodes.RETURN || opcode == Opcodes.ARETURN)
                                    && !name.equals("createErrorStatus") && !name.equals("<init>")
                                    && !name.equals("handleCriticalError"))
                                    emit(" returned");
                                super.visitInsn(opcode);
                            }
                        };
                    }
                }, 0);
                int expected = owner.equals(LIFECYCLE + "ServicesOrchestrator") ? 2 : 1;
                if (matches[0] == expected)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                write("WEAVE " + owner + " methods=" + matches[0] + "/" + expected
                    + (matches[0] == expected ? " OK" : " NOT APPLIED"));
            }
            catch (Throwable failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                record(new Object[] {"WEAVE FAILED " + owner, failure});
            }
        }
    }

    /**
     * EDT 22.0.0.v202605050943, com._1c.g5.v8.dt.bsl.ui:
     * BslReferenceSearchResult.accept убирает повторы только по URI источника.
     * Полнотекстовые вхождения одного комментария различаются selection, а не URI.
     * Основной бандл ставит функцию ключа; до его старта сохраняется штатный URI.
     */
    private static final class ReferenceSearchResultWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.bsl.ui.editor.findref.BslReferenceSearchResult"; //$NON-NLS-1$
        private static final String REFERENCE = "org/eclipse/xtext/resource/IReferenceDescription"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.referenceSearch.occurrenceKey"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object[], Object>) args -> args[1]);
            System.setProperty(CALLBACK + ".status", "registered"); //$NON-NLS-1$ //$NON-NLS-2$
            context.registerService(WeavingHook.class, new ReferenceSearchResultWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] transformed = transform(woven.getBytes());
                if (transformed != null)
                    woven.setBytes(transformed);
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(CALLBACK + ".status", transformed == null ? "bytecode differs" : "woven"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.setProperty(CALLBACK + ".status", "error " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static byte[] transform(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] replacements = {0};
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"accept".equals(name) || !("(L" + REFERENCE + ";)V").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        return delegate;
                    return new MethodVisitor(Opcodes.ASM9, delegate)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method,
                            String desc, boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            if (opcode != Opcodes.INVOKEINTERFACE || !REFERENCE.equals(owner)
                                || !"getSourceEObjectUri".equals(method) //$NON-NLS-1$
                                || !"()Lorg/eclipse/emf/common/util/URI;".equals(desc)) //$NON-NLS-1$
                                return;
                            // Стек: Set, URI → Set, Object[]{reference, URI} → Set, key.
                            super.visitInsn(Opcodes.ICONST_2);
                            super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.DUP_X1);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitInsn(Opcodes.ICONST_1);
                            super.visitInsn(Opcodes.SWAP);
                            super.visitInsn(Opcodes.AASTORE);
                            super.visitInsn(Opcodes.DUP);
                            super.visitInsn(Opcodes.ICONST_0);
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitInsn(Opcodes.AASTORE);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(CALLBACK);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            replacements[0]++;
                        }
                    };
                }
            }, 0);
            return replacements[0] == 1 ? writer.toByteArray() : null;
        }
    }

    /** Точка входа из BslBmReferenceFinder.MethodLocalElementReferenceFinder.doProcess. */
    public static boolean matchesLocalReferenceName(String targetName, String referenceName, Object target)
    {
        if (targetName != null)
            return targetName.equalsIgnoreCase(referenceName);
        return true;
    }

    /**
     * В bsl.bm.ui 9.1.600.v202605050943 предварительное сравнение имён падает при null.
     * Для цели без имени оставляем штатную проверку идентичности объекта в FeatureEntry.
     */
    private static final class LocalReferenceFinderWeaving implements WeavingHook
    {
        private static final String BUNDLE = "com._1c.g5.v8.dt.bsl.bm.ui"; //$NON-NLS-1$
        private static final String TARGET =
            BUNDLE + ".refactoring.BslBmReferenceFinder$MethodLocalElementReferenceFinder"; //$NON-NLS-1$
        private static final String PROCESS_DESCRIPTOR =
            "(Lcom/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess;Z)V"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName())
                || !BUNDLE.equals(woven.getBundleWiring().getBundle().getSymbolicName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replacements = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"doProcess".equals(name) || !PROCESS_DESCRIPTOR.equals(descriptor)) //$NON-NLS-1$
                            return delegate;
                        return new MethodVisitor(Opcodes.ASM9, delegate)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String desc,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && "java/lang/String".equals(owner) //$NON-NLS-1$
                                    && "equalsIgnoreCase".equals(method) && "(Ljava/lang/String;)Z".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    visitVarInsn(Opcodes.ALOAD, 0);
                                    visitFieldInsn(Opcodes.GETFIELD, reader.getClassName(), "localElement", //$NON-NLS-1$
                                        "Lcom/_1c/g5/v8/dt/mcore/NamedElement;"); //$NON-NLS-1$
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, Type.getInternalName(Activator.class),
                                        "matchesLocalReferenceName", //$NON-NLS-1$
                                        "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                                    replacements[0]++;
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            }
                        };
                    }
                }, 0);
                if (replacements[0] != 1)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early"); //$NON-NLS-1$
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

    }

    /**
     * {@code BslJavaValidator} (#1012): сообщение об отсутствующем свойстве или методе содержит имя и тип
     * получателя. {@code unknownLeftPart} передаёт готовые типы, {@code checkDynamicFeatureAccess} — окружения.
     */
    private static final class UnknownMemberMessageWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.bslValidator.unknownMemberMessage"; //$NON-NLS-1$
        private static final String FORMAT = "tormozit.bslValidator.unknownMemberDescription"; //$NON-NLS-1$
        private static final String ROW_WARNING = "tormozit.bslValidator.missingRowMember"; //$NON-NLS-1$
        private static final String STATUS = "tormozit.bslValidator.unknownMemberMessagePatch"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.validation.BslJavaValidator"; //$NON-NLS-1$
        private static final String TARGET_INTERNAL = TARGET.replace('.', '/');
        private static final String FEATURE_ACCESS = "com/_1c/g5/v8/dt/bsl/model/FeatureAccess"; //$NON-NLS-1$
        private static final String ENVIRONMENTS = "Lcom/_1c/g5/v8/dt/mcore/util/Environments;"; //$NON-NLS-1$
        private static final String MESSAGES = "com/_1c/g5/v8/dt/bsl/validation/IMessages"; //$NON-NLS-1$
        private static final String WARNING = "(Ljava/lang/String;Lorg/eclipse/emf/ecore/EObject;" //$NON-NLS-1$
            + "Lorg/eclipse/emf/ecore/EStructuralFeature;ILjava/lang/String;[Ljava/lang/String;)V"; //$NON-NLS-1$
        private static final String FILTERED_WARNING = "comfort$unknownMemberWarning"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(CALLBACK, (Function<Object[], Object>) UnknownMemberMessageWeaving::format);
            System.getProperties().putIfAbsent(ROW_WARNING, (Function<Object[], String>) args -> null);
            context.registerService(WeavingHook.class, new UnknownMemberMessageWeaving(), null);
        }

        @SuppressWarnings("unchecked")
        private static String format(Object[] args)
        {
            String text = (String) args[0];
            if (args.length >= 4 && System.getProperties().get(FORMAT) instanceof BiFunction<?, ?, ?> format)
                return ((BiFunction<Object[], String, String>) format).apply(args, text);
            return text;
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = new int[2];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (mv == null)
                            return null;
                        boolean hasReceiverTypes = "unknownLeftPart".equals(name); //$NON-NLS-1$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            private boolean pending;
                            private boolean formatted;

                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                if (hasReceiverTypes && descriptor.equals("(Lcom/_1c/g5/v8/dt/bsl/model/DynamicFeatureAccess;" //$NON-NLS-1$
                                    + ENVIRONMENTS + ")V")) //$NON-NLS-1$
                                    emitRowWarning(mv);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String desc,
                                boolean isInterface)
                            {
                                if (formatted && opcode == Opcodes.INVOKEVIRTUAL && TARGET_INTERNAL.equals(owner)
                                    && "warning".equals(method) && WARNING.equals(desc)) //$NON-NLS-1$
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESPECIAL, TARGET_INTERNAL, FILTERED_WARNING, desc, false);
                                    sites[hasReceiverTypes ? 1 : 0]++;
                                    formatted = false;
                                    return;
                                }
                                formatted = false;
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                                if ("unknown_feature_for_left_part_of_expression".equals(method)) //$NON-NLS-1$
                                    pending = true;
                                else if (!(TARGET_INTERNAL.equals(owner) && "appendEnvironmentText".equals(method))) //$NON-NLS-1$
                                    pending = false;
                            }

                            @Override
                            public void visitFieldInsn(int opcode, String owner, String field, String desc)
                            {
                                if (pending && opcode == Opcodes.GETSTATIC && "FEATURE_ACCESS__NAME".equals(field)) //$NON-NLS-1$
                                {
                                    pending = false;
                                    emitRename(this, hasReceiverTypes);
                                    formatted = true;
                                }
                                super.visitFieldInsn(opcode, owner, field, desc);
                            }
                        };
                    }

                    @Override
                    public void visitEnd()
                    {
                        emitFilteredWarning(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                            FILTERED_WARNING, WARNING, null, null));
                        super.visitEnd();
                    }
                }, 0);
                boolean complete = sites[0] == 1 && sites[1] == 1;
                if (complete)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put(STATUS, complete ? "woven" : "skipped: sites=" + java.util.Arrays.toString(sites)); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                System.getProperties().put(STATUS, "failed: " + error); //$NON-NLS-1$
            }
        }

        /** Выдаёт подтверждённое замечание о колонке до обхода цепочки штатным валидатором. */
        private static void emitRowWarning(MethodVisitor mv)
        {
            EarlyWeaving.emitGetProperty(mv, ROW_WARNING, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.ICONST_3);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            for (int i = 0; i < 2; i++)
            {
                mv.visitInsn(Opcodes.DUP);
                mv.visitInsn(Opcodes.ICONST_0 + i);
                mv.visitVarInsn(Opcodes.ALOAD, i + 1);
                mv.visitInsn(Opcodes.AASTORE);
            }
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitFieldInsn(Opcodes.GETSTATIC, MESSAGES, "INSTANCE", "L" + MESSAGES + ";"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, MESSAGES, "unknown_feature_for_left_part_of_expression", //$NON-NLS-1$
                "()Ljava/lang/String;", true); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, TARGET_INTERNAL, "appendEnvironmentText", //$NON-NLS-1$
                "(Ljava/lang/String;" + ENVIRONMENTS + ")Ljava/lang/String;", false); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
            Label stock = new Label();
            mv.visitInsn(Opcodes.DUP);
            mv.visitJumpInsn(Opcodes.IFNULL, stock);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitFieldInsn(Opcodes.GETSTATIC, "com/_1c/g5/v8/dt/bsl/model/BslPackage$Literals", //$NON-NLS-1$
                "FEATURE_ACCESS__NAME", "Lorg/eclipse/emf/ecore/EAttribute;"); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.ICONST_M1);
            mv.visitLdcInsn("unknown-method-property"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/String"); //$NON-NLS-1$
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET_INTERNAL, "warning", WARNING, false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(stock);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] {"java/lang/String"}); //$NON-NLS-1$
            mv.visitInsn(Opcodes.POP);
        }

        /** null от функции означает, что диагностику создавать не нужно. */
        private static void emitFilteredWarning(MethodVisitor mv)
        {
            mv.visitCode();
            Label done = new Label();
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitJumpInsn(Opcodes.IFNULL, done);
            for (int slot = 0; slot <= 6; slot++)
                mv.visitVarInsn(slot == 4 ? Opcodes.ILOAD : Opcodes.ALOAD, slot);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET_INTERNAL, "warning", WARNING, false); //$NON-NLS-1$
            mv.visitLabel(done);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        /** Стек {@code [текст, обращение]} → {@code [дополненный текст, обращение]}. */
        private static void emitRename(MethodVisitor mv, boolean hasReceiverTypes)
        {
            mv.visitInsn(Opcodes.DUP_X1); // обращение, текст, обращение
            mv.visitTypeInsn(Opcodes.CHECKCAST, FEATURE_ACCESS);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FEATURE_ACCESS, "getName", "()Ljava/lang/String;", true); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.ICONST_4);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP_X1); // обращение, текст, массив, имя, массив
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE); // обращение, текст, массив
            mv.visitInsn(Opcodes.DUP_X1); // обращение, массив, текст, массив
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE); // обращение, массив
            mv.visitInsn(Opcodes.DUP2);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE); // args[2] — обращение.
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_3);
            mv.visitVarInsn(Opcodes.ALOAD, hasReceiverTypes ? 3 : 7); // Готовые типы либо окружения без найденного члена.
            mv.visitInsn(Opcodes.AASTORE);
            EarlyWeaving.emitGetProperty(mv, CALLBACK, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.SWAP);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.SWAP); // текст с именем, обращение
        }
    }

    /**
     * {@code BslJavaValidator}: проверка «Свойство (метод) объекта не обнаружено» после точки
     * ({@code checkDynamicFeatureAccessForUnknownLeftPart}) выполняется только при статическом флаге
     * {@code exhaustiveValidation}, который класс читает из JVM-свойства при загрузке. То же свойство читают
     * валидаторы форм, и при включении на весь EDT они выдают десятки тысяч лишних замечаний, поэтому флаг
     * включается точечно: в статической инициализации {@code BslJavaValidator} вместо значения свойства пишется
     * {@code true}.
     *
     * <p>Кроме того, {@code unknownLeftPart} пропускает типы, члены которых считались открытыми: каждая такая
     * константа-имя типа в методе заменена вызовом функции основного бандла с обращением и типами получателя. Она
     * возвращает то же имя (тип пропускается, штатное поведение) или другое (тип проверяется): у типов с
     * динамическими ключами ({@code Структура}, строка таблицы и т. п.) проверяются вызовы методов, а у
     * {@code MetadataObject} — всё, когда основной бандл объединил члены его типов-наследников; {@code PictureLib}
     * (набор членов полный) проверяется всегда. До основного бандла
     * функция по умолчанию возвращает имя без изменений. Вплетение применяется, только если найдены все
     * ожидаемые вставки; итог — в системном свойстве {@code STATUS}.
     */
    private static final class UnknownMemberWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.bslValidator.openType"; //$NON-NLS-1$
        private static final String CHECK_LAST_MEMBER = "tormozit.bslValidator.checkLastMember";
        private static final String DYNAMIC_ALLOWED = "tormozit.bslValidator.dynamicAllowed"; //$NON-NLS-1$
        private static final String STATUS = "tormozit.bslValidator.unknownMemberPatch"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.validation.BslJavaValidator"; //$NON-NLS-1$
        private static final String TARGET_INTERNAL = TARGET.replace('.', '/');
        /** Типы из списка открытых в {@code unknownLeftPart}: динамические ключи или объединяемые члены. */
        private static final java.util.Set<String> OPEN_TYPES = java.util.Set.of("MetadataObject", "Structure", //$NON-NLS-1$ //$NON-NLS-2$
            "FixedStructure", "ValueTableRow", "ValueTreeRow", "QueryResultSelection", "ConstantsSet", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
            "FormDataStructure", "FormDataCollectionItem", "FormDataTreeItem", "PictureLib", "SequencesManager"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(CHECK_LAST_MEMBER, (Function<Object[], Object>) args -> args);
            System.getProperties().putIfAbsent(DYNAMIC_ALLOWED, (Function<Object[], Object>) args -> Boolean.TRUE);
            context.registerService(WeavingHook.class, new UnknownMemberWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replaced = new int[1];
                int[] flag = new int[1];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (mv != null && "<clinit>".equals(name)) //$NON-NLS-1$
                            return new MethodVisitor(Opcodes.ASM9, mv)
                            {
                                @Override
                                public void visitFieldInsn(int opcode, String owner, String field, String fieldDescriptor)
                                {
                                    if (opcode == Opcodes.PUTSTATIC && TARGET_INTERNAL.equals(owner)
                                        && "exhaustiveValidation".equals(field) && "Z".equals(fieldDescriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                    {
                                        // Значение, прочитанное из JVM-свойства, заменяется на true
                                        super.visitInsn(Opcodes.POP);
                                        super.visitInsn(Opcodes.ICONST_1);
                                        flag[0]++;
                                    }
                                    super.visitFieldInsn(opcode, owner, field, fieldDescriptor);
                                }
                            };
                        if (mv != null && "checkDynamicFeatureAccessForUnknownLeftPart".equals(name))
                            return checkLastMember(mv);
                        if (mv == null || !"unknownLeftPart".equals(name)) //$NON-NLS-1$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitLdcInsn(Object value)
                            {
                                if (!(value instanceof String type) || !OPEN_TYPES.contains(type))
                                {
                                    super.visitLdcInsn(value);
                                    return;
                                }
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                // Аргументы {имя типа, обращение, части цепочки, индекс, имена типов, типы}:
                                // обращение — первый параметр, остальные данные — локальные 4, 6, 8 и 3
                                // (помечается часть с индексом - 1)
                                super.visitIntInsn(Opcodes.BIPUSH, 6);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitLdcInsn(type);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_2);
                                super.visitVarInsn(Opcodes.ALOAD, 4);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_3);
                                super.visitVarInsn(Opcodes.ILOAD, 6);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(I)Ljava/lang/Integer;", false); //$NON-NLS-1$
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_4);
                                super.visitVarInsn(Opcodes.ALOAD, 8);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_5);
                                super.visitVarInsn(Opcodes.ALOAD, 3);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
                                replaced[0]++;
                            }
                        };
                    }
                }, 0);
                boolean complete = flag[0] == 1 && replaced[0] == OPEN_TYPES.size();
                if (complete)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put(STATUS, complete ? "woven" //$NON-NLS-1$
                    : "skipped: flag=" + flag[0] + " types=" + replaced[0] + "/" + OPEN_TYPES.size()); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                System.getProperties().put(STATUS, "failed: " + error); //$NON-NLS-1$
            }
        }

        private static MethodVisitor checkLastMember(MethodVisitor delegate)
        {
            return new MethodVisitor(Opcodes.ASM9, delegate)
            {
                @Override
                public void visitFieldInsn(int opcode, String owner, String name, String descriptor)
                {
                    super.visitFieldInsn(opcode, owner, name, descriptor);
                    if (opcode == Opcodes.GETSTATIC && TARGET_INTERNAL.equals(owner)
                        && "exhaustiveValidation".equals(name) && "Z".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        emitDynamicAllowed(this);
                }

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface)
                {
                    super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                    if (!"com/_1c/g5/v8/dt/bsl/resource/DynamicFeatureAccessComputer".equals(owner)
                        || !"getLastObject".equals(name)
                        || !"(Lcom/_1c/g5/v8/dt/bsl/model/DynamicFeatureAccess;Lcom/_1c/g5/v8/dt/mcore/util/Environments;Z)Ljava/util/List;".equals(descriptor))
                        return;
                    super.visitVarInsn(Opcodes.ASTORE, 4);
                    EarlyWeaving.emitGetProperty(this, CHECK_LAST_MEMBER, "java/util/function/Function");
                    super.visitInsn(Opcodes.ICONST_3);
                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                    int[] slots = {4, 1, 3}; // Результат разрешения, обращение, окружения.
                    for (int i = 0; i < slots.length; i++)
                    {
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_0 + i);
                        super.visitVarInsn(Opcodes.ALOAD, slots[i]);
                        super.visitInsn(Opcodes.AASTORE);
                    }
                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                        "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                    super.visitTypeInsn(Opcodes.CHECKCAST, "[Ljava/lang/Object;");
                    super.visitInsn(Opcodes.DUP);
                    super.visitInsn(Opcodes.ICONST_1);
                    super.visitInsn(Opcodes.AALOAD);
                    super.visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/bsl/model/DynamicFeatureAccess");
                    super.visitVarInsn(Opcodes.ASTORE, 1);
                    super.visitInsn(Opcodes.ICONST_0);
                    super.visitInsn(Opcodes.AALOAD);
                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/List");
                }
            };
        }

        /**
         * Стек при {@code GETSTATIC exhaustiveValidation}: {@code [boolean]}. Значение заменяется на
         * {@code {обращение, окружения, значение}} — основной бандл возвращает {@code false}, если цепочку
         * проверяет статическая проверка. Вставка без ветвлений, кадры стека не меняются.
         */
        private static void emitDynamicAllowed(MethodVisitor visitor)
        {
            visitor.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                "(I)Ljava/lang/Integer;", false); //$NON-NLS-1$
            visitor.visitVarInsn(Opcodes.ASTORE, 5);
            EarlyWeaving.emitGetProperty(visitor, DYNAMIC_ALLOWED, "java/util/function/Function"); //$NON-NLS-1$
            visitor.visitInsn(Opcodes.ICONST_3);
            visitor.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            visitor.visitInsn(Opcodes.DUP);
            visitor.visitInsn(Opcodes.ICONST_0);
            visitor.visitVarInsn(Opcodes.ALOAD, 1);
            visitor.visitInsn(Opcodes.AASTORE);
            visitor.visitInsn(Opcodes.DUP);
            visitor.visitInsn(Opcodes.ICONST_1);
            visitor.visitVarInsn(Opcodes.ALOAD, 3);
            visitor.visitInsn(Opcodes.AASTORE);
            visitor.visitInsn(Opcodes.DUP);
            visitor.visitInsn(Opcodes.ICONST_2);
            visitor.visitVarInsn(Opcodes.ALOAD, 5);
            visitor.visitInsn(Opcodes.AASTORE);
            visitor.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            visitor.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
            visitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    /** Исключение из bsl-legacy-check-deprecated-method для тела устаревшего метода (#1211). */
    private static final class DeprecatedMethodWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.validation.BslJavaValidator"; //$NON-NLS-1$
        private static final String CHECK_DESC = "(Lcom/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess;)V"; //$NON-NLS-1$
        private static final String WARNING_DESC = "(Ljava/lang/String;Lorg/eclipse/emf/ecore/EObject;" //$NON-NLS-1$
            + "Lorg/eclipse/emf/ecore/EStructuralFeature;ILcom/_1c/g5/v8/dt/mcore/util/Environments;Ljava/lang/String;)V"; //$NON-NLS-1$
        private static final String METHOD = "com/_1c/g5/v8/dt/bsl/model/Method"; //$NON-NLS-1$
        private static final String BRIDGE = "comfort$warnDeprecatedMethod"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new DeprecatedMethodWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                String validator = reader.getClassName();
                int[] patched = new int[1];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"checkDeprecatedMethod".equals(name) || !CHECK_DESC.equals(descriptor)) //$NON-NLS-1$
                            return mv;

                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEVIRTUAL && validator.equals(owner)
                                    && "warnings".equals(name) && WARNING_DESC.equals(descriptor)) //$NON-NLS-1$
                                {
                                    patched[0]++;
                                    super.visitMethodInsn(Opcodes.INVOKESPECIAL, validator, BRIDGE, descriptor, false);
                                }
                                else
                                    super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1)
                {
                    addWarningBridge(writer, validator);
                    woven.setBytes(writer.toByteArray());
                }
                else
                    WeavingFailures.unmatched(woven, DeprecatedMethodWeaving.class);
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, DeprecatedMethodWeaving.class, error);
            }
        }

        /** Ищет вызывающий метод только перед выдачей уже рассчитанного замечания. */
        private static void addWarningBridge(ClassWriter writer, String validator)
        {
            MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC, BRIDGE,
                WARNING_DESC, null, null);
            Label stockWarning = new Label();
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitLdcInsn(Type.getObjectType(METHOD));
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "org/eclipse/xtext/EcoreUtil2", "getContainerOfType", //$NON-NLS-1$ //$NON-NLS-2$
                "(Lorg/eclipse/emf/ecore/EObject;Ljava/lang/Class;)Lorg/eclipse/emf/ecore/EObject;", false); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, METHOD);
            mv.visitVarInsn(Opcodes.ASTORE, 7);
            mv.visitVarInsn(Opcodes.ALOAD, 7);
            mv.visitJumpInsn(Opcodes.IFNULL, stockWarning);
            mv.visitVarInsn(Opcodes.ALOAD, 7);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "com/_1c/g5/v8/dt/bsl/documentation/comment/BslCommentUtils", //$NON-NLS-1$
                "isDeprecated", "(L" + METHOD + ";)Z", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitJumpInsn(Opcodes.IFEQ, stockWarning);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(stockWarning);
            mv.visitFrame(Opcodes.F_APPEND, 1, new Object[] { METHOD }, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitVarInsn(Opcodes.ILOAD, 4);
            mv.visitVarInsn(Opcodes.ALOAD, 5);
            mv.visitVarInsn(Opcodes.ALOAD, 6);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, validator, "warnings", WARNING_DESC, false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /**
     * {@code BslJavaValidator.checkIfPreprocessorPartEnvironments} (проверка
     * {@code bsl-legacy-check-if-preprocessor-part-environments}): оба вызова
     * {@code error(сообщение, объект, свойство, код, данные)} заменены функцией {@link #CALLBACK} основного бандла.
     * Она получает {@code List.of(List.of(сообщение, объект, свойство, код, данные), приёмник)} и ставит ошибку на
     * открывающую инструкцию ветки препроцессора вместо её тела. До основного бандла функция по умолчанию делает
     * то же, что штатный {@code error}. Вплетение применяется, только если заменены оба вызова; итог — в {@link #STATUS}.
     *
     * <p>Диапазон диагностики {@code LegacyCheckAdapter} (com.e1c.g5.v8.dt.check 6.0.100.v202605050943) теряет: из
     * {@code RangeBasedDiagnostic} он берёт только объект. Поэтому в начале его лямбды приёма диагностики
     * {@code (ICheckResultAcceptor, Diagnostic)} вызывается {@link #ADAPTER_CALLBACK} ({@code BiPredicate}): вернула
     * {@code true} — замечание уже добавлено с текстовым диапазоном, штатная обработка пропускается.
     */
    private static final class PreprocessorPartRangeWeaving implements WeavingHook
    {
        static final String CALLBACK = "tormozit.bslValidator.preprocessorPartError"; //$NON-NLS-1$
        static final String ADAPTER_CALLBACK = "tormozit.legacyCheck.rangeIssue"; //$NON-NLS-1$
        private static final String STATUS = CALLBACK + ".status"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.validation.BslJavaValidator"; //$NON-NLS-1$
        private static final String ADAPTER = "com.e1c.g5.v8.dt.internal.check.legacy.LegacyCheckAdapter"; //$NON-NLS-1$
        private static final String ADAPTER_LAMBDA_DESC = "(Lcom/e1c/g5/v8/dt/check/ICheckResultAcceptor;" //$NON-NLS-1$
            + "Lorg/eclipse/emf/common/util/Diagnostic;)V"; //$NON-NLS-1$
        private static final String PREDICATE = "java/util/function/BiPredicate"; //$NON-NLS-1$
        private static final String ERROR_DESC = "(Ljava/lang/String;Lorg/eclipse/emf/ecore/EObject;" //$NON-NLS-1$
            + "Lorg/eclipse/emf/ecore/EStructuralFeature;Ljava/lang/String;[Ljava/lang/String;)V"; //$NON-NLS-1$
        private static final String LIST = "java/util/List"; //$NON-NLS-1$
        private static final String OBJ = "Ljava/lang/Object;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object, Object>) PreprocessorPartRangeWeaving::stockError);
            context.registerService(WeavingHook.class, new PreprocessorPartRangeWeaving(), null);
        }

        /** Штатный {@code error}: {@code acceptError(сообщение, объект, свойство, INSIGNIFICANT_INDEX, код, данные)}. */
        private static Object stockError(Object payload)
        {
            List<?> call = (List<?>)payload;
            List<?> args = (List<?>)call.get(0);
            Object acceptor = call.get(1);
            for (java.lang.reflect.Method method : acceptor.getClass().getMethods())
            {
                Class<?>[] types = method.getParameterTypes();
                if (!"acceptError".equals(method.getName()) || types.length != 6 || types[2] == int.class //$NON-NLS-1$
                    || types[3] != int.class)
                    continue;
                try
                {
                    method.setAccessible(true);
                    method.invoke(acceptor, args.get(0), args.get(1), args.get(2), Integer.valueOf(-1), args.get(3),
                        args.get(4));
                }
                catch (ReflectiveOperationException | RuntimeException failure)
                {
                    System.getProperties().put(STATUS + ".failure", failure.toString()); //$NON-NLS-1$
                }
                return null;
            }
            return null;
        }

        /** {@code if (callback != null && callback.test(acceptor, diagnostic)) return;} в начале лямбды адаптера. */
        private static void weaveAdapter(WovenClass woven)
        {
            String status = ADAPTER_CALLBACK + ".status"; //$NON-NLS-1$
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = new int[1];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (mv == null || !name.startsWith("lambda$") || !ADAPTER_LAMBDA_DESC.equals(descriptor) //$NON-NLS-1$
                            || (access & Opcodes.ACC_STATIC) == 0)
                            return mv;
                        patched[0]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                EarlyWeaving.emitGetProperty(mv, ADAPTER_CALLBACK, PREDICATE);
                                mv.visitInsn(Opcodes.DUP);
                                Label missing = new Label();
                                Label original = new Label();
                                mv.visitJumpInsn(Opcodes.IFNULL, missing);
                                mv.visitVarInsn(Opcodes.ALOAD, 0);
                                mv.visitVarInsn(Opcodes.ALOAD, 1);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, PREDICATE, "test", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                                mv.visitJumpInsn(Opcodes.IFEQ, original);
                                mv.visitInsn(Opcodes.RETURN);
                                mv.visitLabel(missing);
                                mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { PREDICATE });
                                mv.visitInsn(Opcodes.POP);
                                mv.visitLabel(original);
                                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }
                        };
                    }
                }, 0);
                // Лямбд с такой сигнатурой ровно одна; иначе форма класса незнакома — штатный код.
                if (patched[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, PreprocessorPartRangeWeaving.class);
                System.getProperties().put(status, patched[0] == 1 ? "woven" : "skipped: lambdas=" + patched[0]); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, PreprocessorPartRangeWeaving.class, error);
                System.getProperties().put(status, "failed: " + error); //$NON-NLS-1$
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() == WovenClass.TRANSFORMING && ADAPTER.equals(woven.getClassName()))
            {
                weaveAdapter(woven);
                return;
            }
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] replaced = new int[1];
                String targetInternal = TARGET.replace('.', '/');
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (mv == null || !"checkIfPreprocessorPartEnvironments".equals(name)) //$NON-NLS-1$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String desc,
                                boolean isInterface)
                            {
                                if (opcode != Opcodes.INVOKEVIRTUAL || !"error".equals(called) //$NON-NLS-1$
                                    || !ERROR_DESC.equals(desc))
                                {
                                    super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                    return;
                                }
                                // Стек: this, сообщение, объект, свойство, код, данные — без ветвлений и новых локальных.
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, LIST, "of", //$NON-NLS-1$
                                    "(" + OBJ + OBJ + OBJ + OBJ + OBJ + ")L" + LIST + ";", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, targetInternal, "getMessageAcceptor", //$NON-NLS-1$
                                    "()Lorg/eclipse/xtext/validation/ValidationMessageAcceptor;", false); //$NON-NLS-1$
                                EarlyWeaving.emitGetProperty(this, CALLBACK, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP_X2);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, LIST, "of", //$NON-NLS-1$
                                    "(" + OBJ + OBJ + ")L" + LIST + ";", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(" + OBJ + ")" + OBJ, true); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitInsn(Opcodes.POP);
                                replaced[0]++;
                            }
                        };
                    }
                }, 0);
                boolean complete = replaced[0] == 2;
                // Вплетённый код обращается только к java.* и к методу самого класса — динамический импорт не нужен.
                if (complete)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.getProperties().put(STATUS, complete ? "woven" : "skipped: replaced=" + replaced[0]); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                System.getProperties().put(STATUS, "failed: " + error); //$NON-NLS-1$
            }
        }
    }

    /**
     * EDT при «Вставить» ищет ранее расширенную структуру среди типов состояния.
     * Имя нужно проверять у элемента перебора: сравнение с исходным аргументом
     * позволяет принять расширенное Соответствие за Структуру.
     */
    private static final class StructureExpansionTypeWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem";
        private static final String TYPE = "com/_1c/g5/v8/dt/mcore/Type";
        private static final String STATE = "com/_1c/g5/v8/dt/bsl/model/typesytem/VariableTreeTypeState";
        private static final String MODE = "com/_1c/g5/v8/dt/bsl/model/typesytem/TypeSystemMode";
        private static final String EXPAND = "(L" + STATE + ";L" + TYPE + ";L" + MODE + ";)Z";

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new StructureExpansionTypeWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, 0);
                int[] replaced = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"expandStructureType".equals(name) || !EXPAND.equals(descriptor))
                            return visitor;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            private int loaded = -1;
                            private int candidate = -1;
                            private boolean structureLiteral;
                            private boolean originalArgument;

                            @Override
                            public void visitVarInsn(int opcode, int slot)
                            {
                                loaded = opcode == Opcodes.ALOAD ? slot : -1;
                                originalArgument = structureLiteral && loaded == 2;
                                structureLiteral = false;
                                super.visitVarInsn(opcode, slot);
                            }

                            @Override
                            public void visitTypeInsn(int opcode, String type)
                            {
                                if (candidate == -1 && opcode == Opcodes.INSTANCEOF && TYPE.equals(type) && loaded > 3)
                                    candidate = loaded;
                                loaded = -1;
                                originalArgument = false;
                                super.visitTypeInsn(opcode, type);
                            }

                            @Override
                            public void visitLdcInsn(Object value)
                            {
                                structureLiteral = "Structure".equals(value);
                                originalArgument = false;
                                super.visitLdcInsn(value);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf)
                            {
                                if (candidate >= 0 && originalArgument && opcode == Opcodes.INVOKESTATIC
                                    && "com/_1c/g5/v8/dt/mcore/util/McoreUtil".equals(owner) && "getTypeName".equals(method)
                                    && "(Lcom/_1c/g5/v8/dt/mcore/TypeItem;)Ljava/lang/String;".equals(desc))
                                {
                                    super.visitInsn(Opcodes.POP);
                                    super.visitVarInsn(Opcodes.ALOAD, candidate);
                                    replaced[0]++;
                                }
                                loaded = -1;
                                originalArgument = false;
                                super.visitMethodInsn(opcode, owner, method, desc, itf);
                            }
                        };
                    }
                }, 0);
                if (replaced[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    private static final class AssistTypeCallersWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem";
        private static final String FILTER = "tormozit.bslTypes.assistCallers";
        private static final String DEPENDENTS =
            "(Lcom/_1c/g5/v8/dt/bsl/model/Method;)Ljava/util/Collection;";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(FILTER, (BiFunction<Object, Object, Object>) (callers, method) -> callers);
            context.registerService(WeavingHook.class, new AssistTypeCallersWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                        String[] exceptions)
                    {
                        MethodVisitor visitor = super.visitMethod(access, name, desc, signature, exceptions);
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String descriptor,
                                boolean isInterface)
                            {
                                boolean tree = opcode == Opcodes.INVOKESTATIC
                                    && "com/_1c/g5/v8/dt/bsl/util/BslUtil".equals(owner)
                                    && "getDependMethodsTree".equals(method) && DEPENDENTS.equals(descriptor);
                                if (tree)
                                    super.visitInsn(Opcodes.DUP);
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                                if (!tree)
                                    return;
                                super.visitInsn(Opcodes.SWAP);
                                EarlyWeaving.emitGetProperty(this, FILTER, "java/util/function/BiFunction");
                                super.visitInsn(Opcodes.DUP_X2);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Collection");
                                sites[0]++;
                            }
                        };
                    }
                }, 0);
                if (sites[0] == 4)
                {
                    woven.setBytes(writer.toByteArray());
                    System.setProperty(FILTER + ".woven", "true");
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /** Сохраняет вклады выражений и переносит типы зависимостей между состояниями EDT. */
    private static final class ExpressionTypeContributionsWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem";
        private static final String STATE = "com/_1c/g5/v8/dt/bsl/model/typesytem/VariableTreeTypeState";
        private static final String EXPRESSION = "com/_1c/g5/v8/dt/bsl/model/Expression";
        private static final String SUB_STATES = "com/_1c/g5/v8/dt/bsl/model/typesytem/VariableTreeTypeStateWithSubStates";
        private static final String ENVIRONMENT = "com/_1c/g5/v8/dt/mcore/util/Environment";
        private static final String ENVIRONMENTS = "com/_1c/g5/v8/dt/mcore/util/Environments";
        private static final String COPY_TYPES = "computeTypesByDependState";
        private static final String COPY_TYPES_DESC = "(L" + STATE + ";L" + STATE
            + ";Lcom/_1c/g5/v8/dt/platform/version/Version;Lorg/eclipse/xtext/scoping/IScope;"
            + "Lcom/_1c/g5/v8/dt/bsl/model/typesytem/TypeSystemMode;)V";
        private static final String COPY_SUB_STATES = "comfort$computeTypesByDependState";
        private static final String STORE = "addExpressionRelatedTypes";
        private static final String STORE_DESC = "(L" + EXPRESSION + ";Ljava/util/Collection;)V";
        private static final String CREATE = "tormozit.bslTypeContributions.create";
        private static final String COLLECT = "tormozit.bslTypeContributions.collect";
        private static final String PUBLISH = "tormozit.bslTypeContributions.publish";

        private static final class Types extends HashSet<Object> implements Supplier<Map<Object, Set<Object>>>
        {
            private final Map<Object, Set<Object>> contributions = new java.util.IdentityHashMap<>();

            @Override
            public Map<Object, Set<Object>> get()
            {
                return contributions;
            }
        }

        static void install(BundleContext context)
        {
            var properties = System.getProperties();
            properties.put(CREATE, (Supplier<HashSet<Object>>) Types::new);
            properties.put(COLLECT, (Function<Object[], Boolean>) ExpressionTypeContributionsWeaving::collect);
            properties.putIfAbsent(PUBLISH, (Consumer<Object[]>) ExpressionTypeContributionsWeaving::storeStock);
            context.registerService(WeavingHook.class, new ExpressionTypeContributionsWeaving(), null);
        }

        private static boolean collect(Object[] args)
        {
            Types result = (Types) args[0];
            Collection<?> types = (Collection<?>) args[1];
            if (!types.isEmpty())
                result.contributions.computeIfAbsent(args[2], ignored -> new HashSet<>()).addAll(types);
            return result.addAll(types);
        }

        private static void storeStock(Object[] args)
        {
            try
            {
                ((java.lang.invoke.MethodHandle) args[3]).invokeWithArguments(args[2], args[0], args[1]);
            }
            catch (RuntimeException | Error failure)
            {
                throw failure;
            }
            catch (Throwable failure)
            {
                throw new IllegalStateException(failure);
            }
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] sites = new int[4];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions)
                    {
                        MethodVisitor visitor = super.visitMethod(access, name, desc, signature, exceptions);
                        boolean compute = "computeExpr".equals(name);
                        boolean publish = "computeAllState".equals(name);
                        if (visitor == null || !compute && !publish)
                            return visitor;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            private boolean expressionCast;
                            private int expressionSlot = -1;

                            @Override
                            public void visitTypeInsn(int opcode, String type)
                            {
                                expressionCast = compute && opcode == Opcodes.CHECKCAST && EXPRESSION.equals(type);
                                super.visitTypeInsn(opcode, type);
                            }

                            @Override
                            public void visitVarInsn(int opcode, int slot)
                            {
                                if (expressionSlot < 0 && expressionCast && opcode == Opcodes.ASTORE)
                                    expressionSlot = slot;
                                expressionCast = false;
                                super.visitVarInsn(opcode, slot);
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String descriptor, boolean itf)
                            {
                                if (compute && opcode == Opcodes.INVOKESTATIC && "com/google/common/collect/Sets".equals(owner)
                                    && "newHashSet".equals(method) && "()Ljava/util/HashSet;".equals(descriptor))
                                {
                                    EarlyWeaving.emitGetProperty(this, CREATE, "java/util/function/Supplier");
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get", "()Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/HashSet");
                                    sites[0]++;
                                }
                                else if (compute && expressionSlot >= 0 && "java/util/Set".equals(owner)
                                    && "addAll".equals(method) && "(Ljava/util/Collection;)Z".equals(descriptor))
                                {
                                    packPair(this, Opcodes.ICONST_3);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_2);
                                    super.visitVarInsn(Opcodes.ALOAD, expressionSlot);
                                    super.visitInsn(Opcodes.AASTORE);
                                    EarlyWeaving.emitGetProperty(this, COLLECT, "java/util/function/Function");
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean");
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                    sites[1]++;
                                }
                                else if (compute && opcode == Opcodes.INVOKEVIRTUAL && reader.getClassName().equals(owner)
                                    && COPY_TYPES.equals(method) && COPY_TYPES_DESC.equals(descriptor))
                                {
                                    super.visitMethodInsn(opcode, owner, COPY_SUB_STATES, descriptor, false);
                                    sites[3]++;
                                }
                                else if (publish && opcode == Opcodes.INVOKEVIRTUAL && STATE.equals(owner)
                                    && STORE.equals(method) && STORE_DESC.equals(descriptor))
                                {
                                    packPair(this, Opcodes.ICONST_4); // Состояние, массив с выражением и типами.
                                    storeBelowArray(this, Opcodes.ICONST_2);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_3);
                                    super.visitLdcInsn(new Handle(Opcodes.H_INVOKEVIRTUAL, owner, method, descriptor, false));
                                    super.visitInsn(Opcodes.AASTORE);
                                    EarlyWeaving.emitGetProperty(this, PUBLISH, "java/util/function/Consumer");
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept",
                                        "(Ljava/lang/Object;)V", true);
                                    sites[2]++;
                                }
                                else
                                    super.visitMethodInsn(opcode, owner, method, descriptor, itf);
                            }
                        };
                    }
                }, 0);
                if (sites[0] == 1 && sites[1] == 3 && sites[2] == 1 && sites[3] == 1)
                {
                    addCopySubStates(writer, reader.getClassName());
                    woven.setBytes(writer.toByteArray());
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        /**
         * В запасной ветке computeExpr переносит типы зависимости без учёта её подсостояний.
         * Для составного источника повторяем выбор сред и перенос из computeAllState.
         */
        private static void addCopySubStates(ClassWriter writer, String owner)
        {
            MethodVisitor mv = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                COPY_SUB_STATES, COPY_TYPES_DESC, null, null);
            Label composite = new Label();
            Label select = new Label();
            Label loop = new Label();
            Label done = new Label();
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 1); // Источник.
            mv.visitTypeInsn(Opcodes.INSTANCEOF, SUB_STATES);
            mv.visitJumpInsn(Opcodes.IFNE, composite);
            for (int slot = 0; slot <= 5; slot++)
                mv.visitVarInsn(Opcodes.ALOAD, slot);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, COPY_TYPES, COPY_TYPES_DESC, false);
            mv.visitInsn(Opcodes.RETURN);

            mv.visitLabel(composite);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 2); // Приёмник.
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, STATE, "getEnvironments", "()L" + ENVIRONMENTS + ";", false);
            mv.visitVarInsn(Opcodes.ASTORE, 6);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, STATE, "isServerCall", "()Z", false);
            mv.visitJumpInsn(Opcodes.IFEQ, select);
            mv.visitVarInsn(Opcodes.ALOAD, 6);
            for (String environment : List.of("MOBILE_SERVER", "SERVER"))
            {
                mv.visitFieldInsn(Opcodes.GETSTATIC, ENVIRONMENT, environment, "L" + ENVIRONMENT + ";");
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ENVIRONMENTS, "add",
                    "(L" + ENVIRONMENT + ";)L" + ENVIRONMENTS + ";", false);
            }
            mv.visitVarInsn(Opcodes.ASTORE, 6);

            mv.visitLabel(select);
            mv.visitFrame(Opcodes.F_APPEND, 1, new Object[] { ENVIRONMENTS }, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitTypeInsn(Opcodes.CHECKCAST, SUB_STATES);
            mv.visitVarInsn(Opcodes.ALOAD, 6);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, SUB_STATES, "getSubStates",
                "(L" + ENVIRONMENTS + ";)Ljava/util/List;", false);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/List", "iterator", "()Ljava/util/Iterator;", true);
            mv.visitVarInsn(Opcodes.ASTORE, 7);

            mv.visitLabel(loop);
            mv.visitFrame(Opcodes.F_APPEND, 1, new Object[] { "java/util/Iterator" }, 0, null);
            mv.visitVarInsn(Opcodes.ALOAD, 7);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Iterator", "hasNext", "()Z", true);
            mv.visitJumpInsn(Opcodes.IFEQ, done);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ALOAD, 7);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Iterator", "next", "()Ljava/lang/Object;", true);
            mv.visitTypeInsn(Opcodes.CHECKCAST, STATE);
            for (int slot = 2; slot <= 5; slot++)
                mv.visitVarInsn(Opcodes.ALOAD, slot);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, COPY_TYPES, COPY_TYPES_DESC, false);
            mv.visitJumpInsn(Opcodes.GOTO, loop);
            mv.visitLabel(done);
            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void packPair(MethodVisitor mv, int size)
        {
            mv.visitInsn(size);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
            mv.visitInsn(Opcodes.DUP_X1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE);
            storeBelowArray(mv, Opcodes.ICONST_0);
        }

        private static void storeBelowArray(MethodVisitor mv, int index)
        {
            mv.visitInsn(Opcodes.DUP_X1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(index);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE);
        }
    }

    /** Параллельные ветви CreatorTreeState дописывают дочерние состояния одной переменной. */
    private static final class VariableTypeStateChildrenWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState";
        private static final String ORIGINAL = "java/util/ArrayDeque";
        private static final String CONCURRENT = "java/util/concurrent/ConcurrentLinkedDeque";

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new VariableTypeStateChildrenWeaving(), null);
        }

        @Override public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, 0);
                int[] allocations = new int[2];
                int[] constructors = new int[2];
                int[] stores = new int[2];
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        var visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                        boolean fresh = "<init>".equals(name);
                        if (!fresh && (!"copyWithNewOffset".equals(name) || !("(I)L" + reader.getClassName() + ";").equals(descriptor)))
                            return visitor;
                        int method = fresh ? 0 : 1;
                        String dequeConstructor = fresh ? "()V" : "(Ljava/util/Collection;)V";
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override public void visitTypeInsn(int opcode, String type)
                            {
                                if (opcode == Opcodes.NEW && ORIGINAL.equals(type))
                                {
                                    allocations[method]++;
                                    type = CONCURRENT;
                                }
                                super.visitTypeInsn(opcode, type);
                            }

                            @Override public void visitMethodInsn(int opcode, String owner, String name, String desc,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKESPECIAL && ORIGINAL.equals(owner)
                                    && "<init>".equals(name) && dequeConstructor.equals(desc))
                                {
                                    constructors[method]++;
                                    owner = CONCURRENT;
                                }
                                super.visitMethodInsn(opcode, owner, name, desc, isInterface);
                            }

                            @Override public void visitFieldInsn(int opcode, String owner, String field, String desc)
                            {
                                if (opcode == Opcodes.PUTFIELD && reader.getClassName().equals(owner)
                                    && "children".equals(field) && "Ljava/util/Collection;".equals(desc))
                                    stores[method]++;
                                super.visitFieldInsn(opcode, owner, field, desc);
                            }
                        };
                    }
                }, 0);
                int[] expected = {1, 1};
                if (!java.util.Arrays.equals(expected, allocations) || !java.util.Arrays.equals(expected, constructors)
                    || !java.util.Arrays.equals(expected, stores))
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.setBytes(writer.toByteArray());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    /** Типы элементов массива: ранний перехват обоих штатных способов чтения типа. */
    private static final class ArrayElementTypesWeaving implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.arrayElementTypes.variableTypes"; //$NON-NLS-1$
        private static final String TYPE_HINT_ENVIRONMENTS = "tormozit.preprocessor.typeHintEnvironments"; //$NON-NLS-1$
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil"; //$NON-NLS-1$
        private static final String COMPUTER_TARGET = "com._1c.g5.v8.dt.bsl.resource.TypesComputer"; //$NON-NLS-1$
        private static final String PROPOSAL_TARGET = "com._1c.g5.v8.dt.bsl.ui.contentassist.BslProposalProvider"; //$NON-NLS-1$
        private static final String STATUS = "tormozit.arrayElementTypes.early"; //$NON-NLS-1$

        private static void adjustTypeHintEnvironments(MethodVisitor visitor)
        {
            visitor.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            visitor.visitLdcInsn(TYPE_HINT_ENVIRONMENTS);
            visitor.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            visitor.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
            visitor.visitVarInsn(Opcodes.ALOAD, 1);
            visitor.visitVarInsn(Opcodes.ALOAD, 2);
            visitor.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            visitor.visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/mcore/util/Environments"); //$NON-NLS-1$
            visitor.visitVarInsn(Opcodes.ASTORE, 2);
        }
        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK,
                (Function<Object, Object>) payload -> ((Object[])payload)[0]);
            System.getProperties().putIfAbsent(TYPE_HINT_ENVIRONMENTS,
                (java.util.function.BiFunction<Object, Object, Object>) (expression, environments) -> environments);
            context.registerService(WeavingHook.class, new ArrayElementTypesWeaving(), null);
            System.getProperties().put(STATUS, Boolean.TRUE);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String name = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING
                || !TARGET.equals(name) && !COMPUTER_TARGET.equals(name) && !PROPOSAL_TARGET.equals(name))
                return;
            try
            {
                byte[] transformed = PROPOSAL_TARGET.equals(name)
                    ? transformMemberProposalEnvironments(woven.getBytes())
                    : transform(name.replace('.', '/'), woven.getBytes());
                if (transformed == null)
                    throw new IllegalStateException("Array element types method not found: " + name); //$NON-NLS-1$
                woven.setBytes(transformed);
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.getProperties().put(STATUS + "." + name, Boolean.FALSE); //$NON-NLS-1$
                System.getProperties().put(STATUS + ".failure", failure.toString()); //$NON-NLS-1$
            }
        }

        /** EDT прекращает подбор членов сразу после getEnvsForDynamicFeatureAccess, если окружение пусто. */
        private static byte[] transformMemberProposalEnvironments(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean changed = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (delegate == null || !"getEnvsForDynamicFeatureAccess".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/emf/ecore/EObject;)Lcom/_1c/g5/v8/dt/mcore/util/Environments;".equals(descriptor)) //$NON-NLS-1$
                        return delegate;
                    return new MethodVisitor(Opcodes.ASM9, delegate)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                // Стек: исходное окружение -> callback, узел, исходное окружение.
                                EarlyWeaving.emitGetProperty(this, TYPE_HINT_ENVIRONMENTS, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/mcore/util/Environments"); //$NON-NLS-1$
                                changed.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return changed.get() ? writer.toByteArray() : null;
        }

        static byte[] transform(String className, byte[] bytes)
        {
            boolean variableUtility = TARGET.replace('.', '/').equals(className);
            if (!variableUtility && !COMPUTER_TARGET.replace('.', '/').equals(className))
                return null;
            var reader = new org.objectweb.asm.ClassReader(bytes);
            var writer = new org.objectweb.asm.ClassWriter(reader, org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
            AtomicBoolean changed = new AtomicBoolean();
            reader.accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9, writer)
            {
                @Override
                public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    var visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean selected = variableUtility
                        ? "getVariableTypesAtOffset".equals(name) && descriptor.equals( //$NON-NLS-1$
                            "(Lcom/_1c/g5/v8/dt/bsl/model/Variable;ILcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;") //$NON-NLS-1$
                        : "computeTypes".equals(name) && descriptor.equals( //$NON-NLS-1$
                            "(Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"); //$NON-NLS-1$
                    if (!selected)
                        return visitor;
                    return new org.objectweb.asm.MethodVisitor(org.objectweb.asm.Opcodes.ASM9, visitor)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            if (!variableUtility)
                                adjustTypeHintEnvironments(this);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == org.objectweb.asm.Opcodes.ARETURN)
                            {
                                visitVarInsn(org.objectweb.asm.Opcodes.ASTORE, 3);
                                visitMethodInsn(org.objectweb.asm.Opcodes.INVOKESTATIC, "java/lang/System", //$NON-NLS-1$
                                    "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                visitLdcInsn(CALLBACK);
                                visitMethodInsn(org.objectweb.asm.Opcodes.INVOKEVIRTUAL, "java/util/Properties", //$NON-NLS-1$
                                    "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                visitTypeInsn(org.objectweb.asm.Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                int argumentCount = variableUtility ? 4 : 3;
                                visitLdcInsn(Integer.valueOf(argumentCount));
                                visitTypeInsn(org.objectweb.asm.Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                for (int index = 0; index < argumentCount; index++)
                                {
                                    visitInsn(org.objectweb.asm.Opcodes.DUP);
                                    visitLdcInsn(Integer.valueOf(index));
                                    boolean integer = variableUtility && index == 2;
                                    int slot = index == 0 ? 3 : variableUtility ? index - 1 : index;
                                    visitVarInsn(integer ? org.objectweb.asm.Opcodes.ILOAD
                                        : org.objectweb.asm.Opcodes.ALOAD, slot);
                                    if (integer)
                                        visitMethodInsn(org.objectweb.asm.Opcodes.INVOKESTATIC, "java/lang/Integer", //$NON-NLS-1$
                                            "valueOf", "(I)Ljava/lang/Integer;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                    visitInsn(org.objectweb.asm.Opcodes.AASTORE);
                                }
                                visitMethodInsn(org.objectweb.asm.Opcodes.INVOKEINTERFACE, "java/util/function/Function", //$NON-NLS-1$
                                    "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$
                                visitTypeInsn(org.objectweb.asm.Opcodes.CHECKCAST, "java/util/List"); //$NON-NLS-1$
                                changed.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            System.getProperties().put(STATUS + "." + className.replace('/', '.'), changed.get()); //$NON-NLS-1$
            return changed.get() ? writer.toByteArray() : null;
        }
    }

    /** EDT дописывает типы расширений элемента формы в результат TypesComputer.computeTypes. */
    private static final class SetActionEventsWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.bsl.ui.internal.contentassist.stringliteral.LiteralProposalProviderSetAction";
        private static final String EVENTS_DESCRIPTOR =
            "(Lorg/eclipse/xtext/util/Triple;Lcom/_1c/g5/v8/dt/bsl/model/Module;)Ljava/util/List;";
        private static final String TYPES_DESCRIPTOR =
            "(Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;";
        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new SetActionEventsWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] copies = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!"getActualEvents".equals(name) || !EVENTS_DESCRIPTOR.equals(descriptor))
                            return method;
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                if (opcode != Opcodes.INVOKEVIRTUAL || !"computeTypes".equals(name)
                                    || !"com/_1c/g5/v8/dt/bsl/resource/TypesComputer".equals(owner)
                                    || !TYPES_DESCRIPTOR.equals(descriptor))
                                    return;
                                // Оставляем копию в стеке после вызова конструктора.
                                super.visitTypeInsn(Opcodes.NEW, "java/util/ArrayList");
                                super.visitInsn(Opcodes.DUP_X1);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/ArrayList", "<init>",
                                    "(Ljava/util/Collection;)V", false);
                                copies[0]++;
                            }
                        };
                    }
                }, 0);
                if (copies[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /** Общий каталог имён типов перед штатным расчётом проверки и автодополнения. */
    private static final class StringLiteralTypeNamesWeaving implements WeavingHook
    {
        private static final String ROOT = "com._1c.g5.v8.dt.bsl.ui.";
        private static final String BASE = ROOT + "contentassist.stringliteral.AbstractStringLiteralProposalProvider";
        private static final String DESCRIPTION = ROOT + "internal.contentassist.stringliteral.StringLiteralProposalProviderTypeDescription";
        private static final String CALLBACK = "tormozit.stringLiteralTypeNames.proposals";
        private static final String CTOR_TARGET = ROOT + "contentassist.BslProposalProvider";
        private static final String CTOR_CALLBACK = "tormozit.constructorTypeNames.descriptions";
        private static final String PREFIX = "(Lorg/eclipse/emf/ecore/EObject;Ljava/lang/String;Lorg/eclipse/xtext/scoping/IScopeProvider;"
            + "Lcom/_1c/g5/modeling/xtext/scoping/IIndexSlicePredicateService;";

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (Function<Object[], Object>)args -> null);
            System.getProperties().putIfAbsent(CTOR_CALLBACK, (Function<Object[], Object>)args -> null);
            context.registerService(WeavingHook.class, new StringLiteralTypeNamesWeaving(), null);
        }

        private static boolean supportsBundleVersion(org.osgi.framework.Version version)
        {
            return BSL_UI_2026_1_3.equals(version.toString())
                || BSL_UI_2026_2_2.equals(version.toString())
                || version.getMajor() == 22 && version.getMinor() == 0 && version.getMicro() == 0;
        }

        @Override
        public void weave(WovenClass woven)
        {
            String target = woven.getClassName();
            boolean constructors = CTOR_TARGET.equals(target);
            if (woven.getState() != WovenClass.TRANSFORMING || !(constructors || BASE.equals(target) || DESCRIPTION.equals(target)))
                return;
            try
            {
                var version = woven.getBundleWiring().getBundle().getVersion();
                if (!supportsBundleVersion(version))
                {
                    WeavingFailures.record(woven, getClass(), "Ожидается одна из версий: 22.0.0, "
                        + BSL_UI_2026_1_3 + ", " + BSL_UI_2026_2_2);
                    return;
                }
                if (constructors)
                {
                    byte[] transformed = transformConstructors(woven.getBytes());
                    System.getProperties().put(CTOR_CALLBACK + ".woven", transformed != null);
                    if (transformed != null)
                        woven.setBytes(transformed);
                    else
                        WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                boolean base = BASE.equals(target);
                String methodName = base ? "createProposalsBaseType" : "computeProposals";
                String predicate = BSL_UI_2026_2_2.equals(version.toString())
                    ? "Ljava/util/function/Predicate;" : "Lcom/google/common/base/Predicate;";
                String methodDescriptor = PREFIX + (base ? predicate : "")
                    + "Z)Ljava/util/List;";
                var reader = new ClassReader(woven.getBytes());
                var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] changed = {0};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                        String[] exceptions)
                    {
                        MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (!methodName.equals(name) || !methodDescriptor.equals(descriptor))
                            return original;
                        changed[0]++;
                        return new MethodVisitor(Opcodes.ASM9, original)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                EarlyWeaving.emitGetProperty(this, CALLBACK, "java/util/function/Function");
                                super.visitLdcInsn(6);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                for (int index = 0; index < 6; index++)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(index);
                                    int slot = index == 5 ? (base ? 6 : 5) : index;
                                    super.visitVarInsn(index == 5 ? Opcodes.ILOAD : Opcodes.ALOAD, slot);
                                    if (index == 5)
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf",
                                            "(Z)Ljava/lang/Boolean;", false);
                                    super.visitInsn(Opcodes.AASTORE);
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                super.visitInsn(Opcodes.DUP);
                                Label fallback = new Label();
                                super.visitJumpInsn(Opcodes.IFNULL, fallback);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/List");
                                super.visitInsn(Opcodes.ARETURN);
                                super.visitLabel(fallback);
                                // На ветке отказа остаётся один Object; исходные локальные переменные не менялись.
                                super.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] {"java/lang/Object"});
                                super.visitInsn(Opcodes.POP);
                            }
                        };
                    }
                }, 0);
                if (changed[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                if (constructors)
                    System.getProperties().put(CTOR_CALLBACK + ".error", failure.toString());
            }
        }

        static byte[] transformConstructors(byte[] bytes)
        {
            var reader = new ClassReader(bytes);
            var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            String scope = "com/_1c/g5/modeling/xtext/scoping/ISlicedScope";
            String descriptor = "(L" + scope + ";Ljava/util/Collection;Lorg/eclipse/emf/ecore/EObject;Z)Ljava/lang/Iterable;";
            int[] changed = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String methodDescriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, methodDescriptor, signature, exceptions);
                    if (!name.equals("createProposalsForCtors"))
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String methodName,
                            String callDescriptor, boolean isInterface)
                        {
                            if (owner.equals(scope) && methodName.equals("getAllElements")
                                && callDescriptor.equals("(Ljava/util/Collection;)Ljava/lang/Iterable;"))
                            {
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, reader.getClassName(), "isRussian", "Z");
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, reader.getClassName(),
                                    "comfort$constructorTypes", descriptor, false);
                                changed[0]++;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, methodName, callDescriptor, isInterface);
                        }
                    };
                }
            }, 0);
            if (changed[0] != 1)
                return null;
            var helper = writer.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                "comfort$constructorTypes", descriptor, null, null);
            helper.visitCode();
            EarlyWeaving.emitGetProperty(helper, CTOR_CALLBACK, "java/util/function/Function");
            helper.visitInsn(Opcodes.ICONST_3);
            helper.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
            for (int index = 0; index < 3; index++)
            {
                helper.visitInsn(Opcodes.DUP);
                helper.visitLdcInsn(index);
                if (index == 0)
                    helper.visitVarInsn(Opcodes.ALOAD, 2);
                else if (index == 1)
                    helper.visitVarInsn(Opcodes.ALOAD, 0);
                else
                {
                    helper.visitVarInsn(Opcodes.ILOAD, 3);
                    helper.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
                }
                helper.visitInsn(Opcodes.AASTORE);
            }
            helper.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                "(Ljava/lang/Object;)Ljava/lang/Object;", true);
            helper.visitInsn(Opcodes.DUP);
            Label fallback = new Label();
            helper.visitJumpInsn(Opcodes.IFNULL, fallback);
            helper.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Iterable");
            helper.visitInsn(Opcodes.ARETURN);
            helper.visitLabel(fallback);
            helper.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { "java/lang/Object" });
            helper.visitInsn(Opcodes.POP);
            helper.visitVarInsn(Opcodes.ALOAD, 0);
            helper.visitVarInsn(Opcodes.ALOAD, 1);
            helper.visitMethodInsn(Opcodes.INVOKEINTERFACE, scope, "getAllElements",
                "(Ljava/util/Collection;)Ljava/lang/Iterable;", true);
            helper.visitInsn(Opcodes.ARETURN);
            helper.visitMaxs(0, 4);
            helper.visitEnd();
            return writer.toByteArray();
        }
    }


    @SuppressWarnings("unchecked")
    public static boolean replaceVariableQuickfix(Object issue, Object acceptor)
    {
        Object callback = System.getProperties().get("tormozit.quickFixPresentation.createVariable"); //$NON-NLS-1$
        return callback instanceof BiPredicate<?, ?> predicate
            && ((BiPredicate<Object, Object>)predicate).test(issue, acceptor);
    }

    /** Подписи быстрых исправлений и подмена исправления неопределённой переменной. */
    private static final class QuickFixPresentationWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.ui.quickfix.BslQuickfixProvider"; //$NON-NLS-1$
        private static final String STATUS = "tormozit.quickFixPresentation.early"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new QuickFixPresentationWeaving(), null);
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
                {
                    woven.getDynamicImports().add("tormozit.early"); //$NON-NLS-1$
                    woven.setBytes(transformed);
                }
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
            var visitor = new ClassVisitor(Opcodes.ASM9, writer)
            {
                private int variableFixSites;

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!descriptor.equals( //$NON-NLS-1$
                        "(Lorg/eclipse/xtext/validation/Issue;Lorg/eclipse/xtext/ui/editor/quickfix/IssueResolutionAcceptor;)V")) //$NON-NLS-1$
                        return original;
                    if ("createVariable".equals(name)) //$NON-NLS-1$
                        return variableFix(original);
                    if (!"skipCheckQuickFix".equals(name)) //$NON-NLS-1$
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (opcode != Opcodes.INVOKEINTERFACE || !"org/eclipse/xtext/validation/Issue".equals(owner) //$NON-NLS-1$
                                || !"getMessage".equals(name) || !"()Ljava/lang/String;".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                return;
                            super.visitLdcInsn("(?s)\\R.*"); //$NON-NLS-1$
                            super.visitLdcInsn(""); //$NON-NLS-1$
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "replaceFirst", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", false); //$NON-NLS-1$
                            super.visitLdcInsn(":\\s*$"); //$NON-NLS-1$
                            super.visitLdcInsn(""); //$NON-NLS-1$
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "replaceFirst", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", false); //$NON-NLS-1$
                            changed.set(true);
                        }
                    };
                }

                private MethodVisitor variableFix(MethodVisitor original)
                {
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitFieldInsn(int opcode, String owner, String name, String descriptor)
                        {
                            // EDT уже проверила данные ошибки и отсекла повторяющееся исправление.
                            if (opcode == Opcodes.GETSTATIC
                                && "com/_1c/g5/v8/dt/bsl/ui/quickfix/Messages".equals(owner) //$NON-NLS-1$
                                && "BslQuickfixProvider_Create_variable_with_name".equals(name) //$NON-NLS-1$
                                && "Ljava/lang/String;".equals(descriptor)) //$NON-NLS-1$
                            {
                                Label stockFix = new Label();
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitVarInsn(Opcodes.ALOAD, 2);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator", //$NON-NLS-1$
                                    "replaceVariableQuickfix", "(Ljava/lang/Object;Ljava/lang/Object;)Z", false); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitJumpInsn(Opcodes.IFEQ, stockFix);
                                super.visitInsn(Opcodes.RETURN);
                                super.visitLabel(stockFix);
                                super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                                variableFixSites++;
                            }
                            super.visitFieldInsn(opcode, owner, name, descriptor);
                        }
                    };
                }
            };
            reader.accept(visitor, 0);
            return changed.get() && visitor.variableFixSites == 1 ? writer.toByteArray() : null;
        }
    }

    /** Записывает пару имён колонки в экспортный индекс EDT по формату полей структуры. */
    public static String encodeExportColumnName(String name, String nameRu)
    {
        if (name == null || nameRu == null || nameRu.isBlank() || nameRu.equals(name))
            return name;
        return name + '#' + nameRu;
    }

    /** Читает имя из экспортного индекса EDT. Записи с одним именем подходят обоим полям. */
    public static String decodeExportColumnName(String stored, boolean russian)
    {
        if (stored == null)
            return null;
        int separator = stored.indexOf('#');
        if (separator < 0)
            return stored;
        return russian ? stored.substring(separator + 1) : stored.substring(0, separator);
    }

    /** Сохраняет оба имени колонок в типах, возвращаемых экспортными методами. */
    private static final class ColumnExportNameWeaving implements WeavingHook
    {
        private static final String PREFIX = "com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider$";
        // Строка дерева наследует чтение и запись от строки таблицы.
        private static final Set<String> TARGETS = Set.of(
            PREFIX + "ValueTableTypeContainer", PREFIX + "ValueTableRowTypeContainer", PREFIX + "ValueTreeTypeContainer");
        private static final String PROPERTY = "com/_1c/g5/v8/dt/mcore/Property";
        private static final String DERIVED_PROPERTY = "com/_1c/g5/v8/dt/mcore/DerivedProperty";
        private static final String GET_NAME = "()Ljava/lang/String;";
        private static final String SET_NAME = "(Ljava/lang/String;)V";
        private static final String EXTRACT = "(Lcom/_1c/g5/v8/dt/mcore/Type;ILjava/util/Map;)V";
        private static final String GET_TYPES = "(Lorg/eclipse/emf/ecore/EObject;)Lcom/_1c/g5/v8/dt/mcore/TypeItem;";
        private static final String ACTIVATOR = "tormozit/early/Activator";

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new ColumnExportNameWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGETS.contains(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = transform(woven.getBytes());
                if (bytes == null)
                {
                    WeavingFailures.unmatched(woven, getClass());
                    return;
                }
                woven.getDynamicImports().add("tormozit.early");
                woven.setBytes(bytes);
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static byte[] transform(byte[] input)
        {
            var reader = new ClassReader(input);
            var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            var visitor = new ClassVisitor(Opcodes.ASM9, writer)
            {
                private int writeSites;
                private int nameReadSites;
                private int russianNameReadSites;
                private boolean alreadyReadsRussianName;

                boolean matched()
                {
                    return writeSites == 1 && nameReadSites == 1 && russianNameReadSites == 1
                        && !alreadyReadsRussianName;
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean extract = "extractDerivedProperty".equals(name) && EXTRACT.equals(descriptor);
                    boolean restore = "getTypes".equals(name) && GET_TYPES.equals(descriptor);
                    if (!extract && !restore)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private boolean tupleValue;
                        private boolean storedName;

                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            storedName = tupleValue && opcode == Opcodes.CHECKCAST && "java/lang/String".equals(type);
                            tupleValue = false;
                            super.visitTypeInsn(opcode, type);
                        }

                        @Override
                        public void visitVarInsn(int opcode, int varIndex)
                        {
                            tupleValue = false;
                            storedName = false;
                            super.visitVarInsn(opcode, varIndex);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            tupleValue = false;
                            storedName = false;
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf)
                        {
                            if (extract && opcode == Opcodes.INVOKEINTERFACE && PROPERTY.equals(owner)
                                && GET_NAME.equals(desc))
                            {
                                if ("getNameRu".equals(method))
                                    alreadyReadsRussianName = true;
                                if ("getName".equals(method))
                                {
                                    writeSites++;
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitMethodInsn(opcode, owner, method, desc, itf);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitMethodInsn(opcode, owner, "getNameRu", desc, itf);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, ACTIVATOR, "encodeExportColumnName",
                                        "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", false);
                                    return;
                                }
                            }
                            if (restore && storedName && opcode == Opcodes.INVOKEINTERFACE
                                && DERIVED_PROPERTY.equals(owner) && SET_NAME.equals(desc))
                            {
                                if ("setName".equals(method))
                                {
                                    nameReadSites++;
                                    decodeName(Opcodes.ICONST_0);
                                }
                                else if ("setNameRu".equals(method))
                                {
                                    russianNameReadSites++;
                                    decodeName(Opcodes.ICONST_1);
                                }
                            }
                            storedName = false;
                            tupleValue = restore && opcode == Opcodes.INVOKEVIRTUAL && "getFirst".equals(method)
                                && "()Ljava/lang/Object;".equals(desc)
                                && ("org/eclipse/xtext/util/Pair".equals(owner)
                                    || "org/eclipse/xtext/util/Triple".equals(owner));
                            super.visitMethodInsn(opcode, owner, method, desc, itf);
                        }

                        private void decodeName(int russian)
                        {
                            super.visitInsn(russian);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, ACTIVATOR, "decodeExportColumnName",
                                "(Ljava/lang/String;Z)Ljava/lang/String;", false);
                        }
                    };
                }
            };
            reader.accept(visitor, 0);
            return visitor.matched() ? writer.toByteArray() : null;
        }
    }

    /** Вычислители типов должны быть вплетены до загрузки; поздний Instrumentation может отсутствовать. */
    private static final class TypeComputationWeaving implements WeavingHook
    {
        private static final String STATUS = "tormozit.typeComputation.early"; //$NON-NLS-1$
        private static final String INFERRER = "com._1c.g5.v8.dt.form.resource.FormImplicitRefInferrer"; //$NON-NLS-1$
        private static final String INTERNAL_INFERRER = "com._1c.g5.v8.dt.internal.form.resource.FormImplicitRefInferrer";
        private static final String COMPUTER = "com._1c.g5.v8.dt.bsl.resource.TypesComputer"; //$NON-NLS-1$
        private static final String UNLOAD =
            "com._1c.g5.v8.dt.bsl.typesystem.UnloadRecordSetInvocationTypesComputer"; //$NON-NLS-1$
        private static final String TABULAR_UNLOAD = "tormozit.invocation.tabularUnload"; //$NON-NLS-1$
        private static final String ATTRIBUTE = "tormozit.formAttribute.types"; //$NON-NLS-1$
        private static final String BINARY = "tormozit.expression.plusTypes"; //$NON-NLS-1$
        private static final String ATTRIBUTE_ACCESS = "tormozit.formAttribute.accessTypes"; //$NON-NLS-1$
        private static final String INDEX_ACCESS = "tormozit.indexAccess.types"; //$NON-NLS-1$
        /** Состав таблиц в возврате экспортного метода. Список типов не подменяется. */
        private static final String EXPORTED = "tormozit.export.methodTypes"; //$NON-NLS-1$
        private final BundleContext context;

        private TypeComputationWeaving(BundleContext context)
        {
            this.context = context;
        }

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(ATTRIBUTE, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(BINARY, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(ATTRIBUTE_ACCESS, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(INDEX_ACCESS, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(EXPORTED, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(TABULAR_UNLOAD, (Function<Object[], Object>) args -> args[0]);
            context.registerService(WeavingHook.class, new TypeComputationWeaving(context), null);
            System.getProperties().put(STATUS, Boolean.TRUE);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String name = woven.getClassName();
            boolean inferrer = isFormInferrer(name);
            if (woven.getState() != WovenClass.TRANSFORMING
                || !inferrer && !COMPUTER.equals(name) && !UNLOAD.equals(name))
                return;
            try
            {
                byte[] bytes = transform(name, woven.getBytes());
                if (bytes == null)
                    throw new IllegalStateException("Type computation method not found: " + name); //$NON-NLS-1$
                woven.setBytes(bytes);
                System.getProperties().put(STATUS + "." + name, Boolean.TRUE); //$NON-NLS-1$
                reportTabularUnload(name, "woven=true"); //$NON-NLS-1$
            }
            catch (RuntimeException failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                System.getProperties().put(STATUS + "." + name, Boolean.FALSE); //$NON-NLS-1$
                reportTabularUnload(name, "woven=false failure=" + failure); //$NON-NLS-1$
                log("weaving failed " + name, failure); //$NON-NLS-1$
            }
        }

        @SuppressWarnings("unchecked")
        private static void reportTabularUnload(String name, String result)
        {
            if (UNLOAD.equals(name)
                && System.getProperties().get(TABULAR_UNLOAD + ".weaving") instanceof Consumer<?> observer) //$NON-NLS-1$
                ((Consumer<Object>)observer).accept(result);
        }

        private void log(String message, Throwable failure)
        {
            var reference = context.getServiceReference(FrameworkLog.class);
            if (reference == null)
                return;
            FrameworkLog log = context.getService(reference);
            try
            {
                if (log != null)
                    log.log(new FrameworkLogEntry("tormozit.comfort.early", //$NON-NLS-1$
                        FrameworkLogEntry.ERROR,
                        0, "[TypeComputationWeaving] " + message, 0, failure, null)); //$NON-NLS-1$
            }
            finally
            {
                context.ungetService(reference);
            }
        }

        private static boolean isFormInferrer(String className)
        {
            return INFERRER.equals(className) || INTERNAL_INFERRER.equals(className);
        }

        static byte[] transform(String className, byte[] bytes)
        {
            String owner = className.replace('.', '/');
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean property = new AtomicBoolean();
            AtomicBoolean binary = new AtomicBoolean();
            AtomicBoolean attributeAccess = new AtomicBoolean();
            AtomicBoolean indexAccess = new AtomicBoolean();
            AtomicBoolean exported = new AtomicBoolean();
            AtomicBoolean tabularUnload = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    String callback;
                    if (UNLOAD.equals(className) && "getTypes".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/bsl/model/Invocation;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = TABULAR_UNLOAD;
                        tabularUnload.set(true);
                    }
                    else if (isFormInferrer(className) && "inferProperty".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/form/model/FormAttribute;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Lcom/_1c/g5/v8/dt/mcore/DerivedProperty;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = ATTRIBUTE;
                        property.set(true);
                    }
                    else if (COMPUTER.equals(className) && "_compute".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/mcore/Property;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = ATTRIBUTE;
                        property.set(true);
                    }
                    else if (COMPUTER.equals(className) && "_compute".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/bsl/model/BinaryExpression;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = BINARY;
                        binary.set(true);
                    }
                    else if (COMPUTER.equals(className) && "_compute".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = ATTRIBUTE_ACCESS;
                        attributeAccess.set(true);
                    }
                    else if (COMPUTER.equals(className) && "_compute".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/bsl/model/IndexAccess;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = INDEX_ACCESS;
                        indexAccess.set(true);
                    }
                    else if (COMPUTER.equals(className) && "_compute".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/mcore/Method;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(descriptor)) //$NON-NLS-1$
                    {
                        callback = EXPORTED;
                        exported.set(true);
                    }
                    else
                        return mv;
                    String cast = org.objectweb.asm.Type.getReturnType(descriptor).getInternalName();
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String calledOwner, String calledName,
                            String calledDescriptor, boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, calledOwner, calledName, calledDescriptor, isInterface);
                            if (BINARY.equals(callback) && owner.equals(calledOwner)
                                && "computeTypes".equals(calledName) //$NON-NLS-1$
                                && "(Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(calledDescriptor)) //$NON-NLS-1$
                                emitCallback();
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN && !BINARY.equals(callback))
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
                            for (int index : new int[] {1, 3, 4})
                            {
                                super.visitInsn(Opcodes.DUP);
                                super.visitLdcInsn(index);
                                if (index == 4 && TABULAR_UNLOAD.equals(callback))
                                    super.visitInsn(Opcodes.ACONST_NULL);
                                else
                                    super.visitVarInsn(Opcodes.ALOAD, index == 1 ? 1 : index == 3 ? 0 : 2);
                                super.visitInsn(Opcodes.AASTORE);
                            }
                            super.visitInsn(Opcodes.DUP);
                            super.visitInsn(Opcodes.ICONST_2);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETFIELD, owner, "versionSupport", "Lcom/_1c/g5/v8/dt/platform/version/IRuntimeVersionSupport;"); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitInsn(Opcodes.AASTORE);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            super.visitTypeInsn(Opcodes.CHECKCAST, cast);
                        }
                    };
                }
            }, 0);
            return tabularUnload.get() || property.get()
                && (!COMPUTER.equals(className) || binary.get() && attributeAccess.get() && indexAccess.get()
                    && exported.get())
                ? writer.toByteArray() : null;
        }
    }

    private static final class BslDocCommentWeaving implements WeavingHook
    {
        private static final String PROP_AFTER_PARSE = "tormozit.bslDocComment.afterParse"; //$NON-NLS-1$
        private static final String TARGET_COMMENT =
            "com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment"; //$NON-NLS-1$
        private static final String TARGET_COMMENT_INTERNAL =
            "com/_1c/g5/v8/dt/bsl/documentation/comment/BslDocumentationComment"; //$NON-NLS-1$
        private static final String TARGET_UTILS =
            "com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils"; //$NON-NLS-1$
        private static final String TARGET_UTILS_INTERNAL =
            "com/_1c/g5/v8/dt/bsl/documentation/comment/BslCommentUtils"; //$NON-NLS-1$
        private static final String PARSE_VOID_DESC = "(Ljava/util/List;Ljava/util/List;)V"; //$NON-NLS-1$
        private static final String COMMENT_RETURN =
            "Lcom/_1c/g5/v8/dt/bsl/documentation/comment/BslDocumentationComment;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new BslDocCommentWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String name = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING
                || (!TARGET_COMMENT.equals(name) && !TARGET_UTILS.equals(name)))
                return;
            String status = PROP_AFTER_PARSE + ".weaving." + name; //$NON-NLS-1$
            try
            {
                byte[] bytes = transformClass(name.replace('.', '/'), woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                System.setProperty(status, bytes != null ? "woven (stack map frames preserved)" : "no matching methods"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError failure)
            {
                System.setProperty(status, failure.toString());
            }
        }

        private static byte[] transformClass(String internalName, byte[] classfileBuffer)
        {
            if (TARGET_COMMENT_INTERNAL.equals(internalName))
                return transformCommentClass(classfileBuffer);
            if (TARGET_UTILS_INTERNAL.equals(internalName))
                return transformUtilsClass(classfileBuffer);
            return null;
        }

        private static byte[] transformCommentClass(byte[] classfileBuffer)
        {
            ClassReader reader = new ClassReader(classfileBuffer);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            final AtomicBoolean touched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null)
                        return null;
                    if (("parse".equals(name) || "parseOldFormat".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
                        && PARSE_VOID_DESC.equals(descriptor))
                    {
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.RETURN)
                                {
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    emitCallback(this, TARGET_COMMENT_INTERNAL);
                                    touched.set(true);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    }
                    return mv;
                }
                @Override
                public void visitEnd()
                {
                    if (touched.get())
                        emitCallbackMethod(cv);
                    super.visitEnd();
                }
            }, 0);
            return touched.get() ? writer.toByteArray() : null;
        }

        private static byte[] transformUtilsClass(byte[] classfileBuffer)
        {
            ClassReader reader = new ClassReader(classfileBuffer);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            final AtomicBoolean touched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null)
                        return null;
                    if (!"parseTemplateComment".equals(name) && !"parse".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
                        return mv;
                    Type returnType = Type.getReturnType(descriptor);
                    if (!COMMENT_RETURN.equals(returnType.getDescriptor()))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                super.visitInsn(Opcodes.DUP);
                                emitCallback(this, TARGET_UTILS_INTERNAL);
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                @Override
                public void visitEnd()
                {
                    if (touched.get())
                        emitCallbackMethod(cv);
                    super.visitEnd();
                }
            }, 0);
            return touched.get() ? writer.toByteArray() : null;
        }

        private static final String CALLBACK_METHOD = "comfort$bslDocCommentAfterParse"; //$NON-NLS-1$
        private static final String CALLBACK_DESCRIPTOR = "(Ljava/lang/Object;)V"; //$NON-NLS-1$

        private static void emitCallback(MethodVisitor mv, String owner)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, owner, CALLBACK_METHOD, CALLBACK_DESCRIPTOR, false);
        }

        // Ветвление находится в новом методе, кадры стека методов EDT сохраняются.
        private static void emitCallbackMethod(ClassVisitor visitor)
        {
            MethodVisitor mv = visitor.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                CALLBACK_METHOD, CALLBACK_DESCRIPTOR, null, null);
            mv.visitCode();
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(PROP_AFTER_PARSE);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            Label skip = new Label();
            mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Consumer"); //$NON-NLS-1$
            mv.visitJumpInsn(Opcodes.IFEQ, skip);
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                CALLBACK_DESCRIPTOR, true);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitLabel(skip);
            mv.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
            mv.visitInsn(Opcodes.POP);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }

    /** Классы комментариев и формы могут загрузиться до основного бандла. */
    private static final class FormDataWeaving implements WeavingHook
    {
        private static final String PREFIX = "tormozit.formData."; //$NON-NLS-1$
        private static final String COMMENT = "com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment"; //$NON-NLS-1$
        private static final String CONVERTER = "com._1c.g5.v8.dt.internal.platform.core.uconverter.UObjectConverterServiceProvider"; //$NON-NLS-1$
        private static final String DOCUMENTATION = "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"; //$NON-NLS-1$
        private static final String PAGE = "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PageUtil"; //$NON-NLS-1$
        private static final String RETURN_MEMO = "returnMemo"; //$NON-NLS-1$
        private static final String FORM_LINK_CONTEXT = "formLinkContext"; //$NON-NLS-1$
        private static final String VALUE_TABLE_ROW_AVAILABLE = "valueTableRowAvailable"; //$NON-NLS-1$
        private static final String CONTEXT_DEF = "com/_1c/g5/v8/dt/mcore/ContextDef"; //$NON-NLS-1$
        private static final String VALUE_TABLE_DESCRIPTOR = "(Lcom/_1c/g5/v8/dt/mcore/Type;" //$NON-NLS-1$
            + "Lorg/eclipse/emf/ecore/EObject;Lorg/eclipse/xtext/scoping/IScope;)Lcom/_1c/g5/v8/dt/mcore/Type;"; //$NON-NLS-1$
        /** Закрытый {@code computeReturnTypes} с множеством посещённых: вход запоминания типов возврата. */
        private static final String RETURN_TYPES_DESCRIPTOR = "(Lorg/eclipse/xtext/scoping/IScope;" //$NON-NLS-1$
            + "Lorg/eclipse/xtext/scoping/IScopeProvider;Lorg/eclipse/xtext/naming/IQualifiedNameConverter;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/bsl/documentation/comment/BslMultiLineCommentDocumentationProvider;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/core/platform/IV8ProjectManager;ZLorg/eclipse/emf/ecore/EObject;Ljava/util/Set;" //$NON-NLS-1$
            + "Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)Ljava/util/Collection;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            for (String operation : List.of("comment", "convert", "reference", "html", "property", "docDependency", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
                FORM_LINK_CONTEXT))
                System.getProperties().putIfAbsent(PREFIX + operation, (Function<Object[], Object>) args -> args[0]);
            // null — штатный расчёт; основной бандл подставляет запомненный результат.
            System.getProperties().putIfAbsent(PREFIX + RETURN_MEMO, (Function<Object[], Object>) args -> null);
            System.getProperties().putIfAbsent(PREFIX + VALUE_TABLE_ROW_AVAILABLE,
                (BiPredicate<Object, Object>) (source, scope) -> true);
            context.registerService(WeavingHook.class, new FormDataWeaving(), null);
            System.getProperties().put(PREFIX + "early", Boolean.TRUE); //$NON-NLS-1$
        }

        private static final Set<String> TARGETS = Set.of(COMMENT, CONVERTER, DOCUMENTATION, PAGE);

        @Override
        public void weave(WovenClass woven)
        {
            String name = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGETS.contains(name))
                return;
            try
            {
                byte[] bytes = transform(name, woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
                throw failure;
            }
        }

        static byte[] transform(String className, byte[] bytes)
        {
            if (!TARGETS.contains(className))
                return null;
            byte[] isolated = COMMENT.equals(className) ? isolateDocumentedCollectionMembers(bytes) : null;
            ClassReader reader = new ClassReader(isolated != null ? isolated : bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean touched = new AtomicBoolean(isolated != null);
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (visitor != null && COMMENT.equals(className) && "processValueTableType".equals(name) //$NON-NLS-1$
                        && VALUE_TABLE_DESCRIPTOR.equals(descriptor) && (access & Opcodes.ACC_STATIC) == 0)
                    {
                        touched.set(true);
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override public void visitCode()
                            {
                                super.visitCode();
                                var available = new Label();
                                EarlyWeaving.emitGetProperty(mv, PREFIX + VALUE_TABLE_ROW_AVAILABLE, "java/util/function/BiPredicate"); //$NON-NLS-1$
                                mv.visitVarInsn(Opcodes.ALOAD, 2);
                                mv.visitVarInsn(Opcodes.ALOAD, 3);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                                mv.visitJumpInsn(Opcodes.IFNE, available);
                                mv.visitVarInsn(Opcodes.ALOAD, 1);
                                mv.visitInsn(Opcodes.ARETURN);
                                mv.visitLabel(available);
                                mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            }
                        };
                    }
                    if (visitor != null && COMMENT.equals(className) && "computeReturnTypes".equals(name) //$NON-NLS-1$
                        && RETURN_TYPES_DESCRIPTOR.equals(descriptor) && (access & Opcodes.ACC_STATIC) == 0)
                    {
                        // Пролог: r = returnMemo([this, аргументы…]); if (r != null) return r;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                Label stock = new Label();
                                org.objectweb.asm.Type[] args = org.objectweb.asm.Type.getArgumentTypes(descriptor);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PREFIX + RETURN_MEMO);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitIntInsn(Opcodes.BIPUSH, args.length + 1);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.AASTORE);
                                int slot = 1;
                                for (int i = 0; i < args.length; i++)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitIntInsn(Opcodes.BIPUSH, i + 1);
                                    if (args[i].getSort() == org.objectweb.asm.Type.BOOLEAN)
                                    {
                                        super.visitVarInsn(Opcodes.ILOAD, slot);
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                            "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$
                                    }
                                    else
                                        super.visitVarInsn(Opcodes.ALOAD, slot);
                                    super.visitInsn(Opcodes.AASTORE);
                                    slot += args[i].getSize();
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                super.visitJumpInsn(Opcodes.IFNULL, stock);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Collection"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.ARETURN);
                                super.visitLabel(stock);
                                // Кадр относительно начального: локальные — параметры метода, на стеке null.
                                super.visitFrame(Opcodes.F_SAME1, 0, null, 1, new Object[] {"java/lang/Object"}); //$NON-NLS-1$
                                super.visitInsn(Opcodes.POP);
                                touched.set(true);
                                System.getProperties().put(PREFIX + RETURN_MEMO + ".woven", Boolean.TRUE); //$NON-NLS-1$
                            }
                        };
                    }
                    if (visitor != null && COMMENT.equals(className)
                        && "computeTypesByLinkPart".equals(name)) //$NON-NLS-1$
                    {
                        // Слот множества посещённых методов (единственный параметр Set) — третьим
                        // аргументом колбэка: по нему основной бандл пропускает разбор
                        // комментария уже посещённой функции.
                        int slot = (access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
                        int found = -1;
                        for (org.objectweb.asm.Type arg : org.objectweb.asm.Type.getArgumentTypes(descriptor))
                        {
                            if ("Ljava/util/Set;".equals(arg.getDescriptor())) //$NON-NLS-1$
                                found = found == -1 ? slot : -2;
                            slot += arg.getSize();
                        }
                        final int visitedSlot = found;
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            private Label missingFormContext;

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called,
                                String desc, boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                if (opcode == Opcodes.INVOKEINTERFACE && "com/_1c/g5/v8/dt/form/model/Form".equals(owner) //$NON-NLS-1$
                                    && "getFormContext".equals(called) && ("()L" + CONTEXT_DEF + ";").equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                {
                                    // Слот 12 — форма, 8 — исходный EObject, 14 — копия платформенного типа формы.
                                    DynamicFeatureWeaving.callbackResult(this, PREFIX + FORM_LINK_CONTEXT, CONTEXT_DEF,
                                        12, 8, 14);
                                    missingFormContext = new Label();
                                    // [список, контекст] → [список, базовый тип, контекст].
                                    super.visitVarInsn(Opcodes.ALOAD, 14);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitJumpInsn(Opcodes.IFNULL, missingFormContext);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.POP);
                                    touched.set(true);
                                }
                                if (opcode != Opcodes.INVOKESTATIC
                                    || !"com/_1c/g5/v8/dt/bsl/documentation/comment/BslCommentUtils".equals(owner) //$NON-NLS-1$
                                    || !"getObjectByLinkPart".equals(called)) //$NON-NLS-1$
                                    return;
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PREFIX + "docDependency"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitInsn(visitedSlot >= 0 ? Opcodes.ICONST_3 : Opcodes.ICONST_2);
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
                                if (visitedSlot >= 0)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_2);
                                    super.visitVarInsn(Opcodes.ALOAD, visitedSlot);
                                    super.visitInsn(Opcodes.AASTORE);
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/emf/ecore/EObject"); //$NON-NLS-1$
                                touched.set(true);
                            }

                            @Override
                            public void visitMaxs(int maxStack, int maxLocals)
                            {
                                if (missingFormContext != null)
                                {
                                    // Нет контекста формы: сохраняем платформенный тип и его исходный контекст.
                                    super.visitLabel(missingFormContext);
                                    super.visitFrame(Opcodes.F_FULL, 0, null, 3,
                                        new Object[] { "org/eclipse/emf/common/util/EList", //$NON-NLS-1$
                                            "com/_1c/g5/v8/dt/mcore/Type", CONTEXT_DEF }); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.POP);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.POP);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/stream/Stream", "ofNullable", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/util/stream/Stream;", true); //$NON-NLS-1$
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/stream/Stream", "toList", //$NON-NLS-1$ //$NON-NLS-2$
                                        "()Ljava/util/List;", true); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.ARETURN);
                                }
                                super.visitMaxs(maxStack, maxLocals);
                            }
                        };
                    }
                    if (visitor != null && DOCUMENTATION.equals(className)
                        && "getDocByProperty".equals(name) //$NON-NLS-1$
                        && descriptor.startsWith("(Lcom/_1c/g5/v8/dt/mcore/Property;")) //$NON-NLS-1$
                    {
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PREFIX + "property"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.ICONST_2);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitVarInsn(Opcodes.ALOAD, 3);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/mcore/Property"); //$NON-NLS-1$
                                super.visitVarInsn(Opcodes.ASTORE, 1);
                                touched.set(true);
                            }
                        };
                    }
                    String operation;
                    int[] slots;
                    if (COMMENT.equals(className) && ("computeTypes".equals(name) //$NON-NLS-1$
                        || "computeParameterTypes".equals(name)) //$NON-NLS-1$
                        && descriptor.endsWith(")Ljava/util/Collection;")) //$NON-NLS-1$
                    {
                        operation = "comment"; //$NON-NLS-1$
                        slots = new int[] {"computeTypes".equals(name) ? 1 : -1, 8}; //$NON-NLS-1$
                    }
                    else if (CONVERTER.equals(className) && "convert".equals(name) //$NON-NLS-1$
                        && descriptor.startsWith("(Lcom/_1c/g5/v8/dt/mcore/TypeItem;")) //$NON-NLS-1$
                    {
                        operation = "convert"; //$NON-NLS-1$
                        slots = new int[] {1};
                    }
                    else if (DOCUMENTATION.equals(className) && "convertTypeItemToReference".equals(name)) //$NON-NLS-1$
                    {
                        operation = "reference"; //$NON-NLS-1$
                        slots = new int[] {1, 2};
                    }
                    else if (PAGE.equals(className) && ("generateReferenceFullHtml".equals(name) //$NON-NLS-1$
                        || "generateReferenceShortHtml".equals(name))) //$NON-NLS-1$
                    {
                        operation = "html"; //$NON-NLS-1$
                        slots = new int[] {0};
                    }
                    else
                        return visitor;
                    if (visitor == null)
                        return null;
                    return new MethodVisitor(Opcodes.ASM9, visitor)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PREFIX + operation);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitLdcInsn(slots.length + 1);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP_X1);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitInsn(Opcodes.AASTORE);
                                for (int index = 0; index < slots.length; index++)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(index + 1);
                                    if (slots[index] < 0)
                                        super.visitInsn(Opcodes.ACONST_NULL);
                                    else
                                        super.visitVarInsn(Opcodes.ALOAD, slots[index]);
                                    super.visitInsn(Opcodes.AASTORE);
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST,
                                    org.objectweb.asm.Type.getReturnType(descriptor).getInternalName());
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return touched.get() ? writer.toByteArray() : null;
        }

        /**
         * EDT bsl.comment 6.1.0.v202605050943: тип из комментария ссылается на члены исходного типа.
         * «Колонки», «Строки», «Родитель» и сигнатуры методов меняются на собственных копиях.
         */
        private static byte[] isolateDocumentedCollectionMembers(byte[] bytes)
        {
            String comment = COMMENT.replace('.', '/');
            String type = "com/_1c/g5/v8/dt/mcore/Type"; //$NON-NLS-1$
            String property = "com/_1c/g5/v8/dt/mcore/Property"; //$NON-NLS-1$
            String methodType = "com/_1c/g5/v8/dt/mcore/Method"; //$NON-NLS-1$
            String lookup = "(L" + type + ";Ljava/lang/String;)Ljava/util/Optional;"; //$NON-NLS-1$ //$NON-NLS-2$
            String processTree = "(L" + type + ";L" + type + ";Lorg/eclipse/emf/ecore/EObject;" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + "Lorg/eclipse/xtext/scoping/IScope;)L" + type + ";"; //$NON-NLS-1$ //$NON-NLS-2$
            String processColumn = "(L" + property + ";ZLjava/lang/String;Lorg/eclipse/xtext/scoping/IScope;" //$NON-NLS-1$ //$NON-NLS-2$
                + "Lorg/eclipse/emf/ecore/EObject;L" + type + ";)L" + type + ";"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            String replaceReturn = "(L" + methodType + ";L" + type + ";Ljava/lang/String;L" + type + ";)V"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            String ownProperty = "cloneAndMovePropertyByNameFromContextDefWithRefItem"; //$NON-NLS-1$
            String columnProperty = "processColumnProperty"; //$NON-NLS-1$
            String methodReturn = "replaceReturnTypeInMethod"; //$NON-NLS-1$
            List<String> expected = List.of("Rows", "Parent", "Parent", "Rows"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            var lookedUp = new java.util.ArrayList<String>();
            var ownershipChecks = new java.util.HashMap<String, Integer>();
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean tree = "processValueTreeType".equals(name) && processTree.equals(descriptor); //$NON-NLS-1$
                    int ownerSlot;
                    if (ownProperty.equals(name) && lookup.equals(descriptor))
                        ownerSlot = 1;
                    else if (methodReturn.equals(name) && replaceReturn.equals(descriptor))
                        ownerSlot = 2;
                    else if (columnProperty.equals(name) && processColumn.equals(descriptor))
                        ownerSlot = 6;
                    else
                        ownerSlot = -1;
                    if (visitor == null || !tree && ownerSlot < 0)
                        return visitor;
                    String memberType = ownerSlot == 2 ? methodType : property;
                    return new MethodVisitor(Opcodes.ASM9, visitor)
                    {
                        private Object propertyName;
                        private boolean compareOwner;

                        @Override
                        public void visitLdcInsn(Object value)
                        {
                            propertyName = value;
                            super.visitLdcInsn(value);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf)
                        {
                            if (tree && comment.equals(owner) && lookup.equals(desc) && "findPropertyByName".equals(method)) //$NON-NLS-1$
                            {
                                // Первый поиск «Строки» обрабатывает штатный processColumnProperty.
                                if (!lookedUp.isEmpty())
                                    method = ownProperty;
                                lookedUp.add(String.valueOf(propertyName));
                            }
                            if (ownerSlot >= 0 && opcode == Opcodes.INVOKEINTERFACE && memberType.equals(owner)
                                && "eResource".equals(method) && "()Lorg/eclipse/emf/ecore/resource/Resource;".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                // Оставляем исходный член только в собственном отсоединённом контексте.
                                super.visitInsn(Opcodes.DUP);
                                super.visitMethodInsn(opcode, owner, method, desc, itf);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "isNull", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(opcode, owner, "eContainer", "()Lorg/eclipse/emf/ecore/EObject;", true); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitVarInsn(Opcodes.ALOAD, ownerSlot);
                                super.visitMethodInsn(opcode, type, "getContextDef", "()L" + CONTEXT_DEF + ";", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "equals", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                                super.visitInsn(Opcodes.IAND);
                                compareOwner = true;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, itf);
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label)
                        {
                            if (compareOwner)
                            {
                                compareOwner = false;
                                if (opcode == Opcodes.IFNULL)
                                {
                                    ownershipChecks.merge(name, 1, Integer::sum);
                                    opcode = Opcodes.IFNE;
                                }
                            }
                            super.visitJumpInsn(opcode, label);
                        }
                    };
                }
            }, 0);
            return lookedUp.equals(expected) && ownershipChecks.equals(Map.of(ownProperty, 1, columnProperty, 1, methodReturn, 1))
                ? writer.toByteArray() : null;
        }
    }

    /** Вычислитель BSL загружается до основного бандла: вплетение ставится здесь. */
    /** Штатный EMF-список с сериализацией операций записи результатов расчёта членов. */
    public static final class DynamicFeatureEntries<E> extends EObjectContainmentEList.Unsettable<E>
    {
        private static final long serialVersionUID = 1L;

        public DynamicFeatureEntries(Class<?> dataClass, InternalEObject owner, int featureId)
        {
            super(dataClass, owner, featureId);
        }

        @Override
        public synchronized boolean addAll(Collection<? extends E> entries)
        {
            return super.addAll(entries);
        }

        @Override
        public synchronized void clear()
        {
            super.clear();
        }

        @Override
        public synchronized void unset()
        {
            super.unset();
        }

        @Override
        public synchronized boolean isSet()
        {
            return super.isSet();
        }

        @Override
        public synchronized NotificationChain basicRemove(Object entry, NotificationChain notifications)
        {
            return super.basicRemove(entry, notifications);
        }

        @Override
        public synchronized Object[] toArray()
        {
            return super.toArray();
        }

        @Override
        public java.util.Spliterator<E> spliterator()
        {
            return new ArrayList<>(this).spliterator();
        }
    }

    /** Снимок для обхода containment и потребителей штатного расчёта членов. */
    public static Object snapshotDynamicFeatureEntries(Object value)
    {
        return value instanceof DynamicFeatureEntries<?> entries ? new ArrayList<>(entries) : value;
    }

    /** Неразрешающий обход EMF читает список через InternalEList.basicGet. */
    public static Object snapshotDynamicFeatureContents(Object value)
    {
        if (!(value instanceof DynamicFeatureEntries<?> entries))
            return value;
        synchronized (entries)
        {
            // Конструктор читает размер и массив отдельными вызовами.
            return new NotifyingInternalEListImpl<>(entries);
        }
    }

    private static final class DynamicFeatureEntriesWeaving implements WeavingHook
    {
        private static final String MODEL = "com._1c.g5.v8.dt.bsl.model.impl.DynamicFeatureAccessImpl";
        private static final String COMPUTER = "com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer";
        private static final String ITERATOR = "org.eclipse.emf.ecore.util.EContentsEList$FeatureIteratorImpl";
        private static final String ORIGINAL_LIST = "org/eclipse/emf/ecore/util/EObjectContainmentEList$Unsettable";
        private static final String SAFE_LIST = "tormozit/early/Activator$DynamicFeatureEntries";
        private static final String CONSTRUCTOR = "(Ljava/lang/Class;Lorg/eclipse/emf/ecore/InternalEObject;I)V";

        @Override
        public void weave(WovenClass woven)
        {
            String target = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING
                || !(MODEL.equals(target) || COMPUTER.equals(target) || ITERATOR.equals(target)))
                return;
            try
            {
                byte[] bytes = transform(target, woven.getBytes());
                if (bytes == null)
                    WeavingFailures.unmatched(woven, getClass());
                else
                {
                    if (!woven.getDynamicImports().contains("tormozit.early"))
                        woven.getDynamicImports().add("tormozit.early");
                    woven.setBytes(bytes);
                }
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }

        private static void snapshot(MethodVisitor visitor)
        {
            visitor.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator", "snapshotDynamicFeatureEntries",
                "(Ljava/lang/Object;)Ljava/lang/Object;", false);
        }

        static byte[] transform(String target, byte[] bytes)
        {
            boolean model = MODEL.equals(target);
            boolean iterator = ITERATOR.equals(target);
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] sites = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    boolean listGetter = model && "getFeatureEntries".equals(name)
                        && "()Lorg/eclipse/emf/common/util/EList;".equals(descriptor);
                    boolean contents = iterator && ("hasNext".equals(name) || "hasPrevious".equals(name))
                        && "()Z".equals(descriptor);
                    boolean memberEntries = !model && !iterator && descriptor.endsWith(")Ljava/util/List;")
                        && ("getObjectForPartByIndex".equals(name) || "getLastObject".equals(name));
                    MethodVisitor method = super.visitMethod(listGetter ? access | Opcodes.ACC_SYNCHRONIZED : access,
                        name, descriptor, signature, exceptions);
                    if (method == null || !(listGetter || contents || memberEntries))
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            if (listGetter && opcode == Opcodes.NEW && ORIGINAL_LIST.equals(type))
                            {
                                type = SAFE_LIST;
                                sites[0]++;
                            }
                            super.visitTypeInsn(opcode, type);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            if (listGetter && opcode == Opcodes.INVOKESPECIAL && ORIGINAL_LIST.equals(owner)
                                && "<init>".equals(name) && CONSTRUCTOR.equals(descriptor))
                            {
                                owner = SAFE_LIST;
                                sites[1]++;
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (contents && opcode == Opcodes.INVOKEINTERFACE && "org/eclipse/emf/ecore/EObject".equals(owner)
                                && "eGet".equals(name)
                                && "(Lorg/eclipse/emf/ecore/EStructuralFeature;Z)Ljava/lang/Object;".equals(descriptor))
                            {
                                mv.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator",
                                    "snapshotDynamicFeatureContents", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                sites[0]++;
                            }
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (memberEntries && opcode == Opcodes.ARETURN)
                            {
                                snapshot(mv);
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/List");
                                sites[0]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            boolean matched = model ? sites[0] == 1 && sites[1] == 1 : iterator ? sites[0] == 2 : sites[0] > 0;
            return matched ? writer.toByteArray() : null;
        }
    }

    private static final class DynamicFeatureWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer"; //$NON-NLS-1$
        private static final String NAMING_TARGET =
            "com._1c.g5.v8.dt.bsl.typesystem.NamingCollectionServiceProvider"; //$NON-NLS-1$
        private static final String PROP_NAMING = "tormozit.dynamicFeatureAccess.namingCollections"; //$NON-NLS-1$
        private static final String PROP_PROPERTY_TRACE = "tormozit.dynamicFeatureAccess.propertyTrace"; //$NON-NLS-1$
        /** Результат {@code getAllMethodAndProperties}: члены по типам-владельцам для подписи «~ Владелец». */
        private static final String PROP_ALL_MEMBERS = "tormozit.dynamicFeatureAccess.allMembers"; //$NON-NLS-1$
        private static final String PROP_PROPERTY_PAIRS = "tormozit.dynamicFeatureAccess.propertyPairs"; //$NON-NLS-1$
        private static final String RESOURCE_ARG = "Lorg/eclipse/emf/ecore/resource/Resource;"; //$NON-NLS-1$
        private static final String ALL_MEMBERS_DESC = "(Ljava/util/List;Lorg/eclipse/emf/ecore/resource/Resource;)" //$NON-NLS-1$
            + "Ljava/util/Collection;"; //$NON-NLS-1$
        /**
         * Список типов на входе обоих методов поиска членов: {@code {типы, ресурс}} → тот же или дополненный список.
         * Неспециализированный тип элемента формы получает члены всех своих расширений.
         */
        private static final String PROP_FORM_ITEM_TYPES = "tormozit.dynamicFeatureAccess.formItemTypes"; //$NON-NLS-1$
        /**
         * То же для поиска методов проверкой члена после точки: он берёт у типа только собственные методы, поэтому
         * к абстрактному «ОбъектМетаданных» добавляются его наследники.
         */
        private static final String PROP_METHOD_TYPES = "tormozit.dynamicFeatureAccess.methodTypes"; //$NON-NLS-1$
        /** То же для поиска свойств: {@code {типы, ресурс, имя}} → типы. */
        private static final String PROP_PROPERTY_TYPES = "tormozit.dynamicFeatureAccess.propertyTypes"; //$NON-NLS-1$
        /**
         * Тип части цепочки при её разборе ({@code getTypesForPartByIndex}): {@code {типы, части, индекс}} → типы.
         * Разбор берёт тип найденного члена, а не обращения в тексте, и без этого не видит сужения по условию.
         */
        private static final String PROP_PART_TYPES = "tormozit.dynamicFeatureAccess.partTypes"; //$NON-NLS-1$
        /** Результат {@code getLastObject}: {@code {записи, обращение}} → записи. */
        private static final String PROP_LAST_OBJECT = "tormozit.dynamicFeatureAccess.lastObject"; //$NON-NLS-1$
        private static final String PART_TYPES_DESC = "(Ljava/util/List;ILcom/_1c/g5/v8/dt/mcore/util/Environments;" //$NON-NLS-1$
            + "Lorg/eclipse/xtext/util/CancelIndicator;)Ljava/util/List;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(PROP_NAMING, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_METHOD_TYPES, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_PROPERTY_TYPES, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_PART_TYPES, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_LAST_OBJECT, (Function<Object[], Object>) args -> args[0]);
            // Основной бандл позже заменит эти функции; до него результат строго штатный.
            System.getProperties().putIfAbsent(PROP_PROPERTY_TRACE, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_ALL_MEMBERS, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_PROPERTY_PAIRS, (Function<Object[], Object>) args -> args[0]);
            System.getProperties().putIfAbsent(PROP_FORM_ITEM_TYPES, (Function<Object[], Object>) args -> args[0]);
            context.registerService(WeavingHook.class, new DynamicFeatureWeaving(), null);
        }

        /** В начале метода: {@code types = функция({types, resource})}; {@code types} — локальная 1. */
        private static void expandTypesAtEntry(MethodVisitor mv, int resourceLocal, String castTo, String property,
            int nameLocal)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(property);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitInsn(nameLocal >= 0 ? Opcodes.ICONST_3 : Opcodes.ICONST_2);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitVarInsn(Opcodes.ALOAD, resourceLocal);
            mv.visitInsn(Opcodes.AASTORE);
            if (nameLocal >= 0)
            {
                // Третий элемент — искомое имя члена
                mv.visitInsn(Opcodes.DUP);
                mv.visitInsn(Opcodes.ICONST_2);
                mv.visitVarInsn(Opcodes.ALOAD, nameLocal);
                mv.visitInsn(Opcodes.AASTORE);
            }
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, castTo);
            mv.visitVarInsn(Opcodes.ASTORE, 1);
        }

        @Override
        public void weave(WovenClass woven)
        {
            boolean naming = NAMING_TARGET.equals(woven.getClassName());
            if (woven.getState() != WovenClass.TRANSFORMING || !naming && !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] transformed = naming ? transformNaming(woven.getBytes()) : transform(woven.getBytes());
                if (transformed != null)
                {
                    if (!naming)
                        woven.getDynamicImports().add("tormozit.early"); //$NON-NLS-1$
                    woven.setBytes(transformed);
                }
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }

        private static void callbackResult(MethodVisitor mv, String callback, String resultType, int... locals)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(callback);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.SWAP);
            mv.visitIntInsn(Opcodes.BIPUSH, locals.length + 1);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP_X1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE);
            for (int index = 0; index < locals.length; index++)
            {
                mv.visitInsn(Opcodes.DUP);
                mv.visitIntInsn(Opcodes.BIPUSH, index + 1);
                mv.visitVarInsn(Opcodes.ALOAD, locals[index]);
                mv.visitInsn(Opcodes.AASTORE);
            }
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, resultType);
        }

        /** Реестр дополняется перед кэшированием по версии платформы, одновременно для обоих его потребителей. */
        static byte[] transformNaming(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean touched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"readNamingCollection".equals(name) //$NON-NLS-1$
                        || !"(Lcom/_1c/g5/v8/dt/platform/version/Version;)Ljava/util/Map;".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                callbackResult(this, PROP_NAMING, "java/util/Map", 1); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return touched.get() ? writer.toByteArray() : null;
        }

        private static final String PROPERTY_DESC = "(Ljava/util/Collection;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/mcore/util/Environments;Ljava/lang/String;Z" //$NON-NLS-1$
            + "Lorg/eclipse/emf/ecore/resource/Resource;Lorg/eclipse/xtext/util/CancelIndicator;)Ljava/util/List;"; //$NON-NLS-1$

        private static final String METHOD_DESC = "(Ljava/util/Collection;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/mcore/util/Environments;Ljava/lang/String;IZ" //$NON-NLS-1$
            + "Lorg/eclipse/emf/ecore/resource/Resource;Lorg/eclipse/xtext/util/CancelIndicator;)Ljava/util/List;"; //$NON-NLS-1$

        static byte[] transform(byte[] classfileBuffer)
        {
            ClassReader reader = new ClassReader(classfileBuffer);
            // Добавленный вызов не меняет ветвление и типы локальных переменных.
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean touched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    int propertyResource = switch (name)
                    {
                        case "getAllProperties", "getAllPropertiesFromRefContextDef" -> //$NON-NLS-1$ //$NON-NLS-2$
                            descriptor.equals("(Ljava/util/Collection;" + RESOURCE_ARG + ")Ljava/util/Collection;") ? 2 : -1; //$NON-NLS-1$ //$NON-NLS-2$
                        case "getAllMockPropertiesFromRefContextDef" -> //$NON-NLS-1$
                            descriptor.equals("(Ljava/util/Collection;Ljava/lang/String;" //$NON-NLS-1$
                                + RESOURCE_ARG + ")Ljava/util/Collection;") ? 3 : -1; //$NON-NLS-1$
                        case "getAllPropertiesWithoutRefContextDef" -> //$NON-NLS-1$
                            descriptor.equals("(Ljava/util/Collection;Ljava/lang/String;" + RESOURCE_ARG //$NON-NLS-1$
                                + "Lorg/eclipse/xtext/util/CancelIndicator;)Ljava/util/Collection;") ? 3 : -1; //$NON-NLS-1$
                        default -> -1;
                    };
                    if (mv != null && propertyResource >= 0)
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    callbackResult(this, PROP_PROPERTY_PAIRS, "java/util/Collection", propertyResource); //$NON-NLS-1$
                                    touched.set(true);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    // BslUtil.getRealObject заново берёт окружение узла при разрешении вызываемого метода.
                    if (mv != null && "getLastObject".equals(name) && descriptor.equals( //$NON-NLS-1$
                        "(Lcom/_1c/g5/v8/dt/bsl/model/DynamicFeatureAccess;Lcom/_1c/g5/v8/dt/mcore/util/Environments;Z)Ljava/util/List;")) //$NON-NLS-1$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                ArrayElementTypesWeaving.adjustTypeHintEnvironments(this);
                                touched.set(true);
                            }

                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                    callbackResult(this, PROP_LAST_OBJECT, "java/util/List", 1); //$NON-NLS-1$
                                super.visitInsn(opcode);
                            }
                        };
                    if (mv != null && "getAllMethodAndProperties".equals(name) && ALL_MEMBERS_DESC.equals(descriptor)) //$NON-NLS-1$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                expandTypesAtEntry(this, 2, "java/util/List", PROP_FORM_ITEM_TYPES, -1); //$NON-NLS-1$
                                touched.set(true);
                            }

                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    callbackResult(this, PROP_ALL_MEMBERS, "java/util/Collection", 2); //$NON-NLS-1$
                                    touched.set(true);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    // Тип части цепочки: результат → функция({результат, части, индекс}). Локальные: 1 — части, 2 — индекс.
                    if (mv != null && "getTypesForPartByIndex".equals(name) && PART_TYPES_DESC.equals(descriptor)) //$NON-NLS-1$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method, String descriptor,
                                boolean isInterface)
                            {
                                if (opcode == Opcodes.INVOKEINTERFACE && "java/util/List".equals(owner) //$NON-NLS-1$
                                    && "iterator".equals(method) && "()Ljava/util/Iterator;".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "tormozit/early/Activator", //$NON-NLS-1$
                                        "stableListIterator", "(Ljava/util/List;)Ljava/util/Iterator;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                    touched.set(true);
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }

                            @Override
                            public void visitInsn(int opcode)
                            {
                                if (opcode == Opcodes.ARETURN)
                                {
                                    // Стек: результат.
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                        "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                    super.visitLdcInsn(PROP_PART_TYPES);
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.SWAP);
                                    // Стек: функция, результат.
                                    super.visitInsn(Opcodes.ICONST_3);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.DUP_X1);
                                    super.visitInsn(Opcodes.SWAP);
                                    // Стек: функция, массив, массив, результат.
                                    super.visitInsn(Opcodes.ICONST_0);
                                    super.visitInsn(Opcodes.SWAP);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_1);
                                    super.visitVarInsn(Opcodes.ALOAD, 1);
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_2);
                                    super.visitVarInsn(Opcodes.ILOAD, 2);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(I)Ljava/lang/Integer;", false); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                    super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/List"); //$NON-NLS-1$
                                    touched.set(true);
                                }
                                super.visitInsn(opcode);
                            }
                        };
                    // Поиск методов (проверка члена после точки): типы расширяются так же, как для свойств.
                    // Локальные: 1 — типы, 6 — ресурс.
                    if (mv != null && "getObjectFromContextDefOfTypes".equals(name) //$NON-NLS-1$
                        && METHOD_DESC.equals(descriptor))
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                expandTypesAtEntry(this, 6, "java/util/Collection", PROP_METHOD_TYPES, 3); //$NON-NLS-1$
                                touched.set(true);
                            }
                        };
                    if (mv == null || !"getObjectFromContextDefOfTypes".equals(name) //$NON-NLS-1$
                        || !PROPERTY_DESC.equals(descriptor))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            // Локальные: 1 — типы, 3 — имя, 5 — ресурс. Свойство ищется только среди собственных
                            // свойств типа: к «ОбъектМетаданных» добавляются наследники, объявляющие это имя.
                            expandTypesAtEntry(this, 5, "java/util/Collection", PROP_PROPERTY_TYPES, 3); //$NON-NLS-1$
                            touched.set(true);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                // {результат, типы, имя, ресурс}
                                callbackResult(this, PROP_PROPERTY_TRACE, "java/util/List", 1, 3, 5); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }

                    };
                }
            }, 0);
            return touched.get() ? writer.toByteArray() : null;
        }

    }

    /** Подставляет общую строку в штатный F3/Shift+F3 перед началом поиска. */
    private static final class FindNextWeaving implements WeavingHook
    {
        private static final String TARGET = "org.eclipse.ui.texteditor.FindNextAction"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.fastSearch.findNextTarget"; //$NON-NLS-1$
        private static final String FUNCTION = "java/util/function/Function"; //$NON-NLS-1$
        private static final String FIND_STRING = "()Ljava/lang/String;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, Function.identity());
            context.registerService(WeavingHook.class, new FindNextWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] patched = { 0 };
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if (method == null || !"run".equals(name) || !"()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            return method;
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name,
                                String descriptor, boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                if (!reader.getClassName().equals(owner) || !"getFindString".equals(name) //$NON-NLS-1$
                                    || !FIND_STRING.equals(descriptor))
                                    return;
                                EarlyWeaving.emitGetProperty(mv, CALLBACK, FUNCTION);
                                mv.visitInsn(Opcodes.SWAP);
                                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, FUNCTION, "apply", //$NON-NLS-1$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
                                patched[0]++;
                            }
                        };
                    }
                }, 0);
                if (patched[0] == 1)
                    woven.setBytes(writer.toByteArray());
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
            }
        }
    }

    /** Границы идентификатора для буквального поиска, включая фразы и код с пунктуацией. */
    private static final class FindReplaceWordBoundaryWeaving implements WeavingHook
    {
        private static final String TARGET = "org.eclipse.jface.text.FindReplaceDocumentAdapter";
        private static final String DIALOG = "org.eclipse.ui.texteditor.FindReplaceDialog";
        private static final String LOGIC = "org.eclipse.ui.internal.findandreplace.FindReplaceLogic";
        private static final String FIND_NEXT = "org.eclipse.ui.texteditor.FindNextAction";
        private static final String FIND_REPLACE =
            "(Lorg/eclipse/jface/text/FindReplaceDocumentAdapter$FindReplaceOperationCode;"
                + "ILjava/lang/String;Ljava/lang/String;ZZZZ)Lorg/eclipse/jface/text/IRegion;";
        private static final String RECIPE = "\\b\u0001\\b";
        private static final String IDENTIFIER = "[\\p{L}\\p{Nd}_]";
        // Вхождение может начинаться или заканчиваться знаком. Запрещены только разрезы внутри идентификатора.
        private static final String BOUNDARY = "(?!(?<=" + IDENTIFIER + ")(?=" + IDENTIFIER + "))";
        private static final String IDENTIFIER_RECIPE = BOUNDARY + "\u0001" + BOUNDARY;

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new FindReplaceWordBoundaryWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String className = woven.getClassName();
            String methodSignature = switch (className)
            {
                case TARGET -> "findReplace" + FIND_REPLACE;
                case DIALOG -> "updateButtonState(Z)V";
                case LOGIC -> "isAvailable(Lorg/eclipse/ui/internal/findandreplace/SearchOptions;)Z";
                case FIND_NEXT -> "run()V";
                default -> null;
            };
            if (methodSignature == null)
                return;
            try
            {
                ClassReader reader = new ClassReader(woven.getBytes());
                ClassWriter writer = new ClassWriter(reader, 0);
                int[] matches = {0};
                boolean[] hasWordCheck = {false};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                        if ("isWord".equals(name) && "(Ljava/lang/String;)Z".equals(descriptor))
                            hasWordCheck[0] = true;
                        if (method == null || !methodSignature.equals(name + descriptor))
                            return method;
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name,
                                String descriptor, boolean isInterface)
                            {
                                // Допустима любая буквальная строка. Условие про режим regex остаётся штатным.
                                if (reader.getClassName().equals(owner) && "isWord".equals(name)
                                    && "(Ljava/lang/String;)Z".equals(descriptor)
                                    && opcode == (LOGIC.equals(className) ? Opcodes.INVOKESTATIC : Opcodes.INVOKEVIRTUAL))
                                {
                                    mv.visitInsn(opcode == Opcodes.INVOKESTATIC ? Opcodes.POP : Opcodes.POP2);
                                    mv.visitInsn(Opcodes.ICONST_1);
                                    matches[0]++;
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            }

                            @Override
                            public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap,
                                Object... arguments)
                            {
                                if ("makeConcatWithConstants".equals(name)
                                    && "(Ljava/lang/String;)Ljava/lang/String;".equals(descriptor)
                                    && "java/lang/invoke/StringConcatFactory".equals(bootstrap.getOwner())
                                    && "makeConcatWithConstants".equals(bootstrap.getName())
                                    && arguments.length == 1 && RECIPE.equals(arguments[0]))
                                {
                                    arguments = new Object[] {IDENTIFIER_RECIPE};
                                    matches[0]++;
                                }
                                super.visitInvokeDynamicInsn(name, descriptor, bootstrap, arguments);
                            }
                        };
                    }
                }, 0);
                if (matches[0] == 1)
                    woven.setBytes(writer.toByteArray());
                // В новом диалоге проверку выполняет FindReplaceLogic.
                else if (!DIALOG.equals(className) || hasWordCheck[0])
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }
    }

    /** Модель аннотаций может исчезнуть, пока задание подсветки ещё выполняется. */
    private static final class OccurrenceAnnotationModelWeaving implements WeavingHook
    {
        private static final String BASE =
            "com._1c.g5.v8.dt.markermatcher.ui.AbstractOccurrenceMarker"; //$NON-NLS-1$
        private static final String MODEL = "Lorg/eclipse/jface/text/source/IAnnotationModel;"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            context.registerService(WeavingHook.class, new OccurrenceAnnotationModelWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            String className = woven.getClassName();
            if (woven.getState() != WovenClass.TRANSFORMING
                || !(BASE.equals(className) || OccurrenceLiteralWeaving.TARGET.equals(className)))
                return;
            try
            {
                byte[] transformed = transform(woven.getBytes());
                if (transformed != null)
                    woven.setBytes(transformed);
                else
                    WeavingFailures.unmatched(woven, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static byte[] transform(byte[] bytes)
        {
            var reader = new ClassReader(bytes);
            var writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] matched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean clear = "deleteAllManagableAnnotations".equals(name) && ("(" + MODEL + ")V").equals(descriptor); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    boolean replace = "replaceAnnotations".equals(name) && ("(Ljava/util/Map;" + MODEL + ")V").equals(descriptor); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    if (!(clear || replace) || (access & Opcodes.ACC_STATIC) != 0)
                        return method;
                    Object[] locals = clear
                        ? new Object[] { reader.getClassName(), Type.getType(MODEL).getInternalName() }
                        : new Object[] { reader.getClassName(), "java/util/Map", Type.getType(MODEL).getInternalName() }; //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            Label proceed = new Label();
                            visitVarInsn(Opcodes.ALOAD, locals.length - 1);
                            visitJumpInsn(Opcodes.IFNONNULL, proceed);
                            visitInsn(Opcodes.RETURN);
                            visitLabel(proceed);
                            visitFrame(Opcodes.F_NEW, locals.length, locals, 0, new Object[0]);
                            matched[0]++;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return matched[0] == 2 ? writer.toByteArray() : null;
        }

    }

    /** Контекст операторных слов в строках: класс задания загружается до основного бандла. */
    private static final class OccurrenceLiteralWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.bsl.ui.editor.occurrences.BslOccurrenceMarker$InnerMarkOccurrencesJob"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.occurrences.insideLiteral"; //$NON-NLS-1$
        private static final String QUERY_CALLBACK = "tormozit.occurrences.queryBrackets"; //$NON-NLS-1$
        private static final String STATUS = "tormozit.occurrences.literalPatch"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] transformed = transform(woven.getBytes());
                if (transformed != null)
                    woven.setBytes(transformed);
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(STATUS, transformed != null ? "woven context+query" : "methods not found"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                System.setProperty(STATUS, "error " + error); //$NON-NLS-1$
            }
        }

        private static byte[] transform(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if ("run".equals(name) //$NON-NLS-1$
                        && "(Lorg/eclipse/core/runtime/IProgressMonitor;)Lorg/eclipse/core/runtime/IStatus;".equals(descriptor)) //$NON-NLS-1$
                    {
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                emitQueryBrackets(this, reader.getClassName());
                                touched[0]++;
                            }
                        };
                    }
                    if (!"isLogicalBracket".equals(name) || !"(Ljava/lang/String;)Z".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            visitLdcInsn(CALLBACK);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            visitInsn(Opcodes.DUP);
                            Label pop = new Label();
                            Label proceed = new Label();
                            visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, pop);
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, proceed);
                            visitInsn(Opcodes.ICONST_0);
                            visitInsn(Opcodes.IRETURN);
                            Object[] locals = { reader.getClassName(), "java/lang/String" }; //$NON-NLS-1$
                            visitLabel(pop);
                            visitFrame(Opcodes.F_NEW, locals.length, locals, 1,
                                new Object[] { "java/lang/Object" }); //$NON-NLS-1$
                            visitInsn(Opcodes.POP);
                            visitLabel(proceed);
                            visitFrame(Opcodes.F_NEW, locals.length, locals, 0, new Object[0]);
                            touched[0]++;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] == 2 ? writer.toByteArray() : null;
        }

        /** Вызов приватного replaceAnnotations — тот же, что в штатной ветке логических скобок. */
        private static void emitQueryBrackets(MethodVisitor method, String owner)
        {
            method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            method.visitLdcInsn(QUERY_CALLBACK);
            method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            method.visitInsn(Opcodes.DUP);
            Label pop = new Label();
            Label proceed = new Label();
            Label apply = new Label();
            method.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Function"); //$NON-NLS-1$
            method.visitJumpInsn(Opcodes.IFEQ, pop);
            method.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
            method.visitVarInsn(Opcodes.ALOAD, 0);
            method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            method.visitInsn(Opcodes.DUP);
            method.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/Map"); //$NON-NLS-1$
            method.visitJumpInsn(Opcodes.IFEQ, pop);
            method.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Map"); //$NON-NLS-1$
            method.visitVarInsn(Opcodes.ASTORE, 2);
            method.visitVarInsn(Opcodes.ALOAD, 1);
            method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "org/eclipse/core/runtime/IProgressMonitor", //$NON-NLS-1$
                "isCanceled", "()Z", true); //$NON-NLS-1$ //$NON-NLS-2$
            method.visitJumpInsn(Opcodes.IFEQ, apply);
            method.visitFieldInsn(Opcodes.GETSTATIC, "org/eclipse/core/runtime/Status", //$NON-NLS-1$
                "CANCEL_STATUS", "Lorg/eclipse/core/runtime/IStatus;"); //$NON-NLS-1$ //$NON-NLS-2$
            method.visitInsn(Opcodes.ARETURN);
            Object[] locals = { owner, "org/eclipse/core/runtime/IProgressMonitor" }; //$NON-NLS-1$
            method.visitLabel(apply);
            method.visitFrame(Opcodes.F_NEW, 3,
                new Object[] { owner, "org/eclipse/core/runtime/IProgressMonitor", "java/util/Map" }, //$NON-NLS-1$ //$NON-NLS-2$
                0, new Object[0]);
            method.visitVarInsn(Opcodes.ALOAD, 0);
            method.visitVarInsn(Opcodes.ALOAD, 2);
            method.visitVarInsn(Opcodes.ALOAD, 0);
            method.visitFieldInsn(Opcodes.GETFIELD, owner, "viewer", //$NON-NLS-1$
                "Lorg/eclipse/jface/text/source/ISourceViewer;"); //$NON-NLS-1$
            method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "org/eclipse/jface/text/source/ISourceViewer", //$NON-NLS-1$
                "getAnnotationModel", "()Lorg/eclipse/jface/text/source/IAnnotationModel;", true); //$NON-NLS-1$ //$NON-NLS-2$
            method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "replaceAnnotations", //$NON-NLS-1$
                "(Ljava/util/Map;Lorg/eclipse/jface/text/source/IAnnotationModel;)V", false); //$NON-NLS-1$
            method.visitFieldInsn(Opcodes.GETSTATIC, "org/eclipse/core/runtime/Status", //$NON-NLS-1$
                "OK_STATUS", "Lorg/eclipse/core/runtime/IStatus;"); //$NON-NLS-1$ //$NON-NLS-2$
            method.visitInsn(Opcodes.ARETURN);
            method.visitLabel(pop);
            method.visitFrame(Opcodes.F_NEW, locals.length, locals, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
            method.visitInsn(Opcodes.POP);
            method.visitLabel(proceed);
            method.visitFrame(Opcodes.F_NEW, locals.length, locals, 0, new Object[0]);
        }
    }

    /**
     * Полнотекстовый проход переименования и поиска ссылок (issue #860):
     * {@code BslTextSearchSupplier.filterMatcherForSemanticObject} первой проверкой
     * {@code semantic.eContainer() instanceof Invocation && !isMethod} отбрасывает не только вызов
     * {@code X.Имя()}, но и аргумент вызова {@code Ф(X.Имя)}. Эта единственная инструкция
     * {@code instanceof} заменена функцией {@link #PROP_DROP_AS_CALL}: «родитель — вызов, и обращение —
     * сам вызываемый метод». Аргумент вызова проходит к остальным правилам того же фильтра.
     * Ветвлений и локальных переменных вставка не добавляет — кадры стека прежние.
     */
    private static final class TextSearchInvocationWeaving implements WeavingHook
    {
        private static final String TARGET = "com._1c.g5.v8.dt.bsl.bm.ui.refactoring.BslTextSearchSupplier"; //$NON-NLS-1$
        private static final String METHOD = "filterMatcherForSemanticObject"; //$NON-NLS-1$
        private static final String METHOD_DESC = "(Lorg/eclipse/emf/ecore/EObject;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/search/core/text/TextSearchFileMatch;Lorg/eclipse/emf/ecore/EObject;Z" //$NON-NLS-1$
            + "Ljava/lang/String;Lorg/eclipse/xtext/scoping/IScope;Lorg/eclipse/emf/common/util/URI;" //$NON-NLS-1$
            + "Ljava/util/Collection;)V"; //$NON-NLS-1$
        private static final String INVOCATION = "com/_1c/g5/v8/dt/bsl/model/Invocation"; //$NON-NLS-1$
        /** Номер локальной переменной семантического объекта вхождения (третий параметр). */
        private static final int SEMANTIC_SLOT = 3;
        static final String PROP_DROP_AS_CALL = "tormozit.bslTextSearch.dropAsCall"; //$NON-NLS-1$
        static final String STATUS = "tormozit.bslTextSearch.invocationPatch"; //$NON-NLS-1$

        static void install(BundleContext context)
        {
            System.getProperties().put(PROP_DROP_AS_CALL,
                (BiFunction<Object, Object, Object>) TextSearchInvocationWeaving::isCalledMethod);
            context.registerService(WeavingHook.class, new TextSearchInvocationWeaving(), null);
        }

        /**
         * {@code container} — вызов ({@code Invocation}), а {@code semantic} — его вызываемый метод
         * ({@code getMethodAccess()}). Типы модели BSL здесь недоступны — по имени интерфейса и рефлексией.
         */
        private static Object isCalledMethod(Object container, Object semantic)
        {
            if (container == null || semantic == null || !implementsInvocation(container.getClass()))
                return Boolean.FALSE;
            try
            {
                return container.getClass().getMethod("getMethodAccess").invoke(container) == semantic; //$NON-NLS-1$
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                // Штатное поведение: любой вызов-родитель отбрасывает вхождение.
                return Boolean.TRUE;
            }
        }

        private static boolean implementsInvocation(Class<?> type)
        {
            for (Class<?> current = type; current != null; current = current.getSuperclass())
            {
                for (Class<?> face : current.getInterfaces())
                {
                    if (INVOCATION.replace('/', '.').equals(face.getName()) || implementsInvocation(face))
                        return true;
                }
            }
            return false;
        }

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] transformed = transform(woven.getBytes());
                if (transformed != null)
                    woven.setBytes(transformed);
                else
                    WeavingFailures.unmatched(woven, getClass());
                System.setProperty(STATUS, transformed != null ? "woven" : "skipped: bytecode differs"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                System.setProperty(STATUS, "error " + error); //$NON-NLS-1$
            }
        }

        /**
         * Заменяется только первая проверка метода: {@code ALOAD 3; INVOKEINTERFACE eContainer;
         * INSTANCEOF Invocation}. Стек {@code [container]} → {@code [boolean]}, как у {@code instanceof}.
         */
        private static byte[] transform(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !METHOD.equals(name) || !METHOD_DESC.equals(descriptor))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        /** 0 — ждём ALOAD 3, 1 — ждём eContainer, 2 — ждём INSTANCEOF, -1 — первая проверка позади. */
                        private int state;

                        @Override
                        public void visitVarInsn(int opcode, int varIndex)
                        {
                            super.visitVarInsn(opcode, varIndex);
                            if (state >= 0)
                                state = opcode == Opcodes.ALOAD && varIndex == SEMANTIC_SLOT ? 1 : -1;
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (state >= 0)
                                state = state == 1 && "eContainer".equals(name) //$NON-NLS-1$
                                    && "()Lorg/eclipse/emf/ecore/EObject;".equals(descriptor) ? 2 : -1; //$NON-NLS-1$
                        }

                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            if (state == 2 && opcode == Opcodes.INSTANCEOF && INVOCATION.equals(type))
                            {
                                state = -1;
                                // [container] -> [container, semantic, function] -> [function, container, semantic].
                                super.visitVarInsn(Opcodes.ALOAD, SEMANTIC_SLOT);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PROP_DROP_AS_CALL);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP_X2);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                touched[0]++;
                                return;
                            }
                            super.visitTypeInsn(opcode, type);
                            if (state >= 0)
                                state = -1;
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            super.visitInsn(opcode);
                            if (state >= 0)
                                state = -1;
                        }

                        @Override
                        public void visitJumpInsn(int opcode, Label label)
                        {
                            super.visitJumpInsn(opcode, label);
                            if (state >= 0)
                                state = -1;
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String name, String descriptor)
                        {
                            super.visitFieldInsn(opcode, owner, name, descriptor);
                            if (state >= 0)
                                state = -1;
                        }

                        @Override
                        public void visitLdcInsn(Object value)
                        {
                            super.visitLdcInsn(value);
                            if (state >= 0)
                                state = -1;
                        }
                    };
                }
            }, 0);
            // Метод изменился — класс остаётся штатным, частичный патч не применяем.
            return touched[0] == 1 ? writer.toByteArray() : null;
        }
    }

    /**
     * 1С:Напарник в режиме «Ручной» (issue #378): классы завершения кода грузятся раньше активации
     * основного бандла, вплетение оттуда не срабатывало (временный лог 21.10.2026: ни одного
     * {@code weave}, {@code instrumentation=false}).
     *
     * <p>{@code CodeCompletionContext.replace} и {@code HintPainter.setHintAt} — ранний выход, если
     * функция {@link #PROP_REPLACE} / {@link #PROP_HINT} вернула {@code false}; функций нет (основной
     * бандл не стартовал) — штатно. {@code CodeCompletionViewModel.documentChanged} и {@code askNew} —
     * выход при {@code !isBalanced()}.
     */
    private static final class NaparnikWeaving implements WeavingHook
    {
        /** Совпадает с {@code NaparnikManualModeHook.PROP_REPLACE}. */
        private static final String PROP_REPLACE = "tormozit.naparnik.replace"; //$NON-NLS-1$
        /** Совпадает с {@code NaparnikManualModeHook.PROP_HINT}. */
        private static final String PROP_HINT = "tormozit.naparnik.hint"; //$NON-NLS-1$
        /** Итог по классам: {@code ViewModel=woven Context=woven HintPainter=woven}, иначе причина. */
        private static final String STATUS = "tormozit.naparnik.patch"; //$NON-NLS-1$

        private static final String VM = "com.e1c.edt.ai.ui.CodeCompletionViewModel"; //$NON-NLS-1$
        private static final String VM_INTERNAL = "com/e1c/edt/ai/ui/CodeCompletionViewModel"; //$NON-NLS-1$
        private static final String CTX = "com.e1c.edt.ai.ui.CodeCompletionContext"; //$NON-NLS-1$
        private static final String PAINTER = "com.e1c.edt.ai.ui.HintPainter"; //$NON-NLS-1$
        private static final String TOKEN_CHECK = "com.e1c.edt.ai.assistent.TokenCheck"; //$NON-NLS-1$
        private static final String SESSION_CALL = "com.e1c.edt.ai.assistent.SessionCall"; //$NON-NLS-1$
        private static final String INTERACTIVE_RESPONSE = "tormozit.naparnik.interactiveResponse"; //$NON-NLS-1$
        private static final String TOKEN_RESPONSE = "tormozit.naparnik.tokenResponse"; //$NON-NLS-1$
        private static final String TOKEN_NOTIFY = "tormozit.naparnik.tokenNotify"; //$NON-NLS-1$
        private static final String TOKEN_PENDING = "tormozit.naparnik.tokenPending"; //$NON-NLS-1$
        private static final String TOKEN_EDITOR = "com.e1c.edt.ai.ui.preferences.TokenFieldEditor"; //$NON-NLS-1$
        private static final String CHAT = "com.e1c.edt.ai.ui.Chat"; //$NON-NLS-1$
        private static final String TOKEN_MESSAGE = "tormozit.naparnik.tokenMessage"; //$NON-NLS-1$
        private static final String CHAT_PAGE = "tormozit.naparnik.chatPage"; //$NON-NLS-1$
        private static final String HTTP_LOG = "com.e1c.edt.ai.assistent.HttpLog"; //$NON-NLS-1$
        private static final String ACCESS_RESPONSE = "tormozit.naparnik.accessResponse"; //$NON-NLS-1$
        private static final String SERVICE = "com.e1c.edt.ai.ui.PluginStatusService"; //$NON-NLS-1$
        private static final String SERVICE_EVENT = "tormozit.naparnik.serviceEvent"; //$NON-NLS-1$
        private static final String SERVICE_NOTIFY = "tormozit.naparnik.serviceNotify"; //$NON-NLS-1$
        private static final String SERVICE_PENDING = "tormozit.naparnik.servicePending"; //$NON-NLS-1$
        private static final String STATUS_CONTROL = "com.e1c.edt.ai.ui.BaseStatusBarControl"; //$NON-NLS-1$
        private static final String STATUS_MENU = "tormozit.naparnik.statusMenu"; //$NON-NLS-1$
        private static final String ENTITY_FACTORY = "com.e1c.edt.ai.context.EntityFactory";
        private static final String AREAS = "tormozit.naparnik.areas";


        private static final String IDE_API = "com.e1c.edt.ai.ui.IdeApiHandler"; //$NON-NLS-1$
        private static final String PASTE_CODE = "tormozit.naparnik.pasteCode"; //$NON-NLS-1$

        NaparnikWeaving()
        {
            System.getProperties().putIfAbsent(PASTE_CODE,
                (java.util.function.BiPredicate<Object, Object>) (handler, text) -> false);
            System.getProperties().put(TOKEN_RESPONSE, (Function<Object[], Object>) NaparnikWeaving::tokenResponse);
            System.getProperties().put(SERVICE_EVENT, (Consumer<Object[]>) NaparnikWeaving::serviceEvent);
        }

        @SuppressWarnings("unchecked")
        private static Object tokenResponse(Object[] event)
        {
            Object callback;
            var properties = System.getProperties();
            synchronized (properties)
            {
                callback = properties.get(TOKEN_NOTIFY);
                if (!(callback instanceof Function<?, ?>))
                {
                    properties.put(TOKEN_PENDING, event);
                    return event[2];
                }
            }
            return ((Function<Object[], Object>) callback).apply(event);
        }

        @SuppressWarnings("unchecked")
        private static void serviceEvent(Object[] event)
        {
            Object callback;
            var properties = System.getProperties();
            synchronized (properties)
            {
                callback = properties.get(SERVICE_NOTIFY);
                if (!(callback instanceof Consumer<?>))
                {
                    var events = (java.util.List<Object[]>) properties.computeIfAbsent(SERVICE_PENDING,
                        key -> new java.util.ArrayList<Object[]>());
                    events.add(event);
                    return;
                }
            }
            ((Consumer<Object[]>) callback).accept(event);
        }

        /** Состояние сервиса и исключение при проверке доступности в ai.ui.common 1.0.8 и 1.1.0. */
        private static byte[] transformServiceStatus(byte[] bytes, String version)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            String validationMethod = "1.1.0.v202611201536".equals(version) ? "lambda$7" : "lambda$6";
            int[] returns = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean setter = "setEnabled".equals(name) && "(Z)V".equals(descriptor);
                    boolean validation = validationMethod.equals(name)
                        && "(Ljava/time/Instant;IILjava/lang/Boolean;Ljava/lang/Throwable;)Ljava/lang/Object;".equals(descriptor);
                    if (mv == null || (!setter && !validation))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if ((setter && opcode == Opcodes.RETURN) || (validation && opcode == Opcodes.ARETURN))
                            {
                                returns[setter ? 0 : 1]++;
                                Label done = new Label();
                                if (validation)
                                {
                                    super.visitVarInsn(Opcodes.ALOAD, 5);
                                    super.visitJumpInsn(Opcodes.IFNULL, done);
                                }
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false);
                                super.visitLdcInsn(SERVICE_EVENT);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                super.visitInsn(Opcodes.DUP);
                                super.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Consumer");
                                Label absent = new Label();
                                super.visitJumpInsn(Opcodes.IFEQ, absent);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
                                super.visitInsn(Opcodes.ICONST_3);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_0);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitFieldInsn(Opcodes.GETFIELD, "com/e1c/edt/ai/ui/PluginStatusService", "enabled", "Z");
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ICONST_2);
                                if (validation) super.visitVarInsn(Opcodes.ALOAD, 5);
                                else super.visitInsn(Opcodes.ACONST_NULL);
                                super.visitInsn(Opcodes.AASTORE);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
                                super.visitJumpInsn(Opcodes.GOTO, done);
                                super.visitLabel(absent);
                                super.visitInsn(Opcodes.POP);
                                super.visitLabel(done);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return returns[0] > 0 && returns[1] > 0 ? writer.toByteArray() : null;
        }

        private static final String CLIPBOARD_DESC = "Lcom/e1c/edt/ai/ui/IClipboard;"; //$NON-NLS-1$
        private static final String DOCUMENT_CHANGED_DESC = "(Lorg/eclipse/jface/text/DocumentEvent;)V"; //$NON-NLS-1$
        private static final String REPLACE_DESC = "(IILjava/lang/String;)V"; //$NON-NLS-1$
        private static final String SET_HINT_DESC = "(Ljava/lang/String;Ljava/lang/String;I)V"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            String name = woven.getClassName();
            String label = VM.equals(name) ? "ViewModel" : CTX.equals(name) ? "Context" //$NON-NLS-1$ //$NON-NLS-2$
                : PAINTER.equals(name) ? "HintPainter" : TOKEN_CHECK.equals(name) ? "TokenCheck" //$NON-NLS-1$ //$NON-NLS-2$
                : SESSION_CALL.equals(name) ? "SessionCall" : TOKEN_EDITOR.equals(name) ? "TokenEditor" //$NON-NLS-1$ //$NON-NLS-2$
                : CHAT.equals(name) ? "Chat" : HTTP_LOG.equals(name) ? "HttpLog"
                : SERVICE.equals(name) ? "ServiceStatus" : STATUS_CONTROL.equals(name) ? "StatusControl"
                : ENTITY_FACTORY.equals(name) ? "ContextAreas" : IDE_API.equals(name) ? "PasteCode" : null; //$NON-NLS-1$ //$NON-NLS-2$
            if (label == null)
                return;
            String result;
            try
            {
                String version = SERVICE.equals(name) || ENTITY_FACTORY.equals(name) || IDE_API.equals(name)
                    ? woven.getBundleWiring().getBundle().getVersion().toString() : null;
                if (ENTITY_FACTORY.equals(name)
                    && !"1.0.7.v202609241153".equals(version) && !"1.1.0.v202611201536".equals(version))
                {
                    WeavingFailures.record(woven, getClass(), "Ожидается версия 1.0.7.v202609241153 или 1.1.0.v202611201536");
                    return;
                }
                byte[] transformed = IDE_API.equals(name) ? transformPasteCode(woven.getBytes(), version)
                    : STATUS_CONTROL.equals(name) ? transformStatusMenu(woven.getBytes())
                    : ENTITY_FACTORY.equals(name) ? transformContextAreas(woven.getBytes())
                    : SERVICE.equals(name) ? transformServiceStatus(woven.getBytes(), version)
                    : HTTP_LOG.equals(name) ? transformAccessResponse(woven.getBytes())
                    : TOKEN_EDITOR.equals(name) || CHAT.equals(name)
                    ? transformAccessUi(woven.getBytes(), CHAT.equals(name))
                    : SESSION_CALL.equals(name) ? transformInteractiveResponse(woven.getBytes())
                    : TOKEN_CHECK.equals(name) ? transformTokenCheck(woven.getBytes())
                    : VM.equals(name) ? transformViewModel(woven.getBytes())
                    : CTX.equals(name) ? transformPredicate(woven.getBytes(), "replace", REPLACE_DESC, PROP_REPLACE, 3) //$NON-NLS-1$
                    : transformPredicate(woven.getBytes(), "setHintAt", SET_HINT_DESC, PROP_HINT, 1); //$NON-NLS-1$
                if (transformed != null)
                    woven.setBytes(transformed);
                else
                    WeavingFailures.unmatched(woven, getClass());
                result = transformed != null ? "woven" : "skipped"; //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                WeavingFailures.failed(woven, getClass(), error);
                result = "error(" + error + ")"; //$NON-NLS-1$ //$NON-NLS-2$
            }
            synchronized (NaparnikWeaving.class)
            {
                String previous = System.getProperty(STATUS);
                System.setProperty(STATUS, (previous == null ? "" : previous + " ") + label + "=" + result); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
        }

        /**
         * EntityFactory.getAreas: тот же список областей
         * через цепочку containment. При отсутствии основного бандла остаётся исходный метод.
         */
        private static byte[] transformContextAreas(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            int[] sites = new int[3];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"getAreas".equals(name) || !"(Lorg/eclipse/emf/ecore/EObject;Lcom/e1c/edt/ai/ICancellationToken;)Ljava/util/Optional;".equals(descriptor))
                        return mv;
                    sites[0]++;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false);
                            super.visitLdcInsn(AREAS);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                            super.visitInsn(Opcodes.DUP);
                            super.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/BiFunction");
                            Label original = new Label();
                            super.visitJumpInsn(Opcodes.IFEQ, original);
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction");
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitVarInsn(Opcodes.ALOAD, 2);
                            // Supplier<Boolean> связывается со штатным токеном без зависимости бандлов и рефлексии.
                            super.visitInvokeDynamicInsn("get", "(Lcom/e1c/edt/ai/ICancellationToken;)Ljava/util/function/Supplier;",
                                new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                                    "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false),
                                org.objectweb.asm.Type.getMethodType("()Ljava/lang/Object;"),
                                new Handle(Opcodes.H_INVOKEINTERFACE, "com/e1c/edt/ai/ICancellationToken", "isCanceled", "()Ljava/lang/Boolean;", true),
                                org.objectweb.asm.Type.getMethodType("()Ljava/lang/Boolean;"));
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                            super.visitInsn(Opcodes.DUP);
                            super.visitJumpInsn(Opcodes.IFNULL, original);
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Optional");
                            super.visitInsn(Opcodes.ARETURN);
                            super.visitLabel(original);
                            super.visitInsn(Opcodes.POP);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean itf)
                        {
                            if ("com/_1c/g5/v8/dt/bsl/model/RegionPreprocessor".equals(owner) && "eAllContents".equals(name))
                                sites[1]++;
                            if ("com/e1c/edt/ai/ICancellationToken".equals(owner) && "isCanceled".equals(name))
                                sites[2]++;
                            super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            boolean matched = sites[0] == 1 && sites[1] == 1 && sites[2] == 2;
            return matched ? writer.toByteArray() : null;
        }

        /** Отмечаем штатное контекстное меню индикатора, не меню выбора режима. */
        private static byte[] transformStatusMenu(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"createControl".equals(name)
                        || !"(Lorg/eclipse/swt/widgets/Composite;)Lorg/eclipse/swt/widgets/Control;".equals(descriptor))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean itf)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && "org/eclipse/swt/widgets/Canvas".equals(owner)
                                && "setMenu".equals(name) && "(Lorg/eclipse/swt/widgets/Menu;)V".equals(descriptor))
                            {
                                super.visitInsn(Opcodes.DUP);
                                super.visitLdcInsn(STATUS_MENU);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "org/eclipse/swt/widgets/Menu", "setData",
                                    "(Ljava/lang/String;Ljava/lang/Object;)V", false);
                                touched[0] = true;
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /**
         * ai 1.0.8.v202609241142: только наш запрос из списка считает первый 4xx окончательным.
         * Штатный обработчик сам журналирует ответ, обновляет состояние и завершает future.
         */
        private static byte[] transformInteractiveResponse(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            Integer[] maxRetries = { null };
            reader.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value)
                {
                    if ("MAX_RETRY_ATTEMPTS".equals(name) && "I".equals(descriptor) && value instanceof Integer i) //$NON-NLS-1$ //$NON-NLS-2$
                        maxRetries[0] = i;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (maxRetries[0] == null || maxRetries[0] < 0)
                return null;
            String expected = "(ILorg/eclipse/core/resources/IProject;Lcom/e1c/edt/ai/ICancellationToken;" //$NON-NLS-1$
                + "Ljava/util/function/Function;Lcom/google/common/base/Stopwatch;Ljava/util/concurrent/CompletableFuture;" //$NON-NLS-1$
                + "Ljava/net/http/HttpResponse;Ljava/lang/Throwable;)V"; //$NON-NLS-1$
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"lambda$6".equals(name) || !expected.equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            visitLdcInsn(INTERACTIVE_RESPONSE);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            visitInsn(Opcodes.DUP);
                            Label skip = new Label();
                            visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, skip);
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitInsn(Opcodes.ICONST_3);
                            visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                            visitInsn(Opcodes.DUP);
                            visitInsn(Opcodes.ICONST_0);
                            visitVarInsn(Opcodes.ALOAD, 3);
                            visitInsn(Opcodes.AASTORE);
                            visitInsn(Opcodes.DUP);
                            visitInsn(Opcodes.ICONST_1);
                            visitVarInsn(Opcodes.ALOAD, 7);
                            visitInsn(Opcodes.AASTORE);
                            visitInsn(Opcodes.DUP);
                            visitInsn(Opcodes.ICONST_2);
                            visitVarInsn(Opcodes.ILOAD, 1);
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            visitInsn(Opcodes.AASTORE);
                            visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            Label end = new Label();
                            visitJumpInsn(Opcodes.IFEQ, end);
                            visitLdcInsn(maxRetries[0]);
                            visitVarInsn(Opcodes.ISTORE, 1);
                            visitJumpInsn(Opcodes.GOTO, end);
                            visitLabel(skip);
                            visitInsn(Opcodes.POP);
                            visitLabel(end);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /**
         * Сохраняем ответ вместе с проверяемым ключом до расчёта boolean и показа диалога.
         * Возвращённая стадия сохраняет результат и исключение исходного HTTP future.
         */
        private static byte[] transformTokenCheck(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"checkTokenAsync".equals(name) //$NON-NLS-1$
                        || !"(Ljava/lang/String;)Ljava/util/concurrent/CompletableFuture;".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            if (!"java/net/http/HttpClient".equals(owner) || !"sendAsync".equals(method)) //$NON-NLS-1$ //$NON-NLS-2$
                                return;
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            visitLdcInsn(TOKEN_RESPONSE);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            visitInsn(Opcodes.DUP);
                            Label skip = new Label();
                            visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Function"); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, skip);
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                            visitInsn(Opcodes.SWAP);
                            visitInsn(Opcodes.ICONST_3);
                            visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                            // Стек: callback, future, array -> callback, array.
                            visitInsn(Opcodes.DUP_X1);
                            visitInsn(Opcodes.SWAP);
                            visitInsn(Opcodes.ICONST_2);
                            visitInsn(Opcodes.SWAP);
                            visitInsn(Opcodes.AASTORE);
                            visitInsn(Opcodes.DUP);
                            visitInsn(Opcodes.ICONST_0);
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitInsn(Opcodes.AASTORE);
                            visitInsn(Opcodes.DUP);
                            visitInsn(Opcodes.ICONST_1);
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitInsn(Opcodes.AASTORE);
                            visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/concurrent/CompletableFuture"); //$NON-NLS-1$
                            Label end = new Label();
                            visitJumpInsn(Opcodes.GOTO, end);
                            visitLabel(skip);
                            visitInsn(Opcodes.POP);
                            visitLabel(end);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /** Тексты проверки ключа и штатной страницы загрузки; ui.common 1.0.8.v202609241142. */
        private static byte[] transformAccessUi(byte[] bytes, boolean chat)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || (access & Opcodes.ACC_STATIC) != 0
                        || chat && (!"createLoadingPage".equals(name) || !"()Ljava/lang/String;".equals(descriptor))) //$NON-NLS-1$ //$NON-NLS-2$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field, String desc)
                        {
                            super.visitFieldInsn(opcode, owner, field, desc);
                            if (!chat && opcode == Opcodes.GETSTATIC
                                && "com/e1c/edt/ai/ui/preferences/Messages".equals(owner) //$NON-NLS-1$
                                && "TokenFieldEditor_TokenInvalid".equals(field) && "Ljava/lang/String;".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                wrapAccessText(this, TOKEN_MESSAGE);
                                touched[0] = true;
                            }
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (chat && opcode == Opcodes.ARETURN)
                            {
                                visitLdcInsn("<body>"); //$NON-NLS-1$
                                visitLdcInsn("<body data-comfort-naparnik-loading=\"true\">"); //$NON-NLS-1$
                                visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "replace", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;", false); //$NON-NLS-1$
                                wrapAccessText(this, CHAT_PAGE);
                                touched[0] = true;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /** Также видим отказ create_session при работе чата, без ручной проверки ключа. */
        private static byte[] transformAccessResponse(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"response".equals(name) //$NON-NLS-1$
                        || !"(Ljava/net/http/HttpResponse;Ljava/lang/String;Lcom/google/common/base/Stopwatch;ZZ)Ljava/net/http/HttpResponse;".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            visitLdcInsn(ACCESS_RESPONSE);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            visitInsn(Opcodes.DUP);
                            Label skip = new Label();
                            visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Consumer"); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, skip);
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer"); //$NON-NLS-1$
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            Label end = new Label();
                            visitJumpInsn(Opcodes.GOTO, end);
                            visitLabel(skip);
                            visitInsn(Opcodes.POP);
                            visitLabel(end);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /** Заменяет String на стеке через callback(this, исходный текст), без дополнительных локальных переменных. */
        private static void wrapAccessText(MethodVisitor mv, String property)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitLdcInsn(property);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitInsn(Opcodes.DUP);
            Label skip = new Label();
            mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitJumpInsn(Opcodes.IFEQ, skip);
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP_X1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
            Label end = new Label();
            mv.visitJumpInsn(Opcodes.GOTO, end);
            mv.visitLabel(skip);
            mv.visitInsn(Opcodes.POP);
            mv.visitLabel(end);
        }

        private static byte[] transformViewModel(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            if (!hasViewModelMembers(reader))
                return null;
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null)
                        return null;
                    if (!("documentChanged".equals(name) && DOCUMENT_CHANGED_DESC.equals(descriptor) //$NON-NLS-1$
                        || "askNew".equals(name) && "()V".equals(descriptor))) //$NON-NLS-1$ //$NON-NLS-2$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            Label ok = new Label();
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, VM_INTERNAL, "isBalanced", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$
                            visitJumpInsn(Opcodes.IFNE, ok);
                            visitInsn(Opcodes.RETURN);
                            visitLabel(ok);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /** В 1.1.0 чат Chromium вызывает paste_code из браузерного моста, а вставку выполняет в SWT. */
        private static byte[] transformPasteCode(byte[] bytes, String version)
        {
            String targetMethod = "1.1.0.v202611201536".equals(version) //$NON-NLS-1$
                ? "pasteCodeOnUiThread" : "paste_code"; //$NON-NLS-1$ //$NON-NLS-2$
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            AtomicBoolean touched = new AtomicBoolean();
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!targetMethod.equals(name) || !"(Ljava/lang/String;)V".equals(descriptor) //$NON-NLS-1$
                        || (access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            String predicate = "java/util/function/BiPredicate"; //$NON-NLS-1$
                            EarlyWeaving.emitGetProperty(mv, PASTE_CODE, predicate);
                            mv.visitVarInsn(Opcodes.ALOAD, 0);
                            mv.visitVarInsn(Opcodes.ALOAD, 1);
                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, predicate, "test", //$NON-NLS-1$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            Label original = new Label();
                            mv.visitJumpInsn(Opcodes.IFEQ, original);
                            mv.visitInsn(Opcodes.RETURN);
                            mv.visitLabel(original);
                            mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            touched.set(true);
                        }
                    };
                }
            }, 0);
            return touched.get() ? writer.toByteArray() : null;
        }

        private static byte[] transformPredicate(byte[] bytes, String method, String methodDesc, String prop,
            int textLocal)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = writer(reader);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !method.equals(name) || !methodDesc.equals(descriptor))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            visitLdcInsn(prop);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            visitInsn(Opcodes.DUP);
                            Label skip = new Label();
                            visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, skip);
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitVarInsn(Opcodes.ALOAD, textLocal);
                            visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            Label ok = new Label();
                            visitJumpInsn(Opcodes.IFNE, ok);
                            visitInsn(Opcodes.RETURN);
                            visitLabel(ok);
                            Label end = new Label();
                            visitJumpInsn(Opcodes.GOTO, end);
                            visitLabel(skip);
                            visitInsn(Opcodes.POP);
                            visitLabel(end);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        private static ClassWriter writer(ClassReader reader)
        {
            return new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES)
            {
                @Override
                protected String getCommonSuperClass(String type1, String type2)
                {
                    return "java/lang/Object"; //$NON-NLS-1$
                }
            };
        }

        /** Сверка с версией Напарника, под которую написана вставка: иначе класс остаётся штатным. */
        private static boolean hasViewModelMembers(ClassReader reader)
        {
            boolean[] found = new boolean[6];
            reader.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature,
                    Object value)
                {
                    if ("clipboard".equals(name) && CLIPBOARD_DESC.equals(descriptor)) //$NON-NLS-1$
                        found[0] = true;
                    return null;
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    if ("isEnabled".equals(name) && "()Z".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        found[1] = true;
                    else if ("isBalanced".equals(name) && "()Z".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        found[2] = true;
                    else if ("reset".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        found[3] = true;
                    else if ("documentChanged".equals(name) && DOCUMENT_CHANGED_DESC.equals(descriptor)) //$NON-NLS-1$
                        found[4] = true;
                    else if ("askNew".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        found[5] = true;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (boolean f : found)
                if (!f)
                    return false;
            return true;
        }
    }

    /** Системный журнал инициаторов полного пересчёта и уведомления; без зависимости от Workbench. */
    private static final class CheckRecomputeNotifications implements WeavingHook
    {
        private static final String CALLBACK = "tormozit.checkRecompute.event"; //$NON-NLS-1$
        private static final String PREFIX = "[ComfortCheckDiagnostics] "; //$NON-NLS-1$
        private static final String SCHEDULER = "com.e1c.g5.v8.dt.internal.check.CheckScheduler"; //$NON-NLS-1$
        private static final String METADATA =
            "com.e1c.g5.v8.dt.internal.check.repository.ProjectCheckMetadataManager"; //$NON-NLS-1$
        private static final String DERIVED = "com._1c.g5.v8.internal.derived.DerivedDataManager"; //$NON-NLS-1$
        /** Вызывается для каждого собранного контекста проверок с причиной изменения, при любом флажке режима. */
        private static final String CONTROLLER =
            "com.e1c.g5.v8.dt.internal.check.derived.CheckDerivedDataContributor$CheckDeactivationController"; //$NON-NLS-1$
        private static final String PROJECT = "Lorg/eclipse/core/resources/IProject;"; //$NON-NLS-1$
        private static final String TRANSACTION = "Lcom/_1c/g5/v8/bm/core/IBmTransaction;"; //$NON-NLS-1$
        private static final String MONITOR = "Lorg/eclipse/core/runtime/IProgressMonitor;"; //$NON-NLS-1$
        private static final String REQUEST = PROJECT + "Ljava/util/Set;Ljava/util/Collection;"; //$NON-NLS-1$

        private final FrameworkLog log;
        private final String bundleId;
        private final java.util.concurrent.atomic.AtomicLong eventIds = new java.util.concurrent.atomic.AtomicLong();
        private final MassChanges massChanges = new MassChanges(this);
        /** Отложенное остановкой пользователя ({@code DerivedCheckCancellation}) идёт тем же предложением. */
        static volatile CheckRecomputeNotifications instance;

        private CheckRecomputeNotifications(FrameworkLog log, String bundleId)
        {
            this.log = log;
            this.bundleId = bundleId;
        }

        static void install(BundleContext context)
        {
            var reference = context.getServiceReference(FrameworkLog.class);
            FrameworkLog log = reference != null ? context.getService(reference) : null;
            if (log == null)
            {
                System.setProperty(CALLBACK + ".status", "FrameworkLog unavailable"); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            CheckRecomputeNotifications diagnostics =
                new CheckRecomputeNotifications(log, context.getBundle().getSymbolicName());
            instance = diagnostics;
            System.getProperties().put(CALLBACK, (Consumer<Object[]>) diagnostics::record);
            System.getProperties().put(CALLBACK + ".gate", (Function<Object[], Object>) diagnostics.massChanges::gate); //$NON-NLS-1$
            DeferredCheckResults results = new DeferredCheckResults(context, diagnostics);
            if (results.load())
            {
                System.getProperties().put(CALLBACK + ".defer", (Consumer<Object[]>) results::defer);
                System.getProperties().put(CALLBACK + ".settings", (Consumer<Object[]>) results::deferSettings);
                System.getProperties().put(CALLBACK + ".results", (Function<Object[], Object>) results::access);
                System.getProperties().put(CALLBACK + ".full", //$NON-NLS-1$
                    (java.util.function.Predicate<Object[]>) results::deferFull);
            }
            context.registerService(WeavingHook.class, diagnostics, null);
            diagnostics.write("installed; earlyBundle=" + context.getBundle().getVersion() //$NON-NLS-1$
                + "; waiting for CheckScheduler, ProjectCheckMetadataManager, DerivedDataManager, CheckDeactivationController", null); //$NON-NLS-1$
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            String name = wovenClass.getClassName();
            if (wovenClass.getState() != WovenClass.TRANSFORMING
                || !(SCHEDULER.equals(name) || METADATA.equals(name) || DERIVED.equals(name) || CONTROLLER.equals(name)))
                return;
            try
            {
                ClassReader reader = new ClassReader(wovenClass.getBytes());
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                int[] matches = {0};
                int[] deferredCalls = {0};
                int[] settingsCalls = {0};
                int[] gateCalls = {0};
                int[] fullCalls = {0};
                boolean deferFull = SCHEDULER.equals(name)
                    && System.getProperties().containsKey(CALLBACK + ".full"); //$NON-NLS-1$
                boolean deferSettings = SCHEDULER.equals(name)
                    && System.getProperties().containsKey(CALLBACK + ".settings"); //$NON-NLS-1$
                boolean[] metadataField = {!METADATA.equals(name)};
                reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
                {
                    @Override
                    public FieldVisitor visitField(int access, String field, String descriptor,
                        String signature, Object value)
                    {
                        if ("recomputationTasks".equals(field) && "Ljava/util/Map;".equals(descriptor) //$NON-NLS-1$ //$NON-NLS-2$
                            && (access & Opcodes.ACC_STATIC) == 0)
                            metadataField[0] = true;
                        return super.visitField(access, field, descriptor, signature, value);
                    }

                    @Override
                    public MethodVisitor visitMethod(int access, String method, String descriptor,
                        String signature, String[] exceptions)
                    {
                        MethodVisitor visitor = super.visitMethod(access, method, descriptor, signature, exceptions);
                        if (deferSettings && "onChange".equals(method) //$NON-NLS-1$
                            && ("(" + PROJECT + "Ljava/util/Collection;)V").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            return new MethodVisitor(Opcodes.ASM9, visitor)
                            {
                                @Override
                                public void visitMethodInsn(int opcode, String owner, String called,
                                    String calledDescriptor, boolean isInterface)
                                {
                                    // Перепроверка по изменённым настройкам (CheckScheduler$1) — только с
                                    // разрешения пользователя; снятие маркеров и смена важности штатные.
                                    if (opcode == Opcodes.INVOKEINTERFACE
                                        && "com/_1c/g5/v8/bm/integration/IBmModel".equals(owner) //$NON-NLS-1$
                                        && "execute".equals(called) //$NON-NLS-1$
                                        && "(Lcom/_1c/g5/v8/bm/integration/IBmTask;)Ljava/lang/Object;".equals(calledDescriptor)) //$NON-NLS-1$
                                    {
                                        settingsCalls[0]++;
                                        super.visitVarInsn(Opcodes.ASTORE, 9);
                                        super.visitVarInsn(Opcodes.ASTORE, 8);
                                        EarlyWeaving.emitGetProperty(this, CALLBACK + ".settings", "java/util/function/Consumer"); //$NON-NLS-1$ //$NON-NLS-2$
                                        super.visitLdcInsn(4);
                                        super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                        int[] sources = {8, 9, 1, 3}; // модель, задача, проект, проверки
                                        for (int i = 0; i < sources.length; i++)
                                        {
                                            super.visitInsn(Opcodes.DUP);
                                            super.visitLdcInsn(i);
                                            super.visitVarInsn(Opcodes.ALOAD, sources[i]);
                                            super.visitInsn(Opcodes.AASTORE);
                                        }
                                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", //$NON-NLS-1$
                                            "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
                                        super.visitInsn(Opcodes.ACONST_NULL); // результат execute снимает штатный pop
                                        return;
                                    }
                                    super.visitMethodInsn(opcode, owner, called, calledDescriptor, isInterface);
                                }
                            };
                        String event = event(name, method, descriptor);
                        if (event == null || (access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0)
                            return visitor;
                        matches[0]++;
                        if (CONTROLLER.equals(name))
                            return new MethodVisitor(Opcodes.ASM9, visitor)
                            {
                                /**
                                 * Каждый ireturn: результат проходит через шлюз Комфорта —
                                 * {исходный Boolean, контроллер, контекст, причина, контекст выполнения}.
                                 * Без ветвлений: кадры стека метода не меняются.
                                 */
                                @Override
                                public void visitInsn(int opcode)
                                {
                                    if (opcode == Opcodes.IRETURN)
                                    {
                                        gateCalls[0]++;
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                            "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$
                                        EarlyWeaving.emitGetProperty(this, CALLBACK + ".gate", "java/util/function/Function"); //$NON-NLS-1$ //$NON-NLS-2$
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitLdcInsn(5);
                                        super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                        super.visitInsn(Opcodes.DUP_X1);
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitLdcInsn(0);
                                        super.visitInsn(Opcodes.SWAP);
                                        super.visitInsn(Opcodes.AASTORE);
                                        for (int i = 1; i < 5; i++)
                                        {
                                            super.visitInsn(Opcodes.DUP);
                                            super.visitLdcInsn(i);
                                            super.visitVarInsn(Opcodes.ALOAD, i - 1);
                                            super.visitInsn(Opcodes.AASTORE);
                                        }
                                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", //$NON-NLS-1$
                                            "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$
                                        super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", //$NON-NLS-1$ //$NON-NLS-2$
                                            "()Z", false); //$NON-NLS-1$
                                    }
                                    super.visitInsn(opcode);
                                }
                            };
                        return new MethodVisitor(Opcodes.ASM9, visitor)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                // До запуска фоновой работы и ожидания Future.get(): поздний шлюз
                                // контекстов сюда ещё не дошёл (дедлок при перезапуске расширения, #972).
                                if (deferFull && "full-check-scope".equals(event)) //$NON-NLS-1$
                                {
                                    EarlyWeaving.emitGetProperty(this, CALLBACK + ".full", "java/util/function/Predicate"); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitLdcInsn(4);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_0);
                                    super.visitLdcInsn(event);
                                    super.visitInsn(Opcodes.AASTORE);
                                    for (int i = 1; i < 4; i++)
                                    {
                                        super.visitInsn(Opcodes.DUP);
                                        super.visitLdcInsn(i);
                                        super.visitVarInsn(Opcodes.ALOAD, i);
                                        super.visitInsn(Opcodes.AASTORE);
                                    }
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", //$NON-NLS-1$
                                        "test", "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                                    Label original = new Label();
                                    super.visitJumpInsn(Opcodes.IFEQ, original);
                                    super.visitInsn(Opcodes.RETURN);
                                    super.visitLabel(original);
                                    super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                                    fullCalls[0]++;
                                }
                                EarlyWeaving.emitGetProperty(this, CALLBACK, "java/util/function/Consumer"); //$NON-NLS-1$
                                int count = SCHEDULER.equals(name) ? 4 : 2;
                                visitLdcInsn(count);
                                visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                visitInsn(Opcodes.DUP);
                                visitInsn(Opcodes.ICONST_0);
                                visitLdcInsn(event);
                                visitInsn(Opcodes.AASTORE);
                                for (int i = 1; i < count; i++)
                                {
                                    visitInsn(Opcodes.DUP);
                                    visitLdcInsn(i);
                                    visitVarInsn(Opcodes.ALOAD, SCHEDULER.equals(name) ? i : 0);
                                    if (METADATA.equals(name))
                                        visitFieldInsn(Opcodes.GETFIELD, name.replace('.', '/'), "recomputationTasks", //$NON-NLS-1$
                                            "Ljava/util/Map;"); //$NON-NLS-1$
                                    visitInsn(Opcodes.AASTORE);
                                }
                                visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                            }

                            @Override
                            public void visitMethodInsn(int opcode, String owner, String method,
                                String descriptor, boolean isInterface)
                            {
                                // Единственный заказ по изменению поставщиков; clearance остаётся штатным.
                                if (METADATA.equals(name) && opcode == Opcodes.INVOKEINTERFACE
                                    && owner.equals("com/e1c/g5/v8/dt/check/ICheckScheduler")
                                    && method.equals("scheduleValidation")
                                    && descriptor.equals("(" + REQUEST + MONITOR + ")V")
                                    && System.getProperties().containsKey(CALLBACK + ".defer"))
                                {
                                    deferredCalls[0]++;
                                    // Сохраняем пять исходных аргументов, включая receiver, для fail-open.
                                    for (int i = 4; i >= 0; i--)
                                        super.visitVarInsn(Opcodes.ASTORE, 5 + i);
                                    EarlyWeaving.emitGetProperty(this, CALLBACK + ".defer", "java/util/function/Consumer");
                                    super.visitLdcInsn(6);
                                    super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
                                    for (int i = 0; i < 5; i++)
                                    {
                                        super.visitInsn(Opcodes.DUP);
                                        super.visitLdcInsn(i);
                                        super.visitVarInsn(Opcodes.ALOAD, 5 + i);
                                        super.visitInsn(Opcodes.AASTORE);
                                    }
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitLdcInsn(5);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitFieldInsn(Opcodes.GETFIELD, name.replace('.', '/'),
                                        "recomputationTasks", "Ljava/util/Map;");
                                    super.visitInsn(Opcodes.AASTORE);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer",
                                        "accept", "(Ljava/lang/Object;)V", true);
                                    return;
                                }
                                super.visitMethodInsn(opcode, owner, method, descriptor, isInterface);
                            }
                        };
                    }
                }, 0);
                int expected = SCHEDULER.equals(name) ? 3 : 1;
                String status = "class=" + name + "; bundle=" //$NON-NLS-1$ //$NON-NLS-2$
                    + wovenClass.getBundleWiring().getBundle().getVersion()
                    + "; methods=" + matches[0] + "/" + expected; //$NON-NLS-1$ //$NON-NLS-2$
                boolean deferCompatible = !METADATA.equals(name)
                    || !System.getProperties().containsKey(CALLBACK + ".defer") || deferredCalls[0] == 1;
                deferCompatible &= !deferSettings || settingsCalls[0] == 1;
                deferCompatible &= !deferFull || fullCalls[0] == 1;
                status += "; fullCalls=" + fullCalls[0]; //$NON-NLS-1$
                // В requiresDeactivation 6.0.100 четыре ireturn; без шлюза вплетать нечего
                deferCompatible &= !CONTROLLER.equals(name) || gateCalls[0] > 0;
                status += "; deferredCalls=" + deferredCalls[0] + "; settingsCalls=" + settingsCalls[0] //$NON-NLS-1$ //$NON-NLS-2$
                    + "; gateCalls=" + gateCalls[0]; //$NON-NLS-1$
                if (matches[0] == expected && metadataField[0] && deferCompatible)
                {
                    wovenClass.setBytes(writer.toByteArray());
                    write("woven; " + status, null); //$NON-NLS-1$
                }
                else
                {
                    WeavingFailures.record(wovenClass, getClass(), status);
                    write("NOT WOVEN: incompatible methods/fields; " + status, null); //$NON-NLS-1$
                }
            }
            catch (Throwable error)
            {
                WeavingFailures.failed(wovenClass, getClass(), error);
                write("NOT WOVEN: " + name, error); //$NON-NLS-1$
            }
        }

        /** Долговечные пометки по проекту и полному UID; доступ UI через JDK Function. */
        private static final class DeferredCheckResults
        {
            private final java.io.File file;
            private final CheckRecomputeNotifications diagnostics;
            private java.util.Properties state = new java.util.Properties();

            DeferredCheckResults(BundleContext context, CheckRecomputeNotifications diagnostics)
            {
                file = context.getDataFile("deferred-check-results.properties");
                this.diagnostics = diagnostics;
            }

            boolean load()
            {
                try
                {
                    if (file == null)
                        throw new java.io.IOException("Bundle data area unavailable");
                    if (file.isFile())
                        try (var input = new java.io.FileInputStream(file)) { state.load(input); }
                    return true;
                }
                catch (Exception error)
                {
                    return false;
                }
            }

            private void save(java.util.Properties next) throws java.io.IOException
            {
                file.getParentFile().mkdirs();
                // Durable before suppressing the original request; retain previous file on write failure.
                byte[] previous = file.isFile() ? java.nio.file.Files.readAllBytes(file.toPath()) : null;
                try (var output = new java.io.FileOutputStream(file))
                {
                    next.store(output, "Deferred validation results");
                    output.getFD().sync();
                }
                catch (java.io.IOException error)
                {
                    if (previous != null)
                        try { java.nio.file.Files.write(file.toPath(), previous); }
                        catch (java.io.IOException restore) { error.addSuppressed(restore); }
                    throw error;
                }
                state = next;
            }

            synchronized Object access(Object[] args)
            {
                String prefix = args[1] + "\n";
                Map<String, String> values = new java.util.HashMap<>();
                for (String key : state.stringPropertyNames())
                    if (key.startsWith(prefix))
                        values.put(key.substring(prefix.length()), state.getProperty(key));
                if ("snapshot".equals(args[0]))
                    return Map.copyOf(values);
                if ("complete".equals(args[0]) && args[2] instanceof Map<?, ?> completed)
                {
                    java.util.Properties next = new java.util.Properties();
                    next.putAll(state);
                    completed.forEach((uid, token) -> next.remove(prefix + uid, token));
                    try { save(next); }
                    catch (java.io.IOException error)
                    {
                        throw new IllegalStateException(error);
                    }
                }
                return null;
            }

            /** Любой автоматический полный пересчёт — в постоянное отложенное, до сбора контекстов. */
            synchronized boolean deferFull(Object[] event)
            {
                StackTraceElement[] stack = Thread.currentThread().getStackTrace();
                // Разрешение относится к самой ручной команде, а не к двухминутному окну:
                // смена совместимости в том же проекте во время окна остаётся автоматической.
                for (StackTraceElement frame : stack)
                {
                    String type = frame.getClassName();
                    if (type.equals("tormozit.ComfortCheckRecompute") //$NON-NLS-1$
                        || type.startsWith("tormozit.ValidationChecksFilterHook$") //$NON-NLS-1$
                        || type.equals("com._1c.g5.v8.dt.internal.ui.validation.development.ScheduleValidationHandler")) //$NON-NLS-1$
                    {
                        return false;
                    }
                }
                try
                {
                    java.util.Properties next = new java.util.Properties();
                    next.putAll(state);
                    String token = java.util.UUID.randomUUID().toString();
                    var checkIds = new java.util.LinkedHashSet<String>();
                    for (Object uid : (Collection<?>) event[2])
                    {
                        String id = (String) uid.getClass().getMethod("getCheckId").invoke(uid); //$NON-NLS-1$
                        String contributor = (String) uid.getClass().getMethod("getContributorId").invoke(uid); //$NON-NLS-1$
                        next.setProperty(event[1] + "\n" + contributor + "\t" + id, token); //$NON-NLS-1$ //$NON-NLS-2$
                        checkIds.add(id);
                    }
                    save(next);
                    String reason = notificationReason(event, stack);
                    diagnostics.publish(new Object[] { "deferred-full-checks", //$NON-NLS-1$
                        "Отложен полный пересчёт проверок (" + checkIds.size() //$NON-NLS-1$
                            + ").\nПричина запуска: " + reason //$NON-NLS-1$
                            + ".\nРезультаты неактуальны. Можно обновить в списке «Проблемы».", //$NON-NLS-1$
                        Long.valueOf(System.currentTimeMillis()), event[1], java.util.Set.copyOf(checkIds) });
                    return true;
                }
                catch (Exception error)
                {
                    // Несохранённую работу не терять и не запускать опасный полный пересчёт молча.
                    throw new IllegalStateException("Cannot defer full validation for " + event[1], error); //$NON-NLS-1$
                }
            }

            synchronized void defer(Object[] args)
            {
                try
                {
                    java.util.Properties next = new java.util.Properties();
                    next.putAll(state);
                    String token = java.util.UUID.randomUUID().toString();
                    var contributors = new java.util.LinkedHashSet<String>();
                    for (var entry : ((Map<?, ?>) args[5]).entrySet())
                    {
                        String prefix = args[1] + "\n" + entry.getKey() + "\t";
                        Object delta = entry.getValue();
                        for (String field : List.of("removed", "added", "updated"))
                        {
                            var member = delta.getClass().getDeclaredField(field);
                            member.setAccessible(true);
                            for (Object check : (Collection<?>) member.get(delta))
                            {
                                if ("removed".equals(field))
                                    next.remove(prefix + check);
                                else
                                {
                                    next.setProperty(prefix + check, token);
                                    contributors.add(String.valueOf(entry.getKey()));
                                }
                            }
                        }
                    }
                    save(next);
                    diagnostics.publish(new Object[] { "deferred-checks",
                        "Изменены проверки " + String.join(", ", contributors)
                            + ".\nРезультаты неактуальны. Можно обновить в списке «Проверки».",
                        Long.valueOf(System.currentTimeMillis()), args[1],
                        java.util.Set.copyOf((Collection<?>) args[2]) });
                }
                catch (Exception error)
                {
                    // API подтверждён ProjectCheckMetadataManager.javap.txt; типы EDT не грузим при старте.
                    try
                    {
                        ClassLoader loader = args[0].getClass().getClassLoader();
                        Class<?> scheduler = loader.loadClass("com.e1c.g5.v8.dt.check.ICheckScheduler");
                        scheduler.getMethod("scheduleValidation", loader.loadClass("org.eclipse.core.resources.IProject"),
                            java.util.Set.class, Collection.class, loader.loadClass("org.eclipse.core.runtime.IProgressMonitor"))
                            .invoke(args[0], args[1], args[2], args[3], args[4]);
                    }
                    catch (ReflectiveOperationException fallback)
                    {
                        throw new IllegalStateException(fallback);
                    }
                }
            }

            /** CheckScheduler.onChange: {модель, задача перепроверки, проект, Set&lt;CheckUid&gt;}. */
            synchronized void deferSettings(Object[] args)
            {
                try
                {
                    java.util.Properties next = new java.util.Properties();
                    next.putAll(state);
                    String token = java.util.UUID.randomUUID().toString();
                    var checkIds = new java.util.LinkedHashSet<String>();
                    for (Object uid : (Collection<?>) args[3])
                    {
                        String id = (String) uid.getClass().getMethod("getCheckId").invoke(uid);
                        String contributor = (String) uid.getClass().getMethod("getContributorId").invoke(uid);
                        next.setProperty(args[2] + "\n" + contributor + "\t" + id, token);
                        checkIds.add(id);
                    }
                    save(next);
                    diagnostics.publish(new Object[] { "deferred-checks",
                        "Изменены настройки проверок (" + checkIds.size()
                            + ").\nРезультаты неактуальны. Можно обновить в списке «Проверки».",
                        Long.valueOf(System.currentTimeMillis()), args[2], java.util.Set.copyOf(checkIds) });
                }
                catch (Exception error)
                {
                    // Штатный путь: IBmModel.execute(task); типы видны загрузчику бандла проверок.
                    try
                    {
                        ClassLoader loader = args[1].getClass().getClassLoader();
                        loader.loadClass("com._1c.g5.v8.bm.integration.IBmModel")
                            .getMethod("execute", loader.loadClass("com._1c.g5.v8.bm.integration.IBmTask"))
                            .invoke(args[0], args[1]);
                    }
                    catch (ReflectiveOperationException fallback)
                    {
                        throw new IllegalStateException(fallback);
                    }
                }
            }
        }

        private static String event(String type, String method, String descriptor)
        {
            if (SCHEDULER.equals(type))
            {
                if ("scheduleValidation".equals(method) //$NON-NLS-1$
                    && (descriptor.equals("(" + REQUEST + MONITOR + ")V") //$NON-NLS-1$ //$NON-NLS-2$
                        || descriptor.equals("(" + REQUEST + "Z" + TRANSACTION + MONITOR + ")V"))) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    return "validation-request"; //$NON-NLS-1$
                if ("scheduleScopedFullRebuild".equals(method) //$NON-NLS-1$
                    && descriptor.equals("(" + PROJECT + "Ljava/util/Set;" //$NON-NLS-1$ //$NON-NLS-2$
                        + "Lcom/e1c/g5/v8/dt/check/CheckComplexity;" + TRANSACTION + MONITOR + ")V")) //$NON-NLS-1$ //$NON-NLS-2$
                    return "full-check-scope"; //$NON-NLS-1$
            }
            if (METADATA.equals(type) && "scheduleChangedCheckRecomputationIfNecessary".equals(method) //$NON-NLS-1$
                && "()V".equals(descriptor)) //$NON-NLS-1$
                return "check-contributors"; //$NON-NLS-1$
            if (DERIVED.equals(type) && "recomputeAll".equals(method) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                return "derived-recompute-all"; //$NON-NLS-1$
            if (CONTROLLER.equals(type) && "requiresDeactivation".equals(method) //$NON-NLS-1$
                && ("(Lcom/_1c/g5/v8/derived/context/IObjectDerivedDataContext;Ljava/lang/Object;" //$NON-NLS-1$
                    + "Lcom/_1c/g5/v8/derived/IAsyncComputationExecutionContext;)Z").equals(descriptor)) //$NON-NLS-1$
                return "changed-context"; //$NON-NLS-1$
            return null;
        }

        private void record(Object[] event)
        {
            try
            {
                String phase = (String) event[0];
                // Полный пересчёт — новая работа: «Стоп» прежней больше не действует.
                if (DerivedCheckCancellation.instance != null
                    && ("derived-recompute-all".equals(phase) || "full-check-scope".equals(phase))) //$NON-NLS-1$ //$NON-NLS-2$
                    DerivedCheckCancellation.instance.reset(phase);
                String text = phase + "; thread=" + Thread.currentThread().getName(); //$NON-NLS-1$
                boolean includeStack = true;
                if ("validation-request".equals(phase) || "full-check-scope".equals(phase)) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    text += "; project=" + event[1] + "; checks=" + event[2]; //$NON-NLS-1$ //$NON-NLS-2$
                    if ("validation-request".equals(phase)) //$NON-NLS-1$
                    {
                        Collection<?> objects = (Collection<?>) event[3];
                        boolean projectScope = objects != null && objects.isEmpty();
                        text += "; objects=" + (objects == null ? "null" : objects.size()) //$NON-NLS-1$ //$NON-NLS-2$
                            + "; projectScope=" + projectScope; //$NON-NLS-1$
                        includeStack = projectScope;
                        massChanges.schedulerInitiator(event[1], Thread.currentThread().getStackTrace());
                    }
                    else
                        text += "; complexity=" + event[3]; //$NON-NLS-1$
                }
                else if ("check-contributors".equals(phase)) //$NON-NLS-1$
                {
                    text += "; changes="; //$NON-NLS-1$
                    if (event[1] instanceof Map<?, ?> changes)
                    {
                        for (var entry : changes.entrySet())
                        {
                            text += " [" + entry.getKey(); //$NON-NLS-1$
                            for (String field : List.of("added", "updated", "removed")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            {
                                var member = entry.getValue().getClass().getDeclaredField(field);
                                member.setAccessible(true);
                                text += "; " + field + "=" + member.get(entry.getValue()); //$NON-NLS-1$ //$NON-NLS-2$
                            }
                            text += "]"; //$NON-NLS-1$
                        }
                        if (changes.isEmpty())
                            text += "none"; //$NON-NLS-1$
                    }
                    else
                        text += "none"; //$NON-NLS-1$
                }
                else
                    text += "; manager=" + event[1].getClass().getName() + "@" //$NON-NLS-1$ //$NON-NLS-2$
                        + Integer.toHexString(System.identityHashCode(event[1]));
                text += "; eventId=" + eventIds.incrementAndGet(); //$NON-NLS-1$
                Exception stack = includeStack ? new Exception("Diagnostic call stack (not an error)") : null; //$NON-NLS-1$
                boolean full = "full-check-scope".equals(phase) || "derived-recompute-all".equals(phase); //$NON-NLS-1$ //$NON-NLS-2$
                String reason = full ? notificationReason(event, stack.getStackTrace()) : null;
                if (full)
                    text += "; reason=" + (reason != null ? reason : "manual-request"); //$NON-NLS-1$ //$NON-NLS-2$
                write(text, stack);
                if (full && reason != null)
                {
                    Object[] notification = {PREFIX + text,
                        ("full-check-scope".equals(phase) //$NON-NLS-1$
                            ? "Назначен пересчет " + checkCount(event[2]) + " проверок проекта " //$NON-NLS-1$ //$NON-NLS-2$
                                + projectName(event[1])
                            : "Запрошен полный пересчёт производных данных") + ".\nПричина: " + reason, //$NON-NLS-1$ //$NON-NLS-2$
                        Long.valueOf(System.currentTimeMillis()), event[1]};
                    publish(notification);
                }
            }
            catch (Throwable error)
            {
                write("diagnostic callback failed; event=" + event[0], error); //$NON-NLS-1$
            }
        }

        private void publish(Object[] notification)
        {
            try
            {
                Consumer<Object[]> consumer;
                var properties = System.getProperties();
                synchronized (properties)
                {
                    @SuppressWarnings("unchecked")
                    Consumer<Object[]> callback = (Consumer<Object[]>) properties.get(CALLBACK + ".notify"); //$NON-NLS-1$
                    consumer = callback;
                    if (consumer == null)
                    {
                        @SuppressWarnings("unchecked")
                        Map<Object, Object[]> pending = (Map<Object, Object[]>) properties.computeIfAbsent(
                            CALLBACK + ".pending", key -> new java.util.LinkedHashMap<>()); //$NON-NLS-1$
                        // Отложенные шлюзом контексты — своя очередь проекта, списки складываются
                        boolean gate = notification.length > 4 && notification[4] instanceof List<?>;
                        pending.compute(gate ? List.of(notification[3], "gate") : notification[3], (key, previous) -> //$NON-NLS-1$
                            gate ? MassChanges.mergeOffers(previous, notification)
                                : previous != null && previous.length > 4 && notification.length <= 4 ? previous : notification);
                    }
                }
                if (consumer != null)
                    consumer.accept(notification);
            }
            catch (Throwable error)
            {
                // Отказ уведомления не должен запускать уже отложенную перепроверку.
            }
        }

        /** Пустой набор в scheduleScopedFullRebuild — все проверки (CheckScheduler.internalScheduleValidation). */
        private static String checkCount(Object checks)
        {
            return checks instanceof Collection<?> set && !set.isEmpty()
                ? String.valueOf(set.size()) : "всех"; //$NON-NLS-1$
        }

        /** IProject.toString — «P/Имя»; типы ресурсов в раннем бандле не грузим. */
        private static String projectName(Object project)
        {
            String text = String.valueOf(project);
            return text.startsWith("P/") ? text.substring(2) : text; //$NON-NLS-1$
        }

        /** Только подтверждённые инициаторы; неизвестную причину не подменяем догадкой. null — ручная команда. */
        private static String notificationReason(Object[] event, StackTraceElement[] stack)
        {
            boolean contributors = false;
            boolean settings = false;
            for (StackTraceElement frame : stack)
            {
                String type = frame.getClassName();
                if (type.equals("tormozit.ComfortCheckRecompute") //$NON-NLS-1$
                    || type.equals("com._1c.g5.v8.dt.internal.ui.validation.development.ScheduleValidationHandler")) //$NON-NLS-1$
                    return null;
                if (type.equals(SCHEDULER + "$CompatibilityChangeListener")) //$NON-NLS-1$
                    return "Изменение совместимости конфигурации"; //$NON-NLS-1$
                contributors |= type.equals(METADATA)
                    && frame.getMethodName().equals("scheduleChangedCheckRecomputationIfNecessary"); //$NON-NLS-1$
                settings |= type.equals(SCHEDULER) && frame.getMethodName().equals("onChange"); //$NON-NLS-1$
            }
            if (contributors)
            {
                boolean onlyComfort = event.length > 2 && event[2] instanceof Collection<?> checks
                    && !checks.isEmpty() && checks.stream()
                        .allMatch(check -> String.valueOf(check).startsWith("tormozit.comfort.checks:")); //$NON-NLS-1$
                return onlyComfort ? "Обновлены проверки «Комфорт»" : "Изменён состав или версии проверок"; //$NON-NLS-1$ //$NON-NLS-2$
            }
            if (settings)
                return "Изменены настройки проверок"; //$NON-NLS-1$
            return "Источник запуска не распознан"; //$NON-NLS-1$
        }

        private void write(String message, Throwable stack)
        {
            try
            {
                log.log(new FrameworkLogEntry(bundleId, FrameworkLogEntry.INFO, 0,
                    PREFIX + message, 0, stack, null));
            }
            catch (Throwable ignored)
            {
                // Даже отказ журнала не должен прерывать расчёт EDT или загрузку класса.
            }
        }

        /**
         * Шлюз пересчёта проверок: ответ штатного {@code CheckDeactivationController.requiresDeactivation}
         * проходит через {@link #gate}. Причина изменения не важна. Открытые в редакторах модули и
         * объекты пересчитываются сразу и в объём не входят. Без ручного запуска пачка больше
         * {@link #THRESHOLD} изменённых объектов пересчитывается только с согласия пользователя:
         * первые объекты пачки идут штатно, контексты остальных отключаются, как при «Отключить
         * массовые проверки», и запоминаются. Когда контексты перестают приходить, основной бандл
         * сохраняет их в постоянный список и предлагает «Запустить» отложенное; пропущенный шлюзом
         * контекст снимается со списка.
         */
        private static final class MassChanges
        {
            private static final int THRESHOLD = 100;
            /** Сколько ждать следующих контекстов той же операции. */
            private static final long QUIET_MS = 2_000L;
            /** Основной бандл: идёт ли ручной запуск проверки проекта ({@code Predicate<IProject>}). */
            private static final String MANUAL = CALLBACK + ".manual"; //$NON-NLS-1$
            /** Основной бандл: открыт ли объект контекста в редакторе ({@code Predicate<путь | Long>}). */
            private static final String OPEN = CALLBACK + ".open"; //$NON-NLS-1$
            /** Основной бандл: контекст пропущен ({@code BiConsumer<IProject, «сегмент\nобъект»>}). */
            private static final String PASSED = CALLBACK + ".passed"; //$NON-NLS-1$
            /** Короткие названия служб-причин для текста уведомления. */
            private static final Map<String, String> REASONS = Map.of(
                "COMPARISON_MANAGER", "объединение", //$NON-NLS-1$
                "REFACTORING_SERVICE", "рефакторинг", //$NON-NLS-1$
                "SYNCHRONIZATION_MANAGER", "изменение файлов", //$NON-NLS-1$
                "CHECK_SCHEDULER", "планировщик проверок", //$NON-NLS-1$
                // DerivedDataContextManager: служба-причина — сам класс IDerivedDataManager
                "class:com._1c.g5.v8.derived.IDerivedDataManager", "производные данные"); //$NON-NLS-1$

            private final CheckRecomputeNotifications owner;
            /** Контекст выполнения проекта → пачка; под монитором this. */
            private final Map<Object, Batch> batches = new java.util.HashMap<>();
            /** Контекст выполнения → IProject; контекстов по одному на проект. */
            private final Map<Object, Object> projects = new java.util.concurrent.ConcurrentHashMap<>();
            /** IProject → чем вызван последний запрос к планировщику проверок (CHECK_SCHEDULER). */
            private final Map<Object, String> schedulerInitiators = new java.util.concurrent.ConcurrentHashMap<>();
            private final Map<String, java.util.Optional<java.lang.reflect.Method>> methods =
                new java.util.concurrent.ConcurrentHashMap<>();
            private java.util.concurrent.ScheduledExecutorService timer;

            MassChanges(CheckRecomputeNotifications owner)
            {
                this.owner = owner;
            }

            /**
             * {@code {исходный ответ, контроллер, контекст, причина, контекст выполнения}} → итоговый
             * {@code Boolean}; {@code true} — контекст отключён.
             */
            Object gate(Object[] args)
            {
                try
                {
                    Object result = decide(args);
                    // Прошедший контекст основной бандл снимает с постоянного списка отложенных
                    if (Boolean.FALSE.equals(result) && args[4] != null)
                        passed(project(args[4]), args[2]);
                    return result;
                }
                catch (Throwable error)
                {
                    owner.write("check gate failed; cause=" + args[3] + "; error=" + error, null); //$NON-NLS-1$ //$NON-NLS-2$
                    return args[0];
                }
            }

            private void passed(Object project, Object context) throws ReflectiveOperationException
            {
                @SuppressWarnings("unchecked")
                var consumer = (java.util.function.BiConsumer<Object, Object>) System.getProperties().get(PASSED);
                Object objectId = consumer != null && project != null ? call(context, "getObjectId") : null; //$NON-NLS-1$
                if (objectId != null)
                    consumer.accept(project, call(context, "getSegmentId") + "\n" + objectId); //$NON-NLS-1$ //$NON-NLS-2$
            }

            private Object decide(Object[] args) throws ReflectiveOperationException
            {
                Object original = args[0];
                // Отключён штатным «Отключить массовые проверки» — тоже в предложение «Запустить»
                boolean deactivated = Boolean.TRUE.equals(original);
                if (args[4] == null)
                    return original;
                Object project = project(args[4]);
                // Ручной запуск и открытое в редакторе пересчитываются сразу, в том числе вопреки
                // штатному «Отключить массовые проверки», и в объём пачки не входят
                if (isManual(project))
                {
                    // Ручной запуск («Запустить» отложенного тоже) снимает остановку пользователем
                    if (DerivedCheckCancellation.instance != null)
                        DerivedCheckCancellation.instance.resume(project);
                    return Boolean.FALSE;
                }
                Object context = args[2];
                Object objectId = call(context, "getObjectId"); //$NON-NLS-1$
                if (objectId == null)
                    return original;
                if (test(OPEN, objectId))
                    return Boolean.FALSE;
                String segment = String.valueOf(call(context, "getSegmentId")); //$NON-NLS-1$
                String cause = causeName(args[3]);
                synchronized (this)
                {
                    Batch batch = batches.get(args[4]);
                    if (batch == null)
                    {
                        batch = new Batch(project, args[1]);
                        batches.put(args[4], batch);
                        schedule(args[4], QUIET_MS);
                    }
                    batch.last = System.currentTimeMillis();
                    batch.calls++;
                    batch.causes.merge(cause, 1, Integer::sum);
                    batch.segments.merge(segment, 1, Integer::sum);
                    // Порог — по объектам: модули объекта или формы — один объект с его BM-объектом.
                    // Сопоставить BM-идентификатор с путём здесь нечем, поэтому объём — большее из
                    // двух чисел: верхних BM-объектов и объектов по путям модулей.
                    boolean bm = !(objectId instanceof String);
                    String key = bm ? "bm:" + objectId : objectKey((String) objectId); //$NON-NLS-1$
                    if (!deactivated && batch.passed.contains(key))
                        return original;
                    if (!deactivated && !batch.blockedIds.contains(key)
                        && Math.max(batch.passedBm + (bm ? 1 : 0), batch.passed.size() - batch.passedBm + (bm ? 0 : 1)) <= THRESHOLD)
                    {
                        batch.passed.add(key);
                        if (bm)
                            batch.passedBm++;
                        return original;
                    }
                    batch.blockedIds.add(key);
                    batch.blocked.putIfAbsent(segment + '\n' + objectId,
                        new Object[] {objectId, call(context, "getEClass"), segment, context.getClass()}); //$NON-NLS-1$
                    return Boolean.TRUE;
                }
            }

            /**
             * {@code /Проект/src/Тип/Имя/…} → папка объекта; форма — отдельный объект
             * ({@code …/Имя/Forms/Форма}), корень конфигурации — {@code /Проект/src/Configuration}.
             */
            static String objectKey(String path)
            {
                String[] parts = path.split("/"); //$NON-NLS-1$
                int depth = parts.length > 3 && "Configuration".equals(parts[3]) ? 4 //$NON-NLS-1$
                    : parts.length > 7 && "Forms".equals(parts[5]) ? 7 : 5; //$NON-NLS-1$
                return String.join("/", java.util.Arrays.copyOf(parts, Math.min(depth, parts.length))); //$NON-NLS-1$
            }

            /**
             * Запрос к {@code CheckScheduler.scheduleValidation}: запоминает подтверждённый инициатор.
             * Глубокий анализ модулей после сборки Xtext; неизвестный инициатор не угадываем.
             */
            void schedulerInitiator(Object project, StackTraceElement[] stack)
            {
                if (project == null)
                    return;
                boolean analysis = false;
                boolean fullBuild = false;
                for (StackTraceElement frame : stack)
                {
                    String type = frame.getClassName();
                    analysis |= type.endsWith(".BslDeepAnalisysService") //$NON-NLS-1$
                        && frame.getMethodName().equals("scheduleDeepAnalisys"); //$NON-NLS-1$
                    fullBuild |= type.endsWith("XtextBuilder") && frame.getMethodName().equals("fullBuild"); //$NON-NLS-1$ //$NON-NLS-2$
                }
                if (analysis)
                    schedulerInitiators.put(project, fullBuild
                        ? "полная сборка проекта" : "сборка изменённых модулей"); //$NON-NLS-1$ //$NON-NLS-2$
                else
                    schedulerInitiators.remove(project);
            }

            /** Отложенное до показа предложения складывается: {@code event[4]} — список контекстов. */
            static Object[] mergeOffers(Object[] previous, Object[] next)
            {
                if (previous == null || previous.length <= 4 || !(previous[4] instanceof List<?> earlier))
                    return next;
                List<Object> all = new java.util.ArrayList<>(earlier);
                all.addAll((List<?>) next[4]);
                java.util.Set<String> reasons = new java.util.LinkedHashSet<>(List.of(String.valueOf(previous[1]).split(", "))); //$NON-NLS-1$
                reasons.addAll(List.of(String.valueOf(next[1]).split(", "))); //$NON-NLS-1$
                Object[] merged = next.clone();
                merged[1] = String.join(", ", reasons); //$NON-NLS-1$
                merged[4] = List.copyOf(all);
                return merged;
            }

            private boolean isManual(Object project)
            {
                return test(MANUAL, project);
            }

            /** Предикат основного бандла; до его старта — {@code false}. */
            private static boolean test(String property, Object value)
            {
                @SuppressWarnings("unchecked")
                var predicate = (java.util.function.Predicate<Object>) System.getProperties().get(property);
                return predicate != null && value != null && predicate.test(value);
            }

            private Object project(Object executionContext) throws ReflectiveOperationException
            {
                Object project = projects.get(executionContext);
                if (project == null)
                {
                    project = call(call(executionContext, "getDtProject"), "getWorkspaceProject"); //$NON-NLS-1$ //$NON-NLS-2$
                    if (project != null)
                        projects.put(executionContext, project);
                }
                return project;
            }

            private String causeName(Object cause) throws ReflectiveOperationException
            {
                Object service = serviceId(cause);
                // Причиной бывает и класс службы (IDerivedDataManager.class)
                return service instanceof String text ? text
                    : service instanceof Class<?> type ? "class:" + type.getName() //$NON-NLS-1$
                    : service == null ? "null" : "class:" + service.getClass().getName(); //$NON-NLS-1$ //$NON-NLS-2$
            }

            private synchronized void schedule(Object key, long delayMs)
            {
                if (timer == null)
                    timer = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(runnable ->
                    {
                        Thread thread = new Thread(runnable, "Комфорт: счёт изменённых объектов проверок"); //$NON-NLS-1$
                        thread.setDaemon(true);
                        return thread;
                    });
                timer.schedule(() ->
                {
                    try
                    {
                        check(key);
                    }
                    catch (Throwable error)
                    {
                        owner.write("mass-change check failed", error); //$NON-NLS-1$
                    }
                }, delayMs, java.util.concurrent.TimeUnit.MILLISECONDS);
            }

            private void check(Object key)
            {
                Batch done;
                synchronized (this)
                {
                    Batch batch = batches.get(key);
                    if (batch == null)
                        return;
                    long wait = batch.last + QUIET_MS - System.currentTimeMillis();
                    if (wait > 0)
                    {
                        schedule(key, wait);
                        return;
                    }
                    batches.remove(key);
                    done = batch;
                }
                report(done);
            }

            private void report(Batch batch)
            {
                int passed = batch.passed.size();
                int blocked = batch.blockedIds.size();
                String text = "check-gate-batch; project=" + batch.project + "; passed=" + passed //$NON-NLS-1$ //$NON-NLS-2$
                    + "; blocked=" + blocked + "; calls=" + batch.calls + "; causes=" + batch.causes //$NON-NLS-1$ //$NON-NLS-2$
                    + "; segments=" + batch.segments + "; durationMs=" + (batch.last - batch.first) //$NON-NLS-1$ //$NON-NLS-2$
                    + "; thread=" + batch.thread; //$NON-NLS-1$
                if (blocked == 0 || batch.project == null)
                    return;
                java.util.Set<String> reasons = new java.util.LinkedHashSet<>();
                for (String cause : batch.causes.keySet())
                {
                    String initiator = "CHECK_SCHEDULER".equals(cause) //$NON-NLS-1$
                        ? schedulerInitiators.get(batch.project) : null;
                    reasons.add(initiator != null ? initiator
                        : REASONS.getOrDefault(cause, cause.substring(cause.lastIndexOf('.') + 1)));
                }
                // Текст с числом объектов строит основной бандл: объект модуля и BM-объект — один объект.
                // При «Отключить массовые проверки» откладывание ожидаемо — предложение скрывается само.
                owner.publish(new Object[] {PREFIX + text, String.join(", ", reasons), //$NON-NLS-1$
                    Long.valueOf(System.currentTimeMillis()), batch.project, List.copyOf(batch.blocked.values()),
                    Boolean.valueOf(massiveChecksDisabled(batch.controller))});
            }

            /** Значение флажка, которое контроллер читает при первом вызове (поле {@code currentDeactivationModeValue}). */
            private boolean massiveChecksDisabled(Object controller)
            {
                try
                {
                    var mode = controller.getClass().getDeclaredField("currentDeactivationModeValue"); //$NON-NLS-1$
                    mode.setAccessible(true);
                    return Boolean.TRUE.equals(mode.get(controller));
                }
                catch (ReflectiveOperationException | RuntimeException e)
                {
                    owner.write("massive checks mode unknown: " + e, null); //$NON-NLS-1$
                    return false;
                }
            }

            /** CheckDeactivationController.requiresDeactivation: BmEvent.getServiceId либо сама причина. */
            private Object serviceId(Object cause) throws ReflectiveOperationException
            {
                if (cause == null || cause instanceof String)
                    return cause;
                java.lang.reflect.Method method = method(cause, "getServiceId"); //$NON-NLS-1$
                return method != null ? method.invoke(cause) : cause;
            }

            private Object call(Object target, String name) throws ReflectiveOperationException
            {
                java.lang.reflect.Method method = target != null ? method(target, name) : null;
                return method != null ? method.invoke(target) : null;
            }

            /** Открытый метод без параметров; классы реализаций EDT бывают непубличными. */
            private java.lang.reflect.Method method(Object target, String name)
            {
                return methods.computeIfAbsent(target.getClass().getName() + '#' + name, key ->
                {
                    try
                    {
                        java.lang.reflect.Method method = target.getClass().getMethod(name);
                        method.setAccessible(true);
                        return java.util.Optional.of(method);
                    }
                    catch (ReflectiveOperationException | RuntimeException e)
                    {
                        return java.util.Optional.empty();
                    }
                }).orElse(null);
            }

            private static final class Batch
            {
                final Object project;
                final Object controller;
                /** Объекты ({@code bm:id} или папка объекта), пересчитанные штатно; их остальные контексты тоже. */
                final java.util.Set<Object> passed = new java.util.HashSet<>();
                /** Сколько из {@link #passed} — BM-объекты. */
                int passedBm;
                final java.util.Set<Object> blockedIds = new java.util.HashSet<>();
                /** «сегмент\nобъект» → {объект, EClass, сегмент, класс контекста} для «Запустить». */
                final Map<String, Object[]> blocked = new java.util.LinkedHashMap<>();
                final Map<String, Integer> causes = new java.util.TreeMap<>();
                final Map<String, Integer> segments = new java.util.TreeMap<>();
                final long first = System.currentTimeMillis();
                final String thread = Thread.currentThread().getName();
                long last;
                int calls;

                Batch(Object project, Object controller)
                {
                    this.project = project;
                    this.controller = controller;
                }
            }
        }
    }

    /**
     * Вплетение через {@link WeavingHook}, вызовы наружу — через {@code System.getProperties}, без
     * ветвлений в байткоде (кадры стека чужих методов не пересчитываются).
     *
     * <p>Парсеры: {@link #PROP_BEFORE_CREATE_PARSER} в начале {@code createParser(XtextTokenStream)}.
     * Помощник частичного разбора: результат каждого {@code IParser.parse} в {@code reparse} проходит
     * через {@link #PROP_AFTER_CHUNK_PARSE}.
     */
    private static final class EarlyWeaving
        implements WeavingHook
    {
        static final String PROP_BEFORE_CREATE_PARSER = "tormozit.bslParser.beforeCreateParser"; //$NON-NLS-1$
        static final String PROP_AFTER_CHUNK_PARSE = "tormozit.bslParser.afterChunkParse"; //$NON-NLS-1$
        static final String PROP_SUPPRESSION_COMMENT = "tormozit.bslParser.suppressionComment"; //$NON-NLS-1$

        private static final String BSL_PARSER = "com._1c.g5.v8.dt.bsl.parser.antlr.BslParser"; //$NON-NLS-1$
        private static final String CUSTOM_BSL_PARSER = "com._1c.g5.v8.dt.bsl.parser.antlr.CustomBslParser"; //$NON-NLS-1$
        private static final String HELPER = "com._1c.g5.v8.dt.bsl.parser.antlr.BslPartialParsingHelper"; //$NON-NLS-1$
        /**
         * {@code extractSuppressions(ILeafNode)} отрезает {@code "//"} от текста любого листа {@code SL_COMMENT}
         * и падает ({@code StringIndexOutOfBoundsException}) на скрытой нами односимвольной директиве,
         * например скобке в условии {@code #Если Не (…) Тогда}. Валидация модуля при этом обрывается.
         */
        private static final String SUPPRESSION_PROVIDER = "com._1c.g5.v8.dt.bsl.validation.BslSuppressionProvider"; //$NON-NLS-1$
        /**
         * Провайдер свёрток BSL EDT: в начало {@code isInitiallyCollapsed(EObject)} вставлен вызов
         * функции основного бандла ({@link #PROP_INITIALLY_COLLAPSED}) — «Автоматически сворачиваемые
         * области» (issue #527). Из основного бандла вплетение не успевает: класс грузится раньше
         * его активации. Функции может ещё не быть (основной бандл не стартовал) — тогда вставка
         * ничего не делает.
         */
        private static final String FOLDING_PROVIDER = "com._1c.g5.v8.dt.bsl.ui.folding.BslFoldingRegionProvider"; //$NON-NLS-1$
        static final String PROP_INITIALLY_COLLAPSED = "tormozit.bslFolding.initiallyCollapsed"; //$NON-NLS-1$
        private static final String FOLDING_STRUCTURE = "org.eclipse.xtext.ui.editor.folding.DefaultFoldingStructureProvider"; //$NON-NLS-1$
        static final String PROP_FOLDING_UPDATE = "tormozit.bslFolding.update"; //$NON-NLS-1$
        static final String PROP_LITERAL_FOLDING = "tormozit.bslFolding.literals"; //$NON-NLS-1$
        private static final String FOLDING_PREFERENCES =
            "com._1c.g5.v8.dt.bsl.ui.folding.BslFoldingPreferencePage"; //$NON-NLS-1$
        static final String PROP_FOLDING_PREFERENCES = "tormozit.bslFolding.preferences"; //$NON-NLS-1$
        static final String PROP_INITIAL_FOLDING_PREFERENCES = "tormozit.bslFolding.initialPreferences"; //$NON-NLS-1$
        private static final String INITIALLY_COLLAPSED_DESC = "(Lorg/eclipse/emf/ecore/EObject;)Z"; //$NON-NLS-1$
        /**
         * Область вкладок воркбенча: штатная кнопка списка вкладок видна всегда, а не только при
         * скрытых вкладках (issue #730). SWT показывает её по флагу {@code showChevron}, который
         * {@code setItemSize(GC)} пересчитывает сам; вставка добавляет к условию «папка помечена
         * ключом {@link #TAB_FOLDER_MARK}». Пометку ставит основной бандл
         * ({@code tormozit.WorkbenchTabsHook}), непомеченные папки ведут себя штатно. Из основного
         * бандла вплетение не успевает: SWT загружен задолго до его активации.
         */
        private static final String TAB_FOLDER = "org.eclipse.swt.custom.CTabFolder"; //$NON-NLS-1$
        private static final String TAB_FOLDER_INTERNAL = "org/eclipse/swt/custom/CTabFolder"; //$NON-NLS-1$
        /** Должен совпадать с {@code PartListButton.KEY} в {@code tormozit.WorkbenchTabsHook}. */
        static final String TAB_FOLDER_MARK = "tormozit.workbench.partListButton"; //$NON-NLS-1$
        /**
         * Итог вплетения в {@link #TAB_FOLDER} для основного бандла: строка, начинающаяся с
         * {@code "woven"}, — вставка применена. Свойства нет — класс через хук не проходил.
         */
        static final String PROP_TAB_FOLDER_CHEVRON = "tormozit.tabFolder.chevronPatch"; //$NON-NLS-1$
        /**
         * Список вкладок воркбенча (кнопка в области вкладок): его строка поиска ищет по подстроке
         * и не учитывает имя проекта, которое основной бандл добавляет к подписям строк
         * ({@code tormozit.WorkbenchTabsHook.PartListLabels}). В {@code setMatcherString} текст
         * запроса перед {@code SearchPattern.setPattern} проходит через
         * {@link #PROP_PART_LIST_PATTERN}, в {@code findElement} результат
         * {@code ILabelProvider.getText} — через {@link #PROP_PART_LIST_STOCK_TEXT}. Класс
         * загружается вместе с воркбенчем, раньше активации основного бандла. До неё функции —
         * тождественные (ставит {@link #install}), основной бандл подменяет их своими.
         */
        private static final String PART_LIST_CONTROL =
            "org.eclipse.e4.ui.internal.workbench.renderers.swt.AbstractTableInformationControl"; //$NON-NLS-1$
        /** Должен совпадать с {@code PROP_STOCK_TEXT} в {@code tormozit.WorkbenchTabsHook.PartListLabels}. */
        static final String PROP_PART_LIST_STOCK_TEXT = "tormozit.partList.stockText"; //$NON-NLS-1$
        /** Должен совпадать с {@code PROP_PATTERN} в {@code tormozit.WorkbenchTabsHook.PartListLabels}. */
        static final String PROP_PART_LIST_PATTERN = "tormozit.partList.pattern"; //$NON-NLS-1$
        /** Итог вплетения в {@link #PART_LIST_CONTROL} для основного бандла, как {@link #PROP_TAB_FOLDER_CHEVRON}. */
        static final String PROP_PART_LIST_CONTROL = "tormozit.partList.controlPatch"; //$NON-NLS-1$
        private static final String COMPARISON_EDITOR =
            "com._1c.g5.v8.dt.internal.compare.ui.editor.DtComparisonEditor"; //$NON-NLS-1$
        private static final String COMPARISON_SETUP =
            "com._1c.g5.v8.dt.internal.compare.ui.wizard.DataSourcesAndStrategyPage"; //$NON-NLS-1$
        private static final String GIT_MERGE_OPTIONS =
            "com._1c.g5.v8.dt.internal.compare.git.ui.dialogs.MergeOptionsSelectionDialog"; //$NON-NLS-1$
        private static final String GIT_MERGE_TARGET =
            "com._1c.g5.v8.dt.internal.compare.git.ui.dialogs.DtMergeTargetSelectionDialog"; //$NON-NLS-1$
        private static final String GIT_MERGE_PERFORMER =
            "com._1c.g5.v8.dt.compare.git.merge.AbstractMergePerformer"; //$NON-NLS-1$
        private static final String PROP_LAST_MERGE_SETTINGS_UI = "tormozit.compare.lastMergeSettingsUi"; //$NON-NLS-1$
        private static final String PROP_LAST_MERGE_SETTINGS_GIT_FILE = "tormozit.compare.lastMergeSettingsGitFile"; //$NON-NLS-1$
        static final String PROP_MERGE_CONFIRMATION = "tormozit.compare.mergeConfirmation"; //$NON-NLS-1$
        private static final String PROP_AFTER_MERGE = "tormozit.compare.afterMerge"; //$NON-NLS-1$
        /** Задание штатного объединения Git: индексирует изменённые файлы и создаёт коммит слияния. */
        private static final String MERGE_COMMIT_CALLBACK =
            "com._1c.g5.v8.dt.compare.git.merge.AbstractMergePerformer$MergeCallback"; //$NON-NLS-1$
        /** Совпадает с CompareConfigMenuHook.MergePreflight.BEFORE_COMMIT. */
        private static final String PROP_BEFORE_MERGE_COMMIT = "tormozit.compare.beforeMergeCommit"; //$NON-NLS-1$
        private static final String EDITOR_MATCHING = "com._1c.g5.v8.dt.ui.editor.DtEditorMatchingStrategy"; //$NON-NLS-1$
        private static final String GRANULAR_EDITOR = "com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor"; //$NON-NLS-1$
        private static final String PROPERTY_SHEET = "com._1c.g5.v8.dt.md.ui.properties.MdPropertySheetPage"; //$NON-NLS-1$
        private static final String PROPERTY_SHEET_MONITOR = PROPERTY_SHEET + "$Monitor"; //$NON-NLS-1$
        private static final String PROP_SELECTION_INVALIDATE = "tormozit.propertySheet.invalidate"; //$NON-NLS-1$
        private static final String PROP_SELECTION_OPERATION = "tormozit.propertySheet.operation"; //$NON-NLS-1$
        private static final String PROP_SELECTION_RESULT = "tormozit.propertySheet.result"; //$NON-NLS-1$
        private static final String PROP_SELECTION_PATCH = "tormozit.propertySheet.patch"; //$NON-NLS-1$
        private static final String PROP_SELECTION_PROGRESS = "tormozit.propertySheet.progress"; //$NON-NLS-1$
        private static final String PROP_SELECTION_PROGRESS_DONE = "tormozit.propertySheet.progressDone"; //$NON-NLS-1$
        private static final String PROP_SELECTION_MONITOR_PATCH = "tormozit.propertySheet.monitorPatch"; //$NON-NLS-1$
        /** Совпадает с MdEditorTabsHook.PROP_PAGES_CREATED. */
        private static final String PROP_PAGES_CREATED = "tormozit.mdEditor.pagesCreated"; //$NON-NLS-1$
        private static final String TREE_VIEWER = "org.eclipse.jface.viewers.AbstractTreeViewer"; //$NON-NLS-1$
        private static final String FORM_PRESENTATION =
            "com._1c.g5.v8.dt.form.internal.presentation.wysiwyg.FormWysiwygRepresentation"; //$NON-NLS-1$
        private static final String FORM_PAGE = "com._1c.g5.v8.dt.form.ui.editor.FormEditorPage"; //$NON-NLS-1$
        private static final String PROP_FORM_ALLOWED = "tormozit.formPreview.allowed"; //$NON-NLS-1$
        private static final String PROP_FORM_EVENT = "tormozit.formPreview.event"; //$NON-NLS-1$
        private static final String PROP_FORM_PATCH = "tormozit.formPreview.patch."; //$NON-NLS-1$
        private static final String PROP_FORM_SETTINGS_PATCH = "tormozit.formPreview.settingsPatch"; //$NON-NLS-1$
        private static final String FORM_RENDER_CALLBACK = FORM_PRESENTATION + "$1"; //$NON-NLS-1$
        private static final String FORM_PRESENTATION_INTERNAL = FORM_PRESENTATION.replace('.', '/');
        private static final String FORM_RENDER_EVENT = "Lcom/_1c/g5/v8/dt/form/model/NativeRenderEvent;"; //$NON-NLS-1$
        private static final String PROP_FORM_CLICK_REQUEST = "tormozit.formPreview.clickRequest"; //$NON-NLS-1$
        private static final String PROP_FORM_CLICK_RENDER = "tormozit.formPreview.clickRender"; //$NON-NLS-1$
        private static final String PROP_FORM_CLICK_PATCH = "tormozit.formPreview.clickPatch."; //$NON-NLS-1$
        private static final String SEARCH_TREE_LAYOUT =
            "com._1c.g5.v8.dt.internal.search.ui.provider.SearchResultTreeLayoutManager"; //$NON-NLS-1$
        private static final String PROP_COMMON_CHILDREN = "tormozit.commonNode.children"; //$NON-NLS-1$
        private static final String PROP_COMMON_SEARCH_NODE = "tormozit.commonNode.searchNode"; //$NON-NLS-1$
        private static final String NAVIGATOR_MAPPER =
            "com._1c.g5.v8.dt.ui.aef.component.NavigatorTreeComponent$NavigatorMapper"; //$NON-NLS-1$
        private static final String PROP_COMMON_VIEW_NODE = "tormozit.commonNode.viewNode"; //$NON-NLS-1$
        /** Совпадает с WorkbenchTabsHook.EditorModelMatching.PROPERTY. */
        static final String PROP_EDITOR_MODEL_EQUALS = "tormozit.editor.modelEquals"; //$NON-NLS-1$
        private static final String MULTILANGUAGE_COMPONENT =
            "com._1c.g5.v8.dt.md.ui.aef.components.AbstractMultilanguageComponent"; //$NON-NLS-1$
        private static final String SINGLE_LANGUAGE_COMPONENT =
            "com._1c.g5.v8.dt.md.ui.aef.components.AbstractSingleLanguageComponent"; //$NON-NLS-1$
        private static final String PROP_LOCAL_STRING_SOURCE = "tormozit.localStringDialog.source"; //$NON-NLS-1$
        private static final String DCS_LOCAL_STRING_EDITOR =
            "com._1c.g5.v8.dt.dcs.ui.valueeditors.LocalStringEditor"; //$NON-NLS-1$
        private static final String DCS_FIELD_EDITING =
            "com._1c.g5.v8.dt.dcs.ui.datasets.fields.DataSetsFieldsEditingSupport"; //$NON-NLS-1$
        private static final String DCS_PARAMETER_EDITING =
            "com._1c.g5.v8.dt.dcs.ui.parameters.ParametersEditingSupport"; //$NON-NLS-1$
        /**
         * Блокировщик документа BSL. Грузится раньше активации основного бандла, а агента
         * перезагрузки классов в EDT нет — вплетение из основного бандла не срабатывало ни разу
         * (временный лог 15.10.2026 10:33: {@code weaveCalls=0}, {@code instrumentation=false}).
         *
         * <p>{@code waitUpdatingDataModel}: ранний выход по {@link #PROP_SKIP_WAIT} — функцию ставит
         * основной бандл ({@code BslXtextDocumentHook}), до него — «внутри расчёта автодополнения».
         *
         * <p>{@code readOnlyForContentAssist}: штатный метод не берёт ни монитора, ни блокировки и
         * считает по модели, которую в это время перестраивают, — гонка, «Переполнение стека».
         * Вплетены монитор ресурса и блокировка чтения ({@link AssistReadLock}) — порядок как у
         * {@code internalReadOnly}, без запуска разбора.
         */
        private static final String BSL_HIGHLIGHTING =
            "com._1c.g5.v8.dt.bsl.ui.syntaxcoloring.BslHighlightingReconciler"; //$NON-NLS-1$
        private static final String XTEXT_DOCUMENT = "org.eclipse.xtext.ui.editor.model.XtextDocument"; //$NON-NLS-1$
        private static final String BSL_XTEXT_DOCUMENT = "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocument"; //$NON-NLS-1$
        private static final String PROP_VALIDATION_TRACE = "tormozit.bslXtextDoc.validationTrace"; //$NON-NLS-1$
        /** Совпадает с {@code BslXtextDocumentHook.ValidationTrace.PROP_ERROR}: текст исключения из ATHROW. */
        private static final String PROP_VALIDATION_ERROR = "tormozit.bslXtextDoc.validationTrace.error"; //$NON-NLS-1$
        private static final String PROP_MODEL_HIGHLIGHTING = "tormozit.bslHighlighting.modelChanged"; //$NON-NLS-1$
        private static final String ANNOTATION_ISSUE_PROCESSOR =
            "org.eclipse.xtext.ui.editor.validation.AnnotationIssueProcessor"; //$NON-NLS-1$
        private static final String PROP_QUERY_ANNOTATIONS = "tormozit.queryLiteral.filterAnnotations"; //$NON-NLS-1$
        private static final String DOC_LOCKER =
            "com._1c.g5.v8.dt.bsl.ui.editor.BslXtextDocument$CustomXtextDocumentLocker"; //$NON-NLS-1$
        private static final String PROP_VALIDATION_REENTRY = "tormozit.bslXtextDoc.validationReentry"; //$NON-NLS-1$
        private static final String HANDLY_RECONCILING_WORK =
            "org.eclipse.handly.xtext.ui.editor.HandlyXtextDocument$T2MReconcilingUnitOfWork"; //$NON-NLS-1$
        /** Совпадает с {@code BslXtextDocumentHook.PROP_SKIP_WAIT}. */
        static final String PROP_SKIP_WAIT = "tormozit.bslXtextDoc.skipWaitUpdatingDataModel"; //$NON-NLS-1$
        static final String PROP_SKIP_LOCAL_DERIVED_WAIT = "tormozit.bslXtextDoc.skipLocalDerivedWait"; //$NON-NLS-1$
        static final String PROP_ASSIST_READ_BEGIN = "tormozit.bslXtextDoc.assistReadLockBegin"; //$NON-NLS-1$
        static final String PROP_ASSIST_READ_LOCKED = "tormozit.bslXtextDoc.assistReadLocked"; //$NON-NLS-1$
        static final String PROP_ASSIST_READ_END = "tormozit.bslXtextDoc.assistReadLockEnd"; //$NON-NLS-1$
        /** {@code IntSupplier}: глубина вплетённых {@code readOnlyForContentAssist} на текущем потоке. */
        static final String PROP_ASSIST_READ_DEPTH = "tormozit.bslXtextDoc.assistReadDepth"; //$NON-NLS-1$
        /**
         * Необязательный наблюдатель основного бандла {@code BiConsumer<String, Long>} (событие,
         * миллисекунды): ожидание монитора и блокировки, ошибки рефлексии.
         */
        static final String PROP_ASSIST_READ_OBSERVER = "tormozit.bslXtextDoc.assistReadObserver"; //$NON-NLS-1$
        /** Итог вплетения в {@link #DOC_LOCKER}: {@code woven wait=1 read=1} или {@code error …}. */
        static final String PROP_DOC_LOCKER_PATCH = "tormozit.bslXtextDoc.lockerPatch"; //$NON-NLS-1$
        private static final String WAIT_UPDATING_DESC =
            "(Lcom/_1c/g5/v8/dt/bsl/resource/BslResource;I)V"; //$NON-NLS-1$
        private static final String READ_FOR_ASSIST_DESC =
            "(Lorg/eclipse/xtext/util/concurrent/IUnitOfWork;)Ljava/lang/Object;"; //$NON-NLS-1$
        private static final List<String> TARGETS = List.of(BSL_PARSER, CUSTOM_BSL_PARSER, HELPER,
            SUPPRESSION_PROVIDER, FOLDING_PROVIDER, FOLDING_STRUCTURE, FOLDING_PREFERENCES, TAB_FOLDER, PART_LIST_CONTROL, COMPARISON_EDITOR,
            COMPARISON_SETUP, GIT_MERGE_OPTIONS, GIT_MERGE_TARGET, GIT_MERGE_PERFORMER,
            MERGE_COMMIT_CALLBACK, EDITOR_MATCHING, GRANULAR_EDITOR, TREE_VIEWER, SEARCH_TREE_LAYOUT, NAVIGATOR_MAPPER,
            FORM_PRESENTATION, FORM_PAGE, FORM_RENDER_CALLBACK, PROPERTY_SHEET, PROPERTY_SHEET_MONITOR,
            MULTILANGUAGE_COMPONENT, SINGLE_LANGUAGE_COMPONENT,
            DCS_LOCAL_STRING_EDITOR, DCS_FIELD_EDITING, DCS_PARAMETER_EDITING, DOC_LOCKER, BSL_HIGHLIGHTING,
            XTEXT_DOCUMENT, BSL_XTEXT_DOCUMENT, ANNOTATION_ISSUE_PROCESSOR);

        private static final String EXTRACT_SUPPRESSIONS_DESC = "(Lorg/eclipse/xtext/nodemodel/ILeafNode;)Ljava/util/Set;"; //$NON-NLS-1$
        private static final String ILEAF_NODE = "org/eclipse/xtext/nodemodel/ILeafNode"; //$NON-NLS-1$

        private static final String CREATE_PARSER_DESC =
            "(Lorg/eclipse/xtext/parser/antlr/XtextTokenStream;)Lcom/_1c/g5/v8/dt/bsl/parser/antlr/internal/InternalBslParser;"; //$NON-NLS-1$
        private static final String REPARSE_DESC =
            "(Lorg/eclipse/xtext/parser/IParser;Lorg/eclipse/xtext/parser/IParseResult;Lorg/eclipse/xtext/util/ReplaceRegion;)Lorg/eclipse/xtext/parser/IParseResult;"; //$NON-NLS-1$
        private static final String IPARSER = "org/eclipse/xtext/parser/IParser"; //$NON-NLS-1$
        private static final String IPARSE_RESULT = "org/eclipse/xtext/parser/IParseResult"; //$NON-NLS-1$

        /** Свойства ставятся до хука: вплетённый код вызывает их без проверки на {@code null}. */
        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(PROP_FOLDING_UPDATE,
                (BiFunction<Object, Boolean, Boolean>) (provider, initialize) -> Boolean.FALSE);
            System.getProperties().putIfAbsent(PROP_LITERAL_FOLDING,
                (java.util.function.BiConsumer<Object, Object>) (document, acceptor) -> {});
            System.getProperties().putIfAbsent(PROP_FOLDING_PREFERENCES,
                (java.util.function.BiConsumer<Object, Object>) (page, parent) -> {});
            System.getProperties().putIfAbsent(PROP_INITIAL_FOLDING_PREFERENCES,
                (java.util.function.BiConsumer<Object, Object>) (page, parent) -> {});
            System.getProperties().putIfAbsent(PROP_SELECTION_INVALIDATE, (Consumer<Object>) page -> {});
            System.getProperties().putIfAbsent(PROP_SELECTION_OPERATION,
                (BiFunction<Object, Runnable, Runnable>) (page, runnable) -> runnable);
            System.getProperties().putIfAbsent(PROP_SELECTION_RESULT,
                (BiFunction<Object, Runnable, Runnable>) (page, runnable) -> runnable);
            System.getProperties().putIfAbsent(PROP_SELECTION_PROGRESS,
                (BiFunction<Object, Runnable, Runnable>) (monitor, runnable) -> runnable);
            System.getProperties().putIfAbsent(PROP_SELECTION_PROGRESS_DONE,
                (BiFunction<Object, Runnable, Runnable>) (monitor, runnable) -> runnable);
            System.getProperties().putIfAbsent(PROP_FORM_ALLOWED,
                (BiFunction<Object, Boolean, Boolean>) (representation, allowed) -> allowed);
            System.getProperties().putIfAbsent(PROP_FORM_EVENT,
                (BiFunction<Object, String, Object>) (source, phase) -> null);
            System.getProperties().putIfAbsent(PROP_FORM_CLICK_REQUEST,
                (BiFunction<Object[], Boolean, Boolean>) (request, allowed) -> allowed);
            System.getProperties().putIfAbsent(PROP_FORM_CLICK_RENDER,
                (java.util.function.BiConsumer<Object[], String>) (request, phase) -> {});
            System.getProperties().putIfAbsent(PROP_PAGES_CREATED, (Consumer<Object>) editor -> {});
            System.getProperties().putIfAbsent(PROP_COMMON_CHILDREN,
                (BiFunction<Object, Object, Object>) (parent, children) -> children);
            System.getProperties().putIfAbsent(PROP_COMMON_SEARCH_NODE,
                (BiFunction<Object, Object, Object>) (adapter, node) -> node);
            System.getProperties().putIfAbsent(PROP_COMMON_VIEW_NODE,
                (BiFunction<Object, Object, Object>) (model, node) -> node);
            System.getProperties().put(PROP_BEFORE_CREATE_PARSER,
                (Consumer<Object>) stream -> BslParserHook.beforeCreateParser(stream));
            System.getProperties().put(PROP_AFTER_CHUNK_PARSE,
                (BiFunction<Object, Object[], Object>) BslParserHook::afterChunkParse);
            // Не «//…» бывает только скрытая нами директива: для разбора подавлений — пустой комментарий.
            System.getProperties().put(PROP_SUPPRESSION_COMMENT,
                (Function<Object, Object>) text -> text instanceof String s && !s.startsWith("//") ? "//" : text); //$NON-NLS-1$ //$NON-NLS-2$
            System.getProperties().putIfAbsent(PROP_PART_LIST_STOCK_TEXT, (Function<Object, Object>) text -> text);
            System.getProperties().putIfAbsent(PROP_PART_LIST_PATTERN, (Function<Object, Object>) text -> text);
            System.getProperties().putIfAbsent(PROP_EDITOR_MODEL_EQUALS,
                (BiFunction<Object, Object, Boolean>) java.util.Objects::equals);
            System.getProperties().putIfAbsent(PROP_MERGE_CONFIRMATION, (Function<Object, Object>) editor ->
            {
                try
                {
                    var method = editor.getClass().getDeclaredMethod("openMergeConfirmationDialog"); //$NON-NLS-1$
                    method.setAccessible(true);
                    return method.invoke(editor);
                }
                catch (ReflectiveOperationException e)
                {
                    throw new IllegalStateException(e);
                }
            });
            System.getProperties().putIfAbsent(PROP_AFTER_MERGE, (Function<Object, Object>) editor -> null);
            System.getProperties().putIfAbsent(PROP_LAST_MERGE_SETTINGS_UI, (Consumer<Object>) dialog -> {});
            System.getProperties().putIfAbsent(PROP_LAST_MERGE_SETTINGS_GIT_FILE,
                (BiFunction<Object, Object, Object>) (handle, filename) -> filename);
            System.getProperties().putIfAbsent(PROP_BEFORE_MERGE_COMMIT, (Function<Object, Object>) callback -> null);
            System.getProperties().putIfAbsent(PROP_LOCAL_STRING_SOURCE,
                (BiFunction<Object, Object, Object>) (dialog, component) -> dialog);
            System.getProperties().putIfAbsent(PROP_QUERY_ANNOTATIONS,
                (BiFunction<Object, Object, Object>) (model, annotations) -> annotations);
            // До основного бандла: ожидание бессмысленно только внутри расчёта — разбор ждёт наш монитор.
            System.getProperties().putIfAbsent(PROP_SKIP_WAIT,
                (java.util.function.BooleanSupplier) () -> AssistReadLock.depth() > 0);
            // Вход и выход — только здесь: подмена посреди вызова дала бы выход не из того монитора.
            System.getProperties().put(PROP_ASSIST_READ_BEGIN, (Function<Object, Object>) AssistReadLock::begin);
            System.getProperties().put(PROP_ASSIST_READ_LOCKED, (Runnable) AssistReadLock::locked);
            System.getProperties().put(PROP_ASSIST_READ_END, (java.util.function.Supplier<Object>) AssistReadLock::end);
            System.getProperties().put(PROP_ASSIST_READ_DEPTH, (java.util.function.IntSupplier) AssistReadLock::depth);
            System.getProperties().put(PROP_SKIP_LOCAL_DERIVED_WAIT,
                (java.util.function.Predicate<Object>) AssistReadLock::skipLocalDerivedWait);
            System.getProperties().putIfAbsent(PROP_MODEL_HIGHLIGHTING,
                (java.util.function.BiPredicate<Object, Object>) (reconciler, resource) -> false);
            System.getProperties().putIfAbsent(PROP_VALIDATION_TRACE,
                (java.util.function.BiConsumer<Object, String>) (document, phase) -> {});
            System.getProperties().putIfAbsent(PROP_VALIDATION_ERROR,
                (java.util.function.Consumer<Object>) error -> {});
            System.getProperties().put(PROP_VALIDATION_REENTRY,
                (java.util.function.BiPredicate<Object, Object>) (work, currentJob) ->
                    currentJob != null && work != null && HANDLY_RECONCILING_WORK.equals(work.getClass().getName()));
            context.registerService(WeavingHook.class, new EarlyWeaving(), null);
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING)
                return;
            String name = wovenClass.getClassName();
            if (!TARGETS.contains(name))
                return;
            try
            {
                byte[] transformed = transform(wovenClass);
                if (transformed != null)
                    wovenClass.setBytes(transformed);
                else
                    WeavingFailures.unmatched(wovenClass, getClass());
            }
            catch (Throwable t)
            {
                WeavingFailures.failed(wovenClass, getClass(), t);
                if (PROPERTY_SHEET.equals(name))
                    System.setProperty(PROP_SELECTION_PATCH, "error " + t); //$NON-NLS-1$
                if (PROPERTY_SHEET_MONITOR.equals(name))
                    System.setProperty(PROP_SELECTION_MONITOR_PATCH, "error " + t); //$NON-NLS-1$
                // Класс остаётся штатным: лучше без исправления, чем без парсера.
                if (TAB_FOLDER.equals(name))
                    System.setProperty(PROP_TAB_FOLDER_CHEVRON, "error " + t); //$NON-NLS-1$
                if (PART_LIST_CONTROL.equals(name))
                    System.setProperty(PROP_PART_LIST_CONTROL, "error " + t); //$NON-NLS-1$
                if (FORM_PRESENTATION.equals(name) || FORM_PAGE.equals(name))
                    System.setProperty(PROP_FORM_PATCH + name, "error " + t); //$NON-NLS-1$
                if (FORM_PRESENTATION.equals(name) || FORM_RENDER_CALLBACK.equals(name))
                    System.setProperty(PROP_FORM_CLICK_PATCH + name, "error " + t); //$NON-NLS-1$
                if (DOC_LOCKER.equals(name))
                {
                    System.setProperty(PROP_DOC_LOCKER_PATCH, "error " + t); //$NON-NLS-1$
                    System.setProperty(PROP_VALIDATION_REENTRY + ".patch", "error " + t); //$NON-NLS-1$ //$NON-NLS-2$
                }
                if (XTEXT_DOCUMENT.equals(name) || BSL_XTEXT_DOCUMENT.equals(name))
                    System.setProperty(PROP_VALIDATION_TRACE
                        + (BSL_XTEXT_DOCUMENT.equals(name) ? ".bsl.patch" : ".patch"), "error " + t); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                if (ANNOTATION_ISSUE_PROCESSOR.equals(name))
                    System.setProperty(PROP_QUERY_ANNOTATIONS + ".patch", "error " + t); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /** Перехватывает подтверждение до переключения редактора в режим объединения. */
        private static byte[] transformComparisonEditor(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"startMerge".equals(name) || !"()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPARISON_EDITOR.replace('.', '/'))
                                && "openMergeConfirmationDialog".equals(method) && "()Z".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                    "()Ljava/util/Properties;", false);
                                super.visitLdcInsn(PROP_MERGE_CONFIRMATION);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function");
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean");
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false);
                                touched[0]++;
                            }
                            else if (opcode == Opcodes.INVOKEVIRTUAL
                                && owner.equals(COMPARISON_EDITOR.replace('.', '/'))
                                && "runMergeProcess".equals(method) && "(Z)V".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                                // После штатного процесса, до обработки результата и закрытия сравнения.
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties",
                                    "()Ljava/util/Properties;", false);
                                super.visitLdcInsn(PROP_AFTER_MERGE);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function");
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply",
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", true);
                                super.visitInsn(Opcodes.POP);
                                touched[1]++;
                            }
                            else
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }
                    };
                }
            }, 0);
            System.setProperty("tormozit.compare.mergeConfirmationPatch",
                touched[0] == 1 && touched[1] == 1 ? "woven" : "missing merge call");
            return touched[0] == 1 && touched[1] == 1 ? writer.toByteArray() : null;
        }

        private static byte[] transformLastMergeSettings(String className, byte[] bytes)
        {
            String composite = "Lorg/eclipse/swt/widgets/Composite;"; //$NON-NLS-1$
            String method;
            String descriptor;
            int returnOpcode;
            if (COMPARISON_SETUP.equals(className))
            {
                method = "validateDataSources"; //$NON-NLS-1$
                descriptor = "()Z"; //$NON-NLS-1$
                returnOpcode = Opcodes.IRETURN;
            }
            else if (GIT_MERGE_OPTIONS.equals(className))
            {
                method = "createDialogArea"; //$NON-NLS-1$
                descriptor = "(" + composite + ")" + composite; //$NON-NLS-1$ //$NON-NLS-2$
                returnOpcode = Opcodes.ARETURN;
            }
            else if (GIT_MERGE_TARGET.equals(className))
            {
                method = "createCustomArea"; //$NON-NLS-1$
                descriptor = "(" + composite + ")V"; //$NON-NLS-1$ //$NON-NLS-2$
                returnOpcode = Opcodes.RETURN;
            }
            else
            {
                method = "buildDescriptor"; //$NON-NLS-1$
                descriptor = null;
                returnOpcode = -1;
            }
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                    if (!method.equals(name) || descriptor != null && !descriptor.equals(desc))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == returnOpcode)
                            {
                                emitGetProperty(mv, PROP_LAST_MERGE_SETTINGS_UI, "java/util/function/Consumer"); //$NON-NLS-1$
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                touched[0]++;
                            }
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String desc,
                            boolean isInterface)
                        {
                            if (descriptor == null && opcode == Opcodes.INVOKEINTERFACE
                                && owner.equals("com/_1c/g5/v8/dt/compare/core/IComparisonManager") //$NON-NLS-1$
                                && name.equals("deserializeMergeSettings") //$NON-NLS-1$
                                && desc.equals("(Lcom/_1c/g5/v8/dt/compare/core/ComparisonProcessHandle;Ljava/lang/String;)" //$NON-NLS-1$
                                    + "Lcom/_1c/g5/v8/dt/compare/settings/model/RestoredMergeSettings;")) //$NON-NLS-1$
                            {
                                // Перед десериализацией EDT заменяем выбор репозитория файлом текущего проекта.
                                super.visitInsn(Opcodes.DUP2);
                                emitGetProperty(mv, PROP_LAST_MERGE_SETTINGS_GIT_FILE, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP_X2);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/String"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitInsn(Opcodes.POP);
                                touched[0]++;
                            }
                            super.visitMethodInsn(opcode, owner, name, desc, isInterface);
                        }
                    };
                }
            }, 0);
            return (descriptor == null ? touched[0] == 1 : touched[0] > 0) ? writer.toByteArray() : null;
        }

        /**
         * Вызов в начале задания, до сбора изменённых файлов в индекс: всё, что основной бандл
         * запишет на диск в этой точке, попадает в коммит слияния.
         */
        private static byte[] transformMergeCommitCallback(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"addChangesToIndexAndMergeAdditionalFiles".equals(name) //$NON-NLS-1$
                        || !("(Lorg/eclipse/core/runtime/IProgressMonitor;)V".equals(descriptor)
                            || ("(Lcom/_1c/g5/v8/dt/compare/core/CompareMergeProcessBatch;"
                                + "Lorg/eclipse/core/runtime/IProgressMonitor;)V").equals(descriptor)))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(PROP_BEFORE_MERGE_COMMIT);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            super.visitInsn(Opcodes.POP);
                            touched[0]++;
                        }
                    };
                }
            }, 0);
            System.setProperty("tormozit.compare.mergeCommitPatch", touched[0] == 1 ? "woven" : "missing method"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            return touched[0] == 1 ? writer.toByteArray() : null;
        }

        /**
         * Issue 726: сохраняем проверки входа EDT и меняем только Objects.equals двух моделей.
         * Вставка без ветвлений и локальных переменных сохраняет исходные кадры стека.
         */
        private static byte[] transformEditorMatching(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"matches".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/ui/IEditorReference;Lorg/eclipse/ui/IEditorInput;)Z".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKESTATIC && "java/util/Objects".equals(owner) //$NON-NLS-1$
                                && "equals".equals(name) //$NON-NLS-1$
                                && "(Ljava/lang/Object;Ljava/lang/Object;)Z".equals(descriptor)) //$NON-NLS-1$
                            {
                                // [requested, existing, function] -> [function, requested, existing].
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PROP_EDITOR_MODEL_EQUALS);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.DUP_X2);
                                super.visitInsn(Opcodes.POP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                touched[0]++;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }
                    };
                }
            }, 0);
            // При изменении структуры метода EDT не применять частичный патч.
            return touched[0] == 1 ? writer.toByteArray() : null;
        }

        /** Сохранённое название и назначение значков вкладкам до showEditorInput и первой отрисовки. */
        private static byte[] transformGranularEditor(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv != null && "createPages".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                if (opcode == Opcodes.INVOKESPECIAL && "org/eclipse/ui/forms/editor/FormEditor".equals(owner) //$NON-NLS-1$
                                    && "createPages".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    emitGetProperty(this, PROP_PAGES_CREATED, "java/util/function/Consumer"); //$NON-NLS-1$
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                        "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                    touched[1]++;
                                }
                            }
                        };
                    if (mv == null || !"init".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/ui/IEditorSite;Lcom/_1c/g5/v8/dt/ui/editor/input/IDtEditorInput;)V".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (opcode == Opcodes.INVOKESPECIAL && "org/eclipse/ui/forms/editor/FormEditor".equals(owner) //$NON-NLS-1$
                                && "init".equals(name) //$NON-NLS-1$
                                && "(Lorg/eclipse/ui/IEditorSite;Lorg/eclipse/ui/IEditorInput;)V".equals(descriptor)) //$NON-NLS-1$
                            {
                                // Ссылка ещё хранит название из MPart. Позже makeInitialized установит актуальное.
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitTypeInsn(Opcodes.CHECKCAST, "org/eclipse/ui/internal/PartSite"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "org/eclipse/ui/internal/PartSite", //$NON-NLS-1$
                                    "getPartReference", "()Lorg/eclipse/ui/IWorkbenchPartReference;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "org/eclipse/ui/IWorkbenchPartReference", //$NON-NLS-1$
                                    "getTitle", "()Ljava/lang/String;", true); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, GRANULAR_EDITOR.replace('.', '/'),
                                    "setPartName", "(Ljava/lang/String;)V", false); //$NON-NLS-1$ //$NON-NLS-2$
                                touched[0]++;
                            }
                        }
                    };
                }
            }, 0);
            return touched[0] == 1 && touched[1] == 1 ? writer.toByteArray() : null;
        }

        /** Ворота пересчёта, замеры и окончание применения настроек макета. */
        private static byte[] transformFormPreview(String className, byte[] bytes)
        {
            boolean representation = FORM_PRESENTATION.equals(className);
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[6];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (representation && "rebuild".equals(name) && ("(" + FORM_RENDER_EVENT + "Z)V").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        return formClickRequestVisitor(mv, touched);
                    boolean gate = representation && "isRebuildAllowed".equals(name) //$NON-NLS-1$
                        && "()Z".equals(descriptor); //$NON-NLS-1$
                    boolean timed = representation
                        ? "rebuildInternal".equals(name) && descriptor.equals( //$NON-NLS-1$
                            "(Lcom/_1c/g5/v8/dt/form/model/Form;Lcom/_1c/g5/v8/dt/form/mapping/model/CommandInterfaceMapping;Lcom/_1c/g5/v8/dt/form/model/NativeRenderEvent;Z)V") //$NON-NLS-1$
                        : "createPageControlsInternal".equals(name) //$NON-NLS-1$
                            && "(Lorg/eclipse/ui/forms/IManagedForm;)V".equals(descriptor); //$NON-NLS-1$
                    boolean settings = !representation && "createGraphicalViewer".equals(name) //$NON-NLS-1$
                        && "(Lorg/eclipse/swt/widgets/Composite;)V".equals(descriptor); //$NON-NLS-1$
                    if (!gate && !timed && !settings)
                        return mv;
                    touched[settings ? 3 : gate ? 0 : 1]++;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private void callback(String phase)
                        {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(PROP_FORM_EVENT);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitLdcInsn(phase);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            super.visitInsn(Opcodes.POP);
                        }

                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            if (timed)
                                callback(representation ? "render.begin" : "open.begin"); //$NON-NLS-1$ //$NON-NLS-2$
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (gate && opcode == Opcodes.IRETURN)
                            {
                                // Исходный boolean остаётся аргументом: штатное false не превращаем в true.
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PROP_FORM_ALLOWED);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Z", false); //$NON-NLS-1$
                            }
                            if (timed && (opcode == Opcodes.RETURN || opcode == Opcodes.ATHROW))
                            {
                                callback(representation
                                    ? (opcode == Opcodes.RETURN ? "render.end" : "render.error") //$NON-NLS-1$ //$NON-NLS-2$
                                    : (opcode == Opcodes.RETURN ? "open.end" : "open.error")); //$NON-NLS-1$ //$NON-NLS-2$
                                touched[2]++;
                            }
                            if (settings && opcode == Opcodes.RETURN)
                            {
                                callback("settings.end"); //$NON-NLS-1$
                                touched[4]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            boolean complete = touched[0] == (representation ? 1 : 0)
                && touched[1] == 1 && touched[2] > 0;
            if (representation)
                System.setProperty(PROP_FORM_CLICK_PATCH + className, Boolean.toString(complete && touched[5] == 1));
            else
                System.setProperty(PROP_FORM_SETTINGS_PATCH, Boolean.toString(complete && touched[3] == 1 && touched[4] > 0));
            System.setProperty(PROP_FORM_PATCH + className, complete ? "ok" : "unsupported"); //$NON-NLS-1$ //$NON-NLS-2$
            return complete ? writer.toByteArray() : null;
        }

        private static MethodVisitor formClickRequestVisitor(MethodVisitor mv, int[] touched)
        {
            return new MethodVisitor(Opcodes.ASM9, mv)
            {
                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean itf)
                {
                    super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                    if (!FORM_PRESENTATION_INTERNAL.equals(owner) || !"isRebuildAllowed".equals(name) //$NON-NLS-1$
                        || !"()Z".equals(descriptor)) //$NON-NLS-1$
                        return;
                    touched[5]++;
                    // Передаём исходное решение вместе с событием, сохраняя ветку выхода EDT.
                    mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    loadFormClickCallback(mv, PROP_FORM_CLICK_REQUEST, "java/util/function/BiFunction"); //$NON-NLS-1$
                    mv.visitInsn(Opcodes.SWAP);
                    loadFormClickArguments(mv, false);
                    mv.visitInsn(Opcodes.SWAP);
                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                    mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Boolean"); //$NON-NLS-1$
                    mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "booleanValue", "()Z", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                }
            };
        }

        /** Начало отрисовки и оба выхода из штатного try/finally, уже после освобождения блокировки. */
        private static byte[] transformFormClickRender(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] calls = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"lambda$0".equals(name) || !("(ZLcom/_1c/g5/v8/dt/form/mapping/model/CommandInterfaceMapping;" //$NON-NLS-1$ //$NON-NLS-2$
                        + FORM_RENDER_EVENT + ")V").equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean itf)
                        {
                            if (FORM_PRESENTATION_INTERNAL.equals(owner) && "rebuildInternal".equals(name)) //$NON-NLS-1$
                            {
                                calls[0]++;
                                callback("begin"); //$NON-NLS-1$
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, itf);
                            if ("java/util/concurrent/locks/ReentrantLock".equals(owner) && "unlock".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                calls[1]++;
                                callback(calls[1] == 1 ? "error" : "end"); //$NON-NLS-1$ //$NON-NLS-2$
                            }
                        }

                        private void callback(String phase)
                        {
                            loadFormClickCallback(mv, PROP_FORM_CLICK_RENDER, "java/util/function/BiConsumer"); //$NON-NLS-1$
                            loadFormClickArguments(mv, true);
                            mv.visitLdcInsn(phase);
                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                        }
                    };
                }
            }, 0);
            boolean complete = calls[0] == 1 && calls[1] == 2;
            System.setProperty(PROP_FORM_CLICK_PATCH + FORM_RENDER_CALLBACK, Boolean.toString(complete));
            return complete ? writer.toByteArray() : null;
        }

        private static void loadFormClickCallback(MethodVisitor mv, String key, String callbackType)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitLdcInsn(key);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitTypeInsn(Opcodes.CHECKCAST, callbackType);
        }

        private static void loadFormClickArguments(MethodVisitor mv, boolean render)
        {
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            if (render)
                mv.visitFieldInsn(Opcodes.GETFIELD, FORM_PRESENTATION_INTERNAL + "$1", "this$0", //$NON-NLS-1$ //$NON-NLS-2$
                    "L" + FORM_PRESENTATION_INTERNAL + ";"); //$NON-NLS-1$ //$NON-NLS-2$
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitVarInsn(Opcodes.ALOAD, render ? 3 : 1);
            mv.visitInsn(Opcodes.AASTORE);
        }

        /**
         * MdPropertySheetPage: отмена монитора инвалидирует токен, Runnable операции
         * захватывает его, все пять путей передачи результата в UI сохраняют тот же токен.
         * Имя синтетической lambda берётся из bootstrap, а не из её порядкового номера.
         * Все точки подтверждены javap целевого бандла; неполный патч не применяется.
         */
        private static byte[] transformPropertySheet(byte[] bytes)
        {
            String submitDesc = "(Lorg/eclipse/core/resources/IProject;Lorg/eclipse/jface/viewers/ISelection;Ljava/util/List;)V"; //$NON-NLS-1$
            String operationDesc = "(Lorg/eclipse/jface/viewers/ISelection;Ljava/util/List;)V"; //$NON-NLS-1$
            String[] operationName = { null };
            ClassReader reader = new ClassReader(bytes);
            reader.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    if (!"submitSelectionOperation".equals(name) || !submitDesc.equals(descriptor)) //$NON-NLS-1$
                        return null;
                    return new MethodVisitor(Opcodes.ASM9)
                    {
                        @Override
                        public void visitInvokeDynamicInsn(String name, String descriptor,
                            Handle bootstrap, Object... arguments)
                        {
                            for (Object argument : arguments)
                                if (argument instanceof Handle handle
                                    && handle.getOwner().equals(PROPERTY_SHEET.replace('.', '/'))
                                    && operationDesc.equals(handle.getDesc()))
                                    operationName[0] = handle.getName();
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[3];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean invalidate = "()V".equals(descriptor) //$NON-NLS-1$
                        && ("cancelPreviousSelectionProcess".equals(name) || "dispose".equals(name)); //$NON-NLS-1$ //$NON-NLS-2$
                    boolean submit = "submitSelectionOperation".equals(name) && submitDesc.equals(descriptor); //$NON-NLS-1$
                    boolean operation = name.equals(operationName[0]) && operationDesc.equals(descriptor);
                    if (!invalidate && !submit && !operation)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private void callback(String key, boolean wrap)
                        {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(key);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST,
                                wrap ? "java/util/function/BiFunction" : "java/util/function/Consumer"); //$NON-NLS-1$ //$NON-NLS-2$
                            if (wrap)
                                super.visitInsn(Opcodes.SWAP);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            if (wrap)
                            {
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Runnable"); //$NON-NLS-1$
                            }
                            else
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                        }

                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            if (invalidate)
                            {
                                callback(PROP_SELECTION_INVALIDATE, false);
                                touched[0]++;
                            }
                        }

                        @Override
                        public void visitInvokeDynamicInsn(String name, String descriptor,
                            Handle bootstrap, Object... arguments)
                        {
                            super.visitInvokeDynamicInsn(name, descriptor, bootstrap, arguments);
                            if (submit && descriptor.endsWith(")Ljava/lang/Runnable;")) //$NON-NLS-1$
                            {
                                callback(PROP_SELECTION_OPERATION, true);
                                touched[1]++;
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name,
                            String descriptor, boolean isInterface)
                        {
                            if (operation && opcode == Opcodes.INVOKEVIRTUAL
                                && "org/eclipse/swt/widgets/Display".equals(owner) //$NON-NLS-1$
                                && "asyncExec".equals(name) && "(Ljava/lang/Runnable;)V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                callback(PROP_SELECTION_RESULT, true);
                                touched[2]++;
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }
                    };
                }
            }, 0);
            boolean complete = touched[0] == 2 && touched[1] == 1 && touched[2] == 5;
            System.setProperty(PROP_SELECTION_PATCH, (complete ? "ok " : "unsupported ") //$NON-NLS-1$ //$NON-NLS-2$
                + java.util.Arrays.toString(touched));
            return complete ? writer.toByteArray() : null;
        }

        /** У отменённого Monitor не выполняются отложенные startProgress/stopProgress с layout. */
        private static byte[] transformPropertySheetMonitor(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    int index = "beginTask".equals(name) && "(Ljava/lang/String;I)V".equals(descriptor) ? 0 //$NON-NLS-1$ //$NON-NLS-2$
                        : "done".equals(name) && "()V".equals(descriptor) ? 1 : -1; //$NON-NLS-1$ //$NON-NLS-2$
                    if (index < 0)
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name,
                            String descriptor, boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && "org/eclipse/swt/widgets/Display".equals(owner) //$NON-NLS-1$
                                && "asyncExec".equals(name) && "(Ljava/lang/Runnable;)V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(index == 0 ? PROP_SELECTION_PROGRESS : PROP_SELECTION_PROGRESS_DONE);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Runnable"); //$NON-NLS-1$
                                touched[index]++;
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }
                    };
                }
            }, 0);
            boolean complete = touched[0] == 1 && touched[1] == 1;
            System.setProperty(PROP_SELECTION_MONITOR_PATCH, (complete ? "ok " : "unsupported ") //$NON-NLS-1$ //$NON-NLS-2$
                + java.util.Arrays.toString(touched));
            return complete ? writer.toByteArray() : null;
        }

        /** Связывает диалог с открывшим его компонентом до open(), включая наследников. */
        private static byte[] transformLocalStringSource(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if ((access & Opcodes.ACC_STATIC) != 0)
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            if (opcode != Opcodes.INVOKEVIRTUAL || !"createMultiLanguageDialog".equals(method) //$NON-NLS-1$
                                || !owner.equals(reader.getClassName())
                                || !desc.endsWith(")Lcom/_1c/g5/v8/dt/ui/dialog/LocalStringDialog;")) //$NON-NLS-1$
                                return;
                            // Стек: dialog -> function, dialog, component -> dialog.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(PROP_LOCAL_STRING_SOURCE);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.SWAP);
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/ui/dialog/LocalStringDialog"); //$NON-NLS-1$
                            touched[0]++;
                        }
                    };
                }
            }, 0);
            return touched[0] == 1 ? writer.toByteArray() : null;
        }

        /** СКД: редактор ячейки запоминает владельца, диалог получает его через cellEditor. */
        private static byte[] transformDcsLocalStringSource(String className, byte[] bytes)
        {
            boolean dialog = DCS_LOCAL_STRING_EDITOR.equals(className);
            String method = dialog ? "createDialog" : "getCellEditor"; //$NON-NLS-1$ //$NON-NLS-2$
            String desc = dialog
                ? "(Lorg/eclipse/swt/widgets/Shell;Lcom/_1c/g5/v8/dt/core/platform/IV8Project;Lorg/eclipse/emf/ecore/EObject;Ljava/lang/String;ZLjava/util/Map;)Lcom/_1c/g5/v8/dt/ui/dialog/LocalStringDialog;" //$NON-NLS-1$
                : "(Ljava/lang/Object;)Lorg/eclipse/jface/viewers/CellEditor;"; //$NON-NLS-1$
            String result = dialog ? "com/_1c/g5/v8/dt/ui/dialog/LocalStringDialog" //$NON-NLS-1$
                : "org/eclipse/jface/viewers/CellEditor"; //$NON-NLS-1$
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!method.equals(name) || !desc.equals(descriptor))
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(PROP_LOCAL_STRING_SOURCE);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, dialog ? 0 : 1);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, result);
                                touched[0]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            return touched[0] == 2 ? writer.toByteArray() : null;
        }
        /** Кадры стека остаются исходными: вставки без ветвлений и не меняют высоту стека в точках кадров. */
        private static byte[] transform(WovenClass woven)
        {
            String className = woven.getClassName();
            byte[] bytes = woven.getBytes();
            if (XTEXT_DOCUMENT.equals(className))
                return transformValidationTrace(bytes, false);
            if (BSL_XTEXT_DOCUMENT.equals(className))
                return transformValidationTrace(bytes, true);
            if (DOC_LOCKER.equals(className))
            {
                byte[] locked = transformDocLocker(bytes);
                if (locked == null)
                {
                    System.setProperty(PROP_VALIDATION_REENTRY + ".patch", "skipped: locker patch missing"); //$NON-NLS-1$ //$NON-NLS-2$
                    WeavingFailures.record(woven, EarlyWeaving.class,
                        "Повторный запуск проверки: вплетение в блокировщик не применено"); //$NON-NLS-1$
                    return null;
                }
                byte[] reentry = transformValidationReentry(locked);
                if (reentry != null)
                    return reentry;
                WeavingFailures.record(woven, EarlyWeaving.class,
                    "Повторный запуск проверки: не найдены ожидаемые участки байткода"); //$NON-NLS-1$
                return locked;
            }
            if (BSL_HIGHLIGHTING.equals(className))
                return transformModelHighlighting(bytes);
            if (ANNOTATION_ISSUE_PROCESSOR.equals(className))
                return transformQueryAnnotations(bytes);
            if (DCS_LOCAL_STRING_EDITOR.equals(className) || DCS_FIELD_EDITING.equals(className)
                || DCS_PARAMETER_EDITING.equals(className))
                return transformDcsLocalStringSource(className, bytes);
            if (MULTILANGUAGE_COMPONENT.equals(className) || SINGLE_LANGUAGE_COMPONENT.equals(className))
                return transformLocalStringSource(bytes);
            if (PROPERTY_SHEET.equals(className))
                return transformPropertySheet(bytes);
            if (PROPERTY_SHEET_MONITOR.equals(className))
                return transformPropertySheetMonitor(bytes);
            if (FORM_PRESENTATION.equals(className) || FORM_PAGE.equals(className))
                return transformFormPreview(className, bytes);
            if (FORM_RENDER_CALLBACK.equals(className))
                return transformFormClickRender(bytes);
            if (TREE_VIEWER.equals(className) || SEARCH_TREE_LAYOUT.equals(className)
                || NAVIGATOR_MAPPER.equals(className))
                return transformCommonTree(className, bytes);
            if (GRANULAR_EDITOR.equals(className))
                return transformGranularEditor(bytes);
            if (EDITOR_MATCHING.equals(className))
                return transformEditorMatching(bytes);
            if (COMPARISON_EDITOR.equals(className))
                return transformComparisonEditor(bytes);
            if (COMPARISON_SETUP.equals(className) || GIT_MERGE_OPTIONS.equals(className)
                || GIT_MERGE_TARGET.equals(className) || GIT_MERGE_PERFORMER.equals(className))
                return transformLastMergeSettings(className, bytes);
            if (MERGE_COMMIT_CALLBACK.equals(className))
                return transformMergeCommitCallback(bytes);
            if (FOLDING_PROVIDER.equals(className))
                return transformFoldingProvider(bytes);
            if (FOLDING_PREFERENCES.equals(className))
                return transformFoldingPreferences(bytes);
            if (FOLDING_STRUCTURE.equals(className))
                return transformFoldingStructure(bytes);
            if (TAB_FOLDER.equals(className))
                return transformTabFolder(bytes);
            if (PART_LIST_CONTROL.equals(className))
                return transformPartListControl(bytes);
            boolean helper = HELPER.equals(className);
            boolean suppression = SUPPRESSION_PROVIDER.equals(className);
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = new int[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null)
                        return null;
                    if (suppression)
                    {
                        if (!"extractSuppressions".equals(name) || !EXTRACT_SUPPRESSIONS_DESC.equals(descriptor)) //$NON-NLS-1$
                            return mv;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String mname, String mdesc,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, mname, mdesc, isInterface);
                                if (opcode == Opcodes.INVOKEINTERFACE && ILEAF_NODE.equals(owner) && "getText".equals(mname)) //$NON-NLS-1$
                                {
                                    emitFilter(this, PROP_SUPPRESSION_COMMENT, "java/lang/String"); //$NON-NLS-1$
                                    touched[0]++;
                                }
                            }
                        };
                    }
                    if (!helper && "createParser".equals(name) && CREATE_PARSER_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                emitBeforeCreateParser(this);
                                touched[0]++;
                            }
                        };
                    }
                    if (helper && "reparse".equals(name) && REPARSE_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String mname, String mdesc,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, mname, mdesc, isInterface);
                                if (opcode == Opcodes.INVOKEINTERFACE && IPARSER.equals(owner) && "parse".equals(mname)) //$NON-NLS-1$
                                {
                                    emitChunkResultFilter(this);
                                    touched[0]++;
                                }
                            }
                        };
                    }
                    return mv;
                }
            }, 0);
            return touched[0] > 0 ? writer.toByteArray() : null;
        }

        /** Обработка результата без новых ветвлений и локальных переменных. */
        private static byte[] transformCommonTree(String className, byte[] bytes)
        {
            boolean tree = TREE_VIEWER.equals(className);
            boolean mapper = NAVIGATOR_MAPPER.equals(className);
            String method = tree ? "getSortedChildren" : mapper ? "createModelToView" : "insertWorkbenchAdapter"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            String descriptor = tree ? "(Ljava/lang/Object;)[Ljava/lang/Object;" //$NON-NLS-1$
                : mapper ? "(Ljava/lang/Object;)Lcom/_1c/g5/aef2/standard/viewModels/TreeItemViewModel;" //$NON-NLS-1$
                : "(Lorg/eclipse/ui/model/IWorkbenchAdapter;Ljava/lang/Object;Lcom/_1c/g5/v8/bm/integration/IBmModel;)Lcom/_1c/g5/v8/dt/internal/search/ui/provider/MatchTreeItem;"; //$NON-NLS-1$
            String property = tree ? PROP_COMMON_CHILDREN : mapper ? PROP_COMMON_VIEW_NODE : PROP_COMMON_SEARCH_NODE;
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] returns = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature,
                    String[] exceptions)
                {
                    MethodVisitor original = super.visitMethod(access, name, desc, signature, exceptions);
                    if (!method.equals(name) || !descriptor.equals(desc))
                        return original;
                    return new MethodVisitor(Opcodes.ASM9, original)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                emitGetProperty(this, property, "java/util/function/BiFunction"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", //$NON-NLS-1$
                                    "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitTypeInsn(Opcodes.CHECKCAST, tree ? "[Ljava/lang/Object;" //$NON-NLS-1$
                                    : mapper ? "com/_1c/g5/aef2/standard/viewModels/TreeItemViewModel" //$NON-NLS-1$
                                    : "com/_1c/g5/v8/dt/internal/search/ui/provider/MatchTreeItem"); //$NON-NLS-1$
                                returns[0]++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }, 0);
            System.setProperty(property + ".patch", "returns=" + returns[0]); //$NON-NLS-1$ //$NON-NLS-2$
            return returns[0] > 0 ? writer.toByteArray() : null;
        }

        /** Проверенный пролог без новых локальных переменных; исходные кадры стека сохраняются. */
        private static byte[] transformFoldingStructure(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"calculateProjectionAnnotationModel".equals(name) || !"(Z)V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            emitGetProperty(this, PROP_FOLDING_UPDATE, "java/util/function/BiFunction"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitVarInsn(Opcodes.ILOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Boolean", "valueOf", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Z)Ljava/lang/Boolean;", false); //$NON-NLS-1$
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", //$NON-NLS-1$
                                "apply", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/Boolean", "TRUE", "Ljava/lang/Boolean;"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Object", "equals", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                            Label original = new Label();
                            super.visitJumpInsn(Opcodes.IFEQ, original);
                            super.visitInsn(Opcodes.RETURN);
                            super.visitLabel(original);
                            super.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            touched[0]++;
                        }
                    };
                }
            }, 0);
            System.setProperty(PROP_FOLDING_UPDATE + ".patch", "methods=" + touched[0]); //$NON-NLS-1$ //$NON-NLS-2$
            return touched[0] == 1 ? writer.toByteArray() : null;
        }

        /** Родитель штатных полей — local 4; добавляем поля до pack первой группы (javap EDT 22). */
        private static byte[] transformFoldingPreferences(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] matches = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"createFieldEditors".equals(name) || !"()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        private String pendingProperty;

                        @Override
                        public void visitLdcInsn(Object value)
                        {
                            super.visitLdcInsn(value);
                            if ("tryExceptEnabled".equals(value)) //$NON-NLS-1$
                                pendingProperty = PROP_FOLDING_PREFERENCES;
                            else if ("foldPreprocInitially".equals(value)) //$NON-NLS-1$
                                pendingProperty = PROP_INITIAL_FOLDING_PREFERENCES;
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (pendingProperty != null && opcode == Opcodes.INVOKEVIRTUAL && "addField".equals(name) //$NON-NLS-1$
                                && "(Lorg/eclipse/jface/preference/FieldEditor;)V".equals(descriptor)) //$NON-NLS-1$
                            {
                                emitGetProperty(this, pendingProperty, "java/util/function/BiConsumer"); //$NON-NLS-1$
                                pendingProperty = null;
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitVarInsn(Opcodes.ALOAD, 4);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                matches[0]++;
                            }
                        }
                    };
                }
            }, 0);
            System.setProperty(PROP_FOLDING_PREFERENCES + ".patch", "matches=" + matches[0]); //$NON-NLS-1$ //$NON-NLS-2$
            return matches[0] == 2 ? writer.toByteArray() : null;
        }

        /** Кадры стека для условия начального сворачивания пересчитываются без загрузки EDT-классов. */
        private static byte[] transformFoldingProvider(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES)
            {
                @Override
                protected String getCommonSuperClass(String type1, String type2)
                {
                    return "java/lang/Object"; //$NON-NLS-1$
                }
            };
            boolean[] touched = new boolean[1];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv != null && "computeCommentFolding".equals(name) //$NON-NLS-1$
                        && ("(Lorg/eclipse/xtext/ui/editor/model/IXtextDocument;"
                            + "Lorg/eclipse/xtext/ui/editor/folding/IFoldingRegionAcceptor;)V").equals(descriptor)) //$NON-NLS-1$
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                emitGetProperty(this, PROP_LITERAL_FOLDING, "java/util/function/BiConsumer"); //$NON-NLS-1$
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitVarInsn(Opcodes.ALOAD, 2);
                                visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                                touched[0] = true;
                            }
                        };
                    if (mv == null || !"isInitiallyCollapsed".equals(name) //$NON-NLS-1$
                        || !INITIALLY_COLLAPSED_DESC.equals(descriptor))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            emitInitiallyCollapsedPrologue(this);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }

        /**
         * {@code setMatcherString}: стек перед {@code SearchPattern.setPattern} {@code [matcher, pattern]} →
         * {@code [matcher, (String) pattern.apply(pattern)]}. {@code findElement}: стек после
         * {@code ILabelProvider.getText} {@code [text]} → {@code [(String) stockText.apply(text)]}.
         * Вставка применяется, только если найдены оба места; итог — в {@link #PROP_PART_LIST_CONTROL}.
         */
        private static byte[] transformPartListControl(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] matches = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean pattern = "setMatcherString".equals(name); //$NON-NLS-1$
                    if (mv == null || !pattern && !"findElement".equals(name)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String mname, String mdesc,
                            boolean isInterface)
                        {
                            if (pattern && opcode == Opcodes.INVOKEVIRTUAL && "setPattern".equals(mname) //$NON-NLS-1$
                                && "(Ljava/lang/String;)V".equals(mdesc) && owner.endsWith("/SearchPattern")) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                emitFilter(this, PROP_PART_LIST_PATTERN, "java/lang/String"); //$NON-NLS-1$
                                matches[0]++;
                            }
                            super.visitMethodInsn(opcode, owner, mname, mdesc, isInterface);
                            if (!pattern && opcode == Opcodes.INVOKEINTERFACE && "getText".equals(mname) //$NON-NLS-1$
                                && "org/eclipse/jface/viewers/ILabelProvider".equals(owner)) //$NON-NLS-1$
                            {
                                emitFilter(this, PROP_PART_LIST_STOCK_TEXT, "java/lang/String"); //$NON-NLS-1$
                                matches[1]++;
                            }
                        }
                    };
                }
            }, 0);
            boolean ok = matches[0] == 1 && matches[1] == 1;
            System.setProperty(PROP_PART_LIST_CONTROL, (ok ? "woven " : "skipped ") //$NON-NLS-1$ //$NON-NLS-2$
                + matches[0] + "/" + matches[1]); //$NON-NLS-1$
            return ok ? writer.toByteArray() : null;
        }

        /**
         * {@code setItemSize(GC)}: к каждому значению {@code showChevron} и видимости панели кнопки
         * добавляется {@code | (getData(MARK) != null)}. Когда вкладки не помещаются, SWT вычитает
         * ширину кнопки из области вкладок; у помеченной папки кнопка уже видима и учтена в
         * {@code getRightItemEdge}, поэтому вычитаемое умножается на {@code 1 - помечена}.
         * Вставки без ветвлений и новых локальных переменных — кадры стека остаются исходными.
         *
         * <p>Вставка применяется, только если найдены все места байткода, на которые она рассчитана
         * (три присваивания, три вызова видимости, одно вычитание ширины); иначе класс остаётся
         * штатным. Итог — в {@link #PROP_TAB_FOLDER_CHEVRON}.
         */
        private static byte[] transformTabFolder(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] matches = new int[3];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"setItemSize".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/swt/graphics/GC;)Z".equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private boolean chevronSize;

                        /** Стек {@code []} → {@code [помечена ? 1 : 0]}. */
                        private void marked()
                        {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitLdcInsn(TAB_FOLDER_MARK);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TAB_FOLDER_INTERNAL, "getData", //$NON-NLS-1$
                                "(Ljava/lang/String;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "nonNull", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String fname, String fdesc)
                        {
                            if (opcode == Opcodes.PUTFIELD && TAB_FOLDER_INTERNAL.equals(owner)
                                && "showChevron".equals(fname) && "Z".equals(fdesc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                marked();
                                super.visitInsn(Opcodes.IOR);
                                matches[0]++;
                            }
                            super.visitFieldInsn(opcode, owner, fname, fdesc);
                            if (chevronSize && opcode == Opcodes.GETFIELD
                                && "org/eclipse/swt/graphics/Point".equals(owner) //$NON-NLS-1$
                                && "x".equals(fname) && "I".equals(fdesc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitInsn(Opcodes.ICONST_1);
                                marked();
                                super.visitInsn(Opcodes.ISUB);
                                super.visitInsn(Opcodes.IMUL);
                                chevronSize = false;
                                matches[2]++;
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String mname, String mdesc,
                            boolean isInterface)
                        {
                            if ("org/eclipse/swt/widgets/ToolBar".equals(owner)) //$NON-NLS-1$
                            {
                                if ("setVisible".equals(mname) && "(Z)V".equals(mdesc)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    marked();
                                    super.visitInsn(Opcodes.IOR);
                                    matches[1]++;
                                }
                                if ("computeSize".equals(mname) //$NON-NLS-1$
                                    && "(II)Lorg/eclipse/swt/graphics/Point;".equals(mdesc)) //$NON-NLS-1$
                                    chevronSize = true;
                            }
                            super.visitMethodInsn(opcode, owner, mname, mdesc, isInterface);
                        }
                    };
                }
            }, 0);
            boolean ok = matches[0] == 3 && matches[1] == 3 && matches[2] == 1;
            System.setProperty(PROP_TAB_FOLDER_CHEVRON, (ok ? "woven " : "skipped ") //$NON-NLS-1$ //$NON-NLS-2$
                + matches[0] + "/" + matches[1] + "/" + matches[2]); //$NON-NLS-1$ //$NON-NLS-2$
            return ok ? writer.toByteArray() : null;
        }

        /**
         * {@code f = System.getProperties().get(PROP); if (f instanceof Function
         * && Boolean.TRUE.equals(f.apply(element))) return true;}; локальная 1 — {@code element}.
         */
        private static void emitInitiallyCollapsedPrologue(MethodVisitor mv)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(PROP_INITIALLY_COLLAPSED);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            org.objectweb.asm.Label notFunction = new org.objectweb.asm.Label();
            org.objectweb.asm.Label rest = new org.objectweb.asm.Label();
            mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitJumpInsn(Opcodes.IFEQ, notFunction);
            mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitFieldInsn(Opcodes.GETSTATIC, "java/lang/Boolean", "TRUE", "Ljava/lang/Boolean;"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            mv.visitInsn(Opcodes.SWAP);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Boolean", "equals", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Z", false); //$NON-NLS-1$
            mv.visitJumpInsn(Opcodes.IFEQ, rest);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitLabel(notFunction);
            mv.visitInsn(Opcodes.POP);
            mv.visitLabel(rest);
        }

        /** {@code ((Consumer) System.getProperties().get(PROP)).accept(stream)}; локальная 1 — поток. */
        private static void emitBeforeCreateParser(MethodVisitor mv)
        {
            emitGetProperty(mv, PROP_BEFORE_CREATE_PARSER, "java/util/function/Consumer"); //$NON-NLS-1$
            mv.visitVarInsn(Opcodes.ALOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
        }

        /** Параметры 2 и 3 — старое дерево и замена, локальная 8 — oldCompositeNode. */
        private static void emitChunkResultFilter(MethodVisitor mv)
        {
            emitGetProperty(mv, PROP_AFTER_CHUNK_PARSE, "java/util/function/BiFunction"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.SWAP);
            mv.visitInsn(Opcodes.ICONST_3);
            mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_0);
            mv.visitVarInsn(Opcodes.ALOAD, 2);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_1);
            mv.visitVarInsn(Opcodes.ALOAD, 3);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitInsn(Opcodes.ICONST_2);
            mv.visitVarInsn(Opcodes.ALOAD, 8);
            mv.visitInsn(Opcodes.AASTORE);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, IPARSE_RESULT);
        }

        /** Временная диагностика: только наблюдение, без чтения модели через readOnly. */
        private static byte[] transformValidationTrace(byte[] bytes, boolean bsl)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] touched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean trace = "checkAndUpdateAnnotations".equals(name) && "()V".equals(descriptor) //$NON-NLS-1$ //$NON-NLS-2$
                        || "notifyModelListeners".equals(name) && descriptor.equals( //$NON-NLS-1$
                            "(Lorg/eclipse/xtext/resource/XtextResource;)V") //$NON-NLS-1$
                        || "fireDocumentChanged".equals(name) && descriptor.equals( //$NON-NLS-1$
                            "(Lorg/eclipse/jface/text/DocumentEvent;)V"); //$NON-NLS-1$
                    if (mv == null || !trace)
                        return mv;
                    touched[0]++;
                    String phaseName = (bsl ? "bsl." : "") + name; //$NON-NLS-1$ //$NON-NLS-2$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            emitTrace(phaseName + ".enter"); //$NON-NLS-1$
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ATHROW)
                                emitThrown();
                            if (opcode == Opcodes.RETURN || opcode == Opcodes.ATHROW)
                                emitTrace(phaseName + (opcode == Opcodes.RETURN ? ".exit" : ".throw")); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitInsn(opcode);
                        }

                        /**
                         * Стек {@code [throwable]} → {@code [throwable]}: дубликат уходит приёмнику
                         * исключения (основной бандл пишет его текст), сам throwable остаётся для
                         * штатного ATHROW и последующего трейса. Вставка без ветвлений — кадры
                         * стека остаются исходными.
                         */
                        private void emitThrown()
                        {
                            super.visitInsn(Opcodes.DUP);
                            emitGetProperty(this, PROP_VALIDATION_ERROR, "java/util/function/Consumer"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", //$NON-NLS-1$
                                "accept", "(Ljava/lang/Object;)V", true); //$NON-NLS-1$ //$NON-NLS-2$
                        }

                        private void emitTrace(String phase)
                        {
                            emitGetProperty(this, PROP_VALIDATION_TRACE, "java/util/function/BiConsumer"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitLdcInsn(phase);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiConsumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", true); //$NON-NLS-1$
                        }
                    };
                }
            }, 0);
            int expected = bsl ? 1 : 3;
            boolean complete = touched[0] == expected;
            System.setProperty(PROP_VALIDATION_TRACE + (bsl ? ".bsl.patch" : ".patch"), //$NON-NLS-1$ //$NON-NLS-2$
                (complete ? "woven" : "missing") + " methods=" + touched[0] + " expected=" + expected); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            return complete ? writer.toByteArray() : null;
        }

        /**
         * {@link #DOC_LOCKER}: ветвление и обработчик исключений — кадры пересчитываются
         * ({@code COMPUTE_FRAMES}, общий предок — {@code Object}, классы EDT не загружаются), как в
         * {@link #transformFoldingProvider}. Функции ставит {@link #install} до хука, поэтому
         * вплетённый код зовёт их без проверок.
         */
        /** #1042: убираем перекрытые живыми отметки хаба до публикации пакета в модели редактора. */
        private static byte[] transformQueryAnnotations(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            String owner = reader.getClassName();
            int[] touched = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"updateAnnotations".equals(name) //$NON-NLS-1$
                        || !"(Lorg/eclipse/core/runtime/IProgressMonitor;Ljava/util/List;Ljava/util/Map;)V" //$NON-NLS-1$
                            .equals(descriptor))
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            emitGetProperty(this, PROP_QUERY_ANNOTATIONS, "java/util/function/BiFunction"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETFIELD, owner, "annotationModel", //$NON-NLS-1$
                                "Lorg/eclipse/jface/text/source/IAnnotationModel;"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 3);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiFunction", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/Map"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ASTORE, 3);
                            touched[0]++;
                        }
                    };
                }
            }, 0);
            System.setProperty(PROP_QUERY_ANNOTATIONS + ".patch", "methods=" + touched[0]); //$NON-NLS-1$ //$NON-NLS-2$
            return touched[0] == 1 ? writer.toByteArray() : null;
        }

        /** BSL проверяет активность и stamp сам; только тяжёлый вызов родителя переносится в Job. */
        private static byte[] transformModelHighlighting(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            String owner = reader.getClassName();
            String parent = "org/eclipse/xtext/ui/editor/syntaxcoloring/HighlightingReconciler"; //$NON-NLS-1$
            String desc = "(Lorg/eclipse/xtext/resource/XtextResource;Lorg/eclipse/xtext/util/CancelIndicator;)V"; //$NON-NLS-1$
            String helper = "comfort$modelChanged"; //$NON-NLS-1$
            int[] calls = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"modelChanged".equals(name) || !desc.equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String target, String method, String signature,
                            boolean itf)
                        {
                            if (opcode == Opcodes.INVOKESPECIAL && parent.equals(target)
                                && "modelChanged".equals(method) && desc.equals(signature)) //$NON-NLS-1$
                            {
                                calls[0]++;
                                super.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, helper, desc, false);
                            }
                            else
                                super.visitMethodInsn(opcode, target, method, signature, itf);
                        }
                    };
                }

                @Override
                public void visitEnd()
                {
                    MethodVisitor mv = super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC,
                        helper, desc, null, null);
                    mv.visitCode();
                    emitGetProperty(mv, PROP_MODEL_HIGHLIGHTING, "java/util/function/BiPredicate"); //$NON-NLS-1$
                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                    mv.visitVarInsn(Opcodes.ALOAD, 1);
                    mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                        "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                    Label original = new Label();
                    mv.visitJumpInsn(Opcodes.IFEQ, original);
                    mv.visitInsn(Opcodes.RETURN);
                    mv.visitLabel(original);
                    mv.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                    mv.visitVarInsn(Opcodes.ALOAD, 0);
                    mv.visitVarInsn(Opcodes.ALOAD, 1);
                    mv.visitVarInsn(Opcodes.ALOAD, 2);
                    mv.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "modelChanged", desc, false); //$NON-NLS-1$
                    mv.visitInsn(Opcodes.RETURN);
                    mv.visitMaxs(0, 0);
                    mv.visitEnd();
                    super.visitEnd();
                }
            }, 0);
            System.setProperty(PROP_MODEL_HIGHLIGHTING + ".patch", "calls=" + calls[0]); //$NON-NLS-1$ //$NON-NLS-2$
            return calls[0] == 1 ? writer.toByteArray() : null;
        }

        /**
         * BSL UI: modify вызывает checkAndUpdateAnnotations и на штатном выходе, и в finally.
         * Для Handly T2M внутри собственной проверки это отменяет саму проверку и ставит её снова.
         * Дополняем обе штатные защиты instanceof только для текущего validationJob документа.
         * Внешние задания и синхронизация при редактировании по-прежнему запрашивают проверку.
         */
        private static byte[] transformValidationReentry(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            // Та же проверка типа управляет уведомлениями модели. На первом проходе
            // выбираем только защиты непосредственно перед checkAndUpdateAnnotations.
            java.util.Set<Integer> validationGuards = new java.util.HashSet<>();
            reader.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    if (!"modify".equals(name) || !READ_FOR_ASSIST_DESC.equals(descriptor)) //$NON-NLS-1$
                        return null;
                    return new MethodVisitor(Opcodes.ASM9)
                    {
                        private int guardOrdinal;

                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            if (opcode == Opcodes.INSTANCEOF
                                && "org/eclipse/xtext/ui/editor/model/edit/ReconcilingUnitOfWork".equals(type)) //$NON-NLS-1$
                                guardOrdinal++;
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && BSL_XTEXT_DOCUMENT.replace('.', '/').equals(owner)
                                && "checkAndUpdateAnnotations".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                validationGuards.add(guardOrdinal);
                        }
                    };
                }
            }, 0);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] guards = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null || !"modify".equals(name) || !READ_FOR_ASSIST_DESC.equals(descriptor)) //$NON-NLS-1$
                        return mv;
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        private int guardOrdinal;

                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            super.visitTypeInsn(opcode, type);
                            if (opcode != Opcodes.INSTANCEOF
                                || !"org/eclipse/xtext/ui/editor/model/edit/ReconcilingUnitOfWork".equals(type)) //$NON-NLS-1$
                                return;
                            if (!validationGuards.contains(++guardOrdinal))
                                return;
                            guards[0]++;
                            // original || (Handly T2M && currentJob != null && currentJob == validationJob).
                            // Вставка без ветвлений сохраняет исходные кадры и высоту стека на выходе.
                            emitGetProperty(mv, PROP_VALIDATION_REENTRY, "java/util/function/BiPredicate"); //$NON-NLS-1$
                            mv.visitVarInsn(Opcodes.ALOAD, 1);
                            emitCurrentJob();
                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            emitCurrentJob();
                            mv.visitVarInsn(Opcodes.ALOAD, 0);
                            mv.visitFieldInsn(Opcodes.GETFIELD, DOC_LOCKER.replace('.', '/'), "this$0", //$NON-NLS-1$
                                "Lcom/_1c/g5/v8/dt/bsl/ui/editor/BslXtextDocument;"); //$NON-NLS-1$
                            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BSL_XTEXT_DOCUMENT.replace('.', '/'),
                                "getValidationJob", "()Lorg/eclipse/core/runtime/jobs/Job;", false); //$NON-NLS-1$ //$NON-NLS-2$
                            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "equals", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                            mv.visitInsn(Opcodes.IAND);
                            mv.visitInsn(Opcodes.IOR);
                        }

                        private void emitCurrentJob()
                        {
                            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "org/eclipse/core/runtime/jobs/Job", "getJobManager", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Lorg/eclipse/core/runtime/jobs/IJobManager;", false); //$NON-NLS-1$
                            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "org/eclipse/core/runtime/jobs/IJobManager", //$NON-NLS-1$
                                "currentJob", "()Lorg/eclipse/core/runtime/jobs/Job;", true); //$NON-NLS-1$ //$NON-NLS-2$
                        }
                    };
                }
            }, 0);
            boolean complete = guards[0] == 2 && !validationGuards.contains(0);
            System.setProperty(PROP_VALIDATION_REENTRY + ".patch", //$NON-NLS-1$
                (complete ? "woven" : "missing") + " guards=" + guards[0] + " expected=2"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            return complete ? writer.toByteArray() : null;
        }

        private static byte[] transformDocLocker(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES)
            {
                @Override
                protected String getCommonSuperClass(String type1, String type2)
                {
                    return "java/lang/Object"; //$NON-NLS-1$
                }
            };
            int[] touched = new int[3];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (mv == null)
                        return null;
                    if ("waitUpdatingDataModel".equals(name) && WAIT_UPDATING_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        touched[0]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                // if (skip.getAsBoolean()) return;
                                emitGetProperty(this, PROP_SKIP_WAIT, "java/util/function/BooleanSupplier"); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BooleanSupplier", //$NON-NLS-1$
                                    "getAsBoolean", "()Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                                Label original = new Label();
                                super.visitJumpInsn(Opcodes.IFEQ, original);
                                super.visitInsn(Opcodes.RETURN);
                                super.visitLabel(original);
                            }
                        };
                    }
                    if ("waitLocalDerivedDataCompute".equals(name) //$NON-NLS-1$
                        && "(Lcom/_1c/g5/v8/dt/bsl/resource/BslResource;)V".equals(descriptor)) //$NON-NLS-1$
                    {
                        touched[2]++;
                        return new MethodVisitor(Opcodes.ASM9, mv)
                        {
                            @Override
                            public void visitCode()
                            {
                                super.visitCode();
                                emitGetProperty(this, PROP_SKIP_LOCAL_DERIVED_WAIT, "java/util/function/Predicate"); //$NON-NLS-1$
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", //$NON-NLS-1$
                                    "test", "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                                Label original = new Label();
                                super.visitJumpInsn(Opcodes.IFEQ, original);
                                super.visitInsn(Opcodes.RETURN);
                                super.visitLabel(original);
                            }
                        };
                    }
                    if ("readOnlyForContentAssist".equals(name) && READ_FOR_ASSIST_DESC.equals(descriptor)) //$NON-NLS-1$
                    {
                        touched[1]++;
                        return new AssistReadVisitor(mv);
                    }
                    return mv;
                }
            }, ClassReader.EXPAND_FRAMES);
            boolean woven = touched[0] == 1 && touched[1] == 1 && touched[2] == 1;
            System.setProperty(PROP_DOC_LOCKER_PATCH, (woven ? "woven" : "skipped") //$NON-NLS-1$ //$NON-NLS-2$
                + " wait=" + touched[0] + " read=" + touched[1] + " localWait=" + touched[2]); //$NON-NLS-1$ //$NON-NLS-2$
            return woven ? writer.toByteArray() : null;
        }

        /**
         * Тело {@code readOnlyForContentAssist}:
         * <pre>
         * MONITORENTER begin(this); locked();
         * try { тело } — перед каждым ARETURN и в обработчике любого исключения: MONITOREXIT end();
         * </pre>
         * Обработчик — последняя запись таблицы исключений, внутренние обработчики он не заслоняет.
         * Новых методов и локальных переменных нет; объект монитора хранит {@link AssistReadLock}.
         */
        private static final class AssistReadVisitor extends MethodVisitor
        {
            private final Label start = new Label();
            private final Label end = new Label();
            private final Label handler = new Label();

            AssistReadVisitor(MethodVisitor mv)
            {
                super(Opcodes.ASM9, mv);
            }

            @Override
            public void visitCode()
            {
                super.visitCode();
                emitGetProperty(mv, PROP_ASSIST_READ_BEGIN, "java/util/function/Function"); //$NON-NLS-1$
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                    "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
                mv.visitInsn(Opcodes.MONITORENTER);
                // Защищённый участок — сразу за входом в монитор: выход парный при любом исключении.
                mv.visitLabel(start);
                emitGetProperty(mv, PROP_ASSIST_READ_LOCKED, "java/lang/Runnable"); //$NON-NLS-1$
                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/lang/Runnable", "run", "()V", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }

            @Override
            public void visitInsn(int opcode)
            {
                if (opcode == Opcodes.ARETURN)
                    emitExit();
                super.visitInsn(opcode);
            }

            @Override
            public void visitMaxs(int maxStack, int maxLocals)
            {
                mv.visitLabel(end);
                mv.visitTryCatchBlock(start, end, handler, null);
                mv.visitLabel(handler);
                emitExit();
                mv.visitInsn(Opcodes.ATHROW);
                super.visitMaxs(maxStack, maxLocals);
            }

            /** {@code MONITOREXIT end()}; стек не меняет. */
            private void emitExit()
            {
                emitGetProperty(mv, PROP_ASSIST_READ_END, "java/util/function/Supplier"); //$NON-NLS-1$
                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get", //$NON-NLS-1$ //$NON-NLS-2$
                    "()Ljava/lang/Object;", true); //$NON-NLS-1$
                mv.visitInsn(Opcodes.MONITOREXIT);
            }
        }

        /**
         * Монитор ресурса и блокировка чтения документа на время вплетённого
         * {@code readOnlyForContentAssist}: тот же порядок, что у штатного {@code internalReadOnly}
         * ({@code XtextDocument.getResourceLock()}, затем {@code acquireReadLock}), но без
         * {@code updateContentBeforeRead}, то есть без запуска разбора. Все, кто меняет модель, идут
         * через {@code modify} (монитор, затем запись) и ждут; вложенные {@code readOnly} внутри
         * расчёта входят повторно и разбор не запускают ({@code getReadHoldCount() > 1}).
         *
         * <p>Только рефлексия по именам: типы Xtext не загружаются. Методы не бросают и не возвращают
         * {@code null} — иначе упадёт метод EDT; без нужного метода монитор — сам блокировщик.
         */
        private static final class AssistReadLock
        {
            private static final class Entry
            {
                final Object locker;
                final Object monitor;
                final long startNs = System.nanoTime();
                final Thread thread = Thread.currentThread();
                volatile String phase = "monitor"; //$NON-NLS-1$
                volatile long phaseNs = startNs;
                java.util.concurrent.ScheduledFuture<?> probe;
                boolean readLocked;

                Entry(Object locker, Object monitor)
                {
                    this.locker = locker;
                    this.monitor = monitor;
                }
            }

            private static final ThreadLocal<java.util.ArrayDeque<Entry>> STACK =
                ThreadLocal.withInitial(java.util.ArrayDeque::new);
            private static final java.util.Map<Class<?>,
                java.util.Map<String, java.util.Optional<java.lang.reflect.Method>>> METHODS =
                    new java.util.concurrent.ConcurrentHashMap<>();
            // #region agent log
            private static final java.util.concurrent.ScheduledThreadPoolExecutor LOCK_PROBES = createLockProbes();

            private static java.util.concurrent.ScheduledThreadPoolExecutor createLockProbes()
            {
                java.util.concurrent.ScheduledThreadPoolExecutor executor =
                    new java.util.concurrent.ScheduledThreadPoolExecutor(1, action -> {
                        Thread thread = new Thread(action, "Comfort: assist lock diagnostics"); //$NON-NLS-1$
                        thread.setDaemon(true);
                        return thread;
                    });
                executor.setRemoveOnCancelPolicy(true);
                return executor;
            }

            private static void logLockStage(Entry entry, String event, long elapsedNs)
            {
                observe("lockDiag." + event + " request=" + entry.thread.getId() + ":" + entry.startNs //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    + " requester=" + entry.thread.getName() + " phase=" + entry.phase //$NON-NLS-1$ //$NON-NLS-2$
                    + " monitor=" + entry.monitor.getClass().getName() + "@" //$NON-NLS-1$ //$NON-NLS-2$
                    + Integer.toHexString(System.identityHashCode(entry.monitor))
                    + " elapsedNs=" + elapsedNs, elapsedNs / 1_000_000L); //$NON-NLS-1$
            }

            /** Снимок во время ожидания: ожидающий поток, владельцы и работающие с моделью потоки. */
            private static void probeLock(Entry entry)
            {
                String phase = entry.phase;
                if ("acquired".equals(phase) || "done".equals(phase)) //$NON-NLS-1$ //$NON-NLS-2$
                    return;
                long phaseNs = entry.phaseNs;
                try
                {
                    java.lang.management.ThreadMXBean bean = java.lang.management.ManagementFactory.getThreadMXBean();
                    // Владельца ожидаемого монитора JVM сообщает и без дорогого
                    // перечисления всех удерживаемых мониторов/синхронизаторов.
                    java.lang.management.ThreadInfo[] threads = bean.dumpAllThreads(false, false);
                    java.util.Map<Long, java.lang.management.ThreadInfo> byId = new java.util.HashMap<>();
                    for (java.lang.management.ThreadInfo thread : threads)
                        byId.put(thread.getThreadId(), thread);
                    java.util.Set<Long> selected = new java.util.LinkedHashSet<>();
                    long owner = entry.thread.getId();
                    while (owner >= 0 && selected.add(owner))
                    {
                        java.lang.management.ThreadInfo thread = byId.get(owner);
                        owner = thread != null ? thread.getLockOwnerId() : -1;
                    }
                    for (java.lang.management.ThreadInfo thread : threads)
                    {
                        for (java.lang.management.MonitorInfo monitor : thread.getLockedMonitors())
                            if (monitor.getIdentityHashCode() == System.identityHashCode(entry.monitor)
                                && monitor.getClassName().equals(entry.monitor.getClass().getName()))
                                selected.add(thread.getThreadId());
                        for (StackTraceElement frame : thread.getStackTrace())
                        {
                            String name = frame.getClassName();
                            if (name.contains("Validation") || name.contains("Reconciler") //$NON-NLS-1$ //$NON-NLS-2$
                                || name.contains("XtextDocument") || name.contains("DocumentLocker")) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                selected.add(thread.getThreadId());
                                break;
                            }
                        }
                    }
                    StringBuilder text = new StringBuilder("lockDiag.sample request=") //$NON-NLS-1$
                        .append(entry.thread.getId()).append(':').append(entry.startNs)
                        .append(" sampledPhase=").append(phase).append(" currentPhase=").append(entry.phase) //$NON-NLS-1$ //$NON-NLS-2$
                        .append(" phaseWaitNs=").append(System.nanoTime() - phaseNs); //$NON-NLS-1$
                    for (Long id : selected)
                    {
                        java.lang.management.ThreadInfo thread = byId.get(id);
                        if (thread == null)
                            continue;
                        text.append("\nthread=").append(id).append(' ').append(thread.getThreadName()) //$NON-NLS-1$
                            .append(" state=").append(thread.getThreadState()).append(" waitsFor=") //$NON-NLS-1$ //$NON-NLS-2$
                            .append(thread.getLockInfo()).append(" ownerId=").append(thread.getLockOwnerId()) //$NON-NLS-1$
                            .append(" ownerName=").append(thread.getLockOwnerName()); //$NON-NLS-1$
                        for (StackTraceElement frame : thread.getStackTrace())
                            text.append("\n  at ").append(frame); //$NON-NLS-1$
                        for (java.lang.management.MonitorInfo monitor : thread.getLockedMonitors())
                            text.append("\n  holdsMonitor ").append(monitor).append(" at ") //$NON-NLS-1$ //$NON-NLS-2$
                                .append(monitor.getLockedStackFrame());
                        for (java.lang.management.LockInfo lock : thread.getLockedSynchronizers())
                            text.append("\n  holdsSynchronizer ").append(lock); //$NON-NLS-1$
                    }
                    observe(text.toString(), (System.nanoTime() - entry.startNs) / 1_000_000L);
                }
                catch (Throwable t)
                {
                    observe("lockDiag.sampleError " + t, 0); //$NON-NLS-1$
                }
            }
            // #endregion

            private AssistReadLock()
            {
            }

            static Object begin(Object locker)
            {
                Object monitor = locker;
                try
                {
                    java.lang.reflect.Field outer = findField(locker.getClass(), "this$0"); //$NON-NLS-1$
                    Object document = outer != null ? outer.get(locker) : null;
                    Object lock = invoke(document, "getResourceLock"); //$NON-NLS-1$
                    if (lock != null)
                        monitor = lock;
                }
                catch (Throwable t)
                {
                    observe("beginError " + t, 0); //$NON-NLS-1$
                }
                Entry entry = new Entry(locker, monitor);
                STACK.get().push(entry);
                // #region agent log
                logLockStage(entry, "begin", 0); //$NON-NLS-1$
                try
                {
                    entry.probe = LOCK_PROBES.scheduleWithFixedDelay(() -> probeLock(entry),
                        150, 1000, java.util.concurrent.TimeUnit.MILLISECONDS);
                }
                catch (RuntimeException e)
                {
                    observe("lockDiag.scheduleError " + e, 0); //$NON-NLS-1$
                }
                // #endregion
                return monitor;
            }

            static void locked()
            {
                Entry entry = STACK.get().peek();
                if (entry == null)
                    return;
                // #region agent log
                long monitorAcquiredNs = System.nanoTime();
                entry.phaseNs = monitorAcquiredNs;
                entry.phase = "readLock"; //$NON-NLS-1$
                logLockStage(entry, "monitorAcquired", monitorAcquiredNs - entry.startNs); //$NON-NLS-1$
                long readStartedNs = System.nanoTime();
                // #endregion
                try
                {
                    invoke(entry.locker, "acquireReadLock"); //$NON-NLS-1$
                    entry.readLocked = true;
                }
                catch (Throwable t)
                {
                    observe("readLockError " + t, 0); //$NON-NLS-1$
                }
                // #region agent log
                long readAcquiredNs = System.nanoTime();
                entry.phase = "acquired"; //$NON-NLS-1$
                if (entry.probe != null)
                    entry.probe.cancel(false);
                logLockStage(entry, "readAcquired readLocked=" + entry.readLocked, readAcquiredNs - readStartedNs); //$NON-NLS-1$
                // #endregion
                long waitMs = (System.nanoTime() - entry.startNs) / 1_000_000L;
                observe("readLock readLocked=" + entry.readLocked + " depth=" + STACK.get().size(), waitMs); //$NON-NLS-1$ //$NON-NLS-2$
            }

            static Object end()
            {
                java.util.ArrayDeque<Entry> stack = STACK.get();
                Entry entry = stack.poll();
                if (stack.isEmpty())
                    STACK.remove();
                if (entry == null)
                    return new Object(); // не бывает: вход и выход парные; MONITOREXIT бросит IllegalMonitorState
                // #region agent log
                entry.phase = "done"; //$NON-NLS-1$
                if (entry.probe != null)
                    entry.probe.cancel(false);
                logLockStage(entry, "end", System.nanoTime() - entry.startNs); //$NON-NLS-1$
                // #endregion
                if (entry.readLocked)
                {
                    try
                    {
                        invoke(entry.locker, "releaseReadLock"); //$NON-NLS-1$
                    }
                    catch (Throwable t)
                    {
                        observe("releaseError " + t, 0); //$NON-NLS-1$
                    }
                }
                return entry.monitor;
            }

            /**
             * doResolveCrossReferences берёт resource.getLock() до localResolveCrossReference.
             * Наш читатель уже держит этот монитор: Thread.sleep его не отпускает, поэтому
             * локальное разрешение не продвинется за штатный секундный таймаут.
             */
            static boolean skipLocalDerivedWait(Object resource)
            {
                boolean skip = false;
                try
                {
                    Object monitor = invoke(resource, "getLock"); //$NON-NLS-1$
                    skip = depth() > 0 && monitor != null && Thread.holdsLock(monitor);
                }
                catch (Exception error)
                {
                    observe("localDerivedWait.error " + error, 0); //$NON-NLS-1$
                }
                observe("localDerivedWait skip=" + skip, 0); //$NON-NLS-1$
                return skip;
            }

            static int depth()
            {
                java.util.ArrayDeque<Entry> stack = STACK.get();
                int depth = stack.size();
                if (depth == 0)
                    STACK.remove();
                return depth;
            }

            @SuppressWarnings("unchecked")
            private static void observe(String event, long ms)
            {
                try
                {
                    Object observer = System.getProperties().get(PROP_ASSIST_READ_OBSERVER);
                    if (observer instanceof java.util.function.BiConsumer<?, ?> consumer)
                        ((java.util.function.BiConsumer<String, Long>) consumer).accept(event, Long.valueOf(ms));
                }
                catch (Throwable ignored)
                {
                }
            }

            /** Метод без параметров в классе объекта или его предке, в том числе закрытый. */
            private static Object invoke(Object target, String name) throws Exception
            {
                if (target == null)
                    return null;
                Class<?> type = target.getClass();
                java.util.Optional<java.lang.reflect.Method> method = METHODS
                    .computeIfAbsent(type, key -> new java.util.concurrent.ConcurrentHashMap<>())
                    .computeIfAbsent(name, key -> java.util.Optional.ofNullable(findMethod(type, key)));
                return method.isPresent() ? method.get().invoke(target) : null;
            }

            private static java.lang.reflect.Method findMethod(Class<?> type, String name)
            {
                for (Class<?> c = type; c != null; c = c.getSuperclass())
                {
                    try
                    {
                        java.lang.reflect.Method m = c.getDeclaredMethod(name);
                        m.setAccessible(true);
                        return m;
                    }
                    catch (NoSuchMethodException ignored)
                    {
                    }
                    catch (Throwable t)
                    {
                        return null;
                    }
                }
                return null;
            }

            private static java.lang.reflect.Field findField(Class<?> type, String name)
            {
                for (Class<?> c = type; c != null; c = c.getSuperclass())
                {
                    try
                    {
                        java.lang.reflect.Field f = c.getDeclaredField(name);
                        f.setAccessible(true);
                        return f;
                    }
                    catch (NoSuchFieldException ignored)
                    {
                    }
                    catch (Throwable t)
                    {
                        return null;
                    }
                }
                return null;
            }
        }

        /** Стек {@code [value]} → {@code [(castTo) ((Function) prop).apply(value)]}. */
        private static void emitFilter(MethodVisitor mv, String prop, String castTo)
        {
            emitGetProperty(mv, prop, "java/util/function/Function"); //$NON-NLS-1$
            mv.visitInsn(Opcodes.SWAP);
            mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, castTo);
        }

        private static void emitGetProperty(MethodVisitor mv, String prop, String castTo)
        {
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                "()Ljava/util/Properties;", false); //$NON-NLS-1$
            mv.visitLdcInsn(prop);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
            mv.visitTypeInsn(Opcodes.CHECKCAST, castTo);
        }
    }
    /**
     * check 6.0.100.v202605050943 {@code CheckExecutor}: каждый вызов {@code ICheckSettings.isEnabled()}
     * заменён вызовом функции {@code tormozit.checkReplacement.enabled}, которую задаёт основной бандл
     * (динамическое замещение штатных проверок проверками Комфорта). Вплетение здесь, а не в основном бандле:
     * к его старту {@code CheckExecutor} уже загружен. До старта основного бандла работает функция по умолчанию —
     * штатный {@code isEnabled}. Итог вплетения — в {@code .status}.
     */
    private static final class CheckExecutorEnabledWeaving implements WeavingHook
    {
        private static final String TARGET = "com.e1c.g5.v8.dt.internal.check.CheckExecutor"; //$NON-NLS-1$
        private static final String SETTINGS_TYPE = "com/e1c/g5/v8/dt/check/settings/ICheckSettings"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.checkReplacement.enabled"; //$NON-NLS-1$
        private static volatile java.lang.reflect.Method isEnabledMethod;

        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK,
                (java.util.function.Predicate<Object>) CheckExecutorEnabledWeaving::stockEnabled);
            context.registerService(WeavingHook.class, new CheckExecutorEnabledWeaving(), null);
        }

        /** Штатный {@code isEnabled} без прямой ссылки на тип EDT: ранний бандл его не видит. */
        private static boolean stockEnabled(Object settings)
        {
            try
            {
                java.lang.reflect.Method method = isEnabledMethod;
                if (method == null)
                {
                    method = Class.forName("com.e1c.g5.v8.dt.check.settings.ICheckSettings", false, //$NON-NLS-1$
                        settings.getClass().getClassLoader()).getMethod("isEnabled"); //$NON-NLS-1$
                    isEnabledMethod = method;
                }
                return (Boolean)method.invoke(settings);
            }
            catch (ReflectiveOperationException | RuntimeException failure)
            {
                return true;
            }
        }

        @Override
        public void weave(WovenClass type)
        {
            if (type.getState() != WovenClass.TRANSFORMING || !TARGET.equals(type.getClassName()))
                return;
            try
            {
                int[] calls = { 0 };
                byte[] bytes = rewrite(type.getBytes(), calls);
                if (bytes != null)
                    type.setBytes(bytes);
                else
                    WeavingFailures.unmatched(type, getClass());
                System.setProperty(CALLBACK + ".status", (bytes != null ? "woven" : "skipped") + " calls=" + calls[0]); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(type, getClass(), failure);
                // При несовместимой версии EDT штатные проверки остаются как есть.
                System.setProperty(CALLBACK + ".status", "weave failed: " + failure); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static byte[] rewrite(byte[] bytes, int[] calls)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    return new MethodVisitor(Opcodes.ASM9,
                        super.visitMethod(access, name, descriptor, signature, exceptions))
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method,
                            String methodDescriptor, boolean isInterface)
                        {
                            if (opcode != Opcodes.INVOKEINTERFACE || !SETTINGS_TYPE.equals(owner)
                                || !"isEnabled".equals(method) || !"()Z".equals(methodDescriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitMethodInsn(opcode, owner, method, methodDescriptor, isInterface);
                                return;
                            }
                            // В стеке settings: Predicate.test(settings) вместо settings.isEnabled().
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(CALLBACK);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", //$NON-NLS-1$
                                "test", "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                            calls[0]++;
                        }
                    };
                }
            }, 0);
            return calls[0] > 0 ? writer.toByteArray() : null;
        }
    }

    /** Исправляет преобразование выделения в дереве редактора приложений EDT. */
    private static final class ApplicationEditorTreeWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com.e1c.g5.dt.internal.applications.ui.editor.aef.views.SwtTreeView$SelectionListener"; //$NON-NLS-1$
        private static final String SELECTION_CHANGED = "(Lorg/eclipse/jface/viewers/SelectionChangedEvent;)V"; //$NON-NLS-1$
        private static final String VIEW_MODEL_ARRAY = "[Lcom/_1c/g5/aef2/viewModels/IViewModel;"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING || !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] bytes = rewrite(woven.getBytes());
                if (bytes != null)
                    woven.setBytes(bytes);
                else
                    WeavingFailures.unmatched(woven, getClass());
                logAttempt(woven, bytes != null ? "applied" : "unmatched"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError failure)
            {
                logAttempt(woven, "failed: " + failure); //$NON-NLS-1$
                WeavingFailures.failed(woven, getClass(), failure);
            }
        }

        private static byte[] rewrite(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] casts = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"selectionChanged".equals(name) || !SELECTION_CHANGED.equals(descriptor)) //$NON-NLS-1$
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            if (opcode == Opcodes.CHECKCAST && VIEW_MODEL_ARRAY.equals(type))
                            {
                                // IStructuredSelection.toArray() возвращает Object[].
                                // Копируем элементы в массив IViewModel[] перед штатным приведением.
                                super.visitInsn(Opcodes.DUP);
                                super.visitInsn(Opcodes.ARRAYLENGTH);
                                super.visitLdcInsn(Type.getType(VIEW_MODEL_ARRAY));
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Arrays", "copyOf", //$NON-NLS-1$ //$NON-NLS-2$
                                    "([Ljava/lang/Object;ILjava/lang/Class;)[Ljava/lang/Object;", false); //$NON-NLS-1$
                                casts[0]++;
                            }
                            super.visitTypeInsn(opcode, type);
                        }
                    };
                }
            }, 0);
            return casts[0] == 1 ? writer.toByteArray() : null;
        }

        // #region agent log
        private static void logAttempt(WovenClass woven, String result)
        {
            try
            {
                var file = diagnosticPath("application-editor-tree/weaving.log"); //$NON-NLS-1$
                java.nio.file.Files.createDirectories(file.getParent());
                var bundle = woven.getBundleWiring().getBundle();
                java.nio.file.Files.writeString(file, java.time.OffsetDateTime.now() + " " //$NON-NLS-1$
                    + bundle.getSymbolicName() + " " + bundle.getVersion() + " " + result + System.lineSeparator(), //$NON-NLS-1$ //$NON-NLS-2$
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            }
            catch (IOException | RuntimeException ignored)
            {
                // Сбой записи временного лога не влияет на загрузку редактора.
            }
        }
        // #endregion agent log
    }

    /** CastOperatorChecker из com._1c.g5.v8.dt.ql 22.1.0.v202605050943: исключение для NULL (#914). */
    private static final class QueryNullCastWeaving implements WeavingHook
    {
        private static final String TARGET =
            "com._1c.g5.v8.dt.internal.ql.typesystem.CastOperatorChecker"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.query.nullCast"; //$NON-NLS-1$
        private static final String CROSS_DESCRIPTOR =
            "(Lcom/_1c/g5/v8/dt/ql/typesystem/TypeDescriptionSource;" //$NON-NLS-1$
            + "Lcom/_1c/g5/v8/dt/ql/typesystem/TypeDescriptionSource;Lorg/eclipse/emf/ecore/EObject;)Z"; //$NON-NLS-1$
        private static final String CHECK_DESCRIPTOR =
            "(Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/dt/ql/typesystem/IExpressionTypeChecker$CheckResult;" //$NON-NLS-1$
            + "Ljava/util/Map;)Lcom/_1c/g5/v8/dt/ql/typesystem/IExpressionTypeChecker$CheckResult;"; //$NON-NLS-1$
        static void install(BundleContext context)
        {
            System.getProperties().putIfAbsent(CALLBACK, (java.util.function.Predicate<Object>) object -> false);
            context.registerService(WeavingHook.class, new QueryNullCastWeaving(), null);
        }

        @Override
        public void weave(WovenClass type)
        {
            if (type.getState() != WovenClass.TRANSFORMING || !TARGET.equals(type.getClassName()))
                return;
            try
            {
                byte[] bytes = rewrite(type.getBytes());
                if (bytes != null)
                    type.setBytes(bytes);
                else
                    WeavingFailures.unmatched(type, getClass());
            }
            catch (RuntimeException | LinkageError failure)
            {
                WeavingFailures.failed(type, getClass(), failure);
                // При несовместимой версии EDT остаётся штатная проверка.
            }
        }
        private static byte[] rewrite(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] calls = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"checkType".equals(name) || !CHECK_DESCRIPTOR.equals(descriptor)) //$NON-NLS-1$
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name,
                            String descriptor, boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                            if (opcode != Opcodes.INVOKEVIRTUAL || !TARGET.replace('.', '/').equals(owner)
                                || !"isCrossCompoundType".equals(name) || !CROSS_DESCRIPTOR.equals(descriptor)) //$NON-NLS-1$
                                return;
                            // В стеке штатный boolean. Добавляем «или операнд — NULL», без новых ветвей.
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", //$NON-NLS-1$
                                "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitLdcInsn(CALLBACK);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", //$NON-NLS-1$
                                "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            super.visitVarInsn(Opcodes.ALOAD, 1);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", //$NON-NLS-1$
                                "test", "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$ //$NON-NLS-2$
                            super.visitInsn(Opcodes.IOR);
                            calls[0]++;
                        }
                    };
                }
            }, 0);
            return calls[0] == 1 ? writer.toByteArray() : null;
        }
    }
}
