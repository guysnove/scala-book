---
chapter: 2
lesson: 7
---

# Input, output and a till receipt

## Console input and output

### A program that asks questions

{{code 02/scala-basics/src/main/scala/Greeter.scala 4-12}}

So far our programs only print. This one asks questions. `import scala.io.StdIn` makes the keyboard available: `StdIn` is short for “standard input”. Scala’s library is organized in packages, like folders, and `import` says which one to look in.

`print`, without `ln`, prints the question but stays on the same line, so the answer appears right after it. `StdIn.readLine()` waits until the user types something and presses Enter, and gives back what they typed, as a `String`. For the hours we need a number, but `readLine` always returns text, so `.toDouble` converts it. That conversion can fail, if the text isn’t a number. Remember that.

Run it, and answer its two questions. For example, type “Amara” and then “37.5”. The program answers: “Thanks, Amara. You worked 37.5 hours.” On your own computer this works because of the `connectInput` setting in `build.sbt`, which passes your keyboard to the program.

### When the answer is not a number

{{output 02-091}}

Now be a difficult user. Type the word “forty” instead of a number. The program crashes, with a long red message. This is a run-time error, also called an exception: the program compiled fine, but something went wrong while it was running. Let’s learn to read this, because you’ll see thousands of these as a data engineer.

### Reading a stack trace, top to bottom

| Line | What it tells you |
|---|---|
| `Exception in thread "main"` | the program stopped: nobody handled a problem |
| `java.lang.NumberFormatException` | the kind of problem: text that isn’t a number |
| `For input string: "forty"` | the exact value that caused it |
| `at java.base/jdk.internal.math…` (several lines) | inside Java’s own code: usually skip these |
| `at Greeter$.main(Greeter.scala:9)` | **your** code: the file `Greeter.scala`, line 9. Start here |

That long message is called a stack trace, and it has a pattern. First come the type of the exception and the exact input. Then a list of lines that start with “at”. Each is a place in the code that was running, the most recent first. The first few are inside Java’s own code; skip those. Look for the first line that mentions your own file: `Greeter.scala`, line 9. That’s where to start.

And how do we fix it? We can’t stop users typing words. In Chapter 3, you’ll learn to check input and ask again. In Chapter 6, you’ll handle failures safely with types like `Option` and `Try`. For now, the skill is reading the trace: what went wrong, with which value, and where in my code.

{{ask 02-101}}

## Live coding: a till receipt

### Build a program in small steps

Professionals don’t write 50 lines and then run them. They write a little, run it, fix what’s wrong, and repeat. Each step should take a minute or two, and end with something that works. We build a shop-till receipt for one item that way. The mistakes are kept in, because seeing them fixed is the most useful part.

### Step 1: the smallest program that runs

{{code 02/scala-basics/receipt-steps/step1.scala.txt 1-7}}

An object called Receipt, a main method, and two lines of output: the shop’s name, and the word Receipt. Nothing clever. The point of step one is to prove that the project, the file and the run command all work, before there’s any real logic to go wrong.

Run it. It prints two lines, and that is a success. Now we have a working base, and every next step is small.

### Step 2: read the price and the quantity

{{code 02/scala-basics/receipt-steps/step2.scala.txt 1-14}}

Now read the item’s name, price and quantity from the keyboard, multiply, and print the line. Run it, and the compiler finds three problems at once: “not found: value StdIn”, on lines 6, 8 and 10. “Not found” means that the compiler doesn’t know that name. `StdIn` lives in the package `scala.io`, and we forgot to import it.

Notice how quickly we found that. The step was small, so the mistake had to be in the few lines we just wrote.

### Step 3: the missing import

{{code 02/scala-basics/receipt-steps/step3.scala.txt 1-16}}

One line is added at the top: `import scala.io.StdIn`.

{{output 02-098}}

A customer would not be amused. The program compiled, and it ran, and it’s still wrong. That’s the most dangerous kind of bug: no error message at all. The cause is our choice of type: we read the price with `toDouble`, and a `Double` can’t store 0.1 exactly. We need `BigDecimal`.

### Step 4: exact money, tidy output

{{code 02/scala-basics/receipt-steps/step4.scala.txt 1-19}}

Line 11 reads the price as a `BigDecimal`, from the trimmed text, and line 13 reads the quantity as an `Int`. The total is price times quantity, set to two decimal places, rounding half up. Then the program prints the line between two rules of dashes, with `f`: the quantity three wide, the item name padded to 12, and the total aligned right.

{{output 02-100}}

With the same inputs, the total is 30 pence. That is exactly right, and neatly aligned. Four small steps, and each of them either worked or told us precisely what was wrong. Work in small steps too when you do the exercises. It feels slower; it’s much faster.
