---
chapter: 25
---

# Practice for chapter 25


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Guided exercises

### 1. Unit tests for rules

1. Run one suite: `sbt "testOnly pipe.ValidateSpec"`. Read each test name: it should read like the rule.
2. Open `TransformSpec.scala`. Find the test for the "zero is allowed" boundary.
3. Run only the fast tests: `sbt "testOnly * -- -l pipe.Slow"`. Note how long they take.

The lessons of this chapter show this step by step, with the real results.

### 2. Contracts, properties and edge cases

1. Read `src/test/resources/contracts/claims_v1.json` and `ContractSpec.scala`.
2. Read the fixtures and, for each row, write down what you expect: valid or quarantined (and why), and which version survives.
3. Run `sbt "testOnly pipe.PropertySpec pipe.ContractSpec"`.

The lessons of this chapter show this step by step, with the real results.

### 3. Integration, regression and CI

1. Run the slow tests: `sbt "testOnly * -- -n pipe.Slow"`.
2. Open `target/test-reports/` and look at one XML report.
3. Run `bin/ci.sh` and read its three stages.

The lessons of this chapter show this step by step, with the real results.

### 4. Break it on purpose

1. In `Transform.latest`, order by `version` only. Run `sbt "testOnly pipe.LatestSpec pipe.RegressionSpec pipe.PipelineSpec"`. Which tests fail? Which pass, and why?
2. Restore it. In `Transform.gold`, count `APPROVED` claims as paid. Run `GoldSpec` and `RegressionSpec`. Which one catches it?
3. Restore it. Add a fixture file with an extra `currency` column. Run `ContractSpec`. Delete the file.

The lessons of this chapter show this step by step, with the real results.

## Independent exercises

### A. A new rule, test-first

The business adds a rule: a claim amount above 100,000.00 must be quarantined as `amount over limit`.
Write the tests first (over the limit, exactly at the limit, a negative amount, an amount too large for `DECIMAL(12,2)`), see them fail, then add the rule.

<details markdown="1"><summary>Show the answer</summary>

Tests (`AmountLimitSpec`): 100,000.01 → `amount over limit`; 100,000.00 → valid (the boundary); -1 → only `bad amount`; 99,999,999,999.00 → `bad amount` (too large for `DECIMAL(12,2)`, so parsing gives null: not a crash).
The rule, added to `Transform.validate`:

```scala
rule("amount over limit", col("amount") > lit(BigDecimal("100000.00"))),

```
Written first, the over-the-limit test fails (no issue reported); after the rule, all four pass, and the six existing `ValidateSpec` tests still pass.

</details>

### B. Properties of gold

Write a property test for `Transform.gold` on generated silver data (fixed seeds): the sum of `claims` equals the number of silver rows; the sum of `paid` equals the sum of amounts of `PAID` claims; there is one row per member and month.

<details markdown="1"><summary>Show the answer</summary>

`GoldPropertySpec`: for 6 seeds, 60 generated silver rows (5 members, 3 months, all statuses):

- `sum(claims)` in gold = number of silver rows;
- `sum(paid)` in gold = sum of `amount` for `PAID` rows in silver (both treated as 0 when null);
- exactly one gold row per (member_id, month).

</details>

### C. Your own debt register entry (no code)

Pick one shortcut in the pipeline that is not yet in `docs/tech-debt.md`. Write it as a row: the debt, the risk, a measurable trigger, and the effort.

<details markdown="1"><summary>Show the answer</summary>

| id | debt | risk if left | trigger to fix | effort |
|----|------|--------------|----------------|--------|
| TD-7 | The 'as of' date defaults to the run’s input; nothing checks it against the calendar | a mistyped date silently accepts future service dates | the first quarantine count that drops to zero unexpectedly | S: reject an as-of more than 1 day from today, with a test |

</details>
