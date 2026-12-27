---
chapter: 7
lesson: 7
---

# Case study and common mistakes

## Case study

### Cloudflare, 2 July 2019

This case study is about testing, measuring and releasing. On 2 July 2019, Cloudflare, a company that sits in front of millions of websites, deployed a new rule to its web application firewall. Within minutes, CPU use on the machines handling its web traffic, around the world, hit 100%. For about 27 minutes, visitors to Cloudflare’s customers’ sites saw errors. Cloudflare published a detailed and honest report, “Details of the Cloudflare outage on July 2, 2019”. It’s a model of how to learn from a failure.

{{diagram 07-083}}

A new rule contained a regular expression that, on certain inputs, backtracked enormously: the time it needed grew explosively with the input. The tests passed, because they checked what the rule matched, not how much CPU it used. A protection that would have limited CPU use had been removed in an earlier refactoring. Rule changes were deployed globally at once, skipping the staged rollout that ordinary software went through. And recovery was slowed because some internal tools depended on the very systems that were down.

### What to learn from it

| What happened | Lesson | In this chapter |
|---|---|---|
| tests checked results, not cost | test the speed too, with realistic sizes | the run with 200,000 lines |
| a safeguard was removed in a clean-up | protect safeguards with tests | the test that caught `>` instead of `>=` |
| changes to rules skipped the usual checks | every change, code or settings, goes through review and CI | the new limit in `application.conf` got its own branch |
| one change reached everything at once | release in stages; keep a fast way back | exit codes tell the scheduler to stop |

Lessons. Tests that check results but not cost: test performance on realistic sizes too, as we did with 200,000 rows. A safeguard removed in a refactor: write tests that protect safeguards, and review deletions as carefully as additions. A configuration like change that skipped the normal pipeline: every change, code or configuration, goes through the same review and CI. And a change that reached everything at once: roll out in stages, and keep a fast way back. Cloudflare’s report lists those very improvements.

## Common mistakes and troubleshooting

### Common mistakes

| Mistake | What you see | What to do |
|---|---|---|
| `%` instead of `%%` for a Scala library | `unresolved dependency`, without `_2.13` in the name | `%%` for Scala libraries |
| tests that read real files and folders | slow tests that fail now and then | traits and fakes |
| `println` for messages | no levels, times or files | a logger, with levels |
| settings written in the code | a new build for every environment | `application.conf` and overrides |
| catching every exception and carrying on | wrong results, and no alarm | data errors as values; failures give an exit code |
| only the normal case is tested | bugs at the limits | test exactly at, and just past, every limit |

### What the messages mean

| You see | Likely cause | What to do |
|---|---|---|
| `Server returned HTTP response code: 429` | the server says: too many requests | wait, and try again; companies use their own copy |
| `No configuration setting found for key …` | a misspelled or missing key | compare it with `application.conf` |
| `deduplicate: different file contents found` | two libraries contain the same file | a rule for `assemblyMergeStrategy` |
| `SLF4J: No SLF4J providers were found` | the logging interface is there, but nothing that writes | add `logback-classic` |
| `isn't formatted properly!` | the layout is not as agreed | `sbt scalafmtAll` |
