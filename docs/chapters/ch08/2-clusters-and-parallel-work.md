---
chapter: 8
lesson: 2
---

# Clusters and parallel work

## Nodes, clusters and parallel processing

### Driver, executors, cluster manager

{{diagram 08-008}}

The vocabulary. In Spark, one process, the driver, runs your main program: it plans the work and collects results. A node is one computer in the cluster. On each worker node, Spark starts executors: processes that run tasks, each with its own memory and access to local disk. A group of nodes working together is a cluster.

A cluster manager hands out the machines: Hadoop’s YARN, Kubernetes, or Spark’s own standalone manager. In the cloud chapters, Azure provides this for you. And everything is connected by the network, the slowest part of the system, which is why so much of Spark’s design is about avoiding unnecessary network traffic.

### Split the work

{{sim partitions}}

Parallel processing means splitting work so several workers do it at the same time.  Four workers, each with a quarter of the rows, could ideally finish in a quarter of the time. Ideally, but not quite: their four partial results must be combined, and starting the work has a cost too. Amdahl’s law says the parts that can’t be split limit the total speed up. Spark’s job is to make the splittable part as large as possible, and the rest as small as possible.

### Each executor has its own memory

| One machine | A cluster |
|---|---|
| one memory, which every thread can see | each executor has its own memory |
| the limit is the memory of this machine | the memories of all nodes add up |
| threads share data directly | to share data, it must travel over the network |

Memory changes too. On one machine, every thread can see everything in one memory, and the limit is that machine’s RAM. In a cluster, each executor has its own memory. Together, a hundred executors with 16 gigabytes each give you 1.6 terabytes, more than any single server. But one executor can’t read another’s memory: data that must meet, for a join or a group, has to travel over the network. So Spark keeps data where it’s processed, and lets you cache data that’s reused, in executor memory.

### Keep data in memory with cache

{{code 08/spark-fundamentals/src/main/scala/fundamentals/Caching.scala 1-30}}

This program reads the transactions, keeping just two columns. First, two queries without caching: each one reads and parses the CSV files from disk again. Then cache: mark the dataset to be kept in executor memory. Like transformations, cache is lazy: the first action fills it. And we ask Spark how much memory the cached data uses.

{{output 08-012}}

Without the cache, the first count took ten seconds, which includes the start of Spark, and the second took four, because both read the files. Filling the cache costs a full read: about ten seconds. After that, the same queries take about one second and under one second: several times faster. The two columns occupy 60 megabytes of executor memory, compressed in Spark’s own columnar format. On a cluster, a cached dataset is spread across all the executors’ memory. Cache what you reuse; unpersist when you’re done.

## Partitioning, scaling and locality

### One dataset, many partitions

{{diagram 08-013}}

Partitioning is the key idea. A dataset is one logical thing, but it’s stored and processed as partitions: independent pieces. Here, 6 million rows in eight partitions of about 750,000 rows each. Each partition can be processed separately, in parallel, by a task. Executors run one task per core at a time, taking partitions until all are done. The number of partitions matters: too few, and some cores sit idle; too many tiny ones, and the overhead of scheduling each task dominates.

### Create the data with Spark

{{code 08/spark-fundamentals/src/main/scala/fundamentals/Generate.scala 1-25}}

The test data was made with Spark itself. Every Spark program starts with a `SparkSession`: the entry point. `master("local[2]")` means: run on this machine, with two task slots, one per core. `spark.range` creates the numbers 0 to 6 million, in eight partitions. Each number becomes a synthetic transaction: an id, a date in November, an account, a category and an amount, using Spark’s column functions. And write: each partition is written by its own task, to its own file. `spark.stop()` releases everything at the end.

### A folder with eight files

{{output 08-016}}

The output isn’t one file: it’s a folder, with eight part files, one per partition, and an empty file called `_SUCCESS`, marking that the job finished. This is how distributed systems store data, and how Spark will read it back, in parallel. The first lines show the synthetic data.

### A bigger machine, or more machines?

| Scale up: a bigger machine | Scale out: more machines |
|---|---|
| more cores, more memory, faster disks | ordinary machines, as many as you need |
| simple: the code doesn’t change | needs a framework, such as Spark |
| a hard limit: the biggest machine you can buy | almost no limit: add nodes |
| the price rises steeply | the price rises about in step with the size |
| one machine is one point of failure | the work survives a failing machine |

Two ways to get more power. Vertical scaling, scaling up: buy a bigger machine. It’s simple, with no code changes, but there’s a hard limit, the biggest machine available, the price climbs steeply, and it’s still one point of failure. Horizontal scaling, scaling out: add more ordinary machines. Almost no limit, cost grows roughly in proportion, and losing one machine is survivable. The price is complexity, which is exactly what Spark takes off your hands. In practice you do both: sensible machine sizes, and as many as the job needs.

### Send the program to the data

{{diagram 08-018}}

This idea is called data locality. Suppose block 7 of a dataset is stored on node A. The cheapest plan is to run the task that needs block 7 on node A itself: move the computation to the data. A program is kilobytes; the data may be gigabytes. The expensive plan is to run it on node B, copying the block across the network first. Spark’s scheduler prefers local tasks, and the Spark UI reports the locality level of every task: process local is best, then node local, rack local, and any. You’ll see it in the lesson on your first application.
