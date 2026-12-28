---
title: Home
hide: [navigation, toc]
---

<div class="hero" markdown="1">

# Learn Scala and Spark, from the first line to a data platform

This free book starts from zero. This is a real Scala program: change a sale, then run it.
{ .lead }

<pre id="first-program">
object Hello {
  case class Sale(store: String, amount: BigDecimal)

  def main(args: Array[String]): Unit = {
    val sales = List(
      Sale("Leeds", 12.50), Sale("Bath", 8.00),
      Sale("Leeds", 4.25), Sale("Camden", 19.95)
    )

    val byStore = sales.groupMapReduce(_.store)(_.amount)(_ + _)

    for ((store, total) &lt;- byStore.toList.sortBy(-_._2))
      println(f"$store%-8s £$total%6.2f")
  }
}
</pre>

<a class="btn" id="start" href="chapters/ch01/">Start with chapter 1</a>

</div>

## How to use this book { #how }

- **Run the Scala programs on the page.** Look for “Run this program” below the code. You can change the program and answer the questions it asks. You do not need to install anything for this. The page sends your program to [Scastie](https://scastie.scala-lang.org), a free public service, so never put real or private data into it.
- **Try each exercise first.** Many exercises check your program and tell you what is still wrong. The answers stay closed until you open them.
- **Play with the experiments.** They show what you cannot see in code, such as how Spark moves data between computers.
- **Choose your own path.** The [learning graph](learning-graph.md) shows what to learn before each idea.
- **Stuck?** Look at the [common questions](questions.md), such as “What does this error mean?”
- **Take the quiz** at the end of each chapter. [Your review](review.md) then shows which questions to repeat.

Small Spark programs run on the page too. The first start takes 20 to 30 seconds, because Spark is large. The big Spark programs need your own computer. For those, the lessons show the real results.

## Your first hour { #first }

You don’t need to read all of chapter 1 on your first day. Try this:

1. **Guess, then run.** Look at the program above. Which store sold the most? Run it. Then change one sale so that another store wins.
2. Read [One week at a small shop chain](chapters/ch01/1-one-week-at-a-small-shop-chain.md): the question that this book answers.
3. Read [What programming means](chapters/ch01/3-what-programming-means.md).
4. Read [Meet Scala](chapters/ch01/5-meet-scala.md), and write your first lines.
5. **Stop, and think:** the program gives a total. What could be wrong with the sales, so that the total looks fine and is still not true?

The last question is what the rest of the book is about. Come back to the other lessons of chapter 1 when you have [installed the tools](chapters/ch02/1-installing-the-tools.md) in chapter 2.

## Chapters { #chapters }

{{contents}}

Your progress is saved only in this browser.
{ .small }
