---
chapter: 2
lesson: 6
---

# Type inference and the REPL

## Type inference

### You don’t always have to write the type

You may have noticed that in most of our programs we didn’t write types at all. `val price = 2.50`. No colon, no Double. Yet price is a Double, fixed and checked by the compiler, exactly as if we’d written it. The compiler worked it out from the value on the right. That’s called type inference. It’s important to understand what it is not: it doesn’t make Scala loosely typed, like some scripting languages. Every value still has exactly one type, decided at compile time. You simply don’t have to write it when it’s obvious.

### What the compiler works out

{{code 02/scala-basics/src/main/scala/Inference.scala 1-13}}

`val count = 3` is an `Int`. `3L` is a `Long`. `2.50` is a `Double`. Text in quotes is a `String`. In `count * price`, an `Int` times a `Double`, Scala converts the `Int` to a `Double`, so the result is a `Double`. And when you want a different type from the one the value suggests, write it: `val exact: BigDecimal = 2.50`.

With Metals you never have to guess. Point the mouse at a name, and Metals shows its type: over `total`, it shows `val total: Double`. When you’re reading unfamiliar code, especially Spark code with long chains of operations, hovering to see the type is one of the most useful habits you can build.

{{output 02-081}}

Look closely: we wrote 2.50, but the `BigDecimal` shows 2.5. Why? Because the number `2.50`, written without quotes, is first a `Double`, and a `Double` doesn’t remember zeros at the end. It’s then converted to a `BigDecimal`. To keep exactly two decimal places, create the `BigDecimal` from text, as the payroll program will.

The last line asks each value for its class while the program runs: int, long, double, double. They are in small letters because the JVM stores these as its fast built-in number types. That’s a detail you can safely ignore for now.

### When to write the type anyway

<div class="cards"><div><h4>Let it be inferred</h4><ul><li>simple local values: val count = 3</li><li>when the right-hand side makes it obvious</li><li>inside short calculations</li></ul></div><div><h4>Write it out</h4><ul><li>when you want a different type (BigDecimal, Long)</li><li>for values others will read: settings, results</li><li>method parameters and results (Chapter 3)</li><li>when the inferred type surprises you</li></ul></div></div>

So when should you write the type anyway? Let it be inferred for simple local values, where the right hand side makes the type obvious. Write it when you want a different type than the value suggests, like `BigDecimal` or Long; for important values other people will read; for method parameters and results, which Chapter 3 requires; and whenever the inferred type surprises you. Writing it turns your intention into something the compiler checks.

{{ask 02-088}}

## Experimenting in the REPL

### The REPL: a calculator that speaks Scala

Before we go further, a tool that will make learning much faster: the REPL. It stands for read, evaluate, print, loop. You type a piece of Scala, press Enter, and it immediately shows the value and its type. Then it waits for the next one. It’s like a calculator that speaks Scala. Start it inside any sbt project with sbt console. It uses the project’s Scala version and libraries. To leave, type `:quit`. Whenever you wonder what does this do, or what type is that, the REPL answers in seconds, without creating a file or a project.

### A first session

{{output 02-084}}

After `scala>`, you type; below it is the answer. For `1 + 2`, the REPL answers `val res0: Int = 3`. It gave the result a name, `res0`, short for “result zero”, so you could use it later; its type, `Int`; and its value. The next two lines confirm the trap of integer division in two seconds. Every line shows the type. This is the fastest way to build a feeling for types.

### Converting between types

{{output 02-085}}

You’ll use conversions constantly when reading data. `"42".toInt` turns text into a number. `42.toString + "!"` joins text. `3.99.toInt` is 3, not 4: converting a `Double` to an `Int` cuts off the fraction, it doesn’t round. Remember that; it’s a classic way to lose money. To round, use `math.round`. The character `'A'` is number 65 in the table of characters, as you saw in Chapter 1.

### More methods for text

{{output 02-086}}

An empty field between two commas becomes an empty string, not nothing; that matters when you read CSV files. And the last two lines are subtle: three spaces are not empty, because spaces are characters. When you check whether a field is blank, always `trim` first.

### Numbers can surprise you

{{output 02-087}}

A `BigDecimal` division that doesn’t end has to stop somewhere; Scala keeps 34 digits. With money, you’d then set the scale to 2. The remainder keeps the sign of the left number, so `-7 % 3` is -1. `math.round` goes up when the number is exactly in the middle: 2.5 becomes 3, and -2.5 becomes -2. And never compare `Double`s with `==`; compare `BigDecimal`s, or check that the difference is tiny.

Each of these took a few seconds to discover in the REPL. Make it a habit.
