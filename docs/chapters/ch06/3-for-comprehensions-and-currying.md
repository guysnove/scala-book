---
chapter: 6
lesson: 3
---

# For-comprehensions and currying

## For-comprehensions

### What a for-comprehension really is

<div class="pair" markdown="1"><div markdown="1">
**You write**

```scala
for {
  c <- owners.get(acc)
  s <- segments.get(c)
  l <- limits.get(s)
} yield l
```
</div><div markdown="1">
**The compiler makes**

```scala
owners.get(acc).flatMap(c =>
  segments.get(c).flatMap(s =>
    limits.get(s).map(l => l)))
```
</div></div>

You have used for-comprehensions over lists, options and eithers. Here’s what they really are. This one looks up an account’s customer, the customer’s segment, and the segment’s limit, each lookup returning an Option. The compiler rewrites it into nested `flatMap` calls, with a map at the end. That’s all a for comprehension is: a readable way to write a chain of `flatMap`s.

Which explains its behavior. Each arrow is a `flatMap`, so if any step produces None, or a Left, or a failed Future, the remaining steps are skipped and that failure is the result. It works for any type with `flatMap` and map, which is why one syntax serves Lists, Options, Eithers, Trys and Futures.

### The same lookup, written twice

{{code 06/advanced-scala/src/main/scala/ForComprehensions.scala 1-25}}

The first function uses a for-comprehension. The second is the identical function, written the way the compiler sees it. Over lists, a for-comprehension with two arrows gives every combination, and an `if` inside it filters. And over `Either`s, the `for` stops at the first `Left`.

{{output 06-025}}

NW-1001 gives `Some(200)` both ways. NW-9999 gives `None` both ways, because the first lookup failed. In the last line, the second step failed: there is no rate for JPY. The third step, XXX, never ran.

{{ask 06-028}}

## Currying and partial application

### Functions with two parameter lists

{{code 06/advanced-scala/src/main/scala/Currying.scala 3-17}}

Currying means a function with more than one parameter list. `fee` takes a rate, and then, separately, an amount. Give it only the first list, and you get a function that waits for the second: `studentFee` is `fee` with the rate fixed at 0.5%. That’s partial application. Notice the type in front of it, `BigDecimal => BigDecimal`. Scala 2 needs it: without an expected type, `val f = fee(0.01)` gives the error “missing argument list for method fee”. A normal function can be partially applied too: an underscore, with its type, marks the parameter that is left open.

{{output 06-027}}

You have used a curried function all along: `foldLeft` has its start value in the first list and its function in the second. Why does this matter? You can fix the rates, paths or settings once, and pass around a function that is ready to use.
