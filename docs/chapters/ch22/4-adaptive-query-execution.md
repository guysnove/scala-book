---
chapter: 22
lesson: 4
---

# Adaptive Query Execution

## The plan changes while it runs

{{diagram 22-025}}

Adaptive Query Execution (AQE) is on by default since Spark 3.2. The initial plan comes from estimates, which, as we’ve seen, can be far off. AQE runs the plan stage by stage. Each time a shuffle’s map stage finishes, it knows the real size of every shuffle partition. Then it re-optimizes what’s left. Three things it can do: coalesce many small shuffle partitions into fewer; split skewed partitions, as in Chapter 21; and switch a sort merge join to a broadcast hash join, when one side turned out small. It repeats until the plan is final.

## Fool the estimates

{{code 22/catalyst/src/main/scala/opt/Aqe.scala 8-27}}

A query designed to fool the estimates. The right side: claims with an amount over 2,019, grouped by member. Before running, Spark sees 230 megabytes of claims and an aggregation: too big to broadcast. In reality, very few claims pass that filter. We run it with AQE off, then on, and print the final plans.

{{output 22-027}}

AQE off: a `SortMergeJoin`, with both sides shuffled by `member_id`. 22 seconds. AQE on: the final plan is a `BroadcastHashJoin`. After the filtered side’s shuffle ran, AQE saw how small it really was, and broadcast it. The claims side, already shuffled, is read with AQEShuffleRead local: each task reads its map outputs locally, without fetching over the network. The later shuffles were coalesced. 12 seconds, and the same six rows. Seven jobs instead of two, because AQE runs each stage as its own job: more jobs isn’t a cost in itself.
