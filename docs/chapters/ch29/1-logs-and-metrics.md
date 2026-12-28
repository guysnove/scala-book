---
chapter: 29
lesson: 1
---

# Logs and metrics

## Observability

### The job is fine. Is the data?

| What the job tells you | What the users of the data ask |
|---|---|
| it ran, and it finished | is today’s data there? |
| it succeeded or failed | is all of it there? |
| how long it took | are the values sensible? |
| the error, if there was one | where did each row come from? |

This is the idea behind the whole chapter. A job can tell you that it ran, that it succeeded, how long it took, and the error if it failed. That’s monitoring the job. But the people who use the data ask different questions. Is today’s data there? Is all of it there? Are the values sensible? And where did each row come from? A job can succeed and still get every one of those wrong. Data observability means being able to answer them, from the outside, at any moment.

### Five signals for data

<div class="cards"><div><h4>Freshness</h4><p>Was the day loaded on time?</p></div><div><h4>Volume</h4><p>About as many rows as usual?</p></div><div><h4>Distribution</h4><p>Do the values look like the usual values?</p></div><div><h4>Schema</h4><p>Same columns and types as agreed?</p></div><div><h4>Lineage</h4><p>Which file, and which run, produced this row?</p></div></div>

Five signals cover most data problems. Freshness: was the day loaded, and on time? Volume: about as many rows as usual? A file cut in half shows up here. Distribution: do the values look like the usual values? An average that jumps a hundredfold is a signal. Schema: are the columns and types the ones agreed? Our contracts from Chapter 25 already check that. And lineage: for any row, which file and which run produced it. This chapter uses all five.

### What we add to the pipeline

{{diagram 29-004}}

The load task now writes structured logs, and keeps Spark’s execution metrics for every stage. After it, a new monitor task runs seven checks on the data, against objectives written in code. The results go to tables: every check into a health table, failures into an alerts table, and a critical failure fails the run. A dashboard shows the state at a glance. And for every alert, a runbook says what to do. This is version 1.4.0 of the platform. After the first incident comes 1.4.1.

## Three kinds of records

<div class="cards"><div><h4>Logs</h4><p>Events: what happened, when, with details. Searchable.</p></div><div><h4>Metrics</h4><p>Numbers over time: rows, seconds, bytes. Comparable.</p></div><div><h4>Traces</h4><p>One request through many systems. Less useful for batch jobs.</p></div></div>

Logs are events: what happened, when, with details; you search them. Metrics are numbers measured over time: rows, seconds, bytes; you compare them and draw them. Traces follow one request through many services. They matter for web systems; for a batch pipeline like ours, logs and metrics do the work.

## One JSON object for each event

{{code 29/claims-platform/src/main/scala/cloud/Args.scala 15-27}}

This is the log helper from Chapter 26. It already printed one JSON object per event, rather than a sentence. Now every line starts with three more fields. A UTC timestamp, a level such as INFO or ERROR, and the component: pipeline or monitor. Why does it matter? Because a program can filter and sort these lines without guessing at free text: show me every error from the monitor yesterday, in order.

## The log, as Databricks delivered it

{{output 29-007}}

This is the output of the driver for day 3 of the deployment run. The start event, with the catalog, the day and the input. Then one line per pipeline step, with its Spark metrics. Notice that Databricks itself hid part of the storage address, as if it were a credential: a reminder that logs are read by many people, so never log secrets.

## Keep what Spark measures

{{code 29/claims-platform/src/main/scala/obs/StageMetrics.scala 35-53}}

Spark measures everything it does: every task’s run time, CPU time, garbage collection, bytes read, shuffled and spilled. The Spark UI shows them, then forgets them when the cluster stops. So we keep them. This is a Spark listener: a Scala class that Spark calls on events. When a stage starts, we note which pipeline step caused it: the step’s name travels as the job description. When it completes, we keep one row with its metrics. 18 numbers per stage, collected while the job runs, at almost no cost.

## Put it into the pipeline

{{code 29/claims-platform/src/main/scala/cloud/CloudPipeline.scala 65-85}}

In the pipeline, the listener is registered before the work starts, and its rows are appended to a table, `ops.stage_metrics`, with the run id and the day. And if the load fails, it logs an ERROR event with the error’s class and message, still keeps the metrics, then fails as before. A failed run is exactly when you want the most information.

## Where the time went on day 3

{{output 29-010}}

The table answers: on day 3 there were 41 stages. Quarantine and the merge took the most executor time, about seven and six seconds; the merge into silver also wrote the most shuffle data, 32 megabytes. And no spill at all: nothing ran out of memory.

## One step, stage by stage

{{output 29-011}}

This is the merge in detail: each stage with its tasks, wall clock time, executor time, CPU time, garbage collection, and the shuffle it read and wrote. Look at the shuffle columns: the 9.8 megabytes stage 163 wrote are exactly what stage 165 read. That’s a shuffle: one stage writes its output in pieces, the next reads them. When a step gets slower one day, this is where you look first: which stage changed, and in which number.
