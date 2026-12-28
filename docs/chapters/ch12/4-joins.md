---
chapter: 12
lesson: 4
---

# Joins

## Six kinds of join

{{sim joins}}

The experiment has four claims and three members. Claim C3 points to member M9, who doesn’t exist, and claim C4 has no member. An inner join keeps only rows whose key is on both sides: two rows. A left join keeps every row of the left side, with nulls where nothing matched. The most common join in data engineering: enrich, without losing anything. A full join keeps every row from both sides: member M3, who has no claims, appears too.

Two joins that don’t add columns at all. A left semi join keeps the left rows that have a match: claims with a known member. It’s a filter: even if a member matched twice, the claim appears once. A left anti join keeps the left rows that have NO match: claims with an unknown or missing member. Anti joins are how you find orphans, gaps and records that still need processing.

## Joins in code

{{code 12/spark-transform/src/main/scala/claims/Joins.scala 3-32}}

The same tables in code, and a loop over six join types: inner, left, right, full, left semi and left anti. A trap: duplicate keys. If member M1 has two plans, a claim for M1 matches twice. Another trap: null keys. Does a null member match a null member? Then real data: system A’s claims, left joined to members, and to providers with a broadcast hint, because the providers table is tiny. An anti join to find claim versions with an unknown member, and a semi join to count members who have at least one claim.

{{spark 12/Joins | Four claims and three members, joined in five ways. Give member `M1` a second plan, and count the rows again.}}

{{output 12-025}}

The results match the experiment. Inner: two rows. Left: four, with nulls for member M9 and the missing member. Right: every member, with a null claim for member M3. Full: five rows.

## Two traps

{{output 12-026}}

Left semi: claims C1 and C2, with only the claim columns. Left anti: claims C3 and C4. The traps. One claim joined to two plans gave two rows: duplicate keys multiply rows, and totals double. Always check the key is unique on the side you’re joining to. And null keys never match, not even each other: zero rows.

The null safe operator, `<=>`, matches them: one row. On the real data: 906,000 rows after both left joins, exactly as many as we started with. So no claim matched twice. That does not prove that every key is unique: a member without claims could be there twice, and this count would not change. Test the table itself: group it by its key, and look for counts above 1. 86 claim versions have a member that doesn’t exist. And 3,750 of the 5,000 members have at least one claim in system A.

## Which plan was valid on that day?

{{code 12/spark-transform/src/main/scala/claims/Eligibility.scala 1-32}}

Claims data often needs an answer to this question: which plan was the member enrolled in on the day of service? The program makes invented enrollment periods, in which each member changes plan on 1 July. The join condition combines equality on the member with a range: the service date between the period’s start and end. A left join, so claims with no eligible plan are kept, with a null plan. And for comparison, the same range condition without the member equality, on just 20,000 claims.

{{output 12-028}}

Each claim got the plan in force on its service date: claim 1, in January, GOLD. Claim 13 has no member, so no plan. 456,000 claims before and after the join: no claim duplicated, because the periods don’t overlap. 35,000 have no plan on that date: the missing and unknown members. The plan: a `BroadcastHashJoin` on member id, with the date range as an extra condition checked on each match.

Fast: about two seconds. Without the equality, Spark had no key to hash on: a `BroadcastNestedLoopJoin`, comparing every claim with every period. 20,000 claims produced a hundred million rows, because every claim falls in the period of every one of 5,000 members. Always include the key equality; the range alone is a different, and enormous, question.

## How Spark carries out a join

| Strategy | When | Cost |
|---|---|---|
| Broadcast hash join | one side is small (under 10 MB by default) or has broadcast() | no shuffle of the big side |
| Shuffle hash join | medium sides; one fits in memory per partition | both sides shuffled |
| Sort-merge join | two large sides (the default for big joins) | both sides shuffled and sorted |
| Broadcast nested loop / cartesian | no equality condition (e.g. a range or <) | can be enormous: avoid |

How Spark executes a join depends on the sizes. A broadcast hash join copies a small table to every executor: no shuffle of the big side, as you saw in Chapter 9. You can force it with the broadcast function, as we did. For two large tables, a sort merge join: both sides shuffled by key and sorted. And joins without an equality condition, such as a date range, fall back to nested loops that compare every row with every row: avoid them on big data, or add an equality key.
