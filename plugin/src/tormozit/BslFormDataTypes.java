package tormozit;

import java.lang.instrument.ClassFileTransformer;
import java.lang.ref.WeakReference;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.internal.text.html.HTMLPrinter;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.ui.editor.hover.IEObjectHoverProvider;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.md.resource.MdTypeUtil;

/** Основа типов данных настоящих форм EDT и виртуальных реквизитов из комментариев. */
public final class BslFormDataTypes
{
    private static final String CONVERTER =
        "com._1c.g5.v8.dt.internal.platform.core.uconverter.UObjectConverterServiceProvider"; //$NON-NLS-1$
    private static final String DOCUMENTATION =
        "com._1c.g5.v8.dt.internal.bsl.ui.documentation.BslDocumentationProvider"; //$NON-NLS-1$
    private static final String PAGE_UTIL =
        "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PageUtil"; //$NON-NLS-1$
    private static final String SELF = "tormozit/BslFormDataTypes"; //$NON-NLS-1$
    private static final String ITEM = "Lcom/_1c/g5/v8/dt/mcore/TypeItem;"; //$NON-NLS-1$
    private static final String BASE_ATTRIBUTE = "data-comfort-form-base"; //$NON-NLS-1$
    private static final Pattern BASE_TYPE = Pattern.compile(BASE_ATTRIBUTE + "=\"([^\"]+)\""); //$NON-NLS-1$
    /** Именованные двойники составных типов: у них есть коды документации. */
    private static final Map<String, String> DOCUMENTATION_TWINS =
        Map.of("ReportObject", "ReportObjectReportName"); //$NON-NLS-1$ //$NON-NLS-2$
    private static final AtomicBoolean weavingInstalled = new AtomicBoolean();
    private static final AtomicBoolean transformerInstalled = new AtomicBoolean();
    // Значения содержат только строки, не удерживают модель проекта через слабый ключ.
    private static final Map<TypeItem, List<Origin>> ORIGINS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, List<Origin>> REFERENCES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, String> FORM_REFERENCES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, CommonModuleReference> COMMON_MODULE_REFERENCES =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Property, Property> PROPERTY_DOCUMENTATION = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<TypeItem, List<TypeItem>> CONTENT_TYPES = Collections.synchronizedMap(new WeakHashMap<>());

    private record Origin(String typeName, String label) {}

    private record CommonModuleReference(String label, WeakReference<CommonModule> module) {}

    private BslFormDataTypes() {}

    static void installWeavingHook()
    {
        if (!weavingInstalled.compareAndSet(false, true))
            return;
        System.getProperties().put("tormozit.formData.convert", //$NON-NLS-1$
            (java.util.function.Function<Object[], Object>) args -> afterConvert((TypeItem)args[0], (TypeItem)args[1]));
        System.getProperties().put("tormozit.formData.reference", //$NON-NLS-1$
            (java.util.function.Function<Object[], Object>) args -> afterReference(args[0], (TypeItem)args[1], (Resource)args[2]));
        System.getProperties().put("tormozit.formData.html", //$NON-NLS-1$
            (java.util.function.Function<Object[], Object>) args -> afterReferenceHtml((String)args[0], args[1]));
        System.getProperties().put("tormozit.formData.property", //$NON-NLS-1$
            (java.util.function.Function<Object[], Object>) args -> documentationProperty((Property)args[0],
                args.length > 1 ? (EObject)args[1] : null));
        if (earlyWeavingActive())
            return;
        var bundle = FrameworkUtil.getBundle(BslFormDataTypes.class);
        var context = bundle == null ? null : bundle.getBundleContext();
        if (context != null)
            context.registerService(WeavingHook.class, new PresentationWeavingHook(), null);
    }

    static void install()
    {
        if (earlyWeavingActive())
            return;
        if (transformerInstalled.get())
            return;
        if (BslDocCommentDescriptionFix.registerExtraTransformer(new PresentationTransformer(),
            CONVERTER, DOCUMENTATION, PAGE_UTIL))
            transformerInstalled.set(true);
    }

    static boolean earlyWeavingActive()
    {
        return Boolean.TRUE.equals(System.getProperties().get("tormozit.formData.early")); //$NON-NLS-1$
    }

    /** Строка списка использует типы Property напрямую, без HTML-провайдера EDT. */
    static String decorateProposal(String display, Object info)
    {
        if (info instanceof com._1c.g5.v8.dt.bsl.model.FeatureEntry entry)
            return decorateProposal(display, entry.getFeature());
        if (info instanceof com._1c.g5.v8.dt.bsl.model.ProposalElement element)
        {
            String result = display;
            for (EObject member : element.getList())
                result = decorateProposal(result, member);
            return result;
        }
        if (display == null || !(info instanceof com._1c.g5.v8.dt.mcore.Property property))
            return display;
        try
        {
            String result = withRecordKeyType(display, property);
            Map<String, String> contents = contentLabels(property, null);
            for (TypeItem type : property.getTypes())
            {
                if (type == null || type.eIsProxy())
                    continue;
                String content = contents.get(McoreUtil.getTypeName(type));
                if (content != null)
                    for (String base : new String[] {McoreUtil.getTypeName(type), McoreUtil.getTypeNameRu(type)})
                        if (base != null && !base.isBlank())
                            result = result.replace(base + ">", base + ": " + content + ">") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                .replace(base + ",", base + ": " + content + ","); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                TypeItem shown = FormItemTypes.displayType(type);
                if (shown != type)
                {
                    String base = McoreUtil.getTypeNameRu(type);
                    String extension = McoreUtil.getTypeNameRu(shown);
                    if (base != null && extension != null)
                        result = result.replace(base + ">", extension + ">") //$NON-NLS-1$ //$NON-NLS-2$
                            .replace(base + ",", extension + ",") //$NON-NLS-1$ //$NON-NLS-2$
                            .replace(base + " |", extension + " |"); //$NON-NLS-1$ //$NON-NLS-2$
                }
                String form = BslFormTypePresentation.text(type);
                if (form != null)
                {
                    String name = McoreUtil.getTypeNameRu(type);
                    if (name != null && !name.isBlank())
                        result = result.replace(name + ">", form + ">") //$NON-NLS-1$ //$NON-NLS-2$
                            .replace(name + ",", form + ","); //$NON-NLS-1$ //$NON-NLS-2$
                }
                if (!isFormData(type))
                    continue;
                List<Origin> origins = origins(type);
                if (origins.isEmpty())
                    continue;
                String name = McoreUtil.getTypeNameRu(type);
                if (name == null || name.isBlank())
                    continue;
                String suffix = String.join(", ", origins.stream().map(Origin::label).toList()); //$NON-NLS-1$
                result = result.replace(name + ">", name + ": " + suffix + ">") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    .replace(name + ",", name + ": " + suffix + ","); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            }
            return result;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return display;
        }
    }

    /**
     * Строка списка читает типы свойства как есть. У «Ключ» и «ЗначениеКопирования»
     * там запись регистра; в подписи её имя заменяется именем ключа записи.
     */
    private static String withRecordKeyType(String display, Property property)
    {
        Object types = property.getTypes();
        Object corrected = DynamicFeatureAccessComputerHook.correctInformationRegisterKeyType(types, property.getName());
        if (corrected == types)
            corrected = DynamicFeatureAccessComputerHook.correctInformationRegisterKeyType(types, property.getNameRu());
        if (!(corrected instanceof List<?> list) || corrected == types || !(types instanceof List<?> original))
            return display;
        TypeItem dropped = null;
        for (Object item : original)
            if (item instanceof TypeItem type && !list.contains(type))
            {
                dropped = type;
                break;
            }
        TypeItem added = null;
        for (Object item : list)
            if (item instanceof TypeItem type && !original.contains(type))
            {
                added = type;
                break;
            }
        if (dropped == null || added == null)
            return display;
        display = replaceTypeName(display, McoreUtil.getTypeNameRu(dropped), McoreUtil.getTypeNameRu(added));
        return replaceTypeName(display, McoreUtil.getTypeName(dropped), McoreUtil.getTypeName(added));
    }

    private static String replaceTypeName(String display, String from, String to)
    {
        if (from == null || to == null || from.isBlank() || from.equals(to))
            return display;
        return display.replace(from, to);
    }

    /** Результат штатного конвертера: связь фиксируется и для натуральных форм, включая вложенные типы. */
    public static TypeItem afterConvert(TypeItem result, TypeItem source)
    {
        try
        {
            if (!isFormData(result) || source == null)
                return result;
            rememberPropertyDocumentation(result, List.of(source));
            Origin origin = origin(source);
            if (origin != null)
                ORIGINS.put(result, List.of(origin));
        }
        catch (RuntimeException | LinkageError failure)
        {
        }
        return result;
    }

    private static boolean isFormData(TypeItem type)
    {
        String name = type == null ? null : McoreUtil.getTypeName(type);
        return name != null && name.startsWith("FormData"); //$NON-NLS-1$
    }

    private static Origin origin(TypeItem source)
    {
        if (source == null || source.eIsProxy() || MdTypeUtil.getTypeProducer(source) == null)
            return null;
        String typeName = McoreUtil.getTypeName(source);
        if (typeName == null || typeName.isBlank())
            return null;
        String label = McoreUtil.getTypeNameRu(source);
        return new Origin(typeName, label == null || label.isBlank() ? typeName : label);
    }

    /** Слияние и перенос контекстов не должны терять порождающие объекты. */
    static void inheritOrigins(TypeItem target, List<? extends TypeItem> sources)
    {
        BslFormTypePresentation.inherit(target, sources);
        if (!isFormData(target))
            return;
        rememberPropertyDocumentation(target, sources);
        LinkedHashSet<Origin> origins = new LinkedHashSet<>();
        for (TypeItem source : sources)
            origins.addAll(origins(source));
        if (!origins.isEmpty())
            ORIGINS.put(target, List.copyOf(origins));
    }

    /** Клону свойства нужна документация исходного владельца, а не FormDataStructure с code=-1. */
    private static void rememberPropertyDocumentation(TypeItem target, List<? extends TypeItem> sources)
    {
        if (!(target instanceof com._1c.g5.v8.dt.mcore.Type converted) || converted.getContextDef() == null)
            return;
        Map<String, Property> originals = new java.util.LinkedHashMap<>();
        for (TypeItem source : sources)
            if (source instanceof com._1c.g5.v8.dt.mcore.Type type && type.getContextDef() != null)
                for (Property property : type.getContextDef().allProperties())
                    originals.putIfAbsent(property.getName(), PROPERTY_DOCUMENTATION.getOrDefault(property, property));
        for (Property property : converted.getContextDef().getProperties())
        {
            Property original = originals.get(property.getName());
            if (!(property instanceof DerivedProperty) && original != null && original != property)
            {
                PROPERTY_DOCUMENTATION.put(property, original);
            }
        }
    }

    /** Обе подсказки и синтакс-помощник строят платформенную страницу через этот Property. */
    public static Property documentationProperty(Property property)
    {
        return documentationProperty(property, null);
    }

    /** Копии только для документации: рассчитанный тип и исходная модель не меняются. */
    public static Property documentationProperty(Property property, EObject context)
    {
        Property original = PROPERTY_DOCUMENTATION.getOrDefault(property, property);
        Property lineNumber = formCollectionLineNumberDocumentation(original, context);
        if (lineNumber != null)
            original = lineNumber;
        if (original.getCode() == -1)
        {
            Property resolved = original == property
                ? formAttributeDocumentationProperty(property, context) : original;
            if (resolved == original || resolved == null)
                resolved = codedTwinDocumentationProperty(original, context);
            if (resolved != null)
                original = resolved;
        }
        Map<String, List<TypeItem>> contents = contentTypes(original, context);
        if (contents.isEmpty())
            return recordKeyDocumentation(original);
        Property copy = org.eclipse.xtext.EcoreUtil2.cloneWithProxies(original);
        var container = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createTypeContainerRef();
        for (TypeItem item : original.getTypes())
        {
            List<TypeItem> content = contents.get(McoreUtil.getTypeName(item));
            if (content == null)
                container.getTypes().add(item);
            else
            {
                TypeItem shown = org.eclipse.xtext.EcoreUtil2.cloneWithProxies(item);
                CONTENT_TYPES.put(shown, content);
                container.getTypes().add(shown);
            }
        }
        copy.setTypeContainer(container);
        return recordKeyDocumentation(copy);
    }

    /** Свойство с кодом -1 до этого шага подменяется близнецом, у которого тип записи ещё старый. */
    private static Property recordKeyDocumentation(Property property)
    {
        Property replaced = DynamicFeatureAccessComputerHook.propertyWithRecordKey(property);
        return replaced == null ? property : replaced;
    }

    /**
     * {@code НомерСтроки} на клоне {@code ДанныеФормыЭлементКоллекции} хранит код 3005 свойства
     * {@code СтрокаТабличнойЧасти}, а тип-владелец — 1629. Страница документации есть только у
     * пары 271+3005 ({@code 00060O00271A03005} в 8.3.27, {@code 00063O00271A03005} в 8.5.1).
     * Подсказки берут свойство платформенного типа {@code LineOfATabularSection}.
     */
    private static Property formCollectionLineNumberDocumentation(Property property, EObject context)
    {
        if (property.getCode() != 3005 || !"LineNumber".equals(property.getName())) //$NON-NLS-1$
            return null;
        var owner = org.eclipse.xtext.EcoreUtil2.getContainerOfType(property,
            com._1c.g5.v8.dt.mcore.Type.class);
        if (owner == null || !"FormDataCollectionItem".equals(owner.getName())) //$NON-NLS-1$
            return null;
        try
        {
            Object provider = BslSyntaxAssist.documentationProvider();
            Object resource = context != null && context.eResource() != null ? context.eResource()
                : property.eResource();
            if (provider == null || resource == null)
                return null;
            Object template = Global.invoke(provider, "getTypeItemByName", "LineOfATabularSection", resource); //$NON-NLS-1$ //$NON-NLS-2$
            if (template instanceof EObject object && object.eIsProxy())
                template = EcoreUtil.resolve(object, (Resource)resource);
            if (!(template instanceof com._1c.g5.v8.dt.mcore.Type line) || line.getContextDef() == null
                || line.getCode() <= 0)
                return null;
            for (Property candidate : line.getContextDef().allProperties())
            {
                if (candidate.getCode() != 3005 || !"LineNumber".equals(candidate.getName())) //$NON-NLS-1$
                    continue;
                PROPERTY_DOCUMENTATION.put(property, candidate);
                return candidate;
            }
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Остаётся штатная страница: подстановка только улучшает её.
        }
        return null;
    }

    /**
     * Составной платформенный тип ({@code ReportObject} — ОтчетОбъект) собственных кодов
     * документации не имеет: они у его именованного двойника ({@code ReportObjectReportName} —
     * ОтчетОбъектИмяОтчета). Свойство двойника с тем же именем и есть страница документации.
     */
    private static Property codedTwinDocumentationProperty(Property property, EObject context)
    {
        try
        {
            var owner = org.eclipse.xtext.EcoreUtil2.getContainerOfType(property,
                com._1c.g5.v8.dt.mcore.Type.class);
            String twinName = owner != null && owner.getCode() == -1
                ? DOCUMENTATION_TWINS.get(owner.getName()) : null;
            if (twinName == null)
                return null;
            Object provider = BslSyntaxAssist.documentationProvider();
            Object resource = context != null && context.eResource() != null ? context.eResource()
                : property.eResource();
            if (provider == null || resource == null)
                return null;
            Object template = Global.invoke(provider, "getTypeItemByName", twinName, resource); //$NON-NLS-1$
            if (template instanceof EObject object && object.eIsProxy())
                template = EcoreUtil.resolve(object, (Resource)resource);
            if (!(template instanceof com._1c.g5.v8.dt.mcore.Type twin) || twin.getContextDef() == null
                || twin.getCode() <= 0)
                return null;
            for (Property candidate : twin.getContextDef().allProperties())
            {
                if (candidate.getCode() == -1 || !java.util.Objects.equals(property.getName(), candidate.getName()))
                    continue;
                PROPERTY_DOCUMENTATION.put(property, candidate);
                return candidate;
            }
        }
        catch (RuntimeException | LinkageError failure)
        {
            // Остаётся штатная страница: подстановка только улучшает её.
        }
        return null;
    }

    /** Сохранённый контекст настоящей формы мог быть рассчитан до установки хука конвертера. */
    private static Property formAttributeDocumentationProperty(Property property, EObject context)
    {
        var owner = org.eclipse.xtext.EcoreUtil2.getContainerOfType(property,
            com._1c.g5.v8.dt.mcore.Type.class);
        if (!isFormData(owner))
            return property;
        EObject container = owner.eContainer();
        if (container == null || !(container.eContainer() instanceof DerivedProperty formProperty))
            return property;
        EObject source = formProperty.getSource();
        if (source != null && source.eIsProxy())
            source = EcoreUtil.resolve(source, formProperty);
        if (!(source instanceof FormAttribute attribute) || attribute.getValueType() == null)
            return property;
        Property original = null;
        for (TypeItem declared : attribute.getValueType().getTypes())
        {
            TypeItem resolved = (TypeItem)EcoreUtil.resolve(declared, attribute);
            List<? extends TypeItem> types = resolved instanceof com._1c.g5.v8.dt.mcore.TypeSet set
                ? set.getBaseTypes() : List.of(resolved);
            for (TypeItem item : types)
            {
                TypeItem resolvedType = (TypeItem)EcoreUtil.resolve(item, attribute);
                // ReportObject.type не содержит кодов документации; они в ReportObjectReportName.type
                // той же версии платформы (проверено в platform-v8327).
                if (resolvedType instanceof com._1c.g5.v8.dt.mcore.Type base
                    && base.getCode() == -1 && "ReportObject".equals(base.getName())) //$NON-NLS-1$
                {
                    Object template = Global.invoke(BslSyntaxAssist.documentationProvider(),
                        "getTypeItemByName", "ReportObjectReportName", //$NON-NLS-1$ //$NON-NLS-2$
                        context != null && context.eResource() != null ? context.eResource() : attribute.eResource());
                    if (template instanceof TypeItem templateType)
                        resolvedType = (TypeItem)EcoreUtil.resolve(templateType, attribute);
                }
                if (!(resolvedType instanceof com._1c.g5.v8.dt.mcore.Type type)
                    || type.eIsProxy() || type.getContextDef() == null)
                    continue;
                for (Property candidate : type.getContextDef().allProperties())
                {
                    if (candidate.getCode() == -1 || !java.util.Objects.equals(property.getName(), candidate.getName()))
                        continue;
                    if (original != null && original != candidate)
                        return property;
                    original = candidate;
                }
            }
        }
        if (original == null)
            return property;
        PROPERTY_DOCUMENTATION.put(property, original);
        return original;
    }

    private static Map<String, String> contentLabels(Property property, EObject context)
    {
        Map<String, String> labels = new java.util.HashMap<>();
        contentTypes(property, context).forEach((name, contents) -> {
            List<String> names = new ArrayList<>();
            for (TypeItem content : contents)
            {
                String label = McoreUtil.getTypeNameRu(content);
                if (label == null || label.isBlank())
                    label = McoreUtil.getTypeName(content);
                if (label != null && !label.isBlank() && !names.contains(label))
                    names.add(label);
            }
            if (!names.isEmpty())
                labels.put(name, String.join(" | ", names)); //$NON-NLS-1$
        });
        return labels;
    }

    private static Map<String, List<TypeItem>> contentTypes(Property property, EObject context)
    {
        if (!(property instanceof DerivedProperty derived) || derived.getSource() == null)
            return Map.of();
        try
        {
            EObject source = derived.getSource();
            if (source.eIsProxy())
                source = EcoreUtil.resolve(source, context != null ? context : property);
            if (!(source instanceof com._1c.g5.v8.dt.metadata.mdclass.BasicFeature))
                return Map.of();
            Map<String, List<TypeItem>> result = new java.util.HashMap<>();
            for (String name : List.of("ValueStorage", "String")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                var content = BslInvocationTypeRules.metadataContentTypes(source, name, context);
                if (!content.isEmpty())
                    result.put(name, content);
            }
            return result;
        }
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return Map.of();
        }
    }

    private static List<Origin> origins(TypeItem type)
    {
        List<Origin> stored = ORIGINS.get(type);
        if (stored != null)
            return stored;
        // Штатная модель формы, рассчитанная до установки хука: тип принадлежит
        // DerivedProperty, source которого FormImplicitRefInferrer заполняет FormAttribute.
        EObject container = type.eContainer();
        if (container != null && container.eContainer() instanceof DerivedProperty property
            && property.getSource() instanceof FormAttribute attribute && attribute.getValueType() != null
            && attribute.getValueType().getTypes().size() == 1)
        {
            TypeItem source = attribute.getValueType().getTypes().get(0);
            source = (TypeItem)EcoreUtil.resolve(source, attribute);
            Origin origin = origin(source);
            if (origin != null)
                return List.of(origin);
        }
        return List.of();
    }

    /** Общий провайдер обеих подсказок: исходный IPageReference остаётся штатным. */
    public static Object afterReference(Object reference, TypeItem type, Resource resource)
    {
        try
        {
            if (reference != null && type != null)
            {
                List<TypeItem> content = CONTENT_TYPES.get(type);
                if (content != null)
                    return contentReference(reference, type, content, resource);
                TypeItem resolved = (TypeItem)EcoreUtil.resolve(type, resource);
                // EDT здесь подменяет тип DerivedProperty общей платформенной ссылкой CommonModule.
                // Сохраняем source до потери конкретного модуля; путь подтверждён в EDT BslDocumentationProvider.
                EObject container = resolved.eContainer();
                CommonModule module = container != null && container.eContainer() instanceof DerivedProperty property
                    && property.getSource() instanceof CommonModule source ? source : null;
                String typeName = McoreUtil.getTypeName(resolved);
                String russianName = McoreUtil.getTypeNameRu(resolved);
                String label = module != null ? "ОбщийМодуль." + module.getName() //$NON-NLS-1$
                    : MdTypeMapping.commonModuleTypeName(typeName, russianName);
                if (label != null)
                {
                    COMMON_MODULE_REFERENCES.put(reference, new CommonModuleReference(label, new WeakReference<>(module)));
                    return reference;
                }
                String form = BslFormTypePresentation.html(resolved);
                if (form != null)
                {
                    FORM_REFERENCES.put(reference, form);
                    return reference;
                }
                TypeItem shown = FormItemTypes.displayType(resolved);
                if (shown != resolved)
                {
                    // Тот же провайдер даёт и имя, и действующую ссылку на страницу расширения.
                    var services = resource != null ? IResourceServiceProvider.Registry.INSTANCE
                        .getResourceServiceProvider(resource.getURI()) : null;
                    var hover = services != null ? services.get(IEObjectHoverProvider.class) : null;
                    Object provider = Global.getField(hover, "documentationProvider"); //$NON-NLS-1$
                    Object version = Global.invoke(provider, "getVersion", resolved); //$NON-NLS-1$
                    Object specialized = Global.invoke(provider, "convertTypeItemToReference", //$NON-NLS-1$
                        shown, resource, true, version, false);
                    if (specialized != null)
                        return specialized;
                    String name = McoreUtil.getTypeNameRu(shown);
                    if (name != null)
                        FORM_REFERENCES.put(reference, HTMLPrinter.convertToHTMLContent(name));
                }
                if (isFormData(resolved))
                {
                    List<Origin> origins = origins(resolved);
                    if (!origins.isEmpty())
                        REFERENCES.put(reference, origins);
                }
            }
        }
        catch (RuntimeException | LinkageError failure)
        {
        }
        return reference;
    }

    /** Как у массива с элементами: две штатные ссылки в PlatformReference без внешней ссылки. */
    private static Object contentReference(Object reference, TypeItem base, List<TypeItem> contents, Resource resource)
    {
        try
        {
            // Конструктор и поля подтверждены в bsl-ui/PlatformReference.content-type.javap.txt.
            Class<?> referenceClass = reference.getClass();
            if (!referenceClass.getName().equals(
                "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PlatformReference")) //$NON-NLS-1$
            {
                return reference;
            }
            String first = (String)Global.getField(reference, "firstName"); //$NON-NLS-1$
            Object provider = BslSyntaxAssist.documentationProvider();
            EObject context = resource != null && !resource.getContents().isEmpty()
                ? resource.getContents().get(0) : contents.get(0);
            Object version = Global.invoke(provider, "getVersion", context); //$NON-NLS-1$
            boolean russian = !java.util.Objects.equals(first, McoreUtil.getTypeName(base));
            List<String> links = new ArrayList<>();
            for (TypeItem content : contents)
            {
                Object nested = Global.invoke(provider, "convertTypeItemToReference", //$NON-NLS-1$
                    content, resource, Boolean.valueOf(russian), version, Boolean.FALSE);
                if (nested != null)
                {
                    String html = BslStructureInsertCommentTypes.typeReferenceHtml(nested);
                    if (!links.contains(html))
                        links.add(html);
                }
            }
            if (links.isEmpty())
                return reference;
            String shown = BslStructureInsertCommentTypes.typeReferenceHtml(reference) + ": " //$NON-NLS-1$
                + String.join(" | ", links); //$NON-NLS-1$
            Object result = referenceClass.getConstructor(String.class, String.class, String.class)
                .newInstance(null, shown, null);
            return result;
        }
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (Exception failure)
        {
            return reference;
        }
    }

    /** После штатного anchor, чтобы имя метаданного получило отдельную ссылку. */
    public static String afterReferenceHtml(String html, Object reference)
    {
        String commonModule = html != null ? commonModuleReferenceHtml(reference) : null;
        if (commonModule != null)
            return commonModule;
        String form = FORM_REFERENCES.get(reference);
        if (html != null && form != null)
            return form;
        List<Origin> origins = REFERENCES.get(reference);
        if (html == null || origins == null || origins.isEmpty())
            return html;
        StringBuilder result = new StringBuilder(html).append(": "); //$NON-NLS-1$
        for (int index = 0; index < origins.size(); index++)
        {
            if (index > 0)
                result.append(", "); //$NON-NLS-1$
            Origin origin = origins.get(index);
            result.append("<a href=\"#\" ").append(BASE_ATTRIBUTE).append("=\"") //$NON-NLS-1$ //$NON-NLS-2$
                .append(HTMLPrinter.convertToHTMLContent(origin.typeName())).append("\">") //$NON-NLS-1$
                .append(HTMLPrinter.convertToHTMLContent(origin.label())).append("</a>"); //$NON-NLS-1$
        }
        return result.toString();
    }

    /** Подсказка параметров читает те же сведения, когда сама формирует HTML из ссылки EDT. */
    static String commonModuleReferenceHtml(Object reference)
    {
        CommonModuleReference presentation = COMMON_MODULE_REFERENCES.get(reference);
        if (presentation == null)
            return null;
        CommonModule module = presentation.module().get();
        return module != null ? MetadataTypeMenu.commonModuleReference(module)
            : HTMLPrinter.convertToHTMLContent(presentation.label());
    }

    /** Имя исходного типа для штатного перехода к метаданному в MetadataTypeMenu. */
    static String baseTypeName(String anchor)
    {
        var matcher = BASE_TYPE.matcher(anchor);
        return matcher.find() ? matcher.group(1) : null;
    }

    static byte[] transform(String className, byte[] bytes)
    {
        if (!CONVERTER.equals(className) && !DOCUMENTATION.equals(className) && !PAGE_UTIL.equals(className))
            return null;
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                Type[] args = Type.getArgumentTypes(descriptor);
                boolean convert = CONVERTER.equals(className) && "convert".equals(name) //$NON-NLS-1$
                    && args.length >= 3 && ITEM.equals(args[0].getDescriptor())
                    && ITEM.equals(Type.getReturnType(descriptor).getDescriptor());
                boolean reference = DOCUMENTATION.equals(className) && "convertTypeItemToReference".equals(name) //$NON-NLS-1$
                    && args.length == 5 && ITEM.equals(args[0].getDescriptor());
                boolean html = PAGE_UTIL.equals(className) && ("generateReferenceFullHtml".equals(name) //$NON-NLS-1$
                    || "generateReferenceShortHtml".equals(name)) && args.length == 2; //$NON-NLS-1$
                boolean property = DOCUMENTATION.equals(className) && "getDocByProperty".equals(name) //$NON-NLS-1$
                    && descriptor.startsWith("(Lcom/_1c/g5/v8/dt/mcore/Property;"); //$NON-NLS-1$
                if (visitor == null || !(convert || reference || html || property))
                    return visitor;
                return new MethodVisitor(Opcodes.ASM9, visitor)
                {
                    @Override
                    public void visitCode()
                    {
                        super.visitCode();
                        if (property)
                        {
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 3);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF, "documentationProperty", //$NON-NLS-1$
                                "(Lcom/_1c/g5/v8/dt/mcore/Property;Lorg/eclipse/emf/ecore/EObject;)Lcom/_1c/g5/v8/dt/mcore/Property;", false); //$NON-NLS-1$
                            visitVarInsn(Opcodes.ASTORE, 1);
                            touched.set(true);
                        }
                    }

                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN && !property)
                        {
                            if (convert)
                            {
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF, "afterConvert", //$NON-NLS-1$
                                    "(" + ITEM + ITEM + ")" + ITEM, false); //$NON-NLS-1$ //$NON-NLS-2$
                            }
                            else if (reference)
                            {
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitVarInsn(Opcodes.ALOAD, 2);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF, "afterReference", //$NON-NLS-1$
                                    "(Ljava/lang/Object;" + ITEM + "Lorg/eclipse/emf/ecore/resource/Resource;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$
                                visitTypeInsn(Opcodes.CHECKCAST, Type.getReturnType(descriptor).getInternalName());
                            }
                            else
                            {
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF, "afterReferenceHtml", //$NON-NLS-1$
                                    "(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;", false); //$NON-NLS-1$
                            }
                            touched.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static final class PresentationWeavingHook implements WeavingHook
    {
        @Override
        public void weave(WovenClass woven)
        {
            if (woven.getState() != WovenClass.TRANSFORMING)
                return;
            byte[] bytes = transform(woven.getClassName(), woven.getBytes());
            if (bytes != null)
            {
                woven.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                woven.setBytes(bytes);
            }
        }
    }

    private static final class PresentationTransformer implements ClassFileTransformer
    {
        @Override
        public byte[] transform(ClassLoader loader, String name, Class<?> redefined,
            ProtectionDomain domain, byte[] bytes)
        {
            return name == null ? null : BslFormDataTypes.transform(name.replace('/', '.'), bytes);
        }
    }
}
