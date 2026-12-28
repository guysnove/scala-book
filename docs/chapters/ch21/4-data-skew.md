---
chapter: 21
lesson: 4
---

# Data skew

## What is skew?

{{sim skew}}

A stage isn’t finished until its last task is, so a stage is as slow as its slowest task. Skew is when one task gets much more data than the others. It comes from partitioning by key: a hot key, such as a big customer, a default value like unknown, or null, makes one partition far larger. The other cores finish and sit idle while one task grinds on. On a cluster, that’s hundreds of idle cores waiting for one. The signature, in our metrics and in the Spark UI, is the maximum task duration and record count far above the median.

## Salt: split the hot key

{{diagram 21-024}}

The classic repair is called salting. Our join key is `provider_id`, and P00001 has over a million claims, all destined for one task. We add a salt: a random number from zero to seven on every claim. The join key becomes `provider_id` and salt, so the hot provider’s claims split into eight groups of about 130,000, which can hash to different partitions. “Can”, because eight salts do not always land in eight different places: two of them may share a partition. Measure where they land. The other side must match every salt, so each provider row is copied eight times, once per salt. The small side grows eightfold, the hot key’s work is spread over eight tasks, and the join result is exactly the same.

{{spark 21/Skew | The program asks each partition how many rows it holds, before and after salting. Change the 8 to 2 or 32, and compare the largest partitions.}}

{{code 21/skew/src/main/scala/perf/Skew.scala 10-39}}

`salted` takes both sides and the number of salts. Claims get a salt column: rand, with a fixed seed, times n, cast to an integer. Providers get one row per salt, by exploding a sequence from zero to n minus one. Then join on `provider_id` and salt, and drop the salt. To see the problem first, plain switches off adaptive query execution, which re-plans queries at run time, and sets the automatic broadcast threshold to minus one, as if providers were too big to broadcast. That’s the situation with a large dimension table, millions of rows.

## Four ways to join

{{code 21/skew/src/main/scala/perf/Skew.scala 40-59}}

Four runs of the same report: claims and paid per region. One: a plain sort merge join, skewed. Two: the salted join, with eight salts. Three: the plain join again, with adaptive query execution and its skew join optimization switched on. Its thresholds default to 256 megabytes and five times the median, made for big clusters; our data is small, so we lower them: a partition is skewed if it’s over 4 megabytes and twice the median. And four: a broadcast join, with the broadcast hint on providers.

{{output 21-027}}

First, the keys per shuffle partition: seven partitions of about a quarter of a million, and partition 7 with 1.27 million. Then run 1’s stages. Stage 4: 12 tasks reading the claims and shuffling 24 megabytes. Stage 5: the providers, one task. Stage 6 is the join: eight tasks, median 1.1 seconds and 256,000 records, but one task had 1.27 million records, five times as many. (The slowest task, with 4 seconds, was a different one; the Spark UI shows why, later in this chapter.)

{{output 21-028}}

Run 2, salted. The join stage, 15: the largest task now has 505,000 records, and the median 380,000. Better balanced, though not perfect: eight salts hashed into eight partitions sometimes share one. The price: 35 megabytes shuffled instead of 24, from the extra salt column and the copied providers. Run 3, AQE. The join stage now has ten tasks, not eight: at run time, AQE saw partition 7 was skewed and split it into three, each joined with a copy of the matching provider rows.

Largest task: 531,000 records, 1.2 seconds. No code change at all. Notice also the stages with a single task: AQE coalesced the tiny partitions after the join into one.

{{output 21-029}}

Run 4, broadcast. No join stage at all: the 2,000 providers were sent whole to every executor, so each of the 12 tasks reading claims joins its own rows as it reads them. No shuffle of claims, so no skew is possible. The summary. Sort merge, skewed: 12.4 seconds, slowest task 4 seconds. Salted: about 12 with more shuffle; on this run the slowest stage was actually the map side, the timing noise of a shared machine. AQE: 6.9. Broadcast: 3.4, and zero bytes shuffled. And all four gave exactly the same answer, the same six rows, which the program checks. Correctness first, then speed.

## Which repair, and when?

| Repair | Good for | Price |
|---|---|---|
| broadcast the small side | one side fits into memory | memory on every executor |
| AQE | sort-merge joins; on by default | limits made for large data; only joins |
| salting | two large sides, windows, lists | more shuffle, harder code |
| treat the hot key separately | one or two known keys | two ways, then a union |
| repair the data | null or default values as keys | filter them out |

Which fix, when. If one side fits in memory, broadcast it: simplest and fastest. For sort merge joins, AQE’s skew join is on by default since Spark 3.2, but its thresholds suit large data, and it only handles joins. Salting works where AQE can’t: joins of two big sides, window functions, aggregations that can’t combine; independent exercise A applies it to a window.

If you know the one or two hot keys, process them separately and union the results. And often the best fix is in the data: if the hot key is null or a default like unknown, those rows probably shouldn’t be joined at all.

## Broadcast strategies

{{output 21-030}}

The two physical plans. `SortMergeJoin`: both sides go through an Exchange, hash partitioning by `provider_id` into eight partitions, then a Sort, then the `SortMergeJoin`. Two shuffles and two sorts. `BroadcastHashJoin`: only one side, the providers, goes through a `BroadcastExchange`: it’s collected to the driver, built into a hash table, and sent to every executor. The claims side has no Exchange at all: it’s scanned, filtered, and probed against the hash table in the same stage. `BuildRight` means the right side, providers, is the one that’s built.

### Four kinds of join

| Join | What is shuffled | When Spark takes it | Watch out |
|---|---|---|---|
| broadcast hash join | neither side | one side is below 10 MB, or you ask with `broadcast` | a “small” side that has grown |
| shuffle hash join | both | one side is much smaller | each partition must fit into memory |
| sort-merge join | both, and sorted | two large sides | skew |
| broadcast nested loop | one side is copied | no `===` in the condition | compares every row with every row |

Broadcast strategies and the other join types. Broadcast hash join: no shuffle of the big side. Spark picks it automatically when one side’s estimated size is under the `autoBroadcastJoinThreshold`, 10 megabytes by default, or when you hint it. The risk is memory: a dimension that grew to gigabytes, broadcast to every executor. Shuffle hash join shuffles both sides but builds a hash table instead of sorting.

Sort merge join is the default for two large sides, and the one that suffers from skew. And broadcast nested loop join, when there’s no equality in the condition: every row against every row. We met it in Chapter 12. AQE can also switch a sort merge join to a broadcast at run time, when a side turns out small after filtering.
