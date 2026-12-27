---
chapter: 5
---

# Quiz and summary for chapter 5

## What to remember

- `List`, `Vector`, `Set`, `Map`, tuple: choose by what you need to do with the data.
- Scala’s collections are immutable by default. A change makes a new version, and nobody else is surprised.
- A function is a value. `x => x * 2` and `_ * 2` are lambdas.
- `map` transforms every element, `filter` keeps some, `flatMap` transforms and flattens.
- `foldLeft` combines everything into one value. `groupBy` splits into groups, then you summarize.
- Pure functions depend only on their parameters. They are easy to test, and safe on many machines.
- `contains` on a `Set` and lookups in a `Map` are fast. On a long `List` they are slow.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Scala 2.13 collections overview: <https://docs.scala-lang.org/overviews/collections-2.13/introduction.html>
- Performance characteristics of Scala collections: <https://docs.scala-lang.org/overviews/collections-2.13/performance-characteristics.html>
- Mutable and immutable collections: <https://docs.scala-lang.org/overviews/collections-2.13/overview.html>
- Views: <https://docs.scala-lang.org/overviews/collections-2.13/views.html>
- Tour of Scala: higher-order functions: <https://docs.scala-lang.org/tour/higher-order-functions.html>
- Scala Book: functional programming: <https://docs.scala-lang.org/scala3/book/fp-intro.html> (concepts apply to Scala 2.13)
- Case study: N. Leveson and C. S. Turner, *An Investigation of the Therac-25 Accidents*, IEEE Computer 26(7), July 1993: <https://web.mit.edu/6.033/2004/wwwdocs/papers/Therac_1.html>
- M. Zaharia et al., *Resilient Distributed Datasets: A Fault-Tolerant Abstraction for In-Memory Cluster Computing*, NSDI 2012: <https://www.usenix.org/conference/nsdi12/technical-sessions/presentation/zaharia>
