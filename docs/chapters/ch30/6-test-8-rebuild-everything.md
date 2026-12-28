---
chapter: 30
lesson: 6
---

# Test 8: rebuild everything

## Build it again, next to the old one

{{code 30/claims-platform/src/main/scala/platform/Gold.scala 53-96}}

Why would you rebuild? Perhaps a business rule changed, or a bug damaged silver. The reprocessing job plays every day in bronze again, in order, through the same code that the daily job uses. But it does not touch the published tables. It writes to new tables next to them, with `_rebuild` at the end of their names. If the job fails halfway, the reports still work.

Then it compares each published table with its rebuilt copy, row by row, in both directions: which rows are only in the old one, and which are only in the new one? If there is any difference, the job fails, and it tells you where to look. Only when a rule changed on purpose, and a person has looked at the differences, do you run it with `--accept=changes`. Then the rebuilt tables are published.

A difference is not always a mistake. Suppose a source sent a corrected file for a day. The history table still has the old version of the claim, but bronze only has the corrected file. The rebuild then reports 1 row that exists only in the old table. You look at it, you see why, and you accept it.

The job rebuilds the claim tables. It uses the plan history as it is, and does not rebuild it.

## Why are equal totals not enough?

| Claim | Published | Rebuilt |
|---|---|---|
| A | 10.00 | 20.00 |
| B | 20.00 | 10.00 |
| rows, total | 2 rows, 30.00 | 2 rows, 30.00 |

Two rows on both sides, and a total of 30 on both sides. And still both claims are wrong. A comparison of whole rows finds two differences in each direction. The test `WholePlatformSpec` makes exactly this mistake on purpose, and checks that the job finds it and changes nothing.

Write this comparison yourself in the [practice of this chapter](practice.md).

## The run in the cloud

<p class="earlier">The output below is from the original run in December 2026. At that time, the job emptied the silver tables first, and compared only counts and totals. The version above was written later, and was tested on one computer, not again in Azure.</p>

{{output 30-037}}

The cluster needed about 2 minutes to start, and the work took 3.5 minutes.

## Before and after

{{output 30-038}}

Five days replayed. Silver: 1,234,410 claims, with the same total amount, to the cent. The history: 1,484,000 versions. The number of rows in quarantine, and the rows and totals of both gold tables, are the same too.

What does that prove? No row was lost, and the money adds up. It does not prove that every claim has the right amount, or that every payment belongs to the right plan. That is what the comparison of rows is for.

And notice the two gold totals: paid by member and paid by plan are the same $771 million. The two reports were built in different ways from the same data, so the join with the plans lost no paid amount.
