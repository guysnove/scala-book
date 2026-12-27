---
chapter: 26
---

# Quiz and summary for chapter 26

## What to remember

- Price every resource before you create it, including what it costs while it does nothing.
- Keep everything in one resource group, with tags, so you can review it and delete it together.
- Let jobs use an identity with a role on one storage account. Then there is no key to lose.
- In Unity Catalog, a credential leads to locations, and locations lead to one catalog for each environment.
- Compile for the Spark version of the cluster, mark Spark as `Provided`, and give the JAR a version.
- Use job clusters for pipelines, and the same JAR with other parameters for dev and prod.
- A green job can still be wrong. Look at the counts.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Azure Databricks documentation: <https://learn.microsoft.com/azure/databricks/>
- Azure Data Lake Storage (hierarchical namespace): <https://learn.microsoft.com/azure/storage/blobs/data-lake-storage-introduction>
- Access connector and managed identities for Unity Catalog: <https://learn.microsoft.com/azure/databricks/connect/unity-catalog/cloud-storage/azure-managed-identities>
- Secure cluster connectivity (no public IP) and the NAT gateway: <https://learn.microsoft.com/azure/databricks/security/network/classic/secure-cluster-connectivity>
- Azure SQL Database free offer: <https://learn.microsoft.com/azure/azure-sql/database/free-offer>
- Azure Synapse Analytics (documented only in this chapter): <https://learn.microsoft.com/azure/synapse-analytics/>
- Azure RBAC built-in roles: <https://learn.microsoft.com/azure/role-based-access-control/built-in-roles>
- Pricing: <https://azure.microsoft.com/pricing/details/databricks/> · <https://azure.microsoft.com/pricing/details/virtual-machines/linux/>
- Databricks Runtime 18 release notes and compatibility: <https://learn.microsoft.com/azure/databricks/release-notes/runtime/>
- Unity Catalog (storage credentials, external locations, managed storage): <https://learn.microsoft.com/azure/databricks/data-governance/unity-catalog/>
- JAR tasks for jobs: <https://learn.microsoft.com/azure/databricks/jobs/jar>
- Secret scopes and redaction: <https://learn.microsoft.com/azure/databricks/security/secrets/>
- SQL warehouses: <https://learn.microsoft.com/azure/databricks/compute/sql-warehouse/>
- Databricks CLI: <https://learn.microsoft.com/azure/databricks/dev-tools/cli/>
- Spark JDBC data source options (batchsize, numPartitions): <https://spark.apache.org/docs/latest/sql-data-sources-jdbc.html>
- Microsoft JDBC driver bulk copy for batch inserts (`useBulkCopyForBatchInsert`): <https://learn.microsoft.com/sql/connect/jdbc/use-bulk-copy-api-batch-insert-operation>
- Delta Lake MERGE and history: <https://docs.delta.io/latest/delta-update.html> · <https://docs.delta.io/latest/delta-utility.html>
- OCC news release 2020-101 (Capital One civil money penalty, August 2020): <https://www.occ.gov/news-issuances/news-releases/2020/nr-occ-2020-101.html>
