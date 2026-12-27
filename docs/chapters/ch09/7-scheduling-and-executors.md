---
chapter: 9
lesson: 7
---

# Scheduling and executors

## Task scheduling

### Two schedulers in the driver

{{diagram 09-065}}

Inside the driver, there are two schedulers. The DAG scheduler, which you’ve met: it turns a job into stages, and submits a stage when all the stages it depends on have finished. It hands each stage to the task scheduler as a task set: one task per partition. The task scheduler matches tasks to task slots. Each executor reports how many free cores it has; these are called resource offers.

Here, two executors with one slot each. With eight tasks and two slots, the first two tasks start, and the other six wait. The moment a task finishes, its slot is given the next waiting task. So the tasks run in waves. Which executor gets which task? The scheduler prefers data locality: an executor that already has the partition in memory, then one on the same machine as the data, then the same rack, and only then anywhere.

It waits up to three seconds by default for a better slot before accepting a worse one. And if a task fails, the task scheduler retries it, up to four times by default, preferably on a different executor, as you saw in Chapter 8.

### Make the schedule visible

{{code 09/spark-internals/src/main/scala/internals/Scheduling.scala 1-32}}

This program makes the schedule visible. It creates as many partitions as the tasks we ask for, and each task records its partition number, the executor it ran on, and when it started and finished. To make the picture clear, each task simply sleeps for two seconds: pretend it’s real work. Back in the driver, it draws one line per executor, with a character for every quarter of a second, showing which partition was running.

{{output 09-067}}

These are eight tasks on two executors with one core each. Executor zero ran partition one, then three, five and seven. Executor one ran zero, two, four and six. Four waves of two tasks, about eight and a half seconds in total. And no task ever waited while a slot was free: each slot was refilled immediately.

{{output 09-068}}

With five tasks: executor zero ran partitions zero and three, executor one ran one, two and four. Three waves, about six and a half seconds, and in the last wave only one slot is busy while the other sits idle. That’s why the number of partitions matters. For a stage that takes minutes, make the number of tasks a multiple of the number of slots, or simply much larger than it, so the last wave isn’t half empty.

{{output 09-069}}

Now the same eight tasks, but submitted with `--total-executor-cores 1`: the application may use only one core in the whole cluster. Predict the time first. Eight tasks of two seconds, one at a time: about 16 seconds. And that’s what happened: one executor, all eight partitions in a row, 16 and a half seconds. The code didn’t change; only the resources did. That’s the whole idea of scaling out: more slots, more tasks at the same time.

## Executor allocation

### Ask for a fixed number

| Setting | Option of `spark-submit` | Meaning |
|---|---|---|
| `spark.executor.memory` | `--executor-memory 1g` | memory of each executor |
| `spark.executor.cores` | `--executor-cores 1` | task slots in each executor |
| `spark.cores.max` (standalone) | `--total-executor-cores 2` | cores for the whole application |
| `spark.executor.instances` (YARN, Kubernetes) | `--num-executors 10` | how many executors |
| `spark.driver.memory` | `--driver-memory 2g` | memory of the driver |

How many executors does an application get? With static allocation, the default, you ask up front. The memory of each executor, the cores of each executor, and either the total cores, on standalone, or the number of executors, on YARN and Kubernetes. Our runs asked for one gigabyte and one core per executor, and got one executor on each worker. And the driver’s own memory, which only needs to be large if you collect big results. The application keeps all its executors until it ends, even when they sit idle. On a shared cluster, that’s wasteful.

### Or let Spark decide

{{code 09/spark-internals/src/main/scala/internals/Allocation.scala 1-15}}

Dynamic allocation fixes that: Spark asks for executors when tasks are waiting, and gives them back when they’ve been idle for a while. This program tests it: a burst of six tasks of three seconds each, then 25 seconds of doing nothing, then another burst.

{{output 09-072}}

Four settings switch it on: `dynamicAllocation.enabled`; shuffle tracking, so executors holding shuffle data aren’t removed too early; a minimum of zero executors; and an idle timeout of ten seconds. The trace. The first job starts, with six tasks waiting, so Spark requests executors, and two are added, one per worker. The burst finishes. During the pause, about ten seconds after they went idle, both executors are removed: executor killed by driver.

Their cores go back to the cluster for other applications. Then the second burst: tasks are waiting again, and two new executors, numbers two and three, are requested and added. Notice the cost: starting an executor took about ten seconds on this busy machine, so dynamic allocation trades some start-up delay for sharing. On YARN, it’s normally combined with the external shuffle service from our case study.

The `HistoryServer` draws the same story, in the event timeline on the Jobs page. When an application seems slow to start its work, this timeline shows whether it was waiting for executors.

{{ask 09-074}}
