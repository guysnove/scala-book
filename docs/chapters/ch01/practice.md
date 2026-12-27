---
chapter: 1
---

# Practice for chapter 1


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise greeting}}

## Guided exercises

### 1. Change a program, break it, read the error

Folder: `code/01/hello`

1. Open the `hello` folder in VS Code. Open a terminal (*Terminal → New Terminal*) and run `sbt run`. Find the line `3 orders at 25 each: 75`.
2. In `src/main/scala/Hello.scala`, change `orders` to `7` and `pricePerOrder` to `12`. **Predict** the output, then run `sbt run`.
   Notice that the message still says "3 orders at 25 each". Fix the text too, and run again.
3. Break it on purpose: delete the closing `"` in the `println` line. Run `sbt compile`. Write down: the file, the line, the column, and the message.
4. Put the `"` back. Run `sbt compile`, then `javap -c 'target/scala-2.13/classes/Hello$.class'` and find the `imul` instruction (integer multiply).

<details markdown="1"><summary>Show the answer</summary>

After the change (`code/01/solutions/guided-1/Hello.scala`):

```
[info] running Hello
7 orders at 12 each: 84

```
With the closing quote removed, `sbt compile` reports:

```
[error] .../hello/src/main/scala/Hello.scala:7:42: unclosed string literal
[error]     println(s"7 orders at 12 each: $total)
[error]                                          ^
[error] one error found

```
Read it as: file `Hello.scala`, line 7, column 42, problem "unclosed string literal"; the `^` points at where the compiler gave up. The cause is the missing `"`. Nothing ran: the compiler stopped the mistake before the program could start.
`javap -c` shows `imul` in the bytecode of `main`: the multiplication `orders * pricePerOrder`.

</details>

### 2. Find the broken rows yourself (data profiling)

Folder: `code/01/retail-pipeline`

1. Generate the data: `sbt "runMain retail.GenerateData data"`.
2. Run `bash profile.sh` (or type its five commands one by one: open the file to see them).
3. Write down the five numbers. The generator breaks about 1 sale in 1,000 with an impossible time, 3 in 1,000 with a negative quantity, 2 in 1,000 with a missing store, and sends about 2 in 1,000 twice. Do your counts roughly match these rates?
4. Bonus: run `bash profile.sh data/landing/sales_2026-11-15.csv` for the last day.

<details markdown="1"><summary>Show the answer</summary>

`bash profile.sh` on `sales_2026-11-09.csv`:

```
lines:            146227
impossible times: 143
negative qty:     414
missing store:    305
duplicated ids:   329

```
146,226 sales (lines minus the header). Rates per 1,000: impossible ≈ 1.0, negative ≈ 2.8, missing store ≈ 2.1, duplicated ≈ 2.2: matching the generator’s 1, 3, 2 and 2 per 1,000. (Profiling with `grep` is approximate: for example `,-` would also match a negative price, if there were any. That is exactly why the real checks are done with typed data in Spark.)

</details>

### 3. Run the pipeline and the parallel demo

Folder: `code/01/retail-pipeline`

1. `sbt "runMain retail.RetailPipeline data"`. Check: arrived − set aside − clean = ? This is the number of duplicates removed.
2. Open `data/lake` in VS Code’s explorer. Find the four tables and each `_delta_log` folder. Open `00000000000000000000.json` and find `"numOutputRows"`.
3. Run `sbt "runMain retail.ParallelDemo data 1"` and then with all your cores, e.g. `... data 4` (Linux/macOS: `nproc` or `sysctl -n hw.ncpu`; Windows: Task Manager → Performance → CPU → Logical processors).
4. Fill in the table and write one sentence explaining why the speed-up isn’t perfect.

| cores | run 2 (s) | run 3 (s) | speed-up vs 1 core |
|---|---|---|---|
| 1 | | | 1.0 |
| (all) | | | |

5. Optional: add `--keep-ui` at the end of the RetailPipeline command, open http://localhost:4040 while it waits, and find a stage’s event timeline. Press Enter in the terminal to finish.

<details markdown="1"><summary>Show the answer</summary>

Pipeline: arrived 1,050,016, clean 1,041,610, set aside 6,263 → 1,050,016 − 6,263 − 1,041,610 = **2,143 duplicates removed**. (Peek shows 2,156 ids sent twice in bronze; the other 13 were broken rows sent twice, and both copies went to quarantine.)
Parallel demo on the computer used for this book: 1 core ≈ 5.9 s (runs 2 and 3), 2 cores ≈ 4.2–4.4 s, so a speed-up of about 1.35×. It isn’t 2× because some work cannot be split (planning, starting tasks, combining results in the shuffle), and the two cores are shared with the operating system and the JVM’s own work (just-in-time compilation, garbage collection). Your numbers will differ; the explanation should not.

</details>

### 4. Ask your own question in SQL

Folder: `code/01/database`

1. Create the database: `sqlite3 shop.db < make_shop_db.sql` (it reads the CSV files from `../retail-pipeline/data`, so run guided exercise 2 first).
2. Write `revenue_by_category.sql`: like `revenue_by_region.sql`, but join `sales` with `products` and group by `category`. Also show the number of items (`SUM(quantity)`).
3. Which category earned most on 9 November? Which sold the most items?
4. Ask the same question in Spark: copy `SqlDemo.scala` to `SqlByCategory.scala`, rename the object, read `products.csv` instead of `stores.csv`, and change the query. Run it after the pipeline. Compare the totals with SQLite and explain the difference.

<details markdown="1"><summary>Show the answer</summary>

`code/01/solutions/guided-4/revenue_by_category.sql` on SQLite (raw data, 9 Nov):

```
category   sales  items  revenue
---------  -----  -----  ---------
Drinks     24350  60757  619780.06
Produce    24262  60471  594709.62
Snacks     24240  60593  573555.19
Household  24149  60481  487491.66
Dairy      24416  61307  457069.63
Bakery     24395  60889  323885.37

```
`code/01/solutions/guided-4/SqlByCategory.scala` on Spark (clean silver table, 9 Nov):

```
| category|sales|items|  revenue|
|   Drinks|24231|60479|616686.03|
|  Produce|24146|60178|591819.11|
|   Snacks|24095|60227|570160.05|
|Household|24021|60170|484826.15|
|    Dairy|24287|60986|454642.94|
|   Bakery|24257|60539|322137.56|

```
Drinks earned the most; Dairy sold the most items (cheap items, many of them). Spark’s totals are lower because they come from clean data: no duplicated sales, no impossible times, no sales with a missing store. (Unlike the region query, the category query on raw data *includes* sales with a missing store, because it joins on product, not store.)

</details>

## Independent exercises

### A. Make the SQL report trustworthy

`revenue_by_region.sql` on the raw 9 November data gave totals that were too high. Write `revenue_by_region_clean.sql` so it ignores duplicated sales, impossible times, missing stores and non-positive quantities: until its numbers match the Spark pipeline’s gold table **to the penny**:

| region | sales | revenue |
|---|---|---|
| London | 36,381 | 763,321.15 |
| North | 36,003 | 756,574.54 |
| Scotland | 18,162 | 381,782.73 |
| South West | 36,479 | 763,848.35 |
| Wales | 18,012 | 374,745.07 |

Hints if you are stuck (try first!): duplicated sales are identical lines; SQLite’s `datetime()` returns NULL for text it cannot read as a date and time.

<details markdown="1"><summary>Show the answer</summary>

`code/01/solutions/independent-a/revenue_by_region_clean.sql`:

```sql
WITH unique_sales AS (SELECT DISTINCT * FROM sales)
SELECT st.region, COUNT(*) AS sales, ROUND(SUM(u.quantity * u.unit_price), 2) AS revenue
FROM unique_sales u JOIN stores st ON st.store_id = u.store_id
WHERE u.quantity > 0 AND datetime(u.sold_at) IS NOT NULL
GROUP BY st.region ORDER BY st.region;

```
Real output: identical to the gold table, to the penny:

```
region      sales  revenue
London      36381  763321.15
North       36003  756574.54
Scotland    18162  381782.73
South West  36479  763848.35
Wales       18012  374745.07

```
How each rule is handled: `SELECT DISTINCT *` removes the duplicated lines (they are identical); the inner `JOIN` with stores removes sales with no store; `quantity > 0` removes non-positive quantities; `datetime(...) IS NOT NULL` removes impossible times. Discussion: this works for one day in SQLite, but the rules now live in two places (SQL and Scala) and can drift apart. In a real platform you write the rules once (in silver) and let every report read silver.

</details>

### B. Design a pipeline on paper

*PulseFit* (invented) runs 40 gyms. Data:

- turnstile check-ins: JSON events, one per member entry, sent continuously;
- memberships: a table in the company’s PostgreSQL database (member id, gym, start date, plan, status);
- class bookings: a CSV file each night.

Questions the business asks: (1) the busiest hours per gym, per day of the week; (2) members who stopped coming (no visit in the last 30 days, membership still active).

Write one page (or draw a diagram) covering: the sources and how each is ingested; bronze, silver and gold tables (name, one row = ?, main columns); batch or streaming for each question, and why; at least five data quality rules and what goes to quarantine; how you would check the results are right; and what personal data is involved and how you would protect it.

<details markdown="1"><summary>Show the answer</summary>

**Sources and ingestion.** Check-ins: a stream (e.g. Kafka) into bronze continuously. Memberships: a nightly copy (or change data capture) from PostgreSQL. Bookings: the nightly CSV into a landing folder.

- **Bronze.** `bronze.checkins` (raw JSON + source + ingested_at), `bronze.memberships`, `bronze.bookings`: unchanged.
- **Silver.** `silver.checkins` (one row = one entry: member_id, gym_id, entered_at as timestamp, de-duplicated by event id); `silver.members` (one row = one membership, current status); `silver.bookings`.
- **Gold.** `gold.visits_by_hour` (one row = gym × day of week × hour: visits, average); `gold.lapsed_members` (one row = active member with no visit in 30 days: last_visit, gym, plan).
- **Batch or streaming.** Busiest hours: batch, nightly: nobody needs it by the second. Lapsed members: batch, daily. Streaming ingestion of check-ins is still useful (e.g. a live "how full is my gym" feature later), but neither question requires it.
- **Quality rules (→ quarantine with reason).** member_id exists in memberships (consistency); gym_id is one of the 40 gyms; entered_at is a valid time, not in the future, within opening hours ± 1 h; event id unique; JSON parses and has the required fields (completeness); booking dates valid; membership status in an allowed list.
- **Checks.** Reconcile daily check-in counts with the turnstile vendor’s own totals; compare the lapsed list for one gym with the gym manager’s knowledge; tests with hand-made data for each rule.
- **Personal data.** Member ids, names, contact details and visit times are personal data (GDPR in the UK/EU). Gold tables for managers need no names; the lapsed-members list does need contact details only for the retention team: restrict access to it, keep only what is needed, and log access.

</details>

### C. Keep the evidence

In this chapter, the quarantine table showed `sold_at` as NULL for impossible times: the original text (`25:61`) was lost, because the pipeline replaced the column with its converted value.
Change `RetailPipeline.scala` so quarantined rows keep the raw text of `sold_at` and `quantity` (for example in `sold_at_raw` and `quantity_raw`), while the silver table stays exactly as before. Re-run the pipeline and change `Peek.scala` to show the raw values. Check that clean/set-aside counts and the gold totals did not change.

<details markdown="1"><summary>Show the answer</summary>

`code/01/solutions/independent-c/RetailPipeline.diff`:

```diff
       val typed = bronze
+        .withColumn("sold_at_raw", col("sold_at"))                   // SOLUTION C: keep the original text as evidence
+        .withColumn("quantity_raw", col("quantity"))
         .withColumn("sold_at", try_to_timestamp(...))
 ...
-      val good = typed.filter(col("problem").isNull).drop("problem")
+      val good = typed.filter(col("problem").isNull).drop("problem", "sold_at_raw", "quantity_raw")   // silver doesn't need them

```
Real output after re-running the pipeline and the changed `Peek`:

```
Rows arrived: 1,050,016   clean: 1,041,610   set aside: 6,263
|problem                  |sold_at            |sold_at_raw        |quantity|quantity_raw|source_file         |
|impossible date or time  |NULL               |2026-11-09 25:61   |1       |1           |sales_2026-11-09.csv|
|missing store            |2026-11-09 20:18:51|2026-11-09T20:18:51|1       |1           |sales_2026-11-09.csv|
|quantity must be positive|2026-11-09 18:06:46|2026-11-09T18:06:46|-2      |-2          |sales_2026-11-09.csv|

```
The counts and the gold totals are unchanged, and the quarantine now shows the evidence (`2026-11-09 25:61`). Silver stays clean because the raw columns are dropped from good rows.

</details>
