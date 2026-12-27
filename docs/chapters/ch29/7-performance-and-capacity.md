---
chapter: 29
lesson: 7
---

# Performance and capacity

## Did it become slower?

{{output 29-052}}

There was still a warning about the duration. Every daily load of day 4 or 5 took 52 to 56 seconds, while days two and three took 26 to 30. Is version 1.4 slower? Did something regress? Look at day 1: 49.6 seconds, in the same deployment run as days two and three. Same code, same data size. What is different about day 1?

## Where the extra time went

{{output 29-053}}

Compare day 3 and day 4, step by step. The bronze step: 4.4 seconds, against 13.7. It reads the CSV file and writes the day to Delta, the first real work on the cluster.

## Cold and warm runs

| Cold: the first work on a new cluster | Warm: later work on the same cluster |
|---|---|
| the JVM hasn’t compiled the hot code yet | compiled code, cached metadata |
| nothing cached: table metadata, file listings | days 2 and 3 of the 3-day job |
| every daily load (a new cluster each run) | ≈ half the time, for the same work |
| day 1 of the 3-day job | our baseline came from these |

The first work on a new cluster is slow. The Java virtual machine hasn’t yet compiled the code that runs most, and nothing is cached: table metadata, file listings. Every daily load starts a new cluster, so every daily load is cold, like day 1. Days two and three ran on a cluster that was already warm, and took about half the time. Our duration baseline came from those warm days. So the warning compared a cold run with warm runs. Not a regression in the code: an unfair comparison. Compare cold runs with cold runs. One of the exercises does that.

## How to notice a slower version

<div class="cards"><div><h4>Budgets in tests</h4><p>Assert the plan’s shape: no extra shuffle, no spill. Runs on every change.</p></div><div><h4>Metrics per run</h4><p>Compare stage metrics before and after a release, like with like.</p></div><div><h4>A threshold that alerts</h4><p>The duration check: a run 1.5× slower than its own kind’s median.</p></div></div>

## How busy was the machine?

{{output 29-056}}

One daily load: 54 stages, 122 tasks, 52.7 seconds of executor time. The cluster has four cores, and the load took 56 seconds, so the cores were busy about 23% of the time. Of that executor time, only 28 seconds was CPU: about half the time, tasks were waiting, mostly on storage. Garbage collection, three and a half seconds. The largest task needed 264 megabytes, and nothing spilled to disk. This machine is far bigger than this job needs.

## Where the time of a day goes

|  | Cluster start | Load | Monitor |
|---|---|---|---|
| day 4 (first load) | 111 s | 89 s | 20 s |
| day 4 (final reload) | 111 s | 93 s | 20 s |
| day 5, first attempt | 411 s | 46 s (failed) | - |
| day 5 (second repair) | 111 s | 106 s | 20 s |

You also pay for the time before the work starts: about 111 seconds to start the cluster, 90 for the load, 20 for the monitor. Once, the start took 411 seconds. For a short daily job, starting the cluster is about half of what we pay for, and the biggest source of delay.

## Other ways to set up a cluster

<div class="cards"><div><h4>Today: one fixed node</h4><p>The cluster policy allows one Standard_D4ds_v5, single node. Right for 300,000 rows a day.</p></div><div><h4>Autoscaling</h4><p>A job cluster with min and max workers: Databricks adds workers when tasks queue, removes idle ones.</p></div><div><h4>Pools</h4><p>Keep a few idle VMs ready, so clusters start in seconds. You pay for the idle VMs.</p></div><div><h4>Serverless jobs</h4><p>No cluster to start or size: compute is provided per task, billed per use.</p></div></div>

We did not measure these three options. For a small job that is the same every day, the fixed machine is enough.

## Will it still work with more data?

| Daily rows | Executor time | On 4 cores | What to plan |
|---|---|---|---|
| 300,000 (today, measured) | 53 s | ≈ 1 min | nothing: 23% busy |
| 3 million (10×) | ≈ 9 min | ≈ 2–3 min | still one node; watch the merge |
| 30 million (100×) | ≈ 90 min | ≈ 25 min | workers, or autoscaling; partitioned silver |
| silver itself | grows ≈ 220,000 claims a day |  | the merge scans more every day |

The table is an estimate. It takes the measured time and assumes that it grows with the number of rows. It is not a test. With ten times the data, about nine minutes of executor time, two to three minutes on four cores: still one node. With a hundred times the data, about 25 minutes on this node: time for workers, or autoscaling. And something the daily volume hides: silver grows by about 220,000 claims a day, so the merge has more to scan every day. That’s the next thing to measure, and Chapter 30’s performance work looks at it.
