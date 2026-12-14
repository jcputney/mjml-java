
package dev.jcputney.mjml.component.interactive;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jcputney.mjml.MjmlRenderer;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Tests for the mj-carousel component rendering. */
class MjCarouselTest {

  private String render(String mjml) {
    String html = MjmlRenderer.render(mjml).html();
    assertNotNull(html);
    assertFalse(html.isEmpty());
    return html;
  }

  @Test
  void radioButtonInputsPresent() {
    String html = render(
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-section>
              <mj-column>
                <mj-carousel>
                  <mj-carousel-image src="https://example.com/img1.jpg" />
                  <mj-carousel-image src="https://example.com/img2.jpg" />
                </mj-carousel>
              </mj-column>
            </mj-section>
          </mj-body>
        </mjml>
        """);

    assertTrue(html.contains("type=\"radio\""), "Should contain radio button inputs for carousel navigation");
    assertTrue(html.contains("mj-carousel-radio"), "Should contain carousel radio CSS class");
  }

  @Test
  void carouselCssGenerated() {
    String html = render(
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-section>
              <mj-column>
                <mj-carousel>
                  <mj-carousel-image src="https://example.com/img1.jpg" />
                  <mj-carousel-image src="https://example.com/img2.jpg" />
                </mj-carousel>
              </mj-column>
            </mj-section>
          </mj-body>
        </mjml>
        """);

    assertTrue(html.contains("mj-carousel"), "Should include carousel CSS classes");
    assertTrue(html.contains("<style"), "Should include style tag for carousel CSS");
  }

  @Test
  void multipleImagesRender() {
    String html = render(
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-section>
              <mj-column>
                <mj-carousel>
                  <mj-carousel-image src="https://example.com/slide1.jpg" />
                  <mj-carousel-image src="https://example.com/slide2.jpg" />
                  <mj-carousel-image src="https://example.com/slide3.jpg" />
                </mj-carousel>
              </mj-column>
            </mj-section>
          </mj-body>
        </mjml>
        """);

    assertTrue(html.contains("slide1.jpg"), "Should contain first slide image");
    assertTrue(html.contains("slide2.jpg"), "Should contain second slide image");
    assertTrue(html.contains("slide3.jpg"), "Should contain third slide image");
  }

  @Test
  void firstImageCheckedByDefault() {
    String html = render(
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-section>
              <mj-column>
                <mj-carousel>
                  <mj-carousel-image src="https://example.com/a.jpg" />
                  <mj-carousel-image src="https://example.com/b.jpg" />
                </mj-carousel>
              </mj-column>
            </mj-section>
          </mj-body>
        </mjml>
        """);

    assertTrue(html.contains("checked=\"checked\""), "First radio input should be checked by default");
  }

  @Test
  void navigationTargetsWrapWithinEachCarousel() {
    String image = "<mj-carousel-image src=\"a.jpg\"/>";
    String html = render("<mjml><mj-body><mj-section><mj-column><mj-carousel>" + image
      + "</mj-carousel><mj-carousel>" + image.repeat(3)
      + "</mj-carousel></mj-column></mj-section></mj-body></mjml>");
    var ids = Pattern.compile("id=\"(mj-carousel-[a-zA-Z0-9-]+)-radio-1\"").matcher(html);
    assertTrue(ids.find());
    String single = ids.group(1);
    assertTrue(ids.find());
    String triple = ids.group(1);
    assertFalse(single.equals(triple));
    assertNavigation(html, single, 1, "", 1, 1);
    assertNavigation(html, triple, 1, "+*+*", 3, 2);
    assertNavigation(html, triple, 2, "+*", 1, 3);
    assertNavigation(html, triple, 3, "", 2, 1);
  }

  private void assertNavigation(String html, String id, int slide, String siblings, int previous, int next) {
    String selector = "." + id + "-radio-" + slide + ":checked" + siblings + "+.mj-carousel-content .mj-carousel-";
    assertTrue(html.contains(selector + "image-" + slide));
    assertTrue(html.contains(selector + "previous-" + previous));
    assertTrue(html.contains(selector + "next-" + next));
    for (String direction : new String[] {"previous", "next"}) {
      String label = "<label for=\"" + id + "-radio-" + slide + "\" class=\"mj-carousel-" + direction
        + " mj-carousel-" + direction + "-" + slide + "\">";
      assertTrue(html.contains(label), label);
    }
  }
}
