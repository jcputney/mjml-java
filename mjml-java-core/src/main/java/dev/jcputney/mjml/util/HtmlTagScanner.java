
package dev.jcputney.mjml.util;

/** Shared recognition of comments and quoted tag syntax for CSS parsing and MJML serialization. */
public final class HtmlTagScanner {

  private HtmlTagScanner() {
  }

  /** Returns the position after a comment, or the input position if no comment starts there. */
  public static int skipComment(String html, int start) {
    if (!html.startsWith("<!--", start)) {
      return start;
    }
    int end = html.indexOf("-->", start + 4);
    return end < 0 ? html.length() : end + 3;
  }

  /** Finds the closing angle bracket outside quotes, or -1 for an unfinished tag. */
  public static int findTagEnd(String html, int start) {
    return scan(html, start, null);
  }

  /** Writes a tag with MJML v4 empty attributes and closing syntax, returning the next input position. */
  public static int appendInlinedTag(String html, int start, StringBuilder output) {
    int mark = output.length();
    int end = scan(html, start, output);
    if (end < 0) {
      // Preserve an incomplete raw tag verbatim, including any attributes already scanned.
      output.setLength(mark);
      output.append(html, start, html.length());
      return html.length();
    }
    return end + 1;
  }

  private static int scan(String html, int start, StringBuilder output) {
    int copyFrom = start;
    for (int i = start + 1; i < html.length(); i++) {
      char ch = html.charAt(i);
      if (ch == '"' || ch == '\'') {
        i = html.indexOf(ch, i + 1);
        if (i < 0) {
          return -1;
        }
      } else if (ch == '>') {
        if (output != null) {
          output.append(html, copyFrom, i + 1);
        }
        return i;
      } else if (output != null && ch == ' ') {
        if (html.startsWith(" style=\"\"", i) || html.startsWith(" alt=\"\"", i)) {
          int equals = html.indexOf('=', i);
          output.append(html, copyFrom, equals);
          copyFrom = equals + 3;
          i = copyFrom - 1;
        } else if (html.startsWith(" />", i)) {
          output.append(html, copyFrom, i).append('>');
          return i + 2;
        }
      }
    }
    return -1;
  }
}
