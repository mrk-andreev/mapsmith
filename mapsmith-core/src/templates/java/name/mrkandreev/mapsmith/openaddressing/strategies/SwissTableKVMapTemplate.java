package name.mrkandreev.mapsmith.openaddressing.strategies;

import java.util.Arrays;
import java.util.Objects;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A primitive {k}-to-{v} map using Swiss-table hashing. */
@Primitive.Template
@HashMapMatrix
public final class SwissTableKVMapTemplate<K, V> implements KVMapTemplate<K, V> {
  private static final byte EMPTY = 0;
  private static final byte DELETED = 1;

  private K[] keys;
  private V[] values;
  private byte[] controls;
  private int mask;
  private int resizeThreshold;
  private int entryCount;
  private int used;
  private final KeyHashing hashing;

  /** Creates a map with default capacity and hashing. */
  public SwissTableKVMapTemplate() {
    this(HashSupport.DEFAULT_EXPECTED_SIZE);
  }

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   */
  public SwissTableKVMapTemplate(int expectedSize) {
    this(expectedSize, KeyHashing.MURMUR3_FINALIZER);
  }

  /**
   * Creates a map.
   *
   * @param hashing hash function
   */
  public SwissTableKVMapTemplate(KeyHashing hashing) {
    this(HashSupport.DEFAULT_EXPECTED_SIZE, hashing);
  }

  /**
   * Creates a map.
   *
   * @param expectedSize expected entry count
   * @param hashing hash function
   */
  public SwissTableKVMapTemplate(int expectedSize, KeyHashing hashing) {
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

    long hash = hashing.hash(Primitive.<K>hashBits(key));
    byte fingerprint = fingerprint(hash);
    int index = insertionIndex(key, hash, fingerprint);
    if (index >= 0) {
      V previousValue = valueAt(index);
      values[index] = value;
      return previousValue;
    }

    int insertionIndex = -index - 1;
    if (controls[insertionIndex] == EMPTY) {
      used++;
    }
    controls[insertionIndex] = fingerprint;
    keys[insertionIndex] = key;
    values[insertionIndex] = value;
    entryCount++;
    return Primitive.<V>empty();
  }

  @Override
  public V remove(K key) {
    int index = findIndex(key);
    if (index < 0) {
      return Primitive.<V>empty();
    }

    V previousValue = valueAt(index);
    if (Primitive.<V>isReference()) {
      clearValue(index);
    }
    controls[index] = DELETED;
    entryCount--;
    return previousValue;
  }

  @Override
  public void clear() {
    Arrays.fill(controls, EMPTY);
    if (Primitive.<V>isReference()) {
      Arrays.fill(values, null);
    }
    entryCount = 0;
    used = 0;
  }

  private int findIndex(K key) {
    long hash = hashing.hash(Primitive.<K>hashBits(key));
    byte fingerprint = fingerprint(hash);
    int index = (int) hash & mask;

    while (true) {
      byte control = controls[index];
      if (control == EMPTY) {
        return -1;
      }
      if (control == fingerprint && Primitive.<K>equals(keys[index], key)) {
        return index;
      }
      index = (index + 1) & mask;
    }
  }

  private int insertionIndex(K key, long hash, byte fingerprint) {
    int index = (int) hash & mask;
    int firstDeletedIndex = -1;

    while (true) {
      byte control = controls[index];
      if (control == EMPTY) {
        return firstDeletedIndex >= 0 ? -firstDeletedIndex - 1 : -index - 1;
      }
      if (control == fingerprint && Primitive.<K>equals(keys[index], key)) {
        return index;
      }
      if (control == DELETED && firstDeletedIndex < 0) {
        firstDeletedIndex = index;
      }
      index = (index + 1) & mask;
    }
  }

  private void ensureInsertCapacity() {
    if (used + 1 <= resizeThreshold) {
      return;
    }

    int nextCapacity =
        entryCount + 1 <= resizeThreshold ? keys.length : HashSupport.nextCapacity(keys.length);
    rehash(nextCapacity);
  }

  @SuppressWarnings("unchecked")
  private void rehash(int capacity) {
    K[] oldKeys = keys;
    V[] oldValues = values;
    byte[] oldControls = controls;

    allocate(capacity);

    for (int i = 0; i < oldControls.length; i++) {
      if (isFull(oldControls[i])) {
        insertRehashed(oldKeys[i], Primitive.<V>cast(oldValues[i]));
      }
    }
  }

  private void insertRehashed(K key, V value) {
    long hash = hashing.hash(Primitive.<K>hashBits(key));
    byte fingerprint = fingerprint(hash);
    int index = (int) hash & mask;

    while (isFull(controls[index])) {
      index = (index + 1) & mask;
    }

    controls[index] = fingerprint;
    keys[index] = key;
    values[index] = value;
    entryCount++;
    used++;
  }

  private void allocate(int capacity) {
    keys = Primitive.<K>newArray(capacity);
    values = Primitive.<V>newArray(capacity);
    controls = new byte[capacity];
    mask = capacity - 1;
    resizeThreshold = HashSupport.computeResizeThreshold(capacity);
    entryCount = 0;
    used = 0;
  }

  private static boolean isFull(byte control) {
    return control != EMPTY && control != DELETED;
  }

  private static byte fingerprint(long hash) {
    int result = (int) (hash >>> 57) + 2;
    return (byte) result;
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
