---
chapter: 7
---

# Practice for chapter 7


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise latest-wins}}

## Guided exercises

### 1. A new rule, test first

Requirement: cash withdrawals above £300 are rejected; the limit is configurable (`processor.rules.max-cash-withdrawal`).

1. In `RulesSpec`, write the boundary test first: £300.00 passes, £300.01 is rejected. Run it: it must fail to compile or fail.
2. Add `CashLimit(amount, limit)` to `Violation`, `maxCashWithdrawal` to `RuleSettings`, the rule to `Rules.all`, the setting to `application.conf` and `AppConfig`.
3. `sbt test`, then `sbt app/run`: which transactions are now rejected?

<details markdown="1"><summary>Show the answer</summary>

`RulesSpec`: `Guided 1: cash withdrawals up to the limit pass, one penny more is rejected`: passes.

- New: `Violation.CashLimit`, `Rules.cashLimit`, `RuleSettings.maxCashWithdrawal`, `rules.max-cash-withdrawal = 300.00`, read in `AppConfig`.
- `sbt app/run`: still 55 accepted. No transaction is rejected for cash, because every cash withdrawal in November’s file is £20–£100. The rule is ready for the day it’s needed, and the test proves it works.

</details>

### 2. Configuration overrides

1. `sbt app/assembly`.
2. Run with `TXN_OUTPUT_DIR=/tmp/txn-out`; find the reports.
3. Run with `-Dprocessor.rules.overdraft-fee=10.00`; what changes in `summary.txt`?
4. Copy `application.conf`, misspell a key, run with `-Dconfig.file=<your copy>` and read the start-up error.

<details markdown="1"><summary>Show the answer</summary>

```
$ TXN_OUTPUT_DIR=/tmp/txn-out java -jar txn-processor.jar      → reports written to /tmp/txn-out/
$ java -Dprocessor.rules.overdraft-fee=10.00 -jar …            → NW-2001 fees 10.00, closing -85.77 (was 15.00, -90.77)
$ java -Dconfig.file=/tmp/bad.conf -jar …   (overdraft-fee misspelt)
ERROR Main$ - invalid configuration: /tmp/bad.conf: 16: No configuration setting found for key 'overdraft-fee'
exit code: 1

```

</details>

### 3. A test double for a new port

Add `trait Notifier { def notify(subject: String, body: String): Try[Unit] }`. The pipeline calls it when the result is not `Completed`. Production: `LogNotifier` (an ERROR log line). Tests: `RecordingNotifier`. Prove that a strict limit sends exactly one notification, and a normal run sends none.

<details markdown="1"><summary>Show the answer</summary>

`Notifier` trait; `LogNotifier` in production; `Pipeline` notifies when the result is not `Completed`. Test `Guided 3: a strict limit sends exactly one notification; a normal run sends none` passes; the subject sent is `txn-processor 2026-11: exit code 2`.

</details>

### 4. Git and GitHub, for real

Create a repository on your own GitHub account and push the project. Branch `feature/cash-limit`, commit Guided 1 in small steps, push, open a pull request, let `.github/workflows/ci.yml` run, review it with `docs/CODE_REVIEW.md`, and merge.

<details markdown="1"><summary>Show the answer</summary>

Done on your own account, so there’s no book output to show. Check: the pull request shows the `ci` workflow passing before you merge.

</details>

## Independent exercises

### A. A monthly comparison

A pure function in `core` comparing spending by category with the previous month’s `accepted.csv` (if present); tested; a missing file is a note, not a failure.

<details markdown="1"><summary>Show the answer</summary>

`core/Compare.scala` (pure) + `CompareSpec` (2 tests, passing): categories appearing in only one month are included; a change from zero has no percentage (`None`); deposits are ignored when reading a previous `accepted.csv`.

</details>

### B. A performance guard

A ScalaTest that builds 200,000 transactions in memory and fails if `Processor.run` takes longer than 5 seconds. Break performance on purpose (e.g. `:+` instead of `::` in the fold) and watch it fail.

<details markdown="1"><summary>Show the answer</summary>

`Independent B: 200,000 transactions are processed in under 5 seconds`: passing; measured 3.12 s and 1.75 s on two runs on the computer used for this book (timings vary).

</details>

### C. A JSON summary

Write `summary.json` too, with a JSON library (e.g. `"com.lihaoyi" %% "ujson"`). Add the dependency, inspect `app/dependencyTree`, and test the output with the recording sink.

<details markdown="1"><summary>Show the answer</summary>

`"com.lihaoyi" %% "ujson" % "4.4.3"` added to `app`. `JsonReport.summary` writes `summary.json`; the pipeline test checks it is written and contains `"accepted": 1`. Real output starts:

```json
{
  "period": "2026-11",
  "accepted": 55,
  "rejected": 5,
  "accounts": [ { "number": "NW-1001", "closing": "261.06" }, …

```
All 25 tests (20 core, 5 app) pass.

</details>
