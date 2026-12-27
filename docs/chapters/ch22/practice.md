---
chapter: 22
---

# Practice for chapter 22


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Plans and rules

Run `opt.Plans` and `opt.Rules`. Name every change between the analyzed and optimized plans, and explain the benchmark results.

The lessons of this chapter show this step by step, with the real results.

### 2. Statistics, joins and AQE

Run `opt.Stats`, `opt.Joins` and `opt.Aqe`. Compare estimates with true counts; identify each join strategy in the plans.

The lessons of this chapter show this step by step, with the real results.

### 3. Memory and reliability

Run `opt.Memory java`, `opt.Memory kryo`, `opt.Lineage`, and `bin/run-with-heap.sh 1g opt.Oom collect|guard|iterator|write`.

The lessons of this chapter show this step by step, with the real results.

### 4. The project

Run `opt.Diagnose` and `opt.Pipeline`. Name the six problems; read the benchmark; check the verification.

The lessons of this chapter show this step by step, with the real results.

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
