package tormozit.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static tormozit.tests.BslPartialValidationEditorTest.TIMEOUT;
import static tormozit.tests.BslPartialValidationEditorTest.await;
import static tormozit.tests.BslPartialValidationEditorTest.lines;
import static tormozit.tests.BslPartialValidationEditorTest.nanoTime;
import static tormozit.tests.BslPartialValidationEditorTest.validatedDocument;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.swt.widgets.Display;
import org.junit.Test;

import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;

/** Проверка отмены в редакторе модуля тестовой копии БСП. */
public final class BslCanceledValidationEditorTest
{
    @Test
    @SuppressWarnings("unchecked")
    public void canceledPartialValidationKeepsBothEdits() throws Exception
    {
        Display display = Display.getCurrent();
        assertNotNull("Запустите PDE JUnit в UI-потоке", display);
        String project = System.getProperty("comfort.test.project", "");
        String logDirectory = System.getProperty("comfort.test.logDir", "");
        assertFalse("Укажите -Dcomfort.test.project", project.isBlank());
        assertFalse("Укажите -Dcomfort.test.logDir", logDirectory.isBlank());
        String resource = "/" + project + "/src/CommonModules/УправлениеДоступомСлужебный/Module.bsl";
        String module = " module=platform:/resource" + resource + " ";
        Path timing = Path.of(logDirectory, "bsl-partial-validation-timing.log");
        Path progress = Path.of(logDirectory, "bsl-editor-validation-progress.log");
        var document = validatedDocument(display, resource, progress, module);
        var stamped = (IDocumentExtension4)document;
        String firstMethod = "ТекстЗапросаКоличестваОставшихсяЭлементовРегистра";
        String secondMethod = "ЗаполнитьДолиКоличестваЭлементовРегистра";
        String original = document.get();
        int first = original.indexOf("ВидКлючаДанных = ПоследнийОбновленныйЭлемент.ВидКлючаДанных;",
            original.indexOf("Функция " + firstMethod + "("));
        int second = original.indexOf("ДолиКоличестваЭлементов.Обработанных = 0.0;",
            original.indexOf("Процедура " + secondMethod + "("));
        assertTrue("В тестовом модуле должны быть оба тела методов", first >= 0 && second > first);
        String firstEdit = original.substring(0, first) + " " + original.substring(first);
        String bothEdits = firstEdit.substring(0, second + 1) + " " + firstEdit.substring(second + 1);

        String hookKey = "tormozit.editorValidation.progressPlan";
        Object originalHook = System.getProperties().get(hookKey);
        assertTrue("Вплетение плана проверки должно быть установлено", originalHook instanceof Consumer<?>);
        String issuesHookKey = "tormozit.editorValidation.issuesEnd";
        Object originalIssuesHook = System.getProperties().get(issuesHookKey);
        assertTrue("Вплетение слияния диагностик должно быть установлено", originalIssuesHook instanceof BiFunction<?, ?, ?>);
        var firstStamp = new AtomicLong(Long.MIN_VALUE);
        var retryStamp = new AtomicLong(Long.MIN_VALUE);
        var checked = new AtomicReference<Set<String>>();
        Consumer<Object[]> hook = plan ->
        {
            ((Consumer<Object[]>)originalHook).accept(plan);
            if (!(plan[0] instanceof Module model) || !resource.equals(model.eResource().getURI().toPlatformString(true))
                || !(plan[2] instanceof List<?> blocks) || retryStamp.get() != stamped.getModificationStamp())
                return;
            checked.set(blocks.stream().filter(Method.class::isInstance).map(Method.class::cast)
                .map(Method::getName).collect(Collectors.toSet()));
        };
        BiFunction<Object, Object, Object> issuesHook = (result, context) ->
        {
            if (context instanceof Object[] values && values[0] == document
                && firstStamp.get() == stamped.getModificationStamp() && values[1] instanceof IProgressMonitor monitor)
                monitor.setCanceled(true);
            return ((BiFunction<Object, Object, Object>)originalIssuesHook).apply(result, context);
        };
        System.getProperties().put(hookKey, hook);
        System.getProperties().put(issuesHookKey, issuesHook);
        try
        {
            long firstStart = System.nanoTime();
            document.replace(first, 0, " ");
            firstStamp.set(stamped.getModificationStamp());
            await(display, TIMEOUT, "Отмена первого частичного прохода", () -> lines(progress).stream()
                .filter(line -> line.contains(" phase=done ") && line.contains(module)
                    && line.contains(" result=Status CANCEL") && nanoTime(line) >= firstStart)
                .findFirst().orElse(null));
            assertTrue("Отменённая проверка должна сохранить baseline и первую правку", lines(timing).stream()
                .anyMatch(line -> line.contains(module) && line.contains(" phase=discard-validation ")
                    && line.contains(" at=issues-end stamp=" + firstStamp.get() + " partial=true baseline=true edits=1 recordedEdits=1")));
            assertEquals(firstEdit, document.get());
            long secondStart = System.nanoTime();
            document.replace(second + 1, 0, " ");
            retryStamp.set(stamped.getModificationStamp());
            String scope = await(display, TIMEOUT, "Следующая проверка обеих правок", () -> lines(timing).stream()
                .filter(line -> line.contains(" phase=scope ") && line.contains(module)
                    && line.contains(" stamp=" + retryStamp.get() + " ") && nanoTime(line) >= secondStart)
                .findFirst().orElse(null));
            assertTrue(scope, scope.contains(" partial=true ") && scope.contains(" edits=2 "));
            Set<String> verified = await(display, TIMEOUT, "Методы в плане повторной проверки", checked::get);
            assertTrue(verified.toString(), verified.containsAll(Set.of(firstMethod, secondMethod)));
            await(display, TIMEOUT, "Успешное завершение повторной проверки", () -> lines(progress).stream()
                .filter(line -> line.contains(" phase=done ") && line.contains(module)
                    && line.contains(" result=Status OK") && nanoTime(line) >= nanoTime(scope))
                .findFirst().orElse(null));
            assertEquals(bothEdits, document.get());
        }
        finally
        {
            System.getProperties().replace(hookKey, hook, originalHook);
            System.getProperties().replace(issuesHookKey, issuesHook, originalIssuesHook);
            if (bothEdits.equals(document.get()))
                document.replace(second + 1, 1, "");
            if (firstEdit.equals(document.get()))
                document.replace(first, 1, "");
        }
    }
}
