---
chapter: 21
lesson: 6
---

# File layout and pruning

## One folder for each month

{{diagram 21-037}}

`partitionBy`, when writing, creates one directory per value of a column, here service month, and writes the column’s value in the directory name instead of in the files. A query that filters on that column can then skip whole directories, before opening a single file: partition pruning. A filter on any other column must open every file, though Parquet can still skip row groups using their min and max statistics. Choose a partition column that queries filter on, with a moderate number of values: dates or months, regions. Never a high cardinality column like a `customer_id`, which creates millions of directories of tiny files.

{{code 21/skew/src/main/scala/perf/Layout.scala 9-38}}

We derive service month, repartition by it so each month’s rows are in one task, and write partitioned by month: one file per month. The same question two ways: claims of October 2026 from the flat files filtering on the date, and from the partitioned folder filtering on the partition column. The program reads the file scan’s own metrics: files read and rows read. And the small files problem: repartition to 64 then write partitioned by month, so each of the 64 tasks writes a file into every month it holds.

{{output 21-039}}

22 months, 22 files, about 2 megabytes each. Then October. Flat files: all 12 files opened, all 3 million rows read, 2.7 seconds. Partitioned: one file, 139,000 rows, half a second. The plan shows why: `PartitionFilters`, `service_month = 2026-10`. The other 21 directories were never listed.

{{output 21-040}}

And the small files. 64 tasks, each writing into all 22 months: 1,408 files of about 46 kilobytes. Bigger in total too, 64 megabytes instead of 46, since every file repeats its own metadata and compresses less. Reading and aggregating them: 1,410 tasks, 24 seconds. The same data in 22 files: 24 tasks, 1.7 seconds. 14 times slower, for the same rows. Every file costs a listing, an open, a footer read and a task. In cloud storage, each of those is a network request. One of the exercises builds a tool that joins them.

## Good habits for files

| Habit | Why |
|---|---|
| partition by a column with few values that queries filter on | whole folders are skipped |
| `repartition` by that column before writing | one file for each folder, not one for each task |
| files of about 128 MB to 1 GB | fewer files to open |
| join small files regularly | streams and appends make many |
| sort inside the files | Parquet can skip blocks |
| Delta: `OPTIMIZE`, `ZORDER BY`, clustering | the same, built in (Chapter 13) |

File layout, in practice. Partition by a low cardinality column that queries filter on. Repartition by that column before writing, so each directory gets one file per write, not one per task. Aim for files of roughly 128 megabytes to a gigabyte. Compact regularly, since streaming jobs and frequent appends create small files by design. Sort within files by a column you often filter on, so Parquet’s row group statistics can skip data. And with Delta Lake, as in Chapter 18, OPTIMIZE compacts files, and Z ordering or liquid clustering co-locate related rows.
