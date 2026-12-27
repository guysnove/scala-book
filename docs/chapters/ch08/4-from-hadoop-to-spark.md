---
chapter: 8
lesson: 4
---

# From Hadoop to Spark

## Hadoop, HDFS and MapReduce

### Where it all came from

| Year | What happened |
|---|---|
| 2003 | Google publishes its paper on the Google File System |
| 2004 | Google publishes MapReduce (Dean and Ghemawat) |
| 2006 | Hadoop: open-source HDFS and MapReduce |
| 2009–2010 | Spark starts at UC Berkeley’s AMPLab, and becomes open source |
| 2014 | Spark becomes a top-level Apache project, with version 1.0 |
| now | Spark 4.x; this book uses Spark 4.2.1 with Scala 2.13 |

A little history, because it explains the design. In 2003, Google published a paper describing its distributed file system. In 2004, the MapReduce paper: a simple way to process huge data sets on thousands of ordinary machines. Open-source developers rebuilt both ideas as Hadoop, developed largely at Yahoo, and it spread everywhere. Spark started in 2009 at the University of California, Berkeley, to fix MapReduce’s biggest weakness, and was open sourced in 2010. It became a top level Apache project in 2014. Today’s Spark is version four; this book uses 4.2.1, with Scala 2.13.

### HDFS: one file on many machines

{{diagram 08-026}}

HDFS, the Hadoop Distributed File System, stores a big file across many machines. A 400-megabyte file is split into blocks, 128 megabytes by default; the last block is smaller. Each block is stored on several `DataNodes`, three by default. That’s replication: data survives the loss of machines, and tasks can run on any node that holds a copy, which gives the scheduler choices for data locality.

A `NameNode` keeps the map of which blocks are where. If a `DataNode` dies, its blocks still exist twice elsewhere, and HDFS copies them again to restore three replicas. Cloud object stores, like Azure’s, play this role today: you’ll use them in the Azure chapters. And notice: Spark read our CSV folder in three input partitions, because it also splits files into chunks of about 128 megabytes.

### MapReduce: map, shuffle, reduce

{{diagram 08-027}}

MapReduce processes data in fixed phases. Input splits: pieces of the files. Map: a function you write, applied to every record, producing key-value pairs, like category and amount. Shuffle and sort: all pairs with the same key are brought together, across the network: the shuffle you just saw. Reduce: a function you write, combining all values for a key, like a sum.

And the output is written to HDFS. The weakness: every MapReduce job writes its result to disk, and the next job reads it back. Real pipelines chain many steps, and machine learning repeats the same step many times, so most of the time goes to disk input and output.

### YARN: share one cluster

{{diagram 08-028}}

One more Hadoop piece you’ll meet: YARN, which stands for Yet Another Resource Negotiator. It’s Hadoop’s cluster manager. A `ResourceManager` schedules the whole cluster. A NodeManager on each machine starts and watches containers: slices of a machine’s CPU and memory. A Spark application on YARN gets a container for its driver, and containers for its executors, alongside containers for other applications. So one cluster is shared by many applications and teams. Kubernetes plays the same role in modern cloud platforms.

### Where Spark can run

| `master` | Where | Used for |
|---|---|---|
| `local`, `local[2]`, `local[*]` | one Java process on your computer; threads are the task slots | learning and testing; this book |
| `spark://host:7077` | Spark’s own cluster manager | simple clusters |
| `yarn` | a Hadoop cluster | a company’s own data center |
| `k8s://https://…` | Kubernetes | the cloud |
| (managed for you) | Azure Databricks and similar services | the cloud chapters of this book |

Where can Spark run? The setting called `master` decides. The same Scala code runs on all of them: only the master and the resources change.

## From MapReduce to Spark

### Spark and MapReduce

|  | Hadoop MapReduce | Apache Spark |
|---|---|---|
| between two steps | write to disk, read back | stay in memory when possible |
| what you can write | map and reduce only | dozens of operations: `map`, `filter`, `join`, `groupBy`, … |
| languages | Java, with much code | Scala, Java, Python, R, SQL |
| planning | you chain the jobs by hand | plans the whole job, and improves the plan |
| kinds of work | batch only | batch, SQL, streaming, machine learning |
| when something fails | runs tasks again; data is copied on disk | runs tasks again, from the lineage |

Spark versus MapReduce. Between steps, MapReduce writes to disk; Spark keeps intermediate data in memory when it can, which for multi-step and iterative jobs can be dramatically faster. MapReduce offers map and reduce; Spark offers dozens of operations. Spark has concise APIs in several languages, including Scala, its native language, and SQL.

Spark builds a plan of the whole job and optimizes it before running anything, which you’ll study in the coming chapters. And Spark handles batch, SQL, streaming and machine learning in one engine, with fault tolerance through lineage. Spark didn’t replace everything in Hadoop: it often runs on Hadoop’s YARN, reading from HDFS. It replaced MapReduce as the processing engine.

### The parts of Spark

| Part | What it does |
|---|---|
| Spark Core | tasks, scheduling, memory, recovery; and RDDs, the original interface |
| Spark SQL | DataFrames, Datasets and SQL, with an optimizer: what you’ll use most |
| Structured Streaming | the same DataFrames, on data that keeps arriving (Chapter 18) |
| MLlib | machine learning on large data |
| Spark Connect | small programs that talk to a Spark server somewhere else |

Spark’s components. Spark Core: the engine itself, scheduling, memory and fault tolerance, with RDDs, the original low level API you just used. Spark SQL: DataFrames, Datasets and SQL, with an optimizer called Catalyst. This is what you’ll use most. Structured Streaming runs the same DataFrame code on data that keeps arriving. MLlib provides machine learning at scale. Spark Connect, since Spark 3.4, lets thin clients send work to a remote Spark. And Spark runs on several cluster managers, or as a managed service in the cloud.

### What Spark is used for

| Use | Example |
|---|---|
| nightly batch jobs | read raw claims or transactions, clean, join, write tables |
| lakehouses | Delta Lake tables with a history and safe changes (Part 3) |
| analysis | SQL over billions of rows |
| streaming | payments as they arrive; a warning within seconds |
| machine learning | training with all the data, not with samples |
| **not** for | data that fits on one machine: plain Scala is simpler and faster |

Typical uses. Batch ETL: extract, transform and load, the nightly cleaning and joining of raw data into curated tables. Data lakes and lakehouses, with Delta Lake, in Part 3. Interactive SQL analytics over billions of rows. Streaming, like flagging suspicious payments within seconds. Machine learning on full datasets. And just as important, when not to use Spark: if the data fits comfortably on one machine, plain Scala is simpler and faster, as our measurements are about to show.
