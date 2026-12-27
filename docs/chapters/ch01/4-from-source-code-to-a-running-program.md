---
chapter: 1
lesson: 4
---

# From source code to a running program

## Source code and compilation

### A first look at source code

{{code 01/hello/src/main/scala/Hello.scala 1-9}}

Let’s make this concrete with a real program. This is source code: text written by a person, in a file called `Hello.scala`. Don’t worry about understanding every symbol; Chapter 2 goes through all of it slowly. Just look at the shape. Line 3, with `def main`, says: this is where the program starts. Lines 4 to 6 store three values, using the word `val`: `orders` is 3, `pricePerOrder` is 25, and `total` is one times the other. You can read it almost like English. And line 7, `println`, short for “print line”, writes a message to the screen, with the total inserted in it.

Choose “Run this program” below the code. Then change the price, and run it again.

On your own computer, you run a program with sbt, the standard build tool for Scala. The command is `sbt run`. sbt reads the project’s settings, compiles the source code, and runs the result. You will install it in Chapter 2.

### What the compiler produced

{{output 01-032}}

But what did compiling actually produce? Let’s look in the folder where sbt puts the compiler’s output. Two files, ending in `.class`. These are class files, and they are not machine code. They contain bytecode: instructions for a virtual machine, which we’ll meet in a moment.

### Bytes, not text

{{output 01-033}}

If we print the first bytes of a class file as numbers, in hexadecimal, a base 16 notation that programmers use for bytes, the file starts with `ca fe ba be`. Read it as “cafe babe”. Every Java class file in the world starts with those four bytes. It’s a signature, chosen by the Java designers as a joke in the nineties, and it tells the virtual machine: this really is a class file.

### The bytecode, made readable

{{output 01-034}}

A tool called `javap` translates bytecode back into readable instruction names. Here is the start of our main method, as the compiler wrote it. `iconst_3`: take the number 3. `istore_2`: store it. `bipush 25`: take 25, and store it too. Then load both, and `imul`: integer multiply. That’s our line `total = orders * pricePerOrder`.

It’s exactly the fetch, decode, execute picture from the first lesson on computers, one level up: simple instructions, one after another. You’ll never need to write bytecode. But knowing it’s there explains a lot about how Scala and Spark behave.

## The Java Virtual Machine

### Write once, run anywhere: the JVM

{{diagram 01-035}}

Here’s the big idea. The Scala compiler turns source code into bytecode, the class files from the last section. Bytecode isn’t for any particular processor. It’s for an imaginary, standard computer: the Java Virtual Machine, or JVM. A real JVM program exists for every common operating system and processor. Each one reads the same bytecode and runs it on its own hardware.

So the exact same class files run on a Linux server, a Mac, or a Windows laptop. Java’s slogan for this was: write once, run anywhere. For data engineering this matters a lot. You’ll develop on your own laptop, and run the very same compiled program on a cluster of Linux machines in Azure Databricks, without recompiling for each machine.

### Running the bytecode with plain Java

{{output 01-036}}

To prove it, here’s our compiled program run without sbt and without the Scala compiler: just the java command, the JVM itself, given the class files and Scala’s standard library, which is also bytecode in a JAR file. Same answer: 75. The JVM doesn’t care that the bytecode came from Scala rather than Java. That’s why Scala programs can use any Java library, and why Spark, written mostly in Scala, runs on the JVM.

### What the JVM does for you

| Job | What it means | Why a data engineer cares |
|---|---|---|
| Loads classes | reads bytecode from class files and JARs as needed | dependency conflicts show up here (Chapter 7) |
| Just-in-time compiles (JIT) | turns frequently run bytecode into fast machine code while the program runs | a job’s first seconds are slower: “Warm-up” |
| Manages memory (garbage collection) | frees memory the program no longer uses, automatically | Spark tuning: heap size, GC pauses (Chapter 22) |
| Checks safety | no reading outside your own memory; clear errors with stack traces | readable failures instead of silent corruption |

What else does the JVM do? It loads classes, from class files and from JAR files, which are zip archives of class files. When two libraries need different versions of the same class, this is where conflicts appear; Chapter 7 shows how to handle them. It compiles just in time. The JVM watches which parts of the program run most, and translates those into native machine code while the program runs. That’s why Java programs start a little slowly and then get fast. You’ll see this warm up effect in our Spark measurements later in this chapter.

It manages memory. Programs create objects constantly; the JVM’s garbage collector frees the ones no longer needed, automatically. In Spark tuning, the size of this memory, called the heap, and the pauses of the garbage collector, are things you’ll measure and adjust. And it checks safety: a JVM program can’t read memory that isn’t its own, and when something goes wrong you get a clear error with a stack trace, a list of exactly where the program was. Learning to read stack traces is in Chapter 2.

{{ask 01-038}}
