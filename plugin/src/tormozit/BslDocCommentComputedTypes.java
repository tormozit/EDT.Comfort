// BslDocCommentComputedTypes.java
package tormozit;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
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
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ProjectScope;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.parser.IParseResult;
import org.eclipse.xtext.naming.IQualifiedNameConverter;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Display;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.service.OperationCanceledError;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.hooks.weaving.WeavingHook;
import org.osgi.framework.hooks.weaving.WovenClass;

import com._1c.g5.v8.bm.core.BmTransactionCancelledException;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment;
import com._1c.g5.v8.dt.bsl.documentation.comment.TextPart;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslMultiLineCommentDocumentationProvider;
import com._1c.g5.v8.dt.bsl.documentation.comment.BslDocumentationComment.ReturnSection;
import com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection;
import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.Block;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BinaryPreprocessorExpression;
import com._1c.g5.v8.dt.bsl.model.BracketPreprocessorExpression;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.Conditional;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.EmptyStatement;
import com._1c.g5.v8.dt.bsl.model.GotoStatement;
import com._1c.g5.v8.dt.bsl.model.IfStatement;
import com._1c.g5.v8.dt.bsl.model.IfPreprocessor;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.LabeledStatement;
import com._1c.g5.v8.dt.bsl.model.LoopStatement;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.PreprocessorConditional;
import com._1c.g5.v8.dt.bsl.model.PreprocessorExpression;
import com._1c.g5.v8.dt.bsl.model.PreprocessorIfConditional;
import com._1c.g5.v8.dt.bsl.model.PreprocessorItemStatements;
import com._1c.g5.v8.dt.bsl.model.PreprocessorLiteralExpression;
import com._1c.g5.v8.dt.bsl.model.PreprocessorLiteralExpressionType;
import com._1c.g5.v8.dt.bsl.model.PropertyType;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.TryExceptStatement;
import com._1c.g5.v8.dt.bsl.model.UnaryOperation;
import com._1c.g5.v8.dt.bsl.model.UnaryPreprocessorExpression;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.model.impl.InvocationImpl;
import com._1c.g5.v8.dt.bsl.model.impl.StaticFeatureAccessImpl;
import com._1c.g5.v8.dt.bsl.model.resource.owner.IBslOwnerComputerService;
import com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTreeTypeStateWithSubStates;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeState;
import com._1c.g5.v8.dt.bsl.model.typesytem.VariableTypeStateProvider;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.typesystem.InvocationTypesComputerExtensionRegistry;
import com._1c.g5.v8.dt.bsl.typesystem.util.CreatorTreeState;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.mcore.AbstractMethod;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.ContextDefWithRefItem;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.Parameter;
import com._1c.g5.v8.dt.mcore.ParamSet;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;

/**
 * Влитие рассчитанного по коду типа в документирующий комментарий (issue 509).
 * <p>
 * <b>Почему подменяется {@code BslCommentUtils}, а не {@code BslDocumentationComment}.</b>
 * Замеры 13.09.2026: {@code BslDocumentationComment} загружается в первые секунды работы
 * каркаса, до активации нашего бандла, и {@link WeavingHook} его не застаёт — из 12637
 * классов, прошедших через хук, этого класса не было ни разу. Присоединение агента в EDT
 * запрещено ({@code Can not attach to current VM}), поэтому {@code retransform} недоступен.
 * А {@code BslCommentUtils} грузится поздно и подменяется надёжно — на нём и держатся давние
 * доработки комментариев ({@code BslDocCommentDescriptionFix}, {@code BslDocCommentTypeMerge}):
 * они обогащают <b>разобранный комментарий</b>, а не пост-обрабатывают вычисленные типы.
 * <p>
 * <b>Как это решает задачу.</b> Когда EDT разрешает ссылку {@code см. Конструктор}, он парсит
 * документирующий комментарий самого {@code Конструктор} через
 * {@code BslCommentUtils.parseTemplateComment(Method, …)}. Если у целевого метода комментария
 * нет, секция возвращаемого значения пуста — отсюда и пустой список автодополнения после
 * {@code Предок.}, хотя после {@code Конструктор().} он открывается. Здесь в разобранный
 * комментарий дописывается секция возвращаемого значения по типу, рассчитанному системой
 * типов, а свойства структуры кладутся полями ({@code FieldDefinition}) — в тех же терминах,
 * в которых их описал бы человек. Дальше штатный расчёт работает сам, без единой правки
 * в недоступном для подмены классе.
 * <p>
 * <b>Слияние с документирующим комментарием зависит от флажка проекта.</b>
 * {@link #afterParseTemplateComment} первым делом проверяет флажок и при выключенном
 * возвращает разобранный комментарий как есть. Исправление начального состояния
 * неявных переменных от флажка не зависит.
 */
public final class BslDocCommentComputedTypes
{
    /** Флажок проекта: «Дополнять документирующий тип функции». */
    public static final String PREF_EXTENDED_TYPE_COMPUTATION =
        "comfort.bsl.extendedTypeComputation"; //$NON-NLS-1$

    /** Узел проектных параметров EDT со штатным флажком замещения типов. */
    private static final String EDT_BSL_NODE = "com._1c.g5.v8.dt.bsl"; //$NON-NLS-1$
    /** Штатный флажок «Перезаписывать типы документирующим комментарием». */
    private static final String EDT_REPLACE_KEY = "replaceTypesByDocumentationComment"; //$NON-NLS-1$

    private static final String TAG = "BslDocComputedTypes"; //$NON-NLS-1$

    private static final String TARGET_UTILS =
        "com._1c.g5.v8.dt.bsl.documentation.comment.BslCommentUtils"; //$NON-NLS-1$
    private static final String COMMENT_INTERNAL =
        "com/_1c/g5/v8/dt/bsl/documentation/comment/BslDocumentationComment"; //$NON-NLS-1$
    private static final String PARSE_METHOD = "parseTemplateComment"; //$NON-NLS-1$
    private static final String BSL_METHOD_DESC = "com._1c.g5.v8.dt.bsl.model.Method"; //$NON-NLS-1$
    private static final String BSL_FUNCTION = "com._1c.g5.v8.dt.bsl.model.Function"; //$NON-NLS-1$
    private static final String TYPES_COMPUTER =
        "com._1c.g5.v8.dt.bsl.resource.TypesComputer"; //$NON-NLS-1$
    /** Знак «не объединять рассчитанный тип с документирующим». */
    private static final String MARK_BAN_TEXT = "%"; //$NON-NLS-1$
    /** Знак «объединить рассчитанный тип с документирующим». */
    private static final String MARK_FORCE_TEXT = "^"; //$NON-NLS-1$

    private static final int MARK_NONE = 0;
    private static final int MARK_BAN = 1;
    private static final int MARK_FORCE = 2;

    private static final String SELF_INTERNAL = "tormozit/BslDocCommentComputedTypes"; //$NON-NLS-1$
    private static final String AFTER_PARSE_DESC =
        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"; //$NON-NLS-1$

    /** Класс EDT, решающий, замещать ли рассчитанный тип типом бокового комментария. */
    private static final String TARGET_CREATOR =
        "com._1c.g5.v8.dt.bsl.typesystem.util.CreatorTreeState"; //$NON-NLS-1$
    private static final String REPLACE_METHOD = "isReplaceTypesByDocumentationComment"; //$NON-NLS-1$
    private static final String REPLACE_DESC = "(Lorg/eclipse/emf/ecore/EObject;Ljava/util/Collection;)Z"; //$NON-NLS-1$
    private static final String TYPE_SYSTEM_MODE_DESC =
        "Lcom/_1c/g5/v8/dt/bsl/model/typesytem/TypeSystemMode;"; //$NON-NLS-1$
    private static final String AFTER_REPLACE_DESC =
        "(ZLjava/lang/Object;Ljava/util/Collection;" + TYPE_SYSTEM_MODE_DESC + ")Z"; //$NON-NLS-1$ //$NON-NLS-2$
    /** Разбор бокового комментария: {@code parseTemplateComment(List, boolean)}. */
    private static final String SIDE_PARSE_DESC =
        "(Ljava/util/List;Z)L" + COMMENT_INTERNAL + ";"; //$NON-NLS-1$ //$NON-NLS-2$
    private static final String AFTER_SIDE_DESC =
        "(Ljava/lang/Object;Ljava/util/List;)Ljava/lang/Object;"; //$NON-NLS-1$
    private static final String SIDE_COMMENT_HEADER = "//Returns:"; //$NON-NLS-1$
    /** {@code parseTemplateComment(BslContextDefMethod, boolean)} — путь {@code см.} через экспорт. */
    private static final String CTX_METHOD_DESC =
        "com._1c.g5.v8.dt.bsl.model.BslContextDefMethod"; //$NON-NLS-1$
    private static final String CTX_PARSE_DESC =
        "(L" + CTX_METHOD_DESC.replace('.', '/') + ";Z)L" + COMMENT_INTERNAL + ";"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    private static final String AFTER_CTX_DESC =
        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"; //$NON-NLS-1$

    private static final AtomicBoolean installed = new AtomicBoolean();

    /**
     * Флажок проекта по имени проекта. Чтение проектных параметров идёт через службу
     * параметров Eclipse с блокировками, а спрашивать флажок приходится на каждый разбор
     * комментария каждого метода — это заметная доля нагрузки при сборке. Пишет сюда только
     * {@link #setExtendedTypesEnabled}, других источников изменения нет.
     */
    private static final java.util.Map<String, Boolean> extendedTypesCache =
        new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Знак управления слиянием из последнего разобранного бокового комментария этого потока.
     * <p>
     * Боковой комментарий EDT разбирает тем же {@code parseTemplateComment} (перегрузка по
     * списку строк) и сразу следом спрашивает {@code isReplaceTypesByDocumentationComment} —
     * оба вызова идут подряд в одном потоке, поэтому знак доносится сюда. Устаревшее значение
     * ни на что не влияет: без бокового комментария список типов пуст и EDT отвечает «не
     * замещать» ещё до нашей вставки.
     */
    private static final ThreadLocal<Integer> sideCommentMark = new ThreadLocal<>();

    /**
     * Рассчитанные EDT типы возврата функций. Пишет только {@link #rememberModuleReturnTypes} —
     * после штатного полного расчёта модуля; сами мы модули не считаем. Досчёт цели «см.» из
     * разбора ссылки (облегчённый или полный расчёт её модуля) запускал расчёт чужих модулей
     * в чужих потоках — сборка, «Напарник», ForkJoin — и вешал EDT на БСП (18.10.2026).
     * <p>
     * Общий индекс хранит слабые ссылки по ключу {@code имя@URI#метка текста функции}
     * ({@link #versionKey}). Одинаковый текст делит запись между редактором, сборкой и
     * «Напарником», а несохранённая версия текста получает свой ключ. Сам список принадлежит
     * рассчитанному методу и живёт вместе с его AST.
     *
     * <p>Кэш рассчитанных типов с жёстким общим бюджетом. Без него после полного пересчёта большой
     * конфигурации накапливались записи для всех функций всех модулей: по дампу 30.11.2026 —
     * 614 МБ только под этим классом. Ограничение {@link #VERSIONS_PER_FUNCTION} считает версии
     * одной функции, но не ограничивает число функций.
     *
     * <p>Записи открытых модулей не вытесняются: их типы читаются подсказкой и автодополнением на
     * каждом наведении, а пересчёт готового состояния модуля стоит дороже, чем память под запись.
     */
    private static final int CACHE_MAX_ENTRIES = 5_000;

    private static final java.util.Map<String, CachedReturn> typeCacheByKey =
        java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(1024, 0.75f, true));

    /**
     * Идёт {@link #rememberModuleReturnTypes} в этом потоке. Чтение типа функции разбирает её
     * комментарий, и без этого флага хук подмешивал бы в него прошлую запись кэша: тип
     * включал бы собственное слияние, сигнатура менялась бы на каждом расчёте, и модуль со
     * ссылками на себя считался бы дважды при каждой перевязке (лог 18.10: `changed=1` на
     * каждом расчёте `СтрогийКэш`, в т.ч. из автодополнения и подсказки).
     */
    private static final ThreadLocal<Boolean> remembering = new ThreadLocal<>();

    /**
     * {@code buildHash}/{@code editorHash} — 64-битные отпечатки {@link #typeSignature} у сборки и у
     * редактора, {@code 0} — эта сторона текст ещё не считала. Для одного текста они получают
     * разный тип (сборка — без {@code null{}}), и при общем отпечатке каждая перетирала другую:
     * сборка всякий раз видела «изменились 47 функций» и делала полный второй проход (БСП, 18.10
     * 10:02–10:04, 11 с на сборку). Каждая сторона хранит свои типы и сравнивает свой отпечаток.
     */
    private record CachedReturn(java.lang.ref.WeakReference<List<?>> buildTypes,
        java.lang.ref.WeakReference<List<?>> editorTypes,
        long buildHash, long editorHash, URI moduleUri)
    {
        long hash(boolean build)
        {
            return build ? buildHash : editorHash;
        }

        List<?> types(boolean build)
        {
            var reference = build ? buildTypes : editorTypes;
            return reference == null ? null : reference.get();
        }

        static CachedReturn with(CachedReturn previous, List<?> result, boolean build, long hash, URI moduleUri)
        {
            var typesRef = new java.lang.ref.WeakReference<List<?>>(result);
            if (previous == null)
                previous = new CachedReturn(null, null, 0L, 0L, moduleUri);
            return build ? new CachedReturn(typesRef, previous.editorTypes(), hash, previous.editorHash(), moduleUri)
                : new CachedReturn(previous.buildTypes(), typesRef, previous.buildHash(), hash, moduleUri);
        }
    }

    /** 64-битный FNV-1a: строку сигнатуры в кэше не держим, она бывает в килобайты. */
    private static long signatureHash(String signature)
    {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < signature.length(); i++)
        {
            hash ^= signature.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash == 0L ? 1L : hash;
    }

    /**
     * Растёт после пересчёта методов, ссылающихся «см.» на функцию с новой версией текста
     * ({@link #bumpTypesGeneration}). По нему кэши автодополнения видят, что слитые типы сменились.
     */
    private static final java.util.concurrent.atomic.AtomicInteger TYPES_GENERATION =
        new java.util.concurrent.atomic.AtomicInteger();
    static int typesGeneration()
    {
        return TYPES_GENERATION.get();
    }

    static void bumpTypesGeneration()
    {
        TYPES_GENERATION.incrementAndGet();
        FunctionReturnTypes.computedTypesChanged();
    }

    /** Сколько версий текста одной функции держать (редактор, сборка, производные данные…). */
    private static final int VERSIONS_PER_FUNCTION = 4;

    /**
     * {@code имя@URI} → ключи его версий в {@link #typeCacheByKey}, старые первыми. При
     * вытеснении записи по общему бюджету ключ убирается отсюда в {@link #forgetVersion}; для
     * уже вытесненной функции список создаётся заново при следующей записи.
     */
    private static final java.util.Map<String, java.util.Deque<String>> versionsByLabel =
        new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Метка версии учитывает заголовок, тело и документирующий комментарий функции.
     */
    private static String versionKey(String label, EObject method)
    {
        var node = org.eclipse.xtext.nodemodel.util.NodeModelUtils.getNode(method);
        if (node == null)
            return label + "#?"; //$NON-NLS-1$
        // Прилегающие скрытые узлы могут перейти к соседу при частичном переразборе.
        // Документирующий комментарий определяет штатный провайдер EDT.
        String text = node.getText();
        int start = Math.max(0, Math.min(text.length(), node.getOffset() - node.getTotalOffset()));
        int end = Math.max(start, Math.min(text.length(), start + node.getLength()));
        text = text.substring(start, end);
        return label + "#" + text.length() + ":" + Integer.toHexString(text.hashCode()) //$NON-NLS-1$ //$NON-NLS-2$
            + documentationVersion(method);
    }

    private static String documentationVersion(EObject method)
    {
        if (!(method instanceof Method source) || !(source.eResource() instanceof XtextResource resource))
            return ""; //$NON-NLS-1$
        var services = resource.getResourceServiceProvider();
        var provider = services == null ? null : services.get(BslMultiLineCommentDocumentationProvider.class);
        if (provider == null)
            return ""; //$NON-NLS-1$
        var nodes = provider.getDocumentationNodes(source);
        if (nodes.isEmpty())
            return ""; //$NON-NLS-1$
        StringBuilder text = new StringBuilder();
        for (var node : nodes)
            text.append(node.getText()).append('\n');
        return "/" + text.length() + ":" + Integer.toHexString(text.toString().hashCode()); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Последний готовый список в этой модели метода. Обращения под блокировкой общего индекса. */
    private static final class MethodReturnTypes extends AdapterImpl
    {
        private String key;
        private List<?> result;

        @Override
        public boolean isAdapterForType(Object type)
        {
            return type == MethodReturnTypes.class;
        }
    }

    /** Последние рассчитанные типы в одной модели редактора, независимо от версий в общем кэше. */
    private static final class EditorReturnSignatures extends AdapterImpl
    {
        private volatile java.util.Map<String, Long> types = java.util.Map.of();

        @Override
        public boolean isAdapterForType(Object type)
        {
            return type == EditorReturnSignatures.class;
        }

        static EditorReturnSignatures of(Resource resource)
        {
            if (!(resource instanceof BslResource))
                return null;
            var state = (EditorReturnSignatures)EcoreUtil.getAdapter(resource.eAdapters(), EditorReturnSignatures.class);
            if (state == null)
            {
                state = new EditorReturnSignatures();
                resource.eAdapters().add(state);
            }
            return state;
        }
    }

    private static void putVersion(Method method, String label, String key, List<?> result, boolean build,
        long hash, URI moduleUri)
    {
        synchronized (typeCacheByKey)
        {
            MethodReturnTypes owned = (MethodReturnTypes)EcoreUtil.getAdapter(
                method.eAdapters(), MethodReturnTypes.class);
            if (owned == null)
            {
                owned = new MethodReturnTypes();
                method.eAdapters().add(owned);
            }
            owned.key = key;
            owned.result = result;
            typeCacheByKey.put(key, CachedReturn.with(typeCacheByKey.get(key), result, build, hash, moduleUri));
            java.util.Deque<String> versions = versionsByLabel.computeIfAbsent(label,
                ignored -> new java.util.concurrent.ConcurrentLinkedDeque<>());
            versions.remove(key);
            versions.addLast(key);
            while (versions.size() > VERSIONS_PER_FUNCTION)
            {
                String oldest = versions.pollFirst();
                if (oldest != null)
                {
                    typeCacheByKey.remove(oldest);
                    forgetVersion(oldest);
                }
            }
            evictOldEntries();
        }
    }

    /**
     * Вытесняет самые давно не читавшиеся записи сверх общего бюджета. Открытые модули трогать
     * нельзя: их типы нужны подсказке и автодополнению без повторного расчёта. Если все записи
     * сверх бюджета приходятся на открытые модули, кэш временно превысит бюджет — это дешевле,
     * чем пересчитывать тип при каждом наведении.
     */
    private static void evictOldEntries()
    {
        java.util.Iterator<java.util.Map.Entry<String, CachedReturn>> it =
            typeCacheByKey.entrySet().iterator();
        while (typeCacheByKey.size() > CACHE_MAX_ENTRIES && it.hasNext())
        {
            java.util.Map.Entry<String, CachedReturn> entry = it.next();
            CachedReturn cached = entry.getValue();
            if (cached != null && MassiveChecksExemptionHook.isModuleOpen(cached.moduleUri()))
                continue;
            it.remove();
            forgetVersion(entry.getKey());
        }
    }

    /** Убирает вытесненный ключ из списка версий функции. */
    private static void forgetVersion(String key)
    {
        int at = key == null ? -1 : key.indexOf('#');
        if (at < 0)
            return;
        String label = key.substring(0, at);
        java.util.Deque<String> versions = versionsByLabel.get(label);
        if (versions != null)
        {
            versions.remove(key);
            if (versions.isEmpty())
                versionsByLabel.remove(label);
        }
        BslStructureInsertCommentTypes.forget(label);
    }

    /** Рассчитанные типы возврата функции из кэша (для текущего текста) или {@code null}. */
    static List<?> cachedTypesFor(EObject function)
    {
        return function == null ? null : cachedReturnTypes(methodLabel(function), function);
    }

    private record LiveReturn(WeakReference<Function> function, byte[] composition) {}

    private record LiveReturnCompositions(long stamp, WeakReference<IParseResult> parse, Map<URI, LiveReturn> returns) {}

    private static final Map<IXtextDocument, LiveReturnCompositions> LIVE_RETURN_COMPOSITIONS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Снимок только тех экспортов, чьи вызовы пересчитывает открытый зависимый редактор. */
    static void prepareLiveExportedCompositions(Set<URI> exports, org.eclipse.xtext.util.CancelIndicator canceled)
    {
        Map<URI, Set<URI>> modules = new LinkedHashMap<>();
        for (URI source : exports)
            modules.computeIfAbsent(source.trimFragment(), ignored -> new LinkedHashSet<>()).add(source);
        for (var entry : modules.entrySet())
        {
            if (canceled.isCanceled())
                return;
            URI module = entry.getKey();
            var documents = BslQueryResultTypes.openDocuments(module);
            for (var document : documents)
            {
                long version = document.getModificationStamp();
                if (version == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                    continue;
                var previous = LIVE_RETURN_COMPOSITIONS.get(document);
                ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
                {
                    var parse = resource == null ? null : resource.getParseResult();
                    if (canceled.isCanceled() || resource == null || !module.equals(resource.getURI())
                        || parse == null || parse.getRootNode() == null
                        || version != document.getModificationStamp()
                        || !(BslNodeLookup.rootAst(resource) instanceof com._1c.g5.v8.dt.bsl.model.Module root))
                        return null;
                    Map<URI, LiveReturn> requested = new LinkedHashMap<>();
                    if (previous != null && previous.stamp() == version && previous.parse().get() == parse)
                        requested.putAll(previous.returns());
                    Set<URI> missing = new LinkedHashSet<>(entry.getValue());
                    requested.forEach((source, ready) -> {
                        if (ready.composition() != null)
                            missing.remove(source);
                    });
                    if (missing.isEmpty() || !document.get().equals(parse.getRootNode().getText()))
                        return null;
                    for (Method method : root.allMethods())
                    {
                        if (canceled.isCanceled())
                            return null;
                        if (!(method instanceof Function function) || !method.isExport())
                            continue;
                        URI source = EcoreUtil.getURI(method);
                        if (!missing.contains(source))
                            continue;
                        var normal = readyNormalReturnTypes(function);
                        byte[] composition = normal == null || normal.isEmpty() ? null
                            : BslStructureInsertCommentTypes.exportedReturnData(function, normal);
                        if (normal != null && !normal.isEmpty())
                            requested.put(source, new LiveReturn(new WeakReference<>(function), composition));
                    }
                    if (!canceled.isCanceled())
                        LIVE_RETURN_COMPOSITIONS.compute(document, (ignored, current) ->
                        {
                            if (version != document.getModificationStamp() || resource.getParseResult() != parse)
                                return current;
                            if (current != null && current != previous && current.stamp() == version
                                && current.parse().get() == parse)
                                current.returns().forEach((source, ready) -> requested.merge(source, ready,
                                    (prepared, concurrent) -> prepared.composition() != null ? prepared : concurrent));
                            return new LiveReturnCompositions(version, new WeakReference<>(parse), Map.copyOf(requested));
                        });
                    return null;
                });
            }
        }
    }

    private static LiveReturn liveExportedReturn(URI source)
    {
        if (LIVE_RETURN_COMPOSITIONS.isEmpty())
            return null;
        for (var document : BslQueryResultTypes.openDocuments(source.trimFragment()))
        {
            var snapshot = LIVE_RETURN_COMPOSITIONS.get(document);
            if (snapshot == null || snapshot.stamp() != document.getModificationStamp())
                continue;
            var ready = snapshot.returns().get(source);
            Function function = ready == null ? null : ready.function().get();
            var parse = snapshot.parse().get();
            if (parse != null && function != null && function.eResource() instanceof XtextResource resource
                && resource.getParseResult() == parse && snapshot.stamp() == document.getModificationStamp())
                return ready;
        }
        return null;
    }

    /** Источник «см.» и состав возврата берутся из одной готовой версии редактора. */
    static Function liveExportedFunction(EObject target)
    {
        if (LIVE_RETURN_COMPOSITIONS.isEmpty() || isBuildThread() || isCheckThread())
            return null;
        URI source = target instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMethod exported ? exported.getSourceUri()
            : target instanceof Function function && function.eResource() != null ? EcoreUtil.getURI(function) : null;
        if (!ForeignModuleModel.isBslResource(source) || !source.hasFragment())
            return null;
        var ready = liveExportedReturn(source);
        return ready == null ? null : ready.function().get();
    }

    static byte[] cachedExportedReturnData(URI source, String name)
    {
        if (!ForeignModuleModel.isBslResource(source) || !source.hasFragment() || name == null)
            return null;
        var current = liveExportedReturn(source);
        if (current != null && current.composition() != null)
            return current.composition();
        if (!BslLiteralValues.hasCachedExportedReturnComposition(source, name))
            return null;
        String version = BslModuleVersion.readySavedFile(source.trimFragment());
        return version == null ? null : BslLiteralValues.cachedExportedReturnComposition(source, name, version);
    }

    static BslStructureInsertCommentTypes.StructureKeyComposition cachedExportedComposition(
        com._1c.g5.v8.dt.bsl.model.BslContextDefMethod method, Environments environments, EObject context)
    {
        URI source = method.getSourceUri();
        if (source != null && source.isRelative() && context.eResource() != null)
            source = source.resolve(context.eResource().getURI());
        return cachedExportedComposition(source, method.getName(), environments, context, 32, method);
    }

    static BslStructureInsertCommentTypes.StructureKeyComposition cachedExportedComposition(
        URI source, String name, Environments environments, EObject context)
    {
        return cachedExportedComposition(source, name, environments, context, 32, null);
    }

    private static BslStructureInsertCommentTypes.StructureKeyComposition cachedExportedComposition(
        URI source, String name, Environments environments, EObject context, int remaining, BslContextDefMethod indexed)
    {
        if (remaining == 0)
            return null;
        byte[] data = cachedExportedReturnData(source, name);
        if (data == null)
            return null;
        var link = BslStructureInsertCommentTypes.ExportedReturnLink.read(data, environments);
        var composition = link == null
            ? BslStructureInsertCommentTypes.StructureKeyComposition.importComposition(data, context, environments)
            : link.apply(cachedExportedComposition(link.source(), link.name(), environments, context, remaining - 1, null));
        if (composition == null)
            return null;
        var live = editorStructureReturn(source, context);
        if (live != null)
            return live.apply(composition);
        return indexed != null && indexed.isSetCommentLines()
            ? BslStructureInsertCommentTypes.DocumentedStructureReturn.from(BslCommentUtils.parseTemplateComment(indexed, true))
                .apply(composition)
            : composition;
    }

    /** Результаты именно тех источников, изменение которых вызвало текущий пересчёт потребителя. */
    private static final ThreadLocal<java.util.Map<URI, List<?>>> DOC_RETURN_UPDATES = new ThreadLocal<>();

    private static final ThreadLocal<ModuleDocReturnPass> MODULE_DOC_RETURN_PASS = new ThreadLocal<>();

    /** Возвраты для собственных ссылок «см.» в одном полном расчёте модуля. */
    static final class ModuleDocReturnPass implements AutoCloseable
    {
        private record Input(List<?> types, String shape) {}

        private final ModuleDocReturnPass previous = MODULE_DOC_RETURN_PASS.get();
        private final Resource resource;
        private final URI moduleUri;
        private final boolean buildThread;
        private final boolean buildResourceSet;
        private final BslResource shallowBuild;
        private final Map<URI, Input> inputs = new LinkedHashMap<>();
        private final Set<URI> secondPassOnly = new HashSet<>();
        private final ReturnTypeShape inputShape = new ReturnTypeShape();
        private Map<URI, List<?>> snapshot;
        private java.util.function.Function<URI, List<?>> orderedReturns;
        private final Set<URI> unorderedTargets = new HashSet<>();
        private int orderedRequests;
        private int localPrivate;
        private int missingCacheVersion;
        private int missingCacheContext;
        private int editorCacheInputs;
        private int expiredCacheTypes;
        private int emptyCacheTypes;
        private boolean promotedBuild;

        ModuleDocReturnPass(Resource resource)
        {
            this.resource = resource;
            this.moduleUri = resource.getURI();
            this.buildThread = isBuildThread();
            this.buildResourceSet = BslUtil.isBuildOperationResourceSet(resource.getResourceSet());
            // Сборка также перевязывает ресурсы без признака BuildingOperation в их наборе.
            this.shallowBuild = (buildThread || buildResourceSet) && resource instanceof BslResource bsl
                && !bsl.isDeepAnalysing() ? bsl : null;
            MODULE_DOC_RETURN_PASS.set(this);
        }

        private static ModuleDocReturnPass forSource(URI uri)
        {
            ModuleDocReturnPass pass = MODULE_DOC_RETURN_PASS.get();
            return pass != null && uri != null && pass.moduleUri.equals(uri.trimFragment()) ? pass : null;
        }

        static ModuleDocReturnPass active(Resource resource)
        {
            ModuleDocReturnPass pass = MODULE_DOC_RETURN_PASS.get();
            return pass != null && pass.resource == resource ? pass : null;
        }

        void useOrderedReturns(java.util.function.Function<URI, List<?>> returns)
        {
            orderedReturns = returns;
        }

        private List<?> types(URI method, EObject source)
        {
            if (snapshot != null)
            {
                List<?> types = snapshot.get(method);
                if (!inputs.containsKey(method) && secondPassOnly.add(method))
                    Global.tempLog("bsl-full-doc-return-detail", "module=" + moduleUri
                        + " event=new-target method=" + method.fragment() + " available=" + (types != null)
                        + " thread=" + Thread.currentThread().getName());
                return types;
            }
            if (orderedReturns != null)
            {
                orderedRequests++;
                List<?> ready = orderedReturns.apply(method);
                if (ready != null)
                    return ready;
                unorderedTargets.add(method);
            }
            // Сравниваем с типом, который использовал первый проход этой ссылки.
            return inputs.computeIfAbsent(method, uri ->
            {
                EObject local = source != null && source.eResource() == resource ? source
                    : uri.hasFragment() ? resource.getEObject(uri.fragment()) : null;
                if (!(local instanceof Function function))
                    return new Input(null, null);
                boolean nonExported = !function.isExport();
                if (nonExported)
                    localPrivate++;
                // EDT разрешает ссылки при подготовке состояний, до отбора тел методов.
                // В кратком режиме сборки тело неэкспортной цели «см.» в отбор не войдёт.
                if (shallowBuild != null && !promotedBuild && nonExported)
                {
                    shallowBuild.setDeepAnalysis(true);
                    promotedBuild = true;
                    Global.tempLog("bsl-doc-return-build-scope", "module=" + moduleUri + " source=" + uri
                        + " buildThread=" + buildThread + " buildResourceSet=" + buildResourceSet);
                }
                List<?> cached = cachedReturnTypes(methodLabel(function), function, this);
                return cached == null || cached.isEmpty() ? new Input(null, null)
                    : new Input(cached, inputShape.types(cached));
            }).types();
        }

        boolean capture(Module module, org.eclipse.xtext.util.CancelIndicator monitor)
        {
            long started = System.nanoTime();
            Map<URI, List<?>> types = new HashMap<>();
            if (!inputs.isEmpty() && !monitor.isCanceled() && resource instanceof XtextResource xtext)
            {
                var services = xtext.getResourceServiceProvider();
                TypesComputer computer = services == null ? null : services.get(TypesComputer.class);
                if (computer != null)
                {
                    for (Method method : module.allMethods())
                    {
                        if (monitor.isCanceled())
                            break;
                        if (method instanceof Function)
                        {
                            List<?> ready = readyReturnTypes(computer, method);
                            if (ready != null)
                                types.put(EcoreUtil.getURI(method), List.copyOf(ready));
                        }
                    }
                }
            }
            long captured = System.nanoTime();
            long shapeNs = 0;
            long equalityNs = 0;
            long diffLogNs = 0;
            int compared = 0;
            int first = 0;
            int changed = 0;
            if (!monitor.isCanceled())
            {
                snapshot = types;
                var outputShape = new ReturnTypeShape();
                for (var entry : inputs.entrySet())
                {
                    List<?> ready = types.get(entry.getKey());
                    if (ready == null)
                        continue;
                    String before = entry.getValue().shape();
                    if (before == null)
                        first++;
                    else
                    {
                        long shapeStarted = System.nanoTime();
                        String after = outputShape.types(ready);
                        long equalityStarted = System.nanoTime();
                        shapeNs += equalityStarted - shapeStarted;
                        boolean same = before.equals(after);
                        equalityNs += System.nanoTime() - equalityStarted;
                        compared++;
                        if (!same)
                        {
                            changed++;
                            long diffLogStarted = System.nanoTime();
                            Global.tempLog("bsl-full-doc-return-detail", "module=" + moduleUri
                                + " event=shape-changed method=" + entry.getKey().fragment()
                                + " before=" + before + " after=" + after
                                + " thread=" + Thread.currentThread().getName());
                            diffLogNs += System.nanoTime() - diffLogStarted;
                        }
                    }
                }
            }
            boolean repeat = !unorderedTargets.isEmpty() || first != 0 || changed != 0;
            Global.tempLog("bsl-full-doc-return-pass", "module=" + moduleUri
                + " requests=" + inputs.size() + " snapshot=" + (snapshot == null ? 0 : snapshot.size())
                + " orderedRequests=" + orderedRequests + " unorderedTargets=" + unorderedTargets
                + " first=" + first + " changed=" + changed
                + " compared=" + compared + " snapshotUs=" + (captured - started) / 1_000
                + " shapeUs=" + shapeNs / 1_000 + " equalityUs=" + equalityNs / 1_000
                + " diffLogUs=" + diffLogNs / 1_000 + " elapsedUs=" + (System.nanoTime() - started) / 1_000
                + " repeat=" + repeat + " canceled=" + monitor.isCanceled() + " deepBuild=" + promotedBuild
                + " buildThread=" + buildThread + " buildResourceSet=" + buildResourceSet
                + " localPrivate=" + localPrivate + " missingCacheVersion=" + missingCacheVersion
                + " missingCacheContext=" + missingCacheContext + " editorCacheInputs=" + editorCacheInputs
                + " expiredCacheTypes=" + expiredCacheTypes
                + " emptyCacheTypes=" + emptyCacheTypes + " thread=" + Thread.currentThread().getName());
            return repeat;
        }

        @Override
        public void close()
        {
            if (promotedBuild)
                shallowBuild.setDeepAnalysis(false);
            if (previous == null)
                MODULE_DOC_RETURN_PASS.remove();
            else
                MODULE_DOC_RETURN_PASS.set(previous);
        }
    }

    private static List<?> docReturnTypesFor(EObject function)
    {
        if (function == null)
            return null;
        java.util.Map<URI, List<?>> updates = DOC_RETURN_UPDATES.get();
        List<?> changed = updates == null ? null : updates.get(EcoreUtil.getURI(function));
        if (changed != null)
            return changed;
        Function live = liveExportedFunction(function);
        return cachedTypesFor(live == null ? function : live);
    }

    /** EDT только что разрешил «см.»: сохраняем зависимость исходного метода, без второго поиска. */
    public static void rememberDocReturnDependency(Object target, Object documentation)
    {
        try
        {
            Object owner = Global.getField(documentation, "method"); //$NON-NLS-1$
            if (!(owner instanceof Method consumer) || consumer.eIsProxy()
                || !isExtendedTypesEnabled(consumer))
                return;
            if (!(target instanceof com._1c.g5.v8.dt.bsl.model.Function)
                && !(target instanceof com._1c.g5.v8.dt.mcore.Method exported && exported.isRetVal()))
                return;
            URI source = target instanceof com._1c.g5.v8.dt.bsl.model.SourceObjectLinkProvider provider
                ? provider.getSourceUri() : target instanceof Method method
                    ? org.eclipse.emf.ecore.util.EcoreUtil.getURI(method) : null;
            if (source != null)
                DocReturnDependencies.remember(source, consumer, false);
        }
        catch (Throwable ignored)
        {
        }
    }

    static void rememberIndexedDocReturn(URI source, Method consumer)
    {
        if (source != null && consumer != null)
            DocReturnDependencies.remember(source, consumer, false, true);
    }

    static Set<URI> indexedDocReturnConsumers(Resource resource, Set<URI> sources, Set<URI> used)
    {
        return DocReturnDependencies.indexedConsumers(resource, sources, used);
    }

    private record SignatureComment(String method, List<String> lines, List<String> parameters, int[] offsets)
    {
        boolean sameContent(SignatureComment previous)
        {
            return previous != null && lines.equals(previous.lines) && parameters.equals(previous.parameters);
        }

        BslDocumentationComment parse(BslDocumentationComment comment, boolean oldFormat)
        {
            if (oldFormat)
                comment.parseOldFormat(lines, parameters);
            else
                comment.parse(lines, parameters);
            return comment;
        }
    }

    private record EditorSignatures(long stamp, Map<URI, SignatureComment> comments,
        Map<URI, BslStructureInsertCommentTypes.DocumentedStructureReturn> structureReturns,
        Map<URI, String> completeExports, Map<URI, String> removedExports, boolean syntaxComplete,
        URI commonModuleOwner, Map<String, List<DraftExport>> qualifiedExports) {}

    record DraftExport(URI source, String name, Environments environments, boolean function, boolean serverCall,
        boolean deprecated, int minParameters, int maxParameters, List<Boolean> outParameters) {}

    private static final Map<IXtextDocument, EditorSignatures> EDITOR_SIGNATURES =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static void publishEditorSignatures(IXtextDocument document, BslResource resource, Module module)
    {
        if (!(document instanceof IDocumentExtension4 stamped) || !isExtendedTypesEnabled(module))
            return;
        long stamp = stamped.getModificationStamp();
        EditorSignatures previous = EDITOR_SIGNATURES.get(document);
        if (stamp == IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP || previous != null && previous.stamp() == stamp)
            return;
        var rootNode = resource.getParseResult().getRootNode();
        if (rootNode == null || !document.get().equals(rootNode.getText()))
        {
            Global.tempLog("bsl-doc-signature-validation", "skip outdated parse module=" + resource.getURI()
                + " stamp=" + stamp);
            return;
        }
        var provider = resource.getResourceServiceProvider().get(BslMultiLineCommentDocumentationProvider.class);
        if (provider == null)
            return;
        Map<URI, SignatureComment> comments = new LinkedHashMap<>();
        for (Method method : module.allMethods())
        {
            if (!method.isExport())
                continue;
            var nodes = provider.getDocumentationNodes(method);
            comments.put(EcoreUtil.getURI(method), new SignatureComment(method.getName(),
                nodes.stream().map(node -> node.getText().trim()).toList(),
                method.getFormalParams().stream().map(parameter -> java.util.Objects.toString(parameter.getName(), "")).toList(),
                BslCommentUtils.getCommentLineLocalOffsets(nodes, method)));
        }
        if (stamp != stamped.getModificationStamp())
            return;
        var parse = resource.getParseResult();
        boolean syntaxComplete = !BslAstCompleteness.isTruncated(parse)
            && !tormozit.early.BslSyntaxErrors.hasErrors(parse);
        Map<URI, String> completeExports = new LinkedHashMap<>();
        Map<URI, String> removed = new LinkedHashMap<>();
        Map<URI, String> presenceChanged = new LinkedHashMap<>();
        if (previous != null)
        {
            completeExports.putAll(previous.completeExports());
            removed.putAll(previous.removedExports());
        }
        if (syntaxComplete)
        {
            Set<String> names = new HashSet<>();
            comments.values().forEach(comment -> names.add(comment.method().toLowerCase(Locale.ROOT)));
            for (var entry : completeExports.entrySet())
                if (!names.contains(entry.getValue().toLowerCase(Locale.ROOT)))
                {
                    removed.put(entry.getKey(), entry.getValue());
                    presenceChanged.put(entry.getKey(), entry.getValue());
                }
            removed.entrySet().removeIf(entry ->
            {
                if (!names.contains(entry.getValue().toLowerCase(Locale.ROOT)))
                    return false;
                presenceChanged.put(entry.getKey(), entry.getValue());
                return true;
            });
            if (previous != null)
            {
                Set<String> previousNames = new HashSet<>();
                completeExports.values().forEach(name -> previousNames.add(name.toLowerCase(Locale.ROOT)));
                comments.forEach((uri, comment) ->
                {
                    if (!previousNames.contains(comment.method().toLowerCase(Locale.ROOT)))
                        presenceChanged.put(uri, comment.method());
                });
            }
            completeExports.clear();
            comments.forEach((uri, comment) -> completeExports.put(uri, comment.method()));
        }
        URI owner = module.getOwner() instanceof com._1c.g5.v8.dt.metadata.mdclass.CommonModule common
            ? EcoreUtil.getURI(common).trimFragment() : null;
        var qualifiedExports = owner == null || !syntaxComplete || module.getContextDef() == null
            ? Map.<String, List<DraftExport>>of() : captureQualifiedExports(module, comments.keySet());
        if (stamp != stamped.getModificationStamp())
            return;
        EDITOR_SIGNATURES.put(document, new EditorSignatures(stamp, Map.copyOf(comments), new ConcurrentHashMap<>(),
            Map.copyOf(completeExports), Map.copyOf(removed), syntaxComplete, owner, qualifiedExports));
        if (!presenceChanged.isEmpty())
            BslTypesComputerHook.refreshEditorExportPresence(presenceChanged);
        Global.tempLog("bsl-draft-export-validation", "snapshot module=" + resource.getURI() + " stamp=" + stamp
            + " complete=" + syntaxComplete + " changed=" + presenceChanged.keySet() + " removed=" + removed.keySet()
            + " owner=" + owner + " qualifiedExports=" + qualifiedExports.size());
        Set<URI> changed = new LinkedHashSet<>();
        if (previous != null)
        {
            previous.comments().keySet().stream().filter(uri -> !comments.containsKey(uri)).forEach(changed::add);
            comments.forEach((uri, comment) -> {
                if (!comment.sameContent(previous.comments().get(uri)))
                    changed.add(uri);
            });
        }
        else if (BslXtextDocumentHook.hasUnvalidatedEditorEdit(resource))
            changed.addAll(comments.keySet());
        Global.tempLog("bsl-doc-signature-validation", "publish module=" + resource.getURI()
            + " stamp=" + stamp + " exports=" + comments.size() + " changed=" + changed);
        if (!changed.isEmpty())
        {
            for (URI uri : changed)
            {
                SignatureComment signature = comments.get(uri);
                if (signature == null && previous != null)
                    signature = previous.comments().get(uri);
                if (signature != null)
                    BslXtextDocumentHook.rememberEditedDocumentation(resource, signature.method());
            }
            DocReturnDependencies.signaturesChanged(resource, changed);
        }
    }

    private static Map<String, List<DraftExport>> captureQualifiedExports(Module module, Set<URI> exportedSources)
    {
        Map<String, List<DraftExport>> methods = new LinkedHashMap<>();
        for (var candidate : module.getContextDef().getMethods())
        {
            if (!(candidate instanceof BslContextDefMethod method) || method.getSourceUri() == null
                || method.getName() == null || method.environments() == null || method.getParamSet().isEmpty())
                continue;
            URI source = method.getSourceUri().resolve(module.eResource().getURI());
            if (!exportedSources.contains(source))
                continue;
            var parameters = method.getParamSet().get(0);
            var export = new DraftExport(source, method.getName(), new Environments(method.environments().toArray()),
                method.isRetVal(), method.isServerCall(), method.isDeprecated(), parameters.getMinParams(),
                parameters.getMaxParams(), parameters.getParams().stream().map(parameter -> parameter.isOut()).toList());
            methods.computeIfAbsent(method.getName().toLowerCase(Locale.ROOT), key -> new ArrayList<>()).add(export);
        }
        methods.replaceAll((name, overloads) -> List.copyOf(overloads));
        return Map.copyOf(methods);
    }

    static List<DraftExport> qualifiedEditorExports(DynamicFeatureAccess access)
    {
        if (!(access.getSource() instanceof StaticFeatureAccess receiver) || access.getName() == null
            || receiver.getFeatureEntries().size() != 1
            || !(receiver.getFeatureEntries().get(0).getFeature() instanceof com._1c.g5.v8.dt.mcore.DerivedProperty property)
            || property.eIsProxy())
            return List.of();
        URI feature = EcoreUtil.getURI(property);
        URI owner = feature.trimFragment();
        if (!"bm".equals(owner.scheme()) || owner.segmentCount() != 1 || !owner.segment(0).startsWith("CommonModule."))
            return List.of();
        for (var document : BslQueryResultTypes.openDocuments())
        {
            var snapshot = EDITOR_SIGNATURES.get(document);
            if (snapshot == null || !owner.equals(snapshot.commonModuleOwner()))
                continue;
            boolean current = snapshot.syntaxComplete() && snapshot.stamp() == document.getModificationStamp();
            List<DraftExport> matches = current
                ? snapshot.qualifiedExports().getOrDefault(access.getName().toLowerCase(Locale.ROOT), List.of()) : List.of();
            Global.tempLog("bsl-draft-export-validation", "qualified caller=" + access.eResource().getURI()
                + " owner=" + owner + " method=" + access.getName() + " current=" + current + " matches=" + matches.size());
            return matches;
        }
        return List.of();
    }

    static boolean removedFromEditorExports(URI source, Resource consumer)
    {
        if (source == null || !source.hasFragment() || consumer.getURI() == null)
            return false;
        URI target = source.isRelative() ? source.resolve(consumer.getURI()) : source;
        if (!ForeignModuleModel.isBslResource(target) || target.trimFragment().equals(consumer.getURI()))
            return false;
        for (var document : BslQueryResultTypes.openDocuments(target.trimFragment()))
        {
            var snapshot = EDITOR_SIGNATURES.get(document);
            if (snapshot != null && snapshot.syntaxComplete() && snapshot.stamp() == document.getModificationStamp()
                && !snapshot.removedExports().isEmpty())
            {
                boolean removed = snapshot.removedExports().containsKey(target);
                Global.tempLog("bsl-draft-export-validation", "lookup caller=" + consumer.getURI() + " target=" + target
                    + " sourceStamp=" + snapshot.stamp() + " removed=" + removed);
                return removed;
            }
        }
        return false;
    }

    private static BslStructureInsertCommentTypes.DocumentedStructureReturn editorStructureReturn(URI source, EObject context)
    {
        if (!(context.eResource() instanceof BslResource resource) || resource.getResourceSet() == null
            || BslUtil.isBuildOperationResourceSet(resource.getResourceSet())
            || resource.getTimeStamp() != 0 && resource.getTimeStamp() != -1)
            return null;
        Method consumer = org.eclipse.xtext.EcoreUtil2.getContainerOfType(context, Method.class);
        if (consumer != null)
            rememberSignatureLink(source, consumer);
        for (var document : BslQueryResultTypes.openDocuments(source.trimFragment()))
        {
            EditorSignatures snapshot = EDITOR_SIGNATURES.get(document);
            if (snapshot == null || snapshot.stamp() != document.getModificationStamp())
                continue;
            SignatureComment signature = snapshot.comments().get(source);
            if (signature != null)
                return snapshot.structureReturns().computeIfAbsent(source,
                    uri -> BslStructureInsertCommentTypes.DocumentedStructureReturn.from(
                        signature.parse(new BslDocumentationComment(), true)));
        }
        return null;
    }

    private static SignatureComment liveSignature(URI source, Method consumer)
    {
        Resource resource = consumer == null ? null : consumer.eResource();
        if (resource == null || source == null || !source.hasFragment() || !isExtendedTypesEnabled(consumer)
            || isBuildThread() || isCheckThread())
            return null;
        URI origin = resource.getURI();
        if (origin == null || origin.isRelative())
            return null;
        source = source.resolve(origin);
        if (source.trimFragment().equals(origin))
            return null;
        DocReturnDependencies.remember(source, consumer, true);
        for (var document : BslQueryResultTypes.openDocuments(source.trimFragment()))
        {
            var snapshot = EDITOR_SIGNATURES.get(document);
            if (snapshot != null && snapshot.stamp() == document.getModificationStamp())
            {
                SignatureComment comment = snapshot.comments().get(source);
                if (comment != null)
                    return comment;
            }
        }
        return null;
    }

    /** EDT уже разрешила ссылку и разобрала источник. Для открытого модуля берём текст редактора. */
    public static BslDocumentationComment liveBaseDocumentation(BslDocumentationComment base,
        BslDocumentationComment consumer, boolean oldFormat)
    {
        Method source = base == null ? null : base.getMethod();
        if (source == null || source.eIsProxy() || source.eResource() == null)
            return base;
        var live = liveSignature(EcoreUtil.getURI(source), consumer.getMethod());
        return live == null ? base : live.parse(
            new BslDocumentationComment(base.getModule(), source, live.offsets()), oldFormat);
    }

    static BslDocumentationComment liveIndexedSignature(BslContextDefMethod source, Method consumer, boolean oldFormat)
    {
        var live = liveSignature(source.getSourceUri(), consumer);
        return live == null ? null : live.parse(new BslDocumentationComment(source), oldFormat);
    }

    static void rememberSignatureLink(URI source, Method consumer)
    {
        if (source != null && source.hasFragment() && !source.trimFragment().equals(consumer.eResource().getURI())
            && isExtendedTypesEnabled(consumer))
            DocReturnDependencies.remember(source, consumer, true);
    }

    /** Зависимости типов по комментариям, которых нет в штатном графе вызовов EDT. */
    private static final class DocReturnDependencies
    {
        private static final String LOG = "bsl-doc-return-validation"; //$NON-NLS-1$
        private static final long RETRY_DELAY_MS = 500;
        private static final java.util.Map<URI, List<ConsumerReference>> CONSUMERS =
            new java.util.HashMap<>();
        private static final java.lang.ref.ReferenceQueue<Resource> COLLECTED = new java.lang.ref.ReferenceQueue<>();
        private static final Map<URI, PendingModule> PENDING = new HashMap<>();

        /** Очередь изменяется под монитором реестра, результаты накапливает одно задание модуля. */
        private static final class PendingModule
        {
            final Map<URI, Map<URI, SourceUpdate>> consumers = new LinkedHashMap<>();
            final Set<URI> refreshedConsumers = new LinkedHashSet<>();
            final Set<URI> affectedBefore = new LinkedHashSet<>();
            final Set<URI> requiredConsumers = new LinkedHashSet<>();
            int refreshed;
            boolean validate;
            boolean missingBefore;
        }

        private record SourceUpdate(List<?> returnTypes, boolean signatureChanged, boolean bodyReference)
        {
            SourceUpdate merge(SourceUpdate next)
            {
                return new SourceUpdate(next.returnTypes != null ? next.returnTypes : returnTypes,
                    signatureChanged || next.signatureChanged, bodyReference || next.bodyReference);
            }
        }

        private record ConsumerUpdate(URI consumer, Map<URI, SourceUpdate> sources) {}

        private static final class ConsumerReference extends java.lang.ref.WeakReference<Resource>
        {
            final URI source;
            final URI consumer;
            final boolean signature;
            final boolean bodyReference;

            ConsumerReference(URI source, Method consumer, boolean signature, boolean bodyReference)
            {
                // Метод EDT заменяет при частичном переразборе; ресурс документа живёт дальше.
                super(consumer.eResource(), COLLECTED);
                this.source = source;
                this.consumer = org.eclipse.emf.ecore.util.EcoreUtil.getURI(consumer);
                this.signature = signature;
                this.bodyReference = bodyReference;
            }
        }

        /** Вызывается под монитором реестра; удаляет и пустые списки, и ключи URI. */
        private static void removeCollected()
        {
            ConsumerReference reference;
            while ((reference = (ConsumerReference)COLLECTED.poll()) != null)
            {
                List<ConsumerReference> references = CONSUMERS.get(reference.source);
                if (references != null)
                {
                    references.remove(reference);
                    if (references.isEmpty())
                        CONSUMERS.remove(reference.source);
                }
            }
        }

        static void remember(URI source, Method consumer, boolean signature)
        {
            remember(source, consumer, signature, false);
        }

        static synchronized void remember(URI source, Method consumer, boolean signature, boolean bodyReference)
        {
            removeCollected();
            if (consumer.eResource() == null)
                return;
            URI consumerUri = org.eclipse.emf.ecore.util.EcoreUtil.getURI(consumer);
            List<ConsumerReference> references =
                CONSUMERS.computeIfAbsent(source, key -> new ArrayList<>());
            for (var reference : references)
                if (reference.get() == consumer.eResource() && reference.consumer.equals(consumerUri)
                    && reference.signature == signature && reference.bodyReference == bodyReference)
                    return;
            references.add(new ConsumerReference(source, consumer, signature, bodyReference));
            if (signature)
                Global.tempLog("bsl-doc-signature-validation", "link source=" + source + " consumer=" + consumerUri);
        }

        static synchronized Set<URI> indexedConsumers(Resource resource, Set<URI> sources, Set<URI> used)
        {
            removeCollected();
            Set<URI> consumers = new LinkedHashSet<>();
            for (URI source : sources)
            {
                if (source.trimFragment().equals(resource.getURI()))
                    continue;
                var references = CONSUMERS.get(source);
                if (references == null)
                    continue;
                for (var reference : references)
                    if (reference.get() == resource)
                    {
                        consumers.add(reference.consumer);
                        if (used != null)
                            used.add(source);
                    }
            }
            Global.tempLog("bsl-doc-return-index-refresh", "module=" + resource.getURI() + " sources=" + sources
                + " consumers=" + consumers);
            return consumers;
        }

        static void changed(Resource sourceResource, java.util.Map<URI, List<?>> sources)
        {
            Map<URI, SourceUpdate> updates = new LinkedHashMap<>();
            sources.forEach((source, types) -> updates.put(source, new SourceUpdate(types, false, false)));
            enqueue(sourceResource, updates);
        }

        static void signaturesChanged(Resource sourceResource, Set<URI> sources)
        {
            Map<URI, SourceUpdate> updates = new LinkedHashMap<>();
            sources.forEach(source -> updates.put(source, new SourceUpdate(null, true, false)));
            enqueue(sourceResource, updates);
        }

        private static void enqueue(Resource sourceResource, Map<URI, SourceUpdate> sources)
        {
            URI sourceModule = sourceResource == null ? null : sourceResource.getURI();
            boolean pendingEdit = BslXtextDocumentHook.hasUnvalidatedEditorEdit(sourceResource);
            Map<URI, List<?>> incoming = DOC_RETURN_UPDATES.get();
            // Локальный каскад может продолжиться после публикации проверки, сбросившей признак правки.
            boolean localCascade = sourceModule != null && incoming != null
                && incoming.keySet().stream().anyMatch(source -> sourceModule.equals(source.trimFragment()));
            boolean localUpdate = !isBuildThread() && (pendingEdit || localCascade);
            Map<URI, PendingModule> addedModules = new LinkedHashMap<>();
            synchronized (DocReturnDependencies.class)
            {
                removeCollected();
                Deque<URI> pendingSources = new java.util.ArrayDeque<>(sources.keySet());
                Set<URI> visited = new LinkedHashSet<>();
                while (!pendingSources.isEmpty())
                {
                    URI source = pendingSources.removeFirst();
                    if (!visited.add(source))
                        continue;
                    SourceUpdate update = sources.getOrDefault(source, new SourceUpdate(null, true, false));
                    List<ConsumerReference> references = CONSUMERS.get(source);
                    if (references == null)
                        continue;
                    for (var reference : references)
                    {
                        Resource resource = reference.get();
                        if (resource == null || source.equals(reference.consumer)
                            || reference.signature != update.signatureChanged())
                            continue;
                        if (source.trimFragment().equals(resource.getURI()) && (!localUpdate || resource != sourceResource))
                            continue;
                        URI moduleUri = reference.consumer.trimFragment();
                        PendingModule pending = PENDING.computeIfAbsent(moduleUri, uri -> {
                            PendingModule created = new PendingModule();
                            addedModules.put(uri, created);
                            return created;
                        });
                        var forConsumer = reference.bodyReference
                            ? new SourceUpdate(update.returnTypes(), update.signatureChanged(), true) : update;
                        pending.consumers.computeIfAbsent(reference.consumer, key -> new HashMap<>())
                            .merge(source, forConsumer, SourceUpdate::merge);
                        if (update.signatureChanged())
                        {
                            pendingSources.addLast(reference.consumer);
                            Global.tempLog("bsl-doc-signature-validation", "queue source=" + source
                                + " consumer=" + reference.consumer);
                        }
                    }
                }
            }
            addedModules.forEach((module, pending) -> scheduleRefresh(module, pending, 0));
        }

        private static synchronized ConsumerUpdate nextUpdate(PendingModule pending)
        {
            var next = pending.consumers.entrySet().iterator();
            if (!next.hasNext())
                return null;
            var entry = next.next();
            ConsumerUpdate update = new ConsumerUpdate(entry.getKey(), entry.getValue());
            next.remove();
            return update;
        }

        private static synchronized void requeue(PendingModule pending, ConsumerUpdate update)
        {
            var sources = pending.consumers.computeIfAbsent(update.consumer(), key -> new HashMap<>());
            update.sources().forEach((source, previous) ->
                sources.merge(source, previous, (latest, earlier) -> earlier.merge(latest)));
        }

        private static void scheduleRefresh(URI moduleUri, PendingModule pending, long delayMs)
        {
            Display display = Display.getDefault();
            var file = ForeignModuleModel.fileOf(moduleUri);
            if (display == null || display.isDisposed() || file == null)
            {
                discard(moduleUri, pending);
                return;
            }
            display.asyncExec(() ->
            {
                var document = ForeignModuleModel.openDocument(file);
                if (document == null)
                {
                    discard(moduleUri, pending);
                    return;
                }
                if (!ContentAssistSessionReloader.hasPeekRead(document))
                {
                    Global.tempLog(LOG, "skip module=" + moduleUri + " reason=peek-unavailable"); //$NON-NLS-1$ //$NON-NLS-2$
                    discard(moduleUri, pending);
                    return;
                }
                Job job = new Job(
                    "Комфорт: обновление типа по ссылке") //$NON-NLS-1$
                {
                    @Override
                    protected IStatus run(IProgressMonitor monitor)
                    {
                        while (!monitor.isCanceled())
                        {
                            ConsumerUpdate update = nextUpdate(pending);
                            if (update == null)
                                break;
                            if (!refresh(document, moduleUri, pending, update, monitor))
                            {
                                requeue(pending, update);
                                scheduleRefresh(moduleUri, pending, RETRY_DELAY_MS);
                                return Status.CANCEL_STATUS;
                            }
                        }
                        if (monitor.isCanceled())
                        {
                            scheduleRefresh(moduleUri, pending, RETRY_DELAY_MS);
                            return Status.CANCEL_STATUS;
                        }
                        if (display.isDisposed())
                        {
                            discard(moduleUri, pending);
                            return Status.CANCEL_STATUS;
                        }
                        BslXtextDocumentHook.TypeRefreshSelection selected = null;
                        if (pending.validate && !pending.missingBefore)
                        {
                            try
                            {
                                selected = BslXtextDocumentHook.selectDocumentationRefresh(document,
                                    pending.refreshedConsumers, pending.affectedBefore, pending.requiredConsumers, monitor);
                            }
                            catch (OperationCanceledException | OperationCanceledError | BmTransactionCancelledException canceled)
                            {
                                scheduleRefresh(moduleUri, pending, RETRY_DELAY_MS);
                                return Status.CANCEL_STATUS;
                            }
                            catch (RuntimeException | LinkageError failure)
                            {
                                Global.tempLogException(LOG, "select methods module=" + moduleUri, failure);
                            }
                        }
                        else if (pending.validate)
                            Global.tempLog(LOG, "select methods module=" + moduleUri + " reason=missing-before-scope");
                        if (monitor.isCanceled())
                        {
                            scheduleRefresh(moduleUri, pending, RETRY_DELAY_MS);
                            return Status.CANCEL_STATUS;
                        }
                        var selection = selected;
                        display.asyncExec(() -> complete(moduleUri, pending, document, selection));
                        return Status.OK_STATUS;
                    }
                };
                job.setSystem(true);
                BackgroundJobsStatusLineHook.showSlowTypeJob(job, moduleUri);
                // Правило синхронизации открытого документа берётся внутри защищённого чтения.
                job.schedule(delayMs);
            });
        }

        private static boolean refresh(IXtextDocument document, URI moduleUri, PendingModule pending,
            ConsumerUpdate update, IProgressMonitor monitor)
        {
            Map<URI, List<?>> previous = DOC_RETURN_UPDATES.get();
            Map<URI, List<?>> returns = new HashMap<>();
            update.sources().forEach((source, value) -> {
                if (value.returnTypes() != null)
                    returns.put(source, value.returnTypes());
            });
            boolean signatureChanged = update.sources().values().stream().anyMatch(SourceUpdate::signatureChanged);
            DOC_RETURN_UPDATES.set(returns);
            try
            {
                Set<URI> before = new LinkedHashSet<>();
                long[] callbackTimes = new long[2];
                long readStarted = System.nanoTime();
                Boolean refreshed;
                try
                {
                    refreshed = ContentAssistSessionReloader.readOnlyPeekAstLowPriority(document, monitor, resource ->
                    {
                        callbackTimes[0] = System.nanoTime();
                        try
                        {
                            if (monitor.isCanceled() || !ContentAssistSessionReloader.isAssistModelReadyUpTo(
                                document, resource, Integer.MAX_VALUE))
                                return null;
                            return BslStructureInsertCommentTypes.refreshDocReturnConsumer(
                                resource, update.consumer(), before, monitor::isCanceled);
                        }
                        finally
                        {
                            callbackTimes[1] = System.nanoTime();
                        }
                    });
                }
                finally
                {
                    long readFinished = System.nanoTime();
                    Global.tempLog("assist-doc-return-refresh-timing", "doc=" + System.identityHashCode(document)
                        + " module=" + moduleUri + " consumer=" + update.consumer() + " sources=" + update.sources().size()
                        + " thread=" + Thread.currentThread().getName() + " startNs=" + readStarted
                        + " callbackStartNs=" + callbackTimes[0] + " callbackEndNs=" + callbackTimes[1]
                        + " atNs=" + readFinished + " elapsedNs=" + (readFinished - readStarted)
                        + " canceled=" + monitor.isCanceled());
                }
                if (refreshed == null || !refreshed && monitor.isCanceled())
                {
                    Global.tempLog(LOG, "retry module=" + moduleUri + " consumer=" + update.consumer() //$NON-NLS-1$ //$NON-NLS-2$
                        + " canceled=" + monitor.isCanceled()); //$NON-NLS-1$
                    return false;
                }
                if (signatureChanged)
                    Global.tempLog("bsl-doc-signature-validation", "refresh consumer=" + update.consumer()
                        + " sources=" + update.sources().keySet() + " refreshed=" + refreshed);
                if (refreshed)
                {
                    pending.refreshed++;
                    pending.refreshedConsumers.add(update.consumer());
                    pending.affectedBefore.addAll(before);
                    pending.missingBefore |= before.isEmpty();
                    if (signatureChanged || update.sources().values().stream().anyMatch(SourceUpdate::bodyReference))
                        pending.requiredConsumers.add(update.consumer());
                    pending.validate |= signatureChanged || update.sources().keySet().stream()
                        .anyMatch(source -> source.trimFragment().equals(moduleUri));
                }
                return true;
            }
            catch (OperationCanceledException | OperationCanceledError | BmTransactionCancelledException canceled)
            {
                Global.tempLog(LOG, "retry canceled module=" + moduleUri + " consumer=" + update.consumer()); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
            catch (Throwable failure)
            {
                Global.tempLogException(LOG, "refresh failed consumer=" + update.consumer()
                    + " sources=" + update.sources().keySet(), failure);
                return !monitor.isCanceled();
            }
            finally
            {
                if (previous == null)
                    DOC_RETURN_UPDATES.remove();
                else
                    DOC_RETURN_UPDATES.set(previous);
            }
        }

        private static void complete(URI moduleUri, PendingModule pending, IXtextDocument document,
            BslXtextDocumentHook.TypeRefreshSelection selection)
        {
            boolean drained;
            synchronized (DocReturnDependencies.class)
            {
                drained = pending.consumers.isEmpty();
                if (drained)
                    PENDING.remove(moduleUri, pending);
            }
            if (!drained)
            {
                scheduleRefresh(moduleUri, pending, 0);
                return;
            }
            if (pending.validate && BslXtextDocumentHook.prepareTypeRefreshValidation(document, pending.refreshedConsumers, selection))
            {
                Global.tempLog(LOG, "restart module=" + moduleUri + " consumers=" + pending.refreshedConsumers);
                ContentAssistSessionReloader.restartEditorValidation(document);
            }
            var viewer = ContentAssistSessionReloader.getActiveViewer();
            if (pending.refreshed > 0 && viewer != null && viewer.getDocument() == document)
                ContentAssistSessionReloader.refreshPopupIfOpen();
        }

        private static synchronized void discard(URI moduleUri, PendingModule pending)
        {
            PENDING.remove(moduleUri, pending);
        }
    }

    /** Типы из кэша для текущего текста функции; иначе {@code null}. */
    private static List<?> cachedReturnTypes(String cacheKey, EObject method)
    {
        return cachedReturnTypes(cacheKey, method, null);
    }

    private static List<?> cachedReturnTypes(String cacheKey, EObject method, ModuleDocReturnPass pass)
    {
        String key = versionKey(cacheKey, method);
        boolean build = isBuildThread() || isCheckThread();
        List<?> types;
        boolean local;
        synchronized (typeCacheByKey)
        {
            MethodReturnTypes owned = (MethodReturnTypes)EcoreUtil.getAdapter(
                method.eAdapters(), MethodReturnTypes.class);
            local = owned != null && key.equals(owned.key);
            CachedReturn cached = local ? null : typeCacheByKey.get(key);
            types = local ? owned.result : cached == null ? null : cached.types(build);
            if (pass != null)
            {
                if (types == null && build && (pass.buildThread || pass.buildResourceSet)
                    && cached != null && cached.hash(true) == 0L)
                {
                    // При первом расчёте сборки тип той же версии из редактора может послужить входом
                    // для «см.». В кэш сборки попадёт её собственный результат, а capture сравнит его с входом.
                    List<?> editor = cached.types(false);
                    if (editor != null && !editor.isEmpty())
                    {
                        types = editor;
                        pass.editorCacheInputs++;
                    }
                }
                if (types != null && types.isEmpty())
                    pass.emptyCacheTypes++;
                else if (types == null && !local)
                {
                    if (cached == null)
                        pass.missingCacheVersion++;
                    else if (cached.hash(build) == 0L)
                        pass.missingCacheContext++;
                    else
                        pass.expiredCacheTypes++;
                }
            }
        }
        return types;
    }

    /**
     * Живые типы возврата метода из кэша (после {@code afterLight}/{@code afterParse}).
     * Нужны для {@code Перем … Экспорт; // см. …}: штатный {@code computeCommentTypes}
     * гоняет типы через документирующий комментарий и теряет свойства структуры.
     */
    public static List<TypeItem> peekCachedReturnTypes(String methodName)
    {
        if (methodName == null || methodName.isEmpty())
            return List.of();
        String needle = methodName + "@"; //$NON-NLS-1$
        boolean build = isBuildThread() || isCheckThread();
        synchronized (typeCacheByKey)
        {
            for (java.util.Map.Entry<String, CachedReturn> entry : typeCacheByKey.entrySet())
            {
                String key = entry.getKey();
                if (!key.regionMatches(true, 0, needle, 0, needle.length()))
                    continue;
                CachedReturn entryTypes = entry.getValue();
                List<?> cached = entryTypes.types(build);
                if (cached == null)
                    cached = entryTypes.types(!build);
                if (cached == null || cached.isEmpty())
                    continue;
                List<TypeItem> types = new ArrayList<>();
                for (Object item : cached)
                {
                    if (item instanceof TypeItem typeItem)
                        types.add(typeItem);
                }
                if (!types.isEmpty())
                    return types;
            }
        }
        return List.of();
    }

    /** Сколько свойств в {@code ContextDef} у типов (для сравнения «живых» и из комментария). */
    public static int contextPropertyCount(Collection<?> types)
    {
        if (types == null || types.isEmpty())
            return 0;
        int count = 0;
        for (Object item : types)
        {
            if (!(item instanceof com._1c.g5.v8.dt.mcore.Type type) || type.eIsProxy())
                continue;
            ContextDef contextDef = type.getContextDef();
            if (contextDef == null || contextDef.eIsProxy())
                continue;
            if (contextDef.getProperties() != null)
                count += contextDef.getProperties().size();
        }
        return count;
    }

    private BslDocCommentComputedTypes() {}

    /** Регистрация {@link WeavingHook}; зовётся первой строкой {@code Activator.start}. */
    public static void installWeavingHook()
    {
        if (!installed.compareAndSet(false, true))
            return;
        System.getProperties().put("tormozit.preprocessor.typeHintEnvironments", //$NON-NLS-1$
            (java.util.function.BiFunction<Object, Object, Object>) (expression, environments) ->
                typeHintEnvironments((EObject)expression, (Environments)environments));
        System.getProperties().put("tormozit.bslTypeContributions.publish", //$NON-NLS-1$
            (java.util.function.Consumer<Object[]>) BslDocCommentComputedTypes::storeExpressionTypeContributions);
        Bundle bundle = FrameworkUtil.getBundle(BslDocCommentComputedTypes.class);
        BundleContext context = bundle != null ? bundle.getBundleContext() : null;
        if (context != null)
            context.registerService(WeavingHook.class, new ParseWeavingHook(), null);
    }

    @SuppressWarnings("unchecked")
    private static void storeExpressionTypeContributions(Object[] args)
    {
        Expression stockKey = (Expression) args[0];
        VariableTreeTypeState state = (VariableTreeTypeState) args[2];
        if (!(args[1] instanceof java.util.function.Supplier<?> supplier)
            || !(supplier.get() instanceof java.util.Map<?, ?> rawContributions))
        {
            state.addExpressionRelatedTypes(stockKey, (java.util.Collection<TypeItem>) args[1]);
            return;
        }
        var contributions = (java.util.Map<Expression, java.util.Collection<TypeItem>>) rawContributions;
        contributions.forEach(state::addExpressionRelatedTypes);
        var inputs = state.getExpressions().iterator();
        inputs.next();
        if (inputs.hasNext())
        {
            // Снятие старого вклада EDT удаляет общие типы из итогового множества.
            // Возвращаем их из остальных вкладов, которые по-прежнему действуют.
            restoreSharedTypes(state, "typesByDependedState"); //$NON-NLS-1$
            restoreSharedTypes(state, "typesByVariableState"); //$NON-NLS-1$
        }
    }

    @SuppressWarnings("unchecked")
    private static void restoreSharedTypes(VariableTreeTypeState state, String field)
    {
        if (Global.getField(state, field) instanceof java.util.Map<?, ?> recorded)
            for (Object contribution : recorded.values())
                state.addTypes((java.util.Collection<TypeItem>) contribution);
    }

    // === Настройка проекта ===

    /** Флажок «Дополнять документирующий тип функции» для проекта. */
    public static boolean isExtendedTypesEnabled(IProject project)
    {
        if (project == null || !project.isAccessible())
            return false;
        Boolean cached = extendedTypesCache.get(project.getName());
        if (cached != null)
            return cached.booleanValue();
        boolean value = readMergeEnabled(project);
        extendedTypesCache.put(project.getName(), Boolean.valueOf(value));
        return value;
    }

    /**
     * Тот же флажок, но по объекту модели (метод, модуль) — проект берётся из URI ресурса.
     * Нужен потребителям, у которых на руках только разобранный комментарий.
     */
    public static boolean isExtendedTypesEnabled(EObject object)
    {
        return object != null && isExtendedTypesEnabled(resolveProject(object));
    }

    private static boolean readMergeEnabled(IProject project)
    {
        try
        {
            return ComfortSettings.projectPreferences(project)
                .getBoolean(PREF_EXTENDED_TYPE_COMPUTATION, false);
        }
        catch (Throwable t)
        {
            return false;
        }
    }

    /** Сохраняет настройку объединения типов Комфорта для проекта. */
    public static boolean setExtendedTypesEnabled(IProject project, boolean enabled)
    {
        if (project == null || !project.isAccessible())
            return false;
        try
        {
            IEclipsePreferences own = ComfortSettings.projectPreferences(project);
            own.putBoolean(PREF_EXTENDED_TYPE_COMPUTATION, enabled);
            own.flush();
            extendedTypesCache.put(project.getName(), Boolean.valueOf(enabled));
            return true;
        }
        catch (Throwable t)
        {
            Global.logError(TAG, "setExtendedTypesEnabled", t); //$NON-NLS-1$
            return false;
        }
    }

    /**
     * Предложение пересобрать проект после смены флажка: типы методов лежат в индексе проекта,
     * и уже посчитанные модули новый режим сами не подхватят.
     */
    public static void promptRebuild(Shell shell, IProject project)
    {
        if (project == null || !project.isAccessible())
            return;
        boolean yes = MessageDialog.openQuestion(shell,
            Global.withPluginWindowTitle("Пересчёт типов"), //$NON-NLS-1$
            "Режим объединения типов изменён. Уже рассчитанные модули подхватят его только "
            + "после пересборки проекта.\n\nПересобрать проект «" + project.getName() + "» сейчас?"); //$NON-NLS-1$
        if (!yes)
            return;
        Job job = new Job("Пересборка проекта") //$NON-NLS-1$
        {
            @Override
            protected IStatus run(IProgressMonitor monitor)
            {
                try
                {
                    project.build(IncrementalProjectBuilder.FULL_BUILD, monitor);
                }
                catch (CoreException e)
                {
                    Global.logError(TAG, "promptRebuild", e); //$NON-NLS-1$
                }
                return Status.OK_STATUS;
            }
        };
        job.setUser(true);
        job.schedule();
    }

    // === Точка, вызываемая из подменённого BslCommentUtils.parseTemplateComment ===

    /**
     * Хвост {@code parseTemplateComment}. Аргументы приходят как {@code Object}, чтобы плагин
     * не зависел от внутренних классов бандла {@code bsl.comment} на этапе компиляции.
     *
     * @param comment разобранный документирующий комментарий метода
     * @param method метод {@code com._1c.g5.v8.dt.bsl.model.Method}, чей комментарий разобран
     * @return тот же комментарий — исходный либо дополненный секцией возвращаемого значения
     */
    public static Object afterParseTemplateComment(Object comment, Object method)
    {
        try
        {
            if (comment == null || !(method instanceof EObject methodObject))
                return comment;
            if (comment instanceof BslDocumentationComment documentation)
                normalizeReturnFieldOwners(documentation);
            ParamHintHtmlModifier.rememberNativeDocumentationComment(comment, methodObject);
            // Порядок проверок — от дешёвых к дорогим: разбор комментария идёт для каждого
            // метода каждого модуля, и всё, что здесь делается, множится на их число.
            if (!isFunction(methodObject))
                return comment;
            if (seedCalleeReturnFromPartialParse(comment, methodObject))
                return comment;
            int mark = returnMark(comment);
            if (mark == MARK_BAN || mark != MARK_FORCE && !isExtendedTypesEnabled(resolveProject(methodObject)))
                return comment;
            if (Boolean.TRUE.equals(remembering.get()))
                return comment;
            // Только при разрешении ссылки «см.» из другого места. Разбор собственного комментария
            // функции при расчёте её же типа возврата получал бы из кэша её прежний тип: тот
            // попадал в тип функции, оттуда снова в кэш — петля, старый ключ структуры не уходил
            // и у прямого вызова «Функция().» (18.10: «ДобавлятьПанельБыстрыхОтборов» после
            // переименования в «…1»).
            String docLink = docLinkOperation();
            if (docLink == null || EXTENSION_FIELDS_LINK.equals(docLink) && !lastReturnFields(comment).isEmpty())
                return comment;
            Resource resource = methodObject.eResource();
            ModuleDocReturnPass pass = resource == null ? null : ModuleDocReturnPass.forSource(resource.getURI());
            if (pass != null)
            {
                List<?> types = pass.types(EcoreUtil.getURI(methodObject), methodObject);
                if (types != null && !types.isEmpty())
                    fillReturnSection(comment, types, methodObject);
                return comment;
            }
            // Для простого JSON-конструктора достаточно его AST, даже если EDT ещё не заполнила кэш возврата.
            List<?> computed = docReturnTypesFor(methodObject);
            boolean noDeclaredReturn = comment instanceof BslDocumentationComment documentation
                && documentation.getReturnSection() == null;
            // Ссылка на функцию без секции возврата может встретиться до записи её типа в кэш.
            if ((computed == null || computed.isEmpty()) && (noDeclaredReturn || mark == MARK_FORCE))
                computed = readyNormalReturnTypes(methodObject);
            if ((computed == null || computed.isEmpty()) && methodObject instanceof Method bslMethod)
                computed = BslInvocationTypeRules.jsonReaderReturnTypes(bslMethod);
            if (computed != null && !computed.isEmpty())
            {
                fillReturnSection(comment, computed, methodObject);
            }
        }
        catch (Throwable ignored)
        {
        }
        return comment;
    }

    private static void normalizeReturnFieldOwners(BslDocumentationComment documentation)
    {
        ReturnSection returned = documentation.getReturnSection();
        if (returned == null)
            return;
        for (TypeSection section : returned.getReturnTypes())
        {
            TypeSection.TypeDefinition owner = normalizeReturnFieldOwner(section);
            if (owner != null)
            {
                Method method = documentation.getMethod();
                Global.tempLog("bsl-property-definition", "documented fields method="
                    + (method == null ? null : EcoreUtil.getURI(method)) + " type=" + owner.getTypeName()
                    + " fields=" + owner.getFieldDefinitionExtension().size());
            }
        }
    }

    /**
     * Старый парсер EDT привязывает блок полей к последнему типу в строке. Если ровно один
     * вариант описывает именованные поля, а остальные скалярные, у блока один возможный владелец.
     * Порядок типов и позиции токенов сохраняем. Поля остаются у своего объекта TypeDefinition.
     */
    private static TypeSection.TypeDefinition normalizeReturnFieldOwner(TypeSection section)
    {
        if (!section.isExtensionPart())
            return null;
        var definitions = section.getTypeDefinitions();
        if (definitions.size() < 2)
            return null;
        int last = definitions.size() - 1;
        var parsedOwner = definitions.get(last);
        if (!scalarReturnType(parsedOwner.getTypeName()) || parsedOwner.getFieldDefinitionExtension().isEmpty())
            return null;
        int ownerIndex = -1;
        for (int i = 0; i < definitions.size(); i++)
        {
            var definition = definitions.get(i);
            if (definition.getLineNumber() != parsedOwner.getLineNumber()
                || !definition.getContainTypes().isEmpty() || definition.getLinkToExtensionFields() != null
                || definition != parsedOwner && !definition.getFieldDefinitionExtension().isEmpty())
                return null;
            String name = definition.getTypeName();
            if (scalarReturnType(name))
                continue;
            if (!returnTypeWithNamedFields(name) || ownerIndex >= 0)
                return null;
            ownerIndex = i;
        }
        if (ownerIndex < 0)
            return null;

        var intendedOwner = definitions.get(ownerIndex);
        String scalarName = parsedOwner.getTypeName();
        int scalarOffset = parsedOwner.getNameOffset();
        parsedOwner.setTypeName(intendedOwner.getTypeName());
        parsedOwner.setNameOffset(intendedOwner.getNameOffset());
        intendedOwner.setTypeName(scalarName);
        intendedOwner.setNameOffset(scalarOffset);
        java.util.Collections.swap(definitions, ownerIndex, last);
        return parsedOwner;
    }

    private static boolean scalarReturnType(String name)
    {
        return name != null && switch (name.toLowerCase(java.util.Locale.ROOT))
        {
            case "boolean", "булево", "number", "число", "string", "строка", "date", "дата",
                "undefined", "неопределено", "null" -> true;
            default -> false;
        };
    }

    private static boolean returnTypeWithNamedFields(String name)
    {
        return name != null && switch (name.toLowerCase(java.util.Locale.ROOT))
        {
            case "valuetable", "таблицазначений", "valuetree", "деревозначений", "structure", "структура",
                "fixedstructure", "фиксированнаяструктура" -> true;
            default -> false;
        };
    }

    /**
     * Обход дефекта EDT (bsl 28.0.1, сборка 2026-07; без плагина тоже): частичный расчёт NORMAL
     * заново заводит состояние возврата не только у переразобранного метода и его вызывающих,
     * но и у вызываемых им функций ({@code PartialParseResult.getCalleesMethod}), а тела вызываемых
     * не пересчитывает. Начальный тип возврата в NORMAL берётся только из комментария
     * ({@code computeReturnTypes}) — у функции без секции возврата он пуст, и после
     * «Функция(…).» список членов пуст до полного расчёта модуля.
     * <p>
     * Запомненные EDT «прежние типы вызываемых» ({@code getCalleeMethodReturnType}) брать
     * нельзя: {@code BslPartialParsingHelper.addTypesInformation} считает их не по вызываемой
     * функции, а по переразобранному методу ({@code computeTypes(aload_2, …)}) — у вызываемой
     * всплывал тип возврата вызывающего (20.10: «ОбсуждениеСистемыВзаимодействия» у функции,
     * возвращающей пользователя). Собственный NORMAL-тип вызываемой снимается перед штатным
     * расчётом ({@link #captureCalleeReturns}) и дописывается секцией возврата, когда
     * {@code initFinalStateForMethod} разбирает её комментарий. Своя секция возврата у
     * функции — не трогаем.
     *
     * @return {@code true}, если секция дописана
     */
    private static boolean seedCalleeReturnFromPartialParse(Object comment, EObject method)
    {
        java.util.Map<EObject, List<?>> captured = CALLEE_RETURNS.get();
        if (captured == null || !captured.containsKey(method))
            return false;
        if (!(comment instanceof BslDocumentationComment documentation) || documentation.getReturnSection() != null)
            return false;
        Resource resource = method.eResource();
        Object parse = resource == null ? null : Global.invoke(resource, "getParseResult"); //$NON-NLS-1$
        if (parse == null || !parse.getClass().getName().endsWith(".PartialParseResult")) //$NON-NLS-1$
            return false;
        if (Global.invoke(parse, "getReparseMethod") == method) //$NON-NLS-1$
            return false;
        if (!(Global.invoke(parse, "getCalleesMethod") instanceof java.util.Collection<?> callees) //$NON-NLS-1$
            || !callees.contains(method))
            return false;
        if (!initializingFinalState())
            return false;
        try
        {
            fillReturnSection(comment, new ArrayList<>(captured.get(method)), method);
            return documentation.getReturnSection() != null;
        }
        catch (Throwable ignored)
        {
            return false;
        }
    }

    /** Собственные NORMAL-типы возврата вызываемых функций, снятые до штатного частичного расчёта. */
    private static final ThreadLocal<java.util.Map<EObject, List<?>>> CALLEE_RETURNS = new ThreadLocal<>();

    /**
     * Перед штатным {@code installTypeSystem}: при частичном разборе снять NORMAL-тип возврата
     * каждой вызываемой функции ({@code PartialParseResult.getCalleesMethod}), пока EDT его не
     * сбросила. Пара — {@link #releaseCalleeReturns}.
     *
     * @return прежнее значение для восстановления (вложенные расчёты)
     */
    static java.util.Map<EObject, List<?>> captureCalleeReturns(EObject module)
    {
        java.util.Map<EObject, List<?>> previous = CALLEE_RETURNS.get();
        java.util.Map<EObject, List<?>> captured = new java.util.IdentityHashMap<>();
        try
        {
            Resource resource = module == null ? null : module.eResource();
            Object parse = resource == null ? null : Global.invoke(resource, "getParseResult"); //$NON-NLS-1$
            if (parse != null && parse.getClass().getName().endsWith(".PartialParseResult") //$NON-NLS-1$
                && Global.invoke(parse, "getCalleesMethod") instanceof java.util.Collection<?> callees) //$NON-NLS-1$
            {
                for (Object callee : new ArrayList<>(callees))
                {
                    if (!(callee instanceof EObject function) || !isFunction(function))
                        continue;
                    Object envs = BslDocCommentDescriptionFix.invokeCommentGetter(function, "environments"); //$NON-NLS-1$
                    Object collector = BslDocCommentDescriptionFix.invokeCommentGetter(function, "getFinalReturnState"); //$NON-NLS-1$
                    List<?> types = collector == null ? null : typesFromReturnProvider(collector, "NORMAL", envs); //$NON-NLS-1$
                    if (types != null && !types.isEmpty())
                        captured.put(function, new ArrayList<>(types));
                }
            }
        }
        catch (Throwable ignored)
        {
        }
        CALLEE_RETURNS.set(captured);
        return previous;
    }

    /** Пара к {@link #captureCalleeReturns}. */
    static void releaseCalleeReturns(java.util.Map<EObject, List<?>> previous)
    {
        if (previous == null)
            CALLEE_RETURNS.remove();
        else
            CALLEE_RETURNS.set(previous);
    }

    /**
     * Разбор комментария идёт из {@code BslTreeTypeSystem.initFinalStateForMethod} полного
     * ({@code installTypeSystem}), а не облегчённого расчёта: в LIGHT EDT сама начинает
     * с прежних типов вызываемой.
     */
    private static boolean initializingFinalState()
    {
        String owner = "com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem"; //$NON-NLS-1$
        boolean[] seen = new boolean[2]; // [0] initFinalStateForMethod, [1] lightInstallingTypeSystem
        StackWalker.getInstance().forEach(frame ->
        {
            if (!owner.equals(frame.getClassName()))
                return;
            if ("initFinalStateForMethod".equals(frame.getMethodName())) //$NON-NLS-1$
                seen[0] = true;
            else if ("lightInstallingTypeSystem".equals(frame.getMethodName())) //$NON-NLS-1$
                seen[1] = true;
        });
        return seen[0] && !seen[1];
    }

    private static final String EXTENSION_FIELDS_LINK = "getDerivedPropertiesByLinkPartToExtensionFields"; //$NON-NLS-1$
    private static final String RETURN_TYPE_LINK = "computeTypesByLinkPart"; //$NON-NLS-1$

    /** Ближайшая операция со ссылкой определяет, читает EDT весь возврат или поля последнего типа. */
    private static String docLinkOperation()
    {
        return StackWalker.getInstance().walk(frames -> frames.limit(16)
            .filter(frame -> BslDocumentationComment.class.getName().equals(frame.getClassName()))
            .map(StackWalker.StackFrame::getMethodName)
            .filter(name -> RETURN_TYPE_LINK.equals(name) || EXTENSION_FIELDS_LINK.equals(name))
            .findFirst().orElse(null));
    }

    private static String methodLabel(EObject method)
    {
        try
        {
            Object name = BslDocCommentDescriptionFix.invokeCommentGetter(method, "getName"); //$NON-NLS-1$
            Resource resource = method.eResource();
            return String.valueOf(name) + "@" //$NON-NLS-1$
                + (resource != null ? resource.getURI() : method.eClass().getName());
        }
        catch (Throwable ignored)
        {
            return method.eClass().getName();
        }
    }

    /**
     * Дополняет разобранный комментарий экспортного метода по готовым типам возврата.
     * EDT передаёт экспортный метод напрямую для ссылки на тип. Для ссылки на поля она
     * разбирает комментарий исходного метода, а колбэк сохраняет экспортную цель ссылки.
     */
    public static Object afterParseContextDefMethodComment(Object comment, Object contextDefMethod)
    {
        try
        {
            if (!(comment instanceof BslDocumentationComment documentation)
                || !(contextDefMethod instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMethod exported))
                return comment;
            Method parsedSource = documentation.getMethod();
            EObject source = parsedSource != null ? parsedSource : resolveContextDefSourceMethod(exported);
            normalizeReturnFieldOwners(documentation);
            if (parsedSource == null && source != null)
                afterParseTemplateComment(comment, source);
            String docLink = docLinkOperation();
            boolean extension = EXTENSION_FIELDS_LINK.equals(docLink);
            if (docLink == null || extension && !lastReturnFields(comment).isEmpty())
                return comment;
            EObject context = source != null ? source : exported;
            int mark = returnMark(comment);
            if (mark == MARK_BAN
                || mark != MARK_FORCE && !isExtendedTypesEnabled(resolveProject(context))
                || Boolean.TRUE.equals(remembering.get()))
                return comment;
            URI uri = exported.getSourceUri();
            ModuleDocReturnPass pass = ModuleDocReturnPass.forSource(uri);
            if (pass != null)
            {
                if (source == null)
                {
                    List<?> types = pass.types(uri, null);
                    if (types != null && !types.isEmpty())
                        fillReturnSection(comment, types, context);
                }
                return comment;
            }
            if (!extension && source != null && docReturnTypesFor(source) != null)
                return comment;
            IResourceServiceProvider rsp = uri == null ? null
                : IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(uri.trimFragment());
            com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider provider = rsp == null ? null
                : rsp.get(com._1c.g5.v8.dt.bsl.typesystem.ExportMethodTypeProvider.class);
            if (provider == null)
                return comment;
            List<TypeItem> types = new ArrayList<>();
            List<TypeItem> nativeTypes = provider.getMethodType(exported);
            if (nativeTypes != null)
                for (TypeItem item : nativeTypes)
                {
                    EObject resolved = org.eclipse.emf.ecore.util.EcoreUtil.resolve(item, context);
                    if (resolved instanceof TypeItem type && !type.eIsProxy())
                        types.add(type);
                }
            if (!types.isEmpty())
            {
                fillReturnSection(comment, types, context);
            }
            return comment;
        }
        catch (Throwable failure)
        {
            return comment;
        }
    }

    /** Как EDT в {@code computeTypesByLinkPart}: proxy по {@code getSourceUri} → resolve. */
    private static EObject resolveContextDefSourceMethod(EObject contextDefMethod)
    {
        try
        {
            Object uriObj = BslDocCommentDescriptionFix.invokeCommentGetter(contextDefMethod, "getSourceUri"); //$NON-NLS-1$
            if (!(uriObj instanceof URI uri) || uri.toString().isEmpty())
                return null;
            EObject proxy = org.eclipse.emf.ecore.EcoreFactory.eINSTANCE.createEObject();
            ((org.eclipse.emf.ecore.InternalEObject)proxy).eSetProxyURI(uri);
            EObject resolved = org.eclipse.emf.ecore.util.EcoreUtil.resolve(proxy, contextDefMethod);
            if (resolved == null || resolved.eIsProxy())
                return null;
            return resolved;
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /** Нарезка бокового комментария в синтетической секции, которую создаёт TypeSystemUtil. */
    private static int sideCommentSeparator(List<String> lines)
    {
        return lines.size() == 2 && SIDE_COMMENT_HEADER.equals(lines.get(0)) && lines.get(1).startsWith("//") //$NON-NLS-1$
            ? lines.get(1).indexOf('-', 2) : -1;
    }

    /** Передаёт штатному парсеру только часть бокового комментария с типами. */
    public static List<String> sideCommentTypeLines(List<String> lines)
    {
        int separator = sideCommentSeparator(lines);
        if (separator < 0)
            return lines;
        String line = lines.get(1);
        String declaration = line.substring(2, separator).strip();
        if (declaration.isEmpty())
            return List.of(SIDE_COMMENT_HEADER, "//"); //$NON-NLS-1$
        // Одиночная ссылка разбирается EDT отдельно, без разделителя старого формата.
        boolean reference = declaration.indexOf(',') < 0 && (declaration.regionMatches(true, 0, "см.", 0, 3) //$NON-NLS-1$
            || declaration.regionMatches(true, 0, "See ", 0, 4)); //$NON-NLS-1$
        String typeLine = reference ? line.substring(0, separator).stripTrailing()
            : line.substring(0, separator + 1) + " "; //$NON-NLS-1$
        return List.of(SIDE_COMMENT_HEADER, typeLine);
    }

    /**
     * Хвост {@code parseTemplateComment(List, boolean)} — разбора бокового комментария
     * (в строке присваивания: {@code Ф = Кукма(); // ^, Массив}). Типы такого комментария EDT
     * держит в его секции возвращаемого значения, поэтому знак читается тем же способом.
     * Запоминаем знак для следующего за этим вопроса «замещать ли рассчитанный тип».
     *
     * @param comment разобранный комментарий
     * @param lines исходные строки комментария с описанием
     * @return разобранный комментарий с восстановленным описанием
     */
    public static Object afterParseSideComment(Object comment, List<String> lines)
    {
        try
        {
            sideCommentMark.set(Integer.valueOf(comment == null ? MARK_NONE : returnMark(comment)));
            int separator = sideCommentSeparator(lines);
            if (separator >= 0 && comment instanceof BslDocumentationComment documentation)
            {
                String line = lines.get(1);
                String afterSeparator = line.substring(separator + 1);
                String text = afterSeparator.stripLeading();
                if (!text.isEmpty())
                {
                    // Секция возврата разрешает ссылки как типы. Описание хранится отдельно от неё.
                    var description = documentation.getDescription();
                    description.addPart(new TextPart(description, 1, line.length() - text.length(), text));
                }
            }
        }
        catch (Throwable ignored)
        {
        }
        return comment;
    }

    /**
     * Хвост {@code CreatorTreeState.isReplaceTypesByDocumentationComment}. Штатно при включённом
     * флажке EDT «Перезаписывать типы документирующим комментарием» тип бокового комментария
     * <b>замещает</b> рассчитанный — это умолчание сохраняется. Знак {@code ^} в боковом
     * комментарии требует объединения: отвечаем «не замещать», и рассчитанный тип остаётся
     * рядом с написанным.
     *
     * @param replace ответ EDT
     * @param context объект, к которому относится боковой комментарий
     * @return ответ EDT либо {@code false}, если затребовано объединение
     */
    public static boolean afterIsReplaceTypes(boolean replace, Object context, Collection<?> documented,
        TypeSystemMode mode)
    {
        try
        {
            Integer mark = sideCommentMark.get();
            boolean result = context instanceof EObject
                ? shouldReplaceSideComment(replace, mark == null ? MARK_NONE : mark.intValue())
                : replace;
            if (mode == TypeSystemMode.NORMAL && context instanceof StaticFeatureAccess left
                && left.eContainer() instanceof SimpleStatement assignment
                && assignment.getLeft() == left)
            {
                if (result && documented != null && !documented.isEmpty())
                    REPLACED_ASSIGNMENTS.put(assignment, Integer.valueOf(MARK_BAN).equals(mark));
                else
                    REPLACED_ASSIGNMENTS.remove(assignment);
            }
            return result;
        }
        catch (Throwable ignored)
        {
        }
        return replace;
    }

    private static boolean shouldReplaceSideComment(boolean replace, int mark)
    {
        return mark == MARK_BAN || (replace && mark != MARK_FORCE);
    }

    /** Решение EDT в NORMAL и явный запрет вычисленного типа. Ключи исчезают вместе с AST. */
    private static final Map<SimpleStatement, Boolean> REPLACED_ASSIGNMENTS =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static boolean replacesAssignmentType(SimpleStatement assignment)
    {
        return REPLACED_ASSIGNMENTS.containsKey(assignment);
    }

    static boolean forcesAssignmentType(SimpleStatement assignment)
    {
        return Boolean.TRUE.equals(REPLACED_ASSIGNMENTS.get(assignment));
    }

    /** Операторы того же тела или той же ветки, что и данный оператор. */
    static List<Statement> statementsContaining(Statement statement)
    {
        EObject parent = statement.eContainer();
        if (parent instanceof Block block)
            return block.getStatements();
        if (parent instanceof Conditional part)
            return part.getStatements();
        if (parent instanceof IfStatement owner)
            return owner.getElseStatements();
        if (parent instanceof LoopStatement loop)
            return loop.getStatements();
        if (parent instanceof TryExceptStatement attempt)
            return attempt.getTryStatements().contains(statement) ? attempt.getTryStatements()
                : attempt.getExceptStatements();
        if (parent instanceof PreprocessorItemStatements item)
            return item.getStatements();
        return List.of();
    }

    /** Читает готовые состояния NORMAL в точке использования переменной. */
    static List<TypeItem> replacedAssignmentTypes(Expression value, Variable variable, int offset,
        Environments environments)
    {
        if (!(value.eContainer() instanceof SimpleStatement assignment) || !replacesAssignmentType(assignment))
            return List.of();
        var collector = variable.getTypeStateProvider();
        var provider = collector == null ? null : collector.get(TypeSystemMode.NORMAL);
        var states = provider == null ? null : provider.getNearestByOffset(environments, offset);
        List<TypeItem> result = new ArrayList<>();
        if (states != null)
            for (VariableTypeState state : states)
            {
                if (state instanceof VariableTreeTypeStateWithSubStates withSubStates)
                {
                    for (VariableTreeTypeState subState : withSubStates.getSubStates(environments))
                        for (TypeItem item : subState.getTypes())
                            result.add(item);
                }
                else
                    for (TypeItem item : state.getTypes())
                        result.add(item);
            }
        return result;
    }

    /**
     * Тип значения, записанного оператором присваивания. Читает боковой комментарий теми же
     * средствами EDT, что и CreatorTreeState, и сохраняет контекст типа при сужении.
     */
    static List<TypeItem> assignmentValueTypes(SimpleStatement assignment, Module module, TypesComputer computer,
        Environments environments)
    {
        Expression value = assignment.getRight();
        Block block = org.eclipse.xtext.EcoreUtil2.getContainerOfType(value, Block.class);
        ICompositeNode blockNode = block == null ? null : NodeModelUtils.findActualNodeFor(block);
        ICompositeNode valueNode = NodeModelUtils.findActualNodeFor(value);
        Resource resource = module.eResource();
        Collection<TypeItem> documented = List.of();
        int mark = MARK_NONE;
        if (blockNode != null && valueNode != null && resource instanceof XtextResource xtext)
        {
            boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
            List<String> lines = TypeSystemUtil.getCommentAfterObject(value, blockNode, oldFormat);
            if (lines != null && !lines.isEmpty())
            {
                var services = xtext.getResourceServiceProvider();
                IScopeProvider scopes = services.get(IScopeProvider.class);
                IScope typeScope = scopes.getScope(module, McorePackage.Literals.ABSTRACT_METHOD__RET_VAL_TYPE);
                Integer previousMark = sideCommentMark.get();
                try
                {
                    BslDocumentationComment comment = BslCommentUtils.parseTemplateComment(lines, oldFormat);
                    documented = comment.computeReturnTypes(typeScope, scopes,
                        services.get(IQualifiedNameConverter.class),
                        services.get(BslMultiLineCommentDocumentationProvider.class),
                        services.get(IV8ProjectManager.class), oldFormat, value, null);
                    mark = returnMark(comment);
                }
                finally
                {
                    if (previousMark == null)
                        sideCommentMark.remove();
                    else
                        sideCommentMark.set(previousMark);
                }
            }
        }
        List<TypeItem> types = new ArrayList<>(documented);
        if (documented.isEmpty() || mark != MARK_BAN)
        {
            try
            {
                List<TypeItem> computed = computer.computeTypes(value, environments);
                if (computed != null)
                {
                    if (!types.isEmpty() && mark != MARK_FORCE)
                        return BslStructureInsertCommentTypes.narrowAssignmentTypes(computed, types);
                    for (TypeItem item : computed)
                        if (item != null)
                            types.add(item);
                }
            }
            catch (NullPointerException ignored)
            {
                // EDT может получить пустую запись разрешения члена в незавершённой модели.
                // Это присваивание не должно прерывать сбор типов из остальных присваиваний.
            }
        }
        return types;
    }

    /**
     * Начало {@code CreatorTreeState.processDependState}. Для единственного {@code Возврат}
     * с боковым комментарием тип пишется в то состояние, куда EDT сейчас кладёт тип выражения.
     * При замещении выражение в это состояние больше не добавляется — как у присваивания,
     * где при том же флажке {@code processDependState} не вызывается.
     * <p>
     * Знак {@code %} в секции «Возвращаемое значение» делает то же для всех {@code Возврат}
     * функции: в состоянии остаётся только объявленный тип. Секция без знака делает то же,
     * когда включена опция «Перезаписывать типы документирующим комментарием» — как
     * присваивание, где при непустом комментарии {@code processDependState} не вызывается.
     *
     * @return {@code true} — не добавлять тип выражения
     */
    public static boolean skipReturnDepend(Object creator, Object state, Object expression)
    {
        try
        {
            if (!(expression instanceof EObject object) || creator == null || state == null
                || !(object.eContainer() instanceof com._1c.g5.v8.dt.bsl.model.ReturnStatement ret)
                || ret.getExpression() != object)
                return false;
            com._1c.g5.v8.dt.bsl.model.Function function = org.eclipse.xtext.EcoreUtil2.getContainerOfType(ret,
                com._1c.g5.v8.dt.bsl.model.Function.class);
            if (function == null)
                return false;
            int withExpression = 0;
            for (com._1c.g5.v8.dt.bsl.model.ReturnStatement each : org.eclipse.xtext.EcoreUtil2
                .getAllContentsOfType(function, com._1c.g5.v8.dt.bsl.model.ReturnStatement.class))
                if (each.getExpression() != null)
                    withExpression++;
            if (withExpression == 1 && COMPUTE_COMMENT_TYPES != null)
            {
                Integer previousMark = sideCommentMark.get();
                Collection<?> commentTypes = null;
                boolean replace = false;
                try
                {
                    Object computed = COMPUTE_COMMENT_TYPES.invoke(null, ret.getExpression(),
                        Global.getField(creator, "typeScope"), //$NON-NLS-1$
                        Global.getField(creator, "scopeProvider"), //$NON-NLS-1$
                        Global.getField(creator, "qualifiedNameConverter"), //$NON-NLS-1$
                        Global.getField(creator, "commentProvider"), //$NON-NLS-1$
                        Global.getField(creator, "v8ProjectManager"), //$NON-NLS-1$
                        Global.getField(creator, "oldFormatComment"), //$NON-NLS-1$
                        null);
                    if (computed instanceof Collection<?> types && !types.isEmpty())
                    {
                        commentTypes = types;
                        replace = afterIsReplaceTypes(isReplaceTypesByDocumentationComment(resolveProject(ret)), ret,
                            commentTypes, null);
                    }
                }
                finally
                {
                    if (previousMark == null)
                        sideCommentMark.remove();
                    else
                        sideCommentMark.set(previousMark);
                }
                if (commentTypes != null)
                {
                    writeReturnComment(state, commentTypes, replace);
                    if (replace)
                    {
                        Object stored = Global.getField(state, "expressions"); //$NON-NLS-1$
                        if (stored instanceof Collection<?> expressions)
                            expressions.clear();
                    }
                    Resource resource = function.eResource();
                    if (resource != null)
                        FunctionReturnTypes.forgetFunctionType(resource.getURI(), function.getName());
                    return replace;
                }
            }
            if (documentedReturnReplaces(function))
            {
                Object stored = Global.getField(state, "expressions"); //$NON-NLS-1$
                if (stored instanceof Collection<?> expressions)
                    expressions.clear();
                Resource resource = function.eResource();
                if (resource != null)
                    FunctionReturnTypes.forgetFunctionType(resource.getURI(), function.getName());
                return true;
            }
            Collection<?> declared = exclusiveDeclaredReturnTypes(function);
            if (declared == null || declared.isEmpty())
                return false;
            writeReturnComment(state, declared, true);
            Object stored = Global.getField(state, "expressions"); //$NON-NLS-1$
            if (stored instanceof Collection<?> expressions)
                expressions.clear();
            Resource resource = function.eResource();
            if (resource != null)
                FunctionReturnTypes.forgetFunctionType(resource.getURI(), function.getName());
            return true;
        }
        catch (Throwable ignored)
        {
            return false;
        }
    }

    private static String settingReturnTypes(Iterable<?> types)
    {
        if (types == null)
            return "unavailable"; //$NON-NLS-1$
        List<String> names = new ArrayList<>();
        var iterator = types instanceof org.eclipse.emf.ecore.util.InternalEList<?> items
            ? items.basicIterator() : types.iterator();
        while (iterator.hasNext())
        {
            if (iterator.next() instanceof TypeItem type)
                names.add(type.eIsProxy() ? String.valueOf(((org.eclipse.emf.ecore.InternalEObject)type).eProxyURI())
                    : FunctionReturnTypes.typeName(type));
        }
        return names.toString();
    }

    /**
     * Тот же признак замещения, что у {@link #skipReturnDepend}: единственный {@code Возврат}
     * с боковым комментарием и флажок «Перезаписывать типы документирующим комментарием»
     * (знак {@code ^} оставляет объединение), секция «Возвращаемое
     * значение» при том же флажке, либо знак {@code %}.
     * Интерактивный обход выражений возврата читает его и не дописывает тип выражения
     * поверх уже записанного состояния.
     */
    public static boolean returnCommentReplaces(com._1c.g5.v8.dt.bsl.model.Function function)
    {
        try
        {
            if (function == null)
                return false;
            com._1c.g5.v8.dt.bsl.model.ReturnStatement only = null;
            int count = 0;
            for (com._1c.g5.v8.dt.bsl.model.ReturnStatement each : org.eclipse.xtext.EcoreUtil2
                .getAllContentsOfType(function, com._1c.g5.v8.dt.bsl.model.ReturnStatement.class))
            {
                if (each.getExpression() == null)
                    continue;
                count++;
                only = each;
            }
            if (count == 1 && only != null && only.getExpression() != null)
            {
                Block block = org.eclipse.xtext.EcoreUtil2.getContainerOfType(only, Block.class);
                ICompositeNode blockNode = block == null ? null : NodeModelUtils.findActualNodeFor(block);
                if (blockNode != null)
                {
                    // Узел оператора «Возврат» включает хвостовой комментарий той же строки,
                    // и поиск от его конца комментарий уже не видит. Расчёт присваивания и
                    // computeCommentTypes ищут от выражения.
                    List<String> lines = TypeSystemUtil.getCommentAfterObject(only.getExpression(), blockNode, false);
                    if (lines == null || lines.isEmpty())
                        lines = TypeSystemUtil.getCommentAfterObject(only.getExpression(), blockNode, true);
                    if (lines != null && !lines.isEmpty())
                    {
                        Integer previousMark = sideCommentMark.get();
                        try
                        {
                            // Имя типа в getTypeName() пустое: «// %, Структура» лежит в описании секции.
                            // computeCommentTypes его уже разрешает — тем же вызовом тип записан в состояние.
                            boolean hasType = resolvedSideCommentTypes(only.getExpression()) > 0;
                            Integer mark = sideCommentMark.get();
                            if (hasType || mark != null && mark.intValue() == MARK_BAN)
                                return afterIsReplaceTypes(
                                    isReplaceTypesByDocumentationComment(resolveProject(only)), only, null, null);
                        }
                        finally
                        {
                            if (previousMark == null)
                                sideCommentMark.remove();
                            else
                                sideCommentMark.set(previousMark);
                        }
                    }
                }
            }
            if (documentedReturnReplaces(function))
                return true;
            Collection<?> declared = exclusiveDeclaredReturnTypes(function);
            return declared != null && !declared.isEmpty();
        }
        catch (Throwable ignored)
        {
            return false;
        }
    }

    /** Разбор секции «Возвращаемое значение» со знаком %: повторный вход из этого же разбора пропускается. */
    private static final ThreadLocal<Boolean> READING_EXCLUSIVE_RETURN = new ThreadLocal<>();

    /**
     * Секция «Возвращаемое значение» непуста и включена опция «Перезаписывать типы
     * документирующим комментарием». Тогда тип выражения {@code Возврат} не добавляется —
     * как у присваивания с боковым комментарием.
     */
    private static boolean documentedReturnReplaces(com._1c.g5.v8.dt.bsl.model.Function function)
    {
        if (function == null || !isReplaceTypesByDocumentationComment(resolveProject(function)))
            return false;
        Collection<?> types = methodReturnCommentTypes(function, false);
        if (types == null || types.isEmpty())
            return false;
        return true;
    }

    /** Типы секции «Возвращаемое значение». При замещении исключается секция со знаком ^. */
    private static Collection<?> methodReturnCommentTypes(com._1c.g5.v8.dt.bsl.model.Function function,
        boolean merging)
    {
        if (function == null || Boolean.TRUE.equals(READING_EXCLUSIVE_RETURN.get())
            || !(function.eContainer() instanceof Module module))
            return null;
        BslDocumentationComment comment;
        READING_EXCLUSIVE_RETURN.set(Boolean.TRUE);
        try
        {
            comment = BslStructureInsertCommentTypes.parseMethodComment(function, module);
        }
        finally
        {
            READING_EXCLUSIVE_RETURN.remove();
        }
        return comment == null || !merging && returnMark(comment) == MARK_FORCE
            ? null : computedCommentReturnTypes(comment, function, module);
    }

    /**
     * Если расчёт тела дал только Произвольный, сохраняем документированный набор. В штатном
     * результате EDT расчётный тип мог уже примешаться, поэтому убираем его и оттуда.
     * Явно объявленный Произвольный остаётся в результате.
     */
    static List<TypeItem> documentedReturnOverArbitrary(com._1c.g5.v8.dt.bsl.model.Function function,
        List<TypeItem> nativeTypes, List<TypeItem> inferred)
    {
        if (!pureArbitraryReturn(inferred))
            return null;
        List<TypeItem> result = retainDocumentedTypes(nativeTypes, methodReturnCommentTypes(function, true));
        if (result != null)
            traceArbitraryReturn(function, "types", inferred, settingReturnTypes(result)); //$NON-NLS-1$
        return result;
    }

    /** Расчётный «Произвольный» может остаться в состоянии EDT после уточнения типов вызовов. */
    static List<TypeItem> documentedParameterOverArbitrary(Method method, Module module, String name,
        List<TypeItem> nativeTypes, List<TypeItem> inferred)
    {
        if (name == null || name.isEmpty() || module == null)
            return null;
        boolean onlyArbitrary = pureArbitraryReturn(inferred);
        boolean concreteCalls = !onlyArbitrary && !inferred.isEmpty()
            && nativeTypes.stream().anyMatch(BslDocCommentComputedTypes::arbitraryReturnType)
            && inferred.stream().noneMatch(BslDocCommentComputedTypes::arbitraryReturnType);
        if (!onlyArbitrary && !concreteCalls)
            return null;
        boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
        BslDocumentationComment comment = BslStructureInsertCommentTypes.parseMethodComment(method, module, oldFormat);
        Collection<?> documented = comment == null ? null : computedCommentTypes(comment, method, module, name);
        if (!oldFormat && (documented == null || documented.isEmpty()))
        {
            comment = BslStructureInsertCommentTypes.parseMethodComment(method, module, true);
            documented = comment == null ? null : computedCommentTypes(comment, method, module, name);
        }
        return retainDocumentedTypes(nativeTypes, documented);
    }

    private static List<TypeItem> retainDocumentedTypes(List<TypeItem> nativeTypes, Collection<?> commentTypes)
    {
        if (commentTypes == null || commentTypes.isEmpty())
            return null;
        List<TypeItem> documented = commentTypes.stream().filter(TypeItem.class::isInstance)
            .map(TypeItem.class::cast).toList();
        if (documented.isEmpty() || documented.stream().anyMatch(BslDocCommentComputedTypes::arbitraryReturnType))
            return null;
        List<TypeItem> retained = nativeTypes.stream().filter(type -> !arbitraryReturnType(type)).toList();
        return retained.isEmpty() ? documented : retained;
    }

    static boolean pureArbitraryReturn(List<TypeItem> types)
    {
        return !types.isEmpty() && types.stream().allMatch(BslDocCommentComputedTypes::arbitraryReturnType);
    }

    static boolean arbitraryReturnType(TypeItem type)
    {
        return "Arbitrary".equals(McoreUtil.getTypeName(type)); //$NON-NLS-1$
    }

    private static void traceArbitraryReturn(EObject context, String stage, List<TypeItem> inferred, String retained)
    {
        Global.tempLog("bsl-doc-return-arbitrary", "stage=" + stage + " method=" + EcoreUtil.getURI(context)
            + " inferred=" + settingReturnTypes(inferred) + " retained=" + retained);
    }

    /**
     * Типы секции «Возвращаемое значение», если в ней знак {@code %}.
     * Пустой результат и отсутствие знака — {@code null}: состояние возврата тогда не затирается.
     * <p>
     * Строка {@code %, Структура} без дефиса для разборщика — текст описания, а не список типов:
     * имя {@code %} в определениях не появляется. Такую строку приводим к виду, который
     * старый разборщик уже понимает ({@code Структура -}).
     */
    private static Collection<?> exclusiveDeclaredReturnTypes(com._1c.g5.v8.dt.bsl.model.Function function)
    {
        if (function == null || Boolean.TRUE.equals(READING_EXCLUSIVE_RETURN.get())
            || !(function.eContainer() instanceof Module module))
            return null;
        BslDocumentationComment comment;
        READING_EXCLUSIVE_RETURN.set(Boolean.TRUE);
        try
        {
            comment = BslStructureInsertCommentTypes.parseMethodComment(function, module);
        }
        finally
        {
            READING_EXCLUSIVE_RETURN.remove();
        }
        if (comment != null && returnMark(comment) != MARK_BAN)
        {
            String typesLine = percentTypeLine(comment);
            if (typesLine == null)
                return null;
            comment = new BslDocumentationComment();
            comment.parseOldFormat(List.of("// Возвращаемое значение:", "//  " + typesLine), List.of()); //$NON-NLS-1$ //$NON-NLS-2$
        }
        return comment == null ? null : computedCommentReturnTypes(comment, function, module);
    }

    private static Collection<?> computedCommentReturnTypes(BslDocumentationComment comment,
        com._1c.g5.v8.dt.bsl.model.Function function, Module module)
    {
        return computedCommentTypes(comment, function, module, null);
    }

    private static Collection<?> computedCommentTypes(BslDocumentationComment comment, Method method, Module module,
        String parameterName)
    {
        try
        {
            Resource resource = method.eResource();
            IResourceServiceProvider services = resource == null || resource.getURI() == null
                ? null
                : IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(resource.getURI());
            if (services == null)
                return null;
            IScopeProvider scopeProvider = services.get(IScopeProvider.class);
            IQualifiedNameConverter names = services.get(IQualifiedNameConverter.class);
            BslMultiLineCommentDocumentationProvider comments =
                services.get(BslMultiLineCommentDocumentationProvider.class);
            IV8ProjectManager projects = services.get(IV8ProjectManager.class);
            if (scopeProvider == null || names == null || comments == null || projects == null)
                return null;
            IScope scope = scopeProvider.getScope(parameterName == null ? method : module,
                McorePackage.Literals.ABSTRACT_METHOD__RET_VAL_TYPE);
            for (boolean oldFormat : new boolean[] { false, true })
            {
                Collection<?> types = parameterName == null
                    ? comment.computeReturnTypes(scope, scopeProvider, names, comments, projects, oldFormat, module, null)
                    : comment.computeParameterTypes(parameterName, scope, scopeProvider, names, comments, projects,
                        oldFormat, module, null);
                if (types != null && !types.isEmpty())
                    return types;
            }
            return null;
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    /**
     * Список типов после знака {@code %} в тексте секции, в виде строки для старого разборщика.
     * {@code null} — знака в тексте нет.
     */
    private static String percentTypeLine(BslDocumentationComment comment)
    {
        ReturnSection section = comment == null ? null : comment.getReturnSection();
        if (section == null || section.getDescription() == null)
            return null;
        for (var part : section.getDescription().getParts())
        {
            if (!(part instanceof TextPart textPart) || textPart.getText() == null)
                continue;
            String value = textPart.getText().trim();
            int newline = value.indexOf('\n');
            if (newline >= 0)
                value = value.substring(0, newline).trim();
            if (!value.startsWith(MARK_BAN_TEXT))
                return null;
            value = value.substring(MARK_BAN_TEXT.length()).trim();
            if (value.startsWith(",")) //$NON-NLS-1$
                value = value.substring(1).trim();
            if (value.isEmpty())
                return null;
            if (!value.contains(" -")) //$NON-NLS-1$
                value = value + " -"; //$NON-NLS-1$
            return value;
        }
        return null;
    }

    /** Сколько типов бокового комментария видит тот же {@code computeCommentTypes}, что и система типов. */
    private static int resolvedSideCommentTypes(EObject expression)
    {
        try
        {
            Resource resource = expression == null ? null : expression.eResource();
            IResourceServiceProvider services = resource == null || resource.getURI() == null
                ? null
                : IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(resource.getURI());
            if (services == null)
                return 0;
            IScopeProvider scopeProvider = services.get(IScopeProvider.class);
            IQualifiedNameConverter names = services.get(IQualifiedNameConverter.class);
            BslMultiLineCommentDocumentationProvider comments =
                services.get(BslMultiLineCommentDocumentationProvider.class);
            IV8ProjectManager projects = services.get(IV8ProjectManager.class);
            if (scopeProvider == null || names == null || comments == null || projects == null)
                return 0;
            IScope scope = scopeProvider.getScope(expression, McorePackage.Literals.ABSTRACT_METHOD__RET_VAL_TYPE);
            for (boolean oldFormat : new boolean[] { false, true })
            {
                Collection<?> types = TypeSystemUtil.computeCommentTypes(expression, scope, scopeProvider, names,
                    comments, projects, oldFormat, null);
                if (types != null && !types.isEmpty())
                    return types.size();
            }
            return 0;
        }
        catch (Throwable ignored)
        {
            return 0;
        }
    }

    /** @return сколько типов было в состоянии до записи, либо {@code -1}, если записать некуда */
    private static int writeReturnComment(Object state, Collection<?> commentTypes, boolean replace)
    {
        Object raw = Global.getField(state, "typesState"); //$NON-NLS-1$
        if (!(raw instanceof java.util.Set<?> set))
            return -1;
        @SuppressWarnings("unchecked")
        java.util.Set<TypeItem> target = (java.util.Set<TypeItem>)set;
        int before = target.size();
        if (replace)
            target.clear();
        for (Object item : commentTypes)
            if (item instanceof TypeItem type)
                target.add(type);
        return before;
    }

    private static final java.lang.reflect.Method COMPUTE_COMMENT_TYPES = computeCommentTypesMethod();

    private static java.lang.reflect.Method computeCommentTypesMethod()
    {
        try
        {
            Class<?> util = Class.forName("com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil"); //$NON-NLS-1$
            for (java.lang.reflect.Method method : util.getMethods())
                if ("computeCommentTypes".equals(method.getName()) && method.getParameterCount() == 8) //$NON-NLS-1$
                    return method;
        }
        catch (Throwable ignored)
        {
        }
        return null;
    }

    /** Тип бокового комментария итератора до добавления зависимости типа элемента коллекции. */
    private static final Map<Variable, Map<ForEachStatement, List<TypeItem>>> ITERATOR_COMMENT_TYPES =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Штатная опция проекта «Перезаписывать типы документирующим комментарием». */
    public static boolean isReplaceTypesByDocumentationComment(IProject project)
    {
        try
        {
            return project != null && project.isAccessible()
                && new ProjectScope(project).getNode(EDT_BSL_NODE).getBoolean(EDT_REPLACE_KEY, true);
        }
        catch (Throwable ignored)
        {
            return true;
        }
    }

    /** Сбрасывает кэш рассчитанных типов, чтобы подсказка не показывала тип до нашей правки. */
    static void clearTypeCaches(EObject context)
    {
        try
        {
            Resource resource = context == null ? null : context.eResource();
            if (resource == null)
                return;
            var provider = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(resource.getURI());
            if (provider == null)
                return;
            for (Class<?> type : new Class<?>[] {
                com._1c.g5.v8.dt.bsl.typesystem.BslTreeTypeSystem.class,
                com._1c.g5.v8.dt.bsl.resource.TypesComputer.class,
                com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer.class })
            {
                Object service = provider.get(type);
                if (service == null)
                    continue;
                for (java.lang.reflect.Field field : type.getDeclaredFields())
                {
                    if (!org.eclipse.xtext.util.OnChangeEvictingCache.class.equals(field.getType()))
                        continue;
                    field.setAccessible(true);
                    Object cache = field.get(service);
                    if (cache instanceof org.eclipse.xtext.util.OnChangeEvictingCache evicting)
                        evicting.clear(resource);
                }
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    /** Боковой комментарий относится только к итератору цикла, в теле которого читается переменная. */
    static List<TypeItem> iteratorCommentTypes(Variable variable, int offset)
    {
        var comments = ITERATOR_COMMENT_TYPES.get(variable);
        if (comments == null || !(variable.eResource() instanceof XtextResource resource))
            return List.of();
        return comments.getOrDefault(iteratorLoopAt(variable, resource, offset), List.of());
    }

    private static ForEachStatement iteratorLoopAt(Variable variable, XtextResource resource, int offset)
    {
        for (EObject current = BslNodeLookup.resolveContainedElementAt(resource, offset);
             current != null; current = current.eContainer())
        {
            if (current instanceof ForEachStatement loop && loop.getCollection() != null
                && loop.getVariableAccess() != null
                && loop.getVariableAccess().getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() == variable))
            {
                var collection = NodeModelUtils.findActualNodeFor(loop.getCollection());
                if (collection != null && offset >= collection.getTotalEndOffset())
                    return loop;
            }
        }
        return null;
    }

    /** Включена ли штатная опция «Перезаписывать типы документирующим комментарием». */
    static boolean replaceTypesByDocumentationComment(EObject object)
    {
        return isReplaceTypesByDocumentationComment(resolveProject(object));
    }


    /** Зонд/починка: состояние отдаёт тип итератора после обработки ForEachStatement. */
    public static void probeForEach(Object loopStatement)
    {
        try
        {
            if (!(loopStatement instanceof ForEachStatement loop))
                return;
            var access = loop.getVariableAccess();
            if (access == null || access.getFeatureEntries().isEmpty()
                || !(access.getFeatureEntries().get(0).getFeature() instanceof Variable variable))
                return;
            org.eclipse.xtext.nodemodel.ICompositeNode node =
                org.eclipse.xtext.nodemodel.util.NodeModelUtils.findActualNodeFor(loop);
            Environmental owner = org.eclipse.xtext.EcoreUtil2.getContainerOfType(loop, Environmental.class);
            Environments environments = owner == null ? Environments.ALL : owner.environments();
            var comments = ITERATOR_COMMENT_TYPES.get(variable);
            List<TypeItem> commentTypes = comments == null ? List.of() : comments.getOrDefault(loop, List.of());
            if (node != null && !commentTypes.isEmpty())
            {
                boolean replace = replaceTypesByDocumentationComment(variable);
                VariableTypeStateProvider provider =
                    TypeSystemUtil.getOrInitVariableProvider(variable, TypeSystemMode.NORMAL);
                org.eclipse.xtext.nodemodel.ICompositeNode collectionNode =
                    org.eclipse.xtext.nodemodel.util.NodeModelUtils.findActualNodeFor(loop.getCollection());
                int from = collectionNode == null ? 0 : collectionNode.getTotalEndOffset();
                for (VariableTypeState state : provider.getAll(environments))
                {
                    if (state == null || state.getOffset() < from || state.getOffset() > node.getEndOffset())
                        continue;
                    if (variable.eResource() instanceof XtextResource resource
                        && iteratorLoopAt(variable, resource, state.getOffset()) != loop)
                        continue;
                    Object raw = Global.getField(state, "typesState"); //$NON-NLS-1$
                    if (raw instanceof java.util.Set<?> types)
                    {
                        @SuppressWarnings("unchecked")
                        java.util.Set<TypeItem> target = (java.util.Set<TypeItem>)types;
                        if (replace)
                            target.clear();
                        target.addAll(commentTypes);
                    }
                    // Момент назначения типа итератору: штатно здесь выставлен признак
                    // «зависеть от коллекции», из-за которого getTypes() подмешивает тип
                    // элемента коллекции. При замещении его снимаем.
                    Global.invokeVoid(state, "setDependOnCollection", Boolean.FALSE); //$NON-NLS-1$
                }
                clearTypeCaches(variable);
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    /** Зонд: типы состояния до добавления зависимости типа элемента коллекции. */
    public static void probeDepend(Object target, Object collection)
    {
        try
        {
            if (target instanceof VariableTypeState state && state.getVariable() != null
                && collection instanceof Expression expression
                && expression.eContainer() instanceof ForEachStatement loop
                && loop.getCollection() == expression && loop.getVariableAccess() != null
                && !loop.getVariableAccess().getFeatureEntries().isEmpty()
                && loop.getVariableAccess().getFeatureEntries().get(0).getFeature() == state.getVariable()
                && state.hasTypes())
            {
                List<TypeItem> captured = new ArrayList<>();
                for (TypeItem item : state.getTypes())
                    captured.add(item);
                var comments = ITERATOR_COMMENT_TYPES.computeIfAbsent(state.getVariable(),
                    ignored -> java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));
                comments.put(loop, List.copyOf(captured));
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    /** Имена типов через запятую. */
    static String names(Iterable<?> types)
    {
        StringBuilder text = new StringBuilder();
        for (Object item : types)
        {
            if (!(item instanceof TypeItem type))
                continue;
            if (text.length() > 0)
                text.append(',');
            text.append(McoreUtil.getTypeName(type));
        }
        return text.toString();
    }

    /**
     * Знак управления слиянием в секции возвращаемого значения.
     * <p>
     * По умолчанию (при включённом флажке проекта) рассчитанный тип добавляется к
     * объявленному. Знак {@code %} запрещает это для конкретной секции — остаётся только
     * написанное руками; знак {@code ^} требует слияния явно и от умолчания не отличается,
     * но оставляет намерение в тексте. Оба знака для EDT нейтральны: в имя типа они не
     * разрешаются и расчёт не ломают.
     *
     * @return {@link #MARK_NONE}, {@link #MARK_BAN} или {@link #MARK_FORCE}
     */
    private static int returnMark(Object comment)
    {
        if (!(comment instanceof BslDocumentationComment documentation))
            return MARK_NONE;
        ReturnSection section = documentation.getReturnSection();
        if (section == null)
            return MARK_NONE;
        for (TypeSection typeSection : section.getReturnTypes())
        {
            for (var definition : typeSection.getTypeDefinitions())
            {
                String name = definition.getTypeName();
                if (MARK_BAN_TEXT.equals(name))
                    return MARK_BAN;
                if (MARK_FORCE_TEXT.equals(name))
                    return MARK_FORCE;
            }
        }
        return MARK_NONE;
    }

    /**
     * Все рассчитанные типы и их свойства уже есть в объявленной секции возврата: дописывать
     * нечего. Имя типа сравнивается и английское, и русское — в шапке пишут «Структура».
     */
    private static boolean addsNothingToDeclared(List<TypeItem> items, ReturnSection declared)
    {
        java.util.Map<String, java.util.Set<String>> declaredFields = new java.util.HashMap<>();
        for (TypeSection section : declared.getReturnTypes())
            for (TypeSection.TypeDefinition definition : section.getTypeDefinitions())
            {
                if (definition.getTypeName() == null)
                    continue;
                java.util.Set<String> names = declaredFields.computeIfAbsent(
                    definition.getTypeName().toLowerCase(java.util.Locale.ROOT), key -> new java.util.HashSet<>());
                for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
                    if (field.getName() != null)
                        names.add(field.getName().toLowerCase(java.util.Locale.ROOT));
            }
        for (TypeItem item : items)
        {
            java.util.Set<String> names = null;
            for (String name : new String[] { item.getNameRu(), item.getName() })
                if (names == null && name != null)
                    names = declaredFields.get(name.toLowerCase(java.util.Locale.ROOT));
            if (names == null)
                return false;
            if (item instanceof com._1c.g5.v8.dt.mcore.Type type && !type.eIsProxy()
                && type.getContextDef() != null && type.getContextDef().allProperties() != null)
                // allProperties — как в TypeSection.fill: с унаследованными полями.
                for (com._1c.g5.v8.dt.mcore.Property property : type.getContextDef().allProperties())
                {
                    String name = property.getName();
                    if (name != null && !names.contains(name.toLowerCase(java.util.Locale.ROOT)))
                        return false;
                }
        }
        return true;
    }

    /** Предел обхода вложенных типов: штатный fill разворачивает их все. */
    private static final int MAX_NESTED_TYPES = 500;

    /**
     * Тип через свойства ссылается сам на себя (по цепочке вложенности) или вложенных типов
     * больше {@link #MAX_NESTED_TYPES}: штатный {@code TypeSection.fill} на таком уйдёт в
     * бесконечную или огромную рекурсию.
     */
    private static boolean isCyclicOrHuge(List<TypeItem> items)
    {
        int[] visited = { 0 };
        java.util.Set<Object> path =
            java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        // Корневые варианты теперь заполняются отдельно; проверяем каждый из них,
        // сохраняя общий предел объёма развёртывания для всей секции.
        for (TypeItem item : items)
        {
            boolean russian = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeNameRu(item) != null;
            if (cyclicFrom(List.of(item), russian, path, visited))
                return true;
        }
        return false;
    }

    /**
     * Тот же выбор владельца полей, что в TypeSection.fill (байткод бандла bsl.comment).
     * EDT раскрывает BslDerivedPropertySource у любого Type, а не только ExtendedType.
     * Проверка только ExtendedType пропускала рекурсию fill в 3844 кадра (18.10.2026).
     */
    static com._1c.g5.v8.dt.mcore.Type fillPropertyOwner(List<? extends TypeItem> items,
        boolean russian)
    {
        com._1c.g5.v8.dt.mcore.Type owner = null;
        for (TypeItem item : items)
        {
            String name = russian ? com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeNameRu(item)
                : com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
            if (name == null || item.eIsProxy()
                || !(item instanceof com._1c.g5.v8.dt.mcore.Type type))
                continue;
            if (item instanceof com._1c.g5.v8.dt.bsl.model.ExtendedCollectionType)
            {
                for (TypeItem element : type.getCollectionElementTypes().allTypes())
                    if (element instanceof com._1c.g5.v8.dt.bsl.model.ExtendedType elementType
                        && elementType.getContextDef() != null
                        && elementType.getContextDef().getProperties().stream()
                            .anyMatch(BslDocCommentComputedTypes::isFillProperty))
                        owner = elementType;
                continue;
            }
            String englishName = com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(item);
            if ("ValueTable".equals(englishName)) //$NON-NLS-1$
            {
                List<TypeItem> elements = type.getCollectionElementTypes().allTypes();
                if (!elements.isEmpty() && "ValueTableRow".equals( //$NON-NLS-1$
                    com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(elements.get(0)))
                    && elements.get(0) instanceof com._1c.g5.v8.dt.mcore.Type row)
                    type = row;
            }
            else if ("ValueTree".equals(englishName)) //$NON-NLS-1$
            {
                for (com._1c.g5.v8.dt.mcore.Property property : type.getContextDef().getProperties())
                    if ("Rows".equals(property.getName())) //$NON-NLS-1$
                    {
                        List<TypeItem> rows = property.getTypes();
                        if (!rows.isEmpty() && rows.get(0) instanceof com._1c.g5.v8.dt.mcore.Type rowsType)
                        {
                            List<TypeItem> elements = rowsType.getCollectionElementTypes().allTypes();
                            if (!elements.isEmpty()
                                && elements.get(0) instanceof com._1c.g5.v8.dt.mcore.Type row)
                                type = row;
                        }
                        break;
                    }
            }
            if (type.getContextDef() != null && type.getContextDef().allProperties().stream()
                .anyMatch(BslDocCommentComputedTypes::isFillProperty))
                owner = type;
        }
        return owner;
    }

    private static boolean isFillProperty(com._1c.g5.v8.dt.mcore.Property property)
    {
        return property instanceof com._1c.g5.v8.dt.mcore.DerivedProperty derived
            && derived.getSource() instanceof com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource;
    }

    /** Считаем развёртывания секций, включая повтор одного поддерева в разных полях. */
    private static boolean cyclicFrom(List<? extends TypeItem> items, boolean russian,
        java.util.Set<Object> path, int[] visited)
    {
        if (++visited[0] > MAX_NESTED_TYPES)
            return true;
        com._1c.g5.v8.dt.mcore.Type owner = fillPropertyOwner(items, russian);
        if (owner == null)
            return false;
        if (!path.add(owner))
            return true;
        try
        {
            for (com._1c.g5.v8.dt.mcore.Property property : owner.getContextDef().allProperties())
                if (isFillProperty(property) && property.getName() != null && !property.getName().isEmpty()
                    && !property.getTypeContainer().allTypes().isEmpty()
                    && cyclicFrom(property.getTypeContainer().allTypes(), russian, path, visited))
                    return true;
            return false;
        }
        finally
        {
            path.remove(owner);
        }
    }

    /**
     * Собирает секцию «Возвращаемое значение» из рассчитанных типов.
     * <p>
     * Сборку делает сам EDT — {@code TypeSection.fill(типы, описание, русскиеИмена, контекст)}.
     * Это его штатный перевод рассчитанных {@code TypeItem} в определения типов: он же
     * расставляет номера строк, раскрывает типы элементов коллекций и переносит свойства
     * контекста полями. Своя сборка этих же структур давала определения, которые дальше не
     * разбирались.
     * <p>
     * Признак русских имён подбирается попыткой: при неверном значении {@code fill} молча
     * выбрасывает типы, у которых нет имени на нужном языке, и секция остаётся пустой.
     */
    private static void fillReturnSection(Object comment, List<?> computed, EObject context) throws Exception
    {
        if (!(comment instanceof BslDocumentationComment documentation))
        {
            return;
        }
        List<TypeItem> items = new ArrayList<>();
        for (Object raw : computed)
        {
            if (raw instanceof TypeItem item)
                items.add(item);
        }
        if (items.isEmpty())
        {
            return;
        }

        // Объявленный возврат не замещаем, а дополняем: EDT объединяет все секции типов
        // возврата, поэтому своя секция просто встаёт рядом с написанной руками.
        ReturnSection existing = documentation.getReturnSection();
        if (pureArbitraryReturn(items) && existing != null
            && existing.getReturnTypes().stream().anyMatch(section -> !section.getTypeDefinitions().isEmpty()))
        {
            traceArbitraryReturn(context, "description", items, declaredSignature(existing)); //$NON-NLS-1$
            return;
        }
        // До штатного fill: он разворачивает свойства вложенных типов без защиты от циклов, а
        // слитый тип самоссылающейся структуры (ОписаниеУзла: поля «см. ОписаниеУзла») замкнут
        // сам на себя — сборка висела в рекурсии fill глубже 1000 кадров (дамп 18.10).
        if (existing != null && addsNothingToDeclared(items, existing))
        {
            return;
        }
        String declared = existing != null ? declaredSignature(existing) : ""; //$NON-NLS-1$
        if (FruitlessFills.known(context, computed, declared))
        {
            return;
        }
        if (isCyclicOrHuge(items))
        {
            FruitlessFills.remember(context, computed, declared);
            return;
        }
        ReturnSection returnSection = existing != null ? existing : new ReturnSection(documentation, 0);
        TypeSection typeSection = new TypeSection(returnSection, 0);

        // EDT TypeSection.fill сохраняет поля только последнего контекстного типа.
        // Заполняем варианты отдельно в той же секции (родители определений остаются
        // правильными), затем собираем их вместе перед объединением одноимённых типов.
        List<TypeSection.TypeDefinition> definitions = new ArrayList<>();
        for (TypeItem item : items)
        {
            List<TypeItem> variant = List.of(item);
            typeSection.fill(variant, "", true, context); //$NON-NLS-1$
            if (typeSection.getTypeDefinitions().isEmpty())
                typeSection.fill(variant, "", false, context); //$NON-NLS-1$
            definitions.addAll(typeSection.getTypeDefinitions());
        }
        if (definitions.isEmpty())
        {
            FruitlessFills.remember(context, computed, declared);
            return;
        }
        // Каждый fill заменяет список определений, поэтому возвращаем все варианты
        // после последнего вызова, до выравнивания мест создания и описаний полей.
        typeSection.getTypeDefinitions().clear();
        typeSection.getTypeDefinitions().addAll(definitions);
        // Место создания полей — и в сборке: из поля его берёт свойство, которое EDT создаёт
        // по секции, а без места вставки подсказка не найдёт описание свойства.
        try
        {
            BslStructureInsertCommentTypes.alignFieldSources(typeSection, documentation, items,
                computed, methodLabel(context));
        }
        catch (Throwable ignored)
        {
        }
        // Описания полей — только текст для подсказок. Комментарий, разобранный сборкой, в
        // подсказки не попадает (EDT разбирает его заново на каждое обращение), а сборка
        // держит блокировку проекта, и первое нажатие клавиши после сохранения ждёт её конца.
        // Так же в потоках проверок: там комментарий нужен только для типов, а описания
        // стоили две трети всей дорисовки (замер БСП_3 01.11: 17,7 из 27,5 с).
        boolean inBuild = isBuildThread() || isCheckThread();
        try
        {
            if (!inBuild)
                BslStructureInsertCommentTypes.fillPropertyDescriptions(typeSection, items,
                    computed, methodLabel(context), context);
        }
        catch (Throwable ignored)
        {
        }
        // Объединение и отсев — после выравнивания мест и описаний: они адресуют поля по
        // индексам и кэшируют эти пути по форме полной секции.
        mergeSameTypeDefinitions(typeSection);
        dropRepeatedFieldTypes(typeSection, java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
        if (existing != null && !dropDeclaredFields(typeSection, existing))
        {
            FruitlessFills.remember(context, computed, declared);
            return;
        }
        returnSection.addTypeSection(typeSection);
        if (existing == null)
            documentation.setReturnSection(returnSection);
    }

    /** Поля последней секции возврата для {@code Тип: см. Функция}. */
    private static List<TypeSection.FieldDefinition> lastReturnFields(Object comment)
    {
        if (!(comment instanceof BslDocumentationComment documentation)
            || documentation.getReturnSection() == null)
            return List.of();
        ReturnSection declared = documentation.getReturnSection();
        var sections = declared.getReturnTypes();
        if (sections.isEmpty())
            return List.of();
        var definitions = sections.get(sections.size() - 1).getTypeDefinitions();
        for (int i = definitions.size() - 1; i >= 0; i--)
        {
            var fields = definitions.get(i).getFieldDefinitionExtension();
            if (!fields.isEmpty())
                return fields;
        }
        return List.of();
    }

    /**
     * Типы и поля объявленной секции возврата одной строкой — по ней {@link FruitlessFills}
     * узнаёт тот же комментарий в новом разборе: EDT разбирает комментарий заново на каждое
     * обращение, и объект секции каждый раз новый.
     */
    private static String declaredSignature(ReturnSection declared)
    {
        StringBuilder signature = new StringBuilder();
        for (TypeSection section : declared.getReturnTypes())
        {
            for (TypeSection.TypeDefinition definition : section.getTypeDefinitions())
            {
                signature.append(definition.getTypeName()).append('(');
                for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
                    signature.append(field.getName()).append(',');
                signature.append(')');
            }
            signature.append(';');
        }
        return signature.toString();
    }

    /**
     * Дорисовки возврата, которые ничего не добавили к комментарию. Разбор комментария EDT не
     * кэширует, и ссылка «см.» на ту же функцию повторяет дорисовку при каждом обращении
     * (самоссылающееся {@code ОписаниеУзла} в БСП — десятки тысяч раз за перепроверку).
     * Запись верна, пока не изменились рассчитанные типы функции — тот же экземпляр списка,
     * как у {@code BslStructureInsertCommentTypes.alignFieldSources}, — и объявленная секция.
     */
    private static final class FruitlessFills
    {
        private record Entry(java.lang.ref.WeakReference<List<?>> computed, String declared)
        {
        }

        private static final java.util.Map<EObject, Entry> BY_METHOD =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

        static boolean known(EObject method, List<?> computed, String declared)
        {
            Entry entry = BY_METHOD.get(method);
            if (entry == null || entry.computed() == null)
                return false;
            List<?> cachedComputed = entry.computed().get();
            return cachedComputed == computed && entry.declared().equals(declared);
        }

        static void remember(EObject method, List<?> computed, String declared)
        {
            BY_METHOD.put(method, new Entry(new java.lang.ref.WeakReference<>(computed), declared));
        }
    }

    /**
     * Тип возврата — часто несколько вариантов одного типа (структура из другой функции, затем
     * {@code Вставить} — ещё вариант). Прямой вызов «Функция().» показывает объединение их
     * полей, а при разборе секции EDT берёт из одноимённых определений первое — через «см.»
     * терялись поля (18.10: «Типрыыыы», «РеквизитыСЧасовымиПоясами»). Поля одноимённых
     * определений сводятся в первое, дубликаты определений удаляются.
     */
    private static void mergeSameTypeDefinitions(TypeSection section)
    {
        try
        {
            java.util.Map<String, TypeSection.TypeDefinition> first = new java.util.HashMap<>();
            for (var iterator = section.getTypeDefinitions().iterator(); iterator.hasNext();)
            {
                TypeSection.TypeDefinition definition = iterator.next();
                String type = definition.getTypeName();
                if (type == null || !definition.getContainTypes().isEmpty())
                    continue;
                TypeSection.TypeDefinition target = first.putIfAbsent(type.toLowerCase(java.util.Locale.ROOT), definition);
                if (target == null)
                    continue;
                java.util.Set<String> names = new java.util.HashSet<>();
                for (TypeSection.FieldDefinition field : target.getFieldDefinitionExtension())
                    if (field.getName() != null)
                        names.add(field.getName().toLowerCase(java.util.Locale.ROOT));
                for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
                    if (field.getName() != null && names.add(field.getName().toLowerCase(java.util.Locale.ROOT)))
                        target.getFieldDefinitionExtension().add(field);
                iterator.remove();
            }
        }
        catch (UnsupportedOperationException e)
        {
            // Список EDT неизменяемый — оставляем секцию как есть.
        }
    }

    /**
     * Оставляет в типах каждого поля по одному экземпляру простого типа (без своих полей и
     * вложенных типов). Тип поля, собранный из реквизитов нескольких объектов, несёт тип
     * каждого из них: у {@code ДанныеФайла(...).Размер} — «Число» по разу на каждый справочник
     * присоединённых файлов. Штатный {@code fill} переносит такой список в поле как есть, и
     * подсказка при наведении выводила «Число | Число | …»; список автодополнения их сворачивает.
     * Типы со своими полями не трогаются: их поля различаются.
     */
    private static void dropRepeatedFieldTypes(TypeSection section, java.util.Set<Object> visited)
    {
        if (section == null || !visited.add(section))
            return;
        for (TypeSection.TypeDefinition definition : section.getTypeDefinitions())
            dropRepeatedFieldTypes(definition, visited);
    }

    private static void dropRepeatedFieldTypes(TypeSection.TypeDefinition definition, java.util.Set<Object> visited)
    {
        if (definition == null || !visited.add(definition))
            return;
        for (TypeSection.TypeDefinition contained : definition.getContainTypes())
            dropRepeatedFieldTypes(contained, visited);
        for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
        {
            java.util.Set<String> simple = new java.util.HashSet<>();
            try
            {
                for (var sections = field.getTypeSections().iterator(); sections.hasNext();)
                {
                    TypeSection fieldSection = sections.next();
                    var types = fieldSection.getTypeDefinitions();
                    boolean hadTypes = !types.isEmpty();
                    types.removeIf(type -> type.getTypeName() != null && type.getContainTypes().isEmpty()
                        && type.getFieldDefinitionExtension().isEmpty()
                        && !simple.add(type.getTypeName().toLowerCase(java.util.Locale.ROOT)));
                    // Раздел, в котором были только повторы, больше ничего не описывает.
                    if (hadTypes && types.isEmpty())
                        sections.remove();
                }
            }
            catch (UnsupportedOperationException e)
            {
                // Список EDT неизменяемый — оставляем поле как есть.
            }
            for (TypeSection fieldSection : field.getTypeSections())
                dropRepeatedFieldTypes(fieldSection, visited);
        }
    }

    /**
     * Убирает из рассчитанной секции поля, которые объявленная секция возврата того же типа
     * уже описывает. EDT выводит тип каждого поля со ссылкой «см. …» отдельным обходом, и
     * множество посещённых методов копирует на каждое поле: повтор поля — повтор всего
     * поддерева ссылок. Повтор на каждом уровне удваивает ветвление (самоссылающееся
     * описание в БСП — {@code ОписаниеУзла} — давало десятки минут сборки). Новые типы и
     * новые поля остаются — слияние «по коду + по комментарию» не меняется.
     *
     * @return {@code false}, если в рассчитанной секции не осталось ничего нового
     */
    private static boolean dropDeclaredFields(TypeSection computed, ReturnSection declared)
    {
        java.util.Map<String, java.util.Set<String>> declaredFields = new java.util.HashMap<>();
        for (TypeSection section : declared.getReturnTypes())
        {
            for (TypeSection.TypeDefinition definition : section.getTypeDefinitions())
            {
                String type = definition.getTypeName();
                if (type == null)
                    continue;
                java.util.Set<String> names = declaredFields.computeIfAbsent(
                    type.toLowerCase(java.util.Locale.ROOT), key -> new java.util.HashSet<>());
                for (TypeSection.FieldDefinition field : definition.getFieldDefinitionExtension())
                    if (field.getName() != null)
                        names.add(field.getName().toLowerCase(java.util.Locale.ROOT));
            }
        }
        try
        {
            var definitions = computed.getTypeDefinitions();
            for (var iterator = definitions.iterator(); iterator.hasNext();)
            {
                TypeSection.TypeDefinition definition = iterator.next();
                String type = definition.getTypeName();
                java.util.Set<String> names = type == null ? null
                    : declaredFields.get(type.toLowerCase(java.util.Locale.ROOT));
                if (names == null)
                    continue;
                var fields = definition.getFieldDefinitionExtension();
                fields.removeIf(field -> field.getName() != null
                    && names.contains(field.getName().toLowerCase(java.util.Locale.ROOT)));
                // Тот же тип без новых полей ничего не добавляет к объявленному.
                if (fields.isEmpty() && definition.getContainTypes().isEmpty())
                    iterator.remove();
            }
            return !definitions.isEmpty();
        }
        catch (UnsupportedOperationException e)
        {
            // Список EDT неизменяемый — оставляем секцию как есть.
            return true;
        }
    }

    /**
     * Текущий поток выполняет сборку: задание сборки EDT ({@code Builds.BuildProjectJob})
     * относится к семейству ручной сборки, автосборка Eclipse — к своему.
     */
    static boolean isBuildThread()
    {
        // Параллельную часть сборки штатный LightClusteringBuilderState ведёт в своём
        // ForkJoinPool: задания у этих потоков нет, узнаются они только по имени.
        if (Thread.currentThread().getName().startsWith("LCBuilderState")) //$NON-NLS-1$
            return true;
        Job job = Job.getJobManager().currentJob();
        return job != null && (job.belongsTo(ResourcesPlugin.FAMILY_MANUAL_BUILD)
            || job.belongsTo(ResourcesPlugin.FAMILY_AUTO_BUILD));
    }

    /**
     * Текущий поток — расчёт производных данных EDT (проверки, валидация). Задания у этих
     * потоков нет, узнаются они только по имени.
     */
    private static boolean isCheckThread()
    {
        return Thread.currentThread().getName().startsWith("derived_data_executor_"); //$NON-NLS-1$
    }

    /**
     * Загрузчик классов бандла {@code com._1c.g5.v8.dt.bsl}.
     * <p>
     * Загрузчик самой модели ({@code target.getClass().getClassLoader()}) видит только
     * {@code com._1c.g5.v8.dt.bsl.model}: пакеты {@code ...bsl.resource} и
     * {@code ...bsl.typesystem} лежат в другом бандле, и {@code Class.forName} по ним даёт
     * {@code ClassNotFoundException}. Наш бандл требует {@code com._1c.g5.v8.dt.bsl},
     * поэтому берём свой загрузчик.
     */
    private static ClassLoader bslClassLoader()
    {
        return BslDocCommentComputedTypes.class.getClassLoader();
    }

    /**
     * Запоминает рассчитанные EDT типы возврата всех функций модуля. Зовётся из
     * {@code ComfortTreeTypeSystem.installTypeSystem} сразу после штатного полного расчёта —
     * только чтение готовых состояний, без нового расчёта. Пустой результат удаляет запись:
     * функция могла перестать что-либо возвращать.
     *
     * @return имена (в нижнем регистре) собственных функций модуля, чей тип только что
     *     изменился и на которые модуль ссылается «см.»: эти ссылки EDT разрешил внутри того же
     *     расчёта, до записи, — без слияния, и ссылающиеся методы надо пересчитать. Пусто —
     *     пересчитывать нечего.
     */
    static java.util.Set<String> rememberModuleReturnTypes(com._1c.g5.v8.dt.bsl.model.Module module)
    {
        if (module == null || module.eIsProxy() || !isExtendedTypesEnabled(resolveProject(module)))
        {
            return java.util.Set.of();
        }
        boolean build = isBuildThread() || isCheckThread();
        long started = System.nanoTime();
        long keyNs = 0;
        long readNs = 0;
        long writeNs = 0;
        long signatureNs = 0;
        long dependentScanNs = 0;
        long dependentQueueNs = 0;
        int functions = 0;
        int readyFunctions = 0;
        java.util.Set<String> changed = new java.util.HashSet<>();
        java.util.Map<URI, List<?>> changedSources = new java.util.HashMap<>();
        boolean selfReferenced = false;
        try
        {
            Resource resource = module.eResource();
            IResourceServiceProvider rsp = resource == null || resource.getURI() == null ? null
                : IResourceServiceProvider.Registry.INSTANCE.getResourceServiceProvider(resource.getURI());
            Object computer = rsp == null ? null
                : rsp.get(Class.forName(TYPES_COMPUTER, true, bslClassLoader()));
            if (computer == null)
            {
                return java.util.Set.of();
            }
            Method reparsed = resource instanceof BslResource bsl && bsl.isOnlyMethodReparse()
                ? bsl.getReparseMethod() : null;
            EditorReturnSignatures editor = build ? null : EditorReturnSignatures.of(resource);
            java.util.Map<String, Long> lastTypes = editor == null ? java.util.Map.of() : editor.types;
            java.util.Map<String, Long> nextTypes = new java.util.HashMap<>();
            for (Method method : module.allMethods())
            {
                if (!isFunction(method))
                    continue;
                functions++;
                long keyStarted = System.nanoTime();
                String label = methodLabel(method);
                String key = versionKey(label, method);
                String methodId = method.getUniqueName();
                if (methodId == null)
                    methodId = label;
                Long lastHash = lastTypes.get(methodId);
                CachedReturn previous;
                synchronized (typeCacheByKey)
                {
                    previous = typeCacheByKey.get(key);
                }
                keyNs += System.nanoTime() - keyStarted;
                List<?> types;
                long readStarted = System.nanoTime();
                remembering.set(Boolean.TRUE);
                try
                {
                    types = readyReturnTypes(computer, method);
                }
                finally
                {
                    remembering.remove();
                    readNs += System.nanoTime() - readStarted;
                }
                // Пусто — не запоминаем и не считаем изменением: пустота бывает от недосчёта, а
                // запись привязана к тексту функции, так что для другого текста она и так не найдётся.
                if (types == null)
                {
                    if (traceExchangeReturn(method.getName()))
                        logExchangeReturn("source", key + " previousHash=" + lastHash + " build=" + build, null);
                    if (method == reparsed)
                    {
                        Global.tempLog("bsl-return-property-types", "key=" + key + " outcome=no-types");
                    }
                    if (lastHash != null)
                        nextTypes.put(methodId, lastHash);
                    continue;
                }
                readyFunctions++;
                long writeStarted = System.nanoTime();
                String signature = typeSignature(types);
                long hash = signatureHash(signature);
                signatureNs += System.nanoTime() - writeStarted;
                if (editor != null)
                    nextTypes.put(methodId, hash);
                boolean switchedType = lastHash != null && lastHash.longValue() != hash;
                boolean versionChanged = previous == null || previous.hash(build) != hash;
                // Запись под новым текстовым ключом обновляем всегда. Для зависимых методов
                // редактора важна смена типа относительно предыдущего расчёта этой функции.
                boolean notifyDependents = lastHash != null ? switchedType : versionChanged;
                if (method == reparsed)
                    Global.tempLog("bsl-return-property-types", "key=" + key + " signature=" + signature
                        + " lastHash=" + lastHash + " hash=" + hash + " notifyDependents=" + notifyDependents);
                if (notifyDependents && method.getName() != null)
                {
                    changed.add(method.getName().toLowerCase(java.util.Locale.ROOT));
                    URI methodUri = org.eclipse.emf.ecore.util.EcoreUtil.getURI(method);
                    changedSources.put(methodUri, types);
                }
                if (traceExchangeReturn(method.getName()))
                    logExchangeReturn("source", key + " previousHash=" + lastHash + " hash=" + hash
                        + " notifyDependents=" + notifyDependents + " build=" + build, types);
                putVersion(method, label, key, types, build, hash, EcoreUtil.getURI(method));
                writeNs += System.nanoTime() - writeStarted;
            }
            if (editor != null)
                editor.types = nextTypes;
            if (!changed.isEmpty())
            {
                long dependentScanStarted = System.nanoTime();
                var node = org.eclipse.xtext.nodemodel.util.NodeModelUtils.getNode(module);
                selfReferenced = node != null && referencesAny(node.getText(), changed);
                long dependentQueueStarted = System.nanoTime();
                dependentScanNs = dependentQueueStarted - dependentScanStarted;
                // Тип функции сменился — запасы членов автодополнения у точек могут держать прежний.
                bumpTypesGeneration();
                DocReturnDependencies.changed(resource, changedSources);
                dependentQueueNs = System.nanoTime() - dependentQueueStarted;
            }
        }
        catch (Throwable failure)
        {
            // Запомнить не удалось — слияние для этого расчёта останется без новых типов.
            Global.tempLogException(DocReturnDependencies.LOG, "remember-failed module="
                + (module.eResource() == null ? null : module.eResource().getURI()), failure);
        }
        finally
        {
            long finished = System.nanoTime();
            Resource resource = module.eResource();
            Global.tempLog("bsl-return-scan-timing", "module=" + (resource == null ? null : resource.getURI())
                + " thread=" + Thread.currentThread().getName() + " build=" + build
                + " partial=" + (resource instanceof BslResource bsl && bsl.isOnlyMethodReparse())
                + " startedNs=" + started + " elapsedNs=" + (finished - started)
                + " functions=" + functions + " ready=" + readyFunctions + " changed=" + changed.size()
                + " keyNs=" + keyNs + " readNs=" + readNs + " writeNs=" + writeNs
                + " signatureNs=" + signatureNs + " dependentScanNs=" + dependentScanNs
                + " dependentQueueNs=" + dependentQueueNs + " localSeeReferences=" + selfReferenced);
        }
        return selfReferenced ? changed : java.util.Set.of();
    }

    /**
     * Ссылается ли метод «см.» на одну из {@code names}: текст узла метода вместе с прилегающими
     * скрытыми (документирующий комментарий над ним) и телом. Без текста всего модуля — это
     * проверка на каждый вызов автодополнения.
     */
    static boolean methodReferences(Method method, java.util.Set<String> names)
    {
        var node = org.eclipse.xtext.nodemodel.util.NodeModelUtils.getNode(method);
        return node != null && !names.isEmpty() && referencesAny(node.getText(), names);
    }

    /**
     * Методы модуля, в тексте которых (документирующий комментарий над методом и тело с
     * боковыми комментариями) есть «см. …» на одну из {@code names}. Именно их тип зависит от
     * слитого типа изменившейся функции, а штатный частичный расчёт их не пересчитывает: он
     * берёт только вызывающих.
     */
    static List<Method> methodsReferencing(com._1c.g5.v8.dt.bsl.model.Module module, java.util.Set<String> names)
    {
        List<Method> result = new ArrayList<>();
        var root = org.eclipse.xtext.nodemodel.util.NodeModelUtils.getNode(module);
        if (root == null || names.isEmpty())
            return result;
        String text = root.getText();
        for (Method method : module.allMethods())
        {
            var node = org.eclipse.xtext.nodemodel.util.NodeModelUtils.getNode(method);
            if (node == null)
                continue;
            int end = Math.min(text.length(), node.getTotalEndOffset());
            int start = commentBlockStart(text, Math.min(node.getOffset(), end));
            if (start < end && referencesAny(text.substring(start, end), names))
                result.add(method);
        }
        return result;
    }

    /** Начало строк «//» сразу над позицией {@code offset} (документирующий комментарий метода). */
    private static int commentBlockStart(String text, int offset)
    {
        int lineStart = text.lastIndexOf('\n', Math.max(0, offset - 1)) + 1;
        int start = lineStart;
        while (start > 0)
        {
            int previousEnd = start - 1;
            int previousStart = text.lastIndexOf('\n', Math.max(0, previousEnd - 1)) + 1;
            if (previousStart >= previousEnd || !text.substring(previousStart, previousEnd).trim().startsWith("//")) //$NON-NLS-1$
                break;
            start = previousStart;
        }
        return start;
    }

    /**
     * Имена типов, их свойств и типов значений свойств, включая колонки строк таблицы значений.
     * <p>
     * Порядок вариантов между расчётами может меняться. Типы значений сравниваются по именам,
     * без обхода их контекстов, которые могут ссылаться друг на друга.
     */
    private static String typeSignature(List<?> types)
    {
        java.util.TreeSet<String> parts = new java.util.TreeSet<>();
        for (Object item : types)
        {
            if (!(item instanceof TypeItem type))
                continue;
            String signature = propertySignature(type, false);
            if (type instanceof com._1c.g5.v8.dt.mcore.Type table && !table.eIsProxy()
                && "ValueTable".equals(table.getName())) //$NON-NLS-1$
            {
                var elements = table.getCollectionElementTypes();
                if (elements != null)
                {
                    // Свойства строки описывают типы колонок, доступных через Добавить(), Получить() и обход таблицы.
                    java.util.TreeSet<String> rows = new java.util.TreeSet<>();
                    for (TypeItem row : elements.allTypes())
                        rows.add(propertySignature(row, true));
                    signature += "[" + String.join("|", rows) + "]"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                }
            }
            parts.add(signature);
        }
        return String.join("", parts); //$NON-NLS-1$
    }

    private static String propertySignature(TypeItem type, boolean columns)
    {
        java.util.TreeSet<String> fields = new java.util.TreeSet<>();
        if (type instanceof com._1c.g5.v8.dt.mcore.Type withContext && !withContext.eIsProxy())
        {
            ContextDef context = withContext.getContextDef();
            // Как в TypeSection.fill, учитываем унаследованные свойства контекста.
            var members = context == null || context.eIsProxy() ? null : context.allProperties();
            if (members != null)
                for (Property property : members)
                {
                    // Служебный шаблон имени не входит в состав колонок строки таблицы.
                    if (columns && BslLiteralValues.isPropertyNameTemplate(property)
                        || isEmptyDerivedProperty(property)
                            && hasTypedDuplicate(members, property, ReturnTypeShape.environments(property)))
                        continue;
                    java.util.TreeSet<String> valueTypes = new java.util.TreeSet<>();
                    for (TypeItem valueType : property.getTypes())
                        valueTypes.add(String.valueOf(propertyTypeName(valueType)));
                    fields.add(property.getName() + ":" + String.join("|", valueTypes)); //$NON-NLS-1$ //$NON-NLS-2$
                }
        }
        return type.getName() + "{" + String.join(",", fields) + "}"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static boolean isEmptyDerivedProperty(Property property)
    {
        return property instanceof com._1c.g5.v8.dt.mcore.DerivedProperty && !property.eIsProxy()
            && property.getTypes().isEmpty();
    }

    /** При уточнении одного поля EDT оставляет пустую запись рядом с уже рассчитанной. */
    private static boolean hasTypedDuplicate(List<Property> candidates, Property empty, Environments environments)
    {
        for (Property candidate : candidates)
            if (candidate instanceof com._1c.g5.v8.dt.mcore.DerivedProperty && !candidate.eIsProxy()
                && java.util.Objects.equals(candidate.getName(), empty.getName())
                && candidate.isReadable() == empty.isReadable() && candidate.isWritable() == empty.isWritable()
                && !candidate.getTypes().isEmpty() && environments.equals(ReturnTypeShape.environments(candidate)))
                return true;
        return false;
    }

    private static String propertyTypeName(TypeItem type)
    {
        String name = type.getName();
        if (name != null || !type.eIsProxy())
            return name;
        URI uri = canonicalPlatformTypeUri(EcoreUtil.getURI(type));
        // В корне платформенного .type лежит одноимённый тип.
        return isPlatformTypeResource(uri) && "/".equals(uri.fragment())
            ? uri.trimFileExtension().lastSegment() : null;
    }

    /** EDT сравнивает эту строку по экспортным методам при отборе зависимых ресурсов. */
    static String withReturnIndexSignature(String names, Object target)
    {
        if (!(target instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMethod method) || !method.isRetVal())
            return names;
        try
        {
            List<TypeItem> types = method.getRetValType();
            long start = System.nanoTime();
            // #, % и $ зарезервированы форматом ContextDefInformation.
            String result = types.isEmpty() ? names
                : names + "~comfort-" + exportReturnFingerprint(types);
            if (traceExchangeReturn(method.getName()))
                Global.tempLog("bsl-exchange-return-refresh", "index-description method=" + method.getSourceUri()
                    + " native=" + names + " result=" + result + " shapeUs=" + (System.nanoTime() - start) / 1000
                    + " fields=" + typeSignature(types));
            return result;
        }
        catch (RuntimeException failure)
        {
            Global.tempLogException("bsl-exchange-return-refresh", "index-description method=" + method.getSourceUri(),
                failure);
            return names;
        }
    }

    static String exportReturnFingerprint(List<TypeItem> types)
    {
        return Long.toUnsignedString(signatureHash(new ReturnTypeShape().types(types)), 16);
    }

    /** Один обход графа и общий кэш для всех типов в рамках одного снимка. */
    static java.util.function.Function<Iterable<? extends TypeItem>, String> typeShapeSignatureReader()
    {
        return typeShapeSignatureReader(org.eclipse.xtext.util.CancelIndicator.NullImpl);
    }

    static java.util.function.Function<Iterable<? extends TypeItem>, String> typeShapeSignatureReader(
        org.eclipse.xtext.util.CancelIndicator cancellation)
    {
        return new ReturnTypeShape(cancellation)::types;
    }

    static URI canonicalPlatformTypeUri(URI uri)
    {
        // У платформенного .type первый корневой объект доступен по #/ и #/0.
        return "/0".equals(uri.fragment()) && isPlatformTypeResource(uri)
            ? uri.trimFragment().appendFragment("/") : uri;
    }

    private static boolean isPlatformTypeResource(URI uri)
    {
        return uri.isPlatformPlugin() && uri.segmentCount() == 6
            && uri.segment(1).startsWith("com._1c.g5.v8.dt.platform_v8.")
            && "resources".equals(uri.segment(2)) && "types".equals(uri.segment(4))
            && "type".equals(uri.fileExtension());
    }

    /** Ссылочные типы сравниваются по URI, а вычисленные типы — по форме их графа. */
    private static final class ReturnTypeShape
    {
        private record CachedShape(String signature, Set<EObject> cycleMembers) { }

        private static final class Frame
        {
            final EObject object;
            final Frame parent;
            final int depth;
            int earliestBackEdge = Integer.MAX_VALUE;
            Set<EObject> cycleMembers = Set.of();

            Frame(EObject object, Frame parent)
            {
                this.object = object;
                this.parent = parent;
                depth = parent == null ? 0 : parent.depth + 1;
            }

            void absorb(Set<EObject> members)
            {
                if (members.isEmpty())
                    return;
                if (cycleMembers.isEmpty())
                    cycleMembers = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
                cycleMembers.addAll(members);
            }

            void backEdge(Frame ancestor)
            {
                earliestBackEdge = Math.min(earliestBackEdge, ancestor.depth);
                if (cycleMembers.isEmpty())
                    cycleMembers = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
                for (Frame member = this; member != ancestor.parent; member = member.parent)
                    cycleMembers.add(member.object);
            }
        }

        private final Map<EObject, CachedShape> complete = new IdentityHashMap<>();
        private final Map<EObject, Frame> active = new IdentityHashMap<>();
        private final org.eclipse.xtext.util.CancelIndicator cancellation;
        private Frame current;

        ReturnTypeShape()
        {
            this(org.eclipse.xtext.util.CancelIndicator.NullImpl);
        }

        ReturnTypeShape(org.eclipse.xtext.util.CancelIndicator cancellation)
        {
            this.cancellation = cancellation;
        }

        String types(Iterable<?> items)
        {
            Set<String> result = new TreeSet<>();
            for (Object item : items)
                if (item instanceof TypeItem candidate)
                    result.add(node(candidate));
            return result.toString();
        }

        private String node(EObject object)
        {
            if (cancellation.isCanceled())
                throw new OperationCanceledException();
            if (object == null)
                return "";
            Frame ancestor = active.get(object);
            if (ancestor != null)
            {
                current.backEdge(ancestor);
                return hash("cycle", current.depth + 1 - ancestor.depth);
            }
            CachedShape ready = complete.get(object);
            // Сигнатура замкнутой ветки пригодна из другого места, пока ни один участник
            // её циклов не находится среди предков нового вызова.
            if (ready != null && (ready.cycleMembers().isEmpty() || current == null
                || ready.cycleMembers().stream().noneMatch(active::containsKey)))
            {
                if (current != null)
                    current.absorb(ready.cycleMembers());
                return ready.signature();
            }
            String reference = reference(object);
            if (reference != null)
            {
                complete.put(object, new CachedShape(reference, Set.of()));
                return reference;
            }
            Frame frame = new Frame(object, current);
            current = frame;
            active.put(object, frame);
            try
            {
                String result = object instanceof TypeItem item ? type(item) : context((ContextDef)object);
                if (frame.earliestBackEdge >= frame.depth)
                    complete.put(object, new CachedShape(result, frame.cycleMembers));
                if (frame.parent != null)
                {
                    frame.parent.earliestBackEdge = Math.min(frame.parent.earliestBackEdge, frame.earliestBackEdge);
                    frame.parent.absorb(frame.cycleMembers);
                }
                return result;
            }
            finally
            {
                active.remove(object);
                current = frame.parent;
            }
        }

        private String type(TypeItem item)
        {
            String identity = hash(item.eClass().getName(), item.getName(), environments(item),
                attribute(item, "nsUri"), attribute(item, "xdtoTypeName"),
                item instanceof PropertyType property ? property.getPropertyName() : List.of());
            if (!(item instanceof com._1c.g5.v8.dt.mcore.Type type))
                return identity;
            var elements = type.getCollectionElementTypes();
            Set<String> entries = new TreeSet<>();
            BslInvocationTypeRules.jsonMapEntries(item).forEach((key, values) -> entries.add(hash(key, types(values))));
            Set<String> constructors = new TreeSet<>();
            for (var constructor : type.getCtors())
                constructors.add(hash(constructor.getMinParams(), constructor.getMaxParams(),
                    parameters(constructor.getParams())));
            Set<String> events = new TreeSet<>();
            for (var event : type.getEvents())
                events.add(method(event));
            return hash(identity, type.isSysEnum(), type.isCreatedByNewOperator(), type.isIterable(),
                type.isIndexAccessible(), type.isExchangeWithServer(), node(type.getParentType()),
                elements == null ? "" : types(elements.allTypes()), node(type.getContextDef()), entries,
                constructors, events);
        }

        private String context(ContextDef context)
        {
            Set<String> properties = new TreeSet<>();
            Set<String> methods = new TreeSet<>();
            Set<String> parents = new TreeSet<>();
            context.getProperties().forEach(property -> addProperty(properties, context, property));
            context.getMethods().forEach(member -> methods.add(method(member)));
            context.getRefContextDefs().forEach(parent -> parents.add(node(parent)));
            if (context instanceof ContextDefWithRefItem withReferences)
            {
                withReferences.getRefProperties().forEach(property -> addProperty(properties, context, property));
                withReferences.getRefMethods().forEach(member -> methods.add(method(member)));
            }
            return hash("context", properties, methods, parents);
        }

        private void addProperty(Set<String> properties, ContextDef context, Property property)
        {
            String reference = reference(property);
            if (reference != null)
            {
                properties.add(reference);
                return;
            }
            Environments environments = environments(property);
            if (isEmptyDerivedProperty(property)
                && (hasTypedDuplicate(context.getProperties(), property, environments)
                    || context instanceof ContextDefWithRefItem withReferences
                        && hasTypedDuplicate(withReferences.getRefProperties(), property, environments)))
                return;
            properties.add(hash(property.getName(), environments, property.isReadable(), property.isWritable(),
                types(property.getTypes())));
        }

        private String method(AbstractMethod method)
        {
            String reference = reference(method);
            if (reference != null)
                return reference;
            Set<String> overloads = new TreeSet<>();
            for (ParamSet overload : method.getParamSet())
                overloads.add(hash(overload.getMinParams(), overload.getMaxParams(), parameters(overload.getParams())));
            Environments environments = method instanceof Environmental member ? environments(member) : null;
            return hash(method.getName(), environments, method.isRetVal(), types(method.getRetValType()),
                overloads);
        }

        private static Environments environments(Environmental member)
        {
            Environments declared = member.getEnvironments();
            if (declared != null)
                return declared;
            // EDT ищет унаследованную среду рекурсивно по контейнерам. У вычисленного типа
            // контейнеры могут образовать цикл, даже если наш обход типов распознаёт повтор узла.
            Set<EObject> visited = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
            visited.add(member);
            for (EObject owner = member.eContainer(); owner != null && visited.add(owner); owner = owner.eContainer())
                if (owner instanceof Environmental parent && parent.getEnvironments() != null)
                    return parent.getEnvironments();
            return Environments.EMPTY;
        }

        private List<String> parameters(List<Parameter> parameters)
        {
            List<String> result = new ArrayList<>(parameters.size());
            for (Parameter parameter : parameters)
                result.add(hash(parameter.getName(), parameter.isOut(), parameter.isDefaultValue(),
                    types(parameter.getType())));
            return result;
        }

        private static Object attribute(TypeItem item, String name)
        {
            var feature = item.eClass().getEStructuralFeature(name);
            return feature == null ? null : item.eGet(feature, false);
        }

        private static String reference(EObject object)
        {
            Resource resource = object.eResource();
            return object.eIsProxy() || resource != null && !ForeignModuleModel.isBslResource(resource.getURI())
                ? hash("reference", canonicalPlatformTypeUri(EcoreUtil.getURI(object))) : null;
        }

        private static String hash(Object... parts)
        {
            StringBuilder signature = new StringBuilder();
            for (Object part : parts)
            {
                String text = String.valueOf(part);
                signature.append(text.length()).append(':').append(text);
            }
            return Long.toUnsignedString(signatureHash(signature.toString()), 16);
        }
    }

    // Временная диагностика передачи возвращаемого типа по цепочке вызовов в БСП.
    static boolean traceExchangeReturn(String name)
    {
        return "СтруктураНастроекОбменаБазовая".equalsIgnoreCase(name)
            || "НастройкиТранспортаОбмена".equalsIgnoreCase(name)
            || "НастройкиТранспортаУзлаПланаОбмена".equalsIgnoreCase(name);
    }

    static void logExchangeReturn(String phase, String detail, List<?> types)
    {
        Global.tempLog("bsl-exchange-return-refresh", phase + " " + detail
            + " signature=" + (types == null ? "" : typeSignature(types)));
    }

    /**
     * Есть ли в тексте модуля «см. …» с последним сегментом из {@code names} (в нижнем регистре):
     * {@code см. Функция} или {@code см. ОбщийМодуль.Функция}.
     */
    private static boolean referencesAny(String text, java.util.Set<String> names)
    {
        if (text == null || names.isEmpty())
            return false;
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        int from = 0;
        while ((from = lower.indexOf("см.", from)) >= 0) //$NON-NLS-1$
        {
            int index = from + 3;
            while (index < lower.length() && lower.charAt(index) == ' ')
                index++;
            int start = index;
            while (index < lower.length() && (Character.isLetterOrDigit(lower.charAt(index))
                || lower.charAt(index) == '_' || lower.charAt(index) == '.'))
                index++;
            String chain = lower.substring(start, index);
            if (chain.endsWith(".")) //$NON-NLS-1$
                chain = chain.substring(0, chain.length() - 1);
            if (names.contains(chain.substring(chain.lastIndexOf('.') + 1)))
                return true;
            from = Math.max(index, from + 3);
        }
        return false;
    }

    /**
     * Готовые типы возврата функции: {@code TypesComputer.computeTypes}, затем NORMAL/LIGHT из
     * {@code getFinalReturnState} (TypesComputer может выбрать пустой LIGHT при готовом NORMAL).
     */
    static List<?> readyReturnTypes(Object computer, EObject function)
    {
        Object envs = BslDocCommentDescriptionFix.invokeCommentGetter(function, "environments"); //$NON-NLS-1$
        if (envs == null)
            return null;
        // Объединение штатного TypesComputer и всех вариантов NORMAL. TypesComputer схлопывает
        // одноимённые варианты «Структура» (дедупликация по имени и URI) и отдаёт один — без
        // структуры из вызванной функции; NORMAL без него терял поля, которые он видит (18.10:
        // «РеквизитыСЧасовымиПоясами»). Поля одноимённых вариантов потом сводит
        // mergeSameTypeDefinitions. Старый тип в LIGHT переразобранной функции снимает
        // ComfortTreeTypeSystem.dropStaleLightReturn.
        java.util.Set<Object> union = new java.util.LinkedHashSet<>();
        List<?> computed = asTypeList(Global.invoke(computer, "computeTypes", function, envs)); //$NON-NLS-1$
        if (computed != null)
            union.addAll(computed);
        try
        {
            Object collector = BslDocCommentDescriptionFix.invokeCommentGetter(function, "getFinalReturnState"); //$NON-NLS-1$
            List<?> normal = collector == null ? null : typesFromReturnProvider(collector, "NORMAL", envs); //$NON-NLS-1$
            if (normal != null)
                union.addAll(normal);
        }
        catch (Exception ignored)
        {
        }
        return union.isEmpty() ? null : new ArrayList<>(union);
    }

    /**
     * Только уже рассчитанные EDT типы возврата функции — последнее состояние NORMAL
     * {@code getFinalReturnState}, без {@code TypesComputer} и любого досчёта; {@code null} —
     * готового состояния нет. Для чужой модели под её блокировкой ({@link FunctionReturnTypes}).
     */
    static List<?> readyNormalReturnTypes(EObject function)
    {
        try
        {
            Object envs = BslDocCommentDescriptionFix.invokeCommentGetter(function, "environments"); //$NON-NLS-1$
            Object collector = BslDocCommentDescriptionFix.invokeCommentGetter(function, "getFinalReturnState"); //$NON-NLS-1$
            return envs == null || collector == null ? null : typesFromReturnProvider(collector, "NORMAL", envs); //$NON-NLS-1$
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    private static List<?> asTypeList(Object result)
    {
        return result instanceof List<?> list ? list : null;
    }

    /**
     * Типы возврата функции из {@code getFinalReturnState}: сначала NORMAL (полный
     * {@code installTypeSystem}), затем LIGHT. Обход бага TypesComputer: пустой LIGHT
     * перекрывает непустой NORMAL при {@code !isLinkedBatch}.
     */
    private static List<?> finalReturnTypes(EObject target, Object envs)
    {
        try
        {
            Object collector = BslDocCommentDescriptionFix.invokeCommentGetter(target, "getFinalReturnState"); //$NON-NLS-1$
            if (collector == null)
                return null;
            List<?> normal = typesFromReturnProvider(collector, "NORMAL", envs); //$NON-NLS-1$
            if (normal != null && !normal.isEmpty())
                return normal;
            return typesFromReturnProvider(collector, "LIGHT", envs); //$NON-NLS-1$
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    // #region agent log
    /**
     * Диагностика: полный снимок NORMAL возврата функции — каждое последнее состояние,
     * словарь его подсостояний по средам ({@code subStates}), у каждого подсостояния
     * объект, число хранимых типов ({@code typesState}), число типов после фильтра
     * ({@code getTypes}) и фильтры {@code skipTypes}/{@code allowedTypes}.
     */
    static String diagReturnStateDeep(EObject function)
    {
        StringBuilder sb = new StringBuilder("{");
        try
        {
            Object envs = BslDocCommentDescriptionFix.invokeCommentGetter(function, "environments"); //$NON-NLS-1$
            sb.append("envs=").append(envs); //$NON-NLS-1$
            if (function instanceof Method method)
            {
                sb.append(" callers=["); //$NON-NLS-1$
                for (Object caller : new ArrayList<>(method.getCallers()))
                {
                    sb.append(caller instanceof Method m ? m.getName() : String.valueOf(caller));
                    if (caller instanceof EObject eo && eo.eResource() != null && eo.eResource() != function.eResource())
                        sb.append("@OTHER:").append(eo.eResource().getURI()); //$NON-NLS-1$
                    sb.append(',');
                }
                sb.append(']');
            }
            Object collector = BslDocCommentDescriptionFix.invokeCommentGetter(function, "getFinalReturnState"); //$NON-NLS-1$
            if (collector == null)
                return sb.append(" collector=null}").toString(); //$NON-NLS-1$
            Class<?> modeClass = Class.forName(
                "com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode", true, bslClassLoader()); //$NON-NLS-1$
            @SuppressWarnings({ "unchecked", "rawtypes" })
            Object normal = Enum.valueOf((Class<Enum>)modeClass.asSubclass(Enum.class), "NORMAL"); //$NON-NLS-1$
            Object provider = Global.invoke(collector, "get", normal); //$NON-NLS-1$
            if (provider == null)
                return sb.append(" NORMAL=null}").toString(); //$NON-NLS-1$
            Object all = BslDocCommentDescriptionFix.invokeCommentGetter(provider, "getLastState"); //$NON-NLS-1$
            sb.append(" provider@").append(diagId(provider)); //$NON-NLS-1$
            if (!(all instanceof List<?> states))
                return sb.append(" lastState=").append(all).append('}').toString(); //$NON-NLS-1$
            int i = 0;
            for (Object state : states)
            {
                sb.append(" last[").append(i++).append("]=").append(diagStateBrief(state)); //$NON-NLS-1$ //$NON-NLS-2$
                Object map = diagField(state, "subStates"); //$NON-NLS-1$
                if (map instanceof java.util.Map<?, ?> subStates)
                {
                    sb.append(" subStates#").append(subStates.size()).append('{'); //$NON-NLS-1$
                    for (java.util.Map.Entry<?, ?> entry : new ArrayList<>(subStates.entrySet()))
                        sb.append(entry.getKey()).append("->").append(diagStateBrief(entry.getValue())).append("; "); //$NON-NLS-1$ //$NON-NLS-2$
                    sb.append('}');
                }
                Object picked = Global.invoke(state, "getSubStates", envs); //$NON-NLS-1$
                if (picked instanceof List<?> list)
                {
                    sb.append(" getSubStates(envs)=["); //$NON-NLS-1$
                    for (Object s : list)
                        sb.append('@').append(diagId(s)).append(' ');
                    sb.append(']');
                }
            }
        }
        catch (Throwable e)
        {
            sb.append(" ERR:").append(e); //$NON-NLS-1$
        }
        return sb.append('}').toString();
    }

    private static String diagStateBrief(Object state)
    {
        if (state == null)
            return "null"; //$NON-NLS-1$
        Object stored = diagField(state, "typesState"); //$NON-NLS-1$
        Object skip = diagField(state, "skipTypes"); //$NON-NLS-1$
        Object allowed = diagField(state, "allowedTypes"); //$NON-NLS-1$
        int visible = -1;
        try
        {
            Object types = Global.invoke(state, "getTypes"); //$NON-NLS-1$
            if (types instanceof Iterable<?> it)
            {
                visible = 0;
                for (Object ignored : it)
                    visible++;
            }
        }
        catch (Throwable ignored)
        {
        }
        StringBuilder names = new StringBuilder();
        if (stored instanceof java.util.Collection<?> c)
            for (Object t : new ArrayList<>(c))
                names.append(t instanceof TypeItem ti ? com._1c.g5.v8.dt.mcore.util.McoreUtil.getTypeName(ti) : String.valueOf(t))
                    .append(',');
        return state.getClass().getSimpleName() + "@" + diagId(state) //$NON-NLS-1$
            + "(stored=" + (stored instanceof java.util.Collection<?> c ? c.size() : -1) //$NON-NLS-1$
            + "[" + names + "] visible=" + visible //$NON-NLS-1$ //$NON-NLS-2$
            + " skip=" + skip + " allowed=" + allowed + ")"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static Object diagField(Object target, String name)
    {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass())
        {
            try
            {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            }
            catch (NoSuchFieldException e)
            {
                // выше по иерархии
            }
            catch (Throwable e)
            {
                return "ERR:" + e; //$NON-NLS-1$
            }
        }
        return "noField"; //$NON-NLS-1$
    }

    private static String diagId(Object o)
    {
        return Integer.toHexString(System.identityHashCode(o));
    }

    /** Диагностика: состояния возврата метода по режимам — {@code NORMAL=[…] LIGHT=[…]}. */
    static String describeFinalReturnState(EObject method)
    {
        if (method == null)
            return "method=null"; //$NON-NLS-1$
        StringBuilder sb = new StringBuilder();
        try
        {
            Object envs = BslDocCommentDescriptionFix.invokeCommentGetter(method, "environments"); //$NON-NLS-1$
            Object collector = BslDocCommentDescriptionFix.invokeCommentGetter(method, "getFinalReturnState"); //$NON-NLS-1$
            sb.append("envs=").append(envs).append(" collector=") //$NON-NLS-1$ //$NON-NLS-2$
                .append(collector == null ? "null" : collector.getClass().getSimpleName()); //$NON-NLS-1$
            if (collector == null)
                return sb.toString();
            for (String mode : new String[] { "NORMAL", "LIGHT" }) //$NON-NLS-1$ //$NON-NLS-2$
            {
                sb.append(' ').append(mode).append('=');
                try
                {
                    Class<?> modeClass = Class.forName(
                        "com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode", true, bslClassLoader()); //$NON-NLS-1$
                    @SuppressWarnings({ "unchecked", "rawtypes" })
                    Object modeValue = Enum.valueOf((Class<Enum>)modeClass.asSubclass(Enum.class), mode);
                    Object provider = Global.invoke(collector, "get", modeValue); //$NON-NLS-1$
                    Object last = provider == null ? null : Global.invoke(provider, "getLastState", envs); //$NON-NLS-1$
                    Object allLast = provider == null ? null
                        : BslDocCommentDescriptionFix.invokeCommentGetter(provider, "getLastState"); //$NON-NLS-1$
                    Object sub = last == null ? null : Global.invoke(last, "getSubStates", envs); //$NON-NLS-1$
                    sb.append("{provider=").append(provider == null ? "null" : provider.getClass().getSimpleName()) //$NON-NLS-1$ //$NON-NLS-2$
                        .append(" last=").append(last == null ? "null" : last.getClass().getSimpleName()) //$NON-NLS-1$ //$NON-NLS-2$
                        .append(" lastAll=").append(allLast instanceof List<?> l ? "#" + l.size() : String.valueOf(allLast)) //$NON-NLS-1$ //$NON-NLS-2$
                        .append(" sub=").append(sub instanceof List<?> l2 ? "#" + l2.size() : String.valueOf(sub)) //$NON-NLS-1$ //$NON-NLS-2$
                        .append("} "); //$NON-NLS-1$
                }
                catch (Throwable e)
                {
                    sb.append("{ERR:").append(e).append("} "); //$NON-NLS-1$ //$NON-NLS-2$
                }
                try
                {
                    List<?> types = typesFromReturnProvider(collector, mode, envs);
                    sb.append(types == null ? "null" : SmartContentAssistProcessor.ReceiverTypeLabel //$NON-NLS-1$
                        .formatTypeItems(types.stream().filter(TypeItem.class::isInstance)
                            .map(TypeItem.class::cast).toList()) + "#" + types.size()); //$NON-NLS-1$
                }
                catch (Throwable e)
                {
                    sb.append("ERR:").append(e); //$NON-NLS-1$
                }
            }
        }
        catch (Throwable e)
        {
            sb.append(" ERR:").append(e); //$NON-NLS-1$
        }
        return sb.toString();
    }
    // #endregion

    private static List<?> typesFromReturnProvider(Object collector, String modeName, Object envs)
        throws Exception
    {
        Class<?> modeClass = Class.forName(
            "com._1c.g5.v8.dt.bsl.model.typesytem.TypeSystemMode", true, bslClassLoader()); //$NON-NLS-1$
        @SuppressWarnings({ "unchecked", "rawtypes" })
        Object mode = Enum.valueOf((Class<Enum>)modeClass.asSubclass(Enum.class), modeName);
        Object provider = Global.invoke(collector, "get", mode); //$NON-NLS-1$
        if (provider == null)
            return null;
        Object last = Global.invoke(provider, "getLastState", envs); //$NON-NLS-1$
        if (last == null)
        {
            // Перегрузка без Environments (как в syncExportPropertyTypes).
            Object all = BslDocCommentDescriptionFix.invokeCommentGetter(provider, "getLastState"); //$NON-NLS-1$
            if (all instanceof List<?> states && !states.isEmpty())
            {
                List<Object> types = new ArrayList<>();
                for (Object state : states)
                {
                    Object iterable = state == null ? null : BslDocCommentDescriptionFix.invokeCommentGetter(state, "getTypes"); //$NON-NLS-1$
                    if (iterable instanceof Iterable<?> it)
                    {
                        for (Object item : it)
                        {
                            if (item instanceof TypeItem)
                                types.add(item);
                        }
                    }
                }
                return types.isEmpty() ? null : types;
            }
            return null;
        }
        // VariableTreeTypeStateWithSubStates.getSubStates(envs) — как TypesComputer._compute
        Object subStates = null;
        try
        {
            subStates = Global.invoke(last, "getSubStates", envs); //$NON-NLS-1$
        }
        catch (Throwable ignored)
        {
        }
        if (subStates instanceof List<?> list && !list.isEmpty())
        {
            List<Object> types = new ArrayList<>();
            for (Object state : list)
            {
                Object iterable = state == null ? null : BslDocCommentDescriptionFix.invokeCommentGetter(state, "getTypes"); //$NON-NLS-1$
                if (iterable instanceof Iterable<?> it)
                {
                    for (Object item : it)
                    {
                        if (item instanceof TypeItem)
                            types.add(item);
                    }
                }
            }
            if (!types.isEmpty())
                return types;
        }
        Object typesObj = BslDocCommentDescriptionFix.invokeCommentGetter(last, "getTypes"); //$NON-NLS-1$
        if (typesObj instanceof Iterable<?> it)
        {
            List<Object> types = new ArrayList<>();
            for (Object item : it)
            {
                if (item instanceof TypeItem)
                    types.add(item);
            }
            return types;
        }
        return null;
    }

    private static boolean isFunction(EObject object)
    {
        try
        {
            return Class.forName(BSL_FUNCTION, false, object.getClass().getClassLoader())
                .isInstance(object);
        }
        catch (Throwable t)
        {
            return false;
        }
    }

    /**
     * Проект по URI ресурса: {@code platform:/resource/<проект>/…} или
     * {@code bm://<проект>/…} (форма/МД в BM — authority = имя проекта).
     */
    private static IProject resolveProject(EObject object)
    {
        if (object == null)
            return null;
        Resource resource = object.eResource();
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
                // bm://Конфигурация/CommonForm.… — проект в authority
                projectName = uri.authority();
                if (projectName == null || projectName.isEmpty())
                {
                    // bm:/Конфигурация/… без authority
                    if (uri.segmentCount() >= 1)
                        projectName = uri.segment(0);
                }
            }
            if (projectName == null || projectName.isEmpty())
                return null;
            return ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
        }
        catch (Throwable t)
        {
            return null;
        }
    }

    // === Инструментализация BslCommentUtils ===

    static byte[] transformClass(byte[] classfileBuffer)
    {
        ClassReader reader = new ClassReader(classfileBuffer);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        final AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (mv == null || !PARSE_METHOD.equals(name)
                    || !descriptor.endsWith(")L" + COMMENT_INTERNAL + ";")) //$NON-NLS-1$ //$NON-NLS-2$
                    return mv;
                if (SIDE_PARSE_DESC.equals(descriptor))
                {
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && COMMENT_INTERNAL.equals(owner)
                                && ("parse".equals(method) || "parseOldFormat".equals(method)) //$NON-NLS-1$ //$NON-NLS-2$
                                && "(Ljava/util/List;Ljava/util/List;)V".equals(desc)) //$NON-NLS-1$
                            {
                                // Перед вызовом на стеке: комментарий, строки, имена параметров.
                                super.visitInsn(Opcodes.SWAP);
                                super.visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "sideCommentTypeLines", //$NON-NLS-1$
                                    "(Ljava/util/List;)Ljava/util/List;", false); //$NON-NLS-1$
                                super.visitInsn(Opcodes.SWAP);
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                                    "afterParseSideComment", AFTER_SIDE_DESC, false); //$NON-NLS-1$
                                visitTypeInsn(Opcodes.CHECKCAST, COMMENT_INTERNAL);
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (CTX_PARSE_DESC.equals(descriptor))
                {
                    // см. ОбщийМодуль.Метод → BslContextDefMethod: досчёт по исходному Method.
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                                    "afterParseContextDefMethodComment", AFTER_CTX_DESC, false); //$NON-NLS-1$
                                visitTypeInsn(Opcodes.CHECKCAST, COMMENT_INTERNAL);
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                final int methodSlot = bslMethodSlot(descriptor, (access & Opcodes.ACC_STATIC) != 0);
                if (methodSlot < 0)
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN)
                        {
                            visitVarInsn(Opcodes.ALOAD, methodSlot);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                                "afterParseTemplateComment", AFTER_PARSE_DESC, false); //$NON-NLS-1$
                            visitTypeInsn(Opcodes.CHECKCAST, COMMENT_INTERNAL);
                            touched.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    /** Слабые ключи не удерживают модель при отмене расчёта посреди оператора. */
    private static final java.util.Map<Object, java.util.Map<Object, Boolean>> ASSIGNED_COLUMNS =
        new java.util.WeakHashMap<>();

    /** Наблюдаем только присваивания результата добавления колонки, без проверки версии EDT. */
    public static void beforeColumnStatement(Object creator, Object statement)
    {
        if (statement instanceof com._1c.g5.v8.dt.bsl.model.SimpleStatement simple
                && simple.getLeft() instanceof com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess
                && simple.getRight() instanceof com._1c.g5.v8.dt.bsl.model.Invocation invocation
                && invocation.getMethodAccess() instanceof com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess access
                && access.getSource() instanceof com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess collection
                && ("Колонки".equalsIgnoreCase(collection.getName()) || "Columns".equalsIgnoreCase(collection.getName())) //$NON-NLS-1$ //$NON-NLS-2$
                && ("Добавить".equalsIgnoreCase(access.getName()) || "Add".equalsIgnoreCase(access.getName()) //$NON-NLS-1$ //$NON-NLS-2$
                    || "Вставить".equalsIgnoreCase(access.getName()) || "Insert".equalsIgnoreCase(access.getName()))) //$NON-NLS-1$ //$NON-NLS-2$
        {
            synchronized (ASSIGNED_COLUMNS)
            {
                ASSIGNED_COLUMNS.computeIfAbsent(creator, ignored -> new java.util.WeakHashMap<>())
                    .put(invocation, Boolean.FALSE);
            }
        }
    }

    /** EDT сама выполнила штатный шаг для этого же вызова в текущем операторе. */
    public static void columnExpansionProcessed(Object creator, Object invocation)
    {
        synchronized (ASSIGNED_COLUMNS)
        {
            var calls = ASSIGNED_COLUMNS.get(creator);
            if (calls == null || !calls.containsKey(invocation))
                return;
            calls.put(invocation, Boolean.TRUE);
        }
    }

    /** После всего оператора: восполняем только пропущенный EDT штатный шаг. */
    public static void afterColumnStatement(Object creator, Object statement)
    {
        if (!(statement instanceof com._1c.g5.v8.dt.bsl.model.SimpleStatement simple)
            || !(simple.getRight() instanceof com._1c.g5.v8.dt.bsl.model.Invocation))
            return;
        Boolean nativeProcessed;
        synchronized (ASSIGNED_COLUMNS)
        {
            var calls = ASSIGNED_COLUMNS.get(creator);
            nativeProcessed = calls == null ? null : calls.remove(simple.getRight());
            if (calls != null && calls.isEmpty())
                ASSIGNED_COLUMNS.remove(creator);
        }
        if (nativeProcessed == null)
            return;
        try
        {
            // Имя и параметры подтверждены CreatorTreeState.javap.txt в кэше бандла bsl-full.
            if (!nativeProcessed && !Global.invokeVoid(creator,
                "checkForExpandingStructureTypeContextDef", simple.getRight())) //$NON-NLS-1$
                throw new IllegalStateException("Column expansion method unavailable"); //$NON-NLS-1$
        }
        catch (Throwable failure)
        {
        }
    }

    /**
     * EDT bsl 28.0.1.v202605050943: setInitialStateForExplicitMethodVariable задаёт
     * Undefined только переменным из Перем. У неявной переменной ветка без присваивания
     * поэтому не имеет исходного состояния. Добавляем такое же состояние в начале метода;
     * присваивания и объединение веток дальше выполняет штатный CreatorTreeState.
     */
    public static void afterInitialVariableStates(Block block, IScope scope,
        IBslOwnerComputerService owner, TypeSystemMode mode, INode node,
        Deque<VariableTreeTypeState> states)
    {
        if (!(block instanceof Method) || block.getImplicitVariables().isEmpty())
            return;
        try
        {
            var undefined = scope.getSingleElement(QualifiedName.create("Undefined")); //$NON-NLS-1$
            if (undefined == null || !(undefined.getEObjectOrProxy() instanceof TypeItem type))
                return;
            for (var variable : block.getImplicitVariables())
            {
                var environments = TypeSystemUtil.getActualEnvironments(variable, owner);
                var provider = TypeSystemUtil.getOrInitVariableProvider(variable, mode);
                var state = provider.createTypeState(variable, environments, node.getOffset(), node);
                state.addTypes(List.of(type));
                provider.addState(state);
                states.add(state);
                state.setHasNewTypes(true);
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    /**
     * EDT bsl 28.0.1.v202605050943: {@code doInternalProcess(LabeledStatement)} только создаёт пустые состояния
     * точек входа метки, но не обрабатывает следующую за меткой инструкцию. Из-за этого первое после
     * {@code ~метка:} присваивание не получает тип из бокового комментария и не участвует в расчёте типов.
     * Вызываем штатную обработку вложенной инструкции после прохода метки — как если бы EDT её не пропускал.
     */
    public static void afterLabeledStatement(Object creator, Object statement, Object context)
    {
        if (!(statement instanceof LabeledStatement labeled) || labeled.getStatement() == null)
            return;
        Global.invokeVoid(creator, "doInternalProcess", labeled.getStatement(), context); //$NON-NLS-1$
    }

    /** Вход из графа EDT: зависимости параметров обработчиков ОписаниеОповещения. */
    public static void afterNotificationTreeStates(Object creator)
    {
        try
        {
            NotificationParameters.link(creator);
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException ignored)
        {
        }
    }

    /**
     * ИР: ОбработкаОбъект.ирКлсПолеТекстаПрограммы.ВычислитьТипПараметраМетодаМодуля,
     * ветка Оповещения: третий аргумент — последний параметр клиентского обработчика.
     * Если есть отдельный параметр результата, добавляем ему «Произвольный»:
     * конструктор не описывает тип значения, передаваемого при запуске обработчика.
     * Зависимость добавляется после построения состояний вызывающего блока, до расчёта графа.
     * Штатный processDependState (bsl 28.0.1.v202605050943, CreatorTreeState) сохраняет
     * выражение, связи с переменными/возвратами и очередь расчёта, как для прямого вызова.
     */
    private static final class NotificationParameters
    {
        static void link(Object creator)
        {
            Object rawBlock = Global.getField(creator, "block"); //$NON-NLS-1$
            if (!(rawBlock instanceof Block block)
                || Global.getField(creator, "mode") != TypeSystemMode.NORMAL) //$NON-NLS-1$
                return;
            var cancel = Global.getField(creator, "cancelIndicator"); //$NON-NLS-1$
            if (cancel instanceof org.eclipse.xtext.util.CancelIndicator indicator && indicator.isCanceled())
                return;
            Module module = org.eclipse.xtext.EcoreUtil2.getContainerOfType(block, Module.class);
            if (module == null)
                return;
            if (block instanceof Method handler && module.eResource() instanceof BslResource resource
                && resource.isOnlyMethodReparse() && resource.getReparseMethod() == handler
                && handler.isExport() && !handler.getFormalParams().isEmpty() && isClient(handler.environments()))
                restoreIncoming(creator, module, handler);
            for (OperatorStyleCreator notification : org.eclipse.xtext.EcoreUtil2.getAllContentsOfType(
                block, OperatorStyleCreator.class))
            {
                // При проходе тела модуля не дублируем вызовы из отдельных проходов методов.
                Method caller = org.eclipse.xtext.EcoreUtil2.getContainerOfType(notification, Method.class);
                if (caller != (block instanceof Method method ? method : null))
                    continue;
                String name = handlerName(notification);
                if (name == null)
                    continue;
                for (Method handler : module.allMethods())
                {
                    if (!name.equalsIgnoreCase(handler.getName()) || !handler.isExport()
                        || handler.getFormalParams().isEmpty() || !isClient(handler.environments()))
                        continue;
                    linkParameters(creator, notification, handler, false);
                }
            }
        }

        private static String handlerName(OperatorStyleCreator notification)
        {
            var type = notification.getType();
            if (type == null || !isNotificationType(type.getName(), type.getNameRu()))
                return null;
            List<Expression> args = notification.getParams();
            if (args.size() < 2 || !(args.get(0) instanceof StringLiteral literal)
                || literal.getLines().size() != 1 || !(args.get(1) instanceof StaticFeatureAccess receiver)
                || !isSelf(receiver.getName()))
                return null;
            String line = literal.getLines().get(0);
            return line == null || line.length() < 2 ? null
                : line.substring(1, line.length() - 1).replace("\"\"", "\""); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /**
         * После правки обработчика EDT создаёт его входные состояния заново, не обходя вызывающие
         * методы. Их состояния NORMAL остались рассчитанными: восстанавливаем связь с новым
         * входом и переносим текущие типы, чтобы запустить распространение по новому графу.
         */
        private static void restoreIncoming(Object creator, Module module, Method handler)
        {
            for (OperatorStyleCreator notification : org.eclipse.xtext.EcoreUtil2.getAllContentsOfType(
                module, OperatorStyleCreator.class))
            {
                if (!handler.getName().equalsIgnoreCase(handlerName(notification))
                    || org.eclipse.xtext.EcoreUtil2.getContainerOfType(notification, Method.class) == handler)
                    continue; // Собственные вызовы ниже обрабатываются обычным исходящим проходом.
                linkParameters(creator, notification, handler, true);
            }
        }

        /** Имена из platform-v8: NotifyDescription — старое, CallbackDescription — с 8.3.22. */
        private static boolean isNotificationType(String name, String nameRu)
        {
            return "NotifyDescription".equalsIgnoreCase(name) || "CallbackDescription".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                || "ОписаниеОповещения".equalsIgnoreCase(nameRu); //$NON-NLS-1$
        }

        private static boolean isSelf(String name)
        {
            return "ЭтотОбъект".equalsIgnoreCase(name) || "ЭтаФорма".equalsIgnoreCase(name) //$NON-NLS-1$ //$NON-NLS-2$
                || "ThisObject".equalsIgnoreCase(name) || "ThisForm".equalsIgnoreCase(name); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static boolean isClient(Environments environments)
        {
            return environments != null && (environments.containsAny(Environments.MNG_CLIENTS)
                || environments.contains(Environment.CLIENT));
        }

        private static void linkParameters(Object creator, OperatorStyleCreator notification,
            Method handler, boolean restore)
        {
            try
            {
                var owner = (IBslOwnerComputerService)Global.getField(creator, "ownerComputerService"); //$NON-NLS-1$
                var environments = TypeSystemUtil.getActualEnvironments(notification, owner);
                if (!isClient(environments))
                    return;
                int lastIndex = handler.getFormalParams().size() - 1;
                if (lastIndex > 0)
                    addResultType(creator, handler, environments);
                List<Expression> args = notification.getParams();
                Expression argument = args.size() > 2 ? args.get(2) : null;
                if (argument == null)
                    return;
                VariableTreeTypeState target = parameterState(handler, lastIndex, environments);
                if (target == null)
                    return;
                var dynamic = (DynamicFeatureAccessComputer)Global.getField(creator, "dynamicComputer"); //$NON-NLS-1$
                var extensions = (InvocationTypesComputerExtensionRegistry)Global.getField(creator,
                    "invTypesComputerExtension"); //$NON-NLS-1$
                List<VariableTreeTypeState> dependencies = CreatorTreeState.getAllDependState(argument,
                    dynamic, owner, extensions, TypeSystemMode.NORMAL, environments);
                boolean search = Boolean.TRUE.equals(Global.invoke(creator,
                    "needSearchFeatureDependencies", argument)); //$NON-NLS-1$
                if (!Global.invokeVoid(creator, "processDependState", target, argument, dependencies, //$NON-NLS-1$
                    search, environments))
                    throw new IllegalStateException("processDependState unavailable"); //$NON-NLS-1$
                if (restore)
                {
                    var computer = (TypesComputer)Global.getField(creator, "computerTypes"); //$NON-NLS-1$
                    List<TypeItem> types = computer.computeTypes(argument, environments);
                    // Старый источник уже обработан и не стоит в очереди. Одних рёбер недостаточно.
                    addTypesAndEnqueue(creator, target, types);
                }
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                throw canceled;
            }
            catch (RuntimeException ignored)
            {
            }
        }

        private static VariableTreeTypeState parameterState(Method handler, int index, Environments environments)
        {
            if (index >= handler.getFinalInParamState().size())
                return null;
            var provider = handler.getFinalInParamState().get(index).get(TypeSystemMode.NORMAL);
            var state = provider == null ? null : provider.getLastState(environments);
            return state instanceof VariableTreeTypeStateWithSubStates states
                ? states.getConcreteState(environments) : null;
        }

        private static void addResultType(Object creator, Method handler, Environments environments)
        {
            var scope = (IScope)Global.getField(creator, "typeScope"); //$NON-NLS-1$
            var description = scope == null ? null : scope.getSingleElement(QualifiedName.create("Arbitrary")); //$NON-NLS-1$
            var type = description == null ? null : description.getEObjectOrProxy();
            VariableTreeTypeState target = parameterState(handler, 0, environments);
            if (target != null && type instanceof TypeItem arbitrary)
                addTypesAndEnqueue(creator, target, List.of(arbitrary));
        }

        private static void addTypesAndEnqueue(Object creator, VariableTreeTypeState target, List<TypeItem> types)
        {
            target.addTypes(types);
            target.setHasNewTypes(true);
            @SuppressWarnings("unchecked")
            Deque<VariableTreeTypeState> queue =
                (Deque<VariableTreeTypeState>)Global.getField(creator, "allComputedState"); //$NON-NLS-1$
            queue.add(target);
        }
    }

    /** Дополнение штатного распознавания ТипЗнч: результат сначала сохранён в переменной (#958). */
    public static Object afterTypeOfFeature(Object original, Object expression)
    {
        if (original != null || !(expression instanceof StaticFeatureAccess access))
            return original;
        try
        {
            StaticFeatureAccess source = SavedTypeOf.source(access);
            return source == null ? original : new SavedTypeOf.PredicateAccess(access, source);
        }
        catch (RuntimeException | LinkageError failure)
        {
            return original;
        }
    }

        /**
     * CreatorTreeState из bsl 28.0.1.v202605050943 принимает StaticFeatureAccess аргумента ТипЗнч.
     * Ссылку берём из присваивания, позицию — из условия; диапазоны веток и типы создаёт сама EDT.
     * AST не меняется, расчёт/ожидание валидации не запускаются.
     */
    private static final class SavedTypeOf
    {
        /**
         * CreatorTreeState читает только getFeatureEntries и цепочку eContainer:
         * два родителя до сравнения и поиск содержащего IfStatement (проверено в JAR).
         * Представление не включается в AST и не переносит FeatureEntry из исходного дерева.
         */
        private static final class PredicateAccess extends StaticFeatureAccessImpl
        {
            private final StaticFeatureAccess source;
            private final EObject invocation;

            PredicateAccess(StaticFeatureAccess alias, StaticFeatureAccess source)
            {
                this.source = source;
                invocation = new InvocationImpl()
                {
                    @Override
                    public EObject eContainer()
                    {
                        return alias.eContainer();
                    }
                };
            }

            @Override
            public EList<FeatureEntry> getFeatureEntries()
            {
                return source.getFeatureEntries();
            }

            @Override
            public EObject eContainer()
            {
                return invocation;
            }
        }

        static StaticFeatureAccess source(StaticFeatureAccess access)
        {
            Variable alias = variable(access);
            Conditional branch = org.eclipse.xtext.EcoreUtil2.getContainerOfType(access, Conditional.class);
            if (alias == null || branch == null || !(branch.eContainer() instanceof IfStatement condition))
                return null;
            // Предикаты выполняются до входа в ветку и тоже могут изменить проверяемое значение.
            if (!pureTypeCalls(condition.getIfPart().getPredicate()))
                return null;
            for (Conditional part : condition.getElsIfParts())
            {
                if (branch == condition.getIfPart())
                    break;
                if (!pureTypeCalls(part.getPredicate()))
                    return null;
                if (part == branch)
                    break;
            }
            java.util.Set<Variable> written = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            // Проверка может быть вложена во внешние «Если»: ищем присваивание и на их уровне.
            for (Statement scope = condition; scope != null; scope = enclosingStatement(scope))
            {
                List<Statement> statements = statementsContaining(scope);
                int position = statements.indexOf(scope);
                if (position < 0)
                    return null;
                for (int index = position - 1; index >= 0; index--)
                {
                    // Не переносим сведения через развилки, циклы, препроцессор и вызовы с побочными эффектами.
                    if (!(statements.get(index) instanceof SimpleStatement assignment)
                        || !(assignment.getLeft() instanceof StaticFeatureAccess left)
                        || variable(left) == null || !pureTypeCalls(assignment.getRight()))
                        return null;
                    Variable target = variable(left);
                    if (target == alias)
                    {
                        Expression argument = typeOfArgument(assignment.getRight());
                        if (!(argument instanceof StaticFeatureAccess source))
                            return null;
                        Variable value = variable(source);
                        return value == null || value == alias || written.contains(value) ? null : source;
                    }
                    written.add(target);
                }
            }
            return null;
        }

        /**
         * Внешний оператор {@code Если}, в ветку которого вложен данный. Через цикл и {@code Попытка} наружу не
         * переходим: их тело может изменить проверяемую переменную между сохранением типа и проверкой.
         */
        private static Statement enclosingStatement(Statement statement)
        {
            EObject parent = statement.eContainer();
            if (parent instanceof Conditional part)
                return part.eContainer() instanceof IfStatement owner ? owner : null;
            if (parent instanceof IfStatement owner) // ветка «Иначе» лежит прямо в IfStatement
                return owner;
            return null;
        }

        private static Variable variable(StaticFeatureAccess access)
        {
            // Смешанные ссылки разных контекстов не дают однозначной связи с переменной.
            Variable result = null;
            for (var entry : access.getFeatureEntries())
            {
                if (!(entry.getFeature() instanceof Variable value) || result != null && result != value)
                    return null;
                result = value;
            }
            return result;
        }

        private static boolean pureTypeCalls(EObject object)
        {
            if (object == null)
                return false;
            if (object instanceof Invocation invocation && !pureTypeCall(invocation))
                return false;
            var contents = object.eAllContents();
            while (contents.hasNext())
                if (contents.next() instanceof Invocation invocation && !pureTypeCall(invocation))
                    return false;
            return true;
        }

        private static boolean pureTypeCall(Invocation invocation)
        {
            return typeOfArgument(invocation) instanceof StaticFeatureAccess
                || namedCall(invocation, "Тип", "Type") && invocation.getParams().get(0) instanceof StringLiteral; //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static Expression typeOfArgument(Expression expression)
        {
            return expression instanceof Invocation invocation && namedCall(invocation, "ТипЗнч", "TypeOf") //$NON-NLS-1$ //$NON-NLS-2$
                ? invocation.getParams().get(0) : null;
        }

        private static boolean namedCall(Invocation invocation, String russian, String english)
        {
            return invocation.getParams().size() == 1
                && invocation.getMethodAccess() instanceof StaticFeatureAccess method
                && (russian.equalsIgnoreCase(method.getName()) || english.equalsIgnoreCase(method.getName()));
        }
    }

    /**
     * В правом операнде «Или» равенство из левого операнда ложно. Используем штатное
     * исключение типа EDT. Если цепочка «Или» и есть всё условие, положительное состояние
     * переносится к началу ветки «Тогда»: иначе оно накрывало бы следующие альтернативы одним типом.
     */
    public static int beforePredicateTypeState(Object creator, Object rawFeature, Environmental environment,
        List<TypeItem> types, int offset, int branchOffset, TypeSystemMode mode)
    {
        if (offset >= branchOffset || !(rawFeature instanceof StaticFeatureAccess feature)
            || feature.eContainer() == null
            || !(feature.eContainer().eContainer() instanceof BinaryExpression comparison)
            || comparison.getOperation() != BinaryOperation.EQ
            || !(comparison.eContainer() instanceof BinaryExpression firstOr)
            || firstOr.getOperation() != BinaryOperation.OR || firstOr.getLeft() != comparison)
            return offset;

        BinaryExpression predicate = firstOr;
        while (predicate.eContainer() instanceof BinaryExpression outer
            && outer.getOperation() == BinaryOperation.OR && outer.getLeft() == predicate)
            predicate = outer;
        boolean wholePredicate = predicate.eContainer() instanceof Conditional conditional
            && conditional.getPredicate() == predicate && conditional.eContainer() instanceof IfStatement;

        try
        {
            INode right = firstOr.getRight() == null ? null : NodeModelUtils.findActualNodeFor(firstOr.getRight());
            INode before = wholePredicate
                ? NodeModelUtils.findActualNodeFor((IfStatement)predicate.eContainer().eContainer()) : null;
            if (right == null || right.getOffset() <= offset || right.getOffset() >= branchOffset)
                return offset;
            if (wholePredicate && before == null)
                return offset;
            java.util.Set<String> excluded = new java.util.HashSet<>();
            for (TypeItem item : types)
            {
                String name = McoreUtil.getTypeName(item);
                if (name != null && !name.isEmpty())
                    excluded.add(name);
            }
            Object found = Global.invoke(CreatorTreeState.class, "getVariableByFeature", feature,
                environment.environments());
            if (excluded.isEmpty() || !(found instanceof List<?> variables) || variables.isEmpty())
                return offset;

            int rightOffset = right.getOffset();
            int sourceOffset = wholePredicate ? before.getTotalOffset() - 1 : Math.max(0, offset - 1);
            boolean applied = true;
            for (Object candidate : variables)
            {
                VariableTypeStateProvider provider = TypeSystemUtil.getOrInitVariableProvider((Variable)candidate, mode);
                applied &= Global.invokeVoid(creator, "createSkipTypesByPredicate", sourceOffset,
                    rightOffset, rightOffset, excluded, provider);
            }
            return applied && wholePredicate ? branchOffset : offset;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return offset;
        }
    }

    /**
     * {@code ТипЗнч(Х) <> Тип("…") И …} исключает тип и в правой части «И», не только в ветке «Тогда».
     * Иначе обращение к свойству в том же условии всё ещё видит исключённый тип (#1157).
     * Если до проверки тип уже был сужен списком допустимых, исключение вычитается из этого списка:
     * штатный пропуск затирает список и возвращает сырой набор.
     * <p>Слот 4 — переменная цикла {@code createTypesByPredicates} в bsl 28.0.1
     * ({@code PredicateTypeInformation}). Чужой объект метод не трогает.
     */
    public static void excludeInequalityOnAndRight(Object predicate, Object creator)
    {
        try
        {
            Object rawFeature = Global.invoke(predicate, "getFeatureAccess"); //$NON-NLS-1$
            if (!(rawFeature instanceof StaticFeatureAccess feature) || feature.eContainer() == null
                || !(feature.eContainer().eContainer() instanceof BinaryExpression comparison)
                || comparison.getOperation() != BinaryOperation.NE)
                return;
            Expression right = inequalityAndRight(comparison);
            INode rightNode = right == null ? null : NodeModelUtils.findActualNodeFor(right);
            String typeId = Global.getField(predicate, "typeId") instanceof String name ? name : null; //$NON-NLS-1$
            Environmental environment = org.eclipse.xtext.EcoreUtil2.getContainerOfType(feature, Environmental.class);
            Object mode = Global.getField(creator, "mode"); //$NON-NLS-1$
            if (rightNode == null || typeId == null || typeId.isEmpty() || environment == null
                || !(mode instanceof TypeSystemMode))
                return;
            Object found = Global.invoke(CreatorTreeState.class, "getVariableByFeature", feature, //$NON-NLS-1$
                environment.environments());
            if (!(found instanceof List<?> variables))
                return;
            int rightOffset = rightNode.getOffset();
            // Состояние непосредственно перед правой частью уже содержит сужение внешней ветки.
            // Копировать от начала «Если» нельзя: оно стоит раньше состояния ветки.
            int sourceOffset = Math.max(0, rightOffset - 1);
            for (Object candidate : variables)
            {
                if (!(candidate instanceof Variable variable))
                    continue;
                VariableTypeStateProvider provider = TypeSystemUtil.getOrInitVariableProvider(variable,
                    (TypeSystemMode)mode);
                java.util.Map<Object, java.util.Set<String>> allowed = allowedNames(provider, sourceOffset);
                Global.invokeVoid(creator, "createSkipTypesByPredicate", sourceOffset, //$NON-NLS-1$
                    Integer.valueOf(rightOffset), Integer.valueOf(rightOffset), java.util.Set.of(typeId), provider);
                keepAllowed(provider, rightOffset, typeId, allowed);
            }
        }
        catch (RuntimeException | LinkageError failure)
        {
        }
    }

    /** Правая часть ближайшего «И», слева от которого уже известно неравенство типа. */
    private static Expression inequalityAndRight(EObject comparison)
    {
        EObject node = comparison;
        while (node.eContainer() instanceof BinaryExpression parent && parent.getOperation() == BinaryOperation.AND)
        {
            if (parent.getLeft() == node)
                return parent.getRight();
            if (parent.getRight() != node)
                return null;
            node = parent;
        }
        return null;
    }

    private static java.util.Map<Object, java.util.Set<String>> allowedNames(VariableTypeStateProvider provider,
        int offset)
    {
        java.util.Map<Object, java.util.Set<String>> names = new java.util.IdentityHashMap<>();
        Object nearest = provider.getNearestByOffset(offset);
        if (!(nearest instanceof List<?> states))
            return names;
        for (Object state : states)
        {
            if (!(state instanceof VariableTypeState typed))
                continue;
            java.util.Set<String> allowed = new java.util.LinkedHashSet<>();
            Object values = Global.getField(state, "allowedTypes"); //$NON-NLS-1$
            if (values instanceof java.util.Collection<?> collection)
                for (Object value : collection)
                    if (value instanceof String name && !name.isEmpty())
                        allowed.add(name);
            if (!allowed.isEmpty() && typed.getEnvironments() != null)
                names.put(typed.getEnvironments(), allowed);
        }
        return names;
    }

    private static void keepAllowed(VariableTypeStateProvider provider, int offset, String excluded,
        java.util.Map<Object, java.util.Set<String>> allowedByEnvironment)
    {
        Object nearest = provider.getNearestByOffset(offset);
        if (!(nearest instanceof List<?> states))
            return;
        for (Object state : states)
        {
            if (!(state instanceof VariableTreeTypeState tree) || tree.getEnvironments() == null)
                continue;
            int absolute = tree.getOffset() + tree.getBlockOffset();
            if (absolute != offset)
                continue;
            java.util.Set<String> allowed = allowedByEnvironment.get(tree.getEnvironments());
            if (allowed == null || allowed.isEmpty())
                continue;
            java.util.Set<String> kept = new java.util.LinkedHashSet<>(allowed);
            kept.remove(excluded);
            if (kept.isEmpty())
                continue;
            Object skip = Global.getField(tree, "skipTypes"); //$NON-NLS-1$
            if (skip instanceof java.util.Set<?> names)
                names.clear();
            tree.addAllowedTypes(kept);
        }
    }

    /** После раннего возврата ложны все альтернативы условия «Или» (#1219). */
    public static void narrowAfterNegativeTypeReturn(IfStatement statement, Object creator)
    {
        Conditional branch = statement.getIfPart();
        if (branch == null || !statement.getElsIfParts().isEmpty() || !statement.getElseStatements().isEmpty()
            || !(branch.getPredicate() instanceof BinaryExpression condition)
            || condition.getOperation() != BinaryOperation.NE && condition.getOperation() != BinaryOperation.OR)
            return;

        List<Statement> statements = branch.getStatements();
        int last = statements.size() - 1;
        // Точка с запятой после «Возврат» представлена отдельным EmptyStatement.
        while (last >= 0 && statements.get(last) instanceof EmptyStatement)
            last--;
        if (last < 0 || !(statements.get(last) instanceof ReturnStatement))
            return;

        List<BinaryExpression> comparisons = new ArrayList<>();
        collectNegativeTypeAlternatives(condition, comparisons);
        if (comparisons.isEmpty()
            || !org.eclipse.xtext.EcoreUtil2.getAllContentsOfType(branch, GotoStatement.class).isEmpty())
            return;
        // Другая альтернатива может изменить переменную, проверенную левее.
        if (condition.getOperation() == BinaryOperation.OR && !SavedTypeOf.pureTypeCalls(condition))
            return;
        java.util.Set<List<?>> narrowed = new java.util.HashSet<>();
        for (BinaryExpression comparison : comparisons)
            narrowAfterTypeAlternative(statement, creator, comparison, narrowed);
    }

    private static void collectNegativeTypeAlternatives(Expression expression, List<BinaryExpression> comparisons)
    {
        if (!(expression instanceof BinaryExpression binary))
            return;
        if (binary.getOperation() == BinaryOperation.NE)
            comparisons.add(binary);
        else if (binary.getOperation() == BinaryOperation.OR)
        {
            collectNegativeTypeAlternatives(binary.getLeft(), comparisons);
            collectNegativeTypeAlternatives(binary.getRight(), comparisons);
        }
    }

    private static void narrowAfterTypeAlternative(IfStatement statement, Object creator, BinaryExpression comparison,
        java.util.Set<List<?>> narrowed)
    {
        try
        {
            Object found = Global.invoke(creator, "createPredicatesInformation", List.of(comparison)); //$NON-NLS-1$
            if (!(found instanceof List<?> predicates) || predicates.size() != 1)
                return;

            Object predicate = predicates.get(0);
            if (!(Global.invoke(predicate, "getTypeName") instanceof String name) //$NON-NLS-1$
                || !(Global.getField(creator, "typeScope") instanceof IScope scope)) //$NON-NLS-1$
                return;
            var description = scope.getSingleElement(QualifiedName.create(name.split("\\."))); //$NON-NLS-1$
            if (description == null || !(description.getEObjectOrProxy() instanceof TypeItem type))
                return;

            INode node = NodeModelUtils.findActualNodeFor(statement);
            Environmental environment = org.eclipse.xtext.EcoreUtil2.getContainerOfType(statement, Environmental.class);
            if (node == null || environment == null)
                return;
            // Штатное слияние записано в getTotalEndOffset() - 1. Новое состояние начинается после него.
            int offset = node.getTotalEndOffset();
            if (!(Global.invoke(predicate, "getFeatureAccess") instanceof StaticFeatureAccess feature)) //$NON-NLS-1$
                return;
            Object targets = Global.invoke(CreatorTreeState.class, "getVariableByFeature", feature, //$NON-NLS-1$
                environment.environments());
            if (!(targets instanceof List<?> variables) || variables.isEmpty() || !narrowed.add(variables))
                return;
            Global.invokeVoid(creator, "createTypeStateByPredicate", environment, predicate, //$NON-NLS-1$
                List.of(type), offset, offset);
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
        }
    }

    /** Даёт штатному исключению типов границу последней ветки «ИначеЕсли» без «Иначе» (#1195). */
    public static List<Integer> lastElseIfTypeRange(IfStatement statement, List<Integer> positions,
        List<?> predicates)
    {
        var elseIfParts = statement.getElsIfParts();
        if (predicates.isEmpty() || elseIfParts.isEmpty() || !statement.getElseStatements().isEmpty()
            || positions.size() != elseIfParts.size() + 1
            || elseIfParts.get(elseIfParts.size() - 1).getStatements().isEmpty())
            return positions;

        INode node = NodeModelUtils.findActualNodeFor(statement);
        int lastStart = positions.get(positions.size() - 1);
        int end = node == null ? lastStart : node.getTotalEndOffset() - 1;
        if (end <= lastStart + 1)
            return positions;

        // Только для skipTypesByPredicates: следующий элемент даёт конец диапазона (offset - 1).
        List<Integer> positionsWithEnd = new ArrayList<>(positions);
        positionsWithEnd.add(end);
        return positionsWithEnd;
    }

    /** Сохраняет штатный расчёт выходного параметра для платформенного метода структуры. */
    public static boolean ignoreStructurePropertyOutput(boolean ignore,
        com._1c.g5.v8.dt.mcore.Method method, List<Expression> args, Environments environments,
        int index, TypesComputer computer)
    {
        if (!ignore || !StructurePropertyOutput.matches(method, args, index))
            return ignore;
        try
        {
            return !StructurePropertyOutput.isStructureMethod(method, args, environments, computer);
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return ignore;
        }
    }

    /** Тип известного ключа берём из контекста структуры, иначе оставляем тип платформенного параметра. */
    public static List<TypeItem> structurePropertyOutputTypes(List<TypeItem> declared,
        com._1c.g5.v8.dt.mcore.Method method, List<Expression> args, Environments environments,
        int index, TypesComputer computer)
    {
        if (!StructurePropertyOutput.matches(method, args, index))
            return declared;

        try
        {
            if (args.get(0) instanceof StringLiteral literal
                && StructurePropertyOutput.isStructureMethod(method, args, environments, computer))
            {
                List<TypeItem> values = StructurePropertyOutput.keyTypes(args, environments, computer, literal);
                if (!values.isEmpty())
                    return values;
            }
            return declared;
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return declared;
        }
    }

    private static final class StructurePropertyOutput
    {
        static boolean matches(com._1c.g5.v8.dt.mcore.Method method, List<Expression> args, int index)
        {
            return index == 1 && args.size() == 2 && args.get(1) instanceof StaticFeatureAccess output
                && output.eContainer() instanceof Invocation call
                && call.getMethodAccess() instanceof DynamicFeatureAccess access
                && ("Свойство".equalsIgnoreCase(access.getName()) || "Property".equalsIgnoreCase(access.getName()))
                && !(method instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMethod);
        }

        static boolean isStructureMethod(com._1c.g5.v8.dt.mcore.Method method, List<Expression> args,
            Environments environments, TypesComputer computer)
        {
            for (EObject owner = method.eContainer(); owner != null; owner = owner.eContainer())
                if (owner instanceof TypeItem type)
                    return isStructure(type);
            List<TypeItem> receivers = receiverTypes(args, environments, computer);
            return !receivers.isEmpty() && receivers.stream().allMatch(StructurePropertyOutput::isStructure);
        }

        private static boolean isStructure(TypeItem type)
        {
            String name = McoreUtil.getTypeName(type);
            return "Structure".equals(name) || "FixedStructure".equals(name);
        }

        private static List<TypeItem> receiverTypes(List<Expression> args, Environments environments,
            TypesComputer computer)
        {
            Invocation call = (Invocation)args.get(1).eContainer();
            DynamicFeatureAccess access = (DynamicFeatureAccess)call.getMethodAccess();
            return access.getSource() == null ? List.of() : computer.computeTypes(access.getSource(), environments);
        }

        static List<TypeItem> keyTypes(List<Expression> args, Environments environments,
            TypesComputer computer, StringLiteral literal)
        {
            String key = new DefaultStringLiteralTextProvider(literal).getText();
            if (key == null || key.isEmpty())
                return List.of();

            var result = new java.util.LinkedHashSet<TypeItem>();
            for (TypeItem item : receiverTypes(args, environments, computer))
            {
                if (item == null || !isStructure(item))
                    return List.of();
                EObject resolved = item.eIsProxy() ? EcoreUtil.resolve(item, literal) : item;
                if (!(resolved instanceof com._1c.g5.v8.dt.mcore.Type type) || type.eIsProxy()
                    || type.getContextDef() == null)
                    return List.of();
                var property = type.getContextDef().allProperties().stream()
                    .filter(candidate -> key.equalsIgnoreCase(candidate.getName())
                        || key.equalsIgnoreCase(candidate.getNameRu()))
                    .findFirst().orElse(null);
                if (property == null || property.getTypes().isEmpty())
                    return List.of();
                result.addAll(property.getTypes());
            }
            return List.copyOf(result);
        }
    }

    /**
     * Инструментализация {@code CreatorTreeState}: начальные состояния неявных переменных; в хвост
     * {@code isReplaceTypesByDocumentationComment} добавляется наш ответ, который умеет
     * отменить замещение при знаке {@code ^} в боковом комментарии.
     * В обработке SimpleStatement наблюдаем штатное расширение колонок и восполняем пропуск.
     *
     * @return изменённый класс либо {@code null}, если вставки не было
     */
    static byte[] transformCreatorClass(byte[] classfileBuffer)
    {
        ClassReader reader = new ClassReader(classfileBuffer);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        final AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                String creator = TARGET_CREATOR.replace('.', '/');
                String predicateInfo = creator + "$PredicateTypeInformation";
                String platformMethod = "Lcom/_1c/g5/v8/dt/mcore/Method;";
                String environments = "Lcom/_1c/g5/v8/dt/mcore/util/Environments;";
                if (mv != null && "createStateForVariableFromParam".equals(name)
                    && ("(" + platformMethod + "Ljava/util/List;" + environments + "I)V").equals(descriptor))
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            boolean ignore = opcode == Opcodes.INVOKEVIRTUAL && "isIgnoreOutState".equals(method)
                                && "()Z".equals(desc)
                                && "com/_1c/g5/v8/dt/bsl/typesystem/TypeSystemProperties".equals(owner);
                            boolean types = opcode == Opcodes.INVOKEVIRTUAL && "getMethodParamType".equals(method)
                                && ("(" + platformMethod + "Lcom/_1c/g5/v8/dt/mcore/ParamSet;I)Ljava/util/List;").equals(desc)
                                && "com/_1c/g5/v8/dt/bsl/typesystem/ExportMethodTypeProvider".equals(owner);
                            if (!ignore && !types)
                                return;
                            String computer = "Lcom/_1c/g5/v8/dt/bsl/resource/TypesComputer;";
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 2);
                            visitVarInsn(Opcodes.ALOAD, 3);
                            // Индекс параметра в слоте 6 в проверенных версиях CreatorTreeState.
                            visitVarInsn(Opcodes.ILOAD, 6);
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitFieldInsn(Opcodes.GETFIELD, creator, "computerTypes", computer);
                            String result = ignore ? "Z" : "Ljava/util/List;";
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                                ignore ? "ignoreStructurePropertyOutput" : "structurePropertyOutputTypes",
                                "(" + result + platformMethod + "Ljava/util/List;" + environments + "I" + computer
                                    + ")" + result, false);
                            touched.set(true);
                        }
                    };
                if (mv != null && "createTypeStateByPredicate".equals(name)
                    && ("(Lcom/_1c/g5/v8/dt/mcore/Environmental;L" + predicateInfo
                        + ";Ljava/util/List;II)V").equals(descriptor))
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitVarInsn(Opcodes.ALOAD, 2);
                            visitMethodInsn(Opcodes.INVOKEVIRTUAL, predicateInfo, "getFeatureAccess",
                                "()Lcom/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess;", false);
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 3);
                            visitVarInsn(Opcodes.ILOAD, 4);
                            visitVarInsn(Opcodes.ILOAD, 5);
                            visitVarInsn(Opcodes.ALOAD, 0);
                            String mode = "Lcom/_1c/g5/v8/dt/bsl/model/typesytem/TypeSystemMode;";
                            visitFieldInsn(Opcodes.GETFIELD, creator, "mode", mode);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "beforePredicateTypeState",
                                "(Ljava/lang/Object;Ljava/lang/Object;Lcom/_1c/g5/v8/dt/mcore/Environmental;"
                                    + "Ljava/util/List;II" + mode + ")I", false);
                            visitVarInsn(Opcodes.ISTORE, 4);
                            touched.set(true);
                        }
                    };
                if (mv != null && "createTypesByPredicates".equals(name) //$NON-NLS-1$
                    && "(Ljava/util/List;Ljava/util/List;Lcom/_1c/g5/v8/dt/mcore/Environmental;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKEVIRTUAL && "createSkipTypesByPredicate".equals(method) //$NON-NLS-1$
                                && "(ILjava/lang/Integer;Ljava/lang/Integer;Ljava/util/Set;Lcom/_1c/g5/v8/dt/bsl/model/typesytem/VariableTypeStateProvider;)V".equals(desc)) //$NON-NLS-1$
                            {
                                visitVarInsn(Opcodes.ALOAD, 4);
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "excludeInequalityOnAndRight", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }
                    };
                if (mv != null && "doInternalProcess".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/v8/dt/bsl/model/IfStatement;Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            if (!creator.equals(owner) || !"computeVariableStateInTreeStatement".equals(method)) //$NON-NLS-1$
                                return;
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "narrowAfterNegativeTypeReturn", //$NON-NLS-1$
                                "(Lcom/_1c/g5/v8/dt/bsl/model/IfStatement;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                            touched.set(true);
                        }
                    };
                if (mv != null && "skipTypesByPredicates".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/v8/dt/bsl/model/IfStatement;Ljava/util/List;Ljava/util/List;Lcom/_1c/g5/v8/dt/mcore/Environmental;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 2);
                            visitVarInsn(Opcodes.ALOAD, 3);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "lastElseIfTypeRange", //$NON-NLS-1$
                                "(Lcom/_1c/g5/v8/dt/bsl/model/IfStatement;Ljava/util/List;Ljava/util/List;)Ljava/util/List;", //$NON-NLS-1$
                                false);
                            visitVarInsn(Opcodes.ASTORE, 2);
                            touched.set(true);
                        }
                    };
                if (mv != null && "computeVariableStateInTreeStatement".equals(name)
                    && ("(Lcom/_1c/g5/v8/dt/bsl/typesystem/util/TypeSystemUtil$TreeStatementPosition;"
                        + "Ljava/util/Set;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)V").equals(descriptor))
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method,
                            String desc, boolean isInterface)
                        {
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                            if (opcode != Opcodes.INVOKEVIRTUAL || !"getLastStateBetween".equals(method)
                                || !"com/_1c/g5/v8/dt/bsl/model/typesytem/VariableTypeStateProvider".equals(owner)
                                || !"(Lcom/_1c/g5/v8/dt/mcore/util/Environments;II)Ljava/util/List;".equals(desc))
                                return;
                        }
                    };
                if (mv != null && "getFeatureAccessFromTypeOfMethod".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/v8/dt/bsl/model/Expression;)Lcom/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess;".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.ARETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "afterTypeOfFeature", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$
                                visitTypeInsn(Opcodes.CHECKCAST, "com/_1c/g5/v8/dt/bsl/model/StaticFeatureAccess"); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv != null && "processDependState".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/v8/dt/bsl/model/typesytem/VariableTreeTypeState;Lcom/_1c/g5/v8/dt/bsl/model/Expression;Ljava/util/List;ZLcom/_1c/g5/v8/dt/mcore/util/Environments;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 2);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "probeDepend", //$NON-NLS-1$
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                            org.objectweb.asm.Label proceed = new org.objectweb.asm.Label();
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 2);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "skipReturnDepend", //$NON-NLS-1$
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z", false); //$NON-NLS-1$
                            visitJumpInsn(Opcodes.IFEQ, proceed);
                            super.visitInsn(Opcodes.RETURN);
                            visitLabel(proceed);
                            visitFrame(Opcodes.F_SAME, 0, null, 0, null);
                            touched.set(true);
                        }
                    };
                if (mv != null && "doInternalProcess".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/v8/dt/bsl/model/ForEachStatement;Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "probeForEach", //$NON-NLS-1$
                                    "(Ljava/lang/Object;)V", false); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv != null && "doInternalProcess".equals(name) //$NON-NLS-1$
                    && "(Lcom/_1c/g5/v8/dt/bsl/model/Statement;Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitVarInsn(Opcodes.ALOAD, 2);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "afterLabeledStatement", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv != null && "doProcess".equals(name) //$NON-NLS-1$
                    && "(Lcom/e1c/g5/dt/core/api/platform/BmOperationContext;)V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "afterNotificationTreeStates", //$NON-NLS-1$
                                    "(Ljava/lang/Object;)V", false); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv != null && "setInitialStateForExplicitMethodVariable".equals(name) //$NON-NLS-1$
                    && "()V".equals(descriptor)) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                String[] fields = { "block", "typeScope", "ownerComputerService", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                    "mode", "blockNode", "allComputedState" }; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                String[] types = { "Lcom/_1c/g5/v8/dt/bsl/model/Block;", //$NON-NLS-1$
                                    "Lorg/eclipse/xtext/scoping/IScope;", //$NON-NLS-1$
                                    "Lcom/_1c/g5/v8/dt/bsl/model/resource/owner/IBslOwnerComputerService;", //$NON-NLS-1$
                                    "Lcom/_1c/g5/v8/dt/bsl/model/typesytem/TypeSystemMode;", //$NON-NLS-1$
                                    "Lorg/eclipse/xtext/nodemodel/INode;", "Ljava/util/Deque;" }; //$NON-NLS-1$ //$NON-NLS-2$
                                for (int i = 0; i < fields.length; i++)
                                {
                                    visitVarInsn(Opcodes.ALOAD, 0);
                                    visitFieldInsn(Opcodes.GETFIELD, creator, fields[i], types[i]);
                                }
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "afterInitialVariableStates", //$NON-NLS-1$
                                    "(" + String.join("", types) + ")V", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv != null && "doInternalProcess".equals(name) //$NON-NLS-1$
                    && descriptor.startsWith("(Lcom/_1c/g5/v8/dt/bsl/model/SimpleStatement;") //$NON-NLS-1$
                    && descriptor.endsWith(")V")) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitCode()
                        {
                            super.visitCode();
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "beforeColumnStatement", //$NON-NLS-1$
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                        }

                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "afterColumnStatement", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv != null && "checkForExpandingStructureTypeContextDef".equals(name) //$NON-NLS-1$
                    && descriptor.equals("(Lcom/_1c/g5/v8/dt/bsl/model/Invocation;)V")) //$NON-NLS-1$
                    return new MethodVisitor(Opcodes.ASM9, mv)
                    {
                        @Override
                        public void visitInsn(int opcode)
                        {
                            if (opcode == Opcodes.RETURN)
                            {
                                visitVarInsn(Opcodes.ALOAD, 0);
                                visitVarInsn(Opcodes.ALOAD, 1);
                                visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "columnExpansionProcessed", //$NON-NLS-1$
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V", false); //$NON-NLS-1$
                                touched.set(true);
                            }
                            super.visitInsn(opcode);
                        }
                    };
                if (mv == null || (access & Opcodes.ACC_STATIC) != 0
                    || !REPLACE_METHOD.equals(name) || !REPLACE_DESC.equals(descriptor))
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.IRETURN)
                        {
                            visitVarInsn(Opcodes.ALOAD, 1);
                            visitVarInsn(Opcodes.ALOAD, 2);
                            visitVarInsn(Opcodes.ALOAD, 0);
                            visitFieldInsn(Opcodes.GETFIELD, creator, "mode", TYPE_SYSTEM_MODE_DESC); //$NON-NLS-1$
                            visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL,
                                "afterIsReplaceTypes", AFTER_REPLACE_DESC, false); //$NON-NLS-1$
                            touched.set(true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    /**
     * Номер локальной переменной с {@code com._1c.g5.v8.dt.bsl.model.Method}.
     * Перегрузка по списку строк без метода пропускается; {@code BslContextDefMethod}
     * обрабатывается отдельно ({@link #afterParseContextDefMethodComment}).
     *
     * @return номер слота либо -1
     */
    private static int bslMethodSlot(String descriptor, boolean isStatic)
    {
        Type[] args = Type.getArgumentTypes(descriptor);
        int slot = isStatic ? 0 : 1;
        for (Type arg : args)
        {
            if (BSL_METHOD_DESC.equals(arg.getClassName()))
                return slot;
            slot += arg.getSize();
        }
        return -1;
    }

    /**
     * Окружение для привязки имён и расчёта типов любых выражений в некомпилируемой ветке-подсказке
     * {@code #Если Сервер И Не Сервер Тогда} (#999): берётся окружение кода вокруг директивы.
     */
    public static Environments typeHintEnvironments(EObject expression, Environments original)
    {
        if (original == null || !original.isEmpty())
            return original;

        for (EObject owner = expression; owner != null && !(owner instanceof Block); owner = owner.eContainer())
        {
            if (!(owner instanceof PreprocessorConditional))
                continue;
            if (!(owner instanceof PreprocessorIfConditional branch)
                || !(branch.eContainer() instanceof IfPreprocessor directive) || directive.getIfPart() != branch
                || !directive.getElsIfParts().isEmpty() || directive.getElseElement() != null
                || !isServerTypeHint(branch.getPredicate()))
                return original;

            for (EObject outer = directive.eContainer(); outer != null; outer = outer.eContainer())
                if (outer instanceof Environmental environmental)
                    return environmental.environments();
            return original;
        }
        return original;
    }

    private static boolean isServerTypeHint(PreprocessorExpression predicate)
    {
        return unbracket(predicate) instanceof BinaryPreprocessorExpression binary
            && binary.getOperation() == BinaryOperation.AND
            && (isServerLiteral(binary.getLeft()) && isNotServerLiteral(binary.getRight())
                || isServerLiteral(binary.getRight()) && isNotServerLiteral(binary.getLeft()));
    }

    private static boolean isNotServerLiteral(PreprocessorExpression expression)
    {
        return unbracket(expression) instanceof UnaryPreprocessorExpression unary
            && unary.getOperation() == UnaryOperation.NOT && isServerLiteral(unary.getOperand());
    }

    private static boolean isServerLiteral(PreprocessorExpression expression)
    {
        return unbracket(expression) instanceof PreprocessorLiteralExpression literal
            && literal.getTypeLiteral() == PreprocessorLiteralExpressionType.SERVER;
    }

    private static PreprocessorExpression unbracket(PreprocessorExpression expression)
    {
        while (expression instanceof BracketPreprocessorExpression bracket)
            expression = bracket.getOperand();
        return expression;
    }

    private static final class ParseWeavingHook implements WeavingHook
    {
        private static final String INSTALLER =
            "com._1c.g5.v8.dt.bsl.resource.BslDerivedStateComputer$StaticFeatureAccessInstaller"; //$NON-NLS-1$
        private static final String RESOLVER =
            "com._1c.g5.v8.dt.bsl.resource.BslResource$StaticFeatureAccessResolver"; //$NON-NLS-1$
        private static final String ENV = "Lcom/_1c/g5/v8/dt/mcore/util/Environments;"; //$NON-NLS-1$
        private static final String OBJECT = "Lorg/eclipse/emf/ecore/EObject;"; //$NON-NLS-1$
        private static final String TYPE_UTIL = "com/_1c/g5/v8/dt/bsl/typesystem/util/TypeSystemUtil"; //$NON-NLS-1$

        /** Привязка имён и состояния присвоения используют то же окружение, что TypesComputer. */
        private static byte[] transformTypeHintEnvironments(String className, byte[] bytes)
        {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            int[] sites = { 0 };
            reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
            {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                    String signature, String[] exceptions)
                {
                    MethodVisitor delegate = super.visitMethod(access, name, descriptor, signature, exceptions);
                    boolean selected = switch (className)
                    {
                        case INSTALLER -> "installFeatureEntries".equals(name) || "installImplicitVariable".equals(name); //$NON-NLS-1$ //$NON-NLS-2$
                        case RESOLVER -> "computeNotCoverageEnvs".equals(name); //$NON-NLS-1$
                        case TARGET_CREATOR -> "doInternalProcessAssignedOperator".equals(name); //$NON-NLS-1$
                        default -> false;
                    };
                    if (delegate == null || !selected)
                        return delegate;
                    return new MethodVisitor(Opcodes.ASM9, delegate)
                    {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String method, String desc,
                            boolean isInterface)
                        {
                            if (opcode == Opcodes.INVOKESTATIC && TYPE_UTIL.equals(owner)
                                && "getActualEnvironments".equals(method) //$NON-NLS-1$
                                && ("(" + OBJECT + "Lcom/_1c/g5/v8/dt/bsl/model/resource/owner/IBslOwnerComputerService;)" //$NON-NLS-1$ //$NON-NLS-2$
                                    + ENV).equals(desc))
                            {
                                // Сохраняем объект вызова рядом со штатным результатом.
                                super.visitInsn(Opcodes.DUP2);
                                super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                                super.visitInsn(Opcodes.SWAP);
                                super.visitInsn(Opcodes.POP);
                                adjustEnvironment();
                                return;
                            }
                            super.visitMethodInsn(opcode, owner, method, desc, isInterface);
                        }

                        private void adjustEnvironment()
                        {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, SELF_INTERNAL, "typeHintEnvironments", //$NON-NLS-1$
                                "(" + OBJECT + ENV + ")" + ENV, false); //$NON-NLS-1$ //$NON-NLS-2$
                            sites[0]++;
                        }
                    };
                }
            }, 0);
            int expected = INSTALLER.equals(className) || TARGET_CREATOR.equals(className) ? 2 : 1;
            return sites[0] == expected ? writer.toByteArray() : bytes;
        }

        @Override
        public void weave(WovenClass wovenClass)
        {
            if (wovenClass.getState() != WovenClass.TRANSFORMING)
                return;
            String className = wovenClass.getClassName();
            if (INSTALLER.equals(className) || RESOLVER.equals(className))
            {
                try
                {
                    byte[] original = wovenClass.getBytes();
                    byte[] transformed = transformTypeHintEnvironments(className, original);
                    if (transformed != original)
                    {
                        wovenClass.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                        wovenClass.setBytes(transformed);
                    }
                }
                catch (RuntimeException | LinkageError ignored)
                {
                    // Несовместимая версия EDT сохраняет штатный код класса.
                }
                return;
            }
            if (TARGET_CREATOR.equals(wovenClass.getClassName()))
            {
                weaveCreator(wovenClass);
                return;
            }
            if (!TARGET_UTILS.equals(wovenClass.getClassName()))
                return;
            try
            {
                byte[] transformed = transformClass(wovenClass.getBytes());
                if (transformed != null)
                {
                    // Вплетённый код зовёт наш класс напрямую, а бандл EDT пакет tormozit
                    // не видит — без динамического импорта получаем NoClassDefFoundError
                    // tormozit/BslDocCommentComputedTypes при первом же разборе комментария.
                    // Пакет экспортируется в MANIFEST.MF ровно для этого.
                    wovenClass.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                    wovenClass.setBytes(transformed);
                }
            }
            catch (Throwable t)
            {
            }
        }

        private void weaveCreator(WovenClass wovenClass)        {
            try
            {
                byte[] original = wovenClass.getBytes();
                byte[] withTypeHints = transformTypeHintEnvironments(TARGET_CREATOR, original);
                byte[] transformed = transformCreatorClass(withTypeHints);
                if (transformed == null && withTypeHints != original)
                    transformed = withTypeHints;
                if (transformed != null)
                {
                    wovenClass.getDynamicImports().add("tormozit"); //$NON-NLS-1$
                    wovenClass.setBytes(transformed);
                }
            }
            catch (Throwable t)
            {
            }
        }

    }
}
