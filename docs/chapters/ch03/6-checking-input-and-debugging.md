---
chapter: 3
lesson: 6
---

# Checking input, and debugging

## Validating input

### Ask again until the answer is valid

{{code 03/control-flow/src/main/scala/AskAgain.scala 1-23}}

In Chapter 2, typing “forty” in words crashed the payroll program. Now we can fix that, with a loop, a match and a function. `readHours` keeps asking until it gets a valid answer. `result` starts at -1, which means “not yet valid”, and the `while` loop repeats as long as `result` is negative.

Inside the loop, the program prints the question and reads a line of text. Then comes `text.toDoubleOption`. Unlike `toDouble`, it never crashes. It gives back `Some` with the number, if the text is a number, or `None`, if it isn’t. We match on it:

- `Some(h)`, with `h` between 0 and 100: valid, so store it.
- `Some(h)` otherwise: a number, but not believable.
- `None`: not a number at all.

The last line, `result`, is the function’s value, once the loop has ended. Run the program and be a difficult user: type “forty”, then 140, then 37.5.

No crash, a clear message each time, and the program only continues with valid data. That’s exactly the attitude of a data pipeline: never trust input, check it, and handle the bad cases deliberately.

## Debugging

### See what your program does

<p class="key">Set a breakpoint, run in debug mode, inspect the variables, step, continue.</p>

When a program gives the wrong answer, beginners add println statements everywhere and guess. There’s a better tool: the debugger. It pauses your program at a line you choose, called a breakpoint, shows you the value of every variable at that moment, and lets you run one line at a time. The routine: set a breakpoint; run in debug mode; inspect the variables; step forward a line at a time; continue to the next breakpoint. Let’s do it on the banking project.

### Stop at a breakpoint

{{picture 03-057 | VS Code while a program is being debugged. The program has stopped at the first line of validate, which is marked in yellow. On the left is a list of all variables with their values: the kind is DEPOSIT, the amount is 1850.00, and the balance is 250.}}

This is the banking calculator from the next lesson. Put the cursor on the first line of `validate`, and press F9. A red dot appears in the margin: a breakpoint. Then choose “Debug: Start Debugging” from the Command Palette. When the program reaches the breakpoint, it stops before running that line, and highlights it in yellow.

On the left, the Variables section lists every variable at this point, with its current value. This is the first transaction: the kind is DEPOSIT, the amount is 1850.00, the category is SALARY, and the balance is the opening balance, 250. You’re looking inside a running program. Above the editor is a small toolbar: continue, step over, step into, step out, restart and stop. And below the variables is the call stack: `validate` was called from the loop in `main`.

### Step by step

| Key | What it does |
|---|---|
| F9 | set or remove a breakpoint on this line |
| F5 | start debugging; later: continue to the next breakpoint |
| F10 | step over: run exactly one line |
| F11 | step into the function that this line calls |
| Shift+F11 | step out of this function |
| Shift+F5 | stop debugging |

Pressing F10 runs one line, and pauses again. The amount is a number, so the first `if` was false, and we’re now on the next line, the check for a positive amount. You can see which way each `if` goes, line by line.

### Predict, then check

{{picture 03-059 | The debugger at the fourth transaction. The kind is WITHDRAWAL, the amount is 350.00, and withdrawnToday is 300.}}

F5 continues running until the breakpoint is reached again. After three presses, we’re at the fourth transaction: a withdrawal of 350. And look at `withdrawnToday`: 300, from the earlier withdrawal that day. 300 plus 350 is more than the daily limit of 600, so we can predict, before stepping, that this one will be rejected. That’s exactly how you use a debugger: predict, then check.

In a long loop, you can right click a breakpoint and add a condition, such as `kind == "WITHDRAWAL"`, so the program only pauses when that’s true. Use the debugger whenever a result surprises you: pause just before the wrong value appears, and check each variable against what you expected. The first variable that differs from your expectation is where the bug is.

{{ask 03-067}}

## Problem solving in practice

### A loan repayment schedule

Let’s use everything from this chapter on a fresh problem, with the four-step method. A customer borrows £1,000 at 1% interest a month, and repays a hundred pounds a month. How many months until it’s repaid, and how much interest will they pay in total? Step one, understand: work one month by hand. Interest on 1,000 at 1% is ten pounds.

The balance becomes 1,000 plus ten minus a hundred: 910. Step two, plan: one month is a small calculation, a function; repeating it until the balance reaches zero is a while loop; and the last month needs care, because the remaining balance will be less than a full payment. Step three is to build it, in three small parts.

### Part 1: one month

{{code 03/control-flow/loan-steps/step1.scala.txt 1-11}}

This is just one month, exactly as worked by hand. The interest is balance times rate, and the new balance is balance plus interest minus payment.

{{output 03-062}}

The numbers are right, but with four decimal places, because multiplying two `BigDecimal`s with two decimal places each gives four. We need rounding to pence. A small step, a small surprise, an easy fix.

### Part 2: a function, and a loop

{{code 03/control-flow/loan-steps/step2.scala.txt 1-20}}

`interestFor` becomes a function that rounds to pence. Then a while loop: while the balance is above zero, add one to the month, calculate the interest, update the balance, and print a line.

{{output 03-064}}

Look at month 11: the balance is -£41.02. The customer overpaid! The loop was right to stop, but the last payment should only be what’s still owed. That is exactly the special case we predicted in the plan. Good thing we ran it.

### Part 3: the last payment

{{code 03/control-flow/loan-steps/step3.scala.txt 8-24}}

`thisPayment` is the regular payment or the amount still owed, balance plus interest, whichever is smaller: `payment.min`. We also add up the total interest, and print a summary after the loop.

{{output 03-066}}

Now there are ten payments of £100, then a final payment of £58.98, which leaves exactly zero. The loan is paid off in 11 months, with £58.98 of interest in total.

The last step is to look back. Does it match the hand calculation for month 1? Yes. Is the total believable? All payments together are £1,058.98, minus the £1,000 borrowed: £58.98. And what can we use again? `interestFor` could go straight into another program. Understand, plan, carry out in small steps, look back: that’s how you’ll tackle every project in this book.
