---
chapter: 26
lesson: 4
---

# Compute, runtimes and the build

## Which kind of compute, for what?

| Compute | Lives | Billed (Premium) | Use it for |
|---|---|---|---|
| all-purpose cluster | until you stop it (or auto-stop) | $0.55/DBU + VMs | notebooks, exploring, development |
| job cluster (ours) | created per job run, then gone | $0.30/DBU + VMs | scheduled pipelines: our JAR |
| SQL warehouse, serverless | seconds to start; auto-stops | $0.70/DBU, VMs included | SQL queries, dashboards, BI tools |
| serverless jobs / notebooks | managed by Databricks | DBUs only (rate varies) | Python/SQL tasks without cluster setup |

Databricks compute comes in kinds, with different prices for the same machine. An all-purpose cluster lives until you stop it: for notebooks and development, at 55 cents a DBU on Premium, plus the virtual machines. A job cluster is created for one job run and deleted afterwards: 30 cents a DBU, plus machines. That’s what production pipelines should use, and what our JAR runs on.

Running a nightly pipeline on an all-purpose cluster pays almost twice the Databricks rate for the same work. And serverless: SQL warehouses, which start in seconds and include the machines in a higher DBU price, and serverless jobs and notebooks. We use a serverless SQL warehouse for queries. Our compiled Scala JAR runs on classic job compute.

## The runtimes that Databricks offers

{{output 26-019}}

The Databricks Runtime is the software on a cluster: a particular Spark, Scala and Java, plus Databricks’ own engine and libraries. These runtimes were offered in the workspace in December 2026. The newest is 19, with Spark 4.2.0. 18 LTS has Spark 4.1.0; LTS means long-term support. Note that the book’s local Spark is 4.2.1, and none of these runtimes has it. The newest open-source release is not what the cluster runs. We choose 18 LTS: long term support means three years of fixes, which is what you want under a production pipeline.

## What is really on the cluster?

{{output 26-020}}

Don’t assume it. Print it. The class `Probe` runs as the first task of every job and prints what is really there. Here it is runtime 18 with Spark 4.1.0, Scala 2.13.16 and Java 21. Delta Lake is part of the runtime, so our build doesn’t include it. The Microsoft SQL Server JDBC driver, version 12.8, is installed too. The machine is a `D4ds_v5` with 4 cores, and about seven and a half gigabytes for the driver’s Java heap, of 16 in the machine. And the job runs as our service principal, not as a person.

## Your computer and the cluster, compared

|  | Local (Chapters 1–25) | Databricks Runtime 18 LTS | Our cloud build |
|---|---|---|---|
| Spark | 4.2.1 | 4.1.0 | 4.1.0, provided |
| Scala | 2.13.18 | 2.13.16 | 2.13.16 |
| Java | 21 (OpenJDK) | 21.0.12 (Azul) | --release 21 |
| Delta Lake | delta-spark 4.4.1 | bundled (Databricks) | not a dependency: SQL MERGE |
| SQL Server JDBC | — | 12.8 (bundled) | not a dependency |
| packaging | sbt run | JAR on a job cluster | thin JAR, 52 KB |

Locally we used Spark 4.2.1 and Scala 2.13.18. The cluster has Spark 4.1.0 and Scala 2.13.16. So the cloud build compiles against exactly those, with Spark marked “provided”: available when compiling, not packaged. Java 21 on both sides. Delta Lake: locally a library, on Databricks part of the runtime; so the cloud code uses Delta only through SQL, MERGE INTO, and doesn’t depend on the library at all.

The JDBC driver is on the cluster too. The result: a thin JAR of 52 kilobytes, containing only our classes. Mixing versions is the most common cause of cloud failures: a JAR built against a newer Spark can call a method the cluster doesn’t have, and fail at run time with a `NoSuchMethodError`. Scala 2.13 patch versions are binary compatible; Spark minor versions don’t promise that for every internal API.

## The build file for the cloud

{{code 26/cloud-claims/build.sbt 3-30}}

The comment says where the versions come from, and that `Probe` checks them on the cluster. Spark SQL 4.1.0 is `Provided`: it is on the compile class path, not in the JAR. The cluster supplies its own Spark; packaging ours would mean two Sparks on one class path. And the JAR name carries the version, so a job always points at one exact build. We went from 1.0.0 to 1.0.4 during this chapter, and each is still in the volume.

## Test against the Spark of the cluster

{{output 26-023}}

These are the unit tests of Chapter 25. They run on your computer, but against Spark 4.1.0, the version of the cluster. All 16 pass.

## Three failed tests, one missing option

{{code 26/cloud-claims/build.sbt 22-26}}

The first time, 3 of the 16 tests failed, all on rows with dates: “Failed to decode a row”, caused by an `IllegalAccessException` on the class `sun.util.calendar.ZoneInfo`. It looked like a Spark 4.1 problem. It wasn’t. On Java 17 and later, Spark needs some of the JDK’s internal packages opened, and our new build file opened only four of them. The fix is Spark’s own list of module options. Databricks sets them on the cluster; locally you must set them yourself. The lesson: check the cause before blaming the version.

## A JAR with only our classes

{{output 26-025}}

The JAR has 52 kilobytes. Inside are only our classes from the package `cloud`, and zero entries from `org.apache.spark`. If you ever see a 200-megabyte JAR going to Databricks, something that should be provided was packaged.
