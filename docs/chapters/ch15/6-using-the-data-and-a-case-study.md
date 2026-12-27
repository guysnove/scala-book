---
chapter: 15
lesson: 6
---

# Using the data, and a case study

## Using what we ingested

### Metadata that is worth keeping

| Column or table | Answers the question | Here |
|---|---|---|
| `_source`, `_source_file` | Where did this row come from? | every bronze row |
| `_run_id`, `_ingested_at` | Which run brought it, and when? | every bronze row |
| list of files | Was this file loaded already? | `ops.files_ingested` |
| watermark | Where did the last run stop? | `ops.watermarks` |
| audit | What did each run read, write and reject? | `ops.ingestion_audit` |
| quarantine | What did we refuse, and why? | `ops.quarantine` |

Before we look at the results, a summary of the metadata the framework keeps. On every row: where it came from, which run brought it, and when. And four operational tables: which files were loaded, where each incremental source stopped, what every run did, and what was refused. Together they’re called operational metadata, and they’re what lets you answer questions about your data instead of guessing.

{{code 15/ingestion/src/main/scala/ingest/BronzeTour.scala 3-32}}

`BronzeTour` queries the results. Lineage: rows per source file and run. Bronze keeps every version it received, so the current state of each product is one QUALIFY away. And monitoring straight from the audit table: when did each source last succeed, how much did it load, and how often has it failed?

{{output 15-054}}

Lineage: 4,000 orders from each of the five files, every one traceable to its file and run. Only day 5 has promo codes: 400 of them. If a number looks wrong in a report next month, this is how you trace it back to the exact file. And the nested events, landed as they came: exploding the items array gives the most viewed products.

{{output 15-055}}

Products: 1,283 rows for 1,234 products: 49 extra versions, the products that changed. Product 25 has both: its October price, and its November price, from different runs. Product 26 changed only once. And the latest version per product: 1,234 current products. Bronze stores history; the next layer, silver, would keep just the current state, as we built in Chapter 13.

{{output 15-056}}

Monitoring from the audit table: the last successful run of each source, rows in the last run, rows in total, and failed runs: products, once, our deliberate crash. The source “returns” comes from one of the exercises. Alert when a source hasn’t succeeded for longer than expected, or when its volume suddenly drops to zero on a day it shouldn’t.

{{output 15-057}}

And bronze orders’ schema: the source’s six columns, the drifted promo code, and the framework’s four metadata columns.

### Ways to turn the page

| Style | Request | Watch out for |
|---|---|---|
| page number | `?page=7&page_size=100` | rows can move between pages while you read |
| offset and limit | `?offset=600&limit=100` | slow for large offsets; rows can move too |
| cursor | `?cursor=eyJpZCI6…`, from the last answer | you can’t jump ahead; save the cursor |
| link in the header | `Link: <…?page=8>; rel="next"` | follow it until there is no “next” |

Our API used page numbers. You’ll meet other styles. Offset and limit is similar, and slow for large offsets. Both can shift if records are added while you page through: sort by a stable key, or use a time window, as our updated since did. Cursor pagination returns an opaque token for the next page: robust, but you must store the cursor to resume. And some APIs put the next page’s URL in a Link header: just follow it until there’s no next. Read the API’s documentation, and test what happens when data changes mid-read.

### A checklist

| Before | During | After |
|---|---|---|
| Who owns the source? Format, size, how often? | Land the raw data. Declare the schema. | Write an audit row for every run. |
| How do you get access? | Quarantine, don’t drop. Metadata on every row. | Compare the counts. |
| What is the key? How do you learn about deletes? | Retry only where it is safe. Move the watermark last. | Warn about failures, delays and unusual amounts. Test the crash. |

To finish the technical part, a checklist. Before you build: talk to the source’s owner. Agree the format, schema, volume and timing; how credentials are issued; what the key is; and how deletes will be signaled. While ingesting: land raw data, use explicit schemas, quarantine instead of dropping, tag every row, retry only what’s safe, and move watermarks last. And afterwards: audit, reconcile, alert on failures, lateness and unusual volumes, test your recovery, and keep the raw data so any load can be replayed.

## Case study: a failed overnight batch

### Three banks, June 2012

On 17 June 2012, three British banks, RBS, `NatWest` and Ulster Bank, upgraded the software that processed updates to customers’ accounts overnight. The upgrade turned out to be incompatible with the previous version, and it was uninstalled without testing what that would do. The overnight processing failed, and the backlog affected over six and a half million customers for several weeks. In 2014, the regulators fined the banks £56 million in total, citing inadequate systems, controls and testing. This is the regulators’ published account.

| Know what was done | Make repeating safe | Test the crash |
|---|---|---|
| one audit row for each source and run | file lists, watermarks that move only after success, cleanup of failed runs | stop the program on purpose, as you did here; going back needs tests as well |

Our framework is tiny compared with a bank’s systems, but the lessons scale. Know exactly what was done: our audit table records every source in every run. Make re-runs safe: file manifests, watermarks that only move after success, and cleanup of failed runs, so that running again is always the right response. And test the failure path, not just the happy one: we crashed our pipeline on purpose and watched it recover. A rollback, or a recovery procedure, that has never been tested is a hope, not a plan.
