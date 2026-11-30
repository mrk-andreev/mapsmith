package name.mrkandreev.mapsmith.range;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.RangeMapMatrix;

/** A tree-backed primitive {k}-to-{v} range map. */
@Primitive.Template
@RangeMapMatrix
public final class TreeKVRangeMapTemplate<K, V> implements KVRangeMapTemplate<K, V> {
  private final TreeMap<K, Range<K, V>> ranges = new TreeMap<>();

  @Override
  public int size() {
    return ranges.size();
  }

  @Override
  public boolean containsKey(K key) {
    return rangeFor(key) != null;
  }

  @Override
  public V get(K key) {
    return getOrDefault(key, Primitive.<V>empty());
  }

  @Override
  public V getOrDefault(K key, V defaultValue) {
    Range<K, V> range = rangeFor(key);
    return range == null ? defaultValue : range.value;
  }

  @Override
  public void put(K fromInclusive, K toInclusive, V value) {
    validateClosedRange(fromInclusive, toInclusive);
    putClosed(fromInclusive, toInclusive, value, false);
  }

  @Override
  public void put(K lower, BoundType lowerType, K upper, BoundType upperType, V value) {
    putCanonical(lower, lowerType, upper, upperType, value, false);
  }

  @Override
  public void putCoalescing(K fromInclusive, K toInclusive, V value) {
    validateClosedRange(fromInclusive, toInclusive);
    putClosed(fromInclusive, toInclusive, value, true);
  }

  @Override
  public void putCoalescing(K lower, BoundType lowerType, K upper, BoundType upperType, V value) {
    putCanonical(lower, lowerType, upper, upperType, value, true);
  }

  @Override
  public void remove(K fromInclusive, K toInclusive) {
    validateClosedRange(fromInclusive, toInclusive);
    removeClosed(fromInclusive, toInclusive);
  }

  @Override
  public void remove(K lower, BoundType lowerType, K upper, BoundType upperType) {
    removeCanonical(lower, lowerType, upper, upperType);
  }

  private void removeClosed(K fromInclusive, K toInclusive) {
    Map.Entry<K, Range<K, V>> current = ranges.floorEntry(fromInclusive);
    if (current == null || Primitive.<K>lt(current.getValue().to, fromInclusive)) {
      current = ranges.ceilingEntry(fromInclusive);
    }

    while (current != null) {
      Range<K, V> range = current.getValue();
      if (Primitive.<K>gt(range.from, toInclusive)) {
        return;
      }

      Map.Entry<K, Range<K, V>> next = ranges.higherEntry(range.from);
      ranges.remove(range.from);

      if (Primitive.<K>lt(range.from, fromInclusive)) {
        ranges.put(
            range.from,
            new Range<>(range.from, Primitive.<K>decrement(fromInclusive), range.value));
      }
      if (Primitive.<K>gt(range.to, toInclusive)) {
        ranges.put(
            Primitive.<K>increment(toInclusive),
            new Range<>(Primitive.<K>increment(toInclusive), range.to, range.value));
        return;
      }

      current = next;
    }
  }

  @Override
  public void clear() {
    ranges.clear();
  }

  private Range<K, V> rangeFor(K key) {
    Map.Entry<K, Range<K, V>> entry = ranges.floorEntry(key);
    if (entry == null) {
      return null;
    }

    Range<K, V> range = entry.getValue();
    return Primitive.<K>ge(range.to, key) ? range : null;
  }

  private void putClosed(K fromInclusive, K toInclusive, V value, boolean coalesce) {
    removeClosed(fromInclusive, toInclusive);
    Range<K, V> storedRange = new Range<>(fromInclusive, toInclusive, value);
    if (coalesce) {
      putCoalescing(storedRange);
    } else {
      ranges.put(storedRange.from, storedRange);
    }
  }

  private void putCanonical(
      K lower, BoundType lowerType, K upper, BoundType upperType, V value, boolean coalesce) {
    Objects.requireNonNull(lowerType, "lowerType must not be null");
    Objects.requireNonNull(upperType, "upperType must not be null");
    validateTypedRange(lower, lowerType, upper, upperType);

    K fromInclusive = lower;
    K toInclusive = upper;
    if (lowerType == BoundType.OPEN) {
      if (Primitive.<K>equals(lower, Primitive.<K>max())) {
        return;
      }
      fromInclusive = Primitive.<K>increment(fromInclusive);
    }
    if (upperType == BoundType.OPEN) {
      if (Primitive.<K>equals(upper, Primitive.<K>min())) {
        return;
      }
      toInclusive = Primitive.<K>decrement(toInclusive);
    }

    if (Primitive.<K>le(fromInclusive, toInclusive)) {
      putClosed(fromInclusive, toInclusive, value, coalesce);
    }
  }

  private void removeCanonical(K lower, BoundType lowerType, K upper, BoundType upperType) {
    Objects.requireNonNull(lowerType, "lowerType must not be null");
    Objects.requireNonNull(upperType, "upperType must not be null");
    validateTypedRange(lower, lowerType, upper, upperType);

    K fromInclusive = lower;
    K toInclusive = upper;
    if (lowerType == BoundType.OPEN) {
      if (Primitive.<K>equals(lower, Primitive.<K>max())) {
        return;
      }
      fromInclusive = Primitive.<K>increment(fromInclusive);
    }
    if (upperType == BoundType.OPEN) {
      if (Primitive.<K>equals(upper, Primitive.<K>min())) {
        return;
      }
      toInclusive = Primitive.<K>decrement(toInclusive);
    }

    if (Primitive.<K>le(fromInclusive, toInclusive)) {
      removeClosed(fromInclusive, toInclusive);
    }
  }

  private void putCoalescing(Range<K, V> range) {
    Range<K, V> merged = mergePrevious(range);
    merged = mergeNext(merged);
    ranges.put(merged.from, merged);
  }

  private Range<K, V> mergePrevious(Range<K, V> range) {
    Map.Entry<K, Range<K, V>> previousEntry = ranges.lowerEntry(range.from);
    if (previousEntry == null) {
      return range;
    }

    Range<K, V> previous = previousEntry.getValue();
    if (!Primitive.<V>equals(previous.value, range.value)
        || areSeparated(previous.to, range.from)) {
      return range;
    }

    ranges.remove(previous.from);
    return new Range<>(previous.from, range.to, range.value);
  }

  private Range<K, V> mergeNext(Range<K, V> range) {
    Range<K, V> result = range;
    Map.Entry<K, Range<K, V>> nextEntry = ranges.ceilingEntry(result.from);
    while (nextEntry != null) {
      Range<K, V> next = nextEntry.getValue();
      if (!Primitive.<V>equals(next.value, result.value) || areSeparated(result.to, next.from)) {
        return result;
      }

      ranges.remove(next.from);
      result = new Range<>(result.from, next.to, result.value);
      nextEntry = ranges.ceilingEntry(result.from);
    }
    return result;
  }

  private static <K> boolean areSeparated(K leftTo, K rightFrom) {
    return Primitive.<K>lt(leftTo, Primitive.<K>decrement(rightFrom));
  }

  private static <K> void validateTypedRange(
      K lower, BoundType lowerType, K upper, BoundType upperType) {
    if (Primitive.<K>gt(lower, upper)) {
      throw new IllegalArgumentException("lower must be <= upper");
    }
    if (Primitive.<K>equals(lower, upper)
        && lowerType == BoundType.OPEN
        && upperType == BoundType.OPEN) {
      throw new IllegalArgumentException("open range endpoints must be different");
    }
  }

  private static <K> void validateClosedRange(K fromInclusive, K toInclusive) {
    if (Primitive.<K>gt(fromInclusive, toInclusive)) {
      throw new IllegalArgumentException("fromInclusive must be <= toInclusive");
    }
  }

  private record Range<K, V>(K from, K to, V value) {}
}
