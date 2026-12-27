---
chapter: 13
lesson: 7
---

# Keeping tables healthy

## Table maintenance

### Many small files

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaMaintenance.scala 18-43}}

`DeltaMaintenance`. Tables that receive many small writes, from streams or frequent batches, collect many small files, as we saw in Chapter 11. We simulate it: 30 small appends, each a commit of two files. OPTIMIZE compacts small files into larger ones, in a new version. And OPTIMIZE ZORDER BY `customer_id` also sorts the data along that column, so each file covers a narrow range of customers. Then the minimum and maximum statistics in the log let a query skip files.

{{output 13-063}}

30 commits made 60 files. The log has 30 JSON commits, and two checkpoints, at versions 10 and 20, plus a pointer to the last one, so readers don’t replay every commit. A query for one customer read all 60 files.

{{output 13-064}}

OPTIMIZE: 60 files removed, one added. ZORDER then rewrote it into 14 files clustered by customer, and the same query read one file of 14: 2.6 megabytes instead of 39.7. The time barely changed on this small table, under two seconds either way. On a table of terabytes, reading one file in 14 is the difference between seconds and minutes. Newer Delta versions also offer liquid clustering, CLUSTER BY, which keeps clustering up to date incrementally.

### Remove old files

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaMaintenance.scala 45-54}}

Old files remain on disk after OPTIMIZE, for time travel. VACUUM deletes files that the table no longer uses and that are older than a retention period: seven days by default. We try a dry run, then a retention of zero hours.

{{output 13-066}}

75 Parquet files on disk; the table uses 14. The dry run lists nothing: every unused file is younger than seven days. Zero hours was refused: Delta protects you, because a running query, or a stream, might still be reading those files. Only for this test, the program turns the check off. 61 files deleted; 14 remain.

And now time travel. A count as of version 5 still works, but only because Delta answered it from the row counts in the log, without reading any data. Asking for real data from version 5 fails: file not found. VACUUM ends time travel to older versions. And as the project shows, it’s also what finally removes deleted data from disk.

### When to do what

| Command | What it does | When |
|---|---|---|
| `OPTIMIZE t` | joins small files | on a schedule, after many small writes |
| `OPTIMIZE t ZORDER BY (c)` | also sorts by c, so queries can skip files | columns that you often filter on |
| `CLUSTER BY (c)` (liquid clustering) | keeps the order up to date, step by step | new tables, instead of partitions |
| `VACUUM t [RETAIN n HOURS]` | deletes unused files older than 7 days | on a schedule; keep at least 7 days |
| checkpoints | a summary of the log, every 10 commits | automatic |
| `DESCRIBE DETAIL`, `DESCRIBE HISTORY` | size, files, versions, numbers | to keep an eye on the table |

The maintenance cheat sheet. OPTIMIZE compacts; ZORDER clusters for data skipping; liquid clustering, with CLUSTER BY, does it incrementally on newer tables. VACUUM deletes old files, and should run on a schedule, keeping at least the default seven days. Checkpoints are automatic. And DESCRIBE DETAIL and DESCRIBE HISTORY are your monitoring tools.

## Open table formats

### Delta Lake, Iceberg and Hudi

|  | Delta Lake | Apache Iceberg | Apache Hudi |
|---|---|---|---|
| started at | Databricks (open source since 2019) | Netflix | Uber |
| its log | `_delta_log`: JSON commits, Parquet checkpoints | metadata files, manifest lists, manifests | a timeline in `.hoodie` |
| known for | close work with Spark, `MERGE`, a simple log | many engines; partitions can change over time | fast updates of single records; streaming |
| changes | copy-on-write, deletion vectors | copy-on-write, merge-on-read | copy-on-write, merge-on-read |
| talks to the others | UniForm also writes Iceberg metadata | an open standard for catalogs | Apache XTable translates |

Delta Lake is one of three open table formats, and they share the same core idea: a log of commits over Parquet files. Delta started at Databricks; Iceberg at Netflix; Hudi at Uber. All three are open source. They differ in emphasis. Delta’s log is simple and deeply integrated with Spark. Iceberg was designed to be engine neutral, and is popular for sharing tables between engines and clouds.

Hudi focused first on fast record level updates and incremental processing. And they’re converging: Delta’s `UniForm` feature can write Iceberg metadata too, so Iceberg readers can read a Delta table. This table summarizes the projects’ own documentation; it isn’t a benchmark. The concepts in this chapter, the log, ACID, time travel, MERGE and compaction, carry over to all three.
