---
chapter: 16
lesson: 2
---

# Profiling before rules

## Look first, then write rules

Before writing rules, profile. Profiling measures the data as it is: nulls, distinct values, minimums and maximums, formats, and the most common values. Rules written without looking at the data are guesses. A profile of a few real batches tells you which expectations already hold, which are routinely broken, and where a sensible threshold lies. Our Profile program profiles batch 2, reading every field as text, so nothing is lost to type conversion.

{{output 16-009}}

Batch 2: 20,348 rows. Per column: nulls, distinct values, minimum and maximum. `member_id`: 383 nulls, 1.88%. Our contract will fail anything below 99%. `claim_id`: 20,051 distinct values in 20,348 rows, so some ids repeat. `provider_id`: 301 distinct values, but there are only 300 providers; the maximum, P9999, is the stranger. `service_date` reaches 2 December: in the future.

And a trap in the profile itself. The amounts are read as text, so min and max compare them as text: the minimum of `billed` shows as 100.9, and its maximum as 999.62. In fact the amounts run from 20 to over 2,000. As text, 2000 comes before 300. Profile with the right types, or you’ll write rules from misleading numbers.

{{output 16-010}}

Frequencies find what ranges can’t. Status has four values: PAID, DENIED, PENDING, and 422 PAYED, a misspelling. Diagnosis codes that don’t match the pattern: `dx res 1`, the right code in the wrong form, 404 times; and `DX-XX-99`, well formed but not a real code, 426 times. And every amount converts to a number: zero failures. From this profile we can write the rules, and set thresholds with evidence: what normal looks like, and how far from normal batch 2 is.
