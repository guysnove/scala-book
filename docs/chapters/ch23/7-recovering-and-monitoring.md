---
chapter: 23
lesson: 7
---

# Recovering and monitoring

## Recovering a failed streaming application

{{output 23-034}}

5,000 more events arrive, continuing in time from 10:08. Partition 2’s offsets now start at 1,708, exactly where the first batch ended.

<p class="earlier">The progress lines on this page are from November 2026, when the program still grouped by category only. It now groups by category and currency, so the state holds about 3 times as many rows. The batches and the watermarks are the same.</p>

{{output 23-035}}

Now the pipeline runs with a five second trigger, set to crash after two micro batches of the valid query. Notice the batch numbers: valid starts at batch 3. It read its checkpoint and continued where the first run ended, with no need to say where. Valid ran batches 3 and 4, quarantine 3 and 4, `by_category` batch 4. Then: simulated crash, the JVM halted, no clean shutdown, no chance to finish what was in flight. Exit code 1.

{{output 23-036}}

The checkpoints after the crash. Valid: offsets 0 to 4, commits 0 to 4. Every batch it started, it finished. Quarantine: offsets 0 to 5, but commits only to 4. Batch 5 was planned, its offsets written, and then the JVM died before it committed. The offsets file for batch 5 records exactly which offsets it was going to read: up to 3,066, 3,538, and 3,396.

{{output 23-037}}

Restart, with available now. Valid ran batch 5, the remaining 1,002 rows. Quarantine ran batch 5 again, with the same offsets it had planned before the crash. `by_category` caught up through batches 5, 6 and 7, its state restored from the checkpoint, the watermark carrying on from 9:58.

{{output 23-038}}

And the proof. 10,000 events on the topic; 9,810 valid, 190 quarantined: 10,000. Reconciled, with no duplicate transaction ids, even though one batch of the quarantine ran twice. That’s exactly once output: Kafka can replay the same offsets, the checkpoint knows which ones, and the Parquet sink’s metadata log ignores a batch it has already committed. 41 groups of window, category and currency are now closed.

### What to do after a problem

| What happened | What to do |
|---|---|
| a crash, a lost machine, a new version | start the same query with the same checkpoint |
| bad events | quarantine; one record must never stop the query |
| a mistake in the logic | go on, or read Kafka again with a new checkpoint |
| you change the query | filters can keep the checkpoint; other groups or keys need a new one |
| Kafka has deleted old records | what you never read is gone: watch the lag |
| the checkpoint is lost | start from known offsets, and compare |

Recovery, in general. A crash, a lost machine, or a deployment: restart the same query with the same checkpoint, as we just did. Bad events: quarantine them; one malformed record must never stop the pipeline. A bug in the logic: fix it, then decide whether to continue, or reprocess from Kafka into fresh outputs with a new checkpoint, if retention still holds the data.

Changing the query: simple changes can keep the checkpoint; changing aggregations or keys needs a new one, because the saved state no longer fits. If the query is down longer than Kafka’s retention, the unread events are gone: alert on lag long before that. And if a checkpoint is lost, start a new one from known offsets, given as JSON in starting offsets, and reconcile.

## Monitoring streaming queries

{{output 23-040}}

This time, everything runs at once. The pipeline starts first, with its five second trigger, and then a producer sends 50 events a second for a minute. The first batches catch up on the backlog: 105 rows, 632. Then it settles: 250 rows per batch, every batch: 50 a second, times five seconds. Most batches finish in one to two seconds, well within the trigger interval. A query whose batch duration stays below its trigger interval is keeping up.

{{output 23-041}}

The watermark of the `by_category` query advances steadily, 10:13, 10:15, 10:16, and its state holds 15 to 20 rows (45 to 60 with the currency): old windows finalized and removed as new ones open. State that stays flat is healthy; state that only grows means a missing or too generous watermark. At the end, the producer’s own report: 3,000 events in 60 seconds.

{{output 23-042}}

And after the live run: 16,000 on the topic, 15,681 valid, 319 quarantined. Reconciled, no duplicates, 71 closed groups.

{{output 23-043}}

One more detail: the consumer group list shows only `fraud-checks`. Spark’s Kafka source doesn’t commit offsets to Kafka consumer groups; its positions live in its own checkpoint, which is what makes them consistent with its outputs. To watch a Spark query’s lag, use its progress, which reports the latest offsets available against those it has processed, or a tool that reads the checkpoint.

### What to watch

| Look at | Good | Look closer when |
|---|---|---|
| time of a batch | well below the trigger | it gets close: the query falls behind |
| rows in, rows processed | the same | more come in than are processed |
| Kafka lag | small and steady | it grows |
| rows of state | flat | it only grows: check the watermark |
| watermark | moves forward | it stands still |
| quarantine | few, always about the same | it jumps: a producer changed something |

What to monitor. Batch duration against the trigger interval, and input rate against processing rate: the two signs of falling behind. Kafka lag: how far the processed offsets are behind the latest. State size, which should be flat. The watermark, which should advance; a stuck watermark often means a partition with no new events. And the quarantine rate: a sudden jump usually means a producer changed its events, and the contract broke. The Spark UI’s Structured Streaming tab charts most of these per query; in production, the listener sends them to your metrics system.
