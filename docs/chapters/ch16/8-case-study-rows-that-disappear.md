---
chapter: 16
lesson: 8
---

# Case study: rows that disappear

## A spreadsheet range, 2013

In 2010, two economists, Carmen Reinhart and Kenneth Rogoff, published a widely cited study of public debt and economic growth. In 2013 three researchers at the University of Massachusetts tried to reproduce it from the original spreadsheet. They reported several problems. One was a coding error: a formula averaging across countries covered the wrong range of rows, leaving five countries out.

Together with choices about which data to include and how to weight it, correcting the issues changed one headline average from -0.1% growth to +2.2%. Reinhart and Rogoff responded that the results were of a similar order of magnitude and defended their broader conclusions; that economic debate isn’t ours to settle. For us, the lesson is about data: count what goes in, and what is used.

## The checks that would have found it

| Count what you use | Say what you leave out | Make it repeatable |
|---|---|---|
| rows in = rows used + rows left out | never drop anything silently; report how many, and why | rules in code, tests, and stored results: anyone can check |

The checks we built in this chapter would have flagged it. Count what you use: rows in must equal rows used plus rows excluded. A range that silently skips five rows breaks that equation. Make exclusions explicit: never drop data silently; quarantine it with a reason, and report the counts. And make analysis reproducible: rules as code and contracts, tested automatically, with the data and logs kept, so anyone can re-run it. The error was found precisely because the original spreadsheet was shared. That’s a good outcome: reproducibility is what lets mistakes be found and fixed.
