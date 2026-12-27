---
chapter: 24
---

# Quiz and summary for chapter 24

## What to remember

- State is what a stream remembers. It is kept for each key, saved, and needs a limit.
- Watermarks limit windows, joins and removed copies. Time limits end your own state.
- A join of two streams needs watermarks and a time range.
- Exactly once needs three things: a source that can be read again, saved state, and a sink that recognizes copies.
- `foreachBatch`, Kafka sinks and calls may happen twice. Give each result a fixed id.
- After a crash, a repeated batch does no harm if every write is safe to repeat.
- Limit the size of each batch. Use RocksDB when the state is large.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Programming guide (stateful operations, watermarks, joins, deduplication, fault tolerance): <https://spark.apache.org/docs/latest/streaming/index.html>
- Kafka integration (maxOffsetsPerTrigger, minOffsetsPerTrigger, maxTriggerDelay): <https://spark.apache.org/docs/latest/streaming/structured-streaming-kafka-integration.html>
- Table streaming reads and writes (exactly-once with txnAppId/txnVersion): <https://docs.delta.io/latest/delta-streaming.html>
- Concurrency control (optimistic concurrency, ConcurrentAppendException): <https://docs.delta.io/latest/concurrency-control.html>
- MERGE: <https://docs.delta.io/latest/delta-update.html>
- AWS, "Summary of the Amazon Kinesis Event in the Northern Virginia (US-EAST-1) Region" (November 2020): <https://aws.amazon.com/message/11201/>
