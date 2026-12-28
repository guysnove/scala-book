---
chapter: 12
---

# Practice for chapter 12


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-anti}}

{{exercise spark-latest}}

## Guided exercises

### 1. Clean and cast

Read four of system A’s claims as raw strings. Then:

- normalize the status with `upper`;
- turn the `$1,234.50` amounts into decimals with `regexp_replace` and `try_cast`;
- split the diagnosis codes into an array;
- parse the dates with an explicit pattern.

Finally, try a plain `cast` of `"4.2"` to INT and explain the error.

<details markdown="1"><summary>Show the answer</summary>

- `upper` makes `submitted` and `Adjudicated` look the same.
- `$1,234.50` becomes `1234.50` when you remove the dollar sign and the comma. Then `try_cast` makes it a decimal.
- `I10;J45.909` becomes an array with two codes.
- A date that does not fit the pattern gives null if you use `try_to_date`.

The plain `cast` of `"4.2"` to INT stops the query. Spark 4 uses the ANSI rules, and `4.2` is not a whole number. Use `try_cast` if you prefer a null. See [Two claim systems, and column work](1-two-claim-systems-and-column-work.md).

</details>

### 2. Six joins

Use four claims and three members. Predict the rows each join returns, then check:

- inner, left, right and full;
- left_semi and left_anti.

Then reproduce the two traps: a duplicate key on the right side, and a null key.

<details markdown="1"><summary>Show the answer</summary>

| Join | Rows |
|---|---|
| inner | 2: C1 and C2 |
| left | 4: every claim; C3 and C4 have no member data |
| right | 3: every member; M3 has no claim |
| full | 5: everything from both sides |
| left_semi | 2: C1 and C2, with claim columns only |
| left_anti | 2: C3 and C4 |

The traps: if M1 has two plans, claim C1 appears twice, and its amount counts twice. And a null key matches nothing, not even another null, unless you use `<=>`.

</details>

### 3. The latest record

Keep one row per claim with `row_number()` over `(claim_id ORDER BY version DESC, updated_at DESC)`. Then answer:

- why must exact duplicates be removed first?
- why must validation come before choosing the latest record?

<details markdown="1"><summary>Show the answer</summary>

- **Exact copies first** (never “one row per key”, which can throw away a correction): identical copies get the row numbers 1 and 2 in an arbitrary order (claim C00000011). The result could then come from either copy.
- **Validation first:** otherwise the latest version can be an invalid one. Version 2 of claim C00000097 has a negative amount, so version 1 is the latest *valid* version.

</details>

### 4. Top providers per specialty

Using the current claims, total the PAID amount per provider, join the providers, and keep the top 3 in each specialty with `dense_rank`.

<details markdown="1"><summary>Show the answer</summary>

```
|specialty       |rank|provider_id|name        |paid     |
|Cardiology      |1   |P0011      |Provider 11 |545800.00|
|Cardiology      |2   |P0221      |Provider 221|545600.00|
|Cardiology      |3   |P0131      |Provider 131|545400.00|
... (3 per specialty, 5 specialties)

```
`dense_rank` gives tied providers the same rank and keeps the next rank without a gap.

</details>

## Independent exercises

### A. Big changes

With `lag`, find the claim versions whose amount changed by more than 50% from the previous version of the same claim. How many are there, and what do they have in common?

<details markdown="1"><summary>Show the answer</summary>

```
versions with a change over 50%: 4,639
|C00000097|      2|  198.93|-117.00|    -158.8|
|C00000485|      3| -505.00| 429.65|     185.1|

```
They are all versions with a planted negative amount, or the version right after one. Big changes are a useful data-quality signal.

</details>

### B. Member months

Per member and service month, compute the total of current, non-VOID claims. Add:

- a running total for the year;
- the change from the previous month (with `lag`).

<details markdown="1"><summary>Show the answer</summary>

```
|member_id|month|   total|running_total|vs_previous_month|
|  M000008|    1|10967.60|     10967.60|             NULL|
|  M000008|    4| 9527.53|     20495.13|         -1440.07|
|  M000008|    8|11067.60|     31562.73|          1540.07|

```
Note: "previous month" here means the previous month that *has* claims (April follows January), because `lag` works on rows. To compare with the calendar month, use a range frame or join to a calendar.

</details>

### C. Replace a UDF

Group statuses into OPEN (SUBMITTED, ADJUDICATED) and CLOSED (PAID, VOID) two ways:

- with a UDF;
- with built-ins: a `typedLit` map and `element_at`.

Check that both give the same result, and time both, twice.

<details markdown="1"><summary>Show the answer</summary>

```
same result: true
|CLOSED|150000|
|  OPEN|756000|
UDF        0.81 s   built-in 0.50 s
UDF        0.76 s   built-in 0.40 s

```
The built-in version was about 1.6–1.9× faster. Catalyst can see inside it.

</details>
