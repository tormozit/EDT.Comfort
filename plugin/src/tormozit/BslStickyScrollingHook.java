package tormozit;

import java.io.ByteArrayInputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

import org.eclipse.core.runtime.ContributorFactoryOSGi;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IExecutableExtensionFactory;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.ListenerList;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.Status;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.jface.preference.IPreferencePage;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.IViewportListener;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.ISourceViewer;
import org.eclipse.jface.text.source.projection.IProjectionPosition;
import org.eclipse.jface.text.source.projection.ProjectionAnnotation;
import org.eclipse.jface.text.source.projection.ProjectionAnnotationModel;
import org.eclipse.jface.text.source.projection.ProjectionViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.texteditor.AbstractTextEditor;
import org.eclipse.xtext.RuleCall;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.osgi.framework.Bundle;

import com._1c.g5.v8.dt.bsl.model.IfPreprocessor;
import com._1c.g5.v8.dt.bsl.model.PreprocessorConditional;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;

/** Заголовки доступных для свёртки блоков BSL для штатного закрепления строк Eclipse. */
public final class BslStickyScrollingHook implements IStartup
{
    static final String PREFERENCE_PAGE = "org.eclipse.ui.preferencePages.GeneralTextEditor"; //$NON-NLS-1$
    static final String PREFERENCE_LABEL = "Закреплять заголовки при прокрутке"; //$NON-NLS-1$
    private static final String PREFERENCE_KEY = "stickyScrollingEnabled"; //$NON-NLS-1$
    private static final String PREFERENCE_PAGE_CLASS =
        "org.eclipse.ui.internal.editors.text.TextEditorDefaultsPreferencePage"; //$NON-NLS-1$
    private static final String TOPIC = "bsl-sticky-scrolling"; //$NON-NLS-1$
    private static final String EDITORS = "org.eclipse.ui.editors"; //$NON-NLS-1$
    private static final String EXTENSION_POINT = EDITORS + ".stickyLinesProviders"; //$NON-NLS-1$
    private static final String EXTENSION_ID = "bslStickyLines"; //$NON-NLS-1$
    private static final String API = "org.eclipse.ui.texteditor.stickyscroll."; //$NON-NLS-1$
    private static final String MESSAGES =
        "org.eclipse.ui.internal.editors.text.TextEditorMessages"; //$NON-NLS-1$
    private static final String PREFERENCE_PREFIX = "TextEditorDefaultsPreferencePage_stickyScrolling"; //$NON-NLS-1$
    private static final String DIALOG_HOOK = "tormozit.stickyScrolling.dialogHook"; //$NON-NLS-1$
    private static final String EDITOR_HOOK = "tormozit.stickyScrolling.editorHook"; //$NON-NLS-1$
    private static String stockPreferenceLabel;

    static boolean isAvailable()
    {
        IExtensionRegistry registry = Platform.getExtensionRegistry();
        return registry != null && registry.getExtensionPoint(EXTENSION_POINT) != null;
    }

    static void registerProvider(Bundle bundle)
    {
        IExtensionRegistry registry = Platform.getExtensionRegistry();
        if (registry == null || registry.getExtensionPoint(EXTENSION_POINT) == null)
        {
            Global.tempLog(TOPIC, "Точка расширения для закрепления строк недоступна");
            return;
        }

        String extensionId = bundle.getSymbolicName() + "." + EXTENSION_ID; //$NON-NLS-1$
        if (registry.getExtension(EXTENSION_POINT, extensionId) != null)
        {
            Global.tempLog(TOPIC, "Поставщик уже зарегистрирован");
            return;
        }

        // Целевая платформа PDE старше точки расширения. Регистрируем вклад только в работающей EDT.
        String xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <plugin>
              <extension point="%s" id="%s">
                <stickyLinesProvider id="%s" class="%s">
                  <enabledWhen>
                    <with variable="editor">
                      <instanceof value="com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor"/>
                    </with>
                  </enabledWhen>
                </stickyLinesProvider>
              </extension>
            </plugin>
            """.formatted(EXTENSION_POINT, EXTENSION_ID, extensionId, ProviderFactory.class.getName()); //$NON-NLS-1$
        try
        {
            // ExtensionRegistry предоставляет отдельный токен для непостоянных вкладов.
            Object token = registry.getClass().getMethod("getTemporaryUserToken").invoke(registry); //$NON-NLS-1$
            var input = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
            boolean added = registry.addContribution(input, ContributorFactoryOSGi.createContributor(bundle),
                false, extensionId, null, token);
            Global.tempLog(TOPIC, "Регистрация поставщика: добавлен=" + added + ", найден="
                + (registry.getExtension(EXTENSION_POINT, extensionId) != null));
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError e)
        {
            Global.tempLogException(TOPIC, "Регистрация поставщика BSL", e);
        }
    }

    @Override
    public void earlyStartup()
    {
        Bundle editors = Platform.getBundle(EDITORS);
        if (editors == null || !isAvailable())
            return;

        Display display = PlatformUI.getWorkbench().getDisplay();
        display.asyncExec(() ->
        {
            renamePreferences(editors);
            display.addFilter(SWT.Show, event ->
            {
                if (!(event.widget instanceof Shell shell) || shell.getData(DIALOG_HOOK) != null
                    || !(shell.getData() instanceof PreferenceDialog dialog))
                    return;
                shell.setData(DIALOG_HOOK, Boolean.TRUE);
                dialog.addPageChangedListener(change -> patchPreference(change.getSelectedPage(), false));
                patchPreference(dialog.getSelectedPage(), false);
            });
        });
    }

    private static void renamePreferences(Bundle editors)
    {
        Global.tempLog(TOPIC, "Настройки Eclipse " + editors.getVersion());
        try
        {
            Class<?> messages = editors.loadClass(MESSAGES);
            var enabled = messages.getField(PREFERENCE_PREFIX + "Enabled"); //$NON-NLS-1$
            var count = messages.getField(PREFERENCE_PREFIX + "MaximumCount"); //$NON-NLS-1$
            var description = messages.getField(PREFERENCE_PREFIX + "MaximumCount_description"); //$NON-NLS-1$
            // Поля публичные, но класс TextEditorMessages имеет пакетную видимость.
            enabled.setAccessible(true);
            stockPreferenceLabel = (String)enabled.get(null);
            if (Platform.getNL().startsWith("ru")) //$NON-NLS-1$
            {
                count.setAccessible(true);
                description.setAccessible(true);
                enabled.set(null, PREFERENCE_LABEL);
                count.set(null, "Максимум закреплённых строк:");
                description.set(null, "Сколько заголовков может оставаться над текстом при прокрутке.");
            }
            Global.tempLog(TOPIC, "Название флажка: " + enabled.get(null));
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError e)
        {
            Global.tempLogException(TOPIC, "Переименование настроек", e);
        }
    }

    static void focusPreference(Shell shell)
    {
        if (shell.getData() instanceof PreferenceDialog dialog)
            patchPreference(dialog.getSelectedPage(), true);
    }

    private static void patchPreference(Object selected, boolean focus)
    {
        if (!(selected instanceof IPreferencePage page)
            || !PREFERENCE_PAGE_CLASS.equals(page.getClass().getName()) || page.getControl() == null)
            return;

        Button button = findPreferenceButton(page.getControl());
        Global.tempLog(TOPIC, "Флажок на странице «Текстовые редакторы»: найден=" + (button != null)
            + ", переход=" + focus);
        if (button == null)
            return;

        button.setToolTipText(TooltipText.wrap(button,
            "Закреплять заголовки над текстом при прокрутке. В модулях BSL настройка также действует, "
            + "когда включён флажок Комфорта «Отображать начало конструкции в её конце». "
            + "Сохранённое значение этой настройки при этом не меняется."));
        if (focus)
        {
            for (Composite parent = button.getParent(); parent != null; parent = parent.getParent())
                if (parent instanceof ScrolledComposite scroll)
                    scroll.showControl(button);
            button.setFocus();
        }
    }

    private static Button findPreferenceButton(Control control)
    {
        if (control instanceof Button button && (button.getStyle() & SWT.CHECK) != 0
            && (PREFERENCE_LABEL.equals(button.getText()) || button.getText().equals(stockPreferenceLabel)))
            return button;
        if (control instanceof Composite composite)
        {
            for (Control child : composite.getChildren())
            {
                Button match = findPreferenceButton(child);
                if (match != null)
                    return match;
            }
        }
        return null;
    }

    static void configureEditor(BslXtextEditor editor, StyledText widget)
    {
        if (!isAvailable() || widget.getData(EDITOR_HOOK) != null)
            return;

        try
        {
            // Eclipse смотрит в хранилище редактора и при создании обработчика, и при смене настройки.
            Method getter = AbstractTextEditor.class.getDeclaredMethod("getPreferenceStore"); //$NON-NLS-1$
            Method setter = AbstractTextEditor.class.getDeclaredMethod("setPreferenceStore", IPreferenceStore.class); //$NON-NLS-1$
            getter.setAccessible(true);
            setter.setAccessible(true);
            IPreferenceStore original = (IPreferenceStore)getter.invoke(editor);
            EditorPreference preference = new EditorPreference(original, editor, widget);
            setter.invoke(editor, preference.store);
            widget.setData(EDITOR_HOOK, preference);
            preference.install();
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError e)
        {
            Global.tempLogException(TOPIC, "Подключение настройки редактора BSL", e);
        }
    }

    private static final class EditorPreference implements InvocationHandler
    {
        private final IPreferenceStore original;
        private final IPreferenceStore comfort = ComfortSettings.getInstance().getPreferenceStore();
        private final BslXtextEditor editor;
        private final StyledText widget;
        private final Display display;
        private final IPreferenceStore store;
        private final ListenerList<IPropertyChangeListener> listeners = new ListenerList<>();
        private final IPropertyChangeListener originalListener = this::originalChanged;
        private final IPropertyChangeListener comfortListener = event ->
        {
            if (ComfortSettings.PREF_BRACKET_CONTENT_HINT_ENABLED.equals(event.getProperty()))
                scheduleRefresh();
        };
        private volatile boolean effective;

        EditorPreference(IPreferenceStore original, BslXtextEditor editor, StyledText widget)
        {
            this.original = original;
            this.editor = editor;
            this.widget = widget;
            display = widget.getDisplay();
            effective = original.getBoolean(PREFERENCE_KEY);
            store = (IPreferenceStore)Proxy.newProxyInstance(IPreferenceStore.class.getClassLoader(),
                new Class<?>[] { IPreferenceStore.class }, this);
        }

        void install()
        {
            original.addPropertyChangeListener(originalListener);
            comfort.addPropertyChangeListener(comfortListener);
            widget.addDisposeListener(event ->
            {
                original.removePropertyChangeListener(originalListener);
                comfort.removePropertyChangeListener(comfortListener);
            });
            refresh();
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable
        {
            switch (method.getName())
            {
                case "addPropertyChangeListener": //$NON-NLS-1$
                    listeners.add((IPropertyChangeListener)args[0]);
                    return null;
                case "removePropertyChangeListener": //$NON-NLS-1$
                    listeners.remove((IPropertyChangeListener)args[0]);
                    return null;
                case "getBoolean": //$NON-NLS-1$
                    if (PREFERENCE_KEY.equals(args[0]))
                        return effective;
                    break;
                case "equals": //$NON-NLS-1$
                    return proxy == args[0];
                case "hashCode": //$NON-NLS-1$
                    return System.identityHashCode(proxy);
                default:
                    break;
            }
            try
            {
                return method.invoke(original, args);
            }
            catch (InvocationTargetException e)
            {
                throw e.getCause();
            }
        }

        private void originalChanged(PropertyChangeEvent event)
        {
            if (PREFERENCE_KEY.equals(event.getProperty()))
                scheduleRefresh();
            else
                notifyListeners(event);
        }

        private void scheduleRefresh()
        {
            if (Display.getCurrent() == display)
                refresh();
            else if (!display.isDisposed())
                display.asyncExec(this::refresh);
        }

        private void refresh()
        {
            if (widget.isDisposed())
                return;
            boolean saved = original.getBoolean(PREFERENCE_KEY);
            boolean forced = comfort.getBoolean(ComfortSettings.PREF_BRACKET_CONTENT_HINT_ENABLED);
            boolean previous = effective;
            effective = saved || forced;
            Global.tempLog(TOPIC, "Редактор BSL: штатный флажок=" + saved + ", Комфорт=" + forced
                + ", закрепление=" + effective + ", до изменения=" + previous);
            // Повторное событие true создаёт ещё один штатный обработчик.
            if (previous != effective)
            {
                notifyListeners(new PropertyChangeEvent(store, PREFERENCE_KEY, previous, effective));
                if (effective && !widget.isDisposed())
                {
                    Object handler = Global.getField(editor, "fStickyScrollingHandler"); //$NON-NLS-1$
                    Global.tempLog(TOPIC, "Обработчик после включения: найден=" + (handler != null));
                    if (handler instanceof IViewportListener viewport)
                        viewport.viewportChanged(widget.getTopPixel());
                }
            }
        }

        private void notifyListeners(PropertyChangeEvent event)
        {
            for (IPropertyChangeListener listener : listeners)
                listener.propertyChange(event);
        }
    }

    /**
     * Интерфейс поставщика появился в Eclipse 4.38. Фабрика загружает его из бандла редакторов,
     * чтобы основной плагин по-прежнему собирался на целевой платформе без этого интерфейса.
     */
    public static final class ProviderFactory implements IExecutableExtensionFactory
    {
        @Override
        public Object create() throws CoreException
        {
            Bundle editors = Platform.getBundle(EDITORS);
            Global.tempLog(TOPIC, "Создание поставщика BSL");
            try
            {
                Class<?> provider = editors.loadClass(API + "IStickyLinesProvider"); //$NON-NLS-1$
                Constructor<?> line = editors.loadClass(API + "StickyLine") //$NON-NLS-1$
                    .getConstructor(int.class, ISourceViewer.class);
                return Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] { provider },
                    new Provider(line));
            }
            catch (ReflectiveOperationException | RuntimeException | LinkageError e)
            {
                Global.tempLogException(TOPIC, "Создание поставщика BSL", e);
                throw new CoreException(new Status(IStatus.ERROR, Activator.PLUGIN_ID,
                    "Не удалось подключить закрепление заголовков BSL", e));
            }
        }
    }

    private static final class Provider implements InvocationHandler
    {
        private final Constructor<?> lineConstructor;
        private final Map<Integer, Integer> preprocessorOpeners = new HashMap<>();
        private WeakReference<IDocument> cachedDocument = new WeakReference<>(null);
        private long cachedStamp = IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;

        Provider(Constructor<?> lineConstructor)
        {
            this.lineConstructor = lineConstructor;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args)
        {
            if (method.getDeclaringClass() == Object.class)
            {
                return switch (method.getName())
                {
                    case "equals" -> proxy == args[0]; //$NON-NLS-1$
                    case "hashCode" -> System.identityHashCode(proxy); //$NON-NLS-1$
                    default -> BslStickyScrollingHook.class.getName();
                };
            }

            int topLine = (int)args[1];
            try
            {
                if (!(args[0] instanceof ProjectionViewer viewer) || !viewer.isProjectionMode())
                {
                    Global.tempLog(TOPIC, "Верхняя строка " + topLine + ", проекция выключена");
                    return List.of();
                }

                SortedSet<Integer> lines = headerLines(viewer, topLine);
                List<Object> result = new ArrayList<>(lines.size());
                for (int line : lines)
                    result.add(lineConstructor.newInstance(line, viewer));
                Global.tempLog(TOPIC, "Верхняя строка " + topLine + ", заголовки свёрток " + lines);
                return result;
            }
            catch (BadLocationException | ReflectiveOperationException | RuntimeException e)
            {
                Global.tempLogException(TOPIC, "Верхняя строка " + topLine, e);
                return List.of();
            }
        }

        private SortedSet<Integer> headerLines(ProjectionViewer viewer, int topLine)
            throws BadLocationException
        {
            SortedSet<Integer> lines = new TreeSet<>();
            ProjectionAnnotationModel model = viewer.getProjectionAnnotationModel();
            IDocument document = viewer.getDocument();
            if (model == null || document == null)
                return lines;

            int topOffset = document.getLineOffset(topLine);
            int topLength = document.getLineLength(topLine);
            if (topLength == 0)
                return lines;

            // Состав модели учитывает настройки свёртки. В неё входят и раскрытые блоки.
            var annotations = model.getAnnotationIterator(topOffset, topLength, true, true);
            while (annotations.hasNext())
            {
                Annotation annotation = annotations.next();
                if (!(annotation instanceof ProjectionAnnotation))
                    continue;
                Position position = model.getPosition(annotation);
                if (position == null || position.isDeleted() || !position.overlapsWith(topOffset, topLength))
                    continue;

                int caption = position.getOffset();
                if (position instanceof IProjectionPosition projection)
                    caption += projection.computeCaptionOffset(document);
                if (caption < position.getOffset() || caption >= topOffset + topLength)
                    continue;

                int line = document.getLineOfOffset(caption);
                if (line < topLine && viewer.modelLine2WidgetLine(line) >= 0)
                    lines.add(line);
                Integer opener = preprocessorOpener(document, line);
                if (opener != null && opener < topLine && viewer.modelLine2WidgetLine(opener) >= 0)
                    lines.add(opener);
            }
            return lines;
        }

        private Integer preprocessorOpener(IDocument document, int line) throws BadLocationException
        {
            if (!(document instanceof IXtextDocument bsl) || !(document instanceof IDocumentExtension4 stamped))
                return null;
            IRegion header = document.getLineInformation(line);
            int offset = header.getOffset();
            int end = offset + header.getLength();
            while (offset < end && Character.isWhitespace(document.getChar(offset)))
                offset++;
            if (offset >= end || document.getChar(offset) != '#')
                return null;

            long stamp = stamped.getModificationStamp();
            if (cachedDocument.get() != document || cachedStamp != stamp)
            {
                preprocessorOpeners.clear();
                cachedDocument = new WeakReference<>(document);
                cachedStamp = stamp;
            }
            int directive = offset;
            Integer openerOffset = preprocessorOpeners.get(directive);
            boolean cached = openerOffset != null;
            if (!cached)
            {
                int length = document.getLength();
                openerOffset = ContentAssistSessionReloader.readOnlyPeekAst(bsl,
                    resource -> openingDirective(resource, directive, length));
                if (openerOffset != null && stamp != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                    preprocessorOpeners.put(directive, openerOffset);
            }
            Integer opener = openerOffset == null || openerOffset < 0 ? null : document.getLineOfOffset(openerOffset);
            Global.tempLog(TOPIC, "Директива на строке " + line + ", открывающий #Если: " + opener
                + ", из кэша=" + cached);
            return opener;
        }

        private static Integer openingDirective(XtextResource resource, int offset, int length)
        {
            if (resource == null || resource.getParseResult() == null)
                return null;
            var root = resource.getParseResult().getRootNode();
            if (root == null || root.getTotalLength() != length)
                return null;
            var leaf = BslNodeLookup.leafAt(root, offset);
            if (leaf == null || !(leaf.getGrammarElement() instanceof RuleCall call))
                return -1;
            String rule = call.getRule().getName();
            if (!"ELSE_PREPROCESSOR".equals(rule) && !"ELSEIF_PREPROCESSOR".equals(rule)) //$NON-NLS-1$ //$NON-NLS-2$
                return -1;
            EObject owner = NodeModelUtils.findActualSemanticObjectFor(leaf);
            if (owner instanceof PreprocessorConditional)
                owner = owner.eContainer();
            if (!(owner instanceof IfPreprocessor))
                return -1;
            var node = NodeModelUtils.findActualNodeFor(owner);
            return node == null || node.getOffset() >= offset ? null : node.getOffset();
        }
    }
}
