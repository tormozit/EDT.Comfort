package tormozit;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.action.ContributionItem;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.validation.Issue;

import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.StandardExtraInfo;

import tormozit.BslModuleSpellCheckHook.UnknownNameEdit;
import tormozit.BslModuleSpellCheckHook.UnknownNameKind;

/** Запрашивает исправление для выделенной проблемы при построении контекстного меню. */
public final class BslUnknownNameFix extends ContributionItem
{
    @Override
    public boolean isDynamic()
    {
        return true;
    }

    @Override
    public void fill(Menu menu, int index)
    {
        var page = Global.getActivePage();
        Marker marker = page == null ? null : ProblemViewMarkers.firstSelectedMarker(page.getActivePart());
        Issue issue = issue(marker);
        UnknownNameKind kind = issue == null ? null : BslModuleSpellCheckHook.unknownNameKind(issue, true);
        if (kind == null)
            return;
        IFile file = ForeignModuleModel.fileOf(issue.getUriToProblem());
        if (file == null)
            return;
        IXtextDocument openDocument = ForeignModuleModel.openDocument(file);
        String version = ForeignModuleModel.stamp(file, openDocument);
        int typesGeneration = BslDocCommentComputedTypes.typesGeneration();
        MenuItem item = new MenuItem(menu, SWT.PUSH, index < 0 ? menu.getItemCount() : index);
        item.setText("Подбор замены…"); //$NON-NLS-1$
        item.setEnabled(false);
        var display = menu.getDisplay();
        Job lookup = Job.createSystem("Комфорт: подбор замены для панели проблем", monitor -> { //$NON-NLS-1$
            UnknownNameEdit edit = monitor.isCanceled() ? null : findEdit(kind, issue, file, openDocument);
            if (monitor.isCanceled() || display.isDisposed())
                return;
            display.asyncExec(() -> {
                if (item.isDisposed() || monitor.isCanceled())
                    return;
                if (edit == null || !current(file, openDocument, version, typesGeneration))
                {
                    item.setText("Замена не найдена"); //$NON-NLS-1$
                    return;
                }
                item.setText(edit.title());
                ComfortSubmenuHelper.setMenuItemTooltip(item, edit.title());
                item.addListener(SWT.Selection, event -> apply(file, openDocument, version, typesGeneration, edit));
                item.setEnabled(true);
            });
        });
        Listener hide = event -> lookup.cancel();
        menu.addListener(SWT.Hide, hide);
        item.addDisposeListener(event -> {
            lookup.cancel();
            if (!menu.isDisposed())
                menu.removeListener(SWT.Hide, hide);
        });
        lookup.schedule();
    }

    private static UnknownNameEdit findEdit(UnknownNameKind kind, Issue issue, IFile file, IXtextDocument document)
    {
        try
        {
            if (document != null)
                return ContentAssistSessionReloader.readOnlyPeekAst(document,
                    resource -> BslModuleSpellCheckHook.unknownNameEdit(kind, issue, document, resource));
            URI uri = issue.getUriToProblem().trimFragment();
            return ForeignModuleModel.read(uri, file, null, resource -> {
                if (!(resource instanceof XtextResource xtext) || xtext.getParseResult() == null)
                    return null;
                var text = new Document(xtext.getParseResult().getRootNode().getText());
                try
                {
                    return BslModuleSpellCheckHook.unknownNameEdit(kind, issue, text, xtext);
                }
                catch (BadLocationException stale)
                {
                    return null;
                }
            }).value();
        }
        catch (RuntimeException | LinkageError failure)
        {
            return null;
        }
    }

    private static boolean current(IFile file, IXtextDocument expected, String version, int typesGeneration)
    {
        return ForeignModuleModel.openDocument(file) == expected
            && version.equals(ForeignModuleModel.stamp(file, expected))
            && typesGeneration == BslDocCommentComputedTypes.typesGeneration();
    }

    private static void apply(IFile file, IXtextDocument expected, String version, int typesGeneration, UnknownNameEdit edit)
    {
        if (!current(file, expected, version, typesGeneration))
            return;
        var editor = GoToDefinition.openBslModuleGranularEditor(file);
        IXtextDocument document = editor == null || !editor.isEditable() ? null : editor.getDocument();
        if (document == null || expected != null && document != expected)
            return;
        try
        {
            if (edit.applyTo(document))
                editor.selectAndReveal(edit.offset(), edit.replacement().length());
        }
        catch (BadLocationException stale)
        {
            // Текст уже изменён.
        }
    }

    private static Issue issue(Marker marker)
    {
        if (marker == null)
            return null;
        String location = StandardExtraInfo.TEXT_URI_TO_PROBLEM.get(marker);
        Integer offset = StandardExtraInfo.TEXT_OFFSET.get(marker);
        Integer length = StandardExtraInfo.TEXT_LENGTH.get(marker);
        if (location == null || offset == null || length == null || offset < 0 || length <= 0)
            return null;
        var issue = new Issue.IssueImpl();
        issue.setUriToProblem(URI.createURI(location));
        issue.setOffset(offset);
        issue.setLength(length);
        issue.setCode(marker.getCheckId());
        return issue;
    }
}
