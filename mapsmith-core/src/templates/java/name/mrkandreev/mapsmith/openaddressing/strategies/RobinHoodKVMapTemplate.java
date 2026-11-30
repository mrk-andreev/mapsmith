package name.mrkandreev.mapsmith.openaddressing.strategies;

import java.util.Arrays;
import java.util.Objects;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A primitive {k}-to-{v} map using Robin Hood hashing. */
@Primitive.Template
@HashMapMatrix
public final class RobinHoodKVMapTemplate<K, V> implements KVMapTemplate<K, V> {
  private static final byte EMPTY = 0;
  private static final byte OCCUPIED = 1;

  private K[] keys;
  private V[] values;
  private byte[] states;
  private int mask;
  private int resizeThreshold;
  private int entryCount;
  private final KeyHashing hashing;

  /** Creates a map with default capacity and hashing. */
  public RobinHoodKVMapTemplate() {
    this(HashSupport.DEFAULT_EXPECTED_SIZE);
  }

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   */
  public RobinHoodKVMapTemplate(int expectedSize) {
    this(expectedSize, KeyHashing.MURMUR3_FINALIZER);
  }

  /**
   * Creates a map.
   *
   * @param hashing hash function
   */
  public RobinHoodKVMapTemplate(KeyHashing hashing) {
    this(HashSupport.DEFAULT_EXPECTED_SIZE, hashing);
  }

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   * @param hashing hash function
   */
  public RobinHoodKVMapTemplate(int expectedSize, KeyHashing hashing) {
    this.hashing = Objects.requireNonNull(hashing, "hashing must not be null");
    allocate(HashSupport.capacityFor(expectedSize));
  }

  @Override
  public int size() {
    return entryCount;
  }

  @Override
  public boolean containsKey(K key) {
    return findIndex(key) >= 0;
  }

  @Override
  public V get(K key) {
    return getOrDefault(key, Primitive.<V>empty());
  }

  @Override
  public V getOrDefault(K key, V defaultValue) {
    int index = findIndex(key);
    return index >= 0 ? valueAt(index) : defaultValue;
  }

  @Override
  public V put(K key, V value) {
    ensureInsertCapacity();
    return putWithoutResize(key, value);
  }

  @Override
  public V remove(K key) {
    int index = findIndex(key);
    if (index < 0) {
      return Primitive.<V>empty();
    }

    V previousValue = valueAt(index);
    backwardShift(index);
    entryCount--;
    return previousValue;
  }

  @Override
  public void clear() {
    Arrays.fill(states, EMPTY);
    if (Primitive.<V>isReference()) {
      Arrays.fill(values, null);
    }
    entryCount = 0;
  }

  private int findIndex(K key) {
    long hash = hashing.hash(Primitive.<K>hashBits(key));
    int index = (int) hash & mask;
    int distance = 0;

    while (true) {
      if (states[index] == EMPTY) {
        return -1;
      }
      if (Primitive.<K>equals(keys[index], key)) {
        return index;
      }
      if (probeDistance(index, keys[index]) < distance) {
        return -1;
      }

      index = (index + 1) & mask;
      distance++;
    }
  }

  private V putWithoutResize(K key, V value) {
    K currentKey = key;
    V currentValue = value;
    int index = (int) hashing.hash(Primitive.<K>hashBits(currentKey)) & mask;
    int distance = 0;

    while (true) {
      if (states[index] == EMPTY) {
        states[index] = OCCUPIED;
        keys[index] = currentKey;
        values[index] = currentValue;
        entryCount++;
        return Primitive.<V>empty();
      }
      if (Primitive.<K>equals(keys[index], currentKey)) {
        V previousValue = valueAt(index);
        values[index] = currentValue;
        return previousValue;
      }

      int existingDistance = probeDistance(index, keys[index]);
      if (existingDistance < distance) {
        K swappedKey = keys[index];
        V swappedValue = valueAt(index);
        keys[index] = currentKey;
        values[index] = currentValue;
        currentKey = swappedKey;
        currentValue = swappedValue;
        distance = existingDistance;
      }

      index = (index + 1) & mask;
      distance++;
    }
  }

  private void backwardShift(int deletedIndex) {
    int index = deletedIndex;
    int nextIndex = (index + 1) & mask;

    while (states[nextIndex] == OCCUPIED && probeDistance(nextIndex, keys[nextIndex]) > 0) {
      keys[index] = keys[nextIndex];
      values[index] = values[nextIndex];
      states[index] = OCCUPIED;
      index = nextIndex;
      nextIndex = (nextIndex + 1) & mask;
    }

    if (Primitive.<V>isReference()) {
      clearValue(index);
    }
    states[index] = EMPTY;
  }

  private int probeDistance(int index, K key) {
    int idealIndex = (int) hashing.hash(Primitive.<K>hashBits(key)) & mask;
    return (index - idealIndex) & mask;
  }

  private void ensureInsertCapacity() {
    if (entryCount + 1 <= resizeThreshold) {
      return;
    }
    rehash(HashSupport.nextCapacity(keys.length));
  }

  @SuppressWarnings("unchecked")
  private void rehash(int capacity) {
    K[] oldKeys = keys;
    V[] oldValues = values;
    byte[] oldStates = states;

    allocate(capacity);

    for (int i = 0; i < oldStates.length; i++) {
      if (oldStates[i] == OCCUPIED) {
        putWithoutResize(oldKeys[i], Primitive.<V>cast(oldValues[i]));
      }
    }
  }

  private void allocate(int capacity) {
    keys = Primitive.<K>newArray(capacity);
    values = Primitive.<V>newArray(capacity);
    states = new byte[capacity];
    mask = capacity - 1;
    resizeThreshold = HashSupport.computeResizeThreshold(capacity);
    entryCount = 0;
  }

  @SuppressWarnings("unchecked")
  private V valueAt(int index) {
    return Primitive.<V>cast(values[index]);
  }

  @Primitive.Only(values = Primitive.Kind.OBJECT)
  private void clearValue(int index) {
    Arrays.fill(values, index, index + 1, null);
  }
}
