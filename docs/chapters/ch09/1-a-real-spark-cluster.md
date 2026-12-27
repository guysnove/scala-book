---
chapter: 9
lesson: 1
---

# A real Spark cluster

## From Scala code to tasks: the big picture

### From your code to tasks

{{diagram 09-003}}

This is the whole chapter in one picture. You write Scala: a few transformations, like filter and group by, and an action, like collect or write. When the action is called, the driver turns your code into a plan: a graph of steps, called a DAG. The graph becomes one or more jobs, and each job is cut into stages, wherever data must be shuffled between machines.

Each stage becomes a set of tasks, one for each partition of the data. Tasks are the units of work that actually run. And the tasks are sent to executors, processes on the cluster’s machines, which run them and report back. Each lesson of this chapter looks closely at one of these steps.

## A real Spark cluster on one machine

### From local mode to a real cluster

| Chapter 8: local mode | This chapter: a standalone cluster |
|---|---|
| `sbt run`, with `local[2]` | `sbt package`, then `spark-submit` |
| driver and executor are one Java process | a master, two workers, and one process for every executor |
| the executors are just threads | tasks travel over the network (here, inside your computer) |
| nothing can crash alone | an executor can crash, and the driver survives |

In Chapter 8 we used local mode. The driver and the executor were the same Java process; the executors were just threads. That’s perfect for learning and testing, but it hides the architecture. In this chapter we run a real Spark standalone cluster. A master process, two worker processes, and a separate Java process for every executor. Tasks travel over the network, even though here the network is just this machine talking to itself. Executors can crash on their own while the driver carries on. It’s the same software you’d run on a hundred machines; we just start it on one.

### Get Spark, and check the file

{{output 09-005}}

To run a cluster, you need the Spark distribution itself, not just the libraries sbt downloads. Download the official version, Spark 4.2.1 for Hadoop 3, from the Apache download site, along with its checksum file. It’s about 550 megabytes. Always check a download. `sha512sum -c` computes the file’s fingerprint and compares it with the published one: OK. On Windows, the PowerShell command `Get-FileHash` does the same. Then unpack it to a folder, and point an environment variable called `SPARK_HOME` at that folder.

{{output 09-006}}

`bin` has `spark-shell` and `spark-submit`, the programs you’ll use. `sbin`, with scripts that start and stop cluster processes. `conf`, for configuration. `jars` has all of Spark and its dependencies, over 200 jar files, including `spark-core` and `spark-sql` for Scala 2.13. And the RELEASE file confirms the exact version.

### Who does what in the cluster

| Process | Runs | Job |
|---|---|---|
| Master | once per cluster | the cluster manager: knows the workers and their free cores and memory; grants resources to applications |
| Worker | once per machine | offers its machine’s cores and memory; starts executor processes when the master asks |
| Executor | per application, on workers | a JVM that runs tasks and stores data for ONE application; gone when the application ends |
| Driver | once per application | your main method: plans the work, schedules tasks, collects results |
| History Server | optional | shows the UI of applications that have already finished, from their event logs |

The master is Spark’s own cluster manager. It knows every worker and how many cores and how much memory each has free, and it decides which application gets what. A worker runs on each machine. It offers that machine’s resources, and when the master says so, it starts executor processes. Executors belong to one application only. They run its tasks and hold its data, and they disappear when the application ends. The driver is your program’s main method. And the `HistoryServer` shows the Spark UI of applications that have already finished.

### Start the cluster

{{code 09/spark-internals/scripts/start-cluster.sh 1-14}}

This small script starts everything. First the master, listening on localhost. Then two worker instances, each offering one core and 1.2 gigabytes of memory. On a real cluster you’d run one worker per machine; two on one machine lets us see executors on different workers. And the `HistoryServer`, reading event logs from a folder. The sbin scripts are for Linux and macOS. On Windows, start the same processes with `bin/spark-class`, followed by the class name, such as `org.apache.spark.deploy.master.Master`, or use the Windows Subsystem for Linux.

{{output 09-010}}

`jps` lists the Java processes on the machine; we filter for Spark’s. There is one Master, two Workers, and one `HistoryServer`. These are separate programs, each with its own memory, talking to each other over the network. Nothing is running on them yet: no application, so no executors.

### The page of the master

{{picture 09-011 | The web page of the Spark master at port 8080. Two workers, both alive, each with 1 core and 1,200 MiB of memory. No running applications.}}

The master has its own web page, on port 8080. It shows two workers, both alive, each with one core and 1200 megabytes of memory: about 2.3 gigabytes in total. Zero cores used, and no running applications. That’s our cluster, ready for work.
