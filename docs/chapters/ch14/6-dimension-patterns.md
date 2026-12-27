---
chapter: 14
lesson: 6
---

# Dimension patterns

## Patterns you will meet

| Pattern | What it is | In our warehouse |
|---|---|---|
| conformed | one dimension, shared by all facts and marts | `dim_date` and `dim_member` everywhere |
| role-playing | one dimension in several roles | `dim_date` as service, submitted and paid date |
| degenerate | an identifier on the fact, without its own table | `claim_id`, `line_no` |
| junk | many small flags in one dimension | status, network and weekend: `dim_claim_profile` |
| bridge | a table that links many to many | a claim with several diagnoses (not in our data) |
| mini-dimension | attributes that change often, kept apart | age band, risk score (not in our data) |

A few more patterns that every warehouse uses. Conformed dimensions, shared by every fact and mart, we’ve met. A role playing dimension is one table used in several roles: our date dimension is the service date, the submitted date and the paid date of a claim. Degenerate dimensions are identifiers kept on the fact with no table of their own, like the `claim_id`.

And a junk dimension gathers small flags, like status, network and weekend, into one tiny table with one key. Two more, as concepts. A bridge table handles many to many relationships, for example if a claim could carry several diagnoses. And a mini dimension splits off attributes that change often, like a risk score, so the main dimension doesn’t grow a new version every month.

## Two patterns in code

{{code 14/claims-warehouse/src/main/scala/dw/Patterns.scala 1-31}}

`Patterns.scala`. The date dimension joins twice, with two aliases: sd for the service date, pd for the paid date. One table, two roles. And a junk dimension: every distinct combination of status, network and weekend service, numbered.

{{output 14-052}}

Claims by service year and paid year. Most are paid in the year of service; 13,827 claims of 2025 were paid in 2026, and they took a little longer, 24 days on average. Which months caused that? November and December: claims near the year end are paid in January. That’s why finance teams distinguish the year a cost was incurred from the year it was paid.

{{output 14-053}}

Three statuses, two networks, weekend or not: 12 combinations, so the junk dimension has 12 rows. Each fact row could carry one small profile key instead of three text columns. Useful when there are many such flags.

## A claim that arrives late

{{code 14/claims-warehouse/src/main/scala/dw/Patterns.scala 37-51}}

A late arriving fact: a claim for 15 March arrives today, after the member changed plan in the spring. We look up the member version with the same as of join the fact load uses. And CUBE: subtotals for every combination of plan and network, with grouping id telling you which level each row is.

{{output 14-055}}

Member 81: silver until 2 May 2026, gold from 3 May. The late claim from 15 March gets the member key 81: silver, the plan on its service date, even though the member is gold today. Late data is normal in claims: because the lookup is by date, not by is current, it’s handled correctly with no special code.

{{output 14-056}}

Level 0: each plan and network. Level 1: each plan, all networks. Level 2: each network, all plans. Level 3: the grand total, 349 and a half million. ROLLUP gives a hierarchy of subtotals; CUBE gives every combination; GROUPING SETS lets you list exactly the ones you want.

## Write the definitions down

| Word | Agreed definition |
|---|---|
| member month | one member who is enrolled on the first day of the month, in the plan that is valid on that day |
| PMPM | total paid ÷ total member months; never the average of averages |
| plan of a claim | the plan on the service date |
| recent months | incomplete, until the open claims are paid |

Patterns aren’t enough without definitions. Every warehouse needs a data dictionary: for each measure and term, one agreed, written definition. A member month: one member enrolled on the first of the month, in the plan valid that day. PMPM: total paid divided by total member months, never averaged. The plan of a claim: the plan on the service date. The next lesson shows what happens when two tables use different definitions. Writing these down is how you find, and fix, such differences. And how to treat incomplete recent months. Store the dictionary next to the code, and keep it in the same review process.

## Easy questions for analysts

{{code 14/claims-warehouse/src/main/scala/dw/AnalystQueries.scala 5-35}}

`AnalystQueries`: the payoff of a star. Every question has the same shape. PMPM by age band: a derived attribute, computed from the member’s birth year, restricted to complete months, January to September. Respiratory claims per quarter, with lag for the change from the previous quarter. And providers with the highest paid amount per claim, with HAVING to ignore small providers, whose averages are noisy.

{{output 14-059}}

PMPM by age band: about 2,050 in every band. In real data, cost rises steeply with age; our generator doesn’t model that, and an analyst should say so rather than draw conclusions from synthetic data.

{{output 14-060}}

Respiratory claims: about 5,000 a quarter, then a drop of 3,400 in the fourth quarter of 2026. Not an improvement in health: that quarter only contains October. Always check that periods are complete before comparing them.

{{output 14-061}}

And the five providers with the highest paid amount per claim, all with at least 700 claims. With a minimum volume, a ranking compares like with like.
