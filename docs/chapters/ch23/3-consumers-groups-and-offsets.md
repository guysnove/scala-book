---
chapter: 23
lesson: 3
---

# Consumers, groups and offsets

## Two consumers share the work

{{code 23/streaming/src/main/scala/stream/Consumers.scala 14-43}}

Consumers. Each consumer is configured with a group id, `fraud-checks`. Consumers sharing a group id share the topic’s partitions. `auto.offset.reset=earliest`: when the group has no committed offset, start at the beginning. And `enable.auto.commit=false`: we commit ourselves. After processing a poll’s records, `commitSync` stores the next offset to read for each partition, back in Kafka. If the consumer crashes before committing, those records are read again: at least once delivery. Two consumers run, each in its own thread, as they would in two processes, and stop at a thousand records between them.

{{output 23-015}}

Consumer 2 got partition 2; consumer 1 got partitions 0 and 1. The group coordinator, in the broker, assigned them: no partition is read by two members of the same group. 500 records each, and they stopped. If a member dies, its partitions are reassigned to the others: a rebalance.

## How far behind?

{{output 23-016}}

The group, described: committed offsets per partition. Partition 1 is at 500, and its log end at 4,624: a lag of 4,124. The log end is higher than our 5,000 because, by the time this ran, the project had produced more. Partition 0 isn’t listed: consumer 1 hadn’t read from it before the limit was reached, so the group has no commit there. Lag is the first metric to watch for any consumer: growing lag means it can’t keep up.
