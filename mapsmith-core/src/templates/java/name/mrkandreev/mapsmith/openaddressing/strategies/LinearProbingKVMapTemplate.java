package name.mrkandreev.mapsmith.openaddressing.strategies;

import java.util.Arrays;
import java.util.Objects;
import name.mrkandreev.mapsmith.KVConsumerTemplate;
import name.mrkandreev.mapsmith.KVFunctionTemplate;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A primitive {k}-to-{v} map using linear probing. */
@Primitive.Template
@HashMapMatrix
public final class LinearProbingKVMapTemplate<K, V> implements KVMapTemplate<K, V> {
  private K[] keys;

  @Primitive.Only(sameKind = Primitive.KindMatch.DIFFERENT)
  private V[] values;

  private int mask;
  private int resizeThreshold;
  private int entryCount;
  private boolean hasZeroKey;
  private V zeroValue;
  private final KeyHashing hashing;

  /** Creates a map with default capacity and hashing. */
  public LinearProbingKVMapTemplate() {
    this(HashSupport.DEFAULT_EXPECTED_SIZE);
  }

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   */
  public LinearProbingKVMapTemplate(int expectedSize) {
    this(expectedSize, KeyHashing.FIBONACCI);
  }

  /**
   * Creates a map.
   *
   * @param hashing hash function
   */
  public LinearProbingKVMapTemplate(KeyHashing hashing) {
    this(HashSupport.DEFAULT_EXPECTED_SIZE, hashing);
  }

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   * @param hashing hash function
   */
  public LinearProbingKVMapTemplate(int expectedSize, KeyHashing hashing) {
    this.hashing = Objects.requireNonNull(hashing, "hashing must not be null");
    allocate(HashSupport.capacityFor(expectedSize));
  }

  @Override
  public int size() {
    return entryCount;
  }

  @Override
  public boolean containsKey(K key) {
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      return hasZeroKey;
    }
    return findIndex(key) >= 0;
  }

  @Override
  public V get(K key) {
    return getOrDefault(key, Primitive.<V>empty());
  }

  @Override
  public V getOrDefault(K key, V defaultValue) {
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      return hasZeroKey ? zeroValue : defaultValue;
    }
    K[] localKeys = keys;
    int localMask = mask;
    if (Primitive.isSameKind()) {
      int index = ((int) hashing.hash(Primitive.<K>hashBits(key)) << 1) & localMask;
      K existing = localKeys[index];
      if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
        return defaultValue;
      }
      if (Primitive.<K>equals(existing, key)) {
        return Primitive.<V>cast(localKeys[index + 1]);
      }
      while (true) {
        index = (index + 2) & localMask;
        existing = localKeys[index];
        if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
          return defaultValue;
        }
        if (Primitive.<K>equals(existing, key)) {
          return Primitive.<V>cast(localKeys[index + 1]);
        }
      }
    } else {
      int index = (int) hashing.hash(Primitive.<K>hashBits(key)) & localMask;
      K existing = localKeys[index];
      if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
        return defaultValue;
      }
      if (Primitive.<K>equals(existing, key)) {
        return valueAt(index);
      }
      while (true) {
        index = (index + 1) & localMask;
        existing = localKeys[index];
        if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
          return defaultValue;
        }
        if (Primitive.<K>equals(existing, key)) {
          return valueAt(index);
        }
      }
    }
  }

  @Override
  public V put(K key, V value) {
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      V previousValue = hasZeroKey ? zeroValue : Primitive.<V>empty();
      zeroValue = value;
      if (!hasZeroKey) {
        hasZeroKey = true;
        entryCount++;
      }
      return previousValue;
    }

    K[] localKeys = keys;
    int localMask = mask;
    if (Primitive.isSameKind()) {
      int index = ((int) hashing.hash(Primitive.<K>hashBits(key)) << 1) & localMask;
      K existing = localKeys[index];
      if (!Primitive.<K>equals(existing, Primitive.<K>empty())) {
        if (Primitive.<K>equals(existing, key)) {
          V previousValue = Primitive.<V>cast(localKeys[index + 1]);
          localKeys[index + 1] = Primitive.<K>cast(value);
          return previousValue;
        }
        while (true) {
          index = (index + 2) & localMask;
          existing = localKeys[index];
          if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
            break;
          }
          if (Primitive.<K>equals(existing, key)) {
            V previousValue = Primitive.<V>cast(localKeys[index + 1]);
            localKeys[index + 1] = Primitive.<K>cast(value);
            return previousValue;
          }
        }
      }

      localKeys[index] = key;
      localKeys[index + 1] = Primitive.<K>cast(value);
      entryCount++;
      int tableEntries = hasZeroKey ? entryCount - 1 : entryCount;
      if (tableEntries >= resizeThreshold) {
        rehash(HashSupport.nextCapacity(localKeys.length >>> 1));
      }
      return Primitive.<V>empty();
    } else {
      int index = (int) hashing.hash(Primitive.<K>hashBits(key)) & localMask;
      K existing = localKeys[index];
      if (!Primitive.<K>equals(existing, Primitive.<K>empty())) {
        if (Primitive.<K>equals(existing, key)) {
          V previousValue = valueAt(index);
          values[index] = value;
          return previousValue;
        }
        while (true) {
          index = (index + 1) & localMask;
          existing = localKeys[index];
          if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
            break;
          }
          if (Primitive.<K>equals(existing, key)) {
            V previousValue = valueAt(index);
            values[index] = value;
            return previousValue;
          }
        }
      }

      localKeys[index] = key;
      values[index] = value;
      entryCount++;
      int tableEntries = hasZeroKey ? entryCount - 1 : entryCount;
      if (tableEntries >= resizeThreshold) {
        rehash(HashSupport.nextCapacity(localKeys.length));
      }
      return Primitive.<V>empty();
    }
  }

  @Override
  public V remove(K key) {
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      if (!hasZeroKey) {
        return Primitive.<V>empty();
      }
      V previousValue = zeroValue;
      zeroValue = Primitive.<V>empty();
      hasZeroKey = false;
      entryCount--;
      return previousValue;
    }

    int index = findIndex(key);
    if (index < 0) {
      return Primitive.<V>empty();
    }

    V previousValue;
    if (Primitive.isSameKind()) {
      previousValue = Primitive.<V>cast(keys[index + 1]);
    } else {
      previousValue = valueAt(index);
    }
    backwardShift(index);
    entryCount--;
    return previousValue;
  }

  @Override
  public void clear() {
    Arrays.fill(keys, Primitive.<K>empty());
    if (Primitive.<V>isReference()) {
      Arrays.fill(values, null);
    }
    hasZeroKey = false;
    zeroValue = Primitive.<V>empty();
    entryCount = 0;
  }

  @Override
  @SuppressWarnings("unchecked")
  public void forEach(KVConsumerTemplate<K, V> action) {
    Objects.requireNonNull(action, "action must not be null");
    if (hasZeroKey) {
      action.accept(Primitive.<K>empty(), zeroValue);
    }
    K[] localKeys = keys;
    if (Primitive.isSameKind()) {
      for (int i = 0; i < localKeys.length; i += 2) {
        K key = localKeys[i];
        if (!Primitive.<K>equals(key, Primitive.<K>empty())) {
          action.accept(key, Primitive.<V>cast(localKeys[i + 1]));
        }
      }
    } else {
      V[] localValues = values;
      for (int i = 0; i < localKeys.length; i++) {
        K key = localKeys[i];
        if (!Primitive.<K>equals(key, Primitive.<K>empty())) {
          action.accept(key, Primitive.<V>cast(localValues[i]));
        }
      }
    }
  }

  @Override
  public V putIfAbsent(K key, V value) {
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      if (hasZeroKey) {
        return zeroValue;
      }
      zeroValue = value;
      hasZeroKey = true;
      entryCount++;
      return Primitive.<V>empty();
    }
    int index = findIndex(key);
    if (index >= 0) {
      if (Primitive.isSameKind()) {
        return Primitive.<V>cast(keys[index + 1]);
      } else {
        return valueAt(index);
      }
    }
    put(key, value);
    return Primitive.<V>empty();
  }

  @Override
  public V computeIfAbsent(K key, KVFunctionTemplate<K, V> mappingFunction) {
    Objects.requireNonNull(mappingFunction, "mappingFunction must not be null");
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      if (hasZeroKey) {
        return zeroValue;
      }
      V computed = mappingFunction.apply(key);
      zeroValue = computed;
      hasZeroKey = true;
      entryCount++;
      return computed;
    }
    int index = findIndex(key);
    if (index >= 0) {
      if (Primitive.isSameKind()) {
        return Primitive.<V>cast(keys[index + 1]);
      } else {
        return valueAt(index);
      }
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
    if (Primitive.<K>equals(key, Primitive.<K>empty())) {
      if (hasZeroKey) {
        zeroValue = Primitive.<V>add(zeroValue, delta);
        return zeroValue;
      }
      zeroValue = delta;
      hasZeroKey = true;
      entryCount++;
      return delta;
    }
    int index = findIndex(key);
    if (index >= 0) {
      if (Primitive.isSameKind()) {
        V updated = Primitive.<V>add(Primitive.<V>cast(keys[index + 1]), delta);
        keys[index + 1] = Primitive.<K>cast(updated);
        return updated;
      } else {
        V updated = Primitive.<V>add(valueAt(index), delta);
        values[index] = updated;
        return updated;
      }
    }
    put(key, delta);
    return delta;
  }

  private int findIndex(K key) {
    K[] localKeys = keys;
    int localMask = mask;
    if (Primitive.isSameKind()) {
      int index = ((int) hashing.hash(Primitive.<K>hashBits(key)) << 1) & localMask;
      K existing = localKeys[index];
      if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
        return -1;
      }
      if (Primitive.<K>equals(existing, key)) {
        return index;
      }
      while (true) {
        index = (index + 2) & localMask;
        existing = localKeys[index];
        if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
          return -1;
        }
        if (Primitive.<K>equals(existing, key)) {
          return index;
        }
      }
    } else {
      int index = (int) hashing.hash(Primitive.<K>hashBits(key)) & localMask;
      K existing = localKeys[index];
      if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
        return -1;
      }
      if (Primitive.<K>equals(existing, key)) {
        return index;
      }
      while (true) {
        index = (index + 1) & localMask;
        existing = localKeys[index];
        if (Primitive.<K>equals(existing, Primitive.<K>empty())) {
          return -1;
        }
        if (Primitive.<K>equals(existing, key)) {
          return index;
        }
      }
    }
  }

  private void backwardShift(int hole) {
    K[] localKeys = keys;
    int localMask = mask;
    if (Primitive.isSameKind()) {
      int index = hole;
      while (true) {
        int last = index;
        index = (index + 2) & localMask;
        K candidate;
        while (true) {
          candidate = localKeys[index];
          if (Primitive.<K>equals(candidate, Primitive.<K>empty())) {
            localKeys[last] = Primitive.<K>empty();
            return;
          }
          int slot = ((int) hashing.hash(Primitive.<K>hashBits(candidate)) << 1) & localMask;
          if (((last - slot) & localMask) < ((index - slot) & localMask)) {
            break;
          }
          index = (index + 2) & localMask;
        }
        localKeys[last] = candidate;
        localKeys[last + 1] = localKeys[index + 1];
      }
    } else {
      V[] localValues = values;
      int index = hole;
      while (true) {
        int last = index;
        index = (index + 1) & localMask;
        K candidate;
        while (true) {
          candidate = localKeys[index];
          if (Primitive.<K>equals(candidate, Primitive.<K>empty())) {
            localKeys[last] = Primitive.<K>empty();
            if (Primitive.<V>isReference()) {
              clearValue(last);
            }
            return;
          }
          int slot = (int) hashing.hash(Primitive.<K>hashBits(candidate)) & localMask;
          if (((last - slot) & localMask) < ((index - slot) & localMask)) {
            break;
          }
          index = (index + 1) & localMask;
        }
        localKeys[last] = candidate;
        localValues[last] = localValues[index];
      }
    }
  }

  @SuppressWarnings("unchecked")
  private void rehash(int capacity) {
    K[] oldKeys = keys;
    boolean savedHasZeroKey = hasZeroKey;
    V savedZeroValue = zeroValue;

    if (Primitive.isSameKind()) {
      allocate(capacity);
      hasZeroKey = savedHasZeroKey;
      zeroValue = savedZeroValue;
      entryCount = savedHasZeroKey ? 1 : 0;

      for (int i = 0; i < oldKeys.length; i += 2) {
        K key = oldKeys[i];
        if (!Primitive.<K>equals(key, Primitive.<K>empty())) {
          insertRehashed(key, Primitive.<V>cast(oldKeys[i + 1]));
        }
      }
    } else {
      V[] oldValues = values;
      allocate(capacity);
      hasZeroKey = savedHasZeroKey;
      zeroValue = savedZeroValue;
      entryCount = savedHasZeroKey ? 1 : 0;

      for (int i = 0; i < oldKeys.length; i++) {
        K key = oldKeys[i];
        if (!Primitive.<K>equals(key, Primitive.<K>empty())) {
          insertRehashed(key, Primitive.<V>cast(oldValues[i]));
        }
      }
    }
  }

  private void insertRehashed(K key, V value) {
    K[] localKeys = keys;
    int localMask = mask;
    if (Primitive.isSameKind()) {
      int index = ((int) hashing.hash(Primitive.<K>hashBits(key)) << 1) & localMask;
      while (!Primitive.<K>equals(localKeys[index], Primitive.<K>empty())) {
        index = (index + 2) & localMask;
      }

      localKeys[index] = key;
      localKeys[index + 1] = Primitive.<K>cast(value);
      entryCount++;
    } else {
      int index = (int) hashing.hash(Primitive.<K>hashBits(key)) & localMask;
      while (!Primitive.<K>equals(localKeys[index], Primitive.<K>empty())) {
        index = (index + 1) & localMask;
      }

      localKeys[index] = key;
      values[index] = value;
      entryCount++;
    }
  }

  private void allocate(int capacity) {
    if (Primitive.isSameKind()) {
      keys = Primitive.<K>newArray(capacity << 1);
      mask = (capacity << 1) - 1;
    } else {
      keys = Primitive.<K>newArray(capacity);
      values = Primitive.<V>newArray(capacity);
      mask = capacity - 1;
    }
    resizeThreshold = HashSupport.computeResizeThreshold(capacity);
    entryCount = 0;
  }

  @Primitive.Only(sameKind = Primitive.KindMatch.DIFFERENT)
  @SuppressWarnings("unchecked")
  private V valueAt(int index) {
    return Primitive.<V>cast(values[index]);
  }

  @Primitive.Only(values = Primitive.Kind.OBJECT)
  private void clearValue(int index) {
    Arrays.fill(values, index, index + 1, null);
  }
}
