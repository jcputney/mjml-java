
package dev.jcputney.mjml.component.body;

import dev.jcputney.mjml.component.BodyComponent;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.util.ColumnWidthCalculator;
import dev.jcputney.mjml.util.CssUnitParser;
import dev.jcputney.mjml.util.HtmlBuilder;
import java.util.Set;

/** Keeps responsive widths, column positions and Outlook cells in the same order. */
record ColumnLayout(MjmlNode parent, GlobalContext global, RenderContext context, ComponentRegistry registry) {

  private static final Set<String> SECTION_COLUMNS = Set.of("mj-column", "mj-group");
  private static final Set<String> GROUP_COLUMNS = Set.of("mj-column");

  @FunctionalInterface
  interface CellOpening {
    String open(MjmlNode child, double width);
  }

  String renderSection(double width, CellOpening cell) {
    HtmlBuilder html = new HtmlBuilder();
    render(html, width, false, cell);
    return html.toString();
  }

  void renderGroup(HtmlBuilder html) {
    render(html, context.getContainerWidth(), true, (child, width) -> "<td style=\"vertical-align:top;width:"
      + CssUnitParser.formatInt(width) + "px;\" >");
  }

  private void render(HtmlBuilder html, double width, boolean group, CellOpening cell) {
    Set<String> tags = group ? GROUP_COLUMNS : SECTION_COLUMNS;
    var children = parent.getChildren();
    var columns = children.stream().filter(child -> tags.contains(child.getTagName())).toList();
    // Sections give automatic columns equal shares. Groups divide the remaining space.
    double[] widths = ColumnWidthCalculator.calculatePixelWidths(columns, width, !group);
    String[] specs = ColumnWidthCalculator.calculateWidthSpecs(columns);

    // Adjacent cells share one conditional block. Flush it before any raw child.
    String pending = group ? "<table border=\"0\" cellpadding=\"0\" cellspacing=\"0\" role=\"presentation\" ><tr>" :
      "<table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\"><tr>";
    int index = 0;
    boolean hasRaw = false;
    for (MjmlNode child : children) {
      if ("mj-raw".equals(child.getTagName())) {
        hasRaw = true;
        if (!pending.isEmpty()) {
          html.mso(pending);
          pending = "";
        }
        renderChild(html, child, context);
      } else if (tags.contains(child.getTagName())) {
        html.mso(pending + cell.open(child, widths[index]));
        pending = "</td>";
        RenderContext column = context.withColumnWidth(widths[index], specs[index])
          .withPosition(index, index == 0, index == columns.size() - 1);
        renderChild(html, child, group ? column.withInsideGroup(true) : column);
        index++;
      }
    }
    if (!group || index > 0 || hasRaw) {
      html.mso(pending + "</tr></table>");
    }
  }

  private void renderChild(HtmlBuilder html, MjmlNode child, RenderContext childContext) {
    if (registry.createComponent(child, global, childContext) instanceof BodyComponent body) {
      html.rawVerbatim(body.render());
    }
  }
}
