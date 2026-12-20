package tormozit;


import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.BitSet;
import java.util.function.Function;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.HexFormat;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.zip.ZipFile;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.SubMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.compare.core.ComparisonContext;
import com._1c.g5.v8.dt.compare.model.CollectionElementComparisonNode;
import com._1c.g5.v8.dt.compare.model.MergeRule;
import com._1c.g5.v8.dt.metadata.mdclass.MdClassPackage;

import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.CompareEditorInput;
import org.eclipse.compare.CompareUI;
import org.eclipse.compare.IEncodedStreamContentAccessor;
import org.eclipse.compare.IStreamContentAccessor;
import org.eclipse.compare.ITypedElement;
import org.eclipse.compare.structuremergeviewer.DiffNode;
import org.eclipse.compare.structuremergeviewer.Differencer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.ContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.viewers.AbstractTreeViewer;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.jface.viewers.ViewerColumn;
import org.eclipse.jface.viewers.CheckboxTreeViewer;
import org.eclipse.jface.viewers.CheckStateChangedEvent;
import org.eclipse.jface.viewers.ComboViewer;
import org.eclipse.jface.viewers.ICheckStateListener;
import org.eclipse.jface.viewers.ICheckStateProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeViewerListener;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeExpansionEvent;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.ToolTip;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Widget;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.swt.layout.RowData;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.contexts.IContextService;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.eclipse.ui.plugin.AbstractUIPlugin;

import com._1c.g5.v8.dt.bsl.compare.BslCompareUtils;
import com._1c.g5.v8.dt.bsl.compare.BslModuleComparisonNode;
import com._1c.g5.v8.dt.bsl.compare.BslModuleContentInfo;
import com._1c.g5.v8.dt.bsl.compare.BslModuleSectionComparisonNode;
import com._1c.g5.v8.dt.bsl.compare.BslModuleSectionType;
import com._1c.g5.v8.dt.compare.model.ComparedObjects;
import com._1c.g5.v8.dt.compare.model.ComparisonNodeStatus;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;
import com._1c.g5.v8.dt.compare.model.MatchedObjectsComparisonNode;
import com._1c.g5.v8.dt.compare.model.TopComparisonNode;
import com._1c.g5.v8.dt.compare.ui.editor.ISelectionProviderDelegate;
import com._1c.g5.v8.dt.compare.ui.editor.IDtComparisonEditorInput;
import com._1c.g5.v8.dt.compare.ui.partialmodel.CustomMergeSettingsStatus;
import com._1c.g5.v8.dt.compare.ui.partialmodel.IPartialModel;
import com._1c.g5.v8.dt.compare.ui.partialmodel.PartialModelController;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.ExternalPropertyPartialModelNode;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.ICollectionPartialNode;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.IDirectPartialModelNode;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.IPartialModelNode;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.VirtualFolderPartialModelNode;
import org.eclipse.jface.resource.ResourceManager;
import com._1c.g5.v8.dt.compare.ui.ComparisonFilterKind;
import com._1c.g5.v8.dt.compare.ui.FilterUtils;
import com._1c.g5.v8.dt.compare.ui.editor.DtComparisonView;
import com._1c.g5.v8.dt.compare.ui.editor.DtComparisonViewContext;
import com._1c.g5.v8.dt.compare.ui.editor.LightweightCompareMergeProcessDescriptor;
import com._1c.g5.v8.dt.compare.ui.editor.LightweightComparisonProcessHandle;
import com._1c.g5.v8.dt.compare.ui.partialmodel.INamedViewerFilter;
import com._1c.g5.v8.bm.core.IBmTransaction;
import com._1c.g5.v8.bm.integration.AbstractBmTask;
import com._1c.g5.v8.dt.compare.core.ComparisonFilterBySubsystems;
import com._1c.g5.v8.dt.compare.core.ComparisonUtils;
import com._1c.g5.v8.dt.compare.core.IComparisonManager;
import com._1c.g5.v8.dt.compare.datasource.FileSystemComparisonDataSourceDescriptor;
import com._1c.g5.v8.dt.compare.datasource.GitComparisonDataSourceDescriptor;
import com._1c.g5.v8.dt.compare.datasource.IComparisonDataSourceDescriptor;
import com._1c.g5.v8.dt.compare.datasource.V8ProjectComparisonDataSourceDescriptor;
import com._1c.g5.v8.dt.compare.core.IComparisonSession;
import com._1c.g5.v8.dt.compare.core.IComparisonTreeFilter;
import com._1c.g5.v8.dt.compare.datasource.IActiveComparisonDataSource;
import com._1c.g5.v8.dt.compare.datasource.IComparisonDataSource;
import com._1c.g5.v8.dt.compare.merge.ExternalPropertyUtils;
import com._1c.g5.v8.dt.compare.model.ComparisonNode;
import com._1c.g5.v8.dt.compare.model.ComparisonSide;
import com._1c.g5.v8.dt.compare.model.ExternalPropertyComparisonNode;
import com._1c.g5.v8.dt.compare.model.FeatureCollectionComparisonNode;
import com._1c.g5.v8.dt.compare.model.FeatureComparisonNode;
import com._1c.g5.v8.dt.compare.model.MergeSettings;
import com._1c.g5.v8.dt.compare.model.SolidResourceComparisonNode;
import com._1c.g5.v8.dt.compare.model.UnsupportedObjectComparisonNode;
import com._1c.g5.v8.dt.compare.ui.editor.ComparisonTreeControl;
import com._1c.g5.v8.dt.compare.ui.util.MergeUiUtils;
import com._1c.g5.v8.dt.core.filesystem.IQualifiedNameFilePathConverter;
import com._1c.g5.v8.dt.core.platform.IDtProject;
import com._1c.g5.v8.dt.md.ui.subsystems.FilterBySubsystemsSettings;
import com._1c.g5.v8.dt.export.IExportOperation;
import com._1c.g5.v8.dt.export.IExportOperationFactory;
import com._1c.g5.v8.dt.export.IExportStrategy;
import com.google.inject.Inject;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javafx.scene.control.TreeView;
import org.eclipse.compare.internal.CompareEditorSelectionProvider;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.jface.util.LocalSelectionTransfer;
import org.eclipse.swt.SWTError;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DragSource;
import org.eclipse.swt.dnd.DragSourceAdapter;
import org.eclipse.swt.dnd.DragSourceEvent;
import org.eclipse.swt.dnd.DropTarget;
import org.eclipse.swt.dnd.DropTargetAdapter;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.CollapseAllHandler;
import org.eclipse.ui.handlers.ExpandAllHandler;
import org.eclipse.ui.forms.widgets.Form;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.handlers.IHandlerService;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceEvent;
import org.osgi.framework.ServiceReference;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.AbstractDirectPartialModelNode;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.ProjectPartialModelNode;
import com._1c.g5.v8.dt.compare.ui.partialmodel.node.RootPartialModelNode;

import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.xtext.naming.IQualifiedNameProvider;
import org.eclipse.xtext.naming.QualifiedName;

import com._1c.g5.v8.dt.common.EObjectTrie;
import com._1c.g5.v8.dt.compare.model.SymlinkComparisonNode;
import com._1c.g5.v8.dt.compare.core.CompareMergeProcessBatch;
import com._1c.g5.v8.dt.compare.core.CompareMergeProcessBatchStatus;
import com._1c.g5.v8.dt.compare.core.CompareMergeProcessDescriptor;
import com._1c.g5.v8.dt.compare.core.ComparisonProcessHandle;
import com._1c.g5.v8.dt.compare.core.ComparisonProcessSettings;
import com._1c.g5.v8.dt.compare.core.ComparisonProcessStatus;
import com._1c.g5.v8.dt.compare.core.ComparisonScope;
import com._1c.g5.v8.dt.compare.core.IComparisonProcessSettings;
import com._1c.g5.v8.dt.compare.core.SerializableMergeSettings;
import com._1c.g5.v8.dt.compare.settings.model.IMergeSettingsModel;
import com._1c.g5.v8.dt.compare.ui.editor.IDtComparisonViewListener;

/**
 * Добавляет пункты в контекстное меню и командную панель редактора сравнения EDT.
 *
 * <p>В тулбаре добавляется кнопка-dropdown «Развернуть» (чистое подменю —
 * при любом клике открывается меню с тремя пунктами):
 * <ul>
 *   <li>До измененных — развернуть ветки как фильтр «Показывать измененные»
 *       ({@code hasChanged}): без добавленных/удалённых и без неизменённых поддеревьев.</li>
 *   <li>До объектов   — развернуть до верхних объектов конфигурации.</li>
 *   <li>До помеченных — развернуть ветки до помеченных листьев.</li>
 * </ul>
 */
public class CompareConfigMenuHook implements IStartup
{
    private static final String COMPARE_EDITOR_ID         = "com._1c.g5.v8.dt.compare.ui.editor";
    private static final String CONTEXT_ID                = "tormozit.compareConf.context";
    private static final String ITEM_TEXT_OpenObject      = "Открыть объект \tF2";
    private static final String ITEM_TEXT_showInNavigator = "Показать в навигаторе \tCTRL+T";
    private static final String ITEM_TEXT_compareInIR = "Сравнить в приложении ИР";
    private static final String ITEM_TEXT_setMarks     = "Установить пометки";
    private static final String ITEM_TEXT_clearMarks   = "Снять пометки";
    private static final String ITEM_TEXT_findLowestCheckable = "Найти нижние настраиваемые";
    /** Маркер: на дереве уже активированы Collapse All / Expand All. */
    private static final String COLLAPSE_EXPAND_HANDLERS_KEY =
            "tormozit.compareConf.collapseExpandHandlers"; //$NON-NLS-1$
    /** Маркер: на дереве уже повешен MenuListener пунктов Комфорт. */
    private static final String MENU_LISTENER_KEY =
            "tormozit.compareConf.contextMenuListener"; //$NON-NLS-1$
    /** Id contribution item кнопки «Свернуть всё» в тулбаре редактора сравнения. */
    private static final String TOOLBAR_COLLAPSE_ID =
            "tormozit.compareConf.toolbar.collapseAll"; //$NON-NLS-1$
    /** Id contribution item кнопки «Развернуть» в тулбаре редактора сравнения. */
    private static final String TOOLBAR_EXPAND_ID =
            "tormozit.compareConf.toolbar.expand"; //$NON-NLS-1$
    private static final String NAVIGATOR_BUNDLE_ID = "org.eclipse.ui.navigator"; //$NON-NLS-1$

    static boolean deferDuringMerge(IProject project, Runnable resume)
    {
        return MergeImportNotifications.deferDuringMerge(project, resume);
    }
    private static final String COLLAPSE_ALL_ICON_PATH =
            "icons/full/elcl16/collapseall.png"; //$NON-NLS-1$

    private static final class LastMergeSettings
    {
        private static final String TOPIC = "last-merge-settings"; //$NON-NLS-1$
        private static final String BUTTON_KEY = "tormozit.compare.lastMergeSettingsButton"; //$NON-NLS-1$
        private static final String GIT_SELECTION = "latest.settings"; //$NON-NLS-1$
        private static final String PROJECT_SEPARATOR = " — "; //$NON-NLS-1$
        private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss") //$NON-NLS-1$
            .withZone(ZoneId.systemDefault());

        static void install()
        {
            System.getProperties().put("tormozit.compare.lastMergeSettingsUi", //$NON-NLS-1$
                (Consumer<Object>) LastMergeSettings::updateOption);
            System.getProperties().put("tormozit.compare.lastMergeSettingsGitFile", //$NON-NLS-1$
                (BiFunction<Object, Object, Object>) LastMergeSettings::resolveGitFile);
        }

        static void save(IEditorPart editor)
        {
            Global.tempLog(TOPIC, "save editor=" + editor.getTitle()); //$NON-NLS-1$
            if (!(Global.getField(editor, "comparisonManager") instanceof IComparisonManager manager) //$NON-NLS-1$
                || !(Global.getField(editor, "comparisonArtifactsList") instanceof List<?> artifacts)) //$NON-NLS-1$
            {
                Global.tempLog(TOPIC, "save: comparison artifacts or manager unavailable"); //$NON-NLS-1$
                return;
            }
            for (Object artifact : artifacts)
            {
                try
                {
                    if (!(Global.call(artifact, "getHandle") instanceof ComparisonProcessHandle handle)) //$NON-NLS-1$
                    {
                        Global.tempLog(TOPIC, "save: comparison handle unavailable"); //$NON-NLS-1$
                        continue;
                    }
                    var main = handle.getMainDescriptor();
                    var other = handle.getOtherDescriptor();
                    Path repositoryFolder = main instanceof V8ProjectComparisonDataSourceDescriptor
                        && other instanceof GitComparisonDataSourceDescriptor git ? gitFolder(git.getRepositoryPath()) : null;
                    Path target = repositoryFolder == null ? pairFile(main, other) : gitFile(main, repositoryFolder);
                    Global.tempLog(TOPIC, "save main=" + main.getProjectName() + " other=" //$NON-NLS-1$ //$NON-NLS-2$
                        + other.getProjectName() + " git=" + (repositoryFolder != null) + " file=" + target); //$NON-NLS-1$ //$NON-NLS-2$
                    if (target != null)
                        saveXml(manager, handle, target, repositoryFolder);
                }
                catch (IOException | RuntimeException | LinkageError e)
                {
                    Global.tempLogException(TOPIC, "save failed", e); //$NON-NLS-1$
                }
            }
        }

        private static void saveXml(IComparisonManager manager, ComparisonProcessHandle handle, Path target,
            Path repositoryFolder) throws IOException
        {
            Path folder = Files.createDirectories(target.getParent());
            Path archive = Files.createTempFile(folder, "export-", ".zip"); //$NON-NLS-1$ //$NON-NLS-2$
            Path xml = null;
            try
            {
                manager.serializeMergeSettings(List.of(handle), archive.toString());
                xml = Files.createTempFile(folder, "settings-", ".tmp"); //$NON-NLS-1$ //$NON-NLS-2$
                // Экспорт одной сессии содержит один XML, который EDT умеет загружать напрямую.
                try (ZipFile zip = new ZipFile(archive.toFile()))
                {
                    if (zip.size() != 1)
                        throw new IOException("Unexpected merge settings archive size: " + zip.size()); //$NON-NLS-1$
                    try (var stream = zip.getInputStream(zip.entries().nextElement()))
                    {
                        Files.copy(stream, xml, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                Files.move(xml, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                if (repositoryFolder != null)
                    Files.write(repositoryFolder.resolve(GIT_SELECTION), new byte[0]);
                Global.tempLog(TOPIC, "saved " + target); //$NON-NLS-1$
            }
            finally
            {
                Files.deleteIfExists(archive);
                if (xml != null)
                    Files.deleteIfExists(xml);
            }
        }

        private static Path pairFile(IComparisonDataSourceDescriptor main, IComparisonDataSourceDescriptor other)
        {
            String mainKey = sourceKey(main);
            String otherKey = sourceKey(other);
            if (mainKey == null || otherKey == null)
                return null;
            String mainName = main.getProjectName();
            String otherName = other.getProjectName();
            // Одинаково названные внешние проекты и пары с разделителем в имени различаем по ключу.
            boolean separate = main instanceof FileSystemComparisonDataSourceDescriptor
                || other instanceof FileSystemComparisonDataSourceDescriptor
                || mainName.contains(PROJECT_SEPARATOR) || otherName.contains(PROJECT_SEPARATOR);
            return namedSettingsFile(root().resolve("projects"), mainName + PROJECT_SEPARATOR + otherName, //$NON-NLS-1$
                mainKey + '\0' + otherKey, separate);
        }

        private static String sourceKey(IComparisonDataSourceDescriptor descriptor)
        {
            if (descriptor == null || descriptor.getProjectName() == null || descriptor.getProjectName().isBlank())
                return null;
            if (descriptor instanceof V8ProjectComparisonDataSourceDescriptor project)
                return "project:" + project.getProjectName(); //$NON-NLS-1$
            if (descriptor instanceof FileSystemComparisonDataSourceDescriptor file)
                return "folder:" + normalized(file.getPath()); //$NON-NLS-1$
            return null;
        }

        private static Path gitFile(IComparisonDataSourceDescriptor project, Path repositoryFolder)
        {
            String name = project.getProjectName();
            return name == null || name.isBlank() ? null : namedSettingsFile(repositoryFolder, name, name, false);
        }

        private static Path gitFolder(Path workTree)
        {
            return root().resolve("git").resolve(hash(normalized(workTree).toString()).substring(0, 20)); //$NON-NLS-1$
        }

        private static Path root()
        {
            return Activator.getDefault().getStateLocation().append("last-merge-settings").toFile().toPath(); //$NON-NLS-1$
        }

        private static Path normalized(Path path)
        {
            return path.toAbsolutePath().normalize();
        }

        private static String hash(String value)
        {
            try
            {
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256") //$NON-NLS-1$
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
            }
            catch (NoSuchAlgorithmException e)
            {
                throw new IllegalStateException(e);
            }
        }

        private static Path namedSettingsFile(Path folder, String name, String key, boolean separate)
        {
            String safeName = name.replaceAll("[\\p{Cntrl}<>:\"/\\\\|?*]", "_").strip() //$NON-NLS-1$ //$NON-NLS-2$
                .replaceFirst("[. ]+$", ""); //$NON-NLS-1$ //$NON-NLS-2$
            if (safeName.isEmpty())
                safeName = "Настройки объединения";
            if (safeName.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³])(?:\\..*)?")) //$NON-NLS-1$
                safeName = "_" + safeName; //$NON-NLS-1$
            if (safeName.codePointCount(0, safeName.length()) > 64)
                safeName = safeName.substring(0, safeName.offsetByCodePoints(0, 64));
            if (separate || !name.equals(safeName))
                folder = folder.resolve(hash(key).substring(0, 20));
            return folder.resolve(safeName + ".xml"); //$NON-NLS-1$
        }

        private static Object resolveGitFile(Object handleValue, Object fileValue)
        {
            if (!(fileValue instanceof String file) || !file.endsWith(GIT_SELECTION))
                return fileValue;
            try
            {
                if (handleValue instanceof ComparisonProcessHandle handle
                    && handle.getOtherDescriptor() instanceof GitComparisonDataSourceDescriptor git)
                {
                    Path repositoryFolder = gitFolder(git.getRepositoryPath());
                    if (!repositoryFolder.resolve(GIT_SELECTION).equals(normalized(Path.of(file))))
                        return fileValue;
                    Path settings = gitFile(handle.getMainDescriptor(), repositoryFolder);
                    boolean exists = settings != null && Files.isRegularFile(settings);
                    Global.tempLog(TOPIC, "Git import project=" + handle.getMainDescriptor().getProjectName() //$NON-NLS-1$
                        + " repository=" + git.getRepositoryPath() + " file=" + settings + " exists=" + exists); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                    return exists ? settings.toString() : null;
                }
            }
            catch (RuntimeException | LinkageError e)
            {
                Global.tempLogException(TOPIC, "Git import lookup failed", e); //$NON-NLS-1$
            }
            return fileValue;
        }

        private static void updateOption(Object dialog)
        {
            try
            {
                Object control = Global.getField(dialog, "mergeSettingsControl"); //$NON-NLS-1$
                Path file;
                if (control != null)
                {
                    if (control instanceof Composite fileSelection)
                        expandWizardFileSelection(dialog, fileSelection);
                    file = pairFile(
                        (IComparisonDataSourceDescriptor) Global.call(dialog, "getMainDataSourceDescriptor"), //$NON-NLS-1$
                        (IComparisonDataSourceDescriptor) Global.call(dialog, "getOtherDataSourceDescriptor")); //$NON-NLS-1$
                }
                else
                {
                    control = Global.getField(dialog, "mergeSettingsFileSelectionControl"); //$NON-NLS-1$
                    Object repository = Global.getField(dialog, "repository"); //$NON-NLS-1$
                    if (repository == null)
                        repository = Global.getField(dialog, "repo"); //$NON-NLS-1$
                    file = repository instanceof Repository repo && !repo.isBare()
                        ? gitFolder(repo.getWorkTree().toPath()).resolve(GIT_SELECTION) : null;
                }
                boolean exists = file != null && Files.isRegularFile(file);
                Global.tempLog(TOPIC, "option dialog=" + dialog.getClass().getName() + " file=" + file //$NON-NLS-1$ //$NON-NLS-2$
                    + " exists=" + exists); //$NON-NLS-1$
                if (Global.getField(control, "filePathText") instanceof Text text && !text.isDisposed()) //$NON-NLS-1$
                    updateButton(text, exists ? file : null);
            }
            catch (IOException | RuntimeException | LinkageError e)
            {
                Global.tempLogException(TOPIC, "option update failed", e); //$NON-NLS-1$
            }
        }

        private static void expandWizardFileSelection(Object page, Composite fileSelection)
        {
            if (!(fileSelection.getParent().getLayout() instanceof GridLayout pageLayout)
                || !(fileSelection.getLayoutData() instanceof GridData fileData))
                return;
            Global.tempLog(TOPIC, "wizard file selection span=" + fileData.horizontalSpan //$NON-NLS-1$
                + " page columns=" + pageLayout.numColumns); //$NON-NLS-1$
            if (fileData.horizontalSpan >= pageLayout.numColumns)
                return;

            // EDT 23.0.1 оставляет вторую колонку скрытому блоку настроек интеграции.
            fileData.horizontalSpan = pageLayout.numColumns;
            if (Global.getField(page, "integrationSettingsBlock") instanceof Control integration //$NON-NLS-1$
                && integration.getLayoutData() instanceof GridData integrationData)
            {
                integrationData.exclude = !integration.getVisible();
                Listener updateVisibility = event ->
                {
                    integrationData.exclude = event.type == SWT.Hide;
                    Global.tempLog(TOPIC, "wizard integration settings excluded=" + integrationData.exclude); //$NON-NLS-1$
                    integration.requestLayout();
                };
                integration.addListener(SWT.Show, updateVisibility);
                integration.addListener(SWT.Hide, updateVisibility);
                Global.tempLog(TOPIC, "wizard integration settings excluded=" + integrationData.exclude); //$NON-NLS-1$
            }
            if (fileSelection.getShell().isVisible())
                fileSelection.requestLayout();
        }

        private static void updateButton(Text text, Path file) throws IOException
        {
            Composite group = text.getParent();
            if (!(group.getLayout() instanceof GridLayout layout))
                return;
            Button button = text.getData(BUTTON_KEY) instanceof Button existing ? existing : null;
            if (button == null)
            {
                if (file == null)
                    return;
                button = new Button(group, SWT.PUSH);
                button.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
                button.setToolTipText(TooltipText.wrap(button,
                    "Подставить в поле путь к последним автоматически сохраненным настройкам объединения. Такое сохранение выполняется в разрезе пары проектов при запуске объединения."
                        + Global.pluginSignForTooltip()));
                button.addListener(SWT.Selection, event -> text.setText((String) event.widget.getData(BUTTON_KEY)));
                text.setData(BUTTON_KEY, button);
            }
            String previous = (String) button.getData(BUTTON_KEY);
            String current = file == null ? null : file.toString();
            String label = file == null ? "" : "Последние настройки от " //$NON-NLS-1$
                + DATE.format(Files.getLastModifiedTime(file).toInstant());
            boolean changed = button.getVisible() != (file != null) || !label.equals(button.getText());
            layout.numColumns = file == null ? 2 : 3;
            Global.tempLog(TOPIC, "file selection row columns=" + layout.numColumns + " latest=" + file); //$NON-NLS-1$ //$NON-NLS-2$
            button.setData(BUTTON_KEY, current);
            button.setText(label);
            button.setVisible(file != null);
            ((GridData) button.getLayoutData()).exclude = file == null;
            if (previous != null && !previous.equals(current) && previous.equals(text.getText()))
                text.setText(""); //$NON-NLS-1$
            if (changed && group.getShell().isVisible())
                group.requestLayout();
        }
    }

    /** Проверка будущего состояния; рабочая BM-модель и настройки сравнения не изменяются. */
    private static final class MergePreflight
    {
        private static final String TITLE = "Проверка битых ссылок";
        private static final String CALLBACK = "tormozit.compare.mergeConfirmation";
        private static final String AFTER_MERGE = "tormozit.compare.afterMerge";
        /** Совпадает с PROP_BEFORE_MERGE_COMMIT раннего бандла. */
        private static final String BEFORE_COMMIT = "tormozit.compare.beforeMergeCommit";
        private static final Set<IEditorPart> pending = Collections.newSetFromMap(new IdentityHashMap<>());
        private static final Map<IEditorPart, Boolean> approved = new IdentityHashMap<>();
        /** Читается и из задания коммита слияния — доступ только под блокировкой самой карты. */
        private static final Map<IEditorPart, CleanupPlan> cleanupPlans = new IdentityHashMap<>();

        static void install()
        {
            System.getProperties().put(CALLBACK, (Function<Object, Object>) MergePreflight::beforeMerge);
            System.getProperties().put(AFTER_MERGE, (Function<Object, Object>) MergePreflight::afterMerge);
            System.getProperties().put(BEFORE_COMMIT, (Function<Object, Object>) MergePreflight::beforeCommit);
        }

        private static Object beforeMerge(Object value)
        {
            Global.tempLog("broken-links-merge", "beforeMerge value="
                + (value == null ? "null" : value.getClass().getName()) + " callers="
                + java.util.Arrays.toString(Thread.currentThread().getStackTrace()));
            if (!(value instanceof IEditorPart editor))
                return Boolean.FALSE;
            if (ComparisonRefresh.blocksMerge(editor))
                return Boolean.FALSE;
            boolean checking = pending.contains(editor);
            Boolean confirmed = approved.remove(editor);
            Global.tempLog("broken-links-merge", "gate editor=" + System.identityHashCode(editor)
                + " title=" + editor.getTitle() + " pending=" + checking + " approved=" + confirmed);
            // После фоновой проверки повторно вызываем штатный startMerge для того же объединения.
            boolean saveOnClick = !checking && confirmed == null;
            Global.tempLog(LastMergeSettings.TOPIC, "merge action editor=" + System.identityHashCode(editor) //$NON-NLS-1$
                + " saveOnClick=" + saveOnClick); //$NON-NLS-1$
            if (saveOnClick)
                LastMergeSettings.save(editor);
            // Флажок выключен — штатное подтверждение EDT без проверки итогового состава.
            if (!ComfortSettings.isControlMdReferencesEnabled())
            {
                Global.tempLog("broken-links-merge", "skip: setting disabled; standard confirmation");
                return Boolean.TRUE.equals(Global.invoke(editor, "openMergeConfirmationDialog"));
            }
            if (confirmed != null)
                return confirmed || Boolean.TRUE.equals(Global.invoke(editor, "openMergeConfirmationDialog"));
            if (!pending.add(editor))
                return Boolean.FALSE;
            Global.tempLog("broken-links-merge", "start editor=" + editor.getTitle());
            List<IComparisonSession> sessions = new ArrayList<>();
            Object artifacts = Global.getField(editor, "comparisonArtifactsList");
            if (artifacts instanceof List<?> list)
                for (Object artifact : list)
                    if (Global.call(artifact, "getSession") instanceof IComparisonSession session
                        && !sessions.contains(session))
                        sessions.add(session);
            Global.tempLog("broken-links-merge", "sessions editor=" + System.identityHashCode(editor)
                + " count=" + sessions.size() + " artifactsType="
                + (artifacts == null ? "null" : artifacts.getClass().getName()));
            if (sessions.isEmpty())
            {
                pending.remove(editor);
                MessageDialog.openError(editor.getSite().getShell(), TITLE,
                    "Не удалось получить данные сравнения. Объединение остановлено.");
                return Boolean.FALSE;
            }
            AtomicBoolean changed = new AtomicBoolean();
            IComparisonSession.IComparisonTreeListener listener = events -> changed.set(true);
            sessions.forEach(session -> session.addComparisonTreeListener(listener));
            Job job = new Job(TITLE)
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    long started = System.nanoTime();
                    List<Finding> findings = new ArrayList<>();
                    String error = null;
                    boolean canceled = false;
                    try
                    {
                        SubMonitor progress = SubMonitor.convert(monitor, TITLE, sessions.size());
                        for (IComparisonSession session : sessions)
                        {
                            Global.tempLog("broken-links-merge", "session begin id="
                                + System.identityHashCode(session) + " type=" + session.getClass().getName());
                            SubMonitor part = progress.split(1);
                            session.runComparisonTreeReadonlyTask(new AbstractBmTask<Void>(TITLE)
                            {
                                @Override
                                public Void execute(IBmTransaction transaction, IProgressMonitor ignored)
                                {
                                    try (ComparisonContext context = ComparisonUtils.createComparisonContext(session))
                                    {
                                        context.setComparisonTransaction(transaction);
                                        try
                                        {
                                            new FinalComposition(session, context, part).check(findings);
                                        }
                                        finally
                                        {
                                            // Транзакцией дерева владеет runComparisonTreeReadonlyTask.
                                            context.setComparisonTransaction(null);
                                        }
                                    }
                                    return null;
                                }
                            });
                        }
                        canceled = monitor.isCanceled();
                    }
                    catch (OperationCanceledException e)
                    {
                        canceled = true;
                    }
                    catch (Throwable e)
                    {
                        Global.tempLogException("broken-links-merge", "failure", e);
                        error = "Не удалось проверить итоговый состав. Объединение остановлено.\n" + e.getMessage();
                    }
                    finally
                    {
                        monitor.done();
                        Global.tempLog("broken-links-merge", "finished ms="
                            + (System.nanoTime() - started) / 1_000_000 + " findings=" + findings.size()
                            + " canceled=" + canceled + " changed=" + changed.get());
                    }
                    String failure = error;
                    boolean wasCanceled = canceled;
                    Display.getDefault().asyncExec(() ->
                    {
                        sessions.forEach(session -> session.removeComparisonTreeListener(listener));
                        pending.remove(editor);
                        if (editor.getSite() == null || editor.getSite().getShell().isDisposed() || wasCanceled)
                            return;
                        boolean open = Arrays.stream(editor.getSite().getPage().getEditorReferences())
                            .anyMatch(reference -> reference.getEditor(false) == editor);
                        if (!open)
                            return;
                        if (failure != null || changed.get())
                        {
                            MessageDialog.openError(editor.getSite().getShell(), TITLE, failure != null ? failure
                                : "Настройки или данные сравнения изменились во время проверки. Повторите объединение.");
                            return;
                        }
                        Global.tempLog("broken-links-merge", "UI completion editor="
                            + System.identityHashCode(editor) + " findings=" + findings.size()
                            + " failure=" + failure + " changed=" + changed.get());
                        if (!findings.isEmpty())
                        {
                            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
                            NavigatorDropSupport.ensurePartialModel(editor);
                            String objectColumn = CompareConfigSearchDialogHook.getObjectColumnHeader(editor);
                            List<CompareSearchMatch> matches = new ArrayList<>(findings.size());
                            for (Finding finding : findings)
                            {
                                ComparisonNode node = finding.nodeId >= 0 ? finding.session.getNode(finding.nodeId) : null;
                                if (node == null)
                                    node = NavigatorDropSupport.findTopNode(finding.session, finding.ownerFqn);
                                IPartialModelNode partial = viewer != null && node != null
                                    ? NavigatorDropSupport.resolvePartialNode(editor, viewer, node) : null;
                                if (partial == null && viewer != null)
                                {
                                    TopComparisonNode owner = NavigatorDropSupport.findTopNode(finding.session, finding.ownerFqn);
                                    if (owner == null && node != null)
                                        owner = node instanceof TopComparisonNode top ? top : finding.session.getTopNodeOf(node);
                                    if (owner != null)
                                        partial = NavigatorDropSupport.resolvePartialNode(editor, viewer, owner);
                                }
                                // У ссылки может не быть собственной пометки — используем настраиваемого владельца.
                                while (partial != null && !partial.isCheckable())
                                    partial = partial.getParent();
                                List<CompareSearchMatch> standard = partial != null
                                    ? CompareConfigLowestCheckableFinder.buildMatches(List.of(partial), objectColumn) : List.of();
                                if (!standard.isEmpty())
                                {
                                    CompareSearchMatch row = standard.get(0);
                                    matches.add(new CompareSearchMatch(row.getComparisonNode(), row.getObjectPath(),
                                        row.getPropertyName(), row.getColumnSide(), finding.reference,
                                        row.getComparisonStatus(), row.getRowColorKind(), row.isCheckable(), finding.target));
                                }
                                else
                                    matches.add(new CompareSearchMatch(finding.ownerFqn, finding.owner, finding.property,
                                        objectColumn, finding.reference, "", CompareSearchMatch.RowColorKind.NONE,
                                        false, finding.target));
                                Global.tempLog("broken-links-merge", "result owner=" + finding.ownerFqn
                                    + " comparisonNode=" + finding.nodeId + " partial="
                                    + (partial != null ? partial.getNodeId() : "missing")
                                    + " checkable=" + (!standard.isEmpty() && standard.get(0).isCheckable()));
                            }
                            matches.sort(java.util.Comparator.comparing(CompareSearchMatch::getObjectPath,
                                String.CASE_INSENSITIVE_ORDER).thenComparing(CompareSearchMatch::getPropertyName,
                                    String.CASE_INSENSITIVE_ORDER).thenComparing(CompareSearchMatch::getMatchText,
                                        String.CASE_INSENSITIVE_ORDER));
                            Global.tempLog("broken-links-merge", "show results editor="
                                + System.identityHashCode(editor) + " rows=" + matches.size());
                            CompareConfigSearchDialogHook.showFindAllResults(editor, matches, "битые ссылки");
                            int answer = new MessageDialog(editor.getSite().getShell(),
                                Global.withPluginWindowTitle(TITLE), null,
                                "Это объединение образует битые ссылки (показаны в панели Поиск). Как их обработать?",
                                MessageDialog.QUESTION, new String[] { "Сохранить", "Очистить", "Отменить" }, 2).open();
                            Global.tempLog("broken-links-merge", "answer=" + answer);
                            if (answer < 0 || answer == 2)
                                return;
                            if (answer == 1)
                                synchronized (cleanupPlans)
                                {
                                    cleanupPlans.put(editor, new CleanupPlan(findings));
                                }
                        }
                        // Выбор обработки битых ссылок уже подтверждает запуск объединения.
                        approved.put(editor, !findings.isEmpty());
                        try
                        {
                            Global.invokeVoid(editor, "startMerge");
                        }
                        finally
                        {
                            approved.remove(editor);
                            synchronized (cleanupPlans)
                            {
                                cleanupPlans.remove(editor);
                            }
                        }
                    });
                    return canceled ? Status.CANCEL_STATUS : error != null
                        ? new Status(IStatus.ERROR, "tormozit.comfort", error) : Status.OK_STATUS;
                }
            };
            job.setUser(true);
            job.schedule();
            return Boolean.FALSE;
        }

        private static Object afterMerge(Object value)
        {
            if (!(value instanceof IEditorPart editor))
                return null;
            // План остаётся в карте до конца startMerge: задание коммита слияния должно найти его
            // и дождаться очистки, даже если она уже идёт отсюда.
            CleanupPlan plan;
            synchronized (cleanupPlans)
            {
                plan = cleanupPlans.get(editor);
            }
            if (plan == null || plan.isStarted())
                return null;
            Object status = Global.getField(editor, "mergeStatus");
            // EDT закрывает редактор при начале основной фазы и в startMerge сама
            // обходит проверку UI-статусов в этой ветви. runMergeProcess уже дождался конца пакета.
            boolean closedByMerge = Boolean.TRUE.equals(Global.getField(editor, "isEditorBeingDisposedByMergeStart"));
            boolean finished = closedByMerge || Boolean.TRUE.equals(Global.invoke(editor, "isMergeFinishedSuccessfully"));
            boolean success = status instanceof IStatus mergeStatus && mergeStatus.isOK()
                && finished;
            Global.tempLog("broken-links-merge", "cleanup mergeSuccess=" + success + " closedByMerge=" + closedByMerge
                + " finished=" + finished + " status=" + status);
            if (!success)
                return null;
            try
            {
                new org.eclipse.jface.dialogs.ProgressMonitorDialog(editor.getSite().getShell()).run(true, false,
                    monitor -> plan.cleanOnce(monitor));
            }
            catch (Throwable e)
            {
                Global.tempLogException("broken-links-merge", "cleanup failure", e);
                Throwable cause = e;
                while (cause.getCause() != null && cause.getCause() != cause)
                    cause = cause.getCause();
                MessageDialog.openError(editor.getSite().getShell(), Global.withPluginWindowTitle(TITLE),
                    "Объединение выполнено, но не удалось очистить найденные битые ссылки.\n" + cause);
            }
            return null;
        }

        /**
         * Задание штатного объединения Git, до сбора изменённых файлов в индекс. Очистка должна
         * попасть в коммит слияния, поэтому выполняется (или дожидается выполнения) здесь.
         */
        private static Object beforeCommit(Object callback)
        {
            Set<String> projects = new HashSet<>();
            if (Global.getField(callback, "dtProjects") instanceof List<?> list)
                for (Object project : list)
                    if (project instanceof IDtProject dtProject)
                        projects.add(dtProject.getName());
            List<CleanupPlan> plans;
            synchronized (cleanupPlans)
            {
                plans = new ArrayList<>(cleanupPlans.values());
            }
            Global.tempLog("broken-links-merge", "before commit projects=" + projects + " plans=" + plans.size());
            for (CleanupPlan plan : plans)
            {
                // Проекты задания не прочитаны — чистим все планы: лучше лишняя очистка, чем коммит с битой ссылкой.
                if (!projects.isEmpty() && Collections.disjoint(projects, plan.projects))
                    continue;
                try
                {
                    plan.cleanOnce(new NullProgressMonitor());
                    Global.tempLog("broken-links-merge", "before commit cleanup done projects=" + plan.projects);
                }
                catch (Throwable e)
                {
                    Global.tempLogException("broken-links-merge", "before commit cleanup failure", e);
                    Display.getDefault().asyncExec(() ->
                    {
                        var window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
                        MessageDialog.openError(window != null ? window.getShell() : null,
                            Global.withPluginWindowTitle(TITLE),
                            "Не удалось очистить найденные битые ссылки до фиксации объединения.\n" + e);
                    });
                }
            }
            return null;
        }

        private static final class CleanupPlan
        {
            private final Map<com._1c.g5.v8.bm.integration.IBmModel, Map<String, Set<String>>> owners = new IdentityHashMap<>();
            private final Map<com._1c.g5.v8.bm.integration.IBmModel, IDtProject> modelProjects = new IdentityHashMap<>();
            final Set<String> projects = new HashSet<>();
            /** Читается без блокировки плана: поток интерфейса не должен ждать очистку. */
            private volatile boolean started;

            CleanupPlan(List<Finding> findings)
            {
                for (Finding finding : findings)
                {
                    var source = finding.session.getDataSource(ComparisonSide.MAIN);
                    projects.add(source.getProjectName());
                    modelProjects.put(source.getBmModel(), source.getDtProject());
                    if (!owners.containsKey(source.getBmModel()))
                        Global.tempLog("broken-links-merge", "cleanup plan project=" + source.getProjectName()
                            + " source=" + source.getType() + " model=" + source.getBmModel().getId());
                    owners.computeIfAbsent(source.getBmModel(),
                        ignored -> new HashMap<>()).computeIfAbsent(finding.ownerFqn, ignored -> new HashSet<>())
                        .add(finding.referenceKey);
                }
            }

            boolean isStarted()
            {
                return started;
            }

            /**
             * Один раз на план. Второй вызывающий (редактор или задание коммита слияния) ждёт
             * конца очистки и выходит: оба должны продолжать только после записи файлов.
             */
            synchronized void cleanOnce(IProgressMonitor monitor)
            {
                if (started)
                    return;
                // Повтор после сбоя не нужен: причина та же, а сообщение уже показано.
                started = true;
                clean(monitor);
            }

            private void clean(IProgressMonitor monitor)
            {
                int total = owners.values().stream().mapToInt(Map::size).sum();
                SubMonitor progress = SubMonitor.convert(monitor, "Очистка битых ссылок", Math.max(1, total));
                try
                {
                    for (var model : owners.entrySet())
                    {
                        // IBmModel.execute только фиксирует транзакцию, без записи файла.
                        // save(true), как и endBatchSession, ждёт экспорт под блокировкой Reactor:
                        // штатная сортировка после объединения не может выполнить свою задачу.
                        // save(false) ставит экспорт в очередь; ждём EXP_O/EXP_B отдельно, вне
                        // блокировки Reactor, как SynchronizationManager.saveNow (dt-core-26).
                        var provider = Global.getOsgiService(
                            com._1c.g5.v8.dt.core.platform.IDerivedDataManagerProvider.class);
                        IDtProject project = modelProjects.get(model.getKey());
                        var derived = provider != null && project != null ? provider.get(project) : null;
                        if (derived == null)
                            throw new IllegalStateException("Недоступен менеджер экспорта проекта: " + model.getKey().getId());
                        var editing = model.getKey().createLocalContext("Очистка битых ссылок");
                        try
                        {
                            editing.execute(new AbstractBmTask<Void>("Очистка битых ссылок")
                            {
                                @Override
                                public Void execute(IBmTransaction transaction, IProgressMonitor ignored)
                                {
                                    for (var entry : model.getValue().entrySet())
                                    {
                                        progress.subTask(entry.getKey());
                                        EObject owner = transaction.getTopObjectByFqn(entry.getKey());
                                        if (owner == null)
                                            throw new IllegalStateException("Не найден объект после объединения: " + entry.getKey());
                                        List<ReferenceSlot> broken = referenceSlots(owner, entry.getValue(), progress);
                                        int removed = 0;
                                        for (int i = broken.size() - 1; i >= 0; i--)
                                        {
                                            var reference = broken.get(i);
                                            if (reference.target == null || !reference.target.eIsProxy())
                                                continue;
                                            URI uri = EcoreUtil.getURI(reference.target);
                                            String key = FinalComposition.fqn(uri) + "#" + uri.fragment();
                                            if (entry.getValue().contains(key))
                                            {
                                                reference.clear();
                                                removed++;
                                            }
                                        }
                                        Global.tempLog("broken-links-merge", "cleanup owner=" + entry.getKey() + " removed=" + removed);
                                        progress.worked(1);
                                    }
                                    return null;
                                }
                            });
                            Global.tempLog("broken-links-merge", "cleanup save start model=" + model.getKey().getId()
                                + " dirty=" + editing.isDirty());
                            editing.save(false);
                            progress.subTask("Сохранение очищенных объектов: " + project.getName());
                            try
                            {
                                if (!derived.waitComputation(-1, true, "EXP_O", "EXP_B"))
                                    throw new IllegalStateException("Не завершён экспорт проекта: " + project.getName());
                            }
                            catch (InterruptedException e)
                            {
                                Thread.currentThread().interrupt();
                                throw new IllegalStateException("Прервано сохранение очищенных объектов: " + project.getName(), e);
                            }
                        }
                        finally
                        {
                            editing.dispose();
                        }
                        Global.tempLog("broken-links-merge", "cleanup write returned model=" + model.getKey().getId());
                        model.getKey().executeReadonlyTask(new AbstractBmTask<Void>("Проверка результата очистки")
                        {
                            @Override
                            public Void execute(IBmTransaction transaction, IProgressMonitor ignored)
                            {
                                for (var entry : model.getValue().entrySet())
                                {
                                    EObject owner = transaction.getTopObjectByFqn(entry.getKey());
                                    int remaining = 0;
                                    for (var reference : referenceSlots(owner, entry.getValue(), progress))
                                    {
                                        if (reference.target == null || !reference.target.eIsProxy())
                                            continue;
                                        URI uri = EcoreUtil.getURI(reference.target);
                                        String key = FinalComposition.fqn(uri) + "#" + uri.fragment();
                                        if (entry.getValue().contains(key))
                                        {
                                            remaining++;
                                            Global.tempLog("broken-links-merge", "cleanup verify remaining owner="
                                                + entry.getKey() + " reference=" + key);
                                        }
                                    }
                                    Global.tempLog("broken-links-merge", "cleanup verify owner=" + entry.getKey()
                                        + " exists=" + (owner != null) + " remaining=" + remaining);
                                    if (remaining != 0)
                                        throw new IllegalStateException("После очистки остались битые ссылки: " + entry.getKey());
                                }
                                return null;
                            }
                        });
                    }
                }
                finally
                {
                    progress.done();
                }
            }
        }

        private record Finding(IComparisonSession session, long nodeId, String owner, String ownerFqn, String property,
            String reference, String target, String referenceKey) {}

        /** Адрес сохранённой ссылки: одиночное свойство или элемент списка. Проверки EDT не меняет. */
        private record ReferenceSlot(EObject owner, EReference feature, int index, EObject target)
        {
            void clear()
            {
                if (!feature.isChangeable())
                    throw new IllegalStateException("Нельзя очистить свойство: " + feature.getName());
                // В составах с настройками удаляется запись целиком, как при прежней очистке.
                if (owner instanceof com._1c.g5.v8.dt.metadata.mdclass.ExchangePlanContentItem && "mdObject".equals(feature.getName())
                    || owner instanceof com._1c.g5.v8.dt.metadata.mdclass.CommonAttributeContentItem && "metadata".equals(feature.getName())
                    || owner instanceof com._1c.g5.v8.dt.rights.model.ObjectRights && "object".equals(feature.getName()))
                {
                    EcoreUtil.remove(owner);
                }
                else if (feature.isMany())
                {
                    ((List<?>)owner.eGet(feature)).remove(index);
                    if (owner instanceof com._1c.g5.v8.dt.mcore.TypeDescription description
                        && "types".equals(feature.getName()) && description.getTypes().isEmpty()
                        // Только свойство типа значения. Владельцы, регистраторы,
                        // источник подписки и прочие наборы ссылок допускают пустой состав.
                        && description.eContainingFeature() != null
                        && "type".equals(description.eContainingFeature().getName()))
                    {
                        MdReferenceSupport.replaceEmptyValueTypeWithString(description);
                        Global.tempLog("broken-links-merge", "cleanup empty value type replaced with String(10) owner="
                            + EcoreUtil.getURI(description));
                    }
                }
                else
                    owner.eUnset(feature);
            }
        }

        private static List<ReferenceSlot> referenceSlots(EObject root, Set<String> targets, IProgressMonitor monitor)
        {
            if (root == null)
                return List.of();
            List<ReferenceSlot> result = new ArrayList<>();
            Deque<EObject> queue = new ArrayDeque<>();
            queue.add(root);
            while (!queue.isEmpty())
            {
                if (monitor.isCanceled())
                    throw new OperationCanceledException();
                EObject owner = queue.removeFirst();
                for (EReference feature : owner.eClass().getEAllReferences())
                {
                    if (feature.isContainer() || feature.isDerived() || feature.isTransient() || feature.isVolatile())
                        continue;
                    Object value = owner.eGet(feature, true);
                    if (value instanceof EObject target)
                    {
                        if (feature.isContainment())
                        {
                            target = EcoreUtil.resolve(target, owner);
                            if (!(target instanceof IBmObject bm) || !bm.bmIsTop())
                                queue.addLast(target);
                        }
                        else if (isPlannedTarget(target, targets))
                            result.add(new ReferenceSlot(owner, feature, -1, (EObject)owner.eGet(feature, true)));
                    }
                    else if (value instanceof List<?> list)
                        for (int index = 0; index < list.size(); index++)
                        {
                            Object item = list.get(index);
                            if (item instanceof EObject target)
                            {
                                if (feature.isContainment())
                                {
                                    target = EcoreUtil.resolve(target, owner);
                                    if (!(target instanceof IBmObject bm) || !bm.bmIsTop())
                                        queue.addLast(target);
                                }
                                else if (isPlannedTarget(target, targets))
                                    result.add(new ReferenceSlot(owner, feature, index, (EObject)list.get(index)));
                            }
                        }
                }
            }
            return result;
        }

        private static boolean isPlannedTarget(EObject target, Set<String> targets)
        {
            URI uri = EcoreUtil.getURI(target);
            return targets.contains(FinalComposition.fqn(uri) + "#" + uri.fragment());
        }

        /** Только значения ссылок и наложение адресов: без пробного объединения и копирования проекта. */
        private static final class FinalComposition
        {
            private final IComparisonSession session;
            private final ComparisonContext context;
            private final SubMonitor progress;
            private final List<ComparisonNode> nodes = new ArrayList<>();
            private final Map<String, Delta> delta = new HashMap<>();
            private final Map<String, String> otherToFinal = new HashMap<>();
            private final Map<String, String> renamed = new HashMap<>();
            private final Set<String> membershipChanges = new HashSet<>();
            private final Set<String> affectedReferenceKeys = new HashSet<>();
            private final Map<URI, Boolean> affectedTargets = new HashMap<>();
            private final Map<Long, ComparisonNode> mainNodes = new HashMap<>();
            private final Map<Long, ComparisonNode> otherNodes = new HashMap<>();
            private final Map<String, Resolution> existence = new HashMap<>();
            private final Map<URI, Boolean> initialMainExistence = new HashMap<>();
            private final Map<Long, Resolution> targetStates = new HashMap<>();
            private final Map<Long, Boolean> enabled = new HashMap<>();
            private final List<Reference> references = new ArrayList<>();

            private record Delta(boolean exists, ComparisonSide source, String sourceFqn) {}
            private record Pair(EObject main, EObject other, ComparisonNode node, ComparisonSide side) {}
            private record Reference(long nodeId, String owner, String ownerFqn, String property, EObject target,
                ComparisonSide side, boolean imported) {}
            private record Resolution(boolean exists, String target, String navigation) {}

            FinalComposition(IComparisonSession session, ComparisonContext context, SubMonitor monitor)
            {
                this.session = session;
                this.context = context;
                this.progress = SubMonitor.convert(monitor, TITLE, 100);
            }

            void check(List<Finding> findings)
            {
                Global.tempLog("broken-links-merge", "composition begin session=" + System.identityHashCode(session));
                collectNodes(progress.split(20));
                Global.tempLog("broken-links-merge", "nodes collected count=" + nodes.size());
                buildNamespace(progress.split(20));
                Global.tempLog("broken-links-merge", "namespace delta=" + delta.size()
                    + " renamed=" + renamed.size() + " membershipChanges=" + membershipChanges);
                if (membershipChanges.isEmpty())
                {
                    Global.tempLog("broken-links-merge", "composition skip: no membership changes");
                    return;
                }
                collectReferences(progress.split(60), findings);
                Global.tempLog("broken-links-merge", "composition end references=" + references.size()
                    + " affectedTargets=" + affectedTargets.size() + " findings=" + findings.size());
            }

            private void checkReferences(SubMonitor checking, List<Finding> findings)
            {
                checking.subTask("Проверка ссылок итогового состава");
                checking.setWorkRemaining(Math.max(1, references.size()));
                for (Reference reference : references)
                {
                    checking.checkCanceled();
                    URI uri = EcoreUtil.getURI(reference.target);
                    String sourceFqn = fqn(uri);
                    String target = reference.side == ComparisonSide.OTHER
                        ? translate(sourceFqn, otherToFinal) : translate(sourceFqn, renamed);
                    if (!reference.imported && !affectedReferenceKeys.contains(sourceFqn + "#" + uri.fragment()))
                    {
                        checking.worked(1);
                        continue;
                    }
                    String key = reference.side + ":" + uri + ":" + reference.target.eClass().getName();
                    Resolution resolution = existence.computeIfAbsent(key, ignored -> resolve(reference, uri, target));
                    Global.tempLog("broken-links-merge", "analyze composition reference owner=" + reference.owner
                            + " side=" + reference.side + " imported=" + reference.imported + " uri=" + uri + " target=" + target
                            + " exists=" + resolution.exists + " finalTarget=" + resolution.target);
                    if (!resolution.exists && reference.side == ComparisonSide.MAIN && !reference.imported
                        && !existedInMain(reference.target, uri))
                    {
                        Global.tempLog("broken-links-merge", "skip pre-existing broken reference owner="
                            + reference.owner + " uri=" + uri + " affected="
                            + affectedReferenceKeys.contains(sourceFqn + "#" + uri.fragment()));
                    }
                    else if (!resolution.exists)
                        findings.add(new Finding(session, reference.nodeId, localized(reference.owner), reference.ownerFqn,
                            reference.property,
                            localized(resolution.target), resolution.navigation,
                            referenceKey(reference.target, reference.side)));
                    checking.worked(1);
                }
                checking.done();
            }

            private boolean existedInMain(EObject target, URI uri)
            {
                return initialMainExistence.computeIfAbsent(uri, key ->
                {
                    var source = session.getDataSource(ComparisonSide.MAIN);
                    if (source == null || source.getBmModel() == null)
                        throw new IllegalStateException("Недоступна исходная модель основной конфигурации");
                    // Исходный URI без наложения удалений и переименований итогового состава.
                    EObject original = source.getBmModel().getEngine().resolve(key, target.eClass());
                    boolean exists = original != null && !original.eIsProxy();
                    Global.tempLog("broken-links-merge", "initial main target uri=" + key + " exists=" + exists);
                    return exists;
                });
            }

            private void collectNodes(SubMonitor monitor)
            {
                monitor.subTask("Чтение изменений объектов метаданных");
                Deque<ComparisonNode> queue = new ArrayDeque<>();
                queue.add(session.getRootNode());
                while (!queue.isEmpty())
                {
                    monitor.checkCanceled();
                    ComparisonNode node = queue.removeFirst();
                    nodes.add(node);
                    if (!(node instanceof com._1c.g5.v8.dt.compare.model.ReferenceFeatureComparisonNode)
                        && !(node instanceof com._1c.g5.v8.dt.compare.model.ReferencedObjectsComparisonNode))
                        queue.addAll(node.getChildren());
                    monitor.setWorkRemaining(Math.max(1, queue.size() + 1));
                    monitor.worked(1);
                    monitor.subTask("Чтение изменений объектов метаданных: " + nodes.size());
                }
                monitor.done();
            }

            private void buildNamespace(SubMonitor monitor)
            {
                monitor.subTask("Расчёт итогового состава объектов метаданных");
                monitor.setWorkRemaining(Math.max(1, nodes.size()));
                // Сначала имена всех объектов: адрес ребёнка зависит от итогового имени родителя.
                for (ComparisonNode node : nodes)
                {
                    monitor.checkCanceled();
                    if (node instanceof MatchedObjectsComparisonNode matched
                        && !(node instanceof com._1c.g5.v8.dt.compare.model.ReferencedObjectsComparisonNode))
                    {
                        if (matched.getMainObjectId() != null)
                            mainNodes.put(matched.getMainObjectId(), node);
                        if (matched.getOtherObjectId() != null)
                            otherNodes.put(matched.getOtherObjectId(), node);
                    }
                    if (node instanceof TopComparisonNode top && isMetadata(node))
                    {
                        String main = top.getMainSymlink();
                        String other = top.getOtherSymlink();
                        if (main != null && other != null && !main.equals(other) && isEnabled(node))
                        {
                            ComparisonNode name = featureNode(node, "name");
                            // Штатный prepareRenameOperations проверяет пометку свойства «Имя».
                            if (name != null && !name.isOneSideNode() && isEnabled(name))
                            {
                                int dot = main.lastIndexOf('.');
                                String newName = other.substring(other.lastIndexOf('.') + 1);
                                renamed.put(main, (dot >= 0 ? translate(main.substring(0, dot), renamed) + "." : "") + newName);
                            }
                        }
                    }
                    monitor.worked(1);
                }
                Map<String, Delta> additions = new HashMap<>();
                for (ComparisonNode node : nodes)
                {
                    monitor.checkCanceled();
                    if (!(node instanceof TopComparisonNode top) || !isMetadata(node))
                        continue;
                    String main = top.getMainSymlink();
                    String other = top.getOtherSymlink();
                    boolean selected = isEnabled(node);
                    boolean survives = main != null ? !deletedTop(node, other != null, selected) && !deletedAncestor(node)
                        : other != null && selected && (!session.isThreeWay() || !node.isAncestorObjectExists()
                            || rule(node) == MergeRule.GET_FROM_OTHER);
                    String result = main != null ? translate(main, renamed) : translate(other, otherToFinal);
                    if (main != null && !survives || main == null && survives)
                    {
                        membershipChanges.add(main != null ? main : other);
                        membershipChanges.add(result);
                    }
                    targetStates.put(node.bmGetId(), new Resolution(survives, result, main != null ? main : other));
                    if (other != null && survives)
                        otherToFinal.put(other, result);
                    if (main != null && (!survives || !main.equals(result)))
                        delta.put(main, new Delta(false, ComparisonSide.MAIN, main));
                    if (survives)
                        additions.put(result, new Delta(true, main != null ? ComparisonSide.MAIN : ComparisonSide.OTHER,
                            main != null ? main : other));
                }
                // При обмене именами A ↔ B удаление старого имени не перекрывает новое.
                delta.putAll(additions);
                monitor.done();
            }

            private boolean isMetadata(ComparisonNode node)
            {
                if (!(node instanceof MatchedObjectsComparisonNode))
                    return false;
                var type = session.getMatchedObjectsEClass(node);
                return type != null && MdClassPackage.Literals.MD_OBJECT.isSuperTypeOf(type);
            }

            private boolean isEnabled(ComparisonNode node)
            {
                Boolean cached = enabled.get(node.bmGetId());
                if (cached != null)
                    return cached;
                // isInScope в EDT работает только для узлов с символическим именем;
                // для свойств и элементов состава область наследуется от владельца.
                boolean result = selected(node)
                    && (!(node instanceof com._1c.g5.v8.dt.compare.model.SymlinkComparisonNode) || session.isInScope(node));
                ComparisonNode parent = node.getParent();
                // Корень сравнения — контейнер, его пометка не управляет свойствами конфигурации.
                if (result && parent != null && parent != session.getRootNode())
                    result = isEnabled(parent);
                enabled.put(node.bmGetId(), result);
                return result;
            }

            private static boolean selected(ComparisonNode node)
            {
                return node.getMergeSettings() != null && node.getMergeSettings().isMustBeMerged();
            }

            private static MergeRule rule(ComparisonNode node)
            {
                return node.getMergeSettings() != null ? node.getMergeSettings().getMergeRule() : MergeRule.DO_NOT_MERGE;
            }

            private boolean deletedTop(ComparisonNode node, boolean hasOther, boolean selected)
            {
                // Корень сравнения — служебный контейнер, а не удаляемый объект конфигурации.
                return !(node instanceof com._1c.g5.v8.dt.compare.model.RootComparisonNode)
                    && !hasOther && selected && (rule(node) == MergeRule.GET_FROM_OTHER
                    || session.isThreeWay() && node.isAncestorObjectExists()
                        && rule(node) == MergeRule.MERGE_PRIORITIZING_OTHER);
            }

            private boolean deletedAncestor(ComparisonNode node)
            {
                for (ComparisonNode parent = node.getParent(); parent != null; parent = parent.getParent())
                    if (parent instanceof TopComparisonNode top
                        && deletedTop(parent, top.getOtherSymlink() != null, isEnabled(parent)))
                    {
                        Global.tempLog("broken-links-merge", "deleted ancestor node=" + node.bmGetId()
                            + " parent=" + parent.bmGetId() + " main=" + top.getMainSymlink()
                            + " other=" + top.getOtherSymlink() + " rule=" + rule(parent));
                        return true;
                    }
                return false;
            }

            private void collectReferences(SubMonitor monitor, List<Finding> findings)
            {
                monitor.subTask("Чтение ссылок метаданных");
                Object nativeTransaction = Global.call(context.getDataSourceContext().getTransaction(ComparisonSide.MAIN),
                    "getTransaction");
                if (!(nativeTransaction instanceof IBmTransaction transaction))
                    throw new IllegalStateException("Не удалось открыть модель конфигурации для проверки");
                Map<Long, Pair> candidates = new HashMap<>();
                // Обратный индекс включает и ссылки неизменённой части, и уже неразрешимые URI.
                // Подчинённые объекты и произведённые типы имеют отдельные URI.
                Set<String> targetUris = affectedReferenceKeys;
                Set<URI> visitedTargets = new HashSet<>();
                SubMonitor reading = monitor.split(20).setWorkRemaining(Math.max(1, nodes.size()));
                for (ComparisonNode changed : nodes)
                {
                    monitor.checkCanceled();
                    reading.worked(1);
                    if (!(changed instanceof TopComparisonNode top) || !isMetadata(changed)
                        || !(top.getMainSymlink() == null ? targetStates.get(changed.bmGetId()).exists
                            : !targetStates.get(changed.bmGetId()).exists))
                        continue;
                    EObject target = compared(changed, top.getMainSymlink() != null ? ComparisonSide.MAIN : ComparisonSide.OTHER);
                    if (target == null)
                        continue;
                    if (top.getMainSymlink() == null && target instanceof IBmObject bm)
                    {
                        IBmObject root = bm.bmGetTopObject();
                        ComparisonNode rootNode = otherNodes.get(root.bmGetId());
                        EObject main = rootNode instanceof MatchedObjectsComparisonNode matched
                            && matched.getMainObjectId() != null ? compared(rootNode, ComparisonSide.MAIN) : null;
                        long key = main instanceof IBmObject existing ? existing.bmGetId() : -root.bmGetId();
                        candidates.putIfAbsent(key, new Pair(main, root, rootNode,
                            main != null ? ComparisonSide.MAIN : ComparisonSide.OTHER));
                    }
                    Deque<EObject> targets = new ArrayDeque<>();
                    targets.add(target);
                    while (!targets.isEmpty())
                    {
                        monitor.checkCanceled();
                        EObject item = targets.removeFirst();
                        URI uri = EcoreUtil.getURI(item);
                        if (!visitedTargets.add(uri))
                            continue;
                        if (MdReferenceSupport.isMetadataReferenceTarget(item))
                        {
                            targetUris.add(fqn(uri) + "#" + uri.fragment());
                            Global.tempLog("broken-links-merge", "affected target origin node=" + changed.bmGetId()
                                + " main=" + top.getMainSymlink() + " other=" + top.getOtherSymlink()
                                + " selected=" + isEnabled(changed) + " rule=" + rule(changed)
                                + " survives=" + targetStates.get(changed.bmGetId()).exists + " uri=" + uri);
                        }
                        // Ссылка цвета/шрифта/рамки ведёт к вычисляемому представлению изменяемого элемента стиля.
                        EObject appearance = item instanceof com._1c.g5.v8.dt.metadata.mdclass.StyleItem style
                            ? style.getAppearanceItem()
                            : item instanceof com._1c.g5.v8.dt.metadata.mdclass.PaletteColor color
                                ? color.getAppearanceItem() : null;
                        if (appearance != null && MdReferenceSupport.isMetadataReferenceTarget(appearance))
                        {
                            URI appearanceUri = EcoreUtil.getURI(appearance);
                            targetUris.add(fqn(appearanceUri) + "#" + appearanceUri.fragment());
                            Global.tempLog("broken-links-merge", "style target owner=" + uri + " appearance=" + appearanceUri);
                        }
                        // Вычисляемые контексты форм не дают целей ссылок метаданных.
                        for (EReference feature : item.eClass().getEAllContainments())
                        {
                            if (feature.isDerived() || feature.isTransient() || feature.isVolatile())
                                continue;
                            Object contents = item.eGet(feature, true);
                            if (contents instanceof EObject child)
                                targets.addLast(child);
                            else if (contents instanceof List<?> list)
                                for (Object value : list)
                                    if (value instanceof EObject child)
                                        targets.addLast(child);
                        }
                    }
                }
                reading.done();
                Object otherNative = Global.call(context.getDataSourceContext().getTransaction(ComparisonSide.OTHER),
                    "getTransaction");
                if (!(otherNative instanceof IBmTransaction otherTransaction))
                    throw new IllegalStateException("Не удалось открыть вторую модель для проверки ссылок");
                SubMonitor indexing = monitor.split(30).setWorkRemaining(Math.max(1, targetUris.size() * 2));
                indexing.subTask("Поиск владельцев ссылок на изменяемые объекты");
                collectReferringOwners(transaction, ComparisonSide.MAIN, targetUris, candidates, indexing);
                collectReferringOwners(otherTransaction, ComparisonSide.OTHER, targetUris, candidates, indexing);
                indexing.done();
                List<Pair> owners = new ArrayList<>(candidates.values());
                monitor.setWorkRemaining(Math.max(1, owners.size()));
                for (Pair owner : owners)
                {
                    monitor.checkCanceled();
                    references.clear();
                    collectOwner(owner);
                    checkReferences(monitor.split(1), findings);
                }
                Global.tempLog("broken-links-merge", "analyze all references owners=" + owners.size()
                    + " targetUris=" + targetUris.size() + " changedTargets=" + membershipChanges.size()
                    + " findings=" + findings.size());
                monitor.done();
            }

            private void collectReferringOwners(IBmTransaction transaction, ComparisonSide side,
                Set<String> targets, Map<Long, Pair> owners, SubMonitor monitor)
            {
                IBmObject configuration = transaction.getTopObjectByFqn("Configuration");
                if (configuration == null)
                    throw new IllegalStateException("Не найдена конфигурация: " + side);
                URI base = EcoreUtil.getURI(configuration).trimFragment().trimSegments(1);
                for (String key : targets)
                {
                    monitor.checkCanceled();
                    int separator = key.indexOf('#');
                    String fragment = key.substring(separator + 1);
                    URI uri = base.appendSegment(key.substring(0, separator))
                        .appendFragment("null".equals(fragment) ? null : fragment);
                    for (var link : transaction.getReferences(uri))
                    {
                        if (!transaction.getNamespace().equals(link.getNamespace()))
                            continue;
                        IBmObject object = transaction.getObjectById(link.getObjectId());
                        if (object == null)
                            continue;
                        IBmObject root = object.bmGetTopObject();
                        // Тот же исключённый служебный объект, что в MdObjectComparisonParticipant.
                        if ("command_interface_root".equals(root.bmGetFqn()))
                            continue;
                        ComparisonNode node = (side == ComparisonSide.MAIN ? mainNodes : otherNodes).get(root.bmGetId());
                        if (node instanceof TopComparisonNode top
                            && deletedTop(node, top.getOtherSymlink() != null, isEnabled(node)))
                            continue;
                        if (side == ComparisonSide.MAIN)
                            owners.putIfAbsent(root.bmGetId(), new Pair(root,
                                node != null ? compared(node, ComparisonSide.OTHER) : null, node, side));
                        else if (node instanceof MatchedObjectsComparisonNode matched && matched.getMainObjectId() != null)
                        {
                            EObject main = compared(node, ComparisonSide.MAIN);
                            if (main instanceof IBmObject bm)
                                owners.put(bm.bmGetId(), new Pair(main, root, node, ComparisonSide.MAIN));
                        }
                        else if (node != null && isEnabled(node)
                            && (!session.isThreeWay() || !node.isAncestorObjectExists() || rule(node) == MergeRule.GET_FROM_OTHER))
                            owners.putIfAbsent(-root.bmGetId(), new Pair(null, root, node, ComparisonSide.OTHER));
                    }
                    monitor.worked(1);
                }
            }

            private EObject compared(ComparisonNode node, ComparisonSide side)
            {
                var objects = session.getComparedObjects(node, context);
                return objects != null && objects.getComparedObject(side) instanceof EObject object ? object : null;
            }

            private void collectOwner(Pair owner)
            {
                EObject root = owner.main != null ? owner.main : owner.other;
                String name = ((IBmObject)root).bmGetFqn();
                if (name == null)
                    throw new IllegalStateException("Не определён адрес объекта метаданных");
                String finalName = translate(name, owner.side == ComparisonSide.OTHER ? otherToFinal : renamed);
                Global.tempLog("broken-links-merge", "collect owner exact target scope owner=" + name
                    + " main=" + (owner.main != null) + " other=" + (owner.other != null) + " side=" + owner.side
                    + " affectedReferenceKeys=" + affectedReferenceKeys.size());
                Delta state = longest(finalName, delta);
                if (state != null && !state.exists)
                    return;
                Deque<Pair> queue = new ArrayDeque<>();
                queue.add(owner);
                while (!queue.isEmpty())
                {
                    progress.checkCanceled();
                    Pair current = queue.removeFirst();
                    EObject object = current.main != null ? current.main : current.other;
                    if (current.node != null && isEnabled(current.node)
                        && (rule(current.node) == MergeRule.CUSTOM_MERGE
                            || rule(current.node) == MergeRule.MERGE_USING_EXTERNAL_TOOL))
                        throw new IllegalStateException("Не удалось определить итоговые ссылки при ручном объединении");
                    String path = object instanceof IBmObject bm && bm.bmIsTop() && bm.bmGetFqn() != null
                        ? translate(bm.bmGetFqn(), current.side == ComparisonSide.OTHER ? otherToFinal : renamed) : finalName;
                    long id = current.node != null ? current.node.bmGetId()
                        : owner.node != null ? owner.node.bmGetId() : -1;
                    for (EReference feature : object.eClass().getEAllReferences())
                    {
                        if (feature.isContainer() || feature.isDerived() || feature.isTransient() || feature.isVolatile()
                            || !feature.isContainment() && current.main != null && !mayAffect(current, feature))
                            continue;
                        for (Pair value : project(current, feature.getName()))
                        {
                            if (feature.isContainment())
                            {
                                EObject mainChild = value.main != null ? EcoreUtil.resolve(value.main, current.main) : null;
                                EObject otherChild = value.other != null ? EcoreUtil.resolve(value.other, current.other) : null;
                                EObject child = mainChild != null ? mainChild : otherChild;
                                if (child.eIsProxy())
                                    throw new IllegalStateException("Не удалось прочитать вложенный объект: " + EcoreUtil.getURI(child));
                                if (child instanceof IBmObject bm && bm.bmIsTop())
                                    continue;
                                ComparisonNode node = value.node;
                                if (node == null && child instanceof IBmObject bm)
                                    node = (value.side == ComparisonSide.MAIN ? mainNodes : otherNodes).get(bm.bmGetId());
                                queue.addLast(new Pair(mainChild, otherChild, node, value.side));
                            }
                            else
                            {
                                EObject target = value.side == ComparisonSide.OTHER ? value.other : value.main;
                                if (target == null)
                                    continue;
                                if (isRemovedCompositionReference(object, feature, target, value.side))
                                    continue;
                                // Внутренние связи форм/контекстов не являются ссылками метаданных.
                                if (!MdReferenceSupport.isMetadataReferenceTarget(target))
                                    continue;
                                URI uri = EcoreUtil.getURI(target);
                                if ("unresolved".equals(uri.scheme()))
                                    Global.tempLog("broken-links-merge", "unresolved reference owner="
                                        + EcoreUtil.getURI(object) + " feature=" + feature.getName()
                                        + " targetClass=" + target.eClass().getName() + " uri=" + uri);
                                String targetName = fqn(uri);
                                boolean imported = current.main == null && value.side == ComparisonSide.OTHER;
                                if (!imported && !affectedReferenceKeys.contains(targetName + "#" + uri.fragment()))
                                    continue;
                                String property = switch (feature.getName())
                                {
                                    case "types", "type" -> "Тип";
                                    case "picture" -> "Картинка";
                                    case "color" -> "Цвет";
                                    case "font" -> "Шрифт";
                                    case "border" -> "Рамка";
                                    case "source" -> "Источник";
                                    case "rights" -> "Права";
                                    case "content", "metadata", "mdObject", "object" -> "Состав";
                                    default -> feature.getName();
                                };
                                references.add(new Reference(value.node != null ? value.node.bmGetId() : id,
                                    path, finalName, property, target, value.side, imported));
                            }
                        }
                    }
                }
            }

            /** EDT убирает из состава родителя только объекты, удаляемые этим объединением. */
            private boolean isRemovedCompositionReference(EObject owner, EReference feature, EObject target,
                ComparisonSide side)
            {
                if (side != ComparisonSide.MAIN || !feature.isMany()
                    || feature.getEAnnotation("http://www.1c.ru/v8/dt/metadata/MdClass") == null
                    || target.eIsProxy() || !(target instanceof IBmObject bm) || !bm.bmIsTop()
                    || !(owner instanceof IBmObject holder) || holder.bmGetNamespace() != bm.bmGetNamespace())
                    return false;
                ComparisonNode node = mainNodes.get(bm.bmGetId());
                Resolution state = node != null ? targetStates.get(node.bmGetId()) : null;
                String name = bm.bmGetFqn();
                // Как в MdReferenceSupport.detachedFromConfiguration: у вложенной подсистемы
                // родитель — подсистема, у корневого объекта — конфигурация.
                int nameDot = name != null ? name.lastIndexOf('.') : -1;
                int parentEnd = nameDot > 0 ? name.lastIndexOf('.', nameDot - 1) : -1;
                String parent = parentEnd > 0 ? name.substring(0, parentEnd) : "Configuration";
                return name != null && state != null && !state.exists
                    && parent.equals(holder.bmGetFqn());
            }

            private boolean mayAffect(Pair owner, EReference feature)
            {
                return mayAffect(owner.main, feature) || mayAffect(owner.other, feature);
            }

            private boolean mayAffect(EObject object, EReference feature)
            {
                if (object == null)
                    return false;
                EStructuralFeature actual = object.eClass().getEStructuralFeature(feature.getName());
                if (actual == null)
                    return false;
                Object value = object.eGet(actual, true);
                if (value instanceof EObject target)
                    return affectedTarget(target);
                if (value instanceof List<?> list)
                {
                    // Читаем ссылки штатным BM-геттером, не копируя список.
                    for (int i = 0; i < list.size(); i++)
                    {
                        Object entry = list.get(i);
                        if (entry instanceof EObject target && affectedTarget(target))
                            return true;
                    }
                }
                return false;
            }

            private boolean affectedTarget(EObject target)
            {
                URI uri = EcoreUtil.getURI(target);
                return affectedTargets.computeIfAbsent(uri, key ->
                {
                    String name = fqn(key);
                    // Полный URI отличает изменённый реквизит от старой битой ссылки
                    // на соседний реквизит того же справочника. Цели добавленных/удалённых
                    // объектов, включая сохранённые подчинённые объекты и типы, собраны выше.
                    return affectedReferenceKeys.contains(name + "#" + key.fragment());
                });
            }

            /** Проекция одного свойства: неизменённые элементы MAIN сохраняются, пометки индивидуальны. */
            private List<Pair> project(Pair owner, String name)
            {
                List<EObject> main = values(owner.main, name);
                List<EObject> other = values(owner.other, name);
                ComparisonNode feature = owner.node != null ? featureNode(owner.node, name) : null;
                if (owner.main == null)
                {
                    // importEmfObject/importMany* пропускают непомеченные свойства и элементы
                    // даже внутри целиком добавляемого объекта.
                    if (feature != null && !isEnabled(feature))
                        return List.of();
                    EStructuralFeature imported = owner.other.eClass().getEStructuralFeature(name);
                    if (feature == null)
                        return pairs(other, ComparisonSide.OTHER);
                    if (imported == null || !imported.isMany())
                        return other.isEmpty() ? List.of()
                            : List.of(new Pair(null, other.get(0), feature, ComparisonSide.OTHER));
                    Map<Integer, ComparisonNode> elements = new HashMap<>();
                    for (ComparisonNode child : feature.getChildren())
                        if (child instanceof CollectionElementComparisonNode element && element.getOtherPosition() != null)
                            elements.put(element.getOtherPosition(), child);
                    List<Pair> importedValues = new ArrayList<>(other.size());
                    for (int i = 0; i < other.size(); i++)
                    {
                        progress.checkCanceled();
                        ComparisonNode child = elements.get(i);
                        if (child == null || isEnabled(child))
                            importedValues.add(new Pair(null, other.get(i), child, ComparisonSide.OTHER));
                    }
                    return importedValues;
                }
                if (feature == null || !isEnabled(feature))
                    return pairs(main, ComparisonSide.MAIN);
                EStructuralFeature structural = owner.main.eClass().getEStructuralFeature(name);
                if (rule(feature) == MergeRule.CUSTOM_MERGE || rule(feature) == MergeRule.MERGE_USING_EXTERNAL_TOOL)
                    throw new IllegalStateException("Не удалось определить итоговый состав при ручном объединении");
                if (!structural.isMany())
                {
                    EObject a = main.isEmpty() ? null : main.get(0);
                    EObject b = other.isEmpty() ? null : other.get(0);
                    if (structural instanceof EReference ref && ref.isContainment())
                    {
                        if (a == null)
                            return b == null ? List.of() : List.of(new Pair(null, b, feature, ComparisonSide.OTHER));
                        if (b == null && (rule(feature) == MergeRule.GET_FROM_OTHER
                            || rule(feature) == MergeRule.MERGE_PRIORITIZING_OTHER))
                            return List.of();
                        return List.of(new Pair(a, b, feature, ComparisonSide.MAIN));
                    }
                    EObject ancestorOwner = owner.node != null ? compared(owner.node, ComparisonSide.COMMON_ANCESTOR) : null;
                    List<EObject> ancestor = values(ancestorOwner, name);
                    boolean fromOther = takeOther(feature, a, b, ancestor.isEmpty() ? null : ancestor.get(0));
                    return (fromOther ? b : a) == null ? List.of()
                        : List.of(new Pair(a, b, feature, fromOther ? ComparisonSide.OTHER : ComparisonSide.MAIN));
                }
                List<Pair> result = new ArrayList<>(main.size() + other.size());
                BitSet visited = new BitSet(main.size());
                boolean containment = structural instanceof EReference ref && ref.isContainment();
                for (ComparisonNode child : feature.getChildren())
                {
                    progress.checkCanceled();
                    if (!(child instanceof CollectionElementComparisonNode element))
                        continue;
                    Integer mainIndex = element.getMainPosition();
                    Integer otherIndex = element.getOtherPosition();
                    EObject a = at(main, mainIndex);
                    EObject b = at(other, otherIndex);
                    if (a != null)
                    {
                        visited.set(mainIndex);
                        if (b == null && isEnabled(child) && rule(child) == MergeRule.GET_FROM_OTHER)
                            continue;
                        result.add(new Pair(a, b, child, ComparisonSide.MAIN));
                    }
                    else if (b != null && isEnabled(child) && (!containment || !session.isThreeWay()
                        || !child.isAncestorObjectExists() || rule(child) == MergeRule.GET_FROM_OTHER))
                        result.add(new Pair(null, b, child, ComparisonSide.OTHER));
                }
                for (int i = 0; i < main.size(); i++)
                    if (!visited.get(i))
                        result.add(new Pair(main.get(i), null, null, ComparisonSide.MAIN));
                return result;
            }

            private boolean takeOther(ComparisonNode node, EObject main, EObject other, EObject ancestor)
            {
                return takesOtherValue(node, referenceKey(main, ComparisonSide.MAIN),
                    referenceKey(other, ComparisonSide.OTHER), referenceKey(ancestor, ComparisonSide.COMMON_ANCESTOR),
                    session.isThreeWay() && node.isAncestorObjectExists());
            }

            private String referenceKey(EObject target, ComparisonSide side)
            {
                if (target == null)
                    return null;
                URI uri = EcoreUtil.getURI(target);
                String name = fqn(uri);
                if (side == ComparisonSide.OTHER)
                    name = translate(name, otherToFinal);
                else if (side == ComparisonSide.MAIN)
                    name = translate(name, renamed);
                return name + "#" + uri.fragment();
            }

            private boolean takesOtherValue(ComparisonNode node, Object main, Object other, Object ancestor,
                boolean hasAncestor)
            {
                return switch (rule(node))
                {
                    case GET_FROM_OTHER, MERGE_PRIORITIZING_OTHER -> true;
                    case MERGE_PRIORITIZING_MAIN -> session.isThreeWay() && hasAncestor
                        && java.util.Objects.equals(main, ancestor);
                    case DO_NOT_MERGE -> false;
                    default -> throw new IllegalStateException("Не поддержано правило состава: " + rule(node));
                };
            }

            private ComparisonNode featureNode(ComparisonNode node, String name)
            {
                for (ComparisonNode child : node.getChildren())
                    if (child instanceof FeatureComparisonNode)
                    {
                        EStructuralFeature feature = session.getRelatedFeature(child);
                        if (feature != null && name.equals(feature.getName()))
                            return child;
                    }
                return null;
            }

            private static EObject at(List<EObject> values, Integer index)
            {
                return index != null && index >= 0 && index < values.size() ? values.get(index) : null;
            }

            private List<EObject> values(EObject object, String name)
            {
                if (object == null)
                    return List.of();
                EStructuralFeature feature = object.eClass().getEStructuralFeature(name);
                if (feature == null)
                    return List.of();
                Object value = object.eGet(feature, true);
                if (value instanceof EObject reference)
                    return List.of(reference);
                if (!(value instanceof List<?> list))
                    return List.of();
                List<EObject> result = new ArrayList<>(list.size());
                for (int i = 0; i < list.size(); i++)
                {
                    progress.checkCanceled();
                    Object entry = list.get(i);
                    if (entry instanceof EObject reference)
                        result.add(reference);
                }
                return result;
            }

            private static List<Pair> pairs(List<EObject> values, ComparisonSide side)
            {
                List<Pair> result = new ArrayList<>(values.size());
                for (EObject value : values)
                    result.add(new Pair(side == ComparisonSide.MAIN ? value : null,
                        side == ComparisonSide.OTHER ? value : null, null, side));
                return result;
            }

            private Resolution resolve(Reference reference, URI original, String target)
            {
                context.getDataSourceContext().getTransaction(reference.side);
                IComparisonDataSource source = session.getDataSource(reference.side);
                EObject object = source.getBmModel().getEngine().resolve(original, reference.target.eClass());
                Resolution state = stateOf(object, reference.side);
                return state != null ? state
                    : exists(original, target, reference.target.eClass());
            }

            private Resolution stateOf(EObject object, ComparisonSide side)
            {
                Map<Long, ComparisonNode> identity = side == ComparisonSide.MAIN ? mainNodes : otherNodes;
                // URI подчинённого объекта содержит путь внутри владельца. Сопоставление по BM id
                // учитывает удаление реквизита/табличной части, даже когда URI начинается с имени каталога.
                for (EObject current = object; current != null && !current.eIsProxy(); current = current.eContainer())
                    if (current instanceof IBmObject bm)
                    {
                        ComparisonNode node = identity.get(bm.bmGetId());
                        Resolution state = node != null ? targetStates.get(node.bmGetId()) : null;
                        if (state != null)
                        {
                            Delta replacement = delta.get(state.target);
                            return !state.exists && replacement != null && replacement.exists
                                ? new Resolution(true, state.target, state.navigation) : state;
                        }
                    }
                return null;
            }

            private Resolution exists(URI original, String target, org.eclipse.emf.ecore.EClass type)
            {
                Delta change = longest(target, delta);
                if (change != null && !change.exists)
                    return new Resolution(false, target, fqn(original));
                ComparisonSide side = change != null ? change.source : ComparisonSide.MAIN;
                String source = change != null ? rewriteFromDelta(target, change) : target;
                IComparisonDataSource dataSource = session.getDataSource(side);
                if (dataSource == null || dataSource.getBmModel() == null)
                    throw new IllegalStateException("Недоступна модель стороны сравнения: " + side);
                context.getDataSourceContext().getTransaction(side);
                var engine = dataSource.getBmModel().getEngine();
                // Стандартные типы и внешние ссылки разрешаются своим штатным провайдером URI.
                URI uri = original;
                if ("bm".equals(original.scheme()))
                {
                    IBmObject configuration = engine.getTopObjectByFqn("Configuration");
                    if (configuration == null)
                        throw new IllegalStateException("Не найдена конфигурация стороны сравнения: " + side);
                    uri = EcoreUtil.getURI(configuration).trimFragment().trimSegments(1)
                        .appendSegment(source).appendFragment(original.fragment());
                }
                EObject resolved = engine.resolve(uri, type);
                Resolution state = stateOf(resolved, side);
                return state != null ? state
                    : new Resolution(resolved != null && !resolved.eIsProxy(), target, fqn(original));
            }

            private String rewriteFromDelta(String target, Delta change)
            {
                for (String prefix = target; prefix != null; prefix = parentName(prefix))
                    if (delta.get(prefix) == change)
                        return change.sourceFqn + target.substring(prefix.length());
                return target;
            }

            private static <T> T longest(String name, Map<String, T> map)
            {
                for (String prefix = name; prefix != null; prefix = parentName(prefix))
                    if (map.containsKey(prefix))
                        return map.get(prefix);
                return null;
            }

            private static String parentName(String name)
            {
                int dot = name.lastIndexOf('.');
                return dot > 0 ? name.substring(0, dot) : null;
            }

            private static String translate(String name, Map<String, String> map)
            {
                if (name == null)
                    return null;
                for (String prefix = name; prefix != null; prefix = parentName(prefix))
                    if (map.containsKey(prefix))
                        return map.get(prefix) + name.substring(prefix.length());
                return name;
            }

            private static String fqn(URI uri)
            {
                return uri.lastSegment() != null ? URI.decode(uri.lastSegment()) : uri.toString();
            }

            private static String localized(String name)
            {
                String result = MdTypeMapping.bmFqnToRuFullName(name);
                return result != null ? result : name;
            }
        }
    }

    static boolean isRefreshComparison(ComparisonProcessHandle handle)
    {
        return MergeImportNotifications.isRefreshComparison(handle);
    }

    // ---- IStartup ----

    @Override
    public void earlyStartup()
    {
        LastMergeSettings.install();
        MergePreflight.install();
        MergeImportNotifications.install();
        // До UI: сравнение может стартовать раньше, чем отработает asyncExec ниже.
        BslCompareParseErrorSuppressor.ensureInstalled();
        SpreadsheetMergePlan.ensureInstalled("startup"); //$NON-NLS-1$
        Display.getDefault().asyncExec(() ->
        {
//          Activator.getDefault().getInjector().injectMembers(this); // Слишком рано?
            MdReachability.watchComparisons();
            CompareConfigSearchDialogHook.install(Display.getDefault());
            CompareConfigOpenModuleMergeHandler.install(Display.getDefault());
            RightsDialogFilterHook.install(Display.getDefault());
            TextMergeEditorHook.install(Display.getDefault());
            CompareEditorCurrentLinesHook.install();
            CompareDialogCurrentLinesHook.install(Display.getDefault());
            RefactoringPreviewHook.install(Display.getDefault());
            RefactoringWizardTitleHook.install(Display.getDefault());
            RefactoringPreparationDialogHook.install(Display.getDefault());

            IWorkbench wb = PlatformUI.getWorkbench();
            for (IWorkbenchWindow w : wb.getWorkbenchWindows())
                hookWindow(w);

            wb.addWindowListener(new IWindowListener()
            {
                @Override public void windowOpened(IWorkbenchWindow w)     { hookWindow(w); }
                @Override public void windowActivated(IWorkbenchWindow w)   {}
                @Override public void windowDeactivated(IWorkbenchWindow w) {}
                @Override public void windowClosed(IWorkbenchWindow w)      {}
            });

            ContentAssistManager mgr = ContentAssistManager.getInstance();
            if (mgr != null) mgr.start();

            DebugInspectorHook.ensureInstalled();
        });
    }

    // ---- Подключение к окну / редактору ----

    private void hookWindow(IWorkbenchWindow window)
    {
        IWorkbenchPage page = window.getActivePage();
        if (page != null)
        {
            for (IEditorReference ref : page.getEditorReferences())
            {
                IEditorPart ed = ref.getEditor(false);
                if (ed != null && isCompareEditor(ed)) hookEditor(ed);
            }
        }

        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference ref)
            {
                hookPartRef(ref);
            }
            @Override
            public void partVisible(IWorkbenchPartReference ref)
            {
                hookPartRef(ref);
            }
            @Override
            public void partActivated(IWorkbenchPartReference ref)
            {
                hookPartRef(ref);
            }
            @Override public void partBroughtToTop(IWorkbenchPartReference r) {}
            @Override public void partClosed(IWorkbenchPartReference r)       {}
            @Override public void partDeactivated(IWorkbenchPartReference r)  {}
            @Override public void partHidden(IWorkbenchPartReference r)       {}
            @Override public void partInputChanged(IWorkbenchPartReference r) {}
        });
    }

    private void hookPartRef(IWorkbenchPartReference ref)
    {
        if (ref instanceof IEditorReference)
        {
            IEditorPart ed = ((IEditorReference) ref).getEditor(false);
            if (ed != null && isCompareEditor(ed))
                hookEditor(ed);
        }
    }

    private boolean isCompareEditor(IEditorPart editor)
    {
        return COMPARE_EDITOR_ID.equals(editor.getSite().getId());
    }

    private void hookEditor(IEditorPart editor)
    {
        NavigatorCompareMergeSingleHandler.onCompareEditorOpened(editor);
        SpreadsheetMergePlan.ensureInstalled("editor"); //$NON-NLS-1$
        if (Global.getField(editor, "comparisonManager") instanceof IComparisonManager manager)
            MergeImportNotifications.install(manager);
        IContextService cs = editor.getSite().getService(IContextService.class);
        if (cs != null) cs.activateContext(CONTEXT_ID);

        addToolbarButtonWithRetry(editor);

        // ВМЕСТО УСТАНОВКИ SELECTION PROVIDER — ПРОСТО ВЕШАЕМ СЛУШАТЕЛЬ НА ДЕРЕВО
        CompareConfigSelectionListener syncListener = new CompareConfigSelectionListener(editor);
        wireTreeViewerToListener(editor, syncListener);
        SubsystemFilterFix.install(editor);
        ThreeWayOnlyPresentFiltersFix.install(editor);

        Tree tree = getCompareTree(editor);
        if (tree == null)
        {
            ComparisonRefresh.installWhenReady(editor);
            Display.getDefault().asyncExec(() ->
            {
                Tree t = getCompareTree(editor);
                if (t != null) attachTreeListeners(editor, t);
            });
            return;
        }
        attachTreeListeners(editor, tree);
    }

    private void attachTreeListeners(IEditorPart editor, Tree tree)
    {
        // Запись в реестре Xtext могла быть перезаписана поздней регистрацией языка BSL.
        BslCompareParseErrorSuppressor.ensureInstalled();
        attachMenuListener(editor, tree);
        CompareConfigOpenModuleMergeHandler.attachDoubleClickListener(editor, tree);
        CompareModuleStructureColumnHook.install(tree);
        CompareConfigMethodColors.install(tree);
        CompareConfigMultiMarkSupport.install(editor, tree);
        CompareConfigUndoSupport.install(editor, tree);
        ComparisonRefresh.install(editor, tree);
        TreeExpander.bindCompareConfigTree(tree, editor);
        NavigatorDropSupport.install(editor, tree);
    }

    private void wireTreeViewerToListener(IEditorPart editor, CompareConfigSelectionListener listener)
    {
        Display.getDefault().asyncExec(() ->
        {
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            if (viewer == null)
            {
                Display.getDefault().asyncExec(() ->
                {
                    AbstractTreeViewer v = getTreeViewerFromEditor(editor);
                    if (v != null)
                    {
                        onCompareTreeViewerReady(editor, listener, v);
                        ThreeWayOnlyPresentFiltersFix.install(editor);
                    }
                });
                return;
            }
            onCompareTreeViewerReady(editor, listener, viewer);
            ThreeWayOnlyPresentFiltersFix.install(editor);
        });
    }

    private static void onCompareTreeViewerReady(
            IEditorPart editor, CompareConfigSelectionListener listener, AbstractTreeViewer viewer)
    {
        listener.setTreeViewer(viewer);
        CommonNodeAlphabeticSorter.installOn(viewer);
        // Разворот единственного корня и цепочек единственных потомков — общий механизм,
        // см. TreeExpander.installLoadAutoExpand (раньше был свой tryExpandCompareRoot/
        // scheduleExpandCompareRoot, теперь вынесено и обобщено на все деревья из белого списка).
        TreeExpander.installWhitelisted(
                TreeExpander.Target.COMPARE_CONFIG, viewer);
        installCollapseExpandHandlers(editor, viewer);
        Object widget = Global.call(viewer, "getTree"); //$NON-NLS-1$
        if (widget instanceof Tree tree)
            TreeExpander.bindCompareConfigTree(tree, editor);
    }

    /**
     * Штатные {@code org.eclipse.ui.navigate.collapseAll}/{@code expandAll} не имеют
     * defaultHandler — их вешают view/editor через {@link IHandlerService}. EDT-редактор
     * сравнения этого не делает, поэтому Ctrl+Shift+/ (numpad) только вызывал команду
     * (тост), но дерево не трогал. Активируем на site редактора, пока он в фокусе.
     */
    private static void installCollapseExpandHandlers(IEditorPart editor, AbstractTreeViewer viewer)
    {
        if (editor == null || viewer == null)
            return;
        Control control = viewer.getControl();
        if (!(control instanceof Tree tree) || tree.isDisposed())
            return;
        if (Boolean.TRUE.equals(tree.getData(COLLAPSE_EXPAND_HANDLERS_KEY)))
            return;
        IHandlerService handlerService = editor.getSite().getService(IHandlerService.class);
        if (handlerService == null)
            return;

        // Свернуть всё, затем снова применить правила авторазворота (единственный корень /
        // цепочки sole-child) — как resetExpansionAfterReveal в результатах поиска.
        handlerService.activateHandler(CollapseAllHandler.COMMAND_ID, new AbstractHandler()
        {
            @Override
            public Object execute(ExecutionEvent event)
            {
                collapseCompareTree(editor);
                return null;
            }
        });
        handlerService.activateHandler(ExpandAllHandler.COMMAND_ID, new ExpandAllHandler(viewer));
        tree.setData(COLLAPSE_EXPAND_HANDLERS_KEY, Boolean.TRUE);
    }

    /**
     * Свернуть дерево сравнения и заново применить {@link TreeExpander}
     * (единственный корень / sole-child). Общее действие для команды Collapse All и кнопки тулбара.
     */
    private static void collapseCompareTree(IEditorPart editor)
    {
        AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
        if (viewer == null)
            return;
        TreeExpander.resetExpansionAfterReveal(viewer, true);
    }

    /**
     * Активирует в дереве сравнения строку объекта метаданных по его BM-fqn
     * (например {@code Catalog.Товары}) — тем же способом, что и перетаскивание объекта
     * из Навигатора в дерево сравнения.
     *
     * @param activateAndFocus активировать редактор сравнения и передать фокус дереву
     * @return {@code true}, если строка найдена и выделена
     */
    public static boolean revealObjectInTree(IEditorPart editor, String fqn, boolean activateAndFocus)
    {
        if (editor == null || fqn == null || fqn.isBlank())
            return false;
        return NavigatorDropSupport.revealFqn(editor, fqn, activateAndFocus)
            == NavigatorDropSupport.RevealResult.OK;
    }

    /**
     * Выделяет в дереве сравнения метод модуля объекта.
     *
     * @return {@code 1} метод выделен, {@code 0} дерево ещё не готово, {@code -1} метода не будет
     */
    static int revealModuleMethod(IEditorPart editor, String fqn, String moduleStem, String methodName,
        boolean activateAndFocus)
    {
        if (editor == null || fqn == null || fqn.isBlank() || moduleStem == null || methodName == null)
            return -1;
        return NavigatorDropSupport.revealModuleMethod(editor, fqn, moduleStem, methodName, activateAndFocus);
    }

    static boolean revealObjectFeatureInTree(IEditorPart editor, String fqn, String feature, boolean activateAndFocus)
    {
        if (editor == null || fqn == null || fqn.isBlank())
            return false;
        return NavigatorDropSupport.revealFqn(editor, fqn, feature, activateAndFocus)
            == NavigatorDropSupport.RevealResult.OK;
    }

    static boolean revealComparisonNode(IEditorPart editor, IPartialModelNode node)
    {
        if (editor == null || node == null)
            return false;
        AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
        return viewer != null && NavigatorDropSupport.revealNode(editor, viewer, node, true)
            == NavigatorDropSupport.RevealResult.OK;
    }

    static AbstractTreeViewer getTreeViewerFromEditor(IEditorPart editor)
    {
        Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
        if (!(view instanceof DtComparisonView)) return null;
        Object treeControl = ((DtComparisonView) view).getTreeControl();
        if (treeControl == null) return null;
        Object viewer = Global.call(treeControl, "getTreeViewer"); //$NON-NLS-1$
        return (viewer instanceof AbstractTreeViewer) ? (AbstractTreeViewer) viewer : null;
    }

    private void addToolbarButtonWithRetry(IEditorPart editor)
    {
        Display.getDefault().asyncExec(() ->
        {
            Object tbm = Global.getField(editor, "toolBarManager"); //$NON-NLS-1$
            if (tbm instanceof IToolBarManager)
                fillToolbar((IToolBarManager) tbm, editor);
        });
    }

    // ---- Тулбар: чистое подменю «Развернуть» ----

    /**
     * Добавляет в тулбар кнопку «Развернуть» с типом {@code SWT.DROP_DOWN}.
     *
     * <p>В отличие от {@code Action + IMenuCreator}, здесь используется
     * {@link ContributionItem}, перекрывающий {@link ContributionItem#fill(ToolBar, int)}.
     * Слушатель {@code widgetSelected} вызывается при нажатии на <b>любую</b>
     * часть кнопки — и на текст, и на стрелку — и всегда открывает подменю под кнопкой.
     */
    private void fillToolbar(IToolBarManager toolbar, IEditorPart editor)
    {
        if (toolbar.find(TOOLBAR_COLLAPSE_ID) == null)
        {
            ImageDescriptor collapseIcon = AbstractUIPlugin.imageDescriptorFromPlugin(
                    NAVIGATOR_BUNDLE_ID, COLLAPSE_ALL_ICON_PATH);
            Action collapseAction = new Action(null, collapseIcon)
            {
                @Override
                public void run()
                {
                    collapseCompareTree(editor);
                }
            };
            collapseAction.setId(TOOLBAR_COLLAPSE_ID);
            collapseAction.setToolTipText(
                    "Свернуть всё" + Global.pluginSignForTooltip()); //$NON-NLS-1$
            collapseAction.setActionDefinitionId(CollapseAllHandler.COMMAND_ID);
            toolbar.add(new Separator());
            toolbar.add(collapseAction);
        }
        if (toolbar.find(TOOLBAR_EXPAND_ID) == null)
        {
            toolbar.add(new ContributionItem(TOOLBAR_EXPAND_ID)
            {
                private ToolItem item;

                @Override
                public void fill(ToolBar bar, int index)
                {
                    if (item != null && !item.isDisposed())
                    {
                        if (item.getParent() == bar)
                            return;
                        item = null;
                    }
                    item = index >= 0
                        ? new ToolItem(bar, SWT.DROP_DOWN, index)
                        : new ToolItem(bar, SWT.DROP_DOWN);
                    item.setText("Развернуть");
                    item.setToolTipText("Развернуть дерево сравнения до нужного уровня" + Global.pluginSignForTooltip());
                    item.addDisposeListener(e -> item = null);

                    item.addSelectionListener(new SelectionAdapter()
                    {
                        @Override
                        public void widgetSelected(SelectionEvent e)
                        {
                            // Открываем меню при ЛЮБОМ клике — и по тексту (e.detail == 0),
                            // и по стрелке (e.detail == SWT.ARROW)
                            showExpandMenu(item, bar, editor);
                        }
                    });
                }
            });
        }
        toolbar.update(true);
    }

    /**
     * Создаёт временное SWT pop-up меню и отображает его прямо под кнопкой.
     * Меню уничтожается автоматически после закрытия.
     */
    private static void showExpandMenu(ToolItem item, ToolBar bar, IEditorPart editor)
    {
        Menu menu = new Menu(bar.getShell(), SWT.POP_UP);

        addExpandMenuItem(menu, "До измененных",
            "Развернуть ветки до узлов фильтра «Показывать измененные»",
            editor, CompareConfigExpandMode.toBothElement);

        addExpandMenuItem(menu, "До объектов",
            "Развернуть до верхних объектов конфигурации",
            editor, CompareConfigExpandMode.toObject);

        addExpandMenuItem(menu, "До помеченных",
            "Развернуть ветки до помеченных листьев",
            editor, CompareConfigExpandMode.toMarked);

        // Позиционируем меню под кнопкой тулбара
        Rectangle bounds = item.getBounds();
        Point loc = bar.toDisplay(bounds.x, bounds.y + bounds.height);
        menu.setLocation(loc);
        menu.setVisible(true);

        // Удаляем временное меню сразу после закрытия
        menu.addMenuListener(new MenuAdapter()
        {
            @Override
            public void menuHidden(MenuEvent e)
            {
                bar.getDisplay().asyncExec(menu::dispose);
            }
        });
    }

    private static void addExpandMenuItem(Menu menu, String text, String tooltip,
                                          IEditorPart editor, CompareConfigExpandMode mode)
    {
        MenuItem item = new MenuItem(menu, SWT.PUSH);
        item.setText(text);
        item.setToolTipText(tooltip);
        item.addSelectionListener(new SelectionAdapter()
        {
            @Override
            public void widgetSelected(SelectionEvent e)
            {
                CompareConfigExpandHandler.expand(editor, mode);
            }
        });
    }

    // ---- SWT MenuListener (контекстное меню дерева) ----

    private void attachMenuListener(IEditorPart editor, Tree tree)
    {
        if (Boolean.TRUE.equals(tree.getData(MENU_LISTENER_KEY)))
            return;
        Menu menu = tree.getMenu();
        if (menu == null || menu.isDisposed()) return;

        MenuAdapter listener = new MenuAdapter()
        {
            private final List<MenuItem> addedItems = new ArrayList<>(8);

            @Override
            public void menuShown(MenuEvent e)
            {
                CompareConfigMultiMarkSupport multiMark = CompareConfigMultiMarkSupport.get(tree);
                boolean hasMultiMark = multiMark != null && !multiMark.getSelected().isEmpty();
                boolean hasNative = getSelectedMatchedNode(editor) != null;
                Object nativeElement = getSelectedTreeElement(editor);
                boolean collapseOthers = TreeCollapseOthers.isApplicable(tree);
                boolean findLowest = hasMultiMark || hasNative;
                boolean marks = multiMark != null && multiMark.getSelected().size() > 1;

                // Один разделитель перед блоком команд Комфорт (свёртка / поиск / открытие).
                if (collapseOthers || findLowest || hasNative)
                    addedItems.add(new MenuItem(menu, SWT.SEPARATOR));

                if (collapseOthers)
                {
                    MenuItem collapseItem = new MenuItem(menu, SWT.PUSH);
                    TreeCollapseOthers.decorateMenuItem(collapseItem);
                    collapseItem.addSelectionListener(new SelectionAdapter()
                    {
                        @Override
                        public void widgetSelected(SelectionEvent ev)
                        {
                            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
                            if (viewer != null)
                                TreeCollapseOthers.collapseOthers(viewer);
                            else
                                TreeCollapseOthers.collapseOthers(tree);
                        }
                    });
                    addedItems.add(collapseItem);
                }

                if (findLowest)
                {
                    MenuItem findLowestItem = new MenuItem(menu, SWT.PUSH);
                    findLowestItem.setText(ITEM_TEXT_findLowestCheckable);
                    findLowestItem.addSelectionListener(new SelectionAdapter()
                    {
                        @Override
                        public void widgetSelected(SelectionEvent ev)
                        {
                            CompareConfigLowestCheckableFinder.run(editor, tree.getShell(),
                                CompareConfigLowestCheckableFinder.resolveRoots(
                                    hasMultiMark ? multiMark.getSelected() : null, nativeElement));
                        }
                    });
                    addedItems.add(findLowestItem);
                }

                if (hasNative)
                {
                    MenuItem item1 = new MenuItem(menu, SWT.PUSH);
                    item1.setText(ITEM_TEXT_OpenObject);
                    item1.addSelectionListener(new SelectionAdapter()
                    {
                        @Override
                        public void widgetSelected(SelectionEvent ev)
                        {
                            CompareConfigOpenObjectHandler.openObject(editor, tree.getShell());
                        }
                    });
                    addedItems.add(item1);

                    MenuItem item2 = new MenuItem(menu, SWT.PUSH);
                    item2.setText(ITEM_TEXT_showInNavigator);
                    item2.addSelectionListener(new SelectionAdapter()
                    {
                        @Override
                        public void widgetSelected(SelectionEvent ev)
                        {
                            CompareConfigOpenObjectHandler.showInNavigator(editor, tree.getShell());
                        }
                    });
                    addedItems.add(item2);

                    ISelection selection = CompareConfigCompareInIRHandler.getSelection(editor);
                    Object selectedElement = selection instanceof IStructuredSelection
                        ? ((IStructuredSelection) selection).getFirstElement() : null;
                    if (CompareConfigCompareInIRHandler.isMxlxNode(editor, selectedElement))
                    {
                        if (selectedElement instanceof ExternalPropertyPartialModelNode node)
                        {
                            MenuItem spreadsheetItem = new MenuItem(menu, SWT.PUSH);
                            spreadsheetItem.setText(SpreadsheetMergeWindow.MENU_LABEL);
                            ComfortSubmenuHelper.setMenuItemTooltip(spreadsheetItem, SpreadsheetMergeWindow.TOOLTIP);
                            spreadsheetItem.addListener(SWT.Selection, event ->
                                openSpreadsheetComparison(editor, tree.getShell(), node));
                            addedItems.add(spreadsheetItem);
                        }

                        MenuItem item3 = new MenuItem(menu, SWT.PUSH);
                        item3.setText(ITEM_TEXT_compareInIR);
                        item3.addSelectionListener(new SelectionAdapter()
                        {
                            @Override
                            public void widgetSelected(SelectionEvent ev)
                            {
                                CompareConfigCompareInIRHandler.runCompare(editor, tree.getShell());
                            }
                        });
                        addedItems.add(item3);
                    }

                    if (BslModuleTextCompareHandler.isApplicable(nativeElement))
                    {
                        MenuItem itemModuleText = new MenuItem(menu, SWT.PUSH);
                        itemModuleText.setText(BslModuleTextCompareHandler.ITEM_TEXT);
                        itemModuleText.addSelectionListener(new SelectionAdapter()
                        {
                            @Override
                            public void widgetSelected(SelectionEvent ev)
                            {
                                BslModuleTextCompareHandler.open(editor, nativeElement);
                            }
                        });
                        addedItems.add(itemModuleText);
                    }
                }

                // Пометки — отдельная группа (в т.ч. для папок разделов без MatchedObjectsComparisonNode).
                if (marks)
                {
                    addedItems.add(new MenuItem(menu, SWT.SEPARATOR));

                    addedItems.add(MarkSelectionCommands.addSetItem(menu, ITEM_TEXT_setMarks,
                        () -> applyMarkFromMenu(editor, multiMark, true)));
                    addedItems.add(MarkSelectionCommands.addClearItem(menu, ITEM_TEXT_clearMarks,
                        () -> applyMarkFromMenu(editor, multiMark, false)));
                }
            }

            @Override
            public void menuHidden(MenuEvent e)
            {
                Display display = ((Menu) e.widget).getDisplay();
                List<MenuItem> toDispose = new ArrayList<>(addedItems);
                addedItems.clear();
                display.asyncExec(() ->
                {
                    for (MenuItem mi : toDispose)
                        if (!mi.isDisposed()) mi.dispose();
                });
            }
        };

        menu.addMenuListener(listener);
        tree.setData(MENU_LISTENER_KEY, Boolean.TRUE);
        tree.addDisposeListener(e ->
        {
            if (!menu.isDisposed()) menu.removeMenuListener(listener);
        });
    }

    /** Действие пунктов «Установить/Снять пометки» контекстного меню дерева сравнения. */
    private static void applyMarkFromMenu(IEditorPart editor, CompareConfigMultiMarkSupport multiMark,
        boolean mark)
    {
        AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
        if (viewer instanceof CheckboxTreeViewer ctv)
            multiMark.applyMark(ctv, mark);
    }

    /** Уведомляет о неполной привязке при любом импорте пометок в процесс сравнения EDT. */
    private static final class MergeImportNotifications implements IComparisonManager.ICompareMergeStatusListener
    {
        private static final int MAX_REPORTED_OBJECTS = 10;
        private static MergeImportNotifications installed;
        private final IComparisonManager manager;
        private final Map<CompareMergeProcessBatch, Map<ComparisonProcessHandle, IMergeSettingsModel>> imports =
            Collections.synchronizedMap(new IdentityHashMap<>());
        private final Map<CompareMergeProcessBatch, Runnable> beforeTreeReconnect =
            Collections.synchronizedMap(new IdentityHashMap<>());
        private final Map<CompareMergeProcessBatch, Set<IProject>> merging = new IdentityHashMap<>();
        private final Map<IProject, List<Runnable>> afterMerge = new LinkedHashMap<>();

        private MergeImportNotifications(IComparisonManager manager)
        {
            this.manager = manager;
        }

        static void install()
        {
            IComparisonManager manager = Global.getOsgiService(IComparisonManager.class);
            if (manager != null)
            {
                install(manager);
                return;
            }
            BundleContext context = Global.ourContext();
            if (context == null)
                return;
            try
            {
                context.addServiceListener(event ->
                {
                    if (event.getType() == ServiceEvent.REGISTERED
                        && context.getService(event.getServiceReference()) instanceof IComparisonManager registered)
                        install(registered);
                }, "(objectClass=" + IComparisonManager.class.getName() + ")"); //$NON-NLS-1$ //$NON-NLS-2$
                // Служба могла зарегистрироваться до установки слушателя.
                manager = Global.getOsgiService(IComparisonManager.class);
                if (manager != null)
                    install(manager);
            }
            catch (Exception e)
            {
            }
        }

        static synchronized void install(IComparisonManager manager)
        {
            IComparisonManager service = (IComparisonManager) Global.unwrapServiceProxy(manager);
            if (installed != null && installed.manager == service)
                return;
            try
            {
                MergeImportNotifications listener = new MergeImportNotifications(service);
                service.addStatusListener(listener);
                if (installed != null)
                    installed.manager.removeStatusListener(installed);
                installed = listener;
            }
            catch (RuntimeException e)
            {
            }
        }

        @Override
        public void statusChanged(ComparisonProcessHandle handle, ComparisonProcessStatus status) {}

        static synchronized void finishImportBeforeReconnect(CompareMergeProcessBatch batch, Runnable reconnect)
        {
            if (installed == null)
                throw new IllegalStateException("The comparison import listener is not installed");
            installed.beforeTreeReconnect.put(batch, reconnect);
        }

        static synchronized void cancelReconnect(CompareMergeProcessBatch batch)
        {
            if (installed != null)
                installed.beforeTreeReconnect.remove(batch);
        }

        static synchronized boolean isRefreshComparison(ComparisonProcessHandle handle)
        {
            if (installed == null)
                return false;
            var pending = installed.beforeTreeReconnect;
            synchronized (pending)
            {
                return pending.keySet().stream().flatMap(batch -> batch.getDescriptors().stream())
                    .anyMatch(descriptor -> descriptor.getHandle().equals(handle));
            }
        }

        @Override
        public void statusChanged(CompareMergeProcessBatch batch, CompareMergeProcessBatchStatus status)
        {
            if (status == CompareMergeProcessBatchStatus.MERGE_MAIN_PHASE_STARTED)
                mergeStarted(batch);
            else if (status == CompareMergeProcessBatchStatus.MERGE_FINISHED)
                mergeFinished(batch);
            else if (status == CompareMergeProcessBatchStatus.COMPARISON_STARTED)
            {
                Map<ComparisonProcessHandle, IMergeSettingsModel> models = new LinkedHashMap<>();
                for (CompareMergeProcessDescriptor descriptor : batch.getDescriptors())
                {
                    IMergeSettingsModel model = descriptor.getSettings().getMergeSettingsModel();
                    if (model != null && !model.isEmpty())
                        models.put(descriptor.getHandle(), model);
                }
                if (!models.isEmpty())
                {
                    imports.put(batch, models);
                }
            }
            else if (status == CompareMergeProcessBatchStatus.COMPARISON_FINISHED)
            {
                Map<ComparisonProcessHandle, IMergeSettingsModel> models = imports.remove(batch);
                Runnable reconnect = beforeTreeReconnect.remove(batch);
                if (models != null || reconnect != null)
                    Job.create("Проверка загруженных настроек объединения",
                        (org.eclipse.core.runtime.ICoreRunnable) monitor -> verifyImport(models != null ? models : Map.of(), reconnect)).schedule();
            }
        }

        private static synchronized boolean deferDuringMerge(IProject project, Runnable resume)
        {
            return installed != null && installed.defer(project, resume);
        }

        private synchronized boolean defer(IProject project, Runnable resume)
        {
            if (!isMerging(project))
                return false;
            afterMerge.computeIfAbsent(project, key -> new ArrayList<>()).add(resume);
            return true;
        }

        private boolean isMerging(IProject project)
        {
            return merging.values().stream().anyMatch(projects -> projects.contains(project));
        }

        private void mergeStarted(CompareMergeProcessBatch batch)
        {
            Set<IProject> projects = new LinkedHashSet<>();
            for (CompareMergeProcessDescriptor descriptor : batch.getDescriptors())
            {
                IComparisonSession session = manager.getComparisonSession(descriptor.getHandle());
                IComparisonDataSource source = session == null ? null : session.getDataSource(ComparisonSide.MAIN);
                IDtProject target = source == null ? null : source.getDtProject();
                IProject project = target == null ? null : target.getWorkspaceProject();
                if (project != null)
                    projects.add(project);
            }
            synchronized (this)
            {
                merging.put(batch, projects);
            }
            Global.tempLog("common-module-context-rebuild", "merge started targets=" + projects); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private void mergeFinished(CompareMergeProcessBatch batch)
        {
            Set<IProject> projects;
            List<Runnable> ready = new ArrayList<>();
            synchronized (this)
            {
                projects = merging.remove(batch);
                if (projects != null)
                    for (IProject project : projects)
                        if (!isMerging(project))
                        {
                            List<Runnable> pending = afterMerge.remove(project);
                            if (pending != null)
                                ready.addAll(pending);
                        }
            }
            Global.tempLog("common-module-context-rebuild", "merge finished targets=" + projects //$NON-NLS-1$ //$NON-NLS-2$
                + " resumed=" + ready.size()); //$NON-NLS-1$
            ready.forEach(Runnable::run);
        }

        private void verifyImport(Map<ComparisonProcessHandle, IMergeSettingsModel> models, Runnable reconnect)
        {
            int count = 0;
            Set<String> objects = new LinkedHashSet<>();
            for (var entry : models.entrySet())
            {
                try
                {
                    IComparisonSession session = manager.getComparisonSession(entry.getKey());
                    Global.tempLog(ComparisonRefresh.LOG, "verify import handle=" + entry.getKey().hashCode()
                        + " status=" + (session == null ? null : session.getStatus()) + " refresh=" + (reconnect != null));
                    if (session == null || session.getStatus() != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                        continue;
                    IMergeSettingsModel model = entry.getValue();
                    ImportResult result = inspectImport(session, model);
                    if (reconnect != null && !result.unapplied().isEmpty())
                    {
                        // При обновлении новые идентификаторы готовы только после пересчёта.
                        // Передаём их штатному восстановителю, пока дерево отвязано от модели.
                        try
                        {
                            boolean invoked = Global.invokeVoid(session, "applyRestoredMergeSettings", result.unapplied(), model);
                            Global.tempLog(ComparisonRefresh.LOG, "retry import session=" + session.getId()
                                + " nodes=" + result.unapplied() + " invoked=" + invoked);
                        }
                        catch (RuntimeException e)
                        {
                            Global.tempLogException(ComparisonRefresh.LOG, "retry import session=" + session.getId(), e);
                        }
                        result = inspectImport(session, model);
                    }
                    if (reconnect != null && !result.uncheckedLeaves().isEmpty())
                    {
                        // Штатный импорт пересчитывает пометку только при смене правила.
                        // Устанавливаем её штатной командой EDT на конкретных узлах без потомков.
                        for (long nodeId : result.uncheckedLeaves())
                        {
                            try
                            {
                                session.setMustBeMerged(nodeId, true, false);
                                Global.tempLog(ComparisonRefresh.LOG, "retry mark session=" + session.getId() + " node=" + nodeId);
                            }
                            catch (RuntimeException e)
                            {
                                Global.tempLogException(ComparisonRefresh.LOG, "retry mark session=" + session.getId()
                                    + " node=" + nodeId, e);
                            }
                        }
                        result = inspectImport(session, model);
                    }
                    count += result.unmatched() + result.unapplied().size();
                    objects.addAll(result.objects());
                }
                catch (RuntimeException e)
                {
                    Global.tempLogException(ComparisonRefresh.LOG, "verify import handle=" + entry.getKey().hashCode(), e);
                }
            }
            if (count > 0 || reconnect != null)
            {
                String message = count == 0 ? null : importReport(count, objects);
                Display display = Display.getDefault();
                if (!display.isDisposed())
                    display.asyncExec(() ->
                    {
                        if (reconnect != null)
                            reconnect.run();
                        if (message != null)
                            ToastNotification.showFullMessage("Загрузка настроек объединения", message);
                    });
            }
        }

        private static String importReport(int count, Set<String> objects)
        {
            String summary = "Не удалось восстановить пометки (" + count + ")";
            if (objects.isEmpty())
                return summary + ".";
            String names = String.join(", ", objects.stream().limit(MAX_REPORTED_OBJECTS).toList());
            return summary + " в объектах: " + names
                + (objects.size() > MAX_REPORTED_OBJECTS ? ", …" : ".");
        }

        private record ImportResult(int unmatched, List<Long> unapplied, List<Long> uncheckedLeaves, Set<String> objects) {}

        private record ArchivedRule(String path, String owner) {}

        private static ImportResult inspectImport(IComparisonSession session, IMergeSettingsModel model)
        {
            Map<SerializableMergeSettings, ArchivedRule> pending = new LinkedHashMap<>();
            collectImportedRules(Global.getField(model, "root"), pending, "", "", null);
            int total = pending.size();
            List<Long> unapplied = new ArrayList<>();
            List<Long> uncheckedLeaves = new ArrayList<>();
            List<String> details = new ArrayList<>();
            Set<String> objects = new LinkedHashSet<>();
            Boolean compared = session.runComparisonTreeReadonlyTask(new AbstractBmTask<Boolean>("Проверка пометок объединения")
            {
                @Override
                public Boolean execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    if (!pending.isEmpty())
                        inspectRules(session.getRootNode(), session, model, pending, unapplied, uncheckedLeaves,
                            objects, details, null);
                    return Boolean.TRUE;
                }
            });
            if (!Boolean.TRUE.equals(compared))
                throw new IllegalStateException("Unable to read comparison tree for import notification");
            pending.forEach((settings, rule) ->
            {
                if (rule.owner() != null)
                    objects.add(rule.owner());
                details.add("unmatched path=" + rule.path() + " expected=" + settings.getMergeRule());
            });
            Global.tempLog(ComparisonRefresh.LOG, "import result session=" + session.getId() + " total=" + total
                + " unmatched=" + pending.size() + " unapplied=" + unapplied.size() + " details=" + details);
            return new ImportResult(pending.size(), unapplied, uncheckedLeaves, objects);
        }

        private static void collectImportedRules(Object archiveNode, Map<SerializableMergeSettings, ArchivedRule> pending,
            String archiveKey, String archivePath, String objectName)
        {
            if (archiveNode == null || !(Global.invoke(archiveNode, "getChildren") instanceof Set<?> children))
                throw new IllegalStateException("EDT merge settings tree is unavailable");
            if (Global.invoke(archiveNode, "getMergeSettingsContainer") instanceof SerializableMergeSettings settings
                && settings.hasMergeRule())
                pending.put(settings, new ArchivedRule(archivePath, objectName));
            for (Object child : children)
                if (child instanceof Map.Entry<?, ?> entry && entry.getKey() instanceof String key)
                    collectImportedRules(entry.getValue(), pending, key, archivePath + '/' + key,
                        archivedObjectName(archiveKey, key, objectName));
        }

        private static String archivedObjectName(String parentKey, String key, String owner)
        {
            // TopNodePathGenerator пишет имена трёх сторон через двоеточие. Тип объекта — в ключе коллекции.
            String[] sides = key.split(":", -1); //$NON-NLS-1$
            if (sides.length != 3 || parentKey.isEmpty())
                return owner;
            String kind = MdTypeMapping.anyToRu(Character.toUpperCase(parentKey.charAt(0)) + parentKey.substring(1));
            if (kind == null)
                return owner;
            for (String name : sides)
                if (!name.isEmpty() && !"NONE".equals(name)) //$NON-NLS-1$
                {
                    String qualified = kind + '.' + name;
                    return owner == null ? qualified : owner + '.' + qualified;
                }
            return owner;
        }

        private static void inspectRules(ComparisonNode node, IComparisonSession session, IMergeSettingsModel model,
            Map<SerializableMergeSettings, ArchivedRule> pending, List<Long> unapplied, List<Long> uncheckedLeaves,
            Set<String> objects, List<String> details, String owner)
        {
            if (node == null || pending.isEmpty() || !model.hasSettingsUnderTree(node, session))
                return;
            if (node instanceof TopComparisonNode top)
            {
                EClass type = session.getMatchedObjectsEClass(top);
                if (type != null && MdClassPackage.Literals.MD_OBJECT.isSuperTypeOf(type))
                {
                    for (ComparisonSide side : ComparisonSide.values())
                    {
                        String fqn = top.getSymlink(side);
                        if (fqn == null)
                            continue;
                        String displayName = MdTypeMapping.bmFqnToRuFullName(fqn);
                        owner = displayName == null ? MdTypeMapping.ru(fqn) : displayName;
                        break;
                    }
                }
            }
            SerializableMergeSettings saved = model.getMergeSettingContainer(node, session);
            ArchivedRule archived = pending.remove(saved);
            if (archived != null)
            {
                MergeSettings actual = node.getMergeSettings();
                MergeRule expected = saved.getMergeRule();
                if (actual == null || actual.getMergeRule() != expected
                    || (expected != MergeRule.DO_NOT_MERGE && !actual.isMustBeMerged()))
                {
                    unapplied.add(node.bmGetId());
                    boolean leaf = !node.hasChildren() && node.getChildren().isEmpty();
                    boolean canBeMerged = actual != null && actual.isCanBeMerged();
                    if (leaf && canBeMerged && actual.getMergeRule() == expected && expected != MergeRule.DO_NOT_MERGE)
                        uncheckedLeaves.add(node.bmGetId());
                    details.add("unapplied path=" + archived.path() + " node=" + node.bmGetId()
                        + " expected=" + expected + " actual=" + (actual == null ? null : actual.getMergeRule())
                        + " marked=" + (actual != null && actual.isMustBeMerged()) + " leaf=" + leaf
                        + " canBeMerged=" + canBeMerged);
                    String name = owner != null ? owner : archived.owner();
                    if (name != null)
                        objects.add(name);
                }
            }
            for (ComparisonNode child : node.getChildren())
                inspectRules(child, session, model, pending, unapplied, uncheckedLeaves, objects, details, owner);
        }
    }

    /** Пересчёт в той же вкладке. Старая модель остаётся живой до готовности новой. */
    private static final class ComparisonRefresh implements IResourceChangeListener,
        IComparisonManager.ICompareMergeStatusListener
    {
        private static final String KEY = "tormozit.compare.refresh"; //$NON-NLS-1$
        private static final String WAIT_KEY = KEY + ".wait"; //$NON-NLS-1$
        private static final String LOG = "compare-config-987"; //$NON-NLS-1$
        private static final String TITLE = "Обновление сравнения конфигураций";
        private final IEditorPart editor;
        private final CheckboxTreeViewer viewer;
        private final Tree tree;
        private final Display display;
        private final DtComparisonView view;
        private final ToolBarManager toolbar;
        private final IComparisonManager manager;
        private final Action refresh;
        private final ActionContributionItem refreshContribution;
        private boolean subsystemFilterOpen;
        private Runnable publishAfterSubsystemFilter;
        private final Map<ChangedFile, Long> changes = new LinkedHashMap<>();
        private long revision;
        private boolean updating;
        private OverlayTreeState suspendedTree;
        private boolean addedRightStyle;
        private volatile boolean stale;
        private volatile boolean disposed;
        private long lastOpenNoticeAt;
        private Button blockedMergeButton;
        private MergeBlockTooltip mergeBlockTooltip;
        private boolean previousMergeEnabled;
        private String previousMergeTooltip;

        private ComparisonRefresh(IEditorPart editor, CheckboxTreeViewer viewer, DtComparisonView view,
            ToolBarManager toolbar, IComparisonManager manager)
        {
            this.editor = editor;
            this.viewer = viewer;
            this.view = view;
            this.toolbar = toolbar;
            this.manager = manager;
            tree = viewer.getTree();
            display = tree.getDisplay();
            refresh = new Action("Обновить", PlatformUI.getWorkbench().getSharedImages()
                .getImageDescriptor(org.eclipse.ui.ISharedImages.IMG_ELCL_SYNCED))
            {
                @Override public void run() { start(); }
            };
            refresh.setId(KEY);
            refreshContribution = new ActionContributionItem(refresh);
            refreshContribution.setMode(ActionContributionItem.MODE_FORCE_TEXT);
        }

        static void install(IEditorPart editor, Tree tree)
        {
            if (tree.getData(KEY) != null)
                return;
            if (!(getTreeViewerFromEditor(editor) instanceof CheckboxTreeViewer viewer)
                || !(Global.getField(editor, "comparisonView") instanceof DtComparisonView view)
                || !(Global.getField(editor, "toolBarManager") instanceof ToolBarManager toolbar)
                || !(Global.getField(editor, "comparisonManager") instanceof IComparisonManager manager)
                || !(Global.getField(view, "context") instanceof DtComparisonViewContext context))
            {
                return;
            }
            ComparisonRefresh support = new ComparisonRefresh(editor, viewer, view, toolbar, manager);
            IDtComparisonViewListener original = context.getListener();
            IDtComparisonViewListener guarded = (IDtComparisonViewListener) Proxy.newProxyInstance(
                IDtComparisonViewListener.class.getClassLoader(), new Class<?>[] { IDtComparisonViewListener.class },
                (proxy, method, arguments) ->
                {
                    String name = method.getName();
                    switch (name)
                    {
                        case "nodeCheckStateChanged":
                            if (blocksMark(tree, arguments[0]))
                            {
                                support.repaintMark(arguments[0]);
                                return List.of();
                            }
                            break;
                        case "mergeRuleChanged", "mergeRuleToSubtreeChanged", "orderSideToSubtreeChanged",
                            "mergeUsingExternalToolCommandCalled":
                            if (support.blocked(arguments[0]))
                            {
                                viewer.update(arguments[0], null);
                                return null;
                            }
                            break;
                        case "mergeSettingsClicked":
                            if (support.blocked(arguments[1]))
                            {
                                support.notifyOpenBlocked();
                                return null;
                            }
                            break;
                        default:
                            break;
                    }
                    try
                    {
                        return method.invoke(original, arguments);
                    }
                    catch (InvocationTargetException e)
                    {
                        throw e.getCause();
                    }
                });
            if (!Global.setFieldForce(context, "listener", guarded))
            {
                return;
            }
            tree.setData(KEY, support);
            Listener mergeGuard = event ->
            {
                if (support.stale && event.widget == support.blockedMergeButton)
                    event.type = SWT.None;
            };
            support.display.addFilter(SWT.Selection, mergeGuard);
            tree.addDisposeListener(event ->
            {
                support.disposed = true;
                support.display.removeFilter(SWT.Selection, mergeGuard);
                support.disposeMergeBlockTooltip();
                manager.removeStatusListener(support);
                ResourcesPlugin.getWorkspace().removeResourceChangeListener(support);
            });
            ResourcesPlugin.getWorkspace().addResourceChangeListener(support, IResourceChangeEvent.POST_CHANGE);
            manager.addStatusListener(support);
        }

        static void installWhenReady(IEditorPart editor)
        {
            if (!(Global.getField(editor, "form") instanceof Form form) || form.isDisposed()
                || form.getData(WAIT_KEY) != null)
                return;
            form.setData(WAIT_KEY, Boolean.TRUE);
            Display display = form.getDisplay();
            display.asyncExec(new Runnable()
            {
                private int attempts;

                @Override
                public void run()
                {
                    if (form.isDisposed())
                        return;
                    if (getTreeViewerFromEditor(editor) instanceof CheckboxTreeViewer viewer)
                    {
                        form.setData(WAIT_KEY, null);
                        install(editor, viewer.getTree());
                    }
                    else if (++attempts < 480)
                        display.timerExec(250, this);
                    else
                    {
                        form.setData(WAIT_KEY, null);
                    }
                }
            });
        }

        static boolean blocksMerge(IEditorPart editor)
        {
            if (Display.getCurrent() == null)
                return false;
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            return viewer != null && !viewer.getControl().isDisposed()
                && viewer.getControl().getData(KEY) instanceof ComparisonRefresh refresh
                && (refresh.suspendedTree != null || refresh.firstChangedMergeInput() != null);
        }

        static boolean blocks(IEditorPart editor, Object element)
        {
            if (Display.getCurrent() == null)
                return false;
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            return viewer != null && !viewer.getControl().isDisposed() && blocks(viewer.getControl(), element);
        }

        static boolean blocks(Control control, Object element)
        {
            return control.getData(KEY) instanceof ComparisonRefresh refresh && refresh.blocked(element);
        }

        static void notifyOpenBlocked(IEditorPart editor)
        {
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            if (viewer != null && !viewer.getControl().isDisposed()
                && viewer.getControl().getData(KEY) instanceof ComparisonRefresh refresh)
                refresh.notifyOpenBlocked();
        }

        static boolean blocksMark(Control control, Object element)
        {
            if (!(control.getData(KEY) instanceof ComparisonRefresh refresh) || !refresh.blocked(element))
                return false;
            refresh.notifyMarkBlocked();
            return true;
        }

        private void notifyMarkBlocked()
        {
            notifyBlocked("Чтобы изменить эти пометки, нажмите «Обновить» в командной панели.");
        }

        /** Двойной щелчок по методу и щелчок по шестерёнке не открывают диалог. */
        private void notifyOpenBlocked()
        {
            long now = System.currentTimeMillis();
            if (now - lastOpenNoticeAt < 700)
                return;
            lastOpenNoticeAt = now;
            notifyBlocked("Чтобы открыть эти настройки, нажмите «Обновить» в командной панели.");
        }

        private void notifyBlocked(String whenStale)
        {
            ToastNotification.show(TITLE, updating ? "Дождитесь окончания пересчёта сравнения."
                : "Сравнение устарело. " + whenStale);
        }

        @Override
        public void statusChanged(ComparisonProcessHandle handle, ComparisonProcessStatus status)
        {
            if (stale && !disposed && !display.isDisposed())
                display.asyncExec(() ->
                {
                    if (stale && !disposed && artifacts().stream()
                        .anyMatch(artifact -> handle.equals(Global.getField(artifact, "handle"))))
                        updateControls();
                });
        }

        @Override
        public void statusChanged(CompareMergeProcessBatch batch, CompareMergeProcessBatchStatus status)
        {
            // EDT может включить «Объединить» в своём асинхронном обработчике завершения пакета.
            if (status == CompareMergeProcessBatchStatus.COMPARISON_FINISHED)
                batch.getDescriptors().forEach(descriptor -> statusChanged(descriptor.getHandle(), null));
        }

        @Override
        public void resourceChanged(IResourceChangeEvent event)
        {
            if (disposed || event.getDelta() == null)
                return;
            List<ChangedFile> files = new ArrayList<>();
            try
            {
                event.getDelta().accept(delta ->
                {
                    IResource resource = delta.getResource();
                    if (resource.getType() == IResource.ROOT)
                        return true;
                    IPath path = resource.getProjectRelativePath();
                    if (path.segmentCount() > 0 && !"src".equals(path.segment(0)) && !"DT-INF".equals(path.segment(0)))
                        return false;
                    if (resource.getType() == IResource.FILE && (delta.getKind() != IResourceDelta.CHANGED
                        || (delta.getFlags() & (IResourceDelta.CONTENT | IResourceDelta.REPLACED)) != 0))
                    {
                        files.add(new ChangedFile(resource.getProject(), path.toPortableString(), null));
                    }
                    return true;
                });
            }
            catch (CoreException e)
            {
            }
            if (!files.isEmpty() && !display.isDisposed())
                display.asyncExec(() -> registerChanges(files));
        }

        private void registerChanges(List<ChangedFile> files)
        {
            if (disposed)
                return;
            List<IComparisonSession> sessions = sessions();
            IQualifiedNameFilePathConverter converter = comparisonFilePathConverter();
            for (ChangedFile file : files)
            {
                if (sessions.stream().noneMatch(session -> affects(session, null, file)))
                    continue;
                QualifiedName name = null;
                try
                {
                    if (converter != null)
                        name = converter.getFqn(file.path());
                }
                catch (RuntimeException | AssertionError e)
                {
                }
                ChangedFile resolved = new ChangedFile(file.project(), file.path(), name == null ? null : name.toString());
                boolean relevant = sessions.stream().anyMatch(session -> affects(session, null, resolved));
                if (relevant)
                    changes.put(resolved, ++revision);
            }
            updateControls();
        }

        private static boolean affects(IComparisonSession session, TopComparisonNode top, ChangedFile file)
        {
            for (ComparisonSide side : ComparisonSide.values())
            {
                if (!isComparedProject(session, side, file))
                    continue;
                if (file.fqn() == null)
                    return true;
                if (top == null)
                {
                    if (session.isGlobalScope())
                        return true;
                    for (String fqn = file.fqn(); !fqn.isEmpty(); fqn = parentName(fqn))
                        if (session.isInScope(fqn, side))
                            return true;
                    continue;
                }
                String fqn = top.getSymlink(side);
                if (fqn != null && (file.fqn().equals(fqn) || file.fqn().startsWith(fqn + '.')
                    || fqn.startsWith(file.fqn() + '.')))
                    return true;
            }
            return false;
        }

        private static boolean isComparedProject(IComparisonSession session, ComparisonSide side, ChangedFile file)
        {
            return session.getDataSource(side) instanceof IActiveComparisonDataSource source
                && file.project().equals(source.getProject());
        }

        private ChangedFile firstChangedMergeInput()
        {
            if (changes.isEmpty())
                return null;
            List<IComparisonSession> sessions = sessions();
            for (ChangedFile file : changes.keySet())
            {
                for (IComparisonSession session : sessions)
                {
                    if (!affects(session, null, file))
                        continue;
                    try
                    {
                        Boolean selected = session.runComparisonTreeReadonlyTask(new AbstractBmTask<Boolean>(TITLE)
                        {
                            @Override
                            public Boolean execute(IBmTransaction transaction, IProgressMonitor monitor)
                            {
                                return affectsMergeInput(session, file);
                            }
                        });
                        if (!Boolean.FALSE.equals(selected))
                            return file;
                    }
                    catch (RuntimeException e)
                    {
                        return file;
                    }
                }
            }
            return null;
        }

        private static boolean affectsMergeInput(IComparisonSession session, ChangedFile file)
        {
            if (file.fqn() == null)
            {
                return session.getRootNode() != null && session.getRootNode().getTopDescendants().stream()
                    .anyMatch(top -> needsMerge(session, top));
            }
            for (ComparisonSide side : ComparisonSide.values())
            {
                if (!isComparedProject(session, side, file))
                    continue;
                for (String fqn = file.fqn(); !fqn.isEmpty(); fqn = parentName(fqn))
                {
                    TopComparisonNode top = session.getTopNode(fqn, side);
                    if (top != null)
                    {
                        boolean selected = needsMerge(session, top);
                        if (selected)
                            return true;
                        break;
                    }
                }
            }
            return false;
        }

        private static boolean needsMerge(IComparisonSession session, TopComparisonNode top)
        {
            return session.isInScope(top) && top.getMergeSettings() != null && top.getMergeSettings().isMustBeMerged();
        }

        private static String parentName(String fqn)
        {
            int dot = fqn.lastIndexOf('.');
            return dot < 0 ? "" : fqn.substring(0, dot);
        }

        private boolean blocked(Object element)
        {
            if (changes.isEmpty())
                return false;
            if (updating || !(element instanceof IPartialModelNode node))
                return true;
            IComparisonSession session = node.getComparisonSession();
            if (session == null)
                return true;
            TopComparisonNode top = null;
            for (IPartialModelNode current = node; current != null; current = current.getParent())
            {
                if (current instanceof ProjectPartialModelNode)
                    break;
                ComparisonNode modelNode = current.retrieveComparisonNode();
                if (modelNode != null)
                {
                    top = session.getTopNodeOf(modelNode);
                    break;
                }
            }
            TopComparisonNode owner = top;
            return changes.keySet().stream().anyMatch(file -> affects(session, owner, file));
        }

        private void repaintMark(Object element)
        {
            if (element instanceof IPartialModelNode node)
                viewer.setChecked(node, node.isChecked());
        }

        private void updateControls()
        {
            stale = !changes.isEmpty();
            ToolBar bar = toolbar.getControl();
            boolean hasAction = toolbar.find(KEY) != null;
            if (stale)
            {
                ChangedFile first = changes.keySet().iterator().next();
                String reason = "Сравнение устарело. Первый изменённый объект — " + first.displayName() + ".";
                refresh.setToolTipText(TooltipText.wrap(bar, (updating ? "Выполняется пересчёт. " : "Обновить сравнение. ")
                    + reason + Global.pluginSignForTooltip()));
                refresh.setEnabled(!updating);
                if (!hasAction)
                {
                    // Панель «Проблемы конфигурации» получает SWT.RIGHT от ToolBarManagerRenderer.
                    // FormHeading создаёт штатную панель без этого бита. ToolBar.layoutItems читает его
                    // при добавлении и удалении кнопок и сам применяет раскладку Win32.
                    if (bar != null && "win32".equals(SWT.getPlatform()) && (bar.getStyle() & SWT.RIGHT) == 0)
                    {
                        Global.setField(bar, "style", Integer.valueOf(bar.getStyle() | SWT.RIGHT));
                        addedRightStyle = (bar.getStyle() & SWT.RIGHT) != 0;
                    }
                    toolbar.insert(0, refreshContribution);
                }
                updateMergeButton(suspendedTree == null ? firstChangedMergeInput() : null);
            }
            else
            {
                if (hasAction)
                {
                    if (addedRightStyle && bar != null)
                        Global.setField(bar, "style", Integer.valueOf(bar.getStyle() & ~SWT.RIGHT));
                    addedRightStyle = false;
                    toolbar.remove(KEY);
                }
                updateMergeButton(null);
            }
            if (hasAction != stale)
            {
                if (Global.getField(editor, "form") instanceof Form form && !form.isDisposed())
                    form.updateToolBar();
                else
                    toolbar.update(true);
                ToolBar rendered = toolbar.getControl();
                ToolItem item = rendered == null ? null : Arrays.stream(rendered.getItems())
                    .filter(candidate -> candidate.getData() == refreshContribution).findFirst().orElse(null);
            }
        }

        private void updateMergeButton(ChangedFile changedMergeInput)
        {
            if (changedMergeInput == null && suspendedTree == null)
            {
                disposeMergeBlockTooltip();
                if (blockedMergeButton != null && !blockedMergeButton.isDisposed())
                {
                    blockedMergeButton.setToolTipText(previousMergeTooltip);
                    blockedMergeButton.setEnabled((previousMergeEnabled
                        || Boolean.TRUE.equals(Global.getField(editor, "canMerge"))) && sessions().stream()
                        .allMatch(session -> session.getStatus() == ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED));
                }
                blockedMergeButton = null;
                return;
            }
            if (!(Global.getField(editor, "mergeButton") instanceof Button merge) || merge.isDisposed())
                return;
            if (blockedMergeButton != merge)
            {
                disposeMergeBlockTooltip();
                blockedMergeButton = merge;
                previousMergeEnabled = merge.getEnabled();
                previousMergeTooltip = merge.getToolTipText();
                merge.setToolTipText(null);
                mergeBlockTooltip = new MergeBlockTooltip(merge);
            }
            String message = suspendedTree != null ? "Выполняется пересчёт сравнения."
                : "Изменён объект, помеченный к объединению — " + changedMergeInput.displayName() + ". Нажмите «Обновить».";
            mergeBlockTooltip.tooltip.setMessage(TooltipText.wrap(merge, message + Global.pluginSignForTooltip()));
            merge.setEnabled(false);
        }

        private void disposeMergeBlockTooltip()
        {
            if (mergeBlockTooltip != null)
            {
                mergeBlockTooltip.dispose();
                mergeBlockTooltip = null;
            }
        }

        private static final class MergeBlockTooltip
        {
            private final Button button;
            private final Composite parent;
            private final ToolTip tooltip;
            private final Listener mouseListener = this::onMouse;

            MergeBlockTooltip(Button button)
            {
                this.button = button;
                parent = button.getParent();
                tooltip = new ToolTip(button.getShell(), SWT.NONE);
                tooltip.setAutoHide(true);
                // Над отключённой кнопкой Windows направляет события мыши родителю.
                addMouseListeners(parent);
                addMouseListeners(button);
            }

            private void addMouseListeners(Control control)
            {
                control.addListener(SWT.MouseHover, mouseListener);
                control.addListener(SWT.MouseMove, mouseListener);
                control.addListener(SWT.MouseExit, mouseListener);
            }

            private void onMouse(Event event)
            {
                if (tooltip.isDisposed())
                    return;
                Point cursor = event.display.getCursorLocation();
                boolean over = !button.isDisposed() && button.isVisible() && !button.isEnabled()
                    && button.getBounds().contains(parent.toControl(cursor));
                if (!over)
                    tooltip.setVisible(false);
                else if (event.type == SWT.MouseHover)
                {
                    tooltip.setLocation(cursor.x, cursor.y + 16);
                    tooltip.setVisible(true);
                }
            }

            void dispose()
            {
                for (Control control : List.of(parent, button))
                {
                    if (control.isDisposed())
                        continue;
                    control.removeListener(SWT.MouseHover, mouseListener);
                    control.removeListener(SWT.MouseMove, mouseListener);
                    control.removeListener(SWT.MouseExit, mouseListener);
                }
                if (!tooltip.isDisposed())
                    tooltip.dispose();
            }
        }

        private List<?> artifacts()
        {
            return Global.getField(editor, "comparisonArtifactsList") instanceof List<?> list ? list : List.of();
        }

        private List<IComparisonSession> sessions()
        {
            return artifacts().stream().map(artifact -> Global.getField(artifact, "session"))
                .filter(IComparisonSession.class::isInstance).map(IComparisonSession.class::cast).toList();
        }

        private void runSubsystemFilter(Runnable action)
        {
            subsystemFilterOpen = true;
            try
            {
                Global.tempLog(LOG, "subsystem filter opened editor=" + System.identityHashCode(editor)
                    + " updating=" + updating + " sessions=" + sessions().stream().map(IComparisonSession::getId).toList());
                action.run();
            }
            finally
            {
                subsystemFilterOpen = false;
                Runnable pending = publishAfterSubsystemFilter;
                publishAfterSubsystemFilter = null;
                Global.tempLog(LOG, "subsystem filter closed editor=" + System.identityHashCode(editor)
                    + " publishPending=" + (pending != null));
                if (pending != null)
                    pending.run();
            }
        }

        private void start()
        {
            if (disposed || changes.isEmpty() || updating)
                return;
            List<?> previous = List.copyOf(artifacts());
            List<IComparisonSession> sessions = new ArrayList<>();
            for (Object artifact : previous)
            {
                if (!(Global.getField(artifact, "session") instanceof IComparisonSession session)
                    || session.getStatus() != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                {
                    fail("Предыдущее сравнение ещё выполняется.", null);
                    return;
                }
                sessions.add(session);
            }
            if (sessions.isEmpty())
            {
                fail("Не удалось получить настройки объединения.", null);
                return;
            }
            long requestedRevision = revision;
            List<ChangedFile> requestedFiles = List.copyOf(changes.keySet());
            boolean inPlace = sessions.stream().anyMatch(ComparisonRefresh::hasOverlaySource);
            Global.tempLog(LOG, "refresh start editor=" + System.identityHashCode(editor) + " inPlace=" + inPlace
                + " sessions=" + sessions.stream().map(IComparisonSession::getId).toList()
                + " objects=" + requestedFiles.stream().map(ChangedFile::displayName).toList());
            if (inPlace && manager.hasActiveComparison())
            {
                fail("Дождитесь завершения текущего пересчёта и нажмите «Обновить».", null);
                return;
            }
            updating = true;
            if (inPlace)
            {
                try
                {
                    suspendOverlayTree(previous);
                }
                catch (RuntimeException e)
                {
                    fail("Не удалось подготовить дерево к обновлению.", e);
                    return;
                }
            }
            updateControls();
            Job.create(TITLE, monitor ->
            {
                Path archive = null;
                try
                {
                    Path temp = Activator.getDefault().getStateLocation().append(".tmp").toFile().toPath(); //$NON-NLS-1$
                    archive = Files.createTempFile(Files.createDirectories(temp), "compare-refresh-", ".zip"); //$NON-NLS-1$ //$NON-NLS-2$
                    List<CompareMergeProcessDescriptor> descriptors = new ArrayList<>();
                    Map<IComparisonSession, Map<String, EClass>> updates = new LinkedHashMap<>();
                    if (inPlace)
                    {
                        for (IComparisonSession session : sessions)
                            updates.put(session, resolveOverlayUpdates(session, requestedFiles));
                    }
                    for (IComparisonSession session : sessions)
                    {
                        ComparisonProcessHandle old = session.getHandle();
                        if (inPlace && updates.get(session).isEmpty())
                            continue;
                        manager.serializeMergeSettings(List.of(old), archive.toString());
                        var restored = manager.deserializeMergeSettings(old, archive.toString());
                        if (restored == null)
                            throw new IOException("EDT returned no merge settings for comparison " + session.getId());
                        if (inPlace)
                        {
                            if (disposed || session.getStatus() != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                                throw new IllegalStateException("The current comparison is busy");
                            IComparisonProcessSettings settings = session.getSettings();
                            settings.setRestoredMergeSettings(restored);
                            bindImportedSettingsAncestors(session, settings.getMergeSettingsModel(), updates.get(session).keySet());
                            for (var entry : updates.get(session).entrySet())
                            {
                                boolean scheduled = Global.invokeVoid(session, "mainTopObjectUpdated", entry.getKey(), entry.getValue());
                                if (!scheduled)
                                    throw new IllegalStateException("Unable to schedule EDT comparison for " + entry.getKey());
                            }
                            pruneRemovedMarks(session);
                            descriptors.add(new CompareMergeProcessDescriptor(old, settings));
                            continue;
                        }
                        IComparisonProcessSettings settings = copySettings(session.getSettings());
                        settings.setRestoredMergeSettings(restored);
                        ComparisonProcessHandle fresh = new ComparisonProcessHandle(old.getMainDescriptor(),
                            old.getOtherDescriptor(), old.getCommonAncestorDescriptor(), new RefreshScope(old.getFullScope()));
                        if (old.equals(fresh) || fresh.equals(old) || old.hashCode() == fresh.hashCode()
                            || manager.getComparisonSession(fresh) != null)
                            throw new IllegalStateException("The new comparison handle is already registered");
                        descriptors.add(new CompareMergeProcessDescriptor(fresh, settings));
                    }
                    if (!display.isDisposed())
                        display.asyncExec(() ->
                        {
                            if (descriptors.isEmpty())
                            {
                                fail("Не удалось найти изменённые объекты в сравнении.", null);
                                return;
                            }
                            launch(descriptors, inPlace,
                                inPlace ? () -> finishOverlayUpdate(descriptors, requestedRevision)
                                    : () -> publish(previous, descriptors, requestedRevision));
                        });
                }
                catch (IllegalArgumentException e)
                {
                    if (!display.isDisposed())
                        display.asyncExec(() -> fail("Не удалось определить ветку изменённого файла для обновления.", e));
                }
                catch (Exception | LinkageError e)
                {
                    if (!display.isDisposed())
                        display.asyncExec(() -> fail("Не удалось перенести настройки объединения.", e));
                }
                finally
                {
                    if (archive != null)
                    {
                        try
                        {
                            Files.deleteIfExists(archive);
                        }
                        catch (IOException e)
                        {
                        }
                    }
                }
                return Status.OK_STATUS;
            }).schedule();
        }

        private static boolean hasOverlaySource(IComparisonSession session)
        {
            List<IComparisonDataSource> sources = Arrays.stream(ComparisonSide.values()).map(session::getDataSource)
                .filter(java.util.Objects::nonNull).toList();
            // У наложения, построенного на IDtProject, isOverlayOf по контракту EDT возвращает false.
            boolean overlay = sources.stream().anyMatch(source -> source.getClass().getName()
                .equals("com._1c.g5.v8.dt.internal.compare.datasource.OverlayComparisonDataSource") //$NON-NLS-1$
                || sources.stream().anyMatch(base -> base != source && source.isOverlayOf(base)));
            return overlay;
        }

        private static Map<String, EClass> resolveOverlayUpdates(IComparisonSession session, List<ChangedFile> files)
        {
            return session.runComparisonTreeReadonlyTask(new AbstractBmTask<Map<String, EClass>>(TITLE)
            {
                @Override
                public Map<String, EClass> execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    Map<String, EClass> result = new LinkedHashMap<>();
                    for (ChangedFile file : files)
                    {
                        if (!affects(session, null, file))
                            continue;
                        boolean found = false;
                        if (file.fqn() != null)
                        {
                            for (ComparisonSide side : ComparisonSide.values())
                            {
                                if (!isComparedProject(session, side, file))
                                    continue;
                                for (String fqn = file.fqn(); !fqn.isEmpty(); fqn = parentName(fqn))
                                {
                                    TopComparisonNode top = session.getTopNode(fqn, side);
                                    if (top == null || top.getMainSymlink() == null)
                                        continue;
                                    var type = session.getMatchedObjectsEClass(top);
                                    if (type == null || !MdClassPackage.Literals.MD_OBJECT.isSuperTypeOf(type))
                                        continue;
                                    result.put(top.getMainSymlink(), type);
                                    found = true;
                                    break;
                                }
                            }
                        }
                        if (!found)
                            throw new IllegalArgumentException("No matched metadata owner: " + file.path());
                    }
                    return result;
                }
            });
        }

        private void suspendOverlayTree(List<?> artifacts)
        {
            suspendedTree = new OverlayTreeState(viewer.getInput(), TreePosition.capture(tree), artifacts);
            viewer.setInput(null);
            for (Object artifact : artifacts)
            {
                if (Global.getField(artifact, "session") instanceof IComparisonSession session
                    && Global.getField(artifact, "treeListener") instanceof IComparisonSession.IComparisonTreeListener listener)
                    session.removeComparisonTreeListener(listener);
                if (Global.getField(artifact, "receivedEvents") instanceof List<?> events)
                    synchronized (events)
                    {
                        events.clear();
                    }
            }
        }

        private void restoreOverlayTree()
        {
            OverlayTreeState state = suspendedTree;
            if (state == null)
                return;
            for (Object artifact : state.artifacts())
            {
                if (!Global.setFieldForce(artifact, "partialModel", null)
                    || !Global.setFieldForce(artifact, "viewModelCreated", Boolean.FALSE)
                    || !Global.invokeVoid(editor, "createPartialModelIfNecessary", artifact))
                    throw new IllegalStateException("Unable to rebuild comparison tree after refresh");
            }
            Object search = Global.getField(editor, "searchEngineMediator");
            for (Object artifact : state.artifacts())
            {
                if (!Global.invokeVoid(editor, "handleComparisonProcessInitializationFinished", artifact))
                    throw new IllegalStateException("Unable to reattach the comparison tree listener");
                if (search != null && Global.getField(artifact, "session") instanceof IComparisonSession session)
                    Global.invokeVoid(search, "refreshInputForRoot", session);
            }
            view.setInput(state.input());
            boolean visibleBeforeRefresh = tree.isVisible();
            // refresh() также обновляет StackLayout панели и убирает заглушку пустого дерева.
            view.refresh();
            state.position().restore(viewer);
            suspendedTree = null;
        }

        private static void bindImportedSettingsAncestors(IComparisonSession session, IMergeSettingsModel model,
            Set<String> owners)
        {
            if (model == null)
                throw new IllegalStateException("EDT did not install the imported comparison settings");
            // MergeSettingsTree ищет дочерние настройки в уже сопоставленном родителе. При полном
            // сравнении EDT проходит путь от корня сама, при пересчёте ветки нужно начать с её предков.
            Boolean bound = session.runComparisonTreeReadonlyTask(new AbstractBmTask<Boolean>(TITLE)
            {
                @Override
                public Boolean execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    for (String owner : owners)
                    {
                        ComparisonNode node = session.getTopNode(owner, ComparisonSide.MAIN);
                        Deque<ComparisonNode> path = new ArrayDeque<>();
                        for (ComparisonNode ancestor = node; ancestor != null; ancestor = ancestor.getParent())
                            path.addFirst(ancestor);
                        for (ComparisonNode ancestor : path)
                            model.hasSettingsUnderTree(ancestor, session);
                    }
                    return Boolean.TRUE;
                }
            });
            if (!Boolean.TRUE.equals(bound))
                throw new IllegalStateException("Unable to bind the imported comparison settings to the existing tree");
        }

        private static void pruneRemovedMarks(IComparisonSession session)
        {
            Set<Long> tracked = CompareConfigUndoSupport.copyMarkedNodes(session);
            List<Long> removed = session.runComparisonTreeReadonlyTask(new AbstractBmTask<List<Long>>(TITLE)
            {
                @Override
                public List<Long> execute(IBmTransaction transaction, IProgressMonitor monitor)
                {
                    return tracked.stream().filter(id -> transaction.getObjectById(id) == null).toList();
                }
            });
            if (removed == null)
                throw new IllegalStateException("Unable to verify existing comparison marks");
            Object store = Global.getField(session, "comparisonProcessStore");
            synchronized (Global.getField(store, "lock"))
            {
                CompareConfigUndoSupport.markedNodes(session).removeAll(removed);
            }
        }

        private record OverlayTreeState(Object input, TreePosition position, List<?> artifacts) {}

        private static ComparisonFilterBySubsystems subsystemTreeFilter(Object filter)
        {
            if (Global.invoke(filter, "convertToComparisonTreeFilter") instanceof ComparisonFilterBySubsystems core)
                return core;
            throw new IllegalStateException("EDT subsystem filter is unavailable");
        }

        private static void rebuildSubsystemFilter(Object filter, ComparisonFilterBySubsystems core,
            List<IComparisonSession> sessions)
        {
            // Та же последовательность, что при подтверждении отбора в EDT.
            FilterBySubsystemsSettings settings =
                (FilterBySubsystemsSettings) Global.getField(filter, "filterBySubsystemSettings");
            Global.tempLog(LOG, "subsystem filter includeSubordinate=" + settings.isIncludeObjectsFromSubordinateSubsystems()
                + " includeParent=" + settings.isIncludeObjectsFromParentSubsystems());
            core.clearEObjectTries();
            for (IComparisonSession session : sessions)
            {
                for (ComparisonSide side : List.of(ComparisonSide.MAIN, ComparisonSide.OTHER))
                {
                    IComparisonDataSource source = session.getDataSource(side);
                    IDtProject project = source.getDtProject();
                    Global.tempLog(LOG, "rebuild subsystem filter session=" + session.getId() + " side=" + side
                        + " project=" + (project == null ? null : project.getName())
                        + " wholeProject=" + settings.isProjectChecked(project)
                        + " includeOutside=" + settings.isIncludeNotIncludedInSubsystems(project)
                        + " selected=" + settings.getCheckedSubsystemIds(project));
                    if (!Global.invokeVoid(filter, "createEObjectTries", session, side))
                        throw new IllegalStateException("Unable to rebuild EDT subsystem filter for " + side);
                    Object tries = Global.getField(core, "includedInSelectedSubsystemsTrieMap");
                    Global.tempLog(LOG, "subsystem filter rebuilt session=" + session.getId() + " side=" + side
                        + " indexed=" + (tries instanceof Map<?, ?> map && map.containsKey(source)));
                }
            }
        }

        private void finishOverlayUpdate(List<CompareMergeProcessDescriptor> descriptors, long requestedRevision)
        {
            if (disposed)
                return;
            try
            {
                for (CompareMergeProcessDescriptor descriptor : descriptors)
                {
                    ComparisonProcessStatus status = manager.getStatus(descriptor.getHandle());
                    if (status != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                        throw new IllegalStateException("Comparison did not finish: " + status);
                }
                Object filter = Global.getField(editor, "filterBySubsystems");
                ComparisonFilterBySubsystems core = subsystemTreeFilter(filter);
                boolean active = !core.isFilterEmpty();
                Global.tempLog(LOG, "overlay refresh subsystem filter active=" + active);
                if (active)
                    rebuildSubsystemFilter(filter, core, sessions());
                restoreOverlayTree();
                CompareConfigUndoSupport undo = CompareConfigUndoSupport.get(viewer);
                if (undo != null)
                    undo.failed();
                changes.values().removeIf(value -> value <= requestedRevision);
                updating = false;
                updateControls();
            }
            catch (RuntimeException e)
            {
                fail("Не удалось обновить сравнение.", e);
            }
        }

        private static IComparisonProcessSettings copySettings(IComparisonProcessSettings original)
        {
            var builder = ComparisonProcessSettings.builder(original.getMatchingStrategy())
                .correspondences(original.getCorrespondences()).mergeSettingsModel(original.getMergeSettingsModel())
                .mergeWithInfobase(original.isMergeWithInfobase())
                .mainSideModifiedObjectsTrie(original.getMainSideModifiedObjectsTrie())
                .otherSideModifiedObjectsTrie(original.getOtherSideModifiedObjectsTrie())
                .mainSideObjectsDeletionAllowed(original.isMainSideObjectsDeletionAllowed())
                .parseBslModuleStructure(original.isParseBslModuleStructure())
                .mergeObjectsContent(original.isMergeObjectsContent()).mergeReadOnlyObjects(original.isMergeReadOnlyObjects())
                .skipCheckFeatureChanges(original.isIgnoreDoubleChanges())
                .avoidExternalMergeToolSupport(original.isAvoidExternalMergeToolSupport());
            original.getComparisonTreeFilters().forEach(builder::addComparisonTreeFilter);
            IComparisonProcessSettings copy = builder.build();
            copy.setIntegrationSettingsName(original.getIntegrationSettingsName());
            copy.setPlatformSupplySettingsFileName(original.getPlatformSupplySettingsFileName());
            return copy;
        }

        private void launch(List<CompareMergeProcessDescriptor> descriptors, boolean inPlace, Runnable finished)
        {
            if (disposed)
                return;
            CompareMergeProcessBatch batch = new CompareMergeProcessBatch(descriptors);
            IComparisonManager.ICompareMergeStatusListener listener = new IComparisonManager.ICompareMergeStatusListener()
            {
                @Override
                public void statusChanged(ComparisonProcessHandle handle, ComparisonProcessStatus status)
                {
                }

                @Override
                public void statusChanged(CompareMergeProcessBatch candidate, CompareMergeProcessBatchStatus status)
                {
                    if (candidate != batch)
                        return;
                    if (status == CompareMergeProcessBatchStatus.COMPARISON_FINISHED)
                    {
                        manager.removeStatusListener(this);
                        if (!inPlace && display.isDisposed())
                            stopLater(descriptors.stream().map(CompareMergeProcessDescriptor::getHandle).toList());
                    }
                }
            };
            manager.addStatusListener(listener);
            try
            {
                MergeImportNotifications.finishImportBeforeReconnect(batch, finished);
                manager.startComparison(batch);
            }
            catch (RuntimeException e)
            {
                manager.removeStatusListener(listener);
                MergeImportNotifications.cancelReconnect(batch);
                if (!inPlace)
                    stopLater(descriptors.stream().map(CompareMergeProcessDescriptor::getHandle).toList());
                fail("Не удалось запустить сравнение.", e);
            }
        }

        @SuppressWarnings("unchecked")
        private void publish(List<?> previous, List<CompareMergeProcessDescriptor> descriptors, long requestedRevision)
        {
            List<ComparisonProcessHandle> handles = descriptors.stream().map(CompareMergeProcessDescriptor::getHandle).toList();
            if (disposed)
            {
                stopLater(handles);
                return;
            }
            Global.tempLog(LOG, "publish editor=" + System.identityHashCode(editor)
                + " subsystemFilterOpen=" + subsystemFilterOpen);
            // Диалог EDT хранит дескрипторы исходных сессий до закрытия, включая применение фильтра.
            if (subsystemFilterOpen)
            {
                publishAfterSubsystemFilter = () -> publish(previous, descriptors, requestedRevision);
                return;
            }
            List<Object> artifacts = (List<Object>) artifacts();
            List<Object> replacement = new ArrayList<>();
            List<IComparisonSession> sessions = new ArrayList<>();
            TreePosition position = TreePosition.capture(tree);
            Object oldSearch = Global.getField(editor, "searchEngineMediator");
            Object newSearch = null;
            Object subsystemFilter = Global.getField(editor, "filterBySubsystems");
            ComparisonFilterBySubsystems subsystemCore = null;
            boolean rebuildingSubsystemFilter = false;
            boolean swapped = false;
            try
            {
                if (!artifacts.equals(previous))
                    throw new IllegalStateException("The comparison model changed during refresh");
                if (Boolean.TRUE.equals(Global.getField(editor, "mergeStarted")) || sessions().stream()
                    .anyMatch(session -> session.getStatus() != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED))
                    throw new IllegalStateException("The current comparison is busy");
                for (int i = 0; i < handles.size(); i++)
                {
                    IComparisonSession session = manager.getComparisonSession(handles.get(i));
                    if (session == null || session.getStatus() != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                        throw new IllegalStateException("Comparison did not finish: " + manager.getStatus(handles.get(i)));
                    sessions.add(session);
                    var constructor = previous.get(i).getClass().getDeclaredConstructor(editor.getClass());
                    constructor.setAccessible(true);
                    Object artifact = constructor.newInstance(editor);
                    if (!Global.setFieldForce(artifact, "session", session)
                        || !Global.setFieldForce(artifact, "handle", handles.get(i))
                        || !Global.setFieldForce(artifact, "lastStatus", session.getStatus())
                        || !Global.invokeVoid(artifact, "setSettings", descriptors.get(i).getSettings())
                        || !Global.invokeVoid(editor, "createPartialModelIfNecessary", artifact))
                        throw new IllegalStateException("Unable to initialize the new editor model");
                    replacement.add(artifact);
                }
                subsystemCore = subsystemTreeFilter(subsystemFilter);
                FilterBySubsystemsSettings subsystemSettings =
                    (FilterBySubsystemsSettings) Global.getField(editor, "filterBySubsystemSettings");
                for (IComparisonSession session : sessions)
                {
                    for (ComparisonSide side : List.of(ComparisonSide.MAIN, ComparisonSide.OTHER))
                    {
                        IDtProject project = session.getDataSource(side).getDtProject();
                        // addProject выставляет пометку проекта и включает объекты вне подсистем.
                        // Для уже зарегистрированных проектов сохраняем настройки пользователя.
                        boolean registered = subsystemSettings.getAllProjects().contains(project);
                        Global.tempLog(LOG, "connect subsystem filter session=" + session.getId() + " side=" + side
                            + " project=" + (project == null ? null : project.getName()) + " registered=" + registered);
                        if (!registered)
                            subsystemSettings.addProject(project);
                    }
                    session.addComparisonTreeFilter(subsystemCore);
                }
                if (oldSearch != null)
                {
                    var constructor = oldSearch.getClass().getConstructor(List.class);
                    newSearch = constructor.newInstance(sessions);
                    if (Global.getField(oldSearch, "treeFilters") instanceof List<?> filters)
                        Global.invokeVoid(newSearch, "setTreeFilters", List.copyOf(filters));
                }
                viewer.setSelection(StructuredSelection.EMPTY);
                tree.setRedraw(false);
                swapped = true;
                for (int i = 0; i < replacement.size(); i++)
                {
                    Object artifact = replacement.get(i);
                    artifacts.set(i, artifact);
                    Global.invokeVoid(editor, "handleComparisonProcessInitializationFinished", artifact);
                }
                if (newSearch != null && (!Global.setFieldForce(editor, "searchEngineMediator", newSearch)
                    || !Global.invokeVoid(view, "setComparisonTreeSearchEngineMediator", newSearch)))
                    throw new IllegalStateException("Unable to connect search to the new comparison model");
                rebuildingSubsystemFilter = !subsystemCore.isFilterEmpty();
                Global.tempLog(LOG, "full refresh subsystem filter active=" + rebuildingSubsystemFilter);
                if (rebuildingSubsystemFilter)
                    rebuildSubsystemFilter(subsystemFilter, subsystemCore, sessions);
                if (newSearch != null)
                    Global.invokeVoid(newSearch, "setTreeReadyForSearch", true);
                view.refresh();
                position.restore(viewer);
                CompareConfigMultiMarkSupport multiMark = CompareConfigMultiMarkSupport.get(tree);
                if (multiMark != null)
                    multiMark.clearSelectionHighlight();
            }
            catch (ReflectiveOperationException | RuntimeException e)
            {
                if (swapped)
                {
                    for (int i = 0; i < previous.size(); i++)
                        artifacts.set(i, previous.get(i));
                    if (oldSearch != null)
                    {
                        Global.setFieldForce(editor, "searchEngineMediator", oldSearch);
                        Global.invokeVoid(view, "setComparisonTreeSearchEngineMediator", oldSearch);
                    }
                    try
                    {
                        if (rebuildingSubsystemFilter)
                            rebuildSubsystemFilter(subsystemFilter, subsystemCore, sessions());
                        view.refresh();
                        position.restore(viewer);
                    }
                    catch (RuntimeException restoreError)
                    {
                        e.addSuppressed(restoreError);
                    }
                }
                if (newSearch != null)
                    Global.invokeVoid(newSearch, "dispose");
                stopLater(handles);
                fail("Не удалось обновить сравнение.", e);
                return;
            }
            finally
            {
                if (swapped && !tree.isDisposed())
                    tree.setRedraw(true);
            }
            if (oldSearch != null)
                Global.invokeVoid(oldSearch, "dispose");
            List<ComparisonProcessHandle> retired = new ArrayList<>();
            for (Object artifact : previous)
            {
                if (Global.getField(artifact, "session") instanceof IComparisonSession session)
                {
                    if (Global.getField(artifact, "treeListener") instanceof IComparisonSession.IComparisonTreeListener listener)
                        session.removeComparisonTreeListener(listener);
                    retired.add(session.getHandle());
                }
            }
            CompareConfigUndoSupport undo = CompareConfigUndoSupport.get(viewer);
            if (undo != null)
                undo.failed();
            stopLater(retired);
            changes.values().removeIf(value -> value <= requestedRevision);
            updating = false;
            updateControls();
        }

        private void stopLater(List<ComparisonProcessHandle> handles)
        {
            Job.create(TITLE, monitor ->
            {
                for (ComparisonProcessHandle handle : handles)
                {
                    try
                    {
                        manager.stop(handle);
                    }
                    catch (RuntimeException e)
                    {
                    }
                }
                return Status.OK_STATUS;
            }).schedule();
        }

        private void fail(String message, Throwable error)
        {
            if (error == null)
                Global.tempLog(LOG, message);
            else
                Global.tempLogException(LOG, message, error);
            if (disposed)
                return;
            if (suspendedTree != null)
            {
                try
                {
                    restoreOverlayTree();
                }
                catch (RuntimeException restoreError)
                {
                }
            }
            updating = false;
            updateControls();
            ToastNotification.show(TITLE, message, 5000);
        }

        private record ChangedFile(IProject project, String path, String fqn)
        {
            String displayName()
            {
                if (fqn == null)
                    return path;
                String[] parts = fqn.split("\\.", -1); //$NON-NLS-1$
                // Чередуются типы и имена. Последний сегмент может быть типом модуля без собственного имени.
                for (int i = 0; i < parts.length; i += 2)
                    parts[i] = MdTypeMapping.ru(parts[i]);
                return String.join(".", parts); //$NON-NLS-1$
            }
        }

        /** Область с отдельным ключом в EDT. Состав объектов и исключения берутся из исходной области. */
        private static final class RefreshScope extends ComparisonScope
        {
            private final ComparisonScope scope;

            RefreshScope(ComparisonScope original)
            {
                super(List.of(UUID.randomUUID().toString()), List.of());
                scope = new ComparisonScope(original.getInputScope(ComparisonSide.MAIN),
                    original.getInputScope(ComparisonSide.OTHER), original.getInputScope(ComparisonSide.COMMON_ANCESTOR),
                    original.getExclusions(), original.isLockRemovableObjects());
                for (ComparisonSide side : ComparisonSide.values())
                    for (String fqn : original.getExtendedScope(side))
                        scope.extendScope(fqn, side);
            }

            @Override public List<String> getScope(ComparisonSide side) { return scope.getScope(side); }
            @Override public List<String> getInputScope(ComparisonSide side) { return scope.getInputScope(side); }
            @Override public List<String> getExtendedScope(ComparisonSide side) { return scope.getExtendedScope(side); }
            @Override public Set<String> getExclusions() { return scope.getExclusions(); }
            @Override public boolean isLockRemovableObjects() { return scope.isLockRemovableObjects(); }
            @Override public void extendScope(String fqn, ComparisonSide side) { scope.extendScope(fqn, side); }
        }

        private record TreePosition(List<List<String>> expanded, List<String> selection, List<String> top)
        {
            static TreePosition capture(Tree tree)
            {
                List<List<String>> expanded = new ArrayList<>();
                captureExpanded(tree.getItems(), expanded);
                TreeItem[] selection = tree.getSelection();
                return new TreePosition(expanded, path(selection.length == 0 ? null : selection[0]), path(tree.getTopItem()));
            }

            private static void captureExpanded(TreeItem[] items, List<List<String>> paths)
            {
                for (TreeItem item : items)
                    if (item.getExpanded())
                    {
                        paths.add(path(item));
                        captureExpanded(item.getItems(), paths);
                    }
            }

            private static List<String> path(TreeItem item)
            {
                List<String> result = new ArrayList<>();
                for (TreeItem current = item; current != null; current = current.getParentItem())
                    result.add(key(current));
                Collections.reverse(result);
                return result;
            }

            private static String key(TreeItem item)
            {
                Object element = item.getData();
                return (element == null ? "" : element.getClass().getName()) + '\0' + item.getText(0);
            }

            void restore(CheckboxTreeViewer viewer)
            {
                Tree tree = viewer.getTree();
                for (List<String> path : expanded)
                {
                    TreeItem item = find(tree, path, false);
                    if (item != null && item.getData() != null)
                        viewer.setExpandedState(item.getData(), true);
                }
                TreeItem selected = find(tree, selection, true);
                if (selected != null && selected.getData() != null)
                    viewer.setSelection(new StructuredSelection(selected.getData()), true);
                TreeItem firstVisible = find(tree, top, true);
                if (firstVisible != null)
                    tree.setTopItem(firstVisible);
            }

            private static TreeItem find(Tree tree, List<String> path, boolean nearest)
            {
                TreeItem parent = null;
                TreeItem[] items = tree.getItems();
                for (String segment : path)
                {
                    TreeItem found = null;
                    for (TreeItem item : items)
                        if (segment.equals(key(item)))
                        {
                            if (found != null)
                                return nearest ? parent : null;
                            found = item;
                        }
                    if (found == null)
                        return nearest ? parent : null;
                    parent = found;
                    items = parent.getItems();
                }
                return parent;
            }
        }
    }

    // ---- Получение Tree из редактора ----

    private Tree getCompareTree(IEditorPart editor)
    {
        Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
        if (!(view instanceof DtComparisonView)) return null;
        Object treeControl = ((DtComparisonView) view).getTreeControl();
        if (treeControl == null) return null;
        Object viewer = Global.call(treeControl, "getTreeViewer"); //$NON-NLS-1$
        if (viewer == null) return null;
        Object widget = Global.call(viewer, "getTree"); //$NON-NLS-1$
        return (widget instanceof Tree) ? (Tree) widget : null;
    }

    // ---- Получение выбранного узла ----

    private MatchedObjectsComparisonNode getSelectedMatchedNode(IEditorPart editor)
    {
        Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
        if (!(view instanceof DtComparisonView)) return null;
        Object treeControl = ((DtComparisonView) view).getTreeControl();
        if (treeControl == null) return null;
        Object viewer = Global.call(treeControl, "getTreeViewer"); //$NON-NLS-1$
        if (viewer == null) return null;
        Object sel = Global.call(viewer, "getSelection"); //$NON-NLS-1$
        if (!(sel instanceof IStructuredSelection)) return null;
        Object element = ((IStructuredSelection) sel).getFirstElement();
        if (element == null) return null;
        try
        {
            Object node = Global.call(element, "retrieveComparisonNode"); //$NON-NLS-1$
            if (node instanceof MatchedObjectsComparisonNode)
                return (MatchedObjectsComparisonNode) node;
        }
        catch (Exception ignored) {}
        if (element instanceof MatchedObjectsComparisonNode)
            return (MatchedObjectsComparisonNode) element;
        return null;
    }

    /** Первый элемент штатного выделения дерева (узел под курсором), если это {@code IPartialModelNode}. */
    private Object getSelectedTreeElement(IEditorPart editor)
    {
        AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
        if (viewer == null) return null;
        Object sel = viewer.getSelection();
        if (!(sel instanceof IStructuredSelection ss)) return null;
        Object element = ss.getFirstElement();
        return element instanceof IPartialModelNode ? element : null;
    }

    /**
     * Псевдо-мультивыделение веток в дереве сравнения (штатный {@code Tree} создан
     * EDT со стилем {@code SWT.SINGLE} — сменить на {@code MULTI} после создания
     * контрола нельзя). Ctrl/Shift+клик копят набор выбранных узлов независимо от
     * штатного {@code tree.getSelection()}; подсветка — через {@code SWT.EraseItem}.
     *
     * <p>Команды «Установить/Снять пометки» ({@link #applyMark(boolean)}) поглощают
     * потомков, чей предок уже есть в наборе, и для каждого оставшегося верхнего узла
     * симулируют штатный клик по чекбоксу — прогоняют {@link CheckStateChangedEvent}
     * через уже зарегистрированные {@link ICheckStateListener} (то же поле
     * {@code checkStateListeners}, что и в {@link SubsystemFilterFix}), не дублируя
     * логику каскада {@code setMustBeMerged}.
     */
    private static final class CompareConfigMultiMarkSupport
    {
        private static final String DATA_KEY = "tormozit.compareConfigMultiMark"; //$NON-NLS-1$

        private final Tree tree;
        private final Set<IPartialModelNode> selected =
            Collections.newSetFromMap(new IdentityHashMap<>());
        private IPartialModelNode anchor;
        private Color ownedBg;
        /** Ctrl/Shift-набор расходится со штатным {@code SWT.SINGLE} — рисуем сами. */
        private boolean customHighlightActive;
        /** MouseDown уже обработал жест; {@code SWT.Selection} не должен свернуть набор. */
        private boolean mouseGesture;

        private CompareConfigMultiMarkSupport(Tree tree)
        {
            this.tree = tree;
        }

        static void install(IEditorPart editor, Tree tree)
        {
            if (tree == null || tree.isDisposed()) return;
            if (tree.getData(DATA_KEY) != null) return;

            CompareConfigMultiMarkSupport support = new CompareConfigMultiMarkSupport(tree);
            tree.setData(DATA_KEY, support);
            ThemeAwareColors.hideGridLinesInDarkTheme(tree);
            tree.addListener(SWT.MouseDown, support::onMouseDown);
            tree.addListener(SWT.MouseUp, support::onMouseUp);
            tree.addListener(SWT.Selection, support::onNativeSelection);
            tree.addListener(SWT.EraseItem, support::onEraseItem);
            tree.addListener(SWT.PaintItem, support::onPaintItem);
            tree.addDisposeListener(e ->
            {
                if (support.ownedBg != null && !support.ownedBg.isDisposed())
                    support.ownedBg.dispose();
            });
            installCopyActionOverride(editor, support);
        }

        static CompareConfigMultiMarkSupport get(Tree tree)
        {
            if (tree == null || tree.isDisposed()) return null;
            Object data = tree.getData(DATA_KEY);
            return data instanceof CompareConfigMultiMarkSupport support ? support : null;
        }

        /** Сброс псевдо-мультивыделения (например, после DnD из навигатора). */
        void clearSelectionHighlight()
        {
            selected.clear();
            anchor = null;
            customHighlightActive = false;
            if (tree != null && !tree.isDisposed())
                tree.redraw();
        }

        // ---- Ctrl+C — копирование текстов выделенных строк ----

        /**
         * Ctrl+C на дереве сравнения не долетает как {@code SWT.KeyDown} (нативный
         * Win32-акселератор Edit → Copy съедает букву раньше), а перехват через
         * {@code ICommandService.addExecutionListener} не годится: команда
         * {@code org.eclipse.ui.edit.copy} в этом редакторе ДЕЙСТВИТЕЛЬНО обрабатывается
         * штатным обработчиком EDT, который выполняется сразу после нашего {@code preExecute}
         * и перезаписывает буфер обратно на одиночное native-выделение (проверено логом).
         * Нужна подмена самого обработчика —
         * {@code IActionBars.setGlobalActionHandler(ActionFactory.COPY.getId(), ...)}
         * (эталон концепции — {@code DebugInspectorTreeEnhancement.hookGlobalCopyAction()},
         * но там модальный диалог и reflection на {@code globalActions}, здесь — обычный
         * редактор со штатным {@code IActionBars}).
         */
        private static void installCopyActionOverride(IEditorPart editor, CompareConfigMultiMarkSupport support)
        {
            if (editor == null || editor.getEditorSite() == null) return;
            IActionBars bars = editor.getEditorSite().getActionBars();
            if (bars == null) return;

            IAction original = bars.getGlobalActionHandler(ActionFactory.COPY.getId());
            IAction wrapper = new Action()
            {
                @Override
                public void run()
                {
                    Control focus = support.tree.getDisplay().getFocusControl();
                    if (focus == support.tree && !support.selected.isEmpty())
                    {
                        support.copySelectedText();
                        return;
                    }
                    if (original != null)
                        original.run();
                }
            };
            bars.setGlobalActionHandler(ActionFactory.COPY.getId(), wrapper);
            bars.updateActionBars();
        }

        /** Тексты выделенных строк в видимом порядке, через разделитель строки. */
        private void copySelectedText()
        {
            if (selected.isEmpty()) return;

            List<TreeItem> visible = new ArrayList<>();
            collectVisibleItems(tree.getItems(), visible);

            List<String> lines = new ArrayList<>();
            for (TreeItem item : visible)
            {
                if (item.getData() instanceof IPartialModelNode n && selected.contains(n))
                {
                    String text = item.getText();
                    if (text != null && !text.isBlank())
                        lines.add(text);
                }
            }
            if (lines.isEmpty()) return;

            String joined = String.join(System.lineSeparator(), lines);
            Clipboard clipboard = new Clipboard(tree.getDisplay());
            try
            {
                clipboard.setContents(new Object[] { joined }, new Transfer[] { TextTransfer.getInstance() });
            }
            finally
            {
                clipboard.dispose();
            }
        }

        Set<IPartialModelNode> getSelected()
        {
            return selected;
        }

        // ---- Ctrl/Shift+клик — накопление набора ----

        private void onMouseDown(Event e)
        {
            if (e.button != 1 && e.button != 3) return;
            TreeItem item = tree.getItem(new Point(e.x, e.y));
            if (item == null || item.isDisposed()) return;
            if (!(item.getData() instanceof IPartialModelNode node)) return;

            if (e.button == 3)
            {
                onRightMouseDown(item, node);
                return;
            }

            boolean ctrl = (e.stateMask & SWT.MOD1) != 0;
            boolean shift = (e.stateMask & SWT.SHIFT) != 0;

            if (shift && anchor != null)
            {
                mouseGesture = true;
                selectRange(anchor, node);
                customHighlightActive = true;
                tree.redraw();
            }
            else if (ctrl)
            {
                mouseGesture = true;
                if (!selected.remove(node))
                    selected.add(node);
                anchor = node;
                customHighlightActive = true;
                tree.redraw();
            }
            else
            {
                // MouseDown раньше штатной смены выделения: redraw здесь рисует
                // новую строку кастомной подсветкой, пока старая ещё native-selected.
                boolean clearExtras = customHighlightActive || selected.size() > 1;
                selected.clear();
                selected.add(node);
                anchor = node;
                customHighlightActive = false;
                if (clearExtras)
                    tree.redraw();
            }
        }

        private void onMouseUp(Event e)
        {
            mouseGesture = false;
        }

        /**
         * Стрелки/программная смена native-выделения: держим набор в синхроне,
         * иначе прежняя строка получает кастомную подсветку (уже не native, но ещё в {@code selected}).
         */
        private void onNativeSelection(Event e)
        {
            if (mouseGesture)
                return;
            TreeItem[] items = tree.getSelection();
            if (items.length != 1 || items[0] == null || items[0].isDisposed())
                return;
            if (!(items[0].getData() instanceof IPartialModelNode node))
                return;
            if (customHighlightActive && selected.contains(node))
                return;
            if (selected.size() == 1 && selected.contains(node) && !customHighlightActive)
                return;
            boolean clearExtras = customHighlightActive || selected.size() > 1;
            selected.clear();
            selected.add(node);
            anchor = node;
            customHighlightActive = false;
            if (clearExtras)
                tree.redraw();
        }

        /**
         * ПКМ: сначала сделать кликнутую строку текущей (штатный {@code Tree} на Win32
         * при правом клике только рисует рамку, но выделение не меняет — команды меню
         * работали бы над прежней строкой), и лишь затем показывается контекстное меню.
         *
         * <p>Если строка уже входит в псевдо-мультивыделение, набор сохраняется —
         * иначе ПКМ по одной из выделенных веток обнулял бы групповые команды.
         */
        private void onRightMouseDown(TreeItem item, IPartialModelNode node)
        {
            mouseGesture = true;
            if (!selected.contains(node))
            {
                selected.clear();
                selected.add(node);
                anchor = node;
                customHighlightActive = false;
            }
            tree.setSelection(item);
            Event selectionEvent = new Event();
            selectionEvent.item = item;
            tree.notifyListeners(SWT.Selection, selectionEvent);
            tree.redraw();
        }

        /** Диапазон по видимому порядку строк дерева (развёрнутые узлы). */
        private void selectRange(IPartialModelNode from, IPartialModelNode to)
        {
            List<TreeItem> visible = new ArrayList<>();
            collectVisibleItems(tree.getItems(), visible);

            int i1 = indexOfNode(visible, from);
            int i2 = indexOfNode(visible, to);
            if (i1 < 0 || i2 < 0) return;

            int lo = Math.min(i1, i2);
            int hi = Math.max(i1, i2);
            selected.clear();
            for (int i = lo; i <= hi; i++)
            {
                if (visible.get(i).getData() instanceof IPartialModelNode n)
                    selected.add(n);
            }
        }

        private static void collectVisibleItems(TreeItem[] items, List<TreeItem> out)
        {
            for (TreeItem item : items)
            {
                if (item == null || item.isDisposed()) continue;
                out.add(item);
                if (item.getExpanded())
                    collectVisibleItems(item.getItems(), out);
            }
        }

        private static int indexOfNode(List<TreeItem> items, IPartialModelNode node)
        {
            for (int i = 0; i < items.size(); i++)
                if (items.get(i).getData() == node)
                    return i;
            return -1;
        }

        // ---- Подсветка ----

        private void onEraseItem(Event e)
        {
            if (!customHighlightActive) return;
            if (!(e.item instanceof TreeItem item) || item.isDisposed()) return;
            if (!(item.getData() instanceof IPartialModelNode node) || !selected.contains(node)) return;
            // Узел под штатным native-выделением уже подсвечен системой — не мешаем.
            if (isNativelySelected(item)) return;

            Color bg = highlightBackground();
            if (bg == null) return;
            e.gc.setBackground(bg);
            e.gc.fillRectangle(e.x, e.y, e.width, e.height);
            e.detail &= ~SWT.BACKGROUND;
        }

        private boolean isNativelySelected(TreeItem item)
        {
            for (TreeItem s : tree.getSelection())
                if (s == item) return true;
            return false;
        }

        /** Тёмная тема — акцент от {@link ListSelectionThemeColors}; светлая — свой slightlyDarker. */
        private Color highlightBackground()
        {
            if (ownedBg != null && !ownedBg.isDisposed())
                return ownedBg;
            if (ListSelectionThemeColors.isDarkList(tree))
            {
                ownedBg = ListSelectionThemeColors.listSelectionBackground(tree, false);
                return ownedBg;
            }
            Color base = tree.getBackground();
            if (base == null || base.isDisposed())
                base = tree.getDisplay().getSystemColor(SWT.COLOR_LIST_BACKGROUND);
            ownedBg = slightlyDarker(base, 0.16);
            return ownedBg;
        }

        /**
         * Рамка поверх строки (система, {@code COLOR_LIST_SELECTION}) — в отличие от
         * фонового оттенка не тонет на цветных строках добавленных/удалённых объектов
         * (там текст/фон часто уже подкрашен label-провайдером сравнения).
         */
        private void onPaintItem(Event e)
        {
            if (!customHighlightActive) return;
            if (!(e.item instanceof TreeItem item) || item.isDisposed()) return;
            if (!(item.getData() instanceof IPartialModelNode node) || !selected.contains(node)) return;
            if (isNativelySelected(item)) return;

            // getBounds() без индекса — только колонка 0; растягиваем на всю ширину
            // клиентской области (в дереве сравнения несколько колонок,
            // см. CompareModuleStructureColumnHook), а не только на первую.
            Rectangle bounds = item.getBounds(0);
            if (bounds == null || bounds.isEmpty()) return;

            Color border = tree.getDisplay().getSystemColor(SWT.COLOR_LIST_SELECTION);
            e.gc.setForeground(border);
            e.gc.drawRectangle(0, bounds.y,
                Math.max(0, tree.getClientArea().width - 1), Math.max(0, bounds.height - 1));
        }

        private static Color slightlyDarker(Color base, double factor)
        {
            RGB rgb = base.getRGB();
            int r = clampChannel((int) (rgb.red * (1.0 - factor)));
            int g = clampChannel((int) (rgb.green * (1.0 - factor)));
            int b = clampChannel((int) (rgb.blue * (1.0 - factor)));
            return new Color(base.getDevice(), r, g, b);
        }

        private static int clampChannel(int value)
        {
            return Math.max(0, Math.min(255, value));
        }

        // ---- Команды «Установить/Снять пометки» ----

        /** Отбрасывает узлы, чей предок уже присутствует в наборе (поглощение). */
        private List<IPartialModelNode> absorbDescendants()
        {
            List<IPartialModelNode> top = new ArrayList<>();
            for (IPartialModelNode node : selected)
            {
                boolean hasAncestorInSet = false;
                for (IPartialModelNode p = node.getParent(); p != null; p = p.getParent())
                {
                    if (selected.contains(p))
                    {
                        hasAncestorInSet = true;
                        break;
                    }
                }
                if (!hasAncestorInSet)
                    top.add(node);
            }
            return top;
        }

        void applyMark(CheckboxTreeViewer ctv, boolean checked)
        {
            if (ctv == null) return;
            CompareConfigUndoSupport.group(ctv, () -> applyMarkGroup(ctv, checked));
        }

        private void applyMarkGroup(CheckboxTreeViewer ctv, boolean checked)
        {
            boolean notified = false;
            for (IPartialModelNode node : absorbDescendants())
            {
                if (!node.isCheckable()) continue;
                if (notified ? ComparisonRefresh.blocks(tree, node) : ComparisonRefresh.blocksMark(tree, node))
                {
                    notified = true;
                    continue;
                }
                ctv.setChecked(node, checked);
                fireCheckStateChanged(ctv, node, checked);
            }
        }

        /**
         * Прогоняет синтетическое событие через уже зарегистрированные
         * {@link ICheckStateListener} — тот же путь, что и обычный клик по чекбоксу
         * (включая штатный EDT-каскад {@code setMustBeMerged}).
         */
        private static void fireCheckStateChanged(CheckboxTreeViewer ctv, Object element, boolean checked)
        {
            Object listObj = Global.getField(ctv, "checkStateListeners"); //$NON-NLS-1$
            if (listObj == null) return;
            Object raw = Global.invoke(listObj, "getListeners"); //$NON-NLS-1$
            if (!(raw instanceof Object[] listeners)) return;

            CheckStateChangedEvent event = new CheckStateChangedEvent(ctv, element, checked);
            for (Object l : listeners)
                if (l instanceof ICheckStateListener listener)
                    listener.checkStateChanged(event);
        }
    }

    /**
     * Узел только на одной стороне (добавлен или удалён) — как окраска дерева EDT.
     * Тот же критерий, что у команды «До измененных»: такие узлы не разворачиваются.
     * {@link TreeExpander} останавливает на них Ctrl+клик и авторазворот цепочки потомков.
     */
    public static boolean isAddedOrDeletedCompareNode(Object element)
    {
        return CompareConfigExpandHandler.isAddedOrDeleted(element);
    }

    /**
     * Развернуть поддерево {@code root} командой «До измененных» — без свёртки соседних веток.
     */
    public static void expandSubtreeToChanged(IEditorPart editor, Object root)
    {
        expandSubtreeToChanged(getTreeViewerFromEditor(editor), root);
    }

    /**
     * Как {@link #expandSubtreeToChanged(IEditorPart, Object)}, когда viewer уже известен.
     */
    public static void expandSubtreeToChanged(AbstractTreeViewer viewer, Object root)
    {
        CompareConfigExpandHandler.expandSubtree(viewer, root, CompareConfigExpandMode.toBothElement);
    }

    /**
     * Открывает объект конфигурации выбранный в дереве сравнения EDT.
     *
     * Алгоритм:
     * 1. Получаем IComparisonSession из поля comparisonArtifactsList редактора
     * 2. Получаем MatchedObjectsComparisonNode из comparisonView
     * 3. Берём mainObjectId (bmId) из узла
     * 4. Получаем EObject через IActiveComparisonDataSource.getObjectById()
     * 5. Открываем через OpenHelper
     */


    /**
     * В 3-way комбо «Фильтр» нет пунктов «Показывать только присутствующие в 'X'»
     * ({@link ComparisonFilterKind#ONLY_MAIN}/{@link ComparisonFilterKind#ONLY_OTHER}
     * с {@code isApplicableForThreeWay=false}). Добавляем те же фильтры, что в 2-way,
     * через {@link FilterUtils#twoWayOnlyOnOneSide} — после блока «Показывать отличия …».
     */
    private static class ThreeWayOnlyPresentFiltersFix
    {
        private static final String FLAG = "tormozit.threeWayOnlyPresentFilters"; //$NON-NLS-1$
        /** Сравнение может идти минуты — ждём появление view/combo дольше. */
        private static final int MAX_ATTEMPTS = 480;
        private static final int RETRY_MS = 250;

        static void install(IEditorPart editor)
        {
            install(editor, 0);
        }

        private static void install(IEditorPart editor, int attempt)
        {
            if (editor == null)
                return;

            Display display = Display.getDefault();
            Runnable body = () ->
            {
                try
                {
                    if (editor.getSite() == null)
                        return;
                    Object viewObj = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
                    if (!(viewObj instanceof DtComparisonView))
                    {
                        retryOrGiveUp(editor, attempt);
                        return;
                    }
                    DtComparisonView view = (DtComparisonView) viewObj;
                    if (view.isDisposed())
                    {
                        return;
                    }
                    if (Boolean.TRUE.equals(view.getData(FLAG)))
                        return;

                    Object filtersObj = Global.getField(editor, "filters"); //$NON-NLS-1$
                    if (!(filtersObj instanceof INamedViewerFilter[]))
                    {
                        retryOrGiveUp(editor, attempt);
                        return;
                    }
                    INamedViewerFilter[] current = (INamedViewerFilter[]) filtersObj;

                    Object editorInput = Global.getField(editor, "dtComparisonEditorInput"); //$NON-NLS-1$
                    if (editorInput == null)
                    {
                        retryOrGiveUp(editor, attempt);
                        return;
                    }
                    if (!isThreeWay(editorInput))
                    {
                        view.setData(FLAG, Boolean.TRUE);
                        return;
                    }

                    String mainName = (String) Global.call(editorInput, "getMainComparisonSideName"); //$NON-NLS-1$
                    String otherName = (String) Global.call(editorInput, "getOtherComparisonSideName"); //$NON-NLS-1$
                    if (mainName == null || otherName == null)
                    {
                        return;
                    }

                    INamedViewerFilter onlyMain = (INamedViewerFilter) Global.invoke(FilterUtils.class,
                        "twoWayOnlyOnOneSide", //$NON-NLS-1$
                        ComparisonSide.MAIN, ComparisonSide.OTHER, mainName);
                    INamedViewerFilter onlyOther = (INamedViewerFilter) Global.invoke(FilterUtils.class,
                        "twoWayOnlyOnOneSide", //$NON-NLS-1$
                        ComparisonSide.OTHER, ComparisonSide.MAIN, otherName);
                    if (onlyMain == null || onlyOther == null)
                    {
                        return;
                    }

                    INamedViewerFilter[] patched = insertOnlyPresentFilters(current, mainName, otherName,
                        new ViewOnlyNamedFilter(onlyMain), new ViewOnlyNamedFilter(onlyOther));
                    if (patched == current)
                    {
                        view.setData(FLAG, Boolean.TRUE);
                        return;
                    }

                    ComboViewer comboViewer = findFilterComboViewer(view);
                    if (comboViewer == null)
                    {
                        retryOrGiveUp(editor, attempt);
                        return;
                    }

                    Global.setField(editor, "filters", patched); //$NON-NLS-1$

                    Object contextObj = Global.getField(view, "context"); //$NON-NLS-1$
                    if (contextObj instanceof DtComparisonViewContext)
                        Global.setFieldForce(contextObj, "filters", patched); //$NON-NLS-1$

                    INamedViewerFilter selected = view.getCurrentNamedViewerFilter();
                    comboViewer.setInput(patched);
                    if (selected != null)
                        comboViewer.setSelection(new StructuredSelection(selected), true);

                    view.setData(FLAG, Boolean.TRUE);
                }
                catch (Exception e)
                {
                    if (attempt < MAX_ATTEMPTS)
                        Display.getDefault().timerExec(RETRY_MS, () -> install(editor, attempt + 1));
                }
            };

            if (Thread.currentThread() == display.getThread())
                body.run();
            else
                display.asyncExec(body);
        }

        private static void retryOrGiveUp(IEditorPart editor, int attempt)
        {
            Display display = Display.getDefault();
            if (attempt < MAX_ATTEMPTS)
                display.timerExec(RETRY_MS, () -> install(editor, attempt + 1));
        }

        /**
         * Выбор пункта комбо «Фильтр» не только отбирает дерево: {@code PartialModelController
         * .changeComparisonViewerFilter} отдаёт {@code convertToComparisonTreeFilter()} в сессию
         * через {@code addComparisonTreeFilter} — это сужает область сравнения, из которой
         * работает объединение. Двусторонний фильтр, добавленный нами в трёхстороннее сравнение,
         * в таком качестве неприменим: пометки остаются в модели ({@code mustBeMerged=true} в BM),
         * но «Объединить» по ним ничего не делает.
         *
         * <p>Обёртка оставляет отбор дерева двусторонним (как и просили), а в сессию отдаёт
         * {@link IComparisonTreeFilter#ALL} — сравнение не сужается, объединение работает.
         */
        private static final class ViewOnlyNamedFilter implements INamedViewerFilter
        {
            private final INamedViewerFilter delegate;

            ViewOnlyNamedFilter(INamedViewerFilter delegate)
            {
                this.delegate = delegate;
            }

            @Override
            public String getName()
            {
                return delegate.getName();
            }

            @Override
            public ViewerFilter getViewerFilter()
            {
                return delegate.getViewerFilter();
            }

            @Override
            public IComparisonTreeFilter convertToComparisonTreeFilter()
            {
                return IComparisonTreeFilter.ALL;
            }
        }

        private static boolean isThreeWay(Object editorInput)
        {
            Object descriptorsObj = Global.call(editorInput, "getDescriptors"); //$NON-NLS-1$
            if (!(descriptorsObj instanceof List<?>))
                return false;
            for (Object descriptor : (List<?>) descriptorsObj)
            {
                if (!(descriptor instanceof LightweightCompareMergeProcessDescriptor))
                    continue;
                LightweightComparisonProcessHandle handle =
                    ((LightweightCompareMergeProcessDescriptor) descriptor).getHandle();
                if (handle != null && handle.isThreeWay())
                    return true;
            }
            return false;
        }

        /**
         * Вставляет два фильтра сразу после {@link ComparisonFilterKind#OTHER_TO_ANCESTOR}.
         * Если точка вставки не найдена или фильтры уже есть — возвращает исходный массив.
         */
        private static INamedViewerFilter[] insertOnlyPresentFilters(INamedViewerFilter[] current,
                String mainName, String otherName,
                INamedViewerFilter onlyMain, INamedViewerFilter onlyOther)
        {
            if (current == null || current.length == 0)
                return current;

            String onlyMainName = onlyMain.getName();
            String onlyOtherName = onlyOther.getName();
            for (INamedViewerFilter f : current)
            {
                if (f == null)
                    continue;
                String name = f.getName();
                if (onlyMainName.equals(name) || onlyOtherName.equals(name))
                    return current;
            }

            Map<ComparisonFilterKind, INamedViewerFilter> threeWay =
                FilterUtils.getThreeWayFilters(mainName, otherName);
            INamedViewerFilter otherToAncestor = threeWay.get(ComparisonFilterKind.OTHER_TO_ANCESTOR);
            String markerName = otherToAncestor != null ? otherToAncestor.getName() : null;
            if (markerName == null)
                return current;

            int insertAfter = -1;
            for (int i = 0; i < current.length; i++)
            {
                if (current[i] != null && markerName.equals(current[i].getName()))
                {
                    insertAfter = i;
                    break;
                }
            }
            if (insertAfter < 0)
                return current;

            INamedViewerFilter[] patched = new INamedViewerFilter[current.length + 2];
            System.arraycopy(current, 0, patched, 0, insertAfter + 1);
            patched[insertAfter + 1] = onlyMain;
            patched[insertAfter + 2] = onlyOther;
            System.arraycopy(current, insertAfter + 1, patched, insertAfter + 3,
                current.length - insertAfter - 1);
            return patched;
        }

        private static ComboViewer findFilterComboViewer(DtComparisonView view)
        {
            Object filterControlObj = Global.getField(view, "filterControl"); //$NON-NLS-1$
            if (!(filterControlObj instanceof Composite))
                return null;
            Composite filterControl = (Composite) filterControlObj;
            if (filterControl.isDisposed())
                return null;
            Combo combo = findCombo(filterControl);
            if (combo == null || combo.isDisposed())
                return null;
            return resolveComboViewer(combo);
        }

        private static String describeFilterControl(DtComparisonView view)
        {
            try
            {
                Object filterControlObj = Global.getField(view, "filterControl"); //$NON-NLS-1$
                if (!(filterControlObj instanceof Composite))
                    return "filterControl=" + (filterControlObj == null ? "null" : filterControlObj.getClass().getName()); //$NON-NLS-1$ //$NON-NLS-2$
                Composite filterControl = (Composite) filterControlObj;
                if (filterControl.isDisposed())
                    return "filterControl disposed"; //$NON-NLS-1$
                Combo combo = findCombo(filterControl);
                if (combo == null)
                    return "no Combo children=" + filterControl.getChildren().length; //$NON-NLS-1$
                Listener[] sel = combo.getListeners(SWT.Selection);
                Listener[] disp = combo.getListeners(SWT.Dispose);
                return "combo selListeners=" + sel.length //$NON-NLS-1$
                    + " disposeListeners=" + disp.length //$NON-NLS-1$
                    + " sample=" + sampleListener(sel); //$NON-NLS-1$
            }
            catch (Exception e)
            {
                return "describe error: " + e; //$NON-NLS-1$
            }
        }

        private static String sampleListener(Listener[] listeners)
        {
            if (listeners == null || listeners.length == 0)
                return "none"; //$NON-NLS-1$
            Object eventListener = Global.unwrapTypedListener(listeners[0]);
            if (eventListener == null)
                return "null-event"; //$NON-NLS-1$
            StringBuilder sb = new StringBuilder(eventListener.getClass().getName());
            Object outer = Global.getField(eventListener, "this$0"); //$NON-NLS-1$
            if (outer != null)
                sb.append(" this$0=").append(outer.getClass().getName()); //$NON-NLS-1$
            Object arg1 = Global.getField(eventListener, "arg$1"); //$NON-NLS-1$
            if (arg1 != null)
                sb.append(" arg$1=").append(arg1.getClass().getName()); //$NON-NLS-1$
            return sb.toString();
        }

        private static Combo findCombo(Composite parent)
        {
            if (parent == null || parent.isDisposed())
                return null;
            for (Control child : parent.getChildren())
            {
                if (child instanceof Combo)
                    return (Combo) child;
                if (child instanceof Composite)
                {
                    Combo nested = findCombo((Composite) child);
                    if (nested != null)
                        return nested;
                }
            }
            return null;
        }

        /**
         * JFace вешает на Combo не сам ComboViewer, а {@code OpenStrategy} /
         * lambda DisposeListener. Достаём viewer из {@code this$0}/{@code arg$1}
         * или из {@code OpenStrategy.selectionEventListeners}.
         */
        private static ComboViewer resolveComboViewer(Combo combo)
        {
            ComboViewer fromSelection = resolveFromListeners(combo.getListeners(SWT.Selection));
            if (fromSelection != null)
                return fromSelection;
            ComboViewer fromDispose = resolveFromListeners(combo.getListeners(SWT.Dispose));
            if (fromDispose != null)
                return fromDispose;
            Object data = combo.getData("org.eclipse.jface.viewers.WIDGET_DATA"); //$NON-NLS-1$
            if (data instanceof ComboViewer)
                return (ComboViewer) data;
            return null;
        }

        private static ComboViewer resolveFromListeners(Listener[] listeners)
        {
            if (listeners == null)
                return null;
            for (Listener listener : listeners)
            {
                Object eventListener = Global.unwrapTypedListener(listener);
                ComboViewer found = extractComboViewer(eventListener);
                if (found != null)
                    return found;
            }
            return null;
        }

        private static ComboViewer extractComboViewer(Object eventListener)
        {
            if (eventListener == null)
                return null;
            if (eventListener instanceof ComboViewer)
                return (ComboViewer) eventListener;

            for (String field : new String[] { "this$0", "arg$1", "arg$2", "val$viewer" }) //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
            {
                Object holder = Global.getField(eventListener, field);
                if (holder instanceof ComboViewer)
                    return (ComboViewer) holder;
                if (holder != null && holder.getClass().getName().contains("OpenStrategy")) //$NON-NLS-1$
                {
                    ComboViewer fromOpen = resolveFromOpenStrategy(holder);
                    if (fromOpen != null)
                        return fromOpen;
                }
            }

            if (eventListener.getClass().getName().contains("OpenStrategy")) //$NON-NLS-1$
                return resolveFromOpenStrategy(eventListener);

            return null;
        }

        private static ComboViewer resolveFromOpenStrategy(Object openStrategy)
        {
            Object listObj = Global.getField(openStrategy, "selectionEventListeners"); //$NON-NLS-1$
            ComboViewer fromSel = resolveFromListenerList(listObj);
            if (fromSel != null)
                return fromSel;
            Object postObj = Global.getField(openStrategy, "postSelectionEventListeners"); //$NON-NLS-1$
            return resolveFromListenerList(postObj);
        }

        private static ComboViewer resolveFromListenerList(Object listenerList)
        {
            if (listenerList == null)
                return null;
            Object[] listeners;
            try
            {
                Object got = Global.call(listenerList, "getListeners"); //$NON-NLS-1$
                if (!(got instanceof Object[]))
                    return null;
                listeners = (Object[]) got;
            }
            catch (Exception e)
            {
                return null;
            }
            for (Object sl : listeners)
            {
                if (sl instanceof ComboViewer)
                    return (ComboViewer) sl;
                Object outer = Global.getField(sl, "this$0"); //$NON-NLS-1$
                if (outer instanceof ComboViewer)
                    return (ComboViewer) outer;
                // StructuredViewer$4 → this$0 = StructuredViewer (ComboViewer)
                if (outer != null && outer.getClass().getName().contains("ComboViewer")) //$NON-NLS-1$
                    return (ComboViewer) outer;
                Object arg1 = Global.getField(sl, "arg$1"); //$NON-NLS-1$
                if (arg1 instanceof ComboViewer)
                    return (ComboViewer) arg1;
            }
            return null;
        }
    }


    /**
     * Один шаг отмены каскада пометок. Состояние читается из BM, а не из TreeItem:
     * свёрнутые и скрытые ветки также участвуют в штатном каскаде.
     *
     * <p>Проверено по compare 27.0.1.v202605050943: SetMustBeMergedExecutor
     * меняет MergeSettings, OrderRule.orderSetByUser, три карты проблем сессии
     * и HandleStore.nodesMarkedAsChangedByUser. Обратный вызов check(true)
     * не восстанавливает прежний набор дочерних пометок.
     */
    private static final class CompareConfigUndoSupport
    {
        private static final String KEY = "tormozit.compareConfigUndo"; //$NON-NLS-1$
        private static final String ACTION_ID = "tormozit.compareConfigUndo.action"; //$NON-NLS-1$
        private final IEditorPart editor;
        private final CheckboxTreeViewer viewer;
        private final Action action;
        private Operation active;
        private Operation last;
        private int pendingWrites;

        private CompareConfigUndoSupport(IEditorPart editor, CheckboxTreeViewer viewer)
        {
            this.editor = editor;
            this.viewer = viewer;
            action = new Action("Отменить последнее действие", PlatformUI.getWorkbench()
                    .getSharedImages().getImageDescriptor(org.eclipse.ui.ISharedImages.IMG_TOOL_UNDO))
            {
                @Override
                public void run()
                {
                    undo();
                }
            };
            action.setId(ACTION_ID);
            action.setToolTipText(TooltipText.wrap(viewer.getTree(),
                    "Отменить последнее действие с пометками объединения, включая дочерние пометки"
                    + Global.pluginSignForTooltip()));
            action.setEnabled(false);
        }

        static void install(IEditorPart editor, Tree tree)
        {
            if (tree.getData(KEY) != null
                    || !(getTreeViewerFromEditor(editor) instanceof CheckboxTreeViewer viewer))
                return;
            CompareConfigUndoSupport support = new CompareConfigUndoSupport(editor, viewer);
            Object listeners = Global.getField(viewer, "checkStateListeners"); //$NON-NLS-1$
            Object raw = Global.invoke(listeners, "getListeners"); //$NON-NLS-1$
            if (!(raw instanceof Object[] existing) || existing.length == 0)
                return;
            List<ICheckStateListener> delegates = new ArrayList<>();
            for (Object listener : existing)
            {
                if (!(listener instanceof ICheckStateListener delegate))
                    return;
                delegates.add(delegate);
            }
            tree.setData(KEY, support);
            for (ICheckStateListener delegate : delegates)
                viewer.removeCheckStateListener(delegate);
            viewer.addCheckStateListener(event ->
            {
                if (ComparisonRefresh.blocksMark(tree, event.getElement()))
                {
                    if (event.getElement() instanceof IPartialModelNode node)
                        viewer.setChecked(node, node.isChecked());
                    return;
                }
                Runnable notify = () -> delegates.forEach(listener -> listener.checkStateChanged(event));
                // После установки filter-aware хука он сам записывает фактическую BM-фазу.
                if (Boolean.TRUE.equals(viewer.getData(
                        SubsystemFilterFix.CorrectionViewerFilter.CHECK_HOOK_FLAG)))
                    notify.run();
                else
                    record(viewer, event.getElement() instanceof IPartialModelNode node ? node : null, notify);
            });
            Object manager = Global.getField(editor, "toolBarManager"); //$NON-NLS-1$
            if (manager instanceof ToolBarManager toolbar)
            {
                IContributionItem[] contributions = toolbar.getItems();
                int undoIndex = contributions.length;
                for (int i = 0; i < contributions.length; i++)
                {
                    if (!(contributions[i] instanceof ActionContributionItem item))
                        continue;
                    IAction original = item.getAction();
                    String name = original.getClass().getSimpleName();
                    if (name.equals("SelectAllAction")) //$NON-NLS-1$
                        undoIndex = i;
                    if (name.equals("SelectAllAction") || name.equals("UnselectAllAction")) //$NON-NLS-1$ //$NON-NLS-2$
                        Global.setFieldForce(item, "action", new MarkAllAction(support, original)); //$NON-NLS-1$
                }
                ActionContributionItem button = new ActionContributionItem(support.action);
                button.setMode(0); // Только иконка; текст остаётся доступным в подсказке.
                toolbar.insert(undoIndex, button);
                toolbar.update(true);
            }
            tree.addDisposeListener(event ->
            {
                support.last = null;
                support.active = null;
            });
        }

        private static CompareConfigUndoSupport get(CheckboxTreeViewer viewer)
        {
            Object value = viewer.getTree().getData(KEY);
            return value instanceof CompareConfigUndoSupport support ? support : null;
        }

        static void group(CheckboxTreeViewer viewer, Runnable body)
        {
            CompareConfigUndoSupport support = get(viewer);
            if (support == null || support.active != null)
            {
                body.run();
                return;
            }
            support.active = new Operation();
            try
            {
                body.run();
            }
            finally
            {
                support.active = null;
            }
        }

        static void record(CheckboxTreeViewer viewer, Runnable body)
        {
            record(viewer, null, body);
        }

        static void record(CheckboxTreeViewer viewer, IPartialModelNode target, Runnable body)
        {
            CompareConfigUndoSupport support = get(viewer);
            if (support == null)
            {
                body.run();
                return;
            }
            group(viewer, () -> support.recordActive(target, body));
        }

        private void recordActive(IPartialModelNode target, Runnable body)
        {
            Operation operation = active;
            if (operation.recording || operation.failed)
            {
                body.run();
                return;
            }
            operation.recording = true;
            try
            {
                try
                {
                    List<SessionMarks> before = capture(target, null);
                    if (operation.before == null)
                        operation.before = before;
                    else
                        mergeBefore(operation.before, before);
                }
                catch (RuntimeException ex)
                {
                    operation.failed = true;
                    failed();
                    body.run();
                    return;
                }
                body.run();
            }
            finally
            {
                try
                {
                    if (!operation.failed && operation.before != null)
                    {
                        operation.after = capture(null, operation.before, true);
                        if (!operation.before.equals(operation.after))
                        {
                            last = operation;
                            action.setEnabled(pendingWrites == 0);
                        }
                        else if (last == operation)
                        {
                            last = null;
                            action.setEnabled(false);
                        }
                    }
                }
                catch (RuntimeException ex)
                {
                    operation.failed = true;
                    failed();
                }
                finally
                {
                    operation.recording = false;
                }
            }
        }

        private void failed()
        {
            last = null;
            action.setEnabled(false);
        }

        private static void mergeBefore(List<SessionMarks> baseline, List<SessionMarks> additional)
        {
            for (SessionMarks next : additional)
            {
                SessionMarks previous = baseline.stream()
                        .filter(state -> state.session == next.session).findFirst().orElse(null);
                if (previous == null)
                    baseline.add(next);
                else
                    next.nodes.forEach(previous.nodes::putIfAbsent);
            }
        }

        /** Неизменившаяся настройка не попадает во второй снимок и удаляется из первого. */
        private static boolean readCurrent(Map<Long, NodeMark> destination,
                Map.Entry<Long, NodeMark> previous, MergeSettings settings, boolean changesOnly)
        {
            NodeMark current = NodeMark.read(settings, previous.getValue());
            if (changesOnly && current == previous.getValue())
                return false;
            destination.put(previous.getKey(), current);
            return true;
        }

        /** Передаёт группу в уже существующую async-фазу каскада, без таймеров. */
        static Runnable deferred(CheckboxTreeViewer viewer, IPartialModelNode target, Runnable body)
        {
            CompareConfigUndoSupport support = get(viewer);
            Operation operation = support == null || support.active == null
                    ? new Operation() : support.active;
            if (support != null)
            {
                support.pendingWrites++;
                support.action.setEnabled(false);
            }
            return () ->
            {
                if (viewer.getTree().isDisposed())
                    return;
                if (support == null)
                {
                    body.run();
                    return;
                }
                Operation previous = support.active;
                support.active = operation;
                try
                {
                    support.recordActive(target, body);
                }
                finally
                {
                    support.active = previous;
                    support.pendingWrites--;
                    support.action.setEnabled(support.pendingWrites == 0 && support.last != null);
                }
            };
        }

        private List<SessionMarks> capture(IPartialModelNode target, List<SessionMarks> template)
        {
            return capture(target, template, false);
        }

        private List<SessionMarks> capture(IPartialModelNode target, List<SessionMarks> template,
                boolean changesOnly)
        {
            List<SessionMarks> result = new ArrayList<>();
            Object value = Global.getField(editor, "comparisonArtifactsList"); //$NON-NLS-1$
            if (!(value instanceof List<?> artifacts))
                throw new IllegalStateException("Comparison artifacts unavailable"); //$NON-NLS-1$
            for (Object artifact : artifacts)
            {
                Object model = Global.getField(artifact, "partialModel"); //$NON-NLS-1$
                if (!(model instanceof IPartialModel partialModel))
                    continue;
                IComparisonSession session = partialModel.getRoot().getComparisonSession();
                if (session == null || !ComparisonUtils.isComparisonModelEditable(session.getStatus()))
                    continue;
                if (target != null && target.getComparisonSession() != null
                        && target.getComparisonSession() != session)
                    continue;
                SessionMarks scope = template == null ? null : template.stream()
                        .filter(state -> state.session == session).findFirst().orElse(null);
                if (template != null && scope == null)
                    continue;
                // Тот же обход partial model, что у «Найти нижние настраиваемые».
                // Content provider может материализовать узлы в своей транзакции,
                // поэтому обход выполняется до открытия нашей readonly-транзакции.
                List<IPartialModelNode> candidates = new ArrayList<>();
                if (scope == null)
                {
                    if (!(viewer.getContentProvider() instanceof ITreeContentProvider provider))
                        throw new IllegalStateException("Comparison tree content provider unavailable"); //$NON-NLS-1$
                    IPartialModelNode root = target != null && target.getComparisonSession() == session
                            ? target : partialModel.getRoot();
                    CompareConfigLowestCheckableFinder.walkCheckable(root, provider, viewer,
                            null, candidates::add, false);
                }
                result.add(session.runComparisonTreeReadonlyTask(new AbstractBmTask<SessionMarks>(
                        "Comfort: capture merge marks") //$NON-NLS-1$
                {
                    @Override
                    public SessionMarks execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        // Ключ — id самого MergeSettings: повторное чтение не загружает
                        // ComparisonNode и не разрешает его ссылку на настройки.
                        Map<Long, NodeMark> nodes = scope == null || changesOnly ? new HashMap<>()
                                : new HashMap<>((int) Math.min(Integer.MAX_VALUE, scope.nodes.size() * 4L / 3 + 1));
                        Deque<ComparisonNode> pending = new ArrayDeque<>();
                        if (scope != null)
                        {
                            Iterator<Map.Entry<Long, NodeMark>> entries = scope.nodes.entrySet().iterator();
                            while (entries.hasNext())
                            {
                                Map.Entry<Long, NodeMark> entry = entries.next();
                                long id = entry.getKey();
                                if (!(transaction.getObjectById(id) instanceof MergeSettings settings))
                                    throw new IllegalStateException("Comparison settings disappeared: " + id); //$NON-NLS-1$
                                if (!readCurrent(nodes, entry, settings, changesOnly))
                                    entries.remove();
                            }
                        }
                        else
                        {
                            Set<Long> capturedAncestors = new HashSet<>();
                            for (IPartialModelNode candidate : candidates)
                            {
                                if (candidate.getNodeId() == -1L)
                                    continue; // Виртуальная папка: её реальные дети уже в candidates.
                                ComparisonNode node = session.getNode(candidate.getNodeId());
                                if (node == null)
                                    throw new IllegalStateException("Comparison candidate disappeared"); //$NON-NLS-1$
                                // SetMustBeMergedExecutor пишет потомков с oneSideParent
                                // даже при canBeMerged=false. У составного свойства также
                                // сохраняем внутреннюю модель целиком (например, секции модуля).
                                // Коллекции сюда не относятся: их доступные элементы уже в candidates.
                                if (node.bmGetId() != session.getRootNode().bmGetId()
                                        && node.hasChildren() && (node.isOneSideParent()
                                        || node instanceof FeatureComparisonNode
                                                && !(node instanceof FeatureCollectionComparisonNode)
                                        || node instanceof TopComparisonNode top && top.isOneSideNode()
                                        || node instanceof CollectionElementComparisonNode element
                                                && (element.getMainObjectId() == null || element.getOtherObjectId() == null)))
                                    pending.add(node);
                                for (ComparisonNode parent = node; parent != null;
                                        parent = parent.getParent())
                                {
                                    if (!capturedAncestors.add(parent.bmGetId()))
                                        break;
                                    MergeSettings settings = parent.getMergeSettings();
                                    if (settings != null)
                                        nodes.put(settings.bmGetId(), NodeMark.read(settings));
                                }
                            }
                        }
                        Set<Long> visited = new HashSet<>();
                        while (!pending.isEmpty())
                        {
                            ComparisonNode node = pending.pop();
                            if (!visited.add(node.bmGetId()))
                                continue;
                            MergeSettings settings = node.getMergeSettings();
                            if (settings != null)
                                nodes.put(settings.bmGetId(), NodeMark.read(settings));
                            // getChildren() создаёт промежуточный объединённый список на каждом узле.
                            pending.addAll(node.getContainmentChildren());
                            pending.addAll(node.getTopChildren());
                        }
                        return new SessionMarks(session, partialModel, nodes,
                                copyMap(session, "nodesWithPotentialMergeProblems"), //$NON-NLS-1$
                                copyMap(session, "mergeValidationProblems"), //$NON-NLS-1$
                                copyMap(session, "externalMergeToolProblems"), //$NON-NLS-1$
                                copyMarkedNodes(session));
                    }
                }));
            }
            return result;
        }

        @SuppressWarnings("unchecked")
        private static Map<Object, Object> map(Object owner, String field)
        {
            Object value = Global.getField(owner, field);
            if (!(value instanceof Map<?, ?>))
                throw new IllegalStateException("Missing comparison map: " + field); //$NON-NLS-1$
            return (Map<Object, Object>) value;
        }

        private static Map<Object, Object> copyMap(Object owner, String field)
        {
            Map<Object, Object> copy = new HashMap<>();
            map(owner, field).forEach((key, value) -> copy.put(key,
                    value instanceof Set<?> set ? new HashSet<>(set)
                    : value instanceof List<?> list ? new ArrayList<>(list) : value));
            return copy;
        }

        @SuppressWarnings("unchecked")
        private static Set<Long> markedNodes(IComparisonSession session)
        {
            Object store = Global.getField(session, "comparisonProcessStore"); //$NON-NLS-1$
            Object handleStore = Global.invoke(store, "getHandleStore", session.getHandle()); //$NON-NLS-1$
            Object nodes = Global.getField(handleStore, "nodesMarkedAsChangedByUser"); //$NON-NLS-1$
            if (!(nodes instanceof Set<?>))
                throw new IllegalStateException("Comparison changed-node set unavailable"); //$NON-NLS-1$
            return (Set<Long>) nodes;
        }

        private static Set<Long> copyMarkedNodes(IComparisonSession session)
        {
            Object store = Global.getField(session, "comparisonProcessStore"); //$NON-NLS-1$
            synchronized (Global.getField(store, "lock")) //$NON-NLS-1$
            {
                return new LinkedHashSet<>(markedNodes(session));
            }
        }

        private void undo()
        {
            if (ComparisonRefresh.blocksMark(viewer.getTree(), null))
                return;
            try
            {
                undoLast();
            }
            catch (RuntimeException ex)
            {
                failed();
                ToastNotification.show("Отмена пометок", "Не удалось восстановить пометки: " + ex.getMessage());
            }
        }

        private void undoLast()
        {
            Operation operation = last;
            if (operation == null)
                return;
            // Другие изменения настроек или повторное сравнение не должны быть затёрты.
            if (!operation.after.equals(capture(null, operation.after)))
            {
                last = null;
                action.setEnabled(false);
                ToastNotification.show("Отмена пометок", "Настройки объединения уже изменились. Отмена недоступна.");
                return;
            }
            for (SessionMarks state : operation.before)
                state.restore();
            last = null;
            action.setEnabled(false);
            for (SessionMarks state : operation.before)
            {
                Object controller = Global.getField(editor, "partialModelController"); //$NON-NLS-1$
                if (controller instanceof PartialModelController partialController)
                    state.session.runComparisonTreeReadonlyTask(new AbstractBmTask<Void>(
                            "Comfort: refresh restored merge marks") //$NON-NLS-1$
                    {
                        @Override
                        public Void execute(IBmTransaction transaction, IProgressMonitor monitor)
                        {
                            partialController.refreshNodeWithChildren(state.model,
                                    state.model.getRoot(), state.session);
                            return null;
                        }
                    });
            }
            Object correction = viewer.getData(SubsystemFilterFix.CORRECTION_DATA_KEY);
            if (correction instanceof SubsystemFilterFix.CorrectionViewerFilter filter)
            {
                filter.clearAggregateUiCache();
                filter.syncCheckHooksToFilterState(viewer);
            }
            viewer.refresh();
        }

        private static final class Operation
        {
            private List<SessionMarks> before;
            private List<SessionMarks> after;
            private boolean recording;
            private boolean failed;
        }

        /** Скалярные значения и упорядоченный список правил без объектов списков/массивов на узел. */
        private record NodeMark(int flags, long availableRules)
        {
            private static final int MUST = 1;
            private static final int CAN = 2;
            private static final int EXCLUDED = 4;
            private static final int USER_RULE = 8;
            private static final int HAS_ORDER = 16;
            private static final int USER_ORDER = 32;
            private static final int RULE_SHIFT = 6;
            private static final MergeRule[] RULES = MergeRule.values();

            static NodeMark read(MergeSettings settings)
            {
                return read(settings, null);
            }

            static NodeMark read(MergeSettings settings, NodeMark previous)
            {
                int flags = (settings.isMustBeMerged() ? MUST : 0)
                        | (settings.isCanBeMerged() ? CAN : 0)
                        | (settings.isHaveChildrenExcludedFromMerge() ? EXCLUDED : 0)
                        | (settings.isMergeRuleSetByUser() ? USER_RULE : 0);
                MergeRule rule = settings.getMergeRule();
                flags |= (rule == null ? 0 : rule.ordinal() + 1) << RULE_SHIFT;
                var order = settings.getOrderRule();
                if (order != null)
                    flags |= HAS_ORDER | (order.isOrderSetByUser() ? USER_ORDER : 0);
                long available = encodeRules(settings.getAvailableMergeRules());
                return previous != null && previous.flags == flags && previous.availableRules == available
                        ? previous : new NodeMark(flags, available);
            }

            private static long encodeRules(List<MergeRule> rules)
            {
                // В проверенном API шесть уникальных правил. Ограничение проверяется,
                // чтобы новая версия EDT не привела к тихой потере разрядов.
                if (RULES.length > 15 || rules.size() > 15)
                    throw new IllegalStateException("Too many merge rules for snapshot encoding"); //$NON-NLS-1$
                long encoded = 0L;
                for (int index = rules.size() - 1; index >= 0; index--)
                    encoded = (encoded << 4) | (rules.get(index).ordinal() + 1);
                return encoded;
            }

            void restore(MergeSettings settings)
            {
                settings.setMustBeMerged((flags & MUST) != 0);
                settings.setCanBeMerged((flags & CAN) != 0);
                settings.setHaveChildrenExcludedFromMerge((flags & EXCLUDED) != 0);
                int rule = flags >>> RULE_SHIFT;
                settings.setMergeRule(rule == 0 ? null : RULES[rule - 1]);
                settings.setMergeRuleSetByUser((flags & USER_RULE) != 0);
                List<MergeRule> rules = settings.getAvailableMergeRules();
                if (encodeRules(rules) != availableRules)
                {
                    rules.clear();
                    for (long encoded = availableRules; encoded != 0; encoded >>>= 4)
                        rules.add(RULES[(int) (encoded & 15) - 1]);
                }
                if ((flags & HAS_ORDER) != 0)
                    settings.getOrderRule().setOrderSetByUser((flags & USER_ORDER) != 0);
            }
        }

        private record SessionMarks(IComparisonSession session, IPartialModel model,
                Map<Long, NodeMark> nodes, Map<Object, Object> potentialProblems,
                Map<Object, Object> validationProblems, Map<Object, Object> externalProblems,
                Set<Long> marked)
        {
            void restore()
            {
                Object manager = Global.getField(session, "comparisonManager"); //$NON-NLS-1$
                Object restored = Global.invoke(manager, "runComparisonTreeBmModelTask", session, //$NON-NLS-1$
                        new AbstractBmTask<Boolean>("Comfort: undo merge marks") //$NON-NLS-1$
                {
                    @Override
                    public Boolean execute(IBmTransaction transaction, IProgressMonitor monitor)
                    {
                        nodes.forEach((id, mark) ->
                        {
                            MergeSettings settings = (MergeSettings) transaction.getObjectById(id);
                            if (mark != NodeMark.read(settings, mark))
                                mark.restore(settings);
                        });
                        return Boolean.TRUE;
                    }
                });
                if (!Boolean.TRUE.equals(restored))
                    throw new IllegalStateException("Cannot restore comparison marks"); //$NON-NLS-1$
                restoreMap("nodesWithPotentialMergeProblems", potentialProblems); //$NON-NLS-1$
                restoreMap("mergeValidationProblems", validationProblems); //$NON-NLS-1$
                restoreMap("externalMergeToolProblems", externalProblems); //$NON-NLS-1$
                Object store = Global.getField(session, "comparisonProcessStore"); //$NON-NLS-1$
                synchronized (Global.getField(store, "lock")) //$NON-NLS-1$
                {
                    Set<Long> target = markedNodes(session);
                    target.clear();
                    target.addAll(marked);
                }
            }

            private void restoreMap(String field, Map<Object, Object> values)
            {
                Map<Object, Object> target = map(session, field);
                target.clear();
                target.putAll(values);
            }
        }

        private static final class MarkAllAction extends Action
        {
            private final CompareConfigUndoSupport support;
            private final IAction original;

            MarkAllAction(CompareConfigUndoSupport support, IAction original)
            {
                super(original.getText(), original.getStyle());
                this.support = support;
                this.original = original;
                setId(original.getId());
                setImageDescriptor(original.getImageDescriptor());
                setDisabledImageDescriptor(original.getDisabledImageDescriptor());
                setHoverImageDescriptor(original.getHoverImageDescriptor());
                setActionDefinitionId(original.getActionDefinitionId());
                setAccelerator(original.getAccelerator());
                setToolTipText(TooltipText.wrap(support.viewer.getTree(), original.getToolTipText()));
                setEnabled(original.isEnabled());
                org.eclipse.jface.util.IPropertyChangeListener listener = event ->
                {
                    if (IAction.ENABLED.equals(event.getProperty()))
                        setEnabled(original.isEnabled());
                };
                original.addPropertyChangeListener(listener);
                support.viewer.getTree().addDisposeListener(event -> original.removePropertyChangeListener(listener));
            }

            @Override
            public void run()
            {
                if (!ComparisonRefresh.blocksMark(support.viewer.getTree(), null))
                    record(support.viewer, original::run);
            }
        }
    }

    /**
     * Коррекция EDT-фильтра по подсистемам: односторонние не-{@link SymlinkComparisonNode}
     * узлы EDT пропускает ({@code checkNodeIsSelectedForSide} → true). Добавляем свой
     * {@link ViewerFilter}, используя те же trie через {@code ViewerFilterBySubsystems}.
     *
     * <p>Свойства объектов ({@link FeatureComparisonNode}, в т.ч. внешние модули) не трогаем —
     * их видимость определяется родителем-объектом.
     *
     * <p>Не ждём появления EDT-{@code ViewerFilter} в {@code viewer.getFilters()} —
     * берём {@code editor.filterBySubsystems} (создаётся в {@code createFilterBySubsystems})
     * и ставим коррекцию, когда готов tree viewer ({@code createComparisonViewIfNecessary}).
     */
    private static class SubsystemFilterFix
    {
        private static final String FILTER_FLAG = "tormozit.subsystemFilterFix"; //$NON-NLS-1$
        private static final String CORRECTION_DATA_KEY = "tormozit.correctionViewerFilter"; //$NON-NLS-1$
        private static final String FILTER_AWARE_CHECKBOX_FLAG = "tormozit.filterAwareChecksCheckbox"; //$NON-NLS-1$
        private static final int MAX_ATTEMPTS = 60;
        /** Без viewer и namedFilter — editor не поднимается; не крутить полные 60. */
        private static final int MAX_STUCK_ATTEMPTS = 12;
        private static final int RETRY_MS = 250;

        static void install(IEditorPart editor)
        {
            install(editor, 0);
        }

        private static boolean isEditorGone(IEditorPart editor)
        {
            if (editor == null)
                return true;
            try
            {
                return editor.getSite() == null;
            }
            catch (Exception ex)
            {
                return true;
            }
        }

        private static void install(IEditorPart editor, int attempt)
        {
            if (isEditorGone(editor))
                return;

            Display display = Display.getDefault();
            Runnable body = () ->
            {
                if (isEditorGone(editor))
                    return;

                // Флажок у combo «Фильтр» — независимо от «Улучшать списки».
                installFilterAwareChecksCheckbox(editor, attempt);

                if (!ComfortSettings.isReplaceListFiltersEnabled())
                {
                    return;
                }

                AbstractTreeViewer viewer = resolveTreeViewer(editor);
                Object namedFilter = Global.getField(editor, "filterBySubsystems"); //$NON-NLS-1$

                if (viewer != null && Boolean.TRUE.equals(viewer.getData(FILTER_FLAG)))
                    return;

                if (viewer == null || namedFilter == null)
                {
                    boolean stuck = viewer == null && namedFilter == null;
                    int limit = stuck ? MAX_STUCK_ATTEMPTS : MAX_ATTEMPTS;
                    if (attempt < limit && !isEditorGone(editor))
                        display.timerExec(RETRY_MS, () -> install(editor, attempt + 1));
                    else
                    return;
                }

                try
                {
                    Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
                    Object treeControl = view instanceof DtComparisonView
                            ? ((DtComparisonView) view).getTreeControl()
                            : null;
                    CorrectionViewerFilter correction = new CorrectionViewerFilter(namedFilter);
                    viewer.addFilter(correction);
                    viewer.setData(CORRECTION_DATA_KEY, correction);
                    if (viewer instanceof CheckboxTreeViewer ctv && treeControl != null
                            && isFilterAwareChecksEnabled(editor))
                        correction.installCheckHooks(ctv, editor);
                    viewer.setData(FILTER_FLAG, Boolean.TRUE);
                }
                catch (Exception e)
                {
                }
            };

            if (Thread.currentThread() == display.getThread())
                body.run();
            else
                display.asyncExec(body);
        }

        private static final String FILTER_AWARE_CHECKBOX_LABEL =
            "Каскадный пересчет пометок с учетом фильтра (экспериментально)"; //$NON-NLS-1$
        private static final String FILTER_AWARE_CHECKBOX_TOOLTIP =
            "При включении каскадная установка и снятие пометок учитывают отбор по подсистемам "
                + "и фильтр «Показывать…». При выключении следующие действия выполняются по правилам EDT. "
                + "Выставленные пометки сохраняются."; //$NON-NLS-1$
        private static final String CHECK_CASCADE_LOG = "compare-check-cascade"; //$NON-NLS-1$

        /**
         * Временно: состояние флажка «Каскадный пересчёт…» — только на время жизни
         * окна сравнения (не переживает ни закрытие окна, ни сеанс EDT), т.к.
         * поведение флажка нестабильное. Каждое новое окно открывается со снятым
         * флажком. Убрать вместе с этим комментарием, когда поведение станет
         * стабильным и понадобится персистентность.
         */
        private static final Map<IEditorPart, Boolean> FILTER_AWARE_CHECKS_STATE =
            new IdentityHashMap<>();

        private static boolean isFilterAwareChecksEnabled(IEditorPart editor)
        {
            return Boolean.TRUE.equals(FILTER_AWARE_CHECKS_STATE.get(editor));
        }

        private static void setFilterAwareChecksEnabled(IEditorPart editor, boolean enabled)
        {
            FILTER_AWARE_CHECKS_STATE.put(editor, enabled);
        }

        /**
         * Checkbox справа от combo «Фильтр» в {@code DtComparisonView.filterControl}.
         * Состояние — {@link #FILTER_AWARE_CHECKS_STATE}, только на время жизни окна.
         */
        private static void installFilterAwareChecksCheckbox(IEditorPart editor, int attempt)
        {
            if (isEditorGone(editor))
                return;
            Object viewObj = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
            if (!(viewObj instanceof DtComparisonView dcv) || dcv.isDisposed())
            {
                if (attempt < MAX_STUCK_ATTEMPTS && !isEditorGone(editor))
                    Display.getDefault().timerExec(RETRY_MS,
                            () -> installFilterAwareChecksCheckbox(editor, attempt + 1));
                return;
            }
            Object filterControlObj = Global.getField(dcv, "filterControl"); //$NON-NLS-1$
            if (!(filterControlObj instanceof Composite filterControl) || filterControl.isDisposed())
            {
                if (attempt < MAX_ATTEMPTS && !isEditorGone(editor))
                    Display.getDefault().timerExec(RETRY_MS,
                            () -> installFilterAwareChecksCheckbox(editor, attempt + 1));
                return;
            }
            if (Boolean.TRUE.equals(filterControl.getData(FILTER_AWARE_CHECKBOX_FLAG)))
                return;

            Combo combo = ThreeWayOnlyPresentFiltersFix.findCombo(filterControl);
            if (combo == null || combo.isDisposed())
            {
                if (attempt < MAX_ATTEMPTS && !isEditorGone(editor))
                    Display.getDefault().timerExec(RETRY_MS,
                            () -> installFilterAwareChecksCheckbox(editor, attempt + 1));
                return;
            }

            Composite host = combo.getParent();
            if (host == null || host.isDisposed())
                return;
            if (Boolean.TRUE.equals(host.getData(FILTER_AWARE_CHECKBOX_FLAG)))
                return;

            Button check = new Button(host, SWT.CHECK);
            check.setText(FILTER_AWARE_CHECKBOX_LABEL);
            check.setToolTipText(TooltipText.wrap(check,
                FILTER_AWARE_CHECKBOX_TOOLTIP + Global.pluginSignForTooltip()));
            check.setSelection(isFilterAwareChecksEnabled(editor));
            check.moveBelow(combo);
            host.addDisposeListener(e -> FILTER_AWARE_CHECKS_STATE.remove(editor));

            // host — RowLayout (не Grid), поэтому чтобы флажок остался в той же
            // строке, а не переносился вниз, ширину combo пересчитываем вручную
            // под доступное место при каждом изменении размеров host.
            Label label = findFirstLabel(host);
            Runnable relayout = () -> resizeFilterComboForCheckbox(host, label, combo, check);
            host.addListener(SWT.Resize, e -> relayout.run());
            relayout.run();

            Composite outer = host.getParent();
            if (outer != null && !outer.isDisposed())
                outer.layout(true, true);

            check.addListener(SWT.Selection, e ->
            {
                boolean on = check.getSelection();
                setFilterAwareChecksEnabled(editor, on);
                applyFilterAwareChecksToggle(editor, on);
            });
            host.setData(FILTER_AWARE_CHECKBOX_FLAG, Boolean.TRUE);
            filterControl.setData(FILTER_AWARE_CHECKBOX_FLAG, Boolean.TRUE);
        }

        private static Label findFirstLabel(Composite host)
        {
            for (Control child : host.getChildren())
                if (child instanceof Label label)
                    return label;
            return null;
        }

        private static final int FILTER_ROW_MIN_COMBO_WIDTH = 60;

        /** Запас, чтобы округления не выталкивали флажок за границу строки. */
        private static final int FILTER_ROW_WIDTH_SLACK = 4;

        /**
         * Win32 {@code Button(SWT.CHECK).computeSize} недооценивает ширину длинного
         * текста на несколько пикселей — без запаса хвост подписи обрезается.
         */
        private static final int FILTER_ROW_CHECK_PADDING = 12;

        /**
         * RowLayout host не умеет «прижимать» элемент вправо с ужиманием соседа,
         * поэтому ширину combo под флажок считаем сами: доступная ширина минус
         * label, минус флажок, минус собственные отступы RowLayout.
         * <p>
         * {@code wrap = false} обязателен: иначе при малейшем расхождении расчёта
         * с реальными размерами флажок переносится на вторую строку, а высота
         * host при этом не пересчитывается — флажок оказывается за границей
         * видимой области и выглядит «пропавшим». В отличие от {@code pack},
         * {@code wrap} не выравнивает элементы по общему размеру.
         */
        private static void resizeFilterComboForCheckbox(Composite host, Label label, Combo combo,
                Button check)
        {
            if (host.isDisposed() || combo.isDisposed() || check.isDisposed())
                return;
            if (!(host.getLayout() instanceof RowLayout rowLayout))
                return;
            rowLayout.wrap = false;
            int available = host.getClientArea().width;
            if (available <= 0)
                return;
            int labelWidth = label != null && !label.isDisposed()
                    ? label.computeSize(SWT.DEFAULT, SWT.DEFAULT).x : 0;
            int checkWidth = check.computeSize(SWT.DEFAULT, SWT.DEFAULT).x
                    + FILTER_ROW_CHECK_PADDING;
            int margins = rowLayout.marginLeft + rowLayout.marginRight + rowLayout.marginWidth * 2;
            int spacing = rowLayout.spacing * (label != null ? 2 : 1);
            int comboWidth = Math.max(FILTER_ROW_MIN_COMBO_WIDTH, available - labelWidth
                    - checkWidth - margins - spacing - FILTER_ROW_WIDTH_SLACK);
            if (combo.getLayoutData() instanceof RowData existing && existing.width == comboWidth)
                return;
            // Флажку задаём ту же ширину, что учли в расчёте: иначе разница между
            // computeSize и реально выданной шириной обрезает хвост подписи.
            check.setLayoutData(new RowData(checkWidth, SWT.DEFAULT));
            combo.setLayoutData(new RowData(comboWidth, SWT.DEFAULT));
            host.layout(true, true);
            // Ширина строки изменила её preferred-высоту — родителю нужен пересчёт,
            // иначе host остаётся прежней высоты и обрезает содержимое.
            Composite outer = host.getParent();
            if (outer != null && !outer.isDisposed())
                outer.layout(true, true);
        }

        private static void applyFilterAwareChecksToggle(IEditorPart editor, boolean enabled)
        {
            AbstractTreeViewer viewer = resolveTreeViewer(editor);
            if (!(viewer instanceof CheckboxTreeViewer ctv)
                    || !(ctv.getData(CORRECTION_DATA_KEY) instanceof CorrectionViewerFilter correction))
            {
                Global.tempLog(CHECK_CASCADE_LOG, "toggle enabled=" + enabled + " hook unavailable");
                return;
            }
            // После установки провайдера флажок выбирает только обработчик следующих действий.
            if (enabled)
                correction.installCheckHooks(ctv, editor);
            Global.tempLog(CHECK_CASCADE_LOG, "toggle editor=" + System.identityHashCode(editor)
                + " enabled=" + enabled + " filteredDisplay=" + correction.ourCheckStateProviderActive
                + " cachedAggregates=" + correction.aggregateCheckedUi.size());
        }

        private static AbstractTreeViewer resolveTreeViewer(IEditorPart editor)
        {
            Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
            if (!(view instanceof DtComparisonView))
                return null;
            Object treeControl = ((DtComparisonView) view).getTreeControl();
            if (treeControl == null)
                return null;
            Object viewer = Global.call(treeControl, "getTreeViewer"); //$NON-NLS-1$
            return (viewer instanceof AbstractTreeViewer) ? (AbstractTreeViewer) viewer : null;
        }

        /**
         * При отборе по подсистемам скрываем ветки вне состава подсистем:
         * «Манифест», «Настройки проекта» (symlink {@code Settings}).
         * «Конфигурация» уже прячет штатный EDT ({@code Symlink}/isTop).
         */
        private static boolean isNonSubsystemStructuralBranch(Object element)
        {
            if (element == null)
                return false;
            String simple = element.getClass().getSimpleName();
            if ("ManifestPartialModelNode".equals(simple)) //$NON-NLS-1$
                return true;
            if (!"UnsupportedObjectPartialModelNode".equals(simple)) //$NON-NLS-1$
                return false;
            if (!(element instanceof IDirectPartialModelNode node))
                return false;
            ComparisonNode cn;
            try
            {
                cn = node.retrieveComparisonNode();
            }
            catch (RuntimeException e)
            {
                return false;
            }
            if (!(cn instanceof SymlinkComparisonNode symlink))
                return false;
            String main = symlink.getMainSymlink();
            String other = symlink.getOtherSymlink();
            return "Settings".equals(main) || "Settings".equals(other); //$NON-NLS-1$ //$NON-NLS-2$
        }

        private static class CorrectionViewerFilter extends ViewerFilter
        {
            private final Object namedFilter;
            private final Object coreFilter;
            private final IQualifiedNameProvider qnProvider;
            /** Ключ режима «чёрный список» — {@code ViewerFilterBySubsystemsSettings}, тот же
             *  объект, которым владеет диалог отбора ({@link FilterBySubsystemsDialogHook}). */
            private final Object blacklistSettingsKey;
            private boolean verifiedAttached;
            /** Штатный EDT-фильтр подсистем отсоединён от дерева ради режима «чёрный список». */
            private boolean nativeSubsystemFilterDetached;

            CorrectionViewerFilter(Object namedFilter)
            {
                this.namedFilter = namedFilter;
                this.coreFilter = Global.invoke(namedFilter, "getCoreFilter"); //$NON-NLS-1$
                this.qnProvider = coreFilter == null
                        ? null
                        : (IQualifiedNameProvider) Global.getField(coreFilter, "qualifiedNameProvider"); //$NON-NLS-1$
                this.blacklistSettingsKey = Global.getField(namedFilter, "filterBySubsystemSettings"); //$NON-NLS-1$
            }

            private boolean isBlacklistMode()
            {
                return FilterBySubsystemsDialogHook.isBlacklistMode(blacklistSettingsKey);
            }

            /**
             * В режиме «чёрный список» штатный {@code ViewerFilterBySubsystems} должен быть
             * отсоединён от дерева: {@link ViewerFilter}'ы комбинируются через AND, поэтому
             * добавочный фильтр может только сильнее скрывать, но не «показать» то, что штатный
             * (белый список) уже спрятал. При выключении режима — вернуть штатный фильтр обратно.
             */
            private void syncNativeFilterAttachment(AbstractTreeViewer treeViewer, boolean blacklist)
            {
                if (blacklist == nativeSubsystemFilterDetached)
                    return;
                Object nativeFilterObj = Global.invoke(namedFilter, "getViewerFilter"); //$NON-NLS-1$
                if (!(nativeFilterObj instanceof ViewerFilter nativeViewerFilter))
                    return;
                // Флаг — до addFilter/removeFilter: они синхронно вызывают refresh() → select()
                // реентерабельно, и при устаревшем флаге это уходит в бесконечную рекурсию
                // (переполнение стека).
                nativeSubsystemFilterDetached = blacklist;
                if (blacklist)
                    treeViewer.removeFilter(nativeViewerFilter);
                else
                    treeViewer.addFilter(nativeViewerFilter);
            }


            /**
             * С активным отбором (подсистемы и/или штатный combo-фильтр): без EDT-каскада
             * по скрытым. {@code setMustBeMerged} только по видимым.
             * Корень / «Общие» / папки + кнопки «Отметить все»/снять.
             * Без отборов — прозрачный проброс в EDT.
             */
            void installCheckHooks(CheckboxTreeViewer ctv, IEditorPart editor)
            {
                if (Boolean.TRUE.equals(ctv.getData(CHECK_HOOK_FLAG)))
                    return;
                if (!isFilterAwareChecksEnabled(editor))
                {
                    return;
                }

                if (!wrapCheckStateListeners(ctv))
                {
                    return;
                }
                wrapToolbarSelectAllActions(editor, ctv);
                if (!Boolean.TRUE.equals(ctv.getData(SELECT_ALL_HOOK_FLAG)))
                    scheduleSelectAllWrap(editor, ctv, 0);
                wrapToolbarFilterActions(editor, ctv);
                if (!Boolean.TRUE.equals(ctv.getData(FILTER_ACTION_HOOK_FLAG)))
                    scheduleFilterActionWrap(editor, ctv, 0);
                installNamedFilterComboHook(editor, ctv);
                if (!Boolean.TRUE.equals(ctv.getData(NAMED_FILTER_HOOK_FLAG)))
                    scheduleNamedFilterComboHook(editor, ctv, 0);
                // CheckStateProvider — при любом скрывающем отборе (см. syncCheckHooksToFilterState).
                hookedEditor = editor;
                hookedCtv = ctv;
                // Штатный EDT на старте массово расставляет mustBeMerged — не мешаем.
                beginStartupSettle();
                syncCheckHooksToFilterState(ctv);
                ctv.setData(CHECK_HOOK_FLAG, Boolean.TRUE);
                installRootRepaintOnTreeExpand(ctv);
                scheduleStartupAggregateRepaint(ctv, 0);
            }

            private static final String ROOT_EXPAND_HOOK_FLAG = "tormozit.compareRootExpandRepaint"; //$NON-NLS-1$

            /**
             * Когда под корнем появляются/раскрываются дети — пересчитать корень
             * (иначе kids=1 empty залипает в кэше).
             */
            private void installRootRepaintOnTreeExpand(CheckboxTreeViewer ctv)
            {
                if (Boolean.TRUE.equals(ctv.getData(ROOT_EXPAND_HOOK_FLAG)))
                    return;
                ctv.addTreeListener(new ITreeViewerListener()
                {
                    @Override
                    public void treeExpanded(TreeExpansionEvent event)
                    {
                        Object el = event.getElement();
                        IPartialModelNode from = el instanceof IPartialModelNode n ? n : null;
                        scheduleAggregateRepaintSoon(ctv, from);
                    }

                    @Override
                    public void treeCollapsed(TreeExpansionEvent event)
                    {
                        // no-op
                    }
                });
                Tree tree = ctv.getTree();
                if (tree != null && !tree.isDisposed())
                {
                    // Догрузка детей без Expand (lazy) — SetData у VIRTUAL нет,
                    // слушаем Resize/Paint редко; основной догон — startup retries.
                    tree.addListener(SWT.Show, e -> scheduleAggregateRepaintSoon(ctv, null));
                }
                ctv.setData(ROOT_EXPAND_HOOK_FLAG, Boolean.TRUE);
            }

            /**
             * После Expand/Show: пересчитать агрегат раскрытого узла и предков
             * по TreeItem (не только корень — иначе «Справочники» остаётся empty
             * после раннего paint loaded→empty, Clip_854577).
             */
            private void scheduleAggregateRepaintSoon(CheckboxTreeViewer ctv, IPartialModelNode from)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                if (!hasActiveCheckFilter() || isStartupSettleActive())
                    return;
                // Задержка: после Expand дети/provider ещё не готовы (Clip_854585).
                ctv.getControl().getDisplay().timerExec(80, () ->
                {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    if (!hasActiveCheckFilter())
                        return;
                    if (from != null)
                    {
                        for (IPartialModelNode p = from; p != null; p = p.getParent())
                        {
                            if (!isFilterAwareAggregateUi(p))
                                continue;
                            aggregateCheckedUi.remove(p);
                            aggregateGrayedUi.remove(p);
                            paintAggregateFromChildren(ctv, p);
                        }
                        return;
                    }
                    for (TreeItem rootItem : ctv.getTree().getItems())
                    {
                        if (rootItem == null || rootItem.isDisposed())
                            continue;
                        Object data = rootItem.getData();
                        if (data instanceof ProjectPartialModelNode root)
                        {
                            aggregateCheckedUi.remove(root);
                            aggregateGrayedUi.remove(root);
                            paintAggregateFromChildren(ctv, root);
                        }
                    }
                });
            }


            private IEditorPart hookedEditor;
            private CheckboxTreeViewer hookedCtv;
            private ICheckStateProvider edtCheckStateProvider;
            private boolean ourCheckStateProviderActive;
            private boolean filterWasActive;
            /** До этого момента — только EDT delegates/provider, без нашего агрегата. */
            private long startupSettleUntilMs;

            private void beginStartupSettle()
            {
                startupSettleUntilMs = System.currentTimeMillis() + 2500L;
            }

            private boolean isStartupSettleActive()
            {
                return System.currentTimeMillis() < startupSettleUntilMs;
            }

            /**
             * После штатной расстановки — пересчёт видимых агрегатов (как смена
             * combo-фильтра). Много попыток: на ранних тиках у корня kids=1
             * (дерево ещё грузится) — пустой кэш залипал до клика.
             */
            private void scheduleStartupAggregateRepaint(CheckboxTreeViewer ctv, int attempt)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                int delay = attempt == 0 ? 2600 : 500;
                ctv.getControl().getDisplay().timerExec(delay, () ->
                {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    if (!hasActiveCheckFilter())
                    {
                        return;
                    }
                    clearAggregateUiCache();
                    ensureProjectRootExpanded(ctv);
                    syncRootChildTreeItemChecksFromModel(ctv);
                    boolean rootReady = paintVisibleAggregateTreeItems(ctv);
                    // Пустой корень / мало детей — EDT ещё не доставил пометки. Не
                    // останавливаемся на kids>1 + empty (см. Clip_854571).
                    if (!rootReady && attempt < 40)
                        scheduleStartupAggregateRepaint(ctv, attempt + 1);
                    else if (rootReady && attempt < 6)
                        scheduleStartupAggregateRepaint(ctv, attempt + 1);
                });
            }

            /**
             * Уже созданные TreeItem — только куда красить. Значение агрегата из
             * отфильтрованной модели ({@link #computeAggregateFromFilteredChildren}),
             * не из развёрнутости.
             */
            private boolean paintVisibleAggregateTreeItems(CheckboxTreeViewer ctv)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return false;
                Tree tree = ctv.getTree();
                if (tree == null || tree.isDisposed())
                    return false;
                ArrayList<IPartialModelNode> nodes = new ArrayList<>();
                collectAggregateNodesFromTreeItems(tree.getItems(), nodes);
                nodes.sort((a, b) -> Integer.compare(depthOf(b), depthOf(a)));
                for (IPartialModelNode node : nodes)
                    paintAggregateFromChildren(ctv, node);
                // Warning/merge overlays (UID и т.п.) — из LabelProvider, не из TreeItem.
                refreshNodeImages(ctv, nodes);
                return isProjectRootAggregateReady(ctv);
            }

            private boolean isProjectRootAggregateReady(CheckboxTreeViewer ctv)
            {
                Tree tree = ctv.getTree();
                if (tree == null || tree.isDisposed())
                    return false;
                for (TreeItem rootItem : tree.getItems())
                {
                    if (rootItem == null || rootItem.isDisposed())
                        continue;
                    Object data = rootItem.getData();
                    if (!(data instanceof ProjectPartialModelNode))
                        continue;
                    TreeItem[] kids = rootItem.getItems();
                    int kidCount = kids != null ? kids.length : 0;
                    boolean hasGray = rootItem.getGrayed()
                            || Boolean.TRUE.equals(aggregateGrayedUi.get(data));
                    boolean hasFull = (rootItem.getChecked() && !rootItem.getGrayed())
                            || (Boolean.TRUE.equals(aggregateCheckedUi.get(data))
                                    && !Boolean.TRUE.equals(aggregateGrayedUi.get(data)));
                    boolean anyChildMark = hasAnyChildMark(kids);
                    // Не ready при kids=2 (Clip_854585): дерево ещё не догрузило
                    // Справочники/Перечисления — иначе stop и папки без пометок.
                    boolean ready = hasGray && kidCount >= 8;
                    return ready;
                }
                return false;
            }

            private static boolean hasAnyChildMark(TreeItem[] kids)
            {
                if (kids == null)
                    return false;
                for (TreeItem kid : kids)
                {
                    if (kid == null || kid.isDisposed())
                        continue;
                    if (kid.getGrayed() || kid.getChecked())
                        return true;
                }
                return false;
            }


            /**
             * Подтянуть checked/grayed прямых детей корня из модели — TreeItem часто
             * ещё пустой, пока EDT не дорисовал, а isChecked уже есть.
             */
            private void syncRootChildTreeItemChecksFromModel(CheckboxTreeViewer ctv)
            {
                Tree tree = ctv.getTree();
                if (tree == null || tree.isDisposed())
                    return;
                for (TreeItem rootItem : tree.getItems())
                {
                    if (rootItem == null || rootItem.isDisposed())
                        continue;
                    if (!(rootItem.getData() instanceof ProjectPartialModelNode))
                        continue;
                    TreeItem[] kids = rootItem.getItems();
                    if (kids == null)
                        return;
                    for (TreeItem kid : kids)
                    {
                        if (kid == null || kid.isDisposed())
                            continue;
                        Object data = kid.getData();
                        if (!(data instanceof IPartialModelNode node))
                            continue;
                        boolean checked = node.isChecked();
                        boolean grayed = node.isGrayed();
                        if (!checked && !grayed)
                            continue;
                        kid.setChecked(checked);
                        kid.setGrayed(grayed);
                    }
                    return;
                }
            }

            /** Раскрыть только корень на 1 уровень. Детей второго уровня не трогаем. */
            private void ensureProjectRootExpanded(CheckboxTreeViewer ctv)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                Tree tree = ctv.getTree();
                if (tree == null || tree.isDisposed())
                    return;
                for (TreeItem rootItem : tree.getItems())
                {
                    if (rootItem == null || rootItem.isDisposed())
                        continue;
                    Object data = rootItem.getData();
                    if (!(data instanceof ProjectPartialModelNode))
                        continue;
                    TreeItem[] kids = rootItem.getItems();
                    int kidCount = kids != null ? kids.length : 0;
                    try
                    {
                        if (kidCount <= 1 || !rootItem.getExpanded())
                            ctv.expandToLevel(data, 1);
                    }
                    catch (RuntimeException ignored)
                    {
                        // expand may fail while tree is still loading
                    }
                    return;
                }
            }

            private static void collectAggregateNodesFromTreeItems(TreeItem[] items,
                    ArrayList<IPartialModelNode> out)
            {
                if (items == null)
                    return;
                for (TreeItem item : items)
                {
                    if (item == null || item.isDisposed())
                        continue;
                    Object data = item.getData();
                    if (data instanceof IPartialModelNode node
                            && isFilterAwareAggregateUi(node))
                        out.add(node);
                    collectAggregateNodesFromTreeItems(item.getItems(), out);
                }
            }

            private void scheduleSelectAllWrap(IEditorPart editor, CheckboxTreeViewer ctv, int attempt)
            {
                if (ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                ctv.getControl().getDisplay().timerExec(300, () ->
                {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    wrapToolbarSelectAllActions(editor, ctv);
                    if (!Boolean.TRUE.equals(ctv.getData(SELECT_ALL_HOOK_FLAG)) && attempt < 30)
                        scheduleSelectAllWrap(editor, ctv, attempt + 1);
                });
            }

            private void scheduleFilterActionWrap(IEditorPart editor, CheckboxTreeViewer ctv, int attempt)
            {
                if (ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                ctv.getControl().getDisplay().timerExec(300, () ->
                {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    wrapToolbarFilterActions(editor, ctv);
                    if (!Boolean.TRUE.equals(ctv.getData(FILTER_ACTION_HOOK_FLAG)) && attempt < 30)
                        scheduleFilterActionWrap(editor, ctv, attempt + 1);
                });
            }

            private void scheduleNamedFilterComboHook(IEditorPart editor, CheckboxTreeViewer ctv, int attempt)
            {
                if (ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                ctv.getControl().getDisplay().timerExec(300, () ->
                {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    installNamedFilterComboHook(editor, ctv);
                    if (!Boolean.TRUE.equals(ctv.getData(NAMED_FILTER_HOOK_FLAG)) && attempt < 30)
                        scheduleNamedFilterComboHook(editor, ctv, attempt + 1);
                });
            }

            private static final String CHECK_HOOK_FLAG = "tormozit.subsystemFilterCheckHook"; //$NON-NLS-1$
            private static final String SELECT_ALL_HOOK_FLAG = "tormozit.subsystemFilterSelectAllHook"; //$NON-NLS-1$
            private static final String FILTER_ACTION_HOOK_FLAG = "tormozit.subsystemFilterActionHook"; //$NON-NLS-1$
            private static final String NAMED_FILTER_HOOK_FLAG = "tormozit.namedFilterCheckRecalcHook"; //$NON-NLS-1$

            private boolean wrapCheckStateListeners(CheckboxTreeViewer ctv)
            {
                Object listObj = Global.getField(ctv, "checkStateListeners"); //$NON-NLS-1$
                if (listObj == null)
                    return false;
                Object raw = Global.invoke(listObj, "getListeners"); //$NON-NLS-1$
                if (!(raw instanceof Object[] existing))
                    return false;
                for (Object o : existing)
                {
                    if (o instanceof FilterAwareCheckStateListener)
                        return true;
                }
                ICheckStateListener[] originals = new ICheckStateListener[existing.length];
                for (int i = 0; i < existing.length; i++)
                {
                    if (!(existing[i] instanceof ICheckStateListener listener))
                        return false;
                    originals[i] = listener;
                }
                Global.invoke(listObj, "clear"); //$NON-NLS-1$
                Global.invoke(listObj, "add", new FilterAwareCheckStateListener(ctv, originals)); //$NON-NLS-1$
                return true;
            }

            private void wrapToolbarSelectAllActions(IEditorPart editor, CheckboxTreeViewer ctv)
            {
                if (Boolean.TRUE.equals(ctv.getData(SELECT_ALL_HOOK_FLAG)))
                    return;
                Object tbmObj = Global.getField(editor, "toolBarManager"); //$NON-NLS-1$
                if (!(tbmObj instanceof ToolBarManager tbm))
                {
                    return;
                }
                int wrapped = 0;
                for (IContributionItem item : tbm.getItems())
                {
                    if (!(item instanceof ActionContributionItem aci))
                        continue;
                    IAction action = aci.getAction();
                    if (action == null || action instanceof FilterAwareSelectAllAction)
                        continue;
                    IAction source = action instanceof CompareConfigUndoSupport.MarkAllAction undoAction
                            ? undoAction.original : action;
                    String cn = source.getClass().getName();
                    boolean selectAll = cn.contains("SelectAllAction") && !cn.contains("Unselect"); //$NON-NLS-1$ //$NON-NLS-2$
                    boolean unselect = cn.contains("UnselectAllAction"); //$NON-NLS-1$
                    if (!selectAll && !unselect)
                        continue;
                    FilterAwareSelectAllAction wrapper =
                            new FilterAwareSelectAllAction(editor, ctv, action, selectAll);
                    if (!Global.setFieldForce(aci, "action", wrapper)) //$NON-NLS-1$
                    {
                        continue;
                    }
                    wrapped++;
                }
                if (wrapped > 0)
                    tbm.update(true);
                ctv.setData(SELECT_ALL_HOOK_FLAG, Boolean.TRUE);
            }

            /**
             * После смены/сброса отбора по подсистемам — сохранить текущую строку
             * или подняться к ближайшему видимому родителю.
             */
            private void wrapToolbarFilterActions(IEditorPart editor, CheckboxTreeViewer ctv)
            {
                if (Boolean.TRUE.equals(ctv.getData(FILTER_ACTION_HOOK_FLAG)))
                    return;
                Object tbmObj = Global.getField(editor, "toolBarManager"); //$NON-NLS-1$
                if (!(tbmObj instanceof ToolBarManager tbm))
                {
                    return;
                }
                int wrapped = 0;
                for (IContributionItem item : tbm.getItems())
                {
                    if (!(item instanceof ActionContributionItem aci))
                        continue;
                    IAction action = aci.getAction();
                    if (action == null || action instanceof FilterAwareSubsystemFilterAction)
                        continue;
                    String cn = action.getClass().getName();
                    boolean apply = cn.contains("FilterBySubsystemsAction") //$NON-NLS-1$
                            && !cn.contains("DropFilter"); //$NON-NLS-1$
                    boolean drop = cn.contains("DropFilterBySubsystemsAction"); //$NON-NLS-1$
                    if (!apply && !drop)
                        continue;
                    FilterAwareSubsystemFilterAction wrapper =
                            new FilterAwareSubsystemFilterAction(editor, ctv, action, drop);
                    if (!Global.setFieldForce(aci, "action", wrapper)) //$NON-NLS-1$
                    {
                        continue;
                    }
                    wrapped++;
                }
                if (wrapped > 0)
                    tbm.update(true);
                ctv.setData(FILTER_ACTION_HOOK_FLAG, Boolean.TRUE);
            }

            private final class FilterAwareSubsystemFilterAction extends Action
            {
                private final IEditorPart editor;
                private final CheckboxTreeViewer ctv;
                private final IAction original;
                private final boolean dropAction;

                FilterAwareSubsystemFilterAction(IEditorPart editor, CheckboxTreeViewer ctv,
                        IAction original, boolean dropAction)
                {
                    super(original.getText() != null ? original.getText() : "", //$NON-NLS-1$
                            original.getStyle());
                    this.editor = editor;
                    this.ctv = ctv;
                    this.original = original;
                    this.dropAction = dropAction;
                    setImageDescriptor(original.getImageDescriptor());
                    setDisabledImageDescriptor(original.getDisabledImageDescriptor());
                    setHoverImageDescriptor(original.getHoverImageDescriptor());
                    setToolTipText(original.getToolTipText());
                    setEnabled(original.isEnabled());
                    super.setChecked(original.isChecked());
                }

                @Override
                public void run()
                {
                    if (!dropAction && ctv.getTree().getData(ComparisonRefresh.KEY) instanceof ComparisonRefresh refresh)
                        refresh.runSubsystemFilter(this::runFilter);
                    else
                        runFilter();
                }

                private void runFilter()
                {
                    Object saved = firstSelectedElement(ctv);
                    original.run();
                    if (dropAction)
                    {
                        // drop() чистит только EDT-пометки; наш «чёрный список» — отдельно.
                        FilterBySubsystemsDialogHook.clearBlacklistMode(blacklistSettingsKey);
                        syncNativeFilterAttachment(ctv, false);
                    }
                    syncApplyFilterCheckedFromEditor(editor);
                    recalculateCheckStatesAfterFilterChange(ctv);
                    restoreSelectionOrParent(ctv, saved);
                }

                @Override
                public void setChecked(boolean checked)
                {
                    super.setChecked(checked);
                    original.setChecked(checked);
                }

                void setCheckedUiOnly(boolean checked)
                {
                    super.setChecked(checked);
                }
            }

            /** Тулбар держит wrapper, EDT пишет checked в поле editor.filterBySubsystemsAction. */
            private void syncApplyFilterCheckedFromEditor(IEditorPart editor)
            {
                Object applyOrig = Global.getField(editor, "filterBySubsystemsAction"); //$NON-NLS-1$
                if (!(applyOrig instanceof IAction apply))
                    return;
                Object tbmObj = Global.getField(editor, "toolBarManager"); //$NON-NLS-1$
                if (!(tbmObj instanceof ToolBarManager tbm))
                    return;
                for (IContributionItem item : tbm.getItems())
                {
                    if (!(item instanceof ActionContributionItem aci))
                        continue;
                    IAction action = aci.getAction();
                    if (action instanceof FilterAwareSubsystemFilterAction wrapper
                            && wrapper.original == apply)
                    {
                        wrapper.setCheckedUiOnly(apply.isChecked());
                        break;
                    }
                }
                tbm.update(true);
            }

            private static Object firstSelectedElement(CheckboxTreeViewer ctv)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return null;
                ISelection sel = ctv.getSelection();
                if (!(sel instanceof IStructuredSelection ss) || ss.isEmpty())
                    return null;
                return ss.getFirstElement();
            }

            private void restoreSelectionOrParent(CheckboxTreeViewer ctv, Object element)
            {
                if (element == null || ctv == null
                        || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                Object candidate = element;
                while (candidate != null)
                {
                    ctv.setSelection(new StructuredSelection(candidate), true);
                    ISelection sel = ctv.getSelection();
                    if (sel instanceof IStructuredSelection ss
                            && !ss.isEmpty()
                            && candidate.equals(ss.getFirstElement()))
                    {
                        ctv.reveal(candidate);
                        return;
                    }
                    candidate = candidate instanceof IPartialModelNode n ? n.getParent() : null;
                }
            }

            /**
             * Слушатель combo «Фильтр» (отличия / сторона / …): после смены — пересчёт пометок.
             */
            private void installNamedFilterComboHook(IEditorPart editor, CheckboxTreeViewer ctv)
            {
                if (Boolean.TRUE.equals(ctv.getData(NAMED_FILTER_HOOK_FLAG)))
                    return;
                Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
                if (!(view instanceof DtComparisonView dcv) || dcv.isDisposed())
                    return;
                ComboViewer combo = ThreeWayOnlyPresentFiltersFix.findFilterComboViewer(dcv);
                if (combo == null)
                    return;
                combo.addSelectionChangedListener((ISelectionChangedListener) event ->
                {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    // После EDT refresh дерева
                    ctv.getControl().getDisplay().asyncExec(
                            () -> recalculateCheckStatesAfterFilterChange(ctv));
                });
                ctv.setData(NAMED_FILTER_HOOK_FLAG, Boolean.TRUE);
            }

            /**
             * После смены фильтра: только агрегаты, которым при фильтре ставили
             * «полную пометку» (кэш), плюс их предки — не всё дерево.
             */
            private void recalculateCheckStatesAfterFilterChange(CheckboxTreeViewer ctv)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                LinkedHashSet<IPartialModelNode> affected =
                        new LinkedHashSet<>(aggregateCheckedUi.keySet());
                if (affected.isEmpty())
                {
                    clearAggregateUiCache();
                    syncCheckHooksToFilterState(ctv);
                    // Как после смены combo: пересчитать уже видимые папки.
                    paintVisibleAggregateTreeItems(ctv);
                    return;
                }
                // Предки тоже могли показывать «полную» из‑за кэша / UI.
                LinkedHashSet<IPartialModelNode> withAncestors = new LinkedHashSet<>(affected);
                for (IPartialModelNode node : affected)
                {
                    for (IPartialModelNode p = node.getParent(); p != null; p = p.getParent())
                        withAncestors.add(p);
                }
                clearAggregateUiCache();
                // Подтянуть MergeSettings только в поддеревьях затронутых агрегатов.
                for (IPartialModelNode node : affected)
                    syncSubtreeCheckCacheFromMergeSettings(node);
                syncCheckHooksToFilterState(ctv);
                // Снизу вверх по глубине: сначала более глубокие узлы.
                ArrayList<IPartialModelNode> ordered = new ArrayList<>(withAncestors);
                ordered.sort((a, b) -> Integer.compare(depthOf(b), depthOf(a)));
                for (IPartialModelNode node : ordered)
                    paintAggregateFromChildren(ctv, node);
            }

            private static int depthOf(IPartialModelNode node)
            {
                int d = 0;
                for (IPartialModelNode p = node.getParent(); p != null; p = p.getParent())
                    d++;
                return d;
            }

            /**
             * Красит уже существующий TreeItem. Значение агрегата — только из
             * отфильтрованных узлов модели ({@link #computeAggregateFromFilteredChildren}),
             * развёрнутость дерева не влияет.
             */
            private void paintAggregateFromChildren(CheckboxTreeViewer ctv, IPartialModelNode node)
            {
                if (!isFilterAwareAggregateUi(node))
                    return;
                AggregateCheck agg = computeAggregateFromFilteredChildren(ctv, node);
                if (agg == null)
                    return;
                if (!agg.checked && !agg.grayed)
                {
                    // Кэш «пусто» оставляем — иначе provider пересчитает и снова
                    // подхватит own mustBeMerged контейнера.
                    putAggregateUi(node, false, false);
                    paintTreeItemCheckNoExpand(ctv, node, false, false);
                    return;
                }
                putAggregateUi(node, agg.checked, agg.grayed);
                paintTreeItemCheckNoExpand(ctv, node, agg.checked, agg.grayed);
            }

            private static final class AggregateCheck
            {
                final boolean checked;
                final boolean grayed;

                AggregateCheck(boolean checked, boolean grayed)
                {
                    this.checked = checked;
                    this.grayed = grayed;
                }
            }

            /**
             * Кэши одного каскада пометок (клик / SelectAll): дети через
             * {@link #resolveChildren} и значения агрегатов. Живёт от listener до
             * завершения async-записи BM. Дети — без обхода content provider повторно;
             * агрегаты не переживают BM-запись — {@link #commitFilteredMarksBm}
             * очищает их после записи.
             */
            private static final class CheckCascadeContext
            {
                final Map<IPartialModelNode, Collection<IPartialModelNode>> children =
                        new IdentityHashMap<>();
                final Map<IPartialModelNode, AggregateCheck> aggregates =
                        new IdentityHashMap<>();
                final Map<IPartialModelNode, Boolean> visible =
                        new IdentityHashMap<>();

                boolean hasAggregate(IPartialModelNode node)
                {
                    return aggregates.containsKey(node);
                }

                AggregateCheck aggregateOf(IPartialModelNode node)
                {
                    return aggregates.get(node);
                }

                void putAggregate(IPartialModelNode node, AggregateCheck agg)
                {
                    aggregates.put(node, agg);
                }

                void clearAggregates()
                {
                    aggregates.clear();
                }
            }

            private static final int AGGREGATE_MAX_DEPTH = 64;

            /**
             * Агрегат только по детям, видимым при активном отборе (фильтры viewer).
             * Дети — через {@link #resolveChildren} (content provider), не через TreeItem:
             * свёрнутый узел даёт тот же результат, что развёрнутый.
             */
            private AggregateCheck computeAggregateFromFilteredChildren(
                    CheckboxTreeViewer ctv, IPartialModelNode node)
            {
                return computeAggregateFromFilteredChildren(ctv, node, 0,
                        Collections.newSetFromMap(new IdentityHashMap<>()));
            }


            private AggregateCheck computeAggregateFromFilteredChildren(
                    CheckboxTreeViewer ctv, IPartialModelNode node, int depth,
                    Set<IPartialModelNode> visiting)
            {
                CheckCascadeContext ctx = activeCascadeContext();
                if (ctx != null)
                {
                    if (ctx.hasAggregate(node))
                        return ctx.aggregateOf(node);
                }
                if (node == null || depth > AGGREGATE_MAX_DEPTH || !visiting.add(node))
                    return null;
                try
                {
                    Collection<IPartialModelNode> children = ctv != null
                            ? resolveChildren(ctv, node)
                            : node.getChildren();
                    if (children == null || children.isEmpty())
                    {
                        // Нет детей в модели: checkable + видим → своя галка;
                        // иначе null (не участвует в родителе).
                        AggregateCheck noKids = aggregateWhenNoConsideredChildren(ctv, node,
                                hasActiveCheckFilter());
                        if (ctx != null)
                            ctx.putAggregate(node, noKids);
                        return noKids;
                    }
                    boolean restrictVisible = hasActiveCheckFilter();
                    boolean anyChecked = false;
                    boolean anyUnchecked = false;
                    boolean anyGrayed = false;
                    int considered = 0;
                    for (IPartialModelNode child : children)
                    {
                        // Non-checkable ⇒ поддерево без пометок — не участвует в агрегате.
                        if (!child.isCheckable())
                            continue;
                        if (restrictVisible && ctv != null
                                && !isVisibleForCheck(ctv, node, child))
                            continue;
                        boolean recurseLikeFolder = isFilterAwareAggregateUi(child)
                                || (restrictVisible && hasContainmentChildren(child));
                        if (recurseLikeFolder)
                        {
                            AggregateCheck nested = computeAggregateFromFilteredChildren(
                                    ctv, child, depth + 1, visiting);
                            // null = нет содержимого под фильтром — не mixed у родителя.
                            // (false,false) = реально снят — участвует.
                            if (nested == null)
                                continue;
                            considered++;
                            if (!nested.checked && !nested.grayed)
                            {
                                anyUnchecked = true;
                                continue;
                            }
                            if (nested.grayed)
                                anyGrayed = true;
                            if (nested.checked)
                                anyChecked = true;
                            else
                                anyUnchecked = true;
                            continue;
                        }
                        considered++;
                        if (isNodeMustBeMergedFlag(child))
                            anyChecked = true;
                        else
                            anyUnchecked = true;
                    }
                    AggregateCheck result;
                    if (considered == 0)
                    {
                        result = aggregateWhenNoConsideredChildren(ctv, node, restrictVisible);
                    }
                    else if (anyGrayed || (anyChecked && anyUnchecked))
                        result = new AggregateCheck(true, true);
                    else if (anyChecked)
                        result = new AggregateCheck(true, false);
                    else
                        result = new AggregateCheck(false, false);
                    if (ctx != null)
                        ctx.putAggregate(node, result);
                    return result;
                }
                finally
                {
                    visiting.remove(node);
                }
            }

            /**
             * Нет учтённых детей: {@code null} — не участвует в родителе (скрытая
             * пустая папка без TreeItem); иначе галка самого checkable-узла.
             * «Справочники»☑ при «Справочник1» без checkbox (kids=0) должны
             * участвовать — иначе корень□.
             * Не читать сырой TreeItem раньше кэша/модели: при каскадном снятии
             * с родителя TreeItem коллекции ещё ☑, и агрегат «воскрешал» пометку.
             */
            private AggregateCheck aggregateWhenNoConsideredChildren(CheckboxTreeViewer ctv,
                    IPartialModelNode node, boolean restrictVisible)
            {
                if (node == null || !node.isCheckable())
                    return null;
                if (restrictVisible && ctv != null)
                {
                    IPartialModelNode parent = node.getParent();
                    Object visParent = parent != null ? parent : ctv.getInput();
                    if (!isVisibleForCheck(ctv, visParent, node))
                        return null;
                }
                // «Свойства» / Configuration — галка узла в UI даже без учтённых детей.
                if (isPropertiesVirtualFolderNode(node)
                        || isConfigurationPartialModelNode(node))
                    return new AggregateCheck(isNodeMustBeMergedFlag(node), false);
                // Коллекция/папка без помечаемых детей — своя галка (collectionOwn).
                // Кэш после seedCollectionOwnMarksUi важнее сырого TreeItem:
                // иначе каскадное снятие с родителя видит ещё ☑ на коллекции.
                if (isAggregateCheckNode(node) || shouldRecurseOnly(node))
                {
                    Boolean cached = aggregateCheckedUi.get(node);
                    if (cached != null)
                    {
                        boolean g = Boolean.TRUE.equals(aggregateGrayedUi.get(node));
                        return new AggregateCheck(cached.booleanValue(), g);
                    }
                    if (ctv != null)
                    {
                        Widget w = ctv.testFindItem(node);
                        if (w instanceof TreeItem item && !item.isDisposed())
                            return new AggregateCheck(item.getChecked(), item.getGrayed());
                    }
                    if (isNodeMustBeMergedFlag(node))
                        return new AggregateCheck(true, false);
                    return null;
                }
                // MD с Формы/Реквизиты: дети могли не учться в агрегате (пустые
                // папки / non-checkable). Раньше всегда □ — из‑за этого «Документ1»
                // с Свойства+Реквизиты оставался □ при уже выставленном mustBeMerged
                // (один ребёнок «Свойства» шёл в ветку own BM и был ОК).
                Boolean cachedMd = aggregateCheckedUi.get(node);
                if (cachedMd != null)
                {
                    boolean g = Boolean.TRUE.equals(aggregateGrayedUi.get(node));
                    return new AggregateCheck(cachedMd.booleanValue(), g);
                }
                if (isNodeMustBeMergedFlag(node))
                    return new AggregateCheck(true, false);
                if (hasContainmentChildren(node) && hasNonPropertiesCheckableChild(ctv, node))
                    return new AggregateCheck(false, false);
                return new AggregateCheck(false, false);
            }

            /**
             * Без скрывающих отборов — штатный EDT CheckStateProvider.
             * С отбором (подсистемы / combo «Показывать отличия» и т.п.) — кэш агрегатов.
             */
            private void syncCheckHooksToFilterState(CheckboxTreeViewer ctv)
            {
                if (ctv == null || ctv.getControl() == null || ctv.getControl().isDisposed())
                    return;
                if (!hasActiveCheckFilter())
                {
                    if (ourCheckStateProviderActive)
                    {
                        ourCheckStateProviderActive = false;
                        clearAggregateUiCache();
                        ctv.setCheckStateProvider(edtCheckStateProvider);
                    }
                    return;
                }
                if (!ourCheckStateProviderActive)
                    wrapCheckStateProviderCached(ctv);
            }

            /**
             * Provider читает только кэш, заполненный при visible-only клике/SelectAll.
             * Никакого обхода/resolve/filter в paint. Только при активном отборе.
             */
            private void wrapCheckStateProviderCached(CheckboxTreeViewer ctv)
            {
                Object existingObj = Global.getField(ctv, "checkStateProvider"); //$NON-NLS-1$
                if (existingObj instanceof FilterAwareCheckStateProvider)
                {
                    ourCheckStateProviderActive = true;
                    return;
                }
                edtCheckStateProvider =
                        existingObj instanceof ICheckStateProvider p ? p : null;
                ourCheckStateProviderActive = true;
                ctv.setCheckStateProvider(new FilterAwareCheckStateProvider(edtCheckStateProvider));
            }

            /** checked/grayed агрегатов при активном отборе — без обхода в paint. */
            private final Map<IPartialModelNode, Boolean> aggregateCheckedUi =
                    new IdentityHashMap<>();
            private final Map<IPartialModelNode, Boolean> aggregateGrayedUi =
                    new IdentityHashMap<>();

            private void clearAggregateUiCache()
            {
                aggregateCheckedUi.clear();
                aggregateGrayedUi.clear();
            }

            /** Активные каскады (вложенность на UI-потоке: sync + async-фазы). */
            private final Deque<CheckCascadeContext> cascadeContexts = new ArrayDeque<>();

            private void beginCascadeContext(CheckCascadeContext ctx)
            {
                if (ctx == null)
                    return;
                cascadeContexts.push(ctx);
            }

            private void endCascadeContext()
            {
                if (cascadeContexts.isEmpty())
                    return;
                cascadeContexts.pop();
            }

            private CheckCascadeContext activeCascadeContext()
            {
                return cascadeContexts.isEmpty() ? null : cascadeContexts.peek();
            }

            private void putAggregateUi(IPartialModelNode node, boolean checked, boolean grayed)
            {
                aggregateCheckedUi.put(node, Boolean.valueOf(checked));
                aggregateGrayedUi.put(node, Boolean.valueOf(grayed));
            }

            /** Сброс кэша только у узла и предков — соседей не трогаем (иначе
             * CheckStateProvider отдаёт серый из модели со скрытыми mustBeMerged). */
            private void invalidateAggregateUiAncestors(IPartialModelNode from)
            {
                for (IPartialModelNode p = from; p != null; p = p.getParent())
                {
                    aggregateCheckedUi.remove(p);
                    aggregateGrayedUi.remove(p);
                }
            }


            /**
             * Ставит checked/grayed только если TreeItem уже создан — без
             * {@code setGrayed}/{@code setChecked} viewer'а (они разворачивают узел).
             */
            private static void paintTreeItemCheckNoExpand(CheckboxTreeViewer ctv, Object element,
                    boolean checked, boolean grayed)
            {
                if (ctv == null || element == null)
                    return;
                Widget w = ctv.testFindItem(element);
                if (!(w instanceof TreeItem item) || item.isDisposed())
                    return;
                item.setChecked(checked);
                item.setGrayed(grayed);
            }

            /**
             * UI-агрегат при filter-aware: папки/коллекции/«Конфигурация» плюс
             * MD с детьми (Справочник…) — их галка = видимые потомки, не сырой
             * {@code isChecked()}. Клик bulk по-прежнему только
             * {@link #isVisibleOnlyClickTarget} (без needsOwnMergeFlag).
             */
            private static boolean isFilterAwareAggregateUi(Object el)
            {
                if (isAggregateCheckNode(el) || isVisibleOnlyClickTarget(el))
                    return true;
                if (!(el instanceof IPartialModelNode node))
                    return false;
                return node.isCheckable() && hasContainmentChildren(node);
            }

            /**
             * Агрегат: проект/папки/коллекции (для клика и UI TreeItem).
             */
            private static boolean isAggregateCheckNode(Object el)
            {
                return el instanceof ProjectPartialModelNode
                        || el instanceof VirtualFolderPartialModelNode
                        || el instanceof ICollectionPartialNode
                        || isPropertiesVirtualFolderNode(el);
            }

            /**
             * «Свойства» — отдельный класс EDT, не {@link VirtualFolderPartialModelNode}.
             * hasChildren() у модели часто false при уже созданных TreeItem-детях →
             * Роль1 kidsRaw=1 checkable=0 → skip, полная галка при серых Свойствах.
             */
            private static boolean isPropertiesVirtualFolderNode(Object el)
            {
                return el != null
                        && "PropertiesVirtualFolderNode".equals(el.getClass().getSimpleName()); //$NON-NLS-1$
            }

            /**
             * Клик visible-only: папки/коллекции/проект/«Конфигурация».
             * Одиночный MD (обработка со «Формы») — штатный EDT: каскад только
             * в его поддерево, скрытых соседних объектов не трогает.
             */
            private static boolean isVisibleOnlyClickTarget(Object el)
            {
                if (isAggregateCheckNode(el))
                    return true;
                if (!(el instanceof IPartialModelNode node))
                    return false;
                if (isPropertiesVirtualFolderNode(node))
                    return true;
                if (needsOwnMergeFlag(node))
                    return false;
                if (isConfigurationPartialModelNode(node))
                    return true;
                return false;
            }

            private static boolean isFolderOrCollection(Object el)
            {
                return el instanceof VirtualFolderPartialModelNode
                        || el instanceof ICollectionPartialNode;
            }

            /**
             * Только обход вниз без setMustBeMerged: проект, папки/коллекции,
             * «Конфигурация». Non-checkable не входят — их поддерево без галок.
             * Checkable MD с «Формы»/свойствами сюда НЕ входит — иначе каскад
             * resolveChildren по формам каждой (в т.ч. скрытой) обработки ×100.
             */
            private static boolean shouldRecurseOnly(IPartialModelNode node)
            {
                if (node instanceof ProjectPartialModelNode)
                    return true;
                if (isFolderOrCollection(node))
                    return true;
                if (isConfigurationPartialModelNode(node))
                    return true;
                return false;
            }

            /**
             * Checkable MD-объект с папками-детьми (обработка, справочник…):
             * нужен setMustBeMerged на себе, плюс обход видимых детей.
             * Папки / проект / «Конфигурация» — нет.
             */
            private static boolean needsOwnMergeFlag(IPartialModelNode node)
            {
                if (node == null || !node.isCheckable())
                    return false;
                if (node instanceof ProjectPartialModelNode || isFolderOrCollection(node))
                    return false;
                if (isConfigurationPartialModelNode(node))
                    return false;
                return hasStructuralChild(node);
            }

            private static boolean isConfigurationPartialModelNode(Object element)
            {
                if (element == null)
                    return false;
                String simple = element.getClass().getSimpleName();
                if ("ConfigurationPartialModelNode".equals(simple)) //$NON-NLS-1$
                    return true;
                if (!(element instanceof IDirectPartialModelNode node))
                    return false;
                try
                {
                    ComparisonNode cn = node.retrieveComparisonNode();
                    if (!(cn instanceof SymlinkComparisonNode symlink))
                        return false;
                    String main = symlink.getMainSymlink();
                    String other = symlink.getOtherSymlink();
                    return "Configuration".equals(main) || "Configuration".equals(other); //$NON-NLS-1$ //$NON-NLS-2$
                }
                catch (RuntimeException e)
                {
                    return false;
                }
            }

            private static boolean hasStructuralChild(IPartialModelNode node)
            {
                Collection<IPartialModelNode> children = node.getChildren();
                if (children == null)
                    return false;
                for (IPartialModelNode child : children)
                {
                    if (isFolderOrCollection(child) || child instanceof ProjectPartialModelNode)
                        return true;
                }
                return false;
            }

            private final class FilterAwareCheckStateProvider implements ICheckStateProvider
            {
                private final ICheckStateProvider delegate;

                FilterAwareCheckStateProvider(ICheckStateProvider delegate)
                {
                    this.delegate = delegate;
                }

                /**
                 * При отборе агрегат без кэша — visible-only пересчёт, не
                 * {@code VirtualFolder.isGrayed()} модели (скрытые mustBeMerged).
                 * {@code null} — ещё рано (гонка со штатной расстановкой): без кэша,
                 * отдаём delegate.
                 */
                private AggregateCheck aggregateUiForProvider(IPartialModelNode node)
                {
                    if (isStartupSettleActive())
                        return null;
                    Boolean cachedChecked = aggregateCheckedUi.get(node);
                    Boolean cachedGrayed = aggregateGrayedUi.get(node);
                    if (cachedChecked != null && cachedGrayed != null)
                        return new AggregateCheck(cachedChecked.booleanValue(),
                                cachedGrayed.booleanValue());
                    AggregateCheck agg = computeAggregateFromFilteredChildren(hookedCtv, node);
                    if (agg == null)
                        return null;
                    putAggregateUi(node, agg.checked, agg.grayed);
                    return agg;
                }

                @Override
                public boolean isChecked(Object element)
                {
                    // Без скрывающих отборов этот provider не должен быть установлен.
                    if (!hasActiveCheckFilter())
                        return delegate != null ? delegate.isChecked(element)
                                : element instanceof IPartialModelNode n && n.isChecked();
                    if (element instanceof IPartialModelNode node
                            && isFilterAwareAggregateUi(node))
                    {
                        AggregateCheck agg = aggregateUiForProvider(node);
                        if (agg != null)
                            return agg.checked;
                    }
                    return delegate != null ? delegate.isChecked(element)
                            : element instanceof IPartialModelNode n && n.isChecked();
                }

                @Override
                public boolean isGrayed(Object element)
                {
                    if (!hasActiveCheckFilter())
                        return delegate != null ? delegate.isGrayed(element)
                                : element instanceof IPartialModelNode n && n.isGrayed();
                    if (element instanceof IPartialModelNode node
                            && isFilterAwareAggregateUi(node))
                    {
                        AggregateCheck agg = aggregateUiForProvider(node);
                        if (agg != null)
                            return agg.grayed;
                    }
                    return delegate != null ? delegate.isGrayed(element)
                            : element instanceof IPartialModelNode n && n.isGrayed();
                }
            }
            private final class FilterAwareSelectAllAction extends Action
            {
                private final IEditorPart editor;
                private final CheckboxTreeViewer ctv;
                private final IAction original;
                private final boolean check;

                FilterAwareSelectAllAction(IEditorPart editor, CheckboxTreeViewer ctv,
                        IAction original, boolean check)
                {
                    this.editor = editor;
                    this.ctv = ctv;
                    this.original = original;
                    this.check = check;
                    setImageDescriptor(original.getImageDescriptor());
                    setDisabledImageDescriptor(original.getDisabledImageDescriptor());
                    setHoverImageDescriptor(original.getHoverImageDescriptor());
                    setToolTipText(original.getToolTipText());
                    setText(original.getText());
                    setEnabled(original.isEnabled());
                }

                @Override
                public void run()
                {
                    if (!ComparisonRefresh.blocksMark(ctv.getTree(), null))
                        CompareConfigUndoSupport.group(ctv, this::runGroup);
                }

                private void runGroup()
                {
                    if (!isFilterAwareChecksEnabled(editor) || !hasActiveCheckFilter())
                    {
                        clearAggregateUiCache();
                        CompareConfigUndoSupport.record(ctv, original::run);
                        return;
                    }
                    applyVisibleOnlyOnComparisonRoots(editor, ctv, check);
                }
            }

            private int applyVisibleOnlyOnComparisonRoots(IEditorPart editor, CheckboxTreeViewer ctv,
                    boolean checked)
            {
                Object listObj = Global.getField(editor, "comparisonArtifactsList"); //$NON-NLS-1$
                if (!(listObj instanceof List<?> artifacts))
                    return 0;
                int total = 0;
                for (Object artifact : artifacts)
                {
                    Object pm = Global.getField(artifact, "partialModel"); //$NON-NLS-1$
                    if (pm == null)
                        continue;
                    Object rootObj = Global.invoke(pm, "getRoot"); //$NON-NLS-1$
                    if (!(rootObj instanceof ProjectPartialModelNode root))
                        continue;
                    total += applyFilterAwareCheckCascade(ctv, root, checked);
                }
                return total;
            }

            private final class FilterAwareCheckStateListener implements ICheckStateListener
            {
                private final CheckboxTreeViewer ctv;
                private final ICheckStateListener[] delegates;

                FilterAwareCheckStateListener(CheckboxTreeViewer ctv,
                        ICheckStateListener[] delegates)
                {
                    this.ctv = ctv;
                    this.delegates = delegates;
                }

                @Override
                public void checkStateChanged(CheckStateChangedEvent event)
                {
                    if (ComparisonRefresh.blocksMark(ctv.getTree(), event.getElement()))
                    {
                        if (event.getElement() instanceof IPartialModelNode node)
                            ctv.setChecked(node, node.isChecked());
                        return;
                    }
                    CompareConfigUndoSupport.group(ctv, () -> checkGroup(event));
                }

                private void checkGroup(CheckStateChangedEvent event)
                {
                    Object el = event.getElement();
                    boolean checked = event.getChecked();

                    // Старт сравнения: штатный расстановщик — не пересчитываем агрегаты.
                    if (isStartupSettleActive())
                    {
                        for (ICheckStateListener delegate : delegates)
                            delegate.checkStateChanged(event);
                        return;
                    }

                    // Штатный обработчик обновляет дерево, поэтому сбрасываем кэш до его вызова.
                    if (!isFilterAwareChecksEnabled(hookedEditor) || !hasActiveCheckFilter())
                    {
                        syncCheckHooksToFilterState(ctv);
                        clearAggregateUiCache();
                        CompareConfigUndoSupport.record(ctv,
                                el instanceof IPartialModelNode target ? target : null, () ->
                        {
                            for (ICheckStateListener delegate : delegates)
                                delegate.checkStateChanged(event);
                        });
                        if (el instanceof IPartialModelNode node)
                            repaintAncestorAggregates(ctv, node);
                        return;
                    }

                    syncCheckHooksToFilterState(ctv);

                    // Filter-aware: (1) та же пометка на всех отфильтрованных
                    // потомках; (2) 3-состояние родителей снизу вверх только по
                    // отфильтрованным потомкам.
                    if (el instanceof IPartialModelNode node)
                    {
                        applyFilterAwareCheckCascade(ctv, node, checked);
                        return;
                    }

                    for (ICheckStateListener delegate : delegates)
                        delegate.checkStateChanged(event);
                }
            }

            /**
             * Каскад при активном отборе (постановка пользователя):
             * <ol>
             * <li>та же пометка только на кликнутом и отфильтрованных потомках;</li>
             * <li>пометки узлов вне фильтра — не трогать (ни ставить, ни снимать);</li>
             * <li>у предков — 3-состояние только по отфильтрованным детям.</li>
             * </ol>
             * BM-запись — в {@code asyncExec}: в listener уже может быть транзакция
             * («Cannot open more than one transaction»). ToTree на контейнерах запрещён.
             */
            private int applyFilterAwareCheckCascade(CheckboxTreeViewer ctv,
                    IPartialModelNode clicked, boolean want)
            {
                if (ctv == null || clicked == null)
                    return 0;
                CheckCascadeContext cascadeCtx = new CheckCascadeContext();
                beginCascadeContext(cascadeCtx);
                try
                {
                    ArrayList<IPartialModelNode> targets = new ArrayList<>();
                    collectFilteredCheckable(ctv, clicked, targets);
                    for (IPartialModelNode t : targets)
                    {
                        boolean ownUi = isCollectionOwnMarkTarget(ctv, t)
                                || !isFilterAwareAggregateUi(t);
                        t.setChecked(ownUi && want);
                        Global.invoke(t, "setGrayed", Boolean.FALSE); //$NON-NLS-1$
                    }
                    clearAggregateUiUnder(clicked);
                    // «Справочники» без помечаемых детей: зафиксировать свою галку в
                    // TreeItem+кэше до пересчёта агрегатов (иначе stale TreeItem☑).
                    seedCollectionOwnMarksUi(ctv, targets, want);
                    // MD с несколькими папками (Свойства+Реквизиты): ownUi=false, BM
                    // ещё не записан — кэш want, иначе агрегат даёт □ до async.
                    seedMdAggregateTargetsUi(ctv, targets, want);
                    paintFilteredSubtreeLeafChecks(ctv, clicked);
                    paintAggregatesBottomUpUnder(ctv, clicked);
                    if (isFilterAwareAggregateUi(clicked))
                        paintAggregateFromChildren(ctv, clicked);
                    else
                        paintPlainCheckUi(ctv, clicked, want && !targets.isEmpty());
                    recalculateAncestorAggregatesUpward(ctv, clicked);

                    IComparisonSession session = null;
                    for (IPartialModelNode t : targets)
                    {
                        session = t.getComparisonSession();
                        if (session != null)
                            break;
                    }
                    Global.tempLog(CHECK_CASCADE_LOG, "cascade editor=" + System.identityHashCode(hookedEditor)
                        + " node=" + clicked.getNodeId() + " checked=" + want + " targets=" + targets.size()
                        + " session=" + (session == null ? null : session.getId()));
                    if (session == null || targets.isEmpty())
                        return targets.size();
                    IComparisonSession sessionFinal = session;
                    ArrayList<IPartialModelNode> targetsFinal = new ArrayList<>(targets);
                    boolean wantFinal = want;
                    IPartialModelNode clickedFinal = clicked;
                    Display display = ctv.getControl().getDisplay();
                    display.asyncExec(CompareConfigUndoSupport.deferred(ctv, clickedFinal, () ->
                    {
                        if (ctv.getControl() == null || ctv.getControl().isDisposed())
                            return;
                        beginCascadeContext(cascadeCtx);
                        try
                        {
                            commitFilteredMarksBm(ctv, clickedFinal, wantFinal, targetsFinal,
                                    sessionFinal);
                        }
                        finally
                        {
                            endCascadeContext();
                        }
                    }));
                    return targets.size();
                }
                finally
                {
                    endCascadeContext();
                }
            }

            /**
             * Запись mustBeMerged только на отфильтрованных узлах (после listener).
             */
            private void commitFilteredMarksBm(CheckboxTreeViewer ctv,
                    IPartialModelNode clicked, boolean want,
                    List<IPartialModelNode> targets, IComparisonSession session)
            {
                ArrayList<IPartialModelNode> sessionRefused = new ArrayList<>();
                for (IPartialModelNode t : targets)
                {
                    // Агрегат с видимыми checkable-потомками (проект/папка/«Конфигурация») не
                    // пишет BM на себе — его состояние вычисляется из детей. setMustBeMerged на
                    // самой «Конфигурации» у EDT означает «слить весь объект целиком» и каскадом
                    // внутри BM восстанавливает ВСЕ дочерние MergeSettings, а не только
                    // отфильтрованные — то же условие `ownUi`, что уже определяет UI-пометку
                    // ниже (см. {@link #applyFilterAwareCheckCascade}).
                    boolean ownUi = isCollectionOwnMarkTarget(ctv, t) || !isFilterAwareAggregateUi(t);
                    if (!ownUi)
                        continue;
                    if (!setMustBeMergedViaSession(session, t, want))
                        sessionRefused.add(t);
                }
                ArrayList<IPartialModelNode> leafFallback = new ArrayList<>();
                if (!sessionRefused.isEmpty())
                {
                    runComparisonTreeWrite(session, () ->
                    {
                        for (IPartialModelNode t : sessionRefused)
                        {
                            if (!setMergeSettingsOnNode(t, want)
                                    && !hasContainmentChildren(t))
                                leafFallback.add(t);
                        }
                    });
                }
                for (IPartialModelNode leaf : leafFallback)
                    setMergeFlagOnLeaf(leaf, want);
                // BM записан — sync красил по старому mustBeMerged; пересчёт UI обязателен.
                CheckCascadeContext ctx = activeCascadeContext();
                if (ctx != null)
                    ctx.clearAggregates();
                clearAggregateUiUnder(clicked);
                seedCollectionOwnMarksUi(ctv, targets, want);
                seedMdAggregateTargetsUi(ctv, targets, want);
                paintFilteredSubtreeLeafChecks(ctv, clicked);
                paintAggregatesBottomUpUnder(ctv, clicked);
                if (isFilterAwareAggregateUi(clicked))
                    paintAggregateFromChildren(ctv, clicked);
                recalculateAncestorAggregatesUpward(ctv, clicked);
            }

            /**
             * Коллекция/папка без видимых checkable-детей — своя галка (не ToTree).
             * Каскад с родителя должен ставить/снимать её явно.
             */
            private boolean isCollectionOwnMarkTarget(CheckboxTreeViewer ctv,
                    IPartialModelNode node)
            {
                return node != null && isFilterAwareAggregateUi(node)
                        && !hasFilteredCheckableDescendants(ctv, node);
            }

            /**
             * MD/«Конфигурация» (не VirtualFolder/коллекция): в targets с ownUi=false
             * каскад пишет mustBeMerged на узле, но UI-агрегат от детей при
             * Свойства+Реквизиты часто даёт □. Кэш want до пересчёта.
             */
            private void seedMdAggregateTargetsUi(CheckboxTreeViewer ctv,
                    List<IPartialModelNode> targets, boolean want)
            {
                if (ctv == null || targets == null)
                    return;
                for (IPartialModelNode t : targets)
                {
                    if (!isFilterAwareAggregateUi(t) || isAggregateCheckNode(t))
                        continue;
                    if (isCollectionOwnMarkTarget(ctv, t))
                        continue;
                    putAggregateUi(t, want, false);
                    paintTreeItemCheckNoExpand(ctv, t, want, false);
                }
            }

            /**
             * После clearAggregateUi: TreeItem + кэш для collectionOwn, чтобы
             * {@link #aggregateWhenNoConsideredChildren} не поднял старый ☑.
             */
            private void seedCollectionOwnMarksUi(CheckboxTreeViewer ctv,
                    List<IPartialModelNode> targets, boolean want)
            {
                if (ctv == null || targets == null)
                    return;
                for (IPartialModelNode t : targets)
                {
                    if (!isCollectionOwnMarkTarget(ctv, t))
                        continue;
                    putAggregateUi(t, want, false);
                    paintTreeItemCheckNoExpand(ctv, t, want, false);
                    t.setChecked(want);
                    Global.invoke(t, "setGrayed", Boolean.FALSE); //$NON-NLS-1$
                }
            }


            /** Галочки листьев из модели (агрегаты красит {@link #paintAggregatesBottomUpUnder}). */
            private void paintFilteredSubtreeLeafChecks(CheckboxTreeViewer ctv,
                    IPartialModelNode node)
            {
                if (ctv == null || node == null)
                    return;
                if (node.isCheckable() && !isFilterAwareAggregateUi(node))
                {
                    Widget w = ctv.testFindItem(node);
                    if (w instanceof TreeItem item && !item.isDisposed())
                    {
                        item.setChecked(node.isChecked());
                        item.setGrayed(false);
                    }
                }
                for (IPartialModelNode child : resolveChildren(ctv, node))
                {
                    if (!shouldDescendCheckCascade(ctv, node, child))
                        continue;
                    paintFilteredSubtreeLeafChecks(ctv, child);
                }
            }


            /**
             * Спуск каскада пометок: только checkable. Non-checkable ⇒ всё поддерево
             * без галок — не materialize'им и не обходим.
             */
            private boolean shouldDescendCheckCascade(CheckboxTreeViewer ctv,
                    IPartialModelNode parent, IPartialModelNode child)
            {
                if (child == null || !child.isCheckable())
                    return false;
                if (ctv == null || !hasActiveCheckFilter())
                    return true;
                return isVisibleForCheck(ctv, parent, child);
            }

            private void collectFilteredCheckable(CheckboxTreeViewer ctv,
                    IPartialModelNode node, List<IPartialModelNode> out)
            {
                if (node == null)
                    return;
                if (node.isCheckable())
                    out.add(node);
                for (IPartialModelNode child : resolveChildren(ctv, node))
                {
                    if (!shouldDescendCheckCascade(ctv, node, child))
                        continue;
                    collectFilteredCheckable(ctv, child, out);
                }
            }


            /**
             * Запись MergeSettings в BM-транзакции сравнения (как EDT /
             * {@code ComparisonManager.runComparisonTreeBmModelTask}).
             */
            private static boolean runComparisonTreeWrite(IComparisonSession session,
                    Runnable body)
            {
                if (session == null || body == null)
                    return false;
                Object comparisonManager = Global.getField(session, "comparisonManager"); //$NON-NLS-1$
                if (comparisonManager == null)
                {
                    return false;
                }
                try
                {
                    AbstractBmTask<Object> task = new AbstractBmTask<>(
                            "Comfort: filter-aware checkmarks") //$NON-NLS-1$
                    {
                        @Override
                        public Object execute(IBmTransaction transaction,
                                IProgressMonitor progressMonitor)
                        {
                            body.run();
                            return null;
                        }
                    };
                    Global.invoke(comparisonManager, "runComparisonTreeBmModelTask", //$NON-NLS-1$
                            session, task);
                    return true;
                }
                catch (RuntimeException ex)
                {
                    return false;
                }
            }


            /**
             * Есть ли под узлом видимые checkable-потомки (для UI-агрегата).
             * Non-checkable дети не обходятся — их поддерево без пометок.
             */
            private boolean hasFilteredCheckableDescendants(CheckboxTreeViewer ctv,
                    IPartialModelNode node)
            {
                if (ctv == null || node == null)
                    return hasContainmentChildren(node);
                for (IPartialModelNode child : resolveChildren(ctv, node))
                {
                    if (!shouldDescendCheckCascade(ctv, node, child))
                        continue;
                    return true;
                }
                return false;
            }

            /**
             * Среди детей есть checkable/агрегат кроме «Свойства» (Формы, Реквизиты…).
             */
            private boolean hasNonPropertiesCheckableChild(CheckboxTreeViewer ctv,
                    IPartialModelNode node)
            {
                if (node == null)
                    return false;
                Collection<IPartialModelNode> children = ctv != null
                        ? resolveChildren(ctv, node)
                        : node.getChildren();
                if (children == null)
                    return false;
                for (IPartialModelNode child : children)
                {
                    if (isPropertiesVirtualFolderNode(child))
                        continue;
                    if (child.isCheckable() || isFilterAwareAggregateUi(child))
                        return true;
                }
                return false;
            }

            /**
             * Пометка через {@code session.setMustBeMerged(id, want, false)} — тот же вызов, что
             * делает штатный EDT ({@code AbstractPartialModelNode.check}). Только он регистрирует
             * узел в {@code session.getNodesWithChangedMergeSettings()} и выставляет штатное
             * {@code MergeRule}; именно этот набор перебирает объединение.
             *
             * <p>Прямая запись {@code MergeSettings.setMustBeMerged} (см.
             * {@link #setMergeSettingsOnNode}) меняет только EObject: {@code mustBeMerged=true}
             * читается и из BM, галка в дереве стоит, но набор изменённых настроек остаётся пустым,
             * {@code MergeRule} — {@code DoNotMerge}, и «Объединить» такие пометки не переносит.
             * Поэтому прямая запись осталась только как резерв, если сессия отказала.
             *
             * <p>Вызывать вне {@link #runComparisonTreeWrite}: сессия открывает свою
             * BM-транзакцию, вложенная даёт «Cannot open more than one transaction».
             */
            private static boolean setMustBeMergedViaSession(IComparisonSession session,
                    IPartialModelNode node, boolean want)
            {
                if (session == null || node == null)
                    return false;
                long id = node.getNodeId();
                if (id == -1L)
                    return false;
                try
                {
                    if (!session.setMustBeMerged(id, want, false))
                        return false;
                    node.setChecked(want);
                    if (!want)
                        Global.invoke(node, "setGrayed", Boolean.FALSE); //$NON-NLS-1$
                    return true;
                }
                catch (RuntimeException ex)
                {
                    return false;
                }
            }

            /**
             * Пишет mustBeMerged в MergeSettings без setMustBeMergedToTree.
             * cn — через retrieveComparisonNode или {@code session.getNode(id)}.
             * one-side: при необходимости {@code setCanBeMerged(true)}.
             */
            private static boolean setMergeSettingsOnNode(IPartialModelNode node, boolean want)
            {
                if (node == null)
                    return false;
                try
                {
                    ComparisonNode cn = resolveComparisonNode(node);
                    long id = node.getNodeId();
                    if (cn == null)
                    {
                        return false;
                    }
                    MergeSettings ms = cn.getMergeSettings();
                    if (ms == null)
                    {
                        return false;
                    }
                    if (want && !ms.isCanBeMerged())
                        ms.setCanBeMerged(true);
                    ms.setMustBeMerged(want);
                    if (!want)
                        ms.setHaveChildrenExcludedFromMerge(false);
                    node.setChecked(want);
                    if (!want)
                        Global.invoke(node, "setGrayed", Boolean.FALSE); //$NON-NLS-1$
                    return true;
                }
                catch (RuntimeException ex)
                {
                    return false;
                }
            }

            /** ComparisonNode: retrieveComparisonNode, иначе session.getNode(id). */
            private static ComparisonNode resolveComparisonNode(IPartialModelNode node)
            {
                if (node == null)
                    return null;
                try
                {
                    ComparisonNode cn = node.retrieveComparisonNode();
                    if (cn != null)
                        return cn;
                }
                catch (RuntimeException ignored)
                {
                    // fall through
                }
                IComparisonSession session = node.getComparisonSession();
                long id = node.getNodeId();
                if (session != null && id != -1L)
                    return session.getNode(id);
                return null;
            }

            /**
             * Реальный mustBeMerged (не артефакт клика TreeViewer на isChecked).
             */
            private static boolean isNodeMustBeMergedFlag(IPartialModelNode node)
            {
                if (node == null)
                    return false;
                try
                {
                    ComparisonNode cn = resolveComparisonNode(node);
                    if (cn != null)
                    {
                        MergeSettings ms = cn.getMergeSettings();
                        if (ms != null)
                            return ms.isMustBeMerged();
                    }
                }
                catch (RuntimeException ignored)
                {
                    // fall through
                }
                return node.isChecked();
            }


            private static void paintPlainCheckUi(CheckboxTreeViewer ctv, IPartialModelNode node,
                    boolean checked)
            {
                Widget w = ctv.testFindItem(node);
                if (w instanceof TreeItem item && !item.isDisposed())
                {
                    item.setChecked(checked);
                    item.setGrayed(false);
                }
                node.setChecked(checked);
                Global.invoke(node, "setGrayed", Boolean.FALSE); //$NON-NLS-1$
            }

            /** Агрегаты поддерева снизу вверх (только checkable-ветви). */
            private void paintAggregatesBottomUpUnder(CheckboxTreeViewer ctv,
                    IPartialModelNode node)
            {
                if (ctv == null || node == null)
                    return;
                ArrayList<IPartialModelNode> painted = new ArrayList<>();
                for (IPartialModelNode child : resolveChildren(ctv, node))
                {
                    if (!shouldDescendCheckCascade(ctv, node, child))
                        continue;
                    paintAggregatesBottomUpUnder(ctv, child);
                    if (isFilterAwareAggregateUi(child))
                    {
                        paintAggregateFromChildren(ctv, child);
                        painted.add(child);
                    }
                }
                if (!painted.isEmpty())
                    refreshNodeImages(ctv, painted);
            }


            /**
             * 3-состояние предков: непосредственный родитель, затем его родитель…
             * только по отфильтрованным потомкам.
             */
            private void recalculateAncestorAggregatesUpward(CheckboxTreeViewer ctv,
                    IPartialModelNode from)
            {
                if (ctv == null || from == null)
                    return;
                paintAncestorChainUpward(ctv, from);
                Control control = ctv.getControl();
                if (control == null || control.isDisposed())
                    return;
                CheckCascadeContext ctx = activeCascadeContext();
                control.getDisplay().asyncExec(() -> {
                    if (ctv.getControl() == null || ctv.getControl().isDisposed())
                        return;
                    beginCascadeContext(ctx);
                    try
                    {
                        paintAncestorChainUpward(ctv, from);
                    }
                    finally
                    {
                        endCascadeContext();
                    }
                });
            }

            private void paintAncestorChainUpward(CheckboxTreeViewer ctv, IPartialModelNode from)
            {
                scheduleBurstPaintedAncestorsClear(ctv);
                ArrayList<IPartialModelNode> toRefresh = new ArrayList<>();
                for (IPartialModelNode p = from.getParent(); p != null; p = p.getParent())
                {
                    // Предок уже обработан в этой синхронной пачке (массовая
                    // простановка галок из результатов поиска и т.п.) — выше
                    // по цепочке тоже всё уже обработано, дальше идти незачем.
                    if (!burstPaintedAncestors.add(p))
                        break;
                    if (isFilterAwareAggregateUi(p))
                        paintAggregateFromChildren(ctv, p);
                    toRefresh.add(p);
                }
                refreshNodeImages(ctv, toRefresh);
            }

            /**
             * Набор предков, уже перерисованных в текущей синхронной пачке вызовов
             * {@link #paintAncestorChainUpward}. Без него массовая простановка
             * галок (несколько узлов подряд в одном synchronous-проходе, например
             * из результатов поиска) на каждый узел заново пересчитывает агрегаты
             * всех общих предков — квадратичный рост и зависание UI-потока.
             * Сбрасывается на следующем тике диспетчера ({@link #scheduleBurstPaintedAncestorsClear}),
             * то есть работает только внутри одной синхронной пачки.
             */
            private final Set<IPartialModelNode> burstPaintedAncestors =
                    Collections.newSetFromMap(new IdentityHashMap<>());
            private boolean burstClearScheduled;

            private void scheduleBurstPaintedAncestorsClear(CheckboxTreeViewer ctv)
            {
                if (burstClearScheduled || ctv == null)
                    return;
                Control control = ctv.getControl();
                if (control == null || control.isDisposed())
                    return;
                burstClearScheduled = true;
                control.getDisplay().asyncExec(() ->
                {
                    burstPaintedAncestors.clear();
                    burstClearScheduled = false;
                });
            }

            /**
             * Пересчёт динамических пометок всех предков снизу вверх
             * (только отфильтрованные / видимые дети).
             * Повтор в asyncExec — EDT после listener может перерисовать
             * TreeItem из модели (скрытые mustBeMerged).
             */
            private void repaintAncestorAggregates(CheckboxTreeViewer ctv, IPartialModelNode from)
            {
                recalculateAncestorAggregatesUpward(ctv, from);
            }

            private void paintAncestorChain(CheckboxTreeViewer ctv, IPartialModelNode from)
            {
                paintAncestorChainUpward(ctv, from);
            }

            /**
             * {@code ObjectColumnLabelProvider}: warning (hasPotentialMergeProblems /
             * смена UID) и merge-action зависят от модели; {@link #paintTreeItemCheckNoExpand}
             * галки TreeItem не трогает Image — нужен {@link CheckboxTreeViewer#update}.
             */
            private void refreshNodeImages(CheckboxTreeViewer ctv,
                    Collection<? extends Object> elements)
            {
                if (ctv == null || elements == null || elements.isEmpty())
                    return;
                Control control = ctv.getControl();
                if (control == null || control.isDisposed())
                    return;
                ArrayList<Object> present = new ArrayList<>(elements.size());
                for (Object el : elements)
                {
                    if (el == null)
                        continue;
                    Widget w = ctv.testFindItem(el);
                    if (w instanceof TreeItem item && !item.isDisposed())
                        present.add(el);
                }
                if (present.isEmpty())
                    return;
                ctv.update(present.toArray(), null);
            }

            /** Отбор по подсистемам пуст (не путать со штатным combo-фильтром). */
            private boolean isFilterEmpty()
            {
                return coreFilter == null
                        || Boolean.TRUE.equals(Global.invoke(coreFilter, "isFilterEmpty")); //$NON-NLS-1$
            }

            /**
             * Активный отбор определяет отображение агрегатов независимо от режима каскада.
             */
            private boolean hasActiveCheckFilter()
            {
                return hookedEditor != null && (!isFilterEmpty() || isNamedComparisonFilterActive());
            }

            private boolean isNamedComparisonFilterActive()
            {
                if (hookedEditor == null)
                    return false;
                Object view = Global.getField(hookedEditor, "comparisonView"); //$NON-NLS-1$
                if (!(view instanceof DtComparisonView dcv) || dcv.isDisposed())
                    return false;
                INamedViewerFilter current = dcv.getCurrentNamedViewerFilter();
                return current != null && current != INamedViewerFilter.NONE;
            }

            private boolean isVisibleInViewer(Viewer viewer, Object parent, Object element)
            {
                if (viewer instanceof StructuredViewer structured)
                {
                    for (ViewerFilter f : structured.getFilters())
                    {
                        if (!f.select(viewer, parent, element))
                            return false;
                    }
                    return true;
                }
                return select(viewer, parent, element);
            }

            private Collection<IPartialModelNode> resolveChildren(CheckboxTreeViewer ctv,
                    IPartialModelNode parent)
            {
                CheckCascadeContext ctx = activeCascadeContext();
                if (ctx != null)
                {
                    Collection<IPartialModelNode> cached = ctx.children.get(parent);
                    if (cached != null)
                    {
                        return cached;
                    }
                    Collection<IPartialModelNode> loaded = resolveChildrenUncached(ctv,
                            parent);
                    ctx.children.put(parent, loaded);
                    return loaded;
                }
                return resolveChildrenUncached(ctv, parent);
            }

            /**
             * Дети узла с подгрузкой через content provider (иначе у свёрнутых
             * коллекций getChildren() пуст → клик «ничего не делает», applied=0).
             */
            private Collection<IPartialModelNode> resolveChildrenUncached(
                    CheckboxTreeViewer ctv, IPartialModelNode parent)
            {
                Object cp = ctv.getContentProvider();
                if (cp instanceof ITreeContentProvider tcp)
                {
                    Object[] loaded = tcp.getChildren(parent);
                    if (loaded != null && loaded.length > 0)
                    {
                        List<IPartialModelNode> out = new ArrayList<>(loaded.length);
                        for (Object o : loaded)
                        {
                            if (o instanceof IPartialModelNode n)
                                out.add(n);
                        }
                        if (!out.isEmpty())
                            return out;
                    }
                }
                Collection<IPartialModelNode> children = parent.getChildren();
                return children != null ? children : List.of();
            }


            private void clearAggregateUiUnder(IPartialModelNode node)
            {
                if (node == null)
                    return;
                aggregateCheckedUi.remove(node);
                aggregateGrayedUi.remove(node);
                Collection<IPartialModelNode> children = node.getChildren();
                if (children == null)
                    return;
                for (IPartialModelNode child : children)
                    clearAggregateUiUnder(child);
            }


            private static boolean hasContainmentChildren(IPartialModelNode node)
            {
                try
                {
                    ComparisonNode cn = node.retrieveComparisonNode();
                    if (cn != null)
                        return cn.hasChildren();
                }
                catch (RuntimeException ignored)
                {
                    // fall through
                }
                Collection<IPartialModelNode> ch = node.getChildren();
                return ch != null && !ch.isEmpty();
            }

            /**
             * {@code setMustBeMerged} только для BM-листа без детей.
             * Иначе ToTree меняет пометки скрытых дочек — запрещено постановкой.
             */
            private static boolean setMergeFlagOnLeaf(IPartialModelNode node, boolean want)
            {
                if (node == null || hasContainmentChildren(node))
                    return false;
                IComparisonSession session = node.getComparisonSession();
                long id = node.getNodeId();
                if (session != null && id != -1L)
                {
                    session.setMustBeMerged(id, want, true);
                    node.setChecked(want);
                    if (!want)
                        Global.invoke(node, "setGrayed", Boolean.FALSE); //$NON-NLS-1$
                    return true;
                }
                node.check(want);
                return node.isChecked() == want;
            }


            /**
             * Видимость для каскада флажков: без oneSide-логов во время bulk.
             * Уже созданный {@link TreeItem} = узел на экране (не доверяем одному
             * {@code ViewerFilter.select} по папкам: у коллекций {@code getChildren()}
             * часто пуст, а дерево уже показало узел через content provider →
             * select=false → корень□ при «Справочники»☑).
             */
            private boolean isVisibleForCheck(Viewer viewer, Object parent, Object element)
            {
                CheckCascadeContext ctx = activeCascadeContext();
                if (ctx != null && element instanceof IPartialModelNode node)
                {
                    Boolean cached = ctx.visible.get(node);
                    if (cached != null)
                    {
                        return cached.booleanValue();
                    }
                    boolean r = isVisibleForCheckUncached(viewer, parent, element);
                    ctx.visible.put(node, Boolean.valueOf(r));
                    return r;
                }
                return isVisibleForCheckUncached(viewer, parent, element);
            }

            /**
             * Для «прямых» узлов — тот же обход, что у «Найти нижние настраиваемые»
             * ({@link CompareConfigLowestCheckableFinder#collectLeaves}): прямой вызов
             * {@code filter.select(...)} по каждому фильтру
             * ({@link CompareConfigSearchDialogHook#isNodeMatchFilters}).
             *
             * <p>Для папки/коллекции ({@code VirtualFolderPartialModelNode}/{@code ICollectionPartialNode})
             * прямой {@code select()} не годится: его ветка для {@code ICollectionPartialNode} при ещё
             * не материализованных partial-model-детях ({@code hasChildren()==false} из-за ленивой
             * загрузки) уходит в {@code fcn.getChildren()} + {@code isComparisonNodeVisible}, а та для
             * двусторонних объектов в режиме белого списка безусловно возвращает {@code true}
             * («штатный EDT-фильтр уже скрыл») — для лениво загруженной коллекции это неверно.
             * Поэтому для папки/коллекции видимость считаем как «Найти нижние настраиваемые» — есть
             * ли видимый checkable-потомок через реальный content provider
             * ({@link #hasFilteredCheckableDescendants}), а не через {@code select()} самого узла.
             */
            private boolean isVisibleForCheckUncached(Viewer viewer, Object parent, Object element)
            {
                if ((element instanceof VirtualFolderPartialModelNode
                        || element instanceof ICollectionPartialNode)
                        && viewer instanceof CheckboxTreeViewer ctv)
                    return hasFilteredCheckableDescendants(ctv, (IPartialModelNode) element);
                return viewer instanceof AbstractTreeViewer treeViewer
                        ? CompareConfigSearchDialogHook.isNodeMatchFilters(element, treeViewer)
                        : isVisibleInViewer(viewer, parent, element);
            }


            /**
             * Как {@code MdObjectPartialModelController.refreshNode}:
             * checked ← isMustBeMerged, grayed ← isHaveChildrenExcludedFromMerge.
             * VirtualFolder считает сам по детям — setChecked/setGrayed у него no-op.
             */
            private void syncAncestorsCheckCacheFromMergeSettings(IPartialModelNode from)
            {
                for (IPartialModelNode p = from; p != null; p = p.getParent())
                {
                    if (p instanceof VirtualFolderPartialModelNode)
                        continue;
                    syncCheckCacheFromMergeSettings(p);
                }
            }

            private void syncSubtreeCheckCacheFromMergeSettings(IPartialModelNode root)
            {
                if (!(root instanceof VirtualFolderPartialModelNode))
                    syncCheckCacheFromMergeSettings(root);
                // Только уже загруженные дети — без content provider (иначе зависание).
                Collection<IPartialModelNode> children = root.getChildren();
                if (children == null)
                    return;
                for (IPartialModelNode child : children)
                    syncSubtreeCheckCacheFromMergeSettings(child);
            }

            private boolean syncCheckCacheFromMergeSettings(IPartialModelNode node)
            {
                ComparisonNode cn = resolveComparisonNode(node);
                if (cn == null)
                    return false;
                MergeSettings ms = cn.getMergeSettings();
                if (ms == null)
                    return false;
                boolean must = ms.isMustBeMerged();
                // При активном отборе isHaveChildrenExcludedFromMerge=true из‑за
                // скрытых (мы их сняли) — UI должен быть full/empty по видимым,
                // серость считает только наш агрегат.
                boolean excl = !hasActiveCheckFilter()
                        && ms.isHaveChildrenExcludedFromMerge();
                node.setChecked(must);
                Global.invoke(node, "setGrayed", Boolean.valueOf(excl)); //$NON-NLS-1$
                return true;
            }

            /**
             * Дети папки для {@link #select}: сначала модель, иначе content
             * provider (как {@link #resolveChildren}) — иначе пустой
             * {@code getChildren()} → select=false при уже видимом TreeItem.
             */
            private Collection<IPartialModelNode> folderChildrenForSelect(Viewer viewer,
                    IPartialModelNode folder)
            {
                if (folder == null)
                    return List.of();
                Collection<IPartialModelNode> children = folder.getChildren();
                if (children != null && !children.isEmpty())
                    return children;
                if (viewer instanceof CheckboxTreeViewer ctv)
                    return resolveChildren(ctv, folder);
                return children != null ? children : List.of();
            }

            @Override
            public boolean select(Viewer viewer, Object parentElement, Object element)
            {
                if (coreFilter == null)
                    return true;

                if (isFilterEmpty())
                {
                    verifiedAttached = false;
                    if (filterWasActive)
                    {
                        filterWasActive = false;
                        CheckboxTreeViewer ctv = hookedCtv;
                        if (ctv == null && viewer instanceof CheckboxTreeViewer c)
                            ctv = c;
                        if (ctv != null)
                            recalculateCheckStatesAfterFilterChange(ctv);
                        else
                            clearAggregateUiCache();
                    }
                    return true;
                }

                filterWasActive = true;
                if (hookedCtv != null)
                    syncCheckHooksToFilterState(hookedCtv);
                else if (viewer instanceof CheckboxTreeViewer ctv)
                    syncCheckHooksToFilterState(ctv);

                boolean blacklist = isBlacklistMode();

                // Если EDT/Combo сбросил фильтры через setFilters — вернуть коррекцию;
                // в режиме «чёрный список» штатный фильтр подсистем должен быть отсоединён
                // (ViewerFilter'ы комбинируются через AND — добавочный фильтр не может «показать»
                // то, что штатный белый список уже спрятал).
                if (viewer instanceof AbstractTreeViewer treeViewer)
                {
                    ensureAttached(treeViewer);
                    syncNativeFilterAttachment(treeViewer, blacklist);
                }

                // Манифест / Настройки проекта — вне состава подсистем; в чёрном списке не трогаем —
                // он только про объекты выбранных подсистем.
                if (!blacklist && isNonSubsystemStructuralBranch(element))
                    return false;

                // Как ViewerFilterBySubsystems$1: папка видна, только если есть видимый потомок
                if (element instanceof VirtualFolderPartialModelNode
                        || (element instanceof ICollectionPartialNode collection
                                && collection.hasChildren()))
                {
                    IPartialModelNode folder = (IPartialModelNode) element;
                    Collection<IPartialModelNode> children = folderChildrenForSelect(viewer, folder);
                    if (children.isEmpty())
                        return false;
                    for (IPartialModelNode child : children)
                    {
                        if (select(viewer, element, child))
                            return true;
                    }
                    return false;
                }

                if (element instanceof ICollectionPartialNode collection)
                {
                    FeatureCollectionComparisonNode fcn = collection.retrieveComparisonNode();
                    if (fcn == null)
                        return false;
                    IComparisonSession session = collection.getComparisonSession();
                    if (session == null)
                        return false;
                    for (Object childObj : fcn.getChildren())
                    {
                        if (!(childObj instanceof ComparisonNode childCn))
                            continue;
                        if (isComparisonNodeVisible(childCn, session, blacklist))
                            return true;
                    }
                    return false;
                }

                if (!(element instanceof IDirectPartialModelNode))
                    return true;

                IDirectPartialModelNode node = (IDirectPartialModelNode) element;
                ComparisonNode cn = node.retrieveComparisonNode();
                IComparisonSession session = node.getComparisonSession();
                if (cn == null || session == null)
                    return true;

                // Свойства (модули, реквизиты-фичи…) — не объекты подсистемы;
                // видимость от родителя.
                if (cn instanceof FeatureComparisonNode)
                    return true;

                boolean visible;
                if (cn.isOneSideNode())
                {
                    // Односторонние объекты EDT пропускает (checkNodeIsSelectedForSide → true
                    // для отсутствующей стороны) — коррекция через trie, как и раньше.
                    visible = checkOneSideNode(cn, session, blacklist);
                }
                else if (!blacklist)
                {
                    // Двусторонние объекты в режиме белого списка — целиком штатный фильтр.
                    return true;
                }
                else
                {
                    // Штатный фильтр отсоединён (см. syncNativeFilterAttachment) — считаем сами.
                    visible = checkTwoSideNode(cn, session, true);
                }
                return visible;
            }

            private boolean isComparisonNodeVisible(ComparisonNode cn, IComparisonSession session,
                    boolean blacklist)
            {
                if (cn instanceof FeatureComparisonNode)
                    return true;
                if (!cn.isOneSideNode())
                    return checkTwoSideNode(cn, session, blacklist);
                return checkOneSideNode(cn, session, blacklist);
            }

            private void ensureAttached(AbstractTreeViewer treeViewer)
            {
                if (verifiedAttached)
                    return;
                verifiedAttached = true;
                boolean found = false;
                for (ViewerFilter f : treeViewer.getFilters())
                {
                    if (f == this)
                    {
                        found = true;
                        break;
                    }
                }
                if (!found)
                {
                    try
                    {
                        treeViewer.addFilter(this);
                        treeViewer.setData(FILTER_FLAG, Boolean.TRUE);
                    }
                    catch (Exception e)
                    {
                    }
                }
            }


            private boolean checkOneSideNode(ComparisonNode cn, IComparisonSession session, boolean blacklist)
            {
                ComparisonSide side = cn.getNodeSide();
                if (side == null)
                    return true;

                IComparisonDataSource ds = session.getDataSource(side);
                if (ds == null)
                    return true;

                String symlink = cn instanceof SymlinkComparisonNode
                        ? ((SymlinkComparisonNode) cn).getSymlink(side)
                        : null;
                QualifiedName qn = resolveQualifiedName(cn, side, ds, symlink);
                if (qn == null)
                {
                    return blacklist;
                }

                try
                {
                    // addProject() → isProjectChecked=true. Тогда getSelectedSubsystems()
                    // возвращает ВСЕ подсистемы проекта (у Main было 232), хотя пользователь
                    // отметил подсистему только на Other. Смотрим явные checkedSubsystemIds.
                    int checkedIds = countCheckedSubsystemIds(ds);
                    if (checkedIds == 0)
                        return blacklist;

                    EObjectTrie included = getTrie("includedInSelectedSubsystemsTrieMap", ds); //$NON-NLS-1$
                    EObjectTrie allTop = getTrie("allTopObjectsToFilterTrieMap", ds); //$NON-NLS-1$
                    boolean isTop = allTop != null && allTop.belongsTo(qn);
                    boolean inIncluded = included != null && included.belongsTo(qn);
                    // Как EDT isIncludedInSelectedSubsystems: не top → не фильтруем;
                    // top → только входящие в выбранные подсистемы (в чёрном списке — наоборот).
                    boolean visible;
                    if (included == null && allTop == null)
                        visible = true;
                    else
                        visible = !isTop || (blacklist ? !inIncluded : inIncluded);
                    return visible;
                }
                catch (Exception e)
                {
                    return true;
                }
            }

            /**
             * Двусторонние объекты: воспроизводит штатную {@code ComparisonFilterBySubsystems
             * .checkNodeIsSelected} (AND по обеим сторонам через trie), но с инверсией для чёрного
             * списка. Используется только когда штатный фильтр отсоединён от дерева
             * ({@link #syncNativeFilterAttachment}) — иначе штатный уже посчитал то же самое.
             */
            private boolean checkTwoSideNode(ComparisonNode cn, IComparisonSession session, boolean blacklist)
            {
                return checkTwoSideNodeForSide(cn, session, ComparisonSide.MAIN, blacklist)
                        && checkTwoSideNodeForSide(cn, session, ComparisonSide.OTHER, blacklist);
            }

            private boolean checkTwoSideNodeForSide(ComparisonNode cn, IComparisonSession session,
                    ComparisonSide side, boolean blacklist)
            {
                String symlink = cn instanceof SymlinkComparisonNode
                        ? ((SymlinkComparisonNode) cn).getSymlink(side)
                        : null;
                if (symlink == null || symlink.isEmpty())
                    return true;

                IComparisonDataSource ds = session.getDataSource(side);
                if (ds == null)
                    return true;

                // Чёрный список: сторона без явных checkedSubsystemIds не ограничивает.
                // Иначе projectChecked без ID (частый артефакт git-сравнения) заполняет trie
                // всеми подсистемами → AND-инверсия прячет почти все двусторонние узлы,
                // и в дереве остаётся в основном односторонняя «часть без приёмника».
                if (blacklist && countCheckedSubsystemIds(ds) == 0)
                    return true;

                QualifiedName qn = QualifiedName.create(symlink.split("\\.")); //$NON-NLS-1$
                EObjectTrie allTop = getTrie("allTopObjectsToFilterTrieMap", ds); //$NON-NLS-1$
                if (allTop == null || !allTop.belongsTo(qn))
                    return true;

                EObjectTrie included = getTrie("includedInSelectedSubsystemsTrieMap", ds); //$NON-NLS-1$
                boolean inIncluded = included != null && included.belongsTo(qn);
                return blacklist ? !inIncluded : inIncluded;
            }

            private int countCheckedSubsystemIds(IComparisonDataSource ds)
            {
                Object settings = Global.getField(namedFilter, "filterBySubsystemSettings"); //$NON-NLS-1$
                Object project = ds.getDtProject();
                if (settings == null || project == null)
                    return -1;
                Object ids = Global.invoke(settings, "getCheckedSubsystemIds", project); //$NON-NLS-1$
                if (ids instanceof java.util.Collection<?> col)
                    return col.size();
                return -1;
            }

            @SuppressWarnings("unchecked")
            private EObjectTrie getTrie(String fieldName, IComparisonDataSource ds)
            {
                Object raw = Global.getField(coreFilter, fieldName);
                if (!(raw instanceof Map<?, ?> map) || map.isEmpty())
                    return null;
                Object direct = map.get(ds);
                if (direct instanceof EObjectTrie trie)
                    return trie;
                // Только тот же DtProject — без fallback на другую сторону сравнения
                Object project = ds.getDtProject();
                if (project == null)
                    return null;
                for (Map.Entry<?, ?> e : map.entrySet())
                {
                    if (!(e.getKey() instanceof IComparisonDataSource keyDs))
                        continue;
                    if (project.equals(keyDs.getDtProject())
                            && e.getValue() instanceof EObjectTrie trie)
                        return trie;
                }
                return null;
            }

            private QualifiedName resolveQualifiedName(ComparisonNode cn, ComparisonSide side,
                    IComparisonDataSource ds, String symlink)
            {
                if (symlink != null && !symlink.isEmpty())
                    return QualifiedName.create(symlink.split("\\.")); //$NON-NLS-1$

                if (!(cn instanceof MatchedObjectsComparisonNode matched))
                    return null;

                Long objectId = matched.getObjectId(side);
                if (objectId == null || objectId == -1L || qnProvider == null)
                    return null;

                EObject obj = ds.getObjectById(objectId);
                if (obj == null)
                    return null;
                return qnProvider.getFullyQualifiedName(obj);
            }
        }
    }

    private static void openSpreadsheetComparison(IEditorPart editor, Shell shell, ExternalPropertyPartialModelNode node)
    {
        try
        {
            IComparisonSession session = node.getComparisonSession();
            IQualifiedNameFilePathConverter converter = comparisonFilePathConverter();
            if (session != null && converter != null
                && node.retrieveComparisonNode() instanceof SolidResourceComparisonNode resource
                && editor.getEditorInput() instanceof IDtComparisonEditorInput input)
            {
                ITypedElement main = spreadsheetSideElement(session, resource, ComparisonSide.MAIN, converter);
                ITypedElement other = spreadsheetSideElement(session, resource, ComparisonSide.OTHER, converter);
                if (main != null || other != null)
                {
                    IComparisonDataSource source = session.getDataSource(ComparisonSide.MAIN);
                    IDtProject project = source != null ? source.getDtProject() : null;
                    if (project == null)
                        project = IrCompareValuesHandler.resolveDtProjectForCompare(
                            CompareTabularDocumentsInIr.resolveWorkspaceFile(main),
                            CompareTabularDocumentsInIr.resolveWorkspaceFile(other));
                    SpreadsheetMergeWindow.openTwoSide(shell, project,
                        new SpreadsheetMergeWindow.Side(input.getMainComparisonSideName(), main),
                        new SpreadsheetMergeWindow.Side(input.getOtherComparisonSideName(), other), false,
                        SpreadsheetMergePlan.savedResult(node), SpreadsheetMergePlan.writer(node, "tree"), node); //$NON-NLS-1$
                    return;
                }
            }
        }
        catch (RuntimeException | LinkageError e)
        {
        }
        ToastNotification.show(SpreadsheetMergeWindow.MENU_LABEL, "Не удалось открыть макет для сравнения"); //$NON-NLS-1$
    }

    private static ITypedElement spreadsheetSideElement(IComparisonSession session, SolidResourceComparisonNode resource,
        ComparisonSide side, IQualifiedNameFilePathConverter converter)
    {
        String link = resource.getSymlink(side);
        if (link == null)
            return null;
        Path path = ComparisonUtils.getFilePathBySymlink(link, resource.getQualifyingType(side), converter);
        IComparisonDataSource source = session.getDataSource(side);
        return path != null && path.getFileName() != null && source != null
            && CompareTabularDocumentsInIr.isMxlxFileName(path.getFileName().toString())
                ? MergeUiUtils.TEMPLATE_TYPED_CREATOR.createTypedElement(path, source) : null;
    }

    private static IQualifiedNameFilePathConverter comparisonFilePathConverter()
    {
        BundleContext context = Global.ourContext();
        ServiceReference<?> reference = context.getServiceReference(IComparisonManager.class);
        Object manager = reference != null ? context.getService(reference) : null;
        Object converter = Global.getField(manager, "qualifiedNameFilePathConverter"); //$NON-NLS-1$
        return converter instanceof IQualifiedNameFilePathConverter c ? c : null;
    }

    private static class CompareConfigCompareInIRHandler extends AbstractHandler {
        @Override
        public Object execute(ExecutionEvent event) throws ExecutionException {
            runCompare(HandlerUtil.getActiveEditor(event), HandlerUtil.getActiveShell(event));
            return null;
        }

        public static void runCompare(IEditorPart editor, Shell shell) {
            ISelection selection = getSelection(editor);
            Object element = ((IStructuredSelection) selection).getFirstElement();
            if (element == null)
                return;
            runCompare(editor, shell, element);
        }

        public static void runCompare(IEditorPart editor, Shell shell, Object element)
        {
            runCompare(editor, shell, element, true);
        }

        public static void runCompare(IEditorPart editor, Shell shell, Object element, boolean connectIfAbsent)
        {
            Path pathMain = getPropertySideFile(editor, element, ComparisonSide.MAIN); // mxlx
            if (pathMain == null)
            {
                if (connectIfAbsent)
                    ToastNotification.show("Сравнение метаданных ИР", "Поддерживаются свойства: ТабличныйДокумент.Макет");
                return;
            }
            Path pathOther = getPropertySideFile(editor, element, ComparisonSide.OTHER); // mxlx
            Path pathAncestor = getPropertySideFile(editor, element, ComparisonSide.COMMON_ANCESTOR); // mxlx
            IComparisonSession compSession = CompareConfigSelectionListener.getSession(editor);
            IDtProject dtProject = compSession.getDataSource(ComparisonSide.MAIN).getDtProject();
            CompareTabularDocumentsInIr.runCompare(dtProject, pathMain, pathOther, pathAncestor, connectIfAbsent);
        }

        /**
         * Узел внешнего свойства с файлом {@code .mxlx} (без записи временных файлов).
         */
        public static boolean isMxlxNode(IEditorPart editor, Object element)
        {
            if (element == null)
                return false;
            try
            {
                String name = resolvePropertyFileName(editor, element, ComparisonSide.MAIN);
                if (CompareTabularDocumentsInIr.isMxlxFileName(name))
                    return true;
                name = resolvePropertyFileName(editor, element, ComparisonSide.OTHER);
                return CompareTabularDocumentsInIr.isMxlxFileName(name);
            }
            catch (Exception e)
            {
                return false;
            }
        }

        public static boolean isTabularDocumentTemplate(IEditorPart editor, Object element)
        {
            return isMxlxNode(editor, element);
        }

        /**
         * Имя файла стороны внешнего свойства (без копирования содержимого).
         */
        public static String resolvePropertyFileName(IEditorPart editor, Object element, ComparisonSide side)
        {
            IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
            if (session == null)
                return null;
            MatchedObjectsComparisonNode matchedNode = CompareConfigSelectionListener.resolveMatchedNode(element);
            if (!(matchedNode instanceof ExternalPropertyComparisonNode))
                return null;
            ExternalPropertyComparisonNode properyNode = (ExternalPropertyComparisonNode) matchedNode;
            BundleContext ctx = Global.ourContext();
            ServiceReference<?> ref = ctx.getServiceReference(IComparisonManager.class);
            Object manager = ctx.getService(ref);
            IQualifiedNameFilePathConverter filePathConverter =
                (IQualifiedNameFilePathConverter) Global.getField(manager, "qualifiedNameFilePathConverter");
            String symlink = properyNode.getSymlink(side);
            if (symlink == null)
                return null;
            String qualifyingType = ((SolidResourceComparisonNode) properyNode).getQualifyingType(side);
            Path relativePath = (Path) ComparisonUtils.getFilePathBySymlink(symlink, qualifyingType, filePathConverter);
            if (relativePath == null || relativePath.getFileName() == null)
                return null;
            return relativePath.getFileName().toString();
        }

        /**
         * Читает содержимое xmxl-файла через {@link ExternalPropertyUtils#getContentStream},
         * сохраняет его во временный файл и возвращает путь к нему.
         * <p>Имя временного файла строится по шаблону {@code tormozit_<side>_<имяФайла>.xmxl},
         * где имя файла берётся из относительного пути, полученного от
         * {@link ComparisonUtils#getFilePathBySymlink}. Это упрощает отладку.
         * @return абсолютный путь к временному файлу, или {@code null} если поток недоступен
         */
        public static Path getPropertySideFile(IEditorPart editor, Object element, ComparisonSide side)
        {
            IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
            MatchedObjectsComparisonNode matchedNode = CompareConfigSelectionListener.resolveMatchedNode(element);
            if (!(matchedNode instanceof ExternalPropertyComparisonNode))
                return null;
            ExternalPropertyComparisonNode properyNode = (ExternalPropertyComparisonNode) matchedNode;
            BundleContext ctx = Global.ourContext();
            ServiceReference<?> ref = ctx.getServiceReference(IComparisonManager.class);
            Object manager = ctx.getService(ref);
            IQualifiedNameFilePathConverter filePathConverter = (IQualifiedNameFilePathConverter) Global.getField(manager, "qualifiedNameFilePathConverter");
            InputStream stream = ExternalPropertyUtils.getContentStream(properyNode, session, side, filePathConverter);
            if (stream == null)
                return null;
            String symlink = properyNode.getSymlink(side);
            String qualifyingType = ((SolidResourceComparisonNode) properyNode).getQualifyingType(side);
            Path relativePath = (Path) ComparisonUtils.getFilePathBySymlink(symlink, qualifyingType, filePathConverter);
            String fileName = relativePath != null ? relativePath.getFileName().toString() : "content.xmxl"; //$NON-NLS-1$
            if (!CompareTabularDocumentsInIr.isMxlxFileName(fileName))
            {
                try { stream.close(); } catch (IOException ignored) {}
                return null;
            }
            String prefix = "tormozit_" + side.name().toLowerCase() + "_"; //$NON-NLS-1$ //$NON-NLS-2$
            String suffix = "_" + fileName; //$NON-NLS-1$
            try {
                Path tempFile = Files.createTempFile(prefix, suffix);
                Files.copy(stream, tempFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                return tempFile;
            } catch (IOException e) {
                return null;
            } finally {
                try { stream.close(); } catch (IOException ignored) {}
            }
        }

        public static ISelection getSelection(IEditorPart editor) {
            ISelection sel = null;
            DtComparisonView view = (DtComparisonView) Global.getField(editor, "comparisonView");
            if (view != null) {
                ComparisonTreeControl treeControl = view.getTreeControl();
                if (treeControl != null) {
                    TreeViewer viewer = treeControl.getTreeViewer();
                    if (viewer != null)
                    {
                        sel = viewer.getSelection();
                    }
                }
            }
            return sel;
        }
    }

    static void openPlainTextComparison(String left, String right, String leftLabel, String rightLabel,
        String title, String logTopic)
    {
        CompareUI.openCompareDialog(new ProjectSettingsFilesHandler.SettingsFileCompareInput(
            left, right, leftLabel, rightLabel, title, "txt") //$NON-NLS-1$
        {
            @Override
            public Control createContents(Composite parent)
            {
                Control contents = super.createContents(parent);
                CompareDialogCurrentLinesHook.attachToDialog(this, contents.getShell(), logTopic);
                return contents;
            }
        });
    }

    /**
     * Двойной клик в дереве сравнения: то же, что клик по шестерёнке настроек
     * объединения ({@code CustomMergeSettingsStatus} ≠ {@code UNAVAILABLE});
     * секция BSL-модуля — диалог модуля с выбором секции;
     * макет табличного документа — «Сравнить в приложении ИР».
     */
    /**
     * Команда «Сравнить модуль как текст» на узле модуля.
     *
     * <p>Нужна из-за {@link BslCompareParseErrorSuppressor}: раньше модуль с синтаксической
     * ошибкой EDT сравнивала как текст сама (см. её ранний выход по непустому
     * {@code Resource.getErrors()}), теперь же он сравнивается структурно — по
     * восстановленному после ошибки AST. Команда возвращает пользователю прежний способ
     * посмотреть на модуль целиком, если структурному разбору в конкретном случае доверия нет.
     *
     * <p>Пункт показывается на двустороннем узле модуля, который EDT сравнила структурно:
     * если структуры и так нет ({@code isParseModuleStructure() == false} — в том числе когда
     * разбор оборвался и подавление не сработало, см. {@link BslAstCompleteness}), модуль уже
     * сравнивается текстом и предлагать нечего.
     */
    private static final class BslModuleTextCompareHandler
    {
        private static final String TAG = "CompareConfig"; //$NON-NLS-1$
        private static final String ITEM_TEXT = "Сравнить модуль как текст"; //$NON-NLS-1$
        private static final String TOAST_TITLE = "Сравнение модуля"; //$NON-NLS-1$

        private BslModuleTextCompareHandler()
        {
        }

        /** Двусторонний узел BSL-модуля из элемента дерева, иначе {@code null}. */
        static BslModuleComparisonNode resolveModule(Object element)
        {
            if (!(element instanceof IPartialModelNode node))
                return null;
            ComparisonNode comparisonNode = node.retrieveComparisonNode();
            return comparisonNode instanceof BslModuleComparisonNode module && !module.isOneSideNode()
                ? module : null;
        }

        static boolean isApplicable(Object element)
        {
            BslModuleComparisonNode module = resolveModule(element);
            return module != null && module.isParseModuleStructure();
        }

        static void open(IEditorPart editor, Object element)
        {
            BslModuleComparisonNode module = resolveModule(element);
            IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
            if (module == null || session == null)
                return;
            IQualifiedNameFilePathConverter converter = comparisonFilePathConverter();
            if (converter == null)
            {
                ToastNotification.show(TOAST_TITLE, "Не удалось получить доступ к файлам модуля", 5000); //$NON-NLS-1$
                return;
            }
            try
            {
                String mainText = readContent(module, session, ComparisonSide.MAIN, converter);
                String otherText = readContent(module, session, ComparisonSide.OTHER, converter);
                String fileName = moduleFileName(module);
                ProjectSettingsFilesHandler.SettingsFileCompareInput input =
                    new ProjectSettingsFilesHandler.SettingsFileCompareInput(mainText, otherText,
                        ProjectSettingsFilesHandler.sideLabel(editor, true),
                        ProjectSettingsFilesHandler.sideLabel(editor, false), fileName);
                CompareUI.openCompareDialog(input);
            }
            catch (Exception e)
            {
                Global.logError(TAG, "openModuleTextCompare", e); //$NON-NLS-1$
                ToastNotification.show(TOAST_TITLE, "Не удалось открыть сравнение: " + e.getMessage(), 5000); //$NON-NLS-1$
            }
        }

        private static String readContent(BslModuleComparisonNode module, IComparisonSession session,
            ComparisonSide side, IQualifiedNameFilePathConverter converter)
        {
            BslModuleContentInfo info = BslCompareUtils.readBslModuleContentInfo(module, session, side, true,
                converter);
            String content = info != null ? info.getContent() : null;
            return content != null ? content : ""; //$NON-NLS-1$
        }

        /** Из symlink модуля («…/Модуль») берём последний сегмент — им подписываем сравнение. */
        private static String moduleFileName(BslModuleComparisonNode module)
        {
            String symlink = module.getMainSymlink() != null ? module.getMainSymlink() : module.getOtherSymlink();
            if (symlink == null || symlink.isBlank())
                return "Модуль.bsl"; //$NON-NLS-1$
            int slash = Math.max(symlink.lastIndexOf('/'), symlink.lastIndexOf('.'));
            String name = slash >= 0 && slash < symlink.length() - 1 ? symlink.substring(slash + 1) : symlink;
            return name + ".bsl"; //$NON-NLS-1$
        }

    }

    /**
     * Равный текст метода — фон равных строк, даже при переносе в другую область.
     * EDT объединяет флаги текста и родительского препроцессора; флаги модели,
     * пометки и правила объединения здесь не меняем. Текст берём по штатным
     * ComparisonRegions, включая сигнатуру и комментарии, а не по имени метода.
     */
    private static final class CompareConfigMethodColors
    {
        private static final String KEY = "tormozit.compareConfigMethodColors"; //$NON-NLS-1$
        // Значения не держат сессию: закрытая сессия освобождается вместе с кэшем.
        private static final Map<IComparisonSession, SessionCache> SESSION_CACHES = new java.util.WeakHashMap<>();
        private final Tree tree;
        private TreeViewer viewer;
        private IComparisonSession session;
        private SessionCache cache;

        private CompareConfigMethodColors(Tree tree)
        {
            this.tree = tree;
        }

        static void install(Tree tree)
        {
            if (tree.getData(KEY) != null)
                return;
            CompareConfigMethodColors support = new CompareConfigMethodColors(tree);
            tree.setData(KEY, support);
            for (TreeColumn column : tree.getColumns())
            {
                if (!(column.getData("org.eclipse.jface.columnViewer") instanceof ViewerColumn viewerColumn)) //$NON-NLS-1$
                    continue;
                Object provider = Global.invoke(viewerColumn, "getLabelProvider"); //$NON-NLS-1$
                if (viewerColumn.getViewer() instanceof TreeViewer treeViewer)
                    support.viewer = treeViewer;
                if (provider instanceof DelegatingStyledCellLabelProvider styled)
                {
                    viewerColumn.setLabelProvider(new MethodStyledColumnLabelProvider(styled, support));
                }
                else if (provider instanceof ColumnLabelProvider plain)
                {
                    viewerColumn.setLabelProvider(new MethodColumnLabelProvider(plain, support));
                }
            }
            support.installFirstColumnBackground();
            Listener focusChanged = event ->
            {
                // Нативная обработка смены фокуса должна закончиться до перерисовки.
                tree.getDisplay().asyncExec(() ->
                {
                    if (!tree.isDisposed())
                        tree.redraw();
                });
            };
            tree.addListener(SWT.FocusIn, focusChanged);
            tree.addListener(SWT.FocusOut, focusChanged);
            tree.addDisposeListener(event ->
            {
                if (support.cache != null)
                    support.cache.trees.remove(tree);
            });
            support.refreshColors();
        }

        /** EDT хранит отдельный провайдер фона первой ячейки в обработчике пометок. */
        private void installFirstColumnBackground()
        {
            String listenerClass = "com._1c.g5.v8.dt.compare.ui.editor.ComparisonTreeControl$CheckboxEraseListener"; //$NON-NLS-1$
            for (Listener listener : tree.getListeners(SWT.EraseItem))
            {
                if (!listenerClass.equals(listener.getClass().getName()))
                    continue;
                Object control = Global.getField(listener, "this$0"); //$NON-NLS-1$
                Object provider = Global.getField(control, "firstColumnLabelProvider"); //$NON-NLS-1$
                if (control instanceof ComparisonTreeControl && provider instanceof ColumnLabelProvider original)
                {
                    MethodColumnLabelProvider replacement = new MethodColumnLabelProvider(original, this);
                    Global.setFieldForce(control, "firstColumnLabelProvider", replacement); //$NON-NLS-1$
                }
            }
            // Сохраняем порядок слушателей: обработчик EDT должен остаться перед JFace.
            for (int eventType : new int[] { SWT.EraseItem, SWT.PaintItem })
            {
                Listener[] listeners = tree.getListeners(eventType);
                boolean found = false;
                for (Listener listener : listeners)
                    found |= listenerClass.equals(listener.getClass().getName());
                if (!found)
                    continue;
                for (Listener listener : listeners)
                    tree.removeListener(eventType, listener);
                for (Listener listener : listeners)
                {
                    if (!listenerClass.equals(listener.getClass().getName()))
                    {
                        tree.addListener(eventType, listener);
                        continue;
                    }
                    tree.addListener(eventType, event ->
                    {
                        // EDT выбирает голубой цвет по SELECTED без проверки фокуса.
                        // На неактивном дереве оставляем выделение штатному SWT.
                        boolean nativeSelection = event.index == 0 && !tree.isFocusControl()
                            && (event.detail & SWT.SELECTED) != 0;
                        if (nativeSelection)
                            event.detail &= ~SWT.SELECTED;
                        try
                        {
                            listener.handleEvent(event);
                        }
                        finally
                        {
                            if (nativeSelection)
                                event.detail |= SWT.SELECTED;
                        }
                    });
                }
            }
        }

        /** Обновляем свойства уже созданных ячеек через провайдер, без своей отрисовки. */
        private void refreshColors()
        {
            if (viewer == null || tree.isDisposed())
                return;
            List<Object> elements = new ArrayList<>();
            collectItems(tree.getItems(), elements);
            viewer.update(elements.toArray(), null);
        }

        private static void collectItems(TreeItem[] items, List<Object> elements)
        {
            for (TreeItem item : items)
            {
                if (item.getData() != null)
                    elements.add(item.getData());
                collectItems(item.getItems(), elements);
            }
        }

        private boolean isEqualMethod(Object element)
        {
            if (!(element instanceof IPartialModelNode partial)
                || partial.getStatus() == ComparisonNodeStatus.UNFINISHED
                || partial.getStatus() == ComparisonNodeStatus.HAS_UNFINISHED_CHILDREN
                || !(partial.retrieveComparisonNode() instanceof BslModuleSectionComparisonNode section)
                || !isMethod(section) || section.getMainSymlink() == null || section.getOtherSymlink() == null)
                return false;
            IComparisonSession current = partial.getComparisonSession();
            if (current == null)
                return false;
            if (current != session)
            {
                if (cache != null)
                    cache.trees.remove(tree);
                session = current;
                cache = SESSION_CACHES.computeIfAbsent(current,
                    key -> new SessionCache(key, tree.getDisplay()));
                cache.trees.add(tree);
            }
            ComparisonNode parent = section.getParent();
            while (parent != null && !(parent instanceof BslModuleComparisonNode))
                parent = parent.getParent();
            if (parent instanceof BslModuleComparisonNode module && cache.loadedModules.add(module.bmGetId()))
                cache.load(module.bmGetId(), current);
            return Boolean.TRUE.equals(cache.equalMethods.get(section.bmGetId()));
        }

        /** Первая колонка сохраняет стандартный styled-провайдер JFace и его выделение. */
        private static final class MethodStyledColumnLabelProvider extends DelegatingStyledCellLabelProvider
        {
            private final CompareConfigMethodColors support;

            MethodStyledColumnLabelProvider(DelegatingStyledCellLabelProvider original,
                CompareConfigMethodColors support)
            {
                super(original.getStyledStringProvider());
                this.support = support;
            }

            @Override
            protected StyledString getStyledText(Object element)
            {
                var styled = super.getStyledText(element);
                String label = CommonNodeAlphabeticSorter.comparisonFolderLabel(element, styled.getString());
                // У штатных виртуальных папок getStyledText возвращает строку без стилей.
                return styled.getString().equals(label) ? styled : new StyledString(label);
            }

            @Override
            public Color getBackground(Object element)
            {
                // null наследует фон TreeItem; равной ячейке нужен явный фон дерева.
                return support.isEqualMethod(element) ? support.tree.getBackground() : super.getBackground(element);
            }
        }

        /** Остальные колонки сохраняют текст, изображения, шрифты и подсказки EDT. */
        private static final class MethodColumnLabelProvider extends ColumnLabelProvider
        {
            private final ColumnLabelProvider original;
            private final CompareConfigMethodColors support;

            MethodColumnLabelProvider(ColumnLabelProvider original, CompareConfigMethodColors support)
            {
                this.original = original;
                this.support = support;
            }

            @Override
            public void update(ViewerCell cell)
            {
                original.update(cell);
                if (cell.getColumnIndex() == 0)
                    cell.setText(CommonNodeAlphabeticSorter.comparisonFolderLabel(cell.getElement(), cell.getText()));
                if (support.isEqualMethod(cell.getElement()))
                    cell.setBackground(support.tree.getBackground());
            }

            @Override
            public String getText(Object element) { return original.getText(element); }

            @Override
            public Image getImage(Object element) { return original.getImage(element); }

            @Override
            public String getToolTipText(Object element) { return original.getToolTipText(element); }

            @Override
            public Color getForeground(Object element) { return original.getForeground(element); }

            @Override
            public Color getBackground(Object element)
            {
                return support.isEqualMethod(element) ? support.tree.getBackground() : original.getBackground(element);
            }

            @Override
            public void dispose()
            {
                original.dispose();
                super.dispose();
            }
        }

        /** Один результат и одна фоновая задача для всех деревьев одной сессии. */
        private static final class SessionCache
        {
            private final Display display;
            private final Map<Long, Boolean> equalMethods = new java.util.HashMap<>();
            private final Set<Long> loadedModules = new HashSet<>();
            private final Set<Job> jobs = new HashSet<>();
            private final Set<Tree> trees = Collections.newSetFromMap(new IdentityHashMap<>());
            private int generation;

            SessionCache(IComparisonSession session, Display display)
            {
                this.display = display;
                session.addComparisonTreeListener(events ->
                {
                    if (display.isDisposed() || events.isEmpty())
                        return;
                    display.asyncExec(() ->
                    {
                        generation++;
                        for (Job job : jobs)
                            job.cancel();
                        jobs.clear();
                        loadedModules.clear();
                        equalMethods.clear();
                        redrawTrees();
                    });
                });
            }

            private void redrawTrees()
            {
                for (Tree tree : trees)
                    if (!tree.isDisposed() && tree.getData(KEY) instanceof CompareConfigMethodColors support)
                        support.refreshColors();
            }

            private void load(long moduleId, IComparisonSession current)
            {
                int expectedGeneration = generation;
                Job job = new Job("Сравнение текста методов") //$NON-NLS-1$
                {
                    @Override
                    protected IStatus run(IProgressMonitor monitor)
                    {
                        Map<Long, Boolean> result = new java.util.HashMap<>();
                        try
                        {
                            current.runComparisonTreeReadonlyTask(new AbstractBmTask<Void>(getName())
                            {
                                @Override
                                public Void execute(IBmTransaction transaction, IProgressMonitor progressMonitor)
                                {
                                    if (monitor.isCanceled()
                                        || !(current.getNode(moduleId) instanceof BslModuleComparisonNode module))
                                        return null;
                                    IQualifiedNameFilePathConverter converter = comparisonFilePathConverter();
                                    if (converter == null)
                                        return null;
                                    BslModuleContentInfo main = BslCompareUtils.readBslModuleContentInfo(
                                        module, current, ComparisonSide.MAIN, true, converter);
                                    BslModuleContentInfo other = BslCompareUtils.readBslModuleContentInfo(
                                        module, current, ComparisonSide.OTHER, true, converter);
                                    // Ошибка чтения или бинарный модуль не означают равенство.
                                    if (main == null || other == null || main.isBinary() || other.isBinary()
                                        || main.getContent() == null || other.getContent() == null)
                                        return null;
                                    ComparedObjects<IDocument> documents = new ComparedObjects<>(
                                        new Document(main.getContent()), new Document(other.getContent()), null);
                                    collect(module, documents, result, monitor);
                                    return null;
                                }
                            });
                        }
                        catch (Exception exception)
                        {
                            // Ошибка чтения не подтверждает равенство методов.
                        }
                        if (display.isDisposed())
                            return Status.CANCEL_STATUS;
                        display.asyncExec(() ->
                        {
                            jobs.remove(this);
                            if (expectedGeneration != generation || monitor.isCanceled())
                                return;
                            equalMethods.putAll(result);
                            redrawTrees();
                        });
                        return Status.OK_STATUS;
                    }
                };
                jobs.add(job);
                job.setSystem(true);
                job.schedule();
            }
        }

        private static boolean isMethod(BslModuleSectionComparisonNode section)
        {
            return section.getSectionType() == BslModuleSectionType.PROCEDURE
                || section.getSectionType() == BslModuleSectionType.FUNCTION;
        }

        private static void collect(ComparisonNode node, ComparedObjects<IDocument> documents,
            Map<Long, Boolean> result, IProgressMonitor monitor)
        {
            if (monitor.isCanceled())
                return;
            if (node instanceof BslModuleSectionComparisonNode section && isMethod(section)
                && section.getMainSymlink() != null && section.getOtherSymlink() != null)
            {
                try
                {
                    String main = methodText(section, documents, ComparisonSide.MAIN);
                    String other = methodText(section, documents, ComparisonSide.OTHER);
                    result.put(section.bmGetId(), main != null && main.equals(other));
                }
                catch (BadLocationException exception)
                {
                    // Некорректные границы текста не подтверждают равенство метода.
                }
            }
            for (ComparisonNode child : node.getChildren())
                collect(child, documents, result, monitor);
        }

        private static String methodText(BslModuleSectionComparisonNode section,
            ComparedObjects<IDocument> documents, ComparisonSide side) throws BadLocationException
        {
            if (section.getSymlink(side) == null)
                return null;
            if (!section.getComparisonRegions().isEmpty())
                return BslCompareUtils.getSectionContent(section, documents, side);
            // При раздельном сравнении сигнатуры и тела EDT хранит текст в дочерних секциях.
            if (section.getChildren().isEmpty())
                return null;
            StringBuilder text = new StringBuilder();
            for (BslModuleSectionComparisonNode child : section.getChildren())
            {
                String part = methodText(child, documents, side);
                if (part == null)
                    return null;
                text.append(part);
            }
            return text.toString();
        }
    }

    private static final class CompareConfigOpenModuleMergeHandler
    {
        private static final String TAG = "CompareConfig"; //$NON-NLS-1$
        private static final String DIALOG_CLASS_SNIPPET =
            "CompareBslModuleWithParsingModuleStructureDialog"; //$NON-NLS-1$
        private static final String SHELL_PATCHED_KEY = "tormozit.moduleMergeSectionPatched"; //$NON-NLS-1$
        private static final String DBL_CLICK_HOOKED = "tormozit.compareConf.dblClickHooked"; //$NON-NLS-1$

        private static volatile BslModuleSectionComparisonNode pendingSection;

        static void install(Display display)
        {
            display.addFilter(SWT.Show, event ->
            {
                if (!(event.widget instanceof Shell))
                    return;
                Shell shell = (Shell) event.widget;
                Object dialog = shell.getData();
                if (dialog == null)
                    return;
                if (!dialog.getClass().getName().contains(DIALOG_CLASS_SNIPPET))
                    return;

                // createDialogArea уже создал comparisonView до показа Shell.
                // Окраска нужна при любом открытии, независимо от перехода к методу.
                DtComparisonView view = getDialogComparisonView(dialog);
                ComparisonTreeControl treeControl = view != null ? view.getTreeControl() : null;
                TreeViewer viewer = treeControl != null ? treeControl.getTreeViewer() : null;
                if (viewer != null && !viewer.getTree().isDisposed())
                {
                    CommonNodeAlphabeticSorter.installMethodOrderToggle(viewer);
                    CompareConfigMethodColors.install(viewer.getTree());
                    viewer.getTree().redraw();
                }

                if (pendingSection == null || shell.getData(SHELL_PATCHED_KEY) != null)
                    return;
                shell.setData(SHELL_PATCHED_KEY, Boolean.TRUE);
                final BslModuleSectionComparisonNode section = pendingSection;
                scheduleSelectSectionInDialog(shell, dialog, section);
            });
        }

        private static final int SECTION_SELECT_MAX_ATTEMPTS = 40;
        private static final int SECTION_SELECT_DELAY_MS = 50;

        private static void scheduleSelectSectionInDialog(Shell shell, Object dialog,
                BslModuleSectionComparisonNode section)
        {
            scheduleSelectSectionAttempt(shell, dialog, section, 0);
        }

        private static void scheduleSelectSectionAttempt(Shell shell, Object dialog,
                BslModuleSectionComparisonNode section, int attempt)
        {
            if (section == null || dialog == null)
                return;
            if (attempt >= SECTION_SELECT_MAX_ATTEMPTS)
                return;
            shell.getDisplay().timerExec(attempt == 0 ? 100 : SECTION_SELECT_DELAY_MS, () ->
            {
                if (trySelectSectionInDialog(dialog, section))
                    return;
                scheduleSelectSectionAttempt(shell, dialog, section, attempt + 1);
            });
        }

        private static DtComparisonView getDialogComparisonView(Object dialog)
        {
            Object view = Global.invoke(dialog, "getComparisonView"); //$NON-NLS-1$
            if (view instanceof DtComparisonView)
                return (DtComparisonView) view;
            view = Global.getField(dialog, "comparisonView"); //$NON-NLS-1$
            return view instanceof DtComparisonView ? (DtComparisonView) view : null;
        }

        static void attachDoubleClickListener(IEditorPart editor, Tree tree)
        {
            if (Boolean.TRUE.equals(tree.getData(DBL_CLICK_HOOKED)))
                return;
            tree.setData(DBL_CLICK_HOOKED, Boolean.TRUE);
            RightsDialogFilterHook.attachCompareTreeWatch(tree);
            tree.addListener(SWT.MouseDoubleClick, event ->
            {
                if (event.button != 1)
                    return;
                Object fromClick = resolveElementAt(tree, event.x, event.y);
                Object element = fromClick != null ? fromClick : selectionElement(editor);
                onDoubleClick(editor, tree, element);
            });
        }

        static void onDoubleClick(IEditorPart editor, Tree tree, Object element)
        {
            if (element == null)
                return;
            try
            {
                BslModuleSectionComparisonNode sectionNode = resolveSectionComparisonNode(element);
                if (sectionNode != null)
                {
                    ExternalPropertyPartialModelNode moduleNode = findParentModuleNode(element);
                    if (moduleNode == null)
                    {
                        return;
                    }
                    openModuleMergeForNode(editor, moduleNode, sectionNode, tree.getShell());
                    return;
                }

                if (ProjectSettingsFilesHandler.tryHandle(editor, element, tree.getShell()))
                    return;

                if (element instanceof IPartialModelNode node && hasMergeSettings(node))
                {
                    openMergeSettings(editor, node, tree.getShell());
                    return;
                }

                if (CompareConfigCompareInIRHandler.isTabularDocumentTemplate(editor, element))
                {
                    CompareConfigCompareInIRHandler.runCompare(editor, tree.getShell(), element, false);
                    return;
                }
            }
            catch (Exception e)
            {
                Global.logError(TAG, "doubleClick", e); //$NON-NLS-1$
            }
        }

        /** Как колонка шестерёнки: иконка есть при статусе ≠ {@code UNAVAILABLE}. */
        private static boolean hasMergeSettings(IPartialModelNode node)
        {
            CustomMergeSettingsStatus status = node.getCustomMergeSettingsStatus();
            return status != null && status != CustomMergeSettingsStatus.UNAVAILABLE;
        }

        private static Object selectionElement(IEditorPart editor)
        {
            ISelection selection = CompareConfigOpenObjectHandler.getSelection(editor);
            if (!(selection instanceof IStructuredSelection))
                return null;
            return ((IStructuredSelection) selection).getFirstElement();
        }

        private static Object resolveElementAt(Tree tree, int x, int y)
        {
            TreeItem item = itemAt(tree, x, y);
            return item != null ? item.getData() : null;
        }

        private static TreeItem itemAt(Tree tree, int x, int y)
        {
            TreeItem item = tree.getItem(new Point(x, y));
            if (item != null)
                return item;
            for (TreeItem root : tree.getItems())
            {
                TreeItem found = findItemAt(root, x, y);
                if (found != null)
                    return found;
            }
            return null;
        }

        private static TreeItem findItemAt(TreeItem item, int x, int y)
        {
            for (int col = 0; col < item.getParent().getColumnCount(); col++)
            {
                if (item.getBounds(col).contains(x, y))
                    return item;
            }
            if (item.getExpanded())
            {
                for (TreeItem child : item.getItems())
                {
                    TreeItem found = findItemAt(child, x, y);
                    if (found != null)
                        return found;
                }
            }
            return null;
        }

        private static void openModuleMergeForNode(IEditorPart editor,
                ExternalPropertyPartialModelNode moduleNode,
                BslModuleSectionComparisonNode section, Shell shell)
        {
            ComparisonNode moduleComparison = moduleNode.retrieveComparisonNode();
            if (!(moduleComparison instanceof BslModuleComparisonNode))
                return;

            BslModuleComparisonNode bslModule = (BslModuleComparisonNode) moduleComparison;
            boolean selectSection = section != null && bslModule.isParseModuleStructure();
            pendingSection = selectSection ? section : null;
            try
            {
                openMergeSettings(editor, moduleNode, shell);
            }
            finally
            {
                pendingSection = null;
            }
        }

        private static BslModuleSectionComparisonNode resolveSectionComparisonNode(Object element)
        {
            if (!(element instanceof IPartialModelNode))
                return null;
            ComparisonNode cn = ((IPartialModelNode) element).retrieveComparisonNode();
            return cn instanceof BslModuleSectionComparisonNode
                ? (BslModuleSectionComparisonNode) cn : null;
        }

        private static ExternalPropertyPartialModelNode findParentModuleNode(Object element)
        {
            Object current = element;
            while (current instanceof IPartialModelNode)
            {
                IPartialModelNode node = (IPartialModelNode) current;
                if (node instanceof ExternalPropertyPartialModelNode)
                {
                    ComparisonNode cn = node.retrieveComparisonNode();
                    if (cn instanceof BslModuleComparisonNode)
                        return (ExternalPropertyPartialModelNode) node;
                }
                current = node.getParent();
            }
            return null;
        }

        /**
         * То же, что клик по шестерёнке: {@link PartialModelController#editMergeSettings}
         * (как {@code DtComparisonEditor} → {@code mergeSettingsClicked}).
         */
        private static void openMergeSettings(IEditorPart editor, IPartialModelNode node, Shell shell)
        {
            if (ComparisonRefresh.blocks(editor, node))
            {
                ComparisonRefresh.notifyOpenBlocked(editor);
                return;
            }
            Object artifacts = resolveComparisonArtifacts(editor, node);
            if (artifacts == null)
                return;

            Object partialModel = Global.call(artifacts, "getPartialModel"); //$NON-NLS-1$
            IComparisonSession session = (IComparisonSession) Global.call(artifacts, "getSession"); //$NON-NLS-1$
            PartialModelController pmc =
                (PartialModelController) Global.getField(editor, "partialModelController"); //$NON-NLS-1$
            DtComparisonView view = (DtComparisonView) Global.getField(editor, "comparisonView"); //$NON-NLS-1$

            if (partialModel == null || session == null || pmc == null || view == null)
            {
                return;
            }

            boolean canMerge = Boolean.TRUE.equals(Global.getField(editor, "canMerge")); //$NON-NLS-1$
            boolean readOnly = view.isReadOnly() || !canMerge;

            Object editorInput = Global.getField(editor, "dtComparisonEditorInput"); //$NON-NLS-1$
            String mainSideName = editorInput != null
                ? (String) Global.call(editorInput, "getMainComparisonSideName") : null; //$NON-NLS-1$
            String otherSideName = editorInput != null
                ? (String) Global.call(editorInput, "getOtherComparisonSideName") : null; //$NON-NLS-1$

            ISelectionProviderDelegate selectionDelegate =
                (ISelectionProviderDelegate) Global.getField(editor, "selectionProviderDelegate"); //$NON-NLS-1$
            ResourceManager resourceManager =
                (ResourceManager) Global.getField(editor, "resourceManager"); //$NON-NLS-1$

            Color colorHasDiffs = view.getColorHasDiffs();
            Color colorOnlyMain = view.getColorOnlyMain();
            Color colorOnlyOther = view.getColorOnlyOther();

            RightsDialogFilterHook.runWhileBlocking(() -> pmc.editMergeSettings(
                (IPartialModel) partialModel,
                node,
                session,
                shell,
                readOnly,
                colorHasDiffs,
                colorOnlyMain,
                colorOnlyOther,
                mainSideName,
                otherSideName,
                view,
                selectionDelegate,
                resourceManager));
        }

        /**
         * Находит {@code ComparisonArtifacts} редактора для узла partial model
         * (как {@code DtComparisonEditor.getComparisonArtifacts}, без двусмысленного {@link Global#invoke}).
         */
        private static Object resolveComparisonArtifacts(IEditorPart editor, IPartialModelNode node)
        {
            IPartialModelNode nodeForSession = normalizeNodeForSessionLookup(node);
            IComparisonSession session = nodeForSession != null
                ? nodeForSession.getComparisonSession() : null;
            int sessionId = session != null ? session.getId() : -1;

            Object listObj = Global.getField(editor, "comparisonArtifactsList"); //$NON-NLS-1$
            if (!(listObj instanceof List))
                return null;
            List<?> artifactsList = (List<?>) listObj;

            if (session != null)
            {
                for (Object artifact : artifactsList)
                {
                    Object artSession = Global.call(artifact, "getSession"); //$NON-NLS-1$
                    if (artSession instanceof IComparisonSession
                            && ((IComparisonSession) artSession).getId() == sessionId)
                    {
                        ensurePartialModelForArtifact(editor, artifact);
                        return artifact;
                    }
                }
            }

            long nodeId = node.getNodeId();
            for (Object artifact : artifactsList)
            {
                ensurePartialModelForArtifact(editor, artifact);
                Object partialModel = Global.call(artifact, "getPartialModel"); //$NON-NLS-1$
                if (!(partialModel instanceof IPartialModel))
                    continue;
                if (((IPartialModel) partialModel).getDirectNode(nodeId) != null)
                    return artifact;
            }

            return null;
        }

        private static IPartialModelNode normalizeNodeForSessionLookup(IPartialModelNode node)
        {
            if (node == null)
                return null;
            if (node instanceof VirtualFolderPartialModelNode)
            {
                IDirectPartialModelNode direct =
                    ((VirtualFolderPartialModelNode) node).getClosestDirectParent();
                return direct;
            }
            return node;
        }

        private static void ensurePartialModelForArtifact(IEditorPart editor, Object artifact)
        {
            if (Global.call(artifact, "getPartialModel") != null) //$NON-NLS-1$
                return;
            Global.invokeVoid(editor, "createPartialModelForArtifact", artifact); //$NON-NLS-1$
        }

        private static boolean trySelectSectionInDialog(Object dialog,
                BslModuleSectionComparisonNode section)
        {
            if (section == null || dialog == null)
                return false;

            DtComparisonView view = getDialogComparisonView(dialog);
            if (view == null)
                return false;

            ComparisonTreeControl treeControl = view.getTreeControl();
            if (treeControl == null)
                return false;

            TreeViewer viewer = treeControl.getTreeViewer();
            if (viewer == null)
                return false;

            Object node = findPartialModelNode(viewer, section);
            if (node == null)
                return false;

            viewer.setSelection(new StructuredSelection(node), true);
            viewer.reveal(node);
            Global.invokeVoid(dialog, "nodeSelectionChanged", node); //$NON-NLS-1$
            return true;
        }

        private static Object findPartialModelNode(TreeViewer viewer, BslModuleSectionComparisonNode target)
        {
            ITreeContentProvider cp = (ITreeContentProvider) viewer.getContentProvider();
            if (cp == null)
                return null;
            Object input = viewer.getInput();
            if (input == null)
                return null;
            for (Object root : cp.getElements(input))
            {
                Object found = findInSubtree(cp, root, target);
                if (found != null)
                    return found;
            }
            return null;
        }

        private static boolean sectionNodesMatch(BslModuleSectionComparisonNode a,
                BslModuleSectionComparisonNode b)
        {
            if (a == b)
                return true;
            if (a == null || b == null)
                return false;
            if (a instanceof com._1c.g5.v8.bm.core.IBmObject
                    && b instanceof com._1c.g5.v8.bm.core.IBmObject)
            {
                long idA = ((com._1c.g5.v8.bm.core.IBmObject) a).bmGetId();
                long idB = ((com._1c.g5.v8.bm.core.IBmObject) b).bmGetId();
                if (idA > 0 && idA == idB)
                    return true;
            }
            if (a.getSectionType() != b.getSectionType())
                return false;
            // У одностороннего узла имя заполнено только на своей стороне,
            // поэтому сверяем все три имени, а не только основное.
            return namesEqual(a.getMainName(), b.getMainName())
                || namesEqual(a.getOtherName(), b.getOtherName())
                || namesEqual(a.getAncestorName(), b.getAncestorName());
        }

        private static boolean namesEqual(String a, String b)
        {
            return a != null && a.equals(b);
        }

        private static Object findInSubtree(ITreeContentProvider cp, Object element,
                BslModuleSectionComparisonNode target)
        {
            if (element instanceof IPartialModelNode)
            {
                ComparisonNode cn = ((IPartialModelNode) element).retrieveComparisonNode();
                if (cn instanceof BslModuleSectionComparisonNode
                        && sectionNodesMatch((BslModuleSectionComparisonNode) cn, target))
                    return element;
            }
            if (!cp.hasChildren(element))
                return null;
            for (Object child : cp.getChildren(element))
            {
                Object found = findInSubtree(cp, child, target);
                if (found != null)
                    return found;
            }
            return null;
        }

    }

    private static class CompareConfigExpandHandler extends AbstractHandler
    {
        private static final String LOG_TAG = "CompareConfigExpand"; //$NON-NLS-1$
        private static Method retrieveMethodCache = null;
        /** Число узлов, пройденных последним обходом (для журнала; только UI-поток). */
        private static int visitedCount;

        @Override
        public Object execute(ExecutionEvent event) throws ExecutionException
        {
            return null;
        }

        public static Object expand(IEditorPart editor, CompareConfigExpandMode mode)
        {
            AbstractTreeViewer viewer = getTreeViewer(editor);
            if (viewer == null) return null;

            ITreeContentProvider cp = (ITreeContentProvider) viewer.getContentProvider();
            if (cp == null) return null;

            ISelection selection = viewer.getSelection();

            Set<Object> toExpand = new HashSet<>();

            visitedCount = 0;
            long t0 = System.nanoTime();
            for (Object root : cp.getElements(viewer.getInput()))
            {
                try
                {
                    collectElementsToExpand(cp, root, mode, toExpand, viewer);
                }
                catch (RuntimeException e)
                {
                    Global.logError("CompareConfig", "collectElementsToExpand", e); //$NON-NLS-1$ //$NON-NLS-2$
                }
            }
            long t1 = System.nanoTime();
            applyExpandedState(viewer, () ->
            {
                viewer.collapseAll();
                viewer.setExpandedElements(toExpand.toArray());
            });
            logTiming("expand", mode, toExpand.size(), t0, t1); //$NON-NLS-1$

            if (selection != null && !selection.isEmpty())
            {
                viewer.setSelection(selection, true);
            }
            return null;
        }

        /**
         * Как {@link #expand(IEditorPart, CompareConfigExpandMode)}, но только поддерево
         * {@code root}: уже развёрнутые соседние ветки не сворачиваются.
         * Добавленный/удалённый корень не разворачивается (нативный плюсик мог уже открыть уровень).
         */
        static void expandSubtree(AbstractTreeViewer viewer, Object root, CompareConfigExpandMode mode)
        {
            if (root == null || viewer == null)
                return;
            if (!(viewer.getContentProvider() instanceof ITreeContentProvider cp))
                return;

            Set<Object> toExpand = new HashSet<>();
            visitedCount = 0;
            long t0 = System.nanoTime();
            try
            {
                collectElementsToExpand(cp, root, mode, toExpand, viewer);
            }
            catch (RuntimeException e)
            {
                Global.logError("CompareConfig", "collectElementsToExpand", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
            boolean skipAddedRoot = mode == CompareConfigExpandMode.toBothElement && isAddedOrDeleted(root);
            if (toExpand.isEmpty() && !skipAddedRoot)
                return;

            long t1 = System.nanoTime();
            applyExpandedState(viewer, () ->
            {
                if (skipAddedRoot)
                    viewer.setExpandedState(root, false);
                for (Object element : toExpand)
                    viewer.setExpandedState(element, true);
            });
            logTiming("expandSubtree", mode, toExpand.size(), t0, t1); //$NON-NLS-1$
        }

        /** Одна строка в журнал «Комфорт»: обход модели и разворот в дереве. */
        private static void logTiming(String op, CompareConfigExpandMode mode, int expanded,
                long collectStart, long applyStart)
        {
            if (!Global.isLogEnabled())
                return;
            long now = System.nanoTime();
            Global.log(LOG_TAG, op + " " + mode //$NON-NLS-1$
                + ": пройдено " + visitedCount + ", развёрнуто " + expanded //$NON-NLS-1$ //$NON-NLS-2$
                + ", обход " + (applyStart - collectStart) / 1_000_000 + " мс" //$NON-NLS-1$ //$NON-NLS-2$
                + ", разворот " + (now - applyStart) / 1_000_000 + " мс"); //$NON-NLS-1$ //$NON-NLS-2$
        }

        /**
         * Рекурсивно собирает список узлов для раскрытия.
         * Обходятся только узлы, видимые при текущих фильтрах дерева: скрытый узел
         * отсекает всё поддерево. Обход модели — по content provider, без вызовов вьювера.
         * Для «До измененных» неизменённые объекты не обходятся ({@code hasChanged}),
         * {@code getChildren} не материализует формы и реквизиты.
         * Для «До помеченных» спускаемся по помеченным узлам до листьев;
         * непомеченные поддеревья не обходятся.
         */
        private static void collectElementsToExpand(ITreeContentProvider cp, Object element,
                CompareConfigExpandMode mode, Set<Object> toExpand, AbstractTreeViewer viewer)
        {
            visitedCount++;
            if (!cp.hasChildren(element)
                    || mode == CompareConfigExpandMode.toBothElement && isAddedOrDeleted(element)
                    || mode == CompareConfigExpandMode.toObject && isObject(element)
                    || mode == CompareConfigExpandMode.toMarked && !isMarked(element)
                    || mode == CompareConfigExpandMode.toBothElement && skipUnchangedForExpandToChanged(element))
                return;

            // Скрытый отбором узел скрывает и всё своё поддерево — туда не спускаемся
            // (как collectLeaves). Иначе при узком отборе обходится вся модель сравнения.
            if (!CompareConfigSearchDialogHook.isNodeMatchFilters(element, viewer))
                return;
            toExpand.add(element);
            Object[] children;
            try
            {
                children = cp.getChildren(element);
            }
            catch (Exception e)
            {
                Global.logError("CompareConfig", "getChildren", e); //$NON-NLS-1$ //$NON-NLS-2$
                return;
            }
            if (children == null)
                return;
            for (Object child : children)
                collectElementsToExpand(cp, child, mode, toExpand, viewer);
        }

        /**
         * Не спускаться в узел без {@code hasChanged(MAIN, OTHER)} — тот же критерий,
         * что у фильтра «Показывать измененные». Контейнеры не отсекаем.
         */
        private static boolean skipUnchangedForExpandToChanged(Object element)
        {
            if (isExpandContainer(element) || !(element instanceof IPartialModelNode node))
                return false;
            try
            {
                return !node.hasChanged(ComparisonSide.MAIN, ComparisonSide.OTHER);
            }
            catch (RuntimeException e)
            {
                Global.logError("CompareConfig", "hasChanged", e); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
        }

        private static void applyExpandedState(AbstractTreeViewer viewer, Runnable action)
        {
            TreeExpander.runSuppressed(() ->
            {
                Control control = viewer.getControl();
                boolean redraw = control != null && !control.isDisposed();
                if (redraw)
                    control.setRedraw(false);
                try
                {
                    action.run();
                }
                finally
                {
                    if (redraw && !control.isDisposed())
                        control.setRedraw(true);
                }
            });
        }

        /**
         * Возвращает {@code true} если у узла установлен чекбокс в дереве сравнения.
         */
        private static boolean isMarked(Object element)
        {
            boolean isChecked = false;
            try
            {
                Method methodDesc = element.getClass().getMethod("isChecked"); //$NON-NLS-1$
                isChecked = (Boolean) methodDesc.invoke(element);
    //            return isChecked;
            }
            catch (Exception e)
            {
                Global.logError("CompareConfig", "isChecked", e); //$NON-NLS-1$ //$NON-NLS-2$
            }
            boolean is = false;
            if (isChecked)
            {
                MatchedObjectsComparisonNode node = extractMatchedNode(element);
                is = !(node == null || node.getNodeSide() == null)
                    || (node != null && !node.getComparisonFlags().hasDiffsMainOther());
                is = !is;
            }
            return is;
        }

        /**
         * Возвращает {@code true} если элемент является узлом объекта конфигурации.
         */
        private static boolean isObject(Object element)
        {
            MatchedObjectsComparisonNode node = extractMatchedNode(element);
            if (node == null)
                return false;

            Long mainId  = node.getMainObjectId();
            Long otherId = node.getOtherObjectId();
            return (mainId  != null && mainId  != -1L)
                || (otherId != null && otherId != -1L);
        }

        /**
         * Узел только на одной стороне (добавлен или удалён).
         * Папки, корень, «Конфигурация» и коллекции не режут обход.
         */
        private static boolean isAddedOrDeleted(Object element)
        {
            if (isExpandContainer(element))
                return false;
            try
            {
                ComparisonNode cn = null;
                if (element instanceof IPartialModelNode partial)
                    cn = partial.retrieveComparisonNode();
                if (cn == null)
                    cn = extractMatchedNode(element);
                if (cn instanceof TopComparisonNode top)
                    return top.isOneSideNode();
                if (cn instanceof MatchedObjectsComparisonNode matched)
                {
                    Long mainId = matched.getMainObjectId();
                    Long otherId = matched.getOtherObjectId();
                    boolean hasMain = mainId != null && mainId != -1L;
                    boolean hasOther = otherId != null && otherId != -1L;
                    return hasMain != hasOther;
                }
                // Остальные типы узлов (в т.ч. ContainmentCollectionImplComparisonNodeImpl —
                // feature/collection-контейнеры) сюда не попадают: их ComparisonFlags.isOnOneSide
                // отражает набор типов различий (Created/Updated/Position) по парам сторон
                // трёхстороннего сравнения внутри всей вложенной коллекции, а не то, что узел
                // целиком существует только на одной стороне — даже одно истинное направление тут
                // не редкость для обычного двустороннего изменения, надёжного критерия «на одной
                // стороне» для таких узлов нет. Надёжно это определяется только выше — для
                // TopComparisonNode и MatchedObjectsComparisonNode (целый объект).
                return false;
            }
            catch (RuntimeException e)
            {
                Global.logError("CompareConfig", "isAddedOrDeleted", e); //$NON-NLS-1$ //$NON-NLS-2$
                return false;
            }
        }

        /** Корень, проект, «Конфигурация», виртуальные папки и коллекции — обходить дальше. */
        private static boolean isExpandContainer(Object element)
        {
            if (element instanceof RootPartialModelNode
                    || element instanceof ProjectPartialModelNode
                    || element instanceof VirtualFolderPartialModelNode
                    || element instanceof ICollectionPartialNode)
                return true;
            if (element == null)
                return false;
            String simple = element.getClass().getSimpleName();
            return "ConfigurationPartialModelNode".equals(simple) //$NON-NLS-1$
                    || "PropertiesVirtualFolderNode".equals(simple); //$NON-NLS-1$
        }

        /**
         * Извлекает {@link MatchedObjectsComparisonNode} из обёртки элемента дерева.
         */
        private static MatchedObjectsComparisonNode extractMatchedNode(Object element)
        {
            if (retrieveMethodCache == null)
            {
                try
                {
                    retrieveMethodCache = element.getClass().getMethod("retrieveComparisonNode"); //$NON-NLS-1$
                }
                catch (NoSuchMethodException e)
                {
                    return null;
                }
            }
            Object raw;
            try
            {
                raw = retrieveMethodCache.invoke(element);
            }
            catch (Exception e)
            {
                return null;
            }
            if (raw instanceof MatchedObjectsComparisonNode)
                return (MatchedObjectsComparisonNode) raw;
            if (element instanceof MatchedObjectsComparisonNode)
                return (MatchedObjectsComparisonNode) element;
            return null;
        }

        // ---- Утилиты рефлексии ----

        private static AbstractTreeViewer getTreeViewer(IEditorPart editor)
        {
            Object view = getField(editor, "comparisonView"); //$NON-NLS-1$
            if (!(view instanceof DtComparisonView))
                return null;

            Object treeControl = ((DtComparisonView) view).getTreeControl();
            if (treeControl == null)
                return null;

            Object viewer = invokeNoArg(treeControl, "getTreeViewer"); //$NON-NLS-1$
            return (viewer instanceof AbstractTreeViewer)
                ? (AbstractTreeViewer) viewer : null;
        }

        static Object getField(Object obj, String name)
        {
            Class<?> cls = obj.getClass();
            while (cls != null)
            {
                try
                {
                    Field f = cls.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.get(obj);
                }
                catch (NoSuchFieldException ignored) { cls = cls.getSuperclass(); }
                catch (Exception ignored)            { return null; }
            }
            return null;
        }

        static Object invokeNoArg(Object o, String name)
        {
            if (o == null) return null;
            try
            {
                return o.getClass().getMethod(name).invoke(o);
            }
            catch (Exception ignored)
            {
                return null;
            }
        }
    }

    /**
     * Dblclick по «Настройки проекта» (symlink Settings / папка {@code .settings}):
     * список изменившихся файлов → текстовое сравнение сторон MAIN/OTHER.
     */
    private static final class ProjectSettingsFilesHandler
    {
        private static final String TAG = "CompareConfig"; //$NON-NLS-1$
        private static final String SETTINGS_SYMLINK = "Settings"; //$NON-NLS-1$
        private static final Path SETTINGS_FOLDER = Path.of(".settings"); //$NON-NLS-1$
        private static final String TOAST_TITLE = "Настройки проекта"; //$NON-NLS-1$

        private enum ChangeKind
        {
            ADDED, DELETED, CHANGED
        }

        private static final class FileEntry
        {
            final Path path;
            final String relativeName;
            final ChangeKind kind;

            FileEntry(Path path, ChangeKind kind)
            {
                this.path = path;
                this.relativeName = path.toString().replace('\\', '/');
                this.kind = kind;
            }
        }

        static boolean tryHandle(IEditorPart editor, Object element, Shell shell)
        {
            if (!(element instanceof IPartialModelNode node))
                return false;
            IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
            if (session == null)
                return false;
            ComparisonNode comparisonNode = session.getNode(node.getNodeId());
            if (!(comparisonNode instanceof UnsupportedObjectComparisonNode unsupported))
                return false;
            String symlink = unsupported.getMainSymlink();
            if (symlink == null)
                symlink = unsupported.getOtherSymlink();
            if (!SETTINGS_SYMLINK.equals(symlink))
                return false;

            List<FileEntry> changed = collectChangedFiles(session);
            if (changed.isEmpty())
            {
                ToastNotification.show(TOAST_TITLE, "Нет изменившихся файлов настроек", 4000); //$NON-NLS-1$
                return true;
            }

            FileEntry selected = changed.size() == 1
                ? changed.get(0)
                : pickFile(shell, changed);
            if (selected == null)
                return true;

            openTextCompare(editor, session, selected, shell);
            return true;
        }

        private static List<FileEntry> collectChangedFiles(IComparisonSession session)
        {
            IComparisonDataSource mainDs = session.getDataSource(ComparisonSide.MAIN);
            IComparisonDataSource otherDs = session.getDataSource(ComparisonSide.OTHER);
            List<Path> mainFiles = fileList(mainDs);
            List<Path> otherFiles = fileList(otherDs);
            Set<Path> all = new HashSet<>();
            all.addAll(mainFiles);
            all.addAll(otherFiles);

            List<FileEntry> result = new ArrayList<>();
            for (Path path : all)
            {
                boolean inMain = containsPath(mainFiles, path);
                boolean inOther = containsPath(otherFiles, path);
                if (inMain && !inOther)
                    result.add(new FileEntry(path, ChangeKind.DELETED));
                else if (!inMain && inOther)
                    result.add(new FileEntry(path, ChangeKind.ADDED));
                else if (inMain && inOther && !sameContent(mainDs, otherDs, path))
                    result.add(new FileEntry(path, ChangeKind.CHANGED));
            }
            result.sort((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.relativeName, b.relativeName));
            return result;
        }

        private static List<Path> fileList(IComparisonDataSource ds)
        {
            if (ds == null)
                return List.of();
            List<Path> list = ds.getFileListRecursively(SETTINGS_FOLDER);
            return list != null ? list : List.of();
        }

        private static boolean containsPath(List<Path> files, Path path)
        {
            for (Path f : files)
            {
                if (f.equals(path))
                    return true;
            }
            return false;
        }

        private static boolean sameContent(IComparisonDataSource mainDs, IComparisonDataSource otherDs, Path path)
        {
            byte[] main = readBytes(mainDs, path);
            byte[] other = readBytes(otherDs, path);
            if (main == null && other == null)
                return true;
            if (main == null || other == null)
                return false;
            return Arrays.equals(main, other);
        }

        private static byte[] readBytes(IComparisonDataSource ds, Path path)
        {
            if (ds == null || path == null)
                return null;
            try
            {
                if (!ds.fileExists(path))
                    return null;
                try (InputStream in = ds.getFileStream(path))
                {
                    return in != null ? in.readAllBytes() : null;
                }
            }
            catch (IOException e)
            {
                Global.logError(TAG, "settings readBytes " + path, e); //$NON-NLS-1$
                return null;
            }
        }

        private static String readText(IComparisonDataSource ds, Path path)
        {
            byte[] bytes = readBytes(ds, path);
            if (bytes == null)
                return ""; //$NON-NLS-1$
            return new String(bytes, StandardCharsets.UTF_8);
        }

        private static FileEntry pickFile(Shell shell, List<FileEntry> entries)
        {
            StatusImageCache images = new StatusImageCache();
            try
            {
                ElementListSelectionDialog dialog = new ElementListSelectionDialog(shell,
                    new LabelProvider()
                    {
                        @Override
                        public String getText(Object element)
                        {
                            return element instanceof FileEntry e ? e.relativeName : super.getText(element);
                        }

                        @Override
                        public Image getImage(Object element)
                        {
                            return element instanceof FileEntry e ? images.image(e.kind) : null;
                        }
                    });
                dialog.setTitle(Global.withPluginWindowTitle(TOAST_TITLE));
                dialog.setMessage("Выберите файл для сравнения текстов версий:"); //$NON-NLS-1$
                dialog.setElements(entries.toArray());
                dialog.setMultipleSelection(false);
                dialog.setHelpAvailable(false);
                if (dialog.open() != Window.OK)
                    return null;
                Object result = dialog.getFirstResult();
                return result instanceof FileEntry e ? e : null;
            }
            finally
            {
                images.dispose();
            }
        }

        private static void openTextCompare(IEditorPart editor, IComparisonSession session, FileEntry entry,
            Shell shell)
        {
            IComparisonDataSource mainDs = session.getDataSource(ComparisonSide.MAIN);
            IComparisonDataSource otherDs = session.getDataSource(ComparisonSide.OTHER);
            String leftText = readText(mainDs, entry.path);
            String rightText = readText(otherDs, entry.path);
            String leftLabel = sideLabel(editor, true);
            String rightLabel = sideLabel(editor, false);
            String fileName = entry.path.getFileName() != null
                ? entry.path.getFileName().toString()
                : entry.relativeName;
            try
            {
                SettingsFileCompareInput input = new SettingsFileCompareInput(
                    leftText, rightText, leftLabel, rightLabel, fileName);
                CompareUI.openCompareDialog(input);
            }
            catch (Exception e)
            {
                Global.logError(TAG, "settings openTextCompare", e); //$NON-NLS-1$
                ToastNotification.show(TOAST_TITLE,
                    "Не удалось открыть сравнение: " + e.getMessage(), 5000); //$NON-NLS-1$
            }
        }

        private static String sideLabel(IEditorPart editor, boolean main)
        {
            Object editorInput = Global.getField(editor, "dtComparisonEditorInput"); //$NON-NLS-1$
            if (editorInput != null)
            {
                String name = (String) Global.call(editorInput,
                    main ? "getMainComparisonSideName" : "getOtherComparisonSideName"); //$NON-NLS-1$ //$NON-NLS-2$
                if (name != null && !name.isBlank())
                    return name;
            }
            return main ? "Основная" : "Другая"; //$NON-NLS-1$ //$NON-NLS-2$
        }

        /** Иконки add/del/chg из {@code org.eclipse.compare} (ovr16). */
        private static final class StatusImageCache
        {
            private Image added;
            private Image deleted;
            private Image changed;

            Image image(ChangeKind kind)
            {
                return switch (kind)
                {
                    case ADDED -> added != null ? added : (added = load("icons/full/ovr16/add_ov.png")); //$NON-NLS-1$
                    case DELETED -> deleted != null ? deleted : (deleted = load("icons/full/ovr16/del_ov.png")); //$NON-NLS-1$
                    case CHANGED -> changed != null ? changed : (changed = load("icons/full/ovr16/chg_ov.png")); //$NON-NLS-1$
                };
            }

            private static Image load(String path)
            {
                ImageDescriptor desc = AbstractUIPlugin.imageDescriptorFromPlugin(CompareUI.PLUGIN_ID, path);
                return desc != null ? desc.createImage() : null;
            }

            void dispose()
            {
                if (added != null && !added.isDisposed())
                    added.dispose();
                if (deleted != null && !deleted.isDisposed())
                    deleted.dispose();
                if (changed != null && !changed.isDisposed())
                    changed.dispose();
                added = null;
                deleted = null;
                changed = null;
            }
        }

        private static class SettingsFileCompareInput extends CompareEditorInput
        {
            private final StringCompareElement leftElement;
            private final StringCompareElement rightElement;

            SettingsFileCompareInput(String leftText, String rightText, String leftLabel, String rightLabel,
                String fileName)
            {
                this(leftText, rightText, leftLabel, rightLabel, fileName, viewerType(fileName));
            }

            SettingsFileCompareInput(String leftText, String rightText, String leftLabel, String rightLabel,
                String title, String type)
            {
                super(createConfiguration(leftLabel, rightLabel));
                leftElement = new StringCompareElement(title, leftText, type);
                rightElement = new StringCompareElement(title, rightText, type);
                setTitle(title);
            }

            private static CompareConfiguration createConfiguration(String leftLabel, String rightLabel)
            {
                CompareConfiguration config = new CompareConfiguration();
                config.setLeftEditable(false);
                config.setRightEditable(false);
                config.setLeftLabel(leftLabel != null ? leftLabel : "Основная"); //$NON-NLS-1$
                config.setRightLabel(rightLabel != null ? rightLabel : "Другая"); //$NON-NLS-1$
                return config;
            }

            private static String viewerType(String fileName)
            {
                if (fileName == null)
                    return "txt"; //$NON-NLS-1$
                int dot = fileName.lastIndexOf('.');
                if (dot < 0 || dot == fileName.length() - 1)
                    return "txt"; //$NON-NLS-1$
                return fileName.substring(dot + 1);
            }

            @Override
            protected Object prepareInput(IProgressMonitor monitor)
            {
                return new DiffNode(null, Differencer.CHANGE, null, leftElement, rightElement);
            }

            @Override
            public String getOKButtonLabel()
            {
                return IDialogConstants.CLOSE_LABEL;
            }

            @Override
            public boolean isSaveNeeded()
            {
                return true;
            }

            private static final class StringCompareElement
                implements ITypedElement, IStreamContentAccessor, IEncodedStreamContentAccessor
            {
                private final String name;
                private final String content;
                private final String type;

                StringCompareElement(String name, String content, String type)
                {
                    this.name = name != null ? name : ""; //$NON-NLS-1$
                    this.content = content != null ? content : ""; //$NON-NLS-1$
                    this.type = type != null ? type : "txt"; //$NON-NLS-1$
                }

                @Override
                public String getName()
                {
                    return name;
                }

                @Override
                public Image getImage()
                {
                    return null;
                }

                @Override
                public String getType()
                {
                    return type;
                }

                @Override
                public InputStream getContents()
                {
                    return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
                }

                @Override
                public String getCharset()
                {
                    return StandardCharsets.UTF_8.name();
                }
            }
        }
    }

    /**
     * «Найти нижние настраиваемые»: листовые checkable в поддеревьях выделения
     * (нет видимого checkable-потомка). Non-checkable и их поддеревья не обходятся.
     * Область — Ctrl/Shift-выделение или узел под курсором; результат — панель поиска.
     */
    private static final class CompareConfigLowestCheckableFinder
    {
        private static final String LOG = "CompareLowestCheckable"; //$NON-NLS-1$
        private static final String QUERY_TEXT = "нижние настраиваемые"; //$NON-NLS-1$

        /**
         * Корни обхода: при непустом наборе Ctrl/Shift-выделения — его «верхние» узлы
         * (без потомков, чей предок уже в наборе); иначе — узел под курсором (нативный single).
         */
        static List<Object> resolveRoots(Set<IPartialModelNode> multiSelected, Object nativeElement)
        {
            if (multiSelected != null && !multiSelected.isEmpty())
            {
                List<Object> roots = new ArrayList<>();
                for (IPartialModelNode node : multiSelected)
                {
                    boolean hasAncestorInSet = false;
                    for (IPartialModelNode p = node.getParent(); p != null; p = p.getParent())
                    {
                        if (multiSelected.contains(p))
                        {
                            hasAncestorInSet = true;
                            break;
                        }
                    }
                    if (!hasAncestorInSet)
                        roots.add(node);
                }
                return roots;
            }
            if (nativeElement != null)
            {
                List<Object> roots = new ArrayList<>(1);
                roots.add(nativeElement);
                return roots;
            }
            return new ArrayList<>(0);
        }

        static void run(IEditorPart editor, Shell shell, List<Object> roots)
        {
            if (editor == null || roots == null || roots.isEmpty()) return;
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            if (viewer == null) return;
            Object cp = viewer.getContentProvider();
            if (!(cp instanceof ITreeContentProvider provider)) return;
            String objectColumn = CompareConfigSearchDialogHook.getObjectColumnHeader(editor);

            Job job = new Job("Поиск нижних настраиваемых...") //$NON-NLS-1$
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    List<Object> leaves = new ArrayList<>();
                    try
                    {
                        for (Object root : roots)
                        {
                            if (CompareConfigSearchDialogHook.isNodeMatchFilters(root, viewer))
                                collectLeaves(root, provider, viewer, leaves);
                        }
                    }
                    catch (Throwable t)
                    {
                        Global.logError(LOG, "collection failed", t); //$NON-NLS-1$
                    }

                    List<CompareSearchMatch> matches = buildMatches(leaves, objectColumn);

                    Display.getDefault().asyncExec(() ->
                    {
                        if (matches.isEmpty())
                        {
                            if (shell != null && !shell.isDisposed())
                                MessageDialog.openInformation(shell,
                                    Global.withPluginWindowTitle("Найти нижние настраиваемые"), //$NON-NLS-1$
                                    "Нижние настраиваемые узлы не найдены"); //$NON-NLS-1$
                        }
                        else
                        {
                            CompareConfigSearchDialogHook.showFindAllResults(editor, matches, QUERY_TEXT);
                        }
                    });
                    return Status.OK_STATUS;
                }
            };
            job.setSystem(true);
            job.schedule();
        }

        /**
         * Post-order по видимой checkable-части дерева. Non-checkable узел и всё
         * его поддерево без галок — не обходим ({@code getChildren} не вызываем).
         * Узел — лист, если сам {@code isCheckable()} и ни у одного видимого
         * checkable-потомка чекбокса нет. Возвращает {@code true}, если в поддереве
         * есть чекбокс (включая сам узел).
         */
        private static boolean collectLeaves(
            Object node,
            ITreeContentProvider provider,
            AbstractTreeViewer viewer,
            List<Object> leaves)
        {
            return walkCheckable(node, provider, viewer, leaves, null, true);
        }

        /** Общий отсечённый обход для поиска листьев и снимка пометок перед отменой. */
        private static boolean walkCheckable(
            Object node,
            ITreeContentProvider provider,
            AbstractTreeViewer viewer,
            List<Object> leaves,
            java.util.function.Consumer<IPartialModelNode> visitor,
            boolean applyFilters)
        {
            if (!(node instanceof IPartialModelNode partial) || !partial.isCheckable())
                return false;
            if (visitor != null)
                visitor.accept(partial);
            boolean descendantCheckable = false;
            Object[] children = visitor == null
                    ? CompareConfigSearchDialogHook.getChildrenSafe(provider, node)
                    : provider.getChildren(node);
            if (children != null)
            {
                for (Object child : children)
                {
                    if (!(child instanceof IPartialModelNode childNode) || !childNode.isCheckable())
                        continue;
                    if (applyFilters && !CompareConfigSearchDialogHook.isNodeMatchFilters(child, viewer))
                        continue;
                    if (walkCheckable(child, provider, viewer, leaves, visitor, applyFilters))
                        descendantCheckable = true;
                }
            }
            if (!descendantCheckable && leaves != null)
                leaves.add(node);
            return true;
        }

        private static List<CompareSearchMatch> buildMatches(List<Object> leaves, String objectColumn)
        {
            List<CompareSearchMatch> matches = new ArrayList<>(leaves.size());
            for (Object leaf : leaves)
            {
                try
                {
                    String label = CompareConfigSearchDialogHook.extractNodeLabel(leaf);
                    Object parent = Global.invoke(leaf, "getParent"); //$NON-NLS-1$
                    String path = parent != null
                        ? CompareConfigSearchDialogHook.buildPathForNode(parent) : ""; //$NON-NLS-1$
                    CompareConfigSearchDialogHook.ComparisonStatusInfo status =
                        CompareConfigSearchDialogHook.computeComparisonStatusSafe(leaf);
                    matches.add(new CompareSearchMatch(leaf, path, label, objectColumn, label,
                        status.status, status.rowColorKind, status.checkable));
                }
                catch (Throwable t)
                {
                    Global.logError(LOG, "match build failed", t); //$NON-NLS-1$
                }
            }
            return matches;
        }
    }

    /**
     * Двусторонний DnD навигатор ↔ дерево сравнения:
     * <ul>
     * <li>навигатор → сравнение — выделить строку объекта в дереве;</li>
     * <li>сравнение → навигатор — то же, что «Показать в навигаторе»
     * ({@link CompareConfigSelectionListener#showObjectInNavigator}).</li>
     * </ul>
     */
    private static final class NavigatorDropSupport
    {
        private static final String DROP_KEY = "tormozit.compareConfigNavigatorDrop"; //$NON-NLS-1$
        private static final String DRAG_KEY = "tormozit.compareConfigNavigatorDrag"; //$NON-NLS-1$
        private static final String TOAST_TITLE = "Сравнение конфигураций"; //$NON-NLS-1$

        private NavigatorDropSupport() {}

        static void install(IEditorPart editor, Tree tree)
        {
            installDropFromNavigator(editor, tree);
            installDragToNavigator(editor, tree);
        }

        private static boolean isCompareTreeSelection(IStructuredSelection sel)
        {
            return sel != null && !sel.isEmpty()
                && sel.getFirstElement() instanceof IPartialModelNode;
        }

        private static void installDropFromNavigator(IEditorPart editor, Tree tree)
        {
            if (editor == null || tree == null || tree.isDisposed())
                return;
            if (Boolean.TRUE.equals(tree.getData(DROP_KEY)))
                return;

            DropTarget target;
            try
            {
                target = new DropTarget(tree, DND.DROP_COPY | DND.DROP_MOVE | DND.DROP_DEFAULT);
            }
            catch (RuntimeException | SWTError e)
            {
                Global.log("CompareConfigNavigatorDrop: DropTarget init error: " + e); //$NON-NLS-1$
                return;
            }
            target.setTransfer(new Transfer[] { LocalSelectionTransfer.getTransfer() });
            target.addDropListener(new DropTargetAdapter()
            {
                @Override
                public void dragEnter(DropTargetEvent event)
                {
                    updateDetail(event);
                }

                @Override
                public void dragOperationChanged(DropTargetEvent event)
                {
                    updateDetail(event);
                }

                @Override
                public void dragOver(DropTargetEvent event)
                {
                    updateDetail(event);
                }

                @Override
                public void drop(DropTargetEvent event)
                {
                    Object selObj = LocalSelectionTransfer.getTransfer().getSelection();
                    if (!(selObj instanceof IStructuredSelection sel) || sel.isEmpty())
                        return;
                    handleDropFromNavigator(editor, sel);
                }

                private void updateDetail(DropTargetEvent event)
                {
                    Object selObj = LocalSelectionTransfer.getTransfer().getSelection();
                    if (selObj instanceof IStructuredSelection sel && resolveFqn(sel.getFirstElement()) != null)
                    {
                        // MOVE: жест «найти строку», не «скопировать/добавить».
                        if ((event.operations & DND.DROP_MOVE) != 0)
                            event.detail = DND.DROP_MOVE;
                        else
                            event.detail = DND.DROP_COPY;
                    }
                    else
                        event.detail = DND.DROP_NONE;
                }
            });
            tree.setData(DROP_KEY, Boolean.TRUE);
        }

        private static void installDragToNavigator(IEditorPart editor, Tree tree)
        {
            if (editor == null || tree == null || tree.isDisposed())
                return;
            if (Boolean.TRUE.equals(tree.getData(DRAG_KEY)))
                return;

            DragSource source;
            Object existing = tree.getData(DND.DRAG_SOURCE_KEY);
            if (existing instanceof DragSource ds)
                source = ds;
            else
            {
                try
                {
                    source = new DragSource(tree, DND.DROP_COPY | DND.DROP_MOVE);
                }
                catch (RuntimeException | SWTError e)
                {
                    Global.log("CompareConfigNavigatorDrop: DragSource init error: " + e); //$NON-NLS-1$
                    return;
                }
                source.setTransfer(new Transfer[] { LocalSelectionTransfer.getTransfer() });
            }
            ensureDragLocalSelectionTransfer(source);
            source.addDragListener(new DragSourceAdapter()
            {
                @Override
                public void dragStart(DragSourceEvent event)
                {
                    AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
                    ISelection sel = viewer != null ? viewer.getSelection() : null;
                    if (!(sel instanceof IStructuredSelection ss) || !isCompareTreeSelection(ss))
                    {
                        event.doit = false;
                        return;
                    }
                    CompareConfigSelectionListener helper = new CompareConfigSelectionListener(editor);
                    EObject obj = helper.resolveNavigatorEObject(ss, null);
                    if (obj == null)
                    {
                        event.doit = false;
                        return;
                    }
                    LocalSelectionTransfer.getTransfer().setSelection(ss);
                    NavigatorRevealDropHook.begin(obj);
                    event.doit = true;
                }

                @Override
                public void dragSetData(DragSourceEvent event)
                {
                    AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
                    if (viewer != null)
                        LocalSelectionTransfer.getTransfer().setSelection(viewer.getSelection());
                }

                @Override
                public void dragFinished(DragSourceEvent event)
                {
                    NavigatorRevealDropHook.end();
                    LocalSelectionTransfer.getTransfer().setSelection(null);
                }
            });
            tree.setData(DRAG_KEY, Boolean.TRUE);
        }

        private static void ensureDragLocalSelectionTransfer(DragSource source)
        {
            Transfer local = LocalSelectionTransfer.getTransfer();
            Transfer[] current = source.getTransfer();
            if (current != null)
            {
                for (Transfer t : current)
                {
                    if (t == local)
                        return;
                }
                Transfer[] expanded = Arrays.copyOf(current, current.length + 1);
                expanded[current.length] = local;
                source.setTransfer(expanded);
            }
            else
                source.setTransfer(new Transfer[] { local });
        }

        private static void handleDropFromNavigator(IEditorPart editor, IStructuredSelection selection)
        {
            String fqn = resolveFqn(selection.getFirstElement());
            if (fqn == null || fqn.isBlank())
            {
                ToastNotification.show(TOAST_TITLE, "Не удалось определить объект метаданных", 4000); //$NON-NLS-1$
                return;
            }

            switch (revealFqn(editor, fqn, true))
            {
            case NOT_IN_COMPARISON ->
                ToastNotification.show(TOAST_TITLE, "Объект не найден в дереве сравнения", 4000); //$NON-NLS-1$
            case ROW_UNAVAILABLE ->
                ToastNotification.show(TOAST_TITLE,
                    "Объект есть в сравнении, но строка недоступна (возможно, скрыта фильтром)", 5000); //$NON-NLS-1$
            default -> { }
            }
        }

        /**
         * Активирует в дереве сравнения строку объекта по его BM-fqn: раскрывает предков,
         * выделяет строку и показывает её в видимой области. Общий механизм для
         * перетаскивания объекта из Навигатора и для автоматической активации строки после
         * построения дерева ({@link GitChangedFileMenuHook}).
         *
         * @param activateAndFocus активировать редактор сравнения и передать фокус дереву;
         *        {@code false} — только выделить строку, не забирая фокус у пользователя.
         */
        static RevealResult revealFqn(IEditorPart editor, String fqn, boolean activateAndFocus)
        {
            return revealFqn(editor, fqn, null, activateAndFocus);
        }

        static RevealResult revealFqn(IEditorPart editor, String fqn, String featureName, boolean activateAndFocus)
        {
            RevealResult result;
            try
            {
                result = revealFqnInModel(editor, fqn, featureName, activateAndFocus);
            }
            catch (IllegalStateException unavailable)
            {
                result = RevealResult.COMPARISON_UNAVAILABLE;
            }
            return result;
        }

        /**
         * Ищет метод в модуле объекта и выделяет его строку.
         *
         * @return {@code 1} выделен, {@code 0} модель ещё не готова, {@code -1} метода в дереве не будет
         */
        static int revealModuleMethod(IEditorPart editor, String fqn, String moduleStem, String methodName,
            boolean activateAndFocus)
        {
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed())
                return 0;
            IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
            if (session == null || session.getStatus() != ComparisonProcessStatus.COMPARISON_PROCESS_FINISHED)
                return 0;
            TopComparisonNode top = findTopNode(session, fqn);
            if (top == null)
                return 0;
            List<String> moduleSymlinks = new ArrayList<>();
            // 0 — модуль не найден, 1 — секции ещё пустые, 2 — разбор закончен или выключен.
            int[] structureState = { 0 };
            BslModuleSectionComparisonNode section = findMethodSection(top, top, moduleStem, methodName,
                moduleSymlinks, structureState);
            if (section == null)
            {
                // Пустой список модулей или ещё не разобранные секции — подождать.
                // Модули уже есть, но имя файла не совпало или разбор выключен — больше не появится.
                if (structureState[0] == 1 || moduleSymlinks.isEmpty())
                    return 0;
                return -1;
            }
            ensurePartialModel(editor);
            IPartialModelNode node = resolvePartialNode(editor, viewer, section);
            if (node == null)
                return 0;
            revealNode(editor, viewer, node, activateAndFocus);
            return 1;
        }

        /**
         * Метод модуля самого объекта, не вложенной формы. {@code structureState}:
         * 0 — подходящий модуль не встретился, 1 — секции ещё пустые, 2 — разбор уже не добавит метод.
         */
        private static BslModuleSectionComparisonNode findMethodSection(ComparisonNode node, TopComparisonNode owner,
            String moduleStem, String methodName, List<String> moduleSymlinks, int[] structureState)
        {
            if (node instanceof BslModuleComparisonNode module)
            {
                String symlink = module.getMainSymlink() != null ? module.getMainSymlink() : module.getOtherSymlink();
                moduleSymlinks.add(symlink == null ? "" : symlink); //$NON-NLS-1$
                if (!moduleStemMatches(symlink, moduleStem))
                    return null;
                if (!module.isParseModuleStructure())
                {
                    structureState[0] = 2;
                    return null;
                }
                if (module.getChildren().isEmpty())
                {
                    if (structureState[0] != 2)
                        structureState[0] = 1;
                    return null;
                }
                structureState[0] = 2;
                return findNamedMethod(module, methodName);
            }
            if (node != owner && node instanceof TopComparisonNode
                && !(node instanceof BslModuleSectionComparisonNode))
                return null;
            for (ComparisonNode child : childrenOf(node))
            {
                BslModuleSectionComparisonNode found = findMethodSection(child, owner, moduleStem, methodName,
                    moduleSymlinks, structureState);
                if (found != null)
                    return found;
            }
            return null;
        }

        private static BslModuleSectionComparisonNode findNamedMethod(ComparisonNode node, String methodName)
        {
            if (node instanceof BslModuleSectionComparisonNode section
                && (section.getSectionType() == BslModuleSectionType.PROCEDURE
                    || section.getSectionType() == BslModuleSectionType.FUNCTION)
                && methodNameEquals(section, methodName))
                return section;
            for (ComparisonNode child : childrenOf(node))
            {
                BslModuleSectionComparisonNode found = findNamedMethod(child, methodName);
                if (found != null)
                    return found;
            }
            return null;
        }

        /** Секции модуля объявлены отдельным {@code getChildren()}, не общим списком узла. */
        private static List<? extends ComparisonNode> childrenOf(ComparisonNode node)
        {
            if (node instanceof BslModuleComparisonNode module)
                return module.getChildren();
            if (node instanceof BslModuleSectionComparisonNode section)
                return section.getChildren();
            return node.getChildren();
        }

        private static boolean methodNameEquals(BslModuleSectionComparisonNode section, String methodName)
        {
            return nameEquals(section.getMainName(), methodName)
                || nameEquals(section.getOtherName(), methodName)
                || nameEquals(section.getAncestorName(), methodName);
        }

        private static boolean nameEquals(String candidate, String methodName)
        {
            return candidate != null && candidate.equalsIgnoreCase(methodName);
        }

        /** Последний сегмент symlink модуля — имя файла без {@code .bsl}, по-английски или по-русски. */
        private static boolean moduleStemMatches(String symlink, String moduleStem)
        {
            if (symlink == null || symlink.isBlank() || moduleStem == null)
                return false;
            int sep = Math.max(symlink.lastIndexOf('/'), Math.max(symlink.lastIndexOf('\\'), symlink.lastIndexOf('.')));
            String last = sep >= 0 && sep < symlink.length() - 1 ? symlink.substring(sep + 1) : symlink;
            if (last.toLowerCase(java.util.Locale.ROOT).endsWith(".bsl")) //$NON-NLS-1$
                last = last.substring(0, last.length() - 4);
            if (last.equalsIgnoreCase(moduleStem))
                return true;
            String ru = MdTypeMapping.bslFilenameToModuleRu(moduleStem + ".bsl"); //$NON-NLS-1$
            return ru != null && ru.equalsIgnoreCase(last);
        }

        private static RevealResult revealFqnInModel(IEditorPart editor, String fqn, String featureName,
            boolean activateAndFocus)
        {
            AbstractTreeViewer viewer = getTreeViewerFromEditor(editor);
            if (viewer == null || viewer.getControl() == null || viewer.getControl().isDisposed())
                return RevealResult.COMPARISON_UNAVAILABLE;
            IComparisonSession session = CompareConfigSelectionListener.getSession(editor);
            if (session == null)
                return RevealResult.COMPARISON_UNAVAILABLE;

            TopComparisonNode top = findTopNode(session, fqn);
            if (top == null)
                return RevealResult.NOT_IN_COMPARISON;

            ComparisonNode target = top;
            if (featureName != null)
            {
                target = null;
                for (ComparisonNode child : top.getChildren())
                    if (child instanceof FeatureComparisonNode)
                    {
                        EStructuralFeature feature = session.getRelatedFeature(child);
                        if (feature != null && featureName.equals(feature.getName()))
                        {
                            target = child;
                            break;
                        }
                    }
                if (target == null)
                    return RevealResult.NOT_IN_COMPARISON;
            }

            ensurePartialModel(editor);
            IPartialModelNode node = resolvePartialNode(editor, viewer, target);
            if (node == null)
                return RevealResult.ROW_UNAVAILABLE;

            return revealNode(editor, viewer, node, activateAndFocus);
        }

        private static RevealResult revealNode(IEditorPart editor, AbstractTreeViewer viewer,
            IPartialModelNode node, boolean activateAndFocus)
        {
            Control control = viewer.getControl();
            CompareConfigMultiMarkSupport multi =
                control instanceof Tree t ? CompareConfigMultiMarkSupport.get(t) : null;
            if (multi != null)
                multi.clearSelectionHighlight();

            // Раскрываем только предков (reveal/setSelection(reveal=true) ещё и сам узел).
            expandAncestorsOnly(viewer, node);
            viewer.setSelection(new StructuredSelection(node), false);
            if (control instanceof Tree tree && !tree.isDisposed())
            {
                TreeItem[] selected = tree.getSelection();
                if (selected.length > 0)
                {
                    tree.showItem(selected[0]);
                    activateObjectCell(editor, selected[0]);
                }
            }
            if (activateAndFocus)
            {
                if (editor.getSite() != null && editor.getSite().getPage() != null)
                    editor.getSite().getPage().activate(editor);
                if (control != null && !control.isDisposed())
                    control.setFocus();
            }
            if (control instanceof Tree tree && !tree.isDisposed())
            {
                centerCurrentRow(tree);
                tree.redraw();
            }
            return RevealResult.OK;
        }

        /** То же состояние текущей ячейки, что устанавливает штатный MouseDown EDT. */
        private static void activateObjectCell(IEditorPart editor, TreeItem item)
        {
            Object view = Global.getField(editor, "comparisonView"); //$NON-NLS-1$
            if (!(view instanceof DtComparisonView comparisonView))
                return;
            ComparisonTreeControl treeControl = comparisonView.getTreeControl();
            if (treeControl == null)
                return;
            boolean activated = Global.setFieldForce(treeControl, "selectedColumn", 0); //$NON-NLS-1$
            if (activated)
                treeControl.setSelection(new StructuredSelection(item.getText(0)));
        }

        /** Прокрутка по вертикали: найденная строка в середине доступной области. */
        private static void centerCurrentRow(Tree tree)
        {
            TreeItem[] selected = tree.getSelection();
            if (selected.length == 0 || selected[0].isDisposed())
                return;
            int height = tree.getClientArea().height - (tree.getHeaderVisible() ? tree.getHeaderHeight() : 0);
            int visibleRows = Math.max(1, height / Math.max(1, tree.getItemHeight()));
            TreeItem top = selected[0];
            for (int i = 0; i < (visibleRows - 1) / 2; i++)
            {
                TreeItem parent = top.getParentItem();
                int index = parent == null ? tree.indexOf(top) : parent.indexOf(top);
                if (index <= 0)
                {
                    if (parent == null)
                        break;
                    top = parent;
                }
                else
                {
                    top = parent == null ? tree.getItem(index - 1) : parent.getItem(index - 1);
                    while (top.getExpanded() && top.getItemCount() > 0)
                        top = top.getItem(top.getItemCount() - 1);
                }
            }
            tree.setTopItem(top);
        }

        /** Итог {@link #revealFqn}: строка активирована / объекта нет / строка или сравнение недоступны. */
        enum RevealResult
        {
            OK, NOT_IN_COMPARISON, ROW_UNAVAILABLE, COMPARISON_UNAVAILABLE
        }

        /** Развернуть цепочку родителей, не трогая сам {@code node}. */
        private static void expandAncestorsOnly(AbstractTreeViewer viewer, IPartialModelNode node)
        {
            ArrayList<IPartialModelNode> ancestors = new ArrayList<>();
            for (IPartialModelNode p = node.getParent(); p != null; p = p.getParent())
                ancestors.add(p);
            for (int i = ancestors.size() - 1; i >= 0; i--)
                viewer.setExpandedState(ancestors.get(i), true);
        }

        private static String resolveFqn(Object navigatorElement)
        {
            if (navigatorElement == null)
                return null;
            String fullName = GetRef.fullNameFromNavigatorElement(navigatorElement);
            if (fullName == null || fullName.isBlank())
                return null;
            return MdTypeMapping.anyFullNameToBmFqn(fullName);
        }

        private static TopComparisonNode findTopNode(IComparisonSession session, String fqn)
        {
            TopComparisonNode top = session.getTopNode(fqn, ComparisonSide.MAIN);
            if (top != null)
                return top;
            top = session.getTopNode(fqn, ComparisonSide.OTHER);
            if (top != null)
                return top;
            top = session.getTopNode(fqn, ComparisonSide.COMMON_ANCESTOR);
            return top;
        }

        private static void ensurePartialModel(IEditorPart editor)
        {
            Object listObj = Global.getField(editor, "comparisonArtifactsList"); //$NON-NLS-1$
            if (!(listObj instanceof List<?> list) || list.isEmpty())
                return;
            Object artifact = list.get(0);
            if (artifact == null)
                return;
            if (Global.call(artifact, "getPartialModel") != null) //$NON-NLS-1$
                return;
            Global.invokeVoid(editor, "createPartialModelForArtifact", artifact); //$NON-NLS-1$
        }

        private static IPartialModel partialModelOf(IEditorPart editor)
        {
            Object listObj = Global.getField(editor, "comparisonArtifactsList"); //$NON-NLS-1$
            if (!(listObj instanceof List<?> list))
                return null;
            for (Object artifact : list)
            {
                Object pm = Global.call(artifact, "getPartialModel"); //$NON-NLS-1$
                if (pm instanceof IPartialModel model)
                    return model;
            }
            return null;
        }

        /**
         * Находит UI-узел для {@code top}: сначала {@link IPartialModel#getDirectNode},
         * иначе материализует предков через {@link ITreeContentProvider#getChildren}.
         */
        private static IPartialModelNode resolvePartialNode(
                IEditorPart editor, AbstractTreeViewer viewer, ComparisonNode top)
        {
            long targetId = top.bmGetId();
            IPartialModel pm = partialModelOf(editor);
            if (pm != null)
            {
                IDirectPartialModelNode direct = pm.getDirectNode(targetId);
                if (direct != null)
                    return direct;
                ICollectionPartialNode collection = pm.getCollectionNode(targetId);
                if (collection != null)
                    return collection;
            }

            if (!(viewer.getContentProvider() instanceof ITreeContentProvider cp))
                return null;

            HashSet<Long> pathIds = new HashSet<>();
            for (ComparisonNode n = top; n != null; n = n.getParent())
                pathIds.add(n.bmGetId());

            Object[] roots = cp.getElements(viewer.getInput());
            return findAlongPath(cp, roots, pathIds, targetId, pm);
        }

        private static IPartialModelNode findAlongPath(
                ITreeContentProvider cp,
                Object[] siblings,
                Set<Long> pathIds,
                long targetId,
                IPartialModel pm)
        {
            if (siblings == null)
                return null;
            for (Object sibling : siblings)
            {
                if (sibling instanceof IPartialModelNode node && node.getNodeId() == targetId)
                    return node;
            }
            boolean pathChildPresent = false;
            for (Object sibling : siblings)
            {
                if (sibling instanceof IPartialModelNode node && pathIds.contains(node.getNodeId()))
                {
                    pathChildPresent = true;
                    break;
                }
            }
            for (Object sibling : siblings)
            {
                if (!(sibling instanceof IPartialModelNode node))
                    continue;
                if (pathChildPresent && !pathIds.contains(node.getNodeId()))
                    continue;
                Object[] children = cp.getChildren(node);
                if (pm != null)
                {
                    IDirectPartialModelNode direct = pm.getDirectNode(targetId);
                    if (direct != null)
                        return direct;
                    ICollectionPartialNode collection = pm.getCollectionNode(targetId);
                    if (collection != null)
                        return collection;
                }
                IPartialModelNode found = findAlongPath(cp, children, pathIds, targetId, pm);
                if (found != null)
                    return found;
            }
            return null;
        }
    }
}
