---
chapter: 25
lesson: 7
---

# Case study: a limit nobody tested

## October 2020, a third time

You know this case from Chapters 12 and 17. Now look at it as a tester. Between 25 September and 2 October 2020, 15,841 positive COVID test results in England were left out of the daily figures, and reached contact tracing days late. Public Health England’s own statement: files containing positive test results exceeded the maximum file size that the automated data load could handle. Press reports, citing the BBC, give the mechanism.

Labs sent CSV files; the process loaded them through the old Excel xls format, which holds at most 65,536 rows. Each result used several rows, so roughly 1,400 cases fit, and the rest were silently cut off. The fix: split large files, and a full end-to-end review of the systems. Note what’s official and what’s reported: the file size limit is PHE’s statement; the Excel details come from the press.

| Count every load | Test the limit | Fail loudly | Agree on the format |
|---|---|---|---|
| rows read = rows loaded + rows rejected | a file that is larger than any before | cutting off without an error is the worst result | a spreadsheet format is not made for a pipeline |

What would have caught it? First, reconciliation on every load: rows read must equal rows loaded plus rows rejected. Our pipeline checks exactly that on every run, with three separate counts. “Separate” is the important word. An early version of our own code calculated the loaded rows as “read minus rejected”, and then checked that loaded plus rejected equals read. That is always true, even when a row is lost. A check that cannot fail is not a check. Second, test at the limits: a file larger than anything seen so far. Data volumes grow, and a limit nobody tests will be hit in production, on the busiest day.

Third, fail loudly. Silently truncating is the worst possible behavior; our pipeline refuses to run a day with no files rather than quietly writing nothing, and a test checks that too. And fourth, the format between systems is part of the contract, and tested on both sides, which is what our contract tests do for claim files.
