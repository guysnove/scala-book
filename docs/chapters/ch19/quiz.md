---
chapter: 19
---

# Quiz and summary for chapter 19

## What to remember

- An orchestrator decides what runs, when and in which order. The work happens in the jobs.
- A workflow is a graph with arrows and without cycles.
- A job takes a date, and answers with its exit code: 0 or not 0.
- The logical date says which moment a run stands for. That makes backfills possible.
- Try again only after errors that go away by themselves. Give every wait a limit.
- Repair the cause, clear the failed task, and the run continues.
- Schedule in UTC. Warn only when a person must do something.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Documentation home: <https://airflow.apache.org/docs/apache-airflow/stable/>
- Core concepts (DAGs, tasks, operators, XCom): <https://airflow.apache.org/docs/apache-airflow/stable/core-concepts/index.html>
- Scheduling and timetables (logical dates, catchup, cron): <https://airflow.apache.org/docs/apache-airflow/stable/authoring-and-scheduling/index.html>
- Backfill: <https://airflow.apache.org/docs/apache-airflow/stable/core-concepts/backfill.html>
- Pools: <https://airflow.apache.org/docs/apache-airflow/stable/administration-and-deployment/pools.html>
- Asset-aware scheduling: <https://airflow.apache.org/docs/apache-airflow/stable/authoring-and-scheduling/asset-scheduling.html>
- Standard provider (BashOperator, FileSensor): <https://airflow.apache.org/docs/apache-airflow-providers-standard/stable/index.html>
- Lakeflow Jobs (Databricks Jobs / Workflows): <https://docs.databricks.com/aws/en/jobs/>
- Jobs API reference: <https://docs.databricks.com/api/workspace/jobs>
- SEC press release 2013-222, "SEC Charges Knight Capital With Violations of Market Access Rule" (16 October 2013): <https://www.sec.gov/news/press-release/2013-222>
