---
chapter: 25
lesson: 4
---

# Integration tests, and CI

## Running tests in CI

### Run one group of tests

{{output 25-016}}

`testOnly` runs one suite. Six tests, all passed. The first took almost nine seconds: that’s Spark starting. The rest take a fifth to half a second each.

### The fast tests

{{output 25-017}}

Everything after `--` goes to `ScalaTest`, and `-l` means: leave out tests with this tag. Suites run in no particular order: latest, streaming, gold, contract.

{{output 25-018}}

Then the 12 property seeds, the parse tests and the validate tests. 33 tests, 33 seconds, including starting sbt and Spark. That’s the loop you run after every change, many times an hour. (This run is from before `ConflictSpec` was added. With it, there are 34 fast tests, and 40 in all.)

### The slow tests

{{output 25-022}}

`-n` means: only tests with the Slow tag. Four integration and incremental tests, the regression test and the quality test: six tests, 74 seconds. Day 1 takes 25 seconds, most of it the first Delta write warming up; the others 10 to 16. Slow, compared with milliseconds, which is exactly why they’re tagged: they run before a merge, not after every keystroke.

### Reports, and a bug in the first script

{{output 25-023}}

The reports option writes one XML file per suite, in JUnit format, which CI servers turn into a list of passed and failed tests. But look at `ValidateSpec`’s report: `tests="0"`. These are the reports after the slow run, and the slow run excluded all six validate tests, so it rewrote that report as empty. Our first CI script ran fast tests, then slow tests, and lost every fast test’s report this way.

### One script for every change

{{output 25-024}}

The fixed script, `bin/ci.sh`: the same three stages a CI server will run in Chapter 28. Fast tests first, so a broken rule is reported in about 35 seconds; their reports are moved to their own folder. Then the slow tests, 72 seconds, with their reports moved too. Then package the jar. 39 tests, and CI passed.

{{output 25-025}}

And now both stages’ reports survive. In the fast folder: four contract tests, two gold, four latest, four parse, 12 property, one streaming, six validate: 33. In the slow folder: four pipeline tests, one quality, one regression: six. Suites a stage excluded show zero tests, which a CI server simply shows as empty. Every number here adds up.

### The same script on a server

The project also contains a GitHub Actions workflow file: on every pull request, check out the code, set up Java 21 and sbt, run the same CI script, and upload the reports. It was not run for this chapter. Chapter 28 sets up a real one, and runs it.

## Integration, streaming and regression tests

### The real pipeline, day after day

{{code 25/claims-pipeline/src/test/scala/pipe/PipelineSpec.scala 12-39}}

Integration tests run the real `Pipeline.run`, with the real fixture files, writing real Delta tables in a temporary folder. Day 1: 13 rows read, and valid plus quarantined must equal read. Every row accounted for: that reconciliation is the single most valuable assertion a pipeline test can make, as long as the three numbers are counted separately. Six quarantined; the comment says which and why, worked out by hand.

Then day 2, on top of day 1: an incremental test. The late copy of version 1 did not undo version 2, and the same version tie went to the later update. And idempotence: run day 2 a second time, and silver and gold must be exactly the same, row for row. That’s what makes a failed run safe to simply run again.

### A test for a stream

{{code 25/claims-pipeline/src/test/scala/pipe/PipelineSpec.scala 51-79}}

A streaming test. `MemoryStream` is a source you feed from the test. The streaming version of our rules reads from it, and writes to a memory sink we can query. Two micro batches. In the first, a valid claim and a negative amount. In the second, the same claim and version again, a duplicate, and a new claim. `processAllAvailable` makes each batch run to completion before we continue. Expected: C1 once, C3, and nothing else. The test passed: the invalid row was dropped, and the duplicate in a later batch was recognized, because its id was still in state.

### Compare with an approved result

The regression test. Run day 1 and day 2, read gold, sorted, as lines of text. And compare with a golden file: gold after day 2, checked by hand and approved, kept in the repository. Any change to any number fails the build until someone looks at it. If the change is intended, they regenerate the file, and the difference is visible in the pull request, for the reviewer to question.
