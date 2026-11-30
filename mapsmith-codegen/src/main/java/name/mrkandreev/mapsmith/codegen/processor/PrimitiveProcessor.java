package name.mrkandreev.mapsmith.codegen.processor;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.io.Writer;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;
import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

/**
 * Generates one source file per {@code (K, V)} pair for every {@link Primitive.Template}.
 *
 * <p>The template's source is read through the javac Trees API and rewritten textually: type
 * variables become primitives, template references become generated names, and {@link Primitive}
 * intrinsics are expanded. See {@link Specializer} for the rules.
 */
@SupportedAnnotationTypes("name.mrkandreev.mapsmith.codegen.Primitive.Template")
public final class PrimitiveProcessor extends AbstractProcessor {
  private Trees trees;

  /** Creates the processor; instantiated by javac through the service loader. */
  public PrimitiveProcessor() {}

  @Override
  public synchronized void init(ProcessingEnvironment processingEnv) {
    super.init(processingEnv);
    trees = Trees.instance(processingEnv);
  }

  @Override
  public SourceVersion getSupportedSourceVersion() {
    return SourceVersion.latestSupported();
  }

  @Override
  public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
    Set<TypeElement> templates =
        ElementFilter.typesIn(roundEnv.getElementsAnnotatedWith(Primitive.Template.class));

    Map<String, String> overrides = new HashMap<>();
    for (TypeElement template : templates) {
      String name = template.getAnnotation(Primitive.Template.class).name();
      if (!name.isEmpty()) {
        overrides.put(template.getSimpleName().toString(), name);
      }
    }

    for (TypeElement template : templates) {
      generate(template, overrides);
    }
    return false;
  }

  private void generate(TypeElement template, Map<String, String> overrides) {
    if (template.getNestingKind() != NestingKind.TOP_LEVEL) {
      error(template, "@Primitive.Template is only supported on top-level types");
      return;
    }
    StyleConfig style = resolveStyle(template);
    if (style == null) {
      error(template, "no @Primitive.Style found on the template, its annotations or its package");
      return;
    }
    TreePath path = trees.getPath(template);
    if (path == null) {
      error(template, "template source is not available");
      return;
    }
    CompilationUnitTree unit = path.getCompilationUnit();
    String source;
    try {
      source = unit.getSourceFile().getCharContent(true).toString();
    } catch (IOException e) {
      error(template, "cannot read template source: " + e.getMessage());
      return;
    }

    String packageName =
        processingEnv.getElementUtils().getPackageOf(template).getQualifiedName().toString();
    for (Kind key : style.keys()) {
      for (Kind value : style.values()) {
        Specializer specializer =
            new Specializer(
                trees,
                unit,
                (ClassTree) path.getLeaf(),
                template.getQualifiedName().toString(),
                source,
                style,
                key,
                value,
                overrides);
        String name = specializer.generatedName();
        if (name == null) {
          error(
              template,
              "template name does not match '"
                  + style.typeTemplate()
                  + "' with token '"
                  + style.typeToken()
                  + "'");
          return;
        }
        String code = specializer.generate();
        if (specializer.failed()) {
          return;
        }
        write(template, packageName.isEmpty() ? name : packageName + "." + name, code);
      }
    }
  }

  private StyleConfig resolveStyle(TypeElement template) {
    Primitive.Style direct = template.getAnnotation(Primitive.Style.class);
    if (direct != null) {
      return StyleConfig.of(direct, Set.of());
    }

    Set<String> metaNames = new LinkedHashSet<>();
    Primitive.Style meta = null;
    for (AnnotationMirror mirror : template.getAnnotationMirrors()) {
      Element annotationType = mirror.getAnnotationType().asElement();
      Primitive.Style style = annotationType.getAnnotation(Primitive.Style.class);
      if (style != null) {
        metaNames.add(annotationType.getSimpleName().toString());
        if (meta == null) {
          meta = style;
        } else {
          processingEnv
              .getMessager()
              .printMessage(
                  Diagnostic.Kind.WARNING,
                  "several style annotations found; styles are not merged, using the first",
                  template);
        }
      }
    }
    if (meta != null) {
      return StyleConfig.of(meta, metaNames);
    }

    String packageName =
        processingEnv.getElementUtils().getPackageOf(template).getQualifiedName().toString();
    while (!packageName.isEmpty()) {
      PackageElement pkg = processingEnv.getElementUtils().getPackageElement(packageName);
      Primitive.Style style = pkg == null ? null : pkg.getAnnotation(Primitive.Style.class);
      if (style != null) {
        return StyleConfig.of(style, Set.of());
      }
      int dot = packageName.lastIndexOf('.');
      packageName = dot < 0 ? "" : packageName.substring(0, dot);
    }
    return null;
  }

  private void write(TypeElement template, String qualifiedName, String code) {
    try {
      JavaFileObject file = processingEnv.getFiler().createSourceFile(qualifiedName, template);
      try (Writer writer = file.openWriter()) {
        writer.write(code);
      }
    } catch (IOException e) {
      error(template, "cannot write " + qualifiedName + ": " + e.getMessage());
    }
  }

  private void error(Element element, String message) {
    processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, message, element);
  }
}
