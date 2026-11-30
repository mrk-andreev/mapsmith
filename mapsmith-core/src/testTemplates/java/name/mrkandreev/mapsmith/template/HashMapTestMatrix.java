package name.mrkandreev.mapsmith.template;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

/**
 * Style for hash-map test templates: every supported key kind and every value kind. Object values
 * are tested as {@code String}, and generated tests keep the template's package-private visibility.
 */
@Primitive.Style(
    keys = {Kind.BYTE, Kind.SHORT, Kind.CHAR, Kind.INT, Kind.LONG, Kind.DOUBLE},
    values = {
      Kind.BYTE,
      Kind.SHORT,
      Kind.CHAR,
      Kind.INT,
      Kind.LONG,
      Kind.FLOAT,
      Kind.DOUBLE,
      Kind.BOOLEAN,
      Kind.OBJECT
    },
    referenceType = "String",
    genericReference = false,
    visibility = Primitive.Visibility.SAME)
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface HashMapTestMatrix {}
