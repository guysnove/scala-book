---
chapter: 22
lesson: 7
---

# Project: measure, improve, prove

## A slow report

The project starts with a slow pipeline: a 2026 cost report, paid claims by region, plan and category, with a count of high cost claims. It’s correct. It’s slow. The method, which is the real lesson: benchmark it properly, read its plan to find the bottlenecks, fix them, benchmark again, and verify the output row for row. In Chapter 21 we did this for partitions and skew; this time, for problems Catalyst can’t see.

{{code 22/catalyst/src/main/scala/opt/Pipeline.scala 10-40}}

Two user defined functions: “paid in 2026”, a filter on status and date; and “high cost”, a band on the amount. Both are perfectly expressible with built-in functions. The pipeline: AQE and broadcasts switched off. The claims converted to an RDD of case class objects, one column changed with `toUpperCase` in Scala, and back to a DataFrame. Joined to members and providers, then filtered with the UDF, and cached, though used only once. Aggregated with the high cost UDF, sorted globally for no reason, and written.

{{output 22-050}}

Its plan. At the bottom of the claims side: Scan obj. Not a `FileScan`: the data comes from our RDD of objects, so Catalyst can’t prune columns or push filters into the file. Every one of nine columns, including the wide notes, is read, turned into objects, and serialized back into rows. Catalyst did push the UDF filter below the joins, because it’s deterministic, but it can’t look inside it. Then two sort merge joins, each with two shuffles. The optimized version’s plan, for contrast: a `FileScan` of six columns with the status and date filters pushed into it, and a `BroadcastHashJoin`.

{{code 22/catalyst/src/main/scala/opt/Pipeline.scala 41-62}}

The optimized version. Read the Parquet files directly. Filter with plain column expressions, on status and a date range, which Catalyst pushes into the scan. Select only the four columns needed, with upper as a built-in. Join the two small dimensions, broadcast by default, AQE on. Aggregate with `when(…).otherwise(…)` instead of the high cost UDF. No cache, no sort.

{{output 22-052}}

The benchmark: one warm up run, then three measured runs each. Inefficient: 20.7, 28.7 and 32 seconds; median 28.7. Optimized: 3.9 to 5.5; median 4.6. 6.3 times faster on the median. Notice the spread: on a shared machine, single runs vary by 50%, which is exactly why we repeat and report the median. The median runs’ metrics: 157 megabytes shuffled, down to a tenth of a megabyte; garbage collection from 2.2 seconds to two tenths.

Rows read from the files: the same, 3,052,000, because the claims aren’t sorted by date, so no row groups could be skipped. And the verification: 108 rows each, none only in one, none only in the other. The same report, to the cent.

## Which repair helped most?

| Step (each one is added) | Median | Shuffle | Saved |
|---|---|---|---|
| all problems | 22.6 s | 157.5 MB | |
| a DataFrame instead of the RDD | 15.4 s | 147.0 MB | 7.2 s |
| built-in functions instead of UDFs | 11.7 s | 147.0 MB | 3.7 s |
| AQE and broadcast back on | 5.7 s | 0.1 MB | 6.0 s |
| no cache for something used once | 2.0 s | 0.1 MB | 3.7 s |
| no global sort | 1.8 s | 0.1 MB | 0.2 s: too small to be sure |

Which fix mattered? That’s independent exercise A: remove the problems one at a time, cumulatively, and benchmark each step. Its results, from a separate run. The RDD round trip cost seven seconds: every column read and turned into objects. The UDFs, nearly four more: with built-in expressions, the filter reached the scan. AQE and broadcasts back on: six seconds, the shuffles gone.

Dropping the unnecessary cache saved almost four seconds, more than many would guess: storing a big intermediate result in memory costs time and memory, and it was read once. The global sort: two tenths of a second, within noise, on 108 rows. And all six outputs were identical. Measuring each step tells you where the time really went, and which fixes weren’t worth arguing about.
