---
chapter: 24
lesson: 5
---

# Throughput and the state store

## A limit for each batch

{{output 24-024}}

Throughput and backpressure. DStreams, Spark’s old streaming API, had automatic backpressure. Structured Streaming doesn’t: you bound each micro batch with rate limits, mainly `maxOffsetsPerTrigger` for Kafka. The same backlog, 18,425 messages, aggregated per account. With a limit of a thousand: 19 batches, none over 999 rows, about 400 milliseconds each once warm, 18 seconds in all.

{{output 24-025}}

With a limit of 20,000: one batch with everything, done in under ten seconds, twice the throughput, because per batch overhead is paid once. But that batch’s size is the whole backlog: after an outage, the first batch could be hours of data, and run out of memory. The limit trades throughput for predictability. Size it so a batch fits in memory and finishes within the trigger interval, and the query catches up at a controlled pace.

## What makes a stream faster, or steadier

| Setting | Effect |
|---|---|
| `maxOffsetsPerTrigger` | the largest batch: memory and time are predictable |
| `minOffsetsPerTrigger`, `maxTriggerDelay` | wait for enough rows: fewer tiny batches |
| the trigger | longer: efficient; shorter: faster results |
| Kafka partitions | how many tasks can read at once |
| `spark.sql.shuffle.partitions` | tasks for the state; fixed by the checkpoint |
| fewer queries, or more cores | all queries share the same executors |

The levers. `maxOffsetsPerTrigger` caps a batch. `minOffsetsPerTrigger`, with a maximum delay, avoids many tiny batches when traffic is low. The trigger interval trades latency for efficiency. Kafka partitions decide read parallelism. Shuffle partitions decide the parallelism of stateful operators, and they’re recorded in the checkpoint: changing them later needs a new checkpoint, so choose them up front. And queries share executors: our five queries on two cores were slow to start for exactly that reason.

## Where the state lives

{{output 24-027}}

The state store. By default, state lives in the executor’s JVM heap, in hash maps, and is checkpointed as files: the HDFS backed state store. Deduplicating 600,000 unique keys in four batches: state rows grow to 600,000, and the memory it reports grows to 213 megabytes. The heap in use afterwards: 719 megabytes. Large state in the heap means long garbage collection pauses, as we measured in Chapter 22.

{{output 24-028}}

With the RocksDB state store, the same 600,000 keys. Its reported memory is tiny, because RocksDB keeps state in native memory and on local disk, outside the JVM heap; the heap in use is 292 megabytes instead of 700. Batches were slightly slower here, and commits took around half a second, writing to local disk. For large state, millions of keys, RocksDB is the recommended choice: it trades a little speed for stable memory and no garbage collection pressure. Like shuffle partitions, the provider is part of the checkpoint: choose it before the first run.
