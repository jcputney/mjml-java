import dev.jcputney.mjml.*;
import java.nio.file.*;

// Compiled against the snapshot, run in separate JVMs for each version.
class Render {
  public static void main(String[] args) throws Exception {
    Path root = Path.of(args[0]);
    var builder = MjmlConfiguration.builder().includeResolver(new FileSystemIncludeResolver(root.resolve("inputs")));
    if (args[1].equals("java4")) builder.mjmlVersion(MjmlVersion.V4);
    var config = builder.build();
    Path out = Files.createDirectories(root.resolve(args[1]));
    try (var paths = Files.list(root.resolve("inputs"))) {
      for (Path path : paths.filter(p -> p.toString().endsWith(".mjml")).sorted().toList()) {
        String id = path.getFileName().toString().replace(".mjml", "");
        try {
          var result = MjmlRenderer.render(Files.readString(path), config);
          Files.writeString(out.resolve(id + ".html"), result.html());
        } catch (MjmlException ex) {
          Files.writeString(out.resolve(id + ".error"), ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
      }
    }
  }
}
