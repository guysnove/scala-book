---
chapter: 28
lesson: 2
---

# Build, test and publish

## The tests that run on every change

{{output 28-007}}

Continuous integration starts with tests. These are the suites CI runs on every push and every pull request: the transformations and validation from Chapter 25, the replace helper added in this chapter, and the governance policy from Chapter 27, with its pipeline role. 39 tests in this run (one more was added later). If one fails, nothing is deployed anywhere.

## What the JAR is built against

{{output 28-008}}

Spark is provided: we compile against the exact version on the cluster, 4.1.0, and Databricks supplies it at runtime. ScalaTest is only for tests. Every version is pinned in `build.sbt`, so a build today and a build next month use exactly the same libraries.

## A small JAR with a version

{{output 28-009}}

The artifact is one JAR, named with its version, about 150 kilobytes: 68 of our own classes, and no Spark inside. An artifact is built once, then the same file is deployed to every environment. Never rebuild for production: what you tested must be exactly what you release.

## Where the JAR goes

{{diagram 28-010}}

The build job uploads the JAR as a GitHub artifact. Each deploy job downloads that same file, and the bundle uploads it to the environment’s Unity Catalog volume, where the job reads it. Built once, deployed three times, and in every environment the job records which version it runs.
