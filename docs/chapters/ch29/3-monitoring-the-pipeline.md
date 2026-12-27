---
chapter: 29
lesson: 3
---

# Monitoring the pipeline

## The monitor runs after every load

{{code 29/claims-platform/databricks.yml 85-112}}

After the load, a monitor task. The most important line is `run_if: ALL_DONE`. By default, a task runs only if the task before it succeeded. Ours runs whatever happened, because a failed load is exactly when we most need the monitor. A new daily job loads one day per run, the way production would. It has a time limit of one hour, and a health rule: Databricks marks a run unhealthy after 20 minutes. And the day is a job parameter. It has a default value. Remember that. It will cause trouble in the second incident.

## What it writes, and when it fails

{{code 29/claims-platform/src/main/scala/obs/Monitor.scala 38-46}}

The monitor computes a profile of each day from the run log and the raw rows, runs every check, and writes every result to `ops.health`. Failed checks also go to `ops.alerts`. Then, if any critical check failed, it throws an exception. That fails the task, which fails the run. And a failed run is visible everywhere: the Jobs page, the run history, the Jobs API, and any notification you connect to it. The book sends no messages to a person. In a company, this is the moment when a phone rings.

## Deployed like every other version

{{output 29-019}}

The script of Chapter 28 deployed version 1.4.0 to dev. It created one job, the daily one, and changed another. The pipeline job ran days one to three, then the new monitor, and all seven deployment checks passed.

## The first day that the monitor judged

{{output 29-020}}

This is what the monitor said about day 3. Freshness: the day is loaded. Reconciliation: every row read was either loaded or quarantined. 1% quarantined. 300,000 rows, as usual. A mean claim amount of $1,250, as usual. And 26 seconds, well within the limit. All OK.

## The daily job

{{output 29-021}}

This is the daily job as Databricks keeps it, already in version 1.4.1. The load is tried once more after a failure, at least 2 minutes later. The monitor runs in every case.

## A dashboard from code

{{output 29-022}}

People look at a dashboard. It is created by a small script from four SQL queries kept in the repository: the runs, the latest health of every check, the alerts, and where the time goes. So the dashboard is versioned like everything else, and can be recreated in any environment. It lives in the workspace’s Shared folder.

## What the dashboard showed

{{output 29-023}}

The first query shows five days, with about 1% of the rows in quarantine each time. Look at the load times. Days one to three, from the deployment run: 50, 30, 26 seconds. Days four and five, from the daily job: 54 and 55. Remember these numbers for the lesson about performance.

## Every claim knows its file

{{output 29-024}}

Every claim in silver carries the file its latest version came from. So we can ask: how many claims, and what mean amount, came from each day’s file? This simple column turned out to be the key to the first incident. And at the table level, Unity Catalog records which tables were read to write each table, as we saw in Chapter 27.
