---
chapter: 9
lesson: 2
---

# Driver, executors and sessions

## The anatomy of a Spark application

### The same shape every time

{{diagram 09-012}}

Every Spark application, from a test on a laptop to a job on a thousand machines, has the same shape. At its center is the driver: the process running your main method. It holds the `SparkSession` and `SparkContext`, and inside them, two schedulers: one that plans stages, and one that hands out tasks. When the application starts, the driver contacts a cluster manager and asks for resources: so many executors, with so many cores and so much memory each.

The cluster manager tells workers on the cluster’s machines to start executor processes for this application. Each executor has task slots, one per core, memory for caching data, and a local disk for shuffle files. The executors connect back to the driver. From then on, the cluster manager steps aside: the driver sends tasks directly to the executors. A task is a small package: the compiled code of your functions, plus which partition of the data to work on.

The executors run the tasks and send back their status, their metrics, and for an action like collect, their results. The driver never processes the big data itself. It plans, schedules, and gathers. The executors do the heavy work.

### Cluster managers

| Cluster manager | Master URL | Where you meet it |
|---|---|---|
| Local mode (no cluster) | local[2], local[*] | development and tests: everything in one JVM (Chapter 8) |
| Spark standalone | spark://host:7077 | Spark’s own simple manager: this chapter |
| Hadoop YARN | yarn | on-premises Hadoop clusters; Amazon EMR, Google Dataproc |
| Kubernetes | k8s://https://host:443 | executors run as pods in containers |
| Managed platforms | (chosen for you) | Databricks, Azure Synapse, Microsoft Fabric: you choose cluster sizes, the platform runs the manager |

Spark doesn’t manage machines itself. It asks a cluster manager, and it supports several. Local mode isn’t really a cluster at all: everything in one process, which you used in Chapter 8. Spark standalone is Spark’s own simple manager, the one we use in this chapter. Hadoop YARN is the cluster manager of Hadoop clusters, and of services like Amazon EMR.

Kubernetes runs executors as containers. And on managed platforms like Databricks, which you’ll meet later in the book, you choose a cluster size and the platform runs the cluster manager for you. The key point: your code doesn’t change. The master URL, given when you submit the application, decides where it runs. The same JAR runs on any of these.

### Where does the driver run?

| Client mode (the default) | Cluster mode |
|---|---|
| the driver runs where you typed `spark-submit` | the driver runs on a machine in the cluster |
| its output appears in your terminal | its output goes to the cluster’s logs |
| good for development | used for production |
| if your laptop goes to sleep, the application dies | `spark-submit` can return at once |

One more choice: where the driver runs. In client mode, the default, the driver runs on the machine where you typed spark submit, and its output appears in your terminal. That’s what we use, so you can see everything. In cluster mode, the driver itself is started on a machine inside the cluster. Your terminal can disconnect and the job carries on. Production jobs usually run this way, or are started by a scheduler or a managed platform.

## SparkSession and SparkContext

### Two objects connect you to Spark

| Object | Usual name | What it is for |
|---|---|---|
| `SparkSession` | `spark` | the entry point: DataFrames, Datasets, SQL, reading, writing, settings |
| `SparkContext` | `sc`, or `spark.sparkContext` | the connection to the cluster: schedulers, RDDs, listeners |

In your code, two objects connect you to all of this. `SparkSession` is the modern entry point, and the one you’ll use almost all the time: DataFrames, Datasets, SQL, reading and writing data, and configuration. By convention, the variable is called spark. Inside every `SparkSession` is a `SparkContext`, called sc. It’s the original, lower level connection to the cluster: it talks to the cluster manager, holds the schedulers, and creates RDDs, Spark’s original data structure.

You reach it through spark.sparkContext. The rule: one `SparkContext` per application, per JVM. Calling `SparkSession` builder `getOrCreate` a second time gives you the same one back. And when you call `spark.stop()`, the context stops, the executors are released, and the application ends.

### Meet them in the Spark shell

{{output 09-016}}

The fastest way to meet them is `spark-shell`, in the `bin` folder of Spark: a Scala REPL with Spark already started. We connect it to our cluster with `--master`, and the file with our settings, `spark.conf`, which the next lesson explains. The banner shows the Spark, Scala and Java versions. And it says: `SparkContext` available as sc, and Spark session available as spark. Both are already created for you.

{{output 09-017}}

`spark` is a `SparkSession`, and `sc` is a `SparkContext`. The operator `eq` asks whether two names mean the same object: they do. And the default parallelism is 2, because our cluster gave this application two cores, one on each worker.

### The shell is an application too

{{picture 09-018 | The page of the master. The application “Spark shell” is running with 2 cores and 1,024 MiB of memory per executor. Both workers show 1 core used.}}

While the shell is open, look at the master’s web page again. Under Running Applications: Spark shell, using two cores, with one gigabyte of memory per executor. Both workers now show their one core in use. The shell is an application like any other: it has a driver, the shell itself, and two executors. Under Completed Applications is an earlier shell session that has already finished.

{{picture 09-019 | The page of one worker. Under Running Executors is one executor of the Spark shell, with 1 core and 1,024 MiB. Under Finished Executors is one from an earlier session, with the state KILLED.}}

The page of a worker, on port 8081, shows one running executor, belonging to the shell application, using one core and one gigabyte. Below it, a finished executor, state killed, from the earlier session. That’s normal: when an application ends, the worker stops its executors, and the core is free for the next application.
