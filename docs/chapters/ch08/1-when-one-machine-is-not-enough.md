---
chapter: 8
lesson: 1
---

# When one machine is not enough

## Limits of a single machine

### Four limits

| What one machine has | How much |
|---|---|
| processor cores | a few; a few dozen in a large server |
| memory | 8 GB in a small laptop, perhaps 500 GB in a big server |
| disk | reads about 200 to 2,000 MB each second |
| network card | the only way to everything else |
| spare machines | none: if it fails, everything stops |

Start with one machine. It has a CPU with a few cores, or a few dozen on a large server. Memory: 8 gigabytes on a small laptop, maybe 500 on a big server. Disks, which read at a few hundred megabytes, or a couple of gigabytes, per second. And a network card connecting it to everything else.

Now do some arithmetic. Reading one terabyte from a disk at 500 megabytes per second takes about 33 minutes, just to read it once, before any processing. A hundred terabytes: over two days. Data larger than memory has to be processed in pieces. And if the one machine fails halfway, everything stops. These four limits, speed, memory, compute and failure, are why distributed computing exists.

### Run out of memory

{{output 08-003}}

Here is the first limit, for real. The test data is 6 million invented transactions, about 260 megabytes of CSV. This plain Scala program reads every line into a `List`, then groups and sums, as you did in Part 1. It may use 1.5 GB of memory. It loaded the 6 million lines, and then it ran out: `OutOfMemoryError: Java heap space`. Text takes far more room as Java objects in memory than it does on disk.

### Read line by line instead

{{code 08/spark-fundamentals/src/main/scala/fundamentals/SingleMachine.scala 1-29}}

The program has two modes. `load-all` reads everything first, then groups: simple, and limited by memory. `stream` reads one line at a time, keeping only a running total per category in a small Map: memory stays tiny. That’s the classic single machine fix.

{{output 08-005}}

And streaming works: totals per category, in a few seconds, on one thread. For a quarter of a gigabyte, this is perfectly good. Remember this time: you will compare it with Spark. But the program uses one core, one disk, and one machine; double the data and it takes double the time, and there’s no way to use a second machine. That’s the wall that distributed computing breaks through.

## Big data and distributed systems

### What makes data “big”?

|  | Meaning | Example |
|---|---|---|
| Volume | too much for one machine to store, or to process in time | years of card transactions; billions of claim lines |
| Velocity | arrives too fast to handle one by one | payments, every second |
| Variety | many formats and sources | CSV, JSON, EDI, database tables, logs |
| Veracity | the quality varies, and must be checked | duplicates, wrong dates, missing fields |
| Value | only worth it if it helps to decide something | finding fraud, measuring risk, reporting |

Big data is usually described with five Vs. Volume: too much to store or process on one machine in the time available. Velocity: it arrives too fast to handle one record at a time. Variety: many formats and sources. Veracity: quality varies, so it must be validated, exactly as our parsers did. And value: it’s only worth the cost if it informs real decisions. A useful rule: data is big when the single machine approach stops working.

### What changes with many computers

A distributed system is many computers working on one problem, communicating over a network. Each holds part of the data and does part of the work. Three things become different from a single machine. The network is slow and unreliable compared with memory. Partial failure is normal: with a thousand machines, some are always failing, while the rest continue. And there’s no shared memory: machines coordinate by sending messages. Frameworks like Spark hide most of this from you. But to write fast, reliable jobs, you need to understand what they’re hiding, and that’s the rest of this chapter.
