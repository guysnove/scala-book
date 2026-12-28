---
chapter: 1
lesson: 10
---

# Your first pipeline, step by step

## One week of sales, from raw files to a trusted report

Time to put everything together. We take Northwind’s week of raw sales files, and turn them into a revenue report the business can trust: bronze, silver and gold, with Scala, Spark and Delta Lake, on one computer.

This is a preview of where the book is going. You are not expected to understand every line of this code; by Chapter 17 you’ll write a pipeline like this yourself. For now, look at what each step does, and above all why. All the code is in [the book’s repository](https://github.com/guysnove/scala-book/tree/main/code/01), so you can run it yourself after Chapter 2, and the exercises of this chapter will guide you.

## The build file

{{code 01/retail-pipeline/build.sbt 1-16}}

Every sbt project has a build file, `build.sbt`. This one says which Scala version to use, 2.13.18, and which libraries the project needs: Spark SQL 4.2.1, and Delta Lake 4.4.1, the compatible pair we discussed. sbt downloads them automatically, the first time, with everything they depend on, about 150 files. The other lines give Spark enough memory, and some Java permissions that Spark needs on Java 21. Chapter 7 explains all of it.

## Making the data

{{code 01/retail-pipeline/src/main/scala/retail/GenerateData.scala 22-50}}

First we need data. Northwind is invented, so this program generates a realistic week of sales. Never use real customer data for learning or testing. Synthetic data like this is safe, and you control exactly what’s in it. It uses a random number generator with a fixed seed, 42, so every run produces exactly the same data. That makes results repeatable: your numbers will match the ones here.

And it breaks some records on purpose, the way real data breaks: about three in a thousand sales get a negative quantity, two in a thousand lose their store, one in a thousand gets an impossible time, 25:61, and two in a thousand are sent twice. Real data does all of this, and a pipeline must cope.

{{output 01-112}}

The program wrote 1,047,860 sales over seven days. It broke 6,250 of them on purpose, and then added the duplicates.

## Step 0: start Spark

{{code 01/retail-pipeline/src/main/scala/retail/RetailPipeline.scala 6-18}}

Now the pipeline program. The comments at the top describe the plan: landing, then bronze, silver and gold. The program starts by creating a Spark session: the entry point to Spark. It gives the application a name, and switches on Delta Lake. And `local[*]` says: run Spark inside this one program, using every processor core on this machine. On Databricks, this line goes, and the same code uses a whole cluster.

## Step 1, bronze: keep everything

{{code 01/retail-pipeline/src/main/scala/retail/RetailPipeline.scala 20-26}}

Read every CSV file in the landing folder, using the header line for column names. Every column is read as plain text: nothing can fail here, nothing is lost. Then add two metadata columns: `source_file`, the name of the file each row came from, and `ingested_at`, when it was loaded. Then save it, as a Delta table. Raw data, kept safe, and traceable.

## Step 2, silver: clean and check

{{code 01/retail-pipeline/src/main/scala/retail/RetailPipeline.scala 28-44}}

First, give each column its real type. `sold_at` becomes a timestamp, `quantity` a whole number, `unit_price` a decimal with two places, because money must never be stored as an approximate number. Then check the rules, and label each problem in a column called `problem`: an impossible date or time, a missing store, a quantity that isn’t positive, or a missing price.

Note the test `col("quantity").isNull || col("quantity") <= 0`. If the text is not a number at all, such as `two`, the conversion gives null, meaning no value. A comparison with null is neither true nor false, so `<= 0` alone would let that row through without a word. Always test for null separately.

Rows with no problem have an empty label. Then split. Rows with a problem go to a quarantine table: kept, not deleted, so someone can investigate. Good rows lose their duplicates: a sale sent twice counts once, based on its transaction id. And we add the amount, quantity times price.

## Step 3, gold: answer the question

{{code 01/retail-pipeline/src/main/scala/retail/RetailPipeline.scala 46-64}}

Join the clean sales with the stores, to find each sale’s region, and with the products. Group by day and region, add up the amounts and count the sales, and save that as the gold table: daily revenue by region. And finally, step 4, serve: print how many rows arrived, how many were clean, and how many were set aside, the reasons, and the revenue for the first day of the week, Monday 9 November.

## The first run fails

{{output 01-118}}

And it fails. Bronze worked: 20 seconds. Then an exception: a `SparkDateTimeException`, cannot parse timestamp. The text `2026-11-12 25:61` could not be parsed. Remember that impossible time we planted? Here it is. This is a really important lesson, so let’s slow down. Spark 4, by default, runs in what’s called ANSI mode, following the SQL standard: when it’s asked to convert text into a timestamp and the text is invalid, it stops the whole job, rather than silently inventing a value.

That’s a good default. A bad value never sneaks through unnoticed. But it means one broken record out of a million stops everything. And notice that Spark’s message even suggests the fix: use `try_to_timestamp`.

## How to read an error message

| Part of the message | In our error | What it tells you |
|---|---|---|
| Exception type | `SparkDateTimeException` | the kind of problem: dates and times |
| Error class | `CANNOT_PARSE_TIMESTAMP` | a stable name you can search for |
| The detail | `Text '2026-11-12 25:61' could not be parsed at index 10` | the exact bad value, and where in it |
| The suggestion | `Use try_to_timestamp to tolerate invalid input` | a possible fix: think before applying it |
| The stack trace (not shown) | `at retail.RetailPipeline$.main(RetailPipeline.scala:…)` | which line of your code was running |

Let’s use this error to practice reading error messages, because you’ll read thousands. Start with the exception type: `SparkDateTimeException`. Already you know it’s about dates or times. Then the error class, in capitals: `CANNOT_PARSE_TIMESTAMP`. It’s a stable name, the same in every version of Spark 4, so you can search for it in the documentation. Then the detail, the most useful part: the exact text that failed, 25:61, and the position, index ten, where the problem starts.

That’s where the time begins. Spark even suggests a fix. Think before applying a suggestion, though: `try_to_timestamp` alone would turn bad times into nulls and hide them. It’s only right because we also quarantine those nulls. And finally the stack trace, which is left out here: a list of the program’s positions, and somewhere in it, a line of your own code. Find that line first. Chapter 2 practices reading errors like this.

## The repair: convert, flag, quarantine

{{code 01/retail-pipeline/src/main/scala/retail/RetailPipeline.scala 31-39}}

The code in step 2 already contains the repair. `try_to_timestamp` converts the text if it can, and gives null if it can’t. `try_cast` does the same for the quantity and the price. The bad rows don’t crash the job anymore; and because our rules already say a null `sold_at` means impossible date or time, those rows land in quarantine, labeled. We didn’t hide the problem; we moved it to where someone can deal with it. This pattern, convert, flag, quarantine, is one you’ll use in every pipeline.

## The second run works

We run it again. sbt compiles the change, and the pipeline runs. Bronze, about 20 seconds. Silver, about 24. Gold, about seven. The whole run, including starting sbt and compiling, took 67 seconds on this two core machine. And there’s the report.

{{output 01-122}}

1,050,016 rows arrived, including the duplicates. 1,041,610 are clean, and 6,263 were set aside. The reasons: 3,074 with a quantity that isn’t positive, 2,101 with a missing store, and 1,088 with an impossible date or time. Those match what the generator planted, roughly three, two and one per thousand, plus the copies of broken rows that were sent twice.

Arrived, minus set aside, minus about 2000 duplicates, equals clean: the numbers add up, and that’s something you should always check. And the gold table: revenue for the ninth of November by region, now from clean, deduplicated data. And the whole thing runs in about a minute, and can be rerun every day, for a year, unchanged.

## Raw query or clean pipeline? 9 November

| Region | SQLite, on raw data | Spark pipeline, on clean data | Difference |
|---|---|---|---|
| London | £765,730.41 (36,504 sales) | £763,321.15 (36,381 sales) | -£2,409.26 |
| North | £758,693.36 (36,113 sales) | £756,574.54 (36,003 sales) | -£2,118.82 |
| South West | £766,659.49 (36,602 sales) | £763,848.35 (36,479 sales) | -£2,811.14 |
| Scotland | £383,232.90 (18,225 sales) | £381,782.73 (18,162 sales) | -£1,450.17 |
| Wales | £375,875.99 (18,063 sales) | £374,745.07 (18,012 sales) | -£1,130.92 |

Now compare with the SQLite query we ran earlier, on the same day’s raw data. London: £765,730 raw, against £763,321 clean. The raw number is about £2,400 too high. And it’s too high in every region, by between £1,000 and £3,000, about a third of 1%, because the raw query counted every duplicated sale twice, and included sales that never existed at an impossible time.

Here the ranking of regions happens not to change. But a third of a percent of a national retailer’s revenue is millions, a finance team reconciling against the bank would find the totals don’t match, and on another day, with a bigger glitch, the ranking would change. Both queries were correct code. Only one was based on trustworthy data. That difference is what data engineering is for.

## The same question in SQL, on Spark

{{code 01/retail-pipeline/src/main/scala/retail/SqlDemo.scala 7-29}}

One more thing before we look at the files. Spark doesn’t only speak Scala; it speaks SQL as well. This short program gives the silver table, and the stores file, names that SQL can use. And then asks almost exactly the same question we asked SQLite: revenue by region, for the ninth of November. Same SELECT, same JOIN, same GROUP BY. Only now it runs on Spark, on the clean data, and it could just as well run on a billion rows across a cluster. The SQL you learn in this book works in SQLite, in Spark, and in Databricks.

{{output 01-125}}

And the result: exactly the gold numbers, to the penny. London, £763,321.15, and so on. Two different routes, Scala code and SQL, give the same answer, because they read the same clean data. That agreement is itself a useful test.

## What’s in the lake now

{{output 01-126}}

What did the pipeline leave behind? A lake folder with four tables: bronze sales, silver sales, quarantine sales, and the gold daily revenue table. Each has a folder called `_delta_log`: that’s what makes them Delta tables, rather than plain files. And look at the sizes. 51 megabytes of CSV became 16 megabytes in bronze, even with two extra columns. Delta stores data in Parquet files, a compressed, column by column format, which is why it’s three times smaller. Chapter 11 explains how. Gold is 40 kilobytes: 35 rows, seven days times five regions.

## Inside a Delta table

{{output 01-127}}

Inside the silver table, the `_delta_log` folder holds a numbered JSON file, `00000000000000000000.json`. It is the record of the first write, the first transaction. Every later change adds the next number. That log is the table’s history, and how Delta provides transactions and time travel. Next to it is the data itself, in Parquet files. Chapter 13 opens these files up and reads them.

## Look inside the tables

{{code 01/retail-pipeline/src/main/scala/retail/Peek.scala 8-36}}

Let’s look inside the tables, with one more small program, `Peek`. It reads the bronze, silver and quarantine tables back, using Spark. It counts the transaction ids that arrived more than once in bronze, and it asks Delta Lake for the silver table’s history.

## Bronze: everything is text

{{output 01-129}}

First, the schemas: the columns and their types. In bronze, every original column is a string, text, exactly as it arrived, plus `source_file`, and `ingested_at`, the moment it was loaded. Nothing has been interpreted yet, so nothing could fail.

## Silver: real types

{{output 01-130}}

In silver, the same columns have their real types: `sold_at` is a timestamp, `quantity` an integer, `unit_price` a decimal with two places, and the new `amount` column is a decimal too. Spark worked out that quantity times a price with two decimal places needs a decimal with two places, and room for large values. No approximate numbers anywhere near the money.

## The quarantine, with its reasons

{{output 01-131}}

Here is one example of each problem in the quarantine table. A sale with an impossible date, one with no store, and one with a quantity of minus two. Each with its source file, so someone can go back to the shop’s system and ask what happened. But look closely at the first row: `sold_at` is NULL.

The original text, 25:61, is gone, because we replaced the column with its converted value. Someone investigating would want the original. That’s a real flaw in our pipeline, and a common one. Better: keep the raw text in quarantine. That improvement is one of this chapter’s exercises, and a habit for the rest of the book.

## Duplicates and history

{{output 01-132}}

2,156 transaction ids arrived twice in bronze. And our reconciliation earlier said arrived, minus set aside, minus clean, is 2,143. The difference, 13, is broken rows that were also sent twice: they went to quarantine, both copies. The numbers fully explain each other, and when they do, you can trust the result. And the silver table’s history: version 0, a write, 1,041,610 rows. Every future change to this table adds a version, with what was done and by whom. That’s your audit trail, and in Chapter 13 you’ll travel back in time with it.

## What we just built

{{diagram 01-133}}

Here’s what we built, with the real numbers. Landing: seven files, about a million rows. Bronze: every row, kept, traceable. Quarantine: 6,263 rows that broke the rules, each with its reason. Silver: just over a million typed, valid, unique sales. And gold: 35 rows a manager can read in ten seconds. Every major idea of this chapter is in this picture: files, types, databases and joins, ETL, the medallion layers, Delta Lake, and Spark’s parallel tasks.

## Safe to run again: idempotence

<div class="cards"><div><h4>The question</h4><p>The pipeline fails halfway, or someone runs it twice by mistake. Is the result still right?</p></div><div><h4>Our pipeline’s answer</h4><p>Each step overwrites its whole table from the step before, in one Delta transaction. Run it once or five times: the same tables, the same numbers.</p></div></div>

One more property of our pipeline, and an important professional idea. What happens if the pipeline fails halfway through, or someone runs it twice by mistake? Would we count the week’s sales twice? Our pipeline is designed so that the answer is no. Each step overwrites its whole table from the step before, and Delta makes each overwrite a single, all-or-nothing transaction.

Run it once or five times: the same tables, the same numbers. That property is called idempotence: doing it again changes nothing. It’s what lets you rerun a failed job at three in the morning without fear. In Chapter 18, with data that arrives every day, you’ll learn to keep this property while only processing what’s new.
