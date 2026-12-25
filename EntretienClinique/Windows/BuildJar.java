import java.nio.file.*;
import java.util.jar.*;
import javax.tools.ToolProvider;
public class BuildJar {
  public static void main(String[] args) throws Exception {
    Path classes = Files.createTempDirectory("entretien-classes");
    var compiler = ToolProvider.getSystemJavaCompiler();
    if (compiler == null) throw new IllegalStateException("Compilateur Java indisponible");
    int exit = compiler.run(null, null, null, "-source", "17", "-target", "17", "-encoding", "UTF-8", "-d", classes.toString(), "EntretienClinique.java");
    if (exit != 0) throw new IllegalStateException("Compilation échouée");
    Manifest manifest = new Manifest();
    manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
    manifest.getMainAttributes().put(Attributes.Name.MAIN_CLASS, "EntretienClinique");
    try (var jar = new JarOutputStream(Files.newOutputStream(Path.of("EntretienClinique.jar")), manifest);
         var paths = Files.walk(classes)) {
      for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
        jar.putNextEntry(new JarEntry(classes.relativize(path).toString().replace('\\', '/')));
        Files.copy(path, jar);
        jar.closeEntry();
      }
    }
  }
}
