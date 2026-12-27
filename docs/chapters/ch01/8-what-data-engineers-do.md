---
chapter: 1
lesson: 8
---

# What data engineers do

## What data engineering is

### Data engineering, defined

<p class="key">Building and running the systems that move data from where it’s created to where it’s used: correct, on time, and at any scale.</p>

We’ve now got all the pieces to define the job. Data engineering is building and running the systems that move data from where it’s created to where it’s used: correct, on time, and at any scale. It’s a team sport. Analysts build reports and dashboards; data scientists build models that predict things. Both ask questions of data. The data engineer makes sure there’s trustworthy data to ask, every day, without anyone having to think about it. When it works, nobody notices. When it breaks, everybody does.

### A data pipeline

{{diagram 01-074}}

The main thing data engineers build is a pipeline: a series of steps that data flows through, automatically, like water through pipes. It starts at the sources: tills, mobile apps, operational databases, files from partners, streams of events. Ingest copies the data in, unchanged, so you always have the original to go back to. Transform cleans and validates it, joins it with other data, and summarizes it. Store writes the results into tables designed for analysis. And serve makes them available: reports, dashboards, machine learning, other applications. Northwind’s pipeline, later in this chapter, does all five steps on a million sales.

### ETL and ELT

<div class="cards"><div><h4>ETL — Extract, Transform, Load</h4><ul><li>transform before loading</li><li>only clean data reaches the warehouse</li><li>the classic approach (storage was expensive)</li><li>harder to re-process: the raw data is gone</li></ul></div><div><h4>ELT — Extract, Load, Transform</h4><ul><li>load raw data first, transform inside the platform</li><li>raw data is kept, cheaply</li><li>re-run transformations when rules change</li><li>the usual approach on Spark and Databricks</li></ul></div></div>

Two acronyms you’ll hear constantly. ETL: extract, transform, load. Take data out of the source, clean and reshape it on the way, and load only the finished result into the warehouse. That was the classic approach when storage was expensive. Its weakness: the raw data is gone, so if a rule was wrong, you can’t easily redo it. ELT: extract, load, transform.

Load the raw data first, as it is, into cheap storage, and transform it inside the platform. Keeping the raw data means you can re-run the transformations whenever the business rules change, or a bug is found. Modern platforms like Spark and Databricks mostly work this way, and so does our pipeline. In practice, people say ETL for both, so don’t be confused when they do.

### Batch and streaming

<div class="cards"><div><h4>Batch</h4><ul><li>process a chunk at a time</li><li>“every night, load yesterday’s sales”</li><li>simple, cheap, easy to re-run</li><li>results are hours old</li></ul></div><div><h4>Streaming</h4><ul><li>process each event as it arrives</li><li>“flag a suspicious card payment now”</li><li>results in seconds</li><li>harder: late, duplicate, out-of-order events</li></ul></div></div>

Another big choice: batch or streaming. Batch processing handles data in chunks: every night, load yesterday’s sales. It’s simple, cheap, and easy to rerun if something fails. The price is freshness: the numbers are hours old. Streaming processes each event as it arrives: flag a suspicious card payment within seconds, update stock as items are sold. Fresh results, but harder engineering: events arrive late, twice, or out of order, and the system never stops. Part 4 of the book, with Kafka and Spark Structured Streaming, is all about doing that properly. Many companies use both.

### Which one? Let the business decide

| Question the business asks | How fresh must it be? | Choice |
|---|---|---|
| How much did each region sell last week? | a day old is fine | batch |
| Should we block this card payment? | under a second | streaming |
| Which products are running out on the shelf right now? | minutes | streaming (or frequent micro-batches) |
| Monthly insurance claims report for the regulator | monthly | batch |

How do you choose? Not by what’s fashionable: by asking how fresh the answer must be. Last week’s revenue by region: a day old is fine. Batch. Should we block this card payment? It must be decided in under a second. Streaming. Which shelves are running empty? Minutes matter: streaming, or small batches every few minutes. And a monthly report for a regulator is batch. Streaming costs more to build and run, so use it where freshness pays for itself.

### Before any code: turn the question into a specification

1. What exactly is “revenue”? Before or after VAT? Refunds? Discounts?
2. What’s the grain: one row per day per region? per store? per hour?
3. How fresh: by 6 a.m. every day? every 5 minutes?
4. Which sources, and who owns them? What if a file is late or missing?
5. What happens to bad rows — and who looks at them?
6. How will we know it’s right? (reconcile with finance, test cases)

Here’s a habit that separates good data engineers from average ones: before writing any code, turn the business question into a specification. The manager asks for revenue by region per day. Sounds clear. But what exactly is revenue? Before or after VAT? Are refunds subtracted? What about discounts? Ask, and write the answer down. What’s the grain, meaning, what does one row of the result represent? One day per region? Per store? Per hour? And how fresh must it be: ready by six in the morning, or updated every five minutes?

Which sources does it come from, and who owns them? What should happen when a file is late, or never arrives? What happens to bad rows, and who looks at them? And finally: how will we know it’s right? Agree a check with the business, like reconciling with the finance team’s figures, and some test cases. 20 minutes of questions can save weeks of rework. Our Northwind pipeline answers these questions in simple ways; the capstone project starts with a full specification.

### Data quality: six questions to ask of any data

| Dimension | The question | Northwind’s rule |
|---|---|---|
| Completeness | is anything missing that must be there? | every sale has a store |
| Validity | does each value make sense? | quantity > 0; time is a real time |
| Uniqueness | is anything counted twice? | one row per transaction_id |
| Consistency | do related data agree? | every store_id exists in the stores table |
| Timeliness | did it arrive when needed? | yesterday’s file is there by 6 a.m. |
| Accuracy | does it match reality? | daily totals reconcile with the bank |

We keep saying trustworthy data. What does that actually mean? Data quality is usually described with a handful of dimensions. Six questions you can ask of any data. Completeness: is anything missing that must be there? For Northwind: every sale must have a store. Validity: does each value make sense? A quantity must be positive, and a time must be a real time. Uniqueness: is anything counted twice? One row per transaction id.

Consistency: do related data agree? Every store id in a sale must exist in the stores table. Timeliness: did the data arrive when it was needed? Yesterday’s file must be there before the morning report runs. And accuracy: does it match reality? The hardest one, usually checked against an independent source, like reconciling daily totals with the money the bank received. Our pipeline checks the first three in this chapter. Chapter 16 builds a proper data quality framework, with all six.

### Who does what in a data team

| Role | Mainly does | Uses the data engineer’s work by... |
|---|---|---|
| Data engineer | builds and runs pipelines and platforms | — (builds it) |
| Analytics engineer | models clean data into business tables, often in SQL | building gold tables on silver |
| Data analyst | reports, dashboards, answering business questions | querying gold tables |
| Data scientist / ML engineer | statistical models and machine learning | training models on silver and gold |
| Platform / cloud engineer | networks, security, infrastructure | providing the environment pipelines run in |

Data engineers work with several other roles, and job titles vary between companies, so here’s a rough map. The data engineer builds and runs the pipelines and the platform. Analytics engineers turn clean data into business tables, often in SQL. Data analysts build reports and answer business questions. Data scientists and machine learning engineers build models.

Both depend completely on the data engineer’s tables being right. And platform or cloud engineers provide the networks, security and infrastructure the pipelines run on. In small companies, one person does several of these jobs. This book gives you the data engineer’s skills, with enough of the others to work well alongside them.

{{ask 01-081}}

## Warehouses, lakes and lakehouses

### Where analytical data lives

<div class="cards"><div><h4>Data warehouse</h4><p>A database built for analysis. Clean, structured tables with strict schemas, fast SQL. Storage and compute often tied together; structured data only.</p></div><div><h4>Data lake</h4><p>Cheap storage holding files of any kind — CSV, JSON, images — in their raw form. Flexible and huge, but easily becomes a “data swamp”: no rules, no updates, no trust.</p></div><div><h4>Lakehouse</h4><p>Files in cheap lake storage, plus a table layer (like Delta Lake) that adds schemas, safe updates, history and fast queries.</p></div></div>

Where does analytical data live? Three answers, in historical order. First, the data warehouse: a database built for analysis. Clean, structured tables, strict schemas, and very fast SQL. Its limits: it’s expensive at huge sizes, and it only really handles structured data. Second, the data lake: very cheap storage, such as Azure Data Lake Storage, that holds files of any kind, in their raw form. Flexible and practically unlimited. But files alone have no schema, no safe way to update a record, and no way to know whether a half written file is complete.

Many lakes became what people call data swamps: lots of data, no trust. Third, the lakehouse: keep the files in cheap lake storage, and add a table layer on top that brings the warehouse’s guarantees. Schemas, safe updates, history, fast queries. Delta Lake is that table layer, and Databricks is built around it. This book builds lakehouses.

### The medallion architecture: bronze, silver, gold

{{diagram 01-083}}

Inside a lakehouse, data is usually organized in layers, called the medallion architecture, after Olympic medals. Files arrive in a landing area, exactly as received. Bronze holds the raw data, loaded as is, often all as text, plus metadata: which file each record came from, and when it was loaded. Nothing is thrown away. If a rule turns out to be wrong, you can always rebuild from bronze.

Silver holds cleaned data: proper types, rules checked, duplicates removed. Records that break the rules aren’t silently deleted; they go to a quarantine table, where someone can look at them. Gold holds business ready tables: revenue by region per day, ready for a dashboard. Each layer is built only from the one before. The lesson [Your first pipeline](10-your-first-pipeline-step-by-step.md) builds exactly this, on Northwind’s data.

### What Delta Lake adds to plain files

What does Delta Lake actually add to plain files? Four big things. Transactions: if a job crashes halfway through writing, readers never see half a table. A write either happens completely or not at all. Updates and deletes of individual records, which plain files can’t do, and which you need, for instance, when a customer asks to be forgotten.

Schema enforcement: a write that doesn’t match the table’s columns and types is rejected, instead of corrupting it. And history: every change is recorded, so you can see, or query, what the table looked like yesterday. Chapter 13 goes deep on all of this. Here, you’ll just see the history log that Delta writes.

{{ask 01-085}}
