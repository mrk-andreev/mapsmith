package name.mrkandreev.mapsmith.codegen.processor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/** Compiles template sources in a scratch directory with {@link PrimitiveProcessor}. */
enum TemplateCompiler {
  ;

  /**
   * Result of a compilation.
   *
   * @param success whether javac succeeded
   * @param generated generated sources keyed by path relative to the output root
   * @param errors error messages
   */
  record Result(boolean success, Map<String, String> generated, List<String> errors) {
    String source(String relativePath) {
      String source = generated.get(relativePath);
      if (source == null) {
        throw new AssertionError(relativePath + " was not generated; got " + generated.keySet());
      }
      return source;
    }
  }

  static Result compile(Path workDir, Map<String, String> sources) {
    try {
      Path sourceRoot = Files.createDirectories(workDir.resolve("src"));
      Path generatedRoot = Files.createDirectories(workDir.resolve("generated"));
      Path classes = Files.createDirectories(workDir.resolve("classes"));
      List<Path> files = new ArrayList<>();
      for (Map.Entry<String, String> source : sources.entrySet()) {
        Path file = sourceRoot.resolve(source.getKey());
        Files.createDirectories(file.resolveSibling(""));
        Files.writeString(file, source.getValue(), StandardCharsets.UTF_8);
        files.add(file);
      }

      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
      boolean success;
      try (StandardJavaFileManager fileManager =
          compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
        JavaCompiler.CompilationTask task =
            compiler.getTask(
                null,
                fileManager,
                diagnostics,
                List.of(
                    "-classpath",
                    System.getProperty("java.class.path"),
                    "-d",
                    classes.toString(),
                    "-s",
                    generatedRoot.toString(),
                    "-Xlint:-processing"),
                null,
                fileManager.getJavaFileObjectsFromPaths(files));
        task.setProcessors(List.of(new PrimitiveProcessor()));
        success = task.call();
      }

      List<String> errors =
          diagnostics.getDiagnostics().stream()
              .filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR)
              .map(diagnostic -> diagnostic.getMessage(Locale.ROOT))
              .toList();
      Map<String, String> generated = new TreeMap<>();
      try (Stream<Path> paths = Files.walk(generatedRoot)) {
        for (Path path : paths.filter(Files::isRegularFile).toList()) {
          generated.put(
              generatedRoot.relativize(path).toString().replace('\\', '/'),
              Files.readString(path, StandardCharsets.UTF_8));
        }
      }
      return new Result(success, generated, errors);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
