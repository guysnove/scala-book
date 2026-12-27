---
chapter: 5
lesson: 3
---

# Functions as values

## Higher-order functions and lambdas

### A function is a value

| Part | In our example |
|---|---|
| the name | `val addVat` |
| the type: from → to | `BigDecimal => BigDecimal` |
| the lambda: parameter => result | `amount => amount * 1.2` |
| all together | `val addVat: BigDecimal => BigDecimal = amount => amount * 1.2` |

The central idea of functional programming: a function is a value, just like a number or a string. You can store it in a `val`, pass it to another function, and return it from a function.

Read the type `BigDecimal => BigDecimal` as: a function that takes a `BigDecimal` and gives back a `BigDecimal`. The value on the right is a lambda, an anonymous function, which means a function with no name: the parameter, an arrow, and the result.

There are shorter ways to write lambdas. When each parameter is used exactly once, you can replace it with an underscore: `_ * 2` means `x => x * 2`, and `_ + _` means `(a, b) => a + b`. A function that takes or returns another function is called a higher-order function.

### Pass a function, return a function

{{code 05/collections-fp/src/main/scala/HigherOrder.scala 1-21}}

`applyTwice` takes a function, `f`, whose type is `Int => Int`, and a number, and applies `f` twice. It’s a higher-order function, because one of its parameters is a function.

`feeAt` returns a function. Give it a rate, and it gives you back a fee calculator for that rate. This is a powerful way to build functions from settings.

The last lines store functions in a `Map`, by name. A map of operations is a simple way to choose behavior from data, for example from a configuration file.

{{output 05-031}}

`applyTwice(double, 5)` is double of double of 5: 20. With `x => x + 10` it is 25, and with `_ * 3` it is 45. The calculator for students gives £2.10 on £420, and the standard one £4.20.

{{ask 05-033}}

## map, filter, flatMap, foreach

### map: transform every element

{{sim mapfilter}}

`map` is the function you’ll use most in data engineering. It takes a function, applies it to every element, and returns a new collection of the results. As many elements come out as go in, each one transformed, in the same order. And the input list is unchanged. In Spark, `map` does exactly this, but to billions of rows spread across many machines.

### filter: keep some elements

`filter` takes a test, a function that returns true or false, and keeps only the elements that pass. They come out unchanged, in their original order. `filterNot` does the opposite: it keeps the ones that fail the test. Choose `filter` in the experiment above, and compare it with `map`.

### map and filter in code

{{code 05/collections-fp/src/main/scala/MapFilter.scala 1-16}}

`map(t => t.amount)` turns a list of transactions into a list of amounts. The type changes, from `List[Tx]` to `List[BigDecimal]`. Then a second `map` adds the VAT. `filter` keeps the travel transactions, and `map` turns them into account numbers. `filterNot` keeps everything that is not over 100.

### flatMap, foreach, and chains

{{code 05/collections-fp/src/main/scala/MapFilter.scala 17-28}}

There are three lines, each with one or more account numbers, separated by commas. `map` with `split` gives a list of lists: one inner list for each line. `flatMap` does the same, then flattens it: one list with every account number. Use `flatMap` when each element produces zero, one or many results.

And here is a neat use: `toDoubleOption` returns `Some` number, or `None`. `flatMap` keeps the `Some`s and drops the `None`s, so invalid text simply disappears. We’ll use this idea to read our file of transactions.

`foreach` runs a function on each element only for its side effect, here printing, and returns nothing useful. Use it at the edges of your program, for output, not for calculations. The last line is a chain. Read it like a sentence: from the transactions, keep the groceries, take the amounts, add them up.

{{output 05-038}}

Notice the extra decimal places in the second line: `BigDecimal` keeps every digit, so we’d round before showing money. `map` with `split` gave a list of three lists; `flatMap` gave one list of six account numbers. The `Option` example kept 12.5 and 7, and dropped “abc”.

### The types are your safety net

{{code 05/collections-fp/broken/WrongType.scala.txt 1-9}}

Because map can change the element type, it’s worth knowing that the compiler tracks it precisely. Here we map `spends` to their amounts, but declare the result as a `List[String]`. The compiler reports a type mismatch: found `BigDecimal`, required String. The compiler worked out that each element map produces is a `BigDecimal`, and points at exactly the expression that’s wrong. In a long chain of transformations, the types are your safety net: if a step produces the wrong kind of data, you find out before running anything.

{{output 05-040}}

{{ask 05-041}}
