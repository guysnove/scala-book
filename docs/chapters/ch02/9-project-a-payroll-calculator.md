---
chapter: 2
lesson: 9
---

# Project: a payroll calculator

## The project: a weekly payslip

<div class="cards"><div><h4>The business problem</h4><p>Northwind’s shop managers work out the weekly pay and expenses by hand, in a spreadsheet. Mistakes cost money and trust.</p></div><div><h4>Input</h4><p>Name, hourly rate, hours worked, miles driven for work, meal receipts.</p></div><div><h4>Rules (invented for practice)</h4><p>40 normal hours; overtime is paid 1.5 times. Tax: 20% of the pay above £240. Pension: 5% of gross pay. £0.45 per mile; meals are refunded up to £25.</p></div><div><h4>Output</h4><p>A clear payslip: every line explained, every amount exact to the penny.</p></div></div>

Time to put everything together in a project. The business problem: Northwind’s shop managers work out each employee’s weekly pay and expenses by hand, in a spreadsheet. Mistakes happen, and a wrong payslip costs money and trust. We’ll write a program that does it correctly every time. The inputs, typed at the keyboard: name, hourly rate, hours worked, miles driven for work, and the total of meal receipts. The rules.

I’ve invented them for practice; they’re deliberately simple and they are not real tax law. 40 hours a week at the normal rate; hours above 40 are overtime, at one and a half times the rate. Tax: 20% of pay above £240 a week. Pension: 5% of gross pay. Expenses: 45 pence per mile, and meals refunded up to £25 a week. And the output: a clear payslip, where every line is explained, and every amount is exact to the penny.

## The plan, before any code

{{diagram 02-110}}

As in Chapter 1, we plan before we code. Four steps. One: write the company’s rules as named, fixed values. Two: read this week’s facts from the keyboard, and convert them to exact numbers. Three: calculate, one small step at a time, each with a clear name. Four: print the payslip. We haven’t learned if statements yet; that’s Chapter 3. It turns out we don’t need them: min and max will do the choosing.

## Step 1: the rules

{{code 02/payroll-calculator/src/main/scala/Payroll.scala 1-15}}

The comment at the top says clearly that the pay rules are invented. Then every rule is a `val` with a clear name and a comment. All are `BigDecimal`s, created from text, so they’re exact. Note that 20% is written as 0.20.

Why give every number a name, instead of writing 0.20 in the middle of a calculation? Because when the business changes a rule, you change one clearly named line, and a reader can see every rule in one place. Numbers without names in code are called magic numbers, and they’re a classic source of bugs.

## Step 2: read the facts

{{code 02/payroll-calculator/src/main/scala/Payroll.scala 17-27}}

For each fact: print a question, then read the answer. For the name, `trim` removes any stray spaces. The rate: read the line, trim it, and convert the text to a `BigDecimal`. Converting from text keeps it exact: 18.50 stays exactly 18.50. Hours, miles and meals, the same way. If a user types a word instead of a number, this will stop with a `NumberFormatException`, as you saw earlier; we’ll handle that properly in Chapter 3.

## Step 3: calculate

{{code 02/payroll-calculator/src/main/scala/Payroll.scala 29-47}}

This is the heart of the program. `normalHours` is `hours.min(standardHours)`: the smaller of the two. 46 hours give 40; 30 hours give 30. `overtimeHours` is `(hours - standardHours).max(0)`: the larger of that and zero. 46 gives 6; 30 gives -10, so `max` picks 0. Two lines, and no “if”.

Gross pay is the normal pay plus the overtime pay, rounded half up to two decimal places. Taxable pay is gross minus the tax-free amount, but never below zero: `max(0)` again. Tax is 20% of that, and the pension is 5% of gross. Expenses are the miles times the mileage rate, plus the meals, capped at the limit with `min`. Finally, `gotOvertime` is a `Boolean`.

Look at the whole calculation: every step is a `val`, with a name that says what it is, and each one uses only values defined above it. You could check each line on a calculator. That’s what readable code looks like.

## Step 4: print the payslip

{{code 02/payroll-calculator/src/main/scala/Payroll.scala 49-66}}

`"-" * 44` makes a line of 44 dashes: a string times a number repeats it. Each line of the payslip uses `f`. Inside it, the label is itself built with `s`, then padded to 32 characters with `%-32s`, and the amount is aligned right in ten characters with `%10s`. That’s how every pound sign and every amount lines up in a column.

## Run it

{{output 02-115}}

Amara Okafor earns £18.50 an hour. She worked 46 hours, drove 32 miles, and has meal receipts of £31.40. Her payment is £767.27. Run the program yourself, in the box above, with your own numbers.

## Check it by hand, once

| Line | By hand | Program |
|---|---|---|
| Gross | 40 × 18.50 = 740.00; 6 × 27.75 = 166.50; together 906.50 | 906.50 ✓ |
| Tax | (906.50 − 240.00) × 0.20 = 666.50 × 0.20 = 133.30 | 133.30 ✓ |
| Pension | 906.50 × 0.05 = 45.325, rounded half up: 45.33 | 45.33 ✓ |
| Net | 906.50 − 133.30 − 45.33 = 727.87 | 727.87 ✓ |
| Expenses | 32 × 0.45 = 14.40; meals: the smaller of 31.40 and 25.00 | 39.40 ✓ |
| Total | 727.87 + 14.40 + 25.00 = 767.27 | 767.27 ✓ |

Here’s a professional habit: check a program’s result by hand, at least once, before trusting it. The pension is the interesting line. That half penny is exactly why rounding rules must be written down. A hand check like this becomes an automated test in Chapter 7, so the computer repeats it every time the code changes.

## Think like a tester

| Case | Why it matters | Tried with |
|---|---|---|
| more than 40 hours | overtime is paid 1.5 times | Amara |
| fewer than 40 hours, pay near the tax-free limit | no overtime, small tax | Ben |
| exactly 40 hours | the boundary: no overtime, no negative hours | Chloe |
| meals under the limit | `min` must not raise the amount | Chloe |
| a part of an hour (7.5 hours at £12.35 = 92.625) | the normal pay must be rounded too | Dana |
| miles that give half a penny (12.5 × 0.45 = 5.625) | the rounding rule: half up, 5.63 | Chloe |
| pay below £240 | tax must be 0, not negative | the exercises |

One more professional habit. A single successful run proves very little. Ask instead: which inputs would prove each rule works? More than 40 hours tests overtime: Amara did that. Fewer hours, with pay just above the tax free limit, tests the small tax amount: Ben, next. Exactly 40 hours tests the boundary, where bugs love to hide: no overtime, and certainly no negative overtime.

Meals under the limit test that min doesn’t raise the amount. And 12 and a half miles gives £5.625: half a penny, which tests the rounding rule. And pay below £240 must give zero tax. That one’s yours, in the exercises. Lists like this become automated tests in Chapter 7.

## A second case finds a small bug

{{output 02-118}}

Ben Hughes worked 22.5 hours, with no miles and no meals. `min` and `max` did their job without any “if”. But look at the line for the meals: a plain 0, not 0.00. We typed 0, a `BigDecimal` with no decimal places, and `min` kept it as it was.

That is a small bug in the output, found by testing a second case. The fix is one call, `setScale(2)`, and it’s part of an exercise. Real programs are full of little things like this, and testing different cases is how you find them.

## Half an hour that stopped the program

{{output 02-118b}}

Dana Price worked 7.5 hours at £12.35. That is exactly £92.625: half a penny again, this time in the normal pay. The first version of this program printed the normal pay with `setScale(2)`, without a rounding rule. For 740.00 that is fine. For 92.625, Scala refuses to guess, and the program stopped with an `ArithmeticException: Rounding necessary`.

The fix is the second value in `setScale(2, RoundingMode.HALF_UP)`: it says how to round. Now the payslip shows £92.63. The mistake stayed hidden as long as everyone in the tests worked a “nice” number of hours. That is why the list above now has a case with a part of an hour.

One more detail about rounding. With 42 hours at £12.35, the overtime rate is exactly £18.525. The payslip shows it as £18.53, but the program calculates with the exact rate: 2 × 18.525 = £37.05, not 2 × 18.53 = £37.06. Round only what you show, not what you still calculate with.

## Exactly on the boundary

And the boundary case: Chloe Martin, £15 an hour, exactly 40 hours, 12 and a half miles, and meals of 12.80. Overtime: zero hours, zero pounds, and overtime flag false. Gross £600; tax, 20% of 360, 72; pension 30; net 498. Travel: 12 and a half times 45 pence is £5.625, rounded half up to 5.63. Meals 12.80, under the limit, so paid in full. Total, £516.43. Every rule checked, and every one correct.

{{ask 02-120}}
