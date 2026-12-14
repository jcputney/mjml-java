
package dev.jcputney.mjml.component.interactive;

import static org.junit.jupiter.api.Assertions.*;

import dev.jcputney.mjml.MjmlRenderResult;
import dev.jcputney.mjml.MjmlRenderer;
import org.junit.jupiter.api.Test;

/** Tests that mj-hero defaults to fixed-height mode, matching the official MJML spec. */
class MjHeroDefaultModeTest {

  @Test
  void defaultModeIsFixedHeight() {
    String mjml =
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-hero background-url="https://example.com/bg.jpg"
                     background-height="400px" background-width="600px">
              <mj-text>Hero content</mj-text>
            </mj-hero>
          </mj-body>
        </mjml>
        """;

    MjmlRenderResult result = MjmlRenderer.render(mjml);
    assertNotNull(result);
    String html = result.html();

    assertFalse(html.contains("mso-padding-bottom-alt:0;"));
    assertTrue(html.contains("vertical-align:top;height:0px;"));
    assertEquals(MjmlRenderer.render(mjml.replace("<mj-hero ", "<mj-hero mode='fixed-height' ")).html(), html);
  }

  @Test
  void explicitFixedHeightModeStillWorks() {
    String mjml =
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-hero mode="fixed-height" height="400px"
                     background-url="https://example.com/bg.jpg">
              <mj-text>Hero content</mj-text>
            </mj-hero>
          </mj-body>
        </mjml>
        """;

    MjmlRenderResult result = MjmlRenderer.render(mjml);
    assertNotNull(result);
    assertTrue(result.html().contains("Hero content"));
  }

  @Test
  void explicitFluidHeightModeWorks() {
    String mjml =
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-hero mode="fluid-height"
                     background-url="https://example.com/bg.jpg"
                     background-height="400px" background-width="600px">
              <mj-text>Hero content</mj-text>
            </mj-hero>
          </mj-body>
        </mjml>
        """;

    MjmlRenderResult result = MjmlRenderer.render(mjml);
    assertNotNull(result);
    assertTrue(result.html().contains("Hero content"));
  }
}
