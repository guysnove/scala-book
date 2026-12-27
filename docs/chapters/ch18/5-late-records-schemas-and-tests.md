---
chapter: 18
lesson: 5
---

# Late records, schemas and tests

## Late records and historical correction

### A late change belongs in the middle

| Before batch 4 | valid from | valid to |
|---|---|---|
| SUBMITTED (`lsn` 1095) | 1 Nov 08:58 | 3 Nov 07:51 |
| DENIED (`lsn` 33674) | 3 Nov 07:51 | now |

| After batch 4 | valid from | valid to |
|---|---|---|
| SUBMITTED (`lsn` 1095) | 1 Nov 08:58 | **2 Nov 16:32** |
| **ADJUDICATED (`lsn` 24102)** | 2 Nov 16:32 | 3 Nov 07:51 |
| DENIED (`lsn` 33674) | 3 Nov 07:51 | now |

Take claim CL0000095. It was submitted on 1 November. On 2 November it was adjudicated: lsn 24,102. But that event was among the 200 delivered late. On 3 November it was denied. So after batch 3, our history has only two versions: submitted, then denied, with submitted apparently lasting two days. When batch 4 brings the late change, history must be corrected: the adjudicated version is inserted between them, and the `valid_to` of the submitted version is moved back to 2 November, 16:32.

The current state is untouched: denied is newer than the late change, so the guard skips it. That’s the difference between the two tables: current ignores old news, history files it in the right place.

{{output 18-029}}

Batch 4. First: schema evolution: bronze gained `denial_reason`. Then 467 late changes: the 200 delivered late, plus the 267 held back with them. The split transaction is now complete too, so nothing is held back. Current: 105 skipped, because newer changes to those claims were already applied. History: 8,211 versions inserted, and 6,007 updated: versions closed by newer changes, and versions re-split around late ones. And the reconciliation: MATCH. Everything the source sent has now arrived, and silver equals the source’s snapshot exactly.

{{output 18-030}}

And the claim’s history, from the table. Submitted, valid until 2 November, 16:32; adjudicated, from then until 3 November; denied, current. `denial_reason` is null: this claim was denied on 3 November, before the source started sending that column.

{{output 18-032}}

Batch 5: an ordinary day. 72 duplicates removed, 7,266 applied, nothing held or late, and a MATCH with the source.

## Schema evolution

### New columns, on purpose

| Where | Setting | Effect |
|---|---|---|
| bronze | `mergeSchema` | new columns are added; old rows get null |
| silver (`MERGE`) | `schema.autoMerge.enabled` | the new column goes through |
| readers | they name their columns | nothing changes for them |
| **not** allowed | new names, other types | it fails: a person must decide (Chapter 16) |

Schema evolution, deliberately. Bronze’s write allows new columns with `mergeSchema`: older rows simply have null. Silver’s MERGE allows them with `autoMerge`, so update set star and insert star carry the new column through. Readers that list columns explicitly, as reports should, are unaffected by an added column. And what we did not allow: renames and type changes. Those still fail, and need a decision and a new contract version, as in Chapter 16. Adding is easy to accept automatically; changing is not.

## Testing incremental pipelines

### Test the cases that break it

{{code 18/claims-cdc/src/test/scala/cdc/CdcSpec.scala 8-31}}

Testing incremental pipelines starts with the cases that break them, on tiny hand made events. A change delivered twice counts once. The latest change wins by lsn, whatever the file order: three events for claim A, listed in the wrong order, and PAID must win. An incomplete transaction is held back: t1 says it has two events, only one arrived. And a late change lands in history by lsn and splits the version around it: the expected valid to values are written out exactly.

{{output 18-034}}

Four tests, all passing, in seconds.

### The strongest test

{{output 18-035}}

And the strongest test: Verify recomputes the current state and the whole history from all events in one go, the simplest possible correct answer, and compares it with what five incremental batches, a crash and a recovery built. Current: 28,000 rows each, zero differences either way. History: 51,222 versions each, zero differences. The incremental pipeline, out of order data and all, produced exactly the full answer.

{{output 18-036}}

And the batch log, per day: events, duplicates, applied, held and late, and what each table did. Batch 3 shows zeros: the row recorded by the recovery run, whose MERGEs changed nothing because the crashed run had already written them. That’s the record an operator reads, and it explains every difference we saw along the way.
