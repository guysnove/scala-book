---
chapter: 4
---

# Practice for chapter 4


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise sealed-shape}}

{{exercise account-rules}}

## Guided exercises

### 1. A Loan class with encapsulation (`code/oop-basics`)

Create `Loan.scala` with `class Loan(val borrower: String, principal: BigDecimal, val annualRate: BigDecimal)`.

1. Check with `require`: principal > 0, and 0 ≤ annualRate < 1.
2. Keep the outstanding amount in a `private var`; expose it read-only as `def owed`.
3. `def monthEnd(): Unit` adds one month’s interest (`annualRate / 12`, rounded to pence, HALF_UP).
4. `def repay(amount: BigDecimal): Boolean` refuses amounts ≤ 0 or more than is owed.
5. In `main`: £1,000 at 6%; three months of (month end, then repay £200). Print the amount owed each month. Then try to repay £5,000 and to create a loan of £0.

<details markdown="1"><summary>Show the answer</summary>

```
month 1: repaid £200 (true), owed £  805.00
month 2: repaid £200 (true), owed £  609.03
month 3: repaid £200 (true), owed £  412.08
repay £5000? false
Loan(Amara Okafor, owed £412.08)
Refused: requirement failed: principal must be positive, got 0

```
Check month 2: 805.00 × 0.06 / 12 = 4.025 → 4.03; 805.00 + 4.03 − 200 = 609.03.

</details>

### 2. Shapes of a notification (sealed trait)

`sealed trait Notification` with `Email(to, subject)`, `Sms(number, text)`, `Push(deviceId, title)`.

1. `def channel(n: Notification): String` → "email", "sms" or "push", using `match`.
2. `def preview(n: Notification): String`. Use a guard: an SMS longer than 160 characters previews as `SMS (2 parts) to <number>`.
3. Delete one case from `channel` and compile. Read the warning, then put the case back.

<details markdown="1"><summary>Show the answer</summary>

```
email  Email to amara@example.com: Your statement is ready
sms    SMS to 07700 900123: Payment of £49.99 declined
sms    SMS (2 parts) to 07700 900456
push   Push to device-42: Salary received

```
With the `Push` case deleted from `channel`, `sbt compile` printed (real):

```
[warn] …/Notifications.scala:8:42: match may not be exhaustive.
[warn] It would fail on the following input: Push(_, _)

```
The guarded SMS case must come **before** the general SMS case.

</details>

### 3. A new rule for the bank (`code/bank-system`)

Write `WeekendCashLimit(limit: BigDecimal, weekendDates: List[String])`: withdrawals above the limit on 2026-11-07 or 2026-11-08 are rejected with "weekend cash limit (…)". Add one line to the rules list, with a limit of £50. Predict which transaction is rejected now, and how the final balances change.

<details markdown="1"><summary>Show the answer</summary>

The only withdrawal at the weekend is NW-1002’s £100 at Bristol ATM on 2026-11-08: `REJECTED: weekend cash limit (50.00)`. Amara’s savings therefore end at **£3,500.00** instead of £3,400.00; all other balances are unchanged.

</details>

### 4. Compose a fee policy

Using `FeePolicy`, `FlatFee` and `PercentFee` from `Traits.scala`:

1. Write `case class CappedFee(inner: FeePolicy, cap: BigDecimal) extends FeePolicy`. It returns the inner fee, but never more than the cap.
2. Print the fee on £50 and £5,000 for FlatFee, PercentFee and `CappedFee(PercentFee, 10)`.
3. Give a product a fee policy as well as an interest policy. Notice that no new subclass was needed.

<details markdown="1"><summary>Show the answer</summary>

```
FlatFee                    on £   50: fee £  1.00
FlatFee                    on £ 5000: fee £  1.00
PercentFee                 on £   50: fee £  0.50
PercentFee                 on £ 5000: fee £ 50.00
CappedFee(PercentFee, 10)  on £   50: fee £  0.50
CappedFee(PercentFee, 10)  on £ 5000: fee £ 10.00
Premium Saver: interest on £8000 = £26.67, fee on £5000 = £10.00

```
A real bug found while verifying: the first version printed `fee £ 10` because `min` returned the cap `BigDecimal(10)`, which has no decimal places. The fix: `.setScale(2)` on the result.

</details>

## Independent exercises

### A. Money with a currency

Give Money a currency (GBP, EUR, as a sealed trait). Adding amounts in different currencies must be impossible by accident: offer `plus` returning an `Option`, and a strict version that fails with a clear message.

<details markdown="1"><summary>Show the answer</summary>

```
£10.50 plus £2.25 = Some(£12.75)
£10.50 plus €5.00 = None
Refused: requirement failed: cannot add EUR to GBP

```

</details>

### B. A refund transaction

Add `Refund(date, account, amount, originalDate)` to the bank project and a `REFUND` line to a copy of the data. Let the compiler show you where to update. A refund adds money, and must never trigger the overdraft fee or be rejected for the overdraft limit. **Careful:** check every rule too. Does the compiler find all of them?

<details markdown="1"><summary>Show the answer</summary>

The compiler flagged the ledger’s `tx match` and `describe`. It did **not** flag `OverdraftLimit.check`, because that match ends with a catch-all (`case t if …`), and a catch-all makes any match "exhaustive". Without an explicit `case _: Refund => Accepted`, a refund would be checked as if it were a debit. Lesson: a catch-all switches off the compiler’s help, so search for rules by hand too. Result: Ben ends at **£−55.00** (−75 + 20); no fee.

</details>

### C. A monthly statement

Add `StatementLine` and `Statement(account, customer, opening, lines, closing)` case classes. Record every accepted transaction and fee, with the balance after it. Print one statement per account at the end of the run.

<details markdown="1"><summary>Show the answer</summary>

```
Statement NW-2001 · Ben Hughes
  opening                                              £    40.00
  2026-11-02 deposit: student loan              320.00 £   360.00
  2026-11-04 payment: TRAVEL                   -420.00 £   -60.00
  2026-11-04 overdraft fee                      -15.00 £   -75.00
  2026-11-13 refund of 2026-11-04                20.00 £   -55.00
  closing                                              £   -55.00

```
(from the refund run). Transfers in are noted on the target account as `transfer from NW-1001`.

</details>
