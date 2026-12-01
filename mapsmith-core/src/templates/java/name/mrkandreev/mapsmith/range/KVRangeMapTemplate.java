package name.mrkandreev.mapsmith.range;

import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.RangeMapMatrix;

/** A map from inclusive {@code {k}} ranges to {v} values. */
@Primitive.Template
@RangeMapMatrix
public interface KVRangeMapTemplate<K, V> {
  /** Returns the number of ranges. */
  int size();

  /** Returns whether this map has no ranges. */
  default boolean isEmpty() {
    return size() == 0;
  }

  /**
   * Returns whether {@code key} is covered.
   *
   * @param key key to look up
   * @return whether covered
   */
  boolean containsKey(K key);

  /**
   * Returns the value covering {@code key}.
   *
   * @param key key to look up
   * @return mapped value
   */
  V get(K key);

  /**
   * Returns the value covering {@code key}, or {@code defaultValue}.
   *
   * @param key key to look up
   * @param defaultValue value returned when absent
   * @return mapped or default value
   */
  V getOrDefault(K key, V defaultValue);

  /**
   * Associates {@code value} with an inclusive range.
   *
   * @param fromInclusive lower bound
   * @param toInclusive upper bound
   * @param value value to store
   */
  void put(K fromInclusive, K toInclusive, V value);

  /**
   * Associates {@code value} with a bounded range.
   *
   * @param lower lower bound
   * @param lowerType lower-bound type
   * @param upper upper bound
   * @param upperType upper-bound type
   * @param value value to store
   */
  void put(K lower, BoundType lowerType, K upper, BoundType upperType, V value);

  /**
   * Associates {@code value} with an inclusive range and coalesces adjacent ranges.
   *
   * @param fromInclusive lower bound
   * @param toInclusive upper bound
   * @param value value to store
   */
  void putCoalescing(K fromInclusive, K toInclusive, V value);

  /**
   * Associates {@code value} with a bounded range and coalesces adjacent ranges.
   *
   * @param lower lower bound
   * @param lowerType lower-bound type
   * @param upper upper bound
   * @param upperType upper-bound type
   * @param value value to store
   */
  void putCoalescing(K lower, BoundType lowerType, K upper, BoundType upperType, V value);

  /**
   * Removes an inclusive range.
   *
   * @param fromInclusive lower bound
   * @param toInclusive upper bound
   */
  void remove(K fromInclusive, K toInclusive);

  /**
   * Removes a bounded range.
   *
   * @param lower lower bound
   * @param lowerType lower-bound type
   * @param upper upper bound
   * @param upperType upper-bound type
   */
  void remove(K lower, BoundType lowerType, K upper, BoundType upperType);

  /** Removes all ranges. */
  void clear();
}
