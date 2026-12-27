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

1. 8,300 customers are gold, 7,800 are silver and 1,800 are bronze.
2. The UK, Germany and France are the top three in both years.
3. The calendar has one row for every day. 1 and 2 November show zero orders. A plain `GROUP BY` could not show these days, because they have no rows.

The queries and their full output are in [Joins, subqueries and CTEs](2-joins-subqueries-and-ctes.md) and [Advanced SQL, windows and plans](3-advanced-sql-windows-and-plans.md).

</details>

### 2. Change a Delta table

1. Run an `UPDATE` and a `DELETE`.
2. `MERGE` day 1’s changes, keeping only the latest change per order.
3. Read each commit’s `operationMetrics`.
4. Switch on deletion vectors and delete again. Compare `numCopiedRows`.

<details markdown="1"><summary>Show the answer</summary>

- The `UPDATE` changes about 77,000 rows, but copies about 922,000 others, because Delta writes both files again.
- The `MERGE` updates 15,000 orders and inserts 20,000.
- With deletion vectors, the next `DELETE` removes 6,310 rows, and `numCopiedRows` is 0. Delta only marks the rows as deleted.

So deletion vectors save writing. Finding the rows still takes time. See [Changing data, and time travel](6-changing-data-and-time-travel.md).

</details>

### 3. Undo a mistake

1. Read `DESCRIBE HISTORY`.
2. Read the table with `VERSION AS OF` and `TIMESTAMP AS OF`.
3. Diff two versions with `EXCEPT`.
4. `RESTORE` the table. What did the restore also undo?

<details markdown="1"><summary>Show the answer</summary>

The history shows the mistake as version 2: a `DELETE` of 9,228 store orders. `VERSION AS OF 1` still has them, and `EXCEPT` shows which rows differ between two versions.

The restore also undid version 3, a correct insert of one row. Instead of restoring the whole table, you can put back only the deleted rows: `INSERT INTO t SELECT … FROM t VERSION AS OF 1 WHERE channel = 'STORE'`.

</details>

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
