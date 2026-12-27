---
chapter: 22
lesson: 0
---

# 22. Query Plans and Performance

You write a query in three lines. Before it runs, Spark rewrites it four times, and the result is often much faster than what you wrote. But some lines of code make Spark blind. In this chapter you learn to read Spark’s plan, to help it, and to measure whether your change was really an improvement.
{ .lead }



## What you will be able to do

- Name the four plans, and read a physical plan from the bottom up
- Explain pushdown, pruning and folding
- Understand where Spark’s estimates come from, and when they are wrong
- Choose a join strategy, and see how AQE corrects it
- Calculate the memory of an executor, and use a cache well
- Find the cause of an out-of-memory error
- Benchmark a change, and prove that the answer is the same

{{lessons}}
