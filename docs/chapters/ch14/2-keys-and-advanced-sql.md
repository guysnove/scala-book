---
chapter: 14
lesson: 2
---

# Keys, and advanced SQL

## Primary, foreign and surrogate keys

### Check the keys

{{code 14/claims-warehouse/src/main/scala/dw/Keys.scala 4-34}}

`Keys.scala`. A primary key check: the number of rows, the number of distinct keys, and null keys. The rows and distinct keys must be equal, and the nulls zero. A foreign key check: a left anti join finds rows whose reference points nowhere. Orphans must be zero. Can the table enforce keys itself? We try to add a primary key constraint. Then surrogate keys: an IDENTITY column, generated always, numbers each new row. And a hash key, computed from the business key.

{{output 14-015}}

The source keeps its promises: 8,000 members, 300,000 claims, 901,000 lines, all unique, no nulls. And no orphans in any of the four relationships. But the table can’t enforce them: PRIMARY KEY is not supported on these Delta tables in open source Spark. Some platforms accept key constraints only as information for the optimizer, without enforcing them. Either way, the checks you just saw belong in the pipeline, on every run.

{{output 14-016}}

The identity column numbered the rows one to four. Note that it happily accepted a second row for member 1: an identity column makes a unique row key, not a unique business key. Preventing unwanted duplicates is, again, the pipeline’s job. A hash key, xxhash 64 of the `member_id`, gives the same number on every run and on every system, with no table needed to look it up. The trade-off: hashes can, very rarely, collide, and identity numbers are smaller and readable. Both are common.

## Advanced SQL

### More SQL: several groupings at once

{{code 14/claims-warehouse/src/main/scala/dw/AdvancedSql.scala 1-31}}

`AdvancedSql`. GROUPING SETS lists several groupings, computed in one pass: by network and status, by network alone, and the grand total, written as empty brackets. ROLLUP and CUBE are shorthands for common lists of grouping sets. Set operations combine query results: INTERSECT keeps rows in both, EXCEPT rows in the first but not the second, and UNION rows in either, without duplicates. Here: members who saw a cardiologist in both years, only in 2025, or in either. And percentiles: the median and the 90th percentile of the amount paid per claim, by specialty. Averages hide skew; percentiles don’t.

### Gaps and islands

| Month with a claim | Row number | Month − row number | Island |
|---|---|---|---|
| 3 | 1 | 2 | A |
| 4 | 2 | 2 | A |
| 5 | 3 | 2 | A |
| 8 | 4 | 4 | B |
| 9 | 5 | 4 | B |
| 12 | 6 | 6 | C |

The table has an example: the months in which one member had a claim. How long is their longest run of consecutive months? Number the rows in order: one to six. Subtract the row number from the month. Consecutive months go up by one, and so does the row number, so the difference stays the same. Group by that difference, and each group is one island: runs of three, two, and one month. The same trick finds streaks, outages, and continuous enrollment periods.

{{sqlbox empty | WITH months(m) AS (VALUES (3),(4),(5),(8),(9),(12)), ⏎ numbered AS ( ⏎   SELECT m, m - ROW_NUMBER() OVER (ORDER BY m) AS island ⏎   FROM months ⏎ ) ⏎ SELECT MIN(m) AS first_month, MAX(m) AS last_month, COUNT(*) AS months ⏎ FROM numbered ⏎ GROUP BY island ⏎ ORDER BY first_month;}}

{{code 14/claims-warehouse/src/main/scala/dw/AdvancedSql.scala 32-45}}

In SQL: distinct months as numbers, then month minus row number gives the island, then count the months in each island, and keep each member’s longest. And two correlated EXISTS conditions: members who changed plan and have claims both before and after the change. These members are needed again at the end, to test the history of the warehouse.

{{output 14-020}}

One query, three levels: each network and status, a subtotal per network, the null rows, and a grand total of 300,000 claims and 349 million paid. Denied and pending claims paid nothing. The set operations: 6,158 members saw a cardiologist in both years, 1,030 only in 2025, and 7,870 in either.

{{output 14-021}}

The median paid claim is around 1,170 in every specialty, and the 90th percentile around 2,350, about double. Our generator doesn’t make specialties differ in price, so these are nearly equal; in real claims data, this is where differences show up.

{{output 14-022}}

99 members had a claim in every one of the 22 months; 45 had a longest run of 21 and so on. And 1,634 members changed plan and have claims on both sides of the change. For them, which plan a claim belongs to depends on its date: exactly what type 2 dimensions are for; the next lessons explain them.
