---
chapter: 21
---

# Quiz and summary for chapter 21

## What to remember

- One partition is one task. At most as many tasks run at once as there are cores.
- Narrow steps move nothing. Wide steps need a shuffle: disk, network, waiting.
- `sum` and `count` shuffle only partial results. Lists shuffle everything.
- `coalesce` is cheap and only joins partitions. `repartition` moves every row.
- Skew: one task has far more rows than the others. Broadcast, AQE, salt, or repair the data.
- If a task needs more memory than it has, Spark writes to disk. More partitions help.
- Partition files by a column that queries filter on, and avoid small files.
- Measure first. Change one thing for a clear reason. Then compare the answers.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Performance tuning (AQE, skew join, coalescing partitions, join strategy hints): <https://spark.apache.org/docs/latest/sql-performance-tuning.html>
- Tuning Spark (memory management, serialization, level of parallelism): <https://spark.apache.org/docs/latest/tuning.html>
- Configuration (spark.sql.shuffle.partitions, spark.memory.fraction, spark.sql.files.maxPartitionBytes): <https://spark.apache.org/docs/latest/configuration.html>
- Web UI (jobs, stages, tasks, SQL tab): <https://spark.apache.org/docs/latest/web-ui.html>
- Monitoring and the History Server (event logs, REST API): <https://spark.apache.org/docs/latest/monitoring.html>
- Job scheduling: <https://spark.apache.org/docs/latest/job-scheduling.html>
- Parquet files and partition discovery: <https://spark.apache.org/docs/latest/sql-data-sources-parquet.html>
- Sital Kedia, Shuojie Wang, Avery Ching, "Apache Spark @Scale: A 60 TB+ production use case", Facebook Engineering (31 August 2016): <https://engineering.fb.com/2016/08/31/core-infra/apache-spark-scale-a-60-tb-production-use-case/>
