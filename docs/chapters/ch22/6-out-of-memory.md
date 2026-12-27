---
chapter: 22
lesson: 6
---

# Out of memory

## Out-of-memory troubleshooting

### Out of memory: where, and why?

| Where | Typical cause | What to do |
|---|---|---|
| driver | `collect()` of a large result; a huge broadcast | write it instead; `toLocalIterator` |
| driver | a plan that grows in a loop | `checkpoint` |
| executor | one huge partition | more partitions; repair the skew |
| executor | a broadcast or a cache that is too large | lower the limit; `unpersist` |
| executor | objects in UDFs, `collect_list` with a hot key | built-in functions |
| the container is killed | memory outside the heap | raise `memoryOverhead` |

On the driver: collecting a big result, or building a huge broadcast; and plans that grow without limit, which we just fixed with checkpoints. On executors: one huge partition, from skew or too few partitions; a broadcast or a cache that’s too big; objects held in UDFs, RDDs, or a `collect_list` on a hot key. And when the cluster manager kills a container for using more than it asked for, the problem is usually off-heap memory: raise the memory overhead. The first question is always: driver or executor? The error and the stack trace tell you.

### Run out of memory on purpose

{{code 22/catalyst/src/main/scala/opt/Oom.scala 7-33}}

To see a real out of memory error without endangering anything, Oom runs in a JVM with a one gigabyte heap, started by a small script with the same options sbt uses. Four modes. Collect: pull all 3 million rows, nine columns, into the driver. Iterator: `toLocalIterator`, which brings one partition at a time. And write, which keeps the data on the executors. And guard: the same collect, with `spark.driver.maxResultSize` set to 32 megabytes. The default is one gigabyte.

{{output 22-041}}

`collect` ends with `java.lang.OutOfMemoryError: Java heap space`. The driver tried to hold all 3 million rows at once, and the heap ran out. Here our program caught it; in practice, a driver that runs out of memory is often left in a broken state, and the job dies in confusing ways. In a trial run with a smaller heap, we saw exactly that: errors in unrelated threads, and a misleading exception about “unread block data”.

{{output 22-042}}

With the guard: the job was aborted cleanly, with a message that tells you exactly what happened: the serialized results of the first tasks, 55 megabytes, exceeded the maximum result size of 32. The driver stayed healthy. That’s what a guard rail is for: failing early, with a clear reason.

{{output 22-043}}

`toLocalIterator` streamed all 3 million rows through the same one gigabyte driver, one partition at a time, and totaled the amounts: about 3.06 billion. Only one partition is ever in the driver’s memory.

{{output 22-044}}

And writing, the right answer for big results, collected nothing: the executors wrote the files. If you need a result on the driver, make it small first: aggregate, filter, or limit.

## Spark UI diagnosis

### Look into the Spark UI

{{picture 22-045 | The Executors page. One executor, called driver, with 2 cores, 891 finished tasks, and a task time of 2.5 minutes, of which 10 seconds were garbage collection.}}

This is the Executors page of the Memory program: in local mode, one executor, the driver, with its storage memory, cores and tasks, and task time with GC time in brackets: two and a half minutes of task time, ten seconds of it in garbage collection, about 7%. Above 10%, the UI turns that cell red to warn you; this program, with its deliberately cached objects, came close.

{{picture 22-046 | The SQL tab, with 17 queries of the benchmark. The four slow runs took 39, 31, 20 and 28 seconds. The four fast ones took 8, 5, 3 and 4 seconds.}}

The benchmark application’s SQL tab: every query it ran, with duration and jobs. The inefficient runs stand out at a glance, and each row opens the query’s plan, annotated with real metrics per operator: rows, time, sizes. This is where you match the plan you read with explain to what actually happened.

### Six questions for a slow query

| Question | Where to look |
|---|---|
| Is this the plan that you expected? | `explain("formatted")`, the SQL tab |
| Are the estimates reasonable? | `explain("cost")`, `ANALYZE TABLE` |
| Which stage is slow? Is it skewed? | Stages: largest task and median (Chapter 21) |
| Does it write to disk, or collect garbage? | the spill columns; GC time |
| Is something calculated twice? | Jobs: the same stages twice |
| Is it your code? | UDFs, RDDs, `collect()`: Spark can’t look inside |

A checklist for a slow query. Is the plan what you expected: the joins, the exchanges, the pushed filters? Are the estimates sane, or does the table need analyzing? Which stage is slow, and is it skewed? Is it spilling, or spending its time in garbage collection? Is something computed twice? And, often the real answer: is it the code? UDFs, round trips through RDDs, and collects to the driver are invisible to Catalyst, so none of its optimizations can help. That’s where our project starts.
