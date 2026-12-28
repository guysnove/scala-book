---
chapter: 12
lesson: 6
---

# Your own functions, and reuse

## UDFs and their cost

### Your own function in Spark

{{code 12/spark-transform/src/main/scala/claims/Udfs.scala 1-30}}

A user-defined function is called a UDF. `udf` wraps an ordinary Scala function, so you can use it as a column expression. This one parses the money text, with Try for safety. The same result with our built-in version: `regexp_replace` and `try_cast`. We time both, twice, so the second run is warm. And a UDF registered by name, for SQL.

### What a UDF costs

{{output 12-038}}

Same result. The times: on the first run, the UDF took 1.96 seconds against 1.28 for the built-in version. On the second, warm run, 1.5 against 0.73: the UDF about twice as slow. Timings on a shared two core machine vary, so run it yourself, more than once. The plans show the real issue. For the UDF, the filter on amount sits above the UDF’s output: Spark has to call your function on every row before it can filter.

For the built-in version, the filter contains the whole expression, with `try_cast` and `regexp_replace`, which Catalyst understands, can combine with other steps, and compiles into generated code. A UDF is a black box: no pushdown, no constant folding, and with nulls, your function must handle them itself.

### When to write one

| Prefer built-in functions | A UDF is fine when… |
|---|---|
| there are hundreds: text, dates, arrays, JSON, math | the logic can’t be written with built-in functions |
| Spark can improve them, and they know about null | it is small, well tested, and handles null itself |
| you can see them in the plan | you have measured the cost with real data |
| they work the same from SQL and every language |  |

So: prefer built-in functions. There are hundreds, they’re optimized, handle nulls, and Spark can see inside them. A UDF is fine when the logic really can’t be expressed with built ins: say, a checksum algorithm, or a call to a well tested library. Keep it small, make it handle null, and measure.

## Reusable transformations

### Small functions with names

{{code 12/spark-transform/src/main/scala/claims/Transforms.scala 4-34}}

Instead of one long chain of DataFrame code, we write small named functions in an object called Transforms. First, the common shape: ten columns every source is converted to. money: the text to decimal conversion, written once, used everywhere. `fromSystemA`: trims, casts, parses dates with system A’s pattern, normalizes status, splits the codes, and labels the source. `fromSystemB`: renames camel case fields, parses the American date format with `try_to_date`, which returns null instead of failing, and labels the source.

{{code 12/spark-transform/src/main/scala/claims/Transforms.scala 35-59}}

`withValidation` adds a reason column: the first rule that fails, or null. `dropExactCopies` removes rows that are equal in every column except the source, so a claim that both systems sent counts once. `flagConflicts` looks for something worse: two valid rows with the same claim, the same version and the same time, but a different amount or status. Nobody can say which one is right, so both are set aside with a reason. And `latestValid`: drop invalid versions, then the window pattern, newest first, row one. Each function takes a DataFrame and returns a DataFrame, so they chain with `.transform`, and each can be tested on its own.

### Test them

{{code 12/spark-transform/src/test/scala/claims/TransformsSpec.scala 6-54}}

And because they’re small functions, they’re easy to test, with `ScalaTest` from Chapter 7. A test builds a tiny DataFrame by hand, runs one transformation, and checks the result. Here, money must parse currency text, and return null instead of failing on n/a. And `latestValid`: given three versions of claim C1, where version 3 is invalid, it must keep version 2.

{{output 12-043}}

Three tests, all passed. They need less than a minute on a laptop, with no cluster and no real data, and they protect the logic every pipeline in the project depends on.
