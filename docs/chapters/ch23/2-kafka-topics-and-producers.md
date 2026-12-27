---
chapter: 23
lesson: 2
---

# Kafka: topics and producers

## Apache Kafka architecture

### A log and its offsets

| Offset | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|
| record | read | read | read | ▲ group A reads this next | · | · | ▲ group B reads this next | ← producers add here |

Kafka’s core idea is the log. A topic partition is an append only sequence of records, each with a number: its offset. Producers only append, at the end. Records are never modified, and are kept for a retention period, a week by default in our broker, whether or not anyone has read them. Consumers don’t remove anything; they keep a position: the next offset to read. Each consumer group has its own position, committed back to Kafka. Group A can be behind, group B nearly caught up. Reading is cheap, replay is just moving the position back.

### Partitions and keys

{{sim kafkakey}}

A topic is split into partitions; ours has three. Partitions are the unit of parallelism and of ordering: Kafka guarantees order within a partition, not across them. The producer chooses the partition from the record’s key: a hash of the key, modulo the number of partitions. We key transactions by account, so all of one account’s events land on one partition, in order.

Without a key, records are spread across partitions. And a consumer group divides the partitions among its members: each partition is read by exactly one member. Three partitions allow at most three useful consumers in a group; a fourth would sit idle. Choose the partition count for the parallelism you’ll need.

### Kafka in one table

| Word | What it is | In our setup |
|---|---|---|
| broker | a server that stores partitions | 1 broker |
| controller (KRaft) | looks after the cluster; it replaced ZooKeeper | the same process |
| topic, partition | a stream with a name; a part of it, in order | `transactions`, 3 partitions |
| replication factor | copies of each partition | 1 here, 3 in production |
| `acks` | when a write counts as done | `all` |
| consumer group, offset | readers that share the work; their position | `fraud-checks` |
| retention | how long records are kept | 7 days |

Kafka’s architecture, in one table. Brokers store partitions and serve clients. A controller manages the cluster’s metadata; since Kafka 4, that’s KRaft, Kafka’s own consensus protocol, and `ZooKeeper` is gone. Ours is one process doing both, in combined mode: fine for learning, not for production. Topics and partitions. The replication factor: in production, each partition is copied to three brokers, so one can fail; ours is one. Producer acks: we wait for all in sync replicas, with idempotence, so retries can’t write duplicates. Consumer groups and their committed offsets, and retention, seven days here.

## Kafka hands-on: producers

### Start a broker

{{output 23-007}}

This is a real Kafka broker, version 4.4, on one computer. The start script formats its storage the first time, with a new cluster id, then starts one process that is both broker and KRaft controller. Its log says: transition from starting to started. It listens on localhost, port 9092.

{{output 23-008}}

Kafka’s own command line tools, through a small wrapper script. Create the topic transactions with three partitions and replication factor one, because there’s only one broker.

{{output 23-009}}

Describe it: three partitions, each with a leader, broker one, its replicas, and its in sync replicas, the ISR. With a replication factor of 3 on three brokers, each partition’s leader would be on a different broker, and the ISR would list the followers keeping up. A write with `acks=all` is acknowledged once every in sync replica has it.

{{code 23/streaming/src/main/scala/stream/Producer.scala 20-49}}

A producer in plain Scala, with the Kafka client library. The settings: `acks=all` means: wait until the write is durable on all in sync replicas. Idempotence on: the producer numbers its messages, so a retry after a network error can’t write a duplicate. And `linger.ms` of 5: wait briefly to send records in batches. Each record has a key, the account, and a value, the JSON event.

`send` is asynchronous: it returns a future, and the client batches records in the background. We wait for the first four, to print where they went, and for all of them at the end. The events are synthetic, with problems planted on purpose: bad amounts, missing accounts, unknown currencies, broken JSON, and 3% arriving five to ten minutes late.

{{output 23-011}}

5,000 events in under two seconds. The first four: account A0186 went to partition 2, offset 0; A0179 to partition 1; the next two to partition 2, offsets 1 and 2. The split: 1,540, 1,752, 1,708. Not equal: it depends on how the 200 account keys hash.

### Where does each partition end?

{{output 23-012}}

`get-offsets` shows the end of each partition: the next offset to be written. They match what we sent. Nothing has been read yet, and reading will change nothing here: offsets belong to the log, positions belong to consumers.

{{output 23-013}}

The console consumer, from the beginning, three messages, printing partition, offset and key: partition 0, offsets 0, 1 and 2. A quick way to look at what’s really on a topic, and the first thing to check when a pipeline sees nothing.
