---
chapter: 27
---

# Quiz and summary for chapter 27

## What to remember

- Governance is decisions, people, controls and evidence. All four are needed.
- Start with “nobody may do anything”, and open only what each role needs for its purpose.
- Write the policy as code. A lesson learned once becomes a test that always runs.
- Test access as the role itself, not as the owner.
- Masks change what a reader sees. A share is a new table without identifiers.
- A code made from a member id is still personal data.
- Applying grants never takes any away. Compare what you want with what is really there.
- Keep audit logs apart, read them, and delete data when its time is over.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Unity Catalog privileges and securable objects: <https://learn.microsoft.com/azure/databricks/data-governance/unity-catalog/manage-privileges/privileges>
- Row filters and column masks: <https://learn.microsoft.com/azure/databricks/tables/row-and-column-filters>
- Fine-grained access control on dedicated compute (data filtering): <https://learn.microsoft.com/azure/databricks/compute/single-user-fgac>
- Tags: <https://learn.microsoft.com/azure/databricks/database-objects/tags>
- Data lineage: <https://learn.microsoft.com/azure/databricks/data-governance/unity-catalog/data-lineage>
- Audit log reference (diagnostic logs): <https://learn.microsoft.com/azure/databricks/admin/account-settings/audit-logs>
- System tables (documented only here): <https://learn.microsoft.com/azure/databricks/admin/system-tables/>
- Secret scopes, including Azure Key Vault-backed: <https://learn.microsoft.com/azure/databricks/security/secrets/>
- OAuth for service principals (M2M): <https://learn.microsoft.com/azure/databricks/dev-tools/auth/oauth-m2m>
- Delta CHECK constraints: <https://learn.microsoft.com/azure/databricks/tables/constraints>
- Azure Storage encryption: <https://learn.microsoft.com/azure/storage/common/storage-service-encryption>
- Lifecycle management policies: <https://learn.microsoft.com/azure/storage/blobs/lifecycle-management-overview>
- Azure Key Vault: <https://learn.microsoft.com/azure/key-vault/general/overview>
- Azure SQL transparent data encryption: <https://learn.microsoft.com/azure/azure-sql/database/transparent-data-encryption-tde-overview>
- HHS guidance on de-identification (Safe Harbor and Expert Determination): <https://www.hhs.gov/hipaa/for-professionals/privacy/special-topics/de-identification/index.html>
- 45 CFR 164.514 (de-identification; re-identification codes, (c)): <https://www.ecfr.gov/current/title-45/subtitle-A/subchapter-C/part-164/subpart-E/section-164.514>
- CMS Medicare Beneficiary Identifier format: <https://www.cms.gov/medicare/new-medicare-card>
- HMAC (RFC 2104) and test vectors (RFC 4231): <https://www.rfc-editor.org/rfc/rfc4231>
- HHS: "Anthem pays OCR $16 Million in record HIPAA settlement" (15 October 2018): <https://www.hhs.gov/hipaa/for-professionals/compliance-enforcement/agreements/anthem/index.html>
- The list of alleged failures and how the attack began, as summarized by JD Supra: <https://jdsupra.com/legalnews/anthem-settles-hipaa-allegations-71258>
