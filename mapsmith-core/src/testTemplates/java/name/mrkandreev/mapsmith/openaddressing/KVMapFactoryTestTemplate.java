package name.mrkandreev.mapsmith.openaddressing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import name.mrkandreev.mapsmith.KVMapTemplate;
import name.mrkandreev.mapsmith.codegen.Primitive;
import name.mrkandreev.mapsmith.openaddressing.strategies.LinearProbingKVMapTemplate;
import name.mrkandreev.mapsmith.template.HashMapTestMatrix;
import org.junit.jupiter.api.Test;

@Primitive.Template
@HashMapTestMatrix
class KVMapFactoryTestTemplate<K, V> {
  @Test
  void createsLinearProbingMaps() {
    assertThat(KVMapFactoryTemplate.create(MapSpecialization.LINEAR_PROBING))
        .isInstanceOf(KVOpenAddressMapTemplate.class);
    assertThat(KVMapFactoryTemplate.create(MapSpecialization.LINEAR_PROBING, 32))
        .isInstanceOf(KVOpenAddressMapTemplate.class);
  }

  @Test
  void createsRobinHoodMaps() {
    assertThat(KVMapFactoryTemplate.create(MapSpecialization.ROBIN_HOOD))
        .isInstanceOf(KVOpenAddressMapTemplate.class);
    assertThat(KVMapFactoryTemplate.create(MapSpecialization.ROBIN_HOOD, 32))
        .isInstanceOf(KVOpenAddressMapTemplate.class);
  }

  @Test
  void createsSwissTableMaps() {
    assertThat(KVMapFactoryTemplate.create(MapSpecialization.SWISS_TABLE))
        .isInstanceOf(KVOpenAddressMapTemplate.class);
    assertThat(KVMapFactoryTemplate.create(MapSpecialization.SWISS_TABLE, 32))
        .isInstanceOf(KVOpenAddressMapTemplate.class);
  }

  @Test
  void resolvesStrategiesForSpecializations() {
    assertThat(KVOpenAddressingStrategyTemplate.of(MapSpecialization.LINEAR_PROBING))
        .isSameAs(KVOpenAddressingStrategyTemplate.LINEAR_PROBING);
    assertThat(KVOpenAddressingStrategyTemplate.of(MapSpecialization.ROBIN_HOOD))
        .isSameAs(KVOpenAddressingStrategyTemplate.ROBIN_HOOD);
    assertThat(KVOpenAddressingStrategyTemplate.of(MapSpecialization.SWISS_TABLE))
        .isSameAs(KVOpenAddressingStrategyTemplate.SWISS_TABLE);
  }

  @Test
  void createdMapsCanStoreValues() {
    KVMapTemplate<K, V> map =
        KVMapFactoryTemplate.create(MapSpecialization.SWISS_TABLE, 32, KeyHashing.FIBONACCI);

    assertThat(map.put(Primitive.<K>value(1), Primitive.<V>value(11)))
        .isEqualTo(Primitive.<V>empty());
    assertThat(map.get(Primitive.<K>value(1))).isEqualTo(Primitive.<V>value(11));
  }

  @Test
  void passesExpectedSizeToSpecialization() {
    assertThatThrownBy(() -> KVMapFactoryTemplate.create(MapSpecialization.LINEAR_PROBING, -1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("expectedSize must be non-negative");
  }

  @Test
  void openAddressMapAcceptsCustomStrategies() {
    KVOpenAddressingStrategyTemplate<K, V> strategy =
        (expectedSize, hashing) -> {
          assertThat(expectedSize).isEqualTo(32);
          assertThat(hashing).isSameAs(KeyHashing.IDENTITY);
          return new LinearProbingKVMapTemplate<>(expectedSize, hashing);
        };

    KVMapTemplate<K, V> map = new KVOpenAddressMapTemplate<>(strategy, 32, KeyHashing.IDENTITY);

    assertThat(map.put(Primitive.<K>value(7), Primitive.<V>value(71)))
        .isEqualTo(Primitive.<V>empty());
    assertThat(map.get(Primitive.<K>value(7))).isEqualTo(Primitive.<V>value(71));
  }

  @Test
  void openAddressMapRejectsNullStrategy() {
    assertThatThrownBy(() -> new KVOpenAddressMapTemplate<K, V>(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("strategy must not be null");
  }

  @Test
  void openAddressMapRejectsNullStrategyResult() {
    KVOpenAddressingStrategyTemplate<K, V> strategy = (expectedSize, hashing) -> null;

    assertThatThrownBy(() -> new KVOpenAddressMapTemplate<K, V>(strategy))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("strategy must not create a null map");
  }

  @Test
  void rejectsNullSpecialization() {
    assertThatThrownBy(() -> KVMapFactoryTemplate.create((MapSpecialization) null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("specialization must not be null");
    assertThatThrownBy(() -> KVOpenAddressingStrategyTemplate.of(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("specialization must not be null");
  }

  @Test
  void rejectsNullHashing() {
    assertThatThrownBy(() -> KVMapFactoryTemplate.create(MapSpecialization.LINEAR_PROBING, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("hashing must not be null");
  }
}
