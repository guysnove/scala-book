---
chapter: 24
lesson: 2
---

# Joins, and your own state

## Streaming joins

### Joins with a stream

| Join | What is remembered | What it needs | Here |
|---|---|---|---|
| stream with a table | nothing | a table that changes slowly | transactions + accounts |
| stream with stream (inner) | both sides, for a while | watermarks on both, and a time range | transactions + blocked cards |
| stream with stream (outer) | the same | the same; nulls come only after the watermark | |
| stream with stream, without a time limit | everything, forever | **never** in production | |

Streaming joins. A stream static join enriches each micro batch from a table that changes slowly: our accounts. No state; the static side is reread every batch, so updates to the accounts table show up without a restart. A stream-stream join must buffer both sides, because a match can arrive on either side later.

To bound that buffer, it needs watermarks on both streams and a time range in the condition: our transactions must fall within 30 minutes after the card’s block. Outer joins work the same way, emitting their unmatched rows only once the watermark proves no match can still come. And without a time bound, state grows forever.

{{code 24/monitoring/src/main/scala/mon/Monitor.scala 90-120}}

The transactions query: valid transactions left joined to accounts, a stream static join, plus a column saying whether the card was used abroad, written to a Delta table. The rules query groups valid transactions by account and calls `flatMapGroupsWithState`, with event time timeouts. The next section looks inside. And the blocked query: a stream-stream join between transactions and card blocks, on the account, with the transaction between the block time and 30 minutes later. Each match becomes an alert, with an id built from the transaction id.

## Arbitrary stateful processing

### Your own rules, with memory

{{sim burst}}

The rules are plain Scala: a function Spark calls for each account that has new transactions in a micro batch, with an iterator of those transactions and a `GroupState`: this account’s remembered state. First: if the state has timed out, after 30 minutes of event time with no activity, remove it and emit nothing. That’s how per key state stays bounded. The burst rule: count this transaction and those in the two seconds before it; five or more is a burst, at most one alert a minute. There is one more case: a late event. If four events came in the last batch, and the one that belongs before them arrives now, looking only backwards from it finds nothing. So the rule checks every two-second window that contains the new event, also the ones that end after it.

The spike rule: after five transactions, an amount over ten times the account’s running average in the same currency. Then update the state, and set the timeout: 30 minutes after the latest event, never earlier than the watermark. Alert ids are deterministic, the rule plus the transaction id, so the same alert produced twice can be recognized. That matters in the next lesson.

{{code 24/monitoring/src/main/scala/mon/Rules.scala 6-43}}
