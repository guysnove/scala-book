---
chapter: 2
---

# Practice for chapter 2


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise time-parts}}

{{exercise clean-order}}

## Guided exercises

### 1. Your own project, from nothing

1. In a new terminal: `mkdir -p my-first/src/main/scala my-first/project` (PowerShell: `mkdir my-first/src/main/scala; mkdir my-first/project`).
2. Create `my-first/build.sbt` (copy the one from `scala-basics` and change the name to `"my-first"`) and `my-first/project/build.properties` containing `sbt.version=1.13.1`.
3. Create `src/main/scala/Hello.scala` that prints your name and today’s date (as text).
4. File → Open Folder → `my-first`. Click **Import build**. Run it with `sbt run`.
5. Start the sbt shell with `sbt`, type `~run`, change the message and save: the program reruns. Press Ctrl+C to stop watching, then type `exit`.

<details markdown="1"><summary>Show the answer</summary>

There is nothing to compare: if `sbt run` prints your message and `[success]`, it works. With `~run`, sbt waits after each run and reruns the program as soon as you save a source file.

</details>

### 2. Find the limits of Int

In `scala-basics`, create `Limits.scala` with a `main` method. Print:

- `val secondsPerYear = 60 * 60 * 24 * 365`
- `val millisPerYear = 1000 * 60 * 60 * 24 * 365`
**Predict** both before running. One is wrong: which, and why? Fix it with a single `L`. Hover over each value in VS Code: what type does Metals show?

<details markdown="1"><summary>Show the answer</summary>

```
seconds per year:          31536000
millis per year (Int):     1471228928
millis per year (Long):    31536000000
Int.MaxValue for comparison: 2147483647

```
31,536,000,000 is larger than `Int.MaxValue` (2,147,483,647), so the Int calculation overflows silently and gives a believable but wrong number. Writing `1000L` makes the first number a `Long`; Scala then does every following multiplication in `Long`, so one `L` is enough. Metals shows `Int` for the first two values and `Long` for the third.

</details>

### 3. Clean a messy line of text

`val raw = "  ORD-2026-000417 ;  london ;  3 "`

1. Split on `";"`. How many pieces? Trim each one.
2. Print the order id, the city with a capital first letter (`.capitalize`), and the quantity plus one (`.toInt`).
3. Print one tidy line with `f`: order id padded to 18, city to 10, quantity 3 wide, separated by `|`.

<details markdown="1"><summary>Show the answer</summary>

```
pieces: 3
order id: [ORD-2026-000417]
city:     [London]
quantity + 1 = 4
ORD-2026-000417   |London    |  3|

```

</details>

### 4. Add a rule to the payroll

New rule (invented): a **training levy of 2% of gross pay above £500**.

1. Add `levyThreshold` and `levyRate` with the other rules.
2. Calculate `levy` with `.max(0)` and `setScale(2, RoundingMode.HALF_UP)`; subtract it in `netPay`.
3. Add a payslip line. **Before running**, work out Amara’s levy by hand (46 h at £18.50).
4. Fix the meals line so that £0 prints as `0.00`; re-run Ben’s week (Ben Hughes · 12.60 · 22.5 · 0 · 0).

<details markdown="1"><summary>Show the answer</summary>

By hand: (906.50 − 500.00) × 0.02 = 406.50 × 0.02 = **8.13**. Net pay falls from 727.87 to 719.74; the total from 767.27 to 759.14.

```
Training levy (2% above £500)   -£      8.13
Net pay                          £    719.74
TOTAL PAYMENT                    £    759.14

```
Ben’s week: gross 283.50 is below £500, so the levy is 0.00; the meals line now prints `0.00` (thanks to `setScale(2, RoundingMode.HALF_UP)`), and the total is unchanged at 260.62.

</details>

## Independent exercises

### A. An invoice calculator

Read a product name, quantity, unit price and discount percentage. Print an aligned invoice: line total, discount, subtotal, VAT at 20% (use this rate for the exercise), and total: exact to the penny, rounding half-up. Test it with: `Coffee beans 1kg`, `3`, `14.99`, `10`.

<details markdown="1"><summary>Show the answer</summary>

Input: `Coffee beans 1kg`, `3`, `14.99`, `10`

```
Coffee beans 1kg x 3 @ £14.99 £     44.97
Discount 10%                -£      4.50
Subtotal                     £     40.47
VAT 20%                      £      8.09
TOTAL                        £     48.56

```
Check: 3 × 14.99 = 44.97; 10% = 4.497 → 4.50; 44.97 − 4.50 = 40.47; 20% = 8.094 → 8.09; total 48.56.

</details>

### B. Hours from a time-sheet line

`val line = "Amara,2026-11-23,08:45,17:15"`. Using only `split`, `toInt` and arithmetic, print the minutes worked, the hours with two decimals (8.50), and "8 h 30 min".
Hint: convert both times to minutes since midnight.

<details markdown="1"><summary>Show the answer</summary>

```
Amara on 2026-11-23: 510 minutes
Hours worked: 8.50
That is 8 h 30 min

```
08:45 is 525 minutes after midnight, 17:15 is 1,035; the difference is 510. `510 / 60.0` = 8.5 (a Double, because of `60.0`); `510 / 60` = 8 and `510 % 60` = 30 (Int division and remainder).

</details>
