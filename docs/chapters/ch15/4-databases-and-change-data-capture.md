---
chapter: 15
lesson: 4
---

# Databases and change data capture

## Database extraction

### Read from a database

| Option | Value here | Why |
|---|---|---|
| url | jdbc:h2:/.../data/db/shop | which database (PostgreSQL, SQL Server, Azure SQL: only this changes) |
| user / password | from DB_USER / DB_LPASSWORD | never in code |
| query (or dbtable) | SELECT * FROM customers WHERE updated_at > ... | push filtering to the database |
| partitionColumn + bounds | payment_id, 1... 24,000, 4 partitions | parallel range reads (exercise C) |

Database extraction, over JDBC, as in Chapter 11. A URL picks the database; for PostgreSQL or SQL Server, only the URL and the driver change. User and password come from the environment. A query option pushes the filter into the database, so only new rows cross the network. And a partition column with bounds reads in parallel; exercise C measures it.

### The high watermark

{{sim watermark}}

Incremental extraction with a high watermark. The first run reads everything. It remembers the largest `updated_at` that it saw: 28 October. That’s the watermark. The next run asks only for rows updated after the watermark: the two rows that changed. Then the watermark moves forward to the largest new value, but only after the load succeeded. The weakness: a deleted row is simply gone, so no query on `updated_at` can ever return it. The project measures that.

{{code 15/ingestion/src/main/scala/ingest/Framework.scala 164-172}}

The framework’s `JdbcTable` source. With no watermark, no WHERE clause: a full extract. With one, `updated_at` greater than the watermark. The read: URL, user and password from the environment, and the query. The new watermark is the largest `updated_at` in this extract, or the old one if nothing changed. And it counts the rows in the source table now, for reconciliation.

### Be a good guest

| Problem | What goes wrong | Do this instead |
|---|---|---|
| reading from the main database | your large query slows down the application | read from a copy, or at night |
| long transactions | locks on the source | small steps; a user that can only read |
| time zones | when the clocks change, one hour happens twice | store and compare in UTC |
| rows saved late | a row appears later, with an older time | read a little overlap, and remove duplicates |
| no `updated_at` at all | nothing to compare | CDC, or compare keys and hashes |
| small `fetchsize` | thousands of tiny trips | set it, for example to 5,000 |

Extracting from a production database is a guest in someone else’s house. Don’t run heavy queries against the primary database that the application uses: read from a replica, or off peak. Keep transactions short, with a read only user. Time is tricky: store and compare in UTC, or daylight saving will repeat an hour.

And a row can commit later than its timestamp suggests: exercise B shows the fix, an inclusive watermark plus de-duplication. If a table has no reliable updated at column at all, you need CDC, or a comparison of keys and hashes. And set the JDBC fetch size, or the driver may fetch rows in tiny batches.

## Change Data Capture

### See every change

| Ask with a query (watermark) | Read the log (true CDC) |
|---|---|
| `SELECT … WHERE updated_at > last` | reads the transaction log of the database |
| needs a reliable `updated_at` column | every insert, update and delete, in order |
| misses deletes, and changes between two runs | tools such as Debezium, or a cloud service |
| simple: you only need to read | needs access to the log, and more systems |

Change Data Capture means capturing every change to a source. Asking with a query is the watermark: : simple, needs only read access, but blind to deletes, and to intermediate changes between runs. Log based CDC reads the database’s own transaction log, which records every insert, update and delete, in order. Tools like Debezium stream those changes into Kafka; cloud databases offer CDC services. It needs more access and infrastructure, so this book describes it but doesn’t run it. Delta Lake’s `ChangeDataFeed` applies the same idea to lake tables, and that one we can run.

{{code 15/ingestion/src/main/scala/ingest/ChangeDataFeed.scala 3-34}}

`ChangeDataFeed`. A source table with the change data feed switched on, as a table property. We make a downstream copy, then change the source: two updates, an insert and a delete. A watermark query, for comparison. `table_changes` reads the feed from a version onwards: each change, its type and its commit version. And the feed is applied downstream with one MERGE: deletes delete, updates update, inserts insert.

{{output 15-036}}

The watermark query saw three rows: the two updates and the insert. Customer 10’s delete: invisible. The change feed saw everything: for each update, the old and the new values; the insert; and the delete of customer 10, each with its commit version. Applied with MERGE: two updated, one deleted, one inserted, and the copy now matches the source exactly: ten rows each.
