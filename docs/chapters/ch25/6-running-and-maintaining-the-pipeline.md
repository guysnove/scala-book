---
chapter: 25
lesson: 6
---

# Running and maintaining the pipeline

## Running the pipeline by hand

### Run it by hand

{{output 25-035}}

Tests aside, the pipeline also runs by hand, which is how you debug it. A small script copies the two fixture days into a landing folder: synthetic claims, nothing real.

{{output 25-036}}

`sbt run`, with the landing folder, the lake folder, the day, and the ’as of’ date. Two log lines, each one JSON object. Start: day 1, one file. Done: 13 read, seven valid, six quarantined, and seven plus six is 13. Silver has five claims: seven valid rows, minus the older version of C001, minus the duplicate of C011. Gold has four rows: one per member and month.

{{output 25-037}}

Day 2: six read, all valid. Silver grows to seven: C012 and C013 are new, the others were updates or the stale version of C001. Gold, six rows.

{{output 25-038}}

And day 2 again, as an operator would after a failure they weren’t sure about. The same six rows read, and silver and gold the same size, seven and six. The integration test proved more: the same rows, value for value.

{{output 25-039}}

And a day with no files: the run refuses, with a clear message, no input files for 9 November, and a non-zero exit code, so a scheduler marks it failed and someone looks. Nothing was written. Compare that with the case study at the end of this chapter.

{{output 25-040}}

The log file: six lines, a start and a done for each of three runs; the failed run stopped before its first log line. Because every line is JSON with a run id, a machine can search it: all runs where quarantined jumped; everything about one run. When a day looks wrong, this is step one of debugging: compare its counts with a normal day’s.

## Maintaining the pipeline

### Find a bug in five steps

{{diagram 25-041}}

When something goes wrong in production, a fixed order saves hours. First, read the structured log: which run, which step, and how the counts differ from a normal day. Second, reproduce it: the same input files, locally or in a test. Third, shrink it: remove rows until the fewest that still fail remain, often just two, as with BUG-17. Fourth, write that as a failing test, named after the bug. Only then, fifth, fix the code, and watch that test and the whole suite pass. The test stays forever, so the bug can’t return.

### What to look for in a review

- Does every changed rule have a test that failed before the change?
- What happens with null, empty text and values that can’t be read?
- Is the order in “the latest” complete, so that there is never a tie?
- Can the day run twice with the same result?
- Do the counts add up: read = valid + quarantined?
- Are changes to schemas and approved results on purpose, and announced?
- Is there a new `collect()`, UDF or shuffle without a reason?
- Are there passwords or real personal data in code, tests or logs?

### Write down what you postpone

| What we postponed | What happens if it stays | When to do it |
|---|---|---|
| gold is calculated completely every time | it gets slower as silver grows | more than 50 million rows, or 20 minutes |
| bronze is never cleaned | storage grows forever | when there is a rule for how long to keep data |
| the rules are code | every new rule needs a release | more than one new rule each month |
| quarantined rows can’t be loaded again | they must be sent again | the first time someone asks |
| only we check the contract | the producer can still break it | after the second accident |

Technical debt is fine, if you know you have it. The project keeps a register: each shortcut we took, what it risks, and the trigger that says it’s time to pay it down. Gold is recomputed in full every run: simple, and fine until silver is large. Bronze is never cleaned up. Rules are code, so changing one needs a release. Quarantined rows can’t be replayed after a fix. And the contract is only checked on our side. None of these is urgent today; each has a measurable trigger, and the register is reviewed every month, so debt is a decision rather than a surprise.

### Healthy for years

| Change with tests | Update on purpose | Write for the next person | Watch it run |
|---|---|---|---|
| change the structure only while all tests pass | a new Spark version gets its own branch and all tests | update the documents together with the code | numbers for every run, and a warning when they are unusual (Chapter 29) |

Four habits keep a pipeline healthy for years. Refactor only under tests: change structure while the suite is green, and run it after every step; the golden file proves the output didn’t move. Upgrade deliberately: a new Spark, Delta or Scala version is its own branch; bump it, run the full suite, and read the release notes for behavior changes.

Document for the next person: the README, the contract, a runbook for failures, and the debt register, updated in the same pull request as the code. And watch it run: structured logs and reconciled counts on every run, with alerts when the numbers move outside their normal range, which is Chapter 29.
