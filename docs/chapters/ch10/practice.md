---
chapter: 10
---

# Practice for chapter 10


Try every exercise before you open its answer. The answers come from real runs of the solutions.
{ .lead }

## Exercises that check your answer

Write your answer in the box and choose the button to check it. The page runs your code and tells you what is still wrong. Spark needs 20 to 30 seconds for the first start.

{{exercise spark-clean}}

## Guided exercises

### 1. Top products with a pair RDD

Find the 3 products with the most units sold, ignoring returns (quantity ≤ 0):

- read `data/sales` as text;
- map to `(product, quantity)`;
- `reduceByKey`;
- `takeOrdered(3)` by quantity, descending, then by name.

<details markdown="1"><summary>Show the answer</summary>

```
RDD:       (P005,60000), (P010,60000), (P015,60000)
DataFrame: (P005,60000), (P010,60000), (P015,60000)
Dataset:   ProductTotal(P005,60000), ProductTotal(P010,60000), ProductTotal(P015,60000)

```

- All three give the same answer. The tie comes from the regular synthetic data, so ordering by product name breaks it.
- In the DataFrame plan, `orderBy + limit` becomes `TakeOrderedAndProject`.
- The scan reads only `product, quantity`.

</details>

### 2. The same with a DataFrame

Use `groupBy("product").agg(sum("quantity"))`, `orderBy(desc(...), col("product"))` and `limit(3)`. Call `explain()`: which operator replaced the sort plus limit?

<details markdown="1"><summary>Show the answer</summary>

The operator is `TakeOrderedAndProject`. It finds the top 3 without sorting the whole table: each task keeps only its own best 3 rows. The result is the same as in exercise 1: P005, P010 and P015, each with 60,000 units. The scan reads only the two columns `product` and `quantity`.

</details>

### 3. The same with a Dataset

Use `as[Sale]`, `groupByKey(_.product)` and `mapGroups`, returning a `ProductTotal(product, quantity)` case class.

<details markdown="1"><summary>Show the answer</summary>

`ProductTotal(P005,60000)`, `ProductTotal(P010,60000)` and `ProductTotal(P015,60000)`: the same answer as in exercises 1 and 2. The difference is what you get back. The rows are now objects of your own case class, so the compiler knows their fields. `mapGroups` needs a real object for every row, so expect it to be slower than the DataFrame version. [One calculation, five ways](6-one-calculation-five-ways.md) measures this.

</details>

### 4. Cache a DataFrame

Filter the sales (quantity > 0) and add a revenue column. Then run two queries on the result (revenue by store, lines by product):

1. Time them.
2. `cache()` and `count()`, then time the two queries again.
3. Print `storageLevel`. Which level does a DataFrame’s `cache()` use?

<details markdown="1"><summary>Show the answer</summary>

```
not cached: revenue by store       12.53 s
not cached: lines by product        4.09 s
cache(): first action fills it     17.83 s
cached: revenue by store            1.77 s
cached: lines by product            2.65 s
storage level: Disk Memory Deserialized 1x Replicated

```
A DataFrame’s `cache()` uses MEMORY_AND_DISK. For an RDD, `cache()` means MEMORY_ONLY.

</details>

## Independent exercises

### A. A month partitioner

Write a `Partitioner` with 12 partitions that sends each sale (key: its date string) to the partition for its month. Print the number of sales per partition. Check that every record is in its own month’s partition.

<details markdown="1"><summary>Show the answer</summary>

The months fall into partitions 1–11, with about 251,000–278,000 sales each.

- Partition 12 is empty, because the generated dates run from 1 Jan to 30 Nov 2026.
- `every record is in its month’s partition: true`

</details>

### B. Lambda or column?

On `data/sales_parquet` as a `Dataset[Sale]`, select the prices of store ST07 in two ways:

- `filter(s => s.store == "ST07").map(_.price)`
- `filter($"store" === "ST07").select($"price".as[Double])`

For each, compare `PushedFilters` and `ReadSchema` in the executed plan, and the time.

<details markdown="1"><summary>Show the answer</summary>

```
lambda: PushedFilters: [], ReadSchema: struct<id:string,date:date,store:string,product:string,quantity:int,price:double>
column: PushedFilters: [IsNotNull(store), EqualTo(store,ST07)], ReadSchema: struct<store:string,price:double>
lambda: 75,000 rows in 2.17 s
column: 75,000 rows in 0.87 s

```

</details>

### C. Three ways to a schema

Read the CSV three ways:

- with no schema;
- with `inferSchema`;
- with an explicit schema.

For each, count the jobs (use a listener), the time and the resulting column types.

<details markdown="1"><summary>Show the answer</summary>

```
no schema        jobs: 1   6.79 s  all columns string
inferSchema      jobs: 2  12.16 s  date:date, quantity:int, price:double
explicit schema  jobs: 0   0.77 s  date:date, quantity:int, price:double

```

- With no schema, Spark still runs one job, to read the header line.
- `inferSchema` reads the data to guess the types.
- An explicit schema is free, and the result is exactly the types you chose.

</details>
