---
chapter: 17
lesson: 6
---

# Audit and lineage

## Where does this row come from?

{{output 17-039}}

`AuditTour` shows what the audit columns record. A bronze row knows its batch date, its source file, and the run that wrote it: the forced re-run of 1 November, which replaced the partition. In silver: the late row, dispensed on 3 November, with the batch date 6 November, so we know it arrived late. And a P007 row from 4 November, now priced 32.83, with the run id of the reprocess that corrected it.

And Delta’s history of gold store sales: every write replaced named partitions only. Version 2 wrote 4 November, version 5 wrote 3 and 6 November together (the late data), and version 7 wrote 4 November again. With the run ids, you can answer when any number changed, and why.

{{output 17-040}}

Status: the latest outcome of each step for each batch date, and how many runs touched it. Everything succeeded in the end. 1, 3 and 4 November took two runs: a forced re-run, a failure and resume, and a reprocess. This table is what an operator looks at first in the morning.

## Lineage: from the report back to the file

Data lineage records where data comes from and where it goes: table to table, and at a finer level, column to column. It answers three everyday questions. Impact: if this source changes, what breaks? Debugging: where did this number come from? And compliance: where does personal data flow? Lineage written by hand goes stale; collect it automatically from what the pipeline actually ran, as ours does.

{{output 17-042}}

The lineage command. Table lineage, from `ops.lineage`: each step, what it read, and what it wrote. The landing file feeds bronze, bronze feeds silver, and silver with a reference table feeds each gold table. And column lineage for one number: gold store sales revenue is the sum of silver amount, where the status is OK.

Silver amount is `try_cast` of QTY times `try_cast` of PRICE, from the mapping. And those come from the landing file’s columns, as text. From a number on a report back to two columns of a source file, generated from the configuration and the mapping, not written by hand. Tools like `OpenLineage` standardize this kind of record across systems.
