package name.mrkandreev.mapsmith.openaddressing;

/**
 * Hash functions for primitive keys. Every key kind is first widened to its {@code long} bits
 * ({@code double} keys through {@link Double#doubleToLongBits(double)}) and then hashed here.
 */
public enum KeyHashing {
  /** MurmurHash3 finalizer. */
  MURMUR3_FINALIZER,
  /** Fibonacci hashing with high-to-low bit mixing. */
  FIBONACCI,
  /** Xor-shift hashing. */
  XOR_SHIFT,
  /** Identity hashing. */
  IDENTITY;

  /**
   * Hashes {@code value}.
   *
   * @param value value to hash
   * @return hash value
   */
  public long hash(long value) {
    return switch (this) {
      case MURMUR3_FINALIZER -> {
        long result = value;
        result ^= result >>> 33;
        result *= 0xff51afd7ed558ccdL;
        result ^= result >>> 33;
        result *= 0xc4ceb9fe1a85ec53L;
        result ^= result >>> 33;
        yield result;
      }
      case FIBONACCI -> {
        long result = value * 0x9e3779b97f4a7c15L;
        yield result ^ (result >>> 32);
      }
      case XOR_SHIFT -> {
        long result = value;
        result ^= result >>> 32;
        result *= 0xd6e8feb86659fd93L;
        result ^= result >>> 32;
        yield result;
      }
      case IDENTITY -> value;
    };
  }
}
