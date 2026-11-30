package name.mrkandreev.mapsmith.benchmarks;

import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.benchmarks.template.MapBenchmarkMatrix;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KVMapFactoryTemplate;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.openaddressing.MapSpecialization;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.runner.RunnerException;

/**
 * Compares the generated primitive {k}-to-{v} maps with a generic, boxed {@code java.util.HashMap}
 * ({@code HASH_MAP}) behind the same {@code {K}{V}Map} interface.
 *
 * <p>Batch benchmarks ({@code getExisting}, {@code putAll}) report full passes over the map per
 * second for every strategy and hash function. Single-key benchmarks report nanoseconds per call
 * for each strategy with its default hash function: they look keys up in a random order, cover
 * missing keys and mutation, and {@code getDependent} measures latency by making every lookup wait
 * for the previous one.
 */
@Primitive.Template
@MapBenchmarkMatrix
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class KVMapBenchmarkTemplate<K, V> {
  private static final long KEY_SEED = 0x4d6170736d697468L;
  private static final long PROBE_SEED = 0x50726f6265734b56L;

  /** Number of precomputed single-key probes; a power of two, so the cursor wraps with a mask. */
  private static final int PROBES = 1 << 16;

  private static final int PROBE_MASK = PROBES - 1;

  public static void main(String[] args) throws RunnerException {
    BenchmarkRunner.run(KVMapBenchmarkTemplate.class, args);
  }

  @Benchmark
  public void getExisting(PopulatedMaps<K, V> maps, Blackhole blackhole) {
    blackhole.consume(getExisting(maps.map, maps.lookupKeys));
  }

  @Benchmark
  public void putAll(Keys<K, V> keys, Blackhole blackhole) {
    blackhole.consume(putAll(keys));
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public V get(Probes<K, V> probes) {
    return probes.map.get(probes.existingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public V getMissing(Probes<K, V> probes) {
    return probes.map.get(probes.missingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public boolean containsKey(Probes<K, V> probes) {
    return probes.map.containsKey(probes.existingKeys[probes.next()]);
  }

  /** Like {@code get}, but the next key depends on this value, so lookups cannot overlap. */
  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public V getDependent(Probes<K, V> probes) {
    V value = probes.map.get(probes.existingKeys[probes.cursor]);
    probes.cursor = (probes.cursor + 1 + (int) (Primitive.<V>hashBits(value) & 1L)) & PROBE_MASK;
    return value;
  }

  /** Removes an existing key and puts it back, keeping the map at a steady size. */
  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public V churn(Probes<K, V> probes) {
    int probe = probes.next();
    K key = probes.existingKeys[probe];
    probes.map.remove(key);
    return probes.map.put(key, Primitive.<V>cast(probes.existingValues[probe]));
  }

  private static <K, V> long getExisting(KVMapTemplate<K, V> map, K[] lookupKeys) {
    long result = 0L;
    for (K key : lookupKeys) {
      result += Primitive.<V>hashBits(map.get(key));
    }
    return result;
  }

  private static <K, V> KVMapTemplate<K, V> putAll(Keys<K, V> keys) {
    return populate(keys.mapKind, keys.lookupKeys, keys.mappedValues);
  }

  /** Random keys from a fixed seed; values are {@code 1..size}. */
  private static <K, V> void fill(K[] keys, V[] values) {
    SplittableRandom random = new SplittableRandom(KEY_SEED);
    for (int i = 0; i < keys.length; i++) {
      keys[i] = Primitive.<K>value(random.nextLong());
      values[i] = Primitive.<V>value(i + 1L);
    }
  }

  private static <K, V> KVMapTemplate<K, V> populate(MapKind mapKind, K[] keys, V[] values) {
    KVMapTemplate<K, V> map = newMap(mapKind, keys.length);
    for (int i = 0; i < keys.length; i++) {
      map.put(keys[i], Primitive.<V>cast(values[i]));
    }
    return map;
  }

  private static <K, V> KVMapTemplate<K, V> newMap(MapKind mapKind, int expectedSize) {
    if (mapKind == MapKind.HASH_MAP) {
      return new HashMapAdapter<>(expectedSize);
    }
    return KVMapFactoryTemplate.create(mapKind.specialization, expectedSize, mapKind.hashing);
  }

  @State(Scope.Thread)
  public static class Keys<K, V> {
    @Param({
      "LINEAR_PROBING_MURMUR3_FINALIZER",
      "LINEAR_PROBING_FIBONACCI",
      "LINEAR_PROBING_XOR_SHIFT",
      "LINEAR_PROBING_IDENTITY",
      "ROBIN_HOOD_MURMUR3_FINALIZER",
      "ROBIN_HOOD_FIBONACCI",
      "ROBIN_HOOD_XOR_SHIFT",
      "ROBIN_HOOD_IDENTITY",
      "SWISS_TABLE_MURMUR3_FINALIZER",
      "SWISS_TABLE_FIBONACCI",
      "SWISS_TABLE_XOR_SHIFT",
      "SWISS_TABLE_IDENTITY",
      "HASH_MAP"
    })
    public MapKind mapKind;

    @Param({"1000", "100000"})
    public int size;

    K[] lookupKeys;
    V[] mappedValues;

    @Setup(Level.Trial)
    public void setUp() {
      lookupKeys = Primitive.<K>newArray(size);
      mappedValues = Primitive.<V>newArray(size);
      fill(lookupKeys, mappedValues);
    }
  }

  @State(Scope.Thread)
  public static class PopulatedMaps<K, V> extends Keys<K, V> {
    KVMapTemplate<K, V> map;

    @Setup(Level.Trial)
    @Override
    public void setUp() {
      super.setUp();
      map = populate(mapKind, lookupKeys, mappedValues);
    }
  }

  /**
   * A populated map with {@link #PROBES} random existing keys (and their values) and missing keys,
   * read in order through a wrapping cursor. Each strategy uses the factory's default hash
   * function.
   */
  @State(Scope.Thread)
  public static class Probes<K, V> {
    @Param({
      "LINEAR_PROBING_MURMUR3_FINALIZER",
      "ROBIN_HOOD_MURMUR3_FINALIZER",
      "SWISS_TABLE_MURMUR3_FINALIZER",
      "HASH_MAP"
    })
    public MapKind mapKind;

    @Param({"1000", "100000"})
    public int size;

    KVMapTemplate<K, V> map;
    K[] existingKeys;
    V[] existingValues;
    K[] missingKeys;
    int cursor;

    @Setup(Level.Trial)
    public void setUp() {
      K[] keys = Primitive.<K>newArray(size);
      V[] values = Primitive.<V>newArray(size);
      fill(keys, values);
      map = populate(mapKind, keys, values);

      existingKeys = Primitive.<K>newArray(PROBES);
      existingValues = Primitive.<V>newArray(PROBES);
      missingKeys = Primitive.<K>newArray(PROBES);
      SplittableRandom random = new SplittableRandom(PROBE_SEED);
      for (int i = 0; i < PROBES; i++) {
        int index = random.nextInt(size);
        existingKeys[i] = keys[index];
        existingValues[i] = values[index];
        K missing = Primitive.<K>value(random.nextLong());
        while (map.containsKey(missing)) {
          missing = Primitive.<K>value(random.nextLong());
        }
        missingKeys[i] = missing;
      }
    }

    int next() {
      int probe = cursor;
      cursor = (probe + 1) & PROBE_MASK;
      return probe;
    }
  }

  /** Map implementations under comparison; {@code HASH_MAP} is the generic JDK baseline. */
  public enum MapKind {
    LINEAR_PROBING_MURMUR3_FINALIZER(
        MapSpecialization.LINEAR_PROBING, KeyHashing.MURMUR3_FINALIZER),
    LINEAR_PROBING_FIBONACCI(MapSpecialization.LINEAR_PROBING, KeyHashing.FIBONACCI),
    LINEAR_PROBING_XOR_SHIFT(MapSpecialization.LINEAR_PROBING, KeyHashing.XOR_SHIFT),
    LINEAR_PROBING_IDENTITY(MapSpecialization.LINEAR_PROBING, KeyHashing.IDENTITY),
    ROBIN_HOOD_MURMUR3_FINALIZER(MapSpecialization.ROBIN_HOOD, KeyHashing.MURMUR3_FINALIZER),
    ROBIN_HOOD_FIBONACCI(MapSpecialization.ROBIN_HOOD, KeyHashing.FIBONACCI),
    ROBIN_HOOD_XOR_SHIFT(MapSpecialization.ROBIN_HOOD, KeyHashing.XOR_SHIFT),
    ROBIN_HOOD_IDENTITY(MapSpecialization.ROBIN_HOOD, KeyHashing.IDENTITY),
    SWISS_TABLE_MURMUR3_FINALIZER(MapSpecialization.SWISS_TABLE, KeyHashing.MURMUR3_FINALIZER),
    SWISS_TABLE_FIBONACCI(MapSpecialization.SWISS_TABLE, KeyHashing.FIBONACCI),
    SWISS_TABLE_XOR_SHIFT(MapSpecialization.SWISS_TABLE, KeyHashing.XOR_SHIFT),
    SWISS_TABLE_IDENTITY(MapSpecialization.SWISS_TABLE, KeyHashing.IDENTITY),
    HASH_MAP(null, null);

    private final MapSpecialization specialization;
    private final KeyHashing hashing;

    MapKind(MapSpecialization specialization, KeyHashing hashing) {
      this.specialization = specialization;
      this.hashing = hashing;
    }
  }

  /** The generic baseline: a boxed {@code java.util.HashMap} adapted to the primitive interface. */
  private record HashMapAdapter<K, V>(Map<K, V> delegate) implements KVMapTemplate<K, V> {
    private HashMapAdapter(int expectedSize) {
      this(new HashMap<>(hashMapCapacity(expectedSize)));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(K key) {
      return delegate.containsKey(key);
    }

    @Override
    public V get(K key) {
      return getOrDefault(key, Primitive.<V>empty());
    }

    @Override
    public V getOrDefault(K key, V defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public V put(K key, V value) {
      return orElse(delegate.put(key, value), Primitive.<V>empty());
    }

    @Override
    public V remove(K key) {
      return orElse(delegate.remove(key), Primitive.<V>empty());
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    private static <X> X orElse(X value, X fallback) {
      return value == null ? fallback : value;
    }

    private static int hashMapCapacity(int size) {
      return (int) (size / 0.75f) + 1;
    }
  }
}
