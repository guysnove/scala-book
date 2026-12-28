---
chapter: 29
---

# Practice for chapter 29


One daily run costs about $0.03. The three independent exercises need only your computer. The answers come from real runs.
{ .lead }

## Guided exercises

### 1. Instrument the pipeline

Read `cloud.Log`, `obs.StageMetrics`, and `keepMetrics` in `CloudPipeline.main`. Deploy, run, then:
`SELECT split(phase,' - ')[0], count(*), sum(executor_run_ms) FROM claims_dev.ops.stage_metrics WHERE run_id = '<run>-day_3' GROUP BY 1`.

<details markdown="1"><summary>Show the answer</summary>

For day 3, the table shows 41 stages. The quarantine step took 7.0 seconds of executor time, the merge 6.1 and bronze 5.9. The merge also moved the most data, 32.2 MB. Your numbers will be different, but the order should be similar. See [Logs and metrics](1-logs-and-metrics.md).

</details>

### 2. SLOs as code

Read `obs.Slo` and `obs.Checks`. Run `sbt "testOnly obs.*"` (15 tests). Change a threshold in a test and watch it fail.

<details markdown="1"><summary>Show the answer</summary>

All 15 tests pass. If you change a limit, the test that sits exactly at this limit fails. For example, a rate of 2% to 5% in quarantine must be a warning, and more than 5% must be critical.

That is the point of writing targets as code: nobody can change one without noticing. See [Targets and checks](2-targets-and-checks.md).

</details>

### 3. An incident

1. Make the bad file: `sbt "runMain cloud.MakeData --days=5 --only=2026-11-04 --cents=2026-11-04 --out=data/incident"`.
2. Upload it as `landing/claims/claims_2026-11-04.csv` and run `claims-daily-dev` with `day=2026-11-04`.
3. Diagnose with the queries in `runbooks/data-quality-alert.md`.
4. Recover: `DESCRIBE HISTORY`, `RESTORE`, reload.
5. Verify, then write a report: what happened, the times, the causes, and an action for each cause.

<details markdown="1"><summary>Show the answer</summary>

- The load succeeds, and the monitor fails: the mean amount is $124,871 instead of about $1,250.
- The raw rows show the cause. Almost no amount has a decimal point, so the amounts are in cents.
- Loading the corrected file again does not repair silver, because the versions and times are the same.
- So restore silver to the version before the bad load, and then load the day again. If later days were already loaded, load them again too, in order.

[Incident 1: find it](4-incident-1-find-it.md) and [Incident 1: fix it](5-incident-1-fix-it.md) show a complete report, with times, causes and actions.

</details>

### 4. A late file

Run `claims-daily-dev` with `day=2026-11-05` before the file exists. Read every attempt’s times. Upload the file, then repair the run **with** `job_parameters`. Verify the day in `ops.health`.

<details markdown="1"><summary>Show the answer</summary>

The first try fails, and so does the retry: trying again can’t create a file. The retry starts only one second later, because the waiting time counts from the *start* of the first try.

Pass the day when you repair the run. Without it, the repair loads the default day, 4 November, and is green although day 5 is still missing. In the end, `ops.health` shows every check for day 5 as OK. See [Incident 2: retries and repair](6-incident-2-retries-and-repair.md).

</details>

## Independent exercises

### A. A plausibility rule

Quarantine any claim line above $100,000 with the issue `amount above maximum`. Test it on a cents row, a normal row, and the real incident file.

<details markdown="1"><summary>Show the answer</summary>

`flag(validated)` adds `amount above maximum` to `issues` when `amount > 100000`, after `Transform.validate`, so every other rule is unchanged.
On the real incident file (300,000 rows), **181,065 rows (60.4%) are quarantined**, of which 179,259 are for this rule.
`quarantine_rate` would then be CRITICAL (above 5%), and these rows would not reach silver. But note who protects silver here. The monitor runs after the load: it detects a problem, and cannot prevent it. What keeps the rows out is the rule inside the pipeline. To stop the rest of a bad day too, check the quarantine rate before the merge. Not every cents amount is above $100,000: an action like this narrows the gap, and the format contract closes it.

</details>

### B. A fair baseline

Judge a run’s duration only against earlier runs of the same kind: daily (`…-load`) or 3-day (`…-day_N`). Use the real numbers from the lesson “Performance and capacity”.

<details markdown="1"><summary>Show the answer</summary>

The run id gives the kind: `-load` means daily, otherwise 3-day. Only the same kind counts in the baseline.
The real day-5 load (55.0 s), against the one earlier daily load (56.3 s), is **OK**. Against the warm 3-day runs (29.6 s and 25.9 s), it was a WARNING.

</details>

### C. No default day

A run without a valid `--day` (missing, empty, or impossible like `2026-13-01`) must fail before Spark starts. Then set the job parameter’s default to `""`.

<details markdown="1"><summary>Show the answer</summary>

The day must match `\d{4}-\d{2}-\d{2}` and parse as a date, otherwise an `IllegalArgumentException` is thrown before `SparkSession` is created.
`--day=`, `--day=2026-13-01` and a missing `--day` all fail. In `databricks.yml`, set `- {name: day, default: ""}`.

</details>
