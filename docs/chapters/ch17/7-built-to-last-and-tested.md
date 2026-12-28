---
chapter: 17
lesson: 7
---

# Built to last, and tested

## Designing for maintainability and reliability

### Made to be changed

- **Small steps with one output each.** Easy to understand, to test, to run again and to replace.
- **Configuration says what, code says how.** Steps, tables, paths and mappings are configuration. Ways to write and to audit are code.
- **The document lives next to the code.** The mapping file is both, so they can’t drift apart.
- **The same names everywhere**: layers, audit columns, partition columns.

### Made to run every night

| Practice | In our pipeline | In production also |
|---|---|---|
| steps that can run twice | replace partitions, `MERGE` by key | the same, everywhere |
| one failure stays local | dependent steps are BLOCKED, others go on | try again after short problems |
| runs can continue | finished steps don’t run again | checkpoints inside long steps |
| you can see what happens | `ops.step_runs`: status, rows, seconds | dashboards, and warnings when something is late |
| numbers are compared | gold = silver, for every date | counts at every layer, in every run |
| written instructions | “run the same command again” | clear steps for each known failure |

Operational reliability: what to build in from the start. Idempotent steps, so re-running is always safe. Failure isolation: one failed step blocks what depends on it, and nothing else. Resumable runs: after a failure, the same command continues where it stopped. Observability: every step records its status, rows and time; in production you’d add dashboards, and alerts when a step fails or data is late.

Reconciliation at every layer. And runbooks: for each known failure, a written procedure. Ours is short: fix the cause, run the same command again. A pipeline whose recovery is that simple is a pipeline people can operate at three in the morning.

### Patterns you will meet again

| Pattern | What it solves | Where you saw it |
|---|---|---|
| write, audit, publish | check data before readers see it | the gate in Chapter 16 |
| replace a partition | load a date again safely | bronze and gold |
| upsert by key (`MERGE`) | late and corrected records | silver |
| watermark, or CDC | read only what changed | Chapters 15 and 18 |
| quarantine | bad records don’t stop good ones | Chapters 15 and 16 |
| steps from configuration | new tables without new code | `GoldSql`, the mapping |
| backfill by dates | history after a fix | `run a:b` |

Here are the patterns that keep appearing in production pipelines, and where you’ve seen each in this book. Write, audit, publish: check the data before readers see it, as the quality gate did. Partition overwrite and upsert by key, the two idempotent write patterns of this chapter. High watermarks and change data capture, to read only what changed: Chapter 15, and next chapter. Quarantine, so bad records don’t stop good ones. Metadata driven steps. And backfill by date range. Most production pipelines are combinations of these seven patterns.

### Configuration: good, but not for everything

| Good | The price |
|---|---|
| a new table is a change of configuration, reviewed like code | a typing mistake shows up only when it runs |
| every step is audited and written in the same way | the framework itself must be tested |
| the configuration describes the pipeline | unusual logic doesn’t fit: allow real code |
| people who don’t program can read the mapping | too much configuration becomes its own programming language |

Metadata driven, or configuration driven, pipelines have real benefits. A new table is a configuration change, reviewed like code. Every step is written and audited the same way. The configuration is documentation you can query: our plan and lineage commands read it. And analysts can read the mappings. And real costs. Errors move from compile time to run time: a typo in a SQL expression in a configuration file isn’t caught by the Scala compiler, so test the configuration too.

The framework itself needs maintaining. Logic that doesn’t fit the template needs an escape hatch: ours lets any step be a Scala class. And beware configuration that grows loops and conditions until it’s a programming language without a compiler. Use it for the repetitive parts.

## Testing the pipeline

### Test the order

{{code 17/pipeline/src/test/scala/etl/PipelineSpec.scala 1-25}}

The pipeline’s own logic deserves tests, and the most important is the ordering. `levels`, on the real configuration file: every step must come after the steps it depends on, and level 0 must be exactly the three steps with no dependencies. Because the test reads `conf/pipeline.json`, a configuration change that breaks the order fails the build. A cycle, a depends on c, c on b, b on a, must be rejected with a message saying so. And a typo in a dependency must be rejected by name, rather than the step silently never running.

{{output 17-048}}

Four tests, all passing, in seconds, with no data (`RecoverySpec`, from the lesson on steps, was added later and needs real tables): the three we saw, and one checking that date ranges include both ends, the kind of off by one error that silently skips the last day of a backfill. In a real project you’d add tests that run each step on tiny input tables, like Chapter 12’s transformation tests, and a test that every SQL expression in the mapping parses.
