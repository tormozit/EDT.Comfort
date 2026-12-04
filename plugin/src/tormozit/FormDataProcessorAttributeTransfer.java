package tormozit;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.ui.dnd.LocalTransfer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.ByteArrayTransfer;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPartSite;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.handlers.IHandlerActivation;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.navigator.CommonViewer;

import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.dt.core.model.EditingMode;
import com._1c.g5.v8.dt.core.model.IModelEditingSupport;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.form.copypaste.FormElementTransfer;
import com._1c.g5.v8.dt.form.copypaste.PropertyInfoTransferObject;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormFactory;
import com._1c.g5.v8.dt.form.model.FormPackage;
import com._1c.g5.v8.dt.form.model.PropertyInfo;
import com._1c.g5.v8.dt.form.service.attribute.FormAttributeManagementService;
import com._1c.g5.v8.dt.form.ui.editor.FormEditorPage;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.TypeDescription;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.md.ui.MdExecutableExtensionFactory;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.metadata.common.FillChecking;
import com._1c.g5.v8.dt.metadata.mdclass.DataProcessor;
import com._1c.g5.v8.dt.metadata.mdclass.DataProcessorAttribute;
import com._1c.g5.v8.dt.metadata.mdclass.ExternalDataProcessor;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassFactory;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.navigator.adapters.CollectionNavigatorAdapterBase;
import com._1c.g5.v8.dt.platform.core.typeinfo.TypeDescriptionInfoWithTypeInfo;
import com._1c.g5.v8.dt.platform.core.typeinfo.TypeInfo;
import com._1c.g5.v8.dt.platform.core.typeinfo.TypeProviderService;
import com._1c.g5.v8.dt.ui.util.ContentUtil;

/** Копирование между деревьями реквизитов формы и обработки. */
final class FormDataProcessorAttributeTransfer
{
    private static final String TOPIC = "form-data-processor-attribute-transfer"; //$NON-NLS-1$
    private static final String PASTE = "org.eclipse.ui.edit.paste"; //$NON-NLS-1$
    private static List<AttributeData> copiedFormAttributes = List.of();
    private static byte[] copiedFormToken;

    private FormDataProcessorAttributeTransfer()
    {
    }

    static boolean isProcessor(EObject model)
    {
        return model instanceof DataProcessor || model instanceof ExternalDataProcessor;
    }

    /** FormElementTransfer хранит одну коллекцию на операции копирования и перетаскивания. */
    static boolean saveFormClipboard(Clipboard clipboard, Object formElements, String text)
    {
        List<AttributeData> attributes = formAttributes(formElements);
        if (attributes.isEmpty())
            return false;
        byte[] token = UUID.randomUUID().toString().getBytes(StandardCharsets.US_ASCII);
        clipboard.setContents(new Object[] { formElements, text, token },
            new Transfer[] { FormElementTransfer.getInstance(), TextTransfer.getInstance(), FormClipboard.INSTANCE });
        copiedFormAttributes = attributes;
        copiedFormToken = token;
        Global.tempLog(TOPIC, "clipboard form attributes=" + attributes.size()); //$NON-NLS-1$
        return true;
    }

    static void installProcessorPaste(Tree tree, DtGranularEditor<?> editor)
    {
        new PasteHandler(tree, editor.getSite(), "processor editor", () -> readClipboard(tree, true), //$NON-NLS-1$
            values -> copyToProcessor(editor, values)).install();
    }

    static void installFormPaste(TreeViewer viewer, FormEditorPage page, IWorkbenchPartSite site)
    {
        Tree tree = viewer.getTree();
        new PasteHandler(tree, site, "form", () -> readClipboard(tree, false), //$NON-NLS-1$
            values -> copyToForm(viewer, page, values)).install();
    }

    static void installNavigatorPaste(CommonViewer viewer, IWorkbenchPartSite site)
    {
        Tree tree = viewer.getTree();
        new PasteHandler(tree, site, "navigator", () -> readClipboard(tree, true), //$NON-NLS-1$
            values -> copyInNavigator(viewer, viewer.getStructuredSelection().getFirstElement(), values)).install();
    }

    private static DataProcessorAttribute processorAttribute(Object element)
    {
        EObject model = NavigatorElementModels.resolveEObject(element);
        EObject actual = model != null ? ContentUtil.getActualObject(model) : null;
        return actual instanceof DataProcessorAttribute attribute && !attribute.eIsProxy() ? attribute : null;
    }

    static boolean updateFormDrop(DropTargetEvent event, FormEditorPage page)
    {
        LocalSelectionTransfer transfer = LocalSelectionTransfer.getTransfer();
        if (!(transfer.getSelection() instanceof IStructuredSelection selection)
            || selection.toList().stream().noneMatch(element -> processorAttribute(element) != null)
            || !hasTransfer(event, transfer))
            return false;
        event.detail = !page.isReadOnly() && chooseCopy(event, transfer)
            ? DND.DROP_COPY : DND.DROP_NONE;
        return true;
    }

    static boolean dropOnForm(DropTargetEvent event, TreeViewer viewer, FormEditorPage page)
    {
        if (!(event.data instanceof IStructuredSelection selection))
            return false;
        List<AttributeData> attributes = processorAttributes(selection.toList());
        if (attributes.isEmpty())
            return false;
        boolean accepted = chooseCopy(event, LocalSelectionTransfer.getTransfer())
            && copyToForm(viewer, page, attributes);
        Global.tempLog(TOPIC, "drop on form accepted=" + accepted); //$NON-NLS-1$
        event.detail = accepted ? DND.DROP_COPY : DND.DROP_NONE;
        return true;
    }

    static boolean isFormDrop(DropTargetEvent event)
    {
        return hasTransfer(event, FormElementTransfer.getInstance());
    }

    private static boolean hasTransfer(DropTargetEvent event, Transfer transfer)
    {
        return event.currentDataType != null && transfer.isSupportedType(event.currentDataType)
            || event.dataTypes != null && Arrays.stream(event.dataTypes).anyMatch(transfer::isSupportedType);
    }

    static void updateProcessorDrop(DropTargetEvent event, boolean hasTarget)
    {
        Collection<?> selection = FormElementTransfer.getInstance().getTransferObjects();
        boolean copy = hasTarget && chooseCopy(event, FormElementTransfer.getInstance())
            && selection != null && selection.stream().anyMatch(element -> sourceFormAttribute(element) != null);
        event.detail = copy ? DND.DROP_COPY : DND.DROP_NONE;
    }

    static boolean dropOnProcessor(DropTargetEvent event, DtGranularEditor<?> editor)
    {
        boolean accepted = editor != null && chooseCopy(event, FormElementTransfer.getInstance())
            && !copyToProcessor(editor, formAttributes(event.data)).isEmpty();
        Global.tempLog(TOPIC, "drop on processor accepted=" + accepted); //$NON-NLS-1$
        event.detail = accepted ? DND.DROP_COPY : DND.DROP_NONE;
        return accepted;
    }

    static void updateNavigatorDrop(DropTargetEvent event, Object element)
    {
        updateProcessorDrop(event, navigatorProcessor(element) != null);
    }

    static void dropOnNavigator(DropTargetEvent event, CommonViewer viewer, Object element)
    {
        boolean accepted = chooseCopy(event, FormElementTransfer.getInstance())
            && copyInNavigator(viewer, element, formAttributes(event.data));
        Global.tempLog(TOPIC, "drop on navigator accepted=" + accepted); //$NON-NLS-1$
        event.detail = accepted ? DND.DROP_COPY : DND.DROP_NONE;
    }

    private static EObject navigatorProcessor(Object element)
    {
        if (element instanceof CollectionNavigatorAdapterBase<?> folder)
        {
            EReference feature = folder.getContentFeature();
            if (feature == MdClassPackage.Literals.DATA_PROCESSOR__ATTRIBUTES
                || feature == MdClassPackage.Literals.EXTERNAL_DATA_PROCESSOR__ATTRIBUTES)
                return folder.getModel(true);
            return null;
        }
        EObject resolved = NavigatorElementModels.resolveEObject(element);
        EObject model = resolved != null ? ContentUtil.getActualObject(resolved) : null;
        if (model instanceof DataProcessorAttribute attribute)
            model = attribute.eContainer();
        return isProcessor(model) ? model : null;
    }

    private static boolean copyInNavigator(CommonViewer viewer, Object element, List<AttributeData> attributes)
    {
        EObject target = navigatorProcessor(element);
        Global.tempLog(TOPIC, "navigator target row=" + (element == null ? "null" : element.getClass().getName()) //$NON-NLS-1$ //$NON-NLS-2$
            + " processor=" + (target != null) + " attributes=" + attributes.size()); //$NON-NLS-1$ //$NON-NLS-2$
        if (target == null || attributes.isEmpty())
            return false;
        IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = manager != null ? manager.getModel(target) : null;
        if (model == null)
            return failure(new IllegalStateException("Нет BM-модели обработки в навигаторе")); //$NON-NLS-1$
        List<String> inserted = copyToProcessor(target, attributes, model::execute);
        if (inserted.isEmpty())
            return false;
        selectNavigatorAttributes(viewer, element, target, inserted, 0);
        return true;
    }

    private static void selectNavigatorAttributes(CommonViewer viewer, Object element, EObject owner,
        List<String> names, int attempt)
    {
        Tree tree = viewer.getTree();
        if (tree.isDisposed())
            return;
        tree.getDisplay().timerExec(100, () ->
        {
            if (tree.isDisposed())
                return;
            if (element instanceof CollectionNavigatorAdapterBase<?>)
                viewer.expandToLevel(element, 1);
            else if (processorAttribute(element) == null)
                viewer.expandToLevel(element, 2);
            List<Object> rows = new ArrayList<>();
            collectNavigatorAttributes(tree.getItems(), owner, names, rows);
            if (rows.size() < names.size() && attempt < 9)
                selectNavigatorAttributes(viewer, element, owner, names, attempt + 1);
            else
            {
                if (!rows.isEmpty())
                    viewer.setSelection(new StructuredSelection(rows), true);
                Global.tempLog(TOPIC, "navigator selected=" + rows.size() + " expected=" + names.size()); //$NON-NLS-1$ //$NON-NLS-2$
            }
        });
    }

    private static void collectNavigatorAttributes(TreeItem[] items, EObject owner, List<String> names,
        List<Object> rows)
    {
        for (TreeItem item : items)
        {
            Object row = item.getData();
            DataProcessorAttribute attribute = processorAttribute(row);
            if (attribute != null && names.contains(attribute.getName())
                && MdEditorAttributeMenuHook.sameObject(attribute.eContainer(), owner))
                rows.add(row);
            if (item.getExpanded())
                collectNavigatorAttributes(item.getItems(), owner, names, rows);
        }
    }

    private static boolean chooseCopy(DropTargetEvent event, Transfer transfer)
    {
        if ((event.operations & DND.DROP_COPY) == 0)
            return false;
        if (event.currentDataType != null && transfer.isSupportedType(event.currentDataType))
            return true;
        if (event.dataTypes != null)
            for (TransferData type : event.dataTypes)
                if (transfer.isSupportedType(type))
                {
                    event.currentDataType = type;
                    return true;
                }
        return false;
    }

    private static List<AttributeData> readClipboard(Tree tree, boolean toProcessor)
    {
        Clipboard clipboard = new Clipboard(tree.getDisplay());
        try
        {
            if (toProcessor)
            {
                Object token = clipboard.getContents(FormClipboard.INSTANCE);
                boolean matches = token instanceof byte[] bytes && Arrays.equals(bytes, copiedFormToken);
                Global.tempLog(TOPIC, "clipboard form token=" + (token != null) + " matches=" + matches); //$NON-NLS-1$ //$NON-NLS-2$
                return matches ? copiedFormAttributes : List.of();
            }
            Object content = clipboard.getContents(LocalTransfer.getInstance());
            List<AttributeData> values = content instanceof Object[] objects
                ? processorAttributes(Arrays.asList(objects)) : List.of();
            Global.tempLog(TOPIC, "clipboard metadata payload=" //$NON-NLS-1$
                + (content instanceof Object[] objects ? objects.length : -1) + " processor attributes=" + values.size()); //$NON-NLS-1$
            return values;
        }
        finally
        {
            clipboard.dispose();
        }
    }

    private static FormAttribute sourceFormAttribute(Object element)
    {
        return element instanceof PropertyInfoTransferObject transfer
            && transfer.getObject() != null && transfer.getObject().getSource() instanceof FormAttribute attribute
            && attribute.eContainer() instanceof Form ? attribute : null;
    }

    private static List<AttributeData> formAttributes(Object content)
    {
        if (!(content instanceof Collection<?> selection))
            return List.of();
        List<AttributeData> result = new ArrayList<>();
        for (Object element : selection)
        {
            FormAttribute attribute = sourceFormAttribute(element);
            if (attribute != null)
                result.add(new AttributeData(attribute.getName(), Map.copyOf(attribute.getTitle().map()),
                    attribute.getComment(), attribute.getFillChecking(), snapshotType(attribute.getValueType())));
        }
        return result;
    }

    private static List<AttributeData> processorAttributes(Collection<?> selection)
    {
        List<AttributeData> result = new ArrayList<>();
        for (Object element : selection)
        {
            DataProcessorAttribute attribute = processorAttribute(element);
            if (attribute != null)
                result.add(new AttributeData(attribute.getName(), Map.copyOf(attribute.getSynonym().map()),
                    attribute.getComment(), attribute.getFillChecking(), snapshotType(attribute.getType())));
        }
        return result;
    }

    private static AttributeType snapshotType(TypeDescription description)
    {
        if (description == null)
            return null;
        List<TypeKey> types = new ArrayList<>();
        for (TypeItem item : description.getTypes())
            types.add(new TypeKey(McoreUtil.getTypeName(item), item instanceof TypeSet));
        TypeDescription qualifiers = EcoreUtil.copy(description);
        qualifiers.getTypes().clear();
        return new AttributeType(types, qualifiers);
    }

    private static List<String> copyToProcessor(DtGranularEditor<?> editor, List<AttributeData> source)
    {
        var context = editor.getEditingContext();
        return context != null ? copyToProcessor(editor.getModel(), source, context::execute) : List.of();
    }

    private static List<String> copyToProcessor(EObject model, List<AttributeData> source,
        Function<AbstractBmTask<List<String>>, List<String>> execute)
    {
        Global.tempLog(TOPIC, "copy to processor count=" + source.size() + " owner=" //$NON-NLS-1$ //$NON-NLS-2$
            + (model == null ? "null" : model.eClass().getName())); //$NON-NLS-1$
        try
        {
            if (source.isEmpty() || !isProcessor(model) || !MetadataServices.canEdit(model))
                return List.of();
            List<String> inserted = execute.apply(new AbstractBmTask<List<String>>(
                "Копирование реквизитов в обработку") //$NON-NLS-1$
            {
                @Override
                public List<String> execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    EObject target = transaction.toTransactionObject(model);
                    if (target instanceof DataProcessor processor)
                        return insertProcessorAttributes(processor.getAttributes(), processor.getTabularSections(),
                            target, source);
                    if (target instanceof ExternalDataProcessor processor)
                        return insertProcessorAttributes(processor.getAttributes(), processor.getTabularSections(),
                            target, source);
                    return List.of();
                }
            });
            report(source.size(), inserted);
            return inserted;
        }
        catch (RuntimeException e)
        {
            failure(e);
            return List.of();
        }
    }

    private static List<String> insertProcessorAttributes(List<DataProcessorAttribute> attributes,
        List<? extends MdObject> sections, EObject owner, List<AttributeData> source)
    {
        Set<String> names = new HashSet<>();
        attributes.forEach(attribute -> names.add(attribute.getName().toLowerCase(Locale.ROOT)));
        sections.forEach(section -> names.add(section.getName().toLowerCase(Locale.ROOT)));
        List<String> inserted = new ArrayList<>();
        TypeDescriptionInfoWithTypeInfo allowed = null;
        for (AttributeData data : source)
        {
            DataProcessorAttribute attribute = MdClassFactory.eINSTANCE.createDataProcessorAttribute();
            attribute.setUuid(UUID.randomUUID());
            String name = uniqueName(data.name(), names);
            attribute.setName(name);
            // Сервис EDT определяет проект и версию платформы по реквизиту в модели.
            boolean probe = allowed == null;
            if (probe)
            {
                attribute.setType(McoreFactory.eINSTANCE.createTypeDescription());
                attributes.add(attribute);
                allowed = allowedTypes(attribute, owner, MdClassPackage.Literals.BASIC_FEATURE__TYPE);
            }
            TypeDescription type = convertType(data, allowed);
            if (type == null)
            {
                if (probe)
                    attributes.remove(attribute);
                continue;
            }
            attribute.setType(type);
            attribute.getSynonym().putAll(data.title());
            attribute.setComment(data.comment());
            attribute.setFillChecking(data.fillChecking());
            if (!probe)
                attributes.add(attribute);
            names.add(name.toLowerCase(Locale.ROOT));
            inserted.add(name);
            Global.tempLog(TOPIC, "processor attribute inserted name=" + name + " uuid=" + attribute.getUuid()); //$NON-NLS-1$ //$NON-NLS-2$
        }
        return inserted;
    }

    private static boolean copyToForm(TreeViewer viewer, FormEditorPage page, List<AttributeData> source)
    {
        Global.tempLog(TOPIC, "copy to form count=" + source.size()); //$NON-NLS-1$
        if (source.isEmpty() || page.isReadOnly() || page.getModel() == null || page.getEditingContext() == null)
            return false;
        Form form = page.getModel();
        try
        {
            if (!(Global.getField(page, "attributeManagementService") instanceof FormAttributeManagementService service)) //$NON-NLS-1$
                throw new IllegalStateException("Недоступен сервис реквизитов формы"); //$NON-NLS-1$
            List<String> inserted = page.getEditingContext().execute(new AbstractBmTask<List<String>>(
                "Копирование реквизитов в форму") //$NON-NLS-1$
            {
                @Override
                public List<String> execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    if (!(transaction.toTransactionObject(form) instanceof Form target))
                        return List.of();
                    return insertFormAttributes(target, service, source);
                }
            });
            if (!report(source.size(), inserted))
                return false;
            selectFormAttributes(viewer, inserted, 0);
            return true;
        }
        catch (RuntimeException e)
        {
            return failure(e);
        }
    }

    private static List<String> insertFormAttributes(Form form, FormAttributeManagementService service,
        List<AttributeData> source)
    {
        List<String> inserted = new ArrayList<>();
        TypeDescriptionInfoWithTypeInfo allowed = null;
        for (AttributeData data : source)
        {
            FormAttribute attribute = FormFactory.eINSTANCE.createFormAttribute();
            attribute.setName(data.name());
            boolean probe = allowed == null;
            if (probe)
            {
                attribute.setValueType(McoreFactory.eINSTANCE.createTypeDescription());
                service.addAttribute(form, attribute);
                allowed = allowedTypes(attribute, form, FormPackage.Literals.ABSTRACT_FORM_ATTRIBUTE__VALUE_TYPE);
            }
            TypeDescription type = convertType(data, allowed);
            if (type == null)
            {
                if (probe)
                    form.getAttributes().remove(attribute);
                continue;
            }
            attribute.setValueType(type);
            attribute.getTitle().putAll(data.title());
            attribute.setComment(data.comment());
            attribute.setFillChecking(data.fillChecking());
            if (!probe)
                service.addAttribute(form, attribute);
            inserted.add(attribute.getName());
        }
        return inserted;
    }

    private static TypeDescriptionInfoWithTypeInfo allowedTypes(EObject attribute, EObject owner, EReference feature)
    {
        TypeDescriptionInfoWithTypeInfo allowed =
            TypeProviderService.INSTANCE.getTypeDescriptionInfoWithTypeInfo(attribute, owner, feature, null);
        Global.tempLog(TOPIC, "type rules " + attribute.eClass().getName() + " available=" //$NON-NLS-1$ //$NON-NLS-2$
            + (allowed == null ? "null" : allowed.getTypeInfos().size())); //$NON-NLS-1$
        if (allowed == null)
            throw new IllegalStateException("Недоступен список допустимых типов EDT"); //$NON-NLS-1$
        return allowed;
    }

    private static TypeDescription convertType(AttributeData data, TypeDescriptionInfoWithTypeInfo allowed)
    {
        AttributeType source = data.type();
        if (source == null || source.types().isEmpty() && !allowed.isEmptyTypeEnable()
            || source.types().size() > 1 && !allowed.isCompositeTypeEnable())
            return null;
        TypeDescription result = EcoreUtil.copy(source.qualifiers());
        for (TypeKey key : source.types())
        {
            TypeInfo type = key.name() != null ? allowed.getTypeInfo(key.name(), key.typeSet()) : null;
            if (type == null || source.types().size() > 1
                && (type.isStrongSingle() || type.isSingle() && !allowed.isMixSingleEnable()))
            {
                Global.tempLog(TOPIC, "rejected type " + key + " for " + data.name()); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
            result.getTypes().add(type.getType());
        }
        return result;
    }

    private static String uniqueName(String base, Set<String> used)
    {
        String name = base;
        for (int suffix = 1; used.contains(name.toLowerCase(Locale.ROOT)); suffix++)
            name = base + suffix;
        return name;
    }

    private static boolean report(int requested, List<String> inserted)
    {
        Global.tempLog(TOPIC, "requested=" + requested + " inserted=" + inserted.size()); //$NON-NLS-1$ //$NON-NLS-2$
        if (requested > inserted.size())
            ToastNotification.show("Копирование реквизитов", //$NON-NLS-1$
                "Пропущено реквизитов с недопустимым типом: " + (requested - inserted.size())); //$NON-NLS-1$
        return !inserted.isEmpty();
    }

    private static boolean failure(RuntimeException e)
    {
        Global.tempLog(TOPIC, "copy failed: " + e); //$NON-NLS-1$
        Global.logError(TOPIC, "Копирование реквизитов", e); //$NON-NLS-1$
        ToastNotification.show("Копирование реквизитов", "Не удалось скопировать реквизиты"); //$NON-NLS-1$ //$NON-NLS-2$
        return false;
    }

    private static void selectFormAttributes(TreeViewer viewer, List<String> names, int attempt)
    {
        Tree tree = viewer.getTree();
        if (tree.isDisposed())
            return;
        tree.getDisplay().timerExec(100, () ->
        {
            if (tree.isDisposed())
                return;
            List<PropertyInfo> rows = new ArrayList<>();
            for (TreeItem item : tree.getItems())
                if (item.getData() instanceof PropertyInfo info && info.getSource() instanceof FormAttribute attribute
                    && names.contains(attribute.getName()))
                    rows.add(info);
            if (rows.size() == names.size() || attempt == 9)
            {
                if (!rows.isEmpty())
                    viewer.setSelection(new StructuredSelection(rows), true);
                Global.tempLog(TOPIC, "form selection rows=" + rows.size() + " expected=" + names.size()); //$NON-NLS-1$ //$NON-NLS-2$
            }
            else
                selectFormAttributes(viewer, names, attempt + 1);
        });
    }

    private record AttributeData(String name, Map<String, String> title, String comment, FillChecking fillChecking,
        AttributeType type)
    {
    }

    private record AttributeType(List<TypeKey> types, TypeDescription qualifiers)
    {
    }

    private record TypeKey(String name, boolean typeSet)
    {
    }

    private static final class MetadataServices extends MdExecutableExtensionFactory
    {
        static boolean canEdit(EObject model)
        {
            return new MetadataServices().getInjector().getInstance(IModelEditingSupport.class)
                .canEdit(model, EditingMode.DIRECT);
        }
    }

    private static final class FormClipboard extends ByteArrayTransfer
    {
        private static final String NAME = "tormozit.formAttributeClipboard"; //$NON-NLS-1$
        private static final int TYPE = registerType(NAME);
        private static final FormClipboard INSTANCE = new FormClipboard();

        @Override protected int[] getTypeIds() { return new int[] { TYPE }; }
        @Override protected String[] getTypeNames() { return new String[] { NAME }; }
    }

    private static final class PasteHandler extends AbstractHandler
    {
        private final Tree tree;
        private final IHandlerService service;
        private final IActionBars bars;
        private final String location;
        private final Supplier<List<AttributeData>> clipboard;
        private final Consumer<List<AttributeData>> paste;
        private final IAction action = new Action()
        {
            @Override
            public void run()
            {
                try
                {
                    execute(null);
                }
                catch (ExecutionException e)
                {
                    failure(new IllegalStateException(e));
                }
            }
        };
        private IAction originalPaste;
        private IHandlerActivation activation;

        PasteHandler(Tree tree, IWorkbenchPartSite site, String location, Supplier<List<AttributeData>> clipboard,
            Consumer<List<AttributeData>> paste)
        {
            this.tree = tree;
            this.service = site != null ? site.getService(IHandlerService.class) : null;
            this.bars = site instanceof IEditorSite editor ? editor.getActionBars()
                : site instanceof IViewSite view ? view.getActionBars() : null;
            this.location = location;
            this.clipboard = clipboard;
            this.paste = paste;
        }

        void install()
        {
            Global.tempLog(TOPIC, location + " install paste handler service=" + (service != null) //$NON-NLS-1$
                + " action bars=" + (bars != null)); //$NON-NLS-1$
            if (service == null)
                return;
            tree.addListener(SWT.FocusIn, event -> activate());
            tree.addListener(SWT.FocusOut, event -> deactivate());
            tree.addDisposeListener(event -> deactivate());
            if (tree.isFocusControl())
                activate();
        }

        private void activate()
        {
            List<AttributeData> values = clipboard.get();
            Global.tempLog(TOPIC, location + " paste focus clipboard count=" + values.size()); //$NON-NLS-1$
            if (activation == null && !values.isEmpty())
            {
                activation = service.activateHandler(PASTE, this);
                if (bars != null)
                {
                    originalPaste = bars.getGlobalActionHandler(ActionFactory.PASTE.getId());
                    bars.setGlobalActionHandler(ActionFactory.PASTE.getId(), action);
                    bars.updateActionBars();
                }
            }
        }

        private void deactivate()
        {
            if (activation != null)
            {
                service.deactivateHandler(activation);
                activation = null;
            }
            if (bars != null && bars.getGlobalActionHandler(ActionFactory.PASTE.getId()) == action)
            {
                bars.setGlobalActionHandler(ActionFactory.PASTE.getId(), originalPaste);
                bars.updateActionBars();
            }
            originalPaste = null;
        }

        @Override
        public Object execute(ExecutionEvent event) throws ExecutionException
        {
            List<AttributeData> values = clipboard.get();
            Global.tempLog(TOPIC, location + " paste command clipboard count=" + values.size()); //$NON-NLS-1$
            if (!values.isEmpty())
                paste.accept(values);
            else
            {
                deactivate();
                try
                {
                    service.executeCommand(PASTE, event != null
                        && event.getTrigger() instanceof org.eclipse.swt.widgets.Event trigger
                        ? trigger : null);
                }
                catch (org.eclipse.core.commands.NotHandledException | org.eclipse.core.commands.NotEnabledException
                    | org.eclipse.core.commands.common.NotDefinedException e)
                {
                    Global.tempLog(TOPIC, "fallback paste unavailable: " + e); //$NON-NLS-1$
                }
            }
            return null;
        }
    }
}
