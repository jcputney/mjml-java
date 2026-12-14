
package dev.jcputney.mjml.render;

import dev.jcputney.mjml.css.CssInliner;
import dev.jcputney.mjml.util.HtmlTagScanner;
import java.util.List;

/** Applies MJML inline styles and reproduces MJML v4 serialization even when no selector matches. */
final class InlineCss {

  private InlineCss() {
  }

  static String apply(String html, List<String> styles) {
    if (styles.isEmpty()) {
      return html;
    }
    String styled = CssInliner.inlineAdditionalOnly(html, String.join("\n", styles) + "\n");
    // Style insertion changes tag offsets. Scan the final markup, leaving text and Outlook VML intact.
    StringBuilder output = new StringBuilder(styled.length());
    int pos = 0;
    while (pos < styled.length()) {
      int start = styled.indexOf('<', pos);
      if (start < 0) {
        break;
      }
      output.append(styled, pos, start);
      int commentEnd = HtmlTagScanner.skipComment(styled, start);
      if (commentEnd != start) {
        output.append(styled, start, commentEnd);
        pos = commentEnd;
      } else {
        pos = HtmlTagScanner.appendInlinedTag(styled, start, output);
      }
    }
    return output.append(styled, pos, styled.length()).toString();
  }
}
