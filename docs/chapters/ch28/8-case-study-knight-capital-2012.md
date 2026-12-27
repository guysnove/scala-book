---
chapter: 28
lesson: 8
---

# Case study: Knight Capital, 2012

## Eight servers, one forgotten

On 1 August 2012 Knight Capital, then a major US trading firm, began trading with new code that had been copied to its eight order routing servers by hand, over several days. One server was missed. On that server, a flag reused by the new code woke up old code that should have been dead for years.

In the first 45 minutes of trading, its router sent more than 4 million orders into the market, while trying to fill just 212 customer orders. Knight lost more than 460 million dollars. The SEC found that Knight lacked adequate controls and procedures for code deployment and testing, and Knight paid a 12 million dollar penalty, without admitting or denying the findings.

## What was missing, and what our pipeline does

| Missing at Knight (per the SEC order) | In our pipeline |
|---|---|
| a second technician to review each deployment | a required reviewer approves every production deployment |
| controls for orderly deployment of new code | one script deploys every environment the same way; no hand copying |
| retesting dead code left on servers | the bundle replaces the whole job; no leftovers on a cluster |
| controls to halt aberrant behavior | deployment checks against a known answer; a failure stops promotion |

The SEC listed what was missing. No second technician reviewed the deployment. No controls ensured new code was deployed in an orderly way. Old code left on servers wasn’t retested. And nothing halted the system when it behaved abnormally. Our pipeline is tiny by comparison, but look at the second column: a reviewer approves every production deployment; one script deploys every environment the same way, so nobody copies files by hand; every deploy replaces the whole job definition; and checks against a known answer stop a bad version before it moves on. Automation doesn’t remove judgment. It removes the steps where a tired person can forget one server out of eight.
