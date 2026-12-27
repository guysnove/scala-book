---
chapter: 19
lesson: 3
---

# Airflow and schedules

## Apache Airflow fundamentals

### The parts of Airflow

| Part | What it does |
|---|---|
| DAG files | Python files that declare tasks and dependencies |
| scheduler | creates the runs that are due, and starts tasks that are ready |
| executor and workers | run the tasks |
| triggerer | waits for many things at once, without using a worker |
| API server and web pages | show runs, states and logs |
| metadata database | remembers every run and every task |

Apache Airflow is the most widely used open-source orchestrator. Its parts: DAG files, plain Python declaring tasks and dependencies, which the DAG processor parses. The scheduler creates runs when they’re due, and queues tasks whose dependencies are met. The executor runs tasks: here as local processes; in production on a Celery cluster or Kubernetes.

The triggerer waits efficiently on tasks that are deferred, like long sensors. The API server and UI let you see and act on everything. And the metadata database holds every run and task state. We run Airflow 3.3 point two, installed in a Python virtual environment, with airflow standalone: all of these in one command, for learning. Production deployments run them separately.

### What a task can do

| Operator | What the task does | In our DAG |
|---|---|---|
| `BashOperator` | runs a command; the exit code says if it worked | every Spark job |
| `@task` | runs a Python function | `decide` |
| sensor | waits for a condition: a file, a partition, another DAG | `FileSensor` |
| `EmptyOperator` | nothing: a point where branches meet | `done` |
| from providers | starts Spark, Databricks, cloud services | not needed here |

A task is one unit of work in a DAG; an operator is the template it’s made from. `BashOperator` runs a shell command, and the command’s exit code decides success or failure. That’s all we need to run a Spark job. The task decorator turns a Python function into a task; ours decides a branch. Sensors wait for a condition: a file, a table partition, another DAG’s task. `EmptyOperator` does nothing, useful where branches meet. And providers add operators for other systems: `spark-submit`, Databricks, cloud services. We use the simplest robust option: a shell script that starts the Scala job.

### The DAG file

{{code 19/airflow/dags/claims_daily.py 10-40}}

The first function in our DAG file is `alert`. Airflow calls it when any task fails, with the context: which DAG, task, logical date, try number, run id and error. It writes one JSON line, standing in for a chat message or a page; no external service is called in this book. And `job` is a function that makes one Spark job into one task, a `BashOperator` running our runner script with the class name and the file date. Every stage is one line after this.

## Scheduling

### The schedule and the limits

{{code 19/airflow/dags/claims_daily.py 41-65}}

The DAG itself. Schedule: a cron expression, `0 6 * * *`: every day at 6:00 UTC. Start date 2 November. `catchup` false: when the DAG is switched on, don’t create runs for every missed day since the start date; we’ll backfill deliberately instead. `max_active_runs` is 1: one day at a time. Default arguments apply to every task unless overridden: one retry, after 15 seconds; a five minute execution timeout; the alert on failure; and a pool called `spark_jobs`, with one slot, so only one Spark job runs at a time, across all runs, backfills included.

Our jobs share an embedded metastore that allows one process at a time; in production, a pool protects a shared cluster or a source database in the same way. And params: run parameters with defaults and validation. `transform_sleep`, an integer, at least zero, simulates a slow transform. A run can override it when it’s triggered.

### The tasks and the arrows

{{code 19/airflow/dags/claims_daily.py 66-72}}

The tasks. `wait_for_file` is a `FileSensor`: it checks every ten seconds whether the day’s file exists, and gives up after 90 seconds. Reschedule mode frees its worker slot between checks. `decide` is a branch: a Python function that receives validate’s output line, which Airflow passed through XCom, and returns the id of the task to run next: quarantine on FAIL, otherwise transform.

The other branch is skipped. `transform` overrides the defaults: 150-second timeout, and no retries, because a run that’s too slow will be too slow again. Reconcile gets two retries. And the dependencies, as arrows. After both branches, done joins them with the trigger rule `none_failed_min_one_success`: it runs if nothing failed and at least one upstream task succeeded, whichever branch was taken. Without it, the skipped branch would make done skip too.

### The logical date

{{sim logicaldate}}

One concept matters more than any other in Airflow scheduling: the logical date. Every run represents a moment in time. In Airflow 3, a cron scheduled run is labeled with the time it’s due to start. Our DAG runs every day at 6:00, for the previous day’s file. So the run with logical date 2 November processes 1 November’s file.

Templates turn the logical date into parameters: `ds` is the date as text, and `macros.ds_add(ds, -1)` gives the day before. Because nothing depends on the clock when the run happens, a run for any past date does exactly what it would have done that day. That’s what makes backfills possible.

### Five ways to start

| Way | In Airflow | Good for |
|---|---|---|
| time | `schedule="0 6 * * *"` | regular work with a known time |
| time, and wait for data | a schedule and a sensor | files that are usually on time |
| data | `schedule=[Asset(…)]` | run when another table was updated |
| an event | started through the API | another system asks for it |
| by hand | start with your own parameters | tests, and doing a day again |

Scheduling strategies. Time based: a cron expression, for batches with a known arrival time. Time plus a wait: cron, and a sensor for data that usually, but not always, arrives on time. That’s ours. Data aware: run when an upstream dataset, which Airflow calls an asset, is updated, instead of guessing a time. Independent exercise A builds a weekly DAG this way. Event driven, triggered through the API by another system. And manual, with parameters, for one offs and reprocessing. Most production setups mix them.
