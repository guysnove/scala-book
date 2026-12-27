---
chapter: 9
lesson: 5
---

# Jobs, stages and tasks

## Jobs, stages, tasks and the DAG

### Five words you need

| Word | What it is | How many? |
|---|---|---|
| application | one driver and its executors | one for each `spark-submit` |
| job | the work that one action starts | one or more for each action |
| stage | a part of a job with no shuffle inside | the number of shuffles + 1 |
| task | the work of one stage on **one** partition | one for each partition, in each stage |
| DAG | the graph of steps, and what depends on what | one for each job |

Now the vocabulary of execution. An application is one driver with its executors: everything between starting a `SparkContext` and stopping it. A job is the work triggered by one action. Usually one job per action, sometimes more, as you just saw. A stage is a part of a job that can run without moving data between machines. Each shuffle cuts the job into one more stage.

A task is one stage’s work on one partition. It’s the unit that actually runs, on one executor core. Six partitions means six tasks for that stage. And the DAG, a directed acyclic graph, is the map of steps and what depends on what. Directed: the arrows go one way. Acyclic: they never loop back. Spark’s DAG scheduler, in the driver, turns that graph into stages.

### Cut the graph at every shuffle

{{diagram 09-036}}

Here’s how it works on a small example. Read a text file, filter, map, filter again. Each step only needs the result of the step above, on the same partition. Then reduce by key: add up the values for each key, and collect. Reduce by key needs all the values of a key together, and they’re spread across every partition. So data must be moved: a shuffle.

The DAG scheduler walks backwards from the action and cuts the graph at every shuffle. Everything before the shuffle becomes stage zero, a shuffle map stage: its tasks end by writing their output, grouped for the next stage. Everything after it becomes stage one, the result stage, which ends by sending results to the driver. Steps within a stage are pipelined: one task does `textFile`, filter, map and filter in a single pass, record by record, with no intermediate copies.

Then each stage becomes a set of tasks, one per partition. Six input files, six partitions, six tasks for stage zero. And reduce by key keeps six partitions, so six tasks for stage one. One action, one job, two stages, 12 tasks. Stage one can’t start until all of stage zero has finished, because every reduce task needs data from every map task.

### Predict, then check

{{output 09-037}}

Put the numbers 1 to 100 into 4 partitions. Multiply each by 2, and keep those that can be divided by 3. Before you read on: how many jobs, stages and tasks will `count` need?

One action, so one job. No shuffle, so one stage. Four partitions, so four tasks. And the answer: 33 numbers.

{{output 09-038}}

Now turn each number into a pair: its remainder after dividing by 5, and the number itself. `reduceByKey` adds them up. Predict again, for `collect`. It returns five pairs, the sums for the keys 0 to 4. One job, but two stages now, because `reduceByKey` shuffles. Eight tasks: four on each side. And `toDebugString` prints the lineage: `ShuffledRDD` at the top, and the indented block below it, with a plus sign, is the part that runs before the shuffle: the earlier stage.

{{picture 09-039 | Details for job 1 in the Spark UI. The DAG visualization shows stage 1 with parallelize and map, and an arrow to stage 2 with reduceByKey. Each stage has 4 tasks. Stage 1 wrote 872 bytes of shuffle data; stage 2 read them.}}

The shell’s Spark UI, on port 4040, shows that job: job one, because the count was job zero. Two completed stages, numbered one and two, because stage numbers count up across the whole application. Four tasks each. The first stage wrote 872 bytes of shuffle data, and the second read exactly those bytes. And the DAG visualization draws it: parallelize and map in the first stage, `reduceByKey` in the second. The line between the stages is the shuffle.

### The same, counted by a program

{{output 09-040}}

This program does the same, and uses a listener to count jobs, stages and tasks. The first two lines match our predictions: one job, one stage, four tasks; and one job, two stages, eight tasks. The third adds `sortByKey`, with eight partitions for the reduce. Two jobs: `sortByKey` first runs a quick job that samples the keys, to decide where to split the sorted ranges. That’s one of the hidden jobs we mentioned. Four stages and 25 tasks in total. You don’t need to predict that one exactly; you need to know where to look, and why the numbers are what they are.

## Narrow and wide dependencies

### Narrow or wide?

{{diagram 09-041}}

The cut between stages comes from the type of dependency between steps. A narrow dependency: each output partition needs exactly one input partition. Map, filter, with column, select. Partition zero becomes partition zero, on the same executor, with no network. A wide dependency: each output partition needs data from all input partitions. Group by, `reduceByKey`, join, distinct, order by, repartition. These need a shuffle, and every shuffle is a stage boundary. So when you read code, look for wide operations: that’s where the cost is, and that’s where the stages end.

### See the dependencies

{{code 09/spark-internals/src/main/scala/internals/Dependencies.scala 1-32}}

This program shows the dependencies with RDDs. Read the sales files as text lines, skip the header, split each line, and keep pairs of store and quantity. Then a filter. All narrow. Then two wide versions of the same calculation: total quantity per store, with `reduceByKey`, and with `groupByKey` followed by a sum. Print the class of each RDD’s dependency, and the lineage. Then run both, each labeled with a job description, so we can tell them apart in the metrics. A `StageReport` listener, which the next lesson explains, records what each stage did.

{{output 09-043}}

Six partitions throughout: one per input file. The filtered RDD depends on its parent through a `OneToOneDependency`: narrow. The totals depend on theirs through a `ShuffleDependency`: wide. The lineage shows it too. `ShuffledRDD` at the top, then, indented with a plus sign, the chain before the shuffle: filter, map, filter, and the text file, which is a `HadoopRDD` underneath. The indentation step is the stage boundary. And the metrics.

Both versions give the same answer for all 40 stores. But look at the shuffle write column. `reduceByKey` wrote a few kilobytes: it adds up the quantities inside each partition before the shuffle, so only one subtotal per store per partition crosses the network. `groupByKey` wrote far more: every single quantity, nearly 3 million values, crossed the shuffle, and only then were they added up. Same answer, many times the data moved. Prefer `reduceByKey` or `aggregateByKey` whenever you’re combining values.

## Inside a shuffle

{{diagram 09-044}}

What actually happens in a shuffle? Two sides. On the map side, the tasks of the earlier stage. Each map task sorts its output by the partition it’s going to, and writes it to the executor’s local disk, as a data file and an index. It doesn’t send anything yet. This is the shuffle write you see in the UI. On the reduce side, each task of the next stage fetches its block from every map task’s output, over the network, from every executor.

This is the shuffle read. With a thousand map tasks and a thousand reduce tasks, that’s a million blocks. How does a reduce task know where the blocks are? Each map task reports its output’s location and sizes to the driver, to an object called the `MapOutputTracker`. Remember this: shuffle files live on the executors’ disks. If an executor dies, its shuffle files die with it. We’ll come back to that.

**Why a shuffle costs so much**

- Every row is turned into bytes, and back again.
- Everything is written to disk, and read again.
- Most of it crosses the network.
- The next stage must wait until **all** map tasks have finished.

{{ask 09-046}}
