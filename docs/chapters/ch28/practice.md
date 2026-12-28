---
chapter: 28
---

# Practice for chapter 28


One deployment costs about $0.09, because it runs a job. GitHub Actions is free for public repositories. The answers come from real runs.
{ .lead }

## Guided exercises

### 1. Build an artifact

Run `sbt test` (40 tests), then `sbt package`; then `jar tf target/claims-platform-1.2.0.jar`. Count the classes, and check there’s no `org/apache/spark`.

<details markdown="1"><summary>Show the answer</summary>

All 40 tests pass. The JAR has 68 classes, all from the packages `cloud` and `gov`, and 0 entries from `org/apache/spark`. It is only about 150 KB, because the cluster brings its own Spark. See [Build, test and publish](2-build-test-and-publish.md).

</details>

### 2. The job as a bundle

Read the `targets` in `databricks.yml`. Run `databricks bundle validate -t prod`, then `ops/as.sh claims-pipeline@prod bundle plan -t prod --var version=1.2.0`. Read *what* would change, not just the count.

<details markdown="1"><summary>Show the answer</summary>

The plan says “1 to change”. The change is one setting on each task that Databricks fills in by itself and that our file does not mention. So nothing important would change.

This is why you read *what* changes. The number alone would worry you for no reason. See [Bundles: the job as code](3-bundles-the-job-as-code.md).

</details>

### 3. An environment as code

In `infra/tofu`, run `tofu init -backend-config=key=claims-qa.tfstate`, then `tofu plan -var env=qa`. The answer should be: no changes.

<details markdown="1"><summary>Show the answer</summary>

The plan compares the files with what exists in Azure. If nobody changed anything by hand, it reports no changes. If it reports a change that you did not make, somebody clicked something: that is called drift. See [Infrastructure as code](4-infrastructure-as-code.md).

</details>

### 4. Ship it

Push a change under `claims-platform/`. Watch build → dev → QA. Publish a release `vX.Y.Z` that matches `build.sbt`, approve it, and read the deployment log in `claims_prod/ops/logs/deployments/`. To roll back, run the workflow manually from the previous tag.

<details markdown="1"><summary>Show the answer</summary>

A push to `main` goes to dev and then to QA, with seven checks after each deployment. Production starts only for a tag, and only after a person says yes.

If the tag does not match the version in `build.sbt`, the build stops at once. The log of the deployment has the version and the exit code in its file name. See [GitHub Actions](6-github-actions.md) and [Release, approval and rollback](7-release-approval-and-rollback.md).

</details>

## Independent exercises

### A. One more check

Add a deployment check that the run used the Spark version `build.sbt` compiles against: compare `ops.run_log.spark_version` with `sparkVersion`.

<details markdown="1"><summary>Show the answer</summary>

`solutions/check_spark_version.sh prod 95514407755333` prints:

    ok    Spark version used by run 95514407755333: 4.1.0 (build.sbt: 4.1.0)

Append the same logic to `ops/validate_deploy.sh` as an eighth check.

</details>

### B. Grow the environment

Add a `share` schema to the `schemas` map in `main.tf` and read the plan. Don’t apply it.

<details markdown="1"><summary>Show the answer</summary>

`solutions/share_schema.tf` has the line to add. `tofu plan -var env=qa` then shows:

    # databricks_schema.layer["share"] will be created
    Plan: 1 to add, 0 to change, 0 to destroy.

It was not applied.

</details>

### C. Release notes

List every change to the platform’s code and workflow since the last release tag, using Git alone.

<details markdown="1"><summary>Show the answer</summary>

`git log --oneline v1.2.0..HEAD -- part-05-production/chapter-28/code .github/workflows` lists two commits in the course’s own repository, where the folders have other names than in this book: 17bbd33 (1.3.0, Scala ops tools) and 746a80a (its revert).

</details>
