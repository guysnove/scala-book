---
chapter: 23
lesson: 6
---

# Project: checking transactions

## From events to checked results

{{diagram 23-028}}

The project is a streaming pipeline that reads transaction events from Kafka, validates them, and writes analytical results. Each event is parsed against the schema and checked against rules; the first rule it breaks becomes its reason. Valid transactions go to Parquet, partitioned by event date. Invalid ones go to a quarantine, with the reason, the raw text, and the topic, partition and offset they came from, so anyone can find the original.

And the analytics: spend per category and currency in five minute event time windows, with a ten minute watermark, written in append mode, so each window is written once, when it’s final. Three streaming queries, three checkpoints.

{{code 23/streaming/src/main/scala/stream/Pipeline.scala 19-48}}

The source: Kafka, from the earliest offsets, at most 2,000 records per micro batch. The rules, as one when chain giving the reason. Malformed: `from_json` returns nulls when the text isn’t valid JSON, so a missing transaction id or event time means the record couldn’t be parsed. Then missing account, invalid amount, zero or negative, and unknown currency. The missing currency needs its own test: `isin` on a null gives null, not false, so `!isin(…)` alone would let the event through as valid. No reason means valid. Note what’s not here: no exceptions. A bad event is data, not a crash.

{{code 23/streaming/src/main/scala/stream/Pipeline.scala 49-65}}

The aggregation: valid events with a ten minute watermark, grouped into five minute windows by category and currency, counted and summed. The currency is not a detail. The events are in euros, dollars and pounds, and 10 euros plus 10 dollars is not 20 of anything. Either keep the currencies apart, as here, or convert them with the rate of the day and a written rounding rule. And the three queries: valid to Parquet partitioned by event date, quarantine to Parquet, `by_category` to Parquet in append mode. Each has a query name, used in monitoring, and its own checkpoint location. The trigger is a parameter: available now, or every five seconds.

{{code 23/streaming/src/main/scala/stream/Pipeline.scala 66-79}}

Monitoring. A `StreamingQueryListener` is called when a query starts, after every micro batch, and when it stops. On progress we print the query name, batch id, input rows, duration, the watermark, and for the aggregation, the number of rows held in state. In production, the same numbers go to a metrics system and alerts. The listener has one more trick, for testing: in crash mode, after N micro batches it halts the JVM, with no clean shutdown, like a machine losing power.

<p class="earlier">The progress lines below are from November 2026, when the program still grouped by category only. It now groups by category and currency, so the state holds about 3 times as many rows. The batches and the watermarks are the same.</p>

{{output 23-032}}

The first run, available now, over the 5,000 events on the topic. Each query ran three micro batches: 1,999, 1,999 and 1,002 rows. The first batch took 12 to 18 seconds: starting up and compiling; later ones two to six. The aggregation’s watermark moves with each batch: 9:53, 9:56, 9:58, always the latest event time minus ten minutes, and it holds 15 to 20 rows in state, one for each window and category. (With the currency, it is 36 to 60 rows.) Its last batch read zero rows: a batch run only to advance the watermark and finalize windows. Then all three stopped.

{{output 23-033}}

Verify reads the topic and the outputs. 5,000 on the topic; 4,885 valid, 115 quarantined: 5,000. Reconciled. No duplicate transaction ids. The quarantine by reason: 35 invalid amounts, 31 malformed, 28 missing accounts, 21 unknown currencies. And by category and currency: only one time window is closed, 9:50 to 9:55, with 11 groups and 41 transactions, the late events from before 10:00. (The program counts each group as a closed window. The table shows the first 6.) Every later window is still open in state, waiting for the watermark to pass its end. In append mode, results are final but delayed by the watermark: that’s the trade-off, in numbers.
