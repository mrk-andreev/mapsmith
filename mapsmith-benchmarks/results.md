# Benchmark results

The hash-map benchmarks are generated from `KVMapBenchmarkTemplate`: one `{K}{V}MapBenchmark` per
key/value pair, each comparing the generated primitive maps against the generic, boxed
`java.util.HashMap<K, V>` (`mapKind=HASH_MAP`). Reproduce this run with:

```bash
./gradlew :mapsmith-benchmarks:jmh \
  --args='(Int|Long|Double)(Int|Long|Double|Object)MapBenchmark|LongLongRangeMapBenchmark|LongObjectRangeMapBenchmark'
```

The following results were captured on:

- OS: macOS 27.2.1 (Darwin 27.2.0), arm64
- Hardware: Mac16,8, Apple M4 Pro
- CPU cores: 12 total (8 performance, 4 efficiency)
- Memory: 48 GB
- JVM: OpenJDK 64-Bit Server VM 21.0.11 (21.0.11+10-LTS)
- Gradle: 9.3.0
- JMH: 1.37, 2 forks, 5 × 1 s warmup, 5 × 1 s measurement

The summaries below show the fastest generated map for each pair in **nanoseconds per key** (lower
is better) and its speedup over the boxed `HashMap` baseline (higher is better).

## Competitor benchmarks

Dedicated competitor suites (`LongLongCompetitorBenchmark`, `IntIntCompetitorBenchmark`,
`LongObjectCompetitorBenchmark`) compare mapsmith's default-hashed strategies (`KeyHashing.FIBONACCI`)
against **Agrona** (`2.7.2`), **fastutil** (`8.5.19`), **HPPC** (`0.12.0`), **Eclipse Collections**
(`13.0.0`), and `java.util.HashMap` (`-f 1 -wi 3 -i 3 -w 400ms -r 400ms`, all values in **ns/key**,
lower is better):

```bash
./gradlew :mapsmith-benchmarks:jmh \
  --args='(LongLong|IntInt|LongObject)CompetitorBenchmark -f 1 -wi 3 -i 3 -w 400ms -r 400ms'
```

### `LongLong` (1,000 / 100,000 entries)

| Library | `get` | `getDependent` | `getMissing` | `containsKey` | `churn` | `getExisting` | `putAll` |
|---|---:|---:|---:|---:|---:|---:|---:|
| `MAPSMITH_LINEAR_PROBING` | 2.86 / 2.13 | 6.25 / 12.10 | 5.53 / 3.35 | 1.88 / 1.82 | 17.58 / 16.46 | 1.48 / **1.71** | **1.96** / **3.54** |
| `MAPSMITH_ROBIN_HOOD` | 3.39 / 3.32 | 6.67 / 14.35 | 3.15 / 2.17 | 3.43 / 2.84 | 12.77 / 13.21 | 1.34 / 2.94 | 3.34 / 4.95 |
| `MAPSMITH_SWISS_TABLE` | 2.59 / 4.05 | 10.09 / 21.48 | **1.65** / **2.06** | 2.49 / 3.35 | **9.24** / **11.46** | 3.85 / 3.74 | 3.47 / 4.17 |
| `AGRONA` | 3.23 / 2.29 | 8.89 / 14.62 | 5.45 / 3.64 | 3.67 / 2.93 | 21.99 / 17.79 | 1.70 / 2.91 | 4.49 / 12.43 |
| `FASTUTIL` | 1.91 / 2.37 | 6.67 / 13.02 | 5.74 / 4.35 | 1.83 / **1.56** | 17.70 / 17.90 | 1.25 / 1.76 | 2.28 / 4.07 |
| `HPPC` | 2.67 / 2.55 | 6.31 / 12.72 | 4.11 / 2.83 | 2.33 / 1.93 | 19.10 / 16.64 | 1.15 / 2.34 | 2.02 / 3.80 |
| `ECLIPSE_COLLECTIONS` | **1.75** / **1.96** | **5.29** / **11.11** | 5.05 / 3.69 | **1.73** / 1.80 | 10.47 / 13.09 | **1.11** / 2.27 | 2.83 / 3.86 |
| `HASH_MAP` | 5.09 / 5.06 | 12.59 / 31.21 | 5.61 / 3.86 | 5.46 / 5.70 | 24.72 / 41.00 | 2.42 / 6.68 | 7.31 / 12.28 |

### `IntInt` (1,000 / 100,000 entries)

| Library | `get` | `getDependent` | `getMissing` | `containsKey` | `churn` | `getExisting` | `putAll` |
|---|---:|---:|---:|---:|---:|---:|---:|
| `MAPSMITH_LINEAR_PROBING` | 3.02 / 2.29 | 6.81 / 11.18 | 4.63 / 2.46 | 2.74 / 2.10 | 19.76 / 15.26 | 1.22 / **1.55** | **1.51** / **2.76** |
| `MAPSMITH_ROBIN_HOOD` | 3.43 / 2.96 | 6.64 / 12.82 | 4.93 / 3.46 | 3.60 / 3.70 | 12.93 / 12.21 | 1.37 / 2.87 | 3.15 / 4.54 |
| `MAPSMITH_SWISS_TABLE` | 2.68 / 3.94 | 10.24 / 19.81 | **1.74** / **2.17** | 2.54 / 3.40 | 12.27 / 12.47 | 2.01 / 3.52 | 3.34 / 5.12 |
| `AGRONA` | 3.04 / 2.07 | 8.33 / 12.91 | 5.23 / 3.94 | 3.20 / 2.76 | 21.17 / 17.81 | 1.63 / 2.69 | 3.68 / 11.35 |
| `FASTUTIL` | **1.76** / **2.03** | 6.11 / 10.95 | 4.81 / 3.90 | 1.84 / **1.57** | 16.28 / 15.79 | 1.18 / 2.19 | 1.69 / 2.90 |
| `HPPC` | 2.58 / 2.54 | 6.08 / 11.04 | 4.25 / 2.99 | 2.21 / 1.67 | 16.96 / 15.31 | **1.12** / 2.37 | 1.60 / 2.81 |
| `ECLIPSE_COLLECTIONS` | 1.99 / 2.30 | **5.73** / **10.48** | 3.69 / 4.28 | **1.53** / 1.60 | **10.12** / **10.55** | 1.16 / 1.91 | 4.38 / 2.77 |
| `HASH_MAP` | 2.49 / 4.17 | 9.45 / 26.22 | 2.78 / 3.76 | 2.25 / 3.66 | 21.41 / 30.47 | 2.27 / 4.14 | 7.99 / 9.54 |

### Retained heap footprint (`LongLong`, 100,000 entries, G1GC)

| Library | Total heap | Bytes / entry |
|---|---:|---:|
| `MAPSMITH_LINEAR_PROBING` | **5,101 KB** | **52.2 B** |
| `AGRONA` | 5,120 KB | 52.4 B |
| `ECLIPSE_COLLECTIONS` | 5,368 KB | 55.0 B |
| `HPPC` | 6,145 KB | 62.9 B |
| `FASTUTIL` | 6,145 KB | 62.9 B |
| `MAPSMITH_SWISS_TABLE` | 6,400 KB | 65.5 B |
| `MAPSMITH_ROBIN_HOOD` | 8,192 KB | 83.9 B |
| `HASH_MAP` | 9,881 KB | 101.2 B |

### `LongLongRangeMap` vs Guava `TreeRangeMap` (`33.8.0-jre`, ns/key, lower is better)

```bash
./gradlew :mapsmith-benchmarks:jmh \
  --args='LongLongRangeMapCompetitorBenchmark -f 1 -wi 3 -i 3 -w 400ms -r 400ms'
```

| Operation | 1,000: `TreeLongLongRangeMap` | 1,000: Guava `TreeRangeMap` | Speedup | 100,000: `TreeLongLongRangeMap` | 100,000: Guava `TreeRangeMap` | Speedup |
|---|---:|---:|---:|---:|---:|---:|
| `getExisting` | **15.10** | 19.19 | 1.27× | **51.82** | 61.31 | 1.18× |
| `getMissing` | **14.90** | 20.55 | 1.38× | **54.22** | 73.66 | 1.36× |
| `containsExisting` | **14.97** | 19.04 | 1.27× | **52.93** | 63.12 | 1.19× |
| `putAll` | **86.92** | 258.92 | 2.98× | **187.27** | 482.88 | 2.58× |
| `putCoalescingAll` | **148.60** | 243.49 | 1.64× | **275.15** | 611.55 | 2.22× |
| `putOverlappingAll` | **106.31** | 218.30 | 2.05× | **232.87** | 376.00 | 1.61× |
| `removeAll` | **34.51** | 84.49 | 2.45× | **53.71** | 135.56 | 2.52× |

### Extra operations, high load, and adversarial key distributions (`LongLong`)

#### `putUpdate`, `removeMissing`, and `clearMap` (1,000 / 100,000 entries)

| Library | `putUpdate` (ns) | `removeMissing` (ns) | `clearMap` (µs) |
|---|---:|---:|---:|
| `MAPSMITH_LINEAR_PROBING` | 2.17 / 3.22 | 5.72 / 4.68 | 0.237 / 48.70 |
| `MAPSMITH_ROBIN_HOOD` | 4.24 / 4.93 | 3.76 / 3.27 | 0.081 / 4.28 |
| `MAPSMITH_SWISS_TABLE` | 3.72 / 6.35 | **1.66** / **2.04** | **0.023** / **3.41** |
| `AGRONA` | 4.16 / 3.51 | 6.38 / 4.48 | 0.240 / 48.50 |
| `FASTUTIL` | 2.16 / 3.79 | 5.84 / 4.98 | 0.125 / 24.25 |
| `HPPC` | 3.15 / **3.12** | 5.07 / 3.79 | 0.120 / 24.40 |
| `ECLIPSE_COLLECTIONS` | **2.00** / 3.32 | 4.72 / 3.79 | 0.246 / 48.78 |
| `HASH_MAP` | 13.05 / 17.80 | 6.39 / 6.42 | 0.348 / 40.30 |

#### Key distributions and load-factor stress (`LongLongStressCompetitorBenchmark`)

Power-of-two open-addressed tables can look artificially fast on uniform random keys at low fill
ratios. `LongLongStressCompetitorBenchmark` tests three distributions near the 2/3 resize threshold
(~61% fill ratio):

- **`RANDOM` (160,000 entries in a 262,144-slot table):** uniform 64-bit random keys at ~61% load
  (compared to ~38% at 100,000 entries), where probe chains are longer and probing strategy matters
  more.
- **`STRIDE_256` (20,000 entries, keys `(i + 1) * 256`):** models aligned addresses, page/block
  offsets, or quantized timestamps whose low 8 bits are always zero. Hash functions that rely on
  unmixed low bits cluster into a fraction of the table.
- **`HIGH_WORD` (20,000 entries, keys `(i + 1) << 32`):** models composite 64-bit keys where the
  varying portion sits in the upper 32 bits (such as `(epoch << 32) | shardId` with a fixed shard).
  Hash functions that only mix or mask the lower 32 bits collapse every key onto the same bucket.

`mapsmith`'s default `KeyHashing.FIBONACCI` multiplies by the 64-bit golden-ratio constant and XORs
the upper 32 bits into the lower 32 bits (`h = k * 0x9e3779b97f4a7c15L; h ^ (h >>> 32)`), keeping
both `STRIDE_256` and `HIGH_WORD` evenly distributed across the table (ns/op, lower is better):

| Library | `RANDOM` 160k (`get` / `getDep` / `getMiss`) | `STRIDE_256` 20k (`get` / `getDep` / `getMiss`) | `HIGH_WORD` 20k (`get` / `getDep` / `getMiss`) |
|---|---:|---:|---:|
| `MAPSMITH_LINEAR_PROBING` | 2.58 / 12.45 / 10.38 | 3.90 / 11.29 / 10.53 | **1.76** / 10.17 / 3.51 |
| `MAPSMITH_ROBIN_HOOD` | 7.60 / 18.54 / 4.66 | 9.09 / 16.02 / 5.06 | 2.43 / 10.66 / 4.40 |
| `MAPSMITH_SWISS_TABLE` | 4.13 / 20.64 / **2.16** | 3.31 / 14.37 / **3.09** | 3.26 / 14.12 / **1.57** |
| `ECLIPSE_COLLECTIONS` | **2.02** / **11.91** / 2.25 | 2.93 / 12.42 / 4.60 | 2.76 / 12.62 / 4.25 |
| `FASTUTIL` | 3.24 / 13.55 / 9.33 | **2.51** / **10.77** / 8.78 | 2.40 / 10.78 / 8.65 |
| `HPPC` | 5.51 / 14.72 / 7.17 | 4.63 / 12.16 / 7.65 | 1.94 / **10.13** / 2.34 |
| `AGRONA` | 6.33 / 15.78 / 9.21 | 6.00 / 13.77 / 8.46 | 5.78 / 13.52 / 10.28 |

### `LongObject` (1,000 / 100,000 entries)

| Library | `get` | `getDependent` | `getMissing` | `containsKey` | `churn` | `getExisting` | `putAll` |
|---|---:|---:|---:|---:|---:|---:|---:|
| `MAPSMITH_LINEAR_PROBING` | 2.05 / 2.33 | 8.46 / 21.65 | 5.49 / 2.55 | 1.74 / 1.79 | 23.74 / 24.06 | 1.43 / **2.08** | 3.12 / **4.41** |
| `MAPSMITH_ROBIN_HOOD` | 2.93 / 3.03 | 8.50 / 23.30 | 3.06 / 2.59 | 3.20 / 2.70 | 20.59 / 18.34 | 1.58 / 3.66 | 3.98 / 5.76 |
| `MAPSMITH_SWISS_TABLE` | 2.70 / 4.03 | 11.75 / 30.25 | **1.64** / **2.05** | 2.61 / 3.36 | **11.84** / 16.14 | 4.12 / 4.53 | 4.28 / 5.33 |
| `AGRONA` | 3.06 / 2.73 | 10.64 / 24.20 | 8.04 / 3.13 | 2.99 / 2.30 | 25.52 / 25.31 | 1.63 / 2.82 | 4.96 / 13.65 |
| `FASTUTIL` | 2.01 / **2.20** | 9.23 / 22.21 | 4.97 / 4.50 | 1.64 / 1.82 | 23.37 / 22.10 | 1.50 / 2.60 | 6.26 / 4.64 |
| `HPPC` | 2.69 / 2.56 | 8.52 / 22.11 | 4.60 / 2.53 | 1.99 / **1.60** | 22.70 / 20.20 | **1.42** / 2.48 | **2.85** / **4.41** |
| `ECLIPSE_COLLECTIONS` | **1.85** / 2.39 | **7.41** / **21.16** | 3.89 / 4.23 | **1.48** / 1.61 | 12.24 / **13.92** | 1.53 / 2.37 | 3.14 / 4.96 |
| `HASH_MAP` | 4.77 / 6.05 | 12.64 / 29.69 | 6.09 / 5.51 | 5.27 / 4.22 | 19.22 / 28.71 | 10.80 / 5.32 | 8.69 / 11.16 |

## Single-key operations

One call per benchmark invocation (JMH average time), with keys taken in a random order from 65,536
precomputed probes. Each strategy uses the factory's default hash function (`MURMUR3_FINALIZER`).

### `get`

An existing key. Consecutive lookups are independent, so the CPU can overlap their cache misses.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.82 | 0.87× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.68 | 1.58× |
| Int → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.32 | 0.75× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.74 | 1.55× |
| Int → Double | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.82 | 0.90× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.76 | 1.53× |
| Int → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.19 | 0.82× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 3.69 | 1.20× |
| Long → Int | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.41 | 1.88× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.77 | 2.00× |
| Long → Long | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.44 | 1.80× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.92 | 1.67× |
| Long → Double | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.40 | 1.86× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.94 | 1.95× |
| Long → Object | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.64 | 1.65× | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.72 | 1.55× |
| Double → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.43 | 0.64× | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.89 | 1.07× |
| Double → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.43 | 0.62× | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.70 | 1.12× |
| Double → Double | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.35 | 0.65× | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.01 | 1.09× |
| Double → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.40 | 0.65× | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.48 | 0.95× |

### `getDependent`

An existing key, where the next probe depends on this lookup's value: memory latency per lookup.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 8.45 | 1.07× | `ROBIN_HOOD_MURMUR3_FINALIZER` | 13.44 | 1.89× |
| Int → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 8.46 | 1.08× | `ROBIN_HOOD_MURMUR3_FINALIZER` | 14.09 | 1.86× |
| Int → Double | `LINEAR_PROBING_MURMUR3_FINALIZER` | 10.99 | 0.94× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 16.08 | 1.72× |
| Int → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 9.79 | 1.02× | `SWISS_TABLE_MURMUR3_FINALIZER` | 22.98 | 1.29× |
| Long → Int | `ROBIN_HOOD_MURMUR3_FINALIZER` | 7.86 | 1.37× | `ROBIN_HOOD_MURMUR3_FINALIZER` | 13.38 | 2.08× |
| Long → Long | `ROBIN_HOOD_MURMUR3_FINALIZER` | 7.86 | 1.42× | `ROBIN_HOOD_MURMUR3_FINALIZER` | 14.38 | 1.96× |
| Long → Double | `SWISS_TABLE_MURMUR3_FINALIZER` | 9.97 | 1.43× | `SWISS_TABLE_MURMUR3_FINALIZER` | 16.13 | 1.89× |
| Long → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 9.40 | 1.37× | `SWISS_TABLE_MURMUR3_FINALIZER` | 23.03 | 1.37× |
| Double → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 10.70 | 1.08× | `SWISS_TABLE_MURMUR3_FINALIZER` | 15.49 | 1.78× |
| Double → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 10.56 | 1.10× | `SWISS_TABLE_MURMUR3_FINALIZER` | 16.54 | 1.65× |
| Double → Double | `SWISS_TABLE_MURMUR3_FINALIZER` | 9.58 | 0.91× | `SWISS_TABLE_MURMUR3_FINALIZER` | 11.99 | 1.49× |
| Double → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 13.05 | 0.87× | `SWISS_TABLE_MURMUR3_FINALIZER` | 25.43 | 1.08× |

### `getMissing`

A key that is not in the map.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.60 | 0.61× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.59 | 2.21× |
| Int → Long | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.49 | 0.60× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.63 | 1.24× |
| Int → Double | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.75 | 0.57× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.56 | 1.31× |
| Int → Object | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.57 | 0.53× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.39 | 1.35× |
| Long → Int | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.33 | 1.36× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.75 | 2.61× |
| Long → Long | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.26 | 1.29× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.98 | 2.45× |
| Long → Double | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.69 | 1.27× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 3.00 | 2.40× |
| Long → Object | `LINEAR_PROBING_MURMUR3_FINALIZER` | 4.45 | 1.35× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.82 | 2.53× |
| Double → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.90 | 0.99× | `SWISS_TABLE_MURMUR3_FINALIZER` | 4.08 | 1.39× |
| Double → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.02 | 0.86× | `SWISS_TABLE_MURMUR3_FINALIZER` | 4.06 | 1.60× |
| Double → Double | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.69 | 0.69× | `SWISS_TABLE_MURMUR3_FINALIZER` | 4.12 | 1.41× |
| Double → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.52 | 0.96× | `SWISS_TABLE_MURMUR3_FINALIZER` | 4.23 | 1.44× |

### `containsKey`

An existing key.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.10 | 0.73× | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.50 | 1.08× |
| Int → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.24 | 0.71× | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.46 | 1.07× |
| Int → Double | `LINEAR_PROBING_MURMUR3_FINALIZER` | 3.43 | 0.67× | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.48 | 1.07× |
| Int → Object | `LINEAR_PROBING_MURMUR3_FINALIZER` | 3.27 | 0.73× | `SWISS_TABLE_MURMUR3_FINALIZER` | 3.68 | 1.01× |
| Long → Int | `LINEAR_PROBING_MURMUR3_FINALIZER` | 2.37 | 1.63× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.38 | 1.78× |
| Long → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.45 | 1.18× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.42 | 2.01× |
| Long → Double | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.32 | 1.35× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.40 | 1.76× |
| Long → Object | `ROBIN_HOOD_MURMUR3_FINALIZER` | 2.40 | 1.25× | `SWISS_TABLE_MURMUR3_FINALIZER` | 2.38 | 1.74× |
| Double → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.19 | 0.64× | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.62 | 1.06× |
| Double → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.21 | 0.67× | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.71 | 1.05× |
| Double → Double | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.15 | 0.68× | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.75 | 1.05× |
| Double → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 6.16 | 0.67× | `SWISS_TABLE_MURMUR3_FINALIZER` | 5.45 | 1.09× |

### `churn`

`remove` followed by `put` of the same existing key, keeping the map size steady.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `LINEAR_PROBING_MURMUR3_FINALIZER` | 13.49 | 1.59× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 13.31 | 1.79× |
| Int → Long | `LINEAR_PROBING_MURMUR3_FINALIZER` | 13.53 | 1.63× | `SWISS_TABLE_MURMUR3_FINALIZER` | 16.48 | 1.50× |
| Int → Double | `LINEAR_PROBING_MURMUR3_FINALIZER` | 13.93 | 1.44× | `SWISS_TABLE_MURMUR3_FINALIZER` | 15.90 | 1.82× |
| Int → Object | `LINEAR_PROBING_MURMUR3_FINALIZER` | 17.89 | 1.09× | `SWISS_TABLE_MURMUR3_FINALIZER` | 20.45 | 1.10× |
| Long → Int | `LINEAR_PROBING_MURMUR3_FINALIZER` | 14.88 | 1.61× | `SWISS_TABLE_MURMUR3_FINALIZER` | 13.67 | 2.34× |
| Long → Long | `LINEAR_PROBING_MURMUR3_FINALIZER` | 12.58 | 1.92× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 13.92 | 2.42× |
| Long → Double | `LINEAR_PROBING_MURMUR3_FINALIZER` | 12.51 | 1.80× | `ROBIN_HOOD_MURMUR3_FINALIZER` | 15.60 | 2.11× |
| Long → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 15.47 | 1.34× | `LINEAR_PROBING_MURMUR3_FINALIZER` | 19.63 | 1.53× |
| Double → Int | `SWISS_TABLE_MURMUR3_FINALIZER` | 16.56 | 1.21× | `SWISS_TABLE_MURMUR3_FINALIZER` | 17.23 | 1.54× |
| Double → Long | `SWISS_TABLE_MURMUR3_FINALIZER` | 18.05 | 1.11× | `SWISS_TABLE_MURMUR3_FINALIZER` | 17.65 | 1.53× |
| Double → Double | `SWISS_TABLE_MURMUR3_FINALIZER` | 16.49 | 1.16× | `SWISS_TABLE_MURMUR3_FINALIZER` | 17.62 | 1.51× |
| Double → Object | `SWISS_TABLE_MURMUR3_FINALIZER` | 21.27 | 0.95× | `SWISS_TABLE_MURMUR3_FINALIZER` | 19.15 | 1.26× |

## Batch operations

Every strategy and hash function, timed as whole passes over the map (JMH throughput) and divided
by the map size.

### `getExisting`

Looks up every key, in insertion order.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `ROBIN_HOOD_IDENTITY` | 1.09 | 2.08× | `ROBIN_HOOD_IDENTITY` | 2.11 | 1.84× |
| Int → Long | `ROBIN_HOOD_IDENTITY` | 1.17 | 2.81× | `LINEAR_PROBING_IDENTITY` | 2.20 | 1.82× |
| Int → Double | `ROBIN_HOOD_IDENTITY` | 1.28 | 2.37× | `SWISS_TABLE_IDENTITY` | 1.88 | 2.14× |
| Int → Object | `ROBIN_HOOD_FIBONACCI` | 2.60 | 1.13× | `ROBIN_HOOD_IDENTITY` | 3.05 | 1.44× |
| Long → Int | `ROBIN_HOOD_IDENTITY` | 1.19 | 8.23× | `LINEAR_PROBING_IDENTITY` | 2.33 | 2.11× |
| Long → Long | `ROBIN_HOOD_IDENTITY` | 1.06 | 2.25× | `SWISS_TABLE_IDENTITY` | 2.21 | 2.28× |
| Long → Double | `ROBIN_HOOD_IDENTITY` | 1.28 | 9.51× | `ROBIN_HOOD_IDENTITY` | 2.30 | 2.63× |
| Long → Object | `ROBIN_HOOD_FIBONACCI` | 2.57 | 4.84× | `ROBIN_HOOD_IDENTITY` | 2.92 | 1.71× |
| Double → Int | `SWISS_TABLE_FIBONACCI` | 2.39 | 0.85× | `SWISS_TABLE_IDENTITY` | 3.88 | 1.27× |
| Double → Long | `SWISS_TABLE_FIBONACCI` | 2.38 | 0.81× | `SWISS_TABLE_IDENTITY` | 3.81 | 1.32× |
| Double → Double | `LINEAR_PROBING_FIBONACCI` | 2.77 | 0.96× | `SWISS_TABLE_IDENTITY` | 4.22 | 1.23× |
| Double → Object | `LINEAR_PROBING_IDENTITY` | 3.63 | 0.62× | `SWISS_TABLE_IDENTITY` | 5.20 | 0.98× |

### `putAll`

Creates a map presized for `size` entries and inserts every key.

| Key → value | 1,000: best map | ns | vs `HashMap` | 100,000: best map | ns | vs `HashMap` |
|---|---|---:|---:|---|---:|---:|
| Int → Int | `LINEAR_PROBING_IDENTITY` | 1.84 | 4.25× | `ROBIN_HOOD_IDENTITY` | 3.88 | 2.48× |
| Int → Long | `LINEAR_PROBING_IDENTITY` | 2.07 | 3.85× | `LINEAR_PROBING_IDENTITY` | 3.90 | 2.33× |
| Int → Double | `LINEAR_PROBING_IDENTITY` | 2.06 | 3.94× | `ROBIN_HOOD_IDENTITY` | 3.67 | 2.46× |
| Int → Object | `LINEAR_PROBING_IDENTITY` | 3.34 | 2.32× | `ROBIN_HOOD_IDENTITY` | 4.69 | 1.86× |
| Long → Int | `SWISS_TABLE_IDENTITY` | 2.09 | 4.41× | `SWISS_TABLE_IDENTITY` | 2.76 | 4.31× |
| Long → Long | `LINEAR_PROBING_IDENTITY` | 2.14 | 4.30× | `SWISS_TABLE_IDENTITY` | 3.00 | 4.11× |
| Long → Double | `LINEAR_PROBING_IDENTITY` | 2.15 | 4.14× | `SWISS_TABLE_IDENTITY` | 3.05 | 3.97× |
| Long → Object | `LINEAR_PROBING_FIBONACCI` | 3.52 | 2.37× | `SWISS_TABLE_IDENTITY` | 4.64 | 2.47× |
| Double → Int | `LINEAR_PROBING_IDENTITY` | 2.69 | 3.07× | `LINEAR_PROBING_IDENTITY` | 3.55 | 2.95× |
| Double → Long | `SWISS_TABLE_FIBONACCI` | 2.77 | 3.07× | `LINEAR_PROBING_FIBONACCI` | 3.88 | 2.89× |
| Double → Double | `LINEAR_PROBING_FIBONACCI` | 2.72 | 3.06× | `LINEAR_PROBING_IDENTITY` | 3.64 | 2.91× |
| Double → Object | `LINEAR_PROBING_IDENTITY` | 3.92 | 1.93× | `LINEAR_PROBING_FIBONACCI` | 5.03 | 1.79× |

## Raw results

```text
Benchmark                                                            (mapKind)  (size)   Mode  Cnt       Score        Error  Units
DoubleDoubleMapBenchmark.getExisting          LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  344157.842 ±   2234.635  ops/s
DoubleDoubleMapBenchmark.getExisting          LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1845.093 ±     12.522  ops/s
DoubleDoubleMapBenchmark.getExisting                  LINEAR_PROBING_FIBONACCI    1000  thrpt   10  360724.941 ±   1355.363  ops/s
DoubleDoubleMapBenchmark.getExisting                  LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2049.768 ±     24.866  ops/s
DoubleDoubleMapBenchmark.getExisting                  LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  359233.266 ±   2777.665  ops/s
DoubleDoubleMapBenchmark.getExisting                  LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1929.325 ±     15.398  ops/s
DoubleDoubleMapBenchmark.getExisting                   LINEAR_PROBING_IDENTITY    1000  thrpt   10  360678.336 ±   1258.712  ops/s
DoubleDoubleMapBenchmark.getExisting                   LINEAR_PROBING_IDENTITY  100000  thrpt   10    2094.101 ±      7.907  ops/s
DoubleDoubleMapBenchmark.getExisting              ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  293325.094 ±   3411.872  ops/s
DoubleDoubleMapBenchmark.getExisting              ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1554.825 ±      7.229  ops/s
DoubleDoubleMapBenchmark.getExisting                      ROBIN_HOOD_FIBONACCI    1000  thrpt   10  303771.722 ±   3580.517  ops/s
DoubleDoubleMapBenchmark.getExisting                      ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1762.295 ±     47.555  ops/s
DoubleDoubleMapBenchmark.getExisting                      ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  297348.753 ±   2486.317  ops/s
DoubleDoubleMapBenchmark.getExisting                      ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1661.333 ±     24.938  ops/s
DoubleDoubleMapBenchmark.getExisting                       ROBIN_HOOD_IDENTITY    1000  thrpt   10  320627.964 ±   1776.504  ops/s
DoubleDoubleMapBenchmark.getExisting                       ROBIN_HOOD_IDENTITY  100000  thrpt   10    1884.038 ±      9.037  ops/s
DoubleDoubleMapBenchmark.getExisting             SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  315808.110 ±   2769.539  ops/s
DoubleDoubleMapBenchmark.getExisting             SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1917.649 ±     21.505  ops/s
DoubleDoubleMapBenchmark.getExisting                     SWISS_TABLE_FIBONACCI    1000  thrpt   10  358294.574 ±   2429.284  ops/s
DoubleDoubleMapBenchmark.getExisting                     SWISS_TABLE_FIBONACCI  100000  thrpt   10    2173.533 ±     63.715  ops/s
DoubleDoubleMapBenchmark.getExisting                     SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  356314.869 ±   2016.875  ops/s
DoubleDoubleMapBenchmark.getExisting                     SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2085.650 ±     32.496  ops/s
DoubleDoubleMapBenchmark.getExisting                      SWISS_TABLE_IDENTITY    1000  thrpt   10  347758.480 ±   1478.266  ops/s
DoubleDoubleMapBenchmark.getExisting                      SWISS_TABLE_IDENTITY  100000  thrpt   10    2367.452 ±     30.555  ops/s
DoubleDoubleMapBenchmark.getExisting                                  HASH_MAP    1000  thrpt   10  376829.931 ±  35038.803  ops/s
DoubleDoubleMapBenchmark.getExisting                                  HASH_MAP  100000  thrpt   10    1921.903 ±     33.624  ops/s
DoubleDoubleMapBenchmark.putAll               LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  320623.301 ±    929.108  ops/s
DoubleDoubleMapBenchmark.putAll               LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2019.579 ±     47.723  ops/s
DoubleDoubleMapBenchmark.putAll                       LINEAR_PROBING_FIBONACCI    1000  thrpt   10  367371.209 ±   3317.764  ops/s
DoubleDoubleMapBenchmark.putAll                       LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2662.588 ±     81.466  ops/s
DoubleDoubleMapBenchmark.putAll                       LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  349080.796 ±   1302.850  ops/s
DoubleDoubleMapBenchmark.putAll                       LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2332.743 ±    175.255  ops/s
DoubleDoubleMapBenchmark.putAll                        LINEAR_PROBING_IDENTITY    1000  thrpt   10  365579.348 ±    938.456  ops/s
DoubleDoubleMapBenchmark.putAll                        LINEAR_PROBING_IDENTITY  100000  thrpt   10    2743.839 ±     90.414  ops/s
DoubleDoubleMapBenchmark.putAll                   ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  221623.538 ±    849.164  ops/s
DoubleDoubleMapBenchmark.putAll                   ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1516.908 ±     44.778  ops/s
DoubleDoubleMapBenchmark.putAll                           ROBIN_HOOD_FIBONACCI    1000  thrpt   10  248414.863 ±    553.514  ops/s
DoubleDoubleMapBenchmark.putAll                           ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1511.633 ±     15.511  ops/s
DoubleDoubleMapBenchmark.putAll                           ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  240020.108 ±    386.533  ops/s
DoubleDoubleMapBenchmark.putAll                           ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1507.176 ±     19.893  ops/s
DoubleDoubleMapBenchmark.putAll                            ROBIN_HOOD_IDENTITY    1000  thrpt   10  250932.662 ±    867.283  ops/s
DoubleDoubleMapBenchmark.putAll                            ROBIN_HOOD_IDENTITY  100000  thrpt   10    1679.838 ±     23.871  ops/s
DoubleDoubleMapBenchmark.putAll                  SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  288178.401 ±   5215.008  ops/s
DoubleDoubleMapBenchmark.putAll                  SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2512.673 ±     86.831  ops/s
DoubleDoubleMapBenchmark.putAll                          SWISS_TABLE_FIBONACCI    1000  thrpt   10  351763.886 ±   4435.049  ops/s
DoubleDoubleMapBenchmark.putAll                          SWISS_TABLE_FIBONACCI  100000  thrpt   10    2264.617 ±     44.226  ops/s
DoubleDoubleMapBenchmark.putAll                          SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  336976.648 ±   1455.313  ops/s
DoubleDoubleMapBenchmark.putAll                          SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2403.942 ±     55.230  ops/s
DoubleDoubleMapBenchmark.putAll                           SWISS_TABLE_IDENTITY    1000  thrpt   10  364174.446 ±   2509.089  ops/s
DoubleDoubleMapBenchmark.putAll                           SWISS_TABLE_IDENTITY  100000  thrpt   10    2456.942 ±     93.355  ops/s
DoubleDoubleMapBenchmark.putAll                                       HASH_MAP    1000  thrpt   10  119885.740 ±   2095.447  ops/s
DoubleDoubleMapBenchmark.putAll                                       HASH_MAP  100000  thrpt   10     944.315 ±     19.247  ops/s
DoubleIntMapBenchmark.getExisting             LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  377767.178 ±   1725.840  ops/s
DoubleIntMapBenchmark.getExisting             LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1969.554 ±     28.002  ops/s
DoubleIntMapBenchmark.getExisting                     LINEAR_PROBING_FIBONACCI    1000  thrpt   10  400295.471 ±   1061.846  ops/s
DoubleIntMapBenchmark.getExisting                     LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2237.590 ±     27.576  ops/s
DoubleIntMapBenchmark.getExisting                     LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  398151.021 ±   1321.664  ops/s
DoubleIntMapBenchmark.getExisting                     LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2124.179 ±     58.023  ops/s
DoubleIntMapBenchmark.getExisting                      LINEAR_PROBING_IDENTITY    1000  thrpt   10  406169.204 ±   1776.541  ops/s
DoubleIntMapBenchmark.getExisting                      LINEAR_PROBING_IDENTITY  100000  thrpt   10    2329.549 ±     21.464  ops/s
DoubleIntMapBenchmark.getExisting                 ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  362918.768 ±   4713.510  ops/s
DoubleIntMapBenchmark.getExisting                 ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1659.424 ±      8.480  ops/s
DoubleIntMapBenchmark.getExisting                         ROBIN_HOOD_FIBONACCI    1000  thrpt   10  409584.032 ±   3330.723  ops/s
DoubleIntMapBenchmark.getExisting                         ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1935.925 ±      8.928  ops/s
DoubleIntMapBenchmark.getExisting                         ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  374519.837 ±   2451.632  ops/s
DoubleIntMapBenchmark.getExisting                         ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1791.250 ±      7.546  ops/s
DoubleIntMapBenchmark.getExisting                          ROBIN_HOOD_IDENTITY    1000  thrpt   10  369003.659 ±   1795.960  ops/s
DoubleIntMapBenchmark.getExisting                          ROBIN_HOOD_IDENTITY  100000  thrpt   10    2063.905 ±     11.068  ops/s
DoubleIntMapBenchmark.getExisting                SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  398580.954 ±   2487.664  ops/s
DoubleIntMapBenchmark.getExisting                SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2091.514 ±     30.094  ops/s
DoubleIntMapBenchmark.getExisting                        SWISS_TABLE_FIBONACCI    1000  thrpt   10  418498.742 ±   3959.151  ops/s
DoubleIntMapBenchmark.getExisting                        SWISS_TABLE_FIBONACCI  100000  thrpt   10    2413.787 ±     34.679  ops/s
DoubleIntMapBenchmark.getExisting                        SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  411502.452 ±   1291.760  ops/s
DoubleIntMapBenchmark.getExisting                        SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2240.449 ±     42.235  ops/s
DoubleIntMapBenchmark.getExisting                         SWISS_TABLE_IDENTITY    1000  thrpt   10  372244.777 ±   1284.109  ops/s
DoubleIntMapBenchmark.getExisting                         SWISS_TABLE_IDENTITY  100000  thrpt   10    2574.357 ±    127.463  ops/s
DoubleIntMapBenchmark.getExisting                                     HASH_MAP    1000  thrpt   10  494480.662 ±  41981.547  ops/s
DoubleIntMapBenchmark.getExisting                                     HASH_MAP  100000  thrpt   10    2026.136 ±     10.623  ops/s
DoubleIntMapBenchmark.putAll                  LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  325584.485 ±    838.096  ops/s
DoubleIntMapBenchmark.putAll                  LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2056.491 ±     48.653  ops/s
DoubleIntMapBenchmark.putAll                          LINEAR_PROBING_FIBONACCI    1000  thrpt   10  370256.920 ±   1066.976  ops/s
DoubleIntMapBenchmark.putAll                          LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2791.268 ±     89.919  ops/s
DoubleIntMapBenchmark.putAll                          LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  355269.895 ±   1591.413  ops/s
DoubleIntMapBenchmark.putAll                          LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2504.881 ±     97.591  ops/s
DoubleIntMapBenchmark.putAll                           LINEAR_PROBING_IDENTITY    1000  thrpt   10  372390.486 ±   1692.855  ops/s
DoubleIntMapBenchmark.putAll                           LINEAR_PROBING_IDENTITY  100000  thrpt   10    2816.968 ±    133.277  ops/s
DoubleIntMapBenchmark.putAll                      ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  224838.020 ±    280.559  ops/s
DoubleIntMapBenchmark.putAll                      ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1643.500 ±     41.159  ops/s
DoubleIntMapBenchmark.putAll                              ROBIN_HOOD_FIBONACCI    1000  thrpt   10  250739.878 ±   1064.918  ops/s
DoubleIntMapBenchmark.putAll                              ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1623.421 ±     14.041  ops/s
DoubleIntMapBenchmark.putAll                              ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  241577.306 ±    577.616  ops/s
DoubleIntMapBenchmark.putAll                              ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1535.827 ±     16.662  ops/s
DoubleIntMapBenchmark.putAll                               ROBIN_HOOD_IDENTITY    1000  thrpt   10  255265.912 ±    489.758  ops/s
DoubleIntMapBenchmark.putAll                               ROBIN_HOOD_IDENTITY  100000  thrpt   10    1681.879 ±     17.522  ops/s
DoubleIntMapBenchmark.putAll                     SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  305740.680 ±   6765.689  ops/s
DoubleIntMapBenchmark.putAll                     SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2081.839 ±    124.450  ops/s
DoubleIntMapBenchmark.putAll                             SWISS_TABLE_FIBONACCI    1000  thrpt   10  365818.108 ±   1640.438  ops/s
DoubleIntMapBenchmark.putAll                             SWISS_TABLE_FIBONACCI  100000  thrpt   10    2489.754 ±     97.711  ops/s
DoubleIntMapBenchmark.putAll                             SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  339386.529 ±    961.814  ops/s
DoubleIntMapBenchmark.putAll                             SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2623.415 ±    149.748  ops/s
DoubleIntMapBenchmark.putAll                              SWISS_TABLE_IDENTITY    1000  thrpt   10  370113.036 ±   1679.068  ops/s
DoubleIntMapBenchmark.putAll                              SWISS_TABLE_IDENTITY  100000  thrpt   10    2553.693 ±    113.650  ops/s
DoubleIntMapBenchmark.putAll                                          HASH_MAP    1000  thrpt   10  121136.927 ±    540.949  ops/s
DoubleIntMapBenchmark.putAll                                          HASH_MAP  100000  thrpt   10     956.448 ±     15.431  ops/s
DoubleLongMapBenchmark.getExisting            LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  377613.332 ±   1523.595  ops/s
DoubleLongMapBenchmark.getExisting            LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1959.836 ±     23.016  ops/s
DoubleLongMapBenchmark.getExisting                    LINEAR_PROBING_FIBONACCI    1000  thrpt   10  398060.239 ±   1188.668  ops/s
DoubleLongMapBenchmark.getExisting                    LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2234.444 ±     28.745  ops/s
DoubleLongMapBenchmark.getExisting                    LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  398182.935 ±   1739.770  ops/s
DoubleLongMapBenchmark.getExisting                    LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2119.426 ±     22.725  ops/s
DoubleLongMapBenchmark.getExisting                     LINEAR_PROBING_IDENTITY    1000  thrpt   10  404316.715 ±   2260.398  ops/s
DoubleLongMapBenchmark.getExisting                     LINEAR_PROBING_IDENTITY  100000  thrpt   10    2301.655 ±     22.000  ops/s
DoubleLongMapBenchmark.getExisting                ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  362435.482 ±   5365.462  ops/s
DoubleLongMapBenchmark.getExisting                ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1641.015 ±      9.757  ops/s
DoubleLongMapBenchmark.getExisting                        ROBIN_HOOD_FIBONACCI    1000  thrpt   10  410667.110 ±   2098.516  ops/s
DoubleLongMapBenchmark.getExisting                        ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1914.336 ±      9.875  ops/s
DoubleLongMapBenchmark.getExisting                        ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  374094.536 ±   2823.645  ops/s
DoubleLongMapBenchmark.getExisting                        ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1768.333 ±     10.099  ops/s
DoubleLongMapBenchmark.getExisting                         ROBIN_HOOD_IDENTITY    1000  thrpt   10  398498.072 ±   3441.725  ops/s
DoubleLongMapBenchmark.getExisting                         ROBIN_HOOD_IDENTITY  100000  thrpt   10    2018.424 ±     25.714  ops/s
DoubleLongMapBenchmark.getExisting               SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  401549.632 ±   2747.632  ops/s
DoubleLongMapBenchmark.getExisting               SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2121.205 ±     40.053  ops/s
DoubleLongMapBenchmark.getExisting                       SWISS_TABLE_FIBONACCI    1000  thrpt   10  420269.234 ±   2028.213  ops/s
DoubleLongMapBenchmark.getExisting                       SWISS_TABLE_FIBONACCI  100000  thrpt   10    2421.268 ±     28.650  ops/s
DoubleLongMapBenchmark.getExisting                       SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  412690.486 ±   1650.518  ops/s
DoubleLongMapBenchmark.getExisting                       SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2253.411 ±     44.870  ops/s
DoubleLongMapBenchmark.getExisting                        SWISS_TABLE_IDENTITY    1000  thrpt   10  372960.526 ±   1029.528  ops/s
DoubleLongMapBenchmark.getExisting                        SWISS_TABLE_IDENTITY  100000  thrpt   10    2622.923 ±     65.692  ops/s
DoubleLongMapBenchmark.getExisting                                    HASH_MAP    1000  thrpt   10  519324.535 ±  21577.429  ops/s
DoubleLongMapBenchmark.getExisting                                    HASH_MAP  100000  thrpt   10    1989.949 ±     21.399  ops/s
DoubleLongMapBenchmark.putAll                 LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  320092.552 ±   1248.955  ops/s
DoubleLongMapBenchmark.putAll                 LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1966.699 ±     70.669  ops/s
DoubleLongMapBenchmark.putAll                         LINEAR_PROBING_FIBONACCI    1000  thrpt   10  356873.336 ±  11852.488  ops/s
DoubleLongMapBenchmark.putAll                         LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2579.443 ±    216.913  ops/s
DoubleLongMapBenchmark.putAll                         LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  346942.307 ±   1710.323  ops/s
DoubleLongMapBenchmark.putAll                         LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2195.664 ±     98.794  ops/s
DoubleLongMapBenchmark.putAll                          LINEAR_PROBING_IDENTITY    1000  thrpt   10  313981.915 ±  94269.732  ops/s
DoubleLongMapBenchmark.putAll                          LINEAR_PROBING_IDENTITY  100000  thrpt   10    2576.886 ±    120.408  ops/s
DoubleLongMapBenchmark.putAll                     ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  219359.573 ±    832.997  ops/s
DoubleLongMapBenchmark.putAll                     ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1497.656 ±     37.615  ops/s
DoubleLongMapBenchmark.putAll                             ROBIN_HOOD_FIBONACCI    1000  thrpt   10  244527.697 ±   1518.679  ops/s
DoubleLongMapBenchmark.putAll                             ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1447.598 ±     17.877  ops/s
DoubleLongMapBenchmark.putAll                             ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  236664.421 ±   1852.130  ops/s
DoubleLongMapBenchmark.putAll                             ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1429.778 ±     26.278  ops/s
DoubleLongMapBenchmark.putAll                              ROBIN_HOOD_IDENTITY    1000  thrpt   10  250900.991 ±   2293.358  ops/s
DoubleLongMapBenchmark.putAll                              ROBIN_HOOD_IDENTITY  100000  thrpt   10    1538.554 ±     34.969  ops/s
DoubleLongMapBenchmark.putAll                    SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  285312.730 ±  10979.168  ops/s
DoubleLongMapBenchmark.putAll                    SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2100.608 ±     82.373  ops/s
DoubleLongMapBenchmark.putAll                            SWISS_TABLE_FIBONACCI    1000  thrpt   10  360815.918 ±   5712.208  ops/s
DoubleLongMapBenchmark.putAll                            SWISS_TABLE_FIBONACCI  100000  thrpt   10    1987.479 ±     84.300  ops/s
DoubleLongMapBenchmark.putAll                            SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  340436.666 ±   3460.551  ops/s
DoubleLongMapBenchmark.putAll                            SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2405.697 ±    156.794  ops/s
DoubleLongMapBenchmark.putAll                             SWISS_TABLE_IDENTITY    1000  thrpt   10  357706.308 ±  10724.246  ops/s
DoubleLongMapBenchmark.putAll                             SWISS_TABLE_IDENTITY  100000  thrpt   10    2067.276 ±    121.054  ops/s
DoubleLongMapBenchmark.putAll                                         HASH_MAP    1000  thrpt   10  117667.521 ±   2478.420  ops/s
DoubleLongMapBenchmark.putAll                                         HASH_MAP  100000  thrpt   10     891.925 ±     57.672  ops/s
DoubleObjectMapBenchmark.getExisting          LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  241047.787 ±   6280.048  ops/s
DoubleObjectMapBenchmark.getExisting          LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1470.683 ±     49.320  ops/s
DoubleObjectMapBenchmark.getExisting                  LINEAR_PROBING_FIBONACCI    1000  thrpt   10  252765.284 ±   4672.439  ops/s
DoubleObjectMapBenchmark.getExisting                  LINEAR_PROBING_FIBONACCI  100000  thrpt   10    1641.990 ±     38.952  ops/s
DoubleObjectMapBenchmark.getExisting                  LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  259348.021 ±   1667.315  ops/s
DoubleObjectMapBenchmark.getExisting                  LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1600.915 ±      2.672  ops/s
DoubleObjectMapBenchmark.getExisting                   LINEAR_PROBING_IDENTITY    1000  thrpt   10  275328.426 ±    909.042  ops/s
DoubleObjectMapBenchmark.getExisting                   LINEAR_PROBING_IDENTITY  100000  thrpt   10    1785.528 ±      8.415  ops/s
DoubleObjectMapBenchmark.getExisting              ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  225010.501 ±   1356.792  ops/s
DoubleObjectMapBenchmark.getExisting              ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1187.704 ±      8.440  ops/s
DoubleObjectMapBenchmark.getExisting                      ROBIN_HOOD_FIBONACCI    1000  thrpt   10  227761.238 ±    991.719  ops/s
DoubleObjectMapBenchmark.getExisting                      ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1331.748 ±      4.861  ops/s
DoubleObjectMapBenchmark.getExisting                      ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  222003.157 ±   2421.384  ops/s
DoubleObjectMapBenchmark.getExisting                      ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1227.473 ±      2.607  ops/s
DoubleObjectMapBenchmark.getExisting                       ROBIN_HOOD_IDENTITY    1000  thrpt   10  239309.671 ±    967.884  ops/s
DoubleObjectMapBenchmark.getExisting                       ROBIN_HOOD_IDENTITY  100000  thrpt   10    1350.647 ±      6.646  ops/s
DoubleObjectMapBenchmark.getExisting             SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  243142.518 ±   2329.176  ops/s
DoubleObjectMapBenchmark.getExisting             SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1485.840 ±     12.495  ops/s
DoubleObjectMapBenchmark.getExisting                     SWISS_TABLE_FIBONACCI    1000  thrpt   10  243448.708 ±   1391.170  ops/s
DoubleObjectMapBenchmark.getExisting                     SWISS_TABLE_FIBONACCI  100000  thrpt   10    1583.870 ±      8.755  ops/s
DoubleObjectMapBenchmark.getExisting                     SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  252957.472 ±   1333.600  ops/s
DoubleObjectMapBenchmark.getExisting                     SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    1499.505 ±      7.728  ops/s
DoubleObjectMapBenchmark.getExisting                      SWISS_TABLE_IDENTITY    1000  thrpt   10  252880.572 ±   2715.921  ops/s
DoubleObjectMapBenchmark.getExisting                      SWISS_TABLE_IDENTITY  100000  thrpt   10    1923.619 ±     28.887  ops/s
DoubleObjectMapBenchmark.getExisting                                  HASH_MAP    1000  thrpt   10  441361.167 ±  13412.163  ops/s
DoubleObjectMapBenchmark.getExisting                                  HASH_MAP  100000  thrpt   10    1964.462 ±     15.907  ops/s
DoubleObjectMapBenchmark.putAll               LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  238303.787 ±   1576.362  ops/s
DoubleObjectMapBenchmark.putAll               LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1675.197 ±     71.529  ops/s
DoubleObjectMapBenchmark.putAll                       LINEAR_PROBING_FIBONACCI    1000  thrpt   10  252494.064 ±    815.032  ops/s
DoubleObjectMapBenchmark.putAll                       LINEAR_PROBING_FIBONACCI  100000  thrpt   10    1989.531 ±     57.628  ops/s
DoubleObjectMapBenchmark.putAll                       LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  246765.454 ±    636.118  ops/s
DoubleObjectMapBenchmark.putAll                       LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1977.808 ±     52.764  ops/s
DoubleObjectMapBenchmark.putAll                        LINEAR_PROBING_IDENTITY    1000  thrpt   10  255367.384 ±    795.792  ops/s
DoubleObjectMapBenchmark.putAll                        LINEAR_PROBING_IDENTITY  100000  thrpt   10    1763.239 ±     42.321  ops/s
DoubleObjectMapBenchmark.putAll                   ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  194561.686 ±   1036.601  ops/s
DoubleObjectMapBenchmark.putAll                   ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1377.240 ±     51.426  ops/s
DoubleObjectMapBenchmark.putAll                           ROBIN_HOOD_FIBONACCI    1000  thrpt   10  210297.764 ±   2490.952  ops/s
DoubleObjectMapBenchmark.putAll                           ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1617.700 ±     62.910  ops/s
DoubleObjectMapBenchmark.putAll                           ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  207085.014 ±   2252.735  ops/s
DoubleObjectMapBenchmark.putAll                           ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1574.598 ±     90.668  ops/s
DoubleObjectMapBenchmark.putAll                            ROBIN_HOOD_IDENTITY    1000  thrpt   10  211017.516 ±   1541.110  ops/s
DoubleObjectMapBenchmark.putAll                            ROBIN_HOOD_IDENTITY  100000  thrpt   10    1586.251 ±     97.427  ops/s
DoubleObjectMapBenchmark.putAll                  SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  229828.438 ±    548.661  ops/s
DoubleObjectMapBenchmark.putAll                  SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10     931.554 ±     28.607  ops/s
DoubleObjectMapBenchmark.putAll                          SWISS_TABLE_FIBONACCI    1000  thrpt   10  248284.135 ±   1531.354  ops/s
DoubleObjectMapBenchmark.putAll                          SWISS_TABLE_FIBONACCI  100000  thrpt   10    1771.200 ±     21.139  ops/s
DoubleObjectMapBenchmark.putAll                          SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  240266.363 ±    808.559  ops/s
DoubleObjectMapBenchmark.putAll                          SWISS_TABLE_XOR_SHIFT  100000  thrpt   10     988.303 ±     17.704  ops/s
DoubleObjectMapBenchmark.putAll                           SWISS_TABLE_IDENTITY    1000  thrpt   10  252606.019 ±   1398.100  ops/s
DoubleObjectMapBenchmark.putAll                           SWISS_TABLE_IDENTITY  100000  thrpt   10    1570.731 ±     28.967  ops/s
DoubleObjectMapBenchmark.putAll                                       HASH_MAP    1000  thrpt   10  132178.379 ±   7577.174  ops/s
DoubleObjectMapBenchmark.putAll                                       HASH_MAP  100000  thrpt   10    1108.896 ±      6.754  ops/s
IntDoubleMapBenchmark.getExisting             LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  519021.954 ±   7582.972  ops/s
IntDoubleMapBenchmark.getExisting             LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3369.826 ±    352.430  ops/s
IntDoubleMapBenchmark.getExisting                     LINEAR_PROBING_FIBONACCI    1000  thrpt   10  708466.925 ±   3979.251  ops/s
IntDoubleMapBenchmark.getExisting                     LINEAR_PROBING_FIBONACCI  100000  thrpt   10    3868.464 ±    249.246  ops/s
IntDoubleMapBenchmark.getExisting                     LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  604149.895 ±  12230.357  ops/s
IntDoubleMapBenchmark.getExisting                     LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3829.759 ±    324.005  ops/s
IntDoubleMapBenchmark.getExisting                      LINEAR_PROBING_IDENTITY    1000  thrpt   10  759526.936 ±  25239.834  ops/s
IntDoubleMapBenchmark.getExisting                      LINEAR_PROBING_IDENTITY  100000  thrpt   10    4482.986 ±    431.174  ops/s
IntDoubleMapBenchmark.getExisting                 ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  459042.019 ±   3109.687  ops/s
IntDoubleMapBenchmark.getExisting                 ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    3295.925 ±    227.658  ops/s
IntDoubleMapBenchmark.getExisting                         ROBIN_HOOD_FIBONACCI    1000  thrpt   10  695885.663 ±   9382.137  ops/s
IntDoubleMapBenchmark.getExisting                         ROBIN_HOOD_FIBONACCI  100000  thrpt   10    4012.237 ±    562.237  ops/s
IntDoubleMapBenchmark.getExisting                         ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  574085.979 ±   7508.534  ops/s
IntDoubleMapBenchmark.getExisting                         ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    3171.136 ±    197.894  ops/s
IntDoubleMapBenchmark.getExisting                          ROBIN_HOOD_IDENTITY    1000  thrpt   10  779331.941 ±   5369.753  ops/s
IntDoubleMapBenchmark.getExisting                          ROBIN_HOOD_IDENTITY  100000  thrpt   10    4361.624 ±    362.489  ops/s
IntDoubleMapBenchmark.getExisting                SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  520897.370 ±   6368.930  ops/s
IntDoubleMapBenchmark.getExisting                SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3014.467 ±    139.884  ops/s
IntDoubleMapBenchmark.getExisting                        SWISS_TABLE_FIBONACCI    1000  thrpt   10  666543.254 ±  10722.751  ops/s
IntDoubleMapBenchmark.getExisting                        SWISS_TABLE_FIBONACCI  100000  thrpt   10    3987.720 ±    262.239  ops/s
IntDoubleMapBenchmark.getExisting                        SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  598759.878 ±   6122.568  ops/s
IntDoubleMapBenchmark.getExisting                        SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3551.208 ±    246.412  ops/s
IntDoubleMapBenchmark.getExisting                         SWISS_TABLE_IDENTITY    1000  thrpt   10  702977.697 ±   8344.024  ops/s
IntDoubleMapBenchmark.getExisting                         SWISS_TABLE_IDENTITY  100000  thrpt   10    5309.334 ±    279.812  ops/s
IntDoubleMapBenchmark.getExisting                                     HASH_MAP    1000  thrpt   10  328893.297 ± 114887.365  ops/s
IntDoubleMapBenchmark.getExisting                                     HASH_MAP  100000  thrpt   10    2486.087 ±     20.907  ops/s
IntDoubleMapBenchmark.putAll                  LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  371312.769 ±   4747.403  ops/s
IntDoubleMapBenchmark.putAll                  LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2296.304 ±     39.855  ops/s
IntDoubleMapBenchmark.putAll                          LINEAR_PROBING_FIBONACCI    1000  thrpt   10  447518.255 ±   2383.992  ops/s
IntDoubleMapBenchmark.putAll                          LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2369.897 ±    141.392  ops/s
IntDoubleMapBenchmark.putAll                          LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  412800.440 ±   1966.532  ops/s
IntDoubleMapBenchmark.putAll                          LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2602.530 ±     47.962  ops/s
IntDoubleMapBenchmark.putAll                           LINEAR_PROBING_IDENTITY    1000  thrpt   10  485952.784 ±    789.467  ops/s
IntDoubleMapBenchmark.putAll                           LINEAR_PROBING_IDENTITY  100000  thrpt   10    2583.364 ±     39.855  ops/s
IntDoubleMapBenchmark.putAll                      ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  273477.328 ±    664.653  ops/s
IntDoubleMapBenchmark.putAll                      ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2241.252 ±    155.484  ops/s
IntDoubleMapBenchmark.putAll                              ROBIN_HOOD_FIBONACCI    1000  thrpt   10  325889.971 ±   1366.466  ops/s
IntDoubleMapBenchmark.putAll                              ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2456.195 ±    313.113  ops/s
IntDoubleMapBenchmark.putAll                              ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  304320.782 ±    650.440  ops/s
IntDoubleMapBenchmark.putAll                              ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2155.401 ±    137.664  ops/s
IntDoubleMapBenchmark.putAll                               ROBIN_HOOD_IDENTITY    1000  thrpt   10  337085.791 ±   1740.433  ops/s
IntDoubleMapBenchmark.putAll                               ROBIN_HOOD_IDENTITY  100000  thrpt   10    2725.623 ±    112.615  ops/s
IntDoubleMapBenchmark.putAll                     SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  357297.853 ±   5388.441  ops/s
IntDoubleMapBenchmark.putAll                     SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2166.569 ±     73.738  ops/s
IntDoubleMapBenchmark.putAll                             SWISS_TABLE_FIBONACCI    1000  thrpt   10  433134.758 ±   3792.313  ops/s
IntDoubleMapBenchmark.putAll                             SWISS_TABLE_FIBONACCI  100000  thrpt   10    2159.468 ±     42.671  ops/s
IntDoubleMapBenchmark.putAll                             SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  395346.645 ±   2013.726  ops/s
IntDoubleMapBenchmark.putAll                             SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2204.679 ±     70.254  ops/s
IntDoubleMapBenchmark.putAll                              SWISS_TABLE_IDENTITY    1000  thrpt   10  453983.328 ±   9108.861  ops/s
IntDoubleMapBenchmark.putAll                              SWISS_TABLE_IDENTITY  100000  thrpt   10    2294.396 ±    119.914  ops/s
IntDoubleMapBenchmark.putAll                                          HASH_MAP    1000  thrpt   10  123260.637 ±    706.776  ops/s
IntDoubleMapBenchmark.putAll                                          HASH_MAP  100000  thrpt   10    1106.751 ±      7.389  ops/s
IntIntMapBenchmark.getExisting                LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  566666.396 ±  11046.319  ops/s
IntIntMapBenchmark.getExisting                LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3488.334 ±    396.955  ops/s
IntIntMapBenchmark.getExisting                        LINEAR_PROBING_FIBONACCI    1000  thrpt   10  773710.102 ±  11246.763  ops/s
IntIntMapBenchmark.getExisting                        LINEAR_PROBING_FIBONACCI  100000  thrpt   10    3875.389 ±    366.259  ops/s
IntIntMapBenchmark.getExisting                        LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  670759.128 ±   5120.820  ops/s
IntIntMapBenchmark.getExisting                        LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    4055.014 ±    387.938  ops/s
IntIntMapBenchmark.getExisting                         LINEAR_PROBING_IDENTITY    1000  thrpt   10  844632.438 ±  16448.079  ops/s
IntIntMapBenchmark.getExisting                         LINEAR_PROBING_IDENTITY  100000  thrpt   10    4625.973 ±    437.149  ops/s
IntIntMapBenchmark.getExisting                    ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  492541.641 ±   1823.762  ops/s
IntIntMapBenchmark.getExisting                    ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    3296.496 ±    489.248  ops/s
IntIntMapBenchmark.getExisting                            ROBIN_HOOD_FIBONACCI    1000  thrpt   10  761112.865 ±   2874.373  ops/s
IntIntMapBenchmark.getExisting                            ROBIN_HOOD_FIBONACCI  100000  thrpt   10    4018.085 ±    472.994  ops/s
IntIntMapBenchmark.getExisting                            ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  626908.113 ±   3765.971  ops/s
IntIntMapBenchmark.getExisting                            ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    3847.244 ±    501.026  ops/s
IntIntMapBenchmark.getExisting                             ROBIN_HOOD_IDENTITY    1000  thrpt   10  919587.555 ±   8045.171  ops/s
IntIntMapBenchmark.getExisting                             ROBIN_HOOD_IDENTITY  100000  thrpt   10    4731.610 ±    321.512  ops/s
IntIntMapBenchmark.getExisting                   SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  556366.698 ±   7265.293  ops/s
IntIntMapBenchmark.getExisting                   SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3497.068 ±    237.647  ops/s
IntIntMapBenchmark.getExisting                           SWISS_TABLE_FIBONACCI    1000  thrpt   10  750017.826 ±   5495.279  ops/s
IntIntMapBenchmark.getExisting                           SWISS_TABLE_FIBONACCI  100000  thrpt   10    4301.758 ±    394.140  ops/s
IntIntMapBenchmark.getExisting                           SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  643671.650 ±   5816.064  ops/s
IntIntMapBenchmark.getExisting                           SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3846.624 ±    413.745  ops/s
IntIntMapBenchmark.getExisting                            SWISS_TABLE_IDENTITY    1000  thrpt   10  757278.894 ±   8425.986  ops/s
IntIntMapBenchmark.getExisting                            SWISS_TABLE_IDENTITY  100000  thrpt   10    4324.252 ±    255.302  ops/s
IntIntMapBenchmark.getExisting                                        HASH_MAP    1000  thrpt   10  442408.637 ±    828.168  ops/s
IntIntMapBenchmark.getExisting                                        HASH_MAP  100000  thrpt   10    2569.043 ±     45.470  ops/s
IntIntMapBenchmark.putAll                     LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  415826.257 ±   2157.164  ops/s
IntIntMapBenchmark.putAll                     LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2103.231 ±     31.151  ops/s
IntIntMapBenchmark.putAll                             LINEAR_PROBING_FIBONACCI    1000  thrpt   10  490613.761 ±   4526.779  ops/s
IntIntMapBenchmark.putAll                             LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2090.468 ±     96.034  ops/s
IntIntMapBenchmark.putAll                             LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  459854.798 ±   3280.548  ops/s
IntIntMapBenchmark.putAll                             LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2062.943 ±    107.539  ops/s
IntIntMapBenchmark.putAll                              LINEAR_PROBING_IDENTITY    1000  thrpt   10  542915.488 ±   6439.008  ops/s
IntIntMapBenchmark.putAll                              LINEAR_PROBING_IDENTITY  100000  thrpt   10    2517.153 ±     93.093  ops/s
IntIntMapBenchmark.putAll                         ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  296558.900 ±   2483.869  ops/s
IntIntMapBenchmark.putAll                         ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2460.517 ±     84.849  ops/s
IntIntMapBenchmark.putAll                                 ROBIN_HOOD_FIBONACCI    1000  thrpt   10  350544.476 ±   1600.927  ops/s
IntIntMapBenchmark.putAll                                 ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2525.467 ±     66.776  ops/s
IntIntMapBenchmark.putAll                                 ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  338238.049 ±   1008.165  ops/s
IntIntMapBenchmark.putAll                                 ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2504.261 ±     61.112  ops/s
IntIntMapBenchmark.putAll                                  ROBIN_HOOD_IDENTITY    1000  thrpt   10  366836.547 ±   3654.894  ops/s
IntIntMapBenchmark.putAll                                  ROBIN_HOOD_IDENTITY  100000  thrpt   10    2578.047 ±     87.141  ops/s
IntIntMapBenchmark.putAll                        SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  405852.379 ±   3933.624  ops/s
IntIntMapBenchmark.putAll                        SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2023.046 ±     36.962  ops/s
IntIntMapBenchmark.putAll                                SWISS_TABLE_FIBONACCI    1000  thrpt   10  466406.903 ±   4300.320  ops/s
IntIntMapBenchmark.putAll                                SWISS_TABLE_FIBONACCI  100000  thrpt   10    2076.031 ±     61.218  ops/s
IntIntMapBenchmark.putAll                                SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  457776.698 ±   3506.767  ops/s
IntIntMapBenchmark.putAll                                SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2028.063 ±     43.046  ops/s
IntIntMapBenchmark.putAll                                 SWISS_TABLE_IDENTITY    1000  thrpt   10  493397.801 ±  16696.325  ops/s
IntIntMapBenchmark.putAll                                 SWISS_TABLE_IDENTITY  100000  thrpt   10    1774.964 ±    106.569  ops/s
IntIntMapBenchmark.putAll                                             HASH_MAP    1000  thrpt   10  127721.021 ±    497.372  ops/s
IntIntMapBenchmark.putAll                                             HASH_MAP  100000  thrpt   10    1037.532 ±     15.192  ops/s
IntLongMapBenchmark.getExisting               LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  553766.334 ±   5989.451  ops/s
IntLongMapBenchmark.getExisting               LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3435.208 ±    233.810  ops/s
IntLongMapBenchmark.getExisting                       LINEAR_PROBING_FIBONACCI    1000  thrpt   10  746646.095 ±   5228.191  ops/s
IntLongMapBenchmark.getExisting                       LINEAR_PROBING_FIBONACCI  100000  thrpt   10    4182.404 ±    315.986  ops/s
IntLongMapBenchmark.getExisting                       LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  651820.851 ±   9859.110  ops/s
IntLongMapBenchmark.getExisting                       LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3719.660 ±    364.997  ops/s
IntLongMapBenchmark.getExisting                        LINEAR_PROBING_IDENTITY    1000  thrpt   10  830700.630 ±  14658.781  ops/s
IntLongMapBenchmark.getExisting                        LINEAR_PROBING_IDENTITY  100000  thrpt   10    4545.343 ±    364.531  ops/s
IntLongMapBenchmark.getExisting                   ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  480286.641 ±   2884.177  ops/s
IntLongMapBenchmark.getExisting                   ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    3211.512 ±    297.285  ops/s
IntLongMapBenchmark.getExisting                           ROBIN_HOOD_FIBONACCI    1000  thrpt   10  738106.998 ±   5398.518  ops/s
IntLongMapBenchmark.getExisting                           ROBIN_HOOD_FIBONACCI  100000  thrpt   10    3692.066 ±    206.595  ops/s
IntLongMapBenchmark.getExisting                           ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  607714.347 ±   5285.983  ops/s
IntLongMapBenchmark.getExisting                           ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    3515.829 ±    548.724  ops/s
IntLongMapBenchmark.getExisting                            ROBIN_HOOD_IDENTITY    1000  thrpt   10  851207.379 ±   9447.973  ops/s
IntLongMapBenchmark.getExisting                            ROBIN_HOOD_IDENTITY  100000  thrpt   10    4138.659 ±    239.493  ops/s
IntLongMapBenchmark.getExisting                  SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  545280.885 ±   6107.538  ops/s
IntLongMapBenchmark.getExisting                  SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3268.856 ±    334.979  ops/s
IntLongMapBenchmark.getExisting                          SWISS_TABLE_FIBONACCI    1000  thrpt   10  731916.434 ±   3556.526  ops/s
IntLongMapBenchmark.getExisting                          SWISS_TABLE_FIBONACCI  100000  thrpt   10    4165.110 ±    379.173  ops/s
IntLongMapBenchmark.getExisting                          SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  629153.904 ±   5926.400  ops/s
IntLongMapBenchmark.getExisting                          SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3936.726 ±    377.503  ops/s
IntLongMapBenchmark.getExisting                           SWISS_TABLE_IDENTITY    1000  thrpt   10  742887.868 ±   7055.576  ops/s
IntLongMapBenchmark.getExisting                           SWISS_TABLE_IDENTITY  100000  thrpt   10    4288.127 ±    257.284  ops/s
IntLongMapBenchmark.getExisting                                       HASH_MAP    1000  thrpt   10  302476.575 ± 232571.194  ops/s
IntLongMapBenchmark.getExisting                                       HASH_MAP  100000  thrpt   10    2493.431 ±     43.132  ops/s
IntLongMapBenchmark.putAll                    LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  362603.608 ±   1690.294  ops/s
IntLongMapBenchmark.putAll                    LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2114.743 ±     62.559  ops/s
IntLongMapBenchmark.putAll                            LINEAR_PROBING_FIBONACCI    1000  thrpt   10  442628.813 ±   2527.803  ops/s
IntLongMapBenchmark.putAll                            LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2181.473 ±     24.526  ops/s
IntLongMapBenchmark.putAll                            LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  399732.849 ±   1652.790  ops/s
IntLongMapBenchmark.putAll                            LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    2018.464 ±    109.618  ops/s
IntLongMapBenchmark.putAll                             LINEAR_PROBING_IDENTITY    1000  thrpt   10  482617.430 ±   3666.983  ops/s
IntLongMapBenchmark.putAll                             LINEAR_PROBING_IDENTITY  100000  thrpt   10    2565.457 ±    146.329  ops/s
IntLongMapBenchmark.putAll                        ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  272169.366 ±    277.761  ops/s
IntLongMapBenchmark.putAll                        ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2489.122 ±     46.900  ops/s
IntLongMapBenchmark.putAll                                ROBIN_HOOD_FIBONACCI    1000  thrpt   10  320947.998 ±   4353.275  ops/s
IntLongMapBenchmark.putAll                                ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2203.594 ±     76.983  ops/s
IntLongMapBenchmark.putAll                                ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  304312.233 ±    736.598  ops/s
IntLongMapBenchmark.putAll                                ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2250.502 ±    257.706  ops/s
IntLongMapBenchmark.putAll                                 ROBIN_HOOD_IDENTITY    1000  thrpt   10  334831.262 ±   1389.216  ops/s
IntLongMapBenchmark.putAll                                 ROBIN_HOOD_IDENTITY  100000  thrpt   10    2521.368 ±    311.173  ops/s
IntLongMapBenchmark.putAll                       SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  356305.922 ±   2134.682  ops/s
IntLongMapBenchmark.putAll                       SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1921.029 ±     36.915  ops/s
IntLongMapBenchmark.putAll                               SWISS_TABLE_FIBONACCI    1000  thrpt   10  437941.683 ±   4507.309  ops/s
IntLongMapBenchmark.putAll                               SWISS_TABLE_FIBONACCI  100000  thrpt   10    2165.508 ±     43.392  ops/s
IntLongMapBenchmark.putAll                               SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  387054.557 ±   3167.536  ops/s
IntLongMapBenchmark.putAll                               SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2178.190 ±     38.905  ops/s
IntLongMapBenchmark.putAll                                SWISS_TABLE_IDENTITY    1000  thrpt   10  463336.713 ±   5732.412  ops/s
IntLongMapBenchmark.putAll                                SWISS_TABLE_IDENTITY  100000  thrpt   10    2255.180 ±    118.044  ops/s
IntLongMapBenchmark.putAll                                            HASH_MAP    1000  thrpt   10  125376.715 ±   4173.946  ops/s
IntLongMapBenchmark.putAll                                            HASH_MAP  100000  thrpt   10    1100.460 ±      6.070  ops/s
IntObjectMapBenchmark.getExisting             LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  305411.151 ±    474.634  ops/s
IntObjectMapBenchmark.getExisting             LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1258.369 ±     13.665  ops/s
IntObjectMapBenchmark.getExisting                     LINEAR_PROBING_FIBONACCI    1000  thrpt   10  367422.351 ±   1170.160  ops/s
IntObjectMapBenchmark.getExisting                     LINEAR_PROBING_FIBONACCI  100000  thrpt   10    1295.848 ±     16.429  ops/s
IntObjectMapBenchmark.getExisting                     LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  358622.986 ±   2117.817  ops/s
IntObjectMapBenchmark.getExisting                     LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1278.994 ±     11.712  ops/s
IntObjectMapBenchmark.getExisting                      LINEAR_PROBING_IDENTITY    1000  thrpt   10  384557.330 ±   1665.732  ops/s
IntObjectMapBenchmark.getExisting                      LINEAR_PROBING_IDENTITY  100000  thrpt   10    1275.598 ±     10.478  ops/s
IntObjectMapBenchmark.getExisting                 ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  325523.957 ±    458.157  ops/s
IntObjectMapBenchmark.getExisting                 ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1253.493 ±      6.308  ops/s
IntObjectMapBenchmark.getExisting                         ROBIN_HOOD_FIBONACCI    1000  thrpt   10  385313.537 ±    760.232  ops/s
IntObjectMapBenchmark.getExisting                         ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2405.083 ±     30.805  ops/s
IntObjectMapBenchmark.getExisting                         ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  359087.915 ±    936.559  ops/s
IntObjectMapBenchmark.getExisting                         ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2304.846 ±     69.345  ops/s
IntObjectMapBenchmark.getExisting                          ROBIN_HOOD_IDENTITY    1000  thrpt   10  381288.827 ±   5127.991  ops/s
IntObjectMapBenchmark.getExisting                          ROBIN_HOOD_IDENTITY  100000  thrpt   10    3282.860 ±    481.641  ops/s
IntObjectMapBenchmark.getExisting                SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  304458.411 ±   1695.132  ops/s
IntObjectMapBenchmark.getExisting                SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1265.380 ±      8.824  ops/s
IntObjectMapBenchmark.getExisting                        SWISS_TABLE_FIBONACCI    1000  thrpt   10  321020.391 ±   1042.980  ops/s
IntObjectMapBenchmark.getExisting                        SWISS_TABLE_FIBONACCI  100000  thrpt   10    1287.458 ±     17.845  ops/s
IntObjectMapBenchmark.getExisting                        SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  304464.524 ±    782.152  ops/s
IntObjectMapBenchmark.getExisting                        SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    1110.291 ±      7.887  ops/s
IntObjectMapBenchmark.getExisting                         SWISS_TABLE_IDENTITY    1000  thrpt   10  362293.799 ±   2173.824  ops/s
IntObjectMapBenchmark.getExisting                         SWISS_TABLE_IDENTITY  100000  thrpt   10    1330.150 ±      2.591  ops/s
IntObjectMapBenchmark.getExisting                                     HASH_MAP    1000  thrpt   10  339965.654 ± 138227.625  ops/s
IntObjectMapBenchmark.getExisting                                     HASH_MAP  100000  thrpt   10    2274.306 ±     60.665  ops/s
IntObjectMapBenchmark.putAll                  LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  270108.232 ±    922.831  ops/s
IntObjectMapBenchmark.putAll                  LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    1485.226 ±     65.847  ops/s
IntObjectMapBenchmark.putAll                          LINEAR_PROBING_FIBONACCI    1000  thrpt   10  295355.774 ±   1466.604  ops/s
IntObjectMapBenchmark.putAll                          LINEAR_PROBING_FIBONACCI  100000  thrpt   10    1639.694 ±     14.055  ops/s
IntObjectMapBenchmark.putAll                          LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  285986.404 ±   1566.813  ops/s
IntObjectMapBenchmark.putAll                          LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1696.975 ±     27.617  ops/s
IntObjectMapBenchmark.putAll                           LINEAR_PROBING_IDENTITY    1000  thrpt   10  299285.206 ±   1775.209  ops/s
IntObjectMapBenchmark.putAll                           LINEAR_PROBING_IDENTITY  100000  thrpt   10    1550.726 ±     52.222  ops/s
IntObjectMapBenchmark.putAll                      ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  224211.578 ±   6871.272  ops/s
IntObjectMapBenchmark.putAll                      ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1764.293 ±    128.208  ops/s
IntObjectMapBenchmark.putAll                              ROBIN_HOOD_FIBONACCI    1000  thrpt   10  261988.203 ±   1813.274  ops/s
IntObjectMapBenchmark.putAll                              ROBIN_HOOD_FIBONACCI  100000  thrpt   10    1853.826 ±     29.823  ops/s
IntObjectMapBenchmark.putAll                              ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  256128.612 ±    367.624  ops/s
IntObjectMapBenchmark.putAll                              ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    1946.914 ±    123.541  ops/s
IntObjectMapBenchmark.putAll                               ROBIN_HOOD_IDENTITY    1000  thrpt   10  273704.898 ±   1327.217  ops/s
IntObjectMapBenchmark.putAll                               ROBIN_HOOD_IDENTITY  100000  thrpt   10    2133.305 ±    211.421  ops/s
IntObjectMapBenchmark.putAll                     SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  269001.406 ±   7277.014  ops/s
IntObjectMapBenchmark.putAll                     SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1780.125 ±     23.801  ops/s
IntObjectMapBenchmark.putAll                             SWISS_TABLE_FIBONACCI    1000  thrpt   10  283038.459 ±   1886.537  ops/s
IntObjectMapBenchmark.putAll                             SWISS_TABLE_FIBONACCI  100000  thrpt   10    1767.066 ±     41.941  ops/s
IntObjectMapBenchmark.putAll                             SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  283380.933 ±   1332.171  ops/s
IntObjectMapBenchmark.putAll                             SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    1663.912 ±     26.701  ops/s
IntObjectMapBenchmark.putAll                              SWISS_TABLE_IDENTITY    1000  thrpt   10  294020.736 ±   1001.254  ops/s
IntObjectMapBenchmark.putAll                              SWISS_TABLE_IDENTITY  100000  thrpt   10    1390.380 ±     36.965  ops/s
IntObjectMapBenchmark.putAll                                          HASH_MAP    1000  thrpt   10  129054.235 ±    555.549  ops/s
IntObjectMapBenchmark.putAll                                          HASH_MAP  100000  thrpt   10    1148.408 ±     26.822  ops/s
LongDoubleMapBenchmark.getExisting            LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  589471.079 ±  16496.394  ops/s
LongDoubleMapBenchmark.getExisting            LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3447.027 ±    354.900  ops/s
LongDoubleMapBenchmark.getExisting                    LINEAR_PROBING_FIBONACCI    1000  thrpt   10  725312.924 ±  17086.980  ops/s
LongDoubleMapBenchmark.getExisting                    LINEAR_PROBING_FIBONACCI  100000  thrpt   10    4139.856 ±    444.642  ops/s
LongDoubleMapBenchmark.getExisting                    LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  650547.537 ±   5027.532  ops/s
LongDoubleMapBenchmark.getExisting                    LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3731.039 ±    351.595  ops/s
LongDoubleMapBenchmark.getExisting                     LINEAR_PROBING_IDENTITY    1000  thrpt   10  771866.442 ±  19029.986  ops/s
LongDoubleMapBenchmark.getExisting                     LINEAR_PROBING_IDENTITY  100000  thrpt   10    4085.231 ±    335.793  ops/s
LongDoubleMapBenchmark.getExisting                ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  546984.872 ±   8745.880  ops/s
LongDoubleMapBenchmark.getExisting                ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    3140.385 ±    291.615  ops/s
LongDoubleMapBenchmark.getExisting                        ROBIN_HOOD_FIBONACCI    1000  thrpt   10  777748.539 ±   7134.253  ops/s
LongDoubleMapBenchmark.getExisting                        ROBIN_HOOD_FIBONACCI  100000  thrpt   10    3954.626 ±    334.345  ops/s
LongDoubleMapBenchmark.getExisting                        ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  613687.969 ±   6477.164  ops/s
LongDoubleMapBenchmark.getExisting                        ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    3572.792 ±    328.353  ops/s
LongDoubleMapBenchmark.getExisting                         ROBIN_HOOD_IDENTITY    1000  thrpt   10  783898.949 ±   2613.799  ops/s
LongDoubleMapBenchmark.getExisting                         ROBIN_HOOD_IDENTITY  100000  thrpt   10    4355.112 ±    391.143  ops/s
LongDoubleMapBenchmark.getExisting               SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  568739.252 ±   9519.956  ops/s
LongDoubleMapBenchmark.getExisting               SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3522.678 ±    251.892  ops/s
LongDoubleMapBenchmark.getExisting                       SWISS_TABLE_FIBONACCI    1000  thrpt   10  707639.049 ±  14407.397  ops/s
LongDoubleMapBenchmark.getExisting                       SWISS_TABLE_FIBONACCI  100000  thrpt   10    3950.393 ±    260.232  ops/s
LongDoubleMapBenchmark.getExisting                       SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  629963.781 ±   5052.489  ops/s
LongDoubleMapBenchmark.getExisting                       SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3821.771 ±    264.895  ops/s
LongDoubleMapBenchmark.getExisting                        SWISS_TABLE_IDENTITY    1000  thrpt   10  736558.875 ±   6024.719  ops/s
LongDoubleMapBenchmark.getExisting                        SWISS_TABLE_IDENTITY  100000  thrpt   10    4333.344 ±    296.360  ops/s
LongDoubleMapBenchmark.getExisting                                    HASH_MAP    1000  thrpt   10   82461.434 ±   5369.580  ops/s
LongDoubleMapBenchmark.getExisting                                    HASH_MAP  100000  thrpt   10    1653.444 ±     83.209  ops/s
LongDoubleMapBenchmark.putAll                 LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  393535.016 ±   3016.617  ops/s
LongDoubleMapBenchmark.putAll                 LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3142.928 ±     43.099  ops/s
LongDoubleMapBenchmark.putAll                         LINEAR_PROBING_FIBONACCI    1000  thrpt   10  434917.188 ±   2469.602  ops/s
LongDoubleMapBenchmark.putAll                         LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2980.625 ±    157.301  ops/s
LongDoubleMapBenchmark.putAll                         LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  401339.320 ±   2130.861  ops/s
LongDoubleMapBenchmark.putAll                         LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3149.853 ±     34.687  ops/s
LongDoubleMapBenchmark.putAll                          LINEAR_PROBING_IDENTITY    1000  thrpt   10  464420.649 ±   2061.396  ops/s
LongDoubleMapBenchmark.putAll                          LINEAR_PROBING_IDENTITY  100000  thrpt   10    3262.791 ±     26.948  ops/s
LongDoubleMapBenchmark.putAll                     ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  293269.757 ±    883.277  ops/s
LongDoubleMapBenchmark.putAll                     ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2356.465 ±     40.927  ops/s
LongDoubleMapBenchmark.putAll                             ROBIN_HOOD_FIBONACCI    1000  thrpt   10  316619.643 ±   2550.691  ops/s
LongDoubleMapBenchmark.putAll                             ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2272.678 ±     93.742  ops/s
LongDoubleMapBenchmark.putAll                             ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  300474.249 ±   4122.760  ops/s
LongDoubleMapBenchmark.putAll                             ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2128.370 ±     82.847  ops/s
LongDoubleMapBenchmark.putAll                              ROBIN_HOOD_IDENTITY    1000  thrpt   10  325840.853 ±   1448.444  ops/s
LongDoubleMapBenchmark.putAll                              ROBIN_HOOD_IDENTITY  100000  thrpt   10    2269.037 ±     80.178  ops/s
LongDoubleMapBenchmark.putAll                    SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  377632.698 ±   2462.645  ops/s
LongDoubleMapBenchmark.putAll                    SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2937.402 ±     55.715  ops/s
LongDoubleMapBenchmark.putAll                            SWISS_TABLE_FIBONACCI    1000  thrpt   10  438182.901 ±   3148.697  ops/s
LongDoubleMapBenchmark.putAll                            SWISS_TABLE_FIBONACCI  100000  thrpt   10    2965.894 ±    176.224  ops/s
LongDoubleMapBenchmark.putAll                            SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  403020.520 ±   4793.807  ops/s
LongDoubleMapBenchmark.putAll                            SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3225.219 ±     62.380  ops/s
LongDoubleMapBenchmark.putAll                             SWISS_TABLE_IDENTITY    1000  thrpt   10  455549.380 ±   5426.437  ops/s
LongDoubleMapBenchmark.putAll                             SWISS_TABLE_IDENTITY  100000  thrpt   10    3275.424 ±     47.675  ops/s
LongDoubleMapBenchmark.putAll                                         HASH_MAP    1000  thrpt   10  112079.519 ±   3051.328  ops/s
LongDoubleMapBenchmark.putAll                                         HASH_MAP  100000  thrpt   10     825.233 ±     23.088  ops/s
LongIntMapBenchmark.getExisting               LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  586096.028 ±   6994.129  ops/s
LongIntMapBenchmark.getExisting               LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3454.189 ±    354.682  ops/s
LongIntMapBenchmark.getExisting                       LINEAR_PROBING_FIBONACCI    1000  thrpt   10  756114.191 ±   5720.150  ops/s
LongIntMapBenchmark.getExisting                       LINEAR_PROBING_FIBONACCI  100000  thrpt   10    4126.416 ±    372.533  ops/s
LongIntMapBenchmark.getExisting                       LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  648688.278 ±   3897.188  ops/s
LongIntMapBenchmark.getExisting                       LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3815.950 ±    282.612  ops/s
LongIntMapBenchmark.getExisting                        LINEAR_PROBING_IDENTITY    1000  thrpt   10  824155.128 ±   6596.749  ops/s
LongIntMapBenchmark.getExisting                        LINEAR_PROBING_IDENTITY  100000  thrpt   10    4283.564 ±    337.854  ops/s
LongIntMapBenchmark.getExisting                   ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  541583.768 ±   2677.385  ops/s
LongIntMapBenchmark.getExisting                   ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2842.248 ±    260.063  ops/s
LongIntMapBenchmark.getExisting                           ROBIN_HOOD_FIBONACCI    1000  thrpt   10  755508.103 ±   3262.187  ops/s
LongIntMapBenchmark.getExisting                           ROBIN_HOOD_FIBONACCI  100000  thrpt   10    3722.708 ±    357.036  ops/s
LongIntMapBenchmark.getExisting                           ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  603040.779 ±   2487.898  ops/s
LongIntMapBenchmark.getExisting                           ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    3328.974 ±    371.170  ops/s
LongIntMapBenchmark.getExisting                            ROBIN_HOOD_IDENTITY    1000  thrpt   10  839783.427 ±   7979.172  ops/s
LongIntMapBenchmark.getExisting                            ROBIN_HOOD_IDENTITY  100000  thrpt   10    4048.375 ±    433.138  ops/s
LongIntMapBenchmark.getExisting                  SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  565167.021 ±  10733.900  ops/s
LongIntMapBenchmark.getExisting                  SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3495.592 ±    218.746  ops/s
LongIntMapBenchmark.getExisting                          SWISS_TABLE_FIBONACCI    1000  thrpt   10  751946.862 ±   9758.860  ops/s
LongIntMapBenchmark.getExisting                          SWISS_TABLE_FIBONACCI  100000  thrpt   10    4105.089 ±    333.676  ops/s
LongIntMapBenchmark.getExisting                          SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  635908.423 ±   3729.857  ops/s
LongIntMapBenchmark.getExisting                          SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3746.434 ±    254.186  ops/s
LongIntMapBenchmark.getExisting                           SWISS_TABLE_IDENTITY    1000  thrpt   10  804213.310 ±   8043.716  ops/s
LongIntMapBenchmark.getExisting                           SWISS_TABLE_IDENTITY  100000  thrpt   10    4115.402 ±    391.243  ops/s
LongIntMapBenchmark.getExisting                                       HASH_MAP    1000  thrpt   10  102020.085 ±   3389.025  ops/s
LongIntMapBenchmark.getExisting                                       HASH_MAP  100000  thrpt   10    2029.058 ±     45.450  ops/s
LongIntMapBenchmark.putAll                    LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  387458.144 ±   1730.713  ops/s
LongIntMapBenchmark.putAll                    LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3288.490 ±     53.603  ops/s
LongIntMapBenchmark.putAll                            LINEAR_PROBING_FIBONACCI    1000  thrpt   10  448928.447 ±   1765.841  ops/s
LongIntMapBenchmark.putAll                            LINEAR_PROBING_FIBONACCI  100000  thrpt   10    3171.082 ±    252.112  ops/s
LongIntMapBenchmark.putAll                            LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  410101.090 ±   2905.269  ops/s
LongIntMapBenchmark.putAll                            LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3448.178 ±     57.199  ops/s
LongIntMapBenchmark.putAll                             LINEAR_PROBING_IDENTITY    1000  thrpt   10  475956.334 ±   1808.063  ops/s
LongIntMapBenchmark.putAll                             LINEAR_PROBING_IDENTITY  100000  thrpt   10    3436.223 ±     46.022  ops/s
LongIntMapBenchmark.putAll                        ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  294181.538 ±    309.266  ops/s
LongIntMapBenchmark.putAll                        ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2056.715 ±     76.034  ops/s
LongIntMapBenchmark.putAll                                ROBIN_HOOD_FIBONACCI    1000  thrpt   10  329512.257 ±   1207.861  ops/s
LongIntMapBenchmark.putAll                                ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2388.869 ±    126.301  ops/s
LongIntMapBenchmark.putAll                                ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  305543.442 ±   1105.662  ops/s
LongIntMapBenchmark.putAll                                ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2387.581 ±     69.782  ops/s
LongIntMapBenchmark.putAll                                 ROBIN_HOOD_IDENTITY    1000  thrpt   10  338886.684 ±   1582.555  ops/s
LongIntMapBenchmark.putAll                                 ROBIN_HOOD_IDENTITY  100000  thrpt   10    2386.811 ±     75.893  ops/s
LongIntMapBenchmark.putAll                       SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  371055.023 ±   1933.045  ops/s
LongIntMapBenchmark.putAll                       SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3097.013 ±     64.392  ops/s
LongIntMapBenchmark.putAll                               SWISS_TABLE_FIBONACCI    1000  thrpt   10  442251.173 ±   1514.565  ops/s
LongIntMapBenchmark.putAll                               SWISS_TABLE_FIBONACCI  100000  thrpt   10    2946.178 ±    301.902  ops/s
LongIntMapBenchmark.putAll                               SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  395567.097 ±   1358.150  ops/s
LongIntMapBenchmark.putAll                               SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3367.833 ±     72.128  ops/s
LongIntMapBenchmark.putAll                                SWISS_TABLE_IDENTITY    1000  thrpt   10  478931.501 ±   2134.933  ops/s
LongIntMapBenchmark.putAll                                SWISS_TABLE_IDENTITY  100000  thrpt   10    3620.274 ±     36.946  ops/s
LongIntMapBenchmark.putAll                                            HASH_MAP    1000  thrpt   10  108520.110 ±    956.736  ops/s
LongIntMapBenchmark.putAll                                            HASH_MAP  100000  thrpt   10     839.629 ±      4.458  ops/s
LongLongMapBenchmark.getExisting              LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  631001.815 ±   9089.405  ops/s
LongLongMapBenchmark.getExisting              LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    3554.974 ±    319.755  ops/s
LongLongMapBenchmark.getExisting                      LINEAR_PROBING_FIBONACCI    1000  thrpt   10  804801.830 ±   9148.263  ops/s
LongLongMapBenchmark.getExisting                      LINEAR_PROBING_FIBONACCI  100000  thrpt   10    4163.948 ±    319.951  ops/s
LongLongMapBenchmark.getExisting                      LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  682486.659 ±   5330.866  ops/s
LongLongMapBenchmark.getExisting                      LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3980.079 ±    456.218  ops/s
LongLongMapBenchmark.getExisting                       LINEAR_PROBING_IDENTITY    1000  thrpt   10  827761.303 ±   9280.506  ops/s
LongLongMapBenchmark.getExisting                       LINEAR_PROBING_IDENTITY  100000  thrpt   10    4341.644 ±    266.492  ops/s
LongLongMapBenchmark.getExisting                  ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  579290.747 ±   3576.999  ops/s
LongLongMapBenchmark.getExisting                  ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2996.586 ±    261.160  ops/s
LongLongMapBenchmark.getExisting                          ROBIN_HOOD_FIBONACCI    1000  thrpt   10  783570.450 ±   3048.026  ops/s
LongLongMapBenchmark.getExisting                          ROBIN_HOOD_FIBONACCI  100000  thrpt   10    3725.741 ±    618.138  ops/s
LongLongMapBenchmark.getExisting                          ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  648302.363 ±   5342.098  ops/s
LongLongMapBenchmark.getExisting                          ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    3861.228 ±    484.917  ops/s
LongLongMapBenchmark.getExisting                           ROBIN_HOOD_IDENTITY    1000  thrpt   10  941138.802 ±   9074.680  ops/s
LongLongMapBenchmark.getExisting                           ROBIN_HOOD_IDENTITY  100000  thrpt   10    4451.196 ±    263.287  ops/s
LongLongMapBenchmark.getExisting                 SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  608591.767 ±   8676.550  ops/s
LongLongMapBenchmark.getExisting                 SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    3686.432 ±    168.127  ops/s
LongLongMapBenchmark.getExisting                         SWISS_TABLE_FIBONACCI    1000  thrpt   10  786957.021 ±   6054.491  ops/s
LongLongMapBenchmark.getExisting                         SWISS_TABLE_FIBONACCI  100000  thrpt   10    4416.025 ±    300.895  ops/s
LongLongMapBenchmark.getExisting                         SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  672098.641 ±   6831.733  ops/s
LongLongMapBenchmark.getExisting                         SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    4077.850 ±    305.009  ops/s
LongLongMapBenchmark.getExisting                          SWISS_TABLE_IDENTITY    1000  thrpt   10  822880.115 ±   9247.658  ops/s
LongLongMapBenchmark.getExisting                          SWISS_TABLE_IDENTITY  100000  thrpt   10    4515.516 ±    297.759  ops/s
LongLongMapBenchmark.getExisting                                      HASH_MAP    1000  thrpt   10  419040.379 ±  14324.860  ops/s
LongLongMapBenchmark.getExisting                                      HASH_MAP  100000  thrpt   10    1982.552 ±     50.340  ops/s
LongLongMapBenchmark.putAll                   LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  388390.379 ±   3821.779  ops/s
LongLongMapBenchmark.putAll                   LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2688.286 ±    145.354  ops/s
LongLongMapBenchmark.putAll                           LINEAR_PROBING_FIBONACCI    1000  thrpt   10  439498.051 ±   4128.417  ops/s
LongLongMapBenchmark.putAll                           LINEAR_PROBING_FIBONACCI  100000  thrpt   10    3289.920 ±     26.070  ops/s
LongLongMapBenchmark.putAll                           LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  405297.048 ±   1838.434  ops/s
LongLongMapBenchmark.putAll                           LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    3234.210 ±     27.733  ops/s
LongLongMapBenchmark.putAll                            LINEAR_PROBING_IDENTITY    1000  thrpt   10  468247.785 ±   1652.496  ops/s
LongLongMapBenchmark.putAll                            LINEAR_PROBING_IDENTITY  100000  thrpt   10    3283.075 ±     24.030  ops/s
LongLongMapBenchmark.putAll                       ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  297239.957 ±    548.062  ops/s
LongLongMapBenchmark.putAll                       ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1973.371 ±     72.743  ops/s
LongLongMapBenchmark.putAll                               ROBIN_HOOD_FIBONACCI    1000  thrpt   10  316789.548 ±   2396.173  ops/s
LongLongMapBenchmark.putAll                               ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2311.494 ±     74.808  ops/s
LongLongMapBenchmark.putAll                               ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  302985.263 ±   1237.692  ops/s
LongLongMapBenchmark.putAll                               ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2134.981 ±     86.856  ops/s
LongLongMapBenchmark.putAll                                ROBIN_HOOD_IDENTITY    1000  thrpt   10  325832.846 ±    934.669  ops/s
LongLongMapBenchmark.putAll                                ROBIN_HOOD_IDENTITY  100000  thrpt   10    2252.577 ±     81.913  ops/s
LongLongMapBenchmark.putAll                      SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  376707.535 ±   2215.836  ops/s
LongLongMapBenchmark.putAll                      SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    2954.961 ±     32.338  ops/s
LongLongMapBenchmark.putAll                              SWISS_TABLE_FIBONACCI    1000  thrpt   10  440634.159 ±   2164.614  ops/s
LongLongMapBenchmark.putAll                              SWISS_TABLE_FIBONACCI  100000  thrpt   10    2844.286 ±    175.825  ops/s
LongLongMapBenchmark.putAll                              SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  401241.169 ±   2143.167  ops/s
LongLongMapBenchmark.putAll                              SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    3122.572 ±     42.947  ops/s
LongLongMapBenchmark.putAll                               SWISS_TABLE_IDENTITY    1000  thrpt   10  452118.069 ±   3072.084  ops/s
LongLongMapBenchmark.putAll                               SWISS_TABLE_IDENTITY  100000  thrpt   10    3335.915 ±     68.983  ops/s
LongLongMapBenchmark.putAll                                           HASH_MAP    1000  thrpt   10  108895.953 ±   1900.626  ops/s
LongLongMapBenchmark.putAll                                           HASH_MAP  100000  thrpt   10     811.002 ±     20.925  ops/s
LongLongRangeMapBenchmark.containsExisting                      RANGE_TREE_MAP    1000  thrpt   10   78427.919 ±    491.093  ops/s
LongLongRangeMapBenchmark.containsExisting                      RANGE_TREE_MAP  100000  thrpt   10     196.342 ±      0.824  ops/s
LongLongRangeMapBenchmark.containsExisting                  RANGE_KEY_TREE_MAP    1000  thrpt   10   47413.182 ±   1001.582  ops/s
LongLongRangeMapBenchmark.containsExisting                  RANGE_KEY_TREE_MAP  100000  thrpt   10     174.335 ±      2.208  ops/s
LongLongRangeMapBenchmark.getExisting                           RANGE_TREE_MAP    1000  thrpt   10   73036.645 ±   8178.887  ops/s
LongLongRangeMapBenchmark.getExisting                           RANGE_TREE_MAP  100000  thrpt   10     198.942 ±      1.653  ops/s
LongLongRangeMapBenchmark.getExisting                       RANGE_KEY_TREE_MAP    1000  thrpt   10   46534.275 ±    443.261  ops/s
LongLongRangeMapBenchmark.getExisting                       RANGE_KEY_TREE_MAP  100000  thrpt   10     171.500 ±      0.704  ops/s
LongLongRangeMapBenchmark.getMissing                            RANGE_TREE_MAP    1000  thrpt   10   72968.355 ±   7321.273  ops/s
LongLongRangeMapBenchmark.getMissing                            RANGE_TREE_MAP  100000  thrpt   10     189.977 ±      1.137  ops/s
LongLongRangeMapBenchmark.getMissing                        RANGE_KEY_TREE_MAP    1000  thrpt   10   46297.507 ±   1740.819  ops/s
LongLongRangeMapBenchmark.getMissing                        RANGE_KEY_TREE_MAP  100000  thrpt   10     174.914 ±      0.603  ops/s
LongLongRangeMapBenchmark.putAll                                RANGE_TREE_MAP    1000  thrpt   10   12179.667 ±   1399.929  ops/s
LongLongRangeMapBenchmark.putAll                                RANGE_TREE_MAP  100000  thrpt   10      54.408 ±      0.424  ops/s
LongLongRangeMapBenchmark.putAll                            RANGE_KEY_TREE_MAP    1000  thrpt   10    8646.344 ±     24.266  ops/s
LongLongRangeMapBenchmark.putAll                            RANGE_KEY_TREE_MAP  100000  thrpt   10      49.208 ±      0.568  ops/s
LongLongRangeMapBenchmark.putCoalescingAll                      RANGE_TREE_MAP    1000  thrpt   10    6870.186 ±    124.254  ops/s
LongLongRangeMapBenchmark.putCoalescingAll                      RANGE_TREE_MAP  100000  thrpt   10      36.611 ±      0.551  ops/s
LongLongRangeMapBenchmark.putCoalescingAll                  RANGE_KEY_TREE_MAP    1000  thrpt   10    6234.923 ±     23.883  ops/s
LongLongRangeMapBenchmark.putCoalescingAll                  RANGE_KEY_TREE_MAP  100000  thrpt   10      30.138 ±      0.459  ops/s
LongLongRangeMapBenchmark.removeAll                             RANGE_TREE_MAP    1000  thrpt   10   29771.185 ±    528.142  ops/s
LongLongRangeMapBenchmark.removeAll                             RANGE_TREE_MAP  100000  thrpt   10     188.203 ±      1.866  ops/s
LongLongRangeMapBenchmark.removeAll                         RANGE_KEY_TREE_MAP    1000  thrpt   10   22841.280 ±   4873.972  ops/s
LongLongRangeMapBenchmark.removeAll                         RANGE_KEY_TREE_MAP  100000  thrpt   10     161.910 ±      1.263  ops/s
LongObjectMapBenchmark.getExisting            LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  339519.523 ±    596.438  ops/s
LongObjectMapBenchmark.getExisting            LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2020.633 ±     46.448  ops/s
LongObjectMapBenchmark.getExisting                    LINEAR_PROBING_FIBONACCI    1000  thrpt   10  356187.913 ±   1730.479  ops/s
LongObjectMapBenchmark.getExisting                    LINEAR_PROBING_FIBONACCI  100000  thrpt   10    1829.032 ±     25.848  ops/s
LongObjectMapBenchmark.getExisting                    LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  325012.182 ±   1165.913  ops/s
LongObjectMapBenchmark.getExisting                    LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1862.966 ±     27.628  ops/s
LongObjectMapBenchmark.getExisting                     LINEAR_PROBING_IDENTITY    1000  thrpt   10  382807.476 ±   2324.367  ops/s
LongObjectMapBenchmark.getExisting                     LINEAR_PROBING_IDENTITY  100000  thrpt   10    1884.024 ±     14.082  ops/s
LongObjectMapBenchmark.getExisting                ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  328806.151 ±    382.796  ops/s
LongObjectMapBenchmark.getExisting                ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    2032.781 ±     80.074  ops/s
LongObjectMapBenchmark.getExisting                        ROBIN_HOOD_FIBONACCI    1000  thrpt   10  388683.434 ±   3475.333  ops/s
LongObjectMapBenchmark.getExisting                        ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2930.956 ±    126.558  ops/s
LongObjectMapBenchmark.getExisting                        ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  353989.974 ±    493.778  ops/s
LongObjectMapBenchmark.getExisting                        ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2817.437 ±    168.584  ops/s
LongObjectMapBenchmark.getExisting                         ROBIN_HOOD_IDENTITY    1000  thrpt   10  386837.419 ±   1146.827  ops/s
LongObjectMapBenchmark.getExisting                         ROBIN_HOOD_IDENTITY  100000  thrpt   10    3430.519 ±    142.077  ops/s
LongObjectMapBenchmark.getExisting               SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  317805.480 ±    871.871  ops/s
LongObjectMapBenchmark.getExisting               SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1842.072 ±     35.870  ops/s
LongObjectMapBenchmark.getExisting                       SWISS_TABLE_FIBONACCI    1000  thrpt   10  351204.140 ±   1563.651  ops/s
LongObjectMapBenchmark.getExisting                       SWISS_TABLE_FIBONACCI  100000  thrpt   10    1903.022 ±     17.061  ops/s
LongObjectMapBenchmark.getExisting                       SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  335625.854 ±   1674.737  ops/s
LongObjectMapBenchmark.getExisting                       SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    2075.547 ±     45.822  ops/s
LongObjectMapBenchmark.getExisting                        SWISS_TABLE_IDENTITY    1000  thrpt   10  375915.053 ±    966.713  ops/s
LongObjectMapBenchmark.getExisting                        SWISS_TABLE_IDENTITY  100000  thrpt   10    1980.078 ±     13.441  ops/s
LongObjectMapBenchmark.getExisting                                    HASH_MAP    1000  thrpt   10   80249.799 ±   1505.932  ops/s
LongObjectMapBenchmark.getExisting                                    HASH_MAP  100000  thrpt   10    2011.531 ±     75.048  ops/s
LongObjectMapBenchmark.putAll                 LINEAR_PROBING_MURMUR3_FINALIZER    1000  thrpt   10  263510.724 ±    819.068  ops/s
LongObjectMapBenchmark.putAll                 LINEAR_PROBING_MURMUR3_FINALIZER  100000  thrpt   10    2067.766 ±     93.998  ops/s
LongObjectMapBenchmark.putAll                         LINEAR_PROBING_FIBONACCI    1000  thrpt   10  283992.157 ±   1709.818  ops/s
LongObjectMapBenchmark.putAll                         LINEAR_PROBING_FIBONACCI  100000  thrpt   10    2043.927 ±     62.722  ops/s
LongObjectMapBenchmark.putAll                         LINEAR_PROBING_XOR_SHIFT    1000  thrpt   10  273363.095 ±    939.345  ops/s
LongObjectMapBenchmark.putAll                         LINEAR_PROBING_XOR_SHIFT  100000  thrpt   10    1988.891 ±     83.012  ops/s
LongObjectMapBenchmark.putAll                          LINEAR_PROBING_IDENTITY    1000  thrpt   10  280154.801 ±    416.751  ops/s
LongObjectMapBenchmark.putAll                          LINEAR_PROBING_IDENTITY  100000  thrpt   10    2150.339 ±     28.182  ops/s
LongObjectMapBenchmark.putAll                     ROBIN_HOOD_MURMUR3_FINALIZER    1000  thrpt   10  226598.753 ±   4722.784  ops/s
LongObjectMapBenchmark.putAll                     ROBIN_HOOD_MURMUR3_FINALIZER  100000  thrpt   10    1691.316 ±     93.116  ops/s
LongObjectMapBenchmark.putAll                             ROBIN_HOOD_FIBONACCI    1000  thrpt   10  252145.709 ±    509.460  ops/s
LongObjectMapBenchmark.putAll                             ROBIN_HOOD_FIBONACCI  100000  thrpt   10    2022.162 ±     66.817  ops/s
LongObjectMapBenchmark.putAll                             ROBIN_HOOD_XOR_SHIFT    1000  thrpt   10  232663.623 ±   9436.238  ops/s
LongObjectMapBenchmark.putAll                             ROBIN_HOOD_XOR_SHIFT  100000  thrpt   10    2034.550 ±     40.839  ops/s
LongObjectMapBenchmark.putAll                              ROBIN_HOOD_IDENTITY    1000  thrpt   10  250049.748 ±  13906.895  ops/s
LongObjectMapBenchmark.putAll                              ROBIN_HOOD_IDENTITY  100000  thrpt   10    2013.800 ±    102.151  ops/s
LongObjectMapBenchmark.putAll                    SWISS_TABLE_MURMUR3_FINALIZER    1000  thrpt   10  260098.242 ±   5883.687  ops/s
LongObjectMapBenchmark.putAll                    SWISS_TABLE_MURMUR3_FINALIZER  100000  thrpt   10    1775.020 ±    615.118  ops/s
LongObjectMapBenchmark.putAll                            SWISS_TABLE_FIBONACCI    1000  thrpt   10  275192.377 ±   2561.544  ops/s
LongObjectMapBenchmark.putAll                            SWISS_TABLE_FIBONACCI  100000  thrpt   10    2006.836 ±    293.810  ops/s
LongObjectMapBenchmark.putAll                            SWISS_TABLE_XOR_SHIFT    1000  thrpt   10  260949.762 ±   1400.012  ops/s
LongObjectMapBenchmark.putAll                            SWISS_TABLE_XOR_SHIFT  100000  thrpt   10    1850.401 ±    336.111  ops/s
LongObjectMapBenchmark.putAll                             SWISS_TABLE_IDENTITY    1000  thrpt   10  282837.550 ±   2150.028  ops/s
LongObjectMapBenchmark.putAll                             SWISS_TABLE_IDENTITY  100000  thrpt   10    2157.400 ±     24.148  ops/s
LongObjectMapBenchmark.putAll                                         HASH_MAP    1000  thrpt   10  119732.217 ±   2326.293  ops/s
LongObjectMapBenchmark.putAll                                         HASH_MAP  100000  thrpt   10     873.379 ±      4.590  ops/s
LongObjectRangeMapBenchmark.containsExisting                               N/A    1000  thrpt   10   75016.046 ±   2208.106  ops/s
LongObjectRangeMapBenchmark.containsExisting                               N/A  100000  thrpt   10     199.111 ±      1.185  ops/s
LongObjectRangeMapBenchmark.getExisting                                    N/A    1000  thrpt   10   66061.426 ±    938.519  ops/s
LongObjectRangeMapBenchmark.getExisting                                    N/A  100000  thrpt   10     194.136 ±      0.566  ops/s
LongObjectRangeMapBenchmark.getMissing                                     N/A    1000  thrpt   10   72669.481 ±   7456.472  ops/s
LongObjectRangeMapBenchmark.getMissing                                     N/A  100000  thrpt   10     192.890 ±      1.518  ops/s
LongObjectRangeMapBenchmark.putAll                                         N/A    1000  thrpt   10   11112.158 ±     82.912  ops/s
LongObjectRangeMapBenchmark.putAll                                         N/A  100000  thrpt   10      58.272 ±      0.374  ops/s
LongObjectRangeMapBenchmark.putCoalescingAll                               N/A    1000  thrpt   10    6727.177 ±     83.532  ops/s
LongObjectRangeMapBenchmark.putCoalescingAll                               N/A  100000  thrpt   10      37.796 ±      1.729  ops/s
LongObjectRangeMapBenchmark.removeAll                                      N/A    1000  thrpt   10   33544.944 ±    773.500  ops/s
LongObjectRangeMapBenchmark.removeAll                                      N/A  100000  thrpt   10     190.007 ±      2.147  ops/s
DoubleDoubleMapBenchmark.churn                LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      19.300 ±      0.450  ns/op
DoubleDoubleMapBenchmark.churn                LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      20.083 ±      0.413  ns/op
DoubleDoubleMapBenchmark.churn                    ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      26.211 ±      0.237  ns/op
DoubleDoubleMapBenchmark.churn                    ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      22.454 ±      0.410  ns/op
DoubleDoubleMapBenchmark.churn                   SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      16.494 ±      0.485  ns/op
DoubleDoubleMapBenchmark.churn                   SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      17.620 ±      0.427  ns/op
DoubleDoubleMapBenchmark.churn                                        HASH_MAP    1000   avgt   10      19.115 ±      0.086  ns/op
DoubleDoubleMapBenchmark.churn                                        HASH_MAP  100000   avgt   10      26.658 ±      1.864  ns/op
DoubleDoubleMapBenchmark.containsKey          LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.955 ±      0.083  ns/op
DoubleDoubleMapBenchmark.containsKey          LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       5.986 ±      0.090  ns/op
DoubleDoubleMapBenchmark.containsKey              ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       7.867 ±      0.228  ns/op
DoubleDoubleMapBenchmark.containsKey              ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       6.898 ±      0.105  ns/op
DoubleDoubleMapBenchmark.containsKey             SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.151 ±      0.347  ns/op
DoubleDoubleMapBenchmark.containsKey             SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.755 ±      0.135  ns/op
DoubleDoubleMapBenchmark.containsKey                                  HASH_MAP    1000   avgt   10       4.200 ±      0.290  ns/op
DoubleDoubleMapBenchmark.containsKey                                  HASH_MAP  100000   avgt   10       6.015 ±      0.012  ns/op
DoubleDoubleMapBenchmark.get                  LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.627 ±      0.053  ns/op
DoubleDoubleMapBenchmark.get                  LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.427 ±      0.091  ns/op
DoubleDoubleMapBenchmark.get                      ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.159 ±      0.054  ns/op
DoubleDoubleMapBenchmark.get                      ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.399 ±      0.034  ns/op
DoubleDoubleMapBenchmark.get                     SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.346 ±      0.051  ns/op
DoubleDoubleMapBenchmark.get                     SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       6.006 ±      0.136  ns/op
DoubleDoubleMapBenchmark.get                                          HASH_MAP    1000   avgt   10       4.154 ±      0.232  ns/op
DoubleDoubleMapBenchmark.get                                          HASH_MAP  100000   avgt   10       6.561 ±      0.063  ns/op
DoubleDoubleMapBenchmark.getDependent         LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       9.859 ±      0.115  ns/op
DoubleDoubleMapBenchmark.getDependent         LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      13.681 ±      0.752  ns/op
DoubleDoubleMapBenchmark.getDependent             ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      11.601 ±      0.046  ns/op
DoubleDoubleMapBenchmark.getDependent             ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      13.399 ±      0.173  ns/op
DoubleDoubleMapBenchmark.getDependent            SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       9.583 ±      1.362  ns/op
DoubleDoubleMapBenchmark.getDependent            SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      11.995 ±      0.076  ns/op
DoubleDoubleMapBenchmark.getDependent                                 HASH_MAP    1000   avgt   10       8.729 ±      0.036  ns/op
DoubleDoubleMapBenchmark.getDependent                                 HASH_MAP  100000   avgt   10      17.900 ±      0.335  ns/op
DoubleDoubleMapBenchmark.getMissing           LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       7.546 ±      0.495  ns/op
DoubleDoubleMapBenchmark.getMissing           LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.209 ±      0.597  ns/op
DoubleDoubleMapBenchmark.getMissing               ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       9.323 ±      0.257  ns/op
DoubleDoubleMapBenchmark.getMissing               ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.728 ±      0.197  ns/op
DoubleDoubleMapBenchmark.getMissing              SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       5.689 ±      0.746  ns/op
DoubleDoubleMapBenchmark.getMissing              SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       4.118 ±      0.647  ns/op
DoubleDoubleMapBenchmark.getMissing                                   HASH_MAP    1000   avgt   10       3.902 ±      0.121  ns/op
DoubleDoubleMapBenchmark.getMissing                                   HASH_MAP  100000   avgt   10       5.826 ±      1.041  ns/op
DoubleIntMapBenchmark.churn                   LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      20.281 ±      0.475  ns/op
DoubleIntMapBenchmark.churn                   LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      20.118 ±      0.642  ns/op
DoubleIntMapBenchmark.churn                       ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      27.219 ±      0.180  ns/op
DoubleIntMapBenchmark.churn                       ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      22.769 ±      0.540  ns/op
DoubleIntMapBenchmark.churn                      SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      16.564 ±      0.292  ns/op
DoubleIntMapBenchmark.churn                      SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      17.225 ±      0.315  ns/op
DoubleIntMapBenchmark.churn                                           HASH_MAP    1000   avgt   10      20.075 ±      0.195  ns/op
DoubleIntMapBenchmark.churn                                           HASH_MAP  100000   avgt   10      26.494 ±      1.218  ns/op
DoubleIntMapBenchmark.containsKey             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.854 ±      0.065  ns/op
DoubleIntMapBenchmark.containsKey             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.040 ±      0.236  ns/op
DoubleIntMapBenchmark.containsKey                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       7.794 ±      0.213  ns/op
DoubleIntMapBenchmark.containsKey                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       6.820 ±      0.089  ns/op
DoubleIntMapBenchmark.containsKey                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.193 ±      0.258  ns/op
DoubleIntMapBenchmark.containsKey                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.615 ±      0.061  ns/op
DoubleIntMapBenchmark.containsKey                                     HASH_MAP    1000   avgt   10       3.936 ±      0.175  ns/op
DoubleIntMapBenchmark.containsKey                                     HASH_MAP  100000   avgt   10       5.963 ±      0.052  ns/op
DoubleIntMapBenchmark.get                     LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.608 ±      0.068  ns/op
DoubleIntMapBenchmark.get                     LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.334 ±      0.061  ns/op
DoubleIntMapBenchmark.get                         ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.116 ±      0.066  ns/op
DoubleIntMapBenchmark.get                         ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.281 ±      0.024  ns/op
DoubleIntMapBenchmark.get                        SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.431 ±      0.169  ns/op
DoubleIntMapBenchmark.get                        SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.889 ±      0.195  ns/op
DoubleIntMapBenchmark.get                                             HASH_MAP    1000   avgt   10       4.098 ±      0.192  ns/op
DoubleIntMapBenchmark.get                                             HASH_MAP  100000   avgt   10       6.296 ±      0.021  ns/op
DoubleIntMapBenchmark.getDependent            LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      12.070 ±      0.079  ns/op
DoubleIntMapBenchmark.getDependent            LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      16.526 ±      0.152  ns/op
DoubleIntMapBenchmark.getDependent                ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      12.039 ±      0.124  ns/op
DoubleIntMapBenchmark.getDependent                ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      16.689 ±      0.181  ns/op
DoubleIntMapBenchmark.getDependent               SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      10.701 ±      0.086  ns/op
DoubleIntMapBenchmark.getDependent               SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      15.488 ±      0.115  ns/op
DoubleIntMapBenchmark.getDependent                                    HASH_MAP    1000   avgt   10      11.513 ±      0.203  ns/op
DoubleIntMapBenchmark.getDependent                                    HASH_MAP  100000   avgt   10      27.642 ±      0.165  ns/op
DoubleIntMapBenchmark.getMissing              LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       7.430 ±      0.612  ns/op
DoubleIntMapBenchmark.getMissing              LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.364 ±      0.575  ns/op
DoubleIntMapBenchmark.getMissing                  ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       9.565 ±      0.245  ns/op
DoubleIntMapBenchmark.getMissing                  ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.716 ±      0.202  ns/op
DoubleIntMapBenchmark.getMissing                 SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       5.897 ±      0.441  ns/op
DoubleIntMapBenchmark.getMissing                 SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       4.081 ±      0.789  ns/op
DoubleIntMapBenchmark.getMissing                                      HASH_MAP    1000   avgt   10       5.864 ±      0.023  ns/op
DoubleIntMapBenchmark.getMissing                                      HASH_MAP  100000   avgt   10       5.683 ±      0.139  ns/op
DoubleLongMapBenchmark.churn                  LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      19.480 ±      0.479  ns/op
DoubleLongMapBenchmark.churn                  LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      20.689 ±      0.194  ns/op
DoubleLongMapBenchmark.churn                      ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      26.236 ±      0.314  ns/op
DoubleLongMapBenchmark.churn                      ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      23.141 ±      0.546  ns/op
DoubleLongMapBenchmark.churn                     SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      18.051 ±      0.178  ns/op
DoubleLongMapBenchmark.churn                     SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      17.648 ±      0.250  ns/op
DoubleLongMapBenchmark.churn                                          HASH_MAP    1000   avgt   10      20.044 ±      0.184  ns/op
DoubleLongMapBenchmark.churn                                          HASH_MAP  100000   avgt   10      27.035 ±      1.637  ns/op
DoubleLongMapBenchmark.containsKey            LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.901 ±      0.037  ns/op
DoubleLongMapBenchmark.containsKey            LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.100 ±      0.047  ns/op
DoubleLongMapBenchmark.containsKey                ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       7.928 ±      0.413  ns/op
DoubleLongMapBenchmark.containsKey                ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       6.832 ±      0.067  ns/op
DoubleLongMapBenchmark.containsKey               SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.208 ±      0.150  ns/op
DoubleLongMapBenchmark.containsKey               SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.712 ±      0.059  ns/op
DoubleLongMapBenchmark.containsKey                                    HASH_MAP    1000   avgt   10       4.142 ±      0.421  ns/op
DoubleLongMapBenchmark.containsKey                                    HASH_MAP  100000   avgt   10       5.973 ±      0.030  ns/op
DoubleLongMapBenchmark.get                    LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.677 ±      0.133  ns/op
DoubleLongMapBenchmark.get                    LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.412 ±      0.034  ns/op
DoubleLongMapBenchmark.get                        ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.130 ±      0.114  ns/op
DoubleLongMapBenchmark.get                        ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.365 ±      0.067  ns/op
DoubleLongMapBenchmark.get                       SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.425 ±      0.211  ns/op
DoubleLongMapBenchmark.get                       SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.702 ±      0.285  ns/op
DoubleLongMapBenchmark.get                                            HASH_MAP    1000   avgt   10       3.991 ±      0.174  ns/op
DoubleLongMapBenchmark.get                                            HASH_MAP  100000   avgt   10       6.384 ±      0.102  ns/op
DoubleLongMapBenchmark.getDependent           LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      12.204 ±      0.333  ns/op
DoubleLongMapBenchmark.getDependent           LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      17.869 ±      0.140  ns/op
DoubleLongMapBenchmark.getDependent               ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      12.192 ±      0.195  ns/op
DoubleLongMapBenchmark.getDependent               ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      17.837 ±      0.181  ns/op
DoubleLongMapBenchmark.getDependent              SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      10.560 ±      0.099  ns/op
DoubleLongMapBenchmark.getDependent              SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      16.537 ±      0.102  ns/op
DoubleLongMapBenchmark.getDependent                                   HASH_MAP    1000   avgt   10      11.584 ±      0.181  ns/op
DoubleLongMapBenchmark.getDependent                                   HASH_MAP  100000   avgt   10      27.272 ±      0.601  ns/op
DoubleLongMapBenchmark.getMissing             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       7.927 ±      0.422  ns/op
DoubleLongMapBenchmark.getMissing             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.376 ±      0.723  ns/op
DoubleLongMapBenchmark.getMissing                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       9.289 ±      0.259  ns/op
DoubleLongMapBenchmark.getMissing                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.667 ±      0.264  ns/op
DoubleLongMapBenchmark.getMissing                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.017 ±      0.960  ns/op
DoubleLongMapBenchmark.getMissing                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       4.065 ±      0.578  ns/op
DoubleLongMapBenchmark.getMissing                                     HASH_MAP    1000   avgt   10       5.146 ±      1.170  ns/op
DoubleLongMapBenchmark.getMissing                                     HASH_MAP  100000   avgt   10       6.504 ±      0.006  ns/op
DoubleObjectMapBenchmark.churn                LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      22.423 ±      0.259  ns/op
DoubleObjectMapBenchmark.churn                LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      23.857 ±      0.158  ns/op
DoubleObjectMapBenchmark.churn                    ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      33.416 ±      0.314  ns/op
DoubleObjectMapBenchmark.churn                    ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      29.036 ±      0.858  ns/op
DoubleObjectMapBenchmark.churn                   SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      21.266 ±      0.461  ns/op
DoubleObjectMapBenchmark.churn                   SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      19.151 ±      0.769  ns/op
DoubleObjectMapBenchmark.churn                                        HASH_MAP    1000   avgt   10      20.292 ±      0.329  ns/op
DoubleObjectMapBenchmark.churn                                        HASH_MAP  100000   avgt   10      24.103 ±      0.978  ns/op
DoubleObjectMapBenchmark.containsKey          LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.860 ±      0.048  ns/op
DoubleObjectMapBenchmark.containsKey          LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.091 ±      0.039  ns/op
DoubleObjectMapBenchmark.containsKey              ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       7.996 ±      0.363  ns/op
DoubleObjectMapBenchmark.containsKey              ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       6.883 ±      0.121  ns/op
DoubleObjectMapBenchmark.containsKey             SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.155 ±      0.171  ns/op
DoubleObjectMapBenchmark.containsKey             SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.454 ±      0.180  ns/op
DoubleObjectMapBenchmark.containsKey                                  HASH_MAP    1000   avgt   10       4.098 ±      0.285  ns/op
DoubleObjectMapBenchmark.containsKey                                  HASH_MAP  100000   avgt   10       5.955 ±      0.146  ns/op
DoubleObjectMapBenchmark.get                  LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       6.665 ±      0.054  ns/op
DoubleObjectMapBenchmark.get                  LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       7.017 ±      0.011  ns/op
DoubleObjectMapBenchmark.get                      ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.232 ±      0.166  ns/op
DoubleObjectMapBenchmark.get                      ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       8.032 ±      0.081  ns/op
DoubleObjectMapBenchmark.get                     SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       6.400 ±      0.119  ns/op
DoubleObjectMapBenchmark.get                     SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       6.483 ±      0.159  ns/op
DoubleObjectMapBenchmark.get                                          HASH_MAP    1000   avgt   10       4.156 ±      0.150  ns/op
DoubleObjectMapBenchmark.get                                          HASH_MAP  100000   avgt   10       6.178 ±      0.036  ns/op
DoubleObjectMapBenchmark.getDependent         LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      13.260 ±      0.097  ns/op
DoubleObjectMapBenchmark.getDependent         LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      26.109 ±      0.617  ns/op
DoubleObjectMapBenchmark.getDependent             ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      13.828 ±      0.199  ns/op
DoubleObjectMapBenchmark.getDependent             ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      26.829 ±      0.572  ns/op
DoubleObjectMapBenchmark.getDependent            SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      13.053 ±      0.544  ns/op
DoubleObjectMapBenchmark.getDependent            SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      25.428 ±      0.257  ns/op
DoubleObjectMapBenchmark.getDependent                                 HASH_MAP    1000   avgt   10      11.399 ±      0.054  ns/op
DoubleObjectMapBenchmark.getDependent                                 HASH_MAP  100000   avgt   10      27.353 ±      0.078  ns/op
DoubleObjectMapBenchmark.getMissing           LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       8.069 ±      0.432  ns/op
DoubleObjectMapBenchmark.getMissing           LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       6.316 ±      0.529  ns/op
DoubleObjectMapBenchmark.getMissing               ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       9.345 ±      0.248  ns/op
DoubleObjectMapBenchmark.getMissing               ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       7.834 ±      0.203  ns/op
DoubleObjectMapBenchmark.getMissing              SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       5.525 ±      0.566  ns/op
DoubleObjectMapBenchmark.getMissing              SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       4.231 ±      0.929  ns/op
DoubleObjectMapBenchmark.getMissing                                   HASH_MAP    1000   avgt   10       5.277 ±      0.989  ns/op
DoubleObjectMapBenchmark.getMissing                                   HASH_MAP  100000   avgt   10       6.078 ±      0.802  ns/op
IntDoubleMapBenchmark.churn                   LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      13.930 ±      0.704  ns/op
IntDoubleMapBenchmark.churn                   LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      16.762 ±      0.440  ns/op
IntDoubleMapBenchmark.churn                       ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      19.794 ±      0.778  ns/op
IntDoubleMapBenchmark.churn                       ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      17.458 ±      2.793  ns/op
IntDoubleMapBenchmark.churn                      SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      15.809 ±      0.434  ns/op
IntDoubleMapBenchmark.churn                      SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      15.896 ±      0.291  ns/op
IntDoubleMapBenchmark.churn                                           HASH_MAP    1000   avgt   10      20.116 ±      0.116  ns/op
IntDoubleMapBenchmark.churn                                           HASH_MAP  100000   avgt   10      28.893 ±      1.103  ns/op
IntDoubleMapBenchmark.containsKey             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.430 ±      0.541  ns/op
IntDoubleMapBenchmark.containsKey             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.854 ±      0.299  ns/op
IntDoubleMapBenchmark.containsKey                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       4.131 ±      0.420  ns/op
IntDoubleMapBenchmark.containsKey                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       3.624 ±      0.238  ns/op
IntDoubleMapBenchmark.containsKey                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.513 ±      0.605  ns/op
IntDoubleMapBenchmark.containsKey                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       3.476 ±      0.221  ns/op
IntDoubleMapBenchmark.containsKey                                     HASH_MAP    1000   avgt   10       2.301 ±      0.066  ns/op
IntDoubleMapBenchmark.containsKey                                     HASH_MAP  100000   avgt   10       3.731 ±      0.198  ns/op
IntDoubleMapBenchmark.get                     LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.313 ±      0.348  ns/op
IntDoubleMapBenchmark.get                     LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.759 ±      0.114  ns/op
IntDoubleMapBenchmark.get                         ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.817 ±      0.505  ns/op
IntDoubleMapBenchmark.get                         ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.996 ±      0.137  ns/op
IntDoubleMapBenchmark.get                        SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.411 ±      0.362  ns/op
IntDoubleMapBenchmark.get                        SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.900 ±      0.199  ns/op
IntDoubleMapBenchmark.get                                             HASH_MAP    1000   avgt   10       2.530 ±      0.050  ns/op
IntDoubleMapBenchmark.get                                             HASH_MAP  100000   avgt   10       4.222 ±      0.028  ns/op
IntDoubleMapBenchmark.getDependent            LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      10.987 ±      0.124  ns/op
IntDoubleMapBenchmark.getDependent            LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      16.079 ±      0.152  ns/op
IntDoubleMapBenchmark.getDependent                ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      11.859 ±      0.666  ns/op
IntDoubleMapBenchmark.getDependent                ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      18.074 ±      0.201  ns/op
IntDoubleMapBenchmark.getDependent               SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      11.200 ±      0.144  ns/op
IntDoubleMapBenchmark.getDependent               SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      16.162 ±      0.310  ns/op
IntDoubleMapBenchmark.getDependent                                    HASH_MAP    1000   avgt   10      10.295 ±      0.113  ns/op
IntDoubleMapBenchmark.getDependent                                    HASH_MAP  100000   avgt   10      27.693 ±      0.323  ns/op
IntDoubleMapBenchmark.getMissing              LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.752 ±      0.851  ns/op
IntDoubleMapBenchmark.getMissing              LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.935 ±      0.893  ns/op
IntDoubleMapBenchmark.getMissing                  ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.137 ±      0.387  ns/op
IntDoubleMapBenchmark.getMissing                  ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       6.519 ±      0.382  ns/op
IntDoubleMapBenchmark.getMissing                 SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.706 ±      0.338  ns/op
IntDoubleMapBenchmark.getMissing                 SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.562 ±      0.754  ns/op
IntDoubleMapBenchmark.getMissing                                      HASH_MAP    1000   avgt   10       2.707 ±      0.614  ns/op
IntDoubleMapBenchmark.getMissing                                      HASH_MAP  100000   avgt   10       3.346 ±      0.784  ns/op
IntIntMapBenchmark.churn                      LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      13.490 ±      0.595  ns/op
IntIntMapBenchmark.churn                      LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      13.305 ±      0.531  ns/op
IntIntMapBenchmark.churn                          ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      19.514 ±      0.952  ns/op
IntIntMapBenchmark.churn                          ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      15.339 ±      1.230  ns/op
IntIntMapBenchmark.churn                         SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      16.359 ±      0.254  ns/op
IntIntMapBenchmark.churn                         SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      15.985 ±      0.277  ns/op
IntIntMapBenchmark.churn                                              HASH_MAP    1000   avgt   10      21.496 ±      0.460  ns/op
IntIntMapBenchmark.churn                                              HASH_MAP  100000   avgt   10      23.869 ±      1.087  ns/op
IntIntMapBenchmark.containsKey                LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.308 ±      0.433  ns/op
IntIntMapBenchmark.containsKey                LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.754 ±      0.270  ns/op
IntIntMapBenchmark.containsKey                    ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       3.673 ±      0.310  ns/op
IntIntMapBenchmark.containsKey                    ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       3.761 ±      0.213  ns/op
IntIntMapBenchmark.containsKey                   SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.100 ±      0.425  ns/op
IntIntMapBenchmark.containsKey                   SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       3.499 ±      0.190  ns/op
IntIntMapBenchmark.containsKey                                        HASH_MAP    1000   avgt   10       2.256 ±      0.022  ns/op
IntIntMapBenchmark.containsKey                                        HASH_MAP  100000   avgt   10       3.763 ±      0.213  ns/op
IntIntMapBenchmark.get                        LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.433 ±      0.276  ns/op
IntIntMapBenchmark.get                        LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.684 ±      0.102  ns/op
IntIntMapBenchmark.get                            ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.815 ±      0.445  ns/op
IntIntMapBenchmark.get                            ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.983 ±      0.141  ns/op
IntIntMapBenchmark.get                           SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.381 ±      0.347  ns/op
IntIntMapBenchmark.get                           SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.786 ±      0.109  ns/op
IntIntMapBenchmark.get                                                HASH_MAP    1000   avgt   10       2.438 ±      0.013  ns/op
IntIntMapBenchmark.get                                                HASH_MAP  100000   avgt   10       4.230 ±      0.073  ns/op
IntIntMapBenchmark.getDependent               LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       8.668 ±      0.474  ns/op
IntIntMapBenchmark.getDependent               LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      13.577 ±      0.061  ns/op
IntIntMapBenchmark.getDependent                   ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.690 ±      0.550  ns/op
IntIntMapBenchmark.getDependent                   ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      13.441 ±      0.096  ns/op
IntIntMapBenchmark.getDependent                  SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       8.446 ±      0.357  ns/op
IntIntMapBenchmark.getDependent                  SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      13.477 ±      0.033  ns/op
IntIntMapBenchmark.getDependent                                       HASH_MAP    1000   avgt   10       9.014 ±      0.183  ns/op
IntIntMapBenchmark.getDependent                                       HASH_MAP  100000   avgt   10      25.392 ±      0.112  ns/op
IntIntMapBenchmark.getMissing                 LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.603 ±      1.040  ns/op
IntIntMapBenchmark.getMissing                 LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.600 ±      0.519  ns/op
IntIntMapBenchmark.getMissing                     ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       6.262 ±      0.591  ns/op
IntIntMapBenchmark.getMissing                     ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       5.411 ±      0.516  ns/op
IntIntMapBenchmark.getMissing                    SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.777 ±      0.305  ns/op
IntIntMapBenchmark.getMissing                    SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.591 ±      0.637  ns/op
IntIntMapBenchmark.getMissing                                         HASH_MAP    1000   avgt   10       2.823 ±      0.754  ns/op
IntIntMapBenchmark.getMissing                                         HASH_MAP  100000   avgt   10       5.736 ±      0.026  ns/op
IntLongMapBenchmark.churn                     LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      13.534 ±      0.477  ns/op
IntLongMapBenchmark.churn                     LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      16.790 ±      0.248  ns/op
IntLongMapBenchmark.churn                         ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      20.132 ±      0.900  ns/op
IntLongMapBenchmark.churn                         ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      18.130 ±      2.045  ns/op
IntLongMapBenchmark.churn                        SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      16.539 ±      0.329  ns/op
IntLongMapBenchmark.churn                        SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      16.484 ±      0.284  ns/op
IntLongMapBenchmark.churn                                             HASH_MAP    1000   avgt   10      22.068 ±      0.255  ns/op
IntLongMapBenchmark.churn                                             HASH_MAP  100000   avgt   10      24.794 ±      1.271  ns/op
IntLongMapBenchmark.containsKey               LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.293 ±      0.612  ns/op
IntLongMapBenchmark.containsKey               LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.605 ±      0.241  ns/op
IntLongMapBenchmark.containsKey                   ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       3.890 ±      0.392  ns/op
IntLongMapBenchmark.containsKey                   ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       3.640 ±      0.202  ns/op
IntLongMapBenchmark.containsKey                  SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.244 ±      0.540  ns/op
IntLongMapBenchmark.containsKey                  SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       3.459 ±      0.197  ns/op
IntLongMapBenchmark.containsKey                                       HASH_MAP    1000   avgt   10       2.291 ±      0.015  ns/op
IntLongMapBenchmark.containsKey                                       HASH_MAP  100000   avgt   10       3.683 ±      0.053  ns/op
IntLongMapBenchmark.get                       LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.390 ±      0.326  ns/op
IntLongMapBenchmark.get                       LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.739 ±      0.074  ns/op
IntLongMapBenchmark.get                           ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       3.599 ±      1.093  ns/op
IntLongMapBenchmark.get                           ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.953 ±      0.121  ns/op
IntLongMapBenchmark.get                          SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.323 ±      0.400  ns/op
IntLongMapBenchmark.get                          SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.831 ±      0.108  ns/op
IntLongMapBenchmark.get                                               HASH_MAP    1000   avgt   10       2.491 ±      0.042  ns/op
IntLongMapBenchmark.get                                               HASH_MAP  100000   avgt   10       4.252 ±      0.046  ns/op
IntLongMapBenchmark.getDependent              LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       8.583 ±      0.511  ns/op
IntLongMapBenchmark.getDependent              LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      14.173 ±      0.049  ns/op
IntLongMapBenchmark.getDependent                  ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       8.610 ±      0.337  ns/op
IntLongMapBenchmark.getDependent                  ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      14.094 ±      0.101  ns/op
IntLongMapBenchmark.getDependent                 SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       8.455 ±      0.421  ns/op
IntLongMapBenchmark.getDependent                 SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      14.152 ±      0.044  ns/op
IntLongMapBenchmark.getDependent                                      HASH_MAP    1000   avgt   10       9.122 ±      0.377  ns/op
IntLongMapBenchmark.getDependent                                      HASH_MAP  100000   avgt   10      26.254 ±      0.131  ns/op
IntLongMapBenchmark.getMissing                LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.489 ±      0.885  ns/op
IntLongMapBenchmark.getMissing                LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.769 ±      0.577  ns/op
IntLongMapBenchmark.getMissing                    ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       6.250 ±      0.614  ns/op
IntLongMapBenchmark.getMissing                    ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.900 ±      1.162  ns/op
IntLongMapBenchmark.getMissing                   SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.612 ±      0.310  ns/op
IntLongMapBenchmark.getMissing                   SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.626 ±      0.625  ns/op
IntLongMapBenchmark.getMissing                                        HASH_MAP    1000   avgt   10       2.694 ±      0.406  ns/op
IntLongMapBenchmark.getMissing                                        HASH_MAP  100000   avgt   10       3.268 ±      0.828  ns/op
IntObjectMapBenchmark.churn                   LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      17.892 ±      1.968  ns/op
IntObjectMapBenchmark.churn                   LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      21.825 ±      0.303  ns/op
IntObjectMapBenchmark.churn                       ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      25.120 ±      1.041  ns/op
IntObjectMapBenchmark.churn                       ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      21.359 ±      1.215  ns/op
IntObjectMapBenchmark.churn                      SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      18.494 ±      0.799  ns/op
IntObjectMapBenchmark.churn                      SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      20.447 ±      0.501  ns/op
IntObjectMapBenchmark.churn                                           HASH_MAP    1000   avgt   10      19.474 ±      0.493  ns/op
IntObjectMapBenchmark.churn                                           HASH_MAP  100000   avgt   10      22.574 ±      1.337  ns/op
IntObjectMapBenchmark.containsKey             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.273 ±      0.638  ns/op
IntObjectMapBenchmark.containsKey             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.766 ±      0.224  ns/op
IntObjectMapBenchmark.containsKey                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       4.171 ±      0.817  ns/op
IntObjectMapBenchmark.containsKey                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       3.697 ±      0.235  ns/op
IntObjectMapBenchmark.containsKey                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.495 ±      0.500  ns/op
IntObjectMapBenchmark.containsKey                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       3.675 ±      0.309  ns/op
IntObjectMapBenchmark.containsKey                                     HASH_MAP    1000   avgt   10       2.405 ±      0.072  ns/op
IntObjectMapBenchmark.containsKey                                     HASH_MAP  100000   avgt   10       3.725 ±      0.088  ns/op
IntObjectMapBenchmark.get                     LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       3.552 ±      0.583  ns/op
IntObjectMapBenchmark.get                     LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.689 ±      0.028  ns/op
IntObjectMapBenchmark.get                         ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       3.719 ±      0.871  ns/op
IntObjectMapBenchmark.get                         ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       3.920 ±      0.057  ns/op
IntObjectMapBenchmark.get                        SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       3.190 ±      0.279  ns/op
IntObjectMapBenchmark.get                        SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       3.718 ±      0.025  ns/op
IntObjectMapBenchmark.get                                             HASH_MAP    1000   avgt   10       2.612 ±      0.051  ns/op
IntObjectMapBenchmark.get                                             HASH_MAP  100000   avgt   10       4.410 ±      0.066  ns/op
IntObjectMapBenchmark.getDependent            LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       9.987 ±      0.157  ns/op
IntObjectMapBenchmark.getDependent            LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      23.298 ±      0.118  ns/op
IntObjectMapBenchmark.getDependent                ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      10.425 ±      0.438  ns/op
IntObjectMapBenchmark.getDependent                ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      23.536 ±      0.182  ns/op
IntObjectMapBenchmark.getDependent               SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       9.795 ±      0.194  ns/op
IntObjectMapBenchmark.getDependent               SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      22.978 ±      0.097  ns/op
IntObjectMapBenchmark.getDependent                                    HASH_MAP    1000   avgt   10       9.946 ±      0.366  ns/op
IntObjectMapBenchmark.getDependent                                    HASH_MAP  100000   avgt   10      29.691 ±      0.254  ns/op
IntObjectMapBenchmark.getMissing              LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.566 ±      0.539  ns/op
IntObjectMapBenchmark.getMissing              LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.029 ±      0.944  ns/op
IntObjectMapBenchmark.getMissing                  ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       6.291 ±      0.378  ns/op
IntObjectMapBenchmark.getMissing                  ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.772 ±      0.634  ns/op
IntObjectMapBenchmark.getMissing                 SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.743 ±      0.345  ns/op
IntObjectMapBenchmark.getMissing                 SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.387 ±      0.649  ns/op
IntObjectMapBenchmark.getMissing                                      HASH_MAP    1000   avgt   10       2.400 ±      0.353  ns/op
IntObjectMapBenchmark.getMissing                                      HASH_MAP  100000   avgt   10       3.233 ±      0.907  ns/op
LongDoubleMapBenchmark.churn                  LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      12.508 ±      0.428  ns/op
LongDoubleMapBenchmark.churn                  LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      16.180 ±      0.514  ns/op
LongDoubleMapBenchmark.churn                      ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      16.051 ±      0.974  ns/op
LongDoubleMapBenchmark.churn                      ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      15.596 ±      0.758  ns/op
LongDoubleMapBenchmark.churn                     SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      14.437 ±      0.468  ns/op
LongDoubleMapBenchmark.churn                     SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      16.485 ±      0.543  ns/op
LongDoubleMapBenchmark.churn                                          HASH_MAP    1000   avgt   10      22.553 ±      0.820  ns/op
LongDoubleMapBenchmark.churn                                          HASH_MAP  100000   avgt   10      32.932 ±      1.508  ns/op
LongDoubleMapBenchmark.containsKey            LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.493 ±      0.446  ns/op
LongDoubleMapBenchmark.containsKey            LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.425 ±      0.092  ns/op
LongDoubleMapBenchmark.containsKey                ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.320 ±      0.471  ns/op
LongDoubleMapBenchmark.containsKey                ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.604 ±      0.332  ns/op
LongDoubleMapBenchmark.containsKey               SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.524 ±      0.234  ns/op
LongDoubleMapBenchmark.containsKey               SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.402 ±      0.061  ns/op
LongDoubleMapBenchmark.containsKey                                    HASH_MAP    1000   avgt   10       3.138 ±      0.381  ns/op
LongDoubleMapBenchmark.containsKey                                    HASH_MAP  100000   avgt   10       4.237 ±      0.119  ns/op
LongDoubleMapBenchmark.get                    LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.597 ±      0.321  ns/op
LongDoubleMapBenchmark.get                    LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.943 ±      0.103  ns/op
LongDoubleMapBenchmark.get                        ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.404 ±      0.260  ns/op
LongDoubleMapBenchmark.get                        ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.999 ±      0.082  ns/op
LongDoubleMapBenchmark.get                       SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.615 ±      0.302  ns/op
LongDoubleMapBenchmark.get                       SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.936 ±      0.109  ns/op
LongDoubleMapBenchmark.get                                            HASH_MAP    1000   avgt   10       4.480 ±      0.324  ns/op
LongDoubleMapBenchmark.get                                            HASH_MAP  100000   avgt   10       5.721 ±      0.217  ns/op
LongDoubleMapBenchmark.getDependent           LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      10.338 ±      0.262  ns/op
LongDoubleMapBenchmark.getDependent           LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      16.405 ±      0.140  ns/op
LongDoubleMapBenchmark.getDependent               ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      11.325 ±      0.064  ns/op
LongDoubleMapBenchmark.getDependent               ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      17.461 ±      0.109  ns/op
LongDoubleMapBenchmark.getDependent              SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       9.968 ±      0.186  ns/op
LongDoubleMapBenchmark.getDependent              SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      16.127 ±      0.140  ns/op
LongDoubleMapBenchmark.getDependent                                   HASH_MAP    1000   avgt   10      14.209 ±      0.166  ns/op
LongDoubleMapBenchmark.getDependent                                   HASH_MAP  100000   avgt   10      30.539 ±      1.076  ns/op
LongDoubleMapBenchmark.getMissing             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.686 ±      0.893  ns/op
LongDoubleMapBenchmark.getMissing             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.995 ±      0.952  ns/op
LongDoubleMapBenchmark.getMissing                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       5.757 ±      0.412  ns/op
LongDoubleMapBenchmark.getMissing                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.793 ±      0.577  ns/op
LongDoubleMapBenchmark.getMissing                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.673 ±      0.390  ns/op
LongDoubleMapBenchmark.getMissing                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.965 ±      0.464  ns/op
LongDoubleMapBenchmark.getMissing                                     HASH_MAP    1000   avgt   10       5.956 ±      0.225  ns/op
LongDoubleMapBenchmark.getMissing                                     HASH_MAP  100000   avgt   10       7.180 ±      0.289  ns/op
LongIntMapBenchmark.churn                     LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      14.877 ±      0.188  ns/op
LongIntMapBenchmark.churn                     LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      13.767 ±      0.988  ns/op
LongIntMapBenchmark.churn                         ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      15.473 ±      0.788  ns/op
LongIntMapBenchmark.churn                         ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      15.310 ±      1.314  ns/op
LongIntMapBenchmark.churn                        SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      14.996 ±      0.389  ns/op
LongIntMapBenchmark.churn                        SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      13.668 ±      1.158  ns/op
LongIntMapBenchmark.churn                                             HASH_MAP    1000   avgt   10      23.879 ±      0.283  ns/op
LongIntMapBenchmark.churn                                             HASH_MAP  100000   avgt   10      31.917 ±      1.197  ns/op
LongIntMapBenchmark.containsKey               LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.373 ±      0.472  ns/op
LongIntMapBenchmark.containsKey               LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.394 ±      0.261  ns/op
LongIntMapBenchmark.containsKey                   ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.720 ±      0.832  ns/op
LongIntMapBenchmark.containsKey                   ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.457 ±      0.075  ns/op
LongIntMapBenchmark.containsKey                  SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.458 ±      0.471  ns/op
LongIntMapBenchmark.containsKey                  SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.375 ±      0.103  ns/op
LongIntMapBenchmark.containsKey                                       HASH_MAP    1000   avgt   10       3.872 ±      1.527  ns/op
LongIntMapBenchmark.containsKey                                       HASH_MAP  100000   avgt   10       4.239 ±      0.144  ns/op
LongIntMapBenchmark.get                       LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.522 ±      0.263  ns/op
LongIntMapBenchmark.get                       LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.773 ±      0.082  ns/op
LongIntMapBenchmark.get                           ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.409 ±      0.229  ns/op
LongIntMapBenchmark.get                           ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.845 ±      0.067  ns/op
LongIntMapBenchmark.get                          SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.558 ±      0.227  ns/op
LongIntMapBenchmark.get                          SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.824 ±      0.101  ns/op
LongIntMapBenchmark.get                                               HASH_MAP    1000   avgt   10       4.523 ±      0.263  ns/op
LongIntMapBenchmark.get                                               HASH_MAP  100000   avgt   10       5.534 ±      0.176  ns/op
LongIntMapBenchmark.getDependent              LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       7.955 ±      0.045  ns/op
LongIntMapBenchmark.getDependent              LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      13.523 ±      0.041  ns/op
LongIntMapBenchmark.getDependent                  ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       7.856 ±      0.037  ns/op
LongIntMapBenchmark.getDependent                  ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      13.376 ±      0.061  ns/op
LongIntMapBenchmark.getDependent                 SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.884 ±      0.104  ns/op
LongIntMapBenchmark.getDependent                 SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      13.534 ±      0.153  ns/op
LongIntMapBenchmark.getDependent                                      HASH_MAP    1000   avgt   10      10.739 ±      0.343  ns/op
LongIntMapBenchmark.getDependent                                      HASH_MAP  100000   avgt   10      27.770 ±      0.977  ns/op
LongIntMapBenchmark.getMissing                LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.331 ±      0.973  ns/op
LongIntMapBenchmark.getMissing                LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.749 ±      0.613  ns/op
LongIntMapBenchmark.getMissing                    ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       6.092 ±      0.868  ns/op
LongIntMapBenchmark.getMissing                    ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.174 ±      0.634  ns/op
LongIntMapBenchmark.getMissing                   SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.590 ±      0.420  ns/op
LongIntMapBenchmark.getMissing                   SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.834 ±      0.310  ns/op
LongIntMapBenchmark.getMissing                                        HASH_MAP    1000   avgt   10       5.879 ±      0.311  ns/op
LongIntMapBenchmark.getMissing                                        HASH_MAP  100000   avgt   10       7.170 ±      0.211  ns/op
LongLongMapBenchmark.churn                    LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      12.576 ±      0.399  ns/op
LongLongMapBenchmark.churn                    LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      13.923 ±      0.572  ns/op
LongLongMapBenchmark.churn                        ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      17.996 ±      0.349  ns/op
LongLongMapBenchmark.churn                        ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      15.715 ±      0.862  ns/op
LongLongMapBenchmark.churn                       SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      15.058 ±      0.351  ns/op
LongLongMapBenchmark.churn                       SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      15.282 ±      1.781  ns/op
LongLongMapBenchmark.churn                                            HASH_MAP    1000   avgt   10      24.132 ±      0.422  ns/op
LongLongMapBenchmark.churn                                            HASH_MAP  100000   avgt   10      33.688 ±      1.061  ns/op
LongLongMapBenchmark.containsKey              LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.616 ±      0.397  ns/op
LongLongMapBenchmark.containsKey              LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.456 ±      0.117  ns/op
LongLongMapBenchmark.containsKey                  ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.533 ±      0.611  ns/op
LongLongMapBenchmark.containsKey                  ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.515 ±      0.162  ns/op
LongLongMapBenchmark.containsKey                 SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.454 ±      0.297  ns/op
LongLongMapBenchmark.containsKey                 SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.416 ±      0.086  ns/op
LongLongMapBenchmark.containsKey                                      HASH_MAP    1000   avgt   10       2.907 ±      0.362  ns/op
LongLongMapBenchmark.containsKey                                      HASH_MAP  100000   avgt   10       4.856 ±      1.003  ns/op
LongLongMapBenchmark.get                      LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.513 ±      0.232  ns/op
LongLongMapBenchmark.get                      LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.917 ±      0.061  ns/op
LongLongMapBenchmark.get                          ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.438 ±      0.281  ns/op
LongLongMapBenchmark.get                          ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       3.012 ±      0.065  ns/op
LongLongMapBenchmark.get                         SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.545 ±      0.199  ns/op
LongLongMapBenchmark.get                         SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.946 ±      0.116  ns/op
LongLongMapBenchmark.get                                              HASH_MAP    1000   avgt   10       4.392 ±      0.350  ns/op
LongLongMapBenchmark.get                                              HASH_MAP  100000   avgt   10       4.885 ±      0.227  ns/op
LongLongMapBenchmark.getDependent             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       7.975 ±      0.096  ns/op
LongLongMapBenchmark.getDependent             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      14.676 ±      0.053  ns/op
LongLongMapBenchmark.getDependent                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       7.855 ±      0.031  ns/op
LongLongMapBenchmark.getDependent                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      14.379 ±      0.081  ns/op
LongLongMapBenchmark.getDependent                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.906 ±      0.233  ns/op
LongLongMapBenchmark.getDependent                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      14.570 ±      0.083  ns/op
LongLongMapBenchmark.getDependent                                     HASH_MAP    1000   avgt   10      11.123 ±      0.363  ns/op
LongLongMapBenchmark.getDependent                                     HASH_MAP  100000   avgt   10      28.228 ±      0.452  ns/op
LongLongMapBenchmark.getMissing               LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.262 ±      1.181  ns/op
LongLongMapBenchmark.getMissing               LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.977 ±      0.704  ns/op
LongLongMapBenchmark.getMissing                   ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       6.270 ±      0.460  ns/op
LongLongMapBenchmark.getMissing                   ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.367 ±      0.652  ns/op
LongLongMapBenchmark.getMissing                  SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.506 ±      0.347  ns/op
LongLongMapBenchmark.getMissing                  SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       6.013 ±      0.333  ns/op
LongLongMapBenchmark.getMissing                                       HASH_MAP    1000   avgt   10       5.489 ±      0.386  ns/op
LongLongMapBenchmark.getMissing                                       HASH_MAP  100000   avgt   10       7.280 ±      0.183  ns/op
LongObjectMapBenchmark.churn                  LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10      16.985 ±      1.068  ns/op
LongObjectMapBenchmark.churn                  LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      19.628 ±      1.020  ns/op
LongObjectMapBenchmark.churn                      ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      21.196 ±      1.614  ns/op
LongObjectMapBenchmark.churn                      ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      23.900 ±      3.061  ns/op
LongObjectMapBenchmark.churn                     SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10      15.473 ±      0.699  ns/op
LongObjectMapBenchmark.churn                     SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      21.836 ±      0.503  ns/op
LongObjectMapBenchmark.churn                                          HASH_MAP    1000   avgt   10      20.741 ±      0.332  ns/op
LongObjectMapBenchmark.churn                                          HASH_MAP  100000   avgt   10      30.064 ±      2.013  ns/op
LongObjectMapBenchmark.containsKey            LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.427 ±      0.475  ns/op
LongObjectMapBenchmark.containsKey            LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.433 ±      0.213  ns/op
LongObjectMapBenchmark.containsKey                ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       2.399 ±      0.448  ns/op
LongObjectMapBenchmark.containsKey                ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       2.463 ±      0.113  ns/op
LongObjectMapBenchmark.containsKey               SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.453 ±      0.453  ns/op
LongObjectMapBenchmark.containsKey               SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       2.380 ±      0.097  ns/op
LongObjectMapBenchmark.containsKey                                    HASH_MAP    1000   avgt   10       3.005 ±      0.215  ns/op
LongObjectMapBenchmark.containsKey                                    HASH_MAP  100000   avgt   10       4.133 ±      0.109  ns/op
LongObjectMapBenchmark.get                    LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       2.638 ±      0.274  ns/op
LongObjectMapBenchmark.get                    LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       3.736 ±      0.146  ns/op
LongObjectMapBenchmark.get                        ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       3.021 ±      0.470  ns/op
LongObjectMapBenchmark.get                        ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.204 ±      0.227  ns/op
LongObjectMapBenchmark.get                       SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       2.657 ±      0.223  ns/op
LongObjectMapBenchmark.get                       SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       3.720 ±      0.058  ns/op
LongObjectMapBenchmark.get                                            HASH_MAP    1000   avgt   10       4.363 ±      0.217  ns/op
LongObjectMapBenchmark.get                                            HASH_MAP  100000   avgt   10       5.763 ±      0.177  ns/op
LongObjectMapBenchmark.getDependent           LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       9.691 ±      0.241  ns/op
LongObjectMapBenchmark.getDependent           LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10      23.408 ±      0.379  ns/op
LongObjectMapBenchmark.getDependent               ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10      10.068 ±      0.277  ns/op
LongObjectMapBenchmark.getDependent               ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10      23.523 ±      0.298  ns/op
LongObjectMapBenchmark.getDependent              SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       9.398 ±      0.076  ns/op
LongObjectMapBenchmark.getDependent              SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10      23.032 ±      0.134  ns/op
LongObjectMapBenchmark.getDependent                                   HASH_MAP    1000   avgt   10      12.862 ±      0.410  ns/op
LongObjectMapBenchmark.getDependent                                   HASH_MAP  100000   avgt   10      31.457 ±      0.564  ns/op
LongObjectMapBenchmark.getMissing             LINEAR_PROBING_MURMUR3_FINALIZER    1000   avgt   10       4.453 ±      0.995  ns/op
LongObjectMapBenchmark.getMissing             LINEAR_PROBING_MURMUR3_FINALIZER  100000   avgt   10       2.815 ±      0.439  ns/op
LongObjectMapBenchmark.getMissing                 ROBIN_HOOD_MURMUR3_FINALIZER    1000   avgt   10       5.950 ±      0.646  ns/op
LongObjectMapBenchmark.getMissing                 ROBIN_HOOD_MURMUR3_FINALIZER  100000   avgt   10       4.527 ±      1.106  ns/op
LongObjectMapBenchmark.getMissing                SWISS_TABLE_MURMUR3_FINALIZER    1000   avgt   10       7.565 ±      0.324  ns/op
LongObjectMapBenchmark.getMissing                SWISS_TABLE_MURMUR3_FINALIZER  100000   avgt   10       5.916 ±      0.351  ns/op
LongObjectMapBenchmark.getMissing                                     HASH_MAP    1000   avgt   10       5.999 ±      0.303  ns/op
LongObjectMapBenchmark.getMissing                                     HASH_MAP  100000   avgt   10       7.122 ±      0.203  ns/op
```
