---
chapter: 8
lesson: 5
---

# Your first Spark application

## The build file

{{code 08/spark-fundamentals/build.sbt 1-19}}

The build file is short. One dependency: spark sql, version 4.2.1, for Scala 2.13. It brings in Spark Core too, and all of Spark’s own dependencies. fork: run the program in its own Java process, which Spark needs. And Java options for that process: memory, and four `--add-opens` flags. Spark 4 on Java 17 or later needs access to a few internals of the Java runtime; without these lines it fails at start up.

## Less noise

{{code 08/spark-fundamentals/src/main/resources/log4j2.properties 3-8}}

Spark logs a great deal at INFO level. This small file, `log4j2.properties`, sets the level to warnings, so our own output stays readable.

## The same calculation, on Spark

{{code 08/spark-fundamentals/src/main/scala/fundamentals/Distributed.scala 1-26}}

The master comes from the command line: `local[1]` or `local[2]`, that is, one or two task slots on this machine. On a real cluster, the master would be the cluster manager’s address, and the code wouldn’t change. The `SparkSession`, named after the master, so the UI shows which run it is. Reading the CSV folder, with an explicit schema: column names and types. This is a DataFrame: a distributed table.

Chapter 10 covers DataFrames properly; for now, read it like a description of the data. How many partitions did Spark split the input into? Then the calculation: `groupBy` category, sum the amounts and count the rows, ordered by category. One line; no loops, no threads, no network code. And collect, an action: run the job, and bring the six result rows back to the driver to print. Only six rows: always collect small results only.

{{spark 08/FirstSpark | Two numbers from a small table: how many sales, and how much money, for each category. Change the category of a sale, or add one, and run it again.}}

{{output 08-036}}

There are three input partitions, because Spark splits the 260 megabytes into chunks of about 128 megabytes, just like HDFS blocks. The totals match the single machine program exactly: same data, same answer. And the time: about 16 and a half seconds, with one task slot. (The clock starts inside `main`, just before the file is read, so starting Java and Spark is not included.)

{{output 08-037}}

With `local[2]`, the totals are the same, but it took about 19 seconds: not faster, but slightly slower. The Spark UI shows what happened inside.

## See the partitions

{{code 08/spark-fundamentals/src/main/scala/fundamentals/Partitions.scala 1-26}}

This program shows partitions directly, with RDDs, Spark’s lower-level interface. `parallelize` splits 12 numbers into four partitions. `mapPartitionsWithIndex` runs once per partition, and reports which records it received, and which task processed them. Then two transformations, map and filter. Transformations are lazy: nothing runs yet. `toDebugString` prints the lineage: the recipe Spark would use to rebuild the result. And collect, an action, which actually runs it.

{{output 08-049}}

Four partitions of three records, each processed by its own task, numbered 0 to 3, in stage 0. The lineage reads from the bottom: a parallel collection, then map, then filter, with four partitions. And the result is 6, 12, 18, 24. These are the building blocks that every DataFrame operation turns into.

## Reading the Spark UI

### The jobs

{{picture 08-038 | The Jobs page of the Spark UI with four completed jobs. Job 0 took 9 seconds and ran 3 tasks. The other three took 0.1 to 0.3 seconds, with one task each and several skipped.}}

While a Spark application runs, it serves a web interface, the Spark UI, at port 4040. The Jobs page of our run shows four jobs. Each action, and some internal steps, become jobs. Job 0 did the heavy work: three tasks, about nine seconds. The others took fractions of a second, working on tiny intermediate results.

### The stages

{{picture 08-039 | The Stages page. Stage 0 has 3 tasks, 257.7 MiB of input, and a shuffle write of 1,525 bytes. Stages 2, 4 and 7 have one task each. Four more stages were skipped.}}

Jobs are divided into stages, at every shuffle. Stage 0 read the input: 257 megabytes, three tasks. Look at the amount in the column “Shuffle Write”: only 1,500 bytes. Spark summed each partition locally first, so only 18 tiny partial totals crossed the shuffle, not 6 million rows. Later stages read those bytes. Skipped stages are ones whose results Spark could reuse.

### The tasks of one stage

{{picture 08-040 | The details of stage 0. The total time across all tasks is 15 seconds; the stage took 9. A table lists three tasks. Tasks 0 and 1 started at 10:30:14 and took 7 seconds each. Task 2 started at 10:30:21 and took 1 second.}}

Stage 0 in detail. Three tasks, one per input partition, with their input sizes: about 97, 97 and 64 megabytes. Locality level: process local, the best possible. Executor: driver, because in local mode the driver process is also the executor. And at the top: total time across all tasks, 15 seconds, but the stage took only nine: the tasks overlapped.

And look at the launch times. Tasks 0 and 1 launched at the same second: two slots, two tasks in parallel. Task 2 launched seven seconds later, only when a slot became free, and took one second: the first two were slowed by the Java runtime warming up and by the busy machine. That is what parallel work really looks like.

### The executors

{{picture 08-041 | The Executors page. One executor, called driver, has 2 cores, 6 completed tasks and 257.7 MiB of input.}}

The Executors page: one executor, called driver, with two cores, six completed tasks, 257 megabytes of input, and a little shuffle data. On a real cluster, this table would list one row per executor, on many machines.

### The plan

{{picture 08-042 | The plan of the query as a chart, from top to bottom: Scan csv, HashAggregate, Exchange, HashAggregate, Exchange, Sort. Next to the arrows are the numbers of rows: 6,000,000 after the scan and 18 after the first HashAggregate.}}

And the SQL tab shows the plan Spark built for our one line of code. Scan csv: 6 million rows. `HashAggregate`: partial sums within each partition, producing just 18 rows. Exchange: the shuffle. Then the final `HashAggregate`, another exchange to sort, and Sort. Spark planned all of this for us. The next chapters take this diagram apart.
