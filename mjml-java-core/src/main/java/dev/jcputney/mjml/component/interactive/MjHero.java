
package dev.jcputney.mjml.component.interactive;

import dev.jcputney.mjml.MjmlVersion;
import dev.jcputney.mjml.component.BodyComponent;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.util.CssEscaper;
import dev.jcputney.mjml.util.CssUnitParser;
import dev.jcputney.mjml.util.HtmlBuilder;
import dev.jcputney.mjml.util.MsoHelper;
import java.util.LinkedHashMap;
import java.util.Map;
import static dev.jcputney.mjml.util.HtmlBuilder.attrs;

/**
 * The hero component ({@code <mj-hero>}). Renders a full-width hero section with a background
 * image. Supports two modes:
 *
 * <ul>
 * <li>{@code fixed-height} &mdash; the hero has a fixed pixel height
 * <li>{@code fluid-height} &mdash; the hero height adapts to its content
 * </ul>
 *
 * Inner content is wrapped in a table for vertical alignment. VML background is emitted for Outlook
 * compatibility.
 */
public class MjHero extends BodyComponent {

  private static final Map<String, String> DEFAULTS = Map.ofEntries(
    Map.entry("background-color", "#ffffff"),
    Map.entry("background-height", ""),
    Map.entry("background-position", "center center"),
    Map.entry("background-url", ""),
    Map.entry("background-width", ""),
    Map.entry("border-radius", ""),
    Map.entry("container-background-color", ""),
    Map.entry("height", "0px"),
    Map.entry("inner-background-color", ""),
    Map.entry("inner-padding", ""),
    Map.entry("inner-padding-bottom", ""),
    Map.entry("inner-padding-left", ""),
    Map.entry("inner-padding-right", ""),
    Map.entry("inner-padding-top", ""),
    Map.entry("mode", "fixed-height"),
    Map.entry("padding", "0px"),
    Map.entry("padding-bottom", ""),
    Map.entry("padding-left", ""),
    Map.entry("padding-right", ""),
    Map.entry("padding-top", ""),
    Map.entry("vertical-align", "top"),
    Map.entry("width", "100%"));

  private final ComponentRegistry registry;

  public MjHero(MjmlNode node, GlobalContext globalContext, RenderContext renderContext, ComponentRegistry registry) {
    super(node, globalContext, renderContext);
    this.registry = registry;
  }

  @Override
  public String getTagName() {
    return "mj-hero";
  }

  @Override
  public Map<String, String> getDefaultAttributes() {
    return DEFAULTS;
  }

  @Override
  public String render() {
    String mode = getAttribute("mode", "fixed-height");
    if ("fixed-height".equals(mode)) {
      return renderFixedHeight();
    }
    return renderFluidHeight();
  }

  /**
   * Renders a fixed-height hero. The content td has an explicit height derived from the declared height minus vertical
   * padding.
   */
  private String renderFixedHeight() {
    String height = getAttribute("height", "");

    // Compute inner height: declared height - top padding - bottom padding
    int innerHeight = 0;
    if (!height.isEmpty()) {
      int paddingTop = layoutPadding("padding-top", 0);
      int paddingBottom = layoutPadding("padding-bottom", 2);
      int h = CssUnitParser.parseIntPx(height);
      innerHeight = Math.max(0, h - paddingTop - paddingBottom);
    }

    return renderHero(getAttribute("background-height", ""), innerHeight, null);
  }

  /**
   * Renders a fluid-height hero. Height adapts to content; spacer tds with padding-bottom percentage maintain the
   * background aspect ratio.
   */
  private String renderFluidHeight() {
    String bgHeight = getAttribute("background-height", "");
    int containerWidth = globalContext.metadata().getContainerWidth();

    // Compute padding-bottom percentage for fluid aspect ratio
    double paddingPct = 0;
    if (!bgHeight.isEmpty()) {
      int bgH = CssUnitParser.parseIntPx(bgHeight);
      String bgWidth = getAttribute("background-width", "");
      int bgW = !bgWidth.isEmpty() ? CssUnitParser.parseIntPx(bgWidth) : containerWidth;
      paddingPct = ((double) bgH / bgW) * 100.0;
    }

    // v:image uses background-height
    String spacerPaddingPct = paddingPct > 0 ? String.valueOf(Math.round(paddingPct)) : null;
    return renderHero(bgHeight, 0, spacerPaddingPct);
  }

  /**
   * Shared hero rendering logic for both fixed and fluid modes.
   *
   * @param vImageHeight     height for the v:image element (empty string = omit)
   * @param innerHeight      explicit height in px for the content td (0 = omit)
   * @param spacerPaddingPct if non-null, adds spacer tds with this padding-bottom %
   */
  private String renderHero(String vImageHeight, int innerHeight, String spacerPaddingPct) {
    String backgroundColor = getAttribute("background-color", "#ffffff");
    String backgroundUrl = getAttribute("background-url", "");
    String backgroundPosition = getAttribute("background-position", "center center");
    String verticalAlign = getAttribute("vertical-align", "top");
    String padding = getAttribute("padding", "0px");
    int containerWidth = globalContext.metadata().getContainerWidth();

    HtmlBuilder html = new HtmlBuilder();

    // MSO wrapper with v:image
    var msoTableMap = new LinkedHashMap<>(HtmlBuilder.PRESENTATION_TABLE_ATTRS);
    msoTableMap.put("align", "center");
    msoTableMap.put("style", "width:" + containerWidth + "px;");
    msoTableMap.put("width", String.valueOf(containerWidth));
    html.mso(() -> {
      html.open("table", attrs(msoTableMap) + " ");
      html.open("tr");
      html.open("td", attrs("style", "line-height:0;font-size:0;mso-line-height-rule:exactly;"));
      appendVmlImage(html, backgroundUrl, vImageHeight, containerWidth);
    });

    html.open("div", attrs("style", "margin:0 auto;max-width:" + containerWidth + "px;"));
    html.open(
      "table",
      attrs(
        "border",
        "0",
        "cellpadding",
        "0",
        "cellspacing",
        "0",
        "role",
        "presentation",
        "style",
        "width:100%;"));
    html.open("tbody");
    html.open("tr", attrs("style", "vertical-align:top;"));

    if (spacerPaddingPct != null) {
      appendSpacerTd(html, spacerPaddingPct);
    }

    appendContentTd(html, backgroundUrl, backgroundColor, backgroundPosition, padding, verticalAlign, innerHeight);

    int childWidth = containerWidth
      - layoutPadding("padding-left", 3)
      - layoutPadding("padding-right", 1);
    int innerWidth = globalContext.getConfiguration().getMjmlVersion() == MjmlVersion.V5 ? childWidth : containerWidth;
    // MSO inner table — style="" must be present
    html.mso(() -> {
      html.open("table", attrs("border", "0", "cellpadding", "0", "cellspacing", "0",
        "style", "width:" + innerWidth + "px;", "width", String.valueOf(innerWidth)) + " ");
      html.open("tr");
      html.open("td", attrs("style", innerCellStyle()));
    });

    appendHeroContent(html, renderContext.withWidth(childWidth));

    html.raw(MsoHelper.msoConditionalTableClosing());

    html.close("td");

    if (spacerPaddingPct != null) {
      appendSpacerTd(html, spacerPaddingPct);
    }

    html.close("tr");
    html.close("tbody");
    html.close("table");
    html.close("div");

    html.raw(MsoHelper.msoConditionalTableClosing());

    return html.toString();
  }

  private void appendVmlImage(HtmlBuilder html, String backgroundUrl, String vImageHeight, int containerWidth) {
    String heightStyle = vImageHeight.isEmpty() ? "" : "height:" + escapeAttr(vImageHeight) + ";";
    String source = backgroundUrl.isEmpty() ? "" : " src=\"" + escapeAttr(backgroundUrl) + "\"";
    html.rawVerbatim("<v:image style=\"border:0;" + heightStyle
      + "mso-position-horizontal:center;position:absolute;top:0;width:" + (getAttribute("background-width", "")
        .isEmpty() ? containerWidth + "px" : escapeAttr(getAttribute("background-width")))
      + ";z-index:-3;\"" + source + " xmlns:v=\"urn:schemas-microsoft-com:vml\" />");
  }

  // Both MJML versions use the numeric prefix for layout math, even for percentages.
  // Leave the CSS units intact in the rendered padding declarations.
  private int layoutPadding(String side, int index) {
    String override = getAttribute(side, "");
    if (!override.isEmpty()) {
      return CssUnitParser.parseIntPx(override);
    }
    return (int) CssUnitParser.parseShorthand(getAttribute("padding", "0").replace("%", ""))[index];
  }

  private void appendSpacerTd(HtmlBuilder html, String paddingPct) {
    html.selfClose("td",
      attrs("style", "width:0.01%;padding-bottom:" + paddingPct + "%;mso-padding-bottom-alt:0;"));
  }

  private void appendContentTd(HtmlBuilder html, String backgroundUrl, String backgroundColor,
    String backgroundPosition, String padding, String verticalAlign, int innerHeight) {
    Map<String, String> tdStyles = new LinkedHashMap<>();
    tdStyles.put("background", buildBackgroundValue(backgroundUrl, backgroundColor, backgroundPosition));
    tdStyles.put("background-position", backgroundPosition);
    tdStyles.put("background-repeat", "no-repeat");
    addIfPresent(tdStyles, "border-radius");
    tdStyles.put("padding", padding);
    addIfPresent(tdStyles, "padding-top");
    addIfPresent(tdStyles, "padding-left");
    addIfPresent(tdStyles, "padding-right");
    addIfPresent(tdStyles, "padding-bottom");
    tdStyles.put("vertical-align", verticalAlign);
    if ("fixed-height".equals(getAttribute("mode"))) {
      tdStyles.put("height", innerHeight + "px");
    }

    var tdAttrMap = new LinkedHashMap<String, String>();
    if (backgroundUrl != null && !backgroundUrl.isEmpty()) {
      tdAttrMap.put("background", escapeAttr(backgroundUrl));
    }
    tdAttrMap.put("style", buildStyle(tdStyles));
    if ("fixed-height".equals(getAttribute("mode"))) {
      tdAttrMap.put("height", String.valueOf(innerHeight));
    }
    html.open("td", attrs(tdAttrMap, "height"));
  }

  private void appendHeroContent(HtmlBuilder html, RenderContext childContext) {
    var styles = orderedMap("background-color", getAttribute("inner-background-color"), "margin", "0px auto");
    if (globalContext.getConfiguration().getMjmlVersion() == MjmlVersion.V5) {
      for (String key : new String[] {"padding", "padding-top", "padding-left", "padding-right", "padding-bottom"}) {
        addIfPresent(styles, key, "inner-" + key);
      }
    }
    String divAttrs = attrs("class", "mj-hero-content", "style", buildStyle(styles));
    String tableAttrs = attrs("border", "0", "cellpadding", "0", "cellspacing", "0",
      "role", "presentation", "style", "width:100%;margin:0px;");

    html.wrap("div", divAttrs,
      () -> html.wrap("table", tableAttrs,
        () -> html.wrap("tbody",
          () -> html.wrap("tr",
            () -> html.wrap("td", attrs("style", ""),
              () -> html.wrap("table", tableAttrs,
                () -> html.wrap("tbody",
                  () -> html.rawVerbatim(renderChildrenAsRows(childContext)))))))));
  }

  private String innerCellStyle() {
    return buildStyle(orderedMap(
      "background-color", getAttribute("inner-background-color"),
      "padding", getAttribute("inner-padding"),
      "padding-top", getAttribute("inner-padding-top"),
      "padding-left", getAttribute("inner-padding-left"),
      "padding-right", getAttribute("inner-padding-right"),
      "padding-bottom", getAttribute("inner-padding-bottom")));
  }

  private String renderChildrenAsRows(RenderContext childContext) {
    HtmlBuilder html = new HtmlBuilder();
    for (MjmlNode child : node.getChildren()) {
      if (child.getTagName().startsWith("#")
        || !(registry.createComponent(child, globalContext, childContext) instanceof BodyComponent component)) {
        continue;
      }
      if ("mj-raw".equals(child.getTagName())) {
        html.rawVerbatim(component.render());
        continue;
      }
      String background = component.getAttribute("container-background-color");
      String style = buildStyle(orderedMap("background", background, "font-size", "0px",
        "padding", component.getAttribute("padding"), "padding-top", component.getAttribute("padding-top"),
        "padding-right", component.getAttribute("padding-right"), "padding-bottom", component.getAttribute(
          "padding-bottom"),
        "padding-left", component.getAttribute("padding-left"), "word-break", "break-word"));
      String attributes = attrs("align", escapeAttr(component.getAttribute("align")),
        "background", escapeAttr(background), "class", escapeAttr(component.getAttribute("css-class")), "style", style);
      html.wrap("tr", () -> html.wrap("td", attributes, () -> html.rawVerbatim(component.render())));
    }
    return html.toString();
  }

  private String buildBackgroundValue(String url, String color, String position) {
    if (url == null || url.isEmpty()) {
      return color;
    }
    return color + " url('" + CssEscaper.escapeCssUrl(url) + "') no-repeat " + position + " / cover";
  }
}
