---
chapter: 19
lesson: 5
---

# Backfills, retries and waiting

## Backfills, branches and retries

### Run the past

```bash
airflow backfill create --dag-id claims_daily \
  --from-date 2026-11-03 --to-date 2026-11-06T06:00:00 \
  --max-active-runs 1
```

A backfill creates runs for a range of past logical dates and runs them like scheduled runs. Ours covers 3 to 6 November, with the files of 2 to 5 November. Note the end: 6:00 on 6 November, because our runs are at 6:00; ending at midnight would have silently left out the last day, which really happened in a first test.

The same test showed something else: by default, a backfill runs several dates at once. Two of our Spark jobs started together, collided on the embedded metastore, and a validate task failed twice. That’s why the DAG now uses the pool `spark_jobs`, and why `--max-active-runs` is 1. Concurrency limits are part of a workflow’s design, not an afterthought.

{{output 19-028}}

The backfill command’s log: it created a run for each logical date, here the last two, 5 and 6 November, all belonging to backfill 1.

{{output 19-029}}

After the backfill: four new rows, type backfill. 3, 5 and 6 November took the normal path. 4 November ran the file of 3 November, the one with 6% invalid amounts: validate reported FAIL, decide chose quarantine, and transform, reconcile and report were skipped. The run still succeeded, because holding back bad data is a correct outcome, not an error. `done` ran, thanks to its trigger rule.

### A second try that worked

{{output 19-030}}

The run of 5 November had a planted error in `reconcile` that goes away by itself. Its task folder has two log files: attempt 1 and attempt 2. Attempt 1: failed, simulated transient error, metastore busy. 15 seconds later, attempt 2: succeeded, with the reconciliation: 5,000 in bronze equals 5,000 in silver, and gold’s total equals silver’s. The retry hid a passing problem from everyone, while the logs kept the evidence.

### See it in the browser

{{picture 19-031 | The page of the DAG claims_daily in Airflow. A grid has one column for each run and one row for each of the nine tasks, with green, red, pink and orange squares. A bar chart shows how long each of the last nine runs took, and how much of that was waiting.}}

The same runs in Airflow’s web UI, the grid view. Each column is a run, each row a task, each square its state: green succeeded, red failed, pink skipped, orange upstream failed. The bar chart shows each run’s duration; the dark part of each bar is time spent queued, waiting for the pool’s single slot. Below: the recent failures, with links to their logs. Times here are shown in the browser’s time zone, five hours behind UTC.

{{picture 19-032 | The run of 4 November in Airflow, with the state Success. A table lists nine tasks. Quarantine, decide, validate, ingest, wait_for_file and done were successful. Transform, reconcile and report were skipped.}}

And one run: 4 November backfill, the quarantined day. Every task instance with its state, try number, operator and duration: quarantine succeeded, transform, reconcile and report skipped. This is where an operator starts when someone asks why a day’s report is missing.

## Waiting, timeouts and recovery

### The file arrives while the sensor waits

{{output 19-033}}

This time, the file arrives late, but in time. The run for 7 November was started while its file, of 6 November, was still in the folder `later`. 45 seconds later, the file was copied into `landing`.

{{output 19-034}}

In its log, the sensor looks for the file, then reschedules itself, which frees the worker slot until the next check, again and again; and once the file was there, success criteria met. The run then continued normally. A sensor turns a fixed time into a condition: start when the data is there, within a limit.

{{output 19-035}}

Two more runs. The run of 8 November looked for the file of 7 November, which wasn’t delivered: after 90 seconds, the sensor failed, and everything after it was upstream failed. And a run with parameters: logical date 2 November at 7:00, with the file of 1 November again, and `transform_sleep` 200. Transform has a 150-second timeout and no retries, so Airflow killed it: FAILED, and reconcile, report and done upstream failed.

Two alerts, one per failure: the sensor timeout, and transform’s timeout, with the process id Airflow killed. Note that this run used the file of 1 November again: ingest replaced its bronze partition with the same rows, and transform was stopped before writing anything. Because the jobs are idempotent, running a date twice is harmless.

### Repair a failed run

```bash
airflow tasks clear claims_daily   # with the date, only the failed tasks
```

The run of 8 November failed because its file never came. Suppose the producer now delivers it. We don’t create a new run: we fix the cause, and clear the failed tasks. Always give the command a start date and an end date, here both 8 November. Without dates, it clears the failed tasks of every run. Clearing resets those task instances, and the scheduler runs them again within the same run, keeping its logical date and history. Successful tasks aren’t repeated unless you clear them too, and because every job is idempotent, clearing more than necessary is safe, just slower.

{{output 19-037}}

The file of 7 November was copied into `landing`, and `airflow tasks clear` ran for the logical date 8 November; both commands print nothing. The scheduler picked the cleared run up: 8 November is now success, every task green. The other failures stay visible, as history: the run of 29 November, whose file will never exist, and the slow run we stopped on purpose.
