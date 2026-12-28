---
chapter: 30
lesson: 1
---

# The platform and its sources

## The platform

### From two senders to the reports

{{diagram 30-002}}

Claims arrive from two senders: a clearinghouse, sending CSV files, sometimes compressed, and a provider portal, sending JSON. The ingest step fingerprints each file, validates it, and decides whether to load it. Bronze keeps every row exactly as received, with where it came from. Silver keeps valid claims, their latest version, and every version in a history table. And a third source, an enrollment system in an Azure SQL database, feeds members’ plans, kept with their history. Gold builds the reports, and the monitor from Chapter 29 judges every day. One Databricks job runs all of it, one day per run.

### The ten tests

| # | Test | How it ran |
|---|---|---|
| 1 | a new input file | day 6: a CSV.gz and a JSON file, in dev |
| 2 | an invalid record | C90000001, a negative amount, in the JSON file |
| 3 | a duplicate file | day 6 re-sent under another name |
| 4 | an updated transaction | C00000123, version 9 of a claim from day 1 |
| 5 | a late-arriving record | C90000002: care on 15 August, sent on 6 November |
| 6 | a failed job | two real, unplanned failures, then a cut-off file on day 7 |
| 7 | a retry | task retries, and run repairs with the right day |
| 8 | a full reprocessing request | the reprocessing job: every claim table rebuilt from bronze |
| 9 | a slow Spark operation | measured locally on 1.5 million rows, then fixed |
| 10 | a deployment to a separate environment | release v2.0.1 to production, with approval |

The platform must pass ten tests. Five are about data: a new file, an invalid record, a duplicate file, an update to a claim, and a record that arrives late. For each, we planted a marked claim, so we can follow it through every table. Five are about operations: a failed job, a retry, a full reprocessing request, a slow Spark operation, and a deployment to a separate environment. The failed job happened three times; twice by accident. That’s what makes it a real test.

## Sources and ingestion

### Four kinds of input

| Source | Sent by | Format | In this platform |
|---|---|---|---|
| CSV files | clearinghouse | comma-separated, header | since Chapter 25 |
| compressed files | clearinghouse | CSV.gz (gzip) | read directly; Spark decompresses |
| JSON files | provider portal | one JSON object per line | new: a second reader |
| relational extract | enrollment system | Azure SQL table, over JDBC | new: member plans, daily |
| REST API, Kafka (optional) | - | - | taught in Chapters 15 and 23; not used here |

Four kinds of input. CSV files from the clearinghouse, as since Chapter 25; the same files compressed with gzip, which Spark reads directly; JSON files from a provider portal, one object per line; and a relational extract: member plans from an enrollment system, read over JDBC from the free Azure SQL database we created in Chapter 26. Two more sources would be possible, a REST API and Kafka events. You built both in Chapters 15 and 23. This project doesn’t use them.

### A source is one line of configuration

{{code 30/claims-platform/src/main/scala/platform/Sources.scala 3-20}}

Each source is a line of configuration: a name, the system that sends it, a format, a folder, and a file name pattern whose first group is the claims day. Everything else, reading, tracking, validation and bronze, is generic. So adding a sender is adding one entry, and a test. Exercise A does exactly that.

### Find every file, and take its fingerprint

{{code 30/claims-platform/src/main/scala/platform/FileTracker.scala 15-29}}

We read each source’s folder with Spark’s binary file reader, which gives every file’s path, size, time and bytes. Notice the comment: the first version used a lower level file API, and failed in the cloud. You will soon see why. The fingerprint is a SHA-256 hash of the bytes, computed by Spark next to the data. Two files with the same bytes have the same fingerprint, whatever their names.

### Check a file before you read its rows

{{code 30/claims-platform/src/main/scala/platform/FileTracker.scala 31-55}}

This check comes before a single row is loaded. A compressed file is decompressed and read to the very end: a file cut off during transfer fails here, instead of half loading. And the first line must match the contract: for CSV, the exact header; for JSON, the contract’s fields, at the top level of the first record. It really reads the record as JSON. Searching for the words in the text would accept a line where the names only appear inside a comment. A sender who changes the format is stopped at the door.

There must also be at least one row after the header. A file with a perfect header and no rows looks correct, but it would replace a full day with nothing. If a sender really can have a day without claims, agree on a clear way to say so, for example a small extra file that says “0 rows”.

### Load it, skip it, or refuse it

{{code 30/claims-platform/src/main/scala/platform/FileTracker.scala 57-70}}

Then the decision for each file. The rule: the same bytes under another name is a duplicate. But the same file name again is a rerun of that file, and is loaded again, so a retry or a repair always works. And if two copies arrive in the same batch, the second is the duplicate. A small detail, the kind tests find.

### Bronze, and a record of every file

{{code 30/claims-platform/src/main/scala/platform/Ingest.scala 20-57}}

The ingest step puts it together: find the files, decide, then read the loaded ones with their source’s reader, and write bronze, replacing the whole day, so the step is idempotent. Every decision is recorded in a file log table: name, fingerprint, status, reason and rows. And a rejected file fails the run, on purpose, so a person looks at it.

### A whole day, or nothing

“Replace the whole day” is safe only if you have the whole day. Think of day 6: 300,000 rows from the clearinghouse and 2,003 from the portal. Somebody runs the day again, and this time the portal file is damaged, or missing. If the step loads what it can, it replaces 302,003 rows with 300,000. The run may even fail afterwards. But a failed run and an unchanged table are two different promises.

So this step makes two checks before it touches bronze:

- If any file of the day is rejected, nothing is loaded. A file with no rows is rejected too. The good files get the status WAITING in the file log.
- If bronze already holds a file of this day, and that file is no longer in the landing folder, the step stops. Replacing the day would lose its rows.

The first version checked for rejected files only after writing. The test with the damaged file, later in this chapter, did not find that, because on that day the damaged file was the only one. A new test, `WholePlatformSpec`, breaks one of two files, and then removes it.

Two cases remain. If a file is missing on the very first run, the platform can’t know it. And if a file has 290,000 good rows instead of 300,000, every check passes. Only the sender can tell, with a list of the files and the number of rows in each.
