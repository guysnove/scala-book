---
chapter: 6
---

# Practice for chapter 6


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong.

{{exercise either-parse}}

{{exercise for-either}}

## Guided exercises

### 1. A safe currency converter

1. `sealed trait FxError` with `UnknownCurrency(code)` and `BadAmount(text)`.
2. `rate(code): Either[FxError, BigDecimal]` from `Map("GBP" -> 1, "EUR" -> 0.86, "USD" -> 0.79)` (value of one unit in pounds).
3. `convert(amountText, from, to): Either[FxError, BigDecimal]` with a for-comprehension, rounded to 2 places.
4. Try `("100", EUR, GBP)`, `("100", GBP, USD)`, `("abc", EUR, GBP)`, `("50", JPY, GBP)`; print each with `fold`.

<details markdown="1"><summary>Show the answer</summary>

```
100 EUR -> GBP: 86.00 GBP
100 GBP -> USD: 126.58 USD
abc EUR -> GBP: ERROR BadAmount(abc)
50 JPY -> GBP: ERROR UnknownCurrency(JPY)

```
Check: 100 × 1 / 0.79 = 126.58.

</details>

### 2. A generic Result summary

`def summarise[E, A](results: List[Either[E, A]]): (Int, Int, List[E])` returning (successes, failures, the first three errors). Use `partitionMap`. Call it on `List(Right(1), Left("x"), Right(2))` and on a list of your converter’s amount validations.

<details markdown="1"><summary>Show the answer</summary>

```
(2,1,List(x))
(2,4,List(BadAmount(abc), BadAmount(-5), BadAmount()))

```

</details>

### 3. Futures with a time limit

`fetch(name, millis): Future[String]`. Start Cardiff (300 ms), Bristol (500 ms) and Swansea (2000 ms) together. Wait at most one second for each, one after another, with `Try(Await.result(f, 1.second))`; print "timed out" for the slow one. Predict the total time first: 1 s, about 1.5 s, or 2.8 s?

<details markdown="1"><summary>Show the answer</summary>

```
Cardiff ok
Bristol ok
Swansea timed out
total 1732 ms

```
Not 1 s and not 2.8 s: the Futures run in parallel, but the program waits for them one after another. Cardiff and Bristol are done by about 0.5 s; the one-second wait for Swansea then starts at about 0.5 s and expires at about 1.5 s; the rest is start-up overhead (the exact figure varies).

</details>

### 4. A new error type for the project

In `async-ingestion`, add `LargeAmount(file, line, amount)` for amounts over £5,000. Let the compiler show you where to update; describe it; add a check in `Validate.line`. Append `SWA-0018,2026-11-25,NW-4001,PAYMENT,7500.00` to the Swansea file. Check that exactly that line is rejected.

<details markdown="1"><summary>Show the answer</summary>

`branch-swansea.csv:18: £7500.00 is above the £5,000 limit` appears; Errors (9); Swansea 17 lines, 14 accepted, 3 rejected; accepted total still 53 (the new line is the one rejected).

</details>

## Independent exercises

### A. Retry

`def retry[A](times: Int)(op: () => Future[A]): Future[A]`: retry a failing Future up to `times` attempts in total. Test with an operation that fails twice and then succeeds, and with too few attempts.

<details markdown="1"><summary>Show the answer</summary>

```
  failed (attempt 1 failed); 4 attempts left
  failed (attempt 2 failed); 3 attempts left
succeeded on attempt 3
  failed (attempt 1 failed); 1 attempts left
gave up: attempt 2 failed

```
`recoverWith` (not `recover`) because the fallback is itself a Future.

</details>

### B. A Validator type class

`trait Validator[A] { def validate(a: A): List[String] }`, instances for `Customer(id, name, email)` and `Account(number, opening)`, and `def validateAll[A: Validator](xs: List[A]): List[String]`.

<details markdown="1"><summary>Show the answer</summary>

```
List(C002: empty name, C002: bad email 'ben.example.com')
List(bad account number 'NW-12', NW-12: negative opening)

```
`[A: Validator]` is shorthand for an implicit `Validator[A]` parameter; `implicitly[Validator[A]]` fetches it.

</details>

### C. Thread-safe counting

Count transactions per account from four Futures at once: first by updating one shared `mutable.Map` (observe the result), then with each Future building its own Map and merging at the end. Compare both with the expected counts.

<details markdown="1"><summary>Show the answer</summary>

```
shared mutable Map:  List((NW-1001,227070), (NW-2001,188383), (NW-3001,222711))  (finished: true)
no shared state:     List((NW-1001,266666), (NW-2001,266667), (NW-3001,266667))
expected:            List((NW-1001,266666), (NW-2001,266667), (NW-3001,266667))

```
The shared mutable Map lost about 160,000 updates silently. A mutable `HashMap` updated from several threads can also be corrupted or throw; never share one.

</details>
