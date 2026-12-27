---
chapter: 21
---

# Practice for chapter 21


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-salt}}

## Guided exercises

### 1. Partitions and scheduling

Run `perf.Partitions`. Then:

1. Explain Spark’s split-size rule.
2. Read the task timeline: how many waves were there, and why?
3. Compare `repartition(4)` with `coalesce(4)`: count the stages, tasks and shuffle bytes of each.

<details markdown="1"><summary>Show the answer</summary>

1. The size of a piece is the smaller of `maxPartitionBytes` and the larger of 4 MB and “total size ÷ cores”. Here that is about 23 MB, so 12 small files become 2 partitions.
2. There are six waves: 12 tasks, two at a time, because there are two cores.
3. `repartition(4)` needs 2 stages, 16 tasks and moves 99.3 MB. `coalesce(4)` needs 1 stage, 4 tasks and moves nothing.

See [Partitions and parallel work](2-partitions-and-parallel-work.md) and [Shuffles](3-shuffles.md).

</details>

### 2. Narrow, wide, shuffles, spill and layout

1. Run `perf.NarrowWide` and find `Exchange` in the plan.
2. Explain why groupBy + sum shuffles 0.5 MB.
3. Run `perf.Spill 0.05` and `perf.Spill 0.6`.
4. Run `perf.Layout` and read `PartitionFilters`.

<details markdown="1"><summary>Show the answer</summary>

- The `Exchange` in the plan is the shuffle.
- For a sum, each task first adds up its own rows. So only 24,000 small results travel (12 tasks × 2,000 providers), and not 3 million rows.
- With `0.05`, sorting one partition writes about 90 MB to disk. With 32 partitions, nothing is written. With `0.6`, nothing is written at all.
- `PartitionFilters` shows `service_month = 2026-10`, so Spark reads one file instead of 12.

See [Shuffles](3-shuffles.md), [Spilling to disk](5-spilling-to-disk.md) and [File layout and pruning](6-file-layout-and-pruning.md).

</details>

### 3. Skew

Run `perf.Skew`. For each of the four runs, find the join stage’s maximum and median records.

Then open the run in the Spark UI (`perf.History`) and find the same numbers in Summary Metrics.

<details markdown="1"><summary>Show the answer</summary>

| Run | Largest task | Median |
|---|---|---|
| sort-merge join | 1,274,925 records | 255,769 |
| with salt | 504,816 | 381,353 |
| with AQE | 531,620 | 255,769 |
| broadcast join | there is no join stage | |

Sort the tasks by records, not by seconds: the first tasks are slow for another reason. See [Data skew](4-data-skew.md) and [Finding the slow stage](7-finding-the-slow-stage.md).

</details>

### 4. The project

1. Run `perf.SlowPipeline` and read its stages in the Spark UI.
2. Name its six problems.
3. Run `perf.FastPipeline` and `perf.Compare`.

<details markdown="1"><summary>Show the answer</summary>

The six problems:

1. It reads all 22 months, although the report needs 10.
2. `repartition(200)` moves every row for nothing.
3. The sort-merge join uses a key with skew.
4. `count()` runs the whole join a second time.
5. `countDistinct` counts a key that is already unique.
6. Every task writes a file into every month.

The slow version takes 57.9 seconds and the fast one 21.7. `Compare` finds 90 equal rows and no difference. See [Project: fix a skewed pipeline](8-project-fix-a-skewed-pipeline.md).

</details>

## Independent exercises

### A. Windows on a skewed key

AQE’s skew join handles joins only. Find each provider’s latest claim (newest `service_date`, ties broken by `claim_id`) three ways:

- a window with `row_number`;
- a salted two-step window;
- an aggregate.

Check that all three agree. Then compute a running total of `amount` per provider, in date order.

Measure all four with `perf.Metrics`, with AQE off. Read the plans: what did Spark do for you?

<details markdown="1"><summary>Show the answer</summary>

| Approach | secs | Shuffle | Notes |
|---|---|---|---|
| window, `row_number` = 1 | 13.7 | 0.5 MB | reduce tasks read at most 3,336 records |
| salted two-step window | 14.3 | 7.4 MB | salting made it *worse* |
| aggregate `max(struct(service_date, claim_id))` | 8.0 | 0.4 MB | simplest |
| running total per provider | 15.4 | 53.1 MB | **skewed:** 1,274,695 vs median 255,507 records; 4.7 s vs 1.6 s |

All three latest-claim methods agree: 2,000 providers. P00001’s latest claim is C02999239 (2026-10-31).

**Finding:** the plan contains `WindowGroupLimit`. Since Spark 3.5, a filter on `row_number`/`rank` ≤ N is also applied on the map side, before the shuffle, so the "skewed" top-1 window wasn’t skewed.

A running total needs every row, so its skew is real. The lessons:

- Measure before you fix.
- For top-N per key, an aggregate is simple.
- For per-row windows on a hot key, ask whether you need them per row, or salt by a time period.

</details>

### B. How many shuffle partitions?

Aggregate paid per member (50,000 keys). Use `spark.sql.shuffle.partitions` = 2, 8, 64 and 400 with AQE off, then 400 with AQE on.

Report the tasks and the shuffle data per reduce task for each. Which setting would you choose, and why?

<details markdown="1"><summary>Show the answer</summary>

| shuffle.partitions | AQE | secs | tasks | reduce tasks | shuffle per reduce task |
|---|---|---|---|---|---|
| 2 | off | 18.9 | 15 | 2 | 5.5 MB |
| 8 | off | 6.0 | 21 | 8 | 1.4 MB |
| 64 | off | 9.1 | 77 | 64 | 0.2 MB |
| 400 | off | 11.8 | 413 | 400 | ~0 MB |
| 400 | on | 7.1 | 15 | 2 (coalesced) | 6.2 MB |

Set the number generously and let AQE coalesce. The times are noisy on a shared machine, but the shape of the results is not.

</details>

### C. A compaction tool

Write `Compact <path> <partitionColumn> <targetMB>`. It must:

- rewrite a partitioned Parquet folder into files of about `targetMB`, keeping the partition directories;
- report the file count and the sizes before and after;
- prove that the row count and the total `amount` are unchanged.

Run it on `data/claims_small_files` with a 1 MB target.

<details markdown="1"><summary>Show the answer</summary>

Arguments: `data/claims_small_files service_month 1`.

- **Before:** 1,408 files, about 46 KB each, 63.9 MB in total.
- **After:** 66 files, about 851 KB each (3 per month), 54.9 MB in total.
- **Check:** 3,000,000 rows before and after, and the same total amount (3061752951.79). `identical: true`.

It writes to `<path>_compacted`. Swap the folders only after the check passes. In Delta Lake, `OPTIMIZE` does this transactionally.

</details>
