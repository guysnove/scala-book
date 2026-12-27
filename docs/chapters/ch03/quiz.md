---
chapter: 3
---

# Quiz and summary for chapter 3

## What to remember

- Understand, plan, carry out in small steps, look back.
- `if` … `else` gives a value. The first true condition wins. Test the values at the boundary.
- `match` chooses by value, by condition, by type. Always add `case _` for data from outside.
- `while` repeats until a condition is false. `for (x <- items)` goes through every item, and `yield` builds a new list.
- A function takes parameters and gives back the value of its last expression. Write its types.
- Keep the logic in pure functions, and the printing and reading at the edges.
- Recursion needs a base case. For long sequences, use `@tailrec` or a loop.
- Check every input. `toDoubleOption` gives `Some` or `None`, and never crashes.
- In the debugger: predict, step, and look for the first variable that differs from what you expected.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Scala 3/2 Book: control structures: <https://docs.scala-lang.org/scala3/book/control-structures.html> (concepts apply to Scala 2.13)
- Tour of Scala: pattern matching: <https://docs.scala-lang.org/tour/pattern-matching.html>
- Tour of Scala: default and named arguments: <https://docs.scala-lang.org/tour/default-parameter-values.html> · <https://docs.scala-lang.org/tour/named-arguments.html>
- `scala.annotation.tailrec`: <https://www.scala-lang.org/api/2.13.x/scala/annotation/tailrec.html>
- `scala.io.Source`: <https://www.scala-lang.org/api/2.13.x/scala/io/Source$.html>
- Debugging with Metals in VS Code: <https://scalameta.org/metals/docs/editors/vscode/#run-and-debug>
- VS Code debugging: <https://code.visualstudio.com/docs/editor/debugging>
- Case study: US SEC, *In the Matter of Knight Capital Americas LLC*, Release No. 70694 (16 October 2013): <https://www.sec.gov/litigation/admin/2013/34-70694.pdf>
