---
chapter: 19
---

# Practice for chapter 19


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Jobs with a contract

Each stage is a Scala object extending `orch.Job`: one date in, one exit code out, with a record in `ops.job_runs`. Run one with `bin/run-job.sh`, and see what happens when you run it out of order.

<details markdown="1"><summary>Show the answer</summary>

See this chapter, `chapter_runs.log` (sections `j_*` and `a_*`), `alerts.log`, and the UI screenshots in `verification/airflow-ui/`.

</details>

### 2. The DAG

Read `dags/claims_daily.py`. Identify each of these:

- the sensor;
- the branch;
- the retries;
- the timeouts;
- the pool;
- the trigger rule;
- the failure callback.

The lessons of this chapter show this step by step, with the real results.

### 3. Operate it

1. Unpause the DAG.
2. Trigger runs, then backfill 3–6 Nov.
3. Deliver a late file while the sensor waits.
4. Time out a slow transform.
5. Recover a failed run with `airflow tasks clear`.

The lessons of this chapter show this step by step, with the real results.

### 4. Test the DAG

Write `tests/test_dag_integrity.py` with `DagBag`. Check:

- there are no import errors;
- the tasks and dependencies;
- every task has a retry policy and a timeout;
- the schedule settings and the pool.

<details markdown="1"><summary>Show the answer</summary>

```
PASSED test_no_import_errors
PASSED test_shape
PASSED test_every_task_has_a_timeout_and_a_retry_policy
PASSED test_schedule_and_concurrency
1 DAG(s), 9 tasks; import errors: 0

```

</details>

## Independent exercises

### A. Data-aware scheduling

Write a `claims_weekly` DAG scheduled on an `Asset` (the reports) instead of a clock. Check that it parses.

<details markdown="1"><summary>Show the answer</summary>

```
import errors: 0
claims_weekly | schedule: AssetTriggeredTimetable | tasks: ['weekly_summary']

```
To activate it:

1. Add `outlets=[REPORTS]` to the daily DAG’s `report` task.
2. Copy `claims_weekly.py` into `dags/`.

It was parsed, not run.

</details>

### B. Monitoring from job records

From `ops.job_runs`, report per job:

- runs;
- failures;
- retried attempts;
- average and maximum time.

Then report the total job time per file date.

<details markdown="1"><summary>Show the answer</summary>

```
|transform |6   |0     |0               |44.4 |48.0 |
|reconcile |7   |1     |1               |38.8 |48.1 |
…
|2026-11-03|63.0       |SUCCEEDED  |3       |      (quarantined after validation)

```
A job that Airflow kills on a timeout cannot record its own failure in `ops.job_runs`. Airflow’s records cover that gap.

</details>

### C. A Databricks job

Write the weekly summary as a Databricks job definition with a table-update trigger. Check its structure with `databricks/check_job.py`.

This is documented only: no Databricks workspace is used.

<details markdown="1"><summary>Show the answer</summary>

```
claims_weekly: 2 tasks, order weekly_summary -> notify; trigger: table update; max_concurrent_runs 1
structure OK (not run: no Databricks workspace is used in this course)

```

</details>
