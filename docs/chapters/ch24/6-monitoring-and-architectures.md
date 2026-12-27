---
chapter: 24
lesson: 6
---

# Monitoring and architectures

## Monitoring and data quality

### Write down numbers for every batch

{{code 24/monitoring/src/main/scala/mon/Metrics.scala 10-28}}

Monitoring. The listener now writes one JSON line per batch per query: rows, input and processing rates, duration, lag, state rows and memory, watermark. The lag sums latest minus processed offsets over every source, and, after the bug we saw during recovery, reports minus one, unknown, when Spark hasn’t fetched the latest offsets yet. A metrics system would ingest these lines; here a health check reads them.

{{output 24-030}}

45 lines, one per batch per query, across the three runs. The last two: rules batches 7 and 8, with the input and processing rates, durations, lag zero, 218 accounts in state, a fifth of a megabyte, and the watermark.

### A health check, and a bad rule

{{output 24-031}}

The health check: the latest batch of each query, with total rows, lag, the slowest batch, current and peak state. Lag is zero everywhere. State: the transactions query holds about 10,000 ids in its deduplication state, the blocked join seven and a half thousand buffered rows, the rules 218 accounts. All bounded by watermarks and timeouts. And every query is flagged: slow batches.

Its rule is the slowest batch over 30 seconds, and every query’s first batch took one to three minutes, starting five queries on two cores. That’s a bad rule, not a sick system: a health check should look at recent batches, or a percentile, not the worst ever. Tuning alert rules so they’re true is part of the work; an alert that’s always red gets ignored.

### Quality in a stream

| Check | How |
|---|---|
| broken messages | `from_json` gives null → dead letter topic, with partition and offset |
| broken rules | a column with the reason; the query goes on |
| copies | `dropDuplicatesWithinWatermark`, and count them |
| complete? | messages = unique + copies + dead letters |
| numbers for each batch | share of invalid rows, delay → a quality table |
| changes | warn when the share jumps |

Streaming data quality, as this system does it. Parse failures to a dead letter topic, with their partition and offset. Rule violations routed by reason, never crashing the query. Duplicates removed, and counted. Completeness, by reconciliation: every message is valid, a duplicate, or a dead letter. Per batch metrics into a quality table, written with a MERGE on the batch id, so a replayed batch doesn’t count twice. And drift: alert when the invalid rate or the volume jumps compared with recent batches; it usually means a producer changed.

## Production streaming architectures

### Two architectures

| Lambda | Kappa |
|---|---|
| a slow, complete batch way, and a fast, rough way | one way: the stream |
| the same logic is written twice | one code |
| the results are merged when someone asks | to do it again, replay the log |
| older: Hadoop and Storm | today: Kafka, Structured Streaming and Delta |

Production architectures. The Lambda architecture runs two paths: a batch layer that’s complete but slow, and a speed layer that’s fast but approximate, merged when queried. Its problem is two codebases computing the same thing, which drift apart. The Kappa architecture uses one streaming path, and reprocesses by replaying the log. One codebase, one semantics. It needs the history to be replayable: long Kafka retention, or a Delta table of everything ingested, like our transactions table. Structured Streaming’s available now trigger blurs the line further: the same code runs continuously or as a scheduled batch.

### A checklist for production

- **Contracts:** schemas have versions; producers own the quality; there is a dead letter topic.
- **State:** a limit everywhere; RocksDB for large state; choose the shuffle partitions once.
- **Sinks:** Delta, or a `MERGE` that is safe to repeat; an id for every call to another system.
- **Operation:** checkpoints on safe storage; restarts by a supervisor; warnings on lag and time.
- **Changes:** know which changes keep the checkpoint, and test with a replay.
- **Size:** a limit for each trigger; measure how long a recovery takes.
