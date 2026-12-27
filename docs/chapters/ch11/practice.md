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

See this chapter and `chapter_runs.log`, sections `readjson`, `partitioned` and `savemodes`.

</details>

### 2. Partition pruning

Write the sales twice, flat and with `partitionBy("year", "month")`. Then filter March 2026 in both copies and compare:

- the `PartitionFilters`;
- the files read;
- the bytes read;
- the rows the scan outputs.

The lessons of this chapter show this step by step, with the real results.

### 3. Save modes

Write a small DataFrame to a folder that already exists, using each save mode in turn:

- the default (`errorifexists`);
- `append`, twice;
- `ignore`;
- `overwrite`.

Explain each result. Which mode is idempotent?

The lessons of this chapter show this step by step, with the real results.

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
