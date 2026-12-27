---
chapter: 11
lesson: 3
---

# Choosing a file format

## Rows together, or columns together

| Row formats: CSV, JSON, Avro | Column formats: Parquet, ORC |
|---|---|
| all fields of sale 1, then all of sale 2, … | all ids, then all dates, then all stores, … |
| easy to add a record, and to read a whole record | a query reads only the columns it needs |
| values of different kinds are mixed | similar values are together, and compress well |
| every row must be read | the smallest and largest value of each block let Spark skip blocks |

Choosing a file format starts with one question: how are the values laid out on disk? Row formats, like CSV, JSON and Avro, write one record after another: all the fields of the first sale, then all of the second. Columnar formats, like Parquet and ORC, write one column after another: all the ids, then all the dates, then all the stores.

Row formats are easy to append to and good when you need whole records. Columnar formats let a query read only the columns it needs, compress far better because similar values sit together, and store the minimum and maximum of each block, so Spark can skip blocks that can’t match a filter. For analytics, columnar wins almost every time.

## Write five formats

{{code 11/spark-io/src/main/scala/io/Formats.scala 1-27}}

The program writes the 3 million sales in five formats with one loop: format f, save. Read back, CSV and JSON with the schema given, the binary formats with their own embedded schema. And two timings: cache and count, which reads and decodes every column, and the sum of one column.

{{output 11-030}}

Sizes first. CSV, 111 megabytes. JSON, almost 280: every row repeats every column name. Avro, 49: binary, but row based. Parquet, 20. ORC, under 3 megabytes, because Spark 4’s ORC writer uses Zstandard compression by default, while Parquet uses Snappy. The lesson continues with a comparison of these codecs. Reading every column: the text formats take about 11 seconds, the binary formats five to six.

Summing one column: the text formats still need two and a half to three seconds, because they must read and split every line. Parquet and ORC take a third of a second, because they read just the quantity column. Avro, row based, falls in between.

## Which format, and when?

| Format | Type | Good for | Watch out |
|---|---|---|---|
| CSV | text, rows | exchange with people and old systems | no types, quoting, bad lines, big |
| JSON | text, rows | nested data from APIs and events | very big, slow, inferred types |
| Avro | binary, rows | messages and streams (Kafka); schema evolution | slower for analytics |
| Parquet | binary, columnar | analytics; the default for data lakes; Delta Lake is built on it | not for row-by-row updates |
| ORC | binary, columnar | analytics, especially in the Hive ecosystem | less common outside it |

A summary. CSV: for exchanging data with people and older systems, with all the problems you’ve seen. JSON: natural for nested data from APIs and events, but big and slow. Avro: binary rows with an embedded schema; common for messages, like Kafka, and good at schema evolution. Parquet: the standard for analytics and data lakes; Delta Lake, which we use later in the book, stores its data as Parquet. ORC: similar to Parquet, mostly used in the Hive world. A simple rule: land data in whatever format the source gives you, then store it for analysis as Parquet, or Delta.

## Look inside a Parquet file

{{code 11/spark-io/src/main/scala/io/ParquetInside.scala 1-32}}

This program opens a Parquet file and looks inside. It sorts the sales by store, and writes one file with small row groups, 4 megabytes each, so there are several. Then it opens it with Parquet’s own Java library, which Spark already depends on, and read the footer: the metadata at the end of every Parquet file. For each row group: its row count, the minimum and maximum store, and the size of each column chunk.

{{output 11-033}}

3 million rows in 13 megabytes. The schema is stored in the file itself, with each column’s physical type: strings are binary, the date is a 32-bit integer with a date annotation. That’s why Parquet needs no schema when you read it. Four row groups. Each one records the minimum and maximum store: ST01 to ST11, then ST11 to ST22, and so on. A query for store ST07 only needs row group 0; Spark skips the others using these statistics, without decompressing them.

This works because we sorted the data first: unsorted, every row group would contain every store. And the column chunk sizes: the id column, unique for every row, takes three and a half megabytes per row group. The store column takes about 1 kilobyte: sorted, the same value repeats thousands of times, and Parquet’s dictionary and run length encoding store each run in a few bytes. Layout and order matter as much as the codec.

## Compression

### Smaller files

{{code 11/spark-io/src/main/scala/io/Compression.scala 1-26}}

Files can be compressed, and the method is called a codec. The program tries four of them for Parquet: none, Snappy, gzip and Zstandard; and CSV without and with gzip. The codec is just an option on the writer. And one special test: a single gzip compressed CSV file, against a single plain one. How many partitions does Spark use to read each?

{{output 11-035}}

Parquet without compression: 52 megabytes. Snappy: 20 and the fastest to write. Gzip: 9. Zstandard: under 4, about a fourteenth of the uncompressed size, and here no slower than Snappy to write or read. CSV: 111 megabytes plain, 24 with gzip. And the special test: the single gzip CSV file is read as one partition, while the plain one is split into two.

A gzip stream can only be decompressed from the beginning, so Spark can’t hand the second half to another task. One huge gzip file means one task, however big your cluster. Parquet and ORC don’t have this problem, because they compress each block separately inside the file.

### Choosing a codec

| Codec | Size | Speed | Splittable? |
|---|---|---|---|
| none | largest | no CPU cost | yes |
| snappy (Parquet default) | medium | very fast | inside Parquet/ORC: yes |
| zstd (ORC default in Spark 4) | small | fast | inside Parquet/ORC: yes |
| gzip | small | slower | a .gz CSV/JSON file: NO |
| bzip2 | smallest (text) | slow | yes, even as a whole file |

Choosing a codec. Snappy is the safe default for Parquet: fast, decent compression. Zstandard usually compresses much better at similar speed: a good choice for data you keep. `gzip` compresses well but is slower, and a gzipped text file can’t be split. `bzip2` compresses text best and can be split, but it’s slow. Independent exercise B lets you measure that yourself.

## Schemas over time

### A new column

{{code 11/spark-io/src/main/scala/io/SchemaEvolution.scala 1-24}}

Sources change over time. In this program, version 1 of an orders feed has two columns, written for day one. Version 2 adds a currency column, written for day two. We read the whole folder without and with the `mergeSchema` option. And then an incompatible change: quantity arrives as a string.

{{output 11-038}}

Without `mergeSchema`, Spark took the schema from one file, and the currency column is simply missing. Notice the day column: it came from the folder names, `day=1` and `day=2`. With `mergeSchema`, Spark read every file’s footer and combined the schemas: currency appears, null for the old rows. Adding a nullable column is a safe change. Merging costs time, because every footer must be read, so it’s off by default.

### A change that doesn’t fit

{{output 11-039}}

But when quantity changed from integer to string, merging failed: cannot merge schemas, incompatible data types INT and STRING. Spark can’t decide which type is right. Renaming a column or changing its type needs a planned migration. This is one of the problems table formats like Delta Lake solve, with schema enforcement and controlled evolution, as you’ll see later in the book.
