---
chapter: 9
---

# Quiz and summary for chapter 9

## What to remember

- An application is a driver, its executors, and a cluster manager that hands out the machines.
- `SparkSession` is the entry point. There is one `SparkContext` inside it.
- Transformations only describe. An action starts jobs, and Spark can then improve the whole plan.
- Every shuffle cuts a job into one more stage. Each stage has one task for each partition.
- Narrow steps run together in one pass. Wide steps need disk, network and waiting.
- More slots mean more tasks at the same time. With 8 tasks and 2 slots, there are 4 waves.
- When an executor dies, Spark makes only the lost partitions again, from their lineage.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Cluster mode overview (driver, executors, cluster managers, deploy modes): <https://spark.apache.org/docs/latest/cluster-overview.html>
- Submitting applications (spark-submit): <https://spark.apache.org/docs/latest/submitting-applications.html>
- Spark standalone mode (start-master.sh, start-worker.sh, SPARK_WORKER_INSTANCES): <https://spark.apache.org/docs/latest/spark-standalone.html>
- Job scheduling and dynamic resource allocation: <https://spark.apache.org/docs/latest/job-scheduling.html>
- RDD programming guide (transformations, actions, shuffle operations, lineage): <https://spark.apache.org/docs/latest/rdd-programming-guide.html>
- Web UI guide (jobs, stages, DAG, event timeline, SQL tab): <https://spark.apache.org/docs/latest/web-ui.html>
- Monitoring: History Server, event logs, REST API, metrics: <https://spark.apache.org/docs/latest/monitoring.html>
- Configuration (spark.task.maxFailures, spark.locality.wait, spark.speculation, spark.sql.adaptive.*): <https://spark.apache.org/docs/latest/configuration.html>
- Adaptive Query Execution: <https://spark.apache.org/docs/latest/sql-performance-tuning.html#adaptive-query-execution>
- Spark downloads and checksums: <https://spark.apache.org/downloads.html>
- M. Zaharia et al., *Resilient Distributed Datasets: A Fault-Tolerant Abstraction for In-Memory Cluster Computing*, NSDI 2012: <https://www.usenix.org/conference/nsdi12/technical-sessions/presentation/zaharia>
- Case study: R. Xin, *Spark the fastest open source engine for sorting a petabyte*, Databricks blog, 10 Oct 2014: <https://www.databricks.com/blog/2014/10/10/spark-petabyte-sort.html>
- Spark wins Daytona Gray Sort 100TB Benchmark (Apache Spark news): <https://spark.apache.org/news/spark-wins-daytona-gray-sort-100tb-benchmark>
- Sort Benchmark: <http://sortbenchmark.org/>
