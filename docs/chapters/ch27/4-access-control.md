---
chapter: 27
lesson: 4
---

# Access control

## What can be protected

{{diagram 27-021}}

Access control in Unity Catalog follows the object hierarchy. One metastore per region holds catalogs; ours are `claims_dev` and `claims_prod`. Catalogs hold schemas, and schemas hold tables, views, functions and volumes. To read a table you need three privileges: `USE CATALOG` on its catalog, `USE SCHEMA` on its schema, and `SELECT` on the table or on the whole schema. Missing any one, and the answer is no. Grants made on a schema apply to every table in it, including tables created later.

## The rights that we use

| Privilege | Allows | Given to |
|---|---|---|
| USE CATALOG / USE SCHEMA | enter the container (needed for anything inside) | every role, where it has access |
| SELECT | read rows of a table or view | engineer (prod read), analyst (share), auditor (ops) |
| MODIFY | insert, update, delete rows | engineer, in dev only |
| BROWSE | see that objects exist, and their metadata; no data | auditor |
| owner | everything, including granting | the data owner (pipeline identity) |

`USE CATALOG` and `USE SCHEMA` let you enter a container. SELECT reads rows. MODIFY inserts, updates and deletes; only the engineer has it, and only in dev. BROWSE lets you see that objects exist, with their names, comments and tags, without reading any data: exactly what an auditor needs. And the owner can do everything, including granting. Notice what’s not here: nobody but the owner has ALL PRIVILEGES in production.

## Roles are groups

| In a company | In this book |
|---|---|
| roles are groups in Microsoft Entra ID | groups need an account administrator |
| people join and leave groups; the grants stay | so each role is one service principal |
| a grant never names a person | the same grants; a group would replace it |

In a company, roles are groups in Microsoft Entra ID, synchronized to the Databricks account. People join and leave groups, and the grants never change; and a grant should never name a person. This book differs in one point. Creating account-level groups needs an account administrator, and our deploy identity is deliberately not one: it can only touch our resource group and our workspace. So each role has one stand-in identity, a service principal, that we can log in as. The grants are the same; in a real company, a group would replace each one, one for one.

## Create the roles

{{code 27/claims-governance/infra/35-roles.sh 1-26}}

The comment says why service principals. It creates each one in the workspace, which also registers it in the account, so Unity Catalog can grant to it. And it gives each one a single entitlement: Databricks SQL access. Not cluster creation, not workspace admin. Least privilege starts with what an identity can do in the workspace at all.

## The roles, and what they may use

{{output 27-025}}

The three roles exist, with their application IDs. Each may use the SQL warehouse, which means run queries on it, not manage or stop it. The admins group manages it; and every workspace user may use it, which is Databricks’ default.

## Test as another role

{{code 27/claims-governance/ops/sql_as.sh 1-15}}

To test access, we have to be the role. This helper asks Databricks for an OAuth secret for the role’s service principal, valid for one hour, keeps it in a git-ignored folder with owner-only permissions, and never prints it. Then it runs the query with that identity. Short-lived credentials are a governance control in their own right: a secret that expires in an hour is far less dangerous than one that never does.

## The grants on the share schema

{{output 27-027}}

The grants Unity Catalog now holds on the share schema: the analyst may use it, to reach the one table it’s allowed. Grants live on the objects themselves, so Unity Catalog is the authoritative answer to who can read this, not a spreadsheet.

## The analyst may read the share

{{output 27-028}}

The analyst reads the aggregate share: how many members fall in each paid band, per month, and what they were paid. No identifiers at all.

## The analyst may not read gold

{{output 27-029}}

The analyst tries gold, with real member IDs: refused, because it has no USE SCHEMA on gold.

## The auditor sees what exists

{{output 27-030}}

The auditor lists the tables in silver: allowed, thanks to BROWSE. It can see that claims, quarantine and members exist, with their comments and tags.

## The auditor can’t read the data

{{output 27-031}}

Reading the claims is refused. So the auditor can watch over the data without seeing it.

## The engineer can’t change production

{{output 27-032}}

The engineer tries to delete a claim in production: refused, no MODIFY. In prod, only the pipeline writes. A mistake at three in the morning can’t delete production data.
