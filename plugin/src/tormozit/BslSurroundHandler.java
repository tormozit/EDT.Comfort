package tormozit;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ProjectScope;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.IScopeContext;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.ui.IEditorInput;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;

final class BslSurroundHandler
{
    enum SurroundKind
    {
        IF("Если", "Если ", " Тогда", "КонецЕсли;"),
        FOR_EACH("Для каждого", "Для каждого ", " Из  Цикл", "КонецЦикла;"),
        FOR_TO("Для по", "Для ", " =  По  Цикл", "КонецЦикла;"),
        WHILE("Пока", "Пока ", " Цикл", "КонецЦикла;"),
        TRY("Попытка", null, null, "КонецПопытки;"),
        REGION("#Область", "#Область ", " ", "#КонецОбласти"),
        PREPROC_IF("#Если", "#Если ", " Тогда", "#КонецЕсли");

        final String label;
        final String before;
        final String after;
        final String closing;

        SurroundKind(String label, String before, String after, String closing)
        {
            this.label = label;
            this.before = before;
            this.after = after;
            this.closing = closing;
        }
    }

    private BslSurroundHandler() {}

    static void surroundWith(BslXtextEditor editor, SurroundKind kind)
    {
        if (editor == null || kind == null)
            return;

        ISourceViewer viewer = editor.getInternalSourceViewer();
        if (viewer == null)
            return;

        Object sel = viewer.getSelectionProvider().getSelection();
        if (!(sel instanceof ITextSelection textSel))
            return;

        IDocument doc = viewer.getDocument();
        if (doc == null)
            return;

        try
        {
            int offset = textSel.getOffset();
            int length = textSel.getLength();
            String selected;
            String trailingBreaks = "";

            if (length > 0)
            {
                selected = doc.get(offset, length);
                int trailStart = trailingLineBreaksStart(selected);
                trailingBreaks = selected.substring(trailStart);
                selected = selected.substring(0, trailStart);
            }
            else
            {
                int line = doc.getLineOfOffset(offset);
                org.eclipse.jface.text.IRegion lineInfo = doc.getLineInformation(line);
                offset = lineInfo.getOffset();
                length = lineInfo.getLength();
                selected = doc.get(offset, length);
            }

            int firstLine = doc.getLineOfOffset(offset);
            String lineText = doc.get(
                doc.getLineInformation(firstLine).getOffset(),
                doc.getLineInformation(firstLine).getLength());
            String indent = extractIndent(lineText);

            // #Если и #Область сдвигают текст всегда только внутри одного тела метода.
            // За его пределами сдвиг разрешает снятый флажок «Не учитывать отступ для препроцессора»,
            // а вокруг обеих вставок оставляется пустая строка.
            boolean preprocessor = kind == SurroundKind.REGION || kind == SurroundKind.PREPROC_IF;
            boolean inMethod = preprocessor
                && withinSingleMethodBody(doc, offset, offset + selected.length());
            boolean shiftBody = !preprocessor || inMethod || preprocessorIndentAllowed(editor);
            String body = shiftBody ? indentBody(selected) : selected;
            String beforeOpen = preprocessor && !inMethod ? blankLineBeforeOpen(doc, offset) : "";
            String afterOpen = preprocessor && !inMethod && !body.isEmpty() && !startsWithBlankLine(body)
                ? "\n" : "";
            String beforeClose = preprocessor && !inMethod && !body.isEmpty() && !endsWithBlankLine(body)
                ? "\n" : "";

            String replacement;
            int cursorPos;
            int bodyOffset;

            if (kind == SurroundKind.TRY)
            {
                String tryOpen = indent + "Попытка\n";
                String tryExc = "\n" + indent + "Исключение\n";
                String tryClose = indent + kind.closing;
                replacement = tryOpen + body + tryExc + indent + "\n" + tryClose
                    + trailingBreaks;
                bodyOffset = tryOpen.length();
                cursorPos = offset + tryOpen.length() + body.length()
                    + tryExc.length() + indent.length();
            }
            else
            {
                String opening = indent + kind.before + kind.after;
                replacement = beforeOpen + opening + "\n" + afterOpen + body + "\n" + beforeClose
                    + indent + kind.closing + trailingBreaks;
                bodyOffset = beforeOpen.length() + opening.length() + 1 + afterOpen.length();
                cursorPos = offset + beforeOpen.length() + indent.length() + kind.before.length();
            }

            // Не через IXtextDocument.modify: правка текста внутри него не согласуется с моделью,
            // проверка модуля не запускается и маркеры ошибок залипают (как в IRSession.replaceDocumentRange).
            BslEditorFoldingHook.replaceSurroundedText(viewer, doc, offset, length, replacement,
                bodyOffset, selected.length(), shiftBody);

            int topBeforeReveal = viewer.getTopIndex();
            viewer.revealRange(cursorPos, 0);
            viewer.setSelectedRange(cursorPos, 0);
            viewer.getSelectionProvider().setSelection(
                new org.eclipse.jface.text.TextSelection(cursorPos, 0));
            Global.tempLog("bsl-surround-folding", "caret offset=" + cursorPos + " line=" + doc.getLineOfOffset(cursorPos) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " topBeforeReveal=" + topBeforeReveal + " top=" + viewer.getTopIndex()); //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (BadLocationException e)
        {
            Global.logError("BslSurroundHandler", "surroundWith(" + kind.label + ")", e);
        }
    }

    private static int trailingLineBreaksStart(String text)
    {
        int end = text.length();
        while (end > 0)
        {
            char c = text.charAt(end - 1);
            if (c != '\n' && c != '\r')
                break;
            end--;
        }
        return end;
    }

    private static String extractIndent(String text)
    {
        if (text == null || text.isEmpty())
            return "";
        for (int i = 0; i < text.length(); i++)
        {
            char c = text.charAt(i);
            if (c != ' ' && c != '\t')
                return text.substring(0, i);
        }
        return text;
    }

    private static String indentBody(String text)
    {
        if (text == null || text.isEmpty())
            return "";
        String[] lines = text.split("\\n", -1);
        StringBuilder sb = new StringBuilder(text.length() + lines.length);
        for (int i = 0; i < lines.length; i++)
        {
            if (i > 0)
                sb.append('\n');
            sb.append('\t').append(lines[i]);
        }
        return sb.toString();
    }

    /**
     * Выделение целиком лежит после строки объявления метода и не доходит до его
     * {@code КонецПроцедуры}/{@code КонецФункции}. Заголовок, конец метода, несколько методов
     * и код модуля сюда не входят.
     */
    private static boolean withinSingleMethodBody(IDocument doc, int startOffset, int endOffset)
        throws BadLocationException
    {
        if (doc == null || startOffset < 0 || endOffset < startOffset)
            return false;
        int firstLine = doc.getLineOfOffset(startOffset);
        int lastOffset = Math.max(startOffset, endOffset - 1);
        int lastLine = doc.getLineOfOffset(Math.min(lastOffset, Math.max(0, doc.getLength() - 1)));

        int declaration = -1;
        for (int line = firstLine; line >= 0; line--)
        {
            String text = lineText(doc, line);
            if (line < firstLine && GetRef.METHOD_END.matcher(text).find())
                return false;
            if (GetRef.METHOD_START.matcher(text).find())
            {
                declaration = line;
                break;
            }
        }
        if (declaration < 0 || declaration >= firstLine)
            return false;

        for (int line = firstLine; line <= lastLine; line++)
        {
            String text = lineText(doc, line);
            if (GetRef.METHOD_START.matcher(text).find() || GetRef.METHOD_END.matcher(text).find())
                return false;
        }
        return true;
    }

    /**
     * Штатный флажок снят: препроцессор даёт отступ и за пределами метода.
     * Узел {@code com.e1c.g5.v8.dt.formatter.bsl}, ключ {@code noindent_preprocessor}
     * (по умолчанию включён — отступ не учитывается). Учитывается копия настроек проекта.
     */
    private static boolean preprocessorIndentAllowed(BslXtextEditor editor)
    {
        return !Platform.getPreferencesService().getBoolean(
            BslFormatterHook.NODE, "noindent_preprocessor", true, preferenceContexts(editor)); //$NON-NLS-1$
    }

    private static IScopeContext[] preferenceContexts(BslXtextEditor editor)
    {
        if (InstanceScope.INSTANCE.getNode(BslFormatterHook.NODE)
            .getBoolean(BslFormatterHook.KEY_IGNORE_PROJECT, false))
            return new IScopeContext[] { InstanceScope.INSTANCE };
        IProject project = projectOf(editor);
        if (project == null || !project.isAccessible())
            return new IScopeContext[] { InstanceScope.INSTANCE };
        ProjectScope projectScope = new ProjectScope(project);
        if (!projectScope.getNode(BslFormatterHook.NODE).getBoolean("projectSpecificSettingsInited", false)) //$NON-NLS-1$
            return new IScopeContext[] { InstanceScope.INSTANCE };
        return new IScopeContext[] { projectScope, InstanceScope.INSTANCE };
    }

    private static IProject projectOf(BslXtextEditor editor)
    {
        IEditorInput input = editor.getEditorInput();
        if (input == null)
            return null;
        IFile file = input.getAdapter(IFile.class);
        return file == null ? null : file.getProject();
    }

    private static String lineText(IDocument doc, int line) throws BadLocationException
    {
        org.eclipse.jface.text.IRegion info = doc.getLineInformation(line);
        return doc.get(info.getOffset(), info.getLength());
    }

    /**
     * Пустая строка перед открывающей вставкой, если перед выделением уже есть текст.
     * В начале модуля и после уже пустой строки ничего не добавляется.
     * Выделение с середины строки сначала переносится на новую строку.
     */
    private static String blankLineBeforeOpen(IDocument doc, int offset) throws BadLocationException
    {
        if (offset <= 0 || offset > doc.getLength())
            return "";
        int line = doc.getLineOfOffset(offset);
        int lineStart = doc.getLineOffset(line);
        if (offset > lineStart && !doc.get(lineStart, offset - lineStart).isBlank())
            return "\n\n";
        if (line == 0)
            return "";
        return lineText(doc, line - 1).isBlank() ? "" : "\n";
    }

    private static boolean startsWithBlankLine(String text)
    {
        if (text == null || text.isEmpty())
            return false;
        int newline = text.indexOf('\n');
        if (newline < 0)
            return false;
        return text.substring(0, newline).replace("\r", "").isBlank();
    }

    private static boolean endsWithBlankLine(String text)
    {
        if (text == null || text.isEmpty())
            return false;
        int newline = text.lastIndexOf('\n');
        if (newline < 0)
            return false;
        return text.substring(newline + 1).replace("\r", "").isBlank();
    }
}
