---
chapter: 8
lesson: 6
---

# Results, and file formats

## Single machine vs. distributed: the results

### The measurements, honestly

| Run (6,000,000 rows, 268 MB) | Time | Notes |
|---|---|---|
| plain Scala, everything in memory | failed | `OutOfMemoryError` with 1.5 GB |
| plain Scala, line by line, one thread | about 2.5 s | very little memory; one core, one disk, one machine |
| Spark, `local[1]` | about 16.5 s | reading types, planning, starting tasks |
| Spark, `local[2]` | about 19.2 s | the computer was busy with other work too |

Let’s be honest about the numbers. Loading everything into memory failed. Streaming in plain Scala took about two and a half seconds. Spark took 16 to 19 seconds, and two slots didn’t help. Why? Spark has fixed costs: starting the session, planning, scheduling tasks, and parsing every value into typed columns. For a quarter of a gigabyte, those costs dominate.

And the computer used for this book has only two cores, which were also busy with other work while we measured, so the second slot had no free core to run on. On a two core laptop, plain Scala wins for this size of data. That’s the correct conclusion, and a lesson in itself.

### Where the lines cross

{{diagram 08-044}}

So when does Spark win? The single machine approach has no fixed cost, but its time grows with the data, on one machine, forever. 2.5 seconds for a quarter of a gigabyte is about ten seconds per gigabyte: so roughly three hours per terabyte, and about 12 days for a hundred terabytes. That’s arithmetic from our measurement, not a measurement. Spark has a fixed cost of seconds, but the rest divides across machines, and memory adds up across executors, so nothing has to fit on one machine.

With a hundred machines, the same hundred terabytes is a matter of hours, and if one machine dies, the job carries on. That’s the trade: overhead in exchange for scale and resilience. Rule of thumb: if it fits comfortably on one machine and finishes in time, don’t use Spark. When it doesn’t, Spark lets the same simple code run on as many machines as you need. In the Azure chapters, you’ll see the documented steps for running exactly this code on a real cluster.

## Storage formats

### Row by row, or column by column

{{sim layout}}

There is one more practical difference between small and big data: how it’s stored. CSV is text, one row after another. To sum one column, you must read and parse every byte of every row. Parquet, the standard format for analytics, stores data column by column, in binary, compressed. So summing the amount column means reading just that column. Parquet files also contain their schema and statistics, like the minimum and maximum of each chunk, which let Spark skip data it doesn’t need. Delta Lake, in Part 3, is built on Parquet files.

### Measure both

{{code 08/spark-fundamentals/src/main/scala/fundamentals/Formats.scala 1-31}}

`Formats.scala` reads our CSV and writes it as Parquet, in one line. It prints the total size of each. And times the same query, the sum of the amount column, from each format, twice.

{{output 08-047}}

The CSV is 268 megabytes; the same data as Parquet, 68: a quarter of the size. Summing one column from CSV took five to six seconds; from Parquet, two seconds the first time, and under one second the second time. Same answer to the penny. On a cluster reading terabytes, a format like this means four times less data on disk and over the network, before any other optimization.
