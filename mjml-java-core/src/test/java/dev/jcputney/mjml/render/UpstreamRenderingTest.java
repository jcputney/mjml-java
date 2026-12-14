
package dev.jcputney.mjml.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jcputney.mjml.MjmlConfiguration;
import dev.jcputney.mjml.MjmlRenderer;
import dev.jcputney.mjml.MjmlVersion;
import dev.jcputney.mjml.css.HtmlDocumentParser;
import dev.jcputney.mjml.css.HtmlElement;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.EnumSource;

/** Rendering contracts from mjmlio/mjml v4.18.0, packages/mjml/test. */
@ParameterizedClass
@EnumSource(MjmlVersion.class)
class UpstreamRenderingTest {
  private final MjmlConfiguration config;

  UpstreamRenderingTest(MjmlVersion version) {
    config = MjmlConfiguration.builder().mjmlVersion(version).build();
  }

  private String render(String input) {
    return MjmlRenderer.render(input, config).html();
  }

  private String body(String children) {
    return render("<mjml><mj-body>" + children + "</mj-body></mjml>");
  }

  private String column(String children) {
    return body("<mj-section><mj-column>" + children + "</mj-column></mj-section>");
  }

  @Test
  void carouselCapsAutomaticThumbnailWidths() {
    String html = column("<mj-carousel><mj-carousel-image src='a.png'/><mj-carousel-image src='b.png'/></mj-carousel>");
    assertEquals(2, html.split("width=\"110\"", -1).length - 1);
  }

  @Test
  void navbarUsesConfiguredAlignmentInOutlook() {
    String html = column("<mj-navbar align='right'><mj-navbar-link href='/'>Home</mj-navbar-link></mj-navbar>");
    assertTrue(html.contains("cellspacing=\"0\" align=\"right\"><tr>"));
  }

  @Test
  void accordionSuppliesBothCellsForEmptyElement() {
    String html = column("<mj-accordion><mj-accordion-element/></mj-accordion>");
    assertEquals(1, byClass(html, "mj-accordion-title").size());
    assertEquals(1, byClass(html, "mj-accordion-content").size());
    assertTrue(html.contains("<label class=\"mj-accordion-element\" style=\"font-size:13px;\">"));
  }

  @Test
  void heroUsesBackgroundDimensionsForOutlook() {
    String html = body("<mj-hero height='240px' background-height='300px' background-width='700px'/>");
    String image = html.substring(html.indexOf("<v:image")).split(">", 2)[0];
    assertTrue(image.contains("height:300px;"));
    assertTrue(image.contains("width:700px;"));
  }

  @Test
  void carouselKeepsImageRelAndUsesTargetOverrideOnlyOnThumbnail() {
    String html = column(
      "<mj-carousel><mj-carousel-image src='a.png' href='https://example.org' rel='nofollow' target='_self'/></mj-carousel>");
    assertTrue(html.contains("href=\"#1\" target=\"_self\""));
    assertTrue(html.contains("href=\"https://example.org\" rel=\"nofollow\" target=\"_blank\""));
  }

  @Test
  void backgroundAxesOverrideJustOneCoordinate() {
    String html = body("<mj-wrapper background-url='bg.png' background-position-x='left'>"
      + "<mj-section background-url='section.png' background-position-y='bottom'><mj-column/></mj-section></mj-wrapper>");
    assertTrue(html.contains("background-position:left top;"));
    assertTrue(html.contains("background-position:center bottom;"));
    assertTrue(html.contains("origin=\"0.5, 0\" position=\"0.5, 0\" src=\"bg.png\""));
  }

  @Test
  void singleVerticalPositionLeavesHorizontalAxisCentered() {
    String html = body(
      "<mj-section background-url='bg.png' background-position='top' background-position-y='bottom'><mj-column/></mj-section>");
    assertTrue(html.contains("background-position:center bottom;"));
  }

  @Test
  void wrapperGapAppliesToBackgroundSectionsAfterFirst() {
    String section = "<mj-section background-url='bg.png'><mj-column/></mj-section>";
    String html = body("<mj-wrapper gap='17px'>" + section + section + "</mj-wrapper>");
    assertEquals(1, html.split("max-width:600px;margin-top:17px;", -1).length - 1);
    assertEquals(1, html.split("width:600px;padding-top:17px;", -1).length - 1);
  }

  @Test
  void imageKeepsShorthandBorderOnOppositeSide() {
    String html = column("<mj-image src='x' padding='0' border='10px solid red' border-left='20px solid blue'/>");
    assertTrue(html.contains("width=\"570\" height=\"auto\""));
  }

  @Test
  void heroImageUsesPaddedWidth() {
    String html = body("<mj-hero padding='0 50px'><mj-image src='x' padding='0'/></mj-hero>");
    assertTrue(html.contains("width=\"500\" height=\"auto\""));
  }

  @Test
  void onlyOmittedSocialFontInheritsParent() {
    String social =
      "<mj-social font-family='Roboto'><mj-social-element name='facebook' font-family=''>Follow</mj-social-element></mj-social>";
    String cleared = column(social);
    assertTrue(cleared.contains("font-family:;"));
    assertFalse(cleared.contains("Roboto"));
    assertFalse(cleared.contains("fonts.googleapis.com"));
    String inherited = column(social.replace(" font-family=''", ""));
    assertTrue(inherited.contains("font-family:Roboto;"));
    assertTrue(inherited.contains("fonts.googleapis.com/css?family=Roboto"));
    String overridden = column(social.replace("font-family=''", "font-family='Arial'"));
    assertTrue(overridden.contains("font-family:Arial;"));
    assertFalse(overridden.contains("fonts.googleapis.com/css?family=Roboto"));
  }

  @Test
  void backgroundSectionsRetainOuterClassesAndFullWidthGap() {
    String section = "<mj-section css-class='probe' background-url='bg.png'><mj-column/></mj-section>";
    String full = section.replace("<mj-section ", "<mj-section full-width='full-width' ");
    String html = body("<mj-wrapper gap='17px'>" + section + full + "</mj-wrapper>");
    assertTrue(html.contains("<div class=\"probe\" style=\"background:"));
    assertTrue(html.contains("<table align=\"center\" class=\"probe\" background=\"bg.png\""));
    assertEquals(1, html.split("max-width:600px;margin-top:17px;", -1).length - 1);
    assertEquals(1, html.split("width:600px;padding-top:17px;", -1).length - 1);
    assertEquals(2, html.split("<td class=\"probe-outlook\" width=", -1).length - 1);
    assertEquals(1, byClass(body(section), "probe").size());
  }

  @Test
  void wrappedFullWidthBackgroundRespectsWrapperPaddingAndBorder() {
    String html = body("<mj-wrapper padding='0 40px' border-left='10px solid red'>"
      + "<mj-section full-width='full-width' background-url='bg.png'><mj-column/></mj-section></mj-wrapper>");
    assertTrue(html.contains("max-width:510px;"));
    assertTrue(html.contains("style=\"width:510px;\" width=\"510\""));
  }

  @Test
  void heroPercentagePaddingUsesNumericPartForLayout() {
    for (String padding : List.of("padding='10%'", "padding='5% 15%' padding-top='15%' padding-right='5%'")) {
      String html = body("<mj-hero height='200px' " + padding + "><mj-image src='x' padding='0'/></mj-hero>");
      assertTrue(html.contains("height=\"180\""));
      assertTrue(html.contains("width=\"580\" height=\"auto\""));
      int width = config.getMjmlVersion() == MjmlVersion.V5 ? 580 : 600;
      assertTrue(html.contains("cellspacing=\"0\" style=\"width:" + width + "px;\" width=\"" + width + "\""));
    }
  }

  @Test
  void socialElementTagFontPrecedesParentAndItsDefault() {
    for (String parent : List.of("", "font-family='Roboto'")) {
      String html = render(
        "<mjml><mj-head><mj-attributes><mj-social-element font-family='Arial'/></mj-attributes></mj-head>"
          + "<mj-body><mj-section><mj-column><mj-social " + parent + "><mj-social-element name='facebook'>Follow"
          + "</mj-social-element></mj-social></mj-column></mj-section></mj-body></mjml>");
      assertTrue(html.contains("font-family:Arial;"));
      assertFalse(html.contains("fonts.googleapis.com"));
    }
  }

  private String socialWithDefaults(String defaults, String parent, String child) {
    return render("<mjml><mj-head><mj-attributes>" + defaults + "</mj-attributes></mj-head>"
      + "<mj-body><mj-section><mj-column><mj-social " + parent + "><mj-social-element name='facebook' " + child
      + ">Follow</mj-social-element></mj-social></mj-column></mj-section></mj-body></mjml>");
  }

  @Test
  void childSocialStylesPrecedeParent() {
    String html = socialWithDefaults("<mj-class name='accent' font-weight='bold' border='3px solid red'/>"
      + "<mj-social-element font-style='italic'/>", "font-weight='normal' font-style='normal' border='1px solid blue'",
      "mj-class='accent'");
    assertTrue(html.contains("font-weight:bold;font-style:italic;"));
    assertEquals(config.getMjmlVersion() == MjmlVersion.V5, html.contains("border:3px solid red;"));
  }

  @Test
  void socialFontQuotesAreEscapedOnce() {
    for (String link : List.of("", "href='https://example.org'")) {
      String html = socialWithDefaults("<mj-class name='quoted' font-family='\"Open Sans\", Arial'/>", "",
        "mj-class='quoted' " + link);
      assertTrue(html.contains("font-family:&quot;Open Sans&quot;, Arial;"));
    }
  }

  @Test
  void emptyParentFontClearsSocialAndAccordionDefaults() {
    String social = socialWithDefaults("", "font-family=''", "");
    String accordion = column(
      "<mj-accordion font-family=''><mj-accordion-element><mj-accordion-title>Title</mj-accordion-title>"
        + "<mj-accordion-text>Text</mj-accordion-text></mj-accordion-element></mj-accordion>");
    for (String html : List.of(social, accordion)) {
      assertTrue(html.contains("font-family:;"));
      assertFalse(html.contains("Ubuntu"));
    }
  }

  private List<HtmlElement> byClass(String html, String name) {
    return HtmlDocumentParser.parse(html).allDescendants().stream()
      .filter(el -> el.getClassNames().contains(name)).toList();
  }

  private List<HtmlElement> accordion(String parent, String element, String title, String text) {
    String html = column("<mj-accordion " + parent + "><mj-accordion-element " + element
      + "><mj-accordion-title " + title + ">Q</mj-accordion-title><mj-accordion-text " + text
      + ">A</mj-accordion-text></mj-accordion-element></mj-accordion>");
    return byClass(html, "probe");
  }

  @Test
  void accordionFontFamily() {
    String attrs = "css-class='probe'";
    var cells = accordion("font-family='serif'", "", attrs, attrs);
    assertEquals(2, cells.size());
    cells.forEach(cell -> assertTrue(cell.getStyle().contains("font-family:serif;")));
    String direct = attrs + " font-family='monospace'";
    cells = accordion("font-family='serif'", "font-family='sans-serif'", direct, direct);
    assertEquals(2, cells.size());
    cells.forEach(cell -> assertTrue(cell.getStyle().contains("font-family:monospace;")));
  }

  @Test
  void accordionPadding() {
    String attrs = "css-class='probe' padding='20px' padding-left='40px' padding-top='40px'"
      + " padding-bottom='40px' padding-right='40px'";
    var cells = accordion("", "", attrs, attrs);
    assertEquals(2, cells.size());
    for (var cell : cells) {
      for (String side : List.of("top", "right", "bottom", "left")) {
        assertTrue(cell.getStyle().contains("padding-" + side + ":40px;"));
      }
    }
  }

  @Test
  void accordionTitleFontWeight() {
    for (String weight : List.of("bold", "700")) {
      var cells = accordion("", "", "css-class='probe' font-weight='" + weight + "'", "");
      assertEquals(1, cells.size());
      assertTrue(cells.get(0).getStyle().contains("font-weight:" + weight + ";"));
    }
  }

  @Test
  void supportedThumbnailsStartHidden() {
    String html = column("<mj-carousel thumbnails='supported'>" + "<mj-carousel-image src='a.jpg'/>".repeat(3)
      + "</mj-carousel>");
    var thumbs = byClass(html, "mj-carousel-thumbnail");
    assertEquals(3, thumbs.size());
    thumbs.forEach(thumb -> assertTrue(thumb.getStyle().contains("display:none;")));
  }

  @Test
  void columnRadiiKeepSeparateBorders() {
    String html = body("<mj-section><mj-column border-radius='50px' inner-border-radius='40px' padding='50px'"
      + " border='5px solid #000' inner-border='5px solid #666'><mj-text>A</mj-text></mj-column></mj-section>");
    for (String radius : List.of("50px", "40px")) {
      assertTrue(HtmlDocumentParser.parse(html).allDescendants().stream().anyMatch(el -> el.getStyle() != null && el
        .getStyle().contains("border-radius:" + radius)
        && el.getStyle().contains("border-collapse:separate")));
    }
  }

  @Test
  void htmlAttributesPreserveRawTemplateOrder() {
    String html = render("""
      <mjml><mj-head><mj-html-attributes>
        <mj-selector path=".text div"><mj-html-attribute name="data-id">42</mj-html-attribute></mj-selector>
        <mj-selector path=".image td"><mj-html-attribute name="data-name">43</mj-html-attribute></mj-selector>
      </mj-html-attributes></mj-head>
      <mj-body><mj-raw>{ if item < 5 }</mj-raw><mj-section><mj-column>
        <mj-raw>{ if item > 10 }</mj-raw><mj-text css-class="text">{ item }</mj-text>
        <mj-raw>{ end if }</mj-raw><mj-text css-class="text">{ item + 1 }</mj-text>
        <mj-image css-class="image" src="image.png"/>
      </mj-column></mj-section><mj-raw>{ end if }</mj-raw></mj-body></mjml>
      """);
    var elements = HtmlDocumentParser.parse(html).allDescendants();
    assertEquals(2, elements.stream().filter(e -> "div".equals(e.getTagName())
      && "42".equals(e.getAttribute("data-id"))).count());
    assertEquals(1, elements.stream().filter(e -> "td".equals(e.getTagName())
      && "43".equals(e.getAttribute("data-name"))).count());
    int pos = -1;
    for (String token : List.of("{ if item < 5 }", "{ if item > 10 }", "{ item }", "{ end if }",
      "{ item + 1 }", "{ end if }")) {
      pos = html.indexOf(token, pos + 1);
      assertTrue(pos >= 0, token);
    }
  }

  @Test
  void commentWhitespace() {
    String comments = "<!-- standard --><br><!--compact--><br><!--     wide     -->";
    String html = column("<mj-text>" + comments + "</mj-text>");
    for (String comment : comments.split("<br>")) {
      assertTrue(html.contains(comment));
    }
  }

  @Test
  void hamburgerIconPadding() {
    String html = column("<mj-navbar hamburger='hamburger' ico-padding='20px' ico-padding-bottom='20px'"
      + " ico-padding-left='30px' ico-padding-right='40px' ico-padding-top='50px'>"
      + "<mj-navbar-link href='/'>Home</mj-navbar-link></mj-navbar>");
    String style = byClass(html, "mj-menu-label").get(0).getStyle();
    for (String value : List.of("bottom:20", "left:30", "right:40", "top:50")) {
      assertTrue(style.contains("padding-" + value + "px;"));
    }
  }

  @Test
  void socialAlignmentWithRightIcon() {
    String html = column("<mj-social mode='vertical'><mj-social-element name='facebook' "
      + "icon-position='right' align='right'css-class='probe'>Text</mj-social-element></mj-social>");
    var row = byClass(html, "probe").get(0);
    assertTrue(row.getChildren().get(0).getStyle().contains("text-align:right;"));
    assertTrue(row.getChildren().get(1).allDescendants().stream().anyMatch(el -> "img".equals(el.getTagName())));
  }

  @Test
  void socialIconHeightAppliesToCellOnly() {
    String html = column("<mj-social icon-height='40px'><mj-social-element name='facebook' css-class='probe'>"
      + "Text</mj-social-element></mj-social>");
    var row = byClass(html, "probe").get(0);
    var image = row.allDescendants().stream().filter(el -> "img".equals(el.getTagName())).findFirst().orElseThrow();
    assertFalse(image.getAttributes().containsKey("height"));
    assertTrue(row.allDescendants().stream().anyMatch(el -> "td".equals(el.getTagName())
      && el.getStyle() != null && el.getStyle().contains("height:40px;")));
  }

  private HtmlElement table(String attrs) {
    String html = column("<mj-table cellpadding='20' " + attrs + "><tr><td>A</td></tr></mj-table>");
    return HtmlDocumentParser.parse(html).allDescendants().stream()
      .filter(el -> "20".equals(el.getAttribute("cellpadding"))).findFirst().orElseThrow();
  }

  @Test
  void nonzeroCellSpacingSeparatesBorders() {
    var table = table("cellspacing='10'");
    assertEquals("10", table.getAttribute("cellspacing"));
    assertTrue(table.getStyle().contains("border-collapse:separate;"));
  }

  @Test
  void tableWidths() {
    for (String width : List.of("100%", "500px", "80%", "auto")) {
      var table = table("width='" + width + "'");
      assertEquals(width.replace("px", ""), table.getAttribute("width"));
      assertTrue(table.getStyle().contains("width:" + width + ";"));
    }
  }

  @Test
  void navbarLinkName() {
    var links = byClass(column("<mj-navbar><mj-navbar-link name='info' href='/'>Home</mj-navbar-link></mj-navbar>"),
      "mj-link");
    assertEquals("info", links.get(0).getAttribute("name"));
  }

  @Test
  void socialRelAppliesToBothLinks() {
    var html = column("<mj-social><mj-social-element name='facebook' rel='nofollow' href='https://example.com'>"
      + "Share</mj-social-element></mj-social>");
    var links = HtmlDocumentParser.parse(html).allDescendants().stream()
      .filter(el -> "a".equals(el.getTagName())).toList();
    assertEquals(2, links.size());
    links.forEach(link -> assertEquals("nofollow", link.getAttribute("rel")));
  }

  @Test
  void heroRadiusOnContentCell() {
    String html = body("<mj-hero mode='fixed-height' height='200px' border-radius='23px'>"
      + "<mj-text>A</mj-text></mj-hero>");
    assertTrue(HtmlDocumentParser.parse(html).allDescendants().stream()
      .anyMatch(el -> "td".equals(el.getTagName()) && el.getStyle() != null
        && el.getStyle().contains("border-radius:23px;")));
  }

  @Test
  void wrapperRadius() {
    String html = body("<mj-wrapper border='1px solid red' border-radius='10px'><mj-section>"
      + "<mj-column><mj-text>Hello</mj-text></mj-column></mj-section></mj-wrapper>");
    assertEquals(2, HtmlDocumentParser.parse(html).allDescendants().stream()
      .filter(el -> el.getStyle() != null && el.getStyle().contains("border-radius:10px")).count());
    assertTrue(html.contains("overflow:hidden;"));
    assertTrue(html.contains("border-collapse:separate;"));
  }

  @Test
  void wrapperGapOnlyBetweenSections() {
    String section = "<mj-section css-class='probe'><mj-column><mj-text>Hello</mj-text></mj-column></mj-section>";
    String html = body("<mj-wrapper gap='20px'>" + section.repeat(3) + "</mj-wrapper>");
    var sections = byClass(html, "probe");
    assertEquals(3, sections.size());
    assertFalse(sections.get(0).getStyle().contains("margin-top"));
    assertTrue(sections.get(1).getStyle().contains("margin-top:20px;"));
    assertTrue(sections.get(2).getStyle().contains("margin-top:20px;"));
    assertEquals(2, html.split("padding-top:20px;", -1).length - 1);
  }

  @Test
  void wrapperGapOnlyPrecedesSections() {
    String section = "<mj-section><mj-column/></mj-section>";
    for (String middle : List.of("<mj-raw>raw</mj-raw>", "<mj-hero><mj-text>hero</mj-text></mj-hero>")) {
      String html = body("<mj-wrapper gap='20px'>" + section + middle + section + "</mj-wrapper>");
      assertEquals(1, html.split("padding-top:20px;", -1).length - 1, middle);
      assertEquals(1, html.split("margin-top:20px;", -1).length - 1, middle);
    }
  }

  @Test
  void socialIconHeightResolvesClassesOnParentAndChild() {
    String head = "<mj-head><mj-attributes><mj-class name='tall' icon-height='40px'/></mj-attributes></mj-head>";
    for (String mode : List.of("horizontal", "vertical")) {
      for (boolean onParent : List.of(true, false)) {
        String attr = " mj-class='tall'";
        String social = "<mj-social mode='" + mode + "' icon-size='20px'" + (onParent ? attr : "") + ">"
          + "<mj-social-element name='facebook'" + (onParent ? "" : attr) + ">Icon</mj-social-element></mj-social>";
        String html = render("<mjml>" + head + "<mj-body><mj-section><mj-column>" + social
          + "</mj-column></mj-section></mj-body></mjml>");
        assertTrue(html.contains("height:40px;vertical-align:middle;width:20px;"), social);
      }
    }
  }

  @Test
  void socialParentHeightOverridesGlobalButChildClassWins() {
    String html = render("""
      <mjml>
        <mj-head><mj-attributes>
          <mj-all icon-height="30px"/>
          <mj-class name="child" icon-height="50px"/>
        </mj-attributes></mj-head>
        <mj-body><mj-section><mj-column>
          <mj-social icon-size="20px" icon-height="40px">
            <mj-social-element name="facebook">One</mj-social-element>
            <mj-social-element name="linkedin" mj-class="child">Two</mj-social-element>
          </mj-social>
        </mj-column></mj-section></mj-body>
      </mjml>
      """);
    assertTrue(html.contains("height:40px;vertical-align:middle;width:20px;"));
    assertTrue(html.contains("height:50px;vertical-align:middle;width:20px;"));
  }

  @Test
  void accordionOnlyInlineChildFontsOverrideInheritedFonts() {
    String html = render("""
      <mjml>
        <mj-head><mj-attributes><mj-class name="child" font-family="Courier"/></mj-attributes></mj-head>
        <mj-body><mj-section><mj-column>
          <mj-accordion font-family="Arial"><mj-accordion-element>
            <mj-accordion-title mj-class="child" css-class="probe">Title</mj-accordion-title>
            <mj-accordion-text mj-class="child" css-class="probe">Text</mj-accordion-text>
          </mj-accordion-element></mj-accordion>
        </mj-column></mj-section></mj-body>
      </mjml>
      """);
    var cells = byClass(html, "probe");
    assertEquals(2, cells.size());
    cells.forEach(cell -> assertTrue(cell.getStyle().contains("font-family:Arial;")));
  }
}
