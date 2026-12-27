---
chapter: 12
---

# Quiz and summary for chapter 12

## What to remember

- Parse text and dates with an explicit pattern. Use `try_cast` when bad data must not stop the job.
- `explode` makes rows from an array, and `collect_list` makes an array from rows.
- `dropDuplicates` keeps any copy. A window lets you decide which one stays.
- Left join to add information, anti join to find what is missing, semi join to ask “does it exist?”
- A key that appears twice doubles your rows. A null key never matches.
- A window adds a column from the neighbors, and keeps every row.
- Prefer built-in functions. Write small functions from DataFrame to DataFrame, and test them.
- Count what goes in and what comes out.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Built-in functions (SQL reference, also available in `org.apache.spark.sql.functions`): <https://spark.apache.org/docs/latest/api/sql/index.html>
- Scala API `functions` object: <https://spark.apache.org/docs/latest/api/scala/org/apache/spark/sql/functions$.html>
- ANSI compliance (Spark 4 default, `try_cast`, error behavior): <https://spark.apache.org/docs/latest/sql-ref-ansi-compliance.html>
- Datetime patterns: <https://spark.apache.org/docs/latest/sql-ref-datetime-pattern.html>
- Joins (SQL reference): <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-join.html>
- Join strategy hints (`broadcast`, `merge`, `shuffle_hash`): <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-hints.html>
- Window functions: <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-window.html>
- Scalar user-defined functions: <https://spark.apache.org/docs/latest/sql-ref-functions-udf-scalar.html>
- Null semantics: <https://spark.apache.org/docs/latest/sql-ref-null-semantics.html>
- ScalaTest: <https://www.scalatest.org/>
- GOV.UK, "PHE statement on delayed reporting of COVID-19 cases" (4 October 2020): <https://www.gov.uk/government/news/phe-statement-on-delayed-reporting-of-covid-19-cases>
- BBC News, "Covid: Test error should never have happened - Hancock" (5 October 2020), the source of the widely reported spreadsheet (XLS) row-limit explanation: <https://www.bbc.co.uk/news/uk-54422505>
