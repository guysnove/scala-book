---
chapter: 27
lesson: 5
---

# Masking and de-identification

## A mask is a SQL function

{{code 27/claims-governance/src/main/scala/gov/Sql.scala 9-19}}

A mask is a SQL function that receives the real value and returns what the current reader may see. Ours all start from one condition: is the current user the owner? Only the owner, the pipeline identity, sees raw values. Everyone else gets a reduced value. A phone number keeps its last four digits, enough to confirm a caller, not to call them.

A name becomes three stars. A birth date becomes 1 January of the same year; a ZIP code keeps three digits. And the row filter: a function that returns true for rows the reader may see. Restricted members are visible only to the owner. Unity Catalog applies masks and filters to every query, from every tool: SQL, notebooks, Spark jobs, BI tools. No tool can go around them.

## The same rows, as the engineer

{{output 27-034}}

The same three members as before, now read as the engineer. Names are stars. Birth dates are generalized to the year; ZIP codes to three digits. Phones keep the last four digits; emails keep the domain. The plan, which isn’t personal, is untouched. The engineer can still debug a join or a count, without seeing who anyone is.

## The row filter, counted

{{output 27-035}}

The owner sees all 20,000 members, and 199 of them are restricted.

## The same count, as the engineer

{{output 27-036}}

The engineer sees 19,801: the restricted members simply aren’t there. No error, no hint that they exist.

## Masks inside a Spark job

{{output 27-037}}

A Scala job of ours, the scanner for sensitive data, reads the masked members table on a job cluster. That worked, and the driver log shows how: each masked read was handed to Databricks’ remote data filtering service, which applies the mask and the filter outside our cluster. A cluster we control can’t be trusted to apply a mask on itself; so it doesn’t.

## Hide it, or build a new table

| Masking | Pseudonyms and de-identification |
|---|---|
| the stored data does not change | a new data set is made |
| the reader sees a reduced value | identifiers are replaced or removed |
| decided for each reader, when the query runs | fit for more people |
| the owner still sees everything | the reader can’t undo it |

Masking is one tool. The stored data doesn’t change; each reader sees a reduced value, decided at query time. It’s ideal for people inside the platform who need some access. For wider audiences, we produce a new data set instead, where identifiers are replaced or removed before anyone sees it. That’s our analysts’ share. Two techniques: keyed pseudonyms for member-level data, and aggregation with small cell suppression.

## A code in place of the member

{{code 27/claims-governance/src/main/scala/gov/Detect.scala 34-42}}

A pseudonym replaces the member ID with a code. Why not simply use a hash? Because our member IDs have only 20,000 possible values. Anyone can hash all 20,000 and look the answer up in a second. A keyed hash, HMAC SHA-256, mixes in a secret key: without the key, nobody can compute or reverse it.

The same ID always gives the same pseudonym, so analysts can still follow one member across months. And the small cell rule. In aggregate outputs, a group of fewer than 11 people is suppressed. That’s the threshold CMS uses for its public use files, and we’ve adopted it as our standard.

## A Scala job builds the share

{{code 27/claims-governance/src/main/scala/gov/GovJobs.scala 65-82}}

The key arrives as a Spark configuration value, which comes from a secret scope. A later lesson shows where it is stored. It’s never logged. The member-level share replaces member ID with the pseudonym. The aggregate share counts members per paid band and month, and nulls out any cell with fewer than 11 members, marking it as suppressed.

## What the job reported

{{output 27-041}}

The job reported 68,370 member month rows, and 18 cells in the aggregate. Zero suppressed: with 20,000 members, every cell had at least 11. One cell, members with no paid claims in September, had exactly 11: right at the threshold, and kept. The rule is there for the day someone asks for a finer breakdown.

## The share for each member

{{output 27-042}}

This share has member keys instead of member IDs, with months, claims and paid amounts. The same member always has the same key.

## A review finds our own mistake

While preparing this chapter, a review of our own design found a mistake. We had called the member-level table `member_month_deid`, classified it “internal”, and given it to the analysts. But under HIPAA’s Safe Harbor method, it is not de-identified: Safe Harbor allows a re-identification code only if it isn’t derived from information about the individual, and ours is derived from the member ID, even if it’s keyed.

So it’s pseudonymized: much safer than raw IDs, but still personal data. Calling it de-identified would need an expert’s determination. The name promised too much, and the level followed the name. The next steps show how the mistake was repaired.

## 1. Change the level, and the test fails

{{output 27-044}}

Step 1: reclassify the table as confidential, in the policy. The tests run, and the rule we wrote earlier fires: the analyst can read a confidential table. The other rule tests fail too, because each one now sees this violation as well as its own. The policy refuses to compile into SQL until it’s fixed.

## 2. Give less access, and the tests pass

{{output 27-045}}

Step 2: the analyst gets the aggregate table only, not the whole share schema. All eight tests pass. (A ninth test, for the exception of `member_id`, was added later.)

## 3. Apply it, and look for drift

{{output 27-046}}

Step 3: apply the policy. But applying only ever grants; it never takes anything away. So a drift check compares the grants the policy wants with the grants Unity Catalog actually holds. 16 wanted, 17 held: one extra. The old schema-wide SELECT on share, which still let the analyst read the pseudonymized table.

## 4. Take the extra right away

{{output 27-047}}

Step 4: with `--fix`, the script takes the right away, and then the check finds no drift. Drift detection catches grants left over from an old policy, and grants someone made by hand. It now runs after every apply.

## The analyst, after the repair

{{output 27-048}}

The proof: for the analyst, the pseudonymized table is now refused. The aggregate share still works. A design mistake, found by a review, fixed in code, enforced by a test, and cleaned up by drift detection.
