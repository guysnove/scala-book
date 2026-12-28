---
chapter: 30
lesson: 7
---

# Test 9: a slow Spark operation

## The slow version

{{code 30/claims-platform/src/main/scala/platform/Perf.scala 29-31}}

This is how amount and date parsing is often written first: Scala functions wrapped as user defined functions, with a regular expression and a date parser built for every row. It works. Is it slow? Measure it.

## What the optimizer sees

{{output 30-040}}

With the UDF, Spark’s plan shows just `UDF(amount)`: a black box. The optimizer can’t look inside, reorder it, push it down, or generate code for it. With built-in expressions, the plan shows every step, `try_cast`, regular expression replace, trim, and Spark generates code for all of it.

## Five experiments, one change each

{{output 30-041}}

The data are 1.5 million rows, five days of claims, on one computer with 4 cores. Each pair runs the same work twice, changing one thing, and reports the second, warm run. The UDF: 2.1 seconds; built-in: 1.3. About 40% faster, just by using Spark’s own functions. The join: sort merge, two and a half seconds, with its slowest task over half a second; broadcast, 1.9, slowest task 70 milliseconds. Shuffle partitions: Spark’s default of 200 took 9.7 seconds; eight partitions, 2.1.

For a small job on one machine, 200 tiny tasks cost more than the work itself. That’s why our job clusters set eight. Skew: one member with 40% of the claims. With adaptive execution’s skew handling switched on, nothing improved, and the plan says why: no partition was big enough to split. So this experiment shows only that the repair did not start. To measure what skew costs, you would compare with the same amount of data, spread evenly. And caching: three questions about the same data took 5.7 seconds recomputing from the CSV, and under one second from the cache. The time to fill the cache is not in that second. Someone who asks only one question pays for the cache and gains nothing.

## What we changed, and why

| Finding | Change | Where |
|---|---|---|
| UDFs: opaque, slower | built-in expressions only | Transform (since Ch 25) |
| 200 shuffle partitions on 1 node | 8 partitions | the job cluster’s Spark conf |
| small dimension joined by shuffle | broadcast the plan table | Gold.paidByPlanMonth |
| the same input read 3 times | cache once, unpersist after | the pipeline’s validate step |
| skew: the repair did not start at this size | nothing; measure again at 10× | the capacity plan |

Built-in expressions only, which the pipeline has used since Chapter 25. Eight shuffle partitions on the one node job cluster. Broadcast the plan table. Cache the validated data the pipeline reads several times, and release it after. And for skew, nothing: we don’t add complexity to fix a problem that we have not seen. When the data grows, measure again.
