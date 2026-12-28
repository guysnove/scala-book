---
chapter: 10
lesson: 6
---

# One calculation, five ways

## One question, five answers

| Version | How it is written |
|---|---|
| 1. RDD | Scala functions on lines or rows |
| 2. DataFrame | column expressions |
| 3. Spark SQL | a query as text |
| 4. Dataset with lambdas | Scala functions on `Sale` objects |
| 5. Dataset with columns | a typed Dataset, but the work is done with columns |

The question: what is the total revenue per region, for all sales that aren’t returns? That needs a filter, a join to find each store’s region, and an aggregation. You write it in five ways, and then compare their time, how much they shuffle, and their execution plans.

## RDD, DataFrame and SQL

{{code 10/spark-apis/src/main/scala/apis/Compare.scala 10-40}}

The RDD version. The stores table is small, so we collect it into a Scala map and broadcast it: a hand made broadcast join. Then read text lines, or rows from Parquet, filter, map each sale to its region and revenue, and `reduceByKey`. Every step is a Scala function. The DataFrame version: filter, join, group by, sum of quantity times price.

All column expressions. It’s a def, so every run builds a fresh query; otherwise Spark would reuse the shuffle files from the previous run, and the timing would be meaningless. The first version of this program made that mistake, and reported a tenth of a second. And the Spark SQL version: the same query as text. Temporary views make the DataFrames visible to SQL by name.

## The two Datasets

{{code 10/spark-apis/src/main/scala/apis/Compare.scala 41-69}}

The typed Dataset version: a filter lambda on Sale objects, `joinWith`, a map to region and revenue, and `groupByKey` with `reduceGroups`. Fully type checked. The Dataset with column expressions: still a `Dataset[Sale]`, but the work is done with columns. To measure, the program runs every version once to warm up, so the Java JIT compiler and the operating system’s file cache are ready. Then three timed runs each, the shuffle bytes from a listener, and a check that every version returns the same answer.

{{spark 10/ThreeApis | The same question with an RDD, a DataFrame and a Dataset. Change `quantity` to `quantty` in part 2 and run it. Then do the same in part 3. Which mistake does the compiler find?}}

## Results with CSV

{{output 10-054}}

All five give the same answer: East, 103.48 million. Now the times. And a surprise: the RDD version is the fastest. Why? All versions must read all the bytes of the file. The difference is what happens to the text after that. Our RDD code does as little as possible: it splits each line on commas and converts two fields. The CSV reader behind the DataFrame does much more: it handles quotes, escapes and nulls, and parses every value into its declared type, even the dates. That’s correct and robust, and it costs time.

The DataFrame, SQL and column based Dataset versions take between about three and four seconds; they become essentially the same plan, and the differences between them are within the run to run variation on this busy two core machine. And the typed Dataset with lambdas is by far the slowest, around three times slower than the DataFrame. Every row is converted into a Sale object for the filter lambda, and into tuples for the map, and back again. The shuffles are tiny everywhere, under 2 kilobytes, because every version combines before the shuffle.

## Results with Parquet

{{output 10-055}}

Now the same five versions on the Parquet copy of the data. The picture changes. The DataFrame, SQL and column based Dataset versions now take around one and a half seconds, about half the time of the RDD version. Parquet stores each column separately, so the DataFrame reads only the three columns the query needs, and can skip data using the filter. The RDD version gets its data through `.rdd`: every column of every row, decoded into Row objects, before our functions can see them.

And the typed Dataset with lambdas is still the slowest: the object conversions are still there. The lesson: performance depends on the data format and the work. But the optimized APIs give Spark room to optimize, and when the format allows it, Spark takes that room. Your hand written RDD code is only as fast as you make it, forever.
