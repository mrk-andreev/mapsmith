package name.mrkandreev.mapsmith.benchmarks;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
import name.mrkandreev.mapsmith.LongObjectMap;
import name.mrkandreev.mapsmith.openaddressing.LongObjectMapFactory;
import name.mrkandreev.mapsmith.openaddressing.MapSpecialization;
import org.agrona.collections.Hashing;
import org.agrona.collections.Long2ObjectHashMap;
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
 * Compares mapsmith's {@code LongObjectMap} implementations against Agrona, fastutil, HPPC, Eclipse
 * Collections, and {@code java.util.HashMap} across the same single-key and batch workloads as
 * {@code LongObjectMapBenchmark}.
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class LongObjectCompetitorBenchmark {
  private static final long KEY_SEED = 0x4d6170736d697468L;
  private static final long PROBE_SEED = 0x50726f6265734b56L;
  private static final int PROBES = 1 << 16;
  private static final int PROBE_MASK = PROBES - 1;

  public static void main(String[] args) throws RunnerException {
    BenchmarkRunner.run(LongObjectCompetitorBenchmark.class, args);
  }

  @Benchmark
  public void getExisting(PopulatedMaps maps, Blackhole blackhole) {
    blackhole.consume(getExisting(maps.map, maps.lookupKeys));
  }

  @Benchmark
  public void putAll(Keys keys, Blackhole blackhole) {
    blackhole.consume(populate(keys.library, keys.lookupKeys, keys.mappedValues));
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public Object get(Probes probes) {
    return probes.map.get(probes.existingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public Object getMissing(Probes probes) {
    return probes.map.get(probes.missingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public boolean containsKey(Probes probes) {
    return probes.map.containsKey(probes.existingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public Object getDependent(Probes probes) {
    Object value = probes.map.get(probes.existingKeys[probes.cursor]);
    int step = value == null ? 0 : (value.hashCode() & 1);
    probes.cursor = (probes.cursor + 1 + step) & PROBE_MASK;
    return value;
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public Object churn(Probes probes) {
    int probe = probes.next();
    long key = probes.existingKeys[probe];
    probes.map.remove(key);
    return probes.map.put(key, probes.existingValues[probe]);
  }

  private static long getExisting(LongObjectMap<Object> map, long[] lookupKeys) {
    long result = 0L;
    for (long key : lookupKeys) {
      Object value = map.get(key);
      result += value == null ? 0L : value.hashCode();
    }
    return result;
  }

  private static void fill(long[] keys, Object[] values) {
    SplittableRandom random = new SplittableRandom(KEY_SEED);
    for (int i = 0; i < keys.length; i++) {
      keys[i] = random.nextLong();
      values[i] = Long.valueOf(i + 1L);
    }
  }

  private static LongObjectMap<Object> populate(Library library, long[] keys, Object[] values) {
    LongObjectMap<Object> map = library.newMap(keys.length);
    for (int i = 0; i < keys.length; i++) {
      map.put(keys[i], values[i]);
    }
    return map;
  }

  @State(Scope.Thread)
  public static class Keys {
    @Param({
      "MAPSMITH_LINEAR_PROBING",
      "MAPSMITH_ROBIN_HOOD",
      "MAPSMITH_SWISS_TABLE",
      "AGRONA",
      "FASTUTIL",
      "HPPC",
      "ECLIPSE_COLLECTIONS",
      "HASH_MAP"
    })
    public Library library;

    @Param({"1000", "100000"})
    public int size;

    long[] lookupKeys;
    Object[] mappedValues;

    @Setup(Level.Trial)
    public void setUp() {
      lookupKeys = new long[size];
      mappedValues = new Object[size];
      fill(lookupKeys, mappedValues);
    }
  }

  @State(Scope.Thread)
  public static class PopulatedMaps extends Keys {
    LongObjectMap<Object> map;

    @Setup(Level.Trial)
    @Override
    public void setUp() {
      super.setUp();
      map = populate(library, lookupKeys, mappedValues);
    }
  }

  @State(Scope.Thread)
  public static class Probes {
    @Param({
      "MAPSMITH_LINEAR_PROBING",
      "MAPSMITH_ROBIN_HOOD",
      "MAPSMITH_SWISS_TABLE",
      "AGRONA",
      "FASTUTIL",
      "HPPC",
      "ECLIPSE_COLLECTIONS",
      "HASH_MAP"
    })
    public Library library;

    @Param({"1000", "100000"})
    public int size;

    LongObjectMap<Object> map;
    long[] existingKeys;
    Object[] existingValues;
    long[] missingKeys;
    int cursor;

    @Setup(Level.Trial)
    public void setUp() {
      long[] keys = new long[size];
      Object[] values = new Object[size];
      fill(keys, values);
      map = populate(library, keys, values);

      existingKeys = new long[PROBES];
      existingValues = new Object[PROBES];
      missingKeys = new long[PROBES];
      SplittableRandom random = new SplittableRandom(PROBE_SEED);
      for (int i = 0; i < PROBES; i++) {
        int index = random.nextInt(size);
        existingKeys[i] = keys[index];
        existingValues[i] = values[index];
        long missing = random.nextLong();
        while (map.containsKey(missing)) {
          missing = random.nextLong();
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

  public enum Library {
    MAPSMITH_LINEAR_PROBING {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return LongObjectMapFactory.create(MapSpecialization.LINEAR_PROBING, expectedSize);
      }
    },
    MAPSMITH_ROBIN_HOOD {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return LongObjectMapFactory.create(MapSpecialization.ROBIN_HOOD, expectedSize);
      }
    },
    MAPSMITH_SWISS_TABLE {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return LongObjectMapFactory.create(MapSpecialization.SWISS_TABLE, expectedSize);
      }
    },
    AGRONA {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return new AgronaAdapter(expectedSize);
      }
    },
    FASTUTIL {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return new FastutilAdapter(expectedSize);
      }
    },
    HPPC {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return new HppcAdapter(expectedSize);
      }
    },
    ECLIPSE_COLLECTIONS {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return new EclipseCollectionsAdapter(expectedSize);
      }
    },
    HASH_MAP {
      @Override
      LongObjectMap<Object> newMap(int expectedSize) {
        return new HashMapAdapter(expectedSize);
      }
    };

    abstract LongObjectMap<Object> newMap(int expectedSize);
  }

  private record AgronaAdapter(Long2ObjectHashMap<Object> delegate)
      implements LongObjectMap<Object> {
    private AgronaAdapter(int expectedSize) {
      this(new Long2ObjectHashMap<>(expectedSize, Hashing.DEFAULT_LOAD_FACTOR));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(long key) {
      return delegate.containsKey(key);
    }

    @Override
    public Object get(long key) {
      return delegate.get(key);
    }

    @Override
    public Object getOrDefault(long key, Object defaultValue) {
      Object value = delegate.get(key);
      return value == null ? defaultValue : value;
    }

    @Override
    public Object put(long key, Object value) {
      return delegate.put(key, value);
    }

    @Override
    public Object remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record FastutilAdapter(Long2ObjectOpenHashMap<Object> delegate)
      implements LongObjectMap<Object> {
    private FastutilAdapter(int expectedSize) {
      this(new Long2ObjectOpenHashMap<>(expectedSize));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(long key) {
      return delegate.containsKey(key);
    }

    @Override
    public Object get(long key) {
      return delegate.get(key);
    }

    @Override
    public Object getOrDefault(long key, Object defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public Object put(long key, Object value) {
      return delegate.put(key, value);
    }

    @Override
    public Object remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record HppcAdapter(com.carrotsearch.hppc.LongObjectHashMap<Object> delegate)
      implements LongObjectMap<Object> {
    private HppcAdapter(int expectedSize) {
      this(new com.carrotsearch.hppc.LongObjectHashMap<>(expectedSize));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(long key) {
      return delegate.containsKey(key);
    }

    @Override
    public Object get(long key) {
      return delegate.get(key);
    }

    @Override
    public Object getOrDefault(long key, Object defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public Object put(long key, Object value) {
      return delegate.put(key, value);
    }

    @Override
    public Object remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record EclipseCollectionsAdapter(
      org.eclipse.collections.impl.map.mutable.primitive.LongObjectHashMap<Object> delegate)
      implements LongObjectMap<Object> {
    private EclipseCollectionsAdapter(int expectedSize) {
      this(
          new org.eclipse.collections.impl.map.mutable.primitive.LongObjectHashMap<>(expectedSize));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(long key) {
      return delegate.containsKey(key);
    }

    @Override
    public Object get(long key) {
      return delegate.get(key);
    }

    @Override
    public Object getOrDefault(long key, Object defaultValue) {
      Object value = delegate.get(key);
      return value == null ? defaultValue : value;
    }

    @Override
    public Object put(long key, Object value) {
      return delegate.put(key, value);
    }

    @Override
    public Object remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record HashMapAdapter(Map<Long, Object> delegate) implements LongObjectMap<Object> {
    private HashMapAdapter(int expectedSize) {
      this(new HashMap<>(hashMapCapacity(expectedSize)));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(long key) {
      return delegate.containsKey(key);
    }

    @Override
    public Object get(long key) {
      return delegate.get(key);
    }

    @Override
    public Object getOrDefault(long key, Object defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public Object put(long key, Object value) {
      return delegate.put(key, value);
    }

    @Override
    public Object remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    private static int hashMapCapacity(int size) {
      return (int) (size / 0.75f) + 1;
    }
  }
}
