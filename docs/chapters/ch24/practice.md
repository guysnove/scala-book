---
chapter: 24
---

# Practice for chapter 24


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. State and joins

Read `Monitor.valid`, `Rules.apply` and the `transactions`/`blocked` queries. For each stateful operator, name what bounds its state.

<details markdown="1"><summary>Show the answer</summary>

| Operator | What limits its state |
|---|---|
| removing duplicates | the 10-minute watermark: older ids are forgotten |
| rules for each account | a timeout after 30 minutes without an event |
| transactions with blocked cards | watermarks on both streams, and the 30-minute range |
| transactions with accounts | no state: the accounts table is read again in each batch |

</details>

### 2. Exactly-once

Read `alertSink` and `Notifier`. Explain why a replayed batch creates no duplicate alerts or notifications.

<details markdown="1"><summary>Show the answer</summary>

- The id of an alert is made from the rule and the transaction id. So the same alert always gets the same id.
- `MERGE` inserts an alert only if its id is not in the table yet.
- The receiver ignores an id that it already has.

So a repeated batch does its work again, but nobody sees a second alert. See [Exactly once](3-exactly-once.md).

</details>

### 3. Failure

Run `Monitor crash-rules 3` after producing more events; inspect the rules checkpoint; recover; verify. Then `Monitor fail-rules 6` and watch the supervisor.

<details markdown="1"><summary>Show the answer</summary>

After the crash, `rules` has offsets for batches 0 to 3, and commits only for 0 to 2. So batch 3 runs again: 5 alerts are merged, 0 are delivered, and 5 are ignored as duplicates.

The check finds every transaction once. Only the dead letter topic has 17 messages twice, because Kafka as a sink is at least once. In the second test, the supervisor waits 4 seconds and starts the queries again. See [Crashes and failures](4-crashes-and-failures.md).

</details>

### 4. Operate

Run `StateBench hdfs|rocksdb`, `Throughput 1000|20000` and `Health`; read `logs/metrics.jsonl`.

<details markdown="1"><summary>Show the answer</summary>

- For 600,000 keys, the default store reports 213 MB of memory and RocksDB only 1.1 MB, because RocksDB keeps the state outside the Java heap.
- A limit of 1,000 gives 19 small batches in 18.1 seconds. A limit of 20,000 gives one large batch in 9.6 seconds.
- `Health` warns about every query, because its rule looks at the slowest batch ever, and the first batch is always slow. The rule should look at recent batches.

See [Throughput and the state store](5-throughput-and-the-state-store.md) and [Monitoring and architectures](6-monitoring-and-architectures.md).

</details>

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
