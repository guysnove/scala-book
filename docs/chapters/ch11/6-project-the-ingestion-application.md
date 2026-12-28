---
chapter: 11
lesson: 6
---

# Project: the ingestion application

## Describe each source

{{code 11/spark-io/src/main/scala/io/Ingest.scala 4-34}}

The project brings everything together. Each source is described by a case class: a name, a format, a path, a schema, reader options, a list of rules, and an optional parse function. Adding a source means adding a value, not writing a new program. The orders: CSV, our declared schema plus the corrupt record column, NA as null, PERMISSIVE mode. And four rules, each with the message to record when it fails: the line must be readable, quantity present, quantity positive, and a date present.

Customers: JSON with a declared nested schema: a struct for the address, an array for tags, a real date for since. Two rules. Products: JDBC from the H2 database, with a price rule. And events: text, with a parse function that applies our regular expression, and a rule that the timestamp and the milliseconds could be read. If a line does not match the pattern, `regexp_extract` gives an empty text, not null. A plain cast of an empty text stops the job in Spark 4, so we use `try_to_timestamp` and `try_cast`: they give null, the rule sees it, and the line goes to quarantine with its raw text.

## Read, check, write

{{code 11/spark-io/src/main/scala/io/Ingest.scala 35-65}}

One read function for every source: JDBC, text, or a file format with its schema; then the source’s parse step. Each run writes only to the folder of its own date, so every other date stays. That makes the job safe to rerun. Lineage columns: where each row came from, and the ingestion date. Then cache, because we use the data three times. The rules become one column expression: when the first rule fails, its message; otherwise the next rule; and null if every rule passed.

A null result counts as a failure too: coalesce with false. Good rows are those with no reason; bad rows have one. And the writes: good rows to the lake as Parquet, bad rows to quarantine as JSON, both in a folder for the ingestion date.

An earlier version used dynamic partition overwrite, which replaces only the partitions that are present in the new data. That has a trap: if somebody corrects all the bad rows and runs the day again, there are no new bad rows, so there is no partition to replace, and yesterday’s bad rows stay in quarantine. Writing directly to the folder of the date replaces it even when there is nothing to write.

We use `coalesce(1)`, because these are small daily batches: one file per day, not hundreds.

## First run

{{output 11-054}}

This is the run for 28 November. Orders: 3,004 read, 3,000 good, four bad. Customers: one bad, the broken line. Products and events: all good. The quarantined orders, with their reasons: three unreadable lines, each with its raw text, and O1NULL, with a missing quantity, which had no raw line because it was readable. One detail: in quarantine, the program renames the column `_corrupt_record` to `_raw_line`. The first version kept the original name, and when we read the JSON back, the JSON reader treated that name specially and showed it as null. And the lake has 3,000 orders for 28 November.

{{output 11-055}}

Run it again, for the same date, as if the job had been retried. Exactly the same counts, and still 3,000 orders for 28 November, not 6,000. The run replaced that date’s folder. The job is idempotent: running it twice is the same as running it once.

{{output 11-056}}

And this is a run for 29 November. The quarantine table shows only this run’s date. Now the lake has two partitions, 3,000 rows each, and the first day was left untouched. In production, the run date would come from the scheduler, and the source paths would point at that day’s files.

{{output 11-057}}

On disk: for each source, one folder per ingestion date, with one Parquet file in the lake, and one JSON file in quarantine. For products and events the quarantine file is empty: that day had no bad rows. This layout, raw sources in, a clean partitioned lake out, and a quarantine for the rest, is the basis of the bronze and silver layers you’ll build later in the book.

## A bad line, kept with its reason

{{code 11/spark-io/quarantine/orders/_ingest_date=2026-11-29/part-00000-cc774167-6eeb-4b1a-a0af-e183fd924bcf-c000.json 1-4}}

In the quarantine, each bad order is a JSON line: the fields that could be parsed, the reason, the source, the ingestion date, and the raw line exactly as it was in the file. Someone can now fix the source, or explain the problem to the supplier. Bad data is visible, not silently lost.
