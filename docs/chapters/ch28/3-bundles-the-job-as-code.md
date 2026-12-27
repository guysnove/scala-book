---
chapter: 28
lesson: 3
---

# Bundles: the job as code

## From scripts to a bundle

| Before: scripts | Now: a Databricks bundle |
|---|---|
| a Python script wrote the JSON of the job | one YAML file: `databricks.yml` |
| a shell script created or updated it | validate, plan, deploy |
| one job for each environment, edited alone | targets for dev, qa and prod; only variables differ |
| what is deployed? ask the workspace | the bundle remembers what it deployed |

In Chapter 26 we deployed with scripts: one wrote the job’s JSON, another created or updated it. It worked, but each environment was edited separately, and nothing recorded what had been deployed. Now the job is described in a Databricks bundle, which Databricks now calls Declarative Automation Bundles. One YAML file, `databricks.yml`. You validate it, plan it to see what would change, and deploy it. One definition, three targets, where only variables differ; and the bundle keeps state, so it knows what it deployed.

## Variables, and where things go

{{code 28/claims-platform/databricks.yml 14-32}}

The variables are the catalog, the identity that runs the pipeline, the version, and the cluster policy, which is looked up by name rather than hard-coded. The next lines say where things go: the bundle’s files live in the deploying identity’s own workspace folder, not in Shared, which anyone can write to. The validator warned us about exactly that. The JAR goes to the environment’s volume.

## The JAR, the identity, the cluster

{{code 28/claims-platform/databricks.yml 34-61}}

The artifact is the JAR that CI built, by its versioned name. With `run_as`, the job runs as the environment’s identity, not as whoever deployed it last. And the job cluster uses the cluster policy. The policy was the answer to a real failure, which comes later in this chapter.

## One target for each environment

{{code 28/claims-platform/databricks.yml 88-98}}

Dev, QA and prod differ only in two variables: the catalog, and the identity. Prod is in production mode, which adds safety checks, and has one fixed folder, so there’s only ever one production copy. Environment-specific configuration lives here, in one reviewed file; not in someone’s head.

## Validate

{{output 28-015}}

The configuration is checked against the workspace. There is one useful warning: give the deploying identity view access to its deployed files with a top-level permissions block. One of the exercises repairs this.

## Plan, as the identity of production

{{output 28-016}}

This plan was made as the production identity itself, with version 1.2.0, the version in production. It says “1 to change”, which was a surprise. So look at what would change. One field on each task: run as REPL, which Databricks sets to true on its side, and our file doesn’t mention.

Deploying would change nothing that matters. And an earlier attempt showed a second difference: the computer had version 1.28 of the Databricks CLI, while CI pins 1.30; the plan warned about it, and we upgraded to match. Two lessons. Read what a plan changes, not just the count. And pin your deployment tools to one version, everywhere.

## What each environment runs

{{output 28-017}}

All three jobs on version 1.2.0, each running as its own identity, each reading the JAR from its own catalog’s volume.
