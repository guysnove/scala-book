package etl.steps

import etl._
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Silver: typed, cleaned, one row per transaction. The transformation is the source-to-target mapping file:
  * one row per target column, with its type and a SQL expression over the bronze columns. */
class SilverDispensing extends Step {
  def run(spark: SparkSession, ctx: StepContext): StepResult = {
    val mapping = SilverDispensing.mapping(spark, ctx.param("mapping"))
    val bronze = spark.table("bronze.dispensing").filter(col("_batch_date") === ctx.batchDate)
    val typed = SilverDispensing.apply(bronze, mapping)
      .dropDuplicates()                                                                     // exact re-sends only: equal in every column
      .withColumn("_row_hash", sha2(concat_ws("|", mapping.map(m => col(m._1).cast("string")): _*), 256))
    val conflicts = typed.count() - typed.select(ctx.param("key")).distinct().count()
    if (conflicts > 0) throw new IllegalStateException(s"$conflicts transactions arrived twice with different content: ask the source which is right")
    val out = Audit.add(typed, ctx, "bronze.dispensing")
    // which event dates does this batch change? (new rows, or rows whose content changed): gold recomputes those dates
    val changed = if (spark.catalog.tableExists(ctx.conf.target))
      out.join(spark.table(ctx.conf.target).select("txn_id", "_row_hash"), Seq("txn_id", "_row_hash"), "left_anti") else out
    // where the changed rows will be, and where they are now: a corrected date takes revenue away from its old day
    val now = if (spark.catalog.tableExists(ctx.conf.target)) spark.table(ctx.conf.target).join(changed.select("txn_id"), Seq("txn_id")).select("event_date") else changed.select("event_date").limit(0)
    val dates = changed.select("event_date").union(now).filter(col("event_date").isNotNull).select(col("event_date").cast("string")).distinct().collect().map(_.getString(0)).sorted.toSeq
    Pending.add(spark, ctx, dates)                                                          // first write down what gold must do, then merge
    val (ins, upd) = Writers.merge(out, ctx.conf.target, ctx.param("key"))
    StepResult(bronze.count(), ins + upd, Pending.open(spark, ctx), s"inserted $ins, updated $upd")
  }
}

object SilverDispensing {
  /** (target column, type, expression) from the mapping CSV. */
  def mapping(spark: SparkSession, path: String): Seq[(String, String, String)] =
    spark.read.option("header", "true").option("quote", "\"").option("escape", "\"").csv(path).collect()
      .map(r => (r.getAs[String]("target_column"), r.getAs[String]("type"), r.getAs[String]("expression"))).toSeq

  def apply(df: DataFrame, mapping: Seq[(String, String, String)]): DataFrame =
    df.selectExpr(mapping.map { case (c, t, e) => s"CAST(($e) AS $t) AS $c" } :+ "_source AS _bronze_file": _*)
}
