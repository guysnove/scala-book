---
chapter: 9
lesson: 8
---

# Lineage, recovery and a case study

## Lineage and fault recovery

### What can fail, and what Spark does

| Failure | What Spark does |
|---|---|
| a task throws an exception | retries the task, up to spark.task.maxFailures = 4, then fails the job |
| an executor (or its machine) dies | the cluster manager starts a replacement; its running tasks are re-run elsewhere |
| shuffle files are lost with that executor | FetchFailed → the earlier stage re-runs ONLY the lost map tasks, from lineage |
| cached partitions are lost | recomputed from lineage the next time they’re needed |
| a task is very slow (a straggler) | optional speculation: run a copy elsewhere, keep whichever finishes first |
| the driver dies | the application fails: restart it (cluster mode can supervise it) |

Machines fail. On a cluster of a thousand machines, something fails every day. Here’s what can go wrong, and what Spark does. A task throws an exception: retried, up to four times. An executor dies: the cluster manager starts a replacement, and its running tasks are re-run elsewhere. But that executor also held shuffle files and perhaps cached data.

Those are recomputed from lineage, and only those. A straggler, a task much slower than its siblings, can optionally be copied with speculation. And the one thing lineage can’t save: the driver. It holds the plan and the lineage itself. If the driver dies, the application fails, and must be restarted.

### Crash an executor on purpose

{{code 09/spark-internals/src/main/scala/internals/Recovery.scala 1-28}}

This program crashes an executor in the middle of a job. It is a small job: 400,000 numbers in four partitions, mapped to ten keys. That’s stage zero, the map side, which writes shuffle files. `reduceByKey`, into four partitions: stage one, the reduce side, which reads them. And in stage one, each task sleeps for three seconds.

Then the task for partition one, on its first attempt, calls Runtime `getRuntime` halt. That’s not an exception: it kills the executor’s whole Java process instantly, like pulling the power cable. The crash is simulated, and clearly marked in the code. The executor’s shuffle files are lost with it.

{{output 09-077}}

After a short job to warm up, job one starts, with stages one and two. Stage one, the map side, four tasks; then stage two, the reduce side. Then the crash. Lost executor one: command exited with code one. The task for partition one failed with `ExecutorLostFailure`, and executor one is removed. About five seconds later the master has started a replacement, executor two, on the worker that lost its executor. Next, a reduce task asks for its blocks, and gets a `FetchFailed` error: missing an output location for shuffle zero.

One of the map outputs lived on the dead executor. And here’s lineage at work. Stage one, attempt one, is submitted with just two tasks, not four: the two map outputs that had lived on executor one. Spark re-ran only those partitions, from their recipe. Then stage two, attempt one, with just one task: the only reduce task that still hadn’t finished. And the result: 400,000 values in ten keys, all correct. Job succeeded. Nothing was copied in advance; the recipe was enough.

### What just happened

{{diagram 09-078}}

There were four map outputs, written as shuffle files on the executors’ local disks. Executor one crashed, and the two shuffle files on its disk were gone. Which map outputs were on which executor is an example here; the counts match the run. A reduce task couldn’t fetch its block: `FetchFailed`. That’s the signal that map output is missing.

The DAG scheduler looked up the lineage, re-ran the map stage for only the two missing partitions, and then re-ran only the unfinished reduce tasks. No copies of intermediate data were kept, and no checkpoint was needed. Because inputs don’t change, and every step is a deterministic function, running the recipe again gives exactly the same partition. That’s why Spark asks you to write pure functions.

{{picture 09-078 | The Stages page of the recovery application. Four completed stages and one failed stage. “Stage 1 (retry 1)” has 2 tasks, and “stage 2 (retry 1)” has 1. The reason for the failure is: missing an output location for shuffle 0, partition 3.}}

The `HistoryServer` keeps the record. The stages of the recovery application: notice the stage with a retry, shown as attempt one, with fewer tasks than the original attempt.

{{picture 09-080 | The Executors page. Executor 1 is dead, with one failed task and four completed. Executors 0 and 2 are active.}}

And the Executors page lists every executor the application ever had, including the dead one, with how many tasks each completed and failed. When a job is slow or flaky in production, this is one of the first pages to check.

{{ask 09-082}}

## Case study: sorting 100 TB

### Sort 100 terabytes

Sort Benchmark is a long running competition: sort a huge amount of data as fast as possible. In 2014, a team from Databricks entered Spark in the Daytona `GraySort` category: sort a hundred terabytes, with general purpose software. Spark sorted a hundred terabytes in 23 minutes, on 206 cloud machines. The previous record, set with Hadoop MapReduce, was 72 minutes, on 2,100 machines. Three times faster, with ten times fewer machines. And, importantly, without keeping data in memory: everything went through disk.

### The numbers

|  | Hadoop MapReduce record | Spark, 100 TB | Spark, 1PB (unofficial) |
|---|---|---|---|
| Data | 102.5 TB | 100 TB | 1,000 TB |
| Time | 72 min | 23 min | 234 min |
| Machines / cores | 2,100 / 50,400 | 206 / 6,592 | 190 / 6,080 |
| Reduce tasks | 10,000 | 29,000 | 250,000 |
| Rate per machine | 0.67 GB/min | 20.7 GB/min | 22.5 GB/min |

The numbers, as published by Databricks. Per machine, Spark sorted about 30 times as much data per minute. The team also sorted a full petabyte, a thousand terabytes, in under four hours on 190 machines. There’s no official petabyte category, so that wasn’t a record, just a demonstration. Notice the reduce tasks: 29,000, and 250,000 for the petabyte. A sort is one giant shuffle: every map task sends data to every reduce task. With thousands of tasks on each side, that’s hundreds of millions of shuffle blocks.

### What made it possible

| Change | What it does |
|---|---|
| sort-based shuffle (Spark 1.1) | each map task writes one sorted file and an index. The older way kept one open buffer for every reduce partition, in every task |
| a new network module | copies less, and keeps its memory outside the Java heap, so there is less garbage collection |
| external shuffle service | a separate process hands out the shuffle files, even when an executor is busy or gone |

What made it possible was engineering the shuffle: the exact mechanism we just studied. First, sort based shuffle. The older design kept an open buffer for every reduce partition in every map task: with tens of thousands of reducers, that runs out of memory. The sort based design writes one sorted file and an index, exactly what you saw in our shuffle diagram. It’s still Spark’s design today. Second, a new network layer built on Netty, which moves shuffle blocks with less copying and less pressure on the garbage collector.

The cluster kept every machine’s ten gigabit network link saturated during the reduce phase. Third, the external shuffle service: a separate process on each machine that serves shuffle files, even when the executor that wrote them is busy, or has gone. It’s also what makes dynamic allocation safe on YARN. The lesson for us: at scale, the shuffle is the job. Understanding it is what lets you make Spark fast.
