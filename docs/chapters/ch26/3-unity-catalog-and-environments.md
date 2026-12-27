---
chapter: 26
lesson: 3
---

# Unity Catalog and environments

## From an identity to a table name

{{diagram 26-014}}

Unity Catalog is Databricks’ governance layer: one place that says which identity may read which data, for every workspace and every kind of compute. It starts from our managed identity. A storage credential wraps it, and external locations say which storage paths it may be used for: our landing and lake containers. Then catalogs: one per environment, `claims_dev` and `claims_prod`, each storing its managed tables in our lake. So a table has a three-part name, catalog, schema, table, and nobody needs to know a storage path, or hold a key, to use it. Permissions are granted on those names.

## The script: catalogs and locations

{{code 26/cloud-claims/infra/20-unity-catalog.sh 13-38}}

The second script uses the Databricks command line. It creates the storage credential, which points at the access connector, and two external locations, one for each container. For each environment it creates a catalog whose storage root is a folder in our lake, four schemas, bronze, silver, gold and ops, and a volume for artifacts: files governed like tables. The JAR of the pipeline will be stored there.

## Check it from end to end

{{output 26-016}}

The credential is linked to the access connector, and there are two locations. Then comes a validation, done by Databricks itself through the managed identity: read, list, write, delete, path exists, hierarchical namespace: all pass. One extra check the service runs, for an optional feature called file events, needs more roles than we granted, so the script leaves it out of the report on purpose. At the end are the two catalogs, each with the same schemas, each storing its data under its own folder of the lake.

## What is different in dev and prod, and what is not

|  | dev | prod |
|---|---|---|
| catalog (data) | claims_dev | claims_prod |
| storage folder | lake/claims_dev | lake/claims_prod |
| JAR | /Volumes/claims_dev/ops/artifacts/…-1.0.4.jar | /Volumes/claims_prod/ops/artifacts/…-1.0.4.jar |
| job | claims-pipeline-dev (+ publish to Azure SQL) | claims-pipeline-prod |
| code | the same JAR, the same build | the same JAR, the same build |
| in a real company, also | its own workspace, often its own subscription | restricted: only the deploy identity writes |

What differs between dev and prod is configuration: the catalog, so the data; its storage folder; a copy of the JAR in each environment’s volume; and the job. What doesn’t differ is the code: the same JAR, built once. That’s the point: what you tested is what runs in production. In a real company you’d go further, with separate workspaces and often separate subscriptions, and only the deployment identity allowed to write to prod. Chapter 27 covers those permissions.
