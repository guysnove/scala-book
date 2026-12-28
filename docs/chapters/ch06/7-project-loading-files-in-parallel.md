---
chapter: 6
lesson: 7
---

# Project: loading files in parallel

## The design

{{diagram 06-050}}

The project is an application that loads files at the same time, with validation, error reporting and safe failure handling. A manifest lists the files to load. The Reader loads each file in its own Future, so they’re read in parallel, and turns any failure, like a missing file, into a value. Validate turns each line into an Either: a transaction, or an `IngestError`.

The errors are a sealed trait: every way ingestion can fail, as a type. `removeDuplicates` is a fold across all files, because a duplicate id can span files. And Main and Report produce the summary, two output files, and an exit code that tells a scheduler whether the run was complete or partial.

## The files

{{code 06/async-ingestion/data/manifest.txt 1-4}}

The manifest: four branch files. In the incoming folder, only three exist. Leeds is missing on purpose, because in real life files are late, renamed or never arrive.

{{code 06/async-ingestion/data/incoming/branch-cardiff.csv 1-25}}

The Cardiff file has the columns id, date, account, type and amount. Synthetic data, with realistic problems planted. A date that doesn’t exist, 31 November. An amount with a comma in it, which adds a sixth field. And an id, CDF-0009, that appears twice.

## The model, with every error as a type

{{code 06/async-ingestion/src/main/scala/ingest/Model.scala 1-27}}

`Kind` has a parse function that returns an `Option`. A `Transaction` remembers which file and line it came from: essential for tracing any number back to its source. That’s called lineage. And `IngestError`: eight cases, from a file that can’t be read, to a duplicate id that records where the first copy was seen. Each carries exactly the details needed to explain it. `FileResult` groups one file’s results.

## Check one line

{{code 06/async-ingestion/src/main/scala/ingest/Validate.scala 1-22}}

`field` checks a required field isn’t empty, returning the trimmed value or a `MissingField` error. And `line` is a for-comprehension over `Either`s. The field count; the id; the date, present and valid; the account; the type; and a positive amount. Each step either continues with a value, or stops with a precise error. Seven checks, one readable block, and no exceptions escape.

## Remove the duplicates

{{code 06/async-ingestion/src/main/scala/ingest/Validate.scala 23-34}}

`removeDuplicates` folds over every parsed transaction, carrying three things: a map of ids already seen, with where they were seen; the transactions kept; and the duplicate errors. For each transaction: if its id was seen before, record a `DuplicateId` error naming the first location; if not, remember it and keep it. A pure function: same input, same output, easy to test.

## Read the files, all at once

{{code 06/async-ingestion/src/main/scala/ingest/Reader.scala 1-22}}

`readFile` returns a Future of an Either: later, either an error or a `FileResult`. It takes an implicit `ExecutionContext`, like every function that works with `Future`s. Inside the Future, Using reads the file and always closes it, and returns a Try, converted to an Either. A failure to read becomes a `FileUnreadable` value, naming the exception. Before it skips the first line, it checks that this line really is the header. An empty file, or a file without a header, gives a `WrongHeader` error. Without that check, an empty file would look like a perfect success, and a file without a header would lose its first record. Otherwise every line after the header is validated, with its real line number. And recover catches anything unexpected, so the Future itself never fails: every outcome is a value.

## Errors in words

{{code 06/async-ingestion/src/main/scala/ingest/Report.scala 1-28}}

`Describe[A]` is a type class, like Show: how to explain a value in words. The instance for `IngestError` is one pattern match, with a case for each kind of error. Because `IngestError` is sealed, if someone adds a new kind of error and forgets to describe it, the compiler will say so. The last section of this lesson proves it. And `writeLines` is the only place that writes files; `Using` makes sure that each file is closed. It also asks `checkError`: a `PrintWriter` stays silent when a write fails, for example on a full disk, so we must ask it.

## The main program

{{code 06/async-ingestion/src/main/scala/ingest/Main.scala 1-30}}

At the top is the implicit `ExecutionContext` that every `Future` will use. `Using` reads the manifest. `Future.traverse` starts `readFile` for every file at once, and gives a single Future of all the results. Await, the one place we wait, at the edge, with a timeout. Then `partitionMap` separates the errors from the results, the duplicates are removed, and all errors end up in one list.

{{code 06/async-ingestion/src/main/scala/ingest/Main.scala 32-49}}

Every error is printed through the Describe type class. Totals by type, with `groupMapReduce`. Two output files: the accepted transactions as CSV, and the error report. And if any file couldn’t be read, the program says PARTIAL and exits with code 2. Schedulers, which you’ll meet in Chapter 19, use exit codes to decide whether to alert someone or retry.

## Run it

{{output 06-060}}

Four files are loaded at the same time, in a fraction of a second. Leeds could not be read. There are eight errors, each with its file and line: a date that doesn’t exist, six fields instead of five, an unknown type, a negative amount, a missing account, and two duplicates. CDF-0003, a Cardiff id, turned up in the Swansea file, and the message says where it was first seen.

53 transactions are accepted. The last line says PARTIAL: one file could not be read. And sbt reports the exit code 2, exactly as designed. The run did everything it safely could, and told us precisely what it couldn’t.

{{output 06-061}}

The error report, ready for whoever owns the source data, and the first lines of the accepted transactions, each with the file it came from.

## A new rule: no dates in the future

A new requirement: transactions dated in the future must be rejected, as a new, distinct kind of error. We add the new case to the error type, and let the compiler tell us what else must change.

```scala
case class FutureDate(file: String, line: Int, date: LocalDate) extends IngestError
```

This is one new line in `Model.scala`. Immediately, the compiler points at `Report.scala`: it doesn’t know how to explain the new error yet.

{{output 06-064}}

In `Validate`, “today” is fixed at 28 November 2026, so that the result is always the same; in production you’d pass the date of the run in. And there is one new step in the for comprehension, right after the date is parsed: the date must not be after today, or the result is a `FutureDate` error.

And `Describe` gets one new case.

## Run it with the new rule

{{output 06-068}}

We also added a test line to the Swansea file, dated 2 December. The errors section now has nine entries, and the last line of Swansea is rejected: `2026-12-02` is in the future. A new rule, a new error type, and the compiler guided every change.

{{ask 06-069}}
