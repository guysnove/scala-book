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

- **401:** one attempt, then an error. Trying again can’t repair a wrong token.
- **429:** the client waits one second, as `Retry-After` says, and tries again.
- **503 on page 7:** the client waits longer after each failure. The page then arrives.
- **After the crash:** five pages were saved, so the client goes on with page 6. In the end there are 13 pages with 1,234 products.

The server’s own log in [Loading from an API](3-loading-from-an-api.md) shows the same story from the other side.

</details>

### 2. Incremental loads

1. Run a full load, then an incremental load after the source changes, then a run with nothing new.
2. Read the audit table and the reconciliation.

<details markdown="1"><summary>Show the answer</summary>

| Run | Products | Customers | Payments |
|---|---|---|---|
| full load | 1,234 | 2,000 | 20,000 |
| after the changes | 49 | 80 | 4,500 |
| nothing new | 0 | 0 | 0 |

The reconciliation finds one difference. The source has 2,020 customers and bronze has 2,030. The ten extra ones were deleted at the source, and a watermark can never see that.

</details>

### 3. File arrival

1. Deliver files one at a time with an atomic rename.
2. Process them with `readStream`, a checkpoint and `Trigger.AvailableNow`.

<details markdown="1"><summary>Show the answer</summary>

- The first run finds one file: batch 0, with 4,000 rows.
- The second run finds only the new file: batch 1, with 4,002 rows.
- A run without a new file reads nothing.

The checkpoint remembers which files are done. The rename makes a file appear in one step, so the stream never reads half a file. See [Loading files](2-loading-files.md).

</details>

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
