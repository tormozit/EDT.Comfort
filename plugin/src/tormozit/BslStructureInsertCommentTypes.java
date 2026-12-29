// BslStructureInsertCommentTypes.java
package tormozit;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.IQualifiedNameConverter;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.ILeafNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.resource.XtextSyntaxDiagnostic;
import org.eclipse.xtext.util.OnChangeEvictingCache;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.ui.editor.XtextEditor;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.CancelIndicator;
import org.eclipse.xtext.util.Triple;

import com._1c.g5.v8.bm.core.BmPlatform;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.documentation.comment.LinkPart;
import com._1c.g5.v8.dt.bsl.documentation.comment.TagPart;
import com._1c.g5.v8.dt.bsl.documentation.comment.TextPart;
import com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection;
import com._1c.g5.v8.dt.bsl.model.Block;
import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BooleanLiteral;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMockProperty;
import com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource;
import com._1c.g5.v8.dt.bsl.model.Conditional;
import com._1c.g5.v8.dt.bsl.model.DateLiteral;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.ForToStatement;
import com._1c.g5.v8.dt.bsl.model.IfStatement;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DeclareStatement;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.ExecuteStatement;
import com._1c.g5.v8.dt.bsl.model.ExplicitVariable;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.ExtendedType;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.FunctionStyleCreator;
import com._1c.g5.v8.dt.bsl.model.GotoStatement;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.LabeledStatement;
import com._1c.g5.v8.dt.bsl.model.LoopStatement;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.NullLiteral;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.PropertyType;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.TryExceptStatement;
import com._1c.g5.v8.dt.bsl.model.UnaryExpression;
import com._1c.g5.v8.dt.bsl.model.UndefinedLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.parser.antlr.PartialParseResult;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.model.typesytem.ThreadSafeVariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProviderCollector;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem;
import com._1c.g5.v8.dt.bsl.typesystem.BslTypeSystemProvider;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTableDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTreeDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.core.platform.IBmModelManager;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.ContextDefWithRefItem;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainerRef;
import com._1c.g5.v8.dt.mcore.TypeContainer;
import com._1c.g5.v8.dt.mcore.TypeContainerDef;
import com._1c.g5.v8.dt.mcore.TypeDescription;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.DefinedType;
import com._1c.g5.v8.dt.metadata.mdtype.MdRefType;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.doc.PlatformDocPage;
import com._1c.g5.v8.dt.platform.doc.PlatformDocProvider;
import com._1c.g5.v8.dt.platform.doc.PlatformDocTreeNode;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com.e1c.g5.dt.core.api.naming.INamingService;
import com.e1c.g5.dt.core.api.platform.BmOperationContext;

import tormozit.early.BslSyntaxErrors;

/**
 * Типизация свойства структуры и колонки таблицы значений боковым комментарием (issue 512):
 * {@code Ног.Вставить("Бобр"); // Массив} — и дальше {@code Ног.Бобр.} работает как массив.
 * <p>
 * <b>Что делает EDT сам.</b> {@code BslTreeTypeSystem.expandStructureType} уже создаёт по
 * вызову {@code Вставить("Бобр", Значение)} свойство {@code Бобр} с типами второго параметра.
 * Без второго параметра свойство создаётся с <b>пустым</b> списком типов — имя в списке есть,
 * типа нет. Мы дописываем типы из бокового комментария: не вместо вычисленных, а вместе с
 * ними (флажок проекта «Дополнять документирующий тип функции», issue 509).
 * <p>
 * <b>Почему подменяется экземпляр, а не класс.</b> Замер 13.09.2026: {@code BslTreeTypeSystem},
 * {@code TypesComputer}, {@code DynamicFeatureAccessComputer} — всё, что инжектор BSL создаёт
 * синглтоном при сборке, — загружены до активации нашего бандла, и {@link org.osgi.framework.hooks.weaving.WeavingHook}
 * их уже не видит (ловятся только ленивые: {@code CreatorTreeState}, {@code TypeSystemUtil},
 * {@code BslCommentUtils}). Подмены байткода тут быть не может.
 * <p>
 * Зато систему типов выдаёт <b>одно поле одного синглтона</b>:
 * {@code BslTypeSystemProvider.treeTypeSystem}, и читают его только {@code BslDerivedStateComputer}
 * и {@code BslResource}, оба через провайдер. Кладём туда свой подкласс, переопределяющий
 * публичные точки входа {@code installTypeSystem} и {@code lightInstallingTypeSystem}: внутри
 * сначала штатный расчёт, потом наш проход. Типы попадают в саму модель, поэтому работают
 * везде — автодополнение, подсказка при наведении, валидация, «Найти ссылки», — а не только
 * там, где успел отработать наш код.
 * <p>
 * Отдельно: экспорт внешнего модуля в CA идёт через {@link BslContextDefMockProperty} без
 * типов. Подменяем {@code DynamicFeatureAccessComputer.computerTypes} на
 * {@link ComfortTypesComputer}, чтобы перед расчётом скопировать типы с живого Property.
 * <p>
 * Поля подкласса — копия полей исходного экземпляра (рефлексия): те же сервисы и кэши, тот же
 * объект по поведению, только с довеском.
 */
public final class BslStructureInsertCommentTypes
    implements IStartup
{
    /** Поле провайдера, через которое EDT выдаёт систему типов. */
    private static final String TREE_FIELD = "treeTypeSystem"; //$NON-NLS-1$

    /** Методы, добавляющие свойство: структура и колонки таблицы (дерева) значений. */
    private static final Set<String> KEY_METHODS =
        Set.of("вставить", "insert", "добавить", "add"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$

    private static final AtomicBoolean installed = new AtomicBoolean();

    @Override
    public void earlyStartup()
    {
        Job job = new Job("Comfort: типы свойств структуры по комментарию") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                install();
                return Status.OK_STATUS;
            }
        };
        job.setSystem(true);
        job.schedule();
    }

    /**
     * Подмена экземпляра системы типов. Идемпотентна: повторный вызов при уже подменённом
     * поле ничего не делает.
     */
    static Runnable deferCallersForAssist(IXtextDocument document)
    {
        Object resource = Global.getField(document, "resource"); //$NON-NLS-1$
        if (!(resource instanceof Resource model))
            return () -> {};
        return ComfortTreeTypeSystem.CallerDeferral.begin(model, document);
    }

    static boolean hasDeferredCallerTypes(IDocument document)
    {
        Object resource = Global.getField(document, "resource"); //$NON-NLS-1$
        if (!(resource instanceof Resource model))
            return false;
        synchronized (ComfortTreeTypeSystem.CallerDeferral.ACTIVE)
        {
            var deferral = ComfortTreeTypeSystem.CallerDeferral.ACTIVE.get(model);
            return deferral != null && !deferral.pending.isEmpty();
        }
    }

    public static void install()
    {
        System.getProperties().put(ComfortTreeTypeSystem.CallerDeferral.FILTER,
            (java.util.function.BiFunction<Object, Object, Object>) ComfortTreeTypeSystem::typePassMethods);
        if (installed.get())
            return;
        try
        {
            IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(URI.createURI("comfort.bsl")); //$NON-NLS-1$
            if (rsp == null)
                return;
            BslTypeSystemProvider provider = rsp.get(BslTypeSystemProvider.class);
            if (provider == null)
                return;
            Field field = BslTypeSystemProvider.class.getDeclaredField(TREE_FIELD);
            field.setAccessible(true);
            Object current = field.get(provider);
            if (!(current instanceof ComfortTreeTypeSystem))
            {
                if (!(current instanceof BslTreeTypeSystem original))
                    return;
                ComfortTreeTypeSystem ours = new ComfortTreeTypeSystem();
                copyFields(original, ours);
                field.set(provider, ours);
            }
            installTypesComputerWrap(rsp);
            ArrayElementTypes.install();
            installed.set(true);
        }
        catch (Throwable ignored)
        {
        }
    }

    /**
     * Внешний модуль формы: EDT для экспорта подставляет {@link BslContextDefMockProperty}
     * без типов (только имя). {@code Форма.КэшАФВ} видно, {@code Форма.КэшАФВ.} — пусто.
     * Типы лежат на живом {@code Module.getContextDef()} Property — копируем на mock
     * перед {@link TypesComputer#computeTypes}.
     */
    private static void installTypesComputerWrap(IResourceServiceProvider rsp) throws Exception
    {
        DynamicFeatureAccessComputer dfa = rsp.get(DynamicFeatureAccessComputer.class);
        TypesComputer current = rsp.get(TypesComputer.class);
        if (dfa == null || current == null)
            return;
        Field field = DynamicFeatureAccessComputer.class.getDeclaredField("computerTypes"); //$NON-NLS-1$
        field.setAccessible(true);
        Object onDfa = field.get(dfa);
        TypesComputer source = onDfa instanceof TypesComputer typed ? typed : current;
        ComfortTypesComputer ours = source instanceof ComfortTypesComputer existing
            ? existing : new ComfortTypesComputer();
        if (ours != source)
            copyTypesComputerFields(source, ours);
        field.set(dfa, ours);
        // CreatorTreeState получает этот вычислитель из BslTreeTypeSystem (проверено в JAR).
        Field treeField = BslTypeSystemProvider.class.getDeclaredField(TREE_FIELD);
        treeField.setAccessible(true);
        Object tree = treeField.get(rsp.get(BslTypeSystemProvider.class));
        Field computerField = BslTreeTypeSystem.class.getDeclaredField("computerTypes");
        computerField.setAccessible(true);
        computerField.set(tree, ours);
    }

    private static void copyTypesComputerFields(TypesComputer from, TypesComputer to)
        throws Exception
    {
        for (Field field : TypesComputer.class.getDeclaredFields())
        {
            if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers()))
                continue;
            field.setAccessible(true);
            field.set(to, field.get(from));
        }
    }

    /**
     * Mock экспортного свойства внешнего модуля — без {@code typeContainer}. Берём типы
     * с живого Property того же имени в модуле {@code sourceUri}.
     */
    static void fillMockExportPropertyTypes(EObject object)
    {
        if (!(object instanceof BslContextDefMockProperty mock))
            return;
        try
        {
            if (mock.getTypeContainer() instanceof TypeContainerRef ref
                && ref.getTypes() != null && !ref.getTypes().isEmpty())
                return;
            if (mock.getTypes() != null && !mock.getTypes().isEmpty())
                return;
            String name = mock.getName();
            URI sourceUri = mock.getSourceUri();
            if (name == null || name.isEmpty() || sourceUri == null)
                return;
            Module module = moduleFromSourceUri(sourceUri, mock.getContext());
            if (module == null || module.eIsProxy())
                return;
            enrichExportModuleVariables(module);
            Property live = liveExportProperty(module, name);
            if (live == null)
                return;
            Collection<TypeItem> liveTypes = live.getTypeContainer() instanceof TypeContainerRef ref
                ? ref.getTypes()
                : live.getTypes();
            if (liveTypes == null || liveTypes.isEmpty())
                return;
            TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
            for (Object item : liveTypes)
            {
                if (item instanceof EObject eObject)
                    container.getTypes().add((TypeItem)EcoreUtil.copy(eObject));
            }
            mock.setTypeContainer(container);
        }
        catch (Throwable ignored)
        {
        }
    }

    private static Property liveExportProperty(Module module, String name)
    {
        ContextDef contextDef = module.getContextDef();
        if (contextDef == null || name == null)
            return null;
        for (Property property : contextDef.getProperties())
        {
            if (property != null && name.equalsIgnoreCase(property.getName()))
                return property;
        }
        return null;
    }

    private static Module moduleFromSourceUri(URI sourceUri, EObject context)
    {
        if (sourceUri == null)
            return null;
        try
        {
            XtextResource resource = ForeignModuleModel.peek(sourceUri, context == null ? null : context.eResource(), true);
            return resource != null && resource.getParseResult() != null
                && resource.getParseResult().getRootASTElement() instanceof Module module ? module : null;
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /**
     * Копирует поля исходного экземпляра в наш. Не {@code injectMembers}: так наш объект
     * получает ровно те же сервисы и кэши, что уже живут у EDT, без второго набора.
     */
    private static void copyFields(BslTreeTypeSystem from, BslTreeTypeSystem to) throws Exception
    {
        for (Field field : BslTreeTypeSystem.class.getDeclaredFields())
        {
            if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers()))
                continue;
            field.setAccessible(true);
            field.set(to, field.get(from));
        }
    }

    /** Значение приватного поля системы типов — сервисы EDT берём у неё же. */
    private static Object service(BslTreeTypeSystem self, String name)
    {
        try
        {
            Field field = BslTreeTypeSystem.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(self);
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /**
     * Типы экспортных {@code Перем …; // см. …} модуля формы → {@code Property.typeContainer}
     * в {@code Module.getContextDef()}. Без этого после {@code Форма.КэшАФВ.} пусто: EDT
     * копирует снимок при сборке контекста, а из чужого модуля расчёт формы не идёт.
     */
    static void enrichExportModuleVariables(Module module)
    {
        if (module == null || module.eIsProxy())
            return;
        try
        {
            IProject project = projectOf(module);
            if (project == null)
                return;
            BslTreeTypeSystem tree = peekTreeTypeSystem();
            if (tree == null)
                return;
            // Повтор, пока нет переносимого ExtendedType с свойствами.
            if (EXPORT_VARS_DONE.contains(module) && exportVarsArePortable(module))
                return;
            // Внутри одного внешнего расчёта — один проход на модуль: обогащение зовётся на
            // каждый тип формы в каждом состоянии, и повтор до «переносимого» типа давал сотни
            // тысяч проходов за расчёт (issue 530).
            Set<Module> scope = EXPORT_VARS_SCOPE.get();
            if (scope != null && !scope.add(module))
                return;
            enrichExportModuleVariables(tree, module);
            if (exportVarsArePortable(module))
                EXPORT_VARS_DONE.add(module);
            else
                EXPORT_VARS_DONE.remove(module);
        }
        catch (Throwable ignored)
        {
        }
    }

    private static boolean exportVarsArePortable(Module module)
    {
        ContextDef contextDef = module.getContextDef();
        if (contextDef == null)
            return false;
        for (Property property : contextDef.getProperties())
        {
            if (property == null)
                continue;
            Collection<TypeItem> types = property.getTypeContainer() instanceof TypeContainerRef ref
                ? ref.getTypes()
                : property.getTypes();
            if (types == null)
                continue;
            for (TypeItem item : types)
            {
                if (!(item instanceof ExtendedType)
                    || BslDocCommentComputedTypes.contextPropertyCount(List.of(item)) <= 0)
                    continue;
                // Только ключи без методов Structure — ещё не готово (как у Предок. с Количество).
                if (item instanceof Type type && type.getContextDef() != null
                    && type.getContextDef().allMethods() != null
                    && !type.getContextDef().allMethods().isEmpty())
                    return true;
            }
        }
        return false;
    }

    /**
     * Один успешный проход (переносимый ExtendedType) на экземпляр модуля за сессию. Ключи слабые:
     * сильный набор удерживал прежние экземпляры модулей после каждой перепроверки (issue 948).
     */
    private static final java.util.Set<Module> EXPORT_VARS_DONE = java.util.Collections
        .synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    /**
     * Модули, у которых проход экспортных переменных уже сделан в текущем внешнем расчёте
     * потока ({@code installTypeSystem}, {@code lightInstallingTypeSystem},
     * {@link BslFormTypeContextEnrichment#enrichTypes}); вне расчёта — {@code null}.
     */
    private static final ThreadLocal<Set<Module>> EXPORT_VARS_SCOPE = new ThreadLocal<>();

    /** @return {@code true}, если расчёт внешний и область заведена им — передать в {@link #endExportVarsScope}. */
    static boolean beginExportVarsScope()
    {
        if (EXPORT_VARS_SCOPE.get() != null)
            return false;
        EXPORT_VARS_SCOPE.set(java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
        return true;
    }

    static void endExportVarsScope(boolean owner)
    {
        if (owner)
            EXPORT_VARS_SCOPE.remove();
    }

    /**
     * Перевязка модуля, как после правки текста, но всего модуля: частичный результат разбора
     * на время перевязки не указывает метод. Вызывать под {@code readOnly} документа, не под
     * {@code modify}: тот после работы сериализует изменённую модель в текст и падает на
     * служебных свойствах модуля. Блокировка перевязки ресурса берётся здесь.
     *
     * @return {@code false}, если у ресурса нет блокировки
     */
    static boolean relinkModuleFully(org.eclipse.xtext.resource.XtextResource resource)
    {
        Object lock = Global.invoke(resource, "getLock"); //$NON-NLS-1$
        if (lock == null)
            return false;
        return ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
        {
            Module module = null;
            if (!resource.getContents().isEmpty() && resource.getContents().get(0) instanceof Module root)
                module = root;
            Object partial = module == null ? null : ComfortTreeTypeSystem.partialParseResult(module);
            Runnable restore = partial == null ? null : ComfortTreeTypeSystem.substituteReparseMethod(partial, null);
            try
            {
                resource.relink();
            }
            finally
            {
                if (restore != null)
                    restore.run();
            }
            return true;
        });
    }

    /** Сохраняет AST и сбрасывает производную модель целиком после изменения контекстов компиляции. */
    static boolean relinkModuleForChangedContexts(com._1c.g5.v8.dt.bsl.resource.BslResource resource)
    {
        Object lock = resource.getLock();
        if (lock == null)
            return false;
        return ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
        {
            var parse = resource.getParseResult();
            if (parse == null || !(parse.getRootASTElement() instanceof Module))
                return false;
            // Частичный результат сузил бы сброс типов и следующую проверку до одного метода.
            if (resource.isOnlyMethodReparse())
                resource.setParseResult(BslSyntaxErrors.copyAsFullResult(parse, parse.getRootNode()));
            resource.skipCachedMethods();
            BslQueryResultTypes.invalidatePlans(resource);
            resource.relink();
            BslDocCommentComputedTypes.bumpTypesGeneration();
            return true;
        });
    }

    static Set<URI> calledChangedExports(BslResource resource, Set<URI> exports, Set<String> names,
        CancelIndicator cancellation)
    {
        Object lock = resource.getLock();
        if (lock == null)
            return Set.of();
        synchronized (lock)
        {
            if (!(BslNodeLookup.rootAst(resource) instanceof Module module))
                return Set.of();
            Set<URI> used = new LinkedHashSet<>();
            for (var nodes = module.eAllContents(); nodes.hasNext();)
            {
                if (cancellation.isCanceled())
                    return Set.of();
                if (nodes.next() instanceof Invocation call)
                    collectChangedExports(call, exports, names, used);
            }
            BslDocCommentComputedTypes.indexedDocReturnConsumers(resource, exports, used);
            return used;
        }
    }

    private static boolean callsChangedExport(Invocation call, Set<URI> exports, Set<String> names)
    {
        return collectChangedExports(call, exports, names, null);
    }

    private static boolean collectChangedExports(Invocation call, Set<URI> exports, Set<String> names, Set<URI> used)
    {
        FeatureAccess access = call.getMethodAccess();
        if (access == null || access.getName() == null || !names.contains(access.getName().toLowerCase(Locale.ROOT)))
            return false;
        boolean found = false;
        for (FeatureEntry entry : resolvedEntries(access))
            if (entry.getFeature() instanceof BslContextDefMethod exported && exports.contains(exported.getSourceUri()))
            {
                if (used == null)
                    return true;
                used.add(exported.getSourceUri());
                found = true;
            }
        return found;
    }

    static Set<URI> refreshCallsAfterExportIndex(BslResource resource, Set<URI> exports, Set<String> names,
        CancelIndicator cancellation)
    {
        if (!(BslNodeLookup.rootAst(resource) instanceof Module module) || resource.getLock() == null)
            return Set.of();
        Set<URI> validationScope = new LinkedHashSet<>();
        boolean updated = ComfortTreeTypeSystem.underLinkLock(resource, resource.getLock(), () ->
        {
            Set<Method> callers = new LinkedHashSet<>();
            Set<URI> documented = BslDocCommentComputedTypes.indexedDocReturnConsumers(resource, exports, null);
            if (!documented.isEmpty())
                for (Method method : module.allMethods())
                    if (documented.contains(EcoreUtil.getURI(method)))
                        callers.add(method);
            boolean documentedCallers = !callers.isEmpty();
            boolean moduleBody = false;
            for (var nodes = module.eAllContents(); nodes.hasNext();)
            {
                if (cancellation.isCanceled())
                    return false;
                if (!(nodes.next() instanceof Invocation call) || !callsChangedExport(call, exports, names))
                    continue;
                Method caller = EcoreUtil2.getContainerOfType(call, Method.class);
                if (caller != null)
                    callers.add(caller);
                else
                    moduleBody = true;
            }
            if (callers.isEmpty() && !moduleBody || cancellation.isCanceled())
                return false;
            BslTreeTypeSystem tree = peekTreeTypeSystem();
            if (tree == null)
                return false;
            FunctionReturnTypes.invalidatePublishedReturnContext(resource.getURI());
            if (!moduleBody && tree instanceof ComfortTreeTypeSystem comfortTree
                && comfortTree.recomputeExportCallers(module, callers, documentedCallers, cancellation))
            {
                ModuleVariableStates.fix(module);
                BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
                BslDocCommentComputedTypes.bumpTypesGeneration();
                for (Method caller : callers)
                    validationScope.add(EcoreUtil.getURI(caller));
                return !cancellation.isCanceled();
            }
            if (cancellation.isCanceled() || !relinkModuleForChangedContexts(resource))
                return false;
            Global.tempLog("bsl-export-index-editor-refresh", "type-pass module=" + resource.getURI()
                + " mode=full moduleBody=" + moduleBody + " roots=" + callers.size());
            Module current = BslNodeLookup.rootAst(resource) instanceof Module linked ? linked : module;
            installTypeSystemNonInterruptable(tree, current);
            validationScope.add(resource.getURI());
            return !cancellation.isCanceled();
        });
        return updated ? Set.copyOf(validationScope) : Set.of();
    }

    /**
     * Перед автодополнением — только типы результатов запросов метода под кареткой ({@link BslQueryResultTypes}):
     * план метода строится при смене его текста, и если в нём есть запросы, пересчитываются метод и его вызывающие.
     * Цепочка «см.» ({@link #refreshTypesForAssist}) здесь не пересчитывается: при первом заполнении кэша она
     * разворачивается в сотни методов (3,5 мин на модуле БСП, 23.10.2026). Вызывать в фоновом потоке под
     * {@code readOnly} документа: блокировка перевязки ресурса берётся здесь.
     */
    static void refreshQueryTypesForAssist(Resource resource, int offset,
        java.util.function.Consumer<String> onRecompute)
    {
        refreshQueryTypesForAssist(resource, offset, onRecompute, CancelIndicator.NullImpl, () -> {});
    }

    static void refreshQueryTypesForAssist(Resource resource, int offset,
        java.util.function.Consumer<String> onRecompute, CancelIndicator cancellation, Runnable onTypesUpdated)
    {
        if (cancellation.isCanceled())
            throw new org.eclipse.core.runtime.OperationCanceledException();
        if (resource == null || org.eclipse.swt.widgets.Display.getCurrent() != null
            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem queryTree))
            return;
        if (refreshExternalFunctionTypes(resource, offset, cancellation))
            onTypesUpdated.run();
        if (cancellation.isCanceled())
            throw new org.eclipse.core.runtime.OperationCanceledException();
        Object queryLock = Global.invoke(resource, "getLock"); //$NON-NLS-1$
        if (queryLock != null)
            ComfortTreeTypeSystem.underLinkLock(resource, queryLock, () ->
            {
                BslQueryResultTypes.refresh(resource, offset, onRecompute,
                    queryRecompute(queryTree, resource, cancellation, onTypesUpdated));
                return true;
            });
    }

    /** Пересчёт метода с изменившимся планом запросов и его вызывающих; под блокировкой перевязки ресурса. */
    private static java.util.function.Predicate<Method> queryRecompute(ComfortTreeTypeSystem queryTree,
        Resource resource, CancelIndicator cancellation, Runnable onTypesUpdated)
    {
        return method ->
        {
            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
            if (!queryTree.recomputeDependent(module, method, cancellation))
                return false;
            // Повторная проверка того же AST должна читать новые типы строк и колонок.
            EXPRESSION_TYPES.invalidate(SharedExpressionTypes.class, resource);
            onTypesUpdated.run();
            java.util.Set<String> changed = BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
            if (!changed.isEmpty())
                ComfortTreeTypeSystem.StaleTypes.add(resource, changed);
            return true;
        };
    }

    /**
     * Типы результатов запросов всех методов модуля — первый досчёт после открытия: тип в одном методе может
     * зависеть от запроса в другом (параметр по вызову). Проверки и поиск — один раз на модуль, без внешних
     * возвратов и поиска метода по смещению ({@link #refreshQueryTypesForAssist} на каждый метод — 25 с на
     * модуле БСП из 882 методов). Фоновый поток под {@code readOnly} документа.
     */
    static boolean refreshQueryTypesForModule(Resource resource, CancelIndicator cancellation, Runnable onTypesUpdated)
    {
        if (resource == null || org.eclipse.swt.widgets.Display.getCurrent() != null
            || !(BslNodeLookup.rootAst(resource) instanceof Module module)
            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem queryTree))
            return false;
        Object queryLock = Global.invoke(resource, "getLock"); //$NON-NLS-1$
        if (queryLock == null)
            return false;
        var recompute = queryRecompute(queryTree, resource, cancellation, onTypesUpdated);
        return ComfortTreeTypeSystem.underLinkLock(resource, queryLock,
            () -> BslQueryResultTypes.refreshModule(resource, module, recompute, cancellation));
    }

    private static final java.util.Map<Method, Long> EXTERNAL_RETURN_REVISIONS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Обновление общей модели потребителя «см.» после изменения рассчитанного возврата цели. */
    static boolean refreshDocReturnConsumer(Resource resource, URI consumer)
    {
        if (resource == null || org.eclipse.swt.widgets.Display.getCurrent() != null
            || resource.getContents().isEmpty() || !(resource.getContents().get(0) instanceof Module module)
            || !BslDocCommentComputedTypes.isExtendedTypesEnabled(module)
            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem tree))
        {
            return false;
        }
        Method found = null;
        for (Method candidate : module.allMethods())
            if (consumer.equals(EcoreUtil.getURI(candidate)))
            {
                found = candidate;
                break;
            }
        if (found == null)
        {
            return false;
        }
        Method method = found;
        Object lock = Global.invoke(resource, "getLock"); //$NON-NLS-1$
        if (lock == null)
        {
            return false;
        }
        boolean[] updated = { false };
        ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
        {
            updated[0] = tree.recomputeDependent(module, method, true, CancelIndicator.NullImpl);
            if (updated[0])
                BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
            return updated[0];
        });
        if (updated[0])
        {
            FunctionReturnTypes.invalidatePublishedReturnContext(resource.getURI());
            BslDocCommentComputedTypes.bumpTypesGeneration();
        }
        return updated[0];
    }

    /** Спросить возвраты вызовов в присваиваниях выбранной переменной, без открытия их подсказок. */
    static void requestVariableReturnSources(Resource resource, Variable variable, Method method, int offset,
        String variableKey)
    {
        if (method == null || !(resource instanceof org.eclipse.xtext.resource.XtextResource xtext)
            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem tree))
            return;
        Object lock = Global.invoke(resource, "getLock");
        if (lock == null)
            return;
        ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
        {
            var dfa = xtext.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class);
            var owner = (com._1c.g5.v8.dt.bsl.model.resource.owner.IBslOwnerComputerService)
                service(tree, "ownerComputerService");
            if (dfa == null || owner == null)
                return false;
            java.util.Map<String, FunctionReturnTypes.Target> targets = new java.util.LinkedHashMap<>();
            for (var statement : EcoreUtil2.getAllContentsOfType(method,
                com._1c.g5.v8.dt.bsl.model.SimpleStatement.class))
            {
                var node = NodeModelUtils.findActualNodeFor(statement);
                if (node == null || node.getOffset() > offset || statement.getRight() == null
                    || !(statement.getLeft() instanceof StaticFeatureAccess left)
                    || left.getName() == null || !left.getName().equalsIgnoreCase(variable.getName()))
                    continue;
                Set<Invocation> calls = new java.util.LinkedHashSet<>();
                if (statement.getRight() instanceof Invocation invocation)
                    calls.add(invocation);
                calls.addAll(EcoreUtil2.getAllContentsOfType(statement.getRight(), Invocation.class));
                for (Invocation invocation : calls)
                {
                    if (invocation.getMethodAccess() == null)
                        continue;
                    for (FeatureEntry entry : com._1c.g5.v8.dt.bsl.util.BslUtil.getRealObject(
                        invocation.getMethodAccess(), method, dfa, owner, true))
                    {
                        FunctionReturnTypes.Target target = FunctionReturnTypes.targetOf(entry.getFeature(), 0);
                        if (target != null && target.exported() != null)
                            targets.put(target.key(), target);
                    }
                }
            }
            FunctionReturnTypes.rememberVariableSources(variableKey, targets.values());
            if (!targets.isEmpty())
                org.eclipse.swt.widgets.Display.getDefault().asyncExec(() ->
                    targets.values().forEach(target -> FunctionReturnTypes.requestFunction(target, false)));
            return true;
        });
    }

    /** Обновляет штатные состояния вызывающего метода после уточнения внешнего возврата. */
    static void refreshExternalFunctionTypes(Resource resource, int offset)
    {
        refreshExternalFunctionTypes(resource, offset, CancelIndicator.NullImpl);
    }

    private static boolean refreshExternalFunctionTypes(Resource resource, int offset, CancelIndicator cancellation)
    {
        if (cancellation.isCanceled())
            throw new org.eclipse.core.runtime.OperationCanceledException();
        long revision = FunctionReturnTypes.semanticRevision();
        if (revision == 0 || org.eclipse.swt.widgets.Display.getCurrent() != null
            || !(resource instanceof org.eclipse.xtext.resource.XtextResource xtext)
            || !(BslNodeLookup.rootAst(resource) instanceof Module module)
            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem tree))
            return false;
        Object lock = Global.invoke(resource, "getLock");
        if (lock == null)
            return false;
        Method selected = offset < 0 ? null : EcoreUtil2.getContainerOfType(
            BslNodeLookup.containedAt(new org.eclipse.xtext.resource.EObjectAtOffsetHelper(), xtext, offset), Method.class);
        boolean[] changed = { false };
        ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
        {
            List<Method> refreshed = new ArrayList<>();
            var dfa = xtext.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class);
            var owner = (com._1c.g5.v8.dt.bsl.model.resource.owner.IBslOwnerComputerService)
                service(tree, "ownerComputerService");
            if (dfa == null || owner == null)
                return false;
            for (Method method : new ArrayList<>(module.allMethods()))
            {
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                if (offset >= 0 && method != selected
                    || Long.valueOf(revision).equals(EXTERNAL_RETURN_REVISIONS.get(method)))
                    continue;
                boolean affected = false;
                for (Invocation invocation : EcoreUtil2.getAllContentsOfType(method, Invocation.class))
                {
                    if (cancellation.isCanceled())
                        throw new org.eclipse.core.runtime.OperationCanceledException();
                    if (invocation.getMethodAccess() == null
                        || !FunctionReturnTypes.hasSemanticReturnName(invocation.getMethodAccess().getName()))
                        continue;
                    for (FeatureEntry entry : com._1c.g5.v8.dt.bsl.util.BslUtil.getRealObject(
                        invocation.getMethodAccess(), method, dfa, owner, true))
                    {
                        if (cancellation.isCanceled())
                            throw new org.eclipse.core.runtime.OperationCanceledException();
                        if (entry.getFeature() instanceof com._1c.g5.v8.dt.mcore.Method exported
                            && !FunctionReturnTypes.semanticReturnTypes(exported).isEmpty())
                            affected = true;
                    }
                }
                if (affected && !tree.recomputeDependent(module, method, cancellation))
                {
                    if (cancellation.isCanceled())
                        throw new org.eclipse.core.runtime.OperationCanceledException();
                    continue;
                }
                if (cancellation.isCanceled())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                changed[0] |= affected;
                refreshed.add(method);
            }
            if (cancellation.isCanceled())
                throw new org.eclipse.core.runtime.OperationCanceledException();
            if (changed[0])
                BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
            for (Method method : refreshed)
                EXTERNAL_RETURN_REVISIONS.put(method, revision);
            return true;
        });
        if (changed[0])
            BslDocCommentComputedTypes.bumpTypesGeneration();
        return changed[0];
    }

    /**
     * Перед автодополнением: если метод под кареткой ссылается «см.» на функцию, сменившую
     * версию после его последнего расчёта, — пересчитать только его (и его вызывающих) штатным
     * частичным расчётом; если расчёт модуля был отменён — модуль целиком. Вызывать в фоновом
     * потоке под {@code readOnly} документа: блокировка перевязки ресурса берётся здесь.
     */
    static void refreshTypesForAssist(Resource resource, int offset,
        java.util.function.Consumer<String> onRecompute)
    {
        refreshQueryTypesForAssist(resource, offset, onRecompute);
        ComfortTreeTypeSystem.StaleTypes stale = resource == null ? null
            : ComfortTreeTypeSystem.StaleTypes.BY_RESOURCE.get(resource);
        if (stale == null || !(resource instanceof org.eclipse.xtext.resource.XtextResource xtext)
            || resource.getContents().isEmpty() || !(resource.getContents().get(0) instanceof Module module)
            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem tree))
            return;
        Object lock = Global.invoke(resource, "getLock"); //$NON-NLS-1$
        if (lock == null)
            return;
        try
        {
            boolean whole;
            synchronized (stale)
            {
                whole = stale.wholeModule;
            }
            // Отмена расчёта — обычное дело (связь со схемой отменяется вводом почти на каждой
            // правке), а следующие расчёты состояния обычно уже вернули: полный пересчёт модуля
            // (7,8 с в модуле БСП, лог 18.10 09:04) — только если у функции состояния правда нет.
            if (whole && !hasFunctionWithoutState(module))
            {
                synchronized (stale)
                {
                    stale.wholeModule = false;
                }
                whole = false;
            }
            if (whole)
            {
                onRecompute.accept("Пересчёт типов модуля…"); //$NON-NLS-1$
                ComfortTreeTypeSystem.SecondPassProgress progress = new ComfortTreeTypeSystem.SecondPassProgress(module, 0);
                try
                {
                    ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
                    {
                        tree.recomputeModuleFully(module, CancelIndicator.NullImpl);
                        ModuleVariableStates.fix(module);
                        BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
                        return true;
                    });
                }
                finally
                {
                    progress.finish();
                }
                ComfortTreeTypeSystem.StaleTypes.clear(resource);
                BslDocCommentComputedTypes.bumpTypesGeneration();
                return;
            }
            Method method = EcoreUtil2.getContainerOfType(
                BslNodeLookup.containedAt(new org.eclipse.xtext.resource.EObjectAtOffsetHelper(), xtext, offset),
                Method.class);
            if (method == null || method.getName() == null)
                return;
            String key = method.getName().toLowerCase(java.util.Locale.ROOT);
            java.util.Set<String> names;
            int version;
            synchronized (stale)
            {
                version = stale.version;
                if (Integer.valueOf(version).equals(stale.refreshed.get(key)))
                    return;
                names = new java.util.HashSet<>(stale.names);
            }
            List<Method> dependencies = new ArrayList<>();
            collectStaleDependencies(module, method, names,
                java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()), dependencies);
            if (!dependencies.isEmpty())
            {
                onRecompute.accept("Пересчёт типов: " + method.getName() + "…"); //$NON-NLS-1$ //$NON-NLS-2$
                ComfortTreeTypeSystem.SecondPassProgress progress =
                    new ComfortTreeTypeSystem.SecondPassProgress(module, dependencies.size());
                boolean done;
                try
                {
                    done = ComfortTreeTypeSystem.underLinkLock(resource, lock, () ->
                    {
                        for (Method dependency : dependencies)
                        {
                            progress.step(dependency.getName());
                            if (!tree.recomputeDependent(module, dependency, CancelIndicator.NullImpl))
                                return false;
                            // Следующий метод должен разрешать «см.» уже по свежему возврату.
                            BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
                            BslDocCommentComputedTypes.bumpTypesGeneration();
                            progress.stepDone();
                        }
                        return true;
                    });
                }
                finally
                {
                    progress.finish();
                }
                if (!done)
                    // Подставить метод не удалось — пометку не снимаем.
                    return;
            }
            synchronized (stale)
            {
                stale.refreshed.put(key, version);
            }
        }
        catch (RuntimeException | LinkageError ignored)
        {
            // Пересчёт не удался — список посчитается по тому, что есть в модели.
        }
    }

    /**
     * Только зависимости текущего метода: сначала цели «см.» и обычных вызовов,
     * затем потребитель. Пересчёт одной процедуры не обновляет готовые состояния вызываемых
     * функций, поэтому цепочка «МояТЗ → Яйцо → НовыйБук → параметр процедуры» теряла тип таблицы.
     */
    private static boolean collectStaleDependencies(Module module, Method method, Set<String> names,
        Set<Method> visited, List<Method> ordered)
    {
        if (!visited.add(method))
            return ordered.contains(method);
        Set<Method> dependencies = new java.util.LinkedHashSet<>();
        for (Invocation invocation : EcoreUtil2.getAllContentsOfType(method, Invocation.class))
            if (invocation.getMethodAccess() instanceof StaticFeatureAccess access)
                for (FeatureEntry entry : access.getFeatureEntries())
                    if (entry.getFeature() instanceof Method called
                        && EcoreUtil2.getContainerOfType(called, Module.class) == module)
                        dependencies.add(called);
        for (Method candidate : module.allMethods())
            if (candidate.getName() != null && BslDocCommentComputedTypes.methodReferences(method,
                Set.of(candidate.getName().toLowerCase(Locale.ROOT))))
                dependencies.add(candidate);
        boolean stale = BslDocCommentComputedTypes.methodReferences(method, names);
        for (Method dependency : dependencies)
            if (collectStaleDependencies(module, dependency, names, visited, ordered))
                stale = true;
        if (stale)
            ordered.add(method);
        return stale;
    }

    /** У какой-то функции модуля нет NORMAL-состояния возврата (его стёр отменённый расчёт). */
    private static boolean hasFunctionWithoutState(Module module)
    {
        for (Method method : module.allMethods())
            if (method instanceof com._1c.g5.v8.dt.bsl.model.Function function
                && (function.getFinalReturnState() == null
                    || function.getFinalReturnState().get(TypeSystemMode.NORMAL) == null))
                return true;
        return false;
    }

    static BslTreeTypeSystem peekTreeTypeSystem()
    {
        install();
        try
        {
            IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(URI.createURI("comfort.bsl")); //$NON-NLS-1$
            if (rsp == null)
                return null;
            BslTypeSystemProvider provider = rsp.get(BslTypeSystemProvider.class);
            if (provider == null)
                return null;
            Field field = BslTypeSystemProvider.class.getDeclaredField(TREE_FIELD);
            field.setAccessible(true);
            Object current = field.get(provider);
            return current instanceof BslTreeTypeSystem tree ? tree : null;
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /**
     * Полный {@code installTypeSystem} чужого модуля из нашего прохода (модуль формы из
     * {@code см. …}, модуль цели ссылки).
     * <p>
     * Штатный расчёт параллельный: каждый поток ForkJoin открывает свою транзакцию BM, а
     * вызывающий поток держит свою и ждёт их. Если в это время запрошена служебная операция
     * (деактивация проекта при закрытии EDT), новые транзакции ждут её, а она ждёт нашу —
     * взаимоблокировка (issue 530). Непрерываемая операция платформы не даёт служебной
     * операции начаться и пропускает новые транзакции без ожидания; закрытие дождётся конца
     * расчёта. См. {@link #underNonInterruptableBm}.
     */
    static void installTypeSystemNonInterruptable(BslTreeTypeSystem tree, Module module)
    {
        underNonInterruptableBm(tree, module, () ->
        {
            tree.installTypeSystem(module, CancelIndicator.NullImpl);
            return null;
        });
    }

    /**
     * Наш вызов штатного {@code installTypeSystem} (полного или частичного) под непрерываемой
     * операцией BM — см. {@link #installTypeSystemNonInterruptable}. Непрерываемую операцию берём
     * только внутри транзакции: вне её служебная операция может уже идти, и транзакции ForkJoin
     * попали бы внутрь неё. Поэтому поток без транзакции (фоновый пересчёт для автодополнения)
     * сначала открывает свою: она дожидается служебной операции штатно, а пока открыта —
     * служебная операция не начнётся (зависание при запуске сравнения, issue 1015).
     */
    static <T> T underNonInterruptableBm(BslTreeTypeSystem tree, Module module, java.util.function.Supplier<T> work)
    {
        IBmModelManager models = (IBmModelManager)service(tree, "bmModelManager"); //$NON-NLS-1$
        IProject project = projectOf(module);
        IBmModel model = models != null && project != null ? models.getModel(project) : null;
        BmPlatform platform = models != null ? models.getBmPlatform() : null;
        Object engine = model != null ? Global.invoke(model, "getEngine") : null; //$NON-NLS-1$
        boolean inTransaction = engine != null
            && Global.invoke(engine, "getCurrentTransaction") instanceof IBmTransaction; //$NON-NLS-1$
        if (platform == null || model == null)
            return work.get();
        if (inTransaction)
            return nonInterruptable(platform, work);
        RuntimeException[] failure = { null };
        T result = model.executeReadonlyTask(new AbstractBmTask<T>("comfort.typeRecompute") //$NON-NLS-1$
        {
            @Override
            public T execute(IBmTransaction transaction, IProgressMonitor monitor)
            {
                try
                {
                    return nonInterruptable(platform, work);
                }
                catch (RuntimeException e)
                {
                    // Отмену и прочие исключения расчёта отдаём вызывающему как есть, без обёртки BM.
                    failure[0] = e;
                    return null;
                }
            }
        }, true);
        if (failure[0] != null)
            throw failure[0];
        return result;
    }

    private static <T> T nonInterruptable(BmPlatform platform, java.util.function.Supplier<T> work)
    {
        Object token = platform.beginNonInterruptableOperation();
        try
        {
            return work.get();
        }
        finally
        {
            platform.finishNonInterruptableOperation(token);
        }
    }

    private static void enrichExportModuleVariables(BslTreeTypeSystem self, Module module)
    {
        List<DeclareStatement> declares = new ArrayList<>();
        for (DeclareStatement declare : module.allDeclareStatements())
        {
            if (declare == null)
                continue;
            org.eclipse.emf.common.util.EList<ExplicitVariable> variables = declare.getVariables();
            if (variables == null || variables.isEmpty())
                continue;
            for (ExplicitVariable variable : variables)
            {
                if (variable != null && variable.isExport())
                {
                    declares.add(declare);
                    break;
                }
            }
        }
        if (declares.isEmpty())
            return;

        IProject project = projectOf(module);
        if (project == null)
            return;
        IScopeProvider scopeProvider = (IScopeProvider)service(self, "scopeProvider"); //$NON-NLS-1$
        IQualifiedNameConverter nameConverter =
            (IQualifiedNameConverter)service(self, "qualifiedNameConverter"); //$NON-NLS-1$
        BslMultiLineCommentDocumentationProvider commentProvider =
            (BslMultiLineCommentDocumentationProvider)service(self, "commentProvider"); //$NON-NLS-1$
        IV8ProjectManager v8ProjectManager =
            (IV8ProjectManager)service(self, "v8ProjectManager"); //$NON-NLS-1$
        if (scopeProvider == null || nameConverter == null || commentProvider == null
            || v8ProjectManager == null)
            return;

        IScope typeScope = scopeProvider.getScope(module,
            McorePackage.Literals.ABSTRACT_METHOD__RET_VAL_TYPE);
        boolean oldFormat = isOldCommentFormat(self, project);
        ExportModuleVariablesPass pass = new ExportModuleVariablesPass(module, declares,
            typeScope, scopeProvider, nameConverter, commentProvider, v8ProjectManager,
            oldFormat);
        runInTransaction(self, project, pass);
    }

    /**
     * Боковой {@code // …} на {@code DeclareStatement}: штатный {@code computeCommentTypes}
     * без узла берёт узел {@link Block} (модуль тоже {@code Block}).
     */
    private static Collection<TypeItem> computeDeclareSideCommentTypes(DeclareStatement declare,
        IScope typeScope, IScopeProvider scopeProvider, IQualifiedNameConverter nameConverter,
        BslMultiLineCommentDocumentationProvider commentProvider,
        IV8ProjectManager v8ProjectManager, boolean oldFormat, BmOperationContext context)
    {
        Block block = EcoreUtil2.getContainerOfType(declare, Block.class);
        ICompositeNode blockNode = block != null ? NodeModelUtils.findActualNodeFor(block) : null;
        Collection<TypeItem> types = TypeSystemUtil.computeCommentTypes(declare, typeScope,
            scopeProvider, nameConverter, commentProvider, v8ProjectManager, oldFormat, context);
        if (types != null && !types.isEmpty())
            return types;
        if (blockNode != null)
        {
            types = TypeSystemUtil.computeCommentTypes(declare, blockNode, typeScope, scopeProvider,
                nameConverter, commentProvider, v8ProjectManager, oldFormat, context);
            if (types != null && !types.isEmpty())
                return types;
        }
        return types != null ? types : List.of();
    }

    /**
     * Проход по модулю после штатного расчёта: свойства, созданные по вызовам
     * {@code Вставить} / {@code Добавить}, дополняются типами из бокового комментария.
     */
    static void enrich(BslTreeTypeSystem self, Module module, Method scope)
    {
        if (module == null || module.eIsProxy())
            return;
        try
        {
            IProject project = projectOf(module);
            if (project == null)
                return;
            // Колонка без ОписаниеТипов — Произвольный в самой модели, независимо от флажка
            // расширенных типов: подсказка читает типы свойства, а не список computeTypes (#1156).
            EObject typed = scope != null ? scope : module;
            boolean[] changed = {false};
            runInTransaction(self, project, context -> changed[0] = stampUntypedColumns(typed));
            try
            {
            IScopeProvider scopeProvider = (IScopeProvider)service(self, "scopeProvider"); //$NON-NLS-1$
            IQualifiedNameConverter nameConverter =
                (IQualifiedNameConverter)service(self, "qualifiedNameConverter"); //$NON-NLS-1$
            BslMultiLineCommentDocumentationProvider commentProvider =
                (BslMultiLineCommentDocumentationProvider)service(self, "commentProvider"); //$NON-NLS-1$
            IV8ProjectManager v8ProjectManager =
                (IV8ProjectManager)service(self, "v8ProjectManager"); //$NON-NLS-1$
            if (scopeProvider == null || nameConverter == null || commentProvider == null
                || v8ProjectManager == null)
                return;

            EObject root = scope != null ? scope : module;
            PropertyDescriptions.of(module).clear(scope);
            List<Invocation> candidates = new ArrayList<>();
            for (Invocation invocation : EcoreUtil2.getAllContentsOfType(root, Invocation.class))
                if (insertedKey(invocation) != null)
                    candidates.add(invocation);
            if (candidates.isEmpty())
                return;

            IScope typeScope = scopeProvider.getScope(module,
                McorePackage.Literals.ABSTRACT_METHOD__RET_VAL_TYPE);
            boolean oldFormat = isOldCommentFormat(self, project);
            Pass pass = new Pass(candidates, typeScope, scopeProvider, nameConverter,
                commentProvider, v8ProjectManager, oldFormat);
            runInTransaction(self, project, pass);
            }
            finally
            {
                // Разбор «Ссылка.Префикс» запоминается, пока у вызывающего ещё узкий тип
                // возврата. Снимается после переноса состава, иначе проверка читает заглушку.
                if (changed[0])
                    runInTransaction(self, project, context -> releaseFeatureEntries(module));
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    /**
     * Имя ключа структуры или колонки.
     * Разбор литерала — как у EDT в {@code expandStructureType}: кавычки снимаются, остаток
     * прогоняется через {@link BslCommentUtils#trim}.
     */
    private static String insertedKey(Invocation invocation)
    {
        return literalKey(insertedKeyLiteral(invocation));
    }

    private static String literalKey(StringLiteral literal)
    {
        if (literal == null || literal.getLines().size() != 1)
            return null;
        String line = literal.getLines().get(0);
        if (line == null || line.length() < 2)
            return null;
        Triple<String, Integer, Integer> trimmed =
            BslCommentUtils.trim(line.substring(1, line.length() - 1));
        String key = trimmed != null ? trimmed.getFirst() : null;
        return key == null || key.isEmpty() ? null : key;
    }

    private static StringLiteral insertedKeyLiteral(Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return null;
        String name = access.getName();
        if (name == null || !KEY_METHODS.contains(name.toLowerCase(Locale.ROOT)))
            return null;
        List<Expression> params = invocation.getParams();
        if (!params.isEmpty() && params.get(0) instanceof StringLiteral literal)
            return literal;
        // Вставить у коллекции колонок принимает позицию перед именем.
        return isInsert(name) && (isColumnCollection(access.getSource()) || ColumnRenames.aliasedColumnOwner(invocation) != null)
            && params.size() > 1 && params.get(1) instanceof StringLiteral literal ? literal : null;
    }

    private static boolean isInsert(String name)
    {
        return "Вставить".equalsIgnoreCase(name) || "Insert".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isColumnCollection(Expression expression)
    {
        return expression instanceof DynamicFeatureAccess access
            && ("Колонки".equalsIgnoreCase(access.getName()) || "Columns".equalsIgnoreCase(access.getName())); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Описания из Pass; после перезапуска тип может быть восстановлен EDT раньше нашего прохода. */
    private static String propertyDescription(Property property, EObject context)
    {
        String templateDescription = BslTemplateTypes.propertyDescription(property);
        if (templateDescription != null)
            return templateDescription;
        if (!(property instanceof DerivedProperty derived)
            || !(derived.getSource() instanceof BslDerivedPropertySource source)
            || source.getModuleUri() == null)
            return null;
        PropertyDescriptions descriptions = PropertyDescriptions.forModuleUri(URI.createURI(source.getModuleUri()));
        if (!descriptions.contains(property))
        {
            return readPropertySourceDescription(property, source, context);
        }
        return descriptions.get(property);
    }

    /** Холодный индекс: строго по сохранённому месту создания, тем же чтением строки, что в Pass. */
    private static String readPropertySourceDescription(Property property, BslDerivedPropertySource source,
        EObject context)
    {
        Module module = moduleFromSourceUri(URI.createURI(source.getModuleUri()), context);
        if (module == null)
            return null;
        // Внутри разбора комментария (commentFieldDescription) наш же хук возврата собирает
        // секцию и спрашивает описания снова — не входим повторно и не кэшируем пустое.
        if (COMMENT_FIELD_PARSE.get() != null)
            return null;
        // Источник есть и у полей документирующего комментария: там смещение указывает
        // на комментарий, а не на Вставить/Добавить. Пустой результат тоже сохраняем.
        // Кэш привязан к исходному Resource и сбрасывается Xtext при его изменении.
        String key = "tormozit.bslPropertySourceDescription\n" + PropertyDescriptions.key(property); //$NON-NLS-1$
        return PROPERTY_SOURCE_DESCRIPTIONS.get(key, module.eResource(),
            () -> readPropertySourceDescription(property, source, module));
    }

    private static final OnChangeEvictingCache PROPERTY_SOURCE_DESCRIPTIONS = new OnChangeEvictingCache();

    /**
     * Функции, пройденные {@link #originalPropertyDescription}: исходное свойство само может вести в другую
     * функцию, а «см.» двух функций друг на друга замкнули бы обход. Живёт на время одного внешнего вызова.
     */
    private static final ThreadLocal<java.util.Set<String>> ORIGINAL_DESCRIPTION_VISITED = new ThreadLocal<>();

    /**
     * Свойство из слитого типа «см. Функция»: место его создания — функция и смещение 0 (поле
     * секции, собранной нашим слиянием), а описание лежит у исходного свойства — в
     * {@code Вставить} внутри другой функции, откуда пришла структура (18.10: «для списка» у
     * «ДобавлятьПанельБыстрыхОтборов2» из «Яйцо» через «см. Новый123…» не показывалось).
     * Берём одноимённое свойство из рассчитанного типа функции с его настоящим местом создания.
     */
    private static String originalPropertyDescription(Property property, Method function, Module module)
    {
        java.util.Set<String> visited = ORIGINAL_DESCRIPTION_VISITED.get();
        boolean owner = visited == null;
        if (owner)
        {
            visited = new java.util.HashSet<>();
            ORIGINAL_DESCRIPTION_VISITED.set(visited);
        }
        try
        {
            if (!visited.add(functionKey(function, module)))
                return null;
            for (OriginalProperty original : originalProperties(property, function, module))
            {
                String description = readPropertySourceDescription(original.property(), original.source(),
                    original.module());
                if (description != null)
                    return description;
            }
            return null;
        }
        finally
        {
            if (owner)
                ORIGINAL_DESCRIPTION_VISITED.remove();
        }
    }

    /** Ключ функции для обхода исходных свойств: модуль + имя без учёта регистра. */
    private static String functionKey(Method function, Module module)
    {
        Resource resource = module.eResource();
        return (resource == null ? "" : resource.getURI().trimFragment().toString()) //$NON-NLS-1$
            + '#' + String.valueOf(function.getName()).toLowerCase(java.util.Locale.ROOT);
    }

    /** Исходное свойство слитого типа с его настоящим местом создания. */
    private record OriginalProperty(Property property, BslDerivedPropertySource source, Module module)
    {
    }

    /** Одноимённые свойства из рассчитанного типа функции, см. {@link #originalPropertyDescription}. */
    private static List<OriginalProperty> originalProperties(Property property, Method function, Module module)
    {
        List<?> types = property.getName() == null ? null : BslDocCommentComputedTypes.cachedTypesFor(function);
        if (types == null)
            return List.of();
        List<OriginalProperty> result = new ArrayList<>();
        collectOriginalProperties(property, types, module,
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()), result);
        return result;
    }

    /** Вложенные структуры и колонки: TypeSection.fill раскрывает у таблицы свойства строки. */
    private static void collectOriginalProperties(Property property, List<?> types, Module module,
        Set<Type> visited, List<OriginalProperty> result)
    {
        for (Object item : types)
        {
            if (!(item instanceof Type type) || type.eIsProxy() || !visited.add(type))
                continue;
            Type owner = BslDocCommentComputedTypes.fillPropertyOwner(List.of(type), false);
            if (owner == null || owner.getContextDef() == null)
                continue;
            for (Property candidate : owner.getContextDef().allProperties())
            {
                if (!(candidate instanceof DerivedProperty derived)
                    || !(derived.getSource() instanceof BslDerivedPropertySource origin)
                    || origin.getModuleUri() == null)
                    continue;
                if (candidate != property && property.getName().equalsIgnoreCase(candidate.getName()))
                {
                    Module originModule = moduleOf(module, URI.createURI(origin.getModuleUri()).trimFragment());
                    if (originModule != null)
                        result.add(new OriginalProperty(candidate, origin, originModule));
                }
                if (candidate.getTypeContainer() != null)
                    collectOriginalProperties(property, candidate.getTypeContainer().allTypes(), module,
                        visited, result);
            }
        }
    }

    /** Модуль по URI: текущая модель или уже подготовленная чужая. */
    private static Module moduleOf(Module module, URI uri)
    {
        Resource resource = module.eResource();
        if (resource != null && uri.equals(resource.getURI().trimFragment()))
            return module;
        XtextResource other = ForeignModuleModel.peek(uri, resource, false);
        return other != null && other.getParseResult() != null
            && other.getParseResult().getRootASTElement() instanceof Module found ? found : null;
    }

    private static String readPropertySourceDescription(Property property, BslDerivedPropertySource source,
        Module module)
    {
        Block block = module;
        if (source.getMethodName() != null && !source.getMethodName().isEmpty())
        {
            block = null;
            for (Method method : module.allMethods())
            {
                if (source.getMethodName().equalsIgnoreCase(method.getName()))
                {
                    block = method;
                    break;
                }
            }
        }
        ICompositeNode node = block == null ? null : NodeModelUtils.findActualNodeFor(block);
        if (node == null)
        {
            return null;
        }
        int offset = node.getTotalOffset() + source.getLocalOffset();
        if (offset < node.getTotalOffset() || offset >= node.getTotalEndOffset())
        {
            return null;
        }
        var leaf = BslNodeLookup.leafAt(node, offset);
        EObject semantic = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
        Invocation invocation = EcoreUtil2.getContainerOfType(semantic, Invocation.class);
        if (invocation == null && block instanceof Method method)
        {
            // Свойство по полю документирующего комментария: «* Поле - Тип - описание».
            String description = commentFieldDescription(property, source, method, module);
            if (description == null)
                description = originalPropertyDescription(property, method, module);
            PropertyDescriptions.forModuleUri(URI.createURI(source.getModuleUri())).put(property, description);
            return description;
        }
        if (invocation == null || !property.getName().equalsIgnoreCase(insertedKey(invocation)))
        {
            return null;
        }
        Statement statement = EcoreUtil2.getContainerOfType(invocation, Statement.class);
        List<String> lines = sideCommentLines(statement);
        String description = sideCommentDescription(lines);
        PropertyDescriptions.forModuleUri(URI.createURI(source.getModuleUri())).put(property, description);
        return description;
    }

    /**
     * Описание поля документирующего комментария метода, по которому EDT создал свойство.
     * Комментарий разбирает сам EDT ({@code BslCommentUtils.parseTemplateComment}); поле
     * узнаём по месту создания так же, как его считает
     * {@code BslDocumentationComment.createDerivedPropertySource}: смещение имени поля +
     * смещение его строки. Поля ищутся в параметрах и в возвращаемом значении, на всю глубину.
     */
    private static String commentFieldDescription(Property property, BslDerivedPropertySource source,
        Method method, Module module)
    {
        COMMENT_FIELD_PARSE.set(Boolean.TRUE);
        try
        {
            return commentFieldDescriptionImpl(property, source, method, module);
        }
        catch (Throwable ignored)
        {
            return null;
        }
        finally
        {
            COMMENT_FIELD_PARSE.remove();
        }
    }

    private static final ThreadLocal<Boolean> COMMENT_FIELD_PARSE = new ThreadLocal<>();

    private static String commentFieldDescriptionImpl(Property property, BslDerivedPropertySource source,
        Method method, Module module)
    {
        TypeSection.FieldDefinition field = commentField(property, source, method, module);
        return field != null ? fieldDescriptionText(field) : null;
    }

    /** Ссылка «см. …» из типов поля комментария и метод, в области которого её разрешать. */
    record PropertySeeLink(Method method, LinkPart link, boolean parameter, boolean arrayElement, boolean valueType)
    {
        PropertySeeLink(Method method, LinkPart link)
        {
            this(method, link, false, false, false);
        }
    }

    /** Синтаксис источников и комментариев текущего прохода. Типы по ссылкам считаются при чтении. */
    private static final class PropertyCommentPass
    {
        private final Module localModule;
        private final XtextResource localResource;
        private final IParseResult localParse;
        private final String localUri;
        private final Map<Method, BslDocumentationComment> methodComments = new IdentityHashMap<>();
        private final Map<Function, DocumentedStructureReturn> documentedStructureReturns = new IdentityHashMap<>();
        private final Map<Statement, BslDocumentationComment.ReturnSection> sideComments = new IdentityHashMap<>();
        private Map<String, Method> localMethods;
        private final Map<Method, Map<Integer, SourceInvocation>> localSources = new IdentityHashMap<>();

        PropertyCommentPass(Module module)
        {
            localModule = module;
            localResource = module.eResource() instanceof XtextResource resource ? resource : null;
            localParse = localResource == null ? null : localResource.getParseResult();
            localUri = localResource == null || localResource.getURI() == null ? null : localResource.getURI().toString();
        }

        boolean local(Module module)
        {
            return module == localModule && localParse != null && localParse.getRootASTElement() == module
                && module.eResource() == localResource && localResource.getParseResult() == localParse;
        }

        Module sourceModule(BslDerivedPropertySource source, EObject context)
        {
            if (context != null && context.eResource() == localResource && source.getModuleUri().equals(localUri)
                && local(localModule))
                return localModule;
            return moduleFromSourceUri(URI.createURI(source.getModuleUri()), context);
        }

        Method localMethod(String name)
        {
            if (name == null || name.isEmpty())
                return null;
            if (localMethods == null)
            {
                Map<String, Method> methods = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                for (Method method : localModule.allMethods())
                    if (method.getName() != null)
                        methods.putIfAbsent(method.getName(), method);
                localMethods = methods;
            }
            return localMethods.get(name);
        }

        SourceInvocation localSource(Method method, BslDerivedPropertySource source)
        {
            Map<Integer, SourceInvocation> offsets = localSources.computeIfAbsent(method, ignored -> new HashMap<>());
            int offset = source.getLocalOffset();
            SourceInvocation known = offsets.get(offset);
            boolean hit = known != null || offsets.containsKey(offset);
            BslLiteralValues.recordPropertySourceLookup(hit);
            if (hit)
                return known;
            Invocation invocation = invocationAtSource(source, method);
            SourceInvocation found = invocation == null ? null : new SourceInvocation(invocation);
            offsets.put(offset, found);
            return found;
        }

        List<PropertySeeLink> localLinks(Property property, Method method, SourceInvocation source)
        {
            if (!property.getName().equalsIgnoreCase(source.key))
                return List.of();
            if (source.links == null)
            {
                var section = sideComment(source.invocation, localModule);
                List<PropertySeeLink> links = new ArrayList<>();
                collectReturnSeeLinks(section, method, new java.util.LinkedHashSet<>(), links);
                source.links = List.copyOf(links);
            }
            return source.links;
        }

        private static final class SourceInvocation
        {
            private final Invocation invocation;
            private final String key;
            private List<PropertySeeLink> links;

            SourceInvocation(Invocation invocation)
            {
                this.invocation = invocation;
                key = insertedKey(invocation);
            }
        }

        BslDocumentationComment methodComment(Method method, Module module)
        {
            if (!methodComments.containsKey(method))
                methodComments.put(method, parseMethodComment(method, module));
            return methodComments.get(method);
        }

        BslDocumentationComment.ReturnSection sideComment(Invocation invocation, Module module)
        {
            Statement statement = EcoreUtil2.getContainerOfType(invocation, Statement.class);
            if (statement == null)
                return null;
            if (!sideComments.containsKey(statement))
                sideComments.put(statement, sideCommentReturnSection(statement, module));
            return sideComments.get(statement);
        }
    }

    /**
     * Ссылки «см. …» в типе свойства: из бокового комментария {@code Вставить/Добавить} или из поля
     * документирующего комментария метода, по которому создано свойство (issue 828).
     */
    static List<PropertySeeLink> propertySeeLinks(Property property, EObject context)
    {
        return propertySeeLinks(property, context, null);
    }

    private static List<PropertySeeLink> propertySeeLinks(Property property, EObject context, PropertyCommentPass pass)
    {
        if (!(property instanceof DerivedProperty derived)
            || !(derived.getSource() instanceof BslDerivedPropertySource source)
            || source.getModuleUri() == null || source.getMethodName() == null
            || source.getMethodName().isEmpty())
            return List.of();
        Module module = pass == null ? moduleFromSourceUri(URI.createURI(source.getModuleUri()), context)
            : pass.sourceModule(source, context);
        if (module == null)
            return List.of();
        COMMENT_FIELD_PARSE.set(Boolean.TRUE);
        try
        {
            boolean local = pass != null && pass.local(module);
            Method method = local ? pass.localMethod(source.getMethodName()) : null;
            if (local)
            {
                if (method == null)
                    return List.of();
                var localSource = pass.localSource(method, source);
                if (localSource != null)
                    return pass.localLinks(property, method, localSource);
            }
            List<PropertySeeLink> result = new ArrayList<>();
            Set<String> seen = new java.util.LinkedHashSet<>();
            Set<String> visited = new HashSet<>();
            if (local)
                collectDocumentedPropertyLinks(property, source, module, method, seen, result, visited, pass);
            else
                collectPropertySeeLinks(property, source, module, seen, result, visited, pass);
            return result;
        }
        catch (Throwable ignored)
        {
            return List.of();
        }
        finally
        {
            COMMENT_FIELD_PARSE.remove();
        }
    }

    private static void collectPropertySeeLinks(Property property, BslDerivedPropertySource source, Module module,
        java.util.Set<String> seen, List<PropertySeeLink> result, java.util.Set<String> visited, PropertyCommentPass pass)
    {
        boolean local = pass != null && pass.local(module);
        Method method = local ? pass.localMethod(source.getMethodName()) : methodNamed(module, source.getMethodName());
        if (method == null)
            return;
        // Как readPropertySourceDescription: вызов в месте создания → боковой комментарий,
        // нет вызова → поле документирующего комментария метода.
        if (local)
        {
            var localSource = pass.localSource(method, source);
            if (localSource != null)
            {
                for (PropertySeeLink link : pass.localLinks(property, method, localSource))
                    if (seen.add(link.link().getLinkText()))
                        result.add(link);
                return;
            }
        }
        Invocation invocation = local ? null : invocationAtSource(source, method);
        if (invocation != null)
        {
            if (property.getName().equalsIgnoreCase(insertedKey(invocation)))
            {
                var section = pass == null ? sideCommentReturnSection(invocation, module)
                    : pass.sideComment(invocation, module);
                collectReturnSeeLinks(section, method, seen, result);
            }
            return;
        }
        collectDocumentedPropertyLinks(property, source, module, method, seen, result, visited, pass);
    }

    private static void collectDocumentedPropertyLinks(Property property, BslDerivedPropertySource source, Module module,
        Method method, Set<String> seen, List<PropertySeeLink> result, Set<String> visited, PropertyCommentPass pass)
    {
        BslDocumentationComment comment = pass == null ? parseMethodComment(method, module)
            : pass.methodComment(method, module);
        TypeSection.FieldDefinition field = commentField(property, source, comment);
        int before = result.size();
        if (field != null)
        {
            LinkPart valueType = singleFieldTypeLink(field);
            if (valueType != null && seen.add(valueType.getLinkText()))
                result.add(new PropertySeeLink(method, valueType, false, false, true));
            collectSeeLinks(field.getDescription(), method, seen, result);
            for (TypeSection section : field.getTypeSections())
                collectSeeLinks(section, method, seen, result);
            collectArrayElementLinks(field, method, result);
            if (result.size() > before)
                return;
        }
        // Ни вызова, ни ссылок в поле: свойство из слитого типа «см. Функция» — ссылки у исходного
        // свойства, как в originalPropertyDescription (18.10: без «: Лук()» у «ДобавлятьПанельБыстрыхОтборов2»).
        // Поле собранной слиянием секции «см.» не хранит: после пересчёта метода перед подсказкой
        // свойство приходит оттуда, и конструктор пропадал (18.10 10:41, foundCommentField).
        // Повтор функции — замкнутые друг на друга «см.», дальше не идём.
        if (visited.add(functionKey(method, module)))
        {
            for (OriginalProperty original : originalProperties(property, method, module))
                collectPropertySeeLinks(original.property(), original.source(), original.module(), seen, result,
                    visited, pass);
        }
    }

    private static LinkPart singleFieldTypeLink(TypeSection.FieldDefinition field)
    {
        var sections = field.getTypeSections();
        if (sections.size() != 1)
            return null;
        var definitions = sections.iterator().next().getTypeDefinitions();
        return definitions.size() == 1 && definitions.get(0) instanceof TypeSection.LinkContainsTypeDefinition definition
            && definition.getFieldDefinitionExtension().isEmpty() ? definition.getLink() : null;
    }

    /** В «Массив из см. …» ссылка находится среди вложенных определений типа. */
    private static void collectArrayElementLinks(TypeSection.FieldDefinition field, Method method, List<PropertySeeLink> result)
    {
        List<TypeSection.TypeDefinition> arrays = field.getTypeSections().stream()
            .flatMap(section -> section.getTypeDefinitions().stream())
            .filter(definition -> "Массив".equalsIgnoreCase(definition.getTypeName()) //$NON-NLS-1$
                || "Array".equalsIgnoreCase(definition.getTypeName())).toList(); //$NON-NLS-1$
        if (arrays.stream().anyMatch(array -> array.getContainTypes().isEmpty()
            || array.getContainTypes().stream().anyMatch(element -> !(element instanceof TypeSection.LinkContainsTypeDefinition))))
            return;
        Set<String> seen = new LinkedHashSet<>();
        for (var array : arrays)
            for (var element : array.getContainTypes())
            {
                LinkPart link = ((TypeSection.LinkContainsTypeDefinition)element).getLink();
                if (link != null && seen.add(link.getLinkText()))
                    result.add(new PropertySeeLink(method, link, false, true, false));
            }
    }

    private static Method methodNamed(Module module, String name)
    {
        if (name == null || name.isEmpty())
            return null;
        for (Method candidate : module.allMethods())
            if (name.equalsIgnoreCase(candidate.getName()))
                return candidate;
        return null;
    }

    private static void collectSeeLinks(TypeSection section, Method method, java.util.Set<String> seen,
        List<PropertySeeLink> result)
    {
        // EDT кладёт «см. …» то в исходное, то в текущее описание раздела типов.
        collectSeeLinks(section.getSourceDescription(), method, seen, result);
        collectSeeLinks(section.getCurrentDescription(), method, seen, result);
        collectSeeLinks(section.getSourceExtensionDescription(), method, seen, result);
        // «Тип - см. Конструктор»: ссылка на состав лежит в самом определении типа.
        for (var definition : section.getTypeDefinitions())
            collectSeeLinks(definition, method, seen, result);
    }

    private static void collectSeeLinks(TypeSection.TypeDefinition definition, Method method,
        java.util.Set<String> seen, List<PropertySeeLink> result)
    {
        LinkPart link = definition.getLinkToExtensionFields();
        if (link != null && seen.add(link.getLinkText()))
            result.add(new PropertySeeLink(method, link));
        for (var nested : definition.getContainTypes())
            collectSeeLinks(nested, method, seen, result);
    }

    private static void collectSeeLinks(BslDocumentationComment.Description description, Method method,
        java.util.Set<String> seen, List<PropertySeeLink> result)
    {
        if (description != null)
            for (Object part : description.getParts())
                if (part instanceof LinkPart link && seen.add(link.getLinkText()))
                    result.add(new PropertySeeLink(method, link));
    }

    /** Вызов {@code Вставить/Добавить} в месте создания свойства — то же чтение, что в описании свойства. */
    private static Invocation invocationAtSource(BslDerivedPropertySource source, Block block)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(block);
        if (node == null)
            return null;
        int offset = node.getTotalOffset() + source.getLocalOffset();
        if (offset < node.getTotalOffset() || offset >= node.getTotalEndOffset())
            return null;
        var leaf = BslNodeLookup.leafAt(node, offset);
        EObject semantic = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
        return EcoreUtil2.getContainerOfType(semantic, Invocation.class);
    }

    /** EDT использует один тип ссылки на источник для описанного поля и колонки из операции Добавить/Вставить. */
    static boolean isColumnAdditionSource(BslDerivedPropertySource source, XtextResource context)
    {
        if (source.getModuleUri() == null || source.getModuleUri().isEmpty())
            return false;
        URI uri = URI.createURI(source.getModuleUri()).trimFragment();
        Resource origin = uri.equals(context.getURI()) ? context : context.getResourceSet() == null ? null
            : context.getResourceSet().getResource(uri, false);
        Module module = origin instanceof XtextResource xtext && xtext.getParseResult() != null
            && xtext.getParseResult().getRootASTElement() instanceof Module parsed ? parsed : null;
        String methodName = source.getMethodName();
        Block block = module == null ? null : methodName == null || methodName.isEmpty()
            ? module : methodNamed(module, methodName);
        Invocation invocation = block == null ? null : invocationAtSource(source, block);
        boolean addition = invocation != null && invocation.getMethodAccess() instanceof DynamicFeatureAccess access
            && (isColumnCollection(access.getSource()) || ColumnRenames.aliasedColumnOwner(invocation) != null)
            && insertedKeyLiteral(invocation) != null;
        return addition;
    }

    /** Объявление типа ключа структуры или колонки в исходном модуле. */
    static BslExpectedTypeQuickFix.Target expectedPropertyTypeTarget(Property property, EObject context,
        boolean columnsOnly)
    {
        var source = property instanceof DerivedProperty derived
            && derived.getSource() instanceof BslDerivedPropertySource bslSource ? bslSource : null;
        if (source == null || property.getName() == null || source.getModuleUri() == null || context.eResource() == null)
            return null;
        URI uri = URI.createURI(source.getModuleUri()).trimFragment();
        // При построении списка исправлений используем модель уже загруженного исходного модуля.
        Resource current = context.eResource();
        Resource origin = uri.equals(current.getURI()) ? current : current.getResourceSet() == null ? null
            : current.getResourceSet().getResource(uri, false);
        Module module = origin != null && origin.isLoaded() && !origin.getContents().isEmpty()
            && origin.getContents().get(0) instanceof Module found ? found : null;
        String methodName = source.getMethodName();
        Block block = module == null ? null : methodName == null || methodName.isEmpty()
            ? module : methodNamed(module, methodName);
        Invocation invocation = block == null ? null : invocationAtSource(source, block);
        if (!columnsOnly && invocation == null && block instanceof Method method)
        {
            var comment = parseMethodComment(method, module);
            var field = commentField(property, source, comment);
            return BslExpectedTypeQuickFix.commentFieldTarget(method, comment, field);
        }
        DynamicFeatureAccess access = invocation != null && invocation.getMethodAccess() instanceof DynamicFeatureAccess call
            ? call : null;
        boolean column = access != null && isColumnCollection(access.getSource());
        Statement statement = null;
        if (access != null && (column || !columnsOnly && isInsert(access.getName()))
            && property.getName().equalsIgnoreCase(insertedKey(invocation)))
            statement = EcoreUtil2.getContainerOfType(invocation, Statement.class);
        var target = statement != null && column ? explicitColumnTypeTarget(invocation) : null;
        if (target == null && statement != null && !columnsOnly)
            target = BslExpectedTypeQuickFix.sideCommentTarget(statement, property.getTypes());
        return target;
    }

    /** Сначала боковой комментарий с типом, затем статическое ОписаниеТипов. */
    static BslExpectedTypeQuickFix.Target explicitColumnTypeTarget(Invocation invocation)
    {
        if (invocation == null || !(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
            || !isColumnCollection(access.getSource()))
            return null;
        String name = access.getName();
        boolean insert = isInsert(name);
        if (!insert && !"Добавить".equalsIgnoreCase(name) && !"Add".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
            return null;

        Statement statement = EcoreUtil2.getContainerOfType(invocation, Statement.class);
        var comment = statement == null ? null : BslExpectedTypeQuickFix.sideCommentTarget(statement, List.of());
        boolean typedComment = comment != null && comment.selectsExistingType();
        // Индексы аргументов и статический конструктор соответствуют expandValueTableAndTreeType в EDT.
        int index = insert ? 2 : 1;
        List<Expression> params = invocation.getParams();
        BslExpectedTypeQuickFix.Target staticType = null;
        if (!typedComment && index < params.size() && params.get(index) instanceof OperatorStyleCreator creator
            && creator.getType() != null && "TypeDescription".equals(McoreUtil.getTypeName(creator.getType())) //$NON-NLS-1$
            && !creator.getParams().isEmpty() && creator.getParams().get(0) instanceof StringLiteral types)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(types);
            if (node != null && node.getLength() >= 2)
            {
                int start = node.getOffset();
                int end = node.getEndOffset();
                String source = node.getRootNode().getText();
                if (source.charAt(start) == '"' && source.charAt(end - 1) == '"')
                    staticType = new BslExpectedTypeQuickFix.Target(EcoreUtil.getURI(types),
                        start + 1, end - start - 2, source.substring(start + 1, end - 1));
            }
        }
        return typedComment ? comment : staticType;
    }

    /**
     * Раздел возвращаемого значения бокового комментария {@code Структура.Вставить("Ключ", …); // см. Конструктор - …}.
     * Комментарий разбирает сам EDT тем же путём, что и тип свойства ({@code TypeSystemUtil.computeCommentTypes}:
     * {@code getCommentAfterObject} по узлу блока + {@code parseTemplateComment} в формате проекта);
     * вызов ищется по месту создания свойства так же, как в {@link #readPropertySourceDescription}.
     */
    private static BslDocumentationComment.ReturnSection sideCommentReturnSection(Invocation invocation, Module module)
    {
        return sideCommentReturnSection(EcoreUtil2.getContainerOfType(invocation, Statement.class), module);
    }

    private static BslDocumentationComment.ReturnSection sideCommentReturnSection(Statement statement, Module module)
    {
        return sideCommentReturnSection(statement, statement, oldCommentFormat(module));
    }

    private static BslDocumentationComment.ReturnSection sideCommentReturnSection(EObject statement, EObject commentOwner,
        boolean oldFormat)
    {
        Block block = statement == null ? null : EcoreUtil2.getContainerOfType(statement, Block.class);
        ICompositeNode blockNode = block == null ? null : NodeModelUtils.findActualNodeFor(block);
        if (blockNode == null || !mayHaveSideComment(commentOwner, blockNode))
            return null;
        List<String> lines = TypeSystemUtil.getCommentAfterObject(commentOwner, blockNode, oldFormat);
        BslDocumentationComment comment = lines == null || lines.isEmpty() ? null
            : BslCommentUtils.parseTemplateComment(lines, oldFormat);
        return comment == null ? null : comment.getReturnSection();
    }


    /** Имена типов из секции возврата бокового комментария присваивания. */
    private static List<String> assignmentCommentTypeNames(Expression value, Module module)
    {
        try
        {
            if (value == null)
                return List.of();
            SimpleStatement statement = EcoreUtil2.getContainerOfType(value, SimpleStatement.class);
            Block block = statement == null ? null : EcoreUtil2.getContainerOfType(statement, Block.class);
            ICompositeNode blockNode = block == null ? null : NodeModelUtils.findActualNodeFor(block);
            if (statement == null || blockNode == null || !mayHaveSideComment(statement, blockNode))
                return List.of();
            boolean oldFormat = oldCommentFormat(module);
            List<String> lines = TypeSystemUtil.getCommentAfterObject(statement, blockNode, oldFormat);
            if (lines == null || lines.isEmpty())
                return List.of();
            BslDocumentationComment comment = BslCommentUtils.parseTemplateComment(lines, oldFormat);
            BslDocumentationComment.ReturnSection section = comment == null ? null : comment.getReturnSection();
            if (section == null || section.getReturnTypes() == null)
                return List.of();
            List<String> names = new ArrayList<>();
            for (var typeSection : section.getReturnTypes())
                for (var definition : typeSection.getTypeDefinitions())
                {
                    String name = definition.getTypeName();
                    if (name != null && !name.isBlank())
                        names.add(name.trim());
                }
            return List.copyOf(names);
        }
        catch (Throwable ignored)
        {
            return List.of();
        }
    }

    /**
     * Штатный {@code getCommentAfterObject} копирует текст всего блока, чтобы найти «//» до LF.
     * Проверяем этот диапазон в тексте корня. Разбор найденного комментария остаётся штатным.
     */
    private static boolean mayHaveSideComment(EObject commentOwner, ICompositeNode blockNode)
    {
        ICompositeNode statementNode = NodeModelUtils.findActualNodeFor(commentOwner);
        ICompositeNode root = blockNode.getRootNode();
        if (statementNode == null || root == null || statementNode.getRootNode() != root)
            return true;
        int rootOffset = root.getTotalOffset();
        int start = statementNode.getTotalEndOffset() - rootOffset;
        int limit = blockNode.getTotalEndOffset() - rootOffset;
        String text = root.getText();
        if (start < blockNode.getTotalOffset() - rootOffset || start < 0 || start > limit || limit > text.length())
            return true;
        for (int i = start; i + 1 < limit; i++)
        {
            char current = text.charAt(i);
            if (current == '\n')
                return false;
            if (current == '/' && text.charAt(i + 1) == '/')
                return true;
        }
        return false;
    }

    /**
     * Ссылки «см. …» раздела возвращаемого значения — как {@code BslDocumentationComment.computeReturnTypes}:
     * типы из разделов типов, а если их нет — из ссылок в описании самого раздела
     * ({@code // см. Конструктор - описание} разбирается именно так).
     */
    private static void collectReturnSeeLinks(BslDocumentationComment.ReturnSection section, Method method,
        java.util.Set<String> seen, List<PropertySeeLink> result)
    {
        if (section == null)
            return;
        for (TypeSection type : section.getReturnTypes())
            collectSeeLinks(type, method, seen, result);
        if (section.getReturnTypes().isEmpty())
            collectSeeLinks(section.getDescription(), method, seen, result);
    }

    /** Ссылки «см. …» в типах параметра метода, на который указывает слово под указателем (issue 828). */
    static List<PropertySeeLink> parameterSeeLinksAt(ITextViewer viewer, int offset)
    {
        if (viewer == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return List.of();
        try
        {
            List<PropertySeeLink> links = ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
                var parse = resource == null ? null : resource.getParseResult();
                ILeafNode leaf = parse == null ? null : BslNodeLookup.leafAt(parse.getRootNode(), offset);
                EObject source = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
                var parameter = BslEditorHyperlinkHook.readyFormalParamAt(source, leaf, offset);
                return parameterSeeLinks(parameter);
            });
            return links != null ? links : List.of();
        }
        catch (Throwable ignored)
        {
            return List.of();
        }
    }

    /** Ссылки «см. …» в типах формального параметра из комментария его метода. */
    private static List<PropertySeeLink> parameterSeeLinks(EObject target)
    {
        if (!(target instanceof com._1c.g5.v8.dt.bsl.model.FormalParam param) || param.eIsProxy())
            return List.of();
        Method method = EcoreUtil2.getContainerOfType(param, Method.class);
        Module module = method == null ? null : EcoreUtil2.getContainerOfType(method, Module.class);
        if (module == null)
            return List.of();
        boolean oldFormat = oldCommentFormat(module);
        BslDocumentationComment comment = parseMethodComment(method, module, oldFormat);
        List<PropertySeeLink> result = parameterSeeLinks(comment, method, param.getName());
        if (result.isEmpty() && !oldFormat)
            result = parameterSeeLinks(parseMethodComment(method, module, true), method, param.getName());
        return result;
    }

    private static List<PropertySeeLink> parameterSeeLinks(BslDocumentationComment comment, Method method, String name)
    {
        var definition = comment == null || comment.getParametersSection() == null ? null
            : comment.getParametersSection().getParameterByName(name);
        if (definition == null)
            return List.of();
        List<PropertySeeLink> result = new ArrayList<>();
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (TypeSection section : definition.getTypeSections())
            collectSeeLinks(section, method, seen, result);
        collectSeeLinks(definition.getDescription(), method, seen, result);
        return result.stream().map(link -> new PropertySeeLink(link.method(), link.link(), true, false, false)).toList();
    }

    enum OpenReturnKind
    {
        STRUCTURE("Structure", "Структура"),
        VALUE_TABLE("ValueTable", "ТаблицаЗначений"),
        VALUE_TREE("ValueTree", "ДеревоЗначений");

        private final String english;
        private final String russian;

        OpenReturnKind(String english, String russian)
        {
            this.english = english;
            this.russian = russian;
        }

        TypeSection.TypeDefinition returnType(BslDocumentationComment comment)
        {
            var result = comment == null ? null : comment.getReturnSection();
            return result == null ? null : singleDefinition(result.getReturnTypes());
        }

        TypeSection.TypeDefinition parameterType(BslDocumentationComment comment, FormalParam parameter)
        {
            return documentedType(comment, List.of(parameter.getName()));
        }

        record DocumentedType(TypeSection.TypeDefinition definition, int nextLine) {}

        TypeSection.TypeDefinition documentedType(BslDocumentationComment comment, List<String> path)
        {
            return documentedType(comment, path, path.isEmpty());
        }

        TypeSection.TypeDefinition documentedType(BslDocumentationComment comment, List<String> path, boolean returnValue)
        {
            var documented = documentedTypeRange(comment, path, returnValue);
            return documented == null ? null : documented.definition();
        }

        /** Путь параметра начинается с его имени, путь результата — с первого вложенного поля. */
        DocumentedType documentedTypeRange(BslDocumentationComment comment, List<String> path, boolean returnValue)
        {
            if (comment == null)
                return null;
            List<TypeSection> sections;
            int nextLine = Integer.MAX_VALUE;
            int firstField;
            if (returnValue)
            {
                var returned = comment.getReturnSection();
                if (returned == null)
                    return null;
                sections = returned.getReturnTypes();
                firstField = 0;
            }
            else
            {
                var parameters = comment.getParametersSection();
                var parameter = parameters == null || path.isEmpty() ? null : parameters.getParameterByName(path.get(0));
                if (parameter == null)
                    return null;
                for (var other : parameters.getParameterDefinitions())
                    if (other.getLineNumber() > parameter.getLineNumber())
                        nextLine = Math.min(nextLine, other.getLineNumber());
                sections = parameter.getTypeSections();
                firstField = 1;
            }
            for (int i = firstField; i < path.size(); i++)
            {
                var parent = onlyDefinition(sections);
                if (parent == null || parent.getLinkToExtensionFields() != null)
                    return null;
                String parentType = parent.getTypeName();
                if (!VALUE_TABLE.accepts(parentType) && !STRUCTURE.accepts(parentType)
                    && !"KeyAndValue".equalsIgnoreCase(parentType) && !"КлючИЗначение".equalsIgnoreCase(parentType))
                    return null;
                String name = path.get(i);
                var fields = parent.getFieldDefinitionExtension().stream()
                    .filter(field -> name.equalsIgnoreCase(field.getName())).toList();
                if (fields.size() != 1)
                    return null;
                var field = fields.get(0);
                for (var sibling : parent.getFieldDefinitionExtension())
                    if (sibling.getLineNumber() > field.getLineNumber())
                        nextLine = Math.min(nextLine, sibling.getLineNumber());
                sections = field.getTypeSections();
            }
            var type = singleDefinition(sections);
            return type == null ? null : new DocumentedType(type, nextLine);
        }

        private TypeSection.TypeDefinition singleDefinition(List<TypeSection> sections)
        {
            var type = onlyDefinition(sections);
            return type != null && accepts(type.getTypeName()) ? type : null;
        }

        private static TypeSection.TypeDefinition onlyDefinition(List<TypeSection> sections)
        {
            var types = sections.stream().flatMap(section -> section.getTypeDefinitions().stream()).toList();
            return types.size() == 1 ? types.get(0) : null;
        }

        private boolean accepts(String name)
        {
            return english.equalsIgnoreCase(name) || russian.equalsIgnoreCase(name)
                || this == STRUCTURE && ("FixedStructure".equalsIgnoreCase(name)
                    || "ФиксированнаяСтруктура".equalsIgnoreCase(name));
        }

        static boolean isOpenField(TypeSection.FieldDefinition field)
        {
            return field.getName() == null || field.getName().isBlank();
        }
    }

    static DynamicFeatureAccessComputerHook.CompositionSource openFieldSource(Method method, OpenReturnKind kind,
        List<String> parameterPath)
    {
        Module module = EcoreUtil2.getContainerOfType(method, Module.class);
        var type = module == null ? null : kind.documentedType(parseMethodComment(method, module, true), parameterPath);
        return openFieldSource(method, type);
    }

    static DynamicFeatureAccessComputerHook.CompositionSource openFieldSource(Method method, TypeSection.TypeDefinition type)
    {
        if (type == null || method.eResource() == null)
            return null;
        var field = type.getFieldDefinitionExtension().stream().filter(OpenReturnKind::isOpenField).findFirst().orElse(null);
        URI uri = method.eResource().getURI();
        if (field == null || !ForeignModuleModel.isBslResource(uri))
            return null;
        var services = IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(uri);
        var provider = services == null ? null : services.get(BslMultiLineCommentDocumentationProvider.class);
        var nodes = provider == null ? List.<INode>of() : provider.getDocumentationNodes(method);
        int line = field.getLineNumber();
        if (line < 0 || line >= nodes.size())
            return null;
        INode node = nodes.get(line);
        String text = node.getText().stripTrailing();
        int star = text.indexOf('*');
        return star < 0 ? null
            : new DynamicFeatureAccessComputerHook.CompositionSource(uri.trimFragment(), node.getOffset() + star,
                text.length() - star);
    }

    static Function linkedColumnConstructor(EObject source, Environments environments)
    {
        Method method = EcoreUtil2.getContainerOfType(source, Method.class);
        Module module = EcoreUtil2.getContainerOfType(source, Module.class);
        if (method == null || module == null)
            return null;
        if (source instanceof StaticFeatureAccess access)
        {
            var entries = BslLiteralValues.featureEntries(access);
            if (entries.size() != 1 || !(entries.get(0).getFeature() instanceof ExplicitVariable variable)
                || !(variable.eContainer() instanceof DeclareStatement declaration)
                || EcoreUtil2.getContainerOfType(declaration, Method.class) != null
                || EcoreUtil2.getContainerOfType(declaration, Module.class) != module)
                return null;
            LinkPart link = declarationDocumentationLink(declaration, oldCommentFormat(module));
            Function constructor = link == null ? null
                : ClosedStructureKeys.linkedStructureFunction(link, method, module, environments);
            Global.tempLog("bsl-column-fix-declaration-source", "module=" + module.eResource().getURI()
                + " variable=" + variable.getName() + " link=" + (link == null ? null : link.getLinkText())
                + " constructor=" + (constructor == null ? null : constructor.getName()));
            return constructor;
        }
        if (source instanceof FormalParam parameter)
            return ClosedStructureKeys.documentedParameterFunction(parameter, method, module, environments);
        if (source instanceof Invocation call)
            return ClosedStructureKeys.localTarget(call, module, environments) instanceof Function function ? function : null;
        if (source instanceof SimpleStatement assignment)
        {
            if (!BslDocCommentComputedTypes.replacesAssignmentType(assignment))
                return null;
            LinkPart link = assignmentTypeLink(assignment, method, oldCommentFormat(module));
            return link == null ? null : ClosedStructureKeys.linkedStructureFunction(link, method, module, environments);
        }
        if (!(source instanceof DynamicFeatureAccess access))
            return null;
        Function constructor = null;
        Environments remaining = new Environments(environments.toArray());
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            Environments available = entry.getEnvironments();
            if (available == null)
                return null;
            if (!available.containsAny(environments))
                continue;
            if (!(entry.getFeature() instanceof Property property) || property.eIsProxy())
                return null;
            if (BslLiteralValues.isPropertyNameTemplate(property))
                continue;
            var links = propertySeeLinks(property, access).stream().filter(PropertySeeLink::valueType).toList();
            if (links.size() != 1)
                return null;
            var link = links.get(0);
            Function target = ClosedStructureKeys.linkedStructureFunction(link.link(), link.method(), module, environments);
            if (target == null || constructor != null && constructor != target)
                return null;
            constructor = target;
            remaining = remaining.remove(available);
        }
        return remaining.isEmpty() ? constructor : null;
    }

    static LinkPart declarationDocumentationLink(DeclareStatement declaration, boolean oldFormat)
    {
        var link = ClosedStructureKeys.singleReturnLink(sideCommentReturnSection(declaration, declaration, oldFormat), null);
        return link == null && !oldFormat
            ? ClosedStructureKeys.singleReturnLink(sideCommentReturnSection(declaration, declaration, true), null) : link;
    }

    static LinkPart assignmentTypeLink(SimpleStatement assignment, Method method, boolean oldFormat)
    {
        if (assignment.getRight() == null)
            return null;
        var section = sideCommentReturnSection(assignment, assignment.getRight(), oldFormat);
        LinkPart link = ClosedStructureKeys.singleReturnLink(section, method);
        if (link == null && !oldFormat && section != null && section.getReturnTypes().isEmpty())
            link = ClosedStructureKeys.singleReturnLink(sideCommentReturnSection(assignment, assignment.getRight(), true), method);
        return link;
    }

    static FormalParam linkedAssignmentParameter(SimpleStatement assignment, Method method, boolean oldFormat)
    {
        LinkPart link = assignmentTypeLink(assignment, method, oldFormat);
        if (link == null || link.getPartsWithOffset().size() < 2)
            return null;
        var target = ParamHintHtmlModifier.ParameterSeeLinks.resolveTarget(link, method);
        return target instanceof FormalParam parameter && !parameter.eIsProxy() ? parameter : null;
    }

    static BslDocumentationComment parseMethodComment(Method method, Module module)
    {
        return parseMethodComment(method, module, oldCommentFormat(module));
    }

    static BslDocumentationComment parseMethodComment(Method method, Module module, boolean oldFormat)
    {
        Resource resource = module.eResource();
        IResourceServiceProvider rsp = resource == null || resource.getURI() == null ? null
            : IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(resource.getURI());
        if (rsp == null)
            return null;
        BslMultiLineCommentDocumentationProvider commentProvider =
            rsp.get(BslMultiLineCommentDocumentationProvider.class);
        if (commentProvider == null)
            return null;
        return BslCommentUtils.parseTemplateComment(method, oldFormat, commentProvider);
    }

    static LinkPart inheritedDocumentationLink(BslDocumentationComment comment)
    {
        if (comment == null || comment.getParametersSection() != null || comment.getReturnSection() != null
            || comment.getDescription() == null)
            return null;
        // Как computeParameterTypes в EDT: последняя ссылка общего описания метода.
        var parts = comment.getDescription().getParts();
        return !parts.isEmpty() && parts.get(parts.size() - 1) instanceof LinkPart link ? link : null;
    }

    record ParameterDocumentation(EObject owner, BslDocumentationComment comment, URI methodUri)
    {
        Method sourceMethod()
        {
            return ParamHintHtmlModifier.ParameterSeeLinks.sourceMethod(owner);
        }

        String methodName()
        {
            return owner instanceof Method method ? method.getName()
                : ((BslContextDefMethod)owner).getName();
        }
    }

    static LinkPart returnDocumentationLink(BslDocumentationComment comment, Method context)
    {
        return comment == null ? null : ClosedStructureKeys.singleReturnLink(comment.getReturnSection(), context);
    }

    /** Полное описание параметров из цепочки ссылок на методы, с тем же сопоставлением по имени, что в EDT. */
    static ParameterDocumentation parameterDocumentation(Method method, Module module, boolean oldFormat)
    {
        return parameterDocumentation(method, module, oldFormat, ignored -> {});
    }

    static ParameterDocumentation parameterDocumentation(Method method, Module module, boolean oldFormat,
        java.util.function.Consumer<URI> dependency)
    {
        BslDocumentationComment comment = parseMethodComment(method, module, oldFormat);
        EObject owner = method;
        URI origin = method.eResource() == null ? null : method.eResource().getURI();
        URI methodUri = origin == null ? null : EcoreUtil.getURI(method);
        if (methodUri != null)
            dependency.accept(methodUri);
        if (origin == null || inheritedDocumentationLink(comment) == null)
            return new ParameterDocumentation(owner, comment, methodUri);

        var services = IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(origin);
        Set<URI> visited = new HashSet<>();
        visited.add(methodUri);
        for (LinkPart link = inheritedDocumentationLink(comment); link != null; link = inheritedDocumentationLink(comment))
        {
            BslNodeLookup.checkCanceled();
            EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveIndexedTarget(link, method, services);
            target = ForeignModuleModel.resolveForHint(target, method.eResource());
            URI uri = target instanceof BslContextDefMethod exported ? exported.getSourceUri()
                : target instanceof Method ? EcoreUtil.getURI(target) : null;
            if (uri != null && uri.isRelative())
                uri = uri.resolve(origin);
            if (uri == null || !visited.add(uri))
                return new ParameterDocumentation(method, null, EcoreUtil.getURI(method));
            dependency.accept(uri);
            owner = target;
            methodUri = uri;
            comment = target instanceof BslContextDefMethod exported
                ? BslDocCommentComputedTypes.liveIndexedSignature(exported, method, oldFormat) : null;
            if (comment != null)
                continue;
            if (target instanceof BslContextDefMethod exported && exported.isSetCommentLines()
                && !exported.getParamSet().isEmpty())
                comment = indexedMethodDocumentation(exported, oldFormat);
            else
            {
                Method source = ParamHintHtmlModifier.ParameterSeeLinks.sourceMethod(target);
                Module sourceModule = source == null ? null : EcoreUtil2.getContainerOfType(source, Module.class);
                comment = sourceModule == null ? null : parseMethodComment(source, sourceModule, oldFormat);
            }
        }
        return new ParameterDocumentation(owner, comment, methodUri);
    }

    static BslDocumentationComment indexedMethodDocumentation(BslContextDefMethod method, boolean oldFormat)
    {
        if (!method.isSetCommentLines() || method.getParamSet().isEmpty())
            return null;
        // Разбор только индексированного текста: обработка возвращаемого типа может загрузить исходный модуль.
        var comment = new BslDocumentationComment(method);
        var names = method.getParamSet().get(0).getParams().stream()
            .map(com._1c.g5.v8.dt.mcore.Parameter::getName).toList();
        if (oldFormat)
            comment.parseOldFormat(method.getCommentLines(), names);
        else
            comment.parse(method.getCommentLines(), names);
        return comment;
    }

    /** Флажок «старый формат комментария» проекта модуля, как его читает {@code BslTreeTypeSystem}. */
    static boolean oldCommentFormat(Module module)
    {
        Resource resource = module.eResource();
        IResourceServiceProvider rsp = resource == null || resource.getURI() == null ? null
            : IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(resource.getURI());
        IProject project = projectOf(module);
        if (rsp == null || project == null)
            return false;
        try
        {
            BslTreeTypeSystem typeSystem = rsp.get(BslTreeTypeSystem.class);
            return typeSystem != null && isOldCommentFormat(typeSystem, project);
        }
        catch (RuntimeException ignored)
        {
            // Нет привязки — формат по умолчанию, как при ошибке чтения флажка.
            return false;
        }
    }

    private static TypeSection.FieldDefinition commentField(Property property, BslDerivedPropertySource source,
        Method method, Module module)
    {
        return commentField(property, source, parseMethodComment(method, module));
    }

    private static TypeSection.FieldDefinition commentField(Property property, BslDerivedPropertySource source,
        BslDocumentationComment comment)
    {
        if (comment == null)
            return null;
        int[] lineOffsets = comment.getLineGlobalOffsets();
        List<TypeSection.FieldDefinition> roots = new ArrayList<>();
        if (comment.getParametersSection() != null)
            roots.addAll(comment.getParametersSection().getParameterDefinitions());
        List<TypeSection> sections = new ArrayList<>();
        for (TypeSection.FieldDefinition parameter : roots)
            sections.addAll(parameter.getTypeSections());
        if (comment.getReturnSection() != null)
            sections.addAll(comment.getReturnSection().getReturnTypes());
        for (TypeSection section : sections)
        {
            TypeSection.FieldDefinition field = findCommentField(section, property.getName(),
                source.getLocalOffset(), lineOffsets);
            if (field != null)
                return field;
        }
        return null;
    }

    private static TypeSection.FieldDefinition findCommentField(TypeSection section, String name, int localOffset,
        int[] lineOffsets)
    {
        for (var definition : section.getTypeDefinitions())
        {
            for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
            {
                int line = field.getLineNumber();
                int lineOffset = lineOffsets != null && line >= 0 && line < lineOffsets.length
                    ? lineOffsets[line] : 0;
                if (name.equalsIgnoreCase(field.getName()) && field.getNameOffset() + lineOffset == localOffset)
                    return field;
                for (TypeSection nested : field.getTypeSections())
                {
                    TypeSection.FieldDefinition found = findCommentField(nested, name, localOffset, lineOffsets);
                    if (found != null)
                        return found;
                }
            }
        }
        return null;
    }

    /**
     * В «* Поле - Тип - описание» EDT кладёт описание не в поле, а в раздел его типов
     * ({@code TypeSection.getCurrentDescription}); в поле — только у «* Поле - описание»
     * без типа.
     */
    private static String fieldDescriptionText(TypeSection.FieldDefinition field)
    {
        String text = descriptionText(field.getDescription());
        if (text != null)
            return text;
        for (TypeSection section : field.getTypeSections())
        {
            text = descriptionText(section.getCurrentDescription());
            if (text == null)
                text = sourceDescriptionText(section.getSourceDescription());
            if (text != null)
                return text;
        }
        return null;
    }

    /**
     * Исходный текст раздела типов без ссылок «см. …»: ссылка — это сам тип, она уже стоит
     * в заголовке подсказки конструктором «: Функция()» (issue 828). Остаток без букв и цифр
     * (тире, скобка) описанием не считается.
     */
    private static String sourceDescriptionText(BslDocumentationComment.Description description)
    {
        if (description == null)
            return null;
        StringBuilder text = new StringBuilder();
        for (Object part : description.getParts())
        {
            String piece = part instanceof TextPart textPart ? textPart.getText()
                : part instanceof TagPart tag ? tag.getContent()
                : null;
            if (piece == null || piece.isBlank())
                continue;
            if (text.length() > 0)
                text.append(' ');
            text.append(piece.trim());
        }
        return text.codePoints().anyMatch(Character::isLetterOrDigit) ? text.toString() : null;
    }

    /** Текст описания поля: текст, ссылки «см. …» и теги — как написаны в комментарии. */
    private static String descriptionText(BslDocumentationComment.Description description)
    {
        if (description == null)
            return null;
        StringBuilder text = new StringBuilder();
        for (Object part : description.getParts())
        {
            String piece = part instanceof TextPart textPart ? textPart.getText()
                : part instanceof LinkPart link ? link.getInitialContent()
                : part instanceof TagPart tag ? tag.getContent()
                : null;
            if (piece == null || piece.isBlank())
                continue;
            if (text.length() > 0)
                text.append(' ');
            text.append(piece.trim());
        }
        return text.length() == 0 ? null : text.toString();
    }

    private static List<String> sideCommentLines(Statement statement)
    {
        Block block = statement == null ? null : EcoreUtil2.getContainerOfType(statement, Block.class);
        ICompositeNode node = block == null ? null : NodeModelUtils.findActualNodeFor(block);
        return node == null ? null : TypeSystemUtil.getCommentAfterObject(statement, node, false);
    }

    /** Дополняет именно страницу штатной подсказки; описание уже прочитано в Pass. */
    static void completePropertyHover(Object info, EObject object, ITextViewer viewer)
    {
        BslExpressionDetails.request(info, object, viewer, -1);
        if (object == null || viewer == null
            || !(viewer.getDocument() instanceof IXtextDocument document))
            return;
        try
        {
            ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
            {
                Property property = propertyForHint(object, resource);
                if (property == null)
                    property = variablePropertyForHint(object, resource, -1);
                if (property != null)
                    completePropertyPage(Global.invoke(info, "getViewPage"), property, resource); //$NON-NLS-1$
                return null;
            });
        }
        catch (RuntimeException | LinkageError failure)
        {
        }
    }

    /** Заполняет описание одной и той же страницы EDT при штатном показе и восстановлении. */
    static boolean completePropertyPage(Object page, Property property, Resource resource)
    {
        if (page == null || resource == null || resource.getContents().isEmpty())
            return false;
        Object value = Global.getField(page, "value"); //$NON-NLS-1$
        if (value == null)
            return false;
        Object current = Global.invoke(value, "getDescription"); //$NON-NLS-1$
        String html = current instanceof String text ? text : null;
        if (html == null || html.isBlank())
        {
            String description = propertyDescription(property, resource.getContents().get(0));
            if (description != null)
                html = description.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        }
        try
        {
            Object groups = propertyTypeGroups(property, page, value, resource);
            Object replacement = value.getClass().getConstructor(String.class, List.class).newInstance(html, groups);
            boolean filled = Global.invokeVoid(page, "setValue", replacement); //$NON-NLS-1$
            return filled && html != null && !html.isBlank();
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError ignored)
        {
            return false;
        }
    }

    /** Один выбор свойства для прямого обращения и обёртки предложения автодополнения. */
    static Property propertyForHint(EObject object, Resource resource)
    {
        List<? extends EObject> members = object instanceof com._1c.g5.v8.dt.bsl.model.ProposalElement proposal
            ? proposal.getList() : object == null ? List.of() : List.of(object);
        return propertyForHint(members, resource);
    }

    static Property propertyForHint(List<? extends EObject> members, Resource resource)
    {
        if (resource == null || resource.getContents().isEmpty())
            return null;
        Property first = null;
        for (EObject member : members)
        {
            if (!(member instanceof Property property))
                continue;
            if (first == null)
                first = property;
            if (propertyDescription(property, resource.getContents().get(0)) != null)
                return property;
        }
        return first;
    }

    /** Тип переменной в месте использования — тот же getVariableTypesAtOffset, что у страницы EDT. */
    private static Property variablePropertyForHint(EObject object, Resource resource, int offset)
    {
        if (object == null || resource == null || resource.getContents().isEmpty())
            return null;
        List<? extends EObject> members = object instanceof com._1c.g5.v8.dt.bsl.model.ProposalElement proposal
            ? proposal.getList() : object instanceof StaticFeatureAccess access
                ? access.getFeatureEntries().stream().map(FeatureEntry::getFeature).toList() : List.of(object);
        for (EObject member : members)
        {
            int position = offset;
            if (member instanceof com._1c.g5.v8.dt.bsl.model.FantomVariableOccurrence occurrence)
            {
                position = occurrence.getOffset();
                member = occurrence.getVariable();
            }
            if (!(member instanceof Variable variable) || position < 0)
                continue;
            Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
            Module module = EcoreUtil2.getContainerOfType(variable, Module.class);
            Environments environments = method != null ? method.environments()
                : module != null ? module.environments() : Environments.ALL;
            List<TypeItem> types = TypeSystemUtil.getVariableTypesAtOffset(variable, position, environments);
            if (types.stream().anyMatch(type -> type instanceof Type collection
                && (type instanceof com._1c.g5.v8.dt.bsl.model.ExtendedCollectionType
                    || "Array".equals(collection.getName())) //$NON-NLS-1$
                && collection.getCollectionElementTypes() != null
                && !collection.getCollectionElementTypes().allTypes().isEmpty()))
                return BslLiteralValues.valueDescription(variable.getName(), types);
        }
        return null;
    }

    /** Как EDT getDocByDerivedProperty, но прокси типов разрешаются в ресурсе редактора. */
    private static Object propertyTypeGroups(Property property, Object page, Object value, Resource resource)
        throws ReflectiveOperationException
    {
        Object original = Global.invoke(value, "getGroups"); //$NON-NLS-1$
        if (resource == null || resource.getContents().isEmpty())
            return original;
        // У штатного DerivedProperty одна группа. Сохраняем её описание и сноску:
        // это отдельные данные от ValueContent.description.
        if (original instanceof List<?> groups && groups.size() > 1)
            return original;
        Object originalGroup = original instanceof List<?> groups && !groups.isEmpty() ? groups.get(0) : null;
        Object groupDescription = Global.invoke(originalGroup, "getDescription"); //$NON-NLS-1$
        Object groupFootnote = Global.invoke(originalGroup, "getFootnote"); //$NON-NLS-1$
        Object provider = BslSyntaxAssist.documentationProvider();
        Object locale = Global.invoke(page, "getLocale"); //$NON-NLS-1$
        boolean russian = Boolean.TRUE.equals(Global.invoke(locale, "getElementsLanguage")); //$NON-NLS-1$
        Object version = Global.invoke(page, "getVersion"); //$NON-NLS-1$
        List<Object> references = new ArrayList<>();
        // Страница уже могла получить вложенный тип, но здесь её группы строятся заново.
        // Типы берём из состояния EDT: в объявлении параметра это оба типа док-комментария.
        property = BslFormDataTypes.documentationProperty(property, resource.getContents().get(0));
        for (TypeItem item : property.getTypes())
        {
            TypeItem resolved = (TypeItem)ForeignModuleModel.resolveForHint(item, resource);
            Object reference = Global.invoke(provider, "convertTypeItemToReference", //$NON-NLS-1$
                resolved, resource, Boolean.valueOf(russian), version, Boolean.FALSE);
            if (reference != null)
                references.add(reference);
        }
        if (references.isEmpty())
            return original;
        ClassLoader loader = value.getClass().getClassLoader();
        Class<?> groupClass = Class.forName(
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.TypeGroupContent", true, loader); //$NON-NLS-1$
        Class<?> footnoteClass = Class.forName(
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.Footnote", true, loader); //$NON-NLS-1$
        Object group = groupClass.getConstructor(String.class, List.class, footnoteClass)
            .newInstance(groupDescription, references, groupFootnote);
        return List.of(group);
    }

    /** Массив содержит значения напрямую, список значений — в свойствах элементов. */
    static List<TypeItem> collectionTypeValues(Type collection)
    {
        if (collection.getCollectionElementTypes() == null)
            return List.of();
        if ("ValueList".equals(McoreUtil.getTypeName(collection))) //$NON-NLS-1$
        {
            List<TypeItem> values = new ArrayList<>();
            for (TypeItem element : collection.getCollectionElementTypes().allTypes())
            {
                if (!(element instanceof Type listItem) || listItem.getContextDef() == null)
                    return List.of();
                Property value = listItem.getContextDef().allProperties().stream()
                    .filter(property -> "Value".equals(property.getName())).findFirst().orElse(null); //$NON-NLS-1$
                if (value == null || value.getTypes().isEmpty())
                    return List.of();
                values.addAll(value.getTypes());
            }
            return values;
        }
        return collection instanceof com._1c.g5.v8.dt.bsl.model.ExtendedCollectionType
            || "Array".equals(McoreUtil.getTypeName(collection)) //$NON-NLS-1$
            ? collection.getCollectionElementTypes().allTypes() : List.of();
    }

    private static final Map<Object, String> COLLECTION_REFERENCE_HTML =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** HTML, который Комфорт сформировал для этого объекта ссылки. */
    static String collectionReferenceHtml(Object reference)
    {
        return COLLECTION_REFERENCE_HTML.get(reference);
    }

    /** Штатная ссылка показывает только имя коллекции. */
    private static Object collectionTypeReference(Type collection, Object reference, Object provider,
        Resource resource, boolean russian, Object version) throws Exception
    {
        List<TypeItem> values = collectionTypeValues(collection);
        if (values.stream().anyMatch(element -> "Arbitrary".equals(McoreUtil.getTypeName(element)))) //$NON-NLS-1$
            return reference;
        Set<String> elements = new LinkedHashSet<>();
        for (TypeItem element : values)
        {
            TypeItem resolved = (TypeItem)ForeignModuleModel.resolveForHint(element, resource);
            Object elementReference = Global.invoke(provider, "convertTypeItemToReference", //$NON-NLS-1$
                resolved, resource, Boolean.valueOf(russian), version, Boolean.FALSE);
            if (elementReference != null)
                elements.add(typeReferenceHtml(elementReference));
        }
        if (elements.isEmpty())
            return reference;
        // Границы цепочки ссылок для сортировки MetadataTypeMenu: имя коллекции и её элементы
        // нельзя переставить с соседними типами. Сами ссылки остаются доступны для меню.
        String boundary = "<!--comfort-collection-type-->"; //$NON-NLS-1$
        String html = boundary + typeReferenceHtml(reference) + (russian ? " из " : " of ") //$NON-NLS-1$ //$NON-NLS-2$
            + String.join(", ", elements) + boundary; //$NON-NLS-1$
        Class<?> referenceClass = Class.forName(
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PlatformReference", //$NON-NLS-1$
            true, reference.getClass().getClassLoader());
        // PageUtil оставляет HTML без внешней ссылки при href=null: ссылки массива и элементов независимы.
        Object result = referenceClass.getConstructor(String.class, String.class, String.class)
            .newInstance(null, html, null);
        COLLECTION_REFERENCE_HTML.put(result, html);
        return result;
    }

    static String typeReferenceHtml(Object reference) throws Exception
    {
        ClassLoader loader = reference.getClass().getClassLoader();
        Class<?> pageUtil = Class.forName(
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.PageUtil", true, loader); //$NON-NLS-1$
        Class<?> referenceType = Class.forName(
            "com._1c.g5.v8.dt.internal.bsl.ui.documentation.page.IPageReference", true, loader); //$NON-NLS-1$
        java.lang.reflect.Method render = pageUtil.getDeclaredMethod(
            "generateReferenceShortHtml", referenceType, String[].class); //$NON-NLS-1$
        render.setAccessible(true);
        return (String)render.invoke(null, reference, new String[0]);
    }

    /**
     * Свойство под указателем. {@code Структура.Поле} — динамическое обращение: ссылки на
     * свойство в нём нет, и {@code EObjectAtOffsetHelper.resolveCrossReferencedElementAt}
     * даёт {@code null}. Обращение с именем под указателем разрешается, как
     * в штатной подсказке: {@code DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(…, true)}.
     * Из нескольких одноимённых свойств (несколько типов) — первое, у которого есть описание.
     */
    private static FeatureAccess propertyNameAccessAt(XtextResource resource, int offset)
    {
        EObject object = BslNodeLookup.resolveContainedElementAt(resource, offset);
        FeatureAccess access = null;
        for (EObject current = object; current != null && access == null; current = current.eContainer())
        {
            if (!(current instanceof FeatureAccess candidate))
                continue;
            for (org.eclipse.xtext.nodemodel.INode node : NodeModelUtils.findNodesForFeature(candidate,
                com._1c.g5.v8.dt.bsl.model.BslPackage.Literals.FEATURE_ACCESS__NAME))
                if (offset >= node.getOffset() && offset < node.getEndOffset())
                {
                    access = candidate;
                    break;
                }
        }
        return access;
    }

    static Property propertyAt(Resource resource, int offset)
    {
        if (!(resource instanceof XtextResource xtext))
            return null;
        FeatureAccess access = propertyNameAccessAt(xtext, offset);
        if (access == null)
            return null;
        if (access instanceof DynamicFeatureAccess dynamic)
        {
            ExpressionResolution resolution = readyExpressionResolution(dynamic,
                BslLiteralValues.memberValidationEnvironments(dynamic));
            if (resolution != null)
            {
                Property property = propertyForHint(resolution.properties(), resource);
                if (property != null)
                    return property;
            }
        }
        IResourceServiceProvider rsp = IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(resource.getURI());
        DynamicFeatureAccessComputer computer = rsp == null ? null : rsp.get(DynamicFeatureAccessComputer.class);
        List<FeatureEntry> entries = access instanceof StaticFeatureAccess staticAccess
            ? staticAccess.getFeatureEntries()
            // Флажок — как в штатной подсказке (BslDocumentationProvider.getHoverPageGroupByExpression):
            // без него у параметра с типом из «см. Функция» свойство не находится.
            : computer == null ? List.of()
                : DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(access, computer, true);
        return propertyForHint(entries.stream().map(FeatureEntry::getFeature).toList(), resource);
    }

    /**
     * Место создания свойства под указателем: ключ-литерал в {@code X.Вставить("Ключ", …)}
     * или {@code Новый Структура("Ключ", …)}, поле комментария, иначе метод,
     * по которому свойство создано. {@code null} — места нет.
     */
    static PropertySourceTarget propertySourceUriAt(Resource resource, int offset)
    {
        Property property = propertyAt(resource, offset);
        return propertySourceUriFor(property, resource);
    }

    static boolean isDynamicPropertyNameAt(XtextResource resource, int offset)
    {
        return resource != null && propertyNameAccessAt(resource, offset) instanceof DynamicFeatureAccess access
            && !(access.eContainer() instanceof Invocation call && call.getMethodAccess() == access);
    }

    /** Команда перехода может запросить общий расчёт, если модель в этой позиции ещё не готова. */
    static PropertySourceTarget resolvePropertySourceAt(XtextResource resource, int offset,
        java.util.function.BooleanSupplier canceled)
    {
        if (resource == null || !(propertyNameAccessAt(resource, offset) instanceof DynamicFeatureAccess access))
            return null;
        var preparation = EXPORTED_MEMBER_TYPES.get();
        Environments environments = BslLiteralValues.memberValidationEnvironments(access);
        var documentation = receiverColumnDocumentation(access.getSource(), editorExpressionTypes(access.getSource()));
        if (documentation != null)
        {
            if (documentation.obsolete(access.getName()))
                return null;
            var documented = documentation.definition(access.getName());
            if (documented != null)
                return documented;
        }
        var snapshot = EXPRESSION_TYPES.getOrCreate(SharedExpressionTypes.class, resource,
            () -> new SharedExpressionTypes(resource.getURI()));
        ExpressionResolution resolution = snapshot.resolve(new TypeQuery(access, environments), access, canceled, true);
        Property property = propertyForHint(resolution.properties(), resource);
        PropertySourceTarget target = propertySourceUriFor(property, resource, preparation);
        Global.tempLog("bsl-property-definition", "module=" + resource.getURI() + " offset=" + offset
            + " name=" + access.getName() + " properties=" + resolution.properties().size() + " target=" + target);
        if (target != null || canceled.getAsBoolean())
            return target;
        for (Property candidate : resolution.properties())
        {
            if (candidate == property)
                continue;
            if (canceled.getAsBoolean())
                return null;
            target = propertySourceUriFor(candidate, resource, preparation);
            if (target != null)
                return target;
        }

        // Общий кэш типов не читает тела внешних функций. В явном переходе уточняем
        // получателя с фактическими аргументами вызова и ищем источник в его контексте.
        try (var scope = interactiveDetailsTypes(canceled))
        {
            InteractiveTypes engine = INTERACTIVE_TYPES.get();
            List<TypeItem> owners = engine.receiverTypes(access, environments);
            List<EObject> members = engine.memberObjects(owners, access.getName(), access, false, environments);
            Global.tempLog("bsl-property-definition", "module=" + resource.getURI() + " offset=" + offset
                + " owners=" + owners.stream().map(McoreUtil::getTypeName).toList() + " members=" + members.size());
            Set<PropertySourceTarget> targets = new LinkedHashSet<>();
            for (EObject member : members)
            {
                engine.check();
                if (!(member instanceof Property candidate))
                    continue;
                PropertySourceTarget resolved = propertySourceUriFor(candidate, resource, preparation);
                if (resolved != null)
                    targets.add(resolved);
            }
            // Типы, вычисленные для выражения и фактических аргументов вызова, идут перед
            // общими типами из EDT (mergeTypeLists и projectTableRows сохраняют этот порядок).
            if (!targets.isEmpty())
                return targets.iterator().next();
            return null;
        }
    }

    private static PropertySourceTarget documentedColumnSource(Module module, Method method,
        DynamicFeatureAccessComputerHook.OpenConstructorLocation documentation, String name)
    {
        BslDocumentationComment comment = parseMethodComment(method, module, true);
        var type = documentation.kind().documentedType(comment, documentation.path(), documentation.returnValue());
        ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
        if (type == null || node == null)
            return null;
        var fields = type.getFieldDefinitionExtension().stream().filter(field -> name.equalsIgnoreCase(field.getName())).toList();
        if (fields.size() != 1)
            return null;
        var field = fields.get(0);
        int[] lines = comment.getLineGlobalOffsets();
        int line = field.getLineNumber();
        if (lines == null || line < 0 || line >= lines.length)
            return null;
        int offset = node.getTotalOffset() + lines[line] + field.getNameOffset();
        return node.getRootNode().getText().regionMatches(true, offset, name, 0, name.length())
            ? new PropertySourceTarget(EcoreUtil.getURI(method), offset, name.length(), name, documentation) : null;
    }

    /** Тот же переход для имени в боковой подсказке списка и в подсказке при наведении. */
    static PropertySourceTarget propertySourceUriFor(Property property, Resource resource)
    {
        return propertySourceUriFor(property, resource, null);
    }

    private static PropertySourceTarget propertySourceUriFor(Property property, Resource resource,
        ExportedMemberTypesPreparation preparation)
    {
        if (resource == null || !(property instanceof DerivedProperty derived)
            || !(derived.getSource() instanceof BslDerivedPropertySource source)
            || source.getModuleUri() == null || resource.getContents().isEmpty())
            return null;
        URI uri = URI.createURI(source.getModuleUri()).trimFragment();
        if (uri.isRelative() && resource.getURI() != null)
            uri = uri.resolve(resource.getURI());
        XtextResource preparedResource = preparation == null ? null : preparation.modules.get(uri);
        Module module = preparedResource != null && preparedResource.getParseResult() != null
            && preparedResource.getParseResult().getRootASTElement() instanceof Module root ? root
            : moduleFromSourceUri(uri, resource.getContents().get(0));
        if (preparation != null)
        {
            boolean queued = module == null && !preparation.prepared && ForeignModuleModel.isBslResource(uri);
            if (queued)
                preparation.modules.putIfAbsent(uri, null);
            Global.tempLog("bsl-property-definition", "property=" + property.getName() + " source=" + uri
                + " method=" + source.getMethodName() + " localOffset=" + source.getLocalOffset()
                + " moduleReady=" + (module != null) + " queued=" + queued);
        }
        if (module == null)
            return null;
        String methodName = source.getMethodName();
        Block block = methodName == null || methodName.isEmpty() ? module : methodNamed(module, methodName);
        if (block == null)
            return null;
        COMMENT_FIELD_PARSE.set(Boolean.TRUE);
        try
        {
            PropertySourceTarget exact = exactSourceTarget(property, source, module, block, new java.util.HashSet<>());
            if (!(block instanceof Method method))
                return exact;
            if (exact == null)
                return new PropertySourceTarget(EcoreUtil.getURI(method), -1, 0, property.getName());
            return exact.uri().equals(EcoreUtil.getURI(method))
                ? new PropertySourceTarget(exact.uri(), exact.offset(), exact.length(), property.getName()) : exact;
        }
        catch (Throwable ignored)
        {
            return block instanceof Method method ? new PropertySourceTarget(EcoreUtil.getURI(method), -1, 0) : null;
        }
        finally
        {
            COMMENT_FIELD_PARSE.remove();
        }
    }

    /**
     * Точное место: ключ в {@code Вставить} или литерале конструктора, иначе поле комментария (имя поля — по
     * смещению места создания). Свойство из слитого типа «см. Функция» — у исходного свойства, как в
     * {@link #collectPropertySeeLinks}. {@code null} — точного места нет.
     */
    private static PropertySourceTarget exactSourceTarget(Property property, BslDerivedPropertySource source,
        Module module, Block block, java.util.Set<String> visited)
    {
        if (property.getName() == null)
            return null;
        PropertySourceTarget queryField = BslQueryResultTypes.sourceTarget(property, source, module);
        if (queryField != null)
            return queryField;
        Invocation invocation = invocationAtSource(source, block);
        if (invocation != null && property.getName().equalsIgnoreCase(insertedKey(invocation)))
            return new PropertySourceTarget(EcoreUtil.getURI(insertedKeyLiteral(invocation)), -1, 0);
        ICompositeNode node = NodeModelUtils.findActualNodeFor(block);
        if (node != null)
        {
            // EDT createDerivedPropertySource сохраняет смещение самого ключа внутри
            // строкового литерала, в том числе у Новый Структура("Первый,Второй").
            // Проверяем актуальный текст: после переименования старый адрес не годится.
            int keyOffset = node.getTotalOffset() + source.getLocalOffset();
            if (keyOffset >= node.getTotalOffset() && keyOffset < node.getTotalEndOffset())
            {
                var leaf = BslNodeLookup.leafAt(node, keyOffset);
                EObject semantic = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
                StringLiteral literal = EcoreUtil2.getContainerOfType(semantic, StringLiteral.class);
                if (literal != null && leaf != null)
                {
                    String text = leaf.getText();
                    int start = keyOffset - leaf.getOffset();
                    int end = start + property.getName().length();
                    if (start > 0 && end < text.length()
                        && text.regionMatches(true, start, property.getName(), 0, property.getName().length())
                        && (text.charAt(start - 1) == '"' || text.charAt(start - 1) == ','
                            || Character.isWhitespace(text.charAt(start - 1)))
                        && (text.charAt(end) == '"' || text.charAt(end) == ','
                            || Character.isWhitespace(text.charAt(end))))
                        return new PropertySourceTarget(EcoreUtil.getURI(literal), keyOffset,
                            property.getName().length());
                }
            }
        }
        if (!(block instanceof Method method))
            return null;
        if (node != null && commentField(property, source, method, module) != null)
            return new PropertySourceTarget(EcoreUtil.getURI(method), node.getTotalOffset() + source.getLocalOffset(),
                property.getName().length());
        if (visited.add(functionKey(method, module)))
            for (OriginalProperty original : originalProperties(property, method, module))
            {
                Module origin = original.module();
                String methodName = original.source().getMethodName();
                Block originBlock = methodName == null || methodName.isEmpty()
                    ? origin : methodNamed(origin, methodName);
                PropertySourceTarget found = originBlock == null ? null
                    : exactSourceTarget(original.property(), original.source(), origin, originBlock, visited);
                if (found != null)
                    return found;
            }
        return null;
    }

    /** Общее открытие места создания свойства из команды и обеих подсказок. */
    static void openPropertySource(PropertySourceTarget target)
    {
        openPropertySource(target, null);
    }

    static void openPropertySource(PropertySourceTarget target, IWorkbenchPage page)
    {
        IResourceServiceProvider provider = IResourceServiceProvider.Registry.INSTANCE
            .getResourceServiceProvider(target.uri().trimFragment());
        org.eclipse.xtext.ui.editor.IURIEditorOpener opener = provider == null ? null
            : provider.get(org.eclipse.xtext.ui.editor.IURIEditorOpener.class);
        if (opener == null)
            return;
        if (target.offset() < 0 && target.propertyName() == null)
        {
            if (page == null)
                opener.open(target.uri(), true);
            else
                DtGranularEditorHook.openModuleInBackground(() -> opener.open(target.uri(), true));
            return;
        }
        var file = page == null ? null : ForeignModuleModel.fileOf(target.uri());
        if (file != null)
        {
            GoToDefinition.openBslModuleInBackground(page, file,
                editor -> revealPropertySource(editor, target, () -> opener.open(target.uri(), true)));
            return;
        }
        // Открываем модуль без адреса метода, затем выделяем само свойство.
        // EDT возвращает также составные редакторы: получаем текстовую страницу как в CustomURIEditorOpener.
        org.eclipse.ui.IEditorPart part = opener.open(target.uri().trimFragment(), true);
        XtextEditor textEditor =
            org.eclipse.xtext.ui.editor.utils.EditorUtils.getXtextEditor(part);
        if (textEditor != null)
            revealPropertySource(textEditor, target, () -> opener.open(target.uri(), true));
    }

    private static void revealPropertySource(XtextEditor editor, PropertySourceTarget target, Runnable fallback)
    {
        PropertySourceTarget current = target;
        if (target.propertyName() != null)
        {
            List<PropertySourceTarget> places = ContentAssistSessionReloader.readOnlyPeekAst(
                editor.getDocument(), resource -> currentPropertySources(resource, target));
            if (places == null)
                return;
            if (places.isEmpty())
            {
                if (target.columnDocumentation() == null)
                    fallback.run();
                return;
            }
            current = choosePropertySource(editor, places, target.propertyName());
            if (current == null)
                return;
        }
        editor.selectAndReveal(current.offset(), current.length());
    }

    /** Читаем текущий AST открытого модуля, а не смещение из сохранённой ссылки потребителя. */
    private static List<PropertySourceTarget> currentPropertySources(Resource resource, PropertySourceTarget target)
    {
        if (target.columnDocumentation() != null)
        {
            var location = target.columnDocumentation();
            if (resource == null || !location.module().equals(resource.getURI())
                || !(BslNodeLookup.rootAst(resource) instanceof Module module))
                return List.of();
            Method method = methodNamed(module, location.method());
            var current = method == null ? null : documentedColumnSource(module, method, location, target.propertyName());
            return current == null ? List.of() : List.of(current);
        }
        EObject object = resource.getEObject(target.uri().fragment());
        Method method = EcoreUtil2.getContainerOfType(object, Method.class);
        Module module = EcoreUtil2.getContainerOfType(method, Module.class);
        ICompositeNode node = method == null ? null : NodeModelUtils.findActualNodeFor(method);
        if (module == null || node == null)
            return null;
        List<PropertySourceTarget> result = new ArrayList<>();
        COMMENT_FIELD_PARSE.set(Boolean.TRUE);
        try
        {
            BslDocumentationComment comment = parseMethodComment(method, module);
            if (comment != null)
            {
                if (comment.getParametersSection() != null)
                    for (TypeSection.FieldDefinition parameter : comment.getParametersSection().getParameterDefinitions())
                        for (TypeSection section : parameter.getTypeSections())
                            currentCommentSources(section, comment.getLineGlobalOffsets(), node, target, result);
                if (comment.getReturnSection() != null)
                    for (TypeSection section : comment.getReturnSection().getReturnTypes())
                        currentCommentSources(section, comment.getLineGlobalOffsets(), node, target, result);
            }
        }
        finally
        {
            COMMENT_FIELD_PARSE.remove();
        }
        if (!result.isEmpty())
            return result;
        Set<Variable> returned = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (com._1c.g5.v8.dt.bsl.model.ReturnStatement exit : EcoreUtil2.getAllContentsOfType(method,
            com._1c.g5.v8.dt.bsl.model.ReturnStatement.class))
            if (exit.getExpression() instanceof StaticFeatureAccess access)
            {
                Variable variable = sourceVariable(access);
                if (variable != null)
                    returned.add(variable);
            }
        for (Invocation call : EcoreUtil2.getAllContentsOfType(method, Invocation.class))
            if (target.propertyName().equalsIgnoreCase(insertedKey(call))
                && call.getMethodAccess() instanceof DynamicFeatureAccess access
                && access.getSource() instanceof StaticFeatureAccess receiver
                && returned.contains(sourceVariable(receiver)))
            {
                ICompositeNode key = NodeModelUtils.findActualNodeFor(insertedKeyLiteral(call));
                if (key != null)
                {
                    int start = key.getText().toLowerCase(Locale.ROOT)
                        .indexOf(target.propertyName().toLowerCase(Locale.ROOT));
                    if (start >= 0)
                        result.add(new PropertySourceTarget(target.uri(), key.getTotalOffset() + start,
                            target.propertyName().length()));
                }
            }
        return result;
    }

    private static void currentCommentSources(TypeSection section, int[] lines, ICompositeNode methodNode,
        PropertySourceTarget target, List<PropertySourceTarget> result)
    {
        for (var definition : section.getTypeDefinitions())
            for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
            {
                int line = field.getLineNumber();
                if (target.propertyName().equalsIgnoreCase(field.getName())
                    && lines != null && line >= 0 && line < lines.length)
                {
                    int offset = methodNode.getTotalOffset() + lines[line] + field.getNameOffset();
                    if (methodNode.getRootNode().getText().regionMatches(true, offset, target.propertyName(),
                        0, target.propertyName().length()))
                        result.add(new PropertySourceTarget(target.uri(), offset, target.propertyName().length()));
                }
                for (TypeSection nested : field.getTypeSections())
                    currentCommentSources(nested, lines, methodNode, target, result);
            }
    }

    private static PropertySourceTarget choosePropertySource(org.eclipse.xtext.ui.editor.XtextEditor editor,
        List<PropertySourceTarget> places, String name)
    {
        if (places.size() == 1)
            return places.get(0);
        org.eclipse.ui.dialogs.ElementListSelectionDialog dialog =
            new org.eclipse.ui.dialogs.ElementListSelectionDialog(editor.getSite().getShell(),
                new org.eclipse.jface.viewers.LabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        PropertySourceTarget place = (PropertySourceTarget)element;
                        try
                        {
                            var document = editor.getDocument();
                            int line = document.getLineOfOffset(place.offset());
                            var region = document.getLineInformation(line);
                            return "Строка " + (line + 1) + ": "
                                + document.get(region.getOffset(), region.getLength()).trim();
                        }
                        catch (org.eclipse.jface.text.BadLocationException failure)
                        {
                            return "Смещение " + place.offset();
                        }
                    }
                });
        dialog.setTitle(Global.withPluginWindowTitle("Определение свойства"));
        dialog.setMessage("Выберите место определения свойства «" + name + "»:");
        dialog.setElements(places.toArray());
        dialog.setMultipleSelection(false);
        if (dialog.open() != org.eclipse.jface.window.Window.OK)
            return null;
        return dialog.getFirstResult() instanceof PropertySourceTarget selected ? selected : null;
    }

    /** Куда вести ссылку на имя свойства; {@code offset < 0} — выделить сам объект по URI. */
    record PropertySourceTarget(URI uri, int offset, int length, String propertyName,
        DynamicFeatureAccessComputerHook.OpenConstructorLocation columnDocumentation)
    {
        PropertySourceTarget(URI uri, int offset, int length)
        {
            this(uri, offset, length, null);
        }

        PropertySourceTarget(URI uri, int offset, int length, String propertyName)
        {
            this(uri, offset, length, propertyName, null);
        }

        String htmlLink()
        {
            return BslEditorHoverHook.parameterHintLink(
                org.eclipse.jface.internal.text.html.HTMLPrinter.convertToHTMLContent(propertyName),
                () -> openPropertySource(this));
        }
    }

    /** То же для члена, известного объектом (предложение списка): свойство или параметр. */
    static List<PropertySeeLink> seeLinksFor(EObject object, ITextViewer viewer)
    {
        if (object == null || viewer == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return List.of();
        try
        {
            List<PropertySeeLink> links = ContentAssistSessionReloader.readOnlyPeekAst(document, resource -> {
                EObject context = resource.getContents().isEmpty() ? null : resource.getContents().get(0);
                // Предложение списка — обёртка: настоящие члены лежат в её списке.
                List<EObject> members = object instanceof com._1c.g5.v8.dt.bsl.model.ProposalElement proposal
                    ? new ArrayList<>(proposal.getList()) : List.of(object);
                for (EObject member : members)
                {
                    // Предложение переменной (параметра) — вхождение-фантом, сама переменная внутри.
                    if (member instanceof com._1c.g5.v8.dt.bsl.model.FantomVariableOccurrence occurrence)
                        member = occurrence.getVariable();
                    List<PropertySeeLink> found = member instanceof Property property
                        ? (context == null ? List.<PropertySeeLink>of() : propertySeeLinks(property, context))
                        : parameterSeeLinks(member);
                    if (!found.isEmpty())
                        return found;
                }
                return List.<PropertySeeLink>of();
            });
            return links != null ? links : List.of();
        }
        catch (Throwable ex)
        {
            return List.of();
        }
    }

    private static List<PropertySeeLink> hoverPropertySeeLinks(Property property, Resource resource)
    {
        try
        {
            return propertySeeLinks(property, resource.getContents().get(0));
        }
        catch (Throwable ignored)
        {
            return List.of();
        }
    }

    /** Слово под указателем: свойство обращения под указателем, см. {@link #propertyAt}. */
    static void completePropertyHover(Object info, ITextViewer viewer, int offset)
    {
        completePropertyHover(info, viewer, offset, false);
    }

    static List<PropertySeeLink> completePropertyHoverWithLinks(Object info, ITextViewer viewer, int offset)
    {
        return completePropertyHover(info, viewer, offset, true);
    }

    private record PropertyHover(EObject object, List<PropertySeeLink> links) {}

    private static List<PropertySeeLink> completePropertyHover(Object info, ITextViewer viewer, int offset,
        boolean collectLinks)
    {
        BslExpressionDetails.request(info, null, viewer, offset);
        if (viewer == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return List.of();
        PropertyHover hover = null;
        try
        {
            hover = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                BslNodeLookup.read(parsed -> {
                    if (parsed == null || parsed.getContents().isEmpty())
                        return null;
                    Property property = propertyAt(parsed, offset);
                    if (property != null)
                    {
                        List<PropertySeeLink> links = collectLinks ? hoverPropertySeeLinks(property, parsed) : List.of();
                        return new PropertyHover(property, links);
                    }
                    var helper = parsed.getResourceServiceProvider()
                        .get(org.eclipse.xtext.resource.EObjectAtOffsetHelper.class);
                    EObject referenced = helper.resolveCrossReferencedElementAt(parsed, offset);
                    Property variable = variablePropertyForHint(referenced, parsed, offset);
                    if (variable != null)
                        return new PropertyHover(variable, List.of());
                    EObject expression = BslNodeLookup.containedAt(helper, parsed, offset);
                    return new PropertyHover(variablePropertyForHint(expression, parsed, offset), List.of());
                }, resource));
            completePropertyHover(info, hover == null ? null : hover.object(), viewer);
        }
        catch (Throwable failure)
        {
        }
        return hover == null ? List.of() : hover.links();
    }

    /**
     * Ключ — URI модуля и место создания свойства, сохранённое EDT в копиях типов.
     * Расчёт и подсказка читают разные экземпляры Module из разных ResourceSet:
     * адаптер объекта модели между ними не переносится. При новом расчёте область
     * метода/модуля очищается, включая удалённые комментарии.
     */
    private static final class PropertyDescriptions
    {
        private static final java.util.Map<String, PropertyDescriptions> byModuleUri =
            new java.util.concurrent.ConcurrentHashMap<>();
        private final java.util.Map<String, String> values = new java.util.concurrent.ConcurrentHashMap<>();

        static PropertyDescriptions of(Module module)
        {
            return forModuleUri(EcoreUtil.getURI(module));
        }

        static PropertyDescriptions forModuleUri(URI uri)
        {
            return byModuleUri.computeIfAbsent(uri.trimFragment().toString(),
                ignored -> new PropertyDescriptions());
        }

        /** Растёт при каждом изменении любого описания: по нему устаревает {@code FILLED_DESCRIPTIONS}. */
        private static final java.util.concurrent.atomic.AtomicLong version =
            new java.util.concurrent.atomic.AtomicLong();

        static long version()
        {
            return version.get();
        }

        void clear(Method scope)
        {
            boolean removed;
            if (scope == null)
            {
                removed = !values.isEmpty();
                values.clear();
            }
            else
                removed = values.keySet().removeIf(key -> key.startsWith(scope.getName() + "\n")); //$NON-NLS-1$
            if (removed)
                version.incrementAndGet();
        }

        private static String key(Property property)
        {
            if (!(property instanceof DerivedProperty derived)
                || !(derived.getSource() instanceof BslDerivedPropertySource source))
                return null;
            return source.getMethodName() + "\n" + source.getLocalOffset() + "\n" //$NON-NLS-1$ //$NON-NLS-2$
                + property.getName().toLowerCase(Locale.ROOT);
        }

        void put(Property property, String description)
        {
            String key = key(property);
            if (key == null)
                return;
            String value = description == null ? "" : description; //$NON-NLS-1$
            if (!value.equals(values.put(key, value)))
                version.incrementAndGet();
        }

        String get(Property property)
        {
            String key = key(property);
            String result = key == null ? null : values.get(key);
            if (result != null && result.isEmpty())
                result = null;
            return result;
        }

        boolean contains(Property property)
        {
            String key = key(property);
            return key != null && values.containsKey(key);
        }
    }

    /** getCommentAfterObject возвращает ["//Returns:", "// …"], а не только текст строки. */
    private static String sideCommentDescription(List<String> lines)
    {
        if (lines == null)
            return null;
        for (String line : lines)
        {
            String description = sideCommentDescription(line);
            if (description != null)
                return description;
        }
        return null;
    }

    /** Явный разделитель «типы - описание», в том числе «// - описание» без типов. */
    private static String sideCommentDescription(String line)
    {
        String text = line.startsWith("//") ? line.substring(2).trim() : line.trim(); //$NON-NLS-1$
        var delimiter = java.util.regex.Pattern.compile("(?:^|\\s)-(?=\\s|$)").matcher(text); //$NON-NLS-1$
        if (!delimiter.find())
            return null;
        String result = text.substring(delimiter.end()).trim();
        return result.isEmpty() ? null : result;
    }

    /**
     * Разложенные описания по ключу функции ({@code BslDocCommentComputedTypes.methodLabel}).
     * EDT разбирает комментарий функции заново для каждого места её вызова — в сборке тысячи
     * раз подряд для одной функции (лог окна ожидания 17.10.2026: 9645 раз за 43 с), а
     * описания для того же списка типов выходят одни и те же.
     */
    private static final java.util.Map<String, FilledDescriptions> FILLED_DESCRIPTIONS =
        new java.util.concurrent.ConcurrentHashMap<>();

    /** {@code types} сравнивается по ссылке: это список из кэша типов возврата функции. */
    private record FilledDescriptions(java.lang.ref.WeakReference<List<?>> typesRef, long version,
        List<FilledDescription> parts)
    {
        List<?> types()
        {
            return typesRef == null ? null : typesRef.get();
        }
    }

    /**
     * Путь от корневой секции: тройки «определение, поле, вложенная секция», последняя —
     * без секции.
     */
    private record FilledDescription(int[] path, String text)
    {
    }

    /**
     * {@link #collectPropertyDescriptions(TypeSection, List, EObject, int[], List)} с повтором
     * разложенного результата. Повтор годен, пока тот же список типов и не менялось ни одно
     * описание ({@link PropertyDescriptions#version()}); структуру секции при тех же типах
     * штатный {@code TypeSection.fill} строит ту же.
     *
     * @return {@code true}, если описания взяты из кэша
     */
    static boolean fillPropertyDescriptions(Object section, List<?> types, List<?> cacheTypes,
        String cacheKey, EObject context)
    {
        if (!(section instanceof TypeSection typeSection))
            return false;
        long version = PropertyDescriptions.version();
        FilledDescriptions cached = cacheKey == null ? null : FILLED_DESCRIPTIONS.get(cacheKey);
        if (cached != null && cached.types() == cacheTypes && cached.version() == version)
        {
            for (FilledDescription part : cached.parts())
                applyDescription(typeSection, part);
            return true;
        }
        List<FilledDescription> parts = new ArrayList<>();
        collectPropertyDescriptions(typeSection, types, context, new int[0], parts);
        if (cacheKey != null)
            FILLED_DESCRIPTIONS.put(cacheKey,
                new FilledDescriptions(new java.lang.ref.WeakReference<>(cacheTypes), version, parts));
        return false;
    }

    private static void applyDescription(TypeSection section, FilledDescription part)
    {
        TypeSection.FieldDefinition field = fieldAt(section, part.path());
        if (field != null && field.getDescription().getParts().isEmpty())
            field.getDescription().addPart(new TextPart(field.getDescription(),
                field.getLineNumber(), part.text()));
    }

    /** Поле по пути из {@link #childPath}; {@code null}, если секция собрана иначе. */
    private static TypeSection.FieldDefinition fieldAt(TypeSection section, int[] path)
    {
        TypeSection current = section;
        for (int i = 0; i + 1 < path.length; i += 3)
        {
            var definitions = current.getTypeDefinitions();
            if (path[i] >= definitions.size())
                return null;
            var fields = definitions.get(path[i]).getFieldDefinitionExtension();
            if (path[i + 1] >= fields.size())
                return null;
            var field = fields.get(path[i + 1]);
            if (i + 2 >= path.length)
                return field;
            var nested = field.getTypeSections();
            if (path[i + 2] >= nested.size())
                return null;
            current = nested.get(path[i + 2]);
        }
        return null;
    }

    /**
     * Место создания полей секции результата по ключу функции; повтор годен для того же
     * списка типов, как у {@link #FILLED_DESCRIPTIONS}.
     */
    private static final java.util.Map<String, FilledSources> FILLED_SOURCES =
        new java.util.concurrent.ConcurrentHashMap<>();

    private record FilledSources(java.lang.ref.WeakReference<List<?>> typesRef, List<FilledSource> parts)
    {
        List<?> types()
        {
            return typesRef == null ? null : typesRef.get();
        }
    }

    /** {@code localOffset} — смещение вызова {@code Вставить} от начала метода, как у EDT. */
    private record FilledSource(int[] path, int localOffset)
    {
    }

    /**
     * Ставит полям секции результата, собранной штатным {@code TypeSection.fill}, место
     * создания свойства — вызов {@code Вставить}/{@code Добавить}.
     * <p>
     * Свойство по полю комментария EDT создаёт в
     * {@code BslDocumentationComment.createDerivedPropertySource}: смещение = смещение имени
     * поля + смещение его строки комментария ({@code getLineGlobalOffsets}). У собранной
     * секции строк в тексте нет, смещение выходит 0 — начало метода, и подсказка не находит
     * описание из бокового комментария вставки. Ставится, только если вставка в том же
     * методе и модуле, что и комментарий: иначе смещение относилось бы к чужому методу.
     */
    static void alignFieldSources(Object section, Object comment, List<?> types, List<?> cacheTypes,
        String cacheKey)
    {
        if (!(section instanceof TypeSection typeSection)
            || !(comment instanceof BslDocumentationComment documentation))
            return;
        FilledSources cached = cacheKey == null ? null : FILLED_SOURCES.get(cacheKey);
        List<FilledSource> parts;
        if (cached != null && cached.types() == cacheTypes)
            parts = cached.parts();
        else
        {
            parts = new ArrayList<>();
            // Своих геттеров у этих полей нет; это те же поля, что EDT кладёт в источник.
            Object methodName = Global.getField(documentation, "methodName"); //$NON-NLS-1$
            Object moduleUri = Global.getField(documentation, "moduleURI"); //$NON-NLS-1$
            if (methodName instanceof String name && !name.isEmpty() && moduleUri instanceof URI uri)
                collectFieldSources(typeSection, types, name, uri.trimFragment(), new int[0], parts);
            if (cacheKey != null)
                FILLED_SOURCES.put(cacheKey, new FilledSources(new java.lang.ref.WeakReference<>(cacheTypes), parts));
        }
        int[] lineOffsets = documentation.getLineGlobalOffsets();
        for (FilledSource part : parts)
        {
            TypeSection.FieldDefinition field = fieldAt(typeSection, part.path());
            if (field == null)
                continue;
            int line = field.getLineNumber();
            int lineOffset = lineOffsets != null && line >= 0 && line < lineOffsets.length
                ? lineOffsets[line] : 0;
            field.setNameOffset(part.localOffset() - lineOffset);
        }
    }

    /** Снимает производные кэши описаний для вытесненной функции. */
    static void forget(String cacheKey)
    {
        if (cacheKey == null)
            return;
        FILLED_DESCRIPTIONS.remove(cacheKey);
        FILLED_SOURCES.remove(cacheKey);
    }

    private static void collectFieldSources(TypeSection typeSection, List<?> types, String methodName,
        URI moduleUri, int[] path, List<FilledSource> filled)
    {
        var definitions = typeSection.getTypeDefinitions();
        for (int definitionIndex = 0; definitionIndex < definitions.size(); definitionIndex++)
        {
            var definition = definitions.get(definitionIndex);
            if (definition.getTypeName() == null)
                continue;
            java.util.Map<String, List<Property>> properties = propertiesByName(definition.getTypeName(), types);
            var fields = definition.getFieldDefinitionExtension();
            for (int fieldIndex = 0; fieldIndex < fields.size(); fieldIndex++)
            {
                var field = fields.get(fieldIndex);
                List<Property> matching = properties.get(field.getName());
                if (matching == null)
                    continue;
                int[] fieldPath = childPath(path, definitionIndex, fieldIndex);
                for (Property property : matching)
                {
                    if (property instanceof DerivedProperty derived
                        && derived.getSource() instanceof BslDerivedPropertySource source
                        && methodName.equalsIgnoreCase(source.getMethodName())
                        && source.getModuleUri() != null
                        && moduleUri.equals(URI.createURI(source.getModuleUri()).trimFragment())
                        && filled.stream().noneMatch(part -> java.util.Arrays.equals(part.path(), fieldPath)))
                        filled.add(new FilledSource(fieldPath, source.getLocalOffset()));
                    List<TypeItem> nestedTypes = property.getTypeContainer() instanceof TypeContainerRef ref
                        ? ref.getTypes() : property.getTypes();
                    var nestedSections = field.getTypeSections();
                    for (int sectionIndex = 0; sectionIndex < nestedSections.size(); sectionIndex++)
                        collectFieldSources(nestedSections.get(sectionIndex), nestedTypes, methodName, moduleUri,
                            childPath(path, definitionIndex, fieldIndex, sectionIndex), filled);
                }
            }
        }
    }

    /** Свойства контекстных типов, чьё имя совпадает с именем определения типа секции. */
    private static java.util.Map<String, List<Property>> propertiesByName(String typeName, List<?> types)
    {
        java.util.Map<String, List<Property>> properties =
            new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Object item : types)
            if (item instanceof Type type && !type.eIsProxy()
                && (typeName.equals(McoreUtil.getTypeName(type))
                    || typeName.equals(McoreUtil.getTypeNameRu(type))))
            {
                Type owner = BslDocCommentComputedTypes.fillPropertyOwner(List.of(type), false);
                if (owner == null || owner.getContextDef() == null)
                    continue;
                for (Property property : owner.getContextDef().allProperties())
                {
                    String name = property.getName();
                    if (name != null)
                        properties.computeIfAbsent(name, ignored -> new ArrayList<>()).add(property);
                }
            }
        return properties;
    }

    private static int[] childPath(int[] path, int... tail)
    {
        int[] result = java.util.Arrays.copyOf(path, path.length + tail.length);
        System.arraycopy(tail, 0, result, path.length, tail.length);
        return result;
    }

    /** Переносит описания в поля секции результата, которую собрал штатный TypeSection.fill. */
    private static void collectPropertyDescriptions(TypeSection typeSection, List<?> types, EObject context,
        int[] path, List<FilledDescription> filled)
    {
        var definitions = typeSection.getTypeDefinitions();
        for (int definitionIndex = 0; definitionIndex < definitions.size(); definitionIndex++)
        {
            var definition = definitions.get(definitionIndex);
            if (definition.getTypeName() == null)
                continue;
            java.util.Map<String, List<Property>> properties = propertiesByName(definition.getTypeName(), types);
            var fields = definition.getFieldDefinitionExtension();
            for (int fieldIndex = 0; fieldIndex < fields.size(); fieldIndex++)
            {
                var field = fields.get(fieldIndex);
                List<Property> matching = properties.get(field.getName());
                if (matching == null)
                    continue;
                // Сохраняем все совпадения и их порядок: одноимённые свойства могут
                // приходить из нескольких контекстных типов и давать разные вложенные типы.
                for (Property property : matching)
                {
                    if (field.getDescription().getParts().isEmpty())
                    {
                        String description = propertyDescription(property, context);
                        if (description != null)
                        {
                            field.getDescription().addPart(new TextPart(field.getDescription(),
                                field.getLineNumber(), description));
                            filled.add(new FilledDescription(
                                childPath(path, definitionIndex, fieldIndex), description));
                        }
                    }
                    List<TypeItem> nestedTypes = property.getTypeContainer() instanceof TypeContainerRef ref
                        ? ref.getTypes() : property.getTypes();
                    var nestedSections = field.getTypeSections();
                    for (int sectionIndex = 0; sectionIndex < nestedSections.size(); sectionIndex++)
                        collectPropertyDescriptions(nestedSections.get(sectionIndex), nestedTypes, context,
                            childPath(path, definitionIndex, fieldIndex, sectionIndex), filled);
                }
            }
        }
    }

    /**
     * Дописывает типы комментария в свойство, созданное EDT для этого ключа. Ищем среди типов
     * переменной-источника сразу после вызова: именно там лежит структура (или таблица
     * значений) с новым свойством.
     */
    private static void fillProperty(Invocation invocation, String key,
        Collection<TypeItem> commentTypes, String description, boolean writeDescription,
        Map<Module, List<Variable>> variablesByModule)
    {
        Variable variable = sourceVariable(
            ((DynamicFeatureAccess)invocation.getMethodAccess()).getSource());
        if (variable == null)
            return;
        Environmental environmental =
            EcoreUtil2.getContainerOfType(invocation, Environmental.class);
        ICompositeNode node = NodeModelUtils.findActualNodeFor(invocation);
        if (environmental == null || node == null)
            return;
        // Смещение — конец вызова: именно с него EDT заводит состояние с расширенной
        // структурой (CreatorTreeState.checkForExpandingStructureTypeContextDef).
        List<TypeItem> types = TypeSystemUtil.getVariableTypesAtOffset(variable,
            node.getEndOffset(), environmental.environments());
        if (types == null || types.isEmpty())
            return;

        // Типы значений колонок EDT хранит у свойств строки. Для таблицы строки лежат
        // в collectionElementTypes, для дерева — в элементах коллекции «Строки».
        List<TypeItem> search = new ArrayList<>(types);
        Collection<TypeItem> elements =
            TypeSystemUtil.getCollectionElementTypes(types, invocation);
        if (elements != null)
            search.addAll(elements);
        for (TypeItem item : types)
            if ("ValueTree".equals(McoreUtil.getTypeName(item)) //$NON-NLS-1$
                && EcoreUtil.resolve(item, invocation) instanceof Type tree && !tree.eIsProxy()
                && tree.getContextDef() != null)
            {
                TypeContainer rows = ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(tree);
                if (rows != null)
                    search.addAll(rows.allTypes());
            }

        List<TypeItem> definedTypes = List.of();
        for (TypeItem item : search)
        {
            if (!(item instanceof Type type) || type.eIsProxy())
                continue;
            ContextDef contextDef = type.getContextDef();
            if (contextDef == null)
                continue;
            for (Property property : contextDef.getProperties())
            {
                if (!(property instanceof DerivedProperty)
                    || !key.equalsIgnoreCase(property.getName()))
                    continue;
                if (property.getTypeContainer() instanceof TypeContainerRef ref)
                {
                    dropRepeatedTypes(ref.getTypes());
                    addMissing(ref.getTypes(), commentTypes);
                    // Колонка без ОписаниеТипов — Произвольный. Пустой список при слиянии
                    // с конкретной ссылкой пропадает и в подсказке (#1156).
                    stampUntypedColumn(invocation, property, ref);
                    List<TypeItem> defined = stampDefinedTypeColumn(invocation, property, ref);
                    if (!defined.isEmpty())
                        definedTypes = defined;
                }
                Module module = EcoreUtil2.getContainerOfType(invocation, Module.class);
                if (writeDescription && module != null)
                    PropertyDescriptions.of(module).put(property, description);
            }
        }
        // Состав определяемого типа попадает в одну строку, а проверка после Если
        // читает другую. Перенос только в состояния на этом Добавить и ниже по тексту.
        if (!definedTypes.isEmpty())
            propagateColumnTypes(variable, key, definedTypes, invocation, variablesByModule);
    }

    /**
     * {@code Колонки.Добавить("Имя")} без {@code ОписаниеТипов}: в контейнер свойства строки
     * дописывается «Произвольный», чтобы подсказка и объединение веток его не теряли.
     */
    private static void stampUntypedColumn(Invocation invocation, Property property, TypeContainerRef ref)
    {
        if (!(property instanceof DerivedProperty) || property.eIsProxy()
            || !typelessColumnAdd(invocation) || !valueRowColumn(property))
            return;
        boolean present = false;
        for (TypeItem item : ref.getTypes())
            if ("Arbitrary".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
            {
                present = true;
                break;
            }
        if (present)
            return;
        TypeItem arbitrary = arbitraryType(invocation);
        if (arbitrary != null)
            addMissing(ref.getTypes(), List.of(arbitrary));
    }

    /**
     * {@code Колонки.Добавить("Имя", Метаданные.ОпределяемыеТипы.Имя.Тип)}: EDT записывает типы
     * только из {@code Новый ОписаниеТипов("...")}. Состав определяемого типа иначе пуст и при
     * слиянии веток пропадает.
     */
    private static List<TypeItem> stampDefinedTypeColumn(Invocation invocation, Property property,
        TypeContainerRef ref)
    {
        if (!(property instanceof DerivedProperty) || property.eIsProxy() || !valueRowColumn(property))
            return List.of();
        Expression argument = columnTypeArgument(invocation);
        String definedName = definedTypeName(argument);
        if (definedName == null)
            return List.of();
        DefinedType definedType = definedType(invocation, definedName);
        List<TypeItem> types = definedType == null ? List.of() : definedTypeTypes(definedType);
        if (!types.isEmpty())
            addMissing(ref.getTypes(), types);
        return types;
    }

    /**
     * Состав определяемого типа рождается на {@code Колонки.Добавить}. Колонка другой ветки
     * уже есть выше и её список типов общий: дописывать в него нельзя. В состояниях на
     * {@code Добавить} и ниже эта таблица заменяется своей копией, и состав дописывается
     * только в копию. Выше по тексту этого метода остаётся прежний объект. Состояния
     * других методов, уже держащие этот объект (возврат функции посчитан раньше),
     * переводятся на копию: иначе проверка члена видит узкий тип до {@code Добавить}.
     */
    private static void propagateColumnTypes(Variable variable, String key, List<TypeItem> types, EObject context,
        Map<Module, List<Variable>> variablesByModule)
    {
        ICompositeNode born = NodeModelUtils.findActualNodeFor(context);
        VariableTypeStateProviderCollector collector = variable.getTypeStateProvider();
        if (born == null || collector == null)
            return;
        int bornAt = born.getOffset();
        Method home = EcoreUtil2.getContainerOfType(context, Method.class);
        java.util.Set<Property> earlier = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        java.util.Set<VariableTypeState> earlierStates =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        java.util.Map<TypeItem, TypeItem> clones = new java.util.IdentityHashMap<>();
        java.util.Map<TypeItem, TypeItem> rows = new java.util.IdentityHashMap<>();
        java.util.Set<Property> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (boolean before : new boolean[] {true, false})
        {
            for (TypeSystemMode mode : TypeSystemMode.values())
            {
                VariableTypeStateProvider provider = collector.get(mode);
                if (provider == null || provider.getAll() == null)
                    continue;
                for (VariableTypeState state : new ArrayList<>(provider.getAll()))
                {
                    if (state == null || !state.hasTypes())
                        continue;
                    int position = state.getOffset() + state.getBlockOffset();
                    if (before != (position < bornAt))
                        continue;
                    if (before)
                    {
                        earlier.addAll(rowColumns(state, key, context));
                        earlierStates.add(state);
                        continue;
                    }
                    for (Property property : rowColumns(state, key, context))
                    {
                        if (earlier.contains(property) || !seen.add(property)
                            || !(property.getTypeContainer() instanceof TypeContainerRef ref))
                            continue;
                        addMissing(ref.getTypes(), types);
                    }
                    if (!(state.getTypes() instanceof Collection<?> live))
                        continue;
                    List<TypeItem> shared = new ArrayList<>();
                    for (Object item : new ArrayList<>(live))
                        if (item instanceof TypeItem typeItem && ownsEarlierColumn(typeItem, earlier, key, context))
                            shared.add(typeItem);
                    for (TypeItem original : shared)
                    {
                        TypeItem copy = clones.get(original);
                        if (copy == null)
                        {
                            if (!(EcoreUtil.copy((EObject)original) instanceof TypeItem copied))
                                continue;
                            addColumnTypes(copied, key, types, context);
                            clones.put(original, copied);
                            mapRowCopies(original, copied, rows, context);
                            copy = copied;
                        }
                        List<Object> same = new ArrayList<>();
                        for (Object item : live)
                            if (item == original)
                                same.add(item);
                        live.removeAll(same);
                        state.addType(copy);
                    }
                }
            }
        }
        if (!clones.isEmpty())
            retargetColumnTypes(variable, home, bornAt, earlierStates, clones, rows, variablesByModule);
        // Проверка члена читает типы свойства, которое было выше Добавить.
        // В само свойство состав не пишем — иначе он появится и выше по тексту.
        ColumnMerges.remember(EcoreUtil2.getContainerOfType(variable, Module.class), home, bornAt, earlier, types);
    }

    /**
     * Состав колонки для поиска следующего члена ({@code Ссылка.Префикс}).
     * Выше {@code Добавить} в том же методе не отдаётся.
     */
    static List<TypeItem> columnConstituents(DynamicFeatureAccess access)
    {
        if (access == null || access.getFeatureEntries().isEmpty())
            return List.of();
        Module module = EcoreUtil2.getContainerOfType(access, Module.class);
        ColumnMerges merges = ColumnMerges.find(module);
        if (merges == null)
            return List.of();
        ICompositeNode node = NodeModelUtils.findActualNodeFor(access);
        int offset = node == null ? -1 : node.getOffset();
        Method method = EcoreUtil2.getContainerOfType(access, Method.class);
        List<TypeItem> extra = new ArrayList<>();
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            if (!(entry.getFeature() instanceof Property property))
                continue;
            ColumnMerges.Merge merge = merges.get(property);
            if (merge == null || method == merge.method && offset >= 0 && offset < merge.bornAt)
                continue;
            addMissing(extra, merge.types);
        }
        return extra;
    }

    /**
     * Проверка присваивания читает типы свойства из результата {@code getLastObject}.
     * Это свойство выше {@code Добавить} и в нём только узкий тип. Для этого обращения
     * подменяется свойство с тем же именем и полным составом; общее свойство не меняется.
     */
    static Object widenResolvedColumn(Object[] args)
    {
        if (args == null || args.length < 2 || !(args[0] instanceof List<?> entries)
            || !(args[1] instanceof DynamicFeatureAccess access))
            return args == null || args.length == 0 ? null : args[0];
        for (Object item : entries)
        {
            if (!(item instanceof FeatureEntry entry) || !(entry.getFeature() instanceof DerivedProperty property)
                || !(property.getTypeContainer() instanceof TypeContainerRef source))
                continue;
            List<TypeItem> extra = constituents(access, property);
            if (extra.isEmpty())
                continue;
            DerivedProperty wide = McoreFactory.eINSTANCE.createDerivedProperty();
            wide.setName(property.getName());
            String nameRu = property.getNameRu();
            wide.setNameRu(nameRu == null || nameRu.isEmpty() ? property.getName() : nameRu);
            wide.setReadable(property.isReadable());
            wide.setWritable(property.isWritable());
            TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
            wide.setTypeContainer(container);
            addMissing(container.getTypes(), source.getTypes());
            addMissing(container.getTypes(), extra);
            entry.setFeature(wide);
        }
        return args[0];
    }

    private static List<TypeItem> constituents(DynamicFeatureAccess access, Property property)
    {
        Module module = EcoreUtil2.getContainerOfType(access, Module.class);
        ColumnMerges merges = ColumnMerges.find(module);
        if (merges == null)
            return List.of();
        ColumnMerges.Merge merge = merges.get(property);
        if (merge == null)
            return List.of();
        ICompositeNode node = NodeModelUtils.findActualNodeFor(access);
        int offset = node == null ? -1 : node.getOffset();
        Method method = EcoreUtil2.getContainerOfType(access, Method.class);
        if (method == merge.method && offset >= 0 && offset < merge.bornAt)
            return List.of();
        return merge.types;
    }

    /** Состав колонок, который нельзя писать в свойство выше места рождения. */
    private static final class ColumnMerges
        extends org.eclipse.emf.common.notify.impl.AdapterImpl
    {
        private final java.util.Map<Property, Merge> columns = new java.util.IdentityHashMap<>();

        private static final class Merge
        {
            final Method method;
            final int bornAt;
            final List<TypeItem> types;

            Merge(Method method, int bornAt, List<TypeItem> types)
            {
                this.method = method;
                this.bornAt = bornAt;
                this.types = types;
            }
        }

        static void clear(Module module)
        {
            ColumnMerges merges = find(module);
            if (merges != null)
                merges.columns.clear();
        }

        static void remember(Module module, Method method, int bornAt, java.util.Set<Property> properties,
            List<TypeItem> types)
        {
            if (module == null || properties == null || properties.isEmpty() || types == null || types.isEmpty())
                return;
            ColumnMerges merges = find(module);
            if (merges == null)
            {
                merges = new ColumnMerges();
                module.eAdapters().add(merges);
            }
            List<TypeItem> stored = List.copyOf(types);
            for (Property property : properties)
                merges.columns.put(property, new Merge(method, bornAt, stored));
        }

        static ColumnMerges find(Module module)
        {
            if (module == null)
                return null;
            for (org.eclipse.emf.common.notify.Adapter adapter : module.eAdapters())
                if (adapter instanceof ColumnMerges merges)
                    return merges;
            return null;
        }

        Merge get(Property property)
        {
            return columns.get(property);
        }
    }

    /** Строка копии таблицы соответствует строке исходной таблицы. */
    private static void mapRowCopies(TypeItem original, TypeItem copy, java.util.Map<TypeItem, TypeItem> rows,
        EObject context)
    {
        List<TypeItem> left = rowTypes(original, context);
        List<TypeItem> right = rowTypes(copy, context);
        int count = Math.min(left.size(), right.size());
        for (int index = 0; index < count; index++)
            rows.putIfAbsent(left.get(index), right.get(index));
    }

    private static List<TypeItem> rowTypes(TypeItem item, EObject context)
    {
        List<TypeItem> rows = new ArrayList<>();
        collectRows(List.of(item), rows);
        Collection<TypeItem> elements = TypeSystemUtil.getCollectionElementTypes(List.of(item), context);
        if (elements != null)
            collectRows(elements, rows);
        return rows;
    }

    private static void collectRows(Iterable<TypeItem> items, List<TypeItem> rows)
    {
        for (TypeItem item : items)
        {
            if (!(item instanceof Type type) || type.eIsProxy())
                continue;
            String typeName = McoreUtil.getTypeName(type);
            if ("ValueTableRow".equals(typeName) || "ValueTreeRow".equals(typeName)) //$NON-NLS-1$ //$NON-NLS-2$
                rows.add(item);
        }
    }

    /**
     * Состояния вне участка «выше {@code Добавить}» в том же методе переводятся
     * с исходной таблицы и её строки на копию с составом колонки.
     */
    private static void retargetColumnTypes(Variable source, Method home, int bornAt,
        java.util.Set<VariableTypeState> earlierStates, java.util.Map<TypeItem, TypeItem> clones,
        java.util.Map<TypeItem, TypeItem> rows, Map<Module, List<Variable>> variablesByModule)
    {
        Module module = EcoreUtil2.getContainerOfType(source, Module.class);
        if (module == null)
            return;
        java.util.Map<TypeItem, TypeItem> replace = new java.util.IdentityHashMap<>();
        replace.putAll(clones);
        replace.putAll(rows);
        // Проход меняет состояния типов. Состав переменных в AST остаётся прежним.
        List<Variable> variables = variablesByModule.computeIfAbsent(module,
            current -> EcoreUtil2.getAllContentsOfType(current, Variable.class));
        for (Variable variable : variables)
        {
            VariableTypeStateProviderCollector collector = variable.getTypeStateProvider();
            if (collector == null)
                continue;
            Method owner = EcoreUtil2.getContainerOfType(variable, Method.class);
            for (TypeSystemMode mode : TypeSystemMode.values())
            {
                VariableTypeStateProvider provider = collector.get(mode);
                if (provider == null || provider.getAll() == null)
                    continue;
                for (VariableTypeState state : new ArrayList<>(provider.getAll()))
                {
                    if (state == null || !state.hasTypes() || earlierStates.contains(state)
                        || !(state.getTypes() instanceof Collection<?> live))
                        continue;
                    int position = state.getOffset() + state.getBlockOffset();
                    if (owner == home && position < bornAt)
                        continue;
                    List<TypeItem> copies = new ArrayList<>();
                    List<Object> same = new ArrayList<>();
                    for (Object item : live)
                    {
                        if (!(item instanceof TypeItem typeItem))
                            continue;
                        TypeItem copy = replace.get(typeItem);
                        if (copy == null)
                            continue;
                        same.add(item);
                        copies.add(copy);
                    }
                    if (copies.isEmpty())
                        continue;
                    live.removeAll(same);
                    for (TypeItem copy : copies)
                        state.addType(copy);
                }
            }
        }
    }

    /** Одноимённые колонки строк таблицы и дерева в одном состоянии переменной. */
    private static List<Property> rowColumns(VariableTypeState state, String key, EObject context)
    {
        List<TypeItem> types = new ArrayList<>();
        for (Object item : state.getTypes())
            if (item instanceof TypeItem typeItem)
                types.add(typeItem);
        return columnsOf(types, key, context);
    }

    private static boolean ownsEarlierColumn(TypeItem item, java.util.Set<Property> earlier, String key,
        EObject context)
    {
        for (Property property : columnsOf(List.of(item), key, context))
            if (earlier.contains(property))
                return true;
        return false;
    }

    /** Дописывает состав в одноимённые колонки строк внутри копии типа. */
    private static void addColumnTypes(TypeItem item, String key, List<TypeItem> types, EObject context)
    {
        for (Property property : columnsOf(List.of(item), key, context))
            if (property.getTypeContainer() instanceof TypeContainerRef ref)
            {
                addMissing(ref.getTypes(), types);
            }
    }

    private static List<Property> columnsOf(List<TypeItem> types, String key, EObject context)
    {
        List<TypeItem> search = new ArrayList<>(types);
        Collection<TypeItem> elements = TypeSystemUtil.getCollectionElementTypes(types, context);
        if (elements != null)
            search.addAll(elements);
        List<Property> columns = new ArrayList<>();
        for (TypeItem item : search)
        {
            if (!(item instanceof Type type) || type.eIsProxy() || type.getContextDef() == null)
                continue;
            String typeName = McoreUtil.getTypeName(type);
            if (!"ValueTableRow".equals(typeName) && !"ValueTreeRow".equals(typeName)) //$NON-NLS-1$ //$NON-NLS-2$
                continue;
            for (Property property : type.getContextDef().getProperties())
            {
                if (property instanceof DerivedProperty && !property.eIsProxy()
                    && key.equalsIgnoreCase(property.getName()))
                    columns.add(property);
            }
        }
        return columns;
    }

    /**
     * Все добавления колонок без литерала {@code Новый ОписаниеТипов}.
     *
     * @return были такие добавления
     */
    private static boolean stampUntypedColumns(EObject root)
    {
        if (root == null)
            return false;
        if (root instanceof Module module)
            ColumnMerges.clear(module);
        Map<Module, List<Variable>> variablesByModule = new IdentityHashMap<>();
        boolean changed = false;
        for (Invocation invocation : EcoreUtil2.getAllContentsOfType(root, Invocation.class))
        {
            if (!typelessColumnAdd(invocation) && definedTypeName(columnTypeArgument(invocation)) == null)
                continue;
            String key = insertedKey(invocation);
            if (key == null)
                continue;
            fillProperty(invocation, key, List.of(), null, false, variablesByModule);
            changed = true;
        }
        return changed;
    }

    /** Сбрасывает уже найденные члены динамических обращений модуля. */
    private static void releaseFeatureEntries(EObject root)
    {
        Module module = root instanceof Module ? (Module)root : EcoreUtil2.getContainerOfType(root, Module.class);
        releaseFeatureEntriesIn(module != null ? module : root);
    }

    private static int releaseFeatureEntriesIn(EObject scope)
    {
        int cleared = 0;
        for (DynamicFeatureAccess access : EcoreUtil2.getAllContentsOfType(scope, DynamicFeatureAccess.class))
        {
            if (!access.eIsSet(BslPackage.Literals.DYNAMIC_FEATURE_ACCESS__FEATURE_ENTRIES))
                continue;
            access.unsetFeatureEntries();
            cleared++;
        }
        return cleared;
    }

    /** Второй параметр {@code Добавить} или третий {@code Вставить}; {@code null}, если его нет. */
    private static Expression columnTypeArgument(Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
            || !isColumnCollection(access.getSource()))
            return null;
        int index = isInsert(access.getName()) ? 2 : 1;
        List<Expression> params = invocation.getParams();
        if (params.size() <= index || params.get(index) instanceof com._1c.g5.v8.dt.bsl.model.EmptyExpression)
            return null;
        return params.get(index);
    }

    /**
     * Имя из {@code Метаданные.ОпределяемыеТипы.Имя.Тип}; {@code null}, если цепочка другая.
     */
    private static String definedTypeName(Expression argument)
    {
        if (!(argument instanceof DynamicFeatureAccess type)
            || !("Тип".equalsIgnoreCase(type.getName()) || "Type".equalsIgnoreCase(type.getName())) //$NON-NLS-1$ //$NON-NLS-2$
            || !(type.getSource() instanceof DynamicFeatureAccess named) || named.getName() == null
            || named.getName().isEmpty()
            || !(named.getSource() instanceof DynamicFeatureAccess collection)
            || !("ОпределяемыеТипы".equalsIgnoreCase(collection.getName()) //$NON-NLS-1$
                || "DefinedTypes".equalsIgnoreCase(collection.getName())) //$NON-NLS-1$
            || !(collection.getSource() instanceof StaticFeatureAccess metadata)
            || !("Метаданные".equalsIgnoreCase(metadata.getName()) //$NON-NLS-1$
                || "Metadata".equalsIgnoreCase(metadata.getName()))) //$NON-NLS-1$
            return null;
        return named.getName();
    }

    private static DefinedType definedType(EObject context, String name)
    {
        Module module = EcoreUtil2.getContainerOfType(context, Module.class);
        IProject project = projectOf(module);
        if (project == null)
            return null;
        try
        {
            IV8ProjectManager manager = Global.getOsgiService(IV8ProjectManager.class);
            IV8Project v8Project = manager == null ? null : manager.getProject(project);
            Configuration configuration = v8Project instanceof IConfigurationAware aware
                ? aware.getConfiguration() : null;
            if (configuration == null)
                return null;
            for (DefinedType definedType : configuration.getDefinedTypes())
                if (definedType.getName() != null && definedType.getName().equalsIgnoreCase(name))
                    return definedType;
        }
        catch (RuntimeException ignored)
        {
            return null;
        }
        return null;
    }

    private static List<TypeItem> definedTypeTypes(DefinedType definedType)
    {
        if (definedType.getType() != null && !definedType.getType().getTypes().isEmpty())
            return definedType.getType().getTypes();
        TypeDescription description = definedType.getTypeDescription();
        return description == null || description.getTypes().isEmpty() ? List.of() : description.getTypes();
    }

    private static boolean typelessColumnAdd(Invocation invocation)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
            || !isColumnCollection(access.getSource()))
            return false;
        int index = isInsert(access.getName()) ? 2 : 1;
        List<Expression> params = invocation.getParams();
        return params.size() <= index
            || params.get(index) instanceof com._1c.g5.v8.dt.bsl.model.EmptyExpression;
    }

    /** Свойство строки таблицы или дерева значений, а не коллекции колонок. */
    private static boolean valueRowColumn(Property property)
    {
        EObject context = property.eContainer();
        EObject owner = context == null ? null : context.eContainer();
        String name = owner instanceof TypeItem item ? McoreUtil.getTypeName(item) : null;
        return "ValueTableRow".equals(name) || "ValueTreeRow".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Переменная слева: {@code Ног.Вставить(…)} и {@code ТЗ.Колонки.Добавить(…)}. */
    private static Variable sourceVariable(Expression source)
    {
        if (source instanceof DynamicFeatureAccess access)
            return sourceVariable(access.getSource());
        if (!(source instanceof StaticFeatureAccess access))
            return null;
        if (traceAddressTypes(access, access.getName()))
        {
            var entries = access.getFeatureEntries();
            EObject feature = entries.isEmpty() || entries.get(0) == null ? null : entries.get(0).getFeature();
            var states = feature instanceof Variable variable ? variable.getTypeStateProvider() : null;
            Global.tempLog("bsl-address-type-chain", "binding name=" + access.getName()
                + " offset=" + InteractiveTypes.position(access) + " entries=" + entries.size()
                + " featureId=" + System.identityHashCode(feature) + " proxy=" + (feature != null && feature.eIsProxy())
                + " light=" + (states != null && states.get(TypeSystemMode.LIGHT) != null)
                + " normal=" + (states != null && states.get(TypeSystemMode.NORMAL) != null));
        }
        if (access.getFeatureEntries().isEmpty())
            return null;
        FeatureEntry entry = access.getFeatureEntries().get(0);
        return entry.getFeature() instanceof Variable variable ? variable : null;
    }

    /** Один и тот же путь {@code А.Б.В}: та же переменная в корне и те же имена свойств. */
    static boolean sameAccessPath(Expression left, Expression right)
    {
        if (left instanceof DynamicFeatureAccess first && right instanceof DynamicFeatureAccess second)
            return first.getName() != null && first.getName().equalsIgnoreCase(second.getName())
                && sameAccessPath(first.getSource(), second.getSource());
        if (!(left instanceof StaticFeatureAccess first) || !(right instanceof StaticFeatureAccess second))
            return false;
        Variable variable = sourceVariable(first);
        return variable != null ? variable == sourceVariable(second)
            : first.getName() != null && first.getName().equalsIgnoreCase(second.getName())
                && sourceVariable(second) == null;
    }

    private static boolean traceAddressTypes(EObject object, String name)
    {
        boolean addressMap = "СоответствиеАдресаИСсылки".equalsIgnoreCase(name);
        if (!addressMap && !"СтрокаВидаКИ".equalsIgnoreCase(name) && !"СтрокаТаблицы".equalsIgnoreCase(name)
            && !"ГруппировкаПоОбъекту".equalsIgnoreCase(name) && !"ЗначениеВМассиве".equalsIgnoreCase(name))
            return false;
        Resource resource = object.eResource();
        URI uri = resource != null ? resource.getURI() : null;
        if (uri == null || uri.segmentCount() < 2 || !"РаботаСАдресами".equals(URI.decode(uri.segment(uri.segmentCount() - 2))))
            return false;
        Method method = EcoreUtil2.getContainerOfType(object, Method.class);
        return method != null && ("ИсправитьУстаревшиеАдресаПослеПроверкиАвто".equalsIgnoreCase(method.getName())
            || addressMap && "ВыявитьИИсправитьУстаревшиеАдреса".equalsIgnoreCase(method.getName()));
    }

    /**
     * Оставляет по одному экземпляру одинаковых типов значения ключа. Штатный расчёт
     * {@code Вставить("Ключ", Объект.Реквизит)} при нескольких типах объекта кладёт тип реквизита
     * от каждого: у {@code ДанныеФайла.ПодписанЭП} — «Булево» 13 раз, по справочнику
     * присоединённых файлов, и так в подсказке при наведении и в разделе возврата «см.».
     * Одинаковым считается тот же объект, та же ссылка-заглушка или то же имя у типа без
     * выведенных свойств и пути свойства. Типы с таким контекстом сравниваются по экземпляру.
     * У коллекции в ключ входят типы элементов: два «Массив» с разным составом — разные типы.
     * Иначе проверка пересечения параметра видит только первый «Массив из …» со второй строки
     * комментария.
     */
    private static void dropRepeatedTypes(List<TypeItem> types)
    {
        if (types.size() < 2)
            return;
        Set<Object> seen = new HashSet<>();
        try
        {
            types.removeIf(item -> !seen.add(sameTypeKey(item)));
        }
        catch (UnsupportedOperationException e)
        {
            // Список EDT неизменяемый — оставляем как есть.
        }
    }

    private static Object sameTypeKey(TypeItem item)
    {
        return sameTypeKey(item, null);
    }

    private static Object sameTypeKey(TypeItem item, List<TypeItem> stack)
    {
        if (item == null)
            return null;
        if (stack != null)
            for (TypeItem seen : stack)
                if (seen == item)
                    return new IdentityKey(item);
        if (item.eIsProxy())
            return ((org.eclipse.emf.ecore.InternalEObject)item).eProxyURI();
        String name = McoreUtil.getTypeName(item);
        // У коллекций метаданных одно имя типа, а путь определяет, какие имена добавит EDT.
        if (item instanceof PropertyType propertyType && !propertyType.getPropertyName().isEmpty())
            return new IdentityKey(item);
        // EDT хранит имена элементов и команд в контексте типа, вложенного в свойство формы.
        // Контекст ссылается на другие контексты, поэтому собственных свойств у него может не быть.
        if (item instanceof Type && EcoreUtil2.getContainerOfType(item, Form.class) != null)
            return new IdentityKey(item);
        if (name == null || !BslInvocationTypeRules.jsonMapEntries(item).isEmpty()
            || item instanceof Type type && type.getContextDef() != null
            && type.getContextDef().getProperties().stream().anyMatch(DerivedProperty.class::isInstance))
            return new IdentityKey(item);
        if (item instanceof Type collection)
        {
            TypeContainer elements = collection.getCollectionElementTypes();
            if (elements != null && elements.allTypes() != null && !elements.allTypes().isEmpty())
            {
                List<TypeItem> next = stack == null ? new ArrayList<>() : stack;
                next.add(item);
                try
                {
                    List<Object> nested = new ArrayList<>(elements.allTypes().size());
                    for (TypeItem element : elements.allTypes())
                        nested.add(sameTypeKey(element, next));
                    return new CollectionTypeKey(name, nested);
                }
                finally
                {
                    next.remove(next.size() - 1);
                }
            }
        }
        return name;
    }

    /**
     * Ключ коллекции: имя плюс типы элементов. Два «Массив» с одним составом схлопываются,
     * с разным — остаются оба.
     */
    private record CollectionTypeKey(String name, List<Object> elements)
    {
        CollectionTypeKey
        {
            elements = java.util.Collections.unmodifiableList(new ArrayList<>(elements));
        }
    }

    /** Ключ по ссылке на объект: {@code TypeItem} может переопределять {@code equals}. */
    private record IdentityKey(Object item)
    {
        @Override
        public boolean equals(Object other)
        {
            return other instanceof IdentityKey key && key.item == item;
        }

        @Override
        public int hashCode()
        {
            return System.identityHashCode(item);
        }
    }

    /**
     * Добавляет недостающие типы. Сравнение по имени типа, а не по объекту: расчёт может
     * повторяться на тех же объектах модели (быстрый проход редактора), и сравнение по ссылке
     * дало бы дубли в списке членов.
     */
    private static boolean addMissing(List<TypeItem> target, Collection<TypeItem> extra)
    {
        Set<String> present = new HashSet<>();
        for (TypeItem item : target)
        {
            String name = McoreUtil.getTypeName(item);
            if (name != null)
                present.add(name);
        }
        List<TypeItem> missing = new ArrayList<>();
        for (TypeItem item : extra)
        {
            String name = McoreUtil.getTypeName(item);
            if (name != null && present.add(name))
                missing.add(item);
        }
        if (missing.isEmpty())
            return false;
        target.addAll(missing);
        return true;
    }

    /** Флажок EDT «старый формат комментария» — читаем так же, как сам {@code BslTreeTypeSystem}. */
    private static boolean isOldCommentFormat(BslTreeTypeSystem self, IProject project)
    {
        try
        {
            Object preferences = service(self, "bslPreferences"); //$NON-NLS-1$
            if (preferences == null)
                return false;
            Object properties = Global.invoke(preferences, "getDocumentCommentProperties", project); //$NON-NLS-1$
            Object old = properties != null ? Global.invoke(properties, "oldCommentFormat") : null; //$NON-NLS-1$
            return Boolean.TRUE.equals(old);
        }
        catch (Throwable ignored)
        {
            return false;
        }
    }

    /**
     * Выполняет проход с контекстом операции BM. {@code BmOperationContext} без транзакции
     * не создаётся ({@code AssertionFailedException: null argument}), а штатный проход системы
     * типов свою транзакцию к этому моменту уже закрыл. Поэтому: текущая транзакция, если она
     * есть, иначе собственная задача чтения — как в {@code ConfigSearchDialogHook}.
     */
    private static void runInTransaction(BslTreeTypeSystem self, IProject project, Pass pass)
    {
        runInTransaction(self, project, context -> pass.run(context));
    }

    private static void runInTransaction(BslTreeTypeSystem self, IProject project,
        ExportModuleVariablesPass pass)
    {
        runInTransaction(self, project, context -> pass.run(context));
    }

    private interface BmPass
    {
        void run(BmOperationContext context);
    }

    private static void runInTransaction(BslTreeTypeSystem self, IProject project, BmPass pass)
    {
        INamingService naming = (INamingService)service(self, "namingService"); //$NON-NLS-1$
        IBmModelManager models = (IBmModelManager)service(self, "bmModelManager"); //$NON-NLS-1$
        if (naming == null || models == null)
            return;
        IBmModel model = models.getModel(project);
        if (model == null)
            return;
        Object engine = Global.invoke(model, "getEngine"); //$NON-NLS-1$
        Object current = engine != null ? Global.invoke(engine, "getCurrentTransaction") : null; //$NON-NLS-1$
        if (current instanceof IBmTransaction transaction)
        {
            pass.run(new BmOperationContext(naming, models, transaction));
            return;
        }
        model.executeReadonlyTask(new AbstractBmTask<Void>("comfort.structureInsertCommentTypes") //$NON-NLS-1$
        {
            @Override
            public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
            {
                pass.run(new BmOperationContext(naming, models, transaction));
                return null;
            }
        }, true);
    }

    /** {@code Перем … Экспорт; // см. …} → тип в export {@code Property} модуля. */
    private static final class ExportModuleVariablesPass
    {
        private final Module module;
        private final List<DeclareStatement> declares;
        private final IScope typeScope;
        private final IScopeProvider scopeProvider;
        private final IQualifiedNameConverter nameConverter;
        private final BslMultiLineCommentDocumentationProvider commentProvider;
        private final IV8ProjectManager v8ProjectManager;
        private final boolean oldFormat;

        ExportModuleVariablesPass(Module module, List<DeclareStatement> declares,
            IScope typeScope, IScopeProvider scopeProvider,
            IQualifiedNameConverter nameConverter,
            BslMultiLineCommentDocumentationProvider commentProvider,
            IV8ProjectManager v8ProjectManager, boolean oldFormat)
        {
            this.module = module;
            this.declares = declares;
            this.typeScope = typeScope;
            this.scopeProvider = scopeProvider;
            this.nameConverter = nameConverter;
            this.commentProvider = commentProvider;
            this.v8ProjectManager = v8ProjectManager;
            this.oldFormat = oldFormat;
        }

        void run(BmOperationContext context)
        {
            ContextDef contextDef = module.getContextDef();
            if (contextDef == null || contextDef.eIsProxy())
                return;
            for (DeclareStatement declare : declares)
            {
                try
                {
                    Collection<TypeItem> commentTypes = computeDeclareSideCommentTypes(declare,
                        typeScope, scopeProvider, nameConverter, commentProvider, v8ProjectManager,
                        oldFormat, context);
                    Environments envs = declare.environments();
                    for (ExplicitVariable variable : declare.getVariables())
                    {
                        if (variable == null || !variable.isExport())
                            continue;
                        List<TypeItem> live = liveTypesFromSeeComment(declare, oldFormat);
                        Collection<TypeItem> types = live;
                        if (types == null || types.isEmpty())
                        {
                            types = commentTypes;
                        }
                        else
                        {
                            int commentProps =
                                BslDocCommentComputedTypes.contextPropertyCount(commentTypes);
                            int liveProps =
                                BslDocCommentComputedTypes.contextPropertyCount(live);
                            if (commentProps > liveProps && commentTypes != null
                                && !commentTypes.isEmpty())
                                types = commentTypes;
                        }
                        if (types == null || types.isEmpty())
                            continue;
                        BslFormTypeContextEnrichment.enrichTypes(types);
                        List<TypeItem> portable = portableStructureTypes(types, envs);
                        replaceAllExportProperties(contextDef, variable.getName(), portable);
                    }
                }
                catch (Throwable ignored)
                {
                }
            }
        }

        /** Все одноимённые Property (Client/Server) — иначе UI читает «чужой» environment. */
        private static void replaceAllExportProperties(ContextDef contextDef, String name,
            Collection<TypeItem> types)
        {
            if (name == null || name.isEmpty())
                return;
            for (Property property : contextDef.getProperties())
            {
                if (property == null || !name.equalsIgnoreCase(property.getName()))
                    continue;
                TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                if (types != null)
                    container.getTypes().addAll(types);
                property.setTypeContainer(container);
            }
        }

        /**
         * Копия структуры для чужого модуля через
         * {@link BslDocCommentTypeMerge#copyWithRefContext}.
         */
        private static List<TypeItem> portableStructureTypes(Collection<TypeItem> source,
            Environments environments)
        {
            if (source == null || source.isEmpty())
                return List.of();
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem item : source)
            {
                if (!(item instanceof Type type) || type.eIsProxy())
                {
                    if (item != null)
                        result.add(item);
                    continue;
                }
                ContextDef sourceCtx = type.getContextDef();
                org.eclipse.emf.common.util.EList<Property> sourceProps = sourceCtx != null
                    ? (sourceCtx.allProperties() != null ? sourceCtx.allProperties()
                        : sourceCtx.getProperties())
                    : null;
                if (sourceProps == null || sourceProps.isEmpty())
                {
                    result.add(item);
                    continue;
                }
                Environments envs = environments != null ? environments : Environments.ALL;
                result.add(BslDocCommentTypeMerge.copyWithRefContext(type, envs, true));
            }
            return result;
        }

        /** Имя метода из бокового {@code // см. Модуль.Метод} → живые типы из кэша. */
        private static List<TypeItem> liveTypesFromSeeComment(DeclareStatement declare,
            boolean oldFormat)
        {
            try
            {
                Block block = EcoreUtil2.getContainerOfType(declare, Block.class);
                ICompositeNode blockNode =
                    block != null ? NodeModelUtils.findActualNodeFor(block) : null;
                if (blockNode == null)
                    return List.of();
                List<String> raw =
                    TypeSystemUtil.getCommentAfterObject(declare, blockNode, oldFormat);
                if (raw == null || raw.isEmpty())
                    return List.of();
                String methodName = seeAlsoMethodName(raw);
                if (methodName == null)
                    return List.of();
                return BslDocCommentComputedTypes.peekCachedReturnTypes(methodName);
            }
            catch (Throwable ignored)
            {
                return List.of();
            }
        }

        private static String seeAlsoMethodName(List<String> raw)
        {
            for (String line : raw)
            {
                if (line == null)
                    continue;
                String lower = line.toLowerCase(Locale.ROOT);
                int see = lower.indexOf("см."); //$NON-NLS-1$
                if (see < 0)
                    see = lower.indexOf("see"); //$NON-NLS-1$
                if (see < 0)
                    continue;
                String rest = line.substring(see).replaceFirst("(?iu)^(?:см\\.|see)\\s*", ""); //$NON-NLS-1$ //$NON-NLS-2$
                rest = rest.trim();
                if (rest.isEmpty())
                    continue;
                int end = rest.length();
                for (int i = 0; i < rest.length(); i++)
                {
                    char c = rest.charAt(i);
                    if (Character.isWhitespace(c) || c == ',' || c == ';' || c == '/')
                    {
                        end = i;
                        break;
                    }
                }
                String path = rest.substring(0, end).trim();
                int dot = path.lastIndexOf('.');
                String name = dot >= 0 ? path.substring(dot + 1) : path;
                return name.isEmpty() ? null : name;
            }
            return null;
        }
    }

    /**
     * Собственно проход: типы бокового комментария каждого вызова дописываются в созданное
     * EDT свойство. Отдельный класс, потому что зовётся из задачи чтения BM и должен нести
     * с собой всё нужное.
     */
    private static final class Pass
    {
        private final List<Invocation> candidates;
        private final IScope typeScope;
        private final IScopeProvider scopeProvider;
        private final IQualifiedNameConverter nameConverter;
        private final BslMultiLineCommentDocumentationProvider commentProvider;
        private final IV8ProjectManager v8ProjectManager;
        private final boolean oldFormat;

        Pass(List<Invocation> candidates, IScope typeScope,
            IScopeProvider scopeProvider, IQualifiedNameConverter nameConverter,
            BslMultiLineCommentDocumentationProvider commentProvider,
            IV8ProjectManager v8ProjectManager, boolean oldFormat)
        {
            this.candidates = candidates;
            this.typeScope = typeScope;
            this.scopeProvider = scopeProvider;
            this.nameConverter = nameConverter;
            this.commentProvider = commentProvider;
            this.v8ProjectManager = v8ProjectManager;
            this.oldFormat = oldFormat;
        }

        void run(BmOperationContext context)
        {
            Map<Module, List<Variable>> variablesByModule = new IdentityHashMap<>();
            for (Invocation invocation : candidates)
            {
                String key = insertedKey(invocation);
                if (key == null)
                    continue;
                try
                {
                    Statement statement =
                        EcoreUtil2.getContainerOfType(invocation, Statement.class);
                    Collection<TypeItem> commentTypes = statement == null
                        ? null
                        : TypeSystemUtil.computeCommentTypes(statement, typeScope, scopeProvider,
                            nameConverter, commentProvider, v8ProjectManager, oldFormat, context);
                    List<String> lines = sideCommentLines(statement);
                    String description = sideCommentDescription(lines);
                    // Описание без типа (// - …) тоже должно дойти до свойства.
                    fillProperty(invocation, key, commentTypes == null ? List.of() : commentTypes, description,
                        true, variablesByModule);
                }
                catch (Throwable failure)
                {
                }
            }
        }
    }

    public static IProject projectOf(Module module)
    {
        if (module == null)
            return null;
        Resource resource = module.eResource();
        URI uri = resource != null ? resource.getURI() : null;
        if (uri == null)
            return null;
        try
        {
            String projectName = null;
            if (uri.isPlatformResource())
            {
                if (uri.segmentCount() >= 2)
                    projectName = uri.segment(1);
            }
            else if ("bm".equals(uri.scheme())) //$NON-NLS-1$
            {
                projectName = uri.authority();
                if (projectName == null || projectName.isEmpty())
                {
                    if (uri.segmentCount() >= 1)
                        projectName = uri.segment(0);
                }
            }
            if (projectName == null || projectName.isEmpty())
                return null;
            return org.eclipse.core.resources.ResourcesPlugin.getWorkspace().getRoot()
                .getProject(projectName);
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /**
     * {@link TypesComputer} плюс заполнение типов у mock-экспорта внешнего модуля.
     * Единственный потребитель — {@link #installTypesComputerWrap}.
     */
    private static final class ComfortTypesComputer
        extends TypesComputer
    {
        @Override
        public List<TypeItem> compute(EObject object, Environments environments)
        {
            ValidationTypeRepeats repeats = ValidationTypeRepeats.current(object);
            InteractiveTypes interactive = INTERACTIVE_TYPES.get();
            var query = repeats == null ? null : NativeVariableQuery.forRead(object, environments);
            var answers = query == null ? null : repeats.sharedAnswers(object, interactive);
            if (answers != null)
            {
                var cached = answers.nativeTypes.get(query);
                if (cached != null)
                {
                    repeats.nativeCacheHits++;
                    if (!cached.check().equals(repeats.check))
                        repeats.nativeCrossCheckCacheHits++;
                    return new ArrayList<>(cached.types());
                }
                repeats.nativeCacheMisses++;
            }
            ValidationTypes validation = VALIDATION_TYPES.get();
            ValidationTypeRepeats timing = validation != null ? validation.timing() : null;
            long selfNanos = 0;
            long parentChildrenNanos = 0;
            long started = 0;
            if (timing != null)
            {
                parentChildrenNanos = timing.nativeChildrenNanos;
                timing.nativeChildrenNanos = 0;
                started = System.nanoTime();
            }
            List<TypeItem> result;
            try
            {
                result = super.compute(object, environments);
            }
            finally
            {
                if (timing != null)
                {
                    long inclusiveNanos = System.nanoTime() - started;
                    selfNanos = inclusiveNanos - timing.nativeChildrenNanos;
                    timing.nativeChildrenNanos = parentChildrenNanos + inclusiveNanos;
                    timing.legacyNativeNanos += selfNanos;
                    timing.legacyNativeCalls++;
                }
            }
            if (repeats != null)
            {
                Object bindings = interactive != null && !interactive.frame.parameters.isEmpty() ? interactive.frame : null;
                repeats.computed((Expression)object, environments, bindings, false,
                    timing == repeats ? selfNanos : -1);
            }
            if (answers != null && result != null && query.equals(NativeVariableQuery.forRead(object, environments)))
                answers.nativeTypes.put(query, new NativeTypeAnswer(new ArrayList<>(result), repeats.check));
            return result;
        }

        @Override
        protected List<TypeItem> _compute(com._1c.g5.v8.dt.mcore.Method method, Environments environments)
        {
            List<TypeItem> computed = FunctionReturnTypes.semanticReturnTypes(method);
            boolean nativeReturn = computed.isEmpty();
            List<TypeItem> result = nativeReturn ? super._compute(method, environments) : computed;
            if (BslDocCommentComputedTypes.traceExchangeReturn(method.getName()))
                Global.tempLog("bsl-exchange-return-refresh", "export method=" + EcoreUtil.getURI(method)
                    + " native=" + nativeReturn + " types="
                    + (result == null ? List.of() : result.stream().map(McoreUtil::getTypeName).toList()));
            return result;
        }

        @Override
        public java.util.List<TypeItem> computeTypes(EObject object, Environments environments)
        {
            List<TypeItem> shared = typesForPlatform(object, environments);
            if (shared != null)
                return shared;
            fillMockExportPropertyTypes(object);
            List<TypeItem> types = arrayExpressionTypes(super.computeTypes(object, environments), object, environments);
            // Один и тот же тип приходит из нескольких состояний EDT: у объединения и у сужения
            // разные экземпляры с одним именем. Сворачиваем здесь — до разрешения членов.
            if (types != null && types.size() > 1)
            {
                Set<Object> distinct = new HashSet<>();
                List<TypeItem> unique = null;
                int prefix = 0;
                for (TypeItem item : types)
                {
                    if (distinct.add(sameTypeKey(item)))
                    {
                        if (unique != null)
                            unique.add(item);
                    }
                    else if (unique == null)
                        unique = new ArrayList<>(types.subList(0, prefix));
                    prefix++;
                }
                if (unique != null)
                    types = unique;
            }
            List<TypeItem> result = arbitraryUntypedValueTableColumn(types, object);
            return object instanceof DynamicFeatureAccess access
                ? DocumentedReturnFields.applyTypes(result, access.getFeatureEntries(), access) : result;
        }
    }

    /** Штатное чтение состояния переменной. Разрешение динамических ссылок может менять модель. */
    private record NativeVariableQuery(IdentityKey expression, IdentityKey variable, IdentityKey state,
        Environments environments)
    {
        static NativeVariableQuery forRead(EObject object, Environments environments)
        {
            if (!(object instanceof StaticFeatureAccess access) || !(access.eResource() instanceof BslResource)
                || access.getFeatureEntries().size() != 1)
                return null;
            FeatureEntry entry = access.getFeatureEntries().get(0);
            EObject target = entry == null ? null : (EObject)entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
            if (!(target instanceof Variable variable) || variable.eIsProxy() || variable.eResource() != access.eResource())
                return null;
            var states = variable.getTypeStateProvider();
            if (states == null)
                return null;
            var state = states.get(TypeSystemMode.LIGHT);
            if (state == null)
                state = states.get(TypeSystemMode.NORMAL);
            return state == null ? null
                : new NativeVariableQuery(new IdentityKey(access), new IdentityKey(variable), new IdentityKey(state), environments);
        }
    }

    private record NativeTypeAnswer(List<TypeItem> types, String check) {}

    static void validationTypeRepeatsPhase(Module module, String phase)
    {
        switch (phase)
        {
            case "moduleChecks.begin" -> ValidationTypeRepeats.begin(module);
            case "moduleChecks.end" -> ValidationTypeRepeats.finish(module, true);
            case "diagnostic.end" -> ValidationTypeRepeats.finish(module, false);
            default -> { }
        }
    }

    static void validationTypeRepeatsCheck(Module module, Object candidate, boolean entering)
    {
        ValidationTypeRepeats repeats = ValidationTypeRepeats.CURRENT.get();
        if (repeats != null && repeats.resource.get() == module.eResource())
        {
            if (!entering && repeats.check != null)
                repeats.checkNanos.merge(repeats.check, System.nanoTime() - repeats.checkStarted, Long::sum);
            repeats.check = null;
            if (entering && candidate instanceof com.e1c.g5.v8.dt.check.ICheck<?> check)
            {
                String id = check.getCheckId();
                repeats.check = id != null ? id : check.getClass().getName();
                repeats.checks.add(repeats.check);
                repeats.checkStarted = System.nanoTime();
            }
        }
    }

    /** Счётчики одного прохода редактора, со слабыми ссылками на модель на случай прерванной проверки. */
    private static final class ValidationTypeRepeats
    {
        private static final ThreadLocal<ValidationTypeRepeats> CURRENT = new ThreadLocal<>();
        private static final String TOPIC = "bsl-validation-type-repeats";
        private static final StackWalker COMPOSITION_CALLERS = StackWalker.getInstance();

        private static final class ObjectIdentity<T extends EObject> extends WeakReference<T>
        {
            private final int hash;

            ObjectIdentity(T expression)
            {
                super(expression);
                hash = System.identityHashCode(expression);
            }

            @Override
            public int hashCode()
            {
                return hash;
            }

            @Override
            public boolean equals(Object other)
            {
                if (this == other)
                    return true;
                EObject expression = get();
                return expression != null && other instanceof ObjectIdentity<?> identity && expression == identity.get();
            }
        }

        private record Key(ObjectIdentity<Expression> expression, Environments environments, int frame, boolean refined) {}

        private enum WorkPhase
        {
            COMPOSITION, COMPOSITION_EXPRESSION, COMPOSITION_SYNTAX, COMPOSITION_PRECEDING_ASSIGNMENT, COMPOSITION_FLOW,
            RETURNS, PROPERTY
        }

        private record WorkKey(WorkPhase phase, ObjectIdentity<EObject> subject, ObjectIdentity<EObject> context,
            Environments environments, int variant, int mode) {}

        private record WorkCheck(String check, WorkPhase phase) {}

        private static final class WorkSeen
        {
            private final String firstCheck;
            private final Map<Integer, String> frames = new HashMap<>();

            WorkSeen(String firstCheck)
            {
                this.firstCheck = firstCheck;
            }
        }

        private static final class WorkTotals
        {
            private int calls;
            private int sameFrameAfterAnotherCheck;
            private int otherFrameAfterAnotherCheck;
            private long selfNanos;
            private long sameFrameNanos;
            private long otherFrameNanos;
        }

        private record Work(ValidationTypeRepeats owner, WorkKey key, int frame, String check,
            long parentChildrenNanos, long started)
        {
            void finish()
            {
                long elapsed = System.nanoTime() - started;
                long self = elapsed - owner.workChildrenNanos;
                owner.workChildrenNanos = parentChildrenNanos + elapsed;
                WorkSeen seen = owner.workSeen.computeIfAbsent(key, ignored -> new WorkSeen(check));
                String firstInFrame = seen.frames.putIfAbsent(frame, check);
                WorkTotals totals = owner.workTotals.computeIfAbsent(new WorkCheck(check, key.phase()),
                    ignored -> new WorkTotals());
                totals.calls++;
                totals.selfNanos += self;
                if (key.phase() == WorkPhase.COMPOSITION && owner.tracedForEachCollection != null)
                    owner.logForEachComposition(key, frame, elapsed, self);
                if (firstInFrame != null && !firstInFrame.equals(check))
                {
                    totals.sameFrameAfterAnotherCheck++;
                    totals.sameFrameNanos += self;
                }
                else if (firstInFrame == null && !seen.firstCheck.equals(check))
                {
                    totals.otherFrameAfterAnotherCheck++;
                    totals.otherFrameNanos += self;
                }
            }
        }

        private static final class LegacyNativeTiming
        {
            private long selfNanos;
            private long sameCheckRepeatNanos;
            private long crossCheckRepeatNanos;
            private int sameCheckRepeats;
            private int crossCheckRepeats;

            void add(long self, boolean repeat, boolean crossCheck)
            {
                selfNanos += self;
                if (repeat && crossCheck)
                {
                    crossCheckRepeats++;
                    crossCheckRepeatNanos += self;
                }
                else if (repeat)
                {
                    sameCheckRepeats++;
                    sameCheckRepeatNanos += self;
                }
            }
        }

        private static final class Counts
        {
            private final String firstCheck;
            private int calculations;
            private int crossCheckRepeats;

            Counts(String check)
            {
                firstCheck = check;
            }

            void computed(String check)
            {
                calculations++;
                if (!firstCheck.equals(check))
                    crossCheckRepeats++;
            }
        }

        private static final class Totals
        {
            private long calculations;
            private long contexts;
            private long repeatedContexts;
            private int maxCalculations;
            private long crossCheckContexts;
            private long crossCheckRepeats;

            void add(Counts counts)
            {
                contexts++;
                calculations += counts.calculations;
                maxCalculations = Math.max(maxCalculations, counts.calculations);
                if (counts.calculations > 1)
                    repeatedContexts++;
                if (counts.crossCheckRepeats > 0)
                    crossCheckContexts++;
                crossCheckRepeats += counts.crossCheckRepeats;
            }

            String summary(String label)
            {
                return " " + label + "Calculations=" + calculations + " " + label + "Contexts=" + contexts
                    + " " + label + "RepeatedContexts=" + repeatedContexts + " " + label + "Repeats=" + (calculations - contexts)
                    + " " + label + "CrossCheckContexts=" + crossCheckContexts + " " + label + "CrossCheckRepeats=" + crossCheckRepeats
                    + " " + label + "MaxCalculations=" + maxCalculations;
            }
        }

        private final WeakReference<Resource> resource;
        private final WeakReference<IParseResult> parse;
        private final WeakReference<Job> job;
        private final ValidationTypeRepeats previous;
        private final long run = System.nanoTime();
        private final Map<Key, Counts> observations = new HashMap<>();
        private final Map<Object, Integer> frames = new WeakHashMap<>();
        private final Set<String> checks = new LinkedHashSet<>();
        private final Map<String, Long> checkNanos = new LinkedHashMap<>();
        private final Map<WorkKey, WorkSeen> workSeen = new HashMap<>();
        private final Map<WorkCheck, WorkTotals> workTotals = new LinkedHashMap<>();
        private long workChildrenNanos;
        private long checkStarted;
        private long legacyCheckTypesNanos;
        private final TypeCacheTiming legacyTypeCache = new TypeCacheTiming("checkTypes");
        private final TypeCacheTiming directTypeCache = new TypeCacheTiming("direct");
        private final TypeCacheTiming legacyWithoutNested = new TypeCacheTiming("checkTypesWithoutNested");
        private final TypeCacheTiming directWithoutNested = new TypeCacheTiming("directWithoutNested");
        private final TypeCacheTiming forEachTypeCache = new TypeCacheTiming("forEach");
        private final TypeCacheTiming forEachWithoutNested = new TypeCacheTiming("forEachWithoutNested");
        private final LegacyNativeTiming legacyTiming = new LegacyNativeTiming();
        private long legacyNativeNanos;
        private long nativeChildrenNanos;
        private int legacyCheckTypesCalls;
        private int legacyNativeCalls;
        private int frameCount;
        private int nativeCacheHits;
        private int nativeCrossCheckCacheHits;
        private int nativeCacheMisses;
        private int argumentCacheBypasses;
        private int functionTypeCacheHits;
        private int functionTypeCacheMisses;
        private int functionArgumentCacheHits;
        private int functionArgumentCacheMisses;
        private int refinedCacheHits;
        private int refinedWithProvidedTypes;
        private String check;
        private String tracedForEachCollection;
        private boolean tracedForEach;
        private int receiverTransitions;
        private int receiverTransitionsWithBinding;
        private int receiverTransitionsWithReadyTypes;
        private int receiverTransitionsMatching;
        private int receiverSkipCandidates;
        private int receiverColdSkipCandidates;
        private long receiverColdSkipCandidateNanos;

        ValidationTypeRepeats(XtextResource resource, Job job, ValidationTypeRepeats previous)
        {
            this.resource = new WeakReference<>(resource);
            parse = new WeakReference<>(resource.getParseResult());
            this.job = new WeakReference<>(job);
            this.previous = previous;
        }

        static void begin(Module module)
        {
            if (!(module.eResource() instanceof XtextResource resource))
                return;
            Job job = Job.getJobManager().currentJob();
            ValidationTypeRepeats previous = CURRENT.get();
            if (previous != null && (previous.job.get() != job || previous.resource.get() == resource))
                previous = null;
            CURRENT.set(new ValidationTypeRepeats(resource, job, previous));
        }

        static ValidationTypeRepeats current(EObject object)
        {
            ValidationTypeRepeats repeats = CURRENT.get();
            if (repeats == null || repeats.check == null || !(object instanceof Expression))
                return null;
            Resource resource = repeats.resource.get();
            return resource != null && object.eResource() == resource ? repeats : null;
        }

        List<TypeItem> forEachTypes(EObject expression, Environments environments,
            java.util.function.BooleanSupplier canceled, boolean withoutNested)
        {
            TypeCacheTiming timing = withoutNested ? forEachWithoutNested : forEachTypeCache;
            Resource moduleResource = resource.get();
            URI uri = moduleResource == null ? null : moduleResource.getURI();
            if (!withoutNested || uri == null
                || !uri.toString().endsWith("/CommonModules/УправлениеДоступомСлужебный/Module.bsl"))
                return timing.lookup(expression, environments, canceled, withoutNested);
            tracedForEach = true;
            String previous = tracedForEachCollection;
            tracedForEachCollection = compositionTraceExpression(expression);
            try
            {
                return timing.lookup(expression, environments, canceled, withoutNested);
            }
            finally
            {
                tracedForEachCollection = previous;
            }
        }

        private void logForEachComposition(WorkKey key, int frame, long elapsed, long self)
        {
            EObject source = key.subject().get();
            InteractiveTypes active = INTERACTIVE_TYPES.get();
            String callers = COMPOSITION_CALLERS.walk(stack -> stack
                .filter(caller -> caller.getClassName().startsWith("tormozit.")
                    && !caller.getClassName().contains("$ValidationTypeRepeats")
                    && !caller.getMethodName().startsWith("lambda$")
                    && !"computeAtRead".equals(caller.getMethodName()))
                .limit(18)
                .map(caller -> caller.getClassName().substring("tormozit.".length()) + "."
                    + caller.getMethodName() + ":" + caller.getLineNumber())
                .collect(java.util.stream.Collectors.joining(" <- ")));
            Resource loopResource = resource.get();
            Global.tempLog("bsl-for-each-structure-composition", "run=" + run
                + " loopModule=" + (loopResource == null ? null : loopResource.getURI())
                + " " + tracedForEachCollection
                + " sourceModule=" + (source == null || source.eResource() == null ? null : source.eResource().getURI())
                + " " + compositionTraceExpression(source)
                + " depth=" + key.variant() + " frame=" + frame + " environments=" + key.environments()
                + " currentMode=" + (active == null ? "outside" : active.withoutNested ? "light" : "full")
                + " elapsedUs=" + elapsed / 1_000 + " workSelfUs=" + self / 1_000
                + " callers=[" + callers + "]");
        }

        private static String compositionTraceExpression(EObject expression)
        {
            if (expression == null)
                return "expression=<unavailable>";
            var node = NodeModelUtils.findActualNodeFor(expression);
            Method method = EcoreUtil2.getContainerOfType(expression, Method.class);
            String text = node == null ? "" : node.getText().replaceAll("\\s+", " ").strip();
            if (text.length() > 200)
                text = text.substring(0, 200) + "…";
            return "method=" + (method == null ? "-" : method.getName())
                + " line=" + (node == null ? -1 : node.getStartLine())
                + " offset=" + (node == null ? -1 : node.getOffset())
                + " kind=" + expression.eClass().getName() + " expression=\"" + text.replace("\"", "\\\"") + "\"";
        }

        private void recordReceiverTransition(DynamicFeatureAccess access, Environments environments,
            boolean bindingReady, boolean bindingConfirmed, boolean typesReady, boolean typesMatch,
            boolean receiverCached, boolean argumentContext, boolean candidate, long receiverNanos)
        {
            receiverTransitions++;
            if (bindingReady)
                receiverTransitionsWithBinding++;
            if (typesReady)
                receiverTransitionsWithReadyTypes++;
            if (bindingConfirmed && typesMatch)
                receiverTransitionsMatching++;
            if (candidate)
            {
                receiverSkipCandidates++;
                if (!receiverCached)
                {
                    receiverColdSkipCandidates++;
                    receiverColdSkipCandidateNanos += receiverNanos;
                }
            }
            Resource accessResource = access.eResource();
            Global.tempLog("bsl-for-each-receiver-readiness", "event=transition run=" + run
                + " loop=[" + tracedForEachCollection + "] accessModule="
                + (accessResource == null ? null : accessResource.getURI())
                + " access=[" + compositionTraceExpression(access) + "] environments=" + environments
                + " bindingReady=" + bindingReady + " bindingConfirmed=" + bindingConfirmed
                + " typesReady=" + typesReady + " typesMatch=" + typesMatch + " receiverCached=" + receiverCached
                + " argumentContext=" + argumentContext + " skipCandidate=" + candidate
                + " receiverUs=" + receiverNanos / 1_000);
        }

        SharedExpressionTypes.ValidationAnswers sharedAnswers(EObject object, InteractiveTypes active)
        {
            if (active != null && active.frame != active.rootFrame)
            {
                argumentCacheBypasses++;
                return null;
            }
            XtextResource xtext = (XtextResource)resource.get();
            if (xtext == null || object.eResource() != xtext || parse.get() != xtext.getParseResult()
                || !InteractiveTypes.ready(object) || Thread.currentThread().isInterrupted())
                return null;
            return EXPRESSION_TYPES.getOrCreate(SharedExpressionTypes.class, xtext,
                () -> new SharedExpressionTypes(xtext.getURI())).validationAnswers(this);
        }

        static Work startWork(WorkPhase phase, EObject subject, EObject context, Environments environments, int variant)
        {
            ValidationTypeRepeats repeats = CURRENT.get();
            if (repeats == null || repeats.check == null)
                return null;
            InteractiveTypes active = INTERACTIVE_TYPES.get();
            int mode = active == null ? 0 : (active.sharedExpressionTypes ? 1 : 2)
                + (active.withReturnComposition ? 4 : 0) + (active.computingCallingModules ? 8 : 0)
                + (active.nativeRead != 0 ? 16 : 0);
            int frame = active == null || active.frame == active.rootFrame ? 0
                : repeats.frames.computeIfAbsent(active.frame, ignored -> ++repeats.frameCount);
            var key = new WorkKey(phase, new ObjectIdentity<>(subject),
                context != null ? new ObjectIdentity<>(context) : null, environments, variant, mode);
            long parentChildrenNanos = repeats.workChildrenNanos;
            repeats.workChildrenNanos = 0;
            return new Work(repeats, key, frame, repeats.check, parentChildrenNanos, System.nanoTime());
        }

        static <T> T measureCompositionWork(WorkPhase phase, Expression source, Environments environments, int depth,
            java.util.function.Supplier<T> action)
        {
            ValidationTypeRepeats repeats = CURRENT.get();
            if (repeats == null || !ComfortCheckIds.BSL_UNKNOWN_DYNAMIC_PROPERTY.equals(repeats.check))
                return action.get();
            Work work = startWork(phase, source, null, environments, depth);
            try
            {
                return action.get();
            }
            finally
            {
                work.finish();
            }
        }

        void computed(Expression expression, Environments environments, Object bindings, boolean refined)
        {
            computed(expression, environments, bindings, refined, -1);
        }

        void computed(Expression expression, Environments environments, Object bindings, boolean refined,
            long legacySelfNanos)
        {
            if (check == null)
                return;
            int frame = bindings != null ? frames.computeIfAbsent(bindings, key -> ++frameCount) : 0;
            Key key = new Key(new ObjectIdentity<>(expression), environments, frame, refined);
            Counts counts = observations.computeIfAbsent(key, ignored -> new Counts(check));
            if (legacySelfNanos >= 0)
                legacyTiming.add(legacySelfNanos, counts.calculations != 0, !counts.firstCheck.equals(check));
            counts.computed(check);
        }

        static void finish(Module module, boolean complete)
        {
            ValidationTypeRepeats repeats = CURRENT.get();
            if (repeats == null || repeats.resource.get() != module.eResource())
                return;
            if (repeats.previous == null)
                CURRENT.remove();
            else
                CURRENT.set(repeats.previous);
            XtextResource resource = (XtextResource)module.eResource();
            var snapshot = EXPRESSION_TYPES.ready(SharedExpressionTypes.class, resource, SharedExpressionTypes.class);
            if (snapshot != null)
                snapshot.clearValidationAnswers(repeats);
            repeats.log(resource, complete);
        }

        private void log(XtextResource resource, boolean complete)
        {
            Totals nativeTotals = new Totals();
            Totals refinedTotals = new Totals();
            observations.forEach((key, counts) -> (key.refined() ? refinedTotals : nativeTotals).add(counts));
            String scope = "module=" + resource.getURI() + " run=" + run;
            Global.tempLog(TOPIC, scope + " complete=" + complete + " sameParse=" + (parse.get() == resource.getParseResult())
                + " checks=" + checks + nativeTotals.summary("native") + refinedTotals.summary("refined")
                + " refinedCacheHits=" + refinedCacheHits + " refinedWithProvidedTypes=" + refinedWithProvidedTypes
                + " nativeCacheHits=" + nativeCacheHits + " nativeCrossCheckCacheHits=" + nativeCrossCheckCacheHits
                + " nativeCacheMisses=" + nativeCacheMisses + " propertySharedCacheEnabled=false propertySharedCacheHits=0"
                + " argumentCacheBypasses=" + argumentCacheBypasses
                + " functionTypeCacheHits=" + functionTypeCacheHits + " functionTypeCacheMisses=" + functionTypeCacheMisses
                + " functionArgumentCacheHits=" + functionArgumentCacheHits
                + " functionArgumentCacheMisses=" + functionArgumentCacheMisses);
            Global.tempLog(TOPIC + "-checks", scope + " complete=" + complete
                + " checksUs=" + checkNanos.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .map(entry -> entry.getKey() + "=" + entry.getValue() / 1_000L).toList());
            for (var entry : workTotals.entrySet())
            {
                WorkCheck key = entry.getKey();
                WorkTotals totals = entry.getValue();
                Global.tempLog("bsl-validation-work-repeats", scope + " complete=" + complete
                    + " sameParse=" + (parse.get() == resource.getParseResult())
                    + " check=" + key.check() + " phase=" + key.phase() + " calls=" + totals.calls
                    + " selfUs=" + totals.selfNanos / 1_000
                    + " sameFrameAfterAnotherCheck=" + totals.sameFrameAfterAnotherCheck
                    + " sameFrameAfterAnotherCheckUs=" + totals.sameFrameNanos / 1_000
                    + " otherFrameAfterAnotherCheck=" + totals.otherFrameAfterAnotherCheck
                    + " otherFrameAfterAnotherCheckUs=" + totals.otherFrameNanos / 1_000);
            }
            boolean sameParse = parse.get() == resource.getParseResult();
            if (tracedForEach)
                Global.tempLog("bsl-for-each-receiver-readiness", "event=summary " + scope
                    + " complete=" + complete + " sameParse=" + sameParse + " transitions=" + receiverTransitions
                    + " withBinding=" + receiverTransitionsWithBinding + " withReadyTypes=" + receiverTransitionsWithReadyTypes
                    + " matching=" + receiverTransitionsMatching + " skipCandidates=" + receiverSkipCandidates
                    + " coldSkipCandidates=" + receiverColdSkipCandidates
                    + " coldSkipCandidateUs=" + receiverColdSkipCandidateNanos / 1_000);
            if (legacyCheckTypesCalls != 0)
                logLegacyTypes(scope, complete, sameParse);
            if (forEachWithoutNested.lookupCalls != 0)
            {
                forEachWithoutNested.log(scope, complete, sameParse);
                forEachTypeCache.log(scope, complete, sameParse);
            }
        }

        private void logLegacyTypes(String scope, boolean complete, boolean sameParse)
        {
            String topic = "bsl-value-type-legacy";
            Global.tempLog(topic, scope + " complete=" + complete + " sameParse=" + sameParse
                + " checkTypesUs=" + legacyCheckTypesNanos / 1_000 + " checkTypesCalls=" + legacyCheckTypesCalls
                + " typeLookupUs=" + (legacyTypeCache.lookupNanos + legacyWithoutNested.lookupNanos) / 1_000
                + " typeLookupCalls=" + (legacyTypeCache.lookupCalls + legacyWithoutNested.lookupCalls)
                + " nativeSelfUs=" + legacyNativeNanos / 1_000 + " nativeCalls=" + legacyNativeCalls
                + " newlyComputedExpressionSelfUs="
                + (legacyTiming.selfNanos - legacyTiming.sameCheckRepeatNanos - legacyTiming.crossCheckRepeatNanos) / 1_000
                + " unclassifiedNativeSelfUs=" + (legacyNativeNanos - legacyTiming.selfNanos) / 1_000
                + " repeatSelfUs=" + (legacyTiming.sameCheckRepeatNanos + legacyTiming.crossCheckRepeatNanos) / 1_000
                + " sameCheckRepeatSelfUs=" + legacyTiming.sameCheckRepeatNanos / 1_000
                + " sameCheckRepeats=" + legacyTiming.sameCheckRepeats
                + " crossCheckRepeatSelfUs=" + legacyTiming.crossCheckRepeatNanos / 1_000
                + " crossCheckRepeats=" + legacyTiming.crossCheckRepeats);

            legacyTypeCache.log(scope, complete, sameParse);
            directTypeCache.log(scope, complete, sameParse);
            legacyWithoutNested.log(scope, complete, sameParse);
            directWithoutNested.log(scope, complete, sameParse);
        }

    }

    /**
     * Колонка таблицы или дерева значений без {@code ОписаниеТипов} остаётся в модели
     * с пустым списком типов: «Произвольный» туда не записывается. При чтении колонки
     * после ветвления пустой список ничего не добавляет к конкретному типу другой ветки,
     * и составной тип схлопывается до простого (#1156).
     */
    private static List<TypeItem> arbitraryUntypedValueTableColumn(List<TypeItem> types, EObject object)
    {
        if (!hasEmptyValueRowColumn(object))
            return types;
        if (types != null)
            for (TypeItem item : types)
                if ("Arbitrary".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                    return types;
        TypeItem arbitrary = arbitraryType(object);
        if (arbitrary == null)
            return types;
        List<TypeItem> result = types == null ? new ArrayList<>() : new ArrayList<>(types);
        result.add(arbitrary);
        return result;
    }

    static Object preferDocumentedReturnFields(Object result, DynamicFeatureAccess access)
    {
        return result instanceof List<?> entries ? DocumentedReturnFields.replaceEntries(entries, access) : result;
    }

    /** Единственное вычисленное Произвольный уступает типам того же поля в описании результата. */
    private static final class DocumentedReturnFields
    {
        private boolean replaced;
        private boolean allConcrete = true;

        static List<?> replaceEntries(List<?> entries, DynamicFeatureAccess access)
        {
            List<Object> updated = null;
            for (int i = 0; i < entries.size(); i++)
            {
                if (!(entries.get(i) instanceof FeatureEntry entry)
                    || !(entry.getFeature() instanceof Property property))
                    continue;
                Property effective = effectiveProperty(property, access);
                if (effective != property)
                {
                    if (updated == null)
                        updated = new ArrayList<>(entries);
                    FeatureEntry replacement = BslFactory.eINSTANCE.createFeatureEntry();
                    replacement.setEnvironments(entry.getEnvironments());
                    replacement.setFeature(effective);
                    updated.set(i, replacement);
                }
            }
            return updated == null ? entries : updated;
        }

        static List<TypeItem> applyTypes(List<TypeItem> types, List<FeatureEntry> entries, DynamicFeatureAccess access)
        {
            if (types == null || types.stream().noneMatch(BslDocCommentComputedTypes::arbitraryReturnType))
                return types;
            DocumentedReturnFields fields = new DocumentedReturnFields();
            List<TypeItem> values = new ArrayList<>();
            for (FeatureEntry entry : entries)
            {
                if (!(entry.getFeature() instanceof Property property))
                {
                    fields.allConcrete = false;
                    continue;
                }
                Property effective = effectiveProperty(property, access);
                fields.record(property, effective, effective.getTypes());
                values.addAll(effective.getTypes());
            }
            return fields.applyTo(types, values);
        }

        void record(Property property, Property effective, List<TypeItem> values)
        {
            replaced |= effective != property;
            allConcrete &= !values.isEmpty() && values.stream().noneMatch(BslDocCommentComputedTypes::arbitraryReturnType);
        }

        List<TypeItem> applyTo(List<TypeItem> types, List<TypeItem> memberTypes)
        {
            if (!replaced)
                return types;
            List<TypeItem> result = new ArrayList<>(types);
            addMissing(result, memberTypes);
            if (allConcrete)
                result.removeIf(BslDocCommentComputedTypes::arbitraryReturnType);
            return result;
        }

        static Property effectiveProperty(Property property, EObject context)
        {
            Property declared = declaredProperty(property, context);
            return declared == null ? property : declared;
        }

        private static Property declaredProperty(Property property, EObject context)
        {
            if (!(property instanceof DerivedProperty derived) || property.eIsProxy()
                || !(derived.getSource() instanceof BslDerivedPropertySource source)
                || source.getModuleUri() == null || source.getMethodName() == null || property.getName() == null
                || !(BslDocCommentComputedTypes.pureArbitraryReturn(property.getTypes())
                    || property.getTypes().isEmpty() && valueRowColumn(property)))
                return null;

            boolean trace = "Менеджер".equalsIgnoreCase(property.getName()) //$NON-NLS-1$
                && source.getModuleUri().contains("ВыгрузкаЗагрузкаДанныхXML");
            if (trace)
                Global.tempLog("bsl-doc-return-arbitrary", "field source=" + source.getModuleUri()
                    + " method=" + source.getMethodName() + " offset=" + source.getLocalOffset());
            Module module = moduleFromSourceUri(URI.createURI(source.getModuleUri()), context);
            if (module == null || !(methodNamed(module, source.getMethodName())
                instanceof com._1c.g5.v8.dt.bsl.model.Function function)
                || EcoreUtil2.getContainerOfType(context, Method.class) == function)
                return null;
            List<?> returns = BslDocCommentComputedTypes.readyNormalReturnTypes(function);
            if (returns == null || returns.size() < 2)
                returns = BslDocCommentComputedTypes.cachedTypesFor(function);
            if (trace)
                Global.tempLog("bsl-doc-return-arbitrary", "field return variants=" + (returns == null ? 0 : returns.size()));
            if (returns == null || returns.size() < 2)
                return null;

            BslDocumentationComment comment = parseMethodComment(function, module);
            if (comment == null || comment.getReturnSection() == null || commentField(property, source, comment) != null)
                return null;
            Map<List<String>, Set<Property>> paths = new HashMap<>();
            collectFields(returns, property.getName(), List.of(), paths,
                java.util.Collections.newSetFromMap(new IdentityHashMap<>()));
            List<Set<Property>> matchedPaths = paths.values().stream()
                .filter(fields -> fields.stream().anyMatch(candidate -> sameOrigin(candidate, source, true)))
                .toList();
            Set<Property> alternatives = matchedPaths.size() == 1 ? matchedPaths.get(0) : Set.of();
            Property declared = null;
            boolean mixed = false;
            for (Property candidate : alternatives)
            {
                List<TypeItem> values = candidate.getTypes();
                boolean documented = sameOrigin(candidate, source, false)
                    && ((DerivedProperty)candidate).getSource() instanceof BslDerivedPropertySource origin
                    && comment.getReturnSection().getReturnTypes().stream().anyMatch(section ->
                        findCommentField(section, candidate.getName(), origin.getLocalOffset(),
                            comment.getLineGlobalOffsets()) != null);
                if (documented && !values.isEmpty())
                {
                    if (declared != null && !declared.getTypes().equals(values))
                        mixed = true;
                    declared = candidate;
                }
                else if (!values.isEmpty() && !BslDocCommentComputedTypes.pureArbitraryReturn(values))
                    mixed = true;
            }
            if (trace)
                Global.tempLog("bsl-doc-return-arbitrary", "field=" + property.getName() + " method="
                    + EcoreUtil.getURI(function) + " calculatedOffset=" + source.getLocalOffset()
                    + " alternatives=" + alternatives.stream().map(field -> field.getTypes().stream()
                        .map(McoreUtil::getTypeName).toList()).toList()
                    + " matchedPaths=" + matchedPaths.size() + " mixed=" + mixed
                    + " documented=" + (declared == null ? List.of() : declared.getTypes().stream()
                        .map(McoreUtil::getTypeName).toList()));
            return mixed ? null : declared;
        }

        private static boolean sameOrigin(Property candidate, BslDerivedPropertySource source, boolean sameOffset)
        {
            return candidate instanceof DerivedProperty field
                && field.getSource() instanceof BslDerivedPropertySource origin
                && source.getModuleUri().equals(origin.getModuleUri())
                && source.getMethodName().equalsIgnoreCase(origin.getMethodName())
                && (!sameOffset || source.getLocalOffset() == origin.getLocalOffset());
        }

        private static void collectFields(List<?> types, String name, List<String> path,
            Map<List<String>, Set<Property>> fields, Set<Type> active)
        {
            for (Object item : types)
            {
                if (!(item instanceof Type type) || type.eIsProxy() || type.getContextDef() == null
                    || !active.add(type))
                    continue;
                try
                {
                    Type owner = BslDocCommentComputedTypes.fillPropertyOwner(List.of(type), false);
                    if (owner == null)
                        continue;
                    String typeName = McoreUtil.getTypeName(type);
                    for (Property field : owner.getContextDef().allProperties())
                    {
                        if (!(field instanceof DerivedProperty) || field.getName() == null)
                            continue;
                        List<String> fieldPath = new ArrayList<>(path);
                        fieldPath.add(typeName);
                        fieldPath.add(field.getName().toLowerCase(Locale.ROOT));
                        if (name.equalsIgnoreCase(field.getName()))
                            fields.computeIfAbsent(fieldPath, key ->
                                java.util.Collections.newSetFromMap(new IdentityHashMap<>())).add(field);
                        collectFields(field.getTypes(), name, fieldPath, fields, active);
                    }
                }
                finally
                {
                    active.remove(type);
                }
            }
        }
    }

    private static boolean hasEmptyValueRowColumn(EObject object)
    {
        if (object instanceof DerivedProperty direct)
            return !direct.eIsProxy() && direct.getTypes().isEmpty() && valueRowColumn(direct);
        if (!(object instanceof DynamicFeatureAccess access))
            return false;
        for (FeatureEntry entry : access.getFeatureEntries())
            if (entry.getFeature() instanceof DerivedProperty property && !property.eIsProxy()
                && property.getTypes().isEmpty() && valueRowColumn(property))
                return true;
        return false;
    }

    /**
     * Подсказка и строка «Родитель» читают уже записанные типы выражения. Пустая колонка
     * в этот список не входит. Если среди свойств строки есть колонка без типов — это
     * «Произвольный»; если тип уже дописан в свойство, берём его, а не устаревший список выражения.
     */
    static List<TypeItem> withUntypedValueColumn(List<TypeItem> types, Expression expression)
    {
        if (!(expression instanceof FeatureAccess access))
            return types == null ? List.of() : types;
        List<FeatureEntry> entries = resolvedEntries(access);
        List<TypeItem> merged = types == null ? new ArrayList<>() : new ArrayList<>(types);
        boolean row = false;
        boolean emptyRow = false;
        for (FeatureEntry entry : entries)
        {
            if (!(entry.getFeature() instanceof DerivedProperty property) || property.eIsProxy()
                || !valueRowColumn(property))
                continue;
            row = true;
            if (property.getTypes().isEmpty())
                emptyRow = true;
            else
                addMissing(merged, property.getTypes());
        }
        if (emptyRow)
        {
            TypeItem arbitrary = arbitraryType(expression);
            if (arbitrary != null)
                addMissing(merged, List.of(arbitrary));
        }
        List<TypeItem> result = row ? merged : types == null ? List.of() : types;
        return expression instanceof DynamicFeatureAccess dynamic
            ? DocumentedReturnFields.applyTypes(result, entries, dynamic) : result;
    }

    private static List<FeatureEntry> resolvedEntries(FeatureAccess access)
    {
        if (access instanceof StaticFeatureAccess stat)
            return stat.getFeatureEntries();
        if (!(access instanceof DynamicFeatureAccess dynamic))
            return List.of();
        if (!dynamic.getFeatureEntries().isEmpty())
            return dynamic.getFeatureEntries();
        if (!(dynamic.eResource() instanceof XtextResource resource) || resource.getResourceServiceProvider() == null)
            return List.of();
        DynamicFeatureAccessComputer computer = resource.getResourceServiceProvider()
            .get(DynamicFeatureAccessComputer.class);
        if (computer == null)
            return List.of();
        List<FeatureEntry> resolved = DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(dynamic, computer, true);
        return resolved == null ? List.of() : resolved;
    }

    /** Платформенный тип «Произвольный» той же версии, что и ресурс. */
    private static TypeItem arbitraryType(EObject object)
    {
        return platformType(object, "Arbitrary"); //$NON-NLS-1$
    }

    static TypeItem platformType(EObject object, String typeName)
    {
        if (!(object.eResource() instanceof XtextResource resource))
            return null;
        IRuntimeVersionSupport versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
        Version version = versions == null ? Version.LATEST
            : versions.getRuntimeVersionOrDefault(object, Version.LATEST);
        IEObjectProvider platform = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
        return platform != null && platform.getProxy(typeName) instanceof TypeItem item ? item : null;
    }

    /**
     * Сужение типа переменной или выражения с точкой условием {@code Если ТипЗнч(А.Б) = Тип("Х") Тогда} (#1000)
     * и таким же условием тернарного оператора {@code ?(ТипЗнч(А.Б) = Тип("Х"), А.Б.Член(), …)}.
     * EDT сужает так только переменную ({@code CreatorTreeState.createTypesByPredicates}: тип из
     * {@code typeScope} по имени, разделённому точками); для {@code А.Б} внутри ветки берём тот же тип вместо
     * вычисленных. Присваивание пути, его начала или корневой переменной в ветке до обращения сужение отменяет.
     * Сужение следует из условия BSL и действует при любом значении настройки «Дополнять документирующий тип функции».
     * <p>Несколько проверок одного пути через «Или» дают объединение этих типов (#1157). Проверка другого пути
     * в той же скобке на всю ветку не переносится. «И» оставляет только типы, общие для обеих частей;
     * {@code <>} исключает тип. В самом условии это уже действует на правый операнд: после
     * {@code ТипЗнч(Х) <> Тип("…") И Х.Реквизит} у {@code Х} исключённого типа нет, а в правом операнде «Или»
     * равенства левого операнда ложны.
     * <p>Самой переменной ({@code ТипЗнч(Х)}) тип сужает и EDT, но готовое состояние, которое читает подсказка
     * при наведении, приходит из LIGHT ({@code TypeSystemUtil.getVariableTypesAtOffset} предпочитает LIGHT) —
     * без состояния сужения, объединением с типом присваивания. Поэтому внутри ветки оставляем проверенный тип
     * и для обращения к переменной.
     * <p>Тернарный оператор в модели — {@link Invocation} с именем метода {@code "?"} и тремя параметрами:
     * условие, ветка «Тогда», ветка «Иначе». Сужается ветка «Тогда», в том числе когда сравнение
     * типов сохранено в локальную переменную непосредственно перед условием.
     */
    private static final class TypeOfBranchNarrowing
    {
        private enum GuardKind
        {
            BRANCH, ASSERTED, REJECTED
        }

        private record Guard(GuardKind kind, Expression predicate, EObject owner)
        {
        }

        static List<TypeItem> narrow(List<TypeItem> types, Expression access)
        {
            if (types == null || access == null)
                return types;
            try
            {
                List<Guard> guards = new ArrayList<>();
                EObject child = access;
                for (EObject container = access.eContainer(); container != null; container = container.eContainer())
                {
                    if (container instanceof com._1c.g5.v8.dt.bsl.model.Conditional branch
                        && branch.getPredicate() != child)
                        guards.add(new Guard(GuardKind.BRANCH, branch.getPredicate(), branch));
                    else if (container instanceof Invocation ternary && isTernary(ternary)
                        && ternary.getParams().get(1) == child)
                        guards.add(new Guard(GuardKind.BRANCH, ternary.getParams().get(0), ternary));
                    else if (container instanceof BinaryExpression binary && binary.getRight() == child)
                    {
                        if (binary.getOperation() == BinaryOperation.AND)
                            guards.add(new Guard(GuardKind.ASSERTED, binary.getLeft(), null));
                        else if (binary.getOperation() == BinaryOperation.OR)
                            guards.add(new Guard(GuardKind.REJECTED, binary.getLeft(), null));
                    }
                    child = container;
                }
                List<TypeItem> result = types;
                for (int index = guards.size() - 1; index >= 0; index--)
                    result = apply(result, access, guards.get(index));
                return result.isEmpty() ? types : result;
            }
            catch (RuntimeException | LinkageError failure)
            {
            }
            return types;
        }

        private static List<TypeItem> apply(List<TypeItem> types, Expression access, Guard guard)
        {
            if (guard.kind == GuardKind.BRANCH && guard.predicate instanceof StaticFeatureAccess flag
                && access instanceof StaticFeatureAccess receiver)
                return applySavedComparison(types, receiver, flag, guard.owner);
            Set<String> positive = guard.kind == GuardKind.REJECTED ? null : positive(guard.predicate, access);
            Set<String> excluded = guard.kind == GuardKind.REJECTED ? rejected(guard.predicate, access)
                : excluded(guard.predicate, access);
            if (positive == null && excluded.isEmpty())
                return types;
            if (guard.kind == GuardKind.BRANCH && guard.owner instanceof Conditional branch && reassigned(branch, access))
                return types;
            List<TypeItem> result = types;
            if (positive != null)
            {
                List<TypeItem> resolved = new ArrayList<>();
                for (String name : positive)
                {
                    TypeItem type = typeByName(access, name);
                    if (type != null && resolved.stream().noneMatch(item -> sameType(item, type)))
                        resolved.add(type);
                }
                if (!resolved.isEmpty())
                    result = resolved;
            }
            if (!excluded.isEmpty())
            {
                List<TypeItem> filtered = new ArrayList<>();
                for (TypeItem item : result)
                    if (!matchesAny(item, excluded, access))
                        filtered.add(item);
                if (!filtered.isEmpty())
                    result = filtered;
            }
            return result;
        }

        private static List<TypeItem> applySavedComparison(List<TypeItem> types, StaticFeatureAccess access,
            StaticFeatureAccess flag, EObject owner)
        {
            Variable receiver = boundVariable(access);
            Variable condition = boundVariable(flag);
            Method method = EcoreUtil2.getContainerOfType(access, Method.class);
            if (receiver == null || condition == null || receiver == condition || method == null
                || EcoreUtil2.getContainerOfType(receiver, Method.class) != method
                || EcoreUtil2.getContainerOfType(condition, Method.class) != method)
                return types;

            Statement statement;
            if (owner instanceof Conditional part && part.eContainer() instanceof IfStatement enclosing
                && enclosing.getIfPart() == part)
                statement = enclosing;
            else if (owner instanceof Invocation ternary && ternary.eContainer() instanceof SimpleStatement assignment
                && assignment.getRight() == ternary && assignment.getLeft() instanceof StaticFeatureAccess)
                statement = assignment;
            else
                return types;

            List<Statement> statements = BslDocCommentComputedTypes.statementsContaining(statement);
            int position = statements.indexOf(statement);
            if (position <= 0 || !(statements.get(position - 1) instanceof SimpleStatement saved)
                || !(saved.getLeft() instanceof StaticFeatureAccess left) || boundVariable(left) != condition
                || !(saved.getRight() instanceof BinaryExpression comparison)
                || comparison.getOperation() != BinaryOperation.EQ && comparison.getOperation() != BinaryOperation.NE)
                return types;
            String name = matchedTypeName(comparison, access);
            if (name == null)
                return types;
            Expression tested = typeLiteral(comparison.getRight()) != null
                ? typeOfArgument(comparison.getLeft()) : typeOfArgument(comparison.getRight());
            if (!(tested instanceof StaticFeatureAccess checked) || boundVariable(checked) != receiver)
                return types;

            INode read = NodeModelUtils.findActualNodeFor(access);
            EObject write = read == null ? null : writeBefore(owner, receiver, read.getOffset());
            TypeItem type = read == null || write != null ? null : typeByName(access, name);
            if (type == null)
                return types;
            if (comparison.getOperation() == BinaryOperation.EQ)
            {
                List<TypeItem> matching = types.stream().filter(item -> sameType(item, type)).toList();
                return matching.isEmpty() ? List.of(type) : matching;
            }
            List<TypeItem> remaining = types.stream().filter(item -> !sameType(item, type)).toList();
            return remaining.isEmpty() ? types : remaining;
        }

        private static Variable boundVariable(StaticFeatureAccess access)
        {
            Variable variable = sourceVariable(access);
            return variable != null && access.getFeatureEntries().stream().allMatch(entry -> entry.getFeature() == variable)
                ? variable : null;
        }

        private static EObject writeBefore(EObject owner, Variable variable, int offset)
        {
            var contents = owner.eAllContents();
            while (contents.hasNext())
            {
                EObject element = contents.next();
                if (!(element instanceof Statement || element instanceof Invocation))
                    continue;
                INode node = NodeModelUtils.findActualNodeFor(element);
                if (node == null)
                    return element;
                if (node.getOffset() >= offset)
                {
                    contents.prune();
                    continue;
                }
                if (element instanceof SimpleStatement assignment && assignment.getRight() != null
                    && node.getEndOffset() <= offset
                    && assignment.getLeft() instanceof StaticFeatureAccess left && refersTo(left, variable))
                    return element;
                if (element instanceof ForEachStatement loop && refersTo(loop.getVariableAccess(), variable)
                    || element instanceof ForToStatement counted && refersTo(counted.getVariableAccess(), variable))
                    return element;
                if (element instanceof Invocation invocation && node.getEndOffset() <= offset)
                    for (int i = 0; i < invocation.getParams().size(); i++)
                        if (invocation.getParams().get(i) instanceof StaticFeatureAccess argument
                            && refersTo(argument, variable) && !BslUndefinedOrigin.isKnownInputArgument(invocation, i))
                            return invocation;
            }
            return null;
        }

        private static boolean refersTo(StaticFeatureAccess access, Variable variable)
        {
            return access != null && (access.getImplicitVariable() == variable
                || access.getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() == variable));
        }

        /** Типы, которые точно есть у пути, когда выражение истинно. {@code null} — проверка путь не сужает. */
        private static Set<String> positive(Expression expression, Expression access)
        {
            if (!(expression instanceof BinaryExpression binary))
                return null;
            if (binary.getOperation() == BinaryOperation.AND)
            {
                Set<String> left = positive(binary.getLeft(), access);
                Set<String> right = positive(binary.getRight(), access);
                if (left == null)
                    return right;
                if (right == null)
                    return left;
                Set<String> both = new LinkedHashSet<>(left);
                both.retainAll(right);
                return both;
            }
            if (binary.getOperation() == BinaryOperation.OR)
            {
                Set<String> left = positive(binary.getLeft(), access);
                Set<String> right = positive(binary.getRight(), access);
                if (left == null || right == null)
                    return null;
                Set<String> both = new LinkedHashSet<>(left);
                both.addAll(right);
                return both;
            }
            if (binary.getOperation() != BinaryOperation.EQ)
                return null;
            String name = matchedTypeName(binary, access);
            return name == null ? null : Set.of(name);
        }

        /** Типы, которых точно нет, когда выражение истинно. */
        private static Set<String> excluded(Expression expression, Expression access)
        {
            if (!(expression instanceof BinaryExpression binary))
                return Set.of();
            if (binary.getOperation() == BinaryOperation.AND)
            {
                Set<String> both = new LinkedHashSet<>(excluded(binary.getLeft(), access));
                both.addAll(excluded(binary.getRight(), access));
                return both;
            }
            if (binary.getOperation() == BinaryOperation.OR)
            {
                Set<String> both = new LinkedHashSet<>(excluded(binary.getLeft(), access));
                both.retainAll(excluded(binary.getRight(), access));
                return both;
            }
            if (binary.getOperation() != BinaryOperation.NE)
                return Set.of();
            String name = matchedTypeName(binary, access);
            return name == null ? Set.of() : Set.of(name);
        }

        /** Равенство {@code ТипЗнч(путь) = Тип("…")} ложно в правом операнде «Или». «И» целиком ложным не бывает. */
        private static Set<String> rejected(Expression expression, Expression access)
        {
            if (!(expression instanceof BinaryExpression binary))
                return Set.of();
            if (binary.getOperation() == BinaryOperation.OR)
            {
                Set<String> both = new LinkedHashSet<>(rejected(binary.getLeft(), access));
                both.addAll(rejected(binary.getRight(), access));
                return both;
            }
            if (binary.getOperation() != BinaryOperation.EQ)
                return Set.of();
            String name = matchedTypeName(binary, access);
            return name == null ? Set.of() : Set.of(name);
        }

        private static String matchedTypeName(BinaryExpression comparison, Expression access)
        {
            String name = typeLiteral(comparison.getRight());
            if (name != null && sameAccessPath(typeOfArgument(comparison.getLeft()), access))
                return name;
            name = typeLiteral(comparison.getLeft());
            return name != null && sameAccessPath(typeOfArgument(comparison.getRight()), access) ? name : null;
        }

        private static boolean sameType(TypeItem left, TypeItem right)
        {
            if (left == right)
                return true;
            String leftName = McoreUtil.getTypeName(left);
            String rightName = McoreUtil.getTypeName(right);
            return leftName != null && leftName.equalsIgnoreCase(rightName);
        }

        private static boolean matchesAny(TypeItem item, Set<String> names, Expression access)
        {
            String name = McoreUtil.getTypeName(item);
            String russian = McoreUtil.getTypeNameRu(item);
            for (String literal : names)
            {
                if (literal.equalsIgnoreCase(name) || literal.equalsIgnoreCase(russian))
                    return true;
                TypeItem resolved = typeByName(access, literal);
                if (resolved != null && sameType(item, resolved))
                    return true;
            }
            return false;
        }

        /** Тернарный оператор {@code ?(условие, тогда, иначе)} — {@link Invocation} с методом {@code "?"}. */
        private static boolean isTernary(Invocation invocation)
        {
            return invocation.getParams().size() == 3
                && invocation.getMethodAccess() instanceof StaticFeatureAccess method
                && "?".equals(method.getName()); //$NON-NLS-1$
        }

        /** Присваивание в ветке до обращения: самому пути, его началу или корневой переменной. */
        private static boolean reassigned(com._1c.g5.v8.dt.bsl.model.Conditional branch, Expression access)
        {
            ICompositeNode accessNode = NodeModelUtils.findActualNodeFor(access);
            if (accessNode == null)
                return true;
            for (Statement statement : branch.getStatements())
            {
                List<SimpleStatement> assignments = new ArrayList<>();
                if (statement instanceof SimpleStatement simple)
                    assignments.add(simple);
                assignments.addAll(EcoreUtil2.getAllContentsOfType(statement, SimpleStatement.class));
                for (SimpleStatement assignment : assignments)
                {
                    ICompositeNode node = NodeModelUtils.findActualNodeFor(assignment);
                    if (assignment.getRight() == null || node == null || node.getOffset() >= accessNode.getOffset())
                        continue;
                    for (Expression prefix = access; prefix != null;
                        prefix = prefix instanceof DynamicFeatureAccess dynamic ? dynamic.getSource() : null)
                        if (sameAccessPath(assignment.getLeft(), prefix))
                            return true;
                }
            }
            return false;
        }

        private static Expression typeOfArgument(Expression expression)
        {
            return namedCall(expression, "ТипЗнч", "TypeOf") ? ((Invocation)expression).getParams().get(0) : null; //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static String typeLiteral(Expression expression)
        {
            if (!namedCall(expression, "Тип", "Type") //$NON-NLS-1$ //$NON-NLS-2$
                || !(((Invocation)expression).getParams().get(0) instanceof StringLiteral literal)
                || literal.getLines().size() != 1)
                return null;
            String line = literal.getLines().get(0).trim();
            if (line.length() < 2 || !line.startsWith("\"") || !line.endsWith("\"")) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            String name = line.substring(1, line.length() - 1).trim();
            return name.isEmpty() || name.contains("\"") ? null : name; //$NON-NLS-1$
        }

        private static boolean namedCall(Expression expression, String russian, String english)
        {
            return expression instanceof Invocation invocation && invocation.getParams().size() == 1
                && invocation.getMethodAccess() instanceof StaticFeatureAccess method
                && (russian.equalsIgnoreCase(method.getName()) || english.equalsIgnoreCase(method.getName()));
        }

        /** Как EDT: {@code typeScope.getSingleElement(QualifiedName.create(имя.split("\\.")))}. */
        private static TypeItem typeByName(EObject context, String typeName)
        {
            if (!(context.eResource() instanceof XtextResource resource))
                return null;
            IScopeProvider scopes = resource.getResourceServiceProvider().get(IScopeProvider.class);
            IScope scope = scopes == null ? null : scopes.getScope(context, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            var element = scope == null ? null
                : scope.getSingleElement(org.eclipse.xtext.naming.QualifiedName.create(typeName.split("\\."))); //$NON-NLS-1$
            EObject resolved = element == null ? null : EcoreUtil.resolve(element.getEObjectOrProxy(), context);
            return resolved instanceof TypeItem type && !type.eIsProxy() ? type : null;
        }
    }

    /**
     * Проверенный условием тип обращения в точке {@code offset}. Нужен тем, кто читает готовые типы EDT
     * напрямую, минуя {@link InteractiveTypes}: подсказка при наведении получает переменную как
     * {@link Variable} и её тип в режиме без состояния сужения (готовый набор — объединение).
     */
    static List<TypeItem> narrowAtOffset(List<TypeItem> types, XtextResource resource, int offset)
    {
        if (types == null || types.isEmpty() || resource == null || offset < 0)
            return types;
        try
        {
            return narrowFor(types, occurrenceAt(resource, offset));
        }
        catch (RuntimeException | LinkageError failure)
        {
            return types;
        }
    }

    /** Ближайшее выражение в точке: обращение для сужения по условию. */
    private static Expression occurrenceAt(XtextResource resource, int offset)
    {
        var parsed = resource.getParseResult();
        if (parsed == null)
            return null;
        ILeafNode leaf = BslNodeLookup.findLeafNodeAtOffset(parsed.getRootNode(), offset);
        for (INode node = leaf; node != null; node = node.getParent())
            if (node.getSemanticElement() instanceof Expression expression)
                return expression;
        return null;
    }

    /** Метод, в котором читается переменная модуля. */
    private static Method moduleVariableMethodAt(Variable variable, int offset)
    {
        Module module = EcoreUtil2.getContainerOfType(variable, Module.class);
        if (module != null)
            for (Method candidate : module.allMethods())
            {
                ICompositeNode node = NodeModelUtils.findActualNodeFor(candidate);
                if (node != null && offset >= node.getOffset() && offset <= node.getEndOffset())
                    return candidate;
            }
        return null;
    }

    /** Все методы модуля: вложения переменной модуля читаются независимо от директивы. */
    private static List<Method> moduleMethods(Variable variable)
    {
        Module module = EcoreUtil2.getContainerOfType(variable, Module.class);
        if (module == null)
            return List.of();
        List<Method> methods = new ArrayList<>();
        for (Method candidate : module.allMethods())
        {
            BslNodeLookup.checkCanceled();
            methods.add(candidate);
        }
        return methods;
    }

    private static final BslSourceModelCache MODULE_ASSIGNMENTS = new BslSourceModelCache();
    private static final ThreadLocal<Set<EObject>> MODULE_MEMBER_VISITING =
        ThreadLocal.withInitial(() -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

    /** Индекс хранит операторы. Привязка левой части и тип правой проверяются при обращении. */
    private static Map<String, List<SimpleStatement>> indexModuleAssignments(Module module)
    {
        Map<String, List<SimpleStatement>> result = new HashMap<>();
        for (var contents = module.eAllContents(); contents.hasNext();)
        {
            BslNodeLookup.checkCanceled();
            EObject object = contents.next();
            if (object instanceof Expression || object instanceof SimpleStatement)
                contents.prune();
            if (object instanceof SimpleStatement statement && statement.getRight() != null
                && statement.getLeft() instanceof FeatureAccess target && target.getName() != null)
                result.computeIfAbsent(target.getName().toLowerCase(Locale.ROOT), key -> new ArrayList<>())
                    .add(statement);
        }
        return result;
    }

    private static List<TypeItem> moduleVariableAssignmentTypes(List<TypeItem> basis, Variable variable, int offset,
        Environments environments)
    {
        if (!(variable instanceof ExplicitVariable) || EcoreUtil2.getContainerOfType(variable, Method.class) != null)
            return basis;
        return moduleAssignmentTypes(EcoreUtil2.getContainerOfType(variable, Module.class), variable, basis, offset,
            environments, variable.getName());
    }

    /** Общий расчёт типов по присваиваниям реквизиту формы или переменной модуля. */
    static List<TypeItem> moduleAssignmentTypes(Module module, EObject target, List<TypeItem> basis, int offset,
        Environments environments, String... names)
    {
        if (module == null || !(module.eResource() instanceof XtextResource resource))
            return basis;
        boolean formAttribute = target instanceof DerivedProperty;
        EObject identity = formAttribute ? ((DerivedProperty)target).getSource() : target;
        Set<EObject> visiting = MODULE_MEMBER_VISITING.get();
        if (!visiting.add(identity))
            return basis;
        try
        {
            if (basis.stream().anyMatch(BslStructureInsertCommentTypes::hasDefinedType))
                return basis;
            Map<String, List<SimpleStatement>> index = MODULE_ASSIGNMENTS.get(module, resource,
                () -> indexModuleAssignments(module));
            Set<SimpleStatement> candidates = new LinkedHashSet<>();
            for (String name : names)
                if (name != null)
                    candidates.addAll(index.getOrDefault(name.toLowerCase(Locale.ROOT), List.of()));
            List<TypeItem> inferred = new ArrayList<>();
            TypesComputer computer = resource.getResourceServiceProvider().get(TypesComputer.class);
            for (SimpleStatement candidate : candidates)
            {
                BslNodeLookup.checkCanceled();
                Expression left = candidate.getLeft();
                boolean matches = target instanceof DerivedProperty property
                    ? BslFormTypeContextEnrichment.refersToAttribute(left, property)
                    : left instanceof StaticFeatureAccess && sourceVariable(left) == target;
                if (!matches)
                    continue;
                ICompositeNode node = NodeModelUtils.findActualNodeFor(candidate);
                if (node != null && node.getOffset() <= offset && offset < node.getEndOffset())
                    continue;
                Environmental owner = EcoreUtil2.getContainerOfType(candidate, Environmental.class);
                Environments writer = owner != null ? owner.environments() : null;
                // У формы общее состояние реквизита доступно на клиенте и на сервере.
                // Модульная переменная хранит раздельные значения в разных средах.
                if (!formAttribute && writer != null && environments != null)
                {
                    if (!writer.containsAny(environments))
                        continue;
                    writer = writer.intersect(environments);
                }
                List<TypeItem> types = BslDocCommentComputedTypes.assignmentValueTypes(candidate, module, computer,
                    writer != null ? writer : environments);
                for (TypeItem item : types)
                    if (item != null)
                        inferred.add(item);
            }
            if (inferred.stream().noneMatch(BslStructureInsertCommentTypes::hasDefinedType))
                return basis;
            for (TypeItem item : basis)
                if ("Undefined".equals(moduleTypeName(item))) //$NON-NLS-1$
                    inferred.add(item);
            dropRepeatedTypes(inferred);
            return inferred;
        }
        finally
        {
            visiting.remove(identity);
            if (visiting.isEmpty())
                MODULE_MEMBER_VISITING.remove();
        }
    }

    private static boolean hasDefinedType(TypeItem item)
    {
        String name = moduleTypeName(item);
        return name != null && !"Arbitrary".equals(name) && !"Undefined".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static String moduleTypeName(TypeItem item)
    {
        return item == null ? null : McoreUtil.getTypeName(item);
    }

    /** Тот же проверенный тип, когда обращение уже разрешено: строка «Родитель» списка автодополнения. */
    static List<TypeItem> narrowFor(List<TypeItem> types, Expression occurrence)
    {
        return types == null || types.isEmpty() || occurrence == null ? types
            : TypeOfBranchNarrowing.narrow(types, occurrence);
    }

    /** Ищет проверенный тип даже до первого успешного разрешения свойства. */
    static List<TypeItem> narrowPropertyOwners(List<TypeItem> types, StaticFeatureAccess occurrence)
    {
        return TypeOfBranchNarrowing.narrow(types, occurrence);
    }

    /** Позиция обращения, переданная штатному вычислителю; используется и проверками закрытых модулей. */
    public static List<TypeItem> arrayExpressionTypes(List<TypeItem> types, EObject object, Environments environments)
    {
        InteractiveTypes interactive = INTERACTIVE_TYPES.get();
        if (interactive != null && interactive.nativeRead == 0
            && object instanceof Expression expression && interactive.acceptsExpression(expression))
        {
            List<TypeItem> ready = expression == interactive.receiver ? readyMemberReceiver(interactive, environments, "expression")
                : readyExpressionTypes(expression, environments);
            if (ready != null || interactive.receiverOnly)
                return ready == null ? types : ready;
        }
        if (object instanceof DynamicFeatureAccess access
            && !(access.eContainer() instanceof Invocation call && call.getMethodAccess() == access))
        {
            types = DynamicFeatureAccessComputerHook.restoreValueTreeRowsTypes(types, access, environments);
            types = ConditionalPropertyAssignments.enrich(types, access, environments);
        }
        boolean trace = object instanceof StaticFeatureAccess access && traceAddressTypes(access, access.getName());
        if (trace)
        {
            var resource = object.eResource();
            Global.tempLog("bsl-address-type-chain", "input offset=" + InteractiveTypes.position(object)
                + " resourceId=" + System.identityHashCode(resource) + " parseId="
                + (resource instanceof XtextResource xtext ? System.identityHashCode(xtext.getParseResult()) : 0)
                + " linked=" + (resource instanceof BslResource bsl && bsl.isLinkedBatch())
                + " holder=" + (resource instanceof BslResource bsl && bsl.getContextHolder() != null)
                + " interactive=" + (interactive != null && interactive.nativeRead == 0)
                + " receiverOnly=" + (interactive != null && interactive.receiverOnly)
                + " thread=" + Thread.currentThread().getName() + " environments=" + environments
                + " accepts=" + (interactive != null && interactive.acceptsExpression(object))
                + " types=" + (types != null ? types.stream().map(McoreUtil::getTypeName).toList() : null));
        }
        if (object instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess access)
            return metadataFindTypes(types, access, List.of());
        if (object instanceof com._1c.g5.v8.dt.bsl.model.Function function)
            return ColumnRenames.inferReturn(types, function, environments);
        if (object instanceof DynamicFeatureAccess dynamic)
        {
            List<TypeItem> narrowed = TypeOfBranchNarrowing.narrow(types, dynamic);
            return dynamic.eContainer() instanceof Invocation call && call.getMethodAccess() == dynamic
                ? metadataFindTypes(narrowed, dynamic, List.of()) : narrowed;
        }
        if (!(object instanceof StaticFeatureAccess access))
            return types;
        Variable variable = sourceVariable(access);
        ICompositeNode node = NodeModelUtils.findActualNodeFor(access);
        if (variable == null || node == null)
            return types;
        List<TypeItem> computed = arrayVariableTypes(types, variable, node.getOffset(), environments);
        // Разрешение члена и unknownLeftPart EDT запрашивают тип переменной в точке перед «.».
        return access.eContainer() instanceof DynamicFeatureAccess member && member.getSource() == access
            ? narrowFor(computed, access) : computed;
    }

    /**
     * У Найти() типизированной коллекции метаданных тип элемента уточняет MetadataObject из общей
     * сигнатуры. Остальные результаты сигнатуры, включая Undefined, сохраняются.
     */
    private static List<TypeItem> metadataFindTypes(List<TypeItem> types, DynamicFeatureAccess access,
        List<TypeItem> owners)
    {
        String member = access.getName();
        if (!("Find".equalsIgnoreCase(member) || "Найти".equalsIgnoreCase(member)) //$NON-NLS-1$ //$NON-NLS-2$
            || types == null || types.stream().noneMatch(type -> "MetadataObject".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
            return types;
        if (owners.isEmpty() && access.getSource() != null)
        {
            Expression source = access.getSource();
            owners = source.getTypes();
            if (owners.isEmpty() && source instanceof DynamicFeatureAccess collection)
            {
                owners = new ArrayList<>();
                for (FeatureEntry entry : collection.getFeatureEntries())
                    if (entry.getFeature() instanceof Property property && !property.eIsProxy())
                        owners.addAll(property.getTypes());
            }
        }
        List<TypeItem> elements = metadataFindElements(owners, access.eResource());
        if (elements.isEmpty())
            return types;
        List<TypeItem> result = new ArrayList<>(types);
        result.removeIf(type -> "MetadataObject".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
        addMissing(result, elements);
        return result;
    }

    private static List<TypeItem> metadataFindElements(List<TypeItem> owners, Resource resource)
    {
        if (resource == null)
            return List.of();
        List<TypeItem> result = new ArrayList<>();
        for (TypeItem owner : owners)
        {
            if (!(ForeignModuleModel.resolveForHint(owner, resource) instanceof Type collection)
                || !"MetadataObjectCollection".equals(collection.getName()) //$NON-NLS-1$
                || collection.getCollectionElementTypes() == null)
                return List.of();
            List<TypeItem> elements = collection.getCollectionElementTypes().allTypes();
            if (elements.isEmpty() || elements.stream().anyMatch(type ->
            {
                String name = McoreUtil.getTypeName(type);
                return name == null || "MetadataObject".equals(name); //$NON-NLS-1$
            }))
                return List.of();
            addMissing(result, elements);
        }
        return result;
    }

    /** Общий вход для TypesComputer и прямых читателей состояний переменной EDT. */
    public static List<TypeItem> arrayVariableTypes(List<TypeItem> types, Variable variable, int offset,
        Environments environments)
    {
        InteractiveTypes interactive = INTERACTIVE_TYPES.get();
        if (interactive != null && interactive.nativeRead == 0 && interactive.receiverOnly
            && interactive.receiver instanceof StaticFeatureAccess receiver && offset >= interactive.receiverStart
            && offset <= interactive.receiverEnd && sourceVariable(receiver) == variable)
        {
            List<TypeItem> ready = readyMemberReceiver(interactive, environments, "variable");
            if (ready != null)
                return ready;
        }
        if (interactive != null && interactive.nativeRead == 0 && types != null && variable != null && offset >= 0
            && !interactive.receiverOnly && interactive.acceptsVariable(variable, offset))
        {
            List<TypeItem> computed = interactive.variable(variable, offset, environments, types);
            return computed;
        }
        return localVariableTypes(types, variable, offset, environments);
    }

    private static List<TypeItem> localVariableTypes(List<TypeItem> types, Variable variable, int offset,
        Environments environments)
    {
        return localVariableTypes(types, variable, offset, environments, false);
    }

    private static List<TypeItem> localVariableTypes(List<TypeItem> types, Variable variable, int offset,
        Environments environments, boolean withoutNested)
    {
        try
        {
            if (types == null || variable == null || offset < 0)
                return types;
            List<TypeItem> comment = BslDocCommentComputedTypes.iteratorCommentTypes(variable);
            if (!comment.isEmpty())
                return filterTypesByCommentMask(types, comment);
            types = moduleVariableAssignmentTypes(types, variable, offset, environments);
            if (withoutNested)
                return FormItemKinds.infer(types, variable, offset, environments);
            if (types.stream().anyMatch(type -> "Array".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                types = ArrayElementTypes.infer(types, variable, offset, environments);
            types = CollectionValueTypes.infer(types, variable, offset, environments);
            types = FormItemKinds.infer(types, variable, offset, environments);
            return ColumnRenames.infer(types, variable, offset, environments);
        }
        catch (RuntimeException failure)
        {
            throw failure;
        }
    }

    private static List<TypeItem> filterTypesByCommentMask(List<TypeItem> types, List<TypeItem> comment)
    {
        if (types == null || types.isEmpty())
            return comment != null && !comment.isEmpty() ? comment : List.of();
        if (comment == null || comment.isEmpty())
            return types;
        java.util.Set<String> allowed = new java.util.HashSet<>();
        for (TypeItem c : comment)
        {
            if (c == null)
                continue;
            String n = McoreUtil.getTypeName(c);
            String nr = McoreUtil.getTypeNameRu(c);
            if (n != null && !n.isEmpty())
                allowed.add(n.toLowerCase(java.util.Locale.ROOT));
            if (nr != null && !nr.isEmpty())
                allowed.add(nr.toLowerCase(java.util.Locale.ROOT));
        }
        if (allowed.isEmpty())
            return comment;
        List<TypeItem> filtered = new ArrayList<>();
        for (TypeItem t : types)
        {
            if (t == null)
                continue;
            String tn = McoreUtil.getTypeName(t);
            String tnr = McoreUtil.getTypeNameRu(t);
            boolean match = (tn != null && allowed.contains(tn.toLowerCase(java.util.Locale.ROOT)))
                || (tnr != null && allowed.contains(tnr.toLowerCase(java.util.Locale.ROOT)));
            if (match)
                filtered.add(t);
        }
        if (filtered.isEmpty())
            return comment;
        return filtered;
    }

    static List<TypeItem> narrowAssignmentTypes(List<TypeItem> inferred, List<TypeItem> documented)
    {
        return InteractiveTypes.merge(documented, filterTypesByCommentMask(inferred, documented));
    }

    /** Тип значения динамического свойства с учётом условных записей в том же методе. */
    private static final class ConditionalPropertyAssignments
    {
        private record Write(SimpleStatement statement, int end, List<Branch> path) {}

        private static final int MAX_DEPENDENT_ASSIGNMENTS = 2;
        private static final BslSourceModelCache WRITES = new BslSourceModelCache();
        private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

        static List<TypeItem> enrich(List<TypeItem> types, DynamicFeatureAccess access, Environments environments)
        {
            if (!(access.eResource() instanceof XtextResource resource) || access.getName() == null
                || access.eContainer() instanceof SimpleStatement statement && statement.getLeft() == access)
                return types;
            StaticFeatureAccess root = rootAccess(access.getSource());
            Method method = root == null ? null : EcoreUtil2.getContainerOfType(access, Method.class);
            if (method == null || root.getName() == null)
                return types;
            // https://github.com/tormozit/EDT.Comfort/issues/1251 — вложенный расчёт может прийти через другой узел.
            if (ACTIVE.get() != null)
                return types;
            List<Write> writes = WRITES.get(method, resource, () -> index(method)).get(root.getName());
            if (writes == null || sourceVariable(root) == null)
                return types;
            ICompositeNode node = NodeModelUtils.findActualNodeFor(access);
            if (node == null)
                return types;
            Environments readEnvironments = environments != null ? environments : method.environments();
            if (readEnvironments == null)
                readEnvironments = Environments.ALL;
            ACTIVE.set(Boolean.TRUE);
            try
            {
                List<TypeItem> assigned = collect(access, method, node.getOffset(), readEnvironments, writes,
                    resource.getResourceServiceProvider().get(TypesComputer.class));
                if (assigned.isEmpty())
                    return types;
                List<TypeItem> result = types == null ? new ArrayList<>() : new ArrayList<>(types);
                result.addAll(assigned);
                dropRepeatedTypes(result);
                return result;
            }
            finally
            {
                ACTIVE.remove();
            }
        }

        private static List<TypeItem> collect(DynamicFeatureAccess access, Method method, int offset,
            Environments environments, List<Write> writes, TypesComputer computer)
        {
            List<Branch> readPath = branchPath(access, method);
            List<TypeItem> result = new ArrayList<>();
            int evaluatedDependent = 0;
            for (int i = writes.size() - 1; i >= 0; i--)
            {
                BslNodeLookup.checkCanceled();
                Write write = writes.get(i);
                if (write.end() > offset || conflicts(write.path(), readPath))
                    continue;
                SimpleStatement statement = write.statement();
                Expression left = statement.getLeft();
                boolean sameProperty = sameAccessPath(left, access);
                boolean replacesReceiver = false;
                for (Expression prefix = access.getSource(); !sameProperty && prefix != null && !replacesReceiver;
                    prefix = prefix instanceof DynamicFeatureAccess part ? part.getSource() : null)
                    replacesReceiver = sameAccessPath(left, prefix);
                if (!sameProperty && !replacesReceiver)
                    continue;
                Environmental scope = EcoreUtil2.getContainerOfType(statement, Environmental.class);
                Environments available = scope == null ? null : scope.environments();
                if (available != null && !available.containsAny(environments))
                    continue;
                if (write.path().isEmpty() && ColumnRenames.outsideLoopsAndTry(statement, method)
                    && (available == null || available.containsAll(environments)))
                    break;
                if (sameProperty && !write.path().isEmpty())
                {
                    Expression value = statement.getRight();
                    boolean terminal = isTerminalTypeComputation(value);
                    Environments written = available == null ? environments : available.intersect(environments);
                    if (!terminal)
                    {
                        // https://github.com/tormozit/EDT.Comfort/issues/1251 — ограничить расчёт зависимых правых частей.
                        if (evaluatedDependent == MAX_DEPENDENT_ASSIGNMENTS)
                            continue;
                        evaluatedDependent++;
                    }
                    List<TypeItem> assigned = computer.computeTypes(value, written);
                    if (assigned != null)
                        result.addAll(assigned);
                }
            }
            return result;
        }

        private static boolean isTerminalTypeComputation(Expression value)
        {
            // Для литералов и унарных операций TypesComputer выводит тип без вычисления типов вложенных выражений.
            return value instanceof BooleanLiteral || value instanceof DateLiteral || value instanceof NullLiteral
                || value instanceof NumberLiteral || value instanceof StringLiteral || value instanceof UndefinedLiteral
                || value instanceof UnaryExpression;
        }

        private static Map<String, List<Write>> index(Method method)
        {
            Map<String, List<Write>> writes = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            Set<String> conditionalRoots = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (var contents = method.eAllContents(); contents.hasNext();)
            {
                BslNodeLookup.checkCanceled();
                EObject object = contents.next();
                if (object instanceof SimpleStatement || object instanceof Expression)
                    contents.prune();
                if (!(object instanceof SimpleStatement statement) || statement.getRight() == null)
                    continue;
                StaticFeatureAccess root = rootAccess(statement.getLeft());
                ICompositeNode node = NodeModelUtils.findActualNodeFor(statement);
                if (root == null || root.getName() == null || node == null)
                    continue;
                List<Branch> path = branchPath(statement, method);
                writes.computeIfAbsent(root.getName(), ignored -> new ArrayList<>())
                    .add(new Write(statement, node.getEndOffset(), path));
                if (!path.isEmpty() && statement.getLeft() instanceof DynamicFeatureAccess)
                    conditionalRoots.add(root.getName());
            }
            writes.keySet().retainAll(conditionalRoots);
            return writes;
        }

        private static StaticFeatureAccess rootAccess(Expression expression)
        {
            while (expression instanceof DynamicFeatureAccess access)
                expression = access.getSource();
            return expression instanceof StaticFeatureAccess access ? access : null;
        }
    }

    private record Branch(IfStatement statement, Conditional arm) {}

    /** Операторы «Иначе» лежат прямо в IfStatement, у остальных веток есть свой Conditional. */
    private static List<Branch> branchPath(EObject object, Block scope)
    {
        List<Branch> path = new ArrayList<>();
        for (EObject child = object; child != null && child != scope; child = child.eContainer())
            if (child.eContainer() instanceof IfStatement statement)
                path.add(new Branch(statement, child instanceof Conditional arm ? arm : null));
        java.util.Collections.reverse(path);
        return path;
    }

    private static List<Branch> branchPathAt(Method method, int offset)
    {
        return branchPath(semanticObjectAt(method, offset), method);
    }

    private static EObject semanticObjectAt(Method method, int offset)
    {
        ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
        ILeafNode leaf = node == null ? null : BslNodeLookup.leafAt(node, offset);
        return leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
    }

    private static boolean conflicts(List<Branch> mutationPath, List<Branch> readPath)
    {
        for (Branch mutation : mutationPath)
            for (Branch read : readPath)
                if (mutation.statement() == read.statement() && mutation.arm() != read.arm())
                    return true;
        return false;
    }

    /**
     * ИР: СобратьДинамическиеСвойстваОбъекта, ветка таблицы/дерева значений:
     * Колонки.Ссылка.Имя = "Начало" и Колонки[Индекс].Имя = НовоеИмя.
     * Безусловное переименование переносит свойство, а повторное добавление под старым именем создаёт новое.
     */
    static Invocation unknownColumnAliasAddition(Expression table)
    {
        return measureDynamicPropertyPhase(DynamicPropertyPhase.COLUMN_ALIAS_LOOKUP,
            () -> ColumnRenames.unknownAliasAddition(table));
    }

    private static final class ColumnRenames
    {
        private static final BslSourceModelCache PLANS = new BslSourceModelCache();
        private static final BslSourceModelCache BOUND_PLANS = new BslSourceModelCache(true);
        private static final java.util.regex.Pattern IDENTIFIER =
            java.util.regex.Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*"); //$NON-NLS-1$
        private static final ThreadLocal<Set<EObject>> RETURNING = ThreadLocal.withInitial(
            () -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

        /**
         * Тип возврата функции берётся из готового состояния EDT, без переименований внутри неё:
         * применяем те, что видны в точке каждого «Возврат Переменная».
         */
        static List<TypeItem> inferReturn(List<TypeItem> types, com._1c.g5.v8.dt.bsl.model.Function function,
            Environments environments)
        {
            if (types == null || types.stream().noneMatch(ColumnRenames::isTable))
                return types;
            Set<EObject> returning = RETURNING.get();
            if (!returning.add(function))
                return types;
            try
            {
                var exits = PLANS.get(new ReturnIndexKey(function), function.eResource(),
                    () -> EcoreUtil2.getAllContentsOfType(function, com._1c.g5.v8.dt.bsl.model.ReturnStatement.class));
                for (var exit : exits)
                {
                    Variable variable = exit.getExpression() instanceof StaticFeatureAccess access
                        ? sourceVariable(access) : null;
                    if (variable != null)
                    {
                        ICompositeNode node = NodeModelUtils.findActualNodeFor(exit);
                        if (node != null)
                            types = infer(types, variable, node.getOffset(), environments);
                    }
                }
            }
            finally
            {
                returning.remove(function);
                if (returning.isEmpty())
                    RETURNING.remove();
            }
            return types;
        }

        /**
         * Состояние переменной из «Перем = Функция(...)» EDT связывает прямо с финальным состоянием
         * возврата функции (CreatorTreeState.getAllDependStateInv), мимо computeTypes.
         */
        private static List<TypeItem> calleeRenames(List<TypeItem> types, SimpleStatement assignment,
            Environments environments)
        {
            if (assignment == null || !(assignment.getRight() instanceof com._1c.g5.v8.dt.bsl.model.Invocation call)
                || call.getMethodAccess() == null)
                return types;
            List<com._1c.g5.v8.dt.bsl.model.FeatureEntry> features =
                call.getMethodAccess() instanceof StaticFeatureAccess access ? access.getFeatureEntries()
                    : call.getMethodAccess() instanceof DynamicFeatureAccess access ? access.getFeatureEntries()
                    : List.of();
            for (com._1c.g5.v8.dt.bsl.model.FeatureEntry entry : features)
                if (entry.getFeature() instanceof com._1c.g5.v8.dt.bsl.model.Function function)
                    types = inferReturn(types, function, environments);
            return types;
        }

        /**
         * Состояние параметра EDT связывает прямо с состоянием аргумента в точке вызова, мимо
         * computeTypes: применяем переименования, видимые у аргумента в каждом вызове из модуля.
         */
        private static List<TypeItem> callerRenames(List<TypeItem> types, com._1c.g5.v8.dt.bsl.model.FormalParam param,
            Method method, Environments environments)
        {
            int index = method.getFormalParams().indexOf(param);
            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
            if (index < 0 || module == null || module.eResource() == null || method.getName() == null)
                return types;
            Set<EObject> returning = RETURNING.get();
            if (!returning.add(param))
                return types;
            try
            {
                java.util.Map<String, List<com._1c.g5.v8.dt.bsl.model.Invocation>> callsByName = PLANS.get(
                    new CallIndexKey(module), module.eResource(), () -> callIndex(module));
                for (com._1c.g5.v8.dt.bsl.model.Invocation call : callsByName.getOrDefault(method.getName(), List.of()))
                {
                    if (call.getParams().size() <= index
                        || !(call.getParams().get(index) instanceof StaticFeatureAccess value)
                        || !(call.getMethodAccess() instanceof StaticFeatureAccess access)
                        || access.getFeatureEntries().stream().noneMatch(entry -> entry.getFeature() == method))
                        continue;
                    Variable argument = sourceVariable(value);
                    if (argument != null)
                    {
                        ICompositeNode node = NodeModelUtils.findActualNodeFor(call);
                        if (node != null)
                            types = infer(types, argument, node.getOffset(), environments);
                    }
                }
            }
            finally
            {
                returning.remove(param);
                if (returning.isEmpty())
                    RETURNING.remove();
            }
            return types;
        }

        private record CallIndexKey(Module module) {}
        private record ReturnIndexKey(Method method) {}
        private record ColumnChange(EObject source, String name, String oldName, boolean keepOriginal,
            boolean replaceExisting, boolean unloadOnly, boolean groupBy) {}

        /**
         * Вызовы модуля по имени метода, без учёта регистра, в порядке текста. Без индекса каждый
         * параметр перебирал все вызовы модуля: на 1,8 МБ это основная доля проверки модуля.
         */
        private static java.util.Map<String, List<com._1c.g5.v8.dt.bsl.model.Invocation>> callIndex(Module module)
        {
            java.util.Map<String, List<com._1c.g5.v8.dt.bsl.model.Invocation>> index =
                new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (com._1c.g5.v8.dt.bsl.model.Invocation call : EcoreUtil2.getAllContentsOfType(module,
                com._1c.g5.v8.dt.bsl.model.Invocation.class))
                if (call.getMethodAccess() instanceof StaticFeatureAccess access && access.getName() != null)
                    index.computeIfAbsent(access.getName(), key -> new ArrayList<>()).add(call);
            return index;
        }

        static List<TypeItem> infer(List<TypeItem> types, Variable variable, int offset, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_COLUMN_CHANGES,
                () -> inferImpl(types, variable, offset, environments));
        }

        private static List<TypeItem> inferImpl(List<TypeItem> types, Variable variable, int offset,
            Environments environments)
        {
            if (types.stream().noneMatch(ColumnRenames::isTable))
                return types;
            Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
            Module module = EcoreUtil2.getContainerOfType(variable, Module.class);
            if (method == null && module != null)
                for (Method candidate : module.allMethods())
                {
                    ICompositeNode node = NodeModelUtils.findActualNodeFor(candidate);
                    if (node != null && offset >= node.getOffset() && offset <= node.getEndOffset())
                    {
                        method = candidate;
                        break;
                    }
                }
            if (method == null || method.eResource() == null)
                return types;
            Method owner = method;
            StatementPlan plan = statementPlan(owner);
            int from = 0;
            SimpleStatement assignment = null;
            for (SimpleStatement statement : plan.assignments.getOrDefault(variable, List.of()))
            {
                int position = end(statement);
                if (position <= offset && position > from)
                {
                    from = position;
                    assignment = statement;
                }
            }
            types = assignment == null && variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam param
                ? callerRenames(types, param, owner, environments)
                : calleeRenames(types, assignment, environments);
            boolean computedUnload = types.stream().anyMatch(BslInvocationTypeRules::isComputedUnload);
            boolean valueTree = types.stream().anyMatch(ColumnRenames::isValueTree);
            boolean renamed = false;
            boolean grouped = false;
            List<ColumnChange> changes = new ArrayList<>();
            List<ICompositeNode> unavailableTreeAdditions = new ArrayList<>();
            Map<List<Branch>, Set<String>> releasedByBranch = new java.util.HashMap<>();
            List<Branch> readPath = null;
            for (SimpleStatement statement : plan.columnChanges.getOrDefault(variable, List.of()))
            {
                int position = end(statement);
                if (position <= from)
                    continue;
                boolean unavailable = position > offset;
                if (unavailable && !valueTree)
                    continue;
                Environmental environment = EcoreUtil2.getContainerOfType(statement, Environmental.class);
                unavailable |= environment == null || !environment.environments().containsAny(environments);
                List<Branch> path = unavailable ? List.of() : branchPath(statement, owner);
                if (!path.isEmpty() && readPath == null)
                    readPath = branchPathAt(owner, offset);
                unavailable |= !path.isEmpty() && conflicts(path, readPath);
                if (unavailable)
                {
                    Invocation addition = valueTree ? plan.columnAddition(statement) : null;
                    if (addition != null)
                    {
                        ICompositeNode node = NodeModelUtils.findActualNodeFor(addition);
                        if (node != null)
                            unavailableTreeAdditions.add(node);
                    }
                    continue;
                }
                boolean supported = outsideLoopsAndTry(statement, owner);
                boolean skipsBranch = !path.isEmpty() && (readPath.size() < path.size()
                    || !readPath.subList(0, path.size()).equals(path));
                boolean keepOriginal = !supported || skipsBranch;
                Set<String> released = supported ? releasedByBranch.computeIfAbsent(path,
                    key -> new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER)) : null;
                Invocation groupBy = tableGrouping(statement);
                if (groupBy != null)
                {
                    boolean maySkipGrouping = skipsBranch || !supported
                        && !sameGroupingBlocks(statement, semanticObjectAt(owner, offset), owner);
                    if (released != null)
                        released.clear();
                    changes.add(new ColumnChange(groupBy, null, null, maySkipGrouping, false, false, true));
                    grouped = true;
                    continue;
                }
                Invocation call = plan.columnAddition(statement);
                if (call != null)
                {
                    String name = insertedKey(call);
                    boolean alias = plan.aliasedColumnOwners.containsKey(call);
                    boolean replaceExisting = name != null && released != null && released.remove(name);
                    // Состав выгрузки описывает таблицу на момент вызова. Последующие добавления
                    // нужно учесть и в отсутствие переименований.
                    if (name != null && IDENTIFIER.matcher(name).matches()
                        && (alias || renamed || grouped || computedUnload || valueTree))
                        changes.add(new ColumnChange(call, name, null, keepOriginal, replaceExisting, !alias && !renamed, false));
                    continue;
                }
                String name = stringValue(statement.getRight(), plan, environments);
                if (name == null || !IDENTIFIER.matcher(name).matches())
                    continue;
                String oldName = oldName(statement.getLeft());
                if (oldName != null && released != null)
                {
                    released.add(oldName);
                    released.remove(name);
                }
                changes.add(new ColumnChange(statement.getRight(), name, oldName, keepOriginal, false, false, false));
                renamed = true;
            }
            if (changes.isEmpty() && unavailableTreeAdditions.isEmpty())
                return types;
            List<TypeItem> result = new ArrayList<>(types.size());
            for (TypeItem item : types)
            {
                boolean tree = isValueTree(item);
                Type copy = tree ? withoutUnavailableTreeColumns((Type)item, owner, unavailableTreeAdditions) : null;
                if (isTable(item))
                {
                    boolean unloaded = BslInvocationTypeRules.isComputedUnload(item);
                    for (ColumnChange change : changes)
                    {
                        if (change.groupBy())
                        {
                            Type projection = BslInvocationTypeRules.groupedValueTable((Invocation)change.source(),
                                copy == null ? (Type)EcoreUtil.resolve(item, variable) : copy, change.keepOriginal());
                            if (projection != null)
                                copy = projection;
                            continue;
                        }
                        if (change.unloadOnly() && !unloaded && !tree
                            && (copy == null || !BslInvocationTypeRules.isComputedUnload(copy)))
                            continue;
                        if (copy == null)
                        {
                            copy = EcoreUtil2.cloneWithProxies((Type)EcoreUtil.resolve(item, variable));
                            if (tree && !ownsTreeRows(copy))
                            {
                                var services = ((XtextResource)owner.eResource()).getResourceServiceProvider();
                                copy = services.get(ValueTreeDynamicContextDefProvider.class)
                                    .computeDerivedValueTreeType(change.source(), copy);
                            }
                        }
                        applyChange(copy, change, owner);
                    }
                    if (copy != null && unloaded && !BslInvocationTypeRules.isComputedUnload(copy))
                        BslInvocationTypeRules.copyUnloadComposition((Type)item, copy);
                }
                result.add(copy == null ? item : copy);
            }
            return result;
        }

        private static boolean isValueTree(TypeItem item)
        {
            return item instanceof Type && !item.eIsProxy() && "ValueTree".equals(McoreUtil.getTypeName(item)); //$NON-NLS-1$
        }

        private static List<Type> ownedTreeMembers(Type tree)
        {
            List<Type> result = new ArrayList<>();
            for (TypeContainer container : new TypeContainer[] {rows(tree), columnCollection(tree)})
                if (container != null)
                    for (TypeItem item : container.allTypes())
                        if (item instanceof Type type && EcoreUtil.isAncestor(tree, type) && type.getContextDef() != null
                            && type.getContextDef().eContainer() == type)
                            result.add(type);
            return result;
        }

        private static boolean ownsTreeRows(Type tree)
        {
            TypeContainer container = rows(tree);
            return container != null && container.allTypes().stream().anyMatch(row -> EcoreUtil.isAncestor(tree, row));
        }

        private static Type withoutUnavailableTreeColumns(Type tree, Method owner, List<ICompositeNode> additions)
        {
            if (additions.isEmpty())
                return null;
            var methodNode = NodeModelUtils.findActualNodeFor(owner);
            if (methodNode == null)
                return null;
            Module module = EcoreUtil2.getContainerOfType(owner, Module.class);
            String uri = owner.eResource().getURI().toString();
            java.util.function.Predicate<Property> unavailable = property ->
            {
                if (!(property instanceof DerivedProperty derived)
                    || !(derived.getSource() instanceof BslDerivedPropertySource source)
                    || !owner.getName().equalsIgnoreCase(source.getMethodName())
                    || !(uri.equals(source.getModuleUri()) || module != null
                        && java.util.Objects.equals(module.getUniqueName(), source.getModuleUri())))
                    return false;
                int position = methodNode.getTotalOffset() + source.getLocalOffset();
                return additions.stream().anyMatch(node -> position >= node.getOffset() && position < node.getEndOffset());
            };
            if (ownedTreeMembers(tree).stream().noneMatch(type -> type.getContextDef().allProperties().stream().anyMatch(unavailable)))
                return null;
            Type copy = EcoreUtil2.cloneWithProxies(tree);
            for (Type member : ownedTreeMembers(copy))
            {
                ContextDef context = member.getContextDef();
                context.getProperties().removeIf(unavailable);
                if (context instanceof ContextDefWithRefItem ref)
                    ref.getRefProperties().removeIf(unavailable);
            }
            return copy;
        }

        private static boolean isTable(TypeItem item)
        {
            String name = McoreUtil.getTypeName(item);
            return item instanceof Type && ("ValueTable".equals(name) || "ValueTree".equals(name)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Состав вложенной таблицы переносится вместе с типом переменной при её чтении. */
        private static List<TypeItem> withPropertyTableColumns(List<TypeItem> types, Variable variable, StaticFeatureAccess read,
            Environments environments)
        {
            if (types.isEmpty())
                return types;
            Method method = EcoreUtil2.getContainerOfType(read, Method.class);
            ICompositeNode node = NodeModelUtils.findActualNodeFor(read);
            if (read.eResource() == null || node == null)
                return types;
            Module module = EcoreUtil2.getContainerOfType(variable, Module.class);
            if (module != null && module.eResource() == read.eResource()
                && EcoreUtil2.getContainerOfType(variable, Method.class) == null)
                types = withPropertyTableColumns(types, variable, read,
                    method == null ? node.getOffset() : Integer.MAX_VALUE, module, method, environments);
            return method == null ? types : withPropertyTableColumns(types, variable, read,
                node.getOffset(), method, null, environments);
        }

        private static List<TypeItem> withPropertyTableColumns(List<TypeItem> types, Variable variable,
            StaticFeatureAccess read, int offset, Block scope, Method readingMethod, Environments environments)
        {
            StatementPlan plan = statementPlan(scope);
            Map<List<String>, NestedTablePath> paths = plan.nestedTablePaths.get(variable);
            if (paths == null)
                return types;

            List<TypeItem> result = types;
            for (var entry : paths.entrySet())
            {
                NestedTablePath path = entry.getValue();
                if (offset < path.firstAdditionEnd()
                    || readingMethod != null && tableReplacedBeforeRead(path.access(), read, readingMethod, environments))
                    continue;
                List<Invocation> additions = propertyColumnAdditions(path.access(), read, offset, scope, plan,
                    environments, plan.nestedTableStatements.getOrDefault(variable, List.of()));
                if (!additions.isEmpty())
                    result = rewriteTableProperty(result, entry.getKey(), 0, additions, scope, read);
            }
            return result;
        }

        private static boolean tableReplacedBeforeRead(DynamicFeatureAccess table, EObject read, Method method,
            Environments environments)
        {
            int offset = InteractiveTypes.position(read);
            List<Branch> readPath = branchPath(read, method);
            StatementPlan plan = statementPlan(method);
            for (SimpleStatement statement : columnStatements(method))
            {
                BslNodeLookup.checkCanceled();
                if (end(statement) > offset || conflicts(branchPath(statement, method), readPath))
                    continue;
                Environmental scope = EcoreUtil2.getContainerOfType(statement, Environmental.class);
                if (scope != null && !scope.environments().containsAny(environments))
                    continue;
                Expression value = statement.getRight() == null ? statement.getLeft() : statement.getRight();
                Invocation call = value instanceof Invocation invocation ? invocation : null;
                DynamicFeatureAccess operation = call != null
                    && call.getMethodAccess() instanceof DynamicFeatureAccess access ? access : null;
                if (replacesTable(table, statement, call, operation)
                    || operation != null && clearsOrDeletes(operation.getName())
                        && sameAccessPath(plan.columnOwner(call, operation), table))
                    return true;
            }
            return false;
        }

        private static List<Invocation> propertyColumnAdditions(DynamicFeatureAccess tableAccess, EObject read,
            int offset, Block scope, StatementPlan plan, Environments environments, List<SimpleStatement> statements)
        {
            List<Branch> readPath = branchPath(read, scope);
            Map<String, Invocation> additions = new java.util.LinkedHashMap<>();
            for (SimpleStatement statement : statements)
            {
                BslNodeLookup.checkCanceled();
                if (end(statement) > offset)
                    continue;
                Expression value = statement.getRight() == null ? statement.getLeft() : statement.getRight();
                Invocation call = value instanceof Invocation invocation ? invocation : null;
                DynamicFeatureAccess operation = call != null
                    && call.getMethodAccess() instanceof DynamicFeatureAccess access ? access : null;
                boolean sameTable = operation != null && sameAccessPath(plan.columnOwner(call, operation), tableAccess);
                if (!sameTable && additions.isEmpty())
                    continue;
                Environmental environment = EcoreUtil2.getContainerOfType(statement, Environmental.class);
                Environments available = environment == null ? null : environment.environments();
                List<Branch> writePath = branchPath(statement, scope);
                if (available != null && !available.containsAny(environments) || conflicts(writePath, readPath))
                    continue;
                boolean definite = readPath.containsAll(writePath) && (available == null || available.containsAll(environments))
                    && sameGroupingBlocks(statement, read, scope);
                if (sameTable)
                {
                    Invocation addition = plan.columnAddition(statement);
                    if (addition != null)
                    {
                        String name = insertedKey(addition);
                        if (name != null && IDENTIFIER.matcher(name).matches())
                            additions.putIfAbsent(name.toLowerCase(Locale.ROOT), addition);
                    }
                    else if (definite && clearsOrDeletes(operation.getName()))
                    {
                        String key = literalKey(call);
                        if (clears(operation.getName()) || key == null)
                            additions.clear();
                        else
                            additions.remove(key.toLowerCase(Locale.ROOT));
                    }
                }
                if (definite && replacesTable(tableAccess, statement, call, operation))
                    additions.clear();
            }
            return List.copyOf(additions.values());
        }

        private static List<TypeItem> rewriteTableProperty(List<TypeItem> types, List<String> path, int depth,
            List<Invocation> additions, Block scope, EObject read)
        {
            List<TypeItem> result = null;
            for (int i = 0; i < types.size(); i++)
            {
                BslNodeLookup.checkCanceled();
                TypeItem item = types.get(i);
                if (!(EcoreUtil.resolve(item, read) instanceof Type type) || type.eIsProxy()
                    || type.getContextDef() == null || type.getContextDef().eIsProxy())
                    continue;
                Type copy = null;
                if (depth == path.size())
                {
                    if (isTable(type))
                        copy = copyWithAddedColumns(type, additions, scope);
                }
                else
                {
                    String field = path.get(depth);
                    List<Property> matches = columnProperties(type, field);
                    if (matches.isEmpty())
                        continue;
                    List<TypeItem> original = new ArrayList<>();
                    for (Property property : matches)
                        original.addAll(property.getTypes());
                    List<TypeItem> updated = rewriteTableProperty(original, path, depth + 1, additions, scope, read);
                    if (updated != original)
                    {
                        copy = EcoreUtil2.cloneWithProxies(type);
                        if (copy.getContextDef() == null || copy.getContextDef().eContainer() != copy)
                            continue;
                        Property property = EcoreUtil2.cloneWithProxies(matches.get(0));
                        setColumnTypes(property, updated);
                        putColumnProperty(copy, columnProperties(copy, field), property);
                    }
                }
                if (copy != null)
                {
                    if (result == null)
                        result = new ArrayList<>(types);
                    result.set(i, copy);
                }
            }
            return result == null ? types : result;
        }

        private static Type copyWithAddedColumns(Type table, List<Invocation> additions, Block scope)
        {
            Type copy = EcoreUtil2.cloneWithProxies(table);
            if (copy.getContextDef() == null || copy.getContextDef().eContainer() != copy)
                return null;
            for (Invocation addition : additions)
                applyChange(copy, new ColumnChange(addition, insertedKey(addition), null, false, false, false, false), scope);
            if (BslInvocationTypeRules.isComputedUnload(table))
                BslInvocationTypeRules.copyUnloadComposition(table, copy);
            return copy;
        }

        private static boolean replacesTable(Expression table, SimpleStatement statement,
            Invocation call, DynamicFeatureAccess operation)
        {
            String name = operation == null ? null : operation.getName();
            String key = isInsert(name) || clearsOrDeletes(name) ? literalKey(call) : null;
            for (Expression part = table; part != null;
                part = part instanceof DynamicFeatureAccess property ? property.getSource() : null)
            {
                if (statement.getRight() != null && sameAccessPath(statement.getLeft(), part))
                    return true;
                if (operation != null && part instanceof DynamicFeatureAccess property
                    && sameAccessPath(operation.getSource(), property.getSource())
                    && (clears(name) || key != null && key.equalsIgnoreCase(property.getName())))
                    return true;
            }
            return false;
        }

        private static boolean clearsOrDeletes(String name)
        {
            return clears(name) || "Удалить".equalsIgnoreCase(name) || "Delete".equalsIgnoreCase(name);
        }

        private static boolean clears(String name)
        {
            return "Очистить".equalsIgnoreCase(name) || "Clear".equalsIgnoreCase(name);
        }

        private static String literalKey(Invocation call)
        {
            return !call.getParams().isEmpty() && call.getParams().get(0) instanceof StringLiteral literal
                ? new DefaultStringLiteralTextProvider(literal).getText() : null;
        }

        private static StatementPlan statementPlan(Block scope)
        {
            return BOUND_PLANS.get(new StatementPlanKey(scope), scope.eResource(),
                () -> new StatementPlan(scope, columnStatements(scope)));
        }

        private static List<SimpleStatement> columnStatements(Block scope)
        {
            return PLANS.get(scope, scope.eResource(), () ->
            {
                if (scope instanceof Method)
                    return EcoreUtil2.getAllContentsOfType(scope, SimpleStatement.class);
                List<SimpleStatement> statements = new ArrayList<>();
                for (var contents = scope.eAllContents(); contents.hasNext();)
                {
                    BslNodeLookup.checkCanceled();
                    EObject object = contents.next();
                    if (object instanceof Method || object instanceof Expression)
                        contents.prune();
                    else if (object instanceof SimpleStatement statement)
                        statements.add(statement);
                }
                return statements;
            });
        }

        private static boolean hasColumnChangeBefore(Method method, Variable variable, int offset)
        {
            if (variable == null)
                return false;
            StatementPlan plan = statementPlan(method);
            return plan.columnChanges.getOrDefault(variable, List.of()).stream()
                .anyMatch(statement -> end(statement) <= offset && (plan.columnAddition(statement) == null
                    || plan.aliasedColumnOwners.containsKey(statementCall(statement))));
        }

        private static Block columnScope(EObject object)
        {
            Method method = EcoreUtil2.getContainerOfType(object, Method.class);
            return method != null ? method : EcoreUtil2.getContainerOfType(object, Module.class);
        }

        private static Map<Invocation, ColumnBinding> columnBindings(Block scope)
        {
            return scope == null || scope.eResource() == null ? Collections.emptyMap()
                : PLANS.get(new ColumnBindingKey(scope), scope.eResource(),
                    () -> measureDynamicPropertyPhase(DynamicPropertyPhase.COLUMN_ALIAS_INDEX, () -> localColumnBindings(scope)));
        }

        /** Последнее присваивание коллекции и изменения её таблицы до вызова. */
        private static Map<Invocation, ColumnBinding> localColumnBindings(Block scope)
        {
            Map<Invocation, ColumnBinding> result = new IdentityHashMap<>();
            Map<String, ColumnBinding> active = new java.util.HashMap<>();
            Map<String, Integer> writes = new java.util.HashMap<>();
            int position = 0;
            for (SimpleStatement statement : columnStatements(scope))
            {
                BslNodeLookup.checkCanceled();
                position++;
                Expression left = statement.getLeft();
                Expression right = statement.getRight();
                boolean declaresAlias = left instanceof StaticFeatureAccess && isColumnCollection(right);
                if (!declaresAlias && active.isEmpty())
                    continue;

                Invocation call = statementCall(statement);
                if (call != null && call.getMethodAccess() instanceof DynamicFeatureAccess operation)
                {
                    String receiver = columnAccessPath(operation.getSource());
                    ColumnBinding binding = active.get(receiver);
                    if (binding != null && (addsColumn(operation.getName()) || clearsOrDeletes(operation.getName()))
                        && binding.declaration().eContainer() == statement.eContainer()
                        && binding.declaration().eContainingFeature() == statement.eContainingFeature()
                        && !tableReassigned(binding, writes))
                    {
                        result.put(call, binding);
                        Global.tempLog("bsl-column-alias", "module=" + scope.eResource().getURI()
                            + " bindingOffset=" + InteractiveTypes.position(binding.collection())
                            + " callOffset=" + InteractiveTypes.position(call)
                            + " tableOffset=" + InteractiveTypes.position(binding.collection().getSource()));
                    }
                    else if (receiver != null && (isInsert(operation.getName()) || clearsOrDeletes(operation.getName())))
                    {
                        String key = literalKey(call);
                        if (clears(operation.getName()))
                            writes.put(receiver, position);
                        else if (key != null)
                            writes.put(receiver + "." + key.toLowerCase(Locale.ROOT), position); //$NON-NLS-1$
                    }
                }
                if (right == null)
                    continue;
                String written = columnAccessPath(left);
                if (written == null)
                    continue;
                writes.put(written, position);
                if (left instanceof StaticFeatureAccess)
                    active.remove(written);
                if (declaresAlias)
                {
                    var collection = (DynamicFeatureAccess)right;
                    String table = columnAccessPath(collection.getSource());
                    if (table != null && !table.equals(written) && !table.startsWith(written + ".")) //$NON-NLS-1$
                        active.put(written, new ColumnBinding((StaticFeatureAccess)left, collection, statement, table, position));
                }
            }
            return result;
        }

        private static String columnAccessPath(Expression expression)
        {
            if (expression instanceof StaticFeatureAccess variable && variable.getName() != null)
                return variable.getName().toLowerCase(Locale.ROOT);
            if (expression instanceof DynamicFeatureAccess property && property.getName() != null)
            {
                String source = columnAccessPath(property.getSource());
                if (source != null)
                    return source + "." + property.getName().toLowerCase(Locale.ROOT); //$NON-NLS-1$
            }
            return null;
        }

        private static boolean tableReassigned(ColumnBinding binding, Map<String, Integer> writes)
        {
            String table = binding.table();
            for (int end = table.length(); end > 0; end = table.lastIndexOf('.', end - 1))
                if (writes.getOrDefault(table.substring(0, end), 0) > binding.position())
                    return true;
            return false;
        }

        private static Expression aliasedColumnOwner(Invocation call)
        {
            if (!(call.getMethodAccess() instanceof DynamicFeatureAccess access)
                || !(access.getSource() instanceof StaticFeatureAccess) || call.eResource() == null)
                return null;
            Block scope = columnScope(call);
            return columnBindings(scope).containsKey(call) ? statementPlan(scope).aliasedColumnOwners.get(call) : null;
        }

        private static Invocation unknownAliasAddition(Expression table)
        {
            Block scope = columnScope(table);
            if (columnBindings(scope).isEmpty())
                return null;
            Variable root = sourceVariable(table);
            if (root == null)
                return null;
            StatementPlan plan = statementPlan(scope);
            List<Invocation> calls = plan.aliasAdditions.get(root);
            if (calls == null)
                return null;
            int offset = InteractiveTypes.position(table);
            List<Branch> path = branchPath(table, scope);
            for (Invocation call : calls)
                if (end(call) <= offset && insertedKey(call) == null && !conflicts(branchPath(call, scope), path)
                    && sameAccessPath(plan.aliasedColumnOwners.get(call), table))
                    return call;
            return null;
        }

        private record StatementPlanKey(Block scope) {}
        private record ColumnBindingKey(Block scope) {}
        private record ColumnBinding(StaticFeatureAccess variable, DynamicFeatureAccess collection,
            SimpleStatement declaration, String table, int position) {}
        private record NestedTablePath(DynamicFeatureAccess access, int firstAdditionEnd) {}

        /** Переименования и добавления по переменной в порядке операторов. */
        private static final class StatementPlan
        {
            final java.util.Map<Variable, List<SimpleStatement>> assignments = new java.util.IdentityHashMap<>();
            final java.util.Map<Variable, List<SimpleStatement>> columnChanges = new java.util.IdentityHashMap<>();
            final Map<Variable, Map<List<String>, NestedTablePath>> nestedTablePaths = new IdentityHashMap<>();
            final Map<Variable, List<SimpleStatement>> nestedTableStatements = new IdentityHashMap<>();
            final Map<Invocation, Expression> aliasedColumnOwners = new IdentityHashMap<>();
            final Map<Variable, List<Invocation>> aliasAdditions = new IdentityHashMap<>();

            StatementPlan(Block scope, List<SimpleStatement> statements)
            {
                Map<Invocation, ColumnBinding> bindings = columnBindings(scope);
                for (SimpleStatement statement : statements)
                {
                    BslNodeLookup.checkCanceled();
                    Invocation call = bindings.isEmpty() ? null : statementCall(statement);
                    ColumnBinding binding = call == null ? null : bindings.get(call);
                    if (binding != null && call.getMethodAccess() instanceof DynamicFeatureAccess operation)
                    {
                        Expression table = binding.collection().getSource();
                        Variable tableRoot = sourceVariable(table);
                        Variable variable = sourceVariable(binding.variable());
                        if (tableRoot != null && variable != null && variable == sourceVariable(operation.getSource()))
                        {
                            aliasedColumnOwners.put(call, table);
                            if (addsColumn(operation.getName()))
                                aliasAdditions.computeIfAbsent(tableRoot, key -> new ArrayList<>()).add(call);
                        }
                    }
                    if (statement.getLeft() instanceof StaticFeatureAccess access)
                    {
                        Variable variable = sourceVariable(access);
                        if (variable != null)
                            assignments.computeIfAbsent(variable, key -> new ArrayList<>()).add(statement);
                    }
                    Variable changed = renameVariable(statement.getLeft());
                    Invocation grouping = changed == null ? tableGrouping(statement) : null;
                    if (grouping != null)
                        changed = sourceVariable(((DynamicFeatureAccess)grouping.getMethodAccess()).getSource());
                    if (changed != null)
                        columnChanges.computeIfAbsent(changed, key -> new ArrayList<>()).add(statement);
                    else
                    {
                        Invocation addition = columnAddition(statement);
                        if (addition == null)
                            continue;
                        Expression table = columnOwner(addition, (DynamicFeatureAccess)addition.getMethodAccess());
                        if (table instanceof StaticFeatureAccess)
                        {
                            Variable root = sourceVariable(table);
                            if (root != null)
                                columnChanges.computeIfAbsent(root, key -> new ArrayList<>()).add(statement);
                        }
                        else if (table instanceof DynamicFeatureAccess path)
                        {
                            Variable root = sourceVariable(path);
                            if (root != null)
                            {
                                Deque<String> fields = new ArrayDeque<>();
                                for (Expression current = path; current instanceof DynamicFeatureAccess part; current = part.getSource())
                                {
                                    if (part.getName() == null)
                                    {
                                        fields.clear();
                                        break;
                                    }
                                    fields.addFirst(part.getName().toLowerCase(Locale.ROOT));
                                }
                                if (!fields.isEmpty())
                                    nestedTablePaths.computeIfAbsent(root, key -> new java.util.LinkedHashMap<>())
                                        .merge(List.copyOf(fields), new NestedTablePath(path, end(statement)),
                                            (first, next) -> first.firstAdditionEnd() <= next.firstAdditionEnd() ? first : next);
                            }
                        }
                    }
                }
                if (!nestedTablePaths.isEmpty())
                    for (SimpleStatement statement : statements)
                    {
                        BslNodeLookup.checkCanceled();
                        Variable assigned = statement.getRight() == null ? null : sourceVariable(statement.getLeft());
                        Invocation call = statementCall(statement);
                        Variable receiver = null;
                        if (call != null && call.getMethodAccess() instanceof DynamicFeatureAccess access)
                        {
                            Expression table = aliasedColumnOwners.get(call);
                            receiver = sourceVariable(table == null ? access.getSource() : table);
                        }
                        if (nestedTablePaths.containsKey(assigned))
                            nestedTableStatements.computeIfAbsent(assigned, key -> new ArrayList<>()).add(statement);
                        if (receiver != assigned && nestedTablePaths.containsKey(receiver))
                            nestedTableStatements.computeIfAbsent(receiver, key -> new ArrayList<>()).add(statement);
                    }
            }

            private Expression columnOwner(Invocation call, DynamicFeatureAccess operation)
            {
                return isColumnCollection(operation.getSource())
                    ? ((DynamicFeatureAccess)operation.getSource()).getSource() : aliasedColumnOwners.get(call);
            }

            private Invocation columnAddition(SimpleStatement statement)
            {
                Invocation call = statementCall(statement);
                return call != null && call.getMethodAccess() instanceof DynamicFeatureAccess access
                    && addsColumn(access.getName()) && columnOwner(call, access) != null ? call : null;
            }
        }

        private static Invocation tableGrouping(SimpleStatement statement)
        {
            return statement.getRight() == null && statement.getLeft() instanceof Invocation call
                && call.getMethodAccess() instanceof DynamicFeatureAccess access
                && access.getSource() instanceof StaticFeatureAccess
                && ("Свернуть".equalsIgnoreCase(access.getName()) || "GroupBy".equalsIgnoreCase(access.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                ? call : null;
        }

        private static Invocation statementCall(SimpleStatement statement)
        {
            Expression expression = statement.getRight() == null ? statement.getLeft() : statement.getRight();
            return expression instanceof Invocation call ? call : null;
        }

        private static boolean addsColumn(String name)
        {
            return isInsert(name) || "Добавить".equalsIgnoreCase(name) || "Add".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Строго одно обращение к колонке после Колонки; произвольные свойства Имя не подходят. */
        private static Variable renameVariable(Expression expression)
        {
            if (!(expression instanceof DynamicFeatureAccess name)
                || !("Имя".equalsIgnoreCase(name.getName()) || "Name".equalsIgnoreCase(name.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            Expression collection = name.getSource() instanceof DynamicFeatureAccess column ? column.getSource()
                : name.getSource() instanceof IndexAccess index ? index.getSource()
                : name.getSource() instanceof Invocation call && isColumnFind(call)
                    ? ((DynamicFeatureAccess)call.getMethodAccess()).getSource() : null;
            return columnVariable(collection);
        }

        private static Variable columnVariable(Expression collection)
        {
            return isColumnCollection(collection)
                && ((DynamicFeatureAccess)collection).getSource() instanceof StaticFeatureAccess access
                ? sourceVariable(access) : null;
        }

        private static boolean isColumnFind(Invocation call)
        {
            return call.getMethodAccess() instanceof DynamicFeatureAccess access
                && ("Найти".equalsIgnoreCase(access.getName()) || "Find".equalsIgnoreCase(access.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                && call.getParams().size() == 1;
        }

        /** После свёртки внутри того же тела цикла или ветки Попытка/Исключение её результат уже доступен. */
        private static boolean sameGroupingBlocks(EObject statement, EObject read, Block scope)
        {
            if (read == null)
                return false;
            for (EObject child = statement; child != scope && child.eContainer() != null; child = child.eContainer())
            {
                EObject parent = child.eContainer();
                if (parent instanceof com._1c.g5.v8.dt.bsl.model.IfPreprocessor)
                    return false;
                if (parent instanceof com._1c.g5.v8.dt.bsl.model.LoopStatement
                    || parent instanceof com._1c.g5.v8.dt.bsl.model.TryExceptStatement)
                {
                    EObject readChild = read;
                    while (readChild != null && readChild.eContainer() != parent)
                        readChild = readChild.eContainer();
                    if (readChild == null || readChild.eContainingFeature() != child.eContainingFeature())
                        return false;
                }
            }
            return true;
        }

        private static boolean outsideLoopsAndTry(EObject statement, Method method)
        {
            for (EObject container = statement.eContainer(); container != null && container != method;
                container = container.eContainer())
                if (container instanceof com._1c.g5.v8.dt.bsl.model.LoopStatement
                    || container instanceof com._1c.g5.v8.dt.bsl.model.TryExceptStatement
                    || container instanceof com._1c.g5.v8.dt.bsl.model.IfPreprocessor)
                    return false;
            return true;
        }

        /** Прежнее имя колонки: Колонки.Имя.Имя или Колонки["Имя"].Имя; иначе {@code null}. */
        private static String oldName(Expression left)
        {
            if (!(left instanceof DynamicFeatureAccess name))
                return null;
            if (name.getSource() instanceof DynamicFeatureAccess column)
                return column.getName();
            if (name.getSource() instanceof Invocation call && isColumnFind(call))
                return call.getParams().get(0) instanceof StringLiteral literal
                    ? new DefaultStringLiteralTextProvider(literal).getText() : null;
            return name.getSource() instanceof IndexAccess index && index.getIndex() instanceof StringLiteral literal
                ? new DefaultStringLiteralTextProvider(literal).getText() : null;
        }

        /** Литерал, сложение строк или предшествующее присваивание переменной в том же методе. */
        private static String stringValue(Expression expression, StatementPlan plan, Environments environments)
        {
            if (expression instanceof StringLiteral literal)
                return new DefaultStringLiteralTextProvider(literal).getText();
            if (expression instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS)
            {
                String left = stringValue(binary.getLeft(), plan, environments);
                String right = left == null ? null : stringValue(binary.getRight(), plan, environments);
                return right == null ? null : left + right;
            }
            if (!(expression instanceof StaticFeatureAccess access))
                return null;
            Variable variable = sourceVariable(access);
            ICompositeNode node = NodeModelUtils.findActualNodeFor(expression);
            if (variable == null || node == null)
                return null;
            SimpleStatement latest = null;
            int latestEnd = -1;
            int start = node.getOffset();
            for (SimpleStatement statement : plan.assignments.getOrDefault(variable, List.of()))
            {
                int position = end(statement);
                if (position >= start || position <= latestEnd)
                    continue;
                Environmental owner = EcoreUtil2.getContainerOfType(statement, Environmental.class);
                if (owner != null && owner.environments().containsAny(environments))
                {
                    latest = statement;
                    latestEnd = position;
                }
            }
            return latest == null ? null : stringValue(latest.getRight(), plan, environments);
        }

        private record EndOffsetKey(EObject object) {}

        private static int end(EObject object)
        {
            var resource = object.eResource();
            if (resource == null)
                return uncachedEnd(object);
            // Тот же срок жизни, что у плана операторов: сброс при изменении ресурса.
            return PLANS.get(new EndOffsetKey(object), resource, () -> uncachedEnd(object));
        }

        private static int uncachedEnd(EObject object)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(object);
            return node == null ? Integer.MAX_VALUE : node.getEndOffset();
        }

        /**
         * Контейнер, все типы которого принадлежат {@code table}: общие типы заменяются копиями через
         * {@code replace}. {@code null} — менять общий тип нельзя, а заменить нечем.
         */
        private static TypeContainer ownTypes(Type table, TypeContainer container,
            java.util.function.Consumer<com._1c.g5.v8.dt.mcore.TypeContainerDef> replace)
        {
            if (container.allTypes().stream().allMatch(item -> EcoreUtil.isAncestor(table, item)))
                return container;
            if (replace == null)
                return null;
            com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
            for (TypeItem item : new ArrayList<>(container.allTypes()))
            {
                EObject resolved = EcoreUtil.resolve(item, table);
                if (!(resolved instanceof TypeItem resolvedItem) || resolvedItem.eIsProxy())
                    return null;
                def.getTypes().add(EcoreUtil.isAncestor(table, resolvedItem) ? resolvedItem
                    : (TypeItem)EcoreUtil2.cloneWithProxies(resolvedItem));
            }
            replace.accept(def);
            return def;
        }

        private static TypeContainer rows(Type table)
        {
            return "ValueTree".equals(McoreUtil.getTypeName(table)) //$NON-NLS-1$
                ? ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(table)
                : table.getCollectionElementTypes();
        }

        private static TypeContainer columnCollection(Type table)
        {
            return "ValueTree".equals(McoreUtil.getTypeName(table)) //$NON-NLS-1$
                ? ValueTreeDynamicContextDefProvider.getColumnCollectionType(table)
                : ValueTableDynamicContextDefProvider.getColumnCollectionType(table);
        }

        private static void applyChange(Type table, ColumnChange change, Block scope)
        {
            boolean tree = "ValueTree".equals(McoreUtil.getTypeName(table)); //$NON-NLS-1$
            TypeContainer rows = rows(table);
            TypeContainer columns = columnCollection(table);
            Invocation addition = change.source() instanceof Invocation call ? call : null;
            if (rows == null || columns == null)
                return;
            // У копии платформенной таблицы строка и коллекция колонок — ссылки на общие типы платформы:
            // свойство, добавленное в них, появилось бы у всех таблиц значений проекта.
            TypeContainer oldColumns = columns;
            rows = ownTypes(table, rows, tree ? null : def -> table.setCollectionElementTypes(def));
            columns = ownTypes(table, columns, def ->
            {
                for (com._1c.g5.v8.dt.mcore.Property property : table.getContextDef().getProperties())
                    if (property.getTypeContainer() == oldColumns)
                        property.setTypeContainer(def);
            });
            if (rows == null || columns == null)
                return;
            String name = change.name();
            String oldName = change.oldName();
            boolean keepOriginal = change.keepOriginal();
            EObject source = addition == null ? change.source() : insertedKeyLiteral(addition);
            List<TypeItem> valueTypes = addition == null ? List.of() : addedColumnTypes(addition);
            for (TypeItem row : rows.allTypes())
                if (row instanceof Type type
                    && (!(scope instanceof Method method) || !renameProperty(type, oldName, name, source, method, keepOriginal)))
                    addProperty(type, name, source, scope, true, valueTypes, change.replaceExisting(), keepOriginal);
            Collection<TypeItem> columnTypes = TypeSystemUtil.getCollectionElementTypes(columns.allTypes(), source);
            for (TypeItem column : columns.allTypes())
                if (column instanceof Type type
                    && (!(scope instanceof Method method) || !renameProperty(type, oldName, name, source, method, keepOriginal)))
                    addProperty(type, name, source, scope, false, columnTypes == null ? List.of() : columnTypes,
                        change.replaceExisting(), keepOriginal);
        }

        /** ОписаниеТипов в повторном добавлении разбираем так же, как при первом добавлении в EDT. */
        private static List<TypeItem> addedColumnTypes(Invocation call)
        {
            int index = isInsert(call.getMethodAccess().getName()) ? 2 : 1;
            if (call.getParams().size() <= index
                || call.getParams().get(index) instanceof com._1c.g5.v8.dt.bsl.model.EmptyExpression)
            {
                XtextResource resource = (XtextResource)call.eResource();
                var versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
                Version version = versions == null ? Version.LATEST : versions.getRuntimeVersionOrDefault(call, Version.LATEST);
                var platform = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
                return platform != null && platform.getProxy("Arbitrary") instanceof TypeItem arbitrary //$NON-NLS-1$
                    ? List.of(arbitrary) : List.of();
            }
            if (!(call.getParams().get(index) instanceof OperatorStyleCreator creator)
                || creator.getType() == null || !"TypeDescription".equals(McoreUtil.getTypeName(creator.getType())) //$NON-NLS-1$
                || creator.getParams().isEmpty() || !(creator.getParams().get(0) instanceof StringLiteral literal))
                return List.of();
            List<TypeItem> types = new ArrayList<>();
            for (String line : literal.lines(false))
                for (var part : BslCommentUtils.split(line, ",")) //$NON-NLS-1$
                {
                    String name = BslCommentUtils.trim(part.getFirst()).getFirst();
                    if (!name.isEmpty())
                    {
                        TypeItem type = TypeOfBranchNarrowing.typeByName(literal, name);
                        if (type != null)
                            types.add(type);
                    }
                }
            return types;
        }

        private static boolean renameProperty(Type type, String oldName, String name, EObject definition, Method method,
            boolean keepOriginal)
        {
            if (oldName == null || type.getContextDef() == null)
                return false;
            List<Property> matches = columnProperties(type, oldName).stream()
                .filter(property -> !declaredAfter(property, definition, method)).toList();
            if (matches.isEmpty())
                return false;
            Property original = matches.stream().filter(property -> !property.getTypes().isEmpty())
                .findFirst().orElse(matches.get(0));
            Property renamed = EcoreUtil2.cloneWithProxies(original);
            renamed.setName(name);
            renamed.setNameRu(name);
            List<TypeItem> types = new ArrayList<>();
            for (Property property : matches)
                types.addAll(property.getTypes());
            List<Property> replaced = new ArrayList<>(columnProperties(type, name));
            if (keepOriginal)
                for (Property existing : replaced)
                    types.addAll(existing.getTypes());
            else if (!name.equalsIgnoreCase(oldName))
                replaced.addAll(matches);
            setColumnTypes(renamed, types);
            putColumnProperty(type, replaced, renamed);
            return true;
        }

        /** Свойство из более позднего добавления уже относится к другой колонке. */
        private static boolean declaredAfter(Property property, EObject definition, Method method)
        {
            if (!(property instanceof DerivedProperty derived)
                || !(derived.getSource() instanceof BslDerivedPropertySource source)
                || method.getName() == null || !method.getName().equalsIgnoreCase(source.getMethodName()))
                return false;
            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
            ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
            return module != null && node != null && (java.util.Objects.equals(module.getUniqueName(), source.getModuleUri())
                || method.eResource().getURI().toString().equals(source.getModuleUri()))
                && source.getLocalOffset() > end(definition) - node.getTotalOffset();
        }

        private static List<Property> columnProperties(Type type, String name)
        {
            return type.getContextDef().allProperties().stream()
                .filter(property -> name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                .toList();
        }

        private static void putColumnProperty(Type type, List<Property> replaced, Property property)
        {
            ContextDef context = type.getContextDef();
            if (replaced.stream().allMatch(old -> old.eContainer() == context))
            {
                context.getProperties().removeAll(replaced);
                context.getProperties().add(property);
                return;
            }
            // Ссылочные свойства могут принадлежать общей модели EDT. Собираем контекст копии
            // без вытесненных свойств, сохраняя принадлежность остальных членов.
            ContextDefWithRefItem replacement = McoreFactory.eINSTANCE.createContextDefWithRefItem();
            replacement.setEnvironments(context.getEnvironments());
            replacement.getRefMethods().addAll(context.allMethods().stream()
                .filter(method -> method.eContainer() != context).toList());
            replacement.getRefProperties().addAll(context.allProperties().stream()
                .filter(old -> old.eContainer() != context && !replaced.contains(old)).toList());
            replacement.getMethods().addAll(new ArrayList<>(context.getMethods()));
            replacement.getProperties().addAll(context.getProperties().stream()
                .filter(old -> !replaced.contains(old)).toList());
            replacement.getProperties().add(property);
            type.setContextDef(replacement);
        }

        private static void addProperty(Type type, String name, EObject definition, Block scope,
            boolean writable, Collection<TypeItem> valueTypes, boolean replace, boolean keepOriginal)
        {
            if (type.getContextDef() == null)
                return;
            List<Property> existing = columnProperties(type, name);
            if (scope instanceof Method && !replace && !existing.isEmpty())
                return;
            ICompositeNode definitionNode = definition == null ? null : NodeModelUtils.findActualNodeFor(definition);
            ICompositeNode scopeNode = NodeModelUtils.findActualNodeFor(scope);
            if (definitionNode == null || scopeNode == null)
                return;
            BslDerivedPropertySource source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
            source.setMethodName(scope instanceof Method method ? method.getName() : ""); //$NON-NLS-1$
            source.setModuleUri(scope.eResource().getURI().trimFragment().toString());
            source.setLocalOffset(definitionNode.getOffset() - scopeNode.getTotalOffset());
            if (!replace && !existing.isEmpty())
            {
                for (Property old : existing)
                    if (old instanceof DerivedProperty derived && !(derived.getSource() instanceof BslDerivedPropertySource))
                    {
                        DerivedProperty copy = EcoreUtil2.cloneWithProxies(derived);
                            if (copy instanceof com._1c.g5.v8.dt.mcore.ContainingSourceDerivedProperty contained)
                                contained.setContainingSource(EcoreUtil.copy(source));
                            else
                                copy.setSource(source);
                        putColumnProperty(type, List.of(old), copy);
                    }
                return;
            }
            DerivedProperty property = createColumnProperty(name, writable, valueTypes, keepOriginal, existing);
            property.setSource(source);
            putColumnProperty(type, existing, property);
        }

        private static DerivedProperty createColumnProperty(String name, boolean writable,
            Collection<TypeItem> valueTypes, boolean keepOriginal, List<Property> existing)
        {
            DerivedProperty property = McoreFactory.eINSTANCE.createDerivedProperty();
            property.setName(name);
            property.setNameRu(name);
            property.setReadable(true);
            property.setWritable(writable);
            property.setEnvironments(Environments.ALL);
            List<TypeItem> types = new ArrayList<>();
            if (keepOriginal)
                for (Property previous : existing)
                    types.addAll(previous.getTypes());
            types.addAll(valueTypes);
            setColumnTypes(property, types);
            return property;
        }

        private static void setColumnTypes(Property property, List<TypeItem> types)
        {
            dropRepeatedTypes(types);
            TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
            container.getTypes().addAll(types);
            property.setTypeContainer(container);
        }
    }

    /**
     * ИР: усечение расширений элемента формы по {@code Элемент.Вид = ВидПоляФормы.ПолеВвода} выше позиции.
     * Описание расширения в синтакс-помощнике ссылается на значение перечисления. Эти связи
     * собираются в фоне отдельно для каждой версии платформы, с русскими и английскими именами.
     */
    private static final class FormItemKinds
    {
        private static final BslSourceModelCache PLANS = new BslSourceModelCache();
        /** Базовый тип → {русское имя перечисления, английское}. */
        private static final java.util.Map<String, String[]> ENUMS = java.util.Map.of(
            "FormField", new String[] {"ВидПоляФормы", "FormFieldType"}, //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            "FormGroup", new String[] {"ВидГруппыФормы", "FormGroupType"}, //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            "FormDecoration", new String[] {"ВидДекорацииФормы", "FormDecorationType"}); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        // Выгрузка ИР «ТаблицаРасширений»: эти три страницы не ссылаются на значение перечисления.
        private static final Map<String, String> UNLINKED_EXTENSIONS = Map.of(
            "FormField.PDFDocumentField", "FormExtensionForAPDFDocumentField", //$NON-NLS-1$ //$NON-NLS-2$
            "FormDecoration.Label", "FormDecorationExtensionForALabel", //$NON-NLS-1$ //$NON-NLS-2$
            "FormDecoration.Picture", "FormDecorationExtensionForAPicture"); //$NON-NLS-1$ //$NON-NLS-2$
        private static final Pattern DOCUMENTATION_LINK = Pattern.compile(
            "\\bhref\\s*=\\s*[\"'](?:[^\"']*/)?(SyntaxHelperContext/[^\"']+)[\"']"); //$NON-NLS-1$
        private static final Map<Version, KindIndex> INDEXES = new ConcurrentHashMap<>();

        private static final class KindIndex
        {
            volatile Map<KindKey, TypeItem> types;
            volatile long retryAfter;
        }

        private record KindKey(String base, String name)
        {
            KindKey
            {
                name = name.toLowerCase(Locale.ROOT);
            }
        }

        private static Map<KindKey, TypeItem> index(Version version)
        {
            KindIndex current = INDEXES.get(version);
            if (current != null && (current.retryAfter == 0 || System.nanoTime() - current.retryAfter < 0))
                return current.types;
            KindIndex pending = new KindIndex();
            boolean installed = current == null ? INDEXES.putIfAbsent(version, pending) == null
                : INDEXES.replace(version, current, pending);
            if (!installed)
                return INDEXES.get(version).types;
            Job.createSystem("Комфорт: расширения элементов формы", monitor -> //$NON-NLS-1$
            {
                try
                {
                    pending.types = loadIndex(version, monitor);
                }
                catch (RuntimeException | LinkageError failure)
                {
                    // Следующее обращение сможет запустить повторное чтение.
                }
                finally
                {
                    if (pending.types == null)
                        pending.retryAfter = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
                }
            }).schedule();
            return pending.types;
        }

        private static Map<KindKey, TypeItem> loadIndex(Version version, IProgressMonitor monitor)
        {
            Object injected = BslSyntaxAssist.injected(PlatformDocProvider.class.getName());
            IEObjectProvider platform = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
            if (!(injected instanceof PlatformDocProvider docs) || platform == null)
                return null;
            var tree = docs.getTree(version);
            Map<PlatformDocTreeNode, List<KindKey>> enumValues = new HashMap<>();
            Map<KindKey, String> documented = new HashMap<>();
            Set<KindKey> ambiguous = new HashSet<>();
            List<PlatformDocTreeNode> extensionPages = new ArrayList<>();
            Deque<PlatformDocTreeNode> nodes = new ArrayDeque<>();
            nodes.add(tree.getRootNode());
            while (!nodes.isEmpty() && !monitor.isCanceled())
            {
                PlatformDocTreeNode node = nodes.removeLast();
                nodes.addAll(node.getChildren());
                String name = node.getElementName(false);
                if (name == null)
                    continue;
                for (var family : ENUMS.entrySet())
                {
                    String base = family.getKey();
                    if (family.getValue()[1].equals(name))
                    {
                        for (PlatformDocTreeNode value : node.getChildren())
                        {
                            String english = value.getName("en"); //$NON-NLS-1$
                            String russian = value.getName("ru"); //$NON-NLS-1$
                            if (english == null || russian == null || value.getPath() == null)
                                continue;
                            enumValues.put(value, List.of(new KindKey(base, english), new KindKey(base, russian)));
                        }
                        break;
                    }
                    if (FormItemTypes.isExtensionOf(name, base) && node.getPath() != null)
                    {
                        extensionPages.add(node);
                        break;
                    }
                }
            }
            if (enumValues.isEmpty())
                return null;
            for (PlatformDocTreeNode page : extensionPages)
            {
                if (monitor.isCanceled())
                    return null;
                String extension = page.getElementName(false);
                if (platform.getEObjectDescription(extension) == null)
                    continue;
                try
                {
                    String description = docs.loadPage(page.getPath(), version, "ru").getValue(PlatformDocPage.DESCRIPTION); //$NON-NLS-1$
                    if (description == null)
                        continue;
                    var links = DOCUMENTATION_LINK.matcher(description);
                    while (links.find())
                    {
                        var aliases = enumValues.get(tree.getNode(links.group(1)));
                        if (aliases == null || !FormItemTypes.isExtensionOf(extension, aliases.get(0).base()))
                            continue;
                        KindKey kind = aliases.get(0);
                        String previous = documented.putIfAbsent(kind, extension);
                        if (previous != null && !previous.equals(extension))
                            ambiguous.add(kind);
                    }
                }
                catch (IOException failure)
                {
                    // Продолжаем собирать связи из остальных страниц.
                }
            }
            Map<KindKey, TypeItem> result = new HashMap<>();
            for (var entry : enumValues.entrySet())
            {
                List<KindKey> aliases = entry.getValue();
                KindKey kind = aliases.get(0);
                String extension = documented.get(kind);
                if (extension == null)
                    extension = UNLINKED_EXTENSIONS.get(kind.base() + "." + entry.getKey().getName("en")); //$NON-NLS-1$ //$NON-NLS-2$
                TypeItem type = extension != null && !ambiguous.contains(kind)
                    && platform.getEObjectDescription(extension) != null ? platform.getProxy(extension) : null;
                if (type != null)
                    for (KindKey alias : aliases)
                        result.put(alias, type);
            }
            return monitor.isCanceled() ? null : Map.copyOf(result);
        }

        static List<TypeItem> infer(List<TypeItem> types, Variable variable, int offset, Environments environments)
        {
            try
            {
                Set<String> bases = null;
                for (TypeItem item : types)
                {
                    String segment = FormItemTypes.segmentOf(item);
                    if (segment == null)
                        segment = McoreUtil.getTypeName(item);
                    if (segment != null && ENUMS.containsKey(segment))
                    {
                        if (bases == null)
                            bases = new HashSet<>();
                        bases.add(segment);
                    }
                }
                if (bases == null)
                    return types;
                Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
                Module module = EcoreUtil2.getContainerOfType(variable, Module.class);
                if (method == null && module != null)
                    for (Method candidate : module.allMethods())
                    {
                        ICompositeNode node = NodeModelUtils.findActualNodeFor(candidate);
                        if (node != null && offset >= node.getOffset() && offset <= node.getEndOffset())
                        {
                            method = candidate;
                            break;
                        }
                    }
                if (method == null || !(method.eResource() instanceof XtextResource resource))
                    return types;
                Method owner = method;
                List<Branch> readPath = branchPathAt(owner, offset);
                List<SimpleStatement> statements = PLANS.get(owner, resource,
                    () -> EcoreUtil2.getAllContentsOfType(owner, SimpleStatement.class));
                // Как в ColumnRenames: присваивания до последней перезаписи самой переменной не действуют
                int from = 0;
                for (SimpleStatement statement : statements)
                    if (statement.getLeft() instanceof StaticFeatureAccess access && sourceVariable(access) == variable
                        && end(statement) <= offset && !conflicts(branchPath(statement, owner), readPath))
                        from = Math.max(from, end(statement));
                List<Kind> kinds = new ArrayList<>();
                int lastKindWrite = from;
                for (SimpleStatement statement : statements)
                    if (statement.getLeft() instanceof DynamicFeatureAccess property && isKindProperty(property))
                    {
                        int statementEnd = end(statement);
                        if (statementEnd > from && statementEnd <= offset && sameEnvironment(statement, environments)
                            && isKindOf(property, variable) && !conflicts(branchPath(statement, owner), readPath))
                        {
                            lastKindWrite = Math.max(lastKindWrite, statementEnd);
                            kinds.add(new Kind(statementEnd, statement.getRight(), false));
                        }
                    }
                // ИР МожноПрименитьПрисвоениеТипаИзЕсли: «Если Поле.Вид = … Тогда» — внутри ветки и дальше по условию,
                // если до него только «И»; как сужение по «Если ТипЗнч(Поле) = Тип(…) Тогда» в EDT
                List<BinaryExpression> comparisons = PLANS.get(List.of(owner, BinaryExpression.class), resource,
                    () -> EcoreUtil2.getAllContentsOfType(owner, BinaryExpression.class));
                for (BinaryExpression comparison : comparisons)
                {
                    if (comparison.getOperation() != BinaryOperation.EQ)
                        continue;
                    int comparisonEnd = end(comparison);
                    if (comparisonEnd <= from || comparisonEnd >= offset || !sameEnvironment(comparison, environments))
                        continue;
                    Expression value = isKindOf(comparison.getLeft(), variable) ? comparison.getRight()
                        : isKindOf(comparison.getRight(), variable) ? comparison.getLeft() : null;
                    com._1c.g5.v8.dt.bsl.model.Conditional branch = value != null ? guardedBranch(comparison) : null;
                    ICompositeNode node = branch != null ? NodeModelUtils.findActualNodeFor(branch) : null;
                    if (node != null && offset <= node.getEndOffset() && comparisonEnd > lastKindWrite)
                        kinds.add(new Kind(comparisonEnd, value, true));
                }
                if (kinds.isEmpty())
                    return types;
                var versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
                Version version = versions.getRuntimeVersionOrDefault(owner, Version.LATEST);
                Map<KindKey, TypeItem> kindIndex = index(version);
                if (kindIndex == null)
                    return types;
                kinds.sort(java.util.Comparator.comparingInt(Kind::end));
                String base = null;
                TypeItem chosen = null;
                for (int index = kinds.size() - 1; index >= 0; index--)
                {
                    Kind candidate = kinds.get(index);
                    KindKey key = kindKey(candidate.value(), bases);
                    TypeItem extension = key == null ? null : kindIndex.get(key);
                    if (extension == null)
                        continue;
                    if (base == null)
                        base = key.base();
                    if (!base.equals(key.base()))
                        continue;
                    if (chosen != null && chosen != extension)
                    {
                        chosen = null;
                        break;
                    }
                    chosen = extension;
                    // Действующее условие устанавливает вид независимо от присваиваний до проверки.
                    if (candidate.guarded())
                        break;
                }
                if (base == null)
                    return types;
                List<TypeItem> result = new ArrayList<>(types.size());
                for (TypeItem item : types)
                    if (!FormItemTypes.isExtensionOf(FormItemTypes.segmentOf(item), base))
                        result.add(item);
                if (chosen != null)
                    result.add(chosen);
                return result.size() == types.size() && result.containsAll(types) ? types : result;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return types;
            }
        }

        private record Kind(int end, Expression value, boolean guarded) {}

        private static boolean isKindProperty(DynamicFeatureAccess property)
        {
            return "Вид".equalsIgnoreCase(property.getName()) || "Type".equalsIgnoreCase(property.getName()); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** {@code Переменная.Вид}. */
        private static boolean isKindOf(Expression expression, Variable variable)
        {
            return expression instanceof DynamicFeatureAccess property
                && isKindProperty(property)
                && property.getSource() instanceof StaticFeatureAccess && sourceVariable(property.getSource()) == variable;
        }

        private static boolean sameEnvironment(EObject object, Environments environments)
        {
            Environmental environment = EcoreUtil2.getContainerOfType(object, Environmental.class);
            return environment != null && environment.environments().containsAny(environments);
        }

        /** Ветка {@code Если}/{@code ИначеЕсли}, в условии которой сравнение связано с корнем только через «И». */
        private static com._1c.g5.v8.dt.bsl.model.Conditional guardedBranch(BinaryExpression comparison)
        {
            EObject child = comparison;
            for (EObject container = comparison.eContainer(); container != null; container = container.eContainer())
            {
                if (container instanceof com._1c.g5.v8.dt.bsl.model.Conditional branch)
                    return branch.getPredicate() == child ? branch : null;
                if (!(container instanceof BinaryExpression binary) || binary.getOperation() != BinaryOperation.AND)
                    return null;
                child = container;
            }
            return null;
        }

        private static KindKey kindKey(Expression value, Set<String> bases)
        {
            if (!(value instanceof DynamicFeatureAccess access) || access.getName() == null
                || !(access.getSource() instanceof StaticFeatureAccess source))
                return null;
            for (String base : bases)
            {
                String[] names = ENUMS.get(base);
                if (names[0].equalsIgnoreCase(source.getName()) || names[1].equalsIgnoreCase(source.getName()))
                    return new KindKey(base, access.getName());
            }
            return null;
        }

        private static int end(EObject object)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(object);
            return node == null ? Integer.MAX_VALUE : node.getEndOffset();
        }
    }

    /** Область запроса редактора; потоки проверки модуля её не наследуют. */
    private static final ThreadLocal<InteractiveTypes> INTERACTIVE_TYPES = new ThreadLocal<>();
    private static final ThreadLocal<ExportedMemberTypesPreparation> EXPORTED_MEMBER_TYPES = new ThreadLocal<>();
    private static final ThreadLocal<ValidationTypes> VALIDATION_TYPES = new ThreadLocal<>();
    private static final BslSourceModelCache EXPRESSION_TYPES = new BslSourceModelCache(false, true);

    private record ValidationTypes(Resource resource, java.util.function.BooleanSupplier canceled,
        ValidationTypeRepeats timing) {}

    public static <T> T withValidationTypes(Module module, java.util.function.BooleanSupplier canceled,
        java.util.function.Supplier<T> check)
    {
        ValidationTypes previous = VALIDATION_TYPES.get();
        Resource resource = module.eResource();
        ValidationTypeRepeats repeats = ValidationTypeRepeats.CURRENT.get();
        ValidationTypeRepeats timing = repeats != null && repeats.resource.get() == resource
            && ComfortCheckIds.BSL_VALUE_TYPE.equals(repeats.check) ? repeats : null;
        VALIDATION_TYPES.set(new ValidationTypes(resource, canceled, timing));
        long started = timing != null ? System.nanoTime() : 0;
        try
        {
            return check.get();
        }
        finally
        {
            if (timing != null)
            {
                timing.legacyCheckTypesNanos += System.nanoTime() - started;
                timing.legacyCheckTypesCalls++;
            }
            if (previous == null)
                VALIDATION_TYPES.remove();
            else
                VALIDATION_TYPES.set(previous);
        }
    }

    private static List<TypeItem> typesForPlatform(EObject object, Environments environments)
    {
        InteractiveTypes active = INTERACTIVE_TYPES.get();
        if (active != null && (active.sharedExpressionTypes || active.nativeRead != 0))
            return null;
        ValidationTypes validation = VALIDATION_TYPES.get();
        List<TypeItem> result = null;
        if (validation != null && (object instanceof Expression || object instanceof Function)
            && object.eResource() == validation.resource() && InteractiveTypes.ready(object))
        {
            ValidationTypeRepeats timing = validation.timing();
            if (canReadWithoutNested(object))
            {
                result = timing != null
                    ? timing.legacyWithoutNested.lookup(object, environments, validation.canceled(), true)
                    : expressionTypes(object, environments, validation.canceled(), true);
                if (result.isEmpty() || result.stream().anyMatch(BslStructureInsertCommentTypes::needsFullComparisonType))
                    result = null;
            }
            if (result == null)
                result = timing != null
                    ? timing.legacyTypeCache.lookup(object, environments, validation.canceled())
                    : expressionTypes(object, environments, validation.canceled());
        }
        else if (active != null && active.receiverOnly && object instanceof Expression expression
            && active.acceptsExpression(expression))
            result = expression == active.receiver ? readyMemberReceiver(active, environments, "platform")
                : readyExpressionTypes(expression, environments);
        return result == null ? null : new ArrayList<>(result);
    }

    private static List<TypeItem> structurePropertyTypes(Invocation call, Environments environments)
    {
        if (call.getParams().isEmpty() || call.getParams().size() > 2
            || !(call.getMethodAccess() instanceof DynamicFeatureAccess access)
            || !("Свойство".equalsIgnoreCase(access.getName()) || "Property".equalsIgnoreCase(access.getName())))
            return List.of();
        long started = System.nanoTime();
        List<TypeItem> types = BslLiteralValues.structurePropertyReturnTypes(access, environments);
        var node = NodeModelUtils.getNode(call);
        Global.tempLog("bsl-value-type-structure-property", "module=" + call.eResource().getURI()
            + " offset=" + (node != null ? node.getOffset() : -1) + " environments=" + environments
            + " signatureUs=" + (System.nanoTime() - started) / 1_000 + " bindings=" + access.getFeatureEntries().size()
            + " result=" + (types.isEmpty() ? "fallback" : "signature"));
        return types;
    }

    private static boolean canReadWithoutNested(EObject object)
    {
        if (!(object instanceof Expression || object instanceof Function))
            return false;
        EObject parent = object.eContainer();
        return !(parent instanceof DynamicFeatureAccess member && member.getSource() == object)
            && !(parent instanceof IndexAccess index && index.getSource() == object)
            && !(parent instanceof Invocation call && call.getMethodAccess() == object)
            && !(parent instanceof SimpleStatement assignment && assignment.getLeft() == object);
    }

    private static boolean needsFullComparisonType(TypeItem item)
    {
        String name = McoreUtil.getTypeName(item);
        return name == null || "Arbitrary".equals(name) || "Array".equals(name) || "ValueList".equals(name);
    }

    public static List<TypeItem> expressionTypes(EObject expression, Environments environments,
        java.util.function.BooleanSupplier canceled)
    {
        return measureDynamicPropertyPhase(DynamicPropertyPhase.EXPRESSION_TYPES,
            () -> expressionTypes(expression, environments, canceled, false));
    }

    public static List<TypeItem> expressionTypes(EObject expression, Environments environments,
        java.util.function.BooleanSupplier canceled, boolean withoutNested)
    {
        ValidationTypeRepeats repeats = ValidationTypeRepeats.CURRENT.get();
        if (repeats != null && expression != null && expression.eResource() == repeats.resource.get()
            && VALIDATION_TYPES.get() == null && INTERACTIVE_TYPES.get() == null)
        {
            if (ComfortCheckIds.BSL_VALUE_TYPE.equals(repeats.check))
                return (withoutNested ? repeats.directWithoutNested : repeats.directTypeCache)
                    .lookup(expression, environments, canceled, withoutNested);
            if (ComfortCheckIds.BSL_FOR_EACH_COLLECTION.equals(repeats.check))
                return repeats.forEachTypes(expression, environments, canceled, withoutNested);
        }
        return sharedExpressionTypes(expression, environments, canceled, true, null, withoutNested);
    }

    static List<TypeItem> editorExpressionTypes(Expression expression)
    {
        if (expression == null)
            return List.of();
        Environments environments = BslLiteralValues.memberValidationEnvironments(expression);
        if (org.eclipse.swt.widgets.Display.getCurrent() != null)
        {
            List<TypeItem> ready = readyExpressionTypes(expression, environments);
            return ready == null ? List.of() : ready;
        }
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        return sharedExpressionTypes(expression, environments,
            current == null ? () -> Thread.currentThread().isInterrupted() : current.canceled, false);
    }

    static List<TypeItem> readyExpressionTypes(Expression expression, Environments environments)
    {
        ExpressionResolution resolution = readyExpressionResolution(expression, environments);
        return resolution == null ? null : resolution.types();
    }

    record ExpressionResolution(List<TypeItem> types, List<Property> properties, List<String> documentedTypes,
        PropertySourceTarget documentedSource)
    {
        ExpressionResolution(List<TypeItem> types, List<Property> properties)
        {
            this(types, properties, null, null);
        }
    }

    // Временная диагностика потери типа Контекст после частичного разбора.
    private static final class ContextParameterTrace
    {
        static final String METHOD = "ПараметрыОграниченияДляВидаПользователей"; //$NON-NLS-1$
        private static final String CALLER = "ДобавитьХранимыеПараметрыОграниченияДляВидаПользователей"; //$NON-NLS-1$
        private static final String PARAMETER = "Контекст"; //$NON-NLS-1$

        static boolean module(Resource resource)
        {
            URI uri = resource instanceof XtextResource ? resource.getURI() : null;
            return uri != null && uri.isPlatformResource() && uri.segmentCount() == 6
                && "БСП_3".equals(URI.decode(uri.segment(1))) //$NON-NLS-1$
                && "CommonModules".equals(uri.segment(3)) //$NON-NLS-1$
                && "УправлениеДоступомСлужебный".equals(URI.decode(uri.segment(4))) //$NON-NLS-1$
                && "Module.bsl".equals(uri.lastSegment()); //$NON-NLS-1$
        }

        static boolean method(String name)
        {
            return METHOD.equalsIgnoreCase(name) || CALLER.equalsIgnoreCase(name);
        }

        static boolean parameter(EObject object)
        {
            String name = object instanceof StaticFeatureAccess access ? access.getName()
                : object instanceof com._1c.g5.v8.dt.bsl.model.FormalParam parameter ? parameter.getName() : null;
            if (!PARAMETER.equalsIgnoreCase(name) || !module(object.eResource()))
                return false;
            Method owner = EcoreUtil2.getContainerOfType(object, Method.class);
            return owner != null && method(owner.getName());
        }

        static void write(Resource resource, String detail)
        {
            XtextResource xtext = (XtextResource)resource;
            Global.tempLog("bsl-context-parameter", "resource=" + id(resource) + " ast=" + id(xtext.getParseResult())
                + " thread=" + Thread.currentThread().getName() + " " + detail);
        }

        static String id(Object object)
        {
            return Integer.toHexString(System.identityHashCode(object));
        }

        static String types(List<TypeItem> types)
        {
            return types == null ? "pending" : types.stream().map(McoreUtil::getTypeName).toList().toString();
        }

        static String bindings(StaticFeatureAccess access)
        {
            return access.getFeatureEntries().stream().map(entry -> {
                if (entry == null)
                    return "null";
                var target = (EObject)entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
                return (target == null ? "null" : target.eClass().getName() + "@" + id(target)
                    + (target.eIsProxy() ? ":proxy" : "")) + ":" + entry.getEnvironments();
            }).toList().toString();
        }

        static void cache(String phase, TypeQuery query, Object snapshot, long savedRevision, long currentRevision,
            ExpressionResolution resolution)
        {
            EObject object = query.expression();
            if (parameter(object))
                write(object.eResource(), "cache." + phase + " offset="
                    + (object instanceof Expression ? InteractiveTypes.position(object) : query.offset())
                    + " expression=" + id(object) + " environments=" + query.environments() + " cache=" + id(snapshot)
                    + " revision=" + savedRevision + " currentRevision=" + currentRevision
                    + " types=" + types(resolution == null ? null : resolution.types())
                    + (object instanceof StaticFeatureAccess access ? " bindings=" + bindings(access) : ""));
        }
    }

    private static ExpressionResolution readyExpressionResolution(EObject expression, Environments environments)
    {
        if (expression == null || expression.eResource() == null)
            return null;
        var snapshot = EXPRESSION_TYPES.ready(SharedExpressionTypes.class, expression.eResource(), SharedExpressionTypes.class);
        TypeQuery query = new TypeQuery(expression, environments);
        if (snapshot == null)
            ContextParameterTrace.cache("absent", query, null, -1, -1, null);
        return snapshot == null ? null : snapshot.ready(query);
    }

    static ExpressionResolution editorPropertyResolution(DynamicFeatureAccess access)
    {
        Environments environments = BslLiteralValues.memberValidationEnvironments(access);
        if (!(access.eResource() instanceof XtextResource resource))
            return new ExpressionResolution(List.of(), List.of());
        if (org.eclipse.swt.widgets.Display.getCurrent() != null)
        {
            ExpressionResolution ready = readyExpressionResolution(access, environments);
            return ready == null ? new ExpressionResolution(List.of(), List.of()) : ready;
        }
        if (!DynamicFeatureAccessComputerHook.isMethodAccess(access))
        {
            var documented = receiverColumnDocumentation(access.getSource(), editorExpressionTypes(access.getSource()));
            if (documented != null)
            {
                if (documented.obsolete(access.getName()))
                    return new ExpressionResolution(List.of(), List.of());
                List<String> names = documented.typesOf(access.getName());
                if (names != null)
                {
                    var source = documented.source();
                    ExpressionResolution nativeResolution = names.isEmpty()
                        ? nativeEditorPropertyResolution(access, resource, environments) : null;
                    List<TypeItem> types = nativeResolution == null ? documentedColumnTypes(access, source, names)
                        : nativeResolution.types();
                    Global.tempLog("bsl-documented-column-member", "module=" + resource.getURI()
                        + " member=" + access.getName() + " source=" + source + " declared=" + names
                        + " resolvedCount=" + types.size());
                    return new ExpressionResolution(types, nativeResolution == null ? List.of() : nativeResolution.properties(),
                        names, documented.definition(access.getName()));
                }
            }
        }
        return nativeEditorPropertyResolution(access, resource, environments);
    }

    private static ExpressionResolution nativeEditorPropertyResolution(DynamicFeatureAccess access, XtextResource resource,
        Environments environments)
    {
        InteractiveTypes active = INTERACTIVE_TYPES.get();
        var snapshot = EXPRESSION_TYPES.getOrCreate(SharedExpressionTypes.class, resource,
            () -> new SharedExpressionTypes(resource.getURI()));
        return snapshot.resolve(new TypeQuery(access, environments), access,
            active == null ? () -> Thread.currentThread().isInterrupted() : active.canceled, false);
    }

    static List<TypeItem> documentedColumnTypes(EObject context,
        DynamicFeatureAccessComputerHook.OpenConstructorLocation source, List<String> names)
    {
        if (names.isEmpty() || org.eclipse.swt.widgets.Display.getCurrent() != null)
            return List.of();
        Module module = moduleFromSourceUri(source.module(), context);
        Method method = module == null ? null : methodNamed(module, source.method());
        return method == null ? List.of() : names.stream()
            .map(name -> TypeOfBranchNarrowing.typeByName(method, name)).filter(Objects::nonNull).toList();
    }

    record RowColumn(String name, List<TypeItem> types, List<String> documentedTypes, PropertySourceTarget source)
    {
        List<String> displayTypes(XtextResource resource)
        {
            return documentedTypes == null || documentedTypes.isEmpty()
                ? BslExpectedTypePremiums.displayTypeNames(types, resource) : documentedTypes;
        }
    }

    record RowColumns(List<RowColumn> columns, Set<String> obsolete) {}

    static RowColumns readyRowColumns(Expression receiver, List<TypeItem> owners)
    {
        if (receiver == null || owners.isEmpty())
            return new RowColumns(List.of(), Set.of());
        var documentation = BslLiteralValues.withoutUndefined(owners).stream().allMatch(BslLiteralValues::isColumnRow)
            ? receiverColumnDocumentation(receiver, owners) : null;
        Environments environments = BslLiteralValues.memberValidationEnvironments(receiver);
        Map<String, List<Property>> columns = new java.util.LinkedHashMap<>();
        for (TypeItem owner : owners)
        {
            if (!(owner instanceof Type type) || type.eIsProxy() || type.getContextDef() == null
                || type.getContextDef().eIsProxy())
                continue;
            for (Property column : type.getContextDef().allProperties())
            {
                if (!(column instanceof DerivedProperty) || column.eIsProxy() || !valueRowColumn(column)
                    || !(column.isReadable() || column.isWritable()) || BslLiteralValues.isPropertyNameTemplate(column)
                    || column.environments() != null && !column.environments().containsAny(environments))
                    continue;
                String name = rowColumnName(column);
                if (documentation != null && (documentation.obsolete(column.getName()) || documentation.obsolete(name)))
                    continue;
                if (name != null && !name.isBlank())
                    columns.computeIfAbsent(name.toLowerCase(Locale.ROOT), ignored -> new ArrayList<>())
                        .add(DynamicFeatureAccessComputerHook.currentRowProperty(column, type, receiver.eResource()));
            }
        }
        List<RowColumn> result = new ArrayList<>();
        for (List<Property> variants : columns.values())
        {
            DocumentedReturnFields fields = new DocumentedReturnFields();
            List<TypeItem> types = new ArrayList<>();
            for (Property column : variants)
            {
                Property effective = DocumentedReturnFields.effectiveProperty(column, receiver);
                fields.record(column, effective, effective.getTypes());
                addMissing(types, effective.getTypes());
            }
            String name = rowColumnName(variants.get(0));
            result.add(new RowColumn(name, fields.applyTo(types, types),
                documentation == null ? null : documentation.typesOf(name),
                documentation == null ? null : documentation.definition(name)));
        }
        if (documentation == null)
            return new RowColumns(result, Set.of());
        documentation.types().forEach((name, types) -> {
            if (!columns.containsKey(name.toLowerCase(Locale.ROOT)))
                result.add(new RowColumn(name, List.of(), types, documentation.definition(name)));
        });
        return new RowColumns(result, documentation.obsolete().stream().filter(documentation::obsolete)
            .collect(java.util.stream.Collectors.toUnmodifiableSet()));
    }

    private static DynamicFeatureAccessComputerHook.DocumentedColumns receiverColumnDocumentation(Expression receiver,
        List<TypeItem> owners)
    {
        if (org.eclipse.swt.widgets.Display.getCurrent() != null || receiver == null
            || !(receiver.eResource() instanceof XtextResource resource))
            return null;
        List<TypeItem> alternatives = BslLiteralValues.withoutUndefined(owners);
        if (alternatives.isEmpty() || !(alternatives.stream().allMatch(BslLiteralValues::isColumnRow)
            || alternatives.stream().allMatch(BslLiteralValues::isColumnTable)))
            return null;
        var composition = DynamicFeatureAccessComputerHook.describeDynamicProperties(receiver, receiver, null, owners,
            resource, BslLiteralValues.memberValidationEnvironments(receiver));
        return composition == null || !composition.complete() ? null : composition.documentedColumns();
    }

    private static String rowColumnName(Property column)
    {
        String ru = column.getNameRu();
        return ru == null || ru.isBlank() ? column.getName() : ru;
    }

    private static List<TypeItem> sharedExpressionTypes(EObject expression, Environments environments,
        java.util.function.BooleanSupplier canceled, boolean wait)
    {
        InteractiveTypes active = INTERACTIVE_TYPES.get();
        return sharedExpressionTypes(expression, environments, canceled, wait, null, active != null && active.withoutNested);
    }

    private static List<TypeItem> sharedExpressionTypes(EObject expression, Environments environments,
        java.util.function.BooleanSupplier canceled, boolean wait, TypeCacheTiming timing, boolean withoutNested)
    {
        if (expression == null || !(expression.eResource() instanceof XtextResource resource))
            return List.of();
        InteractiveTypes active = INTERACTIVE_TYPES.get();
        if (active != null && active.sharedExpressionTypes)
            return active.expression(expression, environments, null, withoutNested);
        TypeQuery query = new TypeQuery(expression, environments, -1, withoutNested);
        long started = timing != null ? System.nanoTime() : 0;
        var snapshot = EXPRESSION_TYPES.getOrCreate(SharedExpressionTypes.class, resource,
            () -> new SharedExpressionTypes(resource.getURI()));
        if (timing != null)
            timing.snapshotNanos += System.nanoTime() - started;
        return snapshot.resolve(query, expression, canceled, wait, timing).types();
    }

    private record TypeQuery(EObject expression, Environments environments, int offset, boolean withoutNested)
    {
        TypeQuery(EObject expression, Environments environments, int offset)
        {
            this(expression, environments, offset, false);
        }

        TypeQuery(EObject expression, Environments environments)
        {
            this(expression, environments, -1, false);
        }

        TypeQuery
        {
            environments = environments == null ? Environments.ALL : environments;
        }
    }

    static final class ExpressionTypesPending extends RuntimeException
    {
        private static final long serialVersionUID = 1L;
    }

    /** Замеры верхнеуровневых обращений к кэшу внутри TypesChecker.checkTypes. */
    private static final class TypeCacheTiming
    {
        private static final String TOPIC = "bsl-value-type-cache";

        private final BslLiteralValues.TypeCacheMissProfile branches = new BslLiteralValues.TypeCacheMissProfile();
        private final String stage;
        private long lookupNanos;
        private int lookupCalls;
        private long snapshotNanos;
        private long immediateHitNanos;
        private long lockedHitNanos;
        private long waitNanos;
        private long prepareNanos;
        private long computeNanos;
        private long publishNanos;
        private int immediateHits;
        private int lockedHits;
        private int waits;
        private int computations;
        private int incompleteComputations;

        TypeCacheTiming(String stage)
        {
            this.stage = stage;
        }

        List<TypeItem> lookup(EObject expression, Environments environments,
            java.util.function.BooleanSupplier canceled)
        {
            return lookup(expression, environments, canceled, false);
        }

        List<TypeItem> lookup(EObject expression, Environments environments,
            java.util.function.BooleanSupplier canceled, boolean withoutNested)
        {
            long started = System.nanoTime();
            try
            {
                return sharedExpressionTypes(expression, environments, canceled, true, this, withoutNested);
            }
            finally
            {
                lookupNanos += System.nanoTime() - started;
                lookupCalls++;
            }
        }

        void computed(long nanos, boolean complete)
        {
            computeNanos += nanos;
            computations++;
            if (!complete)
                incompleteComputations++;
        }

        void log(String scope, boolean complete, boolean sameParse)
        {
            long hitNanos = immediateHitNanos + lockedHitNanos;
            long otherNanos = lookupNanos - snapshotNanos - hitNanos - waitNanos - prepareNanos - computeNanos - publishNanos;
            String header = scope + " stage=" + stage + " complete=" + complete + " sameParse=" + sameParse;
            Global.tempLog(TOPIC, header
                + " lookupCalls=" + lookupCalls + " lookupUs=" + lookupNanos / 1_000
                + " hitUs=" + hitNanos / 1_000 + " immediateHits=" + immediateHits
                + " immediateHitUs=" + immediateHitNanos / 1_000
                + " lockedHits=" + lockedHits + " lockedHitUs=" + lockedHitNanos / 1_000
                + " lockWaits=" + waits + " lockWaitUs=" + waitNanos / 1_000
                + " misses=" + computations + " incompleteMisses=" + incompleteComputations
                + " missComputeUs=" + computeNanos / 1_000 + " publishUs=" + publishNanos / 1_000
                + " snapshotUs=" + snapshotNanos / 1_000 + " prepareUs=" + prepareNanos / 1_000
                + " otherUs=" + otherNanos / 1_000);
            branches.log(header);
        }
    }

    /** Один вычислитель на снимок. UI читает только опубликованные результаты. */
    private static final class SharedExpressionTypes
    {
        private static final class ValidationAnswers
        {
            private final long revision;
            private final Map<NativeVariableQuery, NativeTypeAnswer> nativeTypes = new HashMap<>();

            ValidationAnswers(long revision)
            {
                this.revision = revision;
            }
        }

        private record Results(long revision, Map<TypeQuery, ExpressionResolution> values)
        {
            Results(long revision)
            {
                this(revision, new ConcurrentHashMap<>());
            }
        }

        private final java.util.concurrent.locks.ReentrantLock lock = new java.util.concurrent.locks.ReentrantLock();
        private final URI moduleUri;
        // Ресурс владеет кэшем. Слабый ключ освобождает данные и при прерванном проходе.
        private final Map<ValidationTypeRepeats, ValidationAnswers> validation = new WeakHashMap<>();
        private volatile Results results;
        private java.util.function.BooleanSupplier canceled = () -> false;
        private InteractiveTypes engine;

        SharedExpressionTypes(URI moduleUri)
        {
            this.moduleUri = moduleUri;
            results = new Results(FunctionReturnTypes.knownContextRevision(moduleUri));
        }

        synchronized ValidationAnswers validationAnswers(ValidationTypeRepeats pass)
        {
            long revision = FunctionReturnTypes.knownContextRevision(moduleUri);
            ValidationAnswers answers = validation.get(pass);
            if (answers == null || answers.revision != revision)
            {
                answers = new ValidationAnswers(revision);
                validation.put(pass, answers);
            }
            return answers;
        }

        synchronized void clearValidationAnswers(ValidationTypeRepeats pass)
        {
            validation.remove(pass);
        }

        ExpressionResolution ready(TypeQuery query)
        {
            Results snapshot = results;
            long revision = FunctionReturnTypes.knownContextRevision(moduleUri);
            ExpressionResolution resolution = snapshot.revision() == revision ? snapshot.values().get(query) : null;
            ContextParameterTrace.cache("read", query, snapshot, snapshot.revision(), revision, resolution);
            return resolution;
        }

        List<TypeItem> calculate(TypeQuery query, EObject context, java.util.function.BooleanSupplier requestCanceled,
            boolean wait)
        {
            return resolve(query, context, requestCanceled, wait).types();
        }

        ExpressionResolution resolve(TypeQuery query, EObject context,
            java.util.function.BooleanSupplier requestCanceled, boolean wait)
        {
            return resolve(query, context, requestCanceled, wait, null);
        }

        ExpressionResolution resolve(TypeQuery query, EObject context,
            java.util.function.BooleanSupplier requestCanceled, boolean wait, TypeCacheTiming timing)
        {
            if (requestCanceled.getAsBoolean())
                throw new org.eclipse.core.runtime.OperationCanceledException();
            long started = timing != null ? System.nanoTime() : 0;
            ExpressionResolution ready = ready(query);
            if (ready != null)
            {
                if (timing != null)
                {
                    timing.immediateHits++;
                    timing.immediateHitNanos += System.nanoTime() - started;
                }
                return ready;
            }
            if (!lock.tryLock())
            {
                if (!wait)
                    throw new ExpressionTypesPending();
                started = timing != null ? System.nanoTime() : 0;
                try
                {
                    while (!lock.tryLock(20, TimeUnit.MILLISECONDS))
                        if (requestCanceled.getAsBoolean())
                            throw new org.eclipse.core.runtime.OperationCanceledException();
                }
                catch (InterruptedException interrupted)
                {
                    Thread.currentThread().interrupt();
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                }
                finally
                {
                    if (timing != null)
                    {
                        timing.waits++;
                        timing.waitNanos += System.nanoTime() - started;
                    }
                }
            }
            InteractiveTypes previous = INTERACTIVE_TYPES.get();
            try
            {
                started = timing != null ? System.nanoTime() : 0;
                long revision = FunctionReturnTypes.knownContextRevision(moduleUri);
                if (results.revision() != revision)
                {
                    Results previousResults = results;
                    results = new Results(revision);
                    engine = null;
                    logLifecycle(context.eResource(), "reset-type-results", "reason=context-revision"
                        + " oldResults=" + ContextParameterTrace.id(previousResults)
                        + " oldRevision=" + previousResults.revision() + " cachedTypes=" + previousResults.values().size());
                }
                if (engine == null)
                {
                    engine = new InteractiveTypes(() -> canceled.getAsBoolean());
                    engine.sharedExpressionTypes = true;
                    engine.withReturnComposition = true;
                    engine.sharedResource = context.eResource();
                    if (BslNodeLookup.rootAst((XtextResource)context.eResource()) instanceof Module module)
                        engine.propertyCommentPass = new PropertyCommentPass(module);
                    logLifecycle(context.eResource(), "create-type-engine", "engine=" + ContextParameterTrace.id(engine));
                }
                if (timing != null)
                {
                    long prepared = System.nanoTime();
                    timing.prepareNanos += prepared - started;
                    started = prepared;
                }
                ready = results.values().get(query);
                ContextParameterTrace.cache("locked-read", query, results, results.revision(), revision, ready);
                if (ready != null)
                {
                    if (timing != null)
                    {
                        timing.lockedHits++;
                        timing.lockedHitNanos += System.nanoTime() - started;
                    }
                    return ready;
                }
                started = timing != null ? System.nanoTime() : 0;
                canceled = requestCanceled;
                INTERACTIVE_TYPES.set(engine);
                engine.completedSharedTypes = new HashMap<>();
                List<TypeItem> calculated = null;
                try
                {
                    calculated = timing != null
                        ? timing.branches.measure(() -> List.copyOf(calculateQuery(query, context)))
                        : List.copyOf(calculateQuery(query, context));
                }
                finally
                {
                    if (timing != null)
                        timing.computed(System.nanoTime() - started, calculated != null);
                }
                started = timing != null ? System.nanoTime() : 0;
                ExpressionResolution resolution = engine.completedSharedTypes.get(query);
                if (resolution == null)
                    resolution = new ExpressionResolution(calculated, List.of());
                if (InteractiveTypes.ready(context))
                {
                    results.values().putAll(engine.completedSharedTypes);
                    results.values().put(query, resolution);
                    if (ContextParameterTrace.module(context.eResource()))
                    {
                        for (var entry : engine.completedSharedTypes.entrySet())
                            ContextParameterTrace.cache("publish", entry.getKey(), results, results.revision(), revision,
                                entry.getValue());
                        if (!engine.completedSharedTypes.containsKey(query))
                            ContextParameterTrace.cache("publish", query, results, results.revision(), revision, resolution);
                    }
                }
                else
                    ContextParameterTrace.cache("unpublished", query, results, results.revision(), revision, resolution);
                if (timing != null)
                    timing.publishNanos += System.nanoTime() - started;
                return resolution;
            }
            catch (RuntimeException | LinkageError failure)
            {
                logLifecycle(context.eResource(), "reset-type-engine", "reason=calculation-failed"
                    + " exception=" + failure.getClass().getName() + " oldEngine=" + ContextParameterTrace.id(engine));
                engine = null;
                throw failure;
            }
            finally
            {
                if (engine != null)
                    engine.completedSharedTypes = null;
                if (previous == null)
                    INTERACTIVE_TYPES.remove();
                else
                    INTERACTIVE_TYPES.set(previous);
                canceled = () -> false;
                lock.unlock();
            }
        }

        private void logLifecycle(Resource resource, String event, String details)
        {
            var repeats = ValidationTypeRepeats.CURRENT.get();
            Global.tempLog("bsl-type-cache-lifecycle", "event=" + event + " module=" + moduleUri
                + " resource=" + ContextParameterTrace.id(resource)
                + " ast=" + ContextParameterTrace.id(resource instanceof XtextResource xtext ? xtext.getParseResult() : null)
                + " snapshot=" + ContextParameterTrace.id(this) + " results=" + ContextParameterTrace.id(results)
                + " revision=" + results.revision() + " check=" + (repeats != null ? repeats.check : null)
                + " thread=" + Thread.currentThread().getName() + " " + details);
        }

        private List<TypeItem> calculateQuery(TypeQuery query, EObject context)
        {
            if (query.expression() instanceof Variable variable)
                return engine.variable(variable, query.offset(), query.environments(), null);
            if (query.expression() instanceof Property property)
                return engine.propertyTypes(property, context, query.environments());
            return engine.expression(query.expression(), query.environments(), null, query.withoutNested());
        }
    }

    static boolean awaitCallingModuleTypesForMembers(URI method)
    {
        ExportedMemberTypesPreparation preparation = EXPORTED_MEMBER_TYPES.get();
        return preparation != null && preparation.pendingCallingModules.add(method);
    }

    static EObject formModuleForMemberDetails(EObject proxy, XtextResource context)
    {
        ExportedMemberTypesPreparation preparation = EXPORTED_MEMBER_TYPES.get();
        if (preparation == null)
            return ForeignModuleModel.resolveForHint(proxy, context);
        URI reference = EcoreUtil.getURI(proxy);
        URI uri = reference.trimFragment();
        XtextResource ready = preparation.modules.get(uri);
        if (ready == null)
            ready = ForeignModuleModel.peek(uri, context, false);
        if (ready == null && !preparation.prepared)
            preparation.modules.putIfAbsent(uri, null);
        EObject module = ready == null ? null : ready.getEObject(reference.fragment());
        return module != null ? module : proxy;
    }

    /** Загружает чужие модули между двумя фоновыми проходами, вне чтения модели редактора. */
    static final class ExportedMemberTypesPreparation implements AutoCloseable
    {
        private final Map<URI, XtextResource> modules = new java.util.LinkedHashMap<>();
        private final Map<URI, ExportedCompositionRequest> compositions = new LinkedHashMap<>();
        private final Set<URI> pendingCallingModules;
        private final Set<String> receiverTypes = new LinkedHashSet<>();
        private final ExportedMemberTypesPreparation previous = EXPORTED_MEMBER_TYPES.get();
        private boolean prepared;

        ExportedMemberTypesPreparation(Set<URI> pendingCallingModules)
        {
            this.pendingCallingModules = pendingCallingModules;
            EXPORTED_MEMBER_TYPES.set(this);
        }

        boolean hasSources()
        {
            return !modules.isEmpty() || !compositions.isEmpty();
        }

        void requestComposition(BslContextDefMethod target, Invocation call, Environments environments)
        {
            if (!prepared && !compositions.containsKey(target.getSourceUri()) && hasIndexedStructure(target, call))
                requestComposition(target.getSourceUri(), target.getName(), environments);
        }

        void requestComposition(URI source, String name, Environments environments)
        {
            var request = new ExportedCompositionRequest(name, environments);
            if (!prepared && !deferMissingStructureComposition(source, request))
                compositions.putIfAbsent(source, request);
        }

        List<String> receiverTypes()
        {
            return List.copyOf(receiverTypes);
        }

        void prepare(java.util.function.BooleanSupplier stale)
        {
            prepared = true;
            for (var entry : modules.entrySet())
            {
                if (stale.getAsBoolean())
                    return;
                URI uri = entry.getKey();
                try
                {
                    var prepared = measureDependency(uri, null, () ->
                    {
                        var file = measureDependencyPhase(DynamicPropertyPhase.DEPENDENCY_FILE,
                            () -> ForeignModuleModel.fileOf(uri));
                        return file == null ? null : Activator.prepareBslModule(uri, file, true);
                    });
                    if (prepared != null)
                        entry.setValue(prepared.resource());
                }
                catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
                {
                    throw canceled;
                }
                catch (RuntimeException | LinkageError ignored)
                {
                    // Остальные модули можно подготовить при недоступности одного из них.
                }
            }
            if (!compositions.isEmpty() && !stale.getAsBoolean())
                measureDynamicPropertyPhase(DynamicPropertyPhase.DEPENDENCY_EXPORT_INDEX, () ->
                {
                    BslLiteralValues.loadExportedMethodIndex();
                    return null;
                });
            for (var entry : compositions.entrySet())
            {
                if (stale.getAsBoolean())
                    return;
                var request = entry.getValue();
                measureDependency(entry.getKey(), request.name(),
                    () -> prepareExportedReturnComposition(entry.getKey(), request.name(), request.environments(), stale));
            }
        }

        private static boolean sharedReady(Module module, BslResource resource, URI uri)
        {
            return module != null && !module.eIsProxy() && resource != null && module.eResource() == resource
                && uri.equals(resource.getURI()) && resource.isLinkedBatch() && resource.isFullyInitialized()
                && resource.getParseResult() != null && resource.getParseResult().getRootASTElement() == module;
        }

        @Override
        public void close()
        {
            if (previous == null)
                EXPORTED_MEMBER_TYPES.remove();
            else
                EXPORTED_MEMBER_TYPES.set(previous);
        }
    }

    private record ExportedCompositionRequest(String name, Environments environments) {}

    /** Только фоновый запрос редактора. Обычные читатели типов эту область не открывают. */
    static InteractiveTypesScope interactiveTypes(java.util.function.BooleanSupplier canceled)
    {
        return interactiveTypes(canceled, false);
    }

    static InteractiveTypesScope interactiveTypes(java.util.function.BooleanSupplier canceled,
        boolean receiverOnly)
    {
        InteractiveTypes previous = INTERACTIVE_TYPES.get();
        InteractiveTypes current = previous != null && !receiverOnly ? previous : new InteractiveTypes(canceled);
        if (receiverOnly)
        {
            current.receiverOnly = true;
            ExportedMemberTypesPreparation preparation = EXPORTED_MEMBER_TYPES.get();
            if (preparation != null)
                preparation.receiverTypes.clear();
        }
        INTERACTIVE_TYPES.set(current);
        return new InteractiveTypesScope(previous);
    }

    static InteractiveTypesScope interactiveDetailsTypes(java.util.function.BooleanSupplier canceled)
    {
        InteractiveTypesScope scope = interactiveTypes(canceled, true);
        INTERACTIVE_TYPES.get().withReturnComposition = true;
        return scope;
    }

    /** Уточнения по промахам одного прохода используют одни планы методов и вычисленные типы. */
    static InteractiveTypesScope memberRefinementTypes(Expression access)
    {
        InteractiveTypes previous = INTERACTIVE_TYPES.get();
        BslResource resource = access.eResource() instanceof BslResource bsl ? bsl : null;
        var holder = resource == null ? null : resource.getContextHolder();
        if (previous != null || holder == null)
        {
            if (previous == null)
                INTERACTIVE_TYPES.set(new InteractiveTypes(() -> Thread.currentThread().isInterrupted()));
            return new InteractiveTypesScope(previous);
        }

        var pass = (MemberRefinements)holder.getContext()
            .computeIfAbsent(MemberRefinements.class, ignored -> new MemberRefinements());
        IParseResult parse = resource.getParseResult();
        var model = pass.workers.compute(Thread.currentThread().getId(), (thread, cached) ->
            cached != null && cached.resource() == resource && cached.parse() == parse ? cached
                : new MemberRefinements.Model(resource, parse,
                    new InteractiveTypes(() -> Thread.currentThread().isInterrupted())));
        INTERACTIVE_TYPES.set(model.types());
        return new InteractiveTypesScope(previous);
    }

    private static final class MemberRefinements
    {
        private record Model(BslResource resource, IParseResult parse, InteractiveTypes types) {}

        // Модель хранится только до завершения прохода. У каждого потока свой стек вычисления.
        private final Map<Long, Model> workers = new ConcurrentHashMap<>();
    }

    /** Получатель из той же модели, которую штатный процессор использует для построения контекста. */
    static void prepareMemberCompletionTypes(Expression receiver)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        if (current == null || !current.receiverOnly)
            return;
        ICompositeNode node = receiver != null ? NodeModelUtils.findActualNodeFor(receiver) : null;
        if (node == null)
            return;
        current.receiverEnvironments = BslLiteralValues.memberValidationEnvironments(receiver);
        current.receiver = receiver;
        current.receiverStart = node.getOffset();
        current.receiverEnd = node.getEndOffset();
        List<TypeItem> ready = readyMemberReceiver(current, null, "prepare");
        ExportedMemberTypesPreparation preparation = EXPORTED_MEMBER_TYPES.get();
        if (ready != null && preparation != null && receiver.eResource() instanceof XtextResource resource)
            preparation.receiverTypes.addAll(BslExpectedTypePremiums.displayTypeNames(ready, resource));
    }

    private static List<TypeItem> readyMemberReceiver(InteractiveTypes current, Environments requested, String source)
    {
        Expression receiver = current.receiver;
        Environments environments = current.receiverEnvironments;
        if (requested != null)
            environments = environments.intersect(requested);
        List<TypeItem> types = environments.isEmpty() ? null : readyExpressionTypes(receiver, environments);
        // Запись формы может заменить её производный контекст без изменения AST общего модуля.
        // Без контекста снимок коллекции не годится для подмены расчёта EDT.
        boolean staleFormItems = types != null && types.stream().anyMatch(item ->
        {
            if (!(item instanceof Type type) || type.eIsProxy())
                return false;
            String name = type.getName();
            return ("FormAllItems".equals(name) || "FormItems".equals(name)) && type.getContextDef() == null;
        });
        if (receiver.eResource() instanceof XtextResource resource)
            Global.tempLog("bsl-assist-ready-receiver", source + " resource=" + resource.getURI()
                + " ast=" + System.identityHashCode(resource.getParseResult()) + " offset=" + current.receiverStart
                + " requested=" + requested + " key=" + environments + " types="
                + (types == null ? "pending" : types.stream().map(McoreUtil::getTypeName).toList()));
        return staleFormItems ? null : types;
    }

    /** Последовательные проверки одной модели используют один вычислитель, без сохранения монитора проверки. */
    static final class InteractiveTypesSession
    {
        private final InteractiveTypes types;

        InteractiveTypesSession(Module module, java.util.function.BooleanSupplier canceled,
            java.util.function.Consumer<EObject> observe)
        {
            types = new InteractiveTypes(canceled);
            types.observe = observe;
            types.computingCallingModules = true;
            types.propertyCommentPass = new PropertyCommentPass(module);
        }

        InteractiveTypesScope open()
        {
            InteractiveTypes previous = INTERACTIVE_TYPES.get();
            INTERACTIVE_TYPES.set(types);
            return new InteractiveTypesScope(previous);
        }

    }

    static boolean interactiveTypesActive()
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        return current != null && current.nativeRead == 0;
    }

    static List<TypeItem> interactiveExpressionTypes(EObject object, Environments environments)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        if (current == null)
            return List.of();
        if (current.receiverOnly || org.eclipse.swt.widgets.Display.getCurrent() != null)
        {
            List<TypeItem> ready = object instanceof Expression expression ? readyExpressionTypes(expression, environments) : null;
            return ready == null ? List.of() : ready;
        }
        return sharedExpressionTypes(object, environments, current.canceled, current.computingCallingModules);
    }

    /**
     * Тип переменной для подсказки при наведении. Формальный параметр описан до тела метода,
     * поэтому в точке объявления состояние EDT ещё не знает о присваивании с боковым
     * комментарием внутри метода: берём последнее присваивание этого параметра.
     */
    static List<TypeItem> interactiveVariableTypes(Variable variable, int offset, Environments environments)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        return current != null && current.nativeRead == 0
            && variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam
                ? current.variableForHint(variable, offset, environments)
                : editorVariableTypes(variable, offset, environments);
    }

    static List<TypeItem> editorVariableTypes(Variable variable, int offset, Environments environments)
    {
        if (!(variable.eResource() instanceof XtextResource resource))
            return List.of();
        TypeQuery query = new TypeQuery(variable, environments, offset);
        if (org.eclipse.swt.widgets.Display.getCurrent() != null)
        {
            var snapshot = EXPRESSION_TYPES.ready(SharedExpressionTypes.class, resource, SharedExpressionTypes.class);
            ExpressionResolution resolution = snapshot == null ? null : snapshot.ready(query);
            return resolution == null ? List.of() : resolution.types();
        }
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        if (current != null && current.sharedExpressionTypes)
            return current.variable(variable, offset, query.environments(), null);
        var snapshot = EXPRESSION_TYPES.getOrCreate(SharedExpressionTypes.class, resource,
            () -> new SharedExpressionTypes(resource.getURI()));
        return snapshot.calculate(query, variable, current == null ? () -> Thread.currentThread().isInterrupted()
            : current.canceled, false);
    }

    /** Вызывается фоновым расчётом сведений о параметрах; UI читает только его готовый кэш. */
    static List<TypeItem> callingModuleParameterTypes(Method method, int index)
    {
        if (BslCallingModules.names(method).isEmpty())
            return List.of();
        try (var scope = interactiveTypes(() -> Thread.currentThread().isInterrupted()))
        {
            InteractiveTypes current = INTERACTIVE_TYPES.get();
            boolean previous = current.computingCallingModules;
            current.computingCallingModules = true;
            try
            {
                return current.incomingFromCallingModules(method, index,
                    method.environments() == null ? Environments.ALL : method.environments());
            }
            finally
            {
                current.computingCallingModules = previous;
            }
        }
    }

    /** Тип документированного поля — тот же ленивый переход по ссылке, что у выражения после точки. */
    static ExpressionResolution editorPropertyResolution(Property property, EObject context, Environments environments)
    {
        Property effective = DocumentedReturnFields.effectiveProperty(property, context);
        return new ExpressionResolution(interactivePropertyTypes(effective, context, environments), List.of(effective));
    }

    private static List<TypeItem> interactivePropertyTypes(Property effective, EObject context, Environments environments)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        if (!(context.eResource() instanceof XtextResource resource))
            return new ArrayList<>(effective.getTypes());
        TypeQuery query = new TypeQuery(effective, environments);
        if (org.eclipse.swt.widgets.Display.getCurrent() != null)
        {
            var snapshot = EXPRESSION_TYPES.ready(SharedExpressionTypes.class, resource, SharedExpressionTypes.class);
            ExpressionResolution ready = snapshot == null ? null : snapshot.ready(query);
            return ready == null ? List.of() : ready.types();
        }
        if (current != null && current.sharedExpressionTypes)
            return current.propertyTypes(effective, context, query.environments());
        var snapshot = EXPRESSION_TYPES.getOrCreate(SharedExpressionTypes.class, resource,
            () -> new SharedExpressionTypes(resource.getURI()));
        return snapshot.calculate(query, context, current == null ? () -> Thread.currentThread().isInterrupted()
            : current.canceled, false);
    }

    /** Члены вычисленного получателя без чтения/сброса закэшированных FeatureEntries обращения. */
    static List<EObject> interactiveDocumentationMembers(DynamicFeatureAccess access)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        if (current == null || current.nativeRead != 0)
            return List.of();
        Environments environments = BslLiteralValues.memberValidationEnvironments(access);
        ExpressionResolution resolution = readyExpressionResolution(access, environments);
        if (resolution != null && !resolution.properties().isEmpty())
            return new ArrayList<>(resolution.properties());
        List<TypeItem> owners = readyExpressionTypes(access.getSource(), environments);
        if (owners == null)
            return List.of();
        boolean invocation = access.eContainer() instanceof Invocation call && call.getMethodAccess() == access;
        return current.memberObjects(owners, access.getName(), access, invocation, environments);
    }

    static List<TypeItem> interactivePropertyMemberTypes(DynamicFeatureAccess access, List<TypeItem> owners,
        String name, Environments environments)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        return current == null ? List.of() : current.members(owners, name, access, false, environments);
    }

    static boolean interactiveMemberExists(DynamicFeatureAccess access, List<TypeItem> owners, Environments environments)
    {
        InteractiveTypes current = INTERACTIVE_TYPES.get();
        boolean invocation = access.eContainer() instanceof Invocation call && call.getMethodAccess() == access;
        return current != null && !current.memberObjects(owners, access.getName(), access, invocation, environments).isEmpty();
    }

    /** Повторные запросы полноты синтаксиса относятся к одному разбору в пределах проверки. */
    public static <T> T withStructureSyntaxCheckPass(XtextResource resource, java.util.function.BooleanSupplier canceled,
        java.util.function.Supplier<T> check)
    {
        long started = System.nanoTime();
        var previous = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        var pass = new ClosedStructureKeys.SyntaxCheckPass(resource);
        boolean finished = false;
        try
        {
            pass.measure(DynamicPropertyPhase.EXPORT_INDEX, () ->
            {
                BslLiteralValues.loadExportedMethodIndex();
                return null;
            });
            ClosedStructureKeys.SYNTAX_CHECK_PASS.set(pass);
            try (var external = new ExportedMemberTypesPreparation(new HashSet<>()))
            {
                T result;
                try (var types = interactiveTypes(canceled))
                {
                    result = pass.measure(DynamicPropertyPhase.FIRST_SCAN, check);
                }
                if (external.hasSources() && !canceled.getAsBoolean())
                {
                    pass.measure(DynamicPropertyPhase.PREPARE_DEPENDENCIES, () ->
                    {
                        external.prepare(canceled);
                        return null;
                    });
                    if (!canceled.getAsBoolean())
                    {
                        if (pass.editorPreparation != null)
                            pass.editorPreparation.clear();
                        try (var types = interactiveTypes(canceled))
                        {
                            result = pass.measure(DynamicPropertyPhase.SECOND_SCAN, check);
                        }
                    }
                }
                finished = result != null;
                return result;
            }
        }
        finally
        {
            long elapsed = System.nanoTime() - started;
            if (previous == null)
                ClosedStructureKeys.SYNTAX_CHECK_PASS.remove();
            else
                ClosedStructureKeys.SYNTAX_CHECK_PASS.set(previous);
            pass.log();
            boolean complete = finished && !canceled.getAsBoolean();
            pass.logPhases(elapsed, complete);
            var preparation = pass.editorPreparation;
            boolean waiting = complete && preparation != null && StructureCompositionPreparation.schedule(resource, preparation);
            Global.tempLog("bsl-structure-composition-recheck", "module=" + resource.getURI()
                + " complete=" + complete + " editor=" + (preparation != null)
                + " pending=" + preparation + " waiting=" + waiting);
            if (waiting)
                BslXtextDocumentHook.deferEditorValidationForStructureModels(resource);
        }
    }

    static boolean deferMissingStructureCompositionModel(URI source)
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        if (pass == null)
            return false;
        boolean defer = pass.structureRead != null && pass.editorPreparation != null
            && !source.equals(pass.resource.getURI());
        Global.tempLog("bsl-structure-composition-recheck", "module=" + pass.resource.getURI() + " missing=" + source
            + " readingComposition=" + (pass.structureRead != null) + " defer=" + defer);
        if (defer)
        {
            pass.editorPreparation.models.add(source);
            pass.editorPreparation.reads.add(pass.structureRead);
        }
        return defer;
    }

    private static boolean deferMissingStructureComposition(URI source, ExportedCompositionRequest request)
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        if (pass == null || pass.structureRead == null || pass.editorPreparation == null)
            return false;
        pass.editorPreparation.compositions.add(new StructureReturnRead(source, request));
        pass.editorPreparation.reads.add(pass.structureRead);
        return true;
    }

    private record StructureCompositionRead(WeakReference<Expression> expression, Environments environments) {}
    private record StructureReturnRead(URI source, ExportedCompositionRequest request) {}

    private static final class StructurePreparationNeeds
    {
        final Set<URI> models = new LinkedHashSet<>();
        final Set<StructureReturnRead> compositions = new LinkedHashSet<>();
        final Set<StructureCompositionRead> reads = new LinkedHashSet<>();

        boolean hasDependencies()
        {
            return !models.isEmpty() || !compositions.isEmpty();
        }

        void add(StructurePreparationNeeds other)
        {
            models.addAll(other.models);
            compositions.addAll(other.compositions);
            reads.addAll(other.reads);
        }

        void clear()
        {
            models.clear();
            compositions.clear();
            reads.clear();
        }

        @Override public String toString()
        {
            return "models=" + models + " compositions=" + compositions;
        }
    }

    /** Досчитывает только получателей, которым не хватило данных, без запуска проверки редактора между шагами. */
    private static final class StructureCompositionPreparation extends Job
    {
        private static final String LOG = "bsl-structure-composition-recheck"; //$NON-NLS-1$
        private static final Map<IXtextDocument, StructureCompositionPreparation> ACTIVE = new WeakHashMap<>();
        private static final Map<IXtextDocument, FinalCheck> FINAL_CHECKS = new WeakHashMap<>();

        private record FinalCheck(long stamp, WeakReference<IParseResult> parse) {}
        private static final Map<IXtextDocument, Long> FAILURE_NOTICES = new WeakHashMap<>();

        // Удерживаем подготовленные модели до постановки проверки, даже если их вытеснили из кэша.
        private record PreparedModel(XtextResource resource, long stamp) {}

        private final WeakReference<IXtextDocument> document;
        private final WeakReference<IParseResult> parse;
        private final WeakReference<Job> editorJob;
        private final URI module;
        private final long stamp;
        private final StructurePreparationNeeds queued = new StructurePreparationNeeds();

        /** Строка прогресса остаётся видимой, пока расчёт ждёт правило планировщика. */
        private final class WaitingProgress extends Job
        {
            private IStatus result;
            private IProgressMonitor progress;

            WaitingProgress()
            {
                super("Проверка"); //$NON-NLS-1$
            }

            @Override protected synchronized IStatus run(IProgressMonitor monitor)
            {
                if (result != null)
                    return result;
                progress = monitor;
                progress.beginTask(getName(), 100);
                progress.worked(90);
                return ASYNC_FINISH;
            }

            void finish(IStatus status)
            {
                IProgressMonitor monitor;
                synchronized (this)
                {
                    if (result != null)
                        return;
                    result = status;
                    monitor = progress;
                    progress = null;
                }
                if (!status.isOK())
                    StructureCompositionPreparation.this.cancel();
                if (monitor != null)
                {
                    monitor.done();
                    done(status);
                }
            }

            @Override protected void canceling()
            {
                finish(Status.CANCEL_STATUS);
            }
        }

        private StructureCompositionPreparation(IXtextDocument document, XtextResource resource, long stamp)
        {
            super("Комфорт: подготовка зависимостей состава структуры"); //$NON-NLS-1$
            this.document = new WeakReference<>(document);
            parse = new WeakReference<>(resource.getParseResult());
            editorJob = new WeakReference<>(Job.getJobManager().currentJob());
            module = resource.getURI();
            this.stamp = stamp;
            setSystem(true);
        }

        static boolean schedule(XtextResource resource, StructurePreparationNeeds needs)
        {
            IParseResult parse = resource.getParseResult();
            if (parse == null)
                return false;
            boolean hasDependencies = needs.hasDependencies();
            synchronized (ACTIVE)
            {
                if (!hasDependencies && ACTIVE.isEmpty() && FINAL_CHECKS.isEmpty())
                    return false;
            }
            for (IXtextDocument document : BslQueryResultTypes.openDocuments(resource.getURI()))
            {
                if (!(document instanceof IDocumentExtension4 stamped)
                    || Global.getField(document, "resource") != resource) //$NON-NLS-1$
                    continue;
                long stamp = stamped.getModificationStamp();
                if (stamp == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                    return false;
                StructureCompositionPreparation job;
                synchronized (ACTIVE)
                {
                    var finalCheck = FINAL_CHECKS.remove(document);
                    if (finalCheck != null && finalCheck.stamp() == stamp && finalCheck.parse().get() == parse)
                        return false;
                    var existing = ACTIVE.get(document);
                    if (existing != null && existing.stamp == stamp && existing.parse.get() == parse)
                    {
                        existing.queued.add(needs);
                        return true;
                    }
                    if (!hasDependencies)
                        return false;
                    job = new StructureCompositionPreparation(document, resource, stamp);
                    job.queued.add(needs);
                    ACTIVE.put(document, job);
                }
                job.scheduleWithProgress();
                return true;
            }
            if (hasDependencies)
                Global.tempLog(LOG, "chain no-editor module=" + resource.getURI());
            return false;
        }

        private void scheduleWithProgress()
        {
            var indicator = new WaitingProgress();
            BackgroundJobsStatusLineHook.editorValidationWaiting(indicator, editorJob.get(), module, stamp, indicator::finish);
            addJobChangeListener(new JobChangeAdapter()
            {
                @Override public void done(IJobChangeEvent event)
                {
                    removeJobChangeListener(this);
                    if (!event.getResult().isOK())
                        indicator.finish(event.getResult());
                }
            });
            indicator.schedule();
            schedule();
        }

        @Override protected IStatus run(IProgressMonitor monitor)
        {
            IXtextDocument editor = document.get();
            if (editor == null)
                return Status.CANCEL_STATUS;
            Map<URI, PreparedModel> models = new LinkedHashMap<>();
            Set<StructureReturnRead> compositions = new LinkedHashSet<>();
            StructurePreparationNeeds work = new StructurePreparationNeeds();
            var canceled = (java.util.function.BooleanSupplier) () -> monitor.isCanceled()
                || !isCurrent(editor);
            String outcome = "canceled";
            try
            {
                while (!canceled.getAsBoolean() && modelsCurrent(models))
                {
                    synchronized (ACTIVE)
                    {
                        work.add(queued);
                        queued.clear();
                    }
                    Global.tempLog(LOG, "chain prepare module=" + module + " " + work);
                    if (!prepareBatch(work, models, compositions, monitor, canceled))
                    {
                        if (canceled.getAsBoolean())
                            return Status.CANCEL_STATUS;
                        finishWithAvailableData();
                        outcome = "recheck-available-data";
                        return Status.OK_STATUS;
                    }
                    var next = ContentAssistSessionReloader.readOnlyPeekAst(editor,
                        resource -> probe(resource, work.reads, canceled));
                    if (next == null || canceled.getAsBoolean() || !modelsCurrent(models))
                        return Status.CANCEL_STATUS;
                    boolean ready;
                    synchronized (ACTIVE)
                    {
                        if (ACTIVE.get(editor) != this)
                            return Status.CANCEL_STATUS;
                        ready = !next.hasDependencies() && !queued.hasDependencies();
                        if (ready)
                        {
                            ACTIVE.remove(editor);
                            FAILURE_NOTICES.remove(editor);
                        }
                    }
                    if (ready)
                    {
                        if (canceled.getAsBoolean())
                            return Status.CANCEL_STATUS;
                        BackgroundJobsStatusLineHook.editorValidationReady(editorJob.get(), module, stamp);
                        ContentAssistSessionReloader.restartEditorValidation(editor);
                        outcome = "recheck";
                        return Status.OK_STATUS;
                    }
                    work.models.clear();
                    work.compositions.clear();
                    work.add(next);
                }
                return Status.CANCEL_STATUS;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException stopped)
            {
                return Status.CANCEL_STATUS;
            }
            catch (RuntimeException | LinkageError failure)
            {
                outcome = "failed";
                Global.tempLogException(LOG, "chain module=" + module, failure);
                return Status.CANCEL_STATUS;
            }
            finally
            {
                synchronized (ACTIVE)
                {
                    ACTIVE.remove(editor, this);
                }
                Global.tempLog(LOG, "chain finish module=" + module + " outcome=" + outcome
                    + " models=" + models.keySet() + " compositions=" + compositions);
                if (("unavailable".equals(outcome) || "failed".equals(outcome)) && !canceled.getAsBoolean())
                    notifyIncomplete(editor);
            }
        }

        private void notifyIncomplete(IXtextDocument editor)
        {
            var display = org.eclipse.swt.widgets.Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() ->
            {
                if (!isCurrent(editor))
                    return;
                synchronized (ACTIVE)
                {
                    if (ACTIVE.containsKey(editor) || Long.valueOf(stamp).equals(FAILURE_NOTICES.get(editor)))
                        return;
                    FAILURE_NOTICES.put(editor, stamp);
                }
                ToastNotification.show("Проверка модуля прервана",
                    "Не удалось подготовить зависимости. В редакторе сохранены прежние замечания.");
            });
        }

        private boolean isCurrent(IXtextDocument editor)
        {
            return module.equals(editor.getResourceURI()) && stamp == ((IDocumentExtension4)editor).getModificationStamp()
                && BslQueryResultTypes.openDocuments(module).contains(editor);
        }

        private void finishWithAvailableData()
        {
            Job checking = editorJob.get();
            AtomicBoolean requested = new AtomicBoolean();
            Runnable recheck = () ->
            {
                IXtextDocument editor = document.get();
                if (!requested.compareAndSet(false, true) || editor == null || !isCurrent(editor))
                    return;
                synchronized (ACTIVE)
                {
                    var current = ACTIVE.get(editor);
                    if (current != null && current != this)
                        return;
                    ACTIVE.remove(editor, this);
                    FINAL_CHECKS.put(editor, new FinalCheck(stamp, parse));
                }
                BackgroundJobsStatusLineHook.editorValidationReady(checking, module, stamp);
                ContentAssistSessionReloader.restartEditorValidation(editor);
            };
            if (checking != null && checking.getState() == Job.RUNNING)
            {
                var listener = new JobChangeAdapter()
                {
                    @Override public void done(IJobChangeEvent event)
                    {
                        checking.removeJobChangeListener(this);
                        recheck.run();
                    }
                };
                checking.addJobChangeListener(listener);
                if (checking.getState() == Job.RUNNING)
                    return;
                checking.removeJobChangeListener(listener);
            }
            recheck.run();
        }

        private static boolean modelsCurrent(Map<URI, PreparedModel> models)
        {
            for (var entry : models.entrySet())
            {
                var file = ForeignModuleModel.fileOf(entry.getKey());
                if (file == null || file.getModificationStamp() != entry.getValue().stamp())
                    return false;
            }
            return true;
        }

        private static boolean prepareBatch(StructurePreparationNeeds work, Map<URI, PreparedModel> models,
            Set<StructureReturnRead> compositions, IProgressMonitor monitor, java.util.function.BooleanSupplier canceled)
        {
            boolean progressed = false;
            var jobManager = Job.getJobManager();
            jobManager.beginRule(ForeignModuleModel.SERIAL, monitor);
            try
            {
                for (URI source : work.models)
                {
                    if (models.containsKey(source))
                        continue;
                    var file = ForeignModuleModel.fileOf(source);
                    if (file == null)
                        return false;
                    long stamp = file.getModificationStamp();
                    var prepared = Activator.prepareSharedBslModule(source, file, () ->
                    {
                        if (canceled.getAsBoolean() || stamp != file.getModificationStamp())
                            throw new org.eclipse.core.runtime.OperationCanceledException();
                    });
                    if (prepared.resource() == null || stamp != file.getModificationStamp())
                        return false;
                    models.put(source, new PreparedModel(prepared.resource(), stamp));
                    progressed = true;
                }
            }
            finally
            {
                jobManager.endRule(ForeignModuleModel.SERIAL);
            }
            for (var composition : work.compositions)
            {
                if (!compositions.add(composition))
                    continue;
                var request = composition.request();
                String result = prepareExportedReturnComposition(composition.source(), request.name(),
                    request.environments(), canceled);
                if (!"ready".equals(result))
                {
                    Global.tempLog(LOG, "chain composition source=" + composition.source() + " outcome=" + result);
                    return false;
                }
                progressed = true;
            }
            return progressed;
        }

        private StructurePreparationNeeds probe(XtextResource resource, Set<StructureCompositionRead> reads,
            java.util.function.BooleanSupplier canceled)
        {
            IParseResult expected = parse.get();
            if (resource == null || expected == null || resource.getParseResult() != expected || canceled.getAsBoolean())
                return null;
            var previous = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
            var pass = new ClosedStructureKeys.SyntaxCheckPass(resource, true);
            ClosedStructureKeys.SYNTAX_CHECK_PASS.set(pass);
            try (var external = new ExportedMemberTypesPreparation(new HashSet<>()); var types = interactiveTypes(canceled))
            {
                for (var read : reads)
                {
                    Expression owner = read.expression().get();
                    if (owner == null || owner.eResource() != resource || canceled.getAsBoolean())
                        return null;
                    pass.structureRead = read;
                    var ownerTypes = expressionTypes(owner, read.environments(), canceled);
                    structureKeyComposition(owner, ownerTypes == null ? List.of() : ownerTypes, read.environments());
                }
                pass.editorPreparation.models.addAll(external.modules.keySet());
                external.compositions.forEach((source, request) ->
                    pass.editorPreparation.compositions.add(new StructureReturnRead(source, request)));
                return pass.editorPreparation;
            }
            finally
            {
                if (previous == null)
                    ClosedStructureKeys.SYNTAX_CHECK_PASS.remove();
                else
                    ClosedStructureKeys.SYNTAX_CHECK_PASS.set(previous);
            }
        }
    }

    enum DynamicPropertyPhase
    {
        EXPORT_INDEX("exportIndex"), FIRST_SCAN("firstScan"), PREPARE_DEPENDENCIES("prepareDependencies"),
        SECOND_SCAN("secondScan"), EXPRESSION_TYPES("expressionTypes"), COMPOSITION("composition"),
        STRUCTURE_FLOW("structureFlow"), STRUCTURE_KEYS("structureKeys"), STRUCTURE_UNKNOWN_SOURCE("structureUnknownSource"),
        COLUMN_COMPOSITION("columnComposition"), COLUMN_UNKNOWN_SOURCE("columnUnknownSource"),
        COLUMN_ALIAS_INDEX("columnAliasIndex"), COLUMN_ALIAS_LOOKUP("columnAliasLookup"),
        INVOCATION_INDEX("invocationIndex"), SYNTAX("syntax"), DECLARED_MEMBERS("declaredMembers"),
        UNKNOWN_MEMBER_SCAN("unknownMemberScan"), UNKNOWN_MEMBER_CALLEES("unknownMemberCallees"),
        UNKNOWN_MEMBER_CALLERS("unknownMemberCallers"), UNKNOWN_MEMBER_RETURNS("unknownMemberReturns"),
        UNKNOWN_COLUMN_PROPERTY("unknownColumnProperty"), SOURCE_NODE_INDEX("sourceNodeIndex"),
        UNKNOWN_MEMBER_INDEX("unknownMemberIndex"),
        DEPENDENCY_EXPORT_INDEX("dependencyExportIndex"), DEPENDENCY_FILE("dependencyFile"),
        DEPENDENCY_MODEL_CACHE("dependencyModelCache"), DEPENDENCY_RESOURCE_SET("dependencyResourceSet"),
        DEPENDENCY_LOAD("dependencyLoad"), DEPENDENCY_LINK("dependencyLink"),
        DEPENDENCY_DERIVED_STATE("dependencyDerivedState"), DEPENDENCY_PUBLISH("dependencyPublish"),
        DEPENDENCY_MODEL_LOCK("dependencyModelLock"), DEPENDENCY_LIVE_RETURN("dependencyLiveReturn"),
        DEPENDENCY_RETURN_CACHE("dependencyReturnCache"), DEPENDENCY_SAVED_RETURN("dependencySavedReturn"),
        DEPENDENCY_RETURN_COMPOSITION("dependencyReturnComposition");

        private final String label;

        DynamicPropertyPhase(String label)
        {
            this.label = label;
        }
    }

    static <T> T measureDynamicPropertyPhase(DynamicPropertyPhase phase, java.util.function.Supplier<T> work)
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        return pass == null ? work.get() : pass.measure(phase, work);
    }

    private static <T> T measureDependency(URI source, String method, java.util.function.Supplier<T> work)
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        if (pass == null)
            return work.get();
        var previous = pass.dependency;
        var timing = new DependencyTiming();
        pass.dependency = timing;
        long started = System.nanoTime();
        String outcome = "failed";
        try
        {
            T value = work.get();
            if (value instanceof Activator.PreparedBslModule model)
                outcome = model.source() + (model.resource() == null ? ":unavailable" : ":ready");
            else
                outcome = value instanceof String status ? status : "unavailable";
            return value;
        }
        catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            outcome = "canceled";
            throw canceled;
        }
        finally
        {
            long elapsed = System.nanoTime() - started;
            pass.dependency = previous;
            timing.log(pass.resource.getURI(), source, method, outcome, elapsed);
        }
    }

    static <T> T measureDependencyPhase(DynamicPropertyPhase phase, java.util.function.Supplier<T> work)
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        return pass == null || pass.dependency == null ? work.get() : pass.measure(phase, work);
    }

    static long dependencyWaitStarted()
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        return pass == null || pass.dependency == null ? 0 : System.nanoTime();
    }

    static void recordDependencyModelWait(long started)
    {
        if (started != 0)
            ClosedStructureKeys.SYNTAX_CHECK_PASS.get().recordPhase(DynamicPropertyPhase.DEPENDENCY_MODEL_LOCK,
                System.nanoTime() - started);
    }

    private static final class DependencyTiming
    {
        private final long[] nanos = new long[DynamicPropertyPhase.values().length];
        private final int[] calls = new int[nanos.length];
        private final List<URI> forwarded = new ArrayList<>();
        private int returnReadHits;
        private int returnReadMisses;

        private void log(URI consumer, URI source, String method, String outcome, long elapsed)
        {
            var line = new StringBuilder("module=").append(consumer).append(" source=").append(source)
                .append(" method=").append(method == null ? "-" : method).append(" outcome=").append(outcome)
                .append(" totalUs=").append(elapsed / 1_000).append(" forwarded=").append(forwarded)
                .append(" returnReadHits=").append(returnReadHits).append(" returnReadMisses=").append(returnReadMisses);
            long measured = 0;
            for (DynamicPropertyPhase phase : DynamicPropertyPhase.values())
            {
                int index = phase.ordinal();
                if (calls[index] == 0)
                    continue;
                measured += nanos[index];
                line.append(' ').append(phase.label).append("Us=").append(nanos[index] / 1_000)
                    .append(' ').append(phase.label).append("Calls=").append(calls[index]);
            }
            Global.tempLog("bsl-unknown-dynamic-property-dependencies",
                line.append(" otherUs=").append((elapsed - measured) / 1_000).toString());
        }
    }

    /** Индексы по исходному AST живут в пределах проверки, включая повтор после подготовки зависимостей. */
    static BslLiteralValues.Pass structureSyntaxSourceIndex(EObject scope)
    {
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        return pass != null && scope.eResource() == pass.resource && pass.parse == pass.resource.getParseResult()
            ? pass.sourceIndex : null;
    }

    static boolean dynamicPropertyCheckActive()
    {
        return ClosedStructureKeys.SYNTAX_CHECK_PASS.get() != null;
    }

    /** Полный состав ключей структуры в точке чтения, если он установлен. */
    static StructureKeyComposition structureKeyComposition(Expression owner, List<TypeItem> ownerTypes,
        Environments environments)
    {
        if (owner == null)
            return null;
        var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
        var previousRead = pass == null ? null : pass.structureRead;
        if (pass != null && previousRead == null)
            pass.structureRead = new StructureCompositionRead(new WeakReference<>(owner), environments);
        try
        {
            boolean needsStoredValueProof = false;
            boolean hasOtherTypes = false;
            List<TypeItem> structureTypes = new ArrayList<>();
            for (TypeItem item : ownerTypes)
            {
                var alternatives = item instanceof TypeSet set ? set.types(owner) : List.of(item);
                if (alternatives.isEmpty())
                    return null;
                for (TypeItem type : alternatives)
                {
                    if (hasStructureKeys(type))
                        structureTypes.add(type);
                    else if ("Arbitrary".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
                        needsStoredValueProof = true;
                    else if (!"Undefined".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
                        hasOtherTypes = true;
                }
            }
            if (!ownerTypes.isEmpty() && structureTypes.isEmpty())
            {
                if (owner instanceof DynamicFeatureAccess property)
                    ClosedStructureKeys.traceDocumentedProperty(property,
                        () -> "stage=no-structure-type types=" + ownerTypes.stream().map(McoreUtil::getTypeName).toList());
                return null;
            }
            try (var scope = INTERACTIVE_TYPES.get() == null && owner.eResource() instanceof BslResource resource
                && resource.getContextHolder() != null ? memberRefinementTypes(owner) : null)
            {
                StructureKeyComposition composition = ClosedStructureKeys.compositionAtRead(owner, environments, 0);
                if (composition == null && !structureTypes.isEmpty() && !needsStoredValueProof
                    && owner instanceof DynamicFeatureAccess property)
                    composition = ClosedStructureKeys.documentedPropertyComposition(property, structureTypes, environments, 0);
                if (pass != null && owner instanceof DynamicFeatureAccess property)
                    Global.tempLog("bsl-structure-composition-recheck", "module=" + pass.resource.getURI()
                        + " property=" + property.getName() + " stage=receiver-composition"
                        + " types=" + ownerTypes.stream().map(McoreUtil::getTypeName).toList()
                        + " needsStoredValueProof=" + needsStoredValueProof + " hasOtherTypes=" + hasOtherTypes
                        + " compositionComplete=" + (composition == null ? null : composition.complete())
                        + " fromStoredValue=" + (composition != null && composition.storedValue()));
                if (hasOtherTypes && (composition == null || !composition.documentedAssignment()))
                    return null;
                if (needsStoredValueProof && composition != null && !composition.storedValue())
                    composition = null;
                return composition;
            }
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
        finally
        {
            if (pass != null)
                pass.structureRead = previousRead;
        }
    }

    record DocumentedStructureReturn(List<String> names, boolean open)
    {
        static DocumentedStructureReturn from(BslDocumentationComment comment)
        {
            var returned = comment == null ? null : comment.getReturnSection();
            if (returned == null)
                return new DocumentedStructureReturn(List.of(), false);
            var definition = OpenReturnKind.STRUCTURE.returnType(comment);
            List<String> names = definition == null ? List.of() : definition.getFieldDefinitionExtension().stream()
                .filter(field -> !OpenReturnKind.isOpenField(field)).map(field -> field.getName()).toList();
            boolean open = returned.getReturnTypes().stream().flatMap(section -> section.getTypeDefinitions().stream())
                .flatMap(type -> type.getFieldDefinitionExtension().stream()).anyMatch(OpenReturnKind::isOpenField);
            return new DocumentedStructureReturn(names, open);
        }

        StructureKeyComposition apply(StructureKeyComposition composition)
        {
            if (names.isEmpty())
                return open ? composition.withCompleteness(false) : composition;
            Set<String> keys = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            keys.addAll(composition.keys());
            keys.addAll(names);
            return new StructureKeyComposition(composition.type(), keys, composition.children(), composition.borrowed(),
                composition.mapValue(), composition.propertyValue(), composition.documentedAssignment(),
                composition.complete() && !open, composition.constructor());
        }
    }

    /** Известные ключи структуры и признак полноты их списка. */
    record StructureKeyComposition(TypeItem type, Set<String> keys, Map<String, StructureKeyComposition> children,
        boolean borrowed, boolean mapValue, boolean propertyValue, boolean documentedAssignment, boolean complete,
        Function constructor)
    {
        StructureKeyComposition
        {
            keys = java.util.Collections.unmodifiableSet(keys);
            children = java.util.Collections.unmodifiableMap(children);
        }

        StructureKeyComposition(TypeItem type, Set<String> keys)
        {
            this(type, keys, Map.of(), false);
        }

        StructureKeyComposition(TypeItem type, Set<String> keys, Map<String, StructureKeyComposition> children,
            boolean borrowed)
        {
            this(type, keys, children, borrowed, false, false, false, true);
        }

        StructureKeyComposition(TypeItem type, Set<String> keys, Map<String, StructureKeyComposition> children,
            boolean borrowed, boolean mapValue, boolean propertyValue, boolean documentedAssignment, boolean complete)
        {
            this(type, keys, children, borrowed, mapValue, propertyValue, documentedAssignment, complete, null);
        }

        private StructureKeyComposition asModuleVariable()
        {
            return new StructureKeyComposition(type, keys, children, true, mapValue, propertyValue, documentedAssignment,
                complete, constructor);
        }

        private StructureKeyComposition withCompleteness(boolean complete)
        {
            return this.complete == complete ? this
                : new StructureKeyComposition(type, keys, children, borrowed, mapValue, propertyValue, documentedAssignment,
                    complete, constructor);
        }

        boolean storedValue()
        {
            return mapValue || propertyValue;
        }

        /** Состав установлен для результата чтения, даже если исходный получатель имеет тип «Произвольный». */
        boolean independentOfReceiver()
        {
            return storedValue() || documentedAssignment;
        }

        byte[] export(Environments environments)
        {
            var bytes = new ByteArrayOutputStream();
            try (var out = new DataOutputStream(bytes))
            {
                var available = environments.toArray();
                out.writeByte(available.length);
                for (var environment : available)
                    out.writeUTF(environment.name());
                write(out);
                return bytes.toByteArray();
            }
            catch (IOException failure)
            {
                return null;
            }
        }

        private void write(DataOutputStream out) throws IOException
        {
            String name = type == null ? null : McoreUtil.getTypeName(type);
            if (name == null)
                throw new IOException("Missing structure type"); //$NON-NLS-1$
            out.writeUTF(name);
            out.writeBoolean(complete);
            out.writeBoolean(borrowed);
            out.writeBoolean(mapValue);
            out.writeBoolean(propertyValue);
            out.writeBoolean(documentedAssignment);
            out.writeInt(keys.size());
            for (String key : keys)
            {
                out.writeUTF(key);
                StructureKeyComposition child = children.get(key);
                out.writeBoolean(child != null);
                if (child != null)
                    child.write(out);
            }
        }

        static StructureKeyComposition importComposition(byte[] data, EObject context, Environments environments)
        {
            try (var in = new DataInputStream(new ByteArrayInputStream(data)))
            {
                var available = new com._1c.g5.v8.dt.mcore.util.Environment[in.readUnsignedByte()];
                for (int i = 0; i < available.length; i++)
                    available[i] = com._1c.g5.v8.dt.mcore.util.Environment.valueOf(in.readUTF());
                return new Environments(available).containsAll(environments) ? read(in, context, 0) : null;
            }
            catch (IOException | IllegalArgumentException failure)
            {
                return null;
            }
        }

        private static StructureKeyComposition read(DataInputStream in, EObject context, int depth) throws IOException
        {
            if (depth >= ClosedStructureKeys.MAX_COMPOSITION_DEPTH)
                throw new IOException("Excessive structure depth"); //$NON-NLS-1$
            String name = in.readUTF();
            TypeItem type = platformType(context, name);
            if (type == null)
                throw new IOException(name);
            boolean complete = in.readBoolean();
            boolean borrowed = in.readBoolean();
            boolean mapValue = in.readBoolean();
            boolean propertyValue = in.readBoolean();
            boolean documentedAssignment = in.readBoolean();
            Set<String> keys = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            Map<String, StructureKeyComposition> children = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            int count = in.readInt();
            if (count < 0 || count > in.available() / 3)
                throw new IOException("Invalid key count"); //$NON-NLS-1$
            for (int i = 0; i < count; i++)
            {
                String key = in.readUTF();
                keys.add(key);
                if (in.readBoolean())
                    children.put(key, read(in, context, depth + 1));
            }
            return new StructureKeyComposition(type, keys, children, borrowed, mapValue, propertyValue,
                documentedAssignment, complete);
        }

        private StructureKeyComposition withoutChildren()
        {
            return children.isEmpty() ? this
                : new StructureKeyComposition(type, keys, Map.of(), borrowed, mapValue, propertyValue, documentedAssignment,
                    complete, constructor);
        }

        private StructureKeyComposition updateKey(String key, boolean present, StructureKeyComposition child)
        {
            Set<String> updatedKeys = keys;
            if (keys.contains(key) != present)
            {
                updatedKeys = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                updatedKeys.addAll(keys);
                if (present)
                    updatedKeys.add(key);
                else
                    updatedKeys.remove(key);
            }
            Map<String, StructureKeyComposition> updatedChildren = children;
            if (children.get(key) != child)
            {
                updatedChildren = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                updatedChildren.putAll(children);
                if (child == null)
                    updatedChildren.remove(key);
                else
                    updatedChildren.put(key, child);
            }
            return updatedKeys == keys && updatedChildren == children ? this
                : new StructureKeyComposition(type, updatedKeys, updatedChildren, borrowed, mapValue, propertyValue,
                    documentedAssignment, complete, constructor);
        }
    }

    static boolean hasStructureKeys(TypeItem item)
    {
        String name = item == null ? null : McoreUtil.getTypeName(item);
        return "Structure".equals(name) || "FixedStructure".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    record ExportedReturnLink(URI source, String name, Environments environments, boolean open)
    {
        private static final int MARKER = 255;

        byte[] export()
        {
            try (var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes))
            {
                out.writeByte(MARKER);
                out.writeUTF(source.toString());
                out.writeUTF(name);
                out.writeBoolean(open);
                var available = environments.toArray();
                out.writeByte(available.length);
                for (var environment : available)
                    out.writeUTF(environment.name());
                return bytes.toByteArray();
            }
            catch (IOException failure)
            {
                return null;
            }
        }

        static ExportedReturnLink read(byte[] data, Environments requested)
        {
            if (data == null || data.length == 0 || Byte.toUnsignedInt(data[0]) != MARKER)
                return null;
            try (var in = new DataInputStream(new ByteArrayInputStream(data, 1, data.length - 1)))
            {
                URI source = URI.createURI(in.readUTF());
                String name = in.readUTF();
                boolean open = in.readBoolean();
                var available = new com._1c.g5.v8.dt.mcore.util.Environment[in.readUnsignedByte()];
                for (int i = 0; i < available.length; i++)
                    available[i] = com._1c.g5.v8.dt.mcore.util.Environment.valueOf(in.readUTF());
                var environments = new Environments(available);
                return environments.containsAll(requested) && ForeignModuleModel.isBslResource(source)
                    && source.hasFragment() && !name.isEmpty()
                        ? new ExportedReturnLink(source, name, environments, open) : null;
            }
            catch (IOException | IllegalArgumentException failure)
            {
                return null;
            }
        }

        StructureKeyComposition apply(StructureKeyComposition composition)
        {
            return open && composition != null ? composition.withCompleteness(false) : composition;
        }
    }

    static byte[] exportedReturnData(Function function, List<?> types)
    {
        Environments environments = function.environments();
        if (!(function.eResource() instanceof BslResource resource) || environments == null || environments.isEmpty()
            || types.stream().anyMatch(type -> !(type instanceof TypeItem item)
                || !hasStructureKeys(item) && !"Undefined".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
            || !ClosedStructureKeys.hasCompleteSyntax(function, resource))
            return null;
        try (var scope = suspendInteractiveTypes())
        {
            var link = forwardedExportedReturn(function, environments);
            if (link != null)
                return link.export();
            var previous = ClosedStructureKeys.PUBLISHING_RETURN.get();
            var publishing = new ClosedStructureKeys.PublishingReturn(resource);
            ClosedStructureKeys.PUBLISHING_RETURN.set(publishing);
            try
            {
                var composition = ClosedStructureKeys.returnedComposition(function, environments, 0);
                return composition == null ? null : composition.export(environments);
            }
            finally
            {
                if (previous == null)
                    ClosedStructureKeys.PUBLISHING_RETURN.remove();
                else
                    ClosedStructureKeys.PUBLISHING_RETURN.set(previous);
                var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
                if (pass != null && pass.dependency != null)
                {
                    pass.dependency.returnReadHits += publishing.hits;
                    pass.dependency.returnReadMisses += publishing.misses;
                }
            }
        }
    }

    /** У прямого возврата состав принадлежит вызываемой функции и проверяется по её текущей версии. */
    private static ExportedReturnLink forwardedExportedReturn(Function function, Environments environments)
    {
        if (function.getStatements().size() != 1
            || !(function.getStatements().get(0) instanceof ReturnStatement returned)
            || !(returned.getExpression() instanceof Invocation call)
            || !ClosedStructureKeys.coversRead(call, environments))
            return null;
        URI caller = function.eResource().getURI();
        BslContextDefMethod target = null;
        Environments remaining = new Environments(environments.toArray());
        for (FeatureEntry entry : resolvedEntries(call.getMethodAccess()))
        {
            Environments available = entry.getEnvironments();
            if (available == null)
                return null;
            if (!available.containsAny(environments))
                continue;
            if (!(entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof BslContextDefMethod method)
                || method.eIsProxy() || !method.isRetVal() || !ForeignModuleModel.isBslResource(method.getSourceUri())
                || !method.getSourceUri().hasFragment() || method.getName() == null
                || method.getSourceUri().trimFragment().equals(caller)
                || target != null && (!target.getSourceUri().equals(method.getSourceUri())
                    || !target.getName().equalsIgnoreCase(method.getName())))
                return null;
            target = method;
            remaining = remaining.remove(available);
        }
        if (target == null || !remaining.isEmpty())
            return null;
        var module = EcoreUtil2.getContainerOfType(function, Module.class);
        return new ExportedReturnLink(target.getSourceUri(), target.getName(), environments,
            ClosedStructureKeys.openDocumentedReturn(function, module));
    }

    private static boolean hasIndexedStructure(BslContextDefMethod target, Invocation call)
    {
        URI source = target.getSourceUri();
        if (!ForeignModuleModel.isBslResource(source) || !source.hasFragment() || target.getName() == null
            || BslInvocationTypeRules.mayReturnComputedStructure(call)
            || !(call.eResource() instanceof XtextResource resource))
            return false;
        var services = resource.getResourceServiceProvider();
        var provider = services == null ? null
            : services.get(com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider.class);
        var types = provider == null ? target.getRetValType() : provider.getMethodType(target);
        return types != null && types.stream().anyMatch(item ->
            ForeignModuleModel.resolveForHint(item, resource) instanceof Type structure && hasStructureKeys(structure)
                && structure.getContextDef() != null && !structure.getContextDef().eIsProxy()
                && structure.getContextDef().allProperties().stream()
                    .anyMatch(property -> !BslLiteralValues.isPropertyNameTemplate(property)));
    }

    private static String prepareExportedReturnComposition(URI source, String name, Environments environments,
        java.util.function.BooleanSupplier stale)
    {
        if (Activator.isPreparingBslModule() || org.eclipse.swt.widgets.Display.getCurrent() != null)
            return "skipped";
        Set<URI> visited = new HashSet<>();
        while (visited.size() < ClosedStructureKeys.MAX_COMPOSITION_DEPTH && visited.add(source) && !stale.getAsBoolean())
        {
            URI target = source;
            String method = name;
            if (BslModuleVersion.readySavedFile(source.trimFragment()) == null)
                measureDependencyPhase(DynamicPropertyPhase.DEPENDENCY_LIVE_RETURN, () ->
                {
                    BslDocCommentComputedTypes.prepareLiveExportedCompositions(Set.of(target), stale::getAsBoolean);
                    return null;
                });
            byte[] data = measureDependencyPhase(DynamicPropertyPhase.DEPENDENCY_RETURN_CACHE,
                () -> BslDocCommentComputedTypes.cachedExportedReturnData(target, method));
            if (data == null)
                data = measureDependencyPhase(DynamicPropertyPhase.DEPENDENCY_SAVED_RETURN,
                    () -> prepareSavedExportedReturnData(target, method, environments));
            var link = ExportedReturnLink.read(data, environments);
            if (link == null)
                return data == null ? "unavailable" : "ready";
            source = link.source();
            name = link.name();
            var pass = ClosedStructureKeys.SYNTAX_CHECK_PASS.get();
            if (pass != null && pass.dependency != null)
                pass.dependency.forwarded.add(source);
        }
        return stale.getAsBoolean() ? "canceled" : "chain-stopped";
    }

    private static byte[] prepareSavedExportedReturnData(URI source, String name, Environments environments)
    {
        URI module = source.trimFragment();
        var file = ForeignModuleModel.fileOf(module);
        String version = file == null ? null : BslModuleVersion.readySavedFile(module);
        if (version == null)
            return null;
        BslNodeLookup.checkCanceled();
        // Запись могла появиться после того, как фоновая подсказка обнаружила промах.
        byte[] stored = BslLiteralValues.cachedExportedReturnComposition(source, name, version);
        if (stored != null)
            return stored;
        var prepared = ForeignModuleModel.read(module, file, null, model ->
        {
            if (!(model instanceof XtextResource xtext) || !version.equals(BslModuleVersion.ofModel(xtext))
                || !(BslNodeLookup.rootAst(model) instanceof Module root))
                return null;
            for (Method method : root.allMethods())
            {
                if (!(method instanceof Function function) || !method.isExport()
                    || !name.equalsIgnoreCase(method.getName()) || !source.equals(EcoreUtil.getURI(method))
                    || function.environments() == null || !function.environments().containsAll(environments))
                    continue;
                List<?> normalReturn = BslDocCommentComputedTypes.readyNormalReturnTypes(function);
                if (normalReturn == null || normalReturn.isEmpty())
                    return null;
                byte[] data = measureDependencyPhase(DynamicPropertyPhase.DEPENDENCY_RETURN_COMPOSITION,
                    () -> exportedReturnData(function, normalReturn));
                if (data == null || !version.equals(BslModuleVersion.readySavedFile(module)))
                    return null;
                BslLiteralValues.rememberExportedReturnComposition(source, name, version, data);
                return data;
            }
            return null;
        });
        return version.equals(BslModuleVersion.readySavedFile(module)) ? prepared.value() : null;
    }

    private static boolean possiblyStructureValue(TypeItem type)
    {
        String name = type == null ? null : McoreUtil.getTypeName(type);
        return hasStructureKeys(type) || "Arbitrary".equals(name) || "Undefined".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Имена из тех же предшествующих вставок, которые уточняют тип получателя в автодополнении. */
    static Set<String> reachingStructureKeys(Expression expression, Environments environments)
    {
        if (!(expression instanceof StaticFeatureAccess access))
            return Set.of();
        Variable variable = sourceVariable(access);
        return variable == null || variable.eIsProxy() ? Set.of()
            : ClosedStructureKeys.reachingInsertions(access, variable, environments).keySet();
    }

    static Map<Method, byte[]> indexStructureStrictness(Module module, java.util.function.BooleanSupplier canceled)
    {
        return new ClosedStructureKeys.ParameterEffects(module, canceled).index();
    }

    private static final class ClosedStructureKeys
    {
        private static final ThreadLocal<PublishingReturn> PUBLISHING_RETURN = new ThreadLocal<>();
        private static final int MAX_PREFIX_NODES = 256;
        private static final int MAX_CONTROL_FLOW_NODES = 1_024;
        private static final int MAX_LOCAL_CALL_DEPTH = 3;
        private static final int MAX_COMPOSITION_DEPTH = 32;

        // Состояние переменной между операторами. null означает неизвестный состав.
        private static final StructureKeyComposition UNDEFINED_VALUE = new StructureKeyComposition(null, Set.of());

        private final Module module;
        private final Environments environments;
        private final Variable moduleVariable;
        private final Statement readControl;
        private final Statement completionRead;
        private final Map<String, Invocation> insertions;
        private int maxNodes = MAX_PREFIX_NODES;
        private int budget;
        private Set<String> localMethodNames;

        /** Один расчёт экспорта, без контекстов вызова и без переноса результатов между версиями AST. */
        private static final class PublishingReturn
        {
            private record ReadKey(EObject source, Environments environments, int depth) {}

            private final BslResource resource;
            private final Map<ReadKey, StructureKeyComposition> reads = new java.util.HashMap<>();
            private int hits;
            private int misses;

            PublishingReturn(BslResource resource)
            {
                this.resource = resource;
            }

            StructureKeyComposition composition(EObject source, Environments environments, int depth,
                java.util.function.Supplier<StructureKeyComposition> compute)
            {
                var key = new ReadKey(source, environments, depth);
                StructureKeyComposition known = reads.get(key);
                if (known != null || reads.containsKey(key))
                {
                    hits++;
                    return known;
                }
                misses++;
                StructureKeyComposition result = compute.get();
                reads.put(key, result);
                return result;
            }
        }

        private ClosedStructureKeys(Module module, Environments environments, Variable moduleVariable, Statement readControl,
            Statement completionRead, Map<String, Invocation> insertions)
        {
            this.module = module;
            this.environments = environments;
            this.moduleVariable = moduleVariable;
            this.readControl = readControl;
            this.completionRead = completionRead;
            this.insertions = insertions;
            budget = maxNodes;
        }

        static StructureKeyComposition compositionAtRead(Expression source, Environments environments, int depth)
        {
            if (source == null || depth > MAX_COMPOSITION_DEPTH || !(source.eResource() instanceof BslResource resource))
                return null;
            InteractiveTypes current = INTERACTIVE_TYPES.get();
            PublishingReturn publishing = PUBLISHING_RETURN.get();
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_COMPOSITION,
                () -> current != null && current.nativeRead == 0 ? current.composition(source, environments, depth)
                    : publishing != null && publishing.resource == resource
                        ? publishing.composition(source, environments, depth,
                            () -> computeAtRead(source, resource, environments, depth))
                        : computeAtRead(source, resource, environments, depth));
        }

        private static StructureKeyComposition computeAtRead(Expression source, BslResource resource,
            Environments environments, int depth)
        {
            var work = ValidationTypeRepeats.startWork(ValidationTypeRepeats.WorkPhase.COMPOSITION,
                source, null, environments, depth);
            try
            {
                return resolveAtRead(source, resource, environments, depth);
            }
            finally
            {
                if (work != null)
                    work.finish();
            }
        }

        private static StructureKeyComposition resolveAtRead(Expression source, BslResource resource,
            Environments environments, int depth)
        {
            Module module = EcoreUtil2.getContainerOfType(source, Module.class);
            if (!(source instanceof StaticFeatureAccess receiver))
                return ValidationTypeRepeats.measureCompositionWork(ValidationTypeRepeats.WorkPhase.COMPOSITION_EXPRESSION,
                    source, environments, depth, () -> expressionComposition(source, module, environments, depth));
            Statement statement = EcoreUtil2.getContainerOfType(source, Statement.class);
            Method method = EcoreUtil2.getContainerOfType(source, Method.class);
            if (statement == null || method == null)
                return null;
            Variable variable = sourceVariable(receiver);
            Method declaration = variable == null ? null : EcoreUtil2.getContainerOfType(variable, Method.class);
            if (variable == null || variable.eIsProxy() || receiver.getName() == null
                || declaration != method && (declaration != null || EcoreUtil2.getContainerOfType(variable, Module.class) != module)
                || receiver.getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() != variable)
                || !ValidationTypeRepeats.measureCompositionWork(ValidationTypeRepeats.WorkPhase.COMPOSITION_SYNTAX,
                    source, environments, depth, () -> hasCompleteSyntax(method, resource)))
                return null;

            Variable moduleVariable = declaration == null ? variable : null;
            StructureKeyComposition composition = ValidationTypeRepeats.measureCompositionWork(
                ValidationTypeRepeats.WorkPhase.COMPOSITION_PRECEDING_ASSIGNMENT, source, environments, depth,
                () -> new ClosedStructureKeys(module, environments, moduleVariable, null, null, null)
                    .fromPrecedingAssignment(statement, source, variable, depth));
            if (composition != null)
                return composition;

            return ValidationTypeRepeats.measureCompositionWork(ValidationTypeRepeats.WorkPhase.COMPOSITION_FLOW,
                source, environments, depth, () ->
                {
                    ClosedStructureKeys analysis = new ClosedStructureKeys(module, environments, moduleVariable, null, null, null);
                    StructureKeyComposition atStart = analysis.beforeStatement(statement, source, variable, method, depth);
                    return atStart == null ? null
                        : analysis.atExpression(statement, source, receiver.getName(), atStart, depth);
                });
        }

        private StructureKeyComposition fromPrecedingAssignment(Statement read, Expression source, Variable variable, int depth)
        {
            List<Statement> statements = BslDocCommentComputedTypes.statementsContaining(read);
            int readIndex = statements.indexOf(read);
            for (int index = readIndex - 1; index >= 0 && readIndex - index <= MAX_PREFIX_NODES; index--)
            {
                BslNodeLookup.checkCanceled();
                if (!(statements.get(index) instanceof SimpleStatement simple)
                    || !boundTo(simple.getLeft(), variable) || simple.getRight() == null)
                    continue;
                if (!coversRead(simple, environments))
                    return null;
                StructureKeyComposition current = assignmentComposition(simple, source, variable, depth);
                if (simple.getRight() instanceof DynamicFeatureAccess property)
                    Global.tempLog("bsl-doc-property-composition", "assignment=" + source.eResource().getURI()
                        + " variable=" + variable.getName() + " property=" + property.getName()
                        + " complete=" + (current == null ? null : current.complete()));
                for (int next = index + 1; next < readIndex && budget > 0; next++)
                {
                    FlowResult result = advance(statements.get(next), source, variable, current, depth);
                    if (result.returns())
                        return null;
                    current = result.composition();
                }
                StructureKeyComposition result = current == null
                    || budget <= 0 ? null : atExpression(read, source, variable.getName(), current, depth);
                return result;
            }
            return null;
        }

        private StructureKeyComposition beforeStatement(Statement read, Expression source, Variable variable, Method method,
            int depth)
        {
            if (--budget <= 0)
                return null;
            List<Statement> statements = BslDocCommentComputedTypes.statementsContaining(read);
            int index = statements.indexOf(read);
            if (index < 0)
                return null;

            EObject parent = read.eContainer();
            StructureKeyComposition current = null;
            if (parent == method && variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam)
                current = documentedComposition(variable, method, environments);
            if (parent instanceof Conditional && parent.eContainer() instanceof IfStatement control)
                current = afterPredicates(control, parent, source, variable, method, depth);
            else if (parent instanceof IfStatement control)
                current = afterPredicates(control, parent, source, variable, method, depth);
            else if (parent instanceof Statement control && (control instanceof LoopStatement || control instanceof TryExceptStatement))
            {
                current = beforeStatement(control, source, variable, method, depth);
                if (current != null)
                    current = possibleEffects(control, variable.getName(), current, depth, null, current.borrowed());
            }
            for (int previous = 0; previous < index && budget > 0; previous++)
            {
                FlowResult result = advance(statements.get(previous), source, variable, current, depth);
                if (result.returns())
                    return null;
                current = result.composition();
            }
            return budget <= 0 ? null : current;
        }

        private StructureKeyComposition afterPredicates(IfStatement control, EObject selected, Expression source,
            Variable variable, Method method, int depth)
        {
            StructureKeyComposition current = beforeStatement(control, source, variable, method, depth);
            for (Conditional branch : conditionalParts(control))
            {
                if (current == null)
                    return null;
                current = possibleEffects(branch.getPredicate(), variable.getName(), current, depth, null, current.borrowed());
                if (selected == branch)
                    break;
            }
            return current;
        }

        private record FlowResult(StructureKeyComposition composition, boolean returns) {}

        private static final FlowResult UNKNOWN_FLOW = new FlowResult(null, false);
        private static final FlowResult RETURNED_FLOW = new FlowResult(null, true);

        private FlowResult advance(Statement statement, Expression source, Variable variable,
            StructureKeyComposition current, int depth)
        {
            BslNodeLookup.checkCanceled();
            if (--budget <= 0)
                return UNKNOWN_FLOW;
            if (statement instanceof ReturnStatement && current != null && coversRead(statement, environments))
                return RETURNED_FLOW;
            String name = variable.getName();
            if (statement instanceof SimpleStatement simple)
            {
                if (simple.getRight() != null && boundTo(simple.getLeft(), variable))
                    return coversRead(simple, environments)
                        ? new FlowResult(assignmentComposition(simple, source, variable, depth), false) : UNKNOWN_FLOW;
                return current == null ? UNKNOWN_FLOW : new FlowResult(effects(simple, name, current, current.borrowed(), depth), false);
            }
            if (statement instanceof IfStatement choice)
            {
                StructureKeyComposition joined = null;
                for (Conditional branch : conditionalParts(choice))
                {
                    if (current != null)
                        current = possibleEffects(branch.getPredicate(), name, current, depth, null, current.borrowed());
                    FlowResult flow = advanceBranch(branch.getStatements(), source, variable, current, depth);
                    // Досрочный возврат завершает ветку до следующего оператора.
                    if (flow.returns())
                        continue;
                    StructureKeyComposition branchKeys = flow.composition();
                    if (branchKeys == null)
                        return UNKNOWN_FLOW;
                    joined = joined == null ? branchKeys : union(joined, branchKeys);
                }
                FlowResult other = advanceBranch(choice.getElseStatements(), source, variable, current, depth);
                if (other.returns())
                    return joined == null ? RETURNED_FLOW : new FlowResult(joined, false);
                if (other.composition() == null)
                    return UNKNOWN_FLOW;
                return new FlowResult(joined == null ? other.composition() : union(joined, other.composition()), false);
            }
            return current == null ? UNKNOWN_FLOW
                : new FlowResult(possibleEffects(statement, name, current, depth, null, current.borrowed()), false);
        }

        private FlowResult advanceBranch(List<Statement> statements, Expression source, Variable variable,
            StructureKeyComposition initial, int depth)
        {
            StructureKeyComposition current = initial;
            boolean knownPath = current != null;
            for (Statement statement : statements)
            {
                FlowResult result = advance(statement, source, variable, current, depth);
                if (result.returns())
                    return knownPath ? RETURNED_FLOW : UNKNOWN_FLOW;
                current = result.composition();
                knownPath &= current != null;
            }
            return new FlowResult(current, false);
        }

        private static List<Conditional> conditionalParts(IfStatement statement)
        {
            List<Conditional> branches = new ArrayList<>();
            branches.add(statement.getIfPart());
            branches.addAll(statement.getElsIfParts());
            return branches;
        }

        private static StructureKeyComposition union(StructureKeyComposition first, StructureKeyComposition second)
        {
            if (first == UNDEFINED_VALUE)
                return second;
            if (first == second || second == UNDEFINED_VALUE)
                return first;
            Set<String> keys = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            keys.addAll(first.keys());
            keys.addAll(second.keys());
            Map<String, StructureKeyComposition> children = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            first.children().forEach((key, child) -> {
                StructureKeyComposition other = second.children().get(key);
                if (other != null)
                    children.put(key, union(child, other));
            });
            return new StructureKeyComposition(first.type(), keys, children, first.borrowed() || second.borrowed(),
                first.mapValue() || second.mapValue(), first.propertyValue() || second.propertyValue(),
                first.documentedAssignment() && second.documentedAssignment(), first.complete() && second.complete(),
                first.constructor() == second.constructor() ? first.constructor() : null);
        }

        private StructureKeyComposition atExpression(Statement scope, Expression source, String name,
            StructureKeyComposition current, int depth)
        {
            if (current == UNDEFINED_VALUE)
                return null;
            boolean borrowed = current.borrowed();
            // Состав у обращения в цикле должен покрывать изменения и на предыдущих итерациях.
            for (EObject parent = source.eContainer(); parent != scope.eContainer(); parent = parent.eContainer())
                if (parent instanceof LoopStatement loop)
                {
                    current = possibleEffects(loop, name, current, depth, null, borrowed);
                    if (current == null)
                        return null;
                }
            Statement owner = EcoreUtil2.getContainerOfType(source, Statement.class);
            if (owner instanceof SimpleStatement assignment && assignment.getRight() != null
                && assignment.getLeft() != null && EcoreUtil.isAncestor(assignment.getLeft(), source))
                current = possibleEffects(assignment.getRight(), name, current, depth, null, borrowed);
            if (current != null && scope instanceof IfStatement control)
                for (Conditional branch : conditionalParts(control))
                {
                    if (EcoreUtil.isAncestor(branch.getPredicate(), source))
                        return possibleEffects(branch.getPredicate(), name, current, depth, source, borrowed);
                    current = possibleEffects(branch.getPredicate(), name, current, depth, null, borrowed);
                    if (current == null)
                        return null;
                }
            return current == null ? null : possibleEffects(scope, name, current, depth, source, borrowed);
        }

        private StructureKeyComposition assignmentComposition(SimpleStatement assignment, EObject read, Variable variable,
            int depth)
        {
            boolean replaces = BslDocCommentComputedTypes.replacesAssignmentType(assignment);
            if (!replaces)
            {
                if (assignment.getRight() instanceof UndefinedLiteral)
                {
                    return UNDEFINED_VALUE;
                }
                if (assignment.getRight() instanceof StaticFeatureAccess alias)
                {
                    StructureKeyComposition original = compositionAtRead(alias, environments, depth + 1);
                    return original == null ? null : borrowedComposition(original);
                }
                StructureKeyComposition value = compositionAtRead(assignment.getRight(), environments, depth);
                if (value != null && EcoreUtil2.getContainerOfType(variable, Method.class) == null)
                {
                    if (variable instanceof ExplicitVariable declared && !declared.isExport() && !value.borrowed()
                        && !value.storedValue()
                        && (assignment.getRight() instanceof OperatorStyleCreator
                            || value.type() != null && BslInvocationTypeRules.isComputedAttributesValues(value.type())))
                        return value.asModuleVariable();
                    return borrowedComposition(value);
                }
                if (value != null && value.propertyValue())
                    return borrowedComposition(value);
                return value;
            }
            boolean oldFormat = oldCommentFormat(module);
            var section = sideCommentReturnSection(assignment, assignment.getRight(), oldFormat);
            if (section == null)
            {
                return null;
            }

            Method method = EcoreUtil2.getContainerOfType(assignment, Method.class);
            LinkPart link = singleReturnLink(section, method);
            // Современный разбор может оставить «См. Функция» без секций типов и без ссылки в описании.
            if (link == null && !oldFormat && section.getReturnTypes().isEmpty())
                link = singleReturnLink(sideCommentReturnSection(assignment, assignment.getRight(), true), method);
            StructureKeyComposition composition = link == null ? null
                : linkedConstructor(link, method, module, environments, depth + 1);
            List<TypeItem> effectiveTypes = BslDocCommentComputedTypes.replacedAssignmentTypes(assignment.getRight(), variable,
                InteractiveTypes.position(read), environments);
            Set<String> keys = documentedStructureKeys(composition, effectiveTypes, read);
            boolean complete = keys != null && composition.complete();
            return keys == null ? null
                : new StructureKeyComposition(composition.type(), keys, Map.of(), true, false, false, true, complete,
                    composition.constructor());
        }

        /** Тип поля задан единственной ссылкой на тот же конструктор во всех найденных вариантах. */
        private static StructureKeyComposition documentedPropertyComposition(DynamicFeatureAccess access,
            List<TypeItem> effectiveTypes, Environments environments, int depth)
        {
            Module module = EcoreUtil2.getContainerOfType(access, Module.class);
            if (PUBLISHING_RETURN.get() != null || module == null || DynamicFeatureAccessComputerHook.isMethodAccess(access))
            {
                traceDocumentedProperty(access, () -> "stage=skipped publishing=" + (PUBLISHING_RETURN.get() != null)
                    + " inModule=" + (module != null) + " methodAccess=" + DynamicFeatureAccessComputerHook.isMethodAccess(access));
                return null;
            }
            ExpressionResolution ready = readyExpressionResolution(access, environments);
            List<Property> properties = ready != null && !ready.properties().isEmpty() ? ready.properties()
                : access.getFeatureEntries().stream()
                    .filter(entry -> entry.getEnvironments() == null || entry.getEnvironments().containsAny(environments))
                    .map(FeatureEntry::getFeature).filter(Property.class::isInstance).map(Property.class::cast).toList();
            InteractiveTypes current = INTERACTIVE_TYPES.get();
            PropertyCommentPass pass = current == null ? null : current.propertyCommentPass;
            Set<Property> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            Method consumer = EcoreUtil2.getContainerOfType(access, Method.class);
            traceDocumentedProperty(access, () -> "stage=properties expressionReady=" + (ready != null)
                + " resolvedProperties=" + (ready == null ? 0 : ready.properties().size())
                + " properties=" + properties.stream().map(Property::getName).toList());
            PropertySeeLink link = null;
            for (Property property : properties)
            {
                if (BslLiteralValues.isPropertyNameTemplate(property) || !seen.add(property))
                    continue;
                List<PropertySeeLink> links = propertySeeLinks(property, access, pass).stream()
                    .filter(PropertySeeLink::valueType).toList();
                for (var candidate : links)
                    BslDocCommentComputedTypes.rememberIndexedDocReturn(EcoreUtil.getURI(candidate.method()), consumer);
                var source = property instanceof DerivedProperty derived
                    && derived.getSource() instanceof BslDerivedPropertySource bsl ? bsl : null;
                traceDocumentedProperty(access, () -> "stage=links field=" + property.getName()
                    + " sourceModule=" + (source == null ? null : source.getModuleUri())
                    + " sourceMethod=" + (source == null ? null : source.getMethodName())
                    + " links=" + links.stream().map(candidate -> candidate.link().getLinkText()).toList());
                if (links.size() != 1 || link != null && (link.method() != links.get(0).method()
                    || !link.link().getLinkText().equals(links.get(0).link().getLinkText())))
                    return null;
                link = links.get(0);
            }
            EObject target = link == null ? null : ParamHintHtmlModifier.ParameterSeeLinks.resolveTarget(link.link(), link.method());
            var resolvedLink = link;
            traceDocumentedProperty(access, () -> "stage=target link=" + (resolvedLink == null ? null : resolvedLink.link().getLinkText())
                + " targetKind=" + (target == null ? null : target.eClass().getName())
                + " target=" + (target == null ? null : EcoreUtil.getURI(target)));
            if (!(target instanceof Function function))
                return null;
            StructureKeyComposition returned;
            if (function.eResource() == module.eResource())
            {
                if (!(function.eResource() instanceof BslResource resource) || !coversRead(function, environments)
                    || !hasCompleteSyntax(function, resource))
                    return null;
                returned = returnedComposition(function, environments, depth + 1);
            }
            else
            {
                Environments declared = function.environments();
                if (!function.isExport() || declared == null || declared.isEmpty())
                    return null;
                URI source = EcoreUtil.getURI(function);
                BslDocCommentComputedTypes.rememberIndexedDocReturn(source, consumer);
                returned = BslDocCommentComputedTypes.cachedExportedComposition(source, function.getName(), declared, access);
                var background = EXPORTED_MEMBER_TYPES.get();
                if (returned == null && background != null)
                    background.requestComposition(source, function.getName(), declared);
                Global.tempLog("bsl-doc-property-composition", "source=" + source + " read=" + access.eResource().getURI()
                    + " environments=" + declared + " complete=" + (returned == null ? null : returned.complete()));
            }
            Set<String> keys = returned != null && effectiveTypes.isEmpty() ? returned.keys()
                : documentedStructureKeys(returned, effectiveTypes, access);
            return keys == null ? null
                : new StructureKeyComposition(returned.type(), keys, returned.children(), true, false, true, true, returned.complete(),
                    function);
        }

        private static void traceDocumentedProperty(DynamicFeatureAccess access, java.util.function.Supplier<String> detail)
        {
            var check = SYNTAX_CHECK_PASS.get();
            if (check != null)
                Global.tempLog("bsl-structure-composition-recheck", "module=" + check.resource.getURI()
                    + " property=" + access.getName() + " " + detail.get());
        }

        private static Set<String> documentedStructureKeys(StructureKeyComposition constructor, List<TypeItem> types, EObject context)
        {
            if (constructor == null)
                return null;
            Set<String> keys = structureKeysFromTypes(types, context);
            if (keys != null)
                keys.addAll(constructor.keys());
            return keys;
        }

        private static Set<String> structureKeysFromTypes(List<?> types, EObject context)
        {
            if (types == null || types.isEmpty())
                return null;
            Set<String> keys = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (Object value : types)
            {
                if (!(value instanceof TypeItem item) || !(EcoreUtil.resolve(item, context) instanceof Type type) || type.eIsProxy()
                    || !hasStructureKeys(type) || type.getContextDef() == null || type.getContextDef().eIsProxy())
                    return null;
                for (Property property : type.getContextDef().allProperties())
                    if (!BslLiteralValues.isPropertyNameTemplate(property))
                    {
                        if (property.getName() != null && !property.getName().isBlank())
                            keys.add(property.getName());
                        if (property.getNameRu() != null && !property.getNameRu().isBlank())
                            keys.add(property.getNameRu());
                    }
            }
            return keys;
        }

        private static LinkPart singleReturnLink(BslDocumentationComment.ReturnSection section, Method method)
        {
            if (section == null)
                return null;
            var types = section.getReturnTypes();
            if (types.size() > 1)
                return null;
            if (!types.isEmpty())
            {
                var definitions = types.iterator().next().getTypeDefinitions();
                if (!definitions.isEmpty())
                    return definitions.size() == 1
                        && definitions.iterator().next() instanceof TypeSection.LinkContainsTypeDefinition definition
                        && definition.getFieldDefinitionExtension().isEmpty() ? definition.getLink() : null;
            }
            var links = new ArrayList<PropertySeeLink>();
            collectReturnSeeLinks(section, method, new LinkedHashSet<>(), links);
            return links.size() == 1 ? links.get(0).link() : null;
        }

        private static final ThreadLocal<SyntaxCheckPass> SYNTAX_CHECK_PASS = new ThreadLocal<>();

        private enum ModuleSyntax { COMPLETE, TRUNCATED, CHECK_METHOD }

        private static final class SyntaxCheckPass
        {
            private final XtextResource resource;
            private final IParseResult parse;
            private final StructurePreparationNeeds editorPreparation;
            private final BslLiteralValues.Pass sourceIndex = new BslLiteralValues.Pass();
            private final Map<Method, Boolean> methodSyntax = new WeakHashMap<>();
            private final long[] phaseNanos = new long[DynamicPropertyPhase.values().length];
            private final int[] phaseCalls = new int[phaseNanos.length];
            private long measuredNanos;
            private StructureCompositionRead structureRead;
            private DependencyTiming dependency;
            private ModuleSyntax moduleSyntax;
            private int requests;
            private int methodChecks;
            private int bypasses;

            SyntaxCheckPass(XtextResource resource)
            {
                this(resource, BslXtextDocumentHook.isEditorModuleCheck(resource));
            }

            SyntaxCheckPass(XtextResource resource, boolean editor)
            {
                this.resource = resource;
                parse = resource.getParseResult();
                editorPreparation = editor ? new StructurePreparationNeeds() : null;
            }

            <T> T measure(DynamicPropertyPhase phase, java.util.function.Supplier<T> work)
            {
                long nestedBefore = measuredNanos;
                long started = System.nanoTime();
                try
                {
                    return work.get();
                }
                finally
                {
                    // Дочерние этапы уже учтены отдельно. Добавляем только собственное время.
                    long elapsed = System.nanoTime() - started;
                    recordPhase(phase, elapsed - (measuredNanos - nestedBefore));
                }
            }

            private void recordPhase(DynamicPropertyPhase phase, long ownNanos)
            {
                int index = phase.ordinal();
                phaseNanos[index] += ownNanos;
                phaseCalls[index]++;
                measuredNanos += ownNanos;
                if (dependency != null)
                {
                    dependency.nanos[index] += ownNanos;
                    dependency.calls[index]++;
                }
            }

            void logPhases(long elapsed, boolean complete)
            {
                var line = new StringBuilder("module=").append(resource.getURI())
                    .append(" complete=").append(complete).append(" scopeUs=").append(elapsed / 1_000)
                    .append(" otherUs=").append((elapsed - measuredNanos) / 1_000);
                for (DynamicPropertyPhase phase : DynamicPropertyPhase.values())
                    line.append(' ').append(phase.label).append("Us=").append(phaseNanos[phase.ordinal()] / 1_000)
                        .append(' ').append(phase.label).append("Calls=").append(phaseCalls[phase.ordinal()]);
                Global.tempLog("bsl-unknown-dynamic-property-phases", line.toString());
            }

            boolean hasCompleteSyntax(Method method)
            {
                requests++;
                if (moduleSyntax == null)
                    moduleSyntax = readModuleSyntax(parse);
                return switch (moduleSyntax)
                {
                    case COMPLETE -> true;
                    case TRUNCATED -> false;
                    case CHECK_METHOD -> methodSyntax.computeIfAbsent(method, target ->
                    {
                        methodChecks++;
                        return hasCompleteMethodSyntax(target, resource, parse);
                    });
                };
            }

            void log()
            {
                Global.tempLog("bsl-unknown-dynamic-property-syntax", "module=" + resource.getURI()
                    + " sameParse=" + (parse == resource.getParseResult()) + " requests=" + requests
                    + " moduleSyntax=" + moduleSyntax + " methodChecks=" + methodChecks + " bypasses=" + bypasses
                    + sourceIndex.sourceIndexStats());
            }
        }

        private static boolean hasCompleteSyntax(Method method, BslResource resource)
        {
            return measureDynamicPropertyPhase(DynamicPropertyPhase.SYNTAX, () -> completeSyntaxInPass(method, resource));
        }

        private static boolean completeSyntaxInPass(Method method, BslResource resource)
        {
            IParseResult parse = resource.getParseResult();
            SyntaxCheckPass pass = SYNTAX_CHECK_PASS.get();
            if (pass != null)
            {
                if (pass.resource == resource && pass.parse == parse)
                    return pass.hasCompleteSyntax(method);
                pass.bypasses++;
            }
            return switch (readModuleSyntax(parse))
            {
                case COMPLETE -> true;
                case TRUNCATED -> false;
                case CHECK_METHOD -> hasCompleteMethodSyntax(method, resource, parse);
            };
        }

        private static ModuleSyntax readModuleSyntax(IParseResult parse)
        {
            if (parse == null)
                return ModuleSyntax.TRUNCATED;
            if (!BslSyntaxErrors.hasErrors(parse))
                return ModuleSyntax.COMPLETE;
            return BslAstCompleteness.isTruncated(parse) ? ModuleSyntax.TRUNCATED : ModuleSyntax.CHECK_METHOD;
        }

        private static boolean hasCompleteMethodSyntax(Method method, XtextResource resource, IParseResult parse)
        {
            ICompositeNode methodNode = NodeModelUtils.findActualNodeFor(method);
            if (methodNode == null)
                return false;
            // BslResource отбирает диагностики EDT из внутренних сообщений парсера.
            for (Resource.Diagnostic diagnostic : resource.getErrors())
            {
                if (!(diagnostic instanceof XtextSyntaxDiagnostic syntax))
                    continue;
                if (syntax.getOffset() < 0 || affectsMethodSyntax(parse.getRootNode(), methodNode, syntax))
                    return false;
            }
            return true;
        }

        private static boolean affectsMethodSyntax(ICompositeNode root, ICompositeNode methodNode, XtextSyntaxDiagnostic syntax)
        {
            int offset = syntax.getOffset();
            if (offset <= methodNode.getEndOffset() && offset + syntax.getLength() >= methodNode.getOffset())
                return true;
            ILeafNode leaf = NodeModelUtils.findLeafNodeAtOffset(root, offset);
            EObject owner = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
            // Ошибка вне метода может затрагивать порядок объявлений или условия препроцессора.
            return owner == null || EcoreUtil2.getContainerOfType(owner, Method.class) == null;
        }

        private static Statement topLevelRead(EObject read, Method method)
        {
            Statement top = topLevelStatement(read, method);
            return top == read || top instanceof IfStatement || top instanceof LoopStatement ? top : null;
        }

        private static Statement topLevelStatement(EObject read, Method method)
        {
            EObject top = read;
            while (top.eContainer() != method)
                top = top.eContainer();
            return top instanceof Statement statement ? statement : null;
        }

        static Map<String, Invocation> reachingInsertions(StaticFeatureAccess receiver, Variable variable,
            Environments environments)
        {
            Statement read = EcoreUtil2.getContainerOfType(receiver, Statement.class);
            Method method = EcoreUtil2.getContainerOfType(receiver, Method.class);
            if (read == null || method == null || receiver.getName() == null
                || EcoreUtil2.getContainerOfType(variable, Method.class) != method
                || receiver.getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() != variable))
                return Map.of();
            Statement top = topLevelRead(read, method);
            if (top == null)
                return Map.of();
            Map<String, Invocation> found = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            ClosedStructureKeys analysis = new ClosedStructureKeys(EcoreUtil2.getContainerOfType(method, Module.class),
                environments, null, top == read ? null : top, read, found);
            StructureKeyComposition composition = analysis.scan(method, top, receiver.getName(), null, false, 0);
            return composition == null ? Map.of() : found;
        }

        /** Положительные сведения для дополнения параметра у вызываемого метода. */
        static Map<String, Invocation> insertionsBeforeArgument(Invocation read, StaticFeatureAccess access,
            Variable variable, Environments environments)
        {
            Statement readStatement = EcoreUtil2.getContainerOfType(read, Statement.class);
            Method caller = EcoreUtil2.getContainerOfType(read, Method.class);
            if (caller == null || !boundTo(access, variable))
                return Map.of();
            List<Statement> statements = caller.getStatements();
            int readIndex = statements.indexOf(readStatement);
            if (readIndex < 0)
                return Map.of();
            Module module = EcoreUtil2.getContainerOfType(caller, Module.class);
            Map<String, Invocation> found = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            int first = Math.max(0, readIndex - MAX_CONTROL_FLOW_NODES);
            int remaining = MAX_CONTROL_FLOW_NODES - (readIndex - first);
            for (int i = first; i < readIndex; i++)
            {
                BslNodeLookup.checkCanceled();
                if (!(statements.get(i) instanceof SimpleStatement statement))
                    continue;
                if (statement.getRight() != null && boundTo(statement.getLeft(), variable))
                    found.clear();
                Invocation call = statementInvocation(statement);
                if (call == null || !coversRead(call, environments))
                    continue;
                if (call.getMethodAccess() instanceof DynamicFeatureAccess member && boundTo(member.getSource(), variable))
                {
                    updateInsertionEvidence(found, call, member);
                    continue;
                }
                if (!(call.getMethodAccess() instanceof StaticFeatureAccess) || remaining <= 0)
                    continue;
                int argument = uniqueArgument(call, parameter -> namedAccess(parameter, variable.getName()));
                if (argument < 0 || !boundTo(call.getParams().get(argument), variable))
                    continue;
                Method target = localTarget(call, module, environments);
                if (target == null || argument >= target.getFormalParams().size() || target.getStatements().size() > remaining)
                    continue;
                remaining -= target.getStatements().size();
                var parameter = target.getFormalParams().get(argument);
                for (Statement nested : target.getStatements())
                {
                    BslNodeLookup.checkCanceled();
                    if (nested instanceof ReturnStatement)
                        break;
                    if (!(nested instanceof SimpleStatement simple))
                        continue;
                    if (simple.getRight() != null && boundTo(simple.getLeft(), parameter))
                    {
                        if (!parameter.isByValue())
                            found.clear();
                        break;
                    }
                    Invocation write = statementInvocation(simple);
                    if (write != null && write.getMethodAccess() instanceof DynamicFeatureAccess member
                        && boundTo(member.getSource(), parameter) && coversRead(write, environments))
                        updateInsertionEvidence(found, write, member);
                }
            }
            return found;
        }

        private static Invocation statementInvocation(SimpleStatement statement)
        {
            Expression value = statement.getRight() == null ? statement.getLeft() : statement.getRight();
            return value instanceof Invocation call ? call : null;
        }

        private static boolean boundTo(EObject expression, Variable variable)
        {
            return expression instanceof StaticFeatureAccess access && sourceVariable(access) == variable
                && access.getFeatureEntries().stream().allMatch(entry -> entry.getFeature() == variable);
        }

        private static void updateInsertionEvidence(Map<String, Invocation> found, Invocation call, DynamicFeatureAccess member)
        {
            String name = member.getName();
            if (isInsert(name))
            {
                String key = insertedKey(call);
                if (key != null && ColumnRenames.IDENTIFIER.matcher(key).matches())
                    found.put(key, call);
            }
            else if ("Очистить".equalsIgnoreCase(name) || "Clear".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                found.clear();
            else if ("Удалить".equalsIgnoreCase(name) || "Delete".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                if (!call.getParams().isEmpty() && call.getParams().get(0) instanceof StringLiteral literal)
                    found.remove(new DefaultStringLiteralTextProvider(literal).getText());
                else
                    found.clear();
            }
        }

        /** При разборе вызываемого метода read отсутствует, расчёт идёт до выхода из метода. */
        private StructureKeyComposition scan(Method method, EObject read, String name, StructureKeyComposition current,
            boolean borrowed, int depth)
        {
            for (Statement statement : method.getStatements())
            {
                BslNodeLookup.checkCanceled();
                if (statement == read)
                {
                    if (statement != readControl)
                        return current;
                    return !borrowed && current != null
                        ? possibleEffects(statement, name, current, depth, completionRead) : null;
                }
                if (--budget <= 0)
                    return null;
                if (read == null && statement instanceof ReturnStatement)
                    return effects(statement, name, current, borrowed, depth);
                if (current != null && (statement instanceof IfStatement && (read == null || !borrowed)
                    || read == null && (statement instanceof LoopStatement || statement instanceof TryExceptStatement)))
                {
                    current = possibleEffects(statement, name, current, depth, null, borrowed);
                    if (current == null)
                        return null;
                    continue;
                }
                if (!(statement instanceof SimpleStatement simple))
                    return null;
                if (trackedAccess(simple.getLeft(), name))
                {
                    // При присваивании формальному параметру по ссылке может смениться объект вызывающего.
                    if (read == null)
                        return null;
                    current = coversRead(statement, environments) && !BslDocCommentComputedTypes.replacesAssignmentType(simple)
                        ? constructorComposition(simple.getRight()) : null;
                    borrowed = false;
                    if (insertions != null)
                        insertions.clear();
                    continue;
                }
                current = effects(statement, name, current, borrowed, depth);
                if (read == null && current == null)
                    return null;
            }
            return read == null ? current : null;
        }

        private StructureKeyComposition effects(Statement statement, String name, StructureKeyComposition current,
            boolean borrowed, int depth)
        {
            if (current == null || unsafeEffect(statement, null, borrowed))
                return null;
            Expression writtenProperty = statement instanceof SimpleStatement assignment && assignment.getRight() != null
                && trackedAccess(propertyReceiver(assignment.getLeft()), name) ? assignment.getLeft() : null;
            Deque<Invocation> calls = new ArrayDeque<>();
            for (var nodes = statement.eAllContents(); nodes.hasNext();)
            {
                EObject node = nodes.next();
                if (computedModelNode(node))
                {
                    nodes.prune();
                    continue;
                }
                if (--budget <= 0)
                    return null;
                current = completeInvocations(calls, node, name, current, depth, false);
                if (current == null || unsafeEffect(node, null, borrowed))
                    return null;
                if (node instanceof Invocation nested)
                    calls.push(nested);
                if (!trackedAccess(node, name) || writtenProperty != null && node == propertyReceiver(writtenProperty)
                    || invocationOperand(node) || scalarOperand(node))
                    continue;
                if (!propertyRead(node))
                    return null;
                current = nestedPropertyEffects((Expression)node.eContainer(), current);
            }
            current = completeInvocations(calls, null, name, current, depth, false);
            return current == null || writtenProperty == null ? current
                : assignProperty(current, writtenProperty, (SimpleStatement)statement, false, depth);
        }

        /** Объединение возможных ключей по всем итерациям цикла и веткам вызываемых методов. */
        private StructureKeyComposition possibleEffects(EObject scope, String name, StructureKeyComposition current, int depth,
            EObject stop)
        {
            return possibleEffects(scope, name, current, depth, stop, false);
        }

        private StructureKeyComposition possibleEffects(EObject scope, String name, StructureKeyComposition current, int depth,
            EObject stop, boolean borrowed)
        {
            if (scope == stop)
                return current;
            if (unsafeEffect(scope, stop, borrowed))
                return null;
            Deque<Invocation> calls = new ArrayDeque<>();
            if (scope instanceof Invocation call)
                calls.push(call);
            if (maxNodes == MAX_PREFIX_NODES)
            {
                maxNodes = MAX_CONTROL_FLOW_NODES;
                budget += MAX_CONTROL_FLOW_NODES - MAX_PREFIX_NODES;
            }
            for (var nodes = scope.eAllContents(); nodes.hasNext();)
            {
                BslNodeLookup.checkCanceled();
                EObject node = nodes.next();
                if (computedModelNode(node))
                {
                    nodes.prune();
                    continue;
                }
                if (!(node instanceof Statement || node instanceof Expression))
                    continue;
                if (--budget <= 0)
                    return null;
                current = completeInvocations(calls, node, name, current, depth, true);
                if (current == null || node == stop)
                    return current;
                if (unsafeEffect(node, stop, borrowed))
                    return null;
                if (node instanceof Invocation call)
                    calls.push(call);
                if (!trackedAccess(node, name) || invocationOperand(node) || scalarOperand(node))
                    continue;
                if (stop != null && node.eContainer() instanceof SimpleStatement assignment
                    && assignment.getLeft() == node && assignment.getRight() != null
                    && EcoreUtil.isAncestor(assignment.getRight(), stop))
                    continue;
                if (node.eContainer() instanceof Expression property && propertyReceiver(property) == node
                    && property.eContainer() instanceof SimpleStatement assignment && assignment.getLeft() == property
                    && assignment.getRight() != null)
                {
                    if (stop != null && EcoreUtil.isAncestor(assignment.getRight(), stop))
                        continue;
                    current = assignProperty(current, property, assignment, true, depth);
                    if (current == null)
                        return null;
                    continue;
                }
                if (!propertyRead(node))
                    return null;
                current = nestedPropertyEffects((Expression)node.eContainer(), current);
            }
            return stop == null ? completeInvocations(calls, null, name, current, depth, true) : null;
        }

        private static boolean invocationOperand(EObject node)
        {
            if (node.eContainer() instanceof Invocation call)
                return call.getParams().contains(node);
            return node.eContainer() instanceof DynamicFeatureAccess member && member.getSource() == node
                && member.eContainer() instanceof Invocation call && call.getMethodAccess() == member;
        }

        private static boolean scalarOperand(EObject node)
        {
            return node.eContainer() instanceof BinaryExpression || node.eContainer() instanceof UnaryExpression;
        }

        /** Вложенные вызовы в аргументах выполняются раньше вызова, которому передаются аргументы. */
        private StructureKeyComposition completeInvocations(Deque<Invocation> calls, EObject next, String name,
            StructureKeyComposition current, int depth, boolean possible)
        {
            while (current != null && !calls.isEmpty() && (next == null || !EcoreUtil.isAncestor(calls.peek(), next)))
            {
                Invocation call = calls.pop();
                if (call.getMethodAccess() instanceof DynamicFeatureAccess member && trackedAccess(member.getSource(), name))
                    current = hasTrackedArgument(call, name) ? null : applyWrite(current, call, possible, depth);
                else if (hasTrackedArgument(call, name))
                    current = transfer(call, name, current, depth, possible);
                else
                    current = implicitCallEffects(call, current, depth, possible);
            }
            return current;
        }

        private static boolean unsafeEffect(EObject node, EObject stop, boolean borrowed)
        {
            if (node instanceof GotoStatement || node instanceof LabeledStatement)
                return true;
            if (stop != null && EcoreUtil.isAncestor(node, stop))
                return false;
            if (node instanceof ExecuteStatement)
                return true;
            if (borrowed && node instanceof SimpleStatement assignment && assignment.getRight() != null
                && assignment.getLeft() instanceof IndexAccess)
                return true;
            return node instanceof Invocation call && call.getMethodAccess() instanceof StaticFeatureAccess access
                && ("Вычислить".equalsIgnoreCase(access.getName()) || "Eval".equalsIgnoreCase(access.getName())); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private StructureKeyComposition implicitCallEffects(Invocation call, StructureKeyComposition current,
            int depth, boolean possible)
        {
            if (moduleVariable == null)
                return current;
            boolean qualifiedWithoutContext = qualifiedCallWithoutContext(call);
            if (qualifiedWithoutContext && (module.getModuleType() == ModuleType.OBJECT_MODULE
                || !hasLocalMethod(call.getMethodAccess().getName())))
                return current;
            List<FeatureEntry> entries = resolvedEntries(call.getMethodAccess());
            if (platformTargetsCover(entries, environments)
                || qualifiedWithoutContext && externalTargetsCover(entries, call.eResource().getURI()))
                return current;
            Method target = depth < MAX_LOCAL_CALL_DEPTH ? localTarget(call, module, environments, entries) : null;
            return analyzeLocalEffects(target, null, current, depth, possible);
        }

        private boolean qualifiedCallWithoutContext(Invocation call)
        {
            if (!(call.getMethodAccess() instanceof DynamicFeatureAccess method)
                || !call.getParams().stream().allMatch(ClosedStructureKeys::argumentWithoutContext))
                return false;
            Expression receiver = method.getSource();
            while (receiver instanceof DynamicFeatureAccess member)
                receiver = member.getSource();
            if (!(receiver instanceof StaticFeatureAccess root)
                || namedAccess(root, "ЭтотОбъект") || namedAccess(root, "ThisObject") //$NON-NLS-1$ //$NON-NLS-2$
                || namedAccess(root, "ЭтаФорма") || namedAccess(root, "ThisForm") //$NON-NLS-1$ //$NON-NLS-2$
                || namedAccess(root, "ЭтотМенеджер") || namedAccess(root, "ThisManager")) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            // Даже если переменная получателя связана с текущим объектом, отсутствующий в модуле метод
            // не может обратиться к его закрытой переменной. Получателя и текст внешнего модуля не разрешаем.
            if (!hasLocalMethod(method.getName()))
                return true;
            return !root.getFeatureEntries().isEmpty() && root.getFeatureEntries().stream().allMatch(entry ->
            {
                Object feature = entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
                return feature instanceof EObject target && !target.eIsProxy() && !(target instanceof Variable)
                    && !(target instanceof com._1c.g5.v8.dt.bsl.model.FormalParam);
            });
        }

        private boolean hasLocalMethod(String name)
        {
            if (name == null || module == null)
                return true;
            if (localMethodNames == null)
            {
                localMethodNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                for (Method method : module.allMethods())
                    if (method.getName() != null)
                        localMethodNames.add(method.getName());
            }
            return localMethodNames.contains(name);
        }

        private static boolean argumentWithoutContext(Expression argument)
        {
            if (argument instanceof StringLiteral || argument instanceof NumberLiteral || argument instanceof BooleanLiteral
                || argument instanceof DateLiteral || argument instanceof NullLiteral || argument instanceof UndefinedLiteral)
                return true;
            if (!(argument instanceof StaticFeatureAccess access) || access.getFeatureEntries().isEmpty())
                return false;
            for (FeatureEntry entry : access.getFeatureEntries())
            {
                if (!(entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof Property property)
                    || property.eIsProxy() || property.getTypes().isEmpty())
                    return false;
                for (TypeItem type : property.getTypes())
                    if (!(type.eContainer() instanceof MdRefType))
                        return false;
            }
            return true;
        }

        private static boolean computedModelNode(EObject node)
        {
            var feature = node.eContainingFeature();
            return node instanceof FeatureEntry || feature != null && (feature.isDerived() || feature.isTransient());
        }

        private boolean trackedAccess(EObject object, String name)
        {
            return name != null && namedAccess(object, name)
                || moduleVariable != null && namedAccess(object, moduleVariable.getName()) && boundTo(object, moduleVariable);
        }

        private boolean hasTrackedArgument(Invocation call, String name)
        {
            return call.getParams().stream().anyMatch(argument -> trackedAccess(argument, name));
        }

        private static int uniqueArgument(Invocation call, java.util.function.Predicate<Expression> matches)
        {
            int match = -1;
            List<Expression> arguments = call.getParams();
            for (int index = 0; index < arguments.size(); index++)
                if (matches.test(arguments.get(index)))
                {
                    if (match >= 0)
                        return -1;
                    match = index;
                }
            return match;
        }

        // Правила строгости состава структуры при вызовах.
        // Передача структуры в подтверждённый метод платформы сохраняет строгость.
        // Для нелокального вызова строгость сохраняет только подтверждённое «СнимаетСтрогость = Нет» в экспортном кэше.
        // Локальные вызовы разбираем только если в них передаётся структура
        // или она является свойством контекста модуля.
        private StructureKeyComposition transfer(Invocation call, String name, StructureKeyComposition current, int depth,
            boolean possible)
        {
            List<FeatureEntry> entries = resolvedEntries(call.getMethodAccess());
            if (platformTargetsCover(entries, environments))
                return current;
            Method target = depth < MAX_LOCAL_CALL_DEPTH ? localTarget(call, module, environments, entries) : null;
            if (current == UNDEFINED_VALUE)
                return null;
            if (target == null)
                return indexedCallPreservesStructure(call, name, entries) ? current.withoutChildren() : null;
            int argument = uniqueArgument(call, parameter -> trackedAccess(parameter, name));
            if (argument < 0 || argument >= target.getFormalParams().size())
                return null;
            String parameter = target.getFormalParams().get(argument).getName();
            return parameter == null || parameter.isBlank() ? null
                : analyzeLocalEffects(target, parameter, current, depth, possible);
        }

        private boolean indexedCallPreservesStructure(Invocation call, String name, List<FeatureEntry> entries)
        {
            URI caller = call.eResource().getURI();
            List<Expression> arguments = call.getParams();
            return callTargetsCover(entries, environments, feature ->
            {
                if (feature instanceof com._1c.g5.v8.dt.mcore.Method method && BslModuleSpellCheckHook.isPlatformElement(method))
                    return true;
                // Экспортный результат привязан к версии этого модуля, эффект чужого метода в него не входит.
                if (PUBLISHING_RETURN.get() != null)
                    return false;
                URI source;
                String methodName;
                if (feature instanceof BslContextDefMethod exported)
                {
                    source = exported.getSourceUri();
                    methodName = exported.getName();
                }
                else if (feature instanceof Method method)
                {
                    source = EcoreUtil.getURI(method);
                    methodName = method.getName();
                }
                else
                    return false;
                if (source == null || source.trimFragment().equals(caller))
                    return false;
                for (int index = 0; index < arguments.size(); index++)
                    if (trackedAccess(arguments.get(index), name)
                        && !BslLiteralValues.indexedParameterPreservesStructure(source, methodName, index))
                        return false;
                return true;
            });
        }

        private StructureKeyComposition analyzeLocalEffects(Method target, String parameter, StructureKeyComposition current,
            int depth, boolean possible)
        {
            if (target == null || insertions == null
                && (!(target.eResource() instanceof BslResource resource) || !hasCompleteSyntax(target, resource)))
                return null;
            return possible ? possibleEffects(target, parameter, current, depth + 1, null)
                : scan(target, null, parameter, current, current.borrowed(), depth + 1);
        }

        private static Method localTarget(Invocation call, Module module, Environments environments)
        {
            return localTarget(call, module, environments, null);
        }

        private static Method localTarget(Invocation call, Module module, Environments environments, List<FeatureEntry> entries)
        {
            if (module == null || environments == null || environments.isEmpty() || !coversRead(call, environments))
                return null;
            Method target = null;
            Environments remaining = new Environments(environments.toArray());
            List<FeatureEntry> candidates = entries == null ? resolvedEntries(call.getMethodAccess()) : entries;
            for (FeatureEntry entry : candidates)
            {
                Environments available = entry.getEnvironments();
                if (available == null)
                    return null;
                if (!available.containsAny(environments))
                    continue;
                Object feature = entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
                if (feature instanceof BslContextDefMethod exported && exported.getSourceUri() != null
                    && call.eResource() != null && exported.getSourceUri().hasFragment()
                    && exported.getSourceUri().trimFragment().equals(call.eResource().getURI()))
                    feature = call.eResource().getEObject(exported.getSourceUri().fragment());
                if (!(feature instanceof Method method) || method.eIsProxy()
                    || EcoreUtil2.getContainerOfType(method, Module.class) != module || target != null && target != method)
                    return null;
                target = method;
                remaining = remaining.remove(available);
            }
            return remaining.isEmpty() ? target : null;
        }

        private static boolean namedAccess(EObject object, String name)
        {
            return object instanceof StaticFeatureAccess access && name.equalsIgnoreCase(access.getName());
        }

        private static boolean propertyRead(EObject source)
        {
            if (source.eContainer() instanceof DynamicFeatureAccess member && member.getSource() == source)
                return !(member.eContainer() instanceof Invocation call && call.getMethodAccess() == member);
            return source.eContainer() instanceof IndexAccess index && index.getSource() == source
                && !(index.eContainer() instanceof SimpleStatement assignment && assignment.getLeft() == index);
        }

        private static StructureKeyComposition nestedPropertyEffects(Expression property, StructureKeyComposition current)
        {
            if (current.children().isEmpty())
                return current;
            String key = propertyKey(property);
            EObject use = property.eContainer();
            if (propertyRead(property))
            {
                // Чтение следующего поля сохраняет состав этой структуры. Проверяем, куда ушло значение следующего поля.
                Expression next = (Expression)use;
                if (key != null)
                {
                    StructureKeyComposition child = current.children().get(key);
                    return child == null ? current : current.updateKey(key, true, nestedPropertyEffects(next, child));
                }
                StructureKeyComposition result = current;
                for (var entry : current.children().entrySet())
                    result = result.updateKey(entry.getKey(), true, nestedPropertyEffects(next, entry.getValue()));
                return result;
            }
            if (use instanceof SimpleStatement || use instanceof ReturnStatement || use instanceof Invocation
                || use instanceof OperatorStyleCreator || use instanceof FunctionStyleCreator
                || use instanceof Expression access && propertyReceiver(access) == property)
                return key == null ? current.withoutChildren() : current.updateKey(key, current.keys().contains(key), null);
            return current;
        }

        private static String propertyKey(EObject access)
        {
            if (access instanceof DynamicFeatureAccess member)
                return member.getName();
            if (access instanceof IndexAccess index && index.getIndex() instanceof StringLiteral literal)
                return new DefaultStringLiteralTextProvider(literal).getText();
            return null;
        }

        private static Expression propertyReceiver(Expression access)
        {
            if (access instanceof DynamicFeatureAccess member)
                return member.getSource();
            return access instanceof IndexAccess index ? index.getSource() : null;
        }

        private boolean externalTargetsCover(List<FeatureEntry> entries, URI caller)
        {
            // В общем модуле и модуле менеджера квалифицированный вызов может вести в этот же модуль.
            return callTargetsCover(entries, environments, feature -> feature instanceof BslContextDefMethod exported
                && exported.getSourceUri() != null && !exported.getSourceUri().trimFragment().equals(caller));
        }

        private static boolean platformTargetsCover(List<FeatureEntry> entries, Environments environments)
        {
            return callTargetsCover(entries, environments, feature -> feature instanceof com._1c.g5.v8.dt.mcore.Method method
                && BslModuleSpellCheckHook.isPlatformElement(method));
        }

        private static boolean callTargetsCover(List<FeatureEntry> entries, Environments environments,
            java.util.function.Predicate<EObject> matches)
        {
            if (environments == null || environments.isEmpty())
                return false;
            Environments remaining = new Environments(environments.toArray());
            for (FeatureEntry entry : entries)
            {
                Environments available = entry.getEnvironments();
                if (available == null)
                    return false;
                if (!available.containsAny(environments))
                    continue;
                Object feature = entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
                if (!(feature instanceof EObject target) || target.eIsProxy() || !matches.test(target))
                    return false;
                remaining = remaining.remove(available);
            }
            return remaining.isEmpty();
        }

        /** СнимаетСтрогость относится к собственным ключам переданной структуры. */
        private static final class ParameterEffects
        {
            private static final byte UNKNOWN = (byte)BslLiteralValues.StructureStrictness.UNKNOWN.ordinal();
            private static final byte PRESERVES = (byte)BslLiteralValues.StructureStrictness.PRESERVES.ordinal();
            private static final byte DROPS = (byte)BslLiteralValues.StructureStrictness.DROPS.ordinal();

            private final Module module;
            private final java.util.function.BooleanSupplier canceled;
            private final Map<Method, byte[]> summaries = new IdentityHashMap<>();

            ParameterEffects(Module module, java.util.function.BooleanSupplier canceled)
            {
                this.module = module;
                this.canceled = canceled;
            }

            Map<Method, byte[]> index()
            {
                Map<Method, byte[]> result = new IdentityHashMap<>();
                for (Method method : module.allMethods())
                {
                    if (canceled.getAsBoolean())
                        return Map.of();
                    if (!method.isExport() || method.eIsProxy() || method.getFormalParams().isEmpty())
                        continue;
                    // Рассчитанное «Неизвестно» тоже сохраняется, чтобы не повторять анализ при каждом вызове.
                    result.put(method, summarize(method, 0));
                }
                return result;
            }

            private byte[] summarize(Method method, int depth)
            {
                byte[] known = summaries.get(method);
                if (known != null)
                    return known;
                List<FormalParam> parameters = method.getFormalParams();
                byte[] unknown = new byte[parameters.size()];
                if (depth == MAX_LOCAL_CALL_DEPTH)
                    return unknown;
                // При рекурсии расчёт может пользоваться только завершёнными сводками.
                summaries.put(method, unknown);
                Map<String, Integer> indices = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                for (int index = 0; index < parameters.size(); index++)
                {
                    String name = parameters.get(index).getName();
                    if (name == null || indices.put(name, index) != null)
                        return unknown;
                }
                byte[] result = new byte[parameters.size()];
                java.util.Arrays.fill(result, PRESERVES);
                int budget = MAX_CONTROL_FLOW_NODES;
                for (var nodes = method.eAllContents(); nodes.hasNext();)
                {
                    if (canceled.getAsBoolean() || --budget <= 0)
                        return unknown;
                    EObject node = nodes.next();
                    if (computedModelNode(node))
                    {
                        nodes.prune();
                        continue;
                    }
                    if (node instanceof ExecuteStatement
                        || node instanceof Invocation call && call.getMethodAccess() instanceof StaticFeatureAccess access
                            && ("Вычислить".equalsIgnoreCase(access.getName()) || "Eval".equalsIgnoreCase(access.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
                        return unknown;
                    if (!(node instanceof StaticFeatureAccess access) || access.getName() == null)
                        continue;
                    Integer index = indices.get(access.getName());
                    if (index == null || result[index] == DROPS)
                        continue;
                    FormalParam parameter = parameters.get(index);
                    List<FeatureEntry> bindings = access.getFeatureEntries();
                    boolean parameterUsed = false;
                    boolean otherTarget = false;
                    boolean unresolved = bindings.isEmpty();
                    for (FeatureEntry entry : bindings)
                    {
                        EObject target = localParameterBinding(entry);
                        if (target == parameter)
                            parameterUsed = true;
                        else if (target == null || target.eIsProxy())
                            unresolved = true;
                        else
                            otherTarget = true;
                    }
                    if (unresolved || parameterUsed && otherTarget)
                        result[index] = UNKNOWN;
                    else if (parameterUsed)
                    {
                        byte usage = usage(access, parameter, depth);
                        if (usage != PRESERVES)
                            result[index] = usage;
                    }
                }
                summaries.put(method, result);
                return result;
            }

            private EObject localParameterBinding(FeatureEntry entry)
            {
                if (!(entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof EObject target))
                    return null;
                // В дисковой модели EDT ссылка на параметр может оставаться ленивой до первого обращения.
                return target.eIsProxy() && module.eResource().getURI().equals(EcoreUtil.getURI(target).trimFragment())
                    ? entry.getFeature() : target;
            }

            private byte usage(StaticFeatureAccess access, FormalParam parameter, int depth)
            {
                Expression value = access;
                while (value.eContainer() instanceof Expression property && propertyReceiver(property) == value)
                    value = property;
                EObject use = value.eContainer();
                if (use instanceof SimpleStatement assignment && assignment.getLeft() == value && assignment.getRight() != null)
                {
                    if (value == access)
                        return parameter.isByValue() ? UNKNOWN : DROPS;
                    return propertyReceiver(value) == access ? DROPS : UNKNOWN;
                }
                if (scalarOperand(value))
                    return PRESERVES;
                if (!(use instanceof Invocation call))
                    return UNKNOWN;
                if (call.getMethodAccess() == value && propertyReceiver(value) == access)
                {
                    String name = call.getMethodAccess().getName();
                    if ("Количество".equalsIgnoreCase(name) || "Count".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                        || (("Свойство".equalsIgnoreCase(name) || "Property".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                            && call.getParams().size() == 1))
                        return PRESERVES;
                    if (isInsert(name) || "Удалить".equalsIgnoreCase(name) || "Delete".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                        || "Очистить".equalsIgnoreCase(name) || "Clear".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                        return DROPS;
                    return UNKNOWN;
                }

                List<FeatureEntry> entries = resolvedEntries(call.getMethodAccess());
                Environmental scope = EcoreUtil2.getContainerOfType(call, Environmental.class);
                Environments environments = scope == null ? null : scope.environments();
                int argument = call.getParams().indexOf(value);
                if (argument >= 0 && platformTargetsCover(entries, environments))
                    return PRESERVES;
                if (call.getMethodAccess() == value
                    && ("Выгрузить".equalsIgnoreCase(call.getMethodAccess().getName()) //$NON-NLS-1$
                        || "Unload".equalsIgnoreCase(call.getMethodAccess().getName())) //$NON-NLS-1$
                    && callTargetsCover(entries, environments, ParameterEffects::isQueryResultMethod))
                    return PRESERVES;
                if (argument < 0 || value != access)
                    return UNKNOWN;
                Method target = localTarget(call, module, environments, entries);
                if (target == null || argument >= target.getFormalParams().size())
                    return UNKNOWN;
                return summarize(target, depth + 1)[argument];
            }

            private static boolean isQueryResultMethod(EObject feature)
            {
                if (!(feature instanceof com._1c.g5.v8.dt.mcore.Method method)
                    || !BslModuleSpellCheckHook.isPlatformElement(method))
                    return false;
                Type owner = EcoreUtil2.getContainerOfType(method, Type.class);
                return owner != null && "QueryResult".equals(McoreUtil.getTypeName(owner)); //$NON-NLS-1$
            }
        }

        private static boolean coversRead(EObject write, Environments environments)
        {
            Environmental scope = EcoreUtil2.getContainerOfType(write, Environmental.class);
            Environments available = scope == null ? null : scope.environments();
            return available != null && environments != null && available.containsAll(environments);
        }

        private StructureKeyComposition applyWrite(StructureKeyComposition current, Invocation call, boolean possible, int depth)
        {
            if (current == UNDEFINED_VALUE || !coversRead(call, environments))
                return null;
            String method = call.getMethodAccess().getName();
            if (insertions != null && !isInsert(method))
                return null;
            if ("Количество".equalsIgnoreCase(method) || "Count".equalsIgnoreCase(method)) //$NON-NLS-1$ //$NON-NLS-2$
                return current;
            if ("Свойство".equalsIgnoreCase(method) || "Property".equalsIgnoreCase(method)) //$NON-NLS-1$ //$NON-NLS-2$
                return call.getParams().size() > 1 ? current.withoutChildren() : current;
            if ("Очистить".equalsIgnoreCase(method) || "Clear".equalsIgnoreCase(method)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                if (insertions != null && !possible)
                    insertions.clear();
                return possible ? current.withoutChildren()
                    : new StructureKeyComposition(current.type(), Set.of(), Map.of(), current.borrowed(), current.mapValue(),
                        current.propertyValue(), current.documentedAssignment(), true);
            }
            if ("Удалить".equalsIgnoreCase(method) || "Delete".equalsIgnoreCase(method)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                if (!call.getParams().isEmpty() && call.getParams().get(0) instanceof StringLiteral literal)
                {
                    String key = new DefaultStringLiteralTextProvider(literal).getText();
                    if (insertions != null && !possible)
                        insertions.remove(key);
                    return current.updateKey(key, possible && current.keys().contains(key), null);
                }
                else
                {
                    // Удаление может только уменьшить множество возможных ключей.
                    if (insertions != null)
                        insertions.clear();
                    return current.withoutChildren();
                }
            }
            if (!isInsert(method))
                return null;
            String key = insertedKey(call);
            if (key == null || !ColumnRenames.IDENTIFIER.matcher(key).matches())
                return null;
            if (insertions != null)
            {
                insertions.putIfAbsent(key, call);
                return current.updateKey(key, true, null);
            }
            Expression value = call.getParams().size() > 1 ? call.getParams().get(1) : null;
            return replaceChild(current, key, value, possible, depth);
        }

        private StructureKeyComposition replaceChild(StructureKeyComposition current, String key, Expression value,
            boolean possible, int depth)
        {
            StructureKeyComposition child = storedChild(value, environments, depth + 1);
            if (possible && current.keys().contains(key))
            {
                StructureKeyComposition previous = current.children().get(key);
                child = child == null || previous == null ? null : union(previous, child);
            }
            return current.updateKey(key, true, child);
        }

        private StructureKeyComposition assignProperty(StructureKeyComposition current, Expression property,
            SimpleStatement assignment, boolean possible, int depth)
        {
            String key = propertyKey(property);
            if (current == UNDEFINED_VALUE || key == null || !coversRead(assignment, environments))
                return null;
            return current.keys().contains(key) ? replaceChild(current, key, assignment.getRight(), possible, depth) : current;
        }

        private static StructureKeyComposition storedChild(Expression value, Environments environments, int depth)
        {
            if (value instanceof StaticFeatureAccess access)
            {
                Variable variable = sourceVariable(access);
                Method method = EcoreUtil2.getContainerOfType(access, Method.class);
                if (variable == null || method == null || variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam
                    || EcoreUtil2.getContainerOfType(variable, Method.class) != method)
                    return null;
                List<StaticFeatureAccess> uses = ClosedIndexedValues.uses(method, variable);
                if (uses == null || uses.stream().anyMatch(use -> use != access && !ClosedIndexedValues.assignmentTarget(use)
                    && !ClosedIndexedValues.readOnlyProperty(use)))
                    return null;
            }
            else if (!(value instanceof OperatorStyleCreator)
                && !(value instanceof Invocation call && call.getMethodAccess() != null && !"?".equals(call.getMethodAccess().getName()))) //$NON-NLS-1$
                return null;
            StructureKeyComposition child = compositionAtRead(value, environments, depth);
            return child == null || child.borrowed() ? null : child;
        }

        private static StructureKeyComposition expressionComposition(Expression expression, Module module,
            Environments environments, int depth)
        {
            if (depth > MAX_COMPOSITION_DEPTH)
                return null;
            if (expression instanceof IndexAccess index && index.getSource() instanceof StaticFeatureAccess access)
            {
                StructureKeyComposition values = ClosedIndexedValues.atIndex(index, access, environments, depth);
                if (values != null)
                    return values;
            }
            if (expression instanceof IndexAccess index && index.getSource() instanceof Invocation call
                && BslInvocationTypeRules.mayReturnComputedStructure(call))
            {
                var values = computedCollectionComposition(call, environments, null);
                if (values != null)
                    return values;
            }
            String key = propertyKey(expression);
            if (key != null)
            {
                Expression receiver = propertyReceiver(expression);
                StructureKeyComposition owner = compositionAtRead(receiver, environments, depth + 1);
                StructureKeyComposition value = owner == null ? null : owner.children().get(key);
                if (value == null && expression instanceof DynamicFeatureAccess access)
                {
                    var ready = readyExpressionResolution(access, environments);
                    var structures = ready == null ? List.<TypeItem>of()
                        : ready.types().stream().filter(BslStructureInsertCommentTypes::hasStructureKeys).toList();
                    if (!structures.isEmpty() || ready == null && callTargetsCover(access.getFeatureEntries(), environments,
                        target -> target instanceof Property property && !BslLiteralValues.isPropertyNameTemplate(property)))
                        return documentedPropertyComposition(access, structures, environments, depth);
                }
                return value == null ? null : new StructureKeyComposition(value.type(), value.keys(), value.children(),
                    value.borrowed(), false, true, false, value.complete(), value.constructor());
            }
            if (expression instanceof OperatorStyleCreator creator && creator.getType() != null
                && "FixedStructure".equals(McoreUtil.getTypeName(creator.getType())) && creator.getParams().size() == 1) //$NON-NLS-1$
            {
                StructureKeyComposition source = compositionAtRead(creator.getParams().get(0), environments, depth + 1);
                return source == null ? null
                    : new StructureKeyComposition(creator.getType(), source.keys()).withCompleteness(source.complete());
            }
            if (expression instanceof Invocation invocation)
            {
                if (invocation.getMethodAccess() instanceof StaticFeatureAccess access && "?".equals(access.getName()) //$NON-NLS-1$
                    && invocation.getParams().size() == 3)
                {
                    StructureKeyComposition whenTrue = compositionAtRead(invocation.getParams().get(1), environments, depth + 1);
                    StructureKeyComposition whenFalse = compositionAtRead(invocation.getParams().get(2), environments, depth + 1);
                    if (whenTrue == null || whenFalse == null)
                        return null;
                    return union(whenTrue, whenFalse);
                }
                InteractiveTypes current = INTERACTIVE_TYPES.get();
                if (BslInvocationTypeRules.mayReturnComputedStructure(invocation))
                {
                    StructureKeyComposition computed = computedInvocationComposition(invocation, environments, current);
                    if (computed != null)
                        return computed;
                }
                List<FeatureEntry> entries = resolvedEntries(invocation.getMethodAccess());
                if (localTarget(invocation, module, environments, entries) instanceof Function function)
                {
                    if (current != null && current.nativeRead == 0 && InteractiveTypes.ready(function))
                        return current.functionResult(invocation, function, environments, true, depth + 1).composition();
                    if (function.eResource() instanceof BslResource resource && hasCompleteSyntax(function, resource))
                        return returnedComposition(function, environments, depth + 1);
                }
                if (PUBLISHING_RETURN.get() == null)
                {
                    StructureKeyComposition cached = exportedComposition(invocation, environments, entries);
                    if (cached != null)
                        return cached;
                }
            }
            return constructorComposition(expression, depth, environments);
        }

        private static StructureKeyComposition exportedComposition(Invocation call, Environments environments,
            List<FeatureEntry> entries)
        {
            if (environments == null || environments.isEmpty() || !coversRead(call, environments))
                return null;
            URI caller = call.eResource().getURI();
            Environments remaining = new Environments(environments.toArray());
            StructureKeyComposition result = null;
            boolean ready = true;
            for (FeatureEntry entry : entries)
            {
                Environments available = entry.getEnvironments();
                if (available == null)
                    return null;
                Environments applicable = environments.intersect(available);
                if (applicable.isEmpty())
                    continue;
                Object target = entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
                if (!(target instanceof BslContextDefMethod exported) || exported.eIsProxy() || !exported.isRetVal()
                    || exported.getSourceUri() == null || exported.getSourceUri().trimFragment().equals(caller))
                    return null;
                var composition = BslDocCommentComputedTypes.cachedExportedComposition(exported, applicable, call);
                if (composition == null)
                {
                    ready = false;
                    var background = EXPORTED_MEMBER_TYPES.get();
                    if (background != null)
                        background.requestComposition(exported, call, applicable);
                }
                else
                    result = result == null ? composition : union(result, composition);
                remaining = remaining.remove(available);
            }
            return ready && remaining.isEmpty() ? result : null;
        }

        private static StructureKeyComposition computedInvocationComposition(Invocation invocation,
            Environments environments, InteractiveTypes current)
        {
            return computedStructureComposition(computedResultTypes(invocation, environments, current), invocation, 0);
        }

        private static List<TypeItem> computedResultTypes(Invocation invocation, Environments environments,
            InteractiveTypes current)
        {
            List<TypeItem> ready = readyExpressionTypes(invocation, environments);
            if (ready == null && current != null)
            {
                var key = new InteractiveTypes.ExpressionKey(new InteractiveTypes.Identity(invocation),
                    current.frame, environments, current.withoutNested);
                var saved = current.expressions.get(key);
                if (saved != null)
                    ready = saved.types();
            }
            if ((ready == null || ready.isEmpty()) && !invocation.getTypes().isEmpty())
                ready = invocation.getTypes();
            return ready == null ? List.of() : ready;
        }

        private static StructureKeyComposition computedCollectionComposition(Invocation call, Environments environments,
            String requiredType)
        {
            var types = computedResultTypes(call, environments, INTERACTIVE_TYPES.get());
            StructureKeyComposition result = null;
            for (TypeItem item : types)
            {
                if (!(ForeignModuleModel.resolveForHint(item, call.eResource()) instanceof Type type)
                    || type.eIsProxy() || type.getCollectionElementTypes() == null)
                    return null;
                String name = McoreUtil.getTypeName(type);
                if (requiredType != null && !requiredType.equals(name))
                    return null;
                List<TypeItem> elements = type.getCollectionElementTypes().allTypes();
                if ("Map".equals(name)) //$NON-NLS-1$
                {
                    if (elements.size() != 1 || !(elements.get(0) instanceof Type pair) || pair.eIsProxy()
                        || pair.getContextDef() == null)
                        return null;
                    elements = pair.getContextDef().allProperties().stream().filter(property -> "Value".equals(property.getName())) //$NON-NLS-1$
                        .flatMap(property -> property.getTypes().stream()).toList();
                }
                else if (!"Array".equals(name)) //$NON-NLS-1$
                    return null;
                var value = computedStructureComposition(elements, call, 0);
                if (value == null)
                    return null;
                result = result == null ? value : union(result, value);
            }
            return result;
        }

        private static StructureKeyComposition computedStructureComposition(List<TypeItem> types, EObject context, int depth)
        {
            if (types.isEmpty() || depth >= MAX_COMPOSITION_DEPTH)
                return null;
            StructureKeyComposition result = null;
            for (TypeItem item : types)
            {
                if (!(ForeignModuleModel.resolveForHint(item, context.eResource()) instanceof Type type)
                    || !BslInvocationTypeRules.hasCompleteStructureFields(type) || !hasStructureKeys(type))
                    return null;
                Set<String> keys = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
                Map<String, StructureKeyComposition> children = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                for (Property property : type.getContextDef().getProperties())
                {
                    if (property.eIsProxy())
                        return null;
                    if (BslLiteralValues.isPropertyNameTemplate(property))
                        continue;
                    StructureKeyComposition child = computedStructureComposition(property.getTypes(), context, depth + 1);
                    for (String name : new String[] {property.getName(), property.getNameRu()})
                        if (name != null && !name.isBlank())
                        {
                            keys.add(name);
                            if (child != null)
                                children.put(name, child);
                        }
                }
                StructureKeyComposition value = new StructureKeyComposition(type, keys, children, false);
                result = result == null ? value : union(result, value);
            }
            return result;
        }

        private static StructureKeyComposition returnedComposition(Function function, Environments environments, int depth)
        {
            PublishingReturn publishing = PUBLISHING_RETURN.get();
            return publishing != null && publishing.resource == function.eResource()
                ? publishing.composition(function, environments, depth, () -> scanReturns(function, environments, depth))
                : scanReturns(function, environments, depth);
        }

        private static StructureKeyComposition scanReturns(Function function, Environments environments, int depth)
        {
            ReturnComposition result = new ReturnComposition(environments, depth);
            int budget = MAX_CONTROL_FLOW_NODES;
            for (var nodes = function.eAllContents(); nodes.hasNext();)
            {
                BslNodeLookup.checkCanceled();
                if (--budget <= 0)
                    return null;
                EObject node = nodes.next();
                if (node instanceof Expression || computedModelNode(node))
                {
                    nodes.prune();
                    continue;
                }
                if (!(node instanceof ReturnStatement returned))
                    continue;
                nodes.prune();
                if (!result.add(returned))
                    return null;
            }
            return result.complete(function);
        }

        private static StructureKeyComposition confirmedReturnComposition(Function function, StructureKeyComposition composition)
        {
            if (composition == null)
                return null;
            Module module = EcoreUtil2.getContainerOfType(function, Module.class);
            if (module == null)
                return null;
            InteractiveTypes current = INTERACTIVE_TYPES.get();
            PropertyCommentPass pass = current == null ? null : current.propertyCommentPass;
            var documented = pass != null && pass.local(module)
                ? pass.documentedStructureReturns.computeIfAbsent(function,
                    method -> DocumentedStructureReturn.from(parseMethodComment(method, module, true)))
                : DocumentedStructureReturn.from(parseMethodComment(function, module, true));
            var declared = new StructureKeyComposition(composition.type(), composition.keys(), composition.children(),
                composition.borrowed(), composition.mapValue(), composition.propertyValue(), composition.documentedAssignment(),
                composition.complete(), function);
            // Сохранённый экспорт содержит вычисленные имена. Комментарий берётся из текущей версии источника.
            if (PUBLISHING_RETURN.get() != null)
                return documented.open() ? declared.withCompleteness(false) : declared;
            return documented.apply(declared);
        }

        private static boolean openDocumentedReturn(Function function, Module module)
        {
            return DocumentedStructureReturn.from(parseMethodComment(function, module, true)).open();
        }

        private static final class ReturnComposition
        {
            private final Environments environments;
            private final int depth;
            private Environments remaining;
            private StructureKeyComposition result;

            ReturnComposition(Environments environments, int depth)
            {
                this.environments = environments;
                this.depth = depth;
                remaining = new Environments(environments.toArray());
            }

            boolean add(ReturnStatement returned)
            {
                Environmental scope = EcoreUtil2.getContainerOfType(returned, Environmental.class);
                Environments available = scope == null ? null : scope.environments();
                if (available == null)
                    return false;
                Environments applicable = environments.intersect(available);
                if (applicable.isEmpty())
                    return true;

                if (returned.getExpression() instanceof UndefinedLiteral)
                {
                    // Эта ветка не добавляет полей к составу возвращаемой структуры.
                    remaining = remaining.remove(applicable);
                    return true;
                }

                StructureKeyComposition composition;
                try
                {
                    composition = compositionAtRead(returned.getExpression(), applicable, depth);
                }
                catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
                {
                    throw canceled;
                }
                catch (RuntimeException | LinkageError ignored)
                {
                    return false;
                }
                if (composition == null)
                    return false;
                result = result == null ? composition : union(result, composition);
                remaining = remaining.remove(applicable);
                return true;
            }

            StructureKeyComposition complete(Function function)
            {
                return remaining.isEmpty() ? confirmedReturnComposition(function, result) : null;
            }
        }

        private static StructureKeyComposition constructorComposition(Expression expression)
        {
            return constructorComposition(expression, 0, null);
        }

        /** Верхняя граница состава значений локального соответствия по всем его записям. */
        private static final class ClosedIndexedValues
        {
            static StructureKeyComposition atIndex(IndexAccess index, StaticFeatureAccess access, Environments environments,
                int depth)
            {
                if (environments == null || environments.isEmpty() || assignmentTarget(index) || depth >= MAX_COMPOSITION_DEPTH)
                    return null;
                Variable variable = sourceVariable(access);
                Method method = EcoreUtil2.getContainerOfType(access, Method.class);
                if (variable == null || method == null || EcoreUtil2.getContainerOfType(variable, Method.class) != method
                    || !boundTo(access, variable))
                    return null;
                InteractiveTypes current = INTERACTIVE_TYPES.get();
                InteractiveTypes.ExpressionKey key = current == null ? null : new InteractiveTypes.ExpressionKey(
                    new InteractiveTypes.Identity(variable), current.frame, environments, current.withoutNested);
                if (current != null)
                {
                    var cached = current.indexedValues.putIfAbsent(key, java.util.Optional.empty());
                    if (cached != null)
                        return cached.orElse(null);
                }
                try
                {
                    StructureKeyComposition values = variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam
                        ? incomingValues(method, variable, environments, depth + 1)
                        : localValues(method, variable, environments, depth + 1);
                    if (current != null)
                        current.indexedValues.put(key, java.util.Optional.ofNullable(values));
                    return values;
                }
                catch (RuntimeException | LinkageError failure)
                {
                    if (current != null)
                        current.indexedValues.remove(key);
                    throw failure;
                }
            }

            private static StructureKeyComposition incomingValues(Method method, Variable variable, Environments environments,
                int depth)
            {
                Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                if (module == null || method.isExport() || !BslCallingModules.names(method).isEmpty()
                    || !readOnlyMap(method, variable))
                    return null;
                int parameter = method.getFormalParams().indexOf(variable);
                if (parameter < 0)
                    return null;
                StructureKeyComposition result = null;
                Environments remaining = new Environments(environments.toArray());
                for (var nodes = module.eAllContents(); nodes.hasNext();)
                {
                    BslNodeLookup.checkCanceled();
                    EObject node = nodes.next();
                    if (computedModelNode(node))
                    {
                        nodes.prune();
                        continue;
                    }
                    if (mayEvaluateCode(node))
                        return null;
                    if (!(node instanceof Invocation call) || !(call.getMethodAccess() instanceof StaticFeatureAccess access)
                        || !method.getName().equalsIgnoreCase(access.getName()))
                        continue;
                    Environments applicable = applicable(call, environments);
                    if (applicable == null)
                        return null;
                    if (applicable.isEmpty())
                        continue;
                    if (localTarget(call, module, applicable) != method || parameter >= call.getParams().size()
                        || !(call.getParams().get(parameter) instanceof StaticFeatureAccess argument))
                        return null;
                    Variable source = sourceVariable(argument);
                    Method caller = EcoreUtil2.getContainerOfType(argument, Method.class);
                    if (source == null || caller == null || source instanceof com._1c.g5.v8.dt.bsl.model.FormalParam
                        || !boundTo(argument, source) || EcoreUtil2.getContainerOfType(source, Method.class) != caller)
                        return null;
                    StructureKeyComposition values = localValues(caller, source, applicable, depth);
                    if (values == null || !values.mapValue())
                        return null;
                    result = result == null ? values : union(result, values);
                    remaining = remaining.remove(applicable);
                }
                return remaining.isEmpty() ? result : null;
            }

            private static StructureKeyComposition localValues(Method method, Variable variable, Environments environments,
                int depth)
            {
                List<StaticFeatureAccess> uses = uses(method, variable);
                if (uses == null)
                    return null;
                Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                boolean allocated = false;
                StructureKeyComposition result = null;
                for (StaticFeatureAccess use : uses)
                {
                    Environments applicable = applicable(use, environments);
                    if (applicable == null)
                        return null;
                    if (applicable.isEmpty())
                        continue;
                    EObject parent = use.eContainer();
                    Expression value;
                    if (assignmentTarget(use))
                    {
                        Expression right = ((SimpleStatement)parent).getRight();
                        if (right instanceof Invocation call && BslInvocationTypeRules.mayReturnComputedStructure(call))
                        {
                            StructureKeyComposition composition = computedCollectionComposition(call, applicable, "Map"); //$NON-NLS-1$
                            if (composition == null)
                            {
                                StructureKeyComposition array = computedCollectionComposition(call, applicable, "Array"); //$NON-NLS-1$
                                return array != null && uses.stream().allMatch(other -> other == use || readOnlyIndex(other, method))
                                    ? storedComposition(array, false) : null;
                            }
                            result = result == null ? composition : union(result, composition);
                            allocated = true;
                            continue;
                        }
                        if (!(right instanceof OperatorStyleCreator creator)
                            || creator.getType() == null || !"Map".equals(McoreUtil.getTypeName(creator.getType())) //$NON-NLS-1$
                            || !creator.getParams().isEmpty())
                            return null;
                        allocated = true;
                        continue;
                    }
                    if (parent instanceof IndexAccess index && index.getSource() == use)
                    {
                        if (!assignmentTarget(index))
                        {
                            if (!readOnlyValue(index, method, new HashSet<>()))
                                return null;
                            continue;
                        }
                        value = ((SimpleStatement)index.eContainer()).getRight();
                    }
                    else if (parent instanceof DynamicFeatureAccess member && member.getSource() == use
                        && member.eContainer() instanceof Invocation call && call.getMethodAccess() == member)
                    {
                        String name = member.getName();
                        if (isInsert(name) && call.getParams().size() == 2)
                            value = call.getParams().get(1);
                        else if ("Удалить".equalsIgnoreCase(name) || "Delete".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                            || "Очистить".equalsIgnoreCase(name) || "Clear".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                            || "Количество".equalsIgnoreCase(name) || "Count".equalsIgnoreCase(name)) //$NON-NLS-1$ //$NON-NLS-2$
                            continue;
                        else
                            return null;
                    }
                    else if (parent instanceof Invocation call && call.getParams().contains(use))
                    {
                        int parameter = call.getParams().indexOf(use);
                        Method target = localTarget(call, module, applicable);
                        if (target == null || parameter >= target.getFormalParams().size()
                            || !readOnlyMap(target, target.getFormalParams().get(parameter)))
                            return null;
                        continue;
                    }
                    else
                        return null;

                    StructureKeyComposition composition = compositionAtRead(value, applicable, depth);
                    if (composition == null || composition.borrowed() || !storedValueRemainsLocal(value, method, variable, applicable))
                        return null;
                    result = result == null ? composition : union(result, composition);
                }
                return allocated && result != null ? storedComposition(result, true) : null;
            }

            private static StructureKeyComposition storedComposition(StructureKeyComposition value, boolean map)
            {
                return new StructureKeyComposition(value.type(), value.keys(), Map.of(), false, map, !map, false,
                    value.complete(), value.constructor());
            }

            private static boolean readOnlyMap(Method method, Variable parameter)
            {
                List<StaticFeatureAccess> uses = uses(method, parameter);
                return uses != null && uses.stream().allMatch(use -> readOnlyIndex(use, method));
            }

            private static boolean readOnlyIndex(StaticFeatureAccess use, Method method)
            {
                return use.eContainer() instanceof IndexAccess index && index.getSource() == use
                    && !assignmentTarget(index) && readOnlyValue(index, method, new HashSet<>());
            }

            private static boolean readOnlyValue(Expression value, Method method, Set<Variable> aliases)
            {
                if (readOnlyProperty(value))
                    return true;
                if (!(value.eContainer() instanceof SimpleStatement statement) || statement.getRight() != value
                    || !(statement.getLeft() instanceof StaticFeatureAccess access))
                    return false;
                Variable alias = sourceVariable(access);
                if (alias == null || alias instanceof com._1c.g5.v8.dt.bsl.model.FormalParam
                    || EcoreUtil2.getContainerOfType(alias, Method.class) != method || aliases.size() >= MAX_COMPOSITION_DEPTH)
                    return false;
                if (!aliases.add(alias))
                    return true;
                try
                {
                    List<StaticFeatureAccess> uses = uses(method, alias);
                    return uses != null && uses.stream().allMatch(use -> assignmentTarget(use) || readOnlyValue(use, method, aliases));
                }
                finally
                {
                    aliases.remove(alias);
                }
            }

            private static boolean storedValueRemainsLocal(Expression value, Method method, Variable map, Environments environments)
            {
                if (!(value instanceof StaticFeatureAccess access))
                    return value instanceof OperatorStyleCreator || value instanceof Invocation call
                        && call.getMethodAccess() != null && !"?".equals(call.getMethodAccess().getName()); //$NON-NLS-1$
                Variable variable = sourceVariable(access);
                if (variable == null || variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam
                    || EcoreUtil2.getContainerOfType(variable, Method.class) != method)
                    return false;
                List<StaticFeatureAccess> uses = uses(method, variable);
                if (uses == null)
                    return false;
                for (StaticFeatureAccess use : uses)
                {
                    if (use == value || assignmentTarget(use) || readOnlyProperty(use))
                        continue;
                    if (use.eContainer() instanceof Invocation call && call.getParams().contains(use))
                    {
                        if (call.getMethodAccess() instanceof DynamicFeatureAccess member && isInsert(member.getName())
                            && boundTo(member.getSource(), map) && call.getParams().size() == 2 && call.getParams().get(1) == use)
                            continue;
                        if (call.getMethodAccess() instanceof StaticFeatureAccess target
                            && ("ЗаполнитьЗначенияСвойств".equalsIgnoreCase(target.getName()) //$NON-NLS-1$
                                || "FillPropertyValues".equalsIgnoreCase(target.getName())) //$NON-NLS-1$
                            && platformTargetsCover(target.getFeatureEntries(), applicable(call, environments)))
                            continue;
                    }
                    return false;
                }
                return true;
            }

            private static List<StaticFeatureAccess> uses(Method method, Variable variable)
            {
                if (!(method.eResource() instanceof BslResource resource) || !hasCompleteSyntax(method, resource))
                    return null;
                List<StaticFeatureAccess> result = new ArrayList<>();
                for (var nodes = method.eAllContents(); nodes.hasNext();)
                {
                    BslNodeLookup.checkCanceled();
                    EObject node = nodes.next();
                    if (computedModelNode(node))
                    {
                        nodes.prune();
                        continue;
                    }
                    if (mayEvaluateCode(node))
                        return null;
                    if (node instanceof StaticFeatureAccess access && namedAccess(access, variable.getName())
                        && !(access.eContainer() instanceof Invocation call && call.getMethodAccess() == access))
                    {
                        if (!boundTo(access, variable))
                            return null;
                        result.add(access);
                    }
                }
                return result;
            }

            private static boolean mayEvaluateCode(EObject object)
            {
                return object instanceof ExecuteStatement
                    || object instanceof Invocation call && call.getMethodAccess() instanceof StaticFeatureAccess access
                        && ("Вычислить".equalsIgnoreCase(access.getName()) || "Eval".equalsIgnoreCase(access.getName())); //$NON-NLS-1$ //$NON-NLS-2$
            }

            private static Environments applicable(EObject use, Environments environments)
            {
                Environmental scope = EcoreUtil2.getContainerOfType(use, Environmental.class);
                Environments available = scope == null ? null : scope.environments();
                return available == null ? null : environments.intersect(available);
            }

            private static boolean assignmentTarget(Expression expression)
            {
                return expression.eContainer() instanceof SimpleStatement assignment
                    && assignment.getLeft() == expression && assignment.getRight() != null;
            }

            private static boolean readOnlyProperty(Expression expression)
            {
                return expression.eContainer() instanceof DynamicFeatureAccess member && member.getSource() == expression
                    && !assignmentTarget(member)
                    && !(member.eContainer() instanceof Invocation call && call.getMethodAccess() == member);
            }
        }

        private static StructureKeyComposition constructorComposition(Expression expression, int depth, Environments environments)
        {
            if (depth > MAX_COMPOSITION_DEPTH || !(expression instanceof OperatorStyleCreator creator) || creator.getType() == null
                || !"Structure".equals(McoreUtil.getTypeName(creator.getType()))) //$NON-NLS-1$
                return null;
            Set<String> keys = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            Map<String, StructureKeyComposition> children = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            if (!creator.getParams().isEmpty())
            {
                if (!(creator.getParams().get(0) instanceof StringLiteral literal))
                    return null;
                String names = new DefaultStringLiteralTextProvider(literal).getText();
                if (!names.isBlank())
                {
                    int valueIndex = 1;
                    for (String part : names.split(",", -1)) //$NON-NLS-1$
                    {
                        String key = part.trim();
                        if (!ColumnRenames.IDENTIFIER.matcher(key).matches())
                            return null;
                        keys.add(key);
                        if (valueIndex < creator.getParams().size())
                        {
                            Expression value = creator.getParams().get(valueIndex);
                            StructureKeyComposition child = environments == null ? constructorComposition(value, depth + 1, null)
                                : storedChild(value, environments, depth + 1);
                            if (child != null)
                                children.put(key, child);
                        }
                        valueIndex++;
                    }
                }
            }
            return new StructureKeyComposition(creator.getType(), keys, children, false);
        }

        private static StructureKeyComposition borrowedComposition(StructureKeyComposition composition)
        {
            return new StructureKeyComposition(composition.type(), composition.keys(), Map.of(), true, composition.mapValue(),
                composition.propertyValue(), composition.documentedAssignment(), composition.complete(), composition.constructor());
        }

        private static StructureKeyComposition linkedConstructor(LinkPart link, Method method, Module module,
            Environments environments, int depth)
        {
            Function function = linkedStructureFunction(link, method, module, environments);
            if (function == null || function.getStatements().size() != 1
                || !(function.getStatements().get(0) instanceof ReturnStatement returned))
                return null;
            return confirmedReturnComposition(function, expressionComposition(returned.getExpression(), module, environments, depth));
        }

        private static Function linkedStructureFunction(LinkPart link, Method method, Module module, Environments environments)
        {
            if (link.getPartsWithOffset().size() != 1)
                return null;
            EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveTarget(link, method);
            return target instanceof Function function && EcoreUtil2.getContainerOfType(function, Module.class) == module
                && function.eResource() instanceof BslResource resource && coversRead(function, environments)
                && hasCompleteSyntax(function, resource) ? function : null;
        }

        /** Контракт параметра из одной ссылки «см.» на функцию с единственным прямым возвратом. */
        private static StructureKeyComposition documentedComposition(Variable variable, Method method, Environments environments)
        {
            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
            Function function = documentedParameterFunction(variable, method, module, environments);
            if (function == null || function.getStatements().size() != 1
                || !(function.getStatements().get(0) instanceof ReturnStatement returned))
                return null;
            StructureKeyComposition composition = confirmedReturnComposition(function, constructorComposition(returned.getExpression()));
            if (composition == null)
                return null;
            // Тип результата уже объединён системой типов. Конструктор задаёт основание для проверки полноты.
            ExpressionResolution resolution = readyExpressionResolution(function, environments);
            List<?> returnTypes = resolution == null ? null : resolution.types();
            if (returnTypes == null || returnTypes.isEmpty())
                returnTypes = BslDocCommentComputedTypes.readyNormalReturnTypes(function);
            if (returnTypes == null || returnTypes.isEmpty())
                returnTypes = BslDocCommentComputedTypes.cachedTypesFor(function);
            StructureKeyComposition entry = documentedParameterEntry(composition, returnTypes, function);
            InteractiveTypes engine = INTERACTIVE_TYPES.get();
            if (entry == null || engine == null || (SYNTAX_CHECK_PASS.get() == null && !engine.sharedExpressionTypes)
                || !(variable instanceof FormalParam parameter))
                return entry;
            Set<String> incomingKeys = engine.incomingStructureInsertions(parameter, method, module, environments).keySet();
            if (entry.keys().containsAll(incomingKeys))
                return entry;
            // Ссылка «см.» описывает начальную структуру. Вызов может передать её после добавления полей.
            Global.tempLog("bsl-structure-composition-recheck", "module=" + method.eResource().getURI()
                + " method=" + method.getName() + " parameter=" + parameter.getName()
                + " stage=caller-structure-keys added=" + incomingKeys.stream().filter(key -> !entry.keys().contains(key)).toList());
            StructureKeyComposition extended = entry.withCompleteness(false);
            for (String key : incomingKeys)
                if (!extended.keys().contains(key))
                    extended = extended.updateKey(key, true, null);
            return extended;
        }

        private static Function documentedParameterFunction(Variable variable, Method method, Module module,
            Environments environments)
        {
            if (module == null || !(method.eResource() instanceof BslResource resource))
                return null;
            var services = resource.getResourceServiceProvider();
            var provider = services == null ? null : services.get(BslMultiLineCommentDocumentationProvider.class);
            if (provider == null)
                return null;
            boolean oldFormat = oldCommentFormat(module);
            var parameter = documentedParameter(variable, BslCommentUtils.parseTemplateComment(method, oldFormat, provider));
            int sections = parameter == null ? 0 : parameter.getTypeSections().size();
            // Новый разбор EDT может оставить «Параметр - см. Функция» без секции типа.
            boolean fallback = !oldFormat && sections == 0;
            if (fallback)
                parameter = documentedParameter(variable, BslCommentUtils.parseTemplateComment(method, true, provider));
            int selectedSections = parameter == null ? 0 : parameter.getTypeSections().size();
            if (selectedSections != 1)
                return null;
            TypeSection section = parameter.getTypeSections().iterator().next();
            var definitions = section.getTypeDefinitions();
            if (definitions.size() > 1 || definitions.stream().anyMatch(type ->
                !(type instanceof TypeSection.LinkContainsTypeDefinition) || !type.getFieldDefinitionExtension().isEmpty()))
                return null;
            List<PropertySeeLink> links = new ArrayList<>();
            collectSeeLinks(section, method, new LinkedHashSet<>(), links);
            if (definitions.size() == 1 && links.isEmpty()
                && definitions.get(0) instanceof TypeSection.LinkContainsTypeDefinition linkDefinition)
                links.add(new PropertySeeLink(method, linkDefinition.getLink()));
            return links.size() == 1 ? linkedStructureFunction(links.get(0).link(), method, module, environments) : null;
        }

        private static StructureKeyComposition documentedParameterEntry(StructureKeyComposition constructor,
            List<?> returnTypes, EObject context)
        {
            if (constructor == null || constructor.keys().isEmpty())
                return null;
            Set<String> keys = structureKeysFromTypes(returnTypes, context);
            if (keys == null || !keys.containsAll(constructor.keys()))
                return null;
            // Состав задан декларацией параметра. Дальше отслеживаем присваивания и передачу самой структуры.
            return new StructureKeyComposition(constructor.type(), keys, Map.of(), false, false, false, false,
                constructor.complete(), constructor.constructor());
        }

        private static TypeSection.FieldDefinition documentedParameter(Variable variable, BslDocumentationComment comment)
        {
            return comment == null || comment.getParametersSection() == null ? null
                : comment.getParametersSection().getParameterByName(variable.getName());
        }
    }

    private static InteractiveTypesScope suspendInteractiveTypes()
    {
        InteractiveTypes previous = INTERACTIVE_TYPES.get();
        INTERACTIVE_TYPES.remove();
        return new InteractiveTypesScope(previous);
    }

    static final class InteractiveTypesScope implements AutoCloseable
    {
        private final InteractiveTypes previous;

        InteractiveTypesScope(InteractiveTypes previous)
        {
            this.previous = previous;
        }

        @Override
        public void close()
        {
            if (previous == null)
                INTERACTIVE_TYPES.remove();
            else
                INTERACTIVE_TYPES.set(previous);
        }
    }

    /** Уточняет только запрошенное выражение; состояния проверки и модель AST не изменяет. */
    private static final class InteractiveTypes
    {
        private record Identity(EObject object)
        {
            @Override public int hashCode() { return System.identityHashCode(object); }
            @Override public boolean equals(Object other) { return other instanceof Identity key && object == key.object; }
        }
        private record ExpressionKey(Identity expression, Frame frame, Environments environments, boolean withoutNested) {}
        private record VariableKey(Identity variable, int offset, Frame frame, Environments environments, boolean withoutNested) {}
        private record CallKey(Identity method, List<List<Identity>> arguments, Environments environments,
            Identity lightCall, Frame lightCaller) {}
        private record FunctionResult(List<TypeItem> types, StructureKeyComposition composition, boolean compositionComputed)
        {
            private static final FunctionResult EMPTY = new FunctionResult(List.of(), null, false);
        }
        private record InvocationResult(List<TypeItem> types, StructureKeyComposition composition)
        {
            InvocationResult
            {
                types = List.copyOf(types);
            }

            InvocationResult(List<TypeItem> types)
            {
                this(types, null);
            }
        }
        private record ExpressionResult(List<TypeItem> types, List<Property> properties,
            StructureKeyComposition composition, boolean compositionComputed) {}
        private record PropertyBinding(Identity property, Environments environments) {}
        private record ReceiverReadiness(List<PropertyBinding> bindings, List<TypeItem> types,
            boolean receiverCached, long revision) {}
        private record Assignment(int end, int stateOffset, Expression value) {}
        private record Loop(Variable variable, Expression collection, int start, int end) {}

        private static final class Frame
        {
            final java.util.Map<Variable, List<TypeItem>> parameters = new java.util.IdentityHashMap<>();
            Map<Variable, Expression> argumentExpressions;
            Frame caller;
            Environments callerEnvironments;
        }

        private final java.util.function.BooleanSupplier canceled;
        private java.util.function.Consumer<EObject> observe = object -> {};
        private final Map<ExpressionKey, ExpressionResult> expressions = new java.util.HashMap<>();
        private final java.util.Map<VariableKey, List<TypeItem>> variables = new java.util.HashMap<>();
        private final java.util.Map<ExpressionKey, List<TypeItem>> properties = new java.util.HashMap<>();
        private PropertyCommentPass propertyCommentPass;
        private final Set<ExpressionKey> activeProperties = new HashSet<>();
        private final Set<ExpressionKey> activeExpressions = new HashSet<>();
        private final Set<ExpressionKey> activeCompositions = new HashSet<>();
        private final Set<VariableKey> activeVariables = new HashSet<>();
        private final Set<Method> activeMethods = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        private final java.util.Map<CallKey, FunctionResult> returns = new java.util.HashMap<>();
        private final Map<ExpressionKey, java.util.Optional<StructureKeyComposition>> indexedValues = new java.util.HashMap<>();
        private final java.util.Map<Method, Plan> plans = new java.util.IdentityHashMap<>();
        /** Индекс только завершённых обходов; порядок вызовов каждого метода совпадает с AST. */
        private final java.util.Map<Module, java.util.Map<Method, List<Invocation>>> calls = new java.util.IdentityHashMap<>();
        private final Map<FormalParam, Map<Environments, Map<String, Invocation>>> incomingStructureInsertions =
            new IdentityHashMap<>();
        private final java.util.Map<Method, List<org.eclipse.core.resources.IFile>> callingModules =
            new java.util.IdentityHashMap<>();
        private final java.util.Map<String, List<List<TypeItem>>> callingModuleTypes = new java.util.HashMap<>();
        private final Set<String> activeCallingModules = new HashSet<>();
        private boolean computingCallingModules;
        private boolean withReturnComposition;
        private boolean withoutNested;
        private boolean sharedExpressionTypes;
        private Resource sharedResource;
        private Map<TypeQuery, ExpressionResolution> completedSharedTypes;
        private final Frame rootFrame = new Frame();
        private Frame frame = rootFrame;
        private int nativeRead;
        private boolean receiverOnly;
        private Expression receiver;
        private Environments receiverEnvironments;
        private int receiverStart;
        private int receiverEnd;

        InteractiveTypes(java.util.function.BooleanSupplier canceled)
        {
            this.canceled = canceled == null ? () -> Thread.currentThread().isInterrupted() : canceled;
        }

        private boolean acceptsExpression(EObject object)
        {
            return receiver == null || receiver == object || EcoreUtil.isAncestor(receiver, object);
        }

        private boolean acceptsVariable(Variable variable, int offset)
        {
            return receiver == null || variable.eResource() == receiver.eResource()
                && offset >= receiverStart && offset < receiverEnd;
        }

        private void check()
        {
            BslNodeLookup.checkCanceled();
            if (Thread.currentThread().isInterrupted() || canceled != null && canceled.getAsBoolean())
                throw new org.eclipse.core.runtime.OperationCanceledException();
        }

        private static boolean ready(EObject object)
        {
            return object != null && (!(object.eResource() instanceof com._1c.g5.v8.dt.bsl.resource.BslResource resource)
                || resource.isLinkedBatch() || resource.getContextHolder() != null);
        }

        private List<TypeItem> nativeTypes(EObject object, Environments environments, List<TypeItem> provided)
        {
            observe.accept(object);
            if (provided != null)
                return provided;
            if (!ready(object) || !(object.eResource() instanceof XtextResource resource))
                return object instanceof Expression expression ? new ArrayList<>(expression.getTypes()) : List.of();
            nativeRead++;
            try
            {
                List<TypeItem> result = BslLiteralValues.measureLiteralValidationEdtTypes(
                    () -> resource.getResourceServiceProvider().get(TypesComputer.class).computeTypes(object, environments));
                if (sharedExpressionTypes && object instanceof DynamicFeatureAccess access
                    && !(access.eContainer() instanceof Invocation call && call.getMethodAccess() == access))
                    return withUntypedValueColumn(result, access);
                return result == null ? List.of() : result;
            }
            finally
            {
                nativeRead--;
            }
        }

        List<TypeItem> expression(EObject object, Environments environments, List<TypeItem> provided, boolean shallow)
        {
            boolean previous = withoutNested;
            withoutNested = shallow;
            try
            {
                return expression(object, environments, provided);
            }
            finally
            {
                withoutNested = previous;
            }
        }

        List<TypeItem> expression(EObject object, Environments environments, List<TypeItem> provided)
        {
            check();
            observe.accept(object);
            // Штатный TypesComputer допускает null (без ограничения сред),
            // локальные сборщики используют containsAny и требуют явный ALL.
            if (environments == null)
            {
                environments = Environments.ALL;
            }
            if (!ready(object))
                return nativeTypes(object, environments, provided);
            ExpressionKey key = new ExpressionKey(new Identity(object), frame, environments, withoutNested);
            ValidationTypeRepeats repeats = ValidationTypeRepeats.current(object);
            ExpressionResult cached = expressions.get(key);
            if (cached != null && cached.types() != null)
            {
                if (repeats != null)
                    repeats.refinedCacheHits++;
                publishExpressionResolution(key, cached.types(), cached.properties());
                return cached.types();
            }
            if (!activeExpressions.add(key))
                return nativeTypes(object, environments, provided);
            try
            {
                if (object instanceof Invocation call)
                {
                    InvocationResult result = invocation(call, environments, provided);
                    rememberTypes(key, result.types(), result.composition());
                    recordRefinedCalculation(repeats, object, key, provided);
                    return result.types();
                }
                List<TypeItem> inferred = List.of();
                DocumentedReturnFields memberFields = object instanceof DynamicFeatureAccess
                    ? new DocumentedReturnFields() : null;
                List<Property> resolvedProperties = sharedExpressionTypes && frame == rootFrame
                    && object instanceof DynamicFeatureAccess ? new ArrayList<>() : null;
                ValidationTypeRepeats trace = null;
                ReceiverReadiness readiness = null;
                boolean inferredBindingsMatch = false;
                long receiverNanos = 0;
                if (object instanceof StaticFeatureAccess access && sourceVariable(access) != null)
                    inferred = variable(sourceVariable(access), position(access), environments, provided);
                else if (object instanceof IndexAccess index)
                    inferred = indexed(index, environments);
                else if (object instanceof DynamicFeatureAccess access)
                {
                    trace = withoutNested ? ValidationTypeRepeats.CURRENT.get() : null;
                    if (trace != null && trace.tracedForEachCollection != null && access.eResource() != null)
                        readiness = receiverReadiness(access, environments);
                    List<Property> found = readiness != null && resolvedProperties == null
                        ? new ArrayList<>() : resolvedProperties;
                    long started = readiness == null ? 0 : System.nanoTime();
                    List<TypeItem> owners = receiverTypes(access, environments);
                    if (readiness != null)
                        receiverNanos = System.nanoTime() - started;
                    inferred = members(owners, access.getName(), access, false, environments, memberFields, found);
                    if (readiness != null)
                    {
                        Set<Identity> expected = new HashSet<>();
                        for (PropertyBinding binding : readiness.bindings())
                            expected.add(binding.property());
                        Set<Identity> actual = new HashSet<>();
                        for (Property property : found)
                            actual.add(new Identity(property));
                        inferredBindingsMatch = expected.equals(actual);
                    }
                }
                else if (object instanceof com._1c.g5.v8.dt.bsl.model.Function function)
                    inferred = methodReturns(function, environments);
                // Свойство и индекс имеют специальные правила EDT; сохраняем их результат.
                boolean preserveNative = object instanceof DynamicFeatureAccess || object instanceof IndexAccess;
                List<TypeItem> nativeResult = preserveNative || inferred.isEmpty()
                    ? nativeTypes(object, environments, provided) : List.of();
                if (object instanceof DynamicFeatureAccess access && isColumnCollection(access)
                    && inferred.stream().anyMatch(type -> type.eContainer() instanceof TypeContainerDef)
                    && inferred.stream().allMatch(InteractiveTypes::isTreeColumnCollection))
                    nativeResult = nativeResult.stream().filter(type -> !isTreeColumnCollection(type)).toList();
                if (resolvedProperties != null && resolvedProperties.isEmpty() && !nativeResult.isEmpty()
                    && object instanceof DynamicFeatureAccess access)
                {
                    // EDT сохраняет FeatureEntries при расчёте типов динамического обращения.
                    for (FeatureEntry entry : access.getFeatureEntries())
                        if (entry.getFeature() instanceof Property property
                            && (entry.getEnvironments() == null || entry.getEnvironments().containsAny(environments)))
                            resolvedProperties.add(property);
                }
                List<TypeItem> result = preserveNative
                    ? merge(nativeResult, inferred, object instanceof DynamicFeatureAccess access ? access : null)
                    : inferred.isEmpty() ? nativeResult : inferred;
                if (object instanceof DynamicFeatureAccess access)
                {
                    // Готовый тип EDT может содержать «Произвольный» от свойства до подстановки описания.
                    result = memberFields.applyTo(result, inferred);
                    if (ArrayElementTypes.hasDocumentedElements(inferred, access))
                        result = result.stream().filter(type -> !ArrayElementTypes.untypedArray(type, access)).toList();
                    if ("Менеджер".equalsIgnoreCase(access.getName()) && access.eResource() != null
                        && access.eResource().getURI().toString().contains("ВыгрузкаЗагрузкаДанныхXML"))
                        Global.tempLog("bsl-doc-return-arbitrary", "interactive member offset=" + position(access)
                            + " native=" + nativeResult.stream().map(McoreUtil::getTypeName).toList()
                            + " inferred=" + inferred.stream().map(McoreUtil::getTypeName).toList()
                            + " documentedReplacement=" + memberFields.replaced + " allConcrete=" + memberFields.allConcrete
                            + " merged=" + result.stream().map(McoreUtil::getTypeName).toList());
                    result = TypeOfBranchNarrowing.narrow(result, access);
                    // merge сохраняет штатный тип свойства. У «Ключ» и «ЗначениеКопирования»
                    // это РегистрСведенийЗапись, и он остаётся в строке «Тип:». Здесь штатная запись вытесняется.
                    Object replaced = DynamicFeatureAccessComputerHook.correctInformationRegisterKeyType(
                        result, access.getName());
                    if (replaced instanceof List<?> corrected && replaced != result)
                    {
                        List<TypeItem> types = new ArrayList<>();
                        for (Object item : corrected)
                            if (item instanceof TypeItem type)
                                types.add(type);
                        result = types;
                    }
                }
                else if (object instanceof StaticFeatureAccess access && sourceVariable(access) != null)
                {
                    Variable variable = sourceVariable(access);
                    // Готовый тип внутри ветки уже сужен, а объединение с типом присваивания его теряет.
                    result = TypeOfBranchNarrowing.narrow(result, access);
                    if (!withoutNested)
                        result = ColumnRenames.withPropertyTableColumns(result, variable, access, environments);
                    if (receiverOnly && receiver == null)
                        result = structureKeysForCompletion(result, access, variable, environments);
                    if (sharedExpressionTypes && !withoutNested && frame == rootFrame
                        && variable instanceof FormalParam parameter && access.eContainer() instanceof DynamicFeatureAccess member
                        && member.getSource() == access)
                        result = withIncomingStructureMembers(result, access, parameter, environments);
                }
                if (!withoutNested && (withReturnComposition || object == receiver) && object instanceof Expression source
                    && (source instanceof IndexAccess || source instanceof StaticFeatureAccess || source instanceof DynamicFeatureAccess)
                    && result.stream().anyMatch(type -> "Arbitrary".equals(moduleTypeName(type))) //$NON-NLS-1$
                    && result.stream().allMatch(BslStructureInsertCommentTypes::possiblyStructureValue)
                    && (result.stream().anyMatch(BslStructureInsertCommentTypes::hasStructureKeys)
                        || propertyReceiverTypeIsStructure(source, environments)))
                {
                    StructureKeyComposition composition = ClosedStructureKeys.compositionAtRead(source, environments, 0);
                    if (composition != null && composition.storedValue())
                    {
                        result = new ArrayList<>(result);
                        result.removeIf(type -> "Arbitrary".equals(moduleTypeName(type))); //$NON-NLS-1$
                        if (result.stream().noneMatch(BslStructureInsertCommentTypes::hasStructureKeys))
                            result.add(composition.type());
                        if (source instanceof IndexAccess && composition.mapValue()
                            && result.stream().noneMatch(type -> "Undefined".equals(moduleTypeName(type)))) //$NON-NLS-1$
                        {
                            TypeItem undefined = platformType(source, "Undefined"); //$NON-NLS-1$
                            if (undefined != null)
                                result.add(undefined);
                        }
                    }
                }
                result = List.copyOf(result);
                if (readiness != null && object instanceof DynamicFeatureAccess access)
                {
                    Resource accessResource = access.eResource();
                    boolean bindingReady = !readiness.bindings().isEmpty();
                    boolean bindingConfirmed = bindingReady && inferredBindingsMatch && accessResource != null
                        && readiness.bindings().equals(propertyBindings(access, environments))
                        && readiness.revision() == FunctionReturnTypes.knownContextRevision(accessResource.getURI());
                    boolean typesReady = !readiness.types().isEmpty();
                    boolean typesMatch = typesReady && sameTypeReferences(readiness.types(), result);
                    boolean argumentContext = frame != rootFrame;
                    // Сравниваем только результат типов. Обновления модели штатным расчётом здесь не оцениваются.
                    boolean candidate = bindingConfirmed && typesMatch && !argumentContext && nativeRead == 0
                        && accessResource == sharedResource;
                    trace.recordReceiverTransition(access, environments, bindingReady, bindingConfirmed, typesReady,
                        typesMatch, readiness.receiverCached(), argumentContext, candidate, receiverNanos);
                }
                rememberTypes(key, result, null, resolvedProperties == null ? List.of() : List.copyOf(resolvedProperties));
                recordRefinedCalculation(repeats, object, key, provided);
                return result;
            }
            finally
            {
                activeExpressions.remove(key);
            }
        }

        private boolean propertyReceiverTypeIsStructure(Expression source, Environments environments)
        {
            Expression owner = ClosedStructureKeys.propertyReceiver(source);
            return owner != null && expression(owner, environments, null).stream()
                .anyMatch(BslStructureInsertCommentTypes::hasStructureKeys);
        }

        private List<TypeItem> receiverTypes(DynamicFeatureAccess access, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_RECEIVER,
                () -> fullReceiverTypes(access.getSource(), environments));
        }

        private ReceiverReadiness receiverReadiness(DynamicFeatureAccess access, Environments environments)
        {
            long revision = FunctionReturnTypes.knownContextRevision(access.eResource().getURI());
            ExpressionResult readyReceiver = expressions.get(new ExpressionKey(new Identity(access.getSource()),
                frame, environments, false));
            boolean receiverCached = readyReceiver != null && readyReceiver.types() != null;
            List<PropertyBinding> bindings = propertyBindings(access, environments);
            List<TypeItem> types = new ArrayList<>();
            Set<TypeItem> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            for (PropertyBinding binding : bindings)
            {
                List<TypeItem> cached = properties.get(new ExpressionKey(binding.property(), frame, environments, true));
                if (cached == null || cached.isEmpty() || cached.stream().anyMatch(TypeItem::eIsProxy))
                    return new ReceiverReadiness(bindings, List.of(), receiverCached, revision);
                appendDistinctTypes(types, seen, cached);
            }
            return new ReceiverReadiness(bindings, types, receiverCached, revision);
        }

        private static List<PropertyBinding> propertyBindings(DynamicFeatureAccess access, Environments environments)
        {
            if (!access.eIsSet(BslPackage.Literals.DYNAMIC_FEATURE_ACCESS__FEATURE_ENTRIES))
                return List.of();
            List<PropertyBinding> bindings = new ArrayList<>();
            Environments uncovered = environments;
            for (FeatureEntry entry : access.getFeatureEntries())
            {
                if (entry == null || entry.eIsProxy())
                    return List.of();
                Environments available = entry.getEnvironments();
                if (available != null && !available.containsAny(environments))
                    continue;
                if (!(entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof Property property)
                    || property.eIsProxy())
                    return List.of();
                bindings.add(new PropertyBinding(new Identity(property), available));
                if (uncovered != null)
                    uncovered = available == null ? null : uncovered.remove(available);
            }
            return uncovered == null || uncovered.isEmpty() ? bindings : List.of();
        }

        private static boolean sameTypeReferences(List<TypeItem> first, List<TypeItem> second)
        {
            if (first.size() != second.size())
                return false;
            for (int index = 0; index < first.size(); index++)
                if (first.get(index) != second.get(index))
                    return false;
            return true;
        }

        private static boolean isTreeColumnCollection(TypeItem type)
        {
            return "ValueTreeColumnCollection".equals(McoreUtil.getTypeName(type)); //$NON-NLS-1$
        }

        private List<TypeItem> fullReceiverTypes(Expression source, Environments environments)
        {
            if (!withoutNested)
                return expression(source, environments, null);
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.FULL_RECEIVER_IN_LIGHT_TYPE,
                () -> expression(source, environments, null, false));
        }

        private void rememberTypes(ExpressionKey key, List<TypeItem> types, StructureKeyComposition composition)
        {
            rememberTypes(key, types, composition, List.of());
        }

        private void rememberTypes(ExpressionKey key, List<TypeItem> types, StructureKeyComposition composition,
            List<Property> properties)
        {
            publishExpressionResolution(key, types, properties);
            ExpressionResult saved = expressions.get(key);
            if (composition != null || saved == null)
                expressions.put(key, new ExpressionResult(types, properties, composition, composition != null));
            else
                expressions.put(key, new ExpressionResult(types, properties, saved.composition(), saved.compositionComputed()));
        }

        private void publishExpressionResolution(ExpressionKey key, List<TypeItem> types, List<Property> properties)
        {
            EObject expression = key.expression().object();
            if (completedSharedTypes != null && key.frame() == rootFrame && expression.eResource() == sharedResource)
                completedSharedTypes.put(new TypeQuery(expression, key.environments(), -1, key.withoutNested()),
                    new ExpressionResolution(List.copyOf(types), properties));
        }

        private StructureKeyComposition composition(Expression source, Environments environments, int depth)
        {
            Environments effective = environments == null ? Environments.ALL : environments;
            ExpressionKey key = new ExpressionKey(new Identity(source), frame, effective, withoutNested);
            ExpressionResult saved = expressions.get(key);
            if (saved != null && saved.compositionComputed())
                return saved.composition();
            if (!activeCompositions.add(key))
                return null;
            try
            {
                StructureKeyComposition composition = ClosedStructureKeys.computeAtRead(source, (BslResource)source.eResource(),
                    effective, depth);
                saved = expressions.get(key);
                if (composition == null && saved != null && saved.compositionComputed())
                    return saved.composition();
                expressions.put(key, new ExpressionResult(saved == null ? null : saved.types(),
                    saved == null ? List.of() : saved.properties(), composition, true));
                return composition;
            }
            finally
            {
                activeCompositions.remove(key);
            }
        }

        private void recordRefinedCalculation(ValidationTypeRepeats repeats, EObject object, ExpressionKey key,
            List<TypeItem> provided)
        {
            if (repeats == null)
                return;
            if (provided == null)
                repeats.computed((Expression)object, key.environments(), key.frame(), true);
            else
                repeats.refinedWithProvidedTypes++;
        }

        private List<TypeItem> variableForHint(Variable variable, int offset, Environments environments)
        {
            int effective = offset;
            if (variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam)
            {
                Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
                if (method != null)
                {
                    Plan plan = methodPlan(method);
                    List<Assignment> assignments = plan.assignments.getOrDefault(variable, List.of());
                    if (!assignments.isEmpty())
                        effective = assignments.get(assignments.size() - 1).end;
                }
            }
            return variable(variable, effective, environments, null);
        }

        List<TypeItem> variable(Variable variable, int offset, Environments environments, List<TypeItem> provided)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_VARIABLE,
                () -> computeVariable(variable, offset, environments, provided));
        }

        /** Состояние после КонецЕсли связано с состояниями в конце достижимых веток. */
        private List<Assignment> reachingAssignments(Variable variable, List<Assignment> assignments, Method method,
            int offset, Environments environments)
        {
            var collector = variable.getTypeStateProvider();
            var provider = collector == null ? null : collector.get(TypeSystemMode.NORMAL);
            if (provider == null && collector != null)
                provider = collector.get(TypeSystemMode.LIGHT);
            List<VariableTypeState> states = provider == null ? List.of()
                : provider.getNearestByOffset(environments, offset);
            List<Branch> readPath = branchPathAt(method, offset);
            Map<Integer, Assignment> byOffset = new HashMap<>();
            for (Assignment assignment : assignments)
                if (assignment.end <= offset)
                    byOffset.put(assignment.stateOffset, assignment);

            var pending = new ArrayDeque<>(states);
            Set<VariableTypeState> visited = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            Set<Assignment> reaching = new LinkedHashSet<>();
            while (!pending.isEmpty())
            {
                check();
                VariableTypeState state = pending.removeFirst();
                if (!visited.add(state) || state.getVariable() != variable
                    || !state.getEnvironments().containsAny(environments))
                    continue;
                Assignment assignment = byOffset.get(state.getOffset() + state.getBlockOffset());
                if (assignment != null)
                {
                    if (!conflicts(branchPath(assignment.value, method), readPath))
                        reaching.add(assignment);
                }
                else
                    for (var child : state.getChildState())
                        if (child instanceof VariableTypeState source && source.getVariable() == variable)
                            pending.addLast(source);
            }
            if (traceConditionalVariable(variable))
                Global.tempLog("bsl-conditional-variable-types", "offset=" + offset + " states="
                    + states.stream().map(state -> state.getOffset() + state.getBlockOffset()).toList()
                    + " visited=" + visited.size() + " candidates=" + byOffset.keySet()
                    + " reaching=" + reaching.stream().map(Assignment::stateOffset).toList());
            return List.copyOf(reaching);
        }

        private static boolean traceConditionalVariable(Variable variable)
        {
            return "ИзмененныеЗаписи".equalsIgnoreCase(variable.getName()) && variable.eResource() != null
                && variable.eResource().getURI().toString().contains("НапоминанияПользователя");
        }

        private List<TypeItem> conditionalAssignmentTypes(List<Assignment> assignments, Variable variable,
            Environments environments)
        {
            List<TypeItem> types = new ArrayList<>();
            for (Assignment assignment : assignments)
            {
                Environments branchEnvironments = environments.intersect(
                    BslLiteralValues.memberValidationEnvironments(assignment.value));
                if (branchEnvironments.isEmpty())
                    continue;
                List<TypeItem> documented = BslDocCommentComputedTypes.replacedAssignmentTypes(
                    assignment.value, variable, assignment.stateOffset, branchEnvironments);
                List<TypeItem> branchTypes = documented;
                if (documented.isEmpty()
                    || !BslDocCommentComputedTypes.forcesAssignmentType((SimpleStatement)assignment.value.eContainer()))
                {
                    List<TypeItem> inferred = expression(assignment.value, branchEnvironments, null);
                    branchTypes = documented.isEmpty() ? inferred : narrowAssignmentTypes(inferred, documented);
                }
                add(types, branchTypes);
                if (traceConditionalVariable(variable))
                    Global.tempLog("bsl-conditional-variable-types", "assignment=" + assignment.stateOffset
                        + " environments=" + branchEnvironments + " types="
                        + branchTypes.stream().map(McoreUtil::getTypeName).toList());
            }
            return types;
        }

        private List<TypeItem> computeVariable(Variable variable, int offset, Environments environments, List<TypeItem> provided)
        {
            check();
            boolean trace = traceAddressTypes(variable, variable.getName());
            observe.accept(variable);
            if (environments == null)
            {
                environments = Environments.ALL;
            }
            VariableKey key = new VariableKey(new Identity(variable), offset, frame, environments, withoutNested);
            List<TypeItem> cached = variables.get(key);
            boolean traceContext = ContextParameterTrace.parameter(variable);
            if (traceContext)
                ContextParameterTrace.write(variable.eResource(), "variable.read parameter=" + ContextParameterTrace.id(variable)
                    + " offset=" + offset + " engine=" + ContextParameterTrace.id(this)
                    + " frame=" + ContextParameterTrace.id(frame) + " environments=" + environments
                    + " types=" + ContextParameterTrace.types(cached));
            if (cached != null)
                return cached;
            List<TypeItem> comment = BslDocCommentComputedTypes.iteratorCommentTypes(variable);
            if (trace)
                Global.tempLog("bsl-address-type-chain", "variable name=" + variable.getName() + " offset=" + offset
                    + " variableId=" + System.identityHashCode(variable) + " ready=" + ready(variable)
                    + " iteratorComment=" + comment.stream().map(McoreUtil::getTypeName).toList());
            if (!comment.isEmpty())
            {
                List<TypeItem> nativeTypes = variableNative(variable, offset, environments, provided);
                List<TypeItem> filtered = List.copyOf(filterTypesByCommentMask(nativeTypes, comment));
                List<TypeItem> iteratorResult = filtered.isEmpty() ? List.copyOf(comment) : filtered;
                variables.put(key, iteratorResult);
                return iteratorResult;
            }
            if (!activeVariables.add(key))
                return variableNative(variable, offset, environments, provided);
            try
            {
                if (!ready(variable))
                    return variableNative(variable, offset, environments, provided);
                Method declaringMethod = EcoreUtil2.getContainerOfType(variable, Method.class);
                boolean moduleVariable = declaringMethod == null;
                Method method = moduleVariable ? moduleVariableMethodAt(variable, offset) : declaringMethod;
                if (method == null)
                    return variableNative(variable, offset, environments, provided);
                Plan plan = methodPlan(method);
                Assignment assignment = null;
                List<Assignment> candidates = plan.assignments.getOrDefault(variable, List.of());
                for (Assignment candidate : candidates)
                    if (candidate.end <= offset && (assignment == null || candidate.end > assignment.end))
                        assignment = candidate;
                List<Assignment> reaching = List.of();
                if (!moduleVariable && assignment != null && !branchPath(assignment.value, method).isEmpty())
                {
                    reaching = reachingAssignments(variable, candidates, method, offset, environments);
                    if (reaching.size() == 1)
                        assignment = reaching.get(0);
                }
                boolean mergedBranches = reaching.size() > 1;
                int from = assignment == null ? -1 : assignment.end;
                if (assignment != null && !mergedBranches)
                {
                    List<TypeItem> replaced = BslDocCommentComputedTypes.replacedAssignmentTypes(
                        assignment.value, variable, offset, environments);
                    if (!replaced.isEmpty())
                    {
                        List<TypeItem> basis = replaced;
                        if (!BslDocCommentComputedTypes.forcesAssignmentType((SimpleStatement)assignment.value.eContainer()))
                        {
                            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                            boolean linkedForm = assignment.value instanceof Invocation invocation
                                && replaced.stream().anyMatch(type -> BslFormTypePresentation.text(type) != null)
                                && hasAssignmentSeeLink(invocation, method, module);
                            if (!linkedForm)
                                basis = narrowAssignmentTypes(expression(assignment.value, environments, null), replaced);
                        }
                        basis = structureProperties(basis, variable, method, offset, from,
                            environments, plan);
                        basis = annotatedProperties(basis, variable, offset, from,
                            environments, plan);
                        List<TypeItem> result = List.copyOf(completionVariableStructureKeys(
                            localVariableTypes(basis, variable, offset, environments, withoutNested),
                            variable, offset, environments));
                        variables.put(key, result);
                        return result;
                    }
                }
                if (moduleVariable)
                {
                    if (sharedExpressionTypes && assignment != null && assignment.value instanceof Invocation invocation
                        && BslInvocationTypeRules.mayReturnComputedStructure(invocation))
                        expression(invocation, environments, null);
                    List<TypeItem> nativeBasis = variableNative(variable, offset, environments, provided);
                    if (provided != null || assignment == null)
                        nativeBasis = moduleVariableAssignmentTypes(nativeBasis, variable, offset, environments);
                    nativeBasis = structureProperties(nativeBasis, variable, method, offset, from, environments, plan);
                    // Присваивание в этом методе задаёт тип само. Без него переменная модуля
                    // несёт вложения из других методов, без отбора по директиве.
                    if (assignment == null)
                    {
                        if (withoutNested)
                            return nativeBasis;
                        if (nativeBasis.stream().anyMatch(type -> "Array".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                            nativeBasis = ArrayElementTypes.infer(nativeBasis, variable, offset, environments);
                        nativeBasis = CollectionValueTypes.infer(nativeBasis, variable, offset, environments);
                        List<TypeItem> result = List.copyOf(nativeBasis);
                        variables.put(key, result);
                        return result;
                    }
                    if (!plan.changes.containsKey(variable))
                        return nativeBasis;
                    List<TypeItem> assigned = expression(assignment.value, environments, null).stream()
                        .filter(CollectionValueTypes::supports).toList();
                    List<TypeItem> result = assigned.isEmpty() ? nativeBasis : merge(nativeBasis, assigned);
                    if (!withoutNested && !assigned.isEmpty())
                        result = CollectionValueTypes.infer(result, variable, offset, environments);
                    result = List.copyOf(result);
                    variables.put(key, result);
                    return result;
                }
                List<TypeItem> inferred = List.of();
                boolean documentedLoopElements = false;
                if (mergedBranches)
                    inferred = conditionalAssignmentTypes(reaching, variable, environments);
                else if (assignment != null)
                    inferred = expression(assignment.value, environments, null);
                else if (frame.parameters.containsKey(variable))
                    inferred = parameterTypes(variable);
                else
                {
                    Loop activeLoop = null;
                    // Вложенный цикл может использовать ту же переменную, что и внешний.
                    for (Loop loop : plan.loops)
                    {
                        if (loop.variable != variable || offset < loop.start || offset > loop.end)
                            continue;
                        if (activeLoop == null || loop.start > activeLoop.start)
                            activeLoop = loop;
                    }
                    if (activeLoop != null)
                    {
                        List<TypeItem> collection = expression(activeLoop.collection, environments, null, false);
                        inferred = elements(collection, activeLoop.collection, environments);
                        documentedLoopElements = !inferred.isEmpty()
                            && inferred.stream().noneMatch(BslDocCommentComputedTypes::arbitraryReturnType)
                            && collection.stream().allMatch(type -> "Array".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
                            && ArrayElementTypes.hasDocumentedElements(collection, activeLoop.collection);
                        if (trace)
                            Global.tempLog("bsl-address-type-chain", "loop name=" + variable.getName() + " offset=" + offset
                                + " collectionOffset=" + position(activeLoop.collection) + " collectionTypes="
                                + collection.stream().map(McoreUtil::getTypeName).toList()
                                + " elementTypes=" + inferred.stream().map(McoreUtil::getTypeName).toList());
                    }
                    else if (trace)
                        Global.tempLog("bsl-address-type-chain", "loop name=" + variable.getName() + " offset=" + offset
                            + " candidates=" + plan.loops.stream().map(loop -> System.identityHashCode(loop.variable)
                                + ":" + loop.start + "-" + loop.end).toList());
                }
                boolean inferredFromCalls = inferred.isEmpty()
                    && variable instanceof com._1c.g5.v8.dt.bsl.model.FormalParam;
                if (inferredFromCalls)
                {
                    var param = (com._1c.g5.v8.dt.bsl.model.FormalParam)variable;
                    inferred = incoming(param, method, environments);
                }
                boolean changed = plan.changes.getOrDefault(variable, List.of()).stream()
                    .anyMatch(position -> position > from && position <= offset);
                List<TypeItem> result;
                if (inferred.isEmpty())
                    result = structureProperties(variableNative(variable, offset, environments, provided),
                        variable, method, offset, from, environments, plan);
                else if (!changed && frame.parameters.containsKey(variable))
                    result = inferred;
                else
                {
                    // Уточняем объединённую основу: переименование должно перенести тип
                    // готовой колонки EDT, а не создать пустую колонку у типа из «Новый».
                    List<TypeItem> nativeBasis = variableNative(variable, offset, environments, provided);
                    Module module = EcoreUtil2.getContainerOfType(method, Module.class);
                    List<String> sideNames = assignment == null || mergedBranches ? List.of()
                        : assignmentCommentTypeNames(assignment.value, module);
                    // Ссылка «см.» задаёт контекст конкретной формы. Сопоставление по
                    // имени платформенного типа теряет этот контекст при объединении.
                    boolean keptFormType = !mergedBranches && assignment != null && assignment.value instanceof Invocation invocation
                        && hasAssignmentSeeLink(invocation, method, module) && nativeBasis != null && nativeBasis.stream()
                        .anyMatch(type -> BslFormTypePresentation.text(type) != null);
                    List<TypeItem> basis;
                    if (keptFormType)
                        basis = nativeBasis;
                    else if (!sideNames.isEmpty())
                        basis = filterTypesByCommentMask(inferred, nativeBasis);
                    else
                    {
                        List<TypeItem> documented = inferredFromCalls && assignment == null
                            ? BslDocCommentComputedTypes.documentedParameterOverArbitrary(method, module, variable.getName(),
                                nativeBasis, inferred)
                            : null;
                        if (documented == null)
                            basis = merge(nativeBasis, inferred);
                        else if (BslDocCommentComputedTypes.pureArbitraryReturn(inferred))
                            basis = documented;
                        else
                            basis = merge(documented, inferred);
                    }
                    basis = structureProperties(basis, variable, method, offset, from, environments, plan);
                    basis = annotatedProperties(basis, variable, offset, from, environments, plan);
                    result = localVariableTypes(basis, variable, offset, environments, withoutNested);
                }
                // Штатное состояние цикла ещё хранит тип элемента массива до раскрытия ссылки.
                if (documentedLoopElements)
                    result = result.stream().filter(type -> !BslDocCommentComputedTypes.arbitraryReturnType(type)).toList();
                result = List.copyOf(completionVariableStructureKeys(result, variable, offset, environments));
                variables.put(key, result);
                if (traceContext)
                    ContextParameterTrace.write(variable.eResource(), "variable.publish parameter="
                        + ContextParameterTrace.id(variable) + " offset=" + offset + " engine=" + ContextParameterTrace.id(this)
                        + " frame=" + ContextParameterTrace.id(frame) + " environments=" + environments
                        + " inferred=" + ContextParameterTrace.types(inferred) + " types=" + ContextParameterTrace.types(result));
                return result;
            }
            finally
            {
                activeVariables.remove(key);
            }
        }

        private final java.util.Map<ExpressionKey, List<TypeItem>> annotationTypes = new java.util.HashMap<>();

        private enum StructureOperation { INSERT, DELETE, CLEAR }

        private record StructureWrite(int start, int end, StructureOperation operation, String key, String normalizedKey,
            StringLiteral definition, Expression value, Environments environments, List<Branch> path,
            Map<EObject, EStructuralFeature> groupingBlocks) {}

        private record StructureField(StructureWrite write, List<TypeItem> types, int localOffset) {}

        private record StructureRead(boolean found, List<Branch> path, Map<EObject, EStructuralFeature> groupingBlocks)
        {
            boolean inSameGroupingBlocks(StructureWrite write)
            {
                if (!found || write.groupingBlocks() == null)
                    return false;
                for (var block : write.groupingBlocks().entrySet())
                    if (!groupingBlocks.containsKey(block.getKey()) || groupingBlocks.get(block.getKey()) != block.getValue())
                        return false;
                return true;
            }
        }

        /** Запись под препроцессором не считается безусловной даже при совпадении остальных блоков. */
        private static Map<EObject, EStructuralFeature> structureGroupingBlocks(EObject object, Method method, boolean write)
        {
            Map<EObject, EStructuralFeature> blocks = null;
            for (EObject child = object; child != null && child != method && child.eContainer() != null;
                child = child.eContainer())
            {
                EObject parent = child.eContainer();
                if (write && parent instanceof com._1c.g5.v8.dt.bsl.model.IfPreprocessor)
                    return null;
                if (parent instanceof com._1c.g5.v8.dt.bsl.model.LoopStatement
                    || parent instanceof com._1c.g5.v8.dt.bsl.model.TryExceptStatement)
                {
                    if (blocks == null)
                        blocks = new IdentityHashMap<>();
                    blocks.put(parent, child.eContainingFeature());
                }
            }
            return blocks == null ? Map.of() : blocks;
        }

        /** Параметр получает состав структуры из аргумента, затем учитываются записи до точки чтения. */
        private List<TypeItem> structureProperties(List<TypeItem> types, Variable variable, Method method,
            int offset, int from, Environments environments, Plan plan)
        {
            List<StructureWrite> writes = plan.structureWrites.get(variable);
            if (withoutNested || writes == null || types == null
                || types.stream().noneMatch(InteractiveTypes::mutableStructure))
                return types;
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_STRUCTURE_WRITES,
                () -> applyStructureWrites(types, variable, method, offset, from, environments, plan, writes));
        }

        private List<TypeItem> applyStructureWrites(List<TypeItem> types, Variable variable, Method method,
            int offset, int from, Environments environments, Plan plan, List<StructureWrite> writes)
        {
            StructureRead read = BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.STRUCTURE_READ_POINT,
                () -> plan.structureReadAt(method, offset));
            Map<String, List<StructureWrite>> byKey = BslLiteralValues.measureRefinedTypes(
                BslLiteralValues.ValidationPhase.STRUCTURE_SELECT_WRITES,
                () -> reachingStructureWrites(writes, read, offset, from, environments));
            if (byKey.isEmpty())
                return types;
            List<StructureField> fields = BslLiteralValues.measureRefinedTypes(
                BslLiteralValues.ValidationPhase.STRUCTURE_FIELD_TYPES,
                () -> structureFieldTypes(byKey, environments, method));
            StructureMaterializer materializer = new StructureMaterializer(method);
            List<TypeItem> result = new ArrayList<>(types.size());
            for (TypeItem item : types)
            {
                check();
                Type copy = BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.STRUCTURE_COPY_TYPE,
                    () -> copyStructureForWrites(item, variable, materializer));
                result.add(copy == null ? item : BslLiteralValues.measureRefinedTypes(
                    BslLiteralValues.ValidationPhase.STRUCTURE_BUILD_FIELDS,
                    () -> materializer.addFields(copy, fields)));
            }
            return result;
        }

        private Map<String, List<StructureWrite>> reachingStructureWrites(List<StructureWrite> writes, StructureRead read,
            int offset, int from, Environments environments)
        {
            Map<String, List<StructureWrite>> byKey = new java.util.LinkedHashMap<>();
            for (StructureWrite write : writes)
            {
                check();
                if (write.start() < from || write.end() > offset || conflicts(write.path(), read.path())
                    || !write.environments().containsAny(environments))
                    continue;
                boolean definite = read.path().containsAll(write.path()) && write.environments().containsAll(environments)
                    && read.inSameGroupingBlocks(write);
                String key = write.normalizedKey();
                switch (write.operation())
                {
                    case INSERT ->
                    {
                        if (definite)
                            byKey.remove(key);
                        byKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(write);
                    }
                    case DELETE ->
                    {
                        if (definite && key != null)
                            byKey.remove(key);
                    }
                    case CLEAR ->
                    {
                        if (definite)
                            byKey.clear();
                    }
                }
            }
            return byKey;
        }

        private List<StructureField> structureFieldTypes(Map<String, List<StructureWrite>> byKey,
            Environments environments, Method method)
        {
            List<StructureField> fields = new ArrayList<>(byKey.size());
            ICompositeNode methodNode = method == null ? null : NodeModelUtils.findActualNodeFor(method);
            int methodOffset = methodNode == null ? -1 : methodNode.getTotalOffset();
            for (List<StructureWrite> candidates : byKey.values())
            {
                List<TypeItem> valueTypes = new ArrayList<>();
                for (StructureWrite write : candidates)
                {
                    check();
                    if (write.value() != null)
                        add(valueTypes, expression(write.value(), environments.intersect(write.environments()), null));
                }
                StructureWrite latest = candidates.get(candidates.size() - 1);
                ICompositeNode source = methodNode == null || latest.definition() == null ? null
                    : NodeModelUtils.findActualNodeFor(latest.definition());
                fields.add(new StructureField(latest, valueTypes,
                    source == null ? -1 : source.getOffset() - methodOffset));
            }
            return fields;
        }

        private static Type copyStructureForWrites(TypeItem item, Variable variable, StructureMaterializer materializer)
        {
            if (!mutableStructure(item) || !(EcoreUtil.resolve(item, variable) instanceof Type structure)
                || structure.eIsProxy() || structure.getContextDef() == null || structure.getContextDef().eIsProxy())
                return null;
            return materializer.copy(structure);
        }

        /** Буферы живут только до материализации альтернатив одного чтения. */
        private static final class StructureMaterializer
        {
            private final Method method;
            private ContextDefWithRefItem ownReferenceContext;
            private String moduleUri;

            StructureMaterializer(Method method)
            {
                this.method = method;
            }

            Type copy(Type original)
            {
                Type copy = BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.STRUCTURE_CLONE_MODEL,
                    () -> EcoreUtil2.cloneWithProxies(original));
                ownReferenceContext = BslLiteralValues.measureRefinedTypes(
                    BslLiteralValues.ValidationPhase.STRUCTURE_COPY_CONTEXT, () -> ownStructureContext(copy));
                return copy;
            }

            Type addFields(Type copy, List<StructureField> fields)
            {
                for (StructureField field : fields)
                {
                    if (field.localOffset() < 0)
                    {
                        StructureWrite write = field.write();
                        ColumnRenames.addProperty(copy, write.key(), write.definition(), method,
                            true, field.types(), !field.types().isEmpty(), true);
                        continue;
                    }
                    String name = field.write().key();
                    ContextDef context = copy.getContextDef();
                    List<Property> existing = matchingProperties(context, name);
                    if (field.types().isEmpty() && !existing.isEmpty())
                        continue;
                    DerivedProperty property = ColumnRenames.createColumnProperty(name, true, field.types(), true, existing);
                    BslDerivedPropertySource source = BslFactory.eINSTANCE.createBslDerivedPropertySource();
                    source.setMethodName(method.getName());
                    if (moduleUri == null)
                        moduleUri = EcoreUtil.getURI(method.eResource().getContents().get(0)).trimFragment().toString();
                    source.setModuleUri(moduleUri);
                    source.setLocalOffset(field.localOffset());
                    property.setSource(source);
                    // Ссылочный контекст создан для этой копии. Остальные части модели его не разделяют.
                    if (context == ownReferenceContext)
                    {
                        ownReferenceContext.getRefProperties().removeAll(existing);
                        ownReferenceContext.getProperties().removeAll(existing);
                        ownReferenceContext.getProperties().add(property);
                    }
                    else
                        ColumnRenames.putColumnProperty(copy, existing, property);
                }
                return copy;
            }

            private static List<Property> matchingProperties(ContextDef context, String name)
            {
                List<Property> result = new ArrayList<>();
                if (context.eClass() == McorePackage.Literals.CONTEXT_DEF_WITH_REF_ITEM
                    && context instanceof ContextDefWithRefItem referenced && context.getRefContextDefs().isEmpty())
                {
                    collectMatches(referenced.getRefProperties(), name, result);
                    collectMatches(context.getProperties(), name, result);
                }
                else if (context.eClass() == McorePackage.Literals.CONTEXT_DEF && context.getRefContextDefs().isEmpty())
                    collectMatches(context.getProperties(), name, result);
                else
                    collectMatches(context.allProperties(), name, result);
                return result;
            }

            private static void collectMatches(List<Property> properties, String name, List<Property> result)
            {
                for (Property property : properties)
                    if (name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                        result.add(property);
            }
        }

        private static boolean mutableStructure(TypeItem type)
        {
            return "Structure".equals(moduleTypeName(type)); //$NON-NLS-1$
        }

        private List<TypeItem> completionVariableStructureKeys(List<TypeItem> types, Variable variable, int offset,
            Environments environments)
        {
            return receiverOnly && receiver instanceof StaticFeatureAccess access
                && acceptsVariable(variable, offset) && sourceVariable(access) == variable
                    ? structureKeysForCompletion(types, access, variable, environments) : types;
        }

        private List<TypeItem> structureKeysForCompletion(List<TypeItem> types, StaticFeatureAccess access,
            Variable variable, Environments environments)
        {
            if (types.stream().noneMatch(InteractiveTypes::mutableStructure))
                return types;
            return structureKeysForCompletion(types, access,
                ClosedStructureKeys.reachingInsertions(access, variable, environments), environments);
        }

        private List<TypeItem> withIncomingStructureMembers(List<TypeItem> types, StaticFeatureAccess access,
            FormalParam parameter, Environments environments)
        {
            if (types.stream().noneMatch(InteractiveTypes::mutableStructure))
                return types;
            Method method = EcoreUtil2.getContainerOfType(parameter, Method.class);
            Module module = method == null ? null : EcoreUtil2.getContainerOfType(method, Module.class);
            if (module == null)
                return types;
            int offset = position(access);
            if (methodPlan(method).assignments.getOrDefault(parameter, List.of()).stream()
                .anyMatch(assignment -> assignment.end() <= offset))
                return types;
            var incoming = incomingStructureInsertions(parameter, method, module, environments);
            if (incoming.isEmpty())
                return types;
            StructureKeyComposition current = ClosedStructureKeys.compositionAtRead(access, environments, 0);
            if (current == null)
                return types;
            Map<String, Invocation> reaching = new LinkedHashMap<>();
            incoming.forEach((name, insertion) ->
            {
                if (current.keys().contains(name))
                    reaching.put(name, insertion);
            });
            if (!reaching.isEmpty())
                Global.tempLog("bsl-assist-ready-receiver", "caller-insertions resource=" + access.eResource().getURI()
                    + " method=" + method.getName() + " offset=" + offset + " fields=" + reaching.keySet());
            return structureKeysForCompletion(types, access, reaching, environments);
        }

        private List<TypeItem> structureKeysForCompletion(List<TypeItem> types, StaticFeatureAccess access,
            Map<String, Invocation> insertions, Environments environments)
        {
            if (insertions.isEmpty())
                return types;
            List<TypeItem> result = new ArrayList<>(types.size());
            for (TypeItem item : types)
            {
                check();
                if (!mutableStructure(item) || !(EcoreUtil.resolve(item, access) instanceof Type structure)
                    || structure.eIsProxy() || structure.getContextDef() == null || structure.getContextDef().eIsProxy())
                {
                    result.add(item);
                    continue;
                }
                Type copy = null;
                for (var entry : insertions.entrySet())
                {
                    if (hasProperty(structure, entry.getKey()))
                        continue;
                    Invocation call = entry.getValue();
                    Method method = EcoreUtil2.getContainerOfType(call, Method.class);
                    StringLiteral definition = insertedKeyLiteral(call);
                    if (method == null || definition == null || NodeModelUtils.findActualNodeFor(definition) == null
                        || NodeModelUtils.findActualNodeFor(method) == null)
                        continue;
                    if (copy == null)
                        copy = structureCopy(structure);
                    List<TypeItem> values = List.of();
                    Expression value = call.getParams().size() > 1 ? call.getParams().get(1) : null;
                    if (value != null)
                        values = value.getTypes().isEmpty() ? nativeTypes(value, environments, null) : value.getTypes();
                    ColumnRenames.addProperty(copy, entry.getKey(), definition, method, true, values, false, false);
                }
                result.add(copy == null ? item : copy);
            }
            return result;
        }

        private static Type structureCopy(Type structure)
        {
            Type copy = EcoreUtil2.cloneWithProxies(structure);
            ownStructureContext(copy);
            return copy;
        }

        private static ContextDefWithRefItem ownStructureContext(Type copy)
        {
            ContextDef context = copy.getContextDef();
            if (context.eContainer() != copy)
            {
                ContextDefWithRefItem own = McoreFactory.eINSTANCE.createContextDefWithRefItem();
                own.setEnvironments(context.getEnvironments());
                own.getRefMethods().addAll(context.allMethods());
                own.getRefProperties().addAll(context.allProperties());
                copy.setContextDef(own);
                return own;
            }
            return null;
        }

        private static boolean hasAssignmentSeeLink(Invocation invocation, Method method, Module module)
        {
            try
            {
                List<PropertySeeLink> links = new ArrayList<>();
                collectReturnSeeLinks(sideCommentReturnSection(invocation, module), method,
                    new java.util.LinkedHashSet<>(), links);
                return !links.isEmpty();
            }
            catch (RuntimeException ignored)
            {
                return false;
            }
        }

        /** Ссылки бокового комментария считаются только в текущем фоновом запросе редактора. */
        private List<TypeItem> annotatedProperties(List<TypeItem> types, Variable variable, int offset, int from,
            Environments environments, Plan plan)
        {
            if (withoutNested)
                return types;
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_PROPERTY_ANNOTATIONS,
                () -> computeAnnotatedProperties(types, variable, offset, from, environments, plan));
        }

        private List<TypeItem> computeAnnotatedProperties(List<TypeItem> types, Variable variable, int offset, int from,
            Environments environments, Plan plan)
        {
            List<TypeItem> result = types;
            for (Invocation call : plan.annotations.getOrDefault(variable, List.of()))
            {
                check();
                ICompositeNode node = NodeModelUtils.findActualNodeFor(call);
                if (node == null || node.getOffset() < from || node.getEndOffset() > offset)
                    continue;
                String key = insertedKey(call);
                if (key == null)
                    continue;
                ExpressionKey cacheKey = new ExpressionKey(new Identity(call), frame, environments, withoutNested);
                List<TypeItem> values = annotationTypes.get(cacheKey);
                if (values == null)
                {
                    Method method = EcoreUtil2.getContainerOfType(call, Method.class);
                    Module module = EcoreUtil2.getContainerOfType(call, Module.class);
                    List<PropertySeeLink> links = new ArrayList<>();
                    collectReturnSeeLinks(sideCommentReturnSection(call, module), method,
                        new java.util.LinkedHashSet<>(), links);
                    values = new ArrayList<>();
                    for (PropertySeeLink link : links)
                    {
                        check();
                        EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveTarget(link.link(), link.method());
                        if (target != null && !target.eIsProxy() && ready(target))
                            add(values, expression(target, environments, null));
                    }
                    values = List.copyOf(values);
                    annotationTypes.put(cacheKey, values);
                }
                if (values.isEmpty())
                    continue;
                List<TypeItem> updated = new ArrayList<>();
                for (TypeItem item : result)
                {
                    check();
                    updated.add(withAnnotatedProperty(item, key, values));
                }
                result = updated;
            }
            return result;
        }

        private static TypeItem withAnnotatedProperty(TypeItem item, String key, List<TypeItem> values)
        {
            if (!(item instanceof Type type) || type.eIsProxy())
                return item;
            boolean own = hasProperty(type, key);
            boolean rows = type.getCollectionElementTypes() != null
                && type.getCollectionElementTypes().allTypes().stream()
                    .anyMatch(element -> element instanceof Type row && !row.eIsProxy() && hasProperty(row, key));
            if (!own && !rows)
                return item;
            Type copy = EcoreUtil2.cloneWithProxies(type);
            if (own)
                fillAnnotatedProperty(copy, copy, key, values);
            if (rows)
            {
                TypeContainer elements = ColumnRenames.ownTypes(copy, copy.getCollectionElementTypes(),
                    copy::setCollectionElementTypes);
                if (elements != null)
                    for (TypeItem element : elements.allTypes())
                        if (element instanceof Type row)
                            fillAnnotatedProperty(copy, row, key, values);
            }
            return copy;
        }

        private static boolean hasProperty(Type type, String key)
        {
            return type.getContextDef() != null && type.getContextDef().allProperties().stream()
                .anyMatch(property -> key.equalsIgnoreCase(property.getName()) || key.equalsIgnoreCase(property.getNameRu()));
        }

        private static void fillAnnotatedProperty(Type owner, Type type, String key, List<TypeItem> values)
        {
            if (type.getContextDef() == null)
                return;
            for (Property property : new ArrayList<>(type.getContextDef().allProperties()))
                if (key.equalsIgnoreCase(property.getName()) || key.equalsIgnoreCase(property.getNameRu()))
                {
                    Property copy = property;
                    if (!EcoreUtil.isAncestor(owner, property))
                    {
                        copy = EcoreUtil2.cloneWithProxies(property);
                        type.getContextDef().getProperties().add(copy);
                    }
                    List<TypeItem> combined = new ArrayList<>(copy.getTypes());
                    add(combined, values);
                    TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                    container.getTypes().addAll(combined);
                    copy.setTypeContainer(container);
                }
        }

        private List<TypeItem> variableNative(Variable variable, int offset, Environments environments, List<TypeItem> provided)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_VARIABLE_STATE,
                () -> readVariableState(variable, offset, environments, provided));
        }

        private List<TypeItem> readVariableState(Variable variable, int offset, Environments environments, List<TypeItem> provided)
        {
            if (provided != null)
                return provided;
            nativeRead++;
            try
            {
                return TypeSystemUtil.getVariableTypesAtOffset(variable, offset, environments);
            }
            finally
            {
                nativeRead--;
            }
        }

        /** ПолучитьМакет / ПолучитьОбщийМакет: конкретный макет не склеивается с сигнатурой метода. */
        private static boolean templateCall(Invocation call)
        {
            if (call.getMethodAccess() == null || call.getMethodAccess().getName() == null)
                return false;
            String name = call.getMethodAccess().getName();
            return "ПолучитьМакет".equalsIgnoreCase(name) || "GetTemplate".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                || "ПолучитьОбщийМакет".equalsIgnoreCase(name) || "GetCommonTemplate".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private InvocationResult invocation(Invocation call, Environments environments, List<TypeItem> provided)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_CALL,
                () -> computeInvocation(call, environments, provided));
        }

        private InvocationResult computeInvocation(Invocation call, Environments environments, List<TypeItem> provided)
        {
            if (withoutNested)
            {
                List<TypeItem> propertyTypes = structurePropertyTypes(call, environments);
                if (!propertyTypes.isEmpty())
                    return new InvocationResult(propertyTypes);
            }
            // Иначе сигнатура Выгрузить (таблица и дерево) сливается с типом из плана,
            // и список после точки показывает оба родителя.
            List<TypeItem> planned = BslLiteralValues.measureRefinedTypes(
                BslLiteralValues.ValidationPhase.REFINED_QUERY_CALL, () -> BslQueryResultTypes.typesOf(call));
            if (!planned.isEmpty())
                return new InvocationResult(planned);
            List<TypeItem> compositionOutput = BslLiteralValues.measureRefinedTypes(
                BslLiteralValues.ValidationPhase.REFINED_CALL_OUTPUT, () ->
                    BslInvocationTypeRules.compositionOutputTypes(call, argument -> withoutNested
                        ? BslLiteralValues.measureFullOutputTargetInLightType(() -> expression(argument, environments, null, false))
                        : expression(argument, environments, null, false)));
            if (!compositionOutput.isEmpty())
                return new InvocationResult(compositionOutput);
            if (BslInvocationTypeRules.isAttributesValuesInvocation(call))
            {
                List<TypeItem> calculated = nativeTypes(call, environments, provided);
                boolean computed = calculated.stream().anyMatch(BslInvocationTypeRules::isComputedAttributesValues);
                if (computed)
                    return new InvocationResult(calculated);
                provided = calculated;
            }
            List<FeatureEntry> entries = List.of();
            if (call.getMethodAccess() instanceof StaticFeatureAccess access)
                entries = access.getFeatureEntries();
            else if (call.getMethodAccess() instanceof DynamicFeatureAccess access)
                entries = access.getFeatureEntries();
            if (call.getMethodAccess() != null && traceAddressTypes(call, call.getMethodAccess().getName()))
                Global.tempLog("bsl-address-type-chain", "call offset=" + position(call) + " receiverOnly=" + receiverOnly
                    + " nativeRead=" + nativeRead + " activeMethods=" + activeMethods.size()
                    + " thread=" + Thread.currentThread().getName() + " environments=" + environments
                    + " entries=" + entries.stream().map(entry -> {
                        EObject feature = entry.getFeature();
                        return feature instanceof BslContextDefMethod exported
                            ? "exported:" + exported.isRetVal() + ":" + exported.getSourceUri()
                            : feature == null ? "null" : feature.eClass().getName() + ":proxy=" + feature.eIsProxy();
                    }).toList());
            List<TypeItem> inferred = new ArrayList<>();
            StructureKeyComposition composition = null;
            boolean collectComposition = withReturnComposition && !withoutNested;
            Environments remaining = collectComposition ? new Environments(environments.toArray()) : null;
            for (FeatureEntry entry : entries)
            {
                EObject feature = entry.getFeature();
                FunctionResult result = FunctionResult.EMPTY;
                if (feature instanceof Function function && ready(function))
                    result = BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_FUNCTION_CALL,
                        () -> functionResult(call, function, environments, collectComposition, 0));
                else if (feature instanceof BslContextDefMethod exported && exported.isRetVal())
                    result = exportedCall(call, exported, environments);
                add(inferred, result.types());
                if (remaining == null)
                    continue;
                Environments available = entry.getEnvironments();
                if (available == null)
                    remaining = null;
                else if (available.containsAny(environments))
                {
                    if (result.composition() == null)
                        remaining = null;
                    else
                    {
                        composition = composition == null ? result.composition()
                            : ClosedStructureKeys.union(composition, result.composition());
                        remaining = remaining.remove(available);
                    }
                }
            }
            if (remaining == null || !remaining.isEmpty())
                composition = null;
            List<TypeItem> owners = List.of();
            if (inferred.isEmpty() && call.getMethodAccess() instanceof DynamicFeatureAccess access)
            {
                owners = receiverTypes(access, environments);
                List<TypeItem> projected = BslInvocationTypeRules.interactiveColumnProjection(call, access, owners);
                if (projected != null)
                    return new InvocationResult(projected);
                add(inferred, members(owners, access.getName(), call, true, environments));
            }
            List<TypeItem> nativeResult = nativeTypes(call, environments, provided);
            if (BslInvocationTypeRules.mayReturnComputedStructure(call) && !nativeResult.isEmpty()
                && nativeResult.stream().allMatch(BslInvocationTypeRules::hasCompleteStructureFields))
                return new InvocationResult(nativeResult);
            // Сохраняем состав выгрузки и его полноту без слияния с общим типом из сигнатуры.
            if (nativeResult.stream().anyMatch(BslInvocationTypeRules::isComputedUnload))
                return new InvocationResult(nativeResult);
            // Сигнатура ПолучитьМакет — «ТабличныйДокумент | ТекстовыйДокумент».
            // Вычислитель уже оставил тип конкретного макета; слияние вернуло бы пару.
            if (templateCall(call) && nativeResult.size() == 1)
                return new InvocationResult(nativeResult);
            List<TypeItem> computed = owners.isEmpty() ? null
                : BslInvocationTypeRules.interactiveCollectionAdd(call, owners, inferred, nativeResult);
            if (computed != null)
                return new InvocationResult(computed);
            List<TypeItem> result = merge(nativeResult, inferred);
            if (call.getMethodAccess() instanceof DynamicFeatureAccess access)
            {
                if (!withoutNested)
                    result = tableRowResults(call, access, owners, result);
                return new InvocationResult(metadataFindTypes(result, access, owners), composition);
            }
            return new InvocationResult(result, composition);
        }

        /** Результат операций со строками берёт схему получателя, включая колонки, добавленные позже конструктора. */
        private List<TypeItem> tableRowResults(Invocation call, DynamicFeatureAccess access, List<TypeItem> owners,
            List<TypeItem> types)
        {
            String name = access.getName();
            boolean array = "НайтиСтроки".equalsIgnoreCase(name) || "FindRows".equalsIgnoreCase(name);
            if (!array && !BslQueryResultTypes.returnsUnloadedRow(name) && !isInsert(name)
                && !"Добавить".equalsIgnoreCase(name) && !"Add".equalsIgnoreCase(name))
                return types;
            boolean rowResult = array ? types.stream().anyMatch(type -> "Array".equals(moduleTypeName(type)))
                : BslQueryResultTypes.hasUnloadedRow(types);
            List<TypeItem> result = rowResult ? projectTableRows(call, owners, types, name, array) : types;
            return result;
        }

        private List<TypeItem> projectTableRows(Invocation call, List<TypeItem> owners, List<TypeItem> types,
            String name, boolean array)
        {
            List<TypeItem> rows = new ArrayList<>();
            for (TypeItem owner : owners)
            {
                check();
                if (!(ForeignModuleModel.resolveForHint(owner, call.eResource()) instanceof Type table))
                    continue;
                TypeContainer elements = ColumnRenames.isTable(table) ? ColumnRenames.rows(table)
                    : "ValueTreeRowCollection".equals(moduleTypeName(table)) ? table.getCollectionElementTypes() : null;
                if (elements != null)
                    for (TypeItem element : elements.allTypes())
                        if (rowHasColumns(element))
                            add(rows, List.of(element));
            }
            if (rows.isEmpty())
                return types;

            List<TypeItem> result = new ArrayList<>(types);
            if (array)
            {
                if (!(call.eResource() instanceof XtextResource resource))
                    return types;
                IRuntimeVersionSupport versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
                Version version = versions == null ? Version.LATEST : versions.getRuntimeVersionOrDefault(call, Version.LATEST);
                IEObjectProvider provider = IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
                if (provider == null)
                    return types;
                Type projected = TypeSystemUtil.createExtendedArrayType(rows, provider, call);
                if (projected == null)
                    return types;
                result.removeIf(type -> "Array".equals(moduleTypeName(type))
                    && (!(type instanceof Type existing) || existing.getCollectionElementTypes() == null
                        || existing.getCollectionElementTypes().allTypes().stream().noneMatch(InteractiveTypes::rowHasColumns)));
                result.add(0, projected);
            }
            else
            {
                Set<String> rowNames = new HashSet<>();
                rows.forEach(row -> rowNames.add(moduleTypeName(row)));
                result.removeIf(type -> rowNames.contains(moduleTypeName(type)) && !rowHasColumns(type));
                result.addAll(0, rows);
            }
            dropRepeatedTypes(result);
            return result;
        }

        private static boolean rowHasColumns(TypeItem item)
        {
            return item instanceof Type row && !row.eIsProxy() && row.getContextDef() != null
                && row.getContextDef().allProperties().stream().anyMatch(DerivedProperty.class::isInstance);
        }

        /** Аналог {@code ВычислитьТипФункцииСФактПараметрами} из {@code ирКлсПолеТекстаПрограммы} в ИР. */
        private FunctionResult functionResult(Invocation call, Function function, Environments environments,
            boolean withComposition, int depth)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_ARGUMENTS,
                () -> computeFunctionResult(call, function, environments, withComposition, depth));
        }

        private FunctionResult computeFunctionResult(Invocation call, Function function, Environments environments,
            boolean withComposition, int depth)
        {
            if (activeMethods.contains(function))
                return FunctionResult.EMPTY;
            Frame arguments = new Frame();
            if (withoutNested)
            {
                arguments.argumentExpressions = new IdentityHashMap<>();
                arguments.caller = frame;
                arguments.callerEnvironments = environments;
            }
            List<List<Identity>> identities = new ArrayList<>();
            for (int index = 0; index < function.getFormalParams().size(); index++)
            {
                Expression argument = index < call.getParams().size() ? call.getParams().get(index) : null;
                var parameter = function.getFormalParams().get(index);
                List<TypeItem> types = argument != null ? expression(argument, environments, null) : List.of();
                arguments.parameters.put(parameter, types);
                if (withoutNested && argument != null)
                    arguments.argumentExpressions.put(parameter, argument);
                identities.add(types.stream().map(Identity::new).toList());
            }
            CallKey key = new CallKey(new Identity(function), identities, environments,
                withoutNested ? new Identity(call) : null, withoutNested ? frame : null);
            FunctionResult cached = returns.get(key);
            boolean reusable = cached != null && (!withComposition || cached.compositionComputed());
            ValidationTypeRepeats repeats = ValidationTypeRepeats.current(call);
            if (repeats != null)
            {
                if (withoutNested)
                {
                    if (reusable)
                        repeats.functionArgumentCacheHits++;
                    else
                        repeats.functionArgumentCacheMisses++;
                }
                else if (reusable)
                    repeats.functionTypeCacheHits++;
                else
                    repeats.functionTypeCacheMisses++;
            }
            if (reusable)
                return cached;
            Frame previous = frame;
            frame = arguments;
            try
            {
                FunctionResult result = methodReturnResult(function, environments, cached, withComposition, depth);
                returns.put(key, result);
                return result;
            }
            finally
            {
                frame = previous;
            }
        }

        private List<TypeItem> parameterTypes(Variable variable)
        {
            Expression argument = withoutNested || frame.argumentExpressions == null
                ? null : frame.argumentExpressions.get(variable);
            if (argument == null)
                return frame.parameters.get(variable);
            Frame arguments = frame;
            frame = arguments.caller;
            try
            {
                return expression(argument, arguments.callerEnvironments, null);
            }
            finally
            {
                frame = arguments;
            }
        }

        private FunctionResult exportedCall(Invocation call, BslContextDefMethod exported, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_EXPORTED_CALL,
                () -> computeExportedCall(call, exported, environments));
        }

        private FunctionResult computeExportedCall(Invocation call, BslContextDefMethod exported, Environments environments)
        {
            URI sourceUri = exported.getSourceUri();
            Module caller = EcoreUtil2.getContainerOfType(call, Module.class);
            if (traceAddressTypes(call, exported.getName()))
                Global.tempLog("bsl-address-type-chain", "exported offset=" + position(call) + " source=" + sourceUri
                    + " receiverOnly=" + receiverOnly + " activeMethods=" + activeMethods.size()
                    + " preparing=" + (EXPORTED_MEMBER_TYPES.get() != null) + " thread=" + Thread.currentThread().getName());
            if (sourceUri == null || caller == null)
                return FunctionResult.EMPTY;
            URI uri = sourceUri.trimFragment();
            Resource callerResource = caller.eResource();
            Method declared = callerResource != null && uri.equals(callerResource.getURI())
                ? methodNamed(caller, exported.getName()) : null;
            if (declared instanceof Function function && ready(function))
            {
                return functionResult(call, function, environments, withReturnComposition && !withoutNested, 0);
            }
            // Фоновый расчёт членов может прийти к вызову через индекс или тип переменной цикла.
            if (!receiverOnly || !activeMethods.isEmpty() || org.eclipse.swt.widgets.Display.getCurrent() != null)
            {
                return FunctionResult.EMPTY;
            }
            if (receiver == null || receiver == call)
                return externalFunctionTypes(call, exported, environments, uri);
            FunctionResult result = null;
            try
            {
                result = externalFunctionTypes(call, exported, environments, uri);
                return result;
            }
            finally
            {
                ExportedMemberTypesPreparation preparation = EXPORTED_MEMBER_TYPES.get();
                Global.tempLog("bsl-exported-receiver-call", "module=" + (callerResource != null ? callerResource.getURI() : null)
                    + " callOffset=" + position(call) + " receiverOffset=" + position(receiver) + " source=" + sourceUri
                    + " queued=" + (preparation != null && !preparation.prepared && preparation.modules.containsKey(uri))
                    + " typeCount=" + (result != null ? result.types().size() : -1));
            }
        }

        private FunctionResult externalFunctionTypes(Invocation call, BslContextDefMethod exported,
            Environments environments, URI uri)
        {
            var file = ForeignModuleModel.fileOf(uri);
            if (file == null)
            {
                return FunctionResult.EMPTY;
            }
            ExportedMemberTypesPreparation preparation = EXPORTED_MEMBER_TYPES.get();
            if (preparation != null)
            {
                if (!preparation.prepared)
                {
                    var prepared = Activator.prepareBslModule(uri, file, false);
                    if (prepared.resource() != null)
                    {
                        FunctionResult result = preparedCall(call, exported, environments, uri, prepared.resource());
                        if (!result.types().isEmpty())
                            return result;
                    }
                    preparation.modules.putIfAbsent(uri, null);
                    return FunctionResult.EMPTY;
                }
                return preparedCall(call, exported, environments, uri, preparation.modules.get(uri));
            }
            check();
            try
            {
                var read = ForeignModuleModel.read(uri, file, null, resource -> {
                    check();
                    Module module = resource != null && !resource.getContents().isEmpty()
                        && resource.getContents().get(0) instanceof Module found ? found : null;
                    Method method = module == null ? null : methodNamed(module, exported.getName());
                    return method instanceof Function function && ready(function)
                        ? functionResult(call, function, environments, withReturnComposition && !withoutNested, 0) : FunctionResult.EMPTY;
                });
                return read.value() == null ? FunctionResult.EMPTY : read.value();
            }
            catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return FunctionResult.EMPTY;
            }
        }

        private FunctionResult preparedCall(Invocation call, BslContextDefMethod exported, Environments environments,
            URI uri, XtextResource resource)
        {
            if (!(resource instanceof BslResource shared) || shared.getLock() == null)
            {
                return FunctionResult.EMPTY;
            }
            synchronized (shared.getLock())
            {
                check();
                Module module = shared.getParseResult() != null && shared.getParseResult().getRootASTElement() instanceof Module root
                    ? root : null;
                Method method = ExportedMemberTypesPreparation.sharedReady(module, shared, uri)
                    ? methodNamed(module, exported.getName()) : null;
                return method instanceof Function function
                    ? functionResult(call, function, environments, withReturnComposition && !withoutNested, 0) : FunctionResult.EMPTY;
            }
        }

        private List<TypeItem> methodReturns(com._1c.g5.v8.dt.bsl.model.Function function, Environments environments)
        {
            return methodReturnResult(function, environments, null, false, 0).types();
        }

        private FunctionResult methodReturnResult(Function function, Environments environments, FunctionResult cached,
            boolean withComposition, int depth)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_RETURNS,
                () -> computeReturns(function, environments, cached, withComposition, depth));
        }

        private FunctionResult computeReturns(Function function, Environments environments, FunctionResult cached,
            boolean withComposition, int depth)
        {
            observe.accept(function);
            if (!activeMethods.add(function))
                return FunctionResult.EMPTY;
            int variant = depth * 4 + (withComposition ? 2 : 0) + (cached != null ? 1 : 0);
            var work = ValidationTypeRepeats.startWork(ValidationTypeRepeats.WorkPhase.RETURNS,
                function, null, environments, variant);
            try
            {
                // Состояние возврата уже записано системой типов: боковой комментарий
                // единственного «Возврат», секция «Возвращаемое значение» при опции
                // замещения или знак % в этой секции.
                // Повторный обход выражения дописывал тип вызываемого метода поверх.
                List<TypeItem> nativeResult = cached == null ? nativeTypes(function, environments, null) : cached.types();
                boolean keepTypes = cached != null
                    || BslDocCommentComputedTypes.returnCommentReplaces(function) && !nativeResult.isEmpty();
                ClosedStructureKeys.ReturnComposition composition = withComposition && !withoutNested
                    && depth <= ClosedStructureKeys.MAX_COMPOSITION_DEPTH
                    && function.eResource() instanceof BslResource resource && ClosedStructureKeys.hasCompleteSyntax(function, resource)
                    ? new ClosedStructureKeys.ReturnComposition(environments, depth) : null;
                if (keepTypes && composition == null)
                    return new FunctionResult(nativeResult, null, withComposition);

                List<TypeItem> inferred = new ArrayList<>();
                for (ReturnStatement returned : methodPlan(function).returns)
                {
                    check();
                    if (!keepTypes && returned.getExpression() != null)
                        add(inferred, expression(returned.getExpression(), environments, null));
                    if (composition != null && !composition.add(returned))
                        composition = null;
                }
                // Тело дополняет готовое документированное описание, в том числе
                // рекурсивную схему с пока не раскрытыми ссылками на поля.
                List<TypeItem> types = nativeResult;
                if (!keepTypes)
                {
                    List<TypeItem> documented = BslDocCommentComputedTypes.documentedReturnOverArbitrary(
                        function, nativeResult, inferred);
                    types = documented == null ? merge(nativeResult, inferred) : documented;
                }
                return new FunctionResult(types, composition == null ? null : composition.complete(function), withComposition);
            }
            finally
            {
                activeMethods.remove(function);
                if (work != null)
                    work.finish();
            }
        }

        private List<TypeItem> incoming(com._1c.g5.v8.dt.bsl.model.FormalParam parameter, Method method, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_INCOMING,
                () -> computeIncoming(parameter, method, environments));
        }

        private List<TypeItem> computeIncoming(com._1c.g5.v8.dt.bsl.model.FormalParam parameter, Method method, Environments environments)
        {
            Module module = EcoreUtil2.getContainerOfType(method, Module.class);
            int index = method.getFormalParams().indexOf(parameter);
            if (module == null || index < 0)
                return List.of();
            Map<Method, List<Invocation>> indexed = callIndex(module);
            List<TypeItem> result = new ArrayList<>();
            List<Invocation> localCalls = indexed.getOrDefault(method, List.of());
            boolean traceContext = ContextParameterTrace.parameter(parameter);
            if (traceContext)
                ContextParameterTrace.write(parameter.eResource(), "incoming.begin method=" + method.getName()
                    + " methodId=" + ContextParameterTrace.id(method) + " parameter=" + ContextParameterTrace.id(parameter)
                    + " engine=" + ContextParameterTrace.id(this) + " frame=" + ContextParameterTrace.id(frame)
                    + " environments=" + environments + " index=" + ContextParameterTrace.id(indexed)
                    + " calls=" + localCalls.size());
            Set<TypeItem> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>(4));
            long candidates = 0;
            boolean trace = traceAddressTypes(parameter, parameter.getName());
            if (trace)
                Global.tempLog("bsl-address-type-chain", "incoming name=" + parameter.getName()
                    + " methodId=" + System.identityHashCode(method) + " calls=" + localCalls.size());
            for (Invocation call : localCalls)
            {
                check();
                if (call.getParams().size() > index)
                {
                    Expression argument = call.getParams().get(index);
                    List<TypeItem> argumentTypes = expression(argument, environments, null);
                    if (receiverOnly && (receiver == null || sourceVariable(receiver) == parameter)
                        && argument instanceof StaticFeatureAccess access
                        && argumentTypes.stream().anyMatch(InteractiveTypes::mutableStructure))
                    {
                        Variable variable = sourceVariable(access);
                        if (variable != null)
                            argumentTypes = structureKeysForCompletion(argumentTypes, access,
                                ClosedStructureKeys.insertionsBeforeArgument(call, access, variable, environments), environments);
                    }
                    if (trace)
                        Global.tempLog("bsl-address-type-chain", "incoming-argument name=" + parameter.getName()
                            + " callOffset=" + position(call) + " types="
                            + argumentTypes.stream().map(McoreUtil::getTypeName).toList());
                    if (traceContext)
                        ContextParameterTrace.write(parameter.eResource(), "incoming.argument method=" + method.getName()
                            + " offset=" + position(call) + " argumentOffset=" + position(argument)
                            + (call.getMethodAccess() instanceof StaticFeatureAccess access
                                ? " callBindings=" + ContextParameterTrace.bindings(access) : "")
                            + (argument instanceof StaticFeatureAccess access
                                ? " argumentBindings=" + ContextParameterTrace.bindings(access) : "")
                            + " types=" + ContextParameterTrace.types(argumentTypes));
                    candidates += appendDistinctTypes(result, seen, argumentTypes);
                }
            }
            candidates += appendDistinctTypes(result, seen, incomingFromCallingModules(method, index, environments));
            BslLiteralValues.recordIncomingTypeUnion(candidates, result.size());
            if (traceContext)
                ContextParameterTrace.write(parameter.eResource(), "incoming.end method=" + method.getName()
                    + " methodId=" + ContextParameterTrace.id(method) + " types=" + ContextParameterTrace.types(result));
            return result;
        }

        private static int appendDistinctTypes(List<TypeItem> result, Set<TypeItem> seen, List<TypeItem> types)
        {
            if (types == null)
                return 0;
            for (TypeItem type : types)
                if (type != null && seen.add(type))
                    result.add(type);
            return types.size();
        }

        private Map<Method, List<Invocation>> callIndex(Module module)
        {
            Map<Method, List<Invocation>> indexed = calls.get(module);
            if (indexed == null)
            {
                indexed = BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_CALL_INDEX,
                    () -> indexCalls(module));
                calls.put(module, indexed);
            }
            return indexed;
        }

        private Map<String, Invocation> incomingStructureInsertions(FormalParam parameter, Method method, Module module,
            Environments environments)
        {
            return incomingStructureInsertions.computeIfAbsent(parameter, ignored -> new HashMap<>())
                .computeIfAbsent(environments, active -> collectIncomingStructureInsertions(parameter, method, module, active));
        }

        private Map<String, Invocation> collectIncomingStructureInsertions(FormalParam parameter, Method method, Module module,
            Environments environments)
        {
            int index = method.getFormalParams().indexOf(parameter);
            if (index < 0)
                return Map.of();
            Map<String, Invocation> insertions = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (Invocation call : callIndex(module).getOrDefault(method, List.of()))
            {
                check();
                if (index >= call.getParams().size() || !(call.getParams().get(index) instanceof StaticFeatureAccess access))
                    continue;
                var scope = EcoreUtil2.getContainerOfType(call, Environmental.class);
                Variable source = sourceVariable(access);
                if (scope == null || scope.environments() == null || source == null)
                    continue;
                var active = environments.intersect(scope.environments());
                if (ClosedStructureKeys.localTarget(call, module, active) == method)
                    ClosedStructureKeys.insertionsBeforeArgument(call, access, source, active).forEach(insertions::putIfAbsent);
            }
            return insertions;
        }

        private Map<Method, List<Invocation>> indexCalls(Module module)
        {
            Map<Method, List<Invocation>> indexed = new IdentityHashMap<>();
            boolean traceContext = ContextParameterTrace.module(module.eResource());
            for (var iterator = module.eAllContents(); iterator.hasNext();)
            {
                check();
                if (!(iterator.next() instanceof Invocation call)
                    || !(call.getMethodAccess() instanceof StaticFeatureAccess access)
                    || call.getParams().isEmpty())
                    continue;
                Set<Method> targets = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
                for (FeatureEntry entry : access.getFeatureEntries())
                {
                    check();
                    if (entry.getFeature() instanceof Method target && targets.add(target))
                        indexed.computeIfAbsent(target, ignored -> new ArrayList<>()).add(call);
                }
                if (traceContext && ContextParameterTrace.method(access.getName()))
                    ContextParameterTrace.write(module.eResource(), "index.call name=" + access.getName()
                        + " offset=" + position(call) + " index=" + ContextParameterTrace.id(indexed)
                        + " bindings=" + ContextParameterTrace.bindings(access)
                        + " indexedTargets=" + targets.stream().map(ContextParameterTrace::id).toList());
            }
            return indexed;
        }

        /** Только область фонового расчёта редактора/проверки; показ подсказки её не открывает. */
        private List<TypeItem> incomingFromCallingModules(Method method, int index, Environments environments)
        {
            if (BslCallingModules.names(method).isEmpty())
                return List.of();
            if (!computingCallingModules)
                return BslCallingModules.readyTypes(method, index);
            String key = EcoreUtil.getURI(method) + "|" + environments;
            List<List<TypeItem>> cached = callingModuleTypes.get(key);
            if (cached != null)
                return cached.get(index);
            if (!activeCallingModules.add(key))
                return List.of();
            try
            {
                List<org.eclipse.core.resources.IFile> files = callingModules.computeIfAbsent(method,
                    target -> BslCallingModules.files(target, BslCallingModules.names(target)));
                String stamp = BslCallingModules.typesStamp(method);
                List<List<TypeItem>> result = new ArrayList<>();
                for (int parameter = 0; parameter < method.getFormalParams().size(); parameter++)
                    result.add(new ArrayList<>());
                for (var file : files)
                {
                    check();
                    URI uri = URI.createPlatformResourceURI(file.getFullPath().toPortableString(), true);
                    var buffer = org.eclipse.core.filebuffers.FileBuffers.getTextFileBufferManager()
                        .getTextFileBuffer(file.getFullPath(), org.eclipse.core.filebuffers.LocationKind.IFILE);
                    var document = buffer != null && buffer.getDocument() instanceof org.eclipse.xtext.ui.editor.model.IXtextDocument live
                        ? live : null;
                    var read = ForeignModuleModel.read(uri, file, document, resource -> {
                        List<List<TypeItem>> found = new ArrayList<>();
                        for (int parameter = 0; parameter < method.getFormalParams().size(); parameter++)
                            found.add(new ArrayList<>());
                        if (resource == null || resource.getContents().isEmpty())
                            return found;
                        observe.accept(resource.getContents().get(0));
                        for (var iterator = resource.getAllContents(); iterator.hasNext();)
                        {
                            check();
                            if (!(iterator.next() instanceof Invocation call) || call.getParams().isEmpty())
                                continue;
                            FeatureAccess access = call.getMethodAccess();
                            if (access == null || !method.getName().equalsIgnoreCase(access.getName()))
                                continue;
                            List<FeatureEntry> entries = access instanceof StaticFeatureAccess local
                                ? local.getFeatureEntries() : access instanceof DynamicFeatureAccess dynamic
                                    ? dynamic.getFeatureEntries() : List.of();
                            if (entries.isEmpty() && access instanceof DynamicFeatureAccess dynamic
                                && resource instanceof XtextResource xtext)
                            {
                                var computer = xtext.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class);
                                if (computer != null)
                                    entries = DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(dynamic, computer);
                            }
                            boolean matches = entries.stream().anyMatch(entry -> BslCallingModules.sameMethod(entry.getFeature(), method));
                            if (!matches)
                                continue;
                            Frame previous = frame;
                            frame = new Frame();
                            try
                            {
                                for (int parameter = 0; parameter < Math.min(found.size(), call.getParams().size()); parameter++)
                                    add(found.get(parameter), expression(call.getParams().get(parameter), environments, null));
                            }
                            finally
                            {
                                frame = previous;
                            }
                        }
                        return found;
                    });
                    if (read.value() != null)
                        for (int parameter = 0; parameter < result.size(); parameter++)
                            add(result.get(parameter), read.value().get(parameter));
                }
                callingModuleTypes.put(key, result.stream().map(List::copyOf).toList());
                BslCallingModules.rememberTypes(method, stamp, result);
                return result.get(index);
            }
            finally
            {
                activeCallingModules.remove(key);
            }
        }

        /** Индекс соответствия и динамического списка — значение Get, строковый литерал — поле, число — элемент. */
        private List<TypeItem> indexed(IndexAccess access, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_INDEX,
                () -> computeIndexed(access, environments));
        }

        private List<TypeItem> computeIndexed(IndexAccess access, Environments environments)
        {
            Expression index = access.getIndex();
            if (index == null)
                return List.of();
            List<TypeItem> owners = fullReceiverTypes(access.getSource(), environments);
            List<TypeItem> dynamicListValues = BslFormTypeContextEnrichment.dynamicListIndexTypes(
                access, owners, environments);
            if (!dynamicListValues.isEmpty())
                return dynamicListValues;
            List<TypeItem> maps = new ArrayList<>();
            for (TypeItem owner : owners)
            {
                String name = McoreUtil.getTypeName(owner);
                if ("Map".equals(name) || "FixedMap".equals(name))
                    maps.add(owner);
            }
            // Как в TypesComputer EDT: при наличии соответствия индекс любого
            // типа обозначает ключ, а не пару из перечисления коллекции.
            if (!maps.isEmpty())
            {
                List<TypeItem> values = members(maps, "Get", access, true, environments);
                if (access.getSource() instanceof StaticFeatureAccess source && traceAddressTypes(source, source.getName()))
                    Global.tempLog("bsl-address-type-chain", "map-index name=" + source.getName()
                        + " offset=" + position(access) + " types=" + values.stream().map(McoreUtil::getTypeName).toList());
                return values;
            }
            if (index instanceof StringLiteral literal)
                return literal.getLines().size() == 1
                    ? members(owners, new DefaultStringLiteralTextProvider(literal).getText(), access, false, environments)
                    : List.of();
            List<TypeItem> indexTypes = expression(index, environments, null);
            return indexTypes.stream().anyMatch(type -> "Number".equals(McoreUtil.getTypeName(type)))
                ? elements(owners, access, null) : List.of();
        }

        private List<TypeItem> elements(List<TypeItem> owners, Expression context, Environments loopEnvironments)
        {
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem owner : owners)
            {
                check();
                EObject resolved = ForeignModuleModel.resolveForHint(owner, context.eResource());
                if (resolved instanceof Type type && type.getCollectionElementTypes() != null)
                {
                    List<TypeItem> refined = loopEnvironments != null && CollectionValueTypes.isStructure(type)
                        ? CollectionValueTypes.structureElements(type, context, loopEnvironments,
                            (value, envs) -> expression(value, envs, null))
                        : List.of();
                    if (refined.isEmpty())
                        add(result, type.getCollectionElementTypes().allTypes());
                    else
                        add(result, refined);
                }
            }
            return result;
        }

        private List<EObject> memberObjects(List<TypeItem> owners, String name, EObject context, boolean methods,
            Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_MEMBER_LOOKUP,
                () -> findMemberObjects(owners, name, context, methods, environments));
        }

        private List<EObject> findMemberObjects(List<TypeItem> owners, String name, EObject context, boolean methods,
            Environments environments)
        {
            if (name == null || name.isEmpty())
                return List.of();
            List<EObject> result = new ArrayList<>();
            Set<EObject> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            for (TypeItem owner : owners)
            {
                check();
                EObject resolved = ForeignModuleModel.resolveForHint(owner, context.eResource());
                if (!(resolved instanceof Type type))
                    continue;
                ContextDef definition = type.getContextDef();
                if (definition == null)
                    continue;
                List<? extends EObject> candidates = methods ? definition.allMethods() : definition.allProperties();
                for (EObject candidate : candidates)
                {
                    boolean matches = false;
                    if (candidate instanceof com._1c.g5.v8.dt.mcore.Method method)
                        matches = name.equalsIgnoreCase(method.getName()) || name.equalsIgnoreCase(method.getNameRu());
                    else if (candidate instanceof Property property)
                        matches = name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu());
                    if (matches)
                    {
                        Environments declared = candidate instanceof com._1c.g5.v8.dt.mcore.Environmental environmental
                            ? environmental.environments() : null;
                        boolean available = declared == null || declared.containsAny(environments);
                        EObject member = available && candidate instanceof Property property
                            ? DynamicFeatureAccessComputerHook.currentRowProperty(property, type, context.eResource())
                            : candidate;
                        if (available && seen.add(member))
                            result.add(member);
                    }
                }
            }
            return result;
        }

        private List<TypeItem> members(List<TypeItem> owners, String name, EObject context, boolean methods,
            Environments environments)
        {
            return members(owners, name, context, methods, environments, null);
        }

        private List<TypeItem> members(List<TypeItem> owners, String name, EObject context, boolean methods,
            Environments environments, DocumentedReturnFields fields)
        {
            return members(owners, name, context, methods, environments, fields, null);
        }

        private List<TypeItem> members(List<TypeItem> owners, String name, EObject context, boolean methods,
            Environments environments, DocumentedReturnFields fields, List<Property> resolvedProperties)
        {
            List<TypeItem> result = new ArrayList<>();
            Set<TypeItem> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            for (EObject member : memberObjects(owners, name, context, methods, environments))
            {
                if (member instanceof com._1c.g5.v8.dt.mcore.Method method)
                    appendDistinctTypes(result, seen, method.getRetValType());
                else if (member instanceof Property property)
                {
                    Property effective = DocumentedReturnFields.effectiveProperty(property, context);
                    List<TypeItem> values = propertyTypes(effective, context, environments);
                    if (resolvedProperties != null)
                        resolvedProperties.add(effective);
                    if (fields != null)
                        fields.record(property, effective, values);
                    appendDistinctTypes(result, seen, values);
                }
            }
            return result;
        }

        private List<TypeItem> propertyTypes(Property property, EObject context, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_PROPERTY,
                () -> computePropertyTypes(property, context, environments));
        }

        private List<TypeItem> computePropertyTypes(Property property, EObject context, Environments environments)
        {
            check();
            ExpressionKey key = new ExpressionKey(new Identity(property), frame, environments, withoutNested);
            List<TypeItem> cached = properties.get(key);
            if (cached != null)
                return cached;
            List<TypeItem> result = new ArrayList<>(property.getTypes());
            if (!activeProperties.add(key))
                return result;
            var work = ValidationTypeRepeats.startWork(ValidationTypeRepeats.WorkPhase.PROPERTY,
                property, context, environments, 0);
            try
            {
                // Раскрываем только запрошенное поле. Вложенные поля остаются
                // ссылками, поэтому самоссылка в описании не разворачивает схему.
                List<TypeItem> arrayElements = new ArrayList<>();
                boolean resolvedArrayElements = true;
                for (PropertySeeLink link : propertySeeLinks(property, context, propertyCommentPass))
                {
                    check();
                    if (withoutNested && link.arrayElement())
                        continue;
                    EObject target = ParamHintHtmlModifier.ParameterSeeLinks.resolveTarget(link.link(), link.method());
                    List<TypeItem> linkedTypes = target != null && !target.eIsProxy() && ready(target)
                        ? expression(target, environments, null) : List.of();
                    if (link.arrayElement())
                    {
                        resolvedArrayElements &= !linkedTypes.isEmpty();
                        add(arrayElements, linkedTypes);
                    }
                    else
                        add(result, linkedTypes);
                }
                if (resolvedArrayElements && !arrayElements.isEmpty()
                    && result.stream().anyMatch(type -> ArrayElementTypes.untypedArray(type, context)))
                {
                    Type array = ArrayElementTypes.extendedArray(arrayElements, context);
                    array.eAdapters().add(new ArrayElementTypes.DocumentedElements());
                    result.removeIf(type -> ArrayElementTypes.untypedArray(type, context));
                    result.add(array);
                }
                List<TypeItem> computed = List.copyOf(result);
                properties.put(key, computed);
                return computed;
            }
            finally
            {
                activeProperties.remove(key);
                if (work != null)
                    work.finish();
            }
        }

        private static void add(List<TypeItem> result, List<TypeItem> types)
        {
            if (types != null)
                for (TypeItem type : types)
                    if (type != null && result.stream().noneMatch(existing -> existing == type))
                        result.add(type);
        }



        private static List<TypeItem> merge(List<TypeItem> original, List<TypeItem> inferred)
        {
            return merge(original, inferred, null);
        }

        private static List<TypeItem> merge(List<TypeItem> original, List<TypeItem> inferred, DynamicFeatureAccess access)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_MERGE,
                () -> mergeTypeLists(original, inferred, access));
        }

        private static List<TypeItem> mergeTypeLists(List<TypeItem> original, List<TypeItem> inferred, DynamicFeatureAccess access)
        {
            List<TypeItem> result = new ArrayList<>(inferred);
            // Одинаковое имя не означает одинаковый контекст: состояние EDT уже
            // содержит колонки таблицы и их типы из комментариев, которых нет у «Новый».
            // Сохраняем готовые альтернативы без рекурсивного сравнения или копирования.
            add(result, original);
            // Свойства расширенной коллекции находятся в ссылочном контексте. Ключ типа совпадает со штатным.
            DynamicFeatureAccessComputerHook.preferExpandedStandardAttributes(access, result);
            // Но один и тот же тип из объединения и из сужения — два экземпляра с одним именем;
            // свёрнутый список даёт по одному члену (иначе CTRL+F1 видит два одинаковых).
            dropRepeatedTypes(result);
            return result;
        }

        private static int position(EObject object)
        {
            ICompositeNode node = NodeModelUtils.findActualNodeFor(object);
            return node == null ? -1 : node.getOffset();
        }

        private Plan methodPlan(Method method)
        {
            return plans.computeIfAbsent(method, source -> BslLiteralValues.measureRefinedTypes(
                BslLiteralValues.ValidationPhase.REFINED_METHOD_PLAN, () -> new Plan(source)));
        }

        private final class Plan
        {
            final java.util.Map<Variable, List<Assignment>> assignments = new java.util.IdentityHashMap<>();
            final java.util.Map<Variable, List<Integer>> changes = new java.util.IdentityHashMap<>();
            final java.util.Map<Variable, List<Invocation>> annotations = new java.util.IdentityHashMap<>();
            final Map<Variable, List<StructureWrite>> structureWrites = new IdentityHashMap<>();
            final List<Loop> loops = new ArrayList<>();
            final List<ReturnStatement> returns = new ArrayList<>();
            private ICompositeNode structureReadNode;
            private int structureReadNodeOffset;
            private BslNodeLookup.LeafIndex structureReadIndex;

            Plan(Method method)
            {
                for (var iterator = method.eAllContents(); iterator.hasNext();)
                {
                    check();
                    EObject object = iterator.next();
                    ICompositeNode node = NodeModelUtils.findActualNodeFor(object);
                    if (node == null)
                        continue;
                    if (object instanceof SimpleStatement statement && statement.getRight() != null)
                    {
                        if (statement.getLeft() instanceof StaticFeatureAccess access && sourceVariable(access) != null)
                            assignments.computeIfAbsent(sourceVariable(access), ignored -> new ArrayList<>())
                                .add(new Assignment(node.getEndOffset(), node.getTotalEndOffset(), statement.getRight()));
                        else
                        {
                            Expression left = statement.getLeft();
                            Expression owner = left instanceof IndexAccess index ? index.getSource()
                                : left instanceof DynamicFeatureAccess access ? access.getSource() : null;
                            changed(owner, node.getEndOffset());
                        }
                    }
                    else if (object instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess access)
                    {
                        changed(access.getSource(), node.getEndOffset());
                        Variable variable = sourceVariable(access.getSource());
                        if (variable != null)
                        {
                            StringLiteral definition = insertedKeyLiteral(call);
                            String key = literalKey(definition);
                            if (key != null)
                                annotations.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(call);
                            if (access.getSource() instanceof StaticFeatureAccess)
                            {
                                StructureWrite write = BslLiteralValues.measureRefinedTypes(
                                    BslLiteralValues.ValidationPhase.STRUCTURE_WRITE_PLAN,
                                    () -> structureWrite(method, node, call, access, definition, key));
                                if (write != null)
                                    structureWrites.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(write);
                            }
                        }
                    }
                    else if (object instanceof ReturnStatement statement)
                        returns.add(statement);
                    else if (object instanceof com._1c.g5.v8.dt.bsl.model.ForEachStatement loop)
                    {
                        ICompositeNode collection = NodeModelUtils.findActualNodeFor(loop.getCollection());
                        if (collection != null)
                            loops.add(new Loop(sourceVariable(loop.getVariableAccess()), loop.getCollection(), collection.getEndOffset(), node.getEndOffset()));
                    }
                }
            }

            private StructureRead structureReadAt(Method method, int offset)
            {
                check();
                ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
                if (node == null)
                    return new StructureRead(false, List.of(), Map.of());
                int nodeOffset = node.getTotalOffset();
                if (structureReadNode != node || structureReadNodeOffset != nodeOffset)
                {
                    structureReadIndex = BslLiteralValues.measureRefinedTypes(
                        BslLiteralValues.ValidationPhase.STRUCTURE_READ_INDEX, () -> BslNodeLookup.leafIndex(node));
                    structureReadNode = node;
                    structureReadNodeOffset = nodeOffset;
                }
                ILeafNode leaf = structureReadIndex.find(offset);
                EObject read = leaf == null ? null : NodeModelUtils.findActualSemanticObjectFor(leaf);
                return new StructureRead(read != null, branchPath(read, method), structureGroupingBlocks(read, method, false));
            }

            private StructureWrite structureWrite(Method method, ICompositeNode node, Invocation call,
                DynamicFeatureAccess access, StringLiteral definition, String key)
            {
                String name = access.getName();
                if (name == null)
                    return null;
                StructureOperation operation;
                switch (name.toLowerCase(Locale.ROOT))
                {
                    case "вставить", "insert" -> operation = StructureOperation.INSERT;
                    case "удалить", "delete" -> operation = StructureOperation.DELETE;
                    case "очистить", "clear" -> operation = StructureOperation.CLEAR;
                    default -> { return null; }
                }
                if (operation == StructureOperation.INSERT && (key == null || !ColumnRenames.IDENTIFIER.matcher(key).matches()))
                    return null;
                if (operation == StructureOperation.DELETE && !call.getParams().isEmpty()
                    && call.getParams().get(0) instanceof StringLiteral literal)
                    key = new DefaultStringLiteralTextProvider(literal).getText();
                Environmental scope = EcoreUtil2.getContainerOfType(call, Environmental.class);
                Environments available = scope == null ? null : scope.environments();
                Expression value = operation == StructureOperation.INSERT && call.getParams().size() > 1
                    ? call.getParams().get(1) : null;
                return new StructureWrite(node.getOffset(), node.getEndOffset(), operation, key,
                    key == null ? null : key.toLowerCase(Locale.ROOT), definition, value,
                    available == null ? Environments.ALL : available, branchPath(call, method),
                    structureGroupingBlocks(call, method, true));
            }

            private void changed(Expression source, int offset)
            {
                Variable variable = sourceVariable(source);
                if (variable != null)
                    changes.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(offset);
            }
        }
    }

    /** Индексы по экземплярам переменных зависят и от узла метода, и от ссылок в модели EDT. */
    private abstract static class CollectionPlan extends org.eclipse.emf.common.notify.impl.AdapterImpl
    {
        final ICompositeNode node;
        private final Map<StaticFeatureAccess, Variable> bindings = new IdentityHashMap<>();

        CollectionPlan(ICompositeNode node)
        {
            this.node = node;
        }

        final Variable plannedVariable(Expression source)
        {
            while (source instanceof DynamicFeatureAccess access)
                source = access.getSource();
            if (!(source instanceof StaticFeatureAccess access))
                return null;
            Variable variable = sourceVariable(access);
            // Сохраняем и отсутствие переменной: после привязки EDT запись должна попасть в индекс.
            bindings.put(access, variable);
            return variable;
        }

        final boolean canReuse(Method method, ICompositeNode currentNode)
        {
            if (node != currentNode)
                return false;
            for (var binding : bindings.entrySet())
            {
                StaticFeatureAccess access = binding.getKey();
                Variable current = currentVariable(access);
                if (current != binding.getValue())
                {
                    Global.tempLog("bsl-collection-plan-rebuild", "module=" + method.eResource().getURI()
                        + " method=" + method.getName() + " plan=" + getClass().getName()
                        + " planId=" + System.identityHashCode(this) + " nodeId=" + System.identityHashCode(node)
                        + " sites=" + bindings.size() + " changed=" + bindingChange(access, binding.getValue(), current));
                    return false;
                }
            }
            return true;
        }

        final List<String> changedAddressBindings()
        {
            List<String> changes = new ArrayList<>();
            bindings.forEach((access, before) ->
            {
                Variable current = currentVariable(access);
                if (current != before && traceAddressTypes(access, access.getName()))
                    changes.add(bindingChange(access, before, current));
            });
            return changes;
        }

        private static Variable currentVariable(StaticFeatureAccess access)
        {
            var entries = access.getFeatureEntries();
            FeatureEntry entry = entries.isEmpty() ? null : entries.get(0);
            // Проверяем готовую ссылку без разрешения прокси.
            Object raw = entry == null ? null : entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false);
            return raw instanceof Variable variable ? variable : null;
        }

        private static String bindingChange(StaticFeatureAccess access, Variable before, Variable current)
        {
            return access.getName() + "@" + InteractiveTypes.position(access) + ":"
                + System.identityHashCode(before) + "->" + System.identityHashCode(current);
        }
    }

    /** ИР: СобратьДинамическиеСвойстваОбъекта — ключи соответствия и значения двух первых добавлений. */
    private static final class CollectionValueTypes
    {
        private static final ThreadLocal<Set<Variable>> RESOLVING = ThreadLocal.withInitial(
            () -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

        private static boolean supports(TypeItem item)
        {
            String name = McoreUtil.getTypeName(item);
            return item instanceof Type && ("Map".equals(name) || "ValueList".equals(name)); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static boolean isStructure(TypeItem item)
        {
            String name = McoreUtil.getTypeName(item);
            return "Structure".equals(name) || "FixedStructure".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
        }

        static List<TypeItem> infer(List<TypeItem> types, Variable variable, int offset, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_COLLECTION,
                () -> inferValueTypes(types, variable, offset, environments));
        }

        private static List<TypeItem> inferValueTypes(List<TypeItem> types, Variable variable, int offset,
            Environments environments)
        {
            Set<Variable> resolving = RESOLVING.get();
            if (!resolving.add(variable))
                return types;
            try
            {
                if (!(variable.eResource() instanceof XtextResource resource))
                    return types;
                Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
                boolean moduleVariable = method == null;
                if (moduleVariable)
                    method = moduleVariableMethodAt(variable, offset);
                if (method == null)
                    return types;
                boolean trace = traceAddressTypes(variable, variable.getName());
                InteractiveTypes active = INTERACTIVE_TYPES.get();
                InteractiveTypes.Plan syntax = active == null ? null : active.plans.get(method);
                // Вне тела любого Для Каждого уточнять можно только Соответствие и СписокЗначений.
                boolean outsideLoops = !trace && syntax != null && syntax.loops.stream()
                    .noneMatch(loop -> offset >= loop.start() && offset <= loop.end());
                if (outsideLoops && types.stream().noneMatch(CollectionValueTypes::supports))
                    return types;
                Plan plan = Plan.of(method);
                if (trace)
                    Global.tempLog("bsl-address-type-chain", "collection-plan name=" + variable.getName() + " offset=" + offset
                        + " variableId=" + System.identityHashCode(variable) + " planId=" + System.identityHashCode(plan)
                        + " nodeId=" + System.identityHashCode(plan.node) + " additions="
                        + plan.additions.getOrDefault(variable, List.of()).size() + " loops="
                        + plan.loopsByVariable.getOrDefault(variable, List.of()).size()
                        + " changedBindings=" + plan.changedAddressBindings());
                if (!outsideLoops && !plan.loopsByVariable.containsKey(variable)
                    && types.stream().noneMatch(CollectionValueTypes::supports))
                    return types;
                TypesComputer computer = resource.getResourceServiceProvider().get(TypesComputer.class);
                types = loopTypes(types, variable, offset, environments, plan, computer);
                List<TypeItem> result = new ArrayList<>();
                for (TypeItem item : types)
                {
                    String name = McoreUtil.getTypeName(item);
                    if (!(item instanceof Type collection) || !("Map".equals(name) || "ValueList".equals(name))) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        result.add(item);
                        continue;
                    }
                    boolean map = "Map".equals(name); //$NON-NLS-1$
                    // В читающем методе нет присваивания — коллекцию заполняют другие методы.
                    boolean crossMethods = moduleVariable && plan.assignments.getOrDefault(variable, List.of()).stream()
                        .noneMatch(position -> position <= offset);
                    List<Method> contributors = crossMethods
                        ? moduleMethods(variable) : List.of(method);
                    List<TypeItem> keys = new ArrayList<>();
                    List<TypeItem> values = new ArrayList<>();
                    for (Method contributor : contributors)
                    {
                        BslNodeLookup.checkCanceled();
                        Plan source = contributor == method ? plan : Plan.of(contributor);
                        boolean sameMethod = contributor == method;
                        int window = sameMethod ? offset : Integer.MAX_VALUE;
                        int from = source.assignments.getOrDefault(variable, List.of()).stream()
                            .filter(position -> position <= window).mapToInt(Integer::intValue).max().orElse(0);
                        int count = 0;
                        for (Addition addition : source.additions.getOrDefault(variable, List.of()))
                        {
                            // Чужой метод не отсекаем по директиве: вложение переносится как есть.
                            if (addition.start < from || addition.end > window || addition.keyed != map
                                || sameMethod && !addition.environments.containsAny(environments))
                                continue;
                            if (++count > 2)
                                break;
                            Environments written = sameMethod || addition.environments == null
                                ? environments : addition.environments;
                            if (map && addition.key != null)
                                for (TypeItem key : computer.computeTypes(addition.key, written))
                                    ArrayElementTypes.addElement(keys, key);
                            if (addition.value != null)
                            {
                                InteractiveTypes interactive = INTERACTIVE_TYPES.get();
                                boolean expanded = interactive != null && interactive.nativeRead == 0;
                                // Значение вставки — зависимость типа коллекции. Оно может быть
                                // вне выражения, для которого открыт список членов.
                                List<TypeItem> addedTypes = expanded
                                    ? interactive.expression(addition.value, written, null)
                                    : computer.computeTypes(addition.value, written);
                                if (trace)
                                    Global.tempLog("bsl-address-type-chain", "collection-add name=" + variable.getName()
                                        + " offset=" + addition.start + " expanded=" + expanded
                                        + " types=" + addedTypes.stream().map(McoreUtil::getTypeName).toList());
                                for (TypeItem value : addedTypes)
                                    ArrayElementTypes.addElement(values, value);
                            }
                        }
                    }
                    result.add(keys.isEmpty() && values.isEmpty() ? item
                        : specialize(collection, keys, values, variable, map));
                }
                return result;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError ignored)
            {
                return types;
            }
            finally
            {
                resolving.remove(variable);
                if (resolving.isEmpty())
                    RESOLVING.remove();
            }
        }

        private static List<TypeItem> loopTypes(List<TypeItem> types, Variable variable, int offset,
            Environments environments, Plan plan, TypesComputer computer)
        {
            for (var loop : plan.loopsByVariable.getOrDefault(variable, List.of()))
            {
                ICompositeNode node = NodeModelUtils.findActualNodeFor(loop);
                ICompositeNode collectionNode = NodeModelUtils.findActualNodeFor(loop.getCollection());
                Environmental owner = EcoreUtil2.getContainerOfType(loop, Environmental.class);
                if (node == null || collectionNode == null || offset < collectionNode.getEndOffset()
                    || offset > node.getEndOffset() || sourceVariable(loop.getVariableAccess()) != variable
                    || owner == null || !owner.environments().containsAny(environments)
                    || plan.assignments.getOrDefault(variable, List.of()).stream()
                        .anyMatch(position -> position > collectionNode.getEndOffset() && position <= offset))
                    continue;
                List<TypeItem> elements = new ArrayList<>();
                List<TypeItem> otherElements = new ArrayList<>();
                Method method = EcoreUtil2.getContainerOfType(loop, Method.class);
                Expression source = loop.getCollection();
                Variable collectionVariable = source instanceof StaticFeatureAccess ? sourceVariable(source) : null;
                int collectionOffset = collectionNode.getOffset();
                boolean changedColumns = method != null
                    && ColumnRenames.hasColumnChangeBefore(method, collectionVariable, collectionOffset);
                List<TypeItem> collectionTypes = computer.computeTypes(source, environments);
                if (changedColumns)
                {
                    // TypesComputer из инжектора возвращает штатный состав коллекции до изменений колонок.
                    collectionTypes = ColumnRenames.infer(collectionTypes, collectionVariable,
                        collectionOffset, environments);
                }
                for (TypeItem item : collectionTypes)
                {
                    if ("Arbitrary".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                    {
                        otherElements.add(item);
                        continue;
                    }
                    if (!(EcoreUtil.resolve(item, source) instanceof Type collection))
                        continue;
                    if (changedColumns && ColumnRenames.isTable(collection))
                    {
                        TypeContainer rows = ColumnRenames.rows(collection);
                        if (rows != null && !rows.allTypes().isEmpty())
                        {
                            elements.addAll(rows.allTypes());
                            continue;
                        }
                    }
                    if (collection.getCollectionElementTypes() == null)
                        continue;
                    List<TypeItem> refined = isStructure(collection)
                        ? structureElements(collection, source, environments, computer::computeTypes)
                        : List.of();
                    if (!refined.isEmpty())
                        elements.addAll(refined);
                    else if (supports(collection))
                        elements.addAll(collection.getCollectionElementTypes().allTypes());
                    else
                        otherElements.addAll(collection.getCollectionElementTypes().allTypes());
                }
                List<TypeItem> result = types;
                if (!elements.isEmpty())
                {
                    elements.addAll(otherElements);
                    result = elements;
                }
                else if (types.stream().noneMatch(type -> "Arbitrary".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                {
                    // У нетипизированного массива тип элемента «Произвольный» даже рядом с парой структуры.
                    for (TypeItem element : otherElements)
                        if ("Arbitrary".equals(McoreUtil.getTypeName(element))) //$NON-NLS-1$
                        {
                            result = new ArrayList<>(types);
                            result.add(element);
                            break;
                        }
                }
                // Циклы идут от внутреннего к внешнему. Готовый тип относится к первому подходящему циклу.
                return result;
            }
            return types;
        }

        /** ИР: СобратьСвойстваСтруктуры. Тип значения пары включает именованные и анонимные члены. */
        private static List<TypeItem> structureElements(Type structure, Expression source, Environments environments,
            java.util.function.BiFunction<Expression, Environments, List<TypeItem>> computer)
        {
            List<TypeItem> values = new ArrayList<>();
            List<TypeItem> result = new ArrayList<>();
            try
            {
                if (structure.getContextDef() != null)
                    for (Property property : structure.getContextDef().allProperties())
                        if (!property.isDependsOnMetadata() && property.environments().containsAny(environments))
                            addStructureValues(values, property.getTypes());

                Method method = EcoreUtil2.getContainerOfType(source, Method.class);
                ICompositeNode node = NodeModelUtils.findActualNodeFor(source);
                Variable variable = source instanceof StaticFeatureAccess ? sourceVariable(source) : null;
                if ("Structure".equals(McoreUtil.getTypeName(structure)) && variable != null //$NON-NLS-1$
                    && method != null && node != null)
                {
                    Plan plan = Plan.of(method);
                    int offset = node.getOffset();
                    int from = plan.assignments.getOrDefault(variable, List.of()).stream()
                        .filter(position -> position <= offset).mapToInt(Integer::intValue).max().orElse(0);
                    for (Addition addition : plan.additions.getOrDefault(variable, List.of()))
                    {
                        if (addition.start < from || addition.end > offset || !addition.keyed
                            || addition.value == null || !addition.environments.containsAny(environments))
                            continue;
                        addStructureValues(values, computer.apply(addition.value, environments));
                    }
                }

                if (!values.isEmpty())
                    for (TypeItem item : structure.getCollectionElementTypes().allTypes())
                        if (EcoreUtil.resolve(item, source) instanceof Type pair
                            && "KeyAndValue".equals(McoreUtil.getTypeName(pair))) //$NON-NLS-1$
                        {
                            Type copy = EcoreUtil2.cloneWithProxies(pair);
                            for (Property property : copy.getContextDef().getProperties())
                                if ("Value".equals(property.getName())) //$NON-NLS-1$
                                {
                                    List<TypeItem> combined = new ArrayList<>(values);
                                    addStructureValues(combined, property.getTypes());
                                    TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                                    container.getTypes().addAll(combined);
                                    property.setTypeContainer(container);
                                    result.add(copy);
                                }
                        }
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError ignored)
            {
                result.clear();
            }
            return result;
        }

        private static void addStructureValues(List<TypeItem> values, List<TypeItem> inferred)
        {
            for (TypeItem value : inferred)
                if (!"Arbitrary".equals(McoreUtil.getTypeName(value))) //$NON-NLS-1$
                    ArrayElementTypes.addElement(values, value);
        }

        /** Копируем только экземпляр типа; платформенные свойства и методы не меняем. */
        private static Type specialize(Type source, List<TypeItem> keys, List<TypeItem> values,
            EObject context, boolean map)
        {
            Type result = EcoreUtil2.cloneWithProxies(source);
            if (source.getCollectionElementTypes() == null)
                return source;
            var elements = McoreFactory.eINSTANCE.createTypeContainerDef();
            Type element = null;
            for (TypeItem item : source.getCollectionElementTypes().allTypes())
            {
                EObject resolved = EcoreUtil.resolve(item, context);
                if (!(resolved instanceof Type type))
                    continue;
                Type copy = EcoreUtil2.cloneWithProxies(type);
                for (Property property : copy.getContextDef().getProperties())
                {
                    List<TypeItem> inferred = "Value".equals(property.getName()) ? values //$NON-NLS-1$
                        : map && "Key".equals(property.getName()) ? keys : List.of(); //$NON-NLS-1$
                    if (inferred.isEmpty())
                        continue;
                    List<TypeItem> combined = new ArrayList<>(inferred);
                    for (TypeItem existing : property.getTypes())
                        if (!"Arbitrary".equals(McoreUtil.getTypeName(existing))) //$NON-NLS-1$
                            ArrayElementTypes.addElement(combined, existing);
                    TypeContainerRef container = McoreFactory.eINSTANCE.createTypeContainerRef();
                    container.getTypes().addAll(combined);
                    property.setTypeContainer(container);
                }
                elements.getTypes().add(copy);
                element = copy;
            }
            if (element == null)
                return source;
            result.setCollectionElementTypes(elements);
            BslInvocationTypeRules.copyJsonMapEntries(source, result);
            for (com._1c.g5.v8.dt.mcore.Method method : result.getContextDef().getMethods())
            {
                if (map && "Get".equals(method.getName()) && !values.isEmpty()) //$NON-NLS-1$
                {
                    method.getRetValType().removeIf(type -> "Arbitrary".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
                    for (TypeItem value : values)
                        if (!method.getRetValType().contains(value))
                            method.getRetValType().add(value);
                }
                else if (!map)
                    for (int index = 0; index < method.getRetValType().size(); index++)
                        if ("ValueListItem".equals(McoreUtil.getTypeName(method.getRetValType().get(index)))) //$NON-NLS-1$
                            method.getRetValType().set(index, element);
            }
            return result;
        }

        private static record Addition(int start, int end, Expression key, Expression value,
            boolean keyed, Environments environments) {}

        private static final class Plan extends CollectionPlan
        {
            final java.util.Map<Variable, List<Addition>> additions = new java.util.IdentityHashMap<>();
            final java.util.Map<Variable, List<Integer>> assignments = new java.util.IdentityHashMap<>();
            final java.util.Map<Variable, List<com._1c.g5.v8.dt.bsl.model.ForEachStatement>> loopsByVariable =
                new java.util.IdentityHashMap<>();
            Plan(Method method, ICompositeNode node)
            {
                super(node);
                List<com._1c.g5.v8.dt.bsl.model.ForEachStatement> loops = new ArrayList<>();
                List<SimpleStatement> statements = new ArrayList<>();
                List<Invocation> invocations = new ArrayList<>();
                int visited = 0;
                // Один обход AST; обработка присвоений и вызовов остаётся в прежнем порядке.
                for (var iterator = method.eAllContents(); iterator.hasNext();)
                {
                    EObject object = iterator.next();
                    visited++;
                    if (object instanceof com._1c.g5.v8.dt.bsl.model.ForEachStatement loop)
                        loops.add(loop);
                    if (object instanceof SimpleStatement statement)
                        statements.add(statement);
                    if (object instanceof Invocation invocation)
                        invocations.add(invocation);
                }
                loops.sort(java.util.Comparator.comparingInt((com._1c.g5.v8.dt.bsl.model.ForEachStatement loop) -> {
                    ICompositeNode position = NodeModelUtils.findActualNodeFor(loop);
                    return position == null ? -1 : position.getOffset();
                }).reversed());
                for (SimpleStatement statement : statements)
                {
                    if (statement.getRight() == null)
                        continue;
                    ICompositeNode position = NodeModelUtils.findActualNodeFor(statement);
                    if (statement.getLeft() instanceof StaticFeatureAccess access)
                    {
                        Variable variable = plannedVariable(access);
                        if (variable != null && position != null)
                            assignments.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(position.getEndOffset());
                    }
                    else if (statement.getLeft() instanceof IndexAccess index)
                        add(index.getSource(), index.getIndex(), statement.getRight(), true, statement);
                }
                for (Invocation invocation : invocations)
                {
                    if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
                        continue;
                    List<Expression> params = invocation.getParams();
                    String name = access.getName();
                    if (("Вставить".equalsIgnoreCase(name) || "Insert".equalsIgnoreCase(name)) && params.size() >= 2) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        add(access.getSource(), params.get(0), params.get(1), true, invocation);
                        add(access.getSource(), null, params.get(1), false, invocation);
                    }
                    else if (("Добавить".equalsIgnoreCase(name) || "Add".equalsIgnoreCase(name)) && !params.isEmpty()) //$NON-NLS-1$ //$NON-NLS-2$
                        add(access.getSource(), null, params.get(0), false, invocation);
                }
                additions.values().forEach(entries -> entries.sort(java.util.Comparator.comparingInt(Addition::start)));
                for (var loop : loops)
                {
                    Variable variable = plannedVariable(loop.getVariableAccess());
                    if (variable != null)
                        loopsByVariable.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(loop);
                }
            }

            private void add(Expression source, Expression key, Expression value, boolean keyed, EObject expression)
            {
                // Изменение вложенной коллекции не является добавлением в корневую переменную.
                if (!(source instanceof StaticFeatureAccess))
                    return;
                Variable variable = plannedVariable(source);
                ICompositeNode position = NodeModelUtils.findActualNodeFor(expression);
                Environmental owner = EcoreUtil2.getContainerOfType(expression, Environmental.class);
                if (variable != null && position != null && owner != null)
                    additions.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(new Addition(
                        position.getOffset(), position.getEndOffset(), key, value, keyed, owner.environments()));
            }

            static Plan of(Method method)
            {
                return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_COLLECTION_PLAN,
                    () -> cachedPlan(method));
            }

            private static Plan cachedPlan(Method method)
            {
                ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
                for (var iterator = method.eAdapters().iterator(); iterator.hasNext();)
                    if (iterator.next() instanceof Plan existing)
                    {
                        if (existing.canReuse(method, node))
                            return existing;
                        iterator.remove();
                    }
                Plan plan = new Plan(method, node);
                method.eAdapters().add(plan);
                return plan;
            }
        }
    }

    /** ИР: СобратьДинамическиеСвойстваОбъекта, ветка Массив — первые два Добавить/Вставить в диапазоне. */
    private static final class ArrayElementTypes
    {
        private static final class DocumentedElements extends org.eclipse.emf.common.notify.impl.AdapterImpl {}

        private static boolean untypedArray(TypeItem item, EObject context)
        {
            if (!"Array".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                return false;
            EObject resolved = ForeignModuleModel.resolveForHint(item, context.eResource());
            if (!(resolved instanceof Type array) || array.eIsProxy())
                return false;
            return array.getCollectionElementTypes() == null || array.getCollectionElementTypes().allTypes().stream()
                .allMatch(BslDocCommentComputedTypes::arbitraryReturnType);
        }

        private static boolean hasDocumentedElements(List<TypeItem> types, EObject context)
        {
            return types.stream().anyMatch(type -> type.eAdapters().stream().anyMatch(DocumentedElements.class::isInstance))
                && types.stream().noneMatch(type -> untypedArray(type, context));
        }

        private static Type extendedArray(List<TypeItem> elements, EObject context)
        {
            XtextResource resource = (XtextResource)context.eResource();
            var versions = resource.getResourceServiceProvider().get(com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport.class);
            var version = versions.getRuntimeVersionOrDefault(context, com._1c.g5.v8.dt.platform.version.Version.LATEST);
            var provider = com._1c.g5.v8.dt.platform.IEObjectProvider.Registry.INSTANCE
                .get(McorePackage.Literals.TYPE_ITEM, version);
            return TypeSystemUtil.createExtendedArrayType(elements, provider, context);
        }

        private static final String CALLBACK = "tormozit.arrayElementTypes.variableTypes"; //$NON-NLS-1$
        private static final ThreadLocal<Set<TypeItem>> REFERENCES = ThreadLocal.withInitial(
            () -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
        private static final ThreadLocal<Set<Variable>> RESOLVING = ThreadLocal.withInitial(
            () -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));

        static void install()
        {
            System.getProperties().put("tormozit.arrayElementTypes.sharedTypes", //$NON-NLS-1$
                (java.util.function.BiFunction<EObject, Environments, List<TypeItem>>)BslStructureInsertCommentTypes::typesForPlatform);
            System.getProperties().put(CALLBACK, (java.util.function.Function<Object, Object>) payload -> {
                Object[] args = (Object[])payload;
                @SuppressWarnings("unchecked")
                List<TypeItem> types = (List<TypeItem>)args[0];
                if (args.length == 3)
                    return arrayExpressionTypes(types, (EObject)args[1], (Environments)args[2]);
                return arrayVariableTypes(types, (Variable)args[1], ((Integer)args[2]).intValue(),
                    (Environments)args[3]);
            });
            System.getProperties().put("tormozit.arrayElementTypes.reference", //$NON-NLS-1$
                (java.util.function.Function<Object, Object>) payload -> arrayReference((Object[])payload));
        }

        private static Object arrayReference(Object[] args)
        {
            Object original = args[0];
            TypeItem item = (TypeItem)args[1];
            Resource resource = (Resource)args[2];
            if (original == null || !(item instanceof Type collection)
                || !(item instanceof com._1c.g5.v8.dt.bsl.model.ExtendedCollectionType
                    || "Array".equals(McoreUtil.getTypeName(item)) //$NON-NLS-1$
                    || "ValueList".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                || resource == null || resource.getContents().isEmpty())
                return original;
            Set<TypeItem> references = REFERENCES.get();
            if (!references.add(item))
                return original;
            try
            {
                return collectionTypeReference(collection, original, args[5], resource,
                    ((Boolean)args[3]).booleanValue(), args[4]);
            }
            catch (Exception | LinkageError failure)
            {
                return original;
            }
            finally
            {
                references.remove(item);
                if (references.isEmpty())
                    REFERENCES.remove();
            }
        }

        static List<TypeItem> infer(List<TypeItem> types, Variable variable, int offset, Environments environments)
        {
            return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_COLLECTION,
                () -> inferElementTypes(types, variable, offset, environments));
        }

        private static List<TypeItem> inferElementTypes(List<TypeItem> types, Variable variable, int offset,
            Environments environments)
        {
            Set<Variable> resolving = RESOLVING.get();
            if (!resolving.add(variable))
                return types;
            try
            {
                Method owner = EcoreUtil2.getContainerOfType(variable, Method.class);
                boolean moduleVariable = owner == null;
                Method method = moduleVariable ? moduleVariableMethodAt(variable, offset) : owner;
                if (!(variable.eResource() instanceof XtextResource resource))
                    return types;
                if (method == null && !moduleVariable)
                    return types;
                // В читающем методе нет присваивания — массив заполняют другие методы.
                boolean crossMethods = moduleVariable && (method == null
                    || Plan.of(method).assignments.getOrDefault(variable, List.of()).stream()
                        .noneMatch(position -> position <= offset));
                List<Method> contributors = crossMethods
                    ? moduleMethods(variable)
                    : List.of(method);
                var services = resource.getResourceServiceProvider();
                TypesComputer computer = services.get(TypesComputer.class);
                InteractiveTypes interactive = INTERACTIVE_TYPES.get();
                boolean expanded = interactive != null && interactive.nativeRead == 0;
                // Аргумент вставки — зависимость типа массива, даже если он вне получателя перед точкой.
                var readValue = (java.util.function.BiFunction<Expression, Environments, List<TypeItem>>)(expression, envs) ->
                    expanded ? interactive.expression(expression, envs, null) : computer.computeTypes(expression, envs);
                List<TypeItem> elements = new ArrayList<>();
                appendArrayElements(elements, types, resource);
                List<TypeItem> previousElements = new ArrayList<>();
                boolean anyAddition = false;
                for (Method contributor : contributors)
                {
                    BslNodeLookup.checkCanceled();
                    Plan plan = Plan.of(contributor);
                    List<Addition> additions = plan.additions.getOrDefault(variable, List.of());
                    if (additions.isEmpty())
                        continue;
                    boolean sameMethod = contributor == method;
                    Addition first = appendCollected(elements, additions,
                        plan.assignments.getOrDefault(variable, List.of()),
                        sameMethod ? offset : Integer.MAX_VALUE, sameMethod, environments, readValue);
                    if (first == null)
                        continue;
                    anyAddition = true;
                    if (sameMethod)
                    {
                        // Состояние после вставки может потерять тип ранее существовавших элементов.
                        List<TypeItem> before = interactive == null
                            ? TypeSystemUtil.getVariableTypesAtOffset(variable, first.start, environments)
                            : interactive.variableNative(variable, first.start, environments, null);
                        appendArrayElements(previousElements, before, resource);
                    }
                }
                for (TypeItem element : elements)
                    addElement(previousElements, element);
                if (!anyAddition || previousElements.isEmpty())
                    return types;
                Type array = extendedArray(previousElements, variable);
                List<TypeItem> result = new ArrayList<>();
                for (TypeItem item : types)
                    if (!"Array".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                        result.add(item);
                result.add(array);
                return result;
            }
            catch (java.util.concurrent.CancellationException | org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException | LinkageError failure)
            {
                return types;
            }
            finally
            {
                resolving.remove(variable);
                if (resolving.isEmpty())
                    RESOLVING.remove();
            }
        }

        private static void appendArrayElements(List<TypeItem> elements, List<TypeItem> types, Resource resource)
        {
            for (TypeItem item : types)
            {
                if (!"Array".equals(McoreUtil.getTypeName(item))) //$NON-NLS-1$
                    continue;
                // Типизированный массив платформы может храниться в состоянии переменной как прокси.
                EObject resolved = ForeignModuleModel.resolveForHint(item, resource);
                List<TypeItem> values = resolved instanceof Type type ? collectionTypeValues(type) : List.of();
                for (TypeItem element : values)
                    if (!"Arbitrary".equals(McoreUtil.getTypeName(element))) //$NON-NLS-1$
                        addElement(elements, element);
            }
        }

        private static Addition appendCollected(List<TypeItem> elements, List<Addition> additions,
            List<Integer> assignments, int window, boolean sameMethod, Environments environments,
            java.util.function.BiFunction<Expression, Environments, List<TypeItem>> computer)
        {
            int from = 0;
            for (int assignment : assignments)
                if (assignment <= window)
                    from = Math.max(from, assignment);
            int count = 0;
            Addition first = null;
            for (Addition addition : additions)
            {
                // Чужой метод не отсекаем по директиве: вложение переносится как есть.
                if (addition.start < from || addition.end > window
                    || sameMethod && !addition.environments.containsAny(environments))
                    continue;
                if (++count > 2)
                    break;
                if (first == null)
                    first = addition;
                Environments written = sameMethod || addition.environments == null
                    ? environments : addition.environments;
                List<TypeItem> inferred = computer.apply(addition.value, written);
                for (TypeItem element : inferred)
                    addElement(elements, element);
            }
            return first;
        }

        private static void addElement(List<TypeItem> elements, TypeItem item)
        {
            if (item == null)
                return;
            String name = McoreUtil.getTypeName(item);
            if (!(item instanceof ExtendedType)
                && !(item instanceof com._1c.g5.v8.dt.bsl.model.ExtendedCollectionType)
                && elements.stream().anyMatch(existing -> java.util.Objects.equals(name, McoreUtil.getTypeName(existing))))
                return;
            if (!elements.contains(item))
                elements.add(item);
        }

        private static Expression addedValue(Invocation invocation)
        {
            if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                || !(access.getSource() instanceof StaticFeatureAccess))
                return null;
            List<Expression> args = invocation.getParams();
            String name = access.getName();
            if (("Добавить".equalsIgnoreCase(name) || "Add".equalsIgnoreCase(name)) && args.size() == 1) //$NON-NLS-1$ //$NON-NLS-2$
                return args.get(0);
            if (("Вставить".equalsIgnoreCase(name) || "Insert".equalsIgnoreCase(name)) && args.size() == 2) //$NON-NLS-1$ //$NON-NLS-2$
                return args.get(1);
            return null;
        }

        private static record Addition(int start, int end, Expression value, Environments environments) {}

        private static final class Plan extends CollectionPlan
        {
            private final java.util.Map<Variable, List<Addition>> additions = new java.util.IdentityHashMap<>();
            private final java.util.Map<Variable, List<Integer>> assignments = new java.util.IdentityHashMap<>();

            private Plan(Method method, ICompositeNode node)
            {
                super(node);
                for (com._1c.g5.v8.dt.bsl.model.SimpleStatement statement : EcoreUtil2.getAllContentsOfType(
                    method, com._1c.g5.v8.dt.bsl.model.SimpleStatement.class))
                    if (statement.getLeft() instanceof StaticFeatureAccess access)
                    {
                        Variable variable = plannedVariable(access);
                        ICompositeNode position = NodeModelUtils.findActualNodeFor(statement);
                        if (variable != null && position != null)
                            assignments.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(position.getEndOffset());
                    }
                for (Invocation invocation : EcoreUtil2.getAllContentsOfType(method, Invocation.class))
                {
                    Expression value = addedValue(invocation);
                    if (value == null)
                        continue;
                    Variable variable = plannedVariable(((DynamicFeatureAccess)invocation.getMethodAccess()).getSource());
                    ICompositeNode position = NodeModelUtils.findActualNodeFor(invocation);
                    Environmental owner = EcoreUtil2.getContainerOfType(invocation, Environmental.class);
                    if (variable != null && position != null && owner != null)
                        additions.computeIfAbsent(variable, ignored -> new ArrayList<>()).add(new Addition(
                            position.getOffset(), position.getEndOffset(), value, owner.environments()));
                }
                for (List<Addition> calls : additions.values())
                    calls.sort(java.util.Comparator.comparingInt(Addition::start));
            }

            static Plan of(Method method)
            {
                return BslLiteralValues.measureRefinedTypes(BslLiteralValues.ValidationPhase.REFINED_COLLECTION_PLAN,
                    () -> cachedPlan(method));
            }

            private static Plan cachedPlan(Method method)
            {
                ICompositeNode node = NodeModelUtils.findActualNodeFor(method);
                for (var iterator = method.eAdapters().iterator(); iterator.hasNext();)
                    if (iterator.next() instanceof Plan existing)
                    {
                        if (existing.canReuse(method, node))
                            return existing;
                        iterator.remove();
                    }
                Plan plan = new Plan(method, node);
                method.eAdapters().add(plan);
                return plan;
            }
        }

    }

    /**
     * Обход дефекта EDT: тип переменной модуля терялся в методе, перед которым стоит метод
     * с другой директивой ({@code &НаКлиентеНаСервереБезКонтекста} перед {@code &НаКлиенте}).
     * <p>
     * Состояние типа переменной модуля заводится на каждый метод, смещение в нём —
     * <b>относительно начала метода</b> (абсолютное = {@code getOffset() + getBlockOffset()}).
     * {@code VariableTypeStateProvider.getNearestByOffset(int)} берёт по ближайшему состоянию
     * из каждой группы сред, а затем {@code getBestStates} при пересекающихся средах оставляет
     * состояние с большим смещением, сравнивая <b>относительные</b> смещения. Более длинная
     * директива верхнего метода даёт большее относительное смещение — остаётся его состояние,
     * и {@code TypesComputer} отсекает его как лежащее вне текущего метода: типов нет.
     * <p>
     * Исправление — группа состояний с тем же отбором, но по абсолютным смещениям. Ставится
     * вместо штатной после каждого расчёта; флажок проекта не нужен — это ошибка самой EDT.
     * <p>
     * Когда EDT исправит дефект, подмена не нужна: один раз за сессию смотрим байткод штатного
     * {@code getBestStates} — если он уже учитывает {@code getBlockOffset} (или устроен иначе),
     * ничего не делаем.
     */
    private static final class ModuleVariableStates
        extends ThreadSafeVariableTypeStateProvider
    {
        /** Нужна ли подмена в этой версии EDT; считается один раз. */
        private static volatile Boolean needed;

        static void fix(Module module)
        {
            if (module == null || module.eIsProxy() || !isNeeded())
                return;
            try
            {
                for (DeclareStatement declare : module.allDeclareStatements())
                {
                    for (ExplicitVariable variable : declare.getVariables())
                    {
                        VariableTypeStateProviderCollector collector =
                            variable != null ? variable.getTypeStateProvider() : null;
                        if (collector == null)
                            continue;
                        for (TypeSystemMode mode : TypeSystemMode.values())
                        {
                            VariableTypeStateProvider provider = collector.get(mode);
                            if (provider == null || provider instanceof ModuleVariableStates)
                                continue;
                            ModuleVariableStates fixed = new ModuleVariableStates();
                            fixed.addStates(provider.getAll());
                            collector.add(mode, fixed);
                        }
                    }
                }
            }
            catch (Throwable t)
            {
                Global.logError("ModuleVariableStates", "fix", t); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        @Override
        public List<VariableTypeState> getNearestByOffset(int offset)
        {
            // Ближайшее не дальше offset в каждой группе сред — как InnerProvider.getNearestByOffset.
            List<Environments> groups = new ArrayList<>();
            List<VariableTypeState> nearest = new ArrayList<>();
            for (VariableTypeState state : getAll())
            {
                if (state == null)
                    continue;
                int position = absoluteOffset(state);
                if (position > offset)
                    continue;
                int group = groups.indexOf(state.getEnvironments());
                if (group < 0)
                {
                    groups.add(state.getEnvironments());
                    nearest.add(state);
                }
                else if (position >= absoluteOffset(nearest.get(group)))
                {
                    nearest.set(group, state);
                }
            }
            if (nearest.size() <= 1)
                return nearest;
            // Как getBestStates, но по абсолютным смещениям.
            List<VariableTypeState> best = new ArrayList<>();
            for (VariableTypeState state : nearest)
            {
                boolean keep = true;
                for (VariableTypeState other : nearest)
                {
                    if (other != state
                        && state.getEnvironments().containsAny(other.getEnvironments())
                        && absoluteOffset(state) < absoluteOffset(other))
                    {
                        keep = false;
                        break;
                    }
                }
                if (keep)
                    best.add(state);
            }
            return best;
        }

        private static int absoluteOffset(VariableTypeState state)
        {
            return state.getOffset() + state.getBlockOffset();
        }

        private static boolean isNeeded()
        {
            Boolean value = needed;
            if (value == null)
            {
                value = Boolean.valueOf(hasDefect());
                needed = value;            }
            return value.booleanValue();
        }

        /**
         * Дефект на месте, если штатный {@code getBestStates} есть и не зовёт
         * {@code getBlockOffset}. Метод пропал или класс не читается — считаем, что EDT
         * переделала отбор, и не вмешиваемся.
         */
        private static boolean hasDefect()
        {
            Class<?> target = VariableTypeStateProvider.class;
            String resource = target.getName().replace('.', '/') + ".class"; //$NON-NLS-1$
            ClassLoader loader = target.getClassLoader();
            try (java.io.InputStream in = loader != null ? loader.getResourceAsStream(resource) : null)
            {
                if (in == null)
                    return false;
                boolean[] found = new boolean[2]; // [0] метод есть, [1] зовёт getBlockOffset
                new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(
                    new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9)
                    {
                        @Override
                        public org.objectweb.asm.MethodVisitor visitMethod(int access, String name,
                            String descriptor, String signature, String[] exceptions)
                        {
                            if (!"getBestStates".equals(name)) //$NON-NLS-1$
                                return null;
                            found[0] = true;
                            return new org.objectweb.asm.MethodVisitor(org.objectweb.asm.Opcodes.ASM9)
                            {
                                @Override
                                public void visitMethodInsn(int opcode, String owner, String method,
                                    String methodDescriptor, boolean isInterface)
                                {
                                    if ("getBlockOffset".equals(method)) //$NON-NLS-1$
                                        found[1] = true;
                                }
                            };
                        }
                    }, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                return found[0] && !found[1];
            }
            catch (Throwable t)
            {
                Global.logError("ModuleVariableStates", "hasDefect", t); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
        }
    }

    // #region agent log
    /** Диагностика: последний полный расчёт модуля отменён или упал. */
    static boolean isIncompleteResourceForDiag(Resource resource)
    {
        return resource != null && ComfortTreeTypeSystem.INCOMPLETE_RESOURCES.contains(resource);
    }
    // #endregion

    /**
     * Система типов EDT плюс наш проход. Единственный потребитель — {@link #install()},
     * поэтому вложенный класс, а не отдельный файл.
     */
    private static final class ComfortTreeTypeSystem
        extends BslTreeTypeSystem
    {
        private record AdditionalMethods(Method primary, Set<Method> methods) {}

        private static final ThreadLocal<AdditionalMethods> ADDITIONAL_METHODS = new ThreadLocal<>();

        private static Object typePassMethods(Object callers, Object method)
        {
            Object selected = CallerDeferral.ROOT.get() == method ? List.of() : callers;
            AdditionalMethods additional = ADDITIONAL_METHODS.get();
            if (additional == null || additional.primary() != method || !(selected instanceof Collection<?> current))
                return selected;
            Set<Object> methods = new LinkedHashSet<>(current);
            methods.addAll(additional.methods());
            methods.remove(method);
            return methods;
        }

        /** Частичный проход должен обновить входы методов, которым вызывающие передают изменившийся результат. */
        private static AdditionalMethods additionalMethods(Module module, CancelIndicator cancelIndicator)
        {
            if (isCanceled(cancelIndicator) || !Boolean.getBoolean(CallerDeferral.FILTER + ".woven")
                || !(module.eResource() instanceof BslResource resource) || !resource.isOnlyMethodReparse()
                || !(resource.getParseResult() instanceof PartialParseResult partial))
                return null;
            var bundle = org.osgi.framework.FrameworkUtil.getBundle(BslTreeTypeSystem.class);
            Method primary = resource.getReparseMethod();
            Collection<?> callers = CallerDeferral.callers(primary);
            Set<Method> recalculated = new LinkedHashSet<>();
            recalculated.add(primary);
            for (Object caller : callers)
                if (caller instanceof Method method)
                    recalculated.add(method);
            Set<Method> methods = new LinkedHashSet<>();
            // Срез 2026-05 штатно пропускает даже прямых вызываемых переразобранного метода.
            if (bundle != null && "28.0.1.v202605050943".equals(bundle.getVersion().toString()))
                for (Method callee : partial.getCalleesMethod())
                    if (callee.eResource() == resource && !callee.getFormalParams().isEmpty())
                        methods.add(callee);
            if (primary instanceof Function)
            {
                Set<Method> scheduled = new LinkedHashSet<>(recalculated);
                var pending = new ArrayDeque<>(recalculated);
                pending.remove(primary);
                while (!pending.isEmpty() && !isCanceled(cancelIndicator))
                {
                    for (Method callee : pending.removeFirst().getCallees())
                    {
                        if (scheduled.contains(callee) || callee.eResource() != resource || callee.getFormalParams().isEmpty())
                            continue;
                        // Сброс допустим, когда этот проход заново соберёт вклады всех вызовов.
                        // Рекурсивный вызов входит в тело самого добавляемого метода.
                        if (callee.getCallers().stream().anyMatch(caller -> caller != callee && !scheduled.contains(caller)))
                            continue;
                        scheduled.add(callee);
                        methods.add(callee);
                        pending.addLast(callee);
                    }
                }
            }
            methods.removeAll(recalculated);
            // Проверка уже знает о связях «см.». Включаем их и в штатный пересчёт типов,
            // чтобы устаревшие состояния и привязки полей исчезали также после удаления из описания.
            methods.addAll(BslXtextDocumentHook.documentationTypeDependents(resource, primary));
            Global.tempLog("bsl-input-type-refresh", "module=" + resource.getURI() + " primary=" + primary.getName()
                + " callers=" + recalculated.stream().map(Method::getName).toList()
                + " extra=" + methods.stream().map(Method::getName).toList());
            return methods.isEmpty() ? null : new AdditionalMethods(primary, methods);
        }

        @Override
        public void installTypeSystem(Module module, CancelIndicator cancelIndicator)
        {
            // Сохранение редакторов при закрытии запускает AutoBuildJob без отмены.
            // Отменяем и штатный первый проход, а не только своё дополнение к нему.
            CancelIndicator shutdownAware = () -> isCanceled(cancelIndicator) || isWorkbenchClosing();
            boolean scopeOwner = beginExportVarsScope();
            Resource resource = module == null ? null : module.eResource();
            boolean complete = false;
            boolean queryScopeOwner = BslQueryResultTypes.beginOpenModuleCalculation(module);
            try (InteractiveTypesScope ignored = suspendInteractiveTypes())
            {
                if (isWorkbenchClosing())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                installTypeSystemInScope(module, shutdownAware);
                // Отмена штатного прохода может завершиться обычным return. При закрытии
                // передаём отмену вызывающей сборке, чтобы она не приняла пустой результат.
                if (isWorkbenchClosing())
                    throw new org.eclipse.core.runtime.OperationCanceledException();
                complete = !isCanceled(shutdownAware);
            }
            finally
            {
                BslQueryResultTypes.endOpenModuleCalculation(queryScopeOwner);
                if (resource != null)
                {
                    if (complete)
                        INCOMPLETE_RESOURCES.remove(resource);
                    else
                        INCOMPLETE_RESOURCES.add(resource);
                }
                endExportVarsScope(scopeOwner);
            }
        }

        /**
         * Ресурсы модулей, чей последний полный расчёт отменён или упал. Отменённый расчёт
         * оставляет методы без состояний, а следующие частичные (правка тела) пересчитывают
         * только переразобранный метод — остальные так и остаются пустыми (лог 18.10:
         * `ОписаниеУзла` NORMAL=noProvider после отмены в Xtext Editor Reconciler, «ОписаниеУзла().»
         * — 0 членов). Следующий расчёт такого модуля делается полным.
         */
        private static final java.util.Set<Resource> INCOMPLETE_RESOURCES = java.util.Collections
            .synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

        private void installTypeSystemInScope(Module module, CancelIndicator cancelIndicator)
        {
            Runnable restoreFull = null;
            if (module.eResource() != null && INCOMPLETE_RESOURCES.contains(module.eResource()))
            {
                Object partial = partialParseResult(module);
                if (partial != null && !BslDocCommentComputedTypes.isBuildThread())
                {
                    // Вне сборки — не здесь: полный расчёт в перевязке, синхронизации автодополнения
                    // или связи со схемой сам отменяется вводом, и после каждой отмены следующий снова
                    // полный — цепочка 3–5-секундных расчётов, автодополнение ждало 8 с (лог 18.10
                    // 02:50). Модуль пересчитается целиком при следующем автодополнении в нём.
                    StaleTypes.wholeModule(module.eResource());
                }
                else if (partial != null)
                {
                    try
                    {
                        restoreFull = substituteReparseMethod(partial, null);
                    }
                    catch (IllegalStateException ignored)
                    {
                        // Поле разбора недоступно — остаётся частичный расчёт.
                    }
                }
            }
            // Признак частичности снят на весь расчёт: и второй проход должен идти полным.
            try
            {
                var deferred = CallerDeferral.forPartialPass(module);
                Method previous = CallerDeferral.ROOT.get();
                if (deferred != null)
                    CallerDeferral.ROOT.set(deferred);
                try
                {
                    installTypeSystemPass(module, cancelIndicator);
                }
                finally
                {
                    if (previous == null)
                        CallerDeferral.ROOT.remove();
                    else
                        CallerDeferral.ROOT.set(previous);
                }
                secondPassIfNeeded(module, cancelIndicator);
            }
            finally
            {
                if (restoreFull != null)
                    restoreFull.run();
            }
        }

        private void secondPassIfNeeded(Module module, CancelIndicator cancelIndicator)
        {
            // Закрытие workbench само по себе не отменяет AutoBuildJob. Дополнительный
            // проход при закрытии не нужен, а сохранение workspace ждёт его окончания.
            if (stopSecondPass(cancelIndicator))
                return;
            // Единственный источник рассчитанных типов возврата для ссылок «см.»: сами мы
            // модули не считаем — только запоминаем то, что EDT посчитал. Ссылки модуля на
            // собственные функции EDT разрешил в этом же расчёте, до записи, — без слияния;
            // если такие есть и тип изменился, модуль считается ещё раз (не больше одного).
            // Отменённый расчёт недосчитан: его типы запомнились бы как «изменившиеся» и запустили
            // бы полный второй проход, который сборке пришлось бы ждать (лог 18.10: сборка отменяет
            // расчёт УправлениеДоступомСлужебный, remembered=160→67→0, второй проход 17 с, закрытие
            // EDT ждёт сборку).
            if (isCanceled(cancelIndicator))
                return;
            java.util.Set<String> changed = BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
            if (stopSecondPass(cancelIndicator))
                return;
            Object partial = partialParseResult(module);
            // Вне сборки второго прохода нет: тип самой изменённой функции посчитан первым проходом,
            // а методы, ссылающиеся на неё «см.», только помечаются устаревшими и пересчитываются
            // по одному — тот, где вызвано автодополнение ({@link #refreshTypesForAssist}). Пересчёт
            // всех сразу — 25 с ожидания на правку в модуле БСП (лог 18.10), из своего задания он
            // невозможен (EDT падает вне контекста перевязки). В сборке — сразу: её проверки идут
            // следом и должны видеть слитые типы.
            if (!BslDocCommentComputedTypes.isBuildThread())
            {
                if (!changed.isEmpty())
                    StaleTypes.add(module.eResource(), changed);
                else if (partial == null)
                    // Полный расчёт без изменений: всё посчитано по свежему кэшу.
                    StaleTypes.clear(module.eResource());
                return;
            }
            if (changed.isEmpty())
                return;
            if (partial == null)
            {
                // Полный переразбор: повторный штатный расчёт всего модуля. Готовые состояния тела
                // он не пересоздаёт (параметр в теле оставался без слияния, лог 18.10: «Структура.»
                // — 0 членов), поэтому NORMAL сначала сбрасывается.
                SecondPassProgress progress = new SecondPassProgress(module, 0);
                try
                {
                    for (Method method : module.allMethods())
                        dropNormalStates(method);
                    for (Variable variable : EcoreUtil2.getAllContentsOfType(module, Variable.class))
                        dropNormal(variable.getTypeStateProvider());
                    installTypeSystemPass(module, cancelIndicator);
                    if (!isCanceled(cancelIndicator))
                    {
                        BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
                        BslDocCommentComputedTypes.bumpTypesGeneration();
                    }
                }
                finally
                {
                    progress.finish();
                }
                return;
            }
            // Частичный переразбор (правка тела метода): штатный расчёт берёт только
            // переразобранный метод и его вызывающих (initFinalStateForMethod: isOnlyMethodReparse →
            // getDependMethodsTree). Методы со ссылкой «см.» на изменённую функцию — не вызывающие,
            // их тот же частичный расчёт проходит по одному: переразобранным методом на время
            // прохода подставляется ссылающийся. Полный расчёт модуля здесь не годится — на модуле
            // БСП это ~20 с на правку.
            List<Method> dependents = BslDocCommentComputedTypes.methodsReferencing(module, changed);
            SecondPassProgress progress = new SecondPassProgress(module, dependents.size());
            try
            {
                for (Method dependent : dependents)
                {
                    if (stopSecondPass(cancelIndicator))
                    {
                        return;
                    }
                    // Отмена в «Ходе выполнения»: оставшиеся методы сохраняют прежний слитый тип.
                    if (progress.cancelRequestedByUser())
                    {
                        break;
                    }
                    progress.step(dependent.getName());
                    Runnable restore;
                    try
                    {
                        restore = substituteReparseMethod(partial, dependent);
                    }
                    catch (IllegalStateException ignored)
                    {
                        // Поле разбора недоступно — ссылающиеся методы останутся с прежним типом.
                        return;
                    }
                    try
                    {
                        dropNormalStates(dependent);
                        for (Object caller : com._1c.g5.v8.dt.bsl.util.BslUtil.getDependMethodsTree(dependent))
                            if (caller instanceof Method callerMethod)
                                dropNormalStates(callerMethod);
                        stockInstall(module, cancelIndicator);
                        BslFormTypeContextEnrichment.enrichMethod(dependent);
                        enrich(this, module, dependent);
                    }
                    finally
                    {
                        restore.run();
                    }
                    progress.stepDone();
                }
            }
            finally
            {
                progress.finish();
            }
            ModuleVariableStates.fix(module);
            if (!isCanceled(cancelIndicator))
            {
                BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
                // Запас членов автодополнения у точки посчитан по прежним состояниям.
                BslDocCommentComputedTypes.bumpTypesGeneration();
            }
        }

        private static boolean stopSecondPass(CancelIndicator cancelIndicator)
        {
            boolean canceled = isCanceled(cancelIndicator);
            boolean closing = isWorkbenchClosing();
            return canceled || closing;
        }

        private static boolean isWorkbenchClosing()
        {
            return !PlatformUI.isWorkbenchRunning() || PlatformUI.getWorkbench().isClosing();
        }

        private static boolean isCanceled(CancelIndicator cancelIndicator)
        {
            return cancelIndicator != null && cancelIndicator.isCanceled();
        }

        /** Полный повторный расчёт модуля со сбросом NORMAL (вызывающий держит блокировку ресурса). */
        void recomputeModuleFully(Module module, CancelIndicator cancelIndicator)
        {
            Object partial = partialParseResult(module);
            Runnable restore = partial == null ? null : substituteReparseMethod(partial, null);
            try
            {
                for (Method method : module.allMethods())
                    dropNormalStates(method);
                for (Variable variable : EcoreUtil2.getAllContentsOfType(module, Variable.class))
                    dropNormal(variable.getTypeStateProvider());
                underNonInterruptableBm(this, module, () ->
                {
                    installTypeSystemPass(module, cancelIndicator);
                    return null;
                });
            }
            finally
            {
                if (restore != null)
                    restore.run();
            }
        }

        /**
         * Пересчёт одного ссылающегося метода и его вызывающих штатным частичным расчётом
         * (вызывающий держит блокировку ресурса).
         *
         * @return {@code false}, если подставить метод не удалось
         */
        boolean recomputeDependent(Module module, Method dependent, CancelIndicator cancelIndicator)
        {
            return recomputeDependent(module, dependent, false, cancelIndicator);
        }

        private boolean recomputeDependent(Module module, Method dependent, boolean documented,
            CancelIndicator cancelIndicator)
        {
            Object partial = partialParseResult(module);
            Runnable restore = partial != null ? substituteReparseMethod(partial, dependent)
                : installTemporaryPartialParse(module, dependent);
            if (restore == null)
                return false;
            try
            {
                Set<Method> affected = new LinkedHashSet<>();
                affected.add(dependent);
                for (Object caller : com._1c.g5.v8.dt.bsl.util.BslUtil.getDependMethodsTree(dependent))
                    if (caller instanceof Method callerMethod)
                        affected.add(callerMethod);
                for (Method method : affected)
                {
                    dropNormalStates(method);
                    if (documented && method.eResource() == module.eResource())
                    {
                        discardDocumentedLightStates(method);
                        clearDerivedPropertyBindings(method);
                    }
                }
                underNonInterruptableBm(this, module, () ->
                {
                    stockInstall(module, cancelIndicator, false);
                    return null;
                });
                BslFormTypeContextEnrichment.enrichMethod(dependent);
                enrich(this, module, dependent);
                return true;
            }
            finally
            {
                restore.run();
            }
        }

        private boolean recomputeExportCallers(Module module, Set<Method> callers, boolean documented,
            CancelIndicator cancellation)
        {
            long start = System.nanoTime();
            Method primary = callers.iterator().next();
            Runnable restore = Boolean.getBoolean(CallerDeferral.FILTER + ".woven")
                ? installTemporaryPartialParse(module, primary) : null;
            if (restore == null)
            {
                Global.tempLog("bsl-export-index-editor-refresh", "type-pass module=" + module.eResource().getURI()
                    + " mode=sequential roots=" + callers.size());
                for (Method caller : callers)
                    if (cancellation.isCanceled() || !recomputeDependent(module, caller, documented, cancellation))
                        return false;
                return !cancellation.isCanceled();
            }

            Set<Method> affected = new LinkedHashSet<>(callers);
            int clearedBindings = 0;
            try
            {
                // Тот же граф, что BslUtil.getDependMethodsTree, с общей очередью для всех корней.
                var pending = new ArrayDeque<>(callers);
                while (!pending.isEmpty())
                {
                    if (cancellation.isCanceled())
                        return false;
                    for (Block block : pending.removeFirst().getCallers())
                        if (block instanceof Method method && method.eResource() != null && affected.add(method))
                            pending.addLast(method);
                }
                for (Method method : affected)
                {
                    dropNormalStates(method);
                    if (method.eResource() != module.eResource())
                        continue;
                    if (documented)
                        discardDocumentedLightStates(method);
                    clearedBindings += clearDerivedPropertyBindings(method);
                }
                underNonInterruptableBm(this, module, () ->
                {
                    stockInstall(module, cancellation, false, new AdditionalMethods(primary, affected));
                    return null;
                });
                if (cancellation.isCanceled())
                    return false;
                for (Method caller : callers)
                {
                    BslFormTypeContextEnrichment.enrichMethod(caller);
                    enrich(this, module, caller);
                }
                return !cancellation.isCanceled();
            }
            finally
            {
                restore.run();
                Global.tempLog("bsl-export-index-editor-refresh", "type-pass module=" + module.eResource().getURI()
                    + " mode=batch roots=" + callers.size() + " methods=" + affected.size()
                    + " clearedBindings=" + clearedBindings + " canceled=" + cancellation.isCanceled()
                    + " us=" + (System.nanoTime() - start) / 1000);
            }
        }

        private static void discardDocumentedLightStates(Method method)
        {
            // TypesComputer берёт LIGHT переменной раньше NORMAL. После изменения цели «см.»
            // прежний LIGHT параметра может оставить старые поля даже после досчёта NORMAL.
            new TypeSystemUtil.TypeStateDiscarder(method).process(TypeSystemMode.LIGHT);
        }

        private static int clearDerivedPropertyBindings(Method method)
        {
            int cleared = 0;
            // Связь поля принадлежит старому типу, даже если его имя не изменилось.
            for (DynamicFeatureAccess access : EcoreUtil2.getAllContentsOfType(method, DynamicFeatureAccess.class))
            {
                if (access.getFeatureEntries().stream().noneMatch(entry -> entry.getFeature() instanceof DerivedProperty))
                    continue;
                access.getFeatureEntries().clear();
                access.eUnset(BslPackage.Literals.DYNAMIC_FEATURE_ACCESS__FEATURE_ENTRIES);
                cleared++;
            }
            return cleared;
        }

        /**
         * Модуль разобран полностью: ставим ресурсу временный штатный частичный результат разбора
         * {@code new PartialParseResult(текущий, метод)} (конструктор публичный), чтобы штатный
         * расчёт взял только этот метод и его вызывающих — как после правки тела. Полная перевязка
         * разрешила «см.» до записи типа в кэш, и «готовыми» её состояния считать нельзя (18.10
         * 09:18: пересчёт за 0 мс, параметр «Структура» остался Undefined).
         *
         * @return возврат прежнего результата разбора или {@code null}, если поставить не удалось
         */
        private static Runnable installTemporaryPartialParse(Module module, Method method)
        {
            Resource resource = module.eResource();
            if (!(resource instanceof org.eclipse.xtext.resource.XtextResource xtext))
                return null;
            try
            {
                org.eclipse.xtext.parser.IParseResult current = xtext.getParseResult();
                if (current == null)
                    return null;
                Class<?> partialClass = Class.forName(
                    "com._1c.g5.v8.dt.bsl.parser.antlr.PartialParseResult", true, //$NON-NLS-1$
                    BslStructureInsertCommentTypes.class.getClassLoader());
                var temporary = (org.eclipse.xtext.parser.IParseResult)partialClass
                    .getConstructor(org.eclipse.xtext.parser.IParseResult.class, Method.class)
                    .newInstance(current, method);
                return BslSourceModelCache.installTemporaryParse(xtext, current, temporary, method.getName());
            }
            catch (ReflectiveOperationException | RuntimeException | LinkageError ignored)
            {
                // Поле разбора недоступно в этой версии EDT — пересчёт метода пропускается.
                return null;
            }
        }

        /** Вызывающие методы частичного разбора ждут завершения запроса автодополнения. */
        private static final class CallerDeferral
        {
            private static final String FILTER = "tormozit.bslTypes.assistCallers"; //$NON-NLS-1$
            private static final ThreadLocal<Method> ROOT = new ThreadLocal<>();
            private static final Map<Resource, CallerDeferral> ACTIVE = new java.util.WeakHashMap<>();
            private static final long IDLE_DELAY_MS = 500;

            private final java.lang.ref.WeakReference<IXtextDocument> document;
            private final java.lang.ref.WeakReference<Resource> resource;
            private final Map<String, Integer> pending = new HashMap<>();
            private final Job refresh;
            private int users;
            private int revision;

            private CallerDeferral(Resource resource, IXtextDocument document)
            {
                this.document = new java.lang.ref.WeakReference<>(document);
                this.resource = new java.lang.ref.WeakReference<>(resource);
                refresh = new Job("Комфорт: обновление типов вызывающих методов") //$NON-NLS-1$
                {
                    @Override
                    protected IStatus run(IProgressMonitor monitor)
                    {
                        CallerDeferral.this.refresh(monitor);
                        return Status.OK_STATUS;
                    }
                };
                refresh.setSystem(true);
                refresh.setPriority(Job.DECORATE);
            }

            static Runnable begin(Resource resource, IXtextDocument document)
            {
                CallerDeferral state;
                synchronized (ACTIVE)
                {
                    state = ACTIVE.computeIfAbsent(resource, model -> new CallerDeferral(model, document));
                    state.users++;
                }
                state.refresh.cancel();
                return state::close;
            }

            static Method forPartialPass(Module module)
            {
                if (!Boolean.getBoolean(FILTER + ".woven") || BslDocCommentComputedTypes.isBuildThread() //$NON-NLS-1$
                    || !(module.eResource() instanceof com._1c.g5.v8.dt.bsl.resource.BslResource resource)
                    || !resource.isOnlyMethodReparse())
                    return null;
                Method method = resource.getReparseMethod();
                if (method == null || method.getName() == null || method.getCallers().isEmpty())
                    return null;
                synchronized (ACTIVE)
                {
                    CallerDeferral deferral = ACTIVE.get(resource);
                    if (deferral == null || deferral.users == 0)
                        return null;
                    deferral.pending.put(method.getName(), ++deferral.revision);
                }
                if (ContextParameterTrace.module(resource) && ContextParameterTrace.method(method.getName()))
                    ContextParameterTrace.write(resource, "refresh.deferred method=" + method.getName()
                        + " methodId=" + ContextParameterTrace.id(method));
                return method;
            }

            static Collection<?> callers(Method method)
            {
                return ROOT.get() == method ? List.of()
                    : com._1c.g5.v8.dt.bsl.util.BslUtil.getDependMethodsTree(method);
            }

            private void close()
            {
                synchronized (ACTIVE)
                {
                    users--;
                }
                schedule();
            }

            private void schedule()
            {
                synchronized (ACTIVE)
                {
                    if (users == 0 && !pending.isEmpty() && document.get() != null && resource.get() != null)
                        refresh.schedule(IDLE_DELAY_MS);
                }
            }

            private void refresh(IProgressMonitor monitor)
            {
                Map<String, Integer> batch;
                synchronized (ACTIVE)
                {
                    if (users != 0 || pending.isEmpty())
                        return;
                    batch = new HashMap<>(pending);
                }
                IXtextDocument doc = document.get();
                Resource expected = resource.get();
                boolean traceContext = ContextParameterTrace.module(expected)
                    && batch.keySet().stream().anyMatch(ContextParameterTrace::method);
                if (traceContext)
                    ContextParameterTrace.write(expected, "refresh.begin methods=" + batch);
                if (doc == null || expected == null || Global.getField(doc, "resource") != expected) //$NON-NLS-1$
                {
                    if (traceContext)
                        ContextParameterTrace.write(expected, "refresh.detached methods=" + batch);
                    return;
                }
                try
                {
                    Boolean done = ContentAssistSessionReloader.readOnlyPeekAstLowPriority(doc, monitor, live ->
                    {
                        if (live != expected || monitor.isCanceled()
                            || !ContentAssistSessionReloader.isAssistModelReadyUpTo(doc, live, Integer.MAX_VALUE)
                            || !(BslNodeLookup.rootAst(live) instanceof Module module)
                            || !(peekTreeTypeSystem() instanceof ComfortTreeTypeSystem tree))
                            return false;
                        Object lock = Global.invoke(live, "getLock"); //$NON-NLS-1$
                        if (lock == null)
                            return false;
                        return underLinkLock(live, lock, () -> refreshMethods(tree, module, batch.keySet(), monitor));
                    });
                    if (traceContext)
                        ContextParameterTrace.write(expected, "refresh.result methods=" + batch + " updated=" + done
                            + " canceled=" + monitor.isCanceled()
                            + " revision=" + FunctionReturnTypes.knownContextRevision(expected.getURI()));
                    boolean readyForValidation = false;
                    if (Boolean.TRUE.equals(done))
                    {
                        synchronized (ACTIVE)
                        {
                            batch.forEach((name, version) -> pending.remove(name, version));
                            readyForValidation = pending.isEmpty();
                        }
                    }
                    if (readyForValidation)
                        ContentAssistSessionReloader.deferredCallerTypesReady(doc);
                }
                finally
                {
                    if (traceContext)
                        ContextParameterTrace.write(expected, "refresh.end methods=" + batch
                            + " canceled=" + monitor.isCanceled());
                    schedule();
                }
            }

            private static boolean refreshMethods(ComfortTreeTypeSystem tree, Module module, Set<String> names,
                IProgressMonitor monitor)
            {
                var methods = new ArrayList<Method>();
                for (Method method : module.allMethods())
                    if (names.contains(method.getName()))
                        methods.add(method);
                return underNonInterruptableBm(tree, module, () ->
                {
                    if (methods.size() != names.size())
                    {
                        tree.recomputeModuleFully(module, monitor::isCanceled);
                    }
                    else
                    {
                        for (Method method : methods)
                        {
                            if (monitor.isCanceled())
                                return false;
                            Object partial = partialParseResult(module);
                            Runnable restore = partial == null ? installTemporaryPartialParse(module, method)
                                : substituteReparseMethod(partial, method);
                            if (restore == null)
                                return false;
                            try
                            {
                                tree.installTypeSystemPass(module, monitor::isCanceled);
                            }
                            finally
                            {
                                restore.run();
                            }
                        }
                    }
                    if (monitor.isCanceled())
                        return false;
                    BslDocCommentComputedTypes.rememberModuleReturnTypes(module);
                    BslDocCommentComputedTypes.bumpTypesGeneration();
                    return true;
                });
            }
        }

        /**
         * Функции модуля, сменившие версию после его последнего полного расчёта, — их «см.» в
         * других методах разрешены по прежнему типу. Методы пересчитываются по одному, лениво:
         * тот, в котором вызвано автодополнение ({@link #refreshTypesForAssist}).
         */
        private static final class StaleTypes
        {
            private static final java.util.Map<Resource, StaleTypes> BY_RESOURCE =
                java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

            final java.util.Set<String> names = new java.util.HashSet<>();
            /** Расчёт модуля отменён и мог оставить методы без состояний — пересчитать целиком. */
            boolean wholeModule;
            /** Растёт с каждым пополнением {@link #names}. */
            int version;
            /** Имя метода (нижний регистр) → {@link #version}, при которой он пересчитан. */
            final java.util.Map<String, Integer> refreshed = new java.util.HashMap<>();

            static void add(Resource resource, java.util.Set<String> changed)
            {
                if (resource == null)
                    return;
                StaleTypes stale = BY_RESOURCE.computeIfAbsent(resource, key -> new StaleTypes());
                synchronized (stale)
                {
                    // Каждое изменение — новая версия, даже если имя функции уже в наборе: иначе
                    // метод, пересчитанный после прошлой правки той же функции, считался свежим
                    // (18.10 09:35 — «см.» не обновлялся).
                    stale.names.addAll(changed);
                    stale.version++;
                }
            }

            static void wholeModule(Resource resource)
            {
                if (resource == null)
                    return;
                StaleTypes stale = BY_RESOURCE.computeIfAbsent(resource, key -> new StaleTypes());
                synchronized (stale)
                {
                    stale.wholeModule = true;
                }
            }

            static void clear(Resource resource)
            {
                if (resource != null)
                    BY_RESOURCE.remove(resource);
            }
        }

        /** Тот же порядок, что у {@code BslResource.linkBatched}: блокировка ресурса, уведомления выключены. */
        private static boolean underLinkLock(Resource resource, Object lock, java.util.function.BooleanSupplier work)
        {
            synchronized (lock)
            {
                boolean deliver = resource.eDeliver();
                resource.eSetDeliver(false);
                try
                {
                    return work.getAsBoolean();
                }
                finally
                {
                    resource.eSetDeliver(deliver);
                }
            }
        }

        /**
         * Видимое задание хода второго прохода. Сам проход идёт в чужом задании (перевязка,
         * синхронизация автодополнения, сборка), и в «Ходе выполнения» видно только его штатное
         * имя — непонятно, что ждём именно пересчёт типов. Задание ничего не считает и блокировок
         * не держит; показывается, только если проход дольше {@link #SHOW_DELAY_MS}. Отмена в нём
         * останавливает оставшиеся пересчёты ссылающихся методов.
         */
        private static final class SecondPassProgress extends Job
        {
            private static final long SHOW_DELAY_MS = 500;

            private final String moduleName;
            private final int total;
            private volatile int done;
            private volatile String current = ""; //$NON-NLS-1$
            private volatile boolean finished;
            private volatile boolean cancelRequested;

            SecondPassProgress(Module module, int total)
            {
                super("Комфорт: пересчёт типов по ссылкам «см.»"); //$NON-NLS-1$
                this.moduleName = moduleTitle(module);
                this.total = total;
                setPriority(Job.SHORT);
                schedule(SHOW_DELAY_MS);
            }

            private static String moduleTitle(Module module)
            {
                Resource resource = module.eResource();
                URI uri = resource == null ? null : resource.getURI();
                if (uri == null || uri.segmentCount() < 2)
                    return ""; //$NON-NLS-1$
                // …/CommonModules/УправлениеДоступомСлужебный/Module.bsl
                return uri.segment(uri.segmentCount() - 2);
            }

            void step(String methodName)
            {
                current = methodName == null ? "" : methodName; //$NON-NLS-1$
            }

            void stepDone()
            {
                done++;
            }

            /** Пользователь нажал «Отмена» в «Ходе выполнения». */
            boolean cancelRequestedByUser()
            {
                return cancelRequested;
            }

            void finish()
            {
                finished = true;
                // Не начатое задание просто снимается — короткий проход не мелькает.
                cancel();
            }

            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                monitor.beginTask(moduleName, total > 0 ? total : IProgressMonitor.UNKNOWN);
                int reported = 0;
                while (!finished)
                {
                    if (monitor.isCanceled())
                    {
                        cancelRequested = true;
                        return Status.CANCEL_STATUS;
                    }
                    if (total > 0)
                    {
                        int now = Math.min(done, total);
                        if (now > reported)
                        {
                            monitor.worked(now - reported);
                            reported = now;
                        }
                        monitor.subTask((Math.min(done + 1, total)) + " из " + total + ": " + current); //$NON-NLS-1$ //$NON-NLS-2$
                    }
                    try
                    {
                        Thread.sleep(100);
                    }
                    catch (InterruptedException e)
                    {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                monitor.done();
                return Status.OK_STATUS;
            }
        }

        /** {@code PartialParseResult} ресурса модуля или {@code null}, если переразбор полный. */
        private static Object partialParseResult(Module module)
        {
            Object parse = module.eResource() == null ? null : Global.invoke(module.eResource(), "getParseResult"); //$NON-NLS-1$
            if (parse == null || !parse.getClass().getName().endsWith(".PartialParseResult")) //$NON-NLS-1$
                return null;
            return Global.invoke(parse, "getReparseMethod") != null ? parse : null; //$NON-NLS-1$
        }

        /**
         * Подставляет переразобранный метод частичного разбора ({@code reparseMethod} — поле
         * {@code final}, сеттера нет; от него штатный расчёт берёт набор пересчитываемых методов).
         *
         * @return возврат прежнего метода
         * @throws IllegalStateException подставить не удалось
         */
        private static Runnable substituteReparseMethod(Object partial, Method method)
        {
            try
            {
                Field field = partial.getClass().getDeclaredField("reparseMethod"); //$NON-NLS-1$
                field.setAccessible(true);
                Object previous = field.get(partial);
                field.set(partial, method);
                return () ->
                {
                    try
                    {
                        field.set(partial, previous);
                    }
                    catch (ReflectiveOperationException ignored)
                    {
                        // Поле только что записывалось тем же способом — сюда не попадаем.
                    }
                };
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                throw new IllegalStateException("reparse method not substituted", e); //$NON-NLS-1$
            }
        }

        /** NORMAL-состояния метода: его переменные и параметры, возврат, итоговые параметры. */
        private static void dropNormalStates(Method method)
        {
            for (Variable variable : EcoreUtil2.getAllContentsOfType(method, Variable.class))
                dropNormal(variable.getTypeStateProvider());
            if (method instanceof com._1c.g5.v8.dt.bsl.model.Function function)
                dropNormal(function.getFinalReturnState());
            method.getFinalInParamState().forEach(ComfortTreeTypeSystem::dropNormal);
            method.getFinalOutParamState().forEach(ComfortTreeTypeSystem::dropNormal);
        }

        private static void dropNormal(VariableTypeStateProviderCollector collector)
        {
            if (collector != null && collector.get(TypeSystemMode.NORMAL) != null)
                collector.removeMode(TypeSystemMode.NORMAL);
        }

        /**
         * Штатный {@code installTypeSystem} с сохранением типов возврата вызываемых функций:
         * EDT 28.0.1 (сборка 2026-07) в частичном расчёте сбрасывает их, не пересчитывая тел
         * (см. {@code BslDocCommentComputedTypes.seedCalleeReturnFromPartialParse}).
         */
        private Set<Method> stockInstall(Module module, CancelIndicator cancelIndicator)
        {
            return stockInstall(module, cancelIndicator, true);
        }

        private Set<Method> stockInstall(Module module, CancelIndicator cancelIndicator, boolean resetStates)
        {
            return stockInstall(module, cancelIndicator, resetStates,
                resetStates ? additionalMethods(module, cancelIndicator) : null);
        }

        private Set<Method> stockInstall(Module module, CancelIndicator cancelIndicator, boolean resetStates,
            AdditionalMethods additional)
        {
            Set<Method> extra = additional == null ? Set.of() : additional.methods();
            Method deferred = CallerDeferral.ROOT.get();
            if (deferred != null && (!(module.eResource() instanceof BslResource resource)
                || resource.getReparseMethod() != deferred))
                deferred = null;
            Set<Block> skippedCallers = deferred == null ? Set.of() : new LinkedHashSet<>(deferred.getCallers());
            if (deferred != null)
            {
                skippedCallers.remove(deferred);
                skippedCallers.remove(module);
                skippedCallers.removeAll(extra);
            }
            AdditionalMethods previousMethods = ADDITIONAL_METHODS.get();
            if (additional == null)
                ADDITIONAL_METHODS.remove();
            else
                ADDITIONAL_METHODS.set(additional);
            java.util.Map<EObject, List<?>> previous = BslDocCommentComputedTypes.captureCalleeReturns(module);
            try
            {
                if (resetStates && additional != null)
                    BslDocCommentComputedTypes.releaseCalleeReturns(null);
                // recomputeDependent уже сбросил NORMAL метода и всех его вызывающих до сохранения возвратов.
                if (resetStates)
                    resetPartialMethodStates(module, cancelIndicator, extra);
                super.installTypeSystem(module, cancelIndicator);
                if (resetStates && !isCanceled(cancelIndicator))
                    for (Method method : extra)
                        TypeSystemUtil.installInitTypeUserMethodParam(method, TypeSystemMode.NORMAL);
                return extra;
            }
            finally
            {
                if (previousMethods == null)
                    ADDITIONAL_METHODS.remove();
                else
                    ADDITIONAL_METHODS.set(previousMethods);
                BslDocCommentComputedTypes.releaseCalleeReturns(previous);
                if (deferred != null)
                {
                    // computeProcessingObjects очищает входящие связи переразобранного метода.
                    // Пропущенные тела их не запишут, а следующий разбор возьмёт этот же список.
                    skippedCallers.removeAll(deferred.getCallers());
                    deferred.getCallers().addAll(skippedCallers);
                }
            }
        }

        /**
         * Частичный NORMAL-проход EDT пересоздаёт итоговые входы, но getOrInitVariableProvider
         * оставляет прежние состояния параметров и тела. После повторного расчёта одного AST
         * чтение параметра поэтому может идти через старый контекст формы (лог 28.10.2026).
         * Сбрасываем NORMAL у переразобранного метода, его вызывающих и дополнительно
         * включённых в расчёт методов.
         */
        private static void resetPartialMethodStates(Module module, CancelIndicator cancelIndicator, Set<Method> extra)
        {
            if (isCanceled(cancelIndicator) || !(module.eResource() instanceof BslResource resource))
                return;
            Method reparsed = resource.getReparseMethod();
            if (reparsed == null)
                return;
            Set<Method> methods = new LinkedHashSet<>();
            methods.add(reparsed);
            for (Object caller : CallerDeferral.callers(reparsed))
                if (caller instanceof Method method)
                    methods.add(method);
            for (Method method : methods)
                dropNormalStates(method);
            for (Method method : extra)
            {
                var discarder = new TypeSystemUtil.TypeStateDiscarder(method);
                discarder.process(TypeSystemMode.NORMAL);
                discarder.process(TypeSystemMode.LIGHT);
                // При смене типа получателя устаревают и привязки к платформенным свойствам и методам.
                int clearedBindings = releaseFeatureEntriesIn(method);
                Global.tempLog("bsl-input-type-refresh", "module=" + resource.getURI()
                    + " method=" + method.getName() + " clearedBindings=" + clearedBindings);
            }
        }

        private void installTypeSystemPass(Module module, CancelIndicator cancelIndicator)
        {
            List<Method> affected = null;
            Method reparsed = module.eResource() instanceof BslResource resource && resource.isOnlyMethodReparse()
                ? resource.getReparseMethod() : null;
            if (reparsed != null)
            {
                // Тот же набор, что у штатного initFinalStateForMethod: вызывающие и сам метод.
                affected = new ArrayList<>();
                for (Object caller : CallerDeferral.callers(reparsed))
                    if (caller instanceof Method method && !affected.contains(method))
                        affected.add(method);
                if (!affected.contains(reparsed))
                    affected.add(reparsed);
            }
            boolean partial = affected != null;
            try (var plans = partial ? null : BslQueryResultTypes.prepareInitialEditorPlans(module, cancelIndicator))
            {
                Set<Method> extra = stockInstall(module, cancelIndicator);
                if (affected != null)
                    for (Method method : extra)
                        if (!affected.contains(method))
                            affected.add(method);
                if (plans != null && !isCanceled(cancelIndicator))
                    plans.completed();
            }
            if (isCanceled(cancelIndicator))
                return;
            ModuleVariableStates.fix(module);
            if (affected == null)
            {
                BslFormTypeContextEnrichment.enrichModule(module);
                enrich(this, module, null);
            }
            else
            {
                enrichExportModuleVariables(module);
                for (Method method : affected)
                {
                    if (isCanceled(cancelIndicator))
                        return;
                    BslFormTypeContextEnrichment.enrichMethod(method);
                    enrich(this, module, method);
                }
                if (!isCanceled(cancelIndicator))
                    BslXtextDocumentHook.includeRecomputedMethodsInValidation(module.eResource(), affected);
            }
        }

        /**
         * Быстрый проход редактора идёт на каждое изменение текста, поэтому здесь обходим
         * только текущий метод, а не весь модуль.
         */
        @Override
        public void lightInstallingTypeSystem(Module module, Method method, Variable variable,
            Statement statement, int offset, BmOperationContext context)
        {
            boolean scopeOwner = beginExportVarsScope();
            boolean queryScopeOwner = BslQueryResultTypes.beginOpenModuleCalculation(module);
            try (InteractiveTypesScope ignored = suspendInteractiveTypes())
            {
                lightInstallingTypeSystemInScope(module, method, variable, statement, offset, context);
            }
            finally
            {
                BslQueryResultTypes.endOpenModuleCalculation(queryScopeOwner);
                endExportVarsScope(scopeOwner);
            }
        }

        private void lightInstallingTypeSystemInScope(Module module, Method method,
            Variable variable, Statement statement, int offset, BmOperationContext context)
        {
            super.lightInstallingTypeSystem(module, method, variable, statement, offset, context);
            ModuleVariableStates.fix(module);
            BslFormTypeContextEnrichment.enrichMethod(method);
            enrich(this, module, method);
            dropStaleLightReturn(method);
        }

        /**
         * Облегчённый проход переразобранной функции начинает её тип возврата со старого
         * ({@code initFinalStateForMethod}: режим LIGHT, {@code method == getReparseMethod()} →
         * {@code PartialParseResult.getOldReturnTypes()}) и добавляет к нему новый. А чтение
         * типа ({@code TypesComputer}) берёт LIGHT раньше NORMAL: после правки тела
         * {@code ОписаниеУзла().} показывал прежнее поле «ячс» вместе с новым «мус» (18.10 09:08).
         * Снимаем LIGHT возврата — читается свежий NORMAL перевязки; приём тот же, что для
         * пустого LIGHT у «см.».
         */
        private static void dropStaleLightReturn(Method method)
        {
            if (method instanceof com._1c.g5.v8.dt.bsl.model.Function function
                && function.getFinalReturnState() != null
                && function.getFinalReturnState().get(TypeSystemMode.LIGHT) != null
                && function.getFinalReturnState().get(TypeSystemMode.NORMAL) != null)
                function.getFinalReturnState().removeMode(TypeSystemMode.LIGHT);
        }
    }
}

