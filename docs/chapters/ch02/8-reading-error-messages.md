---
chapter: 2
lesson: 8
---

# Reading error messages

## Errors are information

You have met a few errors already. Reading them well decides how fast you learn. Every professional programmer sees error messages all day long. The difference between a beginner and an expert isn’t that the expert makes no mistakes; it’s that the expert reads the message, calmly, and fixes it in a minute.

There are two kinds. Compile errors: the compiler refuses the code, and nothing runs at all. And run time errors, or exceptions: the code compiled, ran, and then something went wrong, like the hours typed as a word. Compile errors are the friendly kind: they’re caught early, and they tell you exactly where.

## Two classic mistakes

{{code 02/scala-basics/broken/TypeMismatch.scala.txt 1-8}}

This file has two classic mistakes. Can you see them before you read on? Metals underlines both in red the moment the file is saved, and lists them in the Problems panel with their line and column. Clicking a problem jumps straight to it.

{{output 02-104}}

The first error is on line 4, column 22: “type mismatch”. Then come two very helpful lines: found, a `String`; required, an `Int`. We declared `hours` as an `Int`, and gave it text. The compiler tells you what it got, and what it needed. The fix is `val hours: Int = 40`, without quotes.

The second error is on line 6: “not found: value rat”. We typed `rat` instead of `rate`. “Not found” almost always means a typing mistake, a name used before it was defined, or a missing import.

And notice: “two errors found”. The compiler reports everything it can in one go. Fix them from the top, because a single early mistake sometimes causes several later messages.

## The bracket that is never closed

{{code 02/scala-basics/broken/MissingBracket.scala.txt 1-7}}

A third classic: a round bracket is opened on line 4, and never closed. Run it, and look at the line number in the message. It is not line 4.

{{output 02-106}}

sbt says: line 6, column 3, “')' expected but '}' found”. The compiler only realized that something was wrong when it reached the curly bracket on line 6. Until then, it thought the expression might continue on the next lines. So for missing brackets and quotes, the real mistake is usually above the place where the error is reported. VS Code helps: put the cursor next to a bracket, and it highlights the matching one.

## A routine for any error message

1. Read the first error first — later ones may be caused by it
2. Where: file, line, column (Scala) or your first “at ...” line (stack trace)
3. What: the message in your own words — type mismatch, not found, NumberFormatException...
4. Look at that line, and the line above it
5. Change one thing, then compile or run again
6. Still stuck? Copy the exact message into a search engine or the documentation

Here’s a routine that works for any error. Read the first error first; later ones are often consequences of it. Find where: the file, line and column; or, in a stack trace, the first line in your own code. Then put the message into your own words: the compiler expected an Int and got a String.

Look at that line, and the line above it, because missing brackets and quotes are reported late. Change one thing at a time, and try again; changing five things at once makes it impossible to know what helped. And if you’re stuck, search for the exact message, in quotes. Somebody has almost certainly had the same problem before. You’ll practice this routine in the exercises.

{{ask 02-108}}
