---
chapter: 30
---

# Practice for chapter 30


One daily run costs about $0.04, and so does the complete rebuild. The three independent exercises need only your computer. The answers come from real runs.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. You don’t need Kafka, Azure or any other account for this.

{{exercise same-rows}}

## Guided exercises

### 1. Sources and ingestion

Read `platform.Sources` and `platform.FileTracker`. Run `sbt "testOnly platform.FileTrackerSpec"`. Make the day-6 files (`MakeData --gzip`, `MakePortal`), upload them to `landing/claims/` and `landing/portal/`, then run `claims-daily-dev` with `day=2026-11-06`. Read `ops.file_log`.

<details markdown="1"><summary>Show the answer</summary>

`ops.file_log` has two rows for 6 November: 300,000 rows from the compressed CSV file, and 2,003 from the JSON file. Both say LOADED, and each has its own fingerprint.

If you send the same file again under a new name, it gets the status of a duplicate and 0 rows. See [The platform and its sources](1-the-platform-and-its-sources.md), [Tests 1, 2, 4 and 5: a new day](4-tests-1-2-4-and-5-a-new-day.md) and [Tests 3, 6 and 7: failures](5-tests-3-6-and-7-failures.md).

</details>

### 2. History and gold

Run `ops/seed_enrollment.sh initial`, then `changed`. After day 7, query `silver.member_plans` for a member who moved, and `gold.paid_by_plan_month`.

<details markdown="1"><summary>Show the answer</summary>

Member M00032 has two rows: MEDICAID until 6 November, and MEDICARE_ADVANTAGE from 7 November. In all, 399 old rows are closed and 20,000 are current.

In `gold.paid_by_plan_month`, a claim counts for the plan of its service date, not for today’s plan. See [Tests 3, 6 and 7: failures](5-tests-3-6-and-7-failures.md).

</details>

### 3. The ten tests

Repeat scenarios 1–8. Verify each one with a query on the tables, not with the color of the run.

<details markdown="1"><summary>Show the answer</summary>

| Test | What to check |
|---|---|
| 1 a new file | both files are LOADED in `ops.file_log` |
| 2 an invalid record | C90000001 is in quarantine, with “bad amount” |
| 3 a duplicate file | the copy has 0 rows; silver has the same total as before |
| 4 an update | C00000123 has version 9 in silver, and both versions in the history |
| 5 a late record | C90000002 counts in August |
| 6 a failed job | the file is REJECTED, and nothing reached bronze |
| 7 a repair | the same file name is LOADED, with 300,000 rows |
| 8 a full rebuild | no row is different, in either direction, and the published tables were not touched |

See [Tests 1, 2, 4 and 5: a new day](4-tests-1-2-4-and-5-a-new-day.md), [Tests 3, 6 and 7: failures](5-tests-3-6-and-7-failures.md) and [Test 8: rebuild everything](6-test-8-rebuild-everything.md).

</details>

### 4. Measure, then release

Run `sbt 'set Test / javaOptions += "-Xmx6g"' "Test/runMain platform.Perf --files=…"`. Then release a version to production (GitHub release `vX.Y.Z`, then approve).

<details markdown="1"><summary>Show the answer</summary>

| Experiment | Before | After |
|---|---|---|
| built-in functions instead of UDFs | 2.1 s | 1.3 s |
| broadcast join | 2.5 s | 1.9 s |
| 8 shuffle partitions instead of 200 | 9.7 s | 2.1 s |
| AQE for a skewed join | 1.6 s | 1.8 s, no gain |
| cache for three questions | 5.7 s | 0.9 s |

The release then waits for your approval before it reaches production. See [Test 9: a slow Spark operation](7-test-9-a-slow-spark-operation.md) and [Test 10: into production](8-test-10-into-production.md).

</details>

## Independent exercises

### A. A third sender

A TPA, a third-party administrator that handles claims for other companies, sends pipe-delimited files `tpa_<day>.psv`. Add the source and a test; the header check must use the source’s delimiter.

<details markdown="1"><summary>Show the answer</summary>

`solutions.TpaSource`: one `Source` entry with `options = Map("header" -> "true", "sep" -> "|")`. The header check splits on the source’s `sep`. `Ingest.read` loads the file into the bronze shape with `source_system = tpa`, with no new reader.

</details>

### B. A late-arrival alert

A WARNING when more than 30% of a day’s rows had care more than 60 days before arrival. Test it with day 6’s real numbers.

<details markdown="1"><summary>Show the answer</summary>

`solutions.LateCheck`: the rate is `late / rows`, with a WARNING above 30%. Day 6: 59,888 of 302,003 rows, or 19.8%, which is OK. 120,000 of 300,000 is a WARNING.

</details>

### C. Which plan, on which day?

Write a function that returns a member’s plan on a date, from `silver.member_plans`. Test it with M00032 on 1 and 8 November.

<details markdown="1"><summary>Show the answer</summary>

`solutions.PlanOn` keeps the rows of the member where the date lies between `valid_from` and `valid_to`, and returns the plan. For M00032, it gives MEDICAID on 1 November and MEDICARE_ADVANTAGE on 8 November. For an unknown member it gives `None`.

</details>
