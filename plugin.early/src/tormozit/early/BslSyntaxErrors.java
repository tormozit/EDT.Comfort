package tormozit.early;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.SyntaxErrorMessage;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.parser.ParseResult;

/** Синтаксические ошибки BSL, которые потребители Комфорта могут использовать в диагностике. */
public final class BslSyntaxErrors
{
    private static final Pattern MISSING_SEMICOLON = Pattern.compile(
        "(?:Синтаксическая ошибка\\. Пропущена лексема \";\" у|Syntax error\\. Missing token \";\" at) \"'([^']+)'\""); //$NON-NLS-1$
    private static final Set<String> GROUP_BOUNDARIES = Set.of(
        "конецпроцедуры", "endprocedure", "конецфункции", "endfunction", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "конецесли", "endif", "конеццикла", "enddo", "конецпопытки", "endtry", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        "иначеесли", "elsif", "иначе", "else", "исключение", "except", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        "#конецесли", "#endif", "#иначеесли", "#elsif", "#иначе", "#else", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        "конецобласти", "#конецобласти", "endregion", "#endregion", "<eof>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$

    private BslSyntaxErrors()
    {
    }

    public static boolean hasErrors(IParseResult parse)
    {
        if (parse == null || !parse.hasSyntaxErrors())
            return false;
        var nodes = parse.getSyntaxErrors().iterator();
        // Если парсер сообщил об ошибке без узла, фильтровать нечего.
        if (!nodes.hasNext())
            return true;
        while (nodes.hasNext())
            if (message(nodes.next()) != null)
                return true;
        return false;
    }

    public static List<INode> nodes(IParseResult parse)
    {
        if (parse == null || !parse.hasSyntaxErrors())
            return List.of();
        List<INode> errors = new ArrayList<>();
        for (INode node : parse.getSyntaxErrors())
            if (message(node) != null)
                errors.add(node);
        return errors;
    }

    public static SyntaxErrorMessage message(INode node)
    {
        SyntaxErrorMessage message = node.getSyntaxErrorMessage();
        return message != null && !isOptionalSemicolon(message.getMessage()) ? message : null;
    }

    /** Переносит исходное состояние результата при возврате к полному дереву EDT. */
    public static ParseResult copyAsFullResult(IParseResult parse, ICompositeNode root)
    {
        return new ParseResult(parse.getRootASTElement(), root, parse.hasSyntaxErrors());
    }

    private static boolean isOptionalSemicolon(String message)
    {
        if (message == null || !message.contains("\";\"")) //$NON-NLS-1$
            return false;
        var missing = MISSING_SEMICOLON.matcher(message);
        return missing.matches() && GROUP_BOUNDARIES.contains(missing.group(1).toLowerCase(Locale.ROOT));
    }
}
