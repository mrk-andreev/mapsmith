package name.mrkandreev.mapsmith;

import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A function that maps a primitive {@code {k}} key to a {v} value. */
@FunctionalInterface
@Primitive.Template
@HashMapMatrix
public interface KVFunctionTemplate<K, V> {
  /**
   * Computes a value for {@code key}.
   *
   * @param key input key
   * @return computed value
   */
  V apply(K key);
}
