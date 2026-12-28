---
chapter: 30
lesson: 5
---

# Tests 3, 6 and 7: failures

## Test 3: the same file, sent twice

{{output 30-029}}

The clearinghouse sent the file of 6 November again, under a new name, with the same bytes. We ran the day again. The file log tells the story: the original file, loaded again, because the same name is a rerun; and the copy, marked duplicate, zero rows, with the reason: same bytes as the original, already loaded. And silver is unchanged, to the cent: 991,624 claims, the same total amount. A duplicate file is harmless twice over: the fingerprint catches it, and even without that, the loads are idempotent.

## Test 6: a file cut off in transfer

{{output 30-030}}

This failure was planned. Day 7’s file arrived cut off halfway through the transfer. Validation read it to the end, hit the end of the compressed stream too early, and rejected it: “Unexpected end of ZLIB input stream”. Nothing reached bronze: this was the only claims file of the day, so there was nothing else to load. The ingest task failed the run, on purpose, and the monitor reported freshness critical.

## Try again, or repair?

<div class="cards"><div><h4>Automatic retry</h4><p>The same task again, after an interval. For blips: a busy cloud, a waking database.</p></div><div><h4>Repair</h4><p>Re-run only the failed tasks of a run, after a person fixed the cause. Pass the job parameters.</p></div></div>

There are two kinds. An automatic retry runs the same task again after an interval: right for blips, like the quota, or a database waking from pause; our enrollment task has one for exactly that reason. A repair reruns only the failed tasks of a run, after someone fixed the cause. Here, the cause is upstream: the clearinghouse must resend the file. No automatic retry would help.

## Test 7: the whole file, and a repaired run

{{output 30-032}}

The clearinghouse sent the complete file again. Meanwhile, the enrollment system had moved 2% of members to another plan. So the repair reran enrollment and ingest, and every task after them, with the day passed explicitly. Every task succeeded: the same run, now green, with its whole history visible.

## Day 7 is there

{{output 30-033}}

The file log holds both decisions for the same file name: rejected, with the reason, then loaded, 300,000 rows. And all seven monitor checks for day 7 are OK, including silver against the file.

## The history of the plans

{{output 30-034}}

399 rows were closed, one for each member who changed the plan. 20,000 rows are current. Member M00032: Medicaid until 6 November, Medicare Advantage from the seventh.

## Each claim with the right plan

{{output 30-035}}

So in gold, a claim of this member’s from early November counts under Medicaid, and one from the eighth would count under Medicare Advantage. August’s totals include our late arrival. Every claim has a plan: there’s no row for claims without one.
