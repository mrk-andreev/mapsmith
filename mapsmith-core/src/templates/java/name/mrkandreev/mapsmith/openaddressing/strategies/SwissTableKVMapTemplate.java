package name.mrkandreev.mapsmith.openaddressing.strategies;

import java.util.Arrays;
import java.util.Objects;
import name.mrkandreev.mapsmith.KVConsumerTemplate;
import name.mrkandreev.mapsmith.KVFunctionTemplate;
import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.template.HashMapMatrix;

/** A primitive {k}-to-{v} map using Swiss-table hashing with 8-slot SWAR group probing. */
@Primitive.Template
@HashMapMatrix
public final class SwissTableKVMapTemplate<K, V> implements KVMapTemplate<K, V> {
  private static final int GROUP_SHIFT = 3;
  private static final int GROUP_SIZE = 1 << GROUP_SHIFT;
  private static final int SLOT_IN_GROUP_MASK = GROUP_SIZE - 1;

  /**
   * Control byte encoding per lane in each 64-bit group word:
   *
   * <ul>
   *   <li>{@code 0x00..0x7F}: occupied slot storing a 7-bit H2 fingerprint (bit 7 = 0).
   *   <li>{@code 0x80}: empty slot (bit 7 = 1, bit 6 = 0).
   *   <li>{@code 0xC0}: deleted tombstone (bit 7 = 1, bit 6 = 1).
   * </ul>
   */
  private static final long NO_MATCH = 0L;

  private static final long EMPTY_CTRL = 0x80L;

  private static final long DELETED_CTRL = 0xC0L;
  private static final long ALL_EMPTY = 0x8080808080808080L;
  private static final long LSB_MASK = 0x0101010101010101L;
  private static final long LOW7_MASK = 0x7F7F7F7F7F7F7F7FL;
  private static final long MSB_MASK = 0x8080808080808080L;

  private K[] keys;
  private V[] values;
  private long[] controls;
  private int groupMask;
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
    this(expectedSize, KeyHashing.FIBONACCI);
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
    allocate(Math.max(GROUP_SIZE, HashSupport.capacityFor(expectedSize)));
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
    long h2 = (hash >>> 57) & 0x7FL;
    long h2Broadcast = h2 * LSB_MASK;
    long[] localControls = controls;
    K[] localKeys = keys;
    int localGroupMask = groupMask;
    int groupIndex = (int) hash & localGroupMask;
    int firstDeletedSlot = -1;

    while (true) {
      long group = localControls[groupIndex];
      long match = matchByte(group, h2Broadcast);
      int base = groupIndex << GROUP_SHIFT;
      while (match != 0L) {
        int slot = base + (Long.numberOfTrailingZeros(match) >>> 3);
        if (Primitive.<K>equals(localKeys[slot], key)) {
          V previousValue = valueAt(slot);
          values[slot] = value;
          return previousValue;
        }
        match &= match - 1L;
      }

      if (firstDeletedSlot < 0) {
        long deleted = group & (group << 1) & MSB_MASK;
        if (deleted != NO_MATCH) {
          firstDeletedSlot = base + (Long.numberOfTrailingZeros(deleted) >>> 3);
        }
      }

      long empty = matchEmpty(group);
      if (empty != NO_MATCH) {
        int insertionSlot;
        if (firstDeletedSlot >= 0) {
          insertionSlot = firstDeletedSlot;
        } else {
          insertionSlot = base + (Long.numberOfTrailingZeros(empty) >>> 3);
          used++;
        }
        setControl(localControls, insertionSlot, h2);
        localKeys[insertionSlot] = key;
        values[insertionSlot] = value;
        entryCount++;
        return Primitive.<V>empty();
      }

      groupIndex = (groupIndex + 1) & localGroupMask;
    }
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
    int groupIndex = index >>> GROUP_SHIFT;
    if (matchEmpty(controls[groupIndex]) != NO_MATCH) {
      setControl(controls, index, EMPTY_CTRL);
      used--;
    } else {
      setControl(controls, index, DELETED_CTRL);
    }
    entryCount--;
    return previousValue;
  }

  @Override
  public void clear() {
    Arrays.fill(controls, ALL_EMPTY);
    if (Primitive.<V>isReference()) {
      Arrays.fill(values, null);
    }
    entryCount = 0;
    used = 0;
  }

  @Override
  @SuppressWarnings("unchecked")
  public void forEach(KVConsumerTemplate<K, V> action) {
    Objects.requireNonNull(action, "action must not be null");
    long[] localControls = controls;
    K[] localKeys = keys;
    V[] localValues = values;
    for (int g = 0; g < localControls.length; g++) {
      long full = ~localControls[g] & MSB_MASK;
      int base = g << GROUP_SHIFT;
      while (full != NO_MATCH) {
        int slot = base + (Long.numberOfTrailingZeros(full) >>> 3);
        action.accept(localKeys[slot], Primitive.<V>cast(localValues[slot]));
        full &= full - 1L;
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
    long hash = hashing.hash(Primitive.<K>hashBits(key));
    long h2Broadcast = ((hash >>> 57) & 0x7FL) * LSB_MASK;
    long[] localControls = controls;
    K[] localKeys = keys;
    int localGroupMask = groupMask;
    int groupIndex = (int) hash & localGroupMask;

    while (true) {
      long group = localControls[groupIndex];
      long match = matchByte(group, h2Broadcast);
      if (match != NO_MATCH) {
        int base = groupIndex << GROUP_SHIFT;
        do {
          int slot = base + (Long.numberOfTrailingZeros(match) >>> 3);
          if (Primitive.<K>equals(localKeys[slot], key)) {
            return slot;
          }
          match &= match - 1L;
        } while (match != NO_MATCH);
      }
      if (matchEmpty(group) != NO_MATCH) {
        return -1;
      }
      groupIndex = (groupIndex + 1) & localGroupMask;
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
    long[] oldControls = controls;

    allocate(capacity);

    for (int g = 0; g < oldControls.length; g++) {
      long full = ~oldControls[g] & MSB_MASK;
      int base = g << GROUP_SHIFT;
      while (full != 0L) {
        int slot = base + (Long.numberOfTrailingZeros(full) >>> 3);
        insertRehashed(oldKeys[slot], Primitive.<V>cast(oldValues[slot]));
        full &= full - 1L;
      }
    }
  }

  private void insertRehashed(K key, V value) {
    long hash = hashing.hash(Primitive.<K>hashBits(key));
    long h2 = (hash >>> 57) & 0x7FL;
    long[] localControls = controls;
    int localGroupMask = groupMask;
    int groupIndex = (int) hash & localGroupMask;

    while (true) {
      long empty = localControls[groupIndex] & MSB_MASK;
      if (empty != NO_MATCH) {
        int slot = (groupIndex << GROUP_SHIFT) + (Long.numberOfTrailingZeros(empty) >>> 3);
        setControl(localControls, slot, h2);
        keys[slot] = key;
        values[slot] = value;
        entryCount++;
        used++;
        return;
      }
      groupIndex = (groupIndex + 1) & localGroupMask;
    }
  }

  private void allocate(int capacity) {
    keys = Primitive.<K>newArray(capacity);
    values = Primitive.<V>newArray(capacity);
    int numGroups = capacity >>> GROUP_SHIFT;
    controls = new long[numGroups];
    Arrays.fill(controls, ALL_EMPTY);
    groupMask = numGroups - 1;
    resizeThreshold = HashSupport.computeResizeThreshold(capacity);
    entryCount = 0;
    used = 0;
  }

  private static long matchByte(long group, long broadcast) {
    long x = group ^ broadcast;
    return ~(((x & LOW7_MASK) + LOW7_MASK) | x) & MSB_MASK;
  }

  private static long matchEmpty(long group) {
    return group & ~(group << 1) & MSB_MASK;
  }

  private static void setControl(long[] controls, int slot, long control) {
    int groupIndex = slot >>> GROUP_SHIFT;
    int shift = (slot & SLOT_IN_GROUP_MASK) << 3;
    controls[groupIndex] = (controls[groupIndex] & ~(0xFFL << shift)) | (control << shift);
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
