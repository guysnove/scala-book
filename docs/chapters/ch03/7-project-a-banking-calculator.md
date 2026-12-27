---
chapter: 3
lesson: 7
---

# Project: a banking calculator

## The project

<div class="cards"><div><h4>The problem</h4><p>Northwind Savings (invented) must check every transaction against its rules, explain every rejection, and change rules without new code.</p></div><div><h4>Input</h4><p><code>rules.conf</code> has the limits and fees. <code>data/transactions.csv</code> has the transactions of one account (synthetic).</p></div><div><h4>Rules</h4><p>Positive amounts, blocked categories, a maximum for one withdrawal, a daily limit, an overdraft limit, a fee for going overdrawn, a flag for large deposits.</p></div><div><h4>Output</h4><p>One line for each transaction: accepted, or rejected with the reason, and the new balance. Then a summary.</p></div></div>

The project. Northwind Savings, an invented bank, must check every transaction against its rules, explain every rejection, and be able to change the rules without changing the program. That last requirement is very common in real systems: limits and fees change more often than code should. Two inputs: a rules file, and a CSV file of transactions for one account, all synthetic.

The rules: amounts must be positive numbers; some categories are blocked; a maximum for a single cash withdrawal; a daily withdrawal limit; an overdraft limit; a fee when a payment takes the account below zero; and large deposits are flagged for review, as money laundering rules require in many countries. And the output: one line per transaction, accepted or rejected with the reason, the running balance, and a summary at the end.

## The rules, in a file

{{code 03/banking-rules/rules.conf 1-9}}

Lines starting with a hash are comments. Every other line is a key, an equals sign, and a value: the opening balance, the overdraft limit and fee, the withdrawal limits, the blocked categories separated by commas, and the threshold for flagging large deposits. Someone in the business could edit this file; they never need to see Scala.

## The transactions

{{code 03/banking-rules/data/transactions.csv 1-14}}

The file has a header line, then 13 transactions, each with a date, a type, an amount, a category and a description. They are designed to test every rule: a salary, normal payments, two cash withdrawals on the same day, a gambling payment, a negative amount, rent, a big withdrawal, a payment that crosses zero, an unknown type, a payment that would exceed the overdraft, a large deposit, and a corrupted amount. Each one is a test case for a rule, like the payroll cases in Chapter 2.

## Part 1 of the code: read the rules

{{code 03/banking-rules/src/main/scala/BankCalculator.scala 1-27}}

The code is organized in three parts, following our decomposition. Part 1 reads the configuration. `readLines` opens a file with `Source.fromFile`, reads all its lines into a List, and closes the file. The try and finally guarantee the file is closed even if reading fails; Chapter 6 explains that properly. `setting` finds the value for a key. It loops over every line; skips comments; splits each remaining line at the first equals sign, into at most two parts; trims spaces; and if the left part is the key we want, remembers the right part.

If the key never appeared, it throws an exception with a clear message, rather than continuing with a missing rule. Failing loudly on bad configuration is a professional habit. And money: setting, converted to a `BigDecimal`. Three small functions, each doing one thing.

## Part 2: small rules

{{code 03/banking-rules/src/main/scala/BankCalculator.scala 29-56}}

`isNumber` uses `toDoubleOption`, so “abc” can’t crash anything: it just answers false. `isBlocked` splits the list of blocked categories on commas and checks whether ours is among them. `validate` is the heart: it returns OK, or the reason for rejection. First: is the amount a number? Is it positive? Then a match on the type. Deposits are fine. For withdrawals and payments, the vertical bar meaning either: a chain of checks, in a deliberate order: blocked category, single withdrawal maximum, daily limit, overdraft limit.

Any other type: unknown. Returning a reason instead of just true or false is what makes the output explainable. And `newBalance`: add for deposits, subtract otherwise. Each of these functions takes everything it needs as parameters, which means each can be tested on its own, as you’ll do in Chapter 7.

## Part 3: the main program

{{code 03/banking-rules/src/main/scala/BankCalculator.scala 58-73}}

The file paths come from the command line arguments if given, otherwise defaults. `args.length` tells us how many words followed the program’s name. This is how one program can run with different rule files. Read the rules once, and give each one a clear name. And the running state, as vars, because they genuinely change as we go through the transactions: the balance, the current day, how much was withdrawn today, and the counters.

{{code 03/banking-rules/src/main/scala/BankCalculator.scala 77-99}}

The loop: for each line of the transactions file, dropping the header. Split it on commas; the `-1` keeps empty fields at the end, a detail that matters for CSV. Then name the fields. When the date changes, a new day starts: reset the daily withdrawal total. This relies on the file being in date order; an assumption worth writing down, and checking, as an exercise.

Then validate, with everything it needs. If accepted: update the balance; add withdrawals to today’s total; if the account was in credit and now isn’t, charge the fee, exactly as in our pseudocode; flag large deposits; count it. Otherwise count a rejection. And print one aligned line per transaction, using if as an expression to build the result text.

## Run it

{{output 03-075}}

Every decision is explained. The second cash withdrawal on 3 November is rejected, because 300 plus 350 is more than the daily limit of 600. The train tickets are accepted, but they take the balance below zero, so the fee of £15 is added: -137.40. The energy bill is rejected, because it would take the balance to -317.40, beyond the overdraft limit of 200. The sale of the car is accepted and flagged for review. Six transactions are accepted, seven rejected, and the closing balance is 7,362.60.

## Change a rule, not the code

{{output 03-076}}

Now the real benefit. The file `rules-relaxed.conf` raises the daily limit to 700 and unblocks gambling. Same program, run with that file name as an argument. The second cash withdrawal is now accepted, and so is the gambling payment. And look what that does further down: with less money in the account, the train tickets are now rejected for the overdraft limit, and the energy bill is accepted, with the fee. One rule change rippled through the whole month. This is why changes to business rules must be tested on realistic data before they go live, which leads us to this chapter’s case study.

## Every transaction is a test case

| Transaction | Tests the rule | Expected |
|---|---|---|
| 11-03, withdrawal of 350, after 300 | daily limit, and the daily reset | rejected |
| 11-04, payment of 49.99, gambling | blocked categories | rejected |
| 11-05, payment of -20.00 | the amount must be positive | rejected |
| 11-07, withdrawal of 650 | maximum for one withdrawal | rejected |
| 11-08, payment of 610, balance 487.60 | crossing zero costs a fee | accepted, with fee |
| 11-10, payment of 180, balance -137.40 | overdraft limit | rejected |
| 11-12, deposit of 7,500 | flag for large deposits | accepted, flagged |
| 11-12, payment of “abc” | not a number | rejected |

Let’s look back at the project the way a tester would. Every transaction in the file was chosen to test one rule. The second cash withdrawal on the third tests the daily limit; and because the earlier days had no withdrawals, it also checks that the daily total starts at zero each day. The gambling payment tests blocked categories; minus 20 the positive amount rule; 650 the single withdrawal maximum.

The train tickets test the fee when crossing zero; the energy bill, the overdraft limit; the car sale, the large deposit flag; and abc, the number check. If any rule were broken, one line of the output would change, and we’d see it. Designing data like this, where every row has a purpose, is a skill you’ll use for every pipeline you build.

## A missing rule, and a small bug in our message

{{output 03-078}}

One more test: what if the rules file is broken? Here, `rules-broken.conf` is a copy with the overdraft fee line deleted. The program stops immediately with an `IllegalArgumentException`: `rules.conf` has no setting `overdraft.fee`. Failing loudly, at the start, is exactly right: running a month of transactions without a fee rule would silently produce wrong balances. But read the message carefully: it says `rules.conf`, while the file we actually used was `rules-broken.conf`.

The message hard codes the default file name. Someone debugging this at night would look in the wrong file. A small bug, found by testing an unhappy path. The fix is to pass the path into setting, and it’s part of independent exercise C. Testing failure cases finds bugs that happy paths never will.

## Checking the summary by hand

| Step | Amount | Balance |
|---|---|---|
| opening balance | | 250.00 |
| salary, groceries, cash | +1850.00, -72.40, -300.00 | 1727.60 |
| rent | -1240.00 | 487.60 |
| train tickets, and the fee | -610.00, -15.00 | -137.40 |
| sale of the car | +7500.00 | 7362.60 |

Here is the summary, checked by hand. The result is exactly the program’s closing balance. The numbers agree, so we can trust the program, for this data at least.
