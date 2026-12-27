---
chapter: 1
lesson: 9
---

# Spark, and how it all fits together

## Apache Spark and distributed computing

### When one computer isn’t enough

<p class="key">Split the data into pieces, process the pieces at the same time, combine the results.</p>

Now, the engine at the center of this book. What do you do when the data is too big, or the work too slow, for one computer? The idea is simple. Split the data into pieces, process the pieces at the same time on many processors, or many machines, and combine the results.

That’s distributed computing. The hard part isn’t the idea; it’s the details. Which machine gets which piece? What if a machine dies halfway? How do you combine results that need data from every piece? Apache Spark handles all of that, so you can write code that looks like it runs on one computer.

### Why one machine runs out: some arithmetic

| Task | One machine | 100 machines (in theory) |
|---|---|---|
| Read 1 GB from one drive, at about 200 MB per second | about 5 seconds | |
| Read 1 TB (1,000 GB) | about 83 minutes | about 50 seconds |
| Read 1 PB (1,000 TB) | about 58 days | about 14 hours |
| Northwind’s week: 51 MB | less than a second | not worth a cluster |

Why can’t one computer just do it all? Some simple arithmetic, not a measurement. Say a drive reads about 200 megabytes per second. Reading one gigabyte takes about five seconds. Fine. One terabyte, a thousand gigabytes, takes about 83 minutes, just to read it once, before doing any work. Spread over a hundred machines, each reading its own part, it’s under a minute. A petabyte, a thousand terabytes, which large companies really do have, would take about 58 days on one machine.

On a hundred, around 14 hours; on a thousand, under two. That’s the case for distributed computing in one table. And the flip side: Northwind’s week is 51 megabytes. That doesn’t need a cluster at all; a laptop does it in about a minute, including all the work. Using a hundred machines for small data costs money and adds complexity for nothing. Part of a data engineer’s judgment is knowing when big data tools are worth it.

### Apache Spark in a few words

<div class="cards"><div><h4>What it is</h4><p>An open-source engine for processing large amounts of data, in parallel, across many machines.</p></div><div><h4>Where it came from</h4><p>Started in 2009 at UC Berkeley’s AMPLab (Matei Zaharia); an Apache project since 2013. Its creators founded Databricks.</p></div><div><h4>Why it won</h4><p>Keeps working data in memory between steps — much faster than older MapReduce for multi-step jobs. One engine for SQL, batch, streaming and ML.</p></div><div><h4>How you use it</h4><p>DataFrames and SQL in Scala, Python, Java or R. The same code runs on a laptop or on a 100-machine cluster.</p></div></div>

Apache Spark is an open-source engine for processing large amounts of data in parallel, across many machines. It started in 2009 at the University of California, Berkeley, in a lab called the `AMPLab`, created by Matei Zaharia and colleagues. It became an Apache project in 2013 and its creators founded the company Databricks. Why did it win? The older approach, called MapReduce, wrote everything to disk between steps.

Spark keeps working data in memory where it can, which makes multi-step jobs much faster. And it’s one engine for SQL, batch, streaming and machine learning. You use it through DataFrames, which are like tables, and SQL, from Scala, Python, Java or R. And the same code runs on your laptop, or on a cluster of a hundred machines. That’s what makes learning it on a laptop worthwhile.

### Two ideas you’ll meet in every Spark program

<div class="cards"><div><h4>DataFrame</h4><p>A table with named, typed columns — but spread across partitions, possibly on many machines. You write sales.filter(...).groupBy(...) as if it were one table.</p></div><div><h4>Lazy evaluation</h4><p>Transformations (filter, join, groupBy) only build a plan. Nothing runs until an action (count, show, write) asks for a result — then Spark optimizes the whole plan and runs it.</p></div></div>

Two ideas you’ll meet in every Spark program, so let’s introduce them now. The first is the DataFrame: a table with named, typed columns, like a database table, except that it’s split into partitions that may live on many machines. You write code as if it were one table, `sales.filter`, `.groupBy`, and Spark deals with the distribution. The second is lazy evaluation. When you write filter, join or group by, Spark doesn’t do anything yet.

It just adds a step to a plan. Only when you ask for a result, with an action like count, show or write, does Spark look at the whole plan, optimize it, for example by reading only the columns you use, and run it. It’s like planning a whole shopping trip before leaving the house, instead of driving to the shop once per item. Chapter 10 shows it in action.

### Partitions and tasks

{{sim cores}}

How does Spark split work? Here are real numbers from this chapter. Spark reads Northwind’s week of sales, 51 megabytes, and cuts it into pieces called partitions: seven of them. Each partition is processed by a task: the same code, applied to one piece. With one processor core, Spark can run one task at a time. Partition 1 goes to the core. When it’s done, partition 2, then 3, one after another. Seven tasks wait in a queue for the single core.

Now give Spark two cores. Choose 2 in the experiment above. Two tasks run at the same time: partitions 1 and 2 together, then 3 and 4, then 5 and 6, and finally 7 on its own. Four rounds instead of seven. On a cluster with a hundred cores, all seven would run at once, and a real job might have thousands of partitions.

That’s the whole trick: more cores, more tasks at the same time, without changing the code. And at the end, the results of all the tasks are combined: here, per store totals, merged into one answer. Combining needs data from every partition to meet, and that movement between tasks, called a shuffle, is the most expensive thing Spark does. You’ll learn to read and reduce shuffles in Chapters 9 and 21.

### The same job with one core and with two

{{code 01/retail-pipeline/src/main/scala/retail/ParallelDemo.scala 6-25}}

Here’s the real program behind that picture. Don’t worry about the details; Chapter 8 explains programs like this. It starts Spark with a given number of cores, and asks it to cut the input into small partitions, so there’s work to share. Then it does some genuine work for every one of the million rows: computes a cryptographic fingerprint, groups by store and adds up the quantities. It does this three times, and times each run.

### With one core

{{output 01-093}}

There are seven partitions, as promised. The first run took the longest: that’s the JVM warming up and compiling the code that runs often. The second and third runs show the steady speed: about 5.9 seconds each.

### With two cores

{{output 01-094}}

With two cores, it is the same program and the same data. The steady runs come down to about 4.2 and 4.4 seconds. That is 1.4 times faster, not twice. Some work can’t be split, like starting tasks and combining the results, and this computer has only two cores in total, shared with everything else. That’s an honest measurement, and it’s typical: adding workers helps a lot, but never perfectly.

### Why combining results is expensive

We said that combining results is the expensive part. Here’s why. Suppose we want the number of sales per region, and the data is spread over three partitions, each holding a mix of regions, because sales arrive in time order, not region order. Step one is cheap: each task counts within its own partition. Partition one has two London sales, one North and one Wales.

No data moves, and all partitions do this at the same time. Step two is the shuffle. To get one total per region, every partial count for London must travel to the same place, every count for North to another, and so on. Data moves between tasks, and on a cluster, between machines, over the network. It’s written to disk, sent, and read back.

Step three: each region’s partial counts are added up. Five London, four North, three Wales. Notice that Spark counted inside each partition first, so only small partial results crossed the network, not every sale. In the Spark UI, shuffles are where one stage ends and the next begins. In Chapters 21 and 22 you’ll learn to see them in the plan, and to avoid unnecessary ones.

{{ask 01-096}}

### A Spark application on a cluster

{{diagram 01-097}}

On a real cluster, the same thing happens with more machines. Your program’s main function runs in the driver. The driver doesn’t process the data itself; it plans the work, and splits it into tasks. A cluster manager provides the machines. On Azure Databricks, Databricks does this for you. And executors, processes on the worker machines, run the tasks, each on its own partitions, and send results back.

If an executor dies, the driver re-runs its tasks somewhere else, because it knows how each partition was produced. On your laptop, driver and executors all live inside one JVM, which is what local mode means. Same program, either way.

### The Spark UI: Spark’s own web page

{{picture 01-098 | The Jobs page of the Spark UI. It lists the jobs of one application, with their description, how long each took, and how many stages and tasks each ran.}}

Spark comes with a web page that shows what it’s doing, called the Spark UI. This is a real one, from the run with two cores. Each line is a job: one action, such as collecting the per store results, with how long it took and how many tasks it ran. Spark created these jobs automatically from our program: reading the file headers, counting partitions, and our three timed runs.

{{picture 01-099 | The page of one stage in the Spark UI. A timeline shows seven bars, one for each task, two at a time. Below it, a table shows the shortest, middle and longest task.}}

Here’s one stage of the second run, in detail. Input: 50 megabytes, 1,047,000 records, split into seven tasks. And the event timeline shows each task as a bar along a time axis. Tasks run side by side, two at a time, because this machine has two cores; as one finishes, the next starts. The chart just stacks the bars on separate rows so they don’t overlap.

This is exactly the picture from the experiment, but real. Below, summary statistics: the median task took nine tenths of a second and read about 7 megabytes, around 150,000 rows. Tasks of similar size are healthy. When one task is much bigger than the others, called skew, the whole stage waits for it. Chapter 21 teaches you to spot and fix that.

{{picture 01-100 | The Stages page of the Spark UI, with columns for input, shuffle read and shuffle write.}}

Jobs are split into stages. A new stage starts wherever data has to be shuffled between tasks, like before grouping by region. The columns show input read, and shuffle read and write. When a job is slow, this page is usually where you find out why. Chapters 9 and 22 are all about reading it.

{{picture 01-101 | The Executors page of the Spark UI. In local mode it has a single line: the driver, with two cores.}}

And the executors page: in local mode, a single executor that is also the driver, with two cores, its memory, and how many tasks it completed. On a Databricks cluster, you’d see one row per worker machine.

{{ask 01-102}}

## How it all fits together

### Scala, Spark, Delta, Databricks, Azure

{{diagram 01-103}}

Let’s put the names together, because people often mix them up. Scala is the language you write. Apache Spark is the engine that runs your Scala in parallel. Delta Lake is the table layer Spark reads and writes, to make files reliable. Azure Databricks is a managed service that runs Spark for you: it creates clusters of machines, schedules jobs, provides notebooks, and controls who can see which data.

It runs inside Microsoft Azure, the cloud, which supplies storage, called Azure Data Lake Storage, networks, identities and the bill. And on your side: VS Code, sbt and Git, where you write, build, test and version your code. This book teaches the open-source pieces on your own computer first, so you understand them, and then deploys the same code to Azure Databricks in Part 5.

### The same pipeline on Azure Databricks

{{diagram 01-104}}

Here’s where this is heading. In Part 5, the very same pipeline code goes from your VS Code, through Git, to GitHub Actions, which builds it into a JAR file and runs the tests automatically. A Databricks job then runs that JAR on a cluster of machines, reading the landing files and writing bronze, silver and gold tables in Azure Data Lake Storage.

Only the line that says “run on this computer” goes; almost nothing else changes. Unity Catalog, Databricks’ governance layer, controls who may read which table, and dashboards read the gold tables every morning. Each box is a chapter or two of this book. The cloud chapters say clearly which steps were really run, and which are described for you to run in your own subscription.

### Where you’ll meet this in the real world

| Industry | Example pipeline |
|---|---|
| Retail | sales from thousands of tills → stock, pricing and revenue reports by morning |
| Banking | card payments as a stream → fraud scores in under a second |
| Healthcare | insurance claims → validation, duplicate and fraud checks, regulator reports |
| Telecoms | billions of call records a day → network quality, billing |
| Transport | vehicle GPS events → arrival predictions, fuel and route analytics |

Where is this used? Practically everywhere data is large. Retail: sales from thousands of tills become stock, pricing and revenue reports before the shops open. Banking: card payments flow as a stream and get a fraud score in under a second. Healthcare: insurance claims are validated, checked for duplicates and possible fraud, and reported to regulators; that’s our capstone project. Telecoms process billions of call records a day; transport companies turn vehicle positions into arrival predictions. Different industries, the same pattern you’ve seen: ingest, clean, combine, summarize, serve.

### What a data engineer actually does

<div class="cards"><div><h4>Build</h4><p>Design and write pipelines; model tables; choose formats and partitioning.</p></div><div><h4>Test</h4><p>Unit tests for transformations; data quality checks on every run.</p></div><div><h4>Deploy</h4><p>Package code; Cl/CD; infrastructure as code; environments (dev, test, prod).</p></div><div><h4>Operate</h4><p>Schedule, monitor, alert, recover from failures, re-run Safely.</p></div><div><h4>Optimize</h4><p>Make jobs faster and cheaper: read the Spark UI, fix skew, size clusters.</p></div><div><h4>Protect</h4><p>Access control, secrets, privacy, audit — especially for personal and health data.</p></div></div>

And what does a data engineer actually do all day? Six things. Build: design and write pipelines, decide how tables are organized. Test: unit tests for the transformation code, and data quality checks every time the pipeline runs, because good code can still receive bad data. Deploy: package the code, set up automatic build and release, called CI/CD, and describe infrastructure as code, so environments can be recreated.

Operate: schedule jobs, monitor them, get alerted when they fail, and re-run them safely. Optimize: make jobs faster and cheaper; in the cloud, slow is expensive. And protect: control who can see what, keep secrets like passwords out of code, and respect privacy, especially for personal and health data. This book has at least a chapter on each of these six.

### The cloud in one lesson

<div class="cards"><div><h4>What it is</h4><p>Renting computers, storage and services from a provider’s data centers, by the minute, instead of buying them.</p></div><div><h4>Why data teams use it</h4><p>Start 50 machines for an hour, then switch them off. Storage that grows without limits. Managed services like Databricks.</p></div><div><h4>How you pay</h4><p>Pay for what you use: machines while they run, storage per GB per month, plus service fees (Databricks charges “DBUs”).</p></div><div><h4>The catch</h4><p>A forgotten cluster keeps charging. Costs must be designed, watched and limited — like any other requirement.</p></div></div>

We’ve mentioned Azure several times, so let’s take a minute on the cloud. The cloud means renting computers, storage and services from a provider’s data centers, Microsoft’s, in Azure’s case, by the minute, instead of buying and running your own. Data teams love it for one reason above all: elasticity. You can start 50 machines for one hour to process a month of data, then switch them off. Storage grows without limit. And managed services, like Azure Databricks, take care of installing and running Spark.

You pay for what you use: virtual machines while they’re running, storage per gigabyte per month, and fees for services. Databricks charges in units called DBUs, Databricks Units, on top of the machines. Exact prices depend on region and plan, and change, so we’ll always look them up on the official pricing pages, rather than quote them from memory. The catch: a cluster you forget to switch off keeps charging, all night, all weekend. So cost is a design requirement, like correctness. Clusters that stop themselves when idle, budgets with alerts, and right-sized machines. Chapter 29 covers cost optimization.

### This book and your money

- Chapters 1-25 run entirely on your own computer: free
- Chapters 26-30 use Azure Databricks: it costs money unless you use free credits
- Every paid step is clearly marked, with how to estimate its cost first
- Always: auto-termination on clusters, a budget alert, delete what you don’t need
- Never put passwords or keys in code or Git (Chapter 27)

So, a promise about your money. The first 25 chapters of this book run entirely on your own computer, with free, open-source software. Nothing to pay. From Chapter 26 the book uses Azure Databricks, which costs money, unless you use free trial credits where they’re available. Every paid step is clearly marked, and shows how to estimate the cost before you start.

When you do use the cloud: always turn on auto termination for clusters, set a budget alert on your subscription, and delete what you don’t need. And never put passwords or access keys in code, or in Git. Leaked cloud keys are found and abused by automated scanners within minutes. Chapter 27 shows the right way.
