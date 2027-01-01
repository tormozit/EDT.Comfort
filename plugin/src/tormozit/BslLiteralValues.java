package tormozit;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.contentassist.ICompletionProposal;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.naming.QualifiedName;
import org.eclipse.xtext.nodemodel.ICompositeNode;
import org.eclipse.xtext.nodemodel.INode;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.IEObjectDescription;
import org.eclipse.xtext.resource.IResourceDescriptionsProvider;
import org.eclipse.xtext.resource.IResourceServiceProvider;
import org.eclipse.xtext.resource.IReferenceDescription;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.scoping.IScope;
import org.eclipse.xtext.scoping.IScopeProvider;
import org.eclipse.xtext.ui.editor.contentassist.ConfigurableCompletionProposal;
import org.eclipse.xtext.ui.editor.hyperlinking.IHyperlinkAcceptor;
import org.eclipse.xtext.ui.editor.hyperlinking.XtextHyperlink;
import org.eclipse.xtext.ui.editor.hover.IEObjectHover;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.Triple;
import org.eclipse.xtext.util.Tuples;


import com.google.inject.Provider;

import com._1c.g5.modeling.xtext.scoping.IIndexSlicePredicateService;
import com._1c.g5.v8.dt.bsl.common.DefaultStringLiteralTextProvider;
import com._1c.g5.v8.dt.bsl.common.IBslPreferences;
import com._1c.g5.v8.dt.bsl.documentation.comment.TypeSection;
import com._1c.g5.v8.dt.bsl.model.BslContextDefProperty;
import com._1c.g5.v8.dt.bsl.model.BslDerivedPropertySource;
import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BreakStatement;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.model.BslFactory;
import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.Conditional;
import com._1c.g5.v8.dt.bsl.model.ContinueStatement;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.ExecuteStatement;
import com._1c.g5.v8.dt.bsl.model.Expression;
import com._1c.g5.v8.dt.bsl.model.FeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.ForEachStatement;
import com._1c.g5.v8.dt.bsl.model.ForStatement;
import com._1c.g5.v8.dt.bsl.model.FormalParam;
import com._1c.g5.v8.dt.bsl.model.ModuleType;
import com._1c.g5.v8.dt.bsl.model.Function;
import com._1c.g5.v8.dt.bsl.model.FunctionStyleCreator;
import com._1c.g5.v8.dt.bsl.model.GotoStatement;
import com._1c.g5.v8.dt.bsl.model.IfStatement;
import com._1c.g5.v8.dt.bsl.model.IndexAccess;
import com._1c.g5.v8.dt.bsl.model.Invocation;
import com._1c.g5.v8.dt.bsl.model.LoopStatement;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.Pragma;
import com._1c.g5.v8.dt.bsl.model.PropertyType;
import com._1c.g5.v8.dt.bsl.model.RaiseStatement;
import com._1c.g5.v8.dt.bsl.model.ReturnStatement;
import com._1c.g5.v8.dt.bsl.model.SimpleStatement;
import com._1c.g5.v8.dt.bsl.model.Statement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.StringLiteral;
import com._1c.g5.v8.dt.bsl.model.Variable;
import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.resource.DynamicFeatureAccessComputer;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.stringliteral.contenttypes.TypeUtil;
import com._1c.g5.v8.dt.bsl.typesystem.ValueTreeDynamicContextDefProvider;
import com._1c.g5.v8.dt.bsl.typesystem.util.TypeSystemUtil;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.AbstractStringLiteralProposalProvider;
import com._1c.g5.v8.dt.bsl.ui.BslSharedImages;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProvider.IBslStringLiteralProposalImageProvider;
import com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProviderExtension;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.form.model.AbstractFormAttribute;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormAttributeColumn;
import com._1c.g5.v8.dt.form.model.FormCommand;
import com._1c.g5.v8.dt.form.model.FormItem;
import com._1c.g5.v8.dt.form.model.FormItemContainer;
import com._1c.g5.v8.dt.form.model.FormParameter;
import com._1c.g5.v8.dt.mcore.ContextDef;
import com._1c.g5.v8.dt.mcore.Ctor;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.DuallyNamedElement;
import com._1c.g5.v8.dt.mcore.Event;
import com._1c.g5.v8.dt.mcore.Environmental;
import com._1c.g5.v8.dt.mcore.DerivedField;
import com._1c.g5.v8.dt.mcore.Field;
import com._1c.g5.v8.dt.mcore.FieldSource;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.NamedElement;
import com._1c.g5.v8.dt.mcore.ParamSet;
import com._1c.g5.v8.dt.mcore.Parameter;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainer;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.TypeSet;
import com._1c.g5.v8.dt.mcore.util.Environment;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.BasicForm;
import com._1c.g5.v8.dt.metadata.mdclass.BasicFeature;
import com._1c.g5.v8.dt.metadata.mdclass.BasicDbObject;
import com._1c.g5.v8.dt.metadata.mdclass.BasicTemplate;
import com._1c.g5.v8.dt.metadata.mdclass.CommonModule;
import com._1c.g5.v8.dt.metadata.mdclass.CommonAttribute;
import com._1c.g5.v8.dt.metadata.mdclass.CommonAttributeDataSeparation;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdclass.RegisterDimension;
import com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant;
import com._1c.g5.v8.dt.moxel.SpreadsheetDocument;

import tormozit.ComfortCheckIds.FormMemberCollection;
import tormozit.DynamicFeatureAccessComputerHook.CompositionSource;
import tormozit.DynamicFeatureAccessComputerHook.OpenConstructorLocation;
import tormozit.BslStructureInsertCommentTypes.OpenReturnKind;
import tormozit.early.BslSyntaxErrors;

/**
 * Значения строкового литерала (issue 888) — перенос из ИР ({@code ирКлсПолеТекстаПрограммы}):
 * {@code ЗаполнитьТаблицуВозможныхЗначенийЛитерала}, {@code ВозможныеТекстовыеЗначенияПараметраИзДругогоМетода},
 * {@code ВозможныеТекстовыеЗначенияВыраженияИзТекущегоМетода} и {@code ВозможныеКлючиСтруктуры}.
 *
 * <p>Литерал-аргумент вызова и индекс {@code [""]} — штатная точка расширения строковых подсказок: её строки
 * идут тем же путём, что строки провайдеров EDT. Провайдер «подходит» только внутри расчёта автодополнения
 * ({@link #beginAssist}): тот же реестр опрашивает проверка значений литералов, где согласие любого провайдера
 * ({@code isCorrectValue}) глушит штатные замечания. Прочие литералы ({@code Вид = "…"}) точка расширения не
 * видит — их значения добавляет {@link #merge}, он же убирает дубли со штатными строками.
 *
 * <p>Объекты ИР времени выполнения (колонки таблицы, ключи структуры, метаданные) здесь — типы EDT, модели
 * формы, макета и метаданных. Низковероятные значения ИР ({@code ДобавлятьНизкоВероятные}: литералы сравнений
 * и присваиваний) — только по Ctrl+Space.
 */
public final class BslLiteralValues extends AbstractStringLiteralProposalProvider
{
    /** {@code МаксВызываемыхМетодов}. */
    private static final int MAX_CALLS = 4;
    private static final int MAX_LITERAL_LENGTH = 200;
    /**
     * MdContextDefInferrer.isDynamicProperty, com._1c.g5.v8.dt.md 27.0.0.v202605050943:
     * EDT заменяет эти свойства при специализации контекста по метаданным, даже без dependsOnMetadata.
     * Если в составе осталась платформенная декларация, специализация не завершена.
     */
    private static final Set<String> METADATA_DYNAMIC_PROPERTIES = Set.of(
        "AttributeName", "CommonAttributeName", "TabularSectionName", "DimensionName", "ResourceName", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
        "ColumnName", "EnumValueName", "ThisObject", "RegisterRecords", "Filter", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
        "NameOfAPredefinedCatalogItem", "PredefinedCharacteristicTypeName", "RecalculationName", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "HeadTask", "BusinessProcess", "IntegrationServiceChannelName"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    /**
     * Имена этих коллекций EDT не кладёт в {@code ContextDef}: их добавляет
     * {@code DynamicFeatureAccessComputer.getAllProperties}
     * ({@code DynamicContextDefProviderForStyleElements} и соседние провайдеры).
     */
    private static final Set<String> STYLE_INDEX_COLLECTIONS = Set.of("StyleColors", "StyleFonts", "StyleBorders"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    private static final String GLOBAL_CONTEXT = "Глобальный"; //$NON-NLS-1$
    /** {@code ИмяПеременнойВозвращаемогоЗначения}. */
    private static final String RETURN_VARIABLE = "Воз073"; //$NON-NLS-1$
    /** Вызовы, через которые значение переменной не передаётся (ИР, Мультиметка241014_185112). */
    private static final Set<String> SKIPPED_CALLS = Set.of("типзнч", "нрег", "врег", "лев", "прав", "сред", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        "сокрл", "сокрп", "сокрлп", "найти", "стрнайти", "стрдлина", "стрразделить", "значениезаполнено"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$
    /** Методы, отбирающие по структуре ({@code ВозможныеКлючиСтруктуры}, «ОтборПоКолонкам»). */
    private static final Set<String> STRUCTURE_FILTER_METHODS = Set.of("найтистроки", "выгрузить", "скопировать", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "найтиследующий", "выбратьверсии", "получить", "findrows", "unload", "copy", "findnext", "get"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$ //$NON-NLS-8$
    private static final Set<String> FORM_OPEN_METHODS = Set.of("открытьформу", "получитьформу", //$NON-NLS-1$ //$NON-NLS-2$
        "открытьформумодально", "openform", "getform", "openformmodal"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
    private static final String STOCK_FORM_PROVIDER =
        "com._1c.g5.v8.dt.bsl.ui.internal.contentassist.stringliteral.StringLiteralProposalProviderGetOrOpenForm"; //$NON-NLS-1$
    private static final Set<String> HANDLER_PARAMETERS = Set.of("имяметода", "имяпроцедуры", "имяфункции", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        "имяобработчика", "действие"); //$NON-NLS-1$ //$NON-NLS-2$
    /**
     * Значок имени метода в списке литерала. Штатный провайдер {@code УстановитьДействие}
     * ставит его сам; пустой провайдер получает значок литерала, и строки одного списка расходятся.
     */
    private static final IBslStringLiteralProposalImageProvider METHOD_IMAGE = () -> BslSharedImages
        .getImage("com._1c.g5.v8.dt.bsl.ui/ovr16/procedure_co.png"); //$NON-NLS-1$
    /** Параметры {@code ОформлениеКомпоновкиДанных.УстановитьЗначениеПараметра}. */
    private static final List<String> APPEARANCE_PARAMETERS = List.of("ВертикальноеПоложение", "Видимость", //$NON-NLS-1$ //$NON-NLS-2$
        "ВыделятьОтрицательные", "ГоризонтальноеПоложение", "Доступность", "МаксимальнаяШирина", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        "ОтметкаНезаполненного", "Отображать", "Размещение", "Текст", "ТолькоПросмотр", "Формат", "ЦветФона", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$ //$NON-NLS-7$
        "ЦветТекста", "Шрифт"); //$NON-NLS-1$ //$NON-NLS-2$
    /** Стандартные имена форм → свойство объекта метаданных с основной формой. */
    static final Map<String, String> STANDARD_FORMS =Map.of("формаобъекта", "defaultObjectForm", //$NON-NLS-1$ //$NON-NLS-2$
        "формасписка", "defaultListForm", "формавыбора", "defaultChoiceForm", "формазаписи", "defaultRecordForm", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        "формагруппы", "defaultFolderForm", "формавыборагруппы", "defaultFolderChoiceForm", "форма", "defaultForm"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
    private static final Pattern TEMP_TABLE = Pattern.compile(
        "(?iu)(?:^|[^\\p{L}\\p{N}_])(?:ПОМЕСТИТЬ|INTO)\\s+([\\p{L}_][\\p{L}\\p{N}_]*)"); //$NON-NLS-1$
    private static final Pattern IDENTIFIER = Pattern.compile("[\\p{L}_][\\p{L}\\p{N}_]*"); //$NON-NLS-1$
    private static final Pattern SPREADSHEET_COORDINATE =
        Pattern.compile("(?iu)(?:[RР][0-9]+(?:[CС][0-9]+)?|[CС][0-9]+)"); //$NON-NLS-1$
    private static final Pattern DYNAMIC_CALL_PREFIX = Pattern.compile("([\\p{L}_][\\p{L}\\p{N}_]*)\\."); //$NON-NLS-1$

    private static final ThreadLocal<Request> REQUEST = new ThreadLocal<>();
    private static final ThreadLocal<Set<URI>> MISSING_COMPLETION_MODULES = new ThreadLocal<>();
    private static final ThreadLocal<ValidationTimings> VALIDATION_TIMINGS = new ThreadLocal<>();
    private static final ThreadLocal<LiteralModelComparison> LITERAL_MODEL_COMPARISON = new ThreadLocal<>();
    private static final BslSourceModelCache FORM_PARAMETER_EXPORTS = new BslSourceModelCache(true);
    private static final ThreadLocal<ArrayDeque<Module>> FORM_PARAMETER_SCANS = new ThreadLocal<>();
    private static final String FORM_PARAMETER_INDEX_CALLBACK = "tormozit.form.parameterIndex";
    private static final Object ROW_COLUMN_PASSES = new Object();
    private static final BslSourceModelCache UNKNOWN_MEMBER_SOURCE_INDEX = new BslSourceModelCache();

    static <T> T collectMissingCompletionModules(Set<URI> missing, java.util.function.Supplier<T> compute)
    {
        Set<URI> previous = MISSING_COMPLETION_MODULES.get();
        MISSING_COMPLETION_MODULES.set(missing);
        try
        {
            return compute.get();
        }
        finally
        {
            if (previous == null)
                MISSING_COMPLETION_MODULES.remove();
            else
                MISSING_COMPLETION_MODULES.set(previous);
        }
    }

    /** Область анализа строковых литералов на один проход фоновой проверки. */
    public static ValidationPass validationPass(Module module, BooleanSupplier canceled)
    {
        return new ValidationPass(module, canceled, isProjectValidation(module.eResource()));
    }

    public static boolean isProjectValidation(Resource resource)
    {
        var holder = resource instanceof BslResource bsl ? bsl.getContextHolder() : null;
        // BslDeepAnalisysService проверяет в однопоточном режиме с контекстом LanguageCheckDerivedDataComputer.
        // Редактор тоже может добавить LANGUAGE_VALIDATION_CONTEXT, но без этого режима.
        return holder != null && BslResource.isSingleThreadMode()
            && holder.getContext().containsKey("LANGUAGE_VALIDATION_CONTEXT"); //$NON-NLS-1$
    }

    private static volatile ExportLiteralFlags exportLiteralFlags = new ExportLiteralFlags();

    static void invalidateExportLiteralFlags()
    {
        exportLiteralFlags = new ExportLiteralFlags();
    }

    static void invalidateExportLiteralFlags(Set<URI> modules, Set<String> projects, String reason)
    {
        if (!modules.isEmpty() || !projects.isEmpty())
            exportLiteralFlags.invalidate(modules, projects, reason);
    }

    static void flushExportLiteralFileIndex()
    {
        exportLiteralFlags.flushFile();
    }

    static BslMethodParameterTypes.IndexedSignature indexedMethodTypes(URI uri, String name)
    {
        return exportLiteralFlags.signature(uri, name);
    }

    enum StructureStrictness
    {
        UNKNOWN, PRESERVES, DROPS
    }

    static boolean indexedParameterPreservesStructure(URI uri, String name, int argument)
    {
        return exportLiteralFlags.preservesStructure(uri, name, argument);
    }

    /** Заполняет тот же файловый индекс по окончании проверки готового модуля. */
    public static void indexExportedMethodTypes(Module module, BooleanSupplier canceled)
    {
        exportLiteralFlags.publishSignatures(module, canceled);
    }

    static void rememberExportedReturnComposition(URI source, String name, String version, byte[] composition)
    {
        exportLiteralFlags.publishReturnComposition(source, name, version, composition);
    }

    static byte[] cachedExportedReturnComposition(URI source, String name, String version)
    {
        return exportLiteralFlags.returnComposition(source, name, version);
    }

    static boolean hasCachedExportedReturnComposition(URI source, String name)
    {
        var key = ExportLiteralFlags.key(source, name);
        return key != null && exportLiteralFlags.returnCompositions.containsKey(key);
    }

    // Отдельная запись модуля в том же хранилище версионированных двоичных данных.
    private static final String COLUMN_ORIGIN_ENTRY = "comfort-column-origins-v1";
    private static final Map<String, ProjectColumnOrigins> PROJECT_COLUMN_ORIGINS = new ConcurrentHashMap<>();

    private record ProjectColumnOrigins(ExportLiteralFlags index,
        Map<ExportLiteralFlags.MethodKey, ExportLiteralFlags.SavedMethod> snapshot,
        Map<ExportLiteralFlags.MethodKey, ExportLiteralFlags.SavedMethod> pending) {}

    private static ProjectColumnOrigins projectColumnOrigins(URI module)
    {
        return PROJECT_COLUMN_ORIGINS.isEmpty() || !module.isPlatformResource() ? null
            : PROJECT_COLUMN_ORIGINS.get(URI.decode(module.segment(1)));
    }

    private static ExportLiteralFlags.MethodKey columnOriginKey(URI module)
    {
        return ExportLiteralFlags.key(module.appendFragment(COLUMN_ORIGIN_ENTRY), COLUMN_ORIGIN_ENTRY);
    }

    static void rememberColumnOrigins(URI module, String version, byte[] data)
    {
        if (data.length > 0xffff)
            return;
        if (module.isPlatformResource() && !PROJECT_COLUMN_ORIGINS.isEmpty())
        {
            var key = columnOriginKey(module);
            if (key == null)
                return;
            var active = PROJECT_COLUMN_ORIGINS.computeIfPresent(URI.decode(module.segment(1)), (name, run) ->
            {
                run.pending().put(key, new ExportLiteralFlags.SavedMethod(data, Map.of(module, version)));
                return run;
            });
            if (active != null)
                return;
        }
        exportLiteralFlags.publishReturnComposition(module.appendFragment(COLUMN_ORIGIN_ENTRY), COLUMN_ORIGIN_ENTRY,
            version, data);
    }

    static boolean hasPublishedColumnOrigins(URI module, String version)
    {
        var active = projectColumnOrigins(module);
        return savedColumnOrigins(module, version, null) != null || active != null
            && matchingColumnOrigins(module, version, active.pending().get(columnOriginKey(module))) != null;
    }

    private static byte[] savedColumnOrigins(URI module, String version, ProjectColumnOrigins run)
    {
        if (version == null)
            return null;
        var source = module.appendFragment(COLUMN_ORIGIN_ENTRY);
        var key = ExportLiteralFlags.key(source, COLUMN_ORIGIN_ENTRY);
        if (key == null)
            return null;
        if (run == null)
            return exportLiteralFlags.returnComposition(source, COLUMN_ORIGIN_ENTRY, version);
        return matchingColumnOrigins(module, version, run.snapshot().get(key));
    }

    private static byte[] matchingColumnOrigins(URI module, String version, ExportLiteralFlags.SavedMethod entry)
    {
        return entry != null && version.equals(entry.versions().get(module)) ? entry.flags() : null;
    }

    /** Записи, впервые построенные в этом прогоне, доступны чужим модулям со следующего прогона. */
    static Runnable freezeProjectColumnOrigins(String project)
    {
        var index = exportLiteralFlags;
        index.loadFile();
        var records = new HashMap<ExportLiteralFlags.MethodKey, ExportLiteralFlags.SavedMethod>();
        synchronized (index.entriesLock)
        {
            index.returnCompositions.forEach((key, value) ->
            {
                if (COLUMN_ORIGIN_ENTRY.equals(key.uri().fragment()))
                    records.put(key, value);
            });
        }
        var run = new ProjectColumnOrigins(index, Map.copyOf(records), new ConcurrentHashMap<>());
        PROJECT_COLUMN_ORIGINS.put(project, run);
        return () -> PROJECT_COLUMN_ORIGINS.computeIfPresent(project, (name, active) ->
        {
            if (active != run)
                return active;
            run.index().publishColumnOrigins(run.pending());
            return null;
        });
    }

    /** Публикует сигнатуры методов, уже разрешённых при проверке вызовов. */
    public static void indexReadExportedMethods(URI caller, Map<URI, Method> methods,
        BslMethodParameterTypes.CheckComments comments, BooleanSupplier canceled)
    {
        exportLiteralFlags.publishReadSignatures(caller, methods, comments, canceled);
    }

    public static void loadExportedMethodIndex()
    {
        exportLiteralFlags.loadFile();
    }

    static String confirmedSignatureVersion(XtextResource resource)
    {
        URI uri = resource.getURI();
        String saved = BslModuleVersion.savedFile(uri);
        String failure = saved == null ? "unavailable-file-version"
            : resource.getParseResult() == null ? "missing-parse-result"
            : BslSyntaxErrors.hasErrors(resource.getParseResult()) ? "syntax-errors"
            : !saved.equals(BslModuleVersion.ofModel(resource)) ? "model-version-mismatch" : null;
        return failure == null ? saved : null;
    }

    private record LiteralCapability(byte flag, Map<URI, String> moduleVersions) {}

    private static final class ExportLiteralFlags
    {
        private static final byte UNKNOWN = 0;
        private static final byte OFF = 1;
        private static final byte ON = 2;
        private record MethodKey(URI uri, String name) {}
        private record SavedMethod(byte[] flags, Map<URI, String> versions) {}
        private record SavedSignature(Map<URI, String> versions, BslMethodParameterTypes.IndexedSignature types)
        {
            static SavedSignature from(URI owner, String version, BslMethodParameterTypes.IndexedDeclaration declaration)
            {
                Map<URI, String> versions = new HashMap<>(declaration.dependencies());
                return retainVersion(versions, owner, version)
                    ? new SavedSignature(Map.copyOf(versions), declaration.types()) : null;
            }
        }
        private record FileContents(Map<MethodKey, SavedMethod> methods, Map<MethodKey, SavedSignature> signatures,
            Map<MethodKey, SavedMethod> structureStrictness, Map<MethodKey, SavedMethod> returnCompositions,
            int moduleStamps, boolean legacy) {}
        private final Map<MethodKey, SavedMethod> structureStrictness = new ConcurrentHashMap<>();
        private final Map<MethodKey, SavedMethod> returnCompositions = new ConcurrentHashMap<>();
        private final Map<MethodKey, SavedSignature> signatures = new ConcurrentHashMap<>();
        private final Map<URI, String> signatureModules = new ConcurrentHashMap<>();
        private final Map<MethodKey, byte[]> records = new ConcurrentHashMap<>();
        private final Map<MethodKey, SavedMethod> savedMethods = new ConcurrentHashMap<>();
        private final Object entriesLock = new Object();
        private volatile long revision;
        private volatile Path file;
        private volatile boolean fileInitialized;
        private final Set<MethodKey> pendingStrictness = ConcurrentHashMap.newKeySet();
        private final AtomicBoolean strictnessScheduled = new AtomicBoolean();
        private final AtomicBoolean dirty = new AtomicBoolean();
        private final AtomicBoolean writeScheduled = new AtomicBoolean();

        private static MethodKey key(URI uri, String name)
        {
            return ForeignModuleModel.isBslResource(uri) && uri.hasFragment() && name != null
                ? new MethodKey(uri, lower(name)) : null;
        }

        byte read(URI uri, String name, int index)
        {
            MethodKey key = key(uri, name);
            synchronized (entriesLock)
            {
                byte[] flags = key != null ? records.get(key) : null;
                return this == exportLiteralFlags && flags != null && index >= 0 && index < flags.length
                    ? flags[index] : UNKNOWN;
            }
        }

        boolean preservesStructure(URI uri, String name, int index)
        {
            MethodKey key = key(uri, name);
            if (key == null || index < 0 || this != exportLiteralFlags)
                return false;
            SavedMethod method = structureStrictness.get(key);
            if (method == null)
            {
                BslStructureInsertCommentTypes.awaitCallingModuleTypesForMembers(key.uri());
                requestStrictness(key);
                method = structureStrictness.get(key);
            }
            return method != null && index < method.flags().length
                && method.flags()[index] == StructureStrictness.PRESERVES.ordinal();
        }

        BslMethodParameterTypes.IndexedSignature signature(URI uri, String name)
        {
            MethodKey key = key(uri, name);
            SavedSignature saved = key != null && this == exportLiteralFlags ? signatures.get(key) : null;
            return saved != null ? saved.types() : null;
        }

        byte[] returnComposition(URI source, String name, String version)
        {
            MethodKey key = key(source, name);
            SavedMethod saved = key == null ? null : returnCompositions.get(key);
            return saved != null && version.equals(saved.versions().get(source.trimFragment())) ? saved.flags() : null;
        }

        void publishReturnComposition(URI source, String name, String version, byte[] composition)
        {
            MethodKey key = key(source, name);
            if (key == null || composition == null || composition.length > 0xffff)
                return;
            synchronized (entriesLock)
            {
                if (this != exportLiteralFlags)
                    return;
                SavedMethod previous = returnCompositions.get(key);
                if (previous != null && version.equals(previous.versions().get(source.trimFragment()))
                    && Arrays.equals(previous.flags(), composition))
                    return;
                returnCompositions.put(key, new SavedMethod(composition, Map.of(source.trimFragment(), version)));
                dirty.set(true);
            }
            scheduleWrite();
        }

        private void publishColumnOrigins(Map<MethodKey, SavedMethod> origins)
        {
            synchronized (entriesLock)
            {
                if (this != exportLiteralFlags || origins.isEmpty())
                    return;
                returnCompositions.putAll(origins);
                dirty.set(true);
            }
            scheduleWrite();
        }

        void publishReadSignatures(URI caller, Map<URI, Method> methods,
            BslMethodParameterTypes.CheckComments comments, BooleanSupplier canceled)
        {
            long atStart = revision;
            Map<XtextResource, Optional<String>> versions = new IdentityHashMap<>();
            Map<MethodKey, SavedSignature> fresh = new HashMap<>();
            int written = 0;
            for (var entry : methods.entrySet())
            {
                if (canceled.getAsBoolean())
                    break;
                URI source = entry.getKey();
                URI owner = source.trimFragment();
                Method method = entry.getValue();
                if (method == null || !method.isExport() || method.eIsProxy()
                    || !(method.eResource() instanceof XtextResource resource)
                    || !ForeignModuleModel.isBslResource(owner) || !ForeignModuleModel.isBslResource(caller)
                    || caller.equals(owner) || !caller.segment(1).equals(owner.segment(1))
                    || !owner.equals(resource.getURI()) || !source.equals(EcoreUtil.getURI(method)))
                    continue;
                MethodKey key = key(source, method.getName());
                if (key == null)
                    continue;
                SavedSignature previous = signatures.get(key);
                if (previous != null && previous.types().inputs().size() == previous.types().maximum())
                    continue;
                try
                {
                    Optional<String> version = versions.computeIfAbsent(resource, model ->
                        Optional.ofNullable(confirmedSignatureVersion(model)));
                    if (version.isEmpty())
                        continue;
                    var declaration = comments.indexedSignature(method, resource);
                    var types = declaration.types();
                    SavedSignature prepared = SavedSignature.from(owner, version.get(), declaration);
                    if (prepared != null && (!types.inputs().isEmpty() || !types.result().isEmpty()))
                        fresh.put(key, prepared);
                }
                catch (RuntimeException ignored)
                {
                    // Индексируем остальные прочитанные методы.
                }
            }
            synchronized (entriesLock)
            {
                if (this != exportLiteralFlags || revision != atStart || canceled.getAsBoolean())
                    return;
                for (var entry : fresh.entrySet())
                {
                    SavedSignature existing = signatures.get(entry.getKey());
                    SavedSignature candidate = entry.getValue();
                    if (existing != null && candidate.types().inputs().size() <= existing.types().inputs().size()
                        && (candidate.types().result().isEmpty() || !existing.types().result().isEmpty()))
                        continue;
                    signatures.put(entry.getKey(), candidate);
                    written++;
                }
                if (written > 0)
                    dirty.set(true);
            }
            if (written > 0)
                scheduleWrite();
        }

        void publishSignatures(Module module, BooleanSupplier canceled)
        {
            try
            {
                long atStart = revision;
                if (!(module.eResource() instanceof XtextResource resource)
                    || !ForeignModuleModel.isBslResource(resource.getURI()) || resource.getParseResult() == null
                    || canceled.getAsBoolean())
                    return;
                URI uri = resource.getURI();
                String saved = BslModuleVersion.savedFile(uri);
                if (saved == null)
                    return;
                if (saved.equals(signatureModules.get(uri)))
                    return;
                if (BslSyntaxErrors.hasErrors(resource.getParseResult()))
                    return;
                if (!saved.equals(BslModuleVersion.ofModel(resource)))
                    return;
                BslStructureInsertCommentTypes.ColumnOrigins.publish(resource, saved);
                var methods = BslMethodParameterTypes.indexSignatures(module, resource, canceled);
                var strictness = collectStrictness(module, uri, saved, canceled);
                var fresh = new HashMap<MethodKey, SavedSignature>();
                for (var entry : methods.entrySet())
                {
                    Method method = entry.getKey();
                    MethodKey key = key(EcoreUtil.getURI(method), method.getName());
                    if (key != null && uri.equals(key.uri().trimFragment()))
                    {
                        SavedSignature prepared = SavedSignature.from(uri, saved, entry.getValue());
                        if (prepared != null)
                            fresh.put(key, prepared);
                    }
                }
                synchronized (entriesLock)
                {
                    if (this != exportLiteralFlags || revision != atStart || canceled.getAsBoolean())
                        return;
                    boolean removedStrictness = structureStrictness.keySet().removeIf(key -> uri.equals(key.uri().trimFragment()));
                    structureStrictness.putAll(strictness);
                    signatures.putAll(fresh);
                    signatureModules.put(uri, saved);
                    if (!fresh.isEmpty() || removedStrictness || !strictness.isEmpty())
                        dirty.set(true);
                }
                if (dirty.get())
                    scheduleWrite();
            }
            catch (RuntimeException ignored)
            {
                // Продолжаем пользоваться ранее построенным индексом.
            }
        }

        void invalidate(Set<URI> modules, Set<String> projects, String reason)
        {
            synchronized (entriesLock)
            {
                if (this != exportLiteralFlags)
                    return;
                revision++;
                int indexedBefore = savedMethods.size();
                int signaturesBefore = signatures.size();
                boolean removedStrictness = structureStrictness.keySet().removeIf(key -> changedSource(key.uri(), modules, projects));
                boolean removedReturnCompositions =
                    returnCompositions.keySet().removeIf(key -> changedSource(key.uri(), modules, projects));
                signatures.entrySet().removeIf(entry ->
                {
                    if (entry.getValue().versions().keySet().stream().noneMatch(uri -> changedSource(uri, modules, projects)))
                        return false;
                    signatureModules.remove(entry.getKey().uri().trimFragment());
                    return true;
                });
                signatureModules.keySet().removeIf(uri -> changedSource(uri, modules, projects));
                savedMethods.entrySet().removeIf(entry -> changedSource(entry.getKey().uri(), modules, projects)
                    || entry.getValue().versions().keySet().stream().anyMatch(uri -> changedSource(uri, modules, projects)));
                records.replaceAll((key, flags) ->
                {
                    SavedMethod proof = savedMethods.get(key);
                    // Сохраняются только флаги, для которых остался полный набор версий.
                    if (proof == null || proof.flags().length != flags.length)
                        return flags;
                    if (Arrays.equals(proof.flags(), flags))
                        return flags;
                    byte[] retained = flags.clone();
                    for (int index = 0; index < retained.length; index++)
                        if (retained[index] != proof.flags()[index])
                            retained[index] = UNKNOWN;
                    return retained;
                });
                records.entrySet().removeIf(entry ->
                {
                    if (!savedMethods.containsKey(entry.getKey()))
                        return true;
                    for (byte flag : entry.getValue())
                        if (flag != UNKNOWN)
                            return false;
                    return true;
                });
                if ((indexedBefore != savedMethods.size() || signaturesBefore != signatures.size() || removedStrictness
                    || removedReturnCompositions)
                    && file != null)
                    dirty.set(true);
            }
            if (dirty.get())
                scheduleWrite();
        }

        private static boolean changedSource(URI uri, Set<URI> modules, Set<String> projects)
        {
            return modules.contains(uri.trimFragment())
                || !projects.isEmpty() && uri.isPlatformResource() && projects.contains(URI.decode(uri.segment(1)));
        }

        private boolean retainProof(URI uri, String name, int index, Map<URI, String> versions)
        {
            MethodKey key = key(uri, name);
            SavedMethod saved = key != null ? savedMethods.get(key) : null;
            if (saved == null || index >= saved.flags().length || saved.flags()[index] != OFF)
                return false;
            for (var entry : saved.versions().entrySet())
                if (!retainVersion(versions, entry.getKey(), entry.getValue()))
                    return false;
            return true;
        }

        void publish(XtextResource resource, Map<FormalParam, LiteralCapability> capabilities, BooleanSupplier canceled,
            long atStart)
        {
            if (this != exportLiteralFlags || revision != atStart || !ForeignModuleModel.isBslResource(resource.getURI())
                || resource.getParseResult() == null || BslSyntaxErrors.hasErrors(resource.getParseResult()))
                return;
            Map<Method, byte[]> updated = new IdentityHashMap<>();
            Map<Method, SavedMethod> persistable = new IdentityHashMap<>();
            for (var entry : capabilities.entrySet())
            {
                if (canceled.getAsBoolean())
                    return;
                FormalParam parameter = entry.getKey();
                if (parameter.eContainer() instanceof Method method && method.isExport() && !method.eIsProxy())
                {
                    LiteralCapability capability = entry.getValue();
                    if (capability.flag() == UNKNOWN)
                        continue;
                    var parameters = method.getFormalParams();
                    int index = parameters.indexOf(parameter);
                    if (index >= 0)
                    {
                        updated.computeIfAbsent(method, unused -> new byte[parameters.size()])[index] = capability.flag();
                        if (!capability.moduleVersions().isEmpty())
                        {
                            var versions = capability.moduleVersions();
                            var next = new byte[parameters.size()];
                            next[index] = capability.flag();
                            persistable.merge(method, new SavedMethod(next, versions), ExportLiteralFlags::mergeSaved);
                        }
                    }
                }
            }
            synchronized (entriesLock)
            {
                if (this != exportLiteralFlags || revision != atStart)
                    return;
                for (var entry : updated.entrySet())
                {
                    Method method = entry.getKey();
                    MethodKey key = key(EcoreUtil.getURI(method), method.getName());
                    byte[] flags = entry.getValue();
                    if (key == null)
                        continue;
                    records.merge(key, flags, ExportLiteralFlags::mergeFlags);
                    SavedMethod saved = persistable.get(method);
                    if (saved != null)
                        savedMethods.compute(key, (unused, previous) ->
                        {
                            SavedMethod next = previous == null ? saved : mergeSaved(previous, saved);
                            if (next.versions().isEmpty())
                            {
                                if (previous != null)
                                    dirty.set(true);
                                return null;
                            }
                            if (previous != null && previous.versions().equals(next.versions())
                                && Arrays.equals(previous.flags(), next.flags()))
                                return previous;
                            dirty.set(true);
                            return next;
                        });
                }
            }
            if (dirty.get())
                scheduleWrite();
        }

        private static byte[] mergeFlags(byte[] previous, byte[] current)
        {
            if (previous.length == current.length)
                for (int index = 0; index < current.length; index++)
                    current[index] = (byte)Math.max(previous[index], current[index]);
            return current;
        }

        private static SavedMethod mergeSaved(SavedMethod previous, SavedMethod current)
        {
            if (previous.versions().isEmpty() || current.versions().isEmpty())
                return new SavedMethod(current.flags(), Map.of());
            var versions = new HashMap<>(previous.versions());
            for (var entry : current.versions().entrySet())
                if (!retainVersion(versions, entry.getKey(), entry.getValue()))
                    return new SavedMethod(current.flags(), Map.of());
            return new SavedMethod(mergeFlags(previous.flags(), current.flags()), Map.copyOf(versions));
        }

        void loadFile()
        {
            // После загрузки проверки читают индекс из памяти, пока flushFile пишет его снимок.
            if (!fileInitialized)
                loadFileOnce();
        }

        private synchronized void loadFileOnce()
        {
            if (fileInitialized || this != exportLiteralFlags || Activator.getDefault() == null)
                return;
            long started = System.nanoTime();
            long atStart = revision;
            Path location = Activator.getDefault().getStateLocation().append("module-export.bin").toFile().toPath();
            try
            {
                Path source = readLocation(location);
                boolean renamed = !source.equals(location);
                var accepted = readFile(source, BslModuleVersion::savedFile);
                synchronized (entriesLock)
                {
                    if (this == exportLiteralFlags && revision == atStart)
                    {
                        accepted.methods().forEach((key, saved) ->
                        {
                            savedMethods.merge(key, saved, ExportLiteralFlags::mergeSaved);
                            records.merge(key, saved.flags().clone(), ExportLiteralFlags::mergeFlags);
                        });
                        accepted.signatures().forEach(signatures::putIfAbsent);
                        accepted.structureStrictness().forEach(structureStrictness::putIfAbsent);
                        accepted.returnCompositions().forEach(returnCompositions::putIfAbsent);
                        file = location;
                        fileInitialized = true;
                        if ((renamed || accepted.legacy())
                            && (!accepted.methods().isEmpty() || !accepted.signatures().isEmpty()
                                || !accepted.structureStrictness().isEmpty() || !accepted.returnCompositions().isEmpty()))
                            dirty.set(true);
                    }
                }
            }
            catch (IOException | RuntimeException failure)
            {
                file = location;
                fileInitialized = true;
            }
            Global.tempLog("bsl-literal-index-io", "load initialized=" + fileInitialized
                + " us=" + (System.nanoTime() - started) / 1_000);
            if (dirty.get())
                scheduleWrite();
        }

        private void requestStrictness(MethodKey key)
        {
            if (Activator.getDefault() == null)
                return;
            pendingStrictness.add(key);
            scheduleStrictness();
        }

        private void scheduleStrictness()
        {
            if (!strictnessScheduled.compareAndSet(false, true))
                return;
            Job job = Job.create("Комфорт: расчёт строгости экспортных параметров", monitor ->
            {
                try
                {
                    if (this != exportLiteralFlags || monitor.isCanceled())
                        return;
                    loadFile();
                    Set<URI> attempted = new HashSet<>();
                    for (MethodKey key : List.copyOf(pendingStrictness))
                    {
                        if (this != exportLiteralFlags || monitor.isCanceled())
                            return;
                        URI uri = key.uri().trimFragment();
                        try
                        {
                            if (!structureStrictness.containsKey(key) && attempted.add(uri))
                                indexMissingStrictness(uri, monitor::isCanceled);
                            strictnessReady(key);
                        }
                        finally
                        {
                            pendingStrictness.remove(key);
                        }
                    }
                }
                finally
                {
                    strictnessScheduled.set(false);
                    if (this == exportLiteralFlags && !monitor.isCanceled() && !pendingStrictness.isEmpty())
                        scheduleStrictness();
                }
            });
            job.setSystem(true);
            job.setPriority(Job.DECORATE);
            job.schedule();
        }

        private void strictnessReady(MethodKey key)
        {
            if (this != exportLiteralFlags || !org.eclipse.ui.PlatformUI.isWorkbenchRunning())
                return;
            SavedMethod method = structureStrictness.get(key);
            if (method == null)
                return;
            for (byte flag : method.flags())
                if (flag == StructureStrictness.PRESERVES.ordinal())
                {
                    BslExpressionDetails.callingModuleTypesReady(key.uri());
                    SmartContentAssistProcessor.callingModuleTypesReady(key.uri());
                    return;
                }
        }

        private void indexMissingStrictness(URI uri, BooleanSupplier canceled)
        {
            long atStart = revision;
            try
            {
                var file = ForeignModuleModel.fileOf(uri);
                if (file == null || canceled.getAsBoolean())
                    return;
                var read = ForeignModuleModel.read(uri, file, null, source ->
                {
                    if (!(source instanceof XtextResource resource) || resource.getContents().isEmpty()
                        || !(resource.getContents().get(0) instanceof Module module) || canceled.getAsBoolean())
                        return null;
                    String version = confirmedSignatureVersion(resource);
                    return version == null ? null : collectStrictness(module, uri, version, canceled);
                });
                var fresh = read.value();
                if (fresh == null)
                    return;
                synchronized (entriesLock)
                {
                    if (this != exportLiteralFlags || revision != atStart || canceled.getAsBoolean())
                        return;
                    structureStrictness.putAll(fresh);
                    if (!fresh.isEmpty())
                        dirty.set(true);
                }
                if (!fresh.isEmpty())
                    scheduleWrite();
            }
            catch (RuntimeException | LinkageError ignored)
            {
                // При недоступной модели экспортный признак остаётся неизвестным.
            }
        }

        private static Map<MethodKey, SavedMethod> collectStrictness(Module module, URI uri, String version,
            BooleanSupplier canceled)
        {
            Map<MethodKey, SavedMethod> result = new HashMap<>();
            Map<URI, String> versions = Map.of(uri, version);
            for (var entry : BslStructureInsertCommentTypes.indexStructureStrictness(module, canceled).entrySet())
            {
                Method method = entry.getKey();
                MethodKey key = key(EcoreUtil.getURI(method), method.getName());
                if (key != null && uri.equals(key.uri().trimFragment()))
                    result.put(key, new SavedMethod(entry.getValue(), versions));
            }
            return result;
        }

        private void scheduleWrite()
        {
            if (file == null || this != exportLiteralFlags || !writeScheduled.compareAndSet(false, true))
                return;
            Job job = Job.create("Комфорт: сохранение индекса ограничений литералов", monitor ->
            {
                try
                {
                    flushFile();
                }
                finally
                {
                    writeScheduled.set(false);
                    if (dirty.get() && !monitor.isCanceled())
                        scheduleWrite();
                }
            });
            job.setSystem(true);
            job.schedule(5_000);
        }

        synchronized void flushFile()
        {
            Path location = file;
            if (location == null || this != exportLiteralFlags || !dirty.getAndSet(false))
                return;
            long started = System.nanoTime();
            try
            {
                Map<MethodKey, SavedMethod> snapshot;
                Map<MethodKey, SavedSignature> typeSnapshot;
                Map<MethodKey, SavedMethod> strictnessSnapshot;
                Map<MethodKey, SavedMethod> returnSnapshot;
                long atStart;
                synchronized (entriesLock)
                {
                    snapshot = Map.copyOf(savedMethods);
                    typeSnapshot = Map.copyOf(signatures);
                    strictnessSnapshot = Map.copyOf(structureStrictness);
                    returnSnapshot = Map.copyOf(returnCompositions);
                    atStart = revision;
                }
                writeFile(location, snapshot, typeSnapshot, strictnessSnapshot, returnSnapshot, BslModuleVersion::savedFile,
                    () -> this == exportLiteralFlags && revision == atStart);
                if (revision != atStart)
                    dirty.set(true);
            }
            catch (IOException | RuntimeException failure)
            {
                // Файловый индекс необязателен. Продолжаем использовать данные в памяти.
            }
            finally
            {
                Global.tempLog("bsl-literal-index-io", "write us=" + (System.nanoTime() - started) / 1_000);
            }
        }

        private static final int FILE_FORMAT = 7;

        private static String formatVersion(int format)
        {
            var bsl = org.osgi.framework.FrameworkUtil.getBundle(Module.class);
            var checks = org.eclipse.core.runtime.Platform.getBundle("tormozit.comfort.checks");
            return format + ":" + (bsl == null ? "" : bsl.getVersion()) + ":"
                + (checks == null ? "" : checks.getVersion());
        }

        private static Path readLocation(Path location)
        {
            Path previous = location.resolveSibling("literal-export-index.bin");
            return !Files.exists(location) && Files.isRegularFile(previous) ? previous : location;
        }

        private static FileContents readFile(Path location, java.util.function.Function<URI, String> stamp)
            throws IOException
        {
            if (!Files.isRegularFile(location))
                return new FileContents(Map.of(), Map.of(), Map.of(), Map.of(), 0, false);
            try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(location))))
            {
                String format = in.readUTF();
                boolean oldStamp = formatVersion(2).equals(format);
                String currentFormat = formatVersion(FILE_FORMAT);
                boolean currentVersion = currentFormat.equals(format);
                // Изменения расчёта выражений в 1.1.79 и 1.1.80 не меняют экспортные сигнатуры и флаги.
                String previousFormat = formatVersion(5);
                String compatiblePrefix = previousFormat.substring(0, previousFormat.lastIndexOf(':') + 1);
                boolean previousChecksVersion = previousFormat.endsWith(":1.1.80")
                    && (format.equals(compatiblePrefix + "1.1.79") || format.equals(compatiblePrefix + "1.1.78"));
                boolean hasStructureStrictness = currentVersion || formatVersion(6).equals(format);
                boolean hasSignatureDependencies = hasStructureStrictness || previousFormat.equals(format) || previousChecksVersion;
                boolean hasSignatures = hasSignatureDependencies || formatVersion(4).equals(format);
                if (!oldStamp && !formatVersion(3).equals(format) && !hasSignatures)
                    return new FileContents(Map.of(), Map.of(), Map.of(), Map.of(), 0, false);
                var sourceVersions = new ArrayList<Map.Entry<URI, String>>();
                var matches = new ArrayList<Boolean>();
                int sources = in.readInt();
                for (int index = 0; index < sources; index++)
                {
                    URI module = URI.createURI(in.readUTF());
                    String saved = in.readUTF();
                    if (oldStamp)
                        saved = "f" + in.readUTF();
                    sourceVersions.add(Map.entry(module, saved));
                    matches.add(saved.equals(stamp.apply(module)));
                }
                Map<MethodKey, SavedMethod> accepted = readParameterFlags(in, sourceVersions, matches);
                Map<MethodKey, SavedSignature> signatures = new HashMap<>();
                if (hasSignatures)
                {
                    int count = in.readInt();
                    for (int i = 0; i < count; i++)
                    {
                        MethodKey key = key(URI.createURI(in.readUTF()), in.readUTF());
                        int dependencies = hasSignatureDependencies ? in.readUnsignedShort() : 1;
                        Map<URI, String> versions = new HashMap<>();
                        boolean current = dependencies > 0;
                        for (int dependency = 0; dependency < dependencies; dependency++)
                        {
                            int source = in.readInt();
                            var version = sourceVersions.get(source);
                            versions.put(version.getKey(), version.getValue());
                            current &= matches.get(source);
                        }
                        var signature = readSignature(in);
                        if (current && key != null && versions.containsKey(key.uri().trimFragment()))
                            signatures.put(key, new SavedSignature(Map.copyOf(versions), signature));
                    }
                }
                Map<MethodKey, SavedMethod> strictness = hasStructureStrictness
                    ? readParameterFlags(in, sourceVersions, matches) : Map.of();
                Map<MethodKey, SavedMethod> returns = currentVersion
                    ? readParameterFlags(in, sourceVersions, matches) : Map.of();
                return new FileContents(accepted, signatures, strictness, returns, sources, !currentVersion);
            }
        }

        private static Map<MethodKey, SavedMethod> readParameterFlags(DataInputStream in,
            List<Map.Entry<URI, String>> sourceVersions, List<Boolean> matches) throws IOException
        {
            Map<MethodKey, SavedMethod> accepted = new HashMap<>();
            int methods = in.readInt();
            for (int number = 0; number < methods; number++)
            {
                MethodKey key = key(URI.createURI(in.readUTF()), in.readUTF());
                int count = in.readUnsignedShort();
                byte[] flags = new byte[count];
                in.readFully(flags);
                Map<URI, String> versions = new HashMap<>();
                int dependencies = in.readUnsignedShort();
                boolean current = dependencies > 0;
                for (int dependency = 0; dependency < dependencies; dependency++)
                {
                    int index = in.readInt();
                    var sourceVersion = sourceVersions.get(index);
                    versions.put(sourceVersion.getKey(), sourceVersion.getValue());
                    current &= matches.get(index);
                }
                if (current && key != null && versions.containsKey(key.uri().trimFragment()))
                    accepted.put(key, new SavedMethod(flags, Map.copyOf(versions)));
            }
            return accepted;
        }

        private static BslMethodParameterTypes.IndexedSignature readSignature(DataInputStream in) throws IOException
        {
            int minimum = in.readUnsignedShort();
            int maximum = in.readUnsignedShort();
            boolean oldFormat = in.readBoolean();
            String platform = in.readUTF();
            int parameters = in.readUnsignedShort();
            Map<Integer, List<String>> inputs = new HashMap<>();
            for (int i = 0; i < parameters; i++)
                inputs.put(in.readUnsignedShort(), readTypeNames(in));
            return new BslMethodParameterTypes.IndexedSignature(minimum, maximum, oldFormat, platform,
                Map.copyOf(inputs), readTypeNames(in));
        }

        private static List<String> readTypeNames(DataInputStream in) throws IOException
        {
            int count = in.readUnsignedShort();
            List<String> names = new ArrayList<>(count);
            for (int i = 0; i < count; i++)
                names.add(in.readUTF());
            return List.copyOf(names);
        }

        private static void writeTypeNames(DataOutputStream out, List<String> names) throws IOException
        {
            out.writeShort(names.size());
            for (String name : names)
                out.writeUTF(name);
        }

        private static int writeFile(Path location, Map<MethodKey, SavedMethod> methods,
            Map<MethodKey, SavedSignature> signatures, Map<MethodKey, SavedMethod> structureStrictness,
            Map<MethodKey, SavedMethod> returnCompositions,
            java.util.function.Function<URI, String> version, BooleanSupplier current)
            throws IOException
        {
            Map<URI, Optional<String>> revisions = new HashMap<>();
            Map<Map.Entry<URI, String>, Integer> sources = new LinkedHashMap<>();
            Map<MethodKey, SavedMethod> verified = verifyParameterFlags(methods, revisions, sources, version, current);
            Map<MethodKey, SavedMethod> verifiedStrictness =
                verifyParameterFlags(structureStrictness, revisions, sources, version, current);
            Map<MethodKey, SavedMethod> verifiedReturns =
                verifyParameterFlags(returnCompositions, revisions, sources, version, current);
            if (!current.getAsBoolean())
                return 0;
            Map<MethodKey, SavedSignature> verifiedSignatures = new LinkedHashMap<>();
            for (var entry : signatures.entrySet())
            {
                var dependencies = entry.getValue().versions().entrySet();
                if (!dependencies.isEmpty() && dependencies.stream().allMatch(dep ->
                    revisions.computeIfAbsent(dep.getKey(), uri -> Optional.ofNullable(version.apply(uri)))
                        .map(dep.getValue()::equals).orElse(false)))
                {
                    verifiedSignatures.put(entry.getKey(), entry.getValue());
                    for (var dependency : dependencies)
                        sources.computeIfAbsent(dependency, unused -> sources.size());
                }
            }
            Path temporary = Files.createDirectories(location.getParent().resolve(".tmp"));
            Path staged = Files.createTempFile(temporary, "module-export-", ".bin");
            try
            {
                try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(staged))))
                {
                    out.writeUTF(formatVersion(FILE_FORMAT));
                    out.writeInt(sources.size());
                    for (var stamp : sources.keySet())
                    {
                        out.writeUTF(stamp.getKey().toString());
                        out.writeUTF(stamp.getValue());
                    }
                    writeParameterFlags(out, verified, sources);
                    out.writeInt(verifiedSignatures.size());
                    for (var entry : verifiedSignatures.entrySet())
                    {
                        MethodKey key = entry.getKey();
                        SavedSignature saved = entry.getValue();
                        out.writeUTF(key.uri().toString());
                        out.writeUTF(key.name());
                        out.writeShort(saved.versions().size());
                        for (var dependency : saved.versions().entrySet())
                            out.writeInt(sources.get(dependency));
                        var signature = saved.types();
                        out.writeShort(signature.minimum());
                        out.writeShort(signature.maximum());
                        out.writeBoolean(signature.oldFormat());
                        out.writeUTF(signature.platformVersion());
                        out.writeShort(signature.inputs().size());
                        for (var parameter : signature.inputs().entrySet())
                        {
                            out.writeShort(parameter.getKey());
                            writeTypeNames(out, parameter.getValue());
                        }
                        writeTypeNames(out, signature.result());
                    }
                    writeParameterFlags(out, verifiedStrictness, sources);
                    writeParameterFlags(out, verifiedReturns, sources);
                }
                if (current.getAsBoolean())
                {
                    Files.move(staged, location, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    return verified.size();
                }
                return 0;
            }
            finally
            {
                Files.deleteIfExists(staged);
            }
        }

        private static Map<MethodKey, SavedMethod> verifyParameterFlags(Map<MethodKey, SavedMethod> methods,
            Map<URI, Optional<String>> revisions, Map<Map.Entry<URI, String>, Integer> sources,
            java.util.function.Function<URI, String> version, BooleanSupplier current)
        {
            Map<MethodKey, SavedMethod> verified = new LinkedHashMap<>();
            for (var entry : methods.entrySet())
            {
                if (!current.getAsBoolean())
                    break;
                var dependencies = entry.getValue().versions().entrySet();
                if (dependencies.isEmpty() || !dependencies.stream().allMatch(dep ->
                    revisions.computeIfAbsent(dep.getKey(), uri -> Optional.ofNullable(version.apply(uri)))
                        .map(dep.getValue()::equals).orElse(false)))
                    continue;
                verified.put(entry.getKey(), entry.getValue());
                for (var dependency : dependencies)
                    sources.computeIfAbsent(dependency, unused -> sources.size());
            }
            return verified;
        }

        private static void writeParameterFlags(DataOutputStream out, Map<MethodKey, SavedMethod> verified,
            Map<Map.Entry<URI, String>, Integer> sources) throws IOException
        {
            out.writeInt(verified.size());
            for (var entry : verified.entrySet())
            {
                out.writeUTF(entry.getKey().uri().toString());
                out.writeUTF(entry.getKey().name());
                SavedMethod method = entry.getValue();
                out.writeShort(method.flags().length);
                out.write(method.flags());
                out.writeShort(method.versions().size());
                for (var stamp : method.versions().entrySet())
                    out.writeInt(sources.get(stamp));
            }
        }
    }

    private static boolean retainVersion(Map<URI, String> versions, URI module, String version)
    {
        String previous = versions.putIfAbsent(module, version);
        return previous == null || previous.equals(version);
    }

    public static final class ValidationPass implements AutoCloseable
    {
        private final Module module;
        private final BooleanSupplier canceled;
        private final Pass pass;
        private final BslStructureInsertCommentTypes.InteractiveTypesScope types;
        private final boolean queryScopeOwner;
        private final long started = System.nanoTime();
        private final FormLookupMode formLookupMode = FormLookupMode.current();
        private final ValidationTimings timings = new ValidationTimings(started, formLookupMode);
        private final ValidationTimings previousTimings;
        private final Runnable restoreNodeCancellation;
        private final ExportLiteralFlags exportFlags = exportLiteralFlags;
        private final long exportRevision = exportFlags.revision;
        private final long setupNanos;
        private boolean complete;

        private ValidationPass(Module module, BooleanSupplier canceled, boolean projectValidation)
        {
            this.module = module;
            this.canceled = canceled;
            boolean partial = BslXtextDocumentHook.isPartialEditorValidation(module);
            pass = new Pass(projectValidation, partial, ForeignModuleModel.isOpenEditorResource(module.eResource()));
            if (projectValidation || !pass.partialEditorValidation && org.eclipse.swt.widgets.Display.getCurrent() == null)
                exportFlags.loadFile();
            queryScopeOwner = BslQueryResultTypes.beginOpenModuleCalculation(module);
            types = new BslStructureInsertCommentTypes.InteractiveTypesSession(module, canceled, object -> {}).open();
            pass.timings = timings;
            previousTimings = VALIDATION_TIMINGS.get();
            VALIDATION_TIMINGS.set(timings);
            restoreNodeCancellation = BslNodeLookup.withCancellation(canceled);
            setupNanos = System.nanoTime() - started;
        }

        public Pass pass()
        {
            return pass;
        }

        public void complete()
        {
            if (!pass.editorModelsCurrent())
            {
                if (pass.projectValidation && !pass.editorValidation && !canceled.getAsBoolean())
                    retryProjectCheck(module.eResource());
                throw new org.eclipse.core.runtime.OperationCanceledException();
            }
            complete = true;
        }

        private static void retryProjectCheck(Resource resource)
        {
            if (resource == null)
                return;
            URI uri = resource.getURI();
            var file = ForeignModuleModel.fileOf(uri);
            if (file == null)
                return;
            // Ставим повтор из отдельного задания, без ожидания под транзакцией проверки.
            // EDT отбрасывает маркеры отменённого прохода.
            Job retry = Job.create("Комфорт: повтор проверки литералов", monitor -> //$NON-NLS-1$
            {
                boolean queued = !monitor.isCanceled() && ComfortCheckRecompute.queueModuleChecks(file.getProject(),
                    List.of(file), Set.of(ComfortCheckIds.BSL_UNKNOWN_LITERAL));
                Global.tempLog("bsl-literal-editor-model", "module=" + uri + " status=project-retry queued=" + queued); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                return org.eclipse.core.runtime.Status.OK_STATUS;
            });
            retry.setSystem(true);
            retry.schedule();
        }

        @Override
        public void close()
        {
            try
            {
                types.close();
            }
            finally
            {
                restoreNodeCancellation.run();
                if (previousTimings == null)
                    VALIDATION_TIMINGS.remove();
                else
                    VALIDATION_TIMINGS.set(previousTimings);
                BslQueryResultTypes.endOpenModuleCalculation(queryScopeOwner);
                var resource = module.eResource();
                boolean wasCanceled = Thread.currentThread().isInterrupted() || canceled.getAsBoolean();
                long analysisEnded = System.nanoTime();
                String summary = timings.summary(analysisEnded);
                if (wasCanceled)
                {
                    Global.tempLog("bsl-literal-validation-cancel", "module=" + (resource == null ? null : resource.getURI())
                        + " thread=" + Thread.currentThread().getName() + " elapsedNs=" + (analysisEnded - started)
                        + " projectValidation=" + pass.projectValidation + " partial=" + pass.partialEditorValidation
                        + summary);
                }
                long publishNanos = 0;
                long preparationNanos = 0;
                try
                {
                    if (complete && !wasCanceled && resource instanceof XtextResource xtext)
                    {
                        long publishStarted = System.nanoTime();
                        try
                        {
                            exportFlags.publish(xtext, pass.literalParameterCapabilities, canceled, exportRevision);
                        }
                        finally
                        {
                            publishNanos = System.nanoTime() - publishStarted;
                        }
                    }
                    if (complete && !wasCanceled && !pass.partialEditorValidation
                        && BslXtextDocumentHook.structureCopyTimingEnabled())
                    {
                        long ended = System.nanoTime();
                        String phases = "module=" + (resource != null ? resource.getURI() : null)
                            + " projectValidation=" + pass.projectValidation + " partial=false"
                            + " complete=true canceled=false totalUs=" + (ended - started) / 1_000
                            + " structureCopyMode=optimized formLookupMode=" + formLookupMode
                            + " formValidationRun=" + started + summary;
                        BslXtextDocumentHook.recordStructureCopyTiming(module, phases);
                    }
                    if (complete && !wasCanceled && pass.unknownLiteralNeedsModules && resource != null)
                    {
                        long preparationStarted = System.nanoTime();
                        try
                        {
                            ForeignModuleModel.prepareForEditorCheck(resource.getURI(), pass.missingValidationModules);
                        }
                        finally
                        {
                            preparationNanos = System.nanoTime() - preparationStarted;
                        }
                    }
                }
                finally
                {
                    long ended = System.nanoTime();
                    Global.tempLog("bsl-literal-regression", "run=" + started
                        + " module=" + (resource != null ? resource.getURI() : null)
                        + " thread=" + Thread.currentThread().getName()
                        + " projectValidation=" + pass.projectValidation + " partial=" + pass.partialEditorValidation
                        + " complete=" + complete + " canceled=" + wasCanceled
                        + " totalUs=" + (ended - started) / 1_000 + " setupUs=" + setupNanos / 1_000
                        + " analysisUs=" + (analysisEnded - started - setupNanos) / 1_000
                        + " publishUs=" + publishNanos / 1_000 + " scheduleUs=" + preparationNanos / 1_000
                        + " pendingModules=" + pass.missingValidationModules.size()
                        + summary + timings.forwardingSummary());
                }
            }
        }
    }

    /** Временный режим сравнительного замера, читается один раз перед проверкой модуля. */
    private enum FormLookupMode
    {
        LEGACY, EXACT, CACHED;

        static FormLookupMode current()
        {
            var directory = Global.tempLogParent();
            if (directory == null)
                return CACHED;
            var file = directory.resolve("bsl-form-literal-measure-mode.txt"); //$NON-NLS-1$
            if (!Files.isRegularFile(file))
                return CACHED;
            try
            {
                return valueOf(Files.readString(file).strip().toUpperCase(Locale.ROOT));
            }
            catch (java.io.IOException | IllegalArgumentException failure)
            {
                return CACHED;
            }
        }
    }

    enum ValidationPhase
    {
        OTHER("other"), TYPES("types"), COMPLETENESS("completeness"), FLOW("flow"), STOCK("stock"),
        SOURCE("sourceResolution"), FOREIGN_LOAD("foreignLoad"), FOREIGN_WAIT("foreignWait"),
        EXPRESSION_TYPES("expressionTypeContext", TYPES), REFINED_TYPES("refinedExpressionTypes", TYPES),
        EDT_TYPES("edtExpressionTypes", TYPES), VARIABLE_TYPES("variableTypes", TYPES),
        TYPE_RESOLUTION("typeResolution", TYPES), TYPE_PROXY("typeProxyResolution", TYPES),
        REFINED_VARIABLE("refinedVariable", REFINED_TYPES),
        REFINED_VARIABLE_STATE("refinedVariableState", REFINED_TYPES),
        REFINED_METHOD_PLAN("refinedMethodPlan", REFINED_TYPES),
        REFINED_CALL("refinedCall", REFINED_TYPES),
        REFINED_QUERY_CALL("refinedQueryCall", REFINED_TYPES),
        REFINED_CALL_OUTPUT("refinedCallOutput", REFINED_TYPES),
        REFINED_FUNCTION_CALL("refinedFunctionCall", REFINED_TYPES),
        REFINED_RECEIVER("refinedReceiver", REFINED_TYPES),
        FULL_RECEIVER_IN_LIGHT_TYPE("fullReceiverInLightType", REFINED_TYPES),
        REFINED_COMPOSITION("refinedComposition", REFINED_TYPES),
        REFINED_ARGUMENTS("refinedArguments", REFINED_TYPES),
        REFINED_RETURNS("refinedReturns", REFINED_TYPES),
        REFINED_EXPORTED_CALL("refinedExportedCall", REFINED_TYPES),
        REFINED_INCOMING("refinedIncoming", REFINED_TYPES),
        REFINED_CALL_INDEX("refinedCallIndex", REFINED_TYPES),
        REFINED_MEMBER_LOOKUP("refinedMemberLookup", REFINED_TYPES),
        REFINED_PROPERTY("refinedProperty", REFINED_TYPES),
        REFINED_INDEX("refinedIndex", REFINED_TYPES),
        REFINED_STRUCTURE_WRITES("refinedStructureWrites", REFINED_TYPES),
        STRUCTURE_WRITE_PLAN("structureWritePlan", REFINED_METHOD_PLAN),
        STRUCTURE_READ_INDEX("structureReadIndex", REFINED_STRUCTURE_WRITES),
        STRUCTURE_READ_POINT("structureReadPoint", REFINED_STRUCTURE_WRITES),
        STRUCTURE_SELECT_WRITES("structureSelectWrites", REFINED_STRUCTURE_WRITES),
        STRUCTURE_FIELD_TYPES("structureFieldTypes", REFINED_STRUCTURE_WRITES),
        STRUCTURE_COPY_TYPE("structureCopyType", REFINED_STRUCTURE_WRITES),
        STRUCTURE_CLONE_MODEL("structureCloneModel", STRUCTURE_COPY_TYPE),
        STRUCTURE_COPY_CONTEXT("structureCopyContext", STRUCTURE_COPY_TYPE),
        STRUCTURE_BUILD_FIELDS("structureBuildFields", REFINED_STRUCTURE_WRITES),
        REFINED_PROPERTY_ANNOTATIONS("refinedPropertyAnnotations", REFINED_TYPES),
        REFINED_COLLECTION("refinedCollection", REFINED_TYPES),
        REFINED_COLLECTION_PLAN("refinedCollectionPlan", REFINED_TYPES),
        REFINED_COLUMN_CHANGES("refinedColumnChanges", REFINED_TYPES),
        REFINED_MERGE("refinedMerge", REFINED_TYPES),
        VARIABLE_USES("variableUses", FLOW), EXPRESSION_USES("expressionUses", FLOW),
        PARAMETER_USES("parameterForwarding", FLOW), CALL_USES("callUses", FLOW),
        ASSIGNMENT_INDEX("assignmentIndex", FLOW), USE_SEARCH("useSearch", FLOW),
        CALLER_NAME_INDEX("callerNameIndex", FLOW),
        LITERAL_CONTEXT("literalContext"), LITERAL_MATCH("literalMatch"), LITERAL_FINISH("literalFinish"),
        STOCK_OUTSIDE("stockOutside"),
        CALL_TARGET("callTarget", FLOW), PARAMETER_ROLES("parameterRoles", EXPRESSION_USES),
        EXPRESSION_REASSIGNMENT("expressionReassignment", EXPRESSION_USES),
        EXPRESSION_FILTER_ORIGIN("expressionFilterOrigin", EXPRESSION_USES),
        EXPRESSION_STRUCTURE_FILL("expressionStructureFill", EXPRESSION_USES),
        EXPRESSION_FORMAL_KEYS("expressionFormalKeys", EXPRESSION_USES),
        FORMAL_KEY_PARAMETER_TYPES("formalKeyParameterTypes", EXPRESSION_FORMAL_KEYS),
        FORMAL_KEY_TYPE_FILTER("formalKeyTypeFilter", EXPRESSION_FORMAL_KEYS),
        FORMAL_KEY_COMPOSITION("formalKeyComposition", EXPRESSION_FORMAL_KEYS),
        FORMAL_KEY_PLATFORM_NAMES("formalKeyPlatformNames", EXPRESSION_FORMAL_KEYS),
        FORMAL_KEY_PROPERTIES("formalKeyProperties", EXPRESSION_FORMAL_KEYS),
        FORMAL_KEY_CACHE_LOOKUP("formalKeyCacheLookup", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_CACHE_HIT("formalKeyCacheHit", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_CACHE_MISS("formalKeyCacheMiss", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_PROPERTY_LIST("formalKeyPropertyList", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_PLATFORM_FILTER("formalKeyPlatformFilter", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_ADD_UNIQUE("formalKeyAddUnique", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_REMEMBER_PROPERTY("formalKeyRememberProperty", FORMAL_KEY_PROPERTIES),
        FORMAL_KEY_PROPERTY_TYPES("formalKeyPropertyTypes", FORMAL_KEY_REMEMBER_PROPERTY),
        EXPRESSION_ARRAY("expressionArray", EXPRESSION_USES),
        EXPRESSION_FORWARD("expressionForward", EXPRESSION_USES),
        LITERAL_PARAMETER_REUSE("literalParameterReuse", CALL_USES),
        STRUCTURE_KEY_USES("structureKeyUses", COMPLETENESS),
        STRUCTURE_INSERT_OWNER("structureInsertOwner", SOURCE),
        PARAMETER_COVERAGE("parameterCoverage", COMPLETENESS),
        STOCK_APPROPRIATE("stockAppropriate", STOCK), STOCK_COMPUTE("stockCompute", STOCK),
        STOCK_CORRECT("stockCorrect", STOCK),
        STOCK_FORM_EXACT("stockFormExact", STOCK),
        STOCK_FORM_CATALOG_BUILD("stockFormCatalogBuild", STOCK_FORM_EXACT),
        COLUMN_APPLICABILITY("columnApplicability", STOCK_APPROPRIATE),
        COLUMN_APPLICABILITY_TYPES("columnApplicabilityTypes", COLUMN_APPLICABILITY),
        COLUMN_PROPOSAL_TABLES("columnProposalTables", STOCK_COMPUTE),
        COLUMN_PROPOSAL_TYPES("columnProposalTypes", COLUMN_PROPOSAL_TABLES),
        COLUMN_PROPOSAL_NAMES("columnProposalNames", STOCK_COMPUTE);

        private final String label;
        private final ValidationPhase group;

        ValidationPhase(String label)
        {
            this(label, null);
        }

        ValidationPhase(String label, ValidationPhase group)
        {
            this.label = label;
            this.group = group;
        }

        boolean within(ValidationPhase phase)
        {
            for (ValidationPhase current = this; current != null; current = current.group)
                if (current == phase)
                    return true;
            return false;
        }
    }

    /** Время относится только к текущей фазе, включая ожидание; вложенная фаза временно её заменяет. */
    private static final class ValidationTimings
    {
        private static final ValidationPhase[] PHASES = ValidationPhase.values();
        private final long[] nanos = new long[PHASES.length];
        private final int[] entries = new int[PHASES.length];
        private final long[] inclusiveNanos = new long[PHASES.length];
        private final FormLookupMode formLookupMode;
        private long incomingUnionCandidates;
        private long incomingUnionUnique;
        private int incomingUnionMax;
        private long propertySourceHits;
        private long propertySourceMisses;
        private final Map<String, StockProviderTiming> providers = new LinkedHashMap<>();
        private long literals;
        private long literalsWithIssues;
        private long slowestLiteralNanos;
        private int slowestLiteralOffset = -1;
        private long targetHits;
        private long structureInsertReceiverSkips;
        private long stockFormExactAccepted;
        private long stockFormCacheHits;
        private long stockFormCacheMisses;
        private long stockFormCatalogBuilds;
        private long parameters;
        private long foreignParameters;
        private long repeatedParameters;
        private long parameterBranches;
        private long unsupportedParameterReads;
        private long useCandidates;
        private long repeatedCalls;
        private long aliasSteps;
        private long reassignmentCandidates;
        private long filterOriginCandidates;
        private long formalKeyTypes;
        private long formalKeyStructureTypes;
        private final Set<Type> formalKeyVisitedTypes = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<ContextDef> formalKeyVisitedContexts = Collections.newSetFromMap(new IdentityHashMap<>());
        private long formalKeyContextVisits;
        private long formalKeyProperties;
        private long formalKeyTemplates;
        private long formalKeyPlatformProperties;
        private long formalKeyCacheUnstored;
        private long formalKeyCacheReusedProperties;
        private long formalKeyPropertyTypeMerges;
        private long formalKeyPropertyTypeReuses;
        private long formalKeyDirectTypeItems;
        private long formalKeyProxyCacheHits;
        private long formalKeyProxyCacheMisses;
        private long formalKeyUnresolvedProxies;
        private long formalKeyTypeAdds;
        private long formalKeyTypeDuplicates;
        private long literalParameterScans;
        private long literalParameterRestrictions;
        private long literalParameterFlagHits;
        private long exportedLiteralFlagOn;
        private long exportedLiteralFlagOff;
        private long exportedLiteralFlagUnknown;
        private long exportedLiteralLookupNanos;
        private long exportedLiteralParameterSkips;
        private long exportedLiteralSourceSkips;
        private long literalCapabilityChecks;
        private long literalCapabilityNanos;
        private long literalParameterInconclusive;
        private long literalParameterUnrestricted;
        private long literalParameterReuses;
        private int maxAliasSteps;
        private long callLimitStops;
        private int parameterDepth;
        private int maxParameterDepth;
        private ValidationPhase current = ValidationPhase.OTHER;
        private final long started;
        private long since;

        ValidationTimings(long started)
        {
            this(started, FormLookupMode.CACHED);
        }

        ValidationTimings(long started, FormLookupMode formLookupMode)
        {
            this.formLookupMode = formLookupMode;
            this.started = started;
            since = started;
        }

        <T> T measure(ValidationPhase phase, Supplier<T> action)
        {
            entries[phase.ordinal()]++;
            ValidationPhase previous = current;
            if (previous == phase)
                return action.get();
            switchTo(phase);
            try
            {
                return action.get();
            }
            finally
            {
                switchTo(previous);
            }
        }

        /** Полное время операции, включая вложенные фазы, учтённые в других группах. */
        <T> T measureWithNestedTime(ValidationPhase phase, Supplier<T> action)
        {
            long started = System.nanoTime();
            try
            {
                return measure(phase, action);
            }
            finally
            {
                inclusiveNanos[phase.ordinal()] += System.nanoTime() - started;
            }
        }

        private void switchTo(ValidationPhase phase)
        {
            long now = System.nanoTime();
            nanos[current.ordinal()] += now - since;
            current = phase;
            since = now;
        }

        String forwardingSummary()
        {
            var result = new StringBuilder().append(" literals=").append(literals)
                .append(" literalsWithIssues=").append(literalsWithIssues)
                .append(" slowestLiteralOffset=").append(slowestLiteralOffset)
                .append(" slowestLiteralUs=").append(slowestLiteralNanos / 1_000)
                .append(" callTargetHits=").append(targetHits).append(" parameters=").append(parameters)
                .append(" foreignParameters=").append(foreignParameters)
                .append(" repeatedParameters=").append(repeatedParameters)
                .append(" parameterBranches=").append(parameterBranches)
                .append(" unsupportedParameterReads=").append(unsupportedParameterReads)
                .append(" maxParameterDepth=").append(maxParameterDepth)
                .append(" useCandidates=").append(useCandidates)
                .append(" repeatedCalls=").append(repeatedCalls)
                .append(" aliasSteps=").append(aliasSteps).append(" maxAliasSteps=").append(maxAliasSteps)
                .append(" reassignmentCandidates=").append(reassignmentCandidates)
                .append(" filterOriginCandidates=").append(filterOriginCandidates)
                .append(" formalKeyTypes=").append(formalKeyTypes)
                .append(" formalKeyStructureTypes=").append(formalKeyStructureTypes)
                .append(" formalKeyContextVisits=").append(formalKeyContextVisits)
                .append(" formalKeyUniqueTypes=").append(formalKeyVisitedTypes.size())
                .append(" formalKeyUniqueContexts=").append(formalKeyVisitedContexts.size())
                .append(" formalKeyRepeatedTypeVisits=").append(formalKeyContextVisits - formalKeyVisitedTypes.size())
                .append(" formalKeyRepeatedContextVisits=").append(formalKeyContextVisits - formalKeyVisitedContexts.size())
                .append(" formalKeyProperties=").append(formalKeyProperties)
                .append(" formalKeyTemplates=").append(formalKeyTemplates)
                .append(" formalKeyPlatformProperties=").append(formalKeyPlatformProperties)
                .append(" formalKeyCacheHits=").append(entries[ValidationPhase.FORMAL_KEY_CACHE_HIT.ordinal()])
                .append(" formalKeyCacheMisses=").append(entries[ValidationPhase.FORMAL_KEY_CACHE_MISS.ordinal()])
                .append(" formalKeyCacheUnstored=").append(formalKeyCacheUnstored)
                .append(" formalKeyCacheReusedProperties=").append(formalKeyCacheReusedProperties)
                .append(" formalKeyPropertyTypeMerges=").append(formalKeyPropertyTypeMerges)
                .append(" formalKeyPropertyTypeReuses=").append(formalKeyPropertyTypeReuses)
                .append(" formalKeyDirectTypeItems=").append(formalKeyDirectTypeItems)
                .append(" formalKeyProxyCacheHits=").append(formalKeyProxyCacheHits)
                .append(" formalKeyProxyCacheMisses=").append(formalKeyProxyCacheMisses)
                .append(" formalKeyUnresolvedProxies=").append(formalKeyUnresolvedProxies)
                .append(" formalKeyTypeAdds=").append(formalKeyTypeAdds)
                .append(" formalKeyTypeDuplicates=").append(formalKeyTypeDuplicates)
                .append(" literalParameterScans=").append(literalParameterScans)
                .append(" literalParameterRestrictions=").append(literalParameterRestrictions)
                .append(" literalParameterFlagHits=").append(literalParameterFlagHits)
                .append(" exportedLiteralFlagOn=").append(exportedLiteralFlagOn)
                .append(" exportedLiteralFlagOff=").append(exportedLiteralFlagOff)
                .append(" exportedLiteralFlagUnknown=").append(exportedLiteralFlagUnknown)
                .append(" exportedLiteralLookupUs=").append(exportedLiteralLookupNanos / 1_000)
                .append(" exportedLiteralParameterSkips=").append(exportedLiteralParameterSkips)
                .append(" exportedLiteralSourceSkips=").append(exportedLiteralSourceSkips)
                .append(" literalCapabilityChecks=").append(literalCapabilityChecks)
                .append(" literalCapabilityUs=").append(literalCapabilityNanos / 1_000)
                .append(" literalParameterInconclusive=").append(literalParameterInconclusive)
                .append(" literalParameterUnrestricted=").append(literalParameterUnrestricted)
                .append(" literalParameterReuses=").append(literalParameterReuses)
                .append(" forwardingCallLimitStops=").append(callLimitStops);
            providers.forEach((name, timing) -> result.append(' ').append(name).append("={checks=")
                .append(timing.checks).append(",appropriate=").append(timing.appropriate)
                .append(",us=").append(timing.nanos / 1_000).append('}'));
            return result.toString();
        }

        private static final class StockProviderTiming
        {
            long checks;
            long appropriate;
            long nanos;
        }

        String summary(long ended)
        {
            nanos[current.ordinal()] += ended - since;
            StringBuilder result = new StringBuilder();
            for (ValidationPhase phase : PHASES)
            {
                long elapsed = nanos[phase.ordinal()];
                int calls = entries[phase.ordinal()];
                for (ValidationPhase detail : PHASES)
                    if (detail != phase && detail.within(phase))
                    {
                        elapsed += nanos[detail.ordinal()];
                        // Верхние счётчики включают только прежние фазы первого уровня.
                        if ((phase == ValidationPhase.TYPES || phase == ValidationPhase.FLOW) && detail.group == phase)
                            calls += entries[detail.ordinal()];
                    }
                result.append(' ').append(phase.label).append("Us=").append(elapsed / 1_000);
                if (phase != ValidationPhase.OTHER)
                    result.append(' ').append(phase.label).append("Calls=").append(calls);
            }
            var legacyFormProvider = providers.get(STOCK_FORM_PROVIDER);
            result.append(" stockFormLegacyUs=").append(legacyFormProvider == null ? 0 : legacyFormProvider.nanos / 1_000)
                .append(" stockFormLegacyAppropriate=").append(legacyFormProvider == null ? 0 : legacyFormProvider.appropriate)
                .append(" refinedOtherUs=").append(nanos[ValidationPhase.REFINED_TYPES.ordinal()] / 1_000)
                .append(" structureWriteOtherUs=").append(nanos[ValidationPhase.REFINED_STRUCTURE_WRITES.ordinal()] / 1_000)
                .append(" expressionUsesOtherUs=").append(nanos[ValidationPhase.EXPRESSION_USES.ordinal()] / 1_000)
                .append(" expressionFormalKeysWallUs=")
                .append(inclusiveNanos[ValidationPhase.EXPRESSION_FORMAL_KEYS.ordinal()] / 1_000)
                .append(" formalKeyParameterTypesWallUs=")
                .append(inclusiveNanos[ValidationPhase.FORMAL_KEY_PARAMETER_TYPES.ordinal()] / 1_000)
                .append(" formalKeyCacheHitWallUs=").append(inclusiveNanos[ValidationPhase.FORMAL_KEY_CACHE_HIT.ordinal()] / 1_000)
                .append(" formalKeyCacheMissWallUs=").append(inclusiveNanos[ValidationPhase.FORMAL_KEY_CACHE_MISS.ordinal()] / 1_000)
                .append(" formalKeyPropertyTypesWallUs=")
                .append(inclusiveNanos[ValidationPhase.FORMAL_KEY_PROPERTY_TYPES.ordinal()] / 1_000)
                .append(" incomingUnionCandidates=").append(incomingUnionCandidates)
                .append(" incomingUnionUnique=").append(incomingUnionUnique)
                .append(" incomingUnionMax=").append(incomingUnionMax)
                .append(" propertySourceHits=").append(propertySourceHits)
                .append(" propertySourceMisses=").append(propertySourceMisses)
                .append(" structureInsertReceiverSkips=").append(structureInsertReceiverSkips)
                .append(" stockFormExactAccepted=").append(stockFormExactAccepted)
                .append(" stockFormCacheHits=").append(stockFormCacheHits)
                .append(" stockFormCacheMisses=").append(stockFormCacheMisses)
                .append(" stockFormCatalogBuilds=").append(stockFormCatalogBuilds);
            return result.toString();
        }
    }

    static long currentLiteralValidationRun()
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        return timings == null ? 0 : timings.started;
    }

    static <T> T measureLiteralValidationModulePreparation(URI dependency, boolean waiting, Supplier<T> action)
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        if (timings == null)
            return action.get();
        long started = System.nanoTime();
        try
        {
            return timings.measure(waiting ? ValidationPhase.FOREIGN_WAIT : ValidationPhase.FOREIGN_LOAD, action);
        }
        finally
        {
            long elapsed = System.nanoTime() - started;
            Global.tempLog("bsl-literal-regression-dependencies", "run=" + timings.started
                + " dependency=" + dependency + " operation=" + (waiting ? "wait" : "load")
                + " elapsedUs=" + elapsed / 1_000);
        }
    }

    static boolean formProviderCacheEnabled()
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        return timings == null || timings.formLookupMode == FormLookupMode.CACHED;
    }

    static List<TypeItem> measureLiteralValidationEdtTypes(Supplier<List<TypeItem>> action)
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        return timings == null ? action.get() : timings.measure(ValidationPhase.EDT_TYPES, action);
    }

    static <T> T measureRefinedTypes(ValidationPhase phase, Supplier<T> action)
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        return timings != null && timings.current.within(ValidationPhase.REFINED_TYPES)
            ? timings.measure(phase, action) : action.get();
    }

    static <T> T measureStockColumnProposals(ValidationPhase phase, Supplier<T> action)
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        return timings != null && timings.current.within(ValidationPhase.STOCK)
            ? timings.measure(phase, action) : action.get();
    }

    static void recordIncomingTypeUnion(long candidates, int unique)
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        if (timings != null)
        {
            timings.incomingUnionCandidates += candidates;
            timings.incomingUnionUnique += unique;
            timings.incomingUnionMax = Math.max(timings.incomingUnionMax, unique);
        }
    }

    static void recordPropertySourceLookup(boolean hit)
    {
        ValidationTimings timings = VALIDATION_TIMINGS.get();
        if (timings == null)
            return;
        if (hit)
            timings.propertySourceHits++;
        else
            timings.propertySourceMisses++;
    }

    /** Общий поиск формы для строковых подсказок и штатного вычислителя типов EDT. */
    static BasicForm basicFormByName(String fullName, XtextResource resource)
    {
        return new Analysis(resource, false, false, "", -1).basicFormByName(fullName); //$NON-NLS-1$
    }

    /** Основная форма объекта по имени роли; null, если роль неизвестна или форма не назначена. */
    static BasicForm roleForm(MdObject owner, String role)
    {
        String feature = STANDARD_FORMS.get(lower(role));
        EStructuralFeature structural = feature == null ? null : owner.eClass().getEStructuralFeature(feature);
        return structural != null && owner.eGet(structural) instanceof BasicForm form ? form : null;
    }

    /**
     * ПроверитьВыраженияУровня из ирКлсПолеТекстаПрограммы: только непустой полный список,
     * элементы через запятую, у сортировки — имя до первого пробела.
     */
    public static List<String> unknownLiteralValues(StringLiteral literal, BooleanSupplier canceled)
    {
        return unknownLiteralValues(literal, canceled, new Pass());
    }

    /**
     * То же в общем проходе {@code pass}: одна проверка модуля — один проход, общий для всех его литералов.
     * Проход хранит ссылки на узлы AST — не переживает проверку модуля.
     */
    public static List<String> unknownLiteralValues(StringLiteral literal, BooleanSupplier canceled, Pass pass)
    {
        return unknownLiteralParts(literal, canceled, pass).stream().map(UnknownLiteralPart::value).toList();
    }

    /** Элемент списка и его диапазон в исходном тексте модуля; offset == -1, если диапазон недоступен. */
    public record UnknownLiteralPart(String value, int offset, int length, FormMemberCollection formCollection)
    {
    }

    public static List<UnknownLiteralPart> unknownLiteralParts(StringLiteral literal, BooleanSupplier canceled, Pass pass)
    {
        return unknownLiteralParts(literal, canceled, pass, null);
    }

    /** Исходная строка, которая однозначно достигает чтения переменной в текущем модуле. */
    public static StringLiteral assignedStringLiteral(Expression expression, Pass pass, BooleanSupplier canceled)
    {
        if (expression instanceof StringLiteral literal)
            return literal;
        if (!(expression instanceof StaticFeatureAccess) || !(expression.eResource() instanceof XtextResource resource))
            return null;
        Analysis analysis = new Analysis(resource, false, false, "", offsetOf(expression), pass); //$NON-NLS-1$
        analysis.canceled = canceled;
        analysis.assignmentIndexConsumer = "form-member-check"; //$NON-NLS-1$
        return analysis.assignedStringLiteral(expression);
    }

    static Expression columnTypeDescriptionOrigin(StaticFeatureAccess access, Pass pass)
    {
        if (!(access.eResource() instanceof XtextResource resource))
            return null;
        Analysis analysis = new Analysis(resource, false, false, "", 0, pass); //$NON-NLS-1$
        analysis.assignmentIndexConsumer = "column-value-types"; //$NON-NLS-1$
        return analysis.assignedExpression(access);
    }

    /** Тип из Метаданные.Вид.Объект.Реквизиты.Имя.Тип, в том числе через переменную коллекции. */
    static List<TypeItem> metadataAttributeColumnTypes(DynamicFeatureAccess access, Pass pass)
    {
        if (!in(access.getName(), "Тип", "Type") || !(access.getSource() instanceof DynamicFeatureAccess attribute)
            || !(access.eResource() instanceof XtextResource resource))
            return List.of();
        Analysis analysis = new Analysis(resource, false, false, "", 0, pass); //$NON-NLS-1$
        analysis.assignmentIndexConsumer = "column-value-types"; //$NON-NLS-1$
        Expression source = analysis.assignedExpression(attribute.getSource());
        if (!(source instanceof DynamicFeatureAccess attributes) || !in(attributes.getName(), "Реквизиты", "Attributes")
            || !(attributes.getSource() instanceof DynamicFeatureAccess object)
            || !(object.getSource() instanceof DynamicFeatureAccess kind)
            || !(kind.getSource() instanceof StaticFeatureAccess metadata)
            || !in(metadata.getName(), "Метаданные", "Metadata")
            || metadata.getFeatureEntries().stream().anyMatch(entry -> entry.getFeature() instanceof Variable))
            return List.of();
        String collection = kind.getName();
        if (collection == null || object.getName() == null || attribute.getName() == null)
            return List.of();
        String metadataKind = MdTypeMapping.managerPluralNames().stream()
            .filter(collection::equalsIgnoreCase).findFirst().map(MdTypeMapping::ruPluralToRu)
            .orElseGet(() -> MdTypeMapping.FOLDER_TO_RU.keySet().stream()
                .filter(collection::equalsIgnoreCase).findFirst().orElse(null));
        if (metadataKind == null)
            return List.of();
        MdObject owner = analysis.mdByKind(metadataKind, object.getName());
        if (owner != null)
            for (Object child : list(owner, "attributes")) //$NON-NLS-1$
                if (child instanceof BasicFeature feature
                    && attribute.getName().equalsIgnoreCase(feature.getName()) && feature.getType() != null)
                    return List.copyOf(feature.getType().getTypes());
        return List.of();
    }

    /**
     * Полнота колонок выражения: неизвестное {@code Добавить} и план запроса.
     * Шаблон «ИмяКолонки» в расчёте не участвует.
     */
    static boolean columnSetComplete(Expression expression)
    {
        if (expression == null || !(expression.eResource() instanceof XtextResource resource))
            return false;
        try
        {
            Analysis analysis = new Analysis(resource, false, false, "", 0, rowColumnPass(resource)); //$NON-NLS-1$
            analysis.validation = true;
            Expression owner = analysis.columnListOwner(expression);
            return analysis.columnComposition(analysis.typesOf(owner), owner).complete();
        }
        catch (org.eclipse.core.runtime.OperationCanceledException | java.util.concurrent.CancellationException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return false;
        }
    }

    static boolean hasArbitraryMemberReceiver(Expression expression)
    {
        if (expression == null || !(expression.eResource() instanceof XtextResource resource))
            return false;
        Analysis analysis = new Analysis(resource, false, false, "", 0, new Pass()); //$NON-NLS-1$
        analysis.validation = true;
        return analysis.hasArbitraryMemberReceiver(expression, 0);
    }

    private record RowColumnPass(int typesGeneration, Pass pass) {}

    private static final class RowColumnPasses
    {
        // Контекст проверки общий, а индексы Pass изменяются в потоке проводимой проверки.
        private final Map<Thread, RowColumnPass> passes = new ConcurrentHashMap<>();
    }

    static Pass rowColumnPass(XtextResource resource)
    {
        var holder = resource instanceof BslResource bsl ? bsl.getContextHolder() : null;
        if (holder == null || org.eclipse.swt.widgets.Display.getCurrent() != null
            || BslStructureInsertCommentTypes.interactiveTypesActive())
            return new Pass();
        var context = (RowColumnPasses)holder.getContext()
            .computeIfAbsent(ROW_COLUMN_PASSES, ignored -> new RowColumnPasses());
        int generation = BslDocCommentComputedTypes.typesGeneration();
        return context.passes.compute(Thread.currentThread(), (thread, previous) -> {
            if (previous != null && previous.typesGeneration() == generation)
                return previous;
            Pass pass = new Pass();
            pass.treeColumns = new Analysis.TreeColumns();
            return new RowColumnPass(generation, pass);
        }).pass();
    }

    static Environments memberValidationEnvironments(Expression access)
    {
        Environmental owner = EcoreUtil2.getContainerOfType(access, Environmental.class);
        Environments environments = owner != null ? owner.environments() : Environments.ALL;
        if (access.eResource() instanceof XtextResource resource && resource.getResourceServiceProvider() != null)
        {
            IBslPreferences preferences = resource.getResourceServiceProvider().get(IBslPreferences.class);
            if (preferences != null && environments != null)
                return preferences.getLoadEnvs(access).intersect(environments);
        }
        return environments != null ? environments : Environments.ALL;
    }

    private static List<TypeItem> columnRowTypes(List<TypeItem> receiverTypes)
    {
        List<TypeItem> rows = withoutUndefined(receiverTypes);
        return rows.stream().allMatch(BslLiteralValues::isColumnRow) ? rows : List.of();
    }

    static List<TypeItem> withoutUndefined(List<TypeItem> types)
    {
        return types.stream().filter(type -> !"Undefined".equals(McoreUtil.getTypeName(type))).toList(); //$NON-NLS-1$
    }

    static DynamicFeatureAccessComputerHook.PropertyComposition describeDeclaredTableColumns(FormalParam parameter,
        List<TypeItem> tables, XtextResource resource)
    {
        Method method = EcoreUtil2.getContainerOfType(parameter, Method.class);
        Module module = EcoreUtil2.getContainerOfType(parameter, Module.class);
        String tableType = McoreUtil.getTypeName(tables.get(0));
        var declaration = documentedParameterTable(parameter, method, module, tableType);
        var definition = declaration == null ? null : declaration.definition();
        List<String> documented = definition == null ? List.of() : closedDocumentedColumnNames(definition);
        boolean complete = !documented.isEmpty()
            && tables.stream().allMatch(table -> tableType.equals(McoreUtil.getTypeName(table)));
        if (complete)
            return new DynamicFeatureAccessComputerHook.PropertyComposition(documented, true);
        Analysis analysis = new Analysis(resource, false, true, "", 0, new Pass()); //$NON-NLS-1$
        analysis.validation = true;
        List<String> names = analysis.columns(tables);
        // Явное описание с открытым составом не заменяется выводом по вызовам.
        boolean completeFromCalls = definition == null && analysis.hasCompleteIncomingColumns(parameter, names);
        var source = declaration == null ? null : declaration.openSource();
        return new DynamicFeatureAccessComputerHook.PropertyComposition(names, completeFromCalls, false, List.of(),
            null, source);
    }

    private record DocumentedParameterTable(BslStructureInsertCommentTypes.ParameterDocumentation documentation,
        TypeSection.TypeDefinition definition)
    {
        DynamicFeatureAccessComputerHook.CompositionSource openSource()
        {
            if (definition.getFieldDefinitionExtension().stream().noneMatch(OpenReturnKind::isOpenField))
                return null;
            Method source = documentation.sourceMethod();
            return source == null ? null : BslStructureInsertCommentTypes.openFieldSource(source, definition);
        }
    }

    private static List<String> closedDocumentedColumnNames(TypeSection.TypeDefinition definition)
    {
        var fields = definition.getFieldDefinitionExtension();
        if (definition.getLinkToExtensionFields() != null || fields.stream().anyMatch(OpenReturnKind::isOpenField))
            return List.of();
        return fields.stream().map(TypeSection.FieldDefinition::getName).toList();
    }

    private static DocumentedParameterTable documentedParameterTable(FormalParam parameter, Method method, Module module,
        String tableType)
    {
        if (method == null || module == null)
            return null;
        var kind = "ValueTable".equals(tableType) ? OpenReturnKind.VALUE_TABLE : OpenReturnKind.VALUE_TREE; //$NON-NLS-1$
        boolean oldFormat = BslStructureInsertCommentTypes.oldCommentFormat(module);
        var documentation = BslStructureInsertCommentTypes.parameterDocumentation(method, module, oldFormat);
        var definition = kind.parameterType(documentation.comment(), parameter);
        if (definition == null && !oldFormat)
        {
            documentation = BslStructureInsertCommentTypes.parameterDocumentation(method, module, true);
            definition = kind.parameterType(documentation.comment(), parameter);
        }
        return definition == null ? null : new DocumentedParameterTable(documentation, definition);
    }

    static DynamicFeatureAccessComputerHook.PropertyComposition describeDynamicColumns(Expression expression,
        List<TypeItem> receiverTypes, XtextResource resource, boolean rows)
    {
        return describeDynamicColumns(expression, receiverTypes, resource, rows, null);
    }

    static DynamicFeatureAccessComputerHook.PropertyComposition describeDynamicColumns(Expression expression,
        List<TypeItem> receiverTypes, XtextResource resource, boolean rows, BooleanSupplier canceled)
    {
        Analysis analysis = new Analysis(resource, false, true, "", 0, //$NON-NLS-1$
            canceled == null ? rowColumnPass(resource) : new Pass());
        analysis.validation = true;
        analysis.canceled = canceled;
        analysis.traceColumnInsertions = canceled != null;
        receiverTypes = withoutUndefined(receiverTypes);
        if (expression == null || receiverTypes.isEmpty())
            return new DynamicFeatureAccessComputerHook.PropertyComposition(analysis.columns(receiverTypes), false);
        if (receiverTypes.stream().allMatch(BslLiteralValues::isColumnTable))
            return describeColumnComposition(analysis, receiverTypes, analysis.columnCompositionAtOwner(receiverTypes, expression));
        Expression owner = analysis.columnListOwner(expression);
        List<TypeItem> types = rows ? columnRowTypes(receiverTypes) : withoutUndefined(analysis.typesOf(owner));
        if (types.isEmpty())
            return new DynamicFeatureAccessComputerHook.PropertyComposition(analysis.columns(receiverTypes), false);
        return describeColumnComposition(analysis, types, analysis.columnComposition(types, owner));
    }

    private static DynamicFeatureAccessComputerHook.PropertyComposition describeColumnComposition(Analysis analysis,
        List<TypeItem> types, ColumnComposition composition)
    {
        List<String> aliases = new ArrayList<>();
        for (Property column : analysis.columnProperties(types))
        {
            if (obsoleteColumn(composition, column))
                continue;
            addUnique(aliases, column.getName());
            addUnique(aliases, column.getNameRu());
        }
        if (composition.columnSource() != null)
            for (Property column : analysis.columnProperties(analysis.typesOf(composition.columnSource())))
            {
                if (obsoleteColumn(composition, column))
                    continue;
                addUnique(aliases, column.getName());
                addUnique(aliases, column.getNameRu());
            }
        return new DynamicFeatureAccessComputerHook.PropertyComposition(composition.names(), composition.complete(),
            composition.independentOfReceiver(), List.copyOf(aliases), composition.constructor(), composition.incompleteSource(),
            List.of(), composition.documentedColumns());
    }

    private static boolean obsoleteColumn(ColumnComposition composition, Property column)
    {
        var documentation = composition.documentedColumns();
        return documentation != null && (documentation.obsolete(column.getName()) || documentation.obsolete(column.getNameRu()));
    }

    static DynamicFeatureAccessComputerHook.PropertyComposition describeQueryMembers(List<TypeItem> types)
    {
        Set<String> names = new LinkedHashSet<>();
        Set<String> aliases = new LinkedHashSet<>();
        boolean complete = !types.isEmpty() && types.stream().allMatch(BslQueryResultTypes::hasCompleteQueryMembers);
        for (TypeItem item : types)
        {
            var selection = BslQueryResultTypes.selectionComposition(item);
            if (selection != null)
            {
                names.addAll(selection.names());
                aliases.addAll(selection.aliases());
            }
            else if (item instanceof Type type && !type.eIsProxy() && type.getContextDef() != null)
                for (Property property : type.getContextDef().getProperties())
                    if (!property.eIsProxy() && !isPropertyNameTemplate(property))
                    {
                        names.add(dualName(property));
                        if (property.getName() != null)
                            aliases.add(property.getName());
                    }
        }
        return new DynamicFeatureAccessComputerHook.PropertyComposition(List.copyOf(names), complete, false, List.copyOf(aliases));
    }

    /** Колонки коллекции Строки имеют тот же состав, что и у исходного дерева. */
    static DynamicFeatureAccessComputerHook.PropertyComposition describeValueTreeRows(Expression access,
        Expression proposedOwner, List<TypeItem> collectionTypes, XtextResource resource)
    {
        Analysis analysis = new Analysis(resource, false, true, "", 0, new Pass()); //$NON-NLS-1$
        analysis.validation = true;
        Expression rows = analysis.assignedExpression(access);
        Expression owner = analysis.sourceTree(proposedOwner != null ? proposedOwner : access, proposedOwner == null);
        List<TypeItem> types = analysis.typesOf(owner);
        ColumnComposition composition = !types.isEmpty()
            && types.stream().allMatch(type -> "ValueTree".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
                ? analysis.columnCompositionAtOwner(types, owner) : null;
        // Состав у чтения переменной может содержать колонки, добавленные после присваивания.
        List<String> assignedColumns = composition != null && rows != access ? analysis.columns(collectionTypes) : List.of();
        boolean complete = composition != null && composition.complete() && assignedColumns.stream()
            .allMatch(name -> composition.names().stream().anyMatch(name::equalsIgnoreCase));
        return composition == null ? null
            : new DynamicFeatureAccessComputerHook.PropertyComposition(composition.names(), complete, complete,
                List.of(), null, composition.incompleteSource());
    }

    static boolean isColumnTable(TypeItem type)
    {
        return type != null && in(McoreUtil.getTypeName(type), "ValueTable", "ValueTree"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isMetadataObjectSource(EObject source)
    {
        return source instanceof MdObject || source != null && EcoreUtil2.getContainerOfType(source, MdObject.class) != null;
    }

    /** Проверяет готовую модель типа и его элементов перед поиском имён для подсказки. */
    static boolean canDescribeDynamicProperties(TypeItem item, EObject context, XtextResource resource)
    {
        return canDescribeDynamicProperties(item, context, resource, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static boolean canDescribeDynamicProperties(TypeItem item, EObject context, XtextResource resource,
        Set<TypeItem> active)
    {
        if (!(ForeignModuleModel.resolveForHint(item, resource) instanceof TypeItem resolved) || !active.add(resolved))
            return false;
        try
        {
            if (isScalarPropertyType(resolved) || DynamicFeatureAccessComputerHook.isFixedMetadataPropertyType(resolved))
                return false;
            if (BslTemplateTypes.hasCompleteSpreadsheetCollection(resolved)
                || DynamicFeatureAccessComputerHook.hasKnownDynamicProperties(resolved)
                || BslQueryResultTypes.queryResultColumnCollection(resolved) != null)
                return true;
            if (resolved.eIsProxy())
                return false;
            if (resolved instanceof TypeSet set)
                return set.types(context).stream().anyMatch(type -> canDescribeDynamicProperties(type, context, resource, active));
            if (!(resolved instanceof Type type))
                return false;
            ContextDef definition = type.getContextDef();
            if (DynamicFeatureAccessComputerHook.isRuntimePropertyModelOwner(type, context)
                || definition != null && definition.allProperties().stream().anyMatch(property ->
                    isPropertyNameTemplate(property)
                        || property instanceof DerivedProperty derived && isBslPropertySource(derived.getSource())))
                return true;
            TypeContainer elements = collectionElements(type);
            return elements != null && elements.allTypes().stream()
                .anyMatch(element -> canDescribeDynamicProperties(element, context, resource, active));
        }
        finally
        {
            active.remove(resolved);
        }
    }

    private static boolean isScalarPropertyType(TypeItem type)
    {
        return in(McoreUtil.getTypeName(type), "Boolean", "Number", "String", "Date", "Undefined", "Null"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
    }

    private static boolean isBslPropertySource(EObject source)
    {
        return source instanceof BslDerivedPropertySource || source != null && source.eResource() instanceof BslResource;
    }

    private static TypeContainer collectionElements(Type type)
    {
        return "ValueTree".equals(type.getName()) //$NON-NLS-1$
            ? ValueTreeDynamicContextDefProvider.getValueTreeCollectionElementType(type)
            : type.getCollectionElementTypes();
    }

    static DynamicFeatureAccessComputerHook.PropertyComposition modelDynamicProperties(List<TypeItem> types,
        EObject context, Expression expression, Expression proposalOwner, XtextResource resource, Form concreteForm)
    {
        Analysis analysis = new Analysis(resource, false, true, "", 0, new Pass()); //$NON-NLS-1$
        if (concreteForm != null)
            return analysis.formMemberComposition(concreteForm, FormMemberCollection.ATTRIBUTES);
        var collection = BslFormDynamicNames.collectionType(types);
        if (collection != null)
        {
            Form form = analysis.formCollectionOwner(context, expression, proposalOwner, collection);
            if (form != null)
                return analysis.formMemberComposition(form, collection);
        }
        var formSchema = analysis.localFormSchema(expression != null ? expression : context);
        if (!formSchema.complete() && types.stream().map(McoreUtil::getTypeName)
            .anyMatch(DynamicFeatureAccessComputerHook::isExtensibleFormData))
        {
            var external = analysis.externalFormSchema(context, expression, proposalOwner);
            if (external.complete() || formSchema.source() == null)
                formSchema = external;
        }
        return analysis.dynamicPropertyModel(types, context, Collections.newSetFromMap(new IdentityHashMap<>()), formSchema);
    }

    public static boolean missingFormMember(XtextResource resource, Form form, FormMemberCollection collection,
        String name, Pass pass, BooleanSupplier canceled)
    {
        var analysis = new Analysis(resource, false, true, "", 0, pass); //$NON-NLS-1$
        analysis.canceled = canceled;
        return analysis.formMemberComposition(form, collection).missing(name);
    }

    public record ExternalFormAttribute(Form form, DynamicFeatureAccess attribute) {}

    /** Корневой реквизит в цепочке обращения к данным конкретной формы. */
    public static ExternalFormAttribute externalFormAttribute(Expression expression,
        java.util.function.Function<Expression, List<TypeItem>> types)
    {
        Expression current = expression;
        while (current instanceof DynamicFeatureAccess || current instanceof IndexAccess)
        {
            if (current instanceof DynamicFeatureAccess access)
            {
                Expression owner = access.getSource();
                Form form = owner == null ? null : BslFormDynamicNames.concreteForm(types.apply(owner));
                if (form != null)
                    return new ExternalFormAttribute(form, access);
                current = owner;
            }
            else
                current = ((IndexAccess)current).getSource();
        }
        return null;
    }

    public static boolean missingFormDataProperty(DynamicFeatureAccess access, DynamicFeatureAccessComputer computer,
        List<TypeItem> receiverTypes, Environments environments)
    {
        Expression receiver = access.getSource();
        if (receiver == null || !(access.eResource() instanceof XtextResource resource) || receiverTypes == null
            || receiverTypes.stream().noneMatch(type -> DynamicFeatureAccessComputerHook.isExtensibleFormData(McoreUtil.getTypeName(type))))
            return false;
        DynamicFeatureAccessComputerHook.PropertyComposition composition;
        try
        {
            composition = DynamicFeatureAccessComputerHook.describeDynamicProperties(receiver, receiver, null,
                receiverTypes, resource, environments);
        }
        catch (BslStructureInsertCommentTypes.ExpressionTypesPending pending)
        {
            return false;
        }
        boolean missing = composition != null && composition.missing(access.getName())
            && !BslFormDynamicNames.knownProperty(computer.getLastObject(access, environments, true), access.getName());
        if (missing)
            BslFormDynamicNames.rememberConfirmedNames(access, access.getName(), composition.names());
        return missing;
    }

    static boolean isColumnRow(TypeItem type)
    {
        return type != null && isColumnRowName(McoreUtil.getTypeName(type));
    }

    static boolean isColumnRowName(String name)
    {
        return in(name, "ValueTableRow", "ValueTreeRow", "FormDataCollectionItem"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    /**
     * Литерал вне вызова, создания объекта и индекса: сообщения штатных провайдеров проверки
     * ({@code IAvailableStringLiteralServiceProvider.validate} — типы по аннотации, ОписаниеТипов и т. п.),
     * как у bsl-legacy-check-string-literal. Для литералов в контексте вызова штатный список даёт
     * {@link #unknownLiteralValues}.
     */
    public static List<String> stockOutsideMessages(StringLiteral literal)
    {
        EObject container = literal.eContainer();
        if (container instanceof Invocation || container instanceof OperatorStyleCreator
            || container instanceof IndexAccess
            || container instanceof FunctionStyleCreator creator && creator.getTypeNameExpression() == literal
            || literal.getLines().isEmpty() || literalText(literal).isEmpty()
            || !(literal.eResource() instanceof XtextResource resource) || resource.getResourceServiceProvider() == null)
            return List.of();
        try
        {
            var provider = resource.getResourceServiceProvider()
                .get(com._1c.g5.v8.dt.bsl.validation.stringliterals.IAvailableStringLiteralServiceProvider.class);
            if (provider == null || !provider.isAppropriate(literal))
                return List.of();
            List<String> messages = provider.validate(literal);
            return messages != null ? messages : List.of();
        }
        catch (RuntimeException | LinkageError e)
        {
            return List.of();
        }
    }

    public static List<String> stockOutsideMessages(StringLiteral literal, Pass pass)
    {
        BslNodeLookup.checkCanceled();
        List<String> messages = pass.timings == null ? stockOutsideMessages(literal)
            : pass.timings.measure(ValidationPhase.STOCK_OUTSIDE, () -> stockOutsideMessages(literal));
        BslNodeLookup.checkCanceled();
        return messages;
    }

    /** Те же полные списки для общего исправления опечаток; значение — варианты всего элемента списка. */
    static Map<UnknownLiteralPart, List<String>> literalCorrectionNames(StringLiteral literal)
    {
        if (!TypeUtil.isStringLiteralContentTypesEnabled())
            return Map.of();
        Map<UnknownLiteralPart, List<String>> corrections = new LinkedHashMap<>();
        unknownLiteralParts(literal, () -> !TypeUtil.isStringLiteralContentTypesEnabled(), new Pass(), corrections);
        return corrections;
    }

    private static List<UnknownLiteralPart> unknownLiteralParts(StringLiteral literal, BooleanSupplier canceled, Pass pass,
        Map<UnknownLiteralPart, List<String>> corrections)
    {
        ValidationTimings timings = pass.timings;
        if (timings == null)
            return unknownLiteralPartsWithQueryScope(literal, canceled, pass, corrections);
        timings.literals++;
        long started = System.nanoTime();
        try
        {
            var issues = timings.measure(ValidationPhase.LITERAL_CONTEXT,
                () -> unknownLiteralPartsWithQueryScope(literal, canceled, pass, corrections));
            if (!issues.isEmpty())
                timings.literalsWithIssues++;
            return issues;
        }
        finally
        {
            long elapsed = System.nanoTime() - started;
            if (elapsed > timings.slowestLiteralNanos)
            {
                timings.slowestLiteralNanos = elapsed;
                timings.slowestLiteralOffset = offsetOf(literal);
            }
        }
    }

    private static List<UnknownLiteralPart> unknownLiteralPartsWithQueryScope(StringLiteral literal,
        BooleanSupplier canceled, Pass pass, Map<UnknownLiteralPart, List<String>> corrections)
    {
        boolean queryScopeOwner = BslQueryResultTypes.beginOpenModuleCalculation(literal);
        try
        {
            return unknownLiteralPartsInScope(literal, canceled, pass, corrections);
        }
        finally
        {
            BslQueryResultTypes.endOpenModuleCalculation(queryScopeOwner);
        }
    }

    private static List<UnknownLiteralPart> unknownLiteralPartsInScope(StringLiteral literal, BooleanSupplier canceled,
        Pass pass, Map<UnknownLiteralPart, List<String>> corrections)
    {
        if (!(literal.eResource() instanceof XtextResource resource) || !isClosedLiteral(literal))
            return List.of();
        EObject container = literal.eContainer();
        if (!(container instanceof Invocation || container instanceof OperatorStyleCreator
            || container instanceof IndexAccess index && index.getIndex() == literal
            || container instanceof FunctionStyleCreator creator && creator.getTypeNameExpression() == literal)
            && literalReceiver(literal, container) == null)
        {
            pass.unknownLiteralNeedsModules |= !pass.missingValidationModules.isEmpty();
            return List.of();
        }
        List<INode> lines = NodeModelUtils.findNodesForFeature(literal, BslPackage.Literals.STRING_LITERAL__LINES);
        if (lines.isEmpty())
            return List.of();
        DefaultStringLiteralTextProvider provider = new DefaultStringLiteralTextProvider(literal);
        String value = provider.getText();
        // Пустые части не проверяются: без непустой части список допустимых значений не нужен.
        if (value.replace(',', ' ').isBlank())
            return List.of();
        int literalOffset = lines.get(0).getOffset();
        return checkedLiteralParts(literal, canceled, pass, corrections, resource, provider, value, literalOffset);
    }

    private static List<UnknownLiteralPart> checkedLiteralParts(StringLiteral literal, BooleanSupplier canceled,
        Pass pass, Map<UnknownLiteralPart, List<String>> corrections, XtextResource resource,
        DefaultStringLiteralTextProvider provider, String value, int literalOffset)
    {
        Analysis analysis = analyzeLiteral(resource, literal, "", canceled, pass); //$NON-NLS-1$
        if (isModelComparisonLiteral(literal, value))
            logLiteralModelComparison("validation", analysis);
        if (analysis.confirmedFormName)
            return List.of();
        if (!analysis.hasCompleteValues())
        {
            pass.unknownLiteralNeedsModules |= !pass.missingValidationModules.isEmpty();
            return List.of();
        }
        return pass.timings == null ? compareLiteralParts(literal, provider, value, literalOffset, analysis, corrections)
            : pass.timings.measure(ValidationPhase.LITERAL_MATCH,
                () -> compareLiteralParts(literal, provider, value, literalOffset, analysis, corrections));
    }

    private static List<UnknownLiteralPart> compareLiteralParts(StringLiteral literal,
        DefaultStringLiteralTextProvider provider, String value, int literalOffset, Analysis analysis,
        Map<UnknownLiteralPart, List<String>> corrections)
    {
        // Анализ родителя пути только этого литерала: «Объект.Код, Объект.Наименование» — «Объект.» один раз.
        Map<String, Analysis> byParent = new HashMap<>();
        byParent.put("", analysis); //$NON-NLS-1$
        List<UnknownLiteralPart> unknown = new ArrayList<>();
        String[] parts = analysis.completeQueryParameters ? new String[] {value} : value.split(",", -1); //$NON-NLS-1$
        int partOffset = 0;
        for (String part : parts)
        {
            String original = part.trim();
            int start = partOffset + part.indexOf(original);
            partOffset += part.length() + 1;
            String candidate = original;
            if (analysis.sortDirection)
                candidate = candidate.split("\\s+", 2)[0]; //$NON-NLS-1$
            if (candidate.isEmpty())
                continue;
            String[] path = analysis.pathAware ? candidate.split("\\.", -1) : new String[] {candidate}; //$NON-NLS-1$
            String parent = ""; //$NON-NLS-1$
            int segmentOffset = 0;
            for (String segment : path)
            {
                analysis.checkCanceled();
                Analysis current = byParent.get(parent);
                if (current == null)
                {
                    current = analyzeLiteral(analysis.resource, literal, parent, analysis.canceled, analysis.pass);
                    byParent.put(parent, current);
                }
                if (!current.hasCompleteValues())
                    break;
                String name = segment.trim();
                if (!current.values.containsKey(lower(name)))
                {
                    if (analysis.stockAcceptsLiteral)
                        break;
                    var fromSource = provider.getLocation(start);
                    var toSource = provider.getLocation(start + original.length());
                    UnknownLiteralPart problem = fromSource != null && toSource != null
                        && fromSource.getSecond() < toSource.getSecond()
                        ? new UnknownLiteralPart(original, literalOffset + fromSource.getSecond(),
                            toSource.getSecond() - fromSource.getSecond(), current.formMemberCollection)
                        : new UnknownLiteralPart(original, -1, 0, current.formMemberCollection);
                    unknown.add(problem);
                    if (corrections != null)
                    {
                        int from = segmentOffset + segment.indexOf(name);
                        List<String> legal = new ArrayList<>();
                        for (String allowed : current.values.values())
                            legal.add(original.substring(0, from) + allowed
                                + original.substring(from + name.length()));
                        corrections.put(problem, legal);
                    }
                    break;
                }
                parent += name + "."; //$NON-NLS-1$
                segmentOffset += segment.length() + 1;
            }
        }
        return unknown;
    }

    private static Analysis analyzeLiteral(XtextResource resource, StringLiteral literal, String prefix,
        BooleanSupplier canceled, Pass pass)
    {
        Analysis analysis;
        analysis = new Analysis(resource, false, pass.russian(resource), prefix, offsetOf(literal), pass);
        analysis.validation = true;
        analysis.sourceLiteral = literal;
        analysis.canceled = canceled;
        analysis.checkCanceled();
        EObject container = literal.eContainer();
        if (container instanceof IndexAccess access && access.getIndex() == literal)
            analysis.indexAccess(access);
        else
        {
            List<Expression> args = argumentsOf(container);
            int index = args.indexOf(literal);
            if (index >= 0)
                analysis.call(container, args, index, ""); //$NON-NLS-1$
            else if (container instanceof FunctionStyleCreator creator && creator.getTypeNameExpression() == literal)
            {
                // Новый("Имя"): имена типов даёт штатный список; «AddIn.…» штатная проверка пропускает.
                if (!lower(literalText(literal)).startsWith("addin.")) //$NON-NLS-1$
                    analysis.stockContext = Tuples.<EObject, List<Expression>, Integer>create(creator,
                        List.<Expression>of(literal), 0);
            }
            else
                analysis.outside(literal);
        }
        if (pass.timings == null)
            analysis.finish();
        else
            pass.timings.measure(ValidationPhase.LITERAL_FINISH, () ->
            {
                analysis.finish();
                return null;
            });
        return analysis;
    }

    private record LiteralModelComparison(StringLiteral literal, URI dependency, BooleanSupplier canceled) {}

    private static boolean isModelComparisonLiteral(StringLiteral literal, String value)
    {
        return "УчетныеЗаписиЭлектроннойПочты".equals(value)
            && literal.eResource() != null
            && literal.eResource().getURI().toString().endsWith("/CommonModules/Взаимодействия/Module.bsl")
            && literal.eContainer() instanceof Invocation invocation
            && invocation.getMethodAccess() != null
            && "ВидДоступаСуществует".equalsIgnoreCase(invocation.getMethodAccess().getName());
    }

    static void compareLiteralModel(Module module, String phase)
    {
        LiteralModelComparison comparison = LITERAL_MODEL_COMPARISON.get();
        if (comparison == null || !(module.eResource() instanceof XtextResource dependency)
            || !comparison.dependency().equals(dependency.getURI())
            || !(comparison.literal().eResource() instanceof XtextResource caller)
            || comparison.canceled() != null && comparison.canceled().getAsBoolean())
            return;
        var pass = new Pass(true, false);
        pass.comparisonDependency = dependency;
        pass.timings = new ValidationTimings(System.nanoTime());
        var session = new BslStructureInsertCommentTypes.InteractiveTypesSession(module, comparison.canceled(), node -> {});
        try (var types = session.openIsolated())
        {
            Analysis analysis = analyzeLiteral(caller, comparison.literal(), "", comparison.canceled(), pass);
            logLiteralModelComparison(phase, analysis);
        }
        catch (RuntimeException | LinkageError failure)
        {
            Global.tempLogException("bsl-literal-model-comparison", "phase=" + phase, failure);
        }
    }

    private static void logLiteralModelComparison(String phase, Analysis analysis)
    {
        Global.tempLog("bsl-literal-model-comparison", "phase=" + phase
            + " module=" + analysis.resource.getURI() + " offset=" + offsetOf(analysis.sourceLiteral)
            + " complete=" + analysis.hasCompleteValues() + " names=" + analysis.values.values()
            + " missingModels=" + analysis.pass.missingValidationModules);
    }

    /**
     * Общий проход анализа литералов: узлы области и их подмножества по видам в порядке {@code eAllContents},
     * исходные методы экспортных методов, язык и конфигурация проекта. Только для неизменной модели — на одну
     * проверку модуля, пару проверок колонок одной модели или один расчёт; глобально не хранить. Текст узлов не запоминается: строки всех выражений модуля, удержанные до
     * конца его проверки в параллельных потоках, заметно поднимали расход памяти и нагрузку на GC.
     */
    public static final class Pass
    {
        private final Map<EObject, List<EObject>> contents = new IdentityHashMap<>();
        private final Map<Module, NamedInvocations> namedInvocations = new IdentityHashMap<>();
        /** Подмножества узлов по видам: повторные поиски не перебирают нерелевантные узлы AST. */
        private final Map<EObject, Map<List<Class<?>>, List<EObject>>> selectedContents = new IdentityHashMap<>();
        /** Синтаксические вхождения. Позиция и достижимость проверяются отдельно для каждого литерала. */
        private final Map<EObject, Map<LiteralUseKind, Map<String, LiteralUses>>> literalUses = new IdentityHashMap<>();
        private final Map<EObject, Analysis.LiteralAssignments> literalAssignments = new IdentityHashMap<>();
        private final Map<ColumnConstructor, DocumentedColumnRead> documentedColumnReturns = new HashMap<>();
        private final Map<URI, Optional<BslStructureInsertCommentTypes.ColumnOrigins>> columnOrigins = new HashMap<>();
        private ProjectColumnOrigins columnOriginRun;
        private final Map<SimpleStatement, Optional<FormalParam>> documentedAssignmentParameters = new IdentityHashMap<>();
        private final Map<EObject, Map<EObject, List<Analysis.LiteralBlock>>> literalBlocksByScope = new IdentityHashMap<>();
        /** Исходный метод по набору ресурсов, в котором разрешался, и полному URI. */
        private final Map<Object, Map<URI, EObject>> sourceMethods = new IdentityHashMap<>();
        private final boolean projectValidation;
        private final boolean partialEditorValidation;
        private final boolean editorValidation;
        private ValidationTimings timings;
        /** Результат подготовки, включая промах, живёт только в пределах прохода. */
        private final Map<URI, Optional<XtextResource>> projectValidationModules = new HashMap<>();
        private final Map<URI, Optional<IndexedFormParameters>> indexedFormParameters = new HashMap<>();
        private final Map<URI, Optional<ForeignModuleModel.CleanEditorModel>> cleanEditorModels = new HashMap<>();
        private XtextResource comparisonDependency;
        private final Set<URI> missingValidationModules = new HashSet<>();
        private boolean unknownLiteralNeedsModules;
        private final Map<XtextResource, Boolean> russian = new IdentityHashMap<>();
        private final Map<XtextResource, Configuration> configurations = new IdentityHashMap<>();
        /**
         * Разрешённый вызываемый метод или тип конструктора ({@link Analysis#describe}) по ресурсу анализа и узлу
         * вызова: при спуске по вызовам одни и те же вызовы разбирались заново для каждого литерала.
         */
        private final Map<XtextResource, Map<EObject, CallTarget>> callTargets = new IdentityHashMap<>();
        /**
         * Методы модуля по имени в нижнем регистре ({@link Analysis#sharedSourceMethod}): перебор всех методов
         * модуля на каждый экспортный метод. Только на проход — значения держат модель модуля.
         */
        private final Map<Module, Map<String, Method>> moduleMethods = new IdentityHashMap<>();
        /** Имена общих модулей (нижний регистр), не найденные и после перестройки справочника. */
        private final Set<String> missingCommonModules = new HashSet<>();
        /** Готовые имена штатных типов; только на проход, отдельно для каждого фактического scope. */
        private final Map<XtextResource, StockServices> stockServices = new IdentityHashMap<>();
        /** Готовые свойства колонок; язык и оформление применяет конкретный Analysis. */
        private final Map<Type, List<Property>> columnProperties = new IdentityHashMap<>();
        private final Map<Form, Map<FormMemberCollection, DynamicFeatureAccessComputerHook.PropertyComposition>> formMembers =
            new IdentityHashMap<>();
        /** Свойства контекста в исходном порядке. Платформенный фильтр зависит от имени типа и ресурса анализа. */
        private final Map<XtextResource, Map<ContextDef, Map<String, List<Property>>>> formalKeyProperties =
            new IdentityHashMap<>();
        /** Только успешно разрешённые ссылки на типы. Контекст разрешения — ресурс анализа. */
        private final Map<XtextResource, Map<TypeItem, Type>> formalKeyResolvedProxies = new IdentityHashMap<>();
        private final Set<FormalParam> observedLiteralRestrictions = Collections.newSetFromMap(new IdentityHashMap<>());
        /** БезОграниченийЛитерала: возможность задавать ограничения независимо от конкретного вызова. */
        private final Map<FormalParam, LiteralCapability> literalParameterCapabilities = new IdentityHashMap<>();
        private final Map<Resource, Optional<String>> literalModuleVersions = new IdentityHashMap<>();
        private final Map<Analysis.LiteralParameterUse, Analysis.LiteralParameterResult> literalParameterUses =
            new HashMap<>();
        private Analysis.TreeColumns treeColumns;
        private final Map<EObject, Map<String, UnknownMembers>> unknownMemberAdds = new IdentityHashMap<>();
        private final BslQueryResultTypes.ParameterCheckPass queryParameters = new BslQueryResultTypes.ParameterCheckPass();
        /** Подтверждённые условием ключи по тексту получателя; только на текущий проход проверки. */
        private final Map<Conditional, Map<String, List<String>>> guardedStructureKeys = new IdentityHashMap<>();

        /** Один набор сервисов строковых провайдеров на ресурс и проход проверки. */
        StockServices stockServices(XtextResource resource)
        {
            StockServices known = stockServices.get(resource);
            if (known != null)
                return known;
            var services = resource.getResourceServiceProvider();
            if (services == null)
                return null;
            var registry = services.get(com._1c.g5.v8.dt.bsl.validation.stringliterals.IStringLiteralProposalProviderRegistry.class);
            IScopeProvider scopes = services.get(IScopeProvider.class);
            IIndexSlicePredicateService slices = services.get(IIndexSlicePredicateService.class);
            if (registry == null || scopes == null)
                return null;
            List<com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProviderExtension> providers =
                new ArrayList<>();
            for (Object provider : registry.getAllProviders())
                if (provider instanceof com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProviderExtension extension
                    && !(provider instanceof BslLiteralValues))
                    providers.add(extension);
            StockServices result = new StockServices(providers, scopes, slices);
            stockServices.put(resource, result);
            return result;
        }

        public Pass()
        {
            this(false, false);
        }

        private Pass(boolean projectValidation, boolean partialEditorValidation)
        {
            this(projectValidation, partialEditorValidation, false);
        }

        private Pass(boolean projectValidation, boolean partialEditorValidation, boolean editorValidation)
        {
            this.projectValidation = projectValidation;
            this.partialEditorValidation = partialEditorValidation;
            this.editorValidation = editorValidation;
        }

        private XtextResource cleanEditorDependency(URI uri)
        {
            if (!editorValidation && !projectValidation)
                return null;
            return cleanEditorModels.computeIfAbsent(uri, key ->
            {
                var model = ForeignModuleModel.cleanEditorModel(key);
                if (model != null)
                    Global.tempLog("bsl-literal-editor-model", "dependency=" + key + " consumer=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        + (editorValidation ? "editor" : "project")); //$NON-NLS-1$ //$NON-NLS-2$
                return Optional.ofNullable(model);
            })
                .map(ForeignModuleModel.CleanEditorModel::resource).orElse(null);
        }

        private boolean editorModelsCurrent()
        {
            for (var entry : cleanEditorModels.entrySet())
            {
                var model = entry.getValue().orElse(null);
                String problem = model == null ? null : model.versionProblem();
                if (problem != null)
                {
                    Global.tempLog("bsl-literal-editor-model", "dependency=" + entry.getKey() //$NON-NLS-1$ //$NON-NLS-2$
                        + " status=changed-during-validation reason=" + problem); //$NON-NLS-1$
                    return false;
                }
            }
            for (var entry : indexedFormParameters.entrySet())
            {
                IndexedFormParameters indexed = entry.getValue().orElse(null);
                if (indexed != null && !indexed.version().equals(BslModuleVersion.readySavedFile(entry.getKey())))
                {
                    Global.tempLog(IndexedFormParameters.LOG, "module=" + entry.getKey() + " event=changed-during-validation");
                    return false;
                }
            }
            return true;
        }

        boolean russian(XtextResource resource)
        {
            return russian.computeIfAbsent(resource, BslLiteralValues::isRussian);
        }

        Configuration configuration(XtextResource resource)
        {
            if (!configurations.containsKey(resource))
            {
                IV8Project project = v8Project(resource);
                configurations.put(resource, project instanceof IConfigurationAware aware ? aware.getConfiguration() : null);
            }
            return configurations.get(resource);
        }

        /** Узлы области в порядке {@code eAllContents}; индекс запоминается только построенным целиком. */
        List<EObject> contents(EObject scope, Runnable checkCanceled)
        {
            List<EObject> result = contents.get(scope);
            if (result != null)
                return result;
            result = BslIndexTimings.measure(scope, indexConsumer(), "nodes-all", () -> {
                List<EObject> nodes = new ArrayList<>();
                var all = scope.eAllContents();
                while (all.hasNext())
                {
                    checkCanceled.run();
                    nodes.add(all.next());
                }
                return nodes;
            });
            contents.put(scope, result);
            return result;
        }

        /** Объединение видов в исходном порядке AST; каждый узел попадает в список один раз. */
        List<EObject> contents(EObject scope, Runnable checkCanceled, Class<?>... kinds)
        {
            Map<List<Class<?>>, List<EObject>> byKinds = selectedContents.computeIfAbsent(scope,
                key -> new HashMap<>());
            List<Class<?>> key = List.of(kinds);
            List<EObject> source = contents(scope, checkCanceled);
            List<EObject> result = byKinds.get(key);
            if (result != null)
                return result;
            String index = "nodes-" + key.stream().map(Class::getSimpleName).collect(java.util.stream.Collectors.joining("+"));
            result = BslIndexTimings.measure(scope, indexConsumer(), index, () -> {
                List<EObject> nodes = new ArrayList<>();
                for (EObject object : source)
                {
                    checkCanceled.run();
                    for (Class<?> kind : kinds)
                        if (kind.isInstance(object))
                        {
                            nodes.add(object);
                            break;
                        }
                }
                return nodes;
            });
            // Незавершённый при отмене индекс не сохраняется.
            byKinds.put(key, result);
            return result;
        }

        List<EObject> invocationsNamed(Module module, String name, Runnable checkCanceled)
        {
            NamedInvocations index = namedInvocations.get(module);
            if (index == null)
            {
                index = timings == null ? indexInvocationNames(module, checkCanceled)
                    : timings.measure(ValidationPhase.CALLER_NAME_INDEX, () -> indexInvocationNames(module, checkCanceled));
                namedInvocations.put(module, index);
            }
            List<EObject> matches = index.byName().getOrDefault(name, List.of());
            return matches;
        }

        private NamedInvocations indexInvocationNames(Module module, Runnable checkCanceled)
        {
            return BslIndexTimings.measure(module, indexConsumer(), "calls-by-name", () -> {
                List<EObject> calls = contents(module, checkCanceled, Invocation.class);
                Map<String, List<EObject>> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
                for (EObject object : calls)
                {
                    checkCanceled.run();
                    Invocation invocation = (Invocation)object;
                    FeatureAccess access = invocation.getMethodAccess();
                    if (access != null && access.getName() != null)
                        byName.computeIfAbsent(access.getName(), ignored -> new ArrayList<>()).add(invocation);
                }
                return new NamedInvocations(byName);
            });
        }

        private String indexConsumer()
        {
            return timings == null ? "literal-analysis" : "literal-check"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        private record NamedInvocations(Map<String, List<EObject>> byName) {}

        List<EObject> literalUses(EObject scope, LiteralUseKind kind, String name, Runnable checkCanceled)
        {
            Map<String, LiteralUses> byName = literalUses.computeIfAbsent(scope, key -> new EnumMap<>(LiteralUseKind.class))
                .computeIfAbsent(kind, key -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER));
            LiteralUses known = byName.get(name);
            if (known != null)
                return known.matches();
            List<EObject> found = new ArrayList<>();
            for (EObject object : contents(scope, checkCanceled, kind.nodeTypes))
            {
                checkCanceled.run();
                if (kind.matchesName(object, name))
                    found.add(object);
            }
            List<EObject> matches = List.copyOf(found);
            byName.put(name, new LiteralUses(matches));
            return matches;
        }
    }

    private record LiteralUses(List<EObject> matches) {}

    private enum LiteralUseKind
    {
        CALL(Invocation.class, OperatorStyleCreator.class),
        CALL_OR_COPY(SimpleStatement.class, Invocation.class, OperatorStyleCreator.class),
        FORWARDED_CALL_OR_COPY(SimpleStatement.class, Invocation.class, OperatorStyleCreator.class,
            FunctionStyleCreator.class, IndexAccess.class),
        OBJECT_PROPERTY(IndexAccess.class, Invocation.class),
        FILL_PROPERTY(Invocation.class),
        DYNAMIC_CALL(BinaryExpression.class),
        STRUCTURE_FILL(Invocation.class);

        private final Class<?>[] nodeTypes;

        LiteralUseKind(Class<?>... nodeTypes)
        {
            this.nodeTypes = nodeTypes;
        }

        boolean matchesName(EObject object, String name)
        {
            return switch (this)
            {
                case CALL, CALL_OR_COPY, FORWARDED_CALL_OR_COPY -> {
                    if (object instanceof SimpleStatement statement)
                        yield matches(statement.getRight(), name) && isSimpleName(statement.getLeft());
                    for (Expression argument : argumentsOfUse(object, this == FORWARDED_CALL_OR_COPY))
                        if (matches(argument, name))
                            yield true;
                    yield false;
                }
                case OBJECT_PROPERTY -> object instanceof IndexAccess index ? matches(index.getIndex(), name)
                    : object instanceof Invocation call && !call.getParams().isEmpty()
                        && call.getMethodAccess() instanceof DynamicFeatureAccess access
                        && in(access.getName(), "Свойство", "Property") && matches(call.getParams().get(0), name);
                case FILL_PROPERTY -> object instanceof Invocation call && isFillPropertyValues(call)
                    && call.getParams().size() >= 3 && matches(call.getParams().get(2), name);
                case DYNAMIC_CALL -> object instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.PLUS
                    && matches(binary.getRight(), name);
                case STRUCTURE_FILL -> object instanceof Invocation call && isFillPropertyValues(call)
                    && call.getParams().size() >= 2
                    && (matches(call.getParams().get(0), name) || matches(call.getParams().get(1), name));
            };
        }
    }

    /** Сервисы и реестр переиспользуются только в одном проходе для одного ресурса. */
    private static record StockServices(
        List<com._1c.g5.v8.dt.bsl.ui.contentassist.stringliteral.IStringLiteralProposalProviderExtension> providers,
        IScopeProvider scopes, IIndexSlicePredicateService slices)
    {
    }

    /** Один расчёт автодополнения: ручной ли вызов и строки, добавленные этим классом. */
    private static final class Request
    {
        final boolean manual;
        final Set<String> produced = new HashSet<>();
        /** Значения полного набора из Analysis.full, приведённые к ключу dedupeKey. */
        final Set<String> fullValues = new HashSet<>();
        /** Штатные значения литерала заменены колонками, найденными у владельца. */
        boolean columnReplacement;
        boolean completeValues;
        boolean treeSort;
        boolean typeNameLiteral;
        /** Тексты вставки ключей JSON, для которых регистр и пробелы значимы. */
        final Set<String> jsonMapReplacements = new HashSet<>();
        /** Описание строки провайдера по тексту вставки: свойство с типом значения. */
        final Map<String, Object> infos = new HashMap<>();
        final Set<ICompletionProposal> added = Collections.newSetFromMap(new IdentityHashMap<>());

        Request(boolean manual)
        {
            this.manual = manual;
        }

        /**
         * Значения литерала с повышенным рейтингом, приведённые к ключу dedupeKey. ИР:
         * {@code ДобавитьПростыеСловаВТаблицу(…, ДобавлятьНизкоВероятные)} — при ручном вызове.
         */
        final Set<String> raisedValues = new HashSet<>();

        void rememberFull(Analysis analysis, String prefix)
        {
            treeSort |= analysis.treeSort;
            boolean complete = analysis.hasCompleteValues();
            completeValues |= complete;
            if (analysis.replaceStock || complete)
            {
                for (String name : analysis.values.values())
                    fullValues.add(lower((prefix + name).trim()));
                if (analysis.replaceStock)
                    columnReplacement = true;
            }
            if (manual)
                for (String name : analysis.values.values())
                    raisedValues.add(lower((prefix + name).trim()));
        }
    }

    /**
     * Строки списка со значением литерала, получившим повышенный рейтинг ({@link Request#raisedValues}).
     * Строки списка не переопределяют {@code equals}: слабые ключи по тождеству.
     */
    private static final Map<ICompletionProposal, Boolean> RAISED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<ICompletionProposal, String> TYPE_LITERAL_NAMES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<ICompletionProposal> COMPLETE_VALUE_PROPOSALS =
        Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));

    static boolean hasCompleteValues(ICompletionProposal proposal)
    {
        return COMPLETE_VALUE_PROPOSALS.contains(SmartContentAssistProcessor.unwrapProposal(proposal));
    }

    static String typeLiteralProposalName(ICompletionProposal proposal)
    {
        return TYPE_LITERAL_NAMES.get(SmartContentAssistProcessor.unwrapProposal(proposal));
    }

    /**
     * Премия значения литерала: ИР {@code ДобавитьПростыеСловаВТаблицу} с {@code ЛиПовышенныйРейтинг} —
     * один {@code ШагРейтингаСлова}.
     */
    /**
     * Строка значения литерала из неполного набора ({@code ЛиНаборЗначенийПолный = Ложь}) текущего расчёта. ИР
     * рядом с такими значениями добавляет низковероятные слова; полный набор их отсекает ({@link #merge}).
     */
    static boolean isPartialValue(ICompletionProposal proposal)
    {
        Request request = REQUEST.get();
        if (request == null || request.completeValues || !request.fullValues.isEmpty())
            return false;
        return SmartContentAssistProcessor.unwrapProposal(proposal) instanceof ConfigurableCompletionProposal configurable
            && request.produced.contains(configurable.getReplacementString())
            && !request.jsonMapReplacements.contains(configurable.getReplacementString());
    }

    /**
     * Хотя бы одно значение связано со свойством или методом модели: смысл списка известен,
     * даже если при выполнении в коллекции могут появиться другие имена (открытое множество).
     */
    static boolean hasModelValues(ICompletionProposal[] proposals)
    {
        Request request = REQUEST.get();
        if (request == null || proposals == null)
            return false;
        for (ICompletionProposal proposal : proposals)
            if (SmartContentAssistProcessor.unwrapProposal(proposal) instanceof ConfigurableCompletionProposal configurable
                && request.infos.get(configurable.getReplacementString()) instanceof EObject)
                return true;
        return false;
    }

    static int raisedPremiumOf(ICompletionProposal proposal)
    {
        return proposal != null && RAISED.containsKey(SmartContentAssistProcessor.unwrapProposal(proposal)) ? 1 : 0;
    }

    /** Начало штатного расчёта автодополнения в этом потоке; {@code manual} — Ctrl+Space. */
    static void beginAssist(boolean manual)
    {
        REQUEST.set(new Request(manual));
    }

    static void endAssist()
    {
        REQUEST.remove();
    }

    /** Общее описание значения литерала для строки списка и обеих подсказок. */
    static Property valueDescription(String name, Collection<? extends TypeItem> types)
    {
        var property = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createDerivedProperty();
        property.setName(name);
        property.setNameRu(name);
        property.setReadable(true);
        property.setEnvironments(Environments.ALL);
        var container = com._1c.g5.v8.dt.mcore.McoreFactory.eINSTANCE.createTypeContainerRef();
        container.getTypes().addAll(types);
        property.setTypeContainer(container);
        return property;
    }

    /** Поздно созданные предложения используют тот же штатный hover, что строки провайдера. */
    static void describeProposal(ConfigurableCompletionProposal proposal, Property info, ITextViewer viewer)
    {
        if (!(viewer.getDocument() instanceof IXtextDocument document))
            return;
        XtextResource resource = document.readOnly(r -> r);
        var services = resource.getResourceServiceProvider();
        describeProposal(proposal, info, viewer, resource, services.get(IEObjectHover.class));
    }

    private static void describeProposal(ConfigurableCompletionProposal proposal, Object info,
        ITextViewer viewer, XtextResource resource, IEObjectHover hover)
    {
        // Объект модели точнее служебного описания строки EDT.
        if (info instanceof Property property && !property.getTypes().isEmpty() || info instanceof Method || info instanceof Event
            || Global.getField(proposal, "additionalProposalInfo") == null) //$NON-NLS-1$
            proposal.setAdditionalProposalInfo(info);
        if (Global.getField(proposal, "hover") == null && hover != null) //$NON-NLS-1$
        {
            proposal.setHover(hover);
            proposal.setProposalContextResource(resource);
            Global.setField(proposal, "viewer", viewer); //$NON-NLS-1$
        }
    }

    /** Только границы слова: получение региона не запускает расчёт типов. */
    static org.eclipse.jface.text.IRegion valueHoverRegion(ITextViewer viewer, int offset)
    {
        IDocument document = viewer.getDocument();
        try
        {
            var partition = document.getPartition(offset);
            if (!org.eclipse.xtext.ui.editor.model.TerminalsTokenTypeToPartitionMapper.STRING_LITERAL_PARTITION
                .equals(partition.getType()))
                return null;
            int start = offset;
            int end = offset;
            while (start > partition.getOffset() && Character.isJavaIdentifierPart(document.getChar(start - 1)))
                start--;
            while (end < partition.getOffset() + partition.getLength()
                && Character.isJavaIdentifierPart(document.getChar(end)))
                end++;
            return end > start ? new org.eclipse.jface.text.Region(start, end - start) : null;
        }
        catch (org.eclipse.jface.text.BadLocationException failure)
        {
            return null;
        }
    }

    /** Наведение берёт то же описание значения, которое используется в списке литерала. */
    static BslEditorHoverHook.ContentHover valueHover(ITextViewer viewer, int offset)
    {
        var region = valueHoverRegion(viewer, offset);
        if (region == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return null;
        try
        {
            Object result = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
            {
                EObject object = BslNodeLookup.containedAt(new org.eclipse.xtext.resource.EObjectAtOffsetHelper(), resource, offset);
                StringLiteral literal = EcoreUtil2.getContainerOfType(object, StringLiteral.class);
                if (literal == null)
                    return null;
                String name = literalText(literal);
                EObject property = null;
                EObject target = literal.eContainer();
                List<Expression> args = argumentsOf(target);
                int index = args.indexOf(literal);
                if (isTypeNameArgument(target, index))
                    return name;
                if (target instanceof Invocation invocation && index == 0
                    && BslQueryResultTypes.queryParameterReceiver(invocation) != null)
                {
                    var parameters = BslQueryResultTypes.queryParametersAt(resource, offsetOf(literal) + 1);
                    property = parameters == null ? null : parameters.entrySet().stream()
                        .filter(entry -> entry.getKey().equalsIgnoreCase(name)).map(Map.Entry::getValue)
                        .findFirst().orElse(null);
                }
                if (property == null)
                {
                    // Регион — целое слово под указателем; хвост списка после него не участвует.
                    String prefix = BslQueryLiteralSupport.literalTextBefore(document,
                        region.getOffset() + region.getLength());
                    if (prefix == null)
                        return null;
                    Segment segment = Segment.of(prefix);
                    Analysis analysis = new Analysis(resource, true, isRussian(resource),
                        prefix.substring(0, segment.start), offsetOf(literal));
                    if (target instanceof IndexAccess access && access.getIndex() == literal)
                        analysis.indexAccess(access);
                    else if (index >= 0)
                        analysis.call(target, args, index, ""); //$NON-NLS-1$
                    else
                        analysis.outside(literal);
                    analysis.finish();
                    property = analysis.describe(prefix.substring(segment.start));
                }
                if (property == null)
                    return null;
                IEObjectHover hover = resource.getResourceServiceProvider().get(IEObjectHover.class);
                if (hover == null)
                    return null;
                Object info = hover.getHoverInfo(property, viewer, region);
                BslStructureInsertCommentTypes.completePropertyHover(info, property, viewer);
                info = BslEditorHoverHook.decorateSideHint(info, property, viewer);
                var creator = hover instanceof org.eclipse.jface.text.ITextHoverExtension extension
                    ? extension.getHoverControlCreator() : null;
                return info == null ? null : new BslEditorHoverHook.ContentHover(info, creator);
            });
            if (result instanceof String typeName)
            {
                String html = BslSyntaxAssist.typeLiteralHover(typeName, document);
                return html == null ? null : new BslEditorHoverHook.ContentHover(html,
                    parent -> new org.eclipse.jface.internal.text.html.BrowserInformationControl(parent,
                        org.eclipse.jface.resource.JFaceResources.DIALOG_FONT, false));
            }
            return result instanceof BslEditorHoverHook.ContentHover hover ? hover : null;
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    private static boolean isTypeNameArgument(EObject target, int index)
    {
        return index == 0 && target instanceof Invocation invocation
            && invocation.getMethodAccess() instanceof StaticFeatureAccess access
            && in(access.getName(), "Тип", "Type"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    // ------------------------------------------------------------------------------------------
    // Точка расширения: литерал-аргумент вызова и индекс
    // ------------------------------------------------------------------------------------------

    @Override
    public boolean isAppropriate(Triple<EObject, List<Expression>, Integer> context)
    {
        EObject target = context != null ? context.getFirst() : null;
        return REQUEST.get() != null && (target instanceof Invocation
            || target instanceof OperatorStyleCreator || target instanceof IndexAccess);
    }

    @Override
    public List<Triple<String, String, IBslStringLiteralProposalImageProvider>> computeProposals(
        Triple<EObject, List<Expression>, Integer> context, String prefix, IScopeProvider scope,
        IIndexSlicePredicateService slices, boolean russian)
    {
        Request request = REQUEST.get();
        EObject target = context != null ? context.getFirst() : null;
        if (request == null || target == null || !(target.eResource() instanceof XtextResource resource))
            return List.of();
        String typed = prefix != null ? prefix : ""; //$NON-NLS-1$
        List<Expression> args = context.getSecond() != null ? context.getSecond() : List.of();
        int index = context.getThird() != null ? context.getThird() : -1;
        request.typeNameLiteral |= isTypeNameArgument(target, index);
        Expression literal = index >= 0 && index < args.size() ? args.get(index) : null;
        Analysis analysis = new Analysis(resource, request.manual, russian, typed,
            literal != null ? offsetOf(literal) : offsetOf(target));
        analysis.sourceLiteral = literal instanceof StringLiteral stringLiteral ? stringLiteral : null;
        analysis.completionPrefix = typed;
        try
        {
            analysis.call(target, args, index, ""); //$NON-NLS-1$
            analysis.finish();
        }
        catch (RuntimeException | StackOverflowError e)
        {
            return List.of();
        }
        if (!analysis.jsonMapKeys.isEmpty())
        {
            List<Triple<String, String, IBslStringLiteralProposalImageProvider>> proposals = new ArrayList<>();
            for (var entry : analysis.jsonMapKeys.entrySet())
            {
                String key = entry.getKey();
                String replacement = "\"" + key.replace("\"", "\"\"").replaceAll("\r\n|\r|\n", "$0|"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                String label = key.isEmpty() ? "\"\"" : key.replace("\r", "\\r").replace("\n", "\\n"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                request.jsonMapReplacements.add(replacement);
                request.produced.add(replacement);
                request.infos.put(replacement, valueDescription(label, entry.getValue()));
                proposals.add(Tuples.create(replacement, label, IBslStringLiteralProposalImageProvider.NULL_IMAGE_PROVIDER));
            }
            return proposals;
        }
        Segment segment = Segment.of(typed);
        request.rememberFull(analysis, typed.substring(0, segment.start));
        String before = "\"" + typed.substring(0, segment.start); //$NON-NLS-1$
        List<Triple<String, String, IBslStringLiteralProposalImageProvider>> proposals = new ArrayList<>();
        for (var proposal : analysis.forwardedStock.values())
        {
            String replacement = proposal.getFirst();
            if (!request.produced.add(replacement))
                continue;
            String value = replacement.startsWith("\"") ? replacement.substring(1) : replacement; //$NON-NLS-1$
            if (analysis.hasCompleteValues())
                request.fullValues.add(lower(value.trim()));
            proposals.add(proposal);
        }
        for (String name : analysis.values.values())
        {
            String replacement = before + name;
            request.produced.add(replacement);
            EObject info = analysis.describe(name);
            if (info != null)
                request.infos.put(replacement, info);
            if (!analysis.forwardedStock.containsKey(replacement))
                proposals.add(Tuples.create(replacement, name,
                    info instanceof Method ? METHOD_IMAGE : IBslStringLiteralProposalImageProvider.NULL_IMAGE_PROVIDER));
        }
        return proposals;
    }

    @Override
    public Collection<QualifiedName> getExportedName(Triple<EObject, List<Expression>, Integer> context,
        IScopeProvider scope)
    {
        return List.of();
    }

    @Override
    public List<IReferenceDescription> getReferenceDescriptions(Triple<EObject, List<Expression>, Integer> context,
        IScopeProvider scope)
    {
        // Сборщик ссылок модуля вызывает этот метод на каждом литерале. Переход по Ctrl
        // строится в createHyperlinks и сюда не входит.
        return List.of();
    }

    @Override
    public boolean isCorrectValue(String value, Triple<EObject, List<Expression>, Integer> context,
        IScopeProvider scope, IIndexSlicePredicateService slices)
    {
        // Значение литерала этот провайдер не проверяет.
        return false;
    }

    @Override
    public boolean hasHyperlinks(Triple<EObject, List<Expression>, Integer> context)
    {
        return indexTarget(context) != null;
    }

    @Override
    public void createHyperlinks(Triple<EObject, List<Expression>, Integer> context, IScopeProvider scope,
        Provider<XtextHyperlink> provider, IHyperlinkAcceptor acceptor)
    {
        URI target = indexTarget(context);
        if (target == null)
            return;
        List<Expression> args = context.getSecond() != null ? context.getSecond() : List.of();
        int index = context.getThird() != null ? context.getThird() : -1;
        if (index < 0 || index >= args.size() || !(args.get(index) instanceof StringLiteral literal))
            return;
        var resourceSet = literal.eResource() != null ? literal.eResource().getResourceSet() : null;
        URIConverter converter = resourceSet != null ? resourceSet.getURIConverter() : null;
        if (converter == null || literal.getLines().size() != 1)
            return;
        String name = literalText(literal);
        createHyperlinks(literal, target, name, name.length(), provider, converter, acceptor);
    }

    /**
     * Объект метаданных, на который указывает литерал-аргумент вызова: источник свойства
     * (элемент стиля, реквизит, картинка и любой другой) или сам объект из коллекции метаданных.
     * Прямой индекс {@code Объект["…"]} открывает штатный провайдер.
     */
    private static URI indexTarget(Triple<EObject, List<Expression>, Integer> context)
    {
        if (context == null || !mayResolveModuleMethod(context.getFirst())
            || !(context.getFirst().eResource() instanceof XtextResource resource))
            return null;
        List<Expression> args = context.getSecond() != null ? context.getSecond() : List.of();
        int index = context.getThird() != null ? context.getThird() : -1;
        if (index < 0 || index >= args.size() || !(args.get(index) instanceof StringLiteral literal)
            || literal.getLines().size() != 1)
            return null;
        String value = literalText(literal);
        if (value.isEmpty())
            return null;
        Analysis analysis = new Analysis(resource, false, isRussian(resource), "", offsetOf(literal)); //$NON-NLS-1$
        try
        {
            analysis.call(context.getFirst(), args, index, ""); //$NON-NLS-1$
            analysis.finish();
        }
        catch (RuntimeException | StackOverflowError ignored)
        {
            return null;
        }
        return analysis.metadataTarget(value);
    }

    /** Вызов метода модуля: у платформенного метода такого индекса нет. */
    private static boolean mayResolveModuleMethod(EObject target)
    {
        if (!(target instanceof Invocation invocation) || invocation.getMethodAccess() == null)
            return false;
        List<FeatureEntry> entries = featureEntries(invocation.getMethodAccess());
        if (entries.isEmpty())
            return true;
        for (FeatureEntry entry : entries)
        {
            EObject feature = entry != null ? entry.getFeature() : null;
            if (feature instanceof Method
                || feature instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMethod)
                return true;
        }
        return false;
    }

    /**
     * Цель перехода, как у штатного провайдера индекса: источник свойства в метаданных.
     * Ключ, созданный в модуле, источником метаданных не является.
     */
    private static URI navigableSource(Property property)
    {
        if (property instanceof DerivedProperty derived)
        {
            EObject source = derived.getSource();
            if (source != null && !(source instanceof BslDerivedPropertySource))
                return EcoreUtil.getURI(source);
        }
        if (property instanceof BslContextDefProperty defined)
        {
            URI source = defined.getSourceUri();
            if (source != null && !source.isEmpty())
                return source;
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------
    // Литерал вне вызова и удаление дублей
    // ------------------------------------------------------------------------------------------

    /** @param infos описания строк (свойство с типом или {@code null}) в порядке {@code names} */
    private record Added(List<String> names, List<EObject> infos, int segmentOffset, int replacementEnd) {}

    /** Решение для замечания V8 Code Style по общему списку свойств, включая ключи из условий. */
    static boolean reportUnknownFormParameter(DynamicFeatureAccess access)
    {
        if (!(access.eResource() instanceof XtextResource resource) || access.getSource() == null
            || access.getName() == null || access.getName().isBlank())
            return false;
        try
        {
            Expression receiver = access.getSource();
            String key = lower(access.getName());
            Analysis analysis = new Analysis(resource, false, isRussian(resource), "", offsetOf(access)); //$NON-NLS-1$
            analysis.addGuardedStructureKeys(access, receiver);
            boolean guarded = analysis.values.containsKey(key);
            boolean complete = !guarded && analysis.isFormParameters(receiver)
                && analysis.module != null && analysis.module.getOwner() instanceof Form form
                && analysis.collectFormParameterProperties(form);
            return complete && !analysis.values.containsKey(key);
        }
        catch (org.eclipse.core.runtime.OperationCanceledException canceled)
        {
            throw canceled;
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return false;
        }
    }

    /** Подтверждённые условием свойства после точки; только готовая модель, без пересчёта типов. */
    static ICompletionProposal[] mergeGuardedMembers(ITextViewer viewer, int offset, ICompletionProposal[] raw)
    {
        if (viewer == null || !(viewer.getDocument() instanceof IXtextDocument document))
            return raw;
        int dot = SmartContentAssistProcessor.ReceiverTypeLabel.findMemberAccessDot(document, offset);
        if (dot < 0)
            return raw;
        boolean stockStructure = false;
        if (raw != null)
            for (ICompletionProposal proposal : raw)
            {
                ICompletionProposal plain = SmartContentAssistProcessor.unwrapProposal(proposal);
                if (plain instanceof ConfigurableCompletionProposal configurable
                    && isStructureMember(Global.getField(configurable, "additionalProposalInfo"))) //$NON-NLS-1$
                {
                    stockStructure = true;
                    break;
                }
            }
        boolean structureFromStock = stockStructure;
        try
        {
            ICompletionProposal[] merged = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
            {
                if (resource == null)
                    return raw;
                Expression receiver = SmartContentAssistProcessor.ReceiverTypeLabel.receiverInResource(resource,
                    dot, offset);
                if (receiver == null || !structureFromStock && receiver.getTypes().stream().noneMatch(item -> !item.eIsProxy()
                    && (in(item.getName(), "Structure", "FixedStructure", "FormDataStructure") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        || item.getName() != null && (item.getName().startsWith("Structure.") //$NON-NLS-1$
                            || item.getName().startsWith("FixedStructure."))))) //$NON-NLS-1$
                    return raw;
                List<String> guardedKeys = guardedStructureKeys(receiver, resource);
                if (guardedKeys.isEmpty())
                    return raw;
                List<ICompletionProposal> result = new ArrayList<>();
                Set<String> names = new HashSet<>();
                if (raw != null)
                    for (ICompletionProposal proposal : raw)
                    {
                        result.add(proposal);
                        ICompletionProposal plain = SmartContentAssistProcessor.unwrapProposal(proposal);
                        if (plain instanceof ConfigurableCompletionProposal configurable)
                            names.add(lower(configurable.getReplacementString()));
                        else if (plain instanceof BslAddedWordProposal added)
                            names.add(lower(added.getWord()));
                    }
                for (String name : guardedKeys)
                    if (names.add(lower(name)))
                    {
                        // Это член получателя, а не слово снимка премий: withAddedWords его сохраняет.
                        ConfigurableCompletionProposal proposal = new ConfigurableCompletionProposal(name,
                            dot + 1, Math.max(0, offset - dot - 1), name.length(),
                            BslSharedImages.getImage(BslSharedImages.IMG_EXTERNAL_PROPERTY),
                            new StyledString(name), null, null);
                        var services = resource.getResourceServiceProvider();
                        describeProposal(proposal, valueDescription(name, List.of()), viewer, resource,
                            services != null ? services.get(IEObjectHover.class) : null);
                        result.add(proposal);
                    }
                return result.toArray(ICompletionProposal[]::new);
            });
            return merged != null ? merged : raw;
        }
        catch (RuntimeException failure)
        {
            return raw;
        }
    }

    static List<String> guardedStructureKeys(Expression receiver, XtextResource resource)
    {
        Analysis analysis = new Analysis(resource, false, false, "", offsetOf(receiver)); //$NON-NLS-1$
        analysis.addGuardedStructureKeys(receiver, receiver);
        return List.copyOf(analysis.values.values());
    }

    /** Владелец штатного члена: те же ProposalElement/ParamSet, которые читает список EDT. */
    private static boolean isStructureMember(Object info)
    {
        if (info instanceof FeatureEntry entry)
            return isStructureMember(entry.getFeature());
        if (info instanceof com._1c.g5.v8.dt.bsl.model.ProposalElement element)
        {
            for (EObject member : element.getList())
                if (isStructureMember(member))
                    return true;
            return false;
        }
        if (!(info instanceof EObject member) || member.eIsProxy())
            return false;
        for (EObject owner = member.eContainer(); owner != null; owner = owner.eContainer())
            if (owner instanceof Type type && !type.eIsProxy())
                return in(type.getName(), "Structure", "FixedStructure", "FormDataStructure"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        return false;
    }

    /**
     * Ответ штатного расчёта в строковом литерале: значения литерала вне вызова ({@code Вид = "…"}) и без
     * дублей. Из двух одинаковых строк остаётся строка EDT (у неё значок и описание).
     */
    static ICompletionProposal[] merge(ITextViewer viewer, int offset, ICompletionProposal[] raw)
    {
        Request request = REQUEST.get();
        IDocument doc = viewer != null ? viewer.getDocument() : null;
        boolean literal = doc != null && SmartContentAssistProcessor.isStringLiteralAssistContext(viewer, offset);
        boolean query = doc != null && BslQueryLiteralSupport.segmentKeyAt(doc, offset) >= 0;
        if (request == null || raw == null || !(doc instanceof IXtextDocument xdoc) || !literal || query)
            return raw;
        List<ICompletionProposal> result = new ArrayList<>(Arrays.asList(raw));
        try
        {
            Added added = xdoc.readOnly(resource -> outsideCall(resource, doc, offset, request));
            if (added != null && !added.names.isEmpty())
            {
                List<Integer> order = new ArrayList<>();
                for (int i = 0; i < added.names.size(); i++)
                    order.add(i);
                order.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(added.names.get(a), added.names.get(b)));
                for (int i : order)
                {
                    String name = added.names.get(i);
                    ConfigurableCompletionProposal proposal = new ConfigurableCompletionProposal(name,
                        added.segmentOffset, Math.max(0, added.replacementEnd - added.segmentOffset), name.length(), null,
                        new StyledString(name), null, null);
                    if (added.infos.get(i) != null)
                        proposal.setAdditionalProposalInfo(added.infos.get(i));
                    request.added.add(proposal);
                    result.add(proposal);
                }
            }
        }
        catch (Exception | StackOverflowError e)
        {
            // Без значений литерала вне вызова — список EDT как есть.
        }
        // Строкам провайдера EDT описание не передаёт: тип значения — по тексту вставки. Боковую подсказку из
        // описания строит штатный hover, как у строк свойств (см. CommonModuleAssistGroups.memberProposal).
        XtextResource resource = null;
        try
        {
            resource = xdoc.readOnly(r -> r);
        }
        catch (Exception e)
        {
            // Без ресурса — строки без боковой подсказки.
        }
        IEObjectHover hover = null;
        if (resource != null && resource.getURI() != null)
        {
            var services = org.eclipse.xtext.resource.IResourceServiceProvider.Registry.INSTANCE
                .getResourceServiceProvider(resource.getURI());
            hover = services != null ? services.get(IEObjectHover.class) : null;
        }
        Map<String, Object> valueInfos = new HashMap<>();
        for (var entry : request.infos.entrySet())
        {
            String value = entry.getKey();
            if (value.startsWith("\"")) //$NON-NLS-1$
                value = value.substring(1);
            valueInfos.putIfAbsent(lower(value.trim()), entry.getValue());
        }

        int quote = literalQuote(doc, offset);
        for (ICompletionProposal proposal : result)
        {
            if (!(SmartContentAssistProcessor.unwrapProposal(proposal) instanceof ConfigurableCompletionProposal configurable))
                continue;
            Object info = request.infos.get(configurable.getReplacementString());
            if (info == null && quote >= 0)
                info = valueInfos.get(dedupeKey(configurable, doc, quote));
            if (info == null && request.added.contains(configurable))
                info = Global.getField(configurable, "additionalProposalInfo"); //$NON-NLS-1$
            if (info == null)
                continue;
            describeProposal(configurable, info, viewer, resource, hover);
        }
        if (!request.jsonMapReplacements.isEmpty())
        {
            Set<String> remaining = new HashSet<>(request.jsonMapReplacements);
            List<ICompletionProposal> keys = new ArrayList<>();
            for (ICompletionProposal proposal : result)
                if (SmartContentAssistProcessor.unwrapProposal(proposal) instanceof ConfigurableCompletionProposal configurable
                    && remaining.remove(configurable.getReplacementString()))
                    keys.add(proposal);
            return keys.isEmpty() ? result.toArray(ICompletionProposal[]::new) : keys.toArray(ICompletionProposal[]::new);
        }
        if (quote < 0)
            return result.toArray(ICompletionProposal[]::new);
        int beforeFilter = result.size();
        boolean restrictValues = request.columnReplacement || request.completeValues || !request.fullValues.isEmpty();
        if (restrictValues)
            result.removeIf(proposal -> !(request.treeSort && SmartContentAssistProcessor.isTemplateProposal(proposal))
                && !request.fullValues.contains(dedupeKey(proposal, doc, quote)));
        int afterFilter = result.size();
        result = new ArrayList<>(Arrays.asList(dedupe(result, request, doc, quote)));
        if (request.typeNameLiteral)
            for (ICompletionProposal proposal : result)
            {
                String name = literalProposalValue(proposal, doc, quote);
                if (name != null)
                {
                    if (name.endsWith("\"")) //$NON-NLS-1$
                        name = name.substring(0, name.length() - 1).trim();
                    TYPE_LITERAL_NAMES.put(SmartContentAssistProcessor.unwrapProposal(proposal), name);
                }
            }
        // Из двух одинаковых строк остаётся строка EDT: рейтинг — по тексту значения, а не по источнику строки.
        if (!request.raisedValues.isEmpty())
            for (ICompletionProposal proposal : result)
                if (request.raisedValues.contains(dedupeKey(proposal, doc, quote)))
                    RAISED.put(SmartContentAssistProcessor.unwrapProposal(proposal), Boolean.TRUE);
        addAllProperties(result, doc, quote, offset);
        for (ICompletionProposal proposal : result)
        {
            ICompletionProposal unwrapped = SmartContentAssistProcessor.unwrapProposal(proposal);
            if (request.completeValues)
                COMPLETE_VALUE_PROPOSALS.add(unwrapped);
            else
                COMPLETE_VALUE_PROPOSALS.remove(unwrapped);
        }
        return result.toArray(ICompletionProposal[]::new);
    }

    /**
     * Тип ключа {@code key} по значениям литерала ключей (первый параметр {@code call}): ожидаемый тип значения
     * в {@code Новый Структура("Ключ", |)} и {@code Структура.Вставить("Ключ", |)}.
     */
    static List<TypeItem> structureKeyTypes(XtextResource resource, EObject call, List<Expression> args, String key)
    {
        if (key == null || key.isBlank())
            return List.of();
        List<TypeItem> types = structureKeysTypes(resource, call, args).get(lower(key.trim()));
        return types != null ? types : List.of();
    }

    /** Цели перехода для одного ключа из того же поиска, что заполняет список параметров форм. */
    static Map<String, EObject> formParameterTargets(XtextResource resource, StringLiteral literal, String key)
    {
        EObject call = literal.eContainer();
        if (!(call instanceof OperatorStyleCreator)
            && !(call instanceof Invocation invocation && invocation.getMethodAccess() instanceof DynamicFeatureAccess access
                && in(access.getName(), "Вставить", "Insert"))) //$NON-NLS-1$ //$NON-NLS-2$
            return Map.of();
        List<Expression> args = argumentsOf(call);
        if (args.isEmpty() || args.get(0) != literal)
            return Map.of();
        Analysis analysis = new Analysis(resource, false, isRussian(resource), "", offsetOf(literal)); //$NON-NLS-1$
        analysis.formParameterKey = key;
        analysis.formParameterTargets = new LinkedHashMap<>();
        analysis.canceled = () ->
        {
            BslNodeLookup.checkCanceled();
            return false;
        };
        analysis.call(call, args, 0, ""); //$NON-NLS-1$
        return analysis.formParameterTargets;
    }

    /** Сужение обобщённого типа параметра до типа поля; остальные типы сигнатуры сохраняются. */
    public static List<TypeItem> dataLockFieldTypes(XtextResource resource, List<TypeItem> sourceTypes, String field,
        List<TypeItem> parameterTypes)
    {
        Analysis analysis = new Analysis(resource, false, isRussian(resource), "", -1); //$NON-NLS-1$
        analysis.dataLockFields(sourceTypes);
        List<TypeItem> fieldTypes = analysis.valueTypes.getOrDefault(lower(field), List.of());
        List<TypeItem> expected = new ArrayList<>();
        for (TypeItem parameterType : parameterTypes)
        {
            Type resolved = analysis.resolve(parameterType);
            if (resolved != null && "Arbitrary".equals(resolved.getName()) && !fieldTypes.isEmpty()) //$NON-NLS-1$
            {
                for (TypeItem fieldType : fieldTypes)
                    if (!expected.contains(fieldType))
                        expected.add(fieldType);
            }
            else if (!expected.contains(parameterType))
                expected.add(parameterType);
        }
        return expected;
    }

    /** Типы всех ключей литерала ключей (первый параметр {@code call}) по имени в нижнем регистре. */
    static Map<String, List<TypeItem>> structureKeysTypes(XtextResource resource, EObject call, List<Expression> args)
    {
        if (resource == null || call == null || args == null || args.isEmpty())
            return Map.of();
        try
        {
            Analysis analysis = new Analysis(resource, false, isRussian(resource), "", offsetOf(args.get(0))); //$NON-NLS-1$
            analysis.call(call, args, 0, ""); //$NON-NLS-1$
            return analysis.valueTypes;
        }
        catch (RuntimeException | StackOverflowError e)
        {
            return Map.of();
        }
    }

    /** Открывающая кавычка всего литерала, включая строки продолжения. */
    private static int literalQuote(IDocument doc, int offset)
    {
        try
        {
            return BslQueryLiteralSupport.literalOpenQuoteBefore(doc, offset);
        }
        catch (RuntimeException e)
        {
            return -1;
        }
    }

    private static Added outsideCall(XtextResource resource, IDocument doc, int offset, Request request)
    {
        if (resource == null || resource.getParseResult() == null || offset <= 0)
            return null;
        INode leaf = BslNodeLookup.leafAt(resource.getParseResult().getRootNode(), offset - 1);
        EObject semantic = leaf != null ? NodeModelUtils.findActualSemanticObjectFor(leaf) : null;
        if (!(semantic instanceof StringLiteral literal))
            return null;
        EObject container = literal.eContainer();
        // Однострочный аргумент и индекс обслуживает провайдер точки расширения.
        boolean call = container instanceof Invocation || container instanceof OperatorStyleCreator
            || container instanceof FunctionStyleCreator
            || container instanceof IndexAccess access && access.getIndex() == literal;
        boolean columnArgumentFallback = request.produced.isEmpty() && container instanceof Invocation invocation
            && valueTableColumnArgumentOwner(invocation, invocation.getParams().indexOf(literal)) != null;
        if (call && !columnArgumentFallback && text(literal).indexOf('\n') < 0 && text(literal).indexOf('\r') < 0)
            return null;
        int start = offsetOf(literal);
        if (start < 0 || start >= offset)
            return null;
        String prefix;
        try
        {
            prefix = doc.get(start + 1, offset - start - 1);
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return null;
        }
        Analysis analysis = new Analysis(resource, request.manual, isRussian(resource), prefix, start);
        if (container instanceof IndexAccess access && access.getIndex() == literal)
            analysis.indexAccess(access);
        else if (call)
        {
            List<Expression> args = argumentsOf(container);
            analysis.call(container, args, args.indexOf(literal), ""); //$NON-NLS-1$
        }
        else
            analysis.outside(literal);
        analysis.finish();
        request.rememberFull(analysis, prefix.substring(0, Segment.of(prefix).start));
        List<String> names = new ArrayList<>(analysis.values.values());
        List<EObject> infos = new ArrayList<>();
        for (String name : names)
            infos.add(analysis.describe(name));
        int replacementEnd = columnArgumentFallback
            ? SmartContentAssistProcessor.computeIdentifierWordEnd(doc, offset) : offset;
        return new Added(names, infos, start + 1 + Segment.of(prefix).start, replacementEnd);
    }

    /** Получатель двух платформенных вызовов, у которых строка задаёт список колонок таблицы. */
    private static Expression valueTableColumnArgumentOwner(Invocation invocation, int index)
    {
        if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
            return null;
        if (index == 1 && in(access.getName(), "ЗаполнитьЗначения", "FillValues")) //$NON-NLS-1$ //$NON-NLS-2$
            return access.getSource();
        if (index == 0 && in(access.getName(), "Добавить", "Add") //$NON-NLS-1$ //$NON-NLS-2$
            && access.getSource() instanceof DynamicFeatureAccess indexes
            && in(indexes.getName(), "Индексы", "Indexes")) //$NON-NLS-1$ //$NON-NLS-2$
            return indexes.getSource();
        return null;
    }

    private static ICompletionProposal[] dedupe(List<ICompletionProposal> list, Request request, IDocument doc,
        int quote)
    {
        Map<String, Integer> first = new HashMap<>();
        List<ICompletionProposal> result = new ArrayList<>(list.size());
        for (ICompletionProposal proposal : list)
        {
            String key = dedupeKey(proposal, doc, quote);
            Integer at = key != null ? first.get(key) : null;
            if (key == null || at == null)
            {
                if (key != null)
                    first.put(key, result.size());
                result.add(proposal);
                continue;
            }
            ICompletionProposal kept = result.get(at);
            boolean keptOurs = isOurs(kept, request);
            boolean nowOurs = isOurs(proposal, request);
            if (keptOurs && !nowOurs && !isPropertyOverTypeName(kept, proposal))
                result.set(at, proposal);
            else if (!keptOurs && nowOurs && isPropertyOverTypeName(proposal, kept))
                result.set(at, proposal);
        }
        return result.toArray(ICompletionProposal[]::new);
    }

    /**
     * Наша строка — свойство (с типом значения), строка EDT — имя типа платформы с тем же текстом
     * ({@code СвязьПоТипу}: свойство поля и тип {@code TypeLink}); описание строки типа — просто текст. Тогда остаётся
     * наша: у неё тип и описание свойства.
     */
    private static boolean isPropertyOverTypeName(ICompletionProposal ours, ICompletionProposal stock)
    {
        return SmartContentAssistProcessor.unwrapProposal(ours) instanceof ConfigurableCompletionProposal mine
            && Global.getField(mine, "additionalProposalInfo") instanceof Property //$NON-NLS-1$
            && SmartContentAssistProcessor.unwrapProposal(stock) instanceof ConfigurableCompletionProposal theirs
            && Global.getField(theirs, "additionalProposalInfo") instanceof String; //$NON-NLS-1$
    }

    /**
     * Текст литерала после вставки строки: от кавычки до места замены плюс замена. Строки EDT заменяют с
     * кавычки («"Справочник.Валюты»), наши — только текущий сегмент; одинаковый итог — дубль.
     */
    private static String dedupeKey(ICompletionProposal proposal, IDocument doc, int quote)
    {
        String value = literalProposalValue(proposal, doc, quote);
        return value == null ? null : lower(value);
    }

    private static String literalProposalValue(ICompletionProposal proposal, IDocument doc, int quote)
    {
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        if (!(raw instanceof ConfigurableCompletionProposal configurable))
            return null;
        String replacement = configurable.getReplacementString();
        int replacementOffset = configurable.getReplacementOffset();
        if (replacement == null || replacementOffset < quote)
            return null;
        String value;
        try
        {
            value = doc.get(quote, replacementOffset - quote) + replacement;
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            return null;
        }
        value = value.startsWith("\"") ? value.substring(1).trim() : value.trim(); //$NON-NLS-1$
        return value.isEmpty() ? null : value;
    }

    /** ИР: список свойств в литерале без запятой; заменяется весь контекст внутри кавычек. */
    private static void addAllProperties(List<ICompletionProposal> result, IDocument doc, int quote, int offset)
    {
        try
        {
            String typed = doc.get(quote + 1, offset - quote - 1);
            List<String> names = new ArrayList<>();
            if (typed.indexOf(',') < 0 && result.size() > 1 && result.size() < 100)
            {
                for (ICompletionProposal proposal : result)
                {
                    if (!(SmartContentAssistProcessor.unwrapProposal(proposal)
                        instanceof ConfigurableCompletionProposal configurable))
                        continue;
                    int from = configurable.getReplacementOffset();
                    String replacement = configurable.getReplacementString();
                    if (from < quote || from > offset || replacement == null)
                        continue;
                    String name = doc.get(quote, from - quote) + replacement;
                    if (name.startsWith("\"")) //$NON-NLS-1$
                        name = name.substring(1);
                    name = name.trim();
                    String leaf = name.substring(name.lastIndexOf('.') + 1);
                    if (!IDENTIFIER.matcher(leaf).matches() || in(leaf, "ЭтотОбъект", "ThisObject")) //$NON-NLS-1$ //$NON-NLS-2$
                        continue;
                    if (!names.contains(leaf))
                        names.add(leaf);
                }
                names.sort(String.CASE_INSENSITIVE_ORDER);
                if (!names.isEmpty())
                {
                    int wordStart = SmartContentAssistProcessor.computeIdentifierWordStart(doc, offset);
                    result.add(BslAddedWordProposal.literalProperties(String.join(", ", names), quote + 1, //$NON-NLS-1$
                        doc.get(quote + 1, wordStart - quote - 1)));
                }
            }
        }
        catch (org.eclipse.jface.text.BadLocationException e)
        {
            // Документ изменился во время расчёта — генератор не добавляется.
        }
    }

    private static boolean isOurs(ICompletionProposal proposal, Request request)
    {
        ICompletionProposal raw = SmartContentAssistProcessor.unwrapProposal(proposal);
        return request.added.contains(raw) || raw instanceof ConfigurableCompletionProposal configurable
            && request.produced.contains(configurable.getReplacementString());
    }

    // ------------------------------------------------------------------------------------------
    // Набранное в литерале
    // ------------------------------------------------------------------------------------------

    /**
     * Текущий сегмент набранного: начало слова (после запятой или точки) и {@code мРодительскийКонтекст} —
     * путь до последней точки внутри элемента списка через запятую.
     */
    private record Segment(int start, String parent)
    {
        static Segment of(String typed)
        {
            // Пробелы вместо синтаксиса продолжения сохраняют смещения вставки в документе.
            typed = Pattern.compile("(?m)^[\\t ]*(?:\\||//[^\\r\\n]*)") //$NON-NLS-1$
                .matcher(typed).replaceAll(match -> " ".repeat(match.group().length())); //$NON-NLS-1$
            int comma = typed.lastIndexOf(',');
            int dot = typed.lastIndexOf('.');
            int start = Math.max(comma, dot) + 1;
            while (start < typed.length() && Character.isWhitespace(typed.charAt(start)))
                start++;
            String parent = dot > comma ? typed.substring(comma + 1, dot).trim() : ""; //$NON-NLS-1$
            return new Segment(start, parent);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Расчёт
    // ------------------------------------------------------------------------------------------

    /** Место параметра вызова: метод, имя параметра ({@code ИмяПараметраВызоваМетода}) и тип контекста. */
    private record Call(EObject target, List<Expression> args, int index, String method, String parameter,
        String context, Expression source, List<TypeItem> sourceTypes, Method moduleMethod, boolean constructor,
        boolean structureInsert)
    {
        @Override
        public String toString()
        {
            return method + "(" + index + ":" + parameter + ")@" + context //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                + (moduleMethod != null ? " module" : "") + (constructor ? " ctor" : ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        }
    }

    /**
     * Часть разбора вызова, не зависящая от типов фактических параметров: метод модуля, метод платформы
     * с вариантами параметров и типом-владельцем или тип конструктора с вариантами конструкторов.
     */
    private record CallTarget(EObject feature, String name, List<List<Parameter>> variants, String ownerName,
        BslContextDefMethod exported)
    {
        private CallTarget(EObject feature, String name, List<List<Parameter>> variants, String ownerName)
        {
            this(feature, name, variants, ownerName, null);
        }
    }

    /**
     * Общие модули конфигурации по имени в нижнем регистре — между проверками модулей: перебор всех общих
     * модулей на каждую проверку стоил ~0,85 мс на поиск. Слабые ссылки не держат ни модули, ни конфигурацию
     * ключа. Найденный модуль при выдаче сверяется по имени; не сошлось или нет имени — справочник строится заново.
     */
    private static final Map<Configuration, Map<String, java.lang.ref.WeakReference<CommonModule>>> COMMON_MODULES =
        Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static CommonModule cachedCommonModule(Configuration configuration, String name)
    {
        String key = lower(name);
        var byName = COMMON_MODULES.get(configuration);
        CommonModule found = byName != null ? validCommonModule(byName.get(key), key) : null;
        if (found != null)
            return found;
        // При совпадении имён — последний, как прежний перебор.
        Map<String, java.lang.ref.WeakReference<CommonModule>> rebuilt = new HashMap<>();
        for (CommonModule candidate : configuration.getCommonModules())
            if (candidate.getName() != null)
                rebuilt.put(lower(candidate.getName()), new java.lang.ref.WeakReference<>(candidate));
        COMMON_MODULES.put(configuration, rebuilt);
        return validCommonModule(rebuilt.get(key), key);
    }

    /**
     * Модель общего модуля ({@code CommonModule.getModule()}, ~1,6 мс) — между проверками модулей. Слабая ссылка:
     * модель освобождается первой же сборкой мусора, когда EDT её больше не держит; тогда берётся заново.
     * Сохранённая используется, только пока привязана к ресурсу и не стала заглушкой.
     */
    private static final Map<CommonModule, java.lang.ref.WeakReference<Module>> COMMON_MODULE_MODELS =
        Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static Module cachedModule(CommonModule common)
    {
        var reference = COMMON_MODULE_MODELS.get(common);
        Module model = reference != null ? reference.get() : null;
        if (model != null && !model.eIsProxy() && model.eResource() != null)
            return model;
        model = common.getModule();
        if (model != null && !model.eIsProxy())
            COMMON_MODULE_MODELS.put(common, new java.lang.ref.WeakReference<>(model));
        return model;
    }

    private static CommonModule validCommonModule(java.lang.ref.WeakReference<CommonModule> reference, String key)
    {
        CommonModule module = reference != null ? reference.get() : null;
        return module != null && !module.eIsProxy() && module.getName() != null && key.equals(lower(module.getName()))
            ? module : null;
    }

    static void installIndexes()
    {
        BslTypeCatalog.install();
        System.getProperties().put(FORM_PARAMETER_INDEX_CALLBACK,
            (BiConsumer<Map<String, String>, Module>) IndexedFormParameters::write);
    }

    static void stopIndexes()
    {
        System.getProperties().put(FORM_PARAMETER_INDEX_CALLBACK, (BiConsumer<Object, Object>) (index, module) -> {});
        BslTypeCatalog.stop();
    }

    /** Дополнительные параметры из кода формы в штатном экспортном описании её модуля. */
    private record IndexedFormParameters(String version, boolean complete, List<Parameter> entries)
    {
        private static final String KEY = "tormozit.form.parameters.v1";
        private static final String LOG = "bsl-form-parameter-index";

        /** Приёмник заполнения разворачивается по актуальному контексту формы при чтении индекса. */
        private record Parameter(String name, boolean receiver) {}

        static void write(Map<String, String> index, Module module)
        {
            if (module.getModuleType() != ModuleType.FORM_MODULE || !(module.eResource() instanceof BslResource source)
                || source.getURI() == null || !source.getURI().isPlatformResource())
                return;
            long started = System.nanoTime();
            String result = "unavailable";
            int count = 0;
            try
            {
                var scans = FORM_PARAMETER_SCANS.get();
                if (scans != null && scans.contains(module))
                {
                    result = "scan-in-progress";
                    return;
                }
                if (!source.isLinkedBatch() && !source.isResolveCrossReference())
                {
                    result = "unlinked";
                    return;
                }
                var parse = source.getParseResult();
                if (parse == null || parse.getRootASTElement() != module || BslSyntaxErrors.hasErrors(parse)
                    || BslAstCompleteness.isTruncated(parse))
                {
                    result = "incomplete-source";
                    return;
                }
                String version = BslModuleVersion.ofModel(source);
                if (version == null || !version.startsWith("f"))
                {
                    result = "unsaved-source";
                    return;
                }
                Analysis analysis = new Analysis(source, false, false, "", 0);
                analysis.canceled = Thread.currentThread()::isInterrupted;
                var export = analysis.formParameterExport(module, source.getURI().toString());
                List<Parameter> entries = new ArrayList<>();
                for (var entry : export.entries())
                {
                    if (!entry.name().isEmpty())
                        entries.add(new Parameter(entry.name(), false));
                    else if (entry.source().get() instanceof StaticFeatureAccess access && access.getName() != null)
                        entries.add(new Parameter(access.getName(), true));
                    else
                    {
                        result = "receiver-needs-model";
                        return;
                    }
                }
                if (!version.equals(BslModuleVersion.readySavedFile(source.getURI())))
                {
                    result = "source-changed";
                    return;
                }
                var bytes = new ByteArrayOutputStream();
                try (var out = new DataOutputStream(bytes))
                {
                    out.writeUTF(version);
                    out.writeBoolean(export.complete());
                    out.writeInt(entries.size());
                    for (var entry : entries)
                    {
                        out.writeUTF(entry.name());
                        out.writeBoolean(entry.receiver());
                    }
                }
                index.put(KEY, Base64.getEncoder().encodeToString(bytes.toByteArray()));
                count = entries.size();
                result = export.complete() ? "stored" : "stored-incomplete";
            }
            catch (org.eclipse.core.runtime.OperationCanceledException failure)
            {
                result = "canceled";
            }
            catch (IOException | RuntimeException | LinkageError failure)
            {
                result = "failed";
                Global.tempLogException(LOG, "write module=" + source.getURI(), failure);
            }
            finally
            {
                Global.tempLog(LOG, "module=" + source.getURI() + " event=write result=" + result + " count=" + count
                    + " linked=" + source.isLinkedBatch() + " resolved=" + source.isResolveCrossReference()
                    + " elapsedUs=" + (System.nanoTime() - started) / 1_000);
            }
        }

        static IndexedFormParameters read(XtextResource consumer, URI module)
        {
            long started = System.nanoTime();
            String result = "missing";
            try
            {
                String version = BslModuleVersion.readySavedFile(module);
                if (version == null)
                {
                    result = "unverified-source";
                    return null;
                }
                var services = consumer.getResourceServiceProvider();
                var provider = services == null ? null : services.get(IResourceDescriptionsProvider.class);
                if (provider == null || consumer.getResourceSet() == null)
                    return null;
                var descriptions = provider.getResourceDescriptions(consumer.getResourceSet());
                var description = descriptions == null ? null : descriptions.getResourceDescription(module);
                if (description == null)
                    return null;
                for (var exported : description.getExportedObjectsByType(BslPackage.Literals.MODULE))
                {
                    String encoded = exported.getUserData(KEY);
                    if (encoded == null)
                        continue;
                    try (var in = new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded))))
                    {
                        if (!version.equals(in.readUTF()))
                        {
                            result = "stale";
                            return null;
                        }
                        boolean complete = in.readBoolean();
                        int count = in.readInt();
                        if (count < 0 || count > in.available() / 3)
                            throw new IOException("Invalid form parameter count");
                        List<Parameter> entries = new ArrayList<>(count);
                        for (int i = 0; i < count; i++)
                            entries.add(new Parameter(in.readUTF(), in.readBoolean()));
                        if (in.available() != 0)
                            throw new IOException("Unexpected bytes in form parameter index");
                        result = complete ? "hit" : "hit-incomplete";
                        return new IndexedFormParameters(version, complete, List.copyOf(entries));
                    }
                }
                return null;
            }
            catch (org.eclipse.core.runtime.OperationCanceledException canceled)
            {
                result = "canceled";
                throw canceled;
            }
            catch (IOException | RuntimeException | LinkageError failure)
            {
                result = "failed";
                Global.tempLogException(LOG, "read module=" + module, failure);
                return null;
            }
            finally
            {
                Global.tempLog(LOG, "module=" + module + " consumer=" + consumer.getURI() + " event=read result=" + result
                    + " elapsedUs=" + (System.nanoTime() - started) / 1_000);
            }
        }
    }

    /** Полнота означает отсутствие источников неизвестных имён; пустой состав сам по себе не проверяется. */
    record ColumnComposition(List<String> names, boolean complete, boolean documentedRow, Expression columnSource,
        boolean independentOfReceiver, OpenConstructorLocation constructor, CompositionSource incompleteSource,
        DynamicFeatureAccessComputerHook.DocumentedColumns documentedColumns)
    {
        ColumnComposition(List<String> names, boolean complete, boolean documentedRow, Expression columnSource,
            boolean independentOfReceiver, OpenConstructorLocation constructor, CompositionSource incompleteSource)
        {
            this(names, complete, documentedRow, columnSource, independentOfReceiver, constructor, incompleteSource, null);
        }
    }

    private record ColumnConstructor(EObject owner, OpenReturnKind kind, List<String> path, boolean returnValue)
    {
        static ColumnConstructor returned(EObject owner, OpenReturnKind kind)
        {
            return owner == null ? null : new ColumnConstructor(owner, kind, List.of(), true);
        }

        ColumnConstructor field(String name)
        {
            List<String> fields = new ArrayList<>(path);
            fields.add(name);
            return new ColumnConstructor(owner, kind, List.copyOf(fields), returnValue);
        }
    }

    private record DocumentedColumns(boolean open, CompositionSource source,
        OpenConstructorLocation location, List<String> documentedNames, Map<String, List<String>> documentedTypes,
        Set<URI> dependencies) {}

    private record DocumentedColumnRead(DocumentedColumns columns, Set<URI> dependencies) {}

    private record UnknownMembers(CompositionSource source)
    {
        private static final UnknownMembers WITHOUT_SOURCE = new UnknownMembers(null);

        static UnknownMembers at(EObject cause)
        {
            var source = CompositionSource.at(cause);
            return source == null ? WITHOUT_SOURCE : new UnknownMembers(source);
        }
    }

    private static final CallTarget NO_CALL_TARGET = new CallTarget(null, null, List.of(), null);
    private static final CallTarget UNRESTRICTED_LITERAL_PARAMETER = new CallTarget(null, null, List.of(), null);

    private static final class Analysis
    {
        final XtextResource resource;
        final boolean manual;
        final boolean russian;
        final String parent;
        /** Литерал в документе: состояние переменных берётся здесь ({@code мПозицияВБлоке}). */
        final int position;
        final Module module;
        final Map<String, String> values = new LinkedHashMap<>();
        /** Типы значений по имени в нижнем регистре; запоминаются и для имён, ещё не попавших в список. */
        final Map<String, List<TypeItem>> valueTypes = new HashMap<>();
        final Map<String, Property> valueProperties = new HashMap<>();
        /** Свойство уже пополнило этот список типов в текущем анализе литерала. */
        private Map<Property, List<TypeItem>> mergedFormalKeyTypes;
        private Map<TypeItem, Type> formalKeyResolvedProxies;
        /** Заполняются только при переходе из литерала к параметру формы. */
        String formParameterKey;
        Map<String, EObject> formParameterTargets;
        Map<String, List<TypeItem>> jsonMapKeys = Map.of();
        /** Методы и события для общего описания значения литерала. */
        final Map<String, EObject> valueDescriptions = new HashMap<>();
        /** Типы слева от {@code [Имя]} и {@code .Свойство(Имя)}: по ним ищется источник в метаданных. */
        final List<TypeItem> indexedOwners = new ArrayList<>();
        /** Имя объекта метаданных → его URI, если значение собрано обходом модели, а не свойством. */
        final Map<String, URI> metadataTargets = new HashMap<>();

        void noteIndexedOwners(List<TypeItem> types)
        {
            for (TypeItem item : types)
                if (item != null && !indexedOwners.contains(item))
                    indexedOwners.add(item);
        }

        void rememberMetadata(String name, EObject object)
        {
            if (name == null || name.isBlank() || !(object instanceof MdObject))
                return;
            URI uri = EcoreUtil.getURI(object);
            if (uri != null && !uri.isEmpty())
                metadataTargets.putIfAbsent(lower(name.trim()), uri);
        }

        /** Источник значения в метаданных: свойство индекса или сам объект метаданных. */
        URI metadataTarget(String name)
        {
            if (name == null || name.isBlank())
                return null;
            URI fromProperty = navigableSource(property(name));
            if (fromProperty != null)
                return fromProperty;
            URI named = metadataTargets.get(lower(name.trim()));
            if (named != null)
                return named;
            if (indexedOwners.isEmpty() || resource.getResourceServiceProvider() == null)
                return null;
            DynamicFeatureAccessComputer computer = resource.getResourceServiceProvider()
                .get(DynamicFeatureAccessComputer.class);
            if (computer == null)
                return null;
            for (var pair : computer.getAllProperties(indexedOwners, resource))
            {
                if (pair == null || pair.getFirst() == null)
                    continue;
                for (Property candidate : pair.getFirst())
                {
                    if (candidate == null || isPropertyNameTemplate(candidate))
                        continue;
                    if (!name.equalsIgnoreCase(candidate.getName()) && !name.equalsIgnoreCase(candidate.getNameRu()))
                        continue;
                    URI uri = navigableSource(candidate);
                    if (uri != null)
                        return uri;
                }
            }
            return null;
        }

        void addMethod(Method method)
        {
            addDescribedValue(method.getName(), method);
        }

        private void addDescribedValue(String name, EObject object)
        {
            if (name == null || name.isBlank())
                return;
            add(name);
            valueDescriptions.putIfAbsent(lower(name.trim()), object);
        }

        /** Объект описания строки списка и подсказки при наведении. */
        EObject describe(String name)
        {
            EObject description = valueDescriptions.get(lower(name));
            return description != null ? description : info(name);
        }
        /** {@code ЛиНаборЗначенийПолный}. */
        boolean full;
        /** Полный список обработчиков может быть пустым после отбора по контекстам компиляции. */
        private boolean completeHandlerNames;
        private boolean completeSpreadsheetParameters;
        private boolean completeTemplateAreas;
        private boolean completeQueryParameters;
        /** Категория имени, если список описывает члены текущей формы. */
        private FormMemberCollection formMemberCollection;
        /** Значения взяты из реквизитов формы, которые модуль создаёт кодом: список заведомо неполный. */
        private boolean dynamicFormAttributes;
        /** Элементы и команды могут добавляться при выполнении; даже непустой список не полный. */
        private boolean dynamicFormCollection;
        /** Колонки добавляются с неизвестным именем: полноту нельзя восстановить следующей веткой. */
        private boolean incompleteColumns;
        /** Известные колонки заменяют штатный список. Полноту задаёт состав колонок, не шаблон «ИмяКолонки». */
        private boolean replaceStock;
        /** Исключён шаблон произвольного свойства: оставшиеся имена не образуют полный список. */
        private boolean incompleteProperties;
        /** Ограничивать полноту по веткам только при поиске роли в вызываемом методе. */
        ParameterSearch parameterSearch;
        boolean sortDirection;
        boolean treeSort;
        /** ИР мРежимПроверкиМодуля: поиск существования и добавление ключа не ограничены текущими именами. */
        boolean validation;
        BooleanSupplier canceled;
        private String assignmentIndexConsumer;
        private boolean traceColumnInsertions;
        /** Ветка учла {@code мРодительскийКонтекст}; иначе после точки значений нет. */
        boolean pathAware;
        /** {@code СчетчикиВызовов}. */
        final Map<String, Integer> calls = new HashMap<>();
        private ArgumentBindings argumentBindings;
        private record IncomingColumns(Set<String> names, OpenConstructorLocation documentation)
        {
            private static final IncomingColumns UNKNOWN = new IncomingColumns(Set.of(), null);

            boolean matches(List<String> columns)
            {
                return !columns.isEmpty() && names.size() == columns.size() && names.containsAll(columns);
            }
        }

        private Map<FormalParam, IncomingColumns> incomingColumns;
        private Map<Expression, Boolean> columnBounds;
        private int pendingExpressionTypes;
        private LiteralParameterPath literalParameterPath;
        private LiteralParameterScan literalParameterScan;
        private ArrayDeque<CapabilityUse> capabilityWork;
        private Map<EObject, CallTarget> capabilityTargets;
        private Map<URI, String> capabilityModuleVersions;
        private boolean capabilityVersionsIncomplete;
        private boolean capabilityUnresolved;

        private record ArgumentBindings(ArgumentBindings caller, Map<FormalParam, ArgumentBinding> arguments) {}

        private static final class ArgumentBinding
        {
            private final Expression actual;
            private List<TypeItem> types;

            private ArgumentBinding(Expression actual)
            {
                this.actual = actual;
            }
        }
        final Set<String> visitedParameters = new HashSet<>();
        final Pass pass;

        Analysis(XtextResource resource, boolean manual, boolean russian, String typed, int position)
        {
            this(resource, manual, russian, typed, position, new Pass());
        }

        Analysis(XtextResource resource, boolean manual, boolean russian, String typed, int position, Pass pass)
        {
            this.pass = pass;
            this.resource = resource;
            this.manual = manual;
            this.russian = russian;
            this.parent = Segment.of(typed).parent;
            this.position = position;
            this.module = !resource.getContents().isEmpty() && resource.getContents().get(0) instanceof Module m
                ? m : null;
        }

        void add(String name)
        {
            if (name != null && !name.isBlank())
                values.putIfAbsent(lower(name.trim()), name.trim());
        }

        /** Тип значения: для свойства, колонки, реквизита — его тип ({@code ТаблицаТипов} слова ИР). */
        void rememberTypes(String name, Collection<? extends TypeItem> types)
        {
            if (name == null || name.isBlank() || types == null || types.isEmpty())
                return;
            List<TypeItem> known = valueTypes.computeIfAbsent(lower(name.trim()), key -> new ArrayList<>());
            for (TypeItem type : types)
            {
                // Разрешённый тип: подсказка EDT разрешает ссылку относительно ресурса контекста, а у описания
                // строки его нет — неразрешённая ссылка давала «Свойство <null> Имя».
                Type resolved = resolve(type);
                TypeItem item = resolved != null ? resolved : type;
                if (item != null && !known.contains(item))
                    known.add(item);
            }
        }

        void add(String name, Collection<? extends TypeItem> types)
        {
            rememberTypes(name, types);
            add(name);
        }

        void add(String name, com._1c.g5.v8.dt.mcore.TypeDescription description)
        {
            add(name, description != null ? description.getTypes() : null);
        }

        /** Значение — само свойство типа (колонка, ключ структуры, свойство объекта). */
        void rememberProperty(Property property)
        {
            rememberProperty(property, dualName(property), null);
        }

        private void rememberProperty(Property property, String name, ValidationTimings timings)
        {
            if (name.isBlank())
                return;
            String propertyKey = lower(name);
            valueProperties.putIfAbsent(propertyKey, property);
            if (timings == null)
                rememberTypes(name, property.getTypes());
            else
            {
                String trimmed = name.trim();
                rememberFormalKeyTypes(property, trimmed.length() == name.length() ? propertyKey : lower(trimmed), timings);
            }
        }

        private void rememberFormalKeyTypes(Property property, String name, ValidationTimings timings)
        {
            List<TypeItem> known = valueTypes.get(name);
            if (known != null && mergedFormalKeyTypes != null && mergedFormalKeyTypes.get(property) == known)
            {
                timings.formalKeyPropertyTypeReuses++;
                return;
            }
            var types = property.getTypes();
            if (types == null || types.isEmpty())
                return;
            List<TypeItem> target = known != null ? known : new ArrayList<>();
            if (known == null)
                valueTypes.put(name, target);
            timings.measureWithNestedTime(ValidationPhase.FORMAL_KEY_PROPERTY_TYPES, () ->
            {
                mergeFormalKeyTypes(property, types, target, timings);
                return null;
            });
        }

        private void mergeFormalKeyTypes(Property property, Collection<? extends TypeItem> types, List<TypeItem> known,
            ValidationTimings timings)
        {
            timings.formalKeyPropertyTypeMerges++;
            boolean reusable = true;
            for (TypeItem item : types)
            {
                if (item == null)
                    continue;
                TypeItem candidate = item;
                if (item.eIsProxy())
                {
                    Type resolved = resolveFormalKeyProxy(item, timings);
                    if (resolved != null)
                        candidate = resolved;
                    else
                        // При следующем обращении разрешение может стать доступно.
                        reusable = false;
                }
                else
                    timings.formalKeyDirectTypeItems++;
                if (known.contains(candidate))
                    timings.formalKeyTypeDuplicates++;
                else
                {
                    known.add(candidate);
                    timings.formalKeyTypeAdds++;
                }
            }
            if (reusable)
            {
                if (mergedFormalKeyTypes == null)
                    mergedFormalKeyTypes = new IdentityHashMap<>();
                mergedFormalKeyTypes.put(property, known);
            }
        }

        private Type resolveFormalKeyProxy(TypeItem item, ValidationTimings timings)
        {
            if (formalKeyResolvedProxies == null)
                formalKeyResolvedProxies = pass.formalKeyResolvedProxies.computeIfAbsent(resource,
                    key -> new IdentityHashMap<>());
            Type resolved = formalKeyResolvedProxies.get(item);
            if (resolved != null)
            {
                timings.formalKeyProxyCacheHits++;
                return resolved;
            }
            timings.formalKeyProxyCacheMisses++;
            resolved = resolve(item);
            if (resolved != null)
                formalKeyResolvedProxies.put(item, resolved);
            else
                timings.formalKeyUnresolvedProxies++;
            return resolved;
        }

        /** Свойство, запомненное для значения литерала. */
        Property property(String name)
        {
            return name == null || name.isBlank() ? null : valueProperties.get(lower(name.trim()));
        }

        /** Динамический элемент коллекции важнее одноимённого свойства типа без источника. */
        void rememberIndexProperty(Property property, String name)
        {
            String key = lower(name);
            Property known = valueProperties.get(key);
            if (known == null || navigableSource(known) == null && navigableSource(property) != null)
                valueProperties.put(key, property);
            rememberTypes(name, property.getTypes());
        }

        /**
         * Описание строки списка: свойство с типом значения, как у строк свойств EDT. По нему список пишет
         * тип, а боковая подсказка — тип со ссылкой. Значению не из свойства (реквизит формы или метаданных,
         * параметр формы) — свойство с его типами.
         */
        Property info(String name)
        {
            Property property = valueProperties.get(lower(name));
            if (property != null && property.getTypes().stream().noneMatch(type -> type == null || type.eIsProxy()))
                return property;
            List<TypeItem> types = valueTypes.get(lower(name));
            if (types == null || types.isEmpty())
                return property;
            // Копия с разрешёнными типами (ссылками, без переноса из модели).
            Property derived = valueDescription(name, types);
            derived.setName(property != null && property.getName() != null ? property.getName() : name);
            derived.setNameRu(property != null && property.getNameRu() != null ? property.getNameRu() : name);
            return derived;
        }

        void addAll(Collection<String> names)
        {
            for (String name : names)
                add(name);
        }

        /**
         * Значения берутся из реквизитов формы. Если модуль формы вызывает {@code ИзменитьРеквизиты},
         * часть реквизитов и колонок создаётся кодом и в метаданных формы её нет — полного списка нет.
         */
        void formAttributesSource()
        {
            if (module != null && moduleForm() != null
                && !BslFormDynamicNames.formAttributesStrict(module, this::formAnalysisCanceled))
                dynamicFormAttributes = true;
        }

        /**
         * Литерал-аргумент вызова для штатных провайдеров списка EDT ({@code StringLiteralProposalService}):
         * при проверке они дополняют значения там, где собственных значений нет. При автодополнении
         * и при проверке контекст может связать вызов в теле метода с исходным литералом.
         */
        private Triple<EObject, List<Expression>, Integer> stockContext;
        private StringLiteral sourceLiteral;
        private String completionPrefix;
        private boolean validationForwardPath = true;
        private boolean stockAcceptsLiteral;
        private boolean confirmedFormName;
        private final Map<String, Triple<String, String, IBslStringLiteralProposalImageProvider>> forwardedStock =
            new LinkedHashMap<>();

        private List<Triple<String, String, IBslStringLiteralProposalImageProvider>> stockProposals(
            Triple<EObject, List<Expression>, Integer> context, String prefix, boolean completeOnly)
        {
            return pass.timings == null ? computeStockProposals(context, prefix, completeOnly)
                : pass.timings.measure(ValidationPhase.STOCK, () -> computeStockProposals(context, prefix, completeOnly));
        }

        private List<Triple<String, String, IBslStringLiteralProposalImageProvider>> computeStockProposals(
            Triple<EObject, List<Expression>, Integer> context, String prefix, boolean completeOnly)
        {
            StockServices stock = pass.stockServices(resource);
            if (stock == null)
                return List.of();
            var proposals = new ArrayList<Triple<String, String, IBslStringLiteralProposalImageProvider>>();
            ValidationTimings timings = pass.timings;
            for (var provider : stock.providers)
            {
                checkCanceled();
                String providerName = provider.getClass().getName();
                // Для диагностики берём поставщика, чья реализация перечисляет полный набор.
                // Дополнительные предложения других поставщиков этого расчёта не отменяют.
                if (completeOnly && !completeStockProvider(providerName))
                    continue;
                var timing = timings == null ? null : timings.providers.computeIfAbsent(providerName,
                    key -> new ValidationTimings.StockProviderTiming());
                long started = timing == null ? 0 : System.nanoTime();
                try
                {
                    if (timing != null)
                        timing.checks++;
                    if (!(timings == null ? provider.isAppropriate(context)
                        : timings.measure(ValidationPhase.STOCK_APPROPRIATE, () -> provider.isAppropriate(context))))
                        continue;
                    if (timing != null)
                        timing.appropriate++;
                    if (validation && parent.isEmpty() && context.getThird() == 0
                        && STOCK_FORM_PROVIDER.equals(providerName))
                    {
                        String value = literalText(context.getSecond().get(0));
                        if (BslTypeCatalog.contextualFormPath(value))
                        {
                            confirmedFormName = true;
                            return List.of();
                        }
                    }
                    var provided = stockProviderProposals(provider, context, prefix, stock, russian);
                    if (completeOnly && provided.isEmpty())
                        return List.of();
                    proposals.addAll(provided);
                    if (completeOnly && parent.isEmpty())
                    {
                        var formCatalog = stockFormCatalog(provider, stock, russian);
                        if (formCatalog != null)
                        {
                            stockAcceptsLiteral |= formCatalog.contains(literalText(sourceLiteral));
                            continue;
                        }
                        try
                        {
                            stockAcceptsLiteral |= timings == null
                                ? provider.isCorrectValue(literalText(sourceLiteral), context, stock.scopes, stock.slices)
                                : timings.measure(ValidationPhase.STOCK_CORRECT, () ->
                                    provider.isCorrectValue(literalText(sourceLiteral), context, stock.scopes, stock.slices));
                        }
                        catch (RuntimeException | LinkageError failure)
                        {
                            if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                                throw failure;
                            // Платформа принимает и русские, и английские имена первого сегмента.
                            proposals.addAll(stockProviderProposals(provider, context, prefix, stock, !russian));
                        }
                    }
                }
                catch (RuntimeException | LinkageError failure)
                {
                    if (validation || failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                        throw failure;
                }
                finally
                {
                    if (timing != null)
                        timing.nanos += System.nanoTime() - started;
                }
            }
            return proposals;
        }

        private List<Triple<String, String, IBslStringLiteralProposalImageProvider>> stockProviderProposals(
            IStringLiteralProposalProviderExtension provider, Triple<EObject, List<Expression>, Integer> context,
            String prefix, StockServices stock, boolean russian)
        {
            if (STOCK_FORM_PROVIDER.equals(provider.getClass().getName())
                && BslTypeCatalog.contextualFormName(literalText(sourceLiteral)))
            {
                return measureValidation(ValidationPhase.STOCK_COMPUTE,
                    () -> BslTypeCatalog.withoutFormCatalog(
                        () -> provider.computeProposals(context, prefix, stock.scopes, stock.slices, russian)));
            }
            var forms = stockFormCatalog(provider, stock, russian);
            if (forms != null)
                return forms.forPrefix(prefix);
            return measureValidation(ValidationPhase.STOCK_COMPUTE,
                () -> provider.computeProposals(context, prefix, stock.scopes, stock.slices, russian));
        }

        private BslTypeCatalog.FormCatalog stockFormCatalog(IStringLiteralProposalProviderExtension provider,
            StockServices stock, boolean russian)
        {
            if (!validation || !STOCK_FORM_PROVIDER.equals(provider.getClass().getName())
                || formLookupMode() != FormLookupMode.CACHED)
                return null;
            String value = literalText(sourceLiteral);
            if (BslTypeCatalog.contextualFormName(value))
                return null;
            ScriptVariant language = formCatalogLanguage(value);
            if (language == null)
                language = russian ? ScriptVariant.RUSSIAN : ScriptVariant.ENGLISH;
            return cachedFormCatalog(provider, stock, language);
        }

        private static boolean completeStockProvider(String name)
        {
            String prefix = "com._1c.g5.v8.dt.bsl.ui.internal.contentassist.stringliteral.StringLiteralProposalProvider"; //$NON-NLS-1$
            return name.equals(STOCK_FORM_PROVIDER) || name.equals(prefix + "PredefinedValue") //$NON-NLS-1$
                || name.equals(prefix + "Rights"); //$NON-NLS-1$
        }

        private boolean forwardStockProposals(EObject target, List<Expression> args, int index)
        {
            // Даже пустой ответ провайдера может зависеть от текста исходного литерала.
            noteLiteralRestriction();
            // Сохраняем вид вызова и остальные аргументы, которые проверяет поставщик EDT.
            List<Expression> forwardedArgs = new ArrayList<>(args);
            forwardedArgs.set(index, sourceLiteral);
            var context = Tuples.create(target, forwardedArgs, index);
            if (validation)
                return addStockValues(context, true);
            var proposals = stockProposals(context, completionPrefix, false);
            for (var proposal : proposals)
                if (proposal.getFirst() != null)
                    forwardedStock.putIfAbsent(proposal.getFirst(), proposal);
            if (proposals.isEmpty())
                return false;
            pathAware = true;
            full = true;
            return true;
        }

        private boolean addStockValues(Triple<EObject, List<Expression>, Integer> context, boolean forwarded)
        {
            List<Expression> stockArgs = context.getSecond();
            Integer stockIndex = context.getThird();
            if (stockArgs == null || stockIndex == null || stockIndex < 0 || stockIndex >= stockArgs.size()
                || !(stockArgs.get(stockIndex) instanceof StringLiteral))
            {
                // При спуске в вызываемый метод аргументом бывает переменная. Штатный FuncCtor
                // безусловно приводит аргумент к StringLiteral: раньше здесь ловилось исключение.
                values.clear();
                full = false;
                return false;
            }
            try
            {
                if (!forwarded && validation && parent.isEmpty() && sourceLiteral == stockArgs.get(stockIndex)
                    && sourceLiteral.eContainer() == context.getFirst() && confirmStockFormName(context))
                {
                    confirmedFormName = true;
                    return true;
                }
                Map<String, String> found = new LinkedHashMap<>();
                // parent — путь без последней точки; провайдеры ждут набранный текст до курсора.
                String typed = parent.isEmpty() ? "" : parent + "."; //$NON-NLS-1$ //$NON-NLS-2$
                var proposals = stockProposals(context, typed, forwarded);
                if (confirmedFormName)
                    return true;
                for (var proposal : proposals)
                {
                    String text = proposal.getFirst() != null ? proposal.getFirst() : ""; //$NON-NLS-1$
                    if (text.startsWith("\"")) //$NON-NLS-1$
                        text = text.substring(1);
                    if (!text.regionMatches(true, 0, typed, 0, typed.length()))
                        continue;
                    String rest = text.substring(typed.length());
                    int dot = rest.indexOf('.');
                    String name = (dot >= 0 ? rest.substring(0, dot) : rest).trim();
                    if (!name.isEmpty())
                        found.putIfAbsent(lower(name), name);
                }
                if (found.isEmpty())
                    return false;
                // Ключи уже в нижнем регистре, имена без пробелов по краям: повторный lower не нужен.
                found.forEach(values::putIfAbsent);
                pathAware = true;
                full = true;
                return true;
            }
            catch (RuntimeException | LinkageError e)
            {
                // Штатный список не рассчитался — значения не добавляем, литерал не проверяется.
                if (e instanceof org.eclipse.core.runtime.OperationCanceledException)
                    throw e;
                if (!forwarded)
                {
                    values.clear();
                    full = false;
                }
                return false;
            }
        }

        private boolean confirmStockFormName(Triple<EObject, List<Expression>, Integer> context)
        {
            FormLookupMode mode = formLookupMode();
            if (mode == FormLookupMode.LEGACY || context.getThird() != 0
                || !formNameArgument(context.getFirst(), sourceLiteral))
                return false;
            String value = literalText(sourceLiteral);
            if (BslTypeCatalog.contextualFormName(value))
                return false;
            ScriptVariant language = mode == FormLookupMode.CACHED ? formCatalogLanguage(value)
                : qualifiedFormNameLanguage(value);
            if (language == null)
                return false;
            return measureValidation(ValidationPhase.STOCK_FORM_EXACT, () ->
            {
                StockServices stock = pass.stockServices(resource);
                if (stock == null)
                    return false;
                for (var provider : stock.providers)
                {
                    if (!STOCK_FORM_PROVIDER.equals(provider.getClass().getName()) || !provider.isAppropriate(context))
                        continue;
                    boolean found;
                    try
                    {
                        if (mode == FormLookupMode.CACHED)
                        {
                            var catalog = cachedFormCatalog(provider, stock, language);
                            found = catalog != null && catalog.contains(value);
                            if (pass.timings != null)
                            {
                                if (found)
                                    pass.timings.stockFormCacheHits++;
                                else
                                    pass.timings.stockFormCacheMisses++;
                            }
                        }
                        else
                            found = provider.isCorrectValue(value, context, stock.scopes, stock.slices);
                    }
                    catch (RuntimeException | LinkageError failure)
                    {
                        if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                            throw failure;
                        found = false;
                    }
                    if (found && pass.timings != null)
                        pass.timings.stockFormExactAccepted++;
                    return found;
                }
                return false;
            });
        }

        private FormLookupMode formLookupMode()
        {
            return pass.timings == null ? FormLookupMode.CACHED : pass.timings.formLookupMode;
        }

        private BslTypeCatalog.FormCatalog cachedFormCatalog(IStringLiteralProposalProviderExtension provider,
            StockServices stock, ScriptVariant language)
        {
            try
            {
                var result = BslTypeCatalog.formCatalog(resource, language,
                    () -> measureValidation(ValidationPhase.STOCK_FORM_CATALOG_BUILD,
                        () ->
                        {
                            checkCanceled();
                            return BslTypeCatalog.projectFormProposals(resource, provider, stock.scopes, stock.slices, language);
                        }));
                if (result == null)
                    return null;
                if (result.built() && pass.timings != null)
                    pass.timings.stockFormCatalogBuilds++;
                return result.catalog();
            }
            catch (RuntimeException | LinkageError failure)
            {
                if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                    throw failure;
                return null;
            }
        }

        void finish()
        {
            if (validation && values.isEmpty() && stockContext != null && !dynamicFormCollection
                && !completeHandlerNames && !completeSpreadsheetParameters && !completeQueryParameters
                && !completeTemplateAreas)
                addStockValues(stockContext, false);
            if (dynamicFormAttributes || dynamicFormCollection || incompleteColumns || incompleteProperties)
                full = false;
            // Защита всех веток: шаблон имени не является значением и не подтверждает полноту.
            for (var iterator = values.entrySet().iterator(); iterator.hasNext();)
            {
                String key = iterator.next().getKey();
                Property property = valueProperties.get(key);
                if (property != null && isPropertyNameTemplate(property))
                {
                    iterator.remove();
                    valueProperties.remove(key);
                    valueTypes.remove(key);
                    full = false;
                }
            }
            if (!parent.isEmpty() && !pathAware)
            {
                values.clear();
                full = false;
            }
        }

        boolean hasCompleteValues()
        {
            return full && (!values.isEmpty() || completeHandlerNames || completeSpreadsheetParameters
                || completeQueryParameters || completeTemplateAreas);
        }

        // ---- ЗаполнитьТаблицуВозможныхЗначенийЛитерала: литерал-параметр вызова ----

        void call(EObject target, List<Expression> args, int index, String structureType)
        {
            boolean queryScopeOwner = BslQueryResultTypes.beginOpenModuleCalculation(module);
            try
            {
                callInScope(target, args, index, structureType);
            }
            finally
            {
                BslQueryResultTypes.endOpenModuleCalculation(queryScopeOwner);
            }
        }

        private void callInScope(EObject target, List<Expression> args, int index, String structureType)
        {
            checkCanceled();
            if (validation && structureType.isEmpty() && index == 0 && target instanceof Invocation invocation)
            {
                var names = pass.queryParameters.names(invocation,
                    () -> canceled != null && canceled.getAsBoolean());
                if (names != null)
                {
                    noteLiteralRestriction();
                    names.forEach(this::add);
                    completeQueryParameters = true;
                    full = true;
                    return;
                }
            }
            if (!validation && structureType.isEmpty() && index == 0 && parent.isEmpty()
                && target instanceof Invocation invocation && BslQueryResultTypes.isQueryParametersInsert(invocation))
            {
                var parameters = BslQueryResultTypes.queryParametersOf(invocation);
                if (!parameters.isEmpty())
                {
                    parameters.forEach((name, property) ->
                    {
                        add(name);
                        rememberProperty(property);
                    });
                    return;
                }
            }
            if (structureType.isEmpty() && index >= 0 && !(target instanceof IndexAccess))
                stockContext = Tuples.create(target, args, index);
            if (structureType.isEmpty() && isTypeNameArgument(target, index))
            {
                noteLiteralRestriction();
                typeNameLiteral((Invocation)target);
                return;
            }
            if (target instanceof IndexAccess access)
            {
                if (structureType.isEmpty())
                {
                    noteLiteralRestriction();
                    indexAccess(access);
                }
                return;
            }
            Expression table = structureType.isEmpty() && target instanceof Invocation invocation
                ? valueTableColumnArgumentOwner(invocation, index) : null;
            if (table != null)
            {
                List<TypeItem> tableTypes = typesOf(table);
                boolean valueTable = hasType(tableTypes, "ValueTable"); //$NON-NLS-1$
                if (valueTable)
                {
                    noteLiteralRestriction();
                    // Сигнатуры обоих методов платформы называют этот параметр «Колонки».
                    stockContext = null;
                    full = true;
                    addCallColumns(tableTypes, table, false);
                    replaceStock |= !values.isEmpty();
                    return;
                }
            }
            CallTarget resolved = literalCallTarget(target, index, true);
            if (resolved == UNRESTRICTED_LITERAL_PARAMETER)
            {
                full = false;
                return;
            }
            Call call = describe(target, args, index, false, resolved);
            if (call == null)
            {
                if (literalParameterScan != null)
                    literalParameterScan.inconclusive = true;
                if (validation && structureType.isEmpty() && index == 0 && target instanceof Invocation invocation
                    && invocation.getMethodAccess() instanceof DynamicFeatureAccess access
                    && in(access.getName(), "Сортировать", "Sort")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    // Свойства строки из штатного списка не подтверждают состав колонок для сортировки.
                    stockContext = null;
                }
                return;
            }
            if (call.moduleMethod != null)
                moduleMethodCall(call, structureType);
            else if (structureType.isEmpty())
            {
                noteLiteralRestriction();
                platformCall(call);
            }
        }

        /** ИР: ЗаполнитьТаблицуСлов, ветка Тип("…") с полным набором имён из внешнего вызова. */
        void typeNameLiteral(Invocation invocation)
        {
            EObject outer = enclosingCall(invocation);
            if (!(outer instanceof Invocation outerInvocation) || outerInvocation.getMethodAccess() == null)
                return;
            FeatureAccess access = outerInvocation.getMethodAccess();
            String method = access.getName();
            List<String> names = typeNames(typeArgumentReturnTypes(access));
            if (names.size() > 1)
                addAll(names);
            else if (in(method, "УстановитьЭлементУправления", "SetControl")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                add(russian ? "ПолеВвода" : "TextBox"); //$NON-NLS-1$ //$NON-NLS-2$
                add(russian ? "ПолеВыбора" : "ComboBox"); //$NON-NLS-1$ //$NON-NLS-2$
                add(russian ? "Флажок" : "CheckBox"); //$NON-NLS-1$ //$NON-NLS-2$
            }
            else if (in(method, "Выполнить", "Execute") && outerInvocation.getParams().indexOf(invocation) == 4 //$NON-NLS-1$ //$NON-NLS-2$
                && access instanceof DynamicFeatureAccess dynamic
                && hasType(typesOf(dynamic.getSource()), "DataCompositionTemplateComposer")) //$NON-NLS-1$
            {
                add(russian ? "ГенераторМакетаКомпоновкиДанных" : "DataCompositionTemplateGenerator"); //$NON-NLS-1$ //$NON-NLS-2$
                add(russian ? "ГенераторМакетаКомпоновкиДанныхДляКоллекцииЗначений" //$NON-NLS-1$
                    : "DataCompositionValueCollectionTemplateGenerator"); //$NON-NLS-1$
            }
            full = !values.isEmpty();
        }

        /** Свойства выражения слева от строкового индекса. */
        void indexAccess(IndexAccess access)
        {
            Expression owner = access.getSource();
            List<TypeItem> types = typesOf(owner);
            if (!validation)
            {
                Map<String, List<TypeItem>> keys = new LinkedHashMap<>();
                for (TypeItem item : types)
                {
                    Type type = resolve(item);
                    if (type == null)
                        continue;
                    for (TypeItem alternative : BslDocCommentTypeMerge.alternatives(type))
                        BslInvocationTypeRules.jsonMapEntries(alternative).forEach((key, value) ->
                            keys.computeIfAbsent(key, name -> new ArrayList<>()).addAll(value));
                }
                jsonMapKeys = keys;
            }
            // Таблицы менеджера временных таблиц: М.Таблицы["…"] (ИР стр. 7770, issue 889)
            if (!validation && access.getIndex() instanceof StringLiteral literal && hasType(types, "QueryTempTables")) //$NON-NLS-1$
            {
                List<String> names = BslTempTableSessions.literalNames(literal, org.eclipse.xtext.util.CancelIndicator.NullImpl);
                addAll(names != null && !names.isEmpty() ? names : tempTableNames());
                return;
            }
            full = collectIndexOwnerProperties(owner, types);
            if (validation && resource.getURI() != null
                && resource.getURI().toString().endsWith("/CommonModules/МультиязычностьСервер/Module.bsl")
                && "Период".equals(literalText(access.getIndex())))
                Global.tempLog("bsl-unstable-query-columns", "module=" + resource.getURI()
                    + " offset=" + offsetOf(access.getIndex()) + " projectValidation=" + pass.projectValidation
                    + " complete=" + full + " ownerTypes=" + typeNames(types) + " columns=" + values);
        }

        private CallTarget literalCallTarget(EObject target, int index, boolean allowSkip)
        {
            checkCanceled();
            if (index < 0)
                return NO_CALL_TARGET;
            Map<EObject, CallTarget> known = pass.callTargets.computeIfAbsent(resource, key -> new IdentityHashMap<>());
            CallTarget resolved = known.get(target);
            if (resolved == null)
            {
                resolved = pass.timings == null ? callTarget(target, index, allowSkip)
                    : pass.timings.measure(ValidationPhase.CALL_TARGET, () -> callTarget(target, index, allowSkip));
                // Пропуск относится к позиции аргумента, а цель вызова общая для всех аргументов.
                if (resolved != UNRESTRICTED_LITERAL_PARAMETER)
                    known.put(target, resolved);
            }
            else
            {
                if (pass.timings != null)
                    pass.timings.targetHits++;
                if (allowSkip && resolved.exported() != null
                    && skipExportedLiteralParameter(resolved.exported(), index, false))
                    return UNRESTRICTED_LITERAL_PARAMETER;
            }
            return resolved;
        }

        private Call describe(EObject target, List<Expression> args, int index, boolean includeModuleReceiverTypes,
            CallTarget resolved)
        {
            if (resolved == NO_CALL_TARGET)
                return null;
            if (target instanceof OperatorStyleCreator)
            {
                Parameter parameter = chooseParameter(resolved.variants(), args, index);
                return new Call(target, args, index, resolved.name(), parameter != null ? dualName(parameter) : "", //$NON-NLS-1$
                    resolved.name(), null, List.of(), null, true, false);
            }
            FeatureAccess access = ((Invocation)target).getMethodAccess();
            String method = access.getName() != null ? access.getName() : ""; //$NON-NLS-1$
            Expression source = access instanceof DynamicFeatureAccess dynamic ? dynamic.getSource() : null;
            if (resolved.feature() instanceof Method moduleMethod)
            {
                String parameter = index < moduleMethod.getFormalParams().size()
                    ? nullToEmpty(moduleMethod.getFormalParams().get(index).getName()) : ""; //$NON-NLS-1$
                // Прямой вызов метода модуля анализирует его параметры и фактические аргументы.
                List<TypeItem> sourceTypes = includeModuleReceiverTypes && source != null ? typesOf(source) : List.of();
                return new Call(target, args, index, nullToEmpty(moduleMethod.getName()), parameter, "", source, //$NON-NLS-1$
                    sourceTypes, moduleMethod, false, false);
            }
            Type structureOwner = null;
            if (validation && access instanceof DynamicFeatureAccess dynamic
                && in(method, "Вставить", "Insert")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                structureOwner = measureValidation(ValidationPhase.STRUCTURE_INSERT_OWNER, () -> structureInsertOwner(dynamic));
                if (structureOwner != null && pass.timings != null)
                    pass.timings.structureInsertReceiverSkips++;
            }
            List<TypeItem> sourceTypes = structureOwner != null ? List.of(structureOwner)
                : source != null ? typesOf(source) : List.of();
            Parameter parameter = chooseParameter(resolved.variants(), args, index);
            String context = resolved.ownerName() != null ? resolved.ownerName()
                : source == null ? GLOBAL_CONTEXT : firstTypeName(sourceTypes);
            return new Call(target, args, index, method, parameter != null ? dualName(parameter) : "", //$NON-NLS-1$
                context, source, sourceTypes, null, false, structureOwner != null);
        }

        /** Вызываемый метод или тип конструктора; {@code NO_CALL_TARGET} — не разрешился. */
        private CallTarget callTarget(EObject target, int index, boolean allowSkip)
        {
            if (target instanceof OperatorStyleCreator creator)
            {
                Type type = resolve(creator.getType());
                if (type == null)
                    return NO_CALL_TARGET;
                List<List<Parameter>> variants = new ArrayList<>();
                for (Ctor ctor : Global.typeConstructors(type))
                    variants.add(ctor.getParams());
                return new CallTarget(type, typeName(type), variants, null);
            }
            if (!(target instanceof Invocation invocation) || invocation.getMethodAccess() == null)
                return NO_CALL_TARGET;
            FeatureAccess access = invocation.getMethodAccess();
            boolean resolveInLocalScope = sourceLiteral != null && validation && pass.partialEditorValidation
                && access instanceof StaticFeatureAccess && access.eResource() == resource;
            List<FeatureEntry> entries = featureEntries(access);
            // При наборе и в исходной модели чужого модуля готовых записей метода может не быть.
            // Разрешаем динамическое обращение штатным вычислителем, как BslExpectedTypePremiums.featureTypes.
            if (entries.isEmpty() && access instanceof DynamicFeatureAccess
                && (REQUEST.get() != null && !validation || validation && access.eResource() != resource))
            {
                var services = resource.getResourceServiceProvider();
                DynamicFeatureAccessComputer computer = services != null
                    ? services.get(DynamicFeatureAccessComputer.class) : null;
                if (computer != null)
                    entries = DynamicFeatureAccessComputer.resolveDynamicFeatureAccess(access, computer);
            }
            for (FeatureEntry entry : entries)
            {
                EObject feature = entry != null ? entry.getFeature() : null;
                if (feature != null && feature.eIsProxy())
                    feature = EcoreUtil.resolve(feature, resource);
                BslContextDefMethod uniqueExport = null;
                // Экспортный метод общего модуля приходит методом его контекста — нужен исходный метод модуля
                // (как ParamHintHtmlModifier.sourceMethod).
                if (feature instanceof BslContextDefMethod exported
                    && exported.getSourceUri() != null)
                {
                    if (entries.size() == 1 || entries.stream().allMatch(candidate ->
                        candidate != null && candidate.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) == exported))
                        uniqueExport = exported;
                    if (allowSkip && uniqueExport != null && skipExportedLiteralParameter(uniqueExport, index, true))
                        return UNRESTRICTED_LITERAL_PARAMETER;
                    EObject sourceMethod = sourceMethod(exported);
                    if (sourceMethod instanceof Method && !sourceMethod.eIsProxy())
                        feature = sourceMethod;
                }
                if (feature instanceof Method moduleMethod && !feature.eIsProxy()
                    && (!resolveInLocalScope || moduleMethod.eResource() != null))
                    return new CallTarget(moduleMethod, null, List.of(), null, uniqueExport);
                if (feature instanceof com._1c.g5.v8.dt.mcore.Method platformMethod && !feature.eIsProxy())
                {
                    List<List<Parameter>> variants = new ArrayList<>();
                    for (ParamSet set : platformMethod.getParamSet())
                        variants.add(set.getParams());
                    Type owner = EcoreUtil2.getContainerOfType(platformMethod, Type.class);
                    return new CallTarget(platformMethod, null, variants, owner != null ? typeName(owner) : null,
                        uniqueExport);
                }
            }
            if (resolveInLocalScope)
            {
                Method local = resolveLocalLiteralCall(access);
                if (local != null)
                    return new CallTarget(local, null, List.of(), null);
            }
            return NO_CALL_TARGET;
        }

        private boolean skipExportedLiteralParameter(BslContextDefMethod exported, int index, boolean beforeSource)
        {
            if (!validation || pass.timings == null || index < 0)
                return false;
            long started = System.nanoTime();
            URI source = exported.getSourceUri();
            if (source.isRelative())
            {
                EObject context = exported instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMockMethod mock
                    && mock.getContext() != null ? mock.getContext() : exported;
                Resource contextResource = context.eResource();
                if (contextResource != null && contextResource.getURI() != null)
                    source = source.resolve(contextResource.getURI());
            }
            ExportLiteralFlags flags = exportLiteralFlags;
            byte flag = flags.read(source, exported.getName(), index);
            pass.timings.exportedLiteralLookupNanos += System.nanoTime() - started;
            switch (flag)
            {
                case ExportLiteralFlags.ON -> pass.timings.exportedLiteralFlagOn++;
                case ExportLiteralFlags.OFF ->
                {
                    if (capabilityWork != null && !flags.retainProof(source, exported.getName(), index, capabilityModuleVersions))
                        capabilityVersionsIncomplete = true;
                    pass.timings.exportedLiteralFlagOff++;
                    pass.timings.exportedLiteralParameterSkips++;
                    if (beforeSource)
                        pass.timings.exportedLiteralSourceSkips++;
                    return true;
                }
                default -> pass.timings.exportedLiteralFlagUnknown++;
            }
            return false;
        }

        /** Повторный поиск статического вызова в штатном scope для текущей модели редактора. */
        private Method resolveLocalLiteralCall(FeatureAccess access)
        {
            Method caller = methodOf(access);
            Environmental context = EcoreUtil2.getContainerOfType(access, Environmental.class);
            if (module == null || caller == null || context == null || context.environments() == null
                || access.getName() == null || access.getName().isEmpty())
                return null;
            try
            {
                IScopeProvider scopes = resource.getResourceServiceProvider().get(IScopeProvider.class);
                if (scopes == null)
                    return null;
                var spec = BslFactory.eINSTANCE.createMethodsScopeSpec();
                spec.setModule(module);
                spec.setMethod(caller);
                spec.setEnvironments(context.environments());
                IScope scope = scopes.getScope(spec, BslPackage.Literals.METHODS_SCOPE_SPEC__METHOD_REF);
                var description = scope.getSingleElement(QualifiedName.create(access.getName()));
                EObject callee = description == null ? null : description.getEObjectOrProxy();
                return callee instanceof Method method && !method.eIsProxy() && method.eResource() == resource
                    ? method : null;
            }
            catch (RuntimeException | LinkageError failure)
            {
                if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                    throw failure;
                return null;
            }
        }

        /**
         * Исходный метод экспортного метода: готовая связанная модель, общая модель
         * ({@link #sharedSourceMethod}), затем {@link EcoreUtil#resolve(EObject, EObject)} в наборе контекста.
         * Запоминается в проходе по набору ресурсов контекста и полному URI.
         */
        EObject sourceMethod(com._1c.g5.v8.dt.bsl.model.BslContextDefMethod exported)
        {
            return resolveSourceMethod(exported);
        }

        private EObject resolveSourceMethod(com._1c.g5.v8.dt.bsl.model.BslContextDefMethod exported)
        {
            return pass.timings == null ? findSourceMethod(exported)
                : pass.timings.measure(ValidationPhase.SOURCE, () -> findSourceMethod(exported));
        }

        private EObject findSourceMethod(com._1c.g5.v8.dt.bsl.model.BslContextDefMethod exported)
        {
            EObject context = exported instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMockMethod mock
                && mock.getContext() != null ? mock.getContext() : exported;
            var sourceUri = exported.getSourceUri();
            var contextResource = context.eResource();
            if (sourceUri.isRelative() && contextResource != null)
                sourceUri = sourceUri.resolve(contextResource.getURI());
            var sourceResourceUri = sourceUri.trimFragment();
            if (pass.comparisonDependency != null && ForeignModuleModel.isBslResource(sourceUri))
            {
                var comparisonModel = sourceResourceUri.equals(pass.comparisonDependency.getURI())
                    ? pass.comparisonDependency : ForeignModuleModel.peek(sourceUri, contextResource, false);
                if (comparisonModel == null)
                    pass.missingValidationModules.add(sourceResourceUri);
                return comparisonModel != null && sourceUri.hasFragment()
                    ? comparisonModel.getEObject(sourceUri.fragment()) : null;
            }
            Object resolutionScope = contextResource == null ? null
                : contextResource.getResourceSet() != null ? contextResource.getResourceSet() : contextResource;
            Map<URI, EObject> known = resolutionScope != null
                ? pass.sourceMethods.computeIfAbsent(resolutionScope, key -> new HashMap<>()) : null;
            EObject cached = known != null ? known.get(sourceUri) : null;
            if (cached != null)
                return cached;
            boolean completion = REQUEST.get() != null;
            if ((completion || validation || pass.projectValidation) && ForeignModuleModel.isBslResource(sourceUri))
            {
                if (!completion && sourceResourceUri.equals(resource.getURI()) && sourceUri.hasFragment())
                {
                    // Этот AST уже принадлежит текущему анализу. Экспортный контекст
                    // может находиться в другом ресурсе, хотя метод объявлен здесь.
                    EObject local = resource.getEObject(sourceUri.fragment());
                    boolean resolved = local instanceof Method && !local.eIsProxy();
                    if (resolved)
                        return local;
                }
                Set<URI> missing = MISSING_COMPLETION_MODULES.get();
                XtextResource model = completion ? null : pass.cleanEditorDependency(sourceResourceUri);
                if (model == null)
                    model = ForeignModuleModel.peek(sourceUri, contextResource, completion && missing == null);
                if (model == null && !completion && pass.projectValidation)
                {
                    checkCanceled();
                    model = pass.projectValidationModules.computeIfAbsent(sourceResourceUri, dependency ->
                    {
                        Global.tempLog("bsl-literal-dependency-requests", "run="
                            + (pass.timings == null ? 0 : pass.timings.started)
                            + " module=" + resource.getURI() + " dependency=" + dependency
                            + " method=" + exported.getName() + " capabilityProbe=" + (capabilityWork != null));
                        return prepareLiteralDependency(dependency);
                    }).orElse(null);
                    checkCanceled();
                }
                if (model == null)
                {
                    if (missing != null)
                        missing.add(sourceResourceUri);
                    if (validation && !pass.projectValidation)
                        pass.missingValidationModules.add(sourceResourceUri);
                }
                EObject sourceMethod = model != null && sourceUri.hasFragment()
                    ? model.getEObject(sourceUri.fragment()) : null;
                if (sourceMethod instanceof Method && !sourceMethod.eIsProxy())
                {
                    if (known != null)
                        known.put(sourceUri, sourceMethod);
                    return sourceMethod;
                }
                if (completion)
                    return null;
            }
            Method shared = sharedSourceMethod(sourceResourceUri, exported.getName());
            if (shared != null)
            {
                if (known != null)
                    known.put(sourceUri, shared);
                return shared;
            }
            EObject proxy = org.eclipse.emf.ecore.EcoreFactory.eINSTANCE.createEObject();
            ((org.eclipse.emf.ecore.InternalEObject)proxy).eSetProxyURI(exported.getSourceUri());
            EObject sourceMethod = EcoreUtil.resolve(proxy, context);
            if (known != null)
                known.put(sourceUri, sourceMethod);
            return sourceMethod;
        }

        private Optional<XtextResource> prepareLiteralDependency(URI dependency)
        {
            boolean compare = sourceLiteral != null && LITERAL_MODEL_COMPARISON.get() == null
                && dependency.toString().endsWith("/CommonModules/УправлениеДоступомСлужебный/Module.bsl")
                && isModelComparisonLiteral(sourceLiteral, literalText(sourceLiteral));
            if (compare)
                LITERAL_MODEL_COMPARISON.set(new LiteralModelComparison(sourceLiteral, dependency, canceled));
            try
            {
                return Optional.ofNullable(ForeignModuleModel.prepareForProjectLiteralCheck(dependency, this::checkCanceled));
            }
            finally
            {
                if (compare)
                    LITERAL_MODEL_COMPARISON.remove();
            }
        }

        /**
         * Метод общего модуля из его модели, которую отдаёт {@code CommonModule.getModule()}: EDT держит её общей
         * для всех проверок. Разрешение {@code getSourceUri} в наборе ресурсов проверяемого модуля заново грузило
         * и разбирало общий модуль для каждого вызывающего модуля. {@code null} — не общий модуль или метод не
         * найден: тогда прежний путь.
         */
        Method sharedSourceMethod(URI sourceResourceUri, String methodName)
        {
            List<String> segments = sourceResourceUri.segmentsList();
            int src = segments.indexOf("src"); //$NON-NLS-1$
            if (methodName == null || src < 0 || src + 2 >= segments.size()
                || !"CommonModules".equals(segments.get(src + 1)) || configuration() == null) //$NON-NLS-1$
                return null;
            String name = URI.decode(segments.get(src + 2));
            // Не найденный после перестройки справочника в этом проходе не ищем снова: перестройка — полный перебор.
            CommonModule common = pass.missingCommonModules.contains(lower(name)) ? null : cachedCommonModule(configuration(), name);
            if (common == null)
                pass.missingCommonModules.add(lower(name));
            Module model = common != null ? cachedModule(common) : null;
            if (model == null || model.eIsProxy())
                return null;
            return pass.moduleMethods.computeIfAbsent(model, module ->
            {
                // При совпадении имён — первый, как прежний перебор.
                Map<String, Method> byName = new HashMap<>();
                for (Method method : module.allMethods())
                    if (method.getName() != null)
                        byName.putIfAbsent(lower(method.getName()), method);
                return byName;
            }).get(lower(methodName));
        }

        /** {@code ПодобратьВариантСинтаксисаМетодаПоТипамПараметров}, как в {@link BslExpectedTypePremiums}. */
        Parameter chooseParameter(List<List<Parameter>> variants, List<Expression> args, int index)
        {
            List<List<Parameter>> withIndex = new ArrayList<>();
            for (List<Parameter> variant : variants)
                if (variant.size() > index)
                    withIndex.add(variant);
            if (withIndex.isEmpty())
                return null;
            if (withIndex.size() > 1)
                for (int i = 0; i < Math.min(args.size(), index); i++)
                {
                    List<String> actual = typeNames(typesOf(args.get(i)));
                    if (actual.isEmpty())
                        continue;
                    for (List<Parameter> variant : withIndex)
                        for (String formal : typeNames(variant.get(i).getType()))
                            if (containsIgnoreCase(actual, formal))
                                return variant.get(index);
                }
            return withIndex.get(withIndex.size() - 1).get(index);
        }

        /** Общее правило для прямого вызова и анализа параметра через вызываемый метод. */
        boolean isStructurePropertyProbe(String method, List<TypeItem> ownerTypes)
        {
            return hasType(ownerTypes, "Structure", "FixedStructure", "FormDataStructure") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                && in(method, "Свойство", "Property"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Только охватывающие ветки Тогда; Иначе и соседние ветки сюда не попадают. */
        void addGuardedStructureKeys(Call call)
        {
            if (call.source == null || !parent.isEmpty()
                || validation && (!(call.args.get(call.index) instanceof StringLiteral literal)
                    || values.containsKey(lower(literalText(literal)))))
                return;
            addGuardedStructureKeys(call.target, call.source);
        }

        void addGuardedStructureKeys(EObject location, Expression source)
        {
            String receiver = lower(withoutSpaces(text(source)));
            if (receiver.isEmpty())
                return;
            for (EObject child = location; child != null && !(child instanceof Method)
                && !(child instanceof Module); child = child.eContainer())
            {
                checkCanceled();
                if (child.eContainer() instanceof Conditional conditional
                    && child.eContainingFeature() == BslPackage.Literals.CONDITIONAL__STATEMENTS)
                {
                    Map<String, List<String>> keys = pass.guardedStructureKeys.get(conditional);
                    if (keys == null)
                    {
                        keys = new HashMap<>();
                        collectGuardedStructureKeys(conditional.getPredicate(), keys);
                        pass.guardedStructureKeys.put(conditional, keys);
                    }
                    List<String> names = keys.get(receiver);
                    if (names != null)
                        addAll(names);
                }
            }
        }

        /** Положительный вызов Свойство и его конъюнкции; без разрешения ссылок и расчёта типов. */
        void collectGuardedStructureKeys(Expression predicate, Map<String, List<String>> keys)
        {
            checkCanceled();
            if (predicate instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.AND)
            {
                collectGuardedStructureKeys(binary.getLeft(), keys);
                collectGuardedStructureKeys(binary.getRight(), keys);
            }
            else if (predicate instanceof Invocation probe && !probe.getParams().isEmpty()
                && probe.getParams().get(0) instanceof StringLiteral key
                && probe.getMethodAccess() instanceof DynamicFeatureAccess access
                && in(access.getName(), "Свойство", "Property")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                String receiver = lower(withoutSpaces(text(access.getSource())));
                if (!receiver.isEmpty())
                    keys.computeIfAbsent(receiver, ignored -> new ArrayList<>()).add(literalText(key));
            }
        }

        /**
         * В области вызова есть {@code Таблица.Колонки.Добавить(…)} той же таблицы, где имя колонки — не строковый
         * литерал: такая колонка в типе таблицы не видна.
         */
        boolean hasColumnAddWithUnknownName(Call call)
        {
            Expression owner = columnListOwner(call.source);
            String table = owner != null ? withoutSpaces(text(owner)) : ""; //$NON-NLS-1$
            return !table.isEmpty() && hasUnknownMemberAdd(scopeOf(call.target), table, true, 0, 0);
        }

        /**
         * У переменной {@code variable} в области {@code scope} добавляется колонка таблицы ({@code columns}) или
         * ключ структуры с именем — не строковым литералом: EDT такой член в тип не заносит. Ищется: прямой вызов
         * в области; присвоение из вызова метода модуля — по его {@code Возврат}; передача переменной параметром
         * метода модуля — не глубже одной процедуры ({@code procedureDepth}). Цепочка возвратов — до
         * {@link #MAX_UNKNOWN_ADD_DEPTH}. Результат запоминается в проходе.
         */
        boolean hasUnknownMemberAdd(EObject scope, String variable, boolean columns, int procedureDepth, int depth)
        {
            return unknownMemberAdd(scope, variable, columns, procedureDepth, depth) != null;
        }

        private UnknownMembers unknownMemberAdd(EObject scope, String variable, boolean columns, int procedureDepth, int depth)
        {
            return pass.timings == null ? findUnknownMemberAdd(scope, variable, columns, procedureDepth, depth)
                : pass.timings.measure(ValidationPhase.COMPLETENESS,
                    () -> findUnknownMemberAdd(scope, variable, columns, procedureDepth, depth));
        }

        private UnknownMembers findUnknownMemberAdd(EObject scope, String variable, boolean columns, int procedureDepth, int depth)
        {
            if (scope == null || variable.isEmpty())
                return null;
            if (depth > MAX_UNKNOWN_ADD_DEPTH)
                return traceColumnInsertions ? UnknownMembers.WITHOUT_SOURCE : null;
            String key = (columns ? "c:" : "s:") + procedureDepth + ":" + depth + ":" + lower(variable); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            Map<String, UnknownMembers> known = pass.unknownMemberAdds.computeIfAbsent(scope, k -> new HashMap<>());
            if (known.containsKey(key))
                return known.get(key);
            if (!visitingMemberAdds.computeIfAbsent(scope, k -> new HashSet<>()).add(key))
                return null;
            UnknownMembers result = null;
            try
            {
                Iterable<EObject> candidates = BslStructureInsertCommentTypes.dynamicPropertyCheckActive()
                    ? cancellableContents(UNKNOWN_MEMBER_SOURCE_INDEX.get(scope, scope.eResource(),
                        () -> indexUnknownMemberSources(scope, this::checkCanceled))
                        .getOrDefault(withoutSpaces(variable), List.of()))
                    : contents(scope, Invocation.class, SimpleStatement.class, ForEachStatement.class);
                for (EObject object : candidates)
                {
                    UnknownMembers candidate = null;
                    if (object instanceof Invocation invocation)
                    {
                        if (isUnknownMemberAdd(invocation, variable, columns))
                            candidate = UnknownMembers.at(invocation);
                        // Для скорости спускаемся в вызываемые процедуры только из исходного контекста.
                        else if (procedureDepth == 0 || traceColumnInsertions)
                            candidate = passedToUnknownAdd(invocation, variable, columns, depth);
                    }
                    else if (object instanceof ForEachStatement loop && columns && matches(loop.getVariableAccess(), variable))
                        candidate = expressionUnknownMembers(loop.getCollection(), true, procedureDepth, depth);
                    else if (object instanceof SimpleStatement statement && matches(statement.getLeft(), variable))
                        candidate = expressionUnknownMembers(statement.getRight(), columns, procedureDepth, depth);
                    if (candidate == null)
                        continue;
                    result = combineColumnSources(result, candidate);
                    if (traceColumnInsertions ? result.source() == null : result.source() != null)
                        break;
                }
                if ((result == null || traceColumnInsertions && result.source() != null)
                    && procedureDepth != 1 && scope instanceof Method method)
                    result = combineColumnSources(result, findInCallers(method, variable,
                        argument -> expressionUnknownMembers(argument, columns, 2, depth + 1)));
                known.put(key, result);
                return result;
            }
            finally
            {
                visitingMemberAdds.get(scope).remove(key);
            }
        }

        private UnknownMembers combineColumnSources(UnknownMembers previous, UnknownMembers candidate)
        {
            if (!traceColumnInsertions || previous == null)
                return candidate;
            if (candidate == null || previous.equals(candidate))
                return previous;
            return UnknownMembers.WITHOUT_SOURCE;
        }

        private boolean stopAtColumnSource(UnknownMembers result)
        {
            return result != null && (!traceColumnInsertions || result.source() == null);
        }

        /** Объявление, чтения и передача параметра дальше используют один входной состав. */
        private boolean hasCompleteIncomingColumns(FormalParam parameter, List<String> names)
        {
            if (names.isEmpty())
                return false;
            if (incomingColumns == null)
                incomingColumns = new IdentityHashMap<>();
            IncomingColumns incoming = incomingColumns.get(parameter);
            if (incoming == null)
            {
                // Пока разбираются вызовы, рекурсивный вход не считается доказательством полноты.
                incomingColumns.put(parameter, IncomingColumns.UNKNOWN);
                incoming = incomingTableColumns(parameter);
                incomingColumns.put(parameter, incoming);
            }
            return incoming.matches(names);
        }

        private IncomingColumns incomingTableColumns(FormalParam parameter)
        {
            Method method = EcoreUtil2.getContainerOfType(parameter, Method.class);
            Module module = EcoreUtil2.getContainerOfType(parameter, Module.class);
            if (method == null || module == null)
                return IncomingColumns.UNKNOWN;
            int index = method.getFormalParams().indexOf(parameter);
            if (index < 0 || method.isExport() || method.getName() == null || !BslCallingModules.names(method).isEmpty()
                || pass.contents(method, BslNodeLookup::checkCanceled, SimpleStatement.class).stream().anyMatch(node ->
                    matches(((SimpleStatement)node).getLeft(), parameter.getName())))
                return IncomingColumns.UNKNOWN;
            Set<String> incoming = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            OpenConstructorLocation documentation = null;
            boolean sameDocumentation = true;
            for (EObject node : pass.contents(module, BslNodeLookup::checkCanceled, Invocation.class, ExecuteStatement.class))
            {
                BslNodeLookup.checkCanceled();
                if (node instanceof ExecuteStatement)
                    return IncomingColumns.UNKNOWN;
                if (!(node instanceof Invocation call) || !(call.getMethodAccess() instanceof StaticFeatureAccess access))
                    continue;
                if (in(access.getName(), "Вычислить", "Eval")) //$NON-NLS-1$ //$NON-NLS-2$
                    return IncomingColumns.UNKNOWN;
                if (!method.getName().equalsIgnoreCase(access.getName()))
                    continue;
                var entries = access.getFeatureEntries();
                if (entries.isEmpty() || entries.stream().anyMatch(entry -> entry.getFeature() == null || entry.getFeature().eIsProxy()))
                    return IncomingColumns.UNKNOWN;
                if (entries.stream().noneMatch(entry -> entry.getFeature() == method))
                    continue;
                if (index >= call.getParams().size())
                    return IncomingColumns.UNKNOWN;
                Expression argument = call.getParams().get(index);
                int pending = pendingExpressionTypes;
                List<TypeItem> types = typesOf(argument);
                List<TypeItem> tables = withoutUndefined(types);
                boolean known = !types.isEmpty() && tables.stream().allMatch(BslLiteralValues::isColumnTable);
                ColumnComposition composition = known && !tables.isEmpty() ? columnCompositionAtOwner(tables, argument) : null;
                boolean complete = pending == pendingExpressionTypes && known
                    && (composition == null || composition.complete());
                if (!complete)
                    return IncomingColumns.UNKNOWN;
                if (composition != null)
                {
                    incoming.addAll(composition.names());
                    var target = composition.constructor();
                    sameDocumentation &= target != null && (documentation == null || documentation.equals(target));
                    documentation = target;
                }
            }
            return new IncomingColumns(incoming, sameDocumentation ? documentation : null);
        }

        private UnknownMembers findInCallers(Method method, String variable,
            java.util.function.Function<Expression, UnknownMembers> inspectArgument)
        {
            int index = -1;
            for (int i = 0; i < method.getFormalParams().size(); i++)
                if (variable.equalsIgnoreCase(method.getFormalParams().get(i).getName()))
                    index = i;
            Module owner = EcoreUtil2.getContainerOfType(method, Module.class);
            if (index < 0 || owner == null || method.getName() == null)
                return null;
            Iterable<EObject> candidates = validation
                ? cancellableContents(sourceIndex(owner).invocationsNamed(owner, method.getName(), this::checkCanceled))
                : contents(owner, Invocation.class);
            UnknownMembers result = null;
            for (EObject object : candidates)
                if (object instanceof Invocation invocation && invocation.getMethodAccess() != null
                    && method.getName().equalsIgnoreCase(invocation.getMethodAccess().getName())
                    && index < invocation.getParams().size() && calleeOf(invocation) == method)
                {
                    result = combineColumnSources(result, inspectArgument.apply(invocation.getParams().get(index)));
                    if (stopAtColumnSource(result))
                        return result;
                }
            return result;
        }

        private static final int MAX_UNKNOWN_ADD_DEPTH = 6;

        /** Область и ключ, разбираемые сейчас этим анализом: защита от циклических вызовов. */
        private final Map<EObject, Set<String>> visitingMemberAdds = new IdentityHashMap<>();

        /** Прямое изменение состава через коллекцию колонок, структуру или выгрузку журнала. */
        private boolean isUnknownMemberAdd(Invocation invocation, String variable, boolean columns)
        {
            if (invocation.getParams().isEmpty())
                return false;
            Expression first = invocation.getParams().get(0);
            if (columns && matches(first, variable) && unloadsEventLog(invocation))
                return true;
            if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess add))
                return false;
            if (!columns)
                return in(add.getName(), "Вставить", "Insert") && matches(add.getSource(), variable) //$NON-NLS-1$ //$NON-NLS-2$
                    && literalText(first).isEmpty();
            if (!(add.getSource() instanceof DynamicFeatureAccess collection)
                || !in(collection.getName(), "Колонки", "Columns") || !matches(collection.getSource(), variable)) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            boolean insert = in(add.getName(), "Вставить", "Insert"); //$NON-NLS-1$ //$NON-NLS-2$
            if (insert ? invocation.getParams().size() < 2 : !in(add.getName(), "Добавить", "Add")) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            Expression name = insert ? invocation.getParams().get(1) : first;
            return literalText(name).isEmpty()
                && (!traceColumnInsertions || !(name instanceof StringLiteral) && !isEmptyArgument(name));
        }

        /**
         * Переменная передана параметром метода модуля, и там в неё добавляется член с неизвестным именем.
         */
        private UnknownMembers passedToUnknownAdd(Invocation invocation, String variable, boolean columns, int depth)
        {
            List<Expression> args = invocation.getParams();
            UnknownMembers result = null;
            for (int index = 0; index < args.size(); index++)
                if (matches(args.get(index), variable))
                {
                    Method callee = calleeOf(invocation);
                    if (callee != null && index < callee.getFormalParams().size())
                    {
                        result = combineColumnSources(result,
                            unknownMemberAdd(callee, nullToEmpty(callee.getFormalParams().get(index).getName()),
                                columns, 1, depth + 1));
                        if (stopAtColumnSource(result))
                            return result;
                    }
                }
            return result;
        }

        /** Первый параметр платформенного {@code ВыгрузитьЖурналРегистрации}: журнал дописывает свои колонки. */
        private boolean unloadsEventLog(Invocation invocation)
        {
            FeatureAccess access = invocation.getMethodAccess();
            String written = access == null ? "" : nullToEmpty(access.getName()); //$NON-NLS-1$
            if (!in(written, "ВыгрузитьЖурналРегистрации", "UnloadEventLog")) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            CallTarget target = resolvedCallTarget(invocation);
            boolean platform = target.feature() instanceof com._1c.g5.v8.dt.mcore.Method method && !method.eIsProxy();
            return platform;
        }

        /** Метод модуля, вернувший значение вызова, возвращает переменную с неизвестным именем члена. */
        private UnknownMembers returnsUnknownAdd(Invocation source, boolean columns, int procedureDepth, int depth)
        {
            if (depth > MAX_UNKNOWN_ADD_DEPTH)
                return null;
            Method callee = calleeOf(source);
            if (callee == null)
                return null;
            UnknownMembers result = null;
            for (EObject object : contents(callee, ReturnStatement.class))
                if (object instanceof ReturnStatement statement && statement.getExpression() != null
                    && methodOf(statement) == callee)
                {
                    Expression value = statement.getExpression();
                    result = combineColumnSources(result, expressionUnknownMembers(value, columns, procedureDepth, depth + 1));
                    if (stopAtColumnSource(result))
                        return result;
                }
            return result;
        }

        /**
         * Явный список колонок копирования задаёт состав результата. Если в рассчитанном типе
         * есть лишь часть списка, нельзя проверять отсутствие остальных колонок.
         * {@code null} — вызов без применимого явного списка.
         */
        private Boolean copiedColumnListComplete(Invocation invocation, DynamicFeatureAccess access,
            List<TypeItem> sourceTypes)
        {
            if (!isTableType(sourceTypes) || !isColumnCopy(access))
                return null;
            boolean second = in(access.getName(), "Скопировать", "Copy"); //$NON-NLS-1$ //$NON-NLS-2$
            int index = second ? 1 : 0;
            if (index >= invocation.getParams().size())
                return null;
            String names = literalText(invocation.getParams().get(index));
            if (names.isBlank())
                return null;
            List<Property> known = columnProperties(typesOf(invocation));
            boolean complete = java.util.Arrays.stream(names.split(",", -1)).map(String::trim) //$NON-NLS-1$
                .allMatch(name -> !name.isEmpty() && known.stream().anyMatch(property ->
                    name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu())));
            return complete;
        }

        private boolean isColumnCopy(DynamicFeatureAccess access)
        {
            return in(access.getName(), "Скопировать", "Copy", "СкопироватьКолонки", "CopyColumns"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        }

        /** Полнота схемы коллекции из внешнего источника. {@code null} — вызов к таким источникам не относится. */
        private Boolean externalColumnSetComplete(Invocation invocation)
        {
            FeatureAccess access = invocation.getMethodAccess();
            if (access == null)
                return null;
            String name = access.getName();
            if (access instanceof DynamicFeatureAccess output && in(name, "Вывести", "Output", "ЗакончитьВывод", "EndOutput")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            {
                String processor = "DataCompositionResultValueCollectionOutputProcessor"; //$NON-NLS-1$
                CallTarget target = resolvedCallTarget(invocation);
                boolean composition = processor.equals(target.ownerName()) || hasType(typesOf(output.getSource()), processor);
                if (composition)
                    return false; // Колонки результата задаёт макет СКД.
            }
            boolean global = access instanceof StaticFeatureAccess && in(name,
                "ПолучитьИзВременногоХранилища", "GetFromTempStorage", "ЗначениеИзСтрокиВнутр", "ValueFromStringInternal", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                "ЗначениеИзФайла", "ValueFromFile", "ПрочитатьЗначениеJSON", "ReadJSONValue", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                "XMLЗначение", "XMLValue"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean storage = access instanceof DynamicFeatureAccess && invocation.getParams().isEmpty()
                && in(name, "Получить", "Get"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean xml = access instanceof DynamicFeatureAccess && in(name, "ПрочитатьXML", "ReadXML"); //$NON-NLS-1$ //$NON-NLS-2$
            if (!global && !storage && !xml)
                return null;
            CallTarget target = resolvedCallTarget(invocation);
            boolean platform = target.feature() instanceof com._1c.g5.v8.dt.mcore.Method;
            boolean external;
            if (global)
            {
                // Пока вызов не связан, платформенный источник нельзя исключить по одному имени.
                Module owner = EcoreUtil2.getContainerOfType(invocation, Module.class);
                external = platform || target == NO_CALL_TARGET && (owner == null
                    || owner.allMethods().stream().noneMatch(method -> name.equalsIgnoreCase(method.getName())));
            }
            else
            {
                String ownerName = storage ? "ValueStorage" : "XDTOSerializer"; //$NON-NLS-1$ //$NON-NLS-2$
                external = platform && ownerName.equals(target.ownerName());
                if (!external)
                    external = hasType(typesOf(((DynamicFeatureAccess)access).getSource()), ownerName);
            }
            return external ? BslInvocationTypeRules.hasDeclaredExternalColumns(invocation, access) : null;
        }

        /**
         * Поле структуры — таблица, собранная с {@code Колонки.Добавить(не литерал)}.
         * Значение поля ищется во {@code Вставить} и в присваивании, в том числе у вызывающего метода
         * либо в методе, который вернул структуру.
         */
        private UnknownMembers propertyCarriesUnknownColumns(DynamicFeatureAccess access, int procedureDepth, int depth)
        {
            if (access.getName() == null)
                return null;
            return propertyCarriesUnknownColumns(access.getSource(), access.getName(), procedureDepth, depth);
        }

        private UnknownMembers propertyCarriesUnknownColumns(Expression source, String property, int procedureDepth, int depth)
        {
            if (isSimpleName(source))
                return variablePropertyHasUnknownColumns(scopeOf(source), text(source), property, procedureDepth, depth);
            return source instanceof Invocation invocation
                ? returnedPropertyHasUnknownColumns(invocation, property, procedureDepth, depth) : null;
        }

        /** У переменной-структуры {@code variable} поле {@code property} получено из значения с неизвестными колонками. */
        private UnknownMembers variablePropertyHasUnknownColumns(EObject scope, String variable, String property,
            int procedureDepth, int depth)
        {
            if (scope == null || variable.isEmpty() || property.isEmpty())
                return null;
            if (depth > MAX_UNKNOWN_ADD_DEPTH)
                return traceColumnInsertions ? UnknownMembers.WITHOUT_SOURCE : null;
            String key = "p:" + depth + ":" + lower(variable) + ":" + lower(property); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            if (!visitingMemberAdds.computeIfAbsent(scope, k -> new HashSet<>()).add(key))
                return null;
            UnknownMembers result = null;
            try
            {
                for (EObject object : contents(scope, Invocation.class, SimpleStatement.class))
                {
                    UnknownMembers candidate = null;
                    if (object instanceof Invocation invocation && isPropertyInsert(invocation, variable, property))
                        candidate = expressionUnknownMembers(invocation.getParams().get(1), true, procedureDepth, depth);
                    else if (object instanceof SimpleStatement statement && statement.getRight() != null
                        && statement.getLeft() instanceof DynamicFeatureAccess field
                        && property.equalsIgnoreCase(field.getName()) && matches(field.getSource(), variable))
                        candidate = expressionUnknownMembers(statement.getRight(), true, procedureDepth, depth);
                    else if (object instanceof SimpleStatement statement && statement.getRight() instanceof Invocation call
                        && matches(statement.getLeft(), variable))
                        candidate = returnedPropertyHasUnknownColumns(call, property, procedureDepth, depth + 1);
                    result = combineColumnSources(result, candidate);
                    if (stopAtColumnSource(result))
                        break;
                }
                if ((result == null || traceColumnInsertions && result.source() != null)
                    && procedureDepth != 1 && depth < MAX_UNKNOWN_ADD_DEPTH && scope instanceof Method method)
                    result = combineColumnSources(result, findInCallers(method, variable,
                        argument -> propertyCarriesUnknownColumns(argument, property, 2, depth + 1)));
            }
            finally
            {
                visitingMemberAdds.get(scope).remove(key);
            }
            return result;
        }

        /** {@code variable.Вставить("property", значение)} или {@code variable.Insert}. */
        private boolean isPropertyInsert(Invocation invocation, String variable, String property)
        {
            if (invocation.getParams().size() < 2 || !(invocation.getMethodAccess() instanceof DynamicFeatureAccess add)
                || !in(add.getName(), "Вставить", "Insert") || !matches(add.getSource(), variable)) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            String key = literalText(invocation.getParams().get(0));
            return !key.isEmpty() && key.equalsIgnoreCase(property);
        }

        /** Метод вернул структуру, у которой поле {@code property} пришло из значения с неизвестными колонками. */
        private UnknownMembers returnedPropertyHasUnknownColumns(Invocation source, String property, int procedureDepth, int depth)
        {
            if (depth > MAX_UNKNOWN_ADD_DEPTH)
                return traceColumnInsertions ? UnknownMembers.WITHOUT_SOURCE : null;
            Method callee = calleeOf(source);
            if (callee == null)
                return null;
            UnknownMembers result = null;
            for (EObject object : contents(callee, ReturnStatement.class))
                if (object instanceof ReturnStatement statement && statement.getExpression() != null
                    && methodOf(statement) == callee)
                {
                    Expression value = statement.getExpression();
                    UnknownMembers candidate = null;
                    if (isSimpleName(value))
                        candidate = variablePropertyHasUnknownColumns(callee, text(value), property, procedureDepth, depth);
                    else if (value instanceof Invocation invocation)
                        candidate = returnedPropertyHasUnknownColumns(invocation, property, procedureDepth, depth + 1);
                    else if (value instanceof DynamicFeatureAccess access && property.equalsIgnoreCase(access.getName()))
                        candidate = expressionUnknownMembers(access, true, procedureDepth, depth);
                    result = combineColumnSources(result, candidate);
                    if (stopAtColumnSource(result))
                        return result;
                }
            return result;
        }

        /** Происхождение таблицы или её строки: имя, результат функции, получение строки и индекс. */
        private UnknownMembers expressionUnknownMembers(Expression expression, boolean columns, int procedureDepth, int depth)
        {
            return pass.timings == null ? inspectUnknownMembers(expression, columns, procedureDepth, depth)
                : pass.timings.measure(ValidationPhase.COMPLETENESS,
                    () -> inspectUnknownMembers(expression, columns, procedureDepth, depth));
        }

        private UnknownMembers inspectUnknownMembers(Expression expression, boolean columns, int procedureDepth, int depth)
        {
            if (expression == null)
                return null;
            if (depth > MAX_UNKNOWN_ADD_DEPTH)
                return traceColumnInsertions ? UnknownMembers.WITHOUT_SOURCE : null;
            UnknownMembers aliased = null;
            if (columns && (expression instanceof StaticFeatureAccess || expression instanceof DynamicFeatureAccess))
            {
                aliased = unknownColumnAliasSource(expression);
                if (stopAtColumnSource(aliased))
                    return aliased;
            }
            if (expression instanceof StaticFeatureAccess access && isSimpleName(access))
            {
                var parameter = columns ? openColumnParameter(access) : null;
                if (!traceColumnInsertions && parameter != null && parameter.source() != null)
                    return parameter;
                var addition = unknownMemberAdd(scopeOf(access), text(access), columns, procedureDepth, depth);
                var combined = combineColumnSources(aliased, addition);
                if (combined != null)
                    return combined;
                return traceColumnInsertions && parameter != null ? UnknownMembers.WITHOUT_SOURCE : parameter;
            }
            if (expression instanceof Invocation invocation)
            {
                Boolean externalComplete = columns ? externalColumnSetComplete(invocation) : null;
                if (externalComplete != null)
                    return externalComplete ? null : unresolvedColumnOrigin(invocation);
                var returned = returnsUnknownAdd(invocation, columns, procedureDepth, depth);
                if (returned != null)
                    return returned;
                // Неполнота сохраняется и у одиночной строки, и у массива строк (НайтиСтроки).
                if (columns && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                {
                    List<TypeItem> sourceTypes = typesOf(access.getSource());
                    Boolean projectionComplete = BslInvocationTypeRules.columnProjectionComplete(
                        invocation, access, sourceTypes, this::typesOf);
                    if (projectionComplete != null)
                        return projectionComplete ? null : unresolvedColumnOrigin(invocation);
                    Boolean copiedColumnsComplete = copiedColumnListComplete(invocation, access, sourceTypes);
                    if (copiedColumnsComplete != null)
                        return copiedColumnsComplete ? null : unresolvedColumnOrigin(invocation);
                    // При копировании без явного списка неполнота приходит от источника. У результата загрузки
                    // тип получателя может быть «Произвольный», а тип самой копии задан комментарием переменной.
                    if (isColumnCopy(access) && (isTableType(sourceTypes) || resolvedCallTarget(invocation) == NO_CALL_TARGET))
                    {
                        var result = expressionUnknownMembers(access.getSource(), true, procedureDepth, depth + 1);
                        if (result != null)
                            return result;
                    }
                    if (isTableType(sourceTypes))
                    {
                        List<TypeItem> resultTypes = typesOf(invocation);
                        if (hasType(resultTypes, "ValueTableRow", "ValueTreeRow")
                            || hasType(elementTypes(resultTypes), "ValueTableRow", "ValueTreeRow")
                            || in(access.getName(), "НайтиСтроки", "FindRows"))
                            return expressionUnknownMembers(access.getSource(), true, procedureDepth, depth);
                    }
                }
            }
            if (columns && expression instanceof IndexAccess index)
            {
                List<TypeItem> indexedTypes = typesOf(index);
                if (hasType(indexedTypes, "ValueTableRow", "ValueTreeRow")) //$NON-NLS-1$ //$NON-NLS-2$
                    return expressionUnknownMembers(index.getSource(), true, procedureDepth, depth);

                // При вычисляемом ключе тип значения может содержать лишь колонки, добавленные после чтения.
                if (index.getIndex() != null && !(index.getIndex() instanceof StringLiteral)
                    && !(index.getIndex() instanceof NumberLiteral))
                {
                    boolean unknown = indexedTypes.isEmpty() || hasType(indexedTypes, "Arbitrary") //$NON-NLS-1$
                        || isTableType(indexedTypes);
                    if (unknown)
                        return unresolvedColumnOrigin(index.getIndex());
                }
            }
            if (columns && expression instanceof DynamicFeatureAccess access)
            {
                Expression owner = access.getSource();
                if (in(access.getName(), "Строки", "Rows") //$NON-NLS-1$ //$NON-NLS-2$
                    && hasType(typesOf(owner), "ValueTree", "ValueTreeRow")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    var result = expressionUnknownMembers(owner, true, procedureDepth, depth + 1);
                    if (result != null)
                        return combineColumnSources(aliased, result);
                }
                if (isTableType(typesOf(expression)))
                {
                    var result = propertyCarriesUnknownColumns(access, procedureDepth, depth);
                    if (result != null)
                        return combineColumnSources(aliased, result);
                }
            }
            if (aliased != null)
                return aliased;
            // Тип «ТаблицаЗначений» без колонок в модели: комментарий, поле структуры, параметр.
            // Пустой список — не полный состав. Исключение — конструктор «Новый ТаблицаЗначений».
            return columns && openDeclaredTable(expression) ? UnknownMembers.WITHOUT_SOURCE : null;
        }

        private UnknownMembers unknownColumnAliasSource(Expression expression)
        {
            if (!traceColumnInsertions)
            {
                var call = BslStructureInsertCommentTypes.unknownColumnAliasAddition(expression);
                return call == null ? null : UnknownMembers.at(call);
            }
            Set<CompositionSource> sources = new LinkedHashSet<>();
            BslStructureInsertCommentTypes.collectUnknownColumnAliasAdditions(expression, call -> {
                checkCanceled();
                var source = CompositionSource.at(call);
                sources.add(source);
                return source == null || sources.size() > 1;
            });
            if (sources.isEmpty())
                return null;
            return sources.size() == 1 && !sources.contains(null)
                ? new UnknownMembers(sources.iterator().next()) : UnknownMembers.WITHOUT_SOURCE;
        }

        private UnknownMembers unresolvedColumnOrigin(EObject cause)
        {
            return traceColumnInsertions ? UnknownMembers.WITHOUT_SOURCE : UnknownMembers.at(cause);
        }

        /** Неполнота входной таблицы сохраняется при чтении её строк и копировании. */
        private UnknownMembers openColumnParameter(StaticFeatureAccess access)
        {
            var entries = featureEntries(access);
            if (entries.stream().noneMatch(entry -> entry.getFeature() instanceof FormalParam))
                return null;
            List<TypeItem> types = withoutUndefined(typesOf(access));
            boolean open = types.stream().anyMatch(BslLiteralValues::isColumnTable)
                && !types.stream().map(this::resolve).allMatch(this::hasCompleteColumnProjection)
                && !Boolean.TRUE.equals(BslQueryResultTypes.queryColumnsComplete(access))
                && !rootedInValueTableConstructor(access);
            if (!open)
                return null;
            List<String> names = columns(types);
            Method method = methodOf(access);
            boolean complete = types.stream().allMatch(BslLiteralValues::isColumnTable)
                && entries.stream().allMatch(entry -> entry.getFeature() instanceof FormalParam parameter
                    && hasCompleteParameterColumns(parameter, method, types, names, access));
            if (complete)
                return null;
            for (var entry : entries)
                if (entry.getFeature() instanceof FormalParam parameter)
                    for (String tableType : types.stream().filter(BslLiteralValues::isColumnTable)
                        .map(McoreUtil::getTypeName).distinct().toList())
                    {
                        var declaration = documentedParameterTable(parameter, method, module, tableType);
                        var source = declaration == null ? null : declaration.openSource();
                        if (source != null)
                            return new UnknownMembers(source);
                    }
            return UnknownMembers.WITHOUT_SOURCE;
        }

        private boolean hasCompleteParameterColumns(FormalParam parameter, Method method, List<TypeItem> tables,
            List<String> names, StaticFeatureAccess access)
        {
            Set<String> documented = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            boolean undocumented = false;
            for (String tableType : tables.stream().map(McoreUtil::getTypeName).distinct().toList())
            {
                var declaration = documentedParameterTable(parameter, method, module, tableType);
                if (declaration == null)
                {
                    undocumented = true;
                    continue;
                }
                List<String> fields = closedDocumentedColumnNames(declaration.definition());
                if (fields.isEmpty())
                    return false;
                documented.addAll(fields);
            }
            if (undocumented)
                return documented.isEmpty() && hasCompleteIncomingColumns(parameter, names);
            if (documented.size() == names.size() && documented.containsAll(names))
                return true;
            var description = documentedColumns(tables, access);
            return currentColumnDocumentation(tables, access, names, description) != null
                && documented.size() == description.documentedNames().size()
                && documented.containsAll(description.documentedNames());
        }

        /** Таблица или строка без конкретных колонок и не собранная конструктором в коде. */
        private boolean openDeclaredTable(Expression expression)
        {
            if (expression == null || expression instanceof OperatorStyleCreator
                || rootedInValueTableConstructor(expression))
                return false;
            // Полная выгрузка запроса: колонки в типе вызова могут отсутствовать, план их уже знает.
            if (Boolean.TRUE.equals(BslQueryResultTypes.queryColumnsComplete(expression)))
                return false;
            List<TypeItem> types = typesOf(expression);
            if (!isTableType(types))
                return false;
            return columns(types).isEmpty();
        }

        /** Список колонок берётся из того же источника, из которого строится результат выгрузки. */
        private boolean unloadColumnsArgument(Call call)
        {
            var source = BslInvocationTypeRules.unloadSourceColumns(call.sourceTypes, call.target);
            if (source == null)
                return false;
            addUnloadColumns(source.columns());
            full = source.complete();
            incompleteColumns |= !full;
            return true;
        }

        private void addUnloadColumns(List<Property> columns)
        {
            for (Property column : columns)
            {
                add(dualName(column));
                rememberProperty(column);
            }
        }

        /** Метод модуля, вызываемый в {@code invocation}; иначе {@code null}. Разбор вызовов общий с {@link #describe}. */
        private Method calleeOf(Invocation invocation)
        {
            CallTarget target = resolvedCallTarget(invocation);
            return target != NO_CALL_TARGET && target.feature() instanceof Method method ? method : null;
        }

        private CallTarget resolvedCallTarget(Invocation invocation)
        {
            Map<EObject, CallTarget> known = pass.callTargets.computeIfAbsent(resource, key -> new IdentityHashMap<>());
            CallTarget target = known.get(invocation);
            if (target == null)
            {
                target = callTarget(invocation, -1, false);
                known.put(invocation, target);
            }
            return target;
        }

        /** В области вызова есть {@code Структура.Вставить(…)} той же структуры, где ключ — не строковый литерал. */
        boolean hasStructureInsertWithUnknownKey(Call call)
        {
            if (call.source == null || !hasType(call.sourceTypes, "Structure", "FixedStructure")) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            return hasUnknownMemberAdd(scopeOf(call.target), text(call.source), false, 0, 0);
        }

        private void addCallColumns(List<TypeItem> types, Expression receiver, boolean unknownAdd)
        {
            ColumnComposition composition = columnComposition(types, receiver);
            addAll(composition.names());
            Map<String, List<TypeItem>> planned = types.isEmpty() || hasColumnProjection(types) ? null
                : BslQueryResultTypes.columnNamesOf(receiver);
            if (planned != null)
                planned.forEach(this::add);
            boolean closed = !types.isEmpty() && composition.complete() && !unknownAdd;
            replaceStock = treeSort || closed;
            // Добавления с неизвестным именем и неполные проекции не дают полного списка для проверки.
            if (!closed)
            {
                incompleteColumns = true;
                full = false;
            }
        }

        /** Ветка «системный метод или конструктор» {@code ЗаполнитьТаблицуВозможныхЗначенийЛитерала}. */
        void platformCall(Call call)
        {
            String parameter = call.parameter;
            String method = call.method;
            if (call.structureInsert)
            {
                // Допустимые ключи задаёт место передачи, например Таблица.НайтиСтроки(Контекст).
                // Текущие свойства Контекст включают сами вставки и не ограничивают допустимые имена.
                stockContext = null;
                full = false;
                if (call.index == 0 && isSimpleName(call.source))
                    textValuesOfExpression(methodOf(call.target), text(call.source), STRUCTURE, false, endOf(call.target));
                return;
            }
            Expression query = validation && call.index == 0 && call.target instanceof Invocation invocation
                ? BslQueryResultTypes.queryParameterReceiver(invocation) : null;
            if (query != null && hasType(query == call.source ? call.sourceTypes : typesOf(query), "Query")) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                full = false;
                stockContext = null;
                return;
            }
            // Методы поиска принимают данные элемента, а список из метаданных описывает его поля.
            if (freeLookupArgument(method, parameter, call.index))
            {
                full = false;
                stockContext = null;
                return;
            }
            full = true;
            String parameterLower = lower(parameter);
            sortDirection |= in(method, "Сортировать", "Sort"); //$NON-NLS-1$ //$NON-NLS-2$
            String context = call.context;
            boolean allowed = true;
            String structureVariable = ""; //$NON-NLS-1$
            String leftOfAssignment = ""; //$NON-NLS-1$
            Module handlerModule = null;
            List<TypeItem> objectTypes = call.sourceTypes;
            treeSort = call.index == 0 && in(method, "Сортировать", "Sort") //$NON-NLS-1$ //$NON-NLS-2$
                && (in(context, "ValueTreeRowCollection", "КоллекцияСтрокДереваЗначений") //$NON-NLS-1$ //$NON-NLS-2$
                    || hasType(objectTypes, "ValueTreeRowCollection")); //$NON-NLS-1$
            if (call.index == 0 && in(method, "Найти", "Find") //$NON-NLS-1$ //$NON-NLS-2$
                && hasType(objectTypes, "FormAllItems", "FormCommands")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                // Контекст коллекции содержит те же имена, что доступны после Элементы./Команды.,
                // включая служебные элементы, которых нет в Form.getItems().
                platformRestrictionAnalyzer();
                dynamicFormCollection = true;
                full = false;
                addAll(properties(objectTypes));
                return;
            }
            if (call.index == 0 && in(method, "УстановитьЗначение", "SetValue") //$NON-NLS-1$ //$NON-NLS-2$
                && hasType(objectTypes, "DataLockItem")) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                dataLockFields(objectTypes);
                return;
            }
            if (call.index == 0 && call.constructor
                && (in(method, "Структура", "ФиксированнаяСтруктура", "ПолеКомпоновкиДанных") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    || "Действие".equalsIgnoreCase(method) && "ИмяПроцедуры".equalsIgnoreCase(parameter))) //$NON-NLS-1$ //$NON-NLS-2$
            {
                EObject creator = call.target;
                if (creator.eContainer() instanceof SimpleStatement statement && statement.getRight() == creator
                    && statement.getLeft() != null)
                {
                    leftOfAssignment = text(statement.getLeft());
                    if (in(method, "Структура", "ФиксированнаяСтруктура")) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        structureVariable = endsWithIgnoreCase(leftOfAssignment, ".ОтборСтрок") ? "" : leftOfAssignment; //$NON-NLS-1$ //$NON-NLS-2$
                    }
                    else if (statement.getLeft() instanceof DynamicFeatureAccess left)
                    {
                        if ("ИмяПроцедуры".equalsIgnoreCase(parameter)) //$NON-NLS-1$
                            handlerModule = module;
                        else
                            objectTypes = typesOf(left.getSource());
                    }
                }
                else if (enclosingCall(creator) != null)
                {
                    EObject enclosing = enclosingCall(creator);
                    List<Expression> enclosingArgs = argumentsOf(enclosing);
                    int enclosingIndex = enclosingArgs.indexOf(creator);
                    if ("ИмяПроцедуры".equalsIgnoreCase(parameter)) //$NON-NLS-1$
                        handlerModule = module;
                    else
                    {
                        var resolved = literalCallTarget(enclosing, enclosingIndex, "Ключи".equalsIgnoreCase(parameter));
                        Call outer = resolved == UNRESTRICTED_LITERAL_PARAMETER ? null
                            : describe(enclosing, enclosingArgs, enclosingIndex, true, resolved);
                        if (outer != null && outer.moduleMethod != null && "Ключи".equalsIgnoreCase(parameter)) //$NON-NLS-1$
                        {
                            textValuesOfParameter(enclosing, outer.moduleMethod, enclosingIndex, enclosingArgs, method);
                        }
                        else if (outer != null && in(method, "Структура", "ФиксированнаяСтруктура")) //$NON-NLS-1$ //$NON-NLS-2$
                        {
                            List<TypeItem> elements = outer.sourceTypes.isEmpty() ? List.of()
                                : elementTypes(returnTypes(enclosing));
                            if (!elements.isEmpty() && !hasType(elements, "ValueListItem")) //$NON-NLS-1$
                            {
                                objectTypes = elements;
                                if (isTableType(outer.sourceTypes))
                                    incompleteColumns |= hasColumnAddWithUnknownName(outer);
                            }
                        }
                    }
                }
            }
            else if (STRUCTURE.equalsIgnoreCase(context) && "Вставить".equalsIgnoreCase(method) //$NON-NLS-1$
                && "Ключ".equalsIgnoreCase(parameter) && isSimpleName(call.source)) //$NON-NLS-1$
                structureVariable = text(call.source);
            else if ("Массив".equalsIgnoreCase(context) && "Добавить".equalsIgnoreCase(method) //$NON-NLS-1$ //$NON-NLS-2$
                && isSimpleName(call.source))
                structureVariable = text(call.source);
            if ("ПолеКомпоновкиДанных".equalsIgnoreCase(context) && moduleForm() != null //$NON-NLS-1$
                && hasFormType(objectTypes))
            {
                platformRestrictionAnalyzer();
                if (endsWithIgnoreCase(leftOfAssignment, ".Поле")) //$NON-NLS-1$
                {
                    addFormItems(moduleForm());
                    allowed = false;
                }
                else
                    addFormAttributes(moduleForm());
            }
            else if ("РеквизитФормы".equalsIgnoreCase(context) && "Путь".equalsIgnoreCase(parameter) //$NON-NLS-1$ //$NON-NLS-2$
                && moduleForm() != null)
            {
                platformRestrictionAnalyzer();
                addFormAttributes(moduleForm());
            }
            else if ("ФормаКлиентскогоПриложения".equalsIgnoreCase(context) && "ПолучитьРеквизиты".equalsIgnoreCase(method) //$NON-NLS-1$ //$NON-NLS-2$
                && "Путь".equalsIgnoreCase(parameter) && moduleForm() != null) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                addFormAttributes(moduleForm());
            }
            if (values.isEmpty())
            {
                String structureType = in(context, STRUCTURE, "ФиксированнаяСтруктура", "Массив") ? context //$NON-NLS-1$ //$NON-NLS-2$
                    : call.constructor && in(method, STRUCTURE, "ФиксированнаяСтруктура") ? method : ""; //$NON-NLS-1$ //$NON-NLS-2$
                if (!structureVariable.isEmpty())
                    textValuesOfExpression(methodOf(call.target), structureVariable, structureType, false, endOf(call.target));
                else if (!structureType.isEmpty() && call.constructor && call.index == 0)
                    structureKeys(scopeOf(call.target), null, (Expression)call.target, "", structureType, //$NON-NLS-1$
                        Integer.MAX_VALUE);
                if (!values.isEmpty())
                    allowed = false;
            }
            if (!allowed || STRUCTURE.equalsIgnoreCase(context) && "Ключ".equalsIgnoreCase(parameter) //$NON-NLS-1$
                && isTableType(objectTypes))
            {
                full = full && !values.isEmpty();
                return;
            }
            // Ограничения мРежимПроверкиМодуля в ЗаполнитьТаблицуВозможныхЗначенийЛитерала ИР.
            // Список из места передачи структуры (выше) остаётся допустимым ограничением для Вставить.
            if (validation && (isStructurePropertyProbe(method, objectTypes)
                || hasType(objectTypes, "Structure", "FixedStructure") && in(method, "Вставить", "Insert") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                || context.contains("КоллекцияКолонок") && in(method, "Найти", "Find"))) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            {
                full = false;
                return;
            }
            if (in(parameter, "Колонки", "Columns") //$NON-NLS-1$ //$NON-NLS-2$
                && (call.index == 1 && in(method, "Выгрузить", "Unload") //$NON-NLS-1$ //$NON-NLS-2$
                    || call.index == 0 && in(method, "ВыгрузитьКолонки", "UnloadColumns")) //$NON-NLS-1$ //$NON-NLS-2$
                && (capabilityWork != null ? isTableType(objectTypes) : unloadColumnsArgument(call)))
            {
                platformRestrictionAnalyzer();
                return;
            }
            // Таблица.Индексы.Добавить("Колонки"): колонки берём у самой таблицы.
            if (call.index == 0 && in(method, "Добавить", "Add") //$NON-NLS-1$ //$NON-NLS-2$
                && call.source instanceof DynamicFeatureAccess indexes
                && in(indexes.getName(), "Индексы", "Indexes") //$NON-NLS-1$ //$NON-NLS-2$
                && isTableType(typesOf(indexes.getSource())))
                objectTypes = typesOf(indexes.getSource());
            Expression columnReceiver = call.source;
            List<TypeItem> columnTypes = objectTypes;
            if (treeSort)
            {
                // Строки дерева имеют состав колонок своего владельца. Тип коллекции Строки может ссылаться
                // на платформенный тип элементов, общий для нескольких экземпляров.
                columnReceiver = ownerOfTreeRows(assignedExpression(call.source));
                columnTypes = typesOf(columnReceiver).stream().filter(item -> item != null
                    && in(McoreUtil.getTypeName(item), "ValueTree", "ValueTreeRow")).toList(); //$NON-NLS-1$ //$NON-NLS-2$
                // Штатные предложения для коллекции не доказывают, что у владельца есть эти колонки.
                stockContext = null;
            }
            else if (!isTableType(columnTypes))
            {
                Expression owner = columnListOwner(call.source);
                List<TypeItem> ownerTypes = owner == call.source ? objectTypes : typesOf(owner);
                if (isTableType(ownerTypes))
                {
                    columnReceiver = owner;
                    columnTypes = ownerTypes;
                }
            }
            // Любой метод таблицы, дерева, их строк и коллекции колонок: параметр назван как имя колонки.
            if (treeSort || containsAny(parameterLower, "ключ", "индекс", "колонк", "сортировк", "группировк") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
                && isTableType(columnTypes))
            {
                platformRestrictionAnalyzer();
                addCallColumns(columnTypes, columnReceiver, hasColumnAddWithUnknownName(call));
            }
            else if (containsAny(parameterLower, "ключ", "индекс", "колонк", "сортировк") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                && (hasType(objectTypes, "Structure", "FixedStructure") && !context.contains("Соответствие") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    || hasTabularSection(objectTypes) && (context.contains("ТабличнаяЧасть") || STRUCTURE.equalsIgnoreCase(context)))) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                List<String> keys = hasTabularSection(objectTypes) ? elementProperties(objectTypes)
                    : structureKeyNames(objectTypes);
                addAll(keys);
                if (hasType(objectTypes, "Structure", "FixedStructure")) //$NON-NLS-1$ //$NON-NLS-2$
                    addGuardedStructureKeys(call);
                // Ключ с неизвестным именем (Вставить(Ключ, …)) EDT в тип не заносит — набор неполный.
                if (hasStructureInsertWithUnknownKey(call))
                    full = false;
            }
            else if ("URIПространстваИмен".equalsIgnoreCase(parameter)) //$NON-NLS-1$
            {
                full = in(context, "ТипДанныхXML", "ФабрикаXDTO", "СериализаторXDTO"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                if (full)
                    platformRestrictionAnalyzer();
                if (capabilityWork == null && configuration() != null)
                    for (var xdto : configuration().getXDTOPackages())
                        add(xdto.getNamespace());
            }
            else if (call.constructor && "УникальныйИдентификатор".equalsIgnoreCase(method)) //$NON-NLS-1$
            {
                full = false;
                if (capabilityWork == null)
                    add("00000000-0000-0000-0000-000000000000"); //$NON-NLS-1$
            }
            else if ("НаименованиеТаблицы".equalsIgnoreCase(parameter) //$NON-NLS-1$
                && (hasType(objectTypes, "QueryTempTable", "QueryTempTables", "TempTablesManager") //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    || context.contains("ВременнаяТаблицаЗапроса") || context.contains("ВременныеТаблицыЗапроса"))) //$NON-NLS-1$ //$NON-NLS-2$
            {
                // Таблицы того же менеджера (ИР: пакеты МенеджерВременныхТаблиц, issue 889), иначе — все ПОМЕСТИТЬ модуля
                platformRestrictionAnalyzer();
                List<String> names = tempTableLiteralNames(call);
                addAll(names != null ? names : tempTableNames());
            }
            else if ("НаименованиеКолонки".equalsIgnoreCase(parameter) //$NON-NLS-1$
                && hasType(objectTypes, "QueryTempTableColumns")) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                List<String> names = tempTableLiteralNames(call);
                full = names != null;
                if (names != null)
                    addAll(names);
            }
            else if ("ИмяРеквизита".equalsIgnoreCase(parameter) && "НайтиПоРеквизиту".equalsIgnoreCase(method)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                MdObject md = mdOfTypes(objectTypes);
                platformRestrictionAnalyzer();
                if (md != null)
                    addAll(mdChildren(md, "attributes")); //$NON-NLS-1$
            }
            else if (hasType(objectTypes, "FormDataCollection")) //$NON-NLS-1$
            {
                formAttributesSource();
                addAll(elementProperties(objectTypes));
            }
            else if ("ИмяРеквизита".equalsIgnoreCase(parameter) //$NON-NLS-1$
                && in(method, "ЗначениеВРеквизитФормы", "РеквизитФормыВЗначение")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                // Путь через точку («Объект.Реквизит», колонки таблицы) — как у РеквизитФормы.Путь.
                addFormAttributes(moduleForm());
            }
            else if (call.index == 0 && call.args.size() == 1
                && in(method, "ПолучитьОбласть", "GetArea") && in(context, "SpreadsheetDocument", "ТабличныйДокумент")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            {
                stockContext = null;
                full = false;
                if (call.source instanceof Invocation origin && isTemplateCall(origin))
                {
                    String name = literalText(call.args.get(0));
                    // Адреса ячеек и пересечения областей принимаются отдельно от простых имён.
                    boolean simpleName = IDENTIFIER.matcher(name).matches() && !SPREADSHEET_COORDINATE.matcher(name).matches();
                    boolean namedArea = call.args.get(0) instanceof StringLiteral && (simpleName || name.isEmpty());
                    List<String> names = namedArea ? BslTemplateTypes.templateAreaNames(objectTypes) : null;
                    if (names != null)
                    {
                        addAll(names);
                        completeTemplateAreas = true;
                        full = true;
                    }
                }
                if (!full && !validation && "ИмяОбласти".equalsIgnoreCase(parameter) //$NON-NLS-1$
                    && hasType(objectTypes, "SpreadsheetDocument")) //$NON-NLS-1$
                    addTemplateAreas(call.source, true);
            }
            else if ("ИмяОбласти".equalsIgnoreCase(parameter) && hasType(objectTypes, "SpreadsheetDocument")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                if (capabilityWork == null)
                    addTemplateAreas(call.source, in(method, "ПолучитьОбласть", "GetArea")); //$NON-NLS-1$ //$NON-NLS-2$
                full = false;
            }
            else if ("ПолучитьФорму".equalsIgnoreCase(method) && "ИмяФормы".equalsIgnoreCase(parameter)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                // Имена форм даёт EDT.
            }

            else if (mdOfTypes(objectTypes) != null)
            {
                MdObject md = mdOfTypes(objectTypes);
                if ("Макет".equalsIgnoreCase(parameter)) //$NON-NLS-1$
                {
                    platformRestrictionAnalyzer();
                    addAll(mdChildren(md, "templates")); //$NON-NLS-1$
                }
                else if ("Форма".equalsIgnoreCase(parameter)) //$NON-NLS-1$
                {
                    platformRestrictionAnalyzer();
                    addAll(mdChildren(md, "forms")); //$NON-NLS-1$
                }
                else if (!parameter.isEmpty() && !hasType(objectTypes, "ConstantManager") //$NON-NLS-1$
                    && !isObjectType(objectTypes))
                {
                    platformRestrictionAnalyzer();
                    addAll(mdFields(md));
                }
            }
            else if ("ИмяПользователяИБ".equalsIgnoreCase(parameter)) //$NON-NLS-1$
            {
                // Пользователей информационной базы в модели проекта нет.
            }
            else if ("Роль".equalsIgnoreCase(parameter)) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                if (configuration() != null)
                    addAll(names(configuration().getRoles()));
            }
            else if ("ОбщийМакет".equalsIgnoreCase(parameter)) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                if (configuration() != null)
                    addAll(names(configuration().getCommonTemplates()));
            }
            else if ("ПолучитьОбщуюФорму".equalsIgnoreCase(method) && "Форма".equalsIgnoreCase(parameter)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                platformRestrictionAnalyzer();
                if (configuration() != null)
                    addAll(names(configuration().getCommonForms()));
            }
            else if ("НайтиПредопределенное".equalsIgnoreCase(method) //$NON-NLS-1$
                && "МенеджерРегламентныхЗаданий".equalsIgnoreCase(context) && "Метаданные".equalsIgnoreCase(parameter)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                platformRestrictionAnalyzer();
                if (configuration() != null)
                    addAll(names(configuration().getScheduledJobs()));
            }
            else if (FILL_PROPERTY_VALUES.equalsIgnoreCase(method)
                && in(parameter, "СписокСвойств", "ИсключаяСвойства") && !call.args.isEmpty()) //$NON-NLS-1$ //$NON-NLS-2$
            {
                platformRestrictionAnalyzer();
                fillPropertyValuesNames(call.args);
            }
            else if ("ОформлениеКомпоновкиДанных".equalsIgnoreCase(context) //$NON-NLS-1$
                && "УстановитьЗначениеПараметра".equalsIgnoreCase(method) && "Параметр".equalsIgnoreCase(parameter)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                platformRestrictionAnalyzer();
                addAll(APPEARANCE_PARAMETERS);
            }
            else if (in(method, "ПолучитьФункциональнуюОпцию", "ПолучитьФункциональнуюОпциюИнтерфейса", //$NON-NLS-1$ //$NON-NLS-2$
                "ПолучитьФункциональнуюОпциюФормы") && "Имя".equalsIgnoreCase(parameter)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                platformRestrictionAnalyzer();
                if (configuration() != null)
                    addAll(names(configuration().getFunctionalOptions()));
            }
            else if (HANDLER_PARAMETERS.contains(parameterLower))
            {
                platformRestrictionAnalyzer();
                handlerNames(call, handlerModule);
            }
            else if ("ИмяСобытия".equalsIgnoreCase(parameter) && !GLOBAL_CONTEXT.equals(context)) //$NON-NLS-1$
            {
                platformRestrictionAnalyzer();
                for (Event event : eventsOf(objectTypes))
                {
                    addDescribedValue(dualName(event), event);
                    String alias = event.getName();
                    if (alias != null && !alias.isBlank())
                        valueDescriptions.putIfAbsent(lower(alias.trim()), event);
                }
            }
            else if ("Найти".equalsIgnoreCase(method) && hasType(objectTypes, "MetadataObjectCollection")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                platformRestrictionAnalyzer();
                addAll(metadataCollection(text(call.source)));
            }
            else
                full = false;
        }

        private void platformRestrictionAnalyzer()
        {
            if (capabilityWork != null)
                noteLiteralRestriction();
        }

        private static boolean freeLookupArgument(String method, String parameter, int index)
        {
            return index == 0
                && (in(method, "НайтиПоКоду", "FindByCode") && in(parameter, "Код", "Code")
                    || in(method, "НайтиПоНаименованию", "FindByDescription") && in(parameter, "Наименование", "Description"))
                || index == 1 && in(method, "НайтиПоРеквизиту", "FindByAttribute")
                    && in(parameter, "ЗначениеРеквизита", "AttributeValue", "Значение", "Value");
        }

        /** Имена методов для параметра-обработчика ({@code ИмяПроцедуры}, {@code ИмяМетода}, …). */
        void handlerNames(Call call, Module handlerModule)
        {
            boolean exportOnly = "ОписаниеОповещения".equalsIgnoreCase(call.context); //$NON-NLS-1$
            boolean idle = endsWithIgnoreCase(call.method, "Ожидания"); //$NON-NLS-1$
            // УстановитьДействие элемента формы доступно на сервере, а обработчик события
            // (кроме *НаСервере) — клиентская процедура модуля формы (#1217).
            boolean formAction = in(call.method, "УстановитьДействие", "SetAction") //$NON-NLS-1$ //$NON-NLS-2$
                && in(call.parameter, "Действие", "Action"); //$NON-NLS-1$ //$NON-NLS-2$
            boolean clientAction = formAction && !serverFormAction(call);
            List<Module> targets = new ArrayList<>();
            if (handlerModule != null)
                targets.add(handlerModule);
            else if (GLOBAL_CONTEXT.equals(call.context))
            {
                if (configuration() != null)
                    for (CommonModule common : configuration().getCommonModules())
                        if (common.isGlobal() && common.getModule() != null)
                            targets.add(common.getModule());
                exportOnly = true;
            }
            else if ("ОписаниеОповещения".equalsIgnoreCase(call.context)) //$NON-NLS-1$
                targets.add(call.args.size() > 1 ? moduleOf(call.args.get(1)) : module);
            else if (endsWithIgnoreCase(call.context, "Формы")) //$NON-NLS-1$
                targets.add(moduleForm() != null ? module : null);
            else
                targets.add(moduleOf(call.source));
            boolean found = false;
            Environmental environmental = EcoreUtil2.getContainerOfType(call.target, Environmental.class);
            Environments required = environmental != null ? environmental.environments() : Environments.EMPTY;
            IBslPreferences preferences = resource.getResourceServiceProvider() != null
                ? resource.getResourceServiceProvider().get(IBslPreferences.class) : null;
            if (preferences != null)
                required = required.intersect(preferences.getLoadEnvs(call.target));
            Map<String, Environments> available = new HashMap<>();
            for (Module target : targets)
            {
                if (target == null)
                    continue;
                found = true;
                for (Method method : target.allMethods())
                {
                    if (method.getName() == null || exportOnly && !method.isExport())
                        continue;
                    if (idle && (!method.getFormalParams().isEmpty() || isServerOnly(method)))
                        continue;
                    if (clientAction && !clientHandler(method))
                        continue;
                    Environments environments = method.environments();
                    available.merge(lower(method.getName()), environments, Environments::add);
                    addMethod(method);
                }
            }
            // Одно имя может иметь несколько объявлений в разных ветках препроцессора.
            // Их совокупная доступность должна покрывать все контексты места вызова.
            // Для клиентского обработчика действия место вызова — сервер, этот отбор не применяется.
            if (!clientAction)
                for (var entry : available.entrySet())
                    if (!entry.getValue().containsAll(required))
                    {
                        values.remove(entry.getKey());
                        valueDescriptions.remove(entry.getKey());
                    }
            completeHandlerNames = found && (clientAction || !required.isEmpty());
            if (!found)
                full = false;
        }

        /**
         * Событие первого аргумента {@code УстановитьДействие} — серверное
         * ({@code OnCreateAtServer} и прочие имена на {@code AtServer}).
         * Имя не разобрано — событие элемента формы, обработчик клиентский.
         */
        boolean serverFormAction(Call call)
        {
            String name = call.args.isEmpty() ? "" : literalText(call.args.get(0)); //$NON-NLS-1$
            if (name.isEmpty())
                return false;
            boolean found = false;
            for (Event event : eventsOf(call.sourceTypes))
            {
                if (event.getName() == null)
                    continue;
                if (!name.equalsIgnoreCase(event.getName()) && !name.equalsIgnoreCase(event.getNameRu()))
                    continue;
                found = true;
                if (!event.getName().endsWith("AtServer")) //$NON-NLS-1$
                    return false;
            }
            return found;
        }

        /** События базового типа элемента формы и применимых расширений его вида. */
        private List<Event> eventsOf(List<TypeItem> owners)
        {
            List<TypeItem> expanded = FormItemTypes.expand(owners);
            List<Event> events = new ArrayList<>();
            for (TypeItem item : expanded)
            {
                checkCanceled();
                Type type = resolve(item);
                if (type != null)
                    events.addAll(type.allEvents());
            }
            return events;
        }

        /** Процедура, которую платформа может вызвать на клиенте: {@code &НаКлиенте} или клиентский контекст. */
        boolean clientHandler(Method method)
        {
            if (com._1c.g5.v8.dt.bsl.util.BslUtil.hasMethodClientDirective(method))
                return true;
            Environments environments = method.environments();
            return environments != null && (environments.containsAny(Environments.MNG_CLIENTS)
                || environments.contains(Environment.CLIENT));
        }

        // ---- Метод модуля ----

        void moduleMethodCall(Call call, String structureType)
        {
            Method callee = call.moduleMethod;
            String parameter = call.parameter;
            String name = nullToEmpty(callee.getName());
            if (parameter.isEmpty())
            {
                full = false;
                return;
            }
            full = true;
            boolean objectAttributeName = call.index == 1
                && in(name, "ЗначениеРеквизитаОбъекта", "ObjectAttributeValue"); //$NON-NLS-1$ //$NON-NLS-2$
            if (!call.args.isEmpty() && (objectAttributeName
                || parameter.contains("Реквизит") && name.contains("Значен") && name.contains("Реквизит"))) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            {
                // БСП ЗначениеРеквизитаОбъекта: поля таблицы ссылки, в том числе через точку.
                noteModuleParameterRestriction(call);
                List<TypeItem> types = typesOf(call.args.get(0));
                if (hasType(types, "Array")) //$NON-NLS-1$
                    types = elementTypes(types);
                pathAware = true;
                addAll(propertiesAtPath(types, parent));
                if (objectAttributeName && parent.isEmpty())
                {
                    // Виртуальное имя само по себе не подтверждает полноту списка реквизитов.
                    full &= !values.isEmpty();
                    Type presentationType = validation ? null
                        : resolve(BslStructureInsertCommentTypes.platformType(call.target, "String")); //$NON-NLS-1$
                    add("Представление", presentationType == null ? List.of() : List.of(presentationType)); //$NON-NLS-1$
                }
            }
            else if (structureType.isEmpty() && "Поле".equalsIgnoreCase(parameter) //$NON-NLS-1$
                && "СообщитьПользователю".equalsIgnoreCase(name)) //$NON-NLS-1$
            {
                noteModuleParameterRestriction(call);
                Form form = null;
                Expression key = call.args.size() > 1 ? call.args.get(1) : null;
                if (isEmptyArgument(key))
                    form = moduleForm();
                else if (mdOfTypes(typesOf(key)) != null)
                    form = defaultForm(mdOfTypes(typesOf(key)), "defaultObjectForm"); //$NON-NLS-1$
                if (form != null)
                    addFormAttributes(form);
            }
            else if (structureType.isEmpty() && "ПутьКСвойству".equalsIgnoreCase(parameter) //$NON-NLS-1$
                && in(name, "ВыгрузитьСвойствоЛкс", "ОтобратьКоллекциюЛкс") && !call.args.isEmpty()) //$NON-NLS-1$ //$NON-NLS-2$
            {
                noteModuleParameterRestriction(call);
                addAll(properties(elementTypes(typesOf(call.args.get(0)))));
            }
            else if (structureType.isEmpty() && ("ПолноеИмяМД".equalsIgnoreCase(parameter) //$NON-NLS-1$
                || "ОтобратьКоллекциюЛкс".equalsIgnoreCase(name) && "Условие".equalsIgnoreCase(parameter))) //$NON-NLS-1$ //$NON-NLS-2$
            {
                // В ИР здесь TODO.
                noteModuleParameterRestriction(call);
            }
            else
            {
                full = false;
                textValuesOfParameter(call.target, callee, call.index, call.args, structureType);
            }
        }

        private void noteModuleParameterRestriction(Call call)
        {
            noteLiteralRestriction();
            if (validation && pass.timings != null && call.index < call.moduleMethod.getFormalParams().size())
            {
                FormalParam parameter = call.moduleMethod.getFormalParams().get(call.index);
                LiteralCapability previous = pass.literalParameterCapabilities.get(parameter);
                if (previous == null || previous.flag() != ExportLiteralFlags.ON)
                {
                    Map<URI, String> versions = new HashMap<>();
                    boolean complete = captureLiteralModuleVersion(call.moduleMethod, versions);
                    pass.literalParameterCapabilities.put(parameter, new LiteralCapability(ExportLiteralFlags.ON,
                        complete ? Map.copyOf(versions) : Map.of()));
                }
            }
        }

        // ---- Литерал вне вызова ----

        void outside(StringLiteral literal)
        {
            EObject container = literal.eContainer();
            Expression left = literalReceiver(literal, container);
            if (left == null)
                return;
            String leftText = text(left);
            String last = lastFragment(leftText);
            if ((startsWithIgnoreCase(last, "ПутьКДанным") || startsWithIgnoreCase(last, "Поле")) //$NON-NLS-1$ //$NON-NLS-2$
                && left instanceof DynamicFeatureAccess access)
            {
                List<TypeItem> owners = typesOf(access.getSource());
                if (startsWithIgnoreCase(last, "ПутьКДанным") //$NON-NLS-1$
                    && hasType(owners, "FormGroup", "FormField", "FormTable") && moduleForm() != null) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                {
                    addFormAttributes(moduleForm());
                    full = true;
                }
                else if (startsWithIgnoreCase(last, "Поле") && hasType(owners, "UserMessage")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    Form form = moduleForm();
                    if (form == null && mdOfModule() != null)
                        form = defaultForm(mdOfModule(), "defaultObjectForm"); //$NON-NLS-1$
                    if (form != null)
                        addFormAttributes(form);
                    full = true;
                }
            }
            if (startsWithIgnoreCase(last, "Действие") && left instanceof DynamicFeatureAccess actionAccess //$NON-NLS-1$
                && hasType(typesOf(actionAccess.getSource()), "FormCommand") && moduleForm() != null) //$NON-NLS-1$
            {
                // #950: Команда.Действие = "Процедура" — клиентские методы модуля формы.
                for (Method method : module.allMethods())
                    if (method.getName() != null && method.getFormalParams().size() == 1 && !isServerOnly(method))
                        addMethod(method);
                full = true;
            }
            if (!full && parent.isEmpty())
            {
                Method method = methodOf(literal);
                if (isSimpleName(left))
                    literalValuesOfVariable(method, container, leftText);
                else
                    textValuesOfExpression(method, leftText, "", true, offsetOf(literal)); //$NON-NLS-1$
            }
        }

        private enum LiteralReach
        {
            NONE, POSSIBLE, CERTAIN
        }

        private record LiteralBlock(EObject owner, EStructuralFeature feature)
        {
            IfStatement conditional()
            {
                if (owner instanceof IfStatement statement && feature == BslPackage.Literals.IF_STATEMENT__ELSE_STATEMENTS)
                    return statement;
                if (owner instanceof Conditional && owner.eContainer() instanceof IfStatement statement)
                    return statement;
                return null;
            }
        }

        private record LiteralSource(String name, EObject node, List<LiteralBlock> blocks, boolean conditional) {}

        private record LiteralCopy(SimpleStatement statement, String from, String to) {}

        private record LiteralAssignments(Map<String, List<SimpleStatement>> writes, List<LiteralCopy> copies,
            List<EObject> jumps) {}

        private List<LiteralBlock> literalBlocks(EObject node, EObject scope)
        {
            return pass.literalBlocksByScope.computeIfAbsent(scope, key -> new IdentityHashMap<>())
                .computeIfAbsent(node, key -> collectLiteralBlocks(key, scope));
        }

        private static List<LiteralBlock> collectLiteralBlocks(EObject node, EObject scope)
        {
            List<LiteralBlock> blocks = new ArrayList<>();
            for (EObject child = node; child != null && child != scope; child = child.eContainer())
            {
                EStructuralFeature feature = child.eContainingFeature();
                if (child instanceof Statement && feature != null && feature.isMany())
                    blocks.add(new LiteralBlock(child.eContainer(), feature));
            }
            Collections.reverse(blocks);
            return blocks;
        }

        private static boolean conflictingLiteralBlocks(List<LiteralBlock> first, List<LiteralBlock> second)
        {
            for (LiteralBlock block : first)
            {
                IfStatement conditional = block.conditional();
                if (conditional != null && second.stream().anyMatch(other -> other.conditional() == conditional
                    && !block.equals(other)))
                    return true;
            }
            return false;
        }

        private LiteralReach literalReach(EObject scope, LiteralSource source, EObject use,
            List<SimpleStatement> writes, List<EObject> jumps)
        {
            return pass.timings == null ? computeLiteralReach(scope, source, use, writes, jumps)
                : pass.timings.measure(ValidationPhase.COMPLETENESS,
                    () -> computeLiteralReach(scope, source, use, writes, jumps));
        }

        private LiteralReach computeLiteralReach(EObject scope, LiteralSource source, EObject use,
            List<SimpleStatement> writes, List<EObject> jumps)
        {
            int after = endOf(source.node());
            int before = offsetOf(use);
            if (after < 0 || before < after || methodOf(source.node()) != methodOf(use))
                return LiteralReach.NONE;
            List<LiteralBlock> useBlocks = literalBlocks(use, scope);
            if (conflictingLiteralBlocks(source.blocks(), useBlocks))
                return LiteralReach.NONE;
            Conditional equality = source.node() instanceof BinaryExpression comparison
                && comparison.getOperation() == BinaryOperation.EQ && comparison.eContainer() instanceof Conditional arm
                && arm.getPredicate() == comparison && arm.eContainer() instanceof IfStatement ? arm : null;
            if (equality != null && useBlocks.stream().anyMatch(block -> block.conditional() == equality.eContainer()
                && block.owner() != equality))
                return LiteralReach.NONE;
            boolean equalityHolds = equality != null && useBlocks.stream().anyMatch(block -> block.owner() == equality);
            // Присваивание перед вложенным блоком уже выполнилось, если управление дошло до чтения.
            // При входе в цикл также проверяем, что значение сохраняется между итерациями.
            boolean entersRead = (source.node() instanceof SimpleStatement || equalityHolds)
                && literalBlockPrefix(source.blocks(), useBlocks)
                && useBlocks.stream().skip(source.blocks().size()).allMatch(block -> block.conditional() != null
                    || block.owner() instanceof LoopStatement loop && preservesLiteralValue(loop, source.name(), writes));
            // После выхода из ветви «Если» путь с этим значением продолжается в родительском списке.
            boolean leavesIf = equality == null && literalBlockPrefix(useBlocks, source.blocks())
                && source.blocks().stream().skip(useBlocks.size()).allMatch(block -> block.conditional() != null);
            boolean conditional = source.conditional() || !(entersRead || leavesIf);
            for (SimpleStatement write : writes)
            {
                checkCanceled();
                if (write == source.node() || offsetOf(write) < after || endOf(write) > before)
                    continue;
                List<LiteralBlock> blocks = literalBlocks(write, scope);
                if (conflictingLiteralBlocks(blocks, source.blocks()) || conflictingLiteralBlocks(blocks, useBlocks))
                    continue;
                if (literalBlockPrefix(blocks, useBlocks) || literalBlockPrefix(blocks, source.blocks()))
                    return LiteralReach.NONE;
                conditional = true;
            }
            if (!conditional)
                for (EObject jump : jumps)
                {
                    if (offsetOf(jump) < after || endOf(jump) > before)
                        continue;
                    List<LiteralBlock> blocks = literalBlocks(jump, scope);
                    // Ветка с возвратом завершается. До чтения после неё доходит только другая ветка.
                    if (jump instanceof ReturnStatement && !literalBlockPrefix(blocks, useBlocks))
                        continue;
                    if (!conflictingLiteralBlocks(blocks, source.blocks()) && !conflictingLiteralBlocks(blocks, useBlocks))
                        return LiteralReach.POSSIBLE;
                }
            return conditional ? LiteralReach.POSSIBLE : LiteralReach.CERTAIN;
        }

        private boolean preservesLiteralValue(LoopStatement loop, String name, List<SimpleStatement> writes)
        {
            // Запись после чтения тоже влияет на следующую итерацию.
            if (writes.stream().anyMatch(write -> EcoreUtil.isAncestor(loop, write)))
                return false;
            for (EObject object : contents(loop, StaticFeatureAccess.class))
            {
                if (!(object instanceof StaticFeatureAccess access) || !name.equalsIgnoreCase(access.getName()))
                    continue;
                EObject owner = access.eContainer();
                if (owner instanceof ForEachStatement each && each.getVariableAccess() == access
                    || owner instanceof ForStatement counted && counted.getVariableAccess() == access
                    || enclosingCall(access) != null)
                    return false;
            }
            return true;
        }

        private static boolean literalBlockPrefix(List<LiteralBlock> prefix, List<LiteralBlock> blocks)
        {
            return !prefix.isEmpty() && prefix.size() <= blocks.size()
                && prefix.equals(blocks.subList(0, prefix.size()));
        }

        private LiteralAssignments literalAssignments(EObject scope, Method method)
        {
            String consumer = assignmentIndexConsumer == null ? pass.indexConsumer() : assignmentIndexConsumer;
            return BslIndexTimings.measure(scope, consumer, "assignments-by-name", () ->
                pass.timings == null ? buildLiteralAssignments(scope, method)
                    : pass.timings.measure(ValidationPhase.ASSIGNMENT_INDEX, () -> buildLiteralAssignments(scope, method)));
        }

        private LiteralAssignments buildLiteralAssignments(EObject scope, Method method)
        {
            Map<String, List<SimpleStatement>> writes = new HashMap<>();
            List<LiteralCopy> copies = new ArrayList<>();
            List<EObject> jumps = new ArrayList<>();
            for (EObject jump : contents(scope, ReturnStatement.class, RaiseStatement.class, GotoStatement.class,
                BreakStatement.class, ContinueStatement.class))
                if (methodOf(jump) == method)
                    jumps.add(jump);
            for (EObject object : contents(scope, SimpleStatement.class))
            {
                checkCanceled();
                if (!(object instanceof SimpleStatement statement) || methodOf(statement) != method
                    || !isSimpleName(statement.getLeft()))
                    continue;
                String name = text(statement.getLeft());
                writes.computeIfAbsent(lower(name), key -> new ArrayList<>()).add(statement);
                if (!RETURN_VARIABLE.equalsIgnoreCase(name) && isSimpleName(statement.getRight()))
                    copies.add(new LiteralCopy(statement, lower(text(statement.getRight())), name));
            }
            copies.sort(java.util.Comparator.comparingInt(copy -> offsetOf(copy.statement())));
            return new LiteralAssignments(writes, copies, jumps);
        }

        private void literalValuesOfVariable(Method method, EObject origin, String name)
        {
            resolveLiteralValuesOfVariable(method, origin, name);
        }

        private void resolveLiteralValuesOfVariable(Method method, EObject origin, String name)
        {
            if (pass.timings == null)
                collectLiteralValuesOfVariable(method, origin, name);
            else
                pass.timings.measure(ValidationPhase.VARIABLE_USES, () ->
                {
                    collectLiteralValuesOfVariable(method, origin, name);
                    return null;
                });
        }

        private void collectLiteralValuesOfVariable(Method method, EObject origin, String name)
        {
            EObject scope = method != null ? method : module;
            if (scope == null)
                return;
            LiteralAssignments assignments = pass.literalAssignments.computeIfAbsent(scope,
                key -> literalAssignments(key, method));
            int after = endOf(origin);
            List<LiteralSource> sources = new ArrayList<>();
            Map<String, List<LiteralSource>> byName = new HashMap<>();
            LiteralSource first = new LiteralSource(name, origin, literalBlocks(origin, scope), false);
            sources.add(first);
            byName.put(lower(name), new ArrayList<>(List.of(first)));
            for (LiteralCopy copy : assignments.copies())
            {
                checkCanceled();
                SimpleStatement assignment = copy.statement();
                if (offsetOf(assignment) < after)
                    continue;
                LiteralReach reach = LiteralReach.NONE;
                List<SimpleStatement> overwrites = assignments.writes().getOrDefault(copy.from(), List.of());
                for (LiteralSource source : byName.getOrDefault(copy.from(), List.of()))
                {
                    LiteralReach candidate = literalReach(scope, source, assignment, overwrites, assignments.jumps());
                    if (candidate == LiteralReach.CERTAIN)
                    {
                        reach = candidate;
                        break;
                    }
                    if (candidate == LiteralReach.POSSIBLE)
                        reach = candidate;
                }
                if (reach != LiteralReach.NONE)
                {
                    LiteralSource source = new LiteralSource(copy.to(), assignment, literalBlocks(assignment, scope),
                        reach == LiteralReach.POSSIBLE);
                    sources.add(source);
                    byName.computeIfAbsent(lower(copy.to()), key -> new ArrayList<>()).add(source);
                }
            }
            calls.put(lower(method != null ? method.getName() : ""), 1); //$NON-NLS-1$
            var savedStockContext = stockContext;
            Map<EObject, Map<EObject, LiteralReach>> reachesBySource = new IdentityHashMap<>();
            try
            {
                roles:
                for (LiteralReach required : List.of(LiteralReach.CERTAIN, LiteralReach.POSSIBLE))
                {
                    for (LiteralSource source : sources)
                    {
                        List<SimpleStatement> overwrites = assignments.writes().getOrDefault(lower(source.name()), List.of());
                        Map<EObject, LiteralReach> reaches = reachesBySource.computeIfAbsent(source.node(),
                            key -> new IdentityHashMap<>());
                        Predicate<EObject> role = use -> reaches.computeIfAbsent(use,
                            node -> literalReach(scope, source, node, overwrites, assignments.jumps()))
                            == required;
                        expressionRoles(scope, source.name(), role);
                        if (!full && calls.size() <= MAX_CALLS)
                            for (EObject object : literalUses(scope, LiteralUseKind.CALL, source.name()))
                            {
                                expressionCall(scope, object, source.name(), "", role); //$NON-NLS-1$
                                if (full || calls.size() > MAX_CALLS)
                                    break;
                            }
                        if (full)
                        {
                            full = required == LiteralReach.CERTAIN;
                            break roles;
                        }
                    }
                }
            }
            finally
            {
                stockContext = savedStockContext;
            }
            if (!full && manual)
                comparedLiterals(scope, name, true);
        }

        private StringLiteral assignedStringLiteral(Expression expression)
        {
            return assignedExpression(expression) instanceof StringLiteral literal ? literal : null;
        }

        private static Expression ownerOfTreeRows(Expression rows)
        {
            return rows instanceof DynamicFeatureAccess access && DynamicFeatureAccessComputerHook.isRowsPropertyName(access.getName())
                ? access.getSource() : null;
        }

        /** Последнее присваивание, которое гарантированно достигает чтения, с учётом веток. */
        private Expression assignedExpression(Expression expression)
        {
            return assignedExpression(expression, false);
        }

        private Expression assignedExpression(Expression expression, boolean singleStep)
        {
            while (expression instanceof StaticFeatureAccess access && isSimpleName(access))
            {
                checkCanceled();
                Method method = methodOf(access);
                EObject scope = scopeOf(access);
                if (scope == null)
                    return null;
                LiteralAssignments assignments = pass.literalAssignments.computeIfAbsent(scope,
                    key -> literalAssignments(key, method));
                List<SimpleStatement> writes = assignments.writes().getOrDefault(lower(access.getName()), List.of());
                List<LiteralBlock> useBlocks = literalBlocks(access, scope);
                Expression value = null;
                for (SimpleStatement write : writes)
                {
                    checkCanceled();
                    List<LiteralBlock> blocks = literalBlocks(write, scope);
                    // При чтении после ветви нельзя считать её присваивание безусловным.
                    if (write.getRight() == null || !literalBlockPrefix(blocks, useBlocks))
                        continue;
                    LiteralSource source = new LiteralSource(access.getName(), write, blocks, false);
                    if (literalReach(scope, source, access, writes, assignments.jumps()) == LiteralReach.CERTAIN)
                    {
                        if (value != null)
                            return null;
                        value = write.getRight();
                    }
                }
                if (singleStep)
                    return value;
                expression = value;
            }
            return expression;
        }

        /** Тип дочернего значения может сохранить только конкретную альтернативу получателя. */
        private boolean hasArbitraryMemberReceiver(Expression expression, int depth)
        {
            return pass.timings == null ? findArbitraryMemberReceiver(expression, depth)
                : pass.timings.measure(ValidationPhase.COMPLETENESS, () -> findArbitraryMemberReceiver(expression, depth));
        }

        private boolean findArbitraryMemberReceiver(Expression expression, int depth)
        {
            if (expression == null || depth > MAX_UNKNOWN_ADD_DEPTH)
                return false;
            if (expression instanceof StaticFeatureAccess access && isSimpleName(access))
            {
                EObject scope = scopeOf(access);
                if (scope == null)
                    return false;
                Method method = methodOf(access);
                LiteralAssignments assignments = pass.literalAssignments.computeIfAbsent(scope,
                    key -> literalAssignments(key, method));
                List<SimpleStatement> writes = assignments.writes().getOrDefault(lower(access.getName()), List.of());
                for (SimpleStatement write : writes)
                {
                    LiteralSource source = new LiteralSource(access.getName(), write, literalBlocks(write, scope), false);
                    if (literalReach(scope, source, access, writes, assignments.jumps()) != LiteralReach.NONE
                        && hasArbitraryMemberReceiver(write.getRight(), depth + 1))
                        return true;
                }
                return false;
            }
            // JDT 3.36 надолго застревает при разборе вложенного ?: с переменными шаблонов.
            Expression receiver;
            if (expression instanceof IndexAccess index)
                receiver = index.getSource();
            else if (expression instanceof DynamicFeatureAccess property)
                receiver = property.getSource();
            else if (expression instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess method)
                receiver = method.getSource();
            else
                receiver = null;
            if (receiver == null)
                return false;
            List<TypeItem> types = typesOf(receiver);
            boolean arbitrary = types.stream().flatMap(type -> type instanceof TypeSet set
                ? set.types(receiver).stream() : java.util.stream.Stream.of(type))
                .anyMatch(type -> "Arbitrary".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
            return arbitrary || hasArbitraryMemberReceiver(receiver, depth + 1);
        }

        // ---- ВозможныеТекстовыеЗначенияПараметраИзДругогоМетода ----

        /** Путь задаёт привязки остальных аргументов на каждом уровне вложенности. */
        private record LiteralParameterPath(FormalParam parameter, EObject invocation, String structureType,
            LiteralParameterPath caller) {}

        private record LiteralParameterUse(LiteralParameterPath path, String parent, boolean forward, boolean full,
            Set<String> calls, Set<String> visitedParameters) {}

        private record LiteralParameterResult(List<String> names,
            Map<String, Property> properties, Map<String, List<TypeItem>> types, boolean incompleteProperties,
            Set<String> calls, Set<String> visitedParameters, boolean stockContextChanged,
            Triple<EObject, List<Expression>, Integer> stockContext)
        {}

        private static final class LiteralParameterScan
        {
            private boolean hasLiteralRestrictions;
            private boolean inconclusive;

            void include(LiteralParameterScan nested)
            {
                hasLiteralRestrictions |= nested.hasLiteralRestrictions;
                inconclusive |= nested.inconclusive;
            }
        }

        private record CapabilityUse(Method method, String name, String structureType, int from) {}

        private static final class CapabilityFound extends RuntimeException
        {
            private static final long serialVersionUID = 1L;
            private static final CapabilityFound INSTANCE = new CapabilityFound();

            private CapabilityFound()
            {
                super(null, null, false, false);
            }
        }

        private void noteLiteralRestriction()
        {
            if (capabilityWork != null)
                throw CapabilityFound.INSTANCE;
            if (literalParameterScan != null)
                literalParameterScan.hasLiteralRestrictions = true;
        }

        private boolean captureLiteralModuleVersion(Method method, Map<URI, String> versions)
        {
            if (!(method.eResource() instanceof XtextResource source) || !ForeignModuleModel.isBslResource(source.getURI()))
                return false;
            Optional<String> revision = pass.literalModuleVersions.computeIfAbsent(source, resource ->
            {
                var parse = source.getParseResult();
                return parse != null && parse.getRootNode() != null && !BslSyntaxErrors.hasErrors(parse)
                    ? Optional.of(BslModuleVersion.ofModel(source)) : Optional.empty();
            });
            return revision.isPresent() && retainVersion(versions, source.getURI().trimFragment(), revision.get());
        }

        private LiteralCapability literalParameterCapability(Method method, int index)
        {
            var probe = new Analysis(resource, false, russian, "", 0, pass);
            probe.validation = true;
            probe.canceled = canceled;
            probe.capabilityWork = new ArrayDeque<>();
            probe.capabilityTargets = new IdentityHashMap<>();
            probe.capabilityModuleVersions = new HashMap<>();
            List<Expression> args = Collections.nCopies(method.getFormalParams().size(), null);
            Set<CapabilityUse> visited = new HashSet<>();
            try
            {
                for (String type : List.of("", STRUCTURE, "Массив"))
                    probe.probeModuleMethod(null, method, index, args, type);
                while (!probe.capabilityWork.isEmpty())
                {
                    probe.checkCanceled();
                    var use = probe.capabilityWork.removeFirst();
                    if (!visited.add(use))
                        continue;
                    probe.collectTextValuesOfExpression(use.method(), use.name(), use.structureType(),
                        false, use.from());
                }
                return probe.capabilityUnresolved ? new LiteralCapability(ExportLiteralFlags.UNKNOWN, Map.of())
                    : probe.capabilityResult(ExportLiteralFlags.OFF);
            }
            catch (CapabilityFound found)
            {
                return probe.capabilityResult(ExportLiteralFlags.ON);
            }
            catch (RuntimeException failure)
            {
                if (failure instanceof org.eclipse.core.runtime.OperationCanceledException)
                    throw failure;
                return new LiteralCapability(ExportLiteralFlags.UNKNOWN, Map.of());
            }
        }

        private LiteralCapability capabilityResult(byte flag)
        {
            return new LiteralCapability(flag, capabilityVersionsIncomplete ? Map.of() : Map.copyOf(capabilityModuleVersions));
        }

        private void unresolvedCapability()
        {
            capabilityUnresolved = true;
        }

        private void probeModuleMethod(EObject target, Method method, int index, List<Expression> args, String type)
        {
            capabilityVersionsIncomplete |= !captureLiteralModuleVersion(method, capabilityModuleVersions);
            String parameter = index < method.getFormalParams().size()
                ? nullToEmpty(method.getFormalParams().get(index).getName()) : "";
            moduleMethodCall(new Call(target, args, index, nullToEmpty(method.getName()), parameter, "",
                null, List.of(), method, false, false), type);
        }

        private void analyzeLiteralParameter(Method callee, int index, List<Expression> args, String structureType)
        {
            FormalParam parameter = literalParameterPath.parameter();
            if (pass.observedLiteralRestrictions.contains(parameter))
            {
                pass.timings.literalParameterFlagHits++;
                noteLiteralRestriction();
                measureLiteralParameter(callee, index, args, structureType);
                return;
            }
            boolean replayable = values.isEmpty() && valueTypes.isEmpty() && valueProperties.isEmpty()
                && !incompleteProperties;
            boolean wasFull = full;
            var use = replayable ? new LiteralParameterUse(literalParameterPath, parent, validationForwardPath, wasFull,
                Set.copyOf(calls.keySet()), Set.copyOf(visitedParameters)) : null;
            var known = use != null ? pass.literalParameterUses.get(use) : null;
            if (known != null)
            {
                pass.timings.measure(ValidationPhase.LITERAL_PARAMETER_REUSE, () ->
                {
                    pass.timings.literalParameterReuses++;
                    addAll(known.names());
                    valueProperties.putAll(known.properties());
                    known.types().forEach((name, types) -> valueTypes.put(name, new ArrayList<>(types)));
                    incompleteProperties |= known.incompleteProperties();
                    known.calls().forEach(name -> calls.put(name, 1));
                    visitedParameters.addAll(known.visitedParameters());
                    if (known.stockContextChanged())
                        stockContext = known.stockContext();
                    return null;
                });
                return;
            }
            pass.timings.literalParameterScans++;
            var scan = new LiteralParameterScan();
            int pending = pendingExpressionTypes;
            var previousStockContext = stockContext;
            LiteralParameterScan callerScan = literalParameterScan;
            literalParameterScan = scan;
            try
            {
                measureLiteralParameter(callee, index, args, structureType);
            }
            finally
            {
                literalParameterScan = callerScan;
            }
            checkCanceled();
            scan.hasLiteralRestrictions |= full && !wasFull;
            scan.inconclusive |= pendingExpressionTypes != pending || !valueDescriptions.isEmpty()
                || !metadataTargets.isEmpty() || formParameterKey != null
                || valueTypes.values().stream().flatMap(Collection::stream).anyMatch(EObject::eIsProxy);
            if (callerScan != null)
                callerScan.include(scan);
            if (scan.hasLiteralRestrictions)
            {
                if (pass.observedLiteralRestrictions.add(parameter))
                    pass.timings.literalParameterRestrictions++;
                return;
            }
            if (scan.inconclusive)
            {
                pass.timings.literalParameterInconclusive++;
                return;
            }
            if (use == null)
                return;
            // Список из типа параметра даёт подсказки даже без ограничения состава.
            var types = new HashMap<String, List<TypeItem>>();
            valueTypes.forEach((name, items) -> types.put(name, List.copyOf(items)));
            boolean stockContextChanged = stockContext != previousStockContext;
            var result = new LiteralParameterResult(List.copyOf(values.values()), Map.copyOf(valueProperties),
                types, incompleteProperties, Set.copyOf(calls.keySet()), Set.copyOf(visitedParameters), stockContextChanged,
                stockContextChanged ? stockContext : null);
            pass.literalParameterUses.put(use, result);
            pass.timings.literalParameterUnrestricted++;
        }

        private void textValuesOfParameter(EObject invocation, Method callee, int index, List<Expression> actualArgs,
            String structureType)
        {
            if (capabilityWork != null)
            {
                capabilityWork.addLast(new CapabilityUse(callee, callee.getFormalParams().get(index).getName(),
                    structureType, offsetOf(callee)));
                return;
            }
            if (!validation || pass.timings == null || callee == null || index < 0 || index >= callee.getFormalParams().size())
            {
                measureLiteralParameter(callee, index, actualArgs, structureType);
                return;
            }
            LiteralParameterPath caller = literalParameterPath;
            literalParameterPath = new LiteralParameterPath(callee.getFormalParams().get(index), invocation,
                structureType, caller);
            try
            {
                analyzeLiteralParameter(callee, index, actualArgs, structureType);
                FormalParam parameter = literalParameterPath.parameter();
                if (!pass.literalParameterCapabilities.containsKey(parameter))
                {
                    long started = System.nanoTime();
                    pass.literalParameterCapabilities.put(parameter, literalParameterCapability(callee, index));
                    pass.timings.literalCapabilityChecks++;
                    pass.timings.literalCapabilityNanos += System.nanoTime() - started;
                }
            }
            finally
            {
                literalParameterPath = caller;
            }
        }

        private void measureLiteralParameter(Method callee, int index, List<Expression> actualArgs, String structureType)
        {
            if (pass.timings == null)
                collectTextValuesOfParameter(callee, index, actualArgs, structureType);
            else
                pass.timings.measure(ValidationPhase.PARAMETER_USES, () ->
                {
                    collectTextValuesOfParameter(callee, index, actualArgs, structureType);
                    return null;
                });
        }

        private void collectTextValuesOfParameter(Method callee, int index, List<Expression> actualArgs, String structureType)
        {
            checkCanceled();
            if (callee == null || index < 0 || index >= callee.getFormalParams().size())
                return;
            String key = System.identityHashCode(callee) + "/" + index + "/" + structureType; //$NON-NLS-1$ //$NON-NLS-2$
            ValidationTimings timings = pass.timings;
            if (!visitedParameters.add(key))
            {
                if (timings != null)
                    timings.repeatedParameters++;
                return;
            }
            ArgumentBindings caller = argumentBindings;
            Map<FormalParam, ArgumentBinding> arguments = new IdentityHashMap<>();
            for (int i = 0; i < Math.min(actualArgs.size(), callee.getFormalParams().size()); i++)
            {
                Expression actual = actualArgs.get(i);
                if (i != index && !isEmptyArgument(actual))
                    arguments.put(callee.getFormalParams().get(i), new ArgumentBinding(actual));
            }
            if (!arguments.isEmpty())
                argumentBindings = new ArgumentBindings(caller, arguments);
            boolean wasFull = full;
            full = false;
            ParameterSearch savedSearch = parameterSearch;
            parameterSearch = new ParameterSearch(callee, callee.getFormalParams().get(index).getName());
            if (timings != null)
            {
                timings.parameters++;
                if (callee.eResource() != resource)
                    timings.foreignParameters++;
                timings.parameterDepth++;
                timings.maxParameterDepth = Math.max(timings.maxParameterDepth, timings.parameterDepth);
            }
            try
            {
                textValuesOfExpression(callee, callee.getFormalParams().get(index).getName(), structureType, false,
                    offsetOf(callee));
                if (!full && !parameterSearch.branches.isEmpty())
                    full = !hasUnknownParameterRead(parameterSearch);
            }
            finally
            {
                if (timings != null)
                {
                    timings.parameterDepth--;
                    timings.parameterBranches += parameterSearch.branches.size();
                }
                parameterSearch = savedSearch;
                argumentBindings = caller;
                full = full || wasFull;
            }
        }

        // ---- ВозможныеТекстовыеЗначенияВыраженияИзТекущегоМетода ----

        void textValuesOfExpression(Method method, String name, String structureType, boolean collectAssignments,
            int from)
        {
            if (pass.timings == null)
                collectTextValuesOfExpression(method, name, structureType, collectAssignments, from);
            else
                pass.timings.measure(ValidationPhase.EXPRESSION_USES, () ->
                {
                    collectTextValuesOfExpression(method, name, structureType, collectAssignments, from);
                    return null;
                });
        }

        private void collectTextValuesOfExpression(Method method, String name, String structureType, boolean collectAssignments,
            int from)
        {
            checkCanceled();
            EObject scope = method != null ? method : module;
            if (scope == null || name == null)
                return;
            // Позиция0ВМетодеДо: у структуры ключи — до следующего присваивания переменной.
            int to = structureType.isEmpty() ? Integer.MAX_VALUE : reassignmentAfter(scope, name, from);
            if (structureType.isEmpty())
            {
                if (pass.timings == null)
                    expressionRoles(scope, name, role -> true);
                else
                    pass.timings.measure(ValidationPhase.PARAMETER_ROLES, () ->
                    {
                        expressionRoles(scope, name, role -> true);
                        return null;
                    });
                if (!full && manual)
                    comparedLiterals(scope, name, collectAssignments);
                if (full)
                    return;
            }
            else if (in(structureType, STRUCTURE, "ФиксированнаяСтруктура")) //$NON-NLS-1$
            {
                // Ключи из копирования свойств и типа параметра — подсказки, а не закрытый список.
                // Полноту должно подтвердить место использования (structureKeys), не platformCall.
                full = false;
                String filterOwner = measureValidation(ValidationPhase.EXPRESSION_FILTER_ORIGIN,
                    () -> findFilterOwner(scope, name));
                String formVariable = filterOwner == null ? name : filterOwner;
                String fromForm = filterOwner == null ? ".Параметры" : ""; //$NON-NLS-1$ //$NON-NLS-2$
                if (structureKeys(scope, name, null, fromForm, structureType, from, to, formVariable)
                    || measureValidation(ValidationPhase.EXPRESSION_STRUCTURE_FILL, () -> addStructureFillKeys(scope, name))
                    || capabilityWork == null && method != null && addFormalParameterKeys(method, name))
                    return;
            }
            else if ("Массив".equalsIgnoreCase(structureType) && measureValidation(ValidationPhase.EXPRESSION_ARRAY, //$NON-NLS-1$
                () -> addArrayUseValues(scope, method, name, from)))
                return;
            measureValidation(ValidationPhase.EXPRESSION_FORWARD, () ->
            {
                collectForwardedUses(scope, method, name, structureType, from, to);
                return null;
            });
        }

        private <T> T measureValidation(ValidationPhase phase, Supplier<T> action)
        {
            return pass.timings == null ? action.get() : pass.timings.measure(phase, action);
        }

        private String findFilterOwner(EObject scope, String name)
        {
            for (EObject object : contents(scope, Invocation.class, OperatorStyleCreator.class))
            {
                if (pass.timings != null)
                    pass.timings.filterOriginCandidates++;
                if (object instanceof Invocation invocation && in(invocation.getMethodAccess() != null
                    ? invocation.getMethodAccess().getName() : null, "Вставить", "Insert") //$NON-NLS-1$ //$NON-NLS-2$
                    && invocation.getParams().size() == 2 && "Отбор".equalsIgnoreCase(literalText(invocation.getParams().get(0))) //$NON-NLS-1$
                    && matches(invocation.getParams().get(1), name)
                    && invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                    return text(access.getSource());
                if (object instanceof OperatorStyleCreator creator && creator.getParams().size() == 2
                    && "Отбор".equalsIgnoreCase(literalText(creator.getParams().get(0))) //$NON-NLS-1$
                    && matches(creator.getParams().get(1), name)
                    && creator.eContainer() instanceof SimpleStatement statement && statement.getRight() == creator)
                    return text(statement.getLeft());
            }
            return null;
        }

        private boolean addStructureFillKeys(EObject scope, String name)
        {
            for (EObject object : literalUses(scope, LiteralUseKind.STRUCTURE_FILL, name))
            {
                if (!(object instanceof Invocation invocation)
                    || !validation && (!isFillPropertyValues(invocation) || invocation.getParams().size() < 2))
                    continue;
                Expression first = invocation.getParams().get(0);
                Expression second = invocation.getParams().get(1);
                Expression source = matches(first, name) ? second : matches(second, name) ? first : null;
                if (source == null)
                    continue;
                noteLiteralRestriction();
                List<String> names = properties(typesOf(source));
                if (names.size() > 1)
                {
                    addAll(names);
                    return true;
                }
            }
            return false;
        }

        private boolean addFormalParameterKeys(Method method, String name)
        {
            return pass.timings == null ? collectFormalParameterKeys(method, name)
                : pass.timings.measureWithNestedTime(ValidationPhase.EXPRESSION_FORMAL_KEYS,
                    () -> collectFormalParameterKeys(method, name));
        }

        private boolean collectFormalParameterKeys(Method method, String name)
        {
            ValidationTimings timings = pass.timings;
            for (FormalParam parameter : method.getFormalParams())
            {
                if (!name.equalsIgnoreCase(parameter.getName()))
                    continue;
                List<TypeItem> types = timings == null ? typesAtParameter(parameter)
                    : timings.measureWithNestedTime(ValidationPhase.FORMAL_KEY_PARAMETER_TYPES,
                        () -> typesAtParameter(parameter));
                List<TypeItem> structures = measureValidation(ValidationPhase.FORMAL_KEY_TYPE_FILTER,
                    () -> withType(types, "Structure")); //$NON-NLS-1$
                if (timings != null)
                {
                    timings.formalKeyTypes += types.size();
                    timings.formalKeyStructureTypes += structures.size();
                }
                List<String> names = structureKeyNames(structures, timings);
                if (names.size() > 1)
                {
                    addAll(names);
                    return true;
                }
            }
            return false;
        }

        private boolean addArrayUseValues(EObject scope, Method method, String name, int from)
        {
            if (in(name, "Поля", "ПроверяемыеРеквизиты", "ИсключитьДанные") && method != null //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                && method.getFormalParams().stream().anyMatch(p -> name.equalsIgnoreCase(p.getName())))
            {
                if (moduleForm() != null)
                {
                    noteLiteralRestriction();
                    addFormAttributes(moduleForm());
                    return true;
                }
                if (mdOfModule() != null)
                {
                    noteLiteralRestriction();
                    addAll(mdFields(mdOfModule()));
                    return true;
                }
            }
            for (EObject object : contents(scope, ForEachStatement.class))
            {
                if (!(object instanceof ForEachStatement loop) || offsetOf(loop) < from
                    || !matches(loop.getCollection(), name) || loop.getVariableAccess() == null)
                    continue;
                int before = values.size();
                textValuesOfExpression(method, text(loop.getVariableAccess()), "", false, offsetOf(loop)); //$NON-NLS-1$
                if (values.size() > before)
                    return true;
            }
            return false;
        }

        private void collectForwardedUses(EObject scope, Method method, String name, String structureType, int from, int to)
        {
            if (capabilityWork != null)
            {
                probeForwardedUses(method, name, structureType, from, to);
                return;
            }
            // Значение передаётся параметром в другие вызовы: значения для того параметра.
            calls.put(lower(method != null ? method.getName() : ""), 1); //$NON-NLS-1$
            if (name.isEmpty() || calls.size() > MAX_CALLS)
            {
                if (pass.timings != null && calls.size() > MAX_CALLS)
                    pass.timings.callLimitStops++;
                if (literalParameterScan != null && calls.size() > MAX_CALLS)
                    literalParameterScan.inconclusive = true;
                return;
            }
            LiteralUseKind useKind = canForwardStock(structureType) ? LiteralUseKind.FORWARDED_CALL_OR_COPY
                : LiteralUseKind.CALL_OR_COPY;
            String current = name;
            int start = from;
            int aliases = 0;
            while (true)
            {
                String substitute = null;
                int substituteAt = 0;
                for (EObject object : literalUses(scope, useKind, current))
                {
                    if (pass.timings != null)
                        pass.timings.useCandidates++;
                    int at = offsetOf(object);
                    if (object instanceof SimpleStatement statement && substitute == null && at > start
                        && matches(statement.getRight(), current) && isSimpleName(statement.getLeft()))
                    {
                        substitute = text(statement.getLeft());
                        substituteAt = endOf(statement);
                        continue;
                    }
                    if (at < start || at > to || object instanceof SimpleStatement)
                        continue;
                    if (expressionCall(scope, object, current, structureType, role -> true)
                        && (full || calls.size() > MAX_CALLS))
                        break;
                }
                if (full || substitute == null || RETURN_VARIABLE.equalsIgnoreCase(substitute)
                    || calls.size() > MAX_CALLS)
                {
                    if (pass.timings != null && calls.size() > MAX_CALLS)
                        pass.timings.callLimitStops++;
                    if (literalParameterScan != null && calls.size() > MAX_CALLS)
                        literalParameterScan.inconclusive = true;
                    break;
                }
                if (pass.timings != null)
                {
                    pass.timings.aliasSteps++;
                    pass.timings.maxAliasSteps = Math.max(pass.timings.maxAliasSteps, ++aliases);
                }
                current = substitute;
                start = substituteAt;
            }
        }

        private void probeForwardedUses(Method method, String name, String type, int from, int to)
        {
            boolean text = type.isEmpty();
            var kind = text ? LiteralUseKind.FORWARDED_CALL_OR_COPY : LiteralUseKind.CALL_OR_COPY;
            for (EObject use : literalUses(method, kind, name))
            {
                int at = offsetOf(use);
                if (at < from || at > to)
                    continue;
                if (use instanceof SimpleStatement copy)
                {
                    String alias = text(copy.getLeft());
                    if (at > from && !RETURN_VARIABLE.equalsIgnoreCase(alias))
                        capabilityWork.addLast(new CapabilityUse(method, alias, type, endOf(copy)));
                    continue;
                }
                List<Expression> args = argumentsOfUse(use, text);
                if (use instanceof Invocation invocation && invocation.getMethodAccess() != null
                    && SKIPPED_CALLS.contains(lower(invocation.getMethodAccess().getName())))
                {
                    if (text)
                        for (int index = 0; index < args.size(); index++)
                            if (matches(args.get(index), name))
                                probeStockArgument(use, args, index);
                    continue;
                }
                if (use instanceof Invocation invocation && invocation.getMethodAccess() != null
                    && featureEntries(invocation.getMethodAccess()).size() > 1)
                    unresolvedCapability();
                if (text && (use instanceof IndexAccess || use instanceof FunctionStyleCreator))
                    noteLiteralRestriction();
                for (int index = 0; index < args.size(); index++)
                {
                    if (!matches(args.get(index), name))
                        continue;
                    if (text && isTypeNameArgument(use, index))
                        noteLiteralRestriction();
                    CallTarget target = capabilityTargets.get(use);
                    if (target == null)
                    {
                        target = callTarget(use, index, true);
                        if (target == UNRESTRICTED_LITERAL_PARAMETER)
                            continue;
                        capabilityTargets.put(use, target);
                    }
                    else if (target.exported() != null && skipExportedLiteralParameter(target.exported(), index, false))
                        continue;
                    if (target.feature() instanceof Method callee)
                    {
                        if (index < callee.getFormalParams().size())
                            probeModuleMethod(use, callee, index, args, type);
                    }
                    else if (target == NO_CALL_TARGET || target.feature() instanceof BslContextDefMethod)
                        unresolvedCapability();
                    else if (text)
                        probePlatformArgument(use, target, args, index);
                }
            }
        }

        private void probePlatformArgument(EObject use, CallTarget target, List<Expression> args, int index)
        {
            boolean constructor = use instanceof OperatorStyleCreator;
            FeatureAccess access = use instanceof Invocation invocation ? invocation.getMethodAccess() : null;
            if (!constructor && access == null)
                return;
            var dynamic = access instanceof DynamicFeatureAccess receiver ? receiver : null;
            Expression source = dynamic != null ? dynamic.getSource() : null;
            Type owner = EcoreUtil2.getContainerOfType(target.feature(), Type.class);
            List<TypeItem> sourceTypes = owner != null ? List.of(owner) : typesOf(source);
            String name = constructor ? target.name() : nullToEmpty(access.getName());
            String context = constructor ? name : target.ownerName() != null ? target.ownerName()
                : source == null ? GLOBAL_CONTEXT : firstTypeName(sourceTypes);
            boolean structureInsert = dynamic != null && in(name, "Вставить", "Insert")
                && hasType(sourceTypes, "Structure");
            if (use instanceof Invocation invocation)
            {
                Expression table = valueTableColumnArgumentOwner(invocation, index);
                if (table != null && hasType(table == source ? sourceTypes : typesOf(table), "ValueTable"))
                    noteLiteralRestriction();
            }
            for (List<Parameter> variant : target.variants())
                if (index < variant.size())
                    platformCall(new Call(use, args, index, name, dualName(variant.get(index)), context, source,
                        sourceTypes, null, constructor, structureInsert));
            full = false;
            probeStockArgument(use, args, index);
        }

        private void probeStockArgument(EObject use, List<Expression> args, int index)
        {
            StockServices stock = pass.stockServices(resource);
            if (stock == null)
                return;
            var literal = BslFactory.eINSTANCE.createStringLiteral();
            literal.getLines().add("\"\"");
            List<Expression> probeArgs = new ArrayList<>(args);
            probeArgs.set(index, literal);
            var context = Tuples.create(use, probeArgs, index);
            for (var provider : stock.providers())
                if (completeStockProvider(provider.getClass().getName()) && provider.isAppropriate(context))
                    noteLiteralRestriction();
        }

        private void expressionRoles(EObject scope, String name, Predicate<EObject> role)
        {
            if (!full)
                objectPropertyNames(scope, name, role);
            if (!full)
                fillPropertyValuesNames(scope, name, role);
            if (!full)
                dynamicCallNames(scope, name, role);
        }

        private boolean expressionCall(EObject scope, EObject object, String name, String structureType,
            Predicate<EObject> role)
        {
            return pass.timings == null ? analyzeExpressionCall(scope, object, name, structureType, role)
                : pass.timings.measure(ValidationPhase.CALL_USES,
                    () -> analyzeExpressionCall(scope, object, name, structureType, role));
        }

        private boolean analyzeExpressionCall(EObject scope, EObject object, String name, String structureType,
            Predicate<EObject> role)
        {
            boolean forward = canForwardStock(structureType);
            List<Expression> args = argumentsOfUse(object, forward);
            int argument = -1;
            for (int i = 0; i < args.size(); i++)
                if (matches(args.get(i), name))
                {
                    argument = i;
                    break;
                }
            if (argument < 0 || !role.test(object))
                return false;
            FeatureAccess access = object instanceof Invocation invocation ? invocation.getMethodAccess() : null;
            String callee = lower(text(access != null ? access : object));
            if (calls.containsKey(callee))
            {
                if (pass.timings != null)
                    pass.timings.repeatedCalls++;
                return false;
            }
            if (forward && validation)
                forward = isCertainStockUse(scope, object, name, args);
            String calleeName = access != null ? lower(access.getName()) : ""; //$NON-NLS-1$
            boolean analyzed = (object instanceof Invocation || object instanceof OperatorStyleCreator)
                && !SKIPPED_CALLS.contains(calleeName);
            int before = values.size();
            if (analyzed)
            {
                calls.put(callee, 1);
                boolean previousForwardPath = validationForwardPath;
                if (validation && parameterSearch != null)
                    validationForwardPath = forward;
                try
                {
                    call(object, args, argument, structureType);
                }
                finally
                {
                    validationForwardPath = previousForwardPath;
                }
            }
            boolean forwarded = false;
            if (forward && values.size() == before && jsonMapKeys.isEmpty()
                && (!analyzed || stockContext != null && stockContext.getFirst() == object))
                for (int i = argument; i < args.size(); i++)
                    if (matches(args.get(i), name))
                        forwarded |= forwardStockProposals(object, args, i);
            if (!analyzed && !forwarded)
                return false;
            if (full)
                full = isFullParameterRole(scope, object);
            return true;
        }

        private boolean canForwardStock(String structureType)
        {
            return sourceLiteral != null && parameterSearch != null && structureType.isEmpty()
                && (!validation || validationForwardPath);
        }

        /** Параметр неизменным доходит до вызова при входе в метод. */
        private boolean isCertainStockUse(EObject scope, EObject target, String name, List<Expression> args)
        {
            return pass.timings == null ? checkCertainStockUse(scope, target, name, args)
                : pass.timings.measure(ValidationPhase.COMPLETENESS, () -> checkCertainStockUse(scope, target, name, args));
        }

        private boolean checkCertainStockUse(EObject scope, EObject target, String name, List<Expression> args)
        {
            if (!(scope instanceof Method method) || !name.equalsIgnoreCase(parameterSearch.name)
                || args.stream().anyMatch(arg -> !isEmptyArgument(arg) && !(arg instanceof StringLiteral)
                    && !isSimpleName(arg)))
                return false;
            EObject owner = target.eContainer();
            boolean direct = target instanceof Statement
                || owner instanceof ReturnStatement returned && returned.getExpression() == target
                || owner instanceof SimpleStatement statement && statement.getRight() == target
                    && (statement.getLeft() == null || isSimpleName(statement.getLeft()));
            if (!direct)
                return false;
            for (Statement statement : method.getStatements())
            {
                if (statement == target || statement == owner)
                    return true;
                if (!(statement instanceof SimpleStatement assignment) || !isSimpleName(assignment.getLeft())
                    || matches(assignment.getLeft(), name)
                    || !(assignment.getRight() instanceof StringLiteral || isSimpleName(assignment.getRight())))
                    return false;
            }
            return false;
        }

        private static record ConditionalBranch(EObject owner, EStructuralFeature feature)
        {
            boolean contains(EObject object)
            {
                while (object != null && object.eContainer() != owner)
                    object = object.eContainer();
                return object != null && object.eContainingFeature() == feature;
            }
        }

        private static final class ParameterSearch
        {
            final Method method;
            final String name;
            final Set<ConditionalBranch> branches = new HashSet<>();

            ParameterSearch(Method method, String name)
            {
                this.method = method;
                this.name = name;
            }
        }

        /** Условные роли собираются вместе; полноту подтверждаем после обхода всех мест использования. */
        boolean isFullParameterRole(EObject scope, EObject role)
        {
            return pass.timings == null ? checkFullParameterRole(scope, role)
                : pass.timings.measure(ValidationPhase.COMPLETENESS, () -> checkFullParameterRole(scope, role));
        }

        private boolean checkFullParameterRole(EObject scope, EObject role)
        {
            if (parameterSearch == null || parameterSearch.method != scope)
                return true;
            for (EObject child = role; child != null && child != scope; child = child.eContainer())
            {
                EObject owner = child.eContainer();
                boolean branch = owner instanceof Conditional conditional
                    && conditional.getStatements().contains(child)
                    || owner instanceof IfStatement statement && statement.getElseStatements().contains(child);
                if (branch)
                {
                    parameterSearch.branches.add(new ConditionalBranch(owner, child.eContainingFeature()));
                    return false;
                }
            }
            return true;
        }

        boolean hasUnknownParameterRead(ParameterSearch search)
        {
            return pass.timings == null ? findUnknownParameterRead(search)
                : pass.timings.measure(ValidationPhase.PARAMETER_COVERAGE, () -> findUnknownParameterRead(search));
        }

        private boolean findUnknownParameterRead(ParameterSearch search)
        {
            for (EObject object : contents(search.method, StaticFeatureAccess.class))
            {
                if (!(object instanceof StaticFeatureAccess access) || !matches(access, search.name)
                    || access.eContainer() instanceof SimpleStatement assignment && assignment.getLeft() == access
                    || access.eContainer() instanceof ForEachStatement loop && loop.getVariableAccess() == access
                    || access.eContainer() instanceof ForStatement loop && loop.getVariableAccess() == access
                    || access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access)
                    continue;
                if (search.branches.stream().noneMatch(branch -> branch.contains(access)))
                {
                    if (pass.timings != null)
                        pass.timings.unsupportedParameterReads++;
                    return true;
                }
            }
            return false;
        }

        /** {@code Объект[Имя]}, {@code Объект.Свойство(Имя)}: свойства объекта. */
        void objectPropertyNames(EObject scope, String name, Predicate<EObject> role)
        {
            for (EObject object : literalUses(scope, LiteralUseKind.OBJECT_PROPERTY, name))
            {
                Expression owner = null;
                if (object instanceof IndexAccess access && matches(access.getIndex(), name))
                    owner = access.getSource();
                else if (object instanceof Invocation invocation && !invocation.getParams().isEmpty()
                    && matches(invocation.getParams().get(0), name)
                    && invocation.getMethodAccess() instanceof DynamicFeatureAccess access
                    && in(access.getName(), "Свойство", "Property")) //$NON-NLS-1$ //$NON-NLS-2$
                    owner = access.getSource();
                if (owner == null || !role.test(object))
                    continue;
                noteLiteralRestriction();
                List<TypeItem> ownerTypes = typesOf(owner);
                // Проверка существования допускает отсутствующий ключ, в том числе через обёртку.
                // Для автодополнения сохраняем известные свойства; индексное обращение проверяем.
                if (validation && object instanceof Invocation invocation
                    && isStructurePropertyProbe(invocation.getMethodAccess().getName(), ownerTypes))
                    continue;
                full = collectIndexOwnerProperties(owner, ownerTypes) && isFullParameterRole(scope, object);
                if (full)
                    return;
            }
        }

        /**
         * ИР, ВозможныеТекстовыеЗначенияВыраженияИзТекущегоМетода: тип выражения перед индексом или
         * вызовом Свойство вычислен в месте обращения; список берём у штатного вычислителя свойств EDT.
         */
        boolean collectIndexOwnerProperties(Expression owner, List<TypeItem> ownerTypes)
        {
            return pass.timings == null ? computeIndexOwnerProperties(owner, ownerTypes)
                : pass.timings.measure(ValidationPhase.COMPLETENESS, () -> computeIndexOwnerProperties(owner, ownerTypes));
        }

        private boolean computeIndexOwnerProperties(Expression owner, List<TypeItem> ownerTypes)
        {
            List<TypeItem> types = new ArrayList<>();
            for (TypeItem item : ownerTypes)
                if (item instanceof TypeSet set)
                    types.addAll(set.types(owner));
                else
                    types.add(item);
            // Известные свойства других типов остаются в списке, но произвольный тип допускает любые имена.
            boolean arbitraryOwner = types.stream()
                .anyMatch(item -> item != null && "Arbitrary".equals(McoreUtil.getTypeName(item))); //$NON-NLS-1$
            types = FormItemTypes.expand(BslTemplateTypes.preferCompleteSpreadsheetCollections(types));
            noteIndexedOwners(types);
            if (owner == null || !(owner.eResource() instanceof XtextResource ownerResource)
                || ownerResource.getResourceServiceProvider() == null)
                return false;
            DynamicFeatureAccessComputer computer = ownerResource.getResourceServiceProvider()
                .get(DynamicFeatureAccessComputer.class);
            if (computer == null)
                return false;

            Set<String> names = new LinkedHashSet<>();
            List<Type> resolvedOwners = new ArrayList<>();
            for (var pair : computer.getAllProperties(types, ownerResource))
            {
                checkCanceled();
                Type type = resolve(pair.getSecond());
                if (type == null)
                    continue;
                resolvedOwners.add(type);
                List<TypeItem> singleType = List.of(type);
                boolean openKeys = hasType(singleType, "Structure", "FixedStructure"); //$NON-NLS-1$ //$NON-NLS-2$
                Set<String> platform = openKeys || hasType(singleType, "Map", "FixedMap", "ValueTableRow", //$NON-NLS-1$
                    "ValueTreeRow", "FormDataCollectionItem", "FormDataTreeItem", "FormDataStructureAndCollection")
                    ? platformPropertyNames(type) : Set.of();
                for (Property property : pair.getFirst())
                {
                    if (isPropertyNameTemplate(property) || !platform.isEmpty() && platformName(platform, property))
                        continue;
                    String name = russian || property.getName() == null || property.getName().isBlank()
                        ? dualName(property) : property.getName();
                    if (name.isBlank())
                        continue;
                    names.add(name);
                    rememberIndexProperty(property, name);
                }
            }
            var composition = DynamicFeatureAccessComputerHook.describeDynamicProperties(owner, owner, null,
                types, ownerResource, memberValidationEnvironments(owner));
            if (composition != null)
            {
                addAll(composition.names());
                addAll(composition.aliases());
                incompleteProperties |= !composition.complete();
                completeSpreadsheetParameters |= composition.complete() && isCompleteSpreadsheetParameters(types);
                observeIndexedFormCollection(owner, ownerResource, computer, composition.complete());
                return composition.complete();
            }
            addAll(names);
            if (arbitraryOwner || hasArbitraryMemberReceiver(owner, 0))
            {
                incompleteProperties = true;
                return false;
            }
            Set<Type> incompleteOwners = DynamicFeatureAccessComputerHook.incompletePropertyOwners(resolvedOwners, owner);
            boolean completeParameters = isCompleteSpreadsheetParameters(types);
            completeSpreadsheetParameters |= completeParameters;
            // Последующие роли и штатный список не подтверждают полноту открытого получателя.
            incompleteProperties |= !completeParameters && !incompleteOwners.isEmpty();
            boolean complete = completeParameters
                || incompleteOwners.isEmpty() && resolvedOwners.size() == types.size() && !names.isEmpty();
            observeIndexedFormCollection(owner, ownerResource, computer, complete);
            return complete;
        }

        private void observeIndexedFormCollection(Expression owner, XtextResource ownerResource,
            DynamicFeatureAccessComputer computer, boolean complete)
        {
            if (validation && complete && ownerResource == resource && moduleForm() != null)
            {
                formMemberCollection = BslFormDynamicNames.collection(owner, computer);
                if (formMemberCollection == null && BslFormDynamicNames.currentForm(owner))
                    formMemberCollection = FormMemberCollection.ATTRIBUTES;
            }
        }

        private boolean isCompleteSpreadsheetParameters(List<TypeItem> types)
        {
            return !types.isEmpty() && types.stream().allMatch(BslTemplateTypes::hasCompleteSpreadsheetParameters);
        }

        /** {@code ЗаполнитьЗначенияСвойств(А, Б, Имя)}: свойства приёмника или источника. */
        void fillPropertyValuesNames(EObject scope, String name, Predicate<EObject> role)
        {
            for (EObject object : literalUses(scope, LiteralUseKind.FILL_PROPERTY, name))
            {
                if (!(object instanceof Invocation invocation) || !isFillPropertyValues(invocation)
                    || invocation.getParams().size() < 3 || !matches(invocation.getParams().get(2), name)
                    || !role.test(object))
                    continue;
                noteLiteralRestriction();
                fillPropertyValuesNames(invocation.getParams());
                if (full)
                    full = isFullParameterRole(scope, object);
                if (full || parameterSearch == null && !values.isEmpty())
                    return;
            }
        }

        /** Полнота выборки подтверждается моделью запроса, а не числом вычисленных свойств. */
        void fillPropertyValuesNames(List<Expression> args)
        {
            for (int i = 0; i < Math.min(2, args.size()); i++)
            {
                Expression argument = args.get(i);
                List<TypeItem> types = typesOf(argument);
                if (!hasType(types, "QueryResultSelection")) //$NON-NLS-1$
                    continue;
                Map<String, List<TypeItem>> columns = BslQueryResultTypes.selectionColumnsOf(argument);
                full = columns != null;
                if (columns != null)
                    columns.forEach(this::add);
                else
                    addAll(properties(types));
                return;
            }
            for (int i = 0; i < Math.min(2, args.size()); i++)
            {
                List<String> names = properties(typesOf(args.get(i)));
                if (names.size() > 1)
                {
                    addAll(names);
                    full = true;
                    return;
                }
            }
        }

        /** {@code Выполнить("Объект." + Имя + "(…")}: методы объекта. */
        void dynamicCallNames(EObject scope, String name, Predicate<EObject> role)
        {
            for (EObject object : literalUses(scope, LiteralUseKind.DYNAMIC_CALL, name))
            {
                if (!(object instanceof BinaryExpression binary) || binary.getOperation() != BinaryOperation.PLUS
                    || !matches(binary.getRight(), name) || !(binary.getLeft() instanceof StringLiteral prefix)
                    || !(binary.eContainer() instanceof BinaryExpression outer)
                    || outer.getOperation() != BinaryOperation.PLUS || !literalText(outer.getRight()).startsWith("(")) //$NON-NLS-1$
                    continue;
                Matcher matcher = DYNAMIC_CALL_PREFIX.matcher(literalText(prefix));
                if (!matcher.matches() || !role.test(object))
                    continue;
                noteLiteralRestriction();
                Module target = commonModule(matcher.group(1));
                full = isFullParameterRole(scope, object);
                if (target == null)
                    continue;
                for (Method method : target.allMethods())
                    if (method.isExport())
                        add(method.getName());
                if (full)
                    return;
            }
        }

        /** Литералы, с которыми выражение сравнивают (и которые ему присваивают). Низковероятные. */
        void comparedLiterals(EObject scope, String name, boolean collectAssignments)
        {
            for (EObject object : contents(scope, BinaryExpression.class, SimpleStatement.class))
            {
                Expression literal = null;
                if (object instanceof BinaryExpression binary && binary.getOperation() == BinaryOperation.EQ)
                    literal = matches(binary.getLeft(), name) ? binary.getRight()
                        : matches(binary.getRight(), name) ? binary.getLeft() : null;
                else if (collectAssignments && object instanceof SimpleStatement statement
                    && matches(statement.getLeft(), name))
                    literal = statement.getRight();
                if (!(literal instanceof StringLiteral string))
                    continue;
                int at = offsetOf(string);
                if (at <= position && position <= endOf(string))
                    continue;
                String value = literalText(string);
                if (value.length() > MAX_LITERAL_LENGTH)
                    continue;
                // Литерал-список («Имя, ПутьКДанным») — это несколько слов, запятая не бывает внутри слова.
                for (String part : value.split(",", -1)) //$NON-NLS-1$
                    add(part);
            }
        }

        // ---- ВозможныеКлючиСтруктуры ----

        /**
         * Ключи структуры по месту её передачи: параметры открываемой формы и отборы по колонкам/измерениям.
         *
         * @param variable    переменная структуры или {@code null}, если структура — сам {@code creator}
         * @param fromForm    {@code ПутьОтФормы}: {@code ".Параметры"} — параметры формы, пусто — отбор списка
         * @param formVariable {@code ИмяПеременнойПараметровФормы}
         */
        boolean structureKeys(EObject scope, String variable, Expression creator, String fromForm,
            String structureType, int to)
        {
            return structureKeys(scope, variable, creator, fromForm, structureType, -1, to, variable);
        }

        /**
         * @param from место структуры: передачи раньше него — другой экземпляр ({@code ЛиВхождениеВЗапрещенномДиапазоне})
         * @return {@code true} — ключи найдены; иначе поиск продолжается, как при {@code Неопределено} в ИР
         */
        boolean structureKeys(EObject scope, String variable, Expression creator, String fromForm,
            String structureType, int from, int to, String formVariable)
        {
            return pass.timings == null ? collectStructureKeys(scope, variable, creator, fromForm, structureType, from, to, formVariable)
                : pass.timings.measure(ValidationPhase.STRUCTURE_KEY_USES,
                    () -> collectStructureKeys(scope, variable, creator, fromForm, structureType, from, to, formVariable));
        }

        private boolean collectStructureKeys(EObject scope, String variable, Expression creator, String fromForm,
            String structureType, int from, int to, String formVariable)
        {
            if (scope == null)
                return false;
            boolean formParameters = creator != null || !fromForm.isEmpty();
            Set<Form> forms = new HashSet<>();
            boolean formKeysComplete = true;
            for (EObject object : contents(scope, Invocation.class))
            {
                if (!(object instanceof Invocation invocation) || invocation.getMethodAccess() == null
                    || !FORM_OPEN_METHODS.contains(lower(invocation.getMethodAccess().getName()))
                    || invocation.getParams().size() < 2 || offsetOf(invocation) > to
                    || creator == null && offsetOf(invocation) < from)
                    continue;
                Expression passed = invocation.getParams().get(1);
                if (creator != null ? passed != creator : !matches(passed, formVariable))
                    continue;
                noteLiteralRestriction();
                String formName = literalText(invocation.getParams().get(0));
                Form form = formByName(formName);
                if (!formParameters)
                {
                    MdObject md = form != null ? mdOfForm(form) : null;
                    if (md != null)
                        addAll(mdFields(md));
                    full = form != null;
                    return true;
                }
                if (forms.add(form) && form != null)
                    formKeysComplete &= addFormParameters(form, formName);
            }
            if (!forms.isEmpty())
            {
                // Неизвестная форма может принимать другие параметры, которых в собранном списке нет.
                full = !forms.contains(null) && formKeysComplete;
                return true;
            }
            if (!in(structureType, STRUCTURE, "ФиксированнаяСтруктура")) //$NON-NLS-1$
                return false;
            for (EObject object : contents(scope, Invocation.class, SimpleStatement.class))
            {
                Expression owner = null;
                if (object instanceof Invocation invocation && !invocation.getParams().isEmpty()
                    && invocation.getMethodAccess() instanceof DynamicFeatureAccess access
                    && STRUCTURE_FILTER_METHODS.contains(lower(access.getName()))
                    && (creator != null ? invocation.getParams().get(0) == creator
                        : matches(invocation.getParams().get(0), variable)))
                    owner = access.getSource();
                else if (object instanceof SimpleStatement statement
                    && statement.getLeft() instanceof DynamicFeatureAccess left
                    && in(left.getName(), "ОтборСтрок", "RowFilter") //$NON-NLS-1$ //$NON-NLS-2$
                    && (creator != null ? statement.getRight() == creator : matches(statement.getRight(), variable)))
                    owner = left.getSource();
                if (owner == null || offsetOf(object) > to || creator == null && offsetOf(object) < from)
                    continue;
                noteLiteralRestriction();
                int before = values.size();
                List<TypeItem> ownerTypes = typesOf(owner);
                Map<String, List<TypeItem>> queryColumns = hasColumnProjection(ownerTypes) ? null
                    : BslQueryResultTypes.columnNamesOf(owner);
                boolean fromQuery = queryColumns != null;
                for (TypeItem item : ownerTypes)
                {
                    Type type = resolve(item);
                    String en = type != null ? nullToEmpty(type.getName()) : ""; //$NON-NLS-1$
                    if (en.isEmpty() || "Array".equals(en)) //$NON-NLS-1$
                        continue;
                    List<TypeItem> one = List.of(item);
                    // У табличной части нужны свойства строки; mdOf(type) возвращает её владельца.
                    if (hasTabularSection(one))
                    {
                        addAll(elementProperties(one));
                        continue;
                    }
                    // ИР: ТаблицаФормы — своя ветка (ТекущиеДанные), не зависящая от ветки «Структура»: свойства,
                    // добавленные таблице формы присваиваниями («ОтборСтрок»), ключами не являются.
                    if (hasType(one, "FormTable")) //$NON-NLS-1$
                    {
                        formAttributesSource();
                        addAll(properties(propertyTypes(one, "ТекущиеДанные"))); //$NON-NLS-1$
                        continue;
                    }
                    // Колонки выгрузки — из плана запроса. Свойства строки дерева («Родитель», «Строки»)
                    // именами колонок не являются.
                    if (fromQuery || isTableType(one))
                    {
                        if (!fromQuery)
                            addAll(columns(one));
                        continue;
                    }
                    if (hasType(one, "FormDataCollection", "FormDataStructureAndCollection")) //$NON-NLS-1$ //$NON-NLS-2$
                    {
                        // Отбор проверяет поля строки. У коллекции могут быть собственные свойства.
                        formAttributesSource();
                        ColumnComposition composition = columnComposition(one, owner);
                        boolean complete = composition.complete() && localFormSchema(owner).complete()
                            && !dynamicFormAttributes;
                        incompleteColumns |= !complete;
                        addAll(composition.names());
                        continue;
                    }
                    // ИР: метаданные типа — Структура (у структуры, выборки запроса и т. п.) → её ключи. В EDT —
                    // свойства, добавленные сверх платформенного типа, у типа с любым именем.
                    List<String> added = structureKeyNames(one);
                    if (!added.isEmpty())
                        addAll(added);
                    else if (mdOf(type) != null)
                        addAll(mdChildren(mdOf(type), en.contains("Manager") ? "dimensions" : "attributes")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                }
                if (fromQuery)
                    queryColumns.forEach(this::add);
                // В ИР первое место передачи решает: пусто — Неопределено, и поиск идёт дальше.
                // Полнота ключей отбора — та же, что у литерала колонки этой таблицы.
                if (isTableType(ownerTypes))
                {
                    ColumnComposition composition = columnComposition(ownerTypes, owner);
                    boolean closed = composition.complete()
                        && !hasUnknownMemberAdd(scopeOf(object), withoutSpaces(text(owner)), true, 0, 0);
                    if (closed && !fromQuery)
                        addAll(composition.names());
                    incompleteColumns |= !closed;
                }
                full = values.size() > before && !incompleteColumns;
                return values.size() > before;
            }
            return false;
        }

        /** Ключи структуры: её свойства без шаблонных свойств платформенного типа («ИмяКлюча»). */
        List<String> structureKeyNames(List<TypeItem> types)
        {
            return structureKeyNames(types, null);
        }

        private List<String> structureKeyNames(List<TypeItem> types, ValidationTimings timings)
        {
            List<String> names = new ArrayList<>();
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                if (timings == null)
                    observePropertyComposition(type);
                else
                    timings.measure(ValidationPhase.FORMAL_KEY_COMPOSITION, () ->
                    {
                        observePropertyComposition(type);
                        return null;
                    });
                ContextDef context = type == null ? null : type.getContextDef();
                if (context == null)
                    continue;
                if (timings == null)
                {
                    Set<String> platform = platformPropertyNames(type);
                    forEachStructureKeyProperty(type.getContextDef(), platform, null,
                        property -> addStructureKeyProperty(names, property, null));
                }
                else
                    timings.measure(ValidationPhase.FORMAL_KEY_PROPERTIES, () ->
                    {
                        collectCachedStructureKeyProperties(type, context, names, timings);
                        return null;
                    });
            }
            return names;
        }

        private void collectCachedStructureKeyProperties(Type type, ContextDef context, List<String> names,
            ValidationTimings timings)
        {
            String typeName = type.getName();
            timings.formalKeyContextVisits++;
            timings.formalKeyVisitedTypes.add(type);
            timings.formalKeyVisitedContexts.add(context);
            var byTypeName = pass.formalKeyProperties.computeIfAbsent(resource, key -> new IdentityHashMap<>())
                .computeIfAbsent(context, key -> new HashMap<>());
            List<Property> cached = timings.measure(ValidationPhase.FORMAL_KEY_CACHE_LOOKUP, () -> byTypeName.get(typeName));
            if (cached != null)
            {
                timings.formalKeyCacheReusedProperties += cached.size();
                timings.measureWithNestedTime(ValidationPhase.FORMAL_KEY_CACHE_HIT, () ->
                {
                    for (Property property : cached)
                        addStructureKeyProperty(names, property, timings);
                    return null;
                });
                return;
            }
            timings.measureWithNestedTime(ValidationPhase.FORMAL_KEY_CACHE_MISS, () ->
            {
                Set<String> platform = new HashSet<>();
                boolean platformResolved = timings.measure(ValidationPhase.FORMAL_KEY_PLATFORM_NAMES,
                    () -> collectPlatformPropertyNames(typeName, platform));
                ContextDef current = type.getContextDef();
                List<Property> properties = new ArrayList<>();
                forEachStructureKeyProperty(current, platform, timings, property ->
                {
                    properties.add(property);
                    addStructureKeyProperty(names, property, timings);
                });
                checkCanceled();
                if (platformResolved && current == context)
                    byTypeName.put(typeName, List.copyOf(properties));
                else
                    timings.formalKeyCacheUnstored++;
                return null;
            });
        }

        private void forEachStructureKeyProperty(ContextDef context, Set<String> platform, ValidationTimings timings,
            Consumer<Property> action)
        {
            var properties = timings == null ? context.allProperties()
                : timings.measure(ValidationPhase.FORMAL_KEY_PROPERTY_LIST, context::allProperties);
            for (Property property : properties)
            {
                if (timings != null)
                    timings.formalKeyProperties++;
                if (isPropertyNameTemplate(property))
                {
                    if (timings != null)
                        timings.formalKeyTemplates++;
                    continue;
                }
                boolean platformProperty = timings == null ? platformName(platform, property)
                    : timings.measure(ValidationPhase.FORMAL_KEY_PLATFORM_FILTER, () -> platformName(platform, property));
                if (platformProperty)
                {
                    if (timings != null)
                        timings.formalKeyPlatformProperties++;
                    continue;
                }
                action.accept(property);
            }
        }

        private void addStructureKeyProperty(List<String> names, Property property, ValidationTimings timings)
        {
            String name = dualName(property);
            if (timings == null)
            {
                addUnique(names, name);
                rememberProperty(property);
            }
            else
            {
                timings.measure(ValidationPhase.FORMAL_KEY_ADD_UNIQUE, () ->
                {
                    addUnique(names, name);
                    return null;
                });
                timings.measure(ValidationPhase.FORMAL_KEY_REMEMBER_PROPERTY, () ->
                {
                    rememberProperty(property, name, timings);
                    return null;
                });
            }
        }

        // ---- Типы ----

        List<TypeItem> typesOf(Expression expression)
        {
            if (capabilityWork != null)
                return expression == null ? List.of()
                    : expression.getTypes().stream().filter(type -> type != null && !type.eIsProxy()).toList();
            return pass.timings == null ? computeExpressionTypes(expression)
                : pass.timings.measure(ValidationPhase.EXPRESSION_TYPES, () -> computeExpressionTypes(expression));
        }

        private List<TypeItem> computeExpressionTypes(Expression expression)
        {
            checkCanceled();
            if (expression == null)
                return List.of();
            if (argumentBindings != null && expression instanceof StaticFeatureAccess access)
            {
                for (FeatureEntry entry : access.getFeatureEntries())
                    if (entry != null && entry.getFeature() instanceof FormalParam parameter)
                    {
                        List<TypeItem> types = actualArgumentTypes(parameter);
                        if (types != null)
                            return types;
                    }
                // Общая исходная модель метода может ещё не иметь рассчитанных FeatureEntries.
                // Неквалифицированный параметр разрешается в его собственном методе, а не в модуле вызова.
                Method owner = methodOf(access);
                if (owner != null && access.getName() != null)
                    for (FormalParam parameter : owner.getFormalParams())
                        if (access.getName().equalsIgnoreCase(parameter.getName()))
                        {
                            List<TypeItem> types = actualArgumentTypes(parameter);
                            if (types != null)
                                return types;
                        }
            }
            Method method = EcoreUtil2.getContainerOfType(expression, Method.class);
            if (expression.eResource() instanceof BslResource bsl && (bsl.isLinkedBatch() || bsl.getContextHolder() != null))
            {
                if (pass.timings == null)
                {
                    try
                    {
                        return new ArrayList<>(BslStructureInsertCommentTypes.editorExpressionTypes(expression));
                    }
                    catch (BslStructureInsertCommentTypes.ExpressionTypesPending busy)
                    {
                        pendingExpressionTypes++;
                        return List.of();
                    }
                }
                return new ArrayList<>(pass.timings.measure(ValidationPhase.REFINED_TYPES,
                    () -> BslStructureInsertCommentTypes.expressionTypes(expression, memberValidationEnvironments(expression),
                        canceled == null ? () -> Thread.currentThread().isInterrupted() : canceled)));
            }
            // Общая модель вызываемого модуля не связана: у локальной переменной нет FeatureEntries,
            // и штатный вычислитель её не знает. Как в ИР — типы правых частей её присваиваний выше по методу.
            if (expression instanceof StaticFeatureAccess access && access.getFeatureEntries().isEmpty()
                && method != null && access.getName() != null)
            {
                List<TypeItem> assigned = assignedTypes(method, access);
                if (!assigned.isEmpty())
                    return assigned;
            }
            if (expression instanceof StaticFeatureAccess access)
                for (FeatureEntry entry : access.getFeatureEntries())
                    if (entry != null && entry.getFeature() instanceof Variable variable)
                    {
                        List<TypeItem> types = variableTypesAt(variable, endOf(expression));
                        if (!types.isEmpty())
                            return types;
                    }
            if (!expression.getTypes().isEmpty())
                return new ArrayList<>(expression.getTypes());
            return List.of();
        }

        /** Присваивания, правые части которых сейчас считаются: {@code Данные = Данные + 1} не зацикливает. */
        private final Set<SimpleStatement> assigning = Collections.newSetFromMap(new IdentityHashMap<>());

        /** Типы правых частей присваиваний {@code access} выше него в {@code method}. */
        private List<TypeItem> assignedTypes(Method method, StaticFeatureAccess access)
        {
            int at = offsetOf(access);
            List<TypeItem> result = new ArrayList<>();
            for (EObject object : contents(method, SimpleStatement.class))
            {
                if (!(object instanceof SimpleStatement statement)
                    || !(statement.getLeft() instanceof StaticFeatureAccess left) || left == access
                    || !access.getName().equalsIgnoreCase(left.getName()) || statement.getRight() == null
                    || offsetOf(statement) >= at || !assigning.add(statement))
                    continue;
                try
                {
                    for (TypeItem item : typesOf(statement.getRight()))
                        if (!result.contains(item))
                            result.add(item);
                }
                finally
                {
                    assigning.remove(statement);
                }
            }
            return result;
        }

        List<TypeItem> variableTypesAt(Variable variable, int offset)
        {
            return pass.timings == null ? computeVariableTypes(variable, offset)
                : pass.timings.measure(ValidationPhase.VARIABLE_TYPES, () -> computeVariableTypes(variable, offset));
        }

        private List<TypeItem> computeVariableTypes(Variable variable, int offset)
        {
            Method method = EcoreUtil2.getContainerOfType(variable, Method.class);
            Environments environments = method != null ? method.environments()
                : module != null ? module.environments() : null;
            if (environments == null || offset < 0)
                return List.of();
            try
            {
                return new ArrayList<>(TypeSystemUtil.getVariableTypesAtOffset(variable, offset, environments));
            }
            catch (RuntimeException e)
            {
                return List.of();
            }
        }

        private List<TypeItem> actualArgumentTypes(FormalParam parameter)
        {
            for (ArgumentBindings frame = argumentBindings; frame != null; frame = frame.caller())
            {
                ArgumentBinding binding = frame.arguments().get(parameter);
                if (binding == null)
                    continue;
                if (binding.types == null)
                {
                    // Фактическое выражение вычисляется с привязками вызывающего метода.
                    ArgumentBindings current = argumentBindings;
                    argumentBindings = frame.caller();
                    try
                    {
                        binding.types = typesOf(binding.actual);
                    }
                    finally
                    {
                        argumentBindings = current;
                    }
                }
                if (!binding.types.isEmpty())
                    return binding.types;
            }
            return null;
        }

        List<TypeItem> typesAtParameter(FormalParam parameter)
        {
            List<TypeItem> types = actualArgumentTypes(parameter);
            return types != null ? types : variableTypesAt(parameter, endOf(parameter));
        }

        /** Типы результата вызова (у вызова EDT кладёт их в сам узел). */
        List<TypeItem> returnTypes(EObject call)
        {
            return call instanceof Expression expression ? typesOf(expression) : List.of();
        }

        Type resolve(TypeItem item)
        {
            return pass.timings == null ? resolveTypeItem(item)
                : pass.timings.measure(ValidationPhase.TYPE_RESOLUTION, () -> resolveTypeItem(item));
        }

        private Type resolveTypeItem(TypeItem item)
        {
            if (item == null)
                return null;
            EObject resolved = item;
            if (item.eIsProxy())
                resolved = pass.timings == null ? EcoreUtil.resolve(item, resource)
                    : pass.timings.measure(ValidationPhase.TYPE_PROXY, () -> EcoreUtil.resolve(item, resource));
            return resolved instanceof Type type && !type.eIsProxy() ? type : null;
        }

        boolean hasType(List<TypeItem> types, String... englishNames)
        {
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                if (type != null && type.getName() != null)
                    for (String name : englishNames)
                        if (type.getName().equals(name) || type.getName().startsWith(name + ".")) //$NON-NLS-1$
                            return true;
            }
            return false;
        }

        List<TypeItem> withType(List<TypeItem> types, String englishName)
        {
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem item : types)
                if (hasType(List.of(item), englishName))
                    result.add(item);
            return result;
        }

        boolean isTableType(List<TypeItem> types)
        {
            // Строки — как их таблица: в ИР у строки в метаданных лежит сама таблица.
            return hasType(types, "ValueTable", "ValueTree", "ValueTreeRowCollection", "QueryResult", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                "ValueTableRow", "ValueTreeRow"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        boolean hasTabularSection(List<TypeItem> types)
        {
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                if (type != null && type.getName() != null && type.getName().contains("TabularSection")) //$NON-NLS-1$
                    return true;
            }
            return false;
        }

        boolean hasFormType(List<TypeItem> types)
        {
            return hasType(types, "ClientApplicationForm", "ManagedForm", "Form"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        /** {@code Найти(ТипКонтекста, "Объект.") > 0}: объект, а не менеджер или ссылка. */
        boolean isObjectType(List<TypeItem> types)
        {
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                String name = type != null ? nullToEmpty(type.getName()) : ""; //$NON-NLS-1$
                int dot = name.indexOf('.');
                if (dot > 0 && name.substring(0, dot).endsWith("Object")) //$NON-NLS-1$
                    return true;
            }
            return false;
        }

        String typeName(TypeItem item)
        {
            if (item == null)
                return ""; //$NON-NLS-1$
            String name = item.getNameRu() != null && !item.getNameRu().isEmpty()
                ? item.getNameRu() : item.getName();
            return name != null ? SmartContentAssistProcessor.localizeAssistTypeSegment(name) : ""; //$NON-NLS-1$
        }

        String firstTypeName(List<TypeItem> types)
        {
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                if (type != null)
                    return typeName(type);
            }
            return ""; //$NON-NLS-1$
        }

        List<String> typeNames(List<TypeItem> types)
        {
            List<String> names = new ArrayList<>();
            if (types != null)
                for (TypeItem item : types)
                {
                    Type type = resolve(item);
                    if (type != null)
                        names.add(typeName(type));
                }
            return names;
        }

        /** Неполнота проверяется до отсева платформенных свойств и до обращения к кэшу колонок. */
        void observePropertyComposition(Type type)
        {
            incompleteProperties |= DynamicFeatureAccessComputerHook.hasIncompletePropertyComposition(type, module);
        }

        /** Свойства контекста типов ({@code ТаблицаСловИзСтруктурыТипа} со словами-свойствами). */
        List<String> properties(List<TypeItem> types)
        {
            List<String> names = new ArrayList<>();
            // Неспециализированный элемент формы: члены всех расширений его вида
            for (TypeItem item : FormItemTypes.expand(types))
            {
                Type type = resolve(item);
                observePropertyComposition(type);
                ContextDef def = type != null ? type.getContextDef() : null;
                if (def != null)
                    for (Property property : def.allProperties())
                    {
                        // Шаблон платформы описывает произвольное имя, а не реальное свойство.
                        if (isPropertyNameTemplate(property))
                        {
                            incompleteProperties = true;
                            continue;
                        }
                        addUnique(names, dualName(property));
                        rememberProperty(property);
                    }
            }
            return names;
        }

        List<TypeItem> propertyTypes(List<TypeItem> owners, String name)
        {
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem owner : FormItemTypes.expand(owners))
            {
                Type type = resolve(owner);
                ContextDef def = type != null ? type.getContextDef() : null;
                if (def != null)
                    for (Property property : def.allProperties())
                        if (name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(property.getNameRu()))
                            result.addAll(property.getTypes());
            }
            return result;
        }

        /** Свойства типа по пути {@code мРодительскийКонтекст} («Контрагент.» — свойства контрагента). */
        List<String> propertiesAtPath(List<TypeItem> types, String path)
        {
            List<TypeItem> current = types;
            if (!path.isEmpty())
                for (String segment : path.split("\\.")) //$NON-NLS-1$
                    current = propertyTypes(current, segment.trim());
            return properties(current);
        }

        List<TypeItem> elementTypes(List<TypeItem> owners)
        {
            List<TypeItem> result = new ArrayList<>();
            for (TypeItem owner : owners)
            {
                Type type = resolve(owner);
                TypeContainer elements = type != null ? type.getCollectionElementTypes() : null;
                if (elements != null)
                    result.addAll(elements.allTypes());
            }
            return result;
        }

        List<String> elementProperties(List<TypeItem> owners)
        {
            return properties(elementTypes(owners));
        }

        private record FormSchema(boolean complete, CompositionSource source)
        {
            private static final FormSchema UNRESOLVED = new FormSchema(false, null);
        }

        private DynamicFeatureAccessComputerHook.PropertyComposition dynamicPropertyModel(
            List<? extends TypeItem> alternatives, EObject context, Set<TypeItem> active, FormSchema formSchema)
        {
            Set<String> names = new LinkedHashSet<>();
            Set<String> aliases = new LinkedHashSet<>();
            boolean applicable = false;
            boolean complete = true;
            CompositionSource source = null;
            for (TypeItem item : alternatives)
            {
                checkCanceled();
                var composition = dynamicPropertyModel(item, context, active, formSchema);
                complete &= composition != null && composition.complete();
                if (composition != null)
                {
                    applicable = true;
                    names.addAll(composition.names());
                    aliases.addAll(composition.aliases());
                    if (source == null)
                        source = composition.incompleteSource();
                }
            }
            return applicable ? new DynamicFeatureAccessComputerHook.PropertyComposition(List.copyOf(names), complete,
                false, List.copyOf(aliases), null, source) : null;
        }

        private DynamicFeatureAccessComputerHook.PropertyComposition dynamicPropertyModel(
            TypeItem item, EObject context, Set<TypeItem> active, FormSchema formSchema)
        {
            if (!(ForeignModuleModel.resolveForHint(item, resource) instanceof TypeItem resolved)
                || resolved.eIsProxy() || !active.add(resolved))
                return null;
            try
            {
                if (resolved instanceof TypeSet set)
                    return dynamicPropertyModel(set.types(context), context, active, formSchema);
                if (!(resolved instanceof Type type) || isScalarPropertyType(type)
                    || DynamicFeatureAccessComputerHook.isFixedMetadataPropertyType(type))
                    return null;
                Type queryColumns = BslQueryResultTypes.queryResultColumnCollection(type);
                if (queryColumns != null)
                    return describeQueryMembers(List.of(queryColumns));

                TypeContainer elements = collectionElements(type);
                var nested = elements == null ? null
                    : dynamicPropertyModel(elements.allTypes(), context, active, formSchema);
                var direct = dynamicOwnerProperties(type, context, formSchema);
                if (direct == null)
                    return nested;
                if (nested == null)
                    return direct;
                Set<String> names = new LinkedHashSet<>(direct.names());
                names.addAll(nested.names());
                Set<String> aliases = new LinkedHashSet<>(direct.aliases());
                aliases.addAll(nested.aliases());
                var source = direct.incompleteSource() == null ? nested.incompleteSource() : direct.incompleteSource();
                return new DynamicFeatureAccessComputerHook.PropertyComposition(List.copyOf(names),
                    direct.complete() && nested.complete(), false, List.copyOf(aliases), null, source);
            }
            finally
            {
                active.remove(resolved);
            }
        }

        private DynamicFeatureAccessComputerHook.PropertyComposition dynamicOwnerProperties(Type type, EObject context,
            FormSchema formSchema)
        {
            var computer = resource.getResourceServiceProvider().get(DynamicFeatureAccessComputer.class);
            ContextDef definition = type.getContextDef();
            Collection<Property> properties = computer != null
                ? computer.getAllProperties(List.of(type), resource).stream().flatMap(pair -> pair.getFirst().stream()).toList()
                : definition == null ? List.of() : definition.allProperties();
            boolean formData = DynamicFeatureAccessComputerHook.isExtensibleFormData(type.getName());
            boolean fixedFormSchema = formData && formSchema.complete() && definition != null && !definition.eIsProxy()
                && !EcoreUtil.getURI(type).isPlatformPlugin() && properties.stream().noneMatch(Property::eIsProxy);
            boolean explicitSchema = BslQueryResultTypes.hasCompleteQueryParameters(type)
                || BslTemplateTypes.hasCompleteSpreadsheetCollection(type);
            boolean runtimeOwner = DynamicFeatureAccessComputerHook.isRuntimePropertyModelOwner(type, context);
            boolean open = explicitSchema || runtimeOwner
                || definition != null && definition.allProperties().stream().anyMatch(BslLiteralValues::isPropertyNameTemplate);
            List<String> names = new ArrayList<>();
            List<String> aliases = new ArrayList<>();
            Set<String> platform = open ? platformPropertyNames(type) : Set.of();
            for (Property property : properties)
            {
                if (property.eIsProxy() || isPropertyNameTemplate(property) || platformName(platform, property))
                    continue;
                addUnique(aliases, property.getName());
                addUnique(aliases, property.getNameRu());
                if (BslFormDynamicNames.isFormValueType(type.getName())
                    && (BslFormDynamicNames.currentFormName(property.getName())
                        || BslFormDynamicNames.currentFormName(property.getNameRu())))
                    continue;
                if (property instanceof DerivedProperty derived)
                {
                    EObject source = derived.getSource();
                    if (isMetadataObjectSource(source) || source instanceof AbstractFormAttribute
                        || source instanceof FormAttributeColumn || source instanceof FormItem || source instanceof FormCommand)
                    {
                        if (runtimeOwner)
                            addUnique(names, dualName(property));
                        continue;
                    }
                    if (isBslPropertySource(source) || source != null && open && !EcoreUtil.getURI(source).isPlatformPlugin())
                    {
                        addUnique(names, dualName(property));
                        continue;
                    }
                }
                if (fixedFormSchema || explicitSchema || open && !EcoreUtil.getURI(property).isPlatformPlugin()
                    && (!platform.isEmpty() || property instanceof DerivedProperty && property.eContainer() == null))
                    addUnique(names, dualName(property));
            }
            if (names.isEmpty() && !open)
                return null;
            boolean complete = definition != null
                && (fixedFormSchema || DynamicFeatureAccessComputerHook.isRuntimePropertyModelComplete(type, context));
            return new DynamicFeatureAccessComputerHook.PropertyComposition(List.copyOf(names), complete, false,
                List.copyOf(aliases), null, formData && !complete ? formSchema.source() : null);
        }

        private FormSchema localFormSchema(EObject object)
        {
            Form form = moduleForm();
            var parse = resource.getParseResult();
            if (form == null || form.eIsProxy() || parse == null || BslSyntaxErrors.hasErrors(parse))
                return FormSchema.UNRESOLVED;
            var members = new BslFormDynamicNames.FormMembers(form);
            if (!members.hasDeclaredAttributeRoot(object, null))
                return FormSchema.UNRESOLVED;
            var composition = formMemberComposition(form, FormMemberCollection.ATTRIBUTES);
            return new FormSchema(composition.complete(), composition.incompleteSource());
        }

        private FormSchema externalFormSchema(EObject object, Expression expression, Expression proposalOwner)
        {
            Expression receiver = proposalOwner;
            Form form = receiver == null ? null : BslFormDynamicNames.concreteForm(typesOf(receiver));
            List<Property> attributes = object instanceof Property property ? List.of(property) : List.of();
            if (form == null)
            {
                var target = externalFormAttribute(receiver == null ? expression : receiver, this::typesOf);
                if (target != null)
                {
                    form = target.form();
                    receiver = target.attribute().getSource();
                    attributes = BslStructureInsertCommentTypes.editorPropertyResolution(target.attribute()).properties();
                    if (attributes.isEmpty())
                    {
                        var entries = target.attribute().getFeatureEntries();
                        if (entries.stream().allMatch(entry -> entry.getFeature() instanceof Property property && !property.eIsProxy()))
                            attributes = entries.stream().map(entry -> (Property)entry.getFeature()).toList();
                    }
                }
            }
            if (form == null || form == moduleForm() || attributes.isEmpty())
                return FormSchema.UNRESOLVED;
            var members = new BslFormDynamicNames.FormMembers(form);
            if (!attributes.stream().allMatch(property -> members.hasDeclaredAttributeRoot(property, null)))
                return FormSchema.UNRESOLVED;
            var composition = formMemberComposition(form, FormMemberCollection.ATTRIBUTES);
            return new FormSchema(composition.complete() && !hasArbitraryMemberReceiver(receiver, 0),
                composition.incompleteSource());
        }

        private Form formCollectionOwner(EObject object, Expression expression, Expression proposalOwner,
            FormMemberCollection collection)
        {
            if (expression instanceof DynamicFeatureAccess access
                && BslFormDynamicNames.collectionName(access.getName()) == collection)
                return BslFormDynamicNames.currentForm(access.getSource()) ? moduleForm()
                    : BslFormDynamicNames.concreteForm(typesOf(access.getSource()));
            if (BslFormDynamicNames.collection(expression, null) == collection)
                return moduleForm();
            if (expression == null && proposalOwner != null && object instanceof Property property
                && (BslFormDynamicNames.collectionName(property.getName()) == collection
                    || BslFormDynamicNames.collectionName(property.getNameRu()) == collection))
                return BslFormDynamicNames.currentForm(proposalOwner) ? moduleForm()
                    : BslFormDynamicNames.concreteForm(typesOf(proposalOwner));
            return null;
        }

        private Invocation formCollectionChangeByCaller(Form form, FormMemberCollection collection)
        {
            if (module == null || form == moduleForm())
                return null;
            for (EObject object : contents(module, Invocation.class))
                if (object instanceof Invocation invocation && invocation.getMethodAccess() instanceof DynamicFeatureAccess call)
                {
                    if (collection == FormMemberCollection.ATTRIBUTES && BslFormDynamicNames.changesAttributes(call)
                        && BslFormDynamicNames.concreteForm(typesOf(call.getSource())) == form)
                        return invocation;
                    if (BslFormDynamicNames.addsCollectionMember(call) && call.getSource() instanceof DynamicFeatureAccess receiver
                        && BslFormDynamicNames.collectionName(receiver.getName()) == collection
                        && BslFormDynamicNames.collectionType(typesOf(receiver)) == collection
                        && BslFormDynamicNames.concreteForm(typesOf(receiver.getSource())) == form)
                        return invocation;
                }
            return null;
        }

        private DynamicFeatureAccessComputerHook.PropertyComposition formMemberComposition(Form form, FormMemberCollection collection)
        {
            return pass.formMembers.computeIfAbsent(form, ignored -> new EnumMap<>(FormMemberCollection.class))
                .computeIfAbsent(collection, key -> {
                    var members = new BslFormDynamicNames.FormMembers(form);
                    boolean complete = hasCompleteFormMemberSchema(form, members, key);
                    var source = members.incompleteSource(key);
                    if (source == null)
                    {
                        var call = formCollectionChangeByCaller(form, key);
                        if (call != null)
                        {
                            complete = false;
                            source = CompositionSource.at(call);
                        }
                    }
                    if (key == FormMemberCollection.ATTRIBUTES && module != null)
                    {
                        var export = BslFormDynamicNames.formAttributeExport(module, this::formAnalysisCanceled);
                        if (export.hasAttributeChange())
                        {
                            complete = false;
                            if (source == null)
                                source = export.attributeChange();
                        }
                    }
                    List<String> names = key == FormMemberCollection.ATTRIBUTES ? members.attributeNames() : members.declaredNames(key);
                    return new DynamicFeatureAccessComputerHook.PropertyComposition(names, complete, false, List.of(),
                        null, source);
                });
        }

        private boolean hasCompleteFormMemberSchema(Form form, BslFormDynamicNames.FormMembers members,
            FormMemberCollection collection)
        {
            if (module == null)
                return false;
            Set<Form> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            boolean ready = true;
            for (Form current = form; current != null && !current.eIsProxy(); current = current.getBaseForm())
            {
                checkCanceled();
                if (!visited.add(current))
                    return false;
                EObject owner = current == moduleForm() ? module
                    : (EObject)current.eGet(MdClassPackage.Literals.ABSTRACT_FORM__MODULE, false);
                if (owner != null && owner.eIsProxy() && ForeignModuleModel.isBslResource(EcoreUtil.getURI(owner)))
                    owner = BslStructureInsertCommentTypes.formModuleForMemberDetails(owner, resource);
                var parse = owner instanceof Module && !owner.eIsProxy()
                    && owner.eResource() instanceof XtextResource formResource ? formResource.getParseResult() : null;
                if (parse == null || BslSyntaxErrors.hasErrors(parse))
                {
                    ready = false;
                    continue;
                }
                Module formModule = (Module)owner;
                members.observeAttributeModule(formModule, this::formAnalysisCanceled);
                if (collection != FormMemberCollection.ATTRIBUTES)
                {
                    var contents = formModule.eAllContents();
                    while (contents.hasNext())
                    {
                        checkCanceled();
                        if (contents.next() instanceof Invocation call)
                            members.observe(call, null);
                    }
                }
            }
            return ready && !members.suppressed() && members.isComplete(collection);
        }

        private boolean formAnalysisCanceled()
        {
            return canceled != null ? canceled.getAsBoolean() : Thread.currentThread().isInterrupted();
        }

        /** Колонки таблицы, дерева и коллекции данных формы, кроме общих свойств строки. */
        List<String> columns(List<TypeItem> tables)
        {
            List<String> names = new ArrayList<>();
            for (Property property : columnProperties(tables))
            {
                addUnique(names, dualName(property));
                rememberProperty(property);
            }
            return names;
        }

        private boolean hasColumnProjection(List<TypeItem> types)
        {
            return !types.isEmpty() && types.stream().map(this::resolve)
                .allMatch(type -> type != null && BslInvocationTypeRules.isComputedUnload(type));
        }

        /** Состав и его полнота имеют одинаковый источник у литерала и обращения к свойству строки. */
        ColumnComposition columnComposition(List<TypeItem> types, Expression source)
        {
            return columnCompositionAtOwner(types, columnListOwner(source));
        }

        private ColumnComposition columnCompositionAtOwner(List<TypeItem> types, Expression owner)
        {
            List<TypeItem> alternatives = withoutUndefined(types);
            return pass.timings == null ? computeColumnComposition(alternatives, owner)
                : pass.timings.measure(ValidationPhase.COMPLETENESS, () -> computeColumnComposition(alternatives, owner));
        }

        private boolean hasCompleteColumnProjection(Type type)
        {
            if (BslInvocationTypeRules.hasCompleteUnloadColumns(type))
                return true;
            Expression input = BslInvocationTypeRules.columnProjectionBoundSource(type);
            if (input == null)
                return false;
            if (columnBounds == null)
                columnBounds = new IdentityHashMap<>();
            Boolean complete = columnBounds.get(input);
            if (complete != null)
                return complete;
            // Состав после свёртки ограничен составом непосредственно перед ней.
            columnBounds.put(input, false);
            int pending = pendingExpressionTypes;
            List<TypeItem> types = withoutUndefined(typesOf(input));
            boolean bounded = !types.isEmpty() && types.stream().allMatch(BslLiteralValues::isColumnTable)
                && columnCompositionAtOwner(types, input).complete() && pending == pendingExpressionTypes;
            if (pending == pendingExpressionTypes)
                columnBounds.put(input, bounded);
            else
                columnBounds.remove(input);
            return bounded;
        }

        private ColumnComposition computeColumnComposition(List<TypeItem> types, Expression owner)
        {
            List<String> modelNames = columns(types);
            DocumentedColumns documented = documentedColumns(types, owner);
            var constructor = documented == null ? null : documented.location();
            if (documented != null && documented.open())
                return new ColumnComposition(modelNames, false, false, null, false, constructor,
                    traceColumnInsertions ? null : documented.source());
            var live = currentColumnDocumentation(types, owner, modelNames, documented);
            List<String> names = live == null ? modelNames : documented.documentedNames();
            var unknownMembers = expressionUnknownMembers(owner, true, 0, 0);
            var incompleteSource = unknownMembers == null ? null : unknownMembers.source();
            boolean unknown = unknownMembers != null || types.stream().map(this::resolve).anyMatch(type ->
                BslInvocationTypeRules.hasIncompleteUnloadColumns(type) && !hasCompleteColumnProjection(type))
                || types.stream().anyMatch(type -> type != null && "FormDataCollectionItem".equals(McoreUtil.getTypeName(type)) //$NON-NLS-1$
                    && !BslDocCommentTypeMerge.isDocumentedCollectionElement(resolve(type)))
                || hasArbitraryMemberReceiver(owner, 0);
            Boolean queryComplete = hasColumnProjection(types) ? null : BslQueryResultTypes.queryColumnsComplete(owner);
            boolean completeUnload = !types.isEmpty()
                && types.stream().map(this::resolve).allMatch(this::hasCompleteColumnProjection);
            boolean documentedRow = !completeUnload
                && types.stream().map(this::resolve).anyMatch(this::mayHaveOnlyDocumentedRowColumns);
            // У строки без колонок состав неизвестен даже при известном источнике таблицы.
            // Для самой таблицы отдельными источниками полноты остаются конструктор и план запроса.
            Expression constructed = owner instanceof IndexAccess index ? index.getSource() : owner;
            boolean declaredOpen = !completeUnload && (names.isEmpty() && types.stream().anyMatch(BslLiteralValues::isColumnRow)
                || (names.isEmpty() || documentedRow) && !Boolean.TRUE.equals(queryComplete)
                    && !rootedInValueTableConstructor(constructed));
            boolean queryOpen = Boolean.FALSE.equals(queryComplete);
            if (declaredOpen && !queryOpen && !unknown && !names.isEmpty()
                && types.stream().allMatch(type -> "ValueTableRow".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
            {
                Expression table = tableOfRow(owner, 0);
                List<TypeItem> tableTypes = table == null ? List.of() : withoutUndefined(typesOf(table));
                ColumnComposition origin = !tableTypes.isEmpty() && tableTypes.stream().allMatch(BslLiteralValues::isColumnTable)
                    ? columnCompositionAtOwner(tableTypes, table) : null;
                boolean knownFromTable = origin != null && origin.complete();
                var rowDocumentation = knownFromTable && origin.documentedColumns() != null
                    && types.stream().map(this::resolve).allMatch(this::mayHaveOnlyDocumentedRowColumns)
                    ? includingObsoleteColumns(origin.documentedColumns(), origin.names(), types, names) : null;
                boolean complete = knownFromTable && (rowDocumentation != null
                    || origin.names().size() == names.size()
                        && names.stream().allMatch(name -> origin.names().stream().anyMatch(name::equalsIgnoreCase)));
                if (complete)
                    return new ColumnComposition(rowDocumentation == null ? names : origin.names(), true, documentedRow,
                        rowDocumentation == null ? null : table, false,
                        rowDocumentation == null && constructor != null ? constructor : origin.constructor(), null,
                        rowDocumentation);
                if (origin != null)
                    incompleteSource = origin.incompleteSource();
            }
            if ((declaredOpen || unknown) && !queryOpen && !types.isEmpty()
                && types.stream().allMatch(type -> "ValueTreeRow".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
            {
                Expression tree = sourceTree(owner, false);
                TreeColumns cache = argumentBindings == null ? pass.treeColumns : null;
                ColumnComposition origin = cache == null || tree == null ? null : cache.compositions.get(tree);
                if (tree != null && origin == null)
                {
                    int pending = pendingExpressionTypes;
                    origin = columnCompositionAtOwner(typesOf(tree), tree);
                    if (cache != null && pending == pendingExpressionTypes)
                        cache.compositions.put(tree, origin);
                }
                List<String> originNames = origin == null ? List.of() : origin.names();
                boolean complete = origin != null && origin.complete()
                    && names.stream().allMatch(name -> originNames.stream().anyMatch(name::equalsIgnoreCase));
                if (complete)
                    return new ColumnComposition(origin.names(), true, documentedRow, tree, true, origin.constructor(), null);
                if (incompleteSource == null && origin != null && (!traceColumnInsertions || unknownMembers == null))
                    incompleteSource = origin.incompleteSource();
            }
            boolean complete = !unknown && !declaredOpen && !queryOpen;
            if (complete && constructor == null && owner instanceof StaticFeatureAccess access)
                constructor = incomingColumnDocumentation(access, names);
            return new ColumnComposition(names, complete, documentedRow, null, false, constructor,
                traceColumnInsertions && queryOpen ? null : incompleteSource, complete ? live : null);
        }

        private DynamicFeatureAccessComputerHook.DocumentedColumns currentColumnDocumentation(List<TypeItem> types,
            Expression owner, List<String> modelNames, DocumentedColumns documented)
        {
            if (documented == null || documented.location() == null || documented.documentedNames().isEmpty()
                || modelNames.isEmpty()
                || !types.stream().allMatch(type -> "ValueTable".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                return null;
            var current = new DynamicFeatureAccessComputerHook.DocumentedColumns(documented.location(),
                documented.documentedTypes(), Set.of(), documented.dependencies());
            var result = includingObsoleteColumns(current, documented.documentedNames(), types, modelNames);
            return result;
        }

        private DynamicFeatureAccessComputerHook.DocumentedColumns includingObsoleteColumns(
            DynamicFeatureAccessComputerHook.DocumentedColumns documentation, List<String> currentNames,
            List<TypeItem> types, List<String> modelNames)
        {
            Set<String> obsolete = new LinkedHashSet<>(documentation.obsolete());
            Set<String> current = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            current.addAll(currentNames);
            List<Property> properties = null;
            for (String name : modelNames)
            {
                if (current.contains(name))
                    continue;
                if (properties == null)
                    properties = columnProperties(types);
                var matching = properties.stream().filter(property -> name.equalsIgnoreCase(property.getName())
                    || name.equalsIgnoreCase(property.getNameRu())).toList();
                if (matching.isEmpty() || matching.stream().anyMatch(property -> !fromColumnDescription(property, documentation.source())))
                    return null;
                obsolete.add(lower(name));
                for (Property property : matching)
                {
                    if (property.getName() != null)
                        obsolete.add(lower(property.getName()));
                    if (property.getNameRu() != null)
                        obsolete.add(lower(property.getNameRu()));
                }
            }
            return new DynamicFeatureAccessComputerHook.DocumentedColumns(documentation.source(),
                documentation.types(), Set.copyOf(obsolete), documentation.dependencies());
        }

        private boolean fromColumnDescription(Property property, OpenConstructorLocation location)
        {
            if (!(property instanceof DerivedProperty derived)
                || !(derived.getSource() instanceof BslDerivedPropertySource source)
                || !location.matches(source, resource))
                return false;
            return columnOrigin(source) == BslStructureInsertCommentTypes.ColumnOrigins.Origin.DOCUMENTATION;
        }

        private OpenConstructorLocation incomingColumnDocumentation(StaticFeatureAccess access, List<String> names)
        {
            if (incomingColumns == null || !isSimpleName(access))
                return null;
            OpenConstructorLocation documentation = null;
            for (var entry : featureEntries(access))
            {
                if (!(entry.getFeature() instanceof FormalParam parameter))
                    return null;
                var incoming = incomingColumns.get(parameter);
                if (incoming == null || !incoming.matches(names) || incoming.documentation() == null
                    || documentation != null && !documentation.equals(incoming.documentation()))
                    return null;
                documentation = incoming.documentation();
            }
            return documentation;
        }

        private Expression tableOfRow(Expression row, int depth)
        {
            BslNodeLookup.checkCanceled();
            if (depth > MAX_UNKNOWN_ADD_DEPTH)
                return null;
            if (row instanceof StaticFeatureAccess access && isSimpleName(access))
            {
                EObject scope = scopeOf(access);
                if (scope == null)
                    return null;
                for (EObject parent = access.eContainer(); parent != null && parent != scope; parent = parent.eContainer())
                    if (parent instanceof ForEachStatement loop && matches(loop.getVariableAccess(), access.getName())
                        && loop.getCollection() != null && !EcoreUtil.isAncestor(loop.getCollection(), access))
                    {
                        var assignments = pass.literalAssignments.computeIfAbsent(scope, key -> literalAssignments(key, methodOf(access)));
                        var writes = assignments.writes().getOrDefault(lower(access.getName()), List.of());
                        return writes.stream().anyMatch(write -> EcoreUtil.isAncestor(loop, write))
                            ? null : rowCollectionTable(loop.getCollection());
                    }
                Expression value = assignedExpression(access, true);
                if (value != null && value.eContainer() instanceof SimpleStatement write
                    && BslDocCommentComputedTypes.replacesAssignmentType(write))
                    return null;
                return tableOfRow(value, depth + 1);
            }
            if (row instanceof IndexAccess index)
                return rowCollectionTable(index.getSource());
            if (row instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess member
                && in(member.getName(), "Add", "Insert", "Get", "Find", "Добавить", "Вставить", "Получить", "Найти"))
                return member.getSource();
            return null;
        }

        private Expression rowCollectionTable(Expression collection)
        {
            return collection instanceof Invocation call && call.getMethodAccess() instanceof DynamicFeatureAccess member
                && in(member.getName(), "FindRows", "НайтиСтроки") ? member.getSource() : collection; //$NON-NLS-1$ //$NON-NLS-2$
        }

        private DocumentedColumns documentedColumns(List<TypeItem> types, Expression owner)
        {
            if (owner == null || types.isEmpty())
                return null;
            OpenReturnKind kind;
            if (types.stream().allMatch(item -> in(McoreUtil.getTypeName(item), "ValueTable", "ValueTableRow")))
                kind = OpenReturnKind.VALUE_TABLE;
            else if (types.stream().allMatch(item -> in(McoreUtil.getTypeName(item), "ValueTree", "ValueTreeRow", "ValueTreeRowCollection")))
                kind = OpenReturnKind.VALUE_TREE;
            else
                return null;
            ColumnConstructor constructor = columnConstructor(owner, kind, 0);
            if (constructor == null && kind == OpenReturnKind.VALUE_TABLE)
                constructor = documentedTableParameter(owner, 0);
            if (constructor == null)
                return null;
            Method consumer = methodOf(owner);
            var read = pass.documentedColumnReturns.computeIfAbsent(constructor, target -> readDocumentedColumns(target, consumer));
            if (consumer != null)
                for (URI dependency : read.dependencies())
                    BslDocCommentComputedTypes.rememberSignatureLink(dependency, consumer);
            return read.columns();
        }

        private DocumentedColumnRead readDocumentedColumns(ColumnConstructor target, Method consumer)
        {
            Set<URI> dependencies = new LinkedHashSet<>();
            var documentation = columnDocumentation(target, consumer, dependencies);
            if (documentation == null)
                return new DocumentedColumnRead(null, Set.copyOf(dependencies));
            var type = target.kind().documentedType(documentation.comment(), target.path(), target.returnValue());
            var location = OpenConstructorLocation.of(documentation.methodUri(),
                documentation.methodName(), target.kind(), target.path(), target.returnValue(), type);
            if (type == null)
            {
                var locationOnly = target.owner() instanceof BslContextDefMethod && location != null
                    ? new DocumentedColumns(false, null, location, List.of(), Map.of(), Set.copyOf(dependencies)) : null;
                return new DocumentedColumnRead(locationOnly, Set.copyOf(dependencies));
            }
            boolean open = type.getFieldDefinitionExtension().stream().anyMatch(OpenReturnKind::isOpenField);
            Method source = open ? documentation.sourceMethod() : null;
            boolean canRefreshNames = target.returnValue() || target.path().size() == 1;
            List<String> documentedNames = canRefreshNames ? closedDocumentedColumnNames(type) : List.of();
            Map<String, List<String>> documentedTypes = new LinkedHashMap<>();
            if (!documentedNames.isEmpty())
                for (var field : type.getFieldDefinitionExtension())
                    documentedTypes.putIfAbsent(field.getName(), field.getTypeSections().stream()
                        .flatMap(section -> section.getTypeDefinitions().stream()).map(TypeSection.TypeDefinition::getTypeName)
                        .filter(Objects::nonNull).distinct().toList());
            Set<URI> sources = Set.copyOf(dependencies);
            var columns = new DocumentedColumns(open, source == null ? null : BslStructureInsertCommentTypes.openFieldSource(source, type),
                location, documentedNames, Collections.unmodifiableMap(documentedTypes), sources);
            return new DocumentedColumnRead(columns, sources);
        }

        private BslStructureInsertCommentTypes.ParameterDocumentation columnDocumentation(ColumnConstructor target,
            Method consumer, Set<URI> dependencies)
        {
            if (!target.returnValue())
            {
                if (!(target.owner() instanceof Method method))
                    return null;
                Module owner = EcoreUtil2.getContainerOfType(method, Module.class);
                return owner == null ? null
                    : BslStructureInsertCommentTypes.parameterDocumentation(method, owner, true, dependencies::add);
            }

            var documentation = columnReturnDocumentation(target, target.owner(), consumer);
            Set<URI> visited = new HashSet<>();
            while (documentation != null)
            {
                checkCanceled();
                URI methodUri = documentation.methodUri();
                if (methodUri != null)
                    dependencies.add(methodUri);
                EObject owner = documentation.owner();
                Method context = owner instanceof Method method ? method : consumer;
                var link = BslStructureInsertCommentTypes.returnDocumentationLink(documentation.comment(), context);
                if (link == null)
                    return documentation;
                if (methodUri == null || !visited.add(methodUri))
                    return null;
                Resource scope = owner.eResource();
                var services = scope == null || scope.getURI() == null ? null : IResourceServiceProvider.Registry.INSTANCE
                    .getResourceServiceProvider(scope.getURI());
                EObject linked = ParamHintHtmlModifier.ParameterSeeLinks.resolveIndexedTarget(link, owner, services);
                linked = ForeignModuleModel.resolveForHint(linked, scope == null ? resource : scope);
                var next = columnReturnDocumentation(target, linked, consumer);
                documentation = next;
            }
            return null;
        }

        private BslStructureInsertCommentTypes.ParameterDocumentation columnReturnDocumentation(ColumnConstructor target,
            EObject owner, Method consumer)
        {
            if (owner instanceof BslContextDefMethod exported && !exported.eIsProxy() && exported.isRetVal())
            {
                URI uri = columnReturnUri(exported);
                var comment = BslDocCommentComputedTypes.liveIndexedSignature(exported, consumer, true);
                if (comment == null)
                    comment = BslStructureInsertCommentTypes.indexedMethodDocumentation(exported, true);
                if (target.kind().documentedType(comment, target.path(), true) == null
                    && BslStructureInsertCommentTypes.returnDocumentationLink(comment, consumer) == null && uri != null)
                {
                    XtextResource ready = ForeignModuleModel.peek(uri, resource, false);
                    if (ready != null && uri.hasFragment() && ready.getEObject(uri.fragment()) instanceof Function source)
                        return columnReturnDocumentation(target, source, consumer);
                }
                return new BslStructureInsertCommentTypes.ParameterDocumentation(exported, comment, uri);
            }
            if (!(owner instanceof Function function) || function.eIsProxy())
                return null;
            Module module = EcoreUtil2.getContainerOfType(function, Module.class);
            return module == null ? null : new BslStructureInsertCommentTypes.ParameterDocumentation(function,
                BslStructureInsertCommentTypes.parseMethodComment(function, module, true), EcoreUtil.getURI(function));
        }

        private URI columnReturnUri(BslContextDefMethod method)
        {
            URI source = method.getSourceUri();
            if (source == null || !source.isRelative())
                return source;
            Resource context = method instanceof com._1c.g5.v8.dt.bsl.model.BslContextDefMockMethod mock
                && mock.getContext() != null ? mock.getContext().eResource() : method.eResource();
            return source.resolve(context == null ? resource.getURI() : context.getURI());
        }

        private ColumnConstructor documentedTableParameter(Expression expression, int depth)
        {
            checkCanceled();
            if (expression == null || depth > MAX_UNKNOWN_ADD_DEPTH)
                return null;
            if (expression instanceof DynamicFeatureAccess member)
            {
                Expression row = member.getSource();
                var rowTypes = withoutUndefined(typesOf(row));
                boolean columnRow = !rowTypes.isEmpty()
                    && rowTypes.stream().allMatch(type -> "ValueTableRow".equals(McoreUtil.getTypeName(type))); //$NON-NLS-1$
                boolean documentedContainer = isDocumentedColumnContainer(rowTypes);
                Expression parentExpression = columnRow ? tableOfRow(row, 0) : documentedContainer ? row : null;
                var parent = documentedTableParameter(parentExpression, depth + 1);
                return parent == null ? null : parent.field(member.getName());
            }
            if (expression instanceof StaticFeatureAccess access && isSimpleName(access))
            {
                Method method = methodOf(access);
                FormalParam parameter = method == null ? null : method.getFormalParams().stream()
                    .filter(formal -> access.getName().equalsIgnoreCase(formal.getName())).findFirst().orElse(null);
                boolean boundParameter = parameter != null
                    && featureEntries(access).stream().allMatch(entry -> entry != null && entry.getFeature() == parameter);
                if (boundParameter)
                {
                    var assignments = pass.literalAssignments.computeIfAbsent(method, key -> literalAssignments(key, method));
                    var writes = assignments.writes().getOrDefault(lower(access.getName()), List.of());
                    // Коллекция читается до входа в тело цикла. Присваивание из тела
                    // не меняет коллекцию, по которой этот цикл уже выполняется.
                    boolean readBeforeWrites = writes.isEmpty()
                        || access.eContainer() instanceof ForEachStatement loop && loop.getCollection() == access
                        && writes.stream().allMatch(write -> EcoreUtil.isAncestor(loop, write))
                        && literalBlocks(access, method).stream().noneMatch(block -> block.owner() instanceof LoopStatement)
                        && assignments.jumps().stream().noneMatch(GotoStatement.class::isInstance);
                    if (readBeforeWrites)
                        return new ColumnConstructor(method, OpenReturnKind.VALUE_TABLE, List.of(parameter.getName()), false);
                    return null;
                }
                Expression value = assignedExpression(access, true);
                if (method != null && value != null && value.eContainer() instanceof SimpleStatement write
                    && BslDocCommentComputedTypes.replacesAssignmentType(write))
                {
                    var target = pass.documentedAssignmentParameters.computeIfAbsent(write, assignment -> Optional.ofNullable(
                        BslStructureInsertCommentTypes.linkedAssignmentParameter(assignment, method,
                            BslStructureInsertCommentTypes.oldCommentFormat(module)))).orElse(null);
                    Method source = target == null ? null : EcoreUtil2.getContainerOfType(target, Method.class);
                    return source == null ? null
                        : new ColumnConstructor(source, OpenReturnKind.VALUE_TABLE, List.of(target.getName()), false);
                }
            }
            return documentedTableParameter(tableOfRow(expression, 0), depth + 1);
        }

        /** Идём только по значениям, которые сохраняют набор колонок исходной таблицы или дерева. */
        private ColumnConstructor columnConstructor(Expression expression, OpenReturnKind kind, int depth)
        {
            checkCanceled();
            if (expression == null || depth > MAX_UNKNOWN_ADD_DEPTH)
                return null;
            if (expression instanceof StaticFeatureAccess access && isSimpleName(access))
                return columnVariableConstructor(access, kind, depth);
            if (expression instanceof IndexAccess index)
            {
                Expression source = index.getSource();
                if (isColumnRowOrigin(source) || source instanceof Invocation)
                    return columnConstructor(columnListOwner(source), kind, depth + 1);
            }
            if (expression instanceof Invocation call)
            {
                Function function = BslStructureInsertCommentTypes.linkedColumnConstructor(call, memberValidationEnvironments(call));
                if (function != null)
                    return ColumnConstructor.returned(function, kind);
                if (call.getMethodAccess() instanceof DynamicFeatureAccess member
                    && in(member.getName(), "Add", "Insert", "Get", "Find", "FindRows",
                        "Добавить", "Вставить", "Получить", "Найти", "НайтиСтроки")
                    && isColumnRowOrigin(member.getSource()))
                    return columnConstructor(columnListOwner(member.getSource()), kind, depth + 1);
                return call.getMethodAccess() instanceof DynamicFeatureAccess
                    ? ColumnConstructor.returned(resolvedCallTarget(call).exported(), kind) : null;
            }
            if (expression instanceof DynamicFeatureAccess member)
            {
                if (DynamicFeatureAccessComputerHook.isRowsPropertyName(member.getName()) && isColumnRowOrigin(member))
                    return columnConstructor(member.getSource(), kind, depth + 1);
                Function function = BslStructureInsertCommentTypes.linkedColumnConstructor(member, memberValidationEnvironments(member));
                if (function != null)
                    return ColumnConstructor.returned(function, kind);
                if (isDocumentedColumnContainer(withoutUndefined(typesOf(member.getSource()))))
                {
                    var parent = columnConstructor(member.getSource(), kind, depth + 1);
                    return parent == null ? null : parent.field(member.getName());
                }
            }
            return null;
        }

        private boolean isColumnRowOrigin(Expression source)
        {
            List<TypeItem> types = typesOf(source);
            return !types.isEmpty() && types.stream().allMatch(type -> in(McoreUtil.getTypeName(type),
                "ValueTable", "ValueTreeRowCollection"));
        }

        private boolean isDocumentedColumnContainer(List<TypeItem> types)
        {
            return !types.isEmpty() && types.stream().allMatch(type ->
                in(McoreUtil.getTypeName(type), "Structure", "FixedStructure", "KeyAndValue")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        }

        private ColumnConstructor columnVariableConstructor(StaticFeatureAccess access, OpenReturnKind kind, int depth)
        {
            Method method = methodOf(access);
            EObject scope = scopeOf(access);
            if (scope == null)
                return null;
            var assignments = pass.literalAssignments.computeIfAbsent(scope, key -> literalAssignments(key, method));
            var writes = assignments.writes().getOrDefault(lower(access.getName()), List.of());
            for (EObject parent = access.eContainer(); parent != null && parent != scope; parent = parent.eContainer())
                if (parent instanceof ForEachStatement loop && matches(loop.getVariableAccess(), access.getName())
                    && loop.getCollection() != null && !EcoreUtil.isAncestor(loop.getCollection(), access))
                {
                    if (!isColumnRowOrigin(loop.getCollection())
                        || writes.stream().anyMatch(write -> EcoreUtil.isAncestor(loop, write)))
                        return null;
                    return columnConstructor(columnListOwner(loop.getCollection()), kind, depth + 1);
                }

            Expression assigned = assignedExpression(access, true);
            if (assigned != null)
            {
                if (assigned.eContainer() instanceof SimpleStatement write && write.getRight() == assigned
                    && BslDocCommentComputedTypes.replacesAssignmentType(write))
                    return ColumnConstructor.returned(
                        BslStructureInsertCommentTypes.linkedColumnConstructor(write, memberValidationEnvironments(access)), kind);
                return columnConstructor(assigned, kind, depth + 1);
            }

            if (!writes.isEmpty())
                return null;
            var entries = featureEntries(access);
            EObject source = entries.size() == 1 && entries.get(0).getFeature() instanceof FormalParam parameter
                ? parameter : access;
            return ColumnConstructor.returned(
                BslStructureInsertCommentTypes.linkedColumnConstructor(source, memberValidationEnvironments(access)), kind);
        }

        /** Источник внутри функции может быть её параметром, который подставляется на месте вызова. */
        private record TreeSource(EObject origin, boolean rowsParameter) {}

        private record TreeSourceLookup(Expression expression, boolean rows, int depth, boolean checkTreeType) {}

        private static final class TreeColumns
        {
            private final Map<TreeSourceLookup, Optional<TreeSource>> sources = new HashMap<>();
            private final Map<Expression, ColumnComposition> compositions = new IdentityHashMap<>();
        }

        private static final int MAX_TREE_SOURCE_DEPTH = 48;

        private Expression sourceTree(Expression expression, boolean rows)
        {
            TreeSource source = rows ? treeSource(expression, true, 0) : treeOfRowOrTree(expression, 0);
            return source != null && source.origin() instanceof Expression tree ? tree : null;
        }

        private TreeSource treeOfRowOrTree(Expression expression, int depth)
        {
            return treeSource(expression, false, depth, true);
        }

        private TreeSource findTreeOfRowOrTree(Expression expression, int depth)
        {
            List<TypeItem> types = typesOf(expression);
            if (!types.isEmpty() && types.stream().allMatch(type -> "ValueTree".equals(McoreUtil.getTypeName(type)))) //$NON-NLS-1$
                return new TreeSource(expression, false);
            return treeSource(expression, false, depth);
        }

        private TreeSource treeSource(Expression expression, boolean rows, int depth)
        {
            return treeSource(expression, rows, depth, false);
        }

        private TreeSource treeSource(Expression expression, boolean rows, int depth, boolean checkTreeType)
        {
            checkCanceled();
            if (expression == null || !checkTreeType && depth > MAX_TREE_SOURCE_DEPTH)
                return null;
            TreeColumns cache = argumentBindings == null ? pass.treeColumns : null;
            if (cache == null)
                return checkTreeType ? findTreeOfRowOrTree(expression, depth) : findTreeSource(expression, rows, depth);
            var key = new TreeSourceLookup(expression, rows, depth, checkTreeType);
            Optional<TreeSource> cached = cache.sources.get(key);
            if (cached != null)
                return cached.orElse(null);
            int pending = pendingExpressionTypes;
            TreeSource source = checkTreeType ? findTreeOfRowOrTree(expression, depth) : findTreeSource(expression, rows, depth);
            if (pending == pendingExpressionTypes)
                cache.sources.put(key, Optional.ofNullable(source));
            return source;
        }

        private TreeSource findTreeSource(Expression expression, boolean rows, int depth)
        {
            if (expression instanceof StaticFeatureAccess access && isSimpleName(access))
                return treeSourceOfVariable(access, rows, depth);
            if (expression instanceof DynamicFeatureAccess property)
            {
                if (rows && DynamicFeatureAccessComputerHook.isRowsPropertyName(property.getName()))
                    return treeOfRowOrTree(property.getSource(), depth + 1);
                if (!rows && in(property.getName(), "Родитель", "Parent")) //$NON-NLS-1$ //$NON-NLS-2$
                    return treeSource(property.getSource(), false, depth + 1);
            }
            if (!rows && expression instanceof IndexAccess index)
                return treeSource(index.getSource(), true, depth + 1);
            if (expression instanceof Invocation call)
            {
                if (!rows && call.getMethodAccess() instanceof DynamicFeatureAccess member
                    && isTreeRowMethod(member))
                    return treeSource(member.getSource(), true, depth + 1);
                return treeSourceOfCall(call, rows, depth + 1);
            }
            return null;
        }

        private static boolean isTreeRowMethod(DynamicFeatureAccess member)
        {
            return in(member.getName(), "Добавить", "Add", "Вставить", "Insert", "Получить", "Get"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
        }

        private TreeSource treeSourceOfVariable(StaticFeatureAccess access, boolean rows, int depth)
        {
            Expression value = assignedExpression(access, true);
            EObject scope = scopeOf(access);
            if (value != null)
            {
                TreeSource source = treeSource(value, rows, depth + 1);
                return source != null && preservesTreeInCalls(scope, access.getName(), endOf(value), offsetOf(access), depth)
                    ? source : null;
            }
            for (FeatureEntry entry : featureEntries(access))
                if (entry.getFeature() instanceof FormalParam parameter && parameter.eContainer() == scope
                    && treeParameterWrites(parameter).stream().noneMatch(write -> offsetOf(write) < offsetOf(access))
                    && preservesTreeInCalls(scope, access.getName(), 0, offsetOf(access), depth))
                    return new TreeSource(parameter, rows);
            return null;
        }

        private TreeSource treeSourceOfCall(Invocation invocation, boolean rows, int depth)
        {
            if (!(invocation.getMethodAccess() instanceof StaticFeatureAccess))
                return null;
            Method callee = calleeOf(invocation);
            if (callee == null || callee.eResource() != resource)
                return null;
            TreeSource source = null;
            for (EObject object : contents(callee, ReturnStatement.class))
            {
                TreeSource branch = treeSource(((ReturnStatement)object).getExpression(), rows, depth + 1);
                if (branch == null || source != null && !source.equals(branch))
                    return null;
                source = branch;
            }
            if (source == null || !preservesTreeInMethod(callee, source, depth))
                return null;
            if (source.origin() instanceof FormalParam parameter)
            {
                int index = callee.getFormalParams().indexOf(parameter);
                return index >= 0 && index < invocation.getParams().size()
                    ? treeSource(invocation.getParams().get(index), source.rowsParameter(), depth + 1) : null;
            }
            return source;
        }

        /** Произвольный вызов в функции может изменить колонки дерева, на которое ссылаются строки. */
        private boolean preservesTreeInMethod(Method method, TreeSource source, int depth)
        {
            for (EObject object : contents(method, Invocation.class))
            {
                Invocation call = (Invocation)object;
                if (!(call.getMethodAccess() instanceof DynamicFeatureAccess member) || !isTreeRowMethod(member)
                    || !source.equals(treeSource(member.getSource(), true, depth + 1)))
                    return false;
            }
            return true;
        }

        private List<SimpleStatement> treeParameterWrites(FormalParam parameter)
        {
            Method callee = (Method)parameter.eContainer();
            return pass.literalAssignments.computeIfAbsent(callee, key -> literalAssignments(key, callee))
                .writes().getOrDefault(lower(parameter.getName()), List.of());
        }

        private boolean preservesTreeInCalls(EObject scope, String variable, int from, int to, int depth)
        {
            for (EObject object : contents(scope, Invocation.class))
            {
                Invocation call = (Invocation)object;
                if (offsetOf(call) < from || endOf(call) > to)
                    continue;
                for (int index = 0; index < call.getParams().size(); index++)
                    if (isSimpleName(call.getParams().get(index)) && matches(call.getParams().get(index), variable)
                        && !preservesTreeArgument(call, index, depth + 1))
                        return false;
            }
            return true;
        }

        private boolean preservesTreeArgument(Invocation call, int index, int depth)
        {
            if (depth > MAX_TREE_SOURCE_DEPTH)
                return false;
            CallTarget target = resolvedCallTarget(call);
            if (target.feature() instanceof com._1c.g5.v8.dt.mcore.Method)
                return !target.variants().isEmpty() && target.variants().stream()
                    .noneMatch(params -> index < params.size() && params.get(index).isOut());
            if (!(target.feature() instanceof Method callee) || callee.eResource() != resource
                || index >= callee.getFormalParams().size())
                return false;
            FormalParam parameter = callee.getFormalParams().get(index);
            TreeSource source = new TreeSource(parameter, true);
            return preservesTreeInMethod(callee, source, depth) && (parameter.isByValue()
                || treeParameterWrites(parameter).stream().allMatch(write ->
                    source.equals(treeSource(write.getRight(), true, depth + 1))));
        }

        /** Комментарий строки таблицы или дерева может перечислять только колонки исходной таблицы. */
        private boolean mayHaveOnlyDocumentedRowColumns(Type type)
        {
            if (type == null || !in(McoreUtil.getTypeName(type), "ValueTableRow", "ValueTreeRow")) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            List<Property> columns = columnProperties(List.of(type));
            return !columns.isEmpty() && columns.stream().allMatch(property -> property instanceof DerivedProperty derived
                && derived.getSource() instanceof BslDerivedPropertySource origin
                && columnOrigin(origin) != BslStructureInsertCommentTypes.ColumnOrigins.Origin.CODE);
        }

        private BslStructureInsertCommentTypes.ColumnOrigins.Origin columnOrigin(BslDerivedPropertySource source)
        {
            var unknown = BslStructureInsertCommentTypes.ColumnOrigins.Origin.UNKNOWN;
            if (source.getModuleUri() == null || source.getModuleUri().isEmpty() || resource.getURI() == null)
                return unknown;
            URI origin = URI.createURI(source.getModuleUri()).trimFragment();
            URI consumer = resource.getURI().trimFragment();
            if (origin.isRelative())
                origin = origin.resolve(consumer);
            var run = projectColumnOrigins(consumer);
            if (run != pass.columnOriginRun)
            {
                pass.columnOrigins.clear();
                pass.columnOriginRun = run;
            }
            var index = pass.columnOrigins.computeIfAbsent(origin, uri ->
            {
                boolean local = uri.equals(consumer);
                BslStructureInsertCommentTypes.ColumnOrigins known;
                if (local)
                    known = BslStructureInsertCommentTypes.ColumnOrigins.local(resource);
                else
                {
                    boolean savedModel = run != null || pass.projectValidation;
                    var file = savedModel ? ForeignModuleModel.fileOf(uri) : null;
                    String version = !savedModel ? BslModuleVersion.readySavedFile(uri)
                        : file == null ? null : BslModuleVersion.synchronizedFile(file);
                    known = BslStructureInsertCommentTypes.ColumnOrigins.read(savedColumnOrigins(uri, version, run));
                }
                if ("Module.bsl".equals(consumer.lastSegment()) && consumer.segmentCount() > 2
                    && "ВариантыОтчетов".equals(URI.decode(consumer.segment(consumer.segmentCount() - 2))))
                    Global.tempLog("bsl-column-origin-variants", "consumer=" + consumer + " origin=" + uri
                        + " method=" + source.getMethodName() + " offset=" + source.getLocalOffset()
                        + " projectValidation=" + pass.projectValidation + " frozen=" + (run != null) + " ready=" + (known != null)
                        + " firstOrigin=" + (known == null ? unknown : known.origin(source)));
                return Optional.ofNullable(known);
            }).orElse(null);
            return index == null ? unknown : index.origin(source);
        }

        /** Таблица, чьи колонки читает обращение к {@code Строки}, {@code Колонки} или {@code Индексы}. */
        Expression columnListOwner(Expression source)
        {
            while (source instanceof DynamicFeatureAccess access && access.getSource() != null
                && in(access.getName(), "Строки", "Rows", "Колонки", "Columns", "Индексы", "Indexes")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$ //$NON-NLS-6$
                source = access.getSource();
            return source;
        }

        /** Платформенный шаблон произвольной колонки, а не признак неполного списка. */
        private boolean isOpenColumnPlaceholder(Type row)
        {
            if (row == null || row.getName() == null || row.getContextDef() == null
                || !in(row.getName(), "ValueTableRow", "ValueTreeRow")) //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            boolean placeholder = false;
            for (Property property : row.getContextDef().allProperties())
            {
                if (!isMetadataDependentProperty(property))
                    continue;
                if (!"ColumnName".equals(property.getName())) //$NON-NLS-1$
                    return false;
                placeholder = true;
            }
            return placeholder;
        }

        private List<Property> columnProperties(List<TypeItem> tables)
        {
            List<Property> properties = new ArrayList<>();
            for (TypeItem item : tables)
            {
                Type table = resolve(item);
                if (table == null)
                    continue;
                List<TypeItem> rowTypes;
                if (isColumnRow(table))
                    rowTypes = List.of(table);
                else
                {
                    TypeContainer rows = collectionElements(table);
                    rowTypes = rows != null ? rows.allTypes() : List.of();
                }
                for (TypeItem rowItem : rowTypes)
                {
                    Type row = resolve(rowItem);
                    // «ИмяКолонки» есть у любой строки таблицы и дерева. Полноту списка задаёт
                    // отсутствие добавлений с неизвестным именем, а не этот шаблон.
                    // Для элемента формы полноту по документации определяет columnComposition.
                    if ((row == null || !"FormDataCollectionItem".equals(row.getName())) && !isOpenColumnPlaceholder(row)) //$NON-NLS-1$
                        observePropertyComposition(row);
                    if (row == null)
                        continue;
                    List<Property> known = pass.columnProperties.get(row);
                    if (known != null)
                    {
                        properties.addAll(known);
                        continue;
                    }
                    List<Property> calculated = new ArrayList<>();
                    // Колонки — свойства сверх свойств самой строки платформы («Родитель», «Строки» и т. п.).
                    Set<String> platform = platformPropertyNames(row);
                    if (row.getContextDef() != null)
                        for (Property property : row.getContextDef().allProperties())
                            if (!isPropertyNameTemplate(property) && !platformName(platform, property))
                            {
                                calculated.add(property);
                            }
                    checkCanceled();
                    pass.columnProperties.put(row, List.copyOf(calculated));
                    properties.addAll(calculated);
                }
            }
            checkCanceled();
            return properties;
        }

        /** Имена свойств платформенного типа с тем же именем, что у {@code type} (без колонок и ключей). */
        Set<String> platformPropertyNames(Type type)
        {
            Set<String> names = new HashSet<>();
            if (type != null)
                collectPlatformPropertyNames(type.getName(), names);
            return names;
        }

        private boolean collectPlatformPropertyNames(String typeName, Set<String> names)
        {
            if (typeName == null)
                return false;
            try
            {
                var provider = com._1c.g5.v8.dt.platform.IEObjectProvider.Registry.INSTANCE.get(
                    McorePackage.Literals.TYPE_ITEM, com._1c.g5.v8.dt.platform.version.Version.LATEST);
                EObject proxy = provider != null ? provider.getProxy(typeName) : null;
                EObject resolved = proxy != null && proxy.eIsProxy() ? EcoreUtil.resolve(proxy, resource) : proxy;
                // Тот же объект — это сам платформенный тип: добавленных свойств (колонок, ключей) у него
                // нет, все его свойства платформенные (у «Структура» — шаблонное «ИмяКлюча»).
                if (!(resolved instanceof Type platform) || platform.eIsProxy() || platform.getContextDef() == null)
                    return false;
                for (Property property : platform.getContextDef().allProperties())
                {
                    // Имя шаблона может быть именем реальной колонки, ключа или поля.
                    if (isPropertyNameTemplate(property))
                        continue;
                    names.add(lower(property.getName()));
                    names.add(lower(property.getNameRu()));
                }
                return true;
            }
            catch (RuntimeException e)
            {
                return false;
            }
        }

        private static boolean platformName(Set<String> platform, Property property)
        {
            return platform.contains(lower(property.getName())) || platform.contains(lower(property.getNameRu()));
        }

        // ---- Форма ----

        Form moduleForm()
        {
            return module != null && module.getOwner() instanceof Form form ? form : null;
        }

        /**
         * Реквизиты формы по пути {@code мРодительскийКонтекст} ({@code СписокРеквизитовУправляемойФормы}):
         * в корне — реквизиты формы, ниже — колонки реквизита-таблицы или свойства типа реквизита.
         */
        void addFormAttributes(Form form)
        {
            pathAware = true;
            if (form == null)
                return;
            if (form == moduleForm())
                formMemberCollection = FormMemberCollection.ATTRIBUTES;
            formAttributesSource();
            String path = parent.replaceAll("\\[[^\\]]*\\]", ""); //$NON-NLS-1$ //$NON-NLS-2$
            if (path.isEmpty())
            {
                for (FormAttribute attribute : form.getAttributes())
                    add(nameOf(attribute), attribute.getValueType());
                return;
            }
            String[] segments = path.split("\\."); //$NON-NLS-1$
            FormAttribute attribute = null;
            for (FormAttribute candidate : form.getAttributes())
                if (segments[0].trim().equalsIgnoreCase(nameOf(candidate)))
                    attribute = candidate;
            if (attribute == null)
                return;
            List<TypeItem> types = attribute.getValueType() != null
                ? new ArrayList<>(attribute.getValueType().getTypes()) : new ArrayList<>();
            List<? extends AbstractFormAttribute> columns = attribute.getColumns();
            for (int i = 1; i < segments.length; i++)
            {
                String segment = segments[i].trim();
                AbstractFormAttribute column = null;
                for (AbstractFormAttribute candidate : columns)
                    if (segment.equalsIgnoreCase(nameOf(candidate)))
                        column = candidate;
                columns = List.of();
                if (column != null)
                    types = column.getValueType() != null ? new ArrayList<>(column.getValueType().getTypes())
                        : new ArrayList<>();
                else
                    types = propertyTypes(types, segment);
            }
            if (!columns.isEmpty())
                for (AbstractFormAttribute column : columns)
                    add(nameOf(column), column.getValueType());
            addAll(properties(types));
            addAll(elementProperties(types));
        }

        void addFormItems(Form form)
        {
            if (form != null)
            {
                if (form == moduleForm())
                    formMemberCollection = FormMemberCollection.ELEMENTS;
                collectItems(form, values);
            }
        }

        private void collectItems(FormItemContainer container, Map<String, String> into)
        {
            for (FormItem item : container.getItems())
            {
                add(item.getName());
                if (item instanceof FormItemContainer nested)
                    collectItems(nested, into);
            }
        }

        /** Форма по имени из {@code ОткрытьФорму}: «Справочник.Х.ФормаОбъекта», «…Форма.Имя», «ОбщаяФорма.Имя». */
        Form formByName(String fullName)
        {
            BasicForm basic = basicFormByName(fullName);
            return basic != null ? formOf(basic) : null;
        }

        BasicForm basicFormByName(String fullName)
        {
            String[] parts = fullName.split("\\."); //$NON-NLS-1$
            if (parts.length < 2 || configuration() == null)
                return null;
            if (in(parts[0], "ОбщаяФорма", "CommonForm")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                for (var common : configuration().getCommonForms())
                    if (parts[1].equalsIgnoreCase(common.getName()))
                        return common;
                return null;
            }
            MdObject md = mdByKind(parts[0], parts[1]);
            if (md == null || parts.length < 3)
                return null;
            if (parts.length > 3 && in(parts[2], "Форма", "Form")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                for (Object child : list(md, "forms")) //$NON-NLS-1$
                    if (child instanceof BasicForm basic && parts[3].equalsIgnoreCase(basic.getName()))
                        return basic;
                return null;
            }
            return roleForm(md, parts[2]);
        }

        /**
         * {@code СхемаКоллекцииПараметровФормы} из {@code ирПлатформа}: системные параметры формы, затем ожидаемые
         * в её коде. Системные — свойства {@code Параметры} контекста формы: туда EDT кладёт параметры формы вместе с
         * параметрами расширения ({@code Отбор}, {@code ТекущаяСтрока} у формы списка и т. п.).
         */
        boolean addFormParameters(Form form, String formName)
        {
            if (formParameterKey != null)
                for (FormParameter parameter : form.getParameters())
                    rememberFormParameterTarget(formName, nameOf(parameter), parameter);
            boolean fromContext = false;
            ContextDef context = form.getFormContext();
            Property parameters = formParametersProperty(context);
            if (parameters != null)
                for (TypeItem item : parameters.getTypes())
                {
                    Type type = resolve(item);
                    if (type != null && type.getContextDef() != null)
                        for (Property parameter : type.getContextDef().getProperties())
                        {
                            fromContext = true;
                            // Только типы: для этих свойств нет страниц документации платформы.
                            add(dualName(parameter), parameter.getTypes());
                        }
                }
            // Контекст формы ещё не выведен — собственные параметры из модели формы.
            if (!fromContext)
                for (FormParameter parameter : form.getParameters())
                    add(nameOf(parameter), parameter.getValueType());
            // Ожидаемые параметры читаются в ПриСозданииНаСервере и вызываемых им методах формы.
            Global.tempLog("bsl-form-parameter-module", "module=" + resource.getURI() + " form=" + formName
                + " projectValidation=" + pass.projectValidation + " event=read-reference"
                + " thread=" + Thread.currentThread().getName());
            // Form.getModule() разрешает ссылку через транзакцию БМ и может повторно запустить связывание BSL.
            EObject reference = (EObject)form.eGet(MdClassPackage.Literals.ABSTRACT_FORM__MODULE, false);
            if (reference == null)
                return true;
            if (!reference.eIsProxy())
                return reference instanceof Module resolved && collectFormParameterReads(resolved, context, formName);
            URI uri = EcoreUtil.getURI(reference).trimFragment();
            if (uri.isRelative() && form.eResource() != null && form.eResource().getURI() != null)
                uri = uri.resolve(form.eResource().getURI());
            if (validation && pass.projectValidation && REQUEST.get() == null && formParameterKey == null
                && pass.comparisonDependency == null && ForeignModuleModel.isBslResource(uri) && !uri.equals(resource.getURI()))
            {
                checkCanceled();
                var indexed = pass.indexedFormParameters.computeIfAbsent(uri,
                    dependency -> Optional.ofNullable(IndexedFormParameters.read(resource, dependency))).orElse(null);
                if (indexed != null && addIndexedFormParameterReads(indexed, context))
                    return indexed.complete();
            }
            Module formModule = formParameterModule(uri, formName);
            return formModule != null && collectFormParameterReads(formModule, context, formName);
        }

        private boolean addIndexedFormParameterReads(IndexedFormParameters indexed, ContextDef context)
        {
            List<String> names = new ArrayList<>();
            for (var entry : indexed.entries())
            {
                checkCanceled();
                if (entry.receiver())
                {
                    Property property = filledFormParameterProperty(entry.name(), context);
                    if (property == null)
                        return false;
                    names.addAll(properties(property.getTypes()));
                }
                else
                    names.add(entry.name());
            }
            addAll(names);
            return true;
        }

        private Module formParameterModule(URI uri, String formName)
        {
            Set<URI> missingCompletion = MISSING_COMPLETION_MODULES.get();
            boolean completion = REQUEST.get() != null;
            XtextResource model = null;
            if (ForeignModuleModel.isBslResource(uri))
            {
                if (uri.equals(resource.getURI()))
                    model = resource;
                else if (pass.comparisonDependency != null && uri.equals(pass.comparisonDependency.getURI()))
                    model = pass.comparisonDependency;
                else if (!completion && pass.comparisonDependency == null)
                    model = pass.cleanEditorDependency(uri);
                if (model == null)
                    model = ForeignModuleModel.peek(uri, resource, completion && missingCompletion == null);
                if (model == null && !completion && pass.projectValidation && pass.comparisonDependency == null)
                {
                    checkCanceled();
                    model = pass.projectValidationModules.computeIfAbsent(uri, dependency -> Optional.ofNullable(
                        ForeignModuleModel.prepareForProjectLiteralCheck(dependency, this::checkCanceled))).orElse(null);
                    checkCanceled();
                }
                if (model == null)
                {
                    if (missingCompletion != null)
                        missingCompletion.add(uri);
                    if (validation && !pass.projectValidation || pass.comparisonDependency != null)
                        pass.missingValidationModules.add(uri);
                }
            }
            EObject root = BslNodeLookup.rootAst(model);
            Global.tempLog("bsl-form-parameter-module", "module=" + resource.getURI() + " form=" + formName
                + " dependency=" + uri + " resolved=" + (root instanceof Module)
                + " thread=" + Thread.currentThread().getName());
            return root instanceof Module resolved ? resolved : null;
        }

        private record FormParameterScope(Method method, Set<FormalParam> collections) {}

        private record FormParameterCall(FormParameterScope caller, Invocation invocation) {}

        private record FormParameterRead(FormParameterScope scope, Expression key) {}

        private record FormParameterDemand(FormParameterScope scope, FormalParam parameter) {}

        /** Пустое имя обозначает приёмник ЗаполнитьЗначенияСвойств с типом из актуальной модели формы. */
        private record FormParameterExportEntry(String name, WeakReference<Expression> source) {}

        private record FormParameterExport(List<FormParameterExportEntry> entries, boolean complete) {}

        private boolean collectFormParameterReads(Module formModule, ContextDef context, String formName)
        {
            FormParameterExport export = formParameterExport(formModule, formName);
            for (FormParameterExportEntry entry : export.entries())
            {
                checkCanceled();
                Expression source = entry.source().get();
                if (entry.name().isEmpty())
                {
                    if (source != null)
                        addFilledFormParameters(source, context);
                }
                else
                {
                    add(entry.name());
                    if (source != null)
                        rememberFormParameterTarget(formName, entry.name(), source);
                }
            }
            return export.complete();
        }

        private void addFilledFormParameters(Expression receiver, ContextDef context)
        {
            // Вычислитель в чужом ресурсе не знает имя реквизита формы. Берём его тип из контекста формы.
            Property property = receiver instanceof StaticFeatureAccess access
                ? filledFormParameterProperty(access.getName(), context) : null;
            addAll(properties(property == null ? typesOf(receiver) : property.getTypes()));
        }

        private static Property filledFormParameterProperty(String name, ContextDef context)
        {
            if (name != null && context != null)
                for (Property property : context.allProperties())
                    if ((name.equalsIgnoreCase(property.getName()) || name.equalsIgnoreCase(dualName(property)))
                        && !property.getTypes().isEmpty())
                        return property;
            return null;
        }

        private FormParameterExport formParameterExport(Module formModule, String formName)
        {
            var scans = FORM_PARAMETER_SCANS.get();
            if (scans == null)
            {
                scans = new ArrayDeque<>();
                FORM_PARAMETER_SCANS.set(scans);
            }
            // Разрешение вызова при обходе может снова запросить экспортное описание этой формы.
            scans.push(formModule);
            try
            {
                Resource source = formModule.eResource();
                return source == null ? scanFormParameterReads(formModule, formName)
                    : FORM_PARAMETER_EXPORTS.getOrCreate(FormParameterExport.class, source,
                        () -> scanFormParameterReads(formModule, formName));
            }
            finally
            {
                scans.pop();
                if (scans.isEmpty())
                    FORM_PARAMETER_SCANS.remove();
            }
        }

        private FormParameterExport scanFormParameterReads(Module formModule, String formName)
        {
            long started = System.nanoTime();
            List<FormParameterExportEntry> entries = new ArrayList<>();
            Set<String> names = new HashSet<>();
            Set<Method> localMethods = Collections.newSetFromMap(new IdentityHashMap<>());
            Map<String, List<Method>> methodsByName = new HashMap<>();
            Map<Invocation, Set<Method>> callTargets = new IdentityHashMap<>();
            Map<Expression, Expression> origins = new IdentityHashMap<>();
            Map<FormParameterScope, List<FormParameterCall>> incoming = new HashMap<>();
            List<FormParameterScope> pending = new ArrayList<>();
            Set<FormParameterScope> entryPoints = new HashSet<>();
            for (Method method : formModule.allMethods())
            {
                localMethods.add(method);
                methodsByName.computeIfAbsent(lower(method.getName()), ignored -> new ArrayList<>()).add(method);
                if (in(method.getName(), "ПриСозданииНаСервере", "OnCreateAtServer")) //$NON-NLS-1$ //$NON-NLS-2$
                {
                    var scope = new FormParameterScope(method, Set.of());
                    incoming.put(scope, new ArrayList<>());
                    entryPoints.add(scope);
                    pending.add(scope);
                }
            }
            // Сначала распространяем только происхождение коллекции, сохраняя подходящие места вызовов.
            ArrayDeque<FormParameterRead> reads = new ArrayDeque<>();
            for (int i = 0; i < pending.size(); i++)
            {
                FormParameterScope scope = pending.get(i);
                for (EObject object : contents(scope.method(), Invocation.class, DynamicFeatureAccess.class, IndexAccess.class))
                {
                    if (object instanceof Invocation invocation && invocation.getMethodAccess() != null)
                    {
                        for (Method called : callTargets.computeIfAbsent(invocation,
                            call -> formParameterCallees(call, formModule, localMethods, methodsByName)))
                        {
                            Set<FormalParam> collections = new HashSet<>();
                            List<Expression> args = invocation.getParams();
                            List<FormalParam> params = called.getFormalParams();
                            for (int arg = 0; arg < Math.min(args.size(), params.size()); arg++)
                                if (isFormParameterReceiver(args.get(arg), scope, origins))
                                    collections.add(params.get(arg));
                            var callee = new FormParameterScope(called, Set.copyOf(collections));
                            incoming.computeIfAbsent(callee, key ->
                            {
                                pending.add(key);
                                return new ArrayList<>();
                            }).add(new FormParameterCall(scope, invocation));
                        }
                        Expression key = formParameterKeyOf(invocation, scope, origins);
                        if (key != null)
                            reads.addLast(new FormParameterRead(scope, key));
                    }
                    // ЗаполнитьЗначенияСвойств(Объект, Параметры): параметрами могут быть все свойства первого аргумента.
                    if (object instanceof Invocation fill && isFillPropertyValues(fill) && fill.getParams().size() >= 2
                        && isFormParameterReceiver(fill.getParams().get(1), scope, origins))
                    {
                        Expression receiver = fill.getParams().get(0);
                        if (receiver != null)
                            entries.add(new FormParameterExportEntry("", new WeakReference<>(receiver))); //$NON-NLS-1$
                    }
                    if (object instanceof DynamicFeatureAccess access
                        && !(access.eContainer() instanceof Invocation invocation && invocation.getMethodAccess() == access)
                        && isFormParameterReceiver(access.getSource(), scope, origins))
                        exportFormParameter(entries, names, access.getName(), access);
                    if (object instanceof IndexAccess index && index.getIndex() != null
                        && !(index.eContainer() instanceof SimpleStatement statement && statement.getLeft() == index)
                        && isFormParameterReceiver(index.getSource(), scope, origins))
                        reads.addLast(new FormParameterRead(scope, index.getIndex()));
                }
            }

            long keysStarted = System.nanoTime();
            int readCount = reads.size();
            int inspectedArguments = 0;
            int unresolvedKeys = 0;
            Set<FormParameterDemand> visited = new HashSet<>();
            // Только теперь раскрываем фактические аргументы, от которых зависит прочитанный ключ.
            while (!reads.isEmpty())
            {
                checkCanceled();
                FormParameterRead read = reads.removeFirst();
                Expression key = formParameterOrigin(read.key(), origins);
                String name = literalText(key);
                if (!name.isEmpty())
                {
                    exportFormParameter(entries, names, name, key);
                    continue;
                }
                FormalParam parameter = formParameterReference(key, read.scope().method());
                if (parameter == null)
                {
                    unresolvedKeys++;
                    continue;
                }
                if (!visited.add(new FormParameterDemand(read.scope(), parameter)))
                    continue;
                if (entryPoints.contains(read.scope()))
                    unresolvedKeys++;
                int position = read.scope().method().getFormalParams().indexOf(parameter);
                for (FormParameterCall call : incoming.get(read.scope()))
                {
                    checkCanceled();
                    inspectedArguments++;
                    List<Expression> args = call.invocation().getParams();
                    Expression actual = position < args.size() ? args.get(position) : null;
                    if (!isEmptyArgument(actual))
                        reads.addLast(new FormParameterRead(call.caller(), actual));
                    else if (parameter.getDefaultValue() != null)
                        reads.addLast(new FormParameterRead(read.scope(), parameter.getDefaultValue()));
                    else
                        unresolvedKeys++;
                }
            }
            Global.tempLog("bsl-form-parameters", "form=" + formName + " scopes=" + pending.size() //$NON-NLS-1$ //$NON-NLS-2$
                + " calls=" + callTargets.size() + " reads=" + readCount + " keyArguments=" + inspectedArguments //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + " unresolvedKeys=" + unresolvedKeys + " collectionUs=" + (keysStarted - started) / 1000 //$NON-NLS-1$ //$NON-NLS-2$
                + " keysUs=" + (System.nanoTime() - keysStarted) / 1000 + " names=" + names.size()); //$NON-NLS-1$ //$NON-NLS-2$
            return new FormParameterExport(List.copyOf(entries), unresolvedKeys == 0);
        }

        private static void exportFormParameter(List<FormParameterExportEntry> entries, Set<String> names, String name,
            Expression source)
        {
            if (name != null && !name.isBlank() && names.add(lower(name.trim())))
                entries.add(new FormParameterExportEntry(name.trim(), new WeakReference<>(source)));
        }

        private static Set<Method> formParameterCallees(Invocation invocation, Module formModule,
            Set<Method> localMethods, Map<String, List<Method>> methodsByName)
        {
            FeatureAccess access = invocation.getMethodAccess();
            List<FeatureEntry> entries = featureEntries(access);
            // У модуля другой формы ссылки ещё могут быть не рассчитаны.
            if (access instanceof StaticFeatureAccess && entries.isEmpty())
                return Set.copyOf(methodsByName.getOrDefault(lower(access.getName()), List.of()));
            Set<Method> called = new LinkedHashSet<>();
            for (FeatureEntry entry : entries)
            {
                EObject feature = entry != null ? entry.getFeature() : null;
                if (feature != null && feature.eIsProxy())
                    feature = EcoreUtil.resolve(feature, formModule.eResource());
                if (feature instanceof Method method && localMethods.contains(method))
                    called.add(method);
            }
            return called;
        }

        private boolean isFormParameterReceiver(Expression expression, FormParameterScope scope,
            Map<Expression, Expression> origins)
        {
            Expression origin = formParameterOrigin(expression, origins);
            if (!(origin instanceof StaticFeatureAccess access))
                return false;
            FormalParam parameter = formParameterReference(access, scope.method());
            if (parameter != null)
                return scope.collections().contains(parameter);
            return isFormParameters(access) && featureEntries(access).stream()
                .noneMatch(entry -> entry != null && entry.getFeature() instanceof Variable);
        }

        private Expression formParameterOrigin(Expression expression, Map<Expression, Expression> origins)
        {
            if (!(expression instanceof StaticFeatureAccess))
                return expression;
            if (origins.containsKey(expression))
                return origins.get(expression);
            Expression reference = expression;
            while (reference instanceof StaticFeatureAccess variable && variable.getName() != null)
            {
                checkCanceled();
                Method method = methodOf(variable);
                if (method == null)
                    break;
                LiteralAssignments assignments = pass.literalAssignments.computeIfAbsent(method,
                    ignored -> literalAssignments(method, method));
                if (!assignments.writes().containsKey(lower(variable.getName())))
                    break;
                reference = assignedExpression(variable, true);
            }
            origins.put(expression, reference);
            return reference;
        }

        private static FormalParam formParameterReference(Expression expression, Method method)
        {
            if (!(expression instanceof StaticFeatureAccess access) || access.getName() == null)
                return null;
            for (FormalParam parameter : method.getFormalParams())
                if (access.getName().equalsIgnoreCase(parameter.getName())
                    && featureEntries(access).stream().allMatch(entry -> entry != null && entry.getFeature() == parameter))
                    return parameter;
            return null;
        }

        /**
         * EDT добавляет параметры формы и её расширения в собственные свойства типа {@code Parameters}.
         * Состав унаследованного {@code FormDataStructure} полноту этого списка не определяет.
         */
        boolean collectFormParameterProperties(Form form)
        {
            Property parameters = formParametersProperty(form.getFormContext());
            if (parameters == null || parameters.getTypes().isEmpty())
                return false;
            boolean complete = true;
            for (TypeItem item : parameters.getTypes())
            {
                Type type = resolve(item);
                ContextDef context = type == null ? null : type.getContextDef();
                if (context == null || context.eIsProxy())
                {
                    complete = false;
                    continue;
                }
                for (Property parameter : context.getProperties())
                {
                    if (parameter.eIsProxy() || isPropertyNameTemplate(parameter))
                    {
                        complete = false;
                        continue;
                    }
                    add(parameter.getName());
                    add(dualName(parameter));
                }
            }
            // Если контекст ещё не отразил объявления формы, его список пока неполон.
            return complete && form.getParameters().stream()
                .allMatch(parameter -> values.containsKey(lower(parameter.getName())));
        }

        private static Property formParametersProperty(ContextDef context)
        {
            if (context == null || context.eIsProxy())
                return null;
            for (Property property : context.getProperties())
                if ("Parameters".equals(property.getName())) //$NON-NLS-1$
                    return property;
            return null;
        }

        private Expression formParameterKeyOf(Invocation invocation, FormParameterScope scope,
            Map<Expression, Expression> origins)
        {
            if (!(invocation.getMethodAccess() instanceof DynamicFeatureAccess access))
                return null;
            List<Expression> args = invocation.getParams();
            String method = access.getName();
            if (!args.isEmpty() && in(method, "Свойство", "Property") //$NON-NLS-1$ //$NON-NLS-2$
                && isFormParameterReceiver(access.getSource(), scope, origins))
                return args.get(0);
            if (args.size() >= 2 && method != null && startsWithIgnoreCase(method, "СвойствоСтруктуры") //$NON-NLS-1$
                && isFormParameterReceiver(args.get(0), scope, origins))
                return args.get(1);
            return null;
        }

        private void rememberFormParameterTarget(String formName, String name, EObject target)
        {
            if (formParameterKey != null && formParameterKey.equalsIgnoreCase(name))
                formParameterTargets.putIfAbsent(formName, target);
        }

        boolean isFormParameters(Expression expression)
        {
            return expression instanceof StaticFeatureAccess && in(text(expression), "Параметры", "Parameters"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        Form defaultForm(MdObject md, String feature)
        {
            return eGet(md, feature) instanceof BasicForm basic ? formOf(basic) : null;
        }

        Form formOf(BasicForm basic)
        {
            EObject form = basic.getForm();
            if (form != null && form.eIsProxy())
                form = EcoreUtil.resolve(form, resource);
            return form instanceof Form loaded && !loaded.eIsProxy() ? loaded : null;
        }

        MdObject mdOfForm(Form form)
        {
            return form.eResource() != null ? mdOfUri(form.eResource().getURI()) : null;
        }

        // ---- Метаданные ----

        /**
         * EDT DataLockAddInvocationTypesComputer хранит пространство блокировки в PropertyType.propertyName.
         * Поля и ограничения — как у StringLiteralProposalProviderDataLockItemSetValue EDT.
         */
        void dataLockFields(List<TypeItem> types)
        {
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                if (!(type instanceof PropertyType lock) || !hasType(List.of(type), "DataLockItem") //$NON-NLS-1$
                    || lock.getPropertyName().isEmpty())
                    continue;
                String[] path = lock.getPropertyName().get(0).split("\\."); //$NON-NLS-1$
                if (path.length < 2)
                    continue;
                MdObject md = mdByKind(path[0], path[1]);
                boolean recordSet = path.length == 3 && in(path[2], "НаборЗаписей", "RecordSet"); //$NON-NLS-1$ //$NON-NLS-2$
                if (md instanceof BasicDbObject object)
                {
                    Type ref = typeByName(md.eClass().getName() + "Ref." + md.getName()); //$NON-NLS-1$
                    if (ref != null)
                        add(russian ? "Ссылка" : "Ref", List.of(ref)); //$NON-NLS-1$ //$NON-NLS-2$
                    for (Field field : object.getDataLockFields())
                        add(dualName(field), field.getType());
                }
                else if (md instanceof FieldSource fields)
                {
                    for (Field field : fields.getFields())
                    {
                        String name = field.getName();
                        EObject origin = field instanceof DerivedField derived ? derived.getSource() : null;
                        boolean allowed = recordSet ? "Recorder".equals(name) //$NON-NLS-1$
                            : "Period".equals(name) || origin instanceof RegisterDimension //$NON-NLS-1$
                                || "AccountingRegister".equals(md.eClass().getName()) //$NON-NLS-1$
                                    && ("Account".equals(name) || name != null && name.startsWith("ExtDimension")) //$NON-NLS-1$ //$NON-NLS-2$
                                || "CalculationRegister".equals(md.eClass().getName()) //$NON-NLS-1$
                                    && in(name, "ActionPeriod", "RegistrationPeriod") //$NON-NLS-1$ //$NON-NLS-2$
                                || origin instanceof CommonAttribute common
                                    && common.getDataSeparation() == CommonAttributeDataSeparation.SEPARATE;
                        if (allowed)
                            add(dualName(field), field.getType());
                    }
                }
            }
        }

        Configuration configuration()
        {
            return pass.configuration(resource);
        }

        /** Объект метаданных вида {@code kind} (любое написание) с именем {@code name}. */
        MdObject mdByKind(String kind, String name)
        {
            String folder = MdTypeMapping.anyToFolder(kind);
            // Штатный вычислитель форм передаёт имя целиком в нижнем регистре.
            if (folder == null)
                for (var entry : MdTypeMapping.RU_TO_FOLDER.entrySet())
                    if (kind.equalsIgnoreCase(entry.getKey()))
                    {
                        folder = entry.getValue();
                        break;
                    }
            if (folder == null)
                for (var entry : MdTypeMapping.EN_SING_TO_FOLDER.entrySet())
                    if (kind.equalsIgnoreCase(entry.getKey()))
                    {
                        folder = entry.getValue();
                        break;
                    }
            if (folder == null || configuration() == null)
                return null;
            for (Object item : list(configuration(), Character.toLowerCase(folder.charAt(0)) + folder.substring(1)))
                if (item instanceof MdObject md && name.equalsIgnoreCase(md.getName()))
                    return md;
            return null;
        }

        /** Объект метаданных типа ({@code CatalogRef.Валюты} → справочник «Валюты»). */
        MdObject mdOf(Type type)
        {
            String name = type != null ? type.getName() : null;
            int dot = name != null ? name.indexOf('.') : -1;
            if (dot <= 0)
                return null;
            String prefix = name.substring(0, dot);
            String object = name.substring(dot + 1);
            int next = object.indexOf('.');
            if (next > 0)
                object = object.substring(0, next);
            String kind = null;
            for (String candidate : MdTypeMapping.EN_SING_TO_FOLDER.keySet())
                if (prefix.startsWith(candidate) && (kind == null || candidate.length() > kind.length()))
                    kind = candidate;
            return kind != null ? mdByKind(kind, object) : null;
        }

        MdObject mdOfTypes(List<TypeItem> types)
        {
            for (TypeItem item : types)
            {
                MdObject md = mdOf(resolve(item));
                if (md != null)
                    return md;
            }
            return null;
        }

        /** Объект метаданных модуля: владелец или папка ресурса ({@code src/Catalogs/Валюты/…}). */
        MdObject mdOfModule()
        {
            if (module == null)
                return null;
            if (module.getOwner() instanceof MdObject md && !(md instanceof Configuration))
                return md;
            return mdOfUri(resource.getURI());
        }

        MdObject mdOfUri(URI uri)
        {
            if (uri == null)
                return null;
            List<String> segments = uri.segmentsList();
            int src = segments.indexOf("src"); //$NON-NLS-1$
            if (src < 0 || src + 2 >= segments.size())
                return null;
            return mdByKind(URI.decode(segments.get(src + 1)), URI.decode(segments.get(src + 2)));
        }

        List<String> mdChildren(MdObject md, String feature)
        {
            List<String> names = new ArrayList<>();
            for (Object child : list(md, feature))
                if (child instanceof MdObject named)
                {
                    addUnique(names, named.getName());
                    rememberMetadata(named.getName(), named);
                    // Реквизиты, измерения, ресурсы: тип из описания типов объекта метаданных.
                    if (eGet(named, "type") instanceof com._1c.g5.v8.dt.mcore.TypeDescription description) //$NON-NLS-1$
                        rememberTypes(named.getName(), description.getTypes());
                }
            return names;
        }

        /**
         * Поля таблицы объекта ({@code ПоляТаблицыБДЛкс}): свойства ссылки или записи — с локализованными
         * стандартными реквизитами; без такого типа — реквизиты, измерения, ресурсы и табличные части.
         */
        List<String> mdFields(MdObject md)
        {
            String kind = md.eClass().getName();
            for (String suffix : List.of("Ref", "RecordKey", "Object")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
            {
                Type type = typeByName(kind + suffix + "." + md.getName()); //$NON-NLS-1$
                List<String> names = type != null ? properties(List.of(type)) : List.of();
                if (!names.isEmpty())
                    return names;
            }
            List<String> names = new ArrayList<>();
            for (String feature : List.of("dimensions", "resources", "attributes", "tabularSections")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                for (String name : mdChildren(md, feature))
                    addUnique(names, name);
            return names;
        }

        Type typeByName(String name)
        {
            IScopeProvider scopes = resource.getResourceServiceProvider() != null
                ? resource.getResourceServiceProvider().get(IScopeProvider.class) : null;
            if (scopes == null || module == null)
                return null;
            IScope scope = scopes.getScope(module, McorePackage.Literals.TYPE_DESCRIPTION__TYPES);
            IEObjectDescription description = scope.getSingleElement(QualifiedName.create(name.split("\\."))); //$NON-NLS-1$
            if (description == null)
                description = scope.getSingleElement(QualifiedName.create(name));
            EObject object = description != null ? EcoreUtil.resolve(description.getEObjectOrProxy(), resource) : null;
            return object instanceof Type type && !type.eIsProxy() ? type : null;
        }

        /** {@code Метаданные.Справочники.Найти("…")}: имена объектов этой коллекции. */
        List<String> metadataCollection(String sourceText)
        {
            String collection = lastFragment(sourceText);
            String singular = MdTypeMapping.ruPluralToRu(collection);
            String folder = MdTypeMapping.anyToFolder(singular != null ? singular : collection);
            List<String> names = new ArrayList<>();
            if (folder != null && configuration() != null)
                for (Object item : list(configuration(), Character.toLowerCase(folder.charAt(0)) + folder.substring(1)))
                    if (item instanceof MdObject md)
                    {
                        addUnique(names, md.getName());
                        rememberMetadata(md.getName(), md);
                    }
            return names;
        }

        Module commonModule(String name)
        {
            if (configuration() == null)
                return null;
            for (CommonModule common : configuration().getCommonModules())
                if (name.equalsIgnoreCase(common.getName()))
                    return common.getModule();
            return null;
        }

        /** Модуль, методы которого назначают обработчиком: {@code ЭтотОбъект}, общий модуль, форма. */
        Module moduleOf(Expression expression)
        {
            if (expression == null)
                return module;
            String text = text(expression);
            if (in(text, "ЭтотОбъект", "ЭтаФорма", "ThisObject", "ThisForm")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
                return module;
            if (isSimpleName(expression) && commonModule(text) != null)
                return commonModule(text);
            List<TypeItem> types = typesOf(expression);
            for (TypeItem item : types)
            {
                Type type = resolve(item);
                String en = type != null ? nullToEmpty(type.getName()) : ""; //$NON-NLS-1$
                if (en.startsWith("CommonModule.")) //$NON-NLS-1$
                    return commonModule(en.substring("CommonModule.".length())); //$NON-NLS-1$
            }
            return hasFormType(types) && moduleForm() != null ? module : null;
        }

        /** Таблицы или колонки менеджера временных таблиц для литерала вызова; {@code null} — менеджер не определён. */
        List<String> tempTableLiteralNames(Call call)
        {
            if (validation || !(call.args.get(call.index) instanceof StringLiteral literal))
                return null;
            List<String> names = BslTempTableSessions.literalNames(literal, org.eclipse.xtext.util.CancelIndicator.NullImpl);
            return names == null || names.isEmpty() ? null : names;
        }

        /** Временные таблицы ({@code ПОМЕСТИТЬ}) запросов модуля. */
        List<String> tempTableNames()
        {
            List<String> names = new ArrayList<>();
            if (module == null)
                return names;
            for (EObject object : contents(module, StringLiteral.class))
            {
                if (!(object instanceof StringLiteral literal))
                    continue;
                Matcher matcher = TEMP_TABLE.matcher(text(literal));
                while (matcher.find())
                    addUnique(names, matcher.group(1));
            }
            return names;
        }

        /** Области макета табличного документа, полученного {@code ПолучитьМакет("…")}. */
        void addTemplateAreas(Expression receiver, boolean cellAreasOnly)
        {
            Invocation origin = templateOrigin(receiver);
            if (origin == null || origin.getParams().isEmpty())
                return;
            String name = literalText(origin.getParams().get(0));
            String method = lower(origin.getMethodAccess().getName());
            BasicTemplate template = null;
            if (in(method, "получитьобщиймакет", "getcommontemplate")) //$NON-NLS-1$ //$NON-NLS-2$
            {
                String shortName = name.contains(".") ? lastFragment(name) : name; //$NON-NLS-1$
                if (configuration() != null)
                    for (var common : configuration().getCommonTemplates())
                        if (shortName.equalsIgnoreCase(common.getName()))
                            template = common;
            }
            else
            {
                MdObject owner = origin.getMethodAccess() instanceof DynamicFeatureAccess access
                    ? mdOfTypes(typesOf(access.getSource())) : mdOfModule();
                if (owner != null)
                    for (Object child : list(owner, "templates")) //$NON-NLS-1$
                        if (child instanceof BasicTemplate candidate && name.equalsIgnoreCase(candidate.getName()))
                            template = candidate;
            }
            EObject content = template != null ? template.getTemplate() : null;
            if (content != null && content.eIsProxy())
                content = EcoreUtil.resolve(content, resource);
            if (content instanceof SpreadsheetDocument document)
                addAll(cellAreasOnly ? BslTemplateTypes.namedCellAreas(document) : document.getNamedItems().keySet());
        }

        Invocation templateOrigin(Expression receiver)
        {
            if (receiver instanceof Invocation invocation && isTemplateCall(invocation))
                return invocation;
            if (!isSimpleName(receiver))
                return null;
            String name = text(receiver);
            Invocation found = null;
            EObject scope = methodOf(receiver) != null ? methodOf(receiver) : module;
            for (EObject object : contents(scope, SimpleStatement.class))
                if (object instanceof SimpleStatement statement && offsetOf(statement) < offsetOf(receiver)
                    && matches(statement.getLeft(), name) && statement.getRight() instanceof Invocation invocation
                    && isTemplateCall(invocation))
                    found = invocation;
            return found;
        }

        boolean isTemplateCall(Invocation invocation)
        {
            return invocation.getMethodAccess() != null && in(invocation.getMethodAccess().getName(),
                "ПолучитьМакет", "GetTemplate", "ПолучитьОбщийМакет", "GetCommonTemplate"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
        }

        // ---- AST ----

        void checkCanceled()
        {
            if (canceled != null && canceled.getAsBoolean())
                throw new org.eclipse.core.runtime.OperationCanceledException();
        }

        /** Узлы области из индекса прохода; обход, как и построение индекса, прерывается отменой. */
        Iterable<EObject> contents(EObject scope, Class<?>... kinds)
        {
            checkCanceled();
            List<EObject> result = scope != null ? sourceIndex(scope).contents(scope, this::checkCanceled, kinds) : List.of();
            return cancellableContents(result);
        }

        private Pass sourceIndex(EObject scope)
        {
            Pass shared = BslStructureInsertCommentTypes.structureSyntaxSourceIndex(scope);
            return shared == null ? pass : shared;
        }

        private Iterable<EObject> literalUses(EObject scope, LiteralUseKind kind, String name)
        {
            if (!validation)
                return contents(scope, kind.nodeTypes);
            checkCanceled();
            if (scope == null)
                return cancellableContents(List.of());
            List<EObject> result = pass.timings == null ? pass.literalUses(scope, kind, name, this::checkCanceled)
                : pass.timings.measure(ValidationPhase.USE_SEARCH, () -> pass.literalUses(scope, kind, name, this::checkCanceled));
            return cancellableContents(result);
        }

        private Iterable<EObject> cancellableContents(List<EObject> result)
        {
            return () -> new java.util.Iterator<EObject>()
            {
                private final java.util.Iterator<EObject> delegate = result.iterator();

                @Override
                public boolean hasNext()
                {
                    checkCanceled();
                    return delegate.hasNext();
                }

                @Override
                public EObject next()
                {
                    checkCanceled();
                    return delegate.next();
                }
            };
        }

        Method methodOf(EObject object)
        {
            return EcoreUtil2.getContainerOfType(object, Method.class);
        }

        EObject scopeOf(EObject object)
        {
            Method method = methodOf(object);
            return method != null ? method : module;
        }

        /** Позиция следующего присваивания выражению после {@code from} ({@code Позиция0ВМетодеДо}). */
        int reassignmentAfter(EObject scope, String name, int from)
        {
            return pass.timings == null ? findReassignment(scope, name, from)
                : pass.timings.measure(ValidationPhase.EXPRESSION_REASSIGNMENT, () -> findReassignment(scope, name, from));
        }

        private int findReassignment(EObject scope, String name, int from)
        {
            for (EObject object : contents(scope, SimpleStatement.class))
            {
                if (pass.timings != null)
                    pass.timings.reassignmentCandidates++;
                if (object instanceof SimpleStatement statement && offsetOf(statement) > from
                    && matches(statement.getLeft(), name))
                    return offsetOf(statement);
            }
            return Integer.MAX_VALUE;
        }

        boolean isServerOnly(Method method)
        {
            for (Pragma pragma : method.getPragmas())
            {
                String symbol = lower(pragma.getSymbol());
                if (symbol.contains("насервере") || symbol.contains("atserver")) //$NON-NLS-1$ //$NON-NLS-2$
                    return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------------------------------------
    // Общие помощники
    // ------------------------------------------------------------------------------------------

    private static final String STRUCTURE = "Структура"; //$NON-NLS-1$
    private static final String FILL_PROPERTY_VALUES = "ЗаполнитьЗначенияСвойств"; //$NON-NLS-1$

    private static boolean isFillPropertyValues(Invocation invocation)
    {
        return invocation.getMethodAccess() != null
            && in(invocation.getMethodAccess().getName(), FILL_PROPERTY_VALUES, "FillPropertyValues"); //$NON-NLS-1$
    }

    private static Expression literalReceiver(StringLiteral literal, EObject container)
    {
        if (container instanceof SimpleStatement statement && statement.getRight() == literal)
            return statement.getLeft();
        if (container instanceof BinaryExpression binary
            && (binary.getOperation() == BinaryOperation.EQ || binary.getOperation() == BinaryOperation.NE))
            return binary.getLeft() == literal ? binary.getRight() : binary.getLeft();
        return null;
    }

    private static List<Expression> argumentsOf(EObject call)
    {
        if (call instanceof Invocation invocation)
            return invocation.getParams();
        if (call instanceof OperatorStyleCreator creator)
            return creator.getParams();
        return List.of();
    }

    private static List<Expression> argumentsOfUse(EObject use, boolean forward)
    {
        if (forward && use instanceof FunctionStyleCreator creator)
            return Collections.singletonList(creator.getTypeNameExpression());
        if (forward && use instanceof IndexAccess access)
            return Collections.singletonList(access.getIndex());
        return argumentsOf(use);
    }

    /** Вызов, параметром которого стоит {@code expression}. */
    private static EObject enclosingCall(EObject expression)
    {
        EObject container = expression.eContainer();
        return (container instanceof Invocation || container instanceof OperatorStyleCreator)
            && argumentsOf(container).contains(expression) ? container : null;
    }

    /** ИР: ЛиИмяМетодаВозвращающегоЗначениеТипаИзПараметра. */
    static List<TypeItem> typeArgumentReturnTypes(FeatureAccess access)
    {
        if (access == null || !in(access.getName(), "Добавить", "Add", "Вставить", "Insert", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            "НайтиОбъект", "FindObject", "ПолучитьОбъект", "GetObject")) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            return List.of();
        List<TypeItem> types = new ArrayList<>();
        for (FeatureEntry entry : featureEntries(access))
            if (entry != null && entry.getFeature() instanceof com._1c.g5.v8.dt.mcore.Method method
                && !method.eIsProxy())
                types.addAll(method.getRetValType());
        return types;
    }

    static List<FeatureEntry> featureEntries(FeatureAccess access)
    {
        if (access instanceof StaticFeatureAccess staticAccess)
            return staticAccess.getFeatureEntries();
        if (access instanceof DynamicFeatureAccess dynamic)
            return dynamic.getFeatureEntries();
        return List.of();
    }

    /** Берёт имя типа из готовой сигнатуры, не вычисляя выражение приёмника. */
    private static Type structureInsertOwner(DynamicFeatureAccess access)
    {
        Type result = null;
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            EObject feature = entry == null ? null : entry.getFeature();
            if (feature != null && feature.eIsProxy())
                feature = EcoreUtil.resolve(feature, access);
            Type owner = structureMethodOwner(feature, "Insert"); //$NON-NLS-1$
            if (owner == null)
                return null;
            result = owner;
        }
        return result;
    }

    private static Type structureMethodOwner(EObject feature, String name)
    {
        if (!(feature instanceof com._1c.g5.v8.dt.mcore.Method method)
            || method.eIsProxy() || !name.equalsIgnoreCase(method.getName()))
            return null;
        Type owner = EcoreUtil2.getContainerOfType(method, Type.class);
        return owner != null && !owner.eIsProxy() && "Structure".equals(owner.getName()) ? owner : null; //$NON-NLS-1$
    }

    /** Тип результата берём из уже связанного метода, если он подтверждён во всех проверяемых средах. */
    static List<TypeItem> structurePropertyReturnTypes(DynamicFeatureAccess access, Environments environments)
    {
        if (environments == null || environments.isEmpty())
            return List.of();
        Environments covered = Environments.EMPTY;
        List<TypeItem> result = new ArrayList<>();
        for (FeatureEntry entry : access.getFeatureEntries())
        {
            if (entry == null || entry.getEnvironments() == null)
                return List.of();
            EObject feature = entry.getFeature();
            if (feature == null)
                return List.of();
            Environments available = entry.getEnvironments();
            if (!environments.containsAny(available))
                continue;
            if (feature.eIsProxy())
                feature = EcoreUtil.resolve(feature, access);
            if (!(feature instanceof com._1c.g5.v8.dt.mcore.Method method)
                || structureMethodOwner(method, "Property") == null || method.getRetValType().size() != 1) //$NON-NLS-1$
                return List.of();
            if (!(EcoreUtil.resolve(method.getRetValType().get(0), access) instanceof Type type)
                || type.eIsProxy() || !"Boolean".equals(type.getName())) //$NON-NLS-1$
                return List.of();
            if (!result.contains(type))
                result.add(type);
            covered = covered.add(available);
        }
        return covered.containsAll(environments) ? result : List.of();
    }

    /**
     * Выражение — {@code Новый ТаблицаЗначений}/{@code Новый ДеревоЗначений} или переменная,
     * которой присваивается только такой конструктор. Пустой состав тогда действительно пуст.
     * Любой другой источник без колонок в типе (комментарий, поле структуры, параметр) — нет.
     */
    static boolean rootedInValueTableConstructor(Expression expression)
    {
        return rootedInValueTableConstructor(expression, new HashSet<>());
    }

    private static boolean rootedInValueTableConstructor(Expression expression, Set<String> seenNames)
    {
        if (expression instanceof OperatorStyleCreator creator)
            return isValueTableCreator(creator);
        if (!(expression instanceof StaticFeatureAccess access) || access.getName() == null
            || !IDENTIFIER.matcher(text(access)).matches() || !seenNames.add(access.getName().toLowerCase(Locale.ROOT)))
            return false;
        EObject scope = EcoreUtil2.getContainerOfType(expression, Method.class);
        if (scope == null)
            scope = EcoreUtil2.getContainerOfType(expression, Module.class);
        if (scope == null)
            return false;
        boolean constructed = false;
        boolean other = false;
        for (var iterator = scope.eAllContents(); iterator.hasNext();)
        {
            if (!(iterator.next() instanceof SimpleStatement statement))
                continue;
            if (!(statement.getLeft() instanceof StaticFeatureAccess left)
                || !access.getName().equalsIgnoreCase(left.getName()))
                continue;
            Expression right = statement.getRight();
            if (right instanceof OperatorStyleCreator creator && isValueTableCreator(creator))
                constructed = true;
            else if (right != null && rootedInValueTableConstructor(right, seenNames))
                constructed = true;
            else if (right != null)
                other = true;
        }
        return constructed && !other;
    }

    private static boolean isValueTableCreator(OperatorStyleCreator creator)
    {
        Type type = creator.getType();
        if (type != null && type.eIsProxy())
            type = (Type)EcoreUtil.resolve(type, creator);
        if (type == null)
            return false;
        String name = type.getName();
        String nameRu = type.getNameRu();
        return "ValueTable".equals(name) || "ValueTree".equals(name) //$NON-NLS-1$ //$NON-NLS-2$
            || "ТаблицаЗначений".equals(nameRu) || "ДеревоЗначений".equals(nameRu); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static boolean isSimpleName(Expression expression)
    {
        return expression instanceof StaticFeatureAccess && IDENTIFIER.matcher(text(expression)).matches();
    }

    private static boolean isEmptyArgument(Expression expression)
    {
        return expression == null || text(expression).isEmpty();
    }

    /** Платформенный шаблон в контексте означает, что список свойств зависит от метаданных. */
    static boolean hasUnresolvedPropertyTemplates(Type type, EObject context)
    {
        return PlatformMemberTemplates.allowsUnknown(type, context, null);
    }

    static boolean isStyleCollectionType(String name)
    {
        return name != null && STYLE_INDEX_COLLECTIONS.contains(name);
    }

    /** Неспециализированная зависимость от метаданных: флаг или правило MdContextDefInferrer. */
    private static boolean isMetadataDependentProperty(Property property)
    {
        if (isPropertyNameTemplate(property))
            return true;
        // Сгенерированное свойство проекта с тем же именем — настоящее, а не шаблон платформы.
        return METADATA_DYNAMIC_PROPERTIES.contains(property.getName())
            && property.eContainer() instanceof ContextDef context
            && context.eContainer() instanceof Type declaration
            && EcoreUtil.getURI(declaration).isPlatformPlugin();
    }

    /**
     * Образец произвольного имени. Одинаковое имя у вычисленного свойства не делает его шаблоном.
     * Для деклараций EDT без dependsOnMetadata учитываем тип владельца и ресурс платформы.
     */
    static boolean isPropertyNameTemplate(Property property)
    {
        if (property == null)
            return false;
        if (property.isDependsOnMetadata())
            return true;
        return property.eContainer() instanceof ContextDef context
            && context.eContainer() instanceof Type declaration
            && ((BslStructureInsertCommentTypes.hasStructureKeys(declaration)
                && in(property.getName(), "KeyName", "ИмяКлюча")) //$NON-NLS-1$
                || ("ColumnName".equals(property.getName()) //$NON-NLS-1$
                    && in(declaration.getName(), "ValueTableRow", "ValueTreeRow", "ValueTableColumnCollection",
                        "ValueTreeColumnCollection", "QueryResultColumnsCollection", "QueryTempTableColumns"))
                || ("FieldName".equals(property.getName()) && "QueryResultSelection".equals(declaration.getName())) //$NON-NLS-1$
                || ("DrawingName".equals(property.getName()) //$NON-NLS-1$
                    && "SpreadsheetDocumentDrawingCollection".equals(declaration.getName())) //$NON-NLS-1$
                || ("EnumValueName".equals(property.getName()) //$NON-NLS-1$
                && "EnumManagerEnumerationName".equals(declaration.getName())) //$NON-NLS-1$
                || ("ParameterName".equals(property.getName()) //$NON-NLS-1$
                    && (in(declaration.getName(), "SpreadsheetDocumentTemplateParameters", "TextDocumentTemplateParameters")
                        || BslQueryResultTypes.isPlatformQueryParameters(declaration)))
                || ("MetadataDescriptionObjectName".equals(property.getName()) //$NON-NLS-1$
                    && "MetadataObjectCollection".equals(declaration.getName())) //$NON-NLS-1$
                || ("AttributeName".equals(property.getName()) //$NON-NLS-1$
                    && "ClientApplicationForm".equals(declaration.getName())) //$NON-NLS-1$
                || ("NameOfStyleElement".equals(property.getName()) //$NON-NLS-1$
                    && isStyleCollectionType(declaration.getName())))
            && EcoreUtil.getURI(declaration).isPlatformPlugin();
    }

    /** Синтаксические кандидаты для поиска добавлений и присваиваний в исходном порядке. */
    private static Map<String, List<EObject>> indexUnknownMemberSources(EObject scope, Runnable checkCanceled)
    {
        Map<String, List<EObject>> index = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (var nodes = scope.eAllContents(); nodes.hasNext();)
        {
            checkCanceled.run();
            EObject object = nodes.next();
            if (object instanceof SimpleStatement statement)
                addUnknownMemberSource(index, statement.getLeft(), statement);
            else if (object instanceof ForEachStatement loop)
                addUnknownMemberSource(index, loop.getVariableAccess(), loop);
            else if (object instanceof Invocation invocation)
            {
                for (Expression argument : invocation.getParams())
                    addUnknownMemberSource(index, argument, invocation);
                if (invocation.getMethodAccess() instanceof DynamicFeatureAccess access)
                {
                    boolean insert = in(access.getName(), "Вставить", "Insert"); //$NON-NLS-1$ //$NON-NLS-2$
                    if (insert)
                        addUnknownMemberSource(index, access.getSource(), invocation);
                    if ((insert || in(access.getName(), "Добавить", "Add")) //$NON-NLS-1$ //$NON-NLS-2$
                        && access.getSource() instanceof DynamicFeatureAccess collection
                        && in(collection.getName(), "Колонки", "Columns")) //$NON-NLS-1$ //$NON-NLS-2$
                        addUnknownMemberSource(index, collection.getSource(), invocation);
                }
            }
        }
        return index;
    }

    private static void addUnknownMemberSource(Map<String, List<EObject>> index, Expression expression, EObject use)
    {
        String key = withoutSpaces(text(expression));
        if (key.isEmpty())
            return;
        List<EObject> uses = index.computeIfAbsent(key, ignored -> new ArrayList<>());
        if (uses.isEmpty() || uses.get(uses.size() - 1) != use)
            uses.add(use);
    }

    /** Выражение записано так же, как {@code name} (без учёта регистра и пробелов). */
    private static boolean matches(Expression expression, String name)
    {
        return expression != null && name != null && !name.isEmpty()
            && withoutSpaces(text(expression)).equalsIgnoreCase(withoutSpaces(name));
    }

    private static String withoutSpaces(String text)
    {
        StringBuilder compact = null;
        for (int i = 0; i < text.length(); i++)
        {
            char character = text.charAt(i);
            // Тот же набор символов, что у Java Pattern \\s без UNICODE_CHARACTER_CLASS.
            if (character == ' ' || character >= '\t' && character <= '\r')
            {
                if (compact == null)
                    compact = new StringBuilder(text.length()).append(text, 0, i);
            }
            else if (compact != null)
                compact.append(character);
        }
        return compact == null ? text : compact.toString();
    }

    private static String text(EObject object)
    {
        ICompositeNode node = object != null ? NodeModelUtils.findActualNodeFor(object) : null;
        String text = node != null ? NodeModelUtils.getTokenText(node) : null;
        return text != null ? text.trim() : ""; //$NON-NLS-1$
    }

    /** {@code ТекстИзВстроенногоЯзыкаЛкс}: значение строкового литерала; не литерал — пусто. */
    private static String literalText(Expression expression)
    {
        if (!(expression instanceof StringLiteral literal) || !isClosedLiteral(literal))
            return ""; //$NON-NLS-1$
        return new DefaultStringLiteralTextProvider(literal).getText().trim();
    }

    private static boolean isClosedLiteral(StringLiteral literal)
    {
        String source = text(literal);
        return source.length() >= 2 && source.charAt(0) == '"' && source.charAt(source.length() - 1) == '"';
    }

    private static ScriptVariant formCatalogLanguage(String value)
    {
        String[] parts = value.split("\\.", -1); //$NON-NLS-1$
        for (String part : parts)
            if (!IDENTIFIER.matcher(part).matches())
                return null;
        return parts[0].codePoints().anyMatch(code -> Character.UnicodeScript.of(code) == Character.UnicodeScript.CYRILLIC)
            ? ScriptVariant.RUSSIAN : ScriptVariant.ENGLISH;
    }

    private static ScriptVariant qualifiedFormNameLanguage(String value)
    {
        String[] parts = value.split("\\.", -1); //$NON-NLS-1$
        ScriptVariant language = null;
        if (parts.length == 2 && "ОбщаяФорма".equalsIgnoreCase(parts[0]) //$NON-NLS-1$
            || parts.length == 4 && "Форма".equalsIgnoreCase(parts[2])) //$NON-NLS-1$
            language = ScriptVariant.RUSSIAN;
        else if (parts.length == 2 && "CommonForm".equalsIgnoreCase(parts[0]) //$NON-NLS-1$
            || parts.length == 4 && "Form".equalsIgnoreCase(parts[2])) //$NON-NLS-1$
            language = ScriptVariant.ENGLISH;
        if (language == null)
            return null;
        for (String part : parts)
            if (!IDENTIFIER.matcher(part).matches())
                return null;
        return language;
    }

    private static boolean formNameArgument(EObject context, StringLiteral literal)
    {
        return context instanceof Invocation call && call.getMethodAccess() != null
            && !call.getParams().isEmpty() && call.getParams().get(0) == literal
            && FORM_OPEN_METHODS.contains(lower(call.getMethodAccess().getName()));
    }

    static boolean contextualFormArgument(EObject context)
    {
        return context instanceof Invocation call && !call.getParams().isEmpty()
            && BslTypeCatalog.contextualFormPath(literalText(call.getParams().get(0)));
    }

    private static int offsetOf(EObject object)
    {
        ICompositeNode node = object != null ? NodeModelUtils.findActualNodeFor(object) : null;
        return node != null ? node.getOffset() : -1;
    }

    private static int endOf(EObject object)
    {
        ICompositeNode node = object != null ? NodeModelUtils.findActualNodeFor(object) : null;
        return node != null ? node.getEndOffset() : -1;
    }

    private static String dualName(EObject element)
    {
        if (element instanceof DuallyNamedElement dually)
        {
            String ru = dually.getNameRu();
            return ru != null && !ru.isEmpty() ? ru : nullToEmpty(dually.getName());
        }
        return nameOf(element);
    }

    private static String nameOf(EObject element)
    {
        if (element instanceof NamedElement named)
            return nullToEmpty(named.getName());
        if (element instanceof MdObject md)
            return nullToEmpty(md.getName());
        return eGet(element, "name") instanceof String name ? name : ""; //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static List<String> names(List<? extends MdObject> objects)
    {
        List<String> names = new ArrayList<>();
        for (MdObject object : objects)
            addUnique(names, object.getName());
        return names;
    }

    private static Object eGet(EObject object, String feature)
    {
        EStructuralFeature structural = object != null ? object.eClass().getEStructuralFeature(feature) : null;
        return structural != null ? object.eGet(structural) : null;
    }

    private static List<?> list(EObject object, String feature)
    {
        return eGet(object, feature) instanceof List<?> list ? list : List.of();
    }

    private static IV8Project v8Project(XtextResource resource)
    {
        var projects = (IV8ProjectManager)Global.getServiceByClass(IV8ProjectManager.class);
        return projects != null && resource != null ? projects.getProject(resource.getURI()) : null;
    }

    private static boolean isRussian(XtextResource resource)
    {
        IV8Project project = v8Project(resource);
        return project == null || project.getScriptVariant() != ScriptVariant.ENGLISH;
    }

    private static void addUnique(List<String> names, String name)
    {
        if (name != null && !name.isBlank() && !containsIgnoreCase(names, name))
            names.add(name);
    }

    private static boolean containsIgnoreCase(List<String> values, String value)
    {
        for (String candidate : values)
            if (candidate.equalsIgnoreCase(value))
                return true;
        return false;
    }

    private static boolean containsAny(String text, String... parts)
    {
        for (String part : parts)
            if (text.contains(part))
                return true;
        return false;
    }

    private static boolean in(String value, String... options)
    {
        if (value == null)
            return false;
        for (String option : options)
            if (option.equalsIgnoreCase(value))
                return true;
        return false;
    }

    private static boolean startsWithIgnoreCase(String text, String prefix)
    {
        return text.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    private static boolean endsWithIgnoreCase(String text, String suffix)
    {
        return text.length() >= suffix.length()
            && text.regionMatches(true, text.length() - suffix.length(), suffix, 0, suffix.length());
    }

    private static String lastFragment(String expression)
    {
        int dot = expression.lastIndexOf('.');
        return dot >= 0 ? expression.substring(dot + 1) : expression;
    }

    private static String nullToEmpty(String text)
    {
        return text != null ? text : ""; //$NON-NLS-1$
    }

    private static String lower(String text)
    {
        return text != null ? text.toLowerCase(Locale.ROOT) : ""; //$NON-NLS-1$
    }
}

