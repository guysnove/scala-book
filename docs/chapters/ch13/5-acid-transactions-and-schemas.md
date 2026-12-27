---
chapter: 13
lesson: 5
---

# ACID transactions and schemas

## ACID transactions

### Four promises

|  | Means | In Delta Lake |
|---|---|---|
| Atomicity | all of a change happens, or none of it | a commit is one log file; a failed job never writes it |
| Consistency | rules hold before and after | schema enforcement, NOT NULL and CHECK constraints |
| Isolation | concurrent work doesn’t see half-done changes | readers use a snapshot (a version); writers use optimistic concurrency |
| Durability | a committed change survives | the log and data files live in durable storage |

ACID is what databases promise about transactions. Atomicity: all of a change happens, or none of it. In Delta, a commit is a single log file, so a job that fails never commits. Consistency: the rules hold before and after each change. Delta enforces the schema, and constraints that we’ll add. Isolation: concurrent work doesn’t see half finished changes. Each reader uses one version, a snapshot, and writers check for conflicts when they commit. And durability: once committed, the change survives, because everything is stored in durable storage.

### Let a job fail halfway

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaAcid.scala 3-35}}

`DeltaAcid` tests the first promise. The million orders, written twice: once as a plain Parquet folder, once as a Delta table. Then a daily rebuild that fails part way: one bad row in the source raises an error, after other tasks have already written their files. We overwrite the Parquet folder with it, and count what’s left. And the same failing overwrite on the Delta table. Then two writers at the same time, on two threads: an UPDATE and a DELETE of overlapping rows.

{{output 13-047}}

Both overwrites failed, as planned. Now look at what’s left. The Parquet folder can’t even be read: unable to infer schema. In overwrite mode, Spark deleted the old files first, then the job failed before writing the new ones. A million orders, gone, by a job that failed. The Delta table: a million rows, still version 0.

The failed job’s files may be on disk, but no commit points to them, so no reader sees them. That one difference is why table formats exist. Two writers. One committed; the other failed with a `ConcurrentAppendException`: a transaction conflict. Which one wins depends on timing: in an earlier run, it was the other way round. The history shows only the winner’s commit.

### Conflicts are found at the commit

{{diagram 13-048}}

How did Delta detect the conflict? Both writers started from version 1, and both read the same files. Writer 2 finished first, and created commit 2. Writer 1 then tried to create commit 2, found it taken, and checked: did the new commit change files I read? Yes, so its result would be based on stale data: conflict.

If the commits had touched different files, for example two appends, Delta would simply have committed it as version 3. This is optimistic concurrency. No locks while working; conflicts are detected at commit time, and the losing job retries. It works well when conflicts are rare, which is why pipelines usually give each table a single writer.

## Schema enforcement and evolution

### Three attempts to add rows

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaSchema.scala 3-32}}

`DeltaSchema`. A customers table in Delta. Attempt 1: append rows with an extra column, loyalty tier. Two: append rows where the signup date is the text “yesterday”. Three: the extra column again, but with `mergeSchema` set to true. Then constraints: a CHECK that the segment is one of two values, and a row that breaks it. And NOT NULL, two ways.

{{output 13-050}}

One: rejected, a metadata mismatch. Delta’s schema enforcement refuses data that doesn’t match the table. A plain Parquet folder would have accepted it, and you’d have files with different schemas. Two: rejected too. Delta tried to convert the text to a date, as an INSERT would, and ANSI mode failed on “yesterday”. Three: with `mergeSchema`, the write succeeded and the table gained a column. The new rows have GOLD; existing rows, like customer 1, have null. Schema evolution is allowed, but only when you ask for it.

{{output 13-051}}

The CHECK constraint was added, and Delta checked that existing rows satisfy it. Then a row with segment VIP was rejected, with the failing values in the message. NOT NULL: you can’t add it to an existing nullable column in Delta, so a null `customer_id` got in. Declare NOT NULL when you create the table, and then a null is rejected. Finally ADD COLUMNS, with a comment documenting what the column means.

{{output 13-052}}

The schema now has seven columns, and every change, the writes, the constraint and the new column, is a version in the history.
