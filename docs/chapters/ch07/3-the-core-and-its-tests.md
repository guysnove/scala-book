---
chapter: 7
lesson: 3
---

# The core, and its tests

## The core: pure business logic

### The model

{{code 07/txn-processor/core/src/main/scala/txn/core/Model.scala 1-31}}

`Kind` and `Segment` are sealed traits with case objects. `Kind.all` lists them, handy for reports and tests. A `Transaction` is a final case class: `final` means nobody can extend it, which keeps equality and pattern matching predictable. `signed` gives the amount with a sign.

{{code 07/txn-processor/core/src/main/scala/txn/core/Model.scala 34-39}}

An Account has a segment, which decides its overdraft limit. And `RuleSettings`: the business settings as plain data, passed in from the app module.

### The parser

{{code 07/txn-processor/core/src/main/scala/txn/core/Parser.scala 17-44}}

`required` returns a trimmed field that isn’t empty, or a `MissingField` error. `Option(text)` also guards against a null. `transaction` is a `for` over `Either`s, as in Chapter 6: the number of fields, the id, the date, the account, the kind, the category, and a positive amount. The first problem stops the chain, and is returned with its line number.

### Rules are functions

{{code 07/txn-processor/core/src/main/scala/txn/core/Rules.scala 1-28}}

`Rule` is another name for a function type. It takes a transaction, the current balance and the account, and returns either a `Violation` or nothing of interest (`Unit`). So the rules are just functions.

`singlePaymentLimit` takes the settings and returns a `Rule`: currying again, set up once. `overdraft` looks up the limit for the account’s segment, and checks the balance after the transaction. Deposits always pass. And `check` runs a list of rules with a fold over `Either`s: the first violation wins, and later rules don’t run.

### The heart: one fold over all transactions

{{code 07/txn-processor/core/src/main/scala/txn/core/Processor.scala 22-49}}

The processor, the heart of the application, and pure. Transactions are sorted by date and id, then folded: the accumulator carries the Outcome so far, and the set of ids already seen. For each transaction, a for over Eithers decides: the account must exist; the id must be new; the date must be in the period; and all the rules must pass.

A Left adds a Rejection, with its reason. A Right applies it: the new balance, an overdraft fee if this transaction took the account from credit into overdraft, and the updated outcome, built with copy. No var anywhere: the state is a value that travels through the fold.

### The summary

{{code 07/txn-processor/core/src/main/scala/txn/core/Summary.scala 15-40}}

`Summary` works out, for each account, opening, money in, money out, fees and closing. `spendingByCategory`, sorted by total then name, so the order is always the same: reports should be deterministic, or every comparison becomes a puzzle. And the largest payments. Remember this one: the profiler, in the lesson on profiling, has something to say about it.

### The life of one transaction

{{diagram 07-030}}

Before we test it, let’s follow one real transaction through the whole system: T0057, Amara’s 49.99 payment, category gambling. It starts as a line of text. The parser turns it into a typed Transaction: every field is valid, so it’s a Right. The processor checks the account exists, the id is new, and the date is in November: all fine.

Then the rules, in order. The single payment limit: fine. Blocked categories: gambling is blocked. A Left, and the remaining rules don’t run. The outcome records a Rejection, holding the transaction and the reason. And at the edges, the app writes it to `rejections.csv` and logs it at DEBUG. Six steps, and only the last one touches the outside world.

## Unit testing with ScalaTest

### Why write tests?

{{diagram 07-031}}

Until now, we’ve checked results by reading them. That doesn’t scale: every change could break something we checked last week. Automated tests check for us, in seconds, every time. Most tests should be unit tests: many of them, each checking one small piece of behavior, running in milliseconds. Fewer integration tests, which check that pieces work together, perhaps with real files.

And very few end-to-end tests of the whole system, which are slow and harder to diagnose. This shape is called the testing pyramid: wide at the bottom, narrow at the top. Our design makes it easy: core is pure, so almost everything can be unit tested, with no files at all.

### Your first test suite

{{code 07/txn-processor/core/src/test/scala/txn/core/ParserSpec.scala 3-30}}

A `ScalaTest` suite. `ParserSpec` extends `AnyFunSuite`, a style where each test is a named function, and mixes in Matchers, which allows readable assertions like `shouldBe`. Each test has a name that describes behavior, in plain words: a valid line becomes a Transaction. The body calls the parser and states the exact expected result. And one test can check several cases: zero, negative, non-numeric and empty amounts must all be `BadAmount`. `matchPattern` checks the shape of the result.

### Test the exact limit

{{code 07/txn-processor/core/src/test/scala/txn/core/RulesSpec.scala 1-29}}

`RulesSpec`. Test data built in the test itself: settings, a student account with £40, and a helper that builds a payment. And the most valuable kind of test: a boundary. A student may go overdrawn to exactly -£100: a payment of £140 from £40 is allowed. One penny more, £140.01, is rejected, with the exact balance and limit. Bugs live at boundaries, so tests should too.

One question is easy to miss: does the limit include the £15 fee? Here it does not. The rule checks the payment, and the fee comes after it. So a payment of £140 is allowed, and then the fee takes the balance to -£115. The bank could also decide that the limit includes the fee; then £125 would be the largest payment. Either rule is fine, as long as somebody decides it. A test in `ProcessorSpec` writes our decision down, with payments of £125, £125.01, £140 and £140.01.

### Run all the tests

{{output 07-035}}

`sbt test`, at the root, runs every suite in both modules. The names read like a specification of what the program does. 21 tests, in a couple of seconds, and every one passed.

### A real bug, caught by a test

{{output 07-036}}

Now suppose that someone tidies the overdraft rule and changes `>=` into `>`. It’s one character, and easy to miss in a review.

{{output 07-037}}

Running just `RulesSpec`, with `testOnly`. The boundary test fails: a student may go overdrawn down to exactly the limit. It expected a `Right`, and got a `Left` with an `Overdraft`, and the message names the file and line. One character changed what customers can do, and the test caught it before anyone else did.

{{output 07-038}}

Put the equals sign back, and all five rules tests pass.

## Test doubles

### The pipeline talks to traits

{{code 07/txn-processor/app/src/main/scala/txn/app/Ports.scala 1-23}}

How do you test a pipeline without real files? It has to be designed for that. The pipeline doesn’t read files directly: it talks to two small traits, sometimes called ports. `LineSource` gives lines for a path; `ReportSink` writes lines somewhere. In production, `FileLineSource` reads real files, with Using. And `DirectoryReportSink` writes real files into a folder. Main plugs in these real versions.

### Stand-ins for the tests

{{code 07/txn-processor/app/src/test/scala/txn/app/PipelineSpec.scala 1-27}}

In tests, we plug in test doubles instead. `FakeSource` serves lines from a Map in memory, and fails with File Not Found for anything else. `RecordingSink` writes nothing to disk: it records what would have been written, so the test can inspect it. And `FailingSink` always fails, as if the disk were full: a situation that’s hard to create for real, and trivial to fake.

{{code 07/txn-processor/app/src/test/scala/txn/app/PipelineSpec.scala 35-66}}

With fakes, each outcome takes only a few lines to test. A normal run: the result is Completed, all three reports were written, and the rejections report contains the blocked gambling payment. A missing input file: `exitCode` one. A sink that can’t write: a Failed result with the reason, not a crash. These tests run in milliseconds, touch no files, and cover the error handling architecture completely.

{{ask 07-043}}
