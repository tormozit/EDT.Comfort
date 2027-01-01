package tormozit;

import java.util.ArrayList;
import java.util.List;

import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;

/** Неизменяемый список простых операторов метода для текущей версии исходного AST. */
final class BslMethodStatements
{
    private static final BslSourceModelCache CACHE = new BslSourceModelCache();

    private BslMethodStatements()
    {
    }

    static List<SimpleStatement> get(Method method, String consumer)
    {
        return get(method, consumer, BslNodeLookup::checkCanceled);
    }

    static List<SimpleStatement> get(Method method, String consumer, Runnable checkCanceled)
    {
        checkCanceled.run();
        var resource = method.eResource();
        List<SimpleStatement> statements = resource == null ? collect(method, consumer, checkCanceled)
            : CACHE.getOrCreate(method, resource, () -> collect(method, consumer, checkCanceled));
        checkCanceled.run();
        return statements;
    }

    private static List<SimpleStatement> collect(Method method, String consumer, Runnable checkCanceled)
    {
        return BslIndexTimings.measure(method, consumer, "nodes-SimpleStatement", () -> {
            List<SimpleStatement> statements = new ArrayList<>();
            for (var nodes = method.eAllContents(); nodes.hasNext();)
            {
                checkCanceled.run();
                if (nodes.next() instanceof SimpleStatement statement)
                    statements.add(statement);
            }
            checkCanceled.run();
            return List.copyOf(statements);
        });
    }
}
