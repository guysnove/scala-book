---
chapter: 6
---

# Quiz and summary for chapter 6

## What to remember

- A pattern can look inside text and lists, and you can write your own with `unapply`.
- `List[A]`, `Page[A]`: a type parameter lets one class or function work for many types.
- `Option`: maybe missing. `Try`: maybe an exception. `Either`: an error of your own type, or a result.
- Describe errors as a sealed trait. Then every problem can be counted and explained.
- A for-comprehension is `flatMap`, `flatMap`, … `map`. The first failure stops the chain.
- An implicit is found by the compiler. Type classes, such as Spark’s `Encoder`, are built on it.
- `Future`s overlap waiting. Never change a shared variable from several threads.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Tour of Scala: extractor objects: <https://docs.scala-lang.org/tour/extractor-objects.html>
- Tour of Scala: generic classes; variance; upper type bounds: <https://docs.scala-lang.org/tour/generic-classes.html> · <https://docs.scala-lang.org/tour/variances.html> · <https://docs.scala-lang.org/tour/upper-type-bounds.html>
- Scala 2.13 API: Option, Try, Either: <https://www.scala-lang.org/api/2.13.x/scala/util/Either.html>
- Tour of Scala: for-comprehensions; multiple parameter lists: <https://docs.scala-lang.org/tour/for-comprehensions.html> · <https://docs.scala-lang.org/tour/multiple-parameter-lists.html>
- Implicit parameters and type classes: <https://docs.scala-lang.org/tour/implicit-parameters.html>
- Futures and Promises: <https://docs.scala-lang.org/overviews/core/futures.html>
- Java collection conversions: <https://docs.scala-lang.org/overviews/collections-2.13/conversions-between-java-and-scala-collections.html>
- Scala 3 migration guide: <https://docs.scala-lang.org/scala3/guides/migration/compatibility-intro.html>
- Case study: *ARIANE 5 Flight 501 Failure — Report by the Inquiry Board*, Paris, 19 July 1996: <https://csapp.cs.cmu.edu/2e/docs/ariane5rep.html>
- Spark: Datasets and Encoders: <https://spark.apache.org/docs/latest/sql-programming-guide.html>
