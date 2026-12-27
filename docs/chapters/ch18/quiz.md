---
chapter: 18
---

# Quiz and summary for chapter 18

## What to remember

- An incremental load costs as much as the change, not as much as the table.
- Every feed has duplicates, a wrong order and late changes. The `lsn` gives the true order.
- A `MERGE` with a guard ignores old news, and can run twice.
- The current table skips a late change. The history puts it in its place.
- Deleted rows stay, marked as deleted. Then a late change can’t bring them back.
- Write the progress last. After a crash, run the same batch again.
- The best test: calculate everything again from the start, and compare.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- MERGE (upsert), including conditional updates and schema evolution: <https://docs.delta.io/delta-update/>
- Schema evolution (`mergeSchema`, `autoMerge`): <https://docs.delta.io/delta-batch/>
- Table utilities (`DESCRIBE HISTORY`, `DESCRIBE DETAIL`, `VACUUM`, `RESTORE`): <https://docs.delta.io/delta-utility/>
- Optimizations (`OPTIMIZE`, Z-ordering): see "Optimizations" in <https://docs.delta.io/>
- Change Data Feed: <https://docs.delta.io/delta-change-data-feed/>
- Debezium documentation (log-based CDC, event structure, at-least-once delivery): <https://debezium.io/documentation/>
- Window functions (`row_number`, `lead`): <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-window.html>
- FCA, "TSB fined £48.65m for operational resilience failings" (20 December 2022): <https://www.fca.org.uk/news/press-releases/tsb-fined-48m-operational-resilience-failings>
- Bank of England (PRA), "TSB fined for operational resilience failings" (December 2022): <https://www.bankofengland.co.uk/news/2022/december/tsb-fined-for-operational-resilience-failings>
