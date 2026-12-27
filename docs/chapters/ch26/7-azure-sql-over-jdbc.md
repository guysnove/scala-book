---
chapter: 26
lesson: 7
---

# Azure SQL over JDBC

## A database on the free offer

{{output 26-047}}

Gold also goes to Azure SQL Database, for applications that need a relational database rather than a lakehouse. Our database is on Azure’s free offer: serverless `GeneralPurpose`, two vCores at most, and `AutoPause` when the free amount is used up, so it stops rather than bills. The firewall has exactly one rule. It lets services inside Azure connect, such as Databricks, but nothing from the public internet. The rule is broad: it also allows the Azure services of other customers. So the password still matters, and a company would use a private connection.

## Publish gold, with a secret password

{{code 26/cloud-claims/src/main/scala/cloud/ToSql.scala 6-31}}

The JDBC URL names the server and database, with encryption on. The user is a parameter; the password comes from the Spark configuration, which the job cluster fills from the Databricks secret scope. It never appears in code, job definitions or logs. The write: gold, in four partitions, so four connections in parallel, 20,000 rows per batch, and the `SQLServerDriver`’s bulk copy.

The mode is `overwrite` with the option `truncate`, so the table and its permissions survive and only the rows are replaced. Those settings came from a measurement, which comes next. Then it reads the table back and reconciles: same row count, same total paid, to the cent, or the task fails.

## The first publishes were slow

| Run | Rows | Write time | Rows per second | Settings |
|---|---|---|---|---|
| run 1 (1 Dec 13:35) | 52,370 | 260.9 s | 201 | 2 connections, 5,000-row batches, no bulk copy |
| run 2 (13:56) | 68,370 | 226.1 s | 302 | bulk copy on, 5,000-row batches, 2 connections |
| dev run 3 (14:34) | 68,370 | 7.3 s | 9,303 | bulk copy, 20,000-row batches, 4 connections |

The first publish to Azure SQL, with two connections and 5,000 row batches, took 261 seconds for 52,000 rows: 200 rows a second. Turning on the driver’s bulk copy barely helped: 226 seconds. The database was not the problem: its own metrics showed under two percent CPU and one percent log writes during the load. The final version did the same 68,000 rows in 7.3 seconds. What changed? We stopped guessing, and measured.

## Measure one change at a time

| Variant | Batch | Connections | Time (run 1 / run 2) | Best rows/s |
|---|---|---|---|---|
| defaults | 1,000 | 1 | 197.0 s / 192.9 s | 354 |
| defaults x4 | 1,000 | 4 | 89.9 s | 760 |
| bulk 5,000 x1 | 5,000 | 1 | 230.3 s / 241.8 s | 296 |
| bulk 20,000 x1 | 20,000 | 1 | 138.3 s | 494 |
| bulk 20,000 x4 | 20,000 | 4 | 3.0 s / 3.9 s | 23,121 |

A small benchmark job, `SqlBench`, wrote the same gold table to scratch tables in five ways, and counted the rows back each time. First, the network: 20 tiny queries from the cluster to the database took a median of 35 to 39 milliseconds each, because the database is in Central US and the cluster in East US 2. Spark’s defaults: one connection, batches of a thousand: about 195 seconds, both times.

Four connections, same batches: 90 seconds, roughly twice as fast. Bulk copy with one connection: with 5,000-row batches, 230 to 240 seconds, worse than the defaults; with 20,000 rows, 138 seconds. Bulk copy with 20,000-row batches and four connections: three to four seconds. That is 50 times faster. And the order of the runs didn’t matter: in the second run it went first, and was still fast.

## What we know, and what we don’t

We measured a 50 times difference between settings. We did not prove why bulk copy only pays off together with several connections. Network round trips explain part of it, but not all: 69 batches at 39 milliseconds is under three seconds, not 195. So the conclusion we can defend is the measurement, and the setting it selected. The mechanism is an open question, and the benchmark code is in the book’s repository, so you can test your own explanation. That’s how performance work should read: what was measured, what was chosen, and what is still a guess.

## The last publish, checked

{{output 26-052}}

In the last run there are 68,370 rows in gold and in Azure SQL. The paid amount is $463,799,936.46 on both sides. Writing took 7.3 seconds, with bulk copy.

## Azure Synapse Analytics, explained only

Another service that you will meet is Azure Synapse Analytics. We did not create it for this book. It offers serverless SQL pools, which charge per terabyte scanned and can query Delta and Parquet files in the lake directly, and dedicated SQL pools, provisioned and billed per hour. From Spark, you’d connect with the same JDBC ideas you just saw for Azure SQL. We left it out because it adds another workspace, storage account and permissions without teaching a new Scala skill, and our budget is better spent on the real pipeline.
