
package dev.jcputney.mjml.component.interactive;

import static dev.jcputney.mjml.util.HtmlBuilder.attrs;

import dev.jcputney.mjml.component.BodyComponent;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.util.CssUnitParser;
import dev.jcputney.mjml.util.HtmlBuilder;
import java.util.Map;

/**
 * The accordion text component ({@code <mj-accordion-text>}). Renders the collapsible content body
 * of an accordion element as a table with configurable text styling.
 */
public class MjAccordionText extends BodyComponent {

  private static final Map<String, String> DEFAULTS = Map.ofEntries(
    Map.entry("background-color", ""),
    Map.entry("color", ""),
    Map.entry("font-family", "Ubuntu, Helvetica, Arial, sans-serif"),
    Map.entry("font-size", "13px"),
    Map.entry("font-weight", ""),
    Map.entry("letter-spacing", ""),
    Map.entry("line-height", "1"),
    Map.entry("padding", "16px"),
    Map.entry("padding-bottom", ""),
    Map.entry("padding-left", ""),
    Map.entry("padding-right", ""),
    Map.entry("padding-top", ""));

  public MjAccordionText(MjmlNode node, GlobalContext globalContext, RenderContext renderContext) {
    super(node, globalContext, renderContext);
  }

  @Override
  public String getTagName() {
    return "mj-accordion-text";
  }

  @Override
  public Map<String, String> getDefaultAttributes() {
    return DEFAULTS;
  }

  @Override
  public String render() {
    String backgroundColor = getAttribute("background-color", "");
    String color = getAttribute("color", "");
    String fontFamily = node.getAttribute("font-family") != null ? getAttribute("font-family") : resolveAncestorAttr(
      "font-family", getAttribute("font-family"));
    String fontSize = getAttribute("font-size", "13px");
    String lineHeight = getAttribute("line-height", "1");
    String padding = getAttribute("padding", "16px");

    // Border comes from the accordion ancestor (via full cascade)
    String border = resolveAncestorAttr("border", "2px solid black");

    // Collapse whitespace in text content
    String content = sanitizeContent(
      CssUnitParser.WHITESPACE.matcher(node.getInnerHtml().trim()).replaceAll(" "));

    String tableStyle = buildStyle(orderedMap("width", "100%", "border-bottom", border));
    String tdStyle = buildStyle(orderedMap(
      "background", backgroundColor,
      "font-size", fontSize,
      "font-family", fontFamily,
      "font-weight", getAttribute("font-weight"),
      "letter-spacing", getAttribute("letter-spacing"),
      "line-height", lineHeight,
      "color", color,
      "padding", padding,
      "padding-bottom", getAttribute("padding-bottom"),
      "padding-left", getAttribute("padding-left"),
      "padding-right", getAttribute("padding-right"),
      "padding-top", getAttribute("padding-top")));

    HtmlBuilder html = new HtmlBuilder();
    html.wrap("table", attrs("cellspacing", "0", "cellpadding", "0", "style", tableStyle),
      () -> html.wrap("tbody",
        () -> html.wrap("tr", () -> html.openInline("td", attrs("class", escapeAttr(getAttribute("css-class")), "style",
          tdStyle))
          .text(" " + content + " ")
          .closeInlineLn("td"))));

    return html.toString();
  }

  private String resolveAncestorAttr(String name, String fallback) {
    return AccordionHelper.resolveAncestorAttr(node, name, globalContext, fallback);
  }
}
