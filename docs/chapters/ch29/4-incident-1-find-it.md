---
chapter: 29
lesson: 4
---

# Incident 1: find it

## The plan of the first incident

The first incident is a realistic one. The system that sends us claims changes its format overnight. Day 4 arrives with every amount in cents, with no decimal point. `143830` means $1,438.30. We made that file on purpose, with the data generator, and loaded it for real into the dev catalog. This is dangerous, because every value is still a perfectly readable, non-negative number. None of our business rules rejects it. The job will be green.

## The load is green, the monitor is red

{{output 29-026}}

This is the daily run for day 4. The load took 111 seconds to start the cluster, 89 to run, and succeeded. 300,000 rows read, 1% quarantined, merged into silver. Without a monitor, that’s the end of the story, and nobody knows. But the monitor ran next, and failed the run, 21 seconds later.

## Why it failed

{{output 29-027}}

The error of the task says it in one line: one critical check failed for day 4. The mean amount: $124,871, where $1,250 was expected, plus or minus 25%.

## Every check of day 4

{{output 29-028}}

The table `ops.health` has the whole picture. Freshness is OK, reconciliation OK, quarantine rate a normal 1%, volume normal. Only the distribution is wrong: plus 9,889% against the three earlier days. This is why you check distributions, not just counts. And a duration warning, which is not what it seems. A later lesson explains it.

## From the alarm to the cause

- Contain: tell the data’s users the day’s numbers are wrong
- Compare the day with earlier days: what exactly is different?
- Look at the raw input: what did we actually receive?
- Measure the impact: which tables, how many rows?
- Ask 'why?' until you reach something you can fix

The runbook for a data quality alert starts with containment: tell the people who use the data that today’s numbers are wrong, before they make decisions with them. Then compare the bad day with good days, look at what we actually received, measure the impact, and keep asking why until you reach something you can fix. Every step is a query, because everything we need is in tables.

## Compare the days

{{output 29-030}}

The raw rows are in bronze. There is the same row count every day. But day 4’s mean raw amount is a hundred times larger. And the count of amounts with a decimal point: about 299,500 on normal days; on day 4, 1,139. Those few are the quoted amounts with a thousands separator, a format the sender didn’t change.

## Look at what arrived

{{output 29-031}}

On day 3, an amount looks like `2102.78`. On day 4, it looks like `143830`. Bronze keeps the input exactly as received, and that’s what makes this diagnosis possible.

## The damage in silver

{{output 29-032}}

Silver’s Delta history shows every change, who made it and when. Version 56 is the bad load, by the pipeline’s identity. Its metrics: 222,000 claims inserted with cents. And worse, 59,000 existing claims updated: their newer versions overwrote good amounts with bad ones. So the damage reaches back into older months.

## The damage in gold

{{output 29-033}}

Gold has the numbers that people report. Paid claims for November: 717 million dollars. For October, seven and a half billion. The next lesson shows the right values. If this had been production, these numbers would have been in front of finance the next morning.
