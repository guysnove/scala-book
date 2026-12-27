---
chapter: 23
lesson: 1
---

# Streaming fundamentals

## Data that never ends

| Batch | Streaming |
|---|---|
| data with an end: the files of a day | data without an end: events keep coming |
| runs on a schedule | runs all the time |
| easy to understand and repeat | late, repeated and mixed-up events are normal |
| results after hours | results after seconds |

Streaming fundamentals. Batch processing works on bounded data: yesterday’s files, a table as of last night. It runs on a schedule, it’s easy to reason about, and easy to re-run. Its latency is the schedule: hours. Streaming works on unbounded data: events that keep arriving, forever. It runs continuously, and results are seconds old. The price: events arrive late, twice, and out of order, and the job must survive failures without stopping the world. Choose streaming when the value of the data decays quickly: fraud checks, monitoring, alerting, live dashboards. Much of the rest is still better served by batch.

## Events, and those who read them

{{diagram 23-003}}

Something happens, a card payment, and a producer publishes an event describing it: a fact, in the past tense, that never changes. The event goes to a log, a Kafka topic, not to a particular receiver. Any number of consumers read it independently: a fraud check that must answer in milliseconds, and a Spark pipeline building analytics, each at its own pace. Producers don’t know who consumes; consumers can be added without touching producers. That decoupling is the point. And because the log keeps the events, a new consumer can replay history, and a crashed one can catch up.
