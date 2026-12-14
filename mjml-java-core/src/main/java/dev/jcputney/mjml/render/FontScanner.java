
package dev.jcputney.mjml.render;

import dev.jcputney.mjml.MjmlConfiguration;
import dev.jcputney.mjml.component.BaseComponent;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.AttributeResolver;
import dev.jcputney.mjml.context.GlobalContext;
import dev.jcputney.mjml.context.RenderContext;
import dev.jcputney.mjml.parser.MjmlDocument;
import dev.jcputney.mjml.parser.MjmlNode;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Scans the MJML document tree for font-family attributes and auto-registers default fonts used by
 * components (e.g., Google Fonts).
 */
final class FontScanner {

  private static final Logger LOG = Logger.getLogger(FontScanner.class.getName());

  private final ComponentRegistry registry;
  private final RenderContext dummyContext;
  private final GlobalContext dummyGlobalContext;
  private final Map<String, Map<String, String>> defaultsCache = new ConcurrentHashMap<>();

  FontScanner(MjmlConfiguration configuration, ComponentRegistry registry) {
    this.registry = registry;
    this.dummyContext = new RenderContext(MjmlConfiguration.DEFAULT_CONTAINER_WIDTH);
    this.dummyGlobalContext = new GlobalContext(configuration);
  }

  /**
   * Scans the body of the document for font-family attributes and registers any default fonts
   * found.
   */
  void registerDefaultFonts(MjmlDocument document, GlobalContext globalContext) {
    MjmlNode body = document.getBody();
    if (body == null) {
      return;
    }
    Set<String> registeredNames = DefaultFontRegistry.buildRegisteredNameSet(globalContext);
    scanFontsRecursive(body, globalContext, registeredNames);
  }

  private void scanFontsRecursive(MjmlNode node, GlobalContext globalContext, Set<String> registeredNames) {
    String tagName = node.getTagName();
    if (tagName != null && !tagName.startsWith("#")) {
      Map<String, String> defaults = getComponentDefaults(tagName);
      String fontFamily = AttributeResolver.resolve(node, "font-family", globalContext, defaults);
      // Accordion cells inherit their rendered font from the accordion. Social fonts
      // appear on individual text links, not on the parent or icon-only elements.
      if ((("mj-accordion-text".equals(tagName) || "mj-accordion-title".equals(tagName))
        && node.getAttribute("font-family") == null) || "mj-social".equals(tagName)) {
        fontFamily = null;
      } else if ("mj-social-element".equals(tagName)) {
        String inlineFont = node.getAttribute("font-family");
        if (node.getInnerHtml().isBlank() || (inlineFont != null && inlineFont.isEmpty())) {
          fontFamily = null;
        } else if (inlineFont == null && node.getParent() != null) {
          String parent = AttributeResolver.resolve(node.getParent(), "font-family", globalContext, Map.of());
          if (parent != null && !parent.isEmpty()) {
            fontFamily = parent;
          }
        }
      }
      if (fontFamily != null && !fontFamily.isEmpty()) {
        DefaultFontRegistry.registerUsedFonts(fontFamily, globalContext, registeredNames);
      }
    }
    for (MjmlNode child : node.getChildren()) {
      scanFontsRecursive(child, globalContext, registeredNames);
    }
  }

  private Map<String, String> getComponentDefaults(String tagName) {
    return defaultsCache.computeIfAbsent(tagName, tag -> {
      if (!registry.hasFactory(tag)) {
        return Map.of();
      }
      try {
        BaseComponent component = registry.createComponent(new MjmlNode(tag), dummyGlobalContext, dummyContext);
        return component != null ? component.getDefaultAttributes() : Map.of();
      } catch (Exception e) {
        LOG.warning(() -> "Could not get defaults for tag <" + tag + ">: " + e.getMessage());
        return Map.of();
      }
    });
  }
}
