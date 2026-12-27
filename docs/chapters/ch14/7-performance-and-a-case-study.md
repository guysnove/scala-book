---
chapter: 14
lesson: 7
---

# Performance, and a case study

## Performance and trade-offs

### Source, star or mart?

{{code 14/claims-warehouse/src/main/scala/dw/Performance.scala 21-49}}

`Performance.scala`. One question: total paid and members for the gold plan in June 2026. First from the normalized source, with the plan history worked out by hand in the query. Then from the star: join the fact to the member and date dimensions, filter, sum. And from the finance mart, already aggregated. Each runs three times, so we see the cold and warm times.

{{code 14/claims-warehouse/src/main/scala/dw/Performance.scala 50-56}}

Then paid by specialty, from the star, and from a snowflaked provider dimension, where specialty is its own table: one join more. And it uses `ZORDER` on the fact table by service date, and counts the files a one month query reads.

{{output 14-064}}

The same answer from the source and the star: 1,227 members, 3.06 million paid. The first star run took 41 seconds: it paid one time costs, loading Delta logs and the catalog, while the computer was also busy with other work. Warm, the star took about 3.7 seconds and the source about two and a half. At this size, the star is not faster. Its value is that the plan logic is done once, correctly, for everyone; the source query only works because each member changes at most once.

The mart answered in under a second. But look at its number: 3.04 million, not 3.06. Not a bug: the mart counts a claim under the plan at the start of the month; the star query, under the plan on the day of service. Both are reasonable. A warehouse must pick one definition, and document it.

{{output 14-065}}

The star’s plan: two broadcast hash joins, the dimensions copied to every task, so the large fact table is never shuffled for the joins. Star versus snowflake: the same answer, one more join, and a little slower, 3.4 against 2.6 seconds. Small here; but every extra join is one more thing for people to get right. And clustering: before, a one month query read both fact files, 10.7 megabytes. After `ZORDER` by service date into ten files, it read two of them, 2.3 megabytes. On a real warehouse, clustering or partitioning facts by date is usually the single biggest win.

### What makes a warehouse fast

| Technique | What it does | Seen here |
|---|---|---|
| small dimensions | broadcast joins: the fact is never shuffled | 2 `BroadcastHashJoin`s |
| facts ordered by date | queries skip files | 2 of 10 files read |
| marts | answer common questions from small tables | 0.9 s instead of 3.7 s |
| whole numbers as keys | small and fast joins | `member_sk`, date key 20260615 |
| a star, not a snowflake | fewer joins | 1 join instead of 2 |

Warehouse performance in practice. Keep dimensions small enough to broadcast. Cluster or partition facts by date. Build aggregate tables for frequent questions. Use compact integer keys. Prefer the star. And give the optimizer statistics where your platform supports them: on this computer, ANALYZE TABLE was refused for Delta tables, so Delta’s own file statistics do that job.

### Every design has a price

| Design | Good at | Price |
|---|---|---|
| normalized (3NF) | correct and flexible, little repeated data | many joins; hard for analysts |
| star schema | simple and fast questions, with history | work to load it |
| snowflake | less repetition in large dimensions | more joins |
| one big table | no joins; easy for one purpose | huge; changes and history are hard |
| data marts | fast answers for one team | definitions can drift apart |

Finally, the trade offs. Third normal form protects integrity and flexibility, but asks analysts for many joins. A star is simple and consistent, at the cost of building and maintaining it. A snowflake saves repetition with more joins. One big table, everything flattened, needs no joins, but repeats data hugely and makes history and corrections painful. And marts are fast, as long as they share conformed dimensions. There’s no single right model: choose for the questions, the people, and the rate of change.

## Case study: one number, two definitions

### Mars Climate Orbiter, 1999

On 23 September 1999, NASA lost the Mars Climate Orbiter as it arrived at Mars. The investigation board found the root cause in a ground software file: one team’s software reported thruster data in pound seconds, while the navigation team’s software expected newton seconds, as the written interface specification required. Every number was computed correctly; they were just measured in different units. The specification existed. It wasn’t followed, and nothing checked it.

| Agree once | Share the dimensions | Check automatically |
|---|---|---|
| Is “the plan” the plan on the service date, or at the start of the month? Write it down. | One `dim_member` and one `dim_date` for every mart. | Units, grain, keys and totals. A rule that nobody checks will be broken one day. |

We met the same kind of problem in this chapter, on a small scale. The star schema and the finance mart gave two different totals for the gold plan in June, both computed correctly. One attributes a claim to the plan on its service date; the other to the plan at the start of the month. Decide one definition, and write it down. Conformed dimensions are the warehouse’s version of a shared interface: one member dimension and one date dimension, used by every mart. And check, automatically: grain, keys, units and totals, in the pipeline, on every run. A specification that nothing checks will eventually be broken.
