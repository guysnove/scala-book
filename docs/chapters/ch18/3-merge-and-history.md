---
chapter: 18
lesson: 3
---

# MERGE, and history

## MERGE and upserts

### Ways to update or insert

| Way | Good for | Watch out |
|---|---|---|
| only append | lists of events (bronze) | readers must find the latest |
| replace a partition | facts by date (Chapter 17) | the partition must be complete |
| `MERGE`, update always | simple updates | an old change can overwrite a new one |
| `MERGE` with a guard | feeds in the wrong order | update only if `s.lsn > t.lsn` |
| delete and insert | building some keys again | two commits, unless it is one `MERGE` |

Upsert means update if it exists, insert if it doesn’t. There are several strategies. Append only, for event logs like bronze: readers must find the latest themselves. Overwrite a partition, as Chapter 17’s gold tables did. MERGE that updates whatever matches: simple, and wrong for change feeds, because a late, older change would overwrite a newer one.

So MERGE with a guard: update only if the incoming change’s lsn is greater than the one in the table. That makes MERGE both order safe and idempotent: applying the same change twice does nothing the second time. And delete plus insert, for rebuilding sets of keys, which should be one MERGE, not two commits, so readers never see the gap.

{{sim cdcorder}}

### Can every write run twice?

| Write | It can run twice, because… |
|---|---|
| `bronze.cdc_events` | loading a day again replaces that day |
| `silver.claims_current` | the guard `s.lsn > t.lsn`: the same change does nothing the second time |
| `silver.claims_history` | each version has the key `claim_id` + `lsn`, so it is inserted once |
| `ops.applied_events` | it is written last; a new run applies only what isn’t recorded |
| `ops.cdc_batches` | it only grows: two runs give two rows, and that is the truth |

For each table, ask why it is safe to write twice. Bronze: `replaceWhere` on the file day. Current: the lsn guard. History: the version’s key is the claim and the change that created it. Progress: written last. And the batch log is append only on purpose: if a batch ran twice, two rows is the honest record. When you design a pipeline, write this table for it. Any write you can’t explain this way is a duplicate waiting to happen.

### The current state

{{code 18/claims-cdc/src/main/scala/cdc/ClaimsCdc.scala 55-78}}

The current state table. First, a deliberate setting: allow MERGE to evolve the schema, so when the source adds `denial_reason`, the table gains the column. It’s off by default, and should be: turn it on where you mean it. The latest ready change per claim, with `is_deleted` set for delete events. And the MERGE. Matched, and the incoming lsn is greater: update everything. Not matched: insert. A matched change with an equal or older lsn falls through and does nothing. We count those first, as skipped, so the output says how many changes were already superseded.

### Why deleted claims stay

Notice we never delete rows from the current table. A deleted claim stays, marked `is_deleted = true`. Why? Because of late changes. If we removed the row, a late update for that claim, older than the delete, would find no match, and be inserted: the voided claim comes back to life. The tombstone keeps the delete’s lsn, so the guard rejects anything older. Readers simply filter on not deleted, and a periodic job can purge old tombstones once no late data can arrive.

## SCD type 1 and type 2

### Two tables from the same changes

| `claims_current` (type 1) | `claims_history` (type 2) |
|---|---|
| one row for each claim: the latest state | one row for each change: every version |
| newer changes overwrite it | `valid_from`, `valid_to`, `is_current` |
| What is true now? | What was true on that day? |
| small, and fast to query | grows with every change |

From the same stream of changes we maintain two tables, the slowly changing dimension types from Chapter 14. Type one, claims current: one row per claim, overwritten, answering what’s true now. Type two, claims history: one row per change, each valid from its commit time until the next change, answering what was true on any date: the claim’s status at month end, or how long it took to be paid. Here the versions come straight from the source’s changes, so history is exact, not sampled once a day.

### The history

{{code 18/claims-cdc/src/main/scala/cdc/ClaimsCdc.scala 79-86}}

History. Which claims did this batch touch? For those, take every change we know: already applied, plus ready now. Compute all their versions again with the versions function. Recomputing a claim’s whole chain, instead of just closing the last version, is what lets a late change land in the middle. Then one MERGE on `claim_id` and lsn, so a version is identified by the change that created it. Matched, with a different `valid_to`: update `valid_to` and `is_current`; that’s a version being closed, or re-split by a late change.

Not matched: insert. One MERGE is one atomic commit: readers never see a half updated history. Then a crash point, for practice: the simulated failure happens after silver is written, but before progress is recorded. And last, progress: the applied lsns go into `ops.applied_events`. Written last, on purpose. If anything before this fails, those changes are still pending next time, and because both MERGEs are idempotent, applying them again is harmless.
