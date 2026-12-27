---
chapter: 11
lesson: 2
---

# JSON, text and databases

## JSON and nested data

### Read nested JSON

{{code 11/spark-io/src/main/scala/io/ReadJson.scala 1-21}}

`spark.read.json` reads JSON Lines by default: one object per line. Here we let Spark infer the schema, just to see what it finds; the ingestion project declares it. And we cache, for the same reason as with CSV. Nested fields are reached with a dot: `address.city`. `size` counts the elements in an array. And explode turns an array into rows: one row per tag, per customer.

{{output 11-020}}

The inferred schema. `address` is a struct, with city and postcode inside it. `tags` is an array of strings. `since` is a string: inference doesn’t recognize dates in JSON unless you ask it to, another reason to declare the schema. And `_corrupt_record` appeared on its own, because one line couldn’t be parsed.

{{output 11-021}}

301 rows, one corrupt: the line that was cut off. City came out of the nested address; customer four has two tags. `explode` gave one row per tag: 150 newsletter, 75 vip. 12 customers have a null email. And the cities: 60 customers in each of five cities, our regular synthetic data again.

### Tools for nested data

| You want | Use | Example |
|---|---|---|
| a field inside a struct | dot notation | `col("address.city")` |
| one row per array element | explode / explode_outer | `explode(col("tags"))`; `explode_outer` keeps empty arrays |
| the number of elements | size | `size(col("tags"))` |
| test membership | array_contains | `array_contains(col("tags"), "vip")` |
| flatten a whole struct | `select("address.*")` | city, postcode become top-level columns |

A quick reference for nested data. Dot notation reaches inside a struct. `explode` makes one row per array element; explode outer also keeps rows whose array is empty or null, which plain explode drops. `size` counts elements, array contains tests membership, and select with a star flattens a whole struct into columns. JSON from APIs and event streams is usually nested, so you’ll use these a lot.

## Text files

### One column called value

{{code 11/spark-io/src/main/scala/io/ReadText.scala 1-21}}

`spark.read.text` gives one row per line, in a single column called value. Any structure is up to you. Here, a regular expression with five groups: the timestamp, the level, a word, the user, and the milliseconds. `regexp_extract` pulls out one group at a time, and we convert each to the right type: a timestamp, and an integer.

{{output 11-024}}

The schema: one string column, value. The raw lines. Then the parsed columns: a real timestamp, the level, the user and the milliseconds. And now ordinary DataFrame work: 2,000 events, 400 errors, 400 warnings, with their average duration. If a line doesn’t match the pattern, `regexp_extract` returns an empty string, and the timestamp becomes null: our ingestion rules will catch that.

## Databases over JDBC

### How Spark reads a table

{{diagram 11-025}}

Spark talks to relational databases over JDBC, Java’s standard database interface. Every database vendor provides a JDBC driver: a jar you add as a dependency. A plain read sends one query, over one connection, and the whole table arrives in a single partition. Fine for small tables; a bottleneck for big ones. A partitioned read splits a numeric column’s range into pieces, and sends one query per piece, in parallel: WHERE id is between this and that.

Four partitions, four connections. Choose the number carefully: every partition is a connection, and a production database has a limit. And Spark pushes work into the database where it can: filters become a WHERE clause, and only the selected columns are requested. The database does the filtering, and less data crosses the network.

### Read and write a table

{{code 11/spark-io/src/main/scala/io/Jdbc.scala 6-37}}

The code. Connection properties: a user and password. Our demo database has a built-in user with an empty password. For a real database, these come from configuration or a secret store, never from source code. Chapter 7’s configuration approach applies, and on Azure, Key Vault, which Chapter 27 explains. A plain read of the products table. A partitioned read: column id, from one to 250 in four partitions. A filter and a select, to see what’s pushed down. A SQL query instead of a table: the database does the grouping. And writing a DataFrame back, as a new table.

{{output 11-027}}

The schema came from the database’s own column types. The column names are upper case, because that’s how H2 stores unquoted names. The price stayed a `decimal(8,2)`. A plain read: 250 rows, one partition. The partitioned read: four partitions, of 62 or 63 rows. The scan line shows the pushdown. Pushed filters: `CATEGORY=Toys`, and list price greater than 50, each with a star, meaning the database applies them fully.

And the read schema has only the two selected columns. 20 toys over £50. The query read: five categories, counted and averaged by the database. And the write created a new table, category summary, which we checked with plain JDBC: five rows. Save modes, which we’ll cover soon, apply to tables too: overwrite replaced any existing table.
