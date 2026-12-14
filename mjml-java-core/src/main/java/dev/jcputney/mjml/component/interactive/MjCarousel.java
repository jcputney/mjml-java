
package dev.jcputney.mjml.component.interactive;

import dev.jcputney.mjml.component.BaseComponent;
import dev.jcputney.mjml.component.BodyComponent;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.util.CssUnitParser;
import dev.jcputney.mjml.util.HtmlBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import static dev.jcputney.mjml.util.HtmlBuilder.attrs;
import static dev.jcputney.mjml.util.HtmlBuilder.unsortedAttrs;

/**
 * The carousel component ({@code <mj-carousel>}). Uses CSS radio buttons to implement a pure-CSS
 * image carousel with previous/next navigation and thumbnail strips. Generates unique hex IDs per
 * instance and injects carousel CSS into the global context.
 *
 * <p>The output matches the official MJML v4.18.0 carousel structure: radio inputs for state,
 * sibling combinator CSS for toggling visibility, thumbnail anchors with labels, and table-based
 * main content with previous/next icon columns.
 */
public class MjCarousel extends BodyComponent {

  /** Default left navigation arrow icon (matches official MJML v4). */
  private static final String DEFAULT_LEFT_ICON = "https://i.imgur.com/xTh3hln.png";

  /** Default right navigation arrow icon (matches official MJML v4). */
  private static final String DEFAULT_RIGHT_ICON = "https://i.imgur.com/os7o9kz.png";

  private static final Map<String, String> DEFAULTS = Map.ofEntries(
    Map.entry("align", "center"),
    Map.entry("background-color", ""),
    Map.entry("border-radius", "6px"),
    Map.entry("container-background-color", ""),
    Map.entry("icon-width", "44px"),
    Map.entry("left-icon", DEFAULT_LEFT_ICON),
    Map.entry("right-icon", DEFAULT_RIGHT_ICON),
    Map.entry("padding", ""),
    Map.entry("tb-border", "2px solid transparent"),
    Map.entry("tb-border-radius", "6px"),
    Map.entry("tb-hover-border-color", "#fead0d"),
    Map.entry("tb-selected-border-color", "#cccccc"),
    Map.entry("tb-width", ""),
    Map.entry("thumbnails", "visible"));

  private final ComponentRegistry registry;
  private final String hexId;

  // Render-scoped state — set once at the start of render(), used by all helper methods
  private String carouselId;
  private List<Slide> slides;
  private String borderRadius;
  private int containerWidth;

  public MjCarousel(
    MjmlNode node, GlobalContext globalContext, RenderContext renderContext, ComponentRegistry registry) {
    super(node, globalContext, renderContext);
    this.registry = registry;
    this.hexId = renderContext.nextUniqueId("carousel");
  }

  @Override
  public String getTagName() {
    return "mj-carousel";
  }

  @Override
  public Map<String, String> getDefaultAttributes() {
    return DEFAULTS;
  }

  @Override
  public String render() {
    List<MjmlNode> images = node.getChildrenByTag("mj-carousel-image");
    if (images.isEmpty()) {
      return "";
    }

    carouselId = "mj-carousel-" + hexId;
    slides = new ArrayList<>(images.size());
    for (int index = 0; index < images.size(); index++) {
      slides.add(new Slide(carouselId, images.get(index), index, images.size()));
    }
    borderRadius = getAttribute("border-radius", "6px");
    containerWidth = (int) renderContext.getContainerWidth();

    String iconWidth = getAttribute("icon-width", "44px");
    String iconWidthNum = iconWidth.replace("px", "");
    String thumbnails = getAttribute("thumbnails", "visible");

    globalContext.styles().addComponentStyle(buildCarouselCss(iconWidthNum));

    HtmlBuilder html = new HtmlBuilder();

    html.rawVerbatim("<!--[if !mso]><!-->\n");
    html.openInline("div", attrs("class", "mj-carousel"));
    html.indent();

    renderRadioInputs(html);
    html.newline();

    html.openInline("div", attrs("class", "mj-carousel-content " + carouselId + "-content",
      "style", "display:table;width:100%;table-layout:fixed;text-align:center;font-size:0px;"));
    html.indent();

    if ("visible".equals(thumbnails) || "supported".equals(thumbnails)) {
      renderThumbnails(html, "supported".equals(thumbnails));
    }

    renderMainTable(html, iconWidthNum, getAttribute("left-icon"), getAttribute("right-icon"));

    html.close("div");
    html.close("div");
    html.rawVerbatim("<!--<![endif]-->\n");

    renderMsoFallback(html);

    return html.toString();
  }

  /** Renders the hidden radio inputs that track carousel state. */
  private void renderRadioInputs(HtmlBuilder html) {
    for (Slide slide : slides) {
      var inputAttrs = new LinkedHashMap<String, String>();
      inputAttrs.put("class", "mj-carousel-radio " + carouselId + "-radio " + slide.radioId());
      if (slide.first()) {
        inputAttrs.put("checked", "checked");
      }
      inputAttrs.put("type", "radio");
      inputAttrs.put("name", "mj-carousel-radio-" + hexId);
      inputAttrs.put("id", slide.radioId());
      inputAttrs.put("style", "display:none;mso-hide:all;");
      html.rawVerbatim("<input" + unsortedAttrs(inputAttrs) + " />");
    }
  }

  /** Renders the thumbnail strip with labeled anchor elements. */
  private void renderThumbnails(HtmlBuilder html, boolean hidden) {
    String tbBorder = getAttribute("tb-border", "0");
    String tbBorderRadius = getAttribute("tb-border-radius", "0");
    String tbWidth = getAttribute("tb-width", "");
    if (tbWidth.isEmpty()) {
      tbWidth = CssUnitParser.formatPxWidth(Math.min(110, renderContext.getContainerWidth() / slides.size())) + "px";
    }
    int tbWidthInt = CssUnitParser.parseIntPx(tbWidth);

    for (Slide slide : slides) {
      MjmlNode imgNode = slide.image();
      String thumbSrc = imgNode.getAttribute("thumbnails-src", "");
      if (thumbSrc == null || thumbSrc.isEmpty()) {
        thumbSrc = imgNode.getAttribute("src", "");
      }
      String alt = imgNode.getAttribute("alt", "");
      if (alt == null) {
        alt = "";
      }

      String tbStyle = "border:"
        + escapeAttr(imgNode.getAttribute("tb-border", tbBorder))
        + ";border-radius:"
        + escapeAttr(imgNode.getAttribute("tb-border-radius", tbBorderRadius))
        + (hidden ? ";display:none;" : ";display:inline-block;") + "overflow:hidden;width:"
        + (tbWidthInt > 0 ? tbWidthInt + "px" : tbWidth)
        + ";";
      String tbClass =
        "mj-carousel-thumbnail " + carouselId + "-thumbnail " + slide.thumbnail() + " ";
      String imgWidth = String.valueOf(tbWidthInt > 0 ? tbWidthInt : tbWidth.replace("px", ""));

      var anchorAttrs = new LinkedHashMap<String, String>();
      anchorAttrs.put("style", tbStyle);
      anchorAttrs.put("href", "#" + slide.number());
      anchorAttrs.put("target", escapeAttr(imgNode.getAttribute("target", "_blank")));
      anchorAttrs.put("class", tbClass);

      var imgAttrs = new LinkedHashMap<String, String>();
      imgAttrs.put("style", "display:block;width:100%;height:auto;");
      imgAttrs.put("src", escapeAttr(thumbSrc));
      imgAttrs.put("alt", escapeAttr(alt));
      imgAttrs.put("width", imgWidth);

      // Thumbnail: <a><label><img/></label></a> — all inline
      html.rawVerbatim("<a" + unsortedAttrs(anchorAttrs) + ">"
        + "<label for=\"" + slide.radioId() + "\">"
        + "<img" + unsortedAttrs(imgAttrs) + " />"
        + "</label>"
        + "</a>");
    }
    html.newline();
  }

  /** Renders the main carousel table with previous/next icon columns and image cells. */
  private void renderMainTable(HtmlBuilder html, String iconWidthNum, String leftIcon, String rightIcon) {
    String mainTableAttrs = attrs("style", "caption-side:top;display:table-caption;table-layout:fixed;width:100%;",
      "border", "0", "cellpadding", "0", "cellspacing", "0", "width", "100%",
      "role", "presentation", "class", "mj-carousel-main");
    html.wrap("table", mainTableAttrs,
      () -> html.wrap("tbody",
        () -> html.wrap("tr", () -> {
          renderIconCell(html, iconWidthNum, leftIcon, "previous", "mj-carousel-previous-icons");

          html.wrap("td", attrs("style", "padding:0px;"),
            () -> html.wrap("div", attrs("class", "mj-carousel-images"), () -> {
              for (Slide slide : slides) {
                MjmlNode imgNode = slide.image();
                RenderContext childContext = slide.position(renderContext);
                BaseComponent component = registry.createComponent(imgNode, globalContext, childContext);
                String imageHtml = renderCarouselImage(component);
                String divStyle = slide.first() ? "" : "display:none;mso-hide:all;";
                html.openInline("div",
                  attrs("class", "mj-carousel-image " + slide.imageClass() + " ", "style", divStyle))
                  .text(imageHtml)
                  .closeInlineLn("div");
              }
            }));

          renderIconCell(html, iconWidthNum, rightIcon, "next", "mj-carousel-next-icons");
        })));
  }

  private void renderIconCell(HtmlBuilder html, String iconWidthNum, String iconSrc, String direction,
    String wrapperClass) {
    String tdStyle = "font-size:0px;display:none;mso-hide:all;padding:0px;";
    html.wrap("td", attrs("class", carouselId + "-icons-cell", "style", tdStyle), () -> {
      html.wrap("div", attrs("class", wrapperClass, "style", "display:none;mso-hide:all;"), () -> {
        var imgAttrs = new LinkedHashMap<String, String>();
        imgAttrs.put("src", escapeAttr(iconSrc));
        imgAttrs.put("alt", direction);
        imgAttrs.put("style", "display:block;width:" + iconWidthNum + "px;height:auto;");
        imgAttrs.put("width", iconWidthNum);

        for (Slide slide : slides) {
          String labelClass = "mj-carousel-" + direction + " " + slide.controlClass(direction);
          html.openInline("label", attrs("for", slide.radioId(), "class", labelClass));
          html.selfClose("img", unsortedAttrs(imgAttrs));
          html.closeInline("label");
        }
      });
    });
  }

  /** Renders the MSO/Outlook fallback showing only the first image. */
  private void renderMsoFallback(HtmlBuilder html) {
    Slide first = slides.get(0);
    BaseComponent firstComponent = registry.createComponent(first.image(), globalContext, first.position(
      renderContext));

    String firstImageHtml = renderCarouselImage(firstComponent);

    // Uses <!--[if mso]> (not mso | IE) — Outlook-only fallback
    html.rawVerbatim("<!--[if mso]>");
    html.wrap("div", attrs("class", "mj-carousel-image " + first.imageClass() + " ", "style", "") + " ",
      () -> html.text(firstImageHtml));
    html.rawVerbatim("<![endif]-->");
  }

  /** Renders a single carousel image from its component. */
  private String renderCarouselImage(BaseComponent component) {
    if (component instanceof MjCarouselImage carouselImage) {
      return carouselImage.renderImage(escapeAttr(carouselImage.getAttribute("border-radius", borderRadius)),
        containerWidth);
    } else if (component instanceof BodyComponent bodyComponent) {
      return bodyComponent.render();
    }
    return "";
  }

  /** Builds the complete carousel CSS for injection into the document head. */
  private String buildCarouselCss(String iconWidthNum) {
    String tbHoverBorderColor = getAttribute("tb-hover-border-color", "");
    String tbSelectedBorderColor = getAttribute("tb-selected-border-color", "");

    StringBuilder css = new StringBuilder();

    appendBaseCss(css, iconWidthNum);
    appendRadioVisibilityCss(css);
    appendNavigationCss(css);
    appendThumbnailCss(css, tbHoverBorderColor, tbSelectedBorderColor);
    appendFallbackCss(css);

    return css.toString();
  }

  private void appendBaseCss(StringBuilder css, String iconWidthNum) {
    css.append("""
      .mj-carousel {
        -webkit-user-select: none;
        -moz-user-select: none;
        user-select: none;
      }

      .%s-icons-cell {
        display: table-cell !important;
        width: %spx !important;
      }

      .mj-carousel-radio,
      .mj-carousel-next,
      .mj-carousel-previous {
        display: none !important;
      }

      .mj-carousel-thumbnail,
      .mj-carousel-next,
      .mj-carousel-previous {
        touch-action: manipulation;
      }

      """.formatted(carouselId, iconWidthNum));
  }

  /** Markup uses one-based numbers. Render positions and sibling distances are zero-based. */
  private record Slide(String carouselId, MjmlNode image, int index, int count) {
    int number() {
      return index + 1;
    }

    boolean first() {
      return index == 0;
    }

    RenderContext position(RenderContext parent) {
      return parent.withPosition(index, first(), number() == count);
    }

    String radioId() {
      return carouselId + "-radio-" + number();
    }

    String thumbnail() {
      return carouselId + "-thumbnail-" + number();
    }

    String imageClass() {
      return "mj-carousel-image-" + number();
    }

    String siblingsAfter() {
      return "+*".repeat(count - number());
    }

    String checked() {
      return "." + radioId() + ":checked" + siblingsAfter() + "+.mj-carousel-content .";
    }

    String controlClass(String direction) {
      return "mj-carousel-" + direction + "-" + number();
    }

    int nextIndex() {
      return number() == count ? 0 : index + 1;
    }

    int previousIndex() {
      return first() ? count - 1 : index - 1;
    }
  }

  private void appendRadioVisibilityCss(StringBuilder css) {
    // The generic hide selectors appear in increasing sibling-distance order in MJML.
    appendCssRuleBlock(css, slide -> "." + carouselId + "-radio:checked" + "+*".repeat(slide.index())
      + "+.mj-carousel-content .mj-carousel-image", "display: none");
    appendCssRuleBlock(css, slide -> slide.checked() + slide.imageClass(), "display: block");
  }

  private void appendNavigationCss(StringBuilder css) {
    css.append(".mj-carousel-previous-icons,\n");
    css.append(".mj-carousel-next-icons,\n");
    for (Slide slide : slides) {
      css.append(slide.checked()).append(slides.get(slide.nextIndex()).controlClass("next")).append(",\n");
    }
    appendCssRuleBlock(css, slide -> slide.checked() + slides.get(slide.previousIndex()).controlClass("previous"),
      "display: block");
  }

  private void appendThumbnailCss(StringBuilder css, String tbHoverBorderColor, String tbSelectedBorderColor) {
    if (!tbSelectedBorderColor.isEmpty()) {
      appendCssRuleBlock(css, slide -> slide.checked() + slide.thumbnail(), "border-color: " + tbSelectedBorderColor);
    }
    appendCssRuleBlock(css, slide -> slide.checked() + carouselId + "-thumbnail", "display: inline-block");

    css.append("""
      .mj-carousel-image img+div,
      .mj-carousel-thumbnail img+div {
        display: none !important;
      }

      """);

    appendCssRuleBlock(css, slide -> "." + carouselId + "-thumbnail:hover" + slide.siblingsAfter()
      + "+.mj-carousel-main .mj-carousel-image", "display: none");

    if (!tbHoverBorderColor.isEmpty()) {
      css.append("""
        .mj-carousel-thumbnail:hover {
          border-color: %s !important;
        }

        """.formatted(tbHoverBorderColor));
    }

    appendCssRuleBlock(css, slide -> "." + slide.thumbnail() + ":hover" + slide.siblingsAfter()
      + "+.mj-carousel-main ." + slide.imageClass(), "display: block");
  }

  private void appendCssRuleBlock(StringBuilder css, Function<Slide, String> selector, String declaration) {
    for (Slide slide : slides) {
      if (!slide.first()) {
        css.append(",\n");
      }
      css.append(selector.apply(slide));
    }
    css.append(" {\n  ").append(declaration).append(" !important;\n}\n\n");
  }

  /** Appends fallback CSS rules: noinput, OWA, and Yahoo media query. */
  private void appendFallbackCss(StringBuilder css) {
    Slide first = slides.get(0);
    String yahooSelector = first.checked() + first.thumbnail();

    css.append("""
      .mj-carousel noinput {
        display: block !important;
      }

      .mj-carousel noinput .mj-carousel-image-1 {
        display: block !important;
      }

      .mj-carousel noinput .mj-carousel-arrows,
      .mj-carousel noinput .mj-carousel-thumbnails {
        display: none !important;
      }

      [owa] .mj-carousel-thumbnail {
        display: none !important;
      }

      @media screen yahoo {

        .%s-icons-cell,
        .mj-carousel-previous-icons,
        .mj-carousel-next-icons {
          display: none !important;
        }

        %s {
          border-color: transparent;
        }
      }
      """.formatted(carouselId, yahooSelector));
  }
}
