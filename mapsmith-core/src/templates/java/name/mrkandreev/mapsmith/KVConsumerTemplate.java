package name.mrkandreev.mapsmith;

import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** An operation that accepts a primitive {@code {k}} key and a {v} value. */
@FunctionalInterface
@Primitive.Template
@HashMapMatrix
public interface KVConsumerTemplate<K, V> {
  /**
   * Performs this operation on the given entry.
   *
   * @param key entry key
   * @param value entry value
   */
  void accept(K key, V value);
}
