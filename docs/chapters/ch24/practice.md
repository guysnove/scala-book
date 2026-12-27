---
chapter: 24
---

# Practice for chapter 24


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. State and joins

Read `Monitor.valid`, `Rules.apply` and the `transactions`/`blocked` queries. For each stateful operator, name what bounds its state.

The lessons of this chapter show this step by step, with the real results.

### 2. Exactly-once

Read `alertSink` and `Notifier`. Explain why a replayed batch creates no duplicate alerts or notifications.

The lessons of this chapter show this step by step, with the real results.

### 3. Failure

Run `Monitor crash-rules 3` after producing more events; inspect the rules checkpoint; recover; verify. Then `Monitor fail-rules 6` and watch the supervisor.

The lessons of this chapter show this step by step, with the real results.

### 4. Operate

Run `StateBench hdfs|rocksdb`, `Throughput 1000|20000` and `Health`; read `logs/metrics.jsonl`.

The lessons of this chapter show this step by step, with the real results.

## Independent exercises

### A. The watermark trade-off

Count valid, de-duplicated transactions per 5-minute window with a 1-minute and a 10-minute watermark. Report rows dropped as too late, transactions in closed windows, and peak state.

<details markdown="1"><summary>Show the answer</summary>

| Watermark | In closed windows | Dropped as too late | Peak state rows |
|---|---|---|---|
| 1 minute | 17,840 | 121 | 2,902 |
| 10 minutes | 12,051 | 0 | 13,224 |
Shorter: faster and cheaper, loses late events; longer: complete, later, more state. (17,963 unique valid transactions in total.)

</details>

### B. Why idempotent?

Take ten alerts as one batch and write them twice to a new Delta table: once with append, once with MERGE on `alert_id`. Count rows and distinct alerts after each write.

<details markdown="1"><summary>Show the answer</summary>

Append: 10 rows → 20 rows (10 distinct). MERGE: 10 rows → 10 rows. A replayed batch duplicates an append sink; a keyed MERGE is unaffected.

</details>

### C. State that never shrinks

De-duplicate the whole topic by `txn_id` with `dropDuplicates` and with `dropDuplicatesWithinWatermark`, and print the state rows after each micro-batch.

<details markdown="1"><summary>Show the answer</summary>

`dropDuplicates`: 2,902 → 5,833 → … → 17,963 (every id, forever). `dropDuplicatesWithinWatermark`: grows to 13,224, then shrinks to 13,161 and 10,598 as ids pass the watermark.

</details>
