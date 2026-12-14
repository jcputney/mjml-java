import dev.jcputney.mjml.*;
import dev.jcputney.mjml.component.ComponentRegistry;
import dev.jcputney.mjml.context.*;
import dev.jcputney.mjml.parser.MjmlNode;
import dev.jcputney.mjml.render.RenderPipeline;
import java.util.Map;

// Test-only introspection keeps the library's registry private.
class Registry {
  public static void main(String[] args) throws Exception {
    var config = MjmlConfiguration.builder().mjmlVersion(MjmlVersion.valueOf(args[0])).build();
    var field = RenderPipeline.class.getDeclaredField("registry");
    field.setAccessible(true);
    var registry = (ComponentRegistry) field.get(new RenderPipeline(config));
    var factories = ComponentRegistry.class.getDeclaredField("factories");
    factories.setAccessible(true);
    for (Object name : ((Map<?, ?>) factories.get(registry)).keySet()) {
      var component = registry.createComponent(new MjmlNode(name.toString()), new GlobalContext(config),
          new RenderContext(600));
      System.out.println(name);
      component.getDefaultAttributes().forEach((key, value) -> System.out.println(name + "\t" + key + "\t" + value));
    }
  }
}
