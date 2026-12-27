---
chapter: 25
---

# Quiz and summary for chapter 25

## What to remember

- Pipelines often fail silently: the job is green, and the numbers are wrong.
- Put the logic into functions, reading and writing at the edges, and pass “today” in.
- Unit tests are tiny and exact. Test the limits, and give every repaired bug its own test.
- Integration tests run several days, and one day twice.
- An approved result notices any change of a number, but only in what it contains.
- A test that you have never seen fail proves nothing. Break the code on purpose.
- Find a bug in this order: log, repeat, make small, failing test, repair.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- ScalaTest user guide (AnyFunSuite, tags, runner arguments -l / -n / -u / -oD): <https://www.scalatest.org/user_guide>
- sbt testing (testOnly, fork, parallelExecution, test arguments): <https://www.scala-sbt.org/1.x/docs/Testing.html>
- ScalaCheck (property-based testing; generators and shrinking): <https://scalacheck.org/>
- Spark SQL functions used for parsing without failures (try_cast, try_to_date, try_to_timestamp): <https://spark.apache.org/docs/latest/api/sql/index.html>
- Structured Streaming programming guide (memory sink, watermarks, dropDuplicatesWithinWatermark): <https://spark.apache.org/docs/latest/streaming/index.html>
- MERGE (upserts, idempotent loads): <https://docs.delta.io/latest/delta-update.html>
- Public Health England, "PHE statement on delayed reporting of COVID-19 cases" (5 October 2020): <https://www.gov.uk/government/news/phe-statement-on-delayed-reporting-of-covid-19-cases>
- The Register, report of 5 October 2020 on the missing cases, citing the BBC's account of the .xls row limit: <https://www.theregister.com/2020/10/05/excel_england_coronavirus_contact_error/>
