---
chapter: 30
---

# Quiz and summary for chapter 30

## What to remember

- A platform is many small decisions that fit together. Each one can be tested.
- Recognize a file by its content. The same name again is a rerun, the same bytes under a new name are a duplicate.
- Check a file to the end before you load the first row.
- Keep the history of claims and plans, and use the plan of the day of service.
- A retry helps when there was no room. A bug needs a new version.
- Rebuild from bronze, and compare whole rows in both directions, copies included. Equal counts and totals can hide a mistake. The rebuild uses the plan history that already exists.
- Measure first. The largest gain was the number of shuffle partitions, not clever code.
- You have built a data platform from the first line of Scala. Now build one with your own data.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Spark binaryFile data source: <https://spark.apache.org/docs/latest/sql-data-sources-binaryFile.html>
- Spark JSON and CSV data sources (compression by file extension): <https://spark.apache.org/docs/latest/sql-data-sources-json.html> · <https://spark.apache.org/docs/latest/sql-data-sources-csv.html>
- Spark JDBC data source: <https://spark.apache.org/docs/latest/sql-data-sources-jdbc.html>
- Unity Catalog external locations, and how compute gets storage credentials: <https://learn.microsoft.com/azure/databricks/connect/unity-catalog/cloud-storage/>
- Delta Lake MERGE, and slowly changing dimensions: <https://docs.delta.io/latest/delta-update.html>
- Spark performance tuning (shuffle partitions, broadcast joins, AQE, skew joins, caching): <https://spark.apache.org/docs/latest/sql-performance-tuning.html>
- Databricks job repair (re-runs use the current settings; `job_parameters`): <https://docs.databricks.com/api/jobs/v2/repair.md>
- Azure vCPU quotas: <https://learn.microsoft.com/azure/quotas/per-vm-quota-requests>
- Azure SQL Database free offer: <https://learn.microsoft.com/azure/azure-sql/database/free-offer>
- TechCrunch timeline: <https://techcrunch.com/2024/10/24/how-the-ransomware-attack-at-change-healthcare-went-down-a-timeline/>
- HIPAA Journal (192.7 million; about two months of outage): <https://www.hipaajournal.com/change-healthcare-responding-to-cyberattack/>
- AHA (15 billion transactions a year): <https://www.aha.org/node/703075>
