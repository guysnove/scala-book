---
chapter: 1
lesson: 5
---

# Meet Scala

## Scala in a few words

<div class="cards"><div><h4>Where it comes from</h4><p>Designed by Martin Odersky at EPFL in Switzerland; first released in 2004. The name means “scalable language”.</p></div><div><h4>What makes it different</h4><p>Object-oriented AND functional: you model things with classes, and transform data with functions like map and filter.</p></div><div><h4>Where it runs</h4><p>On the JVM: it uses any Java library, and Java code can call Scala.</p></div><div><h4>Why data engineers learn it</h4><p>Apache Spark is written mostly in Scala; Scala gives Spark’s full API, compile-time checks and JVM performance.</p></div></div>

So what is Scala? It was designed by Martin Odersky and his team at EPFL, a university in Switzerland, and first released in 2004. The name stands for scalable language: a language that grows with you, from a ten line script to a large system. What makes it different from many languages is that it combines two styles of programming. Object oriented programming, where you model the world as objects, like a Customer or a Transaction; that’s Chapter 4.

And functional programming, where you transform data by applying functions, like filter out the broken sales, then map each sale to its amount; that’s Chapter 5. Data processing fits the functional style beautifully. It runs on the JVM, so it can use the enormous world of Java libraries: database drivers, cloud storage clients, file formats. And the reason it’s in this book: Apache Spark itself is written mostly in Scala.

Writing Spark code in Scala gives you its complete interface, the compiler checking your code before it runs, and the speed of the JVM. Spark also supports Python, Java, SQL and R, and you’ll see SQL a lot. But the engine underneath is Scala, and understanding Scala helps you understand Spark.

## The same task, two styles (a preview)

<div class="pair" markdown="1"><div markdown="1">
**Step by step (imperative)**

```scala
var total = 0
for (sale <- sales) {
  if (sale.quantity > 0)
    total = total + sale.amount
}
```
</div><div markdown="1">
**Describe the result (functional)**

```scala
val total = sales
  .filter(sale => sale.quantity > 0)
  .map(sale => sale.amount)
  .sum
```
</div></div>

A small preview of the two styles, for the task: add up the amounts of the valid sales. The first version works step by step: start with a total of zero, go through the sales one at a time, and if the quantity is positive, add the amount. This is the imperative style: you tell the computer how. The second is the functional style: take the sales, keep those with a positive quantity, turn each into its amount, and sum them.

You describe what you want, as a chain of transformations. Spark code looks exactly like the second version, except that the sales can be spread across a hundred machines. That’s not a coincidence: Spark’s design borrows directly from functional programming. Both styles are valid Scala, and you’ll learn both.

## Scala 2 and Scala 3 — which one, and why

|  | Scala 2.13 | Scala 3 |
|---|---|---|
| Status | mature, still maintained | the newest major version |
| Used by Apache Spark 4 | yes: Spark 4 is built for Scala 2.13 | there is no Spark for Scala 3 |
| Azure Databricks Runtime 18 LTS | Scala 2.13.16 | not used |
| In this book | everything | Chapter 6 shows the main differences |

One practical question you’ll meet immediately: Scala 2 or Scala 3? Scala 3 is the newest major version, with a cleaner syntax in places. Scala 2.13 is mature, and still actively maintained. For a data engineer the decision is made by Spark. Spark 4 is built for Scala 2.13, there’s no Spark build for Scala 3, and Azure Databricks’ long term support runtime also uses Scala 2.13. Mixing them causes errors that are hard to understand. So this book uses Scala 2.13 everywhere, and Chapter 6 shows what’s different in Scala 3, so you can read it when you meet it.

## The versions this book uses — and how they were checked

| Component | Your computer | Azure Databricks (Runtime 18 LTS) |
|---|---|---|
| Java | OpenJDK 21 | Zulu 21 |
| Scala | 2.13.18 | 2.13.16 |
| Apache Spark | 4.2.1 | 4.1.0 |
| Delta Lake | 4.4.1 | 4.2.0 |
| sbt | 1.13.1 | (builds the JAR file you deploy) |

Here are the exact versions this book uses, checked against the official release notes in November 2026, and run on the computer used for this book. On your computer: Java 21, Scala 2.13.18, Spark 4.2.1, Delta Lake 4.4.1, and sbt 1.13.1. Why not Spark 4.3, the newest release? Because no Delta Lake release supports it yet, and Delta Lake is central to this book.

Using versions that weren’t built for each other is one of the most common causes of mysterious errors in data engineering. And on Azure Databricks we’ll target Runtime 18, the long-term support version, which ships Spark 4.1. Chapter 26 shows how to build for it. The full compatibility matrix is in the book repository.
