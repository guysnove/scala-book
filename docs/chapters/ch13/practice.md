---
chapter: 13
---

# Practice for chapter 13


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-sql-top}}

{{exercise sql-latest}}

{{exercise sql-paid}}

{{exercise sql-idempotent}}

## Guided exercises

### 1. SQL, step by step

1. Put customers into tiers by delivered spend, using CTEs and `CASE`.
2. Find the top 3 countries per year with `rank()` and `QUALIFY`.
3. Build a calendar with `WITH RECURSIVE` and `LEFT JOIN` the orders to it.

<details markdown="1"><summary>Show the answer</summary>

See this chapter and `chapter_runs.log`, sections `sqlsubqueries`, `sqlwindows`, `deltadml` and `deltahistory`.

What did the RESTORE also undo? It undid version 3, a correct single-row INSERT. Instead of restoring the whole table, you can re-insert only the deleted rows: `INSERT INTO t SELECT … FROM t VERSION AS OF 1 WHERE channel = 'STORE'`.

</details>

### 2. Change a Delta table

1. Run an `UPDATE` and a `DELETE`.
2. `MERGE` day 1’s changes, keeping only the latest change per order.
3. Read each commit’s `operationMetrics`.
4. Switch on deletion vectors and delete again. Compare `numCopiedRows`.

The lessons of this chapter show this step by step, with the real results.

### 3. Undo a mistake

1. Read `DESCRIBE HISTORY`.
2. Read the table with `VERSION AS OF` and `TIMESTAMP AS OF`.
3. Diff two versions with `EXCEPT`.
4. `RESTORE` the table. What did the restore also undo?

The lessons of this chapter show this step by step, with the real results.

### 4. DataFrame → SQL

Rewrite "the top 2 products by 2026 delivered revenue in each category" in SQL, using a CTE, `dense_rank()` and `QUALIFY`. Then check:

- Do the SQL and DataFrame versions return the same rows?
- Do their physical plans use the same operators?

<details markdown="1"><summary>Show the answer</summary>

```
|Books      |P168      |Product 168|1016237.76|1  |
|Books      |P054      |Product 54 |971728.70 |2  |
... (2 per category, 6 categories)
same answer: true
same physical operators: true

```

</details>

## Independent exercises

### A. What changed?

Using time travel on `silver.orders`, compare the version written by the first daily load with the current table. Count:

- the status transitions (was → now);
- the orders added since that load.

<details markdown="1"><summary>Show the answer</summary>

```
first daily load: version 3
|PLACED|DELIVERED| 20000|
orders_added_since: 40000

```
The only transitions are day 1’s new orders: they were PLACED at version 3 and DELIVERED by day 3. The 40,000 orders added since are days 2 and 3. Day 2’s orders went from PLACED to SHIPPED, but they were not in version 3, so they appear only as additions.

</details>

### B. Erasure, for real

On a copy of the customers table:

1. `DELETE` customer C01234.
2. Show that `VERSION AS OF 0` still returns them.
3. `VACUUM` the table (with the retention check disabled, as a demo only) and show that the old version can no longer be read.

<details markdown="1"><summary>Show the answer</summary>

```
before: 1 row for C01234
after DELETE: now 0, but VERSION AS OF 0 still has 1
Deleted 1 files and directories in a total of 1 directories.
after VACUUM, VERSION AS OF 0 -> cannot be read: [FAILED_READ_FILE.FILE_NOT_EXIST] …

```
A DELETE only removes the data from the current version. VACUUM removes the old files. Production keeps the 7-day retention, so plan erasure deadlines around it. This is a technical illustration, not legal advice.

</details>

### C. A guarded MERGE

1. Add `CHECK (amount > 0)` to a copy of the October orders.
2. `MERGE` a batch of 1,000 new orders in which 3 have a negative amount. What happens?
3. Write the bad rows to a quarantine table with a reason, and merge the rest.

<details markdown="1"><summary>Show the answer</summary>

```
MERGE the whole batch -> REJECTED: [DELTA_VIOLATE_CONSTRAINT_WITH_VALUES] CHECK constraint positive_amount …
rows added: 0 (all or nothing)
num_inserted_rows 997
rows added: 997; quarantined: 3

```

</details>
