---
chapter: 24
lesson: 3
---

# Exactly once

## Exactly once, and where it ends

| Part | What is guaranteed | Because |
|---|---|---|
| Kafka as a source | can be read again | the offsets are written before each batch |
| Spark’s state | exactly once | it is saved together with the batch |
| Delta and file sinks | exactly once | they remember the number of the batch |
| `foreachBatch` | **at least** once | your code may run twice for one batch |
| Kafka as a sink | **at least** once | a batch that runs again writes again |
| calls to other systems | at least once, at best | the receiver must recognize a copy |

Spark’s guarantee is end-to-end exactly once output when three things hold: a replayable source, like Kafka; state committed with each batch; and an idempotent sink. Delta and file sinks record which batch they wrote, and skip a replay. Everything else is at least once. `foreach` batch can run twice for the same batch after a failure. The Kafka sink can write a replayed batch again. And external calls, an email, an API, can’t be undone. There, exactly once becomes your design: idempotent writes and idempotency keys. You’ll see each of these happen in the next lesson.

{{sim redelivery}}

## A write that is safe to repeat

{{code 24/monitoring/src/main/scala/mon/Monitor.scala 60-86}}

The alert sink, a foreach batch function. First, one row per alert id: a transaction can match two card blocks, and a MERGE whose source holds the same key twice would insert both. A duplicated alert in a first run showed this. Then a Delta MERGE into the alerts table: insert when the alert id is not already there. Running it twice for the same batch changes nothing. It’s wrapped in the retry helper, because two queries merge into the same table. Then the notifier, our stand in for an external alerting service.

## A receiver that recognizes copies

{{code 24/monitoring/src/main/scala/mon/Rules.scala 55-73}}

The notifier writes to a local file; no real service is called. It fails on purpose: about one attempt in four is a simulated network error, and the sender retries with exponential backoff, 100, 200, 400 milliseconds. The receiving side checks the alert id, the idempotency key: an alert it already has is acknowledged and ignored. A well designed alerting API does exactly this, so senders can retry safely.
