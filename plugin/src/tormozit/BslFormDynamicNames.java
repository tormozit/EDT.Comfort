package tormozit;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.EObjectAtOffsetHelper;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.XtextDocument;

import com._1c.g5.v8.bm.common.check.BmAssertionException;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormItemContainer;
import com._1c.g5.v8.dt.metadata.mdclass.ObjectBelonging;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;

import tormozit.ComfortCheckIds.FormMemberCollection;

/** Накопительный индекс неизвестных имён по проекту и коллекции формы. */
public final class BslFormDynamicNames
{
    private static final String FILE = "form-dynamic-names-v1.tsv"; //$NON-NLS-1$
    private static final Map<IProject, ProjectNames> PROJECTS = new ConcurrentHashMap<>();
    private static final Pattern IDENTIFIER = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*"); //$NON-NLS-1$
    private static final int HINT_MODULE_LIMIT = 256;
    private static final Map<URI, ModuleHints> HINT_MODULES = new LinkedHashMap<>(16, 0.75f, true);
    private static final Map<Expression, MemberCorrection> CORRECTIONS =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final IResourceChangeListener BUILD_LISTENER = BslFormDynamicNames::beforeBuild;
    private static final IResourceChangeListener SUPPRESSION_SAVE_LISTENER = BslFormDynamicNames::afterSuppressionSave;
    private static final Map<IPath, Set<URI>> PENDING_SUPPRESSION_REFRESH = new HashMap<>();

    private BslFormDynamicNames() {}

    static void start()
    {
        ResourcesPlugin.getWorkspace().addResourceChangeListener(BUILD_LISTENER, IResourceChangeEvent.PRE_BUILD);
        ResourcesPlugin.getWorkspace().addResourceChangeListener(SUPPRESSION_SAVE_LISTENER, IResourceChangeEvent.POST_CHANGE);
    }

    static void stop()
    {
        ResourcesPlugin.getWorkspace().removeResourceChangeListener(BUILD_LISTENER);
        ResourcesPlugin.getWorkspace().removeResourceChangeListener(SUPPRESSION_SAVE_LISTENER);
        synchronized (PENDING_SUPPRESSION_REFRESH)
        {
            PENDING_SUPPRESSION_REFRESH.clear();
        }
        PROJECTS.clear();
        CORRECTIONS.clear();
        synchronized (HINT_MODULES)
        {
            HINT_MODULES.clear();
        }
    }

    private static void beforeBuild(IResourceChangeEvent event)
    {
        int kind = event.getBuildKind();
        if (kind != IncrementalProjectBuilder.FULL_BUILD && kind != IncrementalProjectBuilder.CLEAN_BUILD)
            return;
        if (event.getSource() instanceof IProject project)
            clearProject(project);
        else if (event.getSource() instanceof IWorkspace workspace)
            for (IProject candidate : workspace.getRoot().getProjects())
                clearProject(candidate);
    }

    private static void clearProject(IProject project)
    {
        if (!project.isAccessible())
            return;
        try
        {
            if (project.hasNature("com._1c.g5.v8.dt.core.V8ConfigurationNature") //$NON-NLS-1$
                || project.hasNature("com._1c.g5.v8.dt.core.V8ExtensionNature") //$NON-NLS-1$
                || project.hasNature("com._1c.g5.v8.dt.core.V8ExternalObjectsNature")) //$NON-NLS-1$
            {
                ProjectNames index = index(project);
                if (index != null)
                    index.clear();
            }
        }
        catch (CoreException e)
        {
        }
    }

    private static ProjectNames index(IProject project)
    {
        if (project == null || !project.isAccessible())
            return null;
        return PROJECTS.computeIfAbsent(project, key ->
        {
            var location = key.getWorkingLocation(Activator.PLUGIN_ID);
            return location == null ? null : new ProjectNames(location.append(FILE).toFile().toPath());
        });
    }

    /** Единая директива действует во всём модуле формы. */
    public static boolean isFormMemberCheckSuppressed(Module module, INode root, BooleanSupplier canceled)
    {
        if (module == null || !(module.getOwner() instanceof Form) || root == null)
            return false;
        for (var leaf : root.getLeafNodes())
        {
            if (canceled.getAsBoolean())
                return false;
            if (!leaf.isHidden())
                continue;
            String comment = leaf.getText();
            if (comment.startsWith("//") && ComfortCheckIds.isFormMemberSuppression(comment)) //$NON-NLS-1$
                return true;
        }
        return false;
    }

    /** Только коллекция текущей формы, распознанная по готовой привязке свойства. */
    public static FormMemberCollection collection(Expression source, DynamicFeatureAccessComputer computer)
    {
        if (!(source instanceof FeatureAccess access))
            return null;
        String name = access.getName();
        FormMemberCollection collection = collectionName(name);
        if (collection == null)
            return null;
        if (access instanceof StaticFeatureAccess direct && knownProperty(direct.getFeatureEntries(), name))
            return collection;
        if (access instanceof DynamicFeatureAccess qualified && currentForm(qualified.getSource()))
        {
            List<FeatureEntry> entries = computer == null ? qualified.getFeatureEntries()
                : DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(qualified, computer);
            if (knownProperty(entries, name))
                return collection;
        }
        return null;
    }

    public static FormMemberCollection collectionName(String name)
    {
        if (matches(name, "Элементы", "Items")) //$NON-NLS-1$
            return FormMemberCollection.ELEMENTS;
        if (matches(name, "Команды", "Commands")) //$NON-NLS-1$
            return FormMemberCollection.COMMANDS;
        return null;
    }

    public static boolean currentForm(Expression expression)
    {
        return expression instanceof StaticFeatureAccess access && currentFormName(access.getName())
            && knownProperty(access.getFeatureEntries(), access.getName());
    }

    public static boolean currentFormName(String name)
    {
        return matches(name, "ЭтотОбъект", "ThisObject") || matches(name, "ЭтаФорма", "ThisForm"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    public static boolean knownProperty(List<FeatureEntry> entries, String name)
    {
        return entries.stream().anyMatch(entry -> entry.getFeature() instanceof Property property && !property.eIsProxy()
            && !(property instanceof DerivedProperty derived && derived.getSource() == null && derived.eContainer() == null)
            && matches(name, property.getNameRu(), property.getName()));
    }

    /** Форма должна быть однозначно задана контекстами типов получателя. */
    public static Form concreteForm(List<TypeItem> types)
    {
        if (types == null)
            return null;
        Form result = null;
        try
        {
            for (TypeItem item : types)
            {
                String name = McoreUtil.getTypeName(item);
                if (name != null && (name.startsWith("ClientApplicationFormExtensionFor") //$NON-NLS-1$
                    || name.startsWith("ManagedFormExtensionFor"))) //$NON-NLS-1$
                    continue;
                if (!(item instanceof Type type) || type.eIsProxy()
                    || !("ClientApplicationForm".equals(name) || "ManagedForm".equals(name))) //$NON-NLS-1$ //$NON-NLS-2$
                    return null;
                Set<Form> forms = Collections.newSetFromMap(new IdentityHashMap<>());
                collectForms(type.getContextDef(), forms, Collections.newSetFromMap(new IdentityHashMap<>()));
                if (forms.size() != 1)
                    return null;
                Form form = forms.iterator().next();
                if (result != null && result != form)
                    return null;
                result = form;
            }
        }
        catch (BmAssertionException missingContainer)
        {
            return null;
        }
        return result;
    }

    private static void collectForms(ContextDef context, Set<Form> forms, Set<ContextDef> visited)
    {
        if (context == null || context.eIsProxy() || !visited.add(context))
            return;
        if (context.eContainer() instanceof Form form && !form.eIsProxy())
            forms.add(form);
        for (ContextDef ref : context.getRefContextDefs())
            collectForms(ref, forms, visited);
    }

    public static boolean isCommonMember(IProject project, FormMemberCollection collection, String name)
    {
        ProjectNames names = index(project);
        return names != null && names.load() && names.common.containsKey(Member.of(collection, name));
    }

    /** Объявленные члены формы и коллекции, состав которых меняется в её модуле. */
    public static final class FormMembers
    {
        private final Map<FormMemberCollection, Map<String, String>> declared = new EnumMap<>(FormMemberCollection.class);
        private final Set<FormAttribute> attributes = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<FormMemberCollection> modified = EnumSet.noneOf(FormMemberCollection.class);
        private final boolean hierarchyComplete;
        private final boolean unresolvedAttributes;

        public FormMembers(Form form)
        {
            for (FormMemberCollection collection : FormMemberCollection.values())
                declared.put(collection, new LinkedHashMap<>());
            Set<Form> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            Form current = form;
            for (; current != null && !current.eIsProxy() && visited.add(current); current = current.getBaseForm())
            {
                addItems(current, declared.get(FormMemberCollection.ELEMENTS));
                for (var command : current.getFormCommands())
                    addName(declared.get(FormMemberCollection.COMMANDS), command.getName());
                for (FormAttribute attribute : current.getAttributes())
                {
                    attributes.add(attribute);
                    addName(declared.get(FormMemberCollection.ATTRIBUTES), attribute.getName());
                }
            }
            // FormBackRefInferrer ставит ссылку BaseForm и для собственных форм.
            boolean unresolvedBase = current != null && current.eIsProxy();
            var mdForm = unresolvedBase && visited.size() == 1 ? form.getMdForm() : null;
            ObjectBelonging belonging = mdForm == null || mdForm.eIsProxy() ? null : mdForm.getObjectBelonging();
            hierarchyComplete = current == null || unresolvedBase
                && (visited.size() > 1 || belonging != null && belonging != ObjectBelonging.ADOPTED);
            unresolvedAttributes = attributes.stream().anyMatch(FormAttribute::eIsProxy);
            Global.tempLog("bsl-form-attribute-completeness", "form=" + EcoreUtil.getURI(form) //$NON-NLS-1$ //$NON-NLS-2$
                + " forms=" + visited.size() + " unresolvedBase=" + unresolvedBase + " belonging=" + belonging //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " unresolvedAttributes=" + unresolvedAttributes + " hierarchyComplete=" + hierarchyComplete); //$NON-NLS-1$ //$NON-NLS-2$
        }

        public boolean isDeclared(FormMemberCollection collection, String name)
        {
            return declared.get(collection).containsKey(normalize(name));
        }

        public void prepareCorrection(Expression target, FormMemberCollection collection, String name)
        {
            rememberCorrection(target, name, declared.get(collection).values());
        }

        boolean hasDeclaredAttributeRoot(EObject receiver, DynamicFeatureAccessComputer computer)
        {
            EObject root = receiver;
            while (root instanceof IndexAccess || root instanceof DynamicFeatureAccess)
            {
                if (root instanceof DynamicFeatureAccess access && currentForm(access.getSource()))
                    break;
                root = root instanceof DynamicFeatureAccess access ? access.getSource() : ((IndexAccess)root).getSource();
            }
            if (root instanceof Property property)
                return isDeclaredAttribute(property);
            List<FeatureEntry> entries = List.of();
            if (root instanceof StaticFeatureAccess access)
                entries = access.getFeatureEntries();
            else if (root instanceof DynamicFeatureAccess access)
            {
                entries = access.getFeatureEntries();
                if (entries.isEmpty() && computer != null)
                    entries = DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(access, computer);
            }
            return !entries.isEmpty() && entries.stream().allMatch(entry -> isDeclaredAttribute(entry.getFeature()));
        }

        private boolean isDeclaredAttribute(EObject feature)
        {
            if (!(feature instanceof DerivedProperty derived) || derived.eIsProxy()
                || !(derived.getSource() instanceof FormAttribute attribute) || attribute.eIsProxy())
                return false;
            if (attributes.contains(attribute))
                return true;
            if (attribute.eResource() == null)
                return false;
            var uri = EcoreUtil.getURI(attribute);
            return attributes.stream().anyMatch(declaredAttribute -> !declaredAttribute.eIsProxy()
                && declaredAttribute.eResource() != null && uri.equals(EcoreUtil.getURI(declaredAttribute)));
        }

        public boolean isComplete(FormMemberCollection collection)
        {
            return hierarchyComplete && !modified.contains(collection)
                && (collection != FormMemberCollection.ATTRIBUTES || !unresolvedAttributes);
        }

        public void observe(Invocation call, DynamicFeatureAccessComputer computer)
        {
            FormMemberCollection collection = modifiedCollection(call, computer);
            if (collection != null)
                modified.add(collection);
            if (collection == FormMemberCollection.ATTRIBUTES)
                Global.tempLog("bsl-form-attribute-completeness", "changeAttributes=" + EcoreUtil.getURI(call)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static FormMemberCollection modifiedCollection(Invocation call, DynamicFeatureAccessComputer computer)
        {
            if (call.getMethodAccess() instanceof StaticFeatureAccess access
                && matches(access.getName(), "ИзменитьРеквизиты", "ChangeAttributes") //$NON-NLS-1$
                && access.getFeatureEntries().stream().noneMatch(entry -> entry.getFeature() instanceof Method))
                return FormMemberCollection.ATTRIBUTES;
            if (call.getMethodAccess() instanceof DynamicFeatureAccess access)
            {
                if (matches(access.getName(), "ИзменитьРеквизиты", "ChangeAttributes") && currentForm(access.getSource())) //$NON-NLS-1$
                    return FormMemberCollection.ATTRIBUTES;
                if (matches(access.getName(), "Добавить", "Add") || matches(access.getName(), "Вставить", "Insert")) //$NON-NLS-1$ //$NON-NLS-2$
                    return collection(access.getSource(), computer);
            }
            return null;
        }

        private static void addItems(FormItemContainer container, Map<String, String> names)
        {
            for (var item : container.getItems())
            {
                addName(names, item.getName());
                if (item instanceof FormItemContainer nested)
                    addItems(nested, names);
            }
        }

        private static void addName(Map<String, String> names, String name)
        {
            names.putIfAbsent(normalize(name), name);
        }

        private static String normalize(String name)
        {
            return name == null ? "" : name.toLowerCase(Locale.ROOT); //$NON-NLS-1$
        }
    }

    private static boolean matches(String name, String russian, String english)
    {
        return name != null && (name.equalsIgnoreCase(russian) || name.equalsIgnoreCase(english));
    }

    /** Дополняет предложения EDT для коллекции текущей формы через точку и в строковом индексе. */
    static ICompletionProposal[] mergeCompletions(ITextViewer viewer, int offset, ICompletionProposal[] stock)
    {
        if (viewer == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return stock;
        boolean literal = SmartContentAssistProcessor.isStringLiteralAssistContext(document, offset);
        int dot = literal ? -1 : SmartContentAssistProcessor.ReceiverTypeLabel.findMemberAccessDot(document, offset);
        if (dot < 0 && !literal)
            return stock;
        CompletionTarget target;
        try
        {
            target = ContentAssistSessionReloader.readOnlyPeekAst(document,
                resource -> completionTarget(resource, dot, offset));
        }
        catch (RuntimeException e)
        {
            return stock;
        }
        if (target == null)
            return stock;
        ModuleHints hints;
        synchronized (HINT_MODULES)
        {
            hints = HINT_MODULES.get(target.module());
        }
        Set<String> used = new HashSet<>();
        if (stock != null)
            for (ICompletionProposal proposal : stock)
            {
                String name = SmartContentAssistProcessor.filterMatchName(proposal);
                if (name != null)
                    used.add(name.replace("\"", "").toLowerCase(Locale.ROOT)); //$NON-NLS-1$ //$NON-NLS-2$
            }
        String prefix = literal ? SmartContentAssistProcessor.computeIdentifierFilter(document, offset) : ""; //$NON-NLS-1$
        List<ModuleOccurrence> occurrences = hints == null ? List.of() : hints.occurrences();
        List<String> additions = moduleCompletionNames(occurrences, target.collection(), offset, prefix, used);
        if (additions.isEmpty())
            return stock;
        List<ICompletionProposal> result = stock == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(stock));
        for (String name : additions)
            result.add(BslAddedWordProposal.formModuleMember(name, literal));
        return result.toArray(ICompletionProposal[]::new);
    }

    private static List<String> moduleCompletionNames(List<ModuleOccurrence> occurrences, FormMemberCollection collection,
        int offset, String prefix, Set<String> used)
    {
        List<String> result = new ArrayList<>();
        for (ModuleOccurrence occurrence : occurrences)
        {
            String name = occurrence.name();
            if (occurrence.collection() == collection && (offset < occurrence.start() || offset > occurrence.end())
                && IDENTIFIER.matcher(name).matches() && name.regionMatches(true, 0, prefix, 0, prefix.length())
                && used.add(name.toLowerCase(Locale.ROOT)))
                result.add(name);
        }
        result.sort(String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    private static CompletionTarget completionTarget(XtextResource resource, int dot, int offset)
    {
        if (!(BslNodeLookup.rootAst(resource) instanceof Module module) || !(module.getOwner() instanceof Form))
            return null;
        Expression receiver;
        if (dot >= 0)
            receiver = SmartContentAssistProcessor.ReceiverTypeLabel.receiverInResource(resource, dot, offset);
        else
        {
            var object = BslNodeLookup.containedAt(new EObjectAtOffsetHelper(), resource, Math.max(0, offset - 1));
            StringLiteral literal = EcoreUtil2.getContainerOfType(object, StringLiteral.class);
            receiver = literal != null && literal.eContainer() instanceof IndexAccess index && index.getIndex() == literal
                ? index.getSource() : null;
        }
        FormMemberCollection collection = collection(receiver, null);
        if (collection == null && receiver instanceof DynamicFeatureAccess access && currentForm(access.getSource()))
        {
            // Штатный список может успеть вычислить тип коллекции до записи её FeatureEntry.
            for (var type : access.getTypes())
                if (!type.eIsProxy())
                {
                    String name = McoreUtil.getTypeName(type);
                    if ("FormAllItems".equals(name)) //$NON-NLS-1$
                        collection = FormMemberCollection.ELEMENTS;
                    if ("FormCommands".equals(name)) //$NON-NLS-1$
                        collection = FormMemberCollection.COMMANDS;
                }
        }
        if (collection == null && currentForm(receiver))
            collection = FormMemberCollection.ATTRIBUTES;
        return collection == null ? null : new CompletionTarget(resource.getURI(), collection);
    }

    private record CompletionTarget(URI module, FormMemberCollection collection) {}

    /** Место обращения, вычисленное имя и исходный литерал, если он находится в этом же модуле. */
    public record Reference(Expression target, FormMemberCollection collection, String name, StringLiteral literal) {}

    /** Отмечает уже проверенные обращения. Возвращает обращения к общим именам. */
    public static Set<Reference> observe(IProject project, UUID formId, URI moduleUri, Collection<Reference> candidates)
    {
        ProjectNames index = candidates.isEmpty() ? null : index(project);
        if (index == null)
        {
            synchronized (HINT_MODULES)
            {
                HINT_MODULES.remove(moduleUri);
            }
            return Set.of();
        }
        Map<Reference, Member> members = new LinkedHashMap<>();
        Map<Member, String> spellings = new LinkedHashMap<>();
        for (Reference candidate : candidates)
        {
            Member member = Member.of(candidate.collection(), candidate.name());
            members.put(candidate, member);
            spellings.putIfAbsent(member, candidate.name());
        }
        Set<URI> refresh = new HashSet<>();
        Set<Member> common = index.observe(formId, moduleUri, spellings, refresh);
        if (!refresh.isEmpty())
            refreshModules(project, refresh);
        Set<Reference> suppressed = new HashSet<>();
        Map<Expression, Set<Member>> sites = new IdentityHashMap<>();
        List<ModuleOccurrence> occurrences = new ArrayList<>();
        members.forEach((reference, member) ->
        {
            sites.computeIfAbsent(reference.target(), ignored -> new HashSet<>()).add(member);
            if (reference.literal() != null)
                sites.computeIfAbsent(reference.literal(), ignored -> new HashSet<>()).add(member);
            INode node = nameNode(reference.target());
            if (node != null)
                occurrences.add(new ModuleOccurrence(reference.collection(), reference.name(), node.getOffset(),
                    node.getEndOffset()));
            if (common.contains(member))
                suppressed.add(reference);
        });
        Map<Integer, Hint> positions = new HashMap<>();
        sites.forEach((access, names) ->
        {
            INode node = nameNode(access);
            if (node != null)
            {
                Hint hint = new Hint(NodeModelUtils.getTokenText(node), Set.copyOf(names));
                access.eAdapters().add(new ObservedName(index, hint));
                positions.put(node.getOffset(), hint);
            }
        });
        if (moduleUri != null)
            synchronized (HINT_MODULES)
            {
                HINT_MODULES.put(moduleUri, new ModuleHints(index, Map.copyOf(positions), List.copyOf(occurrences)));
                if (HINT_MODULES.size() > HINT_MODULE_LIMIT)
                    HINT_MODULES.remove(HINT_MODULES.keySet().iterator().next());
            }
        return suppressed;
    }

    static void refreshSuppressionAfterSave(URI formModule, URI sourceModule)
    {
        if (!ForeignModuleModel.isBslResource(formModule) || !ForeignModuleModel.isBslResource(sourceModule))
            return;
        IPath path = org.eclipse.core.runtime.Path.fromPortableString(formModule.toPlatformString(true));
        synchronized (PENDING_SUPPRESSION_REFRESH)
        {
            PENDING_SUPPRESSION_REFRESH.computeIfAbsent(path, key -> new HashSet<>()).add(sourceModule);
        }
    }

    private static void afterSuppressionSave(IResourceChangeEvent event)
    {
        Set<URI> sources = takeSuppressionRefresh(event.getDelta());
        if (sources.isEmpty())
            return;
        Map<IProject, Set<URI>> byProject = new HashMap<>();
        for (URI source : sources)
        {
            var file = ForeignModuleModel.fileOf(source);
            if (file != null)
                byProject.computeIfAbsent(file.getProject(), project -> new HashSet<>()).add(source);
        }
        byProject.forEach(BslFormDynamicNames::refreshModules);
    }

    private static Set<URI> takeSuppressionRefresh(IResourceDelta delta)
    {
        if (delta == null)
            return Set.of();
        Set<URI> sources = new HashSet<>();
        synchronized (PENDING_SUPPRESSION_REFRESH)
        {
            PENDING_SUPPRESSION_REFRESH.entrySet().removeIf(entry ->
            {
                IResourceDelta formDelta = delta.findMember(entry.getKey());
                if (formDelta == null)
                    return false;
                if (formDelta.getKind() == IResourceDelta.REMOVED)
                    return true;
                if (formDelta.getKind() != IResourceDelta.CHANGED || (formDelta.getFlags() & IResourceDelta.CONTENT) == 0)
                    return false;
                sources.addAll(entry.getValue());
                return true;
            });
        }
        return sources;
    }

    private static void refreshModules(IProject project, Set<URI> modules)
    {
        if (PlatformUI.isWorkbenchRunning())
        {
            var workbench = PlatformUI.getWorkbench();
            var display = workbench.getDisplay();
            if (!display.isDisposed())
            {
                display.asyncExec(() ->
                {
                    Set<XtextDocument> open = new HashSet<>();
                    for (var window : workbench.getWorkbenchWindows())
                        for (var page : window.getPages())
                            for (var reference : page.getEditorReferences())
                            {
                                var editor = GetRef.getActiveBslEditor(reference.getEditor(false));
                                if (editor != null && editor.getDocument() instanceof XtextDocument document
                                    && modules.contains(document.getResourceURI()))
                                    open.add(document);
                            }
                    queueRefresh(project, modules, open);
                });
                return;
            }
        }
        queueRefresh(project, modules, Set.of());
    }

    private static void queueRefresh(IProject project, Set<URI> modules, Set<XtextDocument> open)
    {
        Job job = Job.create("Обновление проверок элементов формы", monitor ->
        {
            for (XtextDocument document : open)
            {
                URI uri = document.getResourceURI();
                if (!modules.contains(uri))
                    continue;
                try
                {
                    document.checkAndUpdateAnnotations();
                }
                catch (RuntimeException e)
                {
                }
            }
            var root = ResourcesPlugin.getWorkspace().getRoot();
            var files = modules.stream().filter(URI::isPlatformResource)
                .map(uri -> root.getFile(new org.eclipse.core.runtime.Path(uri.toPlatformString(true)))).toList();
            boolean scheduled = ComfortCheckRecompute.queueModuleChecks(project, files,
                Set.of(ComfortCheckIds.BSL_UNKNOWN_FORM_MEMBER));
            return Status.OK_STATUS;
        });
        job.setSystem(true);
        job.schedule();
    }

    public static void clearObservation(Expression access)
    {
        CORRECTIONS.remove(access);
        var old = EcoreUtil.getExistingAdapter(access, ObservedName.class);
        if (old != null)
            access.eAdapters().remove(old);
    }

    private record MemberCorrection(String original, String replacement) {}

    static void rememberCorrection(Expression access, String name, Iterable<String> candidates)
    {
        String replacement = BslModuleSpellCheckHook.similarNameCorrection(candidates, name);
        if (replacement != null)
            CORRECTIONS.put(access, new MemberCorrection(name, replacement));
    }

    static String correction(Expression access, String original)
    {
        MemberCorrection correction = CORRECTIONS.get(access);
        return correction != null && correction.original().equals(original) ? correction.replacement() : null;
    }

    /** Только готовый результат проверки, без загрузки индекса и расчёта типов для подсказки. */
    static boolean isCommon(Expression access)
    {
        var adapter = EcoreUtil.getExistingAdapter(access, ObservedName.class);
        URI uri = access.eResource() == null ? null : access.eResource().getURI();
        ModuleHints hints;
        synchronized (HINT_MODULES)
        {
            hints = HINT_MODULES.get(uri);
        }
        if (adapter == null && hints == null)
            return false;
        INode node = nameNode(access);
        if (node == null)
            return false;
        if (adapter instanceof ObservedName observation
            && observation.hint.text().equals(NodeModelUtils.getTokenText(node)))
        {
            boolean common = observation.hint.members().stream().anyMatch(observation.index.common::containsKey);
            return common;
        }
        int offset = node.getOffset();
        Hint hint = hints == null ? null : hints.positions().get(offset);
        boolean common = hint != null && hint.text().equals(NodeModelUtils.getTokenText(node))
            && hint.members().stream().anyMatch(hints.index().common::containsKey);
        return common;
    }

    private static INode nameNode(Expression access)
    {
        if (access instanceof FeatureAccess)
        {
            var nodes = NodeModelUtils.findNodesForFeature(access, BslPackage.Literals.FEATURE_ACCESS__NAME);
            if (!nodes.isEmpty())
                return nodes.get(0);
        }
        return NodeModelUtils.findActualNodeFor(access);
    }

    private record Hint(String text, Set<Member> members) {}

    private record ModuleOccurrence(FormMemberCollection collection, String name, int start, int end) {}

    private record ModuleHints(ProjectNames index, Map<Integer, Hint> positions, List<ModuleOccurrence> occurrences) {}

    private record Member(FormMemberCollection collection, String name)
    {
        static Member of(FormMemberCollection collection, String name)
        {
            return new Member(collection, name.toLowerCase(Locale.ROOT));
        }
    }

    private static final class ObservedName extends AdapterImpl
    {
        private final ProjectNames index;
        private final Hint hint;

        private ObservedName(ProjectNames index, Hint hint)
        {
            this.index = index;
            this.hint = hint;
        }

        @Override
        public boolean isAdapterForType(Object type)
        {
            return type == ObservedName.class;
        }
    }

    private static final class ProjectNames
    {
        private static final String COMMON = ""; //$NON-NLS-1$

        private final Path file;
        private final Map<Member, String> forms = new HashMap<>();
        private final Map<Member, String> spellings = new HashMap<>();
        private final Map<String, URI> moduleUris = new HashMap<>();
        private volatile Map<Member, String> common = Map.of();
        private volatile boolean loaded;
        private boolean dirty;

        private ProjectNames(Path file)
        {
            this.file = file;
        }

        private synchronized Set<Member> observe(UUID formId, URI moduleUri, Map<Member, String> members, Set<URI> refresh)
        {
            if (!load())
                return common.keySet();
            Map<Member, String> confirmed = new HashMap<>();
            if (formId != null)
            {
                String form = formId.toString();
                if (moduleUri != null)
                    moduleUris.put(form, moduleUri);
                for (var candidate : members.entrySet())
                {
                    Member member = candidate.getKey();
                    String spelling = candidate.getValue();
                    String previousSpelling = spellings.putIfAbsent(member, spelling);
                    // Старые файлы содержат только строчные имена. Восстанавливаем написание при наблюдении.
                    if (member.name().equals(previousSpelling) && !spelling.equals(previousSpelling))
                    {
                        spellings.put(member, spelling);
                        dirty = true;
                        if (common.containsKey(member))
                            confirmed.put(member, spelling);
                    }
                    String first = forms.putIfAbsent(member, form);
                    if (first == null)
                        dirty = true;
                    else if (!COMMON.equals(first) && !first.equals(form))
                    {
                        forms.put(member, COMMON);
                        confirmed.put(member, spellings.get(member));
                        dirty = true;
                        URI firstUri = moduleUris.get(first);
                        if (firstUri != null && !firstUri.equals(moduleUri))
                            refresh.add(firstUri);
                    }
                }
            }
            if (!confirmed.isEmpty())
            {
                Map<Member, String> merged = new HashMap<>(common);
                merged.putAll(confirmed);
                common = Map.copyOf(merged);
            }
            if (dirty)
                save();
            return common.keySet();
        }

        private synchronized boolean load()
        {
            if (loaded)
                return true;
            try
            {
                if (Files.exists(file))
                {
                    Map<Member, String> confirmed = new HashMap<>();
                    for (String line : Files.readAllLines(file, StandardCharsets.UTF_8))
                    {
                        String[] columns = line.split("\t", 3); //$NON-NLS-1$
                        if (columns.length != 3 || columns[2].isBlank())
                            continue;
                        for (FormMemberCollection collection : FormMemberCollection.values())
                            if (collection.cacheKey().equals(columns[1]))
                            {
                                Member member = Member.of(collection, columns[2]);
                                forms.put(member, columns[0]);
                                spellings.put(member, columns[2]);
                                if (COMMON.equals(columns[0]))
                                    confirmed.put(member, columns[2]);
                                break;
                            }
                    }
                    common = Map.copyOf(confirmed);
                }
                loaded = true;
                return true;
            }
            catch (IOException e)
            {
                return false;
            }
        }

        private synchronized void clear()
        {
            loaded = true;
            forms.clear();
            spellings.clear();
            moduleUris.clear();
            common = Map.of();
            dirty = true;
            save();
        }

        private void save()
        {
            Path pending = file.resolveSibling(FILE + ".new"); //$NON-NLS-1$
            try
            {
                if (forms.isEmpty())
                {
                    Files.deleteIfExists(file);
                    Files.deleteIfExists(pending);
                }
                else
                {
                    Files.createDirectories(file.getParent());
                    Files.write(pending, forms.entrySet().stream().map(entry -> entry.getValue() + '\t'
                        + entry.getKey().collection().cacheKey() + '\t' + spellings.get(entry.getKey())).sorted().toList(),
                        StandardCharsets.UTF_8);
                    try
                    {
                        Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    }
                    catch (AtomicMoveNotSupportedException e)
                    {
                        Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                dirty = false;
            }
            catch (IOException e)
            {
            }
        }
    }
}
