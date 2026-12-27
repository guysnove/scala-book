---
chapter: 30
lesson: 6
---

# Test 8: rebuild everything

## Empty silver, and play every day again

{{code 30/claims-platform/src/main/scala/platform/Gold.scala 59-71}}

Why would you do that? Perhaps a business rule changed, or a bug corrupted silver. The reprocessing job empties silver and its history and quarantine, then replays every day in bronze, in order, through the same code the daily job uses. And it doesn’t just finish. It measures the totals before and after, and fails unless they’re identical. A rebuild you can’t verify is a rebuild you can’t trust.

## The run

{{output 30-037}}

The cluster needed about 2 minutes to start, and the work took 3.5 minutes.

## Before and after, to the cent

{{output 30-038}}

Five days replayed. Silver: 1,234,410 claims, and the total amount, identical to the cent. The history: 1,484,000 versions, identical. Quarantine, identical. Both gold tables, identical. And notice the two gold totals: paid by member and paid by plan are the same 771 million dollars. The point-in-time join lost no claim and counted none twice. That’s a reconciliation you get for free when two reports are built independently from the same data.
