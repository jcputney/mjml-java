
package dev.jcputney.mjml.component.body;

import dev.jcputney.mjml.util.CssUnitParser;

/** The desktop, stacked and Outlook representations of one MJML 5 column gap. */
record ColumnGutter(String widthSpec, String className, String desktopPadding,
                    String mobilePadding, String outlookPadding, String groupWidth) {

  static ColumnGutter calculate(String gap, String spec, double container, int count, int index, boolean rtl) {
    if (gap == null || !(gap.endsWith("px") || gap.endsWith("%")) || container <= 0) {
      return null;
    }
    double pixels = CssUnitParser.toPixels(gap, container);
    double original = CssUnitParser.parsePx(spec, Double.NaN);
    if (!Double.isFinite(pixels) || pixels < 0 || !Double.isFinite(original)) {
      return null;
    }
    double percent = pixels * 100 / container;
    boolean px = spec.endsWith("px");
    double gutter = px ? pixels : percent;
    double width = Math.max(0, round(original - gutter * (count - 1) / count));
    if (px) {
      // Distribute leftover pixels among the first columns to preserve total width.
      double floor = Math.floor(width);
      width = floor + (index < Math.round(count * (width - floor)) ? 1 : 0);
    }
    String token = px ? "px-" + Math.round(pixels) : "per-" + number(percent).replace('.', '-');
    String name = "mj-column-gutter-" + count + "-" + (index + 1) + "-" + token + (rtl ? "-rtl" : "");
    boolean first = index == 0;
    boolean last = index == count - 1;
    String half = number(percent / 2);
    String mobile = (first ? "0" : half) + "% 0% " + (last ? "0" : half) + "% 0%";
    String outlook = horizontal(pixels, true, first, last, rtl);
    String desktop = px ? outlook : horizontal(percent, false, first, last, rtl);
    return new ColumnGutter(number(width) + (px ? "px" : ""), name, desktop, mobile, outlook,
      number(px ? width * 100 / container : width) + "%");
  }

  private static String horizontal(double gap, boolean px, boolean first, boolean last, boolean rtl) {
    String unit = px ? "px" : "%";
    double half = px ? Math.round(gap) / 2.0 : gap / 2;
    String before = first ? "0" : number(px ? Math.floor(half) : half);
    String after = last ? "0" : number(px ? Math.ceil(half) : half);
    return "0" + unit + " " + (rtl ? before : after) + unit + " 0" + unit + " " + (rtl ? after : before) + unit;
  }

  private static double round(double value) {
    return Math.round(value * 1_000_000) / 1_000_000.0;
  }

  private static String number(double value) {
    return CssUnitParser.formatPxWidth(round(value));
  }
}
