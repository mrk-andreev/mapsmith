package name.mrkandreev.mapsmith.codegen;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotations and intrinsics for writing primitive-specialization templates.
 *
 * <p>A template is ordinary, compilable Java that is generic in a key type variable {@code K}
 * and/or a value type variable {@code V}. The {@code PrimitiveProcessor} annotation processor
 * copies the template once per {@code (K, V)} pair selected by its {@link Style}, replacing the
 * type variables with primitive types (or a reference type for {@link Kind#OBJECT}) and expanding
 * every intrinsic call such as {@code Primitive.<V>empty()} into the matching Java expression.
 *
 * <p>Nothing in this class is needed at runtime: the annotations have source retention and the
 * intrinsics throw if a template is ever executed directly.
 */
// The intrinsics are placeholders that only exist so templates type-check: their type parameters
// act as type witnesses and their bodies are never meant to run.
@SuppressWarnings({"UnusedTypeParameter", "DoNotCallSuggester", "TypeParameterUnusedInFormals"})
public final class Primitive {
  private Primitive() {}

  /** Marks a top-level type as a template that is specialized for every configured type pair. */
  @Documented
  @Retention(RetentionPolicy.SOURCE)
  @Target(ElementType.TYPE)
  public @interface Template {
    /**
     * Overrides the generated type name. {@code {K}} and {@code {V}} are replaced with the name
     * fragments of the key and value kinds. When empty the name is derived from the template name
     * using {@link Style#typeTemplate()} and {@link Style#typeToken()}.
     *
     * @return explicit generated name pattern
     */
    String name() default "";
  }

  /**
   * Configures how templates are specialized. A style can be placed directly on a template, on an
   * annotation type that is then used as a meta-annotation, or on a package. The nearest style
   * wins; styles are never merged.
   */
  @Documented
  @Retention(RetentionPolicy.SOURCE)
  @Target({ElementType.TYPE, ElementType.PACKAGE, ElementType.ANNOTATION_TYPE})
  public @interface Style {
    /**
     * Key kinds to generate.
     *
     * @return key kinds
     */
    Kind[] keys();

    /**
     * Value kinds to generate.
     *
     * @return value kinds
     */
    Kind[] values();

    /**
     * Pattern matching template type names; {@code *} captures the base name.
     *
     * @return template naming pattern
     */
    String typeTemplate() default "*Template";

    /**
     * Token in the base name that is replaced by the key and value name fragments.
     *
     * @return type-pair token
     */
    String typeToken() default "KV";

    /**
     * Type used where a type variable maps to {@link Kind#OBJECT}.
     *
     * @return reference type
     */
    String referenceType() default "T";

    /**
     * Whether {@link #referenceType()} is a type variable that generated types and methods declare.
     * When {@code false} it is treated as a concrete type and the declarations are dropped.
     *
     * @return whether the reference type is generic
     */
    boolean genericReference() default true;

    /**
     * Visibility of generated top-level types.
     *
     * @return generated visibility
     */
    Visibility visibility() default Visibility.PUBLIC;
  }

  /** Keeps a member only in the specializations whose kinds match. */
  @Documented
  @Retention(RetentionPolicy.SOURCE)
  @Target({ElementType.METHOD, ElementType.FIELD, ElementType.TYPE, ElementType.CONSTRUCTOR})
  public @interface Only {
    /**
     * Key kinds for which the member is kept; empty means all.
     *
     * @return key kinds
     */
    Kind[] keys() default {};

    /**
     * Value kinds for which the member is kept; empty means all.
     *
     * @return value kinds
     */
    Kind[] values() default {};

    /**
     * Constrains whether key and value kinds must match.
     *
     * @return kind-equality constraint
     */
    KindMatch sameKind() default KindMatch.ANY;
  }

  /** Whether a template specialization's key and value kinds must match. */
  public enum KindMatch {
    /** Any pair of key and value kinds. */
    ANY,
    /** Only specializations where key and value have the same kind. */
    SAME,
    /** Only specializations where key and value have different kinds. */
    DIFFERENT
  }

  /** Visibility of generated top-level types. */
  public enum Visibility {
    /** Always {@code public}. */
    PUBLIC,
    /** Same as the template. */
    SAME,
    /** Always package-private. */
    PACKAGE
  }

  /** Types a template variable can be specialized to. */
  public enum Kind {
    /** {@code byte}. */
    BYTE,
    /** {@code short}. */
    SHORT,
    /** {@code char}. */
    CHAR,
    /** {@code int}. */
    INT,
    /** {@code long}. */
    LONG,
    /** {@code float}. */
    FLOAT,
    /** {@code double}. */
    DOUBLE,
    /** {@code boolean}. */
    BOOLEAN,
    /** A reference type, see {@link Style#referenceType()}. */
    OBJECT
  }

  /**
   * The default value of {@code X}: zero, {@code false} or {@code null}.
   *
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X empty() {
    throw templateOnly();
  }

  /**
   * Allocates an array of {@code X}: {@code new long[length]} or {@code new Object[length]}.
   *
   * @param length array length
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X[] newArray(int length) {
    throw templateOnly();
  }

  /**
   * Casts a stored element to {@code X}; a no-op for primitives.
   *
   * @param value stored value
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X cast(Object value) {
    throw templateOnly();
  }

  /**
   * Value equality: {@code ==}, bitwise equality for floating point, {@code Objects.equals} for
   * references.
   *
   * @param left left operand
   * @param right right operand
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean equals(X left, X right) {
    throw templateOnly();
  }

  /**
   * The bits of {@code value} widened to {@code long} for hashing.
   *
   * @param value value to convert
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> long hashBits(X value) {
    throw templateOnly();
  }

  /**
   * The minimum value of a numeric kind, e.g. {@code Long.MIN_VALUE}.
   *
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X min() {
    throw templateOnly();
  }

  /**
   * The maximum value of a numeric kind, e.g. {@code Long.MAX_VALUE}.
   *
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X max() {
    throw templateOnly();
  }

  /**
   * {@code value + 1} in the integral kind.
   *
   * @param value value to increment
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X increment(X value) {
    throw templateOnly();
  }

  /**
   * {@code value - 1} in the integral kind.
   *
   * @param value value to decrement
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X decrement(X value) {
    throw templateOnly();
  }

  /**
   * {@code left + right} in the numeric kind.
   *
   * @param left left operand
   * @param right right operand
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X add(X left, X right) {
    throw templateOnly();
  }

  /**
   * {@code left < right}.
   *
   * @param left left operand
   * @param right right operand
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean lt(X left, X right) {
    throw templateOnly();
  }

  /**
   * {@code left <= right}.
   *
   * @param left left operand
   * @param right right operand
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean le(X left, X right) {
    throw templateOnly();
  }

  /**
   * {@code left > right}.
   *
   * @param left left operand
   * @param right right operand
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean gt(X left, X right) {
    throw templateOnly();
  }

  /**
   * {@code left >= right}.
   *
   * @param left left operand
   * @param right right operand
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean ge(X left, X right) {
    throw templateOnly();
  }

  /**
   * A sample value of {@code X} derived from {@code seed}, for tests: {@code (byte) seed}, {@code
   * seed + L}, {@code "v" + seed}, odd seeds are {@code true}, and so on.
   *
   * @param seed seed
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> X value(long seed) {
    throw templateOnly();
  }

  /**
   * The number of distinct values of {@code X}, capped at {@link Integer#MAX_VALUE}.
   *
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> int cardinality() {
    throw templateOnly();
  }

  /**
   * Whether {@code X} is {@link Kind#OBJECT}. Only allowed as an {@code if} condition; the
   * processor keeps the matching branch and deletes the other.
   *
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean isReference() {
    throw templateOnly();
  }

  /**
   * Whether {@code X} is {@code float} or {@code double}. Only allowed as an {@code if} condition.
   *
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean isFloatingPoint() {
    throw templateOnly();
  }

  /**
   * Whether {@code X} is one of {@code kinds}. Only allowed as an {@code if} condition.
   *
   * @param kinds kinds to match
   * @param <X> template type variable
   * @return never returns
   */
  public static <X> boolean is(Kind... kinds) {
    throw templateOnly();
  }

  /**
   * Whether {@code K} and {@code V} have the same {@link Kind}. Only allowed as an {@code if}
   * condition; the processor keeps the matching branch and deletes the other.
   *
   * @return never returns
   */
  public static boolean isSameKind() {
    throw templateOnly();
  }

  private static UnsupportedOperationException templateOnly() {
    return new UnsupportedOperationException("templates are not executable");
  }
}
