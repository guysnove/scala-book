---
chapter: 18
lesson: 7
---

# Case study: a migration under pressure

## TSB, April 2018

In April 2018, the British bank TSB moved its customer and corporate data to a new IT platform. The data migrated, but the new platform suffered technical failures from the start. A significant proportion of its 5.2 million customers were affected, and some problems lasted until December. In December 2022, the two UK regulators fined TSB £48.65 million in total.

The FCA said the bank failed to plan the migration properly, that its governance was insufficiently robust, and that it failed to manage the risks of its outsourcing arrangements. Note what the regulators did not say: the data itself migrated successfully. The failure was in planning, testing at scale and readiness to recover.

## What this chapter offers for a migration

| Run both systems first | Compare every day | Practice the failure |
|---|---|---|
| CDC keeps the new system up to date with the old one, for weeks, before anyone depends on it | compare both systems until every difference is zero, or explained | stop a batch on purpose; restore a version; measure how long it takes |

This chapter’s techniques are used in migrations exactly for this reason. Change data capture keeps a new system continuously in sync with the old, so it can run in parallel, for weeks, before anyone depends on it. Daily reconciliation, as we compare silver with the source’s snapshot, shows whether the two agree, and explains every difference before cut over.

And rehearsal: interrupt a batch on purpose, restore a previous table version, and measure how long recovery takes. In this chapter we interrupt a batch on purpose, and read earlier table versions with time travel. It wouldn’t have prevented every problem in a program of TSB’s size, but a migration you can run in parallel, reconcile and roll back is one you can test before customers do.
