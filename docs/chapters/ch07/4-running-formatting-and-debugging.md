---
chapter: 7
lesson: 4
---

# Running, formatting and debugging

## Running the application

### Run it

{{output 07-044}}

Now with real files. The log shows the start, 64 transaction lines and four accounts read, and four warnings, one for each badly formatted line, with line numbers: a negative amount, seven fields instead of six, 31 November, an unknown type REFUND. Then 55 accepted, five rejected by the rules, and one overdraft fee. Three reports written, and Completed, exit code zero: nine problems in 64 lines is 14%, below the 25% limit.

### The summary report

{{output 07-045}}

`summary.txt`. The counts first. Then every account: opening, money in, money out, fees and closing. Ben’s student account went overdrawn: -£90.77, after a £15 fee. Spending by category, rent first. Rejections by reason: one each of five different rules. And the largest payments. Check one account by hand: Amara: 250 + 2,950 − 2,938.94 gives a closing balance of 261.06. The `SummarySpec` test checks that equation for every account, every time.

Plain text reports are easy to read, compare and attach to a ticket; the CSV files are for other programs, and the JSON summary in the independent exercise is for dashboards.

### The rejections report

{{output 07-047}}

`rejections.csv` has every problem, one per line, with its source, format or rule, the line number or transaction id, and the reason. Notice the reasons are quoted: expected six fields, found seven, contains a comma, which would otherwise break the CSV. That bug was found while building this project, and fixed. The rule rejections: a transaction dated in October, a payment of £6,400, above the limit of £5,000, the gambling payment, an unknown account, and a duplicate id. Nothing was silently dropped: 64 lines in, 55 accepted plus four format errors plus five rejections out.

### The log file

{{output 07-048}}

And the log file keeps the DEBUG detail that the console doesn’t show: each rejected transaction and why, with full timestamps and thread names. When something looks wrong next month, this is where you start.

## Scalafmt and Scalafix

### Two tools for tidy code

|  | Scalafmt | Scalafix |
|---|---|---|
| looks at | the layout: spaces, line breaks, alignment | the code itself: rewrites and rules |
| settings | `.scalafmt.conf` | `.scalafix.conf` |
| fix | `scalafmtAll` | `scalafixAll` |
| only check | `scalafmtCheckAll` | `scalafixAll --check` |
| for example | ends arguments about style | `RemoveUnused` deletes imports that nobody uses |

Two tools keep code consistent without human effort. Scalafmt handles layout only: spaces, line breaks, alignment. The team agrees on a configuration file once, and nobody argues about style in reviews again. Scalafix goes further: it understands the code, using SemanticDB, and can rewrite it, like removing unused imports, or flag patterns the team has banned. Both have a fix command, for developers, and a check command, for CI.

### Format the code

{{output 07-050}}

For this test, the layout of one function in `Summary.scala` was messed up on purpose, with odd spaces and wrong indentation. `scalafmtCheckAll` reports it: `Summary.scala` isn’t formatted properly, and the check fails. In CI, that would stop the build.

{{output 07-051}}

`scalafmtAll` reformats every file, then the check passes.

{{output 07-052}}

And comparing with the original, byte for byte: identical. The formatter restored precisely the team’s agreed layout.

### Remove what nobody uses

{{output 07-053}}

Now Scalafix. Someone left an unused import of scala util Try in `Processor.scala`. The compiler, with our unused imports option, warns about it.

{{output 07-054}}

`scalafixAll` with check shows exactly what the `RemoveUnused` rule would change, as a diff: the minus line removes the import. With check, nothing is changed and the task fails, which is what CI wants.

{{output 07-055}}

Without check, it applies the fix, and the import is gone. On a large code base, rules like this clean up hundreds of files in seconds.

## Debugging in VS Code

Debugging works as in Chapter 3, with one addition in `launch.json`: `buildTarget: app`, so that Metals knows which module to run. Put a breakpoint on the line in the processor that decides the overdraft fee, and start with F5.

The program stops at the first accepted transaction, in date order. The Variables panel shows what the fold can see: `byNumber`, the map of accounts; the period, 2026-11; the settings; and `rules`, which appears as a list of three lambdas, because our rules really are functions. Below them are the transaction, and the balance before and after. Inside a fold, the debugger is how you follow the state from step to step.
