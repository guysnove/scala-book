---
chapter: 17
---

# Quiz and summary for chapter 17

## What to remember

- ELT loads the raw data first. Then everything else can be made again.
- Bronze is raw, silver is clean, and gold is ready to use.
- A step has clear inputs, one output, and can run twice without harm.
- Dependencies decide the order. If a step fails, everything that needs it is blocked.
- After a failure, the same command does only the missing work.
- Recompute the dates that changed, not the date on which the file arrived.
- Audit columns and lineage lead from a number in a report back to the source.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Delta Lake: selective overwrite with `replaceWhere`: <https://docs.delta.io/delta-batch/>
- Delta Lake MERGE (upsert): <https://docs.delta.io/delta-update/>
- Delta Lake table history (`DESCRIBE HISTORY`): <https://docs.delta.io/delta-utility/>
- Spark SQL functions (`try_cast`, `try_to_timestamp`, `sha2`): <https://spark.apache.org/docs/latest/api/sql/index.html>
- Databricks, "What is the medallion lakehouse architecture?": <https://docs.databricks.com/aws/en/lakehouse/medallion.html>
- Jay Kreps, "Questioning the Lambda Architecture" (2014, the Kappa architecture): <https://www.oreilly.com/radar/questioning-the-lambda-architecture/>
- OpenLineage (an open standard for lineage events): <https://openlineage.io/>
- Public Health England, "PHE statement on delayed reporting of COVID-19 cases" (October 2020): <https://www.gov.uk/government/news/phe-statement-on-delayed-reporting-of-covid-19-cases>
- The Register, press coverage of the spreadsheet format (5 October 2020): <https://www.theregister.com/2020/10/05/excel_england_coronavirus_contact_error/>
