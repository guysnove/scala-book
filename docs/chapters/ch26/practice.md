---
chapter: 26
---

# Practice for chapter 26


Reading and planning cost nothing. Commands that start a job or a cluster cost a little money, and the exercise says so. Try every exercise before you open its answer.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. You don’t need Kafka, Azure or any other account for this.

{{exercise may-we-publish}}

## Guided exercises

### 1. Costs and secure access

1. Before creating anything, list each resource in the table “What we create, and what it costs” with how it is billed and what it costs while idle. Which one costs money when nothing runs? (The NAT gateway, if `enableNoPublicIp` is true.)
2. Run `bash infra/10-storage-access.sh` twice. The second run must change nothing and finish quickly.
3. Run `az storage account show -n stscalacoursedemo01 -o table`: hierarchical namespace on, public blob access off.
4. Search the code for a storage key or SAS token: `grep -rniE "accountkey|sig=" code/` finds nothing.

<details markdown="1"><summary>Show the answer</summary>

1. The NAT gateway costs money all the time, even when nothing runs: about $33 a month. Storage also costs a little all the time, but only cents here.
2. The second run changes nothing. It finds the containers and the roles that already exist.
3. The hierarchical namespace is `True`, and public access is `False`.
4. The search finds nothing. The jobs use a managed identity, so there is no key.

See [The cloud, and its costs](1-the-cloud-and-its-costs.md) and [Storage and secure access](2-storage-and-secure-access.md).

</details>

### 2. Unity Catalog and environments

1. Run `bash infra/20-unity-catalog.sh`. Read the validation table: six checks pass through the managed identity.
2. Compare the two catalogs' storage roots. What is the only difference?
3. Open `jobs/render.py`: which parameters change between dev and prod? Is the JAR different?

<details markdown="1"><summary>Show the answer</summary>

1. Read, list, write, delete, “path exists” and “hierarchical namespace” all pass.
2. Only the folder is different: `claims_dev` or `claims_prod`, in the same container `lake`.
3. The catalog, the folder of the JAR and the job name change. The dev job also publishes to Azure SQL. The JAR is the same build in both.

See [Unity Catalog and environments](3-unity-catalog-and-environments.md).

</details>

### 3. Build and deploy

1. `databricks clusters spark-versions`: which Spark and Scala does `18.x-scala2.13` ship?
2. In `build.sbt`, check that `spark-sql` is `% Provided` and is the cluster’s version.
3. `sbt test` (16 tests) and `sbt package`; then `jar tf target/cloud-claims-1.0.4.jar`. How many `org/apache/spark` entries are there?
4. `bash infra/30-deploy.sh dev`; run it again. What does it upload the second time?
5. *(Paid, about $0.05)* `bash ops/runjob.sh dev`, then read the `done` lines in the driver log on the `ops.logs` volume.

<details markdown="1"><summary>Show the answer</summary>

1. Spark 4.1.0 and Scala 2.13.
2. `spark-sql` has version 4.1.0 and is marked `Provided`.
3. There are 0 entries of Spark, because the cluster brings its own.
4. The second time, no landing files are uploaded. Only the JAR and the job definition are written again.
5. For each day, valid + quarantined = read.

See [Compute, runtimes and the build](4-compute-runtimes-and-the-build.md) and [Deploying the Scala JAR](5-deploying-the-scala-jar.md).

</details>

### 4. Query, publish, measure

1. `bash ops/sql.sh "DESCRIBE HISTORY claims_prod.silver.claims"`: find the re-run of day 3.
2. Compare dev and prod silver: row counts and the sum of amounts.
3. Read the `to_sql` log line: do gold and Azure SQL agree on rows and total paid?
4. From the bench logs, which single change made the biggest difference to the write speed?

<details markdown="1"><summary>Show the answer</summary>

1. It is version 5: a `MERGE` with 0 rows inserted and 0 updated.
2. Both have 742,290 rows and the amount 928,188,574.28.
3. Yes: 68,370 rows and $463,799,936.46 on both sides.
4. No single change made it fast. Four connections alone were about twice as fast. Bulk copy with larger batches alone helped only a little. Together, they were about 50 times faster.

See [Tables, SQL and notebooks](6-tables-sql-and-notebooks.md) and [Azure SQL over JDBC](7-azure-sql-over-jdbc.md).

</details>

## Independent exercises

### A. A quality gate

A job that quarantined a third of its input finished green. Write `QualityGate.check(read, quarantined, maxShare)` returning `Right` or `Left(message)`, as a pure function with ScalaTest tests. Check it against the real counts: run 2, day 1 (2,926 of 300,000) must pass a 2% gate; run 1, day 1 (98,292 of 300,000) must fail it. Refuse impossible counts (negative, or more quarantined than read).

<details markdown="1"><summary>Show the answer</summary>

Copy `QualityGate.scala` to `src/main/scala/cloud/` and `QualityGateSpec.scala` to `src/test/scala/cloud/`, then `sbt "testOnly cloud.QualityGateSpec"`:

```
QualityGateSpec:

- run 2, day 1 (2,926 of 300,000 quarantined) passes a 2% gate
- run 1, day 1 (98,292 of 300,000: the generator bug) fails it
- exactly at the limit passes; an empty day passes
- impossible counts are refused, not silently accepted
Tests: succeeded 4, failed 0, canceled 0, ignored 0, pending 0

```
To use it, call it in `CloudPipeline` right after the reconciliation `require` and throw on `Left`: the task then fails and the job stops red. (Not deployed in this chapter.)

</details>

### B. SQL on the warehouse

1. The five members with the highest total paid in prod, over all months, from `gold.member_month`.
2. One query proving dev and prod hold the same number of rows in each of the four pipeline tables.

<details markdown="1"><summary>Show the answer</summary>

Run each statement in `queries.sql` with `bash ops/sql.sh "<statement>"`. B1 returned M06237 (49 claims, 50,895.14 paid) first. B2 returned equal counts in dev and prod for all four tables (bronze 900,000; silver 742,290). The full outputs are shown in this chapter.

</details>

### C. What would it cost to run daily?

From the table “Where the time went: six real job runs” and the list prices in the first lesson, compute the cost of each run (cluster minutes × (VM price + DBUs × Jobs price)). Then estimate a month of daily production runs, each processing one day of input and paying the cluster start each time. State clearly that this is an estimate.

<details markdown="1"><summary>Show the answer</summary>

`python3 solutions/cost_estimate.py`:

```
prod job, 3 days of input: 6.1 min = $0.053 per run
one day of input per run (cluster start paid each time): ~3.3 min = $0.029 per run
every day for 30 days: $0.86 a month  (+ storage, + any SQL warehouse use)

```
This is an estimate from list prices. The bill in Azure Cost Management is the authority.

</details>
