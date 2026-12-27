---
chapter: 13
lesson: 1
---

# SQL basics

## The data: an online shop

### Make the shop

{{code 13/spark-lakehouse/src/main/scala/lake/MakeShop.scala 12-42}}

The generator, `MakeShop`. Everything is synthetic: Customer 1, Customer 2, and so on; no real people or companies. 20,000 customers in eight countries, weighted so that some countries are bigger than others. Values come from a hash of the row’s id: the same every run, so our results are repeatable, but without visible patterns. A million orders, spread over 22 months, from January 2025 to the end of October 2026, with one to four order lines each.

### Three days of changes

{{code 13/spark-lakehouse/src/main/scala/lake/MakeShop.scala 53-78}}

Then three days of changes, as the source system would send them: 20,000 new orders a day, and status updates for existing ones. Some problems are planted on purpose: 500 rows sent twice on day 2; on day 3, a new column, coupon code; and 200 late events, older than what we already know about those orders. And on day 3, three customers ask for their data to be erased.

{{output 13-005}}

The history: 20,000 customers, 300 products, a million orders, and about two and a half million order lines, as Parquet. And three days of changes: 35,000 rows on day 1, 40,500 on day 2, and 60,200 on day 3.

### The story of one order

{{output 13-006}}

The history folders, then the first change rows: JSON, one object per line. Then comes everything about one order, O1000005. Day 1: it’s placed. Day 2: shipped, and the same row arrives twice. Day 3: delivered. The pipeline must turn this stream of changes into one correct row.

## Where do table names come from?

| Name | How | How long it lives |
|---|---|---|
| temporary view | `df.createOrReplaceTempView("orders")` | only in this session; nothing is copied |
| files | ``SELECT * FROM parquet.`data/history/orders` `` | no name is stored |
| table in a catalog | `CREATE TABLE … USING DELTA` | the name is stored, so it survives between programs |

Spark SQL runs SQL text on the same engine as the DataFrame API. But SQL needs table names. There are three ways to get one. A temporary view gives a DataFrame a name, for this session only. Nothing is copied: a view is just a named query. You can also query a folder of files directly, with the format and the path in backticks. And catalog tables have names that are stored, so they survive between programs. We’ll use them for Delta, with Spark’s built-in Hive metastore: a small local database in a folder called `metastore_db`.

## A session with Delta

{{code 13/spark-lakehouse/src/main/scala/lake/Common.scala 1-28}}

Every program starts with a helper, `Common.session`. With delta set to true, it adds Delta Lake’s SQL extension and catalog: that’s what teaches Spark the Delta commands, like MERGE and VACUUM. `enableHiveSupport` gives us the persistent catalog. And views registers the four history folders as temporary views, so the SQL programs can say FROM orders. One honest note from this computer: with the Delta extension switched on, SQL parameters, which we’ll meet later, were not bound on Spark 4.2.1 with Delta 4.4.1. So the SQL only programs run without Delta. Always test your exact combination of versions.

## Choose columns and rows

{{code 13/spark-lakehouse/src/main/scala/lake/SqlBasics.scala 4-36}}

`SqlBasics`. The simplest query: SELECT some columns FROM a table, and LIMIT the number of rows. WHERE keeps the rows that match a condition; AND combines conditions; ORDER BY sorts, DESC for descending. Expressions compute new columns, and AS names them. IN tests membership in a list, BETWEEN a range, and LIKE a pattern, where `%` means any characters. A test of how SQL treats NULL. And a view of our own, defined by a query.

{{output 13-010}}

Five orders. Without ORDER BY, which five you get is not defined: Spark returns whatever its tasks produce first. Never rely on the order of rows unless you sort them.

{{sqlbox shop | SELECT sale_id, product_id, quantity, amount ⏎ FROM sales ⏎ WHERE quantity >= 3 AND amount > 4 ⏎ ORDER BY amount DESC;}}

{{output 13-011}}

The five biggest returned orders: over 2,000 euros each, largest first. And the products matching every condition: Books or Toys, priced between 100 and 110, with a name that starts with “Product 1”, with a price including 20% VAT.

{{output 13-012}}

DISTINCT lists each country once. `COUNT(*)` counts rows: a million orders. `COUNT(DISTINCT customer_id)` counts different customers: 18,000 of our 20,000 have ordered. And NULL. NULL means unknown, so NULL equals NULL is not true, it’s unknown, and WHERE keeps no rows: zero. IS NULL is the correct test: three rows. NULL plus one is NULL. And coalesce returns its first argument that isn’t null.

{{ask 13-014}}
