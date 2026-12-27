---
chapter: 3
lesson: 1
---

# Thinking like a programmer

## Computational thinking: four habits

<div class="cards"><div><h4>Decomposition</h4><p>Break a big problem into small ones you can solve one ata time.</p></div><div><h4>Pattern recognition</h4><p>Notice what repeats: the same check for every transaction is one loop, not thirteen copies.</p></div><div><h4>Abstraction</h4><p>Ignore details that don’t matter now; give the rest names: validate, fee, newBalance.</p></div><div><h4>Algorithms</h4><p>Write the exact steps, in order, so precisely that a machine could follow them.</p></div></div>

Before any new Scala, a way of thinking that professionals use constantly, often without naming it: computational thinking. Four habits. Decomposition: break a big problem into small ones. Check a bank account sounds big; check one transaction against one rule is small. Pattern recognition: notice what repeats. Every transaction gets the same checks. That’s not 13 pieces of code; it’s one piece, in a loop.

Abstraction: ignore the details that don’t matter right now, and give the important ideas names. Validate, fee, new balance. Once a function is named and working, you can use it without thinking about its insides. And algorithms: write the exact steps, in order, as you did in Chapter 1. These four habits are what turn a vague business request into a program. Let’s apply them.

## Decomposition, drawn

{{diagram 03-004}}

Let’s apply decomposition to this chapter’s project, before writing any code. The whole problem: check an account’s month of transactions. Too big to think about in one go. Split it into four smaller problems: read the rules; read the transactions; check each transaction; and report. Each one is something you could explain to a colleague in a sentence. Each will become one or two functions.

And keep splitting the hard parts. Check each one becomes: is the amount a number? Is it positive? Is the category blocked? Is it over a limit? Would it exceed the overdraft? Now every box is small enough to write in a few lines, and to test on its own. When a problem feels too hard, it usually means you haven’t decomposed it far enough.

## A four-step method for any problem

<div class="cards"><div><h4>1: Understand</h4><p>Restate the problem in your own words. What are the inputs, the outputs, the rules? Work one example by hand.</p></div><div><h4>2- Plan</h4><p>Decompose; write pseudocode; decide on the functions and their inputs and outputs.</p></div><div><h4>3 - Carry out</h4><p>Write a little, run it, check it, repeat — as in Chapter 2’s live coding.</p></div><div><h4>4 - Look back</h4><p>Check against your hand example and edge cases. Could it be simpler? What would you reuse?</p></div></div>

Here’s a method that works for any programming problem, adapted from the mathematician George Pólya’s classic book How to Solve It. One: understand. Restate the problem in your own words. What goes in, what comes out, what are the rules? And always work one example by hand: if you can’t do it by hand, you can’t program it. Two: plan. Decompose, write pseudocode, and decide which functions you’ll need, with their inputs and outputs.

Three: carry out the plan, in small steps: write a little, run it, check it. Four: look back. Compare the result with your hand worked example and with edge cases. Could it be simpler? Which parts could you reuse next time? Most beginners skip steps one and four; they’re exactly where professionals spend the most time. Later in this chapter, we’ll use this method on a fresh problem, a loan repayment schedule.

## From a business request to pseudocode

**The request.** “Customers may go overdrawn, but not by more than £200. If a payment takes them below zero, charge a £15 fee.”

**The pseudocode.**

```text
IF balance - amount < -200 THEN
  reject
ELSE
  wasInCredit ← balance >= 0
  balance ← balance - amount
  IF wasInCredit AND balance < 0 THEN
    balance ← balance - 15
```

Here’s a real style of business request, about overdrafts. Customers may go overdrawn, but not by more than £200. If a payment takes them below zero, charge a 15 pound fee. Clear to a person; full of decisions a program must make exactly. Pseudocode is a halfway house between English and code: precise steps, written for humans, with no worries about syntax. If the balance minus the amount is below minus 200 reject.

Otherwise, remember whether the account was in credit, take the money, and if it was in credit and now isn’t, charge the fee. Writing it out like this exposes questions the request didn’t answer. Is the fee charged only when crossing zero, or on every payment while overdrawn? Can the fee itself push the balance beyond minus 200? Ask these before coding; they’re business decisions. Our project answers them one way, and the exercises explore another.

## The same rule as a flowchart

{{diagram 03-007}}

The same algorithm as a flowchart, which some people find easier to check. Diamonds in classic flowcharts, orange boxes here, are decisions with a yes and a no. Yes: reject, with a reason. No: take the money. Then a second decision: did we just cross zero? If yes, charge the fee. Every decision in a flowchart becomes an if, or a match, in Scala. Let’s learn those now.

{{ask 03-008}}
