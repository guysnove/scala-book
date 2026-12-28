---
chapter: 27
lesson: 6
---

# Metadata, scanning and lineage

## Every table has a level and an owner

{{output 27-049}}

Metadata is information about the data. It should be where people and tools can find it. Every table now carries tags: its classification, its steward, its retention period. Because they’re in Unity Catalog’s information schema, a query can answer questions like: which restricted tables are kept longer than five years?

## Every sensitive column has a tag

{{output 27-050}}

The tags on columns say which columns hold personal data, direct, quasi, or a pseudonym, and which hold health information. Tags are how tools find sensitive data without guessing: a data catalog, a scanner, or a policy that masks everything tagged PII.

## Comments, for people

{{output 27-051}}

Comments say what each column means. The steward owns these words. A good comment saves an analyst from guessing what “restricted” means, or whether “paid” includes denied claims.

## A scanner for what nobody marked

{{code 27/claims-governance/src/main/scala/gov/GovJobs.scala 39-56}}

Tags are only as good as the people who add them. So we check. The scanner is a Scala job. First it reads the tags from the information schema: which columns are already known to be sensitive. Then it samples 500 rows of every column of every claims table, and asks the detectors what each column looks like: emails, phone numbers, ZIP codes, member IDs; or names and birth dates, recognized by the column name. Remember what a sample can tell you. If row 501 holds a phone number, the scanner doesn’t see it. A clean result means “nothing found in these rows”, not “there is nothing”.

Each column gets a verdict. And if any sensitive-looking column isn’t tagged, the task fails, loudly. Untagged sensitive data is a governance bug, and it should break the build like any other bug.

## The detectors

{{code 27/claims-governance/src/main/scala/gov/Detect.scala 4-22}}

The detectors are pure functions, so they’re unit tested without Spark. Regular expressions for the shapes of values. A column is flagged when at least 80 percent of its non-empty samples match, so one stray phone number in a notes field doesn’t trigger it. Column names are the fallback, for names and dates of birth, which have no reliable shape.

## The job

{{code 27/claims-governance/jobs/render.py 36-60}}

The job makes the members, builds the share, and then scans. The pseudonymization key reaches the cluster as a secret reference, from a scope backed by Azure Key Vault. The next lesson shows this scope.

## The first scan fails, as it should

{{output 27-055}}

In the first run, making the members took most of the time, because the cluster took over nine minutes to start; then the share; then the scan failed. That run happened before the policy was applied, so nothing was tagged yet. After applying the policy, we repaired the run: Databricks reran only the failed task. It started a new cluster, which again took over nine minutes; the scan itself took about a minute and a half. Cluster startup dominates short jobs; Chapter 29 looks at that cost.

## Eleven sensitive columns, none marked

{{output 27-056}}

There are 11 sensitive columns, zero tagged: member IDs in five tables, and six identifiers in members. The task failed with a list of exactly what to fix.

## After the policy: all marked

{{output 27-057}}

Now every sensitive column has a tag, and the task is green. Notice that the scanner and the policy agree without knowing about each other: one reads the data, the other was written by people. When they disagree, someone has to look.

## Where gold comes from, and who uses it

{{output 27-058}}

Data lineage says where data comes from and where it goes. Unity Catalog records it automatically whenever a job, notebook or query reads and writes tables. We never configured anything. Gold is built from silver claims by the production pipeline; it’s used by the governance job to build both share tables, and by a notebook.

## Lineage of a column

{{output 27-059}}

It works for single columns too. `paid` in the share comes from `paid` in gold, and `paid` in gold comes from two columns in silver: amount and status, because only PAID claims count. Lineage answers the questions governance asks: if this column is wrong, what else is wrong? If this source is sensitive, where did it spread?
