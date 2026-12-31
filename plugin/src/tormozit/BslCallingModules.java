package tormozit;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;

/** Раздел «Вызывающие модули»: общий разбор для Ctrl+наведения и расчёта типов параметров. */
final class BslCallingModules
{
    static final String TITLE = "Вызывающие модули:";
    private static final Pattern MODULE_NAME = Pattern.compile(
        "[\\p{L}_][\\p{L}\\p{N}_]*(?:\\.[\\p{L}_][\\p{L}\\p{N}_]*)*");
    private static final java.util.Map<URI, List<IFile>> DEPENDENCIES = new java.util.concurrent.ConcurrentHashMap<>();
    private record ReadyTypes(String stamp, List<List<com._1c.g5.v8.dt.mcore.TypeItem>> parameters,
        List<String> shapes, List<List<CallSource>> sources) {}

    record CallSource(URI argument, int offset, int length, int line, URI callerMethodUri, String callerMethod,
        String argumentText, String argumentType)
    {
        static CallSource of(Invocation call, Expression argument, String type)
        {
            var argumentNode = argument == null ? null : NodeModelUtils.findActualNodeFor(argument);
            if (argumentNode == null || argumentNode.getLength() == 0)
                return null;
            Method caller = EcoreUtil2.getContainerOfType(call, Method.class);
            String text = argumentNode.getText().strip().replaceAll("\\R\\h*", " ");
            return new CallSource(org.eclipse.emf.ecore.util.EcoreUtil.getURI(argument),
                argumentNode.getOffset(), argumentNode.getLength(), argumentNode.getStartLine(),
                caller == null ? null : org.eclipse.emf.ecore.util.EcoreUtil.getURI(caller),
                caller == null ? null : caller.getName(), text, type);
        }
    }

    record CallSources(URI target, String stamp, int index, List<List<CallSource>> parameters)
    {
        List<CallSource> forParameter()
        {
            return index < parameters.size() ? parameters.get(index) : List.of();
        }

        boolean isCurrent()
        {
            String currentStamp = typesStamp(target);
            return java.util.Objects.equals(stamp, currentStamp)
                && parameters.equals(sourcesAt(target, currentStamp));
        }
    }
    private static final java.util.Map<URI, ReadyTypes> READY_TYPES = new java.util.concurrent.ConcurrentHashMap<>();

    private BslCallingModules() {}

    static List<String> names(Method method)
    {
        if (!(method.eResource() instanceof XtextResource resource))
            return List.of();
        var provider = resource.getResourceServiceProvider().get(BslMultiLineCommentDocumentationProvider.class);
        return names(provider.getCommentLines(method));
    }

    static List<String> names(List<String> lines)
    {
        Set<String> seen = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        List<String> result = new ArrayList<>();
        boolean section = false;
        for (String line : lines)
        {
            String text = content(line);
            if (text.equalsIgnoreCase(TITLE))
            {
                section = true;
                continue;
            }
            if (!section || text.isEmpty())
                continue;
            if (!MODULE_NAME.matcher(text).matches())
                section = false;
            else if (seen.add(text))
                result.add(text);
        }
        return result;
    }

    private static String content(String line)
    {
        String text = line.strip();
        return text.startsWith("//") ? text.substring(2).strip() : text;
    }

    static boolean hasKnownType(List<TypeItem> types)
    {
        return types != null && types.stream().map(McoreUtil::getTypeName)
            .anyMatch(type -> type != null && !"Undefined".equals(type) && !"Arbitrary".equals(type));
    }

    /** Тот же расчёт, что у подсказки параметра, с обработкой уже указанных вызывающих модулей. */
    static boolean canAdd(Method method, List<Integer> knownArguments, Consumer<EObject> observe)
    {
        Module module = EcoreUtil2.getContainerOfType(method, Module.class);
        if (module == null)
            return false;
        var parameters = method.getFormalParams();
        var statements = method.getStatements();
        var firstStatement = statements.isEmpty() ? null : NodeModelUtils.findActualNodeFor(statements.get(0));
        Environments environments = method.environments() == null ? Environments.ALL : method.environments();
        var session = new BslStructureInsertCommentTypes.InteractiveTypesSession(
            module, () -> Thread.currentThread().isInterrupted(), observe);
        try (var scope = session.open())
        {
            for (int index : knownArguments)
            {
                BslNodeLookup.checkCanceled();
                if (index >= parameters.size())
                    continue;
                var parameter = parameters.get(index);
                var declaration = NodeModelUtils.findActualNodeFor(parameter);
                int offset = firstStatement != null ? firstStatement.getOffset()
                    : declaration == null ? -1 : declaration.getEndOffset();
                List<TypeItem> types = BslStructureInsertCommentTypes.interactiveVariableTypes(
                    parameter, offset, environments);
                boolean known = hasKnownType(types);
                Global.tempLog("bsl-add-calling-module", "method=" + method.getName() + " parameter=" + parameter.getName()
                    + " types=" + (types == null ? List.of() : types.stream().map(McoreUtil::getTypeName).toList())
                    + " known=" + known);
                if (!known)
                    return true;
            }
        }
        return false;
    }

    /** Общий модуль — короткое имя; остальные — однозначное полное имя с видом модуля. */
    static String moduleName(IFile file)
    {
        if (file == null)
            return null;
        GetRef.ModuleRef ref = GetRef.pathToModuleRef(file.getProjectRelativePath().toPortableString());
        if (ref == null)
            return null;
        String name = ref.modulePath;
        if (name.startsWith("ОбщийМодуль.") && name.endsWith(".Модуль"))
            name = name.substring("ОбщийМодуль.".length(), name.length() - ".Модуль".length());
        else if (name.endsWith(".Форма"))
        {
            name = GetRef.stripLowValueModuleSuffix(name);
        }
        return ref.extensionName == null ? name : null;
    }

    /** Точный поиск по тому же преобразованию путей, которым команда записала имя модуля. */
    static List<IFile> files(Method method, List<String> names)
    {
        IFile target = ForeignModuleModel.fileOf(method.eResource().getURI());
        if (target == null || names.isEmpty())
            return List.of();
        Set<String> wanted = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        wanted.addAll(names);
        List<IFile> result = new ArrayList<>();
        try
        {
            var src = target.getProject().getFolder("src");
            if (src.exists())
                src.accept(proxy -> {
                    BslNodeLookup.checkCanceled();
                    if (proxy.getType() == IResource.FILE && proxy.getName().endsWith(".bsl"))
                    {
                        IFile file = (IFile)proxy.requestResource();
                        String name = moduleName(file);
                        if (name != null && wanted.contains(name) && !file.equals(target))
                            result.add(file);
                    }
                    return true;
                }, IResource.NONE);
        }
        catch (CoreException error)
        {
        }
        DEPENDENCIES.compute(method.eResource().getURI().trimFragment(), (uri, previous) -> {
            List<IFile> all = new ArrayList<>(previous == null ? List.of() : previous);
            for (IFile file : result)
                if (!all.contains(file))
                    all.add(file);
            return List.copyOf(all);
        });
        return result;
    }

    /** Проверка кэша читает только известные зависимости, без обхода проекта и расчёта модели. */
    static String dependencyStamp(URI module)
    {
        StringBuilder result = new StringBuilder();
        for (IFile file : DEPENDENCIES.getOrDefault(module.trimFragment(), List.of()))
        {
            var buffer = org.eclipse.core.filebuffers.FileBuffers.getTextFileBufferManager()
                .getTextFileBuffer(file.getFullPath(), org.eclipse.core.filebuffers.LocationKind.IFILE);
            var document = buffer != null && buffer.getDocument() instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument live
                ? live : null;
            result.append('|').append(file.getFullPath()).append('=').append(ForeignModuleModel.stamp(file, document));
        }
        return result.toString();
    }

    static String typesStamp(Method method)
    {
        return typesStamp(method.eResource().getURI());
    }

    private static String typesStamp(URI target)
    {
        URI uri = target.trimFragment();
        IFile file = ForeignModuleModel.fileOf(uri);
        if (file == null)
            return null;
        var buffer = org.eclipse.core.filebuffers.FileBuffers.getTextFileBufferManager()
            .getTextFileBuffer(file.getFullPath(), org.eclipse.core.filebuffers.LocationKind.IFILE);
        var document = buffer != null && buffer.getDocument() instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument live
            ? live : null;
        return ForeignModuleModel.stamp(file, document) + dependencyStamp(uri);
    }

    /** Не ждёт модель и не загружает модули. Запрос недостающих данных уходит отдельному заданию. */
    static List<com._1c.g5.v8.dt.mcore.TypeItem> readyTypes(Method method, int index)
    {
        if (names(method).isEmpty())
            return List.of();
        URI target = org.eclipse.emf.ecore.util.EcoreUtil.getURI(method);
        ReadyTypes ready = READY_TYPES.get(target);
        String stamp = typesStamp(method);
        if (ready != null && ready.stamp().equals(stamp) && index < ready.parameters().size())
            return copyTypes(ready.parameters().get(index));
        if (BslStructureInsertCommentTypes.awaitCallingModuleTypesForMembers(target))
        {
            // Публикация могла завершиться между чтением кэша и подпиской списка.
            ReadyTypes published = READY_TYPES.get(target);
            if (published != ready && published != null && published.stamp().equals(typesStamp(method))
                && index < published.parameters().size())
                return copyTypes(published.parameters().get(index));
        }
        ParamHintHtmlModifier.expectedParameterTypes(method, method.getFormalParams().get(index).getName());
        return List.of();
    }

    static CallSources callSources(Method method, int index, boolean requestIfMissing)
    {
        if (names(method).isEmpty())
            return null;
        URI target = org.eclipse.emf.ecore.util.EcoreUtil.getURI(method);
        String stamp = typesStamp(method);
        List<List<CallSource>> sources = sourcesAt(target, stamp);
        if (requestIfMissing && sources.isEmpty())
            ParamHintHtmlModifier.expectedParameterTypes(method, method.getFormalParams().get(index).getName());
        return new CallSources(target, stamp, index, sources);
    }

    private static List<List<CallSource>> sourcesAt(URI target, String stamp)
    {
        ReadyTypes ready = READY_TYPES.get(target);
        return ready != null && ready.stamp().equals(stamp) ? ready.sources() : List.of();
    }

    static void rememberTypes(Method method, String stamp, List<List<TypeItem>> parameters,
        List<List<CallSource>> sources)
    {
        URI target = org.eclipse.emf.ecore.util.EcoreUtil.getURI(method);
        var typeShape = BslDocCommentComputedTypes.typeShapeSignatureReader();
        var published = new ReadyTypes(stamp, parameters.stream().map(BslCallingModules::copyTypes).toList(),
            parameters.stream().map(typeShape).toList(), sources.stream().map(List::copyOf).toList());
        String currentStamp = typesStamp(method);
        if (stamp == null || !stamp.equals(currentStamp))
            return;

        ReadyTypes previous = READY_TYPES.put(target, published);
        if (previous == null || !stamp.equals(previous.stamp()) || !published.sources().equals(previous.sources()))
            BslEditorHyperlinkHook.callingModuleTypesReady(target);
        boolean changed = previous == null || !stamp.equals(previous.stamp()) || !published.shapes().equals(previous.shapes());
        if (!changed)
            return;

        // Повторный показ должен заново рассчитать выражения, запомнившие типы до публикации.
        FunctionReturnTypes.invalidatePublishedReturnContext(target.trimFragment());
        BslExpressionDetails.callingModuleTypesReady(target);
        SmartContentAssistProcessor.callingModuleTypesReady(target);
    }

    /** Свободные структурные типы копируются; типы ресурсов сохраняются ссылками, как в memo комментариев. */
    private static List<com._1c.g5.v8.dt.mcore.TypeItem> copyTypes(List<com._1c.g5.v8.dt.mcore.TypeItem> types)
    {
        List<com._1c.g5.v8.dt.mcore.TypeItem> result = new ArrayList<>();
        for (var type : types)
        {
            if (type.eResource() == null)
                result.add(EcoreUtil2.cloneWithProxies(type));
            else
            {
                var proxy = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createType();
                ((org.eclipse.emf.ecore.InternalEObject)proxy).eSetProxyURI(org.eclipse.emf.ecore.util.EcoreUtil.getURI(type));
                result.add(proxy);
            }
        }
        return List.copyOf(result);
    }

    record Edit(int offset, String text) {}

    /** Планируется по актуальному документу цели, не по модели, сохранённой при наведении. */
    static Edit addition(Method method, IDocument document, String moduleName) throws BadLocationException
    {
        if (names(method).stream().anyMatch(moduleName::equalsIgnoreCase))
        {
            return null;
        }
        XtextResource resource = (XtextResource)method.eResource();
        var provider = resource.getResourceServiceProvider().get(BslMultiLineCommentDocumentationProvider.class);
        var nodes = provider.getDocumentationNodes(method);
        int methodOffset = NodeModelUtils.findActualNodeFor(method).getOffset();
        int methodLine = document.getLineOfOffset(methodOffset);
        var line = document.getLineInformation(methodLine);
        String indent = document.get(line.getOffset(), methodOffset - line.getOffset());
        if (!indent.isBlank())
            return null;
        String delimiter = document.getLineDelimiter(methodLine);
        if (delimiter == null)
            delimiter = document.getNumberOfLines() > 1 ? document.getLineDelimiter(0) : "\r\n";
        int last = -1;
        boolean section = false;
        for (var node : nodes)
        {
            int index = document.getLineOfOffset(node.getOffset());
            String text = content(node.getText());
            if (text.equalsIgnoreCase(TITLE))
            {
                section = true;
                last = index;
            }
            else if (section && (text.isEmpty() || MODULE_NAME.matcher(text).matches()))
                last = index;
            else
                section = false;
        }
        String moduleLine = indent + "//  " + moduleName;
        if (last >= 0)
        {
            var tail = document.getLineInformation(last);
            return new Edit(tail.getOffset() + tail.getLength(), delimiter + moduleLine);
        }
        return new Edit(line.getOffset(), indent + "// " + TITLE + delimiter + moduleLine + delimiter);
    }

    /** Сопоставление экземпляров AST разных ResourceSet — имя метода и URI модуля. */
    static boolean sameMethod(org.eclipse.emf.ecore.EObject feature, Method target)
    {
        URI source = feature instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMethod exported
            ? exported.getSourceUri() : feature instanceof Method method
                ? org.eclipse.emf.ecore.util.EcoreUtil.getURI(method) : null;
        String name = feature instanceof com._1c.g5.v8.dt.mcore.Method method ? method.getName()
            : feature instanceof Method method ? method.getName() : null;
        if (name == null || !name.equalsIgnoreCase(target.getName()))
            return false;
        URI targetModule = target.eResource().getURI().trimFragment();
        return source != null && source.trimFragment().equals(targetModule);
    }
}
