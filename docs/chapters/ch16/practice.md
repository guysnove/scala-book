---
chapter: 16
---

# Practice for chapter 16


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Profile a batch

Profile batch 2: nulls, distinct values, minimum and maximum, frequencies and formats. Explain why the text minimum and maximum of `billed` are misleading.

<details markdown="1"><summary>Show the answer</summary>

See this chapter and `chapter_runs.log`, sections `profile`, `duplicates`, `p_*` and `r_*`.

</details>

### 2. Validate and quarantine

Generate the rules from the contract. For each row, collect the names of every failed rule. Split the rows into valid and quarantine, then reconcile.

The lessons of this chapter show this step by step, with the real results.

### 3. Gate and alert

Run the three batches: one published with warnings, one held at the gate, one rejected by the contract. Read the report and the alert files.

The lessons of this chapter show this step by step, with the real results.

### 4. Add a rule as data

Add `billed_plausible` (`billed <= 2000`, accuracy, warn) to the contract. Validate batch 1 again. How many rows does the new rule flag? Did the number of valid rows change?

<details markdown="1"><summary>Show the answer</summary>

```
|billed_plausible       |accuracy    |warn    |213   |1.065     |
... (the other rules unchanged)
valid rows: 19735 (a warn rule flags rows but does not reject them)

```
The rule is added as data, with `base.copy(rules = base.rules :+ RowRule(...))`. The framework itself is unchanged. In practice you would add it to the contract file as a minor version (1.1). It is compatible because it is a new warning, not a stricter error.

</details>

## Independent exercises

### A. A late batch

Move batch 1’s `service_date` and `received_at` back by 4 days. Show that the `fresh` check fails, with a limit of 72 hours.

<details markdown="1"><summary>Show the answer</summary>

```
fresh: hours_since_latest(received_at) = 102.0 hours -> FAIL (limit 72)

```
Every row is still valid. Timeliness is a property of the batch.

</details>

### B. Re-sent claims

Write a dataset check for probable duplicates across keys. Match on the same member, provider, service date, diagnosis and billed amount. Use warn above 0 and fail above 0.001. Run it on batches 1 and 2.

<details markdown="1"><summary>Show the answer</summary>

```
2026-11-01: 0 probable re-sent claims, rate 0.0000 -> PASS
2026-11-02: 51 probable re-sent claims, rate 0.0025 -> FAIL

```
A match is "probable" because two identical consultations on the same day are possible. Flag them for review; never delete them automatically.

</details>

### C. A scorecard

From `dq.rule_metrics` and `dq.check_results`, produce:

- a score per dimension per batch;
- the PASS, WARN and FAIL counts per batch.

Explain how your score is calculated.

<details markdown="1"><summary>Show the answer</summary>

```
|validity    |99.22   |91.89   |
|integrity   |99.42   |93.98   |
|consistency |99.65   |96.24   |
|completeness|99.81   |98.12   |
|accuracy    |99.86   |98.88   |
batch 2026-11-01: 2 PASS, 4 WARN, 0 FAIL;  batch 2026-11-02: 2 PASS, 0 WARN, 4 FAIL

```
Score = 100 − the sum of the failure percentages of that dimension’s rules. There is no standard formula, so document yours. A malformed diagnosis code counts in two dimensions: validity (format) and integrity (existence).

</details>
