---
chapter: 10
lesson: 7
---

# Catalyst and execution plans

## Catalyst: from your code to a plan

### A query written badly on purpose

{{code 10/spark-apis/src/main/scala/apis/Catalyst.scala 1-25}}

This program shows Catalyst at work on one query, which does everything in a poor order: join everything first, compute a column we never use, and only then filter for the North region and quantities over three. Every DataFrame has a `queryExecution` object holding its plans. We print the logical plan as written, the optimized logical plan, and the physical plan.

### What you wrote, and what Catalyst made of it

{{output 10-057}}

The parsed plan, numbered from the top, is literally what we wrote, read from the bottom up. Two relations, the join, a project that adds unused, then the filter, then the aggregate. The quotes mark names not yet resolved: Spark hasn’t even checked the columns at this point. The optimized plan. The filter has moved below the join, and split in two: `region = North` is applied to the stores, quantity greater than three to the sales, each before the join.

The unused column has disappeared completely. And Projects keep only the columns that are needed: store, product, quantity and price from the sales, just store from the stores. Catalyst rewrote our bad query into a good one.

### The plan that runs

{{output 10-058}}

And the physical plan: how it will run. The stores scan reads two columns with the region filter, and is broadcast. The sales scan reads four columns with the quantity filter. A `BroadcastHashJoin`, a partial aggregate, the exchange, and the final aggregate. 50 products in the result. This is why the order you write DataFrame operations in matters much less than with RDDs: Catalyst reorders them. With RDDs, the order you write is the order that runs.

## Reading the execution plans

### The DataFrame plan

{{output 10-059}}

The plans of the five versions explain the times. This is the final plan of the DataFrame, shortened. Read it from the bottom. The scan of the stores feeds a `BroadcastExchange`: Spark chose a broadcast join by itself. The scan of the sales reads only three columns, store, quantity and price, the read schema at the end of the line, and its pushed filters include quantity greater than zero.

Then filter, the `BroadcastHashJoin`, project, a partial hash aggregate, the exchange, and the final hash aggregate. The stars and numbers in brackets, like `*(2)`, mark whole stage code generation: those operators run as one generated Java function.

### The plan with lambdas

{{output 10-060}}

For the typed Dataset with lambdas, start at the bottom again. The sales scan now reads all six columns, with no pushed filters: Spark couldn’t see inside our filter lambda, so it reads everything and calls the lambda, written here as invoke lambda apply on a new instance of Sale. Above the join: `DeserializeToObject`, which builds a tuple of objects from every binary row; `MapElements`, our map lambda; `AppendColumns`, for the `groupByKey` key function; and an `ObjectHashAggregate` running a `ReduceAggregator`, instead of the fast built-in hash aggregate. Each of these is work the DataFrame plan simply doesn’t have. That’s the cost of opaque functions.

{{output 10-061}}

The column based Dataset, on Parquet. The plan is the DataFrame plan: Parquet scan with `PushedFilters` and three columns, `BroadcastHashJoin`, partial and final hash aggregates. So a typed Dataset loses nothing when you write its heavy steps with columns. A good rule: Datasets for typed inputs and outputs, column expressions for the work.

### RDD, DataFrame or Dataset?

|  | RDD | DataFrame, SQL | Dataset |
|---|---|---|---|
| wrong names are found | by the compiler | at run time | by the compiler |
| Catalyst helps | no | fully | columns yes, lambdas no |
| in memory | Java objects | compact binary rows | binary rows and encoders |
| reads only what it needs | no | yes | with columns only |
| languages | Scala, Java, Python | all, and SQL | Scala, Java |
| our run with CSV | fastest | in the middle | lambdas slowest; with columns like the DataFrame |
| our run with Parquet | slower | fast | lambdas slowest; with columns like the DataFrame |

Here’s the full comparison, with our own measurements in the last row. RDDs: type safe, but no optimizer, Java objects in memory, no pushdown. DataFrames and SQL: checked at run time, fully optimized, compact in memory, and available in every language, including SQL itself. Datasets: type safe, and optimized for the parts written with columns. On CSV, our hand written RDD won; on Parquet, the optimized APIs won clearly; and typed lambdas were the slowest on both.

### When to use which

- Use **DataFrames or SQL** by default, or Datasets with column expressions.
- Use **typed Datasets** where the compiler’s help matters: the logic of your business, and the input and output of a pipeline.
- Use **lambdas** only for what columns can’t express, and keep them small.
- Use **RDDs** for special control: your own partitioner, unusual data, old code.
- Prefer Parquet or Delta files, so that Spark can skip what it doesn’t need.

### What was measured in this chapter

| What | Measured | Why |
|---|---|---|
| 3,000,000 sales as Java objects | about 446 MB | object headers, pointers, boxed values |
| the same, as bytes (`MEMORY_ONLY_SER`) | about 118 MB | small, but converted at every read |
| lambdas, compared with columns | about 3× slower with CSV | an object for each row |
| CSV or Parquet, with the DataFrame | about half the time with Parquet | only 3 columns are read |
| `groupByKey` or `reduceByKey` (Chapter 9) | 210 KB or 3.4 KB shuffled | adds up before the shuffle |
