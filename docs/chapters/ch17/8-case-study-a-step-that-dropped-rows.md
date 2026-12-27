---
chapter: 17
lesson: 8
---

# Case study: a step that dropped rows

## October 2020 again: what would have helped?

You met this case in Chapter 12: in early October 2020, Public Health England announced that 15,841 positive COVID test results, from 25 September to 2 October, had been left out of the reported daily cases. Its statement said some files of test results had exceeded the maximum file size the data load process could handle.

The rows that didn’t fit were not loaded, and nothing flagged it at the time. The missing cases were passed to contact tracing, large files were then split, and an end-to-end review began. Press reports attributed the limit to the old spreadsheet file format used in one step, which holds about 65,000 rows.

| Compare the counts | Keep the raw input | Repeat safely |
|---|---|---|
| rows in the file = rows in bronze = silver + duplicates. A file that was cut off breaks this on the first day. | With the files in bronze, the repair is a new run for some dates, not a search for lost data. | Steps by date that can run twice: run 25 September to 2 October again. |

What would this chapter’s patterns have added? First, reconciliation between layers: rows in the file, rows in bronze, rows in silver. A load that silently drops rows breaks that equation on the first day, not a week later. Second, keep the raw input. If the original files are kept, as bronze, recovery is a reprocessing job, not a search for lost data.

Third, safe reprocessing: with idempotent steps by date, you re-run the affected range, and gold recomputes exactly those dates, nothing more. And a general lesson: every tool in a pipeline has limits, on file size, rows, memory or time. Find them, and test what happens at the limit, before your data reaches it.
