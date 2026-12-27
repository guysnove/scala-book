---
chapter: 5
lesson: 3
---

# Functions as values

## map, filter, flatMap, foreach

### map: transform every element

`map` is the most used function in data engineering. It takes a function, applies it to every element, and returns a new collection of the results. Five amounts; map with `_ * 1.2`, adding VAT. Each element goes through the function: 12:40 becomes 14 88. 4.20 becomes 504, and so on, for every element. Same number of elements out as in, each transformed, in the same order. And the input list is unchanged. In Spark, map does exactly this, but to billions of rows spread across many machines.

### filter: keep some elements

`filter` takes a test, a function returning true or false, and keeps only the elements that pass. Keep amounts over a hundred. 12 40: true, kept. 4.20: kept. 72.40: false, dropped. 2,400: kept. 30: dropped. Three elements come out, unchanged, in their original order. `filterNot` does the opposite, keeping the ones that fail the test.

{{code 05/collections-fp/src/main/scala/MapFilter.scala 1-28}}

In code, with a small case class Tx. `map` with t arrow `t.amount` turns a list of transactions into a list of amounts: the type changes, from `List[Tx]` to `List[BigDecimal]`. Then map again, adding VAT. `filter` keeps the travel transactions, and we map to their account numbers. `filterNot` keeps everything not over a hundred.

`flatMap`. Three lines, each with one or more account numbers, separated by commas. `map` with split gives a list of lists: one inner list per line. `flatMap` does the same, then flattens: one list with every account number. Use `flatMap` when each element produces zero, one or many results. And a neat use: `toDoubleOption` returns Some number, or None. `flatMap` keeps the Somes and drops the Nones, so invalid text simply disappears.

We’ll use this idea to parse our transaction file. `foreach` runs a function on each element only for its side effect, here printing, and returns nothing useful. Use it at the edges of your program, for output, not for calculations. And chaining: filter the groceries, map to amounts, sum. Read it like a sentence: from the transactions, keep groceries, take the amounts, add them up.

### The output

{{output 05-038}}

`map` gave the five amounts, then the amounts with VAT. Notice the extra decimal places: `BigDecimal` keeps every digit, so we’d round before showing money. `filter` found two travel transactions, NW-2001 and NW-3001. `filterNot` kept 72.40 and 30. `map` with split gave a list of three lists; `flatMap`, one list of six account numbers. The Option example kept 12.5 and seven, and dropped abc. `foreach` printed each category. And the chain: groceries total, £102.40.

{{code 05/collections-fp/broken/WrongType.scala.txt 1-9}}

Because map can change the element type, it’s worth knowing that the compiler tracks it precisely. Here we map spends to their amounts, but declared the result as a `List[String]`. Metals reports a type mismatch: found `BigDecimal`, required String. The compiler worked out that each element map produces is a `BigDecimal`, and points at exactly the expression that’s wrong. In a long chain of transformations, the types are your safety net: if a step produces the wrong kind of data, you find out before running anything.

### The same error from sbt

{{output 05-040}}

And from sbt compile, the same message, with the exact position.

{{ask 05-041}}

## fold and reduce

### foldLeft: combine everything into one value

`map` and filter return collections. `fold` returns a single value, built up step by step. `foldLeft` takes a start value, and a function that combines the value so far, called the accumulator, with the next element. Our opening balance, 250 is the start. Step one: the accumulator plus the first element: 250 plus 18 50, 2,100. Step two: 2,100 minus 300: 1800. Step three: minus 12:40: 560. Step four: minus 72.40: 487.60. The final accumulator is the result. Sum, count, maximum, a closing balance: they’re all folds. And notice there’s no var: the accumulator is passed from step to step, never changed in place.

{{code 05/collections-fp/src/main/scala/FoldReduce.scala 1-22}}

`foldLeft` from zero, with a full lambda: acc and a, arrow acc plus a. That’s the total. The same, from the opening balance, with the short form, `_ + _`. `reduce` has no start value: it begins with the first element. Here, it keeps the larger of each pair, giving the maximum.

`scanLeft` is `foldLeft` that keeps every intermediate result: a running balance. A fold can build any type of result, even text. The common folds are built in: sum, max, min, count. And empty lists. `foldLeft` on an empty list returns the start value. `reduce` on an empty list has nothing to begin with: it throws. `reduceOption` returns an Option instead.

### The output

{{output 05-044}}

Total: 237.60. From the opening balance: 487.60, just as in the animation. `reduce` max: 1850. `scanLeft`: 250 2100 1800 560 487.60: the whole running balance. The text fold. The built ins. And on an empty list: fold gives zero; reduce throws, `empty.reduceLeft`; `reduceOption` gives None. The rule of thumb: if the collection could ever be empty, and with real data it can, use fold with a start value, or `reduceOption`. In Spark, the same applies: an empty partition is perfectly normal.
