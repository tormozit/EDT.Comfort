package tormozit;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.search.ui.NewSearchUI;
import org.eclipse.swt.widgets.Display;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.form.model.DataPath;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormPackage;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.metadata.mdclass.Constant;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.refactoring.core.IBmRefactoringOperation;
import com._1c.g5.v8.dt.refactoring.core.IDeleteRefactoringContributor;
import com._1c.g5.v8.dt.refactoring.core.RefactoringOperationDescriptor;
import com._1c.g5.v8.dt.refactoring.core.RefactoringSettings;
import com._1c.g5.v8.dt.refactoring.core.RefactoringStatus;
import com._1c.g5.v8.dt.compare.datasource.IComparisonDataSource;
import com._1c.g5.v8.dt.rights.model.RightsPackage;

/** Сохранённые ссылки метаданных: общий анализатор проверки и поиска по проекту. */
public final class MdReferenceSupport
{
    public record BrokenReference(EObject owner, EReference feature, int index, EObject target) {}
    /** В результатах не сохраняются объекты завершённой BM-транзакции. */
    public record Location(URI owner, EClass ownerClass, String feature, URI root, EClass rootClass,
        String containmentPath)
    {
        public Location(URI owner, EClass ownerClass, String feature)
        {
            this(owner, ownerClass, feature, null, null, null);
        }
    }

    private static Location locationOf(EObject owner, EReference feature)
    {
        EObject root = EcoreUtil.getRootContainer(owner);
        String path = EcoreUtil.getRelativeURIFragmentPath(root, owner);
        Global.tempLog("broken-links-project", "location path validation root=" + EcoreUtil.getURI(root)
            + " path=" + path + " ownerClass=" + owner.eClass().getName());
        if (resolveContainment(root, path) != owner)
            throw new IllegalStateException("Не удалось проверить путь свойства " + feature.getName());
        Global.tempLog("broken-links-project", "location root=" + EcoreUtil.getURI(root) + " path=" + path
            + " owner=" + EcoreUtil.getURI(owner));
        return new Location(EcoreUtil.getURI(owner), owner.eClass(), feature.getName(),
            EcoreUtil.getURI(root), root.eClass(), path);
    }

    /** Пустой относительный путь обозначает сам корень, а не URI-сегмент. */
    private static EObject resolveContainment(EObject root, String path)
    {
        return path.isEmpty() ? root : EcoreUtil.getEObject(root, path);
    }

    private static EObject resolveLocation(IBmTransaction transaction, Location location)
    {
        if (location.root() == null)
            return transaction.getObjectByUri(location.owner());
        EObject root = transaction.getObjectByUri(location.root());
        return root != null && !root.eIsProxy() ? resolveContainment(root, location.containmentPath()) : null;
    }

    private static final Map<EClass, List<EReference>> FEATURES = new ConcurrentHashMap<>();

    public static List<EReference> features(EClass type)
    {
        return FEATURES.computeIfAbsent(type, key -> key.getEAllReferences().stream().filter(reference ->
        {
            if (reference.isContainment() || reference.isContainer() || reference.isDerived()
                || reference.isTransient() || reference.isVolatile())
                return false;
            EClass target = reference.getEReferenceType();
            return target == EcorePackage.Literals.EOBJECT || related(target, MdClassPackage.Literals.MD_OBJECT)
                || related(target, McorePackage.Literals.TYPE_ITEM) || related(target, McorePackage.Literals.PICTURE)
                || related(target, McorePackage.Literals.COLOR) || related(target, McorePackage.Literals.FONT)
                || related(target, McorePackage.Literals.BORDER) || related(target, McorePackage.Literals.COMMAND)
                || related(target, McorePackage.Literals.COMMAND_GROUP);
        }).toList());
    }

    private static boolean related(EClass a, EClass b) { return a.isSuperTypeOf(b) || b.isSuperTypeOf(a); }

    public static List<EClass> referenceClasses()
    {
        return ModelClasses.CLASSES.stream().filter(type -> !type.isAbstract() && !features(type).isEmpty()).toList();
    }

    private static final class ModelClasses
    {
        static final List<EClass> CLASSES = modelClasses();
    }

    private static final class CheckScopes
    {
        static final Map<EClass, Set<EClass>> SCOPES = containmentScopes();
    }

    private static List<EClass> modelClasses()
    {
        List<EClass> result = new ArrayList<>();
        List<EPackage> packages = new ArrayList<>(List.of(MdClassPackage.eINSTANCE, McorePackage.eINSTANCE,
            RightsPackage.eINSTANCE, FormPackage.eINSTANCE));
        Set<EPackage> visited = new HashSet<>(packages);
        for (int i = 0; i < packages.size(); i++)
        {
            EPackage pkg = packages.get(i);
            for (EClassifier classifier : pkg.getEClassifiers())
                if (classifier instanceof EClass type)
                {
                    result.add(type);
                    // Внешние модели форм, макетов и настроек — отдельные BM-объекты.
                    for (EReference reference : type.getEAllReferences())
                        if (!reference.isDerived() && !reference.isTransient() && !reference.isVolatile())
                        {
                            EPackage linked = reference.getEReferenceType().getEPackage();
                            if (linked != null && visited.add(linked))
                                packages.add(linked);
                        }
                }
        }
        return result;
    }

    /** Конкретные классы верхних объектов и достижимые владельцы ссылок внутри них.
     * CheckDefinition хранит EClass по точному ключу, поэтому общий EObject не подходит.
     */
    public static Map<EClass, Set<EClass>> scopes() { return CheckScopes.SCOPES; }

    private static Map<EClass, Set<EClass>> containmentScopes()
    {
        Map<EClass, Set<EClass>> scopes = new HashMap<>();
        Map<EClass, Set<EClass>> parents = new HashMap<>();
        for (EClass type : ModelClasses.CLASSES)
            parents.put(type, new HashSet<>());
        for (EClass type : ModelClasses.CLASSES)
        {
            Set<EClass> owners = new HashSet<>();
            if (!type.isAbstract() && !features(type).isEmpty())
                owners.add(type);
            scopes.put(type, owners);
            for (EReference reference : type.getEAllContainments())
                if (!reference.isDerived() && !reference.isTransient() && !reference.isVolatile())
                    for (EClass candidate : ModelClasses.CLASSES)
                        if (reference.getEReferenceType() == EcorePackage.Literals.EOBJECT
                            || reference.getEReferenceType().isSuperTypeOf(candidate))
                            parents.get(candidate).add(type);
        }
        // Распространяем изменившийся набор только к его родителям, без повторного обхода всей модели.
        ArrayDeque<EClass> pending = new ArrayDeque<>();
        Set<EClass> queued = new HashSet<>();
        for (EClass type : ModelClasses.CLASSES)
            if (!scopes.get(type).isEmpty())
            {
                pending.add(type);
                queued.add(type);
            }
        while (!pending.isEmpty())
        {
            EClass child = pending.remove();
            queued.remove(child);
            for (EClass parent : parents.get(child))
                if (scopes.get(parent).addAll(scopes.get(child)) && queued.add(parent))
                    pending.add(parent);
        }
        scopes.entrySet().removeIf(entry -> entry.getKey().isAbstract() || entry.getValue().isEmpty());
        return scopes;
    }

    public static void removeBrokenReferences(EObject owner, EReference feature)
    {
        List<BrokenReference> broken = findBrokenReferences(owner, feature, new NullProgressMonitor());
        boolean removed = false;
        for (int i = broken.size() - 1; i >= 0; i--)
        {
            BrokenReference reference = broken.get(i);
            if (reference.feature() != feature)
                continue;
            if (owner instanceof com._1c.g5.v8.dt.metadata.mdclass.ExchangePlanContentItem && "mdObject".equals(feature.getName())
                || owner instanceof com._1c.g5.v8.dt.metadata.mdclass.CommonAttributeContentItem && "metadata".equals(feature.getName())
                || owner instanceof com._1c.g5.v8.dt.rights.model.ObjectRights && "object".equals(feature.getName())
                // Запись доступности по ролям без роли ломает экспорт формы в XML (NPE).
                || owner instanceof com._1c.g5.v8.dt.metadata.mdclass.ForRoleType && "role".equals(feature.getName())
                // Обёртка-ссылка без цели (PictureRef и др.) бессмысленна: удаляется целиком.
                || owner instanceof com._1c.g5.v8.dt.mcore.PictureRef && "picture".equals(feature.getName())
                || owner instanceof com._1c.g5.v8.dt.mcore.ColorRef && "color".equals(feature.getName())
                || owner instanceof com._1c.g5.v8.dt.mcore.BorderRef && "border".equals(feature.getName())
                || owner instanceof com._1c.g5.v8.dt.mcore.FontRef && "font".equals(feature.getName())
                || owner instanceof com._1c.g5.v8.dt.mcore.CommandRef && "command".equals(feature.getName()))
            {
                EcoreUtil.remove(owner);
                return;
            }
            if (feature.isMany())
                ((List<?>) owner.eGet(feature)).remove(reference.index());
            else
                owner.eUnset(feature);
            removed = true;
        }
        if (removed && owner instanceof com._1c.g5.v8.dt.mcore.TypeDescription description && "types".equals(feature.getName())
            && description.getTypes().isEmpty() && description.eContainingFeature() != null
            && "type".equals(description.eContainingFeature().getName()))
            replaceEmptyValueTypeWithString(description);
    }

    /**
     * Опустевший тип значения заменяется на «Строка(10)». Стандартный тип берётся для версии
     * платформы самого проекта: {@code Version.LATEST} в модели проекта может быть не
     * зарегистрирована (EDT 2026: «Version is not registered: 8.5.1»).
     */
    static void replaceEmptyValueTypeWithString(com._1c.g5.v8.dt.mcore.TypeDescription description)
    {
        var support = Global.getOsgiService(com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport.class);
        var version = support != null ? support.getRuntimeVersion(description) : null;
        if (version == null)
            throw new IllegalStateException("Не определена версия платформы проекта для типа Строка");
        var provider = com._1c.g5.v8.dt.platform.IEObjectProvider.Registry.INSTANCE.get(
            McorePackage.Literals.TYPE_ITEM, version);
        EObject string = provider != null ? provider.createProxy("String") : null;
        if (string == null)
            throw new IllegalStateException("Недоступен стандартный тип Строка для версии " + version);
        string = EcoreUtil.resolve(string, description);
        if (!(string instanceof com._1c.g5.v8.dt.mcore.TypeItem type) || string.eIsProxy())
            throw new IllegalStateException("Не удалось разрешить стандартный тип Строка для версии " + version);
        var qualifiers = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createStringQualifiers();
        qualifiers.setLength(10);
        qualifiers.setFixed(false);
        description.setStringQualifiers(qualifiers);
        description.getTypes().add(type);
    }

    public static List<BrokenReference> findBrokenReferences(EObject owner, IProgressMonitor monitor)
    {
        return findBrokenReferences(owner, monitor, null);
    }

    /**
     * Есть ли битые ссылки в свойстве объекта. Читает объект в транзакции модели: вне её
     * (применимость быстрого исправления считается в UI-потоке) состав конфигурации недоступен.
     */
    public static boolean hasBrokenReferences(IProject project, long objectId, int featureId)
    {
        IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = manager != null && project != null ? manager.getModel(project) : null;
        if (model == null)
            return false;
        IBmTransaction current = model.getEngine().getCurrentTransaction();
        if (current != null)
            return hasBrokenReferences(current, objectId, featureId);
        return model.executeReadonlyTask(new AbstractBmTask<Boolean>("Поиск битых ссылок свойства")
        {
            @Override
            public Boolean execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
            {
                return hasBrokenReferences(transaction, objectId, featureId);
            }
        });
    }

    private static boolean hasBrokenReferences(IBmTransaction transaction, long objectId, int featureId)
    {
        EObject owner = transaction.getObjectById(objectId);
        return owner != null && owner.eClass().getEStructuralFeature(featureId) instanceof EReference reference
            && !findBrokenReferences(owner, reference, new NullProgressMonitor()).isEmpty();
    }

    public static List<BrokenReference> findBrokenReferences(EObject owner, EReference feature,
        IProgressMonitor monitor)
    {
        return findBrokenReferences(owner, monitor, null, feature.getName());
    }

    private static List<BrokenReference> findBrokenReferences(EObject owner, IProgressMonitor monitor,
        Map<URI, Boolean> unresolved)
    {
        return findBrokenReferences(owner, monitor, unresolved, null);
    }

    private static List<BrokenReference> findBrokenReferences(EObject owner, IProgressMonitor monitor,
        Map<URI, Boolean> unresolved, String property)
    {
        return findBrokenReferences(owner, monitor, unresolved, property, reference -> {});
    }

    private static List<BrokenReference> findBrokenReferences(EObject owner, IProgressMonitor monitor,
        Map<URI, Boolean> unresolved, String property, java.util.function.Consumer<BrokenReference> onReference)
    {
        return findReferences(owner, monitor, unresolved, property, onReference, true);
    }

    /** Общий обход сохранённых ссылок; проверка ошибок сохраняет прежние критерии. */
    private static List<BrokenReference> findReferences(EObject owner, IProgressMonitor monitor,
        Map<URI, Boolean> unresolved, String property, java.util.function.Consumer<BrokenReference> onReference,
        boolean brokenOnly)
    {
        return findReferences(owner, monitor, unresolved, property, onReference, brokenOnly, target -> true);
    }

    private static List<BrokenReference> findReferences(EObject owner, IProgressMonitor monitor,
        Map<URI, Boolean> unresolved, String property, java.util.function.Consumer<BrokenReference> onReference,
        boolean brokenOnly, java.util.function.Predicate<EObject> includeTarget)
    {
        List<BrokenReference> result = new ArrayList<>();
        java.util.function.Consumer<BrokenReference> found = reference ->
        {
            result.add(reference);
            onReference.accept(reference);
        };
        if (brokenOnly && owner instanceof FormAttribute attribute)
            findBrokenConstantPaths(attribute, property, monitor, found);
        for (EReference feature : features(owner.eClass()))
        {
            if (property != null && !property.equals(feature.getName()))
                continue;
            if (monitor.isCanceled())
                throw new OperationCanceledException();
            // Составы проверяет исходный анализатор: расширение на остальные свойства
            // не должно менять его геттеры, обработку записей и критерий eIsProxy().
            List<MdCompositionSupport.BrokenReference> compositionReferences = brokenOnly
                ? compositionReferences(owner, feature) : null;
            if (compositionReferences != null)
            {
                for (MdCompositionSupport.BrokenReference reference : compositionReferences)
                    if (includeTarget.test(reference.reference()))
                        found.accept(new BrokenReference(owner, feature, reference.index(), reference.reference()));
                continue;
            }
            // Штатные геттеры BM разрешают значения ссылок перед проверкой eIsProxy.
            Object value = owner.eGet(feature, true);
            if (value instanceof List<?> list)
            {
                for (int i = 0; i < list.size(); i++)
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    Object element = list.get(i);
                    if (element instanceof EObject target && includeTarget.test(target)
                        && (brokenOnly ? broken(owner, target, unresolved)
                        : isMetadataSearchTarget(target)))
                        found.accept(new BrokenReference(owner, feature, i, target));
                }
            }
            else if (value instanceof EObject target && includeTarget.test(target)
                && (brokenOnly ? broken(owner, target, unresolved)
                : isMetadataSearchTarget(target)))
                found.accept(new BrokenReference(owner, feature, -1, target));
            // Запись доступности по ролям без роли: экспорт формы в XML падает с NPE.
            else if (brokenOnly && value == null && owner instanceof com._1c.g5.v8.dt.metadata.mdclass.ForRoleType
                && feature == MdClassPackage.Literals.FOR_ROLE_TYPE__ROLE && includeTarget.test(null))
                found.accept(new BrokenReference(owner, feature, -1, null));
        }
        return result;
    }

    private static void findBrokenConstantPaths(FormAttribute attribute, String property,
        IProgressMonitor monitor, java.util.function.Consumer<BrokenReference> found)
    {
        EReference feature = FormPackage.eINSTANCE.getFormAttribute_NotDefaultUseAlwaysAttributes();
        if (property != null && !property.equals(feature.getName()))
            return;
        var paths = attribute.getNotDefaultUseAlwaysAttributes();
        if (paths.isEmpty())
            return;
        boolean constantsSet = isConstantsSet(attribute);
        if (!constantsSet)
            return;
        for (int index = 0; index < paths.size(); index++)
        {
            if (monitor.isCanceled())
                throw new OperationCanceledException();
            if (!(paths.get(index) instanceof DataPath path))
                continue;
            String name = constantPathName(attribute, path);
            var transaction = path.bmGetTransaction();
            boolean candidate = transaction != null && name != null;
            EObject constant = candidate ? transaction.getTopObjectByFqn("Constant." + name) : null;
            boolean broken = candidate && (constant == null || constant.eIsProxy()
                || detachedFromConfiguration(constant));
            if (broken)
                found.accept(new BrokenReference(attribute, feature, index, path));
        }
    }

    private static boolean isConstantsSet(FormAttribute attribute)
    {
        var valueType = attribute.getValueType();
        return valueType != null && valueType.getTypes().stream()
            .map(type -> type.eIsProxy() ? EcoreUtil.resolve(type, attribute) : type)
            .anyMatch(type -> type instanceof com._1c.g5.v8.dt.mcore.TypeItem item
                && "ConstantsSet".equals(McoreUtil.getTypeCategory(item)));
    }

    private static String constantPathName(FormAttribute attribute, DataPath path)
    {
        String prefix = attribute.getName() + ".";
        String value = String.join(".", path.getSegments());
        if (!value.startsWith(prefix) || value.length() == prefix.length()
            || value.indexOf('.', prefix.length()) >= 0)
            return null;
        return value.substring(prefix.length());
    }

    /** Имена констант из путей «Использовать всегда» реквизита набора констант. Тип здесь не проверяется. */
    static List<String> constantPathNames(FormAttribute attribute)
    {
        List<String> names = new ArrayList<>();
        for (Object item : attribute.getNotDefaultUseAlwaysAttributes())
            if (item instanceof DataPath path)
            {
                String name = constantPathName(attribute, path);
                if (name != null)
                    names.add(name);
            }
        return names;
    }

    public static final class ConstantDeleteContributor implements IDeleteRefactoringContributor
    {
        @Override
        public RefactoringOperationDescriptor createParticipatingOperation(EObject object,
            RefactoringSettings settings, RefactoringStatus status)
        {
            if (!(object instanceof Constant constant))
                return null;
            return new RefactoringOperationDescriptor(new RemoveConstantPaths(constant.getName()));
        }

        @Override
        public RefactoringOperationDescriptor createCleanReferenceOperation(IBmObject target, IBmObject owner,
            EStructuralFeature feature, RefactoringSettings settings, RefactoringStatus status)
        {
            return null;
        }

        private static final class RemoveConstantPaths implements IBmRefactoringOperation
        {
            private final String name;
            private IBmTransaction transaction;

            RemoveConstantPaths(String name)
            {
                this.name = name;
            }

            @Override
            public void setActiveTransaction(IBmTransaction transaction)
            {
                this.transaction = transaction;
            }

            @Override
            public void perform()
            {
                Global.tempLog("constant-delete-paths", "start constant=" + name);
                int scanned = 0;
                int removed = 0;
                try
                {
                    List<EObject> owners = new ArrayList<>();
                    List<URI> unreadable = new ArrayList<>();
                    collect(transaction.getTopObjectIterator(), new HashSet<>(), owners, unreadable,
                        SubMonitor.convert(new NullProgressMonitor()));
                    Global.tempLog("constant-delete-paths", "collected constant=" + name
                        + " owners=" + owners.size() + " unreadable=" + unreadable);
                    for (EObject owner : owners)
                    {
                        if (!(owner instanceof FormAttribute attribute))
                            continue;
                        scanned++;
                        var paths = attribute.getNotDefaultUseAlwaysAttributes();
                        for (int index = paths.size() - 1; index >= 0; index--)
                        {
                            if (!(paths.get(index) instanceof DataPath path)
                                || !name.equals(constantPathName(attribute, path)))
                                continue;
                            boolean constantsSet = isConstantsSet(attribute);
                            Global.tempLog("constant-delete-paths", "attribute=" + EcoreUtil.getURI(attribute)
                                + " segments=" + path.getSegments() + " constantsSet=" + constantsSet);
                            if (constantsSet)
                            {
                                paths.remove(index);
                                removed++;
                            }
                        }
                    }
                }
                catch (RuntimeException e)
                {
                    Global.tempLog("constant-delete-paths", "failed constant=" + name + " error=" + e);
                    throw e;
                }
                Global.tempLog("constant-delete-paths", "finished constant=" + name
                    + " scanned=" + scanned + " removed=" + removed);
            }
        }
    }

    /** Встроенные типы и значения платформы не являются ссылками на метаданные. */
    private static boolean isMetadataSearchTarget(EObject target)
    {
        URI uri = EcoreUtil.getURI(target);
        boolean metadata = MdClassPackage.Literals.MD_OBJECT.isSuperTypeOf(target.eClass())
            || MdTypeMapping.bmFqnToRuFullName(fullName(uri)) != null;
        Global.tempLog("metadata-links-search", "target=" + uri + " class=" + target.eClass().getName()
            + " metadata=" + metadata);
        return metadata;
    }

    /** Пустая цель — запись доступности по ролям, у которой роль не задана. */
    public static String targetLabel(BrokenReference reference)
    {
        if (reference.target() instanceof DataPath path)
            return String.join(".", path.getSegments());
        return reference.target() == null ? "Роль не задана" : localized(EcoreUtil.getURI(reference.target()));
    }

    private static String targetFullName(BrokenReference reference)
    {
        if (reference.target() instanceof DataPath path)
            return String.join(".", path.getSegments());
        return reference.target() == null ? "Роль не задана" : fullName(EcoreUtil.getURI(reference.target()));
    }

    /** null — свойство не относится к исходной проверке состава. Пустой список — проверено, ошибок нет. */
    private static List<MdCompositionSupport.BrokenReference> compositionReferences(EObject owner, EReference feature)
    {
        MdCompositionSupport.Composition composition = MdCompositionSupport.composition(owner);
        if (composition != null && composition.feature() == feature)
            return MdCompositionSupport.findBrokenReferences(owner);
        if (owner instanceof com._1c.g5.v8.dt.mcore.TypeDescription
            && feature == McorePackage.Literals.TYPE_DESCRIPTION__TYPES
            && MdCompositionSupport.composition(owner.eContainer()) != null)
            return MdCompositionSupport.findBrokenReferences(owner);
        if (owner instanceof com._1c.g5.v8.dt.metadata.mdclass.ExchangePlanContentItem
                && feature == MdClassPackage.Literals.EXCHANGE_PLAN_CONTENT_ITEM__MD_OBJECT
            || owner instanceof com._1c.g5.v8.dt.metadata.mdclass.CommonAttributeContentItem
                && feature == MdClassPackage.Literals.COMMON_ATTRIBUTE_CONTENT_ITEM__METADATA
            || owner instanceof com._1c.g5.v8.dt.rights.model.ObjectRights
                && feature == RightsPackage.Literals.OBJECT_RIGHTS__OBJECT)
            return MdCompositionSupport.findBrokenReferences(owner);
        return null;
    }

    /** Типы сохранённых целей ссылок, общие для проверки проекта и объединения. */
    public static boolean isMetadataReferenceTarget(EObject target)
    {
        // Ссылки BM могут быть EObject-оболочками без Java-интерфейсов модели.
        // Тип цели определяем по EClass, который оболочка делегирует объекту.
        EClass type = target.eClass();
        // Внутренние объекты формы (в том числе FormCommand) не являются метаданными.
        // Команды и группы метаданных проходят через MdObject, а не через Mcore.Command.
        boolean metadata = type.getEPackage() != FormPackage.eINSTANCE
            && (MdClassPackage.Literals.MD_OBJECT.isSuperTypeOf(type)
                || (McorePackage.Literals.TYPE_ITEM.isSuperTypeOf(type)
                    || McorePackage.Literals.PICTURE.isSuperTypeOf(type)
                    || McorePackage.Literals.COLOR.isSuperTypeOf(type)
                    || McorePackage.Literals.FONT.isSuperTypeOf(type)
                    || McorePackage.Literals.BORDER.isSuperTypeOf(type))
                    && MdTypeMapping.bmFqnToRuFullName(fullName(EcoreUtil.getURI(target))) != null);
        if (target.eIsProxy())
            Global.tempLog("broken-links-reference", "target=" + EcoreUtil.getURI(target)
                + " javaClass=" + target.getClass().getName() + " modelClass=" + type.getName()
                + " metadata=" + metadata);
        return metadata;
    }

    /**
     * Объект верхнего уровня есть в модели (его файл лежит в проекте), но исключён из состава
     * конфигурации: в навигаторе его нет, а экспорт ссылки на него падает с NPE.
     */
    private static boolean detachedFromConfiguration(EObject target)
    {
        if (!(target instanceof com._1c.g5.v8.bm.core.IBmObject object) || !object.bmIsTop()
            || !MdClassPackage.Literals.MD_OBJECT.isSuperTypeOf(target.eClass()))
            return false;
        // Вне транзакции объект BM не присоединён: bmGetFqn бросает исключение.
        var transaction = object.bmGetTransaction();
        if (transaction == null)
            return false;
        String fqn = object.bmGetFqn();
        if (fqn == null)
            return false;
        // Вложенный объект верхнего уровня (подчинённая подсистема) входит в состав
        // родителя, а не конфигурации: «Subsystem.А.Subsystem.Б» → «Subsystem.А».
        int nameDot = fqn.lastIndexOf('.');
        int parentEnd = nameDot > 0 ? fqn.lastIndexOf('.', nameDot - 1) : -1;
        var holder = transaction.getTopObjectByFqn(parentEnd > 0 ? fqn.substring(0, parentEnd) : "Configuration"); //$NON-NLS-1$
        if (holder == null || holder.bmGetNamespace() != object.bmGetNamespace())
            return false;
        List<EReference> lists = compositionLists(holder.eClass(), target.eClass());
        if (lists.isEmpty())
            return false;
        for (EReference reference : lists)
            // Список BM сравнивает сохранённые идентификаторы, объекты состава не загружает.
            if (((List<?>) holder.eGet(reference)).contains(target))
                return false;
        return true;
    }

    private static final String MD_CLASS_ANNOTATION = "http://www.1c.ru/v8/dt/metadata/MdClass"; //$NON-NLS-1$
    private static final Map<List<EClass>, List<EReference>> COMPOSITION_LISTS = new ConcurrentHashMap<>();

    /**
     * Списки состава владельца (конфигурации или родительской подсистемы) для вида объекта.
     * Они помечены @MdClass; прочие ссылки на объекты (например, «Основные роли») к составу
     * не относятся.
     */
    private static List<EReference> compositionLists(EClass holder, EClass type)
    {
        return COMPOSITION_LISTS.computeIfAbsent(List.of(holder, type), key -> holder.getEAllReferences().stream()
            .filter(reference -> reference.isMany() && reference.getEAnnotation(MD_CLASS_ANNOTATION) != null
                && reference.getEReferenceType().isSuperTypeOf(type)).toList());
    }

    private static boolean broken(EObject owner, EObject target, Map<URI, Boolean> cache)
    {
        if (!target.eIsProxy())
            return detachedFromConfiguration(target);
        if (!isMetadataReferenceTarget(target))
            return false;
        URI uri = EcoreUtil.getURI(target);
        if (cache != null && cache.containsKey(uri))
            return cache.get(uri);
        boolean result = EcoreUtil.resolve(target, owner).eIsProxy();
        if (cache != null)
            cache.put(uri, result);
        return result;
    }

    /** URI с именованными подчинёнными объектами, без служебных фрагментов производных типов. */
    public static String fullName(URI uri)
    {
        StringBuilder name = new StringBuilder(URI.decode(uri.lastSegment() != null ? uri.lastSegment() : uri.toString()));
        if (uri.fragment() != null)
            for (String part : URI.decode(uri.fragment()).split("/"))
            {
                int colon = part.indexOf(':');
                if (colon <= 0)
                    continue;
                String collection = part.substring(0, colon);
                String type = MdTypeMapping.folderToEnSing(Character.toUpperCase(collection.charAt(0)) + collection.substring(1));
                if (type != null)
                    name.append('.').append(type).append('.').append(part.substring(colon + 1));
            }
        return name.toString();
    }

    public static String localized(URI uri)
    {
        String name = fullName(uri);
        String translated = MdTypeMapping.bmFqnToRuFullName(name);
        return translated != null ? translated : name;
    }

    public static String propertyName(EReference feature)
    {
        return switch (feature.getName())
        {
            case "types", "type" -> "Тип";
            case "content", "metadata", "mdObject", "object" -> "Состав";
            case "owners" -> "Владельцы";
            case "recorders" -> "Регистраторы";
            case "source" -> "Источник";
            default -> {
                String label = ConfigSearchResultsHook.featureLabelForFocus(feature);
                yield label != null && !label.isBlank() ? label : feature.getName();
            }
        };
    }

    /**
     * Удаляет битые ссылки свойств фоновым заданием. Владельцы находятся до первого удаления:
     * удаление записи состава сдвигает адреса следующих записей.
     *
     * @param onDone вызывается в потоке интерфейса после успешной записи; может быть {@code null}
     */
    public static void removeBrokenReferences(IProject project, List<Location> locations, Runnable onDone)
    {
        if (project == null || locations == null || locations.isEmpty())
            return;
        List<Location> targets = locations.stream().distinct().toList();
        new Job("Удаление битых ссылок")
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                Global.tempLog("broken-links-problem", "clear start locations=" + targets);
                try
                {
                    IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
                    IBmModel model = manager != null ? manager.getModel(project) : null;
                    if (model == null)
                        throw new IllegalStateException("Не найдена модель проекта " + project.getName());
                    var editing = model.createLocalContext("Удаление битых ссылок");
                    try
                    {
                        editing.execute(new AbstractBmTask<Void>("Удаление битых ссылок")
                        {
                            @Override
                            public Void execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
                            {
                                List<EObject> owners = new ArrayList<>(targets.size());
                                List<EReference> features = new ArrayList<>(targets.size());
                                for (Location location : targets)
                                {
                                    EObject owner = resolveLocation(transaction, location);
                                    if (owner == null || owner.eIsProxy()
                                        || !(owner.eClass().getEStructuralFeature(location.feature())
                                            instanceof EReference feature))
                                        throw new IllegalStateException("Не найдено свойство " + location.feature()
                                            + " объекта " + location.owner());
                                    owners.add(owner);
                                    features.add(feature);
                                }
                                for (int i = 0; i < owners.size(); i++)
                                    removeBrokenReferences(owners.get(i), features.get(i));
                                return null;
                            }
                        });
                        editing.save();
                    }
                    finally { editing.dispose(); }
                    Global.tempLog("broken-links-problem", "clear finished locations=" + targets.size());
                    if (onDone != null)
                        Display.getDefault().asyncExec(onDone);
                    return Status.OK_STATUS;
                }
                catch (Exception error)
                {
                    Global.tempLog("broken-links-problem", "clear failed " + error);
                    return new Status(IStatus.ERROR, "tormozit.comfort", error.getMessage(), error);
                }
            }
        }.schedule();
    }

    /**
     * @param referenceFqn полное имя цели битой ссылки; по нему в Configuration.mdo выделяется строка
     */
    public static void open(IProject project, Location location, String referenceFqn)
    {
        if (project != null && location != null
            && MdClassPackage.Literals.CONFIGURATION.isSuperTypeOf(location.ownerClass()))
        {
            // Свойства корня — списки объектов конфигурации, страницы редактора у них нет.
            ProblemViewOpenInTextEditorHandler.openConfigurationReference(project, location.feature(), referenceFqn);
            return;
        }
        open(project, location);
    }

    public static void open(IProject project, Location location)
    {
        if (project == null || location == null)
            return;
        IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = manager != null ? manager.getModel(project) : null;
        if (model == null)
            return;
        EObject owner;
        if (location.root() != null)
        {
            EObject root = model.getEngine().resolve(location.root(), location.rootClass());
            owner = root != null && !root.eIsProxy() ? resolveContainment(root, location.containmentPath()) : null;
        }
        else
            owner = model.getEngine().resolve(location.owner(), location.ownerClass());
        Global.tempLog("broken-links-project", "resolve property location=" + location
            + " resolved=" + (owner != null ? owner.eClass().getName() : null)
            + " proxy=" + (owner != null && owner.eIsProxy()));
        if (owner == null || owner.eIsProxy())
            return;
        ConfigSearchResultsHook.openMetadataReferenceProperty(owner,
            owner.eClass().getEStructuralFeature(location.feature()));
    }

    public static void findInProject(IProject project)
    {
        findInProject(project, null);
    }

    /** location ограничивает поиск одним свойством проблемы конфигурации. */
    public static void findInProject(IProject project, Location location)
    {
        String scope = null;
        if (location != null)
        {
            var feature = location.ownerClass().getEStructuralFeature(location.feature());
            scope = "свойстве «" + (feature instanceof EReference reference ? propertyName(reference)
                : location.feature()) + "» объекта «" + localized(location.owner()) + "»";
        }
        findInProject(project, location, null, scope);
    }

    /**
     * Поиск только в выбранных объектах и их вложенных объектах; пустой набор не расширяется до проекта.
     *
     * @param scope подписи выбранных узлов для заголовка результата
     */
    public static void findInObjects(IProject project, List<URI> roots, String scope)
    {
        findInProject(project, null, List.copyOf(roots), scope);
    }

    /** Область поиска для заголовка результата: первые три подписи и число остальных. */
    public static String scopeLabel(List<String> labels)
    {
        final int shown = 3;
        if (labels.isEmpty())
            return "выбранных узлах";
        String text = "«" + String.join("», «", labels.subList(0, Math.min(shown, labels.size()))) + "»";
        return labels.size() > shown ? text + " и ещё " + (labels.size() - shown) : text;
    }

    /** Все сохранённые ссылки выбранных объектов с вложенными; null — весь проект. */
    public static void findReferencesInObjects(IProject project, List<URI> roots, String scope)
    {
        findInProject(project, null, roots != null ? List.copyOf(roots) : null, scope, false);
    }

    private static void findInProject(IProject project, Location location, List<URI> roots, String scope)
    {
        findInProject(project, location, roots, scope, true);
    }

    private static void findInProject(IProject project, Location location, List<URI> roots, String scope,
        boolean brokenOnly)
    {
        Global.tempLog("broken-links-project", "request project=" + project + " brokenOnly=" + brokenOnly
            + " location=" + location + " roots=" + roots + " scope=" + scope + " callers="
            + java.util.Arrays.toString(Thread.currentThread().getStackTrace()));
        if (project == null)
            return;
        new Job(brokenOnly ? "Поиск битых ссылок метаданных" : "Найти ссылки в объекте")
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                Global.tempLog("broken-links-project", "start brokenOnly=" + brokenOnly + " project=" + project.getName() + " location=" + location
                    + " roots=" + roots);
                try
                {
                    IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
                    IBmModel model = manager != null ? manager.getModel(project) : null;
                    if (model == null)
                        throw new IllegalStateException("Не найдена модель проекта " + project.getName());
                    List<URI> unreadable = new ArrayList<>();
                    List<CompareSearchMatch> matches = model.executeReadonlyTask(new AbstractBmTask<List<CompareSearchMatch>>(
                        "Поиск битых ссылок метаданных")
                    {
                        @Override
                        public List<CompareSearchMatch> execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
                        {
                            SubMonitor progress = SubMonitor.convert(monitor, 100);
                            List<EObject> owners = new ArrayList<>();
                            Set<Long> ids = new HashSet<>();
                            SubMonitor indexing = progress.split(20);
                            if (location != null)
                            {
                                EObject owner = resolveLocation(transaction, location);
                                if (owner != null && !owner.eIsProxy())
                                    owners.add(owner);
                                indexing.done();
                            }
                            else if (roots != null)
                            {
                                List<EObject> selected = new ArrayList<>(roots.size());
                                for (URI uri : roots)
                                {
                                    indexing.checkCanceled();
                                    EObject object = transaction.getObjectByUri(uri);
                                    if (object != null && !object.eIsProxy())
                                        selected.add(object);
                                }
                                collect(selected.iterator(), ids, owners, unreadable, indexing);
                                indexing.done();
                            }
                            else
                            {
                                collect(transaction.getTopObjectIterator(), ids, owners, unreadable, indexing);
                                indexing.done();
                            }
                            SubMonitor checking = progress.split(80).setWorkRemaining(Math.max(1, owners.size()));
                            Map<URI, Boolean> unresolved = new HashMap<>();
                            List<CompareSearchMatch> rows = new ArrayList<>();
                            for (EObject owner : owners)
                            {
                                checking.checkCanceled();
                                for (BrokenReference reference : findReferences(owner, checking, unresolved,
                                    location != null ? location.feature() : null, found -> {}, brokenOnly))
                                {
                                    String property = ConfigSearchResultsHook.metadataPropertyPath(owner,
                                        reference.feature(), EcoreUtil.getRootContainer(owner));
                                    if (property == null || property.isBlank())
                                        property = propertyName(reference.feature());
                                    Global.tempLog("broken-links-project", "match owner=" + EcoreUtil.getURI(owner)
                                        + " class=" + owner.eClass().getName() + " feature=" + reference.feature().getName()
                                        + " property=" + property);
                                    rows.add(new CompareSearchMatch(locationOf(owner, reference.feature()), localized(EcoreUtil.getURI(owner)),
                                        property, targetLabel(reference), targetFullName(reference)));
                                }
                                checking.worked(1);
                            }
                            checking.done();
                            return rows;
                        }
                    });
                    if (monitor.isCanceled())
                        return Status.CANCEL_STATUS;
                    matches.sort(java.util.Comparator.comparing(CompareSearchMatch::getObjectPath,
                        String.CASE_INSENSITIVE_ORDER).thenComparing(CompareSearchMatch::getPropertyName,
                            String.CASE_INSENSITIVE_ORDER).thenComparing(CompareSearchMatch::getMatchText,
                                String.CASE_INSENSITIVE_ORDER));
                    Global.tempLog("broken-links-project", "finished project=" + project.getName() + " matches=" + matches.size());                    Display.getDefault().asyncExec(() ->
                    {
                        CompareSearchResult result = new CompareSearchResult(matches, null, project);
                        result.setAllReferences(!brokenOnly);
                        result.setQueryText(brokenOnly ? "битые ссылки метаданных" : "ссылки метаданных");
                        result.setScopeLabel(scope);
                        CompareSearchQuery query = new CompareSearchQuery();
                        result.setQuery(query);
                        query.setSearchResult(result);
                        NewSearchUI.runQueryInBackground(query);
                        if (!unreadable.isEmpty())
                            ToastNotification.show(brokenOnly ? "Поиск битых ссылок метаданных" : "Найти ссылки в объекте", "Пропущено вложенных объектов без"
                                + " данных в модели: " + unreadable.size() + ". Первый: " + localized(unreadable.get(0)),
                                10_000);
                    });
                    return Status.OK_STATUS;
                }
                catch (OperationCanceledException canceled) { return Status.CANCEL_STATUS; }
                catch (Exception error)
                {
                    Global.tempLog("broken-links-project", "failed " + error);
                    return new Status(IStatus.ERROR, "tormozit.comfort", error.getMessage(), error);
                }
            }
        }.schedule();
    }

    /** Проверка изолированной модели Git; адреса результата относятся к исходному проекту. */
    public static List<CompareSearchMatch> findInModel(IComparisonDataSource source, URI navigationBase,
        Set<String> changedFiles, Set<String> unchangedConfigurationTargets, IProgressMonitor monitor)
    {
        return findInModel(source, navigationBase, changedFiles, unchangedConfigurationTargets, monitor, match -> {});
    }

    /** Ключ ссылки Configuration.mdo, цель которой не импортирована во временную модель: «свойство|полное имя». */
    public static String unchangedTargetKey(EReference feature, URI target)
    {
        return feature.getName() + "|" + fullName(target);
    }

    /**
     * Передаёт каждую найденную ссылку сразу, сохраняя частичные результаты при отмене.
     *
     * @param unchangedConfigurationTargets ссылки Configuration.mdo, которые не менялись ({@link #unchangedTargetKey}):
     *     их цели в модель не импортированы, поэтому неразрешённая ссылка здесь ещё не битая
     */
    public static List<CompareSearchMatch> findInModel(IComparisonDataSource source, URI navigationBase,
        Set<String> changedFiles, Set<String> unchangedConfigurationTargets, IProgressMonitor monitor,
        java.util.function.Consumer<CompareSearchMatch> onMatch)
    {
        return findInModel(source.getBmModel(), source, navigationBase, changedFiles,
            unchangedConfigurationTargets, null, monitor, onMatch);
    }

    /** Поиск в синхронизированной рабочей модели; null в changedFiles означает весь проект. */
    public static List<CompareSearchMatch> findInModel(IBmModel model, URI navigationBase,
        Set<String> changedFiles, com._1c.g5.v8.dt.core.filesystem.IQualifiedNameFilePathConverter converter,
        IProgressMonitor monitor, java.util.function.Consumer<CompareSearchMatch> onMatch)
    {
        return findInModel(model, null, navigationBase, changedFiles, Set.of(), converter, monitor, onMatch);
    }

    private static List<CompareSearchMatch> findInModel(IBmModel model, IComparisonDataSource source,
        URI navigationBase, Set<String> changedFiles, Set<String> unchangedConfigurationTargets,
        com._1c.g5.v8.dt.core.filesystem.IQualifiedNameFilePathConverter converter,
        IProgressMonitor monitor, java.util.function.Consumer<CompareSearchMatch> onMatch)
    {
        return findInModel(model, source, navigationBase, changedFiles, unchangedConfigurationTargets,
            converter, null, monitor, onMatch);
    }

    /** В изменённых файлах — все битые ссылки; в неизменённых — только ссылки на удалённые цели. */
    public static List<CompareSearchMatch> findForCommit(IBmModel model, IComparisonDataSource source,
        URI navigationBase, Set<String> changedFiles, Set<String> deletedTargets,
        Set<String> unchangedConfigurationTargets,
        com._1c.g5.v8.dt.core.filesystem.IQualifiedNameFilePathConverter converter,
        IProgressMonitor monitor, java.util.function.Consumer<CompareSearchMatch> onMatch)
    {
        List<CompareSearchMatch> result = findInModel(model, source, navigationBase, changedFiles, unchangedConfigurationTargets,
            converter, deletedTargets, monitor, onMatch);
        Global.tempLog("broken-links-commit-filter", "changedFiles=" + changedFiles.size()
            + " deletedTargets=" + deletedTargets + " rows=" + result.size());
        return result;
    }

    private static List<CompareSearchMatch> findInModel(IBmModel model, IComparisonDataSource source,
        URI navigationBase, Set<String> changedFiles, Set<String> unchangedConfigurationTargets,
        com._1c.g5.v8.dt.core.filesystem.IQualifiedNameFilePathConverter converter,
        Set<String> deletedTargets, IProgressMonitor monitor,
        java.util.function.Consumer<CompareSearchMatch> onMatch)
    {
        return model.executeReadonlyTask(new AbstractBmTask<List<CompareSearchMatch>>(
            "Проверка ссылок коммита")
        {
            @Override
            public List<CompareSearchMatch> execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
            {
                SubMonitor progress = SubMonitor.convert(monitor, 100);
                List<EObject> owners = new ArrayList<>();
                List<URI> unreadable = new ArrayList<>();
                collect(transaction.getTopObjectIterator(), new HashSet<>(), owners, unreadable,
                    progress.split(30), object -> changedFiles == null || deletedTargets != null && !deletedTargets.isEmpty()
                        || inChangedFile(source, converter, object, changedFiles));
                if (!unreadable.isEmpty())
                    throw new IllegalStateException("Не удалось прочитать вложенный объект из индекса Git: "
                        + localized(unreadable.get(0)));
                List<CompareSearchMatch> rows = new ArrayList<>();
                Map<URI, Boolean> unresolved = new HashMap<>();
                SubMonitor checking = progress.split(70).setWorkRemaining(Math.max(1, owners.size()));
                int[] skipped = { 0 };
                int[] unrelated = { 0 };
                for (EObject owner : owners)
                {
                    checking.checkCanceled();
                    boolean changed = changedFiles == null || inChangedFile(source, converter, owner, changedFiles);
                    if (!changed && (deletedTargets == null || deletedTargets.isEmpty()))
                    {
                        checking.worked(1);
                        continue;
                    }
                    boolean configuration = !unchangedConfigurationTargets.isEmpty()
                        && EcoreUtil.getRootContainer(owner) instanceof com._1c.g5.v8.dt.metadata.mdclass.Configuration;
                    findReferences(owner, checking, unresolved, null, reference ->
                    {
                        if (configuration && reference.target() != null)
                        {
                            if (unchangedConfigurationTargets.contains(
                                unchangedTargetKey(reference.feature(), EcoreUtil.getURI(reference.target()))))
                            {
                                skipped[0]++;
                                return;
                            }
                            Global.tempLog("broken-links-commit", "configuration broken feature="
                                + reference.feature().getName() + " target=" + EcoreUtil.getURI(reference.target()));
                        }
                        Location location = locationOf(owner, reference.feature());
                        URI root = navigationBase.appendSegment(location.root().lastSegment())
                            .appendFragment(location.root().fragment());
                        URI address = navigationBase.appendSegment(location.owner().lastSegment())
                            .appendFragment(location.owner().fragment());
                        Location navigation = new Location(address, location.ownerClass(), location.feature(),
                            root, location.rootClass(), location.containmentPath());
                        String property = ConfigSearchResultsHook.metadataPropertyPath(owner,
                            reference.feature(), EcoreUtil.getRootContainer(owner));
                        if (property == null || property.isBlank())
                            property = propertyName(reference.feature());
                        CompareSearchMatch row = new CompareSearchMatch(navigation, localized(EcoreUtil.getURI(owner)),
                            property, targetLabel(reference), targetFullName(reference));
                        rows.add(row);
                        onMatch.accept(row);
                    }, true, target ->
                    {
                        boolean include = changed || target != null
                            && isDeletedTarget(fullName(EcoreUtil.getURI(target)), deletedTargets);
                        if (!include)
                            unrelated[0]++;
                        return include;
                    });
                    checking.worked(1);
                }
                Global.tempLog("broken-links-commit", "configuration unchanged=" + unchangedConfigurationTargets.size()
                    + " skipped=" + skipped[0] + " unrelated=" + unrelated[0] + " rows=" + rows.size());
                return rows;
            }
        });
    }

    /** Удаление объекта также удаляет его именованные дочерние объекты и производные типы. */
    private static boolean isDeletedTarget(String target, Set<String> deletedTargets)
    {
        if (deletedTargets.contains(target))
            return true;
        for (int dot = target.lastIndexOf('.'); dot > 0; dot = target.lastIndexOf('.', dot - 1))
            if (deletedTargets.contains(target.substring(0, dot)))
                return true;
        return false;
    }

    /**
     * Оставляет ссылки, которые в рабочей модели проекта ещё не битые: то же свойство того же объекта
     * с той же целью. Для проверки будущего состояния рабочего каталога — отсев битых ссылок, которые
     * существуют и без проверяемой операции. Читаются только объекты найденных ссылок.
     */
    public static List<CompareSearchMatch> newInProject(IProject project, List<CompareSearchMatch> matches,
        IProgressMonitor monitor)
    {
        if (matches.isEmpty())
            return matches;
        IBmModelManager manager = Global.getOsgiService(IBmModelManager.class);
        IBmModel model = manager != null ? manager.getModel(project) : null;
        if (model == null)
            throw new IllegalStateException("Не найдена модель проекта " + project.getName());
        return model.executeReadonlyTask(new AbstractBmTask<List<CompareSearchMatch>>(
            "Отбор новых битых ссылок")
        {
            @Override
            public List<CompareSearchMatch> execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
            {
                Map<Location, Set<String>> known = new HashMap<>();
                List<CompareSearchMatch> result = new ArrayList<>();
                for (CompareSearchMatch match : matches)
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    Location location = match.getProjectLocation();
                    Set<String> existing = known.get(location);
                    if (existing == null)
                    {
                        existing = new HashSet<>();
                        EObject owner = resolveLocation(transaction, location);
                        // Путь вложенности позиционный: после удаления соседа он может указать на другой объект.
                        if (owner != null && !owner.eIsProxy() && owner.eClass() == location.ownerClass()
                            && localized(EcoreUtil.getURI(owner)).equals(match.getObjectPath())
                            && owner.eClass().getEStructuralFeature(location.feature()) instanceof EReference feature)
                            for (BrokenReference reference : findBrokenReferences(owner, feature, monitor))
                                existing.add(targetFullName(reference));
                        known.put(location, existing);
                    }
                    boolean old = existing.contains(match.getReferenceFqn());
                    Global.tempLog("broken-links-commit", "match old=" + old + " owner=" + match.getObjectPath()
                        + " property=" + location.feature() + " target=" + match.getReferenceFqn()
                        + " existing=" + existing);
                    if (!old)
                        result.add(match);
                }
                return result;
            }
        });
    }

    /** В том числе удаление реквизита/команды внутри изменённого файла, без удаления самого .mdo. */
    public static boolean hasDeletedObjects(IComparisonDataSource previous, IComparisonDataSource current,
        Set<String> changedFiles, IProgressMonitor monitor)
    {
        return !deletedObjects(previous, current.getBmModel(), changedFiles, monitor, true).isEmpty();
    }

    /** Исходные объекты из HEAD сопоставляются с загруженной рабочей моделью без импорта индекса. */
    public static Set<String> deletedObjects(IComparisonDataSource previous, IBmModel current,
        Set<String> changedFiles, IProgressMonitor monitor)
    {
        return deletedObjects(previous, current, changedFiles, monitor, false);
    }

    private static Set<String> deletedObjects(IComparisonDataSource previous, IBmModel current,
        Set<String> changedFiles, IProgressMonitor monitor, boolean firstOnly)
    {
        var configuration = current.getEngine().getTopObjectByFqn("Configuration");
        if (configuration == null)
            throw new IllegalStateException("Не найдена конфигурация в модели индекса Git");
        URI currentBase = EcoreUtil.getURI(configuration).trimFragment().trimSegments(1);
        return previous.getBmModel().executeReadonlyTask(new AbstractBmTask<Set<String>>(
            "Поиск удалённых объектов коммита")
        {
            @Override
            public Set<String> execute(IBmTransaction transaction, IProgressMonitor taskMonitor)
            {
                Set<String> deleted = new HashSet<>();
                ArrayDeque<EObject> pending = new ArrayDeque<>();
                var roots = transaction.getTopObjectIterator();
                while (roots.hasNext())
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    EObject root = roots.next();
                    if (inChangedFile(previous, root, changedFiles))
                        pending.add(root);
                }
                Set<EObject> visited = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                Set<Long> ids = new HashSet<>();
                while (!pending.isEmpty())
                {
                    if (monitor.isCanceled())
                        throw new OperationCanceledException();
                    EObject object = pending.remove();
                    if (object.eIsProxy())
                        throw new IllegalStateException("Не удалось прочитать исходный объект: "
                            + localized(EcoreUtil.getURI(object)));
                    if (!visited.add(object) || object instanceof IBmObject bm && !ids.add(bm.bmGetId()))
                        continue;
                    if (isMetadataReferenceTarget(object))
                    {
                        URI old = EcoreUtil.getURI(object);
                        URI address = currentBase.appendSegment(old.lastSegment()).appendFragment(old.fragment());
                        EObject after = current.getEngine().resolve(address, object.eClass());
                        if (after == null || after.eIsProxy())
                        {
                            Global.tempLog("broken-links-commit", "deleted object=" + old);
                            deleted.add(fullName(old));
                            if (firstOnly)
                                return deleted;
                            // Именованные потомки покрываются префиксом удалённой цели.
                            continue;
                        }
                    }
                    if (object instanceof com._1c.g5.v8.dt.metadata.mdclass.BasicForm form && form.getForm() != null)
                    {
                        EObject content = form.getForm();
                        // Содержимое формы лежит в своём файле. В модель исходного состояния загружены только
                        // изменённые файлы: у неизменённой формы оно заглушка, и удалений в нём быть не может.
                        boolean skip = false;
                        if (content.eIsProxy())
                        {
                            URI address = EcoreUtil.getURI(content);
                            String path = previous.getPath(address.lastSegment(), content.eClass());
                            skip = path != null && !changedFiles.contains(path.replace('\\', '/'));
                            Global.tempLog("broken-links-commit", "form content proxy=" + address + " path=" + path
                                + " skip=" + skip);
                        }
                        if (!skip)
                            pending.add(content);
                    }
                    for (EReference containment : object.eClass().getEAllContainments())
                    {
                        if (containment.isDerived() || containment.isTransient() || containment.isVolatile())
                            continue;
                        Object value = object.eGet(containment, true);
                        if (value instanceof EObject child)
                            pending.add(child);
                        else if (value instanceof List<?> children)
                            for (Object child : children)
                                if (child instanceof EObject nested)
                                    pending.add(nested);
                    }
                }
                return deleted;
            }
        });
    }

    private static boolean inChangedFile(IComparisonDataSource source, EObject object, Set<String> changedFiles)
    {
        return inChangedFile(source, null, object, changedFiles);
    }

    private static boolean inChangedFile(IComparisonDataSource source,
        com._1c.g5.v8.dt.core.filesystem.IQualifiedNameFilePathConverter converter,
        EObject object, Set<String> changedFiles)
    {
        EObject root = EcoreUtil.getRootContainer(object);
        if (root instanceof IBmObject transientRoot && transientRoot.bmIsTransient())
            Global.tempLog("broken-links-commit", "transient root proxy=" + root.eIsProxy()
                + " class=" + root.eClass().getName() + " uri=" + EcoreUtil.getURI(root));
        // Заглушка (например, тело неизменённой формы) не привязана к модели: bmGetTopObject у неё недопустим.
        if (root instanceof IBmObject bm && !bm.bmIsTransient()
            && "command_interface_root".equals(bm.bmGetTopObject().bmGetFqn())
            || !scopes().containsKey(root.eClass()) && !isMetadataReferenceTarget(root))
            return false;
        String fqn = EcoreUtil.getURI(root).lastSegment();
        // Повторяет DtProjectDataSource.getPath: учитывает класс корня (описание и тело формы различаются).
        org.eclipse.core.runtime.IPath converted = source == null
            ? converter.getFilePath(org.eclipse.xtext.naming.QualifiedName.create(fqn), root.eClass()) : null;
        String path = source != null ? source.getPath(fqn, root.eClass())
            : converted != null ? converted.toPortableString() : null;
        return path != null && changedFiles.contains(path.replace('\\', '/'));
    }

    private static void collect(Iterator<? extends EObject> iterator, Set<Long> ids, List<EObject> owners,
        List<URI> unreadable, SubMonitor monitor)
    {
        collect(iterator, ids, owners, unreadable, monitor, object -> true);
    }

    private static void collect(Iterator<? extends EObject> iterator, Set<Long> ids, List<EObject> owners,
        List<URI> unreadable, SubMonitor monitor, java.util.function.Predicate<EObject> include)
    {
        Map<EClass, Set<EClass>> ownerScopes = scopes();
        Set<EObject> visitedObjects = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        ArrayDeque<EObject> pending = new ArrayDeque<>();
        while (iterator.hasNext())
        {
            monitor.checkCanceled();
            pending.add(iterator.next());
        }
        int visited = 0;
        while (!pending.isEmpty())
        {
            monitor.checkCanceled();
            EObject object = pending.remove();
            monitor.setWorkRemaining(Math.max(1, pending.size() + 1));
            monitor.worked(1);
            if (!include.test(object))
                continue;
            if (!visitedObjects.add(object)
                || object instanceof IBmObject bm && (!ids.add(bm.bmGetId())
                    || !bm.bmIsTransient() && "command_interface_root".equals(bm.bmGetTopObject().bmGetFqn())))
                continue;
            // Тело формы — внешний самостоятельный BM-объект, а не сохранённый containment.
            if (object instanceof com._1c.g5.v8.dt.metadata.mdclass.BasicForm form && form.getForm() != null)
                enqueueSavedChild(form.getForm(), pending, unreadable, include);
            if (object instanceof FormAttribute attribute && !attribute.getNotDefaultUseAlwaysAttributes().isEmpty()
                && features(object.eClass()).isEmpty())
                owners.add(object);
            if (!ownerScopes.containsKey(object.eClass()))
                continue;
            visited++;
            if (!features(object.eClass()).isEmpty())
                owners.add(object);
            for (EReference containment : object.eClass().getEAllContainments())
            {
                if (containment.isDerived() || containment.isTransient() || containment.isVolatile())
                    continue;
                Object value = object.eGet(containment, true);
                if (value instanceof EObject child)
                    enqueueSavedChild(child, pending, unreadable, include);
                else if (value instanceof List<?> children)
                    for (Object child : children)
                    {
                        monitor.checkCanceled();
                        if (child instanceof EObject nested)
                            enqueueSavedChild(nested, pending, unreadable, include);
                    }
            }
        }
        Global.tempLog("broken-links-project", "saved owner traversal visited=" + visited + " owners=" + owners.size());
    }

    /**
     * Вложенный объект без данных в модели (например, форма без файла Form.form) пропускается:
     * один такой объект не должен срывать поиск по всему проекту.
     */
    private static void enqueueSavedChild(EObject child, ArrayDeque<EObject> pending, List<URI> unreadable,
        java.util.function.Predicate<EObject> include)
    {
        if (!include.test(child))
            return;
        if (child.eIsProxy())
        {
            unreadable.add(EcoreUtil.getURI(child));
            return;
        }
        // При поиске по выделенному поддереву верхнего итератора нет; дубли отсечёт общий набор ids.
        pending.add(child);
    }

    private MdReferenceSupport() {}
}
