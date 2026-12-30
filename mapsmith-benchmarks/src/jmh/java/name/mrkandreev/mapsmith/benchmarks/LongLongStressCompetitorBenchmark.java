package name.mrkandreev.mapsmith.benchmarks;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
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
import org.openjdk.jmh.runner.RunnerException;

/**
 * Stress-tests mapsmith against Agrona, fastutil, HPPC, and Eclipse Collections under high load
 * (~61% fill ratio at 160,000 entries in a 262,144-slot table) and adversarial key distributions
 * (random, stride-256, and high-word-only keys).
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 3, time = 1)
@Fork(1)
public class LongLongStressCompetitorBenchmark {
  private static final long KEY_SEED = 0x4d6170736d697468L;
  private static final long PROBE_SEED = 0x50726f6265734b56L;
  private static final int PROBES = 1 << 16;
  private static final int PROBE_MASK = PROBES - 1;

  public static void main(String[] args) throws RunnerException {
    BenchmarkRunner.run(LongLongStressCompetitorBenchmark.class, args);
  }

  @Benchmark
  public long get(StressState state) {
    return state.map.get(state.existingKeys[state.next()]);
  }

  @Benchmark
  public long getMissing(StressState state) {
    return state.map.get(state.missingKeys[state.next()]);
  }

  @Benchmark
  public long getDependent(StressState state) {
    long value = state.map.get(state.existingKeys[state.cursor]);
    state.cursor = (state.cursor + 1 + (int) (value & 1L)) & PROBE_MASK;
    return value;
  }

  @State(Scope.Thread)
  public static class StressState {
    @Param({
      "MAPSMITH_LINEAR_PROBING",
      "MAPSMITH_ROBIN_HOOD",
      "MAPSMITH_SWISS_TABLE",
      "ECLIPSE_COLLECTIONS",
      "FASTUTIL",
      "HPPC",
      "AGRONA"
    })
    public Library library;

    @Param({"RANDOM", "STRIDE_256", "HIGH_WORD"})
    public KeyDistribution distribution;

    @Param({"160000"})
    public int size;

    LongLongMap map;
    long[] existingKeys;
    long[] missingKeys;
    int cursor;

    @Setup(Level.Trial)
    public void setUp() {
      long[] keys = new long[size];
      distribution.fillKeys(keys);
      map = library.newMap(size);
      for (int i = 0; i < size; i++) {
        map.put(keys[i], i + 1L);
      }

      existingKeys = new long[PROBES];
      missingKeys = new long[PROBES];
      SplittableRandom random = new SplittableRandom(PROBE_SEED);
      for (int i = 0; i < PROBES; i++) {
        existingKeys[i] = keys[random.nextInt(size)];
        long missing = distribution.missingKey(size, i, random);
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

  public enum KeyDistribution {
    RANDOM {
      @Override
      void fillKeys(long[] keys) {
        SplittableRandom random = new SplittableRandom(KEY_SEED);
        for (int i = 0; i < keys.length; i++) {
          keys[i] = random.nextLong();
        }
      }

      @Override
      long missingKey(int size, int index, SplittableRandom random) {
        return random.nextLong();
      }
    },
    STRIDE_256 {
      @Override
      void fillKeys(long[] keys) {
        for (int i = 0; i < keys.length; i++) {
          keys[i] = (i + 1L) * 256L;
        }
      }

      @Override
      long missingKey(int size, int index, SplittableRandom random) {
        return (size + 1L + random.nextInt(size)) * 256L;
      }
    },
    HIGH_WORD {
      @Override
      void fillKeys(long[] keys) {
        for (int i = 0; i < keys.length; i++) {
          keys[i] = (i + 1L) << 32;
        }
      }

      @Override
      long missingKey(int size, int index, SplittableRandom random) {
        return (size + 1L + random.nextInt(size)) << 32;
      }
    };

    abstract void fillKeys(long[] keys);

    abstract long missingKey(int size, int index, SplittableRandom random);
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
    ECLIPSE_COLLECTIONS {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new EclipseAdapter(expectedSize);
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
    AGRONA {
      @Override
      LongLongMap newMap(int expectedSize) {
        return new AgronaAdapter(expectedSize);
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
  }

  private record EclipseAdapter(
      org.eclipse.collections.impl.map.mutable.primitive.LongLongHashMap delegate)
      implements LongLongMap {
    private EclipseAdapter(int expectedSize) {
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
  }
}
