---
chapter: 9
lesson: 4
---

# Lazy evaluation

## Describe, or do

| Transformations describe | Actions do |
|---|---|
| give back a new DataFrame or RDD | bring a result to the driver, or write data |
| nothing runs yet: they add a step to the plan | start one or more jobs |
| `filter`, `select`, `withColumn`, `map`, `join`, `groupBy` | `count`, `collect`, `take`, `show`, `first`, `write`, `foreach` |
| take almost no time | this is where the time goes |

Every operation in Spark is one of two kinds. Transformations, like filter, select, with column, join and group by, return a new DataFrame. But they don’t process any data. They just add a step to a plan. They’re cheap to call. Actions, like count, collect, take, show and write, are different. They need an actual answer, so they make Spark run the plan: they trigger jobs on the cluster. A simple rule: if it returns a DataFrame, it’s a transformation. If it returns something else, a number, an array, or nothing because it wrote a file, it’s an action. The word `count` shows why you should look at the result: `sales.count()` returns a number, so it is an action. But `sales.groupBy("store").count()` returns a new DataFrame with a column of counts, so it is a transformation, and nothing runs yet.

## Lazy evaluation

{{sim lazy}}

This is called lazy evaluation. Spark doesn’t do anything until an action asks for a result. Then it looks at all the steps together, and plans them as a whole. Think of a restaurant. The waiter doesn’t run to the kitchen after each dish you name. They write down the whole order first, so the chef can plan: start the slow dish first, use one pan for two things, skip the side you canceled. Because Spark sees the whole plan, it can skip columns you never use, filter before it reads more than it needs, and combine steps into one pass over the data.

{{spark 09/Lazy | The program counts how many rows Spark really looks at. `map` and `filter` look at none. Each action looks at all 12 again, until the result is kept with `cache`.}}

## Count the jobs

{{code 09/spark-internals/src/main/scala/internals/Lazy.scala 1-31}}

This program counts how many jobs Spark runs. It adds a listener to the `SparkContext`: an object Spark calls whenever something happens. Here, every time a job starts, we add one to a counter. And a small helper, step, runs a piece of code, then prints how long it took, and how many jobs ran during it.

{{code 09/spark-internals/src/main/scala/internals/Lazy.scala 32-37}}

Then the steps. Reading the sales, with the schema given. Filter out the returns. Add a revenue column. Group by store, and sum the revenue. Four lines that describe the work. Then three actions: count, the top three stores, and count again. Then a read with `inferSchema` switched on. And at the end, `explain`: print the plan Spark built.

## The proof

{{output 09-031}}

Reading, filtering, adding a column and grouping: zero jobs, each, in a fraction of a second. The first one took about five seconds only because the session was still connecting to its executors, and Spark checked that the folder exists and listed its files. No data was processed. Then count: about 20 seconds, and three jobs. That’s when all the work happened: reading 3 million lines, filtering, calculating and grouping.

Why three jobs and not one? Spark 4’s adaptive query execution runs a query in pieces, one job per stage, so it can re-plan using real statistics between them. You’ll see this in the project of this chapter. The top three, more jobs. And count again: computed again, from the files, because Spark doesn’t keep results unless you ask it to cache them, as you saw in Chapter 8.

It was faster the second time mainly because the files were now in the operating system’s disk cache. And there is a trap: reading with `inferSchema` ran two jobs, immediately, before any action. To guess the column types, Spark has to read the data. Give the schema yourself, and reading stays lazy and fast.

## The plan Spark built

{{output 09-032}}

Read the bottom line first. File scan of the CSV, reading only three columns, store, quantity and price, because those are all the plan uses, with the filter pushed down into the scan. Project calculates revenue. A partial `HashAggregate` sums within each partition. Exchange: the shuffle, by store, into 200 partitions. And the final `HashAggregate`. Spark rewrote and optimized our four lines before running anything. That’s what laziness buys you.

## Which is which?

| Transformations (describe) | Actions (run jobs) | Hidden jobs |
|---|---|---|
| `select`, `filter`, `withColumn` | `count`, `show`, `take`, `first` | `inferSchema` when reading |
| `join`, `groupBy(…).agg`, `orderBy` | `collect`, `reduce` | `sortByKey` and `sortBy` on an RDD |
| `distinct`, `union`, `repartition` | `write`, `foreach` |  |
| `map`, `flatMap`, `reduceByKey` |  |  |

Watch out for hidden jobs: inferring a schema reads data, and sorting an RDD samples the data first to decide how to split it. The Spark UI’s job list shows every job, so you can always find them.

{{ask 09-034}}
