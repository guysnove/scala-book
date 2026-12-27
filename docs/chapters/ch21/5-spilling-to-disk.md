---
chapter: 21
lesson: 5
---

# Spilling to disk

## When memory is short

Each executor’s heap is divided. About 300 megabytes are reserved; of the rest, a fraction, 60% by default, is shared between storage, for cached data, and execution, for sorts, aggregations, joins and shuffles. Execution memory is shared by the tasks running at the same time: with two cores, each task can use up to about half. When a task’s sort or aggregation buffer doesn’t fit, it doesn’t fail: it sorts what it has, writes it to disk as a spill file, and carries on.

At the end it merges the spill files. Spilling keeps jobs alive, but it costs serialization, disk writes and reads. In the Spark UI it appears as spill, memory and spill, disk, per task. The fixes: more, smaller partitions so each task’s share fits; less data per row; or more memory per core.

## Make it happen

{{code 21/skew/src/main/scala/perf/Spill.scala 1-23}}

On a laptop with small data, nothing spills, so we cause it on purpose. Spill takes `spark.memory.fraction` as an argument: it must be set when the session starts, so each value is a new JVM. 0.05 gives the tasks about 85 megabytes in all. Then the same work three times: repartition to one, eight and 32 partitions, and sort within each partition by member and date, which needs execution memory for the whole partition.

{{output 21-035}}

With 0.05 and one partition: one task sorting 3 million rows, 10.3 seconds, and 89 megabytes spilled to disk. Eight partitions: still spilled, 92 megabytes in total, because each of the two running tasks had only about 40 megabytes. 32 partitions: each task’s slice fits, nothing spilled, and it was the fastest, 13 seconds against 19.

{{output 21-036}}

And with the default, 0.6: nothing spills in any of the three. But look at one partition: the single task still took 7.9 seconds, on one core, while the other did nothing. More memory removes the spill; only more partitions remove the bottleneck. Spill and skew often appear together: the skewed task is the one whose data doesn’t fit.
