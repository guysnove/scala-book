---
chapter: 3
lesson: 8
---

# Case study and common mistakes

## Case study

### Knight Capital, 1 August 2012

<p class="key">More than $460 million lost in about 45 minutes, when new software went live.</p>

Our case study is about rules, settings and deployment. On 1 August 2012, Knight Capital, then one of the largest traders in US shares, started running new trading software. In about 45 minutes, it sent millions of orders it never intended, and the firm lost more than 460 million dollars. It had to be rescued, and was taken over months later. The US Securities and Exchange Commission investigated, and its order describes the causes. None of them is exotic. All of them are about the topics of this chapter.

### What went wrong

{{diagram 03-081}}

First: old code, no longer used for years, was still present in the program. Dead code is easy to forget, and dangerous to leave. Second: the new release reused a setting, a flag, that in the old version had switched on that dead code. A setting’s meaning silently changed.

Third: the new software was installed on seven of eight servers. The eighth still ran the old version, where the flag meant something else entirely. And when the flag was turned on, the old logic on that one server woke up and started trading, and the warnings that were generated didn’t lead anyone to stop it quickly.

### Lessons for our banking calculator, and for pipelines

| What happened | Lesson |
|---|---|
| a setting’s meaning changed | one setting, one meaning, forever; give new behavior a new name |
| dead code stayed in the program | delete code that isn’t used; Git remembers it |
| an inconsistent deployment | deploy automatically, and check every server runs the same version (Chapter 28) |
| no fast way to stop | monitor results, alert, and have a kill switch (Chapter 29) |
| rules changed without testing on realistic data | run rule changes against test data first — like our relaxed-rules run |

Lessons for us. A setting’s meaning changed. In our rules file, `overdraft.limit` must always mean exactly that; if the business needs new behavior, it gets a new setting with a new name. Dead code stayed in the program. Delete code that isn’t used; Git keeps the history if you ever need it back.

And the deployment was inconsistent: something Chapter 28 addresses with automated deployment. There was no fast way to stop: monitoring and alerts are Chapter 29. And rule changes must be tested on realistic data before they go live, exactly as our relaxed rules run showed how one change ripples through everything after it.

## Common mistakes and troubleshooting

### Common mistakes in this chapter

| Mistake | What you see | What to do |
|---|---|---|
| `if` used as a value, without `else` | “type mismatch: found Unit” | add the `else` |
| `else if` conditions in the wrong order | a wrong result, and no error | the highest first; test the boundaries |
| `match` without `case _` on outside data | a `MatchError` at run time | handle the unexpected in `case _` |
| the body of a `while` never changes the condition | the program never ends | Ctrl+C; make the loop progress |
| `to` or `until`? | one item too many, or too few | `0 until n` for positions; check the first and the last |
| a recursive function without a result type | “needs result type” | write the type |
| deep plain recursion | `StackOverflowError` | a loop, or `@tailrec` |

### Troubleshooting the debugger and arguments

| You see | Likely cause | What to do |
|---|---|---|
| the breakpoint is a hollow grey circle | the build isn’t imported or compiled | save; wait for Metals; F1 → “Metals: Import build” |
| the debugger never stops at the breakpoint | that line never runs | move the breakpoint up; check your `if` conditions |
| `FileNotFoundException: rules.conf` | the program runs from another folder | run sbt from the project folder, or pass the full path |
| `sbt run` treats my argument as a command | missing quotes | `sbt "run rules-relaxed.conf"` |
