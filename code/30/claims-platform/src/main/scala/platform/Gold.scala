package platform

import cloud.{Args, Log, Replace}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** The business tables (gold), recomputed from silver after every load:
  *   gold.member_month        claims and paid per member per month           (Chapter 25; written by the pipeline)
  *   gold.paid_by_plan_month  claims and paid per plan per month: each claim priced by the plan VALID ON ITS SERVICE DATE
  *   gold.ops_daily           per load day: files, rows, quarantine rate, late arrivals, arrival lag */
object Gold {
  val LateDays = 60   // a claim whose care was more than 60 days before it arrived is "late-arriving"

  /** Point-in-time join: equality on member_id (so Spark can use a hash join), the date range as a filter. */
  def paidByPlanMonth(claims: DataFrame, plans: DataFrame): DataFrame =
    claims.join(broadcast(plans), claims("member_id") === plans("member_id") &&
        claims("service_date").between(plans("valid_from"), plans("valid_to")), "left")
      .groupBy(date_format(claims("service_date"), "yyyy-MM").as("month"), coalesce(plans("plan"), lit("NO PLAN ON FILE")).as("plan"))
      .agg(count("*").as("claims"), sum(when(claims("status") === "PAID", claims("amount"))).as("paid"))

  def opsDaily(bronze: DataFrame, quarantine: DataFrame, fileLog: DataFrame): DataFrame = {
    val parsed = bronze.select(col("load_day"), expr("try_to_date(trim(service_date), 'yyyy-MM-dd')").as("sd"))
      .withColumn("lag", datediff(col("load_day"), col("sd")))
    val rows = parsed.groupBy("load_day").agg(count("*").as("rows_read"), sum(when(col("lag") > LateDays, 1).otherwise(0)).as("late_arriving"),
      percentile_approx(col("lag"), lit(0.5), lit(1000)).as("median_lag_days"))
    val q = quarantine.groupBy("load_day").agg(count("*").as("quarantined"))
    val latest = fileLog.withColumn("_n", row_number().over(org.apache.spark.sql.expressions.Window.partitionBy("file_name").orderBy(col("logged_at").desc))).filter(col("_n") === 1)
    val f = latest.groupBy(col("day").cast("date").as("load_day")).agg(sum(when(col("status") === "LOADED", 1).otherwise(0)).as("files_loaded"),
      sum(when(col("status") === "DUPLICATE", 1).otherwise(0)).as("duplicates"), sum(when(col("status") === "REJECTED", 1).otherwise(0)).as("rejected"))
    rows.join(q, Seq("load_day"), "left").join(f, Seq("load_day"), "left").na.fill(0, Seq("quarantined", "files_loaded", "duplicates", "rejected"))
      .withColumn("quarantine_pct", round(col("quarantined") * 100.0 / col("rows_read"), 2)).orderBy("load_day")
  }

  /** Two plans on one day would count a claim twice. So every claim must come out of the join exactly once. */
  def requireOnce(claims: DataFrame, byPlan: DataFrame): Unit = {
    val (in, out) = (claims.count(), byPlan.agg(coalesce(sum("claims"), lit(0L))).first().getLong(0))
    require(in == out, s"$in claims went into the plan join and $out came out: the plan periods of a member overlap")
  }

  def run(spark: SparkSession, cat: String): Unit = {
    spark.sparkContext.setJobDescription("gold_plan")
    val claims = spark.table(s"$cat.silver.claims"); val byPlan = paidByPlanMonth(claims, spark.table(s"$cat.silver.member_plans"))
    requireOnce(claims, byPlan)
    Replace(byPlan, s"$cat.gold.paid_by_plan_month")
    spark.sparkContext.setJobDescription("gold_ops")
    Replace(opsDaily(spark.table(s"$cat.bronze.claims_raw"), spark.table(s"$cat.silver.claims_quarantine"), spark.table(s"$cat.ops.file_log")), s"$cat.gold.ops_daily")
    Log("event" -> "gold", "paid_by_plan_month" -> spark.table(s"$cat.gold.paid_by_plan_month").count(), "ops_daily" -> spark.table(s"$cat.gold.ops_daily").count())
  }

  def main(argv: Array[String]): Unit = { val a = Args.parse(argv); run(SparkSession.builder().getOrCreate(), a("catalog")) }
}

/** A full reprocessing request: rebuild silver and gold from bronze, every day in order, NEXT TO the published tables, and
  * compare every row. The published tables change only at the end, and only if somebody asked for changes:
  *   (default)          a rebuild that must give the same rows. Any difference fails the run; the published tables stay as they are
  *   --accept=changes   a business rule changed on purpose: after a person has looked at the differences, publish the rebuild
  * It uses the existing plan history (silver.member_plans); it does not rebuild that table. */
object Reprocess {
  val Suffix = "_rebuild"
  val tables = Seq("silver.claims", "silver.claims_history", "silver.claims_quarantine", "gold.member_month")

  /** How many rows are only in `before`, and how many only in `after`. Equal counts and equal sums can hide a swapped amount;
    * comparing whole rows, in both directions, cannot. */
  def differences(before: DataFrame, after: DataFrame): (Long, Long) = {
    val cols = before.columns.toSeq.map(col)
    (before.select(cols: _*).exceptAll(after.select(cols: _*)).count(), after.select(cols: _*).exceptAll(before.select(cols: _*)).count())
  }

  def run(spark: SparkSession, cat: String, runId: String, accept: Boolean): Unit = {
    val days = spark.table(s"$cat.bronze.claims_raw").select(col("load_day").cast("string")).distinct().collect().map(_.getString(0)).sorted
    Log("run" -> runId, "event" -> "reprocess_start", "days" -> days.mkString(","))
    tables.foreach { t =>                                       // empty working tables with the same columns; only *_rebuild is ever dropped
      spark.sql(s"DROP TABLE IF EXISTS $cat.$t$Suffix")
      spark.table(s"$cat.$t").limit(0).write.format("delta").saveAsTable(s"$cat.$t$Suffix")
    }
    val t0 = System.currentTimeMillis()
    days.foreach(d => cloud.CloudPipeline.run(spark, cat, "", d, d, s"$runId-$d", ingested = true, suffix = Suffix))
    val rebuiltClaims = spark.table(s"$cat.silver.claims$Suffix"); val byPlan = Gold.paidByPlanMonth(rebuiltClaims, spark.table(s"$cat.silver.member_plans"))
    Gold.requireOnce(rebuiltClaims, byPlan)

    val compared = tables.map(t => t -> differences(spark.table(s"$cat.$t"), spark.table(s"$cat.$t$Suffix"))) :+
      ("gold.paid_by_plan_month" -> differences(spark.table(s"$cat.gold.paid_by_plan_month"), byPlan))
    compared.foreach { case (t, (old, neu)) => Log("run" -> runId, "event" -> "reprocess_check", "table" -> t, "rows_only_before" -> old, "rows_only_after" -> neu, "same" -> (old + neu == 0)) }
    Log("run" -> runId, "event" -> "reprocess_done", "days" -> days.length, "ms" -> (System.currentTimeMillis() - t0))
    val changed = compared.filter { case (_, (old, neu)) => old + neu > 0 }
    if (changed.nonEmpty && !accept)
      throw new IllegalStateException("the rebuild is different; the published tables are unchanged. Look at the _rebuild tables: " +
        changed.map { case (t, (old, neu)) => s"$t ($old rows only before, $neu only after)" }.mkString("; "))
    if (changed.nonEmpty) { tables.foreach(t => Replace(spark.table(s"$cat.$t$Suffix"), s"$cat.$t")); Gold.run(spark, cat); Log("run" -> runId, "event" -> "reprocess_published") }
  }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv)
    run(SparkSession.builder().getOrCreate(), a("catalog"), a.get("run_id").getOrElse("local"), a.get("accept").contains("changes"))
  }
}
