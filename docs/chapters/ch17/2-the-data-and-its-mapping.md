---
chapter: 17
lesson: 2
---

# The data, and its mapping

## The data

{{output 17-010}}

`MakeRaw` generates the raw data: seven daily files of about 6,000 transactions each, 20 stores and 80 products. Planted on purpose: a few transactions sent twice in each file, some voided transactions, 150 transactions from 3 November that only arrive in 6 November’s file, and a price error in 4 November’s file, which the producer will later re-deliver, corrected.

{{output 17-011}}

What arrives. Source column names in capitals; store codes in lower case; quantity and price as text; dates as day, month, year; and the payer as a one letter code. The product file is clean. And the price error: product P007 appears in 70 transactions on 4 November, at 328.30 each; in the re-delivered file, the same transaction costs 32.83. A decimal point in the wrong place, ten times too much.

## Source-to-target mapping

### Agree on the mapping first

| Target column | Type | From | Rule |
|---|---|---|---|
| `store_id` | string | `STORE` | upper case: `s01` → `S01` |
| `amount` | decimal(12,2) | `QTY` × `PRICE` | converted safely; null if it isn’t a number |
| `dispensed_at` | timestamp | `DISPENSED` | read as `dd/MM/yyyy HH:mm`, in UTC |
| `event_date` | date | `DISPENSED` | the day of the business, not of the arrival |
| `payer` | string | `PAYER` | N → PUBLIC, I → INSURANCE, C → CASH |

Before writing transformation code, data teams agree a source to target mapping: for every target column, its type, where it comes from, and the rule. It’s the specification of the transformation, and the document analysts, testers and the source system’s team review together. Amount is quantity times price, converted safely. `dispensed_at` parses the source’s date format. `event_date` is the business date, when the medicine was dispensed, not when the file arrived: the difference is how late data gets handled correctly. And payer decodes one letter codes into names.

### The mapping is the program

{{code 17/pipeline/conf/mappings/silver_dispensing.csv 1-11}}

In many teams, the mapping is a spreadsheet, and a developer translates it into code; then the two slowly drift apart. Here, the mapping is a CSV file in the repository: target column, type, a SQL expression, and the rule in words. `store_id`: `upper(trim(STORE))`. amount: `try_cast` of the quantity, times `try_cast` of the price.

`event_date`: the date part of the parsed dispensing time. And payer: a CASE expression decoding the letters, with UNKNOWN for anything else, rather than null, so a new code shows up in reports instead of disappearing. The silver step reads this file and executes it. Change a rule here, and the pipeline changes: the specification and the implementation can’t drift.
