package name.mrkandreev.mapsmith.codegen.processor;

import static org.assertj.core.api.Assertions.assertThat;

import name.mrkandreev.mapsmith.codegen.Primitive.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class KindSyntaxTest {
  @ParameterizedTest
  @EnumSource(Kind.class)
  void mirrorsKind(Kind kind) {
    assertThat(KindSyntax.of(kind).name()).isEqualTo(kind.name());
  }

  @Test
  void hasNoConstantsWithoutKind() {
    assertThat(KindSyntax.values()).hasSameSizeAs(Kind.values());
  }

  @ParameterizedTest
  @CsvSource(
      nullValues = "null",
      textBlock =
          """
          BYTE,    byte,    Byte,      Byte,    byte
          SHORT,   short,   Short,     Short,   short
          CHAR,    char,    Character, Char,    char
          INT,     int,     Integer,   Int,     int
          LONG,    long,    Long,      Long,    long
          FLOAT,   float,   Float,     Float,   float
          DOUBLE,  double,  Double,    Double,  double
          BOOLEAN, boolean, Boolean,   Boolean, boolean
          OBJECT,  null,    null,      Object,  object
          """)
  void describesNames(Kind kind, String keyword, String boxed, String fragment, String docWord) {
    KindSyntax syntax = KindSyntax.of(kind);

    assertThat(syntax.keyword).isEqualTo(keyword);
    assertThat(syntax.boxed).isEqualTo(boxed);
    assertThat(syntax.fragment).isEqualTo(fragment);
    assertThat(syntax.docWord()).isEqualTo(docWord);
  }

  @ParameterizedTest
  @CsvSource(
      quoteCharacter = '"',
      textBlock =
          """
          BYTE,    "(byte) 0",  256
          SHORT,   "(short) 0", 65536
          CHAR,    "'\\0'",     65536
          INT,     0,           Integer.MAX_VALUE
          LONG,    0L,          Integer.MAX_VALUE
          FLOAT,   0.0f,        Integer.MAX_VALUE
          DOUBLE,  0.0d,        Integer.MAX_VALUE
          BOOLEAN, false,       2
          OBJECT,  null,        Integer.MAX_VALUE
          """)
  void describesLiterals(Kind kind, String zero, String cardinality) {
    KindSyntax syntax = KindSyntax.of(kind);

    assertThat(syntax.zero).isEqualTo(zero);
    assertThat(syntax.cardinality).isEqualTo(cardinality);
  }

  @ParameterizedTest
  @CsvSource(
      textBlock =
          """
          BYTE,    true,  false, true,  true
          SHORT,   true,  false, true,  true
          CHAR,    true,  false, true,  true
          INT,     true,  false, true,  false
          LONG,    true,  false, true,  false
          FLOAT,   false, true,  true,  false
          DOUBLE,  false, true,  true,  false
          BOOLEAN, false, false, false, false
          OBJECT,  false, false, false, false
          """)
  void classifiesKinds(
      Kind kind, boolean integral, boolean floatingPoint, boolean numeric, boolean subInt) {
    KindSyntax syntax = KindSyntax.of(kind);

    assertThat(syntax.isIntegral()).isEqualTo(integral);
    assertThat(syntax.isFloatingPoint()).isEqualTo(floatingPoint);
    assertThat(syntax.isNumeric()).isEqualTo(numeric);
    assertThat(syntax.isSubInt()).isEqualTo(subInt);
  }
}
