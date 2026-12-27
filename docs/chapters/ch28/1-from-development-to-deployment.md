---
chapter: 28
lesson: 1
---

# From development to deployment

## From a commit to production

{{diagram 28-002}}

This is the whole journey. Continuous integration: every commit is built and tested automatically, so problems show up within minutes of being made. Continuous delivery: every commit that passes is deployed to dev, run, and checked; then to QA, the same way. So at any moment, main is something we could release. And production: only a release does that. It needs a version tag, and a person who approves. Every step is a program, not a person’s memory. That’s what makes deployments repeatable: the same steps, in the same order, every time, with a record.

## Three environments

|  | dev | QA | prod |
|---|---|---|---|
| purpose | try changes; break things | test a release candidate | the real thing |
| catalog (data) | claims_dev | claims_qa (new, as code) | claims_prod |
| deployed by / runs as | claims-cicd-nonprod | claims-cicd-nonprod | claims-cicd-prod |
| deployed when | every push to main | after dev passes | a release tag, after approval |
| people may | read and write | read | read (masked), never write |

In dev, changes are tried and things can break. In QA, a release candidate is tested exactly as it will run in production. Prod is the real thing. Each has its own catalog, so its own data; QA’s was created in this chapter, as code. Its own identity deploys it and runs it; dev and QA share the non-production one. They’re deployed at different moments: dev and QA on every push to main, prod only for a release, after approval. And people’s access narrows toward production: read and write in dev, read only in QA and prod.

## One workspace here, several in a company

| In this book | In a company |
|---|---|
| all three in one Databricks workspace | one workspace for each environment |
| separated by catalogs, identities, jobs and folders | often its own Azure subscription for each |
| keeps the cost low | an identity from dev can’t even see prod |
| a mistake in dev is still near prod | in our bundle: one more line for each target |

In this book, all three environments live in one Databricks workspace. They’re separated by catalogs, identities, jobs and folders. That keeps the cost low, but a mistake in dev is still one workspace away from prod. Companies usually give each environment its own workspace, often its own Azure subscription, so a dev identity can’t even see production. Our bundle is ready for that: each target can name its own workspace host, one line each.

## Git, versions and releases

### A way of working with Git

<div class="cards"><div><h4>Short-lived branches</h4><p>Work on a branch, open a pull request; CI builds and tests it before anyone reviews.</p></div><div><h4>main is always releasable</h4><p>Merging deploys to dev and QA automatically, so main is always tested in both.</p></div><div><h4>Versions: MAJOR.MINOR.PATCH</h4><p>1.2.0 → 1.2.1 for a fix, 1.3.0 for a feature, 2.0.0 when something breaks for users.</p></div><div><h4>Releases are tags</h4><p>v1.2.0 marks one exact commit. Production only ever runs a tagged commit.</p></div></div>

Work happens on short-lived branches. A pull request runs the build and every test before a reviewer even looks: reviewers spend their time on the design, not on whether it compiles. Merging to main deploys to dev and QA automatically, so main is always something tested twice. This style is often called trunk-based development. Versions follow semantic versioning: major, minor, patch. A fix bumps the patch; a new feature the minor; a breaking change the major. And a release is a Git tag, v1.2.0, that marks one exact commit. Production only ever runs a tagged commit, so you always know precisely what’s running.

### The history of this chapter

{{output 28-006}}

This is the history of the code of this chapter. It shows the workflow, its first fix, the tag v1.2.0 on the released commit, then 1.3.0, and a revert back to 1.2.0. You will see why each one happened. On GitHub there is one tag, so there was one release.
