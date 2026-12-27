---
chapter: 27
lesson: 9
---

# Case study: Anthem, 2015

## What was taken

In early 2015 Anthem, one of the largest US health insurers, disclosed that attackers had taken the records of nearly 79 million people from its enterprise data warehouse: names, Social Security numbers, medical identification numbers, addresses, dates of birth, and more. According to the settlement, the attack began with phishing emails to employees of a subsidiary, and ran from December 2014 to January 2015. In 2018 Anthem paid the HHS Office for Civil Rights 16 million dollars, then the largest HIPAA settlement ever, and agreed to a corrective action plan.

## What the regulator said, and what this chapter built

| OCR alleged Anthem failed to… | In our platform |
|---|---|
| conduct an enterprise-wide risk analysis | classification of every table; a policy with rules; this chapter’s review |
| regularly review information system activity | audit logs to a separate account; a reader script; refusals reviewed |
| identify and respond to security incidents | the scanner fails loudly; drift detection; denied access visible |
| implement adequate minimum access controls | default deny; least-privilege roles; masks; row filter; prod read-only |

The table has the four failures that the regulator named. None of what we built would stop a phishing email. But look at the second column: classification and a reviewed policy; audit logs, kept apart and actually read; scanners and drift checks that fail loudly; and minimum access, with masks, so that one stolen identity reaches as little as possible. Governance limits how much one mistake can expose. Anthem settled without admitting liability; these were OCR’s allegations, as reported in the settlement.
