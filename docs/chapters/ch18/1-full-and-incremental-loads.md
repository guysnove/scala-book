---
chapter: 18
lesson: 1
---

# Full and incremental loads

## Everything, or only what changed?

| Full load | Incremental load |
|---|---|
| copy everything, and replace the target | process only what changed since last time |
| simple, and repairs itself | fast and cheap |
| the cost grows with the table | the cost grows with the change |
| sees only the end of the day | must handle progress, order, duplicates and deletes |
| | small errors add up, unless you compare with the source |

Full loads copy everything and replace the target. They’re simple and self correcting: whatever went wrong yesterday is overwritten today. But their cost grows with the size of the table, not with the size of the change. 20 million claims, of which 10,000 changed today, means copying 20 million to learn about 10,000.

Incremental loads process only what changed, so their cost follows the change. The price is correctness work: you must track what you’ve processed, apply changes in order, handle duplicates and deletes. And because nothing overwrites yesterday’s mistakes, errors accumulate unless you reconcile. Most teams do both: incremental daily, with a periodic full comparison as a check.

## Five ways to find changes

| Way | How | Sees deletes? | Price |
|---|---|---|---|
| compare snapshots | today’s full copy with yesterday’s | yes | two full copies, one full comparison |
| high watermark | `updated_at > last value` | **no** | needs a time that you can trust |
| triggers | the database writes a table of changes | yes | extra work for the source |
| log-based CDC | read the transaction log, for example with Debezium | yes | every change, in order; needs access |
| table change feed | the change feed of Delta | yes | only for tables that you own |

Change data capture, CDC, is any way of finding what changed in a source. Snapshot diff compares today’s full copy with yesterday’s: it sees inserts, updates and deletes, but needs both copies and a full comparison. A high watermark reads rows whose `updated_at` is newer than last time: cheap, but it can’t see deletes, as Chapter 15 showed, and depends on a trustworthy timestamp. Triggers make the database write its own change table, at a cost to the source.

Log based CDC reads the database’s transaction log, as tools like Debezium do: every change, in commit order, with transaction boundaries. It’s the highest fidelity, and it’s what our synthetic feed imitates. And a table change feed, like Delta’s from Chapter 15, does the same between lakehouse tables. Log based tools are described here; our feed is a file that has the same shape.

## The source and its feed

{{output 18-005}}

`MakeSource` ran the simulated claims system for five days. Day 1: 20,000 new claims, delivered as 20,200 events, 200 of them duplicates. Then about 8,000 changes a day: new claims, status changes and voids. 4 November’s file carries the 200 late events from 2 November, and the rest of transaction tx 018054, split across two files. And each day’s snapshot: 20,000 claims, growing to 27,548.

{{output 18-006}}

An event: the log sequence number, the transaction id and size, the commit time, the operation, c for create, and the claim’s full row image. The two lines are in no particular order: lsn 12,000 before lsn 4,000. In our simulation the clock times within a day also aren’t in lsn order, a simplification of the generator; the lsn is the order we rely on, as real log based CDC does. From 4 November, events carry a new field: `denial_reason`, here MISSING INFO, on a denied claim. And the snapshot: the plain claims table, five columns, no change information at all.

## Snapshot-based change detection

### When you only have snapshots

Sometimes a source offers no change feed at all, just a full export every night. Then you detect changes by comparing two snapshots, key by key: missing yesterday means inserted, missing today means deleted, different content means updated. A hash of the non key columns makes comparing content cheap. It works with any source and sees deletes. But it needs two full copies and a full comparison every day, and it only sees the state at the end of each day: whatever happened in between is invisible.

{{output 18-008}}

`SnapshotDiff` compares 1 and 2 November with a full outer join on `claim_id` and a hash of the other columns. 2,000 inserts, 6,000 updates, 103 deletes, and 13,897 unchanged. All correct, from snapshots alone. The change feed for the same day, in 2 November’s file: 7,903 events, 200 fewer than the 8,103 committed, because those 200 were delivered late. A feed is more detailed than a snapshot, and also messier: what it says today isn’t the whole truth until the late events arrive. And a watermark on an `updated_at` column would have missed all 103 deletes.
