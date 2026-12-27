---
chapter: 16
---

# Quiz and summary for chapter 16

## What to remember

- Data is good when it fits its purpose. That is agreed, written down and measured.
- Look at real batches first. Then write rules and limits.
- Every bad row goes to quarantine, with its raw text and every reason.
- In = valid + invalid + removed. If this doesn’t add up, rows got lost.
- The gate decides about the whole batch: publish, hold, or reject.
- A data contract has a schema, rules, an owner and a version. A program can check whether a new version breaks something.
- Repair only what was agreed. Everything else goes back to the producer.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Spark SQL built-in functions (`try_cast`, `array_compact`, `rlike`): <https://spark.apache.org/docs/latest/api/sql/index.html>
- ANSI compliance in Spark SQL: <https://spark.apache.org/docs/latest/sql-ref-ansi-compliance.html>
- Delta Lake constraints (`CHECK`, `NOT NULL`): <https://docs.delta.io/delta-constraints/>
- Delta Lake MERGE: <https://docs.delta.io/delta-update/>
- Deequ (AWS Labs), unit tests for data on Spark: <https://github.com/awslabs/deequ>
- Great Expectations documentation: <https://docs.greatexpectations.io/>
- Open Data Contract Standard (Bitol, LF AI & Data): <https://github.com/bitol-io/open-data-contract-standard>
- ScalaTest `AnyFunSuite`: <https://www.scalatest.org/user_guide/selecting_a_style>
- Herndon, Ash and Pollin, "Does High Public Debt Consistently Stifle Economic Growth? A Critique of Reinhart and Rogoff", PERI Working Paper 322, University of Massachusetts Amherst, April 2013: <https://peri.umass.edu/publication/does-high-public-debt-consistently-stifle-economic-growth-a-critique-of-reinhart-and-rogoff/>
- Retraction Watch, "Influential Reinhart-Rogoff economics paper suffers spreadsheet error" (18 April 2013): <https://retractionwatch.com/2013/04/18/influential-reinhart-rogoff-economics-paper-suffers-database-error/>
- Reinhart and Rogoff, "Responding to Our Critics" (their response): <https://scholar.harvard.edu/sites/scholar.harvard.edu/files/rogoff/files/reinhart_rogoff_responding_to_our_critics.pdf>
