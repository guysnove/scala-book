---
chapter: 28
lesson: 6
---

# GitHub Actions

## When it runs, and what it may do

{{code 28/github-workflows/claims-platform.yml 1-28}}

The workflow is one file in the repository. The comment at the top says what happens when: pull requests are built, tested and validated; pushes to main also deploy to dev and QA; version tags bring the tested JAR to production; and a manual run can deploy any version anywhere, which is also how you roll back. The triggers look only at the folder of this project, so other chapters don’t start deployments.

### Use it in your own repository

In this book’s repository, the file is only an example. It sits in `code/28/github-workflows`, where GitHub doesn’t look, so it never runs. To use it:

1. Make your own copy of the book’s repository (a fork), and keep the folder `code/30/claims-platform` where it is.
2. Copy the file to `.github/workflows/claims-platform.yml`.
3. Replace the address in `DATABRICKS_HOST` with the address of your workspace. The one in the file is not real.
4. In the settings of your repository, create two environments, `nonprod` and `prod`. In each one, save the secrets `DATABRICKS_CLIENT_ID` and `DATABRICKS_CLIENT_SECRET` of that environment’s identity.
5. For `prod`, add a required reviewer, and allow only tags that start with `v`.

You also need the Azure resources of Chapters 26 to 28. They cost money while they run.

### Two safety settings

 Permissions: the workflow’s own GitHub token may only read the code. Concurrency: never two deployments at once; a second one waits.

## The build job

{{code 28/github-workflows/claims-platform.yml 38-63}}

Every action is pinned to an exact commit, not a version tag that its owner could move: a supply chain precaution. The version comes from `build.sbt`. Then every test runs. Then the JAR is built, and its SHA-256 fingerprint is written into a small file next to it. Both are uploaded as the run’s artifact, for the deploy jobs to download.

## One script for every environment

{{code 28/claims-platform/ops/ci_deploy.sh 1-26}}

Each deploy job runs one script, the same for every environment. Validate, plan, deploy; then run the job, wait for it, and check the result. And it keeps its own log in the environment’s log volume, as an audit trail next to the cluster logs. The first real run shows a mistake in exactly this part.

## The first run: a red cross

<p class="earlier">The output below is from the original run in December 2026. The workflow was improved afterwards: the lesson on releases explains how. The new version has not run on GitHub yet.</p>

{{output 28-034}}

This is what GitHub recorded. Build: success, in about a minute. Deploy to dev: failure, after 11 minutes. QA was skipped, because dev failed.

## The deployment had worked

{{output 28-035}}

Still, the deployment had worked: the job run succeeded, and every check passes on it. The cause was the log copying, at the very end. The folder didn’t exist; the copy failed; and with `set -e`, a failing command inside the exit trap becomes the script’s exit code. Housekeeping turned a success into a failure. The fix: create the folder, and always exit with the deployment’s own result. The lesson is general: anything that runs after the real work must never be able to change the verdict. A pipeline that cries wolf gets ignored.

## The repair, through dev and QA

{{output 28-036}}

After the repair, build, dev and QA were all green. QA’s run was its very first: the job created QA’s tables, in the catalog OpenTofu had made an hour earlier.

## The log of the run in dev

{{output 28-037}}

The run on GitHub kept its log in the volume of dev. It shows the deployment, the run, and the seven checks.

## Seven checks after every deployment

{{code 28/claims-platform/ops/validate_deploy.sh 1-21}}

Because the input is the book’s fixed synthetic files, the right answer is known exactly. That’s a smoke test for data pipelines: run on known input, compare with the known answer. Seven checks: the run succeeded; the job is tagged with the version we released, and runs that version’s JAR; three days loaded; every row reconciled, from the counts that the pipeline made separately; 742,290 claims in silver; 68,370 rows in gold. A unit test can’t tell you a deployment is wired correctly. This can.
