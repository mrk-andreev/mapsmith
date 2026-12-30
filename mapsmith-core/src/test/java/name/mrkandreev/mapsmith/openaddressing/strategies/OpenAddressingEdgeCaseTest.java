package name.mrkandreev.mapsmith.openaddressing.strategies;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import org.junit.jupiter.api.Test;

class OpenAddressingEdgeCaseTest {
  @Test
  void linearProbingInterleavedHandlesBackwardShiftAcrossWrapAround() {
    // Expected size 8 -> capacity 16 (mask for slots 0..15).
    // With IDENTITY hashing, keys 15, 31, 47 all hash to slot 15 and wrap into 0, 1.
    LinearProbingLongLongMap map = new LinearProbingLongLongMap(8, KeyHashing.IDENTITY);
    map.put(15L, 150L);
    map.put(31L, 310L);
    map.put(47L, 470L);
    map.put(16L, 160L); // hashes to slot 0, pushed to slot 2

    assertThat(map.remove(15L)).isEqualTo(150L);
    assertThat(map.size()).isEqualTo(3);
    assertThat(map.containsKey(15L)).isFalse();
    assertThat(map.get(31L)).isEqualTo(310L);
    assertThat(map.get(47L)).isEqualTo(470L);
    assertThat(map.get(16L)).isEqualTo(160L);

    assertThat(map.remove(31L)).isEqualTo(310L);
    assertThat(map.get(47L)).isEqualTo(470L);
    assertThat(map.get(16L)).isEqualTo(160L);
  }

  @Test
  void linearProbingSeparateHandlesBackwardShiftAcrossWrapAround() {
    LinearProbingLongIntMap map = new LinearProbingLongIntMap(8, KeyHashing.IDENTITY);
    map.put(15L, 150);
    map.put(31L, 310);
    map.put(47L, 470);
    map.put(16L, 160);

    assertThat(map.remove(15L)).isEqualTo(150);
    assertThat(map.size()).isEqualTo(3);
    assertThat(map.containsKey(15L)).isFalse();
    assertThat(map.get(31L)).isEqualTo(310);
    assertThat(map.get(47L)).isEqualTo(470);
    assertThat(map.get(16L)).isEqualTo(160);
  }

  @Test
  void linearProbingDoubleDistinguishesPositiveZeroNegativeZeroAndNan() {
    LinearProbingDoubleDoubleMap interleaved = new LinearProbingDoubleDoubleMap(4);
    LinearProbingDoubleLongMap separate = new LinearProbingDoubleLongMap(4);

    interleaved.put(0.0d, 1.0d);
    interleaved.put(-0.0d, 2.0d);
    interleaved.put(Double.NaN, 3.0d);

    separate.put(0.0d, 1L);
    separate.put(-0.0d, 2L);
    separate.put(Double.NaN, 3L);

    // Trigger rehash while all three special keys are present.
    for (int i = 1; i <= 20; i++) {
      interleaved.put(i, i * 10.0d);
      separate.put(i, i * 10L);
    }

    assertThat(interleaved.get(0.0d)).isEqualTo(1.0d);
    assertThat(interleaved.get(-0.0d)).isEqualTo(2.0d);
    assertThat(interleaved.get(Double.NaN)).isEqualTo(3.0d);
    assertThat(interleaved.remove(0.0d)).isEqualTo(1.0d);
    assertThat(interleaved.containsKey(0.0d)).isFalse();
    assertThat(interleaved.containsKey(-0.0d)).isTrue();
    assertThat(interleaved.containsKey(Double.NaN)).isTrue();

    assertThat(separate.get(0.0d)).isEqualTo(1L);
    assertThat(separate.get(-0.0d)).isEqualTo(2L);
    assertThat(separate.get(Double.NaN)).isEqualTo(3L);
    assertThat(separate.remove(-0.0d)).isEqualTo(2L);
    assertThat(separate.containsKey(0.0d)).isTrue();
    assertThat(separate.containsKey(-0.0d)).isFalse();
    assertThat(separate.containsKey(Double.NaN)).isTrue();
  }

  @Test
  void swissTablePreservesOverflowProbeChainWhenDeletingFromFullGroup() {
    // Expected size 16 -> capacity 32 (4 groups of 8 slots, groupMask = 3).
    // With IDENTITY hashing, keys that are multiples of 4 all map to group 0.
    SwissTableLongLongMap map = new SwissTableLongLongMap(16, KeyHashing.IDENTITY);
    // Fill all 8 slots of group 0, plus 2 overflow keys into group 1.
    for (int i = 0; i < 10; i++) {
      map.put(i * 4L, i + 100L);
    }

    // Deleting from full group 0 must place a tombstone so group 1 overflow keys remain reachable.
    assertThat(map.remove(0L)).isEqualTo(100L);
    assertThat(map.remove(4L)).isEqualTo(101L);
    assertThat(map.size()).isEqualTo(8);
    assertThat(map.containsKey(0L)).isFalse();
    assertThat(map.containsKey(4L)).isFalse();
    for (int i = 2; i < 10; i++) {
      assertThat(map.get(i * 4L)).isEqualTo(i + 100L);
    }

    // Reinserting reuses tombstones in group 0.
    assertThat(map.put(40L, 140L)).isEqualTo(0L);
    assertThat(map.get(40L)).isEqualTo(140L);
    assertThat(map.get(36L)).isEqualTo(109L);
  }

  @Test
  void fibonacciHashSpreadsPowerOfTwoStridedKeysAcrossLowBits() {
    Set<Integer> lowBucketsStride256 = new HashSet<>();
    Set<Integer> lowBucketsHighWord = new HashSet<>();
    for (int i = 0; i < 256; i++) {
      lowBucketsStride256.add((int) KeyHashing.FIBONACCI.hash(i * 256L) & 255);
      lowBucketsHighWord.add((int) KeyHashing.FIBONACCI.hash((long) i << 32) & 255);
    }

    // Without high-to-low mixing, stride-256 keys would all land in bucket 0.
    assertThat(lowBucketsStride256.size()).isGreaterThan(128);
    assertThat(lowBucketsHighWord.size()).isGreaterThan(128);
  }
}
