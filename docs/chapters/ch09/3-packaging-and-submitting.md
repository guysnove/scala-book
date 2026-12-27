---
chapter: 9
lesson: 3
---

# Packaging and submitting

## Build a small JAR

{{code 09/spark-internals/build.sbt 1-6}}

For a real application, we package a JAR and submit it. The build file has one important difference from Chapter 8: `spark-sql` is marked `Provided`. The cluster already has Spark, in its jars folder, so our JAR contains only our own code: a few kilobytes instead of hundreds of megabytes. There are no `fork` settings and no `--add-opens` flags either: `spark-submit` takes care of the Java options.

## Settings for every run

{{code 09/spark-internals/spark.conf 4-7}}

Settings that every run needs go into a properties file. Event logging: every application records its events, its jobs, stages, tasks and metrics, as a file in this folder. The `HistoryServer` reads them, so we can inspect applications after they finish. And the size of each executor: one gigabyte of memory, and one core.

## An application that looks at itself

{{code 09/spark-internals/src/main/scala/internals/Anatomy.scala 1-26}}

This application gets the `SparkSession`. Note: there’s no master in the code. It’s given on the command line, so the same JAR can run anywhere. The `SparkContext`, from the session. It prints the application id, the master, the deploy mode, where the driver runs, and the default parallelism. And then it asks the executors where they are. A tiny job with eight tasks, and each task returns the id of the executor running it, and the operating system’s process id. Then `distinct` and `collect` bring the answers back.

`sbt package` compiles the code and writes the JAR into the folder `target/scala-2.13`.

## Send it to the cluster

{{output 09-024}}

You can ignore the two warnings at the top, about an incubating Java module and about native Hadoop libraries. Both are harmless. The important part comes near the end: the driver is process 26455, while executors 0 and 1 run in processes 26636 and 26641. Three separate Java programs work as one application.

## What the command is made of

| Part | Example | What it says |
|---|---|---|
| launcher | `$SPARK_HOME/bin/spark-submit` | send an application |
| master | `--master spark://localhost:7077` | which cluster |
| settings | `--properties-file spark.conf`, `--conf key=value` | how it runs |
| resources | `--executor-memory 1g --executor-cores 1 --total-executor-cores 2` | how much it may use |
| main class | `--class internals.Anatomy` | where to start |
| JAR | `target/…/spark-internals_2.13-1.0.jar` | your code |
| arguments | everything after the JAR | go to your own `main` |

The order matters in one place: everything before the JAR is for Spark, and everything after it goes to your `main` method. On YARN, you’d say how many executors you want, with `--num-executors`, instead of the total number of cores.

{{ask 09-026}}
