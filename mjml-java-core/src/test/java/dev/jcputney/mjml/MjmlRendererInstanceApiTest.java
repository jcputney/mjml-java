
package dev.jcputney.mjml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests for the {@link MjmlRenderer} instance API: create(), renderTemplate(). */
class MjmlRendererInstanceApiTest {

  private static final String SIMPLE_MJML =
    // language=MJML
    """
      <mjml>
        <mj-body>
          <mj-section>
            <mj-column>
              <mj-text>Hello Instance API</mj-text>
            </mj-column>
          </mj-section>
        </mj-body>
      </mjml>
      """;

  private static final String TITLED_MJML =
    // language=MJML
    """
      <mjml>
        <mj-head>
          <mj-title>Instance Title</mj-title>
        </mj-head>
        <mj-body>
          <mj-section>
            <mj-column>
              <mj-text>Content</mj-text>
            </mj-column>
          </mj-section>
        </mj-body>
      </mjml>
      """;

  // -- create() with defaults --

  @Test
  void createWithDefaultsProducesValidRenderer() {
    MjmlRenderer renderer = MjmlRenderer.create();
    assertNotNull(renderer);
  }

  @Test
  void createWithDefaultsRendersSimpleTemplate() {
    MjmlRenderer renderer = MjmlRenderer.create();
    MjmlRenderResult result = renderer.renderTemplate(SIMPLE_MJML);

    assertNotNull(result);
    assertNotNull(result.html());
    assertTrue(result.html().contains("Hello Instance API"));
    assertTrue(result.html().contains("<!doctype html>"));
  }

  // -- create(config) --

  @Test
  void createWithConfigRendersWithLanguage() {
    MjmlConfiguration config = MjmlConfiguration.builder().language("fr").build();
    MjmlRenderer renderer = MjmlRenderer.create(config);
    MjmlRenderResult result = renderer.renderTemplate(SIMPLE_MJML);

    assertNotNull(result);
    assertTrue(result.html().contains("lang=\"fr\""), "Instance API should respect language configuration");
  }

  @Test
  void rootLanguageSetsBothHtmlAndEmailLanguage() {
    assertLanguage(MjmlRenderer.render("<mjml lang=\"en\"><mj-body/></mjml>"), "en");
  }

  @Test
  void rootLanguageOverridesConfigurationOnlyForThisTemplate() {
    MjmlRenderer renderer = MjmlRenderer.create(MjmlConfiguration.builder().language("fr").build());
    assertLanguage(renderer.renderTemplate("<mjml lang=\"pt-BR\"><mj-body/></mjml>"), "pt-BR");
    assertLanguage(renderer.renderTemplate(SIMPLE_MJML), "fr");
  }

  @Test
  void blankRootLanguageFallsBackToConfigurationAndIgnoresBodyLanguage() {
    MjmlRenderer renderer = MjmlRenderer.create(MjmlConfiguration.builder().language("fr").build());
    assertLanguage(renderer.renderTemplate("<mjml lang=\"  \"><mj-body lang=\"en\"/></mjml>"), "fr");
    assertLanguage(renderer.renderTemplate("<mjml lang=\"\"><mj-body/></mjml>"), "fr");
  }

  @Test
  void blankConfiguredLanguageFallsBackToUndetermined() {
    assertLanguage(MjmlRenderer.render(SIMPLE_MJML, MjmlConfiguration.builder().language("  ").build()), "und");
  }

  @Test
  void rootDirectionOverridesOnlyTheCurrentDocument() {
    MjmlRenderer renderer = MjmlRenderer.create(MjmlConfiguration.builder().direction(Direction.LTR).build());
    assertDirection(renderer.renderTemplate("<mjml dir=\"rtl\"><mj-body/></mjml>"), "rtl");
    assertDirection(renderer.renderTemplate("<mjml dir=\"auto\"><mj-body/></mjml>"), "auto");
    assertDirection(renderer.renderTemplate(SIMPLE_MJML), "ltr");
  }

  @Test
  void invalidOrBlankDirectionUsesConfiguredFallback() {
    MjmlRenderer renderer = MjmlRenderer.create(MjmlConfiguration.builder().direction(Direction.RTL).build());
    assertDirection(renderer.renderTemplate("<mjml dir=\"  \"><mj-body/></mjml>"), "rtl");
    assertDirection(renderer.renderTemplate("<mjml dir=\"invalid\"><mj-body/></mjml>"), "rtl");
    assertDirection(MjmlRenderer.render(SIMPLE_MJML), "auto");
  }

  private static void assertDirection(MjmlRenderResult result, String direction) {
    String attrs = "lang=\"und\" dir=\"" + direction + "\"";
    assertTrue(result.html().contains("<html " + attrs));
    assertTrue(result.html().contains("role=\"article\" " + attrs));
  }

  private static void assertLanguage(MjmlRenderResult result, String language) {
    String lang = "lang=\"" + language + "\"";
    assertTrue(result.html().contains("<html " + lang), "Expected " + lang + " on the HTML root");
    assertTrue(result.html().contains("role=\"article\" " + lang), "Expected " + lang + " on the email wrapper");
  }

  @Test
  void createWithConfigRespectsSanitization() {
    MjmlConfiguration config =
      MjmlConfiguration.builder().sanitizeOutput(true).build();
    MjmlRenderer renderer = MjmlRenderer.create(config);

    String mjmlWithJsHref =
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-section>
              <mj-column>
                <mj-button href="javascript:alert(1)">Click</mj-button>
              </mj-column>
            </mj-section>
          </mj-body>
        </mjml>
        """;

    MjmlRenderResult result = renderer.renderTemplate(mjmlWithJsHref);
    assertFalse(result.html().contains("javascript:"), "Instance API should sanitize href values");
  }

  // -- renderTemplate(String) --

  @Test
  void renderTemplateStringWithTitle() {
    MjmlRenderer renderer = MjmlRenderer.create();
    MjmlRenderResult result = renderer.renderTemplate(TITLED_MJML);

    assertEquals("Instance Title", result.title());
    assertTrue(result.html().contains("<title>Instance Title</title>"));
  }

  @Test
  void renderTemplateStringThrowsOnNull() {
    MjmlRenderer renderer = MjmlRenderer.create();
    assertThrows(
      MjmlException.class, () -> renderer.renderTemplate((String) null), "renderTemplate(null) should throw");
  }

  @Test
  void renderTemplateStringThrowsOnEmpty() {
    MjmlRenderer renderer = MjmlRenderer.create();
    assertThrows(MjmlException.class, () -> renderer.renderTemplate(""), "renderTemplate('') should throw");
  }

  // -- renderTemplate(Path) --

  @Test
  void renderTemplatePathRendersFileContent(
    @TempDir
    Path tempDir) throws IOException {
    Path mjmlFile = tempDir.resolve("test.mjml");
    Files.writeString(mjmlFile, SIMPLE_MJML);

    MjmlRenderer renderer = MjmlRenderer.create();
    MjmlRenderResult result = renderer.renderTemplate(mjmlFile);

    assertNotNull(result);
    assertTrue(result.html().contains("Hello Instance API"), "Path-based rendering should produce correct output");
  }

  @Test
  void renderTemplatePathThrowsForMissingFile(
    @TempDir
    Path tempDir) {
    Path missingFile = tempDir.resolve("nonexistent.mjml");
    MjmlRenderer renderer = MjmlRenderer.create();
    assertThrows(
      MjmlException.class,
      () -> renderer.renderTemplate(missingFile),
      "renderTemplate with missing file should throw");
  }

  // -- Instance reuses pipeline across multiple renders --

  @Test
  void instanceReusesAcrossMultipleRenders() {
    MjmlRenderer renderer = MjmlRenderer.create();

    MjmlRenderResult result1 = renderer.renderTemplate(SIMPLE_MJML);
    MjmlRenderResult result2 = renderer.renderTemplate(TITLED_MJML);

    // Both should produce valid output
    assertTrue(result1.html().contains("Hello Instance API"));
    assertTrue(result2.html().contains("Content"));
    assertEquals("Instance Title", result2.title());
  }

  @Test
  void instanceProducesSameOutputAsStaticApi() {
    MjmlConfiguration config = MjmlConfiguration.builder().language("en").build();

    // Static API
    String staticHtml = MjmlRenderer.render(SIMPLE_MJML, config).html();

    // Instance API
    MjmlRenderer renderer = MjmlRenderer.create(config);
    String instanceHtml = renderer.renderTemplate(SIMPLE_MJML).html();

    // Output should be identical
    assertEquals(staticHtml, instanceHtml, "Instance API should produce identical output to static API");
  }

  @Test
  void multipleRendersWithSameInstanceProduceSameOutput() {
    MjmlRenderer renderer = MjmlRenderer.create();

    String html1 = renderer.renderTemplate(SIMPLE_MJML).html();
    String html2 = renderer.renderTemplate(SIMPLE_MJML).html();

    assertEquals(html1, html2, "Multiple renders of the same template should produce identical output");
  }

  // -- renderTemplate(String, IncludeResolver) --

  @Test
  void renderTemplateWithResolverOverride(
    @TempDir
    Path tempDir) throws IOException {
    Path partialFile = tempDir.resolve("partial.mjml");
    Files.writeString(partialFile, """
      <mj-text>Included Content</mj-text>
      """);

    String mjml =
      // language=MJML
      """
        <mjml>
          <mj-body>
            <mj-section>
              <mj-column>
                <mj-include path="partial.mjml" />
              </mj-column>
            </mj-section>
          </mj-body>
        </mjml>
        """;

    MjmlRenderer renderer = MjmlRenderer.create();
    IncludeResolver resolver = new FileSystemIncludeResolver(tempDir);
    MjmlRenderResult result = renderer.renderTemplate(mjml, resolver);

    assertNotNull(result);
    assertTrue(result.html().contains("Included Content"), "Resolver override should resolve includes correctly");
  }
}
