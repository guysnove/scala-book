---
chapter: 1
lesson: 7
---

# Databases

## Why not just keep files?

Northwind’s sales arrive as files. Why do businesses also use databases? Imagine the tills writing sales into a shared spreadsheet. Two tills writing at the same moment overwrite each other. Finding one customer’s purchases means reading everything. And nothing stops someone typing banana into the quantity column. A database solves these problems. It stores data so that many people and programs can find it quickly, change it safely, at the same time, and trust that it follows the rules. Files are fine for handing data from one system to another. Databases are what a business runs on.

## The relational model in four words

<div class="cards"><div><h4>Table</h4><p>One kind of thing: stores, products, sales. Every row has the same columns.</p></div><div><h4>Schema</h4><p>The rules: column names, types (TEXT, INTEGER, REAL), which columns must not be empty.</p></div><div><h4>Primary key</h4><p>A column that identifies each row uniquely: store_id SO5 is exactly one store.</p></div><div><h4>Foreign key / relation</h4><p>A column pointing at another table’s key: a sale’s store_id says which store sold it.</p></div></div>

Most business databases are relational, an idea from the 19 seventies that’s still everywhere. Four words explain it. A table holds one kind of thing: stores, products, or sales, and every row has the same columns. The schema is the set of rules: the names of the columns, their types, such as text, whole number or decimal, and which ones must never be empty.

A primary key identifies each row uniquely. Store S 5 is exactly one store, Camden Lock. And a foreign key points from one table to another. Each sale records a store id, instead of repeating the store’s name and region on every one of 150,000 rows. That link between tables is the relation in relational database.

## Build a database

{{code 01/database/make_shop_db.sql 1-10}}

Let’s build one. We’ll use SQLite, a small database that lives in a single file, perfect for learning. This script creates three tables, written in SQL, the Structured Query Language, the standard language for relational databases. `CREATE TABLE stores` has a `store_id` that is the primary key, and a name and a region that must not be empty. Then products, and sales. Notice the sales table: its `store_id` “references” the stores table. That’s the foreign key. The last lines import Northwind’s CSV files into those tables: the stores, the products, and the sales of the ninth of November.

{{output 01-064}}

We run the script with the `sqlite3` command. The number it prints is the count of rows in the sales table after the import: 146,226. Every line of the day’s file, including, as we’ll find out, the broken ones and the duplicates. The database loaded them, because we didn’t give it rules to reject them.

{{output 01-065}}

We can ask the database for its schema. Here are the stores and sales tables, as defined. This is metadata: the database knows what every column is called and what type it should hold.

{{output 01-066}}

And here’s the content of the stores table: eight stores, each with its id, name and region. Two in the North, two in the South West, two in London, one in Wales and one in Scotland. Remember this: Wales and Scotland have one store each, and that will show in every report.

## Ask a question in SQL

{{code 01/database/revenue_by_region.sql 1-9}}

Now the useful part: asking a question. What was the revenue per region on the ninth of November? In SQL, you describe the result you want, and the database works out how to get it. `SELECT` lists the region, the number of sales, and the sum of quantity times unit price, rounded to pence.

`FROM` names the sales, joined with the stores where the `store_id` is the same. The join follows the foreign key, to find the region of each sale. `WHERE quantity > 0` skips refunds and errors. `GROUP BY region` gives one row per region, and `ORDER BY revenue DESC` puts the biggest first.

Try it on a small copy of Northwind’s data: choose “Try it in the SQL box”.

{{output 01-068}}

The real database answers in a blink: South West first, with about £766,000, then London and the North, and Scotland and Wales at about half that, with one store each. That was a query over 146,000 rows. But hold on to these numbers, because they’re slightly wrong. This query counted the duplicated sales twice, and quietly dropped the sales with a missing store, because the join found no store to match. The database did exactly what we asked. Later in this chapter, the Spark pipeline will clean the data first, and you’ll see the difference.

## Why some sales disappeared

| Sale | store_id | Amount | The matching store | In the result? |
|---|---|---|---|---|
| T1 | S07 | £9.00 | Cardiff Bay, Wales | yes |
| T2 | S04 | £4.50 | Bath Abbey, South West | yes |
| T3 | null | £8.10 | none | **no: it disappears** |
| T4 | S07 | £2.70 | Cardiff Bay, Wales | yes |

Why did the sales with no store disappear from that query? Look at these four sales. The third one, T3, has no store: null. A join matches each sale with the store that has the same id. T1 goes with S07, Cardiff Bay, in Wales. T2 goes with S04, Bath Abbey. T4 goes with Cardiff Bay again. T3 has no store id, so it matches nothing.

The usual kind of join, an inner join, keeps only rows that found a match. So T3 silently disappears from the result, and its £8.10 vanish from the revenue. No error, no warning. In the pipeline, we catch these rows before the join and set them aside as “missing store”, so they’re counted, not lost. Chapter 12 covers all the kinds of joins, and how to choose.

{{ask 01-070}}

## Two jobs for databases: OLTP and OLAP

<div class="cards"><div><h4>OLTP — run the business</h4><ul><li>Online transaction processing</li><li>many small reads and writes</li><li>“record this sale”, “update this stock”</li><li>must be fast and never lose a write</li><li>e.g. PostgreSQL, SQL Server, Azure SQL</li></ul></div><div><h4>OLAP — understand the business</h4><ul><li>Online analytical processing</li><li>few, very large reads</li><li>“revenue by region by week, last 3 years”</li><li>must scan billions of rows quickly</li><li>e.g. warehouses, lakehouses, Spark</li></ul></div></div>

Databases do two quite different jobs, with two awkward names. OLTP, online transaction processing, runs the business: record this sale, update this stock level, take this payment. Many small operations per second, each one must be fast, and a write must never be lost. That’s what the tills and the website talk to. OLAP, online analytical processing, helps understand the business: revenue by region by week, for the last three years.

Few questions, but each one scans millions or billions of rows. Running those huge questions on the OLTP database would slow down the tills. So companies copy the data out, into systems designed for analysis. Moving it there, cleanly and reliably, is a data engineer’s core job. And that’s exactly what we’re getting to next.

{{ask 01-072}}
