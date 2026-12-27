---
chapter: 27
lesson: 8
---

# Retention, quality and compliance

## Retention and data quality

### How long to keep what

| Data | Keep | Why | How it’s enforced |
|---|---|---|---|
| claims, members (silver, bronze) | 7 years | company policy for claim records | tag; a scheduled delete job |
| raw landing files | 7 years, Cool after 30 days | same records, rarely read | storage lifecycle rule |
| quarantined rows | 90 days | only for fixing feeds | scheduled DELETE (dry run shown) |
| shares, run logs | 3 and 2 years | reporting, operations | tag; scheduled delete |
| audit logs | 365 days | security review | lifecycle rule on the audit account |
| Delta history | 30 days (files 7) | time travel, recovery | table properties + VACUUM |

Keep data as long as you need it, and no longer. Deleted data can’t leak. A retention schedule says, for each kind of data, how long and why. The periods here are our company’s policy; real ones come from law, contracts and the business. Each row also says how it’s enforced. Storage lifecycle rules for files, scheduled deletes for tables, tags so the schedule is visible in the catalog, and Delta properties for how long old versions are kept for time travel.

### The rules at work

{{output 27-070}}

A lifecycle rule on the landing files: to the cheaper Cool tier after 30 days, deleted after 2,555 days, which is seven years. The quarantine dry run: zero rows are older than 90 days, because all our data is from November. The schedule is in place for when they are. And Delta: old table versions are kept 30 days, removed files seven, and a VACUUM dry run shows no files to delete yet. Time travel is for recovering from mistakes, not a retention policy. After VACUUM, old versions are gone.

### The table checks its own data

{{output 27-071}}

`silver.claims` now has two CHECK constraints from the policy: amounts are never negative, and the status is one of four values.

### Whoever writes, and with whatever tool

{{output 27-072}}

The engineer, in dev, where it’s allowed to write, tries to insert a claim with a negative amount. Refused, by the table itself, naming the rule and the value. Not by the pipeline’s validation, which this insert bypassed, but by Delta. A rule in the table can’t be skipped by a tool that forgot to check.

### The whole picture of data quality

<div class="cards"><div><h4>Rules with owners</h4><p>Each rule has a steward who decides it and answers for it: claims operations owns the amount and status rules.</p></div><div><h4>Enforced in layers</h4><p>Pipeline validation and quarantine (Ch. 25), table constraints (here), the quality gate (Ch. 26 exercise).</p></div><div><h4>Measured</h4><p>Quarantine counts in the run log; scan results in ops. Trends tell you a feed is getting worse.</p></div><div><h4>Visible</h4><p>Auditors read run logs and scan results; nobody needs access to claims to see quality.</p></div></div>

### The auditor reads the scan results

{{output 27-074}}

The auditor can see the results of each scan: first 11 columns without a tag, then 11 with one. For this, the schema `ops` is enough.

## Compliance and enterprise scale

### What the law asks for

| Framework | Applies to | What it asks of a data platform |
|---|---|---|
| HIPAA Privacy Rule | US health plans, providers, their business associates | minimum necessary use; de-identification standards; individuals' rights |
| HIPAA Security Rule | the same, for electronic PHI | risk analysis; access control; audit controls; integrity; transmission security |
| HIPAA Breach Notification | the same | notify affected people, HHS, sometimes the media, after a breach |
| GDPR / state privacy laws | personal data of EU residents / US state residents | lawful purpose, minimization, retention limits, access and deletion requests |
| SOC 2 | service organizations (a voluntary audit) | evidence that security controls exist and operate over time |

These are ideas for engineers, not legal advice. For a US health plan, HIPAA is central. The Privacy Rule: use the minimum necessary, standards for de-identification, individuals’ rights. The Security Rule, for electronic PHI: a risk analysis, access control, audit controls, integrity, and secure transmission. The Breach Notification Rule says who must be told after a breach. Privacy laws like GDPR, and US state laws, add purpose, minimization, retention limits, and people’s right to see or delete their data.

And SOC 2 is an audit that asks for evidence that controls exist and operate over time. Notice how many of these map onto what we built. Access control: grants and masks. Audit controls: the audit logs. Integrity: constraints. Transmission security: TLS. Minimization: masks, the aggregate share, retention. And evidence: tests, scans, logs. Compliance is mostly governance, done consistently and provably.

### Governance in a large company

<div class="cards"><div><h4>Identity</h4><p>Entra ID groups via SCIM; access requested, approved, reviewed quarterly.</p></div><div><h4>Structure</h4><p>Catalogs per domain and environment; domain owners; one standard.</p></div><div><h4>Policy by tag</h4><p>Masks attached to tags: tag a new column PII and it’s masked.</p></div><div><h4>Platform</h4><p>Account admins; system tables; workspaces bound to catalogs.</p></div><div><h4>Automation</h4><p>Policy in CI (Ch. 28); scans of new tables; scheduled drift checks.</p></div><div><h4>People</h4><p>A council, stewards with time, training. Tools don’t replace accountability.</p></div></div>

With tags, a new column that is marked as personal data is masked everywhere, without another line of SQL. Databricks offers such policies. This chapter masked single columns, which is easier to follow.

### What was real, and what was not

| Really done | Only described, and why |
|---|---|
| the policy as code, with rules and tests; 99 statements applied in prod | groups for a whole account: they need an account administrator |
| roles, access tests as each role, the drift check | system tables for audit and lineage: the same reason |
| masks, a row filter, constraints, pseudonyms, small groups | policies by tag; keys managed by the customer |
| the scanner, which failed and then passed; lineage | a second layer of encryption: only possible when the account is created |
| the vault, audit logs, retention rules | a review by a lawyer |
