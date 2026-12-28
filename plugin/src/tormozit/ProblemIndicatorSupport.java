package tormozit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.swt.graphics.Image;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.validation.Issue;

import com.e1c.g5.v8.dt.check.settings.ICheckRepository;
import com._1c.g5.v8.bm.core.IBmObject;
import com._1c.g5.v8.dt.bsl.model.Method;
import com._1c.g5.v8.dt.bsl.model.Module;
import com._1c.g5.v8.dt.core.platform.IResourceLookup;
import com._1c.g5.v8.dt.ui.validation.ProblemsDecorationHelper;
import com._1c.g5.v8.dt.validation.marker.Marker;
import com._1c.g5.v8.dt.validation.marker.MarkerFilter;
import com._1c.g5.v8.dt.validation.marker.MarkerSeverity;
import com._1c.g5.v8.dt.validation.marker.PlainEObjectMarker;
import com._1c.g5.v8.dt.validation.marker.StandardExtraInfo;
import com._1c.g5.v8.dt.validation.marker.v2.IMarkerManagerV2;

/** Общий расчёт критичности и штатный уголок EDT для значков плагина. */
final class ProblemIndicatorSupport
{
    static final String BSL_EDITOR_SOURCE = "BslEditor"; //$NON-NLS-1$

    private ProblemIndicatorSupport() {}

    static MarkerSeverity severity(EObject object)
    {
        return severity(object, null, null);
    }

    /** Для вкладки открытого модуля актуальные аннотации замещают сохранённые результаты проверки этого модуля. */
    static MarkerSeverity severity(EObject object, URI module, MarkerSeverity live)
    {
        if (!(object instanceof IBmObject bm) || bm.bmGetId() == -1)
            return null;
        IResourceLookup lookup = Global.getOsgiService(IResourceLookup.class);
        IMarkerManagerV2 markers = Global.getOsgiService(IMarkerManagerV2.class);
        var project = lookup != null ? lookup.getProject(object) : null;
        if (project == null || markers == null)
            return null;
        var reader = markers.createReader(project);
        Long id = Long.valueOf(bm.bmGetId());
        if (live == null || module == null)
            return reader.getMaxSeverity(project, id);
        try (var nested = reader.nestedMarkers(project, id))
        {
            return nested.filter(marker ->
                !BSL_EDITOR_SOURCE.equals(marker.getSourceType()) || !inModule(marker, module))
                .map(Marker::getSeverity).reduce(live, MarkerSeverity::moreSevere);
        }
    }

    static Image decorate(Image base, MarkerSeverity severity)
    {
        return base != null && !base.isDisposed() && severity != null
            ? ProblemsDecorationHelper.decorateImage(base, severity) : base;
    }

    static MarkerSeverity bslSeverity(URI module, List<Issue> issues)
    {
        if (issues.isEmpty())
            return MarkerSeverity.NONE;
        IFile file = ForeignModuleModel.fileOf(module);
        IProject project = file == null ? null : file.getProject();
        var repository = Global.getOsgiService(ICheckRepository.class);
        var configured = new HashMap<String, MarkerSeverity>();
        MarkerSeverity result = MarkerSeverity.NONE;
        for (Issue issue : issues)
        {
            if (issue.getUriToProblem() != null && !module.equals(issue.getUriToProblem().trimFragment()))
                continue;
            MarkerSeverity severity = repository == null || project == null || issue.getCode() == null ? null
                : configured.computeIfAbsent(issue.getCode(), code ->
                {
                    var uid = repository.getUidForShortUid(code, project);
                    var settings = uid == null ? null : repository.getSettings(uid, project);
                    var level = settings == null ? null : settings.getSeverity();
                    return level == null ? MarkerSeverity.NONE : MarkerSeverity.valueOf(level.name());
                });
            if (severity == null || severity == MarkerSeverity.NONE)
                severity = issue.getSeverity() == null ? MarkerSeverity.NONE : switch (issue.getSeverity())
                {
                    case ERROR -> MarkerSeverity.ERRORS;
                    case WARNING -> MarkerSeverity.MINOR;
                    case INFO -> MarkerSeverity.TRIVIAL;
                    default -> MarkerSeverity.NONE;
                };
            result = MarkerSeverity.moreSevere(result, severity);
        }
        return result;
    }

    /**
     * Только фон. Модуль сам не загружается и не строится: границы метода берутся из модели
     * открытого редактора ({@code document}), без него — критичность по всему модулю.
     * TEXT_OFFSET — позиция проблемы в этом модуле.
     */
    static MarkerSeverity methodSeverity(IFile file, String methodName, EObject owner, IXtextDocument document)
    {
        if (file == null || !file.exists())
            return null;
        URI uri = URI.createPlatformResourceURI(file.getFullPath().toString(), true);
        IMarkerManagerV2 markers = Global.getOsgiService(IMarkerManagerV2.class);
        if (markers == null)
            return null;
        Set<Object> ids = new LinkedHashSet<>();
        ids.add(file.getFullPath().toString());
        ids.add(uri.toPlatformString(true));
        ids.add(uri.toPlatformString(false));
        ids.add(uri.toString());
        var reader = markers.createReader(file.getProject());
        List<Marker> moduleMarkers = new ArrayList<>();
        try (var stream = reader.markers(MarkerFilter.createObjectFilter(file.getProject(), ids)))
        {
            stream.forEach(moduleMarkers::add);
        }
        if (owner instanceof IBmObject bm && bm.bmGetId() != -1)
            try (var stream = reader.nestedMarkers(file.getProject(), Long.valueOf(bm.bmGetId())))
            {
                stream.forEach(moduleMarkers::add);
            }
        moduleMarkers.removeIf(marker -> !inModule(marker, uri));
        if (moduleMarkers.isEmpty())
            return MarkerSeverity.NONE;
        if (document == null)
            return maxSeverity(moduleMarkers);
        MarkerSeverity inMethod = ContentAssistSessionReloader.readOnlyPeekAst(document, resource ->
        {
            Module module = resource.getContents().stream().filter(Module.class::isInstance)
                .map(Module.class::cast).findFirst().orElse(null);
            Method method = module != null ? module.allMethods().stream()
                .filter(m -> methodName.equalsIgnoreCase(m.getName())).findFirst().orElse(null) : null;
            var node = method != null ? NodeModelUtils.getNode(method) : null;
            if (node == null)
                return null;
            MarkerSeverity result = MarkerSeverity.NONE;
            for (Marker marker : moduleMarkers)
                if (inMethod(marker, resource, node.getOffset(), node.getEndOffset()))
                    result = MarkerSeverity.moreSevere(result, marker.getSeverity());
            return result;
        });
        return inMethod != null ? inMethod : maxSeverity(moduleMarkers);
    }

    private static MarkerSeverity maxSeverity(List<Marker> markers)
    {
        MarkerSeverity result = MarkerSeverity.NONE;
        for (Marker marker : markers)
            result = MarkerSeverity.moreSevere(result, marker.getSeverity());
        return result;
    }

    static URI markerUri(Marker marker)
    {
        URI markerUri = marker instanceof PlainEObjectMarker plain ? plain.getURI() : null;
        String textUri = StandardExtraInfo.TEXT_URI_TO_PROBLEM.get(marker);
        if (textUri != null && !textUri.isBlank())
            markerUri = URI.createURI(textUri);
        return markerUri;
    }

    static boolean inModule(Marker marker, URI uri)
    {
        URI markerUri = markerUri(marker);
        if (markerUri == null)
            return false;
        markerUri = markerUri.trimFragment();
        return uri.equals(markerUri) || uri.isPlatformResource() && markerUri.isPlatformResource()
            && uri.toPlatformString(true).equals(markerUri.toPlatformString(true));
    }

    private static boolean inMethod(Marker marker, org.eclipse.emf.ecore.resource.Resource resource,
        int start, int end)
    {
        URI markerUri = markerUri(marker);
        Integer offset = StandardExtraInfo.TEXT_OFFSET.get(marker);
        if (offset == null && markerUri.hasFragment())
        {
            EObject target = resource.getEObject(markerUri.fragment());
            var node = target != null ? NodeModelUtils.getNode(target) : null;
            if (node != null)
                offset = Integer.valueOf(node.getOffset());
        }
        return offset != null && offset.intValue() >= start && offset.intValue() < end;
    }
}
