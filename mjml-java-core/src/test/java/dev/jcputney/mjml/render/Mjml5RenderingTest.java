
package dev.jcputney.mjml.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jcputney.mjml.MjmlConfiguration;
import dev.jcputney.mjml.MjmlRenderer;
import dev.jcputney.mjml.MjmlVersion;
import dev.jcputney.mjml.css.HtmlDocumentParser;
import dev.jcputney.mjml.css.HtmlElement;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** HTML rendering cases from mjmlio/mjml v5.4.1, packages/mjml/test. */
class Mjml5RenderingTest {
  private static final MjmlConfiguration V4 = MjmlConfiguration.builder().mjmlVersion(MjmlVersion.V4).build();
  private static final String PAIR = "<mj-column/><mj-column/>";

  private String body(String children) {
    return MjmlRenderer.render("<mjml><mj-body>" + children + "</mj-body></mjml>").html();
  }

  private String column(String content) {
    return "<mj-section><mj-column>" + content + "</mj-column></mj-section>";
  }

  @Test
  void versionDefaultsToV5AndV4SurvivesCopying() {
    assertEquals(MjmlVersion.V5, MjmlConfiguration.defaults().getMjmlVersion());
    assertNotEquals(MjmlConfiguration.defaults(), V4);
    assertEquals(V4, V4.toBuilder().build());
    String input = "<mjml><mj-body css-class='email'><mj-section gutter='4%'>" + PAIR
      + "</mj-section></mj-body></mjml>";
    String html = MjmlRenderer.render(input).html();
    assertTrue(html.contains("mj-column-gutter"));
    assertTrue(html.contains("<body class=\"email\""));
    String legacy = MjmlRenderer.render(input, V4).html();
    assertFalse(legacy.contains("mj-column-gutter"));
    assertTrue(legacy.contains("aria-roledescription=\"email\" class=\"email\""));
    assertEquals(html, MjmlRenderer.render(input).html());
  }

  @Test
  void outlookRoundsColumnWidthsAndAccordionTargetsCheckboxes() {
    String html = body("<mj-section><mj-column width='33.33%'><mj-accordion><mj-accordion-element>"
      + "<mj-accordion-title>Q</mj-accordion-title><mj-accordion-text>A</mj-accordion-text>"
      + "</mj-accordion-element></mj-accordion></mj-column></mj-section>");
    assertTrue(html.contains("vertical-align:top;width:200px;"));
    assertTrue(html.contains(".mj-accordion-checkbox[type=\"checkbox\"]+* .mj-accordion-title"));
    assertTrue(html.contains(".mj-accordion-checkbox:checked+* .mj-accordion-content"));
  }

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "padding='0'|600", "padding='0 20px'|560", "padding='0 10px 0 30px'|560",
      "padding='20px'|560", "padding='0 50px 0 50px'|500",
      "padding-left='30px' padding-right='10px'|560",
      "padding='20px' padding-left='35px' padding-right='10px'|555",
      "padding='0 400px'|-200"
  })
  void heroInnerOutlookTable(String padding, int width) {
    String html = body("<mj-hero " + padding + "><mj-text>Hero</mj-text></mj-hero>");
    assertTrue(html.contains("<table border=\"0\" cellpadding=\"0\" cellspacing=\"0\" style=\"width:"
      + width + "px;\" width=\"" + width + "\" >"));
  }

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "horizontal|''|''|0|0",
      "horizontal|''|2px solid red|2px solid red|0",
      "horizontal|1px solid #ccc|''|1px solid #ccc|1px solid #ccc",
      "horizontal|1px solid #ccc|3px dashed #000|3px dashed #000|1px solid #ccc",
      "vertical|1px solid #ccc|2px solid red|2px solid red|1px solid #ccc"
  })
  void socialIconBorders(String mode, String parent, String child, String first, String second) {
    String html = body(column("<mj-social mode='" + mode + "'" + border(parent) + ">"
      + "<mj-social-element name='facebook'" + border(child) + ">One</mj-social-element>"
      + "<mj-social-element name='linkedin'>Two</mj-social-element></mj-social>"));
    List<String> styles = HtmlDocumentParser.parse(html).allDescendants().stream()
      .filter(e -> "img".equals(e.getTagName())).map(HtmlElement::getStyle).toList();
    assertEquals(2, styles.size());
    assertTrue(styles.get(0).contains("border:" + first + ";"));
    assertTrue(styles.get(1).contains("border:" + second + ";"));
  }

  private String border(String value) {
    return value.isEmpty() ? "" : " border='" + value + "'";
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "<mj-button border-radius='R'>OK</mj-button>", "<mj-image src='a.png' border-radius='R'/>",
      "<mj-hero border-radius='R'><mj-text>Hero</mj-text></mj-hero>",
      "<mj-section border-radius='R'><mj-column border-radius='R'/></mj-section>",
      "<mj-section><mj-column padding='20px' inner-border-radius='R'><mj-text>X</mj-text></mj-column></mj-section>",
      "<mj-social border-radius='R'><mj-social-element name='facebook' border-radius='R'>FB</mj-social-element></mj-social>",
      "<mj-carousel border-radius='R'><mj-carousel-image src='a.png' border-radius='R'/></mj-carousel>",
      "<mj-carousel><mj-carousel-image src='a.png' tb-border-radius='R'/></mj-carousel>",
      "<mj-carousel tb-border-radius='R'><mj-carousel-image src='a.png'/></mj-carousel>"
  })
  void complexRadiusValues(String template) {
    String content = template.startsWith("<mj-section") || template.startsWith("<mj-hero") ? template : column(
      template);
    for (String radius : List.of("10px", "10% 20%", "10px 20px 30px", "10px 20% 30px 40%",
      "100px 50px 100px 50px / 50px 50px 50px 50px")) {
      String html = body(content.replace("'R'", "'" + radius + "'"));
      assertTrue(html.contains("border-radius:" + radius + ";"), radius);
    }
  }

  @Test
  void guttersStackVerticallyOnMobileAndUsePixelsInOutlook() {
    String html = body("<mj-section gutter='4%'>" + PAIR + "</mj-section>");
    assertTrue(html.contains(".mj-column-per-48 { width:48% !important; max-width: 48%; }"));
    assertTrue(html.contains(".mj-column-gutter-2-1-per-4 { padding: 0% 2% 0% 0% !important; }"));
    assertTrue(html.contains(".mj-column-gutter-2-2-per-4 { padding: 0% 0% 0% 2% !important; }"));
    assertTrue(html.contains("width:300px;padding:0px 12px 0px 0px;"));
    assertTrue(html.contains("width:100%;padding:0% 0% 2% 0%;"));
    assertTrue(html.contains("width:100%;padding:2% 0% 0% 0%;"));
  }

  @Test
  void rtlAndLtrRulesStaySeparate() {
    String html = body("<mj-section gutter='4%'>" + PAIR + "</mj-section>"
      + "<mj-section direction='rtl' gutter='4%'>" + PAIR + "</mj-section>");
    assertTrue(html.contains(".mj-column-gutter-2-1-per-4 { padding: 0% 2% 0% 0%"));
    assertTrue(html.contains(".mj-column-gutter-2-1-per-4-rtl { padding: 0% 0% 0% 2%"));
  }

  @Test
  void groupsNeverStack() {
    String html = body("<mj-section gutter='4%'><mj-group>" + PAIR + "</mj-group></mj-section>");
    assertTrue(html.contains("width:48%;padding:0% 2% 0% 0%;"));
    assertTrue(html.contains("width:48%;padding:0% 0% 0% 2%;"));
    assertFalse(html.contains(".mj-column-gutter-"));
  }

  @Test
  void fullWidthRtlSection() {
    String html = body(
      "<mj-section full-width='full-width' border='10px solid black' padding='4%' direction='rtl' gutter='4%'>"
        + PAIR + "</mj-section>");
    assertTrue(html.contains("mj-column-per-48 mj-column-gutter-2-2-per-4-rtl"));
    assertTrue(html.contains(".mj-column-gutter-2-2-per-4-rtl { padding: 0% 2% 0% 0%"));
  }

  @Test
  void groupDirectionOverridesSection() {
    String html = body("<mj-section padding='24px' gutter='24px' direction='rtl'><mj-group direction='ltr'>"
      + PAIR + "<mj-column/></mj-group></mj-section>");
    assertTrue(html.contains("mj-column-per-30-434783 mj-column-gutter-3-1-per-4-347826 mj-outlook-group-fix"));
    assertFalse(html.contains("per-4-347826-rtl"));
  }

  @Test
  void columnStyleDoesNotChangeSectionGutter() {
    String html = body("<mj-section gutter='4%' padding='4%'><mj-column direction='rtl' padding='20px' "
      + "border='4px solid black' inner-border='2px solid red'/>" + PAIR + "</mj-section>");
    assertTrue(html.contains("mj-column-per-30-666667 mj-column-gutter-3-1-per-4 mj-outlook-group-fix"));
  }

  @ParameterizedTest
  @CsvSource(delimiter = '|', value = {
      "2%|4%|120px 120px 120px 120px|px-111 px-111 px-111 px-111|px-12|0px 6px 0px 0px",
      "20px|0|250px 250px|px-240 px-240|px-20|0px 10px 0px 0px",
      "15px|0|auto auto auto|per-31-666667 per-31-666667 per-31-666667|per-2-5|0% 1.25% 0% 0%",
      "10px|0|60% 40%|per-59-166667 per-39-166667|per-1-666667|0% 0.833333% 0% 0%",
      "3%|0|300px 200px|px-291 px-191|px-18|0px 9px 0px 0px",
      "4%|4%|200px 200px 200px|px-185 px-184 px-184|px-24|0px 12px 0px 0px",
      "3.9%|4%|200px 200px 200px|px-185 px-185 px-184|px-23|0px 12px 0px 0px",
      "5%|0|auto auto|per-47-5 per-47-5|per-5|0% 2.5% 0% 0%"
  })
  void gutterUnitsAndRounding(String gap, String padding, String widths, String expected, String token, String first) {
    StringBuilder section = new StringBuilder("<mj-section gutter='" + gap + "' padding='" + padding + "'>");
    for (String width : widths.split(" ")) {
      section.append(width.equals("auto") ? "<mj-column/>" : "<mj-column width='" + width + "'/>");
    }
    String html = body(section + "</mj-section>");
    String[] classes = expected.split(" ");
    String prefix = "mj-column-gutter-" + classes.length + "-";
    for (int i = 0; i < classes.length; i++) {
      assertTrue(html.contains("mj-column-" + classes[i] + " " + prefix + (i + 1) + "-" + token));
    }
    assertTrue(html.contains("." + prefix + "1-" + token + " { padding: " + first + " !important; }"));
    if (token.equals("px-23")) {
      assertTrue(html.contains("padding: 0px 12px 0px 11px !important;"));
    }
  }
}
