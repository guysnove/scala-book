---
chapter: 5
lesson: 1
---

# The collections family

## The collections family

First, a map of the territory. At the top is Iterable: anything you can loop over. Below it, three families. A Seq, or sequence, keeps elements in order, so each has a position: zero, one, two. A Set keeps no duplicates, and answers one question quickly: is this in here? And a Map stores values under keys, and looks them up by key. There are several kinds of sequence.

List is a linked list: cheap to add at the front. Vector is fast to access by position anywhere. Range is a sequence of numbers, computed rather than stored. And Array, Java’s fixed size array, can be used like a sequence, but it’s mutable. Most importantly: Scala’s collections are immutable by default. When you write List, Set or Map, you get a collection that can never change. Mutable versions exist, in the package `scala.collection.mutable`, and you’ll see when they’re useful.

## Arrays

{{code 05/collections-fp/src/main/scala/Arrays.scala 1-13}}

Let’s start with arrays. Array of four amounts creates an array of doubles. An array has a fixed size, decided when it’s created. You read an element by its position, its index, in round brackets. Positions start at zero, so the last one is length minus one. And unlike the other collections in this chapter, you can change an element in place: amounts of one equals 350. Printing an array directly gives something unreadable, because Scala arrays are really Java arrays. Use `mkString` to print them. And asking for position four, in an array of four, throws an exception.

### The output

{{output 05-005}}

Length four, first 72.40, last 12:40. After the change, the second element is 350: the array itself changed. Printed directly: a bracket, a D for double, an at sign and a code; that’s Java’s default. A new array of three Ints holds zeros. And position four: index four out of bounds for length four. When would you use an array? When you need raw speed for a fixed amount of data, or when a Java library hands you one. Your main method’s args is an `Array[String]`. For most everyday code, Scala programmers reach for List or Vector instead.

## Lists

### How a List is built

A List is built as a chain of cells. Each cell holds one element, the head, and points to the rest of the list, the tail. The last cell points to Nil, the empty list. To add NW-3001 at the front, with `::`, Scala creates one new cell that points to the existing list. Nothing is copied, and the old list is untouched; the two lists simply share their cells.

That’s safe precisely because lists are immutable: nobody can change the shared cells. Adding at the end is different: every cell would have to change to point somewhere new, so the whole list is copied. For a few elements, it doesn’t matter. For 50,000, it matters a lot, as you’ll see when we measure it.

{{code 05/collections-fp/src/main/scala/Lists.scala 1-15}}

A List of three account numbers. `head` is the first element; tail is the rest, a list itself. `::` prepends, making a new list, and we print the original to prove it’s unchanged. Colon plus appends, also making a new list. And a few of the many built in operations: contains, `indexOf`, reverse, sorted, take and drop.

### The output

{{output 05-008}}

`head` NW-1001; tail, the other two; size three. `more` has four elements, with the new one first. `accounts` is unchanged. `appended` has the new one at the end. `contains` is true; `indexOf` NW-2001 is two, counting from zero. `reverse`, sorted, take two, drop one. And an empty List is the same thing as Nil.

## Sequences

{{code 05/collections-fp/src/main/scala/Sequences.scala 3-14}}

Seq is the general idea of a sequence. `describe` takes any `Seq[Int]`, and doesn’t care which kind. We pass it a List, a Vector and a Range, all typed as Seq. A Vector of days. Reading position three is fast, wherever it is. `updated` returns a new Vector with one element replaced; the original stays as it was.

### The output

{{output 05-010}}

The class names reveal the real types. Colon colon, dollar sign: that’s a non empty List cell. Vector one: a small vector. Inclusive: a range including its end. All three work through the same Seq interface. `days` of three is Thursday, the updated copy has Mon, and the original is unchanged. And notice the last line: if you just write Seq of one, two, three, Scala gives you a List.

### Which sequence?

|  | List | Vector | Array |
|---|---|---|---|
| mutable? | no | no | yes |
| add at front | very fast | fast | copy |
| add at end | slow (copies) | fast | copy |
| read position i | slow (walk i cells) | fast | fastest |
| typical use | small lists; recursion; pattern matching | general-purpose sequence | Java APIs; raw speed |

So which sequence should you use? List: immutable, very fast to add at the front, slow at the end, and slow to read by position, because it has to walk along the chain. Great for small lists, recursion and pattern matching. Vector: immutable, and fast at almost everything. A good default when you’ll read by position or add at the end. Array: mutable and fastest, for Java libraries and performance critical code.

{{ask 05-012}}

## Sets

{{code 05/collections-fp/src/main/scala/Sets.scala 1-15}}

Sets. A list of categories with repeats; `toSet` keeps one of each. That’s the quickest way to find the distinct values in some data. A set of blocked categories. `contains` asks: is CRYPTO in the set? You can also call the set itself like a function, blocked of RENT, which means the same. Set algebra on the categories two customers use: union, everything in either; intersect, what both use; diff, what Amara uses and Ben doesn’t. And plus adds an element, returning a new set.

### The output

{{output 05-014}}

Six items in the list, four in the set. Notice the set’s order isn’t the list’s order: sets don’t promise any order. `contains` CRYPTO: true; RENT: false. The union has all four categories; the intersection, groceries; the difference, rent and utilities. And adding LOTTERY gives a new set of three, while blocked still has two.

## Maps

{{code 05/collections-fp/src/main/scala/Maps.scala 1-14}}

Maps. Each entry is a key, an arrow, and a value: account number to owner. There are three ways to look up. `owners` of a key, which throws an exception if the key is missing. `get`, which returns an Option: Some value, or None. And `getOrElse`, with a default. `plus` adds an entry, minus removes one, each returning a new map. Looping over a map gives key and value pairs, which we sort by key so the order is predictable. And a lookup of a missing key, caught so we can see the message.

### The output

{{output 05-016}}

`owners` of NW-1001: Amara Okafor. `get` of a known key: Some Ben Hughes; of an unknown key: None. `getOrElse`: unknown. The updated map has three entries, with 4001 added and 3001 removed, while the original still has three. The sorted loop. And the direct lookup of a missing key: key not found. Prefer get or `getOrElse` whenever a key might be missing, which, with real data, is always.

{{ask 05-021}}

## Tuples

{{code 05/collections-fp/src/main/scala/Tuples.scala 1-17}}

Tuples. Sometimes you want to group a few values without defining a case class. A function can return two values at once, as a tuple: the smallest and the largest. A tuple is written with round brackets: a date, an account, an amount, three different types. You read the parts with underscore one, underscore two, underscore three. Better: destructure it into names, in one line. The arrow is just a shorter way to write a pair, a two element tuple. That’s what you’ve been writing inside every Map. And zip pairs up two lists, element by element.

### The output

{{output 05-018}}

The tuple prints in round brackets; underscore one is the date, underscore three the amount. Destructured: NW-1001 on the third of November, £300. `minMax` returned 49.99 and 12:40. The pair, and swapped. And zip: Amara with minus 135 Ben with minus 75 Chloe with 2,800. A word of advice: tuples are handy for a moment, but underscore two tells a reader nothing. If a tuple travels far through your program, give it a name and fields: make it a case class.

### Choosing a collection

| You need... | Use | Example |
|---|---|---|
| items in order, mosily read front to back | List | a file’s lines |
| items in order, read by position | Vector | days of a month |
| distinct values; fast “is it in here?” | Set | blocked categories |
| look up by a key | Map | account → owner |
| two or three values, briefly | tuple | (min, max) |
| a record that travels | case class | Transaction |

A summary. Items in order, read from the front: List. Read by position: Vector. Distinct values, or fast membership tests: Set. Look ups by key: Map. Two or three values for a moment: a tuple. A record that travels through your program: a case class.

A quick recap in the REPL, where each result shows its type. `xs` is a `List[Int]`. Zero, `::`, xs: a new List. `xs` `:+` four: another new List. And xs itself: still three, one, two. `sorted` dot reverse chains two operations. A Vector read by position. A Set built from repeated values keeps one of each. A Map looked up by key. And a tuple’s second part. Try these yourself: the REPL is the fastest way to check what an operation does before you use it in a program.

## Mutable vs immutable

{{code 05/collections-fp/src/main/scala/Mutability.scala 1-31}}

Two separate questions are easy to mix up: can this name point to something else, and can this collection change? First: val with an immutable List. Neither can change. Adding makes a new list, with a new name. `var` with an immutable List: the list still can’t change, but the name can be moved to point at a new list. `val` with a mutable `ListBuffer`: the name always points to the same buffer, but the buffer’s contents can change, with `+=`.

When you’re done building, `toList` gives you an immutable list. And here’s why immutability is the default. A mutable map of today’s withdrawal limits, and a second name, `reportCopy`, which looks like a copy but is the same object. Someone blocks Ben’s card by setting his limit to zero. The immutable version: updated returns a new map, and the snapshot is untouched.

### The output

{{output 05-023}}

The first three behave as described. Then: the report shows NW-2001 with a limit of zero. The report never changed it; someone else did, through another name. And the immutable snapshot still says 300 while the new version says zero.

Here’s what happened. `val` `reportCopy` equals today’s Limits doesn’t copy the map: both names point at the same object in memory. So a change through one name is visible through the other. In a small program you can keep track. In a large one, with many functions and many threads running at once, a value changing behind your back is one of the hardest bugs to find.

We’ll see a real, tragic example in this chapter’s case study. With immutable collections, the problem can’t happen. An update creates a new version, and anyone holding the old one keeps exactly what they had. And sharing is cheap, because, as with lists, the new version reuses most of the old one’s structure.

{{code 05/collections-fp/broken/UpdateList.scala.txt 1-8}}

What if you try to change an element of an immutable List, the way we did with an array? Metals underlines it straight away. The Problems panel says: value update is not a member of `List[Double]`. Assigning to amounts of one is Scala’s way of calling a method named update, and List simply doesn’t have one. The compiler even suggests: did you mean updated? `updated` is the immutable alternative: it returns a new list.

### The same error from sbt

{{output 05-026}}

And sbt compile reports the same, with the file and line. Immutability isn’t a convention you have to remember: the compiler enforces it.

{{ask 05-028}}
