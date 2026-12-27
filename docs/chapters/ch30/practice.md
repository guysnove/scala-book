---
chapter: 30
---

# Practice for chapter 30


One daily run costs about $0.04, and so does the complete rebuild. The three independent exercises need only your computer. The answers come from real runs.
{ .lead }

## Guided exercises

### 1. Sources and ingestion

Read `platform.Sources` and `platform.FileTracker`. Run `sbt "testOnly platform.FileTrackerSpec"`. Make the day-6 files (`MakeData --gzip`, `MakePortal`), upload them to `landing/claims/` and `landing/portal/`, then run `claims-daily-dev` with `day=2026-11-06`. Read `ops.file_log`.

The lessons of this chapter show this step by step, with the real results.

### 2. History and gold

Run `ops/seed_enrollment.sh initial`, then `changed`. After day 7, query `silver.member_plans` for a member who moved, and `gold.paid_by_plan_month`.

The lessons of this chapter show this step by step, with the real results.

### 3. The ten tests

Repeat scenarios 1–8. Verify each one with a query on the tables, not with the color of the run.

The lessons of this chapter show this step by step, with the real results.

### 4. Measure, then release

Run `sbt 'set Test / javaOptions += "-Xmx6g"' "Test/runMain platform.Perf --files=…"`. Then release a version to production (GitHub release `vX.Y.Z`, then approve).

The lessons of this chapter show this step by step, with the real results.

## Independent exercises

### A. A third sender

A TPA sends pipe-delimited files `tpa_<day>.psv`. Add the source and a test; the header check must use the source’s delimiter.

<details markdown="1"><summary>Show the answer</summary>

`solutions.TpaSource`: one `Source` entry with `options = Map("header" -> "true", "sep" -> "|")`. The header check splits on the source’s `sep`. `Ingest.read` loads the file into the bronze shape with `source_system = tpa`, with no new reader.

</details>

### B. A late-arrival alert

A WARNING when more than 30% of a day’s rows had care more than 60 days before arrival. Test it with day 6’s real numbers.

- **C · Which plan, on which day?** A function that returns a member’s plan on a date, from `silver.member_plans`. Test it with M00032 on 1 and 8 November.

<details markdown="1"><summary>Show the answer</summary>

`solutions.LateCheck`: the rate is `late / rows`, with a WARNING above 30%. Day 6: 59,888 of 302,003 rows, or 19.8%, which is OK. 120,000 of 300,000 is a WARNING.

</details>
