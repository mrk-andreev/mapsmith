package name.mrkandreev.mapsmith.openaddressing;

/**
 * Supported open-addressing implementations.
 *
 * <p>Pass a specialization to a factory such as {@code LongLongMapFactory.create(...)}, or resolve
 * the strategy for a key/value pair with {@code LongLongOpenAddressingStrategy.of(specialization)}.
 */
public enum MapSpecialization {
  /** Linear probing. */
  LINEAR_PROBING,
  /** Robin Hood hashing. */
  ROBIN_HOOD,
  /** Swiss table hashing. */
  SWISS_TABLE
}
