---
chapter: 29
lesson: 9
---

# Reliability, and a case study

## Reliability engineering

### Six habits

<div class="cards"><div><h4>Expect failure</h4><p>Files arrive late, formats change, clusters don’t start. Design for it.</p></div><div><h4>Make re-runs safe</h4><p>Idempotent writes turn mistakes into non-events.</p></div><div><h4>Measure what users need</h4><p>SLOs on the data, not just the job.</p></div><div><h4>Small blast radius</h4><p>Try changes in dev first; restore needs the owner.</p></div><div><h4>Write it down</h4><p>Runbooks before the incident; reports after it.</p></div><div><h4>Learn without blame</h4><p>Ask what let the error through, not who made it.</p></div></div>

All three kinds of failure in the first card happened in this chapter. Writes that can run twice saved the day in both incidents.

### A runbook

{{code 29/claims-platform/runbooks/data-quality-alert.md 5-16}}

A runbook is what the person on call follows at three in the morning, half awake. This one is for a data quality alert. It starts with containment: tell people the numbers are suspect. And the recovery steps are the ones that this chapter learned the hard way: find the version before the bad load in the table’s history, restore it as the owner, then reload the day from the corrected file. Written while it’s fresh, it saves the next person the 24 minutes it took us.

### Which runbook, and when?

| You see | Runbook | First step |
|---|---|---|
| the load task failed | pipeline-failed.md | read the error; was it retried? |
| freshness CRITICAL | stale-data.md | is the file in landing? |
| mean_amount, quarantine, silver_vs_bronze | data-quality-alert.md | contain: warn the data’s users |
| duration WARNING | slow-run.md | which step? compare stage metrics |
| a higher bill than expected | cost-spike.md | is anything still running? |

Five runbooks, one per kind of alert, all in the repository next to the code they describe, and reviewed like code. Each starts from what the on call person sees, and ends with the data verified, not just the job green.

### Is it ready for production?

| Question | Answer |
|---|---|
| tested, versioned, deployed the same way every time? | yes (Chapter 28) |
| SLOs written down and measured? | yes: 7 checks |
| a green run with wrong data detected? | yes, since 1.4.1 |
| can we recover data from a bad load? tested? | yes: restore + reload |
| will a failure reach a person without anyone looking? | no: no notification set up |
| is the performance baseline fair? | no: cold vs warm |
| is the input checked against an agreed contract? | no: header only |

Before a system is trusted with real work, a production readiness review asks: when it breaks, will we know, and can we fix it? Each answer needs evidence. Ours: the deployment process, the SLOs, detection of wrong data, and a tested recovery: yes. And three times no. Nobody is notified without looking. The performance baseline isn’t fair. And the input format isn’t agreed with the sender. So the decision, written in the review: ready for dev and QA; not for production until those three are closed. A review that can say no is the only kind worth doing.

## Case study: missing COVID-19 cases, 2020

### Missing cases, England, October 2020

You know this case from earlier chapters. Here it is again, from the view of the people who run a system. In October 2020, Public Health England announced that 15,841 positive COVID-19 test results, from 25 September to 2 October, had been left out of England’s reported daily cases. Its statement described a technical issue in the data load process that moves positive lab results into reporting dashboards.

The BBC and others reported the cause: the process used an old Excel file format, limited to about 65,000 rows, and rows beyond the limit were simply cut off, without an error. People still got their results; but contact tracing of their contacts was delayed.

### Which check would have caught it?

| What happened | The check that catches it |
|---|---|
| rows beyond a limit were dropped, with no error | reconciliation: rows in = rows loaded + rows rejected |
| daily totals came out lower than reality | volume: today against recent days |
| found by people, days later | a monitor that runs after every load |
| a spreadsheet in the middle of the pipeline | a load step with tests, versions, and a run log |

It is like our first incident: the process said it worked, and the data was wrong. Rows were dropped without an error. A reconciliation check, rows in against rows loaded plus rows rejected, fails on the very first truncated file. Our pipeline has had that since Chapter 25. A volume check compares today with recent days. A monitor that runs after every load finds it in seconds, not days. And replacing a hand-built spreadsheet step with a tested, versioned load step removes the limit altogether. None of this is advanced. It’s the discipline of this chapter, applied before the day it’s needed.
