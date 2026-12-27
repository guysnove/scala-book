---
chapter: 5
lesson: 8
---

# Case study and common mistakes

## Common mistakes and troubleshooting

### Common mistakes in this chapter

| Mistake | Symptom | Fix |
|---|---|---|
| reduce ona possibly empty collection | UnsupportedOperationException: empty.reduceLeft | foldLeft with a start, or reduceOption |
| map(...) where flatMlap was meant | List[List[...]] or List{Option[...]] | flatMap |
| map / filter used only for printing | a useless result, confusing code | foreach for side effects |
| appending to a long List in a loop | very slow | prepend then reverse; Vector; ListBuffer |
| repeated contains on a big List | very slow | convert to a Set first |
| map(key) on a Map | NoSuchElementException: key not found | get / getOrElse |
| two names for one mutable collection | values change “by themselves” | immutable collections |

The common mistakes of this chapter. `reduce` on a collection that can be empty. `map` where you needed `flatMap`, giving a list of lists, or a list of Options. And map or filter used just to print things: use foreach for side effects. Appending to a long List in a loop, and repeated contains checks on a big List: both very slow, both easy to fix. Looking up a Map key directly, which throws when it’s missing. And two names for one mutable collection, so values seem to change by themselves.

### Troubleshooting

| You see | Likely cause | Fix |
|---|---|---|
| value update is not a member of List[...] | assigning into an immutable List | use updated, ora Vector/Array/buffer |
| type mismatch; found BigDecimal, required String | map produced a different type | check each step’s type (hover in Metals) |
| missing parameter type | a lambda whose type can’t be inferred | write the type: (x: Int) > ... |
| a Set or Map prints ina surprising order | they have no order | sort before printing: .toList.sorted |

And troubleshooting. `value` update is not a member of List: you tried to assign into an immutable list. `type` mismatch after a map: the step produced a different type than you declared; hovering over a name in Metals shows its type. `missing` parameter type: the compiler can’t work out a lambda’s parameter type; write it. And sets and maps printing in a surprising order: they have no order; sort them before printing, as the project does.

## Guided exercises

### Guided 1— Collections warm-up

1. In collections-fp, create Warmup.scala with val amounts = List(72.40, 1240.00, 49.99, 610.00, 180.00, 49.99)
2. Print: the distinct amounts (a Set), the number of distinct amounts, and the amounts sorted from largest to smallest
3. Make a Map from category to monthly budget: RENT 1300, GROCERIES 250, TRAVEL 150; print TRAVEL’s budget and, with getOrElse, CASH’s (0)
4. Zip List(“Amara”, “Ben”, “Chloe”) with List(1517.50, 547.85, 11042.48) and print each pair

Your turn: four guided exercises, with step by step instructions in the workbook, and three independent ones. Guided one is a warm up with the collections: find distinct values with a Set, sort descending, look up budgets in a Map, with a default for a missing key, and zip two lists together.

### Guided 2 — Replace the loops

1. Open LoopVersion.scala: four results computed with vars and one loop
2. Rewrite without var: total deposits with filter + map + sum; count payments with count
3. Largest withdrawal with filter + map + maxOption; the balances with scanLeft
4. Run both: the numbers must be identical

Guided two: replace loops. `LoopVersion.scala` computes four results with vars and a loop: total deposits, the number of payments, the largest withdrawal, and the running balances. Rewrite each one with count, filter, map, sum, `maxBy` Option and `scanLeft`. Then check that the numbers are identical to the loop version.

### Guided 3 — A new report for the project

1. In transaction-analytics, add Report.averageByCategory(txs): List[(String, BigDecimal)]
2. Use groupBy, then for each group: total / count, rounded to 2 places
3. Print it in Main as a new section, sorted by category name
4. Check one category by hand (e.g. CASH: 400.00 / 3)

Guided three: a new report for the project, the average payment per category. Group by category, divide each group’s total by its size, round to pence, and print it in a new section. Then check one category by hand.

### Guided 4 — A cleaning pipeline with andThen

1. Write small functions: trim, collapse repeated spaces, upper-case, map known aliases (“EATING OUT” > “EATING_OUT”, “SHOPPING” > “GROCERIES”)
2. Compose them with andThen into cleanCategory
3. Apply it with map to: “ eating out”, “Shopping”, “rent”, “Travel”
4. Add one more step to the pipeline without touching the others

Guided four: a cleaning pipeline. Write four tiny functions, compose them with `andThen`, and map the pipeline over some messy category names. Then add one more step, without touching the others.

## Independent exercises

### Independent exercises (solutions in your materials)

<div class="cards"><div><h4>A — Budget alerts</h4><p>Given monthly budgets per category (a Map), list every month and category where spending exceeded the budget, with the amount over. No vars.</p></div><div><h4>B— Word count,</h4><p>functionally Count how often each merchant word appears across all merchant names (split on spaces, lower-case). Print the top 5. Use flatMap, groupMapReduce, sortBy.</p></div><div><h4>C — Measure it yourself</h4><p>Time contains on a List, a Vector and a Set for 10,000 lookups at sizes 1,000, 10,000 and 100,000. Describe how each one’s time grows.</p></div></div>

And three independent exercises. A: budget alerts. Given a budget per category, find every month and category that went over, and by how much, with no vars. B: a word count, the classic first program in big data, done functionally with `flatMap`, `groupMapReduce` and `sortBy`. C: measure contains on three collections at three sizes, and describe how each one’s time grows. Solutions, all run for real, are in your materials.
