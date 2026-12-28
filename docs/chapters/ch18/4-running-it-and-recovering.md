---
chapter: 18
lesson: 4
---

# Running it, and recovering

## Running the incremental pipeline

{{output 18-021}}

Batch 1. 20,200 events in the file, 200 duplicates; 20,000 ready. Current: 20,000 inserted. History: 20,000 first versions. Progress recorded. And the reconciliation with the source’s snapshot of 1 November: 20,000 claims each side, no differences. MATCH.

{{output 18-022}}

Batch 2. 7,636 ready, and 267 held back: they belong to transactions whose other events are among the 200 delivered late. Applying half a transaction would create a state the source never had, so they wait. Current: 1,884 inserted, 5,752 updated. History: as many new versions, and the same number of earlier versions closed. And the reconciliation says DIFFERENT: 461 rows only in the source, 351 only in silver. That’s not a bug: it’s exactly the changes we haven’t received yet, or are holding back. A difference is fine; an unexplained difference is not.

### Compare with the source

{{code 18/claims-cdc/src/main/scala/cdc/ClaimsCdc.scala 85-87}}

The reconciliation: the source’s snapshot for that day, `claim_id`, status and amount; silver’s live claims, not deleted, the same columns; and `EXCEPT ALL` in both directions. Rows only in the source are changes we’re missing; rows only in silver are states the source has moved past. Both should be zero once everything has arrived.

## Recovering from an interrupted batch

### When a batch stops in the middle

Recovery. Our batch writes three tables: current, history and progress. Delta makes each write atomic, all-or-nothing, but it can’t commit several tables together in one transaction. So the design does two things: it orders the writes, silver first and progress last; and it makes every write idempotent. If the batch stops between them, the changes still count as pending, and the next run applies them again with no effect on the data. To test this, batch 3 is crashed on purpose, right after silver is written.

{{output 18-025}}

Batch 3, with the crash flag. 8,109 ready; 268 held back, the 267 from before, plus the first event of the transaction split across files. Current and history were both written. Then the crash: no progress line, and sbt reports the program’s exit code, one. Silver now contains the changes of 3 November, but nothing records that they were applied.

{{output 18-026}}

The same command, without the flag. The same 8,109 are ready, because progress wasn’t recorded. Current: inserted zero, updated zero, skipped all 8,109: each already there, with an equal lsn, so the guard ignored them. History: zero inserted, zero updated, because every version matched on claim and lsn with the same validity. The data didn’t change at all. Then progress was recorded. Recovery was: run it again.

{{output 18-027}}

And once more: ready to apply, zero. Nothing to apply. A scheduler that retries a finished batch does no harm either.
