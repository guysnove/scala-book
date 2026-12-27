---
chapter: 28
lesson: 5
---

# Least privilege for CI/CD

## What a deployment pipeline may do

|  | claims-cicd-nonprod | claims-cicd-prod |
|---|---|---|
| deploys and runs | dev, QA | prod |
| data | its catalogs' pipeline schemas | claims_prod pipeline schemas |
| owns tables? | no: changes data only | no: changes data only |
| clusters | only through claims-job-policy | only through claims-job-policy |
| workspace | own folder; SQL; no admin | own folder; SQL; no admin |
| secret kept in | GitHub environment 'nonprod' | GitHub environment 'prod' (approval) |

A deployment pipeline holds the keys to production, so it’s one of the most dangerous things in the platform. So we give it least privilege, like any person. Two identities: one for dev and QA, one for prod. Each deploys and runs only its environments. Each may change the pipeline’s data, through the governance policy’s new pipeline role, but owns no tables. That’s why the pipeline now replaces gold’s rows rather than replacing the table: replacing a table needs ownership. Clusters only through one policy. Its own folder, SQL access, nothing administrative. And the production secret lives only in GitHub’s prod environment, behind an approval.

## One script, two ways to sign in

{{code 28/claims-platform/ops/env.sh 1-11}}

The same scripts run on your computer and on GitHub. On your computer, they sign in as the deploy identity, from a git-ignored file. In CI there’s no such file: the Databricks CLI finds the client ID and secret that GitHub puts in the environment, and signs in with OAuth, from machine to machine. No secret is ever written in the repository.

## Who may create the secrets?

{{output 28-026}}

To store the CI secrets in GitHub, a person had to generate them in Databricks. The author, a workspace admin, was refused. The service principals had been created by our deploy identity, which Databricks made their only manager; being an admin isn’t enough to generate another identity’s secrets. The fix: the deploy identity added the author as a manager of both. Then the secret could be generated: scope all APIs, valid 30 days, copied once into GitHub, and never seen by anyone else. Short-lived secrets mean rotation is a habit, not an emergency.

## The first rehearsal fails

{{output 28-027}}

Before involving GitHub, we rehearsed a deployment exactly as CI would: as the non-production identity, with no workstation credentials. Validate, plan and deploy worked. The run failed straight away: you are not authorized to create clusters.

## A cluster policy, not more rights

{{code 28/claims-platform/infra/55-cluster-policy.sh 1-27}}

We could have given the identity permission to create any cluster. Instead: a cluster policy. The identities may create exactly one kind of cluster. It is a job cluster on runtime 18 with one `D4ds_v5` machine, for one user, with a tag for the cost center, and at most 2 DBUs an hour. Everything is fixed, so there is nothing for a pipeline, or an attacker with its secret, to inflate. And only the two CI identities may use it.

## The policy, as it is now

{{output 28-029}}

This is the policy as Databricks keeps it: who may use it, and every rule.

## The rehearsal again: green

{{output 28-030}}

With the policy, the deployment worked, the job ran on a policy cluster, and all seven deployment checks passed. Now GitHub could take over.
