# mapsmith

[![CI](https://github.com/mrk-andreev/mapsmith/actions/workflows/ci.yml/badge.svg)](https://github.com/mrk-andreev/mapsmith/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

High-performance primitive map implementations for Java.

mapsmith focuses on primitive-keyed data structures that avoid boxing, keep APIs small, and make
specialized access patterns explicit. It currently includes open-addressed hash maps, range maps,
and ranking maps.

## What's inside

- `{K}{V}Map`: compact map interfaces for every key in `byte`, `short`, `char`, `int`, `long`,
  `double` and every value in `byte`, `short`, `char`, `int`, `long`, `float`, `double`, `boolean`,
  or a generic object (`LongLongMap`, `IntDoubleMap`, `LongObjectMap<T>`, ...).
- Open-addressed maps with linear probing, Robin Hood hashing, and SwissTable-style probing.
- Pluggable key hash functions (`KeyHashing`): Murmur3 finalizer, Fibonacci hashing, XOR shift,
  and identity.
- `{K}{V}RangeMap`: stores values over integral key ranges with closed or open bounds
  (`LongLongRangeMap`, `IntObjectRangeMap<T>`, ...).
- `LongLongRankingMap`: tracks values and returns leaderboard-style ranks.
- JMH benchmarks for comparing map implementations and tuning tradeoffs.

## Requirements

- Java 21+
- Gradle wrapper included in the repository

## Install

The core library is published as:

```kotlin
dependencies {
  implementation("name.mrkandreev:mapsmith-core:<version>")
}
```

For local development, use the included Gradle wrapper:

```bash
./gradlew check
```

## Quick start

Create a primitive hash map with a chosen strategy and hashing function:

```java
import name.mrkandreev.mapsmith.LongLongMap;
import name.mrkandreev.mapsmith.openaddressing.KeyHashing;
import name.mrkandreev.mapsmith.openaddressing.LongLongMapFactory;
import name.mrkandreev.mapsmith.openaddressing.MapSpecialization;

LongLongMap balances =
    LongLongMapFactory.create(MapSpecialization.SWISS_TABLE, 1_000, KeyHashing.FIBONACCI);

balances.put(101L, 2_500L);
balances.put(102L, 7_000L);

long balance = balances.getOrDefault(101L, 0L);
boolean exists = balances.containsKey(102L);
```

Use a range map when values apply to spans of keys:

```java
import name.mrkandreev.mapsmith.range.BoundType;
import name.mrkandreev.mapsmith.range.LongLongRangeMap;
import name.mrkandreev.mapsmith.range.TreeLongLongRangeMap;

LongLongRangeMap tiers = new TreeLongLongRangeMap();

tiers.put(0L, 999L, 1L);
tiers.put(1_000L, 4_999L, 2L);
tiers.put(5_000L, BoundType.CLOSED, 10_000L, BoundType.OPEN, 3L);

long tier = tiers.getOrDefault(2_500L, -1L);
```

Use a ranking map for leaderboard-style ordering. Higher values rank first; equal values are ordered
by key ascending.

```java
import name.mrkandreev.mapsmith.ranking.LongLongRankingMap;
import name.mrkandreev.mapsmith.ranking.OrderStatisticLongLongMap;

LongLongRankingMap leaderboard = new OrderStatisticLongLongMap();

leaderboard.put(10L, 1_200L);
leaderboard.put(20L, 3_400L);
leaderboard.put(30L, 2_100L);

int rank = leaderboard.rankOf(20L);
int entriesAfter = leaderboard.countAfter(20L);
```

## Modules

- `mapsmith-core`: library code and tests. Most classes are generated from templates; see
  [Specializations](#specializations).
- `mapsmith-codegen-annotations`: compile-only template annotations and intrinsics (not published).
- `mapsmith-codegen`: the annotation processor that generates the specializations (not published).
- `mapsmith-samples`: runnable examples for open-addressed maps, custom strategies, range maps, and
  ranking maps.
- `mapsmith-benchmarks`: JMH benchmark suite.

Run the sample app:

```bash
./gradlew :mapsmith-samples:run
```

## Benchmarks

Run all JMH benchmarks:

```bash
./gradlew :mapsmith-benchmarks:jmh
```

Run one benchmark class:

```bash
./gradlew :mapsmith-benchmarks:jmh --args='LongLongMapBenchmark'
```

The hash-map benchmarks are generated from `KVMapBenchmarkTemplate` (in
`mapsmith-benchmarks/src/jmhTemplates`) by the same annotation processor as the library, giving one
`{K}{V}MapBenchmark` for every `int`/`long`/`double` key and `int`/`long`/`double`/object value.
Each class compares the generated primitive maps against the generic, boxed
`java.util.HashMap<K, V>` (`mapKind=HASH_MAP`):

- Single-key benchmarks, in nanoseconds per call, for each strategy with its default hash function:
  `get` and `getMissing` look up random existing or missing keys, `containsKey` checks existing
  keys, `getDependent` makes each lookup wait for the previous one to measure memory latency, and
  `churn` removes and re-inserts an existing key.
- Batch benchmarks, in passes over the whole map per second, for every strategy and hash function:
  `getExisting` looks up every key and `putAll` fills a new presized map.

For example, compare several pairs against the generic baseline:

```bash
./gradlew :mapsmith-benchmarks:jmh \
  --args='(IntInt|LongObject|DoubleLong)MapBenchmark -p mapKind=SWISS_TABLE_FIBONACCI,HASH_MAP'
```

Run the range-map benchmarks:

```bash
./gradlew :mapsmith-benchmarks:jmh --args='LongLongRangeMapBenchmark|LongObjectRangeMapBenchmark'
```

Run the competitor benchmarks (comparing mapsmith against Agrona, fastutil, HPPC, Eclipse
Collections, and `java.util.HashMap`):

```bash
./gradlew :mapsmith-benchmarks:jmh \
  --args='(LongLong|IntInt|LongObject)CompetitorBenchmark'
```

Recent local results on an Apple M4 Pro with OpenJDK 21 show mapsmith's SWAR `SWISS_TABLE`
leading all tested libraries on `getMissing` (1.64–2.17 ns/key, 2.2–4.9× faster than competitors)
and `churn` (9.24–11.46 ns/key on `LongLong`), while `LINEAR_PROBING` leads on `putAll` (1.52–1.98
ns/key at 1,000 entries) and `LongObject` `getExisting` at 100,000 entries (2.08 ns/key), and beats
Agrona, fastutil, and HPPC on `getDependent` for `LongLong` and `LongObject`. The exact winner
depends on workload, size, hashing function, and collision profile, so rerun the JMH suite on your
own hardware before making performance-sensitive choices. The captured benchmark output is
available in [mapsmith-benchmarks/results.md](mapsmith-benchmarks/results.md).

## Specializations

Every key/value combination is generated from a single template, in the spirit of
[Immutables](https://immutables.github.io/). There is no string templating: a template is ordinary,
compilable Java that is generic in a key type `K` and a value type `V`, and the `PrimitiveProcessor`
annotation processor rewrites it once per type pair while `mapsmith-core` compiles.

- Templates live in `mapsmith-core/src/templates/java` (tests in `src/testTemplates/java`), are named
  `*Template`, and contain the token `KV` that becomes the type pair: `LinearProbingKVMapTemplate`
  generates `LinearProbingLongLongMap`, `LinearProbingIntObjectMap<T>`, and so on.
- `@Primitive.Template` marks a template. `@Primitive.Style` chooses the key and value kinds, the
  naming pattern, the type used for object values, and the generated visibility. Like Immutables
  styles, it can sit on the template, on a meta-annotation (`@HashMapMatrix`, `@RangeMapMatrix`), or
  on a package, and the nearest one wins.
- Type-dependent code goes through intrinsics such as `Primitive.<V>empty()`,
  `Primitive.<K>equals(a, b)`, `Primitive.<K>hashBits(key)` or `Primitive.<V>newArray(n)`.
  `if (Primitive.<V>isReference()) { ... }` keeps only the matching branch, and
  `@Primitive.Only(values = Kind.OBJECT)` keeps a member only in matching specializations, so
  generated classes carry no dead code.
- Generated sources are written to `build/generated/sources/annotationProcessor`, are marked
  `@Generated`, and are what ships in the jar, sources jar, and Javadoc. Templates are compiled for
  type-checking only and are excluded from every artifact. Neither codegen module is a runtime or
  published dependency.

To add a container, write a template next to the package it belongs to and annotate it with an
existing matrix style. To add a key or value kind, extend `Primitive.Kind`, its Java syntax in the
processor's `KindSyntax` enum, and the matrix styles.

## Development

Useful commands:

```bash
./gradlew check
./gradlew spotlessApply
./gradlew :mapsmith-core:test
./gradlew :mapsmith-benchmarks:jmh --args='LongLongRangeMapBenchmark'
```

The build uses Java 21 toolchains, JUnit, AssertJ, Spotless, PMD, SpotBugs, Error Prone, JaCoCo,
sigtest, and JMH.

### API compatibility

Minor and patch releases are backward compatible with earlier releases of the same major version.
`./gradlew check` (and CI on every pull request) enforces this with
[sigtest](https://github.com/jtulach/netbeans-apitest): `:mapsmith-core:sigtestCheck` downloads
the latest `mapsmith-core` release whose major version is `apiMajorVersion` from
`gradle.properties`, records its public API, and checks the current jar against it in
source-compatibility mode. Removing or changing a public type or member fails the build; additions
are reported as warnings in `mapsmith-core/build/sigtest/report.txt`.

- Until the first release of a major version exists, snapshots skip the check.
- Releasing `X.0.0` needs no baseline. Any other release fails if its major version differs from
  `apiMajorVersion` or no earlier `X.y` release can be found.
- To make a breaking change, bump `apiMajorVersion` and release the next major version.

## License

MIT. See [LICENSE](LICENSE).
