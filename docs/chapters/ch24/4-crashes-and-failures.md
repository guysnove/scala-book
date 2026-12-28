---
chapter: 24
lesson: 4
---

# Crashes and failures

{{output 24-015}}

The first run, available now, all five queries on two cores, at most 3,000 messages per batch. The first batches are slow, a minute and a half or more: five queries starting at once on a two core machine, each compiling its plan. Later batches take seconds. Look at the retry lines: in rules batch 0, the `MERGE` into alerts got a `ConcurrentAppendException`, and was retried after half a second, then a second.

Delta uses optimistic concurrency: two writers commit independently, and if one finds the other changed the files it read, it fails rather than corrupt anything. Our first run without retries lost the rules query to this. With retries and backoff, both MERGEs succeed. The notifier: four, then eight alerts, each needing a retry or two, all delivered once.

{{output 24-016}}

Verify. 6,155 messages. 30 malformed, all in the dead letter topic. 6,125 valid messages but only 5,989 unique ids: 136 duplicates. The transactions table: 5,989 rows, all unique. Every transaction exactly once. 30 alerts, 30 unique ids: 18 blocked card, the three planted transactions after each of six blocks; nine spikes; and three bursts, one for each planted burst, and no false ones. The notifier received 30, all distinct. And one of each: account A0008’s burst at 10:00, A0201’s card used a minute after it was blocked, and a spike: 8,040 against an average of 117.

{{output 24-017}}

6,000 more events, then a crash, on purpose, in the rules query’s batch 3: after its alerts were merged and five notifications delivered, but before Spark could commit the batch. The JVM halts. The other queries were mid way through their own batches.

{{output 24-018}}

The rules checkpoint: offsets for batches 0 to 3, commits only to 2. Batch 3 will be replayed. And the state directory holds one folder per state partition, four of them, our shuffle partitions setting, plus metadata. Each holds versioned snapshots and deltas of the per account state, so the replay starts from exactly the state batch 2 left.

{{output 24-019}}

Restart. Rules batch 3 runs again: five alerts merged, which inserted nothing, since they were already there. The notifier: six attempts, one of them a retry; zero delivered, five duplicates ignored by the idempotency key. The other queries caught up from their own checkpoints. On this first batch after a restart, our listener printed a negative lag: Spark hadn’t fetched the latest offsets yet, and our metric subtracted from nothing. The listener was corrected afterwards. It now reports the lag as unknown in that case.

{{output 24-020}}

12,293 messages. Transactions: 11,973, all unique: reconciled. 61 alerts, 61 unique ids; the notifier received 61, all distinct. The Delta sinks and the idempotent MERGE and notifier held. But look at the dead letters: 64 malformed messages, and the dead letter topic holds 81. 17 were written twice: the quality query’s batch 3 was replayed after the crash, and the Kafka sink is at least once. Exactly as the table said. Consumers of a dead letter topic must deduplicate, for example by the original partition and offset, which every dead letter carries.

## A small supervisor

{{code 24/monitoring/src/main/scala/mon/Monitor.scala 127-143}}

Not every failure is a crash of the whole JVM. When one query throws an exception, Spark stops that query and `awaitTermination` throws. Our main loop is a small supervisor: it stops the remaining queries, waits with exponential backoff, 4, 8, 16 seconds, and starts them all again from their checkpoints, up to three times. If it fails a fourth time, it gives up, and the program stops with the error. On a cluster, the job scheduler or the platform usually plays this role; the logic is the same.

{{output 24-022}}

6,000 more events, and a simulated transient failure in rules batch 6, thrown after its alerts were merged and sent. The query failed; the other four carried on, finishing their batches. The supervisor: a query failed, restart one of three, in four seconds. On restart, rules batch 6 ran again: eight alerts merged, zero delivered, eight duplicates ignored. Then batches 7 and 8, three new alerts.

{{output 24-023}}

18,425 messages; 17,963 transactions, all unique, reconciled. 90 alerts, 90 distinct, 90 received. Three bursts per run, nine; 18 blocked card alerts per run, 54. The dead letter topic still has its 17 duplicates from the crash: 111 for 94 malformed messages.
