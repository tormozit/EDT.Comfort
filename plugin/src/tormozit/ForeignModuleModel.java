package tormozit;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.ISchedulingRule;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;

import com._1c.g5.v8.dt.bsl.resource.BslResource;
import com._1c.g5.v8.dt.bsl.ui.editor.BslXtextEditor;

/**
 * Модель BSL-модуля с рассчитанными типами для фоновых досчётов, которым не хватает копии модуля
 * у вызывающего редактора (у каждого редактора EDT свой {@code ResourceSet}, чужой модуль там без
 * {@code linkBatched}): модель открытого редактора либо общий кэш связанных модулей.
 * Промах кэша обрабатывается фоновым расчётом с диска.
 *
 * <p>Модель модуля из снимка текста открытого редактора не строить: её связывание и производное
 * состояние задевали общий объект модуля, и в других редакторах переставали разрешаться обращения
 * через точку (#877, 23.10.2026).
 */
final class ForeignModuleModel
{
    private static final Set<URI> PENDING = ConcurrentHashMap.newKeySet();

    /** Расчёты по одному: модель BSL на общих ресурсах не потокобезопасна. */
    static final ISchedulingRule SERIAL = new ISchedulingRule()
    {
        @Override
        public boolean contains(ISchedulingRule rule)
        {
            return rule == this;
        }

        @Override
        public boolean isConflicting(ISchedulingRule rule)
        {
            return rule == this;
        }
    };

    /** Результат чтения и откуда взят текст модуля: {@code editor} (снимок) или {@code disk}. */
    record Read<T>(T value, String source)
    {
    }

    private ForeignModuleModel()
    {
    }

    static IFile fileOf(URI uri)
    {
        if (uri == null || !uri.isPlatformResource())
            return null;
        IFile file = ResourcesPlugin.getWorkspace().getRoot()
            .getFile(new Path(uri.toPlatformString(true)));
        return file.exists() ? file : null;
    }

    static boolean isBslResource(URI uri)
    {
        return uri != null && uri.isPlatformResource() && "bsl".equalsIgnoreCase(uri.trimFragment().fileExtension());
    }

    /** Подсказка читает только готовую модель. Промах ставит отдельную подготовку в фон. */
    static XtextResource peek(URI uri, Resource context, boolean prepareMissing)
    {
        if (uri == null)
            return null;
        URI source = uri.trimFragment();
        if (source.isRelative() && context != null && context.getURI() != null)
            source = source.resolve(context.getURI());
        if (context instanceof XtextResource xtext && source.equals(context.getURI()))
            return xtext;
        IFile file = isBslResource(source) ? fileOf(source) : null;
        if (file == null)
            return null;
        var prepared = Activator.prepareBslModule(source, file, false);
        Global.tempLog("foreign-module-model", "peek uri=" + source + " source=" + prepared.source());
        if (prepared.resource() == null && prepareMissing && !Activator.isPreparingBslModule())
            request(source, file);
        return prepared.resource();
    }

    static EObject peekObject(URI uri, Resource context)
    {
        XtextResource resource = peek(uri, context, true);
        return resource != null && uri.hasFragment() ? resource.getEObject(uri.fragment()) : null;
    }

    static EObject resolveForHint(EObject object, Resource context)
    {
        if (object == null || !object.eIsProxy())
            return object;
        URI uri = EcoreUtil.getURI(object);
        if (uri.isRelative() && context != null && context.getURI() != null)
            uri = uri.resolve(context.getURI());
        if (!isBslResource(uri))
            return EcoreUtil.resolve(object, context);
        EObject ready = peekObject(uri, context);
        return ready == null ? object : ready;
    }

    static EObject readObject(URI uri)
    {
        if (!isBslResource(uri) || !uri.hasFragment())
            return null;
        URI source = uri.trimFragment();
        IFile file = fileOf(source);
        return file == null ? null : read(source, file, null, resource -> resource.getEObject(uri.fragment())).value();
    }

    private static void request(URI uri, IFile file)
    {
        if (!PENDING.add(uri))
            return;
        Job job = Job.create("Комфорт: подготовка модели модуля", monitor -> {
            try
            {
                if (monitor.isCanceled())
                    return Status.CANCEL_STATUS;
                long started = System.nanoTime();
                var prepared = Activator.prepareBslModule(uri, file, true);
                Global.tempLog("foreign-module-model", "prepare uri=" + uri + " source=" + prepared.source()
                    + " ready=" + (prepared.resource() != null) + " ms=" + (System.nanoTime() - started) / 1_000_000L);
                return Status.OK_STATUS;
            }
            finally
            {
                PENDING.remove(uri);
            }
        });
        job.setRule(SERIAL);
        job.setSystem(true);
        job.schedule();
    }

    /** Документ уже открытого редактора модуля или {@code null}. Только UI-поток. */
    static IXtextDocument openDocument(IFile file)
    {
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            for (IWorkbenchPage page : window.getPages())
            {
                for (IEditorReference reference : page.getEditorReferences())
                {
                    IEditorPart part = reference.getEditor(false);
                    BslXtextEditor editor = part != null ? GetRef.getActiveBslEditor(part) : null;
                    if (editor == null || editor.getEditorInput() == null)
                        continue;
                    if (file.equals(editor.getEditorInput().getAdapter(IFile.class)))
                        return editor.getDocument();
                }
            }
        }
        return null;
    }

    /** Модуль открыт в редакторе с несохранёнными правками. UI-поток. */
    static boolean isDirty(IFile file)
    {
        for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows())
        {
            for (IWorkbenchPage page : window.getPages())
            {
                for (IEditorReference reference : page.getEditorReferences())
                {
                    IEditorPart part = reference.getEditor(false);
                    BslXtextEditor editor = part != null ? GetRef.getActiveBslEditor(part) : null;
                    if (editor != null && editor.getEditorInput() != null
                        && file.equals(editor.getEditorInput().getAdapter(IFile.class)) && editor.isDirty())
                        return true;
                }
            }
        }
        return false;
    }

    /**
     * Штамп состояния модуля: документа открытого редактора ({@code d…}, несохранённые правки),
     * иначе файла ({@code f…}).
     */
    static String stamp(IFile file, IXtextDocument document)
    {
        return document instanceof IDocumentExtension4 extension
            ? "d" + extension.getModificationStamp() //$NON-NLS-1$
            : "f" + file.getModificationStamp(); //$NON-NLS-1$
    }

    /**
     * Чтение модели модуля вне UI-потока: сначала модель открытого редактора ({@code readOnly}),
     * если она не дала ответа — общая связанная модель. {@code reader} получает ресурс модуля.
     */
    static <T> Read<T> read(URI uri, IFile file, IXtextDocument document,
        Function<Resource, T> reader)
    {
        T value = null;
        if (document != null)
            value = document.readOnly(resource -> reader.apply(resource));
        if (value != null)
            return new Read<>(value, "editor"); //$NON-NLS-1$
        long started = System.nanoTime();
        return readPrepared(uri, Activator.prepareBslModule(uri, file, true), started, reader);
    }

    static <T> Read<T> readFresh(URI uri, IFile file, Function<Resource, T> reader)
    {
        long started = System.nanoTime();
        return readPrepared(uri, Activator.rebuildBslModule(uri, file), started, reader);
    }

    private static <T> Read<T> readPrepared(URI uri, Activator.PreparedBslModule prepared, long started,
        Function<Resource, T> reader)
    {
        XtextResource resource = prepared.resource();
        long waiting = System.nanoTime();
        long acquired = waiting;
        try
        {
            if (resource instanceof BslResource bsl && bsl.getLock() != null)
            {
                synchronized (bsl.getLock())
                {
                    acquired = System.nanoTime();
                    return new Read<>(reader.apply(resource), prepared.source());
                }
            }
            return new Read<>(null, prepared.source());
        }
        finally
        {
            Global.tempLog("foreign-module-model", "read uri=" + uri + " source=" + prepared.source()
                + " prepareMs=" + (waiting - started) / 1_000_000L
                + " lockMs=" + (acquired - waiting) / 1_000_000L
                + " readMs=" + (System.nanoTime() - acquired) / 1_000_000L);
        }
    }
}
