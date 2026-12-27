---
chapter: 11
---

# Practice for chapter 11


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-reconcile}}

## Guided exercises

### 1. Nested JSON

Read `sources/customers`, then:

- select `address.city` and `size(tags)`;
- `explode(tags)` and count customers per tag;
- count customers per city;
- count customers with a null email.

<details markdown="1"><summary>Show the answer</summary>

- 150 customers have the tag `newsletter`, and 75 have the tag `vip`.
- There are 60 customers in each of the five cities.
- 12 customers have a null email.
- Spark reads 301 rows, and one of them is corrupt: the last line was cut off.

Remember that `explode` drops customers without tags. `explode_outer` keeps them. The full output is in [JSON, text and databases](2-json-text-and-databases.md).

</details>

### 2. Partition pruning

Write the sales twice, flat and with `partitionBy("year", "month")`. Then filter March 2026 in both copies and compare:

- the `PartitionFilters`;
- the files read;
- the bytes read;
- the rows the scan outputs.

<details markdown="1"><summary>Show the answer</summary>

| | Flat | Partitioned |
|---|---|---|
| `PartitionFilters` | none | `year = 2026` and `month = 3` |
| files read | 2 | 1 |
| bytes read | about 20 MB | less than 1 MB |
| rows from the scan | 3,000,000 | about 132,000 |

The flat copy must read everything and throw most of it away. In the partitioned copy, Spark opens only the folder for March. The full output is in [Writing, partitions and small files](4-writing-partitions-and-small-files.md).

</details>

### 3. Save modes

Write a small DataFrame to a folder that already exists, using each save mode in turn:

- the default (`errorifexists`);
- `append`, twice;
- `ignore`;
- `overwrite`.

Explain each result. Which mode is idempotent?

<details markdown="1"><summary>Show the answer</summary>

- **The default** stops with an error, because the folder exists. This is a safe default.
- **`append`** adds the new order. The second time, it adds the same order again, so you have a duplicate.
- **`ignore`** writes nothing, without any message.
- **`overwrite`** replaces everything, so the orders of day 1 are gone.

`overwrite` is idempotent: running it twice gives the same folder as running it once. `append` is not. `ignore` can also run twice, but it never writes new data to an existing folder.

</details>

### 4. From a database to the lake

1. Read the H2 `products` table with a partitioned JDBC read (column `id`, from 1 to 250, 4 partitions).
2. Write it to `out/lake/products` with `partitionBy("CATEGORY")`.
3. Count the files in each category folder, and explain the number.

<details markdown="1"><summary>Show the answer</summary>

```
read 250 products in 4 partitions
CATEGORY=Books     4 file(s), 50 rows
...
CATEGORY=Toys      4 file(s), 50 rows

```
There are 4 files per category because each of the 4 read partitions (tasks) wrote its own file into every category folder it had rows for. To get one file per category, `repartition(col("CATEGORY"))` before writing, as in Independent C.

</details>

## Independent exercises

### A. Missing emails

Read the customers with a declared schema, including `_corrupt_record`. Then:

- write customers with a null or blank email to `out/no_email` as JSON, with `_reason`;
- write the rest to `out/customers_ok` as Parquet;
- print the counts: read, unreadable, missing email, ok.

<details markdown="1"><summary>Show the answer</summary>

```
read 301, unreadable 1, missing email 12, ok 288

```

</details>

### B. Codecs for JSON

Write `data/sales` as one JSON file three times: with no compression, gzip and bzip2. For each, compare the size and the number of partitions Spark uses to read it back.

<details markdown="1"><summary>Show the answer</summary>

```
codec          size  partitions when read
none       279.8 MB  3
gzip        35.7 MB  1
bzip2       13.3 MB  2

```

- gzip can’t be split, so the whole file is read by one task.
- bzip2 is splittable and smallest, but the slowest to compress and decompress.

</details>

### C. One file per partition

`repartition(6)` the sales, then write them partitioned by year and month two ways:

- directly;
- after `repartition(col("year"), col("month"))`.

Count the files in each output, and explain the difference.

<details markdown="1"><summary>Show the answer</summary>

```
out/by-month-plain            144 files in 24 month folders
out/by-month-repartitioned     24 files in 24 month folders

```
Without repartitioning, each of the 6 tasks writes one file into every month folder it has rows for: 6 × 24 = 144 files. Repartitioning by `(year, month)` sends each month to one task.

</details>
