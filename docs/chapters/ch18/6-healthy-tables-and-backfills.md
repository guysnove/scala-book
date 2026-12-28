---
chapter: 18
lesson: 6
---

# Healthy tables and backfills

## Keeping Delta tables healthy

### Keep the tables healthy

| Command | What it does | When |
|---|---|---|
| `OPTIMIZE` | joins many small files | after many small writes |
| `ZORDER BY (col)` | puts similar rows together, so filters skip files | for columns that you filter on |
| `VACUUM` | deletes files that no version needs | regularly; keep at least 7 days |
| time travel | reads an earlier version | to check, compare and find errors |
| `RESTORE` | makes an earlier version current again | to undo a bad batch |

Incremental pipelines write small amounts often, and every Delta write creates new files. Over time a table becomes thousands of small files, and reading it slows down. OPTIMIZE compacts them into fewer large ones. ZORDER additionally arranges rows by a column, so queries filtering on it can skip whole files. Old files aren’t deleted immediately: earlier versions still refer to them, which is what makes time travel work.

VACUUM deletes files that no version within the retention period needs; the default retention is seven days. And time travel itself: read the table as of a version or a time, for audits and debugging. RESTORE makes an earlier version current again: the quickest way to undo a bad batch, as long as VACUUM hasn’t removed its files. Retention is a trade-off between storage and how far back you can recover.

{{code 18/claims-cdc/src/main/scala/cdc/Maintenance.scala 6-26}}

The Maintenance program. DESCRIBE DETAIL gives a table’s number of files and size. Time travel: the same query with VERSION AS OF, here for one claim after the first batch, and now. OPTIMIZE the history table, ordering by `claim_id`, since we look up claims by id. And VACUUM with zero hours retention. That needs a safety check switched off, which is exactly why it exists: in production, never do this, because a reader or writer may still be using those files. Here it shows the effect in one run.

{{output 18-039}}

The Maintenance program’s output. Our tables are small, so each MERGE rewrote the whole table into new files: current is one file, history two. At scale, with tables of thousands of files, every MERGE touches some of them and leaves new small ones, and that’s when compaction really matters. We report what we see, not what we expected. The table’s history: version 0 created it, then one MERGE per batch. Version 3 is the crashed batch 3, which had written silver; version 4 is the recovery run’s MERGE, with zero rows inserted and zero updated.

{{output 18-040}}

Time travel: claim 7, as of version 1, after the first batch: submitted, lsn 1,007. Now: paid. OPTIMIZE combined the history table’s two files into one. VACUUM, with zero hours retention, deleted 11 files that no current version needed: the files of earlier versions, including those just compacted. From now on, those old versions can’t be read: time travel and restore only reach as far back as retention allows.

## Reprocessing, backfills and reconciliation

### What to do when…

| What happened | What to do | Why it is safe |
|---|---|---|
| a batch crashed halfway | run the same batch again | progress is written last |
| a value in the source was wrong | the source sends a **new** event, with a new `lsn` | it is newer, so it wins; the history keeps both |
| a file was damaged, and is sent again | load that day again | events that were applied are skipped; only missing ones are new |
| silver had a mistake in its logic | build silver again from bronze | bronze keeps every event |
| a new table needs the past | backfill from bronze, by date | the events are complete |
| a bad batch reached silver | `RESTORE` both silver tables **and** `ops.applied_events` to the versions before it, and run again | the tables and the progress agree again |

Strategies for when things go wrong, and why each is safe in this design. A crash half way: run the same batch again; progress is written last, and the MERGEs are idempotent. A damaged file, re-sent: reload that day’s bronze; the events that were already applied are skipped, and the missing ones are applied.

Be careful with a corrected value under the old number. If the source changes an amount but keeps the same `lsn`, nothing happens: the event is in `ops.applied_events`, so it is skipped, and even without that, the merge only accepts a higher `lsn`. That is on purpose, because an `lsn` stands for one change, forever. A correction is a new change, and needs a new event with a new number.

And the other cases. A logic bug in silver: rebuild silver entirely from bronze, because bronze keeps every event. A new table needing history: backfill from bronze by date range. And a bad batch that already reached silver: restore the version before it, and re-run. Restore the current table, the history and the list of applied events together. If you restore only silver, the list still says “applied”, and the good events are never applied again. Every one of these depends on two decisions made earlier: keep the raw events, and make every write idempotent.

### Compare in three ways

| With the source | With a full calculation | For every batch |
|---|---|---|
| the living claims in silver and the source’s own snapshot | build both tables again from all events; the result must be identical | events, duplicates, applied, held and late, in `ops.cdc_batches` |

Reconciliation, three ways. Against the source: compare silver’s live claims with the source’s own snapshot, every column, in both directions, with except all. We do this after every batch. Against a full recompute: rebuild everything from all the events in one go, the simplest possible correct answer, and check the incremental result is identical. This is the most powerful test of an incremental pipeline. And per batch: record how many events arrived, were duplicates, were applied, held back or late, so any day can be explained later. Differences are fine, as long as each one is explained.
