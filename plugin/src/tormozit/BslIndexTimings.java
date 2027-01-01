package tormozit;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.Method;

/** Временные замеры построения индексов. По попаданиям в кэш записей нет. */
final class BslIndexTimings
{
    private static final ThreadLocal<Measurement> ACTIVE = new ThreadLocal<>();

    private BslIndexTimings()
    {
    }

    static <T extends EObject> List<T> collect(EObject scope, String consumer, Class<T> kind)
    {
        return measure(scope, consumer, "nodes-" + kind.getSimpleName(),
            () -> EcoreUtil2.getAllContentsOfType(scope, kind));
    }

    static <T> T measure(EObject scope, String consumer, String index, Supplier<T> build)
    {
        long entered = System.nanoTime();
        var resource = scope.eResource();
        var parse = resource instanceof XtextResource xtext ? xtext.getParseResult() : null;
        Measurement parent = ACTIVE.get();
        Measurement current = new Measurement();
        ACTIVE.set(current);
        T result = null;
        boolean completed = false;
        long started = System.nanoTime();
        try
        {
            result = build.get();
            completed = true;
            return result;
        }
        finally
        {
            long elapsed = System.nanoTime() - started;
            try
            {
                int size = result instanceof Collection<?> items ? items.size()
                    : result instanceof Map<?, ?> entries ? entries.size() : -1;
                Global.tempLog("bsl-index-builds", "index=" + index + " consumer=" + consumer
                    + " resourceId=" + System.identityHashCode(resource) + " parseId=" + System.identityHashCode(parse)
                    + " scopeId=" + System.identityHashCode(scope) + " status=" + (completed ? "ok" : "incomplete")
                    + " elapsedNs=" + elapsed + " selfNs=" + Math.max(0, elapsed - current.childrenNs)
                    + " size=" + size + " thread=" + Thread.currentThread().getId()
                    + " scope=" + (scope instanceof Method method ? method.getName() : scope.eClass().getName())
                    + " module=" + (resource == null ? null : resource.getURI()));
            }
            finally
            {
                if (parent == null)
                    ACTIVE.remove();
                else
                {
                    parent.childrenNs += System.nanoTime() - entered;
                    ACTIVE.set(parent);
                }
            }
        }
    }

    private static final class Measurement
    {
        long childrenNs;
    }
}
