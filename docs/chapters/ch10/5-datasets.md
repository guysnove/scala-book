---
chapter: 10
lesson: 5
---

# Datasets

## Datasets and encoders

### Datasets in code

{{code 10/spark-apis/src/main/scala/apis/Datasets.scala 6-36}}

A Dataset is a distributed collection of typed Scala objects. First, `import spark.implicits._` provides encoders for case classes and basic types, and the short way to write a column, with a dollar sign. `.as[Sale]` turns the DataFrame of rows into a `Dataset[Sale]`. Spark matches columns to the case class fields by name, and checks the types. Now head returns a real Sale, and the compiler knows its fields: quantity times price is ordinary Scala.

Typed transformations take plain Scala functions on Sale objects: filter with a lambda, map to a tuple of store and revenue, and `groupByKey` with `reduceGroups`, the typed version of a group by. `joinWith` keeps both sides as objects: a Dataset of pairs of Sale and Store. And at the end, the encoders themselves: one derived for the Sale case class, and one using Kryo, a general purpose serializer.

{{output 10-042}}

The first Sale prints as a case class, with its fields in order, and `first.quantity` times `first.price` gives -11: a return. `reduceGroups` gave 40 stores. `joinWith` returns a tuple of a Sale and its Store. A Dataset also accepts column expressions: group by store and sum, the same as a DataFrame. And the encoders’ schemas: the Sale encoder maps every field to a typed column, while the Kryo encoder stores the whole object as one binary column, value. The next pages show why that difference matters.

### From one to the other

{{code 10/spark-apis/src/main/scala/apis/Conversions.scala 1-24}}

You can move between the three APIs at any time. An RDD of case class objects becomes a DataFrame with `toDF`, and Spark takes the schema from the case class. A DataFrame becomes a Dataset with `as`. `createDataset` makes one directly from a Scala collection. And `.rdd` goes back down: from a Dataset you get an RDD of objects; from a DataFrame, an `RDD[Row]`.

{{output 10-044}}

The RDD holds two Store objects. The DataFrame’s schema came from the case class: store, region and city, all strings. The Dataset gives back Store objects; `toDF` turns them into rows. `ds.rdd` gives a `Store`; `df.rdd` gives a `Row`. And the last line confirms it: a DataFrame is a Dataset, of Row.

### Datasets and null

{{code 10/spark-apis/src/main/scala/apis/NullsInDatasets.scala 1-22}}

There are two case classes: `Line`, with quantity as a plain Int, and `SafeLine`, with quantity as an `Option[Int]`. A tiny DataFrame where the second quantity is null: perfectly normal in real data. Convert it to Line. And to `SafeLine`, then add up the quantities, treating a missing one as zero.

{{output 10-046}}

The schema says quantity is nullable. `as[Line]` fails, at run time, with a `SparkRuntimeException`. A Scala Int can’t be null, so Spark refuses to invent a value. `as[SafeLine]` works: the missing quantity becomes None, and `getOrElse(0)` gives a total of 3. The rule: every column that can be null should be an Option in your case class.

### What an encoder does

{{diagram 10-047}}

An encoder converts between a JVM object and Spark’s internal format. In memory, a `Sale` object has object headers, pointers to separate string objects, and so on. The encoder for Sale turns it into a Tungsten binary row: a compact block of bytes with each field at a known position and a known type. This is how DataFrames and Datasets store data, which is why the cached DataFrame in the Storage tab was much smaller than a cached RDD of objects.

Spark’s generated code works on binary rows directly: it can filter, join and aggregate without ever creating a Sale. But a typed lambda, like `s => s.quantity > 0`, needs a real Sale object to call. So for every row, Spark must deserialize, run your function, and often serialize the result again. And a Kryo encoder stores the whole object as one opaque binary value. It works for classes Spark can’t map to columns, but Spark can’t see any field inside: no column pruning, no filter pushdown. Prefer case classes.

## Typed vs. untyped APIs

### The compiler finds the typo

```scala
val sold = sales.filter(s => s.quantiti > 0)        // typo: quantiti
```

This is the same typo as before, but now in a typed Dataset. You don’t have to run anything. The compiler refuses at once: value `quantiti` is not a member of `apis.Sale`, and even asks: did you mean quantity? With a DataFrame, the same mistake waited until run time. In a large codebase, this is why many Scala teams like typed Datasets. But the compiler checks only the Scala fields. In `ds.select("quantiti")` or `$"quantiti"`, the name is text, and Spark finds the mistake only at run time, as with a DataFrame.

| Untyped: DataFrame, columns, SQL | Typed: Dataset with lambdas |
|---|---|
| a wrong name is found at run time | a wrong name is found by the compiler |
| Spark sees inside every expression | the function is a closed box for Spark |
| unused columns are never read | every column is read |
| no objects are made | an object is made for every row |

{{ask 10-050}}
