---
chapter: 20
---

# Practice for chapter 20


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Specification and validation

Read `conf/pipelines/insurance.json`. For each dataset, find:

- its source type;
- its mapping;
- its transforms, rules and target mode.

Validate it. Then validate `broken.json` and match each of its 10 problems to the line that causes it.

<details markdown="1"><summary>Show the answer</summary>

`policies` reads a database table and merges by `policy_id`. `payments` reads CSV files, looks up the policy, checks four rules and merges.

The ten problems in `broken.json`:

- `policies`: the source type `oracle` is unknown; the setting `crm_url` does not exist; the type `strng` is misspelled; the expression `MONTHLY_PREMIUM *` is not finished; `merge` has no keys.
- `payments`: the transform `dedup` is unknown (it is called `dedupe`); the severity `fatal` does not exist; the table `payments` has no database; the write mode `upsert` is unknown.
- Both: they depend on each other, which is a circle.

</details>

### 2. Components and lifecycle

Read the components in the order a dataset passes through them:

1. `Readers.scala`
2. `Transforms.scala`: `Mapping`, the modules and `Rules`
3. `Writers.scala`
4. `Lifecycle.runDataset`

Find the line where progress is committed, and explain why it comes last.

<details markdown="1"><summary>Show the answer</summary>

The progress is saved in `Lifecycle.runDataset`, after the write and after the reconciliation.

If anything fails before that line, nothing was noted as done. The next run then reads the same input again. This is safe, because every write can run twice. If the progress were saved first, a crash could lose data without a trace. Decision record 3 in [Design principles and architecture](1-design-principles-and-architecture.md) explains it.

</details>

### 3. Operate it

Run days 1–3, including the wrong-password run. Then:

- recover;
- reprocess payments from 2 November;
- read `status` and the logs;
- run `claim_events` in the test environment;
- list the tables with `fw.demo.ShowTables`.

<details markdown="1"><summary>Show the answer</summary>

- With the wrong password, `policies` is FAILED. `payments` and `policy_balance` are SKIPPED, and `claim_events` still succeeds.
- After the repair, the same command reads 153 changed policies and the missing payments file.
- Reprocessing payments from 2 November reads 6,000 rows, puts 20 into quarantine, and changes nothing in the table.
- In the test environment, `claim_events` reads all three files, because test has its own list of loaded files.

See [Running it, and failing safely](4-running-it-and-failing-safely.md).

</details>

### 4. Extend it without changing it

Write a class that implements `fw.Transform` and replaces listed columns with a salted SHA-256 hash.

Use it, by class name, in a new spec that:

- reads `silver.policies`;
- masks `customer`;
- drops the technical columns;
- overwrites `gold.customers_masked`.

The salt must come from a secret, never from the spec.

<details markdown="1"><summary>Show the answer</summary>

`MaskPii` replaces each listed column with `sha2(concat(salt, column), 256)`:

- The same customer always gets the same hash, so the column can still be joined on.
- The hash cannot be read back.
- The salt comes from `${secret:…}`. For brevity the demo reuses `DB_PASSWORD`; in practice, use a dedicated secret.

The run read 2,100 rows, wrote 2,100, and reconciled. The framework did not change.

> The lesson and logs show the run’s counts. The masked values themselves were not displayed.

</details>

## Independent exercises

### A. A new source, configuration only

Add `agents_2026-11-01.csv` as a new dataset, `silver.agents`, merged on `agent_id`. The file is in `code/20/solutions/data/agents` and has the columns agent_id, name, region and commission.

Requirements:

- Names are trimmed and initcapped.
- Regions are upper case.
- Commission is `decimal(5,2)`.
- A rule rejects commission outside 0–30.

Write no Scala.

<details markdown="1"><summary>Show the answer</summary>

Configuration only: a csv source, a 4-column mapping, one rule and a merge target.

Run: 5 read, 2 quarantined, 3 inserted.

- A003 (commission 45) breaks the range rule.
- A005 ("n/a") becomes null under `try_cast`. A null commission fails the rule too, because the framework treats a rule that is not true as failed.

</details>

### B. Logs are data

Read `logs/*.jsonl` with Spark (Scala), and report:

- how many events and how many runs there are;
- the count per dataset and stage;
- every logged failure, with its run, dataset and error.

<details markdown="1"><summary>Show the answer</summary>

`spark.read.json("../framework/logs")` found 57 events from 10 runs. The report groups them by dataset and stage, then lists the failures.

There was one failure: the day-3 JDBC connection error. The URL is redacted, as the framework logs it.

</details>

### C. What gets rejected?

For each table in the `dev_quarantine` database, report:

- the row count and the number of runs;
- the count per rule, most frequent first;
- two example rows, with the rules they broke.

Explain any row that appears more than once.

<details markdown="1"><summary>Show the answer</summary>

**agents:** 2 rows, both `commission_range`.

- **payments:** 52 rows from 4 runs: valid_date 19, amount_positive 17, policy_known 16.
  - Some rows appear twice. Reprocessing 2 Nov re-read the 2 Nov and 3 Nov files, and their bad rows were quarantined again under the new run id.
  - Group or filter by `_run_id` to tell the copies apart. ADR 0003 records this cost.

</details>
