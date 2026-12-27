---
chapter: 2
---

# Quiz and summary for chapter 2

## What to remember

- The tools: JDK 21, sbt, VS Code and Metals. sbt downloads the right Scala for each project.
- In the terminal: `pwd`, `ls`, `cd`, `mkdir -p`. The up arrow repeats a command, Tab completes a name, Ctrl+C stops a program.
- A project has `build.sbt`, `project/build.properties` and `src/main/scala`. The folder `target/` is output.
- `sbt compile`, `sbt run`, `sbt "runMain Name"`. sbt compiles only what changed.
- Use `val` almost always, and `var` rarely.
- Types: `Int`, `Long`, `Double`, `BigDecimal`, `Boolean`, `Char`, `String`. Money is always `BigDecimal`.
- Put values into text with `s"…"`, and format them with `f"…"`.
- `==` compares, `=` gives a value. `&&` is and, `||` is or, `!` is not.
- An error says where, what, and shows the line. In a stack trace, look for the first line of your own file.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- VS Code: <https://code.visualstudio.com/>  · Docs: <https://code.visualstudio.com/docs>
- Eclipse Temurin (Adoptium) JDK 21: <https://adoptium.net/>
- sbt: <https://www.scala-sbt.org/download/>  · Reference manual: <https://www.scala-sbt.org/1.x/docs/>
- Metals for VS Code: <https://scalameta.org/metals/docs/editors/vscode/>
- Coursier (`cs setup`): <https://get-coursier.io/docs/cli-installation>
- Scala 2.13 documentation: <https://docs.scala-lang.org/>
- Tour of Scala: basics: <https://docs.scala-lang.org/tour/basics.html>
- String interpolation: <https://docs.scala-lang.org/overviews/core/string-interpolation.html>
- `scala.math.BigDecimal` API: <https://www.scala-lang.org/api/2.13.x/scala/math/BigDecimal.html>
- Scalafmt: <https://scalameta.org/scalafmt/>
- Ariane 5 Flight 501 Failure, Report by the Inquiry Board (Paris, 19 July 1996) — e.g. <https://www-users.cse.umn.edu/~arnold/disasters/ariane5rep.html>
- US GAO, "Patriot Missile Defense: Software Problem Led to System Failure at Dhahran, Saudi Arabia", IMTEC-92-26 (1992): <https://www.gao.gov/products/imtec-92-26>
