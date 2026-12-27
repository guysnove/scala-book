---
chapter: 15
---

# Practice for chapter 15


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. A resilient API client

Exercise each behavior:

- a wrong token gives 401, which is not retried;
- 429 waits for Retry-After;
- 503 backs off;
- after a crash, the client resumes from the state file.

<details markdown="1"><summary>Show the answer</summary>

See this chapter and `chapter_runs.log`, sections `apidemo`, `apilog`, `p_*` and `arrival*`.

</details>

### 2. Incremental loads

1. Run a full load, then an incremental load after the source changes, then a run with nothing new.
2. Read the audit table and the reconciliation.

The lessons of this chapter show this step by step, with the real results.

### 3. File arrival

1. Deliver files one at a time with an atomic rename.
2. Process them with `readStream`, a checkpoint and `Trigger.AvailableNow`.

The lessons of this chapter show this step by step, with the real results.

### 4. Add a source

Implement `IngestSource` for gzip-compressed JSON returns. Run it twice, then check:

- the audit rows;
- the quarantined line;
- that the second run read nothing.

<details markdown="1"><summary>Show the answer</summary>

```
returns    read     301  written     300  rejected    1
returns    read       0  written       0  rejected    0   no new files

```
The new source is about 20 lines. Audit, quarantine and the file manifest come from the framework.

</details>

## Independent exercises

### A. Detect deletes

Read only the keys of `customers` from the source. Anti-join bronze against them to find deleted customers, then record them in `ops.deleted_keys` with a MERGE, so a re-run adds nothing new.

<details markdown="1"><summary>Show the answer</summary>

```
keys in source: 2020, distinct keys in bronze: 2030, deleted at source: 10   (C1991 … C2000)
num_inserted_rows 10

```
Reading only the keys is cheap compared with a full extract.

</details>

### B. The watermark edge

1. Commit a customer whose `updated_at` equals the current watermark.
2. Show that `>` misses it.
3. Show that `>=` plus an anti-join on (key, updated_at) catches it, without duplicating what bronze already has.

<details markdown="1"><summary>Show the answer</summary>

```
current watermark for customers: 2026-11-06 11:00:00
updated_at >  watermark: 0 rows (C9999 missed)
updated_at >= watermark: 31 rows, of which 1 not already in bronze: C9999

```

</details>

### C. Parallel JDBC

Read `payments` with 1 connection, then with 4 (`partitionColumn = payment_id`, bounds 1…24,000). Time both twice, and check the rows per partition. Does parallelism help on this small local database?

<details markdown="1"><summary>Show the answer</summary>

```
1 connection   (1 partition)   2.28 s
4 connections  (4 partitions)  0.71 s
1 connection   (1 partition)   0.64 s     <- warm
4 connections  (4 partitions)  0.69 s
rows per partition: 6001, 5999, 5999, 6001

```
On a small embedded database, parallel reads gave no gain once warm. Parallelism pays off when the table is large and the database (ideally a replica) can serve several connections. Be careful not to overload a production primary.

</details>
