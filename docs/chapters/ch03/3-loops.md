---
chapter: 3
lesson: 3
---

# Loops

## A while loop, step by step

{{sim while}}

Loops repeat work. The simplest is `while`: as long as a condition is true, run the body again. In our example, £1,000 earns 2% interest a month. How many months until it passes £1,100?

We start at month 0. The condition is true, so the body runs: the balance becomes 1,020, and the month counter goes up to 1. Then back to the top: is it still below 1,100? Yes. In month 5 the balance is 1,104.08. Now the condition is false, so the loop stops, and the program continues after it. The answer is five months.

Notice that the body must change something the condition depends on. If it didn’t, the condition would stay true forever: an infinite loop. In the terminal, Ctrl+C stops a program that is stuck like that.

## while and for in code

{{code 03/control-flow/src/main/scala/Loops.scala 1-28}}

Here’s that `while` loop in code: two `var`s, `balance` and `month`, and a body that updates both. More often, you know in advance what to repeat over, and a `for` loop is clearer.

| Write | `i` takes these values |
|---|---|
| `for (i <- 1 to 3)` | 1, 2, 3 |
| `for (i <- 0 until 3)` | 0, 1, 2 (not 3; handy, because positions start at zero) |
| `for (i <- 10 to 0 by -5)` | 10, 5, 0 |
| `for (a <- amounts)` | each amount in the list |

Read the left arrow, `<-`, as “taken from”. The last form is the loop you’ll write most often: do something for each item.

## Loops in loops, and yield

{{code 03/control-flow/src/main/scala/Loops.scala 29-39}}

Loops can be nested: a loop inside a loop. For each row, 1 to 3, the inner loop runs for each column, 1 to 4, and builds one line of a multiplication table. The inner loop runs completely for every turn of the outer loop: 3 times 4, so 12 cells.

`for` with `yield` is different: it doesn’t just do something for each item, it builds a new list from the results. For each amount, it yields the amount plus 50 pence. The result is a new list of the same length; the original list is untouched. And you can filter inside a `for`, with `if`: only amounts over 20 make it into the new list.

Building new lists from old ones is the heart of data processing. Chapter 5 shows how to write the same thing with `map` and `filter`, which is how Spark code looks.

{{output 03-028}}

The `while` loop needs five months, just as we traced. Notice that the list with the fee shows 25.5 and 10.49: these are `Double`s, and printing them doesn’t add zeros at the end. For money we’d use `BigDecimal`, as you know.

## Which loop when?

| You want to… | Use | Example |
|---|---|---|
| repeat until something becomes true | `while` | ask again until the input is valid |
| do something for each item | `for (x <- items)` | check every transaction |
| count through numbers | `for (i <- 1 to n)` | days 1 to 31 |
| build a new list from an old one | `for (…) yield …` | add a fee to every amount |
| keep only some items | `for (x <- items if cond) yield x` | amounts over £20 |

A quick guide. Use while when you repeat until something becomes true, and you don’t know how many times in advance, like asking for input until it’s valid. Use for over a list to do something for each item, and over a range to count. Use for yield to build a new list, with if to keep only some items. In data engineering you’ll write far more for each item loops than while loops, and in Spark you’ll write no loops at all: Spark runs the loop for you, across many machines.

## What about break and continue?

If you’ve used other languages, you may look for break, to leave a loop early, or continue, to skip to the next item. Scala doesn’t have them as keywords, on purpose: jumping out of the middle of a loop makes code harder to follow. Instead: put the stopping condition into a while loop’s condition, such as while not found and i is below n. To skip items, filter them in the for. And Chapter 5’s collection functions, such as find, exists and `takeWhile`, express stop when you’ve found it directly. In practice you’ll rarely miss break.

## Four patterns of loops

Most loops you’ll ever write follow one of four patterns. Here they are, in the REPL, on a list of five amounts. The accumulator: start a total at zero, add each item. The total is 2272.39. The counter: start at zero, add one when a condition holds. Three amounts are over a hundred. The tracker: remember the best so far; start with the first item, and replace it whenever a bigger one comes along.

The largest is 1,240.00. And the flag: start false, set true when you find what you’re looking for. Was 49.99 there? True. Total, count, maximum, found: our banking calculator uses all four. In Chapter 5 you’ll learn one-line versions of each, sum, count, max and exists, and you’ll understand exactly what they do inside, because you’ve written the loops yourself.

{{ask 03-033}}
