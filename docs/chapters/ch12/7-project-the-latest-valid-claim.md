---
chapter: 12
lesson: 7
---

# Project: the latest valid claim

## The whole pipeline

{{code 12/spark-transform/src/main/scala/claims/ClaimsPipeline.scala 11-40}}

The project brings it all together. Read system A as CSV and system B as JSON, each through its transformation into the common shape. `unionByName`: stack the two, matching columns by name, not position. Then select the common columns in order. Remove duplicate versions, then validate. Then the latest valid version of each claim, left joined to members, so claims with an unknown member are kept and flagged, and to providers with a broadcast. An anti join finds the claims with `noValid` version at all. And the result is written as Parquet, partitioned by service month, one file per month.

## Count at every step

{{output 12-045}}

The pipeline prints counts at every step, on purpose. Read: 906,000 rows from A, 600,000 from B: 1.5 million combined. After removing duplicate versions: exactly 1.2 million, the number of versions the generator created. 306,000 copies were removed: the 6,000 exact duplicates, plus the overlapping claims that both systems sent. Invalid versions by reason: 46,000 missing members, 4,000 bad amounts, 116 unparseable dates. 600,000 distinct claims; 584,000 have a valid current record. 15,600 claims have no valid version at all, found with the anti join, for example claim 6, whose only date was 31 February.

The current claims by status, with their amounts; 20,000 are VOID, which is a valid final state. 58 current claims have a member we don’t know, kept and flagged rather than dropped. And four examples. Claim 13: version 1 had no member, so version 2 is current. Claim 97: version 2 had a negative amount, so version 1 is current, not the latest, but the latest valid. Claims 100 and 105 came from system A, enriched with plan and specialty. Then the write: about 13 seconds.

{{output 12-046}}

The output folder: one subfolder per service month, ready for reporting by month. In Chapter 13, we’ll write output like this as a Delta table instead, which adds transactions, updates and history.
