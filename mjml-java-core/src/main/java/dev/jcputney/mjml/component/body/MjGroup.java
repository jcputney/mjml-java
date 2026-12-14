
package dev.jcputney.mjml.component.body;

import static dev.jcputney.mjml.util.HtmlBuilder.attrs;

import dev.jcputney.mjml.component.BodyComponent;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.util.HtmlBuilder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The group component (&lt;mj-group&gt;). Groups columns together so they don't stack on mobile.
 * Renders as a single MSO table containing multiple columns.
 */
public class MjGroup extends BodyComponent {

  private static final Map<String, String> DEFAULTS = Map.of(
    "background-color", "",
    "direction", "ltr",
    "vertical-align", "",
    "width", "");
  private final ComponentRegistry registry;

  public MjGroup(
    MjmlNode node, GlobalContext globalContext, RenderContext renderContext, ComponentRegistry registry) {
    super(node, globalContext, renderContext);
    this.registry = registry;
  }

  @Override
  public String getTagName() {
    return "mj-group";
  }

  @Override
  public Map<String, String> getDefaultAttributes() {
    return DEFAULTS;
  }

  @Override
  public String render() {
    String direction = getAttribute("direction", "ltr");

    String widthSpec = renderContext.getColumnWidthSpec();
    String responsiveClass = buildResponsiveClass(widthSpec);

    registerMediaQuery(responsiveClass, widthSpec);

    HtmlBuilder html = new HtmlBuilder();
    ColumnLayout layout = new ColumnLayout(node, globalContext, renderContext, registry);
    String background = getAttribute("background-color", "");
    String bgcolor = "none".equals(background) ? "" : attrs("bgcolor", escapeAttr(background));
    html.wrap("div", attrs("class", responsiveClass + " mj-outlook-group-fix", "style", buildOuterStyle(direction)),
      () -> layout.renderGroup(html, bgcolor));

    return html.toString();
  }

  private String buildOuterStyle(String direction) {
    Map<String, String> styles = new LinkedHashMap<>();
    styles.put("font-size", "0");
    styles.put("line-height", "0");
    styles.put("text-align", "left");
    styles.put("display", "inline-block");
    styles.put("width", "100%");
    styles.put("direction", direction);
    addIfPresent(styles, "background-color");
    addIfPresent(styles, "vertical-align");
    return buildStyle(styles);
  }
}
