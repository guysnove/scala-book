---
chapter: 3
lesson: 4
---

# Functions and scope

## Functions

### Name a piece of work

Now the most important building block of any program: the function. A function takes some inputs, does some work, and gives back a result. You define it once, with the word def, and then use it, or call it, as often as you like, from anywhere. Think of a recipe card. The card is written once; the ingredients change each time you cook. `interest(balance, rate)`: give it the ingredients, get the result. In Scala, a function defined inside an object is called a method. In everyday speech, people use the two words for the same thing, and so does this book.

### How to write a function

{{code 03/control-flow/src/main/scala/Functions.scala 1-31}}

Look at the first function, `interest`. In round brackets come the parameters: `balance: BigDecimal` and `annualRate: BigDecimal`. Each has a name and a type. After the closing bracket, `: BigDecimal` is the result type: what the function gives back. Then an equals sign, and the body: the balance times the rate, divided by 12, rounded to pence.

When the body needs several lines, wrap them in curly brackets, as in `fee`. The fee is 1.5 percent, but at least 50 pence. There’s no `return` word: in Scala, the value of the last expression in the body is the result.

A parameter can have a default value: `currency: String = "£"`. Callers can leave it out, and get the default. A function that does something, like printing, rather than calculating a value, returns `Unit`. `printLine` prints a label and an amount, using `formatMoney`: functions call other functions, and that’s how programs are built.

The last two are an example of overloading: two functions with the same name, `describe`, but different parameter types. One takes a `BigDecimal`, the other an `Int`. Scala picks the right one from the type of the argument you pass.

### Calling functions

{{code 03/control-flow/src/main/scala/Functions.scala 32-39}}

`formatMoney` with only an amount uses the default currency; with a second argument, it uses the euro sign. You can also write the parameter names in the call: `formatMoney(currency = "$", amount = …)`, in any order. These named arguments are very helpful when a function has several parameters of the same type, where swapping two by mistake would compile fine and be wrong.

{{output 03-037}}

The monthly interest on £2,400 at 3% a year is £6. For the fee on £20, 1.5 percent would be 30 pence, so the minimum applies: 50 pence. On £400 it is £6. The last line, “7 transactions”, comes from the `Int` version of `describe`.

### Two mistakes the compiler finds

{{code 03/control-flow/broken/NoResultType.scala.txt 1-8}}

This file has two mistakes. The function `factorial` calls itself, and has no result type. And `main` calls it with the text `"5"` instead of the number 5.

{{output 03-039}}

First: “recursive method factorial needs result type”. Scala can work out most result types, but not for a function that calls itself, because to know its type it would need to know its type. The fix is to write `: Int`, or better `: BigInt`. It’s good practice anyway: always write the result type of a function.

Second: “type mismatch”. The parameter types of a function are a contract, and the compiler checks every call against it. That’s the payoff of writing types: a wrong call never reaches production.

### What makes a good function

1. Does one thing, and its name says what: fee, validate, newBalance
2. Gets everything it needs as parameters — no hidden inputs
3. Returns a result instead of printing it, when it calculates
4. Is short: if you need to scroll, split it
5. Has explicit parameter and return types

What makes a good function? It does one thing, and its name says what. `fee`, validate, new balance. It gets everything it needs as parameters, with no hidden inputs, so you can understand it, and test it, on its own. And when it calculates something, it returns the result rather than printing it, so the result can be used elsewhere, or checked by a test.

It’s short; if you need to scroll to read it, split it into smaller functions. And it has explicit types. Functions like these are reusable: the same fee function works in a statement, in a report, and in a Spark job.

### A function can be a value

{{output 03-041}}

`greet` has a default greeting, so `greet("Amara")` works. The line with `double` is a preview of something important: `(x: Int) => x * 2` is a function written as a value, called a lambda or anonymous function. Its type is `Int => Int`: it takes an `Int`, and gives an `Int`. Functions that are values can be passed to other functions. That is the heart of functional programming in Chapter 5, and of every Spark program you’ll write.

### Pure functions and side effects

<div class="cards"><div><h4>Pure function</h4><ul><li>result depends only on its parameters</li><li>changes nothing outside itself</li><li>same input → same output, always</li><li>fee(amount), newBalance(kind, amount, balance)</li></ul></div><div><h4>Function with side effects</h4><ul><li>prints, reads input or files, changes a var outside</li><li>result may depend on the outside world</li><li>harder to test and to run in parallel</li><li>readLines(path), printLine(...), main</li></ul></div></div>

One more idea about functions, which matters a lot for data engineering. A pure function’s result depends only on its parameters, and it changes nothing outside itself: same input, same output, always. `fee` and `newBalance` are pure. A function with side effects interacts with the outside world: it prints, reads a file, asks the user, or changes a var elsewhere.

`readLines` and `printLine` have side effects. Programs need both, of course. The trick is to keep the logic pure and push the side effects to the edges: read the input, then run pure rules, then print. Pure functions are trivial to test, and safe to run in parallel on a hundred machines, which is exactly what Spark does with your functions.

{{ask 03-043}}

## Scope

### Where can a name be used?

{{code 03/control-flow/src/main/scala/Scope.scala 5-24}}

Scope answers that question. `bankName` is defined directly inside the object, so every function in the object can see it. `title` is defined inside the function `statementHeader`, so it exists only while that function runs, and only inside it. No other function can change it by accident.

The same goes for blocks. `message` is defined inside the curly brackets of the `if`, so it only exists there. Using it outside, as in the commented line, would fail to compile with “not found: value message”.

Then there is shadowing. Inside a new block, we define another `total`, 99. Inside the block, the inner `total` hides the outer one; after the block, the outer one, 10, is visible again. It’s legal, but confusing. Avoid using a name twice like this in real code.

{{output 03-045}}

The rule of thumb: define each name in the smallest scope that needs it. The smaller the scope, the fewer places can misuse it.
