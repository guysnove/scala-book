---
chapter: 6
lesson: 8
---

# Case study and common mistakes

## Case study

### Ariane 5 again: an exception nobody handled

In Chapter 2 you read about the Ariane 5 rocket and a number that was too big for its type. Look at the same accident once more, now with a different question: what happened after the error?

About 37 seconds after lift-off on 4 June 1996, both of the computers that tell the rocket which way it’s pointing shut down, within a fraction of a second of each other. The rocket veered off course and was destroyed. The Inquiry Board published its report on 19 July. The cause was an exception, during the conversion of a number, that nothing handled.

### What went wrong

{{diagram 06-071}}

The software was largely reused from Ariane 4. One function, used for alignment before launch, kept running after lift-off, although on Ariane 5 it served no purpose. Ariane 5 flew a faster path, so one value became larger than on Ariane 4. Converting it from a 64-bit floating point number to a 16-bit integer overflowed, raising an Operand Error.

Of seven variables at risk of this kind of overflow, four had been protected. This one hadn’t, based on assumptions that held for Ariane 4. And the specification said: on any exception, shut down. The backup unit ran identical software, had failed in the same way a moment earlier, and so both units stopped, leaving no guidance at all.

### Lessons for data engineers

| What happened | Lesson | In this chapter |
|---|---|---|
| a conversion assumed the value would fit | make conversions safe: return Option/Either | Try(...).toEither, validated amounts |
| one exception stopped everything | contain failures; keep going with what’s valid | one missing file → others still processed |
| reused code, with old assumptions | re-check assumptions when the data changes | validate every input, every run |
| the backup failed identically | report partial success honestly | PARTIAL + exit code 2 |

The lessons. A conversion assumed the value would always fit. In our code, every conversion from text, dates and amounts, returns an Either, so a value that doesn’t fit is an error value, not a crash. One exception stopped the whole system. The board recommended confining exceptions, and sending best effort data rather than stopping.

In our ingestion, one missing file doesn’t stop the others. Reused code carried old assumptions. When your data changes, a new source, a new country, a bigger client, recheck what your code assumes, and validate every input on every run. And report partial success honestly, as our exit code does, so the system around you can respond.

## In the real world

### Where you’ll meet this chapter in Spark

| In Spark | It is |
|---|---|
| `Dataset[T]` | a generic type; T is usually a case class |
| `import spark.implicits._` | brings `Encoder` instances into scope: a type class |
| “Unable to find encoder for type …” | a missing implicit instance |
| `count`, `collect` and other actions | they wait for the result, like `Await` |
| the PERMISSIVE mode of the CSV reader | keeps bad records in a separate column, the same idea as our `Either` |

You will meet this chapter again all the time in Spark, which is itself written in Scala, with `Option`, pattern matching and implicits throughout.

## Common mistakes and troubleshooting

### Common mistakes in this chapter

| Mistake | What you see | What to do |
|---|---|---|
| `.get` on an empty `Option` or a failed `Try` | an exception | `getOrElse`, `fold`, `match` or `for` |
| exceptions for expected problems in data | the run stops at the first bad line | `Either`; report, and go on |
| `Await` in many places | slow, or a stuck pool of threads | `Await` once, at the edge |
| no timeout on a `Future` | a run that never ends | `Await` with a time limit |
| a shared `var` changed by several threads | wrong totals, different each run | no shared state; atomics; locks |
| null from Java used directly | a `NullPointerException` later | `Option(javaValue)` |

### Troubleshooting

| You see | Likely cause | What to do |
|---|---|---|
| `could not find implicit value for parameter …` | no instance, or no `ExecutionContext`, in scope | import or define it |
| `type mismatch … is invariant in type A` | an invariant container | convert it, or declare `+A` if it is read-only |
| `Futures timed out after [n seconds]` | something is slow or stuck | look at the task before you raise the timeout |
| `match may not be exhaustive` | a new case in a sealed trait | add the case; the compiler shows where |
