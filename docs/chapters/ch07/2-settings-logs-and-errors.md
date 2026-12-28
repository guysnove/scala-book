---
chapter: 7
lesson: 2
---

# Settings, logs and errors

## Environment configuration

### Settings live outside the code

{{code 07/txn-processor/app/src/main/resources/application.conf 1-22}}

Nothing that might differ between environments belongs in the code: file paths, limits, fees. They live in `application.conf`, in the HOCON format used by Typesafe Config. The period is 2026-11. On the next line, the same key comes again, with `${?TXN_PERIOD}`: if that environment variable exists, it replaces the default. The input file, the accounts file, and the output folder, each overridable the same way.

The maximum rejection rate: above 25%, the run counts as failed. And the business rules: the single payment limit, blocked categories, the overdraft fee, and the overdraft limits per customer segment. A business change, like a new limit, is a configuration change, reviewed like code, but without rebuilding.

### Which value wins?

| Priority | Where the setting comes from | Example |
|---|---|---|
| 1 (highest) | a system property on the command line | `java -Dprocessor.output-dir=/tmp/out -jar …` |
| 2 | an environment variable, where the file allows one | `TXN_INPUT_FILE=data/input/dec.csv` |
| 3 | `application.conf` inside the JAR | the defaults above |

Where can a setting come from? Highest priority, a system property, given with `-D` on the command line. Then an environment variable, where the file allows one. Then the defaults in `application.conf`. So the same JAR runs in development, test and production, with different settings. And one rule without exceptions: passwords and keys never go in configuration files or code. They come from the environment, or a secrets vault, as you’ll see in Chapter 27.

### From text to typed settings

{{code 07/txn-processor/app/src/main/scala/txn/app/AppConfig.scala 23-42}}

`AppConfig.load` reads the configuration once, at start up, into a typed case class. Each value is read with its type: the period parsed as a `YearMonth`, strings, a double, lists converted from Java, and money as `BigDecimal`. The rule settings become core’s `RuleSettings` case class: core never sees a configuration file. Everything is wrapped in Try, and turned into an Either with a clear message. A misspelt key or a bad value is caught at start up, with a precise error, not an hour into a run.

## Logging

### A logger instead of println

{{code 07/txn-processor/app/src/main/resources/logback.xml 1-13}}

`println` is fine for learning, but production code uses a logging library: messages get a time, a level and a source, and where they go is decided by configuration, not code. scala-logging is the library we call; Logback does the work, configured by `logback.xml`. The console appender shows INFO and above, with a time, the level and the class. The file appender writes to `logs/txn-processor.log`, with more detail: the date, the thread, the full logger name. And levels: our own code, under txn, logs DEBUG and above; libraries only WARN and above, so their chatter stays out.

### Which level for which message?

| Level | Use it for | In this project |
|---|---|---|
| ERROR | something failed, and a person should look | a file can’t be read; too many rejections |
| WARN | unexpected, but the program goes on | a badly formatted line |
| INFO | milestones of a normal run | started, counts, files written, finished |
| DEBUG | details for finding problems | each rejected transaction, and why |
| **never** | personal data, passwords, card numbers | ids and reasons only, no names |

Choosing levels. ERROR: something failed and a person should look. WARN: unexpected, but the program carries on, like a badly formatted line. INFO: the milestones of a normal run. DEBUG: detail for diagnosing problems, like every rejection. And what never goes in a log: personal data, passwords, card numbers. Logs are copied, shipped and kept for a long time; treat them as if anyone might read them.

{{code 07/txn-processor/app/src/main/scala/txn/app/Main.scala 1-17}}

Main mixes in `LazyLogging`, which gives it a logger named after the class. It loads the configuration: a Left is logged as an error and becomes a failed result; a Right starts the pipeline, with the real file source and report sink. And at the very end, the process exits with the result’s exit code, so whatever started the program knows how it went.

## Error handling architecture

### Decide what every error means

{{code 07/txn-processor/app/src/main/scala/txn/app/Pipeline.scala 7-41}}

How a program treats errors should be decided before it is written, and be written down. A `RunResult` is one of three cases: Completed, exit code 0; `TooManyRejections`, exit code 2; Failed, exit code 1. The comment states the policy. Format problems and rule violations are data: counted, reported, and the run continues. Infrastructure problems, a missing file, an unwritable folder, bad configuration, are failures: logged, exit code 1.

`TooManyRejections` is a quality failure: the reports are still written, but the exit code is two, so someone investigates the source. And run: both input files must be readable, as a for over Eithers. If either fails, the reason is logged and the result is Failed. Otherwise, `readAccounts` reads the accounts. An account line that can’t be read is logged with its line number, because every payment of that account would be rejected as “unknown account”, and someone must be able to find out why. Then processing begins.

### The rest of the pipeline

{{code 07/txn-processor/app/src/main/scala/txn/app/Pipeline.scala 42-66}}

`process`, the rest of the pipeline. Each line is parsed, with its real line number, and `partitionMap` separates format errors from transactions. Each format error is logged as a warning. The processor runs; each rejection is logged at DEBUG, and a summary line at INFO. The three reports are written through the sink, as a `for` over `Try`s: if one write fails, the rest are skipped and the failure is reported. And the quality limit: the share of rejected lines. Above the configured maximum, it’s an error, and the exit code will be two; otherwise, Completed.

### Two families of errors

{{code 07/txn-processor/core/src/main/scala/txn/core/Errors.scala 6-27}}

In core, two error families. `ParseError`: the format of a line was wrong, so it couldn’t even be understood: a `WrongFieldCount`, a missing field, a bad date or amount, an unknown type. Each records the line number. Violation: a perfectly readable transaction that a business rule refused: an unknown account, a duplicate id, a payment over the limit, a blocked category, an overdraft too deep, or a date outside the month being processed. Different families, because they have different owners: format errors go back to whoever produces the file; violations go to the business. Violation is further down the same file.
