---
chapter: 17
lesson: 4
---

# Running it, failures and backfills

## Running the pipeline

### The loop of the orchestrator

{{sim pipeline}}

The orchestrator’s loop, for each batch date and each step in dependency order. First: is any dependency FAILED or BLOCKED in this run? Then this step is BLOCKED: running it on missing or stale input would be worse than not running it. Second: unless we’re forcing, a step that already SUCCEEDED for this date isn’t run again. That’s what makes a failed run resumable: run the same command, and only the unfinished work happens. Otherwise, run it, inside try.

The variable `FAIL_STEP` lets us inject a failure for practice. The step’s class is created by name, from the configuration, and run with its context. On success, it records lineage: the step, its inputs, the tables it depends on plus any source file, and its output. And on any exception, the step is recorded as FAILED with the error message, and the loop carries on with whatever doesn’t depend on it. Every outcome, succeeded, failed, blocked or already done, is appended to `ops.step_runs`.

{{code 17/pipeline/src/main/scala/etl/Pipeline.scala 67-96}}

### First run

{{output 17-024}}

The first run, for 1 November. Each step in order, with rows in and out, and seconds. Bronze: 6,180 rows, as delivered. The reference tables. Silver: 6,180 in, 6,150 inserted: 30 re-sent duplicates removed. The two gold tables recomputed 1 November, from 5,950 valid transactions, excluding the voided ones. The times, 10 to 40 seconds a step, are mostly Spark and Delta overhead on a small, busy machine; the data is tiny. On a cluster the overhead is similar and the data much bigger: one reason real pipelines don’t make steps too small.

{{output 17-025}}

The same command again. Every step: already done, succeeded in an earlier run. Nothing is read or written. A scheduler that accidentally triggers a run twice does no harm.

{{output 17-026}}

And with force, every step really runs again. Bronze replaced its partition: still 6,180 rows, not 12,360. Silver read 6,180 rows and wrote zero: every row’s hash matched, so the merge inserted and updated nothing. And gold had nothing to recompute. Running twice gave exactly the same tables as running once. That’s idempotency, and it’s what makes everything else in this chapter safe.

## Failures and backfills

### Backfill: run the past

A backfill runs the pipeline for a range of past dates. You need one when a new table needs history, when a bug fix has to be applied to old data, or when a source sends a block of historical files. It’s only possible if steps are parameterised by date and idempotent: a backfill is just many ordinary runs. Ours takes a range. The next run backfills 2 to 5 November, with a failure in silver on 3 November, as if the database had been away for a moment.

{{output 17-028}}

2 November: all six steps succeeded. 3 November: bronze and the reference tables succeeded. Silver failed, with the reason: injected failure. And both gold steps were BLOCKED: upstream failed, silver dispensing. They didn’t run on incomplete data.

{{output 17-029}}

But 4 and 5 November still ran: their steps don’t depend on 3 November. One bad date doesn’t stop the whole backfill. At the end, the run reports finished with failures, and tells you what to do: fix the cause, then run the same command again. And sbt shows the program’s exit code: one. A scheduler sees that and alerts.

{{output 17-030}}

After fixing the cause, here by simply not injecting the failure, the same command. 2 November: everything already done. 3 November: bronze and the references, already done. Silver ran: 6,000 inserted. And the gold steps that had been blocked ran, recomputing 3 November. They read the affected dates from silver’s recorded result, written by this run.

{{output 17-031}}

4 and 5 November: all already done. The recovery did exactly the missing work, and nothing else. No manual cleanup, no list of what to re-run by hand: the pipeline’s own records knew.
