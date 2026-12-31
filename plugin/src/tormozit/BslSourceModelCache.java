package tormozit;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.BslPackage;

/** Кэш планов исходного BSL: привязка ссылок и расчёт типов не являются правкой исходника. */
final class BslSourceModelCache
{
    private record Key(BslSourceModelCache cache, Object key) {}
    private final boolean bindings;

    BslSourceModelCache()
    {
        this(false);
    }

    /** Индексу по объектам Variable нужны также изменения привязок featureEntries. */
    BslSourceModelCache(boolean bindings)
    {
        this.bindings = bindings;
    }

    <T> T get(Object key, Resource resource, Supplier<T> compute)
    {
        if (resource == null)
            return compute.get();
        SourceVersion version = version(resource);
        State state = bindings ? version.boundState : version.state;
        Key namespaced = new Key(this, key);
        @SuppressWarnings("unchecked")
        T known = (T)state.values.get(namespaced);
        if (known != null)
            return known;
        T result = compute.get();
        if (result != null)
            state.values.put(namespaced, result);
        return result;
    }

    static Object stamp(Resource resource)
    {
        return version(resource).state;
    }

    /** Служебная оболочка меняет область расчёта EDT, сохраняя исходную версию разбора. */
    static Runnable installTemporaryParse(XtextResource resource, IParseResult original, IParseResult wrapper) throws ReflectiveOperationException
    {
        Field field = XtextResource.class.getDeclaredField("parseResult"); //$NON-NLS-1$
        field.setAccessible(true);
        synchronized (resource)
        {
            SourceVersion source = version(resource);
            if (resource.getParseResult() != original || source.temporaryParse != null)
                return null;
            TemporaryParse temporary = new TemporaryParse(original, wrapper);
            source.temporaryParse = temporary;
            try
            {
                field.set(resource, wrapper);
            }
            catch (IllegalAccessException e)
            {
                source.temporaryParse = null;
                throw e;
            }
            return () ->
            {
                synchronized (resource)
                {
                    if (source.temporaryParse != temporary)
                        return;
                    try
                    {
                        if (resource.getParseResult() == wrapper)
                            field.set(resource, original);
                    }
                    catch (IllegalAccessException ignored)
                    {
                        // Ссылка на временный разбор всё равно освобождается.
                    }
                    finally
                    {
                        source.temporaryParse = null;
                    }
                }
            };
        }
    }

    <T> T getOrCreate(Object key, Resource resource, Supplier<T> create)
    {
        SourceVersion source = version(resource);
        Key namespaced = new Key(this, key);
        State state = bindings ? source.boundState : source.state;
        @SuppressWarnings("unchecked")
        T value = (T)state.values.computeIfAbsent(namespaced, ignored -> create.get());
        return value;
    }

    <T> T ready(Object key, Resource resource, Class<T> type)
    {
        SourceVersion snapshot = (SourceVersion)EcoreUtil.getAdapter(resource.eAdapters(), SourceVersion.class);
        if (snapshot == null || !snapshot.matches(resource))
            return null;
        return type.cast(snapshot.state.values.get(new Key(this, key)));
    }

    /** Снимает готовый результат для текущего разбора, не меняя версию исходника. */
    void invalidate(Object key, Resource resource)
    {
        SourceVersion snapshot = (SourceVersion)EcoreUtil.getAdapter(resource.eAdapters(), SourceVersion.class);
        if (snapshot == null || !snapshot.matches(resource))
            return;
        State state = bindings ? snapshot.boundState : snapshot.state;
        state.values.remove(new Key(this, key));
    }

    private static SourceVersion version(Resource resource)
    {
        SourceVersion version = (SourceVersion)EcoreUtil.getAdapter(resource.eAdapters(), SourceVersion.class);
        if (version != null && version.matches(resource))
            return version;
        synchronized (resource)
        {
            version = (SourceVersion)EcoreUtil.getAdapter(resource.eAdapters(), SourceVersion.class);
            if (version == null)
            {
                version = new SourceVersion();
                resource.eAdapters().add(version);
            }
            version.checkRoots(resource);
            return version;
        }
    }

    /** У этих служебных полей EDT derived=false/transient=false; это подтверждено API и логом прогона. */
    private static boolean computed(EStructuralFeature feature)
    {
        return feature.isDerived() || feature.isTransient()
            || binding(feature)
            || feature == BslPackage.Literals.VARIABLE__TYPE_STATE_PROVIDER
            || feature == BslPackage.Literals.METHOD__EVENT
            || feature == BslPackage.Literals.METHOD__USED
            || feature == BslPackage.Literals.INVOCATION__IS_SERVER_CALL;
    }

    private static boolean binding(EStructuralFeature feature)
    {
        return feature == BslPackage.Literals.STATIC_FEATURE_ACCESS__FEATURE_ENTRIES
            || feature == BslPackage.Literals.DYNAMIC_FEATURE_ACCESS__FEATURE_ENTRIES;
    }

    private static boolean bindingObject(Object notifier)
    {
        if (notifier instanceof com._1c.g5.v8.dt.bsl.model.FeatureEntry)
            return true;
        if (notifier instanceof EObject object)
            for (EObject current = object; current != null; current = current.eContainer())
                if (binding(current.eContainingFeature()))
                    return true;
        return false;
    }

    /** Учитываем также изменения внутри служебных объектов, например элементов featureEntries. */
    private static boolean computedObject(Object notifier)
    {
        if (!(notifier instanceof EObject object))
            return false;
        for (EObject current = object; current != null; current = current.eContainer())
            if (current.eContainingFeature() != null && computed(current.eContainingFeature()))
                return true;
        return false;
    }

    /** Расчёт, начатый до правки, может заполнить только старое состояние. */
    private static final class State
    {
        final Map<Object, Object> values = new ConcurrentHashMap<>();
    }

    private record TemporaryParse(IParseResult original, IParseResult wrapper) {}

    private static final class SourceVersion extends EContentAdapter
    {
        volatile State state = new State();
        volatile State boundState = new State();
        private volatile List<EObject> roots = List.of();
        private volatile IParseResult parseResult;
        private volatile TemporaryParse temporaryParse;
        boolean matches(Resource resource)
        {
            return roots.equals(resource.getContents()) && parseResult == sourceParse(resource);
        }

        private IParseResult sourceParse(Resource resource)
        {
            IParseResult actual = resource instanceof XtextResource xtext ? xtext.getParseResult() : null;
            TemporaryParse temporary = temporaryParse;
            return temporary != null && temporary.wrapper() == actual ? temporary.original() : actual;
        }

        /** ResourceImpl не обязан сообщать об изменении списка корней: перепарсинг проверяем и при чтении. */
        void checkRoots(Resource resource)
        {
            IParseResult parsed = sourceParse(resource);
            if (roots.equals(resource.getContents()) && parsed == parseResult)
                return;
            for (EObject previous : roots)
                if (!resource.getContents().contains(previous))
                    previous.eAdapters().remove(this);
            List<EObject> currentRoots = List.copyOf(resource.getContents());
            for (EObject root : currentRoots)
                if (!root.eAdapters().contains(this))
                    root.eAdapters().add(this);
            state = new State();
            boundState = new State();
            roots = currentRoots;
            parseResult = parsed;
        }

        @Override
        public boolean isAdapterForType(Object type)
        {
            return type == SourceVersion.class;
        }

        @Override
        public void notifyChanged(Notification notification)
        {
            super.notifyChanged(notification);
            if (notification.isTouch() || notification.getEventType() == Notification.RESOLVE
                || notification.getEventType() == Notification.REMOVING_ADAPTER)
                return;
            boolean ignored = computedObject(notification.getNotifier())
                || notification.getFeature() instanceof EStructuralFeature feature && computed(feature);
            if (notification.getNotifier() instanceof Resource)
            {
                int feature = notification.getFeatureID(Resource.class);
                ignored |= feature == Resource.RESOURCE__IS_MODIFIED || feature == Resource.RESOURCE__ERRORS
                    || feature == Resource.RESOURCE__WARNINGS || feature == Resource.RESOURCE__TIME_STAMP
                    || feature == Resource.RESOURCE__IS_TRACKING_MODIFICATION;
            }
            if (!ignored)
                state = new State();
            boolean bound = !ignored || bindingObject(notification.getNotifier())
                || notification.getFeature() instanceof EStructuralFeature feature && binding(feature);
            if (bound)
                boundState = new State();
        }
    }
}
