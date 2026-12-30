package name.mrkandreev.mapsmith.benchmarks;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
import name.mrkandreev.mapsmith.IntIntMap;
import name.mrkandreev.mapsmith.openaddressing.IntIntMapFactory;
import name.mrkandreev.mapsmith.openaddressing.MapSpecialization;
import org.agrona.collections.Hashing;
import org.agrona.collections.Int2IntHashMap;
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
 * Compares mapsmith's {@code IntIntMap} implementations against Agrona, fastutil, HPPC, Eclipse
 * Collections, and {@code java.util.HashMap} across the same single-key and batch workloads as
 * {@code IntIntMapBenchmark}.
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class IntIntCompetitorBenchmark {
  private static final long KEY_SEED = 0x4d6170736d697468L;
  private static final long PROBE_SEED = 0x50726f6265734b56L;
  private static final int PROBES = 1 << 16;
  private static final int PROBE_MASK = PROBES - 1;

  public static void main(String[] args) throws RunnerException {
    BenchmarkRunner.run(IntIntCompetitorBenchmark.class, args);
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
  public int get(Probes probes) {
    return probes.map.get(probes.existingKeys[probes.next()]);
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public int getMissing(Probes probes) {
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
  public int getDependent(Probes probes) {
    int value = probes.map.get(probes.existingKeys[probes.cursor]);
    probes.cursor = (probes.cursor + 1 + (value & 1)) & PROBE_MASK;
    return value;
  }

  @Benchmark
  @BenchmarkMode(Mode.AverageTime)
  @OutputTimeUnit(TimeUnit.NANOSECONDS)
  public int churn(Probes probes) {
    int probe = probes.next();
    int key = probes.existingKeys[probe];
    probes.map.remove(key);
    return probes.map.put(key, probes.existingValues[probe]);
  }

  private static long getExisting(IntIntMap map, int[] lookupKeys) {
    long result = 0L;
    for (int key : lookupKeys) {
      result += map.get(key);
    }
    return result;
  }

  private static void fill(int[] keys, int[] values) {
    SplittableRandom random = new SplittableRandom(KEY_SEED);
    for (int i = 0; i < keys.length; i++) {
      keys[i] = (int) random.nextLong();
      values[i] = i + 1;
    }
  }

  private static IntIntMap populate(Library library, int[] keys, int[] values) {
    IntIntMap map = library.newMap(keys.length);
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

    int[] lookupKeys;
    int[] mappedValues;

    @Setup(Level.Trial)
    public void setUp() {
      lookupKeys = new int[size];
      mappedValues = new int[size];
      fill(lookupKeys, mappedValues);
    }
  }

  @State(Scope.Thread)
  public static class PopulatedMaps extends Keys {
    IntIntMap map;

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

    IntIntMap map;
    int[] existingKeys;
    int[] existingValues;
    int[] missingKeys;
    int cursor;

    @Setup(Level.Trial)
    public void setUp() {
      int[] keys = new int[size];
      int[] values = new int[size];
      fill(keys, values);
      map = populate(library, keys, values);

      existingKeys = new int[PROBES];
      existingValues = new int[PROBES];
      missingKeys = new int[PROBES];
      SplittableRandom random = new SplittableRandom(PROBE_SEED);
      for (int i = 0; i < PROBES; i++) {
        int index = random.nextInt(size);
        existingKeys[i] = keys[index];
        existingValues[i] = values[index];
        int missing = (int) random.nextLong();
        while (map.containsKey(missing)) {
          missing = (int) random.nextLong();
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
      IntIntMap newMap(int expectedSize) {
        return IntIntMapFactory.create(MapSpecialization.LINEAR_PROBING, expectedSize);
      }
    },
    MAPSMITH_ROBIN_HOOD {
      @Override
      IntIntMap newMap(int expectedSize) {
        return IntIntMapFactory.create(MapSpecialization.ROBIN_HOOD, expectedSize);
      }
    },
    MAPSMITH_SWISS_TABLE {
      @Override
      IntIntMap newMap(int expectedSize) {
        return IntIntMapFactory.create(MapSpecialization.SWISS_TABLE, expectedSize);
      }
    },
    AGRONA {
      @Override
      IntIntMap newMap(int expectedSize) {
        return new AgronaAdapter(expectedSize);
      }
    },
    FASTUTIL {
      @Override
      IntIntMap newMap(int expectedSize) {
        return new FastutilAdapter(expectedSize);
      }
    },
    HPPC {
      @Override
      IntIntMap newMap(int expectedSize) {
        return new HppcAdapter(expectedSize);
      }
    },
    ECLIPSE_COLLECTIONS {
      @Override
      IntIntMap newMap(int expectedSize) {
        return new EclipseCollectionsAdapter(expectedSize);
      }
    },
    HASH_MAP {
      @Override
      IntIntMap newMap(int expectedSize) {
        return new HashMapAdapter(expectedSize);
      }
    };

    abstract IntIntMap newMap(int expectedSize);
  }

  private record AgronaAdapter(Int2IntHashMap delegate) implements IntIntMap {
    private AgronaAdapter(int expectedSize) {
      this(new Int2IntHashMap(expectedSize, Hashing.DEFAULT_LOAD_FACTOR, 0));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(int key) {
      return delegate.containsKey(key);
    }

    @Override
    public int get(int key) {
      return delegate.get(key);
    }

    @Override
    public int getOrDefault(int key, int defaultValue) {
      int value = delegate.get(key);
      return value == 0 ? defaultValue : value;
    }

    @Override
    public int put(int key, int value) {
      return delegate.put(key, value);
    }

    @Override
    public int remove(int key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record FastutilAdapter(Int2IntOpenHashMap delegate) implements IntIntMap {
    private FastutilAdapter(int expectedSize) {
      this(new Int2IntOpenHashMap(expectedSize));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(int key) {
      return delegate.containsKey(key);
    }

    @Override
    public int get(int key) {
      return delegate.get(key);
    }

    @Override
    public int getOrDefault(int key, int defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public int put(int key, int value) {
      return delegate.put(key, value);
    }

    @Override
    public int remove(int key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record HppcAdapter(com.carrotsearch.hppc.IntIntHashMap delegate) implements IntIntMap {
    private HppcAdapter(int expectedSize) {
      this(new com.carrotsearch.hppc.IntIntHashMap(expectedSize));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(int key) {
      return delegate.containsKey(key);
    }

    @Override
    public int get(int key) {
      return delegate.get(key);
    }

    @Override
    public int getOrDefault(int key, int defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public int put(int key, int value) {
      return delegate.put(key, value);
    }

    @Override
    public int remove(int key) {
      return delegate.remove(key);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record EclipseCollectionsAdapter(
      org.eclipse.collections.impl.map.mutable.primitive.IntIntHashMap delegate)
      implements IntIntMap {
    private EclipseCollectionsAdapter(int expectedSize) {
      this(new org.eclipse.collections.impl.map.mutable.primitive.IntIntHashMap(expectedSize));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(int key) {
      return delegate.containsKey(key);
    }

    @Override
    public int get(int key) {
      return delegate.get(key);
    }

    @Override
    public int getOrDefault(int key, int defaultValue) {
      return delegate.getIfAbsent(key, defaultValue);
    }

    @Override
    public int put(int key, int value) {
      delegate.put(key, value);
      return 0;
    }

    @Override
    public int remove(int key) {
      return delegate.removeKeyIfAbsent(key, 0);
    }

    @Override
    public void clear() {
      delegate.clear();
    }
  }

  private record HashMapAdapter(Map<Integer, Integer> delegate) implements IntIntMap {
    private HashMapAdapter(int expectedSize) {
      this(new HashMap<>(hashMapCapacity(expectedSize)));
    }

    @Override
    public int size() {
      return delegate.size();
    }

    @Override
    public boolean containsKey(int key) {
      return delegate.containsKey(key);
    }

    @Override
    public int get(int key) {
      return getOrDefault(key, 0);
    }

    @Override
    public int getOrDefault(int key, int defaultValue) {
      return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public int put(int key, int value) {
      Integer previous = delegate.put(key, value);
      return previous == null ? 0 : previous;
    }

    @Override
    public int remove(int key) {
      Integer previous = delegate.remove(key);
      return previous == null ? 0 : previous;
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
