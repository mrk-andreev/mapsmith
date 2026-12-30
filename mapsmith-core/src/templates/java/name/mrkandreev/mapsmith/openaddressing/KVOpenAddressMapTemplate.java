package name.mrkandreev.mapsmith.openaddressing;

import java.util.Objects;
import name.mrkandreev.mapsmith.KVConsumerTemplate;
import name.mrkandreev.mapsmith.KVFunctionTemplate;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A configurable primitive {k}-to-{v} open-addressing map. */
@Primitive.Template
@HashMapMatrix
public final class KVOpenAddressMapTemplate<K, V> implements KVMapTemplate<K, V> {
  /** Default expected entry count. */
  public static final int DEFAULT_EXPECTED_SIZE = 16;

  private final KVMapTemplate<K, V> delegate;

  /** Creates a map with the default strategy and capacity. */
  public KVOpenAddressMapTemplate() {
    this(defaultStrategy());
  }

  /**
   * Creates a map with the default strategy.
   *
   * @param expectedSize expected entry count
   */
  public KVOpenAddressMapTemplate(int expectedSize) {
    this(defaultStrategy(), expectedSize);
  }

  /**
   * Creates a map.
   *
   * @param strategy strategy to use
   */
  public KVOpenAddressMapTemplate(KVOpenAddressingStrategyTemplate<K, V> strategy) {
    this(strategy, DEFAULT_EXPECTED_SIZE);
  }

  /**
   * Creates a map.
   *
   * @param strategy strategy to use
   * @param expectedSize expected entry count
   */
  public KVOpenAddressMapTemplate(
      KVOpenAddressingStrategyTemplate<K, V> strategy, int expectedSize) {
    this(strategy, expectedSize, KeyHashing.FIBONACCI);
  }

  /**
   * Creates a map.
   *
   * @param strategy strategy to use
   * @param hashing hash function
   */
  public KVOpenAddressMapTemplate(
      KVOpenAddressingStrategyTemplate<K, V> strategy, KeyHashing hashing) {
    this(strategy, DEFAULT_EXPECTED_SIZE, hashing);
  }

  /**
   * Creates a map.
   *
   * @param strategy strategy to use
   * @param expectedSize expected entry count
   * @param hashing hash function
   */
  public KVOpenAddressMapTemplate(
      KVOpenAddressingStrategyTemplate<K, V> strategy, int expectedSize, KeyHashing hashing) {
    Objects.requireNonNull(strategy, "strategy must not be null");
    Objects.requireNonNull(hashing, "hashing must not be null");
    delegate =
        Objects.requireNonNull(
            strategy.create(expectedSize, hashing), "strategy must not create a null map");
  }

  @Override
  public int size() {
    return delegate.size();
  }

  @Override
  public boolean containsKey(K key) {
    return delegate.containsKey(key);
  }

  @Override
  public V get(K key) {
    return delegate.get(key);
  }

  @Override
  public V getOrDefault(K key, V defaultValue) {
    return delegate.getOrDefault(key, defaultValue);
  }

  @Override
  public V put(K key, V value) {
    return delegate.put(key, value);
  }

  @Override
  public V remove(K key) {
    return delegate.remove(key);
  }

  @Override
  public void clear() {
    delegate.clear();
  }

  @Override
  public void forEach(KVConsumerTemplate<K, V> action) {
    delegate.forEach(action);
  }

  @Override
  public V putIfAbsent(K key, V value) {
    return delegate.putIfAbsent(key, value);
  }

  @Override
  public V computeIfAbsent(K key, KVFunctionTemplate<K, V> mappingFunction) {
    return delegate.computeIfAbsent(key, mappingFunction);
  }

  @Primitive.Only(
      values = {
        Primitive.Kind.INT,
        Primitive.Kind.LONG,
        Primitive.Kind.FLOAT,
        Primitive.Kind.DOUBLE
      })
  @Override
  public V addTo(K key, V delta) {
    return delegate.addTo(key, delta);
  }

  @SuppressWarnings("unchecked")
  private static <K, V> KVOpenAddressingStrategyTemplate<K, V> defaultStrategy() {
    return KVOpenAddressingStrategyTemplate.LINEAR_PROBING;
  }
}
