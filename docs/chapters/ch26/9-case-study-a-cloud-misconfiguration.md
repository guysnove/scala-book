---
chapter: 26
lesson: 9
---

# Case study: a cloud misconfiguration

## Capital One, 2019

In 2019 Capital One disclosed that personal information of about a hundred million people in the United States, and 6 million in Canada, had been taken from its cloud storage. According to press reports, the attacker exploited a misconfigured web application firewall to reach the bank’s files. In 2020 the US bank regulator, the OCC, fined the bank 80 million dollars, for failing to establish effective risk assessment processes before migrating significant technology operations to the public cloud, and for not correcting the deficiencies in a timely manner. The cloud provider’s infrastructure was not the failure: the configuration was the bank’s responsibility. That’s shared responsibility, at full scale.

## What this chapter did about that risk

<div class="cards"><div><h4>Identities, not keys</h4><p>A managed identity reads the lake; no storage key exists in code, config or logs. A leaked file grants nothing.</p></div><div><h4>Least privilege, narrow scope</h4><p>Roles on one storage account, not the subscription. The robot account can touch one resource group.</p></div><div><h4>Governed names, not paths</h4><p>Unity Catalog decides who reads which table; jobs use catalog.schema.table, never raw storage paths.</p></div><div><h4>Secrets stay secret</h4><p>Passwords in a secret scope, redacted in logs; local credentials git-ignored. GitHub’s push protection caught one slip.</p></div></div>

One honest note. While this book was being prepared, a commit once included a local file with an Azure sign-in. GitHub looks for secrets in every push, and refused it. The folder is now ignored by Git. We need layers of protection, because people make mistakes. Chapter 27 goes deeper.
