package name.mrkandreev.mapsmith.benchmarks;

import com.google.common.collect.Range;
import com.google.common.collect.TreeRangeMap;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
import name.mrkandreev.mapsmith.range.BoundType;
import name.mrkandreev.mapsmith.range.LongLongRangeMap;
import name.mrkandreev.mapsmith.range.TreeLongLongRangeMap;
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
import org.openjdk.jmh.annotations.Threads;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;
import org.openjdk.jmh.runner.RunnerException;

/**
 * Compares mapsmith's {@link TreeLongLongRangeMap} against Guava's {@link TreeRangeMap} across the
 * same range workloads as {@link LongLongRangeMapBenchmark}.
 */
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
@Threads(1)
public class LongLongRangeMapCompetitorBenchmark {
  private static final long RANGE_WIDTH = 16L;
  private static final long RANGE_STRIDE = 32L;

  public static void main(String[] args) throws RunnerException {
    BenchmarkRunner.run(LongLongRangeMapCompetitorBenchmark.class, args);
  }

  @Benchmark
  public void putAll(Ranges ranges, Blackhole blackhole) {
    blackhole.consume(putAll(ranges));
  }

  @Benchmark
  public void putCoalescingAll(Ranges ranges, Blackhole blackhole) {
    blackhole.consume(putCoalescingAll(ranges));
  }

  @Benchmark
  public void getExisting(PopulatedMaps maps, Blackhole blackhole) {
    blackhole.consume(getExisting(maps.map, maps.existingLookupKeys));
  }

  @Benchmark
  public void getMissing(PopulatedMaps maps, Blackhole blackhole) {
    blackhole.consume(getMissing(maps.map, maps.missingLookupKeys));
  }

  @Benchmark
  public void containsExisting(PopulatedMaps maps, Blackhole blackhole) {
    blackhole.consume(containsExisting(maps.map, maps.existingLookupKeys));
  }

  @Benchmark
  public void removeAll(RemovableMaps maps, Blackhole blackhole) {
    blackhole.consume(removeAll(maps.map, maps.fromInclusive, maps.toInclusive));
  }

  @Benchmark
  public void putOverlappingAll(Ranges ranges, Blackhole blackhole) {
    blackhole.consume(putOverlappingAll(ranges));
  }

  private static LongLongRangeMap putOverlappingAll(Ranges ranges) {
    LongLongRangeMap map = ranges.library.newMap();
    for (int i = 0; i < ranges.overlapFrom.length; i++) {
      map.put(ranges.overlapFrom[i], ranges.overlapTo[i], ranges.mappedValues[i]);
    }
    return map;
  }

  private static LongLongRangeMap putAll(Ranges ranges) {
    LongLongRangeMap map = ranges.library.newMap();
    for (int i = 0; i < ranges.fromInclusive.length; i++) {
      map.put(ranges.fromInclusive[i], ranges.toInclusive[i], ranges.mappedValues[i]);
    }
    return map;
  }

  private static LongLongRangeMap putCoalescingAll(Ranges ranges) {
    LongLongRangeMap map = ranges.library.newMap();
    for (int i = 0; i < ranges.fromInclusive.length; i++) {
      map.putCoalescing(ranges.fromInclusive[i], ranges.toInclusive[i], ranges.coalescingValues[i]);
    }
    return map;
  }

  private static long getExisting(LongLongRangeMap map, long[] keys) {
    long result = 0L;
    for (long key : keys) {
      result += map.get(key);
    }
    return result;
  }

  private static long getMissing(LongLongRangeMap map, long[] keys) {
    long result = 0L;
    for (long key : keys) {
      result += map.getOrDefault(key, -1L);
    }
    return result;
  }

  private static int containsExisting(LongLongRangeMap map, long[] keys) {
    int result = 0;
    for (long key : keys) {
      if (map.containsKey(key)) {
        result++;
      }
    }
    return result;
  }

  private static LongLongRangeMap removeAll(LongLongRangeMap map, long[] from, long[] to) {
    for (int i = 0; i < from.length; i++) {
      map.remove(from[i], to[i]);
    }
    return map;
  }

  @State(Scope.Thread)
  public static class Ranges {
    @Param({"MAPSMITH_TREE_RANGE_MAP", "GUAVA_TREE_RANGE_MAP"})
    public Library library;

    @Param({"1000", "100000"})
    public int size;

    long[] fromInclusive;
    long[] toInclusive;
    long[] mappedValues;
    long[] coalescingValues;
    long[] existingLookupKeys;
    long[] missingLookupKeys;
    long[] overlapFrom;
    long[] overlapTo;

    @Setup(Level.Trial)
    public void setUp() {
      fromInclusive = new long[size];
      toInclusive = new long[size];
      mappedValues = new long[size];
      coalescingValues = new long[size];
      existingLookupKeys = new long[size];
      missingLookupKeys = new long[size];
      overlapFrom = new long[size];
      overlapTo = new long[size];

      SplittableRandom random = new SplittableRandom(0x72616e67656d6170L);
      for (int i = 0; i < size; i++) {
        long from = i * RANGE_STRIDE;
        fromInclusive[i] = from;
        toInclusive[i] = from + RANGE_WIDTH - 1L;
        mappedValues[i] = random.nextLong();
        coalescingValues[i] = i / 10L;
        existingLookupKeys[i] = from + random.nextLong(RANGE_WIDTH);
        missingLookupKeys[i] = from + RANGE_WIDTH;
        long ovFrom = i * (RANGE_WIDTH / 2L);
        overlapFrom[i] = ovFrom;
        overlapTo[i] = ovFrom + RANGE_WIDTH + (i & 7);
      }
    }
  }

  @State(Scope.Thread)
  public static class PopulatedMaps extends Ranges {
    LongLongRangeMap map;

    @Setup(Level.Trial)
    @Override
    public void setUp() {
      super.setUp();
      map = putAll(this);
    }
  }

  @State(Scope.Thread)
  public static class RemovableMaps extends Ranges {
    LongLongRangeMap map;

    @Setup(Level.Invocation)
    @Override
    public void setUp() {
      super.setUp();
      map = putAll(this);
    }
  }

  public enum Library {
    MAPSMITH_TREE_RANGE_MAP {
      @Override
      LongLongRangeMap newMap() {
        return new TreeLongLongRangeMap();
      }
    },
    GUAVA_TREE_RANGE_MAP {
      @Override
      LongLongRangeMap newMap() {
        return new GuavaTreeRangeMapAdapter();
      }
    };

    abstract LongLongRangeMap newMap();
  }

  private record GuavaTreeRangeMapAdapter(TreeRangeMap<Long, Long> delegate)
      implements LongLongRangeMap {
    private GuavaTreeRangeMapAdapter() {
      this(TreeRangeMap.create());
    }

    @Override
    public int size() {
      return delegate.asMapOfRanges().size();
    }

    @Override
    public boolean containsKey(long key) {
      return delegate.get(key) != null;
    }

    @Override
    public long get(long key) {
      Long value = delegate.get(key);
      return value == null ? 0L : value;
    }

    @Override
    public long getOrDefault(long key, long defaultValue) {
      Long value = delegate.get(key);
      return value == null ? defaultValue : value;
    }

    @Override
    public void put(long fromInclusive, long toInclusive, long value) {
      delegate.put(Range.closed(fromInclusive, toInclusive), value);
    }

    @Override
    public void put(long lower, BoundType lowerType, long upper, BoundType upperType, long value) {
      delegate.put(toRange(lower, lowerType, upper, upperType), value);
    }

    @Override
    public void putCoalescing(long fromInclusive, long toInclusive, long value) {
      delegate.putCoalescing(Range.closed(fromInclusive, toInclusive), value);
    }

    @Override
    public void putCoalescing(
        long lower, BoundType lowerType, long upper, BoundType upperType, long value) {
      delegate.putCoalescing(toRange(lower, lowerType, upper, upperType), value);
    }

    @Override
    public void remove(long fromInclusive, long toInclusive) {
      delegate.remove(Range.closed(fromInclusive, toInclusive));
    }

    @Override
    public void remove(long lower, BoundType lowerType, long upper, BoundType upperType) {
      delegate.remove(toRange(lower, lowerType, upper, upperType));
    }

    @Override
    public void clear() {
      delegate.clear();
    }

    private static Range<Long> toRange(
        long lower, BoundType lowerType, long upper, BoundType upperType) {
      return Range.range(lower, toGuavaBound(lowerType), upper, toGuavaBound(upperType));
    }

    private static com.google.common.collect.BoundType toGuavaBound(BoundType type) {
      return type == BoundType.CLOSED
          ? com.google.common.collect.BoundType.CLOSED
          : com.google.common.collect.BoundType.OPEN;
    }
  }
}
