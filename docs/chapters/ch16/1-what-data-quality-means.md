---
chapter: 16
lesson: 1
---

# What data quality means

## Good enough for its purpose

What does data quality mean? The most useful definition is: fit for purpose. Data is good when it serves what its consumers need it for. So quality isn’t perfection. It’s agreed expectations, measured. The same claims might be good enough for a monthly trend chart, where a few missing rows don’t matter, and not good enough for paying a provider, where every amount must be right. That’s why the producer and the consumers need to agree, and write it down.

## Seven dimensions

| Dimension | Question | In our claims |
|---|---|---|
| completeness | Is everything there that should be? | `member_id` is present; about 20,000 rows a day |
| validity | Does each value have the right type, form and range? | a code like DX-RES-01; a status from a list; amounts of 0 or more |
| accuracy | Does it match reality? | paid ≤ allowed ≤ billed |
| consistency | Do related values agree? | DENIED pays 0; received after the service |
| uniqueness | Is each thing recorded once? | one row for each `claim_id` |
| integrity | Do references point to real things? | the provider exists |
| timeliness | Is it recent enough? | the newest record is less than 72 hours old |

Quality is usually broken into dimensions. Completeness: is everything there? Every claim needs a member, and a day should bring about 20,000 claims. Validity: right type, format and range. Accuracy: does it match reality? We can’t see reality directly, but we can test relationships that must hold, like paid being no more than allowed. Consistency: related values agree; a denied claim pays nothing. Uniqueness: each claim once. Integrity: references point to things that exist. And timeliness: is the data recent enough to be useful? Each rule we write will name the dimension it measures, so we can report quality per dimension.

## The data and its problems

### Claims with planted mistakes

{{code 16/data-quality/src/main/scala/dq/MakeClaims.scala 23-53}}

Our data. `MakeClaims` generates reference data, 5,000 members, 300 providers and 40 diagnosis codes, and three daily batches of about 20,000 claims. Then it plants problems, so we know exactly what the framework should find. Each kind of problem gets its own random draw. The problems, one per dimension: a missing member, for completeness; provider P9999, which doesn’t exist, for integrity; diagnosis codes that don’t exist, or in the wrong format; a status spelled PAYED; service dates in the future; claims received before the service happened; and payments larger than the allowed amount.

Batch 1 has problems in about 0.2% of rows for each kind of problem. Batch 2, ten times as many, 2%; plus exact duplicate rows, and 50 claims sent again under new claim ids. And batch 3: the producer changed the schema without telling anyone. `member_id` is now called `patient_id`, and `billed` is sent as text with a currency.

{{output 16-006}}

Generated: the reference data, and the three batches. Batch 1, 20,032 claims: 20,000, plus 32 duplicates. Batch 2 has more, because of its duplicates and re-sent claims. Batch 3, exactly 20,000.

{{output 16-007}}

And what a claim looks like: one JSON object per line. Claim id, member, provider, dates, a diagnosis code, three amounts and a status. Batch 3’s first line shows the change: `patient_id` instead of `member_id`, and billed as a string with EUR. Nothing in the file says the format changed. Only a check against what was agreed will notice.
