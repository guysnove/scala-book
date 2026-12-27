---
chapter: 27
lesson: 7
---

# Auditing, encryption and secrets

## Auditing

### Who did what, and when

<div class="cards"><div><h4>What to record</h4><p>Every read, write, grant, secret access and login: who, what, when, from where, and whether it was allowed.</p></div><div><h4>Where to keep it</h4><p>Away from the data and from the people being audited. Readable by few; changeable by nobody.</p></div><div><h4>How long</h4><p>As long as policy and law require. Ours: 365 days, deleted automatically after that.</p></div><div><h4>Who looks</h4><p>A log nobody reads protects nobody. Review denied access and unusual reads regularly.</p></div></div>

The last card is the one that people forget. Somebody has to look at the log.

### Audit logs, in their own storage account

{{output 27-061}}

Databricks’ audit events go, through an Azure diagnostic setting, to a separate storage account used for nothing else. Nine event categories, including `unityCatalog`, Databricks SQL, and secrets. A lifecycle rule deletes logs after 365 days. And the platform team’s identity gets Storage Blob Data Reader: it can read the logs, but not change or delete them.

### Every refusal is in the log

{{output 27-062}}

A small script downloads the hourly log files and prints the events for our three roles, filtered to refusals. These are the tests of this chapter, as the log saw them. Each one is there twice, because the tests ran twice. The analyst refused on gold, and on silver, with the reason and the time to the second. The engineer refused, with no MODIFY, when it tried to delete in production. And both refused when they tried to read the pseudonymization key.

Each event names the identity, the action, the object, and a status code: 403 for forbidden. There is a gap: the auditor’s refused read of silver isn’t in this list; the warehouse refused it, but no refusal event for it appears in the categories we collect. Knowing what your audit trail does not record matters as much as what it does. In a real company, a weekly review of refusals finds two kinds of problem: people who need access they don’t have, and people trying to reach data they shouldn’t.

### Two ways to get these events

| Azure diagnostic settings (used here) | System tables of Databricks |
|---|---|
| events as JSON files in a storage account | `system.access.audit`, read with SQL |
| set up by the owner of the resource group | also lineage, costs and the history of queries |
| protected like any other file | an account administrator must switch them on |
| read with a script, or loaded into a table | the normal choice in a company |

There are two ways to get these events. Azure diagnostic settings, what we used: JSON files in a storage account, set up by whoever owns the resource group, which is us. The other way is Databricks system tables: `system.access.audit`, plus tables for lineage, billing and query history, all queryable with SQL. In a company, that’s the normal choice. Enabling them needs an account administrator, which our deploy identity isn’t; we tried, and the request was refused. So this book can only describe them.

## Encryption and secrets

### Encryption: on disk, on the way, and whose keys

<div class="cards"><div><h4>At rest</h4><p>Storage, Azure SQL and cluster disks: encrypted by default (AES-256).</p></div><div><h4>In transit</h4><p>Every connection uses TLS; we require version 1.2 or later.</p></div><div><h4>Whose keys</h4><p>Ours: Microsoft-managed. Customer-managed keys: documented only.</p></div></div>

Encryption has three questions. At rest: is data encrypted on disk? In Azure, storage, Azure SQL and cluster disks are encrypted by default, with 256-bit AES. A stolen disk is just noise. In transit: is every connection encrypted? Yes, with TLS, and we require version 1.2 as the minimum. And whose keys: ours are managed by Microsoft. Customer-managed keys, kept in your own Key Vault, let you revoke the cloud provider’s access to your data; they’re common in regulated companies, but not used here.

### Check it, don’t assume it

{{output 27-065}}

The storage account accepts only HTTPS, with TLS 1.2 or later, and has encryption with Microsoft managed keys for blobs and files. Infrastructure encryption, a second layer, is off: it can only be chosen when an account is created. The Azure SQL database: `transparentDataEncryption` enabled. And the SQL server also requires TLS 1.2.

### Where secrets are kept

| Databricks-backed scope ('claims') | Azure Key Vault-backed scope ('claims-kv') |
|---|---|
| stored and encrypted by Databricks | secrets stay in our Key Vault |
| fine for one workspace | one place for every service and workspace |
| the SQL password since Chapter 26 | access logged, soft-delete, rotation |
| rotation is a manual step | the pseudonymization key |

Since Chapter 26 the SQL password has lived in a Databricks backed secret scope: stored and encrypted by Databricks, fine for a single workspace. For this chapter’s most sensitive secret, the pseudonymization key, we used a scope backed by Azure Key Vault. The secret stays in our vault, one place for every service and workspace, with its own access log, soft delete, and rotation. Databricks reads it when a job needs it.

### A key that nobody has seen

{{output 27-067}}

The vault is a standard one, billed per operation: three cents per 10,000. Soft delete keeps deleted secrets for seven days. The key itself: 32 random bytes, generated by the script and written straight into the vault. It was never printed, never stored in a file we keep, and never seen by anyone. The scopes, and their access lists: only the owner may manage or read them.

And the vault’s access policies: our deploy identity, and Azure Databricks itself, which got read access automatically when the Key Vault scope was created. One detail: the vault was created through Azure’s REST API, because the usual command looks up the caller in Microsoft Graph, which our network blocks.

### The analyst sees the scope, not the secret

{{output 27-068}}

The analyst can list the scopes, but reading the key is refused: no read permission on the scope. The same is true for the engineer. Only the pipeline identity can read the key, and only inside a job, where Databricks redacts secret values from any output.
