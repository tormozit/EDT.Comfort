package tormozit;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.InternalEObject;
import org.eclipse.emf.ecore.util.InternalEList;
import org.eclipse.jface.text.Region;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.xtext.nodemodel.util.NodeModelUtils;
import org.eclipse.xtext.resource.XtextResource;

import com._1c.g5.v8.dt.bsl.model.BslPackage;
import com._1c.g5.v8.dt.bsl.model.DynamicFeatureAccess;
import com._1c.g5.v8.dt.bsl.model.FeatureEntry;
import com._1c.g5.v8.dt.bsl.model.NumberLiteral;
import com._1c.g5.v8.dt.bsl.model.OperatorStyleCreator;
import com._1c.g5.v8.dt.bsl.model.ProposalElement;
import com._1c.g5.v8.dt.bsl.model.StaticFeatureAccess;
import com._1c.g5.v8.dt.core.platform.IConfigurationAware;
import com._1c.g5.v8.dt.core.platform.IDependentProject;
import com._1c.g5.v8.dt.core.platform.IV8Project;
import com._1c.g5.v8.dt.core.platform.IV8ProjectManager;
import com._1c.g5.v8.dt.md.IColorProvider;
import com._1c.g5.v8.dt.md.IFontProvider;
import com._1c.g5.v8.dt.mcore.AutoColor;
import com._1c.g5.v8.dt.mcore.Color;
import com._1c.g5.v8.dt.mcore.ColorRef;
import com._1c.g5.v8.dt.mcore.ColorValue;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.Font;
import com._1c.g5.v8.dt.mcore.FontValue;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.NamedElement;
import com._1c.g5.v8.dt.mcore.Picture;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.TypeContainerRef;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.metadata.mdclass.CommonPicture;
import com._1c.g5.v8.dt.metadata.mdclass.Configuration;
import com._1c.g5.v8.dt.metadata.mdclass.StyleItem;
import com._1c.g5.v8.dt.platform.pictures.IPictureManager;
import com._1c.g5.v8.dt.platform.pictures.IPictureManifestQueryComputer;
import com._1c.g5.v8.dt.platform.registries.IPlatformResourceRegistries;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;
import com._1c.g5.v8.dt.ui.util.DtImageDataRenderer;
import com._1c.g5.wiring.ServiceAccess;

/** Образец значения для подсказки при наведении и боковой подсказки списка. */
final class BslValuePreview
{
    private static final int MAX_IMAGE_SIZE = 32;
    private static final String MARK = "data-comfort-value-preview"; //$NON-NLS-1$
    private static final String PREVIEW_START = "<!--comfort-value-preview-start-->"; //$NON-NLS-1$
    private static final String PREVIEW_END = "<!--comfort-value-preview-end-->"; //$NON-NLS-1$
    private static final String HOVER_CONTENT = "<div class=\"hover-content\">"; //$NON-NLS-1$
    private static final Pattern LEADING_BLOCK = Pattern.compile("(?i)\\s*<(?:div|p)\\b[^>]*>"); //$NON-NLS-1$
    /** 16 пикселей внутри рамки толщиной по одному пикселю с каждой стороны. */
    private static final String PICTURE_MIN_SIZE = "min-width:18px;min-height:18px;"; //$NON-NLS-1$
    private static final String RESERVED_SPACE = square("visibility:hidden", ""); //$NON-NLS-1$ //$NON-NLS-2$
    private static final String RESERVED_PICTURE_SPACE = square(PICTURE_MIN_SIZE + "visibility:hidden", ""); //$NON-NLS-1$ //$NON-NLS-2$

    private BslValuePreview() {}

    record Selection(Kind kind, String name, String localName, Object source) {}

    record Target(Kind kind, String name, String localName, Object value, URI moduleUri, Version version) {}

    private enum Kind { RGB, WEB_COLOR, STYLE_COLOR, STYLE_FONT, PICTURE }

    /** Решение о месте в подсказке принимается по типу, уже доступному у штатного описания. */
    static String reservedSpace(EObject member)
    {
        try
        {
            return readyPreviewSpace(member);
        }
        catch (RuntimeException | LinkageError ignored)
        {
            return ""; //$NON-NLS-1$
        }
    }

    private static String readyPreviewSpace(EObject member)
    {
        if (member == null || member.eIsProxy())
            return ""; //$NON-NLS-1$
        if (member instanceof ProposalElement proposal)
            return firstReadySpace(proposal.getList());
        if (member instanceof FeatureEntry entry)
            return entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof EObject feature
                ? readyPreviewSpace(feature) : ""; //$NON-NLS-1$
        if (member instanceof Property property)
            return property.eGet(McorePackage.Literals.PROPERTY__TYPE_CONTAINER, false) instanceof TypeContainerRef ref
                && !ref.eIsProxy() ? readyTypeSpace(ref.getTypes()) : ""; //$NON-NLS-1$
        if (member instanceof OperatorStyleCreator creator)
        {
            boolean color = (creator.eGet(BslPackage.Literals.OPERATOR_STYLE_CREATOR__TYPE, false) instanceof TypeItem declared
                && "Color".equals(readyTypeName(declared))) //$NON-NLS-1$
                || raw(creator.getTypes()).stream().anyMatch(type -> "Color".equals(readyTypeName(type))); //$NON-NLS-1$
            return color ? RESERVED_SPACE : ""; //$NON-NLS-1$
        }
        if (member instanceof DynamicFeatureAccess access)
        {
            String space = readyTypeSpace(access.getTypes());
            return space.isEmpty() ? firstReadySpace(access.getFeatureEntries()) : space;
        }
        return ""; //$NON-NLS-1$
    }

    private static String firstReadySpace(List<? extends EObject> members)
    {
        for (EObject member : raw(members))
        {
            String space = readyPreviewSpace(member);
            if (!space.isEmpty())
                return space;
        }
        return ""; //$NON-NLS-1$
    }

    private static String readyTypeSpace(List<TypeItem> types)
    {
        String space = ""; //$NON-NLS-1$
        for (TypeItem type : raw(types))
        {
            String name = readyTypeName(type);
            String candidate;
            if ("Picture".equals(name)) //$NON-NLS-1$
                candidate = RESERVED_PICTURE_SPACE;
            else if ("Color".equals(name) || "Font".equals(name)) //$NON-NLS-1$ //$NON-NLS-2$
                candidate = RESERVED_SPACE;
            else
                return ""; //$NON-NLS-1$
            if (!space.isEmpty() && !space.equals(candidate))
                return ""; //$NON-NLS-1$
            space = candidate;
        }
        return space;
    }

    private static String readyTypeName(TypeItem type)
    {
        if (type == null)
            return null;
        if (!type.eIsProxy())
            return type.getName();
        // Ссылка платформенного типа уже содержит его имя. Сам тип загружать не нужно.
        URI uri = type instanceof InternalEObject proxy ? proxy.eProxyURI() : null;
        String file = uri == null ? null : uri.lastSegment();
        if (file != null && file.endsWith(".type") && uri.isPlatformPlugin() && uri.segmentCount() > 2 //$NON-NLS-1$
            && uri.segment(1).startsWith("com._1c.g5.v8.dt.platform_v")) //$NON-NLS-1$
            return file.substring(0, file.length() - ".type".length()); //$NON-NLS-1$
        return null;
    }

    /** Выбирает значение для уже зарезервированного образца в фоновой задаче. */
    static Selection select(XtextResource resource, EObject member, int offset)
    {
        if (resource == null)
            return null;
        EObject hovered = offset >= 0 ? BslNodeLookup.resolveContainedElementAt(resource, offset) : null;
        if (hovered != null)
        {
            OperatorStyleCreator creator = colorCreator(hovered);
            if (creator != null)
            {
                String color = literalColor(creator);
                return color == null ? null : new Selection(Kind.RGB, null, null, color);
            }
        }
        Set<Selection> targets = new LinkedHashSet<>();
        collect(member, targets);
        if (targets.isEmpty() && hovered != member)
            collect(hovered, targets);
        return targets.size() == 1 ? targets.iterator().next() : null;
    }

    private static void collect(EObject object, Set<Selection> targets)
    {
        if (object instanceof ProposalElement proposal)
        {
            raw(proposal.getList()).forEach(member -> collect(member, targets));
        }
        else if (object instanceof DynamicFeatureAccess access)
        {
            raw(access.getFeatureEntries()).forEach(entry -> collect(entry, targets));
            if (targets.isEmpty() && access.getSource() instanceof StaticFeatureAccess receiver)
            {
                for (FeatureEntry entry : raw(receiver.getFeatureEntries()))
                    if (entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof Property property
                        && !property.eIsProxy()
                        && property.eGet(McorePackage.Literals.PROPERTY__TYPE_CONTAINER, false) instanceof TypeContainerRef ref
                        && !ref.eIsProxy())
                        for (TypeItem type : raw(ref.getTypes()))
                        {
                            Kind kind = collectionKind(McoreUtil.getTypeName(type));
                            if (kind != null && access.getName() != null)
                                targets.add(new Selection(kind, access.getName(), null, null));
                        }
            }
        }
        else if (object instanceof FeatureEntry entry)
        {
            if (entry.eGet(BslPackage.Literals.FEATURE_ENTRY__FEATURE, false) instanceof EObject feature)
                collect(feature, targets);
        }
        else if (object instanceof Property property && !property.eIsProxy())
        {
            Selection target = propertySelection(property);
            if (target != null)
                targets.add(target);
        }
    }

    private static <T> List<T> raw(List<T> values)
    {
        return values instanceof InternalEList<T> list ? list.basicList() : values;
    }

    private static Selection propertySelection(Property property)
    {
        String owner = property.eContainer() != null && property.eContainer().eContainer() instanceof TypeItem type
            ? type.getName() : null;
        Kind kind = collectionKind(owner);
        Object source = null;
        if (property instanceof DerivedProperty derived)
        {
            Object rawSource = derived.eGet(McorePackage.Literals.DERIVED_PROPERTY__SOURCE, false);
            if (rawSource instanceof CommonPicture)
            {
                kind = Kind.PICTURE;
                source = rawSource;
            }
            else if (rawSource instanceof StyleItem && !"StyleBorders".equals(owner)) //$NON-NLS-1$
                source = rawSource;
        }
        return kind == null && source == null ? null : new Selection(kind, property.getName(), property.getNameRu(), source);
    }

    private static Kind collectionKind(String name)
    {
        return name == null ? null : switch (name)
        {
            case "WebColors" -> Kind.WEB_COLOR; //$NON-NLS-1$
            case "StyleColors" -> Kind.STYLE_COLOR; //$NON-NLS-1$
            case "StyleFonts" -> Kind.STYLE_FONT; //$NON-NLS-1$
            case "PictureLib" -> Kind.PICTURE; //$NON-NLS-1$
            default -> null;
        };
    }

    /** Разрешение значений метаданных выполняется после резервирования места, в фоновой задаче. */
    static Target prepare(XtextResource resource, Selection selection)
    {
        if (resource == null)
            return null;
        Kind kind = selection.kind();
        Object value = selection.source();
        if (kind == Kind.RGB)
            return new Target(kind, null, null, value, null, null);
        if (value instanceof EObject source)
        {
            value = ForeignModuleModel.resolveForHint(source, resource);
            if (value instanceof StyleItem style && !style.eIsProxy())
            {
                kind = switch (style.getType())
                {
                    case COLOR -> Kind.STYLE_COLOR;
                    case FONT -> Kind.STYLE_FONT;
                    default -> null;
                };
                value = style.getAppearanceItem();
                if (value == null && style.getValue() instanceof ColorValue color)
                    value = color.getValue();
                else if (value == null && style.getValue() instanceof FontValue font)
                    value = font.getValue();
            }
        }
        if (kind == null)
            return null;
        var versions = resource.getResourceServiceProvider().get(IRuntimeVersionSupport.class);
        Version version = versions == null ? Version.LATEST : versions.getRuntimeVersionOrDefault(resource, Version.LATEST);
        return new Target(kind, selection.name(), selection.localName(), value, resource.getURI(), version);
    }

    /** Регион конструктора нужен также там, где EDT не создаёт подсказку. */
    static Region colorRegion(XtextResource resource, int offset)
    {
        if (resource == null)
            return null;
        OperatorStyleCreator creator = colorCreator(BslNodeLookup.resolveContainedElementAt(resource, offset));
        if (creator == null || literalColor(creator) == null)
            return null;
        var node = NodeModelUtils.findActualNodeFor(creator);
        return node != null && offset >= node.getOffset() && offset < node.getEndOffset()
            ? new Region(offset, 1) : null;
    }

    static String constructorPreview(XtextResource resource, int offset)
    {
        OperatorStyleCreator creator = resource == null ? null
            : colorCreator(BslNodeLookup.resolveContainedElementAt(resource, offset));
        String color = creator == null ? null : literalColor(creator);
        if (color == null)
            return null;
        return insert("", square("background:" + color, "")); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static OperatorStyleCreator colorCreator(EObject object)
    {
        for (EObject current = object; current != null; current = current.eContainer())
        {
            if (current instanceof OperatorStyleCreator creator)
            {
                // Имя типа — узел конструктора. Чтение ссылки могло бы запустить разрешение прокси.
                var nodes = NodeModelUtils.findNodesForFeature(creator,
                    BslPackage.Literals.OPERATOR_STYLE_CREATOR__TYPE);
                if (nodes.size() == 1)
                {
                    String type = NodeModelUtils.getTokenText(nodes.get(0));
                    if ("Color".equalsIgnoreCase(type) || "Цвет".equalsIgnoreCase(type)) //$NON-NLS-1$ //$NON-NLS-2$
                        return creator;
                }
                return null;
            }
        }
        return null;
    }

    private static String literalColor(OperatorStyleCreator creator)
    {
        var arguments = creator.getParams();
        if (arguments.size() != 3 || !(arguments.get(0) instanceof NumberLiteral red)
            || !(arguments.get(1) instanceof NumberLiteral green) || !(arguments.get(2) instanceof NumberLiteral blue))
            return null;
        try
        {
            return rgb(channel(red), channel(green), channel(blue));
        }
        catch (ArithmeticException | NumberFormatException invalidChannel)
        {
            return null;
        }
    }

    private static int channel(NumberLiteral number)
    {
        return new BigDecimal(String.join("", number.getValue())).intValueExact(); //$NON-NLS-1$
    }

    private static String rgb(int red, int green, int blue)
    {
        if ((red | green | blue) < 0 || red > 255 || green > 255 || blue > 255)
            return null;
        return "rgb(" + red + "," + green + "," + blue + ")"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$ //$NON-NLS-4$
    }

    static String render(Target target)
    {
        if (target == null)
            return "";
        return switch (target.kind())
        {
            case RGB -> square("background:" + target.value(), ""); //$NON-NLS-1$ //$NON-NLS-2$
            case WEB_COLOR, STYLE_COLOR -> color(target);
            case STYLE_FONT -> font(target);
            case PICTURE -> picture(target);
        };
    }

    private static String color(Target target)
    {
        var registry = IPlatformResourceRegistries.INSTANCE.getColorProvider();
        Version version = target.version();
        Object override = target.kind() == Kind.STYLE_COLOR ? defaultStyleValue(target, "color") : null; //$NON-NLS-1$
        Color color = override instanceof Color configured ? configured
            : target.value() instanceof Color stored ? stored
            : target.kind() == Kind.WEB_COLOR ? named(registry.getWebColors(version), "Web.", target) //$NON-NLS-1$
            : named(registry.getStyleColors(version), "Style.", target); //$NON-NLS-1$
        if (color == null && target.kind() == Kind.STYLE_COLOR)
        {
            var project = project(target);
            var provider = ServiceAccess.get(IColorProvider.class);
            if (project != null && provider != null)
                color = named(provider.getStyleItemColors(project.getDtProject()), "", target); //$NON-NLS-1$
        }
        if (color == null || color instanceof AutoColor || color instanceof ColorRef ref
            && (ref.getColor() == null || ref.getColor() instanceof AutoColor))
            return "";
        String rgb = rgb(color.red(), color.green(), color.blue());
        return rgb == null ? "" : square("background:" + rgb, ""); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static String font(Target target)
    {
        Object override = defaultStyleValue(target, "font"); //$NON-NLS-1$
        Font font = override instanceof Font configured ? configured : target.value() instanceof Font stored ? stored
            : named(IPlatformResourceRegistries.INSTANCE.getFontProvider().getStyleFonts(target.version()),
                "Style.", target); //$NON-NLS-1$
        if (font == null)
        {
            var project = project(target);
            var provider = ServiceAccess.get(IFontProvider.class);
            if (project != null && provider != null)
                font = named(provider.getStyleItemFonts(project.getDtProject()), "", target); //$NON-NLS-1$
        }
        if (font == null)
            return "";
        StringBuilder css = new StringBuilder();
        String family = font.faceName();
        if (family != null && !family.isBlank())
        {
            css.append("font-family:'"); //$NON-NLS-1$
            family.codePoints().forEach(character -> css.append('\\').append(Integer.toHexString(character)).append(' '));
            css.append("';"); //$NON-NLS-1$
        }
        if (font.heightF() > 0)
            css.append("font-size:min(100%,").append(font.heightF()).append("pt);"); //$NON-NLS-1$ //$NON-NLS-2$
        if (font.bold())
            css.append("font-weight:bold;"); //$NON-NLS-1$
        if (font.italic())
            css.append("font-style:italic;"); //$NON-NLS-1$
        if (font.underline() || font.strikeout())
        {
            css.append("text-decoration:"); //$NON-NLS-1$
            if (font.underline())
                css.append("underline "); //$NON-NLS-1$
            if (font.strikeout())
                css.append("line-through"); //$NON-NLS-1$
            css.append(';');
        }
        return square("", "<span style=\"line-height:1;" + css + "\">ц</span>"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    private static String picture(Target target)
    {
        if (target.name() == null)
            return "";
        Picture picture = target.value() instanceof CommonPicture common ? common
            : commonPicture(project(target), target.name());
        if (picture == null)
        {
            var registry = IPlatformResourceRegistries.INSTANCE.getSystemPictureRegistry();
            picture = registry.getPicture("StdPicture." + target.name(), target.version()); //$NON-NLS-1$
            if (picture == null)
                picture = registry.getPicture("StdExtPicture." + target.name(), target.version()); //$NON-NLS-1$
        }
        if (picture == null || picture.eIsProxy())
            return "";
        var manager = ServiceAccess.get(IPictureManager.class);
        if (manager == null)
            return "";
        ImageData image = DtImageDataRenderer.getImageDataByPicture(picture, manager,
            IPictureManifestQueryComputer.DEFAULT);
        if (image == null || image.width <= 0 || image.height <= 0)
            return "";
        double scale = Math.min(1.0, (double)MAX_IMAGE_SIZE / Math.max(image.width, image.height));
        if (scale < 1)
            image = image.scaledTo(Math.max(1, (int)Math.round(image.width * scale)),
                Math.max(1, (int)Math.round(image.height * scale)));
        ImageLoader loader = new ImageLoader();
        loader.data = new ImageData[] { image };
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        loader.save(bytes, SWT.IMAGE_PNG);
        String encoded = Base64.getEncoder().encodeToString(bytes.toByteArray());
        return square(PICTURE_MIN_SIZE, "<img alt=\"\" style=\"display:block;flex:none;width:100%;height:100%;" //$NON-NLS-1$
            + "object-fit:scale-down;object-position:center\"" //$NON-NLS-1$
            + " src=\"data:image/png;base64," + encoded + "\">"); //$NON-NLS-1$ //$NON-NLS-2$
    }

    private static IV8Project project(Target target)
    {
        var projects = Global.getOsgiService(IV8ProjectManager.class);
        return projects == null ? null : projects.getProject(target.moduleUri());
    }

    private static CommonPicture commonPicture(IV8Project project, String name)
    {
        Configuration configuration = configuration(project);
        if (configuration != null)
            for (CommonPicture picture : configuration.getCommonPictures())
                if (name.equalsIgnoreCase(picture.getName()))
                    return picture;
        return project instanceof IDependentProject extension && extension.getParent() != project
            ? commonPicture(extension.getParent(), name) : null;
    }

    private static Configuration configuration(IV8Project project)
    {
        return project instanceof IConfigurationAware aware ? aware.getConfiguration() : null;
    }

    private static Object defaultStyleValue(Target target, String feature)
    {
        IV8Project project = project(target);
        Configuration configuration = configuration(project);
        var defaultStyle = configuration == null ? null : configuration.getDefaultStyle();
        if (defaultStyle == null && project instanceof IDependentProject extension)
        {
            Configuration parent = configuration(extension.getParent());
            defaultStyle = parent == null ? null : parent.getDefaultStyle();
        }
        var style = defaultStyle == null ? null : defaultStyle.getStyle();
        // Модель com._1c.g5.v8.dt.style.model доступна через AbstractStyle из metadata.
        var items = style == null ? null : style.eClass().getEStructuralFeature("items"); //$NON-NLS-1$
        if (items == null || !(style.eGet(items) instanceof Iterable<?> values))
            return null;
        if (target.name() == null)
            return null;
        String systemName = "Style." + target.name(); //$NON-NLS-1$
        for (Object value : values)
            if (value instanceof NamedElement item
                && (systemName.equalsIgnoreCase(item.getName()) || target.name().equalsIgnoreCase(item.getName())))
            {
                var attribute = item.eClass().getEStructuralFeature(feature);
                if (attribute != null)
                    return item.eGet(attribute);
            }
        return null;
    }

    private static <T> T named(Map<String, T> values, String prefix, Target target)
    {
        String name = prefix + target.name();
        String localName = target.localName() == null ? null : prefix + target.localName();
        for (var entry : values.entrySet())
            if (entry.getKey().equalsIgnoreCase(name) || entry.getKey().equalsIgnoreCase(localName))
                return entry.getValue();
        return null;
    }

    private static String square(String css, String contents)
    {
        return "<span style=\"display:inline-flex;align-items:center;justify-content:center;vertical-align:middle;" //$NON-NLS-1$
            + "box-sizing:border-box;width:1em;height:1em;width:1lh;height:1lh;border:1px solid rgba(127,127,127,.5);" //$NON-NLS-1$
            + css + "\">" //$NON-NLS-1$
            + contents + "</span>"; //$NON-NLS-1$
    }

    static String insert(String html, String preview)
    {
        if (preview.isEmpty())
            return html;
        int existing = html.indexOf(PREVIEW_START);
        if (existing >= 0)
        {
            int start = existing + PREVIEW_START.length();
            int end = html.indexOf(PREVIEW_END, start);
            if (end >= 0)
            {
                if (end - start == preview.length() && html.startsWith(preview, start))
                    return html;
                return html.substring(0, start) + preview + html.substring(end);
            }
        }
        String content = PREVIEW_START + preview + PREVIEW_END;
        if (html.isBlank())
            return "<div " + MARK + "><b>Образец</b>: " + content + "</div>"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
        int insert = IrBslHoverHtml.findHeadingTextInsertOffset(html);
        int headingEnd = insert < 0 ? -1 : html.indexOf("</div>", insert); //$NON-NLS-1$
        if (headingEnd < 0 || html.substring(insert, headingEnd).isBlank())
        {
            int hoverContent = html.indexOf(HOVER_CONTENT);
            int body = html.toLowerCase(Locale.ROOT).indexOf("<body"); //$NON-NLS-1$
            insert = hoverContent >= 0 ? hoverContent + HOVER_CONTENT.length()
                : body >= 0 ? html.indexOf('>', body) + 1 : 0;

            // Ставим образец на первую строку описания, в том числе внутри его абзаца.
            var leadingBlock = LEADING_BLOCK.matcher(html);
            while (leadingBlock.region(insert, html.length()).lookingAt())
                insert = leadingBlock.end();
        }
        String block = "<span " + MARK + " role=\"img\" aria-label=\"Образец\" style=\"margin-right:0.35em\">" //$NON-NLS-1$ //$NON-NLS-2$
            + content + "</span>"; //$NON-NLS-1$
        return html.substring(0, insert) + block + html.substring(insert);
    }
}
