---
title: About
hide: [navigation, toc]
---

# About this book

This book belongs to the course *Complete Scala, Apache Spark, and Enterprise Data Engineering* by [Guysnove](https://github.com/guysnove). The text comes from the course’s lessons, edited for reading. Some programs were corrected for the book, so they can differ from what the video lessons show. Claude, an AI assistant made by Anthropic, helped to turn it into a book. The book is free.

## What is real

- The code boxes show the course’s own files. You can find all of them in the [code folder](https://github.com/guysnove/scala-book/tree/main/code).
- The results come from real runs. Times such as “5.9 s” were measured on a small computer with two processor cores, so yours will be different.
- The cloud chapters were run on a real Azure Databricks workspace. Account names and ids are left out.
- In December 2026, a careful review found mistakes in some programs, and they were repaired. The repaired programs were run again on one computer, or tested there with small cases. They were not run again in Azure or on GitHub. Lessons with older output say so.
- The case studies are real events. Each chapter lists its sources on the page “Quiz and summary”.

## What is invented

All shops, banks, members, claims and payments are made up. The book contains no data of real people.

## What runs here, and what does not

Programs that use only Scala run on the page. Your browser sends the program to [Scastie](https://scastie.scala-lang.org), the free Scala playground of the Scala Center, which compiles and runs it and sends the result back. So do not put anything private into a program here. A program is stopped after about 30 seconds.

SQL questions run in a small database inside this page. Small Spark programs run on the page too, on the same free server as the Scala programs, with Spark 4.2.1. That server gives a program 30 seconds and 1 GB of memory, so the large programs of this book, and everything with Delta Lake, Kafka, Airflow or Databricks, need your own computer or a cloud account. For those, the lessons show what they really printed, and you can copy the code.

## Versions

| Part | Version |
|---|---|
| Java | 21 |
| Scala | 2.13.18 |
| sbt | 1.13.1 |
| Apache Spark | 4.2.1 on your computer, 4.1.0 on Databricks Runtime 18 LTS |
| Delta Lake | 4.4.1 |
| Apache Kafka | 4.4.0 |
| Apache Airflow | 3.3.2 |

## Thanks to Dan McCreary

The [learning graph](learning-graph.md) follows the method and the file format of [Dan McCreary](https://github.com/dmccreary), from [Building Intelligent Textbooks With AI](https://dmccreary.github.io/intelligent-textbooks/), [Learning Graphs](https://github.com/dmccreary/learning-graphs) and his [Agent Skills for Intelligent Textbooks](https://github.com/dmccreary/ibook-skills). His [MicroSims](https://github.com/dmccreary/microsims) gave the idea to start each experiment with a goal and with steps to try. Two experiments, about Kafka partitions and about messages that arrive twice, are new versions of ideas from his collection; they say so. The code was written for this book.

His work has the license [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). The learning graph and those two experiments have the same license.

## Your data

Your progress and your quiz answers are saved only in your browser. The book has no accounts and no tracking of its own. Only the programs that you run are sent to Scastie.

## Found a mistake?

Please [open an issue on GitHub](https://github.com/guysnove/scala-book/issues) and say which lesson it is in. Thank you.
