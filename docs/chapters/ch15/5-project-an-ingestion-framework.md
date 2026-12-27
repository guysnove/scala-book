---
chapter: 15
lesson: 5
---

# Project: an ingestion framework

## The same steps for every source

{{code 15/ingestion/src/main/scala/ingest/Framework.scala 49-79}}

The framework. `Framework.run` does the same steps for every source. It adds metadata columns to every row: the source, the run id, and the time of ingestion. File sources also add the source file. It writes to the source’s bronze table, and counts what it wrote itself: an empty write makes no Delta commit, so reading the latest history entry would report an older operation.

You saw that in Chapter 13. Rejected rows go to the quarantine table, loaded files to the file manifest, and the watermark moves forward, only now, after everything else succeeded. Finally, an audit row: SUCCEEDED with the counts, or, if anything threw an error, FAILED, with the message. One source failing doesn’t stop the others.

## Clean up after a failed run

{{code 15/ingestion/src/main/scala/ingest/Framework.scala 29-59}}

Before each run, recover looks for FAILED runs in the audit table, deletes any rows they left in bronze and quarantine, by run id, and marks them cleaned. Then the new run can simply try again. Run ids on every row are what make this cleanup precise.

{{code 15/ingestion/src/main/scala/ingest/Framework.scala 92-119}}

The order files source. A zip is unpacked entry by entry; other files are read by Spark, which decompresses gzip and bzip two. Schema drift: the header is read, agreed renames are applied, and new columns are noted. Values are converted with try functions, so a bad value becomes null instead of failing the job. And a row is bad if it couldn’t be parsed at all, or any required value is missing after conversion. Bad rows go to quarantine with the raw line.

{{code 15/ingestion/src/main/scala/ingest/Framework.scala 144-172}}

The API source lands pages into a folder named after the watermark window, so a crashed run resumes in the same folder. It calls `landAll` with `updated_since` set to the watermark, for incremental loads. And it reconciles: the number of records parsed must equal the total the API reported, or the run fails.

{{code 15/ingestion/src/main/scala/ingest/IngestAll.scala 7-37}}

`IngestAll` configures the five sources: a list of small objects. Adding a source is one line here, plus its class. A run recovers failed runs first, then runs every source with one run id. And the audit command reconciles the database tables: rows in the source now, against distinct keys in bronze.

## Where can a run crash?

| It crashes… | What is left | The next run |
|---|---|---|
| while fetching pages | some raw pages; the state file knows the last one | goes on after the last page |
| after writing bronze, before the audit row | rows with the run id, but no SUCCEEDED | is marked FAILED; its rows are deleted by run id |
| before the watermark moves | data is written, the watermark is still old | reads the same window again |
| after the watermark moved | everything is done | has nothing to do |

Before running it, think like an operator: where can a run crash, and what happens next? While fetching API pages: some pages have landed, and the state file says which, so the next run resumes. After writing bronze but before recording success: the rows carry the run id, the audit says FAILED, and recovery deletes them precisely. Before moving the watermark: the next run reads the same window again, so downstream steps must tolerate duplicates, which is why silver uses MERGE. After moving it: nothing to redo. Every crash point has a defined, tested recovery.

{{output 15-043}}

Run 1, with the API source told to crash after three pages. Credentials loaded, and printed only in redacted form. Orders: 20,002 lines read from five files in four formats; 20,000 written; two rejected. And the drift in day 5’s file was handled and logged: quantity renamed back to qty, and promo code added as a new column. Events: 3,000. Products: FAILED, the simulated crash. But the others carried on: customers and payments were fully extracted, and their watermarks set to the latest updated at values.

{{output 15-044}}

Run 2. First, recovery: the failed run’s partial output was removed. Orders and events: no new files, nothing to do. Products went on after page 3, through rate limits and the 503, and fetched the remaining ten pages: 1,234 products, reconciled with the API’s own total. Customers and payments: nothing newer than their watermarks.

{{output 15-045}}

Then the sources change: 50 customers updated, 30 inserted, ten deleted; 500 payments refunded and 4000 new; and 49 products change in the API.

{{output 15-046}}

Run 3, incremental everywhere. Products: one page, 49 changed products, using `updated_since`. Customers: 80 rows, the 50 updated and 30 new. Payments: 4,500, the refunds and new ones. And every watermark moved forward. Notice what’s missing: the ten deleted customers. A watermark can’t see them.

{{output 15-047}}

Run 4, immediately after: zero everywhere, and the watermarks stay where they are. Running a pipeline twice must never duplicate data. Ours is idempotent.

{{output 15-048}}

The audit table: one row per source per run, with what was read, written and rejected, and the watermark before and after. Here are runs 1 and 2: the failed products row from run 1 is there, and run 2’s successful retry.

{{output 15-049}}

And runs 3 and 4: the incremental loads moving every watermark forward, then a run with nothing to do. With this table you can always answer the question: what happened last night?

{{output 15-050}}

The quarantine: two order lines, one with an impossible timestamp and the word two as a quantity, one that isn’t an order at all, kept with the raw text for someone to fix. And reconciliation against the database. Payments: 24,000 in the source, 24,000 keys in bronze. Customers: 2,020 in the source, but 2,030 in bronze: ten customers exist in bronze but no longer in the source. Those are exactly the ten deletes the watermark missed. Reconciliation found them.

{{output 15-051}}

And the raw API pages in the landing zone: one folder per watermark window: the full load, with its 13 pages and a state file saying 13; then the window from October, and the window from 6 November. Every byte the API sent us is kept, so any of these loads can be replayed without calling the API again.
