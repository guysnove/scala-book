---
chapter: 15
lesson: 1
---

# The sources, and the architecture

## The sources

### Passwords never go into the code

{{code 15/ingestion/scripts/make-local-secrets.sh 1-12}}

The sources need a database password and an API token. They are never written in the code or committed to git. This script generates random ones for our local sources into a file called `local.env`. The file can be read only by its owner, and is listed in `.gitignore`. In production, the same environment variables would be filled from a secret store, like Azure Key Vault or AWS Secrets Manager.

{{code 15/ingestion/src/main/scala/ingest/Secrets.scala 1-9}}

In Scala, `Secrets.get` reads an environment variable, and stops with a clear message if it’s missing. And redact shows that a secret is present without revealing it, so it’s safe to print in logs.

{{output 15-005}}

The script ran; here’s the file with its values masked, and the line in `.gitignore` that keeps it out of version control. If a secret ever reaches git, consider it leaked: rotate it, don’t just delete the commit.

### Make the sources

{{code 15/ingestion/src/main/scala/ingest/MakeSources.scala 22-51}}

`MakeSources` creates a synthetic online shop’s sources. Order files for five days: day 2 compressed with gzip, day 3 with bzip2, day 4 as a zip archive holding two files, one per store, and day 5 with schema drift: the source system renamed qty to quantity and added a promo code column; and two broken lines. And an H2 database, created with the credentials from the environment, holding customers and payments, each with an `updated_at` column.

{{output 15-007}}

Five order files, one events file, and the database: 2,000 customers and 20,000 payments. Note how the password is printed: redacted.

{{output 15-008}}

The file sizes: the gzip and bzip2 files are a quarter and a sixth of the plain CSV. `zcat` decompresses gzip on the fly: the same CSV inside. `unzip` lists the zip’s two entries. Day 5’s header has quantity and promo code, and here are its two broken lines: an impossible time with the word two as a quantity, and a line that isn’t an order at all. And one event: nested JSON with a customer object and an array of items.

## Ingestion architecture

### Where loading fits in

{{diagram 15-009}}

There are four kinds of sources: files, APIs, databases, and change streams. Raw data first lands as it was received, and is never modified: if anything goes wrong later, you can always reprocess from the landing zone. Our API pages land here as JSON files. A framework applies the same rules to every source: schemas, drift, bad records, watermarks, retries. Its outputs: bronze tables, with metadata columns on every row; and operational tables, recording what each run did. The point of a framework is consistency: a new source is a few dozen lines, and gets audit, quarantine and recovery for free.

### Batch or streaming?

| Batch | Streaming |
|---|---|
| runs on a schedule: every hour, every day | runs all the time, or in very small batches |
| reads what is new since the last run | reacts to new files, messages and events |
| easy to understand, repeat and check | remembers its progress in a checkpoint |
| results after minutes to hours | results after seconds |
| most loading is batch | needs more care (Chapter 23) |

Batch or streaming? Batch ingestion runs on a schedule and reads what’s new since the last run. It’s simple to reason about, to retry, and to audit, and most ingestion is batch. Streaming runs continuously, reacting to new files or messages within seconds, and keeps its progress in a checkpoint. We’ll use Spark’s streaming engine for arriving files in this chapter; Chapter 23 goes deep into streaming.

### What is new since last time?

| Way | How | What it misses |
|---|---|---|
| full reload | read everything, every time | nothing, but it gets slow and costly |
| list of files | remember which files were loaded | a file that is sent again with the same name |
| high watermark | `WHERE updated_at > last value` | deletes; rows that are saved late with an old time |
| change data capture | read the database’s own list of changes | nothing, but you need access to that list |
| filter of the API | `?updated_since=…`, if the API has it | whatever the API gets wrong |

The central question of ingestion: what’s new since last time? A full reload reads everything every time: simple, but it doesn’t scale. For files, keep a manifest of files already loaded. For tables, a high watermark: remember the largest `updated_at` value, and next time ask only for rows after it. Change Data Capture reads every change, including deletes, from the database’s own log. And many APIs offer an updated since filter. We’ll use all of these.

### Fetch, or receive?

| Pull: we fetch | Push: they send |
|---|---|
| call the API, query the database, list the folder | the source sends files or messages |
| we choose the time, and can try again | messages wait in a queue, such as Kafka, until we read them |
| we must know what is new | we read them with a stream (Chapter 23) |

One more distinction. Pull ingestion means we go and fetch: call the API, query the database, list the folder. We control timing and retries, and we must work out what’s new. Everything in this chapter’s framework is pull. Push means the source sends to us: it drops files, calls a webhook, or publishes messages to a queue such as Kafka, Azure Event Hubs or Amazon Kinesis. A queue keeps messages until consumers read them, which decouples the two sides. That’s the world of streaming, in Chapter 23.
