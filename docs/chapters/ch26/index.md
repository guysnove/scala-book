---
chapter: 26
lesson: 0
---

# 26. Azure Databricks and the Cloud

The claims pipeline leaves your computer. In this chapter it runs on Azure Databricks: the data is in a cloud data lake, a compiled JAR does the work, and the results go to a cloud database. You also see what it cost: about $3.
{ .lead }

Everything here was really done in an Azure account in December 2026. The outputs are the real ones. Only the account numbers and the names that belong to the account were replaced.

You can follow the chapter without an account. If you want to do it yourself, read the first lesson before you create anything. Some of these services cost money even when they do nothing.

## What you will be able to do

- List what a cloud resource costs before you create it, also while it does nothing.
- Let a job read a data lake without any key or password.
- Give development and production their own catalog, with the same code.
- Build a small JAR for the Spark version of the cluster, and run it as a job.
- Read the results with SQL, publish them to Azure SQL, and check that both sides agree.

{{lessons}}
