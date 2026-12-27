---
chapter: 25
lesson: 1
---

# What to test in a pipeline

## The pipeline that we test

{{diagram 25-002}}

A payer receives claim files every day: `claim_id`, version, member, service date, amount, status, and when it was last updated. Each day’s files are appended to a bronze Delta table exactly as received. Then every row is parsed and checked against eight rules: missing `claim_id`, bad version, missing member, impossible or future service date, bad amount, unknown status, bad timestamp.

A row that breaks any rule goes to quarantine, with the list of rules it broke. Valid rows are reduced to the latest version of each claim and MERGEd into silver, so that a rerun of a day changes nothing. And gold is recomputed: claims and paid amount per member per month. Small, but it has every kind of logic that goes wrong in real pipelines.

## Silent mistakes

Why do pipelines need tests more than most code? Because when a web page breaks, someone sees an error. When a pipeline breaks, it usually succeeds. The job finishes green, and writes wrong numbers that someone trusts. Data bugs are silent. A join that drops rows, a column the producer renamed, a duplicate that counts twice, a tie broken differently on a different day. They surface weeks later, in a report, a payment, or an audit, and by then the bad data has spread into every table downstream. Tests are how we find them before production does.

## Kinds of tests

| Kind | What it checks | How fast | In this chapter |
|---|---|---|---|
| unit | one function, with tiny rows written by hand | milliseconds | `ParseSpec`, `ValidateSpec`, `LatestSpec`, `GoldSpec` |
| contract | files and tables keep the agreed form | milliseconds | `ContractSpec` |
| property | rules that must hold for any input | 1 second | `PropertySpec` |
| streaming | the same rules, batch after batch | 15 seconds | `StreamingSpec` |
| integration | the real pipeline, day after day | 30 seconds | `PipelineSpec` |
| regression | the result, compared with an approved one | 30 seconds | `RegressionSpec` |

The kinds of tests we’ll write. Unit tests check one transformation, on a few rows written in the test, in milliseconds. Contract and schema tests check that the files we receive and the tables we produce keep the shape everyone agreed on. Property tests check rules that must hold for any input, on many generated datasets. Streaming tests run the rules across micro batches.

Data quality tests make assertions about a whole output table. Integration and incremental tests run the real pipeline, on real Delta tables, day after day. And regression tests compare the final output with output someone approved. The higher in this table, the faster and more precise; the lower, the more realistic. A good suite has many of the first and a few of the last.

## Code that can be tested

| Decision | Why |
|---|---|
| the logic is functions: DataFrame in, DataFrame out | a test can call them without files |
| reading and writing happen only at the edges | the functions in the middle stay pure |
| “today” is a parameter | the test gives the same answer tomorrow |
| bad data never throws an exception | one bad row must not stop a million good ones |

Before any test: code has to be testable. Four choices in our pipeline make it so. First, the logic lives in small functions, data frame in, data frame out, with no reading, writing or session inside. Second, input and output stay at the edges, in one run function that calls the logic. Tests can call the logic directly, on rows they make up.

Third, anything that changes by itself is a parameter. The rule “service date in the future” needs today’s date; we pass it in, so the test gives the same answer tomorrow. And fourth, parsing never throws: a bad value becomes null, and a rule reports it. One bad row must not stop a million good ones.
