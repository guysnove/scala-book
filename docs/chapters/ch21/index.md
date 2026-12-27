---
chapter: 21
lesson: 0
---

# 21. Partitions, Shuffles and Skew

A job runs on a hundred cores. After one minute, 99 of them have nothing to do, and one works for another hour. Adding more machines doesn’t help. In this chapter you find out why this happens, and you make a slow pipeline almost three times faster, without changing its answer.
{ .lead }



## What you will be able to do

- Connect partitions, tasks and cores
- Tell which operations move data, and how much
- Choose between `repartition` and `coalesce`
- Recognize data skew, and repair it in four ways
- Explain why Spark writes to disk when memory is short
- Store files so that queries can skip most of them
- Find the slow stage in the Spark UI

{{lessons}}
