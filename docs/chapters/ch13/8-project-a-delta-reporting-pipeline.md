---
chapter: 13
lesson: 8
---

# Project: a Delta reporting pipeline

## One day in the pipeline

{{diagram 13-069}}

`ReportingPipeline` has three commands: init creates the tables; run, with a date, processes one day; and report shows the results. One day has five steps. Bronze: land the day’s raw file as it is. Silver: keep the latest change per order, and MERGE it into the orders table. Erasure: if customers asked to be forgotten, delete their records. Gold: rebuild the reports with SQL. And checks: the counts must reconcile, or the run fails loudly. Every step must also be safe to re-run: if a run fails half way, you fix the problem and simply run the same day again.

## Create the tables

{{code 13/spark-lakehouse/src/main/scala/lake/ReportingPipeline.scala 25-53}}

`init` starts from nothing, so it first deletes three databases with very common names: bronze, silver and gold. On a shared system, that could be somebody else’s work. That is why `requireLab` comes first. It stops the program unless Spark runs on this computer, with its tables inside this project’s folder. Every command that deletes should check where it is before it starts.

Then it creates the three databases. The bronze table keeps every raw change, plus the ingest date and the source file name, for lineage: you can always trace a row back to the file it came from. `silver.orders`: one row per order. `order_id` is declared NOT NULL, and deletion vectors are on, because this table gets many small updates. A CHECK constraint allows only the five known statuses. Then the million historical orders are loaded, and the gold reports built for the first time.

## Step 1: bronze

{{code 13/spark-lakehouse/src/main/scala/lake/ReportingPipeline.scala 55-70}}

The program reads the day’s JSON, with the hidden `_metadata` column, which tells us each row’s source file name. It finds columns that it hasn’t seen before, like `coupon_code`, and reports them. Then it writes with `replaceWhere`: replace only the rows for this ingest date. Run day 3 twice, and the second run replaces the rows of day 3 instead of adding them again. That’s what makes bronze idempotent. `mergeSchema` is set only when a new column has arrived, so schema changes are deliberate, and visible in the log.

## Step 2: silver

{{code 13/spark-lakehouse/src/main/scala/lake/ReportingPipeline.scala 72-95}}

From the day’s bronze rows, QUALIFY keeps only the latest change per order: duplicates and superseded changes disappear. One detail: an update may contain only what changed, for example a new status without the amount. If an order is placed and shipped on the same day, the latest change alone would lose the amount. `last_value(amount, true)` takes the last amount that was really sent. A label, user metadata, is stored with each commit, so the history says which day a version belongs to. The MERGE, with schema evolution, so the `coupon_code` column of day 3 can be added to silver. WHEN MATCHED, update only if the change is newer than what we hold: late events can’t overwrite newer information.

WHEN NOT MATCHED, insert. And we take the counts from MERGE’s own result. A first version of this code read the latest history entry instead, and reported wrong numbers on a re-run: when a MERGE changes nothing, Delta writes no commit, so the latest entry belonged to an earlier operation.

## Steps 3 and 5: erasure and checks

{{code 13/spark-lakehouse/src/main/scala/lake/ReportingPipeline.scala 97-120}}

For the erasure, `DELETE` and `UPDATE` can’t be used here: Delta doesn’t accept a subquery in their condition. MERGE does the same job with a join: WHEN MATCHED THEN DELETE removes the customer’s record, and a second MERGE unlinks their orders, so revenue totals stay correct. This covers only the two silver tables. The raw changes in bronze still connect the order to the customer, so a real erasure must clean bronze too. And the old files stay on disk: with deletion vectors, Delta only marks the rows as deleted. `REORG TABLE … APPLY (PURGE)` rewrites the files without them, and `VACUUM` removes the old files after the retention period. The checks: one row per `order_id`, no missing amounts, and the gold report’s total equals silver’s count. If not, the program fails with an error, so a scheduler would alert someone.

## Step 4: gold

{{code 13/spark-lakehouse/src/main/scala/lake/ReportingPipeline.scala 122-141}}

The gold tables are plain SQL, CREATE OR REPLACE TABLE AS SELECT, which in Delta is a new version, not a drop and create, so the reports have history too. Daily sales per channel, with canceled and returned orders counted separately, and net revenue using FILTER. And revenue per country and month, with a CTE that left joins customers, so erased customers become UNKNOWN instead of disappearing, and a rank within each month.

{{output 13-075}}

Init: two silver tables and three gold tables, a million orders and 20,000 customers in silver.

{{output 13-076}}

35,000 raw rows landed in bronze. No duplicates. The MERGE inserted 20,000 new orders and updated 15,000 that shipped. The gold rebuild took about a minute on this shared two core machine. And the checks: 1,020,000 orders, as many distinct ids, the gold total matches, and no missing amounts. OK.

{{output 13-077}}

40,500 raw rows, but 40,000 orders after keeping the latest change: the 500 rows sent twice were removed. Bronze still has all 40,500, exactly as received. 20,000 inserted, 20,000 updated, and the checks pass.

## Day 3: a new column, late events, erasure

{{output 13-078}}

Day 3 brings everything at once. There is a new column, `coupon_code`: the pipeline saw it and evolved the schema, on purpose and visibly. 60,200 changes. 20,000 inserted, 40,000 updated, and 200 ignored: the late events, older than what silver already held. Without the condition in WHEN MATCHED, those orders would have gone back to PLACED. Erasure: three customer records deleted, and 172 of their orders unlinked. Note the message: older versions of the table still contain them. And the checks pass: 1,060,000 orders.

{{output 13-079}}

Now the real test: run day 3 again, as you would after fixing a failure. Bronze replaced the rows of day 3: still 60,200, not double. The MERGE inserted nothing and updated nothing: every change was already applied, so none was newer than what silver holds. The erasure found nothing left to do. Same counts, same checks. A pipeline you can safely re-run is one you can safely operate.

{{output 13-080}}

The report. Order status: 708,000 delivered, 118,000 placed, and the time of the last change for each status.

{{output 13-081}}

Daily sales: 31 October, the last day of the history, then about 20,000 orders a day in November, across the three channels. No cancellations yet in November: the changes only moved orders forward.

{{output 13-082}}

And November by country: the UK first, and a row called UNKNOWN: 15 orders from erased customers. The revenue is still counted, but it’s no longer linked to a person.

{{output 13-083}}

`silver.orders`’ history, with our labels: create, the constraint, the initial load, then one MERGE per daily load, and the erasure. The second run of day 3 made no commit at all.

{{output 13-084}}

Time travel, after each daily load. After day 1, 113,000 are shipped. Day 2 adds 20,000 shipped; day 3, 20,000 delivered. Placed stays the same, because each day’s new orders replace the ones that moved on. A question like “What did this report look like on Tuesday?” becomes a single query. And the coupons: 2,000 orders with WELCOME10, the new column, and null for older orders.

{{output 13-085}}

On disk: one folder per database, and one per table, all in `spark-warehouse`, plus the tables of the earlier lessons. The log of `silver.orders` has seven commits, 0 to 6. The folder `_staged_commits` is created by newer Delta versions for a commit protocol our tables do not use; it is empty here. In production, the same layout would live in cloud object storage, with a shared catalog instead of a local metastore.
