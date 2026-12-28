---
chapter: 9
lesson: 6
---

# Project: the revenue report

## Practical project: the revenue report

### A monthly revenue report

{{code 09/spark-internals/src/main/scala/internals/Pipeline.scala 7-37}}

The project is a monthly revenue report for each region. First, two listeners, `Trace` and `StageReport`, are added to the `SparkContext`. Two inputs, both with explicit schemas: 3 million sales lines, and the small stores table, 40 rows. Then the transformations. Filter out the returns, calculate revenue, and a month column, as text like 2026-03. All three are narrow: they’ll be pipelined inside the first stage. Join the stores, to find each sale’s region. A join is normally wide: both sides are shuffled by the store key.

Unless one side is small enough to broadcast. Keep that in mind. Group by region and month, and sum the revenue and count the lines: wide, a shuffle by region and month. Order by region and month: also wide. Sorting across partitions needs a range shuffle: each partition gets a range of keys, so the partitions are sorted relative to each other. And the actions. Write the report as Parquet, with a job description so we can find it in the UI. Read it back and show six rows. Then print the stage metrics our listener collected.

### Run 1: the plan as it was made

{{output 09-050}}

The first run is the classic way, with adaptive query execution switched off, using `--conf`. This shows Spark’s plan exactly as it was made before running. Read the trace. Executors 0 and 1 are added. Job 0: one task. That’s Spark reading the small stores table, to broadcast it. The next pages explain why. Job 1: stage 1, with two tasks, reads the sales and does all the narrow work.

Then stage 2, with 200 tasks. Why 200? It’s the default number of partitions after a DataFrame shuffle: the setting `spark.sql.shuffle.partitions`. 200 partitions, for a result of only 44 rows: four regions times 11 months. Job 2 is the sort. Stage 4 has another 200 tasks, and stage 5 has 44: one for each group that actually has data, and each writes its own tiny file. Then two small jobs for show. About 53 seconds in total.

{{output 09-051}}

And our stage report agrees. Stage 1 read the 112 megabytes, with over a second of garbage collection, and wrote only 7.7 kilobytes of shuffle data, thanks to partial aggregation. Every later stage moves only a few kilobytes. On this data, the 400 little tasks cost more than the work they did.

### Run 2: Spark changes the plan as it goes

{{output 09-055}}

The second run uses the default settings, with adaptive query execution on. The trace shows more jobs, seven, but look at the tasks. Stage 1, still two tasks reading the sales. And then every later stage has one task.

{{output 09-056}}

That’s adaptive query execution. After each shuffle, Spark looks at the real size of the data, 7.7 kilobytes, and coalesces the 200 planned partitions into one. Instead of 400 tiny tasks, a handful. The whole application took about 36 seconds instead of 53, and it wrote one file instead of 44. Same answer. This is why Spark 4 runs queries in several small jobs: one per stage, so it can re-plan between them.

### What changed

| Without adaptive execution | With adaptive execution |
|---|---|
| 200 partitions after a shuffle, chosen before the run | 1 partition, chosen from the real size |
| 200 + 200 + 44 tasks after the first stage | 1 + 1 + 1 tasks |
| 44 files with one row each | 1 file |
| about 53 seconds | about 36 seconds |

Side by side. Without adaptive execution, Spark had to guess the number of partitions before seeing any data, and used the default of 200, which was absurd for 44 rows. With it, Spark measured each shuffle and chose the number of partitions from the real sizes. It can also switch a join to a broadcast join, and split skewed partitions, at run time. It’s on by default since Spark 3.2. Leave it on, but know that it’s why you see many small jobs in the UI.

### Without the broadcast

{{output 09-062}}

What if Spark doesn’t broadcast the small table? You can switch it off by setting `spark.sql.autoBroadcastJoinThreshold` to -1. Now Spark must join the classic way. Look at the stage report. The stage that reads the sales now writes 33 megabytes of shuffle data, instead of 7.7 kilobytes. Every sales row, with its columns, crossed the shuffle, so it could meet its store.

And the stage that reads the shuffle had to read all 33 megabytes back. On a real cluster that’s network traffic, and with 3 billion rows instead of 3 million, it’s 33 gigabytes. The broadcast join avoided all of it, by moving 40 rows instead.

{{picture 09-063 | The plan without broadcast. Both the sales and the stores go through Exchange, AQEShuffleRead and Sort, and meet in a SortMergeJoin.}}

The plan confirms it. Both sides, sales and stores, go through an Exchange and a Sort, and meet in a `SortMergeJoin`. Two shuffles and two sorts, just to join 40 stores. That’s the cost the broadcast saved. Spark broadcasts automatically when it knows one side is under 10 megabytes; you can also ask for it explicitly with the broadcast function.

## Reading execution metrics

### A listener that tells the story

{{code 09/spark-internals/src/main/scala/internals/Listeners.scala 1-31}}

A `SparkListener` is a class with a method for each kind of event: here, the time since the application started. When a job starts: its id, and the stages it contains. When a task ends with anything other than success: which partition, which executor, and why. And when executors are added or removed. Spark calls these methods from its own event thread in the driver, so a listener must be quick, and must never block.

### A listener that measures

{{code 09/spark-internals/src/main/scala/internals/Listeners.scala 36-49}}

The second listener collects metrics. When a stage completes, its stage info carries the summed metrics of all its tasks: how long the stage took, bytes read from input, shuffle bytes written and read, bytes spilled (the same data has two sizes, a large one in memory and a small one on disk, so we show both and never add them), and time spent in garbage collection. The same numbers the Spark UI shows, now available in your own code, to log, to test, or to alert on.

### Which number tells you what?

| Number | Look for | It usually means |
|---|---|---|
| duration: min, median, max | max much larger than the median | skew, or a slow machine |
| scheduler delay | large | too few slots, a busy driver, tiny tasks |
| task deserialization time | large | too much code or data packed into functions |
| GC time | more than 10% of the task time | too little memory in the executor |
| shuffle write and read | large, compared with the input | rethink `groupByKey` and joins |
| spill (memory, disk) | any | partitions too big for the memory: use more |
| locality level | ANY, RACK_LOCAL | the data is far from the executors |
| failed tasks, dead executors | any | bugs, not enough memory, lost machines |

These are the numbers you’ll read most. Compare the maximum task duration with the median: a big gap means skew or a straggler. Scheduler delay: not enough slots, or tasks too tiny. Task deserialization: too much captured inside your functions. Garbage collection over about 10% of task time: memory pressure. Shuffle bytes large compared with the input: a wide operation to rethink.

Any spill: partitions too big for memory. Poor locality: data far from the executors. And failed tasks or dead executors, always worth a look. You can read every one of these in the Spark UI, in the `HistoryServer` after the fact, and in your own code with a listener, like our `StageReport`.

## Analyzing the execution

### Look at finished applications

{{picture 09-052 | The page of the History Server, with a list of 28 finished applications: their names, start and end times, and how long each took.}}

Because event logging is on, every application that ran for this chapter is listed in the `HistoryServer`, on port 18080: names, start and end times, durations. Click an application, and you get its full Spark UI, rebuilt from the event log, even though the application finished long ago.

{{picture 09-053 | The jobs of run 1. There are five. Job 1 has 202 tasks and took 25 seconds. Job 2 has 244 tasks, with one stage skipped, and took 13 seconds.}}

Run 1’s jobs. Five jobs. Job 1: two stages and 202 tasks. Job 2: 244 tasks, with one stage and two tasks skipped. Each job shows its description, write the report or show the first rows, which we set in our code, and the line of code that started it.

{{picture 09-054 | The details of job 2. Three stages are drawn as boxes: stage 3 is gray, because it was skipped; stage 4 goes from Exchange to Exchange; stage 5 goes from Exchange to WriteFiles.}}

Open job 2, and expand DAG visualization. Three stages, each a pink box. Stage 3 is gray: skipped. It’s the scan and partial aggregation, whose shuffle output job 1 had already written. Spark found those shuffle files still on the executors, and reused them, instead of reading the CSV again. Stage 4 starts with an Exchange, the shuffle read, runs the final aggregation, and ends with another Exchange, the range shuffle for sorting. Stage 5 reads that, and ends with Write Files. Every stage boundary in the picture is an Exchange: a shuffle. Below, the completed stages: 200 tasks and 44 tasks.

### Where does the time go?

{{picture 09-058 | The seven jobs of run 2. Job 1 took 18 seconds with 2 tasks. All others took between half a second and 3 seconds, with one task each.}}

Run 2 has seven jobs. Job 1 is the big one: two tasks, 18 seconds. Every other job takes about a second, with earlier stages skipped, because their shuffle output is reused. Most of the application’s time is in that one stage, so that’s where we look next.

{{picture 09-059 | The details of stage 1. Total time across all tasks 29 seconds, input 111.9 MiB with 2,940,000 records, shuffle write 7.7 KiB with 88 records. Both tasks took 15 seconds and read 56 MiB each.}}

The page of stage 1 shows a duration of 18 seconds, but total time across all tasks, 29 seconds: the two tasks ran in parallel. Locality: process local for both. Input: 112 megabytes, 2.94 million records, after the returns were filtered out during the scan. Shuffle write: 7.7 kilobytes, 88 records. Summary metrics show the distribution across tasks: minimum, quartiles, median, maximum. Here both tasks are identical: 15 seconds, about one second of garbage collection, 56 megabytes and 1.47 million records each, and 44 shuffle records each: one partial total for every region and month.

When minimum and maximum are far apart, you have skew; one of the exercises is about exactly that. And the task table: task 1 on executor 0, task 2 on executor 1, both launched at the same second, both succeeded on attempt 0.

### What a task does with its time

{{picture 09-060 | The event timeline of stage 1, with one bar for each of the two tasks. Each starts with a short red part, for loading the code, and is then almost completely green, for computing.}}

Expand Event Timeline on the stage page, and each task becomes a bar, colored by where its time went. The small blue piece is scheduler delay. The red part is task deserialization: the executor loading our code and setting up, which is large here because these executors had just started. Green is executor computing time: the real work.

And at the very end, a sliver of yellow: writing the shuffle output. When a stage is slow, this picture tells you why. Long red bars: too much code or data shipped with each task. Long yellow or orange: shuffle. Long scheduler delay: not enough free slots, or a busy driver. Green bars of very different lengths: skew.

### The plan, with real numbers

{{picture 09-061 | The plan of the query in three columns. The sales (2,940,000 rows) and the stores (40 rows, through BroadcastExchange) meet in a BroadcastHashJoin. HashAggregate gives 88 rows. After Exchange and AQEShuffleRead, a second HashAggregate gives 44 rows, which are sorted and written.}}

The SQL tab draws the plan of the query, with the numbers measured while it ran. The tall picture is split into three columns here. It starts with the scan of the sales, 2.94 million rows, with a filter and a project. Next to it are the stores: 40 rows, sent through a Broadcast Exchange. `BroadcastHashJoin`: Spark saw that the stores table was tiny, so it sent a full copy of it to every executor, and joined the sales to it locally.

The sales didn’t move at all. Then a partial `HashAggregate` inside the same stage, producing 88 rows. Then Exchange, the shuffle, an AQE Shuffle Read, which is the coalesced read, and the final `HashAggregate`: 44 rows. Another Exchange for the sort, Sort, Write Files, and the command that inserts the files: 44 rows written. The numbers in brackets are code generation stages, with their time: 26 and a half seconds of the work happened in stage two of the generated code, the scan, filter and join.
