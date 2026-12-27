---
chapter: 3
lesson: 2
---

# Making decisions

## if and else

### Making a choice

{{code 03/control-flow/src/main/scala/Decisions.scala 1-31}}

The simplest decision is `if`. In round brackets comes a condition, a `Boolean`. If it’s true, the code in the curly brackets runs; if it’s false, it’s skipped. Lines 8 to 10 print a warning when the withdrawal is larger than the balance.

Now something special about Scala. `if` isn’t only a statement that does something; it’s an expression that produces a value. `val status = if (balance >= 0) "in credit" else "overdrawn"`: the whole `if` gives back one of two strings, and `status` receives it. No `var`, no changing anything later.

With more than two possibilities, chain them with `else if`. They’re checked from the top, and the first true condition wins. A score of at least 800 is excellent. Otherwise, at least 670 is good. And so on, with a final `else` for everything left. Order matters: if we checked “at least 580” first, a score of 800 would wrongly be called fair.

{{output 03-010}}

The withdrawal of 150 is larger than the balance of 120, so the warning prints. The balance is positive: in credit. A score of 640 is below 670 but at least 580: fair. And `needs review` is true: over 500, on a weekend.

### An if without an else

{{code 03/control-flow/broken/IfNoElse.scala.txt 1-8}}

A mistake almost everyone makes once. Here, `status` is declared as a `String`, and given an `if` without an `else`. Why? If the balance isn’t negative, what would status be? There’s no answer, so the compiler refuses.

{{output 03-012}}

The compiler says: type mismatch, found `Unit`, required `String`. `Unit` is Scala’s word for no useful value. An if without an else has type `Unit`, because one of its paths produces nothing. The fix: add an else, such as else in credit. When you use if as a value, always write the else.

### Statement or expression?

<div class="cards"><div><h4>if as a statement</h4><ul><li>does something: prints, or changes a <code>var</code></li><li><code>else</code> is optional</li><li><code>if (x &gt; 10) println("big")</code></li></ul></div><div><h4>if as an expression</h4><ul><li>produces a value: no <code>var</code> needed</li><li>needs an <code>else</code> for every path</li><li><code>val label = if (x &gt; 10) "big" else "small"</code></li></ul></div></div>

So, two ways of using if. As a statement, it does something, like printing or changing a var, and the else is optional. As an expression, it produces a value, and every path needs an else. Prefer the expression style: it pairs naturally with val, and the compiler checks that every case has an answer. This expression style is how Spark code is written too, with a function called when, which you’ll meet in Chapter 12.

### Test the boundaries

| Condition | Values to try | Why |
|---|---|---|
| `score >= 670` | 669, 670, 671 | just below, exactly at, just above |
| `amount > maxSingle` (500) | 499.99, 500.00, 500.01 | is 500 itself allowed? The rules must say |
| `balance - amount < -200` | a payment that lands exactly on -200 | `<` or `<=` decides it |
| empty input | `""` and `"   "` | trim first, then check |

Most bugs in conditions sit at the boundaries. For “score at least 670”, test 669, 670 and 671: just below, exactly at, and just above. If you only test 700, a mistaken greater than instead of greater than or equal would never show up. For the maximum single withdrawal of 500: is a withdrawal of exactly 500 allowed?

Our code says yes, because it rejects only amounts greater than 500. That’s a business decision, and the rules must state it, in writing. The same for the overdraft: a payment landing exactly on -200. And empty input, including spaces only. Make boundary values a habit: they’re the cheapest tests with the highest chance of finding a bug.

### Simpler conditions

| Instead of… | Write… | Because |
|---|---|---|
| `if (ok == true)` | `if (ok)` | `ok` is already a Boolean |
| `if (x > 10) true else false` | `x > 10` | the comparison is the answer |
| `if (a) { if (b) … }` | `if (a && b) …` | one condition, less nesting |
| `!(x < 0 \|\| x > 100)` | `x >= 0 && x <= 100` | say what you want, not what you don’t want |

These four simplifications make conditions easier to read. The last two forms are equivalent, by a rule called De Morgan’s law, but one is much easier to check at a glance.

{{ask 03-016}}

## Pattern matching

### match: choose by value, by condition, by type

<p class="key">value match { case pattern =&gt; result … }</p>

When there are many possibilities, a chain of else ifs gets hard to read. Scala offers something better: pattern matching. You write a value, the word match, and a list of cases. Each case has a pattern, an arrow, and a result. Scala checks the cases from the top and uses the first one that fits. It’s like a switch statement in other languages, but much more powerful: it can match exact values, conditions, types, and the structure of data. Scala programmers use it constantly, and so does Spark’s own source code.

### Match a value, and use guards

{{code 03/control-flow/src/main/scala/Matching.scala 1-31}}

The first example matches a transaction code. `case "DP"` gives deposit, `case "WD"` withdrawal, and `case "TR"` transfer. The last one, `case _`, is special: the underscore matches anything, so it catches everything else, like a final `else`. Like `if`, `match` is an expression: the whole thing produces the description.

The second example adds guards. `case 0` is exactly zero. `case a if a < 0` gives the value a name, `a`, and then adds a condition with `if`. Only when the condition is true does the case match. Then come small and medium, and the underscore for everything else: large.

### Match a type, or two values at once

{{code 03/control-flow/src/main/scala/Matching.scala 32-46}}

Pattern matching can also ask: what type is this? Here’s a list with four different kinds of value: an `Int`, a `String`, a `Double` and a `Boolean`. `case i: Int` matches only `Int`s, and gives us the value as an `Int`, so we can double it. `case s: String` gives a `String`, so we can ask for its length. A final case, named `other`, catches the rest.

The last example matches a tuple: two values in round brackets, treated as one. We match on a day and a transaction type together. The vertical bar means “or”: Saturday or Sunday, with a withdrawal, gets the weekend rule. Matching on several things at once is where `match` really beats `if`.

{{output 03-020}}

`WD` means withdrawal, and 2,500 is medium. Then come the four values: an `Int`, doubled; a `String` with its length; a `Double`; and the `Boolean`, which the last case caught. And a withdrawal on a Saturday gets the lower limit.

### When no case fits

{{code 03/control-flow/src/main/scala/NoMatch.scala 1-7}}

One danger. This match has no catch all case. The code is `XX`, which is neither `DP` nor `WD`. It compiles without complaint. So what happens when it runs? Guess, then try it.

{{output 03-022}}

It crashes in line 5. When no case fits, Scala throws a `MatchError`. In data engineering, input always contains values nobody expected, so give every match over outside data a catch all case that handles the unexpected deliberately: a default, an error message, or a quarantine. Exactly like Chapter 1’s pipeline.

### Try it in the REPL

{{output 03-023}}

The first three lines are small matches: with “or”, with a guard, and with a tuple. The last two lines prepare something new. `"72.40".toDoubleOption` gives `Some(72.4)`, and `"abc".toDoubleOption` gives `None`. `Option` is a type that holds either `Some` value or `None`, and a `match` is the natural way to handle both cases, as the lesson on checking input shows. Chapter 6 is all about `Option` and its relatives.

{{ask 03-024}}
