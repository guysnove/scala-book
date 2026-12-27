---
chapter: 5
---

# Practice for chapter 5


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise no-loops}}

{{exercise per-category}}

## Guided exercises

### 1. Collections warm-up (`code/collections-fp`)

Create `Warmup.scala` with `val amounts = List(72.40, 1240.00, 49.99, 610.00, 180.00, 49.99)`.

1. Print the distinct amounts (a Set) and how many there are.
2. Print the amounts sorted from largest to smallest.
3. Make `Map("RENT" -> 1300, "GROCERIES" -> 250, "TRAVEL" -> 150)`. Print TRAVEL’s budget and, with `getOrElse`, CASH’s (0).
4. Zip `List("Amara", "Ben", "Chloe")` with `List(1517.50, 547.85, 11042.48)` and print each pair, aligned.

<details markdown="1"><summary>Show the answer</summary>

```
distinct: HashSet(49.99, 610.0, 180.0, 1240.0, 72.4) (5 of 6)
largest first: List(1240.0, 610.0, 180.0, 72.4, 49.99, 49.99)
TRAVEL budget 150; CASH budget 0
Amara    1517.50
Ben       547.85
Chloe   11042.48

```
The Set’s order is not the List’s: sets have no order.

</details>

### 2. Replace the loops

`LoopVersion.scala` computes four results with vars and one loop: total deposits, number of payments, largest withdrawal, running balances. Write `NoLoops.scala` without any `var`:

- deposits: `filter` + `map` + `sum`;  payments: `count`;
- largest withdrawal: `filter` + `map` + `maxOption` (what if there were none?);
- balances: `scanLeft` from 250.00.
Run both: the output must be identical.

<details markdown="1"><summary>Show the answer</summary>

Both `LoopVersion` and `NoLoops` print:

```
deposits 1925.00, payments 2, largest withdrawal 300.00
balances List(250.00, 2100.00, 1800.00, 560.00, 510.00, 585.00, 512.60)

```
`maxOption.getOrElse(BigDecimal(0))` handles "no withdrawals at all"; `max` alone would throw on an empty list.

</details>

### 3. A new report (`code/transaction-analytics`)

Add `averageByCategory(txs): List[(String, BigDecimal)]`: the average payment per category, rounded to 2 places, sorted by category. Print it in a new section of `Main`. Check CASH by hand.

<details markdown="1"><summary>Show the answer</summary>

```
  CASH           £    133.33
  EATING_OUT     £    204.16
  GROCERIES      £    112.08
  RENT           £  1,445.00
  SUBSCRIPTIONS  £    139.78
  UTILITIES      £    180.91

```
Check: CASH = (100 + 200 + 100) / 3 = 133.33.

</details>

### 4. A cleaning pipeline

Write tiny `String => String` functions: trim; collapse repeated spaces; upper-case; map known aliases (`"EATING OUT" → "EATING_OUT"`, `"SHOPPING" → "GROCERIES"`). Compose them with `andThen` into `cleanCategory` and `map` it over `"  eating  out"`, `"Shopping"`, `"rent "`, `"Travel"`, `"pet   food"`. Then add a step that replaces spaces with underscores: without changing the other functions.

<details markdown="1"><summary>Show the answer</summary>

```
clean:  List(EATING_OUT, GROCERIES, RENT, TRAVEL, PET FOOD)
clean2: List(EATING_OUT, GROCERIES, RENT, TRAVEL, PET_FOOD)

```
`cleanCategory2 = cleanCategory andThen underscores`: the earlier functions are untouched.

</details>

## Independent exercises

### A. Budget alerts

Given `Map("EATING_OUT" -> 300, "SUBSCRIPTIONS" -> 200, "GROCERIES" -> 200, "CASH" -> 150)`, list every (month, category) whose spending exceeded its budget, with the amount over. Categories without a budget are ignored. No vars.

<details markdown="1"><summary>Show the answer</summary>

```
  2026-09 EATING_OUT     over by £     90.44
  2026-10 CASH           over by £     50.00
  2026-10 EATING_OUT     over by £    126.19
  2026-10 SUBSCRIPTIONS  over by £    148.79
  2026-11 GROCERIES      over by £     24.16
  2026-11 SUBSCRIPTIONS  over by £    201.35

```
`groupMapReduce` by the pair (month, category); `budgets.get(cat).filter(spent > _)` is None both for "no budget" and "within budget", so `flatMap` drops both.

</details>

### B. Word count, functionally

Count how often each word appears across all merchant names (lower-case, split on spaces). Print the 5 most common, ties broken alphabetically. Use `flatMap`, `groupMapReduce`, `sortBy`.

<details markdown="1"><summary>Show the answer</summary>

```
  employer     6
  harbour      6
  lettings     6
  atm          3
  finance      3

```
Note: the count includes deposit merchants (Employer, Student Finance), because it runs over all transactions.

</details>

### C. Measure it yourself

Time 10,000 `contains` checks on a List, a Vector and a Set of sizes 1,000, 10,000 and 100,000 (warm up first). Describe how each one’s time grows as the size grows ×10.

<details markdown="1"><summary>Show the answer</summary>

```
n =    1000   List      8.60 ms   Vector     18.15 ms   Set   0.37 ms
n =   10000   List    319.70 ms   Vector    176.36 ms   Set   0.41 ms
n =  100000   List   5497.59 ms   Vector   4051.05 ms   Set   5.06 ms

```
List and Vector times grow with the size (×10 elements → roughly ×10 to ×35 time here, as memory caches stop helping); the Set stays near-constant until the largest size, where it rises a little but remains about 1,000× faster.

</details>
