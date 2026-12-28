---
chapter: 16
lesson: 5
---

# Metrics, thresholds and gates

## Numbers for the whole batch

{{sim gate}}

The dataset checks. Each metric is a small function: non-null rate, the share of rows with a value; duplicate rate, the share of rows whose key is repeated; orphan rate, the share without a matching reference; row count; hours since the latest record; and the valid rate. And status compares a value with the thresholds: beyond a fail threshold, FAIL; beyond a warn threshold, WARN; otherwise PASS. Two levels matter: warnings tell you something is drifting before it becomes a failure.

{{code 16/data-quality/src/main/scala/dq/Validator.scala 74-86}}

## Where should the limits be?

How do you choose thresholds? From two things: what normal batches look like, which profiling tells you, and what the consumer can tolerate. Set the warning just outside normal variation, and the failure where the data stops being fit for purpose. Then review them as you learn. A check that warns every day trains everyone to ignore it, and a failure threshold that’s too tight blocks good data. Both are failures of the quality system.

## The gate

{{code 16/data-quality/src/main/scala/dq/QualityPipeline.scala 83-98}}

If any check failed, the batch’s valid rows go to a holding table, `dq.held`, not to silver; the batch is logged as held; and an error alert lists the failed checks. Consumers keep seeing yesterday’s good data, rather than today’s doubtful data. Otherwise the valid rows are appended to `silver.claims` and the batch is logged as published, with a warning alert if any check warned. A held batch isn’t deleted: once someone has investigated, it can be released, or corrected and re-run.

## Three batches, three outcomes

### Batch 1: published, with warnings

{{output 16-025}}

This is the batch of 1 November. The contract is `claims`, version 1.0.0, owned by the claims platform team. Reconciliation: 20,032 in, equals 19,735 valid, plus 265 invalid, plus 32 exact duplicates removed. Reconciled: every row is accounted for. The rule statistics, worst first. 73 bad diagnosis codes, each failing both the format and the existence rule. 71 received before service: a warning, so those rows stay valid. Then unknown providers, PAYED statuses, future service dates, missing members, and 28 payments above the allowed amount. Small numbers, and each one is a row we know about, with a reason.

{{output 16-026}}

The checks: `member_id` complete at 99.81%, a warning; claim ids not quite unique, a warning; provider orphans, a warning; volume and freshness pass; the valid rate, 98.7%, a warning. No failures, so the batch was published, 19,735 rows, with a warning alert.

### Batch 2: held at the gate

{{output 16-027}}

Batch 2. 20,348 in, equals 17,568 valid, plus 2,483 invalid, plus 297 duplicates. Reconciled. Every rule failed about ten times more often than yesterday: 4.11% bad diagnosis codes, and so on.

{{output 16-028}}

And four checks failed: `member_id` complete at 98.12%, below the 99% limit; 1.46% duplicated claim ids; 1.91% unknown providers; and a valid rate of 87.6%. The gate held the batch: the valid rows went to `dq.held`, not to silver, and an error alert was raised. One thing it did not catch: the 51 claims re-sent under new ids. They have unique ids and pass every rule; only attribute matching finds them. No set of rules catches everything; know which problems yours can’t see.

### Batch 3: rejected by the contract

{{output 16-029}}

Batch 3 has 20,000 rows, and the schema check stopped it at once. The required field `member_id` is missing, and `patient_id` is unexpected. A critical alert: nothing loaded, contact the claims platform team. Notice what it didn’t report: billed as text with a currency. The schema check runs first, on column names; if it had passed, the type rule would then have failed every row’s billed. Rejecting the whole batch is right here: when the shape is wrong, row by row results would just be 20,000 copies of the same problem.
