---
chapter: 15
lesson: 2
---

# Loading files

## Read compressed files

{{code 15/ingestion/src/main/scala/ingest/Compressed.scala 1-28}}

`Compressed.scala` reads each order file as it is. We set a tiny split size, 64 kilobytes, so we can see how many tasks Spark can use even on small files. Spark’s file readers understand gzip and bzip two by their extensions, but not zip. A zip file is an archive of several files. We read its raw bytes with the binary file source, and unpack it with Java’s `ZipInputStream`.

## Compression, for loading

| Format | Spark reads it? | Splittable? | Notes |
|---|---|---|---|
| gzip (.gz) | yes | no: 1 task per file | common, fast; keep files small, or recompress |
| bzip2 (.bz2) | yes | yes | smallest, but slow to compress and decompress |
| zip (.zip) | no |  | an archive: unpack entries yourself (binaryFile) |
| snappy / zstd in Parquet | yes | yes (per row group) | the right choice once data is in the lake |

A summary. Gzip is everywhere and fast, but can’t be split: one huge gzip file means one task, so ask sources for many moderate files. Bzip two is splittable and small, but slow. Zip isn’t a compression format for Spark at all: it’s an archive, so you unpack it. And once data is in the lake, store it as Parquet or Delta, compressed inside the format, as we saw in Chapter 11.

## When the schema changes without warning

| What changes | Example | What our framework does |
|---|---|---|
| a new column | `promo_code` appears | accept it, add it to bronze, and log it |
| a new name | `qty` becomes `quantity` | translate names that were agreed with the source |
| a missing column | `unit_price` disappears | null in bronze, and a warning |
| another type | `qty` is “two” | `try_cast` gives null, and the row goes into quarantine |
| garbage | the line isn’t CSV at all | quarantine, with the raw line and the file name |

Schema drift is when a source changes its structure without telling you. New columns are the easiest: accept them into bronze, deliberately, and log that it happened. Renames need an agreed mapping; otherwise the old column suddenly fills with nulls. A removed column should raise an alert. Values of the wrong type, and lines that aren’t data at all, are quarantined: kept, with the reason, the raw text and the file name, so someone can fix them, instead of silently dropped or failing the whole load.

## Files that arrive at any time

{{code 15/ingestion/src/main/scala/ingest/FileArrival.scala 1-30}}

`FileArrival` shows streaming ingestion of arriving files. A file is delivered into the inbox the way uploaders should do it: copied under a temporary name, then renamed, which is atomic. A reader never sees a half written file. Then a Structured Streaming query reads the inbox: `readStream`, with a schema, writing to a Delta table. The checkpoint location is where Spark remembers which files it has already processed. Trigger available now processes everything new and then stops, so the same code can run on a schedule, or continuously.

{{output 15-017}}

The plain CSV: 187 kilobytes, read with three tasks. The gzip file: one task, whatever its size, because gzip can’t be split. The bzip two file is smaller than one split, so one task here too. And the zip, read as if it were CSV: 411 rows of garbage, with a column name beginning with PK, the signature of a zip archive. Nothing failed: Spark happily read binary as text. That’s why ingestion must check what it reads. Read as bytes and unpacked, the zip holds two entries, store a and store b: 2501 and 1,501 lines, each including a header.

{{output 15-018}}

The first run: one file arrived, batch 0 processed 4,000 rows.

{{output 15-019}}

The next file arrives: batch 1 processed only the new file, 4,002 rows, including the two broken lines, which this simple stream lands as they are. Notice also that the stream used our fixed schema by position, so the renamed column loaded correctly but the new promo code column was ignored. A raw stream needs the same validation as the framework adds; we’d plug it in here.

{{output 15-020}}

Run again with no new file: batch 2, zero rows. The checkpoint remembers what was processed, so each file is ingested only once, however often the job runs.
