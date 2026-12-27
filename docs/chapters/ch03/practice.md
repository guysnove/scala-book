---
chapter: 3
---

# Practice for chapter 3


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise fee-match}}

{{exercise savings-loop}}

## Guided exercises

### 1. A fee schedule with match (`code/control-flow`)

Create `FeeSchedule.scala` with `def fee(kind: String, amount: BigDecimal): BigDecimal`:

- DEPOSIT → 0 · WITHDRAWAL → £1.00 if amount < 100, otherwise £2.50 · PAYMENT → 0.5% of the amount, at least £0.20 · anything else → 0.
Use `match` with guards and round to 2 places. Print the fee for: DEPOSIT 500, WITHDRAWAL 40, WITHDRAWAL 300, PAYMENT 12, PAYMENT 800, REFUND 10.

<details markdown="1"><summary>Show the answer</summary>

```
DEPOSIT        500 -> fee  0.00
WITHDRAWAL      40 -> fee  1.00
WITHDRAWAL     300 -> fee  2.50
PAYMENT         12 -> fee  0.20
PAYMENT        800 -> fee  4.00
REFUND          10 -> fee  0.00

```
The two WITHDRAWAL cases rely on order: the guarded case (`if amount < 100`) must come before the unguarded one. REFUND falls to `case _`.

</details>

### 2. A savings plan with a loop

Start at £0. At the end of each month: add 0.5% interest on the balance (rounded to pence), then deposit £300.

1. With a `while` loop: after how many months does the balance reach £5,000? Print one line per month (month, interest, deposit, balance).
2. With a `for` loop over `1 to 24`: what is the balance after two years?

<details markdown="1"><summary>Show the answer</summary>

The balance first reaches £5,000 in **month 17** (£5,309.19; month 16 ends at £4,984.27). After 24 months: **£7,629.60**. `while` fits "until something becomes true"; `for` fits "a known number of times".

</details>

### 3. Refactor the payroll into functions

Copy Chapter 2’s `Payroll.scala`. Extract `grossPay(rate, hours)`, `tax(gross)`, `pension(gross)`, `expenses(miles, meals)`. Read numbers with a validating function like `readHours` (ask again on bad input). Amara’s week (18.50 · 46 · 32 · 31.40) must still total **£767.27**.

<details markdown="1"><summary>Show the answer</summary>

With the input `forty` for hours, the program asks again; with 46 it continues:
`Amara Okafor: gross £906.50, tax £133.30, pension £45.33, net £727.87, expenses £39.40, total £767.27`: identical to Chapter 2, so the refactoring kept the behavior.

</details>

### 4. A new rule for the bank (`code/banking-rules`)

Add `max.payment = 1000.00` to `rules.conf`. Read it in `main`, pass it to `validate`, and reject a PAYMENT above it with a clear reason. Predict, then run: which transaction is rejected now, and how does the rest of the month change? Check the summary by hand.

<details markdown="1"><summary>Show the answer</summary>

With `max.payment = 1000.00`, the rent (1,240.00) is rejected: "payment above 1000.00". The account therefore never goes overdrawn: the train tickets and the energy bill are both accepted, no fee is charged, and the closing balance is **£8,437.60** (6 accepted, 7 rejected). Check: 250 + 1850 − 72.40 − 300 − 610 − 180 + 7500 = 8,437.60.

With `data/transactions-shuffled.csv` (the rent moved before the 3 November lines), the lines dated 2026-11-03, -04 and -05 that now come after 2026-11-06 are rejected as "out of date order". The rules table printed at the start (independent C) lists all eight settings; removing one stops the program; the message now names the file actually used, e.g. `rules-broken.conf has no setting 'overdraft.fee'` (a `var rulesFile` records the path; Chapter 4 shows a cleaner design).

</details>

## Independent exercises

### A. Check the date order

The daily limit assumes the file is in date order. Reject any transaction dated before the previous one ("out of date order"). Make a shuffled copy of the transactions to test it. (Hint: dates in `yyyy-MM-dd` form compare correctly as text.)

<details markdown="1"><summary>Show the answer</summary>

With `max.payment = 1000.00`, the rent (1,240.00) is rejected: "payment above 1000.00". The account therefore never goes overdrawn: the train tickets and the energy bill are both accepted, no fee is charged, and the closing balance is **£8,437.60** (6 accepted, 7 rejected). Check: 250 + 1850 − 72.40 − 300 − 610 − 180 + 7500 = 8,437.60.

With `data/transactions-shuffled.csv` (the rent moved before the 3 November lines), the lines dated 2026-11-03, -04 and -05 that now come after 2026-11-06 are rejected as "out of date order". The rules table printed at the start (independent C) lists all eight settings; removing one stops the program; the message now names the file actually used, e.g. `rules-broken.conf has no setting 'overdraft.fee'` (a `var rulesFile` records the path; Chapter 4 shows a cleaner design).

</details>

### B. Thousands separators, recursively

Write `def withCommas(n: Long): String` that formats 1234567 as `1,234,567`, using recursion and no library formatting of separators. Test 0, 999, 1000, 1000000 and a negative number.

<details markdown="1"><summary>Show the answer</summary>

```
         0 -> 0
       999 -> 999
      1000 -> 1,000
   1234567 -> 1,234,567
   1000000 -> 1,000,000
    -45020 -> -45,020

```
Base case: below 1,000 there’s no separator. Recursive case: format `n / 1000`, then a comma, then the last three digits **with leading zeros** (`%03d`): without them, 1,000,000 would print as `1,0,0`.

</details>

### C. A rules summary

At the start of a run, print every rule read from `rules.conf` in a tidy, aligned table. If a rule is missing, the program must stop with a clear message naming the rule **and the file actually used** (this chapter shows that the original message always says `rules.conf`).

<details markdown="1"><summary>Show the answer</summary>

With `max.payment = 1000.00`, the rent (1,240.00) is rejected: "payment above 1000.00". The account therefore never goes overdrawn: the train tickets and the energy bill are both accepted, no fee is charged, and the closing balance is **£8,437.60** (6 accepted, 7 rejected). Check: 250 + 1850 − 72.40 − 300 − 610 − 180 + 7500 = 8,437.60.

With `data/transactions-shuffled.csv` (the rent moved before the 3 November lines), the lines dated 2026-11-03, -04 and -05 that now come after 2026-11-06 are rejected as "out of date order". The rules table printed at the start (independent C) lists all eight settings; removing one stops the program; the message now names the file actually used, e.g. `rules-broken.conf has no setting 'overdraft.fee'` (a `var rulesFile` records the path; Chapter 4 shows a cleaner design).

</details>
