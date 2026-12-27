---
chapter: 10
---

# Quiz and summary for chapter 10

## What to remember

- An RDD is a collection in partitions that never changes, and that Spark can make again.
- `reduceByKey` adds up before the shuffle. `groupByKey` moves every value.
- Inside Spark functions, never change a variable of the driver. Use an accumulator.
- `repartition` shuffles and makes even partitions. `coalesce` only joins them.
- A DataFrame has rows, a schema and column expressions, and Spark can improve its plan.
- A Dataset adds your own types. A column that can be null needs an `Option`.
- Prefer column expressions to lambdas. Measure, and read the plan.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- RDD programming guide (creating RDDs, transformations, actions, persistence, shuffle operations): <https://spark.apache.org/docs/latest/rdd-programming-guide.html>
- Spark SQL, DataFrames and Datasets guide: <https://spark.apache.org/docs/latest/sql-programming-guide.html>
- Getting started with DataFrames and Datasets (encoders, untyped vs. typed operations): <https://spark.apache.org/docs/latest/sql-getting-started.html>
- Spark SQL data types: <https://spark.apache.org/docs/latest/sql-ref-datatypes.html>
- Performance tuning (caching data, adaptive query execution, join strategy hints): <https://spark.apache.org/docs/latest/sql-performance-tuning.html>
- Scala API documentation for `org.apache.spark.rdd.RDD`, `PairRDDFunctions`, `Dataset`, `Encoders` and `Partitioner`: <https://spark.apache.org/docs/latest/api/scala/>
- M. Zaharia et al., *Resilient Distributed Datasets*, NSDI 2012: <https://www.usenix.org/conference/nsdi12/technical-sessions/presentation/zaharia>
- M. Armbrust et al., *Spark SQL: Relational Data Processing in Spark*, SIGMOD 2015: <https://doi.org/10.1145/2723372.2742797>
- Case study: R. Xin, M. Armbrust, D. Liu, *Introducing DataFrames in Apache Spark for Large Scale Data Science*, Databricks blog, 17 Feb 2015: <https://www.databricks.com/blog/2015/02/17/introducing-dataframes-in-spark-for-large-scale-data-science.html>
