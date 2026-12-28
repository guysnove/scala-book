package io

import org.apache.spark.sql.{Column, DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The practical project: one ingestion application for several formats.
  * Each source: read with a known schema -> add lineage columns -> validate -> good rows to the lake, bad rows to quarantine. */
case class Source(name: String, format: String, path: String, schema: String = "", options: Map[String, String] = Map.empty,
                  rules: Seq[(String, Column)] = Seq.empty, parse: DataFrame => DataFrame = identity)

object Ingest {
  val Corrupt = "_corrupt_record"
  val sources = Seq(
    Source("orders", "csv", "sources/orders",
      schema  = ReadCsv.Schema + s", $Corrupt STRING",
      options = Map("header" -> "true", "nullValue" -> "NA", "mode" -> "PERMISSIVE"),
      rules   = Seq("unreadable line" -> col(Corrupt).isNull, "missing quantity" -> col("quantity").isNotNull,
                    "quantity must be > 0" -> (col("quantity") > 0), "missing date" -> col("order_date").isNotNull)),
    Source("customers", "json", "sources/customers",
      schema  = s"customer_id STRING, name STRING, email STRING, address STRUCT<city: STRING, postcode: STRING>, tags ARRAY<STRING>, since DATE, $Corrupt STRING",
      rules   = Seq("unreadable line" -> col(Corrupt).isNull, "missing customer_id" -> col("customer_id").isNotNull)),
    Source("products", "jdbc", "products",
      options = Map("url" -> Common.H2, "dbtable" -> "products", "user" -> "sa", "password" -> ""),
      rules   = Seq("price must be > 0" -> (col("LIST_PRICE") > 0))),
    Source("events", "text", "sources/events",
      parse   = df => {
        val p = """^(\S+ \S+) (\w+)\s+(\w+) user=(\w+) ms=(\d+)$"""
        df.select(col("value").as("raw"), try_to_timestamp(regexp_extract(col("value"), p, 1)).as("ts"), regexp_extract(col("value"), p, 2).as("level"),
                  regexp_extract(col("value"), p, 4).as("user"), regexp_extract(col("value"), p, 5).try_cast("int").as("ms"))   // no match gives "": null, not a crash
      },
      rules   = Seq("line did not match the pattern" -> (col("ts").isNotNull && col("ms").isNotNull)))
  )

  def read(spark: SparkSession, s: Source): DataFrame = {
    val r = spark.read.options(s.options)
    val df = s.format match {
      case "jdbc"  => r.format("jdbc").load()
      case "text"  => r.text(s.path)
      case fmt     => (if (s.schema.nonEmpty) r.schema(s.schema) else r).format(fmt).load(s.path)
    }
    s.parse(df)
  }

  def main(args: Array[String]): Unit = {
    val spark = Common.session("ingest")
    val runDate = args.headOption.getOrElse("2026-11-28")
    println(f"${"source"}%-10s ${"format"}%-6s ${"read"}%6s ${"good"}%6s ${"bad"}%5s  lake files")
    for (s <- sources) {
      val raw = read(spark, s)
        .withColumn("_source", lit(s"${s.format}:${s.path}"))
        .withColumn("_ingest_date", lit(runDate).cast("date"))
        .cache()                                                          // read once, used for good, bad and counts
      // the first rule that fails gives the reason; null = all rules passed
      val reason = s.rules.foldRight(lit(null).cast("string")) { case ((msg, ok), rest) => when(not(coalesce(ok, lit(false))), lit(msg)).otherwise(rest) }
      val checked = raw.withColumn("_reason", reason)
      val good = checked.filter(col("_reason").isNull).drop("_reason", Corrupt)
      val bad  = checked.filter(col("_reason").isNotNull)
        .withColumnRenamed(Corrupt, "_raw_line")                         // a JSON reader would treat "_corrupt_record" specially
      // Overwrite exactly this day's folder, also when there is nothing to write: a corrected file must empty the old quarantine.
      good.drop("_ingest_date").coalesce(1).write.mode("overwrite").parquet(s"lake/${s.name}/_ingest_date=$runDate")
      bad.drop("_ingest_date").coalesce(1).write.mode("overwrite").json(s"quarantine/${s.name}/_ingest_date=$runDate")
      println(f"${s.name}%-10s ${s.format}%-6s ${raw.count()}%6d ${good.count()}%6d ${bad.count()}%5d  ${Common.count(s"lake/${s.name}")}")
      raw.unpersist()
    }
    println("\nquarantined orders:")
    spark.read.schema("order_id STRING, _reason STRING, _raw_line STRING").json(s"quarantine/orders/_ingest_date=$runDate").show(truncate = false)
    println("lake/orders, read back:")
    spark.read.parquet("lake/orders").groupBy("_ingest_date").count().show()
    spark.stop()
  }
}
