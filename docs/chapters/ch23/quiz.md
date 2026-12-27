---
chapter: 23
---

# Quiz and summary for chapter 23

## What to remember

- A stream is data without an end. Use it when seconds matter.
- Kafka keeps events in a log. Reading doesn’t delete, and every group has its own position.
- The key decides the partition. Inside a partition, the order is safe.
- For Spark, a stream is a table that grows. The code is almost the same as for files.
- A watermark says how long Spark waits for late events.
- Append writes final results, update writes changes, complete writes everything.
- After a crash, the checkpoint tells Spark which batch to do again.
- Watch the lag, the time of each batch, and the size of the state.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Documentation (design, producers, consumers, KRaft, operations): <https://kafka.apache.org/documentation/>
- Quickstart: <https://kafka.apache.org/quickstart>
- Producer configs (acks, enable.idempotence, linger.ms): <https://kafka.apache.org/documentation/#producerconfigs>
- Consumer configs (group.id, auto.offset.reset, enable.auto.commit): <https://kafka.apache.org/documentation/#consumerconfigs>
- Programming guide: <https://spark.apache.org/docs/latest/streaming/index.html>
- Kafka integration: <https://spark.apache.org/docs/latest/streaming/structured-streaming-kafka-integration.html>
- Jay Kreps, "The Log: What every software engineer should know about real-time data's unifying abstraction", LinkedIn Engineering (16 December 2013): <https://engineering.linkedin.com/distributed-systems/log-what-every-software-engineer-should-know-about-real-time-datas-unifying>
