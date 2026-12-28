---
chapter: 10
lesson: 4
---

# DataFrames

## Rows, columns and a schema

| `id` STRING | `date` DATE | `store` STRING | `product` STRING | `quantity` INT | `price` DOUBLE |
|---|---|---|---|---|---|
| S00000000 | 2026-01-01 | ST01 | P001 | -1 | 1.0 |
| S00000001 | 2026-01-14 | ST08 | P032 | 2 | 80.07 |
| S00000002 | 2026-01-27 | ST15 | P063 | 3 | 69.14 |

A DataFrame is a distributed table. Its schema is a list of columns, each with a name, a data type, and whether it may be null. Its data is rows: each row has one value per column, in the schema’s order. In Scala, a row is a generic Row object: you read fields by position, or by name, and you say the type you expect. And a column, in code, is not data: it’s an expression, like quantity times price, that Spark evaluates for every row when the query runs. Because Spark can read these expressions, it can optimize them.

## DataFrames in code

{{code 10/spark-apis/src/main/scala/apis/DataFrames.scala 1-31}}

A schema can be written as a `StructType`: a list of struct fields, each with a name, a type, and nullable. This is exactly the same as the short DDL string we’ve been using; use whichever you find clearer. Reading both tables, and printing the sales schema. The first Row, and three ways to read from it: `getString` by position, `getAs` with a type, by name, and the schema of one field. And a column expression, printed.

## Transform, then act

{{code 10/spark-apis/src/main/scala/apis/DataFrames.scala 32-57}}

First the transformations: `filter`, two `withColumn`, a `join`, `groupBy`, and an aggregation with three functions: the total revenue, cast to a decimal with two places, the number of distinct stores, and the latest sale date. Then order by revenue, descending. Actions: show, count, collect, take. A small DataFrame built from a Scala tuple with ten different kinds of value, to see Spark’s data types. And a deliberate mistake: `quantiti`, misspelled.

## The schema and a row

{{output 10-031}}

`printSchema` shows the tree: six columns, their types, and nullable true. The first row: a Row printed in square brackets. `getString(2)` gives ST01. `getAs[Int]("quantity")` gives -1, a return. And the field’s schema: price, `DoubleType`, nullable. The column prints as an expression tree: times, of quantity and price. Nothing has been computed.

## The report

{{output 10-032}}

The report’s schema: region, revenue as a decimal of 14 digits with two after the point, stores as a long, never null, because counts can’t be null, and last sale as a date. `show` prints the table: four regions. `count` returns one number, a `Long`. `collect` and `take` return an array of rows to the driver.

## A typo, found only at run time

{{output 10-033}}

And the typo. It compiled without complaint, because a column name is just a string. Spark only found it at run time, when it analyzed the plan: an `AnalysisException`, unresolved column, with suggestions. In a long job, that could be minutes in.

## Everyday transformations

{{code 10/spark-apis/src/main/scala/apis/DataFrameOps.scala 1-24}}

Now the everyday DataFrame transformations, on just eight rows, to keep the results short. `select` with columns and an expression, named with as. `selectExpr`: the same, written as small pieces of SQL. `when` and otherwise, for a conditional column; `withColumnRenamed`; and drop. `distinct` values. Nulls: a tiny DataFrame with a missing quantity, then `na.fill` to replace nulls with zero, and drop duplicates. And union, which appends rows.

{{output 10-035}}

The results. `select` computed revenue for eight sales. Look at the third row: 207.42000000000002. That’s a double: three times 69.14 can’t be represented exactly in binary. Exactly why money should be a decimal, from the start: declare the price as a decimal in the schema. Converting the total to a decimal at the end only hides the small errors that were already added up.

{{output 10-036}}

`selectExpr` gave the same values, with the product in upper case. And when, otherwise: the first row is a return, the rest are sales; store is now called shop, and date and product are gone.

{{output 10-037}}

Distinct: eight different stores, sorted.

{{output 10-038}}

The small DataFrame shows a missing value as NULL. After `na.fill(0)`, the null became 0, and `dropDuplicates` removed the second row of ST01. And `union` simply added one more row: the id S00000000 appears twice. Union matches columns by position; use `unionByName` when the column order might differ.

## Spark SQL data types

### From Scala types to SQL types

{{output 10-039}}

`Int` becomes integer, `Long` long, `Double` double, and these three are not nullable, because Scala’s primitive types can’t be null. `BigDecimal` becomes decimal 38, 18 by default. String, string. Boolean, boolean. `java.sql.Date`, date. Timestamp, timestamp. A Seq becomes an array, with its element type. And a Map becomes a map, with key and value types.

### Which type should you choose?

| Spark SQL | Scala | Use it for |
|---|---|---|
| `IntegerType`, `LongType` | `Int`, `Long` | counts and ids; `Long` when it may pass 2.1 billion |
| `DoubleType` | `Double` | measurements, but **not** money |
| `DecimalType(p, s)` | `BigDecimal` | money: exact, with p digits, s of them after the point |
| `StringType` | `String` | text |
| `DateType`, `TimestampType` | `java.sql.Date`, `Timestamp`, or `java.time` | days; moments in time |
| `BooleanType` | `Boolean` | yes or no |
| `ArrayType`, `MapType`, `StructType` | `Seq`, `Map`, case class | nested data, for example from JSON |

Some advice on choosing types. Integer and Long for counts and ids: Long if the numbers might pass 2.1 billion. Double for measurements, but not for money: binary fractions round, which is why we’ve used `BigDecimal` for money throughout the book. In Spark, use decimal for money, with a precision and scale that fit, like `DecimalType(14, 2)`.

String for text. Date for calendar days, timestamp for instants. Boolean for flags. And arrays, maps and structs for nested data, which you’ll meet with JSON in the next chapter. Always declare the types yourself when you read: then Spark doesn’t guess, and doesn’t need an extra pass over the data to infer them.
