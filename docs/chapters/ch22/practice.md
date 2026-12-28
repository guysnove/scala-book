---
chapter: 22
---

# Practice for chapter 22


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Plans and rules

Run `opt.Plans` and `opt.Rules`. Name every change between the analyzed and optimized plans, and explain the benchmark results.

<details markdown="1"><summary>Show the answer</summary>

- The filter moved below the join, onto the claims.
- Only the needed columns are left.
- `1 + 1 = 2` disappeared.
- Spark added `isnotnull` for the join key.

The benchmark: pushdown reads 13,966 rows instead of 3 million, but the time is about the same, because the data is small. The query on 1 column is about six times faster than the one that touches all 9. That includes the extra calculations of the second query, not only the reading. See [Catalyst and query plans](1-catalyst-and-query-plans.md) and [Pushdown, pruning and folding](2-pushdown-pruning-and-folding.md).

</details>

### 2. Statistics, joins and AQE

Run `opt.Stats`, `opt.Joins` and `opt.Aqe`. Compare estimates with true counts; identify each join strategy in the plans.

<details markdown="1"><summary>Show the answer</summary>

- Members born before 1950: 7,247 estimated, 7,149 real. That is close.
- Providers in the North: 400 estimated, 400 real.
- The whole join: 486,000 estimated, 71,694 real. Mistakes grow with every join.

Without a hint, Spark takes a `BroadcastHashJoin`. The other hints give a `SortMergeJoin` or a `ShuffledHashJoin`, and a join without `=` gives a `BroadcastNestedLoopJoin`. In the last program, AQE changes a `SortMergeJoin` into a `BroadcastHashJoin` while the query runs. See [Statistics and join strategies](3-statistics-and-join-strategies.md) and [Adaptive Query Execution](4-adaptive-query-execution.md).

</details>

### 3. Memory and reliability

Run `opt.Memory java`, `opt.Memory kryo`, `opt.Lineage`, and `bin/run-with-heap.sh 1g opt.Oom collect|guard|iterator|write`.

<details markdown="1"><summary>Show the answer</summary>

- The same rows need 109 MB as a cached DataFrame and 800 MB as objects. As bytes, they need 297 MB with Java and 135 MB with Kryo.
- Without a checkpoint, the plan grows to 203 steps. With a checkpoint every 25 rounds, it always has 2.
- `collect` runs out of memory. `guard` stops early with a clear message. `iterator` and `write` succeed.

See [Memory, caching and checkpoints](5-memory-caching-and-checkpoints.md) and [Out of memory](6-out-of-memory.md).

</details>

### 4. The project

Run `opt.Diagnose` and `opt.Pipeline`. Name the six problems; read the benchmark; check the verification.

<details markdown="1"><summary>Show the answer</summary>

The six problems:

1. The data goes through an RDD of objects, so every column is read.
2. A UDF does the filtering.
3. A second UDF marks the high costs.
4. AQE and broadcast joins are switched off.
5. A result that is used once is cached.
6. The result is sorted for no reason.

The median falls from 28.7 to 4.6 seconds. Both versions give the same 108 rows. See [Project: measure, improve, prove](7-project-measure-improve-prove.md).

</details>

## Independent exercises

### A. Which fix mattered?

Starting from the inefficient pipeline, remove its problems one at a time, cumulatively: RDD round trip, UDFs, AQE/broadcast off, cache, global sort. Benchmark each step (warm-up + 3 runs, median) and prove all outputs are identical.

<details markdown="1"><summary>Show the answer</summary>

| Step (cumulative) | Median | Shuffle | GC |
|---|---|---|---|
| 0 inefficient | 22.6 s | 157.5 MB | 2.6 s |
| 1 + DataFrame instead of RDD round trip | 15.4 s | 147.0 MB | 1.6 s |
| 2 + built-ins instead of UDFs | 11.7 s | 147.0 MB | 1.1 s |
| 3 + AQE and broadcast on | 5.7 s | 0.1 MB | 0.7 s |
| 4 + no cache of a once-used result | 2.0 s | 0.1 MB | 0.2 s |
| 5 + no global sort | 1.8 s | 0.1 MB | 0.1 s |

All six outputs identical. This run’s baseline (22.6 s) differs from the project run’s (28.7 s): compare only within one benchmark.

</details>

### B. Statistics change the plan

Copy `lake.claims` to a new table (no statistics). With AQE off, join claims to the members having a claim with `amount > 2019.50`. Show the plan, estimate and time before and after `ANALYZE TABLE … FOR COLUMNS member_id, amount` with CBO on.

<details markdown="1"><summary>Show the answer</summary>

No statistics, CBO off: filtered side estimated at 231.7 MB (file size) → SortMergeJoin, 8.2 s, 47.2 MB shuffled.

- After `ANALYZE TABLE … FOR COLUMNS member_id, amount`, CBO on: estimated 736 rows (reality: 741) → BroadcastHashJoin, 3.2 s, nothing shuffled. Same answer.

</details>

### C. Java vs Kryo in a shuffle

`groupByKey` an RDD of `ClaimRow` objects by member with each serializer (the serializer is fixed at start: run twice). Report shuffle bytes, time (warm run) and GC.

<details markdown="1"><summary>Show the answer</summary>

| Serializer | Shuffle | Warm run | GC (warm) |
|---|---|---|---|
| Java | 131.8 MB | 15.3 s | 5.5 s |
| Kryo (registered) | 114.8 MB | 10.4 s | 4.1 s |

Kryo is smaller and faster; the larger lesson is that `groupByKey` of objects is the expensive pattern: a DataFrame aggregate pre-combines and avoids Java objects.

</details>
