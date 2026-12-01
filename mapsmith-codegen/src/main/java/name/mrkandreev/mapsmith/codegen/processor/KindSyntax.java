package name.mrkandreev.mapsmith.codegen.processor;

import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

/**
 * Java syntax of each {@link Kind}. The constants mirror {@link Kind} one to one; {@link Kind} only
 * names the kinds so that the public annotations module carries no code-generation details.
 */
enum KindSyntax {
  BYTE("byte", "Byte", "Byte", "(byte) 0", "256"),
  SHORT("short", "Short", "Short", "(short) 0", "65536"),
  CHAR("char", "Character", "Char", "'\\0'", "65536"),
  INT("int", "Integer", "Int", "0", KindSyntax.UNBOUNDED),
  LONG("long", "Long", "Long", "0L", KindSyntax.UNBOUNDED),
  FLOAT("float", "Float", "Float", "0.0f", KindSyntax.UNBOUNDED),
  DOUBLE("double", "Double", "Double", "0.0d", KindSyntax.UNBOUNDED),
  BOOLEAN("boolean", "Boolean", "Boolean", "false", "2"),
  OBJECT(null, null, "Object", "null", KindSyntax.UNBOUNDED);

  private static final String UNBOUNDED = "Integer.MAX_VALUE";

  /** The primitive keyword, or {@code null} for {@link #OBJECT}. */
  final String keyword;

  /** The wrapper class name, or {@code null} for {@link #OBJECT}. */
  final String boxed;

  /** The fragment used in generated type names, e.g. {@code Long} or {@code Object}. */
  final String fragment;

  /** The default value literal. */
  final String zero;

  /** The number of distinct values as an {@code int} expression, capped at the maximum int. */
  final String cardinality;

  KindSyntax(String keyword, String boxed, String fragment, String zero, String cardinality) {
    this.keyword = keyword;
    this.boxed = boxed;
    this.fragment = fragment;
    this.zero = zero;
    this.cardinality = cardinality;
  }

  /** The syntax of {@code kind}. */
  static KindSyntax of(Kind kind) {
    return valueOf(kind.name());
  }

  /** The word used in documentation, e.g. {@code long} or {@code object}. */
  String docWord() {
    return this == OBJECT ? "object" : keyword;
  }

  boolean isIntegral() {
    return this == BYTE || this == SHORT || this == CHAR || this == INT || this == LONG;
  }

  boolean isFloatingPoint() {
    return this == FLOAT || this == DOUBLE;
  }

  boolean isNumeric() {
    return isIntegral() || isFloatingPoint();
  }

  /** Whether arithmetic on the kind is performed in {@code int} and must be narrowed back. */
  boolean isSubInt() {
    return this == BYTE || this == SHORT || this == CHAR;
  }
}
