---
chapter: 19
lesson: 2
---

# Jobs an orchestrator can run

## A job says 0 or 1

{{code 19/claims-jobs/src/main/scala/orch/Job.scala 8-28}}

Before orchestrating, make each stage a job an orchestrator can run. Every job extends this Job class. It takes the date as its first argument; reads Airflow’s run id and try number from environment variables Airflow sets, or says manual. It runs the stage inside try: success, or failure with the exception’s message; either way it records the outcome in `ops.job_runs`. And it exits with code 0 for success, and 1 for failure. That exit code is the entire interface: the orchestrator needs nothing else to know whether to continue, retry or stop.

{{code 19/claims-jobs/src/main/scala/orch/Jobs.scala 16-47}}

The stages are short objects: Ingest, Validate, Transform, Reconcile, Report, and Quarantine. Validate doesn’t decide what happens next: it measures, and prints `QUALITY=PASS`, WARN or FAIL as its result. The decision belongs to the workflow. A file without any rows is a FAIL: zero divided by zero is not a number, and it is not above any limit, so without that line an empty file would pass. Transform accepts a sleep option, to simulate a slow run to test the time limit.

{{code 19/claims-jobs/src/main/scala/orch/Jobs.scala 49-85}}

Reconcile gives every row exactly one fate, in the same order as Transform: first rejected, then duplicate, and what is left must be in silver. The order matters. If one row were counted as rejected and as a duplicate too, the sum would be one too high, and a correct day would fail.

Reconcile also has a planted transient failure: if a marker file exists, it deletes it and fails with a simulated metastore busy error, so the first attempt fails and a retry succeeds. Both simulations are clearly labeled in the code.

## The script that starts a job

{{code 19/claims-jobs/bin/run-job.sh 1-12}}

`bin/run-job.sh` starts one job: Java with the project’s classpath, exported once by sbt, and the JVM options Spark needs. On a cluster, `spark-submit` or a Databricks JAR task plays this role. It filters the embedded metastore’s harmless log noise, and, the important line, exits with the job’s own exit code, so Airflow sees exactly what the job reported.

{{output 19-012}}

`MakeFeed` wrote five daily files to the landing folder, and two more, for the sixth and seventh, to a folder called `later`. They are delivered later in this chapter, to test how the workflow waits for data. Each file: 5,000 claims.

{{output 19-013}}

A job run by hand: ingest 1 November. Succeeded, 5,000 rows, exit code 0.

## Run it in the wrong order

{{output 19-014}}

And reconcile, run out of order, before transform has created silver: it fails, table not found, and exits with code 1. Run in the wrong order, jobs fail, which is precisely why we need an orchestrator. Before starting Airflow, we delete these test tables so the orchestrated runs start clean.
