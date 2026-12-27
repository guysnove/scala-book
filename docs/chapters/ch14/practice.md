---
chapter: 14
---

# Practice for chapter 14


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-asof}}

{{exercise sql-star}}

## Guided exercises

### 1. Normalize an extract

1. Measure how many times each member fact is repeated.
2. Find the member whose region has two spellings.
3. Decompose the extract into 3NF tables.
4. Join them back and check that the row count and the total paid are unchanged.

<details markdown="1"><summary>Show the answer</summary>

1. The file has 2,037 rows for 671 members, so each member fact is stored about three times.
2. It is member M04350, with `Coast` and `coast`.
3. You get 671 members, 331 providers, 40 diagnoses, 700 claims and 2,037 lines.
4. The join gives 2,037 rows again, and the same total paid, to the cent.

</details>

### 2. Type 2, by hand

Apply, in order:

1. a Type 1 name fix;
2. a Type 2 plan change;
3. a "change" to the value the member already has (a no-op);
4. a re-run of the same changes.

Finally, look up the version that was current on two different dates.

<details markdown="1"><summary>Show the answer</summary>

1. The name fix overwrites one row. Its history is gone, as it should be for a typing mistake.
2. The plan change closes the old row and adds a new one, with a new surrogate key.
3. Nothing happens, because the value is the same.
4. Nothing happens again: zero closed, zero added. The step is idempotent.

On 10 March, member M1 had version 1, BRONZE. On 20 August it had version 4, GOLD. See [Slowly changing dimensions](4-slowly-changing-dimensions.md).

</details>

### 3. History in the star

Compare the 2025 paid amounts by plan two ways:

- as the plan was at the time of the claim (the Type 2 key);
- by each member’s current plan.

Why does GOLD gain, and BRONZE and SILVER lose?

<details markdown="1"><summary>Show the answer</summary>

For 2025, GOLD has 33.3 million by the plan at the time, and 38.4 million by today’s plan.

Members moved into GOLD over time. If you use today’s plan, their earlier claims, made under BRONZE or SILVER, count as GOLD. So GOLD is 5.1 million too high, and the other two together are 5.1 million too low. The type 2 key gives the right answer.

</details>

### 4. Top procedure categories

In 2026, find the top 2 procedure categories by paid amount in each region. Use the star schema, `rank()` and `QUALIFY`.

<details markdown="1"><summary>Show the answer</summary>

```
|Central  |Laboratory|3992468.17|1  |
|Central  |Surgery   |3356443.09|2  |
... (8 regions; Laboratory then Surgery everywhere)

```

</details>

## Independent exercises

### A. Payment lag

From `dw.fact_claim_lifecycle`:

1. By specialty, find the average days to adjudicate and to pay, and the 90th percentile of days to pay.
2. For claims not yet paid on 31 Oct 2026, count them by status and by age band (days since submission).

<details markdown="1"><summary>Show the answer</summary>

```
|Orthopaedics    |38386 |14.0 |22.1 |33 |   (all specialties ≈ 14 days to adjudicate, 22 to pay, p90 33)
claims not paid yet on 31 Oct 2026:
|PENDING|0-7  |7181 |   |PENDING|8-14 |1360 |   |PENDING|15-30 |309 |
|DENIED |30+  |14080|   ...

```
The specialties are equal because the synthetic generator does not vary payment speed. Denied claims are never paid: report them separately from pending ones.

</details>

### B. Rolling PMPM

For one region, compute PMPM by month and a 3-month rolling PMPM. Use a `RANGE` frame over a month index. Compute the rolling value as sum(paid) ÷ sum(member_months), not as an average of the monthly PMPMs.

<details markdown="1"><summary>Show the answer</summary>

```
|North |202601 |2039.96 |2039.96 |
...
|North |202609 |1974.64 |2092.10 |
|North |202610 |634.36  |1564.50 |   <- October is incomplete (claims still pending)

```
The rolling value is sum(paid) ÷ sum(member months) over a `RANGE BETWEEN 2 PRECEDING AND CURRENT ROW` frame on a month index.

</details>

### C. A mart for one team

Create `mart_quality.preventive_rate`: by year and region, the share of enrolled members with at least one claim in the Preventive category.

- Define the denominator: who counts as enrolled?
- Define the numerator: who counts as having a preventive claim?

<details markdown="1"><summary>Show the answer</summary>

```
|2025|South |1020|932|91.4|
...
|2026|West  |1013|864|85.3|

```

- **Denominator:** members enrolled at any time in the year, in the region valid in each enrolled month. A member who moved counts in both regions.
- **Numerator:** members with a Preventive claim in that year, in the region on the service date.

2026 is lower because it has only 10 months, and the latest are incomplete.

</details>
