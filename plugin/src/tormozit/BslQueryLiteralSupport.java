package tormozit;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.text.DefaultPositionUpdater;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IDocumentListener;
import org.eclipse.jface.text.IInformationControlCreator;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.IViewportListener;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.Region;
import org.eclipse.jface.text.TextUtilities;
import org.eclipse.jface.internal.text.html.HTMLPrinter;
import org.eclipse.jface.text.ITextHoverExtension;
import org.eclipse.jface.text.hyperlink.IHyperlink;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetector;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetectorExtension;
import org.eclipse.jface.text.hyperlink.IHyperlinkDetectorExtension2;
import org.eclipse.jface.text.contentassist.ContentAssistant;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension2;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension3;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension5;
import org.eclipse.jface.text.contentassist.ICompletionProposalExtension6;
import org.eclipse.jface.text.contentassist.IContentAssistProcessor;
import org.eclipse.jface.text.contentassist.IContextInformation;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.AnnotationModelEvent;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.IAnnotationModelExtension;
import org.eclipse.jface.text.source.IAnnotationModelListener;
import org.eclipse.jface.text.source.IAnnotationModelListenerExtension;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.TextStyle;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.diagnostics.Severity;
import org.eclipse.xtext.resource.ILocationInFileProvider;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.Keyword;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.TerminalsTokenTypeToPartitionMapper;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.ui.editor.XtextSourceViewer;
import org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal;
import org.eclipse.xtext.ui.editor.contentassist.ContentAssistContext;
import org.eclipse.xtext.ui.editor.contentassist.ICompletionProposalAcceptor;
import org.eclipse.xtext.ui.editor.contentassist.IContentProposalProvider;
import org.eclipse.xtext.ui.editor.contentassist.XtextContentAssistProcessor;
import org.eclipse.xtext.ui.editor.embedded.EmbeddedEditor;
import org.eclipse.xtext.ui.editor.hover.IEObjectHoverProvider;
import org.eclipse.xtext.ui.editor.hover.IEObjectHover;
import org.eclipse.xtext.ui.editor.hover.html.DefaultEObjectHoverProvider;
import org.eclipse.xtext.ui.editor.hover.html.XtextBrowserInformationControlInput;
import org.eclipse.xtext.ui.editor.hyperlinking.XtextHyperlink;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.util.ITextRegion;
import org.eclipse.xtext.validation.CheckMode;
import org.eclipse.xtext.validation.IResourceValidator;
import org.eclipse.xtext.validation.Issue;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;
import com._1c.g5.v8.dt.bsl.ui.quickfix.BslCheckSuppressor;
import com._1c.g5.v8.dt.bsl.validation.BslSuppressionProvider;
import com._1c.g5.v8.dt.core.platform.IDtProject;
import com._1c.g5.v8.dt.metadata.dbview.DbViewElement;
import com._1c.g5.v8.dt.metadata.dbview.DbViewFieldDef;
import com._1c.g5.v8.dt.md.ui.sattribute.StandardObjectProxy;
import com._1c.g5.v8.dt.metadata.dbview.DbViewSelectDef;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.ql.DerivedTypeComputerForDbViewQuery;
import com._1c.g5.v8.dt.ql.QlUtil;
import com._1c.g5.v8.dt.ql.model.DbViewFromQuery;
import com._1c.g5.v8.dt.ql.model.FunctionInvocationExpression;
import com._1c.g5.v8.dt.ql.model.LogicalCompareOperatorExpression;
import com._1c.g5.v8.dt.ql.model.MultiPartCommonExpression;
import com._1c.g5.v8.dt.ql.model.MultiPartQuerySchemaTable;
import com._1c.g5.v8.dt.ql.model.QlPackage;
import com._1c.g5.v8.dt.ql.model.QuerySchemaTableParameter;
import com._1c.g5.v8.dt.ql.model.SinglePartCommonExpression;
import com._1c.g5.v8.dt.ql.model.SinglePartQuerySchemaTable;
import com._1c.g5.v8.dt.ql.typesystem.IDynamicDbViewFieldComputer;
import com._1c.g5.v8.dt.ql.typesystem.IExpressionTypeChecker;
import com._1c.g5.v8.dt.qw.ui.ql.QlEditor;
import com._1c.g5.v8.dt.qw.ui.utils.ExpressionEditingType;
import com._1c.g5.v8.dt.validation.git.IGitMarkerFilterManager;
import com._1c.g5.v8.dt.validation.git.IGitMarkerFilterManagerListener;
import com.e1c.g5.v8.dt.check.ICheckParameters;
import com.e1c.g5.v8.dt.check.WrongParameterException;
import com.e1c.g5.v8.dt.check.settings.CheckSettingsChange;
import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com.e1c.g5.v8.dt.check.settings.ICheckSettingsChangeListener;

/**
 * Автодополнение в строковом литерале с текстом запроса без ИР (issue 837). Список даёт
 * штатный процессор языка запросов скрытого {@link QlEditor} — того же, на котором EDT
 * строит окно «Редактор запроса» ({@code QueryTextEditDialog}): в него кладётся текст
 * литерала целиком (поля из {@code ВЫБРАТЬ} разрешаются по {@code ИЗ} ниже каретки), а
 * предложения переносятся обратно в литерал BSL — с {@code |} в начале новых строк и
 * удвоенными кавычками. Список считается по сегменту, как у литерала-аргумента вызова
 * (issue 628): от начала слова, дальше его сужает наш фильтр.
 *
 * <p>Тем же скрытым редактором проверяются литералы-запросы видимой области модуля: ошибки
 * языка запросов показываются живыми маркерами без автопроверок проекта
 * ({@link #attachMarkers}).
 */
final class BslQueryLiteralSupport
{
    private BslQueryLiteralSupport() {}

    private static final Map<IDocument, QueryGroupIndices> QUERY_GROUP_INDICES =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static final Map<IDocument, QueryExpectedType> QUERY_TYPES =
        Collections.synchronizedMap(new WeakHashMap<>());

    /** Проект + имя определяемого типа → суффикс строки списка (как в навигаторе); пусто — без суффикса. */
    private static final Map<String, String> DEFINED_TYPE_SUFFIXES = new ConcurrentHashMap<>();

    private static String suffixKey(String projectName, String definedTypeName)
    {
        return projectName + '\u0000' + definedTypeName;
    }

    private static QueryExpectedType queryTypesAt(IDocument document, int caret)
    {
        QueryExpectedType state = QUERY_TYPES.get(document);
        try
        {
            return state != null && segmentKeyAt(document, caret) == state.sourceKey
                && document.get(0, state.sourcePrefix.length()).equals(state.sourcePrefix) ? state : null;
        }
        catch (Exception error)
        {
            return null;
        }
    }

    static String parentTypeTextAt(IDocument document, int caret)
    {
        QueryExpectedType state = queryTypesAt(document, caret);
        return state != null ? state.parentNames : null;
    }

    static String expectedTypeTextAt(IDocument document, int caret)
    {
        QueryExpectedType state = queryTypesAt(document, caret);
        return state != null ? String.join(", ", state.expectedNames) : null; //$NON-NLS-1$
    }

    static Boolean autoOpenAt(IDocument document, int caret)
    {
        QueryExpectedType state = queryTypesAt(document, caret);
        return state != null ? !state.premiums.autoOpen().isEmpty() : null;
    }

    static Integer premiumOf(ICompletionProposal proposal)
    {
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        return raw instanceof QueryLiteralProposal query
            ? query.expectedType.premiums.values().getOrDefault(
                SmartContentAssistProcessor.filterMatchName(raw).toLowerCase(java.util.Locale.ROOT), 0) : null;
    }

    /** Ожидаемые типы места строки запроса; {@code null} — строка не из литерала запроса. */
    static List<String> expectedTypesOf(ICompletionProposal proposal)
    {
        return SmartContentAssistProcessor.unwrapProposal(proposal) instanceof QueryLiteralProposal query
            ? query.expectedType.expectedNames : null;
    }

    /**
     * Выбор строки запроса для статистики выбора слов: контекст ({@code ТипКонтекстаСтатистики} ИР), описано
     * ли слово в платформе, проект.
     */
    record QueryChoice(String context, boolean platformWord, IProject project) {}

    /**
     * {@code null} — строка не из литерала запроса. Слово платформы — без родителя: ключевое слово или функция
     * языка запросов (EDT пишет их прописными) и корневой тип ({@code Справочник}); остальное (таблицы, поля,
     * псевдонимы, параметры) — слово проекта.
     */
    static QueryChoice choiceOf(ICompletionProposal proposal)
    {
        if (!(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof QueryLiteralProposal query))
            return null;
        String parent = query.expectedType.parent();
        String word = SmartContentAssistProcessor.filterMatchName(query);
        boolean platformWord = parent.isEmpty() && !word.startsWith("&") //$NON-NLS-1$
            && (isUpperCaseWord(word) || MdTypeMapping.isKnownMdRootType(word));
        return new QueryChoice(BslExpectedTypePremiums.queryStatisticsContext(parent, query.expectedType.parentNames),
            platformWord, query.project);
    }

    private static boolean isUpperCaseWord(String word)
    {
        boolean letter = false;
        for (int i = 0; i < word.length(); i++)
        {
            char c = word.charAt(i);
            if (Character.isLowerCase(c))
                return false;
            letter |= Character.isLetter(c);
        }
        return letter;
    }

    static boolean hasPremiums(ICompletionProposal[] proposals)
    {
        for (ICompletionProposal proposal : proposals)
            if (SmartContentAssistProcessor.unwrapProposal(proposal) instanceof QueryLiteralProposal query)
                return !query.expectedType.premiums.values().isEmpty();
        return false;
    }

    private record QueryGroupIndices(long stamp, Map<Integer, String> byLine) {}

    /** Готовые номера запросов по строкам модели; рисование не разбирает текст. */
    static Map<Integer, String> queryGroupIndices(IDocument document)
    {
        QueryGroupIndices indices = QUERY_GROUP_INDICES.get(document);
        return indices != null && document instanceof IDocumentExtension4 stamped
            && indices.stamp() == stamped.getModificationStamp()
            && ComfortSettings.isLiteralFoldingEnabled(ComfortSettings.PREF_FOLD_BATCH_QUERIES)
                ? indices.byLine() : Map.of();
    }

    /** Дополнительные группы штатного расчёта свёрток BSL (issue 841). */
    @SuppressWarnings("unchecked")
    static void addLiteralFolding(Object document, Object regionAcceptor)
    {
        boolean queries = ComfortSettings.isLiteralFoldingEnabled(ComfortSettings.PREF_FOLD_BATCH_QUERIES);
        boolean texts = ComfortSettings.isLiteralFoldingEnabled(ComfortSettings.PREF_FOLD_TEXT_LITERALS);
        if ((!queries && !texts)
            || !(document instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument doc)
            || !(regionAcceptor instanceof org.eclipse.xtext.ui.editor.folding.IFoldingRegionAcceptor<?>))
            return;
        var acceptor = (org.eclipse.xtext.ui.editor.folding.IFoldingRegionAcceptor<org.eclipse.xtext.util.ITextRegion>) regionAcceptor;
        try
        {
            var readModel = doc.getClass().getMethod("readOnlyDataModelWithoutSync", org.eclipse.xtext.util.concurrent.IUnitOfWork.class); //$NON-NLS-1$
            readModel.invoke(doc,
                (org.eclipse.xtext.util.concurrent.IUnitOfWork<Object, org.eclipse.xtext.resource.XtextResource>) resource -> {
                long stamp = ((IDocumentExtension4) doc).getModificationStamp();
                if (resource == null || resource.getParseResult() == null
                    || !doc.get().equals(resource.getParseResult().getRootNode().getText()))
                    return null;
                Map<Integer, String> indices = new HashMap<>();
                // Не resource.getAllContents(): getContents() ставит производное состояние BSL
                // (ForkJoin на десятки секунд для большого модуля) прямо в UI при открытии редактора.
                var root = resource.getParseResult().getRootASTElement();
                if (root == null)
                    return null;
                var objects = root.eAllContents();
                while (objects.hasNext())
                {
                    if (Thread.currentThread().isInterrupted())
                        throw new org.eclipse.core.runtime.OperationCanceledException();
                    if (!(objects.next() instanceof StringLiteral literal))
                        continue;
                    var lines = NodeModelUtils.findNodesForFeature(literal, BslPackage.Literals.STRING_LITERAL__LINES);
                    if (lines.isEmpty() || lines.get(0).getStartLine() == lines.get(lines.size() - 1).getEndLine())
                        continue;
                    Set<Integer> usedLines = new HashSet<>();
                    int lineCount = lines.get(lines.size() - 1).getEndLine() - lines.get(0).getStartLine() + 1;
                    if (texts && lineCount >= ComfortSettings.LARGE_TEXT_LITERAL_MIN_LINES)
                        acceptLiteralFold(doc, acceptor, usedLines, lines.get(0).getOffset(),
                            lines.get(lines.size() - 1).getEndOffset(), ComfortSettings.isTextLiteralInitiallyFolded());
                    if (queries)
                    {
                        Literal parsed = parse(doc, lines.get(0).getOffset() + 1, true, lineCount - 1);
                        if (parsed != null && parsed.closeQuote >= 0 && parsed.isQuery())
                            addBatchQueryFolding(doc, acceptor, usedLines, parsed, indices);
                    }
                }
                if (stamp == ((IDocumentExtension4) doc).getModificationStamp())
                    QUERY_GROUP_INDICES.put(doc, new QueryGroupIndices(stamp, Map.copyOf(indices)));
                return null;
            });
        }
        catch (org.eclipse.core.runtime.OperationCanceledException cancelled)
        {
            throw cancelled;
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError error)
        {
            // сворачивание литералов необязательно — штатное остаётся
        }
    }

    /** Только границы по «;», без парсера QL и построения модели запроса. */
    private static void addBatchQueryFolding(IDocument doc,
        org.eclipse.xtext.ui.editor.folding.IFoldingRegionAcceptor<org.eclipse.xtext.util.ITextRegion> acceptor,
        Set<Integer> usedLines, Literal literal, Map<Integer, String> indices) throws org.eclipse.jface.text.BadLocationException
    {
        Map<Integer, Integer> batchIndices = new LinkedHashMap<>();
        int start = -1;
        int last = -1;
        int queryIndex = 0;
        boolean quoted = false;
        boolean comment = false;
        boolean separatorSeen = false;
        for (int i = 0; i < literal.text.length(); i++)
        {
            char c = literal.text.charAt(i);
            if (comment)
            {
                if (c == '\n' || c == '\r')
                    comment = false;
                continue;
            }
            if (!quoted && c == '/' && i + 1 < literal.text.length() && literal.text.charAt(i + 1) == '/')
            {
                comment = true;
                i++;
                continue;
            }
            if (!quoted && c == ';')
            {
                if (start >= 0)
                {
                    batchIndices.put(doc.getLineOfOffset(literal.docOffset(start)), queryIndex++);
                    acceptLiteralFold(doc, acceptor, usedLines, literal.docOffset(start), literal.docOffset(i) + 1);
                }
                start = -1;
                last = -1;
                separatorSeen = true;
                continue;
            }
            if (!Character.isWhitespace(c))
            {
                if (start < 0)
                    start = i;
                last = i;
            }
            // Удвоенные кавычки дают два переключения и оставляют состояние прежним.
            if (c == '"')
                quoted = !quoted;
        }
        if (separatorSeen && start >= 0)
        {
            batchIndices.put(doc.getLineOfOffset(literal.docOffset(start)), queryIndex++);
            acceptLiteralFold(doc, acceptor, usedLines, literal.docOffset(start), literal.docOffset(last) + 1);
        }
        for (var entry : batchIndices.entrySet())
            indices.put(entry.getKey(), "[" + entry.getValue() + "/-" + (queryIndex - entry.getValue()) + "]"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static void acceptLiteralFold(IDocument doc,
        org.eclipse.xtext.ui.editor.folding.IFoldingRegionAcceptor<org.eclipse.xtext.util.ITextRegion> acceptor,
        Set<Integer> usedLines, int start, int end)
    {
        acceptLiteralFold(doc, acceptor, usedLines, start, end, false);
    }

    private static void acceptLiteralFold(IDocument doc,
        org.eclipse.xtext.ui.editor.folding.IFoldingRegionAcceptor<org.eclipse.xtext.util.ITextRegion> acceptor,
        Set<Integer> usedLines, int start, int end, boolean initiallyFolded)
    {
        try
        {
            int firstLine = doc.getLineOfOffset(start);
            // Штатный acceptor расширяет диапазон до целых строк; на строке возможен один маркер.
            if (end <= start || doc.getLineOfOffset(end - 1) <= firstLine || !usedLines.add(firstLine))
                return;
            var caption = new org.eclipse.xtext.util.TextRegion(start, 0);
            if (initiallyFolded)
                // ICustomFoldingRegionAcceptor.accept: подтверждено javap lcore-ui.
                acceptor.getClass().getMethod("accept", int.class, int.class, org.eclipse.xtext.util.ITextRegion.class, boolean.class) //$NON-NLS-1$
                    .invoke(acceptor, start, end - start, caption, true);
            else
                acceptor.accept(start, end - start, caption);
        }
        catch (org.eclipse.jface.text.BadLocationException | ReflectiveOperationException error)
        {
            // область пропускаем
        }
    }

    /** Хаб EDT пропускает фрагменты составных запросов и заготовки. */
    static void installCheckWeavingHook()
    {
        QueryLiteralWeaving.install();
    }

    /** Область одного штатного расчёта полного списка; не переносится в другие потоки. */
    private static final ThreadLocal<NativeCompletionScope> NATIVE_COMPLETION_SCOPE = new ThreadLocal<>();

    private static final class NativeCompletionScope
    {
        /** Каретка не после точки: литеральные функции нужны в любом выражении. */
        private boolean rootLevel;
        private boolean literalsAdded;
    }

    /**
     * ЗНАЧЕНИЕ(…), ДАТАВРЕМЯ(…), ТИП(…), ВЫРАЗИТЬ(…) EDT строит только в
     * {@code completeTopSelector_SelectFields} и {@code complete_AbstractExpression}; правый
     * операнд сравнения и прочие выражения их не получают. Тот же штатный
     * {@code createLiteralProposals} — один раз на корневом уровне, в контексте без префикса.
     */
    private static void addRootLiterals(Object[] args)
    {
        NativeCompletionScope scope = NATIVE_COMPLETION_SCOPE.get();
        if (scope == null || !scope.rootLevel || scope.literalsAdded
            || !(args[1] instanceof ContentAssistContext context) || !context.getPrefix().isEmpty())
            return;
        scope.literalsAdded = true;
        Object provider = args[0];
        try
        {
            Class<?> baseType = provider.getClass();
            while (!QueryLiteralWeaving.COMPLETION_TARGET.equals(baseType.getName()))
                baseType = baseType.getSuperclass();
            var allowed = baseType.getDeclaredField("allowedAnotherRule"); //$NON-NLS-1$
            allowed.setAccessible(true);
            boolean previous = allowed.getBoolean(provider);
            allowed.setBoolean(provider, true);
            try
            {
                baseType.getMethod("createLiteralProposals", ContentAssistContext.class, //$NON-NLS-1$
                    ICompletionProposalAcceptor.class).invoke(provider, context, args[2]);
            }
            finally
            {
                allowed.setBoolean(provider, previous);
            }
        }
        catch (ReflectiveOperationException | RuntimeException error)
        {
            // другая версия EDT — список без литеральных функций, как у штатного
        }
    }

    /** Полный список ключевых слов нужен в корне; после точки остаётся штатное ограничение EDT. */
    private static boolean applyNativeEmptyPrefixRestriction(Object prefix)
    {
        NativeCompletionScope scope = NATIVE_COMPLETION_SCOPE.get();
        boolean restricted = (prefix == null || ((String)prefix).isEmpty())
            && (scope == null || !scope.rootLevel);
        return restricted;
    }

    /** Второй и третий аргументы вызовов СтрЗаменить…/StrReplace… — фрагменты поиска и замены. */
    static boolean isStringReplaceFragment(StringLiteral literal)
    {
        if (!(literal.eContainer() instanceof Invocation invocation) || invocation.getMethodAccess() == null)
            return false;
        String name = invocation.getMethodAccess().getName();
        if (name == null || !(name.regionMatches(true, 0, "СтрЗаменить", 0, "СтрЗаменить".length()) //$NON-NLS-1$ //$NON-NLS-2$
            || name.regionMatches(true, 0, "StrReplace", 0, "StrReplace".length()))) //$NON-NLS-1$ //$NON-NLS-2$
            return false;
        int argument = invocation.getParams().indexOf(literal);
        return argument == 1 || argument == 2;
    }

    private static boolean shouldSkipLiteralValidation(StringLiteral literal)
    {
        return isStringReplaceFragment(literal)
            || literal.eContainer() instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS;
    }

    static boolean canValidateQueryText(Iterable<String> lines, Pattern exclusionPattern)
    {
        return exclusionPattern == null || !exclusionPattern.matcher(String.join("\n", lines)).find(); //$NON-NLS-1$
    }

    // Эти значения объявляет QlHubOpenModulesWeaving в раннем бандле.
    private static final String EXCLUSION_PATTERN = "exclusionPattern"; //$NON-NLS-1$
    private static final String DEFAULT_EXCLUSION_EXPRESSION = "\\.(?:%|#)"; //$NON-NLS-1$
    private static final Pattern DEFAULT_EXCLUSION_PATTERN = Pattern.compile(DEFAULT_EXCLUSION_EXPRESSION);
    private static volatile QueryExclusionPattern lastExclusionPattern =
        new QueryExclusionPattern(DEFAULT_EXCLUSION_EXPRESSION, DEFAULT_EXCLUSION_PATTERN);

    private record QueryExclusionPattern(String expression, Pattern pattern) {}

    static Pattern hubExclusionPattern(ICheckParameters parameters)
    {
        String expression;
        try
        {
            expression = parameters == null ? null : parameters.getString(EXCLUSION_PATTERN);
        }
        catch (WrongParameterException e)
        {
            return DEFAULT_EXCLUSION_PATTERN;
        }
        if (expression == null)
            return DEFAULT_EXCLUSION_PATTERN;
        if (expression.isBlank())
            return null;
        QueryExclusionPattern cached = lastExclusionPattern;
        if (expression.equals(cached.expression()))
            return cached.pattern();
        Pattern pattern;
        try
        {
            pattern = Pattern.compile(expression);
        }
        catch (PatternSyntaxException e)
        {
            pattern = DEFAULT_EXCLUSION_PATTERN;
        }
        lastExclusionPattern = new QueryExclusionPattern(expression, pattern);
        return pattern;
    }

    /** Текст читается через lines(false), как в BslQlDelegatingCheck.getQueryText. */
    private static boolean shouldSkipHubCheck(Object object)
    {
        return object instanceof StringLiteral literal
            && (shouldSkipLiteralValidation(literal)
                || "ВЫБРАТЬ".equalsIgnoreCase(String.join("\n", literal.lines(false)).strip())); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Мост через JDK Predicate: бандлу EDT не нужна зависимость от Комфорт. */
    private static final class QueryLiteralWeaving implements WeavingHook
    {
        private static final String TARGET = "com.e1c.g5.v8.dt.internal.bsl.check.BslQlDelegatingCheck"; //$NON-NLS-1$
        private static final String COMPLETION_TARGET = "com._1c.g5.v8.dt.ql.ui.contentassist.QlProposalProvider"; //$NON-NLS-1$
        private static final String DCS_COMPLETION_TARGET = "com._1c.g5.v8.dt.ql.dcs.ui.contentassist.QlDcsProposalProvider"; //$NON-NLS-1$
        private static final String CALLBACK = "tormozit.queryLiteral.skipConcatenation"; //$NON-NLS-1$
        private static final String COMPLETION_CALLBACK = "tormozit.queryLiteral.emptyPrefixRestriction"; //$NON-NLS-1$
        private static final String LITERALS_CALLBACK = "tormozit.queryLiteral.rootLiterals"; //$NON-NLS-1$
        private static final String CHECK_DESC = "(Ljava/lang/Object;"
            + "Lcom/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor;"
            + "Lcom/e1c/g5/v8/dt/check/ICheckParameters;Lorg/eclipse/core/runtime/IProgressMonitor;)V"; //$NON-NLS-1$
        private static final AtomicBoolean INSTALLED = new AtomicBoolean();
        private static final Map<Class<?>, Class<?>> COMPLETION_TYPES = new HashMap<>();

        static void install()
        {
            if (!INSTALLED.compareAndSet(false, true))
                return;
            System.getProperties().put(CALLBACK, (Predicate<Object>) BslQueryLiteralSupport::shouldSkipHubCheck);
            System.getProperties().put(COMPLETION_CALLBACK,
                (Predicate<Object>) BslQueryLiteralSupport::applyNativeEmptyPrefixRestriction);
            System.getProperties().put(LITERALS_CALLBACK,
                (java.util.function.Consumer<Object[]>) BslQueryLiteralSupport::addRootLiterals);
            Bundle bundle = FrameworkUtil.getBundle(BslQueryLiteralSupport.class);
            if (bundle != null && bundle.getBundleContext() != null)
                bundle.getBundleContext().registerService(WeavingHook.class, new QueryLiteralWeaving(), null);
        }

        @Override
        public void weave(WovenClass woven)
        {
            boolean completion = COMPLETION_TARGET.equals(woven.getClassName());
            if (woven.getState() != WovenClass.TRANSFORMING || !completion && !TARGET.equals(woven.getClassName()))
                return;
            try
            {
                byte[] transformed = completion ? transformCompletion(woven.getBytes()) : transform(woven.getBytes());
                if (transformed != null)
                    woven.setBytes(transformed);
            }
            catch (RuntimeException | LinkageError error)
            {
                // класс остаётся штатным
            }
        }

        /**
         * QlProposalProvider (com._1c.g5.v8.dt.ql.ui 7.0.100.v202605050943): две проверки пустого префикса запрещают ключевые слова
         * (completeKeyword) и остальные правила (createProposals). В полном списке сегмента
         * префикс намеренно пуст: его фильтрация выполняется уже в видимом редакторе.
         * Меняем только эти вызовы; стек и переходы штатных методов остаются прежними.
         */
        private static byte[] transformCompletion(byte[] original)
        {
            ClassReader reader = new ClassReader(original);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] checks = new int[2];
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    int slot = "createProposals".equals(name) && descriptor.equals( //$NON-NLS-1$
                        "(Lorg/eclipse/xtext/ui/editor/contentassist/ContentAssistContext;Lorg/eclipse/xtext/ui/editor/contentassist/ICompletionProposalAcceptor;)V") //$NON-NLS-1$
                        ? 0 : "completeKeyword".equals(name) && descriptor.equals( //$NON-NLS-1$
                            "(Lorg/eclipse/xtext/Keyword;Lorg/eclipse/xtext/ui/editor/contentassist/ContentAssistContext;Lorg/eclipse/xtext/ui/editor/contentassist/ICompletionProposalAcceptor;)V") ? 1 : -1; //$NON-NLS-1$
                    if (slot < 0)
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String desc, boolean isInterface)
                        {
                            if (opcode != Opcodes.INVOKESTATIC || !"com/google/common/base/Strings".equals(owner) //$NON-NLS-1$
                                || !"isNullOrEmpty".equals(called) || !"(Ljava/lang/String;)Z".equals(desc)) //$NON-NLS-1$ //$NON-NLS-2$
                            {
                                super.visitMethodInsn(opcode, owner, called, desc, isInterface);
                                return;
                            }
                            checks[slot]++;
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            super.visitLdcInsn(COMPLETION_CALLBACK);
                            super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            super.visitInsn(Opcodes.SWAP);
                            super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                        }
                    };
                }
            }, 0);
            return checks[0] == 1 && checks[1] == 1 ? writer.toByteArray() : null;
        }

        /** Подключение к уже созданному процессору: не зависит от ранней загрузки класса EDT. */
        static void installCompletionProvider(IContentAssistProcessor processor)
        {
            if (!(processor instanceof XtextContentAssistProcessor xtext))
                return;
            IContentProposalProvider original = xtext.getContentProposalProvider();
            String providerName = original == null ? "null" : original.getClass().getName(); //$NON-NLS-1$
            if (!COMPLETION_TARGET.equals(providerName) && !DCS_COMPLETION_TARGET.equals(providerName))
                return;
            try
            {
                Class<?> nativeType = original.getClass();
                Class<?> patchedType = completionType(nativeType);
                Object patched;
                if (DCS_COMPLETION_TARGET.equals(providerName))
                {
                    var grammar = nativeType.getDeclaredField("grammarAccess"); //$NON-NLS-1$
                    grammar.setAccessible(true);
                    patched = patchedType.getDeclaredConstructor(grammar.getType()).newInstance(grammar.get(original));
                }
                else
                    patched = patchedType.getDeclaredConstructor().newInstance();
                // Как BslStructureInsertCommentTypes.copyFields: тот же набор сервисов и
                // кэшей EDT, без нового injector и без второго документа запроса.
                for (Class<?> type = nativeType; type != Object.class; type = type.getSuperclass())
                    for (var field : type.getDeclaredFields())
                    {
                        if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers()))
                            continue;
                        field.setAccessible(true);
                        Object value = field.get(original);
                        // QlProposalProvider.dynamicComputer (7.0.100.v202605050943):
                        // фильтруем модель полей до построения подписей и вариантов EDT.
                        if (field.getType() == IDynamicDbViewFieldComputer.class
                            && value instanceof IDynamicDbViewFieldComputer computer)
                            value = new CompletionFieldComputer(computer);
                        field.set(patched, value);
                    }
                xtext.setContentProposalProvider((IContentProposalProvider)patched);
            }
            catch (Exception | LinkageError error)
            {
                // остаётся штатный поставщик
            }
        }

        /** Схема ограничивает только дополнение; разрешение ошибочных обращений нужно проверке. */
        private static final class CompletionFieldComputer implements IDynamicDbViewFieldComputer
        {
            private final IDynamicDbViewFieldComputer delegate;

            CompletionFieldComputer(IDynamicDbViewFieldComputer delegate)
            {
                this.delegate = delegate;
            }

            @Override
            public DbViewElement computeDbView(EObject object)
            {
                return delegate.computeDbView(object);
            }

            @Override
            public List<DbViewElement> computeFieldsBySemanticObject(EObject object)
            {
                List<DbViewElement> fields = delegate.computeFieldsBySemanticObject(object);
                List<DbViewElement> result = new ArrayList<>(fields.size());
                for (DbViewElement field : fields)
                    if (!BslTempTableSessions.isUnknownField(field) && !BslTempTableSessions.isReplacementField(field))
                        result.add(field);
                return result;
            }

            @Override
            public List<DbViewElement> getVirtualFields(DbViewSelectDef view, List<QuerySchemaTableParameter> parameters)
            {
                return delegate.getVirtualFields(view, parameters);
            }
        }

        private static synchronized Class<?> completionType(Class<?> nativeType) throws Exception
        {
            Class<?> cached = COMPLETION_TYPES.get(nativeType);
            if (cached != null)
                return cached;
            String name = nativeType.getName() + "$ComfortLiteralKeywordsV5"; //$NON-NLS-1$
            String substituteKey = name + ".substitute"; //$NON-NLS-1$
            var lookup = MethodHandles.privateLookupIn(nativeType, MethodHandles.lookup());
            // Метод private; доступ — через тот же подтверждённый в репо Lookup API,
            // который EditorTabIconDiagHook использует для штатного метода предка.
            Class<?> baseType = nativeType;
            while (!COMPLETION_TARGET.equals(baseType.getName()))
                baseType = baseType.getSuperclass();
            var baseLookup = MethodHandles.privateLookupIn(baseType, MethodHandles.lookup());
            System.getProperties().put(substituteKey, baseLookup.findVirtual(baseType, "substituteKeyWord", //$NON-NLS-1$
                MethodType.methodType(void.class, Keyword.class, ContentAssistContext.class,
                    ICompletionProposalAcceptor.class)));
            // Константы предка private static final (FILTER_PUNCTUATION): копия метода в чужом
            // пакете их не видит (IllegalAccessError), подставляется тот же объект.
            Map<String, String> constants = new LinkedHashMap<>();
            for (var field : baseType.getDeclaredFields())
            {
                int modifiers = field.getModifiers();
                if (!Modifier.isPrivate(modifiers) || !Modifier.isStatic(modifiers) || !Modifier.isFinal(modifiers)
                    || field.getType().isPrimitive())
                    continue;
                field.setAccessible(true);
                Object value = field.get(null);
                if (value == null)
                    continue;
                String constantKey = name + "." + field.getName(); //$NON-NLS-1$
                System.getProperties().put(constantKey, value);
                constants.put(field.getName(), constantKey);
            }
            // createProposals предка: при пустом префиксе сбрасывает allowedAnotherRule, и все
            // правила, кроме ключевых слов (функции, поля, таблицы), выходят. Копия того же
            // метода с проверкой через callback; его private-поля и super-вызов — через мосты.
            Map<String, String> fields = new LinkedHashMap<>();
            for (var field : baseType.getDeclaredFields())
            {
                int modifiers = field.getModifiers();
                if (!Modifier.isPrivate(modifiers) || Modifier.isStatic(modifiers))
                    continue;
                String fieldKey = name + ".field." + field.getName(); //$NON-NLS-1$
                System.getProperties().put(fieldKey + ".get", baseLookup.findGetter(baseType, field.getName(), field.getType())); //$NON-NLS-1$
                if (!Modifier.isFinal(modifiers))
                    System.getProperties().put(fieldKey + ".set", baseLookup.findSetter(baseType, field.getName(), field.getType())); //$NON-NLS-1$
                fields.put(field.getName(), fieldKey);
            }
            String superKey = name + ".super.createProposals"; //$NON-NLS-1$
            System.getProperties().put(superKey, baseLookup.findSpecial(baseType.getSuperclass(), "createProposals", //$NON-NLS-1$
                MethodType.methodType(void.class, ContentAssistContext.class, ICompletionProposalAcceptor.class), baseType));
            Map<String, String> bridges = new LinkedHashMap<>();
            byte[] dcsBytes = null;
            String constructor = "()V"; //$NON-NLS-1$
            if (nativeType != baseType)
            {
                // QlDcsProposalProvider 7.0.100.v202605050943: сохраняем оба фильтра
                // ключевых слов, isDcsMode и обработку SelectFieldsCompositionData.
                for (String field : List.of("oldCharacteristicsKeywords", "notAllowedKeywords")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    String key = name + "." + field; //$NON-NLS-1$
                    System.getProperties().put(key, lookup.findGetter(nativeType, field, Set.class));
                    bridges.put(field, key);
                }
                for (String method : List.of("isDcsMode", "createProposalsForSelectFieldsCompositionData")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    MethodType signature = method.equals("isDcsMode") //$NON-NLS-1$
                        ? MethodType.methodType(boolean.class, ContentAssistContext.class)
                        : MethodType.methodType(void.class, EObject.class, ContentAssistContext.class,
                            ICompletionProposalAcceptor.class);
                    String key = name + "." + method; //$NON-NLS-1$
                    System.getProperties().put(key, lookup.findVirtual(nativeType, method, signature));
                    bridges.put(method, key);
                }
                dcsBytes = classBytes(nativeType);
                var grammar = nativeType.getDeclaredField("grammarAccess"); //$NON-NLS-1$
                constructor = org.objectweb.asm.Type.getConstructorDescriptor(nativeType.getDeclaredConstructor(grammar.getType()));
            }
            Class<?> result;
            try
            {
                result = Class.forName(name, false, nativeType.getClassLoader());
            }
            catch (ClassNotFoundException absent)
            {
                byte[] original = classBytes(baseType);
                byte[] patched = transformCompletion(original);
                if (patched == null)
                    throw new IllegalStateException("Не совпали проверки QL"); //$NON-NLS-1$
                result = lookup.defineClass(keywordSubclass(patched, name.replace('.', '/'), substituteKey,
                    dcsBytes, constructor, bridges, constants, fields, superKey));
            }
            COMPLETION_TYPES.put(nativeType, result);
            return result;
        }

        private static byte[] classBytes(Class<?> type) throws Exception
        {
            try (var stream = type.getResourceAsStream(type.getSimpleName() + ".class")) //$NON-NLS-1$
            {
                if (stream == null)
                    throw new IllegalStateException("Нет байткода " + type.getName()); //$NON-NLS-1$
                return stream.readAllBytes();
            }
        }

        /** Копируются штатные completeKeyword обоих уровней и createProposals предка; остальное наследуется у EDT. */
        private static byte[] keywordSubclass(byte[] patched, String name, String substituteKey,
            byte[] dcsBytes, String constructor, Map<String, String> bridges, Map<String, String> constants,
            Map<String, String> fields, String superKey)
        {
            ClassReader reader = new ClassReader(patched);
            String base = reader.getClassName();
            String parent = dcsBytes == null ? base : new ClassReader(dcsBytes).getClassName();
            String keywordDesc = "(Lorg/eclipse/xtext/Keyword;Lorg/eclipse/xtext/ui/editor/contentassist/ContentAssistContext;Lorg/eclipse/xtext/ui/editor/contentassist/ICompletionProposalAcceptor;)V"; //$NON-NLS-1$
            String proposalsDesc = "(Lorg/eclipse/xtext/ui/editor/contentassist/ContentAssistContext;Lorg/eclipse/xtext/ui/editor/contentassist/ICompletionProposalAcceptor;)V"; //$NON-NLS-1$
            Map<String, String> fieldDescs = new LinkedHashMap<>();
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER,
                name, null, parent, null);
            MethodVisitor ctor = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", constructor, null, null); //$NON-NLS-1$
            ctor.visitCode();
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            if (dcsBytes != null)
                ctor.visitVarInsn(Opcodes.ALOAD, 1);
            ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", constructor, false); //$NON-NLS-1$
            ctor.visitInsn(Opcodes.RETURN);
            ctor.visitMaxs(0, 0);
            ctor.visitEnd();
            for (ClassReader source : dcsBytes == null ? List.of(reader) : List.of(reader, new ClassReader(dcsBytes)))
            source.accept(new ClassVisitor(Opcodes.ASM9)
            {
                @Override
                public MethodVisitor visitMethod(int access, String method, String desc,
                    String signature, String[] exceptions)
                {
                    boolean proposals = source == reader && "createProposals".equals(method) && proposalsDesc.equals(desc); //$NON-NLS-1$
                    if (!proposals && (!"completeKeyword".equals(method) || !keywordDesc.equals(desc))) //$NON-NLS-1$
                        return null;
                    boolean baseCopy = !proposals && dcsBytes != null && source == reader;
                    return new MethodVisitor(Opcodes.ASM9, writer.visitMethod(baseCopy ? Opcodes.ACC_PRIVATE : access,
                        baseCopy ? "comfortBaseKeyword" : method, desc, signature, exceptions)) //$NON-NLS-1$
                    {
                        @Override
                        public void visitFrame(int type, int numLocal, Object[] local, int numStack, Object[] stack)
                        {
                            Object[] locals = local == null ? null : local.clone();
                            if (numLocal > 0 && (base.equals(locals[0]) || parent.equals(locals[0])))
                                locals[0] = name;
                            super.visitFrame(type, numLocal, locals, numStack, stack);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (proposals && opcode == Opcodes.RETURN)
                            {
                                // addRootLiterals(new Object[] { this, context, acceptor })
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(LITERALS_CALLBACK);
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer"); //$NON-NLS-1$
                                super.visitInsn(Opcodes.ICONST_3);
                                super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                                for (int arg = 0; arg < 3; arg++)
                                {
                                    super.visitInsn(Opcodes.DUP);
                                    super.visitInsn(Opcodes.ICONST_0 + arg);
                                    super.visitVarInsn(Opcodes.ALOAD, arg);
                                    super.visitInsn(Opcodes.AASTORE);
                                }
                                super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)V", true); //$NON-NLS-1$
                            }
                            super.visitInsn(opcode);
                        }

                        @Override
                        public void visitFieldInsn(int opcode, String owner, String field, String fieldDesc)
                        {
                            if (opcode == Opcodes.GETFIELD && parent.equals(owner) && bridges.containsKey(field))
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, name, "comfortGet" + field, "()" + fieldDesc, false); //$NON-NLS-1$ //$NON-NLS-2$
                            else if (opcode == Opcodes.GETSTATIC && base.equals(owner) && constants.containsKey(field))
                            {
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                    "()Ljava/util/Properties;", false); //$NON-NLS-1$
                                super.visitLdcInsn(constants.get(field));
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                    "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                super.visitTypeInsn(Opcodes.CHECKCAST, org.objectweb.asm.Type.getType(fieldDesc).getInternalName());
                            }
                            else if ((opcode == Opcodes.GETFIELD || opcode == Opcodes.PUTFIELD) && source == reader
                                && base.equals(owner) && fields.containsKey(field))
                            {
                                fieldDescs.put(field, fieldDesc);
                                boolean get = opcode == Opcodes.GETFIELD;
                                if (!get && !System.getProperties().containsKey(fields.get(field) + ".set")) //$NON-NLS-1$
                                    throw new IllegalStateException("Запись final-поля " + field); //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, name, (get ? "comfortBaseGet" : "comfortBaseSet") + field, //$NON-NLS-1$ //$NON-NLS-2$
                                    get ? "()" + fieldDesc : "(" + fieldDesc + ")V", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                            }
                            else
                                super.visitFieldInsn(opcode, owner, field, fieldDesc);
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String callDesc, boolean isInterface)
                        {
                            if (!baseCopy && dcsBytes != null && opcode == Opcodes.INVOKESPECIAL
                                && "completeKeyword".equals(called)) //$NON-NLS-1$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, name, "comfortBaseKeyword", callDesc, false); //$NON-NLS-1$
                            else if (source == reader && opcode == Opcodes.INVOKESPECIAL && !"<init>".equals(called)) //$NON-NLS-1$
                            {
                                // Из подкласса invokespecial предка ушёл бы в штатный createProposals.
                                if (!"createProposals".equals(called) || !proposalsDesc.equals(callDesc)) //$NON-NLS-1$
                                    throw new IllegalStateException("super-вызов " + owner + "." + called); //$NON-NLS-1$ //$NON-NLS-2$
                                super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, name, "comfortSuperCreateProposals", callDesc, false); //$NON-NLS-1$
                            }
                            else
                            {
                                boolean bridge = base.equals(owner) && "substituteKeyWord".equals(called) //$NON-NLS-1$
                                    || parent.equals(owner) && bridges.containsKey(called);
                                super.visitMethodInsn(opcode, bridge ? name : owner, called, callDesc, isInterface);
                            }
                        }
                    };
                }
            }, 0);
            emitKeywordBridge(writer, base, "substituteKeyWord", keywordDesc, substituteKey); //$NON-NLS-1$
            emitKeywordBridge(writer, base, "comfortSuperCreateProposals", proposalsDesc, superKey); //$NON-NLS-1$
            fieldDescs.forEach((field, fieldDesc) -> {
                emitKeywordBridge(writer, base, "comfortBaseGet" + field, "()" + fieldDesc, fields.get(field) + ".get"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                if (System.getProperties().containsKey(fields.get(field) + ".set")) //$NON-NLS-1$
                    emitKeywordBridge(writer, base, "comfortBaseSet" + field, "(" + fieldDesc + ")V", fields.get(field) + ".set"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            });
            if (dcsBytes != null)
            {
                for (String field : List.of("oldCharacteristicsKeywords", "notAllowedKeywords")) //$NON-NLS-1$ //$NON-NLS-2$
                    emitKeywordBridge(writer, parent, "comfortGet" + field, "()Ljava/util/Set;", bridges.get(field)); //$NON-NLS-1$ //$NON-NLS-2$
                emitKeywordBridge(writer, parent, "isDcsMode", //$NON-NLS-1$
                    "(Lorg/eclipse/xtext/ui/editor/contentassist/ContentAssistContext;)Z", bridges.get("isDcsMode")); //$NON-NLS-1$ //$NON-NLS-2$
                emitKeywordBridge(writer, parent, "createProposalsForSelectFieldsCompositionData", //$NON-NLS-1$
                    "(Lorg/eclipse/emf/ecore/EObject;" + keywordDesc.substring(keywordDesc.indexOf(';') + 1), //$NON-NLS-1$
                    bridges.get("createProposalsForSelectFieldsCompositionData")); //$NON-NLS-1$
            }
            writer.visitEnd();
            return writer.toByteArray();
        }

        private static void emitKeywordBridge(ClassWriter writer, String parent, String method, String desc, String key)
        {
            MethodVisitor bridge = writer.visitMethod(Opcodes.ACC_PRIVATE, method, desc, null, null);
            bridge.visitCode();
            bridge.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            bridge.visitLdcInsn(key);
            bridge.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            bridge.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/invoke/MethodHandle"); //$NON-NLS-1$
            bridge.visitVarInsn(Opcodes.ALOAD, 0);
            int slot = 1;
            for (org.objectweb.asm.Type arg : org.objectweb.asm.Type.getArgumentTypes(desc))
            {
                bridge.visitVarInsn(arg.getOpcode(Opcodes.ILOAD), slot);
                slot += arg.getSize();
            }
            bridge.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/invoke/MethodHandle", "invokeExact", //$NON-NLS-1$ //$NON-NLS-2$
                "(L" + parent + ";" + desc.substring(1), false); //$NON-NLS-1$ //$NON-NLS-2$
            bridge.visitInsn(org.objectweb.asm.Type.getReturnType(desc).getOpcode(Opcodes.IRETURN));
            bridge.visitMaxs(0, 0);
            bridge.visitEnd();
        }

        private static byte[] transform(byte[] original)
        {
            ClassReader reader = new ClassReader(original);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            boolean[] touched = { false };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor method = super.visitMethod(access, name, descriptor, signature, exceptions);
                    if (!"check".equals(name) || !CHECK_DESC.equals(descriptor)) //$NON-NLS-1$
                        return method;
                    return new MethodVisitor(Opcodes.ASM9, method)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            Object[] locals = { reader.getClassName(), "java/lang/Object", //$NON-NLS-1$
                                "com/e1c/g5/v8/dt/check/components/BasicCheck$ResultAcceptor", //$NON-NLS-1$
                                "com/e1c/g5/v8/dt/check/ICheckParameters", "org/eclipse/core/runtime/IProgressMonitor" }; //$NON-NLS-1$ //$NON-NLS-2$
                            visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", //$NON-NLS-1$ //$NON-NLS-2$
                                "()Ljava/util/Properties;", false); //$NON-NLS-1$
                            visitLdcInsn(CALLBACK);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                            visitInsn(Opcodes.DUP);
                            Label pop = new Label();
                            Label proceed = new Label();
                            visitTypeInsn(Opcodes.INSTANCEOF, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, pop);
                            visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Predicate"); //$NON-NLS-1$
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Predicate", "test", //$NON-NLS-1$ //$NON-NLS-2$
                                "(Ljava/lang/Object;)Z", true); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, proceed);
                            visitInsn(Opcodes.RETURN);
                            visitLabel(pop);
                            visitFrame(Opcodes.F_NEW, locals.length, locals, 1, new Object[] { "java/lang/Object" }); //$NON-NLS-1$
                            visitInsn(Opcodes.POP);
                            visitLabel(proceed);
                            visitFrame(Opcodes.F_NEW, locals.length, locals, 0, new Object[0]);
                            touched[0] = true;
                        }
                    };
                }
            }, ClassReader.EXPAND_FRAMES);
            return touched[0] ? writer.toByteArray() : null;
        }
    }

    private static final String[] QUERY_START_WORDS =
        { "ВЫБРАТЬ", "SELECT", "УНИЧТОЖИТЬ", "DROP" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

    /** Предел строк литерала при разборе — защита от несбалансированных кавычек. */
    private static final int MAX_LINES = 5000;

    private static Shell hiddenShell;
    private static final Map<IProject, QlEditor> EDITORS = new HashMap<>();

    // Кэш ключа сегмента: зовётся на каждом такте набора из нескольких мест.
    private static IDocument keyDoc;
    private static long keyStamp = IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
    private static int keyOffset = -1;
    private static int keyValue = -1;

    /** Текст литерала и смещения его символов в документе. */
    private static final class Literal
    {
        final StringBuilder text = new StringBuilder();
        int[] map = new int[64];
        /** Индекс в {@link #text} для запрошенного смещения документа; {@code -1} — не в литерале. */
        int probeIndex = -1;
        int openQuote = -1;
        /** Закрывающая кавычка; {@code -1} — литерал не закрыт. */
        int closeQuote = -1;
        /** Отступ перед {@code |} для новых строк вставки. */
        String indent = ""; //$NON-NLS-1$
        /** Сколько символов слова после {@link #probeIndex} убрано из текста скрытого редактора. */
        int removedLength;

        /** Смещение документа для индекса текста скрытого редактора (без убранного слова). */
        int docOffsetOfQuery(int index)
        {
            return docOffset(index > probeIndex ? index + removedLength : index);
        }

        void add(char c, int docOffset)
        {
            int i = text.length();
            if (i == map.length)
                map = Arrays.copyOf(map, i * 2);
            map[i] = docOffset;
            text.append(c);
        }

        /** Смещение документа для индекса текста (в том числе для конца текста). */
        int docOffset(int index)
        {
            if (index >= 0 && index < text.length())
                return map[index];
            if (closeQuote >= 0)
                return closeQuote;
            return text.length() > 0 ? map[text.length() - 1] + 1 : openQuote + 1;
        }

        boolean isQuery()
        {
            int i = 0;
            int n = text.length();
            while (i < n)
            {
                char c = text.charAt(i);
                if (Character.isWhitespace(c))
                    i++;
                else if (c == '/' && i + 1 < n && text.charAt(i + 1) == '/')
                {
                    while (i < n && text.charAt(i) != '\n')
                        i++;
                }
                else
                    break;
            }
            int start = i;
            while (i < n && Character.isLetter(text.charAt(i)))
                i++;
            // Первое слово ещё набирается — запросом литерал станет со следующим символом.
            if (i == n || i == start)
                return false;
            String word = text.substring(start, i);
            if ("ВЫБРАТЬ".equalsIgnoreCase(word)) //$NON-NLS-1$
            {
                int contentStart = i;
                while (contentStart < n && Character.isWhitespace(text.charAt(contentStart)))
                    contentStart++;
                if (contentStart == n)
                    return false;
            }
            for (String w : QUERY_START_WORDS)
            {
                if (w.equalsIgnoreCase(word))
                    return true;
            }
            return false;
        }
    }

    /**
     * Литерал BSL, внутри которого {@code offset} (одно- или многострочный, строки
     * {@code //} между строками продолжения пропускаются). {@code whole} — дочитать до
     * закрывающей кавычки, иначе разбор останавливается на {@code offset}.
     */
    private static Literal parse(IDocument doc, int offset, boolean whole)
    {
        return parse(doc, offset, whole, MAX_LINES);
    }

    /**
     * Текст литерала BSL от его начала до {@code offset} — в том виде, в каком его видит запрос
     * ({@code ""} — одна кавычка, без {@code |} и строк {@code //} между строками продолжения).
     * {@code null} — {@code offset} не внутри литерала.
     */
    static String literalTextBefore(IDocument doc, int offset)
    {
        Literal literal = parse(doc, offset, false);
        return literal != null ? literal.text.substring(0, literal.probeIndex) : null;
    }

    /** Открывающая кавычка всего BSL-литерала, а не однострочной партиции EDT. */
    static int literalOpenQuoteBefore(IDocument doc, int offset)
    {
        Literal literal = parse(doc, offset, false);
        return literal != null ? literal.openQuote : -1;
    }

    /** Тип родителя в запросе сохранённого модуля; не требует редактора и подключения ИР. */
    static String occurrenceParentType(XtextResource module, String content, int offset)
    {
        Literal parsed = parse(new org.eclipse.jface.text.Document(content), offset, true);
        if (parsed == null || !parsed.isQuery() || module.getParseResult() == null)
            return ""; //$NON-NLS-1$
        var helper = module.getResourceServiceProvider().get(EObjectAtOffsetHelper.class);
        StringLiteral literal = EcoreUtil2.getContainerOfType(BslNodeLookup.containedAt(helper, module, offset),
            StringLiteral.class);
        if (literal == null || isStringReplaceFragment(literal))
            return ""; //$NON-NLS-1$
        var schema = BslQueryResultTypes.literalSchema(literal, CancelIndicator.NullImpl);
        if (schema == null || !(schema.eResource() instanceof XtextResource resource)
            || resource.getParseResult() == null)
            return ""; //$NON-NLS-1$
        var lines = NodeModelUtils.findNodesForFeature(literal, BslPackage.Literals.STRING_LITERAL__LINES);
        if (lines.isEmpty())
            return ""; //$NON-NLS-1$
        DefaultStringLiteralTextProvider text = new DefaultStringLiteralTextProvider(literal);
        String query = text.getText();
        int queryOffset = QueryBrackets.queryOffset(text, literal, lines.get(0).getOffset(),
            offset, query.length());
        if (queryOffset < 0)
            return ""; //$NON-NLS-1$
        queryOffset = QueryBrackets.lineEndingOffset(query, queryOffset,
            resource.getParseResult().getRootNode().getText());
        String modelText = resource.getParseResult().getRootNode().getText();
        int dot = queryOffset - 1;
        while (dot >= 0 && Character.isWhitespace(modelText.charAt(dot)))
            dot--;
        if (dot < 1 || modelText.charAt(dot) != '.')
            return ""; //$NON-NLS-1$
        int receiver = dot - 1;
        while (receiver >= 0 && Character.isWhitespace(modelText.charAt(receiver)))
            receiver--;
        return receiver >= 0 ? queryParentType(resource, receiver) : ""; //$NON-NLS-1$
    }

    /** Один расчёт для колонки рефакторинга и строки «Родитель» подсказок модуля. */
    private static String queryParentType(XtextResource resource, int receiverOffset)
    {
        var resolver = resource.getResourceServiceProvider().get(EObjectAtOffsetHelper.class);
        EObject parent = resolver.resolveElementAt(resource, receiverOffset);
        if (parent == null || parent.eIsProxy())
            return ""; //$NON-NLS-1$
        // У пространства имён «Справочник» в «Справочник.Валюты» нет DbView и типа BSL.
        // Модель QL хранит его отдельным первым сегментом: показываем имя пространства.
        String namespace = null;
        if (parent instanceof SinglePartQuerySchemaTable table
            && table.eContainer() instanceof MultiPartQuerySchemaTable path && path.getParentTable() == table)
            namespace = table.getTableName();
        else if (parent instanceof SinglePartCommonExpression expression
            && expression.eContainer() instanceof MultiPartCommonExpression path
            && path.getSourceTable() == expression)
            namespace = expression.getContent();
        String namespaceRu = namespace == null ? null : MdTypeMapping.anyToRu(namespace);
        if (namespaceRu != null && MdTypeMapping.isKnownMdRootType(namespaceRu))
            return namespaceRu;
        if (parent instanceof DbViewFieldDef field)
        {
            var computer = resource.getResourceServiceProvider().get(DerivedTypeComputerForDbViewQuery.class);
            var type = computer.getFieldType(field).getFirst();
            if (type != null)
            {
                List<String> names = new ArrayList<>();
                for (TypeItem item : type.getTypes())
                {
                    String name = item.getNameRu();
                    if (name == null || name.isBlank())
                        name = item.getName();
                    if (name != null && !name.isBlank() && !names.contains(name))
                        names.add(name);
                }
                return String.join(", ", names); //$NON-NLS-1$
            }
        }
        return parent instanceof com._1c.g5.v8.dt.metadata.dbview.Table
            ? QueryFieldHover.tablePath(parent, resource).name() : ""; //$NON-NLS-1$
    }

    /**
     * {@code offset} внутри комментария {@code //} запроса в литерале BSL (строковые литералы
     * самого запроса учитываются).
     */
    static boolean isInsideQueryComment(IDocument doc, int offset)
    {
        Literal literal = parse(doc, offset, true);
        if (literal == null || literal.probeIndex < 0 || !literal.isQuery())
            return false;
        int lineStart = literal.text.lastIndexOf("\n", literal.probeIndex - 1) + 1; //$NON-NLS-1$
        boolean inString = false;
        for (int i = lineStart; i + 1 < literal.probeIndex; i++)
        {
            char c = literal.text.charAt(i);
            if (c == '"')
                inString = !inString;
            else if (!inString && c == '/' && literal.text.charAt(i + 1) == '/')
                return true;
        }
        return false;
    }

    /** Связанные операторные слова из готового дерева QL, без запуска разбора запроса. */
    static List<int[]> queryLogicalBrackets(IDocument doc, int offset, int selectionLength)
        throws org.eclipse.jface.text.BadLocationException
    {
        if (!ComfortSettings.isQueryLiteralHighlightingEnabled() || !(doc instanceof XtextDocument)
            || offset < 0 || offset > doc.getLength())
            return null;
        int start = offset;
        while (start > 0 && isIdentifierChar(doc.getChar(start - 1)))
            start--;
        int end = offset;
        while (end < doc.getLength() && isIdentifierChar(doc.getChar(end)))
            end++;
        if (!QueryBracketSupport.isKeyword(doc.get(start, end - start))
            || selectionLength > 0 && (offset != start || selectionLength != end - start))
            return null;
        int wordStart = start;
        return queryBracketRanges(doc, wordStart, false);
    }

    /** Пара символов запроса из готового дерева, в координатах модуля. */
    static IRegion queryBracketPair(IDocument doc, int offset)
    {
        if (!ComfortSettings.isQueryLiteralHighlightingEnabled() || doc == null
            || offset < 0 || offset >= doc.getLength())
            return null;
        try
        {
            char symbol = doc.getChar(offset);
            if ("()[]{}".indexOf(symbol) < 0) //$NON-NLS-1$
                return null;
            List<int[]> ranges = queryBracketRanges(doc, offset, true);
            if (ranges == null || ranges.size() != 2)
                return null;
            return new Region(ranges.get(0)[0], ranges.get(1)[0] - ranges.get(0)[0] + 1);
        }
        catch (org.eclipse.jface.text.BadLocationException error)
        {
            return null;
        }
    }

    /**
     * Пара для отрисовки в UI-потоке: только готовый кэш, документ не блокируется. Блокировку
     * чтения BSL-документа подолгу держит штатная проверка модуля, и рисовальщик скобок
     * останавливал ввод на секунды. Промах считается фоновым заданием, затем {@code onFound}.
     */
    static IRegion cachedQueryBracketPair(IDocument doc, int offset, Runnable onFound)
    {
        if (!ComfortSettings.isQueryLiteralHighlightingEnabled() || doc == null
            || offset < 0 || offset >= doc.getLength() || !(doc instanceof IDocumentExtension4 stamped))
            return null;
        try
        {
            if ("()[]{}".indexOf(doc.getChar(offset)) < 0 //$NON-NLS-1$
                || !TerminalsTokenTypeToPartitionMapper.STRING_LITERAL_PARTITION.equals(doc.getPartition(offset).getType()))
                return null;
        }
        catch (org.eclipse.jface.text.BadLocationException error)
        {
            return null;
        }
        long stamp = stamped.getModificationStamp();
        PairCache cache = PAIR_CACHE.get(doc);
        if (cache == null || cache.stamp() != stamp)
        {
            cache = new PairCache(stamp, new ConcurrentHashMap<>());
            PAIR_CACHE.put(doc, cache);
        }
        Optional<IRegion> known = cache.pairs().get(offset);
        if (known == PAIR_PENDING)
            return null;
        if (known != null)
            return known.orElse(null);
        PairCache target = cache;
        if (target.pairs().putIfAbsent(offset, PAIR_PENDING) == null)
            new PairJob(doc, stamped, target, offset, onFound).schedule();
        return null;
    }

    /** Скобка в литерале, пара ещё считается: штатный поиск нарисовал бы чужую пару до нашей. */
    static boolean isQueryBracketPending(IDocument doc, int offset)
    {
        PairCache cache = doc == null ? null : PAIR_CACHE.get(doc);
        return cache != null && doc instanceof IDocumentExtension4 stamped
            && cache.stamp() == stamped.getModificationStamp() && cache.pairs().get(offset) == PAIR_PENDING;
    }

    /** Отдельный экземпляр: {@code Optional.empty()} — общий и означает «пары нет». */
    private static final Optional<IRegion> PAIR_PENDING = Optional.of(new Region(-1, 0));
    private static final Map<IDocument, PairCache> PAIR_CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private static record PairCache(long stamp, Map<Integer, Optional<IRegion>> pairs) {}

    /** Ждать блокировку документа здесь можно: UI-поток в это время свободен. */
    private static final class PairJob extends Job
    {
        private final IDocument doc;
        private final IDocumentExtension4 stamped;
        private final PairCache cache;
        private final int offset;
        private final Runnable onFound;

        PairJob(IDocument doc, IDocumentExtension4 stamped, PairCache cache, int offset, Runnable onFound)
        {
            super("Комфорт: парная скобка запроса"); //$NON-NLS-1$
            this.doc = doc;
            this.stamped = stamped;
            this.cache = cache;
            this.offset = offset;
            this.onFound = onFound;
            setSystem(true);
            setPriority(SHORT);
        }

        @Override
        protected IStatus run(IProgressMonitor monitor)
        {
            if (stamped.getModificationStamp() != cache.stamp())
                return Status.OK_STATUS;
            IRegion pair = queryBracketPair(doc, offset);
            // Текст сменился во время расчёта — пара может относиться к старому тексту.
            if (stamped.getModificationStamp() != cache.stamp())
                return Status.OK_STATUS;
            cache.pairs().put(offset, Optional.ofNullable(pair));
            if (pair != null && onFound != null)
                onFound.run();
            return Status.OK_STATUS;
        }
    }

    private static List<int[]> queryBracketRanges(IDocument doc, int offset, boolean symbols)
    {
        if (!(doc instanceof XtextDocument xtext))
            return null;
        return xtext.tryReadOnly(resource ->
        {
            if (resource == null || resource.getParseResult() == null)
            {
                return null;
            }
            var helper = resource.getResourceServiceProvider().get(EObjectAtOffsetHelper.class);
            EObject object = BslNodeLookup.containedAt(helper, resource, offset);
            StringLiteral literal = EcoreUtil2.getContainerOfType(object, StringLiteral.class);
            return literal == null ? null : QueryBrackets.find(literal, offset, symbols);
        });
    }

    /** Группы слов из уже выполненной живой проверки запроса; новое дерево не строится. */
    private static final class QueryBrackets
    {
        static List<int[]> find(StringLiteral literal, int moduleOffset, boolean symbols)
        {
            var lines = NodeModelUtils.findNodesForFeature(literal, BslPackage.Literals.STRING_LITERAL__LINES);
            if (lines.isEmpty())
            {
                return null;
            }
            DefaultStringLiteralTextProvider text = new DefaultStringLiteralTextProvider(literal);
            String query = text.getText();
            QueryValidation validation = null;
            synchronized (ISSUES_CACHE)
            {
                for (QueryValidation candidate : ISSUES_CACHE.values())
                {
                    if (query.replace("\r\n", "\n").equals(candidate.query().replace("\r\n", "\n"))) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                    {
                        validation = candidate;
                        break;
                    }
                }
            }
            if (validation == null)
            {
                return null;
            }
            int base = lines.get(0).getOffset();
            int rawQueryOffset = queryOffset(text, literal, base, moduleOffset, query.length());
            if (rawQueryOffset < 0)
            {
                return null;
            }
            int queryOffset = lineEndingOffset(query, rawQueryOffset, validation.query());
            List<int[]> selected = null;
            if (symbols)
            {
                for (int[] pair : validation.pairs())
                {
                    if (pair[0] == queryOffset || pair[1] == queryOffset)
                    {
                        selected = List.of(new int[] { pair[0], 1 }, new int[] { pair[1], 1 });
                        break;
                    }
                }
            }
            for (List<int[]> group : symbols ? List.<List<int[]>>of() : validation.groups())
            {
                for (int[] range : group)
                {
                    if (range[0] == queryOffset)
                    {
                        selected = group;
                        break;
                    }
                }
                if (selected != null)
                    break;
            }
            if (selected == null)
                return null;
            List<int[]> result = new ArrayList<>();
            for (int[] range : selected)
            {
                var from = text.getLocation(lineEndingOffset(validation.query(), range[0], query));
                var to = text.getLocation(lineEndingOffset(validation.query(), range[0] + range[1] - 1, query));
                if (from == null || to == null || from.getFirst() != literal || to.getFirst() != literal)
                    return null;
                result.add(new int[] { base + from.getSecond(), to.getSecond() - from.getSecond() + 1 });
            }
            return result;
        }

        /** Единственное различие представлений — LF в живой проверке и CRLF у провайдера BSL. */
        private static int lineEndingOffset(String from, int offset, String to)
        {
            int remaining = from.substring(0, offset).replace("\r\n", "\n").length(); //$NON-NLS-1$ //$NON-NLS-2$
            int result = 0;
            while (remaining > 0 && result < to.length())
            {
                if (to.charAt(result++) == '\r' && result < to.length() && to.charAt(result) == '\n')
                    result++;
                remaining--;
            }
            return result;
        }

        /** Обратное штатное отображение QL → BSL монотонно, включая удвоенные кавычки. */
        private static int queryOffset(DefaultStringLiteralTextProvider text, StringLiteral literal,
            int base, int moduleOffset, int length)
        {
            int low = 0;
            int high = length - 1;
            while (low <= high)
            {
                int middle = (low + high) >>> 1;
                var location = text.getLocation(middle);
                if (location == null || location.getFirst() != literal)
                    return -1;
                int current = base + location.getSecond();
                if (current == moduleOffset)
                    return middle;
                if (current < moduleOffset)
                    low = middle + 1;
                else
                    high = middle - 1;
            }
            return -1;
        }
    }

    /** Для свёрток граница уже известна из узла BSL, ограничение в 5000 строк не нужно. */
    private static Literal parse(IDocument doc, int offset, boolean whole, int maxLines)
    {
        try
        {
            if (doc == null || offset < 0 || offset > doc.getLength())
                return null;
            int caretLine = doc.getLineOfOffset(offset);
            int openLine = caretLine;
            if (lineText(doc, caretLine).stripLeading().startsWith("|")) //$NON-NLS-1$
            {
                openLine = -1;
                for (int ln = caretLine - 1; ln >= 0 && caretLine - ln <= maxLines; ln--)
                {
                    String s = lineText(doc, ln).stripLeading();
                    if (s.startsWith("|") || s.startsWith("//")) //$NON-NLS-1$ //$NON-NLS-2$
                        continue;
                    openLine = ln;
                    break;
                }
                if (openLine < 0)
                    return null;
            }
            IRegion openInfo = doc.getLineInformation(openLine);
            String openText = doc.get(openInfo.getOffset(), openInfo.getLength());
            int limit = openLine == caretLine ? offset - openInfo.getOffset() : openText.length();
            int quote = openQuoteBefore(openText, limit);
            if (quote < 0)
                return null;
            Literal lit = new Literal();
            lit.openQuote = openInfo.getOffset() + quote;
            lit.indent = leadingWhitespace(openText) + "\t"; //$NON-NLS-1$
            int close = scanLine(lit, openText, quote + 1, openInfo.getOffset(), offset);
            if (close >= 0)
                lit.closeQuote = openInfo.getOffset() + close;
            int prevEnd = openInfo.getOffset() + openInfo.getLength();
            boolean indentFromContinuation = false;
            for (int ln = openLine + 1; close < 0 && ln < doc.getNumberOfLines()
                && ln - openLine <= maxLines; ln++)
            {
                if (!whole && lit.probeIndex >= 0)
                    break;
                IRegion li = doc.getLineInformation(ln);
                String t = doc.get(li.getOffset(), li.getLength());
                String stripped = t.stripLeading();
                if (stripped.startsWith("//")) //$NON-NLS-1$
                    continue;
                if (!stripped.startsWith("|")) //$NON-NLS-1$
                    break;
                int bar = t.length() - stripped.length();
                if (!indentFromContinuation || ln == caretLine)
                {
                    lit.indent = t.substring(0, bar);
                    indentFromContinuation = true;
                }
                lit.add('\n', prevEnd);
                close = scanLine(lit, t, bar + 1, li.getOffset(), offset);
                if (close >= 0)
                    lit.closeQuote = li.getOffset() + close;
                prevEnd = li.getOffset() + li.getLength();
            }
            return lit.probeIndex >= 0 ? lit : null;
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return null;
        }
    }

    /**
     * Текст строки литерала от {@code from} до закрывающей кавычки ({@code ""} — одна
     * кавычка текста). Отмечает {@link Literal#probeIndex} на {@code probeOffset}.
     *
     * @return индекс закрывающей кавычки в строке или {@code -1}
     */
    private static int scanLine(Literal lit, String line, int from, int lineOffset, int probeOffset)
    {
        for (int i = from; i < line.length(); i++)
        {
            if (lineOffset + i == probeOffset)
                lit.probeIndex = lit.text.length();
            char c = line.charAt(i);
            if (c == '"')
            {
                if (i + 1 < line.length() && line.charAt(i + 1) == '"')
                {
                    lit.add('"', lineOffset + i);
                    i++;
                    continue;
                }
                return i;
            }
            lit.add(c, lineOffset + i);
        }
        if (lineOffset + line.length() == probeOffset)
            lit.probeIndex = lit.text.length();
        return -1;
    }

    /** Открывающая кавычка строки, не закрытая до {@code limit}; {@code -1} — вне строки. */
    private static int openQuoteBefore(String line, int limit)
    {
        boolean inString = false;
        int start = -1;
        int end = Math.min(limit, line.length());
        for (int i = 0; i < end; i++)
        {
            char c = line.charAt(i);
            if (!inString && c == '/' && i + 1 < line.length() && line.charAt(i + 1) == '/')
                break;
            if (c != '"')
                continue;
            if (!inString)
            {
                inString = true;
                start = i;
            }
            else if (i + 1 < end && line.charAt(i + 1) == '"')
                i++;
            else
                inString = false;
        }
        return inString ? start : -1;
    }

    private static String lineText(IDocument doc, int line) throws org.eclipse.jface.text.BadLocationException
    {
        IRegion info = doc.getLineInformation(line);
        return doc.get(info.getOffset(), info.getLength());
    }

    private static String leadingWhitespace(String line)
    {
        int i = 0;
        while (i < line.length() && Character.isWhitespace(line.charAt(i)))
            i++;
        return line.substring(0, i);
    }

    /**
     * Граница сегмента в литерале-запросе: символ перед началом текущего слова (как
     * кавычка или точка у литерала-аргумента); {@code -1} — не литерал с запросом.
     */
    static int segmentKeyAt(IDocument doc, int caret)
    {
        if (doc == null || caret < 0)
            return -1;
        long stamp = doc instanceof IDocumentExtension4 ext4
            ? ext4.getModificationStamp() : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
        if (doc == keyDoc && caret == keyOffset && stamp == keyStamp
            && stamp != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
            return keyValue;
        int key = -1;
        Literal lit = parse(doc, caret, false);
        if (lit != null && lit.isQuery())
        {
            int k = lit.probeIndex;
            while (k > 0 && isIdentifierChar(lit.text.charAt(k - 1)))
                k--;
            // Слово не переносится через строку: в документе оно стоит подряд до каретки.
            key = caret - (lit.probeIndex - k) - 1;
        }
        keyDoc = doc;
        keyStamp = stamp;
        keyOffset = caret;
        keyValue = key;
        return key;
    }

    private static boolean isIdentifierChar(char c)
    {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /**
     * Полный список сегмента ({@code key} — его граница): зонд на начале слова, пустой
     * префикс. Только UI — {@link QlEditor} живёт на виджетах.
     */
    static ICompletionProposal[] compute(ITextViewer viewer, int key)
    {
        if (Display.getCurrent() == null)
            return SmartContentAssistProcessor.EMPTY;
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        Literal lit = parse(doc, key + 1, true);
        if (lit == null || !lit.isQuery())
            return SmartContentAssistProcessor.EMPTY;
        IProject project = resolveProject(viewer);
        if (project == null)
            return SmartContentAssistProcessor.EMPTY;
        // Набранное в сегменте до каретки в текст запроса не кладём: процессор языка запросов
        // сужает список по слову под зондом даже на его начале (лог 18.10.2026: в корне
        // «К» давало 2 варианта). Список сегмента — полный, сужает его наш фильтр. Слово
        // после каретки — уже написанный текст: без него запрос ломается (перед
        // «СрезПоследних(…)» — 0 вариантов).
        int caret = SmartContentAssistProcessor.resolveWidgetCaret(viewer);
        int typed = Math.max(0, caret - (key + 1));
        int wordEnd = lit.probeIndex;
        while (wordEnd < lit.text.length() && wordEnd - lit.probeIndex < typed
            && isIdentifierChar(lit.text.charAt(wordEnd)))
            wordEnd++;
        lit.removedLength = wordEnd - lit.probeIndex;
        String query = lit.text.substring(0, lit.probeIndex) + lit.text.substring(wordEnd);
        try
        {
            QlEditor editor = hiddenEditor(project);
            EmbeddedEditor embedded = editor.getEmbeddedQlEditor();
            XtextSourceViewer qlViewer = embedded.getViewer();
            BslTempTableSessions.Session tempTables = tempTables(doc, lit);
            prepareHidden(editor, query, tempTables);
            // Контекст автодополнения Xtext берёт выделение у viewer.
            qlViewer.setSelectedRange(lit.probeIndex, 0);
            ContentAssistant assistant = ContentAssistPatcher.getContentAssistant(qlViewer);
            IContentAssistProcessor processor = assistant != null
                ? assistant.getContentAssistProcessor(IDocument.DEFAULT_CONTENT_TYPE) : null;
            while (processor instanceof SmartContentAssistProcessor smart)
                processor = smart.getDelegate();
            QueryLiteralWeaving.installCompletionProvider(processor);
            NativeCompletionScope scope = new NativeCompletionScope();
            scope.rootLevel = lit.probeIndex == 0 || query.charAt(lit.probeIndex - 1) != '.';
            NativeCompletionScope previousScope = NATIVE_COMPLETION_SCOPE.get();
            ICompletionProposal[] raw;
            try
            {
                NATIVE_COMPLETION_SCOPE.set(scope);
                raw = processor != null ? processor.computeCompletionProposals(qlViewer, lit.probeIndex) : null;
            }
            finally
            {
                if (previousScope == null)
                    NATIVE_COMPLETION_SCOPE.remove();
                else
                    NATIVE_COMPLETION_SCOPE.set(previousScope);
            }
            String lineBreak = TextUtilities.getDefaultLineDelimiter(doc) + lit.indent + "|"; //$NON-NLS-1$
            List<ICompletionProposal> result = new ArrayList<>(raw != null ? raw.length : 0);
            BslXtextEditor sourceEditor = SmartContentAssistProcessor.resolveEditorForLiteralAudit(viewer);
            QueryFieldHover fieldHover = new QueryFieldHover(embedded.getDocument(), sourceEditor);
            QueryExpectedType expectedType = new QueryExpectedType(embedded.getDocument(), query,
                lit.probeIndex, sourceEditor);
            // Шаблоны (не ConfigurableCompletionProposal) в литерал не перенести. Повторы — от
            // литеральных функций: в ВЫБРАТЬ их добавляет и EDT, и addRootLiterals.
            Set<String> seen = new java.util.HashSet<>();
            for (int i = 0; raw != null && i < raw.length; i++)
            {
                if (!(raw[i] instanceof ConfigurableCompletionProposal cp))
                    continue;
                // После точки выбирается поле. Конструкции СКД и псевдонимы выражений
                // в этой позиции оставили бы обращение к полю без имени.
                String replacement = cp.getReplacementString().stripLeading();
                if (!scope.rootLevel && (replacement.startsWith("{") //$NON-NLS-1$
                    || replacement.startsWith("КАК ") || replacement.startsWith("AS "))) //$NON-NLS-1$ //$NON-NLS-2$
                    continue;
                if (seen.add(cp.getDisplayString() + '\u0000' + cp.getReplacementString()))
                {
                    result.add(new QueryLiteralProposal(cp, lit, lineBreak, sourceEditor, project, query,
                        fieldHover.getHoverControlCreator(), expectedType, tempTables));
                }
            }
            // ИР: после родителя в QL — все свойства по алфавиту, каждое с псевдонимом.
            String parent = expectedType.parent();
            List<String> allProperties = new ArrayList<>();
            if (!parent.isEmpty() && result.size() > 1 && result.size() < 100)
            {
                for (ICompletionProposal proposal : result)
                {
                    QueryLiteralProposal field = (QueryLiteralProposal)proposal;
                    String name = field.replacement;
                    if (!name.isEmpty() && name.chars().allMatch(c -> isIdentifierChar((char)c))
                        && !allProperties.contains(name))
                        allProperties.add(name);
                }
                allProperties.sort(String.CASE_INSENSITIVE_ORDER);
                if (!allProperties.isEmpty())
                {
                    List<String> lines = new ArrayList<>();
                    for (String name : allProperties)
                        lines.add(parent + "." + name + " КАК " + name + ","); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    String replacement = String.join("\n", lines); //$NON-NLS-1$
                    ConfigurableCompletionProposal generator = new ConfigurableCompletionProposal(replacement,
                        lit.probeIndex - parent.length() - 1, parent.length() + 1, replacement.length(), null,
                        new StyledString("<СписокВсехСвойств>"), null, null); //$NON-NLS-1$
                    result.add(new QueryLiteralProposal(generator, lit, lineBreak, sourceEditor, project, query,
                        fieldHover.getHoverControlCreator(), expectedType, tempTables));
                }
            }
            ICompletionProposal[] proposals = result.toArray(SmartContentAssistProcessor.EMPTY);
            expectedType.start(viewer, doc, key, proposals);
            return proposals;
        }
        catch (Exception | LinkageError e)
        {
            // Сбой языка запросов — список литерала пуст, набор не страдает.
            return SmartContentAssistProcessor.EMPTY;
        }
    }

    private static IProject resolveProject(ITextViewer viewer)
    {
        return resolveProject(SmartContentAssistProcessor.resolveEditorForLiteralAudit(viewer));
    }

    private static IProject resolveProject(BslXtextEditor editor)
    {
        IDtProject dtProject = Global.getDtProjectFromBslEditor(editor);
        IProject project = dtProject != null ? dtProject.getWorkspaceProject() : null;
        return project != null && project.isOpen() ? project : null;
    }

    /**
     * Текст в скрытый редактор и колонки внешних временных таблиц и таблиц-параметров литерала (issue 889):
     * их модель запроса заполняется заново после каждого разбора текста. Только UI.
     */
    private static void prepareHidden(QlEditor editor, String query, BslTempTableSessions.Session session)
    {
        prepareHidden(editor, query, session, false);
    }

    private static void prepareHidden(QlEditor editor, String query, BslTempTableSessions.Session session,
        boolean forValidation)
    {
        EmbeddedEditor embedded = editor.getEmbeddedQlEditor();
        if (!query.equals(embedded.getDocument().get()))
            editor.setFullText(query);
        embedded.getDocument().readOnly(resource ->
        {
            if (forValidation)
                BslTempTableSessions.enrichForValidation(resource, session);
            else
                BslTempTableSessions.enrich(resource, session);
            return null;
        });
    }

    /** Готовый сеанс менеджера временных таблиц литерала; модель модуля не читается. */
    private static BslTempTableSessions.Session tempTables(IDocument doc, Literal lit)
    {
        return BslTempTableSessions.sessionAt(doc, lit.openQuote);
    }

    /**
     * Сеанс менеджера временных таблиц литерала под смещением модуля для команды пользователя (конструктор,
     * редактор запроса): если метод ещё не считался — считается сейчас. UI.
     */
    static BslTempTableSessions.Session tempTablesForCommand(IDocument doc, int offset)
    {
        Literal lit = parse(doc, offset, false);
        return lit == null ? BslTempTableSessions.EMPTY : BslTempTableSessions.sessionForCommand(doc, lit.openQuote);
    }

    /**
     * Колонки внешних временных таблиц и таблиц-параметров в документе окна запроса — сразу и после каждого
     * разбора его текста, пока окно открыто.
     */
    static void attachTempTables(Shell shell, IDocument queryDocument, BslTempTableSessions.Session tempTables)
    {
        if (tempTables == null || tempTables.isEmpty() || !(queryDocument instanceof XtextDocument xtext))
            return;
        org.eclipse.xtext.ui.editor.model.IXtextModelListener listener =
            resource -> BslTempTableSessions.enrich(resource, tempTables);
        xtext.addModelListener(listener);
        xtext.readOnly(resource ->
        {
            BslTempTableSessions.enrich(resource, tempTables);
            return null;
        });
        shell.addListener(SWT.Dispose, event -> xtext.removeModelListener(listener));
    }

    /** Сеанс менеджера временных таблиц изменился — живые маркеры литералов документа перепроверяются. UI. */
    static void tempTablesChanged(IDocument document)
    {
        for (MarkerSession session : new ArrayList<>(MARKER_SESSIONS.values()))
        {
            if (session.document != document)
                continue;
            session.schedule(0);
            // Список литерала мог открыться раньше публикации сеанса — пересчитать его с колонками
            if (session.viewer instanceof org.eclipse.jface.text.source.SourceViewer sourceViewer)
            {
                ContentAssistSessionReloader reloader = ContentAssistSessionReloader.forViewer(sourceViewer);
                if (reloader != null && ContentAssistPopupSync.isPopupVisible(reloader.getAssistant())
                    && segmentKeyAt(document, SmartContentAssistProcessor.resolveWidgetCaret(sourceViewer)) >= 0)
                {
                    reloader.getProcessor().invalidateLiteralArgList(document);
                    ContentAssistPopupSync.invalidateSyncSnapshot();
                    ContentAssistPopupSync.recomputePopupList(reloader.getAssistant(), sourceViewer,
                        reloader.getProcessor());
                }
            }
        }
    }

    /** Скрытый редактор запроса проекта: окно никогда не открывается. */
    private static QlEditor hiddenEditor(IProject project)
    {
        QlEditor editor = EDITORS.get(project);
        if (editor != null && editor.getParent() != null && !editor.getParent().isDisposed())
            return editor;
        if (hiddenShell == null || hiddenShell.isDisposed())
        {
            hiddenShell = new Shell(Display.getCurrent(), SWT.NONE);
            hiddenShell.setLayout(new GridLayout());
            EDITORS.clear();
        }
        Composite host = new Composite(hiddenShell, SWT.NONE);
        host.setLayout(new GridLayout());
        editor = new QlEditor(project, host, ExpressionEditingType.NONE, false, false);
        EDITORS.put(project, editor);
        return editor;
    }

    /** Тип слева от сравнения QL; читается из существующего документа только вне UI. */
    private static final class QueryExpectedType
    {
        private final XtextDocument document;
        private final String prefix;
        private final int offset;
        private final BslXtextEditor editor;
        private volatile String line;
        private volatile List<String> expectedNames = List.of();
        private volatile String parentNames = ""; //$NON-NLS-1$
        private volatile String receiverText = ""; //$NON-NLS-1$
        private volatile BslExpectedTypePremiums.Premiums premiums =
            new BslExpectedTypePremiums.Premiums(Map.of(), Set.of());
        private int sourceKey = -1;
        private String sourcePrefix = ""; //$NON-NLS-1$

        QueryExpectedType(XtextDocument document, String query, int offset, BslXtextEditor editor)
        {
            this.document = document;
            this.offset = Math.max(0, Math.min(offset, query.length()));
            this.prefix = query.substring(0, this.offset);
            this.editor = editor;
        }

        /** Родитель места до последней точки ({@code Т.Поле.} → {@code Т.Поле}); без точки — пусто. */
        String parent()
        {
            if (!prefix.endsWith(".")) //$NON-NLS-1$
                return ""; //$NON-NLS-1$
            int parentStart = prefix.length() - 1;
            while (parentStart > 0 && (isIdentifierChar(prefix.charAt(parentStart - 1))
                || prefix.charAt(parentStart - 1) == '.'))
                parentStart--;
            return prefix.substring(parentStart, prefix.length() - 1);
        }

        void start(ITextViewer viewer, IDocument source, int key, ICompletionProposal[] proposals) throws Exception
        {
            sourceKey = key;
            sourcePrefix = source.get(0, key + 1);
            QUERY_TYPES.put(source, this);
            Job job = new Job("Комфорт: типы и премии запроса") //$NON-NLS-1$
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    try
                    {
                        decorate(null);
                        resolveDefinedTypeSuffixes(proposals);
                        if (QUERY_TYPES.get(source) != QueryExpectedType.this)
                            return Status.OK_STATUS;
                        premiums = BslExpectedTypePremiums.queryPremiums(source, key + 1, expectedNames,
                            receiverText, parent(), parentNames, resolveProject(editor), proposals);
                        ContentAssistSessionReloader.requestGatedShow(viewer, "queryPremiums", () -> { //$NON-NLS-1$
                            if (viewer.getDocument() != source || queryTypesAt(source,
                                SmartContentAssistProcessor.resolveWidgetCaret(viewer)) != QueryExpectedType.this)
                                return;
                            if (viewer instanceof org.eclipse.jface.text.source.SourceViewer sourceViewer)
                            {
                                ContentAssistSessionReloader reloader = ContentAssistSessionReloader.forViewer(sourceViewer);
                                if (reloader != null && ContentAssistPopupSync.isPopupVisible(reloader.getAssistant()))
                                {
                                    ContentAssistPopupSync.invalidateSyncSnapshot();
                                    ContentAssistPopupSync.recomputePopupList(reloader.getAssistant(), sourceViewer,
                                        reloader.getProcessor());
                                    ContentAssistPopupSync.refreshAdditionalInfo(reloader.getAssistant());
                                }
                                ContentAssistPopupUi.updateContextTypeLabel(sourceViewer);
                            }
                            ContentAssistSessionReloader.onContextPremiumsReady(source);
                        });
                        return Status.OK_STATUS;
                    }
                    catch (Exception | LinkageError error)
                    {
                        // без типов и премий список остаётся штатным
                        return Status.OK_STATUS;
                    }
                }
            };
            job.setSystem(true);
            job.setPriority(Job.INTERACTIVE);
            job.schedule();
        }

        /**
         * Суффиксы определяемых типов из строк списка — в {@link #DEFINED_TYPE_SUFFIXES}. Строку
         * EDT строит без модели, поэтому разрешаем имена здесь, вне UI; список перерисует
         * последующий пересчёт по готовности премий.
         */
        private void resolveDefinedTypeSuffixes(ICompletionProposal[] proposals)
        {
            IDocument document = editor == null ? null : editor.getDocument();
            if (!(document instanceof IXtextDocument bsl))
                return;
            Set<String> names = new HashSet<>();
            String projectName = null;
            for (ICompletionProposal proposal : proposals)
            {
                if (!(proposal instanceof QueryLiteralProposal query) || query.project == null
                    || query.ql.getDisplayString() == null)
                    continue;
                projectName = query.project.getName();
                Matcher name = DefinedTypeLinks.NAME.matcher(query.ql.getDisplayString());
                while (name.find())
                    if (!DEFINED_TYPE_SUFFIXES.containsKey(suffixKey(projectName, name.group())))
                        names.add(name.group());
            }
            if (names.isEmpty())
                return;
            Map<String, DefinedTypeLinks.Link> links = ContentAssistSessionReloader.readOnlyPeekAst(bsl,
                resource -> DefinedTypeLinks.resolve(names, resource));
            if (links == null)
                return;
            for (var link : links.entrySet())
                DEFINED_TYPE_SUFFIXES.put(suffixKey(projectName, link.getKey()), link.getValue().suffix());
        }

        private List<String> typeNames(Iterable<TypeItem> items, List<String> links)
        {
            List<String> names = new ArrayList<>();
            for (TypeItem item : items)
            {
                String name = item.getNameRu();
                if (name == null || name.isBlank())
                    name = item.getName();
                if (name != null && !name.isBlank() && !names.contains(name))
                {
                    names.add(name);
                    if (links != null)
                        links.add(MetadataTypeMenu.link(item, name, editor));
                }
            }
            return List.copyOf(names);
        }

        Object decorate(Object info)
        {
            boolean browserInput = info != null && IrBslHoverHtml.isBslBrowserInput(info);
            String html = browserInput ? IrBslHoverHtml.readDisplayHtml(info)
                : info instanceof XtextBrowserInformationControlInput input ? input.getHtml()
                : info instanceof String text ? text : null;
            if (html != null && html.contains("comfort-receiver-type")) //$NON-NLS-1$
                return info;
            String expected = line;
            if (expected == null && Display.getCurrent() == null)
            {
                try
                {
                    expected = document.tryReadOnly(resource -> {
                        if (resource == null || resource.getParseResult() == null)
                            return null;
                        var root = resource.getParseResult().getRootNode();
                        if (!root.getText().startsWith(prefix))
                            return null;
                        // Точка относится к обращению к полям. Разрешаем имя перед ней
                        // тем же QL-сервисом, которым строится подсказка поля запроса.
                        if (offset > 1 && prefix.endsWith(".")) //$NON-NLS-1$
                        {
                            parentNames = queryParentType(resource, offset - 2);
                        }
                        var leaf = BslNodeLookup.leafAt(root,
                            Math.min(offset, Math.max(0, root.getLength() - 1)));
                        LogicalCompareOperatorExpression comparison = null;
                        for (org.eclipse.xtext.nodemodel.INode node = leaf; node != null; node = node.getParent())
                        {
                            if (node.getSemanticElement() instanceof LogicalCompareOperatorExpression candidate)
                            {
                                var left = candidate.getLeft() != null
                                    ? NodeModelUtils.findActualNodeFor(candidate.getLeft()) : null;
                                if (left != null && left.getEndOffset() <= offset)
                                {
                                    comparison = candidate;
                                    break;
                                }
                            }
                        }
                        if (comparison == null)
                            return null;
                        IExpressionTypeChecker checker = resource.getResourceServiceProvider().get(IExpressionTypeChecker.class);
                        receiverText = NodeModelUtils.getTokenText(NodeModelUtils.findActualNodeFor(comparison.getLeft()));
                        var checked = checker != null ? checker.checkType(comparison.getLeft()) : null;
                        var types = checked != null ? checked.expressionTypeResult : null;
                        List<String> links = new ArrayList<>();
                        List<String> names = types != null ? typeNames(types.getTypes(), links) : List.of();
                        expectedNames = names;
                        if (links.isEmpty())
                            return null;
                        return "<div class=\"comfort-receiver-type\"><b>Приемник</b>: &lt;" //$NON-NLS-1$
                            + String.join(", ", links) + "&gt;</div>"; //$NON-NLS-1$ //$NON-NLS-2$
                    });
                    line = expected;
                }
                catch (Exception | LinkageError error)
                {
                    // без строки «Приемник»
                }
            }
            if (expected == null)
                return info;
            if (info == null)
                return IrBslHoverHtml.mergeHtml("", expected); //$NON-NLS-1$
            if (html == null)
                return info;
            String decorated = BslExpectedTypePremiums.prependReceiverType(html, expected);
            if (!browserInput && info instanceof XtextBrowserInformationControlInput input)
            {
                // Для QL возвращаем объект того же API: сохраняются объект модели,
                // имя и ширина значка. BSL-оформитель хранит HTML только для своего подкласса.
                return new XtextBrowserInformationControlInput(null, input.getElement(), decorated, new LabelProvider())
                {
                    @Override
                    public String getInputName()
                    {
                        return input.getInputName();
                    }

                    @Override
                    public int getLeadingImageWidth()
                    {
                        return input.getLeadingImageWidth();
                    }
                };
            }
            return browserInput ? IrBslHoverHtml.withHtml(info, decorated) : decorated;
        }
    }

    /** Предложение языка запросов, перенесённое в литерал BSL. */
    private static final class QueryLiteralProposal implements ICompletionProposal,
        ICompletionProposalExtension2, ICompletionProposalExtension3,
        ICompletionProposalExtension5, ICompletionProposalExtension6
    {
        private final ConfigurableCompletionProposal ql;
        private final int start;
        private final int end;
        private final String replacement;
        private final String insert;
        private final int cursor;
        private final IProject project;
        private final BslXtextEditor sourceEditor;
        private final String sourceQuery;
        private final int queryStart;
        private final int queryEnd;
        private final int proposalOffset;
        private final IInformationControlCreator creator;
        private final QueryExpectedType expectedType;
        private final BslTempTableSessions.Session tempTables;
        private volatile QueryHover sideHint;
        private Point selection;

        QueryLiteralProposal(ConfigurableCompletionProposal ql, Literal lit, String lineBreak,
            BslXtextEditor sourceEditor, IProject project, String query, IInformationControlCreator creator,
            QueryExpectedType expectedType, BslTempTableSessions.Session tempTables)
        {
            this.ql = ql;
            this.project = project;
            this.sourceEditor = sourceEditor;
            this.creator = creator;
            this.expectedType = expectedType;
            this.tempTables = tempTables;
            int offset = ql.getReplacementOffset();
            this.start = lit.docOffsetOfQuery(offset);
            this.end = Math.max(start, lit.docOffsetOfQuery(offset + ql.getReplacementLength()));
            this.replacement = ql.getReplacementString() != null ? ql.getReplacementString() : ""; //$NON-NLS-1$
            this.insert = escape(replacement, lineBreak);
            int cursorPosition = Math.max(0, Math.min(ql.getCursorPosition(), replacement.length()));
            this.cursor = escape(replacement.substring(0, cursorPosition), lineBreak).length();
            // Поле или таблица: описываем результат этой конкретной подстановки.
            // У предложений QL EDT не заполняет additionalProposalInfo объектом.
            boolean name = !replacement.isEmpty() && replacement.chars()
                .allMatch(c -> isIdentifierChar((char)c) || c == '.');
            int to = offset + ql.getReplacementLength();
            // Список запрошен на начале сегмента: штатная длина замены может
            // быть нулевой, хотя справа осталось уже написанное имя. Для описания
            // выбранного варианта заменяем это имя целиком, иначе получится
            // «ПользовательГруппаПользователей» и поле не разрешится.
            if (name && to >= 0 && to <= query.length())
                while (to < query.length() && isIdentifierChar(query.charAt(to)))
                    to++;
            sourceQuery = name && offset >= 0 && to >= offset && to <= query.length() ? query : null;
            queryStart = offset;
            queryEnd = to;
            proposalOffset = offset + replacement.length() - 1;
        }

        private static String escape(String text, String lineBreak)
        {
            String normalized = text.replace("\r\n", "\n").replace('\r', '\n'); //$NON-NLS-1$ //$NON-NLS-2$
            StringBuilder sb = new StringBuilder(normalized.length() + 8);
            for (int i = 0; i < normalized.length(); i++)
            {
                char c = normalized.charAt(i);
                if (c == '"')
                    sb.append("\"\""); //$NON-NLS-1$
                else if (c == '\n')
                    sb.append(lineBreak);
                else
                    sb.append(c);
            }
            return sb.toString();
        }

        private void applyTo(IDocument document, int offset)
        {
            if (document == null)
                return;
            try
            {
                // Набранное после расчёта списка тоже заменяется: список посчитан от начала слова.
                int to = Math.min(document.getLength(), Math.max(end, offset));
                document.replace(start, Math.max(0, to - start), insert);
                selection = new Point(start + cursor, 0);
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                // Литерал изменился после расчёта списка — вставку пропускаем.
            }
        }

        @Override
        public void apply(IDocument document)
        {
            applyTo(document, end);
        }

        @Override
        public void apply(ITextViewer viewer, char trigger, int stateMask, int offset)
        {
            applyTo(viewer != null ? viewer.getDocument() : null, offset);
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return selection;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            Object info = getAdditionalProposalInfo(null);
            return info instanceof XtextBrowserInformationControlInput input ? input.getHtml()
                : info == null ? null : info.toString();
        }

        @Override
        public Object getAdditionalProposalInfo(IProgressMonitor monitor)
        {
            if (monitor != null && monitor.isCanceled())
                return null;
            if (sourceQuery != null)
            {
                QueryHover description = sideHint;
                if (description == null)
                {
                    String query = sourceQuery.substring(0, queryStart) + replacement + sourceQuery.substring(queryEnd);
                    description = queryDescription(sourceEditor, () -> project, query, proposalOffset, tempTables);
                    sideHint = description;
                }
                return expectedType.decorate(description.info());
            }
            return expectedType.decorate(ql.getAdditionalProposalInfo(monitor == null
                ? new org.eclipse.core.runtime.NullProgressMonitor() : monitor));
        }

        @Override
        public String getDisplayString()
        {
            String display = ql.getDisplayString();
            if (display == null || project == null)
                return display;
            StringBuilder result = new StringBuilder(display);
            Matcher name = DefinedTypeLinks.NAME.matcher(display);
            int shift = 0;
            while (name.find())
            {
                String suffix = DEFINED_TYPE_SUFFIXES.get(suffixKey(project.getName(), name.group()));
                if (suffix == null || suffix.isEmpty())
                    continue;
                result.insert(name.end() + shift, suffix);
                shift += suffix.length();
            }
            return result.toString();
        }

        /** Суффикс определяемого типа — серым, как декорация в навигаторе. */
        @Override
        public StyledString getStyledDisplayString()
        {
            StyledString styled = ql.getStyledDisplayString();
            if (styled == null || project == null)
                return styled;
            String text = styled.getString();
            Matcher name = DefinedTypeLinks.NAME.matcher(text);
            List<Integer> inserts = new ArrayList<>();
            List<String> suffixes = new ArrayList<>();
            while (name.find())
            {
                String suffix = DEFINED_TYPE_SUFFIXES.get(suffixKey(project.getName(), name.group()));
                if (suffix != null && !suffix.isEmpty())
                {
                    inserts.add(name.end());
                    suffixes.add(suffix);
                }
            }
            if (inserts.isEmpty())
                return styled;
            StringBuilder plain = new StringBuilder(text);
            for (int i = inserts.size() - 1; i >= 0; i--)
                plain.insert(inserts.get(i), suffixes.get(i));
            StyledString result = new StyledString(plain.toString());
            for (StyleRange range : styled.getStyleRanges())
            {
                int start = range.start;
                int end = range.start + range.length;
                for (int i = 0; i < inserts.size(); i++)
                {
                    int at = inserts.get(i);
                    int length = suffixes.get(i).length();
                    if (range.start >= at)
                        start += length;
                    if (range.start + range.length > at)
                        end += length;
                }
                result.setStyle(start, end - start, copyStyler(range));
            }
            int shift = 0;
            for (int i = 0; i < inserts.size(); i++)
            {
                result.setStyle(inserts.get(i) + shift, suffixes.get(i).length(), StyledString.DECORATIONS_STYLER);
                shift += suffixes.get(i).length();
            }
            return result;
        }

        private static StyledString.Styler copyStyler(TextStyle source)
        {
            return new StyledString.Styler()
            {
                @Override
                public void applyStyles(TextStyle target)
                {
                    target.font = source.font;
                    target.foreground = source.foreground;
                    target.background = source.background;
                    target.underline = source.underline;
                    target.underlineStyle = source.underlineStyle;
                    target.underlineColor = source.underlineColor;
                    target.strikeout = source.strikeout;
                    target.strikeoutColor = source.strikeoutColor;
                    target.borderStyle = source.borderStyle;
                    target.borderColor = source.borderColor;
                    target.rise = source.rise;
                }
            };
        }

        @Override
        public Image getImage()
        {
            if (BslAddedWordProposal.isCodeGenerator(ql.getDisplayString()))
                return BslAddedWordProposal.codeGeneratorImage();
            return ql.getImage();
        }

        @Override
        public IContextInformation getContextInformation()
        {
            return null;
        }

        @Override
        public void selected(ITextViewer viewer, boolean smartToggle)
        {
        }

        @Override
        public void unselected(ITextViewer viewer)
        {
        }

        @Override
        public boolean validate(IDocument document, int offset, DocumentEvent event)
        {
            if (document == null || offset < start)
                return false;
            try
            {
                String typed = document.get(start, offset - start);
                return replacement.regionMatches(true, 0, typed, 0, typed.length());
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return false;
            }
        }

        @Override
        public IInformationControlCreator getInformationControlCreator()
        {
            return creator;
        }

        @Override
        public CharSequence getPrefixCompletionText(IDocument document, int completionOffset)
        {
            return null;
        }

        @Override
        public int getPrefixCompletionStart(IDocument document, int completionOffset)
        {
            return start;
        }
    }

    /** Область слова в запросе, а не всего строкового литерала BSL. */
    static IRegion queryHoverRegion(ITextViewer viewer, int offset)
    {
        Literal lit = viewer == null ? null : parse(viewer.getDocument(), offset, true);
        if (lit == null || !lit.isQuery())
            return null;
        int start = lit.probeIndex;
        int end = start;
        if (start >= lit.text.length() || !isIdentifierChar(lit.text.charAt(start)))
            return new Region(offset, 0);
        while (start > 0 && isIdentifierChar(lit.text.charAt(start - 1)))
            start--;
        while (end < lit.text.length() && isIdentifierChar(lit.text.charAt(end)))
            end++;
        return new Region(lit.docOffset(start), lit.docOffset(end) - lit.docOffset(start));
    }

    /** Контрол должен соответствовать информации QL, а не описанию литерала BSL. */
    record QueryHover(Object info, IInformationControlCreator creator) {}

    /** Ключевое слово или имя функции QL под модельной кареткой BSL; только UI. */
    static String queryKeyword(BslXtextEditor editor, ITextViewer viewer, int offset)
    {
        Literal lit = viewer == null ? null : parse(viewer.getDocument(), offset, true);
        if (lit == null || !lit.isQuery())
            return null;
        return keywordAt(resolveProject(editor), lit.text.toString(), lit.probeIndex,
            tempTables(viewer.getDocument(), lit));
    }

    /** Ключевое слово или имя функции QL в окне языка запросов (Ctrl+F1); только UI. */
    static String queryEditorKeyword(IProject project, IDocument document, int offset)
    {
        if (document == null || offset < 0 || offset > document.getLength())
            return null;
        return keywordAt(project, document.get(), offset, BslTempTableSessions.EMPTY);
    }

    /** Разбор копии запроса в скрытом редакторе; живой документ не читается. Только UI. */
    private static String keywordAt(IProject project, String query, int probe, BslTempTableSessions.Session tempTables)
    {
        try
        {
            if (project == null)
                return null;
            QlEditor ql = hiddenEditor(project);
            EmbeddedEditor embedded = ql.getEmbeddedQlEditor();
            prepareHidden(ql, query, tempTables);
            String keyword = embedded.getDocument().readOnly(resource -> {
                if (resource == null || resource.getParseResult() == null)
                    return null;
                var leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), probe);
                if (leaf == null || leaf.isHidden())
                    return null;
                // FunctionWord допускает ID: ПОДСТРОКА, ЕСТЬNULL и другие функции
                // не обязаны быть Keyword. Проверяем именно узел имени вызова,
                // чтобы поле или параметр с таким же текстом не стали функцией.
                FunctionInvocationExpression function = EcoreUtil2.getContainerOfType(
                    NodeModelUtils.findActualSemanticObjectFor(leaf), FunctionInvocationExpression.class);
                if (function != null)
                    for (var name : NodeModelUtils.findNodesForFeature(function,
                        QlPackage.Literals.FUNCTION_INVOCATION_EXPRESSION__FUNCTION_TYPE))
                        if (probe >= name.getOffset() && probe < name.getEndOffset())
                            return name.getText().trim();
                if (!(leaf.getGrammarElement() instanceof Keyword word)
                    || word.getValue().isEmpty() || !Character.isLetter(word.getValue().charAt(0)))
                    return null;
                // Системные поля «Ссылка», «Дата» совпадают с ключевыми словами: поле — не ключевое слово.
                EObject field = resource.getResourceServiceProvider().get(EObjectAtOffsetHelper.class)
                    .resolveElementAt(resource, probe);
                return field instanceof DbViewElement ? null : word.getValue();
            });
            return keyword;
        }
        catch (Exception | LinkageError error)
        {
            return null;
        }
    }

    /** Общее описание поля для наведения и боковой подсказки предложений QL. */
    private static final class QueryFieldHover implements IEObjectHover, ITextHoverExtension
    {
        private final XtextDocument document;
        private final BslXtextEditor sourceEditor;
        private final IInformationControlCreator creator;

        QueryFieldHover(XtextDocument document, BslXtextEditor sourceEditor)
        {
            this.document = document;
            this.sourceEditor = sourceEditor;
            IResourceServiceProvider services = IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(document.getResourceURI());
            IEObjectHoverProvider provider = services == null ? null : services.get(IEObjectHoverProvider.class);
            creator = provider instanceof DefaultEObjectHoverProvider browserProvider
                ? MetadataTypeMenu.queryHoverCreator(browserProvider) : null;
        }

        @Override
        public IInformationControlCreator getHoverControlCreator()
        {
            return creator;
        }

        @Override
        public Object getHoverInfo(EObject object, ITextViewer viewer, IRegion region)
        {
            if (!(object instanceof DbViewElement element) || element.eIsProxy())
                return null;
            return document.readOnly(resource ->
            {
                if (resource == null || BslTempTableSessions.isReplacementField(element))
                    return null;
                String type = ""; //$NON-NLS-1$
                String typeHtml = ""; //$NON-NLS-1$
                if (element instanceof DbViewFieldDef)
                {
                    var computer = resource.getResourceServiceProvider().get(DerivedTypeComputerForDbViewQuery.class);
                    var valueType = computer.getFieldType(element).getFirst();
                    List<String> typeNames = new ArrayList<>();
                    List<String> typeLinks = new ArrayList<>();
                    if (valueType != null)
                        for (var item : valueType.getTypes())
                        {
                            String typeName = item.getNameRu();
                            if (typeName == null || typeName.isBlank())
                                typeName = item.getName();
                            if (typeName != null && !typeName.isBlank() && !typeNames.contains(typeName))
                            {
                                typeNames.add(typeName);
                                typeLinks.add(MetadataTypeMenu.link(item, typeName, sourceEditor)
                                    + HTMLPrinter.convertToHTMLContent(DefinedTypeDecorator.suffix(item)));
                            }
                        }
                    type = typeNames.isEmpty() ? QlUtil.getTypeName(valueType, true) : String.join(", ", typeNames); //$NON-NLS-1$
                    typeHtml = typeLinks.isEmpty() ? HTMLPrinter.convertToHTMLContent(type) : String.join(", ", typeLinks); //$NON-NLS-1$
                }
                TablePath tablePath = tablePath(element instanceof DbViewFieldDef ? element.eContainer() : element,
                    resource);
                String table = tablePath.name();
                MdObject tableObject = tablePath.mdObject();
                StringBuilder html = new StringBuilder();
                if (element instanceof DbViewFieldDef)
                    html.append("<p>Тип значения: &lt;").append(typeHtml).append("&gt;</p>"); //$NON-NLS-1$ //$NON-NLS-2$
                html.append("<p>Таблица: <b>").append(MetadataTypeMenu.objectLink(tableObject, table, sourceEditor)).append("</b></p>"); //$NON-NLS-1$ //$NON-NLS-2$
                // Общий штатный стиль BSL: шрифт, отступы и палитра EDT.
                String styled = MetadataTypeMenu.style(IrBslHoverHtml.wrapForAssistBrowser(html.toString()));
                // Обёртка EDT даёт <head lang="ru">. HTML2TextReader распознаёт
                // только <head> без атрибутов, иначе измеряет CSS/JS как текст.
                styled = styled.replaceFirst("(?i)<head\\s+[^>]*>", "<head>"); //$NON-NLS-1$ //$NON-NLS-2$
                return new XtextBrowserInformationControlInput(null, element, styled, new LabelProvider()
                {
                    @Override
                    public String getText(Object input)
                    {
                        return input instanceof DbViewElement view ? elementName(view) : super.getText(input);
                    }
                });
            });
        }

        record TablePath(String name, MdObject mdObject) {}

        /** Полное имя таблицы запроса от {@code start} вверх по владельцам: {@code РегистрСведений.КурсыВалют.СрезПоследних}. */
        static TablePath tablePath(EObject start, XtextResource resource)
        {
            List<String> path = new ArrayList<>();
            MdObject tableObject = null;
            Set<EObject> visited = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            EObject current = start;
            while (current instanceof DbViewElement owner && visited.add(current))
            {
                // DbViewFromQuery носит псевдоним источника из ИЗ. Оригинал
                // содержит полное имя таблицы метаданных и виртуальной таблицы.
                if (owner instanceof DbViewFromQuery source)
                {
                    // Оригинал источника ИЗ заполняется лениво при расчёте полей.
                    // getFieldsFromOriginalDbView вычисляет его по mdObject и
                    // записывает originalDbView (штатный механизм QlUtil).
                    if (source.getOriginalDbView() == null)
                        QlUtil.getFieldsFromOriginalDbView(source,
                            resource.getResourceServiceProvider().get(IDynamicDbViewFieldComputer.class));
                    if (source.getOriginalDbView() != null)
                    {
                        current = source.getOriginalDbView();
                        continue;
                    }
                }
                String name = elementName(owner);
                if (tableObject == null && owner.getMdObject() instanceof MdObject metadata)
                    tableObject = metadata;
                if (!name.isBlank())
                    path.add(0, name);
                current = owner.eContainer();
            }
            return new TablePath(String.join(".", path), tableObject); //$NON-NLS-1$
        }

        private static String elementName(DbViewElement element)
        {
            String name = element.getNameRu();
            return name != null && !name.isBlank() ? name
                : element.getName() == null ? "" : element.getName(); //$NON-NLS-1$
        }
    }

    /**
     * Описание найденного поля QL: тип и полное имя таблицы-владельца.
     * QlEObjectHoverProvider возвращает null для DbView: hasHover проверяет
     * QlQualifiedNameProvider, который не поддерживает эти объекты. Поэтому
     * содержимое формируется непосредственно из модели, как и для списка.
     * Виджеты скрытого редактора доступны только из UI-потока.
     * Непустой результат с {@code info == null} означает запрос без подсказки:
     * заменять его справкой по строковому литералу нельзя.
     */
    static QueryHover queryHover(BslXtextEditor editor, ITextViewer viewer, int offset)
    {
        Literal lit = viewer == null ? null : parse(viewer.getDocument(), offset, true);
        if (lit == null || !lit.isQuery())
            return null;
        return queryDescription(editor, () -> resolveProject(editor), lit.text.toString(), lit.probeIndex,
            tempTables(viewer.getDocument(), lit));
    }

    /**
     * Подсказка при наведении в окнах языка запросов («Редактор запроса», динамический список,
     * схема компоновки; issue 1003): тот же расчёт, что у запроса в литерале модуля, — по копии
     * текста в скрытом редакторе, модель живого документа окна не читается.
     */
    static QueryHover queryEditorHover(Supplier<IProject> projectSource, IDocument document, int offset)
    {
        if (projectSource == null || document == null || offset < 0)
            return null;
        // Поставщик проекта вызывается в UI-потоке (внутри queryDescription).
        return queryDescription(null, projectSource, document.get(), offset, BslTempTableSessions.EMPTY);
    }

    /** Область слова под указателем в окне языка запросов. */
    static IRegion queryEditorHoverRegion(IDocument document, int offset)
    {
        if (document == null || offset < 0 || offset > document.getLength())
            return null;
        try
        {
            int start = offset;
            int end = offset;
            while (start > 0 && isIdentifierChar(document.getChar(start - 1)))
                start--;
            while (end < document.getLength() && isIdentifierChar(document.getChar(end)))
                end++;
            return end > start ? new Region(start, end - start) : null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** Одинаковый расчёт для существующего слова и выбранного предложения списка. */
    private static QueryHover queryDescription(BslXtextEditor sourceEditor, Supplier<IProject> projectSource,
        String query, int offset, BslTempTableSessions.Session tempTables)
    {
        QueryHover[] result = { new QueryHover(null, null) };
        XtextDocument[] queryDocument = new XtextDocument[1];
        Display display = Display.getDefault();
        if (display.isDisposed())
            return result[0];
        Runnable calculate = () -> {
            try
            {
                IProject project = projectSource.get();
                if (project == null)
                {
                    return;
                }
                QlEditor ql = hiddenEditor(project);
                EmbeddedEditor embedded = ql.getEmbeddedQlEditor();
                queryDocument[0] = embedded.getDocument();
                prepareHidden(ql, query, tempTables);
                XtextSourceViewer qlViewer = embedded.getViewer();
                QueryFieldHover description = new QueryFieldHover(embedded.getDocument(), sourceEditor);
                result[0] = new QueryHover(null, description.getHoverControlCreator());
                // readOnly синхронизирует модель после setFullText. Цепочка наведения
                // использует tryReadOnly и фильтры включённых подсказок; для скрытого
                // редактора она может не дойти до провайдера описания QL вообще.
                embedded.getDocument().readOnly(resource ->
                {
                    if (resource == null || resource.getParseResult() == null)
                    {
                        return null;
                    }
                    var leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset);
                    if (leaf == null || leaf.isHidden())
                    {
                        return null;
                    }
                    // QL хранит обращение к полю как выражение, а не обычную
                    // cross-reference Xtext. QlRuntimeModule связывает этот сервис
                    // с QlEObjectAtOffsetHelper; resolveElementAt вычисляет DbView
                    // через QlMapper / IDynamicDbViewFieldComputer, как Ctrl+клик EDT.
                    EObjectAtOffsetHelper resolver = resource.getResourceServiceProvider().get(EObjectAtOffsetHelper.class);
                    EObject field = resolver.resolveElementAt(resource, offset);
                    // Имена системных полей «Ссылка», «Дата» и т.п. совпадают с ключевыми словами
                    // языка запросов: подавлять только ключевое слово, за которым нет поля.
                    if (leaf.getGrammarElement() instanceof Keyword && !(field instanceof DbViewElement))
                    {
                        return null;
                    }
                    if (field == null || field.eIsProxy())
                        return null;
                    result[0] = new QueryHover(description.getHoverInfo(field, qlViewer,
                        new Region(leaf.getOffset(), leaf.getLength())), description.getHoverControlCreator());
                    return null;
                });
            }
            catch (Exception | LinkageError error)
            {
            }
        };
        if (Display.getCurrent() == display)
            calculate.run();
        else
            display.syncExec(calculate);
        if (queryDocument[0] != null)
        {
            Object info = new QueryExpectedType(queryDocument[0], query, offset, sourceEditor).decorate(result[0].info());
            result[0] = new QueryHover(info, result[0].creator());
        }
        return result[0];
    }

    // --- «Перейти к определению» и Ctrl+клик в литерале-запросе (issue 837) ---

    /**
     * Ссылка языка запросов под {@code offset} — та же, что даёт Ctrl+клик в окне «Редактор
     * запроса»: детектор гиперссылок скрытого {@link QlEditor}. Область переносится в литерал.
     * {@code null} — не литерал-запрос или ссылки нет. Только UI.
     */
    static IHyperlink queryLink(BslXtextEditor editor, ITextViewer viewer, int offset)
    {
        if (editor == null || viewer == null || Display.getCurrent() == null)
            return null;
        Literal lit = parse(viewer.getDocument(), offset, true);
        if (lit == null || !lit.isQuery())
            return null;
        IProject project = resolveProject(editor);
        if (project == null)
            return null;
        String query = lit.text.toString();
        BslTempTableSessions.Session tempTables = tempTables(viewer.getDocument(), lit);
        try
        {
            QlEditor ql = hiddenEditor(project);
            EmbeddedEditor embedded = ql.getEmbeddedQlEditor();
            prepareHidden(ql, query, tempTables);
            // Внешняя временная таблица и её поле: переход к ПОМЕСТИТЬ пакета-источника (issue 889)
            int[] word = new int[2];
            var target = tempTables.isEmpty() ? null : embedded.getDocument().readOnly(resource ->
            {
                if (resource == null || resource.getParseResult() == null)
                    return null;
                var leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), lit.probeIndex);
                if (leaf == null || leaf.isHidden())
                    return null;
                word[0] = leaf.getOffset();
                word[1] = leaf.getEndOffset();
                return BslTempTableSessions.targetOf(resource.getResourceServiceProvider().get(EObjectAtOffsetHelper.class)
                    .resolveElementAt(resource, lit.probeIndex), tempTables);
            });
            if (target != null)
            {
                int start = lit.docOffset(word[0]);
                int end = Math.max(start, lit.docOffset(word[1]));
                return new TempTableLink(new Region(start, end - start), target);
            }
            XtextSourceViewer qlViewer = embedded.getViewer();
            IHyperlinkDetector[] detectors = embedded.getConfiguration().getHyperlinkDetectors(qlViewer);
            if (detectors == null && Global.getField(qlViewer, "fHyperlinkDetectors") instanceof IHyperlinkDetector[] own) //$NON-NLS-1$
                detectors = own;
            for (int i = 0; detectors != null && i < detectors.length; i++)
            {
                IHyperlink[] links = detectors[i] == null ? null
                    : detectors[i].detectHyperlinks(qlViewer, new Region(lit.probeIndex, 0), false);
                if (links == null || links.length == 0 || links[0] == null)
                    continue;
                IRegion region = links[0].getHyperlinkRegion();
                int start = lit.docOffset(region.getOffset());
                int end = Math.max(start, lit.docOffset(region.getOffset() + region.getLength()));
                return new QueryHyperlink(links[0], new Region(start, end - start), editor, project, query,
                    lit.openQuote, tempTables);
            }
            return null;
        }
        catch (Exception | LinkageError e)
        {
            // Сбой языка запросов — ссылки нет, остальные ссылки модуля работают.
            return null;
        }
    }

    /**
     * Ссылка языка запросов в литерале BSL. Цель внутри самого запроса (псевдоним, временная
     * таблица) лежит в ресурсе скрытого редактора — туда не переходим, а выделяем то же место
     * в литерале. Прочие цели (объекты метаданных) открывает штатная ссылка.
     */
    private static final class QueryHyperlink implements IHyperlink
    {
        private final IHyperlink delegate;
        private final IRegion region;
        private final BslXtextEditor editor;
        private final IProject project;
        private final String query;
        private final int openQuote;
        private final BslTempTableSessions.Session tempTables;

        QueryHyperlink(IHyperlink delegate, IRegion region, BslXtextEditor editor, IProject project,
                       String query, int openQuote, BslTempTableSessions.Session tempTables)
        {
            this.delegate = delegate;
            this.region = region;
            this.editor = editor;
            this.project = project;
            this.query = query;
            this.openQuote = openQuote;
            this.tempTables = tempTables;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return delegate.getTypeLabel(); }
        @Override public String getHyperlinkText() { return delegate.getHyperlinkText(); }

        @Override
        public void open()
        {
            try
            {
                if (delegate instanceof XtextHyperlink xtext && xtext.getURI() != null
                    && (openInsideLiteral(xtext.getURI()) || openMdObjectOfDbView(xtext.getURI())))
                    return;
                delegate.open();
            }
            catch (Exception | LinkageError e)
            {
                // Цель не открылась — переход не выполняется, как у штатной ссылки без цели.
            }
        }

        /**
         * Поле таблицы запроса — элемент описания таблицы ({@code dbViewDefs/…/fields:Валюта}),
         * а не реквизит: штатное открытие ведёт на главную страницу объекта. Открываем реквизит,
         * на котором поле построено ({@link DbViewElement#getMdObject()}), — редактор переходит
         * на его страницу и активирует его.
         *
         * @return {@code false} — цель не элемент описания таблицы или реквизита нет
         */
        private boolean openMdObjectOfDbView(org.eclipse.emf.common.util.URI target)
        {
            return BslQueryLiteralSupport.openMdObjectOfDbView(hiddenEditor(project).getEmbeddedQlEditor().getDocument(),
                target, editor, editor.getSite().getShell());
        }

        /** Цель в тексте запроса — выделить её в литерале; {@code false} — цель снаружи. */
        private boolean openInsideLiteral(org.eclipse.emf.common.util.URI target)
        {
            QlEditor ql = hiddenEditor(project);
            EmbeddedEditor embedded = ql.getEmbeddedQlEditor();
            // Скрытый редактор мог взять другой текст (автодополнение, маркеры) — вернуть свой.
            prepareHidden(ql, query, tempTables);
            int[] found = embedded.getDocument().readOnly(resource ->
            {
                if (resource == null || resource.getURI() == null
                    || !resource.getURI().equals(target.trimFragment()))
                    return null;
                EObject object = resource.getEObject(target.fragment());
                ILocationInFileProvider locations = object == null ? null
                    : resource.getResourceServiceProvider().get(ILocationInFileProvider.class);
                ITextRegion text = locations == null ? null : locations.getSignificantTextRegion(object);
                return text == null ? null : new int[] { text.getOffset(), text.getLength() };
            });
            if (found == null)
                return false;
            ISourceViewer viewer = editor.getInternalSourceViewer();
            Literal lit = viewer == null ? null : parse(viewer.getDocument(), openQuote + 1, true);
            if (lit == null || !query.equals(lit.text.toString()))
                return true;
            int start = lit.docOffset(found[0]);
            int end = Math.max(start, lit.docOffset(found[0] + found[1]));
            editor.selectAndReveal(start, end - start);
            return true;
        }
    }

    /** Внешняя временная таблица литерала или её поле: переход к месту в пакете-источнике (issue 889). */
    private static final class TempTableLink implements IHyperlink
    {
        private final IRegion region;
        private final BslStructureInsertCommentTypes.PropertySourceTarget target;

        TempTableLink(IRegion region, BslStructureInsertCommentTypes.PropertySourceTarget target)
        {
            this.region = region;
            this.target = target;
        }

        @Override public IRegion getHyperlinkRegion() { return region; }
        @Override public String getTypeLabel() { return null; }
        @Override public String getHyperlinkText() { return "Перейти к месту в пакете-источнике"; } //$NON-NLS-1$

        @Override
        public void open()
        {
            BslTempTableSessions.open(target);
        }
    }

    /**
     * Поле таблицы запроса — элемент описания таблицы ({@code dbViewDefs/…/fields:Валюта}), а не
     * реквизит: штатное открытие такой ссылки ведёт на главную страницу объекта (и в окне
     * «Редактор запроса» тоже). Открываем реквизит, на котором поле построено
     * ({@link DbViewElement#getMdObject()}), — редактор переходит на его страницу и активирует его.
     *
     * @param document документ запроса — в его наборе ресурсов разрешается {@code target}
     * @return {@code false} — цель не элемент описания таблицы или реквизита нет
     */
    static boolean openMdObjectOfDbView(org.eclipse.xtext.ui.editor.model.IXtextDocument document,
                                        org.eclipse.emf.common.util.URI target, IEditorPart editor, Shell shell)
    {
        EObject[] table = new EObject[1];
        String[] fieldName = new String[1];
        EObject md = document == null || target == null ? null : document.readOnly(resource ->
        {
            if (resource == null || resource.getResourceSet() == null)
                return null;
            EObject object = resource.getResourceSet().getEObject(target, true);
            if (object instanceof DbViewFieldDef field)
            {
                fieldName[0] = field.getName();
                if (field.eContainer() instanceof DbViewElement view && view.getMdObject() != null)
                    table[0] = view.getMdObject().eIsProxy()
                        ? org.eclipse.emf.ecore.util.EcoreUtil.resolve(view.getMdObject(), resource) : view.getMdObject();
            }
            // Только поле: таблицу (псевдоним источника) открывает штатная ссылка —
            // OpenHelper.openEditor на самой таблице падает.
            if (!(object instanceof DbViewFieldDef element) || element.getMdObject() == null)
                return null;
            EObject owner = element.getMdObject();
            return owner.eIsProxy() ? org.eclipse.emf.ecore.util.EcoreUtil.resolve(owner, resource) : owner;
        });
        if (md == null || md.eIsProxy())
            return false;
        // Стандартный реквизит (за полем стоит сама таблица) и общий реквизит (отдельный объект
        // верхнего уровня) — открываем редактор объекта метаданных таблицы и активируем строку
        // поля на его странице «Данные». Обычный реквизит OpenHelper сам открывает у владельца.
        EObject tableObject = table[0];
        boolean standard = tableObject != null && sameEObject(md, tableObject);
        boolean common = !standard && tableObject != null && "CommonAttribute".equals(md.eClass().getName()); //$NON-NLS-1$
        if (standard || common)
        {
            openTableMember(tableObject, standard ? null : md, fieldName[0], editor, shell);
            return true;
        }
        CompareConfigOpenObjectHandler.openInEditor(md, editor, shell);
        // openEditor активирует реквизит в редакторе объекта, но панель «Свойства» не показывает;
        // показываем, как при переходе к проблеме на свойстве (ProblemViewOpenTargetHook).
        // Без активации: фокус остаётся на реквизите в редакторе.
        if (ConfigSearchResultsHook.PropertyFieldFocus.hasPanelOwner(md))
            showPropertiesView();
        return true;
    }

    /**
     * Стандартный или общий реквизит таблицы: открыть редактор объекта метаданных таблицы,
     * активировать строку реквизита на странице «Данные» и показать «Свойства» (у строки свойства
     * в панели есть всегда). Общий для окон запросов и редактора модуля.
     *
     * @param common общий реквизит; {@code null} — стандартный реквизит {@code fieldName}
     *     (английское имя, как {@code Code})
     */
    static void openTableMember(EObject table, EObject common, String fieldName, IEditorPart editor, Shell shell)
    {
        CompareConfigOpenObjectHandler.openInEditor(table, editor, shell);
        StandardAttributeReveal.schedule(common, fieldName, table, 0);
        showPropertiesView();
    }

    private static void showPropertiesView()
    {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window == null && PlatformUI.getWorkbench().getWorkbenchWindows().length > 0)
            window = PlatformUI.getWorkbench().getWorkbenchWindows()[0];
        IWorkbenchPage page = window == null ? null : window.getActivePage();
        try
        {
            if (page != null)
                page.showView(org.eclipse.ui.IPageLayout.ID_PROP_SHEET, null, IWorkbenchPage.VIEW_VISIBLE);
        }
        catch (org.eclipse.ui.PartInitException e)
        {
            // Панель не открылась — реквизит в редакторе уже активирован.
        }
    }

    /** Один объект: тот же экземпляр или тот же EMF-URI (BM отдаёт разные экземпляры). */
    private static boolean sameEObject(EObject left, EObject right)
    {
        if (left == null || right == null)
            return false;
        if (left == right)
            return true;
        URI leftUri = EcoreUtil.getURI(left);
        return leftUri != null && leftUri.equals(EcoreUtil.getURI(right));
    }

    /**
     * Активация поля запроса в открытом редакторе объекта метаданных таблицы: страница «Данные»
     * ({@code *.pages.data}, как {@code MdEditorAttributeMenuHook.isDataPage}) и строка поля на
     * ней. Строку выделяет сам компонент дерева ({@code setSelection} по его отображённой модели)
     * — как строку состава в {@code ConfigSearchResultsHook.selectContentRow}: выделение, которое
     * шлёт страница, до дерева AEF не доходит. Стандартный реквизит — строка
     * {@link StandardObjectProxy} с именем поля у этой таблицы; общий реквизит — строка, которая
     * показывает этот общий реквизит. Страница строится позже открытия редактора — несколько попыток.
     */
    private static final class StandardAttributeReveal
    {
        private static final int MAX_ATTEMPTS = 20;
        private static final int RETRY_MS = 100;
        private static final String DATA_PAGE_SUFFIX = ".pages.data"; //$NON-NLS-1$

        /**
         * @param common общий реквизит; {@code null} — стандартный реквизит {@code fieldName}
         * @param table объект метаданных таблицы, чей редактор открыт
         */
        static void schedule(EObject common, String fieldName, EObject table, int attempt)
        {
            Display display = Display.getCurrent();
            if (display == null || display.isDisposed() || attempt >= MAX_ATTEMPTS)
                return;
            display.timerExec(attempt == 0 ? 0 : RETRY_MS, () ->
            {
                if (!select(common, fieldName, table, attempt))
                    schedule(common, fieldName, table, attempt + 1);
            });
        }

        private static boolean select(EObject common, String fieldName, EObject table, int attempt)
        {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            if (window == null && PlatformUI.getWorkbench().getWorkbenchWindows().length > 0)
                window = PlatformUI.getWorkbench().getWorkbenchWindows()[0];
            IWorkbenchPage page = window == null ? null : window.getActivePage();
            IEditorPart editor = page == null ? null : page.getActiveEditor();
            if (!(editor instanceof com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor<?> granular))
                return false;
            org.eclipse.ui.forms.editor.IFormPage formPage = granular.getActivePageInstance();
            if (formPage == null || formPage.getId() == null || !formPage.getId().endsWith(DATA_PAGE_SUFFIX))
            {
                org.eclipse.ui.forms.editor.IFormPage data = MdEditorAttributeMenuHook.findPage(granular,
                    p -> p.getId() != null && p.getId().endsWith(DATA_PAGE_SUFFIX));
                if (data != null)
                    granular.setActivePage(data.getId());
                return false;
            }
            Object root = Global.getField(formPage, "pageComponent"); //$NON-NLS-1$
            Object[] found = find(root, common, fieldName, table, 0);
            boolean done = found != null && Global.invokeVoid(found[0], "setSelection", List.of(found[1])); //$NON-NLS-1$
            // Выделение строки фокус в список не переводит — ставим его штатным путём полей AEF.
            if (done)
                AefFieldFocus.focusComponent(Global.invoke(found[0], "getScene"), found[0]); //$NON-NLS-1$
            return done;
        }

        /** Компонент дерева и его строка для поля; {@code null} — ещё не построено. */
        private static Object[] find(Object component, EObject common, String fieldName, EObject table, int depth)
        {
            if (component == null || depth > 20)
                return null;
            Object mapper = Global.invoke(component, "getMapper"); //$NON-NLS-1$
            Object models = mapper == null ? null : Global.invoke(mapper, "getMappedModels"); //$NON-NLS-1$
            if (models instanceof Iterable<?> iterable)
                for (Object candidate : iterable)
                    if (matches(candidate, common, fieldName, table)
                        || common == null && fieldName != null && candidate instanceof String key
                            && component instanceof com._1c.g5.v8.dt.md.ui.aef.components.StandardObjectsTreeComponent
                            && key.equalsIgnoreCase(Global.invoke(table, "getName") + "." + fieldName)) //$NON-NLS-1$ //$NON-NLS-2$
                        // Строка дерева «Стандартные реквизиты» — ключ «Таблица.Реквизит»
                        // (у табличной части ключ длиннее — «Таблица.ТЧ.Реквизит»).
                        return new Object[] { component, candidate };
            for (Object child : AefFieldFocus.childComponents(component))
            {
                Object[] found = find(child, common, fieldName, table, depth + 1);
                if (found != null)
                    return found;
            }
            return null;
        }

        private static boolean matches(Object candidate, EObject common, String fieldName, EObject table)
        {
            if (common != null)
                return candidate instanceof StandardObjectProxy proxy && sameEObject(proxy.getStandardObject(), common)
                    || sameEObject(NavigatorElementModels.resolveEObject(candidate), common);
            if (fieldName == null)
                return false;
            // Стандартный реквизит самой таблицы, не одноимённый у её табличной части.
            if (candidate instanceof StandardObjectProxy proxy)
                return (fieldName.equalsIgnoreCase(proxy.getName()) || fieldName.equalsIgnoreCase(proxy.getNameRu()))
                    && (proxy.getOwner() == null || sameEObject(proxy.getOwner(), table));
            // Дерево «Стандартные реквизиты» — дерево навигатора: строка — узел, объект — StandardAttribute.
            EObject resolved = NavigatorElementModels.resolveEObject(candidate);
            return resolved != null && "StandardAttribute".equals(resolved.eClass().getName()) //$NON-NLS-1$
                && (fieldName.equalsIgnoreCase(String.valueOf(Global.invoke(resolved, "getName"))) //$NON-NLS-1$
                    || fieldName.equalsIgnoreCase(String.valueOf(Global.invoke(resolved, "getNameRu")))) //$NON-NLS-1$
                && (resolved.eContainer() == null || sameEObject(resolved.eContainer(), table));
        }

    }

    /**
     * Окно «Редактор запроса»: ссылки его редактора на поле таблицы открывают реквизит, как
     * в литерале-запросе модуля. Элементы общего с {@code HyperlinkManager} массива детекторов
     * меняются по месту (как в {@code BslEditorHyperlinkHook.attach}). Только UI.
     */
    static void wrapQueryEditorHyperlinks(ISourceViewer viewer)
    {
        if (!(Global.getField(viewer, "fHyperlinkDetectors") instanceof IHyperlinkDetector[] detectors)) //$NON-NLS-1$
            return;
        synchronized (detectors)
        {
            for (int i = 0; i < detectors.length; i++)
            {
                IHyperlinkDetector detector = detectors[i];
                if (detector == null || detector instanceof DbViewLinkDetector)
                    continue;
                detectors[i] = detector instanceof IHyperlinkDetectorExtension2
                    ? new ModifiedDbViewLinkDetector(detector) : new DbViewLinkDetector(detector);
            }
        }
    }

    private static class DbViewLinkDetector implements IHyperlinkDetector, IHyperlinkDetectorExtension
    {
        final IHyperlinkDetector delegate;

        DbViewLinkDetector(IHyperlinkDetector delegate)
        {
            this.delegate = delegate;
        }

        @Override
        public IHyperlink[] detectHyperlinks(ITextViewer viewer, IRegion region, boolean multiple)
        {
            IHyperlink[] links = delegate.detectHyperlinks(viewer, region, multiple);
            if (links == null)
                return null;
            IHyperlink[] result = links.clone();
            for (int i = 0; i < result.length; i++)
            {
                if (result[i] instanceof XtextHyperlink xtext && xtext.getURI() != null
                    && viewer.getDocument() instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument document)
                    result[i] = new DbViewAwareLink(xtext, document, viewer);
            }
            return result;
        }

        @Override
        public void dispose()
        {
            if (delegate instanceof IHyperlinkDetectorExtension extension)
                extension.dispose();
        }
    }

    private static final class ModifiedDbViewLinkDetector extends DbViewLinkDetector
        implements IHyperlinkDetectorExtension2
    {
        ModifiedDbViewLinkDetector(IHyperlinkDetector delegate)
        {
            super(delegate);
        }

        @Override
        public int getStateMask()
        {
            return ((IHyperlinkDetectorExtension2) delegate).getStateMask();
        }
    }

    private static final class DbViewAwareLink implements IHyperlink
    {
        private final XtextHyperlink delegate;
        private final org.eclipse.xtext.ui.editor.model.IXtextDocument document;
        private final ITextViewer viewer;

        DbViewAwareLink(XtextHyperlink delegate, org.eclipse.xtext.ui.editor.model.IXtextDocument document,
                        ITextViewer viewer)
        {
            this.delegate = delegate;
            this.document = document;
            this.viewer = viewer;
        }

        @Override public IRegion getHyperlinkRegion() { return delegate.getHyperlinkRegion(); }
        @Override public String getTypeLabel() { return delegate.getTypeLabel(); }
        @Override public String getHyperlinkText() { return delegate.getHyperlinkText(); }

        @Override
        public void open()
        {
            try
            {
                IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
                IWorkbenchPage page = window == null ? null : window.getActivePage();
                IEditorPart active = page == null ? null : page.getActiveEditor();
                Shell shell = viewer.getTextWidget() != null ? viewer.getTextWidget().getShell() : null;
                if (openMdObjectOfDbView(document, delegate.getURI(), active, shell))
                    return;
            }
            catch (Exception | LinkageError e)
            {
                // Реквизит не открылся — штатное открытие ниже.
            }
            delegate.open();
        }
    }

    // --- Окно «Редактор запроса» из модуля: перенос выделения туда и обратно (issue 837) ---

    /**
     * Окно «Редактор запроса», открытое из литерала модуля. Выделение модуля переносится в
     * окно (EDT считает начальную позицию без учёта «|» и отступов), а при закрытии — обратно
     * (EDT выделяет весь новый текст запроса). Автопереход окна на первую ошибку снимается.
     * Вызывать при показе окна. Только UI.
     */
    static void bridgeQueryEditorDialog(Shell shell, ISourceViewer qlViewer)
    {
        if (shell == null || shell.isDisposed() || qlViewer == null || qlViewer.getDocument() == null)
            return;
        removeFirstErrorJump(qlViewer);
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window == null ? null : window.getActivePage();
        BslXtextEditor editor = page == null ? null : GetRef.getActiveBslEditor(page.getActivePart());
        ISourceViewer bslViewer = editor == null ? null : editor.getInternalSourceViewer();
        IDocument bslDocument = bslViewer == null ? null : bslViewer.getDocument();
        // Координаты модели, не виджета (свёртки).
        Point selection = bslViewer == null ? null : bslViewer.getSelectedRange();
        Literal start = selection == null ? null : parse(bslDocument, selection.x, true);
        Literal end = start == null ? null : parse(bslDocument, selection.x + selection.y, true);
        String dialogText = qlViewer.getDocument().get();
        // Окно открывается на любом литерале, не только начинающемся с ВЫБРАТЬ.
        if (start == null)
            return;
        attachTempTables(shell, qlViewer.getDocument(), BslTempTableSessions.sessionForCommand(bslDocument, start.openQuote));
        String literalText = start.text.toString();
        int from = mapQueryIndex(literalText, start.probeIndex, dialogText);
        int to = end != null && end.openQuote == start.openQuote
            ? mapQueryIndex(literalText, end.probeIndex, dialogText) : from;
        qlViewer.setSelectedRange(from, Math.max(0, to - from));
        qlViewer.revealRange(from, Math.max(0, to - from));
        final int openQuote = start.openQuote;
        shell.addListener(SWT.Dispose, event ->
        {
            // Окно ещё цело: Dispose приходит до уничтожения дочерних виджетов.
            StyledText widget = qlViewer.getTextWidget();
            if (widget == null || widget.isDisposed() || qlViewer.getDocument() == null)
                return;
            Point closing = qlViewer.getSelectedRange();
            String closingText = qlViewer.getDocument().get();
            // После замены литерала и выделения всего текста штатным обработчиком закрытия.
            Display.getCurrent().asyncExec(() -> restoreModuleSelection(editor, openQuote, closingText, closing));
        });
    }

    /** Снять слушатель {@code QlEditor}, ставящий каретку на первую ошибку после проверки. */
    private static void removeFirstErrorJump(ISourceViewer qlViewer)
    {
        IAnnotationModel model = qlViewer.getAnnotationModel();
        if (!(Global.getField(model, "fAnnotationModelListeners") instanceof List<?> listeners)) //$NON-NLS-1$
            return;
        for (Object listener : new ArrayList<>(listeners))
        {
            // Анонимный QlEditor$… из addAnnotationModelListenerForChangeCursorPosition(initPosition).
            if (listener instanceof IAnnotationModelListener annotationListener
                && listener.getClass().getName().startsWith("com._1c.g5.v8.dt.qw.ui.ql.QlEditor$") //$NON-NLS-1$
                && Global.getField(listener, "val$initPosition") != null) //$NON-NLS-1$
                model.removeAnnotationModelListener(annotationListener);
        }
    }

    private static void restoreModuleSelection(BslXtextEditor editor, int openQuote, String dialogText,
                                               Point dialogSelection)
    {
        ISourceViewer viewer = editor.getInternalSourceViewer();
        if (viewer == null || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed())
            return;
        Literal lit = parse(viewer.getDocument(), openQuote + 1, true);
        if (lit == null || lit.openQuote != openQuote)
            return;
        String literalText = lit.text.toString();
        int from = mapQueryIndex(dialogText, dialogSelection.x, literalText);
        int to = mapQueryIndex(dialogText, dialogSelection.x + dialogSelection.y, literalText);
        int start = lit.docOffset(from);
        int end = Math.max(start, lit.docOffset(to));
        editor.selectAndReveal(start, end - start);
    }

    /**
     * Позиция {@code index} текста запроса {@code from} в другом представлении того же запроса
     * {@code to} (литерал модуля ↔ окно: другие переводы строк, отступы, форматирование).
     * Строка ищется по содержимому без отступов (сначала та же по номеру), столбец считается
     * от начала текста строки.
     */
    static int mapQueryIndex(String from, int index, String to)
    {
        List<int[]> fromLines = lineBounds(from);
        List<int[]> toLines = lineBounds(to);
        int line = 0;
        while (line + 1 < fromLines.size() && fromLines.get(line + 1)[0] <= index)
            line++;
        int[] source = fromLines.get(line);
        String sourceText = from.substring(source[0], source[1]);
        int sourceLead = sourceText.length() - sourceText.stripLeading().length();
        int column = Math.max(0, Math.min(index, source[1]) - source[0]);
        String key = sourceText.strip();
        int target = -1;
        if (line < toLines.size() && to.substring(toLines.get(line)[0], toLines.get(line)[1]).strip().equals(key))
            target = line;
        for (int distance = 1; target < 0 && distance < Math.max(fromLines.size(), toLines.size()); distance++)
        {
            for (int candidate : new int[] { line - distance, line + distance })
            {
                if (candidate >= 0 && candidate < toLines.size()
                    && to.substring(toLines.get(candidate)[0], toLines.get(candidate)[1]).strip().equals(key))
                {
                    target = candidate;
                    break;
                }
            }
        }
        if (target < 0)
            target = Math.min(line, toLines.size() - 1);
        int[] bounds = toLines.get(target);
        String targetText = to.substring(bounds[0], bounds[1]);
        int targetLead = targetText.length() - targetText.stripLeading().length();
        int mapped = column <= sourceLead ? Math.min(column, targetLead) : targetLead + (column - sourceLead);
        return bounds[0] + Math.min(mapped, targetText.length());
    }

    /** Границы строк текста без перевода строки ({@code \r\n} или {@code \n}). */
    private static List<int[]> lineBounds(String text)
    {
        List<int[]> result = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= text.length(); i++)
        {
            if (i == text.length() || text.charAt(i) == '\n')
            {
                int end = i > start && text.charAt(i - 1) == '\r' ? i - 1 : i;
                result.add(new int[] { start, end });
                start = i + 1;
            }
        }
        return result;
    }

    // --- Живые маркеры ошибок запроса в видимой области редактора (issue 837) ---

    // Типы XtextEditor.installProjectionSupport: попадают и в сводный маркер свёрнутой группы.
    // Отдельные подтипы сохраняют оформление и сводки Xtext, но не удаляются его проверкой модуля.
    private static final String ERROR_TYPE = "tormozit.queryLiteral.error"; //$NON-NLS-1$
    private static final String WARNING_TYPE = "tormozit.queryLiteral.warning"; //$NON-NLS-1$
    private static final String INFO_TYPE = "tormozit.queryLiteral.info"; //$NON-NLS-1$
    private static final int MARKERS_DELAY_MS = 600;
    /** Сколько литералов видимой области проверяется за проход. */
    private static final int MARKERS_MAX_LITERALS = 20;
    /**
     * Начало текста маркера штатной проверки {@code bsl-ql-hub} ({@code BslQlDelegatingCheck},
     * сообщение «Запрос в строковом литерале: {0}»).
     */
    private static final String[] HUB_PREFIXES =
        { "Запрос в строковом литерале: ", "Query in string literal: " }; //$NON-NLS-1$ //$NON-NLS-2$
    private static final Map<BslXtextEditor, MarkerSession> MARKER_SESSIONS = new WeakHashMap<>();
    /** Тот же ключ, что в раннем вплетении AnnotationIssueProcessor.updateAnnotations. */
    private static final String QUERY_ANNOTATIONS_CALLBACK = "tormozit.queryLiteral.filterAnnotations"; //$NON-NLS-1$
    /** Публикуется из UI; фон читает только неизменяемые координаты, без SWT и ожидания UI. */
    private static final Map<IAnnotationModel, List<CoveredRange>> PUBLISHED_COVERAGES =
        Collections.synchronizedMap(new java.util.IdentityHashMap<>());
    private record CoveredRange(int start, int end, AtomicInteger hidden) {}

    /** Список Issue остаётся штатным; фильтруется только пакет аннотаций редактора. */
    private static Object filterHubAnnotations(Object modelObject, Object additionsObject)
    {
        if (!(modelObject instanceof IAnnotationModel model) || !(additionsObject instanceof Map<?, ?> additions))
            return additionsObject;
        List<CoveredRange> ranges = PUBLISHED_COVERAGES.get(model);
        if (ranges == null || ranges.isEmpty() || !ComfortSettings.isQueryLiteralHighlightingEnabled())
            return additionsObject;
        Map<Annotation, Position> filtered = new LinkedHashMap<>();
        int suppressed = 0;
        for (Map.Entry<?, ?> entry : additions.entrySet())
        {
            Annotation annotation = (Annotation)entry.getKey();
            Position position = (Position)entry.getValue();
            CoveredRange covered = null;
            if (position != null && !position.isDeleted() && isHubAnnotation(annotation))
            {
                for (CoveredRange range : ranges)
                {
                    if (position.getOffset() <= range.end()
                        && position.getOffset() + Math.max(0, position.getLength()) >= range.start())
                    {
                        covered = range;
                        break;
                    }
                }
            }
            if (covered == null)
                filtered.put(annotation, position);
            else
            {
                covered.hidden().incrementAndGet();
                suppressed++;
            }
        }
        return suppressed == 0 ? additionsObject : filtered;
    }
    /** Ошибки и группы операторных слов из одного готового дерева живой проверки. */
    private static record QueryValidation(String query, List<Issue> issues, List<List<int[]>> groups,
        List<int[]> pairs) {}

    /** Прокрутка и правки вне литерала не проверяют запрос заново. */
    private static final Map<String, QueryValidation> ISSUES_CACHE = Collections.synchronizedMap(
        new LinkedHashMap<>(16, 0.75f, true)
    {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, QueryValidation> eldest)
        {
            return size() > 64;
        }
    });

    /**
     * Живые маркеры ошибок запросов в литералах видимой области редактора модуля: без
     * автопроверок проекта, после паузы в наборе и при прокрутке. Повторный вызов ничего не
     * делает. Только UI.
     */
    static void attachMarkers(BslXtextEditor editor)
    {
        if (editor == null || MARKER_SESSIONS.containsKey(editor))
            return;
        installMarkersPreferenceListener();
        ISourceViewer viewer = editor.getInternalSourceViewer();
        if (viewer == null || viewer.getDocument() == null || viewer.getTextWidget() == null
            || viewer.getTextWidget().isDisposed())
            return;
        MarkerSession session = new MarkerSession(editor, viewer);
        MARKER_SESSIONS.put(editor, session);
        session.install();
        session.schedule(MARKERS_DELAY_MS);
    }

    private static boolean markersPreferenceListenerInstalled;
    private static ICheckRepository hubSettingsRepository;
    private static final ICheckSettingsChangeListener HUB_SETTINGS_LISTENER = new ICheckSettingsChangeListener()
    {
        @Override
        public void onChange(IProject project, java.util.Collection<CheckSettingsChange> changes)
        {
            refreshMarkers(project);
        }

        @Override
        public void onPreferenceChange(IProject project)
        {
            refreshMarkers(project);
        }
    };

    private static void refreshMarkers(IProject project)
    {
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed())
            display.asyncExec(() ->
            {
                for (MarkerSession session : new ArrayList<>(MARKER_SESSIONS.values()))
                    if (project == null || project.equals(resolveProject(session.editor)))
                        session.schedule(0);
            });
    }

    static void removeHubSettingsListener()
    {
        if (hubSettingsRepository != null)
        {
            hubSettingsRepository.removeChangeListener(HUB_SETTINGS_LISTENER);
            hubSettingsRepository = null;
        }
    }

    /**
     * Живые маркеры показываются вместе с раскраской запросов плагина: переключение флажка
     * «Синтаксическая раскраска запросов в модуле» сразу перепроверяет открытые редакторы.
     */
    private static void installMarkersPreferenceListener()
    {
        if (markersPreferenceListenerInstalled)
            return;
        markersPreferenceListenerInstalled = true;
        hubSettingsRepository = Global.getOsgiService(ICheckRepository.class);
        if (hubSettingsRepository != null)
            hubSettingsRepository.addChangeListener(HUB_SETTINGS_LISTENER);
        System.getProperties().put(QUERY_ANNOTATIONS_CALLBACK,
            (java.util.function.BiFunction<Object, Object, Object>) BslQueryLiteralSupport::filterHubAnnotations);
        // Хранилище, в которое пишет страница «Редактор кода»: у Activator — другой экземпляр,
        // его слушатель смену флажка не получал.
        ComfortSettings.getInstance().getPreferenceStore().addPropertyChangeListener(event ->
        {
            if (!ComfortSettings.PREF_QUERY_LITERAL_HIGHLIGHTING_ENABLED.equals(event.getProperty()))
                return;
            refreshMarkers(null);
        });
    }

    /**
     * Живая отметка ошибки запроса. Штатные исправления по её позиции — от отметок хаба, к ней
     * не относятся: вместо них {@link #liveQueryProposals}.
     */
    static boolean isLiveQueryAnnotation(Annotation annotation)
    {
        return annotation instanceof QueryProblemAnnotation;
    }

    /**
     * Исправления живой отметки: похожее допустимое поле и подавление хаба
     * {@code //@skip-check bsl-ql-hub}. Читают только готовые данные проверки, без обращения к модели.
     */
    static ICompletionProposal[] liveQueryProposals(Annotation annotation)
    {
        if (!(annotation instanceof QueryProblemAnnotation live))
            return new ICompletionProposal[0];
        ICompletionProposal replacement = requestedQueryNameProposal(live);
        return replacement == null ? new ICompletionProposal[] { new SuppressHubProposal(live) }
            : new ICompletionProposal[] { new SuppressHubProposal(live), replacement };
    }

    static boolean hasQueryNameCandidates(Annotation annotation)
    {
        return annotation instanceof QueryProblemAnnotation live && live.candidates != null;
    }

    static ICompletionProposal requestedQueryNameProposal(Annotation annotation)
    {
        if (Display.getCurrent() != null || !(annotation instanceof QueryProblemAnnotation live)
            || live.candidates == null)
            return null;
        var candidates = live.candidates;
        String replacement = BslModuleSpellCheckHook.similarNameCorrection(candidates.names(), candidates.original());
        return replacement == null ? null : new QueryNameProposal(live, replacement, candidates.typeLabels().get(replacement));
    }

    /** Ошибка запроса в литерале, найденная проверкой скрытого редактора запроса. */
    private static final class QueryProblemAnnotation extends Annotation
    {
        final Severity severity;
        final QueryNameCandidates candidates;
        /** Позиция в модели аннотаций редактора: сдвигается вместе с текстом. */
        final Position position;

        QueryProblemAnnotation(String type, String text, Severity severity, Position position,
            QueryNameCandidates candidates)
        {
            super(type, false, text);
            this.severity = severity;
            this.position = position;
            this.candidates = candidates;
        }
    }

    private record QueryNameCandidates(String original, List<String> names, Map<String, String> typeLabels) {}

    /** Допустимые поля из штатной проверки QL или из исходной схемы внешней временной таблицы. */
    private static QueryNameCandidates queryNameCandidates(Issue issue, String query)
    {
        boolean tempTableField = BslTempTableSessions.UNKNOWN_FIELD_CODE.equals(issue.getCode());
        if (!tempTableField && !"Field not found".equals(issue.getCode())) //$NON-NLS-1$
            return null;
        Integer offset = issue.getOffset();
        Integer length = issue.getLength();
        String[] data = issue.getData();
        String typed = offset == null || length == null || offset < 0 || length <= 0
            || offset > query.length() || length > query.length() - offset
                ? "" : query.substring(offset, offset + length); //$NON-NLS-1$
        boolean identifier = !typed.isEmpty() && (Character.isLetter(typed.charAt(0)) || typed.charAt(0) == '_')
            && typed.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '_');
        if (!identifier || data == null || data.length == 0)
            return null;
        if (!tempTableField)
            return new QueryNameCandidates(typed, Arrays.asList(data), Map.of());
        // Для поля временной таблицы данные идут парами: имя колонки и подпись типа.
        if (data.length % 2 != 0)
            return null;
        List<String> names = new ArrayList<>(data.length / 2);
        Map<String, String> typeLabels = new HashMap<>();
        for (int i = 0; i < data.length; i += 2)
        {
            names.add(data[i]);
            if (data[i + 1] != null && !data[i + 1].isBlank())
                typeLabels.put(data[i], data[i + 1]);
        }
        return new QueryNameCandidates(typed, List.copyOf(names), Map.copyOf(typeLabels));
    }

    /** Позиция сдвигается моделью аннотаций; устаревшее исправление не меняет уже другой текст. */
    private static final class QueryNameProposal implements ICompletionProposal
    {
        private final QueryProblemAnnotation annotation;
        private final String replacement;
        private int selection = -1;

        private final String title;

        QueryNameProposal(QueryProblemAnnotation annotation, String replacement, String typeLabel)
        {
            this.annotation = annotation;
            this.replacement = replacement;
            this.title = BslModuleSpellCheckHook.UnknownNameEdit.title(replacement, typeLabel);
        }

        @Override
        public String getDisplayString()
        {
            return title;
        }

        @Override
        public Image getImage()
        {
            return null;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return null;
        }

        @Override
        public IContextInformation getContextInformation()
        {
            return null;
        }

        @Override
        public void apply(IDocument document)
        {
            selection = -1;
            Position position = annotation.position;
            String original = annotation.candidates.original();
            try
            {
                boolean current = !annotation.isMarkedDeleted() && !position.isDeleted()
                    && original.equals(document.get(position.getOffset(), position.getLength()));
                if (current)
                {
                    int offset = position.getOffset();
                    document.replace(offset, position.getLength(), replacement);
                    selection = offset + replacement.length();
                }
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                // Документ изменился после открытия списка исправлений.
            }
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return selection < 0 ? null : new Point(selection, 0);
        }
    }

    /**
     * «Подавить ошибку» живой отметки: комментарий вставляет штатный {@link BslCheckSuppressor} —
     * тот же, что у исправления отметки хаба ({@code BslQuickfixProvider.skipCheckQuickFix}).
     */
    private static final class SuppressHubProposal implements ICompletionProposal
    {
        private final QueryProblemAnnotation annotation;

        SuppressHubProposal(QueryProblemAnnotation annotation)
        {
            this.annotation = annotation;
        }

        @Override
        public void apply(IDocument document)
        {
            Position position = annotation.position;
            if (!(document instanceof XtextDocument xtext) || position == null || position.isDeleted())
                return;
            BslCheckSuppressor suppressor = bslUiInstance(BslCheckSuppressor.class);
            if (suppressor == null)
            {
                ToastNotification.show("Подавить ошибку", "Штатное подавление проверки недоступно", 5_000); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            int offset = position.getOffset();
            try
            {
                org.eclipse.text.edits.TextEdit edit = xtext.readOnly(resource ->
                {
                    if (resource == null)
                        return null;
                    EObject object = new EObjectAtOffsetHelper().resolveContainedElementAt(resource, offset);
                    if (object == null)
                        return null;
                    Issue.IssueImpl issue = new Issue.IssueImpl();
                    issue.setCode(HUB_CHECK_ID);
                    issue.setSeverity(annotation.severity);
                    issue.setMessage(annotation.getText());
                    issue.setOffset(offset);
                    issue.setLength(position.getLength());
                    issue.setUriToProblem(EcoreUtil.getURI(object));
                    return suppressor.suppressIssue(issue, object);
                });
                if (edit != null)
                    edit.apply(document);
            }
            catch (Exception | LinkageError e)
            {
                ToastNotification.show("Подавить ошибку", "Не удалось подавить: " + e.getMessage(), 8_000); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        @Override
        public Point getSelection(IDocument document)
        {
            return null;
        }

        @Override
        public String getAdditionalProposalInfo()
        {
            return "Добавить комментарий «//@skip-check " + HUB_CHECK_ID //$NON-NLS-1$
                + "» перед оператором" + Global.pluginSignForTooltip(); //$NON-NLS-1$
        }

        /** Как штатное «Подавить ошибку: {0}» с текстом отметки хаба. */
        @Override
        public String getDisplayString()
        {
            String action = annotation.severity == Severity.WARNING ? "Подавить предупреждение: " //$NON-NLS-1$
                : annotation.severity == Severity.INFO ? "Подавить сообщение: " : "Подавить ошибку: "; //$NON-NLS-1$ //$NON-NLS-2$
            return action + HUB_PREFIXES[0] + annotation.getText();
        }

        @Override
        public Image getImage()
        {
            return null;
        }

        @Override
        public IContextInformation getContextInformation()
        {
            return null;
        }
    }

    /** Сервис из Guice-инжектора языка BSL ({@link BslOccurrenceMarkerHook#bslUiInjector}). */
    private static <T> T bslUiInstance(Class<T> type)
    {
        try
        {
            com.google.inject.Injector injector = BslOccurrenceMarkerHook.bslUiInjector();
            return injector == null ? null : injector.getInstance(type);
        }
        catch (Exception | LinkageError e)
        {
            return null;
        }
    }

    /** Категория позиций документа: литералы под живой проверкой. */
    private static final String POSITION_CATEGORY = "tormozit.queryLiteralMarkers"; //$NON-NLS-1$

    /**
     * Литерал под живой проверкой. Только под покрытием отметки хаба заменены живыми; вне его
     * их не трогаем. Диапазон сдвигается вместе с текстом. Только UI.
     */
    private static final class Coverage
    {
        final Position range;
        final List<QueryProblemAnnotation> ours = new ArrayList<>();
        /** Сколько отметок хаба убрано под этим покрытием. */
        final AtomicInteger hubHidden = new AtomicInteger();

        Coverage(Position range)
        {
            this.range = range;
        }

        boolean overlaps(int offset, int length)
        {
            return !range.isDeleted() && offset <= range.getOffset() + range.getLength()
                && offset + Math.max(0, length) >= range.getOffset();
        }
    }

    private static final class MarkerSession
    {
        final BslXtextEditor editor;
        final ISourceViewer viewer;
        final IDocument document;
        final List<Coverage> coverages = new ArrayList<>();
        final IDocumentListener documentListener = new IDocumentListener()
        {
            @Override
            public void documentAboutToBeChanged(DocumentEvent event)
            {
            }

            @Override
            public void documentChanged(DocumentEvent event)
            {
                publishCoverages();
                schedule(MARKERS_DELAY_MS);
            }
        };
        final IViewportListener viewportListener = verticalOffset -> schedule(MARKERS_DELAY_MS);
        /** Отметки хаба пересозданы (сохранение, автопроверка) — под покрытием убрать сразу. */
        final IAnnotationModelListener annotationListener = new AnnotationListener();
        DefaultPositionUpdater positionUpdater;
        IAnnotationModel listenedModel;
        IAnnotationModel ownerModel;
        IGitMarkerFilterManager baselineManager;
        IProject baselineProject;
        final IGitMarkerFilterManagerListener baselineListener = (project, path) -> refreshBaseline();
        int generation;
        boolean disposed;
        /** Склеенные литералы по готовому дереву; поля читаются и пишутся только в UI-потоке. */
        ConcatenatedState concatenatedState;
        String concatenatedPending;

        MarkerSession(BslXtextEditor editor, ISourceViewer viewer)
        {
            this.editor = editor;
            this.viewer = viewer;
            this.document = viewer.getDocument();
        }

        void install()
        {
            if (!document.containsPositionCategory(POSITION_CATEGORY))
                document.addPositionCategory(POSITION_CATEGORY);
            positionUpdater = new DefaultPositionUpdater(POSITION_CATEGORY);
            document.addPositionUpdater(positionUpdater);
            document.addDocumentListener(documentListener);
            viewer.addViewportListener(viewportListener);
            listenedModel = viewer.getAnnotationModel();
            ownerModel = documentAnnotationModel();
            if (listenedModel != null)
                listenedModel.addAnnotationModelListener(annotationListener);
            viewer.getTextWidget().addDisposeListener(e -> dispose());
        }

        void dispose()
        {
            if (!MARKER_SESSIONS.containsKey(editor))
                return;
            ++generation;
            disposed = true;
            MARKER_SESSIONS.remove(editor);
            PUBLISHED_COVERAGES.remove(listenedModel);
            PUBLISHED_COVERAGES.remove(ownerModel);
            if (baselineManager != null)
                baselineManager.removeListener(baselineProject, baselineListener);
            try
            {
                List<Annotation> remove = new ArrayList<>();
                for (Coverage coverage : new ArrayList<>(coverages))
                    dropCoverage(coverage, remove);
                IAnnotationModel visual = viewer.getAnnotationModel();
                if (visual != null)
                    remove.forEach(visual::removeAnnotation);
            }
            catch (RuntimeException e)
            {
                // Редактор уже закрыт — модель аннотаций ушла вместе с ним.
            }
            PUBLISHED_COVERAGES.remove(listenedModel);
            PUBLISHED_COVERAGES.remove(ownerModel);
            try
            {
                document.removeDocumentListener(documentListener);
                document.removePositionUpdater(positionUpdater);
                viewer.removeViewportListener(viewportListener);
                if (listenedModel != null)
                    listenedModel.removeAnnotationModelListener(annotationListener);
            }
            catch (RuntimeException e)
            {
                // Редактор уже закрыт.
            }
        }

        /**
         * Готовый ответ для текущего текста и набора литералов или {@code null}: тогда расчёт
         * запущен в фоне и по готовности сам назначит новый проход.
         */
        private LiteralFlags concatenatedFromBackground(List<Literal> literals)
        {
            if (literals.isEmpty())
                return LiteralFlags.EMPTY;
            if (!(document instanceof IDocumentExtension4 stamped))
                return null;
            long stamp = stamped.getModificationStamp();
            IProject project = resolveProject(editor);
            Pattern exclusionPattern = projectHubExclusionPattern(project);
            int[][] bounds = new int[literals.size()][];
            StringBuilder key = new StringBuilder().append(stamp);
            for (int i = 0; i < bounds.length; i++)
            {
                bounds[i] = new int[] { literals.get(i).openQuote, literals.get(i).closeQuote };
                key.append('|').append(bounds[i][0]).append(':').append(bounds[i][1]);
            }
            key.append('\n');
            if (exclusionPattern != null)
                key.append(exclusionPattern.pattern());
            String request = key.toString();
            ConcatenatedState state = concatenatedState;
            if (state != null && state.key().equals(request))
                return state.result();
            if (request.equals(concatenatedPending))
                return null;
            concatenatedPending = request;
            Job job = Job.create("Комфорт: проверка запросов в литералах", (org.eclipse.core.runtime.ICoreRunnable)monitor -> //$NON-NLS-1$
            {
                LiteralFlags calculated;
                try (var types = BslStructureInsertCommentTypes.interactiveTypes(monitor::isCanceled))
                {
                    calculated = concatenatedLiterals(document, bounds, project, exclusionPattern, monitor);
                }
                catch (OperationCanceledException canceled)
                {
                    calculated = null;
                }
                catch (ArrayIndexOutOfBoundsException error)
                {
                    throw error;
                }
                LiteralFlags result = calculated;
                if (!PlatformUI.isWorkbenchRunning())
                    return;
                PlatformUI.getWorkbench().getDisplay().asyncExec(() ->
                {
                    if (request.equals(concatenatedPending))
                        concatenatedPending = null;
                    // Пары скобок берутся из проверок запросов: «пары нет» до новых проверок уже неверно.
                    if (result != null && result.fresh())
                        PAIR_CACHE.clear();
                    if (!MARKER_SESSIONS.containsKey(editor) || stamped.getModificationStamp() != stamp)
                        return; // новая правка сама назначит проход
                    if (result == null)
                    {
                        // Дерево ещё не догнало текст — повторить, как раньше при занятом документе.
                        schedule(MARKERS_DELAY_MS);
                        return;
                    }
                    concatenatedState = new ConcatenatedState(request, result);
                    schedule(0);
                });
            });
            job.setSystem(true);
            job.schedule();
            return null;
        }

        void schedule(int delayMs)
        {
            final int gen = ++generation;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(delayMs, () ->
            {
                if (gen == generation)
                    run();
            });
        }

        /** Позиции уже сдвинуты DocumentEvent; в фон передаём только их снимок. */
        private void publishCoverages()
        {
            if (disposed)
                return;
            List<CoveredRange> ranges = new ArrayList<>();
            for (Coverage coverage : coverages)
            {
                if (!coverage.range.isDeleted())
                    ranges.add(new CoveredRange(coverage.range.getOffset(),
                        coverage.range.getOffset() + coverage.range.getLength(), coverage.hubHidden));
            }
            List<CoveredRange> snapshot = List.copyOf(ranges);
            if (listenedModel != null)
                PUBLISHED_COVERAGES.put(listenedModel, snapshot);
            if (ownerModel != null)
                PUBLISHED_COVERAGES.put(ownerModel, snapshot);
        }

        /** Смена базы или состояния фильтра касается и отметок вне видимой области. */
        private void refreshBaseline()
        {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() ->
            {
                if (!MARKER_SESSIONS.containsKey(editor))
                    return;
                IAnnotationModel model = viewer.getAnnotationModel();
                for (Coverage coverage : coverages)
                {
                    if (model != null)
                        coverage.ours.forEach(model::removeAnnotation);
                    coverage.ours.clear();
                }
                schedule(0);
            });
        }

        private void listenToBaseline(IProject project)
        {
            if (baselineManager != null || project == null)
                return;
            baselineManager = Global.getOsgiService(IGitMarkerFilterManager.class);
            if (baselineManager != null)
            {
                baselineProject = project;
                baselineManager.addListener(project, baselineListener);
            }
        }

        /** Как в BslNotifyingResourceValidator: строка Xtext начинается с единицы. */
        private boolean hiddenByBaseline(int offset)
        {
            if (baselineManager == null || !baselineManager.isFilterApplied()
                || !(document instanceof XtextDocument xtext))
                return false;
            URI uri = xtext.getResourceURI();
            if (uri == null)
                return false;
            try
            {
                return baselineManager.shouldSkipIssue(uri, document.getLineOfOffset(offset) + 1);
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return false;
            }
        }

        private Position track(int offset, int length)
        {
            try
            {
                Position position = new Position(offset, Math.max(0, length));
                document.addPosition(POSITION_CATEGORY, position);
                return position;
            }
            catch (org.eclipse.jface.text.BadLocationException
                | org.eclipse.jface.text.BadPositionCategoryException e)
            {
                return null;
            }
        }

        private void untrack(Position position)
        {
            try
            {
                document.removePosition(POSITION_CATEGORY, position);
            }
            catch (org.eclipse.jface.text.BadPositionCategoryException e)
            {
                // Категория уже снята.
            }
        }

        private void run()
        {
            StyledText widget = viewer.getTextWidget();
            if (widget == null || widget.isDisposed())
            {
                dispose();
                return;
            }
            IAnnotationModel model = viewer.getAnnotationModel();
            if (model == null || viewer.getDocument() != document)
                return;
            // Флажок раскраски запросов выключен — живых маркеров нет, отметки хаба на месте.
            if (!ComfortSettings.isQueryLiteralHighlightingEnabled())
            {
                if (coverages.isEmpty())
                    return;
                List<Annotation> remove = new ArrayList<>();
                boolean hubWasHidden = false;
                for (Coverage coverage : new ArrayList<>(coverages))
                    hubWasHidden |= dropCoverage(coverage, remove);
                if (model instanceof IAnnotationModelExtension extension)
                    extension.replaceAnnotations(remove.toArray(new Annotation[0]), Map.of());
                else
                    remove.forEach(model::removeAnnotation);
                if (hubWasHidden)
                    requestRevalidation();
                return;
            }
            int top = Math.max(0, viewer.getTopIndex());
            int bottom = Math.max(top, Math.min(viewer.getBottomIndex(), document.getNumberOfLines() - 1));
            int visStart;
            int visEnd;
            try
            {
                visStart = document.getLineOffset(top);
                visEnd = document.getLineOffset(bottom) + document.getLineLength(bottom);
            }
            catch (org.eclipse.jface.text.BadLocationException e)
            {
                return;
            }
            List<Literal> literals = visibleQueryLiterals(document, top, bottom);
            // Дерево читается в фоне: блокировку документа подолгу держит проверка модуля EDT,
            // и ожидание её здесь останавливало ввод. Пока ответа нет — прежние отметки на месте.
            LiteralFlags flags = concatenatedFromBackground(literals);
            if (flags == null)
                return;
            IProject project = literals.isEmpty() ? null : resolveProject(editor);
            listenToBaseline(project);
            // Критичность — из настроек проверки хаба: живые отметки заменяют её отметки (issue 870).
            Severity hubSeverity = project == null ? null : hubSeverity(project);
            List<Annotation> remove = new ArrayList<>();
            Map<Annotation, Position> add = new LinkedHashMap<>();
            java.util.Set<Coverage> matched = new java.util.HashSet<>();
            for (Literal lit : literals)
            {
                if (project == null)
                    break;
                int start = lit.openQuote;
                int end = lit.closeQuote >= 0 ? lit.closeQuote + 1 : lit.docOffset(lit.text.length());
                Coverage coverage = null;
                for (Coverage candidate : coverages)
                {
                    if (!candidate.range.isDeleted() && candidate.range.getOffset() == start)
                        coverage = candidate;
                }
                String query = lit.text.toString();
                boolean skipValidation = flags.excluded().contains(start) || flags.suppressed().contains(start);
                // Проверка — фоновая, путём хаба (concatenatedLiterals); UI только раскладывает отметки.
                QueryValidation validation = skipValidation
                    ? new QueryValidation(query, List.of(), List.of(), List.of()) : flags.validations().get(start);
                if (validation == null)
                {
                    // Сбой проверки: покрытие (если было) не трогаем.
                    if (coverage != null)
                        matched.add(coverage);
                    continue;
                }
                if (coverage == null)
                {
                    Position range = track(start, end - start);
                    if (range == null)
                        continue;
                    coverage = new Coverage(range);
                    coverages.add(coverage);
                }
                else
                    coverage.range.setLength(end - start);
                matched.add(coverage);
                // Результат проверки кэшируется, но строка в модуле и фильтр базы меняются
                // даже при неизменном тексте запроса — видимость пересчитывается каждый раз.
                List<QueryProblemAnnotation> previous = new ArrayList<>(coverage.ours);
                coverage.ours.clear();
                for (Issue issue : validation.issues())
                {
                    // Важность самой ошибки запроса решает лишь, показывать ли её (IGNORE — нет).
                    String type = annotationType(issue.getSeverity()) == null ? null : annotationType(hubSeverity);
                    if (type == null || issue.getOffset() == null || issue.getMessage() == null)
                        continue;
                    // Смещения ошибки — в тексте схемы (строки через \r\n), литерал — через \n.
                    String schemaText = validation.query();
                    int schemaOffset = Math.min(issue.getOffset(), schemaText.length());
                    int length = issue.getLength() != null ? Math.max(1, issue.getLength()) : 1;
                    int offset = QueryBrackets.lineEndingOffset(schemaText, schemaOffset, query);
                    int offsetEnd = QueryBrackets.lineEndingOffset(schemaText,
                        Math.min(schemaOffset + length, schemaText.length()), query);
                    int problemStart = lit.docOffset(offset);
                    int problemEnd = Math.max(problemStart + 1, lit.docOffset(Math.max(offsetEnd, offset + 1)));
                    if (hiddenByBaseline(problemStart))
                        continue;
                    // Позиция уже сдвинута моделью при вводе. Не пересоздаём неизменную
                    // отметку: её удаление и добавление вызывает лишнее обновление маркеров (#1042).
                    QueryNameCandidates candidates = queryNameCandidates(issue, schemaText);
                    QueryProblemAnnotation retained = null;
                    for (QueryProblemAnnotation candidate : previous)
                    {
                        Position current = model.getPosition(candidate);
                        if (current != null && !current.isDeleted()
                            && current.getOffset() == problemStart
                            && current.getLength() == problemEnd - problemStart
                            && type.equals(candidate.getType())
                            && issue.getMessage().equals(candidate.getText())
                            && hubSeverity == candidate.severity
                            && java.util.Objects.equals(candidates, candidate.candidates))
                        {
                            retained = candidate;
                            break;
                        }
                    }
                    if (retained != null)
                    {
                        previous.remove(retained);
                        coverage.ours.add(retained);
                        continue;
                    }
                    // Модель аннотаций сдвигает этот же экземпляр позиции вместе с текстом.
                    Position position = new Position(problemStart, problemEnd - problemStart);
                    QueryProblemAnnotation annotation = new QueryProblemAnnotation(type, issue.getMessage(),
                        hubSeverity, position, candidates);
                    coverage.ours.add(annotation);
                    add.put(annotation, position);
                }
                remove.addAll(previous);
            }
            // Покрытие в видимой области, где литерала-запроса больше нет, снимается.
            boolean hubWasHidden = false;
            for (Coverage coverage : new ArrayList<>(coverages))
            {
                if (matched.contains(coverage))
                    continue;
                if (coverage.range.isDeleted() || coverage.overlaps(visStart, visEnd - visStart))
                    hubWasHidden |= dropCoverage(coverage, remove);
            }
            publishCoverages();
            // Проход проверки модуля после правки мог пройти, пока покрытие ещё стояло.
            if (hubWasHidden)
                requestRevalidation();
            if (!remove.isEmpty() || !add.isEmpty())
            {
                if (model instanceof IAnnotationModelExtension extension)
                    extension.replaceAnnotations(remove.toArray(new Annotation[0]), add);
                else
                {
                    remove.forEach(model::removeAnnotation);
                    add.forEach(model::addAnnotation);
                }
            }
            hideHubUnderCoverage(model, allAnnotations(model));
        }

        /**
         * Снять покрытие: свои отметки — в {@code remove}. Убранные отметки хаба не
         * возвращаются: это отметки проверки модуля, каждый её проход пересоздаёт их, и
         * сохранённые к этому моменту протухли. Актуальные даёт перепроверка модуля.
         *
         * @return под покрытием были убраны отметки хаба — нужна перепроверка
         */
        private boolean dropCoverage(Coverage coverage, List<Annotation> remove)
        {
            coverages.remove(coverage);
            remove.addAll(coverage.ours);
            coverage.ours.clear();
            untrack(coverage.range);
            publishCoverages();
            return coverage.hubHidden.get() > 0;
        }

        /**
         * Перепроверка модуля штатной проверкой редактора: хаб заново поставит актуальные
         * отметки там, где живых больше нет.
         */
        private void requestRevalidation()
        {
            if (document instanceof org.eclipse.xtext.ui.editor.model.XtextDocument xtext)
                xtext.checkAndUpdateAnnotations();
        }

        /** Модель аннотаций документа (маркеры ресурса); отметки хаба живут в ней. */
        private IAnnotationModel documentAnnotationModel()
        {
            try
            {
                return editor.getDocumentProvider() != null
                    ? editor.getDocumentProvider().getAnnotationModel(editor.getEditorInput()) : null;
            }
            catch (RuntimeException e)
            {
                return null;
            }
        }

        /**
         * Живые отметки побеждают только там, где они есть: отметка хаба {@code bsl-ql-hub},
         * задевающая литерал под покрытием, убирается из модели аннотаций редактора. При снятии
         * покрытия актуальные отметки вернёт перепроверка модуля. Маркер ресурса и панель
         * «Проблемы» не трогаются. Флаг {@code markDeleted} не годится: подчёркивание его не учитывает.
         * Только UI.
         */
        private void hideHubUnderCoverage(IAnnotationModel visual, List<Annotation> candidates)
        {
            if (coverages.isEmpty())
                return;
            IAnnotationModel owner = documentAnnotationModel();
            for (Annotation annotation : candidates)
            {
                if (annotation instanceof QueryProblemAnnotation || !isHubAnnotation(annotation))
                    continue;
                Position position = visual.getPosition(annotation);
                if (position == null || position.isDeleted())
                    continue;
                Coverage coverage = null;
                for (Coverage candidate : coverages)
                {
                    if (candidate.overlaps(position.getOffset(), position.getLength()))
                        coverage = candidate;
                }
                if (coverage == null)
                    continue;
                boolean inOwner = owner != null && owner.getPosition(annotation) != null;
                (inOwner ? owner : visual).removeAnnotation(annotation);
                if (visual.getPosition(annotation) == null)
                    coverage.hubHidden.incrementAndGet();
            }
        }

        private final class AnnotationListener implements IAnnotationModelListener, IAnnotationModelListenerExtension
        {
            @Override
            public void modelChanged(IAnnotationModel model)
            {
                // Подробности — в modelChanged(AnnotationModelEvent).
            }

            /**
             * Отметку хаба под покрытием убираем сразу при её появлении: автопроверка
             * пересоздаёт отметки многократно, и ждать следующего прохода значило бы мигание
             * двух разных отметок одной проблемы.
             */
            @Override
            public void modelChanged(AnnotationModelEvent event)
            {
                List<Annotation> candidates = new ArrayList<>();
                for (Annotation annotation : event.getAddedAnnotations())
                {
                    if (!(annotation instanceof QueryProblemAnnotation) && isHubAnnotation(annotation))
                        candidates.add(annotation);
                }
                for (Annotation annotation : event.getChangedAnnotations())
                {
                    if (!(annotation instanceof QueryProblemAnnotation) && isHubAnnotation(annotation))
                        candidates.add(annotation);
                }
                if (candidates.isEmpty())
                    return;
                // Модель меняем не внутри рассылки её же события.
                Display display = Display.getDefault();
                if (display != null && !display.isDisposed())
                    display.asyncExec(() ->
                    {
                        IAnnotationModel visual = viewer.getAnnotationModel();
                        if (visual != null && MARKER_SESSIONS.get(editor) == MarkerSession.this)
                            hideHubUnderCoverage(visual, candidates);
                    });
            }

        }
    }

    private static List<Annotation> allAnnotations(IAnnotationModel model)
    {
        List<Annotation> result = new ArrayList<>();
        for (Iterator<?> it = model.getAnnotationIterator(); it.hasNext();)
        {
            if (it.next() instanceof Annotation annotation)
                result.add(annotation);
        }
        return result;
    }

    private static String annotationType(Severity severity)
    {
        if (severity == null)
            return null;
        return switch (severity)
        {
            case ERROR -> ERROR_TYPE;
            case WARNING -> WARNING_TYPE;
            case INFO -> INFO_TYPE;
            default -> null;
        };
    }

    /**
     * Важность отметки по критичности проверки {@code bsl-ql-hub} в проекте — как
     * {@code CheckExecutor.toDiagnosticSeverity}: блокирующая, критичная, важная — ошибка; незначительная —
     * предупреждение; тривиальная — информация. Проверка не найдена — её штатная «незначительная». UI.
     */
    private static Severity hubSeverity(IProject project)
    {
        try
        {
            ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
            if (checks != null)
            {
                for (var uid : checks.getCheckUidForCheckId(HUB_CHECK_ID, project))
                {
                    var settings = checks.getSettings(uid, project);
                    if (settings == null || settings.getSeverity() == null)
                        continue;
                    return switch (settings.getSeverity())
                    {
                        case BLOCKER, CRITICAL, MAJOR -> Severity.ERROR;
                        case MINOR -> Severity.WARNING;
                        default -> Severity.INFO;
                    };
                }
            }
        }
        catch (RuntimeException e)
        {
            // Нет настроек проекта — критичность по умолчанию.
        }
        return Severity.WARNING;
    }

    private static Pattern projectHubExclusionPattern(IProject project)
    {
        if (project != null)
        {
            ICheckRepository checks = Global.getOsgiService(ICheckRepository.class);
            if (checks != null)
                for (var uid : checks.getCheckUidForCheckId(HUB_CHECK_ID, project))
                    return hubExclusionPattern(checks.getCheckParameters(uid, project));
        }
        return DEFAULT_EXCLUSION_PATTERN;
    }

    private static boolean isHubAnnotation(Annotation annotation)
    {
        String text = annotation.getText();
        if (text == null)
            return false;
        for (String prefix : HUB_PREFIXES)
        {
            if (text.startsWith(prefix))
                return true;
        }
        return false;
    }

    /** Литералы с текстом запроса, задевающие строки {@code top..bottom} (строки документа). */
    private static List<Literal> visibleQueryLiterals(IDocument doc, int top, int bottom)
    {
        List<Literal> result = new ArrayList<>();
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        try
        {
            int last = Math.min(bottom, doc.getNumberOfLines() - 1);
            for (int line = top; line <= last && result.size() < MARKERS_MAX_LITERALS; line++)
            {
                IRegion info = doc.getLineInformation(line);
                String text = doc.get(info.getOffset(), info.getLength());
                String stripped = text.stripLeading();
                if (stripped.startsWith("|")) //$NON-NLS-1$
                {
                    int bar = text.length() - stripped.length();
                    collectLiteral(doc, info.getOffset() + bar + 1, seen, result);
                    // Литерал может закрыться на этой строке, а за ним начаться следующий.
                }
                boolean inString = stripped.startsWith("|"); //$NON-NLS-1$
                int from = inString ? text.length() - stripped.length() + 1 : 0;
                for (int i = from; i < text.length(); i++)
                {
                    char c = text.charAt(i);
                    if (!inString && c == '/' && i + 1 < text.length() && text.charAt(i + 1) == '/')
                        break;
                    if (c != '"')
                        continue;
                    if (!inString)
                    {
                        inString = true;
                        collectLiteral(doc, info.getOffset() + i + 1, seen, result);
                    }
                    else if (i + 1 < text.length() && text.charAt(i + 1) == '"')
                        i++;
                    else
                        inString = false;
                }
            }
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            // Документ изменился во время обхода — следующий проход повторит.
        }
        return result;
    }

    private static void collectLiteral(IDocument doc, int offset, java.util.Set<Integer> seen, List<Literal> result)
    {
        Literal lit = parse(doc, offset, true);
        if (lit != null && seen.add(lit.openQuote) && lit.isQuery())
            result.add(lit);
    }

    private static record ConcatenatedState(String key, LiteralFlags result) {}

    /**
     * Фоновый проход по видимым литералам. {@code excluded} — открывающие кавычки склеенных литералов
     * и фрагментов СтрЗаменить. {@code suppressed} — литералы, подавленные комментарием
     * {@code //@skip-check bsl-ql-hub} (или {@code @skip-all}). {@code validations} — проверки остальных
     * по открывающей кавычке (нет ключа — сбой проверки). {@code fresh} — среди них есть новые, не из кэша.
     */
    private static record LiteralFlags(Set<Integer> excluded, Set<Integer> suppressed,
        Map<Integer, QueryValidation> validations, boolean fresh)
    {
        static final LiteralFlags EMPTY = new LiteralFlags(Set.of(), Set.of(), Map.of(), false);
    }

    /** Литерал, схему которого проверить вне блокировки документа. */
    private static record PendingValidation(int openQuote, com._1c.g5.v8.dt.ql.model.QuerySchema schema,
        BslTempTableSessions.Session session, String text) {}

    /** Опция ресурса QL-СКД, которую хаб выключает перед проверкой ({@code BslQlDelegatingCheck.check}). */
    private static final String DCS_VALIDATION_MODE_OPTION = "DcsValidationModeOption"; //$NON-NLS-1$

    /**
     * Проверка схемы литерала тем же путём, что у {@code bsl-ql-hub}: штатный валидатор ресурса схемы
     * ({@code CheckMode.ALL}, режим СКД выключен) плюс поля временных таблиц менеджера (issue 889).
     * Вне блокировки документа модуля: ввод её не ждёт. Схема — общая штатная, её же может проверять хаб;
     * сбой этого прохода ловится, следующий проход повторит. {@code null} — сбой.
     */
    private static QueryValidation validateSchema(PendingValidation pending)
    {
        try
        {
            if (!(pending.schema().eResource() instanceof XtextResource resource))
            {
                return null;
            }
            BslTempTableSessions.enrichForValidation(resource, pending.session());
            if (resource instanceof com._1c.g5.v8.dt.ql.dcs.resource.QlDcsResource dcs)
                dcs.addOptions(DCS_VALIDATION_MODE_OPTION, Boolean.FALSE);
            List<Issue> nativeIssues = resource.getResourceServiceProvider().getResourceValidator()
                .validate(resource, CheckMode.ALL, CancelIndicator.NullImpl);
            nativeIssues = BslTempTableSessions.filterExternalTableIssues(resource, nativeIssues);
            List<Issue> issues = nativeIssues == null ? new ArrayList<>() : new ArrayList<>(nativeIssues);
            issues.addAll(BslTempTableSessions.validateFields(resource));
            var parsed = resource.getParseResult();
            var root = parsed == null ? null : parsed.getRootNode();
            return new QueryValidation(root == null ? pending.text() : root.getText(), List.copyOf(issues),
                QueryBracketSupport.collect(root), QueryBracketSupport.collectPairs(root));
        }
        catch (RuntimeException | LinkageError e)
        {
            return null;
        }
    }

    /** Код штатной проверки запросов в строковых литералах. */
    static final String HUB_CHECK_ID = "bsl-ql-hub"; //$NON-NLS-1$
    private static final String SKIP_ALL_ID = "@skip-all"; //$NON-NLS-1$

    /**
     * Диапазоны подавления модуля для хаба — тем же штатным расчётом, которым пользуется
     * проверка ({@code BslValidationContributor}): {@code BslSuppressionProvider} из сервисов ресурса.
     * {@code null} — расчёт недоступен. Только под чтением документа.
     */
    private static List<BslSuppressionProvider.BslSuppressionRange> hubSuppressionRanges(XtextResource resource)
    {
        try
        {
            if (resource.getContents().isEmpty() || !(resource.getContents().get(0) instanceof Module module))
                return null;
            BslSuppressionProvider provider = resource.getResourceServiceProvider().get(BslSuppressionProvider.class);
            if (provider == null)
                return null;
            List<BslSuppressionProvider.BslSuppressionRange> result = new ArrayList<>();
            for (var ranges : provider.computeSuppressionRanges(module).values())
            {
                for (var range : ranges)
                {
                    Set<String> ids = range.getCheckIds();
                    if (ids != null && (ids.contains(HUB_CHECK_ID) || ids.contains(SKIP_ALL_ID)))
                        result.add(range);
                }
            }
            return result;
        }
        catch (RuntimeException | LinkageError e)
        {
            return null;
        }
    }

    /**
     * Как {@code BslElementRegionProvider.isSuppressed}: диапазон охватывает строки узла целиком
     * (строки узла — из {@code getTextRegionWithLineInformation}, как там).
     */
    private static boolean isHubSuppressed(StringLiteral literal,
        List<BslSuppressionProvider.BslSuppressionRange> ranges)
    {
        if (ranges == null || ranges.isEmpty())
            return false;
        var node = NodeModelUtils.findActualNodeFor(literal);
        if (node == null)
            return false;
        var region = node.getTextRegionWithLineInformation();
        int first = region.getLineNumber();
        int last = region.getEndLineNumber();
        for (var range : ranges)
        {
            if (range.getStartLine() <= first && range.getEndLine() >= last)
                return true;
        }
        return false;
    }

    /**
     * Скобки не создают узла в BSL AST: родитель литерала сразу содержит операцию «+».
     * Ждёт блокировку документа — только вне UI-потока. {@code bounds} — пары открывающей и
     * закрывающей кавычки.
     */
    private static LiteralFlags concatenatedLiterals(IDocument document, int[][] bounds, IProject project,
        Pattern exclusionPattern, IProgressMonitor monitor)
    {
        if (!(document instanceof XtextDocument xtext))
            return null;
        Map<Integer, QueryValidation> validations = new HashMap<>();
        List<PendingValidation> pending = new ArrayList<>();
        // Под чтением модуля — только дешёвое: литерал, временные таблицы, готовая штатная схема.
        // Проверка схем — после, вне блокировки: ввод не ждёт её.
        // Удерживаем ресурс и правило синхронизации: обход временных таблиц читает всё дерево.
        CancelIndicator cancellation = monitor::isCanceled;
        String trace = Thread.currentThread().getName();
        LiteralFlags flags = ContentAssistSessionReloader.readOnlyPeekAstLowPriority(xtext, monitor, resource -> BslNodeLookup.read(state ->
        {
            if (resource == null || !ContentAssistSessionReloader.isModelCurrent(document))
                return null;
            Set<Integer> result = new HashSet<>();
            Set<Integer> suppressed = new HashSet<>();
            List<BslSuppressionProvider.BslSuppressionRange> suppressionRanges = hubSuppressionRanges(resource);
            EObjectAtOffsetHelper helper = new EObjectAtOffsetHelper();
            for (int[] literal : bounds)
            {
                if (monitor.isCanceled())
                    return null;
                int openQuote = literal[0];
                int closeQuote = literal[1];
                String literalTrace = trace + " offset=" + openQuote; //$NON-NLS-1$
                EObject object = BslNodeLookup.containedAt(helper, resource, openQuote + 1);
                StringLiteral model = EcoreUtil2.getContainerOfType(object, StringLiteral.class);
                var nodes = model == null ? List.<org.eclipse.xtext.nodemodel.INode>of()
                    : NodeModelUtils.findNodesForFeature(model, BslPackage.Literals.STRING_LITERAL__LINES);
                // Не применять результат AST, который ещё соответствует прежнему тексту.
                // Узел самого объекта может включать окружающие скобки; нужны узлы строк.
                if (nodes.isEmpty() || nodes.get(0).getOffset() != openQuote
                    || closeQuote >= 0 && nodes.get(nodes.size() - 1).getEndOffset() != closeQuote + 1)
                    return null;
                if (shouldSkipLiteralValidation(model) || !canValidateQueryText(model.lines(false), exclusionPattern))
                    result.add(openQuote);
                else if (isHubSuppressed(model, suppressionRanges))
                    suppressed.add(openQuote);
                else
                {
                    // Проверяются все видимые запросы, а не только метод под кареткой.
                    BslTempTableSessions.Session computed = BslTempTableSessions.compute(model, cancellation);
                    BslTempTableSessions.Session session = computed != null ? computed : BslTempTableSessions.EMPTY;
                    if (project == null)
                        continue;
                    String text = new DefaultStringLiteralTextProvider(model).getText();
                    QueryValidation cached = ISSUES_CACHE.get(validationKey(project, session, text));
                    if (cached != null)
                        validations.put(openQuote, cached);
                    else
                    {
                        com._1c.g5.v8.dt.ql.model.QuerySchema schema =
                            BslQueryResultTypes.literalSchema(model, cancellation);
                        if (schema != null)
                            pending.add(new PendingValidation(openQuote, schema, session, text));
                    }
                }
            }
            // Публикует готовые сеансы из кэша без дополнительного расчёта методов.
            BslTempTableSessions.refreshDocument(document, resource, new int[0], cancellation);
            return new LiteralFlags(result, suppressed, Map.of(), false);
        }, resource));
        if (flags == null)
            return null;
        for (PendingValidation item : pending)
        {
            if (monitor.isCanceled())
                return null;
            QueryValidation validation = validateSchema(item);
            if (validation == null)
                continue;
            ISSUES_CACHE.put(validationKey(project, item.session(), item.text()), validation);
            validations.put(item.openQuote(), validation);
        }
        return new LiteralFlags(flags.excluded(), flags.suppressed(), Map.copyOf(validations), !pending.isEmpty());
    }

    /** Ключ кэша проверки: проект, временные таблицы менеджера и текст запроса без различия переводов строк. */
    private static String validationKey(IProject project, BslTempTableSessions.Session session, String text)
    {
        return project.getName() + '\n' + session.fingerprint() + '\n' + text.replace("\r\n", "\n"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Проверка текста запроса штатным валидатором языка запросов; {@code null} — сбой. Только UI. */
    private static QueryValidation validate(IProject project, String query, BslTempTableSessions.Session tempTables)
    {
        try
        {
            QlEditor editor = hiddenEditor(project);
            EmbeddedEditor embedded = editor.getEmbeddedQlEditor();
            prepareHidden(editor, query, tempTables, true);
            return embedded.getDocument().readOnly(resource ->
            {
                if (resource == null)
                    return null;
                IResourceValidator validator = resource.getResourceServiceProvider().getResourceValidator();
                List<Issue> nativeIssues = validator.validate(resource, CheckMode.NORMAL_AND_FAST, CancelIndicator.NullImpl);
                nativeIssues = BslTempTableSessions.filterExternalTableIssues(resource, nativeIssues);
                List<Issue> issues = nativeIssues == null ? new ArrayList<>() : new ArrayList<>(nativeIssues);
                issues.addAll(BslTempTableSessions.validateFields(resource));
                var parsed = resource.getParseResult();
                return new QueryValidation(parsed == null ? query : parsed.getRootNode().getText(),
                    List.copyOf(issues),
                    QueryBracketSupport.collect(parsed == null ? null : parsed.getRootNode()),
                    QueryBracketSupport.collectPairs(parsed == null ? null : parsed.getRootNode()));
            });
        }
        catch (Exception | LinkageError e)
        {
            return null;
        }
    }
}
