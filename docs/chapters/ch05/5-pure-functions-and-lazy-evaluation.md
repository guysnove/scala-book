---
chapter: 5
lesson: 5
---

# Pure functions and lazy evaluation

## Pure functions

### Pure and impure functions

<div class="cards"><div><h4>Pure</h4><ul><li>result depends only on the parameters</li><li>same input → always the same output</li><li>changes nothing outside itself</li><li>easy to test, reuse, run in parallel</li></ul></div><div><h4>Impure (has side effects)</h4><ul><li>reads or changes outside state (a var, a file, the clock)</li><li>same input can give different outputs</li><li>printing, writing, network calls</li><li>order and timing matter</li></ul></div></div>

A pure function has two properties. Its result depends only on its parameters, so the same input always gives the same output. And it changes nothing outside itself: no printing, no files, no variables elsewhere. Pure functions are easy to test, safe to reuse, and safe to run in parallel, which is exactly what Spark does with your functions.

An impure function has side effects: it reads or changes something outside itself, like a var, a file, a database, or the clock. The same call can give different results at different times. Every useful program needs some side effects, at least to read input and write output. The functional style keeps them at the edges, and keeps the calculations in the middle pure.

{{code 05/collections-fp/src/main/scala/Purity.scala 1-30}}

`interest` is pure: it uses only its parameters. `interestImpure` reads a rate from a var outside itself, and counts its calls in another var: two side effects. And a test of referential transparency: a pure call can always be replaced by its value without changing the program. Calling interest twice and adding, versus calling it once, storing it in x, and adding x to itself, must give the same result.

### The output

{{output 05-054}}

The pure function: four pounds, every time. The impure one: four pounds, then, after someone changed the rate elsewhere, five pounds, for exactly the same call. Its call count is two. Replacing the pure call by its value: eight equals eight, true. For the impure version, the numbers happen to match, but the program’s behavior isn’t the same: the first version made two calls, the second only one, so the hidden call count went from two to five, and it would differ depending on which version you wrote.

That’s the meaning of referential transparency: with pure functions, you can rearrange, cache, or skip repeated calls freely, and nothing changes. Spark relies on this when it re runs your functions after a machine fails.

{{ask 05-057}}

## Lazy evaluation

{{code 05/collections-fp/src/main/scala/Lazy.scala 1-23}}

Lazy evaluation means computing a value only when it’s needed. `expensive` prints a message whenever it runs. A normal val runs it immediately; a lazy val waits until first use, and then remembers the result. Collections can be lazy too. A strict List runs map on all five elements, and then take two keeps two. A view is lazy: map runs only on the elements that take actually needs. And a `LazyList` can even be infinite: iterate generates monthly balances with point 4% growth, forever. Only the elements you ask for are ever computed.

### The output

{{output 05-056}}

`computing` val appears immediately. `computing` lazy val appears only when later is first used, and only once, even though we used it twice. The strict list mapped all five elements; the view mapped only one and two. Same result, less work. And the infinite `LazyList`: the first four balances, and the first month above 10:40,-month ten. Spark takes this idea much further: transformations build a plan, and nothing runs until you ask for a result. You’ll see that in Part 2.

## Functional vs imperative

{{code 05/collections-fp/src/main/scala/Styles.scala 1-22}}

Now let’s compare the two styles directly, on one small task: for payments of at least a hundred pounds, total a 1% fee, and count them. The imperative version: two vars, a loop, an if, and updates in place. You have to run it in your head to know what it does. The functional version: keep the large payments, then map to fees and sum, and take the size. It says what the result is, not how to build it step by step. No vars, so nothing can be updated by mistake.

### The output

{{output 05-059}}

Both give £20.30, from three payments. The extra zeros come from `BigDecimal` multiplication keeping every decimal place; we’d round with `setScale` before showing it.

### Functional or imperative?

|  | Imperative | Functional |
|---|---|---|
| describes | how: steps that change variables | what: transformations of values |
| state | vars, mutable collections | vals, immutable collections |
| bugs typical of the style | off-by-one, forgotten update, shared state | wrong function passed; very deep recursion |
| parallel / distributed | hard: shared state must be locked | natural: pure functions run anywhere |
| when to use | tight inner loops; local, contained mutation | the default for data processing |

In summary. Imperative code describes how, with steps that change variables; functional code describes what, as transformations of values. Imperative code uses vars and mutable collections; functional code uses vals and immutable ones. Each style has typical bugs. Imperative: off by one errors, a forgotten update, shared state. Functional code avoids most of those.

And crucially for us: functional code runs naturally in parallel and across a cluster, because pure functions don’t share state. Scala lets you use both. A sensible rule: functional by default, especially for data processing; imperative inside a small function when it’s clearer or faster, as long as the mutation doesn’t escape.

## Collection performance

{{code 05/collections-fp/src/main/scala/Performance.scala 1-19}}

Different collections are fast at different things, so let’s measure, rather than guess. `time` is a small helper: it notes the clock, runs the work, and prints how many milliseconds it took. The work parameter has a special type, arrow A, which means: don’t evaluate it yet, run it inside time. That’s another form of laziness. Everything runs twice. The first round warms up the Java virtual machine, which optimizes code as it runs; the second round is the fair one.

Three ways to build 50000 elements: prepend to a List, append to a List, append to a Vector. And 10,000 lookups by position, from a List and a Vector, and 10,000 contains checks, on a List and a Set. These loops use vars deliberately: they measure, and the mutation stays inside.

### Real measurements

{{output 05-062}}

These are real numbers from the book machine; yours will differ, but the ratios won’t. Look at round two. Prepending 50000 elements to a List: about 2 milliseconds. Appending to a List: about 13 seconds, thousands of times slower, because every append copies the whole list. Appending to a Vector: about one and a half milliseconds.

10,000 lookups by position near the end: about one and a half seconds for the List, under a tenth of a millisecond for the Vector. And 10,000 contains checks: about two seconds for the List, which must scan, and under a millisecond for the Set, which jumps straight to the right place. The right collection can be thousands of times faster.

### How the cost grows

| Operation | List | Vector | Set / Map |
|---|---|---|---|
| add at front | constant | nearly constant |  |
| add at end | grows with size | nearly constant |  |
| read position i | grows with i | nearly constant |  |
| contains / lookup by key | grows with size | grows with size | nearly constant |
| in plain words | great at the front | good everywhere | great for membership and keys |

Programmers describe this with how the cost grows as the collection grows. Constant: the same cost whatever the size. Grows with size: twice as many elements, roughly twice the time, for each operation. Do that operation in a loop, and the total grows with the square of the size, which is why appending to a list 50,000 times took 13 seconds. Membership and lookups by key are where sets and maps shine. The practical lessons: don’t append to a long List in a loop, use a Vector or a buffer; for repeated contains checks, convert to a Set first; and measure when it matters.

{{ask 05-064}}

## Project: transaction analytics

### The pipeline

The project: process and summarize three months of financial transactions, for our invented bank, using functional programming. The design is a pipeline. Reading the file is a side effect, so it happens at the edge. Parsing turns each line of text into an `Option[Transaction]`: Some, if the line is valid, None if not. Pure: text in, value out. The analysis is a set of small pure functions: grouping, folding, scanning. And printing, the other side effect, happens at the other edge. Pure in the middle, effects at the edges: the shape of almost every good data pipeline, including the Spark jobs you’ll write later.

{{code 05/solutions-analytics/data/transactions.csv 1-31}}

The data: 39 synthetic transactions, September to November. Each has an id, a date, an account, a type, a category, a merchant and an amount. Like real exports, it contains problems. T 17 has a comma inside its amount, 12 comma 50, so the line has eight fields instead of seven. T eighteen’s amount is abc. Further down there’s a missing field, an unknown type, a negative amount, and a date in month 13.

{{code 05/solutions-analytics/src/main/scala/analytics/Model.scala 1-16}}

The model. The kind of transaction is a sealed trait with three case objects, so it can only be one of three values. A Transaction case class, with a real date type, `LocalDate`, from Java’s time library, instead of a string. `signed` gives the amount with a sign: money in is positive, money out negative. That one small method makes every balance calculation a simple sum. `month` gives the year and month, like 2026 dash 11 for grouping. And `AccountInfo`, from a second file: number, owner, opening balance.

{{code 05/solutions-analytics/src/main/scala/analytics/Parse.scala 1-31}}

Parsing. `kind` turns text into Some kind, or None for anything unknown. `date` tries to parse a date; Try catches the exception that `LocalDate` throws for something like month 13 and `toOption` turns failure into None. amount: it must be a number, and it must be positive. And transaction puts it together.

First, the line must have exactly seven fields. Then a for expression over Options: if the date, the kind and the amount are all Some, yield a Transaction; if any one of them is None, the whole result is None. The minus one in split keeps empty fields, so a missing amount is noticed rather than ignored.

{{code 05/solutions-analytics/src/main/scala/analytics/Report.scala 1-30}}

The analysis. `spending` keeps everything that isn’t a deposit. `totalsByCategory`: `groupMapReduce` by category, adding amounts, then sorted largest first. `monthly` groups by month, sorts by month, and for each month works out money in and money out, returning a tuple of three. largest: `sortBy` amount, descending, and take n.

`topMerchants` groups by merchant, summarizes each group as name, count and total, and sorts by count, then by total, both descending. Sorting by a tuple compares the first element, then the second. `runningBalance` uses `scanLeft` to produce every balance from the opening one, drops the opening with tail, and zips each transaction with the balance after it. And closing is a `foldLeft` of the signed amounts. Each function is a few lines, pure, and testable on its own.

{{code 05/solutions-analytics/src/main/scala/analytics/Main.scala 1-30}}

Main. `readLines` reads a file, drops the header, and always closes the file, thanks to try and finally. `money` formats an amount with a pound sign and thousands separators. `parsed` pairs each line with its parse result, so we keep the original text for error reports. `flatMap` over the results keeps only the valid transactions.

And collect, which is a filter and a map in one, picks out the lines whose result is None. The accounts file is parsed the same way. And the counts, and every rejected line, are printed. Nothing is dropped silently: in data engineering, a silently dropped record is a wrong answer that nobody notices.

{{code 05/solutions-analytics/src/main/scala/analytics/Main.scala 31-45}}

The report: each section calls one pure function and prints its result with foreach. Spending by category. Monthly figures, destructuring each tuple. Every account, with its closing balance from the fold. And Ben’s running balance. `find` returns an Option, and foreach on an Option runs only if it’s Some, so if the account didn’t exist, this section would simply be skipped.

### The result, part 2

{{output 05-073}}

The result. 39 lines, 33 valid, six rejected, and each rejected line is shown. Spending by category: rent, by far the largest, 86 70; then subscriptions, eating out, utilities, cash and groceries. Monthly: 63 70 in each month, the two salaries and Ben’s student loan, and money out rising slightly from September to November. Then the largest payments: Chloe’s and Amara’s rent.

### New requirement: month-on-month trends

The most frequent merchants: the letting agency, six payments; `StreamFlix`, three; the ATM, three. Every account’s opening and closing balance. And Ben’s running balance from `scanLeft`: each line shows the signed amount and the balance after it, ending at 547.85, matching his closing balance above. Two different functions, a fold and a scan, agree: a good sign.

A new requirement from the bank’s analysts: show how spending in each category changed from October to November, as a percentage. In a functional design, a new report is a new pure function, built from the same pieces, plus one call in Main.

`Trend.change`. A local function, totals, computes one month’s category totals, reusing spending and `groupMapReduce`. The union of both months’ categories, so a category that appears in only one month isn’t lost; `getOrElse` supplies zero for the missing side. And the percentage change, as an Option: if October was zero, a percentage makes no sense, so it’s None, and the report will say new.

In Main, one new section that calls it. Nothing else changed.

{{ask 05-079}}
