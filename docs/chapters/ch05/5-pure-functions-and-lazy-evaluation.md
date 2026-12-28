---
chapter: 5
lesson: 5
---

# Pure functions and lazy evaluation

## Function composition

### Small functions, joined together

{{diagram 05-049}}

Real data is messy: the names of categories arrive with extra spaces, in mixed case, with spaces inside. Instead of one big cleaning function, write three tiny ones, each obviously correct: trim, upper, and `noSpaces`. Then compose them. `trim andThen upper andThen noSpaces` is a new function that does all three, left to right. `compose` does the same, but reads right to left, like mathematics. Small functions, combined: that’s how functional programs are built.

### andThen and compose in code

{{code 05/collections-fp/src/main/scala/Compose.scala 1-18}}

The three small functions are values of the type `String => String`. `cleanCategory` is `trim andThen upper andThen noSpaces`. `sameThing` builds the identical function with `compose`, written in the opposite order.

This works for any types that fit together. `parse` turns text into an `Option[BigDecimal]`. It goes straight from text to `BigDecimal`: a step through `Double` would change very long numbers. And `positive` keeps only positive amounts. The result type of the first matches the parameter type of the second, so they join into `parseAmount`.

{{output 05-051}}

72.40 with a space in front is accepted. -5 is rejected, because it isn’t positive, and “abc” isn’t a number. Each function is small enough to test on its own, and the pipeline is correct because its parts are.

## Pure functions

### Pure and impure

<div class="cards"><div><h4>Pure function</h4><ul><li>the result depends only on the parameters</li><li>changes nothing outside itself</li><li>the same input always gives the same output</li></ul></div><div><h4>Impure function</h4><ul><li>reads or changes something outside: a <code>var</code>, a file, a database, the clock</li><li>the same call can give different results</li></ul></div></div>

A pure function has two properties. Its result depends only on its parameters, so the same input always gives the same output. And it changes nothing outside itself: no printing, no files, no variables elsewhere. Pure functions are easy to test, safe to reuse, and safe to run in parallel, which is exactly what Spark does with your functions.

An impure function has side effects: it reads or changes something outside itself, like a var, a file, a database, or the clock. The same call can give different results at different times. Every useful program needs some side effects, at least to read input and write output. The functional style keeps them at the edges, and keeps the calculations in the middle pure.

### The same call, two results

{{code 05/collections-fp/src/main/scala/Purity.scala 1-30}}

`interest` is pure: it uses only its parameters. `interestImpure` reads a rate from a var outside itself, and counts its calls in another var: two side effects. Then comes a test of “referential transparency”: a pure call can always be replaced by its value without changing the program. Calling interest twice and adding, versus calling it once, storing it in x, and adding x to itself, must give the same result.

{{output 05-054}}

The pure function gives £4.00 every time. The impure one gives £4.00, and then, after someone changed the rate elsewhere, £5.00 for exactly the same call. For the impure version, the two totals happen to match, but the program’s behavior isn’t the same: the first version made two calls, the second only one, and the hidden counter shows it. With pure functions, you can rearrange, cache, or skip repeated calls freely, and nothing changes. Spark relies on this when it reruns your functions after a machine fails.

{{ask 05-057}}

## Lazy evaluation

### Compute only what is needed

{{code 05/collections-fp/src/main/scala/Lazy.scala 1-23}}

Lazy evaluation means computing a value only when it’s needed. `expensive` prints a message whenever it runs. A normal `val` runs it immediately. A `lazy val` waits until its first use, and then remembers the result.

Collections can be lazy too. A normal `List` runs `map` on all five elements, and then `take(2)` keeps two. A `view` is lazy: `map` runs only on the elements that `take` really needs. And a `LazyList` can even be infinite. `iterate` makes monthly balances with 0.4% growth, forever. Only the elements you ask for are ever computed.

{{output 05-056}}

“computing lazy val” appears only when `later` is first used, and only once, even though we used it twice. The normal list mapped all five elements; the view mapped only 1 and 2. The same result, with less work.

Spark takes this idea much further: transformations build a plan, and nothing runs until you ask for a result. You’ll see that in Part 2.

## Functional vs imperative

### Two styles, one task

{{code 05/collections-fp/src/main/scala/Styles.scala 1-22}}

Now let’s compare the two styles directly, on one small task: for payments of at least £100, add up a fee of 1%, and count them. The imperative version: two vars, a loop, an if, and updates in place. You have to run it in your head to know what it does. The functional version: keep the large payments, then map to fees and sum, and take the size. It says what the result is, not how to build it step by step. No vars, so nothing can be updated by mistake.

{{output 05-059}}

Both give £20.30, from three payments. The extra zeros come from multiplying `BigDecimal`s, which keeps every decimal place; we’d round before showing it.

### Functional or imperative?

|  | Imperative | Functional |
|---|---|---|
| describes | how: steps that change variables | what: values made from other values |
| state | `var`s, mutable collections | `val`s, immutable collections |
| typical mistakes | one step too many, a forgotten update, shared state | the wrong function passed; very deep recursion |
| on many machines | hard: shared state must be locked | natural: pure functions run anywhere |
| when to use it | small inner loops, kept inside one function | the default for processing data |

In summary. Imperative code describes how, with steps that change variables; functional code describes what, as transformations of values. Imperative code uses vars and mutable collections; functional code uses vals and immutable ones. Each style has typical bugs. Imperative: off-by-one errors, a forgotten update, shared state. Functional code avoids most of those.

And crucially for us: functional code runs naturally in parallel and across a cluster, because pure functions don’t share state. Scala lets you use both. A sensible rule: functional by default, especially for data processing; imperative inside a small function when it’s clearer or faster, as long as the mutation doesn’t escape.
