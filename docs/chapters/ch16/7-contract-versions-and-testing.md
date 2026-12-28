---
chapter: 16
lesson: 7
---

# Contract versions and testing

## Contract versions and compatibility

### Which changes are safe?

| Change | For the users | Version |
|---|---|---|
| add an optional field | safe, **if** they accept a field they don’t know, and a file without it | 1.0 → 1.1 |
| allow a wider range | usually safe | 1.0 → 1.1 |
| remove or rename a field | **breaking** | 1.x → 2.0 |
| change the type of a field | **breaking** | 1.x → 2.0 |
| add a required field | **breaking**: old data doesn’t have it | 1.x → 2.0 |
| allow a new value | **breaking** for code that handles each value | 1.x → 2.0 |

Contracts change; the point is to change them safely. Adding an optional field is compatible, but only if the programs that read the data allow it. That works in two directions. An old program must accept a file with a field that it doesn’t know. And a new program must accept an old file without the new field. Our framework does both: it reports an unknown field and goes on, and it fills a missing optional field with null. A test checks both directions. A program that refuses every unknown field would turn a harmless change into a rejected batch. Relaxing a rule is usually compatible too. These are minor versions: 1.0 to 1.1. Removing or renaming a field, or changing its type, breaks consumers. So does a new required field, which old data can’t satisfy.

These need a major version, 2.0, agreed in advance, usually with both versions delivered side by side for a while. And a subtle one: a new allowed value, say a new status. Any consumer that handles each status, a report with a column per status, quietly mishandles the new one. Treat it as breaking.

### A program compares two versions

{{code 16/data-quality/src/main/scala/dq/Contract.scala 30-38}}

`Contract.compatibility` compares two versions. For each old field: missing in the new version is breaking; a different type is breaking; new allowed values are breaking. And each added field: fine if optional, breaking if required. It returns whether the new version is compatible, and the reasons. This is the check you run automatically whenever a contract file changes.

{{output 16-046}}

`ContractCheck`. Version 1: ten fields, five rules, six checks, owned by the claims platform team, keyed on `claim_id`. Version 1.1 adds an optional field, `claim_type`: compatible. Version 2 is the producer’s proposal behind batch 3: `member_id` removed or renamed, billed changed from a decimal to a string, and a new required field, `patient_id`. Not compatible, with three reasons. If this had run when the producer proposed the change, the conversation would have happened before the release, not after a broken batch. That’s the whole idea of a contract: move the discovery of breaking changes earlier.

## Testing the framework

### What makes it reusable

- **The contract drives it.** The code knows nothing about claims. A new dataset needs a new contract, not a new program.
- **The same results for every dataset**: quarantine, numbers, checks, batches and warnings. One dashboard fits all.
- **Small functions**, each tested with a tiny input.
- **Limits are data.** A team changes them in the contract, with a review, and without a new release.

### Test the framework

{{code 16/data-quality/src/test/scala/dq/ValidatorSpec.scala 1-49}}

The framework itself is code, and code needs tests. `ValidatorSpec` uses `ScalaTest`, with tiny inputs and known answers. Thresholds: 0.98 must fail, 0.995 must warn, and 1 must pass. The schema check must find a renamed field: given `claim_id` and `patient_id`, it must report `member_id` missing and `patient_id` unexpected. And compatibility: version 1.1 compatible, version 2 not. Then two tests with a tiny contract: rows without a key must reach quarantine, and old and new files must both work. If someone changes the framework and breaks one of these behaviors, the build fails.

{{output 16-049}}

Five tests, all passed, in seconds, with no real data. In a team, these run in continuous integration on every change, together with `ContractCheck` whenever a contract file changes. Chapter 28 builds that pipeline.

## The tool landscape

### The same ideas in other tools

| Tool | What it offers |
|---|---|
| Delta `CHECK` constraints | rules for rows, enforced at every write (Chapter 13) |
| Deequ (AWS Labs, Scala) | rules and numbers on Spark; can suggest rules from a profile; open source |
| Great Expectations, Soda | rules as configuration, mostly for Python |
| Databricks pipelines | expectations that warn, drop or fail; a commercial product |
| Open Data Contract Standard | an open YAML format for contracts |

We built our framework by hand, to understand the parts. The same ideas appear in tools you’ll meet. The table is based on the documentation of these tools; only the Delta constraints were run for this book. Delta’s check constraints, from Chapter 13, enforce row rules when data is written: a violating write fails as a whole. Deequ, an open source Scala library from AWS Labs, runs constraints and metrics on Spark, and can suggest constraints from a profile.

Great Expectations and Soda define expectation suites as configuration, mostly from Python. Managed platforms build it in: Databricks pipelines have expectations that warn, drop or fail. And there are open specifications for data contracts in YAML, like the Open Data Contract Standard. The concepts, rules, thresholds, quarantine, contracts and compatibility, are the same everywhere; that’s what to learn.
