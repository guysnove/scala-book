---
chapter: 25
lesson: 2
---

# Unit tests with ScalaTest

## The build file

{{code 25/claims-pipeline/build.sbt 8-26}}

The build file. `ScalaTest`, version 3.2.19, as a test dependency: it’s on the class path for tests only, never shipped with the pipeline. And how tests run. Fork true: in a separate JVM, with the same Java options Spark needs, and a one gigabyte heap, plenty for test data. Parallel execution false: suites run one after another, because they share one local Spark. And two arguments for `ScalaTest`: show each test’s duration, and write JUnit style XML reports into `target/test-reports`, the format every CI server reads.

## One Spark for all tests

{{code 25/claims-pipeline/src/test/scala/pipe/SparkTestSuite.scala 25-47}}

Starting Spark takes seconds; a unit test should take milliseconds. So every suite shares one local session, created lazily the first time a test needs it. Tuned for tiny data: two shuffle partitions instead of 200, and Delta reading its own log with two partitions instead of 50. That second setting halved our integration tests, from about a minute each to about 30 seconds. UI off, logs quiet, time zone fixed to UTC, so date tests give the same answer on every laptop.

## Two small helpers

{{code 25/claims-pipeline/src/test/scala/pipe/SparkTestSuite.scala 13-38}}

The base trait every suite extends. First, a tag: Slow. Tests that touch files and Delta tables carry it, so we can run everything else in seconds, or only the slow ones. `rawRows` builds a data frame from rows written as text, with the raw schema of the claim files. A test can say: this one row, with an empty member, and nothing else. And `assertSameRows` compares two data frames as sets of rows, ignoring order, because Spark doesn’t promise an order. When they differ, it prints what’s missing and what’s unexpected, not just “false”.

## What we test first

{{code 25/claims-pipeline/src/main/scala/pipe/Transform.scala 7-37}}

The logic we test first. Parse turns text into types: trims, upper cases, and uses `try_cast`, `try_to_date` and `try_to_timestamp`, which return null instead of failing. Amounts lose thousands separators and dollar signs. Validate adds an issues column. Each rule is a name and a condition: when the condition is true, the name goes into the array. Eight rules. Array compact removes the nulls, so a valid row has an empty array, and a row that breaks three rules lists all three. That design makes the rules easy to test one at a time.

## Unit tests

{{code 25/claims-pipeline/src/test/scala/pipe/TransformSpec.scala 23-53}}

Unit tests. Each one builds a few rows, runs one function, and checks an exact answer. Here: version “two” in words, month 13, amount “n/a”, updated “yesterday”. Parse must return nulls for all four, and not fail. For the rules, a tiny helper: issues of a row, against a fixed “as of” date. And one valid row, ok, that each test changes in exactly one place. So the test reads like the rule: minus five is a bad amount; zero is allowed, because a denied claim pays nothing. Boundaries like zero are where rules break, so they get a test of their own.
