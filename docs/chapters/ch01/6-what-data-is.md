---
chapter: 1
lesson: 6
---

# What data is

## What is data?

<p class="key">Data is recorded facts. On a computer, it’s bytes, plus an agreement about what they mean.</p>

Now the second half of the book’s title: data. Data is recorded facts. A sale happened, at this time, in this store, for this amount. A sensor read 19 degrees. A customer clicked a button. A hospital submitted an insurance claim. On a computer, as we saw, data is bytes, plus an agreement about what they mean.

And data on its own is worth nothing. It becomes valuable when it’s correct, when people understand what it means, and when it’s available to the people who need it, at the time they need it. Those three words, correct, understood, available, are a pretty good summary of a data engineer’s job.

## A very short history of data processing

| When | What changed | Still with us as… |
|---|---|---|
| 1970 | Edgar Codd proposes the relational model | every SQL database |
| 1980s–90s | data warehouses: separate databases for analysis | OLAP, star schemas (Chapter 14) |
| 2004–2006 | Google’s MapReduce paper; Hadoop: cheap clusters of ordinary machines | data lakes, distributed storage |
| 2009–2014 | Spark at UC Berkeley; it becomes a top-level Apache project | the engine of this book |
| 2019–today | Delta Lake becomes open source; the lakehouse; managed cloud platforms | Databricks, Azure (Part 5) |

A little history helps all these names make sense. In 1970 Edgar Codd at IBM proposed the relational model: data in tables, queried with a declarative language. That idea became SQL, and it’s everywhere today. In the 19 eighties and nineties, companies built data warehouses: separate databases just for analysis, so that big reports didn’t slow down the systems running the business. In the two thousands, data outgrew single machines.

Google described MapReduce, a way to process data across thousands of cheap computers, and the open-source project Hadoop made it available to everyone. Data lakes were born. In 2009 Spark started at Berkeley, as a faster, friendlier successor, and became a top level Apache project in 2014. And since around 2019 Delta Lake and the lakehouse brought warehouse reliability to lake storage, mostly running in the cloud. Every layer is still in use; each new one built on the last.

## From bytes to datasets

| Level | Example from Northwind | Also called |
|---|---|---|
| A value | `4` | a field, a cell |
| A record | `T1000003,2026-11-09T15:36:03,S07,P039,C04823,4,12.63` | a row, a line, an event |
| A dataset | every sale of 9 November: 146,226 records | a table, a file, a DataFrame |
| Metadata | column names and types, where the file came from, when it arrived | data about data |

Some vocabulary. A single value: the number four. On its own, meaningless. A record groups values about one thing: this sale, with its id, time, store, product, customer, quantity and price. Now the four means something: four items were bought. A dataset is many records of the same kind: every sale of the ninth of November. And metadata is data about data: the names and types of the columns, which file a record came from, when it arrived. Metadata sounds boring, and it’s essential: without it, you can’t trust or trace anything. Our pipeline will add metadata to every record it loads.

## Where data comes from

| Source | Example at Northwind | Typical shape and timing |
|---|---|---|
| Operational databases | the stock system’s tables | structured; copied nightly or as changes happen |
| Files | daily sales exports from the tills | CSV, JSON, Excel; often late, sometimes twice |
| APIs (web services) | online orders from the website platform | JSON on request; limits on how fast you can ask |
| Event streams | card payments, website clicks | small JSON or Avro messages, continuously |
| Logs and documents | app logs, customer reviews, receipts | semi- or unstructured; large volumes |

Where does a company’s data actually come from? Usually five kinds of source. Operational databases: the systems that run the business, like Northwind’s stock system. Data engineers copy from them, nightly, or continuously as changes happen. Files: exports dropped into a folder or storage account, like our daily sales CSVs. Convenient, but files arrive late, arrive twice, or change format without warning. APIs, or web services: you ask a system over the internet, and it answers, usually in JSON.

Online orders from a web shop platform, for example. They often limit how fast you can ask. Event streams: a continuous flow of small messages, like card payments or clicks. And logs and documents: application logs, reviews, scanned receipts. A real data platform combines several of these. Each has its own way of failing, and part of the job is knowing them.

## Shape 1: structured data

{{code 01/data-samples/sales_sample.csv 1-6}}

Data comes in three broad shapes. The first is structured: every record has the same fields, in the same order, like a table. This is the start of one of Northwind’s sales files, in a format called CSV, comma-separated values. It is plain text, with one record per line. Line 1 is the header: the names of the columns, such as `transaction_id`, `sold_at` and `store_id`. Every other line is one sale, with its values separated by commas, in the same order.

Structured data is the easiest to process, and most business data, such as sales, payments and claims, looks like this. Notice what CSV doesn’t say, though: that quantity is a whole number, or that `sold_at` is a time. CSV is just text. Someone has to know, and check.

## CSV looks simple. It isn’t.

| Trap | Example | What goes wrong |
|---|---|---|
| A comma inside a value | `"Bakewell Tart, large",2,4.50` | a simple split finds 4 columns, not 3 |
| Different date formats | `09/11/2026`: 9 November or 11 September? | silently wrong dates |
| Text encoding | Café is saved in one encoding and read in another | garbled names, such as CafÃ© |
| Columns change | next month, a new column appears in the middle | every column after it shifts |
| Empty or missing | `,,` or `,"",` or `,NULL,` | is it empty text, unknown, or the word NULL? |

CSV is the most common file format in data engineering, and it looks simple. It isn’t. Five traps to know about from day one. A comma inside a value: a product called “Bakewell Tart, large”. Proper CSV wraps it in quotes; a naive program that just splits on commas finds one column too many. Date formats: is 09/11 the ninth of November, or the eleventh of September? It depends on the country of whoever wrote it. That’s why our files use the international format, year, month, day.

Text encoding: the same letters can be stored as different bytes. Read a file with the wrong encoding and café becomes nonsense. Today, use UTF-8 everywhere. Columns that change: a supplier adds a column in the middle, and every column after it shifts by one, silently. This is called schema drift. And empty versus missing: two commas, empty quotes, or the word null, may all mean different things. Spark’s CSV reader handles most of these, if you configure it; Chapter 11 shows how.

## Shape 2: semi-structured data

{{code 01/data-samples/online_order.json 1-11}}

The second shape is semi-structured. This is an online order in JSON, JavaScript Object Notation, a format used by almost every web service. It has names and values, in curly brackets. Unlike a CSV row, JSON can nest: the customer is a small record inside the order, and `items` is a list, with as many entries as needed. Fields can be missing or empty, like the voucher here, and one item has a gift wrap field that the other doesn’t have.

That flexibility is convenient for the systems that produce it. It means work for the data engineer, who must turn it into something like a table. Chapter 12 shows how Spark does this.

## Shape 3: unstructured data

{{code 01/data-samples/customer_review.txt 1-3}}

The third shape is unstructured: data with no predefined fields at all. A customer review is free text. A person understands at once that the bakery was empty at seven, and that self-checkout 3 kept freezing. A program can’t, at least not without extra work, such as language models or text analysis.

Images, audio and video are unstructured too. To a computer, a photo of a receipt is just pixel colors, about 32 kilobytes of them. Extracting the total from it needs image recognition. Data engineers often store unstructured data and keep its metadata organized, but most of the work in this book is on structured and semi-structured data.

## Three shapes of data

| Shape | Looks like | Examples | Easy to query? |
|---|---|---|---|
| Structured | fixed columns, one row per record | CSV exports, database tables, Parquet files | yes |
| Semi-structured | named fields, nesting, flexible | JSON from APls, XML, Avro, log lines | after flattening |
| Unstructured | no fields at all | documents, emails, images, audio, video | needs extra processing |

To summarize. Structured data has fixed columns and one row per record: CSV exports, database tables, and a format called Parquet that you’ll meet in Chapter 11. It’s straightforward to query. Semi-structured data has named fields that can nest and vary: JSON from web services, XML, log lines. It becomes queryable once flattened. Unstructured data has no fields: documents, emails, images, audio. Most companies have all three, and a data platform must store all three sensibly.

## Data types: what kind of value is it?

| Type | Holds | Northwind example | Watch out for |
|---|---|---|---|
| Integer | whole numbers | quantity: 4 | “A” as text isn’t the number 4 |
| Decimal | exact numbers with fixed places | unit_price: 12.63 | never use approximate types for money |
| String (text) | characters | store_id: SO7 | spaces, capitals, empty strings |
| Boolean | true or false | is_loyalty_member | three states once null is allowed |
| Date / timestamp | a day / a moment in time | sold_at: 2026-11-09T15:36:03 | time zones; impossible times like 25:61 |

Every value has a type: what kind of value it is. The type decides what you can do with it. You can multiply two numbers, but not two names. Integers are whole numbers: a quantity of four. Watch out: in a CSV file, four is just the character four, text. It only becomes a number when a program converts it, and the conversion can fail. Decimals are exact numbers with a fixed number of places: a price of £12.63.

For money, always use an exact decimal type. The next section shows why. Strings are text: a store id like S07. Watch for invisible differences: a trailing space, capital letters, or an empty string, which looks like nothing but isn’t quite nothing. Booleans are true or false: is this customer a loyalty member? And dates and timestamps: a day, or an exact moment. These cause more bugs than anything else in data engineering: time zones, daylight saving, different formats, and impossible values, like the time 25:61, which you’ll meet in our pipeline.

## Why money needs exact types

{{code 01/hello/src/main/scala/Money.scala 1-13}}

This small Scala program shows why money needs exact types. Line 4 adds 0.1 and 0.2, using the type `Double`, the usual type for numbers with a decimal point. Line 6 asks if the result equals 0.3. Then the program adds ten pence a million times, as if recording a million sales of 10p: first with `Double`, and then with `BigDecimal`, an exact decimal type. Try to guess the results before you run it.

{{output 01-055}}

With `Double`, 0.1 plus 0.2 is 0.3, followed by many zeros and a 4. Equal to 0.3? False. Why? A Double stores numbers in binary, base two, and just as one third can’t be written exactly in decimal, one tenth can’t be written exactly in binary. Each tiny error is harmless alone; added up a million times, the Double total is no longer exactly £100,000. The `BigDecimal` total is exactly £100,000.00. An accountant reconciling to the penny would find the first one wrong. That’s why our pipeline stores prices as decimal, with two places.

{{ask 01-056}}

## Null: when a value is missing

<p class="key">Null means “no value here”. It is not zero, and it is not an empty string.</p>

One more idea about values: null. Null means there is no value here. Not zero; not an empty string; nothing at all. In Northwind’s data, about 40% of sales have no customer id, because the shopper didn’t use a loyalty card. That’s a perfectly normal null. But a sale with no store is a problem: we can’t say which region earned that money.

So for every column, a data engineer decides what null means: reject the row, fill in a default, or keep it as unknown. Those decisions are business rules, and you’ll write them down and test them. Scala itself has a safer way to deal with missing values, called Option, in Chapter 6.

## The “three Vs” of big data

<div class="cards"><div><h4>Volume</h4><p>Too much to store or process on one machine in time. Gigabytes are fine on a laptop; terabytes and petabytes are not.</p></div><div><h4>Velocity</h4><p>It arrives fast and keeps arriving: card payments, website clicks, sensor readings — thousands per second.</p></div><div><h4>Variety</h4><p>Many sources and shapes at once: tables, JSON, files, events, text.</p></div></div>

You’ll hear the term big data. It doesn’t have a precise size. A useful definition: data becomes big when it’s too much, too fast, or too varied for traditional tools on one machine. People summarize that as the three Vs. Volume: there’s too much to store or process on one machine in the time available.

Velocity: it arrives fast, and never stops, like card payments or clicks. Variety: it comes from many sources, in many shapes. Northwind’s million sales a week is not big data; a laptop handles it. A national supermarket chain with thousands of stores, online orders and loyalty apps, is. The beauty of the tools in this book is that the same code works for both.

## Storing a table: row by row, or column by column

Here is a tiny table with three sales, stored in a file in two ways:

| Layout | Order of the values in the file |
|---|---|
| Row by row (CSV) | T1, S07, **2**, 3.00, T2, S04, **1**, 2.50, T3, S07, **4**, 2.50 |
| Column by column (Parquet) | T1, T2, T3, S07, S04, S07, **2, 1, 4**, 3.00, 2.50, 2.50 |

{{sim layout}}

A file is just one long row of bytes, so a table has to be laid out in some order. CSV stores it row by row: all of sale T1, then all of sale T2, then sale T3. That’s natural for writing one sale at a time, like a till does. The alternative is column by column: all the ids, then all the stores, then all the quantities, then all the prices. That’s what Parquet does, the format that Delta Lake uses underneath.

Now ask a typical question of analysis: what’s the total quantity sold? It needs only one column, the bold values. In the row layout, the quantities are scattered, and you have to read through everything to find them. In the column layout, they sit together, so you read just that part of the file. With a hundred columns and a billion rows, reading one column instead of all of them is a gigantic saving.

And values in one column look alike, so they compress very well: store ids repeat, and quantities are small numbers. That’s why the 51 megabytes of CSV in this chapter become 16 megabytes in Parquet. Chapter 11 goes inside Parquet files.

{{ask 01-060}}
