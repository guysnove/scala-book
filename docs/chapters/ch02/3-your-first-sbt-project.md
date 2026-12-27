---
chapter: 2
lesson: 3
---

# Your first sbt project

## Three files are enough

{{output 02-028}}

A Scala project needs surprisingly few files. Our `hello-scala` project has just three. `build.sbt` is the build definition. `project/build.properties` says which version of sbt to use. And `src/main/scala/Hello.scala` is our program. sbt and Metals will create everything else for themselves.

## The standard project layout

| Path | What goes there | Who creates it |
|---|---|---|
| `build.sbt` | the build definition: name, Scala version, libraries, settings | you |
| `project/build.properties` | which sbt version this project uses | you |
| `src/main/scala/` | your program’s source code | you |
| `src/test/scala/` | tests for that code (from Chapter 7) | you |
| `src/main/resources/` | files that are not code, such as settings | you, when needed |
| `target/` | compiled output: never edit it, never commit it to Git | sbt |
| `.bsp/`, `.metals/`, `.bloop/` | working data of sbt, Metals and Bloop | the tools |

This layout is a convention shared by sbt, Maven and Gradle, the main build tools of the Java world, so every Scala developer recognizes it instantly. You can always delete `target/`, because sbt can create it again. The dot at the start of a name such as `.metals` makes a folder hidden on Linux and macOS.

## Open the project in VS Code

Now we open the hello-scala folder in VS Code, with File, Open Folder. Within seconds, Metals notices the `build.sbt` file, and asks, in the bottom right corner: New sbt workspace detected, would you like to import the build? Click Import build. Metals then asks sbt to describe the project, starts its compile server, Bloop, and compiles everything. The first time on a new computer this takes a minute or two, because some tools are downloaded. Notice also the new icons in the Activity Bar: a flask for tests, and the Metals logo, an M.

## The build file, line by line

{{code 02/scala-basics/build.sbt 1-12}}

Lines that start with two slashes are comments, notes for humans that the computer ignores. Use them generously. This file is written in Scala, with sbt’s own vocabulary.

Line 2, `ThisBuild / scalaVersion := "2.13.18"`: read `:=` as “set to”. So, for this whole build, set the Scala version to 2.13.18. This one line decides which compiler sbt downloads. Line 3 is our own project’s version number. It appears in the names of files we build later, such as JAR files. Line 5 defines the project itself, called `root`, which lives in the current folder, `"."`. One build can contain several projects; for now, one is enough.

Inside `settings`, each setting is separated from the next with a comma. Four settings make our programs behave like real applications. `connectInput` lets the program read what we type. `fork` runs each program in its own, fresh Java Virtual Machine, as on a server. `outputStrategy` prints the program’s output directly. And the `javaOptions` line prints characters such as the pound sign correctly on every system, including Windows.

```text
sbt.version=1.13.1
```

The second file, `project/build.properties`, has one line. Whatever sbt launcher is installed on your computer reads this line, and uses exactly this version for the project. That’s what makes a build reproducible: anyone, on any computer, uses the same sbt, the same Scala and the same libraries, and gets the same result.

## The program, word by word

{{code 02/scala-basics/src/main/scala/Hello.scala 1-6}}

You saw a program like this in Chapter 1. This time, let’s understand every word.

- `object Hello {` An object is a named container for code. Curly brackets group lines together: everything until the matching closing bracket belongs to the object `Hello`.
- `def main(args: Array[String]): Unit = {` The word `def` defines a method, a named piece of code you can run. This one is called `main`, and that name is special: it’s where the Java Virtual Machine starts a program. `args` would hold any words typed after the program’s name; we don’t use them yet. `Unit` says that `main` gives back no result, it just does things. Chapter 3 explains methods fully. For now, treat this line as the standard way to start a program.
- `println("Hello, Scala!")` prints the text, then moves to a new line. Text in double quotes is called a string.
- The two closing curly brackets end `main`, and then the object.

VS Code draws thin vertical lines to show which brackets belong together, and Metals underlines them in red if they don’t match. A Scala file can contain any number of objects, and the file name doesn’t have to match. But naming the file after its main object is a good habit.

Once Metals has imported the build, look just above the main method: two small links, run and debug. Clicking run compiles and runs the program, with its output in VS Code’s Debug Console. It’s convenient. But in this book we’ll mostly run programs with sbt in the terminal, because that’s exactly how they run on build servers and in production, and the output is the same.

## Run it with sbt

{{output 02-040}}

In the terminal, type `sbt run`. sbt starts, reads the project definition, and compiles one Scala source: the compiler turns `Hello.scala` into bytecode. Then it runs `Hello`, and there’s our line: “Hello, Scala!” Finally comes `[success]`, with the total time. That green “success”, or the word “error” in red, is the first thing to look for whenever sbt finishes.

The first run in a new project takes longer, because sbt has to start and compile everything. Later runs only compile what changed.

Where did the compiled program go? Into `target/scala-2.13/classes`. The folder now has two files, `Hello.class` and `Hello$.class`: the bytecode, which you met in Chapter 1. You never edit these files; sbt creates them again whenever they are needed.

## What happens when you type sbt run

{{diagram 02-042}}

Let’s slow down and see everything that happens when you type sbt run, because when something goes wrong, knowing the steps tells you where to look. One: the sbt launcher starts, reads `project/build.properties`, and starts exactly that sbt version. Two: sbt loads the build, reading `build.sbt`. The first time, it downloads the Scala compiler and libraries into a cache folder in your home directory, so later projects using the same versions start immediately. That’s why the very first build needs an internet connection, and later ones don’t.

Three: it compiles, only the files that changed, into class files in target. Four: it starts a new Java Virtual Machine, because of our `fork` setting, and runs the main method. And five: it reports success or error, and the time. If it fails at step two, it’s a build or download problem; at step three, a compile error in your code; at step four, a run time error. Three different kinds of problem, three different places to look.

## The sbt commands for every day

| Command | What it does |
|---|---|
| `sbt compile` | compile `src/main/scala`, and report errors |
| `sbt run` | compile, then run the program (it asks which one, if there are several) |
| `sbt "runMain Greeter"` | compile, then run one program by its name |
| `sbt clean` | delete `target/`; the next compile starts from scratch |
| `sbt test` | compile and run the tests (Chapter 7) |
| `sbt` | start the sbt shell; then type `compile` or `run` without waiting for sbt to start |
| `~compile` (in the sbt shell) | compile again every time you save a file |

Note the double quotes in `sbt "runMain Greeter"`, so that the terminal passes it to sbt as one command. `clean` is useful when something looks strangely out of date. And a big time saver is the sbt shell: type `sbt` on its own, and you get a prompt where every command starts at once. To leave it, type `exit`.

## The sbt shell

{{output 02-044}}

sbt starts once, loads the project, and shows its own prompt. Now commands run without starting sbt again. The program `Values` took only one second, because sbt was already running and nothing had to be compiled. When you’re working on a project for a while, keep an sbt shell open in one terminal.

## Compiling from scratch, and compiling again

{{output 02-045}}

This is a bigger project: `scala-basics`, which has nine small programs. `sbt clean compile` first deletes everything that was compiled, then compiles all nine again.

And compiling again, without changing anything: sbt notices that no source file changed, so there’s nothing to compile, and it finishes almost instantly. This is called incremental compilation: sbt only recompiles the files you changed, and the files that depend on them. On big projects, it’s the difference between seconds and minutes.

{{ask 02-047}}

## VS Code and Metals features

### Three helpful features of VS Code

Three more VS Code and Metals features you’ll use daily. First, the Command Palette: press F1, or control shift P, and type part of a command’s name. Every feature of VS Code and its extensions is in here. Typing metals lists all of Metals’ commands: analyze stack trace, import build, restart build server, and many more. If you forget a keyboard shortcut, the Command Palette always has the command.

Second, “go to definition”. Click on a name and press F12, and the cursor jumps to the place where that name is defined. In a long program, or in a library, this is how you find out where something comes from. Ctrl and a click does the same with the mouse.

<div class="pair" markdown="1"><div markdown="1">
**Before**

```scala
object Messy{
def main(args:Array[String]):Unit={
val a=1;val b =   2
           println( a+b )}
}
```
</div><div markdown="1">
**After “Format Document”**

```scala
object Messy {
  def main(args: Array[String]): Unit = {
    val a = 1; val b = 2
    println(a + b)
  }
}
```
</div></div>

Third, formatting. The first program was typed carelessly: missing spaces, two statements on one line with a semicolon, odd indentation. It compiles, but it’s hard to read, and in a team, everyone’s personal style makes changes hard to compare.

Running Format Document from the Command Palette, the first time in a project, Metals says: no `.scalafmt.conf` file detected. Scalafmt is the standard Scala formatter, and that file holds its settings. Click Create `.scalafmt.conf`: Metals writes a small file with the formatter version and the Scala dialect, 2.13.

After formatting, the program has consistent spaces around equals and operators, two space indentation, one bracket per line. The semicolon stayed, because the formatter changes layout, never meaning. Commit the `.scalafmt.conf` file with your project, so everyone formats the same way. You can also turn on format on save in VS Code’s settings.
