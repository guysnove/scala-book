---
chapter: 29
lesson: 8
---

# What it costs

## The bill, by service

{{output 29-060}}

These are not estimates. They come from Azure, the same data as on the invoice. Azure Databricks cost $8.42, and storage 5 cents. Usage appears in the bill 8 to 24 hours after it happens, so the last runs are not in it yet.

## Which kind of compute cost the most?

{{output 29-061}}

Databricks bills in DBUs, Databricks units, at a price that depends on the kind of compute. Our pipeline’s job clusters: 1.17 DBUs, 35 cents. That’s 30 cents per DBU, the list price we’ve been using in estimates. Confirmed by the bill. And the surprise: the serverless SQL warehouse. It cost $7.51, which is 89% of the whole Databricks bill. Not the pipeline: the warehouse we use to query results.

## The bill, by day

{{output 29-062}}

5 December alone cost $6.94. That’s the day of Chapters 27 and 28, with their many governance and deployment queries. Each query wakes the warehouse; it then stays up until it’s been idle for its auto-stop time.

## Why asking cost more than calculating

| Serverless SQL warehouse | Job clusters |
|---|---|
| billed per second while running | start for a run, stop when it ends |
| including the idle minutes before auto-stop | a few minutes per run |
| auto-stop was 5 minutes | cheap DBU rate for jobs |
| many short queries = many idle tails | plus the VM (billed separately) |

A serverless warehouse is billed per second while it runs, including the idle minutes before it stops itself. Ours stopped after five idle minutes. A query that takes two seconds can cost five minutes, and we ran hundreds of short queries. Job clusters start for a run and stop when it ends, at a cheaper DBU rate. They also have a VM cost, which Azure bills separately, in the Databricks managed resource group.

## One setting, changed

{{output 29-064}}

The warehouse now stops after one idle minute instead of five. The first query after a pause waits a few seconds for it to start; every burst of queries costs up to four minutes less. Chapter 30’s bill will show the effect.

## The virtual machines are missing

{{output 29-065}}

The bill has no virtual machines yet. Their cost is in Databricks’ managed resource group, which our identity can’t read. An extra role, Cost Management Reader, repairs that; Chapter 30 shows the complete bill. Until then, we estimate the VM part from list prices: about 22 cents an hour for our node.

## What one day costs

| Part | Calculation | Cost |
|---|---|---|
| cluster time | ≈ 111 s start + 90 s load + 20 s monitor ≈ 3.7 min |  |
| VM (list price) | 3.7 min × $0.226 / hour | ≈ $0.014 |
| DBUs (price confirmed by the bill) | 3.7 min × 1 DBU/hour × $0.30 | ≈ $0.019 |
| one daily run |  | ≈ $0.03 |

One run needs about 3.7 minutes of a cluster. The virtual machine costs about 1.5 cents, and the DBUs about 2 cents. Together that is about 3 cents. Half of it is the cluster starting.

## Is anything still running?

{{output 29-067}}

The simplest cost check of all, and the first step of the cost runbook: is anything running that shouldn’t be? 25 clusters, all terminated. The warehouse is running because this query woke it; it will stop one minute after the last query.
