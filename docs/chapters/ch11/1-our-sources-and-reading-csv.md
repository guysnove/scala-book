---
chapter: 11
lesson: 1
---

# Our sources, and reading CSV

## Our sources

### Two extra libraries

{{code 11/spark-io/build.sbt 1-20}}

The sbt project, `spark-io`, is set up like Chapter 10’s, with two extra dependencies. Spark Avro: Avro support is a separate Spark module. And H2: a small relational database, written in Java, with a JDBC driver. It stores a database in a single file, so we can practice JDBC without installing a database server. Everything we do with it works the same way with PostgreSQL, SQL Server or Azure SQL: only the connection URL and driver change.

### Make the sources

{{output 11-004}}

The `MakeSources` program creates the inputs. It’s in the project, so you can read exactly how each problem was planted: three order files, a customers file, a log file, and a products table in the H2 database, created with plain JDBC statements. It also writes a larger dataset, 3 million sales in Parquet, for the format and partitioning experiments.

{{output 11-005}}

The files. Three order CSVs, one per day. `customers.json`. `app.log`. The database file, `shop.mv.db`. And the sales data, 20 megabytes of Parquet.

### A CSV file with problems

{{output 11-006}}

An order file. A header line, then one order per line: id, date, customer, product, quantity, unit price, and packing. Notice the packing column is in quotes, because some values contain a comma: “Gift, wrapped”. Without the quotes, that comma would split the field in two. At the end of the file for day 1 are three problem lines. A quantity of abc. A line with only five fields. And a quantity of NA, which in this file means: not available. Day 2 has a date that doesn’t exist: 32 November. Every real source has lines like these.

{{output 11-007}}

The file has a thousand good orders, starting on line 2, and then the problem lines. When a source misbehaves, open the raw file. It’s the quickest way to understand what Spark is complaining about.

### JSON, one object per line

{{output 11-008}}

The customers file is JSON Lines: one complete JSON object per line. Each customer has a nested address object with a city and a postcode, a list of tags, and sometimes an email of null. And the last line is cut off in the middle: a broken record.

### A log file

{{output 11-009}}

And the application log: one line per event, with a timestamp, a level, a word, a user id, and a duration in milliseconds. No columns, no quotes: just text, which we’ll have to parse ourselves.

## CSV: schemas, nulls and malformed records

### Say what you expect

{{code 11/spark-io/src/main/scala/io/ReadCsv.scala 1-31}}

First comes the schema we expect, as a DDL string: a date for the order date, an integer quantity, and a decimal with two places for the unit price, because it’s money. Then two reads. One with `inferSchema`: let Spark guess the types from the data. And one with our schema, plus the `nullValue` option: the text NA in this file means null.

### What guessing does

{{output 11-011}}

Look at what Spark guessed. `order_date` is a string, not a date, because one line contains 32 November. `quantity` is a string, because of abc and NA. Only `unit_price` became a number, and as a double, not a decimal. One bad line in 3,000 changed the type of a whole column, silently. Downstream, sums on quantity would fail, or worse, sort as text. With our schema, every column has the type we chose.

And the five interesting orders, shown with truncate off. The gift wrapped order kept its comma, thanks to the quotes. In O1NULL, the quantity is null, because NA means null. In O1BAD1, it is null because “abc” isn’t a number. In O1BAD2, price and packing are null, because the line was too short. And in the bad line of day 2, the date became null.

### Three ways to treat a bad line

{{sim csvmodes}}

Spark’s CSV and JSON readers have three modes for lines that don’t fit the schema. PERMISSIVE, the default: keep the line, set the bad fields to null, and optionally keep the raw line in a special column, called the corrupt record column. DROPMALFORMED: silently drop the line. Use it rarely: data disappears without a trace. FAILFAST: stop the whole job at the first bad line. Right when the source should be perfect, and a bad line means something is badly wrong.

### The three modes in code

{{code 11/spark-io/src/main/scala/io/ReadCsv.scala 32-37}}

PERMISSIVE: we add a column called `_corrupt_record` to the schema, and name it in the options. Spark puts the raw text of any line that failed to parse into it. And we cache the result: Spark refuses to filter raw files on the corrupt column alone, and caching makes every column parsed once. DROPMALFORMED, counted twice: once directly, and once after caching. The output below shows why. And FAILFAST, inside a try, with collect. We print the root cause of the failure.

{{spark 11/BadLines | Five lines, and four of them have a problem. Compare what the two modes give you. Then add the mode `FAILFAST` to the last read, and see how the job stops.}}

{{output 11-014}}

PERMISSIVE: all 3,004 lines, three of them corrupt. And for each, the raw line, exactly as it was in the file: abc in the quantity, the short line, and the impossible date. That’s what you put in quarantine. Notice the NA line isn’t corrupt: a missing value is not a malformed line. DROPMALFORMED, a real surprise: count says 3,004. Nothing dropped! `count` needs no columns, so Spark didn’t parse the columns at all, and never noticed they were bad.

After cache, every column is parsed, and count says 3,001. Same data, same settings, different answers. One more reason to prefer PERMISSIVE with an explicit check. And FAILFAST: the job failed. The root cause: a `NumberFormatException` for the input string abc. Spark’s message names the mode and the offending record, and even suggests switching to PERMISSIVE.

{{ask 11-018}}

## Null values

### Null means unknown

{{code 11/spark-io/src/main/scala/io/NullValues.scala 1-27}}

Nulls deserve a closer look. The program makes four orders, some with a missing quantity, some with a missing city. Comparisons and arithmetic with nulls: greater than three, plus one, equals null, `isNull`, and the null safe equality operator. Aggregates over a column with nulls. Filling and dropping nulls. And how nulls are written to CSV.

{{output 11-016}}

Null means unknown, and anything combined with unknown is unknown. Is a missing quantity greater than 3? Null, not false. Missing plus one: null. And look at `city = null`: null in every row, even where the city is null. You can’t test for null with equals. Use is null, or the null safe equality operator, `<=>`, which treats two nulls as equal.

{{output 11-017}}

Aggregates skip nulls: `COUNT(*)` is 4, but the count of `quantity` is 2. The average is 3.5: the average of 5 and 2, not of four values. And a classic trap: “quantity greater than 3, or quantity at most 3” should be every row, but returns only two, because for null both sides are unknown.

`na.fill` replaces nulls with a value per column; `na.drop` removes rows with any null, or only those where all the listed columns are null. And when writing CSV, the `nullValue` option decides how nulls look in the file: here NA, the same convention our order files used. Make null markers an explicit part of every file contract.
