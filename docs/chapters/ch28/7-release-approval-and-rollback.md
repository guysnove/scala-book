---
chapter: 28
lesson: 7
---

# Release, approval and rollback

## Only for a tag, only after a yes

{{code 28/github-workflows/claims-platform.yml 111-139}}

The job for production runs only for a version tag, or a deliberate manual run. And it uses GitHub’s prod environment, which holds the production secret and requires a reviewer: the run stops and waits until a person approves. Then the same script, for prod. Nothing about the deployment is special: it’s the same steps, gated.

But look at what is missing: this job does not build anything. It asks GitHub which run on `main` tested this exact commit in dev and QA, and downloads the JAR of that run. If there is no such run, it stops. Then it compares the fingerprint of the file, and the version with the tag.

Why so careful? The first version of this workflow built the JAR again for the release. The commit was the same, the name was the same, and the version was the same. But a new build is a new file. A library may have changed in the meantime, or the build machine. Equal names prove that somebody called two files the same. An equal fingerprint proves that they are the same file. So: build once, test that file, and release that file.

One limit: GitHub keeps artifacts for 90 days by default. To go back to an older release, keep its JAR somewhere permanent.

## The first release is stopped

<p class="earlier">The output below is from the original run in December 2026. At that time, the workflow still built the JAR again for each release. The improved workflow above has not run on GitHub yet.</p>

{{output 28-040}}

Release v1.2.0 was published on GitHub. The build passed; the production job was rejected in one second: tag v1.2.0 is not allowed to deploy to prod. The environment’s rule, `v*`, had been added as a branch rule, the dialog’s default, instead of a tag rule. Annoying, and exactly right: the gate refused something it hadn’t been told to allow. Fixed in the settings, the job reran, waited for approval, the author approved, and 11 minutes later production was deployed.

## The log of production

{{output 28-041}}

The production identity deployed into its own folder, created the job and ran it. All seven checks passed on `claims_prod`.

## The run in production

{{output 28-042}}

It took six minutes for the cluster to start, then about three and a half minutes for the probe and three days of claims.

## The same checks, one day later

{{output 28-043}}

The checks ran again against that run, and they were still green. A deployment check is just as useful the day after: it tells you whether production is still what you released.

## Two ways to go back

<div class="cards"><div><h4>Revert, and let CI redeploy</h4><p>Revert in Git; CI rebuilds and redeploys the old version.</p></div><div><h4>Redeploy a release</h4><p>Run the workflow from the previous tag, for one environment.</p></div><div><h4>Data needs its own plan</h4><p>Code rolls back; data doesn’t. Delta time travel, re-runs.</p></div></div>

There are two ways to bring back older code. Revert the change in Git, and let CI rebuild the old version and deploy it through every check. Or run the workflow manually from the previous release’s tag, for one environment. But data needs its own plan: rolling back code doesn’t undo what a bad run wrote. That’s what Delta’s time travel and our idempotent, repeatable loads are for.

## A real rollback

{{output 28-045}}

This is a real one. Version 1.3.0 rewrote the operations helpers, passed dev and QA, and was never released. The author decided to keep 1.2.0 everywhere. So the change was reverted in Git, leaving the code identical to the v1.2.0 tag, and pushed.

## The rollback runs through the same steps

{{output 28-046}}

CI did the rest: built 1.2.0, deployed it to dev, then QA, with every check. All three environments now run the same released version. A rollback that’s just another deployment is a rollback you can trust at three in the morning.

## Every deployment leaves a log

{{output 28-047}}

Every environment keeps the logs of its deployments. The file name has the version, GitHub run number, and exit code. Dev and QA show 1.2, 1.3, and 1.2 again; production, its one release.

## Cost and operations

### What CI/CD costs

| Item | Price | This chapter |
|---|---|---|
| GitHub Actions minutes | free for public repositories | $0 |
| a deploy’s job run (cluster) | ≈ 10 min × ($0.226 VM + $0.30/DBU) | ≈ $0.09 each, 9 runs ≈ $0.80 |
| cluster start-up | billed; often most of a short run | 6–10 minutes per run |
| OpenTofu state, logs | storage | cents |

The minutes of GitHub Actions are free for public repositories, like the book’s. Each deployment’s job run is the real cost: about 10 minutes of one node, around nine cents, and we ran nine of them, including rehearsals: about 80 cents. These are estimates from list prices; Chapter 29 reads the real bill. Notice that cluster start up was most of each run: 6 to 10 minutes, for 3 or 4 minutes of work. For a tiny smoke test, that’s the main cost, and the main delay; Chapter 29 looks at how to cut it.
