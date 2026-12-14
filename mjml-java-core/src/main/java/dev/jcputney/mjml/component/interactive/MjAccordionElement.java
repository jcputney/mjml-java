
package dev.jcputney.mjml.component.interactive;

import dev.jcputney.mjml.component.BaseComponent;
import dev.jcputney.mjml.component.BodyComponent;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.util.HtmlBuilder;
import java.util.Map;
import static dev.jcputney.mjml.util.HtmlBuilder.attrs;

/**
 * A single accordion item ({@code <mj-accordion-element>}). Renders a label with a hidden checkbox,
 * followed by a div containing the title and collapsible content div, all using the CSS checkbox
 * hack.
 */
public class MjAccordionElement extends BodyComponent {

  static final Map<String, String> DEFAULTS = Map.ofEntries(
    Map.entry("background-color", ""),
    Map.entry("border", ""),
    Map.entry("css-class", ""),
    Map.entry("font-family", ""),
    Map.entry("icon-align", ""),
    Map.entry("icon-color", ""),
    Map.entry("icon-height", ""),
    Map.entry("icon-position", ""),
    Map.entry("icon-unwrapped-alt", ""),
    Map.entry("icon-unwrapped-url", ""),
    Map.entry("icon-width", ""),
    Map.entry("icon-wrapped-alt", ""),
    Map.entry("icon-wrapped-url", ""));

  private final ComponentRegistry registry;

  public MjAccordionElement(
    MjmlNode node, GlobalContext globalContext, RenderContext renderContext, ComponentRegistry registry) {
    super(node, globalContext, renderContext);
    this.registry = registry;
  }

  @Override
  public String getTagName() {
    return "mj-accordion-element";
  }

  @Override
  public Map<String, String> getDefaultAttributes() {
    return DEFAULTS;
  }

  @Override
  public String render() {
    String fontFamily = getAttribute("font-family", "");
    String labelStyle = buildStyle(orderedMap("font-size", "13px", "font-family", fontFamily));

    String cellStyle = buildStyle(orderedMap("padding", "0px", "background-color", getAttribute("background-color")));
    HtmlBuilder html = new HtmlBuilder();
    html.wrap("tr",
      () -> html.wrap("td", attrs("style", cellStyle),
        () -> html.wrap("label", attrs("class", "mj-accordion-element", "style", labelStyle), () -> {
          // Hidden checkbox — only rendered in non-MSO/IE clients
          html.notMsoIE(() -> html.selfClose("input",
            attrs("class", "mj-accordion-checkbox", "type", "checkbox", "style", "display:none;")));

          html.wrap("div", () -> {
            html.wrap("div", attrs("class", "mj-accordion-title"),
              () -> renderSlot(html, "mj-accordion-title", 0));
            for (MjmlNode raw : node.getChildrenByTag("mj-raw")) {
              if (registry.createComponent(raw, globalContext, renderContext) instanceof BodyComponent body) {
                html.rawVerbatim(body.render());
              }
            }
            html.wrap("div", attrs("class", "mj-accordion-content"),
              () -> renderSlot(html, "mj-accordion-text", 1));
          });
        })));

    return html.toString();
  }

  private void renderSlot(HtmlBuilder html, String tag, int index) {
    RenderContext childContext = renderContext.withPosition(index, index == 0, index == 1);
    BaseComponent component = registry.createComponent(node.childOrEmpty(tag), globalContext, childContext);
    if (component instanceof BodyComponent bodyComponent) {
      html.rawVerbatim(bodyComponent.render());
    }
  }
}
