package name.mrkandreev.mapsmith.benchmarks.template;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

/**
 * Style for map benchmark templates. Key kinds are limited to those with enough distinct values for
 * the largest benchmark size; object values are benchmarked as {@code String}.
 */
@Primitive.Style(
    keys = {Kind.INT, Kind.LONG, Kind.DOUBLE},
    values = {Kind.INT, Kind.LONG, Kind.DOUBLE, Kind.OBJECT},
    referenceType = "String",
    genericReference = false)
@Retention(RetentionPolicy.SOURCE)
@Target(ElementType.TYPE)
public @interface MapBenchmarkMatrix {}
