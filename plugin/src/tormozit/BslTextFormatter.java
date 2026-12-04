package tormozit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Форматирование модуля по тексту, без синтаксического дерева: порт
 * {@code ирКлсПолеТекстаПрограммы.СтроитьДеревоПрограммныхСкобок} (без карты родителей) и
 * {@code НайтиКлючевыеСловаФорматирования} из ИР. Отступ строки — уровень инструкции плюс
 * вложенность скобок незавершённого выражения; число строк меняется только сжатием пустых строк.
 *
 * <p>Отличия от ИР: к русским ключевым словам добавлены английские; пустая строка остаётся пустой
 * (ИР дописывает ей отступ); без пересчёта отступов ({@link Settings#reindent}) у строки остаётся
 * прежнее начало; без сдвига продолжения ({@link Settings#continuationShift}) непервая строка
 * инструкции сдвигается не больше чем на один уровень.
 */
final class BslTextFormatter
{
    /** Что делать со строками. */
    static final class Settings
    {
        /** Пересчитывать отступы; иначе меняется только содержимое строки. */
        boolean reindent = true;
        /** Сдвиг непервых строк инструкции по вложенности скобок. */
        boolean continuationShift = true;
        /** Убирать отступ инструкции, больший расчётного по ключевым словам. */
        boolean removeExcessIndent;
        /** {@code СжиматьВнутренниеПустотыВСтроке}. */
        boolean compressInnerSpaces;
        /** {@code СжиматьПустыеСтроки}. */
        boolean compressBlankLines;
        /** Штатная опция «Не учитывать отступ для препроцессора». */
        boolean noIndentPreprocessor;
        /** Штатная опция «Отступ внутри метода». */
        boolean indentMethodInternal = true;
        /** Штатная опция отступа внутри условия. */
        boolean indentInsideConditional = true;
        /** Сохранять отступы инструкций, уже расставленные штатным форматтером. */
        boolean preserveStructureIndent;
        /** Сохранять штатное выравнивание продолжений вместо сдвига по вложенности скобок. */
        boolean alignContinuation;
        /** Строки перед этой позицией дают контекст вложенности для выделенного блока. */
        int firstEditableLine;
        /** Один уровень отступа. */
        String indentUnit = "\t"; //$NON-NLS-1$
        /** Ширина табуляции в пробелах ({@code ЧислоПробеловВТабуляции}). */
        int tabWidth = 4;
    }

    /** {@code мПлатформа.шПустоеНачалоСтроки}. */
    private static final String EMPTY_LINE_START = "(?:\\n|^)(?:\\t| |\\u00a0)*"; //$NON-NLS-1$

    private static final String LETTER = "_ЁА-ЯA-Z"; //$NON-NLS-1$

    /** {@code шПредИмяПрямое}: перед именем нет буквы, цифры, точки и префикса параметра. */
    private static final String PRE_NAME = "(?:^|[^\\d\\." + LETTER + "&@~\\?#])"; //$NON-NLS-1$ //$NON-NLS-2$

    private static final String NAME = "[" + LETTER + "][" + LETTER + "\\d]*"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

    /**
     * {@code ЗалитьКомментарииИСтроковыеЛитералы(Строка,, Истина,, Истина, Ложь)}: строковые литералы
     * и комментарии удаляются, кроме литералов-имён ({@code "Forms.TextBox.1"}) и перечня имён
     * ({@code "Имя, Описание"}); инструкции препроцессора остаются.
     */
    private static final Pattern FILL_PATTERN = compile(
        "(\"" + NAME + "(?:\\.[" + LETTER + "\\d]+)*\")" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        + "|(\"(?:" + NAME + "\\s*,\\s*)*" + NAME + "\")" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        + "|//[^\\n]*" //$NON-NLS-1$
        + "|\"(?:(?:\"\")|[^\"\\n])*\"?" //$NON-NLS-1$
        + "|(?:(\\n|^)\\s*\\|(?:(?:\"\")|[^\"\\n])*\"?)" //$NON-NLS-1$
        + "|([\\s\\S])"); //$NON-NLS-1$

    /**
     * {@code ГруппыКлючевыхСлов}: «начало*конец условия, середина, конец конструкции»;
     * {@code *} — любая строка.
     */
    private static final String CONDITIONAL_KEYWORDS =
        "#?(Если|ИначеЕсли|If|ElsIf)*(Тогда|Then),#?(?:Иначе|Else),#?(?:КонецЕсли|EndIf)"; //$NON-NLS-1$
    private static final String METHOD_KEYWORDS =
        "(?:(?:Асинх\\s+|Async\\s+)?(?:Процедура|Функция|Procedure|Function))*," //$NON-NLS-1$
            + "(?:КонецПроцедуры|КонецФункции|EndProcedure|EndFunction)"; //$NON-NLS-1$
    private static final String REGION_KEYWORDS =
        "(?:#Область|#Region)*,(?:#КонецОбласти|#EndRegion)"; //$NON-NLS-1$
    private static final String[] KEYWORD_GROUPS = {
        CONDITIONAL_KEYWORDS,
        "(Для|Пока|For|While)*(Цикл|Do),(?:КонецЦикла|EndDo)", //$NON-NLS-1$
        "(?:Попытка|Try)*,(?:Исключение|Except),(?:КонецПопытки|EndTry)", //$NON-NLS-1$
        METHOD_KEYWORDS,
        REGION_KEYWORDS
    };

    private static final Pattern INNER_SPACES = Pattern.compile("[ \\f\\t\\u000B]+"); //$NON-NLS-1$

    private static final Map<String, Pattern> PATTERNS = new ConcurrentHashMap<>();

    private BslTextFormatter() {}

    /** Уровни разбора между строками. */
    private static final class State
    {
        int instructionLevel;
        int expressionLevel;
        int conditionStartLevel;
        int nextLevelShift;
        boolean startsIndentedBody;
        boolean startsMethod;
    }

    /**
     * Форматирует строки области.
     *
     * @param lines строки области без разделителей
     * @param lineAbove строка над областью или {@code null}, если область начинается с первой строки
     * @return новые строки области (их число меняется только сжатием пустых строк)
     */
    static List<String> format(List<String> lines, String lineAbove, Settings settings)
    {
        List<String> document = new ArrayList<>(lines);
        if (document.isEmpty())
            return document;
        boolean hasLineAbove = lineAbove != null;
        String firstLine = hasLineAbove ? lineAbove : document.get(0);
        String firstLineIndent = leadingWhitespace(firstLine).replace("\t", " ".repeat(settings.tabWidth)); //$NON-NLS-1$ //$NON-NLS-2$
        int baseLevel = firstLineIndent.length() / Math.max(1, settings.tabWidth);
        if (hasLineAbove)
            document.add(0, lineAbove);

        State state = new State();
        boolean indentMethodParameters = settings.reindent && settings.continuationShift && settings.indentMethodInternal;
        int methodDeclarationLevel = -1;
        int statementLevel = baseLevel;
        int pendingBodyLevel = -1;
        String previousLine = null;
        Integer commentedBlockLevel = null;
        for (int index = 0; index < document.size(); index++)
        {
            String line = document.get(index);
            boolean editable = index >= settings.firstEditableLine;
            String lineTrimmedLeft = trimLeft(line);
            if (lineTrimmedLeft.startsWith("~") && trimRight(line).endsWith(":")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                // Метка
                if (editable && settings.reindent && !settings.preserveStructureIndent)
                    document.set(index, lineTrimmedLeft);
                continue;
            }
            String bare = trim(line);
            String code = fillCommentsAndLiterals(bare);
            String bareCode = trim(code);
            String content = settings.preserveStructureIndent ? lineTrimmedLeft : bare;
            if (index > 0 && settings.compressBlankLines && bare.isEmpty())
            {
                String nextLine = index == document.size() - 1 ? "" : trimLeft(document.get(index + 1)); //$NON-NLS-1$
                boolean canDelete = true;
                if (isBlank(previousLine))
                {
                    //
                }
                else if ((startsWith(nextLine, "//") //$NON-NLS-1$
                        || startsWith(nextLine, "#") //$NON-NLS-1$
                        || startsWith(previousLine, "#") //$NON-NLS-1$
                        || startsWith(nextLine, "&")) //$NON-NLS-1$
                    && !isMethodStart(previousLine))
                {
                    canDelete = false;
                    commentedBlockLevel = state.instructionLevel;
                }
                else if ((commentedBlockLevel != null && commentedBlockLevel.intValue() == state.instructionLevel
                        && !startsWith(nextLine, "Иначе") && !startsWith(nextLine, "Конец") //$NON-NLS-1$ //$NON-NLS-2$
                        && !startsWith(nextLine, "Else") && !startsWith(nextLine, "End")) //$NON-NLS-1$ //$NON-NLS-2$
                    || isMethodStart(nextLine)
                    || isMethodEnd(previousLine))
                {
                    canDelete = false;
                    commentedBlockLevel = null;
                }
                else
                {
                    commentedBlockLevel = null;
                }
                if (canDelete && editable)
                {
                    document.remove(index);
                    if (document.size() < index + 1)
                        break;
                    index--;
                    continue;
                }
            }
            if (editable && settings.compressInnerSpaces && !bare.startsWith("|") && !startsWith(bare, "//")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                int quote = content.indexOf('"');
                String head = quote < 0 ? content : content.substring(0, quote);
                content = INNER_SPACES.matcher(head).replaceAll(" ") + (quote < 0 ? "" : content.substring(quote)); //$NON-NLS-1$ //$NON-NLS-2$
            }
            int levelShift = 0;
            int previousExpressionLevel = state.expressionLevel;
            int previousInstructionLevel = state.instructionLevel;
            boolean keywordFound = findFormattingKeywords(code, state, previousLine, settings);
            boolean inMethodParameters = methodDeclarationLevel >= 0 && !keywordFound
                && (previousExpressionLevel > 0 || bareCode.startsWith("(")); //$NON-NLS-1$
            state.instructionLevel = Math.max(-baseLevel, state.instructionLevel);
            if (index > 0)
            {
                if (!keywordFound)
                {
                    if (state.expressionLevel == 1 && bareCode.startsWith(")")) // В конце сигнатуры //$NON-NLS-1$
                        levelShift = state.expressionLevel - 2;
                    else
                        levelShift = state.expressionLevel;
                    if (!settings.continuationShift)
                        levelShift = Math.min(levelShift, 1);
                }
                int lineLevel = baseLevel + state.instructionLevel + levelShift;
                if (inMethodParameters && !bareCode.isEmpty()
                    && !bare.startsWith("|") && !bare.startsWith("#") && !bare.startsWith("&")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                {
                    if (editable)
                    {
                        boolean closingLine = previousExpressionLevel == 1 && bareCode.startsWith(")"); //$NON-NLS-1$
                        int parameterLevel = methodDeclarationLevel + (closingLine ? 0 : 2);
                        document.set(index, lineWithIndent(line, content, parameterLevel, settings));
                    }
                }
                else if (settings.preserveStructureIndent)
                {
                    boolean continuation = previousExpressionLevel > 0 && !keywordFound;
                    String indent = leadingWhitespace(line);
                    int columns = indentColumns(indent, settings.tabWidth);
                    boolean bodyStart = pendingBodyLevel >= 0 && !continuation && !bare.isEmpty()
                        && !bare.startsWith("#") && state.instructionLevel >= previousInstructionLevel; //$NON-NLS-1$
                    if (bodyStart)
                        lineLevel = Math.max(lineLevel, pendingBodyLevel);
                    boolean missingBodyIndent = bodyStart && editable && settings.reindent
                        && columns < pendingBodyLevel * settings.tabWidth;
                    boolean excess = editable && !continuation && settings.reindent && settings.removeExcessIndent && !bare.isEmpty()
                        && !bare.startsWith("#") && columns > lineLevel * settings.tabWidth; //$NON-NLS-1$
                    int appliedLevel = missingBodyIndent ? pendingBodyLevel : lineLevel;
                    if (!continuation)
                        statementLevel = excess || missingBodyIndent ? appliedLevel : columns / settings.tabWidth;
                    if (!editable || lineTrimmedLeft.startsWith("|")) //$NON-NLS-1$
                    {
                        // Контекст и строки литерала сохраняются.
                    }
                    else if (continuation && settings.continuationShift && !settings.alignContinuation && !bare.isEmpty()
                        && !bare.startsWith("#") && !bare.startsWith("&")) //$NON-NLS-1$ //$NON-NLS-2$
                        document.set(index, lineWithIndent(line, content, statementLevel + levelShift, settings));
                    else if (missingBodyIndent || excess)
                        document.set(index, lineWithIndent(line, content, appliedLevel, settings));
                    else
                        document.set(index, indent + content);
                }
                else if (editable && !lineTrimmedLeft.startsWith("|")) //$NON-NLS-1$
                    document.set(index, lineWithIndent(line, content, lineLevel, settings));
            }
            else
            {
                if (keywordFound)
                    state.instructionLevel = 0;
                if (editable && !hasLineAbove && !settings.preserveStructureIndent && !lineTrimmedLeft.startsWith("|")) //$NON-NLS-1$
                    document.set(index, lineWithIndent(line, content, baseLevel, settings));
            }
            if (!bareCode.isEmpty())
                pendingBodyLevel = -1;
            if (settings.preserveStructureIndent && state.startsIndentedBody)
                pendingBodyLevel = indentColumns(leadingWhitespace(document.get(index)), settings.tabWidth)
                    / settings.tabWidth + 1;
            state.instructionLevel += state.nextLevelShift;
            previousLine = line;
            if (isBlank(code))
                continue;
            int newExpressionLevel;
            if (bareCode.startsWith("&") || bareCode.endsWith(";")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                newExpressionLevel = 0;
            }
            else
            {
                newExpressionLevel = state.expressionLevel;
                if (newExpressionLevel == 0 && !keywordFound && !inMethodParameters)
                    newExpressionLevel = 1;
                newExpressionLevel = Math.max(0,
                    newExpressionLevel + count(bareCode, '(') - count(bareCode, ')'));
            }
            state.expressionLevel = newExpressionLevel;
            if (indentMethodParameters && state.startsMethod && (newExpressionLevel > 0 || bareCode.indexOf('(') < 0))
                methodDeclarationLevel = indentColumns(leadingWhitespace(document.get(index)), settings.tabWidth)
                    / settings.tabWidth;
            else if (newExpressionLevel == 0 || !inMethodParameters)
                methodDeclarationLevel = -1;
        }
        if (hasLineAbove && !document.isEmpty())
            document.remove(0);
        return document;
    }

    /** {@code НайтиКлючевыеСловаФорматирования}. */
    private static boolean findFormattingKeywords(String code, State state, String previousLine, Settings settings)
    {
        state.nextLevelShift = 0;
        state.startsIndentedBody = false;
        state.startsMethod = false;
        boolean found = false;
        boolean foundReliably = false;
        for (String group : KEYWORD_GROUPS)
        {
            boolean noIndent = (group == METHOD_KEYWORDS && !settings.indentMethodInternal)
                || (group == CONDITIONAL_KEYWORDS && !settings.indentInsideConditional)
                || (group == REGION_KEYWORDS && settings.preserveStructureIndent);
            int indent = noIndent ? 0 : 1;
            String[] words = group.split(","); //$NON-NLS-1$
            for (int i = 0; i < words.length; i++)
                words[i] = words[i].trim();
            String constructionEnd = words[words.length - 1];
            if (count(EMPTY_LINE_START + constructionEnd + "(?=//|\\s*;|\\s*$)", code) > 0) //$NON-NLS-1$
            {
                state.instructionLevel -= indent;
                found = true;
            }
            else
            {
                for (int wordIndex = 0; wordIndex < words.length - 1; wordIndex++)
                {
                    String word = words[wordIndex];
                    if (word.indexOf('*') < 0)
                    {
                        if (count(EMPTY_LINE_START + word + "(?=//|\\s*$)", code) > 0) //$NON-NLS-1$
                        {
                            state.instructionLevel -= indent;
                            found = true;
                            state.nextLevelShift = indent;
                            state.expressionLevel = 0;
                        }
                    }
                    else
                    {
                        String[] fragments = word.split("\\*", -1); //$NON-NLS-1$
                        if (!fragments[1].isEmpty()
                            && count(EMPTY_LINE_START + fragments[1] + "(?=//|\\s*$)", code) > 0) //$NON-NLS-1$
                        {
                            // Конец условия на отдельной строке
                            state.instructionLevel = state.conditionStartLevel;
                            found = true;
                            state.nextLevelShift = indent;
                            state.startsIndentedBody = indent > 0;
                            state.expressionLevel = 0;
                        }
                        else
                        {
                            Matcher starts = pattern(EMPTY_LINE_START + fragments[0] + "(?=//|\\s|$)").matcher(code); //$NON-NLS-1$
                            int conditionStarts = 0;
                            String firstWord = ""; //$NON-NLS-1$
                            while (starts.find())
                            {
                                if (conditionStarts == 0 && starts.groupCount() > 0 && starts.group(1) != null)
                                    firstWord = starts.group(1);
                                conditionStarts++;
                            }
                            boolean needConstructionEnd = false;
                            int conditionEnds;
                            if (!fragments[1].isEmpty())
                            {
                                Matcher ends = pattern(PRE_NAME + fragments[1] + "(?=//|\\s|$)([^\\n]*)").matcher(code); //$NON-NLS-1$
                                conditionEnds = 0;
                                String lineEnd = null;
                                while (ends.find())
                                {
                                    conditionEnds++;
                                    lineEnd = ends.group(1);
                                }
                                if (conditionEnds > 0)
                                    needConstructionEnd = lineEnd != null && !lineEnd.isEmpty()
                                        && !trimLeft(lineEnd).startsWith("//"); //$NON-NLS-1$
                            }
                            else
                            {
                                conditionEnds = conditionStarts;
                            }
                            if (wordIndex > 0 || "ИначеЕсли".equalsIgnoreCase(firstWord) //$NON-NLS-1$
                                || "ElsIf".equalsIgnoreCase(firstWord)) //$NON-NLS-1$
                                state.instructionLevel -= indent;
                            if (conditionStarts > conditionEnds)
                            {
                                state.expressionLevel = 1;
                                found = true;
                                state.conditionStartLevel = state.instructionLevel;
                            }
                            if (conditionEnds > 0)
                            {
                                state.expressionLevel = 0;
                                found = true;
                                foundReliably = conditionStarts >= conditionEnds;
                                state.startsMethod = group == METHOD_KEYWORDS;
                                boolean directive = code.startsWith("#"); //$NON-NLS-1$
                                if ((!needConstructionEnd && !directive)
                                    || ((settings.preserveStructureIndent
                                            || state.instructionLevel > 0
                                            || !directive
                                            || (previousLine != null && !previousLine.isEmpty()
                                                && !trimLeft(previousLine).startsWith("//"))) //$NON-NLS-1$
                                        && count(PRE_NAME + constructionEnd + "(?=//|\\s*;|\\s*$)", code) == 0)) //$NON-NLS-1$
                                    state.nextLevelShift = indent;
                            }
                        }
                    }
                    if (found && foundReliably)
                        break;
                }
            }
            if (found && foundReliably)
                break;
        }
        return found;
    }

    /** {@code ЗалитьКомментарииИСтроковыеЛитералы}: длина строки меняется. */
    static String fillCommentsAndLiterals(String text)
    {
        if (text == null || text.isEmpty())
            return text;
        Matcher matcher = FILL_PATTERN.matcher(text);
        StringBuilder result = new StringBuilder(text.length());
        while (matcher.find())
        {
            for (int group = 1; group <= 4; group++)
            {
                String value = matcher.group(group);
                if (value != null)
                    result.append(value);
            }
        }
        return result.toString();
    }

    private static int indentColumns(String indent, int tabWidth)
    {
        int columns = 0;
        for (int i = 0; i < indent.length(); i++)
            columns += indent.charAt(i) == '\t' ? tabWidth - columns % tabWidth : 1;
        return columns;
    }

    private static String lineWithIndent(String original, String bare, int level, Settings settings)
    {
        if (bare.isEmpty())
            return bare;
        if (!settings.reindent)
            return leadingWhitespace(original) + bare;
        if (settings.noIndentPreprocessor && bare.startsWith("#")) //$NON-NLS-1$
            return bare;
        return settings.indentUnit.repeat(Math.max(0, level)) + bare;
    }

    private static boolean isMethodStart(String line)
    {
        return startsWith(line, "Процедура ") || startsWith(line, "Функция ") //$NON-NLS-1$ //$NON-NLS-2$
            || startsWith(line, "Procedure ") || startsWith(line, "Function "); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isMethodEnd(String line)
    {
        return startsWith(line, "КонецПроцедуры") || startsWith(line, "КонецФункции") //$NON-NLS-1$ //$NON-NLS-2$
            || startsWith(line, "EndProcedure") || startsWith(line, "EndFunction"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** {@code СтрНачинаетсяСЛкс} без учёта регистра. */
    private static boolean startsWith(String text, String prefix)
    {
        return text != null && text.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static int count(String regex, String text)
    {
        Matcher matcher = pattern(regex).matcher(text);
        int result = 0;
        while (matcher.find())
            result++;
        return result;
    }

    private static int count(String text, char c)
    {
        int result = 0;
        for (int i = 0; i < text.length(); i++)
        {
            if (text.charAt(i) == c)
                result++;
        }
        return result;
    }

    private static Pattern pattern(String regex)
    {
        return PATTERNS.computeIfAbsent(regex, BslTextFormatter::compile);
    }

    private static Pattern compile(String regex)
    {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    static boolean isBlank(String text)
    {
        return text == null || trim(text).isEmpty();
    }

    private static boolean isSpace(char c)
    {
        return c == ' ' || c == '\t' || c == '\u00a0' || c == '\f' || c == '\r' || c == '\u000B';
    }

    static String leadingWhitespace(String text)
    {
        int i = 0;
        while (i < text.length() && isSpace(text.charAt(i)))
            i++;
        return text.substring(0, i);
    }

    static String trimLeft(String text)
    {
        return text.substring(leadingWhitespace(text).length());
    }

    static String trimRight(String text)
    {
        int end = text.length();
        while (end > 0 && isSpace(text.charAt(end - 1)))
            end--;
        return text.substring(0, end);
    }

    static String trim(String text)
    {
        return trimRight(trimLeft(text));
    }
}
