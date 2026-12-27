---
chapter: 20
lesson: 4
---

# Running it, and failing safely

## Running the framework

### The first day

{{output 20-026}}

The sources are an embedded H2 database with 2,000 policies, created with the secret credentials; a payments file with 3,000 rows; and a claim events file with 816 lines.

{{output 20-027}}

Payments: source column names, a policy reference, an amount as text, the date as day, month, year, and the method in lower case. Claim events: JSON lines.

{{output 20-028}}

The first run. Every stage emits a structured log event, a JSON line: run, dataset, stage, and numbers. Policies: read 2,000 rows, all valid, merged: 2,000 inserted, 2,000 in the target, reconciled true. Claim events: 816 read, 16 dropped by dedupe, 800 inserted, reconciled.

{{output 20-029}}

And the run’s summary: status, rows read, dropped, quarantined, inserted, updated, seconds, and a note from the reader. Payments: 3,000 read, 12 quarantined by the rules, 2,988 inserted. Policy balance, the gold table: four rows, one per product. Notice the order: policies before payments, because payments depends on it; claim events, which depends on nothing, ran in between.

### The second day

{{output 20-030}}

Then the source moves on a day: a hundred policies get a 5% premium increase, 50 new ones are sold, and new payment and event files arrive.

{{output 20-031}}

Day 2, the same command. Policies: the reader asked for rows updated after the stored watermark, 8:00 on 1 November, and got 150: 50 inserted, a hundred updated. Claim events and payments: one new file each, out of two; the first day’s files weren’t read again. Payments quarantined seven. Every dataset reconciled. Incremental processing, from configuration alone.

## Failure isolation and recovery

### The third day, with a wrong password

{{output 20-032}}

Day 3 at the source: 103 policies changed, 50 new, new files.

{{output 20-033}}

Now we run with a wrong database password, as if a credential had been rotated without updating the secret store. Policies FAILED: Spark couldn’t connect, and its message even redacts the connection URL. Claim events, which doesn’t depend on policies, ran normally: 800 new events. Payments was SKIPPED, because it looks up policies; and policy balance, which needs both, too. The process exited with code 1, so a scheduler would alert.

### Correct it, and run again

{{output 20-034}}

With the secret fixed, the same command. Policies picks up from its last committed watermark, 10:00 on 2 November, because the failed run committed nothing: 153 rows, 50 inserted, 103 updated. Claim events: no new data, it already succeeded. Payments: the third file, 13 quarantined. And gold recomputed. Recovery took no manual steps at all.

### What to do when it fails

| What happened | What the framework did | What you do |
|---|---|---|
| a source can’t be reached, or a secret is wrong | FAILED; what needs it is SKIPPED; nothing saved | repair it, and run again |
| bad rows in a file | quarantine, with the names of the rules | tell the producer; reprocess the new file |
| the counts don’t match | FAILED, before saving | look for a bug: this is not bad data |
| a rule or mapping was wrong | exactly what it was told | correct the description; reprocess from that date |
| a crash in the middle | the progress wasn’t saved | run again |

Error recovery, as a short playbook. A source unreachable, or a wrong secret: the dataset fails, its dependents are skipped, nothing is committed; fix the cause and run again. Bad rows: quarantined, with reasons, and the run succeeds; tell the producer, and reprocess if they resend. A reconciliation mismatch fails the dataset before commit: that’s a bug in a module or the framework, not bad data, and deserves investigation.

A wrong rule or mapping: the framework did what it was told; fix the specification, and reprocess from the affected date. And a crash in the middle: writes are idempotent and progress wasn’t committed, so run again. Notice how often the answer is the same command. That’s the payoff of the design.

## Reprocessing

### Do it again

Reprocessing mechanisms. To reprocess is to forget that some input was processed, then run that dataset and everything downstream of it again. For files, the framework deletes their rows from the manifest, optionally only from a given date; for a database, it resets the watermark; SQL and Delta sources are recomputed anyway. It’s safe because every write is idempotent and progress is committed last: the two decisions that everything in this chapter leans on.

{{output 20-036}}

Suppose the payment provider tells us its files since 2 November were generated with a bug, and resends them, or we changed a payments rule. `reprocess payments --from 2026-11-02`: two files removed from the manifest. The run read 6,000 rows again, quarantined 20, and the merge inserted zero and updated zero: these files were identical, so nothing changed. Had they been corrected, exactly the changed rows would have been updated. Policy balance, downstream, was recomputed. Policies and claim events weren’t touched.

## Audit and observability

### Every run leaves a record

{{output 20-037}}

The audit table, `ops.fw_runs`, pivoted by run and dataset: the full history. Two clean runs; the failure, with its skips; the recovery, with no new data for claim events; and the reprocess, which touched only payments and its downstream gold table.

{{output 20-038}}

And observability: one JSON lines log file per run. Because every event is structured, logs can be searched, aggregated and alerted on by any log tool, or by Spark itself.

## Environments

### The same pipeline, another environment

{{output 20-039}}

Environment configuration in action: the same specification, run with `test.json`, for one dataset, claim events. It reads all three files, because the test environment has its own manifest, and writes to `test_silver.claim_events`. Nothing in dev was touched.

{{output 20-040}}

Every table, with row counts. gold, ops, quarantine and silver, with the prefix `dev_`; and separately, `test_ops` and `test_silver`. Two environments, one specification. 52 rows in dev quarantine for payments: 12 seven and 13 from the three days, and 20 again from the reprocess, each with its run id, as ADR 3 warned.
