---
chapter: 17
---

# Practice for chapter 17


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. The mapping-driven silver step

Read `conf/mappings/silver_dispensing.csv`. Find where `SilverDispensing` applies it, de-duplicates, hashes and merges.

<details markdown="1"><summary>Show the answer</summary>

See this chapter and `chapter_runs.log`, sections `p_*`.

</details>

### 2. Run, re-run, backfill, resume

Show that re-running is safe. Inject a failure in a backfill and resume with the same command.

The lessons of this chapter show this step by step, with the real results.

### 3. Late data and reprocessing

Find the gold dates the 6 Nov batch recomputed. Re-deliver 4 Nov and reprocess it.

The lessons of this chapter show this step by step, with the real results.

### 4. A gold table from configuration

Add a `gold_payer_mix` step using `etl.steps.GoldSql`, with SQL over `changed_dispensing`: transactions, revenue and revenue share per day and payer. Run 1 and 2 Nov. Explain why 1 Nov produced no rows.

<details markdown="1"><summary>Show the answer</summary>

```
2026-11-01  gold_payer_mix  SUCCEEDED  0 -> 0   nothing changed upstream: no dates to recompute
2026-11-02  gold_payer_mix  SUCCEEDED  6,119 -> 3   recomputed 2026-11-02
|2026-11-02|CASH     |1517 |61522.05 |25.1|
|2026-11-02|INSURANCE|1510 |60554.82 |24.7|
|2026-11-02|PUBLIC   |3092 |123103.17|50.2|

```
The step exists only as configuration. 1 Nov produced no rows: its latest silver run was the forced re-run, which changed nothing, so it affected no dates. A new table needs a rebuild mode (see the workbook extension).

</details>

## Independent exercises

### A. A missing file

Run 8 November. Which steps fail, which are blocked, and which still run? What exit status does the run report?

<details markdown="1"><summary>Show the answer</summary>

```
2026-11-08  bronze_dispensing  FAILED   FileNotFoundException: no file for 2026-11-08: …
2026-11-08  silver_products    SUCCEEDED
2026-11-08  silver_stores      SUCCEEDED
2026-11-08  silver_dispensing  BLOCKED  upstream failed: bronze_dispensing
2026-11-08  gold_*             BLOCKED  upstream failed: silver_dispensing
run returned ok = false

```

</details>

### B. Late arrivals

Using silver’s audit columns and `ops.step_runs`, list the rows that arrived in a later batch than their event date, and the gold dates each batch recomputed.

<details markdown="1"><summary>Show the answer</summary>

```
|2026-11-06 |2026-11-03|150 |3|                    (arrived_in_batch, event_date, rows, days_late)
|2026-11-06|2026-11-03,2026-11-06|                   (gold dates recomputed by the 6 Nov batch)

```
The first version of this query failed with a GROUP BY error (`datediff` used a column that was not grouped). It was fixed and re-run; both runs are recorded in the verification README.

</details>

### C. Reconcile the layers

For each batch, check that bronze rows minus duplicates equals distinct transactions equals silver rows from that batch. Then check that gold revenue equals silver revenue on every date.

<details markdown="1"><summary>Show the answer</summary>

Every batch: bronze − duplicates = distinct transactions = silver rows (21–32 duplicates per day). Gold equals silver on all 7 dates: 1,656,916.43.

</details>
