package name.mrkandreev.mapsmith;

import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A map from primitive {@code {k}} keys to {v} values. */
@Primitive.Template
@HashMapMatrix
public interface KVMapTemplate<K, V> {
  /**
   * Returns the number of entries.
   *
   * @return entry count
   */
  int size();

  /**
   * Returns whether this map has no entries.
   *
   * @return whether empty
   */
  default boolean isEmpty() {
    return size() == 0;
  }

  /**
   * Returns whether {@code key} is present.
   *
   * @param key key to look up
   * @return whether present
   */
  boolean containsKey(K key);

  /**
   * Returns the value for {@code key}.
   *
   * @param key key to look up
   * @return mapped value
   */
  V get(K key);

  /**
   * Returns the value for {@code key}, or {@code defaultValue}.
   *
   * @param key key to look up
   * @param defaultValue value returned when absent
   * @return mapped or default value
   */
  V getOrDefault(K key, V defaultValue);

  /**
   * Associates {@code value} with {@code key}.
   *
   * @param key key to store
   * @param value value to store
   * @return previous value
   */
  V put(K key, V value);

  /**
   * Removes {@code key}.
   *
   * @param key key to remove
   * @return previous value
   */
  V remove(K key);

  /** Removes all entries. */
  void clear();
}
