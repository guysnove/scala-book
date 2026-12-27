---
chapter: 6
lesson: 4
---

# Implicits and type classes

## Three uses of the word implicit

{{code 06/advanced-scala/src/main/scala/Implicits.scala 1-30}}

Implicits are the most unusual feature of Scala 2, and Spark uses them, so you need to read them with confidence.

- **An implicit parameter.** `log` has a second parameter list marked `implicit`: a `RunContext`. If an implicit `RunContext` is in scope, the compiler passes it for you.
- **A type class.** `Show[A]` describes how to display a value of type `A`. Its instances are implicit values: one for `BigDecimal`, one for dates, and one for lists, built from the instance for their elements. `render` asks for an implicit `Show[A]`, so it works for any type that has an instance.
- **An implicit class** adds methods to an existing type: here, `.vat` on any `BigDecimal`. These are called extension methods.

## How a type class works

{{diagram 06-030}}

A type class is a trait with a type parameter, describing a capability: here, showing a value as text. Instances provide it for particular types: `BigDecimal`, shown as pounds with separators, dates, with slashes, and lists of anything that can itself be shown: an instance built from another instance. When you call render, the compiler looks for the instance for that type, and passes it in.

The big benefit: you can add behavior to types you don’t own, like Java’s `LocalDate`, without changing them, and without inheritance. Spark works exactly this way: to store a case class in a Dataset, it needs an Encoder instance, which you bring into scope with `import spark.implicits._`.

{{output 06-031}}

`log` received the implicit context by itself. If you pass a context yourself, yours is used. And `render` found the right instance for each type.

## When there is no instance

{{code 06/advanced-scala/broken/MissingImplicit.scala.txt 1-6}}

Here, the program calls `render(42)`, but there is no `Show[Int]`. The compiler refuses. A missing implicit is always a compile error, never a surprise at run time. In Spark you’ll see a similar message, “unable to find encoder”, when a type can’t be stored in a `Dataset`.

{{output 06-033}}

{{ask 06-036}}

## Java interoperability

### Use any Java library

{{code 06/advanced-scala/src/main/scala/JavaInterop.scala 1-23}}

Scala runs on the Java Virtual Machine, so every Java library is available, and imports work the same way. This program uses Java’s classes for dates, and Java’s own mutable collections, renamed on import so that they don’t clash with Scala’s. Collections are converted where the two worlds meet: `asScala` brings them in, `asJava` hands them back.

And then there is null. Java says “missing” with null; Scala code shouldn’t. Wrap anything from Java that might be null in `Option(…)`, which turns null into `None`.

{{output 06-035}}
