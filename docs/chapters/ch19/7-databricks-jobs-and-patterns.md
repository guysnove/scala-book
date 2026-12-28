---
chapter: 19
lesson: 7
---

# Databricks jobs and patterns

## Databricks Jobs and Workflows

### The same ideas in Databricks

| Idea | Airflow | Databricks Jobs |
|---|---|---|
| workflow | a DAG: a Python file | a job: web page, JSON, or bundle |
| unit | a task, made from an operator | a task: notebook, JAR, Python, SQL |
| dependency | `a >> b` | `depends_on` |
| branch | `@task.branch` | a condition task |
| parameters | `params`, templates | job and task parameters |
| try again, time limit | `retries`, `execution_timeout` | `max_retries`, `timeout_seconds` |
| schedule | cron, assets | Quartz cron, file arrival, table update |

Databricks, a commercial platform built around Spark, has its own orchestrator: Jobs, also called Workflows. The concepts map almost one-to-one. A workflow is a job, defined in the UI, as JSON through the API, or in Asset Bundles kept in git. A task can run a notebook, a JAR like ours, Python, SQL and more. Dependencies are depends on lists, with run if conditions such as all succeeded or at least one failed.

Branching is a condition task. Parameters, retries and timeouts all exist. And schedules include Quartz cron expressions, file arrival triggers, table update triggers and continuous jobs. The main difference: Databricks Jobs run on Databricks clusters and are managed for you; Airflow orchestrates anything, anywhere. Many companies use both: Airflow calling Databricks jobs.

### Our workflow as a Databricks job

{{code 19/databricks/claims_daily.job.json 1-31}}

Here’s our workflow written as a Databricks job definition, in the shape of the Jobs API. It was not run for this book: the cluster, paths and versions are placeholders, as the comment says. The schedule: a Quartz cron expression, six in the morning UTC, paused. The tasks: each a spark JAR task naming our main class, `orch.Ingest` and so on, with parameters, retries and timeouts.

And the branch: a condition task comparing the validation result with FAIL, and transform or quarantine depending on its outcome. The comment notes a real limitation: a JAR task can’t set that value itself, so in practice a small notebook or Python task would publish it.

## Production orchestration patterns

### Patterns that last

| Pattern | Why |
|---|---|
| one task = one job with a date, that can run twice | trying again and backfills are always safe |
| little logic in the DAG | the DAG reads like a drawing; the jobs are tested on their own |
| sensors with a time limit | nobody waits forever |
| a gate before publishing | bad data stops early |
| try again only after errors that go away | a wrong file fails fast; a busy server gets another chance |
| pools, `max_active_runs` | protect a shared cluster or database |
| warn about failures, watch the rest | people hear only what needs a person |

Patterns that hold up in production. One task, one idempotent job, parameterized by date, so retries, clears and backfills are always safe. Thin DAGs: keep logic in the jobs, so the DAG reads like a diagram. Sensors always with timeouts, and in reschedule mode, so waiting doesn’t hold a worker slot. Gates and branches before anything is published. Retries for transient errors, with a delay; an error that will never fix itself should fail fast. Pools and run limits to protect shared resources. And alerts on failure, plus monitoring of lateness, so people hear about exactly what needs them.

### Schedule in UTC

A small rule that prevents real incidents: schedule in UTC, and convert only for display. A local time schedule meets daylight saving changes: one night a year has no 2:30, another has two of them, and runs are skipped or doubled. Our DAG runs at 6:00 UTC; the web page showed 1:00, because it displays times in the browser’s zone. Store, schedule and log in UTC, and let the screen do the conversion.

### Other orchestrators

| Tool | Style | Where you meet it |
|---|---|---|
| Apache Airflow | DAGs in Python, very many operators | everywhere, also as a cloud service |
| Databricks Jobs | web page, JSON, bundles | Databricks |
| Azure Data Factory, Fabric | pipelines that you draw | Azure (Chapter 26) |
| AWS Step Functions, MWAA | state machines; Airflow as a service | AWS |
| Dagster, Prefect | Python first | newer data platforms |

Orchestrators you’ll meet. This is an overview from their documentation; we ran only Airflow. Airflow is the most common, with providers for almost every system, and managed versions from the major clouds. Databricks Jobs, on Databricks. Azure Data Factory and Fabric pipelines, visual and connector based, which we’ll meet in the Azure chapter; AWS Step Functions, and AWS’s managed Airflow. And newer Python first tools like Dagster, built around data assets, and Prefect. The concepts of this chapter, dependencies, retries, timeouts, backfills, monitoring, carry over to all of them.
