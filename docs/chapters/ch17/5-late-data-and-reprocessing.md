---
chapter: 17
lesson: 5
---

# Late data and reprocessing

## Late-arriving data

### Data that arrives late

{{sim late}}

Normally each day’s file contains that day’s transactions: the batch date and the event date match. But sometimes a store’s system is offline, and its transactions from 3 November arrive in 6 November’s file. Arrival date and business date now differ. If gold only recomputed the batch date, 6 November, the totals of 3 November would be wrong forever. Because silver works out which event dates each batch changed, gold recomputes both 3 and 6 November. Partitioning gold by event date, and recomputing the affected dates, handles late data without reprocessing everything.

{{output 17-033}}

On 6 November, silver inserted 6,150 rows: 6,000 from that day, and the 150 late ones. And both gold steps recomputed two dates, 3 and 6 November, reading 11,760 rows. 7 November is a normal day.

{{output 17-034}}

The report shows the rows per layer: 43,390 in bronze, 43,200 in silver after de-duplication; 140 rows of store sales, 20 stores times seven days. And revenue per day, from gold, against the same sum recomputed straight from silver: they agree on every date, including 3 November, after its late rows. This reconciliation is cheap; run it every time. But look at 4 November: 278,904, about 40,000 above the other days. That’s the price error, P007 at ten times its price. The pipeline did its job correctly; the data was wrong.

## Reprocessing

### Do a day again

Reprocessing re-runs a batch that was already processed: because the source corrected the input, or because our logic changed. Here the producer re-delivers 4 November with the price corrected. Every layer’s write pattern is idempotent, so reprocessing is one command: run 4 November again, with `--force`.

### The producer sends 4 November again

The corrected file replaces the original in the landing area. 70 lines are different: the 70 transactions with P007.

{{output 17-037}}

Bronze replaced its partition: 6,171 rows, the new file. Silver read them all, and its merge inserted zero and updated exactly 70: only the rows whose content changed, found by the row hash. Gold recomputed 4 November.

{{output 17-038}}

And the report: 4 November is now 236,060, in line with the other days, and gold still agrees with silver everywhere. Nothing else changed. Reprocessing a day took one command and touched only what had changed.
