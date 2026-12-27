---
chapter: 28
lesson: 4
---

# Infrastructure as code

## Describe it, don’t click it

<div class="cards"><div><h4>Declare, don’t click</h4><p>Describe what should exist in files; a tool compares it with what does exist and makes the difference.</p></div><div><h4>Plan, then apply</h4><p>See every change before it happens; apply exactly that plan.</p></div><div><h4>State</h4><p>The tool’s record of what it manages, stored centrally and locked, so two people can’t apply at once.</p></div><div><h4>Terraform / OpenTofu</h4><p>The common language (HCL). OpenTofu: the open-source fork, same language. We used it here.</p></div></div>

Instead of clicking resources into existence, you describe what should exist in files. A tool compares that with what does exist, and makes the difference. Before anything changes, it shows a plan; you apply exactly that plan. The tool keeps state: its record of what it manages, stored centrally and locked, so two people can’t apply at the same time. Terraform is the most common tool. We used OpenTofu, its open-source fork, with the same language.  Our setup scripts from Chapters 26 and 27 are idempotent, but they’re not this: they don’t plan, and they don’t keep state.

## The QA environment, in a file

{{code 28/claims-platform/infra/tofu/main.tf 1-26}}

The file `main.tf` describes the QA environment. The state is kept in a blob in our storage account, reached with Entra ID, so no storage keys. The variable `env` only accepts dev, QA or prod. The same file could create any environment.

## Catalog, schemas, volumes

{{code 28/claims-platform/infra/tofu/main.tf 47-68}}

The file declares a catalog with its own folder in the lake; four schemas, from one map with a comment each; and the two volumes, for artifacts and logs. Grants are not here: they come from the governance policy, so each concern has exactly one source.

## The plan

{{output 28-021}}

When QA was created, the plan had seven resources to add, every one listed with its settings.

## Apply it

{{output 28-022}}

First the catalog, then the four schemas, then the volumes, in dependency order, in about two seconds.

## The plan again, one day later

{{output 28-023}}

A later plan shows no changes: the infrastructure matches the configuration. That’s the check you’d schedule to catch drift, the same idea as the check of the grants in Chapter 27.
