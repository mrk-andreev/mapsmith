package name.mrkandreev.mapsmith.openaddressing;

import java.util.Objects;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** Factory for primitive {k}-to-{v} maps. */
@Primitive.Template
@HashMapMatrix
public final class KVMapFactoryTemplate {
  private KVMapFactoryTemplate() {}

  /**
   * Creates a map using the default hash function.
   *
   * @param specialization implementation to use
   * @return new map
   */
  public static <K, V> KVMapTemplate<K, V> create(MapSpecialization specialization) {
    return create(specialization, KeyHashing.MURMUR3_FINALIZER);
  }

  /**
   * Creates a map using the default hash function.
   *
   * @param specialization implementation to use
   * @param expectedSize expected entry count
   * @return new map
   */
  public static <K, V> KVMapTemplate<K, V> create(
      MapSpecialization specialization, int expectedSize) {
    return create(specialization, expectedSize, KeyHashing.MURMUR3_FINALIZER);
  }

  /**
   * Creates a map.
   *
   * @param specialization implementation to use
   * @param hashing hash function
   * @return new map
   */
  public static <K, V> KVMapTemplate<K, V> create(
      MapSpecialization specialization, KeyHashing hashing) {
    Objects.requireNonNull(specialization, "specialization must not be null");
    Objects.requireNonNull(hashing, "hashing must not be null");

    return new KVOpenAddressMapTemplate<>(
        KVOpenAddressingStrategyTemplate.of(specialization), hashing);
  }

  /**
   * Creates a map.
   *
   * @param specialization implementation to use
   * @param expectedSize expected entry count
   * @param hashing hash function
   * @return new map
   */
  public static <K, V> KVMapTemplate<K, V> create(
      MapSpecialization specialization, int expectedSize, KeyHashing hashing) {
    Objects.requireNonNull(specialization, "specialization must not be null");
    Objects.requireNonNull(hashing, "hashing must not be null");

    return new KVOpenAddressMapTemplate<>(
        KVOpenAddressingStrategyTemplate.of(specialization), expectedSize, hashing);
  }
}
