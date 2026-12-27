---
chapter: 4
---

# Quiz and summary for chapter 4

## What to remember

- A class describes; an object is one thing built from it, with its own data.
- Keep changing data `private`, and guard it with methods.
- Inheritance is for a true “is a”. Traits are small pieces that you can mix.
- A companion object holds what belongs to the type. `apply` lets you create without `new`.
- Case classes are for data: they compare by content, copy, and work with `match`.
- A sealed trait is a closed list. The compiler warns when a `match` forgets a case. Never ignore that warning.
- Build from parts: a new rule is a new class and one line.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Tour of Scala: classes: <https://docs.scala-lang.org/tour/classes.html>
- Tour of Scala: traits: <https://docs.scala-lang.org/tour/traits.html>
- Tour of Scala: singleton objects and companions: <https://docs.scala-lang.org/tour/singleton-objects.html>
- Tour of Scala: case classes: <https://docs.scala-lang.org/tour/case-classes.html>
- Tour of Scala: pattern matching (sealed types): <https://docs.scala-lang.org/tour/pattern-matching.html>
- Scala Book: domain modeling (algebraic data types): <https://docs.scala-lang.org/scala3/book/domain-modeling-tools.html> (concepts apply to Scala 2.13)
- Scala 2.13 API: `scala.Product` (productElementNames): <https://www.scala-lang.org/api/2.13.x/scala/Product.html>
- Case study: NASA, *Mars Climate Orbiter Mishap Investigation Board Phase I Report* (10 November 1999) (summarized in the NASA safety message of August 2009): <https://sma.nasa.gov/docs/default-source/safety-messages/safetymessage-2009-08-01-themarsclimateorbitermishap.pdf>
- Armbrust et al., *Spark SQL: Relational Data Processing in Spark*, SIGMOD 2015: <https://people.csail.mit.edu/matei/papers/2015/sigmod_spark_sql.pdf>
