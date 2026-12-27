---
chapter: 26
lesson: 8
---

# Cloud performance and cost

## Where the time went: six real job runs

| Started (1 Dec) | Job | Cluster start | Task time | Total |
|---|---|---|---|---|
| 13:20 | dev | 623 s | 484 s | 18.6 min |
| 13:42 | dev | 112 s | 451 s | 9.6 min |
| 13:54 | bench | 112 s | 481 s | 9.9 min |
| 14:05 | bench | 112 s | 723 s | 13.9 min |
| 14:21 | prod | 112 s | 241 s | 6.1 min |
| 14:28 | dev | 111 s | 269 s | 6.2 min |

Performance in the cloud starts before your code runs. These are six real job runs, from the Jobs API’s own records. The first one waited 623 seconds for its cluster: more than 10 minutes. Azure had to find capacity for the machine; we had already seen that size sold out once. Every later run: about 112 seconds of cluster start. Then the work: four to eight minutes of tasks, most of it the probe and three days of pipeline; the benchmark runs are the long ones, with their deliberately slow variants.

So for a small daily job, cluster start can be a third of the run. Ways to reduce it: pools of pre-started machines, serverless jobs, or simply scheduling with enough slack. You pay for startup time too: the machine is billed from the moment it exists.

## Where the 30 seconds of a day go

| Phase | Day 1 | Day 2 | Day 3 | Day 3 re-run |
|---|---|---|---|---|
| bronze | 11.6 s | 4.6 s | 4.1 s | 3.9 s |
| merge | 11.2 s | 6.9 s | 7.8 s | 6.9 s |
| gold | 4.6 s | 3.4 s | 4.8 s | 3.0 s |
| quarantine | 4.5 s | 2.3 s | 2.2 s | 2.1 s |
| count | 4.8 s | 2.8 s | 4.2 s | 5.0 s |
| validate | 2.4 s | 1.0 s | 1.2 s | 1.1 s |
| total | 45.7 s | 28.3 s | 28.8 s | 25.8 s |

The numbers come from the last run in dev. `MERGE` into silver and the write to bronze take the most time. Day 1 is slowest, at 46 seconds: the first Spark work on a fresh cluster pays for warming up the JVM and the code. Validation is lazy: building it takes about a second, and the rules actually run during the count, three to seven seconds together for 300,000 rows. If this pipeline ever needs to be faster, the first place to look is the writes, not the rules: exactly what Chapters 21 and 22 taught us to measure.

## What it cost: an estimate from real run times

| Item | Usage | Rate (list) | Estimate |
|---|---|---|---|
| job clusters (6 runs) | 64 min | $0.226/h VM + ~1 DBU/h × $0.30 | $0.56 |
| test cluster + one stockout | about 10 min | same | ~$0.09 |
| SQL warehouse 2X-Small | about 10 sessions × ≤ 6 min | 4 DBU/h × $0.70 | ≤ $2.80 |
| storage, Azure SQL (free offer) | < 1 GB; one table | pennies; $0 | < $0.10 |
| total, Chapter 26 |  |  | ≈ $3 |

The cost is estimated from those real run times and from list prices. All six job runs together: about 64 minutes of one machine, roughly 50 cents. A test cluster, a few cents more. The SQL warehouse is the biggest item: it’s the most expensive per hour, and each session runs at least until its five minute auto-stop. At most about three dollars for every query in this chapter.

Storage and the free Azure SQL: pennies. About three dollars in total, of our 100 dollar cap. Note what this is: an estimate from list prices. Azure’s own cost report, which lags by up to a day, is the authority. Compare the two when your own report arrives. The lesson that matters more: a job cluster costs cents; forgetting an all-purpose cluster, or an always-on NAT gateway, costs dollars every day.

## Four habits that keep the cost low

<div class="cards"><div><h4>Price it before you create it</h4><p>List every resource, how it’s billed, and what idle costs. The NAT gateway was found by reading the workspace’s settings.</p></div><div><h4>Job clusters, not interactive ones</h4><p>Created per run, deleted after. Half the DBU rate of all-purpose compute, and nothing left running.</p></div><div><h4>Auto-stop everything that can idle</h4><p>SQL warehouse: 5 minutes. Azure SQL: pauses on the free offer. No cluster without auto-termination.</p></div><div><h4>One resource group, tagged</h4><p>Every resource tagged course and chapter; one group to review, cost and delete. Cost Management reads the tags.</p></div></div>

With these habits, the chapter cost a few dollars. The first one caught the NAT gateway. The second runs at about half the DBU price.
