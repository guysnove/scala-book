---
chapter: 6
lesson: 1
---

# Advanced patterns and generics

## Advanced pattern matching

### Your own patterns

{{code 06/advanced-scala/src/main/scala/AdvancedPatterns.scala 1-31}}

First, your own extractor. An object with a method `unapply` decides whether a value matches, and what to pull out. `AccountNumber` splits text like NW-2001, and succeeds only if the second part is four digits. A regular expression can be a pattern too: `IsoDate` has three groups, for year, month and day.

`describe` matches on a list of fields. `Nil` is an empty list. `List(only)` has exactly one element. `"HEADER" :: rest` is a list whose first element is the text HEADER, and `rest` gets the others.

Patterns can sit inside patterns: an id, then anything, and then a third field that matches our `AccountNumber`, with a guard on the number. Or a second field that matches the date pattern. And the vertical bar gives alternatives: `"DP" | "DEPOSIT"` both mean “money in”.

{{output 06-004}}

Each line shows a test, and the first case that matched it. The account of T1, NW-3001, matched the extractor with a number of at least 3,000. The account of T2 is below 3,000, so that case failed, and the next one, the date pattern, matched. At the end, NW-20X1 doesn’t match, because X isn’t a digit.

## Generics

### One class for many types

{{code 06/advanced-scala/src/main/scala/Generics.scala 3-25}}

Square brackets introduce a type parameter, usually called `A`. `Page[A]` is a page of anything: transactions, customers, strings. Its `map` method has its own type parameter, `B`, because mapping can change the type of the elements.

`firstOr` is a generic function. It works for a `List` of any type, with a default. If you say which type you expect, the compiler checks both: `val n: Int = firstOr(List(1), "no")` does not compile. Without the expected type, `firstOr(List(1), "no")` does compile, because Scala looks for a wider type that fits both, here `Any`. So write the type of a value when it matters. `paginate` splits any list into pages, and returns a `List[Page[A]]`.

Then there is a bound: `[A <: HasAmount]` means that `A` can be any type, as long as it’s a `HasAmount`. That’s what allows `total` to ask each element for its amount, for payments and refunds alike.

{{output 06-006}}

You’ve been using generics since Chapter 2: `List[String]`, `Map[String, BigDecimal]` and `Option[Int]` are all generic types. Spark’s `Dataset[T]` is one too.

## Variance

### When does “is a” carry over?

| You write | Name | A `Payment` is an `Event`. Then… | Typical |
|---|---|---|---|
| `List[+A]` | covariant | a `List[Payment]` is a `List[Event]` | things you read from |
| `Box[A]` | invariant | a `Box[Payment]` is **not** a `Box[Event]` | things you read and change |
| `Sink[-A]` | contravariant | a `Sink[Event]` is a `Sink[Payment]` | things you write into |

Variance answers a question that sounds simple. A `Payment` is an `Event`. Is a container of payments a container of events?

For `List`, yes. `List` is declared with `+A`: covariant. That’s safe because a `List` can’t be changed: nobody can sneak a login event into your list of payments. For a class declared with a plain `A`, no: it’s invariant. Scala is cautious here, because a box that can change would let someone put a login into what is really a box of payments.

`-A`, contravariant, turns the direction around. A sink that can write any event can certainly write a payment. So a `Sink[Event]` can be used where a `Sink[Payment]` is needed.

### The three kinds in code

{{code 06/advanced-scala/src/main/scala/Variance.scala 1-24}}

`Box[A]` is invariant, `Feed[+A]` is covariant, and `Sink[-A]` is contravariant: it only takes values in, through `write`. Assigning a `List[Payment]` to a `List[Event]` is fine. So is passing a `Sink[Event]` where a `Sink[Payment]` is expected.

{{output 06-009}}

### What the compiler says about a Box

{{code 06/advanced-scala/broken/Invariant.scala.txt 1-8}}

The broken example passes a `Box[Payment]` to a function that wants a `Box[Event]`. Read the message below: it even explains why, and suggests to write `+A` instead. You’d only do that if `Box` never lets anyone put a value in.

{{output 06-011}}

You’ll rarely declare variance yourself as a data engineer, but you’ll read these messages, so it’s worth knowing what they mean.
