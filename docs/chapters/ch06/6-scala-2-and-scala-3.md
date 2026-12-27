---
chapter: 6
lesson: 6
---

# Scala 2 and Scala 3

## Side by side

| Idea | Scala 2.13 (this book) | Scala 3 |
|---|---|---|
| a fixed set of values | sealed trait and case objects | `enum Kind { case Deposit, … }` |
| an instance of a type class | `implicit val` | `given` |
| an implicit parameter | `(implicit s: Show[A])` | `(using s: Show[A])` |
| an extension method | `implicit class` | `extension (a: A) def …` |
| blocks | curly brackets | curly brackets, or indentation |
| where a program starts | `object X { def main(…) }` | `@main def x()`, or the same object |

Scala 3, released in 2021, is the newest version of the language. This book uses Scala 2.13, because Apache Spark’s main releases are built for it; that’s what you’ll meet at work. But Scala 3 is growing, so let’s compare. Most of what you’ve learned is identical. The main differences: enums for fixed sets of values; and the implicit keyword split into clearer words: given for instances, using for implicit parameters, and extension for extension methods.

Scala 3 also allows indentation instead of braces, and a simpler entry point, an `@main` annotation on a function. And Scala 3 can use Scala 2.13 libraries, which eases migration.

## A small program in Scala 3

{{code 06/scala3-demo/src/main/scala/Scala3Features.scala 1-27}}

An `enum` lists the kinds of transaction. A `given` provides the `Show` instance for `BigDecimal`: it is Scala 3’s implicit value. `render` asks for it with `using`. `extension` adds `vat` to `BigDecimal`. The cases of the `match` are simply indented, without curly brackets. And `@main` marks a function as the place where the program starts: no object is needed.

{{output 06-049}}

The ideas are the same, with a slightly different spelling. If you can read one, you can read the other.
