---
chapter: 5
lesson: 7
---

# Project: transaction analytics

## The pipeline

{{diagram 05-065}}

The project is to process and summarize three months of financial transactions, for our invented bank, using functional programming. The design is a pipeline. Reading the file is a side effect, so it happens at the edge. Parsing turns each line of text into an `Option[Transaction]`: Some, if the line is valid, None if not.

Pure: text in, value out. The analysis is a set of small pure functions: grouping, folding, scanning. And printing, the other side effect, happens at the other edge. Pure in the middle, effects at the edges: the shape of almost every good data pipeline, including the Spark jobs you’ll write later.

## The data

{{code 05/transaction-analytics/data/transactions.csv 1-20}}

The file has 39 synthetic transactions, September to November. Each has an id, a date, an account, a type, a category, a merchant and an amount. Like real exports, it contains problems. T017 has a comma inside its amount, `12,50`, so the line has eight fields instead of seven. The amount of T018 is “abc”. Further down there’s a missing field, an unknown type, a negative amount, and a date in month 13.

## The model

{{code 05/transaction-analytics/src/main/scala/analytics/Model.scala 1-16}}

The kind of transaction is a sealed trait with three case objects, so it can only be one of three values. A Transaction case class, with a real date type, `LocalDate`, from Java’s time library, instead of a string. `signed` gives the amount with a sign: money in is positive, money out negative. That one small method makes every balance calculation a simple sum. `month` gives the year and month, like `2026-11`, for grouping. And `AccountInfo` comes from a second file: number, owner, opening balance.

## Parse: every line is checked

{{code 05/transaction-analytics/src/main/scala/analytics/Parse.scala 1-39}}

`kind` turns text into Some kind, or None for anything unknown. `date` tries to parse a date; Try catches the exception that `LocalDate` throws for something like month 13, and `toOption` turns failure into None. `amount`: it must be a number, it must be positive, and it may have at most two decimals. `opening` is for the opening balance of an account, which has a different rule: a new account can start at zero, so zero is allowed. And `transaction` puts it together.

First, the line must have exactly seven fields. Then a for expression over Options: the id and the account may not be empty. And if the date, the kind and the amount are all Some, yield a Transaction; if any one of them is None, the whole result is None. The `-1` in `split` keeps empty fields, so a missing amount is noticed rather than ignored.

## Analyze: small pure functions

{{code 05/transaction-analytics/src/main/scala/analytics/Report.scala 1-30}}

`spending` keeps everything that isn’t a deposit. `totalsByCategory`: `groupMapReduce` by category, adding amounts, then sorted largest first. `monthly` groups by month, sorts by month, and for each month works out money in and money out, returning a tuple of three. `largest` sorts by amount, the largest first, and takes the first n.

`topMerchants` groups by merchant, summarizes each group as name, count and total, and sorts by count, then by total, both descending. Sorting by a tuple compares the first element, then the second. `runningBalance` uses `scanLeft` to produce every balance from the opening one, drops the opening with tail, and zips each transaction with the balance after it. And closing is a `foldLeft` of the signed amounts. Each function is a few lines, pure, and testable on its own.

## Main: the edges

{{code 05/transaction-analytics/src/main/scala/analytics/Main.scala 1-22}}

`readLines` reads a file, drops the header, and always closes the file, thanks to try and finally. `money` formats an amount with a pound sign and thousands separators. `parsed` pairs each line with its parse result, so we keep the original text for error reports. `flatMap` over the results keeps only the valid transactions.

And collect, which is a filter and a map in one, picks out the lines whose result is None. The accounts file is parsed the same way, and an account that can’t be read is reported too. And the counts, and every rejected line, are printed. Nothing is dropped silently: in data engineering, a silently dropped record is a wrong answer that nobody notices.

{{code 05/transaction-analytics/src/main/scala/analytics/Main.scala 26-52}}

The report: each section calls one pure function and prints its result with foreach. Spending by category. Monthly figures, destructuring each tuple. Every account, with its closing balance from the fold. And Ben’s running balance. `find` returns an Option, and foreach on an Option runs only if it’s Some, so if the account didn’t exist, this section would simply be skipped.

## The result

{{output 05-073}}

There are 39 lines: 33 are valid and six are rejected, and each rejected line is shown. All three accounts are valid. Rent is by far the largest cost. The money coming in is the same each month: two salaries and Ben’s student loan. The money going out rises slightly from September to November.

## The second part of the report

{{output 05-074}}

Look at Ben’s running balance, made with `scanLeft`. Each line shows the signed amount and the balance after it, ending at 547.85, matching his closing balance above. Two different functions, a fold and a scan, agree: a good sign.

## A new wish: compare two months

{{code 05/transaction-analytics/extensions/Trend.scala.txt 1-15}}

The bank’s analysts have a new wish: show how spending in each category changed from October to November, as a percentage. In a functional design, a new report is a new pure function, built from the same pieces, plus one call in Main.

A local function, totals, computes one month’s category totals, reusing spending and `groupMapReduce`. The union of both months’ categories, so a category that appears in only one month isn’t lost; `getOrElse` supplies zero for the missing side. And the percentage change, as an Option: if October was zero, a percentage makes no sense, so it’s None, and the report will say new.

In `Main`, one new section calls it. Nothing else changed.

{{output 05-078}}

The new section. Cash halved, −50%. Eating out dropped to zero, −100%. Groceries and utilities appear only in November: new. Rent unchanged, 0%. Subscriptions up 15.1%. Every number comes from the same validated transactions as the rest of the report.

{{ask 05-079}}
