---
chapter: 10
lesson: 3
---

# Partitioning and persistence

## Partitioning

### Where does each key go?

{{sim hashpart}}

For pairs, a partitioner decides which partition each key goes to. The usual one is the hash partitioner: compute the key’s hash code, and take the remainder after dividing by the number of partitions. The important property: the same key always lands in the same partition. So after partitioning, all the data for a key is together. Operations by key, like `reduceByKey` or join, can then use the existing partitions instead of shuffling again. There’s also a range partitioner, used for sorting, which gives each partition a range of keys.

### Write your own partitioner

{{code 10/spark-apis/src/main/scala/apis/Partitioning.scala 1-30}}

You can write your own. A partitioner is a class with two methods: how many partitions, and which partition for a given key. This one puts each region’s stores into one partition: four regions, four partitions. Useful when later work is done region by region.

{{code 10/spark-apis/src/main/scala/apis/Partitioning.scala 31-37}}

The program reads the sales as pairs of store and revenue, then partitions them with a hash partitioner of four, and caches the result. Then `reduceByKey` on the partitioned RDD. Look at its lineage in the output below. Then our region partitioner. And repartition and coalesce, which change the number of partitions.

### Partitioners, measured

{{output 10-021}}

Read from text files: six partitions and no partitioner, because Spark doesn’t know anything about the keys. After `partitionBy`: four partitions, a hash partitioner, and 750,000 records in each, perfectly even because our store keys are evenly spread. Now the lineage of `reduceByKey`. At the top, a MapPartitions RDD directly on the `ShuffledRDD` from `partitionBy`: no new shuffle. Spark saw the data was already partitioned by key, and combined the values inside each partition.

Notice also the four cached partitions, and their memory size: the cache from `partitionBy`. The region partitioner: four partitions of 750,000, and partition 0 holds stores 2, 6, 10 and so on: all the stores of one region. Repartition 12 gives 12 partitions with a full shuffle. Coalesce two merges partitions without a shuffle. And coalesce 12 leaves six: coalesce can only reduce the number of partitions, unless you allow a shuffle.

### repartition or coalesce?

| `repartition(n)` | `coalesce(n)` |
|---|---|
| any number, more or fewer | only fewer |
| a full shuffle: every row may move | no shuffle: neighboring partitions are joined |
| even partitions afterward | may be uneven |
| before heavy work on badly split data | at the end, to write fewer and bigger files |

When to use which. `repartition` can increase or decrease the number of partitions, but always shuffles everything, and gives even partitions. `coalesce` only reduces, merging partitions where they are, with no shuffle, so it’s cheap but may be uneven. Typical use: coalesce just before writing, so you get a few large files instead of hundreds of tiny ones.

## RDD persistence

### Where to keep the data

| Level | Where | How | When it is full |
|---|---|---|---|
| `MEMORY_ONLY` (`cache()` of an RDD) | memory | Java objects | missing partitions are calculated again |
| `MEMORY_ONLY_SER` | memory | bytes: smaller, more work for the CPU | calculated again |
| `MEMORY_AND_DISK` (`cache()` of a DataFrame) | memory, then disk | binary rows, or objects | goes to the local disk |
| `DISK_ONLY` | local disk | bytes |  |
| with `_2`, such as `MEMORY_ONLY_2` | two executors | a copy on each | survives the loss of one executor |

Persisting keeps an RDD’s computed partitions, so the next action doesn’t recompute them from the source. You choose a storage level. `MEMORY_ONLY`, which is what cache means for an RDD: Java objects in executor memory, fast to read but large. If they don’t fit, missing partitions are simply recomputed. `MEMORY_ONLY_SER` stores serialized bytes: much smaller, but every read must deserialize.

`MEMORY_AND_DISK` spills what doesn’t fit to local disk; it’s the default when you cache a DataFrame. `DISK_ONLY` keeps nothing in memory. And any level that ends in `_2` keeps two copies on different executors, so losing one executor loses nothing. You pay for that in memory.

### Measure each level

{{code 10/spark-apis/src/main/scala/apis/Persistence.scala 1-27}}

The program parses the sales into tuples, and counts them twice without persisting. Then for each of four storage levels: persist, count twice, the first count computes and stores, the second reads what was stored. And ask the SparkContext how many partitions are stored, and how much memory and disk they use. Then unpersist, to free the space for the next level.

{{output 10-025}}

Without persisting, the second count recomputes everything from the files. `MEMORY_ONLY`: the first count is slower, because it also stores, but the second is a fraction of a second. The price: about 450 megabytes of memory, four times the size of the CSV, because every value is a full Java object: strings, boxed numbers, tuples. `MEMORY_ONLY_SER`: under 120 megabytes, about a quarter of the memory. But reading it takes a couple of seconds, because every element is deserialized again.

`MEMORY_AND_DISK` behaved exactly like `MEMORY_ONLY` here, because everything fitted. `DISK_ONLY`: no memory at all, the same compact size on disk, and a similar read cost to serialized memory. So there’s no single best level. Memory only is fastest if it fits; serialized levels trade CPU for space; disk levels protect against recomputing something expensive. And remember: persist only what you reuse, and unpersist it when you’re done.

### See it in the Spark UI

{{code 10/spark-apis/src/main/scala/apis/StorageTab.scala 1-21}}

Persisted data is visible in the Spark UI. This program caches the sales DataFrame, then persists the parsed sales twice: serialized, then as objects. It prints what the SparkContext says is stored, and then waits, so we can look at the UI.

{{picture 10-027 | The Storage tab of the Spark UI. The DataFrame, stored in memory and on disk, needs 78.7 MiB. The RDD of tuples, MEMORY_ONLY, needs 446.3 MiB.}}

The Storage tab of the application UI. The cached DataFrame, named after its file scan: memory and disk, the DataFrame default, all six columns of 3 million sales in under 79 megabytes. A DataFrame cache stores compressed columns of binary data, not Java objects. And the RDD of tuples, memory only: 446 megabytes for the same data. That’s one of the performance implications of the API you choose.

But where is the serialized RDD? It’s gone, and the program’s own listing agreed: only two datasets stored. With a two gigabyte driver, storage memory filled up, and Spark evicted blocks to make room, least recently used first. Memory only data that’s evicted isn’t an error: it’s simply recomputed from lineage the next time it’s needed. That’s another reason to persist only what you really reuse.
