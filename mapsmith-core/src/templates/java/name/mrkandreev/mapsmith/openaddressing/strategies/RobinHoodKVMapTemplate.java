package name.mrkandreev.mapsmith.openaddressing.strategies;

import java.util.Arrays;
import java.util.Objects;
import name.mrkandreev.mapsmith.KVConsumerTemplate;
import name.mrkandreev.mapsmith.KVFunctionTemplate;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A primitive {k}-to-{v} map using Robin Hood hashing with stored probe distances. */
@Primitive.Template
@HashMapMatrix
public final class RobinHoodKVMapTemplate<K, V> implements KVMapTemplate<K, V> {
  private static final int EMPTY = 0;
  private static final int HOME_STATE = 1;

  private K[] keys;
  private V[] values;
  private int[] states;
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
    this(expectedSize, KeyHashing.FIBONACCI);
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

  @Override
  @SuppressWarnings("unchecked")
  public void forEach(KVConsumerTemplate<K, V> action) {
    Objects.requireNonNull(action, "action must not be null");
    int[] localStates = states;
    K[] localKeys = keys;
    V[] localValues = values;
    for (int i = 0; i < localStates.length; i++) {
      if (localStates[i] != EMPTY) {
        action.accept(localKeys[i], Primitive.<V>cast(localValues[i]));
      }
    }
  }

  @Override
  public V putIfAbsent(K key, V value) {
    int index = findIndex(key);
    if (index >= 0) {
      return valueAt(index);
    }
    put(key, value);
    return Primitive.<V>empty();
  }

  @Override
  public V computeIfAbsent(K key, KVFunctionTemplate<K, V> mappingFunction) {
    Objects.requireNonNull(mappingFunction, "mappingFunction must not be null");
    int index = findIndex(key);
    if (index >= 0) {
      return valueAt(index);
    }
    V computed = mappingFunction.apply(key);
    put(key, computed);
    return computed;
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
    int index = findIndex(key);
    if (index >= 0) {
      V updated = Primitive.<V>add(valueAt(index), delta);
      values[index] = updated;
      return updated;
    }
    put(key, delta);
    return delta;
  }

  private int findIndex(K key) {
    int[] localStates = states;
    K[] localKeys = keys;
    int localMask = mask;
    int index = (int) hashing.hash(Primitive.<K>hashBits(key)) & localMask;
    int distance = 0;

    while (true) {
      int state = localStates[index];
      if (state <= distance) {
        return -1;
      }
      if (Primitive.<K>equals(localKeys[index], key)) {
        return index;
      }

      index = (index + 1) & localMask;
      distance++;
    }
  }

  private V putWithoutResize(K key, V value) {
    int[] localStates = states;
    K[] localKeys = keys;
    V[] localValues = values;
    int localMask = mask;
    K currentKey = key;
    V currentValue = value;
    int index = (int) hashing.hash(Primitive.<K>hashBits(currentKey)) & localMask;
    int distance = 1;

    while (true) {
      int state = localStates[index];
      if (state == EMPTY) {
        localStates[index] = distance;
        localKeys[index] = currentKey;
        localValues[index] = currentValue;
        entryCount++;
        return Primitive.<V>empty();
      }
      if (Primitive.<K>equals(localKeys[index], currentKey)) {
        V previousValue = valueAt(index);
        localValues[index] = currentValue;
        return previousValue;
      }

      if (state < distance) {
        K swappedKey = localKeys[index];
        V swappedValue = valueAt(index);
        localStates[index] = distance;
        localKeys[index] = currentKey;
        localValues[index] = currentValue;
        currentKey = swappedKey;
        currentValue = swappedValue;
        distance = state;
      }

      index = (index + 1) & localMask;
      distance++;
    }
  }

  private void backwardShift(int deletedIndex) {
    int[] localStates = states;
    K[] localKeys = keys;
    V[] localValues = values;
    int localMask = mask;
    int index = deletedIndex;
    int nextIndex = (index + 1) & localMask;

    while (localStates[nextIndex] > HOME_STATE) {
      localKeys[index] = localKeys[nextIndex];
      localValues[index] = localValues[nextIndex];
      localStates[index] = localStates[nextIndex] - 1;
      index = nextIndex;
      nextIndex = (nextIndex + 1) & localMask;
    }

    if (Primitive.<V>isReference()) {
      clearValue(index);
    }
    localStates[index] = EMPTY;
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
    int[] oldStates = states;

    allocate(capacity);

    for (int i = 0; i < oldStates.length; i++) {
      if (oldStates[i] != EMPTY) {
        putWithoutResize(oldKeys[i], Primitive.<V>cast(oldValues[i]));
      }
    }
  }

  private void allocate(int capacity) {
    keys = Primitive.<K>newArray(capacity);
    values = Primitive.<V>newArray(capacity);
    states = new int[capacity];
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
