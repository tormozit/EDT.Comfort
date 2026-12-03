package tormozit;

import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.IExecutionListener;
import org.eclipse.core.commands.NotHandledException;
import org.eclipse.core.commands.ParameterizedCommand;
import org.eclipse.core.expressions.IEvaluationContext;
import org.eclipse.ui.ISources;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.CellLabelProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IFontProvider;
import org.eclipse.jface.viewers.ITableLabelProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.AbstractTreeViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.eclipse.jface.viewers.DoubleClickEvent;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.StyledCellLabelProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.ILabelProviderListener;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.SWT;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.dnd.TransferData;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.ui.IDecoratorManager;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.dialogs.FilteredList;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPartSite;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.core.runtime.Platform;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.handlers.CollapseAllHandler;
import org.eclipse.ui.handlers.ExpandAllHandler;
import org.eclipse.ui.handlers.IHandlerActivation;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.CompoundContributionItem;
import org.eclipse.ui.commands.ICommandService;

import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.core.event.BmEvent;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.bm.integration.BmCompoundTask;
import com._1c.g5.v8.bm.integration.IBmEditingContext;
import com._1c.g5.v8.bm.integration.IBmModel;
import com._1c.g5.v8.bm.integration.IBmTask;
import com._1c.g5.v8.bm.integration.event.BmEventFilter;
import com._1c.g5.v8.bm.integration.event.IBmAsyncEventListener;
import com._1c.g5.v8.dt.common.localization.EnumLiteralLocalizationProvider;
import com._1c.g5.v8.dt.common.localization.FeatureNameLocalizationProvider;
import com._1c.g5.v8.dt.core.naming.ITopObjectFqnGenerator;
import com._1c.g5.v8.dt.core.platform.IConfigurationProject;
import com._1c.g5.v8.dt.core.platform.IExtensionProject;
import com._1c.g5.v8.dt.core.platform.IEditingLanguageManager;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.dcs.model.core.DataCompositionField;
import com._1c.g5.v8.dt.dcs.model.core.Presentation;
import com._1c.g5.v8.dt.dcs.model.schema.DataCompositionSchemaDataSetField;
import com._1c.g5.v8.dt.dcs.model.settings.DcsFactory;
import com._1c.g5.v8.dt.dcs.model.settings.DcsPackage;
import com._1c.g5.v8.dt.dcs.model.settings.DataCompositionAppearanceField;
import com._1c.g5.v8.dt.dcs.model.settings.DataCompositionAppearanceFields;
import com._1c.g5.v8.dt.dcs.model.settings.DataCompositionConditionalAppearance;
import com._1c.g5.v8.dt.dcs.model.settings.DataCompositionConditionalAppearanceItem;
import com._1c.g5.v8.dt.dcs.parameters.appearance.FormAppearanceParameters;
import com._1c.g5.v8.dt.dcs.settings.DcsAvailableSettingsSourceForSchema;
import com._1c.g5.v8.dt.dcs.ui.UiPlugin;
import com._1c.g5.v8.dt.dcs.ui.settings.IDcsSettingsProvider;
import com._1c.g5.v8.dt.dcs.ui.settings.conditional.ConditionalAppearance;
import com._1c.g5.v8.dt.dcs.ui.util.DcsUiUtil;
import com._1c.g5.v8.dt.common.StringUtils;
import com._1c.g5.v8.dt.common.ui.CommonUI;
import com._1c.g5.v8.dt.form.copypaste.FormElementTransfer;
import com._1c.g5.v8.dt.form.copypaste.TransferObject;
import com._1c.g5.v8.dt.form.service.command.AddFormCommandTask;
import com._1c.g5.v8.dt.form.service.command.FormCommandManagementService;
import com._1c.g5.v8.dt.form.service.dnd.DropEvent;
import com._1c.g5.v8.dt.form.service.dnd.IDropDelegate;
import com._1c.g5.v8.dt.form.mapping.model.IMappingModel;
import com._1c.g5.v8.dt.form.mapping.model.Item;
import com._1c.g5.v8.dt.form.mapping.model.ParameterizedAttributeItem;
import com._1c.g5.v8.dt.form.mapping.model.ParameterizedCommandPath;
import com._1c.g5.v8.dt.form.mapping.model.ParameterizedTableItem;
import com._1c.g5.v8.dt.form.mapping.model.ItemType;
import com._1c.g5.v8.dt.form.mapping.model.ItemsHolder;
import com._1c.g5.v8.dt.common.Pair;
import com._1c.g5.v8.dt.form.model.AbstractDataPath;
import com._1c.g5.v8.dt.form.model.Addition;
import com._1c.g5.v8.dt.form.model.AutoCommandBar;
import com._1c.g5.v8.dt.form.model.AbstractFormAttribute;
import com._1c.g5.v8.dt.form.model.AbstractFormDataSourceInfo;
import com._1c.g5.v8.dt.form.model.Button;
import com._1c.g5.v8.dt.form.model.ContextMenu;
import com._1c.g5.v8.dt.form.model.DataItem;
import com._1c.g5.v8.dt.form.model.DataPathReferredObject;
import com._1c.g5.v8.dt.form.model.Decoration;
import com._1c.g5.v8.dt.form.model.EventHandler;
import com._1c.g5.v8.dt.form.model.EventHandlerContainer;
import com._1c.g5.v8.dt.form.model.DynamicListExtInfo;
import com._1c.g5.v8.dt.form.model.Form;
import com._1c.g5.v8.dt.form.model.FormAttribute;
import com._1c.g5.v8.dt.form.model.FormChildrenGroup;
import com._1c.g5.v8.dt.form.model.CommandHandler;
import com._1c.g5.v8.dt.form.model.CommandHandlerContainer;
import com._1c.g5.v8.dt.form.model.CommandHandlerExtension;
import com._1c.g5.v8.dt.form.model.FormCommand;
import com._1c.g5.v8.dt.form.model.FormCommandInterfaceItem;
import com._1c.g5.v8.dt.form.model.FormCommandHandlerContainer;
import com._1c.g5.v8.dt.form.model.FormExtensionCommandHandlerContainer;
import com._1c.g5.v8.dt.form.ui.shared.FormUiSharedImages;
import com._1c.g5.v8.dt.form.model.FormGroup;
import com._1c.g5.v8.dt.form.model.FormStandardCommand;
import com._1c.g5.v8.dt.form.model.FormItem;
import com._1c.g5.v8.dt.form.model.FormItemContainer;
import com._1c.g5.v8.dt.form.model.FormParameter;
import com._1c.g5.v8.dt.form.model.FormVisualEntity;
import com._1c.g5.v8.dt.form.model.FormField;
import com._1c.g5.v8.dt.form.model.ManagedFormGroupType;
import com._1c.g5.v8.dt.form.model.PictureDecorationExtInfo;
import com._1c.g5.v8.dt.form.model.Table;
import com._1c.g5.v8.dt.form.model.TableHolder;
import com._1c.g5.v8.dt.form.model.Titled;
import com._1c.g5.v8.dt.form.model.TooltipContainer;
import com._1c.g5.v8.dt.form.model.UsualGroupExtInfo;
import com._1c.g5.v8.dt.form.service.item.FormNewItemDescriptor;
import com._1c.g5.v8.dt.form.service.item.IFormItemManagementService;
import com._1c.g5.v8.dt.form.service.item.IFormItemMovementService;
import com._1c.g5.v8.dt.form.service.item.task.DeleteFormItemTask;
import com._1c.g5.v8.dt.form.service.item.task.MoveFormItemTask;
import com._1c.g5.v8.dt.form.service.naming.IFormItemNamingService;
import com._1c.g5.v8.dt.form.model.FormPackage;
import com._1c.g5.v8.dt.form.model.PropertyInfo;
import com._1c.g5.v8.dt.form.model.RowActionsPanel;
import com._1c.g5.v8.dt.form.model.SelectedItemsActionsPanel;
import com._1c.g5.v8.dt.form.model.PropertyInfo.PropertyInfoType;
import com._1c.g5.v8.dt.form.model.Visible;
import com._1c.g5.v8.dt.form.ui.editor.FormEditor;
import com._1c.g5.v8.dt.form.ui.editor.FormEditorModulePage;
import com._1c.g5.v8.dt.form.ui.editor.FormEditorComponent;
import com._1c.g5.v8.dt.form.ui.editor.FormEditorPage;
import com._1c.g5.v8.dt.form.ui.editor.attribute.TypeColumnLabelProvider;
import com._1c.g5.v8.dt.form.ui.editor.item.FormItemActionsGroup;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com._1c.g5.wiring.ServiceAccess;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Picture;
import com._1c.g5.v8.dt.mcore.PictureRef;
import com._1c.g5.v8.dt.mcore.TypeDescription;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.platform.pictures.IPictureManifestQueryComputer;
import com._1c.g5.v8.dt.platform.pictures.IPictureManager;
import com._1c.g5.v8.dt.metadata.dbview.DbViewFieldDef;
import com._1c.g5.v8.dt.metadata.mdclass.AdjustableBoolean;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.FunctionalOption;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdclass.ScriptVariant;
import com._1c.g5.v8.dt.metadata.mdclass.StandardAttribute;
import com._1c.g5.v8.dt.metadata.mdclass.StandardTabularSectionDescription;
import com._1c.g5.v8.dt.md.ui.sattribute.SAttributeFactory;
import com._1c.g5.v8.dt.md.ui.sattribute.StandardAttributeProxy;
import com._1c.g5.v8.dt.md.ui.shared.MdUiSharedImages;
import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.XtextEditor;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.util.concurrent.IUnitOfWork;
import org.eclipse.emf.ecore.EEnumLiteral;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.common.util.EMap;
import org.eclipse.emf.common.util.URI;
import com._1c.g5.v8.dt.ui.commands.ShowPropertiesHandler;
import com._1c.g5.v8.dt.ui.util.ContentUtil;
import com._1c.g5.v8.dt.ui.util.DtImageDataRenderer;
import com._1c.g5.v8.dt.ui.util.OpenHelper;
import com.sun.jna.platform.win32.Kernel32;

/**
 * Объединяет поведения редактора форм EDT:
 *
 * <ol>
 *   <li><b>Клик по заголовку эскиза формы (WYSIWYG).</b>
 *       Верхняя полоса эскиза не принадлежит ни одному элементу, и клик по ней штатно
 *       ничего не делает; вместо этого выделяется корневой узел «Форма» —
 *       см. {@link WysiwygHeaderClick}.
 *
 *   <li><b>Правый клик в области предпросмотра (WYSIWYG).</b>
 *       На {@link SWT#MouseDown} посылает синтетический левый клик,
 *       чтобы EDT выбрал элемент формы под курсором до открытия контекстного меню.
 *       Область предпросмотра реализована классом
 *       {@code WysiwygNativeComposite} (наследник {@link Composite}).
 *
 *   <li><b>Двойной клик в области предпросмотра (WYSIWYG).</b>
 *       Активирует панель «Свойства» и выполняет «Изменить» для выбранного
 *       элемента — как двойной клик по дереву элементов формы в EDT.
 *
 *   <li><b>Сортировка подменю «События».</b>
 *       Упорядочивает пункты подменю «События» контекстного меню дерева элементов
 *       и предпросмотра (WYSIWYG) формы в соответствии с порядком конфигуратора 1С.
 *       Механизм: глобальный display-фильтр на {@link SWT#MenuDetect};
 *       на SWT-меню дерева / {@code WysiwygNativeComposite} вешается {@link MenuAdapter},
 *       после построения корневого меню находим каскад «События» и подключаем
 *       {@link IMenuListener} к его JFace {@link MenuManager}.
 *       У предпросмотра меню своё: EDT вызывает {@code contributeToMenu} на
 *       {@code wysiwygViewer.getControl()} при каждом {@code mouseDown}
 *       ({@code FormEditorPage$2}), отдельно от меню дерева элементов.
 *
 *   <li><b>«Показать в навигаторе» в меню реквизитов.</b>
 *       Для полей источника данных, порождённых метаданными,
 *       добавляет пункт контекстного меню дерева реквизитов формы.
 *       В навигаторе выделяется объект-владелец ({@link MdObject}), не поле.
 *       Пользовательские реквизиты формы ({@code FormAttribute}) — disabled.
 *
 *   <li><b>Двойной клик в дереве реквизитов — «Свойства» метаданных.</b>
 *       Для стандартных реквизитов: {@link StandardAttributeProxy} в property sheet
 *       (как в редакторе метаданных EDT), без открытия редактора объекта-владельца.
 *
 *   <li><b>Перетаскивание из навигатора в дерево реквизитов.</b>
 *       Объект метаданных, его табличная часть или реквизит — в дереве раскрывается реквизит
 *       формы с типом {@code *Объект.<ИмяОбъектаВладельца>} и активируется строка
 *       перетащенного поля — см. {@link AttributesDrop}.
 *
 *   <li><b>Число элементов в заголовках вкладок «Реквизиты», «Команды», «Параметры».</b>
 *       Как в редакторе объекта метаданных — см. {@link TabCounts}.
 *
 *   <li><b>Колонки дерева элементов формы.</b> Эффективный заголовок и иконка, обработчики,
 *       условное оформление, «Невидимость» и «ТолькоПросмотр», вид группы в подписи —
 *       см. {@link ItemsTree}. Иконки команд формы в списке «Команды формы» —
 *       {@link FormCommandsIcons}.
 *
 *   <li><b>Страница «Условное оформление».</b> Штатный редактор условного оформления прямо в
 *       редакторе формы, с отбором по текущему элементу — см. {@link AppearancePage}.
 * </ol>
 */
public class FormEditorHook implements IStartup
{
    private static final int EXTERNAL_GO_TO_RETRY_MS = 100;

    private static final int EXTERNAL_GO_TO_MAX_ATTEMPTS = 40;

    private static int externalGoToGeneration;

    /** Команда «Показать в навигаторе» для дерева реквизитов формы. */
    public static final String SHOW_IN_NAVIGATOR_COMMAND_ID =
            "tormozit.formAttributes.showInNavigator"; //$NON-NLS-1$

    /** Контекст EDT: фокус в дереве реквизитов формы. */
    public static final String ATTRIBUTES_CONTEXT_ID =
            "com._1c.g5.v8.dt.form.ui.formEditor.attributes"; //$NON-NLS-1$
    // -----------------------------------------------------------------------
    // Константы — правый клик (RightClickSelect)
    // -----------------------------------------------------------------------

    /** Простое имя класса wysiwyg-области предпросмотра форм. */
    private static final String WYSIWYG_CLASS = "WysiwygNativeComposite"; //$NON-NLS-1$

    // -----------------------------------------------------------------------
    // Константы — порядок событий (EventOrder)
    // -----------------------------------------------------------------------

    /** Текст подменю событий (FormItemActionsGroup_Events_group_name). */
    private static final String EVENTS_SUBMENU_TEXT = "События"; //$NON-NLS-1$

    /** Параметр команды EDT: имя события формы. */
    private static final String EDT_EVENT_NAME_PARAM =
            "com._1c.g5.v8.dt.form.ui.commandParameters.eventName"; //$NON-NLS-1$

    /**
     * Ключ которым JFace {@link MenuManager} регистрирует себя в SWT {@link Menu}.
     * Значение константы {@code MenuManager.MANAGER_KEY}.
     */
    private static final String JFACE_MANAGER_KEY =
            "org.eclipse.jface.action.MenuManager.managerKey"; //$NON-NLS-1$

    /** Маркер: SWT MenuAdapter уже навешен на меню дерева элементов. */
    private static final String HOOK_MARKER = "tormozit.formEventOrderHooked"; //$NON-NLS-1$

    /** Маркер: меню дерева реквизитов уже подключено. */
    private static final String ATTRIBUTES_HOOK_MARKER = "tormozit.formAttributesMenuHooked"; //$NON-NLS-1$

    /** Маркер: контекстное меню дерева «Глобальные команды» уже подключено. */
    private static final String GLOBAL_COMMANDS_HOOK_MARKER = "tormozit.formGlobalCommandsMenuHooked"; //$NON-NLS-1$

    private static final String ITEM_TEXT_SHOW_IN_NAVIGATOR = "Показать в навигаторе \tCTRL+T"; //$NON-NLS-1$

    private static final String ITEM_TEXT_OPEN_OBJECT = "Открыть объект"; //$NON-NLS-1$

    private static final String ITEM_TEXT_GLOBAL_COMMANDS = "Глобальные команды"; //$NON-NLS-1$

    /** Пункт EDT, перед которым вставляем «Показать в навигаторе». */
    private static final String PROPERTIES_MENU_TEXT = "Свойства"; //$NON-NLS-1$

    /** Подменю «События», на которое уже навешен listener сортировки. */
    private static final Set<IMenuManager> hookedEventsMenus =
            Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Эталонный порядок событий формы как в конфигураторе 1С.
     * Ключ — имя события; значение — порядковый номер (меньше = выше в меню).
     */
    private static final Map<String, Integer> FORM_EVENT_ORDER = buildOrderMap(
        "ПриСозданииНаСервере",                                            //  1
        "ПриОткрытии",                                                     //  2
        "ПриПовторномОткрытии",                                            //  3
        "ПередЗакрытием",                                                  //  4
        "ПриЗакрытии",                                                     //  5
        "ОбработкаВыбора",                                                 //  6
        "ОбработкаОповещения",                                             //  7
        "ОбработкаАктивизации",                                            //  8
        "ОбработкаЗаписиНового",                                           //  9
        "ПриЧтенииНаСервере",                                              // 10
        "ПередЗаписью",                                                    // 11
        "ПередЗаписьюНаСервере",                                           // 12
        "ПриЗаписиНаСервере",                                              // 13
        "ПослеЗаписиНаСервере",                                            // 14
        "ПослеЗаписи",                                                     // 15
        "ОбработкаПроверкиЗаполненияНаСервере",                            // 16
        "ВнешнееСобытие",                                                  // 17
        "ОтключениеВнешнейКомпонентыПриОшибке",                            // 18
        "ПриСохраненииДанныхВНастройкахНаСервере",                         // 19
        "ПередЗагрузкойДанныхИзНастроекНаСервере",                         // 20
        "ПриЗагрузкеДанныхИзНастроекНаСервере",                            // 21
        "ОбработкаНавигационнойСсылки",                                    // 22
        "ОбработкаПолученияНавигационнойСсылки",                           // 23
        "ОбработкаПолученияСпискаНавигационныхСсылок",                     // 24
        "ОбработкаПерехода",                                               // 25
        "ВыборЗначения",                                                   // 26
        "ПриИзменениипараметровЭкрана",                                    // 27
        "АвтоПодборПользователейСистемыВзаимодействия",                    // 28
        "ОбработкаПолученияФормыВыбораПользователейСистемыВзаимодействия", // 29
        "ПриИзмененииДоступностиОсновногоСервера",                         // 30
        "ПередПереоткрытиемСДругогоСервера",                               // 31
        "ПриПереоткрытииСДругогоСервера",                                  // 32
        "ПриЗасыпанииКлиентскогоПриложения",                               // 33
        "ПриПробужденииКлиентскогоПриложения",                             // 34
        "ПриВставкеИзБуфераОбмена"                                         // 35
    );

    // -----------------------------------------------------------------------
    // IStartup
    // -----------------------------------------------------------------------

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(() -> install(Display.getDefault()));
    }

    public static void install(Display display)
    {
        if (display == null || display.isDisposed())
            return;
        display.addFilter(SWT.MouseDown, FormEditorHook::handleMouseDown);
        display.addFilter(SWT.MouseDoubleClick, FormEditorHook::handleMouseDoubleClick);
        display.addFilter(SWT.MenuDetect, FormEditorHook::handleMenuDetect);
        WysiwygHeaderClick.install(display);
        Preview.install();
        TabCounts.install();
        AttributesDrop.install();
        AttributesTypePresentation.install();
        AttributesCopyText.install();
        ParametersTypePresentation.install();
        AttributeHeaderTooltips.install();
        AttributesExtraColumns.install();
        ItemsTree.install();
        CreationItemDialogHook.install(display);
        GlobalCommandsProperties.install();
        GlobalCommandsFilter.install();
        GlobalCommandsExpansion.install();
        FormCommandsIcons.install();
        FormPaste.install();
        AppearancePage.install();
        ConditionalAppearanceCellStyle.install(display);
    }

    /** Регистрируется из Activator до создания редакторов; здесь нет обращений к UI. */
    static void installPreviewCallbacks()
    {
        Preview.installCallbacks();
    }

    /** Окно «Добавить»: пометка дочерних вариантов и текущая строка подходящего вида группы. */
    private static final class CreationItemDialogHook
    {
        private static final String DIALOG_CLASS =
            "com._1c.g5.v8.dt.form.internal.ui.editor.item.CreationItemDialog"; //$NON-NLS-1$
        private static final String HANDLED_KEY = "tormozit.creationItemDialogHandled"; //$NON-NLS-1$

        static void install(Display display)
        {
            display.addFilter(SWT.Show, event -> {
                if (!(event.widget instanceof Shell shell) || shell.isDisposed())
                    return;
                Object dialog = shell.getData();
                if (Boolean.TRUE.equals(shell.getData(HANDLED_KEY)))
                    return;
                if (dialog == null || !DIALOG_CLASS.equals(dialog.getClass().getName()))
                    return;
                shell.setData(HANDLED_KEY, Boolean.TRUE);
                FormEditorPage page = FormEditor.getActiveFormEditorPage();
                FormItem selected = selectedFormItem(page);
                ItemType childType = childGroupType(selected);
                if (selected == null)
                    return;

                // Поля подтверждены в ElementListSelectionDialog/AbstractElementListSelectionDialog;
                // CreationItemDialog хранит пары (родитель, вид), включая варианты предков.
                Object rawElements = Global.getField(dialog, "fElements"); //$NON-NLS-1$
                Object rawList = Global.getField(dialog, "fFilteredList"); //$NON-NLS-1$
                if (!(rawElements instanceof Object[] elements)
                    || !(rawList instanceof FilteredList list)
                    || list.isDisposed())
                    return;
                markChildVariants(dialog, list, elements, selected);
                if (childType == null)
                    return;
                for (Object element : elements)
                {
                    if (element instanceof Pair<?, ?> pair && pair.second == childType
                        && pair.first instanceof ItemsHolder<?> holder && holder.getDomain() == selected)
                    {
                        // Обновление фильтра может заменить задачу и потерять её indicesToSelect.
                        // Закрепляем начальную строку после завершения актуальной задачи.
                        selectAfterPopulation(list, element);
                        list.setSelection(new Object[] { element });
                        return;
                    }
                }
            });
        }

        private static void markChildVariants(Object dialog, FilteredList list, Object[] elements,
            FormItem selected)
        {
            org.eclipse.jface.viewers.ILabelProvider base = list.getLabelProvider();
            Map<Object, String> texts = new java.util.IdentityHashMap<>();
            String[] labels = new String[elements.length];
            boolean hasChildren = false;
            for (int i = 0; i < elements.length; i++)
            {
                Object element = elements[i];
                boolean child = element instanceof Pair<?, ?> pair
                    && pair.first instanceof ItemsHolder<?> holder && holder.getDomain() == selected;
                String text = base.getText(element);
                labels[i] = child ? text + " (дочерний)" : text; //$NON-NLS-1$
                texts.put(element, labels[i]);
                hasChildren |= child;
            }
            if (!hasChildren)
                return;

            // ElementsComparator сравнивает подписи по идентичности. Тот же объект String
            // должен попасть и в labels диалога, и в fLabels списка (байткод md-ui/platform-ui).
            ChildLabelProvider decorated = new ChildLabelProvider(base, texts);
            Global.setField(dialog, "labels", labels); //$NON-NLS-1$
            Global.setField(list, "fLabelProvider", decorated); //$NON-NLS-1$
            list.setElements(elements);
        }

        private static final class ChildLabelProvider implements org.eclipse.jface.viewers.ILabelProvider
        {
            private final org.eclipse.jface.viewers.ILabelProvider base;
            private final Map<Object, String> texts;

            ChildLabelProvider(org.eclipse.jface.viewers.ILabelProvider base, Map<Object, String> texts)
            {
                this.base = base;
                this.texts = texts;
            }

            @Override public String getText(Object element)
            {
                return texts.containsKey(element) ? texts.get(element) : base.getText(element);
            }

            @Override public Image getImage(Object element) { return base.getImage(element); }
            @Override public void dispose() { base.dispose(); }
            @Override public boolean isLabelProperty(Object element, String property)
            {
                return base.isLabelProperty(element, property);
            }
            @Override public void addListener(ILabelProviderListener listener) { base.addListener(listener); }
            @Override public void removeListener(ILabelProviderListener listener) { base.removeListener(listener); }
        }

        private static void selectAfterPopulation(FilteredList list, Object element)
        {
            list.addSelectionListener(new org.eclipse.swt.events.SelectionAdapter()
            {
                private boolean scheduled;

                @Override
                public void widgetSelected(org.eclipse.swt.events.SelectionEvent event)
                {
                    if (scheduled)
                        return;
                    scheduled = true;
                    // TableUpdateJob выставляет readyForSelection после SWT.Selection.
                    // Поле и порядок подтверждены в байткоде org.eclipse.ui.workbench.
                    list.getDisplay().asyncExec(() -> {
                        scheduled = false;
                        if (list.isDisposed())
                            return;
                        Object job = Global.getField(list, "fUpdateJob"); //$NON-NLS-1$
                        boolean ready = job == null
                            || Boolean.TRUE.equals(Global.getField(job, "readyForSelection")); //$NON-NLS-1$
                        if (!ready)
                            return;
                        list.removeSelectionListener(this);
                        if (list.getFilter() != null && !list.getFilter().isEmpty())
                            return;
                        list.setSelection(new Object[] { element });
                    });
                }
            });
        }

        private static ItemType childGroupType(FormItem selected)
        {
            if (selected instanceof com._1c.g5.v8.dt.form.model.Table)
                return ItemType.GROUP_COLUMN;
            ManagedFormGroupType parentType = selected instanceof FormGroup group ? group.getType() : null;
            if (parentType == null)
                return null;
            return switch (parentType)
            {
                case PAGES -> ItemType.GROUP_PAGE;
                case COMMAND_BAR, AUTO_COMMAND_BAR, BUTTON_GROUP, POPUP -> ItemType.GROUP_POPUP;
                case COLUMN_GROUP -> ItemType.GROUP_COLUMN;
                default -> null;
            };
        }
    }

    /** Переключатель макета и замеры: API и поля проверены в form-ui/form-presentation. */
    private static final class Preview
    {
        private static final String TOOLBAR_STATE = "tormozit.formPreview.state"; //$NON-NLS-1$
        private static final String REPRESENTATION =
            "com._1c.g5.v8.dt.form.internal.presentation.wysiwyg.FormWysiwygRepresentation"; //$NON-NLS-1$
        private static final long SLOW_MS = 3000;
        private static final String REBUILD_LOG = "form-preview-rebuild"; //$NON-NLS-1$
        private static final StackWalker REBUILD_STACK = StackWalker.getInstance();
        private static final String SETTINGS_PATCH = "tormozit.formPreview.settingsPatch"; //$NON-NLS-1$
        private static final String CLICK_PATCH = "tormozit.formPreview.clickPatch." + REPRESENTATION; //$NON-NLS-1$
        private static final String CLICK_RENDER_PATCH = CLICK_PATCH + "$1"; //$NON-NLS-1$
        private static final String NATIVE_HANDLER =
            "com._1c.g5.v8.dt.form.internal.presentation.wysiwyg.WysiwygNativeHandler"; //$NON-NLS-1$
        private static final String NATIVE_COMPOSITE =
            "com._1c.g5.v8.dt.form.internal.presentation.wysiwyg.WysiwygNativeComposite"; //$NON-NLS-1$
        private static final Set<String> SETTINGS_SETTERS = Set.of(
            "setInterfaceFontVariant", "setMobileDevice", "setMobileScale", "setResolution", "setScale", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
            "setInterfaceMode", "setDisplayRotation", "setInterfaceTheme"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        private static final EditorMemoryStore STORE =
            new EditorMemoryStore("formPreview.entries", 2000); //$NON-NLS-1$
        private static final Map<Object, PreviewState> STATES = new WeakHashMap<>();

        static void installCallbacks()
        {
            System.getProperties().put("tormozit.formPreview.allowed", //$NON-NLS-1$
                (java.util.function.BiFunction<Object, Boolean, Boolean>) (representation, original) -> {
                    boolean allowed = original;
                    PreviewState state = null;
                    try
                    {
                        state = state(representation);
                        allowed = original && (state == null || state.visible);
                    }
                    catch (RuntimeException e)
                    {
                    }
                    boolean deferred = false;
                    try
                    {
                        // Здесь ещё доступен инициатор запроса, до getMappingRootAsync и syncExec.
                        List<StackWalker.StackFrame> frames = REBUILD_STACK.walk(stack -> stack.skip(1).limit(18).toList());
                        if (allowed && state != null && Boolean.getBoolean(SETTINGS_PATCH) && isOpeningSettingsRequest(frames))
                        {
                            state.deferredSettingsRequests++;
                            deferred = true;
                        }
                        String caller = frames.stream().map(StackWalker.StackFrame::toString)
                            .collect(java.util.stream.Collectors.joining(" <- ")); //$NON-NLS-1$
                        String clickPatches = frames.stream().anyMatch(Preview::isNativeMouseUp)
                            ? " " + clickPatchStatus() : ""; //$NON-NLS-1$ //$NON-NLS-2$
                        trace(representation, "rebuild.request original=" + original //$NON-NLS-1$
                            + " allowed=" + (allowed && !deferred) + " deferred=" + deferred //$NON-NLS-1$ //$NON-NLS-2$
                            + clickPatches + " caller=" + caller); //$NON-NLS-1$
                    }
                    catch (RuntimeException e)
                    {
                    }
                    return allowed && !deferred;
                });
            System.getProperties().put("tormozit.formPreview.event", //$NON-NLS-1$
                (java.util.function.BiFunction<Object, String, Object>) (source, phase) -> {
                    try
                    {
                        event(source, phase);
                    }
                    catch (RuntimeException e)
                    {
                    }
                    return null;
                });
            System.getProperties().put("tormozit.formPreview.clickRequest", //$NON-NLS-1$
                (java.util.function.BiFunction<Object[], Boolean, Boolean>) (request, allowed) -> {
                    if (!allowed)
                        return false;
                    try
                    {
                        return allowClickRequest(request[0], request[1]);
                    }
                    catch (RuntimeException e)
                    {
                        return true;
                    }
                });
            System.getProperties().put("tormozit.formPreview.clickRender", //$NON-NLS-1$
                (java.util.function.BiConsumer<Object[], String>) (request, phase) -> {
                    try
                    {
                        onClickRender(request[0], request[1], phase);
                    }
                    catch (RuntimeException e)
                    {
                    }
                });
        }

        static void install()
        {
            trackFormEditors(editor -> attach(findFormPage(editor)));
        }

        private static String key(Form form)
        {
            IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
            IFile file = lookup != null ? lookup.getPlatformResource(form) : null;
            return file != null ? file.getFullPath().toString() : EcoreUtil.getURI(form).toString();
        }

        private static synchronized PreviewState state(Object representation)
        {
            if (representation == null)
                return null;
            PreviewState state = STATES.get(representation);
            if (state == null && Global.getField(representation, "form") instanceof Form form) //$NON-NLS-1$
            {
                String key = key(form);
                state = new PreviewState(key, !"false".equals(STORE.load(key))); //$NON-NLS-1$
                STATES.put(representation, state);
            }
            return state;
        }

        private static void trace(Object representation, String detail)
        {
            Global.tempLog(REBUILD_LOG, "preview=" + Integer.toHexString(System.identityHashCode(representation)) //$NON-NLS-1$
                + " thread=" + Thread.currentThread().getName() + " " + detail); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static boolean allowClickRequest(Object representation, Object event)
        {
            if (Display.getCurrent() == null || !Boolean.getBoolean(CLICK_PATCH) || !Boolean.getBoolean(CLICK_RENDER_PATCH))
                return true;
            PreviewState state = state(representation);
            if (state == null)
            {
                if (fromNativeMouseUp())
                    traceClick(representation, event, "pass reason=preview-state-unavailable"); //$NON-NLS-1$
                return true;
            }
            Object type = Global.invoke(event, "getEventType"); //$NON-NLS-1$
            if (type == null)
                type = Global.invoke(event, "getType"); //$NON-NLS-1$
            if (!(type instanceof Enum<?> eventType))
            {
                if (fromNativeMouseUp())
                    traceClick(representation, event, "pass reason=unsupported-event-api type=" + type); //$NON-NLS-1$
                return true;
            }

            switch (eventType.name())
            {
                case "LMB_CLICK": //$NON-NLS-1$
                case "LEFT_MOUSE_BUTTON": //$NON-NLS-1$
                    if (fromNativeMouseUp())
                    {
                        // В локальной EDT mouseUp дважды передаёт один объект LEFT_MOUSE_BUTTON.
                        if ("LEFT_MOUSE_BUTTON".equals(eventType.name()) && state.clickAwaitingUpdate == event) //$NON-NLS-1$
                        {
                            state.clickAwaitingUpdate = null;
                            state.clickUpdates.put(event, new ClickUpdate(null));
                            state.clickPaints.put(event, new ClickPaint(event, "mouse")); //$NON-NLS-1$
                            traceClick(representation, event, "update.deferred sameEvent=true"); //$NON-NLS-1$
                            return false;
                        }
                        state.clickAwaitingUpdate = event;
                        traceClick(representation, event, "request type=" + eventType.name()); //$NON-NLS-1$
                    }
                    break;
                case "NONE": //$NON-NLS-1$
                    Object click = state.clickAwaitingUpdate;
                    if (click != null && fromNativeMouseUp())
                    {
                        state.clickAwaitingUpdate = null;
                        state.clickUpdates.put(click, new ClickUpdate(event));
                        state.clickPaints.put(click, new ClickPaint(click, "mouse")); //$NON-NLS-1$
                        traceClick(representation, click, "update.deferred"); //$NON-NLS-1$
                        return false;
                    }
                    if (click == null && fromNativeMouseUp())
                        traceClick(representation, event, "pass reason=update-without-click"); //$NON-NLS-1$
                    if (!state.clickPaints.isEmpty() && fromNativePaint() && deferClickPaint(representation, state, event))
                        return false;
                    break;
                case "SELECT_BY_ID": //$NON-NLS-1$
                    Object renderingClick = state.renderingClick;
                    ClickUpdate update = state.clickUpdates.get(renderingClick);
                    if (update != null && REBUILD_STACK.walk(frames -> frames.limit(16).anyMatch(frame ->
                        REPRESENTATION.equals(frame.getClassName()) && "rebuildInternal".equals(frame.getMethodName())))) //$NON-NLS-1$
                    {
                        update.selectionRequested = true;
                        state.clickPaints.put(event, new ClickPaint(renderingClick, "selection")); //$NON-NLS-1$
                        traceClick(representation, renderingClick, "selection.request"); //$NON-NLS-1$
                    }
                    break;
                default:
                    break;
            }
            return true;
        }

        /** Штатный вызов при отпускании мыши, включая обе строки с запросами в mouseUp. */
        private static boolean fromNativeMouseUp()
        {
            return REBUILD_STACK.walk(frames -> frames.limit(16).anyMatch(Preview::isNativeMouseUp));
        }

        private static boolean isNativeMouseUp(StackWalker.StackFrame frame)
        {
            return NATIVE_HANDLER.equals(frame.getClassName()) && "mouseUp".equals(frame.getMethodName()); //$NON-NLS-1$
        }

        private static boolean fromNativePaint()
        {
            return REBUILD_STACK.walk(stack ->
            {
                List<StackWalker.StackFrame> frames = stack.limit(20).toList();
                return frames.stream().anyMatch(frame -> NATIVE_COMPOSITE.equals(frame.getClassName())
                    && "lambda$0".equals(frame.getMethodName())) //$NON-NLS-1$
                    && frames.stream().anyMatch(frame -> Composite.class.getName().equals(frame.getClassName())
                        && "WM_PAINT".equals(frame.getMethodName())); //$NON-NLS-1$
            });
        }

        private static boolean deferClickPaint(Object representation, PreviewState state, Object paintEvent)
        {
            // Только ещё не начатый расчёт может покрыть новое событие WM_PAINT.
            for (var entry : state.clickPaints.entrySet())
            {
                ClickPaint paint = entry.getValue();
                if (paint.started)
                    continue;
                paint.deferredEvent = paintEvent;
                traceClickPaint(representation, entry.getKey(), paint, "deferred"); //$NON-NLS-1$
                return true;
            }
            trace(representation, "click.paint.pass reason=all-click-renders-started"); //$NON-NLS-1$
            return false;
        }

        private static String clickPatchStatus()
        {
            return "clickRequestPatch=" + System.getProperty(CLICK_PATCH, "unset") //$NON-NLS-1$ //$NON-NLS-2$
                + " clickRenderPatch=" + System.getProperty(CLICK_RENDER_PATCH, "unset"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static void onClickRender(Object representation, Object event, String phase)
        {
            PreviewState state = state(representation);
            if (state == null)
                return;
            if ("begin".equals(phase)) //$NON-NLS-1$
            {
                ClickPaint paint = state.clickPaints.get(event);
                if (paint != null)
                    paint.started = true;
                if (state.clickUpdates.containsKey(event))
                {
                    state.renderingClick = event;
                    traceClick(representation, event, "render.begin"); //$NON-NLS-1$
                }
                return;
            }
            ClickPaint paint = state.clickPaints.remove(event);
            ClickUpdate update = state.clickUpdates.remove(event);
            boolean completed = "end".equals(phase); //$NON-NLS-1$
            if (completed && paint != null && paint.deferredEvent != null)
                traceClickPaint(representation, event, paint, "covered"); //$NON-NLS-1$
            if (update == null)
            {
                if (!completed)
                    replayClickPaint(representation, event, paint);
                return;
            }
            state.renderingClick = null;
            boolean sameEvent = update.event == null;
            if (completed && update.selectionRequested)
            {
                traceClick(representation, event, "update.merged sameEvent=" + sameEvent); //$NON-NLS-1$
                return;
            }

            // Повторяем исходный запрос mouseUp с updateOnly=true.
            boolean invoked = false;
            try
            {
                Object replayEvent = sameEvent ? event : update.event;
                invoked = Global.invokeVoid(representation, "rebuild", replayEvent, true); //$NON-NLS-1$
            }
            finally
            {
                traceClick(representation, event, "update.replay after=" + phase + " invoked=" + invoked //$NON-NLS-1$ //$NON-NLS-2$
                    + " sameEvent=" + sameEvent); //$NON-NLS-1$
                if (!completed && paint != null && paint.deferredEvent != null)
                {
                    if (invoked)
                        traceClickPaint(representation, event, paint, "replay-with-update"); //$NON-NLS-1$
                    else
                        replayClickPaint(representation, event, paint);
                }
            }
        }

        private static void replayClickPaint(Object representation, Object failedEvent, ClickPaint paint)
        {
            if (paint == null || paint.deferredEvent == null)
                return;
            boolean invoked = false;
            try
            {
                invoked = Global.invokeVoid(representation, "rebuild", paint.deferredEvent, true); //$NON-NLS-1$
            }
            finally
            {
                traceClickPaint(representation, failedEvent, paint, "replay invoked=" + invoked); //$NON-NLS-1$
            }
        }

        private static void traceClickPaint(Object representation, Object renderEvent, ClickPaint paint, String detail)
        {
            try
            {
                trace(representation, "click.paint." + detail + " clickId=" + Integer.toHexString(paint.clickId) //$NON-NLS-1$ //$NON-NLS-2$
                    + " renderEvent=" + Integer.toHexString(System.identityHashCode(renderEvent)) //$NON-NLS-1$
                    + " target=" + paint.target); //$NON-NLS-1$
            }
            catch (RuntimeException e)
            {
                // Запись диагностики не влияет на обработку события.
            }
        }

        private static final class ClickPaint
        {
            final int clickId;
            final String target;
            boolean started;
            Object deferredEvent;

            ClickPaint(Object click, String target)
            {
                this.clickId = System.identityHashCode(click);
                this.target = target;
            }
        }

        private static void traceClick(Object representation, Object click, String detail)
        {
            try
            {
                trace(representation, "click." + detail + " clickId=" //$NON-NLS-1$ //$NON-NLS-2$
                    + Integer.toHexString(System.identityHashCode(click)));
            }
            catch (RuntimeException e)
            {
                // Запись диагностики не влияет на обработку события.
            }
        }

        private static final class ClickUpdate
        {
            // null означает, что для повтора нужен сам ключ из clickUpdates.
            final Object event;
            boolean selectionRequested;

            ClickUpdate(Object event)
            {
                this.event = event;
            }
        }

        private static boolean isOpeningSettingsRequest(List<StackWalker.StackFrame> frames)
        {
            if (frames.size() < 4)
                return false;
            StackWalker.StackFrame setter = frames.get(3);
            return REPRESENTATION.equals(setter.getClassName()) && SETTINGS_SETTERS.contains(setter.getMethodName())
                && frames.stream().anyMatch(frame -> FormEditorPage.class.getName().equals(frame.getClassName())
                    && "createGraphicalViewer".equals(frame.getMethodName())); //$NON-NLS-1$
        }

        private static void flushSettingsRebuild(FormEditorPage page)
        {
            Object representation = wysiwygRepresentation(page);
            PreviewState state = state(representation);
            if (state == null || state.deferredSettingsRequests == 0)
                return;
            int requests = state.deferredSettingsRequests;
            state.deferredSettingsRequests = 0;
            boolean invoked = false;
            try
            {
                // Все параметры уже записаны в представлении. Нужен один полный расчёт.
                invoked = Global.invokeVoid(representation, "rebuild", false); //$NON-NLS-1$
            }
            finally
            {
                trace(representation, "settings.flush requests=" + requests + " invoked=" + invoked); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void event(Object source, String phase)
        {
            long now = System.nanoTime();
            if ("settings.end".equals(phase) && source instanceof FormEditorPage page) //$NON-NLS-1$
            {
                flushSettingsRebuild(page);
                return;
            }
            if (phase.startsWith("open.")) //$NON-NLS-1$
            {
                if ("open.end".equals(phase) && source instanceof FormEditorPage page) //$NON-NLS-1$
                    attach(page);
                return;
            }
            PreviewState state = state(source);
            if (state == null)
            {
                trace(source, phase);
                return;
            }
            if ("render.begin".equals(phase)) //$NON-NLS-1$
            {
                state.starts.push(now);
                trace(source, phase);
                return;
            }
            long ms = state.starts.isEmpty() ? -1 : (now - state.starts.pop()) / 1_000_000;
            if (!state.rendered && "render.end".equals(phase)) //$NON-NLS-1$
            {
                state.rendered = true;
                state.firstRenderMs = ms;
                // Макет построен до подключения тулбара — уведомление покажет attach().
                FormEditorPage page = state.page.get();
                if (page != null)
                    page.getPartControl().getDisplay().asyncExec(state::notifySlow);
            }
            trace(source, phase + " ms=" + ms); //$NON-NLS-1$
        }

        private static void attach(FormEditorPage page)
        {
            if (page == null || !(Global.getField(page, "itemsActionGroupManager") instanceof ToolBarManager manager)) //$NON-NLS-1$
                return;
            ToolBar bar = manager.getControl();
            if (bar == null || bar.isDisposed() || bar.getData(TOOLBAR_STATE) != null)
                return;
            Object representation = wysiwygRepresentation(page);
            PreviewState state = state(representation);
            if (state == null)
                return;
            state.page = new java.lang.ref.WeakReference<>(page);
            try
            {
                Bundle presentation = Platform.getBundle("com._1c.g5.v8.dt.form.presentation"); //$NON-NLS-1$
                Bundle model = Platform.getBundle("com._1c.g5.v8.dt.form.model"); //$NON-NLS-1$
                trace(representation, "preview.hooks presentation=" + (presentation == null ? "unknown" : presentation.getVersion()) //$NON-NLS-1$ //$NON-NLS-2$
                    + " model=" + (model == null ? "unknown" : model.getVersion()) //$NON-NLS-1$ //$NON-NLS-2$
                    + " settingsPatch=" + System.getProperty(SETTINGS_PATCH, "unset") //$NON-NLS-1$ //$NON-NLS-2$
                    + " " + clickPatchStatus()); //$NON-NLS-1$
            }
            catch (RuntimeException e)
            {
                // Временная диагностика не прерывает подключение переключателя макета.
            }
            Action action = new Action("Скрыть макет формы", IAction.AS_CHECK_BOX) //$NON-NLS-1$
            {
                @Override
                public void run()
                {
                    state.setVisible(!isChecked());
                }
            };
            action.setId("tormozit.formPreview"); //$NON-NLS-1$
            Image icon = ItemsTree.headerIcon(bar.getDisplay(), ItemsTree.ICON_INVISIBLE);
            if (icon != null)
            {
                action.setImageDescriptor(ImageDescriptor.createFromImage(icon));
                action.setText(""); //$NON-NLS-1$
            }
            action.setChecked(!state.visible);
            action.setToolTipText(TooltipText.wrap(bar,
                "Скрыть макет формы и отключить его обновление. Нажатая кнопка означает," //$NON-NLS-1$
                    + " что макет скрыт. Выбор сохраняется отдельно для каждой формы." //$NON-NLS-1$
                    + Global.pluginSignForTooltip()));
            String patch = System.getProperty("tormozit.formPreview.patch." + REPRESENTATION); //$NON-NLS-1$
            action.setEnabled("ok".equals(patch)); //$NON-NLS-1$
            state.action = action;
            bar.setData(TOOLBAR_STATE, state);
            manager.add(new Separator());
            manager.add(action);
            manager.update(true);
            bar.getParent().layout(true, true);
            if (action.isEnabled())
                state.applyVisibility();
            bar.getDisplay().asyncExec(state::notifySlow);
        }

        private static final class PreviewState
        {
            final String key;
            final java.util.Deque<Long> starts = new java.util.ArrayDeque<>();
            volatile boolean visible;
            int deferredSettingsRequests;
            Object clickAwaitingUpdate;
            Object renderingClick;
            final Map<Object, ClickUpdate> clickUpdates = new WeakHashMap<>();
            final Map<Object, ClickPaint> clickPaints = new WeakHashMap<>();
            boolean warnOnOpening;
            boolean rendered;
            boolean notified;
            long firstRenderMs;
            java.lang.ref.WeakReference<FormEditorPage> page = new java.lang.ref.WeakReference<>(null);
            Action action;

            PreviewState(String key, boolean visible)
            {
                this.key = key;
                this.visible = visible;
                warnOnOpening = visible;
            }

            void setVisible(boolean value)
            {
                FormEditorPage current = page.get();
                if (current == null || current.getPartControl() == null || current.getPartControl().isDisposed())
                    return;
                // Пользователь выбрал режим сам: отменяем и ожидающее уведомление об открытии.
                warnOnOpening = false;
                visible = value;
                STORE.updateMemory(key, Boolean.toString(value));
                STORE.flush();
                action.setChecked(!value);
                applyVisibility();
                if (value)
                {
                    Object viewer = Global.getField(current, "wysiwygViewer"); //$NON-NLS-1$
                    Global.invokeVoid(viewer, "refresh"); //$NON-NLS-1$
                }
            }

            void applyVisibility()
            {
                FormEditorPage current = page.get();
                Object representation = wysiwygRepresentation(current);
                Object scrolled = representation == null ? null : Global.getField(representation, "scrolledComposite"); //$NON-NLS-1$
                if (!(scrolled instanceof Control preview) || preview.isDisposed()
                    || !(preview.getParent() instanceof org.eclipse.swt.custom.SashForm sash))
                    return;
                Control other = Arrays.stream(sash.getChildren()).filter(child -> child != preview
                    && !(child instanceof org.eclipse.swt.widgets.Sash)).findFirst().orElse(null);
                if (visible)
                    sash.setMaximizedControl(null);
                else if (other != null)
                    sash.setMaximizedControl(other);
            }

            void notifySlow()
            {
                FormEditorPage current = page.get();
                if (!warnOnOpening || notified || !rendered || !visible || firstRenderMs <= SLOW_MS || action == null
                    || !action.isEnabled() || current == null || current.getPartControl() == null
                    || current.getPartControl().isDisposed())
                    return;
                notified = true;
                ToastNotification.show("Макет формы", //$NON-NLS-1$
                    "Отрисовка макета при открытии заняла " //$NON-NLS-1$
                        + String.format(Locale.ROOT, "%.1f", firstRenderMs / 1000.0) //$NON-NLS-1$
                        + " с. Отключите его, чтобы ускорить работу с этой формой. " //$NON-NLS-1$
                        + "Включить макет снова можно кнопкой с глазом над деревом элементов.", //$NON-NLS-1$
                    5_000, () -> setVisible(false), "Отключить макет"); //$NON-NLS-1$
            }
        }
    }

    // -----------------------------------------------------------------------
    // Отслеживание редакторов формы
    // -----------------------------------------------------------------------

    /** Подписчики на появление/активацию редактора формы. */
    private static final List<Consumer<FormEditor>> FORM_EDITOR_ATTACHMENTS = new ArrayList<>();

    private static boolean formEditorTrackerInstalled;

    /** Когда после старта EDT повторно обойти уже открытые редакторы формы (мс). */
    private static final int[] STARTUP_RESCAN_DELAYS_MS = { 1000, 5000, 10000, 15000, 30000 };

    /**
     * Вызывает {@code attachment} для каждого редактора формы — уже открытого и открытого позже.
     * Слушатель окон/частей один на все доработки редактора формы ({@link TabCounts},
     * {@link ItemsTree}): точка подключения у них общая, а редактор к моменту события может быть
     * ещё не достроен — ожидание достройки каждая доработка ведёт сама.
     */
    private static void trackFormEditors(Consumer<FormEditor> attachment)
    {
        FORM_EDITOR_ATTACHMENTS.add(attachment);
        if (formEditorTrackerInstalled)
        {
            // Трекер уже стоит — обход окон при его установке прошёл ДО этой подписки, и новая
            // доработка про уже открытые редакторы ничего не узнала бы: события частей по ним
            // больше не приходят, а обходы после старта достаются только первому подписчику.
            // Именно поэтому страница «Условное оформление» появлялась лишь на позднем обходе.
            rescanFormEditors();
            return;
        }
        formEditorTrackerInstalled = true;

        IWorkbench workbench = PlatformUI.getWorkbench();
        workbench.addWindowListener(new IWindowListener()
        {
            @Override public void windowOpened(IWorkbenchWindow window)      { hookFormEditorWindow(window); }
            @Override public void windowActivated(IWorkbenchWindow window)   {}
            @Override public void windowDeactivated(IWorkbenchWindow window) {}
            @Override public void windowClosed(IWorkbenchWindow window)      {}
        });
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
            hookFormEditorWindow(window);
        scheduleStartupRescan();
    }

    /**
     * Повторные обходы уже открытых редакторов после старта EDT.
     *
     * <p>Редакторы, восстановленные из прошлого сеанса, к моменту {@code earlyStartup} обычно ещё
     * не построены, а события частей для них больше не приходят — доработки появлялись только
     * после первого клика в редакторе (он активировал часть). Обходы закрывают этот разрыв;
     * повторное подключение идемпотентно (каждая доработка помечает свой виджет).
     */
    private static void scheduleStartupRescan()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        for (int delay : STARTUP_RESCAN_DELAYS_MS)
        {
            int scheduled = delay;
            // У каждого обхода СВОЙ экземпляр Runnable. timerExec с уже запланированным
            // экземпляром не добавляет второй таймер, а ПЕРЕПЛАНИРУЕТ прежний, а ссылка на метод
            // (FormEditorHook::rescanFormEditors) ничего не захватывает — JVM переиспользует один
            // объект. Из-за этого раньше выживал только последний обход: подключение к активному
            // редактору ждало 30 секунд вместо первой же секунды.
            display.timerExec(scheduled, () -> {
                rescanFormEditors();
            });
        }
    }

    private static void rescanFormEditors()
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            IWorkbenchPage page = window.getActivePage();
            if (page == null)
                continue;
            for (IEditorReference ref : page.getEditorReferences())
            {
                if (ref.getEditor(false) instanceof FormEditor formEditor)
                    notifyFormEditor(formEditor);
            }
        }
    }

    private static void hookFormEditorWindow(IWorkbenchWindow window)
    {
        IWorkbenchPage page = window.getActivePage();
        if (page != null)
        {
            for (IEditorReference ref : page.getEditorReferences())
            {
                if (ref.getEditor(false) instanceof FormEditor formEditor)
                    notifyFormEditor(formEditor);
            }
        }

        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override public void partOpened(IWorkbenchPartReference ref)       { hookFromRef(ref); }
            @Override public void partActivated(IWorkbenchPartReference ref)    { hookFromRef(ref); }
            @Override public void partBroughtToTop(IWorkbenchPartReference ref) { hookFromRef(ref); }
            @Override public void partVisible(IWorkbenchPartReference ref)      { hookFromRef(ref); }
            @Override public void partClosed(IWorkbenchPartReference ref)       {}
            @Override public void partDeactivated(IWorkbenchPartReference ref)  {}
            @Override public void partHidden(IWorkbenchPartReference ref)       {}
            @Override public void partInputChanged(IWorkbenchPartReference r)   {}

            private void hookFromRef(IWorkbenchPartReference ref)
            {
                if (ref instanceof IEditorReference editorRef
                        && editorRef.getPart(false) instanceof FormEditor formEditor)
                    notifyFormEditor(formEditor);
            }
        });
    }

    private static void notifyFormEditor(FormEditor editor)
    {
        for (Consumer<FormEditor> attachment : FORM_EDITOR_ATTACHMENTS)
        {
            try
            {
                attachment.accept(editor);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook", "notifyFormEditor", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }


    /** Ключ EDT: композит вкладки редактора формы хранит свой {@link CTabItem} ({@code FormEditorPage}). */
    private static final String DATA_TAB_ITEM = "tabItem"; //$NON-NLS-1$

    /** Контрол списка вкладки редактора формы по имени поля страницы. */
    private static Control formViewerControl(FormEditorPage page, String fieldName)
    {
        if (page == null)
            return null;
        Object viewer = Global.getField(page, fieldName);
        if (viewer == null)
            return null;
        Object control = Global.call(viewer, "getControl"); //$NON-NLS-1$
        return control instanceof Control widget && !widget.isDisposed() ? widget : null;
    }

    /**
     * Вкладка, содержащая контрол. При заданной {@code folder} подходит только вкладка
     * этой полосы: у таблицы команд формы предков-вкладок два.
     */
    private static CTabItem formOwnerTab(Control control, CTabFolder folder)
    {
        for (Composite parent = control != null ? control.getParent() : null; parent != null;
                parent = parent.getParent())
        {
            if (!(parent.getData(DATA_TAB_ITEM) instanceof CTabItem item) || item.isDisposed())
                continue;
            if (folder == null || item.getParent() == folder)
                return item;
        }
        return null;
    }

    /**
     * Открывает форму один раз и активирует элемент при готовности контролов редактора.
     * Вложенное свойство относится к ближайшему элементу, реквизиту, команде или параметру.
     * Вызывать в UI-потоке. Возвращает null, если объект не принадлежит элементу формы
     * или редактор открыть не удалось.
     */
    public static IEditorPart openFormElement(IWorkbenchPage workbenchPage, EObject object)
    {
        return FormElementOpening.open(workbenchPage, object);
    }

    /** Открывает саму форму, сохраняя выбор в дереве; внутреннюю навигацию EDT не вызывает. */
    public static IEditorPart openFormPreservingSelection(IWorkbenchPage workbenchPage, EObject form)
    {
        if (workbenchPage == null || !(form instanceof Form
            || form instanceof com._1c.g5.v8.dt.metadata.mdclass.BasicForm))
            return null;
        try
        {
            OpenHelper helper = new OpenHelper(workbenchPage);
            var input = helper.getEditorInput(form, null, null);
            IEditorPart existing = input != null ? workbenchPage.findEditor(input) : null;
            if (existing instanceof FormEditor editor)
            {
                // Только активируем: активная вкладка открытого редактора остаётся прежней.
                workbenchPage.activate(editor);
                return editor;
            }
            ISelection selection = ItemsTree.SelectionMemory.selectionForOpen(form);
            if (selection != null && input instanceof com._1c.g5.v8.dt.ui.editor.input.IDtEditorInput<?> dtInput)
                dtInput.setSelection(selection);
            String editorId = input != null ? helper.getEditorId(input) : null;
            return editorId != null ? workbenchPage.openEditor(input, editorId, true,
                IWorkbenchPage.MATCH_INPUT | IWorkbenchPage.MATCH_ID) : null;
        }
        catch (Exception e)
        {
            Global.logError("FormEditorHook", "openFormPreservingSelection", e); //$NON-NLS-1$ //$NON-NLS-2$
            return null;
        }
    }

    private static final class FormElementOpening
    {

        /** Цели разделены по рабочему окну и URI формы; повторный запрос заменяет прежний. */
        private static final Map<IWorkbenchPage, Map<String, Object>> pending = new WeakHashMap<>();

        /**
         * Ближайший к {@code object} объект формы, у которого в редакторе есть своя строка.
         * {@link AbstractFormAttribute} — не только реквизит верхнего уровня, но и вложенная
         * колонка реквизита-таблицы/{@code ДополнительныеКолонки}: у неё тоже есть строка дерева
         * реквизитов, а без неё переход выделял внешний реквизит.
         */
        private static EObject target(EObject object)
        {
            for (EObject current = object; current != null; current = current.eContainer())
            {
                if (current instanceof FormItem || current instanceof AbstractFormAttribute
                    || current instanceof FormCommand || current instanceof FormParameter)
                    return current;
                if (current instanceof Form)
                    break;
            }
            return null;
        }

        private static Form form(EObject object)
        {
            for (EObject current = object; current != null; current = current.eContainer())
                if (current instanceof Form found)
                    return found;
            return null;
        }

        static IEditorPart open(IWorkbenchPage workbenchPage, EObject object)
        {
            EObject target = target(object);
            return open(workbenchPage, form(target), target);
        }

        /** Открытие с явной формой: цель может быть строкой данных формы ({@link PropertyInfo}). */
        private static IEditorPart open(IWorkbenchPage workbenchPage, Form form, Object target)
        {
            if (workbenchPage == null || form == null || target == null)
                return null;
            String key = EcoreUtil.getURI(form).toString();
            Map<String, Object> requests = pending.computeIfAbsent(workbenchPage, ignored -> new HashMap<>());
            requests.put(key, target);
            try
            {
                OpenHelper helper = new OpenHelper(workbenchPage);
                // EDT запоминает начальное выделение до создания контролов и затем применяет его
                // асинхронно. Цель должна быть во входе заранее, иначе поздний переход выберет корень.
                var input = helper.getEditorInput(form, null, new StructuredSelection(target));
                String editorId = input != null ? helper.getEditorId(input) : null;
                if (editorId == null)
                {
                    requests.remove(key, target);
                    return null;
                }
                IEditorPart result = workbenchPage.openEditor(input, editorId, true,
                    IWorkbenchPage.MATCH_INPUT | IWorkbenchPage.MATCH_ID);
                if (!(result instanceof FormEditor editor))
                {
                    requests.remove(key, target);
                    return null;
                }
                // Готовая форма выбирает элемент сейчас; новая использует общий attach.
                // Если цель применена при создании, повторного выбора не будет.
                ItemsTree.attach(editor, 0);
                return editor;
            }
            catch (Exception e)
            {
                requests.remove(key, target);
                Global.logError("FormEditorHook", "openFormElement", e); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
        }

        private static Map<String, Object> requests(FormEditor editor)
        {
            return editor.getSite() != null ? pending.get(editor.getSite().getPage()) : null;
        }

        static boolean hasPending(FormEditor editor, FormEditorPage page)
        {
            Map<String, Object> requests = requests(editor);
            return requests != null && page.getModel() != null
                && requests.containsKey(EcoreUtil.getURI(page.getModel()).toString());
        }

        static void cancel(FormEditor editor)
        {
            Map<String, Object> requests = requests(editor);
            Form form = requests != null && !requests.isEmpty() ? editor.getForm() : null;
            if (form == null)
                return;
            requests.remove(EcoreUtil.getURI(form).toString());
        }

        /** false — контролы/строка ещё не готовы; повтор делает существующий attach. */
        static boolean apply(FormEditor editor, FormEditorPage page)
        {
            Map<String, Object> requests = requests(editor);
            if (requests == null || page.getModel() == null)
                return true;
            String key = EcoreUtil.getURI(page.getModel()).toString();
            Object target = requests.get(key);
            if (target == null)
                return true;
            if (target instanceof PropertyInfo info)
            {
                // Дерево ещё создаётся — страница применит запрос повторно.
                if (ItemsTree.attributesViewer(page) == null)
                    return false;
                requests.remove(key, target);
                // Строка данных формы: только выделение, без «Перейти» (оно уводит в объект).
                page.setSelection(FormEditorComponent.ATTRIBUTES, true, info);
                OpenHelperAttributePropertiesHook.scheduleActivateProperties();
                return true;
            }
            if (target instanceof FormItem item)
            {
                Object rawViewer = Global.getField(page, "itemsViewer"); //$NON-NLS-1$
                if (!(rawViewer instanceof TreeViewer viewer) || viewer.getTree().isDisposed())
                    return false;
                Object row = ItemsTree.findRow(viewer, candidate -> sameEObject(candidate, item));
                if (row == null)
                    return false;
                requests.remove(key, target);
                if (!viewer.getStructuredSelection().equals(new StructuredSelection(row)))
                    viewer.setSelection(new StructuredSelection(row), true);
                page.setActiveComponent(FormEditorComponent.ITEMS);
            }
            else
            {
                FormEditorComponent component = target instanceof AbstractFormAttribute
                    ? FormEditorComponent.ATTRIBUTES
                    : target instanceof FormCommand ? FormEditorComponent.FORM_COMMANDS : FormEditorComponent.PARAMETERS;
                requests.remove(key, target);
                // Объект колонки EDT сам превращает в строку дерева реквизитов
                // (FormAttributeTreeViewer конвертирует выделение через
                // IDataSourceInfoAssociationService.findPropertyInfo, а тот поддерживает и
                // FormAttribute.columns, и FormAttributeAdditionalColumns.columns).
                page.setSelection(component, true, target);
                if (target instanceof FormAttribute || target instanceof FormCommand)
                    scheduleGoTo(editor, page, (EObject)target);
            }
            // Элемент выбран — показываем его свойства (панель активируется после текущего события UI).
            OpenHelperAttributePropertiesHook.scheduleActivateProperties();
            return true;
        }

        /** После применения выделения EDT выполняем штатный переход к связанному элементу. */
        private static void scheduleGoTo(FormEditor editor, FormEditorPage page, EObject target)
        {
            page.getSite().getShell().getDisplay().asyncExec(() -> {
                String viewerField = target instanceof FormAttribute ? "attributesViewer" : "formCommandsViewer"; //$NON-NLS-1$ //$NON-NLS-2$
                if (formViewerControl(page, viewerField) == null
                    || editor.getSite().getPage().getActiveEditor() != editor)
                    return;
                String groupField = target instanceof FormAttribute
                    ? "attributeActionsGroup" : "formCommandsActionsGroup"; //$NON-NLS-1$ //$NON-NLS-2$
                Object group = Global.getField(page, groupField);
                Object targets = group == null ? null
                    : Global.invoke(group, "calculateAvailablesGoToTtems"); //$NON-NLS-1$
                if (targets instanceof List<?> list && !list.isEmpty())
                    Global.invokeVoid(group, "runGoToAction"); //$NON-NLS-1$
                // «Перейти» выбирает связанный элемент. Возвращаем только фокус к источнику,
                // сохраняя выбор элемента формы и исходной команды/реквизита в своих списках.
                page.getSite().getShell().getDisplay().asyncExec(() -> {
                    Control sourceControl = formViewerControl(page, viewerField);
                    if (sourceControl == null || editor.getSite().getPage().getActiveEditor() != editor)
                        return;
                    page.setActiveComponent(target instanceof FormAttribute
                        ? FormEditorComponent.ATTRIBUTES : FormEditorComponent.FORM_COMMANDS);
                    sourceControl.setFocus();
                });
            });
        }
    }

    /** Страница редактора формы (в редакторе есть и другие страницы — модуль и т.п.). */
    private static FormEditorPage findFormPage(FormEditor editor)
    {
        Object pagesObj = Global.getField(editor, "pages"); //$NON-NLS-1$
        if (!(pagesObj instanceof List<?> pages))
            return null;
        for (Object page : pages)
        {
            if (page instanceof FormEditorPage formPage)
                return formPage;
        }
        return null;
    }

    /**
     * Shell сайта части или {@code null}, если часть уже закрыта.
     *
     * <p>Сайт закрытой части остаётся не-null, поэтому проверка {@code site != null} закрытие не
     * отсекает, а {@code getShell()} на таком сайте бросает {@link IllegalStateException} «was
     * called after part disposal» и пишет его в системный лог. {@code PartSite.dispose()} обнуляет
     * {@code part} и {@code workbenchWindow}; у сайта страницы редактора формы
     * ({@code MultiPageEditorSite}) {@code getPage()} делегируется наружу и тоже даёт {@code null}.
     * Отложенный вызов (timerExec/asyncExec) обязан проверять живость через этот метод, а не через
     * {@code getSite() != null} и не через {@code getSite().getShell()}.
     */
    private static Shell aliveShell(IWorkbenchPartSite site)
    {
        if (site == null || site.getPart() == null || site.getPage() == null)
            return null;
        Shell shell = site.getShell();
        return shell != null && !shell.isDisposed() ? shell : null;
    }

    /**
     * Открывает форму, выделяет текущий объект метаданных в дереве реквизитов тем же способом,
     * что и перетаскивание из навигатора, и выполняет штатную команду «Перейти». Вызывается
     * двойным кликом по колонке основной формы в редакторе объекта метаданных.
     */
    static void openFormAttributeAndGoTo(IWorkbenchPage workbenchPage,
        com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm, EObject sourceAttribute)
    {
        if (workbenchPage == null || basicForm == null || sourceAttribute == null)
            return;
        int generation = ++externalGoToGeneration;
        try
        {
            new OpenHelper(workbenchPage).openEditor(basicForm);
        }
        catch (RuntimeException ignored)
        {
            return;
        }
        awaitFormAttributeAndGoTo(workbenchPage, basicForm, sourceAttribute, generation, 0);
    }

    /**
     * Открывает форму и выделяет строку дерева реквизитов по пути к данным,
     * например {@code Объект.Команды}. Цель передаётся в редактор до открытия — первая
     * отрисовка дерева уже с нужной строкой (как у остальных переходов к реквизитам формы),
     * без повторного выделения и «Перейти» в объект метаданных.
     */
    static void openFormDataPath(IWorkbenchPage workbenchPage,
        com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm, java.util.List<String> segments)
    {
        if (workbenchPage == null || basicForm == null || segments == null || segments.isEmpty())
            return;
        com._1c.g5.v8.dt.metadata.mdclass.AbstractForm abstractForm = basicForm.getForm();
        if (abstractForm != null && abstractForm.eIsProxy())
            abstractForm = (com._1c.g5.v8.dt.metadata.mdclass.AbstractForm)EcoreUtil.resolve(abstractForm,
                basicForm);
        if (!(abstractForm instanceof Form form) || form.eIsProxy())
            return;
        PropertyInfo target = propertyInfoByPath(form, segments);
        if (target != null)
            FormElementOpening.open(workbenchPage, form, target);
    }

    /** Строка дерева реквизитов по пути к данным — до открытия редактора, по модели формы. */
    private static PropertyInfo propertyInfoByPath(Form form, java.util.List<String> segments)
    {
        com._1c.g5.v8.dt.form.model.IPropertyInfoProvider.Registry registry =
            com._1c.g5.v8.dt.form.model.IPropertyInfoProvider.Registry.INSTANCE;
        java.util.List<PropertyInfo> level = registry.getPropertyInfo(form);
        PropertyInfo current = null;
        for (int i = 0; i < segments.size(); i++)
        {
            current = null;
            if (level != null)
                for (PropertyInfo info : level)
                    if (info != null && matchesDataPathSegment(info, segments.get(i)))
                    {
                        current = info;
                        break;
                    }
            if (current == null && i == 0)
            {
                // Корневые строки могут не прийти от провайдера — берём их у службы связей.
                AbstractFormAttribute attribute = ItemsTree.attributeByName(form.getAttributes(),
                    segments.get(0));
                com._1c.g5.v8.dt.form.service.datasourceinfo.IDataSourceInfoAssociationService service =
                    Global.getOsgiService(
                        com._1c.g5.v8.dt.form.service.datasourceinfo.IDataSourceInfoAssociationService.class);
                if (attribute != null && service != null)
                    current = service.findPropertyInfo(form, attribute);
            }
            if (current == null)
                return null;
            if (i == segments.size() - 1)
                return current;
            PropertyInfo node = current;
            level = registry.getPropertyInfoProvider(node)
                .map(provider -> provider.getPropertyInfo(node)).orElse(java.util.List.of());
        }
        return null;
    }

    private static boolean matchesDataPathSegment(PropertyInfo info, String segment)
    {
        return segment != null && (segment.equalsIgnoreCase(info.getName())
            || segment.equalsIgnoreCase(info.getNameRu()));
    }

    /**
     * Параметризованное открытие формы (к реквизиту, элементу, событию) обязано показать вкладку
     * формы: редактор мог быть уже открыт на вкладке «Модуль», а {@code openEditor} её не переключает.
     */
    private static void activateFormPage(IEditorPart activeEditor, FormEditorPage page)
    {
        if (activeEditor instanceof FormEditor formEditor && page != null
            && formEditor.getActivePageInstance() != page)
            formEditor.setActivePage(page.getId());
    }

    /**
     * Двойной клик по проблеме в запросе динамического списка (панель «Проблемы»): открывает
     * форму, окно настроек списка и выделяет фрагмент проблемы в тексте запроса.
     *
     * @return {@code true}, если проблема относится к динамическому списку формы
     */
    static boolean revealDynamicListQueryProblem(IWorkbenchPage workbenchPage,
        com._1c.g5.v8.dt.validation.marker.Marker marker)
    {
        Object[] target = marker.provideObject((Function<EObject, Object[]>)object ->
        {
            boolean inExtInfo = false;
            for (EObject current = object; current != null; current = current.eContainer())
            {
                if (current instanceof DynamicListExtInfo)
                    inExtInfo = true;
                else if (current instanceof FormAttribute attribute)
                {
                    if (!inExtInfo || attribute.getName() == null)
                        return null;
                    for (EObject top = attribute.eContainer(); top != null; top = top.eContainer())
                        if (top instanceof Form form)
                            return new Object[] { EcoreUtil.getURI(form).toString(), attribute.getName(),
                                form.getMdForm() };
                    return null;
                }
            }
            return null;
        });
        var extra = marker.getExtraInfo();
        int offset = extra == null ? -1
            : extra.getIntOrDefault(com._1c.g5.v8.dt.validation.marker.StandardExtraInfo.TEXT_OFFSET, -1);
        int length = extra == null ? 0
            : extra.getIntOrDefault(com._1c.g5.v8.dt.validation.marker.StandardExtraInfo.TEXT_LENGTH, 0);
        int line = extra == null ? 1
            : extra.getIntOrDefault(com._1c.g5.v8.dt.validation.marker.StandardExtraInfo.TEXT_LINE, 1);
        if (target == null || workbenchPage == null)
            return false;
        int generation = ++externalGoToGeneration;
        if (target[2] instanceof com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm)
        {
            try
            {
                new OpenHelper(workbenchPage).openEditor(basicForm);
            }
            catch (RuntimeException e)
            {
                // Форму откроет штатная обработка двойного клика — дождёмся её ниже.
            }
        }
        DynamicListSettingsDialogHook.QueryMark query =
            new DynamicListSettingsDialogHook.QueryMark(offset, length, line, marker.getMessage());
        String formUri = (String)target[0];
        String attributeName = (String)target[1];
        // Окно открываем после штатной обработки двойного клика, которая тоже открывает форму.
        Display.getDefault().asyncExec(() -> awaitDynamicListQueryProblem(workbenchPage, formUri,
            attributeName, query, generation, 0));
        return true;
    }

    /** Редактор формы и ленивое дерево реквизитов создаются после открытия формы; ждём их. */
    private static void awaitDynamicListQueryProblem(IWorkbenchPage workbenchPage, String formUri,
        String attributeName, DynamicListSettingsDialogHook.QueryMark query, int generation, int attempt)
    {
        if (generation != externalGoToGeneration)
            return;
        IEditorPart activeEditor = workbenchPage.getActiveEditor();
        FormEditorPage page = activeEditor instanceof FormEditor editor ? findFormPage(editor) : null;
        Form model = page != null ? page.getModel() : null;
        boolean requested = model != null && formUri.equals(EcoreUtil.getURI(model).toString());
        if (requested)
            activateFormPage(activeEditor, page);
        Tree tree = requested ? getAttributesTree(page) : null;
        boolean ready = tree != null && !tree.isDisposed() && tree.getItemCount() > 0;
        FormAttribute attribute = null;
        if (ready)
        {
            for (AbstractFormAttribute candidate : model.getAttributes())
            {
                if (candidate instanceof FormAttribute formAttribute
                    && attributeName.equalsIgnoreCase(formAttribute.getName()))
                {
                    attribute = formAttribute;
                    break;
                }
            }
        }
        if (attribute != null)
        {
            FormAttribute found = attribute;
            Display display = page.getSite() != null ? page.getSite().getShell().getDisplay() : Display.getDefault();
            display.asyncExec(() -> ItemsTree.openDynamicListSettings(page, found, false, query));
            return;
        }
        if (attempt >= EXTERNAL_GO_TO_MAX_ATTEMPTS)
            return;
        Display.getDefault().timerExec(EXTERNAL_GO_TO_RETRY_MS, () -> awaitDynamicListQueryProblem(workbenchPage,
            formUri, attributeName, query, generation, attempt + 1));
    }

    /** Общий переход к полю панели «Свойства» для колонок редакторов формы и метаданных. */
    static void focusPropertyField(IWorkbenchPage workbenchPage, List<String> labels)
    {
        if (labels != null && !labels.isEmpty())
            ItemsTree.schedulePropertyFocus(workbenchPage, labels, 0);
    }

    /** Редактор, модель и ленивое дерево реквизитов создаются после открытия формы; ждём их. */
    private static void awaitFormAttributeAndGoTo(IWorkbenchPage workbenchPage,
        com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm, EObject sourceAttribute,
        int generation, int attempt)
    {
        if (generation != externalGoToGeneration)
            return;
        IEditorPart activeEditor = workbenchPage.getActiveEditor();
        FormEditorPage page = activeEditor instanceof FormEditor editor ? findFormPage(editor) : null;
        Form model = page != null ? page.getModel() : null;
        boolean requested = page != null && isRequestedForm(model, basicForm);
        if (requested)
            activateFormPage(activeEditor, page);
        Tree tree = requested ? getAttributesTree(page) : null;
        EObject actualSource = ContentUtil.getActualObject(sourceAttribute);
        MdObject metadata = actualSource instanceof MdObject mdObject ? mdObject : null;
        if (page != null && tree != null && !tree.isDisposed() && tree.getItemCount() > 0
            && metadata != null)
        {
            PropertyInfo attribute = AttributesDrop.reveal(page, tree, metadata);
            if (attribute != null)
            {
                Display display = page.getSite() != null ? page.getSite().getShell().getDisplay()
                    : Display.getDefault();
                display.asyncExec(() -> runExternalAttributeGoTo(page, generation, 0));
                return;
            }
            return;
        }
        if (attempt >= EXTERNAL_GO_TO_MAX_ATTEMPTS)
        {
            return;
        }
        Display.getDefault().timerExec(EXTERNAL_GO_TO_RETRY_MS,
            () -> awaitFormAttributeAndGoTo(workbenchPage, basicForm, sourceAttribute,
                generation, attempt + 1));
    }

    /**
     * Открывает форму, выделяет в дереве элементов владельца обработчика (элемент формы или
     * корень «Форма») и ставит ввод в поле его события {@code handler} в панели «Свойства» —
     * то же, что двойной клик по колонке обработчиков дерева, но для заданного обработчика.
     *
     * @param owner {@link Form} или {@link FormItem} — объекты модели, не редактора: сверяются по URI
     * @param basicForm нужна только для событий самой формы; элемент открывает {@link #openFormElement}
     */
    static void openFormEventHandler(IWorkbenchPage workbenchPage,
        com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm, EObject owner, EventHandler handler)
    {
        if (workbenchPage == null || owner == null || handler == null)
            return;
        if (owner instanceof FormItem)
        {
            // Элемент выделяет только общий путь открытия (цель во входе редактора) — своё
            // выделение после открытия затирается собственным выделением новой вкладки.
            ++externalGoToGeneration;
            if (openFormElement(workbenchPage, owner) != null)
                ItemsTree.scheduleEventFocus(workbenchPage, ItemsTree.eventLabels(handler), true, 0);
            return;
        }
        if (basicForm == null)
            return;
        int generation = ++externalGoToGeneration;
        try
        {
            new OpenHelper(workbenchPage).openEditor(basicForm);
        }
        catch (RuntimeException e)
        {
            return;
        }
        awaitFormEventHandler(workbenchPage, basicForm, owner, ItemsTree.eventLabels(handler), generation, 0);
    }

    private static void awaitFormEventHandler(IWorkbenchPage workbenchPage,
        com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm, EObject owner, List<String> eventNames,
        int generation, int attempt)
    {
        if (generation != externalGoToGeneration)
            return;
        IEditorPart activeEditor = workbenchPage.getActiveEditor();
        FormEditorPage page = activeEditor instanceof FormEditor editor ? findFormPage(editor) : null;
        Form model = page != null ? page.getModel() : null;
        boolean requested = isRequestedForm(model, basicForm);
        if (requested)
            activateFormPage(activeEditor, page);
        TreeViewer viewer = requested
            && Global.getField(page, "itemsViewer") instanceof TreeViewer v ? v : null; //$NON-NLS-1$
        Object row = viewer != null && viewer.getContentProvider() != null
            ? ItemsTree.findOwnerRow(viewer, owner) : null;
        if (row != null)
        {
            viewer.setSelection(new StructuredSelection(row), true);
            ItemsTree.focusEventField(page, eventNames);
            return;
        }
        if (attempt >= EXTERNAL_GO_TO_MAX_ATTEMPTS)
            return;
        Display.getDefault().timerExec(EXTERNAL_GO_TO_RETRY_MS,
            () -> awaitFormEventHandler(workbenchPage, basicForm, owner, eventNames, generation, attempt + 1));
    }

    private static boolean isRequestedForm(Form model,
        com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm)
    {
        if (model == null || basicForm == null)
            return false;
        com._1c.g5.v8.dt.metadata.mdclass.AbstractForm expected = basicForm.getForm();
        if (expected != null && expected.eIsProxy())
            expected = (com._1c.g5.v8.dt.metadata.mdclass.AbstractForm)EcoreUtil.resolve(expected,
                basicForm);
        return expected instanceof Form form && sameEObject(model, form);
    }

    private static boolean sameEObject(EObject first, EObject second)
    {
        if (first == null || second == null)
            return false;
        if (first == second)
            return true;
        try
        {
            return EcoreUtil.getURI(first).equals(EcoreUtil.getURI(second));
        }
        catch (RuntimeException e)
        {
            return false;
        }
    }

    /** Выделение доходит до группы действий асинхронно; вызываем «Перейти» реквизита формы. */
    private static void runExternalAttributeGoTo(FormEditorPage page, int generation, int attempt)
    {
        if (generation != externalGoToGeneration || page == null)
            return;
        Shell shell = aliveShell(page.getSite());
        if (shell == null)
            return;
        Object group = Global.getField(page, "attributeActionsGroup"); //$NON-NLS-1$
        if (group != null)
        {
            Global.invoke(group, "calculateAvailablesGoToTtems"); //$NON-NLS-1$
            Global.invokeVoid(group, "runGoToAction"); //$NON-NLS-1$
            return;
        }
        if (attempt >= EXTERNAL_GO_TO_MAX_ATTEMPTS)
        {
            return;
        }
        shell.getDisplay().timerExec(EXTERNAL_GO_TO_RETRY_MS,
            () -> runExternalAttributeGoTo(page, generation, attempt + 1));
    }

    // -----------------------------------------------------------------------
    // Клик по заголовку эскиза формы (WYSIWYG)
    // -----------------------------------------------------------------------

    /**
     * Клик по верхней полосе эскиза формы выделяет корневой узел «Форма» в дереве элементов.
     *
     * <p><b>Почему по геометрии, а не по ответу рендера.</b> В нативном режиме hit-тест целиком
     * внутри процесса-визуализатора, и при промахе он <b>сохраняет прежнее выделение</b>,
     * возвращая его же id. Поэтому «клик мимо» и «повторный клик по уже выделенному элементу»
     * из Java неотличимы, а LWT-дерево эскиза пустое, и {@code getControlUnderPoint} всегда
     * даёт {@code null}. Единственная надёжная опора — координаты клика: полоса заголовка
     * лежит выше содержимого формы, отсчёт от её верхнего края, потому что эскиз рисуется
     * от точки (0,0) своего {@code WysiwygNativeComposite}.
     *
     * <p><b>Граница вычисляется, а не задаётся.</b> Высота заголовка динамическая: её рисует
     * сам визуализатор, зависит от масштаба, темы и состава формы, и в модели раскладки её
     * нет — у {@code HippoLayElementBase} только grid-ограничения без координат. Поэтому
     * граница берётся как наименьший {@code y} фактических прямоугольников элементов верхнего
     * уровня ({@link #contentTop}); если границы недоступны, обработчик не делает ничего.
     *
     * <p>Корень выделяется безусловно: полоса входит в область верхнего элемента, поэтому
     * «пустоты» не бывает. Чтобы в дереве не мигал элемент до переключения на корень,
     * обработчик перед {@code setSelection} вызывает {@code rebuild(false)} у эскиза —
     * перестроение без события снимает выделение элемента с эскиза и не трогает дерево
     * (у события нет id, {@code notifySelection} не вызывается).
     */
    private static final class WysiwygHeaderClick
    {
        /** Сдвиг мыши между нажатием и отпусканием, выше которого это перетаскивание. */
        private static final int DRAG_THRESHOLD_PX = 3;

        /**
         * Высота полосы заголовка от верхнего края эскиза. Значение подобрано для масштаба
         * 100%: вычислить настоящую высоту нельзя — её рисует нативный визуализатор, в модели
         * раскладки координат нет, а LWT-дерево эскиза в этом режиме пустое, поэтому
         * {@code getRelatedControl}/{@code getBoundsRelativeWysiwygRoot} возвращают
         * {@code null} для всех элементов. При крупном масштабе полоса окажется занижена —
         * клик по нижней части заголовка тогда просто ничего не сделает.
         */
        private static final int HEADER_BAND_PX = 32;

        /** Шаг опроса и предельное время ожидания асинхронного перестроения эскиза. */
        private static final int POLL_INTERVAL_MS = 25;
        private static final int POLL_TIMEOUT_MS = 3000;

        /**
         * Сколько опросов подряд {@code hippoSession} должна держаться без изменений, чтобы считать
         * перестроение завершённым. Клик по эскизу запускает два перестроения
         * (см. {@code WysiwygNativeHandler.mouseUp}); реакция на первое даёт «через раз» —
         * второе перестроение перекрывает выделение корня элементом.
         */
        private static final int STABLE_POLLS = 4;

        /** Точка нажатия ЛКМ в эскизе; {@code null} — подходящего нажатия не было. */
        private static Point downPoint;

        /** Номер последнего клика: обработка более раннего прекращается. */
        private static int clickGeneration;

        private WysiwygHeaderClick() {}

        static void install(Display display)
        {
            display.addFilter(SWT.MouseDown, WysiwygHeaderClick::onMouseDown);
            display.addFilter(SWT.MouseUp, WysiwygHeaderClick::onMouseUp);
        }

        private static void onMouseDown(Event e)
        {
            downPoint = e.button == 1 && isWysiwyg(e.widget) ? new Point(e.x, e.y) : null;
            if (downPoint != null)
                traceMouse(e, "mouse.down", true); //$NON-NLS-1$
        }

        private static void traceMouse(Event event, String phase, boolean matchedDown)
        {
            try
            {
                String timing = mouseClock(event);
                Global.tempLog(Preview.REBUILD_LOG, phase + " x=" + event.x + " y=" + event.y //$NON-NLS-1$ //$NON-NLS-2$
                    + " header=" + (event.y < HEADER_BAND_PX) //$NON-NLS-1$
                    + " focused=" + ((Control)event.widget).isFocusControl() //$NON-NLS-1$
                    + " matchedDown=" + matchedDown + " widget=" //$NON-NLS-1$ //$NON-NLS-2$
                    + Integer.toHexString(System.identityHashCode(event.widget)) + " " + timing); //$NON-NLS-1$
            }
            catch (RuntimeException e)
            {
                // Временная диагностика не должна прерывать обработку клика.
            }
        }

        private static String mouseClock(Event event)
        {
            String timestamp = "swtEventTick=" + Integer.toUnsignedString(event.time); //$NON-NLS-1$
            if (!Platform.OS_WIN32.equals(Platform.getOS()) || event.time == 0)
                return timestamp + " queueMs=unavailable"; //$NON-NLS-1$
            if (Preview.REBUILD_STACK.walk(frames -> frames.limit(18).anyMatch(frame ->
                FormEditorHook.class.getName().equals(frame.getClassName()) && "simulateLeftClick".equals(frame.getMethodName())))) //$NON-NLS-1$
                return timestamp + " queueMs=synthetic"; //$NON-NLS-1$
            try
            {
                // SWT Win32 берёт Event.time из GetMessageTime. Вычитание int сохраняет разность при переполнении.
                int now = Kernel32.INSTANCE.GetTickCount();
                return timestamp + " handlerTick=" + Integer.toUnsignedString(now) + " queueMs=" + (now - event.time); //$NON-NLS-1$ //$NON-NLS-2$
            }
            catch (RuntimeException | LinkageError error)
            {
                return timestamp + " queueMs=unavailable clockError=" + error.getClass().getSimpleName(); //$NON-NLS-1$
            }
        }

        private static void onMouseUp(Event e)
        {
            Point down = downPoint;
            downPoint = null;

            if (e.button != 1 || !isWysiwyg(e.widget))
                return;
            traceMouse(e, "mouse.up", down != null); //$NON-NLS-1$
            if (down == null)
                return;
            if (Math.abs(e.x - down.x) > DRAG_THRESHOLD_PX
                    || Math.abs(e.y - down.y) > DRAG_THRESHOLD_PX)
                return; // перетаскивание, а не клик
            if (e.y >= HEADER_BAND_PX)
                return; // ниже полосы заголовка

            FormEditorPage page = FormEditor.getActiveFormEditorPage();
            Object representation = getRepresentation(page);
            Display display = e.display;
            if (representation == null || display == null || display.isDisposed())
                return;

            // Display-фильтр отрабатывает до слушателя WysiwygNativeHandler, поэтому здесь
            // ещё видно состояние «до клика». Перестроение асинхронно
            // (rebuild -> MappingController.getMappingRootAsync), поэтому результат клика
            // читается не сразу, а после смены hippoSession: её переприсваивает задача рендера.
            Object sessionBefore = Global.getField(representation, "hippoSession"); //$NON-NLS-1$
            int generation = ++clickGeneration;
            awaitRebuild(page, representation, sessionBefore, display, generation, 0,
                    sessionBefore, 0, () -> onClickProcessed(page, representation));
        }

        private static void onClickProcessed(FormEditorPage page, Object representation)
        {
            // Нативный рендер относит клик по полосе заголовка к верхнему элементу формы
            // (полоса входит в его область), поэтому «пустоты» здесь не бывает — выделяем корень
            // безусловно. Плата: верхние пиксели самого верхнего элемента тоже попадают под полосу.
            //
            // Сначала перестроение без события снимает выделение элемента с эскиза
            // (rebuild(false) не трогает дерево: у события нет id, notifySelection не вызывается),
            // чтобы в дереве не мигал элемент до переключения на корень.
            Global.invokeVoid(representation, "rebuild", false); //$NON-NLS-1$
            Form form = page.getModel();
            if (form != null)
                page.setSelection(FormEditorComponent.ITEMS, false, form);
        }

        /**
         * Ждёт, пока асинхронное перестроение эскиза завершится: {@code hippoSession} сменится и
         * продержится без изменений {@value #STABLE_POLLS} опросов подряд. После обработки
         * клика EDT может запланировать ещё одно перестроение для подсветки выделения.
         */
        private static void awaitRebuild(FormEditorPage page, Object representation,
                Object sessionBefore, Display display, int generation, int elapsedMs,
                Object prevSession, int stablePolls, Runnable onFinished)
        {
            if (generation != clickGeneration || display.isDisposed() || page.getSite() == null)
                return; // подоспел более свежий клик либо редактор уже закрыт

            Object session = Global.getField(representation, "hippoSession"); //$NON-NLS-1$
            if (session == sessionBefore)
            {
                if (elapsedMs >= POLL_TIMEOUT_MS)
                    return;
                display.timerExec(POLL_INTERVAL_MS, () -> awaitRebuild(page, representation,
                        sessionBefore, display, generation, elapsedMs + POLL_INTERVAL_MS,
                        session, 0, onFinished));
                return;
            }
            if (stablePolls >= STABLE_POLLS)
            {
                onFinished.run();
                return;
            }
            if (elapsedMs >= POLL_TIMEOUT_MS)
                return;
            int nextStable = session == prevSession ? stablePolls + 1 : 0;
            display.timerExec(POLL_INTERVAL_MS, () -> awaitRebuild(page, representation,
                    sessionBefore, display, generation, elapsedMs + POLL_INTERVAL_MS,
                    session, nextStable, onFinished));
        }

        /**
         * Верхняя граница содержимого эскиза: наименьший {@code y} среди прямоугольников
         * элементов верхнего уровня. Всё, что выше, — полоса заголовка. Высоту заголовка
         * рисует сам визуализатор, в модели раскладки её нет (у {@code HippoLayElementBase}
         * только grid-ограничения), поэтому она и вычисляется от фактических границ.
         *
         * @return граница в координатах эскиза, либо {@code -1}, если границы недоступны
         */
        private static int contentTop(FormEditorPage page, Object representation)
        {
            Form form = page.getModel();
            if (form == null)
                return -1;

            int top = Integer.MAX_VALUE;
            for (FormItem item : topLevelItems(form))
            {
                Rectangle bounds = itemBounds(representation, item);
                if (bounds != null && bounds.height > 0)
                    top = Math.min(top, bounds.y);
            }
            return top == Integer.MAX_VALUE ? -1 : top;
        }

        /** Элементы верхнего уровня формы, включая автоматическую командную панель. */
        private static List<FormItem> topLevelItems(Form form)
        {
            List<FormItem> items = new ArrayList<>(form.getItems());
            if (form.getAutoCommandBar() != null)
                items.add(form.getAutoCommandBar());
            return items;
        }

        /** Прямоугольник элемента в координатах эскиза, либо {@code null}. */
        private static Rectangle itemBounds(Object representation, FormItem item)
        {
            Object control = Global.invoke(representation, "getRelatedControl", item); //$NON-NLS-1$
            if (control == null)
                return null;
            Object bounds = Global.invoke(representation, "getBoundsRelativeWysiwygRoot", control); //$NON-NLS-1$
            return bounds instanceof Rectangle rect ? rect : null;
        }

        /** Представление WYSIWYG активной страницы редактора формы, либо {@code null}. */
        private static Object getRepresentation(FormEditorPage page)
        {
            if (page == null)
                return null;
            Object viewer = Global.getField(page, "wysiwygViewer"); //$NON-NLS-1$
            return viewer == null ? null : Global.getField(viewer, "wysiwygRepresentation"); //$NON-NLS-1$
        }

        private static boolean isWysiwyg(Widget widget)
        {
            return widget instanceof Composite
                    && WYSIWYG_CLASS.equals(widget.getClass().getSimpleName());
        }
    }

    // -----------------------------------------------------------------------
    // Правый клик — выбор элемента формы
    // -----------------------------------------------------------------------

    private static void handleMouseDown(Event e)
    {
        if (e.button != 3)
            return;
        if (!(e.widget instanceof Composite composite))
            return;
        if (!WYSIWYG_CLASS.equals(composite.getClass().getSimpleName()))
            return;

        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        prepareWysiwygForSimulateLeftClick(page);
        simulateLeftClick(composite, e.x, e.y);
    }

    /**
     * EDT 2026.1.2 (#2304): синтетический ЛКМ по уже выделенному в эскизе элементу сбрасывает
     * выделение на «Форма». {@code rebuild(false)} снимает выделение только с эскиза (дерево не
     * трогается — см. {@link WysiwygHeaderClick}), после чего {@link #simulateLeftClick} снова
     * выбирает элемент под курсором для контекстного меню.
     */
    private static void prepareWysiwygForSimulateLeftClick(FormEditorPage page)
    {
        if (page == null || !isEdt2026OrLater() || selectedFormItem(page) == null)
            return;
        Object representation = wysiwygRepresentation(page);
        if (representation != null)
            Global.invokeVoid(representation, "rebuild", false); //$NON-NLS-1$
    }

    /** {@code true}, если бандл form.ui EDT 2026 (major {@code >= 23}). */
    private static boolean isEdt2026OrLater()
    {
        Bundle formUi = Platform.getBundle("com._1c.g5.v8.dt.form.ui"); //$NON-NLS-1$
        org.osgi.framework.Version version = formUi != null ? formUi.getVersion() : null;
        return version != null && version.getMajor() >= 23;
    }

    /** Текущий элемент формы в дереве элементов; {@code null} — корень «Форма» или пусто. */
    private static FormItem selectedFormItem(FormEditorPage page)
    {
        if (page == null)
            return null;
        Object viewerObj = Global.getField(page, "itemsViewer"); //$NON-NLS-1$
        if (!(viewerObj instanceof TreeViewer viewer))
            return null;
        ISelection selection = viewer.getSelection();
        if (!(selection instanceof IStructuredSelection structured) || structured.isEmpty())
            return null;
        return ItemsTree.domainItem(structured.getFirstElement());
    }

    /** Представление WYSIWYG страницы редактора формы. */
    private static Object wysiwygRepresentation(FormEditorPage page)
    {
        if (page == null)
            return null;
        Object viewer = Global.getField(page, "wysiwygViewer"); //$NON-NLS-1$
        return viewer == null ? null : Global.getField(viewer, "wysiwygRepresentation"); //$NON-NLS-1$
    }

    /**
     * Посылает синтетическую пару MouseDown/MouseUp левой кнопки на виджет,
     * чтобы EDT выбрал элемент формы под курсором до открытия контекстного меню.
     */
    private static void simulateLeftClick(Composite widget, int x, int y)
    {
        if (widget.isDisposed())
            return;

        Event down = new Event();
        down.type   = SWT.MouseDown;
        down.button = 1;
        down.x      = x;
        down.y      = y;
        down.count  = 1;
        widget.notifyListeners(SWT.MouseDown, down);

        Event up = new Event();
        up.type   = SWT.MouseUp;
        up.button = 1;
        up.x      = x;
        up.y      = y;
        up.count  = 1;
        widget.notifyListeners(SWT.MouseUp, up);
    }

    // -----------------------------------------------------------------------
    // Двойной клик — «Свойства» (WYSIWYG и дерево реквизитов)
    // -----------------------------------------------------------------------

    private static void handleMouseDoubleClick(Event e)
    {
        if (e.button != 1)
            return;

        if (e.widget instanceof Tree tree)
        {
            FormEditorPage page = FormEditor.getActiveFormEditorPage();
            Tree attrTree = page != null ? getAttributesTree(page) : null;
            if (page != null && tree == attrTree)
            {
                handleAttributesTreeDoubleClick(e, page, tree);
                return;
            }
            if (page != null && Global.getField(page, "standardCommandsViewer") //$NON-NLS-1$
                instanceof TreeViewer viewer && viewer.getTree() == tree)
            {
                handleStandardCommandUsageDoubleClick(e, page, viewer, tree);
                return;
            }
        }

        if (e.widget instanceof org.eclipse.swt.widgets.Table table)
        {
            FormEditorPage page = FormEditor.getActiveFormEditorPage();
            if (page != null && Global.getField(page, "formCommandsViewer") instanceof TableViewer viewer //$NON-NLS-1$
                && viewer.getTable() == table)
            {
                FormCommandsIcons.handleUsageDoubleClick(e, page, viewer, table);
                handleFormListDoubleClick(e, page, viewer, table);
                return;
            }
            if (page != null && Global.getField(page, "parametersViewer") instanceof TableViewer viewer //$NON-NLS-1$
                && viewer.getTable() == table)
            {
                handleFormListDoubleClick(e, page, viewer, table);
                return;
            }
        }

        if (!(e.widget instanceof Composite))
            return;
        if (!WYSIWYG_CLASS.equals(e.widget.getClass().getSimpleName()))
            return;

        Display display = e.display;
        if (display == null || display.isDisposed())
            return;
        display.asyncExec(FormEditorHook::runWysiwygDoubleClickActions);
    }

    /**
     * Двойной клик по строке списка параметров/команд формы. Выделение строки уже ставит штатный
     * клик; как и в навигаторе, остаётся только активировать панель «Свойства» после события UI —
     * без подсовывания объекта и без повторных попыток.
     */
    private static void handleFormListDoubleClick(Event event, FormEditorPage page,
        TableViewer viewer, org.eclipse.swt.widgets.Table table)
    {
        org.eclipse.swt.widgets.TableItem row = table.getItem(new Point(event.x, event.y));
        if (row == null || row.isDisposed() || !(row.getData() instanceof EObject target))
            return;
        if (!(target instanceof FormParameter || target instanceof FormCommand))
            return;
        // Иконка использования команды обрабатывается FormCommandsIcons (штатный «Перейти»).
        if (target instanceof FormCommand && table.getColumnCount() > 1
            && row.getBounds(1).contains(event.x, event.y))
            return;
        event.doit = false;
        Object selected = viewer.getStructuredSelection().getFirstElement();
        if (!(selected instanceof EObject current) || !sameEObject(current, target))
            viewer.setSelection(new StructuredSelection(row.getData()), false);
        OpenHelperAttributePropertiesHook.scheduleActivateProperties();
    }

    /**
     * Стандартные реквизиты метаданных — перехват dblclick: «Свойства» без {@code runEditAction}
     * (он подставляет {@code DbViewFieldDef} и очищает property sheet).
     */
    private static void handleAttributesTreeDoubleClick(Event e, FormEditorPage page, Tree tree)
    {
        TreeItem row = FormTreeInteraction.rowAt(tree, e.x, e.y);
        int columnIndex = FormTreeInteraction.columnAtX(tree, e.x);
        if (columnIndex >= 0 && columnIndex < tree.getColumnCount()
            && tree.getColumn(columnIndex).getText().isEmpty()
            && !Boolean.TRUE.equals(tree.getColumn(columnIndex)
                .getData(AttributesExtraColumns.KEY_FUNCTIONAL_OPTIONS_COLUMN))
            && row != null && row.getData() instanceof PropertyInfo info)
        {
            e.doit = false;
            Display display = e.display;
            if (display != null && !display.isDisposed())
                display.asyncExec(() -> {
                    Object viewer = Global.getField(page, "attributesViewer"); //$NON-NLS-1$
                    if (viewer instanceof TreeViewer treeViewer && !treeViewer.getControl().isDisposed())
                    {
                        treeViewer.setSelection(new StructuredSelection(info), false);
                        display.asyncExec(() -> runAttributeUsageGoTo(page));
                    }
                });
            return;
        }

        PropertyInfo selected = getSelectedPropertyInfo(tree);

        // Поле реквизита-списка: настройки списка с активным полем набора данных (#1007).
        // Только при «Произвольный запрос»: без него полей набора данных в настройках нет.
        FormAttribute listAttribute = null;
        PropertyInfo listField = null;
        for (PropertyInfo cur = selected, below = null; cur != null; below = cur, cur = parentPropertyInfo(cur))
        {
            if (cur.getSource() instanceof FormAttribute attribute
                && attribute.getExtInfo() instanceof DynamicListExtInfo extInfo)
            {
                if (below != null && extInfo.isCustomQuery())
                {
                    listAttribute = attribute;
                    listField = below;
                }
                break;
            }
        }
        Global.tempLog("dl-field-reveal", "attrTree dblclick selected=" //$NON-NLS-1$ //$NON-NLS-2$
            + (selected == null ? "null" : selected.getName()) + " listAttribute=" //$NON-NLS-1$ //$NON-NLS-2$
            + (listAttribute == null ? "null" : listAttribute.getName()) + " field=" //$NON-NLS-1$ //$NON-NLS-2$
            + (listField == null ? "null" : listField.getName())); //$NON-NLS-1$
        if (listAttribute != null)
        {
            e.doit = false;
            Display listDisplay = e.display;
            if (listDisplay != null && !listDisplay.isDisposed())
            {
                FormAttribute attributeFinal = listAttribute;
                String[] names = { listField.getName(), listField.getNameRu() };
                listDisplay.asyncExec(() -> ItemsTree.openDynamicListFieldSettings(page, attributeFinal, false, names));
            }
            return;
        }

        if (selected == null || isUserFormAttribute(selected))
            return;

        Object edtSource = resolveEdtPropertySource(selected);
        if (stockEdtHandlesPropertyDoubleClick(edtSource))
            return;

        e.doit = false;
        Display display = e.display;
        if (display == null || display.isDisposed())
            return;
        FormEditorPage pageFinal = page;
        PropertyInfo selectedFinal = selected;
        display.asyncExec(() -> runMetadataPropertyDoubleClickActions(pageFinal, selectedFinal));
    }

    /** Двойной клик в колонке «Использование» повторяет штатную команду «Перейти». */
    private static void runAttributeUsageGoTo(FormEditorPage page)
    {
        if (page == null || page.getSite() == null)
            return;
        Object group = Global.getField(page, "attributeActionsGroup"); //$NON-NLS-1$
        if (group != null)
        {
            Global.invoke(group, "calculateAvailablesGoToTtems"); //$NON-NLS-1$
            Global.invokeVoid(group, "runGoToAction"); //$NON-NLS-1$
        }
    }

    /** Колонка «Использование» стандартных команд — штатный переход к связанному элементу. */
    private static void handleStandardCommandUsageDoubleClick(Event event, FormEditorPage page,
        TreeViewer viewer, Tree tree)
    {
        if (tree.isDisposed() || tree.getColumnCount() < 2
            || FormTreeInteraction.columnAtX(tree, event.x) != 1)
            return;
        TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
        if (row == null || row.isDisposed() || !(row.getData() instanceof FormStandardCommand command))
            return;
        event.doit = false;
        tree.getDisplay().asyncExec(() -> {
            if (tree.isDisposed() || page.getSite() == null)
                return;
            viewer.setSelection(new StructuredSelection(command), false);
            tree.getDisplay().asyncExec(() -> {
                if (tree.isDisposed() || page.getSite() == null)
                    return;
                Object group = Global.getField(page, "standardCommandActionsGroup"); //$NON-NLS-1$
                if (group != null)
                {
                    Global.invoke(group, "calculateAvailablesGoToTtems"); //$NON-NLS-1$
                    Global.invokeVoid(group, "runGoToAction"); //$NON-NLS-1$
                }
            });
        });
    }

    /**
     * «Свойства» для поля метаданных: {@link StandardAttributeProxy} в штатный
     * {@code setSelectionAndNavigateToProperties} (без {@code OpenHelper}).
     */
    private static void runMetadataPropertyDoubleClickActions(
            FormEditorPage page, PropertyInfo selected)
    {
        if (!PlatformUI.isWorkbenchRunning() || page == null || selected == null)
            return;

        EObject metadataTarget = resolveMetadataPropertyEObject(selected);
        if (metadataTarget == null)
            return;

        Object propertySheetTarget = metadataTarget;
        if (metadataTarget instanceof StandardAttribute standardAttribute)
        {
            StandardAttributeProxy proxy = createStandardAttributeProxy(standardAttribute);
            if (proxy == null)
                return;
            propertySheetTarget = proxy;
        }

        Object group = Global.getField(page, "attributeActionsGroup"); //$NON-NLS-1$
        if (group == null)
            return;

        ShowPropertiesHandler.run(page.getSite());
        Global.invokeVoid(group, "setSelectionAndNavigateToProperties", //$NON-NLS-1$
                new StructuredSelection(propertySheetTarget));
    }

    /** Повторяет {@code FormEditorPage.lambda$9}: ShowProperties + Edit. */
    private static void runWysiwygDoubleClickActions()
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;

        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        if (page == null)
            return;

        Object groupObj = Global.getField(page, "itemsActionsGroup"); //$NON-NLS-1$
        if (!(groupObj instanceof FormItemActionsGroup group))
            return;

        var provider = page.getSite().getSelectionProvider();
        ISelection selection = provider != null ? provider.getSelection() : null;
        if (selection == null || selection.isEmpty())
            return;

        ShowPropertiesHandler.run(page.getSite());

        IAction edit = group.getEditAction();
        if (edit != null)
            edit.run();
    }

    // -----------------------------------------------------------------------
    // Сортировка подменю «События»
    // -----------------------------------------------------------------------

    private static void handleMenuDetect(Event e)
    {
        if (!(e.widget instanceof Control))
            return;
        Control control = (Control) e.widget;

        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        Tree attrTree = page != null ? getAttributesTree(page) : null;

        if (control instanceof Tree tree)
        {
            Menu swtMenu = tree.getMenu();
            if (swtMenu == null || swtMenu.isDisposed())
                return;
            if (page != null && tree == attrTree)
            {
                hookAttributesMenu(tree, swtMenu);
                return;
            }
            if (tree.getData(GlobalCommandsProperties.KEY_HOOKED) != null)
            {
                hookGlobalCommandsMenu(tree, swtMenu);
                return;
            }
            hookEventsOrderOnMenu(swtMenu);
            if (tree.getData(ItemsTree.KEY_HOOKED) != null)
                GroupItemsCommand.hookMenu(tree, swtMenu);
            return;
        }

        if (control instanceof org.eclipse.swt.widgets.Table table && page != null
            && Global.getField(page, "formCommandsViewer") instanceof TableViewer commandsViewer //$NON-NLS-1$
            && commandsViewer.getTable() == table)
        {
            Menu tableMenu = table.getMenu();
            if (tableMenu != null && !tableMenu.isDisposed())
                OpenCommandHandler.hookMenu(page, commandsViewer, tableMenu);
            return;
        }

        if (!isWysiwygControl(control))
            return;

        Menu swtMenu = resolveContextMenu(control);
        if (swtMenu == null)
            return;
        hookEventsOrderOnMenu(swtMenu);
    }

    /**
     * Навешивает listener на корневое SWT-меню: после показа ищем «События»
     * и подключаем сортировку. Меню предпросмотра создаётся заново на каждый
     * {@code mouseDown}, поэтому маркер ставится на конкретный экземпляр {@link Menu}.
     */
    private static void hookEventsOrderOnMenu(Menu swtMenu)
    {
        if (Boolean.TRUE.equals(swtMenu.getData(HOOK_MARKER)))
            return;
        swtMenu.setData(HOOK_MARKER, Boolean.TRUE);

        swtMenu.addMenuListener(new MenuAdapter()
        {
            @Override
            public void menuShown(MenuEvent me)
            {
                onFormItemsMenuShown((Menu) me.widget);
            }
        });
    }

    /**
     * Корневое меню уже построено — ищем каскад «События» и подключаем сортировку
     * к его JFace MenuManager.
     */
    private static void onFormItemsMenuShown(Menu menu)
    {
        if (menu == null || menu.isDisposed())
            return;

        MenuManager eventsMenu = findEventsMenuManager(menu);
        if (eventsMenu != null)
            hookEventsMenuManager(eventsMenu);
        addComfortSubmenu(menu);
    }

    /**
     * Подменю «Комфорт» в контекстном меню дерева элементов формы. Сам пункт
     * «Свернуть все другие» добавляет {@link ComfortSubmenuHelper#findOrCreateComfortSubmenu}
     * — он же следит за порядком пунктов, если их станет больше.
     */
    private static void addComfortSubmenu(Menu menu)
    {
        Control focused = menu.getDisplay().getFocusControl();
        if (!(focused instanceof Tree tree) || tree.isDisposed()
            || tree.getData(ItemsTree.KEY_HOOKED) == null)
            return;
        Menu comfortSub = ComfortSubmenuHelper.findOrCreateComfortSubmenu(menu, tree.getShell());
        ItemsTree.ensureExpandAllItem(comfortSub);
    }

    /** {@code WysiwygNativeComposite} или потомок (MenuDetect может прийти с дочернего). */
    private static boolean isWysiwygControl(Control control)
    {
        for (Control c = control; c != null; c = c.getParent())
        {
            if (WYSIWYG_CLASS.equals(c.getClass().getSimpleName()))
                return true;
        }
        return false;
    }

    /** Меню на контроле или ближайшем предке (как ищет SWT при MenuDetect). */
    private static Menu resolveContextMenu(Control control)
    {
        for (Control c = control; c != null; c = c.getParent())
        {
            Menu menu = c.getMenu();
            if (menu != null && !menu.isDisposed())
                return menu;
        }
        return null;
    }

    /**
     * Ищет MenuManager подменю «События»: через каскад SWT (если уже создан)
     * или через items корневого JFace MenuManager (submenu часто ленивый).
     */
    private static MenuManager findEventsMenuManager(Menu menu)
    {
        for (MenuItem item : menu.getItems())
        {
            if (item.isDisposed() || (item.getStyle() & SWT.CASCADE) == 0)
                continue;
            if (!isEventsMenuText(item.getText()))
                continue;

            Menu subMenu = item.getMenu();
            if (subMenu != null && !subMenu.isDisposed())
            {
                Object data = subMenu.getData(JFACE_MANAGER_KEY);
                if (data instanceof MenuManager)
                    return (MenuManager) data;
            }
            break;
        }

        Object rootData = menu.getData(JFACE_MANAGER_KEY);
        if (rootData instanceof MenuManager)
            return findEventsSubMenuInManager((MenuManager) rootData);
        return null;
    }

    private static MenuManager findEventsSubMenuInManager(MenuManager root)
    {
        for (IContributionItem item : root.getItems())
        {
            if (!(item instanceof MenuManager))
                continue;
            MenuManager sub = (MenuManager) item;
            if (isEventsMenuText(sub.getMenuText()))
                return sub;
        }
        return null;
    }

    private static void hookEventsMenuManager(MenuManager eventsMenu)
    {
        if (!hookedEventsMenus.add(eventsMenu))
            return;
        eventsMenu.addMenuListener(FormEditorHook::onEventsMenuAboutToShow);
    }

    /** Синхронно, до заполнения SWT-меню: разворачиваем compound и сортируем. */
    private static void onEventsMenuAboutToShow(IMenuManager eventsMenu)
    {
        sortEventItems(eventsMenu);
    }

    // -----------------------------------------------------------------------
    // «Показать в навигаторе» — дерево реквизитов формы
    // -----------------------------------------------------------------------

    private static void hookAttributesMenu(Tree tree, Menu menu)
    {
        hookNavigationMenu(tree, menu, ATTRIBUTES_HOOK_MARKER,
                () -> resolveMetadataNavigatorTarget(getSelectedPropertyInfo(tree)),
                () -> resolveMetadataOpenTarget(getSelectedPropertyInfo(tree)),
                "Показать объект-владелец в дереве навигатора", //$NON-NLS-1$
                "Открыть объект-владелец в редакторе", //$NON-NLS-1$
                () -> {
                    PropertyInfo selected = getSelectedPropertyInfo(tree);
                    if (selected == null)
                        return null;
                    PropertyInfo root = selected;
                    while (parentPropertyInfo(root) != null)
                        root = parentPropertyInfo(root);
                    boolean nested = root != selected;
                    FormEditorPage page = FormEditor.getActiveFormEditorPage();
                    // Коллекция/динамический список — реквизит, к которому привязана таблица формы.
                    if (!(root.getSource() instanceof FormAttribute attribute)
                        || (!nested && !isFormAttributeReferenceNode(selected)
                            && findAttributeTable(page, selected) == null))
                        return null;
                    return () -> showAttributeInGlobalCommands(FormEditor.getActiveFormEditorPage(),
                        attribute, selected);
                });
    }

    /** Первая таблица формы, привязанная к реквизиту (коллекции/динамическому списку); иначе {@code null}. */
    private static Table findAttributeTable(FormEditorPage page, PropertyInfo info)
    {
        Form form = page != null ? page.getModel() : null;
        if (form == null || info == null)
            return null;
        return findFormTableByPath(form, List.of(dataPathSegments(info, ScriptVariant.RUSSIAN),
            dataPathSegments(info, ScriptVariant.ENGLISH)));
    }

    /** Сегменты пути данных реквизита в заданном варианте языка; пусто, если пути нет. */
    private static List<String> dataPathSegments(PropertyInfo info, ScriptVariant variant)
    {
        try
        {
            AbstractDataPath path = info.getDataPath(variant);
            return path != null ? new ArrayList<>(path.getSegments()) : List.of();
        }
        catch (RuntimeException e)
        {
            Global.logError("FormEditorHook", "dataPathSegments", e); //$NON-NLS-1$ //$NON-NLS-2$
            return List.of();
        }
    }

    /**
     * Первая таблица формы, привязанная к реквизиту с данным путём (сегменты сравниваются без
     * учёта регистра, путь элемента может храниться в любом из двух вариантов языка).
     */
    private static Table findFormTableByPath(FormItemContainer container, List<List<String>> variants)
    {
        for (FormItem item : container.getItems())
        {
            if (item instanceof Table table && table.getDataPath() != null)
            {
                List<String> segments = table.getDataPath().getSegments();
                for (List<String> variant : variants)
                {
                    if (variant.size() == segments.size() && !variant.isEmpty()
                        && String.join(".", variant).equalsIgnoreCase(String.join(".", segments))) //$NON-NLS-1$ //$NON-NLS-2$
                        return table;
                }
            }
            if (item instanceof FormItemContainer child)
            {
                Table found = findFormTableByPath(child, variants);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    /**
     * Текст фильтра списка глобальных команд для вложенного реквизита. Если какой-то из его
     * предков — реквизит-коллекция/список, с которым связана таблица формы, то
     * {@code Элементы.<Таблица>.ТекущиеДанные.<путь внутри строки>}, иначе полное имя
     * («Объект.Контрагент»). Язык — вариант встроенного языка проекта. Для самой коллекции/списка
     * фильтр не строится — там активируется узел таблицы ({@link #selectElementsTableNode}).
     */
    private static String globalCommandsFilterText(FormEditorPage page, PropertyInfo nested)
    {
        ScriptVariant variant = formScriptVariant(page);
        boolean russian = variant == ScriptVariant.RUSSIAN;
        List<String> full = dataPathSegments(nested, variant);
        if (full.isEmpty())
            return null;
        Form form = page.getModel();
        for (PropertyInfo ancestor = parentPropertyInfo(nested); ancestor != null && form != null;
                ancestor = parentPropertyInfo(ancestor))
        {
            List<String> ancestorRu = dataPathSegments(ancestor, ScriptVariant.RUSSIAN);
            List<String> ancestorEn = dataPathSegments(ancestor, ScriptVariant.ENGLISH);
            Table table = findFormTableByPath(form, List.of(ancestorRu, ancestorEn));
            if (table == null)
                continue;
            List<String> ancestorOwn = russian ? ancestorRu : ancestorEn;
            if (ancestorOwn.size() > full.size())
                break;
            return String.join(".", russian ? "Элементы" : "Items", table.getName(), //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                russian ? "ТекущиеДанные" : "CurrentData", //$NON-NLS-1$ //$NON-NLS-2$
                String.join(".", full.subList(ancestorOwn.size(), full.size()))); //$NON-NLS-1$
        }
        return String.join(".", full); //$NON-NLS-1$
    }

    private static final int GLOBAL_COMMANDS_ATTEMPTS = 10;

    /**
     * Вкладка «Команды/Глобальные» и строка реквизита в дереве «Параметризуемые команды». Корневые
     * строки этого дерева — {@link ParameterizedAttributeItem}, у которых {@code getDomain()} —
     * сам реквизит формы. Дерево заполняется штатно, возможно после показа вкладки, поэтому
     * строка ищется с короткими повторами.
     */
    private static void showAttributeInGlobalCommands(FormEditorPage page, FormAttribute attribute,
        PropertyInfo selected)
    {
        Object viewerObj = page != null ? Global.getField(page, "parametrizedCommandsViewer") : null; //$NON-NLS-1$
        if (!(viewerObj instanceof TreeViewer viewer) || viewer.getTree().isDisposed())
            return;
        Tree tree = viewer.getTree();
        CTabItem attributesTab = formOwnerTab(formViewerControl(page, "attributesViewer"), null); //$NON-NLS-1$
        CTabFolder outer = attributesTab != null ? attributesTab.getParent() : null;
        activateTab(formOwnerTab(tree, outer)); // «Команды»
        activateTab(formOwnerTab(tree, null)); // «Глобальные» — ближайшая к дереву
        Table table = findAttributeTable(page, selected);
        if (table != null)
        {
            // Коллекция/динамический список: узел «Элементы.<Таблица>» — активировать и раскрыть.
            selectElementsTableNode(viewer, table.getName(), 0);
            return;
        }
        if (parentPropertyInfo(selected) != null)
        {
            // Вложенный реквизит: вместо выбора строки — фильтр по его имени в списке команд.
            String text = globalCommandsFilterText(page, selected);
            if (text != null)
                GlobalCommandsFilter.applyText(tree, text);
            return;
        }
        selectGlobalCommandsAttribute(viewer, attribute, 0);
    }

    /**
     * Узел таблицы формы в дереве «Параметризуемые» — дочерний узел группы «Элементы» (её строка —
     * не {@link ParameterizedAttributeItem}; класс группы внутренний, поэтому опознаётся так).
     * Группа раскрывается, чтобы созданы были дочерние строки, затем узел таблицы раскрывается и
     * выделяется. Имя узла сверяется без учёта регистра как с именем таблицы, так и с
     * {@code Элементы.<имя>}. Дерево может быть ещё не заполнено — повторы.
     */
    private static void selectElementsTableNode(TreeViewer viewer, String tableName, int attempt)
    {
        Tree tree = viewer.getTree();
        if (tree.isDisposed() || tableName == null)
            return;
        for (TreeItem group : tree.getItems())
        {
            if (group.getData() == null || group.getData() instanceof ParameterizedAttributeItem)
                continue;
            viewer.setExpandedState(group.getData(), true);
            for (TreeItem child : group.getItems())
            {
                if (!(child.getData() instanceof ParameterizedTableItem node))
                    continue;
                String name = node.getName();
                if (name != null && (name.equalsIgnoreCase(tableName)
                    || name.toLowerCase().endsWith("." + tableName.toLowerCase()))) //$NON-NLS-1$
                {
                    viewer.setExpandedState(node, true);
                    viewer.setSelection(new StructuredSelection(node), true);
                    tree.setFocus();
                    return;
                }
            }
        }
        if (attempt < GLOBAL_COMMANDS_ATTEMPTS)
            tree.getDisplay().timerExec(100, () -> selectElementsTableNode(viewer, tableName, attempt + 1));
    }

    private static void activateTab(CTabItem item)
    {
        if (item == null || item.isDisposed())
            return;
        CTabFolder folder = item.getParent();
        if (folder.getSelection() == item)
            return;
        folder.setSelection(item);
        // setSelection не рассылает SWT.Selection — сообщаем, как при клике по вкладке.
        Event event = new Event();
        event.item = item;
        folder.notifyListeners(SWT.Selection, event);
    }

    private static void selectGlobalCommandsAttribute(TreeViewer viewer, FormAttribute attribute, int attempt)
    {
        Tree tree = viewer.getTree();
        if (tree.isDisposed())
            return;
        for (TreeItem item : tree.getItems())
        {
            if (!(item.getData() instanceof ParameterizedAttributeItem row))
                continue;
            // domain у строк этого дерева не заполнен (null) — строка идентифицируется
            // именем реквизита, оно в форме уникально.
            if (attribute.getName() != null && attribute.getName().equals(row.getName()))
            {
                viewer.setExpandedState(row, true);
                viewer.setSelection(new StructuredSelection(row), true);
                tree.setFocus();
                return;
            }
        }
        if (attempt < GLOBAL_COMMANDS_ATTEMPTS)
            tree.getDisplay().timerExec(100,
                () -> selectGlobalCommandsAttribute(viewer, attribute, attempt + 1));
    }

    /** Объект для «Открыть объект»: само поле метаданных, иначе его владелец. */
    private static EObject resolveMetadataOpenTarget(PropertyInfo selected)
    {
        EObject metadata = resolveMetadataPropertyEObject(selected);
        return metadata != null ? metadata : resolveMetadataNavigatorTarget(selected);
    }

    /** Команда метаданных в «Глобальных командах» или «Командном интерфейсе». */
    private static EObject selectedGlobalCommand(Tree tree)
    {
        EObject domain = GlobalCommandsProperties.resolveSelectedDomain(tree);
        return domain != null ? ContentUtil.getActualObject(domain) : null;
    }

    private static void hookGlobalCommandsMenu(Tree tree, Menu menu)
    {
        hookNavigationMenu(tree, menu, GLOBAL_COMMANDS_HOOK_MARKER,
                () -> selectedGlobalCommand(tree), () -> selectedGlobalCommand(tree),
                "Показать общую команду в дереве навигатора", //$NON-NLS-1$
                "Открыть общую команду в редакторе", //$NON-NLS-1$
                null);
    }

    /**
     * Добавляет в контекстное меню дерева пункты «Открыть объект» и «Показать в навигаторе».
     * Цель считается при каждом показе меню — выделение уже другое.
     */
    private static void hookNavigationMenu(Tree tree, Menu menu, String marker,
            Supplier<EObject> navTarget, Supplier<EObject> openTarget, String navTooltip, String openTooltip,
            Supplier<Runnable> globalCommandsAction)
    {
        if (Boolean.TRUE.equals(menu.getData(marker)))
            return;
        menu.setData(marker, Boolean.TRUE);

        MenuAdapter listener = new MenuAdapter()
        {
            private final List<MenuItem> addedItems = new ArrayList<>(3);

            @Override
            public void menuShown(MenuEvent me)
            {
                Menu swtMenu = (Menu) me.widget;
                EObject nav = navTarget.get();
                EObject open = openTarget.get();
                int insertIndex = findMenuInsertIndex(swtMenu, PROPERTIES_MENU_TEXT);

                MenuItem separator = new MenuItem(swtMenu, SWT.SEPARATOR, insertIndex);
                addedItems.add(separator);

                MenuItem openItem = new MenuItem(swtMenu, SWT.PUSH, insertIndex + 1);
                openItem.setText(ITEM_TEXT_OPEN_OBJECT);
                ComfortSubmenuHelper.setMenuItemTooltip(openItem, openTooltip);
                openItem.setEnabled(open != null);
                openItem.addListener(SWT.Selection, ev -> openMetadataObject(open));
                addedItems.add(openItem);

                MenuItem showNav = new MenuItem(swtMenu, SWT.PUSH, insertIndex + 2);
                showNav.setText(ITEM_TEXT_SHOW_IN_NAVIGATOR);
                ComfortSubmenuHelper.setMenuItemTooltip(showNav, navTooltip);
                showNav.setEnabled(nav != null);
                showNav.addListener(SWT.Selection, ev -> showMetadataInNavigator(nav));
                addedItems.add(showNav);

                Runnable globalCommands = globalCommandsAction != null ? globalCommandsAction.get() : null;
                if (globalCommands != null)
                {
                    MenuItem globalItem = new MenuItem(swtMenu, SWT.PUSH, insertIndex + 3);
                    globalItem.setText(ITEM_TEXT_GLOBAL_COMMANDS);
                    ComfortSubmenuHelper.setMenuItemTooltip(globalItem,
                            "Перейти к реквизиту на вкладке «Команды/Глобальные», в дерево «Параметризуемые»"); //$NON-NLS-1$
                    globalItem.addListener(SWT.Selection, ev -> globalCommands.run());
                    addedItems.add(globalItem);
                }
            }

            @Override
            public void menuHidden(MenuEvent me)
            {
                List<MenuItem> toDispose = new ArrayList<>(addedItems);
                addedItems.clear();
                Display display = ((Menu) me.widget).getDisplay();
                display.asyncExec(() ->
                {
                    for (MenuItem item : toDispose)
                    {
                        if (!item.isDisposed())
                            item.dispose();
                    }
                });
            }
        };

        menu.addMenuListener(listener);
        tree.addDisposeListener(ev ->
        {
            if (!menu.isDisposed())
                menu.removeMenuListener(listener);
        });
    }

    /**
     * Пункт «Открыть обработчик» в контекстном меню списка «Команды формы». Выполняет штатную
     * команду EDT {@code gotoCommandEventHandler} (та же, что открывает обработчик из «Свойств»:
     * находит процедуру в модуле формы, а при её отсутствии создаёт по диалогу директивы) —
     * выделение подставляется в контекст выполнения, как в {@link FetchResultDialogHook}.
     */
    private static final class OpenCommandHandler
    {
        private static final String MARKER = "tormozit.formCommandsOpenHandlerHooked"; //$NON-NLS-1$

        private static final String COMMAND_ID = "com._1c.g5.v8.dt.form.ui.commands.gotoCommandEventHandler"; //$NON-NLS-1$

        private static final String ITEM_TEXT = "Открыть обработчик"; //$NON-NLS-1$

        static void hookMenu(FormEditorPage page, TableViewer viewer, Menu menu)
        {
            if (Boolean.TRUE.equals(menu.getData(MARKER)))
                return;
            menu.setData(MARKER, Boolean.TRUE);

            MenuAdapter listener = new MenuAdapter()
            {
                private final List<MenuItem> added = new ArrayList<>(1);

                @Override
                public void menuShown(MenuEvent me)
                {
                    Menu swtMenu = (Menu) me.widget;
                    FormCommand command = selectedCommand(viewer);
                    if (command == null)
                        return;
                    // Как у кнопки в дереве элементов (штатный CommandEventContributionItem):
                    // подпись — имя процедуры, а если оно не задано — «<Действие>».
                    String handlerName = handlerName(command);
                    MenuItem item = new MenuItem(swtMenu, SWT.PUSH, insertIndex(swtMenu));
                    item.setText(handlerName != null ? handlerName : "<Действие>"); //$NON-NLS-1$
                    ComfortSubmenuHelper.setMenuItemTooltip(item, "Перейти к обработчику события команды"); //$NON-NLS-1$
                    setIcon(item);
                    item.addListener(SWT.Selection, ev -> run(page, command));
                    added.add(item);
                }

                @Override
                public void menuHidden(MenuEvent me)
                {
                    List<MenuItem> snapshot = new ArrayList<>(added);
                    added.clear();
                    ((Menu) me.widget).getDisplay().asyncExec(() -> {
                        for (MenuItem item : snapshot)
                        {
                            if (!item.isDisposed())
                                item.dispose();
                        }
                    });
                }
            };
            menu.addMenuListener(listener);
            viewer.getTable().addDisposeListener(ev -> {
                if (!menu.isDisposed())
                    menu.removeMenuListener(listener);
            });
        }

        /** Имя процедуры-обработчика команды; {@code null} — не задано. */
        private static String handlerName(FormCommand command)
        {
            CommandHandlerContainer action = command.getAction();
            if (action instanceof FormCommandHandlerContainer container)
                return nonBlank(container.getHandler());
            if (action instanceof FormExtensionCommandHandlerContainer container)
            {
                for (CommandHandlerExtension handler : container.getHandlers())
                {
                    String name = nonBlank(handler);
                    if (name != null)
                        return name;
                }
            }
            return null;
        }

        private static String nonBlank(CommandHandler handler)
        {
            return handler != null && handler.getName() != null && !handler.getName().isBlank()
                ? handler.getName() : null;
        }

        /** Перед штатным «Перейти» (как у кнопки), иначе перед «Свойства». */
        private static int insertIndex(Menu menu)
        {
            MenuItem[] items = menu.getItems();
            for (int i = 0; i < items.length; i++)
            {
                String text = stripMnemonics(items[i].getText());
                int tab = text.indexOf('\t');
                if ("Перейти".equals(tab < 0 ? text : text.substring(0, tab))) //$NON-NLS-1$
                    return i;
            }
            return findMenuInsertIndex(menu, PROPERTIES_MENU_TEXT);
        }

        /** Значок штатного пункта у кнопки; нет значка — не беда, пункт остаётся рабочим. */
        private static void setIcon(MenuItem item)
        {
            try
            {
                Image image = FormUiSharedImages.getDescriptor("/obj16/external_proc.png").createImage(); //$NON-NLS-1$
                item.setImage(image);
                item.addDisposeListener(ev -> image.dispose());
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.OpenCommandHandler", "icon", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static FormCommand selectedCommand(TableViewer viewer)
        {
            IStructuredSelection selection = viewer.getStructuredSelection();
            return selection.size() == 1 && selection.getFirstElement() instanceof FormCommand command
                && !command.eIsProxy() ? command : null;
        }

        private static void run(FormEditorPage page, FormCommand command)
        {
            if (command == null || page == null || page.getSite() == null)
                return;
            try
            {
                IHandlerService handlers = page.getSite().getService(IHandlerService.class);
                ICommandService commands = page.getSite().getService(ICommandService.class);
                StructuredSelection selection = new StructuredSelection(command);
                IEvaluationContext context = handlers.createContextSnapshot(false);
                context.addVariable(ISources.ACTIVE_CURRENT_SELECTION_NAME, selection);
                context.addVariable(ISources.ACTIVE_MENU_SELECTION_NAME, selection);
                handlers.executeCommandInContext(
                    new ParameterizedCommand(commands.getCommand(COMMAND_ID), null), null, context);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.OpenCommandHandler", "execute", e); //$NON-NLS-1$ //$NON-NLS-2$
                ToastNotification.show(ITEM_TEXT,
                    "Не удалось открыть обработчик команды «" + command.getName() + "»."); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    private static Tree getViewerTree(FormEditorPage page, String viewerField)
    {
        if (page == null)
            return null;
        Object viewer = Global.getField(page, viewerField);
        if (viewer == null)
            return null;
        Object treeObj = Global.call(viewer, "getTree"); //$NON-NLS-1$
        return treeObj instanceof Tree ? (Tree) treeObj : null;
    }

    private static Tree getAttributesTree(FormEditorPage page)
    {
        if (page == null)
            return null;
        Object viewer = Global.getField(page, "attributesViewer"); //$NON-NLS-1$
        if (viewer == null)
            return null;
        Object treeObj = Global.call(viewer, "getTree"); //$NON-NLS-1$
        return treeObj instanceof Tree ? (Tree) treeObj : null;
    }

    /**
     * Выделяет реквизит формы с именем {@code attributeName} в дереве реквизитов активного
     * редактора форм и переводит на него фокус (issue #428: после «ОК» в окне настроек
     * динамического списка активировать реквизит-владелец в редакторе формы).
     *
     * @return {@code true}, если реквизит найден и выделен
     */
    public static boolean selectAttributeInActiveForm(String attributeName)
    {
        if (attributeName == null || attributeName.isBlank())
            return false;

        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        if (page == null)
            return false;

        Object viewerObj = Global.getField(page, "attributesViewer"); //$NON-NLS-1$
        Tree tree = getAttributesTree(page);
        if (!(viewerObj instanceof TreeViewer viewer) || tree == null || tree.isDisposed())
            return false;

        // Уже выделен нужный реквизит — идемпотентно, повторно фокус не перехватываем
        // (метод вызывается несколько раз: коммит формы после закрытия окна пересобирает дерево).
        Object current = Global.call(viewer, "getStructuredSelection"); //$NON-NLS-1$
        if (current instanceof IStructuredSelection sel && sel.size() == 1
            && sel.getFirstElement() instanceof PropertyInfo curInfo
            && curInfo.getSource() instanceof FormAttribute curAttr
            && attributeName.equals(curAttr.getName()))
            return true;

        for (TreeItem item : tree.getItems())
        {
            if (item.isDisposed() || !(item.getData() instanceof PropertyInfo info)
                || !(info.getSource() instanceof FormAttribute attribute))
                continue;
            if (!attributeName.equals(attribute.getName()))
                continue;

            viewer.setSelection(new StructuredSelection(info), true);
            if (tree.getSelectionCount() == 0)
            {
                tree.setSelection(item);
                tree.showItem(item);
            }
            tree.setFocus();
            return true;
        }
        return false;
    }

    /**
     * Выделенный в активном редакторе форм реквизит-динамический-список
     * ({@code FormAttribute} с {@link DynamicListExtInfo}), либо {@code null}
     * (issue #428: не открывать второе окно настроек того же списка).
     */
    public static EObject selectedDynamicListAttribute()
    {
        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        Tree tree = page != null ? getAttributesTree(page) : null;
        PropertyInfo selected = tree != null ? getSelectedPropertyInfo(tree) : null;
        for (PropertyInfo cur = selected; cur != null; cur = parentPropertyInfo(cur))
        {
            if (cur.getSource() instanceof FormAttribute attr
                && attr.getExtInfo() instanceof DynamicListExtInfo)
                return attr;
        }
        return null;
    }

    /**
     * Перехват Ctrl+T в контексте реквизитов: блокирует штатный focusNavigator формы,
     * даже если выбран пользовательский реквизит (тогда execute — no-op).
     */
    public static boolean shouldConsumeAttributesShowInNavigatorKey()
    {
        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        if (page == null)
            return false;
        Tree tree = getAttributesTree(page);
        return getSelectedPropertyInfo(tree) != null;
    }

    /** Показать выбранное поле метаданных в навигаторе; {@code editor} — для возврата фокуса. */
    public static void showSelectedMetadataAttributeInNavigator(IEditorPart editor)
    {
        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        Tree tree = page != null ? getAttributesTree(page) : null;
        PropertyInfo selected = tree != null ? getSelectedPropertyInfo(tree) : null;
        EObject target = resolveMetadataNavigatorTarget(selected);
        if (target != null)
            showMetadataInNavigator(target);
    }

    private static PropertyInfo getSelectedPropertyInfo(Tree attributesTree)
    {
        FormEditorPage page = FormEditor.getActiveFormEditorPage();
        if (page == null || attributesTree != getAttributesTree(page))
            return null;

        Object viewer = Global.getField(page, "attributesViewer"); //$NON-NLS-1$
        if (viewer == null)
            return null;

        Object selection = Global.call(viewer, "getStructuredSelection"); //$NON-NLS-1$
        if (!(selection instanceof IStructuredSelection structured) || structured.isEmpty())
            return null;
        if (structured.size() != 1)
            return null;

        Object element = structured.getFirstElement();
        return element instanceof PropertyInfo ? (PropertyInfo) element : null;
    }

    // -----------------------------------------------------------------------
    // Резолв PropertyInfo → объект метаданных (EDT getSource, затем DataPath)
    // -----------------------------------------------------------------------

    /**
     * Как {@code AttributeActionsGroup.getSource}: первый непустой {@code getSource()}
     * по цепочке родителей.
     */
    private static Object resolveEdtPropertySource(PropertyInfo selected)
    {
        for (PropertyInfo cur = selected; cur != null; cur = parentPropertyInfo(cur))
        {
            Object source = cur.getSource();
            if (source != null)
                return source;
        }
        return null;
    }

    /** {@code MdObject}-владелец для навигатора; {@code null} — пользовательский реквизит или не найдено. */
    private static EObject resolveMetadataNavigatorTarget(PropertyInfo selected)
    {
        if (selected == null || isUserFormAttribute(selected))
            return null;

        Object edtSource = resolveEdtPropertySource(selected);
        if (edtSource instanceof DbViewFieldDef fieldDef)
        {
            EObject mdObject = fieldDef.getMdObject();
            if (mdObject != null)
                return ContentUtil.getActualObject(mdObject);
        }

        EObject metadata = resolveMetadataPropertyEObject(selected);
        if (metadata == null)
            return null;
        return resolveMetadataOwnerForNavigator(metadata);
    }

    /** Поле метаданных → {@link MdObject}-владелец; сам {@link MdObject} — без изменений. */
    private static EObject resolveMetadataOwnerForNavigator(EObject metadata)
    {
        if (metadata instanceof MdObject)
            return metadata;
        MdObject owner = findContainingMdObject(metadata);
        return owner != null ? owner : metadata;
    }

    /**
     * {@code EObject} метаданных: {@code getSource()} как {@code EObject}, затем
     * {@code DbViewFieldDef.getPresentationSource()}/{@code getMdObject()}, затем {@code DataPath}.
     */
    private static EObject resolveMetadataPropertyEObject(PropertyInfo selected)
    {
        if (selected == null || isUserFormAttribute(selected))
            return null;

        Object edtSource = resolveEdtPropertySource(selected);
        if (edtSource instanceof AbstractFormAttribute)
            return null;
        if (edtSource instanceof DbViewFieldDef fieldDef)
        {
            EObject fromDbView = resolveMetadataFromDbViewFieldDef(fieldDef);
            if (fromDbView != null)
                return fromDbView;
            return resolveMetadataFromDataPath(selected);
        }
        if (edtSource instanceof EObject eObject)
            return ContentUtil.getActualObject(eObject);

        return resolveMetadataFromDataPath(selected);
    }

    private static MdObject findContainingMdObject(EObject eObject)
    {
        for (EObject cur = eObject.eContainer(); cur != null; cur = cur.eContainer())
        {
            if (cur instanceof MdObject mdObject)
                return mdObject;
        }
        return null;
    }

    /**
     * Прокси для property sheet EDT ({@code StandardAttributeProxyDescriptor});
     * тот же тип, что редактор метаданных передаёт в «Свойства» для стандартных полей.
     */
    private static StandardAttributeProxy createStandardAttributeProxy(StandardAttribute standardAttribute)
    {
        if (standardAttribute == null)
            return null;

        EObject container = standardAttribute.eContainer();
        StandardAttributeProxy proxy = SAttributeFactory.eINSTANCE.createStandardAttributeProxy();
        proxy.setStandardObject(standardAttribute);
        proxy.setName(standardAttribute.getName());

        String nameRu = standardAttribute.getSynonym().get(ScriptVariant.RUSSIAN.getLiteral());
        if (nameRu != null && !nameRu.isEmpty())
            proxy.setNameRu(nameRu);

        if (container instanceof StandardTabularSectionDescription tabularOwner)
        {
            proxy.setOwner(tabularOwner);
            MdObject context = findContainingMdObject(tabularOwner);
            if (context != null)
                proxy.setContextObject(context);
        }
        else if (container instanceof MdObject mdOwner)
        {
            proxy.setOwner(mdOwner);
            proxy.setContextObject(mdOwner);
        }
        else
        {
            MdObject mdOwner = findContainingMdObject(standardAttribute);
            if (mdOwner == null)
                return null;
            proxy.setOwner(mdOwner);
            proxy.setContextObject(mdOwner);
        }
        return proxy;
    }

    /** {@code DbViewFieldDef} из {@code PropertyInfo.getSource()} → {@code EObject} метаданных. */
    private static EObject resolveMetadataFromDbViewFieldDef(Object edtSource)
    {
        if (!(edtSource instanceof DbViewFieldDef fieldDef))
            return null;

        EObject presentation = fieldDef.getPresentationSource();
        if (presentation != null)
            return ContentUtil.getActualObject(presentation);

        EObject mdObject = fieldDef.getMdObject();
        if (mdObject != null)
            return ContentUtil.getActualObject(mdObject);

        return null;
    }

    /**
     * Объект, на который ссылается путь данных элемента формы. Для обычной формы это сразу
     * объект метаданных, а для поля динамического списка EDT хранит промежуточный
     * {@link DbViewFieldDef}.
     */
    static EObject resolveMetadataFormReference(EObject referredObject)
    {
        if (referredObject instanceof DbViewFieldDef fieldDef)
        {
            EObject metadata = resolveMetadataFromDbViewFieldDef(fieldDef);
            return metadata != null ? metadata : referredObject;
        }
        return referredObject != null ? ContentUtil.getActualObject(referredObject) : null;
    }

    /** {@code DbViewFieldDef} — EMF {@code EObject}, но штатный {@code runEditAction} свойства не загружает. */
    private static boolean stockEdtHandlesPropertyDoubleClick(Object edtSource)
    {
        if (edtSource instanceof AbstractFormAttribute || edtSource instanceof DbViewFieldDef)
            return false;
        return edtSource instanceof EObject;
    }

    private static EObject resolveMetadataFromDataPath(PropertyInfo selected)
    {
        if (selected == null || isUserFormAttribute(selected))
            return null;

        PropertyInfo anchor = findNearestObjectTypeAncestor(selected);
        if (anchor == null)
            return null;

        List<PropertyInfo> chain = buildPropertyInfoChain(anchor, selected);
        if (chain.isEmpty())
            return null;

        AbstractDataPath path = selected.getDataPath(ScriptVariant.ENGLISH);
        EObject fromPath = resolveReferredMetadataObject(path, chain);
        return fromPath != null ? ContentUtil.getActualObject(fromPath) : null;
    }

    /** Ближайший родитель с типом объекта (как колонка «Тип» EDT). */
    private static PropertyInfo findNearestObjectTypeAncestor(PropertyInfo selected)
    {
        for (PropertyInfo cur = parentPropertyInfo(selected); cur != null; cur = parentPropertyInfo(cur))
        {
            if (isUserFormAttribute(cur))
                break;
            if (isMetadataObjectTypeNode(cur))
                return cur;
        }
        return null;
    }

    private static boolean isMetadataObjectTypeNode(PropertyInfo info)
    {
        PropertyInfoType type = info.getType();
        if (type == PropertyInfoType.COMMON_DUAL_TYPE_PROPERTY
                || type == PropertyInfoType.COLUMN_DUAL_TYPE_PROPERTY)
            return true;

        TypeDescription valueType = info.getValueType();
        if (valueType == null)
            return false;

        for (TypeItem typeItem : valueType.getTypes())
        {
            if (typeItem == null)
                continue;

            TypeItem resolved = typeItem;
            if (typeItem.eIsProxy() && info.getForm() != null)
                resolved = (TypeItem) EcoreUtil.resolve(typeItem, info.getForm());

            String category = McoreUtil.getTypeCategory(resolved);
            if (category == null)
                continue;
            if (category.endsWith("Object") || "ConstantsSet".equals(category)) //$NON-NLS-1$ //$NON-NLS-2$
                return true;
        }
        return false;
    }

    /** Элемент дерева реквизитов формы. */
    public static boolean isFormAttributeTreeElement(Object element)
    {
        return element instanceof PropertyInfo;
    }

    /**
     * Узел реквизитов формы со ссылочным типом значения: категория оканчивается на «Ссылка»
     * ({@code СправочникСсылка}, {@code ДокументСсылка}, {@code ЛюбаяСсылка}) или англ. {@code Ref}
     * ({@code CatalogRef}, {@code AnyRef}), либо тип {@code Характеристика.*}. Рекурсивный обход
     * дерева реквизитов в такие узлы не спускается: ссылка на тот же объект дала бы бесконечный спуск.
     */
    public static boolean isFormAttributeReferenceNode(Object element)
    {
        if (!(element instanceof PropertyInfo info))
            return false;
        TypeDescription valueType = info.getValueType();
        if (valueType == null)
            return false;
        for (TypeItem typeItem : valueType.getTypes())
        {
            if (typeItem == null)
                continue;
            TypeItem resolved = typeItem;
            if (typeItem.eIsProxy() && info.getForm() != null)
                resolved = (TypeItem) EcoreUtil.resolve(typeItem, info.getForm());
            String typeName = McoreUtil.getTypeName(resolved);
            if (matchesReferenceTypeMask(typeName))
                return true;
        }
        return false;
    }

    /** Узел реквизитов формы с типом значения «Дата» — вложенных реквизитов у него нет. */
    public static boolean isFormAttributeDateNode(Object element)
    {
        if (!(element instanceof PropertyInfo info))
            return false;
        TypeDescription valueType = info.getValueType();
        if (valueType == null)
            return false;
        for (TypeItem typeItem : valueType.getTypes())
        {
            if (typeItem == null)
                continue;
            TypeItem resolved = typeItem;
            if (typeItem.eIsProxy() && info.getForm() != null)
                resolved = (TypeItem) EcoreUtil.resolve(typeItem, info.getForm());
            if (isPrimitiveDateTypeName(McoreUtil.getTypeName(resolved)))
                return true;
        }
        return false;
    }

    /** Узел реквизитов формы с категорией «ОпределяемыйТип»/«DefinedType». Объект определяемого
     * типа содержит реквизит «Тип», который сам может быть ссылочным и дать бесконечный спуск —
     * в такие узлы рекурсивный обход не спускается (как в ссылочные). */
    public static boolean isFormAttributeDefinedTypeNode(Object element)
    {
        if (!(element instanceof PropertyInfo info))
            return false;
        TypeDescription valueType = info.getValueType();
        if (valueType == null)
            return false;
        for (TypeItem typeItem : valueType.getTypes())
        {
            if (typeItem == null)
                continue;
            TypeItem resolved = typeItem;
            if (typeItem.eIsProxy() && info.getForm() != null)
                resolved = (TypeItem) EcoreUtil.resolve(typeItem, info.getForm());
            if (matchesDefinedTypeCategory(McoreUtil.getTypeName(resolved)))
                return true;
        }
        return false;
    }

    private static boolean matchesDefinedTypeCategory(String typeName)
    {
        if (typeName == null || typeName.isEmpty())
            return false;
        int dot = typeName.indexOf('.');
        String category = dot < 0 ? typeName : typeName.substring(0, dot);
        return "ОпределяемыйТип".equals(category) || "DefinedType".equals(category); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Имя примитивного типа «Дата»: русское {@code Дата} или английское {@code Date}
     * ({@code McoreUtil.getTypeName} возвращает имя по имени реквизита, для примитивов — английское). */
    private static boolean isPrimitiveDateTypeName(String typeName)
    {
        return "Дата".equals(typeName) || "Date".equals(typeName); //$NON-NLS-1$ //$NON-NLS-2$
    }

    /** Ссылочная категория типа оканчивается на «Ссылка» ({@code СправочникСсылка},
     * {@code ДокументСсылка}, {@code ЛюбаяСсылка}) или англ. {@code Ref}
     * ({@code CatalogRef}, {@code AnyRef}). Имя объекта после точки не важно — спускаться в
     * реквизиты ссылочного типа нельзя в любом случае. К ссылочным приравнен и тип
     * {@code Характеристика.*} ({@code Characteristic.*}) — тип значения характеристики плана
     * видов характеристик: в его составе те же ссылки. */
    private static boolean matchesReferenceTypeMask(String typeName)
    {
        if (typeName == null || typeName.isEmpty())
            return false;
        int dot = typeName.indexOf('.');
        String category = dot < 0 ? typeName : typeName.substring(0, dot);
        return category.endsWith("Ссылка") || category.endsWith("Ref") //$NON-NLS-1$ //$NON-NLS-2$
            || "Характеристика".equals(category) || "Characteristic".equals(category); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static List<PropertyInfo> buildPropertyInfoChain(PropertyInfo anchor, PropertyInfo leaf)
    {
        List<PropertyInfo> fromRoot = new ArrayList<>();
        for (PropertyInfo cur = leaf; cur != null; cur = parentPropertyInfo(cur))
            fromRoot.add(cur);
        Collections.reverse(fromRoot);

        List<PropertyInfo> chain = new ArrayList<>();
        boolean inChain = false;
        for (PropertyInfo node : fromRoot)
        {
            if (node == anchor)
                inChain = true;
            if (inChain)
                chain.add(node);
        }
        if (chain.isEmpty() || chain.get(0) != anchor)
            return List.of();
        return chain;
    }

    private static EObject resolveReferredMetadataObject(AbstractDataPath path, List<PropertyInfo> chain)
    {
        if (path == null || chain == null || chain.isEmpty())
            return null;

        EObject best = null;
        int bestSegmentIdx = -1;
        for (Object ref : path.getObjects())
        {
            if (!(ref instanceof DataPathReferredObject referred))
                continue;
            if (referred.isVirtual() || referred.isIndex())
                continue;

            EObject obj = referred.getObject();
            if (obj == null)
                continue;

            int segmentIdx = referred.getSegmentIdx();
            if (segmentIdx >= bestSegmentIdx)
            {
                bestSegmentIdx = segmentIdx;
                best = obj;
            }
        }
        return best;
    }

    private static boolean isUserFormAttribute(PropertyInfo info)
    {
        return info.getSource() instanceof AbstractFormAttribute;
    }

    private static PropertyInfo parentPropertyInfo(PropertyInfo info)
    {
        AbstractFormDataSourceInfo parent = info.getParent();
        return parent instanceof PropertyInfo ? (PropertyInfo) parent : null;
    }

    private static int findMenuInsertIndex(Menu menu, String beforeText)
    {
        MenuItem[] items = menu.getItems();
        for (int i = 0; i < items.length; i++)
        {
            if (beforeText.equals(stripMnemonics(items[i].getText())))
                return i;
        }
        return items.length;
    }

    /**
     * Явная команда «Показать в навигаторе» (Ctrl+T в дереве реквизитов формы) — единое
     * поведение со всеми остальными местами плагина, см.
     * {@link NavigatorReveal#revealAndActivateIfHidden}. Возврат фокуса в редактор через
     * {@code editorToReactivate} больше не нужен: видимую панель команда и так не активирует.
     */
    private static void openMetadataObject(EObject eObject)
    {
        if (eObject == null || !PlatformUI.isWorkbenchRunning())
            return;
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        IWorkbenchPage page = window != null ? window.getActivePage() : null;
        if (page == null)
            return;
        try
        {
            new OpenHelper(page).openEditor(eObject);
        }
        catch (RuntimeException e)
        {
            Global.logError("FormEditorHook", "openMetadataObject", e); //$NON-NLS-1$ //$NON-NLS-2$
        }
    }

    private static void showMetadataInNavigator(EObject eObject)
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;

        NavigatorReveal.revealAndActivateIfHidden(eObject);
    }

    // -----------------------------------------------------------------------
    // Язык и вариант встроенного языка редактируемой формы
    // -----------------------------------------------------------------------

    private static Form safeModel(FormEditorPage page)
    {
        try
        {
            Form form = page.getModel();
            return form == null || form.eIsProxy() ? null : form;
        }
        catch (RuntimeException e)
        {
            return null;
        }
    }

    private static IV8Project formV8Project(FormEditorPage page)
    {
        Object manager = page != null ? Global.getField(page, "v8projectManager") : null; //$NON-NLS-1$
        return manager instanceof IV8ProjectManager projectManager
            ? projectManager.getProject(page.getModel()) : null;
    }

    /** Код языка редактирования — ключ многоязычных строк («Заголовок», «Синоним», «Подсказка»). */
    private static String formEditingLanguage(FormEditorPage page)
    {
        Object languages = page != null ? Global.getField(page, "languageManager") : null; //$NON-NLS-1$
        IV8Project project = formV8Project(page);
        return project != null && languages instanceof IEditingLanguageManager languageManager
            ? languageManager.getEditingLanguageCode(project.getDtProject()) : null;
    }

    /** Вариант встроенного языка проекта. */
    private static ScriptVariant formScriptVariant(FormEditorPage page)
    {
        IV8Project project = formV8Project(page);
        ScriptVariant variant = project == null ? null : project.getScriptVariant();
        return variant == null ? ScriptVariant.RUSSIAN : variant;
    }

    // -----------------------------------------------------------------------
    // Эффективный заголовок и подсказка элемента формы (EffectiveTitle)
    // -----------------------------------------------------------------------

    /**
     * Эффективный заголовок элемента формы — тот, который увидит пользователь в
     * 1С:Предприятии, и место, откуда элемент его берёт.
     *
     * <p>Цепочка та же, что у платформы: собственный «Заголовок» элемента; если он не задан —
     * заголовок команды (у кнопки) или заголовок реквизита формы / синоним поля объекта
     * метаданных, к которому элемент привязан данными; если и там пусто — имя источника.
     *
     * <p>Источник данных берётся из самого пути к данным: {@code AbstractDataPath.getObjects()}
     * хранит объект каждого сегмента ({@link DataPathReferredObject}), последний из них и есть
     * то, откуда платформа берёт представление. Это тот же путь, каким плагин уже резолвит
     * поля метаданных в дереве реквизитов ({@link #resolveReferredMetadataObject}).
     *
     * <p>Многоязычные строки читаются строго по языку редактирования — так же, как их читает
     * сама EDT ({@code FormPropertyInfoExtension.getPropertyInfoPresentation}). Заголовок на
     * другом языке вместо пустого не подставляется: он ввёл бы в заблуждение.
     */
    private static final class EffectiveTitle
    {
        /** Откуда взят заголовок: от этого зависит и цвет ячейки, и переход по двойному клику. */
        enum Origin
        {
            /** Задан у самого элемента формы. */
            OWN,
            /** Взят у объекта формы — реквизита или команды. */
            FORM_OBJECT,
            /** Взят у поля или объекта метаданных. */
            METADATA
        }

        /**
         * Язык редактирования и вариант встроенного языка спрашиваются на каждую строку списка,
         * а меняются редко — и добираются до них через рефлексию и менеджер проектов. Кеш живёт
         * секунду: столько же, сколько интервал сверки значений колонок, так что смена языка
         * редактирования доходит до списков не позже, чем любая другая правка модели.
         *
         * <p>Только UI-поток: и провайдеры подписей, и фильтр вызываются из него.
         */
        private static final int LANGUAGE_CACHE_MS = 1000;

        private static final Map<FormEditorPage, Object[]> LANGUAGE_CACHE = new WeakHashMap<>();

        /** Код языка редактирования формы. */
        static String language(FormEditorPage page)
        {
            Object[] cached = languageEntry(page);
            return cached != null && cached[0] instanceof String code ? code : null;
        }

        /** Вариант встроенного языка проекта формы. */
        static ScriptVariant scriptVariant(FormEditorPage page)
        {
            Object[] cached = languageEntry(page);
            return cached != null && cached[1] instanceof ScriptVariant variant ? variant
                : ScriptVariant.RUSSIAN;
        }

        private static Object[] languageEntry(FormEditorPage page)
        {
            if (page == null)
                return null;
            long now = System.currentTimeMillis();
            Object[] cached = LANGUAGE_CACHE.get(page);
            if (cached != null && now - ((Long)cached[2]).longValue() < LANGUAGE_CACHE_MS)
                return cached;
            Object[] entry = { formEditingLanguage(page), formScriptVariant(page), Long.valueOf(now) };
            LANGUAGE_CACHE.put(page, entry);
            return entry;
        }

        /** Заголовок и его источник; {@code source} — объект, к которому ведёт двойной клик. */
        private static final class Info
        {
            final String text;

            final Origin origin;

            final EObject source;

            Info(String text, Origin origin, EObject source)
            {
                this.text = text == null ? "" : text; //$NON-NLS-1$
                this.origin = origin;
                this.source = source;
            }
        }

        /**
         * Заголовок элемента для показа в списке. Собственный считается здесь и сейчас,
         * наследуемый берётся из кеша {@link InheritedTitles} — пока его там нет, ячейка
         * пустая, а элемент встаёт в очередь фонового джоба.
         */
        static Info of(FormEditorPage page, FormItem item)
        {
            if (item == null)
                return null;
            String language = language(page);
            if (item instanceof Titled titled)
            {
                String own = localized(titled.getTitle(), language);
                if (own != null)
                    return new Info(own, Origin.OWN, item);
            }
            return InheritedTitles.titleInfo(page, item, language, false);
        }

        /**
         * То же, но источник наследуемого заголовка при промахе кеша разрешается сразу.
         * Только для действий пользователя (двойной клик) — не для отрисовки.
         */
        static Info ofNow(FormEditorPage page, FormItem item)
        {
            if (item == null)
                return null;
            String language = language(page);
            if (item instanceof Titled titled)
            {
                String own = localized(titled.getTitle(), language);
                if (own != null)
                    return new Info(own, Origin.OWN, item);
            }
            return InheritedTitles.titleInfo(page, item, language, true);
        }

        /**
         * Эффективная подсказка: своя, а если её нет — подсказка источника заголовка.
         *
         * @param info уже посчитанный заголовок этого же элемента — чтобы не считать его второй раз
         */
        static String tooltipText(FormEditorPage page, FormItem item, Info info)
        {
            if (item == null)
                return null;
            String language = language(page);
            if (item instanceof TooltipContainer container)
            {
                String own = localized(container.getToolTip(), language);
                if (own != null)
                    return own;
            }
            EObject source = info != null && info.origin != Origin.OWN ? info.source : null;
            return source != null ? localizedByGetter(source, "getToolTip", language) : null; //$NON-NLS-1$
        }

        /** Значение многоязычной строки на языке редактирования; {@code null} — не задано. */
        static String localized(EMap<String, String> map, String language)
        {
            if (map == null || language == null)
                return null;
            // После правки формы размер и индекс ключей BM-карты могут отставать от её записей.
            for (Map.Entry<String, String> translation : map)
                if (language.equals(translation.getKey()))
                    return trimToNull(translation.getValue());
            return null;
        }

        /** То же для объекта, у которого нужный геттер есть, но общего интерфейса нет. */
        private static String localizedByGetter(EObject object, String getter, String language)
        {
            if (object == null || language == null)
                return null;
            Object value = Global.invoke(object, getter);
            if (!(value instanceof EMap<?, ?> map))
                return null;
            Object text = map.get(language);
            return text instanceof String string ? trimToNull(string) : null;
        }

        private static EObject asEObject(Object value)
        {
            return value instanceof EObject eObject ? eObject : null;
        }

        private static String trimToNull(String value)
        {
            if (value == null)
                return null;
            String trimmed = value.trim();
            return trimmed.isEmpty() ? null : trimmed;
        }

        private EffectiveTitle()
        {
        }
    }

    /** Hide приходит от скрываемого предка; сам дочерний Tree отдельного Hide не получает. */
    private static void watchHiddenAncestors(Control control, Runnable hidden)
    {
        List<Control> ancestors = new ArrayList<>();
        Listener listener = event -> hidden.run();
        for (Control current = control; current != null; current = current.getParent())
        {
            current.addListener(SWT.Hide, listener);
            ancestors.add(current);
        }
        control.addDisposeListener(event ->
        {
            hidden.run();
            for (Control ancestor : ancestors)
                if (!ancestor.isDisposed())
                    ancestor.removeListener(SWT.Hide, listener);
        });
    }

    // -----------------------------------------------------------------------
    // Наследуемые заголовки: фоновое разрешение ссылок (InheritedTitles)
    // -----------------------------------------------------------------------

    /**
     * Источник наследуемого заголовка элемента формы — объект, у которого этот заголовок лежит.
     *
     * <p>Почему это отдельный механизм, а не пара строк в провайдере подписи: за наследуемым
     * заголовком почти всегда надо идти в ДРУГОЙ объект метаданных. Путь к данным хранит объект
     * сегмента ссылкой BM ({@code DataPathReferredObject.object}), а BM держит ссылки не
     * указателями, а URI: чтение такой ссылки — это
     * {@code GlobalReferenceValueGetResult.getObject}, то есть read-транзакция BM с подъёмом
     * top-объекта. Для колонки «Наименование полное» списка справочника это подъём самого
     * справочника; для колонок динамического списка — ещё и таблиц, на которых он построен.
     * В отрисовке строки такому не место.
     *
     * <p>Поэтому ссылки разрешаются в фоновом джобе, а в кеше остаётся уже разрешённый объект.
     * Кешируется именно ОБЪЕКТ, а не текст: сам текст (заголовок реквизита, синоним поля) потом
     * читается из него на каждой отрисовке обычным чтением многоязычной строки — это дёшево и
     * не требует инвалидации кеша, когда пользователь правит заголовок.
     *
     * <p>Пока дерево показано, в фоне загружаются заголовки всех элементов формы, включая
     * строки вне экрана. Отбор сначала показывает результат по готовым данным, после первого
     * кадра возобновляет загрузку и дополняет совпадения. Скрытие дерева приостанавливает очередь.
     */
    private static final class InheritedTitles
    {
        /** Сколько элементов разрешаем между выдачами результата в UI. */
        private static final int BATCH = 50;

        /** Пауза перед запуском джоба — чтобы собрать в очередь пачку, а не по строке. */
        private static final int SCHEDULE_DELAY_MS = 200;

        private static final Map<FormEditorPage, PageState> STATES = new WeakHashMap<>();

        /** Источник не найден — элемент без наследуемого заголовка. Не {@code null}, чтобы отличать «посчитано и пусто» от «ещё не считали». */
        static final Source NONE = new Source(null, null, null);

        /** «Ещё не считали» — при обращении элемент встаёт в очередь. */
        private static final Source UNKNOWN = new Source(null, null, null);

        /** Объект, у которого лежит заголовок, и вид этого объекта. */
        private static final class Source
        {
            final EObject object;

            final EffectiveTitle.Origin origin;

            /** Имя поля, если у объекта-источника ни заголовка, ни синонима нет. */
            final String fallbackName;

            /** То же имя на русском варианте встроенного языка; {@code null} — имя одно. */
            final String fallbackNameRu;

            /**
             * Поле динамического списка, к которому привязан элемент. Его явный «Заголовок»
             * перекрывает представление метаданных — так же, как у платформы.
             */
            final DataCompositionSchemaDataSetField listField;

            /** Заголовка нет ни у поля, ни у метаданных — он построен по имени и помечается «*». */
            final boolean derivedFromName;

            Source(EObject object, EffectiveTitle.Origin origin, String fallbackName)
            {
                this(object, origin, fallbackName, null, null, false);
            }

            Source(EObject object, EffectiveTitle.Origin origin, String fallbackName, String fallbackNameRu,
                DataCompositionSchemaDataSetField listField, boolean derivedFromName)
            {
                this.object = object;
                this.origin = origin;
                this.fallbackName = fallbackName;
                this.fallbackNameRu = fallbackNameRu;
                this.listField = listField;
                this.derivedFromName = derivedFromName;
            }

            /** Тот же источник, но сначала — явный заголовок поля динамического списка. */
            Source withListField(DataCompositionSchemaDataSetField field)
            {
                return new Source(object, origin, fallbackName, fallbackNameRu, field, derivedFromName);
            }

            /** Текст заголовка читается из источника каждый раз — правка заголовка видна сразу. */
            EffectiveTitle.Info toInfo(String language, ScriptVariant variant)
            {
                if (listField != null)
                {
                    String own = listFieldTitle(listField, language);
                    if (own != null)
                        return new EffectiveTitle.Info(own, EffectiveTitle.Origin.FORM_OBJECT, listField);
                }
                if (origin == null)
                    return null;
                // Имя самого источника — только если своего двуязычного имени поля нет: у стандартного
                // реквизита («Ссылка») имя одно, английское (Ref).
                String text = titleOf(object, language, fallbackNameRu == null);
                if (text == null)
                {
                    text = EffectiveTitle.trimToNull(
                        variant == ScriptVariant.RUSSIAN && fallbackNameRu != null ? fallbackNameRu : fallbackName);
                    if (text != null && derivedFromName)
                        text += "*"; //$NON-NLS-1$
                }
                return text == null ? null : new EffectiveTitle.Info(text, origin, object);
            }

            /** Явный «Заголовок» поля набора данных: на языке редактирования, иначе нелокализованная строка. */
            private static String listFieldTitle(DataCompositionSchemaDataSetField field, String language)
            {
                Presentation title = field.getTitle();
                if (title == null)
                    return null;
                if (title.getLocalValue() != null)
                    return EffectiveTitle.localized(title.getLocalValue().getContent(), language);
                return EffectiveTitle.trimToNull(title.getValue());
            }

            private static String titleOf(EObject source, String language, boolean useSourceName)
            {
                if (source == null)
                    return null;
                // Стандартная команда («Справка», «Закрыть») многоязычной строки не хранит:
                // её надпись уже локализована платформой и лежит в getText(). Имя такой
                // команды всегда английское (Help, Close) — как заголовок оно не годится.
                if (source instanceof FormStandardCommand standard)
                    return EffectiveTitle.trimToNull(standard.getText());
                if (source instanceof Titled titled)
                    return EffectiveTitle.localized(titled.getTitle(), language);
                if (source instanceof MdObject mdObject)
                    return EffectiveTitle.localized(mdObject.getSynonym(), language);
                // Поля метаданных — реквизиты, стандартные реквизиты, измерения, ресурсы:
                // «Синоним» есть у всех, общего интерфейса с ним нет.
                String synonym = EffectiveTitle.localizedByGetter(source, "getSynonym", language); //$NON-NLS-1$
                if (synonym != null)
                    return synonym;
                return useSourceName && Global.invoke(source, "getName") instanceof String name //$NON-NLS-1$
                    ? EffectiveTitle.trimToNull(name) : null;
            }
        }

        /** Состояние одной страницы редактора формы: что посчитано, что в очереди, чем обновлять. */
        private static final class PageState
        {
            final Map<FormItem, Source> resolved = new HashMap<>();

            final LinkedHashSet<FormItem> pending = new LinkedHashSet<>();

            TreeViewer viewer;

            Tree tree;

            Job job;

            boolean scheduled;

            boolean filterAwaitingPaint = true;

            boolean filterRefreshNeeded;

            volatile int filterGeneration;

            volatile boolean shown;
        }

        /**
         * Подключение к дереву элементов: запоминаем просмотрщик (его строки потом обновляем)
         * и возобновляем очередь только при отрисовке показанного дерева.
         */
        static void install(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            if (page == null || viewer == null || tree == null || tree.isDisposed())
                return;
            PageState state = state(page);
            state.viewer = viewer;
            state.tree = tree;
            state.shown = tree.isVisible();
            watchHiddenAncestors(tree, () ->
            {
                state.shown = false;
                state.filterAwaitingPaint = true;
                tree.setData(ItemsTree.KEY_REFRESH_STAMP, null);
            });
            tree.addListener(SWT.Dispose, event -> dispose(page));
            tree.addListener(SWT.Paint, event -> onPaint(page, state));
        }

        /** Источник из кеша; при промахе элемент встаёт в очередь и вернётся пустой заголовок. */
        static Source cached(FormEditorPage page, FormItem item)
        {
            if (page == null || item == null)
                return NONE;
            PageState state = STATES.get(page);
            if (state == null)
                return NONE;
            Source source = state.resolved.get(item);
            if (source != null)
                return source;
            if (state.pending.add(item))
                schedule(page, state);
            return UNKNOWN;
        }

        /**
         * Наследуемый заголовок элемента из закешированного источника ({@code now} — источник при
         * промахе разрешается сразу, см. {@link #resolveNow}).
         *
         * <p>Источник мог быть удалён из модели после того, как попал в кеш: например, после
         * смены запроса в настройках динамического списка EDT пересоздаёт его стандартные команды.
         * Признака «удалён» у BM-объекта нет — чтение такого объекта бросает
         * {@code IllegalStateException("Object is removed")} ({@code GlobalObjectDelegate.getObjectData}).
         * Тогда запись забывается и элемент заново встаёт в очередь: фоновое разрешение найдёт
         * новый источник.
         */
        static EffectiveTitle.Info titleInfo(FormEditorPage page, FormItem item, String language, boolean now)
        {
            try
            {
                return withCurrentListField(page, item, now ? resolveNow(page, item) : cached(page, item))
                    .toInfo(language, EffectiveTitle.scriptVariant(page));
            }
            catch (IllegalStateException removed)
            {
                forget(page, item);
            }
            if (!now)
                return null;
            try
            {
                return withCurrentListField(page, item, resolveNow(page, item))
                    .toInfo(language, EffectiveTitle.scriptVariant(page));
            }
            catch (IllegalStateException removed)
            {
                return null;
            }
        }

        /**
         * Источник с полем набора данных по текущему состоянию списка: «ОК» в настройках списка
         * подменяет поля набора новыми, а закешированное остаётся со старым заголовком (#1007).
         * Поиск — по уже загруженному реквизиту формы, без BM; найденное поле сразу кладётся
         * в кеш, чтобы при следующей отрисовке расхождения уже не было.
         */
        private static Source withCurrentListField(FormEditorPage page, FormItem item, Source source)
        {
            if (source.listField == null || !(item instanceof DataItem dataItem))
                return source;
            AbstractDataPath path = dataItem.getDataPath();
            DynamicListExtInfo list = dynamicList(path);
            DataCompositionSchemaDataSetField live = list == null ? null : dynamicListField(list, path);
            if (live == null || live == source.listField)
                return source;
            Source updated = source.withListField(live);
            PageState state = STATES.get(page);
            if (state != null && state.resolved.get(item) == source)
                state.resolved.put(item, updated);
            // #region agent log #1007 — строка на каждую подмену поля (после неё кеш обновлён)
            Global.tempLog("form-title-1007", item.getName() + " поле набора подменено: кеш title=" //$NON-NLS-1$ //$NON-NLS-2$
                + Source.listFieldTitle(source.listField, "ru") + " текущее title=" //$NON-NLS-1$ //$NON-NLS-2$
                + Source.listFieldTitle(live, "ru")); //$NON-NLS-1$
            // #endregion
            return updated;
        }

        /** Забыть разрешённый источник элемента и поставить элемент в очередь заново. */
        private static void forget(FormEditorPage page, FormItem item)
        {
            PageState state = page != null ? STATES.get(page) : null;
            if (state == null || item == null)
                return;
            state.resolved.remove(item);
            if (state.pending.add(item))
                schedule(page, state);
        }

        /**
         * Вид команды кнопки для суффикса в дереве: «С» — стандартная, «Г» — глобальная (общая). Берётся из
         * того же кеша, что и наследуемый заголовок (ссылка на команду разрешается в фоне);
         * непустой путь к данным сразу определяет параметризованную глобальную команду.
         * При пустом пути до расчёта источника — {@code null}. Команды формы суффикса не получают.
         */
        static String buttonCommandKind(FormEditorPage page, FormItem item)
        {
            if (!(item instanceof Button button))
                return null;
            AbstractDataPath path = button.getDataPath();
            boolean parameterizedGlobal = path != null && !path.getSegments().isEmpty();
            return parameterizedGlobal ? "Г" : commandKind(cached(page, item).object); //$NON-NLS-1$
        }

        /** Тип уже разрешённой команды: имя и путь параметра на её вид не влияют. */
        private static String commandKind(EObject command)
        {
            if (command instanceof FormStandardCommand)
                return "С"; //$NON-NLS-1$
            if (command instanceof FormCommand)
                return null;
            return command instanceof com._1c.g5.v8.dt.mcore.Command ? "Г" : null; //$NON-NLS-1$
        }

        /**
         * Источник немедленно, с разрешением ссылки в текущем потоке. Только для действий
         * пользователя: один элемент, и он сам ждёт результата.
         */
        static Source resolveNow(FormEditorPage page, FormItem item)
        {
            if (page == null || item == null)
                return NONE;
            PageState state = state(page);
            Source source = state.resolved.get(item);
            if (source != null)
                return source;
            Source computed = resolve(item);
            state.resolved.put(item, computed);
            state.pending.remove(item);
            return computed;
        }

        private static PageState state(FormEditorPage page)
        {
            return STATES.computeIfAbsent(page, key -> new PageState());
        }

        private static void dispose(FormEditorPage page)
        {
            PageState state = STATES.remove(page);
            if (state != null && state.job != null)
                state.job.cancel();
        }

        /** Смена отбора: ни один фоновый запуск не опережает первый кадр результата. */
        static void filterChanged(FormEditorPage page)
        {
            PageState state = STATES.get(page);
            if (state == null)
                return;
            state.filterGeneration++;
            state.filterAwaitingPaint = true;
            state.filterRefreshNeeded = false;
            state.pending.clear();
        }

        private static void onPaint(FormEditorPage page, PageState state)
        {
            if (!isVisible(state) || STATES.get(page) != state)
                return;
            state.shown = true;
            if (!state.filterAwaitingPaint)
            {
                schedule(page, state);
                return;
            }
            int generation = state.filterGeneration;
            state.tree.getDisplay().timerExec(0, () ->
            {
                if (STATES.get(page) != state || !isVisible(state)
                    || generation != state.filterGeneration || !state.filterAwaitingPaint)
                    return;
                state.filterAwaitingPaint = false;
                Form form = safeModel(page);
                if (form != null)
                    enqueueAll(state, form);
                SmartMatcher matcher = ItemsTree.matcherOf(state.tree);
                if (matcher != null && !matcher.isEmpty && state.filterRefreshNeeded)
                    ItemsTree.refreshFilterResults(state.viewer, state.tree);
                state.filterRefreshNeeded = false;
                schedule(page, state);
            });
        }

        private static boolean isVisible(PageState state)
        {
            return state.tree != null && !state.tree.isDisposed() && state.tree.isVisible();
        }

        /** UI: показанное дерево обслуживает всю очередь, независимо от прокрутки. */
        private static List<FormItem> requested(PageState state)
        {
            List<FormItem> result = new ArrayList<>(BATCH);
            if (!state.shown || !isVisible(state) || state.filterAwaitingPaint)
                return result;
            for (FormItem item : state.pending)
            {
                result.add(item);
                if (result.size() >= BATCH)
                    break;
            }
            return result;
        }

        private static void enqueueAll(PageState state, Form form)
        {
            for (FormItem item : form.getItems())
                enqueueItem(state, item, 0);
        }

        private static void enqueueItem(PageState state, FormItem item, int depth)
        {
            if (item == null || depth > 32)
                return;
            if (!state.resolved.containsKey(item))
                state.pending.add(item);
            if (item instanceof FormItemContainer container)
            {
                for (FormItem child : container.getItems())
                    enqueueItem(state, child, depth + 1);
            }
        }

        /**
         * Джоб системный: колонка — не та работа, о которой пользователю нужно докладывать
         * индикатором фоновых задач. Перезапуск — только пока очередь не пуста, и каждый взятый
         * в работу элемент из неё уходит в любом случае, даже если разрешить ссылку не удалось:
         * иначе джоб перезапускал бы сам себя без конца.
         */
        private static void schedule(FormEditorPage page, PageState state)
        {
            if (state.scheduled || state.pending.isEmpty() || requested(state).isEmpty())
                return;
            state.scheduled = true;
            if (state.job == null)
                state.job = createJob(page, state);
            state.job.schedule(SCHEDULE_DELAY_MS);
        }

        private static Job createJob(FormEditorPage page, PageState state)
        {
            Job job = new Job("Комфорт: заголовки элементов формы") //$NON-NLS-1$
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    runBatch(page, state, monitor);
                    return Status.OK_STATUS;
                }
            };
            job.setSystem(true);
            job.setPriority(Job.DECORATE);
            return job;
        }

        private static void runBatch(FormEditorPage page, PageState state, IProgressMonitor monitor)
        {
            List<FormItem> batch = new ArrayList<>(BATCH);
            int[] generation = new int[1];
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            try
            {
                // Очередь живёт в UI-потоке — снимок берём оттуда же, а не читаем её из джоба.
                display.syncExec(() -> {
                    if (STATES.get(page) == state)
                    {
                        batch.addAll(requested(state));
                        generation[0] = state.filterGeneration;
                    }
                });
            }
            catch (SWTException e)
            {
                return;
            }
            if (batch.isEmpty())
            {
                display.asyncExec(() ->
                {
                    state.scheduled = false;
                    if (STATES.get(page) == state)
                        schedule(page, state);
                });
                return;
            }
            Map<FormItem, Source> computed = new HashMap<>();
            for (FormItem item : batch)
            {
                if (!state.shown || generation[0] != state.filterGeneration
                    || (monitor != null && monitor.isCanceled()))
                    break;
                computed.put(item, resolve(item));
            }
            display.asyncExec(() -> apply(page, state, computed));
        }

        private static void apply(FormEditorPage page, PageState state, Map<FormItem, Source> computed)
        {
            state.scheduled = false;
            if (STATES.get(page) != state)
                return;
            for (FormItem item : computed.keySet())
            {
                // Отменённая часть пачки остаётся в очереди до следующего показа.
                state.pending.remove(item);
                state.resolved.put(item, computed.getOrDefault(item, NONE));
            }
            if (!computed.isEmpty())
                refresh(state, new ArrayList<>(computed.keySet()));
            schedule(page, state);
        }

        /**
         * При наложенном отборе нужен полный refresh: со свежими заголовками в отбор могут войти
         * строки, которых в нём не было. Без отбора хватает перерисовки видимых строк — до
         * остальных дело дойдёт при прокрутке: сверка значений колонок ({@code isStale}) увидит,
         * что текст ячейки разошёлся с моделью, и обновит строку сама.
         */
        private static void refresh(PageState state, List<FormItem> batch)
        {
            TreeViewer viewer = state.viewer;
            Tree tree = state.tree;
            if (viewer == null || tree == null || tree.isDisposed()
                || viewer.getControl().isDisposed())
                return;
            if (refreshTitleFilter(state))
                return;
            if (!tree.isVisible())
                return;
            Set<FormItem> updated = new HashSet<>(batch);
            for (TreeItem row : ItemsTree.updateRows(tree))
            {
                if (row.getData() != null && updated.contains(ItemsTree.domainItem(row.getData())))
                    DecorationRelay.updateItem(viewer, row);
            }
        }

        private static boolean refreshTitleFilter(PageState state)
        {
            if (state == null)
                return false;
            Tree tree = state.tree;
            SmartMatcher matcher = ItemsTree.matcherOf(tree);
            if (matcher == null || matcher.isEmpty)
                return false;
            // Сохраняем новые совпадения, если дерево скрыто или первый кадр ещё не отрисован.
            if (!tree.isVisible() || state.filterAwaitingPaint)
                state.filterRefreshNeeded = true;
            else
                ItemsTree.refreshFilterResults(state.viewer, tree);
            return true;
        }

        /** Разрешение ссылок — фоновый поток. Здесь и только здесь допустимы походы в BM. */
        private static Source resolve(FormItem item)
        {
            try
            {
                if (item instanceof Button button)
                {
                    Source fromCommand = sourceOf(button.getCommandName());
                    if (fromCommand != null)
                        return fromCommand;
                }
                if (item instanceof DataItem dataItem)
                {
                    AbstractDataPath path = dataItem.getDataPath();
                    DynamicListExtInfo list = dynamicList(path);
                    if (list != null)
                        return dynamicListSource(item, path, dynamicListField(list, path));
                    Source fromData = sourceOf(referredObject(path));
                    if (fromData != null)
                        return fromData;
                }
            }
            catch (RuntimeException | LinkageError e)
            {
                return NONE;
            }
            return NONE;
        }

        /**
         * Колонка динамического списка. Порядок как у платформы: явный «Заголовок» поля набора
         * данных; иначе представление поля метаданных, к которому ведёт последний сегмент пути;
         * иначе заголовок, построенный по имени поля (с пометкой «*»). Сам реквизит «Список»
         * источником заголовка колонки не бывает.
         *
         * @param listField поле набора данных; {@code null} — в списке такого поля нет
         */
        private static Source dynamicListSource(FormItem item, AbstractDataPath path,
            DataCompositionSchemaDataSetField listField)
        {
            int last = path.getSegments().size() - 1;
            EObject fieldObject = referredObject(path, last);
            // #region agent log #1006
            StringBuilder refs = new StringBuilder();
            for (Object ref : path.getObjects())
                if (ref instanceof DataPathReferredObject referred)
                {
                    EObject object = referred.getObject();
                    refs.append(" [").append(referred.getSegmentIdx())
                        .append(referred.isVirtual() ? " virtual" : "").append(referred.isIndex() ? " index" : "")
                        .append(' ').append(object == null ? "null" : object.getClass().getSimpleName())
                        .append(object instanceof DbViewFieldDef def
                            ? " name=" + def.getName() + " nameRu=" + def.getNameRu()
                                + " presSrc=" + (def.getPresentationSource() == null ? "null"
                                    : def.getPresentationSource().getClass().getSimpleName())
                                + " md=" + (def.getMdObject() == null ? "null"
                                    : def.getMdObject().getClass().getSimpleName())
                            : "")
                        .append(']');
                }
            Global.tempLog("form-title-1006", item.getName() + " path=" + path.getSegments() //$NON-NLS-1$
                + (listField == null ? " listField=null" : " listField=" + listField.getDataPath() + " title=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + (listField.getTitle() == null ? "null" : listField.getTitle().getValue() + "/" //$NON-NLS-1$ //$NON-NLS-2$
                    + (listField.getTitle().getLocalValue() == null ? "null" //$NON-NLS-1$
                        : listField.getTitle().getLocalValue().getContent())))
                + " fieldObject=" + (fieldObject == null ? "null" : fieldObject.getClass().getSimpleName()) //$NON-NLS-1$ //$NON-NLS-2$
                + " refs:" + refs); //$NON-NLS-1$
            // #endregion
            Source fromMetadata = fieldObject != null && !(fieldObject instanceof AbstractFormAttribute)
                ? sourceOf(fieldObject) : null;
            if (fromMetadata != null)
                return fromMetadata.withListField(listField);
            String name = path.getSegments().get(last);
            return new Source(listField, EffectiveTitle.Origin.FORM_OBJECT, StringUtils.nameToText(name),
                null, listField, true);
        }

        /**
         * Динамический список, колонку которого показывает путь «Список.Поле»; {@code null} — путь
         * не про динамический список. Реквизит берётся из первого сегмента: он в той же форме,
         * BM за ним не ходит.
         */
        private static DynamicListExtInfo dynamicList(AbstractDataPath path)
        {
            if (path == null || path.getSegments().size() < 2)
                return null;
            return referredObject(path, 0) instanceof FormAttribute attribute
                && attribute.getExtInfo() instanceof DynamicListExtInfo extInfo ? extInfo : null;
        }

        /** Поле набора данных списка по пути «Список.Поле»; {@code null} — поля в списке нет. */
        private static DataCompositionSchemaDataSetField dynamicListField(DynamicListExtInfo extInfo,
            AbstractDataPath path)
        {
            List<String> segments = path.getSegments();
            String fieldPath = String.join(".", segments.subList(1, segments.size())); //$NON-NLS-1$
            for (Object field : extInfo.getFields())
            {
                if (field instanceof DataCompositionSchemaDataSetField dataSetField
                    && fieldPath.equalsIgnoreCase(dataSetField.getDataPath()))
                    return dataSetField;
            }
            return null;
        }

        /** Объект ровно этого сегмента пути; {@code null} — сегмент без объекта. */
        private static EObject referredObject(AbstractDataPath path, int segmentIdx)
        {
            for (Object ref : path.getObjects())
            {
                if (ref instanceof DataPathReferredObject referred && referred.getSegmentIdx() == segmentIdx
                    && !referred.isVirtual() && !referred.isIndex())
                    return referred.getObject();
            }
            return null;
        }

        private static Source sourceOf(Object candidate)
        {
            if (!(candidate instanceof EObject source))
                return null;
            if (source instanceof AbstractFormAttribute || source instanceof FormCommand
                || source instanceof FormStandardCommand)
                return new Source(source, EffectiveTitle.Origin.FORM_OBJECT, nameOf(source));
            if (source instanceof DbViewFieldDef fieldDef)
            {
                // Представление поля лежит не на самом поле, а на объекте, из которого оно
                // получено: реквизите справочника, стандартном реквизите, самом объекте.
                EObject presentation = fieldDef.getPresentationSource();
                if (presentation == null)
                    presentation = fieldDef.getMdObject();
                return new Source(presentation != null ? ContentUtil.getActualObject(presentation) : null,
                    EffectiveTitle.Origin.METADATA, fieldDef.getName(), fieldDef.getNameRu(), null, false);
            }
            return new Source(ContentUtil.getActualObject(source), EffectiveTitle.Origin.METADATA,
                nameOf(source));
        }

        private static String nameOf(EObject source)
        {
            return Global.invoke(source, "getName") instanceof String name ? name : null; //$NON-NLS-1$
        }

        /** Объект последнего сегмента пути к данным — от него платформа и берёт представление. */
        private static EObject referredObject(AbstractDataPath path)
        {
            if (path == null)
                return null;
            EObject best = null;
            int bestSegmentIdx = -1;
            for (Object ref : path.getObjects())
            {
                if (!(ref instanceof DataPathReferredObject referred) || referred.isVirtual()
                    || referred.isIndex() || referred.getSegmentIdx() < bestSegmentIdx)
                    continue;
                EObject object = referred.getObject();
                if (object == null)
                    continue;
                bestSegmentIdx = referred.getSegmentIdx();
                best = object;
            }
            return best;
        }

        private InheritedTitles()
        {
        }
    }

    // -----------------------------------------------------------------------
    // Эффективные иконки элементов и команд формы (EffectiveIcons)
    // -----------------------------------------------------------------------

    /**
     * Картинка элемента или команды формы → {@link Image} для списков редактора формы.
     *
     * <p>Загрузка содержимого ({@link DtImageDataRenderer} + {@link IPictureManager}) может
     * ходить в BM за общей картинкой — в отрисовке строки этому не место. Поэтому:
     * <ul>
     *   <li>в ячейку ставится уже готовый {@link Image} из кеша;</li>
     *   <li>промах кеша ставит картинку в очередь фонового джоба и возвращает {@code null};</li>
     *   <li>показанное дерево загружает картинки всех элементов в фоне; скрытие приостанавливает
     *       очередь. Обновление строк — экран плюс один экран сверху и снизу; при прокрутке берётся кеш.</li>
     * </ul>
     *
     * <p>Кеш общий на страницу редактора: одна и та же {@link Picture} (кнопка и её команда,
     * несколько кнопок с одной командой) даёт один {@link Image}. Образы освобождаются при
     * закрытии страницы.
     */
    private static final class EffectiveIcons
    {
        private static final int BATCH = 20;

        private static final int SCHEDULE_DELAY_MS = 100;

        /** Сторона значка в списках — как у штатных иконок дерева элементов. */
        private static final int ICON_SIZE = 16;

        private static final Map<FormEditorPage, PageState> STATES = new WeakHashMap<>();

        /** Состояние одной страницы: кеш образов, очередь, просмотрщики для обновления. */
        private static final class PageState
        {
            final Map<Picture, Image> images = new HashMap<>();

            /** Уже пробовали грузить — пусто или ошибка; повторно не ставим в очередь. */
            final Set<Picture> empty = new HashSet<>();

            final LinkedHashSet<Picture> pending = new LinkedHashSet<>();

            TreeViewer itemsViewer;

            Tree itemsTree;

            TableViewer commandsViewer;

            Job job;

            boolean scheduled;

            boolean itemsShown;

            boolean allItemsQueued;

            boolean enqueueScheduled;

            boolean commandsShown;

            volatile Set<Picture> activePictures = Set.of();
        }

        /**
         * Эффективная картинка элемента: своя, а у кнопки без своей — картинка команды формы.
         * {@code null} — показывать нечего (и ставить в очередь нечего).
         */
        static Picture pictureOf(FormItem item)
        {
            if (item instanceof Button button)
            {
                Picture own = present(button.getPicture());
                if (own != null)
                    return own;
                return button.getCommandName() instanceof FormCommand command
                    ? present(command.getPicture()) : null;
            }
            if (item instanceof Decoration decoration
                && decoration.getExtInfo() instanceof PictureDecorationExtInfo info)
                return present(info.getPicture());
            return null;
        }

        /** Картинка команды формы, если задана. */
        static Picture pictureOf(FormCommand command)
        {
            return command == null ? null : present(command.getPicture());
        }

        /**
         * Образ из кеша; при промахе картинка встаёт в очередь. Вызывать только из отрисовки
         * видимой строки — иначе очередь разрастётся на всё дерево.
         */
        static Image cached(FormEditorPage page, Picture picture)
        {
            if (page == null || picture == null)
                return null;
            PageState state = state(page);
            Image image = state.images.get(picture);
            if (image != null)
                return image.isDisposed() ? null : image;
            if (state.empty.contains(picture))
                return null;
            if (state.pending.add(picture))
                schedule(page, state);
            return null;
        }

        /** Подключение дерева элементов: обновлять его строки после загрузки. */
        static void installItems(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            if (page == null || viewer == null || tree == null || tree.isDisposed())
                return;
            PageState state = state(page);
            state.itemsViewer = viewer;
            state.itemsTree = tree;
            state.itemsShown = tree.isVisible();
            watchHiddenAncestors(tree, () ->
            {
                state.itemsShown = false;
                state.allItemsQueued = false;
                requested(state);
            });
            tree.addListener(SWT.Paint, event ->
            {
                state.itemsShown = tree.isVisible();
                if (!state.allItemsQueued)
                    enqueueAfterPaint(page, state);
                else
                {
                    requested(state);
                    schedule(page, state);
                }
            });
            tree.addListener(SWT.Dispose, event -> {
                PageState current = STATES.get(page);
                if (current == null)
                    return;
                current.itemsViewer = null;
                current.itemsTree = null;
                disposeIfIdle(page, current);
            });
        }

        /** Подключение списка команд формы. */
        static void installCommands(FormEditorPage page, TableViewer viewer)
        {
            if (page == null || viewer == null)
                return;
            org.eclipse.swt.widgets.Table table = viewer.getTable();
            if (table == null || table.isDisposed())
                return;
            PageState state = state(page);
            state.commandsViewer = viewer;
            state.commandsShown = table.isVisible();
            watchHiddenAncestors(table, () ->
            {
                state.commandsShown = false;
                requested(state);
            });
            table.addListener(SWT.Paint, event ->
            {
                state.commandsShown = table.isVisible();
                requested(state);
                schedule(page, state);
            });
            table.addListener(SWT.Dispose, event -> {
                PageState current = STATES.get(page);
                if (current == null)
                    return;
                current.commandsViewer = null;
                disposeIfIdle(page, current);
            });
        }

        private static Picture present(Picture picture)
        {
            if (picture == null || picture.eIsProxy())
                return null;
            if (picture instanceof PictureRef ref)
            {
                Picture target = ref.getPicture();
                if (target == null || target.eIsProxy())
                    return null;
            }
            return picture;
        }

        private static PageState state(FormEditorPage page)
        {
            return STATES.computeIfAbsent(page, key -> new PageState());
        }

        private static void disposeIfIdle(FormEditorPage page, PageState state)
        {
            if (state.itemsTree != null || state.commandsViewer != null)
                return;
            STATES.remove(page);
            if (state.job != null)
                state.job.cancel();
            for (Image image : state.images.values())
            {
                if (image != null && !image.isDisposed())
                    image.dispose();
            }
            state.images.clear();
            state.empty.clear();
            state.pending.clear();
        }

        /** Заполнить очередь всех элементов только после завершения первого кадра дерева. */
        private static void enqueueAfterPaint(FormEditorPage page, PageState state)
        {
            if (state.enqueueScheduled)
                return;
            state.enqueueScheduled = true;
            state.itemsTree.getDisplay().timerExec(0, () ->
            {
                state.enqueueScheduled = false;
                if (STATES.get(page) != state || state.itemsTree == null
                    || state.itemsTree.isDisposed() || !state.itemsTree.isVisible() || !state.itemsShown)
                    return;
                Form form = safeModel(page);
                if (form != null)
                    for (FormItem item : form.getItems())
                        enqueueItem(state, item, 0);
                state.allItemsQueued = true;
                requested(state);
                schedule(page, state);
            });
        }

        private static void enqueueItem(PageState state, FormItem item, int depth)
        {
            if (item == null || depth > 32)
                return;
            Picture picture = pictureOf(item);
            if (picture != null && !state.images.containsKey(picture) && !state.empty.contains(picture))
                state.pending.add(picture);
            if (item instanceof FormItemContainer container)
                for (FormItem child : container.getItems())
                    enqueueItem(state, child, depth + 1);
        }

        /** UI: показанное дерево обслуживает всю очередь; отдельно видимый список команд — свои строки. */
        private static List<Picture> requested(PageState state)
        {
            Set<Picture> needed = new LinkedHashSet<>();
            Tree tree = state.itemsTree;
            if (state.itemsShown && state.allItemsQueued && tree != null
                && !tree.isDisposed() && tree.isVisible())
            {
                for (Picture picture : state.pending)
                {
                    needed.add(picture);
                    if (needed.size() >= BATCH)
                        break;
                }
            }
            TableViewer viewer = state.commandsViewer;
            if (state.commandsShown && viewer != null && !viewer.getTable().isDisposed()
                && viewer.getTable().isVisible())
            {
                org.eclipse.swt.widgets.Table table = viewer.getTable();
                int top = table.getTopIndex();
                int bottom = Math.min(table.getItemCount(), top + visibleCommandLimit(table));
                for (int i = top; i < bottom; i++)
                    if (table.getItem(i).getData() instanceof FormCommand command)
                    {
                        Picture picture = pictureOf(command);
                        if (picture != null && state.pending.contains(picture))
                            needed.add(picture);
                    }
            }
            state.activePictures = Set.copyOf(needed);
            List<Picture> result = new ArrayList<>(needed);
            return result.size() > BATCH ? new ArrayList<>(result.subList(0, BATCH)) : result;
        }

        private static void schedule(FormEditorPage page, PageState state)
        {
            if (state.scheduled || state.pending.isEmpty() || requested(state).isEmpty())
                return;
            state.scheduled = true;
            if (state.job == null)
                state.job = createJob(page, state);
            state.job.schedule(SCHEDULE_DELAY_MS);
        }

        private static Job createJob(FormEditorPage page, PageState state)
        {
            Job job = new Job("Комфорт: иконки элементов формы") //$NON-NLS-1$
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    runBatch(page, state, monitor);
                    return Status.OK_STATUS;
                }
            };
            job.setSystem(true);
            job.setPriority(Job.DECORATE);
            return job;
        }

        private static void runBatch(FormEditorPage page, PageState state, IProgressMonitor monitor)
        {
            List<Picture> batch = new ArrayList<>(BATCH);
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            try
            {
                display.syncExec(() -> {
                    if (STATES.get(page) == state)
                        batch.addAll(requested(state));
                });
            }
            catch (SWTException e)
            {
                return;
            }
            if (batch.isEmpty())
            {
                display.asyncExec(() ->
                {
                    state.scheduled = false;
                    if (STATES.get(page) == state)
                        schedule(page, state);
                });
                return;
            }
            IPictureManager manager = pictureManager();
            Map<Picture, ImageData> loaded = new HashMap<>();
            for (Picture picture : batch)
            {
                if (monitor != null && monitor.isCanceled())
                    break;
                if (!state.activePictures.contains(picture))
                    continue;
                loaded.put(picture, loadImageData(picture, manager));
            }
            display.asyncExec(() -> apply(page, state, loaded));
        }

        private static IPictureManager pictureManager()
        {
            try
            {
                return ServiceAccess.get(IPictureManager.class);
            }
            catch (RuntimeException e)
            {
                return null;
            }
        }

        /**
         * Данные картинки в фоне. {@link Image} из них создаётся уже в UI-потоке.
         * Размер — {@link #ICON_SIZE}, как у колонки картинок в диалоге выбора.
         */
        private static ImageData loadImageData(Picture picture, IPictureManager manager)
        {
            if (picture == null || manager == null)
                return null;
            try
            {
                ImageData data = DtImageDataRenderer.getImageDataByPicture(picture, manager,
                    IPictureManifestQueryComputer.DEFAULT);
                if (data == null)
                {
                    manager.skipCacheValues();
                    return null;
                }
                if (data.width == ICON_SIZE && data.height == ICON_SIZE)
                    return data;
                return data.scaledTo(ICON_SIZE, ICON_SIZE);
            }
            catch (RuntimeException | LinkageError e)
            {
                Global.logError("FormEditorHook.EffectiveIcons", "loadImageData", e); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
        }

        private static void apply(FormEditorPage page, PageState state, Map<Picture, ImageData> loaded)
        {
            state.scheduled = false;
            if (STATES.get(page) != state)
                return;
            Display display = Display.getCurrent();
            for (Picture picture : loaded.keySet())
            {
                state.pending.remove(picture);
                ImageData data = loaded.get(picture);
                if (data == null || display == null || display.isDisposed())
                {
                    state.empty.add(picture);
                    continue;
                }
                Image image = new Image(display, data);
                Image previous = state.images.put(picture, image);
                if (previous != null && previous != image && !previous.isDisposed())
                    previous.dispose();
            }
            if (!loaded.isEmpty())
                refresh(state, new ArrayList<>(loaded.keySet()));
            requested(state);
            schedule(page, state);
        }

        private static void refresh(PageState state, List<Picture> batch)
        {
            Set<Picture> updated = new HashSet<>(batch);
            refreshItems(state, updated);
            refreshCommands(state, updated);
        }

        private static void refreshItems(PageState state, Set<Picture> updated)
        {
            TreeViewer viewer = state.itemsViewer;
            Tree tree = state.itemsTree;
            if (viewer == null || tree == null || tree.isDisposed()
                || viewer.getControl().isDisposed() || !tree.isVisible())
                return;
            for (TreeItem row : ItemsTree.updateRows(tree))
            {
                if (row.isDisposed() || row.getData() == null)
                    continue;
                FormItem item = ItemsTree.domainItem(row.getData());
                Picture picture = pictureOf(item);
                if (picture != null && updated.contains(picture))
                    DecorationRelay.updateItem(viewer, row);
            }
        }

        private static void refreshCommands(PageState state, Set<Picture> updated)
        {
            TableViewer viewer = state.commandsViewer;
            if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed())
                return;
            org.eclipse.swt.widgets.Table table = viewer.getTable();
            if (table.isDisposed() || !table.isVisible())
                return;
            int top = table.getTopIndex();
            int bottom = Math.min(table.getItemCount(), top + visibleCommandLimit(table));
            for (int i = top; i < bottom; i++)
            {
                org.eclipse.swt.widgets.TableItem row = table.getItem(i);
                if (row.isDisposed())
                    continue;
                Object element = row.getData();
                if (!(element instanceof FormCommand command))
                    continue;
                Picture picture = pictureOf(command);
                if (picture != null && updated.contains(picture))
                    viewer.update(element, null);
            }
        }

        static int visibleCommandLimit(org.eclipse.swt.widgets.Table table)
        {
            int height = Math.max(table.getItemHeight(), 1);
            return table.getClientArea().height / height + 2;
        }

        private EffectiveIcons()
        {
        }
    }

    // -----------------------------------------------------------------------
    // Иконки списка «Команды формы» (FormCommandsIcons)
    // -----------------------------------------------------------------------

    /**
     * В списке «Команды формы» вместо единой штатной иконки показывает собственную картинку
     * команды, если она задана. Загрузка — через {@link EffectiveIcons}, только для видимых
     * строк.
     */
    private static final class FormCommandsIcons
    {
        private static final String KEY_HOOKED = "tormozit.formCommandsIcons.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Object viewerObj = page != null
                    ? Global.getField(page, "formCommandsViewer") : null; //$NON-NLS-1$
                if (!(viewerObj instanceof TableViewer viewer))
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                org.eclipse.swt.widgets.Table table = viewer.getTable();
                if (table == null || table.isDisposed() || table.getColumnCount() == 0)
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                if (Boolean.TRUE.equals(table.getData(KEY_HOOKED)))
                    return;
                Object columnObj = Global.invoke(viewer, "getViewerColumn", Integer.valueOf(0)); //$NON-NLS-1$
                if (!(columnObj instanceof org.eclipse.jface.viewers.ViewerColumn column))
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                CellLabelProvider current = viewer.getLabelProvider(0);
                if (!(current instanceof ColumnLabelProvider base))
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                table.setData(KEY_HOOKED, Boolean.TRUE);
                column.setLabelProvider(new CommandIconLabelProvider(page, base));
                EffectiveIcons.installCommands(page, viewer);
                table.addListener(SWT.Paint, event -> refreshVisibleIcons(page, viewer, table));
                installWidthFit(table);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.FormCommandsIcons", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /** Двойной клик по значку использования выполняет штатное «Перейти». */
        private static void handleUsageDoubleClick(Event event, FormEditorPage page,
            TableViewer viewer, org.eclipse.swt.widgets.Table table)
        {
            if (table.isDisposed() || table.getColumnCount() < 2)
                return;
            org.eclipse.swt.widgets.TableItem row = table.getItem(new Point(event.x, event.y));
            if (row == null || row.isDisposed() || !(row.getData() instanceof FormCommand command)
                || !row.getBounds(1).contains(event.x, event.y))
                return;
            event.doit = false;
            table.getDisplay().asyncExec(() -> {
                if (table.isDisposed() || page.getSite() == null)
                    return;
                viewer.setSelection(new StructuredSelection(command), false);
                table.getDisplay().asyncExec(() -> {
                    if (table.isDisposed() || page.getSite() == null)
                        return;
                    Object group = Global.getField(page, "formCommandsActionsGroup"); //$NON-NLS-1$
                    if (group != null)
                    {
                        Global.invoke(group, "calculateAvailablesGoToTtems"); //$NON-NLS-1$
                        Global.invokeVoid(group, "runGoToAction"); //$NON-NLS-1$
                    }
                });
            });
        }

        /** Сужает пустой остаток первой колонки, если он создаёт прокрутку при открытии. */
        private static void installWidthFit(org.eclipse.swt.widgets.Table table)
        {
            Runnable fit = () -> {
                if (table.isDisposed() || table.getColumnCount() < 2)
                    return;
                int clientWidth = table.getClientArea().width;
                int otherWidth = 0;
                for (int i = 1; i < table.getColumnCount(); i++)
                    otherWidth += table.getColumn(i).getWidth();
                org.eclipse.swt.widgets.TableColumn nameColumn = table.getColumn(0);
                int target = clientWidth - otherWidth;
                int total = nameColumn.getWidth() + otherWidth;
                if (clientWidth <= 0 || total <= clientWidth || target < 50)
                    return;
                org.eclipse.swt.graphics.GC gc = new org.eclipse.swt.graphics.GC(table);
                try
                {
                    for (org.eclipse.swt.widgets.TableItem item : table.getItems())
                    {
                        Image image = item.getImage(0);
                        int needed = gc.textExtent(item.getText(0)).x
                            + (image != null ? image.getBounds().width + 8 : 0) + 12;
                        if (needed > target)
                            return;
                    }
                }
                finally
                {
                    gc.dispose();
                }
                nameColumn.setWidth(target);
            };
            table.addListener(SWT.Resize, event -> fit.run());
            Display display = table.getDisplay();
            final boolean[] paintPending = { false };
            table.addListener(SWT.Paint, event -> {
                if (paintPending[0])
                    return;
                paintPending[0] = true;
                display.asyncExec(() -> {
                    paintPending[0] = false;
                    fit.run();
                });
            });
            for (int delay : new int[] { 0, 100, 400 })
                display.timerExec(delay, fit);
        }

        private static final String KEY_REFRESH_STAMP = "tormozit.formCommandsIcons.refreshed"; //$NON-NLS-1$

        private static final int REFRESH_INTERVAL_MS = 1000;

        /** Сверяет иконки видимых строк с моделью — смена картинки в «Свойствах» доходит без F5. */
        private static void refreshVisibleIcons(FormEditorPage page, TableViewer viewer,
            org.eclipse.swt.widgets.Table table)
        {
            if (table.isDisposed() || page == null)
                return;
            long now = System.currentTimeMillis();
            if (table.getData(KEY_REFRESH_STAMP) instanceof Long last
                && now - last.longValue() < REFRESH_INTERVAL_MS)
                return;
            table.setData(KEY_REFRESH_STAMP, Long.valueOf(now));
            if (!(viewer.getLabelProvider(0) instanceof CommandIconLabelProvider provider))
                return;
            int top = table.getTopIndex();
            int bottom = Math.min(table.getItemCount(),
                top + EffectiveIcons.visibleCommandLimit(table));
            List<Object> stale = new ArrayList<>();
            for (int i = top; i < bottom; i++)
            {
                org.eclipse.swt.widgets.TableItem row = table.getItem(i);
                if (row.isDisposed() || !(row.getData() instanceof FormCommand command))
                    continue;
                if (provider.getImage(command) != row.getImage(0))
                    stale.add(command);
            }
            if (stale.isEmpty())
                return;
            table.getDisplay().asyncExec(() -> {
                if (table.isDisposed())
                    return;
                for (Object element : stale)
                    viewer.update(element, null);
            });
        }

        private static void scheduleRetry(FormEditor editor, int attempt)
        {
            if (attempt >= MAX_ATTEMPTS || editor.getSite() == null)
                return;
            Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }

        private static final class CommandIconLabelProvider extends ColumnLabelProvider
        {
            private final FormEditorPage page;

            private final ColumnLabelProvider base;

            CommandIconLabelProvider(FormEditorPage page, ColumnLabelProvider base)
            {
                this.page = page;
                this.base = base;
            }

            @Override
            public String getText(Object element)
            {
                return base.getText(element);
            }

            @Override
            public Image getImage(Object element)
            {
                if (element instanceof FormCommand command)
                {
                    Picture picture = EffectiveIcons.pictureOf(command);
                    if (picture != null)
                    {
                        Image image = EffectiveIcons.cached(page, picture);
                        if (image != null)
                            return image;
                        // Ещё грузится — временно штатная, чтобы строка не мигала пустотой.
                    }
                }
                return base.getImage(element);
            }

            @Override
            public Color getForeground(Object element)
            {
                return base.getForeground(element);
            }

            @Override
            public Color getBackground(Object element)
            {
                return base.getBackground(element);
            }

            @Override
            public String getToolTipText(Object element)
            {
                return base.getToolTipText(element);
            }
        }

        private FormCommandsIcons()
        {
        }
    }

    /** Сохраняет «Действие» команд и предлагает перенос кода обработчиков между формами. */
    private static final class FormPaste
    {
        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            Shell shell = aliveShell(editor.getSite());
            if (shell == null)
                return;
            FormEditorPage page = findFormPage(editor);
            boolean commandsReady = attachGroup(page, "formCommandsActionsGroup"); //$NON-NLS-1$
            boolean itemsReady = attachGroup(page, "itemsActionsGroup"); //$NON-NLS-1$
            if ((commandsReady && itemsReady) || attempt >= 100)
                return;
            shell.getDisplay().timerExec(200, () -> {
                if (!shell.isDisposed())
                    attach(editor, attempt + 1);
            });
        }

        private static boolean attachGroup(FormEditorPage page, String field)
        {
            Object group = page != null ? Global.getField(page, field) : null;
            Object action = group != null ? Global.getField(group, "pasteAction") : null; //$NON-NLS-1$
            Object delegates = action != null ? Global.getField(action, "dropDelegates") : null; //$NON-NLS-1$
            if (!(delegates instanceof IDropDelegate[] items) || items.length == 0)
            {
                return false;
            }
            for (int i = 0; i < items.length; i++)
            {
                IDropDelegate original = items[i];
                if (original instanceof HandlerPasteDelegate)
                    continue;
                // Поля и класс подтверждены в FormEditorPage/FormItemPasteAction EDT.
                String type = original.getClass().getName();
                if (type.equals("com._1c.g5.v8.dt.form.internal.ui.dnd.CopyFormCommandDropDelegate")) //$NON-NLS-1$
                {
                    Object service = Global.getField(page, "formCommandManagementService"); //$NON-NLS-1$
                    if (!(service instanceof FormCommandManagementService management))
                    {
                        return false;
                    }
                    original = new CommandPasteDelegate(page, management, original);
                }
                else if (!type.equals(
                    "com._1c.g5.v8.dt.form.internal.ui.editor.item.CopyToExternalFormByFormItemDropDelegate") //$NON-NLS-1$
                    && !type.equals(
                        "com._1c.g5.v8.dt.form.internal.ui.editor.item.CopyFormItemByPasteFormItemDropDelegate") //$NON-NLS-1$
                    && !type.equals(
                        "com._1c.g5.v8.dt.form.internal.ui.editor.item.CreateButtonByPasteCommandDropDelegate")) //$NON-NLS-1$
                    continue;
                items[i] = new HandlerPasteDelegate(page, original);
            }
            return true;
        }

        private static final class HandlerPasteDelegate implements IDropDelegate
        {
            private final FormEditorPage page;
            private final IDropDelegate original;

            HandlerPasteDelegate(FormEditorPage page, IDropDelegate original)
            {
                this.page = page;
                this.original = original;
            }

            @Override
            public boolean isDropSupported(Collection<TransferObject<?>> objects, DropEvent event)
            {
                return original.isDropSupported(objects, event);
            }

            @Override
            public boolean isDropAsSibling(Collection<TransferObject<?>> objects, DropEvent event)
            {
                return original.isDropAsSibling(objects, event);
            }

            @Override
            public boolean isCopyAction()
            {
                return original.isCopyAction();
            }

            @Override
            public void process(Collection<TransferObject<?>> objects, DropEvent event)
            {
                Map<Form, Set<String>> handlers = collectHandlers(page, objects);
                Set<URI> before = entities(page.getModel()).keySet();
                original.process(objects, event);
                Map<URI, EObject> inserted = entities(page.getModel());
                inserted.keySet().removeAll(before);
                queueInsertedSelection(page, inserted.values());
                if (!inserted.isEmpty())
                    page.getSite().getShell().getDisplay().asyncExec(() -> {
                        if (aliveShell(page.getSite()) == null)
                            return;
                        selectInserted(page, inserted.values(), false);
                        if (!handlers.isEmpty())
                        {
                            try
                            {
                                offerHandlers(page, handlers);
                            }
                            finally
                            {
                                selectInserted(page, inserted.values(), true);
                            }
                        }
                    });
            }
        }

        private static Map<URI, EObject> entities(Form form)
        {
            Map<URI, EObject> entities = new LinkedHashMap<>();
            var contents = form.eAllContents();
            while (contents.hasNext())
            {
                EObject object = contents.next();
                if (object instanceof FormItem || object instanceof FormCommand)
                    entities.put(EcoreUtil.getURI(object), object);
                else if (object instanceof com._1c.g5.v8.dt.bsl.model.Module)
                    contents.prune();
            }
            return entities;
        }

        private static void selectInserted(FormEditorPage page, Collection<EObject> inserted, boolean restorePage)
        {
            if (aliveShell(page.getSite()) == null)
                return;
            if (restorePage)
            {
                page.getEditor().setActivePage(page.getId());
                page.getSite().getPage().activate(page.getEditor());
            }
            List<EObject> items = new ArrayList<>();
            List<EObject> commands = new ArrayList<>();
            for (EObject object : inserted)
            {
                if (object instanceof FormItem)
                    items.add(object);
                else if (object instanceof FormCommand)
                    commands.add(object);
            }
            if (!commands.isEmpty())
                page.setSelection(FormEditorComponent.FORM_COMMANDS, items.isEmpty(), commands.toArray());
            if (!items.isEmpty())
                page.setSelection(FormEditorComponent.ITEMS, true, items.toArray());
            queueInsertedSelection(page, inserted);
        }

        /** EDT применяет это выделение после обновления модели и наполнения списков. */
        private static void queueInsertedSelection(FormEditorPage page, Collection<EObject> inserted)
        {
            // Поля подтверждены в FormEditorPage, FormEditorStateSwitcher и FormObjectEventRefreshContributor.
            Object switcher = Global.getField(page, "stateSwitcher"); //$NON-NLS-1$
            Object listeners = switcher == null ? null : Global.getField(switcher, "listeners"); //$NON-NLS-1$
            if (!(listeners instanceof org.eclipse.core.runtime.ListenerList<?> list))
            {
                return;
            }
            for (Object listener : list.getListeners())
            {
                if (!listener.getClass().getName().equals(
                    "com._1c.g5.v8.dt.form.internal.ui.editor.refresher.FormObjectEventRefreshContributor")) //$NON-NLS-1$
                    continue;
                Object raw = Global.getField(listener, "updater"); //$NON-NLS-1$
                if (!(raw instanceof com._1c.g5.v8.dt.form.ui.editor.refresher.ISelectionUpdater updater))
                    continue;
                for (FormEditorComponent component : new FormEditorComponent[] {
                    FormEditorComponent.FORM_COMMANDS, FormEditorComponent.ITEMS })
                {
                    Object[] objects = inserted.stream().filter(object -> component == FormEditorComponent.ITEMS
                        ? object instanceof FormItem : object instanceof FormCommand).toArray();
                    if (objects.length == 0)
                        continue;
                    updater.update(component, objects);
                }
                return;
            }
        }

        private static Map<Form, Set<String>> collectHandlers(FormEditorPage page,
            Collection<TransferObject<?>> objects)
        {
            Map<Form, Set<String>> result = new LinkedHashMap<>();
            if (formV8Project(page) instanceof IExtensionProject)
                return result;
            URI target = EcoreUtil.getURI(page.getModel());
            for (TransferObject<?> transfer : objects)
            {
                Form source = transfer.getSourceForm();
                if (target.equals(EcoreUtil.getURI(source)) || !(transfer.getObject() instanceof EObject object))
                    continue;
                Set<String> names = new LinkedHashSet<>();
                addHandlerName(object, names);
                object.eAllContents().forEachRemaining(child -> addHandlerName(child, names));
                if (!names.isEmpty())
                    result.computeIfAbsent(source, key -> new LinkedHashSet<>()).addAll(names);
            }
            return result;
        }

        private static void addHandlerName(EObject object, Set<String> names)
        {
            String name = object instanceof EventHandler handler ? handler.getName()
                : object instanceof CommandHandler handler ? handler.getName() : null;
            if (name != null && !name.isBlank())
                names.add(name);
        }

        private static void offerHandlers(FormEditorPage page, Map<Form, Set<String>> handlers)
        {
            Shell shell = aliveShell(page.getSite());
            if (shell == null)
                return;
            String title = Global.withPluginWindowTitle("Перенос обработчиков");
            if (!MessageDialog.openQuestion(shell, title,
                "Скопировать в модуль этой формы код методов-обработчиков вставленных команд и элементов?"
                    + "\n\nОдноимённые методы в принимающем модуле будут сохранены."
                    + " Вызываемые обработчиками вспомогательные методы не переносятся."))
            {
                return;
            }
            try
            {
                Map<String, String> code = new LinkedHashMap<>();
                List<String> skipped = new ArrayList<>();
                for (Map.Entry<Form, Set<String>> entry : handlers.entrySet())
                {
                    Set<String> requested = new HashSet<>();
                    entry.getValue().forEach(name -> requested.add(name.toLowerCase(Locale.ROOT)));
                    Map<String, String> methods = moduleMethods(moduleEditor(page, entry.getKey()).getDocument(), requested);
                    for (String name : entry.getValue())
                    {
                        String key = name.toLowerCase(Locale.ROOT);
                        String text = methods.get(key);
                        if (text == null)
                            skipped.add(name + " — не найден в исходном модуле");
                        else if (code.containsKey(key) && !code.get(key).equals(text))
                            throw new IllegalStateException("Разные исходные методы имеют имя «" + name + "».");
                        else
                            code.putIfAbsent(key, text);
                    }
                }
                if (!code.isEmpty())
                {
                    XtextEditor editor = moduleEditor(page, page.getModel());
                    if (!editor.isEditable())
                        throw new IllegalStateException("Модуль принимающей формы недоступен для редактирования.");
                    IXtextDocument document = editor.getDocument();
                    Set<String> existing = moduleMethods(document, null).keySet();
                    StringBuilder addition = new StringBuilder();
                    for (Map.Entry<String, String> entry : code.entrySet())
                    {
                        if (existing.contains(entry.getKey()))
                            skipped.add(entry.getKey() + " — уже есть в принимающем модуле");
                        else
                            addition.append("\r\n\r\n").append(entry.getValue().strip()); //$NON-NLS-1$
                    }
                    if (addition.length() > 0)
                    {
                        // Одна правка документа: общий шаг отмены для всех перенесённых методов.
                        int offset = methodInsertionOffset(document);
                        document.replace(offset, 0, addition.append("\r\n\r\n").toString()); //$NON-NLS-1$
                    }
                }
                if (!skipped.isEmpty())
                    MessageDialog.openInformation(shell, title, "Пропущены методы:\n\n" + String.join("\n", skipped));
            }
            catch (Exception e)
            {
                MessageDialog.openError(shell, title, "Не удалось перенести код обработчиков.\n\n" + e.getMessage());
            }
        }

        private static XtextEditor moduleEditor(FormEditorPage page, Form form)
        {
            if (form.getModule() == null)
                throw new IllegalStateException("У формы нет модуля.");
            IEditorPart part = new OpenHelper(page.getSite().getPage()).openEditor(form.getMdForm());
            if (part instanceof FormEditor formEditor)
            {
                // Страница лениво создаёт вложенный редактор при активации.
                var active = formEditor.setActivePage(FormEditorModulePage.PAGE_ID);
                part = active instanceof FormEditorModulePage modulePage ? modulePage.getEmbeddedEditor() : null;
            }
            XtextEditor editor = part instanceof XtextEditor textEditor ? textEditor : null;
            if (editor == null || editor.getDocument() == null)
                throw new IllegalStateException("Не удалось открыть модуль формы.");
            return editor;
        }

        private static int methodInsertionOffset(IXtextDocument document)
        {
            return document.readOnly((IUnitOfWork<Integer, XtextResource>) resource -> {
                if (resource == null || resource.getParseResult() == null
                    || resource.getParseResult().hasSyntaxErrors()
                    || !(resource.getParseResult().getRootASTElement() instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                    throw new IllegalStateException("Модуль не разобран или содержит синтаксические ошибки.");
                int offset = document.getLength();
                for (com._1c.g5.v8.dt.bsl.model.Statement statement : module.allStatements())
                {
                    EObject boundary = statement;
                    // Метод должен оказаться вне условий компиляции исполняемого кода.
                    for (EObject parent = statement.eContainer(); parent != null && parent != module;
                        parent = parent.eContainer())
                        if (parent instanceof com._1c.g5.v8.dt.bsl.model.IfPreprocessor)
                            boundary = parent;
                    var node = NodeModelUtils.findActualNodeFor(boundary);
                    if (node == null)
                        throw new IllegalStateException("Не найдена граница исполняемого кода модуля.");
                    offset = Math.min(offset, node.getTotalOffset());
                }
                // Общее условие с объявлениями и телом нельзя разрезать без изменения контекста.
                List<EObject> declarations = new ArrayList<>(module.allDeclareStatements());
                declarations.addAll(module.allMethods());
                for (EObject declaration : declarations)
                {
                    var node = NodeModelUtils.findActualNodeFor(declaration);
                    if (node == null || node.getTotalEndOffset() > offset)
                        throw new IllegalStateException(
                            "Не удалось отделить объявления от исполняемого кода модуля. Перенесите методы вручную.");
                }
                return offset;
            });
        }

        private static Map<String, String> moduleMethods(IXtextDocument document, Set<String> requested)
        {
            return document.readOnly((IUnitOfWork<Map<String, String>, XtextResource>) resource -> {
                if (resource == null || resource.getParseResult() == null
                    || resource.getParseResult().hasSyntaxErrors()
                    || !(resource.getParseResult().getRootASTElement() instanceof com._1c.g5.v8.dt.bsl.model.Module module))
                    throw new IllegalStateException("Модуль не разобран или содержит синтаксические ошибки.");
                Map<String, String> methods = new LinkedHashMap<>();
                for (com._1c.g5.v8.dt.bsl.model.Method method : module.allMethods())
                {
                    String key = method.getName().toLowerCase(Locale.ROOT);
                    if (requested == null)
                        methods.putIfAbsent(key, ""); //$NON-NLS-1$
                    else if (requested.contains(key))
                        methods.merge(key, methodCode(document, method), (first, next) -> first + "\r\n\r\n" + next); //$NON-NLS-1$
                }
                return methods;
            });
        }

        /** Переносит также исходные условия компиляции, оставляя прочие ветви пустыми. */
        private static String methodCode(IXtextDocument document, com._1c.g5.v8.dt.bsl.model.Method method)
            throws org.eclipse.jface.text.BadLocationException
        {
            var node = NodeModelUtils.findActualNodeFor(method);
            if (node == null)
                throw new IllegalStateException("Не найден текст метода «" + method.getName() + "».");
            String code = document.get(node.getTotalOffset(), node.getTotalLength());
            EObject child = method;
            for (EObject parent = method.eContainer(); parent != null; child = parent, parent = parent.eContainer())
            {
                if (!(parent instanceof com._1c.g5.v8.dt.bsl.model.IfPreprocessor conditional))
                    continue;
                var outer = NodeModelUtils.findActualNodeFor(parent);
                List<com._1c.g5.v8.dt.bsl.model.PreprocessorConditional> branches = new ArrayList<>();
                branches.add(conditional.getIfPart());
                branches.addAll(conditional.getElsIfParts());
                if (conditional.getElseElement() != null)
                    branches.add(conditional.getElseElement());
                if (outer == null)
                    throw new IllegalStateException("Не найден текст условия компиляции.");
                int offset = outer.getTotalOffset();
                StringBuilder wrapped = new StringBuilder();
                boolean found = false;
                for (var branch : branches)
                {
                    var body = NodeModelUtils.findActualNodeFor(branch.getItem());
                    if (body == null || body.getTotalOffset() < offset
                        || body.getTotalEndOffset() > outer.getTotalEndOffset())
                        throw new IllegalStateException("Не удалось определить границы ветви условия компиляции.");
                    wrapped.append(document.get(offset, body.getTotalOffset() - offset));
                    if (branch == child)
                    {
                        wrapped.append("\r\n").append(code.strip()).append("\r\n"); //$NON-NLS-1$
                        found = true;
                    }
                    offset = body.getTotalEndOffset();
                }
                if (!found)
                    throw new IllegalStateException("Не найдена ветвь условия для метода «" + method.getName() + "».");
                wrapped.append(document.get(offset, outer.getTotalEndOffset() - offset));
                code = wrapped.toString();
            }
            return code;
        }

        private static final class CommandPasteDelegate implements IDropDelegate
        {
            private final FormEditorPage page;
            private final FormCommandManagementService management;
            private final IDropDelegate original;

            CommandPasteDelegate(FormEditorPage page, FormCommandManagementService management,
                IDropDelegate original)
            {
                this.page = page;
                this.management = management;
                this.original = original;
            }

            @Override
            public boolean isDropSupported(Collection<TransferObject<?>> objects, DropEvent event)
            {
                return original.isDropSupported(objects, event);
            }

            @Override
            public boolean isDropAsSibling(Collection<TransferObject<?>> objects, DropEvent event)
            {
                return original.isDropAsSibling(objects, event);
            }

            @Override
            public boolean isCopyAction()
            {
                return original.isCopyAction();
            }

            @Override
            public void process(Collection<TransferObject<?>> objects, DropEvent event)
            {
                IV8Project project = formV8Project(page);
                if (project == null || project instanceof IExtensionProject
                    || objects.stream().anyMatch(object -> !(object.getObject() instanceof FormCommand command)
                        || command.getAction() != null
                            && !(command.getAction() instanceof FormCommandHandlerContainer)))
                {
                    original.process(objects, event);
                    return;
                }
                List<IBmTask<?>> tasks = new ArrayList<>(objects.size());
                for (TransferObject<?> object : objects)
                {
                    FormCommand source = (FormCommand)object.getObject();
                    // action и handler — containment: копируется имя, не ссылка на исходную форму.
                    FormCommand copy = EcoreUtil.copy(source);
                    tasks.add(new AddFormCommandTask(management, page.getModel(), copy));
                }
                if (tasks.size() == 1)
                    page.getEditingContext().execute(tasks.get(0));
                else if (!tasks.isEmpty())
                    page.getEditingContext().execute(new BmCompoundTask(tasks));
            }
        }

        private FormPaste()
        {
        }
    }

    // -----------------------------------------------------------------------
    // Переупорядочивание подменю
    // -----------------------------------------------------------------------

    private static void sortEventItems(IMenuManager eventsMenu)
    {
        List<IContributionItem> items = collectExpandedItems(eventsMenu);
        if (items.size() <= 1)
            return;

        List<IContributionItem> sorted = new ArrayList<>(items);
        sorted.sort((a, b) ->
        {
            int orderA = getEventOrder(a);
            int orderB = getEventOrder(b);
            if (orderA != orderB)
                return Integer.compare(orderA, orderB);
            return getItemLabel(a).compareToIgnoreCase(getItemLabel(b));
        });

        if (items.equals(sorted))
            return;

        eventsMenu.removeAll();
        for (IContributionItem item : sorted)
            eventsMenu.add(item);
    }

    /** Разворачивает {@link CompoundContributionItem} EDT в плоский список пунктов. */
    private static List<IContributionItem> collectExpandedItems(IMenuManager menu)
    {
        List<IContributionItem> result = new ArrayList<>();
        for (IContributionItem item : menu.getItems())
        {
            if (item == null || !item.isVisible())
                continue;
            if (item instanceof CompoundContributionItem)
            {
                IContributionItem[] sub = invokeGetContributionItems((CompoundContributionItem) item);
                if (sub == null)
                    continue;
                for (IContributionItem child : sub)
                {
                    if (child != null && child.isVisible())
                        result.add(child);
                }
            }
            else
            {
                result.add(item);
            }
        }
        return result;
    }

    // -----------------------------------------------------------------------
    // Утилиты
    // -----------------------------------------------------------------------

    /** {@link CompoundContributionItem#getContributionItems()} — protected. */
    private static IContributionItem[] invokeGetContributionItems(CompoundContributionItem item)
    {
        try
        {
            Method m = CompoundContributionItem.class.getDeclaredMethod("getContributionItems"); //$NON-NLS-1$
            m.setAccessible(true);
            return (IContributionItem[]) m.invoke(item);
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private static boolean isEventsMenuText(String text)
    {
        return EVENTS_SUBMENU_TEXT.equals(stripMnemonics(text));
    }

    private static String stripMnemonics(String text)
    {
        if (text == null)
            return ""; //$NON-NLS-1$
        return text.replace("&", ""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static int getEventOrder(IContributionItem item)
    {
        String label = getItemLabel(item);
        if (label.isEmpty())
            return Integer.MAX_VALUE;
        for (Map.Entry<String, Integer> entry : FORM_EVENT_ORDER.entrySet())
            if (label.contains(entry.getKey()))
                return entry.getValue();
        return Integer.MAX_VALUE;
    }

    private static String getItemLabel(IContributionItem item)
    {
        if (item == null)
            return ""; //$NON-NLS-1$

        String eventName = getCommandParameter(item, EDT_EVENT_NAME_PARAM);
        if (!eventName.isEmpty())
            return eventName;

        try
        {
            Class<?> cls = item.getClass();
            while (cls != null && cls != Object.class)
            {
                for (java.lang.reflect.Field f : cls.getDeclaredFields())
                {
                    String name = f.getName();
                    if (!"label".equals(name) && !"text".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
                        continue;
                    f.setAccessible(true);
                    Object v = f.get(item);
                    if (v instanceof String && !((String) v).isEmpty())
                        return (String) v;
                }
                cls = cls.getSuperclass();
            }
        }
        catch (Exception ignored) {}

        String id = item.getId();
        return id != null ? id : ""; //$NON-NLS-1$
    }

    private static String getCommandParameter(IContributionItem item, String key)
    {
        try
        {
            Class<?> cls = item.getClass();
            while (cls != null && cls != Object.class)
            {
                for (java.lang.reflect.Field f : cls.getDeclaredFields())
                {
                    if (!"parameters".equals(f.getName()) //$NON-NLS-1$
                            && !"commandParameterMap".equals(f.getName())) //$NON-NLS-1$
                        continue;
                    f.setAccessible(true);
                    Object v = f.get(item);
                    if (!(v instanceof Map))
                        continue;
                    Object value = ((Map<?, ?>) v).get(key);
                    if (value instanceof String && !((String) value).isEmpty())
                        return (String) value;
                }
                cls = cls.getSuperclass();
            }
        }
        catch (Exception ignored) {}
        return ""; //$NON-NLS-1$
    }

    private static Map<String, Integer> buildOrderMap(String... names)
    {
        Map<String, Integer> map = new HashMap<>(names.length * 2);
        for (int i = 0; i < names.length; i++)
            map.put(names[i], i);
        return map;
    }

    // -----------------------------------------------------------------------
    // Команды метаданных в деревьях редактора формы → «Свойства» (issue #541)
    // -----------------------------------------------------------------------

    /**
     * Выделение узла в дереве «Независимые команды»/«Параметризуемые команды» вкладки «Глобальные
     * команды» редактора формы должно показывать свойства общей команды в панели «Свойства» — до
     * этой доработки панель не реагировала вовсе. Элементы дерева — обёртки {@link IMappingModel}
     * ({@code IndependentCommand}/{@code ParameterizedCommand}/{@code ParameterizedCommandPath}/
     * {@code GroupNode} из {@code form-model}), а не сам объект метаданных: панель «Свойства» не
     * умеет строить по ним свойства. Настоящий объект — {@link IMappingModel#getDomain()} (для
     * общей команды это сам {@code CommonCommand}, поскольку {@code BasicCommand} — и
     * {@code Command}, и {@code MdObject} одновременно).
     * В «Командном интерфейсе» добавленные команды обёрнуты дополнительно в
     * {@link FormCommandInterfaceItem}; автоматические команды лежат в домене напрямую.
     */
    private static final class GlobalCommandsProperties
    {
        private static final String KEY_HOOKED = "tormozit.formGlobalCommandsProperties.hooked"; //$NON-NLS-1$

        private static final String KEY_COMMAND_INTERFACE = "tormozit.formCommandInterfaceProperties.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> {
                attach(editor, 0);
                attachCommandInterface(editor, 0);
            });
        }

        private static void attachCommandInterface(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Tree tree = getViewerTree(page, "commandInterfaceViewer"); //$NON-NLS-1$
                if (tree == null || tree.isDisposed())
                {
                    if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                        Display.getDefault().timerExec(RETRY_DELAY_MS,
                                () -> attachCommandInterface(editor, attempt + 1));
                    return;
                }
                tree.setData(KEY_COMMAND_INTERFACE, Boolean.TRUE);
                hook(page, tree, "commandInterfaceActionsGroup"); //$NON-NLS-1$
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsProperties", "attachCommandInterface", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Tree independentTree = getViewerTree(page, "independentCommandsViewer"); //$NON-NLS-1$
                Tree parameterizedTree = getViewerTree(page, "parametrizedCommandsViewer"); //$NON-NLS-1$
                if (independentTree == null || independentTree.isDisposed()
                    || parameterizedTree == null || parameterizedTree.isDisposed())
                {
                    if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                        Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
                    return;
                }
                hook(page, independentTree, "independentCommandActionsGroup"); //$NON-NLS-1$
                hook(page, parameterizedTree, "parametrizedCommandActionGroup"); //$NON-NLS-1$
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsProperties", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void hook(FormEditorPage page, Tree tree, String actionsGroupField)
        {
            if (Boolean.TRUE.equals(tree.getData(KEY_HOOKED)))
                return;
            tree.setData(KEY_HOOKED, Boolean.TRUE);
            // Одиночный клик/выделение — только обновить содержимое уже открытой панели
            // «Свойства», без активации и без фокуса. Открывает панель и забирает фокус —
            // только двойной клик (SWT.DefaultSelection), как двойной клик по любому списку EDT.
            tree.addListener(SWT.Selection, event -> onSelection(page, tree, actionsGroupField));
            tree.addListener(SWT.DefaultSelection, event -> onDefaultSelection(page, tree, actionsGroupField));
        }

        /** Одиночное выделение — только доменный объект в общий {@link ISelectionProvider} страницы. */
        private static void onSelection(FormEditorPage page, Tree tree, String actionsGroupField)
        {
            try
            {
                EObject target = resolveSelectedDomain(tree);
                if (target == null)
                    return;
                updatePropertiesContentQuietly(page, target);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsProperties", "onSelection", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /**
         * Отдаёт корректный доменный объект в тот же {@link ISelectionProvider}, что и все
         * остальные деревья вкладки ({@code attributesViewer}, {@code itemsViewer} и т.п.) —
         * {@code FormMultiControlSelectionProvider} самой {@code FormEditorPage}
         * ({@code page.getSite().getSelectionProvider()}). Панель «Свойства» (как и любой другой
         * подписчик {@code ISelectionService}) сама решает, что с этим делать; штатно это чтение
         * без активации и без фокуса — тот же путь, каким «Свойства» тихо обновляются от клика по
         * реквизитам или элементам формы.
         *
         * <p>Раньше здесь были прямые вызовы {@code IPropertySheetPage} в обход этого провайдера
         * (push вместо pull) — они и открывали дверь для проблем с фокусом при активной панели
         * «Свойства» (см. историю issue541: {@code FormActionsGroup.setSelectionAndNavigateToProperties}
         * сама дёргает {@code IPropertySheetPage.setFocus()}, что при неактивной части приводило к
         * реактивации и возврату фокуса на дерево).
         */
        private static void updatePropertiesContentQuietly(FormEditorPage page, EObject target)
        {
            IWorkbenchPartSite site = page.getSite();
            ISelectionProvider provider = site != null ? site.getSelectionProvider() : null;
            if (provider == null)
                return;
            provider.setSelection(new StructuredSelection(target));
        }

        /** Двойной клик — как везде в EDT: открыть панель «Свойства» и перевести в неё фокус. */
        private static void onDefaultSelection(FormEditorPage page, Tree tree, String actionsGroupField)
        {
            try
            {
                EObject target = resolveSelectedDomain(tree);
                if (target == null)
                    return;
                Object group = Global.getField(page, actionsGroupField);
                if (group == null)
                    return;
                ShowPropertiesHandler.run(page.getSite());
                Global.invokeVoid(group, "setSelectionAndNavigateToProperties", new StructuredSelection(target)); //$NON-NLS-1$
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsProperties", "onDefaultSelection", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static EObject resolveSelectedDomain(Tree tree)
        {
            if (tree.isDisposed())
                return null;
            TreeItem[] selection = tree.getSelection();
            if (selection.length != 1)
                return null;
            Object data = selection[0].getData();
            if (!(data instanceof IMappingModel<?> mapping))
                return null;
            Object domain = mapping.getDomain();
            if (Boolean.TRUE.equals(tree.getData(KEY_COMMAND_INTERFACE)))
            {
                if (domain instanceof FormCommandInterfaceItem item)
                    domain = item.getCommand();
                // Группы, команды формы и стандартные команды обслуживает сама EDT.
                if (!(domain instanceof com._1c.g5.v8.dt.mcore.Command) || !(domain instanceof MdObject))
                    return null;
            }
            return domain instanceof EObject eObject ? eObject : null;
        }
    }

    /**
     * Поле фильтра «Глобальные команды» (вкладка «Команды формы»): штатное поле —
     * один {@code StyledText} ({@code txtSearchGlobalCommand}) на оба дерева сразу, независимые
     * и параметризуемые команды ({@code independentCommandsViewer} / {@code parametrizedCommandsViewer}),
     * каждое со своим штатным {@code AefTreeViewerFilter} на то же поле.
     *
     * <p>Штатное поле заменяется на {@link FilterInputBox} (история запросов, компактная ширина);
     * отбор — общий {@link SmartMatcher} на оба дерева сразу, как в {@link ItemsTree}: строка видна,
     * если совпало её имя или совпал кто-то из потомков. Найденное подсвечивается
     * ({@link SmartMatchHighlight}) — колонка каждого дерева получает обёртку над штатным
     * {@code ColumnLabelProvider} (значок и цвета остаются штатными, как {@code NameLabelProvider}
     * у {@link ItemsTree}).
     */
    static final class GlobalCommandsFilter
    {
        private static final String KEY_HOOKED = "tormozit.formGlobalCommandsFilter.hooked"; //$NON-NLS-1$

        private static final String KEY_MATCHER = "tormozit.formGlobalCommandsFilter.matcher"; //$NON-NLS-1$

        private static final String KEY_BOX = "tormozit.formGlobalCommandsFilter.box"; //$NON-NLS-1$

        /** Дерево ждёт применения отбора из {@link #applyText}, после него получит фокус. */
        private static final String KEY_FOCUS_TREE = "tormozit.formGlobalCommandsFilter.focusTree"; //$NON-NLS-1$

        /**
         * Накладывает текст в поле фильтра деревьев «Глобальные команды» и запускает отбор — как
         * если бы пользователь ввёл его сам (тот же {@code performSearch}, что при выборе строки
         * из истории).
         */
        static void applyText(Tree tree, String text)
        {
            if (tree == null || tree.isDisposed() || !(tree.getData(KEY_BOX) instanceof FilterInputBox filter))
                return;
            // Фокус — дереву, не полю: отбор считается в фоне и применяется позже (applyToViewer),
            // поэтому флаг гасится там, а не здесь.
            tree.setData(KEY_FOCUS_TREE, Boolean.TRUE);
            filter.setText(text);
            Global.invoke(filter.widget(), "performSearch"); //$NON-NLS-1$
            tree.setFocus();
        }

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            FormEditorPage page = findFormPage(editor);
            boolean done = page != null && attachViewers(
                Global.getField(page, "independentCommandsViewer"), //$NON-NLS-1$
                Global.getField(page, "parametrizedCommandsViewer"), //$NON-NLS-1$
                Global.getField(page, "txtSearchGlobalCommand")); //$NON-NLS-1$
            if (!done)
                scheduleRetry(editor, attempt);
        }

        /**
         * Подключает отбор к паре деревьев «Независимые»/«Параметризуемые» и штатному полю поиска
         * — вкладки «Глобальные команды» редактора формы и окна «Выбор команды»
         * ({@link CommandChooseDialogHook}: те же деревья и поле, поля другого класса).
         *
         * @return {@code false} — виджеты ещё не готовы, нужен повтор; {@code true} — подключено
         *         (или подключать нечего/не удалось)
         */
        static boolean attachViewers(Object independentObj, Object parametrizedObj, Object searchObj)
        {
            try
            {
                if (!(independentObj instanceof TreeViewer independentViewer)
                    || !(parametrizedObj instanceof TreeViewer parametrizedViewer)
                    || !(searchObj instanceof StyledText searchText) || searchText.isDisposed())
                    return false;
                Tree independentTree = independentViewer.getTree();
                Tree parametrizedTree = parametrizedViewer.getTree();
                if (independentTree == null || independentTree.isDisposed() || independentTree.getColumnCount() == 0
                    || parametrizedTree == null || parametrizedTree.isDisposed() || parametrizedTree.getColumnCount() == 0)
                    return false;
                if (Boolean.TRUE.equals(searchText.getData(KEY_HOOKED)))
                    return true;
                searchText.setData(KEY_HOOKED, Boolean.TRUE);

                ColumnLabelProvider independentBase = wrapColumnHighlight(independentViewer, independentTree);
                ColumnLabelProvider parametrizedBase = wrapColumnHighlight(parametrizedViewer, parametrizedTree);
                if (independentBase == null || parametrizedBase == null)
                    return true;

                // Штатные AefTreeViewerFilter читают то же поле — после его замены обращение
                // к уже уничтоженному контролу бросило бы SWTException при каждой перерисовке.
                clearFilters(independentViewer);
                clearFilters(parametrizedViewer);

                // onSearch здесь — только чтобы FilterInputBox.create() завёл историю и клавиши
                // (installHistoryCommit); реальный слушатель ставится ниже, через сам SearchBox —
                // ему приходит готовый text, а не запрос виджету, который на фоновом потоке недоступен.
                FilterInputBox filter = FilterInputBox.replacePatternText(searchText,
                    FilterInputBox.Scope.GLOBAL_COMMANDS, () -> { /* см. ниже */ });
                if (filter == null)
                    return true;
                // Многословный отбор ходит по всей модели обоих деревьев (getChildren на каждый
                // узел) — на большой конфигурации это заметно на глаз при каждой букве. Штатный
                // SearchBox сам умеет считать не в UI-потоке (см. Navigator — тот же приём).
                filter.widget().setRunSearchOnUiThread(false);
                filter.widget().setSearchListener((text, monitor) -> applyFilter(independentViewer,
                    independentTree, independentBase, parametrizedViewer, parametrizedTree,
                    parametrizedBase, text, false));

                // Стрелки/PgUp/PgDn/Enter из поля фильтра — по дереву с непустым результатом:
                // сперва «Независимые», иначе «Параметризуемые» (второе бывает пустым чаще).
                independentTree.setData(KEY_BOX, filter);
                parametrizedTree.setData(KEY_BOX, filter);
                FilterInputBoxListNavigation.installTreeNavigation(filter.widget(),
                    () -> independentTree.getItemCount() > 0 ? independentTree : parametrizedTree);
                return true;
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsFilter", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
                return true;
            }
        }

        private static void scheduleRetry(FormEditor editor, int attempt)
        {
            if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }

        /** Снимает штатный отбор дерева (единственная колонка, единственный фильтр). */
        private static void clearFilters(TreeViewer viewer)
        {
            for (ViewerFilter existing : viewer.getFilters())
                viewer.removeFilter(existing);
        }

        /**
         * Оборачивает штатный {@code ColumnLabelProvider} единственной колонки дерева обёрткой
         * с подсветкой вхождений фильтра; возвращает исходный провайдер — по нему же ищет отбор.
         */
        private static ColumnLabelProvider wrapColumnHighlight(TreeViewer viewer, Tree tree)
        {
            if (!(viewer.getLabelProvider(0) instanceof ColumnLabelProvider base))
                return null;
            TreeViewerColumn column = new TreeViewerColumn(viewer, tree.getColumn(0));
            column.setLabelProvider(new HighlightLabelProvider(base, tree));
            return base;
        }

        /**
         * Вызывается уже не в UI-потоке ({@code setRunSearchOnUiThread(false)}) — тяжёлый обход
         * модели (весь {@link #computeVisible}) считается здесь же, в фоне; на UI-поток выносится
         * только применение готового результата ({@link #applyToViewer}).
         */
        private static void applyFilter(TreeViewer independentViewer, Tree independentTree,
            ColumnLabelProvider independentBase, TreeViewer parametrizedViewer, Tree parametrizedTree,
            ColumnLabelProvider parametrizedBase, String pattern, boolean restoreSelection)
        {
            try
            {
                // Widget.isDisposed() штатно можно звать из любого потока — этим и ограничивается
                // обращение к SWT до попадания в syncExec ниже.
                if (independentTree.isDisposed() || parametrizedTree.isDisposed())
                    return;
                SmartMatcher matcher = new SmartMatcher(pattern != null ? pattern : ""); //$NON-NLS-1$
                Set<Object> independentAll = Collections.newSetFromMap(new IdentityHashMap<>());
                Set<Object> parametrizedAll = Collections.newSetFromMap(new IdentityHashMap<>());
                Set<Object> independentVisible =
                    computeVisible(independentViewer, matcher, independentBase, independentAll);
                Set<Object> parametrizedVisible =
                    computeVisible(parametrizedViewer, matcher, parametrizedBase, parametrizedAll);
                Display display = independentTree.getDisplay();
                if (display == null || display.isDisposed())
                    return;
                // Штатный пересчёт редактора (в т.ч. при активации) строит модель сопоставления
                // заново — элементы становятся другими объектами, и набор по идентичности их не
                // узнаёт: деревья пустели. Встретив незнакомый элемент, отбор пересчитывается.
                Runnable rerun = () -> {
                    Job job = new Job("Комфорт: отбор глобальных команд") //$NON-NLS-1$
                    {
                        @Override
                        protected IStatus run(IProgressMonitor monitor)
                        {
                            applyFilter(independentViewer, independentTree, independentBase,
                                parametrizedViewer, parametrizedTree, parametrizedBase, pattern, true);
                            return Status.OK_STATUS;
                        }
                    };
                    job.setSystem(true);
                    job.schedule();
                };
                display.syncExec(() -> {
                    independentTree.setData(KEY_MATCHER, matcher);
                    parametrizedTree.setData(KEY_MATCHER, matcher);
                    applyToViewer(independentViewer, independentVisible, independentAll, rerun,
                        restoreSelection);
                    applyToViewer(parametrizedViewer, parametrizedVisible, parametrizedAll, rerun,
                        restoreSelection);
                });
            }
            catch (Exception e)
            {
                // Здесь — фоновый поток SearchBox$SearchJob: необработанное исключение штатно
                // всплывает как пугающий тост «Произошла внутренняя ошибка» вместо тихой записи в лог.
                Global.logError("FormEditorHook.GlobalCommandsFilter", "applyFilter", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /**
         * Обход модели дерева вне UI-потока: набор узлов, которые останутся видимыми — совпало имя
         * своё или чьего-то потомка. {@code null} — фильтр пуст, отбора нет вовсе.
         */
        private static Set<Object> computeVisible(TreeViewer viewer, SmartMatcher matcher,
            ColumnLabelProvider textSource, Set<Object> all)
        {
            if (matcher.isEmpty)
                return null;
            if (!(viewer.getContentProvider() instanceof ITreeContentProvider content))
                return Set.of();
            Object input = viewer.getInput();
            Set<Object> visible = Collections.newSetFromMap(new IdentityHashMap<>());
            if (input != null)
            {
                for (Object root : content.getElements(input))
                    collectVisible(content, textSource, matcher, root, visible, all);
            }
            return visible;
        }

        private static boolean collectVisible(ITreeContentProvider content, ColumnLabelProvider textSource,
            SmartMatcher matcher, Object element, Set<Object> visible, Set<Object> all)
        {
            if (element == null)
                return false;
            all.add(element);
            boolean childMatched = false;
            for (Object child : content.getChildren(element))
            {
                if (collectVisible(content, textSource, matcher, child, visible, all))
                    childMatched = true;
            }
            String text = textSource.getText(element);
            if (childMatched || matcher.matches(text != null ? text : "")) //$NON-NLS-1$
            {
                visible.add(element);
                return true;
            }
            return false;
        }

        /** Только UI-поток (вызывается из {@code display.syncExec} в {@link #applyFilter}). */
        private static void applyToViewer(TreeViewer viewer, Set<Object> visible, Set<Object> all,
            Runnable rerun, boolean restoreSelection)
        {
            if (viewer.getControl().isDisposed())
                return;
            for (ViewerFilter existing : viewer.getFilters())
            {
                if (existing instanceof MatchFilter)
                    viewer.removeFilter(existing);
            }
            if (visible != null)
                viewer.addFilter(new MatchFilter(visible, all, rerun));
            // AutoSelectionFormTreeViewer.preservingSelection: если у дерева ДО refresh() было
            // выделение и его элемент пропал из отбора, он сам выбирает соседний узел — а это
            // ловит GlobalCommandsProperties и открывает панель «Свойства», забирая фокус у поля
            // фильтра. Пустое выделение на входе — единственное, что снимает этот откат целиком
            // (проверка getSelectionCount()==0 у самого AutoSelectionFormTreeViewer).
            viewer.getTree().deselectAll();
            viewer.refresh();
            // При отборе дерево разворачивается, при его очистке (visible == null) — сворачивается:
            // после сброса фильтра пользователь ждёт компактный вид, а не все ветви сразу.
            // setAutoExpandLevel тут не помог бы: JFace применяет его только в internalInitializeTree
            // (populateInitial при setInput), а не в refresh() — проверено по исходнику AbstractTreeViewer.
            if (visible != null)
            {
                viewer.expandAll();
                // Пересчёт из-за пересборки модели (активация редактора): deselectAll выше снял
                // выделение — возвращаем ту же строку по пути подписей. При вводе пользователем
                // нового текста не восстанавливаем — выделение там снимается намеренно.
                if (restoreSelection
                    && viewer.getTree().getData(GlobalCommandsExpansion.KEY_STATE) instanceof GlobalCommandsExpansion state)
                    state.restoreCurrent();
            }
            else
            {
                viewer.collapseAll();
                // Запомненные раскрытые пути относились к прежнему виду — иначе следующий
                // пересчёт редактора раскрыл бы их снова (см. GlobalCommandsExpansion).
                if (viewer.getTree().getData(GlobalCommandsExpansion.KEY_STATE) instanceof GlobalCommandsExpansion state)
                    state.expanded.clear();
            }
            // Win32 после refresh()/expandAll() иногда не пересчитывает горизонтальную полосу
            // прокрутки под текущий набор строк — остаётся от прежнего, более широкого состояния.
            // Не прячем полосу, а форсируем пересчёт: layout() у TreeColumnLayout заново кладёт
            // границы дерева, отчего Windows пересчитывает свою полосу под фактическое содержимое.
            Composite columnHost = viewer.getControl().getParent();
            if (columnHost != null && !columnHost.isDisposed())
                columnHost.layout(true, true);
            if (Boolean.TRUE.equals(viewer.getTree().getData(KEY_FOCUS_TREE)))
            {
                viewer.getTree().setData(KEY_FOCUS_TREE, null);
                viewer.getTree().setFocus();
            }
        }

        private static SmartMatcher matcherOf(Tree tree)
        {
            return tree != null && !tree.isDisposed()
                && tree.getData(KEY_MATCHER) instanceof SmartMatcher matcher ? matcher : null;
        }

        /**
         * Отбор строк по уже готовому набору из {@link #computeVisible} — сам обход модели в
         * {@code select()} не делается, чтобы не считать её заново в UI-потоке при каждой
         * перерисовке.
         */
        private static final class MatchFilter
            extends ViewerFilter
        {
            private final Set<Object> visible;

            /** Все элементы, обойденные при расчёте, — чтобы отличить «не подошёл» от «новый объект». */
            private final Set<Object> all;

            private final Runnable rerun;

            private boolean rerunRequested;

            MatchFilter(Set<Object> visible, Set<Object> all, Runnable rerun)
            {
                this.visible = visible;
                this.all = all;
                this.rerun = rerun;
            }

            @Override
            public boolean select(Viewer viewer, Object parentElement, Object element)
            {
                if (all.contains(element))
                    return visible.contains(element);
                // Элемент не из того обхода, по которому считался отбор: модель пересобрана.
                // Пока пересчёт идёт — показываем всё; новый MatchFilter заменит этот.
                if (!rerunRequested)
                {
                    rerunRequested = true;
                    rerun.run();
                }
                return true;
            }
        }

        /** Обёртка над штатным провайдером колонки: значок и цвета штатные, текст — с подсветкой. */
        private static final class HighlightLabelProvider
            extends StyledCellLabelProvider
        {
            private final ColumnLabelProvider base;

            private final Tree tree;

            HighlightLabelProvider(ColumnLabelProvider base, Tree tree)
            {
                super(COLORS_ON_SELECTION);
                this.base = base;
                this.tree = tree;
            }

            @Override
            public void update(ViewerCell cell)
            {
                Object element = cell.getElement();
                String text = base.getText(element);
                StyledString styled = new StyledString(text == null ? "" : text); //$NON-NLS-1$
                SmartMatcher matcher = matcherOf(tree);
                if (matcher != null && !matcher.isEmpty)
                    SmartMatchHighlight.applyRanges(styled, matcher.getHighlightRanges(styled.getString()), tree);
                cell.setText(styled.toString());
                cell.setStyleRanges(styled.getStyleRanges());
                cell.setImage(base.getImage(element));
                cell.setForeground(base.getForeground(element));
                cell.setBackground(base.getBackground(element));
                super.update(cell);
            }

            @Override
            public String getToolTipText(Object element)
            {
                return base.getToolTipText(element);
            }
        }
    }

    /**
     * Раскрытие деревьев «Глобальные команды» (независимые и параметризуемые) при штатном
     * пересчёте редактора формы. Отложенный пересчёт ({@code FormEditorRefresher} →
     * {@code FormEditorPage.refresh} → {@code refresh()} деревьев) идёт в том числе при каждой
     * активации редактора и строит модель сопоставления команд заново: JFace не узнаёт в новых
     * объектах старые строки, пересоздаёт их свёрнутыми, а выделение уходит на соседа.
     *
     * <p>Каждое дерево помнит пути (цепочки подписей от корня) последних {@link #MAX_EXPANDED}
     * раскрытых пользователем узлов и текущий узел. Уничтожение запомненной строки или её
     * дочерней строки означает, что пересчёт пересоздал строки: после него ({@code asyncExec})
     * пути раскрываются заново, текущий узел выделяется снова. При наложенном отборе
     * ({@link GlobalCommandsFilter}) не восстанавливается — там дерево раскрывает сам отбор.
     */
    private static final class GlobalCommandsExpansion
    {
        private static final String KEY_STATE = "tormozit.formGlobalCommandsExpansion.state"; //$NON-NLS-1$

        private static final String KEY_WATCHED = "tormozit.formGlobalCommandsExpansion.watched"; //$NON-NLS-1$

        private static final int MAX_EXPANDED = 10;

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        private final TreeViewer viewer;

        private final Tree tree;

        /** Пути раскрытых узлов, последний раскрытый — первым. */
        private final List<List<String>> expanded = new ArrayList<>();

        private List<String> current;

        private boolean restoreScheduled;

        /** Число выполненных восстановлений — см. {@link #onSelection}. */
        private int restoreCount;

        private GlobalCommandsExpansion(TreeViewer viewer)
        {
            this.viewer = viewer;
            this.tree = viewer.getTree();
        }

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Object independent = page != null ? Global.getField(page, "independentCommandsViewer") : null; //$NON-NLS-1$
                Object parametrized = page != null ? Global.getField(page, "parametrizedCommandsViewer") : null; //$NON-NLS-1$
                if (!(independent instanceof TreeViewer independentViewer)
                    || !(parametrized instanceof TreeViewer parametrizedViewer)
                    || independentViewer.getTree().isDisposed() || parametrizedViewer.getTree().isDisposed())
                {
                    if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                        Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
                    return;
                }
                hook(independentViewer);
                hook(parametrizedViewer);
                // Значки проблем у параметризуемых команд — тот же штатный DecoratingColumLabelProvider.
                DecorationRelay.install(parametrizedViewer);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsExpansion", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void hook(TreeViewer viewer)
        {
            Tree tree = viewer.getTree();
            if (tree.getData(KEY_STATE) != null)
                return;
            GlobalCommandsExpansion state = new GlobalCommandsExpansion(viewer);
            tree.setData(KEY_STATE, state);
            tree.addListener(SWT.Expand, event -> state.onExpand(event.item));
            tree.addListener(SWT.Collapse, event -> state.onCollapse(event.item));
            tree.addListener(SWT.Selection, event -> state.onSelection());
        }

        private void onExpand(Widget widget)
        {
            if (!(widget instanceof TreeItem item))
                return;
            List<String> path = pathOf(item);
            expanded.remove(path);
            expanded.add(0, path);
            while (expanded.size() > MAX_EXPANDED)
                expanded.remove(expanded.size() - 1);
            // Дочерние строки к этому моменту уже созданы: слушатель JFace на SWT.Expand
            // подключён при создании дерева, раньше этого.
            watch(item);
        }

        private void onCollapse(Widget widget)
        {
            if (!(widget instanceof TreeItem item))
                return;
            List<String> path = pathOf(item);
            // Вложенные узлы свёрнутого узла тоже забываются: иначе их восстановление
            // раскрыло бы и его самого.
            expanded.removeIf(candidate -> startsWith(candidate, path));
        }

        /**
         * Win32 сам переносит выделение на соседа/родителя, когда пересчёт сворачивает или
         * уничтожает выделенную строку, и SWT сообщает это обычным {@code SWT.Selection}. Такой
         * выбор — не пользовательский и не должен перезаписать текущий узел до восстановления.
         * Поэтому текущий узел запоминается отложенно и только если за это время пересчёт не
         * начался ({@link #restoreScheduled}) и восстановление не прошло ({@link #restoreCount}):
         * уничтожение выделенной строки (она всегда под наблюдением) случается либо до события,
         * либо в том же пересчёте, раньше этого {@code asyncExec}.
         */
        private void onSelection()
        {
            TreeItem[] selection = tree.getSelection();
            if (selection.length != 1 || restoreScheduled)
                return;
            TreeItem item = selection[0];
            List<String> path = pathOf(item);
            int countAtEvent = restoreCount;
            tree.getDisplay().asyncExec(() -> {
                if (tree.isDisposed() || item.isDisposed() || restoreScheduled || restoreCount != countAtEvent)
                    return;
                current = path;
                watchItem(item);
            });
        }

        /** Сама строка и её дочерние строки: при пересчёте JFace уничтожает хотя бы одну из них. */
        private void watch(TreeItem item)
        {
            watchItem(item);
            for (TreeItem child : item.getItems())
                watchItem(child);
        }

        private void watchItem(TreeItem item)
        {
            if (item.getData(KEY_WATCHED) != null)
                return;
            item.setData(KEY_WATCHED, Boolean.TRUE);
            item.addListener(SWT.Dispose, event -> scheduleRestore());
        }

        private void scheduleRestore()
        {
            if (restoreScheduled || tree.isDisposed())
                return;
            restoreScheduled = true;
            tree.getDisplay().asyncExec(this::restore);
        }

        private void restore()
        {
            restoreScheduled = false;
            restoreCount++;
            try
            {
                if (tree.isDisposed())
                    return;
                SmartMatcher matcher = GlobalCommandsFilter.matcherOf(tree);
                if (matcher != null && !matcher.isEmpty)
                    return;
                // Старые пути — первыми: так раскрытие вложенного узла не зависит от порядка.
                for (int i = expanded.size() - 1; i >= 0; i--)
                {
                    TreeItem item = findItem(expanded.get(i), true);
                    if (item == null)
                        continue;
                    if (!item.getExpanded() && item.getData() != null)
                        viewer.setExpandedState(item.getData(), true);
                    watch(item);
                }
                restoreCurrent();
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.GlobalCommandsExpansion", "restore", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private void restoreCurrent()
        {
            if (current == null)
                return;
            // Текущий узел ищется только среди видимых строк: свёрнутого пользователем узла
            // выделение раскрывать не должно.
            TreeItem item = findItem(current, false);
            if (item == null || item.getData() == null)
                return;
            TreeItem[] selection = tree.getSelection();
            if (selection.length != 1 || selection[0] != item)
                viewer.setSelection(new StructuredSelection(item.getData()), true);
            watchItem(item);
        }

        /**
         * Строка по пути подписей. {@code expandAncestors} — раскрывать по дороге свёрнутые узлы
         * (JFace создаёт дочерние строки только при раскрытии); иначе свёрнутый предок = не найдено.
         */
        private TreeItem findItem(List<String> path, boolean expandAncestors)
        {
            TreeItem[] items = tree.getItems();
            TreeItem found = null;
            for (int i = 0; i < path.size(); i++)
            {
                found = null;
                for (TreeItem candidate : items)
                {
                    if (path.get(i).equals(candidate.getText()))
                    {
                        found = candidate;
                        break;
                    }
                }
                if (found == null)
                    return null;
                if (i < path.size() - 1)
                {
                    if (!found.getExpanded())
                    {
                        if (!expandAncestors || found.getData() == null)
                            return null;
                        viewer.setExpandedState(found.getData(), true);
                    }
                    items = found.getItems();
                }
            }
            return found;
        }

        private static List<String> pathOf(TreeItem item)
        {
            List<String> path = new ArrayList<>();
            for (TreeItem cur = item; cur != null; cur = cur.getParentItem())
                path.add(0, cur.getText());
            return path;
        }

        private static boolean startsWith(List<String> path, List<String> prefix)
        {
            return path.size() >= prefix.size() && path.subList(0, prefix.size()).equals(prefix);
        }
    }

    // -----------------------------------------------------------------------
    // Перетаскивание из навигатора в дерево реквизитов формы (AttributesDrop)
    // -----------------------------------------------------------------------

    /**
     * Перетаскивание объекта метаданных из навигатора в дерево реквизитов формы: в дереве
     * находится реквизит формы с типом {@code *Объект.<ИмяОбъектаВладельца>}, раскрывается и
     * активируется строка перетащенного поля. Для табличной части и её реквизита путь
     * раскрывается по цепочке ({@code Объект → Товары → Цена}); для самого объекта
     * активируется строка реквизита-объекта.
     *
     * <p>Модель ничего не меняет — это только навигация по дереву (штатный сброс на дерево
     * реквизитов ничего не делает).
     *
     * <p>У дерева уже есть свой {@link DropTarget} ({@code DndSupport} формы), поэтому второй
     * создавать нельзя — SWT это запрещает: к существующему добавляется тип переноса навигатора
     * ({@link LocalSelectionTransfer}) и свой слушатель. Наш слушатель добавляется последним и
     * потому решает судьбу {@code event.detail}.
     */
    private static final class AttributesDrop
    {
        private static final String KEY_HOOKED = "tormozit.formAttributesDrop.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Tree tree = getAttributesTree(page);
                if (tree == null || tree.isDisposed())
                {
                    if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                        Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
                    return;
                }
                if (Boolean.TRUE.equals(tree.getData(KEY_HOOKED)))
                    return;
                tree.setData(KEY_HOOKED, Boolean.TRUE);
                hookDropTarget(page, tree);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.AttributesDrop", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void hookDropTarget(FormEditorPage page, Tree tree)
        {
            Object existing = tree.getData(DND.DROP_TARGET_KEY);
            DropTarget target = existing instanceof DropTarget dropTarget ? dropTarget
                : new DropTarget(tree, DND.DROP_COPY | DND.DROP_MOVE | DND.DROP_LINK);
            target.setTransfer(withLocalSelectionTransfer(target.getTransfer()));
            target.addDropListener(new DropTargetAdapter()
            {
                @Override public void dragEnter(DropTargetEvent event)            { allow(event); }
                @Override public void dragOver(DropTargetEvent event)             { allow(event); }
                @Override public void dragOperationChanged(DropTargetEvent event) { allow(event); }
                @Override public void dropAccept(DropTargetEvent event)           { allow(event); }

                @Override
                public void drop(DropTargetEvent event)
                {
                    MdObject dragged = draggedMdObject();
                    if (dragged == null)
                        return;
                    Display.getDefault().asyncExec(() -> reveal(page, tree, dragged));
                }

                private void allow(DropTargetEvent event)
                {
                    if (draggedMdObject() == null)
                        return;
                    preferLocalSelectionDataType(event);
                    event.detail = DND.DROP_MOVE;
                    event.feedback = DND.FEEDBACK_SELECT | DND.FEEDBACK_SCROLL;
                }
            });
        }

        private static Transfer[] withLocalSelectionTransfer(Transfer[] transfers)
        {
            Transfer[] source = transfers != null ? transfers : new Transfer[0];
            for (Transfer transfer : source)
            {
                if (transfer == LocalSelectionTransfer.getTransfer())
                    return source;
            }
            Transfer[] extended = Arrays.copyOf(source, source.length + 1);
            extended[source.length] = LocalSelectionTransfer.getTransfer();
            return extended;
        }

        /** Из предложенных типов переноса выбираем «своё» выделение навигатора. */
        private static void preferLocalSelectionDataType(DropTargetEvent event)
        {
            if (event.dataTypes == null)
                return;
            for (TransferData dataType : event.dataTypes)
            {
                if (LocalSelectionTransfer.getTransfer().isSupportedType(dataType))
                {
                    event.currentDataType = dataType;
                    return;
                }
            }
        }

        /** Объект метаданных перетаскиваемого элемента навигатора; иначе {@code null}. */
        private static MdObject draggedMdObject()
        {
            Object selection = LocalSelectionTransfer.getTransfer().getSelection();
            if (!(selection instanceof IStructuredSelection structured) || structured.size() != 1)
                return null;
            Object element = structured.getFirstElement();
            if (element == null || element instanceof PropertyInfo
                    || NavigatorTreeElementLabels.isGroupNode(element))
                return null;
            EObject model = NavigatorElementModels.resolveEObject(element);
            if (model == null)
                return null;
            EObject actual = ContentUtil.getActualObject(model);
            return actual instanceof MdObject mdObject ? mdObject : null;
        }

        private static PropertyInfo reveal(FormEditorPage page, Tree tree, MdObject dragged)
        {
            if (tree.isDisposed())
                return null;
            Object viewerObj = Global.getField(page, "attributesViewer"); //$NON-NLS-1$
            if (!(viewerObj instanceof TreeViewer viewer))
                return null;

            List<MdObject> chain = ownerChain(dragged);
            if (chain.isEmpty())
                return null;
            MdObject owner = chain.get(0);

            TreeItem mainItem = findMainAttributeItem(tree);
            if (isDynamicListAttributeItem(mainItem))
            {
                TreeItem fieldItem = findMetadataItem(viewer, mainItem, dragged);
                TreeItem target = fieldItem != null ? fieldItem : mainItem;
                selectItem(viewer, tree, target);
                if (fieldItem == null)
                {
                    ToastNotification.show("Реквизиты формы", //$NON-NLS-1$
                        "В основном реквизите формы не найдено поле «" + dragged.getName() + "»", //$NON-NLS-1$ //$NON-NLS-2$
                        4_000);
                }
                return target.getData() instanceof PropertyInfo info ? info : null;
            }

            TreeItem item = findObjectAttributeItem(tree, owner);
            if (item == null)
            {
                ToastNotification.show("Реквизиты формы", //$NON-NLS-1$
                    "Не найден основной реквизит формы для объекта «" + owner.getName() + "»", 4_000); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }

            for (int i = 1; i < chain.size(); i++)
            {
                TreeItem child = findChildItem(viewer, item, chain.get(i));
                if (child == null)
                    break;
                item = child;
            }
            selectItem(viewer, tree, item);
            return item.getData() instanceof PropertyInfo info ? info : null;
        }

        /** Корневая строка основного реквизита формы. */
        private static TreeItem findMainAttributeItem(Tree tree)
        {
            for (TreeItem item : tree.getItems())
            {
                if (!item.isDisposed() && item.getData() instanceof PropertyInfo info
                    && info.getSource() instanceof FormAttribute attribute && attribute.isMain())
                    return item;
            }
            return null;
        }

        private static boolean isDynamicListAttributeItem(TreeItem item)
        {
            return item != null && !item.isDisposed()
                && item.getData() instanceof PropertyInfo info
                && info.getSource() instanceof FormAttribute attribute
                && attribute.getExtInfo() instanceof DynamicListExtInfo;
        }

        /** Ищет поле метаданных только внутри основного динамического списка формы. */
        private static TreeItem findMetadataItem(TreeViewer viewer, TreeItem parent, EObject metadata)
        {
            Set<Object> expandedBySearch = new LinkedHashSet<>();
            TreeItem found = findMetadataItem(viewer, parent, metadata, expandedBySearch);
            collapseUninteresting(viewer, found, expandedBySearch);
            return found;
        }

        private static TreeItem findMetadataItem(TreeViewer viewer, TreeItem parent, EObject metadata,
            Set<Object> expandedBySearch)
        {
            Object parentData = parent.getData();
            if (parentData != null && !viewer.getExpandedState(parentData))
            {
                expandedBySearch.add(parentData);
                viewer.setExpandedState(parentData, true);
            }
            for (TreeItem item : parent.getItems())
            {
                if (item.isDisposed())
                    continue;
                if (item.getData() instanceof PropertyInfo info)
                {
                    EObject resolved = resolveMetadataPropertyEObject(info);
                    if (sameEObject(resolved, metadata))
                        return item;
                    if (isFormAttributeReferenceNode(info))
                        continue;
                    if (isFormAttributeDateNode(info))
                        continue;
                    if (isFormAttributeDefinedTypeNode(info))
                        continue;
                    if (isDataCompositionSettingsNode(info))
                        continue;
                }
                TreeItem nested = findMetadataItem(viewer, item, metadata, expandedBySearch);
                if (nested != null)
                    return nested;
            }
            return null;
        }

        /**
         * Сворачивает узлы, раскрытые поиском, но не ведущие к найденному реквизиту: остаётся
         * только путь {@code parent → … → found}.
         */
        private static void collapseUninteresting(TreeViewer viewer, TreeItem found,
            Set<Object> expandedBySearch)
        {
            if (expandedBySearch.isEmpty())
                return;
            Set<Object> keepExpanded = new HashSet<>();
            for (TreeItem cur = found; cur != null && !cur.isDisposed(); cur = cur.getParentItem())
                keepExpanded.add(cur.getData());
            for (Object data : expandedBySearch)
            {
                if (data != null && !keepExpanded.contains(data))
                    viewer.setExpandedState(data, false);
            }
        }

        /**
         * Служебная ветка схемы компоновки данных динамического списка (Порядок, Отбор,
         * Группировка, УсловноеОформление, Параметры, КомпоновщикНастроек). Метаданные в неё
         * никогда не резолвятся ({@link #resolveMetadataPropertyEObject}), а КомпоновщикНастроек
         * рекурсивно содержит копии остальных веток — спускаться в неё при поиске реквизита
         * заведомо бесполезно и на форме с настроенной СКД может быть очень дорого.
         */
        private static boolean isDataCompositionSettingsNode(PropertyInfo info)
        {
            TypeDescription valueType = info.getValueType();
            if (valueType == null)
                return false;
            for (TypeItem typeItem : valueType.getTypes())
            {
                if (typeItem == null)
                    continue;
                TypeItem resolved = typeItem;
                if (typeItem.eIsProxy() && info.getForm() != null)
                    resolved = (TypeItem)EcoreUtil.resolve(typeItem, info.getForm());
                String typeName = McoreUtil.getTypeName(resolved);
                if (typeName != null
                    && (typeName.contains("КомпоновкиДанных") || typeName.contains("DataComposition"))) //$NON-NLS-1$ //$NON-NLS-2$
                    return true;
            }
            return false;
        }

        /**
         * Цепочка от объекта-владельца к перетащенному элементу:
         * {@code [Справочник.Организации, Товары, Цена]}. Конфигурация в цепочку не входит.
         */
        private static List<MdObject> ownerChain(MdObject dragged)
        {
            List<MdObject> chain = new ArrayList<>();
            for (EObject cur = dragged; cur != null; cur = cur.eContainer())
            {
                if (cur instanceof Configuration)
                    break;
                if (cur instanceof MdObject mdObject)
                    chain.add(mdObject);
            }
            Collections.reverse(chain);
            return chain;
        }

        /** Корневая строка дерева реквизитов с типом {@code *Объект.<владелец>}. */
        private static TreeItem findObjectAttributeItem(Tree tree, MdObject owner)
        {
            for (TreeItem item : tree.getItems())
            {
                if (item.isDisposed() || !(item.getData() instanceof PropertyInfo info))
                    continue;
                if (isObjectTypeOf(info, owner))
                    return item;
            }
            return null;
        }

        /** Тип реквизита формы — {@code *Объект.<имя владельца>} (или английское {@code *Object.…}),
         * а также менеджер/набор записей регистра: {@code *МенеджерЗаписи.<имя>},
         * {@code *НаборЗаписей.<имя>} и {@code *RecordManager.…}, {@code *RecordSet.…}. */
        private static boolean isObjectTypeOf(PropertyInfo info, MdObject owner)
        {
            TypeDescription valueType = info.getValueType();
            String ownerName = owner.getName();
            if (valueType == null || ownerName == null || ownerName.isEmpty())
                return false;

            for (TypeItem typeItem : valueType.getTypes())
            {
                if (typeItem == null)
                    continue;
                TypeItem resolved = typeItem;
                if (typeItem.eIsProxy() && info.getForm() != null)
                    resolved = (TypeItem)EcoreUtil.resolve(typeItem, info.getForm());
                String typeName = McoreUtil.getTypeName(resolved);
                if (typeName == null)
                    continue;
                int dot = typeName.lastIndexOf('.');
                if (dot < 0 || !typeName.substring(dot + 1).equals(ownerName))
                    continue;
                String category = typeName.substring(0, dot);
                if (category.endsWith("Object") || category.endsWith("Объект") //$NON-NLS-1$ //$NON-NLS-2$
                    || category.endsWith("RecordManager") || category.endsWith("МенеджерЗаписи") //$NON-NLS-1$ //$NON-NLS-2$
                    || category.endsWith("RecordSet") || category.endsWith("НаборЗаписей")) //$NON-NLS-1$ //$NON-NLS-2$
                    return true;
            }
            return false;
        }

        /** Дочерняя строка раскрытого узла, соответствующая объекту метаданных. */
        private static TreeItem findChildItem(TreeViewer viewer, TreeItem parent, MdObject child)
        {
            Object parentData = parent.getData();
            if (parentData != null)
                viewer.setExpandedState(parentData, true);
            String name = child.getName();
            if (name == null || name.isEmpty())
                return null;
            for (TreeItem item : parent.getItems())
            {
                if (item.isDisposed() || !(item.getData() instanceof PropertyInfo info))
                    continue;
                if (name.equals(info.getName()) || name.equals(info.getNameRu()))
                    return item;
            }
            return null;
        }

        private static void selectItem(TreeViewer viewer, Tree tree, TreeItem item)
        {
            if (item.isDisposed() || tree.isDisposed())
                return;
            Object data = item.getData();
            if (data != null)
                viewer.setSelection(new StructuredSelection(data), true);
            if (tree.getSelectionCount() == 0)
            {
                tree.setSelection(item);
                tree.showItem(item);
            }
            tree.setFocus();
        }
    }

    // -----------------------------------------------------------------------
    // Представление штатной колонки «Тип значения» дерева реквизитов формы
    // -----------------------------------------------------------------------

    /**
     * Пересылка событий менеджера декораторов деревьям формы — индикаторы проблем.
     * <p>
     * Значки проблем деревьям элементов, реквизитов и параметризуемых команд даёт декоратор, подключённый штатным
     * {@code ProblemsDecorationHelper.addProblemDecoration} → EMF {@code DecoratingColumLabelProvider}.
     * Тот, в отличие от JFace {@code DecoratingLabelProvider}, не переопределяет {@code addListener}
     * и события декоратора дереву не пересылает. Лёгкие декораторы считаются асинхронно: первый
     * {@code getImage} отдаёт картинку без значка, готовый значок приходит позже событием менеджера
     * декораторов, которое дерево не слышит. Отсюда «при открытии значков нет» и «после исправления
     * значок не снимается» (до переоткрытия). Пересылаем события сами, как {@code DecoratingLabelProvider}.
     */
    private static final class DecorationRelay
    {
        private static final String KEY_INSTALLED = "tormozit.formEditor.decorationRelay"; //$NON-NLS-1$

        private static final int DELAY_MS = 100;

        /** Штатное обновление известной строки, без StructuredViewer.findItems. */
        private static Method itemUpdater()
        {
            try
            {
                Method method = AbstractTreeViewer.class.getDeclaredMethod("doUpdateItem", //$NON-NLS-1$
                    Widget.class, Object.class, boolean.class);
                method.setAccessible(true);
                return method;
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                Global.logError("FormEditorHook.DecorationRelay", "itemUpdater", e); //$NON-NLS-1$
                return null;
            }
        }

        private static final Method UPDATER = itemUpdater();

        static void updateItem(TreeViewer viewer, TreeItem item)
        {
            if (UPDATER == null || item.isDisposed() || !viewer.getTree().isVisible()
                || item.getData() == null)
                return;
            try
            {
                UPDATER.invoke(viewer, item, item.getData(), true);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                Global.logError("FormEditorHook.DecorationRelay", "updateItem", e); //$NON-NLS-1$
            }
        }

        static void install(TreeViewer viewer)
        {
            install(viewer, false);
        }

        static void install(TreeViewer viewer, boolean viewport)
        {
            Tree tree = viewer.getTree();
            if (tree == null || tree.isDisposed() || tree.getData(KEY_INSTALLED) != null)
                return;
            Method updater = UPDATER;
            if (updater == null)
                return;
            tree.setData(KEY_INSTALLED, Boolean.TRUE);
            IDecoratorManager decorators = PlatformUI.getWorkbench().getDecoratorManager();
            Set<Object> pending = new LinkedHashSet<>();
            boolean[] pendingAll = new boolean[1];
            boolean[] scheduled = new boolean[1];
            Map<TreeItem, Object[]> refreshed = new WeakHashMap<>();
            if (viewport)
                watchHiddenAncestors(tree, refreshed::clear);
            Object[] revision = { new Object() };
            Display display = tree.getDisplay();
            Runnable flushTask = () ->
            {
                scheduled[0] = false;
                flush(viewer, tree, pending, pendingAll, updater, viewport, refreshed, revision[0]);
            };
            Runnable schedule = () ->
            {
                if (!tree.isDisposed() && tree.isVisible() && !scheduled[0]
                    && (pendingAll[0] || !pending.isEmpty()))
                {
                    scheduled[0] = true;
                    display.timerExec(DELAY_MS, flushTask);
                }
            };
            // Показ вкладки/страницы приводит к Paint. Здесь только планируем обновление:
            // скрытое дерево хранит один флаг, без обходов и периодических таймеров.
            tree.addListener(SWT.Paint, event ->
            {
                if (viewport && tree.isVisible())
                    for (TreeItem row : ItemsTree.updateRows(tree))
                        if (!isCurrent(refreshed.get(row), revision[0], row.getData()))
                        {
                            pendingAll[0] = true;
                            break;
                        }
                schedule.run();
            });
            ILabelProviderListener listener = event ->
            {
                if (tree.isDisposed())
                    return;
                Object[] changed = event.getElements();
                display.asyncExec(() ->
                {
                    if (tree.isDisposed())
                        return;
                    boolean visible = tree.isVisible();
                    if (viewport)
                        revision[0] = new Object();
                    if (viewport || !visible || changed == null)
                    {
                        pendingAll[0] = true;
                        pending.clear();
                    }
                    else if (!pendingAll[0])
                        pending.addAll(Arrays.asList(changed));
                    schedule.run();
                });
            };
            decorators.addListener(listener);
            tree.addDisposeListener(e -> decorators.removeListener(listener));
        }

        private static boolean isCurrent(Object[] stamp, Object revision, Object element)
        {
            return stamp != null && stamp[0] == revision && stamp[1] == element;
        }

        private static void flush(TreeViewer viewer, Tree tree, Set<Object> pending, boolean[] pendingAll,
            Method updater, boolean viewport, Map<TreeItem, Object[]> refreshed, Object revision)
        {
            if (tree.isDisposed())
                return;
            // Вкладку могли скрыть между постановкой таймера и его срабатыванием.
            if (!tree.isVisible())
            {
                pendingAll[0] = true;
                pending.clear();
                return;
            }
            boolean all = pendingAll[0];
            Set<Object> changed = new LinkedHashSet<>(pending);
            pendingAll[0] = false;
            pending.clear();
            if (tree.isDisposed() || (!all && changed.isEmpty()))
                return;
            try
            {
                if (viewport)
                {
                    for (TreeItem row : ItemsTree.updateRows(tree))
                    {
                        if (row.isDisposed() || row.getData() == null)
                            continue;
                        if (!isCurrent(refreshed.get(row), revision, row.getData()))
                        {
                            updater.invoke(viewer, row, row.getData(), true);
                            refreshed.put(row, new Object[] { revision, row.getData() });
                        }
                    }
                }
                else
                    updateExpandedItems(viewer, tree.getItems(), changed, all, updater);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                Global.logError("FormEditorHook.DecorationRelay", "flush", e); //$NON-NLS-1$
            }
        }

        /**
         * Один проход по раскрытым веткам. viewer.update(elements, null) ищет каждую строку
         * заново во всём дереве, включая сохранённые потомки свёрнутых веток; глобальное
         * событие декораторов может содержать тысячи элементов других редакторов.
         * doUpdateItem — тот же штатный путь обновления подписи и значка, но строка уже известна.
         */
        private static void updateExpandedItems(TreeViewer viewer, TreeItem[] items, Set<Object> changed,
            boolean all, Method updater) throws ReflectiveOperationException
        {
            for (TreeItem item : items)
            {
                if (item.isDisposed())
                    continue;
                Object data = item.getData();
                if (data != null && (all || changed.contains(data)))
                {
                    updater.invoke(viewer, item, data, true);
                }
                if (!item.isDisposed() && item.getExpanded())
                    updateExpandedItems(viewer, item.getItems(), changed, all, updater);
            }
        }
    }

    private static final class AttributesTypePresentation
    {
        private static final String KEY_HOOKED = "tormozit.formAttributesTypeIcons.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Tree tree = getAttributesTree(page);
                Object viewerObj = page != null ? Global.getField(page, "attributesViewer") : null; //$NON-NLS-1$
                if (tree == null || tree.isDisposed() || !(viewerObj instanceof TreeViewer viewer))
                {
                    retry(editor, attempt);
                    return;
                }
                DecorationRelay.install(viewer);
                if (Boolean.TRUE.equals(tree.getData(KEY_HOOKED)))
                    return;
                for (int i = 0; i < tree.getColumnCount(); i++)
                {
                    if (!(viewer.getLabelProvider(i) instanceof TypeColumnLabelProvider base))
                        continue;
                    new TreeViewerColumn(viewer, tree.getColumn(i))
                        .setLabelProvider(new ValueTypeColumnLabelProvider(tree,
                            element -> element instanceof PropertyInfo info ? info.getValueType() : null,
                            element -> element instanceof PropertyInfo info
                                ? info.getSource() instanceof EObject source ? source : info.getForm() : null,
                            base));
                    tree.setData(KEY_HOOKED, Boolean.TRUE);
                    viewer.refresh();
                    return;
                }
                retry(editor, attempt);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.AttributesTypePresentation", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void retry(FormEditor editor, int attempt)
        {
            if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }

    }

    /** Та же подача типа в колонке «Тип» таблицы параметров формы. */
    private static final class ParametersTypePresentation
    {
        private static final String KEY_HOOKED = "tormozit.formParametersTypeIcons.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Object viewerObj = page != null ? Global.getField(page, "parametersViewer") : null; //$NON-NLS-1$
                if (!(viewerObj instanceof TableViewer viewer) || viewer.getTable().isDisposed()
                    || viewer.getTable().getColumnCount() < 2
                    || !(viewer.getLabelProvider() instanceof ITableLabelProvider labels))
                {
                    retry(editor, attempt);
                    return;
                }
                org.eclipse.swt.widgets.Table table = viewer.getTable();
                if (Boolean.TRUE.equals(table.getData(KEY_HOOKED)))
                    return;
                ColumnLabelProvider base = new ColumnLabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        return labels.getColumnText(element, 1);
                    }

                    @Override
                    public Font getFont(Object element)
                    {
                        return labels instanceof IFontProvider fonts ? fonts.getFont(element) : null;
                    }
                };
                new TableViewerColumn(viewer, table.getColumn(1))
                    .setLabelProvider(new ValueTypeColumnLabelProvider(table,
                        element -> element instanceof FormParameter parameter ? parameter.getValueType() : null,
                        element -> element instanceof FormParameter parameter ? parameter : null,
                        base));
                table.setData(KEY_HOOKED, Boolean.TRUE);
                viewer.refresh();
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.ParametersTypePresentation", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void retry(FormEditor editor, int attempt)
        {
            if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }
    }

    // -----------------------------------------------------------------------
    // Подсказки заголовков таблицы реквизитов формы (AttributeHeaderTooltips)
    // -----------------------------------------------------------------------

    /**
     * Подсказки для заголовков штатной таблицы «Реквизиты» редактора формы
     * ({@code attributesViewer}) — только там, где заголовок сам по себе не объясняет
     * поведение колонки: «Использование» (текста в заголовке нет вовсе, только значок),
     * «Использовать всегда» и «Сохранение». У «Реквизит» и «Тип» подсказки нет вовсе.
     *
     * <p>Название колонки первой строкой подсказки добавляется, только если заголовок реально
     * обрезан текущей шириной колонки (измеряется шрифтом дерева) — если он и так виден
     * полностью, дублировать его текстом подсказки незачем. Колонка «Использование» — исключение:
     * текста в заголовке нет вовсе, поэтому название показывается всегда.
     *
     * <p>Колонка «Сохранение» штатно то добавляется, то удаляется ({@code createSaveColumn} /
     * {@code removeSaveColumn} — в зависимости от настроек сохранения данных формы), а ширину
     * любой колонки может потянуть пользователь, поэтому подсказки не кешируются, а пересчитываются
     * на {@link SWT#Paint}, как {@link ItemsTree} досогласует значения своих колонок.
     */
    private static final class AttributeHeaderTooltips
    {
        private static final String KEY_HOOKED = "tormozit.formAttributeHeaderTooltips.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        private static final String TITLE_USAGE = "Использование"; //$NON-NLS-1$

        private static final String TITLE_USE_ALWAYS = "Использовать всегда"; //$NON-NLS-1$

        private static final String TITLE_SAVE = "Сохранение"; //$NON-NLS-1$

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Tree tree = getAttributesTree(page);
                if (tree == null || tree.isDisposed())
                {
                    if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                        Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
                    return;
                }
                if (Boolean.TRUE.equals(tree.getData(KEY_HOOKED)))
                    return;
                tree.setData(KEY_HOOKED, Boolean.TRUE);
                applyTooltips(tree);
                tree.addListener(SWT.Paint, event -> applyTooltips(tree));
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.AttributeHeaderTooltips", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /**
         * Колонки не только меняются составом («Сохранение» появляется/исчезает), но и шириной —
         * пользователь тащит границу, и заголовок то обрезается, то умещается целиком. Поэтому
         * подсказка не кешируется «навсегда» флагом на колонке, а пересчитывается на каждой Paint;
         * {@code setToolTipText} вызывается, только когда текст действительно изменился.
         */
        private static void applyTooltips(Tree tree)
        {
            for (TreeColumn column : tree.getColumns())
            {
                if (column.isDisposed())
                    continue;
                String tooltip = tooltipFor(column);
                String wrapped = tooltip != null ? TooltipText.wrap(tree, tooltip) : null;
                if (!Objects.equals(wrapped, column.getToolTipText()))
                    column.setToolTipText(wrapped);
            }
        }

        /**
         * {@code null} — колонка не нуждается в подсказке: заголовок и так виден полностью
         * (значок «Использование» без текста в заголовке — всегда нуждается).
         */
        private static String tooltipFor(TreeColumn column)
        {
            String text = column.getText();
            if (Boolean.TRUE.equals(column.getData(AttributesExtraColumns.KEY_FUNCTIONAL_OPTIONS_COLUMN)))
                return AttributesExtraColumns.TITLE_FUNCTIONAL_OPTIONS + ".\n" //$NON-NLS-1$
                    + "Число функциональных опций, в состав которых включён реквизит." //$NON-NLS-1$
                    + " Двойной клик активирует список опций в панели «Свойства»." //$NON-NLS-1$
                    + Global.pluginSignForTooltip();
            if (text.isEmpty())
                return TITLE_USAGE + ".\n" //$NON-NLS-1$
                    + "Значок показывается, если реквизит используется хотя бы" //$NON-NLS-1$
                    + " одним элементом формы (указан у него как данные)." //$NON-NLS-1$
                    + " Двойной клик выполняет команду «Перейти»." //$NON-NLS-1$
                    + Global.pluginSignForTooltip();
            if (TITLE_USE_ALWAYS.equals(text))
                return withTitleIfTruncated(column,
                    "Данные реквизита будут получены с сервера и сохранены в форме" //$NON-NLS-1$
                        + " независимо от того, есть ли на форме элемент, который их отображает." //$NON-NLS-1$
                        + " Без этого флажка реквизит, не связанный ни с одним элементом формы," //$NON-NLS-1$
                        + " не получает данные."); //$NON-NLS-1$
            if (TITLE_SAVE.equals(text))
                return withTitleIfTruncated(column,
                    "Значение реквизита сохраняется в настройках формы —" //$NON-NLS-1$
                        + " персонально для пользователя, между сеансами, как и положение окна" //$NON-NLS-1$
                        + " или ширина колонок. Колонка видна, только если для формы включено" //$NON-NLS-1$
                        + " сохранение данных в настройках."); //$NON-NLS-1$
            if (AttributesExtraColumns.TITLE_TITLE.equals(text))
                return withTitleIfTruncated(column,
                    "Заголовок реквизита — тот, который увидит пользователь." //$NON-NLS-1$
                        + " Собственный заголовок реквизита формы показан обычным цветом," //$NON-NLS-1$
                        + " представление поля метаданных (синоним) — серым." //$NON-NLS-1$
                        + " Если заголовок не задан и представление совпадает с именем," //$NON-NLS-1$
                        + " ячейка пустая. Двойной клик активирует свойство «Заголовок»" //$NON-NLS-1$
                        + " в панели «Свойства»."); //$NON-NLS-1$
            if (AttributesExtraColumns.TITLE_FUNCTIONAL_OPTIONS.equals(text))
                return withTitleIfTruncated(column,
                    "Число функциональных опций, в состав которых включён реквизит." //$NON-NLS-1$
                        + " Двойной клик активирует список опций в панели «Свойства»."); //$NON-NLS-1$
            if (AttributesExtraColumns.TITLE_SAVED_DATA.equals(text))
                return withTitleIfTruncated(column,
                    "Свойство «РеквизитФормы.СохраняемыеДанные» (не путать с колонкой" //$NON-NLS-1$
                        + " «Сохранение»). Истина — реквизит считается модифицированным и" //$NON-NLS-1$
                        + " блокируется при записи формы. Пусто у стандартных реквизитов," //$NON-NLS-1$
                        + " колонок таблиц и реквизитов типа «ДинамическийСписок»."); //$NON-NLS-1$
            return null;
        }

        /** Заголовок первой строкой — только если он реально обрезан текущей шириной колонки. */
        private static String withTitleIfTruncated(TreeColumn column, String description)
        {
            String body = description + Global.pluginSignForTooltip();
            return isHeaderTruncated(column) ? column.getText() + ".\n" + body : body; //$NON-NLS-1$
        }

        /** Запас на внутренние отступы заголовка колонки (Windows-тема), px. */
        private static final int HEADER_PADDING_PX = 16;

        private static boolean isHeaderTruncated(TreeColumn column)
        {
            Tree tree = column.getParent();
            if (tree == null || tree.isDisposed())
                return false;
            GC gc = new GC(tree);
            try
            {
                gc.setFont(tree.getFont());
                int textWidth = gc.textExtent(column.getText()).x;
                return textWidth + HEADER_PADDING_PX > column.getWidth();
            }
            finally
            {
                gc.dispose();
            }
        }
    }

    // -----------------------------------------------------------------------
    // Ctrl+C в таблице реквизитов формы: в буфер — видимое имя (AttributesCopyText)
    // -----------------------------------------------------------------------

    /**
     * Текстовая часть Ctrl+C в таблице «Реквизиты».
     *
     * <p>Штатный делегат копирования ({@code CopyAttributeDelegate#getDomainObjectsNames},
     * декомпилировано, {@code com._1c.g5.v8.dt.form.internal.ui.copypaste}) кладёт в
     * {@link TextTransfer} значение {@code PropertyInfo.getName()}. Колонка «Реквизит» при
     * русском варианте скрипта показывает другое имя: {@code FormAttributesLabelProvider#getText}
     * берёт {@code getNameRu()}. У стандартного реквизита отчёта в буфер попадало
     * {@code SettingsComposer} вместо видимого «КомпоновщикНастроек» — текст буфера расходился
     * с тем, что видно на экране.
     *
     * <p>Подменяем не обработчик, а только текстовый формат: после успешного выполнения команды
     * {@code org.eclipse.ui.edit.copy} перезаписываем буфер прежним объектным содержимым
     * ({@link FormElementTransfer}) и видимыми именами выделенных строк — вставка реквизита в
     * другую форму продолжает работать. Приём тот же, что в
     * {@code NavigatorCopyTextAugmentHook}. Штатный обработчик копирования таблицы реквизитов
     * тоже не заменяется: его результат уже лежит в буфере к моменту {@code postExecuteSuccess}.
     */
    private static final class AttributesCopyText
    {
        private static final String COPY_COMMAND_ID = "org.eclipse.ui.edit.copy"; //$NON-NLS-1$

        private static boolean installed;

        static void install()
        {
            if (installed || PlatformUI.getWorkbench() == null)
                return;
            ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commandService == null)
                return;
            commandService.addExecutionListener(new IExecutionListener()
            {
                @Override
                public void preExecute(String commandId, ExecutionEvent event)
                {
                }

                @Override
                public void postExecuteSuccess(String commandId, Object returnValue)
                {
                    apply(commandId);
                }

                @Override
                public void notHandled(String commandId, NotHandledException exception)
                {
                }

                @Override
                public void postExecuteFailure(String commandId, ExecutionException exception)
                {
                }
            });
            installed = true;
        }

        private static void apply(String commandId)
        {
            if (!COPY_COMMAND_ID.equals(commandId))
                return;
            Display display = Display.getCurrent();
            if (display == null)
                return;
            FormEditorPage page = FormEditor.getActiveFormEditorPage();
            Tree tree = page != null ? getAttributesTree(page) : null;
            Control focus = display.getFocusControl();
            String visible = tree != null && !tree.isDisposed() ? selectedText(tree) : null;

            Clipboard clipboard = new Clipboard(display);
            try
            {
                Object plainText = clipboard.getContents(TextTransfer.getInstance());
                Object formElements = clipboard.getContents(FormElementTransfer.getInstance());
                if (tree == null || tree.isDisposed() || focus != tree
                    || visible == null || visible.isEmpty() || visible.equals(plainText))
                    return;
                if (formElements != null)
                {
                    clipboard.setContents(new Object[] {formElements, visible},
                        new Transfer[] {FormElementTransfer.getInstance(), TextTransfer.getInstance()});
                }
                else
                {
                    clipboard.setContents(new Object[] {visible},
                        new Transfer[] {TextTransfer.getInstance()});
                }
            }
            finally
            {
                clipboard.dispose();
            }
        }

        /** Видимые имена выделенных строк — то, что показано в колонке «Реквизит». */
        private static String selectedText(Tree tree)
        {
            TreeItem[] selection = tree.getSelection();
            if (selection == null || selection.length == 0)
                return null;
            StringBuilder text = new StringBuilder();
            for (TreeItem item : selection)
            {
                if (item == null || item.isDisposed())
                    continue;
                String name = item.getText(0);
                if (name == null || name.isEmpty())
                    continue;
                if (text.length() > 0)
                    text.append('\n');
                text.append(name);
            }
            return text.toString();
        }
    }

    // -----------------------------------------------------------------------
    // Добавленные узкие колонки таблицы реквизитов формы (AttributesExtraColumns)
    // -----------------------------------------------------------------------

    /**
     * Добавляет в штатную таблицу «Реквизиты» редактора формы столбцы, которых там нет:
     *
     * <ol>
     *   <li><b>«Заголовок»</b> — собственный «Заголовок» реквизита формы (обычным цветом) или
     *       представление поля метаданных (серым). Двойной клик активирует свойство «Заголовок»
     *       в панели «Свойства». <b>Выключена</b>, см. {@link #TITLE_COLUMN_ENABLED}.
     *
     *   <li><b>«Функциональные опции»</b> — число функциональных опций, в состав которых включён
     *       реквизит ({@code AbstractFormAttribute.functionalOptions}). Двойной клик активирует
     *       это свойство в панели «Свойства» — как {@link ItemsTree} делает для «Обработчиков».
     *
     *   <li><b>«Сохраняемые данные»</b> — отдельный признак реквизита ({@code FormAttribute.savedData}),
     *       не путать со штатной колонкой «Сохранение» (та пишет в другое поле модели,
     *       {@code settingsSavedData}/{@code notDefaultUseAlwaysAttributes} через
     *       {@code ISaveDataAttributeService}). «Сохраняемые данные» в самой EDT показывается
     *       только в палитре «Свойства» — эта колонка делает его видимым сразу в списке.
     * </ol>
     *
     * <p>Колонки добавляются один раз, после всех штатных — их заголовки обслуживает тот же код,
     * что и штатные ({@link AttributeHeaderTooltips#tooltipFor}). Штатная колонка «Сохранение»
     * вставляется/удаляется по фиксированному индексу и сдвигает всё, что правее, включая наши —
     * это делает сам SWT, отдельно поддерживать не нужно.
     */
    private static final class AttributesExtraColumns
    {
        private static final String KEY_HOOKED = "tormozit.formAttributesExtraColumns.hooked"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        /**
         * Колонка «Заголовок» выключена: пользы от неё в этом списке оказалось мало — у
         * пользовательских реквизитов заголовок обычно не задан, а у полей метаданных
         * представление почти всегда совпадает с именем, и колонка стоит пустая.
         * Код оставлен рабочим: включается сменой флага на {@code true}.
         */
        private static final boolean TITLE_COLUMN_ENABLED = false;

        static final String TITLE_TITLE = "Заголовок"; //$NON-NLS-1$

        static final String TITLE_FUNCTIONAL_OPTIONS = "Функциональные опции"; //$NON-NLS-1$

        static final String TITLE_SAVED_DATA = "Сохраняемые данные"; //$NON-NLS-1$

        /**
         * Метка колонки «Функциональные опции» в шапке которой вместо текста — значок
         * ({@link MdUiSharedImages#OBJS_FUNCTIONAL_OPTION}, тот же, что у вкладки «Функц. опции»
         * редактора объекта). Ставится на {@link TreeColumn#setData}, чтобы
         * {@link AttributeHeaderTooltips#tooltipFor} отличал эту колонку от штатной «Использование» —
         * у обеих текст заголовка пустой.
         */
        static final String KEY_FUNCTIONAL_OPTIONS_COLUMN = "tormozit.formAttributesExtraColumns.functionalOptionsIcon"; //$NON-NLS-1$

        private static final int WIDTH_TITLE = 140;

        private static final int WIDTH_FUNCTIONAL_OPTIONS = 40;

        private static final int WIDTH_SAVED_DATA = 28;

        private static final String FUNCTIONAL_OPTIONS_FEATURE = "functionalOptions"; //$NON-NLS-1$

        private static final String KEY_FO_INDEX = "tormozit.formAttributesExtraColumns.foIndex"; //$NON-NLS-1$

        private static final String KEY_FO_JOB = "tormozit.formAttributesExtraColumns.foJob"; //$NON-NLS-1$

        private static final String TITLE_FEATURE = "title"; //$NON-NLS-1$

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Tree tree = getAttributesTree(page);
                Object viewerObj = page != null ? Global.getField(page, "attributesViewer") : null; //$NON-NLS-1$
                if (tree == null || tree.isDisposed() || !(viewerObj instanceof TreeViewer viewer))
                {
                    if (attempt < MAX_ATTEMPTS && editor.getSite() != null)
                        Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
                    return;
                }
                if (Boolean.TRUE.equals(tree.getData(KEY_HOOKED)))
                    return;
                tree.setData(KEY_HOOKED, Boolean.TRUE);
                addColumns(page, viewer, tree);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.AttributesExtraColumns", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void addColumns(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            TreeColumn titleSwtColumn = null;
            if (TITLE_COLUMN_ENABLED)
            {
                TreeViewerColumn titleColumn = new TreeViewerColumn(viewer, SWT.LEFT);
                titleColumn.getColumn().setText(TITLE_TITLE);
                titleColumn.getColumn().setWidth(WIDTH_TITLE);
                titleColumn.getColumn().setMoveable(false);
                titleColumn.setLabelProvider(new TitleLabelProvider(page));
                titleSwtColumn = titleColumn.getColumn();
            }

            TreeViewerColumn functionalOptionsColumn = new TreeViewerColumn(viewer, SWT.RIGHT);
            Image functionalOptionsIcon = functionalOptionsHeaderIcon();
            functionalOptionsColumn.setLabelProvider(new FunctionalOptionsLabelProvider(tree));
            tree.addListener(SWT.FocusIn, event -> refreshIndex(page, viewer, tree));
            refreshIndex(page, viewer, tree);
            if (functionalOptionsIcon != null)
            {
                functionalOptionsColumn.getColumn().setImage(functionalOptionsIcon);
                functionalOptionsColumn.getColumn().setData(KEY_FUNCTIONAL_OPTIONS_COLUMN, Boolean.TRUE);
                functionalOptionsColumn.getColumn()
                    .setWidth(ColumnWidthFit.headerIconColumnWidth(functionalOptionsIcon));
            }
            else
            {
                functionalOptionsColumn.getColumn().setText(TITLE_FUNCTIONAL_OPTIONS);
                functionalOptionsColumn.getColumn().setWidth(WIDTH_FUNCTIONAL_OPTIONS);
            }
            functionalOptionsColumn.getColumn().setMoveable(false);

            TreeViewerColumn savedDataColumn = new TreeViewerColumn(viewer, SWT.CENTER);
            savedDataColumn.getColumn().setText(TITLE_SAVED_DATA);
            savedDataColumn.getColumn().setWidth(WIDTH_SAVED_DATA);
            savedDataColumn.getColumn().setMoveable(false);
            savedDataColumn.setLabelProvider(new SavedDataLabelProvider());
            TreeColumn savedDataSwtColumn = savedDataColumn.getColumn();
            tree.addListener(SWT.PaintItem, event -> paintSavedData(event, savedDataSwtColumn));

            ThemeAwareColors.applyGridLines(tree);

            TreeColumn funcOptionsSwtColumn = functionalOptionsColumn.getColumn();
            tree.addListener(SWT.MouseDoubleClick,
                event -> onDoubleClick(page, tree, event, funcOptionsSwtColumn, titleSwtColumn));

            Object editingContextObj = Global.invoke(page, "getEditingContext"); //$NON-NLS-1$
            if (editingContextObj instanceof IBmEditingContext editingContext)
                tree.addListener(SWT.MouseDown,
                    event -> onSavedDataClick(viewer, tree, event, savedDataSwtColumn, editingContext));
        }

        /**
         * Тот же значок, что у вкладки «Функц. опции» редактора объекта. {@code null}, если картинка
         * не нашлась (другая версия EDT) — тогда колонка остаётся с текстовым заголовком.
         */
        private static Image functionalOptionsHeaderIcon()
        {
            try
            {
                Image image = MdUiSharedImages.getImage(MdUiSharedImages.OBJS_FUNCTIONAL_OPTION);
                return image != null && !image.isDisposed() ? image : null;
            }
            catch (Exception e)
            {
                return null;
            }
        }

        /**
         * Настоящий значок флажка ({@link CommonUI#getCheckedStateImage}) — тот же, что у штатных
         * колонок «Использовать всегда»/«Сохранение», а не текстовый символ. Своя отрисовка нужна,
         * чтобы значок был центрирован в ячейке так же, как у них (штатные тоже рисуют его сами —
         * см. {@code CheckboxCellLabelProvider.paint}), а не прижат к левому краю, как обычная
         * картинка колонки.
         *
         * <p>Индекс колонки не кешируется: штатная «Сохранение» вставляется/удаляется по
         * фиксированному индексу и сдвигает всё правее, включая эту колонку — поэтому индекс
         * берётся заново каждый раз ({@code event.index} уже актуален на момент отрисовки).
         */
        private static void paintSavedData(Event event, TreeColumn savedDataColumn)
        {
            if (savedDataColumn.isDisposed() || !(event.widget instanceof Tree tree)
                || event.index != tree.indexOf(savedDataColumn) || !(event.item instanceof TreeItem item))
                return;
            FormAttribute attribute = attributeOf(item.getData());
            if (attribute == null)
                return;
            Image image = CommonUI.getCheckedStateImage(Boolean.valueOf(attribute.isSavedData()));
            if (image == null)
                return;
            Rectangle imageBounds = checkboxImageBounds(item, event.index, image);
            event.gc.drawImage(image, imageBounds.x, imageBounds.y);
        }

        /** Прямоугольник значка внутри ячейки — центрирован, как у штатных колонок-флажков. */
        private static Rectangle checkboxImageBounds(TreeItem item, int columnIndex, Image image)
        {
            Rectangle cellBounds = item.getBounds(columnIndex);
            Rectangle imageBounds = image.getBounds();
            int x = cellBounds.x + (cellBounds.width - imageBounds.width) / 2;
            int y = cellBounds.y + (cellBounds.height - imageBounds.height) / 2;
            return new Rectangle(x, y, imageBounds.width, imageBounds.height);
        }

        /**
         * Переключает «Сохраняемые данные» только по клику на самом значке, а не по любому клику
         * в ячейке колонки — иначе случайный клик рядом со значком менял бы флажок.
         */
        private static void onSavedDataClick(TreeViewer viewer, Tree tree, Event event,
            TreeColumn savedDataColumn, IBmEditingContext editingContext)
        {
            if (event.button != 1 || tree.isDisposed() || savedDataColumn.isDisposed())
                return;
            int columnIndex = tree.indexOf(savedDataColumn);
            TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
            if (row == null || row.isDisposed() || FormTreeInteraction.columnAtX(tree, event.x) != columnIndex)
                return;
            FormAttribute attribute = attributeOf(row.getData());
            if (attribute == null)
                return;
            Image image = CommonUI.getCheckedStateImage(Boolean.valueOf(attribute.isSavedData()));
            if (image == null || !checkboxImageBounds(row, columnIndex, image).contains(event.x, event.y))
                return;
            boolean checked = !attribute.isSavedData();
            editingContext.execute(new AbstractBmTask<Void>("Comfort: сохраняемые данные реквизита") //$NON-NLS-1$
            {
                @Override
                public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    EObject tx = transaction.toTransactionObject(attribute);
                    if (tx instanceof FormAttribute txAttribute)
                        txAttribute.setSavedData(checked);
                    return null;
                }
            });
            viewer.update(row.getData(), null);
        }

        private static void onDoubleClick(FormEditorPage page, Tree tree, Event event,
            TreeColumn funcOptionsColumn, TreeColumn titleColumn)
        {
            if (event.button != 1 || tree.isDisposed() || funcOptionsColumn.isDisposed())
                return;
            TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
            if (row == null || row.isDisposed())
                return;
            int index = FormTreeInteraction.columnAtX(tree, event.x);
            if (index < 0 || index >= tree.getColumnCount())
                return;
            TreeColumn column = tree.getColumn(index);
            if (column == funcOptionsColumn)
            {
                // Свойство «Функциональные опции» есть только у реквизитов формы; у полей
                // метаданных двойной клик — та же команда, что «Открыть объект» в меню.
                if (row.getData() instanceof PropertyInfo info
                    && !(info.getSource() instanceof AbstractFormAttribute))
                    openMetadataObject(resolveMetadataOpenTarget(info));
                else
                    focusProperty(page, row.getData(), FUNCTIONAL_OPTIONS_FEATURE, TITLE_FUNCTIONAL_OPTIONS);
            }
            else if (titleColumn != null && !titleColumn.isDisposed() && column == titleColumn)
                focusProperty(page, row.getData(), TITLE_FEATURE, TITLE_TITLE);
        }

        /**
         * Активирует поле свойства реквизита в панели «Свойства». У полей метаданных
         * (стандартные реквизиты, поля объекта) своих свойств формы нет — там ничего не делаем.
         */
        private static void focusProperty(FormEditorPage page, Object data, String featureName,
            String fallbackLabel)
        {
            if (page == null || page.getSite() == null)
                return;
            if (!(data instanceof PropertyInfo info)
                || !(info.getSource() instanceof AbstractFormAttribute source))
                return;
            List<String> labels = featureLabels(source, featureName, fallbackLabel);
            if (labels.isEmpty())
                return;
            ShowPropertiesHandler.run(page.getSite());
            scheduleFocus(page.getSite().getPage(), labels, 0);
        }

        /** Подпись поля палитры — из локализации EDT, запасная — своя. */
        private static List<String> featureLabels(AbstractFormAttribute source, String featureName,
            String fallbackLabel)
        {
            List<String> labels = new ArrayList<>(2);
            EStructuralFeature feature = source.eClass().getEStructuralFeature(featureName);
            String localized = feature != null ? ItemsTree.FEATURE_NAMES.getString(feature) : null;
            if (localized != null && !localized.isBlank())
                labels.add(localized);
            if (!labels.contains(fallbackLabel))
                labels.add(fallbackLabel);
            return labels;
        }

        private static void scheduleFocus(IWorkbenchPage workbenchPage, List<String> labels, int attempt)
        {
            if (workbenchPage == null || attempt >= MAX_ATTEMPTS)
                return;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(RETRY_DELAY_MS, () -> {
                if (ItemsTree.tryFocusPropertyField(workbenchPage, labels))
                    AefFieldFocus.holdActivation(
                        () -> ItemsTree.tryFocusPropertyField(workbenchPage, labels));
                else
                    scheduleFocus(workbenchPage, labels, attempt + 1);
            });
        }

        /**
         * Заголовок реквизита — тот, который увидит пользователь: собственный «Заголовок»
         * реквизита формы, а у полей метаданных — их представление (синоним объекта или поля).
         * Считает представление сама EDT ({@code PropertyInfo.getPresentation}) — теми же
         * правилами, по которым она подписывает реквизит в остальных своих списках.
         *
         * <p>Собственный заголовок показан обычным цветом, взятое представление — серым (та же
         * договорённость, что у колонок дерева элементов). Если представление совпало с именем
         * реквизита, ячейка пустая: имя и так видно в соседней колонке.
         */
        private static final class TitleLabelProvider
            extends ColumnLabelProvider
        {
            private final FormEditorPage page;

            TitleLabelProvider(FormEditorPage page)
            {
                this.page = page;
            }

            @Override
            public String getText(Object element)
            {
                if (!(element instanceof PropertyInfo info))
                    return ""; //$NON-NLS-1$
                String language = EffectiveTitle.language(page);
                if (language == null)
                    return ""; //$NON-NLS-1$
                String presentation;
                try
                {
                    presentation = info.getPresentation(language, EffectiveTitle.scriptVariant(page));
                }
                catch (RuntimeException e)
                {
                    return ""; //$NON-NLS-1$
                }
                if (presentation == null)
                    return ""; //$NON-NLS-1$
                presentation = presentation.trim();
                return presentation.equals(info.getName()) || presentation.equals(info.getNameRu())
                    ? "" : presentation; //$NON-NLS-1$
            }

            @Override
            public Color getForeground(Object element)
            {
                Display display = Display.getCurrent();
                if (display == null || isOwnTitle(element))
                    return null;
                return display.getSystemColor(SWT.COLOR_DARK_GRAY);
            }

            private boolean isOwnTitle(Object element)
            {
                return element instanceof PropertyInfo info
                    && info.getSource() instanceof AbstractFormAttribute attribute
                    && EffectiveTitle.localized(attribute.getTitle(), EffectiveTitle.language(page)) != null;
            }
        }

        /**
         * Число; ноль (или реквизит без функциональных опций) — колонка остаётся пустой. Для
         * собственных реквизитов формы — из модели сразу; для полей метаданных («Объект.*») — из
         * индекса, который считается в фоне ({@link #refreshIndex}), пока индекса нет — пусто.
         */
        private static final class FunctionalOptionsLabelProvider extends ColumnLabelProvider
        {
            private final Tree tree;

            FunctionalOptionsLabelProvider(Tree tree)
            {
                this.tree = tree;
            }

            @Override
            public String getText(Object element)
            {
                if (!(element instanceof PropertyInfo info))
                    return ""; //$NON-NLS-1$
                int count = 0;
                if (info.getSource() instanceof AbstractFormAttribute source)
                    count = source.getFunctionalOptions().size();
                else if (tree.getData(KEY_FO_INDEX) instanceof Map<?, ?> index)
                {
                    EObject metadata = resolveMetadataPropertyEObject(info);
                    Object value = metadata != null ? index.get(foKey(metadata)) : null;
                    if (value instanceof Integer number)
                        count = number.intValue();
                }
                return count > 0 ? String.valueOf(count) : ""; //$NON-NLS-1$
            }
        }

        private static String foKey(EObject object)
        {
            return EcoreUtil.getURI(object).toString();
        }

        /**
         * Индекс «объект метаданных → число функциональных опций, в состав которых он входит» по
         * всей конфигурации считается в фоне, как в {@code MdEditorTreeHook}; готовый — применяется
         * только к видимым строкам ({@code viewer.update}), без полного {@code refresh}, который
         * пересобирает дерево. Остальные строки получают число при создании — из готового индекса.
         */
        private static void refreshIndex(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            if (tree.isDisposed())
                return;
            if (tree.getData(KEY_FO_JOB) instanceof Job previous)
                previous.cancel();
            IV8Project project = formV8Project(page);
            Configuration configuration = null;
            if (project instanceof IConfigurationProject configurationProject)
                configuration = configurationProject.getConfiguration();
            else if (project != null && Global.invoke(project, "getConfiguration") instanceof Configuration found) //$NON-NLS-1$
                configuration = found;
            if (configuration == null)
                return;
            Configuration source = configuration;
            Job job = new Job("Комфорт: число функциональных опций реквизитов формы") //$NON-NLS-1$
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    Map<String, Integer> index = new HashMap<>();
                    for (FunctionalOption option : source.getFunctionalOptions())
                    {
                        if (monitor.isCanceled())
                            return Status.CANCEL_STATUS;
                        if (option == null)
                            continue;
                        for (MdObject item : option.getContent())
                            if (item != null)
                                index.merge(foKey(item), Integer.valueOf(1), Integer::sum);
                    }
                    Display display = Display.getDefault();
                    if (display == null || display.isDisposed())
                        return Status.CANCEL_STATUS;
                    display.asyncExec(() ->
                    {
                        if (monitor.isCanceled() || tree.isDisposed())
                            return;
                        tree.setData(KEY_FO_INDEX, index);
                        updateVisibleRows(viewer, tree);
                    });
                    return Status.OK_STATUS;
                }
            };
            job.setSystem(true);
            job.setPriority(Job.DECORATE);
            tree.setData(KEY_FO_JOB, job);
            job.schedule();
        }

        private static void updateVisibleRows(TreeViewer viewer, Tree tree)
        {
            List<Object> visible = new ArrayList<>();
            collectVisible(tree.getItems(), tree.getClientArea().height, visible);
            if (!visible.isEmpty())
                viewer.update(visible.toArray(), null);
        }

        private static boolean collectVisible(TreeItem[] items, int height, List<Object> out)
        {
            for (TreeItem item : items)
            {
                Rectangle bounds = item.getBounds();
                if (bounds.y >= height)
                    return false;
                if (bounds.y + bounds.height > 0 && item.getData() != null)
                    out.add(item.getData());
                if (item.getExpanded() && !collectVisible(item.getItems(), height, out))
                    return false;
            }
            return true;
        }

        /**
         * Собственный признак реквизита {@code FormAttribute.savedData} — тот же, что палитра
         * «Свойства» подписывает «Сохраняемые данные». Не путать со штатной колонкой
         * «Сохранение»: та управляет другим полем модели ({@code settingsSavedData}) через
         * {@code ISaveDataAttributeService}. Есть только у пользовательских реквизитов
         * ({@link FormAttribute}) — у стандартных и у колонок таблиц его нет.
         *
         * <p>Текст и штатную картинку колонки не отдаёт совсем — значок рисует {@link #paintSavedData}
         * своей отрисовкой (центрированной, как у штатных колонок-флажков); label provider здесь
         * только чтобы у колонки не было текста по умолчанию.
         */
        private static final class SavedDataLabelProvider extends ColumnLabelProvider
        {
            @Override
            public String getText(Object element)
            {
                return ""; //$NON-NLS-1$
            }
        }

        /**
         * {@code FormAttribute} реквизита, только если у него в принципе есть «Сохраняемые
         * данные» — как {@code FormAttributeDescriptor.FormAttributeRule} в самой EDT: свойство
         * скрыто в палитре для реквизитов типа «ДинамическийСписок» ({@code DynamicListExtInfo}).
         * Иначе флажок в этой колонке показывал бы значение для реквизита, у которого в панели
         * «Свойства» такого поля вообще нет.
         */
        private static FormAttribute attributeOf(Object element)
        {
            if (!(element instanceof PropertyInfo info) || !(info.getSource() instanceof FormAttribute attribute))
                return null;
            return attribute.getExtInfo() instanceof DynamicListExtInfo ? null : attribute;
        }
    }

    // -----------------------------------------------------------------------
    // Число элементов в заголовках вкладок формы (TabCounts)
    // -----------------------------------------------------------------------

    /**
     * Дописывает в заголовки вкладок правой части редактора формы число строк списка —
     * «Реквизиты 7», «Команды 3», «Параметры 1» — как {@link MdEditorTabsHook}
     * делает это в редакторе объекта метаданных.
     *
     * <p>Числа берутся из модели формы ({@code attributes}, {@code formCommands},
     * {@code parameters}), а не из виджетов: заголовок верен и до первого открытия вкладки,
     * когда её список ещё не создан. Для «Команд» это команды формы (первая вложенная
     * вкладка); стандартные и глобальные команды принадлежат не форме, а конфигурации,
     * и в число не входят.
     *
     * <p>Вкладки ищутся не по заголовкам (они локализуются), а от контролов виджетов
     * {@code attributesViewer} / {@code formCommandsViewer} / {@code parametersViewer}:
     * композит вкладки хранит свой {@link CTabItem} в {@code setData("tabItem")}
     * ({@code FormEditorPage.createTab}). У таблицы команд формы таких предков два —
     * вложенная вкладка «Команды формы» и внешняя «Команды», — поэтому нужный отбирается
     * по полосе вкладок реквизитов.
     *
     * <p>Пересчёт — на {@link SWT#Paint} полосы вкладок (переключение вкладки, перерисовка
     * редактора) и самих списков (добавление/удаление строки в видимом списке).
     * {@code setText} вызывается только при изменении текста, поэтому цикла перерисовки нет.
     */
    private static final class TabCounts
    {
        private static final String KEY_BASE_TITLE = "tormozit.formTabCount.base"; //$NON-NLS-1$

        private static final String KEY_HOOKED = "tormozit.formTabCount.hooked"; //$NON-NLS-1$

        /** Суффикс « N», дописанный нами ранее. */
        private static final Pattern COUNT_SUFFIX = Pattern.compile(" \\d+$"); //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        static void install()
        {
            trackFormEditors(editor -> attach(editor, 0));
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Control attributes = formViewerControl(page, "attributesViewer"); //$NON-NLS-1$
                Control commands = formViewerControl(page, "formCommandsViewer"); //$NON-NLS-1$
                Control parameters = formViewerControl(page, "parametersViewer"); //$NON-NLS-1$
                CTabItem attributesTab = formOwnerTab(attributes, null);
                CTabFolder folder = attributesTab != null ? attributesTab.getParent() : null;
                CTabItem commandsTab = formOwnerTab(commands, folder);
                CTabItem parametersTab = formOwnerTab(parameters, folder);

                if (folder == null || folder.isDisposed() || commandsTab == null || parametersTab == null)
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                if (folder.getData(KEY_HOOKED) != null)
                    return;
                folder.setData(KEY_HOOKED, Boolean.TRUE);

                Runnable refresh =
                        () -> refresh(page, attributesTab, commandsTab, parametersTab);
                folder.addListener(SWT.Paint, event -> refresh.run());
                for (Control list : new Control[] { attributes, commands, parameters })
                    list.addListener(SWT.Paint, event -> refresh.run());
                refresh.run();
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.TabCounts", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void scheduleRetry(FormEditor editor, int attempt)
        {
            if (attempt >= MAX_ATTEMPTS || editor.getSite() == null)
                return;
            Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }

        private static void refresh(FormEditorPage page, CTabItem attributesTab, CTabItem commandsTab,
                CTabItem parametersTab)
        {
            Form form;
            try
            {
                form = page != null ? page.getModel() : null;
            }
            catch (RuntimeException e)
            {
                return;
            }
            if (form == null || form.eIsProxy())
                return;
            try
            {
                applyCount(attributesTab, form.getAttributes().size());
                applyCount(commandsTab, form.getFormCommands().size());
                applyCount(parametersTab, form.getParameters().size());
            }
            catch (RuntimeException ignored)
            {
                // модель может быть недоступна во время перестроения редактора
            }
        }

        private static void applyCount(CTabItem item, int count)
        {
            if (item == null || item.isDisposed())
                return;
            String base = item.getData(KEY_BASE_TITLE) instanceof String stored ? stored
                    : stripCount(item.getText());
            if (base == null || base.isBlank())
                return;
            item.setData(KEY_BASE_TITLE, base);
            String text = base + " " + count; //$NON-NLS-1$
            if (!text.equals(item.getText()))
                item.setText(text);
        }

        private static String stripCount(String title)
        {
            if (title == null)
                return null;
            Matcher matcher = COUNT_SUFFIX.matcher(title);
            return matcher.find() ? title.substring(0, matcher.start()) : title;
        }

        private TabCounts()
        {
        }
    }

    // -----------------------------------------------------------------------
    // Команды «Сгруппировать» и «Разгруппировать» (GroupItemsCommand)
    // -----------------------------------------------------------------------

    /**
     * Пункты «Сгруппировать» и «Разгруппировать» в контекстном меню дерева элементов формы.
     *
     * <p><b>Сгруппировать</b> — в текущую позицию дерева вставляется новая группа, а выделенные
     * элементы переносятся в неё; ровно так, как если бы их туда перетащили.
     *
     * <p><b>Разгруппировать</b> — обратное: содержимое выделенной группы переносится на её место
     * в родителе, а сама опустевшая группа удаляется.
     *
     * <p>Штатно таких команд в EDT нет: группу создают через «Добавить» (с диалогом выбора
     * вида), а потом перетаскивают в неё элементы по одному.
     *
     * <p>Механика повторяет штатные пути EDT, свои правки модели не изобретаются:
     *
     * <ul>
     *   <li>группа создаётся {@link IFormItemManagementService#addGroup} — тем же вызовом,
     *       что и в {@code AddGroupTask} команды «Добавить» (идентификаторы, уникальное имя,
     *       заголовок и проверка допустимости вида — на сервисе);
     *   <li>элементы переносятся {@link IFormItemMovementService#move} — тем же вызовом,
     *       что и в {@code MoveFormItemTask} при перетаскивании в дереве;
     *   <li>вид группы выбирается по контейнеру теми же правилами, что и в
     *       {@code FormItemTypeInformationService.getDefaultGroupType};
     *   <li>опустевшая группа удаляется штатным {@code DeleteFormItemTask} — тем же, что и
     *       команда «Удалить» (вместе с элементом чистятся блобы его картинок).
     * </ul>
     *
     * <p>Создание и перенос идут одной BM-транзакцией — иначе отменять пришлось бы двумя
     * шагами, а промежуточное состояние (пустая группа) попадало бы в историю.
     */
    private static final class GroupItemsCommand
    {
        private static final String MENU_TEXT = "Сгруппировать"; //$NON-NLS-1$

        private static final String UNGROUP_MENU_TEXT = "Разгруппировать"; //$NON-NLS-1$

        /** Подпись штатного пункта, после которого встаёт наш (FormActionFactory_Delete_text). */
        private static final String DELETE_MENU_TEXT = "Удалить"; //$NON-NLS-1$

        private static final String HOOK_MARKER = "tormozit.formItemsMenu.groupCommand"; //$NON-NLS-1$

        /** Элементы, которые EDT не переносит перетаскиванием (NOT_MOVABLE дроп-делегата). */
        private static final Set<ItemType> NOT_MOVABLE = Set.of(ItemType.CONTEXT_MENU,
            ItemType.TOOLTIP, ItemType.SELECTED_ITEMS_ACTIONS_PANEL, ItemType.COMMAND_BAR,
            ItemType.SEARCH_STRING_ADDITION, ItemType.SEARCH_CONTROL_ADDITION,
            ItemType.VIEW_STATUS_ADDITION);

        private static final int REVEAL_ATTEMPTS = 30;

        private static final int REVEAL_DELAY_MS = 100;


        /** Виды элементов дерева, которые можно разгруппировать. */
        private static final Set<ItemType> GROUP_TYPES = Set.of(ItemType.GROUP_USUAL,
            ItemType.GROUP_USUAL_NOT_VISUAL, ItemType.GROUP_BUTTON, ItemType.GROUP_COLUMN,
            ItemType.GROUP_COMMAND_BAR, ItemType.GROUP_PAGE, ItemType.GROUP_PAGES,
            ItemType.GROUP_POPUP);

        /** Что и куда группируем — результат разбора выделения в дереве. */
        private record Target(FormEditorPage page, Form form, FormItemContainer container,
            int index, List<FormItem> items)
        {
        }

        /** Что разгруппировываем — результат разбора выделения в дереве. */
        private record Ungroup(FormEditorPage page, Form form, List<FormGroup> groups)
        {
        }

        /**
         * Пункт добавляется на показ меню и снимается на его скрытие: меню дерева элементов
         * строит JFace заново при каждом показе — как и в {@link #hookAttributesMenu}.
         */
        static void hookMenu(Tree tree, Menu menu)
        {
            if (Boolean.TRUE.equals(menu.getData(HOOK_MARKER)))
                return;
            menu.setData(HOOK_MARKER, Boolean.TRUE);

            MenuAdapter listener = new MenuAdapter()
            {
                private final List<MenuItem> added = new ArrayList<>(2);

                @Override
                public void menuShown(MenuEvent e)
                {
                    added.addAll(createItems(tree, (Menu)e.widget));
                }

                @Override
                public void menuHidden(MenuEvent e)
                {
                    List<MenuItem> snapshot = new ArrayList<>(added);
                    added.clear();
                    ((Menu)e.widget).getDisplay().asyncExec(() -> {
                        for (MenuItem item : snapshot)
                        {
                            if (!item.isDisposed())
                                item.dispose();
                        }
                    });
                }
            };

            menu.addMenuListener(listener);
            tree.addDisposeListener(ev -> {
                if (!menu.isDisposed())
                    menu.removeMenuListener(listener);
            });
        }

        private static List<MenuItem> createItems(Tree tree, Menu menu)
        {
            if (menu.isDisposed())
                return List.of();
            int at = insertIndex(menu);

            MenuItem group = new MenuItem(menu, SWT.PUSH, at);
            group.setText(MENU_TEXT);
            ComfortSubmenuHelper.setMenuItemTooltip(group,
                "Вставить новую группу в текущую позицию дерева и перенести в неё выделенные элементы"); //$NON-NLS-1$
            group.setEnabled(resolveTarget(tree) != null);
            group.addListener(SWT.Selection, ev -> run(tree));

            MenuItem ungroup = new MenuItem(menu, SWT.PUSH, at + 1);
            ungroup.setText(UNGROUP_MENU_TEXT);
            ComfortSubmenuHelper.setMenuItemTooltip(ungroup,
                "Перенести содержимое выделенной группы на её место в родителе, а группу удалить"); //$NON-NLS-1$
            ungroup.setEnabled(resolveUngroup(tree) != null);
            ungroup.addListener(SWT.Selection, ev -> runUngroup(tree));
            return List.of(group, ungroup);
        }

        /**
         * Место пункта — сразу после штатного «Удалить», в одной группе с «Добавить»
         * и «Удалить». У подписи может быть хвост с клавишей ({@code "Удалить\tDelete"}),
         * поэтому сверяется начало подписи, а не вся строка.
         */
        private static int insertIndex(Menu menu)
        {
            MenuItem[] items = menu.getItems();
            for (int i = 0; i < items.length; i++)
            {
                String text = stripMnemonics(items[i].getText());
                int tab = text.indexOf('\t');
                if (DELETE_MENU_TEXT.equals(tab < 0 ? text : text.substring(0, tab)))
                    return i + 1;
            }
            return items.length;
        }

        // -------------------------------------------------------------------
        // Разбор выделения
        // -------------------------------------------------------------------

        /** {@code null} — группировать нечего (не то выделение, редактор только для просмотра). */
        private static Target resolveTarget(Tree tree)
        {
            try
            {
                return resolveTargetUnsafe(tree);
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.GroupItemsCommand", "resolveTarget", e); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
        }

        private static Target resolveTargetUnsafe(Tree tree)
        {
            FormEditorPage page = FormEditor.getActiveFormEditorPage();
            if (page == null || page.isReadOnly() || tree == null || tree.isDisposed())
                return null;
            Form form = page.getModel();
            if (form == null)
                return null;
            if (!(tree.getData(ItemsTree.KEY_VIEWER) instanceof TreeViewer viewer)
                || viewer.getControl() != tree)
                return null;
            if (!(viewer.getSelection() instanceof IStructuredSelection selection)
                || selection.isEmpty())
                return null;

            List<Item> selected = new ArrayList<>(selection.size());
            ItemsHolder<?> holder = null;
            for (Object element : selection.toList())
            {
                if (!(element instanceof Item mappingItem) || mappingItem.getType() == null
                    || NOT_MOVABLE.contains(mappingItem.getType())
                    || !(mappingItem.getDomain() instanceof FormItem domain) || domain.eIsProxy())
                    return null;
                if (!(mappingItem.eContainer() instanceof ItemsHolder<?> owner))
                    return null;
                if (holder == null)
                    holder = owner;
                else if (holder != owner)
                    return null; // элементы из разных групп: куда вставлять группу — неоднозначно
                selected.add(mappingItem);
            }
            if (holder == null || !(holder.getDomain() instanceof FormItemContainer container)
                || !(container instanceof FormVisualEntity))
                return null;

            List<Item> order = holder.getItems();
            selected.sort((left, right) -> Integer.compare(order.indexOf(left), order.indexOf(right)));
            int first = order.indexOf(selected.get(0));
            int fixed = holder.getFixedItemSize();
            if (first < fixed)
                return null; // автоэлемент (командная панель и т.п.) — его EDT не переносит

            List<FormItem> items = new ArrayList<>(selected.size());
            for (Item mappingItem : selected)
                items.add((FormItem)mappingItem.getDomain());
            return new Target(page, form, container, Math.max(first - fixed, -1), items);
        }

        /**
         * Выделенные группы, которые можно разгруппировать; {@code null} — нельзя.
         *
         * <p>Нельзя, если выделена не группа, если группа автоматическая (командная панель,
         * контекстное меню — они и не переносятся), если одна выделенная группа лежит внутри
         * другой (порядок разбора стал бы неоднозначным) и если родитель — группа вида
         * «Страницы»: её содержимым могут быть только страницы, и переносить туда содержимое
         * страницы некуда.
         */
        private static Ungroup resolveUngroup(Tree tree)
        {
            try
            {
                return resolveUngroupUnsafe(tree);
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.GroupItemsCommand", "resolveUngroup", e); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
        }

        private static Ungroup resolveUngroupUnsafe(Tree tree)
        {
            FormEditorPage page = FormEditor.getActiveFormEditorPage();
            if (page == null || page.isReadOnly() || tree == null || tree.isDisposed())
                return null;
            Form form = page.getModel();
            if (form == null)
                return null;
            if (!(tree.getData(ItemsTree.KEY_VIEWER) instanceof TreeViewer viewer)
                || viewer.getControl() != tree)
                return null;
            if (!(viewer.getSelection() instanceof IStructuredSelection selection)
                || selection.isEmpty())
                return null;

            List<FormGroup> groups = new ArrayList<>(selection.size());
            for (Object element : selection.toList())
            {
                if (!(element instanceof Item mappingItem) || mappingItem.getType() == null
                    || !GROUP_TYPES.contains(mappingItem.getType())
                    || !(mappingItem.getDomain() instanceof FormGroup group) || group.eIsProxy())
                    return null;
                if (!(mappingItem.eContainer() instanceof ItemsHolder<?> holder)
                    || holder.getItems().indexOf(mappingItem) < holder.getFixedItemSize())
                    return null; // автоматическая группа: её EDT не переносит и не удаляет
                if (!(group.eContainer() instanceof FormItemContainer parent)
                    || isGroupOfType(parent, ManagedFormGroupType.PAGES))
                    return null;
                groups.add(group);
            }
            for (FormGroup outer : groups)
            {
                for (FormGroup inner : groups)
                {
                    if (outer != inner && EcoreUtil.isAncestor(outer, inner))
                        return null;
                }
            }
            return new Ungroup(page, form, groups);
        }

        // -------------------------------------------------------------------
        // Выполнение
        // -------------------------------------------------------------------

        private static void run(Tree tree)
        {
            try
            {
                runUnsafe(tree);
            }
            catch (RuntimeException | LinkageError | AssertionError e)
            {
                Global.logError("FormEditorHook.GroupItemsCommand", "run", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void runUnsafe(Tree tree)
        {
            Target target = resolveTarget(tree);
            if (target == null)
                return;
            IFormItemManagementService management =
                formService(IFormItemManagementService.class, target.page(), null);
            IFormItemMovementService movement =
                formService(IFormItemMovementService.class, target.page(), "movementService"); //$NON-NLS-1$
            IFormItemNamingService naming =
                formService(IFormItemNamingService.class, target.page(), "namingService"); //$NON-NLS-1$
            Object contextObj = Global.invoke(target.page(), "getEditingContext"); //$NON-NLS-1$
            if (management == null || movement == null || naming == null
                || !(contextObj instanceof IBmEditingContext context))
                return;

            ManagedFormGroupType type = groupType(target.container());
            String base = naming.getDefaultName(namingType(type), scriptVariant(target.page()));
            if (base == null || base.isEmpty())
                return;
            // Штатный счётчик имён внутри транзакции не видит существующие элементы:
            // глобальная форма и её транзакционная копия — разные экземпляры, поэтому
            // уникальное имя считаем заранее по глобальной форме («Группа», «Группа1», …).
            String name = uniqueItemName(target.form(), base);
            FormNewItemDescriptor descriptor =
                new FormNewItemDescriptor(name, Collections.emptyMap(), false);
            String language = editingLanguage(target.page());
            String[] created = new String[1];

            try
            {
                context.execute(new AbstractBmTask<Void>("Comfort: сгруппировать элементы формы") //$NON-NLS-1$
                {
                    @Override
                    public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        Form form = (Form)transaction.toTransactionObject(target.form());
                        FormItemContainer container =
                            (FormItemContainer)transaction.toTransactionObject(target.container());
                        FormGroup group = target.index() < 0
                            ? management.addGroup(container, type, form, descriptor)
                            : management.addGroup(container, target.index(), type, form, descriptor);
                        if (group == null)
                            return null;
                        created[0] = group.getName();
                        // Заголовок — как у штатного «Добавить»: имя элемента на языке
                        // редактирования; окончательное имя известно только сейчас.
                        if (language != null && group.getName() != null)
                            group.getTitle().put(language, StringUtils.nameToText(group.getName()));
                        return null;
                    }
                });
                // Перенос выбранных элементов — штатным сервисом, как при перетаскивании:
                // он сам исполняет задачу переноса в BM, и дерево редактора получает ровно
                // те же события, что и от штатных операций. Любые свои правки списков
                // внутри чужой транзакции дерево не подхватывает до переоткрытия.
                FormGroup createdGroup = findGroupByName(target.form(), created[0]);
                if (createdGroup != null)
                {
                    // Перенос — тем же классом задачи, что и штатное перетаскивание
                    // (MoveFormItemDropDelegate собирает BmCompoundTask из MoveFormItemTask):
                    // задача сама исполняется в транзакции и дерево редактора получает
                    // ровно те события, что и от штатных операций.
                    List<IBmTask<?>> tasks = new ArrayList<>();
                    int position = 0;
                    for (FormItem item : target.items())
                    {
                        tasks.add(new MoveFormItemTask(movement, item, createdGroup, position++));
                    }
                    context.execute(new BmCompoundTask(tasks));
                }
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.GroupItemsCommand", "run", e); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            if (created[0] != null)
                revealItem(tree, created[0], 0);
        }

        /**
         * Свободное имя элемента формы в стиле штатного генератора: база, если не занята,
         * иначе база с числом («Группа1», «Группа2», …). Штатный счётчик имён внутри
         * BM-транзакции существующие элементы не видит (глобальная форма и её транзакционная
         * копия — разные экземпляры), поэтому уникальность считаем сами по глобальной форме.
         * Обход терпим к испорченным слотам: null просто пропускается.
         */
        private static String uniqueItemName(Form form, String base)
        {
            Set<String> taken = new HashSet<>();
            collectItemNames(form.getItems(), taken);
            if (!taken.contains(base))
                return base;
            for (int i = 1;; i++)
            {
                String candidate = base + i;
                if (!taken.contains(candidate))
                    return candidate;
            }
        }

        private static void collectItemNames(List<FormItem> items, Set<String> names)
        {
            if (items == null)
                return;
            for (FormItem item : items)
            {
                if (item == null)
                    continue;
                String name = item.getName();
                if (name != null && !name.isEmpty())
                    names.add(name);
                if (item instanceof FormItemContainer container)
                    collectItemNames(container.getItems(), names);
            }
        }

        /**
         * Поиск группы по имени во всём дереве элементов формы. Имя новой группы
         * уникально ({@link #uniqueItemName}), поэтому первое совпадение — она.
         */
        private static FormGroup findGroupByName(Form form, String name)
        {
            if (name == null)
                return null;
            List<FormItemContainer> queue = new ArrayList<>();
            queue.add(form);
            for (int head = 0; head < queue.size(); head++)
            {
                for (FormItem item : queue.get(head).getItems())
                {
                    if (item == null)
                        continue;
                    if (item instanceof FormGroup group && name.equals(group.getName()))
                        return group;
                    if (item instanceof FormItemContainer nested)
                        queue.add(nested);
                }
            }
            return null;
        }

        private static void runUngroup(Tree tree)
        {
            try
            {
                runUngroupUnsafe(tree);
            }
            catch (RuntimeException | LinkageError | AssertionError e)
            {
                Global.logError("FormEditorHook.GroupItemsCommand", "runUngroup", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void runUngroupUnsafe(Tree tree)
        {
            Ungroup target = resolveUngroup(tree);
            if (target == null)
                return;
            IFormItemMovementService movement =
                formService(IFormItemMovementService.class, target.page(), "movementService"); //$NON-NLS-1$
            Object contextObj = Global.invoke(target.page(), "getEditingContext"); //$NON-NLS-1$
            if (movement == null || !(contextObj instanceof IBmEditingContext context))
            {
                return;
            }
            // Выделение после команды: прежнее снимается целиком, выделяются только
            // элементы, реально вышедшие из удалённых групп. Выделять можно не раньше,
            // чем дерево перестроится: пока строки удалённых групп не исчезли, элементы
            // ещё «сидят» в группах — ждём исчезновения групп (см. revealItems).
            List<String> ungrouped = new ArrayList<>();
            List<String> removedGroups = new ArrayList<>();

            context.execute(new AbstractBmTask<Void>("Comfort: разгруппировать элементы формы") //$NON-NLS-1$
            {
                @Override
                public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    Form form = (Form)transaction.toTransactionObject(target.form());
                    for (FormGroup modelGroup : target.groups())
                        ungroupOne(transaction, monitor, form, target.form(), modelGroup, movement,
                            ungrouped, removedGroups);
                    return null;
                }
            });
            if (!ungrouped.isEmpty())
                revealItems(tree, ungrouped, removedGroups, 0);
        }

        /**
         * Одна группа: содержимое переносится на её место в родителе, затем группа удаляется.
         *
         * <p>Группа удаляется только если перенеслось <b>всё</b> её содержимое: {@code move}
         * возвращает {@code false}, когда родитель такой элемент не принимает, и удалять группу
         * с остатком внутри — значит потерять элементы.
         */
        private static void ungroupOne(IBmTransaction transaction, IProgressMonitor monitor,
            Form form, Form modelForm, FormGroup modelGroup, IFormItemMovementService movement,
            List<String> collected, List<String> removedGroups)
        {
            if (!(transaction.toTransactionObject(modelGroup) instanceof FormGroup group)
                || !(group.eContainer() instanceof FormItemContainer parent))
                return;
            int position = parent.getItems().indexOf(group);
            if (position < 0)
                return;
            boolean allMoved = true;
            List<String> movedNames = new ArrayList<>();
            for (FormItem child : new ArrayList<>(group.getItems()))
            {
                boolean done = movement.move(child, parent, position);
                allMoved &= done;
                if (done)
                {
                    position++;
                    movedNames.add(child.getName());
                }
            }
            if (!allMoved)
            {
                return;
            }
            new DeleteFormItemTask(modelForm, modelGroup).execute(form, group, monitor);
            removedGroups.add(group.getName());
            for (String name : movedNames)
            {
                if (name != null && !name.isEmpty())
                    collected.add(name);
            }
        }

        /**
         * Сервис формы: сначала — уже внедрённое поле штатной группы действий дерева элементов
         * ({@code FormItemActionsGroup}), и только потом реестр OSGi.
         *
         * <p>Через {@link ServiceAccess} доступны не все: {@code FormPlugin.start} регистрирует
         * {@link IFormItemMovementService} <b>дважды</b>, а {@code ServiceAccess.get} на несколько
         * регистраций одного типа бросает {@code ServiceUnavailableException} («Multiple services
         * were registered for …») вместо возврата сервиса. У штатной группы действий тот же самый
         * экземпляр лежит готовым — его и берём, а реестр остаётся запасным путём.
         *
         * @param actionsField имя поля {@code FormItemActionsGroup} или {@code null},
         *                     если у группы действий такого поля нет
         */
        private static <T> T formService(Class<T> type, FormEditorPage page, String actionsField)
        {
            if (actionsField != null)
            {
                Object actions = Global.getField(page, "itemsActionsGroup"); //$NON-NLS-1$
                Object value = actions == null ? null : Global.getField(actions, actionsField);
                if (type.isInstance(value))
                    return type.cast(value);
            }
            try
            {
                return ServiceAccess.get(type);
            }
            catch (RuntimeException e)
            {
                return null;
            }
        }

        /**
         * Вид новой группы — по контейнеру, теми же правилами, что и у EDT
         * ({@code FormItemTypeInformationService.getDefaultGroupType}) для случая, когда
         * готовой группы ещё нет.
         */
        private static ManagedFormGroupType groupType(FormItemContainer container)
        {
            if (container instanceof AutoCommandBar || container instanceof ContextMenu
                || isGroupOfType(container, ManagedFormGroupType.POPUP,
                    ManagedFormGroupType.BUTTON_GROUP, ManagedFormGroupType.COMMAND_BAR))
                return ManagedFormGroupType.POPUP;
            if (isGroupOfType(container, ManagedFormGroupType.PAGES))
                return ManagedFormGroupType.PAGE;
            if (container instanceof Table
                || isGroupOfType(container, ManagedFormGroupType.COLUMN_GROUP))
                return ManagedFormGroupType.COLUMN_GROUP;
            return ManagedFormGroupType.USUAL_GROUP;
        }

        private static boolean isGroupOfType(EObject object, ManagedFormGroupType... types)
        {
            if (!(object instanceof FormGroup group))
                return false;
            for (ManagedFormGroupType type : types)
            {
                if (group.getType() == type)
                    return true;
            }
            return false;
        }

        /** Вид группы в терминах модели соответствия — его просит сервис имён. */
        private static ItemType namingType(ManagedFormGroupType type)
        {
            return switch (type)
            {
                case PAGE -> ItemType.GROUP_PAGE;
                case PAGES -> ItemType.GROUP_PAGES;
                case POPUP -> ItemType.GROUP_POPUP;
                case BUTTON_GROUP -> ItemType.GROUP_BUTTON;
                case COLUMN_GROUP -> ItemType.GROUP_COLUMN;
                case COMMAND_BAR -> ItemType.GROUP_COMMAND_BAR;
                default -> ItemType.GROUP_USUAL;
            };
        }

        private static String editingLanguage(FormEditorPage page)
        {
            return formEditingLanguage(page);
        }

        /** Вариант встроенного языка проекта — от него зависит имя группы по умолчанию. */
        private static ScriptVariant scriptVariant(FormEditorPage page)
        {
            return formScriptVariant(page);
        }

        private static IV8Project v8project(FormEditorPage page)
        {
            return formV8Project(page);
        }

        // -------------------------------------------------------------------
        // Выделение элемента после команды
        // -------------------------------------------------------------------

        /**
         * Модель соответствия перестраивается после транзакции асинхронно, поэтому строку
         * ищем с повтором — как {@link AttributesDrop} ищет строку перетащенного объекта.
         * Ищем по имени: имена элементов формы уникальны в пределах формы.
         */
        private static void revealItem(Tree tree, String name, int attempt)
        {
            if (tree.isDisposed() || attempt > REVEAL_ATTEMPTS
                || !(tree.getData(ItemsTree.KEY_VIEWER) instanceof TreeViewer viewer))
                return;
            TreeItem found = findItemRow(tree.getItems(), name);
            if (found == null)
            {
                tree.getDisplay().timerExec(REVEAL_DELAY_MS, () -> revealItem(tree, name, attempt + 1));
                return;
            }
            Object element = found.getData();
            if (element == null)
                return;
            viewer.setExpandedState(element, true);
            viewer.setSelection(new StructuredSelection(element), true);
        }

        /**
         * Выделение нескольких строк — разгруппированных элементов: {@code setSelection}
         * заменяет выделение целиком, поэтому прежнее выделение снимается. Строки элементов
         * существуют в дереве и <b>до</b> перемещения (внутри групп), поэтому выделять можно
         * только когда дерево уже перестроено. Признак перестроения — исчезновение строк
         * удалённых групп; до этого ждём с повтором, как в {@link #revealItem(Tree, String, int)}.
         */
        private static void revealItems(Tree tree, List<String> select, List<String> vanished,
            int attempt)
        {
            if (tree.isDisposed() || attempt > REVEAL_ATTEMPTS
                || !(tree.getData(ItemsTree.KEY_VIEWER) instanceof TreeViewer viewer))
                return;
            List<Object> elements = new ArrayList<>();
            List<String> missing = new ArrayList<>(select);
            List<String> stale = new ArrayList<>();
            collectItemRows(tree.getItems(), missing, elements, vanished, stale);
            if (!missing.isEmpty() || !stale.isEmpty())
            {
                tree.getDisplay().timerExec(REVEAL_DELAY_MS,
                    () -> revealItems(tree, select, vanished, attempt + 1));
                return;
            }
            viewer.setSelection(new StructuredSelection(elements), true);
        }

        /**
         * Собирает строки дерева по именам элементов формы; найденные имена уходят из pending.
         * Имена из vanished, которые ещё встречаются в дереве (группы до перестроения),
         * записываются в stale.
         */
        private static void collectItemRows(TreeItem[] rows, List<String> pending, List<Object> out,
            List<String> vanished, List<String> stale)
        {
            for (TreeItem row : rows)
            {
                if (row.isDisposed())
                    continue;
                String name = row.getData() instanceof Item mappingItem
                    && mappingItem.getDomain() instanceof FormItem item ? item.getName() : null;
                if (name != null)
                {
                    if (pending.contains(name))
                    {
                        out.add(row.getData());
                        pending.remove(name);
                    }
                    else if (vanished.contains(name))
                        stale.add(name);
                }
                collectItemRows(row.getItems(), pending, out, vanished, stale);
            }
        }

        private static TreeItem findItemRow(TreeItem[] rows, String name)
        {
            for (TreeItem row : rows)
            {
                if (row.isDisposed())
                    continue;
                if (row.getData() instanceof Item mappingItem
                    && mappingItem.getDomain() instanceof FormItem item
                    && name.equals(item.getName()))
                    return row;
                TreeItem found = findItemRow(row.getItems(), name);
                if (found != null)
                    return found;
            }
            return null;
        }

        private GroupItemsCommand()
        {
        }
    }

    // -----------------------------------------------------------------------
    // Колонки дерева элементов формы (ItemsTree)
    // -----------------------------------------------------------------------

    /**
     * Дополняет дерево элементов формы:
     *
     * <ol>
     *   <li><b>Вид группы в подписи.</b> Для групп, вид которых не очевиден по значку,
     *       к имени дописывается вид в скобках — «Страницы», «Страница», «Командная панель»,
     *       «Всплывающее меню» и т.п. Нейтральные виды («Обычная», «Группа кнопок»,
     *       «Группа колонок») не дописываются.
     *
     *   <li><b>Колонка «Заголовок»</b> — эффективный заголовок элемента ({@link EffectiveTitle}):
     *       собственный — обычным цветом, взятый у реквизита формы, команды или поля метаданных —
     *       серым. Слева — эффективная иконка ({@link EffectiveIcons}): своя картинка элемента
     *       или, у кнопки без своей, картинка команды формы; подгружается лениво только для
     *       видимых строк. Двойной клик переходит к месту, где заголовок задан. Наследуемые
     *       заголовки требуют похода в другой объект метаданных, поэтому их источники разрешает
     *       фоновый джоб ({@link InheritedTitles}), а не отрисовка строки.
     *
     *   <li><b>Отбор по заголовку и подсказке.</b> Поле фильтра ищет не только по имени элемента,
     *       но и по его эффективному заголовку и подсказке; найденный фрагмент дописывается серым
     *       справа от имени — как это делает фильтр навигатора.
     *
     *   <li><b>Колонка «Обработчики»</b> — число непустых обработчиков событий элемента.
     *       Двойной клик активирует поле первого обработчика в панели «Свойства».
     *
     *   <li><b>Колонка «Условное оформление»</b> — число включённых элементов условного
     *       оформления формы, ссылающихся на элемент в «Оформляемых полях».
     *
     *   <li><b>Колонки «Невидимость» и «ТолькоПросмотр»</b> — эффективные значения, с учётом
     *       родительских групп. Двойной клик выделяет элемент, от которого значение
     *       унаследовано; унаследованное значение показано серым. Звёздочка вместо галочки —
     *       значение не установлено, но действует ограничение по ролям
     *       (см. {@link RoleRestriction}).
     *
     *   <li><b>Линии сетки</b> в дереве.
     * </ol>
     *
     * <p>Штатно дерево создаётся без колонок, и его {@code ColumnLabelProvider} обслуживает
     * единственный столбец. Первая созданная {@link TreeViewerColumn} становится этим столбцом,
     * поэтому её провайдер — обёртка над штатным ({@link NameLabelProvider}): значок, цвета и
     * подсказка остаются штатными, меняется только текст.
     *
     * <p>Значения колонок зависят от свойств, которые правятся в панели «Свойства», а не в самом
     * дереве, и штатного события «свойство изменилось» у дерева нет. Поэтому значения видимых
     * строк сверяются на {@link SWT#Paint} (не чаще {@link #REFRESH_INTERVAL_MS}) и при
     * расхождении обновляются через {@code viewer.update} — как {@link TabCounts} обновляет
     * заголовки вкладок.
     */
    private static final class ItemsTree
    {
        static final String KEY_HOOKED = "tormozit.formItemsTree.hooked"; //$NON-NLS-1$

        /** Просмотрщик дерева — нужен пункту меню «Развернуть все». */
        private static final String KEY_VIEWER = "tormozit.formItemsTree.viewer"; //$NON-NLS-1$

        private static final String KEY_EXPAND_ITEM = "tormozit.formItemsTree.expandAllItem"; //$NON-NLS-1$

        private static final String EXPAND_ALL_TEXT = "Развернуть все"; //$NON-NLS-1$

        private static final String KEY_REFRESH_STAMP = "tormozit.formItemsTree.refreshed"; //$NON-NLS-1$

        private static final String KEY_GROUP_SUFFIX = "tormozit.formItemsTree.groupSuffix"; //$NON-NLS-1$

        /** Матчер фильтра дерева: хранится на дереве — его читает и провайдер подписи. */
        private static final String KEY_MATCHER = "tormozit.formItemsTree.matcher"; //$NON-NLS-1$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        /**
         * Перерисовок много — значения сверяются не чаще этого интервала. Сверка вызывает провайдеры
         * колонок для всех видимых строк, и на каждой отрисовке это заметно тормозило отклик на клик.
         */
        private static final int REFRESH_INTERVAL_MS = 1000;


        /** Зазор от границы видимой области при прокрутке палитры «Свойства». */
        private static final int SCROLL_MARGIN = 8;

        private static final int MAX_FOCUS_ATTEMPTS = 40;

        private static final int FOCUS_RETRY_DELAY_MS = 150;

        /**
         * Поколение запроса активации поля палитры: новый двойной клик отменяет попытки
         * предыдущего, иначе они продолжают искать поле в уже чужой (или пустой) палитре.
         */
        private static int propertyFocusGeneration;

        /**
         * Поколение отложенного «Перейти»: новый двойной клик отменяет ещё не начатый переход
         * предыдущего.
         */
        private static int titleGoToGeneration;

        /**
         * Просмотрщики, куда штатное «Перейти» может привести, и их группы действий.
         * После «Перейти» палитру связываем с тем из них, у кого фокус — не со своим
         * источником заголовка и не с соседней вкладкой, где осталось старое выделение.
         */
        private static final String[][] GO_TO_PROPERTY_TARGETS = {
            { "attributesViewer", "attributeActionsGroup" }, //$NON-NLS-1$ //$NON-NLS-2$
            { "formCommandsViewer", "formCommandsActionsGroup" }, //$NON-NLS-1$ //$NON-NLS-2$
            { "standardCommandsViewer", "standardCommandActionsGroup" }, //$NON-NLS-1$ //$NON-NLS-2$
            { "independentCommandsViewer", "independentCommandActionsGroup" }, //$NON-NLS-1$ //$NON-NLS-2$
            { "parametrizedCommandsViewer", "parametrizedCommandActionGroup" } //$NON-NLS-1$ //$NON-NLS-2$
        };

        private static final int COLUMN_NAME = 0;

        private static final int COLUMN_TITLE = 1;

        private static final int COLUMN_HANDLERS = 2;

        private static final int COLUMN_APPEARANCE = 3;

        private static final int COLUMN_INVISIBLE = 4;

        private static final int COLUMN_READ_ONLY = 5;

        private static final int COLUMN_HEIGHT = 6;

        private static final int COLUMN_WIDTH = 7;

        /** Последняя добавленная плагином колонка. */
        private static final int COLUMN_LAST = COLUMN_WIDTH;

        private static final String TITLE_NAME = "Элемент"; //$NON-NLS-1$

        private static final String TITLE_TITLE = "Заголовок"; //$NON-NLS-1$

        private static final String TITLE_HANDLERS = "Обработчики"; //$NON-NLS-1$

        private static final String TITLE_APPEARANCE = "Условное оформление"; //$NON-NLS-1$

        private static final String TITLE_INVISIBLE = "Невидимость"; //$NON-NLS-1$

        private static final String TITLE_READ_ONLY = "ТолькоПросмотр"; //$NON-NLS-1$

        private static final String TITLE_HEIGHT = "Высота"; //$NON-NLS-1$

        private static final String TITLE_WIDTH = "Ширина"; //$NON-NLS-1$

        /**
         * Ширина добавленных колонок по умолчанию — минимальная: три символа текущего шрифта
         * (но не уже значка в шапке). Место в дереве дороже заголовков, а полное название колонки
         * всегда есть в подсказке. Заданную пользователем ширину запоминает {@link #saveWidths}.
         */
        private static final String WIDTH_SAMPLE = "000"; //$NON-NLS-1$

        private static final int CELL_PADDING_PX = 8;

        private static final int MIN_WIDTH = 16;

        /** Ниже этого поле фильтра не сужается — иначе в нём не видно и одного символа. */
        private static final int MIN_FILTER_WIDTH = 60;

        private static final int WIDTH_NAME_START = 200;

        /** Ширина колонки «Заголовок» по умолчанию: в неё умещается короткая фраза. */
        private static final int WIDTH_TITLE_START = 140;

        private static final String SETTINGS_SECTION = "tormozit.formItemsTree"; //$NON-NLS-1$

        /** Ключи ширин колонок в {@link IDialogSettings}, по индексу колонки. */
        private static final String[] WIDTH_KEYS = { null, "colWidthTitle", "colWidthHandlers", //$NON-NLS-1$ //$NON-NLS-2$
            "colWidthAppearance", "colWidthInvisible", "colWidthReadOnly", "colWidthHeight", //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            "colWidthWidth" }; //$NON-NLS-1$

        /** Значки шапок добавленных колонок: {Bundle-SymbolicName, путь в бандле}. */
        private static final String[] ICON_HANDLERS =
            { "com._1c.g5.v8.dt.bsl.ui", "icons/obj16/event_handler.png" }; //$NON-NLS-1$ //$NON-NLS-2$

        private static final String[] ICON_APPEARANCE =
            { "com._1c.g5.v8.dt.dcs.ui", "icons/obj16/Appearance.png" }; //$NON-NLS-1$ //$NON-NLS-2$

        /** Перечёркнутый глаз — наглядное «не видно», в отличие от значка EDT с зелёной стрелкой. */
        private static final String[] ICON_INVISIBLE =
            { "com._1c.g5.v8.dt.moxel.ui", "icons/hide85.png" }; //$NON-NLS-1$ //$NON-NLS-2$

        private static final String[] ICON_READ_ONLY =
            { "com._1c.g5.v8.dt.eventhandlers.ui", "icons/ovrl/not_editable.png" }; //$NON-NLS-1$ //$NON-NLS-2$

        private static final String[] ICON_HEIGHT =
            { "com._1c.g5.v8.dt.moxel.ui", "icons/rowsHeight85.png" }; //$NON-NLS-1$ //$NON-NLS-2$

        private static final String[] ICON_WIDTH =
            { "com._1c.g5.v8.dt.moxel.ui", "icons/columnsWidth85.png" }; //$NON-NLS-1$ //$NON-NLS-2$

        private static final String HEIGHT_FEATURE = "height"; //$NON-NLS-1$

        private static final String WIDTH_FEATURE = "width"; //$NON-NLS-1$

        private static final String VISIBLE_FEATURE = "visible"; //$NON-NLS-1$

        private static final String READ_ONLY_FEATURE = "readOnly"; //$NON-NLS-1$

        private static final String TITLE_FEATURE = "title"; //$NON-NLS-1$

        private static final String SYNONYM_FEATURE = "synonym"; //$NON-NLS-1$

        /** «Использование» команды формы. */
        private static final String USE_FEATURE = "use"; //$NON-NLS-1$

        /** «Просмотр» реквизита формы. */
        private static final String VIEW_FEATURE = "view"; //$NON-NLS-1$

        /** «Редактирование» реквизита формы. */
        private static final String EDIT_FEATURE = "edit"; //$NON-NLS-1$

        /** «Пользовательская видимость» элемента формы. */
        private static final String USER_VISIBLE_FEATURE = "userVisible"; //$NON-NLS-1$

        /** Подписи полей палитры — из локализации EDT (см. {@link #propertyLabels}). */
        private static final FeatureNameLocalizationProvider FEATURE_NAMES =
            new FeatureNameLocalizationProvider();

        /** Названия видов групп — из локализации EDT (см. {@link #groupSuffix}). */
        private static final EnumLiteralLocalizationProvider GROUP_KIND_NAMES =
            new EnumLiteralLocalizationProvider();

        /** Пометка в колонках «Невидимость» и «ТолькоПросмотр». */
        private static final String FLAG_MARK = "✓"; //$NON-NLS-1$

        /**
         * Пометка ограничения по ролям в тех же колонках: само значение не установлено, но
         * элемент всё равно может оказаться скрытым или недоступным у части пользователей.
         */
        private static final String ROLE_MARK = "*"; //$NON-NLS-1$

        static void install()
        {
            trackFormEditors(editor -> {
                SelectionMemory.primePage(editor);
                attach(editor, 0);
            });
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Object viewerObj = page != null ? Global.getField(page, "itemsViewer") : null; //$NON-NLS-1$
                if (!(viewerObj instanceof TreeViewer viewer))
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                Tree tree = viewer.getTree();
                if (tree == null || tree.isDisposed())
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                installNestedSelectionGuard(editor, tree);
                if (tree.getData(KEY_HOOKED) != null)
                {
                    if (!FormElementOpening.apply(editor, page))
                        scheduleRetry(editor, attempt);
                    return;
                }
                tree.setData(KEY_HOOKED, Boolean.TRUE);
                tree.setData(KEY_VIEWER, viewer);
                tree.addListener(SWT.Dispose, event -> FormElementOpening.cancel(editor));
                createColumns(page, viewer, tree);
                SelectionMemory.install(editor, page, viewer, tree);
                if (!FormElementOpening.apply(editor, page))
                    scheduleRetry(editor, attempt);
                InheritedTitles.install(page, viewer, tree);
                EffectiveIcons.installItems(page, viewer, tree);
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.ItemsTree", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /** Таймер модуля не должен передавать старое выделение после перехода на другую страницу. */
        private static void installNestedSelectionGuard(FormEditor editor, Tree tree)
        {
            hookNestedSelectionSites(editor);
            String key = "comfort.formNestedPostSelection"; //$NON-NLS-1$
            if (tree.getData(key) != null)
                return;
            tree.setData(key, Boolean.TRUE);
            org.eclipse.jface.dialogs.IPageChangedListener listener = event -> hookNestedSelectionSites(editor);
            editor.addPageChangedListener(listener);
            tree.addListener(SWT.Dispose, event -> editor.removePageChangedListener(listener));
        }

        private static void hookNestedSelectionSites(FormEditor editor)
        {
            Object pages = Global.getField(editor, "pages"); //$NON-NLS-1$
            if (!(pages instanceof List<?> list))
                return;
            for (Object sourcePage : list)
            {
                Object rawSite = Global.getField(sourcePage, "site"); //$NON-NLS-1$
                if (!(rawSite instanceof org.eclipse.ui.part.MultiPageEditorSite site)
                    || !(site.getSelectionProvider() instanceof org.eclipse.jface.viewers.IPostSelectionProvider provider))
                    continue;
                Object rawListener = Global.getField(site, "postSelectionChangedListener"); //$NON-NLS-1$
                if (!(rawListener instanceof org.eclipse.jface.viewers.ISelectionChangedListener original)
                    || original instanceof NestedPostSelectionGuard)
                    continue;
                NestedPostSelectionGuard guard = new NestedPostSelectionGuard(editor, sourcePage, original);
                // Поле и его регистрация проверены в MultiPageEditorSite.setSelectionProvider:
                // при смене провайдера сам site должен снять и заново поставить эту же обёртку.
                Global.setField(site, "postSelectionChangedListener", guard); //$NON-NLS-1$
                if (Global.getField(site, "postSelectionChangedListener") != guard) //$NON-NLS-1$
                {
                    continue;
                }
                provider.removePostSelectionChangedListener(original);
                provider.addPostSelectionChangedListener(guard);
            }
        }

        private static final class NestedPostSelectionGuard implements org.eclipse.jface.viewers.ISelectionChangedListener
        {
            private final FormEditor editor;
            private final Object sourcePage;
            private final org.eclipse.jface.viewers.ISelectionChangedListener original;

            NestedPostSelectionGuard(FormEditor editor, Object sourcePage,
                org.eclipse.jface.viewers.ISelectionChangedListener original)
            {
                this.editor = editor;
                this.sourcePage = sourcePage;
                this.original = original;
            }

            @Override
            public void selectionChanged(org.eclipse.jface.viewers.SelectionChangedEvent event)
            {
                boolean active = editor.getActivePageInstance() == sourcePage;
                if (active)
                    original.selectionChanged(event);
            }
        }

        private static void scheduleRetry(FormEditor editor, int attempt)
        {
            if (attempt >= MAX_ATTEMPTS || editor.getSite() == null)
            {
                FormElementOpening.cancel(editor);
                return;
            }
            Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }

        private static void createColumns(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            if (tree.getColumnCount() > 0)
                return;
            if (!(viewer.getLabelProvider() instanceof ColumnLabelProvider base))
                return;

            tree.setHeaderVisible(true);
            tree.setLinesVisible(true);

            installFilter(page, viewer, tree);
            installExpandCollapseHandlers(page, viewer, tree);
            TreeViewerColumn nameColumn = new TreeViewerColumn(viewer, SWT.LEFT);
            assert tree.getColumnCount() - 1 == COLUMN_NAME;
            nameColumn.getColumn().setText(TITLE_NAME);
            nameColumn.getColumn().setWidth(WIDTH_NAME_START);
            nameColumn.setLabelProvider(new NameLabelProvider(base, page, tree, viewer));

            // Заголовок — единственная добавленная колонка с текстом, а не с числом или галочкой:
            // значок в шапке ей не нужен, подпись и так короткая.
            TreeViewerColumn titleColumn = new TreeViewerColumn(viewer, SWT.LEFT);
            assert tree.getColumnCount() - 1 == COLUMN_TITLE;
            titleColumn.getColumn().setText(TITLE_TITLE);
            titleColumn.getColumn().setWidth(savedWidth(tree, COLUMN_TITLE));
            titleColumn.getColumn().setMoveable(false);
            titleColumn.getColumn().setToolTipText(TooltipText.wrap(tree,
                TITLE_TITLE + ": эффективный заголовок элемента — тот, который увидит" //$NON-NLS-1$
                    + " пользователь. Собственный заголовок показан обычным цветом," //$NON-NLS-1$
                    + " взятый у реквизита формы, команды или поля метаданных — серым." //$NON-NLS-1$
                    + " Слева — эффективная иконка: своя картинка элемента или, у кнопки," //$NON-NLS-1$
                    + " картинка команды формы." //$NON-NLS-1$
                    + " Двойной клик переходит к месту, где заголовок задан." //$NON-NLS-1$
                    + Global.pluginSignForTooltip()));
            titleColumn.setLabelProvider(new TitleLabelProvider(page, tree));

            addColumn(viewer, TITLE_HANDLERS, ICON_HANDLERS, COLUMN_HANDLERS, SWT.RIGHT,
                TITLE_HANDLERS + ": число непустых обработчиков событий элемента." //$NON-NLS-1$
                    + " Двойной клик активирует поле первого обработчика в панели «Свойства»." //$NON-NLS-1$
                    + Global.pluginSignForTooltip())
                        .setLabelProvider(new CountLabelProvider(element -> handlerCount(page, element)));

            addColumn(viewer, TITLE_APPEARANCE, ICON_APPEARANCE, COLUMN_APPEARANCE, SWT.RIGHT,
                TITLE_APPEARANCE + ": число элементов условного оформления формы," //$NON-NLS-1$
                    + " у которых элемент указан в «Оформляемых полях»." //$NON-NLS-1$
                    + " Двойной клик активирует их список на странице «Условное оформление»." //$NON-NLS-1$
                    + Global.pluginSignForTooltip())
                        .setLabelProvider(new CountLabelProvider(element -> appearanceCount(page, element)));

            addColumn(viewer, TITLE_INVISIBLE, ICON_INVISIBLE, COLUMN_INVISIBLE, SWT.CENTER,
                TITLE_INVISIBLE + ": галочка, если у самого элемента или у любой родительской" //$NON-NLS-1$
                    + " группы снят флажок «Видимость»." //$NON-NLS-1$
                    + " Унаследованное значение — серой галочкой." //$NON-NLS-1$
                    + " Звёздочка — видимость включена, но элемент виден не всем: нестандартное" //$NON-NLS-1$
                    + " «Использование» его команды, «Просмотр» его реквизита формы или" //$NON-NLS-1$
                    + " «Пользовательская видимость» самого элемента." //$NON-NLS-1$
                    + " Двойной клик переходит к элементу или объекту формы, от которого" //$NON-NLS-1$
                    + " значение получено, и активирует само это свойство." //$NON-NLS-1$
                    + Global.pluginSignForTooltip())
                        .setLabelProvider(new FlagLabelProvider(ItemsTree::invisibilitySource,
                            ItemsTree::visibilityRestriction));

            addColumn(viewer, TITLE_READ_ONLY, ICON_READ_ONLY, COLUMN_READ_ONLY, SWT.CENTER,
                TITLE_READ_ONLY + ": галочка, если «ТолькоПросмотр» установлен у самого элемента" //$NON-NLS-1$
                    + " или у любой родительской группы." //$NON-NLS-1$
                    + " Унаследованное значение — серой галочкой." //$NON-NLS-1$
                    + " Звёздочка — «ТолькоПросмотр» не установлен, но редактировать может не" //$NON-NLS-1$
                    + " каждый: у реквизита формы нестандартное «Редактирование»." //$NON-NLS-1$
                    + " Двойной клик переходит к элементу или реквизиту, от которого значение" //$NON-NLS-1$
                    + " получено, и активирует само это свойство." //$NON-NLS-1$
                    + Global.pluginSignForTooltip())
                        .setLabelProvider(new FlagLabelProvider(ItemsTree::readOnlySource,
                            ItemsTree::readOnlyRestriction));

            addColumn(viewer, TITLE_HEIGHT, ICON_HEIGHT, COLUMN_HEIGHT, SWT.RIGHT,
                sizeTooltip(TITLE_HEIGHT, TITLE_HEIGHT))
                    .setLabelProvider(
                        new CountLabelProvider(element -> sizeValue(element, HEIGHT_FEATURE)));

            addColumn(viewer, TITLE_WIDTH, ICON_WIDTH, COLUMN_WIDTH, SWT.RIGHT,
                sizeTooltip(TITLE_WIDTH, TITLE_WIDTH))
                    .setLabelProvider(
                        new CountLabelProvider(element -> sizeValue(element, WIDTH_FEATURE)));

            tree.addListener(SWT.Paint, event -> refreshVisibleRows(viewer, tree));
            hookGroupDirectionChanges(page, viewer, tree);
            hookTitleChanges(page, viewer, tree);
            tree.addListener(SWT.MouseDoubleClick, event -> onDoubleClick(page, viewer, tree, event));
            tree.addListener(SWT.Dispose, event -> saveWidths(tree));
            // Ширины — общий механизм плагина: колонки занимают всю клиентскую область и
            // переживают ресайз панели (issue #273). Добавленные колонки из перераспределения
            // исключены: их ширину задаёт пользователь и она запоминается, а весь свободный
            // остаток забирает колонка «Элемент». «Заголовок» в авто-заполнении не участвует (его
            // ширина запоминается), но при перетаскивании границы «Элемента» влево получает освободившееся
            // место — иначе справа остаётся пустая полоса.
            ColumnAutoFit.install(tree, null, index -> index != COLUMN_NAME, index -> index == COLUMN_TITLE);
            applyDefaultNameWidth(tree);
            // Клик по ячейке добавленных колонок штатное дерево не считает выбором строки:
            // оно создано без SWT.FULL_SELECTION.
            FormTreeInteraction interaction = FormTreeInteraction.install(tree, viewer);
            // Пункт «Вывести список» в подменю «Комфорт» и Ctrl+C. В первой колонке («Элемент»)
            // Ctrl+C оставляем штатным — это копирование элемента формы; в добавленных плагином
            // колонках копируем текст активной ячейки (см. copyActiveCellText).
            CopyCommandSupport.wireCopyOverride(tree, () -> copyActiveCellText(tree, interaction));
            ColumnVisibilityMenu visibility = ColumnVisibilityMenu.forTree(tree, "FormItems") //$NON-NLS-1$
                .refreshOnShow(() -> viewer.refresh());
            String[] labels = { TITLE_TITLE, TITLE_HANDLERS, TITLE_APPEARANCE,
                TITLE_INVISIBLE, TITLE_READ_ONLY, TITLE_HEIGHT, TITLE_WIDTH };
            for (int index = COLUMN_TITLE; index <= COLUMN_LAST; index++)
                visibility.add(tree.getColumn(index), WIDTH_KEYS[index], labels[index - COLUMN_TITLE]);
            viewer.refresh();
        }

        /**
         * Ctrl+C в дереве элементов формы: в колонке «Элемент» ({@link #COLUMN_NAME}) отдаём
         * штатному обработчику (копирование элемента формы) — возвращаем {@code false}. В любой
         * добавленной плагином колонке кладём в буфер текст активной ячейки текущей строки.
         *
         * @return {@code true}, если текст ячейки скопирован нами
         */
        private static boolean copyActiveCellText(Tree tree, FormTreeInteraction interaction)
        {
            if (tree == null || tree.isDisposed() || interaction == null)
                return false;
            int column = interaction.activeColumn();
            if (column <= COLUMN_NAME || column >= tree.getColumnCount())
                return false;
            TreeItem[] selection = tree.getSelection();
            if (selection.length == 0 || selection[0].isDisposed())
                return false;
            String text = selection[0].getText(column);
            if (text == null || text.isEmpty())
                return false;
            Clipboard clipboard = new Clipboard(tree.getDisplay());
            try
            {
                clipboard.setContents(new Object[] {text}, new Transfer[] {TextTransfer.getInstance()});
            }
            finally
            {
                clipboard.dispose();
            }
            return true;
        }

        /**
         * Добавленная колонка: в шапке только значок — на подпись места нет, а полное название
         * начинает подсказку. Если значок не нашёлся, остаётся текст заголовка.
         */
        private static TreeViewerColumn addColumn(TreeViewer viewer, String title, String[] icon,
            int index, int style, String tooltip)
        {
            TreeViewerColumn column = new TreeViewerColumn(viewer, style);
            Image image = headerIcon(viewer.getTree().getDisplay(), icon);
            column.getColumn().setText(image != null ? "" : title); //$NON-NLS-1$
            column.getColumn().setImage(image);
            column.getColumn().setWidth(savedWidth(viewer.getTree(), index));
            column.getColumn().setToolTipText(TooltipText.wrap(viewer.getTree(), tooltip));
            column.getColumn().setMoveable(false);
            return column;
        }

        /**
         * Значок шапки из бандла EDT: {@code icon[0]} — Bundle-SymbolicName, {@code icon[1]} — путь
         * внутри бандла. Один значок на {@link Display}, освобождается вместе с ним.
         */
        private static Image headerIcon(Display display, String[] icon)
        {
            String key = "tormozit.formItemsTree.icon." + icon[1]; //$NON-NLS-1$
            if (display.getData(key) instanceof Image cached && !cached.isDisposed())
                return cached;
            Bundle bundle = Platform.getBundle(icon[0]);
            URL url = bundle != null ? bundle.getEntry(icon[1]) : null;
            Image image = url != null ? ImageDescriptor.createFromURL(url).createImage(false, display) : null;
            if (image == null)
                return null;
            display.setData(key, image);
            display.disposeExec(() -> {
                if (!image.isDisposed())
                    image.dispose();
            });
            return image;
        }

        /**
         * Пункт «Развернуть все» в подменю «Комфорт» контекстного меню дерева элементов —
         * дубль одноимённой глобальной команды (см. {@link #installExpandCollapseHandlers}):
         * из меню он ближе, чем из главного меню или горячей клавиши.
         *
         * <p>Пункт добавляется на показ подменю и снимается на его скрытие — как это делает
         * {@link TreeCollapseOthers}: подменю одно на все деревья, и владелец у него каждый раз
         * свой. Порядок пунктов держит {@link ComfortSubmenuHelper#createSortedMenuItem}.
         */
        static void ensureExpandAllItem(Menu comfortSub)
        {
            if (comfortSub == null || comfortSub.isDisposed()
                || Boolean.TRUE.equals(comfortSub.getData(KEY_EXPAND_ITEM)))
                return;
            comfortSub.setData(KEY_EXPAND_ITEM, Boolean.TRUE);
            MenuAdapter listener = new MenuAdapter()
            {
                private final List<MenuItem> added = new ArrayList<>(1);

                @Override
                public void menuShown(MenuEvent e)
                {
                    Tree tree = TreeCollapseOthers.resolveOwnerTree(comfortSub);
                    if (tree == null || tree.getData(KEY_HOOKED) == null)
                        return;
                    MenuItem item = ComfortSubmenuHelper.createSortedMenuItem(comfortSub, SWT.PUSH,
                        EXPAND_ALL_TEXT);
                    ComfortSubmenuHelper.setMenuItemTooltip(item,
                        "Развернуть все ветки дерева элементов формы"); //$NON-NLS-1$
                    item.addListener(SWT.Selection,
                        ev -> expandAll(TreeCollapseOthers.resolveOwnerTree(comfortSub)));
                    added.add(item);
                }

                @Override
                public void menuHidden(MenuEvent e)
                {
                    List<MenuItem> snapshot = new ArrayList<>(added);
                    added.clear();
                    comfortSub.getDisplay().asyncExec(() -> {
                        for (MenuItem item : snapshot)
                        {
                            if (!item.isDisposed())
                                item.dispose();
                        }
                    });
                }
            };
            comfortSub.addMenuListener(listener);
            comfortSub.addDisposeListener(ev -> {
                if (!comfortSub.isDisposed())
                    comfortSub.removeMenuListener(listener);
            });
        }

        private static void expandAll(Tree tree)
        {
            if (tree == null || tree.isDisposed())
                return;
            if (tree.getData(KEY_VIEWER) instanceof TreeViewer viewer
                && !viewer.getControl().isDisposed())
                viewer.expandAll();
        }

        /**
         * Глобальные команды «Развернуть все» / «Свернуть все» для дерева элементов.
         *
         * <p>Штатно редактор формы обработчиков этих команд не даёт: команда есть, но выполнять её
         * некому, и в дереве элементов она ничего не делала. Обработчики включены только пока ввод
         * в этом дереве — иначе они перехватывали бы команду у дерева реквизитов и прочих списков
         * редактора.
         */
        private static void installExpandCollapseHandlers(FormEditorPage page, TreeViewer viewer,
            Tree tree)
        {
            IWorkbenchPartSite site = page != null ? page.getSite() : null;
            IHandlerService handlers = site != null ? site.getService(IHandlerService.class) : null;
            if (handlers == null)
                return;
            handlers.activateHandler(ExpandAllHandler.COMMAND_ID,
                new TreeExpansionHandler(tree, () -> viewer.expandAll()));
            handlers.activateHandler(CollapseAllHandler.COMMAND_ID,
                new TreeExpansionHandler(tree, () -> viewer.collapseAll()));
        }

        /** Обработчик команды разворота/сворачивания, активный только при вводе в своём дереве. */
        private static final class TreeExpansionHandler
            extends AbstractHandler
        {
            private final Tree tree;

            private final Runnable action;

            TreeExpansionHandler(Tree tree, Runnable action)
            {
                this.tree = tree;
                this.action = action;
            }

            @Override
            public boolean isEnabled()
            {
                return !tree.isDisposed() && tree.isFocusControl();
            }

            @Override
            public Object execute(ExecutionEvent event)
            {
                if (isEnabled())
                    action.run();
                return null;
            }
        }

        // -------------------------------------------------------------------
        // Фильтр по подстроке
        // -------------------------------------------------------------------

        /**
         * Поле фильтра — в одной полосе с тулбаром дерева элементов.
         *
         * <p>Штатно тулбар и композит дерева — соседи в теле вкладки (GridLayout в одну колонку),
         * поэтому полоса собирается так: новый композит на две колонки встаёт на место тулбара,
         * сам тулбар переносится в него, рядом — поле фильтра. Ширина поля compact
         * ({@link FilterInputBox#MAX_WIDTH}), история запросов переживает закрытие редактора
         * ({@link FilterInputBox.Scope#FORM_ITEMS}).
         */
        private static void installFilter(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            Composite treeHost = tree.getParent();
            Composite body = treeHost != null ? treeHost.getParent() : null;
            ToolBar toolBar = body != null ? findToolBar(body) : null;
            if (toolBar == null)
                return;
            Composite bar = new Composite(body, SWT.NONE);
            GridDataFactory.fillDefaults().grab(true, false).applyTo(bar);
            toolBar.setParent(bar);
            FilterInputBox[] filter = new FilterInputBox[1];
            filter[0] = FilterInputBox.forFormItems(bar,
                () -> applyFilter(page, viewer, tree, filter[0].getText()));
            // Стрелки, PgUp/PgDn и Enter из поля фильтра ведут по дереву, не выводя ввод из поля.
            FilterInputBoxListNavigation.installTreeNavigation(filter[0].widget(), tree);
            bar.setLayout(new FilterBarLayout(toolBar, filter[0].widget()));
            bar.moveAbove(treeHost);
            body.layout(true, true);
        }

        /**
         * Раскладка полосы «тулбар + поле фильтра».
         *
         * <p>Своя, а не {@link org.eclipse.swt.layout.GridLayout}, из-за минимальной ширины:
         * компактному полю задаётся фиксированная подсказка ширины, а колонка GridLayout с такой
         * подсказкой не сужается никогда — панель переставала уменьшаться раньше, чем поле хоть
         * немного сужалось. Здесь предпочтительная ширина полосы — «тулбар + минимум поля», а само
         * поле занимает остаток, но не шире {@link FilterInputBox#MAX_WIDTH}.
         */
        private static final class FilterBarLayout
            extends Layout
        {
            private static final int SPACING = 4;

            private final ToolBar toolBar;

            private final Control filter;

            FilterBarLayout(ToolBar toolBar, Control filter)
            {
                this.toolBar = toolBar;
                this.filter = filter;
            }

            @Override
            protected Point computeSize(Composite composite, int widthHint, int heightHint, boolean flush)
            {
                Point tool = toolBar.computeSize(SWT.DEFAULT, SWT.DEFAULT, flush);
                Point field = filter.computeSize(SWT.DEFAULT, SWT.DEFAULT, flush);
                int width = tool.x + SPACING + MIN_FILTER_WIDTH;
                int height = Math.max(tool.y, field.y);
                return new Point(widthHint == SWT.DEFAULT ? width : widthHint,
                    heightHint == SWT.DEFAULT ? height : heightHint);
            }

            @Override
            protected void layout(Composite composite, boolean flush)
            {
                Rectangle area = composite.getClientArea();
                Point tool = toolBar.computeSize(SWT.DEFAULT, SWT.DEFAULT, flush);
                Point field = filter.computeSize(SWT.DEFAULT, SWT.DEFAULT, flush);
                int toolWidth = Math.min(tool.x, area.width);
                toolBar.setBounds(area.x, area.y + Math.max(0, (area.height - tool.y) / 2),
                    toolWidth, tool.y);
                int left = area.x + toolWidth + SPACING;
                int available = area.x + area.width - left;
                int width = Math.max(0, Math.min(FilterInputBox.MAX_WIDTH, available));
                filter.setBounds(left, area.y + Math.max(0, (area.height - field.y) / 2), width,
                    field.y);
            }
        }

        /** Тулбар дерева элементов — прямой потомок тела вкладки. */
        private static ToolBar findToolBar(Composite body)
        {
            for (Control child : body.getChildren())
            {
                if (child instanceof ToolBar toolBar && !toolBar.isDisposed())
                    return toolBar;
            }
            return null;
        }

        private static SmartMatcher matcherOf(Tree tree)
        {
            return tree != null && !tree.isDisposed()
                && tree.getData(KEY_MATCHER) instanceof SmartMatcher matcher ? matcher : null;
        }

        private static void applyFilter(FormEditorPage page, TreeViewer viewer, Tree tree, String pattern)
        {
            if (tree.isDisposed() || viewer.getControl().isDisposed())
                return;
            SmartMatcher matcher = new SmartMatcher(pattern != null ? pattern : ""); //$NON-NLS-1$
            InheritedTitles.filterChanged(page);
            tree.setData(KEY_MATCHER, matcher);
            for (ViewerFilter existing : viewer.getFilters())
            {
                if (existing instanceof ItemsFilter)
                    viewer.removeFilter(existing);
            }
            if (!matcher.isEmpty)
                viewer.addFilter(new ItemsFilter(page, matcher));
            viewer.refresh();
            // Дерево разворачивается и при отборе, и при его сбросе: свёрнутое дерево после
            // сброса прятало бы строку, которую пользователь только что нашёл фильтром.
            viewer.expandAll();
            if (!matcher.isEmpty)
            {
                // После отбора текущая строка могла уйти из списка — иначе стрелки из поля
                // фильтра вели бы по невидимому выделению.
                FilterInputBoxListNavigation.selectFirstRowIfSelectionLost(tree);
            }
            else
            {
                // После сброса отбора выделенная строка может оказаться вне видимой области.
                tree.showSelection();
            }
        }

        /** Дополнение уже показанного результата после фоновой загрузки заголовков. */
        private static void refreshFilterResults(TreeViewer viewer, Tree tree)
        {
            if (tree.isDisposed() || !tree.isVisible())
                return;
            ISelection selection = viewer.getSelection();
            Object top = tree.getTopItem() != null ? tree.getTopItem().getData() : null;
            viewer.refresh();
            viewer.expandAll();
            if (!selection.isEmpty())
                viewer.setSelection(selection, true);
            FilterInputBoxListNavigation.selectFirstRowIfSelectionLost(tree);
            for (TreeItem row : updateRows(tree))
                if (Objects.equals(top, row.getData()))
                {
                    tree.setTopItem(row);
                    break;
                }
        }

        /**
         * Отбор строк дерева: многословный фильтр применяется к КАЖДОЙ строке отдельно (плоское
         * совпадение), а строка остаётся видимой ещё и тогда, когда совпал кто-то из её потомков —
         * иначе найденный вложенный элемент негде было бы показать.
         *
         * <p>Строка ищется не только по имени, но и по своему эффективному заголовку и подсказке —
         * как навигатор ищет по синониму и комментарию; что именно совпало, показывает серая
         * декорация справа от имени (см. {@link NameLabelProvider}).
         */
        private static final class ItemsFilter
            extends ViewerFilter
        {
            private final FormEditorPage page;

            private final SmartMatcher matcher;

            ItemsFilter(FormEditorPage page, SmartMatcher matcher)
            {
                this.page = page;
                this.matcher = matcher;
            }

            @Override
            public boolean select(Viewer viewer, Object parentElement, Object element)
            {
                return matches(viewer, element, 0);
            }

            private boolean matches(Viewer viewer, Object element, int depth)
            {
                if (element == null || depth > 32)
                    return false;
                if (matcher.matches(searchText(page, element)))
                    return true;
                if (!(viewer instanceof TreeViewer treeViewer)
                    || !(treeViewer.getContentProvider() instanceof ITreeContentProvider content))
                    return false;
                for (Object child : content.getChildren(element))
                {
                    if (matches(viewer, child, depth + 1))
                        return true;
                }
                return false;
            }
        }

        /** Текст строки: имя элемента формы, у корня — подпись «Форма». */
        private static String elementName(Object element)
        {
            FormItem item = domainItem(element);
            if (item != null && item.getName() != null)
                return item.getName();
            Object name = Global.invoke(element, "getName"); //$NON-NLS-1$
            return name instanceof String text ? text : ""; //$NON-NLS-1$
        }

        /** Всё, по чему ищет фильтр в одной строке: имя, эффективный заголовок, подсказка. */
        private static String searchText(FormEditorPage page, Object element)
        {
            StringBuilder sb = new StringBuilder(elementName(element));
            for (String hidden : hiddenTexts(page, element))
                sb.append(' ').append(hidden);
            return sb.toString();
        }

        /**
         * Свойства строки, кроме имени, по которым тоже идёт отбор. Из них же собирается серая
         * декорация с найденным фрагментом.
         */
        private static List<String> hiddenTexts(FormEditorPage page, Object element)
        {
            FormItem item = domainItem(element);
            if (item == null)
                return List.of();
            List<String> texts = new ArrayList<>(2);
            EffectiveTitle.Info info = EffectiveTitle.of(page, item);
            if (info != null && !info.text.isEmpty())
                texts.add(info.text);
            String tooltip = EffectiveTitle.tooltipText(page, item, info);
            if (tooltip != null && !texts.contains(tooltip))
                texts.add(tooltip);
            return texts;
        }

        // -------------------------------------------------------------------
        // Ширины колонок
        // -------------------------------------------------------------------

        private static IDialogSettings widthSettings()
        {
            IDialogSettings top = Activator.getDefault().getDialogSettings();
            IDialogSettings section = top.getSection(SETTINGS_SECTION);
            return section != null ? section : top.addNewSection(SETTINGS_SECTION);
        }

        private static int savedWidth(Tree tree, int index)
        {
            String key = WIDTH_KEYS[index];
            int fallback = index == COLUMN_TITLE ? WIDTH_TITLE_START : minimalColumnWidth(tree);
            return FormTableColumnState.readWidth(widthSettings(), key, fallback, MIN_WIDTH);
        }

        /**
         * Ширины по умолчанию, пока пользователь свою не выставлял: «Элемент» занимает 2/3 клиентской
         * области, остаток после добавленных значковых колонок — «Заголовок». Один раз, по первой
         * известной ширине дерева (при создании колонок она ещё нулевая).
         */
        private static void applyDefaultNameWidth(Tree tree)
        {
            if (widthSettings().get(WIDTH_KEYS[COLUMN_TITLE]) != null)
                return;
            Listener[] once = new Listener[1];
            once[0] = event ->
            {
                if (tree.isDisposed())
                    return;
                int client = tree.getClientArea().width;
                if (client <= 0 || tree.getColumnCount() <= COLUMN_LAST)
                    return;
                tree.removeListener(SWT.Resize, once[0]);
                tree.removeListener(SWT.Paint, once[0]);
                int nameWidth = client * 2 / 3;
                int others = 0;
                for (int index = COLUMN_HANDLERS; index <= COLUMN_LAST; index++)
                    others += tree.getColumn(index).getWidth();
                int titleWidth = Math.max(MIN_WIDTH, client - nameWidth - others);
                tree.getColumn(COLUMN_NAME).setWidth(client - titleWidth - others);
                if (!ColumnVisibilityMenu.isHidden(tree.getColumn(COLUMN_TITLE)))
                    tree.getColumn(COLUMN_TITLE).setWidth(titleWidth);
            };
            tree.addListener(SWT.Resize, once[0]);
            tree.addListener(SWT.Paint, once[0]);
        }

        /** Ширина под три символа текущего шрифта дерева, но не уже значка в шапке. */
        private static int minimalColumnWidth(Tree tree)
        {
            GC gc = new GC(tree);
            try
            {
                gc.setFont(tree.getFont());
                int textWidth = gc.textExtent(WIDTH_SAMPLE).x + CELL_PADDING_PX;
                return Math.max(textWidth, ColumnWidthFit.headerIconColumnWidth());
            }
            finally
            {
                gc.dispose();
            }
        }

        /**
         * Ширины запоминаются при закрытии редактора — следующий открытый получит их же.
         * Подгонка ширин добавленные колонки не трогает, поэтому сохраняется именно то, что
         * выставил пользователь.
         */
        private static void saveWidths(Tree tree)
        {
            if (tree == null || tree.getColumnCount() <= COLUMN_LAST)
                return;
            IDialogSettings settings = widthSettings();
            for (int index = COLUMN_TITLE; index <= COLUMN_LAST; index++)
            {
                int width = ColumnVisibilityMenu.savedWidth(tree.getColumn(index));
                if (width >= MIN_WIDTH)
                    settings.put(WIDTH_KEYS[index], width);
            }
        }

        // -------------------------------------------------------------------
        // Актуальность значений
        // -------------------------------------------------------------------

        private static void refreshVisibleRows(TreeViewer viewer, Tree tree)
        {
            if (tree.isDisposed() || !tree.isVisible() || tree.getColumnCount() <= COLUMN_LAST)
                return;
            long now = System.currentTimeMillis();
            if (tree.getData(KEY_REFRESH_STAMP) instanceof Long last
                && now - last.longValue() < REFRESH_INTERVAL_MS)
                return;
            tree.setData(KEY_REFRESH_STAMP, Long.valueOf(now));

            List<TreeItem> stale = new ArrayList<>();
            for (TreeItem row : updateRows(tree))
            {
                if (row.getData() != null && isStale(viewer, row))
                    stale.add(row);
            }
            if (stale.isEmpty())
                return;
            tree.getDisplay().asyncExec(() -> {
                if (tree.isDisposed() || !tree.isVisible())
                    return;
                Set<TreeItem> visible = new HashSet<>(updateRows(tree));
                for (TreeItem row : stale)
                    if (visible.contains(row))
                        DecorationRelay.updateItem(viewer, row);
            });
        }

        /**
         * Строки области обновления: экран плюс по одному экрану сверху и снизу.
         * Обход идёт по уже раскрытым строкам, без поиска элементов по всему дереву.
         *
         * <p>Раньше строки искались хиттестом по каждой координате Y, а он при промахе (клик по
         * отступу первой колонки) обходит ВСЁ дерево. На прокрутке это давало полный обход дерева
         * на каждую видимую строку — отрисовка заметно проседала.
         */
        private static List<TreeItem> updateRows(Tree tree)
        {
            List<TreeItem> rows = new ArrayList<>();
            if (tree.isDisposed() || !tree.isVisible())
                return rows;
            int height = Math.max(tree.getItemHeight(), 1);
            int screenRows = (tree.getClientArea().height + height - 1) / height + 1;
            Rectangle area = updateArea(tree);
            TreeItem first = tree.getTopItem();
            if (first == null)
                return rows;
            for (int i = 0; i < screenRows; i++)
            {
                TreeItem previous = previousVisibleRow(first);
                if (previous == null)
                    break;
                first = previous;
            }
            int scanned = 0;
            int limit = screenRows * 3 + 2;
            for (TreeItem row = first; row != null && scanned++ < limit;
                row = nextVisibleRow(row))
            {
                if (row.isDisposed())
                    continue;
                Rectangle bounds = row.getBounds(0);
                if (bounds.y >= area.y + area.height)
                    break;
                if (bounds.height > 0 && bounds.y + bounds.height > area.y)
                    rows.add(row);
            }
            return rows;
        }

        private static Rectangle updateArea(Tree tree)
        {
            Rectangle area = tree.getClientArea();
            return new Rectangle(area.x, area.y - area.height, area.width, area.height * 3);
        }

        /** Предыдущая раскрытая строка: последний раскрытый потомок соседа либо родитель. */
        private static TreeItem previousVisibleRow(TreeItem row)
        {
            TreeItem parent = row.getParentItem();
            TreeItem[] siblings = parent != null ? parent.getItems() : row.getParent().getItems();
            for (int i = 0; i < siblings.length; i++)
                if (siblings[i] == row)
                {
                    if (i == 0)
                        return parent;
                    TreeItem previous = siblings[i - 1];
                    while (previous.getExpanded() && previous.getItemCount() > 0)
                        previous = previous.getItem(previous.getItemCount() - 1);
                    return previous;
                }
            return null;
        }

        /** Следующая строка в порядке показа: первый развёрнутый потомок, иначе следующий сосед. */
        private static TreeItem nextVisibleRow(TreeItem row)
        {
            if (row.getExpanded() && row.getItemCount() > 0)
                return row.getItem(0);
            for (TreeItem current = row; current != null; current = current.getParentItem())
            {
                TreeItem parent = current.getParentItem();
                TreeItem[] siblings = parent != null ? parent.getItems() : current.getParent().getItems();
                for (int i = 0; i < siblings.length - 1; i++)
                {
                    if (siblings[i] == current)
                        return siblings[i + 1];
                }
            }
            return null;
        }

        /** EDT обновляет предпросмотр при смене группировки, поэтому строки обновляем отдельно. */
        private static void hookGroupDirectionChanges(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            IBmModel model = page.getBmModel();
            if (model == null)
                return;
            Display display = tree.getDisplay();
            IBmAsyncEventListener listener = event -> {
                boolean groupingChanged = event.getChangeEvents() != null
                    && event.getChangeEvents().values().stream().anyMatch(change ->
                        change.getFeatures().contains(FormPackage.Literals.USUAL_GROUP_EXT_INFO__GROUP));
                Global.tempLog("form-group-direction", "BM groupingChanged=" + groupingChanged); //$NON-NLS-1$ //$NON-NLS-2$
                if (groupingChanged)
                    display.asyncExec(() -> {
                        if (tree.isDisposed())
                            return;
                        for (TreeItem row : updateRows(tree))
                            if (isGroupSuffixStale(row, row.getData()))
                                DecorationRelay.updateItem(viewer, row);
                    });
            };
            model.addAsyncEventListener(listener,
                BmEventFilter.eClassChangeFilter(FormPackage.Literals.USUAL_GROUP_EXT_INFO));
            tree.addListener(SWT.Dispose, event -> model.removeAsyncEventListener(listener));
        }

        private static boolean isGroupSuffixStale(TreeItem row, Object element)
        {
            return !Objects.equals(row.getData(KEY_GROUP_SUFFIX), groupSuffix(domainItem(element)));
        }

        /** Обновление после правки свойства, даже если EDT перерисовала только предпросмотр. */
        private static void hookTitleChanges(FormEditorPage page, TreeViewer viewer, Tree tree)
        {
            IBmModel model = page.getBmModel();
            if (model == null)
                return;
            Display display = tree.getDisplay();
            IBmAsyncEventListener listener = event -> {
                boolean titleChanged = event.getChangeEvents() != null
                    && event.getChangeEvents().values().stream().anyMatch(change -> {
                        var features = change.getFeatures();
                        // Добавление и удаление перевода меняют список, правка текста меняет его запись.
                        if (features.contains(FormPackage.Literals.TITLED__TITLE))
                            return true;
                        if (!features.contains(McorePackage.Literals.LOCAL_STRING_MAP_ENTRY__VALUE)
                            && !features.contains(McorePackage.Literals.LOCAL_STRING_MAP_ENTRY__KEY))
                            return false;
                        EObject entry = change.getObject();
                        return entry != null && entry.eContainingFeature() == FormPackage.Literals.TITLED__TITLE;
                    });
                if (!titleChanged)
                    return;
                display.asyncExec(() -> {
                    if (tree.isDisposed() || InheritedTitles.refreshTitleFilter(InheritedTitles.STATES.get(page)))
                        return;
                    if (viewer.getLabelProvider(COLUMN_TITLE) instanceof TitleLabelProvider titleProvider
                        && !ColumnVisibilityMenu.isHidden(tree.getColumn(COLUMN_TITLE)))
                        for (TreeItem row : updateRows(tree))
                            if (titleProvider.isTextStale(row))
                                DecorationRelay.updateItem(viewer, row);
                });
            };
            model.addAsyncEventListener(listener, BmEventFilter.changeFilter());
            tree.addListener(SWT.Dispose, event -> model.removeAsyncEventListener(listener));
        }

        /** Текст колонки на экране разошёлся с текущим значением модели. */
        private static boolean isStale(TreeViewer viewer, TreeItem row)
        {
            Object element = row.getData();
            if (isGroupSuffixStale(row, element))
                return true;
            for (int column = COLUMN_TITLE; column <= COLUMN_LAST; column++)
            {
                if (ColumnVisibilityMenu.isHidden(viewer.getTree().getColumn(column)))
                    continue;
                // «Заголовок» рисуется своим стилевым провайдером — у него текст и иконка отдельно.
                if (viewer.getLabelProvider(column) instanceof TitleLabelProvider titleProvider)
                {
                    if (titleProvider.isTextStale(row))
                        return true;
                    if (titleProvider.getImage(element) != row.getImage(column))
                        return true;
                    continue;
                }
                if (!(viewer.getLabelProvider(column) instanceof ColumnLabelProvider labelProvider))
                    continue;
                String text = labelProvider.getText(element);
                if (!(text == null ? "" : text).equals(row.getText(column))) //$NON-NLS-1$
                    return true;
                // У колонок-флажков значение — не текст, а значок: сверяем и его.
                if (labelProvider.getImage(element) != row.getImage(column))
                    return true;
            }
            return false;
        }

        // -------------------------------------------------------------------
        // Значения колонок
        // -------------------------------------------------------------------

        /** Элемент формы строки дерева; узлы дерева — {@link Item} модели соответствия. */
        static FormItem domainItem(Object element)
        {
            if (element instanceof Item mappingItem)
            {
                Object domain = mappingItem.getDomain();
                if (domain instanceof FormItem formItem && !formItem.eIsProxy())
                    return formItem;
            }
            return null;
        }

        /**
         * Суффикс с направлением обычной группы или с названием специального вида группы.
         *
         * <p>Название вида берётся из локализации самой EDT
         * ({@code localization/FeatureNames*.properties}, ключ вида
         * {@code ManagedFormGroupType|Popup}) — тем же путём, каким его показывает поле «Вид»
         * панели «Свойства». Свои варианты названий не сочиняются: они разошлись бы с EDT.
         */
        private static String groupSuffix(FormItem item)
        {
            if (!(item instanceof FormGroup group))
                return null;
            ManagedFormGroupType type = group.getType();
            if (type == ManagedFormGroupType.USUAL_GROUP)
                return groupDirection(group);
            if (type == null || type == ManagedFormGroupType.BUTTON_GROUP
                || type == ManagedFormGroupType.COLUMN_GROUP)
                return null;
            EEnumLiteral literal =
                FormPackage.Literals.MANAGED_FORM_GROUP_TYPE.getEEnumLiteral(type.getValue());
            if (literal == null)
                return type.getLiteral();
            String name = GROUP_KIND_NAMES.getString(literal);
            return name != null && !name.isBlank() ? name : literal.getName();
        }

        private static String groupDirection(FormGroup group)
        {
            if (!(group.getExtInfo() instanceof UsualGroupExtInfo info))
                return null;
            FormChildrenGroup grouping = info.getGroup();
            if (grouping == null)
                return null;
            return switch (grouping)
            {
                case VERTICAL -> "Верт"; //$NON-NLS-1$
                case HORIZONTAL, ALWAYS_HORIZONTAL -> "Гориз"; //$NON-NLS-1$
                case HORIZONTAL_IF_POSSIBLE -> "Гориз*"; //$NON-NLS-1$
                default -> null;
            };
        }

        /** Число непустых обработчиков строки дерева; у корня — обработчики самой формы. */
        private static int handlerCount(FormEditorPage page, Object element)
        {
            int count = 0;
            for (EventHandler handler : handlers(handlerOwner(page, element)))
                if (isFilled(handler))
                    count++;
            return count;
        }

        private static EventHandler firstHandler(FormEditorPage page, Object element)
        {
            for (EventHandler handler : handlers(handlerOwner(page, element)))
                if (isFilled(handler))
                    return handler;
            return null;
        }

        /** Владелец обработчиков строки: элемент формы, а у корня — сама форма. */
        private static EObject handlerOwner(FormEditorPage page, Object element)
        {
            FormItem item = domainItem(element);
            if (item != null)
                return item;
            try
            {
                return isFormRoot(element) && page != null ? page.getModel() : null;
            }
            catch (RuntimeException e)
            {
                return null;
            }
        }

        /**
         * Обработчики объекта. Их два места: сам объект и его {@code extInfo} — у поля ввода
         * «ПриИзменении» лежит именно в {@code extInfo} ({@code FieldExtInfo}, {@code FormExtInfo}
         * и {@code TableExtInfo} тоже {@code EventHandlerContainer}), поэтому колонка, смотревшая
         * только на сам объект, всегда была пустой.
         */
        private static List<EventHandler> handlers(EObject owner)
        {
            if (owner == null)
                return Collections.emptyList();
            List<EventHandler> handlers = new ArrayList<>();
            addHandlers(owner, handlers);
            addHandlers(Global.invoke(owner, "getExtInfo"), handlers); //$NON-NLS-1$
            return handlers;
        }

        private static void addHandlers(Object owner, List<EventHandler> out)
        {
            if (owner instanceof EventHandlerContainer container)
                out.addAll(container.getHandlers());
        }

        private static boolean isFilled(EventHandler handler)
        {
            return handler != null && handler.getName() != null && !handler.getName().isBlank();
        }

        /**
         * Число элементов условного оформления в строке дерева. Считается ровно тем же правилом,
         * которым страница «Условное оформление» отбирает свой список, поэтому число в текущей
         * строке всегда совпадает с числом в заголовке вкладки: у элемента формы — элементы
         * оформления, ссылающиеся на него в «Оформляемых полях», у корня «Форма» — все элементы
         * оформления (на корне отбора нет).
         */
        private static int appearanceCount(FormEditorPage page, Object element)
        {
            FormItem item = domainItem(element);
            if (item != null)
                return appearanceCount(page, item.getName());
            return isFormRoot(element) ? appearanceCount(page, null) : 0;
        }

        /** @param name имя элемента формы; {@code null} — считать все элементы оформления */
        static int appearanceCount(FormEditorPage page, String name)
        {
            DataCompositionConditionalAppearance appearance = conditionalAppearance(page);
            if (appearance == null)
                return 0;
            try
            {
                return countReferences(appearance, name);
            }
            catch (RuntimeException e)
            {
                return 0;
            }
        }

        static int countReferences(DataCompositionConditionalAppearance appearance, String name)
        {
            if (name == null || name.isBlank())
                return appearance.getItems().size();
            int count = 0;
            for (DataCompositionConditionalAppearanceItem entry : appearance.getItems())
            {
                if (entry != null && referencesField(entry, name))
                    count++;
            }
            return count;
        }

        /** Корневой узел дерева — сама форма. */
        private static boolean isFormRoot(Object element)
        {
            return element != null && Global.invoke(element, "getDomain") instanceof Form; //$NON-NLS-1$
        }

        /**
         * Элемент оформления ссылается на элемент формы в «Оформляемых полях».
         *
         * <p>Флажки использования (у самого элемента оформления и у поля) намеренно не
         * проверяются: выключенный элемент оформления никуда из списка не девается, и в дереве
         * его тоже видно. Иначе число в дереве расходилось бы с содержимым страницы.
         */
        static boolean referencesField(DataCompositionConditionalAppearanceItem entry, String name)
        {
            DataCompositionAppearanceFields fields = entry.getSelection();
            if (fields == null)
                return false;
            for (DataCompositionAppearanceField field : fields.getItems())
            {
                if (field == null)
                    continue;
                DataCompositionField value = field.getField();
                if (value != null && name.equals(value.getValue()))
                    return true;
            }
            return false;
        }

        private static DataCompositionConditionalAppearance conditionalAppearance(FormEditorPage page)
        {
            try
            {
                Form form = page != null ? page.getModel() : null;
                return form != null && !form.eIsProxy() ? form.getConditionalAppearance() : null;
            }
            catch (RuntimeException e)
            {
                return null;
            }
        }

        /**
         * Значение свойства «Высота» / «Ширина» элемента.
         *
         * <p>Признак ищется по имени и в двух местах: у самого элемента (так у групп и таблиц) и
         * в его {@code extInfo} (так у полей и декораций — {@code LabelFieldExtInfo},
         * {@code InputFieldExtInfo} и прочие, см. {@code Form.xcore}). Одного класса-владельца у
         * этих свойств нет, поэтому обобщённый поиск, а не приведение к типу.
         *
         * <p>У корневой строки «Форма» доменный объект — не {@code FormItem}, а сама {@code Form};
         * её «Ширина» / «Высота» ({@code Form.xcore}: {@code int width}, {@code int height}) берутся
         * тем же {@link #featureInt} по имени признака.
         */
        private static int sizeValue(Object element, String featureName)
        {
            FormItem item = domainItem(element);
            if (item == null)
            {
                Object domain = element != null ? Global.invoke(element, "getDomain") : null; //$NON-NLS-1$
                return domain instanceof Form form ? featureInt(form, featureName) : 0;
            }
            int own = featureInt(item, featureName);
            if (own != 0)
                return own;
            Object extInfo = Global.invoke(item, "getExtInfo"); //$NON-NLS-1$
            return extInfo instanceof EObject info ? featureInt(info, featureName) : 0;
        }

        private static int featureInt(EObject object, String featureName)
        {
            EStructuralFeature feature =
                object != null ? object.eClass().getEStructuralFeature(featureName) : null;
            Object value = feature != null ? object.eGet(feature) : null;
            return value instanceof Integer size ? size.intValue() : 0;
        }

        /** Подсказка колонок «Высота» и «Ширина» — с действием двойного клика. */
        private static String sizeTooltip(String title, String property)
        {
            return title + ": значение свойства «" + property + "» элемента;" //$NON-NLS-1$ //$NON-NLS-2$
                + " ноль (размер определяется автоматически) не показывается." //$NON-NLS-1$
                + " Двойной клик активирует это свойство в панели «Свойства»." //$NON-NLS-1$
                + Global.pluginSignForTooltip();
        }

        /**
         * Ближайший элемент (сам или родитель), из-за которого элемент невидим.
         *
         * <p>Служебные элементы в расчёте не участвуют вовсе — ни за себя, ни за потомков.
         * Их «Видимость» в модель формы не записывается (сами они лежат не в {@code items}, а в
         * отдельных свойствах — {@code autoCommandBar}, {@code additions}, {@code contextMenu}),
         * а незаписанное булево в модели EDT — это {@code false} (см. {@code Form.xcore}:
         * {@code boolean visible} без значения по умолчанию). Из-за этого «Строка поиска»,
         * «Состояние просмотра», «Управление поиском», автокомандные панели и их кнопки
         * показывались невидимыми, хотя на форме они есть; их видимостью управляют свойства
         * владельца (например «Положение строки поиска» у таблицы), а не собственный флажок.
         */
        private static FormItem invisibilitySource(FormItem item)
        {
            for (EObject current = item; current instanceof FormItem candidate;
                current = current.eContainer())
            {
                if (isServiceItem(candidate))
                    continue;
                if (candidate instanceof Visible visible && !visible.isVisible())
                    return candidate;
            }
            return null;
        }

        /**
         * Служебный элемент: его состав и видимость ведёт платформа, а не свойства самого элемента.
         * Это дополнения таблицы ({@link Addition} — строка поиска, состояние просмотра,
         * управление поиском), автокомандные панели, контекстные меню и панели действий.
         */
        private static boolean isServiceItem(FormItem item)
        {
            if (item instanceof Addition || item instanceof AutoCommandBar
                || item instanceof ContextMenu || item instanceof SelectedItemsActionsPanel
                || item instanceof RowActionsPanel)
                return true;
            if (!(item instanceof FormGroup group))
                return false;
            ManagedFormGroupType type = group.getType();
            return type == ManagedFormGroupType.AUTO_COMMAND_BAR
                || type == ManagedFormGroupType.CONTEXT_MENU
                || type == ManagedFormGroupType.NAVIGATOR
                || type == ManagedFormGroupType.SELECTED_ITEMS_ACTIONS_PANEL
                || type == ManagedFormGroupType.ROW_ACTIONS_PANEL;
        }

        /**
         * Ближайший элемент (сам или родитель) с «ТолькоПросмотр». Свойство объявлено не в общем
         * родителе, а отдельно у групп, полей и таблиц — отсюда вызов по имени.
         */
        private static FormItem readOnlySource(FormItem item)
        {
            for (EObject current = item; current instanceof FormItem candidate;
                current = current.eContainer())
            {
                if (isServiceItem(candidate))
                    continue;
                if (Boolean.TRUE.equals(Global.invoke(candidate, "isReadOnly"))) //$NON-NLS-1$
                    return candidate;
            }
            return null;
        }

        // -------------------------------------------------------------------
        // Ограничения по ролям
        // -------------------------------------------------------------------

        /**
         * Ограничение по ролям: где именно оно задано и каким свойством.
         *
         * @param owner объект, у которого свойство задано — сам элемент формы (у него это
         *        «Пользовательская видимость») либо реквизит или команда формы
         * @param featureName имя признака модели ({@code use} / {@code view} / {@code edit} /
         *        {@code userVisible}) — по нему берётся подпись поля палитры
         */
        private record RoleRestriction(EObject owner, String featureName)
        {
        }

        /**
         * Ограничение, из-за которого элемент с включённой видимостью всё же может не показаться
         * пользователю: нестандартное «Использование» команды, «Просмотр» реквизита или
         * «Пользовательская видимость» самого элемента. Приоритет — у реквизита и команды:
         * оттуда ограничение приходит к элементу, а не задано у него.
         */
        private static RoleRestriction visibilityRestriction(FormItem item)
        {
            if (item == null || isServiceItem(item))
                return null;
            RoleRestriction fromObject = formObjectRestriction(item, USE_FEATURE, VIEW_FEATURE);
            if (fromObject != null)
                return fromObject;
            if (item instanceof Visible visible && !isDefaultAdjustable(visible.getUserVisible()))
                return new RoleRestriction(item, USER_VISIBLE_FEATURE);
            return null;
        }

        /**
         * То же для «ТолькоПросмотр»: у реквизита формы за доступность отвечает
         * «Редактирование». Своего аналога «Пользовательской видимости» у доступности нет,
         * а у команд нет и самого «Редактирования» — только реквизиты.
         */
        private static RoleRestriction readOnlyRestriction(FormItem item)
        {
            if (item == null || isServiceItem(item))
                return null;
            return formObjectRestriction(item, null, EDIT_FEATURE);
        }

        /**
         * Ограничение у объекта формы, с которым связан элемент: у кнопки — «Использование»
         * её команды, у элемента с путём к данным — свойство реквизита формы.
         *
         * @param commandFeature признак команды; {@code null} — команды в расчёте не участвуют
         * @param attributeFeature признак реквизита ({@code view} или {@code edit})
         */
        private static RoleRestriction formObjectRestriction(FormItem item, String commandFeature,
            String attributeFeature)
        {
            if (commandFeature != null && item instanceof Button button)
            {
                FormCommand command = buttonCommand(button);
                if (command != null && !isDefaultAdjustable(command.getUse()))
                    return new RoleRestriction(command, commandFeature);
            }
            for (AbstractFormAttribute attribute : boundAttributes(item))
            {
                if (!isDefaultAdjustable(attributeFlag(attribute, attributeFeature)))
                    return new RoleRestriction(attribute, attributeFeature);
            }
            return null;
        }

        /**
         * Команда формы, на которую ссылается кнопка, — или {@code null}, если команда не из
         * этой формы («Использования» у общих и стандартных команд нет).
         *
         * <p>Ссылку разрешаем штатным геттером, хотя колонка и считается на каждой отрисовке
         * строки: ровно это на каждой строке делает и штатный {@code FormItemsLabelProvider}
         * этого же дерева — дороже, чем уже есть, не станет. Неразрешённая ссылка
         * ({@code eGet(..., false)}) здесь не годится: команда приходит прокси, у прокси все
         * свойства пусты, и {@code getUse()} у него всегда {@code null}.
         */
        private static FormCommand buttonCommand(Button button)
        {
            return button.getCommandName() instanceof FormCommand command && !command.eIsProxy()
                ? command : null;
        }

        /**
         * Реквизиты формы, через которые элемент добирается до данных, — от ближайшего к
         * корневому (для «Объект.Товары.Номенклатура» это колонка «Номенклатура», затем
         * «Товары», затем «Объект»). Ограничение любого из них действует на элемент, а
         * показываем и открываем ближайший.
         *
         * <p>Путь разбирается по именам в модели самой формы, без чтения ссылок BM: колонка
         * считается на каждой отрисовке строки, и подъём чужих объектов ей не по карману.
         */
        private static List<AbstractFormAttribute> boundAttributes(FormItem item)
        {
            if (!(item instanceof DataItem dataItem))
                return List.of();
            AbstractDataPath path = dataItem.getDataPath();
            List<String> segments = path == null ? null : path.getSegments();
            if (segments == null || segments.isEmpty())
                return List.of();
            Form form = EcoreUtil2.getContainerOfType(item, Form.class);
            if (form == null)
                return List.of();
            List<AbstractFormAttribute> chain = new ArrayList<>(segments.size());
            List<? extends AbstractFormAttribute> level = form.getAttributes();
            for (String segment : segments)
            {
                AbstractFormAttribute found = attributeByName(level, segment);
                if (found == null)
                    break;
                chain.add(found);
                level = found instanceof FormAttribute attribute ? attribute.getColumns()
                    : List.<AbstractFormAttribute> of();
            }
            Collections.reverse(chain);
            return chain;
        }

        private static AbstractFormAttribute attributeByName(
            List<? extends AbstractFormAttribute> attributes, String name)
        {
            if (attributes == null || name == null)
                return null;
            for (AbstractFormAttribute attribute : attributes)
            {
                if (name.equalsIgnoreCase(attribute.getName()))
                    return attribute;
            }
            return null;
        }

        private static AdjustableBoolean attributeFlag(AbstractFormAttribute attribute, String featureName)
        {
            if (attribute == null)
                return null;
            return VIEW_FEATURE.equals(featureName) ? attribute.getView() : attribute.getEdit();
        }

        // -------------------------------------------------------------------
        // Двойной клик
        // -------------------------------------------------------------------

        private static void onDoubleClick(FormEditorPage page, TreeViewer viewer, Tree tree, Event event)
        {
            if (event.button != 1 || tree.isDisposed())
                return;
            TreeItem row = FormTreeInteraction.rowAt(tree, event.x, event.y);
            if (row == null || row.isDisposed())
                return;
            FormItem item = domainItem(row.getData());
            int column = FormTreeInteraction.columnAtX(tree, event.x);
            boolean formRoot = isFormRoot(row.getData());
            if (item == null && column != COLUMN_APPEARANCE && column != COLUMN_HANDLERS
                && column != COLUMN_NAME
                && !(formRoot && (column == COLUMN_HEIGHT || column == COLUMN_WIDTH)))
                return;
            switch (column)
            {
                case COLUMN_NAME -> openLikeLabelDoubleClick(tree, row, event);
                case COLUMN_TITLE -> revealTitleSource(page, viewer, tree, row, item);
                case COLUMN_HANDLERS -> focusFirstHandlerField(page, row.getData());
                case COLUMN_APPEARANCE -> AppearancePage.activate(page);
                case COLUMN_INVISIBLE -> revealFlagProperty(page, viewer, item,
                    invisibilitySource(item), visibilityRestriction(item), VISIBLE_FEATURE);
                case COLUMN_READ_ONLY -> revealFlagProperty(page, viewer, item,
                    readOnlySource(item), readOnlyRestriction(item), READ_ONLY_FEATURE);
                case COLUMN_HEIGHT -> revealProperty(page, viewer, item, null, HEIGHT_FEATURE);
                case COLUMN_WIDTH -> revealProperty(page, viewer, item, null, WIDTH_FEATURE);
                default -> { }
            }
        }

        /**
         * Двойной клик по колонке «Элемент» мимо подписи: дерево создано без
         * {@link SWT#FULL_SELECTION} и такой клик за двойной по элементу не считает — панель
         * «Свойства» не открывалась. Повторяем штатные действия (показать «Свойства» и «Изменить»)
         * сами; строка к этому моменту уже стала текущей (одиночный клик обработан раньше).
         * По самой подписи ничего не делаем — там отрабатывает штатный обработчик дерева.
         */
        private static void openLikeLabelDoubleClick(Tree tree, TreeItem row, Event event)
        {
            if (tree.getItem(new Point(event.x, event.y)) == row)
                return;
            Display display = tree.getDisplay();
            if (display != null && !display.isDisposed())
                display.asyncExec(FormEditorHook::runWysiwygDoubleClickActions);
        }

        /**
         * Двойной клик по колонке «Невидимость» / «ТолькоПросмотр». Порядок тот же, в каком
         * колонка выбирает пометку: установленное значение (галочка) важнее ограничения по ролям
         * (звёздочка), а из ограничений первым идёт то, что пришло от реквизита или команды.
         *
         * @param source элемент, от которого унаследовано установленное значение, или {@code null}
         * @param restriction ограничение по ролям, если установленного значения нет
         * @param featureName признак самого элемента ({@code visible} / {@code readOnly})
         */
        private static void revealFlagProperty(FormEditorPage page, TreeViewer viewer, FormItem item,
            FormItem source, RoleRestriction restriction, String featureName)
        {
            if (source != null || restriction == null)
            {
                revealProperty(page, viewer, item, source, featureName);
                return;
            }
            if (restriction.owner() == item)
            {
                revealProperty(page, viewer, item, item, restriction.featureName());
                return;
            }
            revealFormObject(page, item, restriction.owner(),
                propertyLabels(restriction.owner(), restriction.featureName()));
        }

        /**
         * Двойной клик по колонке «Невидимость» / «ТолькоПросмотр»: выделяет элемент, от которого
         * значение унаследовано (для собственного значения — остаётся на текущем), и активирует в
         * панели «Свойства» само это свойство, чтобы его можно было сразу поправить.
         *
         * @param featureName имя признака модели ({@code visible} / {@code readOnly}) — по нему
         *        берётся подпись поля палитры
         */
        private static void revealProperty(FormEditorPage page, TreeViewer viewer, FormItem item,
            FormItem source, String featureName)
        {
            FormItem target = source != null ? source : item;
            revealSource(viewer, item, target);
            List<String> labels = propertyLabels(target, featureName);
            if (labels.isEmpty() || page == null || page.getSite() == null)
                return;
            ShowPropertiesHandler.run(page.getSite());
            schedulePropertyFocus(page.getSite().getPage(), labels, 0);
        }

        /**
         * Подписи поля палитры для признака модели. Основная берётся из локализации самой EDT
         * ({@code localization/FeatureNames*.properties} — тот же источник, из которого палитра
         * подписывает поля), запасная нужна, если NLS почему-то недоступна.
         */
        private static List<String> propertyLabels(EObject item, String featureName)
        {
            List<String> labels = new ArrayList<>(2);
            EStructuralFeature feature = findFeature(item, featureName);
            String localized = feature != null ? FEATURE_NAMES.getString(feature) : null;
            if (localized != null && !localized.isBlank())
                labels.add(localized);
            String fallback = fallbackLabel(featureName);
            if (fallback != null && !labels.contains(fallback))
                labels.add(fallback);
            return labels;
        }

        /**
         * Признак модели по имени: сначала у самого элемента, затем в его {@code extInfo} —
         * «Ширина» и «Высота» у полей и декораций объявлены именно там (см. {@link #sizeValue}).
         */
        private static EStructuralFeature findFeature(EObject item, String featureName)
        {
            EStructuralFeature feature =
                item != null ? item.eClass().getEStructuralFeature(featureName) : null;
            if (feature != null)
                return feature;
            Object extInfo = item != null ? Global.invoke(item, "getExtInfo") : null; //$NON-NLS-1$
            return extInfo instanceof EObject info ? info.eClass().getEStructuralFeature(featureName)
                : null;
        }

        /** Подпись поля палитры, если локализация EDT недоступна. */
        private static String fallbackLabel(String featureName)
        {
            return switch (featureName)
            {
                case VISIBLE_FEATURE -> "Видимость"; //$NON-NLS-1$
                case READ_ONLY_FEATURE -> "Только просмотр"; //$NON-NLS-1$
                case USE_FEATURE -> "Использование"; //$NON-NLS-1$
                case VIEW_FEATURE -> "Просмотр"; //$NON-NLS-1$
                case EDIT_FEATURE -> "Редактирование"; //$NON-NLS-1$
                case USER_VISIBLE_FEATURE -> "Пользовательская видимость"; //$NON-NLS-1$
                case HEIGHT_FEATURE -> "Высота"; //$NON-NLS-1$
                case WIDTH_FEATURE -> "Ширина"; //$NON-NLS-1$
                case TITLE_FEATURE -> TITLE_TITLE;
                case SYNONYM_FEATURE -> "Синоним"; //$NON-NLS-1$
                default -> null;
            };
        }

        /**
         * Двойной клик по колонке «Заголовок» — переход к месту, где заголовок задан:
         *
         * <ul>
         *   <li>свой заголовок — активируется поле «Заголовок» этого же элемента в панели
         *       «Свойства»;
         *   <li>заголовок реквизита или команды — выделяется строка элемента, затем штатное
         *       «Перейти» (как в меню) и двойной клик по строке, на которую оно привело;
         *   <li>синоним поля метаданных — поле выделяется в дереве реквизитов формы, и там
         *       активируется его «Синоним»; редактор объекта метаданных открывается только если
         *       такой строки в дереве нет.
         * </ul>
         */
        private static void revealTitleSource(FormEditorPage page, TreeViewer viewer, Tree tree,
            TreeItem row, FormItem item)
        {
            EffectiveTitle.Info info = EffectiveTitle.ofNow(page, item);
            if (info == null || page == null || page.getSite() == null)
                return;
            if (info.origin == EffectiveTitle.Origin.OWN)
            {
                revealProperty(page, viewer, item, null, TITLE_FEATURE);
                return;
            }
            // Заголовок «взят» у самого реквизита-списка: поле — не метаданные, а поле набора
            // данных списка. Там он и задаётся — открываем настройки списка на этом поле (#1007).
            List<String> pathSegments = dataPathSegments(item);
            Global.tempLog("dl-field-reveal", "title dblclick origin=" + info.origin + " source=" //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                + (info.source == null ? "null" : info.source.eClass().getName()) + " path=" + pathSegments); //$NON-NLS-1$ //$NON-NLS-2$
            // Источник — либо само поле набора данных (у поля есть свой заголовок), либо
            // реквизит-список (поле в наборе есть, но заголовок не задан).
            DynamicListExtInfo listInfo = item instanceof DataItem dataItem
                ? InheritedTitles.dynamicList(dataItem.getDataPath()) : null;
            if (info.origin == EffectiveTitle.Origin.FORM_OBJECT && listInfo != null
                && listInfo.eContainer() instanceof FormAttribute listAttribute
                && (info.source instanceof DataCompositionSchemaDataSetField || info.source == listAttribute)
                && pathSegments.size() >= 2)
            {
                String fieldName = pathSegments.get(1);
                Display listDisplay = tree == null ? null : tree.getDisplay();
                if (listDisplay == null || listDisplay.isDisposed())
                    return;
                // Окно, открытое при выделенном элементе формы, с формой не связано: «ОК» в нём
                // изменений в форму не вносит. Поэтому сначала поле активируется в дереве
                // реквизитов, и дальше — тот же путь, что у двойного клика по нему.
                TreeViewer attributes = attributesViewer(page);
                PropertyInfo fieldNode = attributes == null ? null : findAttributeNode(page, item, null);
                Global.tempLog("dl-field-reveal", "title dblclick fieldNode=" //$NON-NLS-1$ //$NON-NLS-2$
                    + (fieldNode == null ? "null" : fieldNode.getName())); //$NON-NLS-1$
                String[] names = fieldNode == null ? new String[] { fieldName }
                    : new String[] { fieldNode.getName(), fieldNode.getNameRu() };
                if (fieldNode != null)
                    selectAttributeNode(attributes, fieldNode);
                listDisplay.asyncExec(() -> openDynamicListFieldSettings(page, listAttribute, true, names));
                return;
            }
            // Клик по колонке «Заголовок» штатное дерево не выделяет (нет FULL_SELECTION),
            // FormTreeInteraction ставит строку только в asyncExec. «Перейти» до этого видит
            // прежнюю строку — поэтому выделяем сейчас, а саму команду зовём на следующем
            // цикле, когда дойдут selectionChanged / post-selection группы действий.
            Object element = row == null ? null : row.getData();
            if (element != null && viewer != null && !viewer.getControl().isDisposed())
                viewer.setSelection(new StructuredSelection(element), true);
            int generation = ++titleGoToGeneration;
            Display display = tree == null ? null : tree.getDisplay();
            if (display == null || display.isDisposed())
                return;
            EffectiveTitle.Origin origin = info.origin;
            EObject source = info.source;
            display.asyncExec(() -> revealTitleSourceGoTo(page, item, origin, source, generation));
        }

        private static void revealTitleSourceGoTo(FormEditorPage page, FormItem item,
            EffectiveTitle.Origin origin, EObject source, int generation)
        {
            if (generation != titleGoToGeneration || page == null || page.getSite() == null)
                return;
            if (runGoToAction(page))
            {
                fireGoToTargetDoubleClick(page);
                focusTitleProperty(page, source);
                return;
            }
            if (origin == EffectiveTitle.Origin.FORM_OBJECT)
                revealFormObject(page, item, source);
            else
                revealMetadataField(page, item, source);
        }

        /**
         * Штатная команда «Перейти» контекстного меню дерева элементов — та же, что вручную.
         *
         * @return {@code false} — переходить некуда, дальше сами
         */
        private static boolean runGoToAction(FormEditorPage page)
        {
            Object group = Global.getField(page, "itemsActionsGroup"); //$NON-NLS-1$
            Object targets = group == null ? null
                : Global.invoke(group, "calculateAvailablesGoToTtems"); //$NON-NLS-1$
            boolean hasTargets = targets instanceof List<?> list && !list.isEmpty();
            return hasTargets && Global.invokeVoid(group, "runGoToAction"); //$NON-NLS-1$
        }

        /**
         * Палитра «Свойства» по строке, на которую «Перейти» уже поставило фокус.
         * Сама команда палитру не открывает; {@link ShowPropertiesHandler} иначе берёт
         * выделение дерева элементов.
         */
        private static void showGoToTargetProperties(FormEditorPage page)
        {
            Object group = null;
            IStructuredSelection forSheet = null;
            Control focused = goToFocusedControl(page);
            for (String[] pair : GO_TO_PROPERTY_TARGETS)
            {
                if (!(Global.getField(page, pair[0]) instanceof StructuredViewer viewer))
                    continue;
                Control control = viewer.getControl();
                if (control == null || control.isDisposed() || !isUnder(control, focused))
                    continue;
                if (!(viewer.getSelection() instanceof IStructuredSelection selection)
                    || selection.isEmpty())
                    continue;
                group = Global.getField(page, pair[1]);
                forSheet = propertiesSelectionOf(selection);
                break;
            }
            if (group != null && forSheet != null)
                Global.invokeVoid(group, "setSelectionAndNavigateToProperties", forSheet); //$NON-NLS-1$
            ShowPropertiesHandler.run(page.getSite());
            if (group != null && forSheet != null)
                Global.invokeVoid(group, "setSelectionAndNavigateToProperties", forSheet); //$NON-NLS-1$
        }

        /**
         * Штатный двойной клик по строке, на которую «Перейти» уже поставило фокус: у реквизитов
         * ДС свойства поля метаданных поднимаются только так, у команд — ShowProperties + Edit.
         */
        private static void fireGoToTargetDoubleClick(FormEditorPage page)
        {
            StructuredViewer viewer = focusedGoToViewer(page);
            if (viewer == null)
            {
                showGoToTargetProperties(page);
                return;
            }
            Control control = viewer.getControl();
            if (control instanceof Tree tree && tree == getAttributesTree(page))
            {
                Event event = new Event();
                event.widget = tree;
                event.display = tree.getDisplay();
                event.button = 1;
                handleAttributesTreeDoubleClick(event, page, tree);
                PropertyInfo selected = getSelectedPropertyInfo(tree);
                if (selected != null && !isUserFormAttribute(selected)
                    && !stockEdtHandlesPropertyDoubleClick(resolveEdtPropertySource(selected)))
                    return;
            }
            fireViewerDoubleClick(page, viewer);
        }

        private static StructuredViewer focusedGoToViewer(FormEditorPage page)
        {
            Control focused = goToFocusedControl(page);
            for (String[] pair : GO_TO_PROPERTY_TARGETS)
            {
                if (!(Global.getField(page, pair[0]) instanceof StructuredViewer viewer))
                    continue;
                Control control = viewer.getControl();
                if (control != null && !control.isDisposed() && isUnder(control, focused))
                    return viewer;
            }
            return null;
        }

        private static void fireViewerDoubleClick(FormEditorPage page, StructuredViewer viewer)
        {
            ISelection selection = viewer.getSelection();
            if (selection == null || selection.isEmpty())
                return;
            if (!Global.invokeVoid(viewer, "fireDoubleClick", //$NON-NLS-1$
                new DoubleClickEvent(viewer, selection)))
                showGoToTargetProperties(page);
        }

        private static Control goToFocusedControl(FormEditorPage page)
        {
            if (Global.getField(page, "lastFocusedControl") instanceof Control last //$NON-NLS-1$
                && !last.isDisposed())
                return last;
            Display display = Display.getCurrent();
            return display == null || display.isDisposed() ? null : display.getFocusControl();
        }

        private static boolean isUnder(Control root, Control child)
        {
            for (Control current = child; current != null; current = current.getParent())
            {
                if (current == root)
                    return true;
            }
            return false;
        }

        /** Группа действий списка, в котором лежит источник заголовка. */
        private static Object actionsGroupForSource(FormEditorPage page, EObject source)
        {
            if (source instanceof AbstractFormAttribute)
                return Global.getField(page, "attributeActionsGroup"); //$NON-NLS-1$
            if (source instanceof FormCommand)
                return Global.getField(page, "formCommandsActionsGroup"); //$NON-NLS-1$
            if (source instanceof FormStandardCommand)
                return Global.getField(page, "standardCommandActionsGroup"); //$NON-NLS-1$
            return Global.getField(page, "attributeActionsGroup"); //$NON-NLS-1$
        }

        private static FormEditorComponent componentForSource(EObject source)
        {
            if (source instanceof AbstractFormAttribute)
                return FormEditorComponent.ATTRIBUTES;
            if (source instanceof FormCommand)
                return FormEditorComponent.FORM_COMMANDS;
            if (source instanceof FormStandardCommand)
                return FormEditorComponent.STANDARD_COMMANDS;
            return null;
        }

        /**
         * Выделение для палитры «Свойства»: у реквизитов в дереве лежит {@link PropertyInfo},
         * а палитре нужен сам объект (и прокси стандартного реквизита — как при двойном клике
         * по дереву реквизитов).
         */
        private static IStructuredSelection propertiesSelectionOf(IStructuredSelection selection)
        {
            Object first = selection.getFirstElement();
            if (!(first instanceof PropertyInfo info))
                return selection;
            if (isUserFormAttribute(info))
            {
                Object source = info.getSource();
                return source != null ? new StructuredSelection(source) : selection;
            }
            EObject metadata = resolveMetadataPropertyEObject(info);
            if (metadata instanceof StandardAttribute standardAttribute)
            {
                StandardAttributeProxy proxy = createStandardAttributeProxy(standardAttribute);
                if (proxy != null)
                    return new StructuredSelection(proxy);
            }
            return metadata != null ? new StructuredSelection(metadata) : selection;
        }

        /**
         * Открывает настройки динамического списка и активирует в них поле набора данных.
         * Ссылка «Открыть» есть в панели «Свойства» только у самого реквизита-списка, поэтому
         * он сначала выделяется в дереве реквизитов, и палитра показывает его свойства.
         *
         * @param title {@code true} — ячейка «Заголовок», иначе «Путь»
         */
        private static void openDynamicListFieldSettings(FormEditorPage page, EObject dynamicList,
            boolean title, String... fieldNames)
        {
            openDynamicListSettings(page, dynamicList, title, null, fieldNames);
        }

        /** @param query фрагмент текста запроса вместо поля; {@code null} — поле {@code fieldNames} */
        private static void openDynamicListSettings(FormEditorPage page, EObject dynamicList,
            boolean title, DynamicListSettingsDialogHook.QueryMark query, String... fieldNames)
        {
            TreeViewer viewer = attributesViewer(page);
            if (viewer == null || page.getSite() == null
                || !(viewer.getContentProvider() instanceof ITreeContentProvider content))
            {
                Global.tempLog("dl-field-reveal", "openDynamicListFieldSettings: нет дерева реквизитов"); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            Object[] roots = content.getElements(viewer.getInput());
            PropertyInfo root = findPropertyInfo(content, roots, dynamicList, 0);
            if (root == null)
            {
                // Реквизит из пути к данным элемента — экземпляр из другого контекста модели,
                // с объектом дерева не совпадает: ищем корневой реквизит-список по имени.
                String name = Global.invoke(dynamicList, "getName") instanceof String n ? n : null; //$NON-NLS-1$
                for (Object element : roots)
                {
                    if (name != null && element instanceof PropertyInfo info
                        && info.getSource() instanceof FormAttribute attribute
                        && attribute.getExtInfo() instanceof DynamicListExtInfo
                        && name.equalsIgnoreCase(attribute.getName()))
                    {
                        root = info;
                        break;
                    }
                }
            }
            Global.tempLog("dl-field-reveal", "openDynamicListFieldSettings root=" //$NON-NLS-1$ //$NON-NLS-2$
                + (root == null ? "null" : root.getName())); //$NON-NLS-1$
            if (root == null)
                return;
            // Дальше — объект самого дерева: с ним сверяется палитра и ключ открытого окна.
            EObject listObject = root.getSource() instanceof EObject treeObject ? treeObject : dynamicList;
            // Ссылка «Открыть» есть в палитре только у самого списка. Строку дерева не трогаем:
            // штатный setSelectionAndNavigateToProperties отдаёт выделение прямо палитре
            // (IPropertySheetPage.selectionChanged). Как только окно появилось, палитре
            // возвращается то, что она показывала до этого.
            IStructuredSelection forSheet = propertiesSelectionOf(new StructuredSelection(root));
            Object group = actionsGroupForSource(page, listObject);
            if (group == null)
                return;
            ShowPropertiesHandler.run(page.getSite());
            IWorkbenchPage workbenchPage = page.getSite().getPage();
            IViewPart sheetView = findPropertySheetView(workbenchPage);
            Object sheetPage = sheetView == null ? null : PropertyNameIdentifierHook.resolvePropertySheetPage(sheetView);
            Object shownBefore = sheetPage == null ? null : Global.invoke(sheetPage, "getCurrentSelection"); //$NON-NLS-1$
            Runnable showList = () -> Global.invokeVoid(group, "setSelectionAndNavigateToProperties", forSheet); //$NON-NLS-1$
            boolean[] restored = { false };
            Runnable restorePalette = () -> {
                if (restored[0])
                    return;
                restored[0] = true;
                if (sheetPage instanceof org.eclipse.ui.views.properties.IPropertySheetPage sheet
                    && shownBefore instanceof ISelection before && !before.isEmpty())
                    sheet.selectionChanged(page.getEditor(), before);
                Global.tempLog("dl-field-reveal", "палитра возвращена: " //$NON-NLS-1$ //$NON-NLS-2$
                    + (shownBefore == null ? "null" : shownBefore.getClass().getSimpleName())); //$NON-NLS-1$
            };
            showList.run();
            if (query != null)
                DynamicListSettingsDialogHook.openQuerySettings(workbenchPage, listObject, showList,
                    restorePalette, query);
            else
                DynamicListSettingsDialogHook.openFieldSettings(workbenchPage, listObject, title,
                    showList, restorePalette, fieldNames);
        }

        /**
         * Поле метаданных, чей синоним стал заголовком, — в дереве реквизитов формы: именно там
         * оно и представлено, и там же видны его свойства. Уходить в редактор объекта
         * метаданных ради синонима незачем — это уводит из формы.
         *
         * <p>Строка ищется по пути к данным самого элемента, сегмент за сегментом: у узлов
         * дерева реквизитов путь тот же. Обход по сегментам, а не поиск по всему дереву:
         * дерево ленивое, и раскрывать его целиком ради одной строки не нужно.
         */
        private static void revealMetadataField(FormEditorPage page, FormItem item, EObject source)
        {
            TreeViewer viewer = attributesViewer(page);
            PropertyInfo found = findAttributeNode(page, item, source);
            if (viewer == null || found == null)
            {
                openMetadataEditor(page, source);
                return;
            }
            selectAttributeNode(viewer, found);
            // Свойства поля метаданных показываются не как у обычного узла: у стандартных
            // реквизитов палитре нужен прокси — этим занимается уже существующий путь.
            runMetadataPropertyDoubleClickActions(page, found);
            focusTitleProperty(page, source);
        }

        /**
         * Строка дерева реквизитов для источника заголовка.
         *
         * <p>Основной способ — по пути к данным самого элемента, сегмент за сегментом: у узлов
         * дерева реквизитов путь тот же. Обход по сегментам, а не поиск по всему дереву:
         * дерево ленивое, и раскрывать его целиком ради одной строки не нужно.
         *
         * <p>Запасной способ — поиск по самому объекту-источнику. Сравнение при этом идёт по
         * {@code ContentUtil.getActualObject}, а не по ссылке: источник разрешал фоновый джоб,
         * и его экземпляр может быть не тем, что держит просмотрщик.
         */
        private static PropertyInfo findAttributeNode(FormEditorPage page, FormItem item,
            EObject source)
        {
            TreeViewer viewer = attributesViewer(page);
            if (viewer == null || !(viewer.getContentProvider() instanceof ITreeContentProvider content))
                return null;
            Object[] roots = content.getElements(viewer.getInput());
            List<String> segments = dataPathSegments(item);
            PropertyInfo byPath = segments.isEmpty() ? null : findByPath(content, roots, segments, 0);
            if (byPath != null)
                return byPath;
            return source == null ? null : findPropertyInfo(content, roots, source, 0);
        }

        private static List<String> dataPathSegments(FormItem item)
        {
            AbstractDataPath path =
                item instanceof DataItem dataItem ? dataItem.getDataPath() : null;
            List<String> segments = path != null ? path.getSegments() : null;
            return segments == null ? List.of() : segments;
        }

        private static TreeViewer attributesViewer(FormEditorPage page)
        {
            if (!(Global.getField(page, "attributesViewer") instanceof TreeViewer viewer) //$NON-NLS-1$
                || viewer.getControl() == null || viewer.getControl().isDisposed())
                return null;
            return viewer;
        }

        private static void selectAttributeNode(TreeViewer viewer, PropertyInfo node)
        {
            viewer.setSelection(new StructuredSelection(node), true);
            viewer.getControl().setFocus();
        }

        /** Сегменты пути сверяются и с английским именем узла, и с русским: путь хранится на одном из них. */
        private static PropertyInfo findByPath(ITreeContentProvider content, Object[] elements,
            List<String> segments, int level)
        {
            if (elements == null || level >= segments.size())
                return null;
            String segment = segments.get(level);
            for (Object element : elements)
            {
                if (!(element instanceof PropertyInfo info) || !matchesSegment(info, segment))
                    continue;
                return level == segments.size() - 1 ? info
                    : findByPath(content, content.getChildren(info), segments, level + 1);
            }
            return null;
        }

        private static boolean matchesSegment(PropertyInfo info, String segment)
        {
            return segment != null && (segment.equalsIgnoreCase(info.getName())
                || segment.equalsIgnoreCase(info.getNameRu()));
        }

        /**
         * Выделяет реквизит или команду формы в её списке и показывает их свойства.
         * Страница редактора — {@link FormEditorPage#setSelection} с компонентом источника
         * заголовка, не штатное «Перейти»: у кнопки «Перейти» может указать другую команду.
         */
        private static void revealFormObject(FormEditorPage page, FormItem item, EObject source)
        {
            revealFormObject(page, item, source, titleFieldLabels(source));
        }

        /**
         * То же, но в палитре активируется поле с одной из подписей {@code labels}, а не
         * «Заголовок»: по колонкам «Невидимость» и «ТолькоПросмотр» переход ведёт к
         * «Использованию», «Просмотру» или «Редактированию» объекта формы.
         */
        private static void revealFormObject(FormEditorPage page, FormItem item, EObject source,
            List<String> labels)
        {
            if (source == null)
                return;
            FormEditorComponent component = componentForSource(source);
            if (component == null)
                return;
            Object toSelect = source;
            IStructuredSelection forSheet = new StructuredSelection(source);
            if (source instanceof AbstractFormAttribute)
            {
                PropertyInfo found = findAttributeNode(page, item, source);
                if (found == null)
                    return;
                toSelect = found;
                forSheet = propertiesSelectionOf(new StructuredSelection(found));
            }
            page.setSelection(component, true, toSelect);
            Object group = actionsGroupForSource(page, source);
            if (group != null)
                Global.invokeVoid(group, "setSelectionAndNavigateToProperties", forSheet); //$NON-NLS-1$
            ShowPropertiesHandler.run(page.getSite());
            page.setSelection(component, true, toSelect);
            if (group != null)
                Global.invokeVoid(group, "setSelectionAndNavigateToProperties", forSheet); //$NON-NLS-1$
            focusProperty(page, labels);
        }

        /**
         * Ставит ввод в поле «Заголовок» источника в палитре «Свойства»: двойной клик по
         * наследуемому заголовку должен приводить туда, где этот заголовок правится, а не
         * просто выделять строку в списке.
         */
        private static void focusTitleProperty(FormEditorPage page, EObject source)
        {
            focusProperty(page, titleFieldLabels(source));
        }

        /** Ставит ввод в поле палитры с одной из подписей {@code labels}. */
        private static void focusProperty(FormEditorPage page, List<String> labels)
        {
            if (labels.isEmpty() || page.getSite() == null)
                return;
            schedulePropertyFocus(page.getSite().getPage(), labels, 0);
        }

        /**
         * Подписи поля палитры, в котором заголовок и задан: у объектов формы это «Заголовок»,
         * у объектов и полей метаданных — «Синоним».
         *
         * <p>Берём подписи ОБОИХ признаков, а не выбираем по источнику: палитра показывает
         * свойства не самого объекта-источника, а строки, на которую привёл переход, — у поля
         * динамического списка это одно, у реквизита формы другое. Активация всё равно идёт по
         * первой подписи, которая в палитре нашлась.
         */
        private static List<String> titleFieldLabels(EObject source)
        {
            if (source == null)
                return List.of();
            List<String> labels = new ArrayList<>(propertyLabels(source, TITLE_FEATURE));
            for (String label : propertyLabels(source, SYNONYM_FEATURE))
                if (!labels.contains(label))
                    labels.add(label);
            return labels;
        }

        /**
         * Строка дерева реквизитов, чей источник — искомый реквизит. Глубже колонок таблиц
         * (второй уровень) искать незачем: заголовок элемента формы берётся только у них.
         */
        private static PropertyInfo findPropertyInfo(ITreeContentProvider content, Object[] elements,
            EObject source, int depth)
        {
            if (elements == null || depth > 2)
                return null;
            for (Object element : elements)
            {
                if (!(element instanceof PropertyInfo info))
                    continue;
                if (sameSource(info.getSource(), source))
                    return info;
                PropertyInfo found =
                    findPropertyInfo(content, content.getChildren(info), source, depth + 1);
                if (found != null)
                    return found;
            }
            return null;
        }

        /** Экземпляры BM у одного объекта могут различаться — сверяем «настоящие» объекты. */
        private static boolean sameSource(Object candidate, EObject source)
        {
            if (candidate == source)
                return true;
            return candidate instanceof EObject other
                && ContentUtil.getActualObject(other) == ContentUtil.getActualObject(source);
        }

        /** Объект метаданных, чей синоним стал заголовком, — в его штатном редакторе. */
        private static void openMetadataEditor(FormEditorPage page, EObject metadata)
        {
            IWorkbenchPage workbenchPage = page.getSite().getPage();
            if (metadata == null || workbenchPage == null)
                return;
            try
            {
                new OpenHelper(workbenchPage).openEditor(metadata);
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.ItemsTree", "openMetadataEditor", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /** Выделяет в дереве элемент, от которого унаследовано эффективное значение. */
        private static void revealSource(TreeViewer viewer, FormItem item, FormItem source)
        {
            if (source == null || source == item)
                return;
            Object element = findRow(viewer, candidate -> candidate == source);
            if (element != null)
                viewer.setSelection(new StructuredSelection(element), true);
        }

        /**
         * Строка дерева, элемент формы которой удовлетворяет {@code match}, или {@code null}.
         *
         * <p>Обход начинается с {@code getElements(вход)}, а не с {@code getChildren(вход)}:
         * вход дерева — {@code MappingController}, и {@code FormItemsContentProvider.getChildren}
         * для него всегда возвращает пустой список (он умеет только {@code FormMapping} и
         * {@code ItemContainer}). Корневая строка «Форма» достаётся именно через
         * {@code getElements}, и без этого обход не находил ни одной строки.
         */
        private static Object findRow(TreeViewer viewer, Predicate<FormItem> match)
        {
            if (!(viewer.getContentProvider() instanceof ITreeContentProvider content))
                return null;
            return findRow(content, content.getElements(viewer.getInput()), match, 0);
        }

        private static Object findRow(ITreeContentProvider content, Object[] rows,
            Predicate<FormItem> match, int depth)
        {
            if (rows == null || depth > 32)
                return null;
            for (Object row : rows)
            {
                FormItem item = domainItem(row);
                if (item != null && match.test(item))
                    return row;
                Object found = findRow(content, content.getChildren(row), match, depth + 1);
                if (found != null)
                    return found;
            }
            return null;
        }

        /**
         * Активирует панель «Свойства» и ставит ввод в поле первого назначенного обработчика, а
         * если назначенных нет — в поле первого события элемента. Строки событий берутся из самой
         * палитры: в модели формы есть только назначенные обработчики, а подпись панели
         * («При изменении») не совпадает с именем события в модели («ПриИзменении») — см.
         * {@link #tryFocusEventField}.
         *
         * <p>Заодно панель прокручивается так, чтобы вокруг активированного поля было видно как
         * можно больше соседних событий (см. {@link #revealEventsBlock}).
         */
        private static void focusFirstHandlerField(FormEditorPage page, Object element)
        {
            if (page == null || page.getSite() == null)
                return;
            EventHandler handler = firstHandler(page, element);
            List<String> names = handler != null ? eventLabels(handler) : Collections.emptyList();
            ShowPropertiesHandler.run(page.getSite());
            scheduleEventFocus(page.getSite().getPage(), names, false, 0);
        }

        /**
         * Поле события {@code eventNames} в панели «Свойства» уже выделенной строки дерева.
         * Строго по имени, без отката на первое событие: панель обновляется после выделения
         * асинхронно, и в ещё старой панели откат активировал бы чужое поле.
         */
        static void focusEventField(FormEditorPage page, List<String> eventNames)
        {
            if (page == null || page.getSite() == null || eventNames.isEmpty())
                return;
            ShowPropertiesHandler.run(page.getSite());
            scheduleEventFocus(page.getSite().getPage(), eventNames, true, 0);
        }

        /** Строка дерева владельца обработчиков: корень «Форма» для {@link Form}, иначе элемент. */
        static Object findOwnerRow(TreeViewer viewer, EObject owner)
        {
            if (owner instanceof FormItem)
                return findRow(viewer, candidate -> sameEObject(candidate, owner));
            if (!(owner instanceof Form) || !(viewer.getContentProvider() instanceof ITreeContentProvider content))
                return null;
            Object[] roots = content.getElements(viewer.getInput());
            if (roots != null)
                for (Object root : roots)
                    if (isFormRoot(root))
                        return root;
            return null;
        }

        /** Имя события в обоих вариантах написания — панель подписывает поле одним из них. */
        private static List<String> eventLabels(EventHandler handler)
        {
            List<String> labels = new ArrayList<>(2);
            Object event = handler.getEvent();
            if (event == null)
                return labels;
            for (String getter : new String[] { "getNameRu", "getName" }) //$NON-NLS-1$ //$NON-NLS-2$
            {
                Object name = Global.invoke(event, getter);
                if (name instanceof String text && !text.isBlank() && !labels.contains(text))
                    labels.add(text);
            }
            return labels;
        }

        /**
         * @param eventNames имя целевого события в написании модели ({@code ПриИзменении} /
         *        {@code OnChange}); пустой список — назначенных обработчиков нет, активируется
         *        первое событие элемента
         */
        private static void scheduleEventFocus(IWorkbenchPage workbenchPage, List<String> eventNames,
            boolean strict, int attempt)
        {
            if (workbenchPage == null || attempt >= MAX_FOCUS_ATTEMPTS)
            {
                return;
            }
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(FOCUS_RETRY_DELAY_MS, () -> {
                if (tryFocusEventField(workbenchPage, eventNames, strict))
                {
                    // Панель дозаполняется и после успешной активации, отбирая ввод в поле «Имя» —
                    // поэтому активация ещё некоторое время повторяется (см. AefFieldFocus).
                    AefFieldFocus.holdActivation(
                        () -> tryFocusEventField(workbenchPage, eventNames, strict));
                }
                else
                {
                    scheduleEventFocus(workbenchPage, eventNames, strict, attempt + 1);
                }
            });
        }

        /**
         * Ставит ввод в поле события панели «Свойства»: в поле обработчика {@code eventNames},
         * а если он не назван — в поле первого события элемента. Строки событий берутся из самой
         * палитры ({@link PropertyNameIdentifierHook#eventRows}): в модели формы есть только
         * назначенные обработчики, а подпись панели («При изменении») не совпадает с именем
         * события в модели («ПриИзменении») — отсюда сопоставление без пробелов и регистра.
         */
        private static boolean tryFocusEventField(IWorkbenchPage workbenchPage, List<String> eventNames,
            boolean strict)
        {
            IViewPart view = findPropertySheetView(workbenchPage);
            Object sheetPage =
                view != null ? PropertyNameIdentifierHook.resolvePropertySheetPage(view) : null;
            Object scene = sheetPage != null ? Global.invoke(sheetPage, "getScene") : null; //$NON-NLS-1$
            List<Map.Entry<String, Object>> rows =
                scene != null ? PropertyNameIdentifierHook.eventRows(scene) : Collections.emptyList();
            if (rows.isEmpty())
                return false;
            Map.Entry<String, Object> target = strict ? null : rows.get(0);
            for (Map.Entry<String, Object> row : rows)
                if (matchesEventName(row.getKey(), eventNames))
                {
                    target = row;
                    break;
                }
            if (target == null && strict)
                target = findEventRowByModelName(sheetPage, scene, rows, eventNames);
            if (target == null)
                return false;
            Object nativeControl = Global.invoke(target.getValue(), "getNativeControl"); //$NON-NLS-1$
            boolean focused = nativeControl != null && AefFieldFocus.focusNativeControl(nativeControl);
            if (focused)
                revealEventsBlock(sheetPage, rows, target);
            return focused;
        }

        /**
         * Подпись поля события не всегда выводится из имени события модели, поэтому строка
         * сверяется по имени свойства — тому же, что отдаёт «Копировать имя» панели «Свойства».
         */
        private static Map.Entry<String, Object> findEventRowByModelName(Object sheetPage, Object scene,
            List<Map.Entry<String, Object>> rows, List<String> eventNames)
        {
            Map<Object, Object> labelViews = new java.util.IdentityHashMap<>();
            Object renderer = Global.invoke(scene, "getRenderer"); //$NON-NLS-1$
            if (Global.getField(renderer, "viewModelToView") instanceof Map<?, ?> map) //$NON-NLS-1$
            {
                Object labelView = null;
                for (Map.Entry<?, ?> entry : map.entrySet())
                {
                    Object key = entry.getKey();
                    String keyClass = key == null ? "" : key.getClass().getName(); //$NON-NLS-1$
                    if (keyClass.contains("LabelViewModel")) //$NON-NLS-1$
                    {
                        labelView = entry.getValue();
                        continue;
                    }
                    if (labelView != null && entry.getValue() != null)
                        labelViews.put(entry.getValue(), labelView);
                    labelView = null;
                }
            }
            for (Map.Entry<String, Object> row : rows)
            {
                String name;
                try
                {
                    Object labelView = labelViews.get(row.getValue());
                    String english = PropertySheetControlInterop.resolveModelPropertyName(sheetPage, scene,
                        labelView, row.getKey());
                    name = PropertySheetPlatformPropertyResolver.russianNameForCopy(sheetPage, scene,
                        labelView, row.getKey(), english);
                    if (name == null || !matchesEventName(name, eventNames))
                        name = english != null && matchesEventName(english, eventNames) ? english : name;
                }
                catch (RuntimeException e)
                {
                    name = null;
                }
                if (name != null && matchesEventName(name, eventNames))
                    return row;
            }
            return null;
        }

        /** Подпись панели («При изменении») против имени события модели («ПриИзменении»). */
        private static boolean matchesEventName(String label, List<String> eventNames)
        {
            String normalized = normalizeEventName(label);
            for (String name : eventNames)
                if (normalized.equals(normalizeEventName(name)))
                    return true;
            return false;
        }

        private static String normalizeEventName(String text)
        {
            return text == null ? "" : text.replace(" ", "").replace("-", "").toLowerCase(); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$ //$NON-NLS-5$
        }

        private static void schedulePropertyFocus(IWorkbenchPage workbenchPage, List<String> labels,
            int attempt)
        {
            schedulePropertyFocus(workbenchPage, labels, attempt, ++propertyFocusGeneration);
        }

        private static void schedulePropertyFocus(IWorkbenchPage workbenchPage, List<String> labels,
            int attempt, int generation)
        {
            if (workbenchPage == null || attempt >= MAX_FOCUS_ATTEMPTS
                || generation != propertyFocusGeneration)
                return;
            Display display = Display.getDefault();
            if (display == null || display.isDisposed())
                return;
            display.timerExec(FOCUS_RETRY_DELAY_MS, () -> {
                if (generation != propertyFocusGeneration)
                    return;
                if (tryFocusPropertyField(workbenchPage, labels))
                {
                    // Панель дозаполняется и после успешной активации, отбирая ввод в поле «Имя» —
                    // поэтому активация ещё некоторое время повторяется (см. AefFieldFocus).
                    AefFieldFocus.holdActivation(() -> generation == propertyFocusGeneration
                        && tryFocusPropertyField(workbenchPage, labels));
                }
                else
                {
                    schedulePropertyFocus(workbenchPage, labels, attempt + 1, generation);
                }
            });
        }

        private static boolean tryFocusPropertyField(IWorkbenchPage workbenchPage, List<String> labels)
        {
            IViewPart view = findPropertySheetView(workbenchPage);
            Object sheetPage =
                view != null ? PropertyNameIdentifierHook.resolvePropertySheetPage(view) : null;
            Object scene = sheetPage != null ? Global.invoke(sheetPage, "getScene") : null; //$NON-NLS-1$
            if (scene == null)
                return false;
            for (String label : labels)
            {
                Map.Entry<?, ?> entry = PropertyNameIdentifierHook.findValueViewAfterLabel(scene, label);
                Object nativeControl = entry != null
                    ? Global.invoke(entry.getValue(), "getNativeControl") : null; //$NON-NLS-1$
                boolean focused = nativeControl != null && AefFieldFocus.focusNativeControl(nativeControl);
                if (focused)
                    return true;
                if (PropertySheetActivePropertyHook.focusPropertyByLabel(sheetPage, label))
                    return true;
            }
            return false;
        }

        /**
         * Прокручивает палитру «Свойства» так, чтобы вокруг активированного поля события было
         * видно как можно больше соседних событий.
         *
         * <p>Весь блок событий помещается в видимую область — показываем его целиком; не
         * помещается — ставим активированное поле к верхней границе (за ним видны следующие
         * события), а у конца блока прижимаем блок к нижней границе, чтобы не оставлять пустоту.
         * Если и так всё видно — прокрутку не трогаем, иначе панель дёргалась бы.
         */
        private static void revealEventsBlock(Object sheetPage, List<Map.Entry<String, Object>> rows,
            Map.Entry<String, Object> targetRow)
        {
            ScrolledComposite scrolled = PropertySheetUiContext.findPaletteScrolledComposite(sheetPage);
            Rectangle target = PropertySheetControlInterop.liveLightDisplayBounds(targetRow.getValue());
            if (scrolled == null || scrolled.isDisposed() || target == null)
                return;
            int blockTop = target.y;
            int blockBottom = target.y + target.height;
            for (Map.Entry<String, Object> row : rows)
            {
                Rectangle bounds = PropertySheetControlInterop.liveLightDisplayBounds(row.getValue());
                if (bounds == null)
                    continue;
                blockTop = Math.min(blockTop, bounds.y);
                blockBottom = Math.max(blockBottom, bounds.y + bounds.height);
            }

            int viewportTop = scrolled.toDisplay(0, 0).y;
            int height = scrolled.getClientArea().height;
            int top = blockTop - viewportTop;
            int bottom = blockBottom - viewportTop;
            int targetTop = target.y - viewportTop;
            int targetBottom = target.y + target.height - viewportTop;
            int delta;
            if (bottom - top <= height)
                delta = top < 0 ? top - SCROLL_MARGIN
                    : (bottom > height ? bottom - height + SCROLL_MARGIN : 0);
            else
                delta = Math.min(targetTop - SCROLL_MARGIN, bottom - height + SCROLL_MARGIN);
            if (targetTop - delta < 0 || targetBottom - delta > height)
                delta = targetTop < 0 ? targetTop - SCROLL_MARGIN
                    : (targetBottom > height ? targetBottom - height + SCROLL_MARGIN : 0);
            Point origin = scrolled.getOrigin();
            int y = Math.max(0, origin.y + delta);
            if (delta != 0 && y != origin.y)
                scrolled.setOrigin(origin.x, y);
        }

        private static IViewPart findPropertySheetView(IWorkbenchPage workbenchPage)
        {
            if (workbenchPage == null)
                return null;
            for (IViewReference reference : workbenchPage.getViewReferences())
            {
                IViewPart view = reference.getView(false);
                if (view != null && PropertyNameIdentifierHook.isPropertySheetView(view))
                    return view;
            }
            return null;
        }

        // -------------------------------------------------------------------
        // Провайдеры колонок
        // -------------------------------------------------------------------

        /** Вычислять колонки в экранной области и на один экран выше/ниже неё. */
        private static boolean isInUpdateArea(ViewerCell cell)
        {
            if (!(cell.getItem() instanceof TreeItem item) || item.isDisposed())
                return false;
            Tree tree = item.getParent();
            if (!tree.isVisible())
                return false;
            Rectangle row = item.getBounds(0);
            Rectangle area = updateArea(tree);
            return row.height > 0 && row.y + row.height > area.y && row.y < area.y + area.height;
        }

        /**
         * Штатная подпись элемента плюс направление или вид группы в скобках — приглушённым цветом
         * ({@link StyledString#DECORATIONS_STYLER}), чтобы он не сливался с именем.
         *
         * <p>Свой {@link StyledCellLabelProvider} вместо
         * {@code DelegatingStyledCellLabelProvider}: нужен флаг {@code COLORS_ON_SELECTION}
         * (иначе на выделенной строке JFace выбрасывает цвета стилей) и перенос цветов штатного
         * провайдера — он красит, например, автоматически созданные элементы.
         */
        private static final class NameLabelProvider
            extends StyledCellLabelProvider
        {
            private final ColumnLabelProvider base;

            private final FormEditorPage page;

            private final Tree tree;

            NameLabelProvider(ColumnLabelProvider base, FormEditorPage page, Tree tree, TreeViewer viewer)
            {
                super(COLORS_ON_SELECTION);
                this.base = base;
                this.page = page;
                this.tree = tree;
                DecorationRelay.install(viewer, true);
            }

            @Override
            public void update(ViewerCell cell)
            {
                if (!isInUpdateArea(cell))
                    return;
                Object element = cell.getElement();
                String text = base.getText(element);
                StyledString styled = new StyledString(text == null ? "" : text); //$NON-NLS-1$
                FormItem item = domainItem(element);
                String suffix = groupSuffix(item);
                cell.getItem().setData(KEY_GROUP_SUFFIX, suffix);
                if (suffix != null)
                    styled.append(" (" + suffix + ")", StyledString.DECORATIONS_STYLER); //$NON-NLS-1$ //$NON-NLS-2$
                String commandKind = InheritedTitles.buttonCommandKind(page, item);
                if (commandKind != null)
                    styled.append(" (" + commandKind + ")", StyledString.DECORATIONS_STYLER); //$NON-NLS-1$ //$NON-NLS-2$
                SmartMatcher matcher = matcherOf(tree);
                if (matcher != null && !matcher.isEmpty)
                {
                    appendQualifier(styled, element, matcher);
                    SmartMatchHighlight.applyRanges(styled,
                        matcher.getHighlightRanges(styled.getString()), tree);
                }
                cell.setText(styled.toString());
                cell.setStyleRanges(styled.getStyleRanges());
                cell.setImage(base.getImage(element));
                cell.setForeground(base.getForeground(element));
                cell.setBackground(base.getBackground(element));
                super.update(cell);
            }

            /**
             * Серый фрагмент справа от имени — то место заголовка или подсказки, из-за которого
             * строка попала в отбор. Без него непонятно, почему строка видна: имя-то не совпало.
             */
            private void appendQualifier(StyledString styled, Object element, SmartMatcher matcher)
            {
                NavigatorFuzzySearch.QualifierMatch qualifier = NavigatorFuzzySearch
                    .findQualifierMatch(hiddenTexts(page, element), matcher.fullPattern,
                        elementName(element));
                if (qualifier != null && qualifier.text != null && !qualifier.text.isBlank())
                    styled.append("  " + qualifier.text, StyledString.DECORATIONS_STYLER); //$NON-NLS-1$
            }

            @Override
            public String getToolTipText(Object element)
            {
                return base.getToolTipText(element);
            }
        }

        /**
         * Эффективный заголовок элемента. Собственный — обычным цветом, взятый у реквизита,
         * команды или поля метаданных — серым (та же договорённость, что у колонок
         * «Невидимость» и «ТолькоПросмотр»: унаследованное значение приглушено). Слева —
         * эффективная иконка ({@link EffectiveIcons}): своя картинка элемента или, у кнопки,
         * картинка команды формы.
         *
         * <p>Свой {@link StyledCellLabelProvider} с {@code COLORS_ON_SELECTION}, а не
         * {@code DelegatingStyledCellLabelProvider}: иначе на выделенной строке JFace выбрасывает
         * цвета стилей и подсветка вхождений фильтра пропадает именно на текущей строке.
         */
        private static final class TitleLabelProvider
            extends StyledCellLabelProvider
        {
            private static final String KEY_TITLE_ORIGIN = "tormozit.formItemsTree.titleOrigin"; //$NON-NLS-1$

            private final FormEditorPage page;

            private final Tree tree;

            TitleLabelProvider(FormEditorPage page, Tree tree)
            {
                super(COLORS_ON_SELECTION);
                this.page = page;
                this.tree = tree;
            }

            /** При одинаковом тексте смена источника всё равно меняет цвет ячейки. */
            boolean isTextStale(TreeItem row)
            {
                EffectiveTitle.Info info = EffectiveTitle.of(page, domainItem(row.getData()));
                String text = info == null ? "" : info.text; //$NON-NLS-1$
                return !text.equals(row.getText(COLUMN_TITLE))
                    || row.getData(KEY_TITLE_ORIGIN) != (info == null ? null : info.origin);
            }

            /** Иконка ячейки — для сверки {@link #isStale} и для {@link #update}. */
            Image getImage(Object element)
            {
                Picture picture = EffectiveIcons.pictureOf(domainItem(element));
                return picture == null ? null : EffectiveIcons.cached(page, picture);
            }

            @Override
            public void update(ViewerCell cell)
            {
                if (!isInUpdateArea(cell) || ColumnVisibilityMenu.isHidden(cell))
                    return;
                Object element = cell.getElement();
                EffectiveTitle.Info info = EffectiveTitle.of(page, domainItem(element));
                cell.getItem().setData(KEY_TITLE_ORIGIN, info == null ? null : info.origin);
                String text = info == null ? "" : info.text; //$NON-NLS-1$
                StyledString styled = new StyledString(text);
                if (info != null && info.origin != EffectiveTitle.Origin.OWN && !text.isEmpty())
                    styled.setStyle(0, text.length(), StyledString.DECORATIONS_STYLER);
                SmartMatcher matcher = matcherOf(tree);
                if (matcher != null && !matcher.isEmpty && !text.isEmpty())
                    SmartMatchHighlight.applyRanges(styled, matcher.getHighlightRanges(text), tree);
                cell.setText(styled.toString());
                cell.setStyleRanges(styled.getStyleRanges());
                cell.setImage(getImage(element));
                super.update(cell);
            }
        }

        /** Не вычислять свойства строки ради заполнения скрытой колонки. */
        private static class VisibleColumnLabelProvider extends ColumnLabelProvider
        {
            @Override
            public void update(ViewerCell cell)
            {
                if (isInUpdateArea(cell) && !ColumnVisibilityMenu.isHidden(cell))
                    super.update(cell);
            }
        }

        /** Число; ноль не показывается — колонка остаётся спокойной. */
        private static final class CountLabelProvider
            extends VisibleColumnLabelProvider
        {
            private final ToIntFunction<Object> counter;

            CountLabelProvider(ToIntFunction<Object> counter)
            {
                this.counter = counter;
            }

            @Override
            public String getText(Object element)
            {
                int count = counter.applyAsInt(element);
                return count > 0 ? String.valueOf(count) : ""; //$NON-NLS-1$
            }
        }

        /**
         * Эффективный признак: «Да» своё — обычным цветом, унаследованное — серым.
         *
         * <p>Если признак не установлен, но по ролям элемент всё же может оказаться скрытым или
         * недоступным ({@link RoleRestriction}), вместо галочки показывается
         * {@link #ROLE_MARK звёздочка} — тоже серая, когда ограничение задано не у самого
         * элемента, а у реквизита или команды.
         */
        private static final class FlagLabelProvider
            extends VisibleColumnLabelProvider
        {
            private final Function<FormItem, FormItem> sourceFinder;

            private final Function<FormItem, RoleRestriction> restrictionFinder;

            FlagLabelProvider(Function<FormItem, FormItem> sourceFinder,
                Function<FormItem, RoleRestriction> restrictionFinder)
            {
                this.sourceFinder = sourceFinder;
                this.restrictionFinder = restrictionFinder;
            }

            @Override
            public String getText(Object element)
            {
                if (source(element) != null)
                    return FLAG_MARK;
                return restriction(element) == null ? "" : ROLE_MARK; //$NON-NLS-1$
            }

            @Override
            public Color getForeground(Object element)
            {
                FormItem item = domainItem(element);
                FormItem source = source(element);
                EObject owner = source;
                if (source == null)
                {
                    RoleRestriction restriction = restriction(element);
                    owner = restriction == null ? null : restriction.owner();
                }
                Display display = Display.getCurrent();
                if (owner == null || owner == item || display == null)
                    return null;
                return display.getSystemColor(SWT.COLOR_DARK_GRAY);
            }

            private FormItem source(Object element)
            {
                FormItem item = domainItem(element);
                return item != null ? sourceFinder.apply(item) : null;
            }

            private RoleRestriction restriction(Object element)
            {
                FormItem item = domainItem(element);
                return item != null ? restrictionFinder.apply(item) : null;
            }
        }

        /**
         * Запоминает текущий элемент дерева формы и восстанавливает его при следующем открытии
         * этой же формы — так же, как {@link BslModulePositionMemoryHook} восстанавливает каретку
         * в модуле. Память переживает перезапуск EDT.
         *
         * <p>Восстановление уступает всему остальному: оно выполняется, только пока в дереве
         * выбран корень «Форма» (или ничего). Если форму открыли сразу на нужном элементе
         * («Показать в форме», переход от свойства) или пользователь успел кликнуть сам,
         * плагин не вмешивается. Запомненного элемента может уже не быть в форме
         * (удалён или переименован) — тогда восстанавливать нечего.
         *
         * <p>Попытки повторяются {@link #MAX_RESTORE_ATTEMPTS} раз: на момент подключения к дереву
         * вход просмотрщика ещё может быть не задан, а выделение корня EDT ставит сама и может
         * сделать это позже нашей первой попытки. Дерево активируется сразу, как только строка
         * найдена.
         *
         * <p><b>Досылка на эскиз формы убрана (issue #543).</b> Раньше выделение досылалось ещё и
         * в нативный визуализатор макета ({@code setDomainSelection}), чтобы там тоже появилась
         * рамка вокруг восстановленного элемента. От этого отказались: рамка не появлялась
         * нестабильно даже при обычном ручном клике по дереву (без всякого участия этого кода) —
         * то есть причина не в тайминге досылки, а в самом нативном визуализаторе/провайдере
         * выделения EDT, вне досягаемости плагина. Попытки нащупать рабочий момент для досылки
         * (ждать {@code hippoSession}, ждать первый {@code SWT.Paint}, толкать раз/повторно)
         * только добавляли лишние полные {@code rebuild()} макета (см.
         * {@code .tmp/temp-logs/макет-превью-rebuild.log} разбор issue #543), не решая проблему.
         * Активации строки в дереве достаточно — так минимум откуда плагин может влиять.
         *
         * <p><b>Не браться за это заново без полной картины.</b> Перепробованы и не помогли:
         * ожидание {@code hippoSession} (готовность сессии раскладки — не значит «нарисовано»);
         * ожидание первого {@code SWT.Paint} на {@code formNativeComposite} (тоже не помогло —
         * баг не в моменте досылки); толчок раз, толчок повторно с разным интервалом (issue #543,
         * несколько итераций в чате) — ни один вариант не убрал нестабильность. Рабочая гипотеза,
         * так и не проверенная: {@code FormMultiControlSelectionProvider.isNewSelection} сверяет
         * новое выделение с уже известным ему и не передаёт дальше, если совпало — похоже, именно
         * поэтому первый клик по строке после открытия формы иногда не подсвечивается (клик на
         * соседнюю и обратно — подсвечивается всегда). Это воспроизводится и БЕЗ участия плагина,
         * чистым ручным кликом — то есть чинить пришлось бы поведение EDT, а не порядок вызовов
         * здесь. Прежде чем возвращаться: подтвердить (или опровергнуть) эту гипотезу — иначе
         * следующая попытка с высокой вероятностью повторит тот же тупик другим способом.
         */
        private static final class SelectionMemory
        {

            /** Пустое значение (корень «Форма» от прежних сеансов): восстанавливать нечего. */
            private static final String ROOT = ""; //$NON-NLS-1$

            private static final EditorMemoryStore STORE =
                new EditorMemoryStore("formItemsSelection.entries", 500); //$NON-NLS-1$

            private static final int MAX_RESTORE_ATTEMPTS = 40;

            private static final int RESTORE_DELAY_MS = 200;

            private SelectionMemory()
            {
            }

            /** Цель задаётся до создания страницы: её штатный gotoSelection получает тот же элемент. */
            static ISelection selectionForOpen(EObject source)
            {
                EObject model = source instanceof com._1c.g5.v8.dt.metadata.mdclass.BasicForm basicForm
                    ? basicForm.getForm() : source;
                if (model != null && model.eIsProxy())
                    model = EcoreUtil.resolve(model, source);
                if (!(model instanceof Form form))
                    return null;
                IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
                IFile file = lookup != null ? lookup.getPlatformResource(form) : null;
                String key = file != null ? file.getFullPath().toString() : EcoreUtil.getURI(form).toString();
                String remembered = STORE.load(key);
                if (remembered == null || ROOT.equals(remembered))
                    return null;
                var contents = form.eAllContents();
                while (contents.hasNext())
                {
                    EObject object = contents.next();
                    if (object instanceof FormItem item && remembered.equals(item.getName()))
                    {
                        return new StructuredSelection(item);
                    }
                }
                return null;
            }

            /** Редакторы, на которые уже поставлен слушатель {@link #primePage}. */
            private static final java.util.Set<FormEditor> PRIMED =
                java.util.Collections.newSetFromMap(new WeakHashMap<>());

            /**
             * Подменяет корень «Форма» запомненным элементом в выделении страницы, пока страница
             * строит свои контролы — чтобы штатный отложенный переход выбрал сразу нужную строку.
             *
             * <p>При построении контролов EDT выбирает в дереве корень, и
             * {@code ForwardsToGlobalSelectionListener} записывает его в выделение страницы
             * ({@code DtGranularEditorPage.activeSelection}). Сразу после построения страница читает
             * это выделение и ставит в очередь {@code asyncExec} свой {@code gotoSelection} с ним;
             * задача выполняется уже после {@link #install} и затирала восстановленную строку корнем
             * (лог 03.10.2026: сброс через 1,4 с после установки).
             *
             * <p>Вмешаться между записью и чтением позволяет то, что
             * {@code page.setActiveSelection} синхронно зовёт {@code DtGranularEditor.setActiveSelection},
             * а тот — {@code firePropertyChange(PROP_INPUT)}. Слушатель работает только до подключения
             * плагина к дереву: дальше корень — уже выбор пользователя.
             */
            static void primePage(FormEditor editor)
            {
                if (!PRIMED.add(editor))
                    return;
                editor.addPropertyListener(new org.eclipse.ui.IPropertyListener()
                {
                    @Override
                    public void propertyChanged(Object source, int propId)
                    {
                        if (propId != org.eclipse.ui.IEditorPart.PROP_INPUT)
                            return;
                        try
                        {
                            FormEditorPage page = findFormPage(editor);
                            if (page == null)
                                return;
                            if (Global.getField(page, "itemsViewer") instanceof TreeViewer viewer //$NON-NLS-1$
                                && viewer.getTree() != null && !viewer.getTree().isDisposed()
                                && viewer.getTree().getData(KEY_HOOKED) != null)
                            {
                                editor.removePropertyListener(this);
                                return;
                            }
                            Object current = Global.getField(page, "activeSelection"); //$NON-NLS-1$
                            boolean root = current instanceof IStructuredSelection structured
                                && structured.getFirstElement() instanceof Form;
                            ISelection remembered = root && !FormElementOpening.hasPending(editor, page)
                                ? selectionForOpen(editor.getForm()) : null;
                            if (remembered != null)
                                page.setActiveSelection(remembered,
                                    com._1c.g5.v8.dt.ui.editor.DtEditorSelectionProcessingPolicy.Immediate);
                        }
                        catch (Exception e)
                        {
                            Global.logError("FormEditorHook.SelectionMemory", "primePage", e); //$NON-NLS-1$ //$NON-NLS-2$
                        }
                    }
                });
            }

            static void install(FormEditor editor, FormEditorPage page, TreeViewer viewer, Tree tree)
            {
                FormItem openingItem = openingItem(editor);
                if (openingItem != null)
                {
                    Object row = findRow(viewer, item -> sameEObject(item, openingItem));
                    if (row != null)
                        viewer.setSelection(new StructuredSelection(row), true);
                }

                String key = formKey(page);
                if (key == null)
                    return;
                String remembered = STORE.load(key);
                // Пока не отработало восстановление — корень не запоминаем (см. remember):
                // это или ещё не наша целевая строка, или транзитный корень EDT при открытии.
                AtomicBoolean restoring = new AtomicBoolean(!FormElementOpening.hasPending(editor, page)
                    && openingItem == null
                    && remembered != null && !ROOT.equals(remembered));
                // Дерево EDT заполняет синхронно при создании страницы. Первая попытка
                // выполняется здесь, до возврата в цикл событий и первой отрисовки дерева.
                if (restoring.get())
                    restore(remembered, viewer, tree, 0, restoring);

                viewer.addSelectionChangedListener(event -> remember(key, viewer, restoring));
                if (openingItem != null && !isRootSelected(viewer))
                    remember(key, viewer, restoring);
                tree.addListener(SWT.FocusOut, event -> STORE.flush());
                tree.addListener(SWT.Dispose, event -> STORE.flush());
            }

            /** Целевой элемент открытия; вложенное свойство EDT относит к содержащему элементу. */
            private static FormItem openingItem(FormEditor editor)
            {
                ISelection selection = editor.getEditorInput().getSelection();
                if (!(selection instanceof IStructuredSelection structured)
                    || !(structured.getFirstElement() instanceof EObject object))
                    return null;
                for (EObject current = object; current != null; current = current.eContainer())
                {
                    if (current instanceof FormVisualEntity)
                        return current instanceof FormItem item ? item : null;
                    // Эти объекты EDT открывает в других списках, а не в дереве элементов.
                    if (current instanceof FormAttribute || current instanceof FormCommand
                        || current instanceof FormParameter)
                        return null;
                }
                return null;
            }

            private static void remember(String key, TreeViewer viewer, AtomicBoolean restoring)
            {
                // Пустое выделение бывает и при перестроении дерева — забывать элемент из-за
                // такого «мигания» нельзя, поэтому пустое выделение просто игнорируется.
                if (!(viewer.getSelection() instanceof IStructuredSelection structured)
                    || structured.isEmpty())
                    return;
                FormItem item = domainItem(structured.getFirstElement());
                String name = item != null ? item.getName() : null;
                if (name == null || name.isBlank())
                {
                    // Пока идёт восстановление, корень — транзитное состояние EDT при открытии,
                    // а не осознанный выбор пользователя: запись затёрла бы запомненный элемент
                    // раньше, чем тот успеет восстановиться (см. install/restore).
                    if (restoring.get())
                        return;
                    // Иначе пользователь сам вернулся к корню — это и есть его выбор, запоминаем
                    // как ROOT, а не оставляем прежний (некорневой) элемент в памяти навсегда.
                    STORE.updateMemory(key, ROOT);
                    return;
                }
                restoring.set(false);
                STORE.updateMemory(key, name);
            }

            private static void restore(String name, TreeViewer viewer, Tree tree, int attempt,
                AtomicBoolean restoring)
            {
                if (tree.isDisposed())
                    return;
                if (!isRootSelected(viewer))
                    return;
                Object row = findRow(viewer, item -> name.equals(item.getName()));
                if (row != null)
                {
                    viewer.setSelection(new StructuredSelection(row), true);
                    restoring.set(false);
                    return;
                }
                if (attempt < MAX_RESTORE_ATTEMPTS)
                    Display.getDefault().timerExec(RESTORE_DELAY_MS,
                        () -> restore(name, viewer, tree, attempt + 1, restoring));
                else
                    restoring.set(false);
            }

            /** {@code true}, пока выбран корень «Форма» или не выбрано ничего. */
            private static boolean isRootSelected(TreeViewer viewer)
            {
                if (!(viewer.getSelection() instanceof IStructuredSelection structured)
                    || structured.isEmpty())
                    return true;
                return domainItem(structured.getFirstElement()) == null;
            }

            /** Ключ формы в памяти — путь её файла в рабочей области (уникален и между проектами). */
            private static String formKey(FormEditorPage page)
            {
                try
                {
                    Object lookup = Global.getField(page, "resourceLookup"); //$NON-NLS-1$
                    Form model = page.getModel();
                    if (model == null)
                        return null;
                    if (lookup instanceof IResourceLookup resourceLookup)
                    {
                        IFile file = resourceLookup.getPlatformResource(model);
                        if (file != null)
                            return file.getFullPath().toString();
                    }
                    // Запасной ключ: URI ресурса формы. Он тоже уникален для формы и отличается
                    // у разных проектов, просто менее нагляден в настройках.
                    URI uri = EcoreUtil.getURI(model);
                    return uri != null ? uri.toString() : null;
                }
                catch (Exception ignored)
                {
                    return null;
                }
            }
        }

        private ItemsTree()
        {
        }
    }

    // -----------------------------------------------------------------------
    // Страница «Условное оформление» редактора формы (AppearancePage)
    // -----------------------------------------------------------------------

    /**
     * Добавляет в правую верхнюю группу вкладок редактора формы страницу
     * «Условное оформление» — тот же редактор, что открывается гиперссылкой «Открыть»
     * у свойства «Условное оформление», но всегда под рукой и с отбором по текущему
     * элементу дерева формы.
     *
     * <p><b>Как это устроено.</b> Штатный редактор — виджет
     * {@code com._1c.g5.v8.dt.dcs.ui.settings.conditional.ConditionalAppearance}; всё, что ему
     * нужно, отдаёт {@code FormConditionalAppearanceSettingsService}
     * (пакет не экспортирован — отсюда вызовы через {@link Global#invoke}). Сервис —
     * <b>одиночка</b>: {@code start} кладёт рабочую копию условного оформления в свой локальный
     * контекст BM под именем {@code @@@FORM.CAS@@@} и падает с {@code AssertionError}, если такой
     * объект уже есть. Поэтому страница держит сервис запущенным только пока она выбрана и
     * редактор активен: как только пользователь уходит в панель «Свойства» (а иначе до
     * гиперссылки «Открыть» не добраться) или на другую вкладку, сервис останавливается и
     * штатный диалог открывается как обычно.
     *
     * <p><b>Сохранение.</b> Виджет правит рабочую копию, а не модель формы. Изменения переносятся
     * в модель тем же способом, что и при нажатии «ОК» в штатном диалоге
     * ({@code FormConditionalAppearanceComponent}): клон рабочей копии либо присоединяется как
     * внешнее свойство формы (если условного оформления ещё не было), либо его элементы
     * замещают элементы имеющегося. Перенос идёт по любому изменению рабочей копии
     * (с задержкой {@link #COMMIT_DELAY_MS}) и при остановке сервиса.
     *
     * <p><b>Отбор.</b> Пока в дереве элементов выбран элемент, в списке видны только элементы
     * оформления, ссылающиеся на него в «Оформляемых полях»; на корне («Форма») отбора нет.
     * При добавлении элемента оформления с наложенным отбором текущий элемент формы сразу
     * попадает в его «Оформляемые поля» — иначе новая строка тут же исчезла бы из отбора.
     *
     * <p><b>Сервис-одиночка.</b> Редактор оформления в EDT один на процесс ({@code @@@FORM.CAS@@@}).
     * При открытии страницы в активном редакторе формы сервис автоматически отбирается у других
     * редакторов форм, где страница УО ещё держала его.
     */
    private static final class AppearancePage
    {
        private static final String KEY_PAGE = "tormozit.formAppearancePage"; //$NON-NLS-1$

        private static final String TAB_TITLE = "Условное оформление"; //$NON-NLS-1$

        /** Значок вкладки — тот же, что у страницы «Условное оформление» конструктора СКД. */
        private static final String TAB_IMAGE = "com._1c.g5.v8.dt.dcs.ui/obj16/Appearance.png"; //$NON-NLS-1$

        /** Пакет не экспортирован — сервис доступен только рефлексией. */
        private static final String SERVICE_CLASS =
            "com._1c.g5.v8.dt.form.ui.aef.swt.views.FormConditionalAppearanceSettingsService"; //$NON-NLS-1$

        /** Имя объекта рабочей копии в BM (константа сервиса) — по нему видно, что он занят. */
        private static final String SETTINGS_FQN = "@@@FORM.CAS@@@"; //$NON-NLS-1$

        /** Подпись свойства формы, чья гиперссылка открывает штатный редактор оформления. */
        private static final String[] APPEARANCE_PROPERTY_LABELS =
            { "Условное оформление", "Conditional appearance" }; //$NON-NLS-1$ //$NON-NLS-2$

        private static final int RETRY_DELAY_MS = 200;

        private static final int MAX_ATTEMPTS = 100;

        /** Задержка переноса правок в модель формы — правки идут пачками. */
        private static final int COMMIT_DELAY_MS = 400;

        /** Все живые страницы УО — чтобы отобрать сервис у неактивного редактора формы. */
        private static final Set<AppearancePage> INSTANCES =
            Collections.newSetFromMap(new WeakHashMap<>());

        /** Штатная команда кнопки «Добавить» в редакторе условного оформления. */
        private static final String ADD_COMMAND =
            "com._1c.g5.v8.dt.dcs.ui.settings.conditional.add"; //$NON-NLS-1$

        /** Штатные команды «Включить все» / «Выключить все» контекстного меню списка. */
        private static final String MARK_ALL_COMMAND = "com._1c.g5.v8.dt.dcs.ui.settings.markAll"; //$NON-NLS-1$

        private static final String UNMARK_ALL_COMMAND =
            "com._1c.g5.v8.dt.dcs.ui.settings.unmarkAll"; //$NON-NLS-1$

        private final FormEditorPage page;

        private final CTabFolder folder;

        private Composite host;

        private CTabItem tab;

        private Label message;

        private Composite editor;

        private Object service;

        private Adapter changeAdapter;

        /** Слушатель асинхронных BM-событий рабочей копии — см. {@link #hookBmChanges()}. */
        private IBmAsyncEventListener bmChangeListener;

        private IExecutionListener addCommandListener;

        /** Защита от двойного срабатывания (тулбар + ICommandService). */
        private long lastAddHandledAtMs;

        private boolean commitScheduled;

        /** Имя выбранного элемента дерева формы; {@code null} — корень, отбора нет. */
        private String filterName;

        /**
         * Связь списка с текущим элементом дерева формы: включена — виден только его отбор,
         * выключена — весь список. Переключатель на тулбаре списка, по умолчанию включён.
         */
        private boolean linkToCurrentItem = true;

        private IAction linkAction;

        /** Активации своих обработчиков «Включить все» / «Выключить все». */
        private List<IHandlerActivation> markActivations;

        static void install()
        {
            trackFormEditors(AppearancePage::attach);
        }

        private static void attach(FormEditor editor)
        {
            attach(editor, 0);
        }

        private static void attach(FormEditor editor, int attempt)
        {
            try
            {
                FormEditorPage page = findFormPage(editor);
                Control attributes = formViewerControl(page, "attributesViewer"); //$NON-NLS-1$
                CTabItem attributesTab = formOwnerTab(attributes, null);
                CTabFolder folder = attributesTab != null ? attributesTab.getParent() : null;
                if (folder == null || folder.isDisposed())
                {
                    scheduleRetry(editor, attempt);
                    return;
                }
                if (folder.getData(KEY_PAGE) instanceof AppearancePage existing)
                {
                    existing.refreshState("редактор формы получил событие части"); //$NON-NLS-1$
                    return;
                }
                AppearancePage instance = new AppearancePage(page, folder);
                folder.setData(KEY_PAGE, instance);
                instance.createTab();
            }
            catch (Exception e)
            {
                Global.logError("FormEditorHook.AppearancePage", "attach", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private static void scheduleRetry(FormEditor editor, int attempt)
        {
            if (attempt >= MAX_ATTEMPTS || editor.getSite() == null)
                return;
            Display.getDefault().timerExec(RETRY_DELAY_MS, () -> attach(editor, attempt + 1));
        }

        private AppearancePage(FormEditorPage page, CTabFolder folder)
        {
            this.page = page;
            this.folder = folder;
            INSTANCES.add(this);
        }

        // -------------------------------------------------------------------
        // Вкладка и её жизненный цикл
        // -------------------------------------------------------------------

        private void createTab()
        {
            host = new Composite(folder, SWT.NONE);
            host.setLayout(new FillLayout());

            tab = new CTabItem(folder, SWT.NONE);
            tab.setText(TAB_TITLE);
            tab.setImage(UiPlugin.getImage(TAB_IMAGE));
            tab.setControl(host);
            // Штатный FormEditorPage$5 на выборе вкладки читает Supplier из getData()
            // и зовёт get() → StructuredViewer для repositionForSearching. Без него — NPE.
            tab.setData((Supplier<StructuredViewer>) this::viewerForStockTabSelection);
            host.setData(DATA_TAB_ITEM, tab);

            folder.addListener(SWT.Selection, event -> refreshState("выбор вкладки")); //$NON-NLS-1$
            folder.addListener(SWT.Paint, event -> refreshTabTitle());
            host.addDisposeListener(event -> {
                INSTANCES.remove(this);
                release("удаление страницы"); //$NON-NLS-1$
            });
            refreshTabTitle();

            hookEditorActivation();
            hookItemsSelection();
            hookStockLinkClick();
        }

        /**
         * Viewer для штатного слушателя выбора вкладки {@code FormEditorPage$5}. Пока редактор
         * оформления ещё не создан — отдаём {@code attributesViewer} той же полосы вкладок
         * (он всегда есть к моменту клика).
         */
        private StructuredViewer viewerForStockTabSelection()
        {
            Viewer own = appearanceViewer();
            if (own instanceof StructuredViewer structured)
            {
                Control control = structured.getControl();
                if (control != null && !control.isDisposed())
                    return structured;
            }
            Object attributes = Global.getField(page, "attributesViewer"); //$NON-NLS-1$
            if (attributes instanceof StructuredViewer structured)
            {
                Control control = structured.getControl();
                if (control != null && !control.isDisposed())
                    return structured;
            }
            // Не должно случаться на живой странице формы; штатный код всё равно упадёт на null.
            return null;
        }

        /**
         * Щелчок по гиперссылке свойства «Условное оформление» в панели «Свойства» освобождает
         * сервис-одиночку ДО того, как щелчок дойдёт до самой гиперссылки: иначе штатный
         * {@code start} упрётся в занятый {@code @@@FORM.CAS@@@} и диалог не откроется. Фильтр
         * {@link Display} получает событие раньше виджета.
         *
         * <p>Проверяется попадание именно в поле этого свойства, а не «щелчок мимо страницы»:
         * иначе виджет пересоздавался бы от любого клика в панели. Обратно страница
         * восстанавливается по активации окна, то есть после закрытия диалога.
         */
        private void hookStockLinkClick()
        {
            Display display = host.getDisplay();
            Listener filter = event -> {
                if (service == null || !(event.widget instanceof Control control)
                    || control.isDisposed())
                    return;
                String property = PropertySheetActivePropertyHook.valuePropertyNameAt(control,
                    control.toDisplay(event.x, event.y));
                if (property == null || !isAppearanceProperty(property))
                    return;
                release("щелчок по гиперссылке штатного редактора оформления"); //$NON-NLS-1$
            };
            display.addFilter(SWT.MouseDown, filter);
            host.addDisposeListener(event -> {
                if (!display.isDisposed())
                    display.removeFilter(SWT.MouseDown, filter);
            });
        }

        private static boolean isAppearanceProperty(String label)
        {
            for (String candidate : APPEARANCE_PROPERTY_LABELS)
            {
                if (candidate.equalsIgnoreCase(label.trim()))
                    return true;
            }
            return false;
        }

        /**
         * Сервис-одиночка отпускается, как только редактор перестаёт быть активной частью:
         * гиперссылка «Открыть» в панели «Свойства» доступна только после ухода из редактора,
         * и к моменту её нажатия сервис уже свободен.
         */
        private void hookEditorActivation()
        {
            IWorkbenchPartSite site = page.getSite();
            IWorkbenchPage workbenchPage = site != null ? site.getPage() : null;
            if (workbenchPage == null)
                return;
            IPartListener2 listener = new IPartListener2()
            {
                @Override public void partActivated(IWorkbenchPartReference ref)
                {
                    refreshState("активирована часть " + ref.getId()); //$NON-NLS-1$
                }
                @Override public void partDeactivated(IWorkbenchPartReference ref)  {}
                @Override public void partHidden(IWorkbenchPartReference ref)       { releaseOwn(ref); }
                @Override public void partClosed(IWorkbenchPartReference ref)       { releaseOwn(ref); }
                @Override public void partOpened(IWorkbenchPartReference ref)       {}
                @Override public void partBroughtToTop(IWorkbenchPartReference ref) {}
                @Override public void partVisible(IWorkbenchPartReference ref)      {}
                @Override public void partInputChanged(IWorkbenchPartReference r)   {}

                /** Отпускать редактор оформления — только когда уходит наш собственный редактор. */
                private void releaseOwn(IWorkbenchPartReference ref)
                {
                    IWorkbenchPartSite own = page.getSite();
                    if (own != null && ref != null && ref.getPart(false) == own.getPart())
                        release("редактор формы скрыт или закрыт"); //$NON-NLS-1$
                }
            };
            workbenchPage.addPartListener(listener);
            host.addDisposeListener(event -> workbenchPage.removePartListener(listener));

            // Закрытие штатного диалога возвращает активность окну редактора — по этому событию
            // страница и восстанавливает свой редактор оформления.
            Shell shell = site.getShell();
            if (shell != null && !shell.isDisposed())
            {
                Listener activated =
                    event -> shell.getDisplay().asyncExec(() -> refreshState("активировано окно")); //$NON-NLS-1$
                shell.addListener(SWT.Activate, activated);
                host.addDisposeListener(event -> {
                    if (!shell.isDisposed())
                        shell.removeListener(SWT.Activate, activated);
                });
            }

        }

        private void hookItemsSelection()
        {
            if (!(Global.getField(page, "itemsViewer") instanceof TreeViewer viewer)) //$NON-NLS-1$
                return;
            viewer.addSelectionChangedListener(event -> onElementSelected(event.getStructuredSelection()));
            // Инициализировать отбор из текущего выделения дерева — не ждать следующего щелчка.
            onElementSelected(viewer.getStructuredSelection());
        }

        private void onElementSelected(IStructuredSelection selection)
        {
            Object element = selection != null && selection.size() == 1 ? selection.getFirstElement() : null;
            FormItem item = ItemsTree.domainItem(element);
            String name = item != null ? item.getName() : null;
            if (java.util.Objects.equals(name, filterName))
                return;
            filterName = name == null || name.isBlank() ? null : name;
            // Без связи с текущим элементом списку от смены элемента ничего не нужно: отбора
            // нет, а лишний refresh() вьюера сбрасывал бы выделение связанных строк — JFace
            // восстанавливает выделение через TableEx.setSelection, а тот выделяет только
            // первую строку (см. selectLinkedItems).
            if (linkToCurrentItem)
                refreshFilter();
            refreshTabTitle();
        }

        /**
         * Число строк списка в заголовке вкладки — как в заголовках вкладок «Реквизиты»,
         * «Команды», «Параметры» ({@link TabCounts}). С наложенным отбором это число элементов
         * оформления текущего элемента формы, на корне — все. Считается по модели, а не по
         * виджету: заголовок верен и до первого открытия страницы.
         */
        private void refreshTabTitle()
        {
            if (tab == null || tab.isDisposed())
                return;
            int count = 0;
            try
            {
                // Пока страница открыта, правки живут в рабочей копии — считаем по ней,
                // иначе заголовок отставал бы от списка на задержку переноса правок.
                DataCompositionConditionalAppearance appearance = workingCopy();
                if (appearance == null)
                {
                    Form form = page.getModel();
                    appearance = form != null && !form.eIsProxy() ? form.getConditionalAppearance() : null;
                }
                if (appearance != null && !appearance.eIsProxy())
                    count = ItemsTree.countReferences(appearance, linkToCurrentItem ? filterName : null);
            }
            catch (RuntimeException e)
            {
                return;
            }
            String text = TAB_TITLE + " " + count; //$NON-NLS-1$
            if (!text.equals(tab.getText()))
                tab.setText(text);
        }

        /** Страница видна и редактор активен — редактор оформления нужен; иначе он отпускается. */
        private void refreshState(String reason)
        {
            if (host == null || host.isDisposed())
                return;
            boolean active = isActive();
            boolean alive = editor != null && !editor.isDisposed();
            if (active && alive)
            {
                // Провайдер настроек СКД глобальный: штатный диалог по гиперссылке «Открыть»
                // переставляет его на себя, а после закрытия он остаётся указывать на удалённый
                // виджет — тогда у списков в диалогах нашей страницы пропадают доступные поля.
                // Возвращаем указатель на свой виджет при каждой активации; сам виджет живёт.
                if (editor instanceof ConditionalAppearance appearance)
                    DcsUiUtil.setSettingsProvider(appearance);
                return;
            }
            if (!active && !alive)
                return; // состояние уже нужное — ни создавать, ни удалять нечего
            if (active)
                ensureEditor();
            else
                release(reason);
        }

        /**
         * Страница должна показывать редактор оформления: её вкладка выбрана <b>и</b> этот
         * редактор формы — активный редактор workbench.
         *
         * <p>Без проверки активного редактора две формы с выбранной вкладкой УО обе считали бы
         * себя активными: при переключении «туда-обратно» слушатели частей гонялись бы за
         * сервисом-одиночкой, и в итоге он оставался у фоновой формы.
         *
         * <p>Смотрим именно {@link IWorkbenchPage#getActiveEditor()}, а не активную часть:
         * фокус в панели «Свойства» не должен отпускать сервис (иначе ломается сценарий со
         * штатной гиперссылкой «Открыть»). Отпуск по гиперссылке — {@link #hookStockLinkClick}.
         */
        private boolean isActive()
        {
            if (folder.isDisposed() || folder.getSelection() != tab
                || host == null || host.isDisposed())
                return false;
            IWorkbenchPartSite site = page.getSite();
            if (site == null)
                return false;
            IWorkbenchPage workbenchPage = site.getPage();
            return workbenchPage != null && workbenchPage.getActiveEditor() == site.getPart();
        }

        // -------------------------------------------------------------------
        // Редактор оформления
        // -------------------------------------------------------------------

        private void ensureEditor()
        {
            if (editor != null && !editor.isDisposed())
                return;
            Class<?> serviceClass = serviceClass();
            if (serviceClass == null)
            {
                return;
            }
            // Сервис один на процесс: забираем его у других редакторов форм, где страница УО
            // ещё держала виджет. Штатный диалог по гиперссылке «Открыть» — не наша страница,
            // его не трогаем (тогда isServiceBusy останется true).
            releaseOtherAppearancePages();
            if (isServiceBusy())
            {
                showMessage("Редактор условного оформления сейчас открыт в другом окне." //$NON-NLS-1$
                    + " Закройте его, чтобы работать здесь."); //$NON-NLS-1$
                return;
            }
            if (!startService(serviceClass))
            {
                showMessage("Не удалось открыть редактор условного оформления."); //$NON-NLS-1$
                return;
            }
            clearMessage();
            editor = createAppearanceControl();
            if (editor == null)
            {
                release("виджет не создался"); //$NON-NLS-1$
                showMessage("Не удалось открыть редактор условного оформления."); //$NON-NLS-1$
                return;
            }
            host.layout();
            ConditionalAppearanceCellStyle.attach(editor);
            refreshFilter();
            hookDrop();
            hookWorkingCopyChanges();
            hookAddCommand();
            hookBmChanges();
            installLinkToggle();
            installMarkHandlers();
        }

        /**
         * Свои обработчики команд «Включить все» / «Выключить все» для списка оформления.
         *
         * <p>Штатный {@code SettingsMarkAllHandler} работает только внутри редактора схемы СКД:
         * он берёт {@code DtHandlerUtil.getActiveEditor(event, DataCompositionSchemaEditor.class)}
         * и у него же спрашивает editing-контекст. В редакторе формы активный редактор другой —
         * контекст брать не у кого, и команды молча ничего не делают.
         *
         * <p>Обработчики активны только пока ввод в самом списке — иначе они перехватывали бы
         * эти же команды у других списков СКД (сервис-провайдер настроек глобальный).
         */
        private void installMarkHandlers()
        {
            if (markActivations != null && !markActivations.isEmpty())
                return;
            IWorkbenchPartSite site = page.getSite();
            IHandlerService handlers = site != null ? site.getService(IHandlerService.class) : null;
            if (handlers == null)
                return;
            markActivations = new ArrayList<>();
            markActivations.add(handlers.activateHandler(MARK_ALL_COMMAND, new MarkAllHandler(true)));
            markActivations.add(handlers.activateHandler(UNMARK_ALL_COMMAND, new MarkAllHandler(false)));
            host.addDisposeListener(event -> {
                for (IHandlerActivation activation : markActivations)
                    handlers.deactivateHandler(activation);
                markActivations.clear();
            });
        }

        /** Обработчик «Включить все» / «Выключить все», активный только при вводе в списке. */
        private final class MarkAllHandler
            extends AbstractHandler
        {
            private final boolean use;

            MarkAllHandler(boolean use)
            {
                this.use = use;
            }

            @Override
            public boolean isEnabled()
            {
                Control control = appearanceGridControl();
                if (control == null)
                    return false;
                Control focus = control.getDisplay().getFocusControl();
                while (focus != null)
                {
                    if (focus == control)
                        return true;
                    focus = focus.getParent();
                }
                return false;
            }

            @Override
            public Object execute(ExecutionEvent event)
            {
                setUseForVisibleItems(use);
                return null;
            }
        }

        /**
         * Ставит или снимает пометку у всех строк, которые сейчас видны в списке (с учётом
         * отбора по текущему элементу формы). Рабочая копия — BM-объект, поэтому правка идёт
         * в editing-контексте сервиса.
         */
        private void setUseForVisibleItems(boolean use)
        {
            List<DataCompositionConditionalAppearanceItem> targets = visibleItems();
            if (targets.isEmpty())
                return;
            Object context = service != null ? Global.invoke(service, "getEditingContext") : null; //$NON-NLS-1$
            try
            {
                if (context instanceof IBmEditingContext editingContext)
                {
                    editingContext.execute(new AbstractBmTask<Void>("Comfort: пометки условного оформления") //$NON-NLS-1$
                    {
                        @Override
                        public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                        {
                            for (DataCompositionConditionalAppearanceItem item : targets)
                                transactionItem(transaction, item).setUse(use);
                            return null;
                        }
                    });
                }
                else
                {
                    for (DataCompositionConditionalAppearanceItem item : targets)
                        item.setUse(use);
                }
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.AppearancePage", "setUseForVisibleItems", e); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            Viewer viewer = appearanceViewer();
            if (viewer != null)
                viewer.refresh();
            scheduleCommit();
        }

        private static DataCompositionConditionalAppearanceItem transactionItem(
            IBmTransaction transaction, DataCompositionConditionalAppearanceItem item)
        {
            try
            {
                EObject tx = transaction.toTransactionObject(item);
                if (tx instanceof DataCompositionConditionalAppearanceItem transactional)
                    return transactional;
            }
            catch (RuntimeException ignored)
            {
                // объект уже из локального контекста
            }
            return item;
        }

        /** Строки, видимые в списке: с наложенной связью — только связанные, иначе все. */
        private List<DataCompositionConditionalAppearanceItem> visibleItems()
        {
            if (linkToCurrentItem && filterName != null)
                return linkedItems(filterName);
            DataCompositionConditionalAppearance appearance = workingCopy();
            List<DataCompositionConditionalAppearanceItem> all = new ArrayList<>();
            if (appearance != null && !appearance.eIsProxy())
            {
                for (DataCompositionConditionalAppearanceItem item : appearance.getItems())
                {
                    if (item != null)
                        all.add(item);
                }
            }
            return all;
        }

        /**
         * Переключатель «Связать с текущим элементом» на тулбаре списка оформления. Включён —
         * в списке только элементы оформления выбранного элемента дерева формы; выключен —
         * виден весь список, а двойной клик по колонке «Условное оформление» в дереве выделяет
         * в списке связанные строки ({@link #selectLinkedItems}).
         *
         * <p>Кнопка добавляется в штатный {@link ToolBarManager} виджета и живёт ровно столько
         * же, сколько сам виджет (он пересоздаётся при каждой активации страницы), поэтому
         * состояние хранится в поле страницы, а не в кнопке.
         */
        private void installLinkToggle()
        {
            if (!(editor instanceof ConditionalAppearance appearance)
                || !(Global.getField(appearance, "manager") instanceof ToolBarManager manager)) //$NON-NLS-1$
                return;
            ToolBar toolBar = manager.getControl();
            if (toolBar == null || toolBar.isDisposed())
                return;
            linkAction = new Action("", IAction.AS_CHECK_BOX) //$NON-NLS-1$
            {
                @Override
                public void run()
                {
                    linkToCurrentItem = isChecked();
                    refreshFilter();
                    refreshTabTitle();
                }
            };
            linkAction.setChecked(linkToCurrentItem);
            linkAction.setToolTipText(TooltipText.wrap(toolBar,
                "Связать с текущим элементом — показывать только элементы оформления," //$NON-NLS-1$
                    + " ссылающиеся на выбранный элемент дерева формы" //$NON-NLS-1$
                    + Global.pluginSignForTooltip()));
            ISharedImages images = PlatformUI.getWorkbench().getSharedImages();
            linkAction.setImageDescriptor(images.getImageDescriptor(ISharedImages.IMG_ELCL_SYNCED));
            linkAction.setDisabledImageDescriptor(
                images.getImageDescriptor(ISharedImages.IMG_ELCL_SYNCED_DISABLED));
            manager.add(new Separator());
            manager.add(linkAction);
            manager.update(true);
            Composite toolBarParent = toolBar.getParent();
            if (toolBarParent != null && !toolBarParent.isDisposed())
                toolBarParent.layout(true, true);
        }

        /**
         * Отпускает сервис УО во всех остальных редакторах форм. Правки той страницы
         * успевают уйти в модель ({@link #release} → {@code commitNow}).
         */
        private void releaseOtherAppearancePages()
        {
            for (AppearancePage other : new ArrayList<>(INSTANCES))
            {
                if (other == this || other.service == null)
                    continue;
                other.release("УО открыт в другом редакторе формы"); //$NON-NLS-1$
                other.showMessage("Редактор условного оформления перенесён в другую форму." //$NON-NLS-1$
                    + " Выберите эту вкладку снова, чтобы вернуть его сюда."); //$NON-NLS-1$
            }
        }

        private void release(String reason)
        {
            if (service == null)
                return;
            commitNow();
            unhookAddCommand();
            unhookWorkingCopyChanges();
            unhookBmChanges();
            disposeEditorWidget();
            editor = null;
            // discard() выполняет «Detach Form DataCompositionSettings» и закрывает контекст BM
            // — без него объект
            // рабочей копии остаётся в модели, и штатный диалог по гиперссылке «Открыть» падает на
            // проверке «Model shouldn't contain object registered with @@@FORM.CAS@@@ fqn».
            // stop() же только обнуляет ссылку на сервис-одиночку и ничего не освобождает.
            Global.invoke(service, "discard"); //$NON-NLS-1$
            Class<?> serviceClass = serviceClass();
            if (serviceClass != null)
                Global.invoke(serviceClass, "stop"); //$NON-NLS-1$
            service = null;
        }

        /**
         * Удаление виджета редактора оформления.
         *
         * <p>{@code TableEx.dispose} освобождает свой {@link DropTarget} уже из слушателя
         * {@code Dispose} контрола: {@code DropTarget.onDispose} вызывает
         * {@code control.removeListener}, а контрол к этому моменту disposed —
         * {@code SWTException: Widget is disposed}. SWT через {@code ExceptionStash} сразу отдаёт
         * её в handler Display («Unhandled event loop exception»), поэтому обычный
         * {@code try/catch} вокруг {@code editor.dispose()} её не глушит. Снимаем
         * {@code DropTarget} сами, пока контролы ещё живы.
         */
        private void disposeEditorWidget()
        {
            if (editor == null || editor.isDisposed())
                return;
            disposeDropTargets(editor);
            try
            {
                editor.dispose();
            }
            catch (SWTException | SWTError e)
            {
                Global.logError("FormEditorHook.AppearancePage", "dispose", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /**
         * Рекурсивно освобождает {@link DropTarget} у контрола и потомков, пока виджеты живы.
         * Иначе штатный {@code TableEx.dispose} падает на {@code removeListener} у disposed-контрола.
         */
        private static void disposeDropTargets(Control root)
        {
            if (root == null || root.isDisposed())
                return;
            if (root instanceof Composite composite)
            {
                Control[] children = composite.getChildren();
                for (int i = children.length - 1; i >= 0; i--)
                    disposeDropTargets(children[i]);
            }
            Object data = root.getData(DND.DROP_TARGET_KEY);
            if (!(data instanceof DropTarget target) || target.isDisposed())
                return;
            try
            {
                target.dispose();
            }
            catch (SWTException | SWTError ignored)
            {
                // контрол уже уходит — дальше ловить нечего
            }
        }

        private Class<?> serviceClass()
        {
            try
            {
                return FormEditorPage.class.getClassLoader().loadClass(SERVICE_CLASS);
            }
            catch (ClassNotFoundException | LinkageError e)
            {
                Global.logError("FormEditorHook.AppearancePage", "serviceClass", e); //$NON-NLS-1$ //$NON-NLS-2$
                return null;
            }
        }

        /** Рабочая копия уже в модели — сервис занят штатным диалогом (или другой формой). */
        private boolean isServiceBusy()
        {
            IBmModel model = page.getBmModel();
            Object engine = model != null ? Global.invoke(model, "getEngine") : null; //$NON-NLS-1$
            return engine != null && Global.invoke(engine, "getTopObjectByFqn", SETTINGS_FQN) != null; //$NON-NLS-1$
        }

        private boolean startService(Class<?> serviceClass)
        {
            Form form = page.getModel();
            IV8Project v8project = v8project(form);
            if (form == null || v8project == null)
                return false;
            Object mdTypeIndex = edtService("com._1c.g5.v8.dt.md.typeinfo.IMdTypeIndex"); //$NON-NLS-1$
            Object indexManager = edtService("com._1c.g5.v8.dt.bm.index.emf.IBmEmfIndexManager"); //$NON-NLS-1$
            Object presentation = edtService("com._1c.g5.v8.dt.md.ui.presentation.IPresentationService"); //$NON-NLS-1$
            if (mdTypeIndex == null || indexManager == null || presentation == null)
                return false;
            try
            {
                Global.invoke(serviceClass, "start", v8project, form, form.getConditionalAppearance(), //$NON-NLS-1$
                    version(form), languageCode(v8project), page.getMappingController(),
                    mdTypeIndex, indexManager, presentation);
            }
            catch (RuntimeException | AssertionError e)
            {
                Global.logError("FormEditorHook.AppearancePage", "start", e); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
            service = Global.invoke(serviceClass, "getActive"); //$NON-NLS-1$
            return service != null;
        }

        private Composite createAppearanceControl()
        {
            if (!(service instanceof IDcsSettingsProvider provider))
                return null;
            Object current = Global.invoke(service, "getCurrentObject"); //$NON-NLS-1$
            if (!(current instanceof EObject modelObject))
                return null;
            ConditionalAppearance appearance = new ConditionalAppearance(host, SWT.NONE, false, provider,
                modelObject, false, DcsAvailableSettingsSourceForSchema.FieldUse.eFormField,
                FormAppearanceParameters.class, !page.isReadOnly());
            // Провайдер настроек СКД — глобальный и должен указывать на САМ виджет, а не на сервис
            // (так делает штатный SwtConditionalAppearanceView). С сервисом в этой роли у списка
            // отваливается редактирование ячеек и не открывается диалог «Оформление».
            DcsUiUtil.setSettingsProvider(appearance);
            return appearance;
        }

        private IV8Project v8project(Form form)
        {
            Object manager = Global.getField(page, "v8projectManager"); //$NON-NLS-1$
            return manager instanceof IV8ProjectManager projectManager && form != null
                ? projectManager.getProject(form) : null;
        }

        private Version version(Form form)
        {
            Object support = Global.getField(page, "versionSupport"); //$NON-NLS-1$
            return support instanceof IRuntimeVersionSupport versionSupport
                ? versionSupport.getRuntimeVersion(form) : null;
        }

        private String languageCode(IV8Project v8project)
        {
            Object manager = Global.getField(page, "languageManager"); //$NON-NLS-1$
            return manager instanceof IEditingLanguageManager languageManager
                ? languageManager.getEditingLanguageCode(v8project.getDtProject()) : null;
        }

        private static Object edtService(String className)
        {
            try
            {
                Class<?> serviceInterface = FormEditorPage.class.getClassLoader().loadClass(className);
                return ServiceAccess.get(serviceInterface);
            }
            catch (ClassNotFoundException | LinkageError e)
            {
                return null;
            }
        }

        // -------------------------------------------------------------------
        // Отбор по текущему элементу формы
        // -------------------------------------------------------------------

        private void refreshFilter()
        {
            Viewer viewer = appearanceViewer();
            if (!(viewer instanceof StructuredViewer structured)
                || structured.getControl() == null || structured.getControl().isDisposed())
                return;
            for (ViewerFilter existing : structured.getFilters())
            {
                if (existing instanceof ElementFilter)
                    structured.removeFilter(existing);
            }
            if (filterName != null && linkToCurrentItem)
                structured.addFilter(new ElementFilter(filterName));
            structured.refresh();
        }

        /**
         * Выделяет в списке оформления все строки, связанные с текущим элементом дерева формы
         * (двойной клик по колонке «Условное оформление» при выключенной связи); прежнее
         * выделение сбрасывается.
         *
         * <p>Список — штатный {@code TableExViewer} над nebula-{@code Grid} в режиме выделения
         * ячеек, а {@code TableEx.setSelection(TableExItem[])} выделяет только первую строку.
         * Поэтому первую строку ставим штатным путём (он же выбирает колонку выделения), а
         * остальные добавляем ячейками прямо в {@code Grid}: несколько ячеек он принимает только
         * при {@code GridSelectionType.MULTI}, поэтому тип переключается на время вызова и
         * возвращается обратно — мышь и клавиатура в списке работают как в штатном.
         */
        private void selectLinkedItems()
        {
            if (!(appearanceViewer() instanceof StructuredViewer viewer)
                || viewer.getControl() == null || viewer.getControl().isDisposed())
                return;
            List<DataCompositionConditionalAppearanceItem> linked = linkedItems(filterName);
            if (linked.isEmpty())
            {
                viewer.setSelection(StructuredSelection.EMPTY, false);
                return;
            }
            viewer.setSelection(new StructuredSelection(linked.get(0)), true);
            Object grid = linked.size() > 1 ? Global.invoke(viewer, "getGrid") : null; //$NON-NLS-1$
            if (grid == null)
                return;
            int column = anchorColumn(grid);
            List<Point> cells = new ArrayList<>();
            for (DataCompositionConditionalAppearanceItem item : linked)
            {
                for (Integer row : gridRows(grid, viewer.testFindItem(item)))
                    cells.add(new Point(column, row.intValue()));
            }
            if (cells.size() < 2)
                return;
            selectGridCells(grid, cells.toArray(new Point[0]));
            Global.invoke(grid, "showSelection"); //$NON-NLS-1$
        }

        /** Элементы оформления, ссылающиеся на элемент формы {@code name}. */
        private List<DataCompositionConditionalAppearanceItem> linkedItems(String name)
        {
            List<DataCompositionConditionalAppearanceItem> linked = new ArrayList<>();
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (name == null || appearance == null || appearance.eIsProxy())
                return linked;
            for (DataCompositionConditionalAppearanceItem item : appearance.getItems())
            {
                if (item != null && ItemsTree.referencesField(item, name))
                    linked.add(item);
            }
            return linked;
        }

        /** Колонка, в которой штатный список держит выделение (её выбрал {@code TableEx}). */
        private static int anchorColumn(Object grid)
        {
            Object cells = Global.invoke(grid, "getCellSelection"); //$NON-NLS-1$
            return cells instanceof Point[] points && points.length > 0 ? points[0].x : 0;
        }

        /** Строки {@code Grid}, которые занимает элемент списка ({@code TableExItem}). */
        private static List<Integer> gridRows(Object grid, Widget item)
        {
            List<Integer> rows = new ArrayList<>();
            Object gridItems = item != null ? Global.invoke(item, "getGridItems") : null; //$NON-NLS-1$
            if (!(gridItems instanceof List<?> list))
                return rows;
            for (Object gridItem : list)
            {
                if (gridItem == null)
                    continue;
                Object index = invokeExact(grid, "indexOf", gridItem.getClass(), gridItem); //$NON-NLS-1$
                if (index instanceof Integer value && value.intValue() >= 0)
                    rows.add(value);
            }
            return rows;
        }

        private static void selectGridCells(Object grid, Point[] cells)
        {
            Class<?> selectionType = classOf(grid, "org.eclipse.nebula.widgets.grid.GridSelectionType"); //$NON-NLS-1$
            Object multi = enumConstant(selectionType, "MULTI"); //$NON-NLS-1$
            Object single = enumConstant(selectionType, "SINGLE"); //$NON-NLS-1$
            if (multi == null || single == null)
                return;
            invokeExact(grid, "setSelectionType", selectionType, multi); //$NON-NLS-1$
            invokeExact(grid, "setCellSelection", Point[].class, cells); //$NON-NLS-1$
            invokeExact(grid, "setSelectionType", selectionType, single); //$NON-NLS-1$
        }

        private static Class<?> classOf(Object sample, String className)
        {
            try
            {
                return sample.getClass().getClassLoader().loadClass(className);
            }
            catch (ClassNotFoundException | LinkageError e)
            {
                return null;
            }
        }

        private static Object enumConstant(Class<?> type, String name)
        {
            Object[] constants = type != null ? type.getEnumConstants() : null;
            if (constants == null)
                return null;
            for (Object constant : constants)
            {
                if (constant instanceof Enum<?> value && name.equals(value.name()))
                    return constant;
            }
            return null;
        }

        /**
         * Вызов метода с ТОЧНОЙ сигнатурой. {@link Global#invoke} ищет метод по имени и числу
         * аргументов, а у {@code Grid} есть однааргументные перегрузки
         * ({@code setCellSelection(Point)} и {@code setCellSelection(Point[])}) — выбор был бы
         * случайным.
         */
        private static Object invokeExact(Object target, String method, Class<?> parameterType,
            Object argument)
        {
            if (target == null || parameterType == null)
                return null;
            try
            {
                return target.getClass().getMethod(method, parameterType).invoke(target, argument);
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                Global.logError("FormEditorHook.AppearancePage", method, e); //$NON-NLS-1$
                return null;
            }
        }

        private Viewer appearanceViewer()
        {
            return editor instanceof ConditionalAppearance appearance && !appearance.isDisposed()
                ? appearance.getViewer() : null;
        }

        /** Показывает только элементы оформления, ссылающиеся на выбранный элемент формы. */
        private static final class ElementFilter
            extends ViewerFilter
        {
            private final String name;

            ElementFilter(String name)
            {
                this.name = name;
            }

            @Override
            public boolean select(Viewer viewer, Object parent, Object element)
            {
                if (!(element instanceof DataCompositionConditionalAppearanceItem entry))
                    return true;
                return ItemsTree.referencesField(entry, name);
            }
        }

        // -------------------------------------------------------------------
        // Перенос правок в модель формы
        // -------------------------------------------------------------------

        /**
         * Слушатель рабочей копии: перенос правок в модель формы.
         * Подстановку поля при «Добавить» делает {@link #hookAddCommand} — BM-команда не шлёт
         * EMF-уведомления на адаптеры рабочей копии (проверено логом «уо-добавить»).
         */
        private void hookWorkingCopyChanges()
        {
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (appearance == null)
                return;
            changeAdapter = new EContentAdapter()
            {
                @Override
                public void notifyChanged(Notification notification)
                {
                    super.notifyChanged(notification);
                    if (notification.isTouch())
                        return;
                    scheduleCommit();
                }
            };
            appearance.eAdapters().add(changeAdapter);
        }

        private void unhookWorkingCopyChanges()
        {
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (appearance != null && changeAdapter != null)
                appearance.eAdapters().remove(changeAdapter);
            changeAdapter = null;
        }

        /**
         * Правки рабочей копии через BM-команды («Удалить», пометки, правки ячеек) не шлют
         * EMF-уведомления адаптерам ({@link #hookWorkingCopyChanges}) — поэтому штатный виджет
         * узнаёт о них через асинхронные BM-события. Подписываемся так же: фильтр по классам УО
         * сужает поток до событий рабочей копии и модели формы.
         */
        private void hookBmChanges()
        {
            if (bmChangeListener != null)
                return;
            IBmModel model = page.getBmModel();
            if (model == null)
                return;
            bmChangeListener = this::onPageBmChange;
            model.addAsyncEventListener(bmChangeListener,
                BmEventFilter.eClassChangeFilter(
                    DcsPackage.Literals.DATA_COMPOSITION_CONDITIONAL_APPEARANCE),
                BmEventFilter.eClassChangeFilter(
                    DcsPackage.Literals.DATA_COMPOSITION_CONDITIONAL_APPEARANCE_ITEM));
        }

        private void unhookBmChanges()
        {
            IBmAsyncEventListener listener = bmChangeListener;
            if (listener == null)
                return;
            bmChangeListener = null;
            IBmModel model = page.getBmModel();
            if (model != null)
                model.removeAsyncEventListener(listener);
        }

        /**
         * События BM приходят вне UI-потока — решение уводим в UI. Источник события здесь не
         * разбираем: своим коммитом мы сами меняем модель формы (те же EClass), поэтому от
         * повторного коммита защищает проверка равенства в {@link #commitNow()}.
         */
        private void onPageBmChange(BmEvent event)
        {
            Display.getDefault().asyncExec(() -> {
                Global.tempLog("уо-bm", "событие BM, service=" + (service != null) //$NON-NLS-1$ //$NON-NLS-2$
                    + ", host=" + (host != null && !host.isDisposed())); //$NON-NLS-1$
                if (service == null || host == null || host.isDisposed())
                    return;
                scheduleCommit();
            });
        }

        /**
         * Кнопка «Добавить» на тулбаре: {@code CommandAction} зовёт handler напрямую, минуя
         * {@link ICommandService} — поэтому слушатель команд не срабатывает. Вешаем
         * {@link SWT#Selection} на {@link ToolItem} после штатного слушателя: сначала
         * отрабатывает добавление, затем подставляем поле.
         */
        private void hookAddCommand()
        {
            if (!(editor instanceof ConditionalAppearance appearance))
                return;
            if (!(Global.getField(appearance, "manager") instanceof ToolBarManager manager)) //$NON-NLS-1$
                return;
            ToolBar toolBar = manager.getControl();
            if (toolBar == null || toolBar.isDisposed())
                return;
            ToolItem addItem = findAddToolItem(manager);
            if (addItem == null)
            {
                return;
            }
            Listener listener = event -> {
                onAddCommandSucceeded();
            };
            addItem.addListener(SWT.Selection, listener);
            addItem.addDisposeListener(event -> {
                if (!addItem.isDisposed())
                    addItem.removeListener(SWT.Selection, listener);
            });
            // Контекстное меню / акселератор — через ICommandService (если команда идёт этим путём).
            if (addCommandListener == null)
            {
                ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
                if (commands != null)
                {
                    addCommandListener = new IExecutionListener()
                    {
                        @Override
                        public void preExecute(String commandId, ExecutionEvent event) {}

                        @Override
                        public void postExecuteSuccess(String commandId, Object returnValue)
                        {
                            if (ADD_COMMAND.equals(commandId))
                                onAddCommandSucceeded();
                        }

                        @Override
                        public void postExecuteFailure(String commandId, ExecutionException exception) {}

                        @Override
                        public void notHandled(String commandId, NotHandledException exception) {}
                    };
                    commands.addExecutionListener(addCommandListener);
                }
            }
        }

        private static ToolItem findAddToolItem(IToolBarManager manager)
        {
            if (!(manager instanceof ToolBarManager toolBarManager))
                return null;
            ToolBar toolBar = toolBarManager.getControl();
            if (toolBar == null || toolBar.isDisposed())
                return null;
            for (ToolItem item : toolBar.getItems())
            {
                if (item.isDisposed())
                    continue;
                Object data = item.getData();
                if (!(data instanceof ActionContributionItem contribution))
                    continue;
                IAction action = contribution.getAction();
                if (action == null)
                    continue;
                Object commandId = Global.getField(action, "commandIdIn"); //$NON-NLS-1$
                if (ADD_COMMAND.equals(commandId))
                    return item;
            }
            // Запасной путь: перебор contribution items по индексу ToolItem
            int index = 0;
            for (IContributionItem contribution : manager.getItems())
            {
                if (contribution instanceof ActionContributionItem actionItem)
                {
                    IAction action = actionItem.getAction();
                    Object commandId = action != null ? Global.getField(action, "commandIdIn") : null; //$NON-NLS-1$
                    if (ADD_COMMAND.equals(commandId) && index < toolBar.getItemCount())
                        return toolBar.getItem(index);
                }
                if (contribution.isVisible())
                    index++;
            }
            return null;
        }

        private void unhookAddCommand()
        {
            if (addCommandListener == null)
                return;
            ICommandService commands = PlatformUI.getWorkbench().getService(ICommandService.class);
            if (commands != null)
                commands.removeExecutionListener(addCommandListener);
            addCommandListener = null;
        }

        private void onAddCommandSucceeded()
        {
            long now = System.currentTimeMillis();
            if (now - lastAddHandledAtMs < 200)
                return;
            lastAddHandledAtMs = now;
            if (!isActive() || filterName == null || service == null || !linkToCurrentItem)
                return;
            // После штатного Selection: дать BM-команде закончить добавление в список.
            Display.getDefault().asyncExec(this::applyFilterFieldAfterAdd);
        }

        /**
         * Новый элемент оформления при наложенном отборе сразу получает текущий элемент формы
         * в «Оформляемые поля»: иначе он не подходит под отбор и пропадает из списка.
         */
        private void applyFilterFieldAfterAdd()
        {
            try
            {
                String name = filterName;
                if (name == null || service == null || !isActive())
                    return;
                DataCompositionConditionalAppearanceItem target = findNewItemWithoutField(name);
                if (target == null)
                {
                    return;
                }
                int index = indexOfAppearanceItem(target);
                if (!addAppearanceFieldInService(target, name))
                {
                    return;
                }
                // После BM объект в списке может быть другим экземпляром; штатный BM-refresh
                // редактора ещё и сбрасывает выделение на первую строку — ставим свою строку
                // сразу и ещё раз после асинхронного обновления вьюера.
                DataCompositionConditionalAppearanceItem live = appearanceItemAt(index, name);
                selectAppearanceItem(live);
                // Штатный BM-async слушатель ConditionalAppearance обновляет вьюер чуть позже
                // нашего asyncExec и сбрасывает выделение — повторяем после него.
                Display display = Display.getDefault();
                display.asyncExec(() -> selectAppearanceItem(appearanceItemAt(index, name)));
                display.timerExec(100, () -> selectAppearanceItem(appearanceItemAt(index, name)));
                scheduleCommit();
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.AppearancePage", "applyFilterFieldAfterAdd", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        private void selectAppearanceItem(DataCompositionConditionalAppearanceItem item)
        {
            Viewer viewer = appearanceViewer();
            if (viewer == null || item == null || viewer.getControl() == null
                || viewer.getControl().isDisposed())
                return;
            viewer.refresh();
            viewer.setSelection(new StructuredSelection(item), true);
        }

        private int indexOfAppearanceItem(DataCompositionConditionalAppearanceItem item)
        {
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (appearance == null || item == null)
                return -1;
            return appearance.getItems().indexOf(item);
        }

        /**
         * Актуальный элемент рабочей копии после BM: сначала по индексу, иначе последний
         * с только что подставленным полем отбора.
         */
        private DataCompositionConditionalAppearanceItem appearanceItemAt(int index, String name)
        {
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (appearance == null)
                return null;
            if (index >= 0 && index < appearance.getItems().size())
            {
                DataCompositionConditionalAppearanceItem at = appearance.getItems().get(index);
                if (at != null && ItemsTree.referencesField(at, name))
                    return at;
            }
            DataCompositionConditionalAppearanceItem last = null;
            for (DataCompositionConditionalAppearanceItem item : appearance.getItems())
            {
                if (item != null && ItemsTree.referencesField(item, name))
                    last = item;
            }
            return last;
        }

        /**
         * Только что добавленный элемент оформления: с конца списка, без текущего поля в
         * «Оформляемых полях», предпочтительно с ещё пустым списком полей.
         */
        private DataCompositionConditionalAppearanceItem findNewItemWithoutField(String name)
        {
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (appearance == null)
                return null;
            DataCompositionConditionalAppearanceItem blank = null;
            DataCompositionConditionalAppearanceItem any = null;
            for (int i = appearance.getItems().size() - 1; i >= 0; i--)
            {
                DataCompositionConditionalAppearanceItem item = appearance.getItems().get(i);
                if (item == null || ItemsTree.referencesField(item, name))
                    continue;
                if (any == null)
                    any = item;
                if (isBlankAppearanceFields(item))
                {
                    blank = item;
                    break;
                }
            }
            return blank != null ? blank : any;
        }

        private static boolean isBlankAppearanceFields(DataCompositionConditionalAppearanceItem item)
        {
            DataCompositionAppearanceFields fields = item.getSelection();
            return fields == null || fields.getItems().isEmpty();
        }

        // -------------------------------------------------------------------
        // Перетаскивание элемента формы на строку оформления
        // -------------------------------------------------------------------

        /**
         * Приём перетаскивания элементов дерева формы на строку списка: элементы попадают в её
         * «Оформляемые поля». У списка уже есть свой {@link DropTarget} (перетаскивание доступных
         * полей), поэтому создавать второй нельзя — SWT это запрещает: к существующему
         * добавляется тип переноса дерева элементов ({@link FormElementTransfer}) и свой
         * слушатель. Имена перетаскиваемых элементов берутся из выделения дерева — оно и есть
         * источник перетаскивания.
         *
         * <p><b>Контрол.</b> DnD у штатного списка живёт на nebula-{@code Grid}
         * ({@code TableEx.getDataControl()}), а не на самом {@code TableEx}, который отдаёт
         * {@code getControl()}: {@link DropTarget} на родителе событий не получает — они уходят
         * дочернему контролу. Отсюда же берутся координаты точки сброса.
         */
        private void hookDrop()
        {
            Control control = appearanceGridControl();
            if (control == null)
                return;
            Object existing = control.getData(DND.DROP_TARGET_KEY);
            DropTarget target = existing instanceof DropTarget dropTarget ? dropTarget
                : new DropTarget(control, DND.DROP_COPY | DND.DROP_MOVE);
            target.setTransfer(withFormElementTransfer(target.getTransfer()));
            target.addDropListener(new DropTargetAdapter()
            {
                @Override public void dragEnter(DropTargetEvent event)             { allow(event); }
                @Override public void dragOver(DropTargetEvent event)              { allow(event); }
                @Override public void dragOperationChanged(DropTargetEvent event)  { allow(event); }
                @Override public void dropAccept(DropTargetEvent event)            { allow(event); }
                @Override public void drop(DropTargetEvent event)                  { onDrop(event); }

                private void allow(DropTargetEvent event)
                {
                    if (!isFormElementDrag(event) || draggedElementNames().isEmpty())
                        return;
                    event.detail = DND.DROP_COPY;
                    event.feedback = DND.FEEDBACK_SELECT | DND.FEEDBACK_SCROLL;
                }
            });
        }

        private static Transfer[] withFormElementTransfer(Transfer[] transfers)
        {
            Transfer[] source = transfers != null ? transfers : new Transfer[0];
            for (Transfer transfer : source)
            {
                if (transfer instanceof FormElementTransfer)
                    return source;
            }
            Transfer[] extended = java.util.Arrays.copyOf(source, source.length + 1);
            extended[source.length] = FormElementTransfer.getInstance();
            return extended;
        }

        private static boolean isFormElementDrag(DropTargetEvent event)
        {
            return event.currentDataType != null
                && FormElementTransfer.getInstance().isSupportedType(event.currentDataType);
        }

        private void onDrop(DropTargetEvent event)
        {
            if (!isFormElementDrag(event) || !(appearanceViewer() instanceof ColumnViewer viewer))
                return;
            Control control = appearanceGridControl();
            if (control == null)
                return;
            List<String> names = draggedElementNames();
            if (names.isEmpty())
                return;
            Object element = elementAt(viewer, control.toControl(event.x, event.y));
            if (!(element instanceof DataCompositionConditionalAppearanceItem entry))
            {
                dropToNewItem(names);
                return;
            }
            // Рабочая копия — BM-объект: править её можно только внутри editing-контекста
            // сервиса, прямая мутация молча не доходит до списка.
            boolean added = false;
            for (String name : names)
                added |= addAppearanceFieldInService(entry, name);
            if (!added)
                return;
            viewer.refresh();
            scheduleCommit();
        }

        /** Контрол, на котором у списка оформления живёт DnD, — nebula-{@code Grid} таблицы. */
        private Control appearanceGridControl()
        {
            Object grid = Global.invoke(appearanceViewer(), "getGrid"); //$NON-NLS-1$
            return grid instanceof Control control && !control.isDisposed() ? control : null;
        }

        /**
         * Элемент строки под точкой (координаты {@code Grid}). {@code getCell} требует ещё и
         * попадания в колонку — если он ничего не нашёл, пробуем саму строку.
         */
        private static Object elementAt(ColumnViewer viewer, Point point)
        {
            ViewerCell cell = viewer.getCell(point);
            if (cell != null)
                return cell.getElement();
            Object item = Global.invoke(viewer, "getItemAt", point); //$NON-NLS-1$
            return item instanceof Widget widget ? widget.getData() : null;
        }

        /**
         * Перетаскивание на пустую область списка: создаём новый элемент оформления штатной
         * командой «Добавить» (действие кнопки тулбара зовёт handler напрямую) и кладём в его
         * «Оформляемые поля» перетащенные элементы формы. Команда добавляет строку через BM,
         * поэтому заполняем её после завершения команды — как в {@link #applyFilterFieldAfterAdd}.
         *
         * <p>При наложенном отборе в поля попадает и текущий элемент дерева: иначе новая строка
         * сразу пропала бы из отбора.
         */
        private void dropToNewItem(List<String> names)
        {
            List<String> fields = new ArrayList<>(names);
            if (linkToCurrentItem && filterName != null && !fields.contains(filterName))
                fields.add(filterName);
            if (!runStockAddCommand())
                return;
            Display.getDefault().asyncExec(() -> fillNewItem(fields));
        }

        /** Выполняет штатную команду «Добавить» списка оформления. */
        private boolean runStockAddCommand()
        {
            if (!(editor instanceof ConditionalAppearance appearance)
                || !(Global.getField(appearance, "manager") instanceof ToolBarManager manager)) //$NON-NLS-1$
                return false;
            ToolItem addItem = findAddToolItem(manager);
            if (addItem == null || addItem.isDisposed()
                || !(addItem.getData() instanceof ActionContributionItem contribution))
                return false;
            IAction action = contribution.getAction();
            if (action == null)
                return false;
            action.run();
            return true;
        }

        /** Заполняет «Оформляемые поля» только что созданного элемента и выделяет его. */
        private void fillNewItem(List<String> names)
        {
            try
            {
                DataCompositionConditionalAppearanceItem target = lastBlankItem();
                if (target == null || service == null)
                    return;
                int index = indexOfAppearanceItem(target);
                boolean added = false;
                for (String name : names)
                    added |= addAppearanceFieldInService(target, name);
                if (!added)
                    return;
                // После BM объект в списке может быть другим экземпляром, а штатное обновление
                // вьюера ещё и сбрасывает выделение — ставим строку сразу и после обновления.
                String first = names.get(0);
                selectAppearanceItem(appearanceItemAt(index, first));
                Display display = Display.getDefault();
                display.asyncExec(() -> selectAppearanceItem(appearanceItemAt(index, first)));
                display.timerExec(100, () -> selectAppearanceItem(appearanceItemAt(index, first)));
                scheduleCommit();
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.AppearancePage", "fillNewItem", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /** Последняя строка рабочей копии, если её «Оформляемые поля» ещё пусты. */
        private DataCompositionConditionalAppearanceItem lastBlankItem()
        {
            DataCompositionConditionalAppearance appearance = workingCopy();
            if (appearance == null || appearance.getItems().isEmpty())
                return null;
            DataCompositionConditionalAppearanceItem last =
                appearance.getItems().get(appearance.getItems().size() - 1);
            return last != null && isBlankAppearanceFields(last) ? last : null;
        }

        /** Имена выбранных элементов дерева формы — источника перетаскивания. */
        private List<String> draggedElementNames()
        {
            List<String> names = new ArrayList<>();
            if (!(Global.getField(page, "itemsViewer") instanceof TreeViewer viewer)) //$NON-NLS-1$
                return names;
            for (Object element : viewer.getStructuredSelection().toList())
            {
                FormItem item = ItemsTree.domainItem(element);
                String name = item != null ? item.getName() : null;
                if (name != null && !name.isBlank() && !names.contains(name))
                    names.add(name);
            }
            return names;
        }

        /** Добавляет элемент формы в «Оформляемые поля»; {@code false} — он уже там был. */
        private static boolean addAppearanceField(DataCompositionConditionalAppearanceItem entry,
            String name)
        {
            if (entry == null || name == null || ItemsTree.referencesField(entry, name))
                return false;
            DataCompositionAppearanceFields fields = entry.getSelection();
            if (fields == null)
            {
                fields = DcsFactory.eINSTANCE.createDataCompositionAppearanceFields();
                entry.setSelection(fields);
            }
            DataCompositionField field =
                com._1c.g5.v8.dt.dcs.model.core.DcsFactory.eINSTANCE.createDataCompositionField();
            field.setValue(name);
            DataCompositionAppearanceField appearanceField =
                DcsFactory.eINSTANCE.createDataCompositionAppearanceField();
            appearanceField.setField(field);
            appearanceField.setUse(true);
            fields.getItems().add(appearanceField);
            return true;
        }

        /**
         * То же, что {@link #addAppearanceField}, но внутри editing-контекста сервиса УО:
         * рабочая копия — BM-объект, прямая мутация вне задачи падает или откатывается.
         */
        private boolean addAppearanceFieldInService(DataCompositionConditionalAppearanceItem entry,
            String name)
        {
            if (entry == null || name == null || ItemsTree.referencesField(entry, name))
                return false;
            Object context = Global.invoke(service, "getEditingContext"); //$NON-NLS-1$
            if (!(context instanceof IBmEditingContext editingContext))
            {
                return addAppearanceField(entry, name);
            }
            try
            {
                Boolean added = editingContext.execute(
                    new AbstractBmTask<Boolean>("Comfort: оформляемое поле УО") //$NON-NLS-1$
                    {
                        @Override
                        public Boolean execute(IBmTransaction transaction, IProgressMonitor monitor)
                        {
                            DataCompositionConditionalAppearanceItem target = entry;
                            try
                            {
                                EObject tx = transaction.toTransactionObject(entry);
                                if (tx instanceof DataCompositionConditionalAppearanceItem item)
                                    target = item;
                            }
                            catch (RuntimeException ignored)
                            {
                                // объект уже из локального контекста
                            }
                            return Boolean.valueOf(addAppearanceField(target, name));
                        }
                    });
                return Boolean.TRUE.equals(added);
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.AppearancePage", "addAppearanceField", e); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
        }

        private void scheduleCommit()
        {
            if (commitScheduled)
                return;
            commitScheduled = true;
            Display.getDefault().timerExec(COMMIT_DELAY_MS, () -> {
                commitScheduled = false;
                commitNow();
                refreshTabTitle();
            });
        }

        private void commitNow()
        {
            try
            {
                DataCompositionConditionalAppearance changed = workingCopy();
                Form form = page.getModel();
                Object context = Global.invoke(page, "getEditingContext"); //$NON-NLS-1$
                if (changed == null || form == null || !(context instanceof IBmEditingContext editingContext))
                    return;
                DataCompositionConditionalAppearance original = form.getConditionalAppearance();
                boolean attach = original == null || original.eIsProxy();
                if (!attach && appearanceMatches(original, changed))
                    return;
                editingContext.execute(new AbstractBmTask<Void>("Comfort: условное оформление формы") //$NON-NLS-1$
                {
                    @Override
                    public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        DataCompositionConditionalAppearance copy =
                            (DataCompositionConditionalAppearance)EcoreUtil2.cloneWithProxies(changed);
                        if (attach)
                            attachAppearance(transaction, form, copy);
                        else
                            mergeAppearance(transaction, original, copy);
                        return null;
                    }
                });
            }
            catch (RuntimeException e)
            {
                Global.logError("FormEditorHook.AppearancePage", "commit", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }

        /**
         * Модель формы уже совпадает с рабочей копией — коммитить нечего. Без этой проверки
         * коммит по BM-событию зацикливался бы: {@link #mergeAppearance} сам меняет модель
         * формы (те же EClass), событие возвращается в {@link #onPageBmChange}, снова коммит.
         */
        private static boolean appearanceMatches(DataCompositionConditionalAppearance original,
            DataCompositionConditionalAppearance changed)
        {
            if (!Objects.equals(original.getUserSettingID(), changed.getUserSettingID()))
                return false;
            if (!Objects.equals(original.getUserSettingPresentation(),
                changed.getUserSettingPresentation()))
                return false;
            List<DataCompositionConditionalAppearanceItem> a = original.getItems();
            List<DataCompositionConditionalAppearanceItem> b = changed.getItems();
            if (a.size() != b.size())
                return false;
            for (int i = 0; i < a.size(); i++)
            {
                if (!EcoreUtil.equals(a.get(i), b.get(i)))
                    return false;
            }
            return true;
        }

        /** Условного оформления у формы ещё не было — присоединяем как внешнее свойство. */
        private static void attachAppearance(IBmTransaction transaction, Form form,
            DataCompositionConditionalAppearance copy)
        {
            ITopObjectFqnGenerator generator = ServiceAccess.get(ITopObjectFqnGenerator.class);
            if (generator == null)
                return;
            Form target = (Form)transaction.toTransactionObject(form);
            String fqn = generator.generateExternalPropertyFqn(target,
                FormPackage.Literals.FORM__CONDITIONAL_APPEARANCE);
            transaction.attachTopObject((IBmObject)copy, fqn);
            target.setConditionalAppearance(copy);
        }

        private static void mergeAppearance(IBmTransaction transaction,
            DataCompositionConditionalAppearance original, DataCompositionConditionalAppearance copy)
        {
            DataCompositionConditionalAppearance target =
                (DataCompositionConditionalAppearance)transaction.toTransactionObject(original);
            target.setUserSettingID(copy.getUserSettingID());
            target.setUserSettingPresentation(copy.getUserSettingPresentation());
            target.getItems().clear();
            target.getItems().addAll(copy.getItems());
        }

        private DataCompositionConditionalAppearance workingCopy()
        {
            Object settings = service != null ? Global.invoke(service, "getSettings") : null; //$NON-NLS-1$
            Object appearance = settings != null ? Global.invoke(settings, "getConditionalAppearance") : null; //$NON-NLS-1$
            return appearance instanceof DataCompositionConditionalAppearance value ? value : null;
        }

        // -------------------------------------------------------------------
        // Сообщение вместо редактора
        // -------------------------------------------------------------------

        private void showMessage(String text)
        {
            if (host == null || host.isDisposed())
                return;
            if (message == null || message.isDisposed())
                message = new Label(host, SWT.WRAP);
            message.setText(text);
            host.layout();
        }

        private void clearMessage()
        {
            if (message != null && !message.isDisposed())
                message.dispose();
            message = null;
        }

        /**
         * Выбирает страницу «Условное оформление» (двойной клик по колонке дерева элементов).
         * При выключенной связи с текущим элементом список не отобран — вместо отбора выделяем
         * в нём строки, связанные с элементом. Список наполняется штатным асинхронным
         * обновлением, поэтому выделение ставится ещё раз после него.
         */
        static void activate(FormEditorPage page)
        {
            Control attributes = formViewerControl(page, "attributesViewer"); //$NON-NLS-1$
            CTabItem attributesTab = formOwnerTab(attributes, null);
            CTabFolder folder = attributesTab != null ? attributesTab.getParent() : null;
            if (folder == null || folder.isDisposed()
                || !(folder.getData(KEY_PAGE) instanceof AppearancePage instance)
                || instance.tab == null || instance.tab.isDisposed())
                return;
            folder.setSelection(instance.tab);
            instance.refreshState("переход из дерева элементов"); //$NON-NLS-1$
            if (instance.linkToCurrentItem)
                return;
            instance.selectLinkedItems();
            Display display = Display.getDefault();
            display.asyncExec(instance::selectLinkedItems);
            display.timerExec(100, instance::selectLinkedItems);
        }
    }

    /**
     * Значение по умолчанию — «общее» и без переопределений по ролям: именно таким
     * ({@code Common = true}, пустой список ролей) EDT создаёт и «Использование», и
     * «Просмотр», и «Редактирование», и «Пользовательскую видимость»
     * (см. {@code FormObjectFactory.newAdjustableBoolean}).
     *
     * <p>Кроме дерева элементов формы этим же правилом пользуется палитра свойств —
     * см. {@link PropertySheetNonDefaultHighlightHook}.
     */
    static boolean isDefaultAdjustable(AdjustableBoolean value)
    {
        return value == null || value.isCommon() && value.getFor().isEmpty();
    }
}
