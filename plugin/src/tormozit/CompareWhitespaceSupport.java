package tormozit;

import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.contentmergeviewer.ITokenComparator;
import org.eclipse.compare.internal.ComparePreferencePage;
import org.eclipse.compare.internal.MergeViewerContentProvider;
import org.eclipse.compare.internal.merge.DocumentMerger;
import org.eclipse.compare.internal.merge.DocumentMerger.IDocumentMergerInput;
import org.eclipse.compare.rangedifferencer.IRangeComparator;
import org.eclipse.compare.rangedifferencer.RangeDifference;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.preference.IPersistentPreferenceStore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.WhitespaceCharacterPainter;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.editors.text.EditorsUI;
import org.eclipse.ui.texteditor.AbstractTextEditor;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Сравнение и визуализация непечатных символов в текстовых панелях.
 *
 * <p>У {@code org.eclipse.xtext.ui.compare.DefaultMergeViewer} метод
 * {@code isEditorBacked} возвращает {@code true}, и штатный
 * {@code org.eclipse.compare.internal.ShowWhitespaceAction} не ставит
 * {@link WhitespaceCharacterPainter} на такие панели. После
 * {@code configureSourceViewer} декорации встроенного редактора объединения
 * часто теряются — на редактируемой стороне (индекс Git, результат объединения
 * и т.п.) маркеры пробелов и табуляций не рисуются, хотя режим включён в
 * «Текстовые редакторы».
 *
 * <p>На стороне с уже установленным штатным painter (как у рабочей копии справа)
 * повторно не рисуем. Установку на «пустые» панели откладываем до завершения
 * {@code configureSourceViewer}, иначе {@link WhitespaceCharacterPainter} может
 * не увидеть advanced graphics и рисовать символы слишком контрастно.
 */
public final class CompareWhitespaceSupport
{
    private static final String IGNORE_WHITESPACE_TOOLTIP =
        "Игнорирует пустые строки, пробельные символы по краям строк и разницу в длине пробельных групп внутри строки. " //$NON-NLS-1$
            + "Появление и исчезновение группы внутри строки остаётся различием."; //$NON-NLS-1$

    private static final Set<SourceViewer> viewers =
        Collections.newSetFromMap(new WeakHashMap<>());

    private static final java.util.Map<SourceViewer, WhitespaceCharacterPainter> painters =
        new WeakHashMap<>();

    private static volatile IPropertyChangeListener preferenceListener;

    private CompareWhitespaceSupport()
    {
    }

    /** Двухсторонний {@code TextMergeViewer} ({@code fLeft}/{@code fRight}). */
    public static void installTwoWay(Object mergeViewer)
    {
        register(MergeViewerReflection.extractSourceViewer(mergeViewer, "fLeft")); //$NON-NLS-1$
        register(MergeViewerReflection.extractSourceViewer(mergeViewer, "fRight")); //$NON-NLS-1$
    }

    /** Добавляет команду в ту же группу, что и переключатель панели «Текущая строка». */
    public static void addIgnoreWhitespaceAction(IToolBarManager toolbar, Control control, CompareConfiguration config)
    {
        if (config == null)
            return;
        String label = "Игнорировать пробелы"; //$NON-NLS-1$
        String property = CompareConfiguration.IGNORE_WHITESPACE;
        Action action = new Action(label, IAction.AS_CHECK_BOX)
        {
            @Override
            public void run()
            {
                config.setProperty(property, Boolean.valueOf(isChecked()));
            }
        };
        URL icon = CompareWhitespaceSupport.class.getResource("/icons/etool16/ignore_whitespace.png"); //$NON-NLS-1$
        action.setImageDescriptor(icon == null ? ImageDescriptor.getMissingImageDescriptor() : ImageDescriptor.createFromURL(icon));
        action.setToolTipText(TooltipText.wrap(control, ignoreWhitespaceTooltip()));
        action.setChecked(Boolean.TRUE.equals(config.getProperty(property)));

        IPropertyChangeListener listener = event ->
        {
            if (property.equals(event.getProperty()) && event.getNewValue() instanceof Boolean checked)
            {
                action.setChecked(checked);
                rememberIgnoreWhitespace(config.getPreferenceStore(), checked);
            }
        };
        config.addPropertyChangeListener(listener);

        ActionContributionItem item = new ActionContributionItem(action);
        toolbar.add(item);
        control.addDisposeListener(event ->
        {
            config.removePropertyChangeListener(listener);
            toolbar.remove(item);
        });
    }

    /** Штатная команда общая для контекстного меню и панелей команд Eclipse. */
    public static void updateIgnoreWhitespaceActionTooltip(IAction action, String property)
    {
        if (CompareConfiguration.IGNORE_WHITESPACE.equals(property))
            action.setToolTipText(TooltipText.wrap(Display.getCurrent(), null, ignoreWhitespaceTooltip()));
    }

    /** Флажок на странице «Сравнение/Исправление» задаёт начальное состояние команды. */
    public static void updateIgnoreWhitespacePreferenceTooltip(Button button, String key)
    {
        if (ComparePreferencePage.IGNORE_WHITESPACE.equals(key))
            button.setToolTipText(TooltipText.wrap(button, ignoreWhitespaceTooltip()));
    }

    private static String ignoreWhitespaceTooltip()
    {
        return IGNORE_WHITESPACE_TOOLTIP + Global.pluginSignForTooltip();
    }

    private static void rememberIgnoreWhitespace(IPreferenceStore store, boolean checked)
    {
        if (store == null || store.getBoolean(ComparePreferencePage.IGNORE_WHITESPACE) == checked)
            return;
        store.setValue(ComparePreferencePage.IGNORE_WHITESPACE, checked);
        if (store instanceof IPersistentPreferenceStore persistent)
        {
            try
            {
                persistent.save();
            }
            catch (IOException ex)
            {
                Global.logError("CompareWhitespace", "[!] Не удалось сохранить режим «Игнорировать пробелы»", ex); //$NON-NLS-1$ //$NON-NLS-2$
            }
        }
    }

    /** Вызывается из DocLineComparator, когда включено «Игнорировать пробелы». */
    public static boolean equalIgnoringWhitespace(String left, String right)
    {
        return left.equals(right) || normalizeWhitespace(left, null, null).equals(normalizeWhitespace(right, null, null));
    }

    /** Скрывает целиком пробельные блоки, сохраняя исходные границы значимых блоков. */
    public static boolean isIgnoredWhitespaceBlock(DocumentMerger.Diff diff, IDocumentMergerInput input,
        IDocument left, IDocument right, IDocument ancestor)
    {
        CompareConfiguration config = input.getCompareConfiguration();
        if (config == null || !Boolean.TRUE.equals(config.getProperty(CompareConfiguration.IGNORE_WHITESPACE))
            || diff.getKind() == RangeDifference.NOCHANGE)
            return false;

        Position leftPosition = diff.getPosition(MergeViewerContentProvider.LEFT_CONTRIBUTOR);
        Position rightPosition = diff.getPosition(MergeViewerContentProvider.RIGHT_CONTRIBUTOR);
        Position ancestorPosition = diff.getPosition(MergeViewerContentProvider.ANCESTOR_CONTRIBUTOR);
        try
        {
            String normalizedLeft = normalizeBlock(left, leftPosition);
            return normalizedLeft.equals(normalizeBlock(right, rightPosition))
                && (ancestorPosition == null || normalizedLeft.equals(normalizeBlock(ancestor, ancestorPosition)));
        }
        catch (BadLocationException ex)
        {
            return false;
        }
    }

    private static String normalizeBlock(IDocument document, Position position) throws BadLocationException
    {
        return normalizeWhitespace(document.get(position.getOffset(), position.getLength()), null, null).stripTrailing();
    }

    /** Сравниваем нормализованные токены, а подсветку и перенос считаем в координатах исходника. */
    public static ITokenComparator createWhitespaceTokenComparator(IDocumentMergerInput input, String text)
    {
        int[] starts = new int[text.length()];
        int[] ends = new int[text.length()];
        String normalized = normalizeWhitespace(text, starts, ends);
        return new WhitespaceTokenComparator(input.createTokenComparator(normalized), starts, ends, normalized.length(),
            text.length());
    }

    private static String normalizeWhitespace(String text, int[] starts, int[] ends)
    {
        StringBuilder normalized = new StringBuilder(text.length());
        boolean atLineStart = true;
        int offset = 0;
        while (offset < text.length())
        {
            int start = offset;
            char character = text.charAt(offset++);
            if (character == '\r' || character == '\n')
            {
                if (character == '\r' && offset < text.length() && text.charAt(offset) == '\n')
                    offset++;
                if (atLineStart)
                    continue;
                character = '\n';
                atLineStart = true;
            }
            else if (isLineWhitespace(character))
            {
                while (offset < text.length() && isLineWhitespace(text.charAt(offset)))
                    offset++;
                if (atLineStart || offset == text.length() || text.charAt(offset) == '\r' || text.charAt(offset) == '\n')
                    continue;
                character = ' ';
            }
            else
                atLineStart = false;

            if (starts != null)
            {
                starts[normalized.length()] = start;
                ends[normalized.length()] = offset;
            }
            normalized.append(character);
        }
        return normalized.toString();
    }

    private static boolean isLineWhitespace(char character)
    {
        return character != '\r' && character != '\n'
            && (Character.isWhitespace(character) || Character.isSpaceChar(character));
    }

    private static final class WhitespaceTokenComparator implements ITokenComparator
    {
        private final ITokenComparator delegate;
        private final int[] starts;
        private final int[] ends;
        private final int normalizedLength;
        private final int originalLength;

        WhitespaceTokenComparator(ITokenComparator delegate, int[] starts, int[] ends, int normalizedLength,
            int originalLength)
        {
            this.delegate = delegate;
            this.starts = starts;
            this.ends = ends;
            this.normalizedLength = normalizedLength;
            this.originalLength = originalLength;
        }

        @Override
        public int getRangeCount()
        {
            return delegate.getRangeCount();
        }

        @Override
        public int getTokenStart(int index)
        {
            int start = delegate.getTokenStart(index);
            return start < normalizedLength ? starts[start] : originalLength;
        }

        @Override
        public int getTokenLength(int index)
        {
            int length = delegate.getTokenLength(index);
            if (length == 0)
                return 0;
            int start = delegate.getTokenStart(index);
            return ends[start + length - 1] - starts[start];
        }

        @Override
        public boolean rangesEqual(int thisIndex, IRangeComparator other, int otherIndex)
        {
            return other instanceof WhitespaceTokenComparator comparator
                && delegate.rangesEqual(thisIndex, comparator.delegate, otherIndex);
        }

        @Override
        public boolean skipRangeComparison(int length, int maxLength, IRangeComparator other)
        {
            return other instanceof WhitespaceTokenComparator comparator
                && delegate.skipRangeComparison(length, maxLength, comparator.delegate);
        }
    }

    /** Трёхсторонний {@code ThreeSideTextMergeViewer}. */
    public static void installThreeWay(Object mergeViewer)
    {
        register(MergeViewerReflection.extractSourceViewer(mergeViewer, "leftViewer")); //$NON-NLS-1$
        register(MergeViewerReflection.extractSourceViewer(mergeViewer, "rightViewer")); //$NON-NLS-1$
        register(MergeViewerReflection.extractSourceViewer(mergeViewer, "resultViewer")); //$NON-NLS-1$
    }

    private static void register(SourceViewer viewer)
    {
        if (viewer == null)
            return;

        synchronized (CompareWhitespaceSupport.class)
        {
            if (viewers.add(viewer))
                hookDispose(viewer);
            ensurePreferenceListener();
        }

        scheduleDeferredSync(viewer);
    }

    /**
     * {@code configureSourceViewer} (Xtext/BSL) может выполниться позже attach-хука —
     * двухпроходная отложенная синхронизация после текущей очереди UI.
     */
    private static void scheduleDeferredSync(SourceViewer viewer)
    {
        Display display = Display.getCurrent();
        if (display == null)
            return;

        display.asyncExec(() ->
        {
            sync(viewer);
            display.asyncExec(() -> sync(viewer));
        });
    }

    private static void hookDispose(SourceViewer viewer)
    {
        StyledText text = viewer.getTextWidget();
        if (text == null || text.isDisposed())
            return;

        text.addDisposeListener(e ->
        {
            synchronized (CompareWhitespaceSupport.class)
            {
                removeManagedPainter(viewer);
                viewers.remove(viewer);
            }
        });
    }

    private static void ensurePreferenceListener()
    {
        if (preferenceListener != null)
            return;

        IPreferenceStore store = EditorsUI.getPreferenceStore();
        if (store == null)
            return;

        preferenceListener = CompareWhitespaceSupport::onPreferenceChange;
        store.addPropertyChangeListener(preferenceListener);
    }

    private static void onPreferenceChange(PropertyChangeEvent event)
    {
        if (!isWhitespacePreference(event.getProperty()))
            return;

        synchronized (CompareWhitespaceSupport.class)
        {
            for (SourceViewer viewer : viewers.toArray(new SourceViewer[0]))
                sync(viewer);
        }
    }

    private static boolean isWhitespacePreference(String property)
    {
        if (property == null)
            return false;

        return AbstractTextEditor.PREFERENCE_SHOW_WHITESPACE_CHARACTERS.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_LEADING_SPACES.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_ENCLOSED_SPACES.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_TRAILING_SPACES.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_LEADING_IDEOGRAPHIC_SPACES.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_ENCLOSED_IDEOGRAPHIC_SPACES.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_TRAILING_IDEOGRAPHIC_SPACES.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_LEADING_TABS.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_ENCLOSED_TABS.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_TRAILING_TABS.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_CARRIAGE_RETURN.equals(property)
            || AbstractTextEditor.PREFERENCE_SHOW_LINE_FEED.equals(property)
            || AbstractTextEditor.PREFERENCE_WHITESPACE_CHARACTER_ALPHA_VALUE.equals(property);
    }

    private static void sync(SourceViewer viewer)
    {
        if (viewer == null)
            return;

        StyledText text = viewer.getTextWidget();
        if (text == null || text.isDisposed())
            return;

        removeManagedPainter(viewer);

        IPreferenceStore store = EditorsUI.getPreferenceStore();
        if (store == null || !store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_WHITESPACE_CHARACTERS))
            return;

        List<WhitespaceCharacterPainter> existing = findWhitespacePainters(viewer);
        if (existing.size() > 1)
        {
            removeAllWhitespacePainters(viewer);
            existing = List.of();
        }

        if (existing.size() == 1 && !painters.containsKey(viewer))
            return;

        if (existing.size() == 1)
            removeAllWhitespacePainters(viewer);

        WhitespaceCharacterPainter painter = createPainter(viewer, store);
        viewer.addPainter(painter);
        painters.put(viewer, painter);
    }

    private static WhitespaceCharacterPainter createPainter(SourceViewer viewer, IPreferenceStore store)
    {
        return new WhitespaceCharacterPainter(viewer,
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_LEADING_SPACES),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_ENCLOSED_SPACES),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_TRAILING_SPACES),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_LEADING_IDEOGRAPHIC_SPACES),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_ENCLOSED_IDEOGRAPHIC_SPACES),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_TRAILING_IDEOGRAPHIC_SPACES),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_LEADING_TABS),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_ENCLOSED_TABS),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_TRAILING_TABS),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_CARRIAGE_RETURN),
            store.getBoolean(AbstractTextEditor.PREFERENCE_SHOW_LINE_FEED),
            store.getInt(AbstractTextEditor.PREFERENCE_WHITESPACE_CHARACTER_ALPHA_VALUE));
    }

    private static List<WhitespaceCharacterPainter> findWhitespacePainters(SourceViewer viewer)
    {
        List<WhitespaceCharacterPainter> found = new ArrayList<>();
        Object paintManager = Global.getField(viewer, "fPaintManager"); //$NON-NLS-1$
        if (paintManager == null)
            return found;

        Object listObj = Global.getField(paintManager, "fPainters"); //$NON-NLS-1$
        if (!(listObj instanceof List<?> list))
            return found;

        for (Object painter : list)
        {
            if (painter instanceof WhitespaceCharacterPainter whitespacePainter)
                found.add(whitespacePainter);
        }

        return found;
    }

    private static void removeAllWhitespacePainters(SourceViewer viewer)
    {
        for (WhitespaceCharacterPainter painter : findWhitespacePainters(viewer))
        {
            viewer.removePainter(painter);
            painter.deactivate(true);
        }
    }

    private static void removeManagedPainter(SourceViewer viewer)
    {
        WhitespaceCharacterPainter painter = painters.remove(viewer);
        if (painter == null)
            return;

        StyledText text = viewer.getTextWidget();
        if (text != null && !text.isDisposed())
            viewer.removePainter(painter);

        painter.deactivate(true);
    }
}
