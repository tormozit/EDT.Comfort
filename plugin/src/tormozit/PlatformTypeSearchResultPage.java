package tormozit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.jface.dialogs.DialogSettings;
import org.eclipse.jface.dialogs.IDialogSettings;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnPixelData;
import org.eclipse.jface.viewers.DelegatingStyledCellLabelProvider.IStyledLabelProvider;
import org.eclipse.jface.viewers.LabelProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StyledString;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.search.ui.ISearchResult;
import org.eclipse.search.ui.ISearchResultListener;
import org.eclipse.search.ui.ISearchResultPage;
import org.eclipse.search.ui.ISearchResultViewPart;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.ui.IMemento;
import org.eclipse.ui.part.Page;

import com._1c.g5.v8.dt.common.ui.controls.search.SearchBox;

import tormozit.PlatformTypeSearchResult.Entry;

/** Общая страница результатов поиска по платформе. */
public class PlatformTypeSearchResultPage extends Page implements ISearchResultPage
{
    private static final String COLUMN_ORDER = "columnOrder"; //$NON-NLS-1$
    private static final String WIDTH_LOG = "syntax-assist-platform-type-columns"; //$NON-NLS-1$
    private final Presentation presentation;
    private String id;
    private ISearchResultViewPart viewPart;
    private PlatformTypeSearchResult result;
    private List<Entry> entries = List.of();
    private Composite area;
    private Display display;
    private TableViewer viewer;
    private FilterInputBox filter;
    private SmartMatcher matcher = new SmartMatcher(""); //$NON-NLS-1$
    private final Button[] scopeButtons = new Button[Scope.values().length];
    private final AtomicBoolean updateQueued = new AtomicBoolean();
    private final ISearchResultListener resultListener = event -> scheduleUpdate();
    private Scope scope = Scope.ALL;
    private Entry rememberedRow;
    private boolean restoringInput;
    private boolean refreshing;

    public PlatformTypeSearchResultPage()
    {
        this(Presentation.TYPE_REFERENCES);
    }

    private PlatformTypeSearchResultPage(Presentation presentation)
    {
        this.presentation = presentation;
    }

    public static final class Templates extends PlatformTypeSearchResultPage
    {
        public Templates()
        {
            super(Presentation.TEMPLATES);
        }
    }

    @Override
    public void createControl(Composite parent)
    {
        area = new Composite(parent, SWT.NONE);
        display = parent.getDisplay();
        area.setLayout(new GridLayout());
        Composite filterRow = new Composite(area, SWT.NONE);
        filterRow.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        GridLayout filterLayout = new GridLayout(presentation.hasScopes ? 2 : 1, false);
        filterLayout.marginWidth = 0;
        filterLayout.marginHeight = 0;
        filterRow.setLayout(filterLayout);

        FilterInputBox.Options options = new FilterInputBox.Options();
        options.scope = FilterInputBox.Scope.PLATFORM_TYPE_REFERENCES;
        options.message = "Фильтр по имени"; //$NON-NLS-1$
        filter = FilterInputBox.create(filterRow, options, this::refreshResults);
        SearchBox searchBox = filter.widget();
        searchBox.setRunSearchOnTextChange(false);

        if (presentation.hasScopes)
            createScopeButtons(filterRow);
        createTable(area);
        searchBox.addModifyListener(e -> refreshResults());
        viewer.addSelectionChangedListener(e ->
        {
            if (!refreshing && e.getStructuredSelection().getFirstElement() instanceof Entry row)
                rememberedRow = row;
        });
        viewer.getTable().addListener(SWT.DefaultSelection, e -> openSelectedArticle());
        FilterInputBoxListNavigation.installTableOpenOnEnter(filter.inputControl(), viewer.getTable(), null,
            this::openSelectedArticle);
        getSite().setSelectionProvider(viewer);
        updateScopeButtons();
    }

    private void createScopeButtons(Composite filterRow)
    {
        Composite scopes = new Composite(filterRow, SWT.NONE);
        scopes.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
        scopes.setLayout(new RowLayout());
        for (Scope choice : Scope.values())
        {
            Button button = new Button(scopes, SWT.RADIO);
            scopeButtons[choice.ordinal()] = button;
            button.addListener(SWT.Selection, e ->
            {
                if (button.getSelection())
                {
                    scope = choice;
                    refreshResults();
                }
            });
        }

    }

    private void createTable(Composite parent)
    {
        Composite tableStack = new Composite(parent, SWT.NONE);
        tableStack.setLayout(null);
        tableStack.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        Composite columnHost = new Composite(tableStack, SWT.NONE);
        TableColumnLayout layout = new TableColumnLayout(true);
        columnHost.setLayout(layout);
        viewer = new TableViewer(columnHost, SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION | SWT.H_SCROLL | SWT.V_SCROLL);
        Table table = viewer.getTable();
        table.setHeaderVisible(true);
        ThemeAwareColors.applyGridLines(table);

        IDialogSettings settings = settings();
        int[] initialWidths = new int[presentation.headers.length];
        List<TableColumn> highlightedColumns = new ArrayList<>();
        for (int i = 0; i < initialWidths.length; i++)
        {
            int index = i;
            int alignment = presentation.hasScopes && i != presentation.nameColumn ? SWT.CENTER : SWT.LEFT;
            TableViewerColumn viewerColumn = new TableViewerColumn(viewer, alignment);
            TableColumn column = viewerColumn.getColumn();
            column.setText(presentation.headers[i]);
            initialWidths[i] = FormTableColumnState.readWidth(settings, presentation.widthKeys[i],
                presentation.defaultWidths[i], 45);
            layout.setColumnData(column, new ColumnPixelData(initialWidths[i], true, true));
            if (i == presentation.nameColumn || i == presentation.contextColumn)
            {
                viewerColumn.setLabelProvider(new SelectionAwareStyledCellLabelProvider(new MatchLabel(i)));
                highlightedColumns.add(column);
            }
            else
                viewerColumn.setLabelProvider(new ColumnLabelProvider()
                {
                    @Override
                    public String getText(Object element)
                    {
                        return ((Entry)element).cellText(index);
                    }
                });
        }
        viewer.setContentProvider(ArrayContentProvider.getInstance());
        FormTableColumnState.loadOrder(settings, COLUMN_ORDER, table);
        FormTableInteraction interaction = new FormTableInteraction(table, viewer, (item, index) ->
            item.getData() instanceof Entry row ? row.cellText(index) : ""); //$NON-NLS-1$
        interaction.setOwnerDrawColumns(highlightedColumns.toArray(TableColumn[]::new));
        interaction.install();
        interaction.restoreColumnWidths(initialWidths, true);
        logWidths(table, "initial"); //$NON-NLS-1$
        table.addListener(SWT.Resize, e -> logWidths(table, "table resize")); //$NON-NLS-1$
        for (TableColumn column : table.getColumns())
            column.addListener(SWT.Resize, e -> logWidths(table, "column resize " + table.indexOf(column))); //$NON-NLS-1$
        table.addDisposeListener(e -> saveColumnLayout());
    }

    private static void logWidths(Table table, String phase)
    {
        int[] widths = Arrays.stream(table.getColumns()).mapToInt(TableColumn::getWidth).toArray();
        Global.tempLog(WIDTH_LOG, phase + " client=" + table.getClientArea().width //$NON-NLS-1$
            + " widths=" + Arrays.toString(widths)); //$NON-NLS-1$
    }

    @Override
    public void setInput(ISearchResult input, Object uiState)
    {
        saveColumnLayout();
        if (result != null)
            result.removeListener(resultListener);
        result = input instanceof PlatformTypeSearchResult searchResult ? searchResult : null;
        if (area == null || area.isDisposed())
            return;
        Global.tempLog(PlatformTypeSearchResult.LOG, "Search page input=" //$NON-NLS-1$
            + (result == null ? null : result.getLabel()));
        if (result == null)
        {
            entries = List.of();
            viewer.setInput(List.of());
            area.setVisible(false);
            // PageBook может повторно показать деактивированную страницу (как в CompareSearchResultPage).
            for (int delay : new int[] { 50, 200, 500, 1000, 2000 })
                area.getDisplay().timerExec(delay, () ->
                {
                    if (!area.isDisposed() && result == null && area.getVisible())
                        area.setVisible(false);
                });
            return;
        }
        UiState state = uiState instanceof UiState saved ? saved : new UiState("", Scope.ALL, null); //$NON-NLS-1$
        restoringInput = true;
        try
        {
            scope = state.scope();
            rememberedRow = state.selected();
            filter.setText(state.text());
        }
        finally
        {
            restoringInput = false;
        }
        result.addListener(resultListener);
        updateFromResult();
        area.setVisible(true);
    }

    private void scheduleUpdate()
    {
        if (display == null || display.isDisposed() || !updateQueued.compareAndSet(false, true))
            return;
        display.asyncExec(() ->
        {
            updateQueued.set(false);
            if (result != null && !area.isDisposed())
                updateFromResult();
        });
    }

    private void updateFromResult()
    {
        entries = result.entries();
        updateScopeButtons();
        refreshResults();
        if (viewPart != null && viewPart.getActivePage() == this)
            viewPart.updateLabel();
    }

    private void updateScopeButtons()
    {
        if (!presentation.hasScopes)
            return;
        for (Scope choice : Scope.values())
        {
            Button button = scopeButtons[choice.ordinal()];
            long count = entries.stream().filter(choice::includes).count();
            button.setText(choice == Scope.ALL ? choice.label : choice.label + " (" + count + ")"); //$NON-NLS-1$ //$NON-NLS-2$
            button.setSelection(choice == scope);
        }
        area.layout(true, true);
    }

    private void refreshResults()
    {
        if (restoringInput || result == null || viewer == null || viewer.getTable().isDisposed())
            return;
        String text = filter.getText();
        matcher = new SmartMatcher(text);
        List<Entry> visible = entries.stream().filter(scope::includes)
            .filter(row -> matcher.matches(row.name()) || presentation.contextColumn >= 0 && matcher.matches(row.context()))
            .toList();
        Global.tempLog(PlatformTypeSearchResult.LOG, "name filter=" + text + ", scope=" + scope //$NON-NLS-1$ //$NON-NLS-2$
            + ", rows=" + visible.size()); //$NON-NLS-1$
        refreshing = true;
        try
        {
            viewer.setInput(visible);
            if (!visible.isEmpty())
            {
                Entry row = rememberedRow != null && visible.contains(rememberedRow) ? rememberedRow : visible.get(0);
                if (rememberedRow == null)
                    rememberedRow = row;
                viewer.setSelection(new StructuredSelection(row), true);
            }
        }
        finally
        {
            refreshing = false;
        }
    }

    private void openSelectedArticle()
    {
        if (result == null || !(viewer.getStructuredSelection().getFirstElement() instanceof Entry row))
            return;
        boolean opened = BslSyntaxAssist.openPlatformArticle(getSite().getPage(), row.path(), result.version(),
            result.language(), result.typeNames());
        Global.tempLog(PlatformTypeSearchResult.LOG, "open from Search view: " + row.path() + ", opened=" + opened); //$NON-NLS-1$ //$NON-NLS-2$
        if (!opened)
            ToastNotification.show(presentation.title, "Не удалось открыть статью синтакс-помощника.", 8000); //$NON-NLS-1$
    }

    private void saveColumnLayout()
    {
        if (viewer != null && !viewer.getTable().isDisposed())
        {
            Table table = viewer.getTable();
            FormTableColumnState.saveOrderAndWidths(settings(), COLUMN_ORDER, presentation.widthKeys, table.getColumns(), table);
        }
    }

    private IDialogSettings settings()
    {
        return DialogSettings.getOrCreateSection(Activator.getDefault().getDialogSettings(), presentation.settingsSection);
    }

    @Override
    public Control getControl() { return area; }

    @Override
    public void setFocus()
    {
        if (filter != null)
            filter.setFocus();
    }

    @Override
    public void setID(String id) { this.id = id; }

    @Override
    public String getID() { return id; }

    @Override
    public String getLabel()
    {
        return result == null ? presentation.title : result.getLabel();
    }

    @Override
    public Object getUIState()
    {
        return result == null ? null : new UiState(filter.getText(), scope, rememberedRow);
    }

    @Override
    public void setViewPart(ISearchResultViewPart part)
    {
        viewPart = part;
    }

    @Override
    public void dispose()
    {
        if (result != null)
            result.removeListener(resultListener);
        result = null;
        super.dispose();
    }

    @Override
    public void restoreState(IMemento memento)
    {
    }

    @Override
    public void saveState(IMemento memento) { saveColumnLayout(); }

    private record UiState(String text, Scope scope, Entry selected) {}

    private enum Presentation
    {
        TYPE_REFERENCES("Ссылки на тип в платформе", "platformValueTypeSearch", true, 0, -1,
            new String[] { "Имя", "Значение", "Параметр" },
            new String[] { "nameWidth", "valueMarkWidth", "parameterMarkWidth" }, new int[] { 470, 72, 76 }),
        TEMPLATES(PlatformTypeSearchResult.TEMPLATES_TITLE, "platformTemplateSearch", false, 1, 0,
            new String[] { "Контекст", "Шаблон", "Вид" },
            new String[] { "contextWidth", "nameWidth", "kindWidth" }, new int[] { 340, 250, 95 });

        private final String title;
        private final String settingsSection;
        private final boolean hasScopes;
        private final int nameColumn;
        private final int contextColumn;
        private final String[] headers;
        private final String[] widthKeys;
        private final int[] defaultWidths;

        Presentation(String title, String settingsSection, boolean hasScopes, int nameColumn, int contextColumn, String[] headers,
            String[] widthKeys, int[] defaultWidths)
        {
            this.title = title;
            this.settingsSection = settingsSection;
            this.hasScopes = hasScopes;
            this.nameColumn = nameColumn;
            this.contextColumn = contextColumn;
            this.headers = headers;
            this.widthKeys = widthKeys;
            this.defaultWidths = defaultWidths;
        }
    }

    private enum Scope
    {
        ALL("Все"), VALUE("Значение"), PARAMETER("Параметр"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

        private final String label;

        Scope(String label) { this.label = label; }

        boolean includes(Entry row)
        {
            return switch (this)
            {
            case ALL -> true;
            case VALUE -> row.matchesValue();
            case PARAMETER -> row.matchesParameter();
            };
        }
    }

    private final class MatchLabel extends LabelProvider implements IStyledLabelProvider
    {
        private final int column;

        MatchLabel(int column)
        {
            this.column = column;
        }

        @Override
        public StyledString getStyledText(Object element)
        {
            Entry row = (Entry)element;
            StyledString label = new StyledString(row.cellText(column));
            String matchedText = column == presentation.contextColumn ? row.context() : row.name();
            SmartMatchHighlight.applyRanges(label, matcher.getHighlightRanges(matchedText), viewer.getTable());
            return label;
        }
    }
}
