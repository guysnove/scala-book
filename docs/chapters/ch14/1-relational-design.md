---
chapter: 14
lesson: 1
---

# Relational design

## The data: a synthetic claims system

### Invented members, providers and claims

{{code 14/claims-warehouse/src/main/scala/dw/MakeSource.scala 15-44}}

The generator, `MakeSource`. 8,000 members, each with a birth year, a region and a plan. About one member in five changes plan, and one in ten moves region, on some date in 2025 or 2026. These changes are the history our warehouse must keep. 400 providers. A few names have a typo, Clinc instead of Clinic, which is corrected later; and some providers change network status. And made up reference codes: 40 diagnoses in eight categories, and 60 procedures.

{{code 14/claims-warehouse/src/main/scala/dw/MakeSource.scala 45-72}}

300,000 claims over 22 months, each with a submitted date, and, depending on its status, an adjudicated date and a paid date. One claim in 20 is denied, and the most recent ones are still pending. Each claim has one to five lines, one per procedure, with units, the billed, allowed and paid amounts. And a flat extract of 2,000 lines, for the normalization lesson, with one value planted wrong.

{{output 14-005}}

8,000 members, 2,328 change rows, 400 providers and 24 provider updates, 40 diagnoses, 60 procedures, 300,000 claims, and 901,000 claim lines. Plus the flat extract.

{{output 14-006}}

The exports are CSV files, one folder per table. A claim: who, which provider, when, which diagnosis, its dates and status. Claim lines: procedure, units and amounts. And the member changes: an effective date, and the new plan or region, or empty when that attribute didn’t change.

## Relational design and normalization

### Tables, rows and keys

| Word | Meaning | In our source |
|---|---|---|
| entity → table | one kind of thing, one table | members, providers, claims, claim lines |
| primary key (PK) | the column or columns that identify a row: unique, never null | `claims.claim_id`; for lines: `claim_id` and `line_no` |
| foreign key (FK) | a column that points to the key of another table | `claims.member_id` → `members.member_id` |
| business key | an identifier from the business | member `M00046` |
| surrogate key | a number without meaning, made by the warehouse | `member_sk` 46 and 8010: two versions of one member |

Relational design starts with entities: each kind of thing gets its own table. Members, providers, claims, and claim lines. A primary key identifies each row: unique, and never null. Sometimes it’s one column, like the `claim_id`; sometimes two, like `claim_id` plus line number. A foreign key points from one table to another’s primary key: each claim refers to a member. That’s how tables relate. Keys that come from the business, like a `member_id`, are natural keys. And keys the warehouse invents, plain numbers with no meaning, are surrogate keys. We’ll see why the warehouse needs both.

### The source as a diagram

{{diagram 14-008}}

This is the design of the claims system. Each box is a table, with its primary key. Arrows are foreign keys. A claim refers to a member, a provider and a diagnosis: many claims to one member. A claim line refers to its claim and a procedure. This is a normalized, third normal form design, typical of an operational system: each fact once, many small tables.

### What goes wrong in one big table

| Problem | In one flat table | In separate tables |
|---|---|---|
| update | the region of a member is on every line; change some and miss one, and the copies disagree | change one row in `members` |
| insert | a new provider can’t be stored before the first claim | add a row to `providers` at any time |
| delete | delete the only claim of a provider, and the provider is gone too | the provider stays |

Normal forms exist to prevent three anomalies. An update anomaly: in a flat table, a member’s region must be changed on every line; miss one, and copies disagree. We’re about to see a real one. An insert anomaly: you can’t record a new provider until they have a claim. And a delete anomaly: delete a provider’s only claim, and you lose the provider’s details too. Separate tables avoid all three.

### Normal forms in plain words

| Form | Rule | Broken, for example, by |
|---|---|---|
| 1NF | one value in each cell | the diagnoses `DX-1;DX-2` in one column |
| 2NF | every column depends on the **whole** key | the date of the claim in `claim_lines`: it depends only on `claim_id` |
| 3NF | no column depends on another column that is not a key | the description of the procedure on each claim line: it depends on the procedure code |
| the goal | store every fact once | then an update happens in one place |

Normalization is a set of rules for avoiding repeated facts. First normal form: one value per cell. A list of codes in one text column breaks it. Second normal form: in a table with a composite key, every column must depend on the whole key. The key of `claim_lines` is the claim number plus the line number. The date of the claim depends on the claim number alone, which is only a part of that key, so it belongs in the claims table.

Third normal form: no column may depend on another non key column. Suppose that a claim line holds a procedure code and also the description of that procedure. The description depends on the code, and the code is not a key of the line. So the description belongs in a procedures table. The region of a member is the same kind of mistake: it depends on the member. The goal is simple: store each fact once. Then an update happens in one place, and two copies can never disagree. Let’s see what happens when they can.

### Take a flat file apart

{{code 14/claims-warehouse/src/main/scala/dw/Normalization.scala 9-40}}

`Normalization.scala` works on the flat extract: every claim line carries a copy of the member, provider and diagnosis details. First we measure the redundancy. Then look for an update anomaly: a member whose region has two different values in the same file. Then decompose into third normal form: members, providers, diagnoses, claims and lines, each fact in one place. For members, where copies disagree, we keep the most common value. And join it all back: denormalizing, on purpose, for reading.

{{output 14-012}}

The flat extract: claim 1’s two lines both carry member 801, the Highlands region, the silver plan, the provider and the diagnosis. And look at claim 2: line 1 says Coast, line 2 says coast, in lower case. 2,037 rows for 671 members: each member fact is stored three times on average. Every copy is a chance to disagree, and one did: member 4350 has two regions. That’s an update anomaly. Which is right? The file can’t tell you.

{{output 14-013}}

Third normal form: 671 members, 331 providers, 40 diagnoses, 700 claims and 2,037 lines. Member 4350 now has one region: Coast, the most common value. Each fact lives in one place. And joined back together: the same 2,037 rows, and the same total paid, to the cent. Normalized for writing and integrity; denormalized, on purpose, for reading. A dimensional warehouse is a disciplined form of denormalization, and that’s where this chapter is going.
