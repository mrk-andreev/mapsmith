package name.mrkandreev.mapsmith.benchmarks;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
import name.mrkandreev.mapsmith.LongLongConsumer;
import name.mrkandreev.mapsmith.LongLongMap;
import name.mrkandreev.mapsmith.openaddressing.LongLongMapFactory;
import name.mrkandreev.mapsmith.openaddressing.MapSpecialization;
import org.agrona.collections.Hashing;
import org.agrona.collections.Long2LongHashMap;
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
 * Compares mapsmith's {@code LongLongMap} implementations against Agrona, fastutil, HPPC, Eclipse
 * Collections, and {@code java.util.HashMap} across the same single-key and batch workloads as
 * {@code LongLongMapBenchmark}.
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class LongLongCompetitorBenchmark {
  private static final long KEY_SEED = 0x4d6170736d697468L;
  private static final long PROBE_SEED = 0x50726f6265734b56L;
  private static final int PROBES = 1 << 16;
  private static final int PROBE_MASK = PROBES - 1;

  public static void main(String[] args) throws RunnerException {
    BenchmarkRunner.run(LongLongCompetitorBenchmark.class, args);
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
  public long get(Probes probes) {
    return probes.map.get(probes.existingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public long getMissing(Probes probes) {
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
  public long getDependent(Probes probes) {
    long value = probes.map.get(probes.existingKeys[probes.cursor]);
    probes.cursor = (probes.cursor + 1 + (int) (value & 1L)) & PROBE_MASK;
    return value;
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public long churn(Probes probes) {
    int probe = probes.next();
    long key = probes.existingKeys[probe];
    probes.map.remove(key);
    return probes.map.put(key, probes.existingValues[probe]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public long putUpdate(Probes probes) {
    int probe = probes.next();
    return probes.map.put(probes.existingKeys[probe], probes.existingValues[probe]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public long removeMissing(Probes probes) {
    return probes.map.remove(probes.missingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.MICROSECONDS)
  public int clearMap(PopulatedMaps maps) {
    maps.map.put(maps.lookupKeys[0], 1L);
    maps.map.clear();
    return maps.map.size();
  }

  @Benchmark
  public long forEachEntry(PopulatedMaps maps) {
    long[] sum = new long[1];
    maps.map.forEach((key, value) -> sum[0] += key ^ value);
    return sum[0];
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public long addToExisting(Probes probes) {
    return probes.map.addTo(probes.existingKeys[probes.next()], 1L);
  }

  private static long getExisting(LongLongMap map, long[] lookupKeys) {
    long result = 0L;
    for (long key : lookupKeys) {
      result += map.get(key);
    }
    return result;
  }

  private static void fill(long[] keys, long[] values) {
    SplittableRandom random = new SplittableRandom(KEY_SEED);
    for (int i = 0; i < keys.length; i++) {
      keys[i] = random.nextLong();
      values[i] = i + 1L;
    }
  }

  private static LongLongMap populate(Library library, long[] keys, long[] values) {
    LongLongMap map = library.newMap(keys.length);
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
    long[] mappedValues;

    @Setup(Level.Trial)
    public void setUp() {
      lookupKeys = new long[size];
      mappedValues = new long[size];
      fill(lookupKeys, mappedValues);
    }
  }

  @State(Scope.Thread)
  public static class PopulatedMaps extends Keys {
    LongLongMap map;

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

    LongLongMap map;
    long[] existingKeys;
    long[] existingValues;
    long[] missingKeys;
    int cursor;

    @Setup(Level.Trial)
    public void setUp() {
      long[] keys = new long[size];
      long[] values = new long[size];
      fill(keys, values);
      map = populate(library, keys, values);

      existingKeys = new long[PROBES];
      existingValues = new long[PROBES];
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
      LongLongMap newMap(int expectedSize) {
        return LongLongMapFactory.create(MapSpecialization.LINEAR_PROBING, expectedSize);
      }
    },
    MAPSMITH_ROBIN_HOOD {
      @Override
      LongLongMap newMap(int expectedSize) {
        return LongLongMapFactory.create(MapSpecialization.ROBIN_HOOD, expectedSize);
      }
    },
    MAPSMITH_SWISS_TABLE {
      @Override
      LongLongMap newMap(int expectedSize) {
        return LongLongMapFactory.create(MapSpecialization.SWISS_TABLE, expectedSize);
      }
    },
    AGRONA {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new AgronaAdapter(expectedSize);
      }
    },
    FASTUTIL {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new FastutilAdapter(expectedSize);
      }
    },
    HPPC {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new HppcAdapter(expectedSize);
      }
    },
    ECLIPSE_COLLECTIONS {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new EclipseCollectionsAdapter(expectedSize);
      }
    },
    HASH_MAP {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new HashMapAdapter(expectedSize);
      }
    };

    abstract LongLongMap newMap(int expectedSize);
  }

  private record AgronaAdapter(Long2LongHashMap delegate) implements LongLongMap {
    private AgronaAdapter(int expectedSize) {
      this(new Long2LongHashMap(expectedSize, Hashing.DEFAULT_LOAD_FACTOR, 0L));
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
    public long get(long key) {
      return delegate.get(key);
    }

    @Override
    public long getOrDefault(long key, long defaultValue) {
      long value = delegate.get(key);
      return value == 0L ? defaultValue : value;
    }

    @Override
    public long put(long key, long value) {
      return delegate.put(key, value);
    }

    @Override
    public long remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    @Override
    public void forEach(LongLongConsumer action) {
      delegate.longForEach(action::accept);
    }

    @Override
    public long addTo(long key, long delta) {
      long updated = delegate.get(key) + delta;
      delegate.put(key, updated);
      return updated;
    }
  }

  private record FastutilAdapter(Long2LongOpenHashMap delegate) implements LongLongMap {
    private FastutilAdapter(int expectedSize) {
      this(new Long2LongOpenHashMap(expectedSize));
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
    public long get(long key) {
      return delegate.get(key);
    }

    @Override
    public long getOrDefault(long key, long defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public long put(long key, long value) {
      return delegate.put(key, value);
    }

    @Override
    public long remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    @Override
    public void forEach(LongLongConsumer action) {
      delegate
          .long2LongEntrySet()
          .fastForEach(e -> action.accept(e.getLongKey(), e.getLongValue()));
    }

    @Override
    public long addTo(long key, long delta) {
      return delegate.addTo(key, delta) + delta;
    }
  }

  private record HppcAdapter(com.carrotsearch.hppc.LongLongHashMap delegate)
      implements LongLongMap {
    private HppcAdapter(int expectedSize) {
      this(new com.carrotsearch.hppc.LongLongHashMap(expectedSize));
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
    public long get(long key) {
      return delegate.get(key);
    }

    @Override
    public long getOrDefault(long key, long defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public long put(long key, long value) {
      return delegate.put(key, value);
    }

    @Override
    public long remove(long key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    @Override
    public void forEach(LongLongConsumer action) {
      delegate.forEach((com.carrotsearch.hppc.procedures.LongLongProcedure) action::accept);
    }

    @Override
    public long addTo(long key, long delta) {
      return delegate.addTo(key, delta);
    }
  }

  private record EclipseCollectionsAdapter(
      org.eclipse.collections.impl.map.mutable.primitive.LongLongHashMap delegate)
      implements LongLongMap {
    private EclipseCollectionsAdapter(int expectedSize) {
      this(new org.eclipse.collections.impl.map.mutable.primitive.LongLongHashMap(expectedSize));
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
    public long get(long key) {
      return delegate.get(key);
    }

    @Override
    public long getOrDefault(long key, long defaultValue) {
      return delegate.getIfAbsent(key, defaultValue);
    }

    @Override
    public long put(long key, long value) {
      delegate.put(key, value);
      return 0L;
    }

    @Override
    public long remove(long key) {
      return delegate.removeKeyIfAbsent(key, 0L);
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    @Override
    public void forEach(LongLongConsumer action) {
      delegate.forEachKeyValue(action::accept);
    }

    @Override
    public long addTo(long key, long delta) {
      return delegate.addToValue(key, delta);
    }
  }

  private record HashMapAdapter(Map<Long, Long> delegate) implements LongLongMap {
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
    public long get(long key) {
      return getOrDefault(key, 0L);
    }

    @Override
    public long getOrDefault(long key, long defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public long put(long key, long value) {
      Long previous = delegate.put(key, value);
      return previous == null ? 0L : previous;
    }

    @Override
    public long remove(long key) {
      Long previous = delegate.remove(key);
      return previous == null ? 0L : previous;
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    @Override
    public void forEach(LongLongConsumer action) {
      delegate.forEach(action::accept);
    }

    @Override
    public long addTo(long key, long delta) {
      return delegate.merge(key, delta, Long::sum);
    }

    private static int hashMapCapacity(int size) {
      return (int) (size / 0.75f) + 1;
    }
  }
}
