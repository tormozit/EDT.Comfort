package tormozit;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.wizard.IWizard;
import org.eclipse.jface.wizard.IWizardContainer;
import org.eclipse.jface.wizard.IWizardPage;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.BundleContext;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.aef2.components.IComponent;
import com._1c.g5.aef2.components.IParameterization;
import com._1c.g5.aef2.events.IEvent;
import com._1c.g5.aef2.models.IModel;
import com._1c.g5.aef2.models.pojo.PojoValue;
import com._1c.g5.aef2.models.value.IValue;
import com._1c.g5.aef2.standard.components.CompositeComponent;
import com._1c.g5.aef2.standard.layout.AefGridLayoutFactory;
import com._1c.g5.aef2.standard.models.EmptyModel;
import com._1c.g5.aef2.standard.parameterization.LabeledParameterization;
import com._1c.g5.v8.dt.common.ui.controls.ImageViewer;
import com._1c.g5.v8.dt.md.ui.aef.components.commonpicture.CommonPictureContentEditComponent;
import com._1c.g5.v8.dt.md.ui.aef.components.commonpicture.CommonPictureContentTypeCheckableComponent;
import com._1c.g5.v8.dt.md.ui.aef.components.commonpicture.CommonPicturesContentTypeChangeEvent;
import com._1c.g5.v8.dt.md.ui.aef.models.commonpicture.CommonPictureManifestEntryData;
import com._1c.g5.v8.dt.md.ui.aef.models.commonpicture.ICommonPictureContentEditModel;
import com._1c.g5.v8.dt.md.ui.aef.viewModels.CommonPictureContentGridItemViewModel;
import com._1c.g5.v8.dt.platform.pictures.PictureVariantScreenDensity;
import com._1c.g5.v8.dt.platform.pictures.zip.ZipPictureManifestEntry;
import com._1c.g5.v8.dt.ui.aef.events.grid.GridRefreshEvent;

/**
 * Редактор и мастер общей картинки: единый {@link PictureFieldEnhance} на каждом
 * {@link ImageViewer}, обновление превью и первый вариант при включении пустого набора в редакторе.
 */
public final class CommonPictureEditorHook implements IStartup
{
    private static final String UPLOAD_COMMAND =
        "com._1c.g5.v8.dt.md.ui.commands.commonPictureFileUpload"; //$NON-NLS-1$
    private static final String CLEAR_COMMAND =
        "com._1c.g5.v8.dt.md.ui.commands.commonPictureClean"; //$NON-NLS-1$
    private static final String EDITOR_CLASS =
        "com._1c.g5.v8.dt.internal.md.ui.editors.commonpicture.CommonPictureEditor"; //$NON-NLS-1$
    private static final String WIZARD_CLASS =
        "com._1c.g5.v8.dt.md.ui.wizards.CommonPictureWizard"; //$NON-NLS-1$
    private static final String WIZARD_SHELL_KEY = "tormozit.commonPictureWizardEnhance"; //$NON-NLS-1$
    private static final String LOG_TAG = "CommonPictureEditorHook"; //$NON-NLS-1$
    private static final String VARIANTS_LOG = "common-picture-variants"; //$NON-NLS-1$

    private final Map<IWorkbenchWindow, IPartListener2> partListeners = new WeakHashMap<>();

    static void installWeavingHook(BundleContext context)
    {
        context.registerService(WeavingHook.class, new PictureSetWeavingHook(), null);
    }

    /** Вызов из штатного обработчика смены типа картинки. */
    public static void updatePictureSet(IValue<Boolean> enabled, Boolean value,
        CommonPictureContentEditComponent component)
    {
        updatePictureSet(enabled, value, component, false);
    }

    private static void updatePictureSet(IValue<Boolean> enabled, Boolean value,
        CommonPictureContentEditComponent component, boolean template)
    {
        Boolean previous = enabled.get();
        Global.tempLog(VARIANTS_LOG, "set " + previous + " -> " + value); //$NON-NLS-1$ //$NON-NLS-2$
        ICommonPictureContentEditModel model = component.getModel();
        if (!Boolean.FALSE.equals(previous) || !Boolean.TRUE.equals(value) || model == null
            || model.getPictureSetEnabled() != enabled || !component.isEnabled() || !model.isEditable())
        {
            enabled.set(value);
            return;
        }

        var grid = model.getGridModel();
        var entries = grid.getElements();
        Global.tempLog(VARIANTS_LOG, "entries before enabling: " + entries.length + ", template: " + template); //$NON-NLS-1$ //$NON-NLS-2$
        if (entries.length != 0)
        {
            if (template)
                setTemplate(entries, true);
            enabled.set(value);
            return;
        }

        ZipPictureManifestEntry first;
        try
        {
            byte[] image = model.getSelectedImageData();
            Global.tempLog(VARIANTS_LOG, "single image bytes before enabling: " + (image == null ? 0 : image.length)); //$NON-NLS-1$
            first = image == null || image.length == 0 ? null : prepareFirstVariant(model, image, template);
        }
        catch (RuntimeException | LinkageError ex)
        {
            Global.tempLogException(VARIANTS_LOG, "first variant preparation failed", ex); //$NON-NLS-1$
            component.getScene().queueEvent(CommonPictureContentTypeCheckableComponent.COMPONENT_ID,
                new CommonPicturesContentTypeChangeEvent(false));
            return;
        }

        enabled.set(value);
        try
        {
            if (first == null)
            {
                first = grid.addNewZipManifestEntry();
                first.setTemplate(template);
            }
            else
                grid.getSelectedElementModel().set(first);
            component.queueEvent(new GridRefreshEvent(null));
            CommonPictureManifestEntryData data = grid.getManifestEntryData(first);
            int bytes = data == null || data.getImageData() == null ? 0 : data.getImageData().length;
            Global.tempLog(VARIANTS_LOG, "first variant: " + first.getName() + ", image bytes: " + bytes); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (RuntimeException | LinkageError ex)
        {
            Global.tempLogException(VARIANTS_LOG, "automatic add failed", ex); //$NON-NLS-1$
        }
    }

    /**
     * Слушатель pictureSetEnabled сохраняет ZIP синхронно. Заполняем обе коллекции модели
     * до смены флажка, чтобы EDT записала исходное изображение уже при первом сохранении.
     */
    @SuppressWarnings("unchecked")
    private static ZipPictureManifestEntry prepareFirstVariant(ICommonPictureContentEditModel model, byte[] image,
        boolean template)
    {
        Object extension = Global.getField(model, "singleImageExtension"); //$NON-NLS-1$
        Object entries = Global.getField(model, "zipEntries"); //$NON-NLS-1$
        Object images = Global.getField(model, "zippedImages"); //$NON-NLS-1$
        Global.tempLog(VARIANTS_LOG, "source extension: " + extension + ", entry list found: " //$NON-NLS-1$ //$NON-NLS-2$
            + (entries instanceof List<?>) + ", image map found: " + (images instanceof Map<?, ?>)); //$NON-NLS-1$
        if (!(extension instanceof String suffix) || !(entries instanceof List<?> list)
            || !(images instanceof Map<?, ?> map))
            throw new IllegalStateException("EDT common picture data is unavailable"); //$NON-NLS-1$

        var density = PictureVariantScreenDensity.LDPI;
        String name = suffix.isEmpty() ? density.getShortName() : density.getShortName() + "." + suffix; //$NON-NLS-1$
        var first = new ZipPictureManifestEntry(name, density, template, null, null, null, null, 0, 0, 0);
        var data = new CommonPictureManifestEntryData(image, model.getDirection());
        ((Map<ZipPictureManifestEntry, CommonPictureManifestEntryData>) map).put(first, data);
        ((List<ZipPictureManifestEntry>) list).add(first);
        return first;
    }

    public static IComponent<?> createTemplateHeader(CommonPictureContentEditComponent component)
    {
        return new TemplateHeader(component);
    }

    public static void refreshTemplateAfterSave(IModel model)
    {
        if (model.getComponent() instanceof CommonPictureContentEditComponent component)
            refreshTemplateHeader(component);
    }

    public static void refreshTemplateAfterEvent(CommonPictureContentEditComponent component, IEvent event)
    {
        if (event instanceof GridRefreshEvent)
            refreshTemplateHeader(component);
    }

    public static void logPicturePreview(URL url, CommonPictureContentEditComponent component)
    {
        try
        {
            var model = component.getModel();
            if (!Boolean.TRUE.equals(model.getPictureSetEnabled().get()))
            {
                Global.tempLog(VARIANTS_LOG, "preview for single picture, URL present: " + (url != null)); //$NON-NLS-1$
                return;
            }

            var selected = model.getGridModel().getSelectedElementModel().get();
            byte[] image = model.getSelectedImageData();
            Object checksum = Global.getField(model, "zipPictureContentChecksum"); //$NON-NLS-1$
            Global.tempLog(VARIANTS_LOG, "preview variant: " + (selected == null ? null : selected.getName()) //$NON-NLS-1$
                + ", image bytes: " + (image == null ? 0 : image.length) + ", ZIP checksum: " + checksum //$NON-NLS-1$ //$NON-NLS-2$
                + ", URL present: " + (url != null)); //$NON-NLS-1$
        }
        catch (RuntimeException | LinkageError ex)
        {
            Global.tempLogException(VARIANTS_LOG, "picture preview diagnostics failed", ex); //$NON-NLS-1$
        }
    }

    public static void refreshPictureGrid(StructuredViewer viewer, boolean updateLabels)
    {
        refreshPictureGrid(viewer, null, updateLabels);
    }

    public static void refreshPictureGrid(StructuredViewer viewer, Object item, boolean updateLabels)
    {
        IStructuredSelection before = viewer.getStructuredSelection();
        if (before.isEmpty() && item instanceof CommonPictureContentGridItemViewModel)
            before = new StructuredSelection(item);

        if (item == null)
            viewer.refresh(updateLabels);
        else
            viewer.refresh(item, updateLabels);

        if (before.getFirstElement() instanceof CommonPictureContentGridItemViewModel)
        {
            boolean lost = viewer.getSelection().isEmpty();
            if (lost)
                viewer.setSelection(before, false);
            Global.tempLog(VARIANTS_LOG, "picture grid refresh: item=" + (item != null) + ", selection lost=" //$NON-NLS-1$ //$NON-NLS-2$
                + lost + ", selected after refresh=" + !viewer.getSelection().isEmpty()); //$NON-NLS-1$
        }
    }

    private static void refreshTemplateHeader(CommonPictureContentEditComponent component)
    {
        if (component.isDisposed())
            return;

        try
        {
            for (IComponent<?> child : component.getComponents())
            {
                if (child instanceof TemplateHeader header)
                    header.sync();
            }
        }
        catch (RuntimeException | LinkageError ex)
        {
            Global.tempLogException(VARIANTS_LOG, "template header refresh failed", ex); //$NON-NLS-1$
        }
    }

    private static void setTemplate(ZipPictureManifestEntry[] entries, boolean template)
    {
        for (ZipPictureManifestEntry entry : entries)
            entry.setTemplate(template);
    }

    private static Boolean commonTemplate(ICommonPictureContentEditModel model)
    {
        if (!Boolean.TRUE.equals(model.getPictureSetEnabled().get()))
            return Boolean.FALSE;

        var entries = model.getGridModel().getElements();
        if (entries.length == 0)
            return Boolean.FALSE;

        boolean template = entries[0].isTemplate();
        for (ZipPictureManifestEntry entry : entries)
        {
            if (entry.isTemplate() != template)
                return null;
        }
        return template;
    }

    /** Перестраивает только строку над таблицей, сохраняя состояние самой таблицы. */
    private static final class TemplateHeader extends CompositeComponent<EmptyModel, IParameterization>
    {
        private final CommonPictureContentEditComponent owner;
        private Boolean shownValue;
        private IValue<Boolean> checkbox;

        TemplateHeader(CommonPictureContentEditComponent owner)
        {
            super(IParameterization.VOID);
            this.owner = owner;
            setModel(new EmptyModel());
            setLayout(AefGridLayoutFactory.fillDefaults().margins(0, 0).create());
        }

        @Override
        protected void createComponents()
        {
            super.createComponents();
            var model = owner.getModel();
            shownValue = commonTemplate(model);
            Global.tempLog(VARIANTS_LOG, "build template header: " + shownValue); //$NON-NLS-1$
            if (shownValue != null)
            {
                var value = new PojoValue<>(shownValue, model.isEditable());
                checkbox = value;
                value.addValueListener((source, origin) -> apply(source));
                checkBox(value, new LabeledParameterization("Шаблонная")).setEnabled(owner.isEnabled()); //$NON-NLS-1$
            }
        }

        @Override
        protected void disposeComponents()
        {
            checkbox = null;
            super.disposeComponents();
        }

        private void sync()
        {
            if (getContainerViewModel() == null)
                return;

            Boolean next = commonTemplate(owner.getModel());
            boolean visibilityChanged = (shownValue == null) != (next == null);
            Global.tempLog(VARIANTS_LOG, "sync template header: " + shownValue + " -> " + next); //$NON-NLS-1$ //$NON-NLS-2$
            shownValue = next;
            if (visibilityChanged)
                refreshChildren();
            else if (checkbox != null && next != null)
                checkbox.set(next);
        }

        private void apply(IValue<Boolean> source)
        {
            if (source != checkbox)
                return;

            var model = owner.getModel();
            Boolean current = commonTemplate(model);
            boolean requested = Boolean.TRUE.equals(source.get());
            Global.tempLog(VARIANTS_LOG, "template checkbox: " + current + " -> " + requested); //$NON-NLS-1$ //$NON-NLS-2$
            if (current == null || current == requested || !model.isEditable() || !owner.isEnabled())
                return;

            try
            {
                IValue<Boolean> enabled = model.getPictureSetEnabled();
                if (!Boolean.TRUE.equals(enabled.get()))
                {
                    updatePictureSet(enabled, true, owner, true);
                }
                else
                {
                    var grid = model.getGridModel();
                    var entries = grid.getElements();
                    if (entries.length != 0)
                    {
                        setTemplate(entries, requested);
                        // Штатный метод сохраняет весь ZIP, достаточно одного вызова.
                        grid.updateManifestEntry(entries[0]);
                        owner.queueEvent(new GridRefreshEvent(null));
                    }
                }
            }
            catch (RuntimeException | LinkageError ex)
            {
                Global.tempLogException(VARIANTS_LOG, "template change failed", ex); //$NON-NLS-1$
            }
            sync();
        }
    }

    private static final class PictureSetWeavingHook implements WeavingHook
    {
        private static final String COMPONENT =
            "com/_1c/g5/v8/dt/md/ui/aef/components/commonpicture/CommonPictureContentEditComponent"; //$NON-NLS-1$
        private static final String MODEL =
            "com/_1c/g5/v8/dt/md/ui/aef/models/commonpicture/CommonPictureContentEditModel"; //$NON-NLS-1$
        private static final String GRID_VIEW = "com/_1c/g5/v8/dt/ui/aef/swt/views/grid/SwtGridView"; //$NON-NLS-1$
        private static final String GRID_VIEWER = "org/eclipse/nebula/jface/gridviewer/GridTreeViewer"; //$NON-NLS-1$
        private static final String COMPOSITE = "com/_1c/g5/aef2/standard/components/CompositeComponent"; //$NON-NLS-1$
        private static final String AEF_COMPONENT = "Lcom/_1c/g5/aef2/components/IComponent;"; //$NON-NLS-1$
        private static final String EVENT = "Lcom/_1c/g5/aef2/events/IEvent;"; //$NON-NLS-1$
        private static final String HOOK = "tormozit/CommonPictureEditorHook"; //$NON-NLS-1$
        private static final String TYPE_EVENT =
            "com/_1c/g5/v8/dt/md/ui/aef/components/commonpicture/CommonPicturesContentTypeChangeEvent"; //$NON-NLS-1$
        private static final String VALUE = "com/_1c/g5/aef2/models/value/IValue"; //$NON-NLS-1$

        @Override
        public void weave(WovenClass woven)
        {
            String target = woven.getClassName().replace('.', '/');
            if (woven.getState() != WovenClass.TRANSFORMING
                || !(COMPONENT.equals(target) || MODEL.equals(target) || GRID_VIEW.equals(target)))
                return;

            try
            {
                byte[] transformed = transform(woven.getBytes());
                if (transformed != null)
                {
                    woven.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                    woven.setBytes(transformed);
                }
                Global.tempLog(VARIANTS_LOG, "picture set hook for " + target + ": " + (transformed != null)); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError ex)
            {
                Global.tempLogException(VARIANTS_LOG, "picture set event hook failed", ex); //$NON-NLS-1$
            }
        }

        private static byte[] transform(byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            boolean modelClass = MODEL.equals(reader.getClassName());
            boolean gridViewClass = GRID_VIEW.equals(reader.getClassName());
            class Visitor extends ClassVisitor
            {
                int replacements;
                int additions;
                int previewHooks;

                Visitor()
                {
                    super(Opcodes.ASM9, writer);
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if ((access & Opcodes.ACC_STATIC) != 0)
                    {
                        if (gridViewClass && ("(Lorg/eclipse/nebula/widgets/grid/Grid;" //$NON-NLS-1$
                            + "Lcom/_1c/g5/v8/dt/ui/aef/events/grid/IGridEvent;)V").equals(descriptor)) //$NON-NLS-1$
                        {
                            return new MethodVisitor(Opcodes.ASM9, method)
                            {
                                @Override
                                public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                    boolean isInterface)
                                {
                                    if (opcode == Opcodes.INVOKEVIRTUAL && GRID_VIEWER.equals(owner)
                                        && "refresh".equals(name) && ("(Z)V".equals(descriptor) //$NON-NLS-1$ //$NON-NLS-2$
                                            || "(Ljava/lang/Object;Z)V".equals(descriptor))) //$NON-NLS-1$
                                    {
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "refreshPictureGrid", //$NON-NLS-1$
                                            "(Lorg/eclipse/jface/viewers/StructuredViewer;" + descriptor.substring(1), //$NON-NLS-1$
                                            false);
                                        replacements++;
                                        return;
                                    }
                                    super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                }
                            };
                        }
                        return method;
                    }

                    if (modelClass)
                    {
                        if ("saveBmBinaryData".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        {
                            return new MethodVisitor(Opcodes.ASM9, method)
                            {
                                @Override
                                public void visitInsn(int opcode)
                                {
                                    if (opcode == Opcodes.RETURN)
                                    {
                                        super.visitVarInsn(Opcodes.ALOAD, 0);
                                        super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "refreshTemplateAfterSave", //$NON-NLS-1$
                                            "(Lcom/_1c/g5/aef2/models/IModel;)V", false); //$NON-NLS-1$
                                        additions++;
                                    }
                                    super.visitInsn(opcode);
                                }
                            };
                        }
                        return method;
                    }

                    if ("sendPreviewRefreshEvent".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitTypeInsn(int opcode, String type)
                            {
                                super.visitTypeInsn(opcode, type);
                                if (opcode == Opcodes.CHECKCAST && "java/net/URL".equals(type)) //$NON-NLS-1$
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "logPicturePreview", //$NON-NLS-1$
                                        "(Ljava/net/URL;L" + COMPONENT + ";)V", false); //$NON-NLS-1$ //$NON-NLS-2$
                                    previewHooks++;
                                }
                            }
                        };
                    }

                    if ("createComponents".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        return new MethodVisitor(Opcodes.ASM9, method)
                        {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                boolean isInterface)
                            {
                                super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                                if (opcode == Opcodes.INVOKESPECIAL && COMPOSITE.equals(owner)
                                    && "createComponents".equals(name) && "()V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                                {
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitVarInsn(Opcodes.ALOAD, 0);
                                    super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "createTemplateHeader", //$NON-NLS-1$
                                        "(L" + COMPONENT + ";)" + AEF_COMPONENT, false); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, COMPONENT, "addComponent", //$NON-NLS-1$
                                        "(" + AEF_COMPONENT + ")" + AEF_COMPONENT, false); //$NON-NLS-1$ //$NON-NLS-2$
                                    super.visitInsn(Opcodes.POP);
                                    additions++;
                                }
                            }
                        };
                    }
                    if (!("(" + EVENT + ")V").equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                        return method;

                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        private boolean readingPictureSetEvent;
                        private boolean handlesPictureSet;

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                            boolean isInterface)
                        {
                            if (TYPE_EVENT.equals(owner) && "isZipContentPicture".equals(name)) //$NON-NLS-1$
                                readingPictureSetEvent = true;
                            if (readingPictureSetEvent && opcode == Opcodes.INVOKEINTERFACE && VALUE.equals(owner)
                                && "set".equals(name) && "(Ljava/lang/Object;)V".equals(descriptor)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK,
                                    "updatePictureSet", "(L" + VALUE + ";Ljava/lang/Boolean;L" + COMPONENT + ";)V", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                                    false);
                                readingPictureSetEvent = false;
                                handlesPictureSet = true;
                                replacements++;
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN && handlesPictureSet)
                            {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitVarInsn(Opcodes.ALOAD, 1);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, HOOK, "refreshTemplateAfterEvent", //$NON-NLS-1$
                                    "(L" + COMPONENT + ";" + EVENT + ")V", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                additions++;
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
            }

            Visitor visitor = new Visitor();
            reader.accept(visitor, 0);
            if (!modelClass && !gridViewClass)
                Global.tempLog(VARIANTS_LOG, "picture preview hooks: " + visitor.previewHooks); //$NON-NLS-1$
            boolean complete = gridViewClass ? visitor.replacements == 2
                : modelClass ? visitor.additions == 1 : visitor.replacements == 1 && visitor.additions == 2;
            return complete ? writer.toByteArray() : null;
        }
    }

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() ->
        {
            PictureFieldEnhance.ensureGlobalFilters(Display.getDefault());
            installCommandListener();
            installImageViewerFilter(Display.getDefault());
            installPartListeners();
        });
    }

    private void installCommandListener()
    {
        ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
        if (commands == null)
            return;
        commands.addExecutionListener(new IExecutionListener()
        {
            @Override
            public void preExecute(String commandId, ExecutionEvent event) {}

            @Override
            public void postExecuteSuccess(String commandId, Object returnValue)
            {
                if (!UPLOAD_COMMAND.equals(commandId) && !CLEAR_COMMAND.equals(commandId))
                    return;
                Display.getDefault().asyncExec(() -> refreshActivePictureEditor(commandId));
            }

            @Override
            public void postExecuteFailure(String commandId, ExecutionException exception) {}

            @Override
            public void notHandled(String commandId, NotHandledException exception) {}
        });
    }

    private static void refreshActivePictureEditor(String commandId)
    {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window == null)
            return;
        IWorkbenchPage page = window.getActivePage();
        if (page == null)
            return;
        IEditorPart editor = page.getActiveEditor();
        if (editor == null || !EDITOR_CLASS.equals(editor.getClass().getName()))
            return;

        Display display = Display.getDefault();
        for (int delay : new int[] { 50, 200, 500, 1000 })
            display.timerExec(delay, () -> forceRefreshViewers(editor));
    }

    private static void forceRefreshViewers(IEditorPart editor)
    {
        if (editor == null)
            return;
        Control root = editor.getAdapter(Control.class);
        if (root == null)
        {
            Object partControl = Global.invoke(editor, "getPartControl"); //$NON-NLS-1$
            if (partControl instanceof Control c)
                root = c;
        }
        if (root == null && editor.getSite() != null)
            root = editor.getSite().getShell();
        if (root != null)
            refreshImageViewersUnder(root);
    }

    private static void refreshImageViewersUnder(Control root)
    {
        if (root == null || root.isDisposed())
            return;
        if (root instanceof ImageViewer viewer)
        {
            try
            {
                Object url = Global.getField(viewer, "currentUrl"); //$NON-NLS-1$
                if (url instanceof java.net.URL u)
                    viewer.loadImage(u);
                viewer.refresh();
                PictureFieldEnhance.install(viewer);
                PictureFieldEnhance.notifyImageChanged(viewer);
            }
            catch (Exception ex)
            {
                Global.logError(LOG_TAG, "refresh viewer", ex); //$NON-NLS-1$
            }
        }
        if (root instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
                refreshImageViewersUnder(child);
        }
    }

    /**
     * ImageViewer.Show + мастер «Новая общая картинка» (не workbench-part):
     * shell IWizardContainer; после выбора файла AEF может пересобрать превью —
     * install() идемпотентно переподключает FX.
     */
    private static void installImageViewerFilter(Display display)
    {
        // Show приходит только при смене видимости, не при создании: в редакторе общей
        // картинки AEF строит поле уже после partOpened/partActivated, и без Resize
        // подключение ждало клика в поле. Первый Resize получает любой контрол при раскладке.
        display.addFilter(SWT.Resize, event ->
        {
            if (event.widget instanceof ImageViewer viewer && !PictureFieldEnhance.isInstalled(viewer))
                PictureFieldEnhance.install(viewer);
        });
        display.addFilter(SWT.Show, event ->
        {
            if (event.widget instanceof ImageViewer viewer && !viewer.isDisposed())
                PictureFieldEnhance.install(viewer);
            else if (event.widget instanceof Control child && !child.isDisposed()
                && child.getParent() instanceof ImageViewer viewer)
                PictureFieldEnhance.install(viewer);
            else if (event.widget instanceof Shell shell)
                scheduleWizardEnhance(display, shell, 0);
        });
        display.addFilter(SWT.Activate, event ->
        {
            if (event.widget instanceof Shell shell)
                scheduleWizardEnhance(display, shell, 0);
        });
    }

    private static void scheduleWizardEnhance(Display display, Shell shell, int attempt)
    {
        if (shell == null || shell.isDisposed())
            return;
        // Ключ: null — мастер ещё не опознан, FALSE — чужой (больше не проверяем),
        // TRUE — наш. Для нашего installRecursive зовётся на каждый Show/Activate:
        // после выбора файла AEF пересобирает превью, а install() идемпотентен.
        Object marked = shell.getData(WIZARD_SHELL_KEY);
        if (Boolean.FALSE.equals(marked))
            return;
        if (attempt == 0 && !(shell.getData() instanceof IWizardContainer))
            return;

        int delay = attempt == 0 ? 40 : 120;
        display.timerExec(delay, () ->
        {
            if (shell.isDisposed() || Boolean.FALSE.equals(shell.getData(WIZARD_SHELL_KEY)))
                return;

            IWizard wizard = resolveWizard(shell);
            if (wizard == null)
            {
                if (shell.getData() instanceof IWizardContainer && attempt < 20)
                    scheduleWizardEnhance(display, shell, attempt + 1);
                return;
            }
            if (!isCommonPictureWizard(wizard))
            {
                shell.setData(WIZARD_SHELL_KEY, Boolean.FALSE);
                return;
            }

            shell.setData(WIZARD_SHELL_KEY, Boolean.TRUE);
            PictureFieldEnhance.installRecursive(shell);
            if (countImageViewers(shell) == 0 && attempt < 25)
                scheduleWizardEnhance(display, shell, attempt + 1);
        });
    }

    private static IWizard resolveWizard(Shell shell)
    {
        Object data = shell.getData();
        if (!(data instanceof IWizardContainer container))
            return null;
        IWizardPage page = container.getCurrentPage();
        return page != null ? page.getWizard() : null;
    }

    private static boolean isCommonPictureWizard(IWizard wizard)
    {
        if (wizard == null)
            return false;
        for (Class<?> c = wizard.getClass(); c != null; c = c.getSuperclass())
        {
            if (WIZARD_CLASS.equals(c.getName()))
                return true;
        }
        return false;
    }

    private static int countImageViewers(Control root)
    {
        if (root == null || root.isDisposed())
            return 0;
        int n = root instanceof ImageViewer ? 1 : 0;
        if (root instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
                n += countImageViewers(child);
        }
        return n;
    }

    private void installPartListeners()
    {
        IWorkbench workbench = PlatformUI.getWorkbench();
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
            hookWindow(window);
        workbench.addWindowListener(new org.eclipse.ui.IWindowListener()
        {
            @Override
            public void windowOpened(IWorkbenchWindow window) { hookWindow(window); }

            @Override
            public void windowClosed(IWorkbenchWindow window)
            {
                IPartListener2 pl = partListeners.remove(window);
                if (pl != null)
                    window.getPartService().removePartListener(pl);
            }

            @Override
            public void windowActivated(IWorkbenchWindow window) {}

            @Override
            public void windowDeactivated(IWorkbenchWindow window) {}
        });
    }

    private void hookWindow(IWorkbenchWindow window)
    {
        if (window == null || partListeners.containsKey(window))
            return;
        IPartListener2 listener = new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference partRef)
            {
                scheduleEnhance(partRef);
            }

            @Override
            public void partActivated(IWorkbenchPartReference partRef)
            {
                scheduleEnhance(partRef);
            }
        };
        partListeners.put(window, listener);
        window.getPartService().addPartListener(listener);
    }

    private static void scheduleEnhance(IWorkbenchPartReference partRef)
    {
        if (partRef == null)
            return;
        String id = partRef.getId();
        if (id == null || !id.toLowerCase().contains("commonpicture")) //$NON-NLS-1$
            return;
        Display.getDefault().asyncExec(() ->
        {
            try
            {
                Object part = partRef.getPart(false);
                if (!(part instanceof IEditorPart editor))
                    return;
                forceRefreshViewers(editor);
                Control control = editor.getAdapter(Control.class);
                if (control != null)
                    PictureFieldEnhance.installRecursive(control);
                else if (editor.getSite() != null)
                    PictureFieldEnhance.installRecursive(editor.getSite().getShell());
            }
            catch (Exception ex)
            {
                Global.logError(LOG_TAG, "part enhance", ex); //$NON-NLS-1$
            }
        });
    }
}
