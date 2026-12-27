---
chapter: 10
lesson: 8
---

# Case study: why DataFrames

## February 2015: why DataFrames were made

In February 2015, three Databricks engineers announced DataFrames for Spark 1.3. Until then, Spark users wrote RDD code, and the performance of a job depended entirely on how well each person wrote their functions. Python users suffered most, because every RDD function ran in Python. Their benchmark: a group by aggregation of 10 million integer pairs on one machine. With DataFrames it ran about twice as fast as the Scala RDD version, and about five times as fast as Python RDDs. And there was little difference between Scala and Python DataFrames, because both just describe a plan, and the plan runs on the JVM.

## What it means, and what we saw

| Say what, not how | One engine for all languages | A benchmark is one case |
|---|---|---|
| A DataFrame says **what** to calculate. Catalyst decides **how**. | Python, R and SQL users get the same speed, because their code only builds plans. | In their test, DataFrames won. With our CSV files, the hand-written RDD was fastest. Always measure your own work. |
