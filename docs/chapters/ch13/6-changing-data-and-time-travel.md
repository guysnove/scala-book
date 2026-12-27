---
chapter: 13
lesson: 6
---

# Changing data, and time travel

## UPDATE, DELETE and MERGE

### Three commands that change data

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaDml.scala 21-49}}

`DeltaDml`. The full million orders as a Delta table. UPDATE: placed orders from before June are canceled. DELETE: canceled orders from January 2025. Then MERGE, the most important command for pipelines. First, the source: the changes of day 1, with QUALIFY keeping only the latest change per order. MERGE INTO the target, USING the source, ON the key. WHEN MATCHED, and only if the change is newer than what we hold, UPDATE the status. WHEN NOT MATCHED, INSERT a new order. One statement, one transaction: an upsert. And finally, deletion vectors switched on, and another DELETE.

{{output 13-054}}

A million rows in two files. The UPDATE changed 77,000 rows, but copied 922,000 unchanged rows, because both files contained matching rows and had to be rewritten. The DELETE: 7,000 deleted, nearly a million copied. This is copy on write: correct and simple, but the work is proportional to the files touched, not the rows changed.

{{output 13-055}}

MERGE returns its counts: 35,000 source rows; 15,000 updated, the shipped orders; 20,000 inserted, the new ones. And the history adds detail: 977,000 rows copied, two files removed and two added. Small tables of large files make every change expensive; partitioning or clustering keeps changes local.

### Rewrite the file, or mark the rows?

| Copy-on-write | Deletion vectors |
|---|---|
| delete 3 rows of 1,000: write a new file with 997 rows | write a small bitmap: rows 17, 402 and 913 are deleted |
| the log says: remove A, add the new file | file A stays as it is |
| writing is slower, reading stays simple | writing is fast, reading skips the marked rows |
|  | later, `OPTIMIZE` or `REORG` rewrites the files |

There’s a cheaper way to delete. Say we delete three rows from a file of a thousand. Copy on write rewrites the file without them: 997 rows copied. Writes are slow; reads stay simple. With deletion vectors, Delta leaves the file alone and writes a small bitmap that marks rows 17, 402 and 913 as deleted. Writes are fast; readers skip the marked rows. Later, OPTIMIZE or REORG rewrites the files and drops the vectors.

{{output 13-057}}

The DELETE with deletion vectors: 6,310 rows deleted, zero rows copied, zero files rewritten; two deletion vectors added instead. On this small two core machine, the timing wasn’t faster, 11 seconds, because finding the rows still means scanning the files. The saving is in what’s written, and it grows with the size of the files. The status counts show the result of all four changes.

## History and time travel

### A mistake, and how to undo it

{{code 13/spark-lakehouse/src/main/scala/lake/DeltaHistory.scala 7-39}}

`DeltaHistory`. October’s orders; an update; then a mistake: someone deletes every store order, when they meant to delete test orders. Then one more insert, so the mistake isn’t the latest version. DESCRIBE HISTORY lists every version. VERSION AS OF reads the table as it was at a version number, and TIMESTAMP AS OF at a point-in-time. EXCEPT between two versions shows exactly what changed. And RESTORE TABLE puts an old version back.

{{output 13-059}}

The history: version 0 created the table with 46,000 rows; version 1 updated 2,180; version 2, the mistake, deleted 9,228 store orders, with its predicate recorded; version 3 wrote one row. An audit trail of every change.

{{output 13-060}}

Time travel: now, there are no store orders. Versions 0 and 1, and the timestamp just before the mistake, all still have 9,228. And EXCEPT shows what version 1 changed: 2,180 orders became delivered.

{{output 13-061}}

RESTORE to version 1: it removed three files and restored two. Store orders are back. Notice that RESTORE didn’t erase history: it’s a new version, 4, that points to version 1’s files. Even the restore can be undone. But be careful: RESTORE also undid version 3’s insert, which was correct. In real life, you might instead re-insert just the missing rows, from `VERSION AS OF 1`.
