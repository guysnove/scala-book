---
chapter: 4
lesson: 5
---

# Project: a bank

## The design

{{diagram 04-055}}

The project is an extensible customer and transaction management system, for our invented bank, with synthetic data. The goal isn’t more features than Chapter 3. It’s a better design: one where new requirements are cheap to add. Four files, each with one job. Model holds the data types: case classes and sealed traits. Rules holds the business rules, one small class per rule, all sharing a Rule trait. Ledger owns the changing balances, hidden behind a small interface, and applies each transaction after checking every rule. Main loads the files, feeds the transactions through, and prints a report.

## The data

{{code 04/bank-system/data/customers.csv 1-4}}

Three invented customers, each with a segment: Amara is standard, Ben is a student, Chloe is premium. The segment will decide their overdraft limit.

{{code 04/bank-system/data/accounts.csv 1-5}}

Four accounts. Amara has a current account with £250 and a savings account with 3,000. Ben has a current account with £40; Chloe, one with 5,200.

{{code 04/bank-system/data/transactions.csv 1-15}}

And 14 transactions over a fortnight, with four types: deposits, withdrawals, payments with a category, and transfers to another account. Some are designed to break rules: a gambling payment, a large withdrawal, two withdrawals in one day, and a transaction for an account that doesn’t exist.

## The model: customers and segments

{{code 04/bank-system/src/main/scala/bank/Model.scala 1-31}}

`Model.scala` starts with `package bank`. A package groups related files under one name, like a folder; every file in the project starts with the same line. Segment is a sealed trait with three case objects. A case object is a case class with no data: just a named value. Using these instead of the strings standard, student, premium means a typo like Studnet is a compile error, not a silent bug. The companion object parses text into a segment, and fails loudly with a clear message for anything unknown. And a Customer is a case class: an id, a name, a segment.

## The model: accounts, transactions, decisions

{{code 04/bank-system/src/main/scala/bank/Model.scala 20-38}}

`AccountKind`: current or savings. An Account: its number, its customer’s id, its kind, and its opening balance. Notice the account doesn’t hold a changing balance: it’s an immutable record. The changing part lives in the ledger. The Transaction ADT. Every transaction has a date, an account and an amount, declared in the trait. Four case classes, each with its own extra detail: a source, an ATM, a category, a destination. And Decision: Accepted, or Rejected with a reason. Instead of returning true or false, a rule returns a decision that explains itself.

## The rules

{{code 04/bank-system/src/main/scala/bank/Rules.scala 1-29}}

`Context` bundles everything a rule may look at: the transaction, the account, the customer, the balance right now, and how much was withdrawn today. Remember the validate function with nine parameters in Chapter 3? This is the repair: one case class instead of nine loose values. The Rule trait: a name, and check, which takes a context and returns a decision. That’s the whole contract. The simplest rule: the amount must be positive. Blocked categories: a payment whose category is in the blocked list is rejected, with the category in the reason. Everything else, case underscore, is accepted. Each rule checks exactly one thing.

## The limits

{{code 04/bank-system/src/main/scala/bank/Rules.scala 30-55}}

The `DailyWithdrawalLimit` uses the context’s withdrawn today. And the overdraft limit has three numbers, for standard customers, students and premium customers. `limitFor` matches on a tuple: the account kind and the customer segment together. A savings account: zero, never overdrawn, whoever owns it. A student’s current account: the student limit. Premium: the premium limit. Anyone else: standard. Four lines of match replace a tangle of if statements. And check: if the balance minus the amount would go below minus the limit, reject, with the limit in the reason. Deposits are always fine.

## The ledger: private balances

{{code 04/bank-system/src/main/scala/bank/Ledger.scala 1-31}}

`AccountState` holds the changing state of one account: the account, and its customer. The balance and the list of accepted withdrawals are private vars. Nothing outside this class can change them. Reading is public: `currentBalance`, and `withdrawnOn`, which adds up the withdrawals of one date. An earlier version remembered only the last day and its total. Then three withdrawals, dated the 1st, the 2nd and again the 1st, could pass the daily limit, because the second date erased the total of the first. A list of withdrawals gives the right answer in any order. And changing is open only to the `bank` package: `private[bank]`. So Main can read balances, but only the ledger, inside the package, can change them, and only through these two methods. Every change goes through one place, which also rounds to pence.

## The ledger: check, then apply

{{code 04/bank-system/src/main/scala/bank/Ledger.scala 32-64}}

`find` looks up an account by number, and returns an Option: Some state, or None if there’s no such account. The caller is forced to handle the missing case. `process` starts there: an unknown account is rejected straight away. Otherwise it builds the Context for this transaction. Then it runs every rule in order. The decision starts as accepted, and the first rule that rejects wins; the rest are skipped. Notice: the ledger doesn’t know any particular rule. It only knows the Rule trait. That’s programming to an interface.

Then a match on the decision. Rejected: return it, with no fee, and change nothing. Accepted: the transaction is applied, with another match, this time on its type. A transfer also credits the target account if it’s in our bank; if not, the money simply leaves the bank. And if the transaction took the balance from zero or more to below zero, an overdraft fee is charged. `process` returns two things at once, as a tuple: the decision, and the fee.

## The main program

{{code 04/bank-system/src/main/scala/bank/Main.scala 28-70}}

`parseTransaction` turns a line of the CSV into the right case class, with a match on the type column, and fails loudly on an unknown type. A tuple on the left of the equals sign gives four names at once: date, account, amount, detail.

{{code 04/bank-system/src/main/scala/bank/Main.scala 28-58}}

The rules are a `List[Rule]`: five objects, each configured with its own values. This list is the bank’s policy, in one readable place. The ledger is created with the accounts, customers, rules, and a £15 overdraft fee. And the loop: for each line, parse it, process it, and turn the decision into text with a match. Accepted with a fee, accepted, or rejected with its reason.

## Run it

{{output 04-068}}

First come the names of the rules, then one line for each transaction. Amara withdraws £300, and it’s accepted. Another £350 on the same day is rejected: over the daily limit of 600. Ben pays £420 for travel, with £360 in his account. That takes him to -£60, within his student limit of £100, so it’s accepted, plus the fee of £15. A few days later, his groceries for £30 would take him to -£105: rejected.

Chloe’s withdrawal of £650 is above the limit for one withdrawal, premium or not. And NW-9999 is an unknown account. Every decision is explained. Now comes the real test of a design: changing requirements.

## New requirement 1: a rule for students

<p class="key">“Students may not make a single payment over £300.”</p>

New requirement number one, from the bank’s product team: students may not make a single payment of more than £300. In Chapter 3’s design, we’d edit the validate function and add a parameter. Here, how many existing files have to change? Let’s see.

{{code 04/bank-system/extensions/StudentRule.scala.txt 1-10}}

Only a new file, `StudentRule.scala`. `StudentPaymentCap` is a rule, with a cap. It matches on the pair, segment and transaction: a student’s payment above the cap is rejected; everything else is accepted. Nothing in it touches the ledger.

In `Main`, there is one new line in the list of rules. That’s the whole change: one new class, one new line. Model, Rules and Ledger are untouched. That’s the open-closed principle in practice: open for extension, closed for modification.

{{output 04-074}}

Run it. The list of rules now ends with the new one. And Ben’s travel payment of £420 is rejected: students may not pay more than £300 at once. Which changes the rest of his fortnight: with no travel payment and no fee, his grocery shop is now accepted, and he ends at £330 instead of -£75. Every other account is exactly as before.

## New requirement 2: standing orders

<p class="key">“Add a new transaction type: StandingOrder.”</p>

New requirement number two is harder: a new kind of transaction, a standing order, a regular payment to a payee. This time it’s new data, not a new rule, and every piece of code that handles transactions may need to know about it. In a big system, finding all those places is the hard part. This is where the sealed trait helps.

We add one line to `Model.scala`: case class `StandingOrder`, extending Transaction. It has to go in the same file, because the trait is sealed. Then, without us searching for anything, the compiler points at `Ledger.scala`: match may not be exhaustive, it would fail on `StandingOrder`. It has found the one place that applies transactions.

{{output 04-077}}

The message gives the file and the line: `Ledger.scala`, line 48. Remember: in Scala 2 this is only a warning. We treat it as a to-do list.

We add one case to the ledger’s match: a standing order takes its amount off the balance. Compile again: no warnings, success. The rules didn’t need to change, because they look at the amount, which every transaction has. A new kind of data, and the compiler showed us exactly where to update. That’s why data engineers model records as sealed traits and case classes.

{{ask 04-079}}
