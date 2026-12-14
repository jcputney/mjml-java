
package dev.jcputney.mjml.context;

import dev.jcputney.mjml.Direction;
import dev.jcputney.mjml.MjmlConfiguration;

/**
 * Document-wide context gathered during head processing. Facade that delegates to three focused
 * sub-contexts:
 *
 * <ul>
 * <li>{@link MetadataContext} — title, previewText, breakpoint, containerWidth,
 * bodyBackgroundColor, headComments, fileStartContent
 * <li>{@link StyleContext} — fonts, fontUrlOverrides, styles, componentStyles, inlineStyles,
 * mediaQueries, fluidOnMobileUsed, registeredStyleKeys
 * <li>{@link AttributeContext} — defaultAttributes, classAttributes, htmlAttributes
 * </ul>
 *
 * <p>Access sub-contexts directly via {@link #metadata()}, {@link #styles()}, and {@link
 * #attributes()}.
 *
 * <p><strong>Thread safety:</strong> This class is <em>not</em> thread-safe. Each {@link
 * dev.jcputney.mjml.render.RenderPipeline} creates its own instance, so concurrent renders do not
 * share a GlobalContext.
 */
public class GlobalContext {

  private final MjmlConfiguration configuration;
  private final String documentLanguage;
  private final Direction documentDirection;
  private final MetadataContext metadata;
  private final StyleContext styleContext;
  private final AttributeContext attributeContext;

  /**
   * Creates a new global context with the given configuration.
   *
   * @param configuration the MJML configuration for this render
   */
  public GlobalContext(MjmlConfiguration configuration) {
    this(configuration, null, null);
  }

  /**
   * Creates a context with document-specific language and direction overrides.
   *
   * @param configuration the shared renderer configuration
   * @param rootLanguage  the {@code lang} attribute on {@code <mjml>}, or {@code null} if absent
   * @param rootDirection the {@code dir} attribute on {@code <mjml>}, or {@code null} if absent
   */
  public GlobalContext(MjmlConfiguration configuration, String rootLanguage, String rootDirection) {
    this.configuration = configuration;
    String language = rootLanguage == null || rootLanguage.isBlank() ? configuration.getLanguage() : rootLanguage;
    this.documentLanguage = language.isBlank() ? "und" : language;
    this.documentDirection = resolveDirection(rootDirection, configuration.getDirection());
    this.metadata = new MetadataContext();
    this.styleContext = new StyleContext();
    this.attributeContext = new AttributeContext();
  }

  /**
   * Returns the language used for the HTML root and email wrapper.
   *
   * @return the resolved document language, or {@code "und"} if neither source specifies one
   */
  public String getDocumentLanguage() {
    return documentLanguage;
  }

  private static Direction resolveDirection(String value, Direction fallback) {
    if (value != null) {
      for (Direction direction : Direction.values()) {
        if (direction.value().equalsIgnoreCase(value.strip())) {
          return direction;
        }
      }
    }
    return fallback;
  }

  /** @return the root direction when valid, otherwise the configured direction */
  public Direction getDocumentDirection() {
    return documentDirection;
  }

  // --- Sub-context accessors ---

  /**
   * Returns the document metadata sub-context (title, preview, breakpoint, etc.).
   *
   * @return the metadata sub-context
   */
  public MetadataContext metadata() {
    return metadata;
  }

  /**
   * Returns the style sub-context (fonts, CSS, media queries, etc.).
   *
   * @return the style sub-context
   */
  public StyleContext styles() {
    return styleContext;
  }

  /**
   * Returns the attribute cascade sub-context (defaults, classes, HTML attributes).
   *
   * @return the attribute cascade sub-context
   */
  public AttributeContext attributes() {
    return attributeContext;
  }

  // --- Configuration ---

  /**
   * Returns the MJML configuration for this render.
   *
   * @return the MJML configuration
   */
  public MjmlConfiguration getConfiguration() {
    return configuration;
  }
}
