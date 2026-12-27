---
chapter: 18
---

# Practice for chapter 18


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Snapshot diff

Classify the changes from 1 to 2 Nov using snapshots only, then compare with the change feed.

<details markdown="1"><summary>Show the answer</summary>

| Change | Snapshots say |
|---|---|
| inserted | 2,000 |
| updated | 6,000 |
| deleted | 103 |
| unchanged | 13,897 |

The first three add up to 8,103 changes. The file with the change feed has only 7,903 different events for that day, because 200 arrive later, in the file of 4 November. So a feed gives more detail, but it may not be complete yet.

</details>

### 2. Apply CDC with MERGE

Apply the changes, handling:

- duplicates;
- held transactions;
- the lsn guard;
- tombstones;
- SCD 1 and SCD 2.

<details markdown="1"><summary>Show the answer</summary>

- **Duplicates:** keep one event for each `lsn`.
- **Held transactions:** apply a transaction only when all its events have arrived. In batch 2, 267 events wait.
- **The guard:** update only when the new `lsn` is higher.
- **Tombstones:** a deleted claim stays, with `is_deleted = true`, so that an old change can’t bring it back.
- **SCD 1 and SCD 2:** `claims_current` has the latest state. `claims_history` has every version.

See [From change feed to ready changes](2-from-change-feed-to-ready-changes.md) and [MERGE, and history](3-merge-and-history.md).

</details>

### 3. Crash, recover, correct history

Crash batch 3 with `--crash`, then re-run it. In batch 4, follow claim CL0000095 as its history is re-split.

<details markdown="1"><summary>Show the answer</summary>

After the crash, the same command finds the same 8,109 changes. It skips all of them, because silver already has them, and then records the progress. The data does not change.

In batch 4, a late change for CL0000095 arrives. Its history had two versions, SUBMITTED and DENIED. Now ADJUDICATED goes between them, and the first version ends earlier, on 2 November at 16:32. The current table stays as it is, because DENIED is newer. See [Late records, schemas and tests](5-late-records-schemas-and-tests.md).

</details>

### 4. Point in time from history

For each day, reconstruct the live claims at 23:59:59 from `silver.claims_history`, then compare them with that day’s snapshot.

<details markdown="1"><summary>Show the answer</summary>

```
as of 2026-11-01 23:59:59: history 20,000 claims, snapshot 20,000; differences 0 / 0
as of 2026-11-02 23:59:59: history 21,897 claims, snapshot 21,897; differences 0 / 0
as of 2026-11-03 23:59:59: history 23,786 claims, snapshot 23,786; differences 0 / 0
as of 2026-11-04 23:59:59: history 25,668 claims, snapshot 25,668; differences 0 / 0
as of 2026-11-05 23:59:59: history 27,548 claims, snapshot 27,548; differences 0 / 0

```
On 2 and 3 Nov the current table did not match the source (late events). After correction, history reproduces those days exactly.

</details>

## Independent exercises

### A. Does order matter?

Read the 3 and 4 Nov files in that order. Compare "last row delivered wins" with "highest lsn wins". How many claims differ, and why?

<details markdown="1"><summary>Show the answer</summary>

```
claims seen in the 3 and 4 Nov files: 14,303; status differs between 'last in file' and 'highest lsn': 1,615

```
Two causes:

- late events, delivered after newer ones;
- Spark doesn’t read files in the order you list them: it packs files into partitions largely by size.

Position in the input is not an order. The lsn is.

</details>

### B. What history enables

Calculate:

- the average number of days from SUBMITTED to a decision (PAID or DENIED), by final status;
- the number of versions per claim.

<details markdown="1"><summary>Show the answer</summary>

```
DENIED  1,299 claims  3.0 days      PAID  4,869 claims  3.0 days
28,000 claims, 51,222 versions, 1.83 versions per claim

```
The simulation moves a claim at most one step a day, so the durations are artificially regular.

</details>

### C. Reprocess an old batch

Delete 2 Nov’s rows from `ops.applied_events` and process 2 Nov again. Show that the current table, the history table and the live total amount are unchanged.

<details markdown="1"><summary>Show the answer</summary>

```
before: [28000,51222,28779327.59]
… late 7636 … current: skipped 7636 … history: inserted 0, updated 0 …
after:  [28000,51222,28779327.59]  -> unchanged

```
The reconciliation printed inside the re-run compares silver (now at 5 Nov) with the 2 Nov snapshot, so DIFFERENT is expected.

The first attempt at the solutions did not compile: `desc(Column)` in `OrderMatters`. It was fixed (`col(...).desc`) and all four solutions were re-run. `OrderMatters` was then changed to read the 3 and 4 Nov files: on 1 and 2 Nov the two methods happened to agree (0 differences). 

</details>
