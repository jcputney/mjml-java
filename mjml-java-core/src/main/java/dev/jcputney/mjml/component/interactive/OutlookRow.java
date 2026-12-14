
package dev.jcputney.mjml.component.interactive;

import dev.jcputney.mjml.util.HtmlBuilder;

/** Coalesces adjacent Outlook cells while leaving raw HTML outside the cells. */
final class OutlookRow {
  private final HtmlBuilder html;
  private String pending;

  OutlookRow(HtmlBuilder html, String table) {
    this.html = html;
    pending = table + "<tr>";
  }

  void cell(String opening, String content) {
    html.mso(pending + opening);
    html.rawVerbatim(content);
    pending = "</td>";
  }

  void raw(String content) {
    if (!pending.isEmpty()) {
      html.mso(pending);
    }
    html.rawVerbatim(content);
    pending = "";
  }

  void close() {
    html.mso(pending + "</tr></table>");
  }
}
