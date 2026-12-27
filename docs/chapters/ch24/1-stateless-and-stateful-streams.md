---
chapter: 24
lesson: 1
---

# Stateless and stateful streams

## Stateless vs. stateful

### With and without memory

| Stateless | Stateful |
|---|---|
| each event on its own: read, check, add information | needs the past: counts, windows, repeated events, joins |
| nothing is remembered | something is remembered for each key |
| easy to restart | saved in the checkpoint |
| can grow freely | needs a limit: watermarks and time limits |

Stateless processing looks at each event on its own: parse it, validate it, enrich it from a reference table. Nothing is remembered between micro batches, so a restart is trivial. Stateful processing needs the past: has this transaction id been seen before? How many transactions did this account make in the last two seconds? Has this card been blocked? Spark keeps that state per key, in a state store, checkpointed with every batch. The two rules of state: it must be recoverable, which checkpoints give you, and it must be bounded, which is your job, with watermarks and timeouts.

### The system you build

{{diagram 24-003}}

There are two Kafka topics: transactions, and card blocks. A quality query sees every message: malformed ones go to a dead letter topic, and per batch quality metrics to a Delta table. Valid transactions are deduplicated within a ten minute watermark, then enriched with account data, a stream static join, and stored in a Delta table, exactly once.

Two kinds of alerts. Rules keep state per account to spot bursts and spikes. And a stream-stream join finds transactions on a card within 30 minutes after it was blocked. Both feed one alerts table, written with an idempotent MERGE, and a notifier, with retries. A fifth query, which is not in the diagram, aggregates spend per country in five minute windows.

## Events, duplicates and deduplication

{{output 24-004}}

The Kafka broker is the same as in Chapter 23. There are three topics: transactions, card blocks, and a dead letter topic for messages that can’t be processed.

{{output 24-005}}

Reference data: 230 accounts in a Delta table, with a home country and a risk tier. And the alerts and quality tables are created empty, up front. In a first attempt, two queries created the alerts table at the same moment, and Delta rejected one of them with a protocol change conflict. Creating shared tables before the streams start is the simple fix.

### Events with planted problems

{{code 24/monitoring/src/main/scala/mon/Gen.scala 27-57}}

The generator plants what a real system has to survive. Half a percent poison messages: JSON cut off in the middle. 2% duplicates: the same message sent again a few seconds later, as an upstream retry would. Same transaction id, same content. And every thousand events, a card is blocked, published to the card blocks topic, and then three transactions arrive on that card over the next three minutes. Also planted: bursts of eight transactions in under a second, amount spikes, and 3% of events arriving two to eight minutes late. All synthetic: no real cards, no real people.

{{output 24-007}}

6,000 events, plus 18 on blocked cards, plus 137 duplicates, of which 29 malformed: 6,155 messages, and six card blocks.

### Forget the old ids

{{code 24/monitoring/src/main/scala/mon/Monitor.scala 27-57}}

Deduplication. Every query that needs valid transactions uses this definition: a ten minute watermark, then `dropDuplicatesWithinWatermark`, on the transaction id. The first copy passes; any copy that arrives while its id is still remembered is dropped. Once the watermark passes the event time plus ten minutes, the id is forgotten, so the state stays bounded. A plain `dropDuplicates` would keep every id forever; one of the exercises measures that. Below it is a retry helper, which the lesson on crashes needs.
