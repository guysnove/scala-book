---
chapter: 21
lesson: 8
---

# Project: fix a skewed pipeline

## A slow pipeline

You inherit a pipeline: a monthly report for 2026, claims and paid per month, region and network. It runs, it gives the right answer, and it’s slow. Your job: find out why, repair it, and prove the answer didn’t change. Three rules. Measure before changing anything. Make each change for a reason you can name. And compare the outputs, row for row, at the end. A faster pipeline with a different answer isn’t an optimization, it’s a bug.

{{code 21/skew/src/main/scala/perf/Pipeline.scala 20-50}}

The slow version, with each problem numbered in the comments. Session settings first: someone turned off adaptive query execution during an incident last year, and set the broadcast threshold to minus one after an out of memory error once. Settings like these outlive their reasons. Then: one, it reads the flat claims folder, all 22 months, with no layout to prune. Two, `repartition(200)`, because “more partitions must mean more parallel”.

Three, a sort merge join on the skewed `provider_id`. Four, a count for the log, which is a separate action: the whole join runs twice. Five, count distinct of `claim_id`, a unique key, so an ordinary count gives the same number without an extra aggregation step. Six, the write, partitioned by month, from eight tasks, each writing a file into every month it holds.

{{output 21-054}}

The slow pipeline: 58 seconds, four jobs, 13 stages, 461 tasks, 98 megabytes shuffled. In its heaviest stage the largest task read 580,000 records against a median of 117,000: the skewed join, five to one. And the output: 90 rows in 54 files.

{{code 21/skew/src/main/scala/perf/Pipeline.scala 51-68}}

The fixed version. The session uses the defaults: AQE on, and a ten megabyte broadcast threshold. One: read the folder partitioned by month, with a filter on the partition column, so only the ten folders of 2026 are read. Two and three: no repartition, and a broadcast join, so the claims are never shuffled and the skewed key costs nothing. Five: `COUNT(*)`. Four: the result is tiny, 90 rows, so we cache it, and count the reported rows by summing its claims column, instead of re-running the join. And six: repartition the result by month before writing, one file per month.

{{output 21-056}}

The fixed pipeline: 22 seconds instead of 58. 39 tasks instead of 461, and practically nothing shuffled: the only shuffle left is the 90 row result being arranged by month. More jobs, nine, because caching and the small result’s actions each run a short job; jobs aren’t the cost, data movement is. The heaviest stage is now even: largest task 139,000 records, median 139,000. Ten files, one per month.

{{output 21-057}}

And the proof. 90 rows from each. `exceptAll` in both directions, which also respects duplicates: zero rows only in slow, zero only in fast. The reports are identical, to the cent. Here are the first six rows: January, by region and network.

## What each repair removed

| Problem | Repair | What is gone |
|---|---|---|
| reads 22 months | folders by month, and a filter | 12 of 22 months are never read |
| `repartition(200)` | deleted | a full shuffle, and 200 tiny tasks in two stages |
| a sort-merge join on a skewed key | broadcast 2,000 providers | the shuffle, and the skew |
| `count()` runs the join again | count from the small result in the cache | a second full run |
| `countDistinct` of a key that is unique | `count(*)` | an extra step |
| every task writes into every month | `repartition` by month before writing | 44 small files |

Each fix, and what it removed. Partition pruning: 12 of 22 months never read. Deleting repartition 200: a full shuffle and hundreds of tiny tasks. Broadcasting providers: the join shuffle, and the skew with it. Counting from the small result: a second full run of the join. `COUNT(*)` for a unique key: an extra aggregation step. And repartitioning by month before writing: 44 small files. We changed all six at once here, for time. On a real system, change and measure them one at a time, so you know which change did what, and which ones didn’t matter.
