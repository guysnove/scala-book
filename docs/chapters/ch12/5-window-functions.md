---
chapter: 12
lesson: 5
---

# Window functions

## A window: look at the neighbors

{{sim window}}

A window specification says which rows belong together, and in what order. Partition by claim id: one window per claim. Order by version. Then a window function computes a value for each row, using the other rows in its window. `row_number` numbers them. `lag` reads the previous row, lead the next one. And any aggregate, like count, can run over the window. The difference from group by: group by collapses each claim into one row. A window keeps every row, and adds columns computed across its neighbors.

## Windows in code

{{code 12/spark-transform/src/main/scala/claims/Windows.scala 1-31}}

In code, `Window.partitionBy`, `.orderBy`: a window specification, stored in a value so we can reuse it. Then functions over it: row number; lag of the amount, and the change from the previous version; lead of the status; and count over a window with no order, which counts the whole partition. And row number, rank and dense rank, over scores with a tie, to see how they differ.

{{output 12-032}}

Each row now knows about its neighbors. For claim 1, the previous amount of version 2 is 96.69, a change of 2.50. For claim 5, the next status after ADJUDICATED is VOID. For claim 97, the change is -315.93: the negative amount stands out immediately. And claim 11: four rows, because version 1 arrived twice. Our window gave the identical copies row numbers 1 and 2, in an arbitrary order.

That’s why we remove exact duplicates before choosing the latest record. The ranking functions, with B and C tied at 85. `row_number` gives every row a different number: 2 and 3, in any order. `rank` gives ties the same rank and then skips: 2, 2, 4. `dense_rank` doesn’t skip: 2, 2, 3. For top N per group, choose based on what a tie should mean.

```text
+--------+-----+----------+----+----------+
|provider|score|row_number|rank|dense_rank|
+--------+-----+----------+----+----------+
|       A|   90|         1|   1|         1|
|       B|   85|         2|   2|         2|
|       C|   85|         3|   2|         2|
|       D|   70|         4|   4|         3|
+--------+-----+----------+----+----------+
```

## Running totals, and the latest record

{{code 12/spark-transform/src/main/scala/claims/Windows.scala 32-42}}

Cumulative aggregations use a frame: `rowsBetween` unbounded preceding and the current row, which gives a running total; and rows between two before and the current row, a moving average of three. And the pattern this chapter’s project depends on: the latest record per key. Partition by claim, order by version descending, then the update time descending to break ties; number the rows; keep row one.

{{output 12-034}}

For the claims of member 8 in date order: the running total grows row by row, and the moving average covers up to three rows. All these claims share the same service date, so we added the claim id to the ordering: without a unique ordering, the running total’s order between ties would be arbitrary.

And the latest record: one row per claim. Claim 1, version 2. Claim 5, version 3, VOID. Claim 11, version 3, PAID. But claim 97: version 2, with its negative amount. The latest record isn’t necessarily a valid one. In the project, we validate first, then choose the latest valid version.

{{spark 12/LatestVersion | `lag` looks one row back, and `row_number` finds the latest version. Add a version 3 for claim `C1`.}}

## Rows are not days

{{code 12/spark-transform/src/main/scala/claims/RollingWindows.scala 1-26}}

One more detail of windows matters. The program makes a daily total of new claims since March. To create gaps, it pretends that nothing happens on Sundays, and some dates have no claims at all. A range frame needs a number to measure distance, so we turn each date into a day number. Then two seven day windows: `rowsBetween(-6, 0)`, the last seven rows; and `rangeBetween(-6, 0)`, the last seven days.

{{output 12-036}}

Look at 9 March. The last seven rows contain six rows so far; the last seven days contain only five, because 4 and 8 March had no claims. By 17 March, the rows frame holds seven rows, reaching back ten days, to 7 March, across the gaps, while the days frame holds just four days of data. So the two sums differ by 1.6 million. For any "last N days" metric, use a range frame on a date or time, not a rows frame.
