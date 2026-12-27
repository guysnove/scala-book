---
chapter: 13
lesson: 9
---

# Case study: why table formats exist

## Half of the support requests

In 2020, the people who built Delta Lake published a paper at VLDB, a major database conference. They described their early years running Spark in the cloud, when customers stored tables as plain files on object stores, just like our Parquet folders. They wrote that around half of the support escalations they received were due to data corruption, consistency or performance problems.

A job that crashed part way left a table corrupted. Readers could see half finished updates. And listing millions of objects could take minutes. This is the authors’ own account of their own service, so read it as their experience, not an independent study.

| The problem | The design | Our own run |
|---|---|---|
| Changing many files is not one step. A job that crashes leaves a broken table. | A log in the folder of the table. Each commit lists the files added and removed, in one step. | A failed overwrite left an unreadable Parquet folder. The same failure on Delta: still version 0, with 1,000,000 rows. |

The problem: an update that touches many files is not atomic on an object store. Their design is what we’ve just used: a transaction log stored in the table’s own folder, where each commit atomically records the files added and removed. The paper reports that this reduced the share of support issues about cloud storage from a half to nearly none, again by the authors’ own account.

And we saw the same thing on a laptop: the failed Parquet overwrite destroyed the table, while the same failure on Delta changed nothing. The lesson for any data platform: your storage needs transactions, either from a database or from a table format.
