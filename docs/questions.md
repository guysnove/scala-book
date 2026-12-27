---
title: Common questions
hide: [navigation]
---

# Common questions

Short answers to the questions that beginners ask most. Many answers name the lesson that explains more. You can also search the whole book at the top of the page.
{ .lead }

## Before you start

### Do I need to know anything first?

No. Chapter 1 begins with a small shop chain and the question “what is a computer?”. You only need to use a web browser and open files. If you already program in another language, start with [chapter 2](chapters/ch02/index.md) and read quickly until chapter 4.

### Do I have to install something?

Not at the beginning. The Scala programs of the first chapters, the SQL and small Spark programs run inside this book. For your own projects you need Java, sbt and an editor. [Installing the tools](chapters/ch02/1-installing-the-tools.md) shows every step.

### Is it free?

Yes. The book is free, and so are the tools in it: Java, Scala, sbt, Spark, Delta Lake, Kafka and Visual Studio Code. Only the cloud chapters at the end can cost money, and they say so.

### Do I need the cloud?

Only for chapters 26 to 30, and you can also just read them. All other chapters run on one computer. If you want to try the cloud, read [The cloud, and its costs](chapters/ch26/1-the-cloud-and-its-costs.md) before you create anything.

### How strong must my computer be?

For chapters 1 to 7, any computer that is not too old is enough. Spark is more comfortable with 16 GB of memory. With 8 GB, close your other programs and use smaller data.

### Can I read it on a phone or tablet?

Reading, questions and small experiments work on a phone. Writing programs is much easier with a real keyboard.

### Must I read everything in order?

It is the safest way, because each chapter uses the earlier ones. If you want one subject only, open the [learning graph](learning-graph.md) and choose it. You then see what to learn first.

### Is my progress saved?

Yes, but only in this browser. If you clear the browser’s data, or use another computer, you start with empty ticks.

## Running programs on the page

### Where do my programs run?

The page sends a Scala or Spark program to Scastie, a free service of the Scala Center, the foundation that looks after Scala. So you need an internet connection, and you should not write passwords or private data into a program. SQL runs in your own browser and is not sent anywhere.

### Why does Spark take 20 seconds to start?

Spark is a large program, and it must be loaded and prepared first. Your second run is much faster. On your own computer it is the same: the first job of a new session is always the slowest. [Performance and capacity](chapters/ch29/7-performance-and-capacity.md) measures this.

### Which Spark programs don’t run on the page?

Programs that need more than 30 seconds, more than 1 GB of memory, files, Delta Lake or Kafka. Their real output is shown in the lesson, and you can run the code on your own computer.

### It says that the service did not answer. What now?

Wait a minute and try again. The service is free and sometimes busy. You can also copy the program and run it at [scastie.scala-lang.org](https://scastie.scala-lang.org).

## The words

### What is the difference between Java, the JVM and Scala?

**Java** and **Scala** are two languages. Both are compiled for the **JVM**, the program that runs them. So a Scala program can use Java libraries. Read [From source code to a running program](chapters/ch01/4-from-source-code-to-a-running-program.md).

### Should I learn Scala 2 or Scala 3?

This book uses Scala 2.13, because Spark needs it. Almost everything is the same in Scala 3. [Scala 2 and Scala 3](chapters/ch06/6-scala-2-and-scala-3.md) shows the differences.

### Can’t I use Spark with Python?

Yes, many people do, and the ideas are the same. In Scala, the compiler finds many mistakes before the job starts, and your own functions run without a second language in between.

### What is the difference between Spark and a database?

A database stores data and answers questions about it. Spark stores nothing itself. It reads data from files or databases, calculates on many computers, and writes the result somewhere.

### RDD, DataFrame or Dataset: which one should I use?

Start with the DataFrame. Use a Dataset when you want your own Scala types and more help from the compiler. Use an RDD only when nothing else fits. [One calculation, five ways](chapters/ch10/6-one-calculation-five-ways.md) compares them.

### What is the difference between a data lake, a warehouse and a lakehouse?

A **lake** is a cheap store for files. A **warehouse** is a database for reports. A **lakehouse** keeps the files, but adds the safety of a database. Read [Lakes, warehouses and the Delta log](chapters/ch13/4-lakes-warehouses-and-the-delta-log.md).

## When something does not work

### “not found: value” or “not found: type”

Scala does not know this name. Look at the spelling and the capital letters. Was the name made in a lower line, or inside other curly brackets? For Spark functions such as `sum` or `col`, check the import `org.apache.spark.sql.functions._`.

### “type mismatch”

You gave one type, and another one is needed. The message shows both: “found” is yours, “required” is what Scala wants. Read [Reading error messages](chapters/ch02/8-reading-error-messages.md).

### “value toDF is not a member of Seq”

The line `import spark.implicits._` is missing. It must stand after the line that makes `spark`.

### “object spark is not a member of package org.apache”

The project does not know Spark yet. Add it to `libraryDependencies` in `build.sbt`, save the file, and load the build again.

### “cannot access class sun.nio.ch.DirectBuffer” or “Unable to make … accessible”

New Java versions protect their inner parts, and Spark needs some of them. The `build.sbt` files in this book contain the options with `--add-opens`. Copy them into your project.

### “UNRESOLVED_COLUMN” or “cannot resolve column”

There is no column with this name. Print the real names with `df.printSchema()`. A space at the end of a name in a CSV file is a common reason.

### My numbers are null after reading a file

The text did not fit the type of the column, so Spark wrote null. Read the file with every column as text, and look at the original values. [Our sources, and reading CSV](chapters/ch11/1-our-sources-and-reading-csv.md) shows the modes.

### “OutOfMemoryError”

Something is too large for the memory of one program. The most common reason is `collect()` on a large table. Use `show()` or `take(20)`, or write the result to files. [Out of memory](chapters/ch22/6-out-of-memory.md) looks at the other reasons.

### One task takes much longer than all others

One partition is probably much larger than the rest. This is called skew. Read [Data skew](chapters/ch21/4-data-skew.md).

### My join has more rows than before

A key appears several times on the other side. Count it: `other.groupBy("key").count().filter("count > 1").show()`. Read [Joins](chapters/ch12/4-joins.md).

## After the book

### What should I build?

Take data that interests you, and build one small pipeline: read, check, clean, store, report. Run it every day for a week. You will meet most problems of this book, and you will know what to do. The [four projects](projects.md) can be your model.

### Is this enough for a job?

It is a good base, and the projects are something you can show. A company will also want to see how you work with others, so practice Git and reviews, and explain your decisions in writing.

### I found a mistake. Where can I report it?

Open an issue at [the book’s repository](https://github.com/guysnove/scala-book/issues). Please name the chapter and the lesson.
