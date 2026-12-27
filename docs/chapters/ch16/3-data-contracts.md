---
chapter: 16
lesson: 3
---

# Data contracts

## With and without a contract

| Without | With a data contract |
|---|---|
| the producer changes the name of a field | the schema and the rules are written down, with a version |
| others find out when their reports break | changes are checked before the release |
| nobody knows whom to call | an owner, the users and the service level are named |
| everyone writes their own checks, each a little different | one file, readable by programs, drives the checks |

Data contracts. Without one, the producer changes a field name in a release, and consumers find out when their reports break, and nobody quite knows whose job it is to fix it. Every consumer writes its own checks, all slightly different. A data contract is an agreement between the producer of a dataset and its consumers, written down and versioned like code. The schema and rules; a check of every change for compatibility before it’s released; a named owner, consumers and service level; and because it’s machine readable, the same file drives validation.

## The contract is a file

{{code 16/data-quality/contracts/claims.v1.json 3-30}}

Our contract is a JSON file in the repository: `contracts/claims.v1.json`. It starts with metadata: name, version 1.0.0, a description, the owner, the claims platform team, the consumers, finance reporting and care quality, and the primary key. Then the fields. For each: a name, a type, whether it’s required, and optional expectations: a pattern, a regular expression the value must match, like CL and seven digits; a list of allowed values, for status; a minimum, for amounts. And references: `member_id` must exist in the members reference table. That’s referential integrity, written into the contract.

{{code 16/data-quality/contracts/claims.v1.json 31-36}}

Then rules across fields, as SQL expressions, each with a dimension and a severity. Paid no more than allowed; allowed no more than billed; denied pays nothing; the service date not after the batch date. These are errors. Received after service is a warning: suspicious, but the row is kept. Then dataset checks, measured on the whole batch, each with thresholds.

`member_id` complete: warn below 99.9%, fail below 99. Claim ids unique; providers known; volume between 15,000 and 30,000 rows; freshness, the newest record less than 72 hours old; and the overall valid rate. And the service level: delivered every day by 6:00 UTC. A contract says what we can expect; the framework measures whether we got it.

## Three levels of checks

|  | Looks at | Result | Example |
|---|---|---|---|
| schema check | the columns | a breaking change rejects the whole batch | `member_id` is missing |
| row rule, error | each row | the row goes to quarantine, with the name of the rule | paid ≤ allowed |
| row rule, warning | each row | the row stays, with a warning that is counted | received ≥ service date |
| check of the batch | all rows together | PASS, WARN or FAIL, by thresholds | `member_id` is filled in at least 99% of rows |
| gate | all checks | one FAIL: the batch is held. WARN: published, with a message | batch 2 was held |

So the contract defines three levels of checking. Row rules look at one row at a time. An error sends the row to quarantine; a warning keeps it, and counts it. Dataset checks look at the batch as a whole, and compare a metric with thresholds: pass, warn, or fail. A few bad rows are normal; a batch where 1% of members are missing is not. The quality gate combines the checks: any fail holds the batch back. And before all that, the schema check: if the batch doesn’t have the agreed shape, nothing else can run, so the whole batch is rejected.
