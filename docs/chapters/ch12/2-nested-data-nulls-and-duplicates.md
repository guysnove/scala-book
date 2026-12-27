---
chapter: 12
lesson: 2
---

# Nested data, nulls and duplicates

## Arrays, structs and nested data

### Work inside an array

{{code 12/spark-transform/src/main/scala/claims/NestedData.scala 1-31}}

System B’s diagnoses arrive as a real array. `size` counts elements; `element_at` picks one, counting from 1; `array_contains` tests membership. `transform` applies a function to every element: here, keeping the part before the dot. And filter keeps the elements that match a condition. These higher order functions work inside the array, without exploding it. And `posexplode` gives one row per element, with its position.

{{output 12-013}}

JSON gave us an array of strings directly. Claim 4 has two codes. The first is E11.9, and I10 is also there. `transform` gave the categories E11 and I10, and `filter` kept both. Claim 2 contains neither, so filter returned an empty array, not null. And `posexplode` gave one row per code, with positions starting at zero. Note: `explode` drops rows whose array is empty or null. Use `explode_outer` when you must keep them.

### Structs, and JSON text

{{code 12/spark-transform/src/main/scala/claims/NestedData.scala 32-37}}

Structs group related columns into one: here member and provider, as parties. A dot reaches inside. `collect_list` is the opposite of explode: it turns rows back into an array, here the history of statuses per claim. And `to_json` and `from_json` convert a struct to JSON text and back, given a schema.

{{output 12-015}}

The schema shows parties as a struct with two fields. Reaching in gave the provider. `collect_list` gave each claim’s status history: submitted, adjudicated, paid. Be careful: `collect_list` doesn’t guarantee order after a shuffle; sort the array, or use a window, when order matters. And `to_json` produced JSON text, which `from_json` parsed back into columns.

## Nulls and duplicates

### Tools for null

{{code 12/spark-transform/src/main/scala/claims/NullsAndDuplicates.scala 6-35}}

Two problems come up every day: nulls and duplicates. The program has six small rows. Claim 1 appears three times: twice identical, and once with a corrected amount received the next day. Claim 2 has no member, claim 3 no amount, and claim 4 an amount of zero. Null handling functions: coalesce and nvl replace a null with a default. `nullif` does the opposite, turning a value into null: here zero, so that dividing by the amount gives null instead of an error. And `isNull`, to flag. And how nulls sort and group.

{{output 12-017}}

`coalesce` gave UNKNOWN for the member of claim 2. `nvl` turned the missing amount of claim 3 into zero. `nullif` turned the zero of claim 4 into null, so a thousand divided by the amount is null, rather than an error under ANSI mode. Remember the choice you’re making: zero and unknown are not the same thing. When sorting, `asc_nulls_first` put the null amount of claim 3 at the top; you choose where nulls go. Grouping: all the rows with a null member form one group, labeled NULL. In grouping, unlike in comparisons, nulls are treated as equal.

### Three ways to remove duplicates

{{code 12/spark-transform/src/main/scala/claims/NullsAndDuplicates.scala 39-44}}

Then three ways to remove duplicates. `distinct`. `dropDuplicates` on the key columns. And a window: newest first within each key, keep row one.

{{output 12-019}}

Six rows. `distinct` left five: it only removes rows equal in every column, so the corrected version of claim 1 survives alongside the original. `dropDuplicates` on claim and version left four, one per key, but which of the rows of claim 1 it kept is not defined: it depends on partitioning, and can change between runs.

The window also left four, and you can see which: claim 1 with 105, the newest, received on 2 March. Rule: use distinct for exact copies, `dropDuplicates` when any copy will do, and a window when it matters which one you keep. Our project uses `dropDuplicates` only for versions that are true copies across systems, and a window for the latest version.
