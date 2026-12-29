package tormozit;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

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
    private static final String TYPE_CACHE_LOG = "bsl-type-cache-lifecycle";
    private final boolean bindings;
    private final boolean traceTypeSnapshots;

    BslSourceModelCache()
    {
        this(false);
    }

    /** Индексу по объектам Variable нужны также изменения привязок featureEntries. */
    BslSourceModelCache(boolean bindings)
    {
        this(bindings, false);
    }

    BslSourceModelCache(boolean bindings, boolean traceTypeSnapshots)
    {
        this.bindings = bindings;
        this.traceTypeSnapshots = traceTypeSnapshots;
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
    static Runnable installTemporaryParse(XtextResource resource, IParseResult original, IParseResult wrapper,
        String method) throws ReflectiveOperationException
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
            source.logTemporaryParse(resource, "install-temporary-parse", temporary, method, "");
            return () ->
            {
                synchronized (resource)
                {
                    if (source.temporaryParse != temporary)
                        return;
                    boolean restored = false;
                    try
                    {
                        if (resource.getParseResult() == wrapper)
                        {
                            field.set(resource, original);
                            restored = true;
                        }
                    }
                    catch (IllegalAccessException e)
                    {
                        Global.tempLogException(TYPE_CACHE_LOG, "restore-temporary-parse method=" + method, e);
                    }
                    finally
                    {
                        source.temporaryParse = null;
                        source.logTemporaryParse(resource, "restore-temporary-parse", temporary, method,
                            " restored=" + restored);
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
        if (traceTypeSnapshots)
        {
            source.typeSnapshotKey = namespaced;
            state.typeSnapshotRequested = true;
        }
        @SuppressWarnings("unchecked")
        T value = (T)state.values.computeIfAbsent(namespaced, ignored ->
        {
            T created = create.get();
            if (traceTypeSnapshots)
                Global.tempLog(TYPE_CACHE_LOG, "event=create-snapshot" + resourceTrace(resource, source.parseResult)
                    + " state=" + id(state) + " currentState=" + id(source.state) + " snapshot=" + id(created)
                    + " initiator=" + initiator());
            return created;
        });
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
                version = new SourceVersion(resource);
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

    private static String resourceTrace(Resource resource, Object ast)
    {
        var uri = resource != null ? resource.getURI() : null;
        return " module=" + uri + " revision=" + FunctionReturnTypes.knownContextRevision(uri)
            + " resource=" + id(resource) + " ast=" + id(ast) + " thread=" + Thread.currentThread().getName();
    }

    private static String id(Object object)
    {
        return object == null ? "null" : Integer.toHexString(System.identityHashCode(object));
    }

    private static String initiator()
    {
        return StackWalker.getInstance().walk(frames -> frames
            .dropWhile(frame -> frame.getClassName().startsWith(BslSourceModelCache.class.getName()))
            .filter(frame -> !frame.getClassName().startsWith("org.eclipse.emf.common.notify.impl.")
                && !frame.getClassName().startsWith("org.eclipse.emf.ecore.util.EContentAdapter")
                && !frame.getClassName().equals("java.util.concurrent.ConcurrentHashMap"))
            .limit(18).map(StackWalker.StackFrame::toString).collect(Collectors.joining(" <- ", "[", "]")));
    }

    private static String notificationKind(Notification notification)
    {
        return switch (notification.getEventType())
        {
            case Notification.SET -> "SET";
            case Notification.UNSET -> "UNSET";
            case Notification.ADD -> "ADD";
            case Notification.ADD_MANY -> "ADD_MANY";
            case Notification.REMOVE -> "REMOVE";
            case Notification.REMOVE_MANY -> "REMOVE_MANY";
            case Notification.MOVE -> "MOVE";
            default -> Integer.toString(notification.getEventType());
        };
    }

    /** Расчёт, начатый до правки, может заполнить только старое состояние. */
    private static final class State
    {
        final Map<Object, Object> values = new ConcurrentHashMap<>();
        volatile boolean typeSnapshotRequested;
    }

    private record TemporaryParse(IParseResult original, IParseResult wrapper) {}

    private static final class SourceVersion extends EContentAdapter
    {
        volatile State state = new State();
        volatile State boundState = new State();
        private volatile List<EObject> roots = List.of();
        private volatile IParseResult parseResult;
        private volatile TemporaryParse temporaryParse;
        private final WeakReference<Resource> resource;
        private volatile Key typeSnapshotKey;

        SourceVersion(Resource resource)
        {
            this.resource = new WeakReference<>(resource);
        }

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
            State previousState = state;
            Object oldParse = parseResult;
            boolean rootsChanged = !roots.equals(currentRoots);
            State next = new State();
            state = next;
            boundState = new State();
            roots = currentRoots;
            parseResult = parsed;
            if (previousState.typeSnapshotRequested)
                logReset(previousState, next, oldParse, parsed,
                    " reason=roots-or-parse rootsChanged=" + rootsChanged + " parseChanged=" + (oldParse != parsed));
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
            {
                State previousState = state;
                Object oldParse = parseResult;
                State next = new State();
                state = next;
                if (previousState.typeSnapshotRequested)
                {
                    Resource current = resource.get();
                    Object actualParse = sourceParse(current);
                    Object notifier = notification.getNotifier();
                    String owner = notifier instanceof EObject object ? object.eClass().getName()
                        : notifier != null ? notifier.getClass().getName() : "null";
                    String feature = notification.getFeature() instanceof EStructuralFeature structural
                        ? structural.getEContainingClass().getName() + "." + structural.getName()
                            + " derived=" + structural.isDerived() + " transient=" + structural.isTransient()
                        : notifier instanceof Resource ? "resource-id:" + notification.getFeatureID(Resource.class) : "unknown";
                    logReset(previousState, next, oldParse, actualParse, " reason=model-notification"
                        + " notification=" + notificationKind(notification) + " notifier=" + owner
                        + " notifierId=" + id(notifier) + " feature=" + feature + " position=" + notification.getPosition());
                }
            }
            boolean bound = !ignored || bindingObject(notification.getNotifier())
                || notification.getFeature() instanceof EStructuralFeature feature && binding(feature);
            if (bound)
                boundState = new State();
        }

        private void logTemporaryParse(XtextResource resource, String event, TemporaryParse temporary, String method,
            String detail)
        {
            State current = state;
            Global.tempLog(TYPE_CACHE_LOG, "event=" + event + resourceTrace(resource, resource.getParseResult())
                + " method=" + method + " originalParse=" + id(temporary.original())
                + " temporaryParse=" + id(temporary.wrapper()) + " state=" + id(current)
                + " snapshot=" + id(typeSnapshot(current)) + detail);
        }

        private Object typeSnapshot(State state)
        {
            Key key = typeSnapshotKey;
            return key != null ? state.values.get(key) : null;
        }

        private void logReset(State previous, State next, Object oldParse, Object actualParse, String reason)
        {
            Global.tempLog(TYPE_CACHE_LOG, "event=reset-source-state" + resourceTrace(resource.get(), actualParse)
                + " oldState=" + id(previous) + " newState=" + id(next) + " oldSnapshot=" + id(typeSnapshot(previous))
                + " oldAst=" + id(oldParse) + " sameAst=" + (oldParse == actualParse) + reason
                + " initiator=" + initiator());
        }
    }
}
