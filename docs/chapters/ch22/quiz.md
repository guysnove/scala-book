---
chapter: 22
---

# Quiz and summary for chapter 22

## What to remember

- Every query becomes four plans: parsed, analyzed, optimized, physical. Read them from the bottom up.
- Spark pushes filters down, drops columns and calculates constants, without being asked.
- UDFs and RDDs are closed boxes. Spark can’t improve what it can’t see.
- Estimates need statistics. AQE measures the real sizes while the query runs.
- Objects need far more memory than DataFrames, and make garbage collection slow.
- Cache what you use several times. Cut the lineage in long loops. Never collect large results.
- To compare two versions: warm up, repeat, take the median, change one thing, and compare the answers.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Performance tuning (caching, join hints, AQE, statistics): <https://spark.apache.org/docs/latest/sql-performance-tuning.html>
- EXPLAIN (modes: simple, extended, codegen, cost, formatted): <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-explain.html>
- ANALYZE TABLE: <https://spark.apache.org/docs/latest/sql-ref-syntax-aux-analyze-table.html>
- Join hints: <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-hints.html>
- Tuning Spark (memory management, data serialization, garbage collection): <https://spark.apache.org/docs/latest/tuning.html>
- RDD persistence (storage levels): <https://spark.apache.org/docs/latest/rdd-programming-guide.html#rdd-persistence>
- Configuration (memory, executors, maxResultSize): <https://spark.apache.org/docs/latest/configuration.html>
- Web UI and the History Server: <https://spark.apache.org/docs/latest/web-ui.html> · <https://spark.apache.org/docs/latest/monitoring.html>
- Armbrust et al., "Spark SQL: Relational Data Processing in Spark", SIGMOD 2015 (the Catalyst paper): <https://people.csail.mit.edu/matei/papers/2015/sigmod_spark_sql.pdf>
- John Graham-Cumming, "Details of the Cloudflare outage on July 2, 2019", Cloudflare blog (12 July 2019): <https://blog.cloudflare.com/details-of-the-cloudflare-outage-on-july-2-2019>
