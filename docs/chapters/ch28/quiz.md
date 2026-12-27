---
chapter: 28
---

# Quiz and summary for chapter 28

## What to remember

- Every commit is built and tested. Every good commit goes to dev and QA. Production needs a release and a yes.
- Build the JAR once, and deploy the same file everywhere.
- A bundle describes the job, and the environments differ only in variables.
- Look at the plan before you apply it. Read what changes, not only how much.
- A deployment pipeline gets its own identities, one kind of cluster, and nothing more.
- After each deployment, run on known data and compare with the known answer.
- Cleaning up after the real work must never change the result.
- Code can go back. Data needs its own plan.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Databricks bundles (Declarative Automation Bundles): <https://learn.microsoft.com/azure/databricks/dev-tools/bundles/>
- Bundle deployment modes (development, production): <https://learn.microsoft.com/azure/databricks/dev-tools/bundles/deployment-modes>
- CI/CD with GitHub Actions on Azure Databricks: <https://learn.microsoft.com/azure/databricks/dev-tools/ci-cd/github>
- OAuth machine-to-machine for service principals: <https://learn.microsoft.com/azure/databricks/dev-tools/auth/oauth-m2m>
- Service principal roles (manager, user): <https://learn.microsoft.com/azure/databricks/admin/users-groups/service-principals>
- Cluster policies: <https://learn.microsoft.com/azure/databricks/admin/clusters/policies>
- Databricks Terraform provider: <https://registry.terraform.io/providers/databricks/databricks/latest/docs>
- OpenTofu: <https://opentofu.org/docs/> · Terraform: <https://developer.hashicorp.com/terraform/docs>
- Terraform azurerm backend (state in Azure Storage): <https://developer.hashicorp.com/terraform/language/backend/azurerm>
- GitHub Actions: environments, required reviewers, deployment tag rules: <https://docs.github.com/actions/deployment/targeting-different-environments/using-environments-for-deployment>
- GitHub Actions security hardening (pin actions to SHAs, least-privilege GITHUB_TOKEN): <https://docs.github.com/actions/security-guides/security-hardening-for-github-actions>
- Semantic Versioning: <https://semver.org/>
- Case study: SEC press release 2013-222 (Knight Capital): <https://www.sec.gov/news/press-release/2013-222> · SEC order, Exchange Act Release No. 70694 (16 Oct 2013)
