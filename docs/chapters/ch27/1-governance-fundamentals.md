---
chapter: 27
lesson: 1
---

# Governance fundamentals

## What data governance is

<div class="cards"><div><h4>Decisions</h4><p>What is this data, how sensitive is it, who may use it and for what, how long do we keep it.</p></div><div><h4>People</h4><p>Owners decide, stewards look after meaning and quality, custodians run the platform.</p></div><div><h4>Controls</h4><p>The decisions turned into things that actually happen: grants, masks, tags, constraints, retention rules.</p></div><div><h4>Evidence</h4><p>Proof the controls work and are used: tests, audit logs, lineage, scan results.</p></div></div>

Data governance often sounds like a committee and a pile of documents. It is easier to think of four things. First come decisions: what is this data, how sensitive is it, who may use it and for what purpose, and how long do we keep it. And people who make those decisions: owners, stewards and custodians. Then controls: the decisions turned into things that actually happen, like grants, masks, tags, constraints, and retention rules. And evidence: proof that the controls exist and work, such as tests, audit logs, lineage and scan results. Without controls, a decision is only a wish. This chapter builds all four.

## Who does what

| Role | Responsible for | In our platform |
|---|---|---|
| Data owner | Accountable: approves access, sets classification and retention | claims-data-owner (the platform team) |
| Data steward | Meaning, definitions, quality rules, answering questions | claims operations, member services, finance analytics… |
| Custodian | Runs the platform: storage, compute, backups, the controls | the deploy identity and its scripts |
| Consumer | Uses the data within the purpose they were granted | engineer, analyst, auditor roles |

Every table needs an owner, the person or team accountable for it: they approve access, set the classification, and decide retention. A steward looks after meaning and quality: what does “paid” mean, and who to ask when the numbers look wrong. A custodian runs the platform and its controls; and consumers use the data, within the purpose they were granted. In our platform the owner is the platform team, whose identity also runs the pipeline. Each table names a steward. And three consumer roles: engineer, analyst and auditor. The next lessons write all of this down as code.

## The start: nobody may do anything

{{output 27-004}}

This is the start, before any rules were applied. Unity Catalog denies by default. The production catalog has no grants at all: only its owner, our pipeline identity, can use it. No tags either.

## What a role sees: nothing

{{output 27-005}}

The analyst role tries to read the gold table. This is refused, because the role doesn’t even have `USE CATALOG`. Default deny is the right starting point: secure, but useless for everyone else. Governance is how we open it up exactly as far as each role needs, and no further.
