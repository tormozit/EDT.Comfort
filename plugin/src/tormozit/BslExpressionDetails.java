package tormozit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.internal.text.html.HTMLPrinter;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.swt.widgets.Display;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.hover.html.XtextBrowserInformationControlInput;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;

import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FantomVariableOccurrence;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.ProposalElement;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.resource.BslEventsService;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.lcore.util.CaseInsensitiveString;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.EventSubscription;

/** Разделы описания выражения для обеих подсказок. Расчёт никогда не выполняется в потоке показа. */
final class BslExpressionDetails
{
    private static final String MARK = "data-comfort-expression-details"; //$NON-NLS-1$
    private static final String SUBSCRIPTION_MARK = "data-comfort-subscription-handlers"; //$NON-NLS-1$
    private static final Pattern HEADING = Pattern.compile(
        "(?is)<div\\b[^>]*\\bclass\\s*=\\s*['\"][^'\"]*\\b(?:infocontrol-heading|contentassist-heading-content)\\b[^'\"]*['\"][^>]*>"); //$NON-NLS-1$
    private static final Map<Object, Request> REQUESTS = Collections.synchronizedMap(new WeakHashMap<>());

    private BslExpressionDetails() {}

    static boolean hasRequests()
    {
        return !REQUESTS.isEmpty();
    }

    private record Details(String type, String footer, String subscriptions)
    {
        boolean isEmpty() { return type.isEmpty() && footer.isEmpty() && subscriptions.isEmpty(); }
    }

    private record HandlerTarget(URI moduleUri, String methodName) {}

    private static final class Request
    {
        final Object index;
        final long stamp;
        final java.lang.ref.WeakReference<IXtextDocument> document;
        final java.lang.ref.WeakReference<ITextViewer> viewer;
        final java.lang.ref.WeakReference<EObject> member;
        final int offset;
        final Set<org.eclipse.emf.common.util.URI> callingTargets = java.util.concurrent.ConcurrentHashMap.newKeySet();
        volatile Details details = new Details("", "", ""); //$NON-NLS-1$
        volatile String preview = ""; //$NON-NLS-1$

        Request(Object index, long stamp, IXtextDocument document, ITextViewer viewer, EObject member, int offset)
        {
            this.index = index;
            this.stamp = stamp;
            this.document = new java.lang.ref.WeakReference<>(document);
            this.viewer = new java.lang.ref.WeakReference<>(viewer);
            this.member = new java.lang.ref.WeakReference<>(member);
            this.offset = offset;
        }
    }

    static void request(Object input, EObject member, ITextViewer viewer, int offset)
    {
        request(input, member, viewer, offset, false);
    }

    private static void request(Object input, EObject member, ITextViewer viewer, int offset, boolean refresh)
    {
        if (!IrBslHoverHtml.isBslBrowserInput(input) || viewer == null
            || !(viewer.getDocument() instanceof IXtextDocument document))
            return;
        Object index = Global.invoke(input, "getIndex"); //$NON-NLS-1$
        long stamp = stamp(document);
        EObject previewMember = member != null ? member
            : input instanceof XtextBrowserInformationControlInput browser ? browser.getElement() : null;
        Request request;
        synchronized (REQUESTS)
        {
            Request old = REQUESTS.get(input);
            boolean samePage = old != null && old.stamp == stamp && java.util.Objects.equals(old.index, index);
            if (!refresh && samePage)
                return;
            request = new Request(index, stamp, document, viewer, member, offset);
            if (samePage)
                request.preview = old.preview;
            REQUESTS.put(input, request);
        }
        if (request.preview.isEmpty())
            request.preview = BslValuePreview.reservedSpace(previewMember);
        Display display = viewer.getTextWidget().getDisplay();
        Job job = new Job("Comfort: индексы и подсказка выражения") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                try
                {
                    // Готовый тип влияет только на предварительное резервирование места.
                    if (!monitor.isCanceled() && REQUESTS.get(input) == request)
                    {
                        BslValuePreview.Target target = ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
                            if (stamp(document) != stamp)
                                return null;
                            BslValuePreview.Selection preview = BslValuePreview.select(resource, previewMember, offset);
                            return preview == null ? null : BslValuePreview.prepare(resource, preview);
                        });
                        String rendered = BslValuePreview.render(target);
                        if (!rendered.isEmpty() && !rendered.equals(request.preview)
                            && stamp(document) == stamp && REQUESTS.get(input) == request
                            && !monitor.isCanceled() && !display.isDisposed())
                        {
                            request.preview = rendered;
                            display.asyncExec(() -> {
                                if (stamp(document) == stamp && REQUESTS.get(input) == request)
                                    IrBslHoverHtml.refreshExpressionDetails(input);
                            });
                        }
                    }
                }
                catch (RuntimeException | LinkageError ignored)
                {
                    // Ошибка образца не прерывает подготовку остальных сведений.
                }
                try (BslStructureInsertCommentTypes.InteractiveTypesScope ignored =
                    BslStructureInsertCommentTypes.interactiveTypes(() -> monitor.isCanceled() || stamp(document) != stamp))
                {
                    Set<HandlerTarget> targets = new LinkedHashSet<>();
                    Details details = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                        stamp(document) == stamp ? describe(resource, member, offset, request, targets) : null);
                    if (details == null || stamp(document) != stamp || REQUESTS.get(input) != request)
                        return Status.OK_STATUS;
                    String subscriptions = subscriptionLinks(document, viewer, targets, monitor);
                    if (monitor.isCanceled() || stamp(document) != stamp || REQUESTS.get(input) != request)
                        return Status.OK_STATUS;
                    details = new Details(details.type(), details.footer(), subscriptions);
                    request.details = details;
                    if (!details.isEmpty() && !display.isDisposed())
                        display.asyncExec(() -> {
                            if (stamp(document) == stamp && REQUESTS.get(input) == request)
                                IrBslHoverHtml.refreshExpressionDetails(input);
                        });
                }
                catch (org.eclipse.core.runtime.OperationCanceledException canceled)
                {
                    return Status.CANCEL_STATUS;
                }
                catch (Throwable failure)
                {
                }
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.schedule();
    }

    /** Готовые типы повторно оформляют тот же экземпляр обеих подсказок, без ожидания расчёта. */
    static void callingModuleTypesReady(org.eclipse.emf.common.util.URI target)
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(() -> {
            Map<Object, Request> requests;
            synchronized (REQUESTS)
            {
                requests = new java.util.LinkedHashMap<>(REQUESTS);
            }
            for (var entry : requests.entrySet())
            {
                Object input = entry.getKey();
                Request previous = entry.getValue();
                ITextViewer viewer = previous.viewer.get();
                IXtextDocument document = previous.document.get();
                if (input == null || !previous.callingTargets.contains(target)
                    || viewer == null || viewer.getTextWidget() == null || viewer.getTextWidget().isDisposed()
                    || document == null || stamp(document) != previous.stamp || REQUESTS.get(input) != previous
                    || !java.util.Objects.equals(previous.index, Global.invoke(input, "getIndex")))
                    continue;
                request(input, previous.member.get(), viewer, previous.offset, true);
            }
        });
    }

    private static long stamp(IXtextDocument document)
    {
        return ((IDocumentExtension4)document).getModificationStamp();
    }

    /** Вызывается после остальных оформителей, поэтому фоновый результат ими не затирается. */
    static String append(Object input, String html)
    {
        Request request = REQUESTS.get(input);
        IXtextDocument document = request == null ? null : request.document.get();
        Object currentIndex = Global.invoke(input, "getIndex"); //$NON-NLS-1$
        if (request == null || (request.details.isEmpty() && request.preview.isEmpty())
            || document == null || stamp(document) != request.stamp
            || !java.util.Objects.equals(request.index, currentIndex)) //$NON-NLS-1$
            return html;
        if (html == null)
            html = IrBslHoverHtml.readHtml(input);
        if (html == null)
            return html;
        html = BslValuePreview.insert(html, request.preview);
        Details details = request.details;
        if (!details.subscriptions().isEmpty() && !html.contains(SUBSCRIPTION_MARK))
            html = insertSubscriptionLinks(html, details.subscriptions());
        if (html.contains(MARK))
            return html;
        if (!details.type().isEmpty())
            html = withComputedType(html, details.type());
        if (details.footer().isEmpty())
            return html;
        String block = "<div " + MARK + ">" + details.footer() + "</div>"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        int end = html.toLowerCase(java.util.Locale.ROOT).lastIndexOf("</body>"); //$NON-NLS-1$
        return end < 0 ? html + block : html.substring(0, end) + block + html.substring(end);
    }

    private static String insertSubscriptionLinks(String html, String links)
    {
        String block = "<div " + SUBSCRIPTION_MARK + ">Обработчик для: " + links + "</div>"; //$NON-NLS-1$
        int insert = html.indexOf("<div class=\"hover-content\">"); //$NON-NLS-1$
        if (insert < 0)
        {
            var heading = HEADING.matcher(html);
            int end = heading.find() ? html.indexOf("</div>", heading.end()) : -1; //$NON-NLS-1$
            insert = end < 0 ? html.lastIndexOf("</body>") : end + "</div>".length(); //$NON-NLS-1$
        }
        String result = insert < 0 ? html + block : html.substring(0, insert) + block + html.substring(insert);
        return MetadataTypeMenu.style(result);
    }

    /** Одна разметка типа для обеих подсказок: штатный префикс перед именем члена. */
    private static String withComputedType(String html, String typeHtml)
    {
        String type = "<div " + MARK + "-type><b>Тип</b>: " + typeHtml + "</div>";
        // Те же заголовки EDT, что использует IrBslHoverHtml.findHeadingTextInsertOffset.
        var heading = HEADING.matcher(html);
        int insert = -1;
        int prefixStart = -1;
        int prefixEnd = -1;
        if (heading.find())
        {
            int end = html.toLowerCase(java.util.Locale.ROOT).indexOf("</div>", heading.end());
            if (end >= 0)
            {
                insert = end + "</div>".length();
                // PageUtil.generatePrefixTypesString обрамляет тип в &lt;…&gt;.
                // Меняем этот префикс, сохраняя заголовок, сноски и описание EDT.
                prefixStart = html.indexOf("&lt;", heading.end());
                if (prefixStart >= 0 && prefixStart < end)
                {
                    int depth = 1;
                    int cursor = prefixStart + "&lt;".length();
                    while (cursor < end && depth > 0)
                    {
                        int open = html.indexOf("&lt;", cursor);
                        int close = html.indexOf("&gt;", cursor);
                        if (close < 0 || close >= end)
                            break;
                        if (open >= 0 && open < close)
                        {
                            depth++;
                            cursor = open + "&lt;".length();
                        }
                        else
                        {
                            depth--;
                            cursor = close + "&gt;".length();
                            if (depth == 0)
                                prefixEnd = cursor;
                        }
                    }
                }
            }
        }
        if (prefixEnd < 0 && insert >= 0)
        {
            var title = java.util.regex.Pattern.compile(
                "(?is)<span\\b[^>]*\\bclass\\s*=\\s*['\"][^'\"]*\\btitle\\b[^'\"]*['\"][^>]*>")
                .matcher(html);
            if (title.find(heading.end()) && title.start() < insert)
            {
                prefixStart = title.start();
                prefixEnd = prefixStart;
            }
        }
        if (insert < 0)
        {
            int body = html.toLowerCase(java.util.Locale.ROOT).indexOf("<body");
            insert = body < 0 ? 0 : html.indexOf('>', body) + 1;
        }
        if (prefixEnd >= 0)
        {
            html = html.substring(0, prefixStart) + "<span " + MARK + "-type>" + typeHtml
                + "</span>" + (prefixStart == prefixEnd ? " " : "") + html.substring(prefixEnd);
        }
        else
        {
            html = html.substring(0, insert) + type + html.substring(insert);
        }
        return html;
    }

    /** Расчёт выражения для фоновых сведений в подсказках и в результатах поиска. */
    static List<TypeItem> expressionTypes(Expression expression, XtextResource resource,
        Environments environments, int offset)
    {
        List<TypeItem> types = BslStructureInsertCommentTypes.interactiveTypesActive()
            ? BslStructureInsertCommentTypes.interactiveExpressionTypes(expression, environments)
            : resource.getResourceServiceProvider().get(TypesComputer.class).computeTypes(expression, environments);
        return offset < 0 ? types : BslStructureInsertCommentTypes.narrowAtOffset(types, resource, offset);
    }

    private static Details describe(XtextResource resource, EObject member, int offset, Request request,
        Set<HandlerTarget> targets)
    {
        if (resource == null || resource.getContents().isEmpty())
            return null;
        if (offset >= 0)
        {
            EObject object = BslNodeLookup.resolveContainedElementAt(resource, offset);
            member = object;
            for (EObject current = object; current != null; current = current.eContainer())
                if (current instanceof Expression)
                {
                    member = current;
                    break;
                }
        }
        List<? extends EObject> members = member instanceof ProposalElement proposal ? proposal.getList()
            : member == null ? List.of() : List.of(member);
        Set<String> indexes = new LinkedHashSet<>();
        Set<String> hints = new LinkedHashSet<>();
        List<TypeItem> describedTypes = new ArrayList<>();
        for (EObject object : members)
        {
            collectHandlerTargets(object, resource, targets);
            int position = offset;
            if (object instanceof FantomVariableOccurrence occurrence)
            {
                position = occurrence.getOffset();
                object = occurrence.getVariable();
            }
            Method method = EcoreUtil2.getContainerOfType(object, Method.class);
            if (method != null && !BslCallingModules.names(method).isEmpty())
                request.callingTargets.add(EcoreUtil.getURI(method));
            Environments environments = method == null ? Environments.ALL : method.environments();
            if (position < 0)
                position = start(object);
            // При наведении на имя функции узел имени — часть вызова; описываем его результат.
            if (object.eContainer() instanceof Invocation call && call.getMethodAccess() == object)
                object = call;
            Property property = object instanceof Property value ? value : property(object, resource);
            if (property != null)
            {
                String hint = metadataHint(property, resource);
                if (hint != null && !hint.isBlank())
                    hints.add(hint);
            }
            List<TypeItem> types;
            if (object instanceof Expression expression
                && (BslStructureInsertCommentTypes.interactiveTypesActive() || property == null))
            {
                types = expressionTypes(expression, resource, environments, offset >= 0 ? position : -1);
            }
            else
            {
                if (object instanceof Variable variable)
                    types = TypeSystemUtil.getVariableTypesAtOffset(variable, position, environments);
                else if (property != null)
                    types = BslStructureInsertCommentTypes.interactivePropertyTypes(property,
                        resource.getContents().get(0), environments);
                else
                    types = List.of();
                // Тип обращения внутри ветки ТипЗнч(): готовый тип переменной приходит без сужения.
                if (offset >= 0)
                    types = BslStructureInsertCommentTypes.narrowAtOffset(types, resource, position);
            }
            if (types != null)
                describedTypes.addAll(types);
            if (types != null && types.stream().anyMatch(type -> "ValueTable".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                indexes.addAll(new Indexes(environments).collect(object, position));
        }
        StringBuilder html = new StringBuilder();
        // Типы состояния EDT и интерактивного расчёта приходят прокси из другого ResourceSet.
        // Без разрешения typeItemsHtml не видит имён и подсказка остаётся со штатным типом.
        List<TypeItem> resolvedTypes = new ArrayList<>();
        for (TypeItem item : describedTypes)
            resolvedTypes.add(ForeignModuleModel.resolveForHint(item, resource) instanceof TypeItem resolved ? resolved : item);
        String typeHtml = BslExpectedTypePremiums.typeItemsHtml(resource, resolvedTypes);
        String type = typeHtml == null || typeHtml.isBlank() ? "" : typeHtml;
        if (!indexes.isEmpty())
            attribute(html, "Индексы", String.join(" ", indexes.stream().map(value -> "[" + value + "]").toList())); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        if (!hints.isEmpty())
            attribute(html, "Подсказка", String.join("\n", hints)); //$NON-NLS-1$ //$NON-NLS-2$
        return new Details(type, html.toString(), ""); //$NON-NLS-1$
    }

    private static void collectHandlerTargets(EObject object, XtextResource context, Set<HandlerTarget> targets)
    {
        if (object instanceof Invocation invocation)
            object = invocation.getMethodAccess();
        if (object instanceof StaticFeatureAccess access)
        {
            for (FeatureEntry entry : access.getFeatureEntries())
                addHandlerTarget(entry.getFeature(), context, targets);
        }
        else if (object instanceof DynamicFeatureAccess access)
        {
            for (FeatureEntry entry : access.getFeatureEntries())
                addHandlerTarget(entry.getFeature(), context, targets);
        }
        else
            addHandlerTarget(object, context, targets);
    }

    private static void addHandlerTarget(EObject object, XtextResource context, Set<HandlerTarget> targets)
    {
        URI uri;
        String name;
        if (object instanceof Method method && method.eResource() != null)
        {
            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
            if (module == null || module.getModuleType() != ModuleType.COMMON_MODULE)
                return;
            uri = method.eResource().getURI();
            name = method.getName();
        }
        else if (object instanceof BslContextDefMethod exported && !exported.eIsProxy())
        {
            uri = exported.getSourceUri();
            name = exported.getName();
        }
        else
            return;
        if (uri != null && uri.isRelative() && context.getURI() != null)
            uri = uri.resolve(context.getURI());
        if (ForeignModuleModel.isBslResource(uri) && name != null)
            targets.add(new HandlerTarget(uri.trimFragment(), name));
    }

    /** Поставщик EDT может открыть транзакцию БМ, поэтому обращаемся к нему только из фонового задания. */
    private static String subscriptionLinks(IXtextDocument document, ITextViewer viewer, Set<HandlerTarget> targets,
        IProgressMonitor monitor)
    {
        Set<EventSubscription> subscriptions = new LinkedHashSet<>();
        for (HandlerTarget target : targets)
        {
            if (monitor.isCanceled())
                break;
            try
            {
                List<EventSubscription> matches;
                if (target.moduleUri().equals(document.getResourceURI()))
                    matches = ContentAssistSessionReloader.readOnlyPeekAst(document,
                        resource -> findSubscriptions(resource, target));
                else
                {
                    var file = ForeignModuleModel.fileOf(target.moduleUri());
                    matches = file == null ? null : ForeignModuleModel.read(target.moduleUri(), file, null,
                        resource -> resource instanceof XtextResource xtext ? findSubscriptions(xtext, target) : null)
                        .value();
                }
                if (matches != null)
                    subscriptions.addAll(matches);
            }
            catch (RuntimeException | LinkageError failure)
            {
                // Продолжаем искать подписки в остальных модулях.
            }
        }
        if (subscriptions.isEmpty())
            return ""; //$NON-NLS-1$
        var editor = SmartContentAssistProcessor.resolveEditorForLiteralAudit(viewer);
        List<String> links = new ArrayList<>();
        for (EventSubscription subscription : subscriptions)
        {
            String fullName = GetRef.eObjectToFullName(subscription);
            if (fullName == null && subscription.getName() != null)
                fullName = "ПодпискаНаСобытие." + subscription.getName(); //$NON-NLS-1$
            if (fullName != null)
                links.add(MetadataTypeMenu.objectLink(subscription, fullName, editor));
        }
        return String.join(", ", links); //$NON-NLS-1$
    }

    private static List<EventSubscription> findSubscriptions(XtextResource resource, HandlerTarget target)
    {
        if (resource == null || !(BslNodeLookup.rootAst(resource) instanceof Module module)
            || module.getModuleType() != ModuleType.COMMON_MODULE)
            return List.of();
        BslEventsService events = resource.getResourceServiceProvider().get(BslEventsService.class);
        var handlers = events.getEventHandlersContainer(module).get(new CaseInsensitiveString(target.methodName()));
        if (handlers == null)
            return List.of();
        return handlers.stream().filter(EventSubscription.class::isInstance)
            .map(EventSubscription.class::cast).toList();
    }

    private static void attribute(StringBuilder html, String title, String text)
    {
        html.append("<div><b>") //$NON-NLS-1$
            .append(title).append("</b>: ") //$NON-NLS-1$
            .append(HTMLPrinter.convertToHTMLContent(text).replace("\n", "<br>")) //$NON-NLS-1$ //$NON-NLS-2$
            .append("</div>"); //$NON-NLS-1$
    }

    private static Property property(EObject object, XtextResource resource)
    {
        List<FeatureEntry> entries = object instanceof StaticFeatureAccess access ? access.getFeatureEntries()
            : object instanceof DynamicFeatureAccess access
                ? DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(access,
                    resource.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class), true) : List.of();
        for (FeatureEntry entry : entries)
            if (entry.getFeature() instanceof Property property)
                return property;
        return null;
    }

    private static String metadataHint(Property property, XtextResource resource)
    {
        if (!(property instanceof DerivedProperty derived) || derived.getSource() == null)
            return null;
        EObject source = ForeignModuleModel.resolveForHint(derived.getSource(), resource);
        // Тот же источник DerivedProperty, что используется для перехода в метаданные.
        Object tooltip = Global.invoke(source, "getToolTip"); //$NON-NLS-1$
        if (!(tooltip instanceof EMap<?, ?> map) || map.isEmpty())
            return null;
        IV8ProjectManager manager = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
        var project = manager == null ? null : manager.getProject(resource.getURI());
        var configuration = project instanceof IConfigurationAware aware ? aware.getConfiguration() : null;
        var language = configuration == null ? null : configuration.getDefaultLanguage();
        Object text = language == null ? null : map.get(language.getLanguageCode());
        return text instanceof String value ? value : null;
    }

    private static int start(EObject object)
    {
        var node = NodeModelUtils.findActualNodeFor(object);
        return node == null ? -1 : node.getOffset();
    }

    private static int end(EObject object)
    {
        var node = NodeModelUtils.findActualNodeFor(object);
        return node == null ? Integer.MAX_VALUE : node.getEndOffset();
    }

    /** Имена индексов вычисляются по AST, а получатели сравниваются по связанным переменным. */
    private static final class Indexes
    {
        private final Environments environments;
        private final Set<EObject> visiting = Collections.newSetFromMap(new IdentityHashMap<>());

        Indexes(Environments environments)
        {
            this.environments = environments;
        }

        Set<String> collect(EObject object, int position)
        {
            Set<String> result = new LinkedHashSet<>();
            if (object == null || !visiting.add(object))
                return result;
            try
            {
                if (object instanceof StaticFeatureAccess access)
                    return collect(variable(access), position);
                if (object instanceof Invocation invocation)
                {
                    List<FeatureEntry> entries = invocation.getMethodAccess() instanceof StaticFeatureAccess access
                        ? access.getFeatureEntries() : invocation.getMethodAccess() instanceof DynamicFeatureAccess access
                            ? access.getFeatureEntries() : List.of();
                    for (FeatureEntry entry : entries)
                        if (entry.getFeature() instanceof Function function)
                            for (ReturnStatement exit : EcoreUtil2.getAllContentsOfType(function, ReturnStatement.class))
                                result.addAll(collect(exit.getExpression(), start(exit)));
                    return result;
                }
                if (!(object instanceof Variable variable))
                    return result;
                Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
                if (method == null)
                {
                    var module = EcoreUtil2.getContainerOfType(variable, com._1c.g5.v8.dt.bsl.model.Module.class);
                    if (module != null)
                        for (Method candidate : module.allMethods())
                            if (position >= start(candidate) && position <= end(candidate))
                            {
                                method = candidate;
                                break;
                            }
                }
                if (method == null)
                    return result;
                List<SimpleStatement> statements = EcoreUtil2.getAllContentsOfType(method, SimpleStatement.class);
                SimpleStatement assignment = null;
                for (SimpleStatement statement : statements)
                    if (end(statement) <= position && statement.getLeft() instanceof StaticFeatureAccess access
                        && variable(access) == variable && active(statement)
                        && (assignment == null || end(statement) > end(assignment)))
                        assignment = statement;
                int from = assignment == null ? -1 : end(assignment);
                if (assignment != null)
                    result.addAll(collect(assignment.getRight(), start(assignment)));
                List<Invocation> calls = new ArrayList<>(EcoreUtil2.getAllContentsOfType(method, Invocation.class));
                calls.sort(java.util.Comparator.comparingInt(BslExpressionDetails::end));
                for (Invocation call : calls)
                {
                    if (end(call) <= from || end(call) > position || !active(call)
                        || !(call.getMethodAccess() instanceof DynamicFeatureAccess action)
                        || !(action.getSource() instanceof DynamicFeatureAccess collection)
                        || !named(collection.getName(), "Индексы", "Indexes") //$NON-NLS-1$ //$NON-NLS-2$
                        || !(collection.getSource() instanceof StaticFeatureAccess receiver)
                        || variable(receiver) != variable)
                        continue;
                    String value = call.getParams().isEmpty() ? null
                        : string(call.getParams().get(0), statements, Collections.newSetFromMap(new IdentityHashMap<>()));
                    if (named(action.getName(), "Добавить", "Add") && value != null) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        String normalized = normalize(value);
                        if (!normalized.isEmpty() && result.stream().noneMatch(normalized::equalsIgnoreCase))
                            result.add(normalized);
                    }
                    else if (unconditional(call, method))
                    {
                        if (named(action.getName(), "Очистить", "Clear")) //$NON-NLS-1$ //$NON-NLS-2$
                            result.clear();
                        else if (named(action.getName(), "Удалить", "Delete") && !call.getParams().isEmpty()) //$NON-NLS-1$ //$NON-NLS-2$
                        {
                            String removed = indexValue(call.getParams().get(0), variable, result, statements,
                                Collections.newSetFromMap(new IdentityHashMap<>()));
                            if (removed != null)
                                result.removeIf(removed::equalsIgnoreCase);
                        }
                    }
                }
                return result;
            }
            finally
            {
                visiting.remove(object);
            }
        }

        private boolean active(EObject object)
        {
            var owner = EcoreUtil2.getContainerOfType(object, com._1c.g5.v8.dt.mcore.Environmental.class);
            return owner == null || owner.environments().containsAny(environments);
        }

        /** Удалить принимает объект индекса: сохранённый результат Добавить или Индексы[номер]. */
        private String indexValue(Expression argument, Variable table, Set<String> indexes,
            List<SimpleStatement> statements, Set<EObject> seen)
        {
            if (argument == null || !seen.add(argument))
                return null;
            if (argument instanceof IndexAccess access && isIndexes(access.getSource(), table)
                && access.getIndex() instanceof NumberLiteral number)
            {
                try
                {
                    int index = Integer.parseInt(String.join("", number.getValue())); //$NON-NLS-1$
                    return index >= 0 && index < indexes.size() ? new ArrayList<>(indexes).get(index) : null;
                }
                catch (NumberFormatException ignored)
                {
                    return null;
                }
            }
            if (argument instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess action
                && named(action.getName(), "Добавить", "Add") && isIndexes(action.getSource(), table) //$NON-NLS-1$ //$NON-NLS-2$
                && !call.getParams().isEmpty())
            {
                String value = string(call.getParams().get(0), statements,
                    Collections.newSetFromMap(new IdentityHashMap<>()));
                return value == null ? null : normalize(value);
            }
            if (!(argument instanceof StaticFeatureAccess access) || variable(access) == null)
                return null;
            SimpleStatement latest = null;
            for (SimpleStatement statement : statements)
                if (statement.getLeft() instanceof StaticFeatureAccess target && variable(target) == variable(access)
                    && end(statement) < start(argument) && active(statement)
                    && (latest == null || end(statement) > end(latest)))
                    latest = statement;
            return latest == null ? null : indexValue(latest.getRight(), table, indexes, statements, seen);
        }

        private static boolean isIndexes(Expression expression, Variable table)
        {
            return expression instanceof DynamicFeatureAccess access && named(access.getName(), "Индексы", "Indexes") //$NON-NLS-1$ //$NON-NLS-2$
                && access.getSource() instanceof StaticFeatureAccess receiver && variable(receiver) == table;
        }

        private static String normalize(String value)
        {
            return String.join(", ", java.util.Arrays.stream(value.split(",")) //$NON-NLS-1$ //$NON-NLS-2$
                .map(String::trim).filter(part -> !part.isEmpty()).toList());
        }

        private static Variable variable(StaticFeatureAccess access)
        {
            for (FeatureEntry entry : access.getFeatureEntries())
                if (entry.getFeature() instanceof Variable variable)
                    return variable;
            return null;
        }

        private String string(Expression expression, List<SimpleStatement> statements, Set<EObject> seen)
        {
            if (expression == null || !seen.add(expression))
                return null;
            if (expression instanceof StringLiteral literal)
                return new DefaultStringLiteralTextProvider(literal).getText();
            if (expression instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS)
            {
                String left = string(binary.getLeft(), statements, seen);
                String right = string(binary.getRight(), statements, seen);
                return left == null || right == null ? null : left + right;
            }
            if (!(expression instanceof StaticFeatureAccess access) || variable(access) == null)
                return null;
            SimpleStatement latest = null;
            for (SimpleStatement statement : statements)
                if (statement.getLeft() instanceof StaticFeatureAccess target && variable(target) == variable(access)
                    && end(statement) < start(expression) && active(statement)
                    && (latest == null || end(statement) > end(latest)))
                    latest = statement;
            return latest == null ? null : string(latest.getRight(), statements, seen);
        }

        private static boolean unconditional(EObject object, Method method)
        {
            for (EObject current = object.eContainer(); current != null && current != method; current = current.eContainer())
                if (current instanceof com._1c.g5.v8.dt.bsl.model.IfStatement
                    || current instanceof com._1c.g5.v8.dt.bsl.model.LoopStatement
                    || current instanceof com._1c.g5.v8.dt.bsl.model.TryExceptStatement
                    || current instanceof com._1c.g5.v8.dt.bsl.model.IfPreprocessor)
                    return false;
            return true;
        }

        private static boolean named(String value, String russian, String english)
        {
            return russian.equalsIgnoreCase(value) || english.equalsIgnoreCase(value);
        }
    }
}
