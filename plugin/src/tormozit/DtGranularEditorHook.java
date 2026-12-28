package tormozit;

import java.text.MessageFormat;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

import org.eclipse.core.runtime.ICoreRunnable;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.events.DisposeListener;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.forms.editor.FormEditor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.Version;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.dt.core.operations.model.IEditingContext;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.Role;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.ui.editor.input.IDtEditorInput;

/**
 * Редактор объекта метаданных, уже открытый на какой-либо вкладке, при повторном открытии без
 * указания элемента (переход к определению, Ctrl+клик, «Открыть объект метаданных») не должен
 * менять активную вкладку.
 *
 * <p>Повторное открытие приходит в {@code DtGranularEditor.showEditorInput(IDtEditorInput)} с новым
 * входом без свойства и выделения; штатный код выбирает страницу «по умолчанию» и переключает на неё.
 * Метод инструментируется ASM через {@code WeavingHook}: в начале вызывается предикат через
 * {@code System.getProperties} (без зависимости {@code md.ui} → Комфорт); {@code true} — выйти,
 * ничего не меняя. Вход самого редактора ({@code createPages}) и переходы к элементу (есть свойство
 * или выделение) идут штатным путём.
 * <p>В редакторе роли страницей по умолчанию становится «Права»; явное свойство
 * по-прежнему выбирает соответствующую ему страницу штатным способом.
 * При отложенном открытии существующего объекта ожидание модели перенесено в фоновую задачу.
 */
final class DtGranularEditorHook
{
    static final String PROP_KEEP_PAGE = "tormozit.dtGranularEditor.keepPage"; //$NON-NLS-1$
    private static final String TARGET = "com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor"; //$NON-NLS-1$
    private static final String INPUT_INTERNAL = "com/_1c/g5/v8/dt/ui/editor/input/IDtEditorInput"; //$NON-NLS-1$
    private static final String PROXY_INPUT = "com/_1c/g5/v8/dt/ui/editor/input/DtEditorProxyInput"; //$NON-NLS-1$
    private static final String SHOW_DESC = "(L" + INPUT_INTERNAL + ";)V"; //$NON-NLS-1$ //$NON-NLS-2$

    private static final String PROP_QUEUE_INITIALIZATION = "tormozit.dtGranularEditor.queueInitialization"; //$NON-NLS-1$
    private static final String PROP_INITIALIZED_CONTEXT = "tormozit.dtGranularEditor.initializedContext"; //$NON-NLS-1$
    private static final String PROP_BACKGROUND_MODULE = "tormozit.dtGranularEditor.backgroundModule"; //$NON-NLS-1$
    private static final String INIT_LOG = "granular-editor-initialization"; //$NON-NLS-1$
    private static final String EDITING_CONTEXT = "com/_1c/g5/v8/dt/core/operations/model/IEditingContext"; //$NON-NLS-1$
    private static final String PROJECT_API = "com/_1c/g5/v8/dt/core/operations/IProjectOperationApi"; //$NON-NLS-1$
    private static final String OBJECT_TYPE = "Lorg/eclipse/emf/ecore/EObject;"; //$NON-NLS-1$
    private static final String FEATURE_TYPE = "Lorg/eclipse/emf/ecore/EStructuralFeature;"; //$NON-NLS-1$
    private static final String SUBMIT_TAIL = "Lorg/eclipse/core/runtime/IProgressMonitor;Ljava/util/function/Consumer;)V"; //$NON-NLS-1$
    private static final String SUBMIT_CONTEXT_DESC = "(" + OBJECT_TYPE + SUBMIT_TAIL; //$NON-NLS-1$
    private static final String SUBMIT_MODULE_HELPER = "tormozit$submitModuleContext"; //$NON-NLS-1$
    private static final String SUBMIT_MODULE_DESC = "(L" + PROJECT_API + ";" + OBJECT_TYPE //$NON-NLS-1$ //$NON-NLS-2$
        + "Lorg/eclipse/core/runtime/IProgressMonitor;Ljava/util/function/Consumer;L" + INPUT_INTERNAL + ";)V"; //$NON-NLS-1$ //$NON-NLS-2$
    private static final String INITIALIZE_DESC = "(Ljava/lang/String;)V"; //$NON-NLS-1$
    private static final String INIT_HELPER_DESC = "(L" + EDITING_CONTEXT + ";Ljava/lang/String;)V"; //$NON-NLS-1$
    private static final String INIT_HELPER = "tormozit$initializeEditingContext"; //$NON-NLS-1$
    private static final String PROJECT_CONTEXT =
        "com._1c.g5.v8.dt.internal.core.operations.ProjectOperationApi$1$1"; //$NON-NLS-1$
    private static final Version ASYNC_INITIALIZATION_VERSION = Version.valueOf("30.0.1.v202605050943"); //$NON-NLS-1$

    private static final AtomicBoolean weavingHookInstalled = new AtomicBoolean();
    private static final ThreadLocal<IEditingContext> initializedContext = new ThreadLocal<>();

    private DtGranularEditorHook()
    {
    }

    static <T> T openModuleInBackground(Supplier<T> open)
    {
        var properties = System.getProperties();
        Object previous = properties.put(PROP_BACKGROUND_MODULE, Thread.currentThread());
        try
        {
            return open.get();
        }
        finally
        {
            if (previous == null)
                properties.remove(PROP_BACKGROUND_MODULE);
            else
                properties.put(PROP_BACKGROUND_MODULE, previous);
        }
    }

    static boolean isModuleOpeningInBackground()
    {
        return System.getProperties().get(PROP_BACKGROUND_MODULE) == Thread.currentThread();
    }

    /** Регистрация {@link WeavingHook}; как можно раньше из {@code Activator.start}. */
    static void installWeavingHook()
    {
        if (!weavingHookInstalled.compareAndSet(false, true))
            return;
        System.getProperties().put(PROP_KEEP_PAGE, (BiPredicate<Object, Object>) DtGranularEditorHook::shouldKeepPage);
        System.getProperties().put(PROP_QUEUE_INITIALIZATION,
            (BiPredicate<Object[], Runnable>) DtGranularEditorHook::queueInitialization);
        System.getProperties().put(PROP_INITIALIZED_CONTEXT, initializedContext);
        Bundle bundle = FrameworkUtil.getBundle(DtGranularEditorHook.class);
        BundleContext context = bundle != null ? bundle.getBundleContext() : null;
        if (context != null)
            context.registerService(WeavingHook.class, new EditorWeavingHook(), null);
    }

    /** Вызов из инструментированного {@code showEditorInput}: {@code true} — страницу не трогать. */
    static boolean shouldKeepPage(Object editorObj, Object inputObj)
    {
        configureRoleDefaultPage(editorObj);
        if (!(editorObj instanceof FormEditor editor) || !(inputObj instanceof IDtEditorInput<?> input))
            return false;
        Object current = editor.getEditorInput();
        if (current == null || current == input)
            return false;
        if (editor.getActivePage() < 0 || !isNoSpecificFeature(input))
            return false;
        ISelection selection = input.getSelection();
        if (selection == null || selection.isEmpty())
            return true;
        // Переход к самому объекту передаёт выделением сам объект — это не элемент внутри редактора.
        if (!(selection instanceof IStructuredSelection structured))
            return false;
        Object model = input.getModel();
        for (Object element : structured.toList())
        {
            if (!sameObject(element, model))
                return false;
        }
        return true;
    }

    /** defaultPage читается при каждом showEditorInput; поле проверено в md.ui 30.0.1.v202605050943. */
    private static void configureRoleDefaultPage(Object editorObj)
    {
        if (!(editorObj instanceof DtGranularEditor<?> editor) || !(editor.getModel() instanceof Role))
            return;
        try
        {
            var page = editor.findPage("com._1c.g5.v8.dt.rights.ui.editors.page.rights");
            if (page != null)
                Global.setFieldForce(editor, "defaultPage", page);
        }
        catch (RuntimeException | LinkageError ignored)
        {
        }
    }

    /**
     * Свойства нет, либо это собственное свойство {@code form} формы: переход к форме приходит с ним
     * и выделением в виде самой формы (иначе открыть форму «как объект» нельзя).
     */
    private static boolean isNoSpecificFeature(IDtEditorInput<?> input)
    {
        EStructuralFeature feature = input.getFeature();
        return feature == null
            || input.getModel() instanceof BasicForm && "form".equals(feature.getName()); //$NON-NLS-1$
    }

    /** {@code getModel()} отдаёт новый экземпляр при каждом вызове — сравниваем по URI объекта. */
    private static boolean sameObject(Object a, Object b)
    {
        if (a == b)
            return true;
        if (!(a instanceof EObject ea) || !(b instanceof EObject eb))
            return false;
        URI ua = EcoreUtil.getURI(ea);
        return ua != null && ua.equals(EcoreUtil.getURI(eb));
    }

    // lambda$5 запускается в SWT после штатного submitContextCreation. Страница загрузки остаётся открытой
    // до завершения AFTER_SYNC_DD, а штатное продолжение получает уже инициализированный контекст.
    private static boolean queueInitialization(Object[] arguments, Runnable continuation)
    {
        DtGranularEditor<?> editor = (DtGranularEditor<?>)arguments[0];
        IEditingContext context = editor.getApiEditingContext();
        if (context != null && initializedContext.get() == context)
            return false;
        Composite container = (Composite)arguments[1];
        var input = editor.getEditorInput();
        Global.tempLog(INIT_LOG, "queue context=" + (context == null ? null : context.getClass().getName()) //$NON-NLS-1$
            + " input=" + (input == null ? null : input.getName()) + " hasContainer=" + (container != null)); //$NON-NLS-1$ //$NON-NLS-2$
        if (container != null && container.isDisposed())
            return true;
        if (container == null || context == null || !PROJECT_CONTEXT.equals(context.getClass().getName())
            || input == null || !input.exists() || editor.getSite().getWorkbenchWindow() == null)
            return false;
        Object api = Global.getField(context, "api"); //$NON-NLS-1$
        Object registry = Global.getField(api, "editingContexts"); //$NON-NLS-1$
        Object key = Global.getField(context, "val$key"); //$NON-NLS-1$
        Object delegate = Global.getField(context, "modelEditingContext"); //$NON-NLS-1$
        boolean canDispose = registry instanceof Map<?, ?> && delegate instanceof IEditingContext;
        if (!canDispose)
        {
            Global.tempLog(INIT_LOG, "background context unavailable input=" + input.getName()); //$NON-NLS-1$
            return false;
        }
        String owner = MessageFormat.format("EditingContext for editor: {0} with input {1}", arguments[2], //$NON-NLS-1$
            input.getName());
        Runnable dispose = () -> disposeAbandonedContext((Map<?, ?>)registry, key, context, (IEditingContext)delegate);
        new EditorInitialization(editor, container, context, input, owner, continuation, dispose).schedule();
        return true;
    }

    private static void disposeAbandonedContext(Map<?, ?> registry, Object key, IEditingContext oldContext,
        IEditingContext delegate)
    {
        try
        {
            if (!delegate.isDisposed())
                delegate.dispose();
        }
        finally
        {
            // Штатный ProjectOperationApi$1$1.dispose удаляет запись только по ключу.
            // При повторном открытии за этим ключом уже может быть контекст нового редактора.
        }
    }

    private static final class EditorInitialization
    {
        private final DtGranularEditor<?> editor;
        private final Composite container;
        private final IEditingContext context;
        private final IDtEditorInput<?> input;
        private final String owner;
        private final Runnable continuation;
        private final Runnable dispose;
        private final CompletableFuture<Void> backgroundDone = new CompletableFuture<>();
        private final AtomicBoolean abandoned = new AtomicBoolean();
        private final DisposeListener onClose = event -> abandon();

        EditorInitialization(DtGranularEditor<?> editor, Composite container, IEditingContext context,
            IDtEditorInput<?> input, String owner, Runnable continuation, Runnable dispose)
        {
            this.editor = editor;
            this.container = container;
            this.context = context;
            this.input = input;
            this.owner = owner;
            this.continuation = continuation;
            this.dispose = dispose;
        }

        void schedule()
        {
            Display display = container.getDisplay();
            container.addDisposeListener(onClose);
            Job job = Job.create("Подготовить редактор объекта", (ICoreRunnable) monitor -> initialize(display));
            job.setSystem(true);
            job.setPriority(Job.INTERACTIVE);
            job.schedule();
        }

        private void initialize(Display display)
        {
            try
            {
                if (abandoned.get())
                    return;
                Global.tempLog(INIT_LOG, "initialize started: " + owner); //$NON-NLS-1$
                context.initialize(owner);
                Global.tempLog(INIT_LOG, "initialize completed: " + owner); //$NON-NLS-1$
                if (!abandoned.get() && !display.isDisposed())
                    display.asyncExec(this::continueOnUi);
                else
                    abandon();
            }
            catch (RuntimeException | LinkageError failure)
            {
                Global.tempLogException(INIT_LOG, "initialize failed: " + owner, failure); //$NON-NLS-1$
                abandon();
                if (!display.isDisposed())
                    display.asyncExec(this::closeIfCurrent);
                throw failure;
            }
            finally
            {
                backgroundDone.complete(null);
            }
        }

        private void continueOnUi()
        {
            boolean current = !container.isDisposed() && editor.getApiEditingContext() == context
                && editor.getEditorInput() == input && input.exists();
            if (!current || abandoned.get() || context.isDisposed())
            {
                abandon();
                closeIfCurrent();
                return;
            }
            container.removeDisposeListener(onClose);
            initializedContext.set(context);
            try
            {
                continuation.run();
            }
            finally
            {
                initializedContext.remove();
            }
        }

        private void closeIfCurrent()
        {
            if (!container.isDisposed() && editor.getApiEditingContext() == context)
            {
                container.removeDisposeListener(onClose);
                editor.getSite().getPage().closeEditor(editor, false);
            }
        }

        private void abandon()
        {
            if (!abandoned.compareAndSet(false, true))
                return;
            backgroundDone.thenRun(() ->
            {
                Job disposal = Job.create("Освободить контекст редактора", (ICoreRunnable) monitor -> dispose.run());
                disposal.setSystem(true);
                disposal.schedule();
            });
        }
    }

    private static final class EditorWeavingHook implements WeavingHook
    {
        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING || !TARGET.equals(wovenClass.getClassName()))
                return;
            try
            {
                Version version = wovenClass.getBundleWiring().getBundle().getVersion();
                boolean asyncInitialization = ASYNC_INITIALIZATION_VERSION.equals(version);
                byte[] transformed = transform(wovenClass.getBytes(), asyncInitialization);
                if (transformed != null)
                    wovenClass.setBytes(transformed);
                Global.tempLog(INIT_LOG, "weave version=" + version + " background=" + asyncInitialization); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (Throwable failure)
            {
                Global.tempLogException(INIT_LOG, "weave failed", failure); //$NON-NLS-1$
            }
        }
    }

    private static byte[] transform(byte[] classfileBuffer, boolean asyncInitialization)
    {
        ClassReader reader = new ClassReader(classfileBuffer);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            private String owner;
            private boolean guardedInitialization;
            private boolean redirectedInitialization;
            private boolean deferredModuleCreation;
            private boolean redirectedContextSubmission;

            @Override
            public void visit(int version, int access, String name, String signature, String superName,
                String[] interfaces)
            {
                owner = name;
                super.visit(version, access, name, signature, superName, interfaces);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (mv == null)
                    return mv;
                if (asyncInitialization && "init".equals(name) //$NON-NLS-1$
                    && ("(Lorg/eclipse/ui/IEditorSite;L" + INPUT_INTERNAL + ";)V").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitTypeInsn(int opcode, String type)
                        {
                            super.visitTypeInsn(opcode, type);
                            if (opcode == Opcodes.INSTANCEOF && PROXY_INPUT.equals(type))
                            {
                                // Для этого открытия используем ветку EDT с фоновой подготовкой контекста.
                                emitIsBackgroundModule(this);
                                super.visitInsn(Opcodes.IOR);
                                deferredModuleCreation = true;
                            }
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String target, String method, String type,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEINTERFACE && PROJECT_API.equals(target)
                                && "submitContextCreation".equals(method) && SUBMIT_CONTEXT_DESC.equals(type)) //$NON-NLS-1$
                            {
                                super.visitVarInsn(Opcodes.ALOAD, 2);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, SUBMIT_MODULE_HELPER,
                                    SUBMIT_MODULE_DESC, false);
                                redirectedContextSubmission = true;
                            }
                            else
                                super.visitMethodInsn(opcode, target, method, type, isInterface);
                        }
                    };
                if (asyncInitialization && "lambda$5".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            emitInitializationGuard(this, owner, name);
                            guardedInitialization = true;
                        }
                    };
                if (asyncInitialization && "initWithExistingInput".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String target, String method, String type,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEINTERFACE && EDITING_CONTEXT.equals(target)
                                && "initialize".equals(method) && INITIALIZE_DESC.equals(type)) //$NON-NLS-1$
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, owner, INIT_HELPER, INIT_HELPER_DESC, false);
                                redirectedInitialization = true;
                            }
                            else
                                super.visitMethodInsn(opcode, target, method, type, isInterface);
                        }
                    };
                if (!"showEditorInput".equals(name) || !SHOW_DESC.equals(descriptor)) //$NON-NLS-1$
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitCode()
                    {
                        super.visitCode();
                        emitKeepPageGuard(this, owner);
                        touched.set(true);
                    }
                };
            }

            @Override
            public void visitEnd()
            {
                if (asyncInitialization)
                {
                    if (!guardedInitialization || !redirectedInitialization || !deferredModuleCreation
                        || !redirectedContextSubmission)
                        throw new IllegalStateException("DtGranularEditor initialization methods do not match");
                    emitInitializationHelper(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC
                        | Opcodes.ACC_SYNTHETIC, INIT_HELPER, INIT_HELPER_DESC, null, null));
                    emitModuleContextSubmission(super.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC
                        | Opcodes.ACC_SYNTHETIC, SUBMIT_MODULE_HELPER, SUBMIT_MODULE_DESC, null, null));
                    touched.set(true);
                }
                super.visitEnd();
            }
        }, ClassReader.EXPAND_FRAMES);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static void emitGetProperty(MethodVisitor mv, String key)
    {
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
            "()Ljava/util/Properties;", false); //$NON-NLS-1$
        mv.visitLdcInsn(key);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
    }

    private static void emitIsBackgroundModule(MethodVisitor mv)
    {
        emitGetProperty(mv, PROP_BACKGROUND_MODULE);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Thread", "currentThread", "()Ljava/lang/Thread;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "equals", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/Object;Ljava/lang/Object;)Z", false); //$NON-NLS-1$
    }

    private static void emitModuleContextSubmission(MethodVisitor mv)
    {
        mv.visitCode();
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitVarInsn(Opcodes.ASTORE, 5);
        emitIsBackgroundModule(mv);
        Label submit = new Label();
        mv.visitJumpInsn(Opcodes.IFEQ, submit);
        mv.visitVarInsn(Opcodes.ALOAD, 4);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, INPUT_INTERNAL, "getFeature", "()" + FEATURE_TYPE, true); //$NON-NLS-1$ //$NON-NLS-2$
        mv.visitVarInsn(Opcodes.ASTORE, 6);
        mv.visitVarInsn(Opcodes.ALOAD, 6);
        mv.visitJumpInsn(Opcodes.IFNULL, submit);
        mv.visitVarInsn(Opcodes.ALOAD, 6);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "org/eclipse/emf/ecore/EStructuralFeature", "getEType", //$NON-NLS-1$ //$NON-NLS-2$
            "()Lorg/eclipse/emf/ecore/EClassifier;", true); //$NON-NLS-1$
        mv.visitFieldInsn(Opcodes.GETSTATIC, "com/_1c/g5/v8/dt/bsl/model/BslPackage$Literals", "MODULE", //$NON-NLS-1$ //$NON-NLS-2$
            "Lorg/eclipse/emf/ecore/EClass;"); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IF_ACMPNE, submit);
        mv.visitVarInsn(Opcodes.ALOAD, 6);
        mv.visitVarInsn(Opcodes.ASTORE, 5);
        mv.visitLabel(submit);
        mv.visitFrame(Opcodes.F_APPEND, 1, new Object[] { "org/eclipse/emf/ecore/EStructuralFeature" }, 0, null); //$NON-NLS-1$
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 5);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitVarInsn(Opcodes.ALOAD, 3);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, PROJECT_API, "submitContextCreation", //$NON-NLS-1$
            "(" + OBJECT_TYPE + FEATURE_TYPE + SUBMIT_TAIL, true); //$NON-NLS-1$
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }

    /**
     * В начале метода: {@code if (props.get(PROP) instanceof BiPredicate p && p.test(this, input)) return;}.
     * Фреймы записываются явно (локальные: {@code this}, вход), поэтому пересчёт всего класса не нужен.
     */
    private static void emitKeepPageGuard(MethodVisitor mv, String owner)
    {
        Object[] locals = { owner, INPUT_INTERNAL };
        emitGetProperty(mv, PROP_KEEP_PAGE);
        mv.visitInsn(Opcodes.DUP);
        Label pop = new Label();
        Label end = new Label();
        mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/BiPredicate"); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IFEQ, pop);
        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiPredicate"); //$NON-NLS-1$
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IFEQ, end);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitLabel(pop);
        mv.visitFrame(Opcodes.F_NEW, 2, locals, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
        mv.visitInsn(Opcodes.POP);
        mv.visitLabel(end);
        mv.visitFrame(Opcodes.F_NEW, 2, locals, 0, new Object[0]);
    }

    private static void emitInitializationGuard(MethodVisitor mv, String owner, String method)
    {
        Label noHook = new Label();
        Label original = new Label();
        emitGetProperty(mv, PROP_QUEUE_INITIALIZATION);
        mv.visitInsn(Opcodes.DUP);
        mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/BiPredicate"); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IFEQ, noHook);
        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/BiPredicate"); //$NON-NLS-1$

        mv.visitInsn(Opcodes.ICONST_3);
        mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
        mv.visitInsn(Opcodes.DUP);
        mv.visitInsn(Opcodes.ICONST_0);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitInsn(Opcodes.AASTORE);
        mv.visitInsn(Opcodes.DUP);
        mv.visitInsn(Opcodes.ICONST_1);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "getContainer", "()Lorg/eclipse/swt/widgets/Composite;", false); //$NON-NLS-1$ //$NON-NLS-2$
        mv.visitInsn(Opcodes.AASTORE);
        mv.visitInsn(Opcodes.DUP);
        mv.visitInsn(Opcodes.ICONST_2);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "getEditorId", "()Ljava/lang/String;", false); //$NON-NLS-1$ //$NON-NLS-2$
        mv.visitInsn(Opcodes.AASTORE);

        // Продолжение — тот же Runnable EDT. При повторном входе контекст уже готов.
        Handle metafactory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;" //$NON-NLS-1$
                + "Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)" //$NON-NLS-1$
                + "Ljava/lang/invoke/CallSite;", false); //$NON-NLS-1$
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitInvokeDynamicInsn("run", "(L" + owner + ";)Ljava/lang/Runnable;", metafactory, //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            Type.getMethodType("()V"), new Handle(Opcodes.H_INVOKESPECIAL, owner, method, "()V", false), //$NON-NLS-1$ //$NON-NLS-2$
            Type.getMethodType("()V")); //$NON-NLS-1$
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/BiPredicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
            "(Ljava/lang/Object;Ljava/lang/Object;)Z", true); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IFEQ, original);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitLabel(noHook);
        Object[] locals = { owner };
        mv.visitFrame(Opcodes.F_NEW, 1, locals, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
        mv.visitInsn(Opcodes.POP);
        mv.visitLabel(original);
        mv.visitFrame(Opcodes.F_NEW, 1, locals, 0, new Object[0]);
    }

    private static void emitInitializationHelper(MethodVisitor mv)
    {
        Label noContext = new Label();
        Label original = new Label();
        mv.visitCode();
        emitGetProperty(mv, PROP_INITIALIZED_CONTEXT);
        mv.visitInsn(Opcodes.DUP);
        mv.visitTypeInsn(Opcodes.INSTANCEOF, "java/lang/ThreadLocal"); //$NON-NLS-1$
        mv.visitJumpInsn(Opcodes.IFEQ, noContext);
        mv.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/ThreadLocal"); //$NON-NLS-1$
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/ThreadLocal", "get", "()Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitJumpInsn(Opcodes.IF_ACMPNE, original);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitLabel(noContext);
        Object[] locals = { EDITING_CONTEXT, "java/lang/String" }; //$NON-NLS-1$
        mv.visitFrame(Opcodes.F_NEW, 2, locals, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
        mv.visitInsn(Opcodes.POP);
        mv.visitLabel(original);
        mv.visitFrame(Opcodes.F_NEW, 2, locals, 0, new Object[0]);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, EDITING_CONTEXT, "initialize", INITIALIZE_DESC, true); //$NON-NLS-1$
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }
}
