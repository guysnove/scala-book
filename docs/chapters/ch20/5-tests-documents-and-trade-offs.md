---
chapter: 20
lesson: 5
---

# Tests, documents and trade-offs

## Testable architecture and documentation

### Made to be tested

| Decision | What it makes easy to test |
|---|---|
| the description is plain case classes | good and broken descriptions, without Spark |
| mapping, transforms and rules are functions | three rows in, exact rows out |
| environments are files | a test environment with invented secrets |
| writers are separate from sources | one full run on small sources |
| every run is recorded | look into `ops.fw_runs` after a test |

Testable architecture means the design makes tests cheap. Our specification is plain case classes, so validating a real or a deliberately broken spec needs no Spark job. Mapping, transforms and rules are DataFrame functions, so a test builds three rows by hand and checks the exact output. Environments are files and secrets are environment variables, so tests use a test environment and fake secrets. And because the lifecycle is separate from the sources, an end-to-end run on the demo sources exercises everything, with reconciliation checking itself, and the run records available for assertions.

{{output 20-043}}

The first test suite: five tests, all passing. (A second one, `RecoverySpec`, came later. It checks that a stopped append is not doubled, that a lookup table with a repeated key stops the run, and that append is refused for a source that can’t remember its progress.) The real specification is valid. The broken one reports every expected problem. Secrets come from the environment and are masked. Environments change database names, not the specification. And mapping, rules and dedupe on three hand made rows. That last test earned its place during development. Its first run failed: dedupe kept the oldest row instead of the newest.

Spark’s `expr` function had read `at DESC` as a column `at` with the new name DESC, not as a sort order; so the framework now parses the direction itself. The sample data had hidden the bug, because its duplicates were identical. That’s exactly why frameworks need tests on small, deliberate inputs.

### Documents that can’t get old

{{output 20-044}}

And documentation. The catalog command writes `docs/catalog.md` from the specification: 72 lines for four datasets.

{{output 20-045}}

For each dataset: its description, source, with placeholders but never credentials, target and mode, and tables of columns with their types and source expressions, and rules with their severities. Generated from the specification on every change, it can’t go out of date, which hand written documentation always does. ADRs explain why; the catalog explains what.

### The life of a pipeline

| Version | Promote | Change | Retire |
|---|---|---|---|
| the descriptions are in Git, and every change is reviewed | from dev to test to production, with the same description (Chapter 28) | add first; after a new rule, reprocess from a date | mark it in the catalog, remove the description, keep the tables on purpose |

Pipeline lifecycle management: what happens to a pipeline over its life. Version: specifications live in git, every change is a reviewed pull request, and the framework itself has releases. Promote: the same specification moves from dev to test to production, with different environment files; Chapter 28 automates this. Change safely: add before you remove, reprocess from a date after fixing a rule, and keep the audit history. And retire: deprecate a dataset in the catalog, remove its specification, and decide deliberately what happens to its tables. Pipelines that are never retired become the next team’s mystery.

## Enterprise framework trade-offs

### Build one, or use one?

| Choice | Good | Price |
|---|---|---|
| write each job by hand | complete freedom, nothing to learn | the same work again and again, each a little different |
| your own framework | fits your rules exactly | you must look after it forever |
| a managed service, such as Databricks pipelines | checks, lineage and retries are built in | you depend on one platform, and pay for it |
| a tool for SQL, such as dbt | a large community; tests and documents included | only SQL; loading is not included |

Enterprise framework trade offs. Should you build one at all? Hand written jobs give total freedom, and total inconsistency once there are 50 of them. Your own framework fits your rules exactly, and you’ll maintain it forever: onboarding, upgrades, and the risk that only two people understand it. Managed declarative pipelines, like Databricks’ Lakeflow, formerly Delta Live Tables, give expectations, lineage and retries built-in, at the price of platform lock in and less control.

SQL tools like dbt bring a large community and configuration driven tests and documentation, but focus on transformation, not ingestion. These two are described from their documentation; we didn’t run them. Many companies combine them: a thin in-house framework for ingestion and controls, a standard tool for transformations.

### When a framework goes wrong

- **The configuration becomes a language.** Loops and conditions in JSON: you have built a worse programming language.
- **Everybody uses the way out.** Most datasets need their own class: the idea doesn’t fit.
- **Nobody dares to change it.** No tests, no written decisions, one author.
- **It hides failures.** That is worse than no framework.
