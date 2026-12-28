---
chapter: 23
---

# Practice for chapter 23


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. You don’t need Kafka, Azure or any other account for this.

{{exercise spend-per-currency}}

## Guided exercises

### 1. Kafka

Create and describe the topic; produce 5,000 events; read three with the console consumer; run two consumers in one group and describe the group’s offsets and lag.

<details markdown="1"><summary>Show the answer</summary>

- The topic has three partitions. They get 1,540, 1,752 and 1,708 events.
- The two consumers share the work: one reads partition 2, the other reads partitions 0 and 1. Each reads 500 events.
- The lag is the end of the partition minus the group’s position. Right after the first 5,000 events, partition 1 ends at 1,752, so the lag is 1,752 − 500 = 1,252. The output in the lesson was made later, when more events had arrived and the partition ended at 4,624: 4,624 − 500 = 4,124.

See [Kafka: topics and producers](2-kafka-topics-and-producers.md) and [Consumers, groups and offsets](3-consumers-groups-and-offsets.md).

</details>

### 2. Structured Streaming

Run `stream.FirstStream` and explain each micro-batch’s offsets. Run `stream.Modes` and explain what each output mode emitted, and why.

<details markdown="1"><summary>Show the answer</summary>

Each batch starts exactly where the one before ended. Five full batches and a small last one read all 5,000 events.

- **append** writes a window once, when the watermark says that it is final.
- **update** writes only the windows that changed in this batch.
- **complete** writes the whole result every time. It even counts the event that came much too late, because it never forgets a window.

See [Spark Structured Streaming](4-spark-structured-streaming.md) and [Event time, watermarks and output](5-event-time-watermarks-and-output.md).

</details>

### 3. The pipeline

Read `Pipeline.scala`: the rules, the three sinks and checkpoints, the listener. Run it with `available-now` and reconcile with `stream.Verify`.

<details markdown="1"><summary>Show the answer</summary>

4,885 valid + 115 in quarantine = 5,000 on the topic, and no transaction appears twice.

The 115 are 35 invalid amounts, 31 broken messages, 28 missing accounts and 21 unknown currencies. The table by category and currency has only the first window so far, because append waits until a window is final. See [Project: checking transactions](6-project-checking-transactions.md).

</details>

### 4. Operate it

Produce more events; run `Pipeline crash 2`; inspect `checkpoints/*/offsets` and `commits`; recover; verify. Then run it live while a producer sends 50 events a second.

<details markdown="1"><summary>Show the answer</summary>

After the crash, the quarantine query has the file `offsets/5`, but no `commits/5`. So batch 5 was planned and not finished. After the restart, Spark runs exactly this batch again.

The check finds 9,810 + 190 = 10,000 events and no duplicates. In the live run, each batch has about 250 rows: 50 events a second, for 5 seconds. See [Recovering and monitoring](7-recovering-and-monitoring.md).

</details>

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
