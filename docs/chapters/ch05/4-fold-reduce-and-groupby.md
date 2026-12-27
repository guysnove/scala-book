---
chapter: 5
lesson: 4
---

# Fold, reduce and groupBy

## fold and reduce

### foldLeft: combine everything into one value

{{sim fold}}

`map` and `filter` return collections. `fold` returns a single value, built up step by step. `foldLeft` takes a start value, and a function that combines the value so far, called the accumulator, with the next element.

Our opening balance, 250.00, is the start. Then each amount is added: 250.00 plus 1,850.00 is 2,100.00. Minus 300.00 is 1,800.00. Minus 1,240.00 is 560.00. Minus 72.40 is 487.60. The final accumulator is the result. Sum, count, maximum, a closing balance: they’re all folds. And notice that there’s no `var`: the accumulator is passed from step to step, never changed in place.

### foldLeft, reduce and scanLeft in code

{{code 05/collections-fp/src/main/scala/FoldReduce.scala 1-22}}

`foldLeft(BigDecimal(0))` starts from zero, with a full lambda, `(acc, a) => acc + a`. That’s the total. The next line starts from the opening balance, with the short form, `_ + _`.

`reduce` has no start value: it begins with the first element. Here it keeps the larger of each pair, which gives the maximum. `scanLeft` is a `foldLeft` that keeps every step: a running balance. A fold can build any type of result, even text. The common ones are built in: `sum`, `max`, `min`, `count`.

And then there are empty lists. `foldLeft` on an empty list returns the start value. `reduce` on an empty list has nothing to begin with: it throws an exception. `reduceOption` returns an `Option` instead.

{{output 05-044}}

`scanLeft` shows the whole running balance from the experiment. On an empty list, the fold gives 0, `reduce` throws “empty.reduceLeft”, and `reduceOption` gives `None`.

The rule of thumb: if the collection could ever be empty, and with real data it can, use a fold with a start value, or `reduceOption`. In Spark, the same applies: an empty partition is perfectly normal.

## groupBy

### groupBy: split into groups by a key

{{sim groupby}}

`groupBy` is the heart of every report. `groupBy(_.category)` returns a `Map`: each category is a key, and its value is the list of payments in that category. Then `map` over the groups to summarize each one: here, the sum of its amounts. Group, then add up: you’ll write this pattern hundreds of times, in Scala and in Spark, where it’s called `groupBy` and `agg`.

### groupBy in code

{{code 05/collections-fp/src/main/scala/GroupBy.scala 1-23}}

`groupBy(_.category)` gives a `Map[String, List[Payment]]`. We print the size of each group. Then `map` turns each category and its group into the category and its total. `case (cat, group) =>` takes each pair apart. The result is sorted by total; the minus sign puts the largest first.

`groupMapReduce` does all three steps in one call: group by account, turn each payment into its amount, and add up each group. `maxBy` finds the element with the largest amount. `sortBy`, then `take(2)`, finds the top two. And `partition` splits a collection in two, by a test.

{{ask 05-048}}
