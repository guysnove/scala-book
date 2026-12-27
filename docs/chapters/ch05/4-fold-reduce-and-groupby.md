---
chapter: 5
lesson: 4
---

# Fold, reduce and groupBy

## groupBy

### groupBy: split into groups by a key

`groupBy` is the heart of every report. Six payments in three categories. `groupBy` `_.category` returns a Map: each category is a key, and its value is the list of payments in that category. Then map over the groups to summarize each one: here, the sum of its amounts. Group, then aggregate: you’ll write this pattern hundreds of times, in Scala and in Spark, where it’s called `groupBy` and agg.

{{code 05/collections-fp/src/main/scala/GroupBy.scala 1-23}}

`groupBy` category gives a Map from String to `List[Payment]`. We print each category’s size. Then map over the map, turning each category and its group into the category and its total. The case inside the braces destructures each key value pair. Sorted by total, largest first, using minus to reverse the order. `groupMapReduce` does all three steps in one call: `GroupBy` account, map each payment to its amount, and reduce each group by adding. `maxBy` finds the element with the largest amount; `sortBy`, then take two, finds the top two. And partition splits a collection in two, by a test, returning a tuple.

{{ask 05-048}}

## Function composition

### A pipeline of small functions

Real data is messy: category names arrive with extra spaces, in mixed case, with spaces inside. Instead of one big cleaning function, write three tiny ones, each obviously correct: trim, upper, and `noSpaces`. Then compose them. `trim` `andThen` upper `andThen` `noSpaces` is a new function that does all three, left to right. `compose` does the same, but reads right to left, like mathematics. Small functions, combined: that’s how functional programs are built.

{{code 05/collections-fp/src/main/scala/Compose.scala 1-18}}

The three small functions, each a String `toString` function value. `cleanCategory`: trim, and then upper, and then `noSpaces`. `sameThing` builds the identical function with compose, written in the opposite order. Composition works for any types that fit together. `parse` turns text into an `Option[BigDecimal]`; positive keeps only positive amounts. Since parse’s output type matches positive’s input type, they compose into `parseAmount`.

### The output

{{output 05-051}}

Space rent space becomes RENT, both ways. Eating out becomes `EATING_OUT`. `groceries` becomes GROCERIES. And the amounts: 72.40, with a leading space, parses; minus five is rejected as not positive; abc isn’t a number. Each function is small enough to test on its own, and the pipeline is correct because its parts are.
