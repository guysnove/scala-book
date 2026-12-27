---
chapter: 10
lesson: 2
---

# Resilient Distributed Datasets

## What an RDD is

| Resilient | Distributed | Dataset |
|---|---|---|
| a lost partition can be made again, from its lineage | the partitions live on different executors, and are processed at the same time | a collection of any type: numbers, text, tuples, case classes. It never changes |

RDD stands for resilient distributed dataset. Resilient: any lost partition can be rebuilt from its lineage, as you watched in Chapter 9. Distributed: it’s split into partitions, spread across executors and processed in parallel. Dataset: a collection of elements of any Scala type. And immutable: you never change an RDD; every transformation creates a new one, which remembers its parent.

## Five things every RDD knows

| Property | Meaning | Example |
|---|---|---|
| partitions | the list of pieces | 6, one per input file |
| compute function | how to calculate one partition | split each line on commas |
| dependencies | the parent RDDs: narrow or wide | OneToOne, Shuffle |
| partitioner (optional) | for key-value RDDs: which key goes where | HashPartitioner(4) |
| preferred locations (optional) | where the data is, for locality | the hosts holding an HDFS block |

Under the hood, every RDD is defined by five things. A list of partitions. A function to compute any one partition. Its dependencies on parent RDDs, narrow or wide. And two optional ones: a partitioner, for key value RDDs, saying which key lives in which partition; and preferred locations, saying where each partition’s data is, so the scheduler can achieve locality. Everything else, including fault tolerance, follows from these five.

## Create and transform

{{code 10/spark-apis/src/main/scala/apis/RddBasics.scala 1-31}}

Three ways to create an RDD. Parallelize: from a Scala collection in the driver, here the numbers one to ten in three partitions. Good for tests and small data. Text file: from files, one element per line. And from a DataFrame, with `.rdd`, which gives an `RDD[Row]`. We print each one. `glom` turns each partition into an array, so we can see how the numbers were split. Then transformations: map, square each number; filter, keep the even ones; and flat map, which turns each element into zero or more elements: lines into words.

## Actions

{{code 10/spark-apis/src/main/scala/apis/RddBasics.scala 32-34}}

Then actions. Count, first, take three, top three. Reduce combines all elements with a function; fold does the same with a starting value; max finds the largest. Aggregate is the most general: a starting value, a function that adds one element to a partition’s result, and a function that merges two partitions’ results. Here it computes a sum and a count together, in one pass. And `countByValue`: how often each distinct element occurs, returned as a map to the driver.

{{output 10-011}}

The output. The numbers 1 to 10 are split into three partitions: 1 to 3, 4 to 6, and 7 to 10. The stores text file has 41 lines, because the header is a line too, while the RDD made from a DataFrame has 40 rows, since the CSV reader used the header. Squares and evens.

`flatMap` split two lines into six words; distinct removed the repeats. Union keeps duplicates, 2 appears twice; intersection keeps only common elements. Then come the actions: `count` gives 10, and `top` gives the three largest, in descending order. Reduce and fold both give 55. Aggregate gives the sum, the count, and the mean of 5.5. And `countByValue`: be and to twice, not and or once.

## Pair RDDs

### Operations for pairs

| Operation | Does | Shuffles? |
|---|---|---|
| mapValues(f), flatMapValues(f) | change values, keep keys (and the partitioner) | no |
| reduceByKey(f) | combine values per key; combines before the shuffle | yes |
| aggregateByKey(zero)(seqOp, combOp) | like aggregate, per key: e.g. (sum, count) | yes |
| groupByKey() | all values per key: moves every value | yes |
| join, leftOuterJoin, cogroup | match two pair RDDs by key | usually |
| sortByKey, countByKey, lookup(k) | sort; count per key (action); values for one key (action) | sort: yes |

An RDD of two element tuples is a pair RDD: a key and a value. Spark adds special operations for them. `mapValues` changes values without touching keys, so Spark knows the partitioning is still valid. `reduceByKey` and `aggregateByKey` combine values per key, combining inside each partition before the shuffle. `groupByKey` collects all values per key, moving every single one, as you measured in Chapter 9. `join`, `leftOuterJoin` and cogroup match two pair RDDs by key. And `sortByKey`, `countByKey`, and lookup, which returns the values for one key.

### Revenue for each store

{{code 10/spark-apis/src/main/scala/apis/PairRdds.scala 1-29}}

Our sales as a pair RDD: the key is the store, the value a pair of quantity and price. `mapValues` turns each value into revenue. `reduceByKey` adds the revenue per store. `aggregateByKey` keeps a sum and a count per store, to compute an average. And join with the stores pair RDD, store to region, then map to region and revenue, and reduce again: revenue per region.

{{output 10-014}}

40 stores. The averages and totals look very regular, because the data is synthetic: the generator uses simple arithmetic patterns, not real shopping. Revenue per region, after the join: about 103 million for East and North, 102 million for South and West. `countByKey`: ten stores per region. And cogroup groups both RDDs by key at once: for the first store, its revenue from one, and its region from the other. `cogroup` is the building block Spark uses to implement every kind of join.

## Shared variables and closures

### The two traps

{{code 10/spark-apis/src/main/scala/apis/SharedVariables.scala 1-31}}

One trap catches almost every beginner. The functions you pass to map or foreach are closures: they capture variables from the surrounding code. Here, a var called returns, and a foreach that adds one for every return. What will the driver print? The fix: an accumulator. Tasks can only add to it, and the driver reads the total. And a broadcast variable: a read only value, like a lookup map, sent once to each executor instead of with every task.

{{code 10/spark-apis/src/main/scala/apis/SharedVariables.scala 32-34}}

Here is the second trap: a small `Pricing` class with a VAT rate, and a map that calls its gross method. To send that function to executors, Spark must serialize everything it captures, including the pricing object. But Pricing isn’t serializable. The fix: copy just the value you need into a local val, and capture that number instead of the whole object.

### What really happened

{{output 10-017}}

The var: zero. Each task incremented its own copy, on the executors, and those copies were thrown away. The driver’s variable never changed, and Spark gave no error. The accumulator counted 60,000 returns, which is correct. The broadcast lookup counted 75,000 sales for each of the four stores. And the Pricing class: Task not serializable, caused by a `NotSerializableException`, before any task ran. With a local val, it works. The rule: inside Spark functions, use only local values, broadcast variables, or accumulators; never mutate driver variables.
