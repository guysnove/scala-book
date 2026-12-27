---
chapter: 23
lesson: 4
---

# Spark Structured Streaming

## A table that keeps growing

{{diagram 23-017}}

The idea of Spark Structured Streaming is simple: treat a stream as a table that keeps growing. Each event is a new row appended to an unbounded input table. Spark processes it in micro batches: every so often it takes the rows that arrived since the last batch, and only those. You write the query exactly as for a batch DataFrame: select, filter, `groupBy`, join. Spark works out how to run it incrementally, keeping whatever state it needs, such as running counts, between batches. The same Catalyst plans from Chapter 22, run again and again on new data.

## Almost the same code as for a file

{{code 23/streaming/src/main/scala/stream/FirstStream.scala 11-36}}

In code: spark.readStream instead of read, format `kafka`, the broker, and the topic to subscribe to. Starting offsets earliest: with no checkpoint yet, start at the beginning of each partition. And `maxOffsetsPerTrigger`: at most a thousand records per micro batch, which bounds each batch’s size. Then `writeStream` instead of write: here to the console sink, two rows per batch. The trigger, `AvailableNow`, means: process everything available at the start, in as many micro batches as needed, then stop. And a checkpoint location, which the next lesson explains.

{{output 23-019}}

IsStreaming: true. And the schema of every Kafka source: key and value, as binary, because Kafka stores bytes; the topic, partition and offset where the record lives; its timestamp, and the timestamp type. Our query casts the value to a string and parses it with `from_json` and the event schema, the contract we defined in Common.

{{output 23-020}}

Each micro batch printed its first two rows: partition 1, offsets 0 and 1, then 350, then 700. And the progress of each batch, from a listener: batch 0 read 999 rows, from nothing to offsets 308, 350 and 341 in the three partitions. Batch 1 continued exactly where batch 0 ended. The thousand record limit was shared across partitions in proportion to what they held. Five full batches, and a sixth with the last eight rows: 5,000, matching the producer. Those start and end offsets are what Spark writes to its checkpoint before each batch, and that’s how it knows where to resume.

## Sources, sinks, triggers, checkpoints

### Where from, where to?

| | Built in | Good to know |
|---|---|---|
| sources | Kafka, files; `rate` and sockets for tests | Kafka and files can be read again from a position |
| sinks | files, Kafka, console, memory | the file sink writes each batch only once |
| Delta Lake | source and sink | with transactions |
| `foreachBatch` | your own code for each batch | write anywhere, but make it safe to repeat |

Sources and sinks. Sources: Kafka, files arriving in a folder, and test sources. Kafka and file sources can replay from a recorded position, which is what makes recovery possible. Sinks: files, Kafka, the console and memory for testing, and foreach batch, which hands you each micro batch as an ordinary DataFrame, to write anywhere. The file sink is exactly once: it records which files belong to which batch in a metadata log, so a rerun batch can’t add duplicates. Delta Lake is both a source and a sink, with transactions. With `foreachBatch`, idempotence is your job: Chapter 24 goes deeper.

### When does a batch start?

| Trigger | What it does | When |
|---|---|---|
| (default) | the next batch starts when the last one is finished | results as fast as possible |
| `ProcessingTime("5 seconds")` | a batch every 5 seconds | a steady rhythm, fewer small files |
| `AvailableNow()` | everything that is there now, then stop | a job on a schedule |
| `Continuous("1 second")` | an experiment, with few operations | rarely |

Triggers decide when micro batches run. By default, the next starts as soon as the previous one finishes. A processing time trigger runs one every N seconds: steadier, and fewer small output files. Available now processes everything that’s there and stops: the same streaming code, run as a scheduled job, for example from Airflow, with all the incremental bookkeeping kept in the checkpoint. Trigger once is its deprecated predecessor. And continuous processing, experimental, for millisecond latency with a limited set of operations. Our project uses `AvailableNow` and processing time.

### How a query remembers

{{diagram 23-023}}

Checkpointing. Before batch 5 runs, for example, the query writes `offsets/5`: exactly which offsets of which partitions this batch will read. A write ahead log. Then the batch runs, writing to the sink, and saving any state, such as running aggregates, under state. When it’s done, it writes `commits/5`. On restart, Spark compares the two: if the last offsets file has no matching commit, that batch is run again, with exactly the same offsets. Replayable sources plus idempotent sinks give exactly once results. Each query needs its own checkpoint location, and you must never share or delete it while the query is meant to continue.
