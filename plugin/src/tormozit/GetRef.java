package tormozit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Path;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.IElementUpdater;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.menus.UIElement;
import org.eclipse.ui.navigator.CommonNavigator;
import org.eclipse.ui.forms.editor.IFormPage;
import org.eclipse.xtext.resource.IResourceServiceProvider;

import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.compare.core.IComparisonSession;
import com._1c.g5.v8.dt.compare.model.MatchedObjectsComparisonNode;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditorEmbeddedEditorPage;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditorXtextEditorPage;
import com._1c.g5.v8.dt.ui.editor.IDtEditor;
import com._1c.g5.v8.dt.ui.editor.input.IDtEditorInput;

public class GetRef extends AbstractHandler implements IElementUpdater
{
    // =========================================================================
    // Маппинги
    // =========================================================================

    static final String COMMAND_ID = "tormozit.CopyRef"; //$NON-NLS-1$

    private static final String TOOLTIP_BASE = "Копировать ссылку"; //$NON-NLS-1$
    private static final String TOOLTIP_SUFFIX =
        "; это сочетание команды имеет приоритет над локальными привязками EDT (Комфорт)"; //$NON-NLS-1$

    private static final Map<String, String> SUBFOLDER_TO_RU = new LinkedHashMap<>();
    static
    {
        SUBFOLDER_TO_RU.put("Forms",          "Форма");
        SUBFOLDER_TO_RU.put("Templates",      "Макет");
        SUBFOLDER_TO_RU.put("Commands",       "Команда");
        SUBFOLDER_TO_RU.put("Recalculations", "Перерасчет");
    }

    private static final Set<String> TOP_LEVEL_CONTAINERS = new HashSet<>(Arrays.asList(
        "CommonModules", "CommonForms", "CommonTemplates", "CommonPictures", "CommonCommands"
    ));

    static final Pattern METHOD_START = Pattern.compile(
        "^\\s*(?:(?:Асинх|Async)\\s+)?(?:Процедура|Функция|Procedure|Function)\\s+" +
        "([А-ЯЁа-яёA-Za-z_][А-ЯЁа-яёA-Za-z0-9_]*)",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    static final Pattern METHOD_END = Pattern.compile(
        "^\\s*(?:КонецПроцедуры|КонецФункции|EndProcedure|EndFunction)\\b",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    // =========================================================================
    // IHandler
    // =========================================================================

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException
    {
        IWorkbenchPart part = HandlerUtil.getActivePart(event);
        Shell          shell = HandlerUtil.getActiveShell(event);
        BslXtextEditor bslEditor = getActiveBslEditor(part);
        if (bslEditor != null) {
            showModuleLineRefs(bslEditor, shell);
            return null;
        }
        if (CompareModuleLineRef.tryCopyLineRefForFocusedSide(shell))
            return null;
        if (shell != null)
        {
            String dialogRef = OpenMdObjectHook.getRefFromDialog(shell);
            if (dialogRef != null && !dialogRef.isBlank())
            {
                Global.log("GetRef (open md object): " + dialogRef); //$NON-NLS-1$
                setClipboardText(dialogRef, shell);
                ToastNotification.show("Скопирована ссылка", dialogRef, 6000);
                return null;
            }
            String typeRef = SmartOutlineHook.getRefFromTypeDialog(shell);
            if (typeRef != null && !typeRef.isBlank())
            {
                Global.log("GetRef (select type): " + typeRef); //$NON-NLS-1$
                setClipboardText(typeRef, shell);
                ToastNotification.show("Скопировано", typeRef, 6000);
                return null;
            }
        }
        if (SyntaxAssistHook.tryCopyPageLink(part))
            return null;
        String ref = getRefFromPart(part);
        if (ref == null || ref.isBlank())
        {
            ToastNotification.show("Ссылка",
                "Не удалось определить имя объекта метаданных.\n"
                + "Выберите узел в навигаторе, дереве сравнения или откройте редактор объекта.",
                5000);
            return null;
        }

        Global.log("GetRef: " + ref); //$NON-NLS-1$
        setClipboardText(ref, shell);
        ToastNotification.show("Скопирована ссылка", ref, 6000);
        return null;
    }

    // =========================================================================
    // Динамическая подсказка (актуальное сочетание клавиш команды)
    // =========================================================================

    /** Подставляет в тултип тулбара текущее сочетание клавиш, назначенное командой в Keys. */
    @Override
    public void updateElement(UIElement element, @SuppressWarnings("rawtypes") Map parameters)
    {
        element.setTooltip(TOOLTIP_BASE + shortcutSuffix() + TOOLTIP_SUFFIX);
    }

    private static String shortcutSuffix()
    {
        try
        {
            if (!PlatformUI.isWorkbenchRunning())
                return ""; //$NON-NLS-1$
            String formatted = PriorityGlobalKeyBindingHook.formatShortcutFor(COMMAND_ID);
            return formatted != null && !formatted.isBlank() ? " (" + formatted + ")" : ""; //$NON-NLS-1$ //$NON-NLS-2$
        }
        catch (Exception e)
        {
            Global.log("GetRef.shortcutSuffix: " + e); //$NON-NLS-1$
            return ""; //$NON-NLS-1$
        }
    }

    // =========================================================================
    // Режим 1: ссылки на строку модуля BSL
    // =========================================================================

    private static void showModuleLineRefs(BslXtextEditor bslEditor, Shell shell)
    {
        ModuleLineContext ctx = computeModuleLineContext(bslEditor);
        if (ctx == null)
        {
            IEditorInput input = bslEditor.getEditorInput();
            if (input != null)
            {
                IFile file = input.getAdapter(IFile.class);
                if (file != null)
                {
                    String ref = pathToFullName(file.getProjectRelativePath().toString());
                    if (ref != null)
                    { setClipboardText(ref, shell); ToastNotification.show("Скопирована ссылка", ref, 6000); return; }
                }
            }
            ToastNotification.show("Ссылка", "Не удалось определить путь к модулю", 5000);
            return;
        }

        copyLineOrMethodRef(ctx, shell, "line ref"); //$NON-NLS-1$
    }

    /**
     * На объявлении метода (не в его комментарии) копирует имя метода в формате «см.» без префикса;
     * в остальных случаях — только ссылку на строку модуля.
     */
    private static void copyLineOrMethodRef(ModuleLineContext ctx, Shell shell, String logKind)
    {
        String methodRef = ctx.getMethodDeclarationRef();
        if (methodRef != null)
        {
            Global.log("GetRef (" + logKind + ", method): " + methodRef); //$NON-NLS-1$ //$NON-NLS-2$
            copyMethodRef(methodRef, shell);
            return;
        }
        String ref1 = ctx.buildRef1(true);
        Global.log("GetRef (" + logKind + "): " + ref1); //$NON-NLS-1$ //$NON-NLS-2$
        setClipboardText(ref1, shell);
        ToastNotification.show("Скопировано", ref1);
    }

    /**
     * Режим 1 для панелей текста в окнах сравнения/объединения модулей (панель — не
     * BSL-редактор): ссылка на строку модуля под кареткой панели, а не на модуль целиком.
     * Файл — сторона сравнения, текст и позиция каретки — из виджета панели.
     * Вызывается из {@link CompareModuleLineRef}.
     *
     * @return {@code true}, если ссылка построена и скопирована
     */
    public static boolean copyModuleLineRefFromCompare(IFile file, String moduleText, int caretLine0,
        int caretColumn, Shell shell)
    {
        ModuleLineContext ctx = computeModuleLineContext(file, moduleText, caretLine0, caretColumn);
        if (ctx == null)
            return false;

        copyLineOrMethodRef(ctx, shell, "compare line ref"); //$NON-NLS-1$
        return true;
    }

    private static ModuleLineContext computeModuleLineContext(IFile file, String moduleText,
        int caretLine0, int caretColumn)
    {
        if (file == null || moduleText == null || caretLine0 < 0)
            return null;

        ModuleRef moduleRef = pathToModuleRef(file.getProjectRelativePath().toString());
        if (moduleRef == null)
            return null;

        IDocument doc = new Document(moduleText);
        try
        {
            if (caretLine0 >= doc.getNumberOfLines())
                return null;
            int lineNumber = caretLine0 + 1;
            IRegion li = doc.getLineInformation(caretLine0);
            String markedLine = doc.get(li.getOffset(), li.getLength()).stripTrailing();
            markedLine = markedLine.substring(0, Math.min(100, markedLine.length()));
            MethodInfo method = findEnclosingMethod(doc, caretLine0);
            return new ModuleLineContext(moduleRef, lineNumber, Math.max(0, caretColumn), markedLine, method);
        }
        catch (BadLocationException e)
        {
            Global.log("GetRef.computeModuleLineContext(compare): " + e); //$NON-NLS-1$
            return null;
        }
    }

    /**
     * Формирует расширенную ссылку на текущую строку в BSL-редакторе.
     * Используется также в {@link EditEmbeddedTextHandler#editEmbeddedText}.
     */
    public static String buildExtendedRef(BslXtextEditor bslEditor, boolean addLineText)
    {
        ModuleLineContext ctx = computeModuleLineContext(bslEditor);
        return ctx != null ? ctx.buildRef1(addLineText) : null;
    }

    /** Строка модуля вне редактора. Номер строки начинается с 1. */
    static ModuleLineLocation moduleLineLocation(IFile file, String moduleText, int line)
    {
        if (file == null || line < 1)
            return null;
        ModuleLineContext context = computeModuleLineContext(file, moduleText, line - 1, 0);
        if (context == null)
        {
            ModuleRef module = pathToModuleRef(file.getProjectRelativePath().toString());
            if (module == null)
                return null;
            context = new ModuleLineContext(module, line, 0, "", null); //$NON-NLS-1$
        }
        return new ModuleLineLocation(context.moduleRef.toRefPrefix(),
            context.method != null ? context.method.name : "", line, context.buildRef1(false)); //$NON-NLS-1$
    }

    record ModuleLineLocation(String module, String method, int line, String reference) {}

    /** Расширенная ссылка на объявление метода по имени (Quick Outline и т.п.). */
    public static String buildExtendedRefForMethod(BslXtextEditor bslEditor, String methodName)
    {
        if (bslEditor == null || methodName == null || methodName.isBlank())
            return null;
        ModuleRef moduleRef = moduleRefForEditor(bslEditor);
        if (moduleRef == null)
            return null;
        ISourceViewer viewer = bslEditor.getInternalSourceViewer();
        if (viewer == null)
            return null;
        IDocument doc = viewer.getDocument();
        if (doc == null)
            return null;
        int line0 = findMethodDeclarationLine(doc, methodName);
        if (line0 < 0)
            return null;
        int lineNumber = line0 + 1;
        return "{" + moduleRef.toRefPrefix() + "(" + lineNumber + ",0:" + methodName + ",0)}"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
    }

    /** Ссылка в формате «см.» без префикса, как у глобальной команды на строке объявления. */
    static String buildMethodRef(BslXtextEditor editor, String methodName)
    {
        if (editor == null || methodName == null || methodName.isBlank())
            return null;
        ModuleRef moduleRef = moduleRefForEditor(editor);
        return moduleRef == null ? null : moduleRef.toMethodRef(methodName);
    }

    private static ModuleRef moduleRefForEditor(BslXtextEditor editor)
    {
        IEditorInput input = editor.getEditorInput();
        IFile file = input == null ? null : input.getAdapter(IFile.class);
        return file == null ? null : pathToModuleRef(file.getProjectRelativePath().toString());
    }

    static int findMethodDeclarationLine(IDocument doc, String methodName)
    {
        if (doc == null || methodName == null || methodName.isBlank())
            return -1;
        Matcher declaration = METHOD_START.matcher(""); //$NON-NLS-1$
        int lines = doc.getNumberOfLines();
        for (int line0 = 0; line0 < lines; line0++)
        {
            String text = lineTextOrNull(doc, line0);
            if (text == null)
                break;
            if (declaration.reset(text).find() && methodName.equalsIgnoreCase(declaration.group(1)))
                return line0;
        }
        return -1;
    }

    static int findMethodEndLine(IDocument doc, int declarationLine0)
    {
        int lines = doc.getNumberOfLines();
        for (int line0 = declarationLine0 + 1; line0 < lines; line0++)
        {
            String text = lineTextOrNull(doc, line0);
            if (text == null || METHOD_START.matcher(text).find())
                break;
            if (METHOD_END.matcher(text).find())
                return line0;
        }
        return -1;
    }

    static boolean isMethodLine(IDocument doc, long line0, int declarationLine0)
    {
        if (line0 < 0 || line0 >= doc.getNumberOfLines())
            return false;
        MethodInfo method = findEnclosingMethod(doc, (int)line0);
        return method != null && method.declarationLine1 - 1 == declarationLine0;
    }

    private static ModuleLineContext computeModuleLineContext(BslXtextEditor bslEditor)
    {
        IEditorInput input = bslEditor.getEditorInput();
        if (input == null) return null;
        IFile file = input.getAdapter(IFile.class);
        if (file == null) return null;

        ModuleRef moduleRef = pathToModuleRef(file.getProjectRelativePath().toString());
        if (moduleRef == null) return null;

        ISourceViewer viewer = bslEditor.getInternalSourceViewer();
        if (viewer == null) return null;
        IDocument doc = viewer.getDocument();
        if (doc == null) return null;

        Object selObj = viewer.getSelectionProvider().getSelection();
        if (!(selObj instanceof ITextSelection)) return null;
        ITextSelection textSel = (ITextSelection) selObj;

        try
        {
            int    line0      = doc.getLineOfOffset(textSel.getOffset());
            int    lineNumber = line0 + 1;
            IRegion li        = doc.getLineInformation(line0);
            String markedLine = doc.get(li.getOffset(), li.getLength()).stripTrailing();
            markedLine = markedLine.substring(0, Math.min(100, markedLine.length()));
            MethodInfo method = findEnclosingMethod(doc, line0);
            int columnNumber = textSel.getOffset() - doc.getLineOffset(line0);
            return new ModuleLineContext(moduleRef, lineNumber, columnNumber, markedLine, method);
        }
        catch (BadLocationException e)
        {
            Global.log("GetRef.computeModuleLineContext: " + e); //$NON-NLS-1$
            return null;
        }
    }

    public static BslXtextEditor getActiveBslEditor(IWorkbenchPart part)
    {
        if (part instanceof BslXtextEditor)
            return (BslXtextEditor) part;
        if (part instanceof DtGranularEditor<?>)
        {
            IFormPage activePage = ((DtGranularEditor<?>) part).getActivePageInstance();
            if (activePage instanceof DtGranularEditorXtextEditorPage<?>)
            {
                IEditorPart embedded =
                    ((DtGranularEditorXtextEditorPage<?>) activePage).getEmbeddedEditor();
                if (embedded instanceof BslXtextEditor) 
                    return (BslXtextEditor) embedded;
            }
        }
        return null;
    }

    // =========================================================================
    // Конвертация пути файла → путь модуля для ссылок
    // =========================================================================

    /**
     * Приводит путь к виду, начинающемуся с {@code src/} или {@code src/ext/}.
     * Панель «История Git» и Staging передают путь <b>от корня git-репозитория</b>
     * ({@code FileDiff.getPath()} / {@code entry.getPath()}), а не
     * {@code IFile.getProjectRelativePath()} — если репозиторий содержит несколько
     * проектов в подпапках (например {@code WMS5/src/...}), префикс до {@code src/}
     * нужно обрезать, иначе {@link #pathToModuleRef}/{@link #pathToFullName} не резолвят путь.
     */
    static String normalizeToSrcRelative(String path)
    {
        if (path.startsWith("src/") || path.startsWith("src/ext/")) //$NON-NLS-1$ //$NON-NLS-2$
            return path;
        int idx = path.indexOf("/src/"); //$NON-NLS-1$
        return idx >= 0 ? path.substring(idx + 1) : path;
    }

    static ModuleRef pathToModuleRef(String projectRelativePath)
    {
        if (projectRelativePath == null) return null;
        String path = normalizeToSrcRelative(projectRelativePath.replace('\\', '/'));
        String extensionName = null;
        String relative;

        if (path.startsWith("src/ext/")) //$NON-NLS-1$
        {
            String rest = path.substring("src/ext/".length()); //$NON-NLS-1$
            int slash = rest.indexOf('/');
            if (slash < 0) return null;
            extensionName = rest.substring(0, slash);
            relative = rest.substring(slash + 1);
        }
        else if (path.startsWith("src/")) //$NON-NLS-1$
            relative = path.substring("src/".length()); //$NON-NLS-1$
        else
            return null;

        String[] p = relative.split("/", -1); //$NON-NLS-1$
        if (p.length == 2 && "Configuration".equals(p[0])) //$NON-NLS-1$
        {
            String moduleTypeRu = MdTypeMapping.bslFilenameToModuleRu(p[1]);
            return MdTypeMapping.isConfigurationModule(moduleTypeRu)
                    ? new ModuleRef(extensionName, moduleTypeRu) : null;
        }
        if (p.length < 3) return null;

        String rootTypeRu = MdTypeMapping.folderToRu(p[0]);
        if (rootTypeRu == null) return null;

        StringBuilder ref = new StringBuilder();
        ref.append(rootTypeRu).append('.').append(p[1]);

        for (int i = 2; i < p.length - 1; i += 2)
        {
            if (i + 1 >= p.length - 1) return null;
            String containerRu = MdTypeMapping.folderToRu(p[i]);
            if (containerRu == null) return null;
            ref.append('.').append(containerRu).append('.').append(p[i + 1]);
        }

        String fileType    = new Path(p[p.length - 1]).removeFileExtension().toString();
        boolean isForm     = "CommonForms".equals(p[0]) //$NON-NLS-1$
                             || (p.length >= 5 && "Forms".equals(p[p.length - 3])); //$NON-NLS-1$
        String moduleTypeRu = isForm ? "Форма" : MdTypeMapping.enSingToRu(fileType); //$NON-NLS-1$
        if (moduleTypeRu == null) return null;

        ref.append('.').append(moduleTypeRu);
        return new ModuleRef(extensionName, ref.toString());
    }

    /** Полное русское имя модуля для {@code УстановитьТекст} в ИР (параметр ИмяМодуля). */
    static String resolveSetTextModuleName(IFile file)
    {
        if (file == null)
            return ""; //$NON-NLS-1$
        ModuleRef ref = pathToModuleRef(file.getProjectRelativePath().toString());
        if (ref == null)
            return ""; //$NON-NLS-1$
        return toSetTextModuleName(ref.modulePath);
    }

    static String resolveSetTextModuleName(BslXtextEditor editor)
    {
        if (editor == null)
            return ""; //$NON-NLS-1$
        IEditorInput input = editor.getEditorInput();
        if (input == null)
            return ""; //$NON-NLS-1$
        IFile file = input.getAdapter(IFile.class);
        return resolveSetTextModuleName(file);
    }

    /** Для форм добавляет суффикс {@code .Модуль} (требование ИР). */
    static String toSetTextModuleName(String modulePath)
    {
        if (modulePath == null || modulePath.isEmpty())
            return ""; //$NON-NLS-1$
        if (modulePath.endsWith(".Форма")) //$NON-NLS-1$
            return modulePath + ".Модуль"; //$NON-NLS-1$
        return modulePath;
    }

    /**
     * Суффиксы вида модуля, которые ничего не добавляют к полному имени, потому что у владельца
     * физически не может быть другого вида модуля (единственный файл): общий модуль, модуль формы,
     * модуль общей команды. В отличие от {@code МодульОбъекта}/{@code МодульМенеджера}/
     * {@code МодульНабораЗаписей}/{@code МодульМенеджераЗначения} (у справочника/документа/регистра
     * реально может быть несколько разных файлов модуля — суффикс их различает) и 4 модулей
     * конфигурации (управляемое/обычное приложение, внешнее соединение, сеанс — тоже разные файлы).
     */
    private static final java.util.Set<String> LOW_VALUE_MODULE_SUFFIXES =
        java.util.Set.of("Модуль", "Форма", "МодульКоманды"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

    /** Срезает последний сегмент полного имени, если это малозначащий суффикс вида модуля (см. {@link #LOW_VALUE_MODULE_SUFFIXES}). */
    static String stripLowValueModuleSuffix(String fullName)
    {
        if (fullName == null)
            return null;
        int lastDot = fullName.lastIndexOf('.');
        if (lastDot < 0)
            return fullName;
        String last = fullName.substring(lastDot + 1);
        return LOW_VALUE_MODULE_SUFFIXES.contains(last) ? fullName.substring(0, lastDot) : fullName;
    }

    // =========================================================================
    // Поиск объемлющего метода
    // =========================================================================

    /**
     * Имя процедуры/функции, объемлющей строку {@code line1Based}, или {@code null}.
     */
    static String findEnclosingMethodName(IDocument doc, int line1Based)
    {
        if (doc == null || line1Based < 1)
            return null;
        MethodInfo info = findEnclosingMethod(doc, line1Based - 1);
        return info != null ? info.name : null;
    }

    private static MethodInfo findEnclosingMethod(IDocument doc, int cursorLine0)
    {
        // Комментарии ({@code //}) и директивы компиляции ({@code &...}), размещённые вплотную перед
        // объявлением метода (без пустых строк между ними и заголовком), считаем принадлежащими
        // этому методу — иначе клик/вхождение в doc-комментарий давал бы «вне метода».
        MethodInfo attached = methodBelowAttachedComments(doc, cursorLine0);
        if (attached != null)
            return attached;

        for (int line = cursorLine0; line >= 0; line--)
        {
            String text = lineTextOrNull(doc, line);
            if (text == null) break;
            if (line < cursorLine0 && METHOD_END.matcher(text).find()) return null;
            Matcher m = METHOD_START.matcher(text);
            if (m.find()) return new MethodInfo(m.group(1), line + 1);
        }
        return null;
    }

    /**
     * Если {@code cursorLine0} лежит в непрерывном блоке строк-комментариев ({@code //}) и/или
     * директив компиляции ({@code &...}), сразу за которым — без пустых строк и без другого кода —
     * идёт объявление процедуры/функции, возвращает этот метод; иначе {@code null}.
     */
    private static MethodInfo methodBelowAttachedComments(IDocument doc, int cursorLine0)
    {
        String cursorText = lineTextOrNull(doc, cursorLine0);
        if (cursorText == null || !isCommentOrDirectiveLine(cursorText))
            return null;
        int total = doc.getNumberOfLines();
        for (int line = cursorLine0; line < total; line++)
        {
            String text = lineTextOrNull(doc, line);
            if (text == null)
                return null;
            Matcher m = METHOD_START.matcher(text);
            if (m.find())
                return new MethodInfo(m.group(1), line + 1);
            if (!isCommentOrDirectiveLine(text))
                return null; // пустая строка или обычный код — блок не примыкает к методу
        }
        return null;
    }

    private static boolean isCommentOrDirectiveLine(String lineText)
    {
        String trimmed = lineText.strip();
        return trimmed.startsWith("//") || trimmed.startsWith("&"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String lineTextOrNull(IDocument doc, int line)
    {
        if (line < 0)
            return null;
        try
        {
            IRegion info = doc.getLineInformation(line);
            return doc.get(info.getOffset(), info.getLength());
        }
        catch (BadLocationException e)
        {
            return null;
        }
    }

    // =========================================================================
    // Режим 2: имя объекта МД
    // =========================================================================

    public static String getRefFromPart(IWorkbenchPart part)
    {
        if (part instanceof IEditorPart
                && Global.COMPARE_EDITOR_ID.equals(part.getSite().getId()))
            return refFromCompareEditor((IEditorPart) part);
        IWorkbenchPage page  = part.getSite().getPage();
        if (part == page.findView(Global.NAVIGATOR_VIEW_ID))
            return refFromNavigator(page);
//        if (part == page.findView(Global.PROPERTIES_SHEET_ID)) // не работает
//            return null; // TODO
        String ref = getRefFromEditor(page);
        if (ref != null) return ref;
        return refFromNavigator(page);
    }

    private static String refFromCompareEditor(IEditorPart editor)
    {
        ISelection sel = CompareConfigOpenObjectHandler.getSelection(editor);
        if (!(sel instanceof IStructuredSelection)) return null;
        Object element = ((IStructuredSelection) sel).getFirstElement();
        if (element == null) return null;
        MatchedObjectsComparisonNode node = CompareConfigSelectionListener.resolveMatchedNode(element);
        if (node == null) return null;
        IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
        if (session == null) return null;
        Long bmId = node.getMainObjectId();
        if (bmId == null || bmId == -1L) bmId = node.getOtherObjectId();
        if (bmId == null || bmId == -1L) return null;
        return eObjectToFullName(CompareConfigOpenObjectHandler.getEObject(session, bmId, node));
    }

    public static String getRefFromEditor(Object pageOrEditor)
    {
        IEditorPart editor;
        if (pageOrEditor instanceof IEditorPart)
            editor = (IEditorPart)pageOrEditor;
        else
        {
            editor = ((IWorkbenchPage)pageOrEditor).getActiveEditor();
//            if (editor == null) editor = ((IWorkbenchPage)pageOrEditor).getActivePart();
            if (editor == null) return null;
        }
        if (editor instanceof DtGranularEditor<?>)
        {
            String ref = refFromGranularEditor((DtGranularEditor<?>) editor);
            if (ref != null) return ref;
        }
        return refFromEditorInput(editor.getEditorInput());
    }

    private static String refFromGranularEditor(DtGranularEditor<?> editor)
    {
        IFormPage activePage = editor.getActivePageInstance();
        // У вложенных страниц (макет, модуль …) getModel() — объект страницы, не корень редактора.
        String ref = refFromDtEditorModel(activePage);
        if (ref != null) return ref;

        if (activePage instanceof DtGranularEditorXtextEditorPage<?>)
        {
            ref = refFromEmbeddedEditor(
                ((DtGranularEditorXtextEditorPage<?>) activePage).getEmbeddedEditor());
            if (ref != null) return ref;
        }
        else if (activePage instanceof DtGranularEditorEmbeddedEditorPage<?>)
        {
            ref = refFromEmbeddedEditor(
                ((DtGranularEditorEmbeddedEditorPage<?>) activePage).getEmbeddedEditor());
            if (ref != null) return ref;
        }

        ref = refFromDtEditorModel(editor);
        if (ref != null) return ref;
        return refFromEditorInput(editor.getEditorInput());
    }

    @SuppressWarnings("rawtypes")
    private static String refFromDtEditorModel(Object dtEditorOrPage)
    {
        if (dtEditorOrPage instanceof IDtEditor)
        {
            try
            {
                IDtEditor dtEditor = (IDtEditor) dtEditorOrPage;
                String ref = refFromEObjectModel(dtEditor.getModel());
                if (ref != null) return ref;
                Object input = dtEditor.getEditorInput();
                if (input instanceof IDtEditorInput)
                {
                    ref = refFromEObjectModel(((IDtEditorInput) input).getModel());
                    if (ref != null) return ref;
                }
            }
            catch (Exception e) { Global.log("GetRef.refFromDtEditorModel: " + e); } //$NON-NLS-1$
        }
        for (String field : new String[] { "mdObject", "topObject", "modelObject" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        {
            Object value = Global.getField(dtEditorOrPage, field);
            String ref = refFromEObjectModel(value);
            if (ref != null) return ref;
        }
        return null;
    }

    private static String refFromEObjectModel(Object model)
    {
        if (!(model instanceof EObject)) return null;
        String best = null;
        for (EObject o = (EObject) model; o != null; o = o.eContainer())
        {
            String ref = eObjectToFullName(o);
            if (ref == null) continue;
            if (best == null || ref.length() > best.length()) best = ref;
        }
        return best;
    }

    private static String refFromEmbeddedEditor(IEditorPart embedded)
    {
        if (embedded == null) return null;
        return refFromEditorInput(embedded.getEditorInput());
    }

    private static String refFromEditorInput(IEditorInput input)
    {
        if (input == null) return null;
        IFile file = input.getAdapter(IFile.class);
        if (file == null) return null;
        return pathToFullName(file.getProjectRelativePath().toString());
    }

    private static String refFromNavigator(IWorkbenchPage page)
    {
        if (page == null) return null;
        try
        {
            CommonNavigator nav = (CommonNavigator) page.findView(Global.NAVIGATOR_VIEW_ID);
            if (nav == null) return null;
            IStructuredSelection sel = (IStructuredSelection)
                nav.getSite().getSelectionProvider().getSelection();
            if (sel == null || sel.isEmpty()) return null;
            return refFromElement(sel.getFirstElement());
        }
        catch (Exception e) { Global.log("GetRef.refFromNavigator: " + e); return null; } //$NON-NLS-1$
    }

    /** Полное имя объекта МД из элемента навигатора (для наборов объектов и фильтра). */
    static String fullNameFromNavigatorElement(Object element)
    {
        return refFromElement(element);
    }

    private static String refFromElement(Object element)
    {
        if (element == null)
            return null;

        EObject model = NavigatorElementModels.resolveEObject(element);
        if (model != null)
        {
            String r = eObjectToFullName(model);
            if (r != null)
                return r;
        }

        IResource resource = NavigatorResourceResolver.resolve(element);
        if (resource != null && resource.getType() != IResource.PROJECT)
        {
            String r = pathToFullName(resource.getProjectRelativePath().toString());
            if (r != null)
                return r;
        }
        return null;
    }

    // =========================================================================
    // EObject → полное имя МД
    // =========================================================================

    static String eObjectToFullName(EObject obj)
    {
        if (obj == null) return null;
        Resource emfResource = obj.eResource();
        if (emfResource == null) return null;
        URI uri = emfResource.getURI();
        if ("bm".equals(uri.scheme())) //$NON-NLS-1$
        {
            String fqnQnp = getFqnViaQnp(obj, uri);
            if (fqnQnp != null) { String r = MdTypeMapping.bmFqnToRuFullName(fqnQnp); if (r != null) return r; }
            String uriPath = uri.path();
            if (uriPath != null)
            {
                if (uriPath.startsWith("/")) uriPath = uriPath.substring(1); //$NON-NLS-1$
                String r = MdTypeMapping.bmFqnToRuFullName(uriPath); if (r != null) return r;
            }
            return null;
        }
        if (uri.isPlatformResource())
        {
            String pp = uri.toPlatformString(true); if (pp == null) return null;
            int s = pp.indexOf('/', 1); if (s < 0) return null;
            return pathToFullName(pp.substring(s + 1));
        }
        return null;
    }

    private static String getFqnViaQnp(EObject obj, URI uri)
    {
        try
        {
            IResourceServiceProvider rsp =
                IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(uri);
            if (rsp == null) return null;
            org.eclipse.xtext.naming.IQualifiedNameProvider qnp =
                rsp.get(org.eclipse.xtext.naming.IQualifiedNameProvider.class);
            if (qnp == null) return null;
            org.eclipse.xtext.naming.QualifiedName fqn = qnp.getFullyQualifiedName(obj);
            return fqn != null ? fqn.toString() : null;
        }
        catch (Exception e) { Global.log("GetRef.getFqnViaQnp: " + e); return null; } //$NON-NLS-1$
    }

    /**
     * Человекочитаемый владелец метода модуля из {@code getLink()} страницы
     * документации EDT ({@code platform:/resource/…/Module.bsl…}).
     */
    static String moduleOwnerFromDocumentationLink(String link)
    {
        if (link == null || link.isBlank())
            return null;
        String trimmed = link.trim();
        if (trimmed.startsWith("platform:/resource/")) //$NON-NLS-1$
        {
            String rel = projectRelativePathFromPlatformLink(trimmed);
            if (rel != null)
            {
                ModuleRef ref = pathToModuleRef(rel);
                if (ref != null && ref.modulePath != null && !ref.modulePath.isBlank())
                    return ref.modulePath;
            }
        }
        if (!isDocumentationUri(trimmed))
        {
            ModuleRef ref = pathToModuleRef(trimmed);
            if (ref != null && ref.modulePath != null && !ref.modulePath.isBlank())
                return ref.modulePath;
        }
        return null;
    }

    private static boolean isDocumentationUri(String link)
    {
        return link.startsWith("v8help:") //$NON-NLS-1$
            || link.startsWith("platform:") //$NON-NLS-1$
            || link.startsWith("http:") //$NON-NLS-1$
            || link.startsWith("https:"); //$NON-NLS-1$
    }

    private static String projectRelativePathFromPlatformLink(String link)
    {
        if (link == null || !link.startsWith("platform:/resource/")) //$NON-NLS-1$
            return null;
        String rest = link.substring("platform:/resource/".length()); //$NON-NLS-1$
        int src = rest.indexOf("/src/"); //$NON-NLS-1$
        if (src < 0)
            src = rest.indexOf("src/"); //$NON-NLS-1$
        if (src < 0)
            return null;
        String rel = rest.substring(src);
        if (rel.startsWith("/")) //$NON-NLS-1$
            rel = rel.substring(1);
        int caret = rel.indexOf('^');
        if (caret >= 0)
            rel = rel.substring(0, caret);
        int hash = rel.indexOf('#');
        if (hash >= 0)
            rel = rel.substring(0, hash);
        return rel.isEmpty() ? null : rel;
    }

    /**
     * Относится ли файл к самой конфигурации (корню проекта), а не к отдельному
     * объекту МД — {@code src/Configuration/*} (и {@code src/ext/<расш>/Configuration/*}
     * для расширений). Такие файлы (например, {@code MainSectionCommandInterface.cmi})
     * не имеют полного имени объекта: {@link #pathToFullName} для них и так корректно
     * возвращает {@code null} (папка {@code Configuration} не заведена в {@code FOLDER_TO_RU}),
     * но вызывающий код не должен по этой причине проваливаться в резолв через
     * {@link GoToDefinition#fullNameFromFile} — тот ошибочно находит для них FQN.
     */
    static boolean isConfigurationRootPath(String projectRelativePath)
    {
        if (projectRelativePath == null) return false;
        String path = normalizeToSrcRelative(projectRelativePath.replace('\\', '/'));
        String relative;
        if (path.startsWith("src/ext/")) //$NON-NLS-1$
        {
            String rest = path.substring("src/ext/".length()); //$NON-NLS-1$
            int slash = rest.indexOf('/'); if (slash < 0) return false;
            relative = rest.substring(slash + 1);
        }
        else if (path.startsWith("src/")) //$NON-NLS-1$
            relative = path.substring("src/".length()); //$NON-NLS-1$
        else return false;

        return relative.equals("Configuration") || relative.startsWith("Configuration/"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    static String pathToFullName(String projectRelativePath)
    {
        if (projectRelativePath == null) return null;
        String path = normalizeToSrcRelative(projectRelativePath.replace('\\', '/'));
        String extensionName = null;
        String relative;
        if (path.startsWith("src/ext/")) //$NON-NLS-1$
        {
            String rest = path.substring("src/ext/".length()); //$NON-NLS-1$
            int slash = rest.indexOf('/'); if (slash < 0) return null;
            extensionName = rest.substring(0, slash); relative = rest.substring(slash + 1);
        }
        else if (path.startsWith("src/")) //$NON-NLS-1$
            relative = path.substring("src/".length()); //$NON-NLS-1$
        else return null;

        String[] p = relative.split("/", -1); //$NON-NLS-1$
        if (p.length < 1 || p[0].isEmpty()) return null;
        String typeRu = MdTypeMapping.folderToRu(p[0]); if (typeRu == null) return null;
        if (p.length < 2 || p[1].isEmpty()) return withExt(extensionName, typeRu);
        String objectName = stripFileExt(p[1]);
        String base = withExt(extensionName, typeRu + "." + objectName); //$NON-NLS-1$
        // Вложенные подсистемы повторяют пару Subsystems/Имя на каждом уровне.
        if ("Subsystems".equals(p[0])) //$NON-NLS-1$
        {
            StringBuilder fullName = new StringBuilder(base);
            for (int i = 2; i < p.length && "Subsystems".equals(p[i]); i += 2) //$NON-NLS-1$
            {
                fullName.append('.').append(typeRu);
                if (i + 1 >= p.length || p[i + 1].isEmpty())
                    break;
                fullName.append('.').append(stripFileExt(p[i + 1]));
            }
            return fullName.toString();
        }
        if (p.length == 2) return base;
        String seg2 = p[2];
        if (seg2.endsWith(".mdo") && stripFileExt(seg2).equals(objectName)) return base; //$NON-NLS-1$
        if ("Ext".equals(seg2)) //$NON-NLS-1$
        {
            if (p.length < 4) return base;
            if (TOP_LEVEL_CONTAINERS.contains(p[0])) return base;
            String moduleSuffix = MdTypeMapping.bslFilenameToModuleRu(p[3]);
            return moduleSuffix != null ? base + "." + moduleSuffix : base; //$NON-NLS-1$
        }
        String sectionRu = SUBFOLDER_TO_RU.get(seg2);
        if (sectionRu != null)
        {
            if (p.length < 4 || p[3].isEmpty()) return base + "." + sectionRu; //$NON-NLS-1$
            return base + "." + sectionRu + "." + stripFileExt(p[3]); //$NON-NLS-1$ //$NON-NLS-2$
        }
        String nested = pathToFullNameFromNestedFolders(p, base);
        if (nested != null) return nested;
        return base;
    }

    /**
     * Полное имя объекта метаданных по пути в проекте (сначала {@link #pathToModuleRef} —
     * для модулей форм/команд и т.п. даёт владеющий объект, не спускаясь до самого модуля;
     * затем {@link #pathToFullName} как запасной вариант), или {@code null}, если не резолвится.
     * Малозначащий суффикс вида модуля срезан — см. {@link #stripLowValueModuleSuffix}.
     */
    static String resolveFullNameOrNull(String projectRelativePath)
    {
        try
        {
            if (isConfigurationRootPath(projectRelativePath))
                return configurationRootDisplayName(projectRelativePath);
            ModuleRef moduleRef = pathToModuleRef(projectRelativePath);
            if (moduleRef != null && moduleRef.modulePath != null && !moduleRef.modulePath.isEmpty())
                return stripLowValueModuleSuffix(moduleRef.modulePath);
            String fullName = pathToFullName(projectRelativePath);
            if (fullName != null && !fullName.isEmpty())
                return stripLowValueModuleSuffix(fullName);
        }
        catch (Exception ignored)
        {
        }
        return null;
    }

    /** Колонка «Путь» в панелях Git: имя объекта МД или путь файла в репозитории без расширения. */
    static String gitPathColumnText(String path)
    {
        if (path == null || path.isEmpty())
            return ""; //$NON-NLS-1$
        String fullName = resolveFullNameOrNull(path);
        if (fullName != null && !fullName.isEmpty())
            return fullName;
        int dot = path.lastIndexOf('.');
        if (dot > path.lastIndexOf('/') + 1)
            path = path.substring(0, dot);
        return path;
    }

    /** Подпись колонки «Путь» для {@code src/Configuration/*} (и Configuration в расширении). */
    private static String configurationRootDisplayName(String projectRelativePath)
    {
        String path = normalizeToSrcRelative(projectRelativePath.replace('\\', '/'));
        if (path.startsWith("src/ext/")) //$NON-NLS-1$
        {
            String rest = path.substring("src/ext/".length()); //$NON-NLS-1$
            int slash = rest.indexOf('/');
            if (slash > 0)
                return withExt(rest.substring(0, slash), "Конфигурация"); //$NON-NLS-1$
        }
        return "Конфигурация"; //$NON-NLS-1$
    }

    /** Ищет Templates/Forms/… не только в p[2] (глубокий путь к файлу макета). */
    private static String pathToFullNameFromNestedFolders(String[] p, String base)
    {
        for (int i = 2; i < p.length - 1; i++)
        {
            String sectionRu = SUBFOLDER_TO_RU.get(p[i]);
            if (sectionRu == null) continue;
            String item = stripFileExt(p[i + 1]);
            if (!item.isEmpty()) return base + "." + sectionRu + "." + item; //$NON-NLS-1$ //$NON-NLS-2$
        }
        return null;
    }

    private static String withExt(String ext, String name) { return ext != null ? ext + " " + name : name; } //$NON-NLS-1$
    private static String stripFileExt(String name)
    {
        if (name.endsWith(".mdo")) return name.substring(0, name.length() - 4); //$NON-NLS-1$
        if (name.endsWith(".bsl")) return name.substring(0, name.length() - 4); //$NON-NLS-1$
        return name;
    }

    // =========================================================================
    // Буфер обмена
    // =========================================================================

    static void copyMethodRef(String reference, Shell shell)
    {
        setClipboardText(reference, shell);
        ToastNotification.show("Скопировано имя метода", reference);
    }

    static void setClipboardText(String text, Shell shell)
    {
        Clipboard cb = new Clipboard(shell.getDisplay());
        try { cb.setContents(new Object[]{ text }, new Transfer[]{ TextTransfer.getInstance() }); }
        finally { cb.dispose(); }
    }

    // =========================================================================
    // Вспомогательные классы
    // =========================================================================

    private static final class ModuleLineContext
    {
        final ModuleRef  moduleRef;
        final int        lineNumber;
        final int        columnNumber;
        final String     markedLine;
        final MethodInfo method;

        ModuleLineContext(ModuleRef moduleRef, int lineNumber, int columnNumber, String markedLine, MethodInfo method)
        {
            this.moduleRef = moduleRef; 
            this.lineNumber = lineNumber; 
            this.columnNumber = columnNumber; 
            this.markedLine = markedLine;
            this.method = method;
        }

        /** Расширенная ссылка строки модуля (ссылка 1). */
        String buildRef1(boolean addLineText)
        {
            String prefix = moduleRef.toRefPrefix();
            String lineText = "";
            if (addLineText)
            {
                lineText = ": " + markedLine;
            }
            if (method != null)
            {
                int offset = lineNumber - method.declarationLine1;
                return "{" + prefix + "(" + lineNumber + "," + columnNumber + ":" + method.name + "," + offset + ")}" + lineText; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
            }
            return "{" + prefix + "(" + lineNumber + "," + columnNumber + ")}" + lineText; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        /**
         * Имя метода в формате «см.» без префикса, если каретка на строке объявления метода
         * (не в комментарии над ним); иначе {@code null}. Прямое имя модуля —
         * {@link MdTypeMapping#directModuleName} (порт {@code ирОбщий.ПрямоеИмяМодуляИзПолного}):
         * «Справочник.Валюты.МодульМенеджера» + «НайтиПоКоду» → «Справочники.Валюты.НайтиПоКоду».
         * Нет прямого имени — полное имя модуля и имя метода через точку.
         */
        String getMethodDeclarationRef()
        {
            if (method == null || lineNumber != method.declarationLine1
                || !METHOD_START.matcher(markedLine).find())
                return null;
            return moduleRef.toMethodRef(method.name);
        }
    }

    static final class ModuleRef
    {
        final String extensionName;
        final String modulePath;

        ModuleRef(String ext, String path) { extensionName=ext; modulePath=path; }

        String toMethodRef(String methodName)
        {
            String directName = MdTypeMapping.directModuleName(modulePath);
            String owner = directName != null && !directName.isBlank() ? directName : modulePath;
            return owner + "." + methodName; //$NON-NLS-1$
        }

        String toRefPrefix()
        { return extensionName != null ? extensionName + " " + modulePath : modulePath; } //$NON-NLS-1$
    }

    private static final class MethodInfo
    {
        final String name;
        final int    declarationLine1;
        MethodInfo(String n, int l) { name=n; declarationLine1=l; }
    }
}
