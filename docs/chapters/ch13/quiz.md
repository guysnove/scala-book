---
chapter: 13
---

# Quiz and summary for chapter 13

## What to remember

- `WHERE` filters rows, `HAVING` filters groups, and `QUALIFY` filters on a window function.
- A CTE gives each step a name, so a long query reads from top to bottom.
- SQL and DataFrames go through the same optimizer. Choose the one that is easier to read.
- A Delta table is Parquet files and a log. The log decides which files belong to the table.
- A commit is one new file in the log, so a change happens completely, or not at all.
- `MERGE` updates what exists and inserts what is new, in one step.
- Old versions can be read until `VACUUM` deletes their files. Real erasure needs `VACUUM`.
- A good pipeline can run the same day twice, with the same result.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- SQL reference (SELECT, joins, GROUP BY, ROLLUP, PIVOT, CTEs, window functions): <https://spark.apache.org/docs/latest/sql-ref.html>
- SELECT syntax, including QUALIFY and the WINDOW clause: <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select.html>
- SQL pipe syntax (Spark 4): <https://spark.apache.org/docs/latest/sql-pipe-syntax.html>
- Parameterized queries (`spark.sql(sqlText, args)`): <https://spark.apache.org/docs/latest/api/scala/org/apache/spark/sql/SparkSession.html>
- EXPLAIN: <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-explain.html>
- Built-in functions (`transform`, `filter`, `aggregate`, `count_if`, ...): <https://spark.apache.org/docs/latest/api/sql/index.html>
- Documentation home: <https://docs.delta.io/>
- Quickstart and Spark configuration (extension and catalog): <https://docs.delta.io/quick-start/>
- Table batch reads and writes (replaceWhere, mergeSchema, overwriteSchema): <https://docs.delta.io/delta-batch/>
- Update, delete, merge: <https://docs.delta.io/delta-update/>
- Constraints: <https://docs.delta.io/delta-constraints/>
- Table utility commands (HISTORY, DETAIL, RESTORE, VACUUM): <https://docs.delta.io/delta-utility/>
- Optimizations (OPTIMIZE, Z-ordering) and liquid clustering: <https://docs.delta.io/optimizations-oss/> · <https://docs.delta.io/delta-clustering/> (Delta 3.1+)
- Deletion vectors: <https://docs.delta.io/delta-deletion-vectors/>
- Concurrency control: <https://docs.delta.io/concurrency-control/>
- Transaction log protocol: <https://github.com/delta-io/delta/blob/master/PROTOCOL.md>
- UniForm (Iceberg/Hudi readers): <https://docs.delta.io/delta-uniform/>
- Apache Iceberg: <https://iceberg.apache.org/docs/latest/>
- Apache Hudi: <https://hudi.apache.org/docs/overview>
- Apache XTable (incubating): <https://xtable.apache.org/>
- M. Armbrust et al., "Delta Lake: High-Performance ACID Table Storage over Cloud Object Stores", *PVLDB* 13(12), 2020: <https://vldb.org/pvldb/vol13/p3411-armbrust.pdf>
