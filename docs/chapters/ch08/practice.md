---
chapter: 8
---

# Practice for chapter 8


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-totals}}

## Guided exercises

### 1. Partitions become files

Write 1,000,000 rows with `spark.range(0, 1000000, 1, parts)` for `parts` = 4 and 16 to `data/parts-4` and `data/parts-16`. Count the `part-` files and their average size. Predict first.

<details markdown="1"><summary>Show the answer</summary>

```
 4 partitions ->  4 files, average 2,170 KB each
16 partitions -> 16 files, average 542 KB each

```
There is always one file per partition. Thousands of tiny files are the "small files problem".

</details>

### 2. Read the Spark UI yourself

`sbt "runMain fundamentals.Distributed local[2] 120"` and open http://localhost:4040 while it waits. Find: the number of jobs; the stage with the most input; its tasks and their locality level; its shuffle write. Explain why the shuffle write is so small.

<details markdown="1"><summary>Show the answer</summary>

4 jobs.

- Stage 0 read 257.7 MiB in 3 tasks, all `PROCESS_LOCAL`.
- Its shuffle write was only 1,525 B (18 rows). Spark sums within each partition before the shuffle (a partial `HashAggregate`), so only the partial totals cross the network.

</details>

### 3. More slices than slots

`parallelize(1 to 12, 6)` on `local[3]`: print each partition’s records and its task. How many tasks? How many run at once? Repeat with `local[1]`.

<details markdown="1"><summary>Show the answer</summary>

```
partition 0: 1, 2 on task 0.0 in stage 0.0 (TID 0)
…
partition 5: 11, 12 on task 5.0 in stage 0.0 (TID 5)

```
There are 6 tasks, and at most 3 run at the same time on `local[3]`; on `local[1]` they run one at a time.

</details>

### 4. How many failures can a job survive?

With `master("local[2,3]")`, make partition 2 fail on its first 2 attempts, then on its first 3. What happens each time? Find "failed 3 times" in the message.

<details markdown="1"><summary>Show the answer</summary>

```
failing 2 time(s): total = 500500
failing 3 time(s): JOB FAILED - Job aborted due to stage failure: Task 2 in stage 0.0 failed 3 times, most recent failure: Lost task 2.2 in st…

```

</details>

## Independent exercises

### A. Do the arithmetic

Print how long it takes just to read 1, 10 and 100 TB at 500 MB/s per machine with 1, 10, 100 and 1,000 machines.

<details markdown="1"><summary>Show the answer</summary>

| data | 1 machine | 10 | 100 | 1,000 |
|---|---|---|---|---|
| 1 TB | 33.3 minutes | 3.3 minutes | 20.0 seconds | 2.0 seconds |
| 10 TB | 5.6 hours | 33.3 minutes | 3.3 minutes | 20.0 seconds |
| 100 TB | 2.3 days | 5.6 hours | 33.3 minutes | 3.3 minutes |

</details>

### B. Top accounts

With a DataFrame, the 5 accounts with the highest total amount in the 6,000,000-row dataset, with their counts.

<details markdown="1"><summary>Show the answer</summary>

```
+-------+--------+------------+
|account|   total|transactions|
|NW-5483|331188.0|        1200|
|NW-4966|331176.0|        1200|
|NW-4449|331164.0|        1200|
|NW-3932|331152.0|        1200|
|NW-3415|331140.0|        1200|

```
The totals are evenly spread because the generator produces regular, synthetic values.

</details>

### C. Two sizes

Generate 1,000,000 rows; time `SingleMachine stream` and `Distributed local[2]`. Compare with the 6,000,000-row results. Which grows faster, and why?

<details markdown="1"><summary>Show the answer</summary>

| rows | plain Scala stream | Spark local[2] |
|---|---|---|
| 1,000,000 | 0.9 s | 11.6 s |
| 6,000,000 | 2.5 s | 19.2 s |

Plain Scala’s time grows roughly in proportion to the data. Spark’s time is mostly fixed overhead at these sizes: 6× the data took less than 2× the time. On one two-core machine plain Scala still wins. Spark’s advantage appears when the work is divided across many machines, or when the data doesn’t fit on one.

</details>
