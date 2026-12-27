---
chapter: 19
lesson: 8
---

# Case study: alerts nobody acted on

## Knight Capital, 1 August 2012

On 1 August 2012, in the first 45 minutes after the US market opened, Knight Capital’s order router sent more than 4 million orders into the market while trying to fill just 212 customer orders. Knight lost more than $460 million. The SEC’s findings, from its 2013 order: new code had been deployed incorrectly in late July. And before the market opened that morning, an internal system had sent 97 automated emails to a group of staff, flagging an error in the router. They weren’t acted on. This was a trading system, not a data pipeline, but the operational lessons are the same.

| Warnings must lead to action | Stop on a bad sign | Release with care |
|---|---|---|
| few, clear, and sent to one person on duty, with what failed and what to do | a gate that stops the next steps is safer than going on | DAGs and jobs have versions and tests, and go to every environment in the same way |

Three lessons for orchestrated pipelines. Alerts must be actionable: few, specific, routed to whoever is on call, saying what failed and what to do. 97 emails to a group is noise, however correct each one is. Stop on bad signals: a branch that halts downstream work when quality fails, like our quarantine branch, is safer than carrying on and cleaning up later. And deploy pipelines like code: DAGs and jobs versioned, tested before they run, and deployed identically everywhere. We’ll test our DAG in this chapter, and build the deployment pipeline in the CI and CD chapter.
