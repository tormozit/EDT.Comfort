import java.io.DataOutput;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.emf.common.util.BasicEList;
import org.eclipse.xtext.util.CancelIndicator;

import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.TypeItem;

/** Проверяет передачу сигнатуры записанного типа из сравнения индекса в публикацию. */
public final class BslExportIndexSignatureReuseTest
{
    public static void main(String[] args) throws Exception
    {
        var owner = Class.forName("tormozit.BslTypesComputerHook$PublishedReturns");
        var compare = owner.getDeclaredMethod("compareIndex", Map.class, Map.class, CancelIndicator.class);
        compare.setAccessible(true);
        String serverKey = "Данные$Сервер";
        String clientKey = "Данные$Клиент";
        var oldReturn = new IndexReturn("строка");
        var serverReturn = new IndexReturn("строка");
        var clientReturn = new IndexReturn("число");
        Object delta = compare.invoke(null, Map.of(serverKey, oldReturn),
            Map.of(serverKey, serverReturn, clientKey, clientReturn), CancelIndicator.NullImpl);

        var changed = delta.getClass().getDeclaredMethod("changedKeys");
        changed.setAccessible(true);
        equal(Set.of(clientKey), changed.invoke(delta), "изменения записей по вариантам вызова");
        equal(1, oldReturn.reads, "старый возвращаемый тип прочитан один раз");
        equal(1, serverReturn.reads, "новый серверный тип прочитан один раз");
        equal(1, clientReturn.reads, "новый клиентский тип прочитан один раз");

        var signatures = delta.getClass().getDeclaredMethod("returnSignatures");
        signatures.setAccessible(true);
        var ready = (Map<?, ?>)signatures.invoke(delta);
        if (ready.get(serverKey) == null || ready.get(clientKey) == null || ready.get(serverKey).equals(ready.get(clientKey)))
            throw new AssertionError("У каждой записи индекса должна быть собственная сигнатура возврата");

        var export = owner.getDeclaredMethod("export", BslContextDefMethod.class, String.class, delta.getClass());
        export.setAccessible(true);
        Object server = export.invoke(null, method(null), serverKey, delta);
        Object client = export.invoke(null, method(null), clientKey, delta);
        var fingerprint = server.getClass().getDeclaredMethod("type");
        fingerprint.setAccessible(true);
        var indexed = server.getClass().getDeclaredMethod("indexed");
        indexed.setAccessible(true);
        equal(ready.get(serverKey), fingerprint.invoke(server), "публикация получила серверную сигнатуру из индекса");
        equal(ready.get(clientKey), fingerprint.invoke(client), "публикация получила клиентскую сигнатуру из индекса");
        equal(true, indexed.invoke(server), "источник сигнатуры серверного метода");
        equal(true, indexed.invoke(client), "источник сигнатуры клиентского метода");

        var fallbackReads = new AtomicInteger();
        Object absentEntry = export.invoke(null, method(fallbackReads), "ДругойМетод$Сервер", delta);
        Object noIndex = export.invoke(null, method(fallbackReads), serverKey, null);
        equal(2, fallbackReads.get(), "запасной расчёт вызван один раз для каждого отсутствующего значения");
        equal(false, indexed.invoke(absentEntry), "нет записи метода в индексе");
        equal(false, indexed.invoke(noIndex), "нет индекса публикации");
        equal(fingerprint.invoke(absentEntry), fingerprint.invoke(noIndex), "запасные сигнатуры одного типа совпадают");
        if (!(fingerprint.invoke(noIndex) instanceof String value) || value.isEmpty())
            throw new AssertionError("Запасной расчёт должен вернуть сигнатуру типа");
        System.out.println("PASS повторное использование сигнатур экспортного индекса и запасной расчёт");
    }

    private static BslContextDefMethod method(AtomicInteger reads)
    {
        return (BslContextDefMethod)Proxy.newProxyInstance(BslContextDefMethod.class.getClassLoader(),
            new Class<?>[] { BslContextDefMethod.class }, (proxy, member, args) -> switch (member.getName())
            {
                case "getName" -> "Данные";
                case "getRetValType" -> {
                    if (reads == null)
                        throw new AssertionError("Готовая сигнатура найдена, но публикация снова читает тип");
                    reads.incrementAndGet();
                    var type = McoreFactory.eINSTANCE.createType();
                    type.setName("String");
                    var returns = new BasicEList<TypeItem>();
                    returns.add(type);
                    yield returns;
                }
                default -> throw new AssertionError("Неожиданный вызов " + member.getName());
            });
    }

    private static void equal(Object expected, Object actual, String scenario)
    {
        if (!java.util.Objects.equals(expected, actual))
            throw new AssertionError(scenario + ". Ожидалось " + expected + ", получено " + actual);
    }

    private static final class IndexReturn
    {
        private final String returnType;
        private int reads;

        IndexReturn(String returnType)
        {
            this.returnType = returnType;
        }

        @SuppressWarnings("unused")
        private void serializeReturnTypes(DataOutput output) throws IOException
        {
            reads++;
            output.writeUTF(returnType);
        }
    }
}
