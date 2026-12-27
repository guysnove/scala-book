---
chapter: 30
lesson: 9
---

# Cost, and a case study

## Cost and capacity

### The whole bill

{{output 30-047}}

All cloud work for this book cost $14.88 until 7 December. Azure Databricks was $13.42, most of it the SQL warehouse, as Chapter 29 found. The virtual machines for every job cost 88 cents, and storage 42 cents. The limit that we had set was $100. Usage reaches the bill 8 to 24 hours late, so the last runs will add a little more.

### The bill, by day

{{output 30-048}}

5 December, the governance and deployment chapters with their many queries, cost $6.94. 6 December had cost $5 so far, for Chapters 29 and 30 together, with the warehouse now stopping after one idle minute instead of five.

### Four cores for everything

{{output 30-049}}

This is the limit from the first failure: four virtual CPUs in the region, for the whole subscription. Our job cluster uses four. So one cluster at a time, for CI, for the daily job, for everything. A real platform asks Azure for more quota before it’s needed, the same way it plans storage and money; here, the book simply runs one job at a time.

### What a day costs, and what more data would cost

|  | Today (measured) | At 10× the data (estimate) |
|---|---|---|
| daily run, cluster time | ≈ 5 min (2 start, 3 work) | ≈ 8–10 min, still one node |
| daily run, VM + DBUs | ≈ $0.04 | ≈ $0.07 |
| a month of daily runs | ≈ $1.20 | ≈ $2.10 |
| full reprocessing | ≈ 5.5 min, ≈ $0.04 | ≈ 30 min; more cores (quota) |
| the query warehouse | the largest cost so far | auto-stop 1 min; query less often |

A daily run is about five minutes of cluster time, two of them starting the cluster, about four cents. A month of daily runs: about $1.20. At ten times the data, an estimate from the stage metrics: still one node, about seven cents a run. Full reprocessing grows with history, so at scale it needs more cores, which means more quota first. And the biggest cost lever is still the query warehouse, not the pipeline.

## Case study: Change Healthcare, 2024

### Change Healthcare, February 2024

Our claims arrive through a clearinghouse. In the United States, a few clearinghouses carry most claims. On 21 February 2024 Change Healthcare, one of the largest, was hit by ransomware and shut its network down. Billing systems at doctors’ offices stopped; insurance claims stopped processing, across the country. Core claims and payment systems were down for about two months. It was later reported as the largest breach of health data in US history, affecting about 193 million people. The American Hospital Association put Change’s volume at about 15 billion health care transactions a year.

### What a platform can do, and what it can’t

| Lesson | In our platform |
|---|---|
| a single sender is a single point of failure | sources are configuration: a second clearinghouse is one entry |
| know at once that data stopped arriving | freshness and volume checks; ops_daily per day |
| catch-up means huge late batches | late-arriving claims land in the right month; a late-arrival alert (exercise B) |
| rebuild after an outage, and prove it | full reprocessing with before/after totals |
| protect what you hold | least privilege, masks, secrets in a vault (Chapters 27-28) |

No data platform could have prevented that attack: that’s security’s job, and the lesson of Chapter 27. But a platform decides how well a payer copes. One sender is a single point of failure; in ours, a second clearinghouse is one configuration entry, and the same checks apply to it. You need to know immediately that data has stopped: freshness and volume checks do that.

When senders catch up, weeks of claims arrive late at once: late arrivals must land in the right month, and a late arrival alert tells you it’s happening. After an outage you rebuild, and prove the rebuild. And you protect what you hold, with least privilege and secrets kept out of code. You built everything in the right column yourself, chapter by chapter.
