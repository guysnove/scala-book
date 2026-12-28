---
chapter: 21
lesson: 3
---

# Shuffles

## Narrow and wide transformations

### Narrow stays, wide moves

{{diagram 21-013}}

Narrow and wide transformations. Take three partitions of claims. A narrow transformation, like filter, select or `withColumn`, computes each output partition from exactly one input partition. No data moves: each task works on its own slice, and many narrow steps chain together inside one task. A wide transformation, like `groupBy`, join, distinct or `orderBy`, needs all the rows with the same key in the same place.

Each output partition needs data from every input partition. That movement is a shuffle, and it’s where Spark ends one stage and starts the next: the first stage writes its rows, sorted into buckets by key, and the next stage’s tasks fetch their bucket from every one of them. Count the arrows: 3 × 3 = 9. With 1,000 partitions on each side, there are a million pieces.

### Four queries, four prices

{{code 21/skew/src/main/scala/perf/NarrowWide.scala 8-34}}

Four queries on the claims, each written to noop. Narrow: a filter, a new column, a select. Wide: a group by provider, with a count and a sum. Wide: a group by that collects every amount into a list. And a global sort, by amount.

{{output 21-015}}

The narrow query: one stage, 12 tasks, nothing shuffled. `groupBy` with a sum: two stages, 20 tasks, 12 reading the files and eight after the shuffle, our shuffle partitions setting. It shuffled only half a megabyte. `groupBy` with `collect_list`: also two stages, but 13 megabytes shuffled, 26 times more, and slower. And the sort: two jobs and three stages, with 90 megabytes shuffled. Why two jobs? A global sort uses range partitioning: Spark first runs a small job to sample the data and choose the range boundaries, then sorts. A sort moves every row, so it shuffled about twice the size of the compressed input.

## Shuffle read and write

### Why a sum is cheap

{{output 21-016}}

Why was the sum so cheap? Both queries with `groupBy` read 3 million rows on the map side, and both shuffled only 24,000 rows: 12 map tasks × 2,000 providers. Spark aggregates on the map side first: each task sums its own rows per provider, and only those partial results cross the shuffle. `collect_list` does the same, but its partial result is the list itself, so every amount still travels: 13 megabytes instead of half a megabyte.

In the plan you can see it: a `HashAggregate` with partial count and partial sum, then the Exchange, hash partitioning by `provider_id` into eight partitions, then the final `HashAggregate`. The Exchange is the shuffle. When you read a plan, look for Exchange first.

### Inside the shuffle

{{diagram 21-017}}

What a shuffle does, physically. The map tasks of the first stage compute their rows, aggregating partially where they can. Shuffle write: each map task sorts its output by target partition and writes it to local disk, as a data file and an index file saying where each partition’s block begins. Even in memory-rich clusters, shuffle data goes through disk. Shuffle read: each reduce task fetches its own block from every map task’s output, over the network when they’re on other machines.

Then it merges them and does the final work: the aggregate, or the join. So a shuffle costs serialization, disk writes, network transfer and disk reads, all before the next stage can finish. And because shuffle files sit on executors’ disks, losing an executor means recomputing them: that’s the fetch failures in the Facebook case study.

### How to move less

| Operation | What moves | Better |
|---|---|---|
| `filter`, `select`, `withColumn` | nothing | do them first |
| `groupBy` with `sum`, `count`, `max` | only partial results | prefer these |
| `groupBy` with `collect_list`, exact distinct counts | every value | add up first; `approx_count_distinct` |
| `join` of two large sides | both sides, all rows | broadcast the small side; filter first |
| `orderBy` | every row, and a small extra job | `sortWithinPartitions`, if that is enough |
| `repartition(n)` | every row | only with a good reason |

A summary of network overhead. Narrow operations move nothing, so do them early: filter rows and select columns before anything that shuffles. Aggregates like sum, count and max move only partial results. `collect_list` and exact distinct counts move every value: aggregate first if you can, or use an approximate distinct count. A sort-merge join moves both sides entirely: broadcast the small side instead, as we’ll measure.

A global sort moves every row and runs a sampling job: if you only need order within each partition, say for writing sorted files, `sortWithinPartitions` moves nothing. And repartition moves every row; it has to be worth it. Which brings us to repartition and coalesce.

## Repartitioning and coalescing

### repartition and coalesce

| `repartition(n)`, or by a column | `coalesce(n)` |
|---|---|
| a full shuffle: every row moves | no shuffle: neighbors are joined |
| more or fewer partitions | only fewer |
| even sizes, or equal keys together | as uneven as before |
| before a heavy stage | fewer output files after a strong filter |

Two ways to change the number of partitions. `repartition` does a full shuffle: every row moves. It can increase or decrease the count, and gives even sizes, round robin, or partitions by key, so equal keys end up together. `coalesce` merges neighboring partitions without a shuffle, so it’s cheap, but it can only decrease the count, and it can’t fix uneven sizes.

It’s the right tool after a filter that left many nearly empty partitions, or to write fewer files. One trap: coalesce to one also reduces the parallelism of everything before it in the same stage, so a coalesce one at the end of a big job can make the whole job run on one core.

We measure four: repartition to four, coalesce to four, repartition to 24, each from 12 input partitions. And repartition by `provider_id`: hash partitioning, into our eight shuffle partitions. Then we count where the rows went.

{{output 21-021}}

`repartition` four: two stages, 16 tasks, 99 megabytes shuffled. That’s more than double the 45-megabyte input, because the shuffle stores rows in Spark’s own row format, not compressed Parquet. `coalesce` four: one stage, four tasks, nothing shuffled, and the fastest. But look at its records: 750,000 per task, three files’ worth each, read by just four tasks.

`repartition` 24: 36 tasks, the same 99 megabytes; more partitions didn’t make it faster on two cores. Repartition by provider: 20 tasks and 88 megabytes, a little less, since rows are only sent to eight partitions. So: coalesce to reduce cheaply; repartition when you truly need even partitions or keys together.

### A key with too many rows

{{output 21-022}}

And where did the rows go? Hash partitioning sends each provider to partition hash of the id, modulo eight. Seven partitions got between 210 and 270,000 rows. Partition 7 got 1.27 million: P00001’s million, plus its share of everyone else. No setting changes this: all rows with one key must go to one partition, that’s the whole point of partitioning by key. This is data skew. But a frequent key is not always a slow task. A sum adds up locally first, so only a few numbers travel. A broadcast join does not move the claims at all. The trouble comes when all the rows themselves must meet, as in a sort merge join or a window. The next section is about what that costs, and how to fix it.
