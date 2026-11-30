package name.mrkandreev.mapsmith.template;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

/** Style for hash-map templates: every supported key kind and every value kind. */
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
    })
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface HashMapMatrix {}
