---
chapter: 27
lesson: 3
---

# Governance as code

## One source, tested and applied

{{diagram 27-011}}

We don’t build the controls by clicking, and not with a spreadsheet of who has what. The policy is Scala code: owners, levels, tags, masks, and access, in one file, reviewed like any other change. Rules check the policy, in unit tests: no direct identifier without a mask, no analyst access to member-level data, and so on. A renderer compiles the policy to Unity Catalog SQL, and a script applies it. Every statement is idempotent: run it twice, nothing changes. If someone changes access by hand, the next run puts it back.

## The words of the policy

{{code 27/claims-governance/src/main/scala/gov/Policy.scala 4-20}}

A `Level` is one of the four levels, each with its tag. A column, `Col`, can be marked as personal data, direct or quasi, and as health information, and can name a mask. A `Table` has a comment, a level, an owner, a steward and a retention period, its columns, and optionally a row filter and data quality checks. These are case classes, so the compiler checks that every field is there.

## One table, described once

{{code 27/claims-governance/src/main/scala/gov/Policy.scala 46-69}}

The members table is restricted. The data owner owns it, member services are its steward, and it is kept for 7 years after the coverage ends. Names, phone and email are direct identifiers with masks; birth date and ZIP are quasi-identifiers with their own masks. A row filter uses the column `restricted`. The table `silver.claims` has two checks for data quality: amounts are never negative, and the status is one of four values. These become constraints that Delta enforces on every write.

## Three roles, each with a purpose

{{code 27/claims-governance/src/main/scala/gov/Policy.scala 35-40}}

Each role has a purpose in writing: the engineer builds and fixes the pipeline; the analyst does reporting from an aggregate share; the auditor oversees, with metadata and logs but no claim or member data. Writing the purpose down is what makes minimum necessary checkable: access that doesn’t serve the purpose doesn’t belong.

## Access in each environment

{{code 27/claims-governance/src/main/scala/gov/Policy.scala 74-79}}

In dev, the engineer may read and modify everything. In prod, the engineer only reads; only the pipeline writes. The analyst gets one table, the aggregate share; the comment records why, after a review that comes later in this chapter. The auditor gets the ops schema, plus browse: seeing what exists, without reading it.

## Rules that every change must keep

{{code 27/claims-governance/src/main/scala/gov/Policy.scala 85-113}}

A direct identifier without a mask is a violation. There is one exception: `member_id`. The tables need it to be joined, only roles that work with members can read them, and analysts get a pseudonym instead. Be careful with exceptions like this. The first version allowed the name `member_id` in every table. So a new table with that column passed the rule, and nobody had to think about it. Now the exception is a list: these tables, and these roles. A new table or a new role is not on the list, so the rule stops it until somebody has decided. An analyst who can read a confidential or restricted table is a violation. Write access in prod for anyone but the pipeline is a violation. And the last rule was added during this chapter, after the first real apply failed: a table can’t have both column masks and CHECK constraints. You will see why in this lesson.

## The tests catch what is not allowed

{{output 27-017}}

The policy keeps every rule. And for each rule, a test breaks it on purpose: remove the phone mask, give analysts gold, give engineers write access in prod, combine masks and constraints; each produces exactly the expected message. More tests check the SQL, the detectors and the pseudonyms, which come later.

## From policy to SQL

{{output 27-018}}

The renderer compiles the policy for production: 99 statements. A few of them: a mask function for phone numbers, a table comment, column tags, a CHECK constraint, a column mask, the row filter, and the analyst’s grant on the share schema. The analyst’s application ID is shown with its role name, for readability.

## Apply it, and apply it again

{{output 27-019}}

This is a later run. All 99 statements succeed and nothing changes, because each one sets a state rather than adding to it. At the end, a check for differences finds nothing. The very first run was more interesting.

## What the first try taught us

The first run failed, on the members table. Unity Catalog refused to set a column mask, because the table had `CHECK` constraints. That combination isn’t supported. We had planned two constraints on members. The fix had two parts. The members table’s rules moved into the job that writes the table, which now refuses to write a row that breaks them. And a new rule in the policy makes the combination a test failure. That’s the value of governance as code: a lesson learned once becomes a check that runs forever.
