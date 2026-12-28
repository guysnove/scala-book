---
chapter: 29
lesson: 2
---

# Targets and checks

## Three short words: SLI, SLO, SLA

|  | What it is | Our example |
|---|---|---|
| SLI | an indicator: something you measure | % of rows quarantined on a day |
| SLO | an objective: the target for that measure | at most 2% (warning), 5% (critical) |
| SLA | an agreement: a promise with consequences | e.g. 'claims loaded by 7:00, or credits' (none here) |
| error budget | how much failure the SLO allows | 99% of days on time = about 3 late days a year |

You will hear these terms in every operations team. An SLI, a service level indicator, is something you measure: here, the percentage of a day’s rows that were quarantined. An SLO, an objective, is the target for that measure: at most 2%, and above 5% something is seriously wrong. An SLA is an agreement with a customer, with consequences when it’s missed, such as service credits.

We don’t have one in this book. And the error budget: no target is 100%. 99% of days on time allows about three late days a year. When the budget runs out, a team stops shipping features and fixes reliability. When there’s budget left, it can take more risk.

## Targets, written as code

{{code 29/claims-platform/src/main/scala/obs/Checks.scala 3-14}}

The targets are a Scala case class. Each field is one promise, with a comment that says why it has that value. Normally about 1% of rows break a rule, so 2% is worth a look, and 5% means something upstream changed. Volume within 30% of the recent median, the mean amount within 25%, and a run no slower than 1.5 times the recent median, and never over 15 minutes. Because it’s code, a change to an objective is reviewed, versioned and tested, like any other change.

## The checks are plain functions

{{code 29/claims-platform/src/main/scala/obs/Checks.scala 43-57}}

The checks are plain functions: measurements in, a result out. No Spark, no cluster. The quarantine rate: below the warning level it’s OK; above it, it’s a warning, or critical beyond 5%. And the drift checks, for volume and the mean amount, compare a day with the median of earlier days. Always earlier days only: a day must never be part of its own baseline, or a bad day would partly excuse itself. With no history yet, there’s nothing to compare, so the check passes and says so. One special case: if the median is zero, a percentage makes no sense. Going from nothing to something then counts as a change, and the check reports it.

## Test the checks

{{output 29-015}}

Because they’re pure functions, they’re easy to test. Each test is one sentence about the platform’s behavior. A normal day passes. A missing day fails freshness. Amounts sent in cents: the job would be green, but the mean amount check is not. That test was written before the incident in the next lesson. And the listener is tested too, on a local Spark session: every stage gets the right step’s name, and a performance budget catches an extra shuffle. A later lesson uses it.

## All tests, on every change

{{output 29-016}}

The full suite: 54 tests, including the governance policy from Chapter 27 and the observability code from this chapter. CI runs all of them on every change.
