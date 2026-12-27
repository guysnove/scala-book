---
chapter: 5
lesson: 1
---

# The collections family

## The collections family

{{diagram 05-003}}

At the top is Iterable: anything you can loop over. Below it, three families. A Seq, or sequence, keeps elements in order, so each has a position: zero, one, two. A Set keeps no duplicates, and answers one question quickly: is this in here? And a Map stores values under keys, and looks them up by key. There are several kinds of sequence. List is a linked list: cheap to add at the front.

Vector is fast to access by position anywhere. Range is a sequence of numbers, computed rather than stored. And Array, Java’s fixed size array, can be used like a sequence, but it’s mutable. Most importantly: Scala’s collections are immutable by default. When you write List, Set or Map, you get a collection that can never change. Mutable versions exist, in the package `scala.collection.mutable`, and you’ll see when they’re useful.

## Arrays

{{code 05/collections-fp/src/main/scala/Arrays.scala 1-13}}

`Array(…)` with four amounts creates an array of `Double`s. An array has a fixed size, decided when it’s created. You read an element by its position, its index, in round brackets. Positions start at zero, so the last one is length minus one. And unlike the other collections in this chapter, you can change an element in place: `amounts(1) = 350.00`. Printing an array directly gives something unreadable, because Scala arrays are really Java arrays. Use `mkString` to print them. And asking for position four, in an array of four, throws an exception.

{{output 05-005}}

After the change, the second element is 350: the array itself changed. When would you use an array? When you need raw speed for a fixed amount of data, or when a Java library hands you one. Your main method’s `args` is an `Array[String]`. For most everyday code, Scala programmers reach for List or Vector instead.

## Lists

### How a List is built

{{diagram 05-006}}

A List is built as a chain of cells. Each cell holds one element, the head, and points to the rest of the list, the tail. The last cell points to Nil, the empty list. To add NW-3001 at the front, with `::`, Scala creates one new cell that points to the existing list. Nothing is copied, and the old list is untouched; the two lists simply share their cells.

That’s safe precisely because lists are immutable: nobody can change the shared cells. Adding at the end is different: every cell would have to change to point somewhere new, so the whole list is copied. For a few elements, it doesn’t matter. For 50,000, it matters a lot, as you’ll see when we measure it.

{{code 05/collections-fp/src/main/scala/Lists.scala 1-15}}

A List of three account numbers. `head` is the first element; tail is the rest, a list itself. `::` adds an element at the front, making a new list, and we print the original to prove it’s unchanged. `:+` adds one at the end, also making a new list. And a few of the many built-in operations: contains, `indexOf`, reverse, sorted, take and drop.

{{output 05-008}}

The new list, `more`, has four elements, with the new one first, and `accounts` is unchanged. `indexOf` counts from zero. And an empty `List` is the same thing as `Nil`.

## Sequences

{{code 05/collections-fp/src/main/scala/Sequences.scala 3-14}}

`Seq` is the general idea of a sequence. `describe` takes any `Seq[Int]`, and doesn’t care which kind. We pass it a List, a Vector and a Range, all typed as Seq. A Vector of days. Reading position 3 is fast, wherever it is. `updated` returns a new Vector with one element replaced; the original stays as it was.

{{output 05-010}}

The class names show the real types. `$colon$colon` is the name of a `List` cell. All three work through the same `Seq`. And notice the last line: if you just write `Seq(1, 2, 3)`, Scala gives you a `List`.

### Which sequence?

|  | List | Vector | Array |
|---|---|---|---|
| can it change? | no | no | yes |
| add at the front | very fast | fast | copies everything |
| add at the end | slow (copies everything) | fast | copies everything |
| read position i | slow (walks i cells) | fast | fastest |
| typical use | small lists, recursion, pattern matching | the general-purpose sequence | Java libraries, raw speed |

So which sequence should you use? List: immutable, very fast to add at the front, slow at the end, and slow to read by position, because it has to walk along the chain. Great for small lists, recursion and pattern matching. Vector: immutable, and fast at almost everything. A good default when you’ll read by position or add at the end. Array: mutable and fastest, for Java libraries and performance critical code.

{{ask 05-012}}

## Sets

{{code 05/collections-fp/src/main/scala/Sets.scala 1-15}}

A list of categories with repeats; `toSet` keeps one of each. That’s the quickest way to find the distinct values in some data. A set of blocked categories. `contains` asks: is CRYPTO in the set? You can also call the set itself like a function: `blocked("RENT")` means the same. Then come three operations on the categories that two customers use: `union` is everything in either; `intersect` is what both use; `diff` is what Amara uses and Ben doesn’t. And `+` adds an element, returning a new set.

{{output 05-014}}

The list has six items, the set four. Notice that the set’s order isn’t the list’s order: sets don’t promise any order.

## Maps

{{code 05/collections-fp/src/main/scala/Maps.scala 1-14}}

Each entry of a `Map` is a key, an arrow, and a value: here, account number to owner. There are three ways to look something up:

| Write | If the key is missing |
|---|---|
| `owners("NW-9999")` | throws an exception |
| `owners.get("NW-9999")` | gives `None` (and `Some(value)` when it’s there) |
| `owners.getOrElse("NW-9999", "unknown")` | gives your default |

`+` adds an entry and `-` removes one, and each returns a new map. A loop over a map gives pairs of key and value. We sort them by key, so that the order is predictable.

{{output 05-016}}

Prefer `get` or `getOrElse` whenever a key might be missing. With real data, that is always.

{{ask 05-021}}

## Tuples

{{code 05/collections-fp/src/main/scala/Tuples.scala 1-17}}

Sometimes you want to group a few values without defining a case class. A function can return two values at once, as a tuple: the smallest and the largest. A tuple is written with round brackets: a date, an account, an amount, three different types. You read the parts with `._1`, `._2` and `._3`. Better: give the parts names, in one line. The arrow is just a shorter way to write a pair, a two element tuple. That’s what you’ve been writing inside every Map. And zip pairs up two lists, element by element.

{{output 05-018}}

A word of advice: tuples are handy for a moment, but `_2` tells a reader nothing. If a tuple travels far through your program, give it a name and fields: make it a case class.

### Choosing a collection

| You need… | Use | Example |
|---|---|---|
| items in order, mostly read from front to back | `List` | the lines of a file |
| items in order, read by position | `Vector` | the days of a month |
| different values, a fast “is it in here?” | `Set` | blocked categories |
| to look something up by a key | `Map` | account → owner |
| two or three values, for a moment | a tuple | (min, max) |
| a record that travels | a case class | `Transaction` |

A summary. Items in order, read from the front: List. Read by position: Vector. Distinct values, or fast membership tests: Set. Look ups by key: Map. Two or three values for a moment: a tuple. A record that travels through your program: a case class.
