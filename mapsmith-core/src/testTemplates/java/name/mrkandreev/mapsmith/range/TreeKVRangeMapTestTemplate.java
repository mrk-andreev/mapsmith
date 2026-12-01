package name.mrkandreev.mapsmith.range;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.RangeMapTestMatrix;
import org.junit.jupiter.api.Test;

@Primitive.Template
@RangeMapTestMatrix
class TreeKVRangeMapTestTemplate<K, V> {
  @Test
  void startsEmpty() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    assertThat(map.size()).isZero();
    assertThat(map.isEmpty()).isTrue();
    assertThat(map.containsKey(k(10))).isFalse();
    assertThat(map.get(k(10))).isEqualTo(Primitive.<V>empty());
    assertThat(map.getOrDefault(k(10), v(43))).isEqualTo(v(43));
  }

  @Test
  void storesAndFindsRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(k(10), k(20), v(101));

    assertThat(map.size()).isEqualTo(1);
    assertThat(map.containsKey(k(9))).isFalse();
    assertThat(map.containsKey(k(10))).isTrue();
    assertThat(map.containsKey(k(20))).isTrue();
    assertThat(map.containsKey(k(21))).isFalse();
    assertThat(map.get(k(15))).isEqualTo(v(101));
  }

  @Test
  void singletonRangeOverwritesSingleKey() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();
    map.put(k(10), k(20), v(101));

    map.put(k(15), k(15), v(200));

    assertThat(map.size()).isEqualTo(3);
    assertThat(map.get(k(14))).isEqualTo(v(101));
    assertThat(map.get(k(15))).isEqualTo(v(200));
    assertThat(map.get(k(16))).isEqualTo(v(101));
  }

  @Test
  void rangePutOverwritesAndSplitsOverlaps() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();
    map.put(k(0), k(9), v(11));
    map.put(k(20), k(29), v(20));

    map.put(k(5), k(24), v(99));

    assertThat(map.size()).isEqualTo(3);
    assertThat(map.get(k(4))).isEqualTo(v(11));
    assertThat(map.get(k(5))).isEqualTo(v(99));
    assertThat(map.get(k(24))).isEqualTo(v(99));
    assertThat(map.get(k(25))).isEqualTo(v(20));
  }

  @Test
  void putDoesNotCoalesceAdjacentRangesWithSameValue() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(k(0), k(9), v(11));
    map.put(k(10), k(19), v(11));
    map.put(k(20), k(29), v(11));

    assertThat(map.size()).isEqualTo(3);
    assertThat(map.get(k(0))).isEqualTo(v(11));
    assertThat(map.get(k(29))).isEqualTo(v(11));
  }

  @Test
  void putCoalescingMergesAdjacentRangesWithEqualValues() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    // v(...) builds a fresh value on each call, so reference values are equal but not identical.
    map.putCoalescing(k(0), k(9), v(11));
    map.putCoalescing(k(10), k(19), v(11));
    map.putCoalescing(k(20), k(29), v(11));

    assertThat(map.size()).isEqualTo(1);
    assertThat(map.get(k(0))).isEqualTo(v(11));
    assertThat(map.get(k(29))).isEqualTo(v(11));
  }

  @Primitive.Only(values = Primitive.Kind.OBJECT)
  @Test
  void supportsNullValues() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(k(0), k(9), Primitive.<V>empty());

    assertThat(map.containsKey(k(5))).isTrue();
    assertThat(map.get(k(5))).isEqualTo(Primitive.<V>empty());
    assertThat(map.getOrDefault(k(5), v(43))).isEqualTo(Primitive.<V>empty());
  }

  @Test
  void removesSingleKeysAndRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();
    map.put(k(0), k(99), v(11));

    map.remove(k(50), k(50));
    map.remove(k(20), k(29));

    assertThat(map.get(k(19))).isEqualTo(v(11));
    assertThat(map.containsKey(k(20))).isFalse();
    assertThat(map.containsKey(k(29))).isFalse();
    assertThat(map.get(k(30))).isEqualTo(v(11));
    assertThat(map.containsKey(k(50))).isFalse();
    assertThat(map.get(k(51))).isEqualTo(v(11));
  }

  @Test
  void supportsKeyExtremes() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(Primitive.<K>min(), Primitive.<K>min(), v(1));
    map.put(Primitive.<K>max(), Primitive.<K>max(), v(2));

    assertThat(map.get(Primitive.<K>min())).isEqualTo(v(1));
    assertThat(map.get(Primitive.<K>max())).isEqualTo(v(2));
  }

  @Test
  void supportsOpenClosedAndUnboundedRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(k(10), BoundType.OPEN, k(20), BoundType.CLOSED, v(1));
    map.put(Primitive.<K>min(), BoundType.CLOSED, k(0), BoundType.OPEN, v(2));
    map.put(k(100), BoundType.OPEN, Primitive.<K>max(), BoundType.CLOSED, v(3));

    assertThat(map.containsKey(k(10))).isFalse();
    assertThat(map.get(k(11))).isEqualTo(v(1));
    assertThat(map.get(k(20))).isEqualTo(v(1));
    assertThat(map.get(k(-1))).isEqualTo(v(2));
    assertThat(map.containsKey(k(0))).isFalse();
    assertThat(map.containsKey(k(100))).isFalse();
    assertThat(map.get(k(101))).isEqualTo(v(3));
  }

  @Test
  void ignoresEmptyDiscreteRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(k(10), BoundType.CLOSED, k(10), BoundType.OPEN, v(1));
    map.remove(k(10), BoundType.CLOSED, k(10), BoundType.OPEN);

    assertThat(map.isEmpty()).isTrue();
  }

  @Test
  void doesNotCoalesceAdjacentRangesWithDifferentValues() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.putCoalescing(k(0), k(0), v(1));
    map.putCoalescing(k(2), k(2), v(2));
    map.putCoalescing(k(1), k(1), v(1));
    assertThat(map.size()).isEqualTo(2);
  }

  @Test
  void coalescesRangesAtMaximumKey() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.putCoalescing(Primitive.<K>decrement(Primitive.<K>max()), Primitive.<K>max(), v(3));
    map.putCoalescing(Primitive.<K>max(), Primitive.<K>max(), v(3));
    assertThat(map.get(Primitive.<K>max())).isEqualTo(v(3));
  }

  @Test
  void ignoresEmptyTypedRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.putCoalescing(
        Primitive.<K>max(), BoundType.OPEN, Primitive.<K>max(), BoundType.CLOSED, v(4));
    map.putCoalescing(
        Primitive.<K>min(), BoundType.CLOSED, Primitive.<K>min(), BoundType.OPEN, v(4));
    map.remove(Primitive.<K>max(), BoundType.OPEN, Primitive.<K>max(), BoundType.CLOSED);
    map.remove(Primitive.<K>min(), BoundType.CLOSED, Primitive.<K>min(), BoundType.OPEN);
    assertThat(map.isEmpty()).isTrue();
  }

  @Test
  void clearsRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.put(k(0), k(1), v(1));
    map.clear();
    assertThat(map.isEmpty()).isTrue();
  }

  @Test
  void coalescesForwardAndRemovesTypedRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.putCoalescing(k(2), k(2), v(1));
    map.putCoalescing(k(0), k(1), v(1));
    assertThat(map.size()).isEqualTo(1);
    map.remove(k(0), BoundType.OPEN, k(2), BoundType.OPEN);
    assertThat(map.get(k(0))).isEqualTo(v(1));
    assertThat(map.get(k(1))).isEqualTo(Primitive.<V>empty());
    assertThat(map.get(k(2))).isEqualTo(v(1));
    assertThat(map.isEmpty()).isFalse();
  }

  @Test
  void handlesNonTouchingEqualRangesAndEmptyTypedRemoval() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    map.putCoalescing(k(0), k(0), v(1));
    map.putCoalescing(k(2), k(2), v(1));
    assertThat(map.size()).isEqualTo(2);
    map.clear();
    map.putCoalescing(k(2), k(2), v(1));
    map.putCoalescing(k(0), k(0), v(1));
    assertThat(map.size()).isEqualTo(2);
    map.remove(Primitive.<K>min(), BoundType.CLOSED, Primitive.<K>min(), BoundType.OPEN);
    map.remove(k(0), BoundType.CLOSED, k(2), BoundType.CLOSED);
    map.remove(k(0), BoundType.CLOSED, k(2), BoundType.OPEN);
    map.remove(k(1), BoundType.CLOSED, k(1), BoundType.OPEN);
    assertThat(map.isEmpty()).isTrue();
  }

  @Test
  void rejectsInvalidClosedRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    assertThatThrownBy(() -> map.put(k(2), k(1), v(11)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("fromInclusive must be <= toInclusive");
    assertThatThrownBy(() -> map.remove(k(2), k(1)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("fromInclusive must be <= toInclusive");
  }

  @Test
  void rejectsNullBoundTypes() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    assertThatThrownBy(() -> map.put(k(1), null, k(2), BoundType.CLOSED, v(11)))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("lowerType must not be null");
    assertThatThrownBy(() -> map.putCoalescing(k(1), BoundType.CLOSED, k(2), null, v(11)))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("upperType must not be null");
    assertThatThrownBy(() -> map.remove(k(1), null, k(2), BoundType.CLOSED))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("lowerType must not be null");
  }

  @Test
  void rejectsInvalidTypedRanges() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();

    assertThatThrownBy(() -> map.remove(k(1), BoundType.OPEN, k(1), BoundType.OPEN))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("open range endpoints must be different");
    assertThatThrownBy(() -> map.remove(k(2), BoundType.CLOSED, k(1), BoundType.CLOSED))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("lower must be <= upper");
  }

  @Test
  void matchesPointModelForRandomOperations() {
    KVRangeMapTemplate<K, V> map = new TreeKVRangeMapTemplate<>();
    Map<K, V> expected = new HashMap<>();
    SplittableRandom random = new SplittableRandom(0x72616e67656d6170L);

    for (int i = 0; i < 10_000; i++) {
      long from = random.nextLong(-50L, 51L);
      long to = random.nextLong(from, 51L);
      int operation = random.nextInt(3);

      if (operation == 0) {
        map.remove(k(from), k(to));
        for (long key = from; key <= to; key++) {
          expected.remove(k(key));
        }
      } else {
        V value = v(random.nextLong());
        map.put(k(from), k(to), value);
        for (long key = from; key <= to; key++) {
          expected.put(k(key), value);
        }
      }

      for (long key = -50L; key <= 50L; key++) {
        assertThat(map.containsKey(k(key))).isEqualTo(expected.containsKey(k(key)));
        assertThat(map.getOrDefault(k(key), v(-7))).isEqualTo(expected.getOrDefault(k(key), v(-7)));
      }
    }
  }

  /** Maps a seed to a key; unsigned {@code char} keys are shifted so seed order is key order. */
  private K k(long seed) {
    if (Primitive.<K>is(Primitive.Kind.CHAR)) {
      return Primitive.<K>value(seed + 1_000L);
    } else {
      return Primitive.<K>value(seed);
    }
  }

  private V v(long seed) {
    return Primitive.<V>value(seed);
  }
}
