---
chapter: 26
lesson: 6
---

# Tables, SQL and notebooks

## Every table, in both environments

{{output 26-037}}

These are the tables that the jobs created, listed through Unity Catalog’s information schema, queried on the serverless SQL warehouse. The same six tables in `claims_dev` and `claims_prod`: the raw claims in bronze, the claims and the quarantine in silver, one table in gold, and two tables about the runs. All of them are Delta tables.

## Where is the table really?

{{output 26-038}}

`DESCRIBE DETAIL` shows where the silver claims of prod are. The format is Delta. The location is in our own storage account, in the lake container, under `claims_prod`, because the catalog’s storage root points there. Unity Catalog adds its own folder structure with IDs, so nobody should read these files directly; you go through the table name, and its permissions. One file of about six and a half megabytes for 742,000 claims. And reader version 3, writer version 7: Delta protocol versions, which decide which engines can read and write the table. You will meet them again in Chapter 27.

## The history of the table

{{output 26-039}}

`DESCRIBE HISTORY` shows the versions of the same table. In version 0 it was created. Then comes one MERGE for each day: 296,000 inserted on day 1; on days two and three, about 220,000 inserted and 50,000 updated: new versions of earlier claims. Version 4 is an OPTIMIZE we never wrote: Databricks compacted the small files by itself, which is called predictive optimization. And version 5, the rerun of day 3: a MERGE that inserted zero rows and updated zero. Idempotence, recorded by Delta itself.

## Dev and prod give the same answer

{{output 26-040}}

One query across both catalogs: 742,290 rows and the same total amount, to the cent, in dev and in prod. Same JAR, same input files, different catalogs, identical results. That’s the property you want before you trust a deployment.

## The run log, read with SQL

{{output 26-041}}

The run log of prod has one row per day, with the job run id in each run id, so any number here leads back to the exact job run, and its logs.

## The SQL warehouse, and tools that connect to it

{{output 26-042}}

This is the serverless starter warehouse. We made it as small as possible: `2X-Small`, with 4 DBUs an hour. It stops by itself after 5 minutes. Its JDBC URL and HTTP path are what a BI tool such as Power BI, or a Scala program, uses to connect, signing in with an Entra ID token or a personal access token. Every query in this chapter ran here. The warehouse started within about 15 seconds.

## A notebook for exploring

{{code 26/cloud-claims/notebooks/explore_claims.scala 10-21}}

This is a Scala notebook, saved as a plain source file in the project, and imported to the workspace by the deploy script. A widget makes the catalog a parameter, so the same notebook explores dev or prod. `display` shows the result of a query as a table or a chart. It runs as the last task of each job, on the same cluster.

## What the notebook showed for prod

| day | read | valid | quarantined | silver_rows | gold_rows | seconds |
|---|---|---|---|---|---|---|
| 2026-11-01 | 300,000 | 297,074 | 2,926 | 296,473 | 58,700 | 39.4 |
| 2026-11-02 | 300,000 | 297,063 | 2,937 | 519,267 | 63,208 | 32.9 |
| 2026-11-03 | 300,000 | 296,995 | 3,005 | 742,290 | 68,370 | 29.2 |
| 2026-11-03 | 300,000 | 296,995 | 3,005 | 742,290 | 68,370 | 27.6 |

The first result is the run log, day by day, in seconds. 30 to 40 seconds per day of 300,000 rows, on one 4-core machine.

## Why rows were quarantined, and what was paid

| Reason for the quarantine | Rows |
|---|---|
| bad amount | 2,876 |
| unknown status | 1,540 |
| future service_date | 1,497 |
| bad service_date | 1,480 |
| missing member | 1,475 |

| Month | Claims | Paid ($) |
|---|---|---|
| 2026-08 | 127,806 | 79,415,024.83 |
| 2026-09 | 297,402 | 186,335,145.14 |
| 2026-10 | 306,240 | 191,262,032.01 |
| 2026-11 | 10,842 | 6,787,734.48 |

The first table has the reasons for the quarantine over all three days: 8,868 broken rules, spread over the five kinds that we planted. The second has the claims and the paid amount for each month of service. The months add up to $463,799,936.46. In the next lesson, you will find exactly this amount in Azure SQL.

## Notebook or compiled JAR?

| Notebook | Compiled JAR (our pipeline) |
|---|---|
| explore data, prototype, explain results | production logic that must not break |
| interactive: run a cell, look, change it | compiled: type errors found before deploy |
| hard to unit-test, review and version well | unit-tested, reviewed, versioned (1.0.4) |
| ours: reads the tables, writes nothing | the same artifact in dev and prod |

Notebooks are excellent for exploring data, prototyping, and explaining results: run a cell, look, change it. But they’re hard to unit test, review line by line, and version. Production logic belongs in compiled, tested code: the compiler finds type errors before deployment, the tests from Chapter 25 run against the cluster’s Spark, and the same versioned artifact goes to dev and prod. Many teams use both, as we did: the JAR writes the tables; the notebook only reads them.
