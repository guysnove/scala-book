---
chapter: 22
lesson: 5
---

# Memory, caching and checkpoints

## Memory, executors, GC and serialization

### The memory of an executor

{{sim memory}}

An executor is a JVM, with a heap. 300 megabytes are reserved for Spark’s internals. Of the rest, a fraction, `spark.memory.fraction`, 60% by default, is Spark’s unified memory. The other 40% is user memory: your objects, UDF data, Spark’s metadata. Unified memory is shared by storage, for cached data and broadcasts, and execution, for shuffles, joins, sorts and aggregations.

The boundary moves: execution can evict cached blocks down to a protected half, storage can borrow what execution isn’t using. With a heap of 2 GB, this is (2,048 − 300) × 0.6 = 1,049 megabytes, which is exactly what our Memory program reports below. Execution memory is then split between the tasks running at once: more cores per executor means less memory per task.

### Settings for executors

| Setting | What it decides | Advice |
|---|---|---|
| `spark.executor.memory` | the heap | together with the cores: memory for each task |
| `spark.executor.cores` | tasks at the same time | often 4 or 5 |
| `spark.executor.instances`, or dynamic allocation | how many executors | dynamic allocation follows the work |
| `spark.executor.memoryOverhead` | memory outside the heap | raise it if containers are killed |
| `spark.driver.maxResultSize` | how much `collect` may bring | keep this limit |

Executor configuration, on a cluster. Executor memory is the heap; executor cores, how many tasks share it. Their ratio is what each task gets. Four or five cores per executor is a common choice: fewer wastes memory on overhead, more makes garbage collection pauses longer. How many executors, fixed or with dynamic allocation. Memory overhead: off-heap memory for the JVM itself, network buffers, and Python workers; when a cluster manager kills containers for exceeding memory, this is usually what to raise.

The memory fractions, rarely worth changing. And the driver: modest memory, and a maximum result size, a guard rail we’ll see in action. In local mode, as here, the driver is the executor, with one two gigabyte heap and two cores.

### Store the same rows in four ways

{{code 22/catalyst/src/main/scala/opt/Memory.scala 13-41}}

Serialization and caching, measured. The Memory program takes the serializer as an argument: Java, the default, or Kryo. It’s fixed when Spark starts, so each is a separate run. With Kryo we also register our classes, so their names aren’t written into every record. Then the same 3 million rows, five columns, stored four ways: a DataFrame cache; a DataFrame persisted to disk only; an RDD of case class objects in memory; and the same RDD in memory serialized. For each, we read Spark’s own storage report: size in memory, size on disk.

{{output 22-031}}

With the Java serializer. Storage memory available: 1,049 megabytes, as calculated. The DataFrame cache: 109 megabytes. DataFrames are cached in a columnar, compressed format, close to Parquet’s density. Disk only: the same 109, on disk. The RDD of case class objects in memory: 800 megabytes, seven times larger. Every value is a Java object with a header, every string a separate object, every decimal a `BigDecimal`. Serialized with Java serialization: 297 megabytes.

{{output 22-032}}

With Kryo: the DataFrame forms are unchanged, because DataFrames use Spark’s own encoders, not the serializer. The deserialized objects, 800 megabytes again. But serialized with Kryo: 135 megabytes, less than half of Java’s. Kryo matters for RDDs of objects, both when caching serialized and when shuffling them; one of the exercises measures the shuffle. For DataFrames, Spark’s encoders already do better.

{{output 22-033}}

Garbage collection. The JVM reclaims memory from objects no longer used; while it does, tasks pause. Keeping 3 million objects alive in a cached RDD and reading them twice: 9.7 seconds, of which 4.2 in GC, summed over the tasks. The same two actions on the DataFrame, without a cache: 2.6 seconds, and a tenth of a second of GC.

That’s the main lesson about GC in Spark: it’s driven by the number of long lived objects. DataFrames keep data in compact binary rows, mostly outside the reach of the garbage collector; RDDs of objects don’t. In the Spark UI’s executors page, GC time above about 10% of task time is shown in red, and that’s the signal to look here.

## Caching and persistence

### Where to keep a result

| Level | Where | Use it for |
|---|---|---|
| `MEMORY_AND_DISK`: `cache()` of a DataFrame | memory, then disk | the normal choice |
| `MEMORY_ONLY` | memory; missing parts are calculated again | small data that you need often |
| `MEMORY_ONLY_SER` | memory, as bytes | RDDs of objects |
| `DISK_ONLY` | the local disk | expensive results that are too big for memory |
| `MEMORY_AND_DISK_2` | two executors | machines that often fail |

`cache` on a DataFrame means memory and disk: kept in memory, and spilled to disk when memory is short. Memory only recomputes evicted partitions instead. The serialized levels store bytes, for RDDs of objects. Disk only, for results that are expensive to recompute but too big for memory. Levels that end in `_2` keep two copies on different executors. And off-heap, which needs off-heap memory configured. Whatever the level, a cache is lazy: nothing is stored until an action runs, and it occupies memory until you unpersist it.

{{output 22-035}}

When does caching pay? A heavy result, claims grouped by member and category, used by three actions. Without a cache, each action recomputes everything: nine jobs, 9 million rows read, 86 megabytes shuffled, 36 seconds. Cached, then used three times: 3 million rows read once, 44 megabytes shuffled, 14 seconds. So cache when a result is reused, and expensive to recompute, and fits. Don’t cache what’s used once: you pay for storing it, it evicts other data, and for a big input it adds memory pressure for nothing, as our project’s inefficient version shows. And unpersist when done.

## Checkpointing

### Cut the history of a DataFrame

| `cache()` | `checkpoint()` |
|---|---|
| keeps the data **and** the lineage | keeps the data, and **cuts** the lineage |
| lost parts are calculated again | the plan starts again from the saved data |
| in a loop, the plan grows and grows | an extra write to safe storage |
| | `localCheckpoint()` is faster, but lost if an executor dies |

Every DataFrame remembers its lineage: the whole plan that produces it. A cache stores the data but keeps the lineage, so a lost partition can be recomputed. A checkpoint stores the data and cuts the lineage: the new DataFrame’s plan simply reads the saved data. `checkpoint` writes to a checkpoint directory on reliable storage; `localCheckpoint` keeps it on the executors, faster, but lost if an executor dies. In iterative algorithms, where each loop adds to the plan, that’s what keeps plans from growing without limit.

{{code 22/catalyst/src/main/scala/opt/Lineage.scala 8-35}}

An iterative job: 50,000 members’ scores, updated 200 times in a loop. Each round is a `withColumn`, so each adds an operator to the plan. Three versions: no checkpoint; checkpoint every 25 rounds; local checkpoint every 25. Every 25 rounds we record the size of the plan, and how long it takes to plan a fresh query on top of it.

{{output 22-038}}

No checkpoint: the analyzed plan grows by one operator per round, from 28 to 203 operators, and planning a query on top of it takes up to 200 milliseconds. 25 seconds in all. With a checkpoint every 25 rounds: always two operators, a scan of the saved data and a projection, and a few milliseconds to plan. 23 seconds: it saves planning, but pays for writing eight checkpoints.

Local checkpoint: 13 seconds. All three got the same total score. At 200 rounds, planning is still affordable; at thousands of rounds, or with joins in the loop, uncut lineage leads to planning times of minutes and stack overflow errors. Checkpoint periodically in iterative jobs; use checkpoint when the job must survive executor loss, local checkpoint when speed matters more.
