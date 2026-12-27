---
chapter: 2
lesson: 5
---

# Strings and operators

## Strings and interpolation

### Useful methods for text

{{code 02/scala-basics/src/main/scala/Strings.scala 1-18}}

Data engineers spend a surprising amount of time cleaning text: names with stray spaces, codes in the wrong case, values to split apart. Scala’s `String` type has many built-in methods for that. You call a method with a dot after the value.

| Method | What it does |
|---|---|
| `raw.trim` | removes the spaces at both ends |
| `name.length` | the number of characters |
| `name.toUpperCase`, `name.toLowerCase` | change the capitals |
| `name.contains("OKA")` | is this text inside? true or false |
| `name.split(" ").toList` | cuts the text at every space, and shows the pieces as a list |
| `name.substring(0, 5)` | the characters from position 0 up to, but not including, position 5 |
| `name.replace("OKAFOR", "Okafor")` | swaps one piece of text for another |

Positions start at zero, not one. Inside a string, a backslash starts an escape: `\n` means a new line, and `\t` a tab. And to compare two strings, use `==`. In Scala, `==` compares the content of the text. If you’ve used Java, that’s different: there you’d need `.equals`.

{{output 02-065}}

The raw text, with its spaces, has 16 characters; trimmed, it has 12. `contains("OKA")` is true, because the original has OKAFOR in capitals. If we had searched for a small “oka”, the answer would be false: string comparisons are case-sensitive.

One important detail: none of these methods changed the original string. A Scala string never changes; every method gives you a new string. That’s called immutability, and it makes text processing safe in parallel programs like Spark.

### Three string interpolators

| Write | Result | Use it for |
|---|---|---|
| `s"Hi $name"` | `Hi Amara` | putting values into text |
| `s"Pay: ${hours * rate}"` | `Pay: 693.75` | any calculation, inside `${ }` |
| `f"£$pay%.2f"` | `£693.75` | formatting numbers: decimals, widths |
| `raw"C:\new"` | `C:\new` | backslashes stay as typed |

Building text from values is so common that Scala has a special way to write it, called string interpolation. Put the letter `s` before the opening quote. Inside the text, a dollar sign followed by a name inserts that value. For anything more than a simple name, like a calculation, use curly brackets after the dollar: `${hours * rate}`.

The `f` interpolator also formats: after the value comes a percent sign and a format. `%.2f` means a decimal number with exactly two places, which is perfect for money. And `raw` leaves backslashes alone, which is handy for Windows paths. You’ll use `s` constantly, `f` for reports, and `raw` rarely.

### The three interpolators in a program

{{code 02/scala-basics/src/main/scala/Interpolation.scala 1-14}}

Line 10 prints a table row, using widths. `%-10s` pads the name to ten characters, aligned left. `%6.1f` is a number six characters wide with one decimal, and `%8.2f` is eight wide with two decimals. Widths line values up in columns, which is exactly what the payslip project needs. The last lines print a Windows folder path, once written with `raw`, and once with `s`, where every backslash has to be doubled.

{{output 02-068}}

One more thing about `f`: it checks the types when the program is compiled. If you wrote `%d`, the format for whole numbers, next to a `Double`, the compiler would refuse it. It’s one more mistake caught before the program runs.

### Formats for f

| Format | Meaning | Example | Result |
|---|---|---|---|
| `%d` | a whole number | `f"$n%d"` | `42` |
| `%5d` | the same, at least 5 wide | `f"[$n%5d]"` | `[   42]` |
| `%.2f` | two decimal places | `f"$x%.2f"` | `3.14` |
| `%8.2f` | two decimal places, 8 wide | `f"[$x%8.2f]"` | `[    3.14]` |
| `%s` | text | `f"$name%s"` | `Ben` |
| `%-8s` | text, 8 wide, aligned left | `f"[$name%-8s]"` | `[Ben     ]` |
| `%%` | one percent sign | `f"5%%"` | `5%` |

This is a small table to come back to. You need two percent signs to print one, because a single one would start a format.

{{ask 02-070}}

## Operators

### Arithmetic

{{code 02/scala-basics/src/main/scala/Arithmetic.scala 1-24}}

Plus, minus, times with a star, divide with a slash, and `%`, which in programming means remainder, not percentage. As in school math, multiplication and division happen before addition and subtraction, and round brackets change the order. More math lives in the `math` object: square root, maximum, power.

Then the program rounds money: `BigDecimal("1234.565")`, with three decimals, is set to two decimals, using two different rounding modes, `HALF_UP` and `HALF_EVEN`. And there are shortcuts for updating a `var`: `+= 50` adds 50 to it, and `-= 30` subtracts 30.

{{output 02-072}}

10 divided by 3, with `Int`s, gives 3. The remainder, `10 % 3`, is 1, because three goes into ten three times, with one left over. The remainder is useful more often than you’d think: `number % 2 == 0` means the number is even. `10.0 / 3` ends with a 5: that last digit is the `Double`’s approximation showing through.

`HALF_UP` gives 1234.57: the usual school rule, where a five rounds up. `HALF_EVEN` gives 1234.56: a five rounds to the nearest even digit. This is called banker’s rounding; over millions of values it doesn’t drift upwards, and some financial systems require it. Which one to use is a business rule: ask, and write it down.

### Comparisons, and, or, not

{{code 02/scala-basics/src/main/scala/Comparisons.scala 1-19}}

Comparisons give a `Boolean`, true or false. There is `>` for greater than, `==` for “is equal”, `!=` for “is not equal”, and `<=` for “less than or equal”. Careful: a single equals sign gives a name a value; a double one asks a question.

Then we combine them. `getsOvertime` is `hours > 40 && !isSalaried`. Two ampersands, `&&`, mean “and”: both must be true. An exclamation mark means “not”: it flips true to false. `needsReview` is `hours > 60 || hours < 0`. Two vertical bars, `||`, mean “or”: at least one must be true. That’s a typical rule for data quality: impossible or suspicious hours get flagged.

{{output 02-074}}

`hours` is 42. The employee gets overtime, because the hours are over 40 and the employee is not salaried. The hours are not suspicious, so nobody needs to review them.

### Boolean logic in one table

| a | b | a && b (and) | a \|\| b (or) | !a (not) |
|---|---|---|---|---|
| true | true | true | true | false |
| true | false | false | true | false |
| false | true | false | true | true |
| false | false | false | false | true |

Here’s the whole of Boolean logic in one table. And is true only when both sides are true. Or is true when at least one side is true. Not flips the value. One more useful fact: Scala evaluates `&&` and `||` from left to right, and stops as soon as the answer is known. If the left side of an and is false, the right side is never even evaluated. This is called short circuit evaluation, and in Chapter 3 you’ll use it to guard against errors, for example: count is not zero, and total divided by count is above ten.

{{ask 02-076}}
