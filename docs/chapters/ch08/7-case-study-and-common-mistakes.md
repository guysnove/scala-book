---
chapter: 8
lesson: 7
---

# Case study and common mistakes

## Case study

### MapReduce at Google, 2004

This case study is a success story, and the origin of everything in this part of the book: Google’s paper “MapReduce: Simplified Data Processing on Large Clusters”, published in 2004 by Jeffrey Dean and Sanjay Ghemawat. Google needed to process the whole web, many terabytes, every day, on thousands of ordinary, cheap machines, where something was always failing. The paper’s insight: give programmers a simple model, map and reduce, and let the framework handle partitioning, scheduling, the network, and failures. The paper is free to read online, and very readable.

### What the paper reported

| What was measured | Result |
|---|---|
| the test cluster | about 1,800 machines with 4 GB of memory each |
| sorting about 1 TB (10¹⁰ records of 100 bytes) | 891 seconds, including the start |
| 200 of 1,746 worker processes stopped during the sort | 933 seconds, about 5% slower |
| without second copies of slow tasks | 1,283 seconds, 44% slower |
| used inside Google in August 2004 | 29,423 jobs in one month |

The numbers. A test cluster of about 1800 ordinary machines, each with 4 gigabytes of memory. Sorting about a terabyte took 891 seconds, under 15 minutes. Then they deliberately killed 200 of the 1,746 worker processes in the middle of the sort. The job still finished, in 933 seconds: only about 5% slower.

Failed tasks were simply rerun elsewhere, exactly as in our test. Another finding: a few slow machines, called stragglers, held everyone up, so the framework launched backup copies of the last remaining tasks. Without them, the sort was 44% slower. Spark has the same feature, called speculative execution. And within months, Google ran tens of thousands of such jobs a month.

### What Spark inherited

| From the paper | In Spark | In this chapter |
|---|---|---|
| failures are normal | tasks run again, from the lineage | the task that failed on purpose |
| send the program to the data | the scheduler prefers local tasks | “Locality level” in the Spark UI |
| a simple model, a smart framework | DataFrames and an optimizer | `groupBy` and `sum`, without threads |
| stragglers slow everyone down | speculative execution | more in Chapters 9 and 16 |

The lessons Spark inherited. Failures are normal at scale, so recovery is automatic. Move the computation to the data. Give developers a simple model and make the framework smart. And handle slow machines, not just dead ones. Every one of these is visible in this chapter’s demos, and you’ll go deeper in Chapter 9.

## Common mistakes and troubleshooting

### Common mistakes

| Mistake | What you see | What to do |
|---|---|---|
| Spark for small data | slower than plain Scala | use Spark when one machine isn’t enough |
| `collect()` on a huge result | `OutOfMemoryError` in the driver | write results to files; collect only small ones |
| no `spark.stop()` | memory and the port of the UI stay in use | stop at the end, or use `try`/`finally` |
| waiting for a transformation to do something | nothing happens before an action | remember: transformations are lazy |
| one huge partition, or thousands of tiny ones | idle cores, or much time spent on scheduling | aim for about 128 MB; look at the UI |
| Java 17 or newer without `--add-opens` | an `IllegalAccessError` at the start | the `javaOptions` in `build.sbt` |

The common mistakes. Using Spark for small data, and wondering why it’s slower. Calling collect on a huge result, which brings everything to the driver and runs it out of memory. Forgetting spark.stop. Expecting transformations to run immediately: they’re lazy until an action. Badly sized partitions. And on Java 17 or later, forgetting the add opens options, which makes Spark fail at start up.

### What the messages mean

| You see | Meaning | What to do |
|---|---|---|
| `Your hostname … resolves to a loopback address` | harmless on your own computer | set `SPARK_LOCAL_IP` to silence it |
| `Unable to load native-hadoop library` | harmless: Java versions are used | ignore it |
| `Service 'SparkUI' could not bind on port 4040. Attempting port 4041.` | another Spark application is running | fine, or stop the other one |
| `OutOfMemoryError: Java heap space` | too much data in one Java process | more partitions, less `collect`, more memory |
| `Job aborted due to stage failure` | a task failed too many times | read the first exception in the log |

And troubleshooting the messages you’ll see. The loopback host name warning and the native Hadoop library warning are harmless in local mode. Port 4040 in use means another Spark application is running; Spark moves to 4041. Java heap space: too much data in one JVM. And job aborted due to stage failure: a task failed more times than allowed. Scroll up to the first exception: that’s the real cause.
