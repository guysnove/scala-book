---
chapter: 7
lesson: 6
---

# Git, reviews and continuous integration

## Git and GitHub

### A repository

{{output 07-068}}

You met Git in Chapter 1. Now use it as a team does. `git init` creates a repository with a main branch, and `git status` lists the files Git doesn’t track yet. Notice what’s missing: target folders, logs and outputs. The `.gitignore` file keeps build products and data outputs out of version control.

{{output 07-069}}

`git add`, and `git commit` with a message that says what the change is. `git log` shows the history: one commit, with its short id.

### Make a change on a branch

{{output 07-070}}

Every change starts on its own branch, so main always works. `git switch -c` creates the branch `feature/lower-student-overdraft`, and moves to it.

{{output 07-071}}

The business wants a lower student overdraft limit. That is one line in `application.conf`. `git diff` shows exactly what changed: the line with 100 is removed, the line with 75 is added. Always read your own diff before committing; it’s the cheapest review there is.

{{output 07-072}}

Commit it. `git log --graph --all` shows two commits, and the branch label on the new one.

{{output 07-073}}

Back on main, merge the branch, keeping a merge commit so the history shows the feature as one unit. The graph shows the branch and the merge.

VS Code has Git built in. Its Source Control view lists the files that you changed. Select one, and you see the old and the new version next to each other. From here you can stage, commit, switch branches and push, without leaving the editor.

### The GitHub flow

{{diagram 07-075}}

With a team, the branch goes to GitHub. The flow: create a branch, and make small commits with clear messages. Push the branch to GitHub, and open a pull request: a request to merge it, with a description of what and why. CI runs the checks automatically. Colleagues review it, comment, and approve; you respond with more commits. Then it’s merged into main, and the branch is deleted. The last four steps happen on GitHub. This book describes them; you do them with your own GitHub account in the exercises.

## Code reviews

{{code 07/txn-processor/docs/CODE_REVIEW.md 1-14}}

The project includes a checklist, so reviews are consistent. Purpose, correctness at the edges, tests that would fail without the change, errors handled as the architecture says, business logic kept pure in core, no hard coded settings, sensible logging, readability, tooling, and tone: comment on the code, not the person. A good review catches bugs, spreads knowledge, and keeps the code consistent.

## Continuous integration

### The checks are a script

{{code 07/txn-processor/scripts/ci.sh 1-10}}

Continuous integration (CI) means that every change is checked automatically, the same way, every time. The checks live in a script, so they can run on your machine and on the server identically. It sets CI, which makes warnings errors, then: formatting check, Scalafix check, all tests, and packaging. `set -e` stops at the first failure.

{{code 07/txn-processor/.github/workflows/ci.yml 1-23}}

This is the workflow file for GitHub Actions, GitHub’s own CI service. On every push to main and every pull request, check out the code, install Java 21 and sbt, run the script, and keep the JAR as an artifact. The file was not run for this book. On GitHub, a pull request can be blocked until it passes.

### Run the checks on your computer

{{output 07-079}}

This is a real run of the script. Formatting checked, Scalafix checked, 20 tests passed (this run is from before the test about the fee), the JAR built, and the final line: CI checks passed. If any step had failed, the script would have stopped there with a non-zero exit code.

{{ask 07-081}}

## Clean code

### Clean code, in this project

| Practice | Where you saw it |
|---|---|
| names that say what, not how | `Processor.run`, `Summary.spendingByCategory`, `RunResult.TooManyRejections` |
| small functions with one job | each rule is a few lines; `Reports` only formats |
| a pure core, with files and logs at the edges | `core` touches no files; `app` talks through traits |
| make wrong states impossible | sealed error types, final case classes, typed settings |
| no magic numbers in the code | limits and fees are in `application.conf` |
| comments explain why | how errors are treated; “the first violation wins” |
| leave it better than you found it | format, check and test with every change |

Clean code, as practiced in this project. Names that say what things are for. Small functions with one job. A pure core, with effects at the edges. Types that make invalid states impossible. No magic numbers: they’re in configuration. Comments that explain why, not what. And leave the code better than you found it, with tools that make that the default.
