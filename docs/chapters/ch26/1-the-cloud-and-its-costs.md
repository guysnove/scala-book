---
chapter: 26
lesson: 1
---

# The cloud, and its costs

## Cloud fundamentals

### From your account to one table

{{diagram 26-002}}

At the top is the tenant: your organization’s directory, Microsoft Entra ID, where users and service principals live. Below it, subscriptions. A subscription is the billing boundary: ours is the free account, with $200 of credit for 30 days. Inside a subscription, resource groups: folders for resources that live and die together. Everything this book creates is in one group, `rg-scala-spark-course`, so it can be reviewed, costed, and deleted in one go. And inside resources, finally, our data. Permissions can be granted at any of these levels, and they flow downwards; so the narrower the level, the safer.

### What “the cloud” means

<div class="cards"><div><h4>Rent, by the second</h4><p>No servers to buy. A 4-core machine for 10 minutes costs 10 minutes. Idle machines still cost: switch them off.</p></div><div><h4>Storage and compute are separate</h4><p>Data stays in the lake while clusters come and go. Pay for storage all the time, compute only while it runs.</p></div><div><h4>Managed services</h4><p>Databricks runs Spark for you; Azure SQL runs the database. You configure; they patch and operate.</p></div><div><h4>Shared responsibility</h4><p>The provider secures the data center and the service. Who may read your data is your configuration, and your responsibility.</p></div></div>

A machine that does nothing still costs money, so switch it off. And “shared responsibility” is not a detail: the last lesson of this chapter shows a case where it went badly wrong.

## Costs first

### What we create, and what it costs

| Resource | Billed | Price (East US 2, list) | Our use |
|---|---|---|---|
| ADLS Gen2 storage (LRS) | per GB stored + operations | pennies for our < 1 GB | always on |
| Databricks workspace | nothing by itself | $0 while idle | always on |
| Job cluster: 1 × D4ds_v5 | VM + DBUs, per second | VM $0.226/h + Jobs $0.30/DBU | about 15 min a run |
| SQL warehouse, serverless 2X-Small | 4 DBU/h, per second | $0.70/DBU → $2.80/h | minutes, auto-stop 5 min |
| Azure SQL (free offer) | free monthly allowance | $0; pauses when used up | one small table |
| NAT gateway (avoided) | every hour, always | $0.045/h + $0.045/GB | removed: see next |

The rule of this chapter: know the costs before you create anything. The table has the list prices for the region East US 2. A DBU is a Databricks unit, the unit in which Databricks counts its work. Storage: pennies for our data. The Databricks workspace itself costs nothing while idle. The real money is compute. A job cluster of one D4ds_v5 machine: the virtual machine at 22.6 cents an hour, plus Databricks units for jobs compute at 30 cents each; about one per hour for a machine this size.

So roughly 50 cents an hour, for about 15 minutes a run. The serverless SQL warehouse: four DBUs an hour at 70 cents, $2.80 an hour, but billed per second and stopped automatically after five idle minutes. Azure SQL on the free offer: zero, and it pauses rather than bills when the monthly allowance is used up. The last row is a lesson that cost money.

### A hidden cost, and how we found it

We read the new workspace’s parameters after creating it, and found a NAT gateway: a network component billed about four and a half cents an hour, every hour, whether anything runs or not. That’s about $33 a month, a third of our whole cap, for nothing. It comes with workspaces in “no public IP” mode on a managed network.

That setting can’t be changed after creation, so we deleted the still empty workspace and created it again with no public IP set to false. This has a price of its own: cluster machines get public addresses while they run. In a company you would keep no public IP and accept the gateway, or bring your own network. For the small budget of this book, we chose the cost.
