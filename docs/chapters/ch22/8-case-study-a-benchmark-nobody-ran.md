---
chapter: 22
lesson: 8
---

# Case study: a benchmark nobody ran

## Cloudflare again: a cost nobody measured

You met this case in Chapter 7. Here is the part about speed. On 2 July 2019, Cloudflare deployed a new rule to its web application firewall. One regular expression in it backtracked catastrophically. The rule went to every server at once, and CPU on every core serving web traffic went to nearly a hundred percent. Cloudflare lost about 80% of its traffic, for 27 minutes.

Their report is candid. The rule was deployed in simulate mode, which blocks nothing but still runs the expression. The tests checked correctness, what was blocked and what was allowed, but in their words, the test suite didn’t have a way of identifying excessive CPU consumption. And a protection against runaway CPU had been removed by mistake in a refactoring weeks earlier.

| What they changed | For your pipelines |
|---|---|
| every rule is tested for its speed | a benchmark runs with every change; too slow fails the build |
| a regex engine with a guaranteed limit | built-in functions that Spark understands, not UDFs |
| rules are released in stages | try a change with a sample first |
| the protection is back | know which limits you switched off |

Among their follow ups: add performance profiling for every rule to the test suite, so a slowdown fails the build like a wrong answer would. And switch to a regular expression engine with run time guarantees. The Spark parallel: prefer built-in expressions, which Catalyst understands and can optimize, over opaque user defined functions. Roll out in stages, rather than everywhere at once: for pipelines, run changes on a sample or in a test environment before production data.

And keep the guard rails: their CPU protection came back. Spark has its own, such as the driver’s maximum result size, which we’ll see stop a job cleanly instead of crashing the driver. Know which ones you’ve turned off, and why.
