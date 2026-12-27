---
chapter: 19
lesson: 6
---

# Monitoring and alerts

## What deserves a warning?

| What happened | Where you see it | Warn a person? |
|---|---|---|
| a task failed, after all its tries | status, grid, `alerts.log` | yes |
| the data is late: a sensor gave up | the runs of 29 and 8 November | yes, and the owner of the data too |
| a run is slow, or waits long | the bars in the grid | when it may miss its deadline |
| a retry helped | the log of attempt 2 | no: look at it once a week |
| a day was held back for quality | the quarantine branch | yes, but another team |

Monitoring and alerting are different things. Monitor everything; alert on what needs a person. A task that failed after its retries: alert, through the failure callback. A sensor timeout means data is late: alert, and involve the data’s owner. A run that’s slow, or waiting in a queue: alert only when it threatens a deadline, such as a report the business needs by nine.

Recent Airflow versions add deadline alerts for exactly this. Retries: don’t alert, but track the trend; rising retries warn of trouble. And a quarantined day is an alert for a different audience: the people who own the data’s quality, not the pipeline’s on call engineer.

{{output 19-039}}

Monitoring from the other side: the jobs’ own records in `ops.job_runs`, every attempt, with Airflow’s run id and try number. 1 November’s file, five jobs from the manual run. The file of 4 November: reconcile attempt 1 failed in no time, attempt 2 succeeded. Linking the two systems through the run id means any number in a report can be traced to the exact orchestrated run that produced it.

{{output 19-040}}

And the business output: one report per processed file date. 3 November has none: it was quarantined. A missing report is visible, and explained by the run’s history, which is far better than a report built on bad data. The output shows the report of 5 November: claims and amounts by status.

{{picture 19-041 | The list of DAGs in Airflow, with one DAG, claims_daily. It shows the schedule, the latest run, which failed, the next run, and small bars for the last runs.}}

And the DAGs page: each DAG’s schedule, latest run with its state, next run, and a strip of recent run durations and outcomes. With dozens of pipelines, this is the first screen of the day.
