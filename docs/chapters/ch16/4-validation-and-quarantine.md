---
chapter: 16
lesson: 4
---

# Validation and quarantine

## From contract to rules

{{code 16/data-quality/src/main/scala/dq/Validator.scala 11-32}}

The Validator. First, `schemaProblems`: every required field in the contract must be a column of the batch, and any column the contract doesn’t know is reported as unexpected. Only a missing required field is `breaking`; an unexpected field may be a new optional one, so it is reported, and the batch goes on. Then `rowRules` turns the contract into Spark column expressions. For each field: required means the raw text is not null or blank; a type check means the raw text was present but the typed value is null, so the conversion failed; a pattern, with rlike; allowed values, with isin; a minimum; and a reference, which checks a column we add by joining the reference table.

Plus the contract’s explicit rules: the SQL text becomes a column expression with expr, with the batch date filled in. `coalesce` with true means a rule that can’t be evaluated, because an input is null, doesn’t fail twice: the null itself is already caught by the required rule. Each rule is a name, a dimension, a severity and a Boolean column. Nothing here is specific to claims.

## One row on its way

{{diagram 16-016}}

Take one bad row. It arrives as text: no member, and paid 1500 where only a thousand was allowed. We keep the raw text, and add typed columns with `try_cast`. A value that can’t convert becomes null, without failing the job, and the type rule notices. Every rule is evaluated: a when expression gives the rule’s name if it fails, and null if it passes.

`array_compact` drops the nulls, leaving an array of failed rule names: here two of them. Every reason, not just the first. Then one split: an empty array means valid; otherwise the row goes to quarantine, with its original text and all its reasons. Someone fixing the data needs both.

{{code 16/data-quality/src/main/scala/dq/Validator.scala 34-69}}

The validate function, in order. Exact duplicates first: `dropDuplicates` over every column keeps one copy, and we count how many were removed, so they’re reported rather than silently lost. Then each field, as the raw text and a typed column: `try_cast` to the contract’s type. References: for each one, a broadcast left join to the reference keys. A match sets the reference column to true.

A left join, so no claim is lost. The arrays of failed errors and failed warnings, built as we just saw. And the split, valid and invalid. Before it, conflicting duplicates: the same `claim_id` with different content. We can’t know which copy is right, so every copy gets the error conflicting duplicate, and goes to quarantine for the producer to resolve.

### The row that disappeared

How do you count the rows for each key? The first version grouped by `claim_id`, counted, and joined the counts back to the rows. That join has a hole. A row without a `claim_id` has a null key, and null is never equal to null, so it finds no partner. It is not in the valid rows, and not in the quarantine either. It is simply gone, and it was the worst row of the file.

A window has no join. `count(lit(1)).over(sameKey)` puts the count on every row, and every row stays. A test sends two rows without a key, and expects both in quarantine.

{{spark 16/NullKey | Three rows, one of them without an id. Count the rows after the join and after the window.}}

## Three kinds of duplicate

| Kind | How to find it | What to do |
|---|---|---|
| an exact copy | `dropDuplicates()`, and count before and after | keep one, and report how many |
| the same key, other content | group by the key, and count different contents | quarantine all copies; the producer must decide |
| the same thing, another key | group by the attributes that identify it | mark it as probable; let a person look; never delete it automatically |

Duplicates come in three kinds, and need different handling. Exact copies, usually a file sent twice or a retried write: safe to keep one, as long as you report it. The same key with different content: two versions of one claim, and we can’t tell which is right. Quarantine both. And the hardest: the same real claim under two different keys, say a claim sent again with a new id.

You find these by matching on the attributes that identify the claim: member, provider, date, diagnosis, amount. They’re probable duplicates, not certain ones: two identical consultations on the same day are possible. Flag them for review; never delete them automatically. The Duplicates program counts all three in batch 2.

{{output 16-019}}

The Duplicates program, on batch 2. 297 exact duplicate rows; 297 claim ids with more than one row, and none of them with different content. So every repeated key here is an exact copy: safe to keep one. Then the probable duplicates across keys: 51 groups of rows that agree on member, provider, date, diagnosis and amount, but have two different claim ids.

These are the claims we re-sent under new ids, CL9 followed by the original number. Notice the first rows have a NULL member: grouping treats nulls as equal, so two rows with a missing member still match. And the first one’s service date is in December: the re-send copied the original row’s problems too. A key-based check would never have found these; matching on attributes did.

## The quality pipeline

### The pipeline

{{code 16/data-quality/src/main/scala/dq/QualityPipeline.scala 47-82}}

`QualityPipeline.run` reads the batch of a day with every value as text, so every value stays exactly as it was sent, and loads the contract. Step 1, the schema check. If there are problems, we print them, log the batch as rejected, raise a critical alert naming the contract owner, and return: nothing is loaded. Step 2, validate, and reconcile: input must equal valid plus invalid plus exact duplicates removed.

If that equation doesn’t hold, rows have gone missing somewhere. Then the program says MISMATCH, raises a critical alert, and stops before anything is published. A check that only prints a message does not protect anybody. This one line is the lesson of the case study at the end of this chapter. Step 3, record everything, as Delta tables: the quarantined rows, the per rule statistics, and the check results, each tagged with the batch. These tables are the history that monitoring, and auditors, will read.

### Prove that nothing got lost

| Compare | Between | Where |
|---|---|---|
| numbers of rows | the input and output of each step | input = valid + invalid + duplicates removed |
| sums of amounts | source and target | Chapter 14: the paid totals match to the cent |
| keys | keys in the source and in the target | Chapter 15: the deleted customers were found |
| control totals | the list from the producer and what arrived | worth adding to the contract |

Reconciliation proves that nothing was lost or invented between two points. Row counts: the input of a step must equal its outputs, every row in exactly one place. Sums of amounts, as we did in Chapter 14, when the fact table’s paid total matched the source to the cent. And keys, as in Chapter 15, which found deleted customers. And control totals: many producers send a small manifest with each batch, the row count and the total amount, so the receiver can check that everything arrived. A cheap check worth asking for in the contract.
