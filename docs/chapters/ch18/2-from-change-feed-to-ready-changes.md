---
chapter: 18
lesson: 2
---

# From change feed to ready changes

## What a change feed really looks like

### Five problems of every change feed

| Problem | What happens | Our rule |
|---|---|---|
| duplicates | a change is sent twice | the `lsn` identifies a change: keep one |
| order | files and retries mix up the order | order by `lsn`, never by the place in the file |
| transactions | the changes of one transaction arrive in two files | apply a transaction only when it is complete |
| late changes | a change arrives after newer ones | current table: ignore it; history: put it in its place |
| new columns | the source adds a column | let bronze and silver grow, on purpose |

Change feeds look simple: a list of changes. In practice every feed has five problems. Duplicates: most delivery systems guarantee at least once, not exactly once, so after a retry the same change arrives twice. Ordering: files, partitions and retries scramble the order changes arrive in. Transactions: the source committed several changes together, but they arrive in different deliveries. Late records: a change turns up after newer changes to the same record were already applied. And schema changes: the source adds a column. Our generator plants all five, on purpose, and the pipeline has one rule for each.

### A claims system with a log

{{code 18/claims-cdc/src/main/scala/cdc/MakeSource.scala 31-60}}

`MakeSource` simulates the claims database in plain Scala, as one ordered log. Each day, besides new claims, 6,000 claims move through their life: submitted to adjudicated, sometimes with a reduced amount; adjudicated to paid or, one in five, denied; and occasionally a late correction to a paid amount. And up to 150 claims are voided: deleted.

Changes are committed in transactions of one to three events. Each event gets the next log sequence number, the transaction’s id and size, and the commit time. And at the end of each day, a full snapshot of the claims table, as the source sees it. We’ll use these to check our work.

### Deliver it badly, on purpose

{{code 18/claims-cdc/src/main/scala/cdc/MakeSource.scala 62-80}}

Then delivery, with the problems. 200 events from 2 November are delivered late, in 4 November’s file. The last transaction with several events on 3 November is split: its first event is in the file of that day, and the rest in the file of 4 November. About 1% of each file’s events are delivered twice. And each file is shuffled, so the order of lines means nothing.

## From events to ready changes

### Three clocks

| Clock | Example | Use it for |
|---|---|---|
| log sequence number (`lsn`) | 24102 | the order of changes: each number exists only once |
| commit time | 2026-11-02 16:32 | when it became true in the source |
| arrival time | the file of 4 November | how late it was |

Event ordering needs a clock, and a change feed has three. The log sequence number: assigned by the database as it commits, unique and strictly increasing. Use it to order changes. The commit time says when a change became true in the source: use it for history’s valid from and valid to. Two changes can share a commit time; they can never share an lsn. And arrival or processing time: when it reached us. Never use it to decide which change is newer, but do record it: it’s how you measure lateness and freshness, and audit what each batch did.

### Small functions for the hard part

{{code 18/claims-cdc/src/main/scala/cdc/Cdc.scala 1-28}}

The core logic lives in an object called Cdc, as plain DataFrame functions, so it can be tested on tiny inputs. dedupe: the lsn identifies a change, so drop duplicates on lsn. `completeTxns`: group all events by transaction, and keep the transactions where the number arrived equals the transaction’s size. `latestPerClaim`: number each claim’s changes by lsn, newest first, and keep the first.

Never trust file order. And versions, for history: each change is a version, valid from its commit time until the next change of the same claim, found with lead over the claim’s changes ordered by lsn. The last one is current. A delete is a version too, marked deleted.

### From the file to “ready”

{{code 18/claims-cdc/src/main/scala/cdc/ClaimsCdc.scala 24-54}}

The pipeline’s first step. Read the day’s file with every value as text, then cast: lsn to a long, amount to an exact decimal. Reading the text and casting straight to a decimal keeps money exact, without passing through floating point numbers, which can’t represent most cents exactly. Write it to bronze, replacing that file day’s rows if it’s loaded again, with `mergeSchema`: if the source adds a column, bronze gains it instead of failing.

That’s a deliberate choice for bronze, whose job is to keep what arrived. Then what’s ready: all events de-duplicated; minus those already applied, recorded in `ops.applied_events`; and only those in complete transactions. Notice this isn’t a watermark on lsn: a late event has a lower lsn than things already applied, and a watermark would skip it forever. We track the set of applied changes instead.
