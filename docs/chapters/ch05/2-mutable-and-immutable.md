---
chapter: 5
lesson: 2
---

# Mutable and immutable

## Functions are values

The central idea of functional programming: a function is a value, just like a number or a string. You can store it in a val, pass it to another function, and return it from a function. Here’s a function stored in a val called `addVat`. Its type, on the left of the equals sign, is written with an arrow: `BigDecimal => BigDecimal`.

Read it as: a function that takes a `BigDecimal` and gives back a `BigDecimal`. Its value, on the right, is a lambda: an anonymous function, a function with no name. `amount` arrow amount times 1.2. The parameter, an arrow, and the result. There are shorter ways to write lambdas. When the type can’t be worked out, write it on the parameter.

And when each parameter is used exactly once, you can replace it with an underscore: `_ * 2` means x arrow x times two. Underscore plus underscore means: a and b, arrow a plus b. And a higher order function is a function that takes a function as a parameter, or returns one. You’ll use them constantly: map, filter and fold are all higher order functions.

{{code 05/collections-fp/src/main/scala/HigherOrder.scala 1-21}}

`add` VAT, a function value with its type written out. `double`, with the type on the parameter instead. `applyTwice` takes a function, f, whose type is `Int => Int`, and a number, and applies f twice. It’s a `HigherOrder` function because one of its parameters is a function. `feeAt` returns a function. Give it a rate, and it gives you back a fee calculator for that rate.

This is a powerful way to build configured functions. Calling `applyTwice` with double, with a lambda that adds ten, and with the underscore form, times three. And functions stored in a Map, by name. A map of operations is a simple way to choose behavior from data, for example from a configuration file.

`add` VAT of a hundred: 1.20. `applyTwice` with double, on five: double of double of five, 20. With plus ten: 25. With times three: 45. The student fee calculator gives two pounds ten on 4.20, the standard one four pounds 20. And the operations from the map: add gives ten, max gives seven.

{{ask 05-033}}
