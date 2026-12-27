---
chapter: 22
lesson: 3
---

# Statistics and join strategies

## Statistics and cost-based optimization

### Rules, and costs

| Rules (always on) | Costs (CBO, you switch it on) |
|---|---|
| change a plan into an equal, cheaper one | choose between several good plans |
| pushdown, pruning, folding | the order of joins, the kind of join |
| need to know nothing about the data | need statistics about the data |
| almost always a win | only as good as the statistics |

Two kinds of optimization. The rules we just saw rewrite a plan into an equivalent, cheaper one, and need no knowledge of the data. Cost based optimization chooses between alternatives, such as which tables to join first, or which side to broadcast, by estimating their cost. That needs statistics: row counts, and per column minimum, maximum and distinct counts. Without statistics, Spark estimates from file sizes. CBO is off by default, and it’s only as good as the statistics you give it.

### Collect statistics

{{code 22/catalyst/src/main/scala/opt/Stats.scala 10-40}}

Statistics live in the catalog, so we save the three datasets as tables in a database called lake, using the Hive metastore from earlier chapters. Then ANALYZE TABLE, compute statistics for all columns, on each. And switch on CBO and its join reordering. The query: claims joined to members born before 1950 and to providers in the North region.

{{output 22-018}}

Without statistics, every estimate comes from file sizes. Claims: 243 million bytes, rows unknown. And the filters don’t change the estimate: members born before 1950 is estimated at the size of all members. The joins’ estimates are products of the inputs, absurd numbers, like 10¹⁷ bytes. The planner still works, because the dimensions are small anyway, but it’s guessing. `DESCRIBE TABLE EXTENDED` for providers says 19,937 bytes and zero rows. Zero means unknown: saving the table recorded its size, not its row count.

{{output 22-019}}

After analyze: providers, 2,000 rows. And column statistics for birth year: minimum 1940, maximum 2009, no nulls, and 73 distinct values. The true number is 70; distinct counts are approximate, computed with a sketch, which is why they’re cheap. No histogram: by default, Spark assumes values are spread evenly between minimum and maximum. Histograms can be switched on, with `spark.sql.statistics.histogram.enabled`, at extra cost when analyzing.

{{output 22-020}}

With CBO on, every operator has a row count. Members born before 1950: estimated 7,247, from minimum, maximum and uniformity: ten years out of a range of 69. The truth is 7,149. North providers: 400, exactly right. But the top join: 486,000 rows estimated. The real query produces 71,694, the sum of the three rows at the bottom. Join estimates compound the errors of everything below them.

And the join order: with CBO off and on, the same order, members first, then providers. CBO looked at the alternatives and kept the order we wrote, because both dimensions are small and broadcast either way. Reordering matters when you join many tables and the written order puts a big, unselective join first. So: analyze your important tables, especially after big loads; check estimates against reality; and don’t expect CBO to rescue a small query.

## Join strategies

### Three ways to join

| | Broadcast hash join | Shuffled hash join | Sort-merge join |
|---|---|---|---|
| the large side | stays where it is | is shuffled | is shuffled and sorted |
| the small side | is copied to every executor | is shuffled, then put into a hash table | is shuffled and sorted |
| memory | the whole small side, everywhere | one partition of it | little; can use the disk |
| best when | one side is small | one side is medium | both sides are large |

In a broadcast hash join, the small side is collected, built into a hash table, and a copy is sent to every executor. Each task streams its own partition of the big side past the table. Nothing big moves. A sort merge join: both sides are shuffled by the join key, so matching keys meet in the same partition; each side is sorted; then the two sorted streams are merged, like zipping two sorted lists.

It works for any size, and sorted data can spill to disk, but it shuffles and sorts everything. A shuffled hash join sits in between: both sides shuffled, but the smaller side of each partition built into a hash table instead of sorting. Faster than sorting when it fits in memory; risky when it doesn’t.

### One join, five ways

{{code 22/catalyst/src/main/scala/opt/Joins.scala 12-34}}

The same join, claims to members, five ways, with AQE off so we see the static choice. No hint; the broadcast, merge and shuffle hash hints; and the automatic broadcast threshold set to minus one. And a join with no equality at all: claims into amount bands, by a range condition.

{{output 22-023}}

No hint: Spark chose a `BroadcastHashJoin` by itself, because members, a quarter of a megabyte, is under the ten megabyte threshold. 12 seconds, but that was the program’s first query, with a cold JVM; the broadcast hint, the same plan, took eight. Both shuffled nothing. The merge hint forced a `SortMergeJoin`: 34 megabytes shuffled, 14 seconds.

Shuffle hash: the same shuffle, no sort, 8.4. Threshold minus one: sort merge again, 7.2. Timings of single runs on a busy machine overlap; the shuffle bytes don’t. All five gave the same answer. And the non equi join: a `BroadcastNestedLoopJoin`, every claim compared with every band, fine for three bands, disastrous for 3 million.

### Tell Spark what to do

| You write | Spark does | When |
|---|---|---|
| `broadcast(df)`, or `/*+ BROADCAST(t) */` | broadcast hash join | you know that a side is small |
| `hint("merge")` | sort-merge join | both sides are large |
| `hint("shuffle_hash")` | shuffled hash join | one side is medium |
| `spark.sql.autoBroadcastJoinThreshold` | the limit for a broadcast, 10 MB | raise it with care; -1 switches it off |

The hints, in DataFrame and SQL form. Broadcast, when you know a side is small and the estimates don’t. Merge, for two large sides. Shuffle hash, when one side is moderate. Shuffle replicate nested loop, almost never. And the settings: the auto broadcast threshold, 10 megabytes by default. Raise it carefully: a broadcast table is held in memory by the driver and every executor. Hints are a last resort: they override the optimizer forever, even after the data changes. Statistics, and AQE, are usually better.
