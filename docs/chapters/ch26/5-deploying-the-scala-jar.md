---
chapter: 26
lesson: 5
---

# Deploying the Scala JAR

## How a JAR runs on Databricks

{{diagram 26-026}}

We build the JAR, and copy it into a Unity Catalog volume, where it’s governed like data. A job definition lists tasks; each task names a main class, its parameters, and the JAR. When the job runs, Databricks creates the job cluster, attaches the JAR to it, and calls `main` on the driver. Our code asks for the session the cluster already has, does its work, writes Delta tables, and prints to standard out, which Databricks delivers to a log volume. When the last task finishes, the cluster is deleted.

## The edges of the pipeline

{{code 26/cloud-claims/src/main/scala/cloud/CloudPipeline.scala 6-36}}

This is the class of the pipeline. Its transform functions are copied from Chapter 25: what changed are the edges. Input: CSV files in ADLS, through the external location. The name of each row’s file comes from the hidden column `_metadata.file_name`. Older code uses the function `input_file_name()`, but Databricks no longer supports it from Runtime 17.3 on. Output: Unity Catalog tables with three-part names. The catalog is a parameter, so one JAR serves dev and prod. Reading: a path pattern for the day’s files. If none match, Spark throws an `AnalysisException` with `PATH_NOT_FOUND`, which we turn into a clear message: fail loudly, as in Chapter 25. Bronze: written with `replaceWhere` on the load day. A rerun replaces that day’s rows instead of appending them again, so every table is now idempotent, bronze included.

## MERGE, gold, and a check that can fail the job

{{code 26/cloud-claims/src/main/scala/cloud/CloudPipeline.scala 31-58}}

First, the check. It compares three numbers that are counted separately: the rows that landed in bronze, the valid rows, and the rows that are really in the quarantine table. If they don’t agree, the job stops here, and silver has not been touched.

| | Landed | Valid | Quarantined | Result |
|---|---|---|---|---|
| one row got lost, counted separately | 100 | 95 | 4 | 99 of 100: stop |
| the same, with “valid = landed − quarantined” | 100 | 96 | 4 | 100 of 100: everything looks fine |

The second line is how the first version of this program worked. It could never fail, because it calculated the missing number from the other two.

Silver uses `MERGE INTO`, written in SQL rather than with the Delta library, because on Databricks Delta is part of the runtime; the same rule as Chapter 25: update only when the incoming version is newer, or the same version updated later. After the merge, one more question: is every valid claim of this day really in silver? Then gold is calculated again. If any check fails, the task fails, and so does the job.

Counting has a limit. If one row is lost and another one is counted twice, the sum is still right. And if the sender forgets half of the file, everything we received is accounted for. For that, ask the sender for a small list with each delivery: how many rows, and what total.

## The main method, without a master

{{code 26/cloud-claims/src/main/scala/cloud/CloudPipeline.scala 60-75}}

`main` calls `SparkSession.builder().getOrCreate()` with no master and no configuration: on Databricks, the session belongs to the cluster, and a JAR must not create its own. Locally in earlier chapters we set the master to `local`. Here, that would be a bug. At the end, one row per run appended to the run log table: counts, timings, the Spark version. Logs on disk disappear with the cluster; a table stays.

## The job is code too

{{code 26/cloud-claims/jobs/render.py 36-54}}

A small Python script renders the Jobs API JSON for an environment. The job cluster: runtime 18 LTS, one D4ds_v5, zero workers: a single-node cluster, because the free subscription allows four cores in total. The SQL password is not in this file. The value is only a reference to a Databricks secret.

It is resolved on the cluster, and redacted in logs. Dedicated access mode, for our service principal: the cluster runs only as that identity, which Unity Catalog requires for this kind of compute running a JAR. And cluster logs are delivered to a volume, so we can read them after the cluster is gone.

## Seven tasks, one after another

{{code 26/cloud-claims/jobs/render.py 11-32}}

Each task names a main class, parameters, and the JAR in the environment’s volume, and depends on the one before. A job run id goes into each run id, so a log line leads back to its run. The tasks: `Probe` comes first, then days 1, 2 and 3. Then day 3 runs again on purpose, to prove that this changes nothing.

## Deploy to dev

<p class="earlier">The output below is from the original run in December 2026. The code was improved afterwards, and the new version was tested on one computer, not again in Azure.</p>

{{output 26-032}}

The landing files are already there, so nothing is uploaded. The JAR, version 1.0.4, is copied to the volume, next to every earlier version. The notebook, which comes in the next lesson, is imported to the workspace. Then the job is updated to this definition. It has seven tasks, with the notebook and the Azure SQL publish both after the rerun.

## The first run

{{output 26-033}}

The probe waited more than 10 minutes for its cluster: 623 seconds of setup, the time to find and start a machine. Then every task succeeded, each day in about 40 seconds, and the publish to Azure SQL took four and a half minutes. Everything green. But green doesn’t mean right.

## Green, but look at the quarantine

| Day | Read | Valid | Quarantined | Silver | Gold | Time |
|---|---|---|---|---|---|---|
| 2026-11-01 | 300,000 | 201,708 | 98,292 | 201,313 | 42,908 | 40.6 s |
| 2026-11-02 | 300,000 | 205,356 | 94,644 | 370,962 | 47,692 | 32.1 s |
| 2026-11-03 | 300,000 | 209,321 | 90,679 | 542,466 | 52,370 | 27.6 s |
| 2026-11-03 (re-run) | 300,000 | 209,321 | 90,679 | 542,466 | 52,370 | 24.6 s |

This is the run log of that first run. Each day has 300,000 rows, and between 90,000 and 98,000 of them went to the quarantine. That is a third of every file. We planted errors in about one percent of rows. And the rerun of day 3: identical counts, so idempotence works. But a third of the data being rejected is a finding, not a success.

## Ask the quarantine table why

{{output 26-035}}

The quarantine table can answer: which rule did these rows break? 96,000 of them on day 1: future service date. The others, about 500 each, are exactly the errors we planted. The cause was our own data generator: it gave claims service dates up to the end of November, in a file that arrived on the first. The pipeline was right to refuse them. We fixed the generator: care happens before the claim arrives. This is why the quarantine keeps the list of broken rules: the diagnosis took one query.

## The second run, with better data

| Day | Read | Valid | Quarantined | Silver | Gold | Time |
|---|---|---|---|---|---|---|
| 2026-11-01 | 300,000 | 297,074 | 2,926 | 296,473 | 58,700 | 43.8 s |
| 2026-11-02 | 300,000 | 297,063 | 2,937 | 519,267 | 63,208 | 29.9 s |
| 2026-11-03 | 300,000 | 296,995 | 3,005 | 742,290 | 68,370 | 30.4 s |
| 2026-11-03 (re-run) | 300,000 | 296,995 | 3,005 | 742,290 | 68,370 | 24.9 s |

<p class="earlier">These numbers are from the run on Azure in December 2026. The rule for conflicting copies was added later. The new code has not run on Azure again, but it has run on a computer with the same files: on 2 and 3 November, it sends 2 more rows a day to quarantine, 2,939 and 3,007. The number of rows in silver and gold is the same.</p>

The second run used the corrected files. About 3,000 rows a day were quarantined: one percent, as planted. Silver grows to 742,290 claims, because later days contain new versions of earlier claims. And the rerun of day 3: identical. Valid plus quarantined equals read, on every line.
