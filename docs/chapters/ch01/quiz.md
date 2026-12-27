---
chapter: 1
---

# Quiz and summary for chapter 1

## What to remember

- A computer: processor, memory, storage, network; everything is bytes
- Programs are precise instructions; Scala compiles to bytecode that runs on the JVM
- Data: structured, semi-structured, unstructured; metadata makes it trustworthy
- Databases: tables, keys, SQL; OLTP runs the business, OLAP analyses it
- Data engineering: pipelines: ingest, transform, store, serve; ETL/ELT; batch/streaming
- Lakehouse: files + Delta Lake; bronze → silver (+ quarantine) → gold
- Spark: partitions → tasks on many cores; real speed-ups, never perfect
- Habits: reconcile counts, quarantine, keep raw data, synthetic test data

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Scala 2.13 documentation and Tour of Scala: <https://docs.scala-lang.org/>
- sbt reference manual: <https://www.scala-sbt.org/1.x/docs/>
- Apache Spark 4.2 documentation: <https://spark.apache.org/docs/4.2.1/>
- Spark SQL ANSI compliance (why invalid input fails): <https://spark.apache.org/docs/4.2.1/sql-ref-ansi-compliance.html>
- Spark functions `try_to_timestamp`, `try_cast`: <https://spark.apache.org/docs/4.2.1/api/sql/>
- Monitoring and the Spark UI: <https://spark.apache.org/docs/4.2.1/web-ui.html>
- Delta Lake documentation: <https://docs.delta.io/>
- Delta Lake releases and Spark compatibility: <https://docs.delta.io/latest/releases.html>
- Azure Databricks Runtime release notes (Runtime 18 LTS): <https://learn.microsoft.com/azure/databricks/release-notes/runtime/>
- SQLite documentation (`.import`, date and time functions): <https://www.sqlite.org/docs.html>
- Apache Parquet: <https://parquet.apache.org/docs/>
- The Register, 5 October 2020, report on the Public Health England Excel row-limit error: <https://www.theregister.com/2020/10/05/excel_england_coronavirus_contact_error/>
- NASA Office of Safety and Mission Assurance, safety message "The Mars Climate Orbiter Mishap" (2009): <https://sma.nasa.gov/docs/default-source/safety-messages/safetymessage-2009-08-01-themarsclimateorbitermishap.pdf>
- UK ICO guide to the UK GDPR: <https://ico.org.uk/for-organizations/uk-gdpr-guidance-and-resources/>
- US HHS, HIPAA for professionals: <https://www.hhs.gov/hipaa/for-professionals/>
