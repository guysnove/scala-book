---
chapter: 16
lesson: 6
---

# Alerts, ownership and repair

## Alerts, monitoring and ownership

### Send a warning

{{code 16/data-quality/src/main/scala/dq/QualityPipeline.scala 21-51}}

The alert function. It appends the alert to a Delta table, `dq.alerts`, for history; and builds the message that would be posted to a team chat channel or a paging tool: severity, source, batch, and text. Here we write it to a file in `data/alerts`, so no external service is called. In production, the same JSON would be sent to a webhook, with its URL kept in a secret, as in Chapter 15.

{{output 16-031}}

Three alert files, one per batch: a warning, an error and a critical. The error message, as it would be posted: severity, source, batch, and a text that says what failed, by how much, and where the held rows are. A good alert answers the first questions before anyone has to ask them.

{{output 16-032}}

And the report, read from the tables the pipeline wrote. Batches: one published, one held at the quality gate, one rejected by the contract, with the counts of each. Check results by batch, grouped by dimension: batch 1 warned on four checks, batch 2 failed the same four. This is what a quality dashboard would show, per day.

{{output 16-033}}

Rule failure rates, batch 1 against batch 2, as percentages. Every rule got roughly ten times worse at once. A pattern like that, across every dimension, points to one cause upstream, a broken release perhaps, rather than many separate problems. Trends across batches tell you more than one batch alone.

### Two examples from the quarantine

| `claim_id` | Every rule that failed | Raw values, as they were sent |
|---|---|---|
| CL0202484 | member missing, code format, unknown code, status | no `member_id`, “dx res 1”, “PAYED” |
| CL0209835 | unknown provider, code format, unknown code, status | “P9999”, “dx res 1”, “PAYED” |
| CL0213969 | member missing, code format, unknown code, service in the future | no `member_id`, “dx res 1”, service 2026-12-02 |

The report also shows quarantine examples: the rows with the most reasons, four errors each. The first has no `member_id`, a code in the wrong format, and status PAYED. The second, an unknown provider as well. The third, a service date in December. Every reason, and the original text exactly as sent: everything a producer needs to find and fix the row.

{{output 16-035}}

And the alert history: warning, error, critical. All of it is in Delta tables, so it can be queried, charted, and kept as evidence of what was checked, and when.

### Who is told, and how fast?

| Level | When | Who |
|---|---|---|
| CRITICAL | the contract is broken, nothing was loaded | wake up the engineer on duty; contact the owner |
| ERROR | the gate held the batch | the team channel and a ticket |
| WARNING | published, but a check warned | the team channel; look at the trend every day |
| only numbers | every batch, every rule | dashboards |

Alert severity decides who is told, and how quickly. Critical: a broken contract. Nothing was loaded, so page whoever is on call, and contact the producer’s owner, who is named in the contract. Error: a batch held. A message to the team channel and a ticket, to investigate within the service level. Warning: published, but something drifted; review it. And below alerts, metrics for every batch, for dashboards and trends. If everything pages someone, nothing does: keep the loud alerts rare and meaningful.

### Who owns the quality?

| The producer | The platform team | The users |
|---|---|---|
| owns the contract and corrects mistakes at the source | runs the checks, the gate and the warnings | say what they need: fields, limits, how fresh |
| announces changes before the release | keeps the quarantine, the numbers and the history | agree to changes of the contract, and report problems |

And who owns data quality? Everyone, which in practice means you need to write it down. The producer owns the contract and the data’s correctness at the source: the real fix for bad data is upstream. The data engineering team runs validation, gates and alerts, keeps the evidence, and re-runs once the data is fixed. And consumers say what they need, and agree to contract changes. In a healthcare organization, a data steward or governance team often coordinates this; we’ll meet governance in a later chapter.

## After validation: repair, release, prevent

### What to do with a bad record

| Choice | When it is right | Risk |
|---|---|---|
| reject the whole batch | the shape is wrong | everything waits, even the good rows |
| quarantine the row | the normal case for an error | rows wait until somebody acts |
| repair it with an agreed rule | a known, clear mistake (PAYED → PAID) | guessing; write every repair down |
| keep it, with a mark | a warning: strange, but not wrong | users must look at the mark |
| use a default value | rarely: a documented “unknown” member | the problem hides in the totals |

What happens to invalid records after validation? There are several options, and each has its place. Reject the whole batch when its shape is wrong. Quarantine a row when it fails an error rule: our default. Repair it with a rule, but only for known, unambiguous mistakes, and only rules agreed with the producer and written down. PAYED clearly means PAID. A missing member can’t be repaired by guessing. Keep it with a flag, for warnings. And a default value, like an unknown member, used rarely and documented, because it quietly mixes bad data into totals.

### Repair what is agreed

{{code 16/data-quality/src/main/scala/dq/Remediation.scala 25-55}}

`Remediation.repair` reads batch 2’s quarantined rows, from the raw JSON text we kept, and applies two corrections agreed with the producer: PAYED becomes PAID, and a code like `dx res 1` becomes `DX-RES-01`. Nothing else is changed or guessed. Then the same Validator checks the repaired rows against the same contract.

{{output 16-040}}

2,483 quarantined rows. After the corrections, 754 pass every rule. 1,729 still fail, and the reasons show why: codes that don’t exist, future service dates, unknown providers, missing members, overpayments. No rule can fix those honestly; they go back to the producer.

### Release a batch that was held

{{code 16/data-quality/src/main/scala/dq/Remediation.scala 56-63}}

Release: after a person has reviewed a held batch and accepted it, its valid rows are published with a MERGE on the `claim_id`, inserting only claims not already in silver. That makes the release idempotent: running it twice can’t duplicate anything. And the batch log gets a released row, so the history shows who decided what. And constraints: a Delta table with a CHECK constraint, paid no more than allowed, as in Chapter 13. We write batch 1’s payments to it, including the bad ones.

{{output 16-042}}

The release ran twice. The first time: 17,568 rows inserted, so silver now holds 37,303, both batches. The second time: zero inserted, same total. Safe to repeat.

### A rule in the table itself

{{output 16-043}}

20,032 rows, 28 of which pay more than allowed. The write failed: the constraint was violated, and the error even shows the offending values. And the table has zero rows: the whole write was rejected, not just the bad rows. Then, writing only the rows that pass, 20,004. So a constraint and a validation framework do different jobs. The constraint is a last line of defense on the table itself: whoever writes, the rule holds. The framework comes first: it measures, explains, quarantines row by row, and lets good data through. Use both.
