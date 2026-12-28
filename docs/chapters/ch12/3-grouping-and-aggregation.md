---
chapter: 12
lesson: 3
---

# Grouping and aggregation

## Group, subtotal, pivot

{{code 12/spark-transform/src/main/scala/claims/Aggregations.scala 1-31}}

The program works on all 906,000 rows of system A, after cleaning. Group by status, with seven aggregates at once: rows, distinct claims, total, average, minimum, maximum, and `count_if`, which counts rows matching a condition. `rollup` adds subtotal rows: per month and status, per month, and a grand total. `pivot` turns values into columns: one column per status. And `approx_count_distinct`: a fast estimate of distinct values.

{{output 12-021}}

There are 906,000 rows. By status: submitted has 456,000 rows but 450,000 distinct claims: 6,000 of those rows are the exact duplicates we planted. Adjudicated includes 3,093 negative amounts. Without `countDistinct`, duplicates would inflate every total silently. Grouped by month and status, then the rollup: the rows with status null are the month subtotal, 92,000 in January, and the row with both null is the grand total.

That null means all, not missing; the grouping function tells the two apart if your data has real nulls. The pivot: a column per status, a row per quarter. And `approx_count_distinct` estimated 3,458 members, against an exact count of 3,752. (The exact number here also counts “no member” as one; without it, there are 3,751. When you compare two methods, make sure that they treat null in the same way.) The estimate is cheap on huge data, but it is an estimate: use exact counts for anything that must reconcile.
