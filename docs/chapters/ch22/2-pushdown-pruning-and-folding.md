---
chapter: 22
lesson: 2
---

# Pushdown, pruning and folding

## Three rules at work

{{sim catalyst}}

Catalyst’s rules, one at a time. First, the filter `amount > 10 * 100 AND true`: `ConstantFolding` and boolean simplification. Second, a filter written after a join, on a claims column and a providers column: predicate pushdown. Third, a group by needing two columns: `ColumnPruning`.

{{code 22/catalyst/src/main/scala/opt/Rules.scala 10-40}}

{{output 22-011}}

Folding. In the analyzed plan: `amount > cast(10 * 100)`, and `true`. In the optimized plan: `amount > 1000`, and `isnotnull`. The multiplication was done once, at planning time, instead of 3 million times, and the true disappeared. Pushdown. As written, the filter sits above the join. After optimization, the region condition is on the providers scan’s data filters, and the service date condition on the claims scan, both before the join. Pruning: the group by’s scan reads exactly two columns, amount and category, out of nine. You didn’t ask for any of this; Catalyst does it to every query.

{{spark 22/Plans | Print the plan that you wrote and the plan that Catalyst made of it. In the last plan, the filter on the date is hidden in a UDF.}}

## Skip parts of a file

{{diagram 22-012}}

Pushdown goes one step further than the plan. A Parquet file is divided into row groups, and each row group records the minimum and maximum of every column. When a filter is pushed into the Parquet reader, it compares the filter with each row group’s statistics, and skips the groups that can’t contain a match, without decompressing them.

In the first file of the diagram, a filter for 1 October reads only one group. That only works if the data is clustered: if dates are scattered randomly, every row group’s range covers the whole year, and nothing can be skipped. Hence our sorted copy. Sorting or clustering by a column you filter on is how you make pushdown pay.

{{code 22/catalyst/src/main/scala/opt/Rules.scala 28-44}}

Now we measure, with a small benchmark harness. A one day filter on the sorted copy, with Parquet filter pushdown on and then switched off. And column pruning: a sum of the amount, against the same sum in a query that also touches every column, so nothing can be pruned.

## Measure honestly

{{code 22/catalyst/src/main/scala/opt/Metrics.scala 41-51}}

The harness, `Bench.run`, follows three rules of benchmarking. Warm up first: the first run pays for class loading and just-in-time compilation, as you saw in Chapter 21. Repeat: three measured runs. And report the minimum and median, not a single number, keeping the metrics of the median run. Same machine, same data, same sink, and change one thing at a time.

{{output 22-015}}

Pushdown on: 13,966 rows read. Off: all 3 million. 215 times fewer rows. But look at the time: 1.8 seconds against 1.4, within noise, even slightly the wrong way. At this size, 64 small tasks of overhead dominate; the rows saved are a few megabytes. The counts tell you the mechanism works; at terabyte scale, those skipped rows are the time.

Report what you measured, not what you expected. Pruning: summing one column took a median of one and a half seconds; touching all nine, 9.7. More than six times slower. The second query reads all the columns, and it also does more with them: it converts values to text, joins them and measures them. So the 9.7 seconds are the price of all that together. To know the price of reading alone, you would measure each part separately. And at the end, Spark’s own accounting of rule executions in this program: `ColumnPruning` was effective 13 times out of 92 runs, pushdown twice, constant folding ten times.
