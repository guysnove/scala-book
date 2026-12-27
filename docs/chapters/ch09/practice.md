---
chapter: 9
---

# Practice for chapter 9


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Predict jobs, stages and tasks

In `$SPARK_HOME/bin/spark-shell --master spark://localhost:7077 --properties-file spark.conf`:

```scala
val nums = sc.parallelize(1 to 100, 4)
nums.map(_ * 2).filter(_ % 3 == 0).count()
nums.map(n => (n % 5, n)).reduceByKey(_ + _).collect()

```
Before each action, write down: jobs, stages, tasks. Check on http://localhost:4040.

<details markdown="1"><summary>Show the answer</summary>

```
map + filter + count                             jobs 1  stages 1  tasks 4
map + reduceByKey + collect                      jobs 1  stages 2  tasks 8
map + reduceByKey(8) + sortByKey + collect       jobs 2  stages 4  tasks 25

```

- `sortByKey` runs an extra sampling job to choose its range boundaries.
- In spark-shell, `picked.count()` returned 33.
- The reduceByKey job shuffled 872 bytes; you can see this in the UI.

</details>

### 2. Turn the broadcast join off

```
SUBMIT --class internals.Pipeline target/scala-2.13/spark-internals_2.13-1.0.jar
SUBMIT --conf spark.sql.autoBroadcastJoinThreshold=-1 --class internals.Pipeline target/scala-2.13/spark-internals_2.13-1.0.jar

```
Compare the stage tables: how many stages read the sales data, how much is shuffled, and which join appears in the SQL plan?

<details markdown="1"><summary>Show the answer</summary>

| | broadcast (default) | `autoBroadcastJoinThreshold=-1` |
|---|---|---|
| Shuffle write of the stage that scans the sales | 7.7 KB | 33.0 MB |
| Join | BroadcastHashJoin | SortMergeJoin (Exchange + Sort on both sides) |

</details>

### 3. Fewer cores

`SUBMIT --total-executor-cores 1 --class internals.Scheduling …jar 8`. Predict the time, then explain the timeline.

<details markdown="1"><summary>Show the answer</summary>

`8 tasks on 1 executor(s) with 1 core each: 16.5 s`. The 8 tasks ran one after another on one slot.

</details>

### 4. Keep executors longer

```
SUBMIT --conf spark.dynamicAllocation.enabled=true --conf spark.dynamicAllocation.shuffleTracking.enabled=true \
       --conf spark.dynamicAllocation.minExecutors=0 --conf spark.dynamicAllocation.executorIdleTimeout=30s \
       --class internals.Allocation target/scala-2.13/spark-internals_2.13-1.0.jar

```
Predict first: are executors removed during the 25-second pause? Are new ones started for burst 2?

<details markdown="1"><summary>Show the answer</summary>

```
burst 1: 6 tasks …  + executor 0 added … + executor 1 added … job 0 ended
idle for 25 s
burst 2: 6 tasks …  job 1 started … job 1 ended

```

- No executors were removed: the 25 s pause is shorter than the 30 s timeout.
- No new executors were needed, so burst 2 did not wait for start-up.
- Burst 2 took about 9 s here, against about 22 s in the 10 s-timeout run, where it had to wait for new executors.

</details>

## Independent exercises

### A. Tasks per executor

Write a `SparkListener` that records, per executor, the number of tasks and their total duration (`onTaskEnd`, `taskInfo.executorId`, `taskInfo.duration`). Use it on `spark.read.option("header","true").csv("data/sales").groupBy("store").count().count()`.

<details markdown="1"><summary>Show the answer</summary>

```
40 stores
executor 0   tasks   4   task time   10.7 s
executor 1   tasks   1   task time    8.5 s

```
Executor 0 took the extra small tasks because it was free first.

</details>

### B. A cheaper average

Average quantity per product (column 3 = product, column 4 = quantity, skip returns) with `groupByKey`, then with `aggregateByKey((0L, 0L))(…)`. Measure the shuffle write of each with a listener (`stageInfo.taskMetrics.shuffleWriteMetrics.bytesWritten`).

<details markdown="1"><summary>Show the answer</summary>

```
groupByKey       16.2 s   shuffle write    364.2 KB
aggregateByKey    3.2 s   shuffle write     15.8 KB
same answer: true; P002 average 2.000

```
`aggregateByKey` sends one (sum, count) pair per product per partition, not every value.

</details>

### C. Find the straggler

`sc.parallelize(0 until 2000000, 8).map(i => (if (i % 10 != 0) "BIG" else s"k${i % 99}", i.toLong))`, then `groupByKey(8)`. Record task durations and `shuffleReadMetrics.recordsRead` per task. Which task is slow, and why? How would you fix it?

<details markdown="1"><summary>Show the answer</summary>

```
stage 1: 8 tasks, task time min 206 ms, median 586 ms, max 8,081 ms
   partition 0:  8,081 ms, 1,824,242 records read
   partition 1:  1,388 ms,    24,242 records read

```

- Partition 0 got the "BIG" key, which holds 90% of the data. One task does most of the work while the others wait.
- Fixes:
  - Combine before the shuffle, with `reduceByKey`/`aggregateByKey`.
  - Salt the hot key: add a random suffix, aggregate, then aggregate again.
  - With DataFrames, AQE’s skew-join handling.

</details>
