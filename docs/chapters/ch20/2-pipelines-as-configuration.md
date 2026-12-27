---
chapter: 20
lesson: 2
---

# Pipelines as configuration

## A pipeline is a file

{{code 20/framework/conf/pipelines/insurance.json 4-34}}

The pipeline specification, `conf/pipelines/insurance.json`. Its first dataset, policies. The source: type jdbc, a URL from the environment, the table, and a watermark column, `UPDATED_AT`, so each run reads only rows changed since the last one. The user and password are secrets, written as placeholders; their values never appear in this file. The mapping: for each target column, a type and a SQL expression over the source columns. This is schema mapping as data. A rule: `monthly_premium` must be positive, severity error. And the target: `silver.policies`, mode merge on the `policy_id`.

{{code 20/framework/conf/pipelines/insurance.json 35-52}}

The second dataset, payments, depends on policies: it runs after it, and is skipped if policies fails. Its source is CSV files in the landing folder, matching a pattern; the framework reads only files it hasn’t loaded before. A transformation module: lookup, joining silver policies on the `policy_id`, and setting a flag, `_policy_known`. And dynamic rules, all as SQL: amount positive, a valid date, and a known policy, with the flag of the lookup, as errors; and an unusually large payment as a warning, recorded but not rejected. A business analyst can read, and propose changes to, every rule here.

{{code 20/framework/src/main/scala/fw/Spec.scala 1-31}}

In Scala, the specification is seven small case classes: a mapped column, a rule, a transform step, a source, a target, a dataset, and the pipeline. Plain data, no Spark: loading and checking a specification takes milliseconds, and tests can build one by hand.

## Environments and secrets

### One file for each environment

{{code 20/framework/conf/env/dev.json 5-8}}

Environment configuration. The same specification runs in development, test and production; what differs lives in an environment file. `dev.json`: a database prefix, `dev_`, so `silver.policies` becomes `dev_silver.policies`. And settings: where the landing area is, and the database URL. Production’s file would point at production storage and databases, and nothing in the pipeline specification would change.

### Fill in the blanks

{{code 20/framework/src/main/scala/fw/Env.scala 6-28}}

`Env.resolve` fills the placeholders. `env:NAME` is a setting, or a clear error naming the environment and the missing setting. `db:NAME` is a database with the environment’s prefix. And `secret:NAME` is read from the process’s environment variables, put there by a secret store or the scheduler, never from a file in git. When secrets is false, used for validation and documentation, it substitutes stars instead. And mask, for anything that must appear in a log: the first and last two characters only.

{{output 20-014}}

For local work, a script generates random credentials for the demo database into `local.env`, which we load into the shell with source. Printed here masked. And `local.env` is listed in `.gitignore`, so it can never be committed.

## Configuration validation

### Check everything before anything runs

{{code 20/framework/src/main/scala/fw/Validate.scala 12-38}}

Configuration validation. For each dataset: a known source type, a known write mode, a `database.table` target, keys for merge, dependencies that exist. Every column’s type and expression is parsed with Spark’s own SQL parser, Catalyst, without running anything: a typo in a type or an expression is found here, not at three in the morning. And the dependency order is computed, so a cycle is reported too. Validate returns every problem, not just the first.

{{output 20-016}}

Validating the real specification against the dev environment: four datasets; configuration valid.

{{output 20-017}}

And a deliberately broken one, with the kinds of mistakes people make. Ten problems, all reported at once: an unknown source type, `oracle`; merge without keys; a misspelled type, `strng`; an incomplete expression; a setting the dev environment doesn’t have; an unknown write mode, upsert; a table without a database; a severity that doesn’t exist; a misspelled transform, dedup, with the list of known ones; and a dependency cycle between the two datasets. Nothing was run, and the exit code is two, so a CI pipeline would stop here.
