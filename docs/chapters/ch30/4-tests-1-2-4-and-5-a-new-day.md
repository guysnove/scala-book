---
chapter: 30
lesson: 4
---

# Tests 1, 2, 4 and 5: a new day

## Day 6, and two failures that nobody planned

{{output 30-021}}

This is the daily job for 6 November, in dev. The gzipped clearinghouse file and the portal’s JSON file had landed. And look at the first attempts. Enrollment and ingest both failed before running a single line of code, after almost three minutes waiting for a cluster. Enrollment has a retry, and its second attempt succeeded. Ingest has none. The first repair failed again, differently. The second repair, on a fixed version, succeeded. Two different failures, both real. The next output shows the reasons.

## The reasons

{{output 30-022}}

In the first case, Azure refused to create the machine. Quota exceeded: this subscription may use four CPU cores in the region, and four were in use, by QA’s deployment run, which was running at the same moment. A free subscription has room for exactly one cluster at a time. That’s capacity planning, learned the hard way: our CI and our daily job compete for the same four cores.

In the second case, there was room again, but the ingest step couldn’t open the storage account. The first version listed and fingerprinted files with Hadoop’s file system API. On a Unity Catalog cluster, only Spark’s own readers receive the storage credentials; that API gets none. Tests passed locally, because a laptop has no Unity Catalog. Only the real cloud found it.

## Two failures, two different repairs

| The quota: a problem of capacity | The credentials: a bug |
|---|---|
| nothing is wrong with the code | trying again fails in the same way |
| a little later, a retry succeeds | the code was changed: Spark’s own reader for files |
| the retry of the enrollment task did that | a new version, 2.0.1, never 2.0.0 again |
| for good: one cluster at a time, or a higher limit | through CI to dev and QA, then repair the run |

Two failures that look alike in a run list, and need opposite answers. The quota was a capacity problem: nothing wrong with the code, and a retry a little later succeeds. That’s exactly what the enrollment task’s retry did. The credentials failure was a bug: retrying fails identically. It needed a code fix, the reader for binary files from the first lesson, released as 2.0.1 through CI to dev and QA. Then the failed run was repaired, passing the day explicitly, as Chapter 29 taught us.

## Test 1: new files

{{output 30-024}}

The file log shows both files loaded: 300,000 rows from the compressed CSV, 2,003 from the portal’s JSON, each with its fingerprint. And bronze has both, each row labeled with its source system and its file.

## Test 2: an invalid record

{{output 30-025}}

The portal sent claim `C90000001` with a negative amount. It is in quarantine, with the rule it broke, bad amount, and the file it came from. The rest of the file loaded normally: one bad record never stops the good ones.

## Test 4: an updated transaction

{{output 30-026}}

Claim C00000123 was loaded on 1 November, version 1, with $1,140.86. The portal sent version 9, corrected to $777.77. Silver holds version 9, the latest. And the history table holds both versions, with the day each one arrived. Nothing was lost.

## Test 5: a late-arriving record

{{output 30-027}}

Claim `C90000002` is for care on 15 August, but it was sent on 6 November. It is in silver with its real service date, so every report counts it in August, where it belongs, not in November when it arrived. Because gold is recomputed from silver, August’s totals simply grew.

## How each day went

{{output 30-028}}

The table `gold.ops_daily` shows the day at a glance: rows read, files loaded, duplicates, rejected files, quarantine rate. Late arrivals: about 60,000 rows a day, 20% of claims, had care more than 60 days earlier. That’s normal for this feed, and exactly the kind of number to watch: exercise B turns it into an alert.
