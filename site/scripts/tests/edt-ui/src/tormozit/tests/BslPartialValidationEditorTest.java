package tormozit.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.junit.Test;

import tormozit.GetRef;

/** Запуск PDE JUnit в UI-потоке с открытым сохранённым модулем тестовой копии БСП. */
public final class BslPartialValidationEditorTest
{
    private static final String METHOD = "УдалитьПоляНеиспользуемыхВидовДоступа";
    private static final String CONDITION = "И Не Результат.ЕстьФункцияПравоДоступаИлиРольДоступна";
    private static final String EDITED_CONDITION = "И Не (Результат.ЕстьФункцияПравоДоступаИлиРольДоступна)";
    private static final Pattern SCOPE_TIME = Pattern.compile(" nanoTime=(\\d+) ");
    private static final Pattern METHODS = Pattern.compile(" selected=(\\d+) originalMethods=(\\d+) ");
    private static final Pattern EDITS = Pattern.compile(" edits=[1-9][0-9]* ");
    private static final Duration BASELINE_TIMEOUT = Duration.ofMinutes(5);
    static final Duration TIMEOUT = Duration.ofSeconds(100);

    @Test
    public void typePreservingCodeEditNarrowsValidationAfterComparison() throws Exception
    {
        Display display = Display.getCurrent();
        assertNotNull("Запустите PDE JUnit в UI-потоке", display);
        String project = System.getProperty("comfort.test.project", "");
        String logDirectory = System.getProperty("comfort.test.logDir", "");
        assertFalse("Укажите -Dcomfort.test.project", project.isBlank());
        assertFalse("Укажите -Dcomfort.test.logDir с каталогом temp-logs тестовой EDT", logDirectory.isBlank());
        String resource = "/" + project + "/src/CommonModules/УправлениеДоступомСлужебный/Module.bsl";
        String module = " module=platform:/resource" + resource + " ";
        Path timing = Path.of(logDirectory, "bsl-partial-validation-timing.log");
        Path progress = Path.of(logDirectory, "bsl-editor-validation-progress.log");

        var document = validatedDocument(display, resource, progress, module);

        String original = document.get();
        int declaration = original.lastIndexOf("Процедура " + METHOD + "(");
        assertTrue("В модуле отсутствует «" + METHOD + "»", declaration >= 0);
        int condition = original.indexOf(CONDITION, declaration);
        assertTrue("В процедуре отсутствует проверяемое условие", condition > declaration
            && condition < original.indexOf("КонецПроцедуры", declaration));
        String edited = original.substring(0, condition) + EDITED_CONDITION
            + original.substring(condition + CONDITION.length());

        try
        {
            long firstStart = System.nanoTime();
            document.replace(condition, CONDITION.length(), EDITED_CONDITION);
            assertEquals(edited, document.get());
            verifyTypeComparison(display, document, timing, progress, module, firstStart);

            long secondStart = System.nanoTime();
            document.replace(condition, EDITED_CONDITION.length(), CONDITION);
            assertEquals(original, document.get());
            verifyTypeComparison(display, document, timing, progress, module, secondStart);
        }
        finally
        {
            if (edited.equals(document.get()))
                document.replace(condition, EDITED_CONDITION.length(), CONDITION);
        }
    }

    static IXtextDocument validatedDocument(Display display, String resource, Path progress, String module)
        throws InterruptedException
    {
        var page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
        var editor = await(display, BASELINE_TIMEOUT, "Открытый редактор " + resource, () ->
        {
            var active = GetRef.getActiveBslEditor(page.getActiveEditor());
            if (active == null || active.getInternalSourceViewer() == null
                || !(active.getInternalSourceViewer().getDocument() instanceof IXtextDocument doc)
                || doc.getResourceURI() == null || !resource.equals(doc.getResourceURI().toPlatformString(true)))
                return null;
            return active;
        });
        assertFalse("Исходный модуль должен быть сохранён", editor.isDirty());
        assertTrue("Редактор должен быть доступен для записи", editor.isEditable());
        await(display, BASELINE_TIMEOUT, "Исходная проверка модуля должна завершиться", () -> lines(progress).stream()
            .filter(line -> line.contains(" phase=done ") && line.contains(module) && line.contains(" result=Status OK"))
            .findFirst().orElse(null));
        return (IXtextDocument)editor.getInternalSourceViewer().getDocument();
    }

    private static void verifyTypeComparison(Display display, IXtextDocument document, Path timing, Path progress,
        String module, long start) throws InterruptedException
    {
        long stamp = ((IDocumentExtension4)document).getModificationStamp();
        String scope = await(display, TIMEOUT, "План проверки после правки кода", () -> lines(timing).stream()
            .filter(line -> line.contains(" phase=scope ") && line.contains(module)
                && line.contains(" stamp=" + stamp + " ") && EDITS.matcher(line).find() && nanoTime(line) >= start)
            .findFirst().orElse(null));
        var time = SCOPE_TIME.matcher(scope);
        assertTrue(scope, time.find());
        long scopeTime = Long.parseLong(time.group(1));
        String done = await(display, TIMEOUT, "Окончание проверки после правки кода", () -> lines(progress).stream()
            .filter(line -> line.contains(" phase=done ") && line.contains(module)
                && line.contains(" result=Status OK") && nanoTime(line) >= scopeTime)
            .findFirst().orElse(null));
        System.out.printf("Правка → план: %.0f мс. Правка → конец проверки: %.0f мс.%n",
            (scopeTime - start) / 1e6, (nanoTime(done) - start) / 1e6);
        assertTrue(scope, scope.contains(" partial=true ") && scope.contains(" primary=" + METHOD + " "));
        assertTrue(scope, scope.contains(" comparedTypes=true "));
        var methods = METHODS.matcher(scope);
        assertTrue(scope, methods.find());
        int selected = Integer.parseInt(methods.group(1));
        int original = Integer.parseInt(methods.group(2));
        assertTrue(scope, original >= 100 && selected > 0 && selected < original);
    }

    static long nanoTime(String line)
    {
        int start = line.indexOf(" nanoTime=") + " nanoTime=".length();
        return Long.parseLong(line.substring(start, line.indexOf(' ', start)));
    }

    static List<String> lines(Path file)
    {
        try
        {
            return Files.exists(file) ? Files.readAllLines(file) : List.of();
        }
        catch (java.io.IOException failure)
        {
            throw new java.io.UncheckedIOException(failure);
        }
    }

    static <T> T await(Display display, Duration timeout, String description, Supplier<T> supplier)
        throws InterruptedException
    {
        long deadline = System.nanoTime() + timeout.toNanos();
        do
        {
            while (display.readAndDispatch())
            {
                // Доставляем события редактора и проверок EDT.
            }
            T value = supplier.get();
            if (value != null)
                return value;
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);
        throw new AssertionError(description);
    }
}
