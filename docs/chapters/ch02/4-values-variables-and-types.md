---
chapter: 2
lesson: 4
---

# Values, variables and types

## val and var

### Naming values

Now the Scala language itself, starting with the most basic need of any program: remembering things. An hourly rate, a number of hours, an employee’s name. You store each one under a name, so you can use it later. Scala gives you two ways to do that. val, short for value, for something that never changes once it’s set. And var, short for variable, for something that can change. The difference is small to type, and big in its consequences.

### An analogy: a sealed label and a whiteboard

<div class="cards"><div><h4>A sealed jar: val</h4><p>The label says “hourlyRate”. Inside is 18.50. Anyone can read it. Nobody can change it.</p></div><div><h4>A whiteboard: var</h4><p>The label says “hoursWorked”. It showed 7.5 this morning, and now it shows 9.5. Anyone can rub it out and write a new number.</p></div></div>

An analogy. A val is like a sealed jar with a label: you put 18.50 inside, label it hourly rate, and seal it. Anyone can read it, nobody can change what’s inside. A var is like a whiteboard with a label: hours worked, currently 7.5. Anyone can rub it out and write a new number.

Later in the day, hours worked becomes 9.5. Convenient. But now, to know its value, you have to know everything that happened to it before. In a large program, with many people changing the same whiteboard, that’s how bugs creep in. That’s why Scala programmers use val almost everywhere, and var only when there’s a good reason.

{{code 02/scala-basics/src/main/scala/Values.scala 1-12}}

Here’s the same idea in code. Line 4, `val hourlyRate = 18.50`: the equals sign means “give this name this value”. It’s not a question, and it’s not math. Line 5, `var hoursWorked = 7.5`: a `var`, because we’ll change it.

Read line 7 from the right: take the current `hoursWorked`, add 2, and store the result back in `hoursWorked`. As a math equation it would be nonsense; as an instruction it’s fine. And it’s allowed, because `hoursWorked` is a `var`. Line 9 makes a new value, `pay`, from the other two.

Notice the names. They use “camel case”: they start with a small letter, and every following word starts with a capital, like `hoursWorked`. That’s the Scala convention.

{{output 02-051}}

The pay is 175.75: 18.50 times 9.5. The program did each line in order, top to bottom, and the var changed in between.

### A val refuses to change

{{code 02/scala-basics/broken/ValReassign.scala.txt 1-8}}

Now let’s break the rule on purpose, to see what happens. This program declares `hourlyRate` as a `val`, and then tries to set it to 20. As soon as the file is saved, Metals underlines the problem in red, and the Problems panel at the bottom lists it, with the file and line. The program never runs. The mistake was caught before it could do any harm. That’s the compiler protecting you, and it’s one reason Scala is popular for data pipelines: a whole category of mistakes can’t reach production.

{{output 02-053}}

This is the same error from `sbt compile`, in the terminal. Read it in three parts. First, where: the file name, then `5:16`, which means line 5, column 16. Second, what: “reassignment to val”. Third, the line itself, with a caret, `^`, that points at the problem. Where, what, and the line: every Scala compile error has this shape, and once you know it, errors stop being scary.

### When to use which

<div class="cards"><div><h4>Use val (almost always)</h4><ul><li>rates, limits, settings</li><li>anything calculated from other values</li><li>names you’ll read later</li><li>Spark code: nearly 100% val</li></ul></div><div><h4>Use var (rarely)</h4><ul><li>arunning total in a simple loop</li><li>acounter that really must change</li><li>and even then: keep it small and local</li><li>Chapter 5 shows how to avoid most of them</li></ul></div></div>

So when do you use which? Use val by default, almost always: rates, limits, settings, and anything calculated from other values. In the Spark code later in this book, you’ll find hardly a single var. Use var only when something genuinely has to change, like a running total in a simple loop. Keep it small, and local to a few lines. In Chapter 5, functional programming gives you ways to avoid most vars altogether.

### Naming things well

| Rule or convention | Good | Not allowed, or avoid |
|---|---|---|
| start with a letter; use letters, digits, `_` | `hours2`, `overtimeHours` | `2hours` (not allowed) |
| no spaces; use camel case for values | `hourlyRate` | `hourly rate` (not allowed), `hourly_rate` |
| a capital first letter for objects and types | `object Payroll` | `object payroll` |
| reserved words can’t be names | | `val`, `var`, `object`, `def`, `if`, `class`… |
| say what it is, not how it’s stored | `netPay`, `taxFreePerWeek` | `x`, `tmp`, `data2`, `theNumber` |

Names are most of what other people read in your code. So name things after what they mean. `netPay` and `taxFreePerWeek` explain themselves; `x`, `temp` and `data2` explain nothing. A good name is often better than a comment.

### Comments: three kinds

<div class="cards"><div><h4>Line and block comments</h4><ul><li><code>//</code> to the end of the line</li><li><code>/* … */</code> over several lines</li><li>explain why, not what</li><li>keep them true when the code changes</li></ul></div><div><h4>Documentation comments</h4><ul><li><code>/** … */</code> before an object or a method</li><li>Metals shows them when you hover</li><li>the tool scaladoc turns them into web pages</li><li>used from Chapter 3 on</li></ul></div></div>

The best comments explain why, not what: the code already says what. “Invented rules, not real tax law” is a great example: it tells the reader something the code can’t.

{{ask 02-057}}

## Data types

### Scala’s basic types

| Type | Holds | Example | Good to know |
|---|---|---|---|
| `Int` | whole numbers | `42` | from about -2.1 to +2.1 billion |
| `Long` | big whole numbers | `3000000000L` | up to about 9.2 billion billion |
| `Double` | approximate decimals | `21.7` | about 15 to 16 digits |
| `BigDecimal` | exact decimals | `BigDecimal("41250.00")` | exact, but slower: use it for money |
| `Boolean` | true or false | `true` | only two values |
| `Char` | one character | `'B'` | single quotes |
| `String` | text | `"Amara Okafor"` | double quotes, any length |

Every value in Scala has a type, as you learned in Chapter 1. These are the ones you’ll use most: `Int`, for whole numbers between about minus and plus 2.1 billion. And Long, for bigger whole numbers. To write a Long, put a capital L after the number. Double, for approximate decimal numbers, like a temperature or a measurement.

And `BigDecimal`, for exact decimal numbers. Money always goes in `BigDecimal`, as Chapter 1 showed: a Double can’t even store 0.1 exactly. Boolean, which holds only true or false. Char, a single character, in single quotes. And String, text of any length, in double quotes. Single quotes and double quotes are not interchangeable in Scala: single for one Char, double for a String.

{{code 02/scala-basics/src/main/scala/Types.scala 1-25}}

Here are all seven in a program. This time, each type is written explicitly, after a colon. Read `val employees: Int = 42` as: `employees`, of type `Int`, is 42. The `Long` holds 3 billion, which is too big for an `Int`, so it needs the `L` at the end.

Notice how the `BigDecimal` is created from text, in quotes: `BigDecimal("41250.00")`. Creating it from text keeps it exact, including the two decimal places. At the bottom are two experiments: what happens at the very top of the `Int` range, and what 7 divided by 2 gives. What do you expect?

{{output 02-060}}

The first seven lines are as expected. Note that the `BigDecimal` kept both zeros after the point. Now the surprises.

The largest `Int` is 2,147,483,647. Add one, and you get -2,147,483,648. That is not an error message: the number silently wrapped around to the most negative `Int`. This is called overflow. And 7 divided by 2, with two `Int`s, is 3, not 3.5. Dividing two whole numbers gives a whole number, and the fraction is thrown away. Make either side a `Double`, `7 / 2.0`, and you get 3.5. Both of these have caused real, expensive bugs, as you’ll see in this chapter’s case study.

### Why overflow wraps around

{{sim odometer}}

Why does overflow wrap around? Think of an old car’s mileage counter, an odometer, with five digits. It can show up to 99999. One more mile, and it rolls over to 00000. The car didn’t go back in time; the counter simply ran out of digits. An Int is a counter with 32 binary digits, and one of them is used for the sign, so instead of rolling to zero, it rolls to the most negative number.

Same idea. The lesson for data engineering: when values can get large, such as row counts, money in pence, or file sizes in bytes, use Long. A single Spark table can easily hold more than 2.1 billion rows, and Spark’s count returns a Long for exactly that reason.

### Overflow in a real calculation

Let’s do guided exercise two together, because it shows overflow in a realistic calculation. Seconds per year: 60 times 60 times 24 times 365: 31 million, 536,000. Fits comfortably in an Int. Milliseconds per year: a thousand times all of that. The answer should be 31,536,000,000. But the Int version printed 1 billion, 471 million and so on: a wrong, but believable, number.

No error. That’s the danger: a wrong number that looks fine. The fix: write 1,000 L. Now the first number is a Long, so the multiplication happens in Long, step by step, and the result is right: 31,536,000,000. One letter. Timestamps in milliseconds are everywhere in data engineering, in Kafka messages and log files, so you’ll meet exactly this.

{{ask 02-063}}
