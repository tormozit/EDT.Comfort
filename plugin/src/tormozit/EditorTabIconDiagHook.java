package tormozit;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.net.URL;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Platform;
import org.eclipse.e4.ui.model.application.ui.MElementContainer;
import org.eclipse.e4.ui.model.application.ui.MUIElement;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartConstants;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.forms.editor.FormEditor;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.md.ui.aef.providers.AdoptedMdObjectDecorator;
import com._1c.g5.v8.dt.md.ui.editor.base.DtGranularEditor;
import com._1c.g5.v8.dt.metadata.mdclass.MdObject;
import com._1c.g5.v8.dt.metadata.mdclass.ObjectBelonging;
import com._1c.g5.v8.dt.validation.marker.IMarkerUpdateListener;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;
import com._1c.g5.v8.dt.validation.marker.MarkerSeverity;

/**
 * Обход штатной пропажи иконок вкладок панели редакторов
 * (<a href="https://github.com/tormozit/EDT.Comfort/issues/400">issue 400</a>).
 * {@code DtGranularEditor.dispose()} уничтожает {@code titleImage} после декоратора;
 * кэш {@code DecoratorManager} отдаёт тот же {@code Image} другим вкладкам того же типа —
 * после закрытия одной вкладки у соседних остаётся disposed-картинка.
 * Восстанавливает живую иконку (title image или {@code iconURI}).
 */
public final class EditorTabIconDiagHook implements IStartup
{
    private static final String KEY_WATCHED = "tormozit.editorTabIconDiag.watched"; //$NON-NLS-1$
    private static final String KEY_SNAP = "tormozit.editorTabIconDiag.snap"; //$NON-NLS-1$
    private static final String OVERRIDE_ICON_KEY = "e4_override_icon_image_key"; //$NON-NLS-1$
    /** Однократная проверка соседей после закрытия вкладки: dispose titleImage идёт после partClosed. */
    private static final int CLOSE_SCAN_MS = 100;

    private static final Map<IWorkbenchPart, IPropertyListener> TITLE_LISTENERS = new IdentityHashMap<>();
    private static final List<CTabFolder> WATCHED = new ArrayList<>();
    private static final AtomicBoolean MARKER_PASS_PENDING = new AtomicBoolean();
    /**
     * Редакторы, пропущенные проходом по маркерам: вкладка не показана (не уместилась в полосу
     * вкладок, папка скрыта). Обновляются, когда вкладка снова видна — при изменении размера или показе
     * папки, закрытии вкладки, выводе редактора наверх.
     */
    private static final Set<IEditorPart> STALE = java.util.Collections.newSetFromMap(new IdentityHashMap<>());

    @Override
    public void earlyStartup()
    {
        Display.getDefault().asyncExec(EditorTabIconDiagHook::install);
    }

    private static void install()
    {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed())
            return;
        IWorkbench workbench = PlatformUI.getWorkbench();
        IMarkerManagerV2 markers = Global.getOsgiService(IMarkerManagerV2.class);
        if (markers != null)
        {
            // События маркеров идут пачками (сотни при старте и проверке): один проход на пачку.
            // Каждый проход читает BM в UI (getModel), а при ждущей служебной операции BM любое
            // чтение ждёт её — лишние проходы замораживали UI.
            IMarkerUpdateListener listener = event ->
            {
                if (!display.isDisposed() && MARKER_PASS_PENDING.compareAndSet(false, true))
                    display.asyncExec(() ->
                    {
                        MARKER_PASS_PENDING.set(false);
                        if (display.isDisposed() || workbench.isClosing())
                            return;
                        markerPass();
                    });
            };
            markers.addListener(listener);
            display.disposeExec(() -> markers.removeListener(listener));
        }
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows())
            hookWindow(window);
        workbench.addWindowListener(new IWindowListener()
        {
            @Override public void windowOpened(IWorkbenchWindow w) { hookWindow(w); }
            @Override public void windowActivated(IWorkbenchWindow w) {}
            @Override public void windowDeactivated(IWorkbenchWindow w) {}
            @Override public void windowClosed(IWorkbenchWindow w) {}
        });
        scanAll("install"); //$NON-NLS-1$
    }

    /** Обновление значков по маркерам — только у показанных вкладок, остальные помечаются. */
    private static void markerPass()
    {
        for (IWorkbenchPart part : new ArrayList<>(TITLE_LISTENERS.keySet()))
        {
            if (!(part instanceof IEditorPart editor))
                continue;
            if (isTabShowing(editor))
            {
                STALE.remove(editor);
                applyTitleImage(editor, titleImageOf(editor));
            }
            else
                STALE.add(editor);
        }
    }

    static void editorProblemsChanged(IXtextDocument document)
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;
        Display display = PlatformUI.getWorkbench().getDisplay();
        if (display.isDisposed())
            return;
        display.asyncExec(() ->
        {
            if (PlatformUI.getWorkbench().isClosing())
                return;
            for (IWorkbenchPart part : new ArrayList<>(TITLE_LISTENERS.keySet()))
            {
                if (!(part instanceof IEditorPart editor))
                    continue;
                var bsl = GetRef.getActiveBslEditor(editor);
                if (bsl == null || bsl.getDocument() != document)
                    continue;
                if (isTabShowing(editor))
                {
                    STALE.remove(editor);
                    applyTitleImage(editor, titleImageOf(editor));
                }
                else
                    STALE.add(editor);
            }
        });
    }

    private static final AtomicBoolean STALE_PASS_PENDING = new AtomicBoolean();

    /** Отложенное обновление пропущенных вкладок, которые теперь показаны. */
    private static void scheduleStalePass(Display display)
    {
        if (STALE.isEmpty() || display == null || display.isDisposed()
            || !STALE_PASS_PENDING.compareAndSet(false, true))
            return;
        display.asyncExec(() ->
        {
            STALE_PASS_PENDING.set(false);
            if (display.isDisposed() || !PlatformUI.isWorkbenchRunning() || PlatformUI.getWorkbench().isClosing())
                return;
            for (IEditorPart editor : new ArrayList<>(STALE))
            {
                if (!TITLE_LISTENERS.containsKey(editor))
                {
                    STALE.remove(editor);
                    continue;
                }
                if (!isTabShowing(editor))
                    continue;
                STALE.remove(editor);
                applyTitleImage(editor, titleImageOf(editor));
            }
        });
    }

    /** Вкладка редактора видна в полосе вкладок показанной папки (не ушла в список скрытых вкладок). */
    private static boolean isTabShowing(IEditorPart editor)
    {
        CTabFolder folder = folderOf(editor);
        if (folder == null || !folder.isVisible())
            return false;
        CTabItem item = itemOf(editor, folder);
        return item != null && !item.isDisposed() && item.isShowing();
    }

    private static void hookWindow(IWorkbenchWindow window)
    {
        if (window == null)
            return;
        for (IWorkbenchPage page : window.getPages())
        {
            if (page == null)
                continue;
            IEditorPart active = page.getActiveEditor();
            if (active != null)
                hookEditor(active);
            for (IEditorReference ref : page.getEditorReferences())
            {
                IEditorPart editor = ref.getEditor(false);
                if (editor != null && editor != active)
                    hookEditor(editor);
            }
        }
        window.getPartService().addPartListener(new IPartListener2()
        {
            @Override
            public void partOpened(IWorkbenchPartReference ref)
            {
                hookFromRef(ref);
            }

            @Override
            public void partActivated(IWorkbenchPartReference ref)
            {
                hookFromRef(ref);
            }

            @Override
            public void partVisible(IWorkbenchPartReference ref)
            {
                hookFromRef(ref);
            }

            @Override
            public void partBroughtToTop(IWorkbenchPartReference ref)
            {
                hookFromRef(ref);
            }

            @Override
            public void partClosed(IWorkbenchPartReference ref)
            {
                IWorkbenchPart part = ref != null ? ref.getPart(false) : null;
                unhookPart(part);
                Display display = Display.getCurrent();
                if (display == null || display.isDisposed())
                    return;
                scanAll("closed"); //$NON-NLS-1$
                // Освободилось место в полосе вкладок — скрытые вкладки могли показаться.
                scheduleStalePass(display);
                display.timerExec(CLOSE_SCAN_MS, () ->
                {
                    if (!display.isDisposed())
                        scanAll("closed-delayed"); //$NON-NLS-1$
                });
            }

            @Override public void partDeactivated(IWorkbenchPartReference ref) {}
            @Override public void partHidden(IWorkbenchPartReference ref) {}
            @Override public void partInputChanged(IWorkbenchPartReference ref) {}
        });
    }

    private static void hookFromRef(IWorkbenchPartReference ref)
    {
        if (!(ref instanceof IEditorReference editorRef))
            return;
        IEditorPart editor = editorRef.getEditor(false);
        if (editor != null)
            hookEditor(editor);
    }

    private static void hookEditor(IEditorPart editor)
    {
        if (editor == null)
            return;
        try
        {
            watchFolder(folderOf(editor));
            if (!TITLE_LISTENERS.containsKey(editor))
            {
                IPropertyListener listener = (source, propId) ->
                {
                    if (propId != IWorkbenchPartConstants.PROP_TITLE)
                        return;
                    MPart mpart = mpartOf(editor);
                    clearDisposedOverride(mpart);
                    // Наш слушатель идёт после штатного, что ставит на вкладку картинку с значком
                    // проблемы: исправляем сразу, а не после asyncExec, иначе значок расширения мигает.
                    Image decorated = titleImageOf(editor);
                    applyTitleImage(editor, decorated);
                    Display display = Display.getCurrent();
                    if (display != null)
                        display.asyncExec(() -> restoreAfterTitleChange(editor));
                };
                TITLE_LISTENERS.put(editor, listener);
                editor.addPropertyListener(listener);
            }
            STALE.remove(editor);
            applyTitleImage(editor, titleImageOf(editor));
        }
        catch (RuntimeException ex)
        {
        }
    }

    private static void unhookPart(IWorkbenchPart part)
    {
        if (part == null)
            return;
        if (part instanceof IEditorPart editor)
            STALE.remove(editor);
        IPropertyListener listener = TITLE_LISTENERS.remove(part);
        if (listener != null)
        {
            try
            {
                part.removePropertyListener(listener);
            }
            catch (RuntimeException ignored)
            {
            }
        }
    }

    private static void scanAll(String reason)
    {
        if (!PlatformUI.isWorkbenchRunning())
            return;
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            if (window == null)
                continue;
            for (IWorkbenchPage page : window.getPages())
            {
                if (page == null)
                    continue;
                IEditorPart active = page.getActiveEditor();
                if (active != null)
                    watchFolder(folderOf(active));
                for (IEditorReference ref : page.getEditorReferences())
                {
                    IEditorPart editor = ref.getEditor(false);
                    if (editor != null)
                        watchFolder(folderOf(editor));
                }
            }
        }
        for (int i = WATCHED.size() - 1; i >= 0; i--)
        {
            CTabFolder folder = WATCHED.get(i);
            if (folder.isDisposed())
            {
                WATCHED.remove(i);
                continue;
            }
            scanFolder(folder, reason);
        }
    }

    private static void watchFolder(CTabFolder folder)
    {
        if (folder == null || folder.isDisposed())
            return;
        if (folder.getData(KEY_WATCHED) == Boolean.TRUE)
            return;
        folder.setData(KEY_WATCHED, Boolean.TRUE);
        WATCHED.add(folder);
        // Ширина полосы вкладок или видимость папки изменились — пропущенные вкладки могли показаться.
        folder.addListener(SWT.Resize, e -> scheduleStalePass(folder.getDisplay()));
        folder.addListener(SWT.Show, e -> scheduleStalePass(folder.getDisplay()));
        scanFolder(folder, "watch"); //$NON-NLS-1$
    }

    private static void scanFolder(CTabFolder folder, String reason)
    {
        if (folder == null || folder.isDisposed())
            return;
        CTabItem[] items;
        try
        {
            items = folder.getItems();
        }
        catch (RuntimeException ex)
        {
            return;
        }
        for (int i = 0; i < items.length; i++)
        {
            CTabItem item = items[i];
            if (item == null || item.isDisposed())
                continue;
            String now = itemState(item);
            String prev = (String) item.getData(KEY_SNAP);
            if (prev != null && prev.equals(now))
                continue;
            item.setData(KEY_SNAP, now);
            boolean nowOk = "ok".equals(now); //$NON-NLS-1$
            if (!nowOk && (prev == null || "ok".equals(prev))) //$NON-NLS-1$
                tryRestore(item);
        }
    }

    private static void tryRestore(CTabItem item)
    {
        if (restoreItem(item))
            item.setData(KEY_SNAP, itemState(item));
    }

    /**
     * {@code CTabItem.setImage} бросает на уже disposed-картинке, поэтому подставляем
     * живую: title image редактора или иконка из {@code MPart.iconURI}.
     * В {@code e4_override_icon_image_key} кладём живую картинку: иначе StackRenderer
     * вернёт старый override (в том числе живой, но уже без уголка проблем).
     */
    static void applyWorkbenchTabImage(IEditorPart editor, Image image)
    {
        applyTitleImage(editor, image);
    }

    static void applyLiveProblemOverlay(IEditorPart editor, Image overlay)
    {
        if (!usableImage(overlay)
            || !MdEditorTitleNavigatorMenuHook.isLiveProblemOverlay(editor, overlay))
            return;
        applyTitleImage(editor, overlay);
    }

    private static void applyTitleImage(IEditorPart editor, Image image)
    {
        applyTitleImage(editor, image, null);
    }

    /** @param known уже прочитанный объект редактора или {@code null} — прочитать здесь */
    private static void applyTitleImage(IEditorPart editor, Image image, TabModel known)
    {
        if (editor == null)
            return;
        TabModel tab = known != null ? known : TabModel.of(editor);
        // Закрытие соседнего редактора может уничтожить общий Image декоратора EDT.
        // Базовая иконка и критичность из модели позволяют собрать значок заново.
        image = currentProblemImage(tab, image);
        Image extension = extensionWinsImage(tab, image);
        if (extension != null)
            image = extension;
        CTabFolder folder = folderOf(editor);
        CTabItem item = itemOf(editor, folder);
        if (!usableImage(image) || item == null || item.isDisposed())
            return;
        MPart mpart = mpartOf(editor);
        if (mpart == null)
            mpart = mpartOfItem(item);
        clearDisposedOverride(mpart);
        if (mpart != null)
            mpart.getTransientData().put(OVERRIDE_ICON_KEY, image);
        try
        {
            if (item.getImage() != image)
                item.setImage(image);
        }
        catch (RuntimeException ex)
        {
        }
    }

    /**
     * Значок проблемы и значок расширения рисуются в один угол (левый нижний), и первый затирает
     * второй; на вкладке значка расширения может не быть вовсе: базовая иконка редактора «голая».
     * У объекта расширения без проблем и при некритичных проблемах ставим базовую иконку со
     * значком расширения ({@link AdoptedMdObjectDecorator}, как в EDT).
     *
     * @param decorated картинка редактора после декораторов ({@code getTitleImage})
     * @return картинка со значком расширения или {@code null}, если подмена не нужна
     */
    private static Image extensionWinsImage(TabModel tab, Image decorated)
    {
        if (tab.model() == null || !usableImage(decorated))
            return null;
        try
        {
            MdObject mdObject = tab.model();
            if (mdObject.getObjectBelonging() != ObjectBelonging.ADOPTED)
                return null;
            Image base = (Image) SUPER_TITLE_IMAGE.invoke(tab.editor());
            if (!usableImage(base))
                return null;
            MarkerSeverity severity = tab.severity();
            Image withExtension = ADOPTED_DECORATOR.decorateImage(base, mdObject);
            boolean critical = severity == MarkerSeverity.ERRORS || severity == MarkerSeverity.BLOCKER
                || severity == MarkerSeverity.CRITICAL;
            return critical || !usableImage(withExtension) ? null : withExtension;
        }
        catch (Throwable ex)
        {
            return null;
        }
    }

    private static final AdoptedMdObjectDecorator ADOPTED_DECORATOR = new AdoptedMdObjectDecorator();

    /** Читаем маркеры по стабильному BM-id, не ждём асинхронного кэша разных экземпляров getModel(). */
    private static Image currentProblemImage(TabModel tab, Image fallback)
    {
        if (tab.model() == null)
            return fallback;
        try
        {
            MdObject model = tab.model();
            MarkerSeverity severity = tab.severity();
            if (severity == null)
                return fallback;
            Image base = (Image) SUPER_TITLE_IMAGE.invoke(tab.editor());
            if (!usableImage(base))
                return fallback;
            if (model.getObjectBelonging() == ObjectBelonging.ADOPTED)
            {
                Image adopted = ADOPTED_DECORATOR.decorateImage(base, model);
                if (usableImage(adopted))
                    base = adopted;
            }
            Image result = ProblemIndicatorSupport.decorate(base, severity);
            return usableImage(result) ? result : base;
        }
        catch (Throwable ex)
        {
            return fallback;
        }
    }

    /**
     * Объект редактора и важность его маркеров, прочитанные один раз на обновление вкладки:
     * {@code getModel()} у {@code DtGranularEditor} — транзакция BM в UI-потоке.
     * {@code model == null} — не МД-редактор, закрытие среды или объект недоступен.
     */
    private record TabModel(DtGranularEditor<?> editor, MdObject model, MarkerSeverity severity)
    {
        private static final TabModel NONE = new TabModel(null, null, null);

        static TabModel of(IEditorPart editor)
        {
            if (!(editor instanceof DtGranularEditor<?> granular) || SUPER_TITLE_IMAGE == null
                || PlatformUI.getWorkbench().isClosing())
                return NONE;
            try
            {
                if (!(granular.getModel() instanceof MdObject model))
                    return NONE;
                var bsl = GetRef.getActiveBslEditor(editor);
                var document = bsl == null ? null : bsl.getDocument();
                MarkerSeverity live = BslXtextDocumentHook.editorProblemSeverity(document);
                return new TabModel(granular, model,
                    ProblemIndicatorSupport.severity(model, live == null ? null : document.getResourceURI(), live));
            }
            catch (RuntimeException ex)
            {
                return NONE;
            }
        }
    }

    /** {@code FormEditor.getTitleImage()} без декораторов {@code DtGranularEditor}. */
    private static final MethodHandle SUPER_TITLE_IMAGE = superTitleImage();

    private static MethodHandle superTitleImage()
    {
        try
        {
            return MethodHandles.privateLookupIn(DtGranularEditor.class, MethodHandles.lookup())
                .findSpecial(FormEditor.class, "getTitleImage", MethodType.methodType(Image.class), //$NON-NLS-1$
                    DtGranularEditor.class);
        }
        catch (ReflectiveOperationException | RuntimeException ex)
        {
            return null;
        }
    }

    private static boolean restoreItem(CTabItem item)
    {
        if (item == null || item.isDisposed())
            return false;
        IEditorPart editor = editorOf(item);
        Image live = liveImage(editor, mpartOfItem(item));
        if (!usableImage(live))
            return false;
        applyTitleImage(editor, live);
        return "ok".equals(itemState(item)); //$NON-NLS-1$
    }

    private static Image liveImage(IEditorPart editor, MPart mpart)
    {
        Image part = editor != null ? titleImageOf(editor) : null;
        if (usableImage(part))
            return part;
        return imageFromIconURI(mpart != null ? mpart.getIconURI() : null);
    }

    private static void clearDisposedOverride(MPart mpart)
    {
        if (mpart == null)
            return;
        Object override = mpart.getTransientData().get(OVERRIDE_ICON_KEY);
        if (override instanceof Image image && !usableImage(image))
            mpart.getTransientData().remove(OVERRIDE_ICON_KEY);
    }

    private static Image imageFromIconURI(String uri)
    {
        if (uri == null || uri.isEmpty())
            return null;
        String prefix = "platform:/plugin/"; //$NON-NLS-1$
        if (!uri.startsWith(prefix))
            return null;
        String rest = uri.substring(prefix.length());
        int slash = rest.indexOf('/');
        if (slash <= 0)
            return null;
        Bundle bundle = Platform.getBundle(rest.substring(0, slash));
        if (bundle == null)
            return null;
        URL url = FileLocator.find(bundle, new Path(rest.substring(slash)), null);
        if (url == null)
            return null;
        try
        {
            ImageDescriptor descriptor = ImageDescriptor.createFromURL(url);
            return JFaceResources.getResources().createImage(descriptor);
        }
        catch (RuntimeException ex)
        {
            return null;
        }
    }

    private static boolean usableImage(Image image)
    {
        if (image == null)
            return false;
        try
        {
            if (image.isDisposed())
                return false;
            Rectangle bounds = image.getBounds();
            return bounds.width > 0 && bounds.height > 0;
        }
        catch (RuntimeException ex)
        {
            return false;
        }
    }

    private static void logEditor(IEditorPart editor, String reason)
    {
        CTabFolder folder = folderOf(editor);
        watchFolder(folder);
        CTabItem item = itemOf(editor, folder);
        if (item != null && !item.isDisposed())
            tryRestore(item);
    }

    private static void restoreAfterTitleChange(IEditorPart editor)
    {
        if (editor == null)
            return;
        CTabFolder folder = folderOf(editor);
        CTabItem item = itemOf(editor, folder);
        if (item == null || item.isDisposed())
            return;
        Image live = titleImageOf(editor);
        Image current = safeImage(item::getImage);
        TabModel tab = TabModel.of(editor);
        Image extension = extensionWinsImage(tab, live);
        if (extension != null)
        {
            if (current != extension)
                applyTitleImage(editor, live, tab);
            return;
        }
        boolean innerOverlay = MdEditorTabsHook.innerTabsShowProblemOverlay(editor);
        if (innerOverlay && MdEditorTitleNavigatorMenuHook.isLiveProblemOverlay(editor, live))
        {
            applyLiveProblemOverlay(editor, live);
            return;
        }
        Image held = MdEditorTitleNavigatorMenuHook.heldWorkbenchOverlay(editor);
        if (innerOverlay && usableImage(held) && current != held)
        {
            applyTitleImage(editor, held);
            return;
        }
        if (innerOverlay && usableImage(held) && current == held)
            return;
        if (usableImage(live) && current == live && usableImage(current))
            return;
        restoreItem(item);
    }

    private static String itemState(CTabItem item)
    {
        Image image = safeImage(item::getImage);
        if (image == null)
            return "null"; //$NON-NLS-1$
        try
        {
            if (image.isDisposed())
                return "disposed"; //$NON-NLS-1$
            Rectangle bounds = image.getBounds();
            if (bounds.width <= 0 || bounds.height <= 0)
                return "empty"; //$NON-NLS-1$
            return "ok"; //$NON-NLS-1$
        }
        catch (RuntimeException ex)
        {
            return "err"; //$NON-NLS-1$
        }
    }

    private static Image titleImageOf(IEditorPart editor)
    {
        try
        {
            return editor.getTitleImage();
        }
        catch (RuntimeException ex)
        {
            return null;
        }
    }

    private static Image safeImage(Supplier<Image> getter)
    {
        try
        {
            return getter.get();
        }
        catch (RuntimeException ex)
        {
            return null;
        }
    }

    private static CTabFolder folderOf(IEditorPart editor)
    {
        MPart mpart = mpartOf(editor);
        if (mpart == null)
            return null;
        MElementContainer<MUIElement> parent = mpart.getParent();
        if (parent == null)
            return null;
        Object widget = parent.getWidget();
        return widget instanceof CTabFolder folder && !folder.isDisposed() ? folder : null;
    }

    private static CTabItem itemOf(IEditorPart editor, CTabFolder folder)
    {
        if (folder == null || folder.isDisposed() || editor == null)
            return null;
        MPart mpart = mpartOf(editor);
        Object partWidget = mpart != null ? mpart.getWidget() : null;
        for (CTabItem item : folder.getItems())
        {
            if (item == null || item.isDisposed())
                continue;
            if (mpart != null && mpartOfItem(item) == mpart)
                return item;
            Control control = item.getControl();
            if (partWidget instanceof Control pw && (control == pw || isChild(control, pw) || isChild(pw, control)))
                return item;
        }
        return null;
    }

    private static IEditorPart editorOf(CTabItem item)
    {
        MPart itemPart = mpartOfItem(item);
        Control control = item.getControl();
        if (!PlatformUI.isWorkbenchRunning())
            return null;
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            if (window == null)
                continue;
            for (IWorkbenchPage page : window.getPages())
            {
                if (page == null)
                    continue;
                for (IEditorReference ref : page.getEditorReferences())
                {
                    IEditorPart editor = ref.getEditor(false);
                    if (editor == null)
                        continue;
                    MPart mpart = mpartOf(editor);
                    if (itemPart != null && mpart == itemPart)
                        return editor;
                    if (mpart != null && mpart.getWidget() instanceof Control pw
                        && (control == pw || isChild(control, pw) || isChild(pw, control)))
                        return editor;
                }
            }
        }
        return null;
    }

    private static MPart mpartOf(IEditorPart editor)
    {
        try
        {
            if (editor.getSite() == null)
                return null;
            Object raw = editor.getSite().getService(MPart.class);
            return raw instanceof MPart mpart ? mpart : null;
        }
        catch (RuntimeException ex)
        {
            return null;
        }
    }

    private static MPart mpartOfItem(CTabItem item)
    {
        Object data = item.getData("modelElement"); //$NON-NLS-1$
        if (data instanceof MPart mpart)
            return mpart;
        data = item.getData();
        return data instanceof MPart mpart ? mpart : null;
    }

    private static boolean isChild(Control child, Control ancestor)
    {
        if (child == null || ancestor == null || child.isDisposed() || ancestor.isDisposed())
            return false;
        for (Control current = child; current != null && !current.isDisposed(); current = current.getParent())
        {
            if (current == ancestor)
                return true;
        }
        return false;
    }


}
