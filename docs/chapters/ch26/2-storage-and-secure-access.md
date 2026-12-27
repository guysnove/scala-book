---
chapter: 26
lesson: 2
---

# Storage and secure access

## One resource group for everything

{{output 26-006}}

There is one resource group, in East US 2. Inside it: the storage account, the Databricks workspace, an access connector (the next lines show what it does), and an Azure SQL server with its database. The SQL server is in Central US: East US and East US 2 both refused new SQL servers for our new subscription, with the message “not accepting creation of new servers at this time”. Capacity restrictions like that are common on new and free subscriptions.

## The data lake: a storage account

{{output 26-007}}

The data lake is a storage account of the kind `StorageV2`. It is locally redundant (`LRS`), which is the cheapest option. The setting that makes it Azure Data Lake Storage Gen2 is the hierarchical namespace: true. That gives real directories, so renaming a folder is one operation rather than copying every file, and it gives the `abfss` protocol Spark uses. `PublicBlobAccess` is off, and old TLS versions are refused.

## The Databricks workspace

{{output 26-008}}

The Databricks workspace: the web application, APIs and metadata where notebooks, jobs and clusters live. Premium tier, which Unity Catalog needs, and its own address. Databricks also created a `managedResourceGroup`, which holds the network and the machines of our clusters; we can’t change it, but it’s billed to our subscription. No public IP is false, the decision from the cost section. Our robot account, a service principal, signed in and is a workspace admin. And the catalogs it can see: our two; the workspace’s default catalog; and two that Databricks provides. `samples` has example data, and `system` has tables such as billing and audit logs.

## Three ways to let a job read the lake

| Account key / SAS token | Identity + RBAC (what we use) |
|---|---|
| a secret string that grants access | a managed identity: Azure holds its credentials |
| must be stored, rotated, kept out of code | a service principal: an app identity, with a secret we keep in local.env |
| leaks = full access until rotated | access by role, on one scope: one storage account |
| no per-identity audit | every access logged per identity |

Two words that are easy to mix up: authentication asks who you are, and authorization asks what you may do. There are two families of answer for storage. The old way is a key: an account key or a shared access signature, a secret string that grants access to whoever holds it. It has to be stored, rotated, kept out of code, and if it leaks, it works for anyone until someone notices.

The modern way is identities. A managed identity is an identity whose credentials Azure itself holds and rotates: there’s no secret for us to leak. A service principal is an application identity: ours is the robot account that deploys everything, and its secret lives only in a git-ignored file. Each identity gets a role, on the narrowest scope that works: one storage account, not the subscription. And every access is logged against the identity that made it.

## The script: an identity with two roles

{{code 26/cloud-claims/infra/10-storage-access.sh 13-34}}

The script creates an access connector for Azure Databricks. This is a resource whose only job is to carry a system assigned managed identity. Unity Catalog will use it to reach our storage. And two role assignments: Storage Blob Data Contributor, on this one storage account, for the access connector’s identity, and for our deploying service principal, which uploads files. We call Azure’s REST API directly, with a fixed assignment name per principal, so the script can run again without creating duplicates.

## Run it, and run it again

{{output 26-011}}

The access connector exists with a system assigned identity. Two role assignments on the storage account, for two principals, shown by object ID. And two containers: landing, for files as they arrive, and lake, for tables. Run it again and it changes nothing: that’s what idempotent infrastructure scripts give you. This output comes from a second run, 3 days after the first one.

That second run found a bug. The old version tried to create each container, and treated the answer container already exists like a permissions delay: it waited three minutes per container before giving up. It now asks whether the container exists first. Idempotent means that you can run it again safely. It should also be quick.

## What went wrong the first time

The first version of this script failed twice. The Azure command line looks principals up in Microsoft Graph, which our environment’s network doesn’t allow. And when the role already existed, the CLI’s error path called Graph again. The fix was to assign by object ID through Azure’s REST API, with a deterministic assignment name. Two lessons that apply in every company network: know which endpoints your tools call, because firewalls block some of them, and make every infrastructure step safe to run twice.

## The files in the lake

{{output 26-013}}

The data was uploaded by the deploy script with the service principal’s role. There are three days of synthetic claim files, about 19 megabytes each, 300,000 rows per day.
