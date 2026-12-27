---
chapter: 23
lesson: 8
---

# Case study: why LinkedIn built a log

## LinkedIn, 2013

In 2013, Jay Kreps, one of the engineers who built Kafka, described LinkedIn’s move from one central database to dozens of specialized systems: search, the social graph, recommendations, Hadoop, the warehouse. Each needed data from the others, and the first answer was custom pipes between each pair: a number of pipelines that grows with the square of the number of systems. In his words, it would take an army of people to build, and would never be operable.

The answer was a single hub: an append only, ordered log that every system writes to and reads from, at its own pace. Adding a system meant one integration, not dozens. At the time of the article, LinkedIn wrote over 60 billion unique messages a day through Kafka, and stored over 75 terabytes per data center.

| Separate the two sides | Order where it matters | Own speed | A clear form |
|---|---|---|---|
| the terminal sends a payment, and doesn’t know who reads it | the key is the account, so its events stay in order | a slow reader catches up later | the form of an event is a contract |

The lessons map onto this chapter. Decouple producers from consumers. Order where it matters: Kafka orders within a partition, so we key by account. Let consumers go at their own pace: our Spark pipeline crashed, restarted, and caught up from its offsets, while the producer never noticed. And make producers responsible for clean, well defined events; Kreps describes the shift of that responsibility to the teams that publish. A schema is a contract, and our pipeline quarantines whatever breaks it, with the offset to find it again.
