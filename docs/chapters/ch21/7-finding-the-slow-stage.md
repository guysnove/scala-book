---
chapter: 21
lesson: 7
---

# Finding the slow stage

## Spark UI analysis

### Keep the Spark UI after the run

{{code 21/skew/src/main/scala/perf/History.scala 1-10}}

While an application runs, it serves a web UI on port 4040. When it ends, the UI is gone, unless the application wrote an event log. Ours do: every session sets `spark.eventLog.enabled`, with a folder for the logs. The `HistoryServer` reads that folder and serves the UI of finished applications, on port 18080. With a Spark download, you’d run the start history server script; here, History is a two line main: it sets the log folder, as an absolute path, and starts the server class that ships inside `spark-core`.

{{picture 21-043 | The first page of the History Server, with 14 finished applications: name, start, end and duration.}}

The `HistoryServer`’s front page: every application we ran in this chapter, from make data to the solutions, with start and end times and durations. Each event log holds every job, stage and task, with all their metrics. On a cluster, this is where you investigate last night’s slow run.

{{picture 21-044 | The jobs of the application “skew”. The table shows for each job the time it took, its stages, and its tasks, with many skipped stages.}}

Inside the skew application: its jobs, with the newest first, each with its duration, and its stages and tasks. Most are collect at `Skew.scala`, line 45: our four runs, each split into more than one job, plus the short jobs AQE adds when it re-plans a query between stages. Skipped stages are stages whose shuffle output already existed from an earlier job of the same query, so Spark reused it instead of recomputing. Click a job to see its stages; click a stage to see its tasks.

### The numbers that show skew

{{picture 21-045 | The details of stage 6. In the summary for 8 tasks, the shuffle read has a minimum of 211,000 records, a median of 255,769 and a maximum of 1,274,925.}}

Its join stage, stage 6. At the top: shuffle read, 24 megabytes and 3,002,000 records: all the claims plus all the providers. Then the most useful table in the Spark UI: summary metrics, the minimum, quartiles and maximum over the stage’s tasks. Look at shuffle read: minimum 211,000 records, median 256,000, 75th percentile 271,000, and maximum 1.27 million. A maximum five times the median, with every other quartile close together, is skew. And a caution: the duration row says maximum four seconds, but that’s not the skewed task. Read the rows together, and then look at the tasks themselves.

{{picture 21-046 | The eight tasks of stage 6. The task with index 7 read 8.6 MiB with 1,274,925 records in 2 seconds. Tasks 0 and 1 read about 250,000 records in 4 seconds.}}

The tasks table. The task with index 7 read 1.27 million records, 8.6 megabytes, and took two seconds. Tasks 0 and 1 took four seconds with a quarter of the data: they ran first, while the JVM was still warming up, and while the other run’s work competed for the two cores. Duration is noisy; records and bytes aren’t. When you suspect skew, sort the tasks by shuffle read size, not by duration.

{{picture 21-047 | The timeline of stage 6. Eight bars on two cores. The first two bars are long, the other six are shorter.}}

The event timeline has one bar per task, on the executor’s two cores, colored by phase: green is computing, orange shuffle reading, blue scheduler delay. Two long bars in the first wave, then shorter ones. This is the picture of how well a stage used its cores: gaps and one long bar at the end mean idle cores. Our text timeline earlier showed the same thing.

{{picture 21-048 | Stage 26, with AQE. Ten tasks. The largest shuffle read is 531,620 records, about twice the median of 255,769.}}

And run 3’s join stage, with AQE’s skew join: ten completed tasks instead of eight. Shuffle read: maximum 531,000 records, about twice the median, instead of five times. Durations from half a second to one second. AQE split partition 7 into three pieces, at run time, from the shuffle statistics it measured.

## Debugging slow stages

### See the waste

{{picture 21-049 | The 13 stages of the slow pipeline. Stages 4 and 8 have 200 tasks each. Stages 2 to 6 belong to a count, and stages 7 to 12 to a write.}}

These are the 13 stages of the slow pipeline in the project of this chapter. Two things jump out. Stages 4 and 8 both have 200 tasks: that’s `repartition(200)`, twice. And stages 2 to 6 are count, at `Pipeline.scala` line 30, while 7 to 12 are the write: the same reads, the same repartition, the same join, run twice. The UI shows you both problems before you read a line of code.

### What to do with a slow stage

| Look at | If you see | Probably | Try |
|---|---|---|---|
| largest and median task | the largest is far above the median | skew | broadcast, AQE, salt |
| spill | more than 0 | partitions too big | more partitions, fewer columns |
| number of tasks | 1, or fewer than cores | too few partitions | `repartition`; look for `coalesce(1)` |
| number of tasks | thousands of tiny ones | too many partitions or files | AQE, join small files |
| shuffle | much more than necessary | a shuffle you don’t need | filter early, broadcast |
| list of stages | the same stages twice | work is repeated | one action, or `cache` |
| GC time | a large part of the time | too little memory | more memory, fewer columns |

A playbook for a slow stage. Open the stage, read the summary metrics. Maximum far above the median for records or bytes: skew; broadcast, AQE, or salting. Any spill: partitions too big for their memory share. Count the tasks. One task, or fewer tasks than cores: not enough partitions, often a coalesce one hiding at the end.

Thousands of tiny tasks: too many partitions, or small files. Shuffle sizes far bigger than the data needs: an unnecessary shuffle. The same stages appearing twice: recomputation from a second action. And when scheduler delay or garbage collection time is a large share of task time, the driver or the memory is overloaded. Measure, change one thing, measure again.

### Six problems with partitions

- **Too few:** idle cores, and tasks too big for memory.
- **Too many:** much time for scheduling, and tiny files.
- **Uneven:** one hot key, null or a default value decides the time.
- **By the wrong column:** you repartition by one key and join on another, so Spark shuffles again.
- **Small files:** thousands of files to open.
- **Nothing to skip:** queries filter on a column that the folders don’t use.
