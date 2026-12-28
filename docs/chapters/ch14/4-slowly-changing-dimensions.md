---
chapter: 14
lesson: 4
---

# Slowly changing dimensions

## What if an attribute changes?

| Type | What happens | History? | For example |
|---|---|---|---|
| 0 | never change it | only the first value | date of birth |
| 1 | overwrite it | no | a typing mistake in a name |
| 2 | close the row, and add a new version | all of it | plan, region, network |
| 3 | keep the previous value in an extra column | one step | one planned reorganization |

Members change plan and move house. When a dimension attribute changes, what should the warehouse do? These are called slowly changing dimensions, and the options have numbers. Type zero: never change it. Type one: overwrite it. No history. Right for corrections: if a clinic’s name had a typo, every report should show the corrected name, including old ones.

Type two: keep history. Close the current row and add a new version. Right when the old value matters: a claim made under the bronze plan should count as bronze, even after the member upgrades. Type three keeps just the previous value in an extra column; it’s rarer.

## Type 2, step by step

{{sim scd}}

These rows are from our warehouse. Member 46 in the East region, with surrogate key 46 valid from 1 January 2025, forever. On 7 September 2026 they move North. The current row is closed: valid until the day before. And a new version is added, with a new surrogate key, 8,010.

When we load facts, each claim gets the surrogate key of the version in force on its service date: March goes to 46, October to 8,010. That’s why warehouses need surrogate keys: the business key, M00046, is no longer unique in the dimension, but each version has its own key. History is kept, and queries stay simple joins.

## Both types as functions

{{code 14/claims-warehouse/src/main/scala/dw/Scd.scala 1-31}}

`Scd.scala` holds both types as reusable functions on Delta tables. Type 1 is a single MERGE: when the business key matches and any of the columns is distinct from the new value, overwrite it, in every version. IS DISTINCT FROM means “not equal”, but it can handle null: two nulls are not distinct, and a null and a value are distinct. Type 2 begins by finding the real changes. Join the incoming changes to the current versions, and keep only those that are newer and actually change a value. A change to the plan the member already has is not a change.

{{code 14/claims-warehouse/src/main/scala/dw/Scd.scala 32-59}}

Then comes a well-known trick: prepare each change twice. Once with a merge key, the `member_id`, which will match the current row; once with a null merge key, which can never match. Then one MERGE does both jobs in one transaction. The rows that match the current version close it: is current false, effective to the day before. The rows with the null key don’t match, so they’re inserted as the new current version. The identity column gives each new version its own surrogate key.

{{output 14-033}}

`ScdDemo`: three members, one version each. Member 2’s name has a typo. Type 1 fixed the typo: one row overwritten. Type 2 received two plan changes: member 1 to gold from July, and member 3 to gold, which it already was. Result: one version closed, one added. The change that changes nothing was ignored. After: member 1 has two versions, bronze until 30 June, gold from 1 July, with a new surrogate key, 4. Member 2’s name was fixed in place, and member 3 is untouched.

{{output 14-034}}

Running the same changes again: zero closed, zero added. Idempotent, so a failed load can safely be re-run. And the as of lookup that the fact load uses: on 10 March, member 1 was version 1, bronze; on 20 August, version 4, gold.
