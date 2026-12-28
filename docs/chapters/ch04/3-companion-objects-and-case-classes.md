---
chapter: 4
lesson: 3
---

# Companion objects and case classes

## Companion objects

### An object with the same name as its class

{{code 04/oop-basics/src/main/scala/Companion.scala 1-33}}

A companion object is an object with the same name as a class, in the same file. The two can see each other’s private members.

Here, `Money` stores an amount in pence, as a `Long`, which avoids any rounding problem. Its constructor is private: nobody outside can call `new Money` directly. `Money` defines its own `+` and `*`: in Scala, operators are just methods with names made of symbols.

The companion, `object Money`, holds what belongs to the type rather than to one amount: a shared `zero`, and `apply`. `apply` is special: the compiler translates `Money(3, 40)` into `Money.apply(3, 40)`. That’s why you can create `Money`, case classes and `List`s without `new`. Such methods are called factory methods. This one also checks its values: `require` refuses a negative amount, or 100 pence or more.

And `parse` is a safe factory from text. It checks the format, and returns `Some(Money)` if the text is valid, or `None` if not. Each check has a reason. `.50` has no pounds, and `1.20.` has a dot too many, so both give `None`. Because the constructor is private, every `Money` in the program went through one of these doors, so every `Money` is valid.

{{output 04-027}}

“£12.50” is read as `Some(£12.50)`. “£12.5”, with only one digit of pence, gives `None`, because it doesn’t match the format. A small class, impossible to misuse: that’s a well designed type.

### An object is created once

{{code 04/oop-basics/src/main/scala/Objects.scala 1-18}}

We’ve used `object` several times: for `main`, for fee policies, and as companions. Now look at one on its own. `BankConfig` is an object: a name, an overdraft fee, and a private counter for new account numbers. There’s exactly one `BankConfig` in the whole program. Its body runs once, the first time the object is used, not when the program starts. The `println` in it shows exactly when. And main prints a line, then uses the object several times.

{{output 04-029}}

The line of `main` comes first. Then, at the moment `BankConfig` is first used, it’s created, once. Two calls to `newAccountNumber` give NW-1001 and NW-1002: the counter lives in the single object, so it’s shared. Objects are ideal for configuration, constants and utilities. Be careful with vars in them, though: shared changing state is hard to reason about, and in Spark, objects are created separately on each machine in the cluster.

{{ask 04-030}}

## Case classes

### The word “case” writes code for you

{{code 04/oop-basics/src/main/scala/CaseClasses.scala 1-26}}

This is the feature that data engineers use more than any other. First, for comparison, comes a plain class, `PlainCustomer`, with an id and a name. Then a case class, `Customer`, with an id, a name, a city, and a loyalty flag with the default `false`.

One word, `case`, and the compiler writes a lot for you: every parameter becomes a public `val`; there is a companion with `apply`, so no `new`; a readable `toString`; equality by content; a `copy` method; and support for pattern matching. `copy` creates a new customer with one field changed. The original is untouched: case classes don’t change. And pattern matching can look inside a case class, and pick out fields by their position.

Two customers with exactly the same values: are they equal? Guess first, then run it.

{{output 04-032}}

The two plain objects have the same id and name, but they are not equal. For plain classes, “equal” means the very same object in memory. The case class prints its contents, and two with the same contents are equal. That’s what you want for data: two records with the same values are the same record.

The copy moved to Bristol, while the original is still in Cardiff. The last line lists the names and values of the fields. Libraries like Spark use this to turn case classes into table columns.

### Case classes in the REPL

{{output 04-033}}

`val Point(a, b) = p` takes the point apart, and puts its fields into two new names. And a `Set` of two identical points has size 1, because a `Set` keeps only different values. That’s what makes case classes safe as keys in maps and sets, and for grouping and joining data, which you’ll do constantly in Spark.

### What the word case gives you

| Feature | Example | Why data engineers care |
|---|---|---|
| public fields that never change | `c.city` | records don’t change behind your back |
| `apply`: no `new` | `Customer("C001", …)` | short to write |
| equality by content | `c1 == c2` | removing duplicates, grouping, joins |
| `copy` | `c.copy(city = "Bristol")` | update by creating a new version |
| `toString` | `Customer(C001,Amara…)` | readable logs |
| pattern matching | `case Customer(_, n, "Bristol", _)` | decisions about the contents |
| field names at run time | `productElementNames` | Spark turns fields into columns: `Dataset[Customer]` |

In Chapter 10, you’ll create Spark Datasets from exactly these case classes.

### Two objects, the same contents

{{diagram 04-035}}

Let’s look more closely at equality, because it decides how deduplication, grouping and joins behave. Two variables, `p1` and `p2`, each created with new, with the same card number. In memory, that’s two separate objects, each with its own copy of the data, and each variable points at its own object. `eq` asks: are these the very same object?

Here, no: false. `eq` is identity, and you’ll rarely need it. `==` asks: are these equal? For a plain class, by default, it falls back to identity: false. A case class compares the contents instead: true. And you can teach a plain class what equal means, by overriding equals and `hashCode`. Here’s how.

### Three kinds of card

{{code 04/oop-basics/src/main/scala/Equality.scala 1-24}}

Three versions of a card. `PlainCard` has no equality of its own. Card overrides equals: another object is equal if it’s a Card with the same number. It’s a pattern match on the other object’s type. And it also overrides `hashCode`. That’s a rule you must never break: two objects that are equal must have the same hash code. Sets and maps use the hash code to find things quickly, so if the hash codes differ, equal objects get lost. And the case class gets both, correctly, from one word.

{{output 04-037}}

The plain card is equal to itself, but not to an identical looking copy. The class with our equals: `==` is true, eq is still false, because they’re two objects, and a Set of both has size one. The case class: exactly the same, with no code. And the last line: a Set of two plain cards has size two, a duplicate that wasn’t removed; while looking up a case class key in a Map, with a brand new but equal key, finds Amara.

{{ask 04-039}}
