package claims

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.scalatest.funsuite.AnyFunSuite
import java.sql.Timestamp

/** Reusable transformations are easy to test: tiny DataFrames in, expected rows out. */
class TransformsSpec extends AnyFunSuite {
  lazy val spark: SparkSession = { val s = SparkSession.builder().master("local[1]").appName("test").getOrCreate(); s.sparkContext.setLogLevel("ERROR"); s }
  import Transforms._

  test("money parses currency text and never throws") {
    import spark.implicits._
    val out = Seq("$1,234.50", "$-17.00", "n/a").toDF("billed").select(money("billed")).as[BigDecimal].collect().toSeq
    assert(out == Seq(BigDecimal("1234.50"), BigDecimal("-17.00"), null))
  }

  test("withValidation gives the first failing rule") {
    import spark.implicits._
    val df = Seq(("C1", null, Some(10.0), "2026-01-01"), ("C2", "M1", Some(-5.0), "2026-01-01"), ("C3", "M1", Some(5.0), "2026-01-01"))
      .toDF("claim_id", "member_id", "amount", "d").withColumn("service_date", $"d".cast("date"))
    val reasons = withValidation(df).orderBy("claim_id").select("invalid_reason").as[String].collect().toSeq
    assert(reasons == Seq("missing member", "bad amount", null))
  }

  test("latestValid keeps the newest valid version of each claim") {
    import spark.implicits._
    val t = (s: String) => Timestamp.valueOf(s"2026-01-0$s 00:00:00")
    val df = Seq(("C1", 1, t("1"), null), ("C1", 2, t("2"), null), ("C1", 3, t("3"), "bad amount"), ("C2", 1, t("1"), null))
      .toDF("claim_id", "version", "updated_at", "invalid_reason")
    val kept = latestValid(df).orderBy("claim_id").select("claim_id", "version").as[(String, Int)].collect().toSeq
    assert(kept == Seq(("C1", 2), ("C2", 1)))
  }

  // the same claim and version, sent twice: first a wrong amount, an hour later the correct one
  private def current(rows: Seq[(String, Int, String, Int)]) = {
    import spark.implicits._
    val df = rows.toDF("claim_id", "version", "t", "amount").coalesce(1)
      .select($"claim_id", $"version", $"t".cast("timestamp").as("updated_at"), $"amount", lit("M1").as("member_id"), current_date().as("service_date"), lit("A").as("source"))
    latestValid(flagConflicts(withValidation(dropExactCopies(df)))).select("amount").as[Int].collect().toSeq
  }

  test("a valid correction wins, whatever the order of the rows") {
    val rows = Seq(("C1", 2, "2026-01-01 09:00:00", -1), ("C1", 2, "2026-01-01 10:00:00", 105))
    assert(current(rows) == Seq(105))
    assert(current(rows.reverse) == Seq(105))
  }

  test("different amounts at the same moment are a conflict: no row is chosen") {
    val rows = Seq(("C1", 2, "2026-01-01 09:00:00", 100), ("C1", 2, "2026-01-01 09:00:00", 105))
    assert(current(rows).isEmpty)
  }
}
