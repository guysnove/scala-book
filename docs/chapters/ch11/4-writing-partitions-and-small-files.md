---
chapter: 11
lesson: 4
---

# Writing, partitions and small files

## Writing: save modes

### What if the output already exists?

{{code 11/spark-io/src/main/scala/io/SaveModes.scala 1-22}}

The program writes the two orders of day 1, and then tries to write day 2 without a mode. Then append, twice. Then ignore. And overwrite.

{{output 11-041}}

The default mode, error if exists, refused: the path already exists. That’s a safe default. Append added O3. Append again added it again: now O3 is there twice. Append is not idempotent: if a job is retried after a failure, you get duplicates. Ignore did nothing, silently, because the folder existed. And overwrite replaced everything with the single order of day 2: the data of day 1 is gone. Overwrite is idempotent, but on a whole folder it’s dangerous. The ingestion project uses a safer variant: overwriting only the partitions it writes.

### What a write leaves on disk

{{code 11/spark-io/src/main/scala/io/WriteAnatomy.scala 1-25}}

The program writes three small orders, in three partitions. Written as gzip compressed CSV, and as Avro. Then we list every file in the CSV folder, including hidden ones, and open an Avro file with Avro’s own reader to print the schema stored inside it.

{{output 11-043}}

Three partitions became three part files, numbered 00000 to 00002, each named with a unique id for the write job, and ending in `.csv.gz`. An output path is always a folder, never a single file. The empty file `_SUCCESS` is written last, when the job commits: readers and schedulers can check for it to know the output is complete.

The `.crc` files are checksums written by Hadoop’s local file system; they’re hidden and harmless. And the Avro file carries its own schema, as JSON: a record with three fields. The string fields are a union of string and null, Avro’s way of saying nullable. That embedded schema is what lets Avro readers, and systems like Kafka’s schema registry, handle schema evolution safely.

## Partitioning and pruning

### One folder for each value

{{sim pruning}}

Partitioning output means splitting it into folders by the values of one or more columns. With `partitionBy("year", "month")`, Spark writes a folder per year, and inside, a folder per month. The column values move into the folder names, and out of the files. When you read the folder, Spark rebuilds the year and month columns from the names. And the payoff: a query that filters on year and month only needs to open the matching folders. Every other folder is skipped without reading a byte. That’s partition pruning.

### Measure it

{{code 11/spark-io/src/main/scala/io/Partitioned.scala 1-32}}

The experiment: the sales with year and month columns added, written twice: flat, and partitioned by year and month. We repartition by the same columns first, so each month gets one file. One of the exercises shows what happens if you don’t. Then the same filter on both: March 2026. And from the executed plan, the file scan’s own metrics: its partition filters, the files it read, the bytes, and the rows it produced. Adaptive execution is off in this program, so the plan is simple to inspect.

{{output 11-046}}

The partitioned write took longer: it had to repartition and create many folders. Two year folders, and month folders inside. Two files flat, 24 partitioned: one per month. The flat read: no partition filters, two files, 20 megabytes read, and the scan produced all 3 million rows for the filter to throw away. The partitioned read: the plan shows `PartitionFilters` with `year = 2026` and `month = 3`. One file, under a megabyte, and only 132,000 rows. The times are both small here, because our data is small; on a terabyte table partitioned by day, this is the difference between minutes and seconds.

{{output 11-047}}

On disk there are the folders `year=2025` and `year=2026`, and inside them the folders for the months. In March, a single Parquet file. Choose partition columns that queries filter on, with a modest number of values: date is the classic. Never partition by something like customer id, with millions of values: you’d create millions of folders and tiny files.

## The small-files problem

### Too many files

{{code 11/spark-io/src/main/scala/io/SmallFiles.scala 1-25}}

Too many small files are a problem of their own. The program writes the same 3 million sales as 2,000 files, and as four. A fix for existing small files: compaction. Read them once, and write them back as a few files. And a way to cap file size while writing: `maxRecordsPerFile`.

{{output 11-049}}

Writing 2000 files took about 87 seconds; four files, nine. The 2000 files take more space, 54 megabytes against 34, because every file repeats its own metadata, and small files compress worse. Average size: 27 kilobytes, against eight and a half megabytes. Reading: 6.3 seconds against half a second, for the same data. Every file costs a file listing, an open, a footer read, and often a task. Compaction fixed it in nine seconds. And `maxRecordsPerFile` of a million gave four files. On cloud object storage, where every file listing and open is a network request, the small files problem is even worse.
