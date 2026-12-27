---
chapter: 8
---

# Quiz and summary for chapter 8

## What to remember

- One machine runs out of memory, disk speed and cores, and if it fails, everything stops.
- The driver plans. Executors run tasks, one for each partition.
- Scaling out means more machines. Send the program to the data, not the data to the program.
- A shuffle sends rows between all partitions. It is usually the most expensive step.
- Spark remembers the recipe of every partition, its lineage, and can make a lost one again.
- MapReduce writes to disk between steps. Spark stays in memory, and plans the whole job.
- Small data is faster in plain Scala. Parquet is smaller and faster than CSV.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Apache Spark documentation (4.x): <https://spark.apache.org/docs/latest/>
- Cluster mode overview (driver, executors, cluster managers): <https://spark.apache.org/docs/latest/cluster-overview.html>
- Monitoring and the web UI: <https://spark.apache.org/docs/latest/web-ui.html>
- RDD programming guide (partitions, transformations, actions, lineage): <https://spark.apache.org/docs/latest/rdd-programming-guide.html>
- Spark configuration (`spark.task.maxFailures`, speculation): <https://spark.apache.org/docs/latest/configuration.html>
- HDFS architecture: <https://hadoop.apache.org/docs/stable/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html>
- Apache Hadoop YARN: <https://hadoop.apache.org/docs/stable/hadoop-yarn/hadoop-yarn-site/YARN.html>
- Apache Parquet: <https://parquet.apache.org/docs/>
- Case study: J. Dean and S. Ghemawat, *MapReduce: Simplified Data Processing on Large Clusters*, OSDI 2004: <https://research.google/pubs/pub62/>
- M. Zaharia et al., *Resilient Distributed Datasets*, NSDI 2012: <https://www.usenix.org/conference/nsdi12/technical-sessions/presentation/zaharia>
