---
chapter: 19
lesson: 1
---

# What orchestration means

## What is orchestration?

Orchestration coordinates the tasks of a workflow: what runs, when, in which order, with which inputs, and what happens on failure. An orchestrator starts the work and watches it, but doesn’t do the work itself. Its value is in the state it keeps: which runs happened, which tasks succeeded, failed or are waiting, so failures can be retried, resumed or backfilled, and people can see what happened.

## A clock, or a conductor

| A scheduler (cron) | An orchestrator (Airflow, Databricks Jobs) |
|---|---|
| starts a command at a time | runs a graph of tasks that depend on each other |
| knows nothing about other jobs | waits for data, chooses a branch, tries again, stops after a limit |
| remembers nothing | keeps the state and the logs of every run |
| after a failure, you start it by hand | repeats only what failed, and runs the past |

Scheduling is the simplest form: cron starts a command at a time. It knows nothing about other jobs: if ingest is late, cron starts transform anyway. It doesn’t remember past runs, and a failure means, at best, an email and a manual re-run. An orchestrator runs a graph of tasks with dependencies; it waits for data, branches, retries and times out; and it keeps every run’s state and logs, so you can backfill, clear a failed task and re-run it, and see everything in a UI. Scheduling is one feature of an orchestrator.

## Airflow decides, Spark works

|  | Orchestrator (Airflow) | Engine (Spark) |
|---|---|---|
| its job | what runs, when, and in which order | transform the data |
| the data | never goes through it, only small messages | goes through it: rows, files, tables |
| code | a DAG file: tasks and arrows | Scala jobs: read, join, write |
| more work means | more tasks | more executors and partitions |
| typical mistake | processing data inside the orchestrator | hiding a whole workflow in one giant job |

And orchestration is not data processing. Airflow decides what runs; Spark transforms the data. The data never flows through Airflow: only small messages, like a job’s one line result, which Airflow calls XCom. So the code splits cleanly: a DAG file with tasks and dependencies, in Python, because that’s Airflow’s language; and the Scala jobs, which do all the work. Our DAG contains no data processing at all, and no PySpark. The two classic mistakes are mirror images: processing data inside the orchestrator, where it doesn’t scale; and hiding a whole workflow inside one giant Spark job, where nothing can be retried or monitored separately.

## Workflows as DAGs

### A graph without cycles

{{diagram 19-006}}

Workflows are modeled as directed acyclic graphs, DAGs. The nodes are tasks: here our eight. Directed: every edge has a direction. An arrow from ingest to validate means validate can’t start until ingest has finished successfully. Acyclic: no path leads back to where it started. If reconcile pointed back to validate, neither could ever start first; Airflow rejects such a DAG when it parses the file. And a DAG can branch. After decide, either transform or quarantine runs, not both; the other is skipped. The graph defines the order, and the orchestrator works out at every moment which tasks are ready.

### Five kinds of dependency

| It depends on… | Example | In Airflow |
|---|---|---|
| another task | validate after ingest | `ingest >> validate` |
| data | the file of the day has arrived | a sensor |
| time | not before 06:00 | the schedule |
| a condition | only if the quality is good | a branch |
| another workflow | after the DAG of another team | assets |

Dependencies come in several kinds. Task order: validate after ingest, written with the shift operator. Data availability: the file must exist, which a sensor checks. Time: not before six, which the schedule handles. Conditions: only if quality passed, which a branch and trigger rules handle. And other workflows: run after another team’s pipeline has produced its data, through assets or a sensor on the other DAG. A good DAG makes every one of these explicit, instead of relying on things usually being ready by a certain time.
