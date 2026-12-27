---
chapter: 13
lesson: 0
---

# 13. Spark SQL and Delta Lake

A nightly job overwrites a folder with a million orders. Halfway, it fails. With plain files, all orders are gone. With Delta Lake, nothing happened: readers still see yesterday’s table. In this chapter you learn SQL on Spark, and then the small idea that makes the difference, a log.
{ .lead }



## What you will be able to do

- Ask questions with SQL, from `SELECT` to window functions
- Choose between SQL and DataFrames, and read a plan
- Explain data lakes, data warehouses and lakehouses
- Explain how a log turns files into a table with transactions
- Change data with `UPDATE`, `DELETE` and `MERGE`, and look into the past
- Keep Delta tables small and fast
- Build a pipeline that can run twice without harm

{{lessons}}
