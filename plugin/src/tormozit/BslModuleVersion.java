package tormozit;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IDocumentExtension4;
import org.eclipse.xtext.resource.XtextResource;

/** Версии сохранённого файла, открытого документа и конкретного состояния модели BSL. */
final class BslModuleVersion
{
    private static final BslSourceModelCache MODELS = new BslSourceModelCache();
    private static final AtomicLong NEXT_MODEL = new AtomicLong();
    private static final Map<IDocument, EditorFileMatch> EDITOR_MATCHES =
        Collections.synchronizedMap(new WeakHashMap<>());

    private record EditorFileMatch(String fileVersion, long documentStamp, boolean matches) {}

    private BslModuleVersion() {}

    static String editorOrFile(IFile file, IDocument document)
    {
        return document instanceof IDocumentExtension4 extension ? "d" + extension.getModificationStamp()
            : fileVersion(file.getModificationStamp(), file.getLocalTimeStamp());
    }

    /** Два готовых штампа Eclipse. Несохранённые редакторы не представляют версию файла. */
    static String savedFile(URI uri)
    {
        if (Activator.getDefault() == null)
            return null;
        IFile file = ForeignModuleModel.fileOf(uri);
        if (file == null)
        {
            Global.tempLog("bsl-module-version", "module=" + uri + " status=missing-file");
            return null;
        }
        String version = synchronizedFile(file);
        if (version == null)
        {
            Global.tempLog("bsl-module-version", "module=" + uri + " status=unavailable-file-stamp");
            return null;
        }
        return FunctionReturnTypes.hasUnsavedExportLiteralSource(uri, file,
            document -> matchesEditorFile(document, file, uri, version)) ? null : version;
    }

    /** Только известная версия файла. Чтение кэша типов не открывает исходник для сравнения с редактором. */
    static String readySavedFile(URI uri)
    {
        IFile file = ForeignModuleModel.fileOf(uri);
        String version = file == null ? null : synchronizedFile(file);
        if (version == null)
            return null;
        return FunctionReturnTypes.hasUnsavedExportLiteralSource(uri, file, document ->
        {
            EditorFileMatch cached = EDITOR_MATCHES.get(document);
            return cached != null && cached.matches() && cached.documentStamp() == editorStamp(document)
                && version.equals(cached.fileVersion());
        }) ? null : version;
    }

    /** Для редактора EDT вне FileBuffers подтверждаем версию сравнением исходного текста. */
    private static boolean matchesEditorFile(IDocument document, IFile file, URI uri, String version)
    {
        long started = System.nanoTime();
        long stamp = editorStamp(document);
        EditorFileMatch cached = EDITOR_MATCHES.get(document);
        if (stamp != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP && cached != null
            && stamp == cached.documentStamp() && version.equals(cached.fileVersion()))
            return cached.matches() && stamp == editorStamp(document) && version.equals(synchronizedFile(file));
        boolean matches = false;
        try (var stream = file.getContents(false))
        {
            String saved = normalize(new String(stream.readAllBytes(), file.getCharset()));
            matches = saved.equals(normalize(document.get())) && version.equals(synchronizedFile(file))
                && stamp == editorStamp(document);
            if (stamp != IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP)
                EDITOR_MATCHES.put(document, new EditorFileMatch(version, stamp, matches));
            return matches;
        }
        catch (IOException | CoreException failure)
        {
            Global.tempLogException("bsl-module-version", "compare editor " + uri, failure);
            return false;
        }
        finally
        {
            Global.tempLog("bsl-module-version", "module=" + uri + " status=editor-text-check matched=" + matches
                + " us=" + (System.nanoTime() - started) / 1_000);
        }
    }

    private static long editorStamp(IDocument document)
    {
        return document instanceof IDocumentExtension4 extension ? extension.getModificationStamp()
            : IDocumentExtension4.UNKNOWN_MODIFICATION_STAMP;
    }

    static String synchronizedFile(IFile file)
    {
        if (!file.isAccessible() || !file.isSynchronized(IResource.DEPTH_ZERO))
            return null;
        long workspace = file.getModificationStamp();
        long disk = file.getLocalTimeStamp();
        return workspace >= 0 && disk >= 0 ? fileVersion(workspace, disk) : null;
    }

    private static String fileVersion(long workspace, long disk)
    {
        return "f" + workspace + ":" + disk;
    }

    static void rememberDiskLoad(XtextResource resource, IFile file, String beforeLoad)
    {
        if (beforeLoad == null || resource.getTimeStamp() != file.getLocalTimeStamp()
            || !beforeLoad.equals(synchronizedFile(file)))
            return;
        var existing = (DiskStamp)EcoreUtil.getAdapter(resource.eAdapters(), DiskStamp.class);
        if (existing != null)
            resource.eAdapters().remove(existing);
        resource.eAdapters().add(new DiskStamp(resource, beforeLoad));
    }

    /**
     * У связанного с файлом AST уже есть файловая версия. Для модели без такого доказательства
     * сравниваем источник один раз на пару состояний AST и файла.
     */
    static String ofModel(XtextResource resource)
    {
        String disk = diskVersion(resource);
        if (disk != null)
            return disk;
        ModelStamp model = stamp(resource);
        if (Activator.getDefault() == null || resource.getURI() == null)
            return model.local;
        String fileVersion = savedFile(resource.getURI().trimFragment());
        if (fileVersion == null)
            return model.local;
        synchronized (model)
        {
            if (!fileVersion.equals(model.checkedFile))
            {
                model.checkedFile = fileVersion;
                model.savedFile = matchesSavedFile(resource, fileVersion) ? fileVersion : null;
            }
            return model.savedFile != null ? model.savedFile : model.local;
        }
    }

    private static ModelStamp stamp(XtextResource resource)
    {
        return MODELS.getOrCreate(BslModuleVersion.class, resource, ModelStamp::new);
    }

    private static String diskVersion(XtextResource resource)
    {
        var disk = (DiskStamp)EcoreUtil.getAdapter(resource.eAdapters(), DiskStamp.class);
        return disk != null && disk.parse.get() != null && disk.parse.get() == resource.getParseResult()
            && disk.modification == resource.getModificationStamp() && disk.time == resource.getTimeStamp()
                ? disk.version : null;
    }

    private static boolean matchesSavedFile(XtextResource source, String version)
    {
        URI uri = source.getURI().trimFragment();
        IFile file = ForeignModuleModel.fileOf(uri);
        var parse = source.getParseResult();
        if (file == null || parse == null || parse.getRootNode() == null)
            return false;
        try (var stream = file.getContents(false))
        {
            String saved = new String(stream.readAllBytes(), file.getCharset());
            return normalize(saved).equals(normalize(parse.getRootNode().getText()))
                && version.equals(savedFile(uri));
        }
        catch (IOException | CoreException failure)
        {
            return false;
        }
    }

    private static String normalize(String text)
    {
        String withoutBom = text.startsWith("\uFEFF") ? text.substring(1) : text;
        return withoutBom.replace("\r\n", "\n").replace('\r', '\n');
    }

    /** Быстрый путь использует только уже подтверждённые версии и не открывает файл. */
    static boolean sameSource(Resource current, Resource prepared)
    {
        if (current == null || current == prepared)
            return true;
        if (!(current instanceof XtextResource first) || !(prepared instanceof XtextResource second))
            return false;
        String saved = readyModelFile(first);
        if (saved != null && saved.equals(readyModelFile(second))
            && java.util.Objects.equals(first.getURI(), second.getURI()))
            return true;
        var firstParse = first.getParseResult();
        var secondParse = second.getParseResult();
        return firstParse != null && secondParse != null && firstParse.getRootNode() != null
            && secondParse.getRootNode() != null
            && firstParse.getRootNode().getText().equals(secondParse.getRootNode().getText());
    }

    private static String readyModelFile(XtextResource resource)
    {
        String disk = diskVersion(resource);
        if (disk != null)
            return disk;
        var known = MODELS.ready(BslModuleVersion.class, resource, ModelStamp.class);
        return known != null ? known.savedFile : null;
    }

    private static final class DiskStamp extends AdapterImpl
    {
        final WeakReference<Object> parse;
        final long modification;
        final long time;
        final String version;

        DiskStamp(XtextResource resource, String version)
        {
            parse = new WeakReference<>(resource.getParseResult());
            modification = resource.getModificationStamp();
            time = resource.getTimeStamp();
            this.version = version;
        }

        @Override public boolean isAdapterForType(Object type)
        {
            return type == DiskStamp.class;
        }
    }

    private static final class ModelStamp
    {
        final String local = "m" + NEXT_MODEL.incrementAndGet();
        String checkedFile;
        volatile String savedFile;
    }
}

