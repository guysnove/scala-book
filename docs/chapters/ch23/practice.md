---
chapter: 23
---

# Practice for chapter 23


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Kafka

Create and describe the topic; produce 5,000 events; read three with the console consumer; run two consumers in one group and describe the group’s offsets and lag.

The lessons of this chapter show this step by step, with the real results.

### 2. Structured Streaming

Run `stream.FirstStream` and explain each micro-batch’s offsets. Run `stream.Modes` and explain what each output mode emitted, and why.

The lessons of this chapter show this step by step, with the real results.

### 3. The pipeline

Read `Pipeline.scala`: the rules, the three sinks and checkpoints, the listener. Run it with `available-now` and reconcile with `stream.Verify`.

The lessons of this chapter show this step by step, with the real results.

### 4. Operate it

Produce more events; run `Pipeline crash 2`; inspect `checkpoints/*/offsets` and `commits`; recover; verify. Then run it live while a producer sends 50 events a second.

The lessons of this chapter show this step by step, with the real results.

## Independent exercises

### A. How late is late?

For every valid event, compute how far its event time is behind the latest event time that had reached Kafka before it (in arrival order). Report the median, the 99th percentile and the maximum, and how many events would have been dropped by the 10-minute watermark.

<details markdown="1"><summary>Show the answer</summary>

A window over arrival order (`kafka_time`) computes the running maximum event time. Of 15,681 valid events: median 0 s behind, p99 497 s, max 599 s; 442 arrived more than a minute behind; **0** more than 10 minutes, so the watermark dropped nothing. (Event times are synthetic, so arrival order, not wall-clock delay, is the meaningful measure.)

</details>

### B. A Kafka sink

Publish the quarantined events to a new topic, `transactions_invalid`, keyed by reason, with a JSON value holding the reason, the raw event, and its partition and offset. Check the count against the quarantine, and read a few with the console consumer.

<details markdown="1"><summary>Show the answer</summary>

Read all 16,000 events, published **319** invalid ones to `transactions_invalid`: exactly the quarantine’s count. The console consumer shows keys `invalid amount`, `malformed`, `missing account`. Note: the Kafka sink is at-least-once; consumers should de-duplicate (e.g. by source partition and offset).

</details>

### C. Sliding windows

Count transactions and spend per account in 10-minute windows that start every 5 minutes, in update mode, and print the three busiest (window, account) pairs for each micro-batch.

<details markdown="1"><summary>Show the answer</summary>

10-minute windows every 5 minutes (each event in two windows), update mode: batch 0 updated 485 (window, account) rows, busiest A0046 with 20 transactions in both overlapping windows; later batches move through 10:05–10:30; the last batch only advanced the watermark.

</details>
