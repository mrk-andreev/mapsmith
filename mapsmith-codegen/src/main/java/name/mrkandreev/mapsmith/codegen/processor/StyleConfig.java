package name.mrkandreev.mapsmith.codegen.processor;

import java.util.List;
import java.util.Set;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.codegen.Primitive.Kind;
import name.mrkandreev.mapsmith.codegen.Primitive.Visibility;

/**
 * A resolved {@link Primitive.Style}.
 *
 * @param keys key kinds
 * @param values value kinds
 * @param typeTemplate template naming pattern with one {@code *}
 * @param typeToken token replaced by the type-pair fragments
 * @param referenceType type used for {@link Kind#OBJECT}
 * @param genericReference whether {@code referenceType} is a declared type variable
 * @param visibility generated visibility
 * @param annotationNames simple names of style meta-annotations to strip from the template
 */
record StyleConfig(
    List<Kind> keys,
    List<Kind> values,
    String typeTemplate,
    String typeToken,
    String referenceType,
    boolean genericReference,
    Visibility visibility,
    Set<String> annotationNames) {

  static StyleConfig of(Primitive.Style style, Set<String> annotationNames) {
    return new StyleConfig(
        List.of(style.keys()),
        List.of(style.values()),
        style.typeTemplate(),
        style.typeToken(),
        style.referenceType(),
        style.genericReference(),
        style.visibility(),
        Set.copyOf(annotationNames));
  }

  /**
   * Returns the base name captured by {@link #typeTemplate()}, or {@code null} when {@code
   * simpleName} does not match it or does not contain {@link #typeToken()}.
   */
  String baseName(String simpleName) {
    int star = typeTemplate.indexOf('*');
    String prefix = typeTemplate.substring(0, star);
    String suffix = typeTemplate.substring(star + 1);
    if (simpleName.length() <= prefix.length() + suffix.length()
        || !simpleName.startsWith(prefix)
        || !simpleName.endsWith(suffix)) {
      return null;
    }
    String base = simpleName.substring(prefix.length(), simpleName.length() - suffix.length());
    return base.contains(typeToken) ? base : null;
  }

  /** Generated name for a template reference, or {@code null} if it is not a template name. */
  String generatedName(String simpleName, Kind key, Kind value) {
    String base = baseName(simpleName);
    if (base == null) {
      return null;
    }
    return base.replaceFirst(
        java.util.regex.Pattern.quote(typeToken),
        java.util.regex.Matcher.quoteReplacement(
            KindSyntax.of(key).fragment + KindSyntax.of(value).fragment));
  }
}
