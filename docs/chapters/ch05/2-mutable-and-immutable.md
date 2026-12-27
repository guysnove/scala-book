---
chapter: 5
lesson: 2
---

# Mutable and immutable

## Can the name change? Can the collection change?

{{code 05/collections-fp/src/main/scala/Mutability.scala 1-31}}

Two separate questions are easy to mix up: can this name point to something else, and can this collection change? First: val with an immutable List. Neither can change. Adding makes a new list, with a new name. var with an immutable List: the list still can’t change, but the name can be moved to point at a new list. val with a mutable `ListBuffer`: the name always points to the same buffer, but the buffer’s contents can change, with `+=`.

When you’re done building, `toList` gives you an immutable list. And here’s why immutability is the default. A mutable map of today’s withdrawal limits, and a second name, `reportCopy`, which looks like a copy but is the same object. Someone blocks Ben’s card by setting his limit to zero. The immutable version: updated returns a new map, and the snapshot is untouched.

{{output 05-023}}

Look at the report: it shows NW-2001 with a limit of zero. The report never changed it; someone else did, through another name. And the immutable snapshot still says 300 while the new version says zero.

## Two names, one object

{{diagram 05-024}}

Here’s what happened. `val reportCopy = todaysLimits` doesn’t copy the map: both names point at the same object in memory. So a change through one name is visible through the other. In a small program you can keep track. In a large one, with many functions and many threads running at once, a value changing behind your back is one of the hardest bugs to find.

We’ll see a real, tragic example in this chapter’s case study. With immutable collections, the problem can’t happen. An update creates a new version, and anyone holding the old one keeps exactly what they had. And sharing is cheap, because, as with lists, the new version reuses most of the old one’s structure.

## An immutable List refuses

{{code 05/collections-fp/broken/UpdateList.scala.txt 1-8}}

What if you try to change an element of an immutable List, the way we did with an array? The compiler says: “value update is not a member of List[Double]”. `amounts(1) = …` is Scala’s way of calling a method named `update`, and List simply doesn’t have one. The compiler even suggests: did you mean updated? `updated` is the immutable alternative: it returns a new list.

{{output 05-026}}

Immutability isn’t a convention you have to remember: the compiler enforces it.

## When is mutable fine?

So is mutable ever OK? Yes, in a small, controlled space. Data that’s passed around, shared or returned: immutable. Building a large collection inside one function: a mutable buffer is fine, as long as you return an immutable copy and the mutation never escapes. Data used by several threads at once: immutable, which is safe without any locking. And Spark: its datasets are immutable by design. Every transformation creates a new dataset; you’ll see why that matters for reliability at the end of this chapter.

{{ask 05-028}}
