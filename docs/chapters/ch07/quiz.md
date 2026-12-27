---
chapter: 7
---

# Quiz and summary for chapter 7

## What to remember

- Put the pure rules into `core`, and files, settings and logs into `app`. `app` depends on `core`, never the other way round.
- In sbt, a setting is worked out once, and a task runs each time. `%%` adds the Scala version.
- Settings live in `application.conf`, and can be overridden from outside. Passwords never go into files.
- Wrong data is a value that you count and report. A failure ends with its own exit code.
- Test exactly at the limit, and just past it. Pass traits in, so that tests can use fakes.
- Measure before you improve, and keep only what helps.
- One fat JAR runs anywhere. Every change goes through a branch, a review and automatic checks.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- sbt reference manual (settings, tasks, scopes, multi-project builds): <https://www.scala-sbt.org/1.x/docs/>
- sbt-assembly: <https://github.com/sbt/sbt-assembly>
- Typesafe Config (HOCON): <https://github.com/lightbend/config>
- scala-logging: <https://github.com/lightbend-labs/scala-logging> · Logback manual: <https://logback.qos.ch/manual/>
- ScalaTest user guide: <https://www.scalatest.org/user_guide>
- Scalafmt: <https://scalameta.org/scalafmt/> · Scalafix: <https://scalacenter.github.io/scalafix/>
- Metals: running and debugging: <https://scalameta.org/metals/docs/editors/vscode/#run-and-debug>
- JDK Flight Recorder and the `jfr` tool: <https://docs.oracle.com/en/java/javase/21/docs/specs/man/jfr.html>
- Git: <https://git-scm.com/book/en/v2> · GitHub flow: <https://docs.github.com/en/get-started/using-github/github-flow> · GitHub Actions: <https://docs.github.com/en/actions>
- Case study: Cloudflare, *Details of the Cloudflare outage on July 2, 2019*: <https://blog.cloudflare.com/details-of-the-cloudflare-outage-on-july-2-2019>
