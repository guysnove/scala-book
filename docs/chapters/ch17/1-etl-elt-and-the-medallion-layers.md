---
chapter: 17
lesson: 1
---

# ETL, ELT and the medallion layers

## ETL and ELT

### Transform first, or load first?

| ETL: transform, then load | ELT: load, then transform |
|---|---|
| a separate program transforms the data first | the raw data is loaded first, as it is |
| only the clean result is loaded | the transformation runs inside the platform, often in SQL |
| less storage, but the raw data is often thrown away | the raw data stays: anything can be made again later |
| common when warehouses were small and costly | fits cheap storage and flexible computing power |

ETL and ELT: the same three letters in a different order. ETL, extract, transform, load: data is transformed in a separate engine before it reaches the warehouse, and only the curated result is loaded. It saves storage, and it was the norm when warehouse computing was scarce and expensive. ELT: extract, load, then transform. Raw data is loaded first, unchanged, and transformed inside the platform, often in SQL.

The raw history stays available, so when a rule changes or a bug is found, you can re-derive everything. Cheap storage and elastic compute made this the common choice today. On a lakehouse the line blurs: Spark does both. What really differs is whether you keep the raw data, and where the transformation logic lives.

### Do it both ways

{{code 17/pipeline/src/main/scala/etl/EtlVsElt.scala 9-39}}

`EtlVsElt` does one transformation both ways, on the first day’s file. ETL: read the file, transform it with the DataFrame API, trimming, upper casing, computing the amount, removing duplicates, and load only the curated result. ELT: load the raw file into a table as it is. Then transform where the data now lives, with SQL: CREATE TABLE AS SELECT, with a window to keep one row per transaction.

{{output 17-005}}

Both produce 6,150 transactions, with the same total, 234,335.04. The times mostly reflect start up costs on a busy two core machine, such as the first table write initializing the catalog; don’t read performance into them. The real difference is in the last row: ELT kept the raw table, 6,180 rows including the duplicates. If tomorrow we find the amount rule was wrong, ELT can recompute from raw; ETL would have to extract again, if the source still has the data. Our pipeline is ELT shaped: bronze is the raw copy.

## Pipeline architecture

### The parts of a data pipeline

| Part | What it does |
|---|---|
| sources and loading | files, APIs, databases, events → landing zone (Chapter 15) |
| storage layers | bronze, silver and gold tables |
| processing | steps: each has clear inputs, one output table, and one job |
| orchestration | order, schedule, trying again, backfills |
| operational records | runs, audit, lineage, quality (Chapter 16) |
| serving | reports, APIs, machine learning, exports |

Pipeline architecture is the set of parts every pipeline has, whatever the tools. Sources and ingestion bring data in, as in Chapter 15. Storage layers hold it at increasing levels of refinement. Processing transforms it, in steps; each step reads defined inputs and writes one output. Orchestration decides what runs, in what order, when, and what happens on failure. Operations metadata records what happened: runs, audit, lineage, and the quality metrics from Chapter 16. And serving delivers the result to people and systems. In this chapter we build all of these except serving, in about 500 lines of Scala, so you can see each part clearly.

### Batch and streaming

|  | Batch | Streaming |
|---|---|---|
| unit of work | something with an end: the file of a day | a flow of events without an end |
| delay | minutes to hours | seconds |
| do it again | run the date again: simple | replay from a log: harder |
| cost and effort | lower; easy to test | higher; state, order, no duplicates |
| typical use | finance, reports, most analysis | warnings, fraud, live dashboards |
| together | “Lambda”: both ways, then merged | “Kappa”: one stream; replay it for history |

Batch or streaming? A batch pipeline processes a bounded set of data: one day’s file, or a range of dates. A streaming pipeline processes an unbounded flow of events as they arrive. Streaming wins on latency: seconds instead of hours. Batch wins on simplicity: re-running a date is easy, testing is easy, and it’s cheaper. Streaming adds state, event ordering, and exactly once guarantees to think about.

So most analytics is batch, and streaming is chosen when the business needs seconds: fraud, alerts, live operations. Two classic architectures combine them. Lambda runs a batch path and a streaming path side by side and merges the results; Kappa uses one streaming path and replays the log for history. These two are described here, not built; Structured Streaming, which we used in Chapter 15, gets its own chapter later. Our project is batch.

## The medallion architecture

### Bronze, silver, gold

{{diagram 17-008}}

The medallion architecture organizes a lakehouse into three layers. Bronze is raw: data exactly as it was delivered, every column kept as text, with audit columns saying where and when it came from. It’s never edited, only replaced by re-loading the same batch. Bronze is your insurance: anything downstream can be rebuilt from it. Silver is clean: typed, validated, de-duplicated, with codes made consistent, and one row per business entity, here one per transaction.

It’s the reusable, trustworthy version of the data. Gold is curated for a purpose: aggregates, data marts, the star schemas of Chapter 14, features for machine learning. Gold is always recomputable from silver. The names vary between companies, raw, staged, curated, but the idea of increasing refinement with a clear contract at each layer is the same.

### What each layer promises

| Layer | Who reads it | How we write it | Can be made again from |
|---|---|---|---|
| bronze | data engineers, auditors | replace the partition of one batch date | the landing files |
| silver | engineers, analysts, data scientists | `MERGE` by key | bronze |
| gold | reports and applications | replace the event dates that changed | silver |

Each layer makes promises to its readers. Bronze is for engineers and auditors; we replace one batch date’s partition at a time. Silver is for everyone building on the data; we merge by key, inserting new transactions and updating changed ones. Gold is for reports and applications; we replace only the event date partitions that changed. And the last column is the key to reliability: every layer can be rebuilt from the one before. That’s what makes reprocessing and backfills possible.
