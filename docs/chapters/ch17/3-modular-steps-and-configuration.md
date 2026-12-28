---
chapter: 17
lesson: 3
---

# Modular steps and configuration

## Modular steps

### What is a step?

{{code 17/pipeline/src/main/scala/etl/Step.scala 1-20}}

The modular design. Every step receives a `StepContext`: the run id, the batch date it’s processing, its own configuration, and the pipeline’s. `param` reads a setting, filling in the date. A Step is one method: run, given Spark and the context, returning a result: `rowsIn`, rows out, the dates it affected, and a note.

That’s the whole contract between the orchestrator and a step. And `Audit.add`, which every step uses: four columns on every row. Which run wrote it, for which batch date, when, and from what source. They cost little and answer the questions that always come later: where did this row come from, and when did it change?

### Three safe ways to write

{{code 17/pipeline/src/main/scala/etl/Step.scala 39-67}}

Idempotency means running a step twice has the same effect as running it once. It’s the most important property of a pipeline step, because steps will be re-run: after failures, for backfills, by mistake. Writers holds three idempotent patterns. `overwrite`, for small reference tables: replace everything. `replacePartitions`: replace exactly the partitions this run is responsible for, using Delta’s replace where.

Loading 1 November again replaces 1 November’s partition, and touches nothing else. And merge: an upsert by key. New keys are inserted; existing keys are updated only if their content changed, detected by comparing a hash of the row. Unchanged rows aren’t touched at all. Merge returns how many rows it inserted and updated.

### The bronze step

{{code 17/pipeline/src/main/scala/etl/steps/BronzeDispensing.scala 1-18}}

The bronze step. Error handling starts with a clear failure: if the day’s file isn’t there, throw an exception that says which file, rather than silently loading nothing. Read the CSV with a header, and no schema inference: every column stays text, exactly as sent. Add the audit columns, and replace this batch date’s partition.

### The silver step

{{code 17/pipeline/src/main/scala/etl/steps/SilverDispensing.scala 7-35}}

The silver step. Read the mapping file. Apply it to this batch’s bronze rows: each mapping row becomes a CAST of the expression, AS the target column, in one `selectExpr`. Remove exact copies. If one transaction arrived twice with different content, stop: the step can’t know which one is right. Then compute the row hash. Then the key question for everything downstream: which event dates does this batch change? A left anti join against silver on transaction id and hash finds rows that are new or different. Their event dates are affected, and so are the dates that silver holds for them now. Suppose a sale moves from 4 November to 3 November: the third must go up, and the fourth must go down.

Then comes a small line with a big job: `Pending.add` writes these dates down, before the merge. And only then, merge into silver by transaction id. The result reports rows inserted and updated, and the affected dates, which the orchestrator records.

### Why write the dates down first?

{{code 17/pipeline/src/main/scala/etl/Step.scala 22-37}}

Imagine that the computer stops right after the merge, before the step is recorded as done. The next run starts silver again. But silver is already up to date, so nothing is different, and the step would report: no dates changed. Gold would do nothing, and its totals would stay wrong, with every step green.

With the list on disk, the next run still finds the dates, because they were added after the last recorded success. The rule is general: write down what still has to happen before you change the thing that tells you about it. The test `RecoverySpec` plays exactly this case: a corrected date, and a stop between the merge and the record.

### The gold steps

{{code 17/pipeline/src/main/scala/etl/steps/Gold.scala 4-33}}

The gold steps share a base class. First come the affected dates. They are read from the recorded result of the silver step for this batch date, and not passed in memory. They cover every success of silver since this gold step last succeeded. So a gold step that runs later, in a different run after a failure, still knows exactly what to recompute.

If nothing changed, it does nothing. Otherwise it rebuilds those event dates from silver, and replaces exactly those partitions. Each gold table is then just its own logic: daily store sales joins the stores, and adds up transactions, items and revenue.

### A gold table from the configuration

{{code 17/pipeline/src/main/scala/etl/steps/Gold.scala 34-42}}

And `GoldSql`, the metadata driven version: a gold table defined entirely by SQL in the configuration, over a view that holds the silver rows of the dates being recomputed. A new gold table becomes a configuration entry, with no new class. One of the exercises does exactly that.

## Configuration and dependencies

### The configuration

{{code 17/pipeline/conf/pipeline.json 1-29}}

The configuration: `conf/pipeline.json`. The pipeline’s name, its owner, and where the landing area is. Then the steps. Each has a name, a layer, the class that implements it, its target table, the steps it depends on, its parameters, and a description. The gold step also declares the lineage of its revenue column. Silver dispensing depends on bronze, and its parameters name the mapping file and the key. And bronze, with the file path pattern: `dispensing_{date}.csv`. Notice the order in the file: gold first, bronze fourth. The order in the file doesn’t matter; the dependencies do.

### Find the right order

{{code 17/pipeline/src/main/scala/etl/Config.scala 10-34}}

`StepConf` is one step from the file. And levels orders them, with Kahn’s algorithm for a topological sort. First, check every dependency names a real step. Then repeatedly take the steps whose dependencies are all done: that’s one level. Remove them, and repeat. If at some point no step is ready but some remain, they depend on each other: a cycle, which is an error. Steps in the same level don’t depend on each other, so they could run in parallel.

{{output 17-022}}

Pipeline plan. Six steps, listed in the file’s order: gold first. The levels put them in dependency order. Level 0: bronze dispensing and the two reference tables, which depend on nothing, and could run in parallel. Level 1: silver dispensing, after bronze. Level 2: the two gold tables, each after silver dispensing and its reference table. Our orchestrator runs the levels in order, one step at a time; a production orchestrator would run each level’s steps in parallel.
