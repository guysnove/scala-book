---
chapter: 21
lesson: 2
---

# Partitions and parallel work

## Partitions become tasks

{{sim partcount}}

When Spark reads files, it splits them into partitions, slices it can process independently. Each partition becomes one task of a stage. With two cores, two tasks run at a time; the other ten wait in the queue, and start as soon as a core is free. So parallelism is limited by both: the number of partitions, and the number of cores. 12 partitions on two cores: six waves of two. Two partitions on a hundred cores: 98 cores idle. A good rule of thumb is two to four partitions per core, each between about a hundred megabytes and a gigabyte.

## How many partitions?

{{code 21/skew/src/main/scala/perf/Partitions.scala 12-44}}

First: how many partitions does reading the claims produce? We try two values of `spark.sql.files.maxPartitionBytes`, the largest split Spark will make from input files: the default, 128 megabytes, and four. Then `spark_partition_id`: a function that returns the partition each row is in, so a `groupBy` on it counts the records per partition. And a simple filter, written to noop, with the timeline of its tasks.

{{output 21-010}}

With the default, 12 files became just two partitions. That surprises people. Spark’s rule is: split size is the smaller of `maxPartitionBytes` and the larger of 4 megabytes and the total size divided by the number of cores. 45 megabytes over two cores is about 23, so the 12 small files were packed into two partitions, one per core.

With 4 megabytes, 12 partitions, one per file. We use 4 megabytes for the rest of the chapter, so there’s something to see. And each partition holds exactly 250,000 records: perfectly even, because the files were written evenly. Reading data rarely causes skew. As we’ll see, moving it by key does.

{{output 21-011}}

The task timeline, drawn in text from the task metrics: each row is a task, each hash mark a slice of time. Tasks 0 and 1 start together, one per core. When they finish, two and three start, and so on: six waves of two. Every task read 250,000 records. Notice that the first two took about 1.4 seconds and the rest under one. That’s the JVM warming up: the first tasks pay for class loading and just in time compilation. When you time Spark code, run it twice, and don’t judge a job by its first task.

## Settings for the size of partitions

| Setting | What it decides | Default | Advice |
|---|---|---|---|
| `spark.sql.files.maxPartitionBytes` | the size of the pieces when reading | 128 MB | larger for very large inputs |
| `spark.sql.shuffle.partitions` | partitions after a shuffle | 200 | shuffle size ÷ 100 to 200 MB, or let AQE decide |
| `repartition(n)`, `coalesce(n)` | the number, exactly | | before heavy work, or after a strong filter |
| `maxRecordsPerFile` | rows in each output file | no limit | keeps files from getting too large |

The settings that decide partition sizes. `maxPartitionBytes`, for reading. Shuffle partitions, for everything after a shuffle: 200 by default, whether your shuffle is 10 megabytes or 10 terabytes. A common guideline is the shuffle size divided by about a hundred to 200 megabytes, or let adaptive query execution coalesce small partitions for you, which we’ll see. Default parallelism matters for RDD operations. `repartition` and coalesce set the number explicitly. And the writer option `maxRecordsPerFile` caps the size of output files. In the Facebook case study at the end of the chapter, raising the input split size to 2 gigabytes cut the number of tasks eightfold.
