package tormozit.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.ITextViewerExtension5;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Link;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.junit.Test;

import tormozit.GetRef;

public final class BslDocumentedMemberEditorTest
{
    private static final String PROPERTY = "ВариантЗапуска";
    private static final String RECEIVER = "КомандаОписание";
    private static final String USAGE = "ЗначениеЗаполнено(" + RECEIVER + "." + PROPERTY + ")";
    private static final String PROBLEM = "Неизвестное динамическое свойство";
    private static final String ADD = "Добавить в состав";
    private static final String DESCRIPTION_METHOD = "Функция СведенияОВнешнейОбработке(";
    private static final String KNOWN_COLUMN = "Представление";
    private static final Pattern DESCRIPTION = Pattern.compile("^[ \\t]*//[ \\t]*\\*+[ \\t]+ВариантЗапуска[ \\t]*-.*$",
        Pattern.MULTILINE);
    private static final Duration TIMEOUT = Duration.ofSeconds(25);

    @Test
    public void addFromProblemHoverAndRemoveInTheSameEditor() throws Exception
    {
        Display display = Display.getCurrent();
        assertNotNull("Запустите PDE JUnit с UI-потоком", display);
        var window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        assertNotNull("Откройте рабочее окно EDT", window);
        var page = window.getActivePage();
        String project = System.getProperty("comfort.test.project", "");
        assertFalse("Укажите -Dcomfort.test.project=<имя тестового проекта>", project.isBlank());
        String path = "/" + project + "/src/CommonModules/ДополнительныеОтчетыИОбработки/Module.bsl";
        var sourcePart = awaitValue("активный редактор " + path, () ->
        {
            var part = page.getActiveEditor();
            var active = GetRef.getActiveBslEditor(part);
            if (active == null || active.getInternalSourceViewer() == null
                || !(active.getInternalSourceViewer().getDocument() instanceof IXtextDocument doc)
                || doc.getResourceURI() == null || !path.equals(doc.getResourceURI().toPlatformString(true)))
                return null;
            return part;
        });
        var editor = GetRef.getActiveBslEditor(sourcePart);
        var viewer = editor.getInternalSourceViewer();
        var document = (IXtextDocument)viewer.getDocument();
        assertFalse("Исходный тестовый модуль должен быть сохранён", editor.isDirty());
        assertTrue("Тестовый модуль должен быть доступен для редактирования", editor.isEditable());

        String saved = document.get();
        Insertion initialColumn = findColumn(saved);
        if (initialColumn != null)
            assertTrue("На тестовой копии задайте -Dcomfort.test.prepareExistingColumn=true",
                Boolean.getBoolean("comfort.test.prepareExistingColumn"));
        String original = initialColumn == null ? saved : initialColumn.remove(saved);
        usage(original);

        Point cursor = display.getCursorLocation();
        Insertion inserted = null;
        try
        {
            if (initialColumn != null)
                document.replace(initialColumn.offset(), initialColumn.text().length(), "");
            await("исходная диагностика", () -> problem(viewer, usage(document.get())));
            Link add = addLink(display, viewer);
            add.notifyListeners(SWT.Selection, new Event());

            await("вставка из гиперссылки", () -> !original.equals(document.get()));
            inserted = insertion(original, document.get());
            int definition = inserted.offset() + inserted.text().indexOf(PROPERTY);
            assertTrue("Исправление должно редактировать несохранённый документ", editor.isDirty());

            page.activate(sourcePart);
            await("снятие диагностики после вставки", () -> !problem(viewer, usage(document.get())));
            verifyReceiverHover(display, viewer, true);
            String documentedType = inserted.text().substring(inserted.text().indexOf('-') + 1).strip();
            if (!documentedType.isEmpty())
            {
                hover(viewer, usage(document.get()) + 1);
                awaitValue("тип колонки в подсказке при наведении на имя", () ->
                {
                    String text = popupText(display, viewer);
                    return text.contains(documentedType) ? text : null;
                });
            }
            verifyCompletion(display, viewer, true, documentedType);
            goToDefinition(window.getService(IHandlerService.class), viewer, usage(document.get()));
            await("переход к имени вставленной колонки",
                () -> viewer.getSelectedRange().equals(new Point(definition, PROPERTY.length())));

            assertEquals("Перед удалением в документе должна быть только вставка теста", inserted.apply(original),
                document.get());
            document.replace(inserted.offset(), inserted.text().length(), "");
            assertEquals(original, document.get());
            await("возврат диагностики после удаления", () -> problem(viewer, usage(document.get())));
            verifyReceiverHover(display, viewer, false);
            verifyCompletion(display, viewer, false, "");
            addLink(display, viewer);
        }
        finally
        {
            // Убираем только вставку этого теста, если она по-прежнему единственное изменение.
            if (inserted != null && inserted.apply(original).equals(document.get()))
                document.replace(inserted.offset(), inserted.text().length(), "");
            if (initialColumn != null && original.equals(document.get()))
                document.replace(initialColumn.offset(), 0, initialColumn.text());
            if (saved.equals(document.get()) && editor.isDirty())
                editor.doRevertToSaved();
            display.setCursorLocation(cursor);
        }
    }

    private static Link addLink(Display display, ISourceViewer viewer) throws Exception
    {
        hover(viewer, usage(viewer.getDocument().get()) + 1);
        return awaitValue("видимая гиперссылка «" + ADD + "» в подсказке диагностики", () ->
            popupControls(display, viewer, Link.class).stream()
                .filter(link -> link.getText().contains(ADD) && link.getText().contains("Команды")
                    && link.getText().contains("СведенияОВнешнейОбработке"))
                .findFirst().orElse(null));
    }

    private static void verifyReceiverHover(Display display, ISourceViewer viewer, boolean present) throws Exception
    {
        hover(viewer, usage(viewer.getDocument().get()) - RECEIVER.length());
        String hint = awaitValue("подсказка при наведении с составом строки", () ->
        {
            String text = popupText(display, viewer);
            return text.contains(KNOWN_COLUMN) && (!present || text.contains(PROPERTY)) ? text : null;
        });
        assertEquals("Состав в подсказке при наведении", present, hint.contains(PROPERTY));
    }

    private static void verifyCompletion(Display display, ISourceViewer viewer, boolean present, String documentedType)
        throws Exception
    {
        focusAt(viewer, usage(viewer.getDocument().get()));
        ((ITextOperationTarget)viewer).doOperation(ISourceViewer.CONTENTASSIST_PROPOSALS);
        Table table = awaitValue("список автодополнения со штатной колонкой", () ->
            popupControls(display, viewer, Table.class).stream()
                .filter(candidate -> !proposals(candidate, KNOWN_COLUMN).isEmpty()
                    && (!present || !proposals(candidate, PROPERTY).isEmpty()))
                .findFirst().orElse(null));
        try
        {
            List<TableItem> matching = proposals(table, PROPERTY);
            assertEquals("Число предложений для " + PROPERTY, present ? 1 : 0, matching.size());
            if (present)
            {
                TableItem proposal = matching.get(0);
                table.setSelection(proposal);
                Event select = new Event();
                select.item = proposal;
                table.notifyListeners(SWT.Selection, select);
                awaitValue("боковая подсказка колонки из списка", () ->
                {
                    if (table.isDisposed() || table.getSelectionIndex() < 0
                        || table.getItem(table.getSelectionIndex()) != proposal)
                        return null;
                    String text = popupText(display, viewer);
                    boolean describesMember = documentedType.isEmpty()
                        ? text.contains(PROPERTY) || text.contains("Тип:")
                        : text.contains(documentedType);
                    return !text.contains(PROBLEM) && describesMember ? text : null;
                });
            }
        }
        finally
        {
            if (!table.isDisposed())
            {
                assertTrue("Не удалось закрыть список автодополнения", display.post(escape(SWT.KeyDown)));
                assertTrue("Не удалось отпустить Escape", display.post(escape(SWT.KeyUp)));
                await("закрытие списка автодополнения", () -> table.isDisposed() || !table.isVisible());
            }
        }
    }

    private static List<TableItem> proposals(Table table, String name)
    {
        List<TableItem> result = new ArrayList<>();
        Pattern word = Pattern.compile("(?<![\\p{L}\\p{N}_])" + Pattern.quote(name) + "(?![\\p{L}\\p{N}_])");
        for (TableItem item : table.getItems())
        {
            if (item.getData() instanceof ICompletionProposal proposal
                && word.matcher(proposal.getDisplayString()).find())
                result.add(item);
        }
        return result;
    }

    private static void goToDefinition(IHandlerService handlers, ISourceViewer viewer, int offset) throws Exception
    {
        focusAt(viewer, offset + 1);
        handlers.executeCommand("tormozit.GoToDefinition", null);
    }

    private static Event escape(int type)
    {
        Event event = new Event();
        event.type = type;
        event.keyCode = SWT.ESC;
        event.character = SWT.ESC;
        return event;
    }

    private static boolean problem(ISourceViewer viewer, int offset)
    {
        var annotations = viewer.getAnnotationModel();
        for (var iterator = annotations.getAnnotationIterator(); iterator.hasNext();)
        {
            var annotation = iterator.next();
            var position = annotations.getPosition(annotation);
            if (position != null && !annotation.isMarkedDeleted() && position.includes(offset)
                && annotation.getText() != null && annotation.getText().contains(PROBLEM))
                return true;
        }
        return false;
    }

    private static void focusAt(ISourceViewer viewer, int offset)
    {
        viewer.getTextWidget().setFocus();
        viewer.setSelectedRange(offset, 0);
        viewer.revealRange(offset, 1);
    }

    private static void hover(ISourceViewer viewer, int offset)
    {
        focusAt(viewer, offset);
        StyledText widget = viewer.getTextWidget();
        int visibleOffset = ((ITextViewerExtension5)viewer).modelOffset2WidgetOffset(offset);
        assertTrue("Позиция подсказки должна быть видна в редакторе", visibleOffset >= 0);
        Point character = widget.getLocationAtOffset(visibleOffset);
        Display display = widget.getDisplay();
        display.setCursorLocation(widget.toDisplay(character.x + 2, character.y + widget.getLineHeight() / 2));
    }

    private static String popupText(Display display, ISourceViewer viewer)
    {
        List<String> texts = new ArrayList<>();
        for (Browser browser : popupControls(display, viewer, Browser.class))
        {
            try
            {
                Object value = browser.evaluate("return document.body ? document.body.innerText : ''");
                if (value instanceof String text)
                    texts.add(text);
            }
            catch (SWTException pending)
            {
                if (pending.code != SWT.ERROR_FAILED_EVALUATE)
                    throw pending;
            }
        }
        for (StyledText text : popupControls(display, viewer, StyledText.class))
            texts.add(text.getText());
        return String.join("\n", texts);
    }

    private static <T extends Control> List<T> popupControls(Display display, ISourceViewer viewer, Class<T> type)
    {
        List<T> result = new ArrayList<>();
        Shell workbench = viewer.getTextWidget().getShell();
        for (Shell shell : display.getShells())
        {
            if (shell != workbench && shell.isVisible())
                collect(shell, type, result);
        }
        return result;
    }

    private static <T extends Control> void collect(Control control, Class<T> type, List<T> result)
    {
        if (!control.isVisible())
            return;
        if (type.isInstance(control))
            result.add(type.cast(control));
        if (control instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
                collect(child, type, result);
        }
    }

    private static int usage(String text)
    {
        int start = text.indexOf(USAGE);
        assertTrue("В тестовом модуле должно быть единственное контрольное обращение",
            start >= 0 && start == text.lastIndexOf(USAGE));
        return start + USAGE.indexOf(PROPERTY);
    }

    private static int descriptionStart(String text)
    {
        int method = text.indexOf(DESCRIPTION_METHOD);
        assertTrue("Описание СведенияОВнешнейОбработке отсутствует", method >= 0);
        int commands = text.lastIndexOf("* Команды - ТаблицаЗначений", method);
        assertTrue("Описание таблицы Команды отсутствует", commands >= 0);
        return commands;
    }

    private static Insertion insertion(String original, String edited)
    {
        int delta = edited.length() - original.length();
        Insertion insertion = findColumn(edited);
        assertNotNull("В описании возвращаемого значения должна появиться строка колонки", insertion);
        assertEquals("Вставка должна менять ровно одну строку", delta, insertion.text().length());
        assertEquals("Исправление должно изменить только описание колонки", edited, insertion.apply(original));
        return insertion;
    }

    private static Insertion findColumn(String text)
    {
        var fieldLine = DESCRIPTION.matcher(text).region(descriptionStart(text), text.indexOf(DESCRIPTION_METHOD));
        if (!fieldLine.find())
            return null;
        int start = fieldLine.start();
        int end = text.indexOf('\n', start);
        assertTrue("Для строки колонки нужен перевод строки", end >= 0);
        assertFalse("В описании должна быть единственная строка колонки", fieldLine.find());
        return new Insertion(start, text.substring(start, end + 1));
    }

    private record Insertion(int offset, String text)
    {
        String apply(String source)
        {
            return source.substring(0, offset) + text + source.substring(offset);
        }

        String remove(String source)
        {
            return source.substring(0, offset) + source.substring(offset + text.length());
        }
    }

    private static void await(String stage, Supplier<Boolean> condition) throws Exception
    {
        awaitValue(stage, () -> condition.get() ? Boolean.TRUE : null);
    }

    private static <T> T awaitValue(String stage, Supplier<T> check) throws Exception
    {
        Display display = Display.getCurrent();
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        do
        {
            T value = check.get();
            if (value != null)
                return value;
            if (!display.readAndDispatch())
                Thread.sleep(15);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("Тайм-аут: " + stage);
    }
}



