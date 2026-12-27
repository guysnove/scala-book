---
chapter: 27
---

# Practice for chapter 27


The answers come from real runs. You need a cloud account for some of the exercises. The others only need this book and your computer.
{ .lead }

## Guided exercises

### 1. Classify and own

1. Open `src/main/scala/gov/Policy.scala`. For each table, find its level, owner, steward and retention.
2. Run `sbt "testOnly gov.PolicySpec"`. Then delete the phone mask in the policy and run it again: which message appears? Put the mask back.
3. Run `sbt "runMain gov.Render claims_prod prod ops/roles.txt"` and find the statements for `silver.members`.

<details markdown="1"><summary>Show the answer</summary>

1. For example, `silver.members` is restricted. Its owner is the data owner, its steward is member services, and it is kept for 7 years after the coverage ends.
2. The message is `silver.members.phone: direct identifier without a mask`.
3. You find the comment, the tags on each column, the masks, the row filter and the grants.

See [Governance as code](3-governance-as-code.md).

</details>

### 2. Least privilege, proven

1. Run `bash infra/35-roles.sh` (idempotent) and read which entitlement each role gets.
2. Run `bash infra/40-governance.sh prod`. How many statements are applied, and does the drift check report anything?
3. As each role, try reading gold, the share tables, silver and ops (`ops/sql_as.sh <role> "…"`). Fill in a table of allowed and refused.
4. As the engineer, try `DELETE` in prod and an `INSERT` with a negative amount in dev. What stops each one?

<details markdown="1"><summary>Show the answer</summary>

1. Each role may only use Databricks SQL.
2. 99 statements. The drift check finds nothing.
3. See the table below.
4. In prod, the engineer has no `MODIFY` right. In dev, the `CHECK` constraint of the table stops the negative amount.

Reading in production:

| | gold | share | silver | ops |
|---|---|---|---|---|
| engineer | yes | no | yes, with masks | yes |
| analyst | no | only `paid_by_month` | no | no |
| auditor | no | no | no, only the names of the tables | yes |

See [Access control](4-access-control.md).

</details>

### 3. Protect and share

1. Read the same three members as the owner (`ops/sql.sh`) and as the engineer. Which values change, and how?
2. Count members as both. Why is the difference 199?
3. Read `share.paid_by_month` as the analyst. Are any cells suppressed? Why not?
4. Grant the analyst `SELECT` on the whole `share` schema by hand, then run `ops/drift.sh prod`, then `--fix`.

<details markdown="1"><summary>Show the answer</summary>

1. Names become `***`. The birth date becomes 1 January of the same year. The ZIP code keeps 3 digits, the phone number the last 4, and the email only the part after the `@`. The plan does not change.
2. The owner sees 20,000 members and the engineer 19,801. The 199 missing ones are restricted, and the row filter hides them.
3. No. Every cell has at least 11 members, which is the limit.
4. The check reports one EXTRA grant. With `--fix`, it is taken away.

See [Masking and de-identification](5-masking-and-de-identification.md).

</details>

### 4. Evidence

1. `python3 ops/lineage.py claims_prod.gold.member_month` and `… gold.member_month paid`.
2. `python3 ops/audit.py --who claims-analyst --denied` (events arrive in about 5–15 minutes).
3. `bash infra/45-key-vault.sh`; then `ops/as.sh claims-analyst secrets get-secret claims-kv pseudo-key`.
4. `bash infra/47-retention.sh`: read the lifecycle rule, the quarantine dry run and the Delta retention properties.
5. *(PAID, about $0.10)* Run the governance job, and read the scanner’s log lines.

<details markdown="1"><summary>Show the answer</summary>

1. Gold comes from `silver.claims`. Its column `paid` comes from `amount` and `status`.
2. You see every refusal, with the time, the object and the reason.
3. The analyst sees the names of the scopes, but may not read the key.
4. Files move to cheaper storage after 30 days and are deleted after 7 years. No row in quarantine is older than 90 days yet.
5. Before the policy was applied, the scanner found 11 sensitive columns without a tag, and failed. Afterwards, all 11 have one.

See [Metadata, scanning and lineage](6-metadata-scanning-and-lineage.md), [Auditing, encryption and secrets](7-auditing-encryption-and-secrets.md) and [Retention, quality and compliance](8-retention-quality-and-compliance.md).

</details>

## Independent exercises

### A. An access review

Write one SQL query over `claims_prod.information_schema` that lists every grant held by a role (not the owner), with the classification tag of the table or schema. Flag `REVIEW` when a restricted table is readable by anyone but the engineer.

<details markdown="1"><summary>Show the answer</summary>

The first statement in `queries.sql`, run with `ops/sql.sh`, returned 11 grants. None was flagged `REVIEW`: only the engineer reads restricted tables, which is its purpose.

It did reveal one real gap: **`ops.environment` has no classification**. It is a Chapter 26 table that the policy never listed. Add it to `ClaimsPolicy.tables` (internal; steward: platform) and apply again.

</details>

### B. A new detector

Teach `Detect` to recognize Medicare Beneficiary Identifiers, using CMS’s published format: 11 characters, position types C A AN N A AN N A A N N, never the letters S, L, O, I, B, Z, and optional dashes. Write the tests first: CMS’s example `1EG4-TE5-MK73` with and without dashes, a forbidden letter, a member id, and the column-name fallback.

<details markdown="1"><summary>Show the answer</summary>

Copy `Detect.scala` over `src/main/scala/gov/Detect.scala`, and `MbiSpec.scala` into `src/test/scala/gov/`. Then run `sbt "testOnly gov.MbiSpec gov.DetectSpec"`: 9 tests pass.

The pattern follows CMS’s format, C A AN N A AN N A A N N, excluding S, L, O, I, B, Z, with optional dashes. CMS’s own example `1EG4-TE5-MK73` matches.

</details>

### C. Retention from tags

In SQL, read every table’s `retention` tag from `information_schema.table_tags` and compute its cutoff date: today minus the retention in years. A scheduled job would delete older rows.

<details markdown="1"><summary>Show the answer</summary>

The second statement in `queries.sql`. Seven tables have a retention in years, and each gets its cutoff date: for example, 7 years gives 2019-12-05, as run on 2026-12-05.

`silver.members` is not in the list, because its retention, "7 years after coverage ends", depends on an event rather than a fixed date. Such rules need a coverage-end date column and a job, not just a tag.

</details>
