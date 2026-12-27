---
chapter: 20
lesson: 3
---

# Reusable components

## Read only new files

{{code 20/framework/src/main/scala/fw/Readers.scala 6-33}}

The reusable components. A Reader has one method, read, returning a `ReadResult`: the new data, plus what to record if the run succeeds, the files read or the new watermark. Nothing is recorded by the reader itself. The file reader lists the folder, takes the files matching the pattern, and removes those already in the file manifest for this dataset. Only new files are read; if there are none, the dataset reports no new data.

## Read only new rows

{{code 20/framework/src/main/scala/fw/Readers.scala 37-59}}

The JDBC reader asks the audit tables for the last committed watermark, and reads only rows changed since then. The new watermark, the maximum `updated_at` that it read, is returned, not stored. And the credentials are resolved from secrets at the last moment, inside the reader, never logged.

## Transform modules

{{code 20/framework/src/main/scala/fw/Transforms.scala 9-32}}

Transformation modules. A Transform takes a DataFrame and its arguments from the specification, and returns a DataFrame. `dedupe` keeps one row per key, the first by an ordering, such as the latest. The ordering is parsed by the framework itself; a unit test caught a bug here; the lesson on tests has the story.

`lookup` joins columns from another table, a left join so no row is lost, and sets a flag that rules can use. And extensibility: known accepts a built-in name, or the name of any class on the classpath that implements Transform, loaded at run time. Teams extend the framework without changing it.

## Mapping and rules

{{code 20/framework/src/main/scala/fw/Transforms.scala 38-52}}

Schema mapping: each mapped column becomes an expression, wrapped in `try_cast` to its type, so a bad value becomes null, for the rules to catch, instead of failing the whole job. Columns starting with an underscore, our technical columns, pass through. And dynamic rules: each rule’s SQL becomes a condition; failed error rules are collected per row, failed warnings separately. Rows with no errors are valid; the rest are quarantined, with the names of every rule they broke.

## Rules as data

{{sim rules}}

| Kind of rule | Rule, as SQL | Severity |
|---|---|---|
| range | `amount > 0` | error |
| form | `paid_on IS NOT NULL`, after `try_to_date` | error |
| reference | `_policy_known`, a flag from a lookup | error |
| two columns | `paid_on <= current_date()` | error |
| unusual | `amount < 290` | warning |

Rules as data, by pattern. Ranges: an amount above zero, a commission between zero and 30. Formats: a date that failed to parse is null after `try_to_date`, so the rule checks for null. References: a lookup module sets a flag, and the rule tests it. Cross field rules compare columns, like a payment date not in the future. And plausibility, as warnings: unusual, not wrong. Because rules are SQL in the specification, changing a threshold is a reviewed configuration change, deployed without rebuilding anything.

## Three ways to write

{{code 20/framework/src/main/scala/fw/Writers.scala 8-29}}

Writers, three modes. Append, only safe because readers guarantee new input. Overwrite, for recomputed outputs like gold. And merge: a hash of the business columns, then MERGE on the keys, updating only rows whose hash changed, inserting new keys. Applying the same input twice changes nothing; the second run reports zero inserted, zero updated.

## The lifecycle in code

### The order, and failures

{{code 20/framework/src/main/scala/fw/Lifecycle.scala 14-44}}

The lifecycle. `order` sorts datasets so each comes after the ones it depends on, and reports a cycle if there’s no way to do that. Then, for each dataset: if anything it depends on failed or was skipped, it is skipped, with the reason. Otherwise it runs inside try; any exception marks only this dataset FAILED, with a short message, logged and recorded. The loop carries on with everything that doesn’t depend on it.

### One dataset, from start to end

{{code 20/framework/src/main/scala/fw/Lifecycle.scala 49-69}}

`runDataset`, the stages in order. Map the schema, apply each configured transform in turn, then split valid rows from quarantined ones with the rules. Quarantined rows are written with the rules they broke. After the write, the reconciliation controls. Input: every row read is valid, quarantined, or removed by a transform such as dedupe. Target: the table grew by exactly the number of rows inserted, or, for an overwrite, contains exactly the valid rows. If either fails, the dataset fails, before its progress is committed. And only then, commit progress: the files read, or the new watermark. This is ADR 3 in code.
