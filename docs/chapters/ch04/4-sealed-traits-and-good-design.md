---
chapter: 4
lesson: 4
---

# Sealed traits, and good design

## Sealed traits and ADTs

### A closed set of cases

- sealed trait Transaction: every subtype must be in the same file
- so the compiler knows the complete list of cases
- a match that forgets a case gets a warning at compile time
- case classes + a sealed trait = an algebraic data type (ADT)
- used for: transaction types, decisions, segments, events, errors

A bank has a fixed set of transaction types: deposits, withdrawals, transfers, fees. Not an open-ended list that anyone can add to from anywhere: a closed set. Scala models that with a sealed trait. Sealed means every class that extends it must be in the same file. Because of that rule, the compiler knows the complete list of cases. So when you match on a transaction and forget one of them, it can warn you at compile time, before a customer ever finds the bug.

A sealed trait whose cases are case classes has a grand name: an algebraic data type, or ADT. Don’t let the name worry you: it just means a type that is one of a fixed set of shapes, each shape carrying its own data. You’ll use them everywhere: transaction types, decisions, customer segments, events, error types.

### Transactions as a sealed trait

{{code 04/oop-basics/src/main/scala/Sealed.scala 3-27}}

`sealed trait Transaction` has one abstract member: every transaction has an amount. Four case classes extend it. A deposit has a source; a withdrawal, a cash machine; a transfer, a destination account; a fee, a reason. Each shape carries the data that makes sense for it, and nothing else.

`effect` works out how a transaction changes the balance, with a `match`. Deposits add, everything else subtracts. Each case picks out the amount by its position, and uses an underscore for the field it doesn’t need. `describe` adds a guard: a withdrawal over £300 is described as large. The case with the guard must come before the general one, or it would never be reached.

{{output 04-042}}

There are four different shapes, one loop, and every case is handled. The guard caught the withdrawal of £400.

### Forget a case

{{code 04/oop-basics/broken/MissingCase.scala.txt 1-9}}

Now let’s break it on purpose. `MissingCase` has the same `effect` function, but forgets the case for a fee. The compiler knows that `Fee` exists, because the trait is sealed.

### The compiler warns

{{output 04-044}}

“match may not be exhaustive. It would fail on the following input: Fee(_, _)”. Notice that it’s a warning, not an error: in Scala 2, a non-exhaustive match still compiles. That’s dangerous, because warnings are easy to scroll past.

### Ignore the warning, and pay at run time

{{output 04-045}}

And here’s what happens if you ignore it. Running the program with a fee crashes with a `MatchError`: no case matched the value `Fee(15, overdraft)`. In a batch job, that’s a failed run at three in the morning. The lesson: treat match may not be exhaustive as an error. Many teams make it one, with the compiler option `-Xfatal-warnings`, which turns every warning into an error.

### Patterns that look deeper

{{code 04/oop-basics/src/main/scala/Patterns.scala 1-31}}

Here a `Purchase` contains a `PayCard`, which contains a `Person`. The first case looks three levels deep in one pattern: a purchase on a card whose holder is a student, over £300. The second case uses a binder, `c @ PayCard(…)`. It matches the shape of the card, and also gives the whole card a name, `c`, to use on the right.

And `kindOf` matches on types: an `Int`, with a guard for negative ones; a `String`; a `Person`; and anything else. This is safer than checking the type first and converting afterwards, because the name `n` already has the right type.

### Options and tuples

{{code 04/oop-basics/src/main/scala/Patterns.scala 32-36}}

The `get` of a `Map` returns an `Option`: `Some` name, or `None`. A match handles both cases, and the compiler warns if you forget None, because Option is itself a sealed type, with exactly two cases. And a tuple pattern in a val: two names, count and total, filled in one line.

{{output 04-048}}

The first pattern flags Ben’s purchase of £420. The second flags the casino purchase, and shows the last four digits of the card through the binder. The last two lines show the `Option` match, for an account that exists and one that doesn’t, and the tuple.

### A first look at Option

{{output 04-049}}

`Option` is so important that it gets its own lesson in Chapter 6. For an unknown account, `get` gives `None`. That is not null, and not a crash: it is a value that says “nothing is there”. `getOrElse` gives a default. A `match` handles both cases. In Chapter 5, you’ll see how `map` and `flatMap` make `Option` even more convenient.

{{ask 04-050}}

## Composition and design principles

### “Is a” or “has a”?

<div class="cards"><div><h4>Inheritance: “is a”</h4><ul><li>a <code>SavingsAccount</code> is an <code>Account</code></li><li>fixed when the class is written</li><li>only one parent</li><li>every combination needs a new class</li></ul></div><div><h4>Composition: “has a”</h4><ul><li>a <code>Product</code> has an interest policy</li><li>chosen when the object is created</li><li>any number of parts</li><li>a combination is just different parts</li></ul></div></div>

Remember the class explosion: a student premium savings account with fee. The cure is composition. Instead of saying a product is a kind of something, you say a product has parts: it has an interest policy, it has a fee. With composition, the parts are chosen when the object is created, not when the class is written. Any number of them. And a new combination needs no new class: just different parts. The well known design advice is: favor composition over inheritance.

### A product built from parts

{{code 04/oop-basics/src/main/scala/Composition.scala 1-21}}

Here, `InterestPolicy` is a trait with one method: the monthly interest for a balance. Three policies. No interest at all. A fixed annual rate, divided by 12 and rounded to pence. And a tiered rate: a low rate below a threshold, a higher rate above it. And the product: a case class with a name, an interest policy, and a monthly fee. A product has a policy. To invent a new product, you don’t write a class: you combine existing parts with different values.

{{output 04-053}}

There are three products, each with a balance of £1,000 and of £8,000. Everyday pays no interest, and charges £2 a month. Saver pays 4% a year. Saver Plus pays 2% below £5,000, and 5% above it. The same Product class, three behaviors, chosen by data.

### Design principles you just used

| Principle | In plain words | Where in this chapter |
|---|---|---|
| Encapsulation | hide the state, and offer a small interface | `BankAccount`, `AccountState`, `Money` |
| Single responsibility | one reason to change for each class | each `Rule` checks one thing |
| Open for extension, closed for change | add new behavior without editing old code | a new `Rule` is a new class |
| Program to an interface | depend on the trait, not on one implementation | `Ledger` uses `List[Rule]` |
| Prefer composition | build from parts, not from deep trees | `Product` has an `InterestPolicy` |
| Make invalid states impossible | the types refuse bad values | the private constructor of `Money`, sealed traits |

You’ve already used the classic design principles, perhaps without knowing their names. Encapsulation: hide the state, expose a small interface. Single responsibility: each class has one reason to change, like each banking rule checking exactly one thing. Open for extension, closed for modification: you add new behavior by adding new code, not by editing old, tested code.

In the project, a new rule is a new class. Program to an interface: the ledger depends on the Rule trait, never on a particular rule. Favor composition. And make invalid states impossible: let the types refuse bad values, like Money’s private constructor, and sealed types that list every case. Now, let’s put them all to work in the chapter project.
