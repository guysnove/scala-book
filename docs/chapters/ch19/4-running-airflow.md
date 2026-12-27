---
chapter: 19
lesson: 4
---

# Running Airflow

## Install and start

{{output 19-022}}

Airflow 3.3.2 is installed in its own Python 3.12 virtual environment; `airflow-env.sh` sets its home folder and points it at our dags folder. Then: create the metadata database, create the default connections, which the file sensor uses, and create our pool, spark jobs, with one slot. The pool is created; the version is 3.3.2.

{{output 19-023}}

`airflow standalone` starts every part in one process tree, for learning. Its health endpoint reports each part: the metadata database, the scheduler, the triggerer and the DAG processor, all healthy.

{{output 19-024}}

No import errors: the DAG file parsed. The DAG list shows `claims_daily`; this listing was captured at the end of the session, after we’d switched it on, so it says not paused. New DAGs start paused. And its nine tasks.

## The first run fails, and that is right

{{output 19-025}}

We unpaused the DAG. With catchup false, the scheduler immediately created one scheduled run: the latest one due, logical date 29 November at 6:00, which looks for the file of 28 November. That file doesn’t exist. The sensor looked every ten seconds, and after 90 seconds timed out: `wait_for_file` FAILED, and every task after it upstream failed, never started.

This is our own status tool, reading the Airflow CLI’s JSON output: one row per run, one column per task. And the alert: our failure callback wrote one line: which task, which logical date, which try, which run, and the error: sensor has timed out. That’s what an on call engineer would receive. The real fix here would be a conversation with whoever produces the file.

{{output 19-026}}

Then we triggered a run by hand, with logical date 2 November at 6:00, so it processes 1 November’s file. Everything succeeded: the sensor found the file, ingest, validate, and decide chose transform, so quarantine was skipped; then reconcile, report, and done.
