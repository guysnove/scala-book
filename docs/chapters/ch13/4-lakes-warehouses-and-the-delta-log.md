---
chapter: 13
lesson: 4
---

# Lakes, warehouses and the Delta log

## Lakes, warehouses and the lakehouse

### Data lake and data warehouse

| Data lake | Data warehouse |
|---|---|
| files in cheap cloud storage (Parquet, JSON, CSV) | a database made for analysis, with SQL |
| any data: tables, logs, images | tables with a strict schema |
| any program can read it | transactions, updates, permissions |
| but no transactions, no updates, weak schemas | but the data must be copied in, and storage and engine belong together |
| the danger: a “data swamp” that nobody trusts | costly for very large data; hard to use for machine learning |

A data lake is files in cheap object storage, like Amazon S3, Azure Data Lake Storage or Google Cloud Storage. It accepts anything: tables, logs, raw feeds. And any engine can read it. Its weaknesses are the ones we met in Chapter 11: a folder of files has no transactions, no safe updates, and only loose schemas.

Without care, a lake turns into a swamp that nobody trusts. A data warehouse is a database built for analytics. It has ACID transactions, updates, strong schemas, permissions and fast SQL. But data has to be copied into it, storage and compute are usually sold together, and it’s awkward for raw data and machine learning. Many companies ran both, and copied data between them.

### The lakehouse, layer by layer

{{diagram 13-039}}

The lakehouse tries to get the best of both. Start with the lake’s object storage: cheap, and practically unlimited. Data is stored in open file formats, usually Parquet. The key layer: an open table format. A transaction log, stored next to the files, records which files make up each version of the table. That’s what gives a folder of files ACID transactions, updates, deletes, schema enforcement and history. Delta Lake, Apache Iceberg and Apache Hudi are the three main formats.

A catalog maps table names to locations and controls who may read them. In this chapter we use Spark’s built-in Hive metastore; in production you’d use a shared catalog. And because everything is open, many engines can use the same tables: Spark, BI tools, machine learning, and other query engines. One copy of the data, with warehouse-like guarantees. That’s the idea. The rest of the chapter tests it with Delta Lake.

## Delta Lake: the transaction log

### A Delta table is Parquet and a log

{{sim deltalog}}

A Delta table is a folder of ordinary Parquet files, plus a folder called `_delta_log`. The commit file of version 0 says: add file A, add file B. Each change writes a new data file, and a new commit: version 1 adds file C. A DELETE can’t edit a Parquet file, because Parquet files are never changed in place. Instead, Delta writes new files without the deleted rows, D and E, and commit 2 says: remove A, remove B, add D, add E.

So version 2 is C, D and E. Files A and B are still on disk, which is what makes time travel possible. A reader finds the current files by replaying the log, starting from the latest checkpoint, a Parquet summary written every ten commits. And here’s the trick behind transactions. A commit is the creation of one new file, with the next version number, and it only succeeds if no one else has created that file first. All-or-nothing, with a single file operation.

### Look inside the folder

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaFirstTable.scala 13-43}}

`DeltaFirstTable`. CREATE TABLE, USING DELTA, AS SELECT: October’s orders, read straight from the Parquet history. We list the folder, and print the first commit file, one JSON action per line. Then version 1: INSERT three rows. Version 2: DELETE the canceled orders. And then an experiment: what if we ignore the log, and read the folder as plain Parquet?

{{output 13-042}}

Version 0: two Parquet files of about 800 kilobytes, written by two tasks, and one small JSON file in the log. The commit has four kinds of action. `commitInfo`: when, which operation, with which parameters. `metaData`: the table’s id and its schema. protocol: the minimum reader and writer versions a client needs. And two add actions, one per data file, with its size and, further along the line, statistics: the row count and the minimum and maximum of each column. Those statistics will let Delta skip files later.

### A DELETE, in the log

{{output 13-043}}

After the insert and the delete: three commits, and six data files. The insert’s two tiny files of about 2 kilobytes, the two original files, and two new ones of about 770 kilobytes. In commit 2, `commitInfo` records a DELETE with its predicate, status equals canceled, and `readVersion` 1, the version it was based on. Then remove, remove, add, add. The deleted rows were never touched in place: two files were rewritten without them.

### The log decides what the table is

{{output 13-044}}

And the experiment. Read as Delta: 44,063 rows. Read the same folder as plain Parquet, ignoring the log: 90,374, because old and new files are mixed together. Never read a Delta table’s folder as Parquet. The log is the table. DESCRIBE DETAIL: four files in the current version. And DESCRIBE HISTORY: three versions, with metrics. The delete removed 2,251 rows, but had to copy 44,060 unchanged rows into the new files. That copying is the cost of rewriting files, and we’ll come back to it.
