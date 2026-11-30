package name.mrkandreev.mapsmith.openaddressing;

import java.util.Objects;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.strategies.LinearProbingKVMapTemplate;
import name.mrkandreev.mapsmith.openaddressing.strategies.RobinHoodKVMapTemplate;
import name.mrkandreev.mapsmith.openaddressing.strategies.SwissTableKVMapTemplate;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** Creates primitive {k}-to-{v} open-addressing maps. */
@Primitive.Template
@HashMapMatrix
@FunctionalInterface
public interface KVOpenAddressingStrategyTemplate<K, V> {
  /** Linear-probing strategy. */
  @SuppressWarnings("rawtypes")
  KVOpenAddressingStrategyTemplate LINEAR_PROBING = LinearProbingKVMapTemplate::new;

  /** Robin Hood hashing strategy. */
  @SuppressWarnings("rawtypes")
  KVOpenAddressingStrategyTemplate ROBIN_HOOD = RobinHoodKVMapTemplate::new;

  /** Swiss-table strategy. */
  @SuppressWarnings("rawtypes")
  KVOpenAddressingStrategyTemplate SWISS_TABLE = SwissTableKVMapTemplate::new;

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   * @param hashing hash function
   * @return new map
   */
  KVMapTemplate<K, V> create(int expectedSize, KeyHashing hashing);

  /**
   * Returns the strategy implementing {@code specialization}.
   *
   * @param specialization implementation to use
   * @return matching strategy
   */
  @SuppressWarnings("unchecked")
  static <K, V> KVOpenAddressingStrategyTemplate<K, V> of(MapSpecialization specialization) {
    Objects.requireNonNull(specialization, "specialization must not be null");
    if (specialization == MapSpecialization.ROBIN_HOOD) {
      return ROBIN_HOOD;
    }
    if (specialization == MapSpecialization.SWISS_TABLE) {
      return SWISS_TABLE;
    }
    return LINEAR_PROBING;
  }
}
