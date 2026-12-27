---
chapter: 29
lesson: 6
---

# Incident 2: retries and repair

## When does it help to try again?

<div class="cards"><div><h4>Retry: for blips</h4><p>A network hiccup, a busy cloud API. Try again, a little later, a few times at most.</p></div><div><h4>Don’t retry: for causes</h4><p>A missing file, bad data, a bug. Trying again gives the same answer, later.</p></div><div><h4>Back off</h4><p>Wait longer each time, so retries don’t add load to a struggling system.</p></div><div><h4>Only if it’s safe</h4><p>A retry repeats the work: every write must be idempotent.</p></div></div>

Trying again is safe here, because every write can run twice: bronze and quarantine replace the day, silver merges, and gold is calculated again.

## Our retry, and the day

{{code 29/claims-platform/databricks.yml 124-137}}

Our load task retries once, at least two minutes after the failed attempt, and not after a timeout. The comment was corrected after this incident. You will soon see why. The day comes from the job parameter. Remember that it has a default.

## The plan of the second incident

The second incident is the most common one in data engineering: the file is late. The daily run for 5 November starts, and the file isn’t there. We started the run before uploading the file, for real, in dev.

## Every try

{{output 29-046}}

The first load attempt waited 411 seconds for its cluster, nearly seven minutes, then failed in 46: no input files for 5 November. Then the retry. We asked for at least two minutes between attempts. It started one second later. Why? Databricks counts that interval from the start of the failed attempt, not its end, as its documentation says.

The first try had started 7 minutes earlier, so the retry was already overdue. Our comment in the job file was wrong, and is now fixed. Of course, the retry failed too: no amount of retrying creates a file. Then the monitor ran, because it runs when all is done, and failed the run.

## The data is old

{{output 29-047}}

Freshness is critical. The latest day loaded is the fourth; the fifth should be. The data is stale, and the people who use it should be told. The runbook for stale data: is the file in landing? No. So contact the sender, and wait.

## The file arrives: repair the run

{{output 29-048}}

Three minutes later, the file arrives. Instead of starting a whole new run, we repair the failed one: only the failed tasks run again, the load and the monitor. And both succeed. Everything is green. Is it done? Look at the driver log of the repaired load: it says 4 November. The repair didn’t use the day the run was started with. It used the job parameter’s default. It loaded day 4 again, and the monitor checked day 4, so of course everything was OK. Day 5 was still missing, behind a green run.

## Repair again, with the day

{{output 29-049}}

Databricks’ repair accepts job parameters, and its documentation says a repair uses the job’s current settings. So the second repair passes the day explicitly. Now the load’s log says 5 November.

## Day 5 is there

{{output 29-050}}

The health table tells the whole story of day 5: freshness critical at first; then every check OK, including silver against the file. 20 minutes and 32 seconds from the scheduled start to verified data.

## What the second incident taught

- Retries handle blips; detection handles causes
- The retry interval counts from the failed attempt’s start
- A green run isn’t proof: verify the day, not the run
- Idempotency turned a wrong-day load into a non-event
- Actions: pass job_parameters on repair; remove the default day (exercise C)

Retries handle blips; detection handles causes. Read the documentation of your retry settings: the interval counted from the start surprised us. A green run is not proof. Verify the day, not the run: the structured log’s day field and the health rows per day are what exposed it. And idempotency turned loading the wrong day into no problem at all: day 4 loaded a third time, identical. The actions: the runbooks now say to pass the day on every repair, and to remove the default day, so a run without one fails immediately. One of the exercises does that.
