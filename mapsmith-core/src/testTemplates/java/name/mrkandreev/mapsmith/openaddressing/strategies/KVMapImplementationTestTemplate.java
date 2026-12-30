package name.mrkandreev.mapsmith.openaddressing.strategies;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KVOpenAddressMapTemplate;
import name.mrkandreev.mapsmith.openaddressing.KVOpenAddressingStrategyTemplate;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.template.HashMapTestMatrix;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@Primitive.Template
@HashMapTestMatrix
class KVMapImplementationTestTemplate<K, V> {
  private static final String MAP_IMPLEMENTATIONS = "mapImplementations";
  private static final String HASHING_METHOD_SOURCE = "hashings";

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void startsEmpty(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);

    assertThat(map.size()).as(name).isZero();
    assertThat(map.isEmpty()).isTrue();
    assertThat(map.containsKey(k(10))).isFalse();
    assertThat(map.get(k(10))).isEqualTo(Primitive.<V>empty());
    assertThat(map.getOrDefault(k(10), v(43))).isEqualTo(v(43));
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void rejectsNegativeExpectedSize(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    assertThatThrownBy(() -> maps.apply(-1))
        .as(name)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("expectedSize must be non-negative");
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void putsAndGetsValues(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);

    assertThat(map.put(k(10), v(101))).as(name).isEqualTo(Primitive.<V>empty());
    assertThat(map.put(k(-1), v(-100))).isEqualTo(Primitive.<V>empty());

    assertThat(map.size()).isEqualTo(2);
    assertThat(map.isEmpty()).isFalse();
    assertThat(map.containsKey(k(10))).isTrue();
    assertThat(map.containsKey(k(-1))).isTrue();
    assertThat(map.get(k(10))).isEqualTo(v(101));
    assertThat(map.get(k(-1))).isEqualTo(v(-100));
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void returnsPreviousValueWhenUpdating(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);

    assertThat(map.put(k(7), v(71))).as(name).isEqualTo(Primitive.<V>empty());
    assertThat(map.put(k(7), v(700))).isEqualTo(v(71));

    assertThat(map.size()).isEqualTo(1);
    assertThat(map.get(k(7))).isEqualTo(v(700));
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void supportsZeroAsKeyAndDefaultAsValue(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);

    assertThat(map.put(k(0), Primitive.<V>empty())).as(name).isEqualTo(Primitive.<V>empty());

    assertThat(map.containsKey(k(0))).isTrue();
    assertThat(map.get(k(0))).isEqualTo(Primitive.<V>empty());
    assertThat(map.getOrDefault(k(0), v(99))).isEqualTo(Primitive.<V>empty());
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void removesValues(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);
    map.put(k(1), v(11));
    map.put(k(2), v(21));

    assertThat(map.remove(k(1))).as(name).isEqualTo(v(11));

    assertThat(map.size()).isEqualTo(1);
    assertThat(map.containsKey(k(1))).isFalse();
    assertThat(map.containsKey(k(2))).isTrue();
    assertThat(map.remove(k(1))).isEqualTo(Primitive.<V>empty());
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void keepsProbeChainSearchableAfterRemove(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(1);

    for (long key = 0; key < 100; key++) {
      map.put(k(key), v(key * 10L));
    }
    for (long key = 0; key < 100; key += 2) {
      assertThat(map.remove(k(key))).as(name).isEqualTo(v(key * 10L));
    }

    for (long key = 1; key < 100; key += 2) {
      assertThat(map.containsKey(k(key))).isTrue();
      assertThat(map.get(k(key))).isEqualTo(v(key * 10L));
    }
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void reusesDeletedOrShiftedSlots(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(1);

    for (long key = 0; key < 50; key++) {
      map.put(k(key), v(key));
    }
    for (long key = 0; key < 50; key++) {
      assertThat(map.remove(k(key))).as(name).isEqualTo(v(key));
    }
    for (long key = 50; key < 100; key++) {
      map.put(k(key), v(key * 2L));
    }

    assertThat(map.size()).isEqualTo(50);
    for (long key = 50; key < 100; key++) {
      assertThat(map.get(k(key))).isEqualTo(v(key * 2L));
    }
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void growsWhenLoadThresholdIsReached(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(1);
    int count = Math.min(10_000, Primitive.<K>cardinality());

    for (long key = 0; key < count; key++) {
      assertThat(map.put(k(key), v(key + 1L))).as(name).isEqualTo(Primitive.<V>empty());
    }

    assertThat(map.size()).isEqualTo(count);
    for (long key = 0; key < count; key++) {
      assertThat(map.get(k(key))).isEqualTo(v(key + 1L));
    }
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void clearsValues(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);
    map.put(k(1), v(11));
    map.put(k(2), v(21));

    map.clear();

    assertThat(map.size()).as(name).isZero();
    assertThat(map.isEmpty()).isTrue();
    assertThat(map.containsKey(k(1))).isFalse();
    assertThat(map.containsKey(k(2))).isFalse();
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void supportsZeroExpectedSize(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(0);

    assertThat(map.put(k(1), v(1))).as(name).isEqualTo(Primitive.<V>empty());
  }

  @Primitive.Only(keys = Primitive.Kind.DOUBLE)
  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void comparesFloatingPointKeysByBits(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(16);
    K nan = Primitive.<K>cast(Double.NaN);
    K positiveZero = Primitive.<K>cast(0.0d);
    K negativeZero = Primitive.<K>cast(-0.0d);

    map.put(nan, v(1));
    assertThat(map.put(nan, v(2))).as(name).isEqualTo(v(1));
    map.put(positiveZero, v(3));
    map.put(negativeZero, v(4));

    assertThat(map.size()).isEqualTo(3);
    assertThat(map.get(nan)).isEqualTo(v(2));
    assertThat(map.get(positiveZero)).isEqualTo(v(3));
    assertThat(map.get(negativeZero)).isEqualTo(v(4));
  }

  @Nested
  class LinearProbingConstructors {
    @Test
    void createsMapWithDefaultExpectedSize() {
      assertThat(new LinearProbingKVMapTemplate<K, V>()).isNotNull();
    }

    @Test
    void createsMapWithSpecifiedExpectedSize() {
      assertThat(new LinearProbingKVMapTemplate<K, V>(1)).isNotNull();
    }

    @ParameterizedTest
    @MethodSource(
        "name.mrkandreev.mapsmith.openaddressing.strategies.KVMapImplementationTestTemplate#hashings")
    void createsMapWithSpecifiedHashing(KeyHashing hashing) {
      assertThat(new LinearProbingKVMapTemplate<K, V>(hashing)).isNotNull();
    }
  }

  @Nested
  class RobinHoodConstructors {
    @Test
    void createsMapWithDefaultExpectedSize() {
      assertThat(new RobinHoodKVMapTemplate<K, V>()).isNotNull();
    }

    @Test
    void createsMapWithSpecifiedExpectedSize() {
      assertThat(new RobinHoodKVMapTemplate<K, V>(1)).isNotNull();
    }

    @ParameterizedTest
    @MethodSource(
        "name.mrkandreev.mapsmith.openaddressing.strategies.KVMapImplementationTestTemplate#hashings")
    void createsMapWithSpecifiedHashing(KeyHashing hashing) {
      assertThat(new RobinHoodKVMapTemplate<K, V>(hashing)).isNotNull();
    }
  }

  @ParameterizedTest
  @MethodSource(HASHING_METHOD_SOURCE)
  void supportsSwissTableConstructors(KeyHashing hashing) {
    assertThat(new SwissTableKVMapTemplate<K, V>()).isNotNull();
    assertThat(new SwissTableKVMapTemplate<K, V>(1)).isNotNull();
    assertThat(new SwissTableKVMapTemplate<K, V>(hashing)).isNotNull();
  }

  @ParameterizedTest
  @MethodSource(HASHING_METHOD_SOURCE)
  void supportsOpenAddressMapConstructors(KeyHashing hashing) {
    @SuppressWarnings("unchecked") // Strategy constants are raw for generic value types.
    KVOpenAddressingStrategyTemplate<K, V> swissTable =
        KVOpenAddressingStrategyTemplate.SWISS_TABLE;

    assertThat(new KVOpenAddressMapTemplate<K, V>()).isNotNull();
    assertThat(new KVOpenAddressMapTemplate<K, V>(1)).isNotNull();
    assertThat(new KVOpenAddressMapTemplate<K, V>(swissTable)).isNotNull();
    assertThat(new KVOpenAddressMapTemplate<K, V>(swissTable, 1)).isNotNull();
    assertThat(new KVOpenAddressMapTemplate<K, V>(swissTable, hashing)).isNotNull();
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void matchesHashMapForRandomOperations(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(1);
    Map<K, V> expected = new HashMap<>();
    SplittableRandom random = new SplittableRandom(0x6d6170736d697468L);

    for (int i = 0; i < 20_000; i++) {
      K key = k(random.nextLong(2_000L));
      V value = v(random.nextLong());
      int operation = random.nextInt(3);

      switch (operation) {
        case 0 -> {
          V previousValue = expected.getOrDefault(key, Primitive.<V>empty());
          expected.put(key, value);
          assertThat(map.put(key, value)).as(name).isEqualTo(previousValue);
        }
        case 1 -> {
          V previousValue = expected.getOrDefault(key, Primitive.<V>empty());
          expected.remove(key);
          assertThat(map.remove(key)).as(name).isEqualTo(previousValue);
        }
        default -> {
          assertThat(map.containsKey(key)).as(name).isEqualTo(expected.containsKey(key));
          assertThat(map.getOrDefault(key, v(-7))).isEqualTo(expected.getOrDefault(key, v(-7)));
        }
      }

      assertThat(map.size()).as(name).isEqualTo(expected.size());
    }
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void iteratesEntriesWithForEach(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(4);
    map.put(k(1), v(20));
    map.put(k(2), v(30));

    Map<K, V> withoutZero = new HashMap<>();
    map.forEach(withoutZero::put);
    assertThat(withoutZero).as(name).hasSize(2);

    map.put(k(0), v(10));
    Map<K, V> visited = new HashMap<>();
    map.forEach(visited::put);

    assertThat(visited).as(name).hasSize(3);
    assertThat(visited.get(k(0))).isEqualTo(v(10));
    assertThat(visited.get(k(1))).isEqualTo(v(20));
    assertThat(visited.get(k(2))).isEqualTo(v(30));
    assertThatThrownBy(() -> map.forEach(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("action must not be null");
  }

  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void supportsPutIfAbsentAndComputeIfAbsent(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(4);

    assertThat(map.putIfAbsent(k(0), v(10))).as(name).isEqualTo(Primitive.<V>empty());
    assertThat(map.putIfAbsent(k(0), v(99))).isEqualTo(v(10));
    assertThat(map.putIfAbsent(k(5), v(50))).isEqualTo(Primitive.<V>empty());
    assertThat(map.putIfAbsent(k(5), v(99))).isEqualTo(v(50));

    int[] calls = new int[1];
    assertThat(
            map.computeIfAbsent(
                k(5),
                key -> {
                  calls[0]++;
                  return v(77);
                }))
        .isEqualTo(v(50));
    assertThat(calls[0]).isZero();

    assertThat(
            map.computeIfAbsent(
                k(0),
                key -> {
                  calls[0]++;
                  return v(77);
                }))
        .isEqualTo(v(10));
    assertThat(calls[0]).isZero();

    map.remove(k(0));
    assertThat(
            map.computeIfAbsent(
                k(0),
                key -> {
                  calls[0]++;
                  return v(11);
                }))
        .isEqualTo(v(11));
    assertThat(calls[0]).isEqualTo(1);

    assertThat(
            map.computeIfAbsent(
                k(6),
                key -> {
                  calls[0]++;
                  return v(60);
                }))
        .isEqualTo(v(60));
    assertThat(calls[0]).isEqualTo(2);

    assertThatThrownBy(() -> map.computeIfAbsent(k(1), null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("mappingFunction must not be null");
  }

  @Primitive.Only(
      values = {
        Primitive.Kind.INT,
        Primitive.Kind.LONG,
        Primitive.Kind.FLOAT,
        Primitive.Kind.DOUBLE
      })
  @ParameterizedTest
  @MethodSource(MAP_IMPLEMENTATIONS)
  void supportsAddToForNumericValues(String name, IntFunction<KVMapTemplate<K, V>> maps) {
    KVMapTemplate<K, V> map = maps.apply(4);

    assertThat(map.addTo(k(0), v(5))).as(name).isEqualTo(v(5));
    assertThat(map.addTo(k(0), v(3))).isEqualTo(Primitive.<V>add(v(5), v(3)));
    assertThat(map.addTo(k(7), v(4))).isEqualTo(v(4));
    assertThat(map.addTo(k(7), v(6))).isEqualTo(Primitive.<V>add(v(4), v(6)));
    assertThat(map.size()).isEqualTo(2);
  }

  @Test
  void defaultMapMethodsWorkOnMinimalImplementations() {
    Map<K, V> backing = new HashMap<>();
    KVMapTemplate<K, V> minimal =
        new KVMapTemplate<>() {
          @Override
          public int size() {
            return backing.size();
          }

          @Override
          public boolean containsKey(K key) {
            return backing.containsKey(key);
          }

          @Override
          public V get(K key) {
            return backing.getOrDefault(key, Primitive.<V>empty());
          }

          @Override
          public V getOrDefault(K key, V defaultValue) {
            return backing.getOrDefault(key, defaultValue);
          }

          @Override
          public V put(K key, V value) {
            return orElse(backing.put(key, value), Primitive.<V>empty());
          }

          @Override
          public V remove(K key) {
            return orElse(backing.remove(key), Primitive.<V>empty());
          }

          @Override
          public void clear() {
            backing.clear();
          }
        };

    assertThat(minimal.putIfAbsent(k(1), v(10))).isEqualTo(Primitive.<V>empty());
    assertThat(minimal.putIfAbsent(k(1), v(20))).isEqualTo(v(10));
    assertThat(minimal.computeIfAbsent(k(1), key -> v(99))).isEqualTo(v(10));
    assertThat(minimal.computeIfAbsent(k(2), key -> v(20))).isEqualTo(v(20));
    if (Primitive.<V>is(
        Primitive.Kind.INT, Primitive.Kind.LONG, Primitive.Kind.FLOAT, Primitive.Kind.DOUBLE)) {
      assertThat(minimal.addTo(k(3), v(5))).isEqualTo(v(5));
      assertThat(minimal.addTo(k(3), v(2))).isEqualTo(Primitive.<V>add(v(5), v(2)));
    }
    assertThatThrownBy(() -> minimal.forEach((key, value) -> {}))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  private static <X> X orElse(X value, X fallback) {
    return value == null ? fallback : value;
  }

  private K k(long seed) {
    return Primitive.<K>value(seed);
  }

  private V v(long seed) {
    return Primitive.<V>value(seed);
  }

  private static Stream<Arguments> mapImplementations() {
    return Arrays.stream(KeyHashing.values())
        .flatMap(
            hashing ->
                Stream.of(
                    mapImplementation(
                        "linear probing " + hashing,
                        expectedSize -> new LinearProbingKVMapTemplate<>(expectedSize, hashing)),
                    mapImplementation(
                        "robin hood " + hashing,
                        expectedSize -> new RobinHoodKVMapTemplate<>(expectedSize, hashing)),
                    mapImplementation(
                        "swiss table " + hashing,
                        expectedSize -> new SwissTableKVMapTemplate<>(expectedSize, hashing)),
                    mapImplementation(
                        "open address linear probing " + hashing,
                        expectedSize ->
                            new KVOpenAddressMapTemplate<>(
                                LinearProbingKVMapTemplate::new, expectedSize, hashing)),
                    mapImplementation(
                        "open address robin hood " + hashing,
                        expectedSize ->
                            new KVOpenAddressMapTemplate<>(
                                RobinHoodKVMapTemplate::new, expectedSize, hashing)),
                    mapImplementation(
                        "open address swiss table " + hashing,
                        expectedSize ->
                            new KVOpenAddressMapTemplate<>(
                                SwissTableKVMapTemplate::new, expectedSize, hashing))));
  }

  private static <K, V> Arguments mapImplementation(
      String name, IntFunction<KVMapTemplate<K, V>> factory) {
    return Arguments.of(name, factory);
  }

  private static Stream<KeyHashing> hashings() {
    return Arrays.stream(KeyHashing.values());
  }
}
