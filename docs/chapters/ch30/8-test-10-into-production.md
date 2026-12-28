---
chapter: 30
lesson: 8
---

# Test 10: into production

## The way to production

{{diagram 30-043}}

Version 2.0.1 had already gone through CI to dev and QA, with all seven checks in each, and QA had run nothing but deployment checks, as a release candidate should. Production needs two things no program can give itself: a release, and a person’s approval. For this book, the author published the release v2.0.1 on GitHub, and approved the production deployment.

## The release goes through the gate

{{output 30-044}}

GitHub shows the build and the tests. Dev, QA and the check for pull requests were skipped, because a tag deploys only to production. The deployment to prod started after the approval. It took 11 minutes to deploy, run and check.

## The log of production

{{output 30-045}}

The bundle created the two new jobs, the daily job and the reprocessing job, and updated the deployment check job. The run succeeded, and all seven checks passed on `claims_prod`: version 2.0.1, its JAR, three days loaded, every row reconciled, and the known answers, 742,290 claims and 68,370 rows in gold.

## One version everywhere

{{output 30-046}}

Now every environment runs the same tested version: dev, QA and production, all 2.0.1. The version and the file name are the same everywhere. That is not yet proof of the same file, because this release still built its JAR again. The improved workflow in Chapter 28 takes the tested file itself, and compares its fingerprint. Production’s first daily run will be scheduled once its real feeds are agreed; the platform is ready for it.
