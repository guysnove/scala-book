---
chapter: 8
lesson: 3
---

# The network, and surviving failures

## The shuffle

{{sim shuffle}}

Some operations can’t stay local. To total by category, everything that belongs to RENT, from every partition, must come together in one place. So each partition sends its part to the right destination. For a sum, that part is small: each partition first adds up its own RENT rows, and sends only the result. For other questions, such as a median or a sorted list, all the rows themselves must travel. This is called a shuffle. A shuffle means writing to disk, sending over the network, and converting objects to bytes and back. It’s usually the most expensive part of a Spark job, and much of performance tuning, later in the book, is about avoiding or shrinking shuffles.

## How slow is the network, really?

| What | About how long | Compared with memory |
|---|---|---|
| read 1 MB from memory | 0.01 to 0.1 ms | 1× |
| read 1 MB from an SSD | 0.2 to 1 ms | about 10× |
| send 1 MB across the network of a data center | 1 to 10 ms | about 100× |
| read 1 MB from a spinning disk | 2 to 20 ms | about 100 to 1,000× |
| one round trip between continents | 100 to 150 ms | per message, before any data |

Some orders of magnitude, approximate, because hardware varies, but the ratios hold. Reading a megabyte from memory takes a hundredth of a millisecond or so. From a solid state disk, roughly ten times longer. Sending a megabyte across a data center network, around a hundred times longer than memory; from a spinning disk, more again. And a single round trip between continents costs over a hundred milliseconds before any data moves. That’s why distributed systems avoid moving data, batch their messages, and keep compute next to storage.

## The recipe is the backup

{{diagram 08-021}}

Fault tolerance. With hundreds of machines, failures are normal, so recovery must be automatic. Spark remembers the lineage of every dataset: the recipe of steps that produced each partition. If an executor dies and the result of partition 2 is lost, Spark doesn’t restart the whole job. It reruns only the steps needed for partition 2, on another executor. This works because the input is immutable and the functions are pure, the Part 1 ideas: running them again gives exactly the same answer.

## Break a task on purpose

{{code 08/spark-fundamentals/src/main/scala/fundamentals/FaultTolerance.scala 1-27}}

`local[2, 3]` means two task slots, and up to three attempts for each task. On a real cluster, the default is four attempts. Inside the task for partition 2, on its first attempt only, we throw an exception, as if the machine had failed. And we print the total, which should be the sum of 1 to 1,000.

{{output 08-023}}

Partitions 0, 1 and 3 finish. Partition 2 fails on attempt 0, and Spark logs the exception. Then Spark runs it again: partition 2 is done on attempt 1. And the total is 500,500, exactly right. The program did nothing to recover. Spark did it, from the lineage.

## What can fail, and what happens

| What fails | What Spark does | The job |
|---|---|---|
| one task (bad luck, a flaky disk) | runs it again, up to `spark.task.maxFailures` times (default 4) | goes on |
| an executor, or its machine | runs its tasks elsewhere, and rebuilds lost shuffle files | goes on, a little slower |
| a slow machine (a straggler) | can start a second copy of the task (speculative execution) | goes on |
| the same task, every time (a bug, bad data) | gives up after the last attempt | fails: fix the code or the data |
| the driver | nothing: the application ends | start it again; a scheduler can do this |

What can fail, and what happens. A single task failure: retried, up to four attempts by default on a cluster. An executor or its whole machine dying: its tasks run elsewhere, and any lost shuffle output is recomputed from lineage. A slow machine: optionally, a backup copy of its task. But a task that fails every time, because of a bug or bad data, makes the job fail after the maximum attempts: retrying can’t fix a bug. And if the driver dies, the application ends; a scheduler, which you’ll meet in Part 5, can restart it.
