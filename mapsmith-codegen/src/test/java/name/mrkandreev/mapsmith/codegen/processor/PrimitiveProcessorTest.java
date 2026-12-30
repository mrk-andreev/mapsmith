package name.mrkandreev.mapsmith.codegen.processor;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PrimitiveProcessorTest {
  private static final String HOLDER_TEMPLATE =
      """
      package demo;

      import java.util.Arrays;
      import name.mrkandreev.mapsmith.codegen.Primitive;
      import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

      /** Holds {k} keys and {v} values. */
      @Primitive.Template
      @Primitive.Style(keys = Kind.LONG, values = {Kind.LONG, Kind.OBJECT})
      public final class KVHolderTemplate<K, V> {
        private final K[] keys = Primitive.<K>newArray(2);
        private final V[] values = Primitive.<V>newArray(2);

        /** Creates a holder. */
        public KVHolderTemplate() {}

        /**
         * Stores a pair.
         *
         * @param key key
         * @param value value
         * @return previous value
         */
        public V put(K key, V value) {
          V previous = Primitive.<V>cast(values[0]);
          if (Primitive.<K>equals(keys[0], key) && Primitive.<V>equals(previous, value)) {
            return previous;
          }
          keys[0] = key;
          values[0] = value;
          return previous;
        }

        /** Clears the holder. */
        public void clear() {
          if (Primitive.<V>isReference()) {
            Arrays.fill(values, null);
          }
          keys[0] = Primitive.<K>empty();
        }

        /**
         * Whether the value is null.
         *
         * @return whether null
         */
        @Primitive.Only(values = Kind.OBJECT)
        public boolean isNull() {
          return values[0] == null;
        }

        /**
         * Creates a holder.
         *
         * @return new holder
         */
        public static <K, V> KVHolderTemplate<K, V> create() {
          return new KVHolderTemplate<>();
        }
      }
      """;

  private static final String BROKEN_TEMPLATE_PATH = "demo/KVBrokenTemplate.java";

  @TempDir Path workDir;

  @Test
  void specializesPrimitiveValues() {
    TemplateCompiler.Result result = compile(Map.of("demo/KVHolderTemplate.java", HOLDER_TEMPLATE));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/LongLongHolder.java"))
        .isEqualTo(
            """
      package demo;

      import javax.annotation.processing.Generated;

      /** Holds long keys and long values. */
      @Generated(
          value = "name.mrkandreev.mapsmith.codegen.processor.PrimitiveProcessor",
          comments = "from demo.KVHolderTemplate")
      public final class LongLongHolder {
        private final long[] keys = new long[2];
        private final long[] values = new long[2];

        /** Creates a holder. */
        public LongLongHolder() {}

        /**
         * Stores a pair.
         *
         * @param key key
         * @param value value
         * @return previous value
         */
        public long put(long key, long value) {
          long previous = values[0];
          if (keys[0] == key && previous == value) {
            return previous;
          }
          keys[0] = key;
          values[0] = value;
          return previous;
        }

        /** Clears the holder. */
        public void clear() {
          keys[0] = 0L;
        }

        /**
         * Creates a holder.
         *
         * @return new holder
         */
        public static LongLongHolder create() {
          return new LongLongHolder();
        }
      }
      """);
  }

  @Test
  void specializesReferenceValuesAsGenericTypes() {
    TemplateCompiler.Result result = compile(Map.of("demo/KVHolderTemplate.java", HOLDER_TEMPLATE));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/LongObjectHolder.java"))
        .isEqualTo(
            """
      package demo;

      import java.util.Arrays;
      import java.util.Objects;
      import javax.annotation.processing.Generated;

      /** Holds long keys and object values. */
      @Generated(
          value = "name.mrkandreev.mapsmith.codegen.processor.PrimitiveProcessor",
          comments = "from demo.KVHolderTemplate")
      public final class LongObjectHolder<T> {
        private final long[] keys = new long[2];
        private final Object[] values = new Object[2];

        /** Creates a holder. */
        public LongObjectHolder() {}

        /**
         * Stores a pair.
         *
         * @param key key
         * @param value value
         * @return previous value
         */
        public T put(long key, T value) {
          T previous = (T) values[0];
          if (keys[0] == key && Objects.equals(previous, value)) {
            return previous;
          }
          keys[0] = key;
          values[0] = value;
          return previous;
        }

        /** Clears the holder. */
        public void clear() {
          Arrays.fill(values, null);
          keys[0] = 0L;
        }

        /**
         * Whether the value is null.
         *
         * @return whether null
         */
        public boolean isNull() {
          return values[0] == null;
        }

        /**
         * Creates a holder.
         *
         * @return new holder
         */
        public static <T> LongObjectHolder<T> create() {
          return new LongObjectHolder<>();
        }
      }
      """);
  }

  @Test
  void expandsIntrinsicsForEveryKindOfKeyAndValue() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/KVOpsTemplate.java",
                """
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                @Primitive.Template
                @Primitive.Style(
                    keys = {Kind.BYTE, Kind.CHAR, Kind.DOUBLE},
                    values = {Kind.BOOLEAN, Kind.FLOAT, Kind.INT})
                final class KVOpsTemplate<K, V> {
                  long hash(K key) {
                    return Primitive.<K>hashBits(key);
                  }

                  boolean sameKey(K left, K right) {
                    return !Primitive.<K>equals(left, right);
                  }

                  boolean sameValue(V left, V right) {
                    return Primitive.<V>equals(left, right);
                  }

                  V empty() {
                    return Primitive.<V>empty();
                  }

                  V sample(long seed) {
                    return Primitive.<V>value(seed);
                  }

                  int cardinality() {
                    return Primitive.<K>cardinality();
                  }

                  @Primitive.Only(keys = {Kind.BYTE, Kind.CHAR})
                  K next(K key) {
                    if (Primitive.<K>is(Kind.CHAR)) {
                      return Primitive.<K>max();
                    } else {
                      return Primitive.<K>increment(key);
                    }
                  }

                  @Primitive.Only(keys = {Kind.BYTE, Kind.CHAR})
                  boolean before(K left, K right) {
                    return Primitive.<K>lt(left, right);
                  }
                }
                """));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/ByteBooleanOps.java"))
        .contains("public final class ByteBooleanOps {")
        .contains("long hash(byte key) {\n    return key;")
        .contains("return !(left == right);")
        .contains("boolean empty() {\n    return false;")
        .contains("return (seed & 1) == 1;")
        .contains("return 256;")
        .contains("return (byte) (key + 1);")
        .contains("return left < right;");
    assertThat(result.source("demo/CharFloatOps.java"))
        .contains("return Float.floatToIntBits(left) == Float.floatToIntBits(right);")
        .contains("float empty() {\n    return 0.0f;")
        .contains("return (float) seed;")
        .contains("return Character.MAX_VALUE;")
        .doesNotContain("increment");
    assertThat(result.source("demo/DoubleIntOps.java"))
        .contains("return Double.doubleToLongBits(key);")
        .contains("return !(Double.doubleToLongBits(left) == Double.doubleToLongBits(right));")
        .contains("return Integer.MAX_VALUE;")
        .doesNotContain("next(")
        .doesNotContain("before(");
  }

  @Test
  void resolvesStyleFromMetaAnnotation() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/style/Pairs.java",
                """
                package demo.style;

                import java.lang.annotation.Retention;
                import java.lang.annotation.RetentionPolicy;
                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                @Primitive.Style(
                    keys = Kind.INT,
                    values = Kind.OBJECT,
                    typeTemplate = "Abstract*",
                    typeToken = "Pair",
                    referenceType = "E",
                    visibility = Primitive.Visibility.PACKAGE)
                @Retention(RetentionPolicy.SOURCE)
                public @interface Pairs {}
                """,
                "demo/AbstractPairList.java",
                """
                package demo;

                import demo.style.Pairs;
                import name.mrkandreev.mapsmith.codegen.Primitive;

                @Primitive.Template
                @Pairs
                public final class AbstractPairList<K, V> {
                  V first(K key) {
                    return Primitive.<V>empty();
                  }
                }
                """));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/IntObjectList.java"))
        .contains("final class IntObjectList<E> {")
        .doesNotContain("public final class")
        .doesNotContain("Pairs")
        .contains("E first(int key) {\n    return null;");
  }

  @Test
  void resolvesStyleFromPackage() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/package-info.java",
                """
                @Primitive.Style(keys = Kind.SHORT, values = Kind.LONG)
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;
                """,
                "demo/nested/KVCellTemplate.java",
                """
                package demo.nested;

                import name.mrkandreev.mapsmith.codegen.Primitive;

                @Primitive.Template
                final class KVCellTemplate<K, V> {
                  private K key = Primitive.<K>empty();
                  private V value = Primitive.<V>empty();
                }
                """));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/nested/ShortLongCell.java"))
        .contains("public final class ShortLongCell {")
        .contains("private short key = (short) 0;")
        .contains("private long value = 0L;");
  }

  @Test
  void renamesReferencesToOtherTemplatesAndNestedGenerics() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/KVSourceTemplate.java",
                """
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                /** Produces {@link KVSinkTemplate} values. */
                @Primitive.Template(name = "{V}By{K}Source")
                @Primitive.Style(keys = Kind.LONG, values = {Kind.INT, Kind.OBJECT})
                public interface KVSourceTemplate<K, V> {
                  KVSinkTemplate<K, V> sink();
                }
                """,
                "demo/KVSinkTemplate.java",
                """
                package demo;

                import java.util.ArrayList;
                import java.util.List;
                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                @Primitive.Template
                @Primitive.Style(keys = Kind.LONG, values = {Kind.INT, Kind.OBJECT})
                public final class KVSinkTemplate<K, V> {
                  private final List<Entry<K, V>> entries = new ArrayList<>();

                  KVSourceTemplate<K, V> source() {
                    return () -> this;
                  }

                  void add(K key, V value) {
                    entries.add(new Entry<>(key, value));
                  }

                  private record Entry<K, V>(K key, V value) {}
                }
                """));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/IntByLongSource.java"))
        .contains("/** Produces {@link LongIntSink} values. */")
        .contains("public interface IntByLongSource {")
        .contains("LongIntSink sink();");
    assertThat(result.source("demo/ObjectByLongSource.java"))
        .contains("public interface ObjectByLongSource<T> {")
        .contains("LongObjectSink<T> sink();");
    assertThat(result.source("demo/LongIntSink.java"))
        .contains("private final List<Entry> entries = new ArrayList<>();")
        .contains("IntByLongSource source() {")
        .contains("entries.add(new Entry(key, value));")
        .contains("private record Entry(long key, int value) {}");
    assertThat(result.source("demo/LongObjectSink.java"))
        .contains("private final List<Entry<T>> entries = new ArrayList<>();")
        .contains("ObjectByLongSource<T> source() {")
        .contains("entries.add(new Entry<>(key, value));")
        .contains("private record Entry<T>(long key, T value) {}");
  }

  @Test
  void usesConcreteReferenceTypesWhenNotGeneric() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/KVNamesTemplate.java",
                """
                package demo;

                import java.util.Map;
                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                @Primitive.Template
                @Primitive.Style(
                    keys = Kind.LONG,
                    values = Kind.OBJECT,
                    referenceType = "String",
                    genericReference = false)
                class KVNamesTemplate<K, V> {
                  Map<K, V> names;

                  V name(long seed) {
                    return Primitive.<V>value(seed);
                  }
                }
                """));

    assertThat(result.errors()).isEmpty();
    assertThat(result.source("demo/LongObjectNames.java"))
        .contains("public class LongObjectNames {")
        .contains("Map<Long, String> names;")
        .contains("String name(long seed) {\n    return \"v\" + seed;");
  }

  @Test
  void reportsUnknownIntrinsics() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                BROKEN_TEMPLATE_PATH,
                templateWithBody("V broken() {\n    return Primitive.<V>unknown();\n  }")));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("unknown intrinsic"));
  }

  @Test
  void reportsConditionsOutsideIfStatements() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                BROKEN_TEMPLATE_PATH,
                templateWithBody(
                    "boolean broken() {\n    return Primitive.<V>isReference();\n  }")));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("only allowed as an if"));
  }

  @Test
  void reportsUnsupportedIntrinsicKinds() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                BROKEN_TEMPLATE_PATH,
                templateWithBody("V broken() {\n    return Primitive.<V>max();\n  }")));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("not supported for OBJECT"));
  }

  @Test
  void reportsMissingTypeWitness() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                BROKEN_TEMPLATE_PATH,
                templateWithBody("Object broken() {\n    return Primitive.empty();\n  }")));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("type witness"));
  }

  @Test
  void reportsMissingStyle() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/KVLonelyTemplate.java",
                """
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;

                @Primitive.Template
                class KVLonelyTemplate<K, V> {}
                """));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("no @Primitive.Style"));
  }

  @Test
  void reportsTemplateNamesWithoutToken() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/PlainTemplate.java",
                """
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                @Primitive.Template
                @Primitive.Style(keys = Kind.LONG, values = Kind.LONG)
                class PlainTemplate<K, V> {}
                """));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("template name does not match"));
  }

  @Test
  void reportsNestedTemplates() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/Outer.java",
                """
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                class Outer {
                  @Primitive.Template
                  @Primitive.Style(keys = Kind.LONG, values = Kind.LONG)
                  static class KVInnerTemplate<K, V> {}
                }
                """));

    assertThat(result.success()).isFalse();
    assertThat(result.errors()).anyMatch(error -> error.contains("only supported on top-level"));
  }

  @Test
  void specializesSameKindConditionsAndOnlyFilters() {
    TemplateCompiler.Result result =
        compile(
            Map.of(
                "demo/KVLayoutTemplate.java",
                """
                package demo;

                import name.mrkandreev.mapsmith.codegen.Primitive;
                import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

                @Primitive.Template
                @Primitive.Style(
                    keys = {Kind.LONG},
                    values = {Kind.LONG, Kind.INT})
                final class KVLayoutTemplate<K, V> {
                  @Primitive.Only(sameKind = Primitive.KindMatch.SAME)
                  private final int sameOnly = 1;

                  @Primitive.Only(sameKind = Primitive.KindMatch.DIFFERENT)
                  private final int diffOnly = 2;

                  @Primitive.Only(sameKind = Primitive.KindMatch.ANY)
                  private final int anyKind = 3;

                  int mode() {
                    if (Primitive.isSameKind()) {
                      return sameOnly + anyKind;
                    } else {
                      return diffOnly + anyKind;
                    }
                  }
                }
                """));

    assertThat(result.success()).withFailMessage(String.join("\n", result.errors())).isTrue();
    assertThat(result.source("demo/LongLongLayout.java"))
        .contains("sameOnly")
        .contains("anyKind")
        .doesNotContain("diffOnly");
    assertThat(result.source("demo/LongIntLayout.java"))
        .contains("diffOnly")
        .contains("anyKind")
        .doesNotContain("sameOnly");
  }

  private static String templateWithBody(String body) {
    return String.join(
        "\n",
        "package demo;",
        "",
        "import name.mrkandreev.mapsmith.codegen.Primitive;",
        "import name.mrkandreev.mapsmith.codegen.Primitive.Kind;",
        "",
        "@Primitive.Template",
        "@Primitive.Style(keys = Kind.LONG, values = Kind.OBJECT)",
        "class KVBrokenTemplate<K, V> {",
        "  " + body,
        "}",
        "");
  }

  private TemplateCompiler.Result compile(Map<String, String> sources) {
    return TemplateCompiler.compile(workDir, sources);
  }
}
