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

- **Run the Scala programs on the page.** Look for “Run this program” below the code. You can change the program and answer the questions it asks. You do not need to install anything for this.
- **Try each exercise first.** Many exercises check your program and tell you what is still wrong. The answers stay closed until you open them.
- **Play with the experiments.** They show what you cannot see in code, such as how Spark moves data between computers.
- **Choose your own path.** The [learning graph](learning-graph.md) shows what to learn before each idea.
- **Stuck?** Look at the [common questions](questions.md), such as “What does this error mean?”
- **Take the quiz** at the end of each chapter. [Your review](review.md) then shows which questions to repeat.

Small Spark programs run on the page too. The first start takes 20 to 30 seconds, because Spark is large. The big Spark programs need your own computer. For those, the lessons show the real results.

## Chapters { #chapters }

{{contents}}

Your progress is saved only in this browser.
{ .small }
