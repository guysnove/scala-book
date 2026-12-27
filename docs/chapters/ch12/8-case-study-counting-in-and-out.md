---
chapter: 12
lesson: 8
---

# Case study: counting in and out

## October 2020: 15,841 missing results

In autumn 2020, test results from laboratories in England were collected as files and loaded into central systems for reporting and contact tracing. Between 25 September and 2 October, 15,841 positive results never made it into the daily figures. Public Health England said some files exceeded the maximum file size that the process could load.

Press reports explained that the data passed through a spreadsheet format with a limit of about 65,000 rows; that detail comes from news coverage, not the official statement. The missing results were found days later, and passed to contact tracing, after people who should have been contacted had already been missed.

| Rows can vanish silently | Count in, count out | Make the gaps visible |
|---|---|---|
| a size limit, a wrong key, an inner join instead of a left join, a filter on null: no error, just fewer rows | the counts after every step must add up: 600,000 claims = 584,398 current + 15,602 without a valid version | anti joins for orphans, reasons for invalid rows, flags for unknown members |

The lesson for data pipelines. Rows can vanish without any error: a size limit, an inner join where a left join was needed, a filter that quietly drops nulls. So count what goes in and what comes out, and make the numbers reconcile. Ours do: 600,000 claims = 584,398 current, plus 15,602 with no valid version. Not one claim unaccounted for. And make the gaps visible: anti joins for orphans, reasons for invalid rows, flags for unknown members. In healthcare data especially, a missing row can be a missing person.
