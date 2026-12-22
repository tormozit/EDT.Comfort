package tormozit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.Status;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.search.ui.ISearchQuery;
import org.eclipse.search.ui.ISearchResult;
import org.eclipse.search.ui.ISearchResultListener;
import org.eclipse.search.ui.NewSearchUI;
import org.eclipse.search.ui.SearchResultEvent;
import com._1c.g5.v8.dt.platform.doc.PlatformDocPageKind;
import com._1c.g5.v8.dt.platform.version.Version;

/** Поиск ссылок на тип с публикацией результатов по мере обхода справки. */
public final class PlatformTypeSearchResult implements ISearchResult
{
    @FunctionalInterface
    interface ArticleSearch
    {
        void run(IProgressMonitor monitor, Consumer<Entry> accept) throws IOException;
    }

    record Entry(String name, String path, PlatformDocPageKind kind, String parameterNames,
        boolean matchesValue, boolean matchesParameter)
    {
        String cellText(int column)
        {
            return switch (column)
            {
            case 0 -> switch (kind)
            {
            case FUNCTION, PROCEDURE, CONSTRUCTOR -> name + "(" + parameterNames + ")"; //$NON-NLS-1$ //$NON-NLS-2$
            default -> name;
            };
            case 1 -> matchesValue ? "✓" : ""; //$NON-NLS-1$ //$NON-NLS-2$
            case 2 -> matchesParameter ? "✓" : ""; //$NON-NLS-1$ //$NON-NLS-2$
            default -> ""; //$NON-NLS-1$
            };
        }
    }

    static final String LOG = "syntax-assist-platform-type-search"; //$NON-NLS-1$
    private static final long PUBLISH_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(150);
    private final String label;
    private final Version version;
    private final String language;
    private final List<String> typeNames;
    private final List<ISearchResultListener> listeners = new CopyOnWriteArrayList<>();
    private final AtomicReference<ArticleSearch> pendingSearch;
    private final ISearchQuery query = new Query();
    private volatile Snapshot snapshot = new Snapshot(List.of(), State.SEARCHING);

    PlatformTypeSearchResult(String typeName, Version version, String language, List<String> typeNames, ArticleSearch search)
    {
        label = "Ссылки на тип " + typeName + " в платформе"; //$NON-NLS-1$ //$NON-NLS-2$
        this.version = version;
        this.language = language;
        this.typeNames = List.copyOf(typeNames);
        pendingSearch = new AtomicReference<>(search);
    }

    Version version() { return version; }

    String language() { return language; }

    List<String> typeNames() { return typeNames; }

    List<Entry> entries() { return snapshot.entries(); }

    void show()
    {
        Global.tempLog(LOG, "publish Search view: version=" + version + ", typeNames=" + typeNames); //$NON-NLS-1$ //$NON-NLS-2$
        NewSearchUI.runQueryInBackground(query);
    }

    void cancel()
    {
        if (pendingSearch.getAndSet(null) != null)
            publish(List.of(), State.INCOMPLETE);
        NewSearchUI.cancelQuery(query);
    }

    @Override
    public String getLabel()
    {
        Snapshot current = snapshot;
        return label + " (" + current.entries().size() + current.state().suffix + ")"; //$NON-NLS-1$ //$NON-NLS-2$
    }

    @Override
    public String getTooltip() { return getLabel(); }

    @Override
    public ImageDescriptor getImageDescriptor() { return null; }

    @Override
    public ISearchQuery getQuery() { return query; }

    @Override
    public void addListener(ISearchResultListener listener)
    {
        listeners.add(listener);
    }

    @Override
    public void removeListener(ISearchResultListener listener)
    {
        listeners.remove(listener);
    }

    private void publish(List<Entry> entries, State state)
    {
        snapshot = new Snapshot(entries.stream().sorted(Comparator.comparing(Entry::name, String.CASE_INSENSITIVE_ORDER))
            .toList(), state);
        SearchResultEvent event = new SearchResultEvent(this)
        {
            private static final long serialVersionUID = 1L;
        };
        listeners.forEach(listener -> listener.searchResultChanged(event));
    }

    private record Snapshot(List<Entry> entries, State state) {}

    private enum State
    {
        SEARCHING(", поиск…"), COMPLETE(""), INCOMPLETE(", неполный результат"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

        private final String suffix;

        State(String suffix) { this.suffix = suffix; }
    }

    private final class Query implements ISearchQuery
    {
        @Override
        public IStatus run(IProgressMonitor monitor)
        {
            ArticleSearch search = pendingSearch.getAndSet(null);
            if (search == null)
                return Status.CANCEL_STATUS;
            List<Entry> entries = new ArrayList<>();
            long started = System.nanoTime();
            State state = State.INCOMPLETE;
            try
            {
                search.run(monitor, new Consumer<>()
                {
                    private long lastPublished = started;

                    @Override
                    public void accept(Entry entry)
                    {
                        entries.add(entry);
                        long now = System.nanoTime();
                        if (entries.size() > 1 && now - lastPublished < PUBLISH_INTERVAL_NANOS)
                            return;
                        if (entries.size() == 1)
                            Global.tempLog(LOG, "first match ms=" + TimeUnit.NANOSECONDS.toMillis(now - started)); //$NON-NLS-1$
                        lastPublished = now;
                        publish(entries, State.SEARCHING);
                    }
                });
                if (monitor.isCanceled())
                    return Status.CANCEL_STATUS;
                state = State.COMPLETE;
                return Status.OK_STATUS;
            }
            catch (OperationCanceledException error)
            {
                return Status.CANCEL_STATUS;
            }
            catch (IOException | RuntimeException | LinkageError error)
            {
                Global.tempLog(LOG, error.toString());
                return new Status(IStatus.ERROR, Activator.PLUGIN_ID,
                    "Не удалось прочитать статьи синтакс-помощника.", error); //$NON-NLS-1$
            }
            finally
            {
                publish(entries, state);
                Global.tempLog(LOG, "search completed: state=" + state + ", results=" + entries.size() //$NON-NLS-1$ //$NON-NLS-2$
                    + ", ms=" + TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)); //$NON-NLS-1$
            }
        }

        @Override
        public String getLabel() { return label; }

        @Override
        public boolean canRerun() { return false; }

        @Override
        public boolean canRunInBackground() { return true; }

        @Override
        public ISearchResult getSearchResult() { return PlatformTypeSearchResult.this; }
    }
}
