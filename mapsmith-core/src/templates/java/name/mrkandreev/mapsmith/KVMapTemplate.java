package name.mrkandreev.mapsmith;

import java.util.Objects;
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

  /**
   * Performs {@code action} for each entry in this map.
   *
   * @param action consumer invoked for each entry
   */
  default void forEach(KVConsumerTemplate<K, V> action) {
    Objects.requireNonNull(action, "action must not be null");
    throw new UnsupportedOperationException("forEach is not supported by " + getClass().getName());
  }

  /**
   * Associates {@code value} with {@code key} only if {@code key} is not already present.
   *
   * @param key key to store
   * @param value value to store if absent
   * @return existing value if present, otherwise the empty value
   */
  default V putIfAbsent(K key, V value) {
    if (containsKey(key)) {
      return get(key);
    }
    put(key, value);
    return Primitive.<V>empty();
  }

  /**
   * Returns the value for {@code key}, computing and storing it via {@code mappingFunction} if
   * absent.
   *
   * @param key key to look up
   * @param mappingFunction function computing a value when {@code key} is absent
   * @return existing or newly computed value
   */
  default V computeIfAbsent(K key, KVFunctionTemplate<K, V> mappingFunction) {
    Objects.requireNonNull(mappingFunction, "mappingFunction must not be null");
    if (containsKey(key)) {
      return get(key);
    }
    V value = mappingFunction.apply(key);
    put(key, value);
    return value;
  }

  /**
   * Adds {@code delta} to the value associated with {@code key}, inserting {@code delta} if {@code
   * key} is absent, and returns the updated value.
   *
   * @param key key to update
   * @param delta amount to add
   * @return updated value
   */
  @Primitive.Only(
      values = {
        Primitive.Kind.INT,
        Primitive.Kind.LONG,
        Primitive.Kind.FLOAT,
        Primitive.Kind.DOUBLE
      })
  default V addTo(K key, V delta) {
    V updated = Primitive.<V>add(get(key), delta);
    put(key, updated);
    return updated;
  }
}
