---
chapter: 14
lesson: 5
---

# Project: a claims data warehouse

## Load in the right order

{{diagram 14-035}}

A warehouse loads in a fixed order. Dimensions first, because facts need their keys. Then dimension changes, so that every version exists before facts look them up. Then facts, then checks; and only if the checks pass, the marts. If a fact can’t find its dimension row, many warehouses point it to a special row for “unknown member”, with key -1, instead of dropping it; our checks require zero missing keys, so a missing key stops the load instead. Then the marts that teams use.

## The dimensions

{{code 14/claims-warehouse/src/main/scala/dw/ClaimsWarehouse.scala 30-59}}

The project, `ClaimsWarehouse`, runs in five steps: dims, scd, facts, marts and report. Step 1 builds the dimensions. The date dimension has one row per day from 2025 to 2027 with every attribute a report might need: year, quarter, month name, month key, day of week, weekend. Its key is the date as a number, like 20260615: easy to read, and it sorts correctly. The member dimension: a surrogate key, generated as an identity column; the business key; the attributes; and the validity interval: effective from, effective to, and is current. The provider dimension has the same shape.

{{output 14-037}}

There are 1,095 days, 40 diagnoses, 60 procedures, 8,000 members and 400 providers, each with one current version.

## The changes

{{code 14/claims-warehouse/src/main/scala/dw/ClaimsWarehouse.scala 60-86}}

Step 2 applies the source’s changes. Member plan and region changes: type 2. Provider name corrections: type 1. Provider network changes: type 2. And the checks every type 2 dimension must pass: exactly one current row per business key, and no two versions of the same key with overlapping dates. If versions overlap, a fact could match two rows and be counted twice.

{{output 14-039}}

2,328 member change rows, but only 1,739 real changes: the rest set a plan or region to the value the member already had. Eight provider names corrected in place. And of 16 network changes, only six were real. The checks: 9,739 member versions for 8,000 members, exactly 8,000 current rows, and zero overlaps. The same for providers. And the history of member 46: East until 6 September, North from 7 September.

## The facts, with the right version

{{code 14/claims-warehouse/src/main/scala/dw/ClaimsWarehouse.scala 87-113}}

Step 3, the facts. `fact` claim line, at the declared grain: one row per claim line. The `claim_id` and line number stay as degenerate dimensions: identifiers with no dimension table of their own. Then the dimension keys, and the measures. The key lines: the member and provider are joined as of the service date: the business key matches, and the service date falls between effective from and effective to. That’s where history becomes correct.

{{code 14/claims-warehouse/src/main/scala/dw/ClaimsWarehouse.scala 114-130}}

The accumulating snapshot: one row per claim, with a date key for each milestone, and the days between them. The periodic snapshot: every member, for every month they were enrolled, with the version in force at the start of the month, left joined to their claims, so months with no claims are rows with zero. That’s the denominator for any rate. And the reconciliation checks: the fact has exactly as many rows as the source has claim lines, one per grain, no missing keys, and the totals paid match to the cent.

{{output 14-042}}

The facts. The claim line fact took about a minute and a half on this shared two core machine; the as of joins are the expensive part. And the checks: 901,115 lines in the source and in the fact, one per grain, zero missing keys, and 349,501,728.21 paid, in the source, in the fact, and in the member month snapshot. The lifecycle has one row per claim; the snapshot, 176,000 member months, of which 31,839 had no claims at all.

## Data marts

| What | Built on shared dimensions | Why |
|---|---|---|
| a part of the warehouse, shaped for one team: finance, care quality | every mart uses the same `dim_member` and `dim_date`, so “a member” and “a month” mean the same | fast and simple questions; one agreed definition; permissions for each team |

A data mart is a subset of the warehouse shaped for one team or subject, often pre-aggregated. The important rule: marts are built on conformed dimensions, the same member, date and provider dimensions for everyone. Then a member, a month and a plan mean the same thing in every report, and numbers from different teams agree. Teams get fast, simple tables, with definitions agreed once.

{{code 14/claims-warehouse/src/main/scala/dw/ClaimsWarehouse.scala 132-162}}

Finance’s main measure in health insurance: PMPM, cost per member per month: total paid divided by total member months, by plan and month. Computed from additive parts, never averaged. Care quality: claims per thousand member months, by region and diagnosis category. A rate, so that regions of different sizes can be compared. And payment speed from the accumulating snapshot: average days to pay, and the share paid within 30 days, by network.

{{output 14-045}}

Three mart tables: 66 rows of PMPM, three plans times 22 months; 64 utilization rates, eight regions times eight categories; and payment speed by network and year.

## The question that tests the design

{{code 14/claims-warehouse/src/main/scala/dw/ClaimsWarehouse.scala 166-168}}

Step 5, the report. One question tests the whole design: in 2025, how much was paid by each plan? Once by the plan the member had at the time, through the type 2 key, and once by the plan they have today, through the current row.

## The report

{{output 14-047}}

The report. PMPM by plan, for the last four months: about 2,000 a month, until October, which drops to about 700. That’s not cheaper care: recent claims are still pending, and pending claims have paid nothing yet. Health insurers call this claims run out: always mark the most recent months as incomplete, or wait for them to mature.

{{output 14-048}}

Utilization: about 220 metabolic claims per thousand member months in the North, and similar elsewhere: our generator spreads claims evenly, so the rates are flat. Payment speed: about 22 days on average, and 82% paid within 30 days, for both networks and both years. Again flat by construction; on real data, these are the numbers a finance team watches.

## History matters

{{output 14-049}}

And the history test. Paid by plan as it was: gold 33.3 million. By today’s plan: 38.4 million: 5.1 million more. Bronze and silver lose the same amount. Members moved into gold over time, so attributing old claims to their current plan overstates gold’s costs and understates the others’. A type 1 plan column would silently give the second answer. The type 2 dimension gives the right one, with a plain join.

{{spark 14/WhichPlan | One member, two plans, two claims. The first answer uses the plan of the service date. The second uses the plan of today.}}
