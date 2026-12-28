---
chapter: 25
lesson: 3
---

# Edge cases, properties and contracts

## The latest version, always the same one

{{code 25/claims-pipeline/src/main/scala/pipe/Transform.scala 34-53}}

The latest function: one row per claim. A window per `claim_id`, ordered by version descending, then `updated_at` descending, then source file descending; keep row number 1. Why three columns? Version alone isn’t a total order: two rows can have the same version. Then row number picks one of them, and which one depends on how Spark happened to partition the data that day. That was a real kind of bug, filed here as BUG-17: the same input, a different answer on a different run. And gold: claims and paid amount per member per month; only paid claims count toward paid.

{{spark 25/TestAFunction | Four small tests for one function. Remove `col("updated").desc` from the function and run them again. Does a test notice?}}

What if even these three columns are equal, and the amounts are different? Then there is no latest row, and any choice would be a guess. `flagConflicts` finds these rows before `latest` runs, and gives them the issue “conflicting copies”, so they go to quarantine and a person asks the sender. An exact copy is not a conflict: equal rows hold only one version of the truth. And a row that already broke a rule doesn’t count: the good copy next to it stays valid. The test for this is in a file of its own:

{{code 25/claims-pipeline/src/test/scala/pipe/ConflictSpec.scala 1-13}}

## A test with the name of a bug

{{code 25/claims-pipeline/src/test/scala/pipe/TransformSpec.scala 61-90}}

When a bug is fixed, it gets a test named after it, so it can never come back unnoticed. Two rows, same claim, same version: one submitted at eight, one approved at nine. The later one must win, whichever order they arrive in, and five times each, because a bug that depends on ordering might pass once by luck.

## Rows that cause trouble

| Row | What it tests | Expected |
|---|---|---|
| C001, versions 1 and 2 | two versions of one claim | version 2 in silver |
| C002 | the amount “1,250.50” | 1250.50 |
| C003 | “ m03 ”, “paid”: spaces, lower case | M03, PAID |
| C004, C005, C006 | negative amount, month 13, no member | quarantine |
| C007, C008, C009 | amount “n/a”, unknown status, date in the future | quarantine |
| C010 | amount 0.00, DENIED | valid |
| C011, twice | the same line twice | one row |
| day 2: C001 version 1 again | an old version arrives late | ignored |
| day 2: C013, twice | same version, two updates | the later one |

The integration tests read two small fixture files, written to contain one of each problem we’ve seen in real claim feeds. Two versions of a claim; an amount with a thousands separator; spaces and lower case. Six rows that must be quarantined: a negative amount, the thirteenth month, an empty member, an amount of n/a, an unknown status, a service date in the future.

A zero amount that must not be. An exact duplicate line. And on day 2: a late copy of an old version, which must not undo the newer one, and the BUG-17 tie. 19 rows in all. Every expected answer was worked out by hand before the tests ran.

## Rules for any input

{{code 25/claims-pipeline/src/test/scala/pipe/ContractSpec.scala 35-64}}

Examples test what we thought of. Property tests test what we didn’t. A generator makes 40 random claim rows: eight claim ids, so plenty of collisions, versions 1 to 3, random members, dates, amounts, statuses and times. The seed is fixed, so a failure can be reproduced exactly. And for 12 seeds, three properties that must always hold for latest.

One row per claim. Idempotent: applying latest to its own output changes nothing. And the version kept is always the highest one. Libraries such as `ScalaCheck` generate and shrink inputs for you; a seeded loop like this one shows the idea with nothing extra to install.

## What was agreed

{{code 25/claims-pipeline/src/test/scala/pipe/ContractSpec.scala 11-39}}

Contract tests. The claim file format is agreed with the producer, in a contract file, claims `v1.json`. This test reads every sample file the producer gave us, and checks its header against the contract, column by column. And on the output side: silver must have exactly the contracted schema, names and types, in order, because other teams read it. When a contract test fails, the fix is usually not in the code: it’s a conversation with the other team, and a new version of the contract.
