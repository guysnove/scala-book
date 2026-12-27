---
chapter: 6
lesson: 2
---

# Errors as values

## Option, Try and Either

### Three ways to say “this might not work”

|  | `Option[A]` | `Try[A]` | `Either[E, A]` |
|---|---|---|---|
| success | `Some(a)` | `Success(a)` | `Right(a)` |
| failure | `None` | `Failure(exception)` | `Left(error)` |
| says why? | no | yes: an exception | yes: any type you choose |
| use it for | a value that may be missing | calling code that throws | checks with your own error types |
| example | `map.get(key)` | `Try(LocalDate.parse(s))` | `Either[LineError, Tx]` |

Scala has three standard types for results that might not work, and they all share map, `flatMap`, `getOrElse` and for-comprehensions. `Option` is for a value that may be missing, when that is a normal, expected outcome. Use `Try` to wrap code that throws, especially Java code. And `Either` has two sides: `Right` is the success (think “right” as in correct), and `Left` is an error of any type you choose. `Either` is the best tool for validation, because the error can be a precise type of your own.

### The three in code

{{code 06/advanced-scala/src/main/scala/OptionTryEither.scala 1-29}}

`rate` looks up an exchange rate: an `Option`, because a currency may be unknown. `parseAmount` wraps the constructor of `BigDecimal`, which throws on bad text, in `Try`. `validate` returns an `Either[String, BigDecimal]`: bad text becomes a `Left` with a message, a number that isn’t positive becomes a different `Left`, and a good number becomes a `Right`.

`main` shows how to use them: `getOrElse`, `map`, `recover` on a `Try`, `toOption`, and `fold`, which handles both sides at once.

{{output 06-014}}

`map` changes the inside of a `Some` or a `Right`, and passes a `None` or a `Left` through untouched. `recover` turned a failure into 0, and `toOption` turned it into `None`.

{{ask 06-016}}

## Error modeling and safe parsing

### Describe every error as a type

{{code 06/advanced-scala/src/main/scala/ErrorModel.scala 1-33}}

Instead of error messages as text, describe every way a line can be wrong as a type. `LineError` is a sealed trait, and each case class carries exactly the details of its problem: the line number, and the number of fields or the bad text. Each makes its own message.

`parse` returns an `Either[LineError, Tx]`, built with a for-comprehension. `Either.cond` checks the number of fields. `Try(LocalDate.parse(…)).toEither` turns an exception into a `Left`, which becomes our `BadDate`. And for the amount, `toRight` turns an `Option` into an `Either`, by supplying the error for the `None` case. The first step that fails decides the result.

`partitionMap` splits the results in one pass: the `Left`s on one side, the `Right`s on the other. And because errors are types, the program can treat them differently: a `WrongFieldCount` gets an extra note.

{{output 06-018}}

Two lines are valid. Then come the errors, each with its line number, and a count of errors by kind, ready for a report on data quality. Nothing throws, nothing is silently dropped, and every problem is described precisely.

## Exceptions

### throw, try, catch, finally

{{code 06/advanced-scala/src/main/scala/Exceptions.scala 1-31}}

Exceptions are still part of Scala, inherited from Java, and you need to handle them well. You can define your own: `LimitExceeded` extends `RuntimeException`, with useful fields. `throw` stops the current function immediately, and passes the exception up to whoever called it.

`try` runs code. `catch`, with patterns just like `match`, handles the exceptions you choose. And `finally` always runs, whether there was an error or not, so it’s the place to clean up.

`try` is an expression, like `if`: it has a value, either the result of the `try` or of the `catch`. And `Using` opens a resource, like a file, uses it, and always closes it, even if something fails. It returns a `Try`, so a missing file becomes a `Failure` value instead of a crash.

{{output 06-021}}

The second withdrawal throws, so the next `println` never runs. The `catch` reports the message and the account, and `finally` runs. And the missing file is a `Failure`, a value that the program can look at.

### Exceptions or Either?

| Situation | Use | Why |
|---|---|---|
| expected problems in data (bad lines, missing fields) | Either / Option | normal outcomes: count, report, continue |
| calling code that throws (Java, parsing) | Try, then toEither | turn the exception into a value at the boundary |
| a bug: something that should never happen | let it throw | fail fast and loudly; fix the code |
| resources: files, connections | Using / finally | always released |

So when do you use exceptions? Expected problems in data, bad lines and missing fields, aren’t exceptional at all; in data engineering they’re daily life. Use Either or Option, and keep going. When calling code that throws, wrap it with Try at the boundary and convert to your own types. For genuine bugs, things that should never happen, let the exception fly: failing loudly is better than continuing with wrong data. And always release resources with Using or finally.
