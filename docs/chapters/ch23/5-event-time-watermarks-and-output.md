---
chapter: 23
lesson: 5
---

# Event time, watermarks and output

## Two kinds of time

| Event time | Processing time |
|---|---|
| when it happened: a field in the event | when Spark works on it |
| what the business asks about | only for watching the pipeline |
| events come late, and in the wrong order | always moves forward |
| needs watermarks | results change if the job is slow |

Event time is when something happened: a field in the event, here the transaction’s event time. Business questions are about event time: how much was spent between 10:00 and 10:05. But events arrive late and out of order: a terminal offline for a few minutes uploads its transactions afterwards. Processing time is when Spark sees the event. It’s simple, but results depend on how fast the job ran: replay yesterday’s data, and every event lands in today’s processing time window. Use processing time to monitor the pipeline; use event time for the data.

## Windows and watermarks

{{sim watermarkwin}}

A streaming aggregation over event time groups events into windows, here five minutes: 10:00 to 10:05, 10:05 to 10:10, and so on. Each window’s running count is state, kept between micro batches. When can a window be considered finished? Never, strictly: a late event might still arrive. A watermark makes it a rule: the latest event time seen, minus a delay, here ten minutes.

Events older than the watermark may be dropped; windows that end before it are final, and their state can be removed. Without a watermark, state grows forever: every window ever seen is kept in case another event arrives. The watermark is the trade-off between completeness, accepting later events, and resources, and latency of final results.

## Three output modes

{{code 23/streaming/src/main/scala/stream/Modes.scala 14-42}}

To see output modes precisely, we use a memory stream, a test source we feed by hand, so every batch is deterministic. The aggregation: a ten minute watermark, five minute windows, count and total per category. The same aggregation is started three times, in append, update and complete mode, each with `foreachBatch`, which records exactly what the mode emits for each micro batch.

{{spark 23/LateEvents | A small stream in memory, without Kafka. Events arrive one at a time, and a window is printed only when it is final. The last event, from 10:04, is too late, so its 100 is not counted.}}

{{output 23-027}}

Batch 1: events at 10:01 and 10:03. Append emits nothing: it only emits a window once it’s final. Update emits the window as it is now: two events, 30. Complete emits the whole result table. The watermark: 9:53, the latest event minus ten minutes. Batch 2: 10:07, and a late 10:02. Late, but within ten minutes of the latest event, so it counts: the 10:00 window now has three events. Update emits both windows that changed. Batch 3: 10:21. The watermark jumps to 10:11, so the 10:00 and 10:05 windows are final: append emits them now, once and for all.

Update emits only the window that changed, 10:20. Batch 4: a very late event, 10:04, 17 minutes behind. Its window is already final: append and update ignore it. But complete mode counted it: four events, 131. Complete mode keeps every window in state forever and never drops anything, so the watermark can’t clean up. That’s why complete mode is only for small results. Rule: append for final results to files and tables; update for dashboards that overwrite; complete for small summaries.
