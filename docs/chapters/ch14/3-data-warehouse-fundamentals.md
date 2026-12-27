---
chapter: 14
lesson: 3
---

# Data warehouse fundamentals

## Two kinds of systems

| Operational (OLTP) | Analytical (OLAP) |
|---|---|---|
| runs the business: record a claim, pay it | explains the business: costs, trends, quality |
| many small reads and writes, one row at a time | few, large queries over millions of rows |
| normalized: every fact once | few joins, names that people understand |
| the current state; old values are overwritten | history: what was true then |
| many applications, each with its own database | one common view for everyone |

Why a separate warehouse at all? Operational systems, OLTP, run the business: record a claim, pay it. They do many tiny transactions, are normalized, and often keep only the current state. Analytical systems, OLAP, help understand the business. They run few, large queries over millions of rows; they’re shaped for reading, with few joins; they keep history; and they integrate many sources into one consistent view. A data warehouse is that analytical store, and the dimensional model is its most common design.

## A star schema in four steps

{{diagram 14-024}}

Ralph Kimball’s dimensional modeling method has four steps. First, choose a business process to model: here, claims. Second, and most important: declare the grain, exactly what one row of the fact table means. For us, one claim line. Every later decision must respect it; mixing grains in one table is the most common modeling mistake. Third: the dimensions, the context you filter and group by: who, what, where and when. Fourth: the facts, the numbers measured at that grain: units and amounts.

## The star

{{diagram 14-025}}

The result is a star schema. In the middle, the fact table: long, narrow, and mostly numbers and keys. Around it, the dimensions: the date dimension, with every attribute of a day, the member dimension, which keeps history, provider, diagnosis and procedure. Every dimension is one join away from the fact. Queries all look alike: join the fact to the dimensions you need, filter, group, sum.

That’s easy for people and tools to write, and easy for Spark to optimize, because dimensions are small enough to broadcast. A snowflake schema normalizes dimensions further: specialty becomes its own table, linked from the provider. Less repetition, but more joins. Most warehouses prefer the star; the lesson on performance measures the difference.

## Three kinds of fact table

| Kind | One row is | Our table | A typical question |
|---|---|---|---|
| transaction | one event | `fact_claim_line` | What was paid, for what, and to whom? |
| periodic snapshot | one thing in one period | `fact_member_month` | What does a member cost per month? |
| accumulating snapshot | one process, updated at every milestone | `fact_claim_lifecycle` | How long from submission to payment? |

There are three classic kinds of fact table. A transaction fact records events: one row per claim line. A periodic snapshot records the state of something at regular intervals: one row per member per month enrolled, even months with no claims. Without it, you can’t divide by the number of members. And an accumulating snapshot follows a process with milestones: one row per claim, with a column for each date, submitted, adjudicated, paid, filled in as they happen. It answers how long things take.

## Can you add them up?

| Kind of measure | Can be added | Example |
|---|---|---|
| additive | across everything | paid, units, number of lines |
| semi-additive | across some dimensions, but not time | enrolled members: add regions, not months |
| non-additive | never; calculate it again from its parts | percentages, averages, medians, PMPM |

And a warning about measures. Additive measures, like the amount paid, can be summed across every dimension. Semi additive ones can’t be summed over time: members enrolled in January plus members in February isn’t a number of members. Non additive ones, like cost per member per month or a percentage, must never be summed or averaged: recompute them from their additive parts, total paid divided by total member months. Our marts do exactly that.

## Three schools

| Kimball | Inmon | Data Vault |
|---|---|---|
| star schemas for one process after the other, with shared dimensions | first one normalized warehouse for the whole company, then marts from it | keys, links and history in separate tables |
| quick results; easy for analysts; **this chapter** | one consistent base | good for audits and many changing sources |

A word on the schools of thought. Ralph Kimball’s approach, the one we use, builds dimensional marts process by process, tied together by conformed dimensions. Bill Inmon’s approach builds a normalized enterprise warehouse first, and derives marts from it. Data Vault, from Dan Linstedt, models hubs of business keys, links between them, and satellites holding history: very auditable, good with many changing sources, but not for analysts to query directly. In practice, all of them usually end in star schemas for reporting. The lakehouse’s bronze, silver and gold layers fit any of them.
