---
chapter: 20
lesson: 1
---

# Design principles and architecture

## Framework design principles

### Six principles

| Principle | What it means |
|---|---|
| one life cycle | every dataset goes through the same stages |
| configuration says **what** | sources, mappings, rules and targets are data, reviewed like code |
| code says **how** | reading, writing, merging and auditing are written once, and tested well |
| safe by default | writes can run twice; checks come first; progress is saved last |
| open for additions | your own modules plug in by class name; nobody copies the framework |
| small | few ideas, written decisions; you can learn it in a day |

The principles behind this framework. One lifecycle: every dataset goes through the same stages, so behavior is predictable. Configuration for what: which sources, mappings, rules and targets. Code for how: reading, writing, merging and auditing, written once and tested hard. Safe by default: idempotent writes, validation before running, progress recorded last, so the easy path is the correct one. Open for extension: teams add modules without changing or forking the framework. And a small surface: few concepts, with documented decisions, so a new engineer can learn it in a day. A framework nobody understands gets worked around, which is worse than no framework.

## Architecture

### One life cycle for every dataset

{{diagram 20-004}}

This is the life of every dataset. Read: only data that’s new since the last successful run. Map: source columns to the target schema, with types. Transform: the configured modules, in order. Validate: rules split valid rows from quarantined ones. Write: to a Delta table, idempotently. Reconcile: every input row must be accounted for, and the target must have changed by exactly what was written.

Commit progress, last, so a failure anywhere before it means the same input is read again next time. And audit: a record of the run, and structured log events for every stage. The configuration decides what each stage does; the framework decides that every stage happens, in this order, every time.

### Seven small files

| File | What it does |
|---|---|
| `Spec`, `Env` | the description of a pipeline; environments and secrets |
| `Validate` | checks the configuration before anything runs |
| `Readers` | CSV, JSON, databases, SQL, Delta |
| `Transforms` | modules, mapping, rules |
| `Writers` | append, overwrite, merge |
| `Lifecycle`, `Audit` | order, failures, comparing, saving; tables and logs |
| `Main` | the command line, reprocessing, the generated catalog |

The modules. Each file has one responsibility, and the whole framework is under 500 lines of Scala, small enough to read in an afternoon. Spec and Env model the configuration; Validate checks it. Readers, Transforms and Writers are the reusable components. Lifecycle and Audit tie them together. And Main is the command line: validate, run, reprocess, status and catalog, the same commands for every pipeline in every environment.

### Write down why

The project asks us to explain every major architectural decision. The industry’s tool for that is the architecture decision record: a short document per decision, with its context, the decision, and its consequences, the bad ones included. We wrote eight, in `docs/adr`, kept in git next to the code. When someone asks in two years why progress is committed last, the answer is there, with the trade-off that was accepted.

### One decision, on one page

{{code 20/framework/docs/adr/0003-progress-committed-last.md 1-14}}

This is ADR 3: progress is committed last. The context: Delta commits one table atomically, not several, and a dataset’s run writes the target, the quarantine, and its progress. The decision: the file manifest and the watermark are written only after the target write and reconciliation succeed. And the consequences: recovery is simply running again; reprocessing is removing progress records and running again. The cost, stated honestly: a failed run’s quarantine rows may be written twice, which their run id distinguishes. Every ADR names its cost.

### Eight decisions, and their price

| ADR | Decision | The price |
|---|---|---|
| 1 | pipelines are configuration, the framework is code | mistakes show up at run time, so check first |
| 2 | every write can run twice | a merge needs keys, and an extra column with a hash |
| 3 | progress is saved last | rows in quarantine may be there twice after a failure |
| 4 | a failure stays in its dataset | somebody must notice a partial success |
| 5 | secrets come from the environment | a store for secrets must be run |
| 6 | check the whole configuration first | it can’t see that a source column is missing |
| 7 | quarantine bad rows, compare every write | extra counting in every run |
| 8 | extend with classes, not with copies | the framework can’t test that code |

All eight decisions, with the cost each one accepts. Configuration driven pipelines move errors to run time, so we validate first. Idempotent writes need keys and an extra hash column. Committing progress last can repeat quarantine rows after a failure. Isolating failures means partial success is normal, so someone has to watch for it.

Secrets from the environment need a secret store to run. Validation first can’t catch a column missing from the source; only running can. Reconciliation adds counting work to every run. And extensibility lets in code the framework itself can’t test. None of these costs is hidden: that’s the point of writing them down.
