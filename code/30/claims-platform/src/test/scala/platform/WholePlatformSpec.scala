package platform

import cloud.{CloudPipeline, Schemas, Slow, SparkTestSuite}
import java.nio.file.{Files, Paths}
import org.apache.spark.sql.functions._

/** The steps together, on real Delta tables in a temporary warehouse: what happens when something goes wrong half way? */
class WholePlatformSpec extends SparkTestSuite {
  import spark.implicits._
  private val cat = "spark_catalog"; private val header = Schemas.raw.fieldNames.mkString(",")
  private lazy val landing = { val d = tempDir("landing"); Seq("claims", "portal").foreach(s => Files.createDirectories(Paths.get(d, s))); d }
  private def csv(day: String, rows: String*) = Files.writeString(Paths.get(landing, "claims", s"claims_$day.csv"), (header +: rows).mkString("", "\n", "\n"))
  private def portal(day: String, text: String) = Files.writeString(Paths.get(landing, "portal", s"portal_$day.jsonl"), text)
  private def json(id: String, amount: String, version: String = "1") = s"""{"claim_id":"$id","version":"$version","member_id":"M1","service_date":"2026-10-02","amount":"$amount","status":"PAID","updated_at":"2026-11-06 11:00:00"}\n"""
  private def bronze(day: String) = spark.table("bronze.claims_raw").filter($"load_day" === day).select("claim_id").as[String].collect().sorted.toSeq
  private def silver() = spark.table("silver.claims").select($"claim_id", $"amount".cast("int")).as[(String, Int)].collect().sorted.toSeq
  private def load(day: String) = { Ingest.run(spark, cat, "file:" + landing, day, "run"); CloudPipeline.run(spark, cat, "", day, day, s"run-$day", ingested = true) }

  private lazy val setup: Unit = {
    Seq("bronze", "silver", "gold", "ops").foreach(s => spark.sql(s"CREATE SCHEMA IF NOT EXISTS $s"))
    val raw = Schemas.raw.add("source_file", "string").add("source_system", "string").add("file_sha256", "string").add("load_day", "date").add("loaded_at", "timestamp")
    def empty(s: org.apache.spark.sql.types.StructType, t: String) = spark.createDataFrame(spark.sparkContext.emptyRDD[org.apache.spark.sql.Row], s).write.format("delta").saveAsTable(t)
    empty(raw, "bronze.claims_raw"); empty(Schemas.silver.add("load_day", "date"), "silver.claims_history")
    spark.sql("CREATE TABLE ops.file_log (file_name STRING, path STRING, source STRING, system STRING, day STRING, size_bytes BIGINT, file_sha256 STRING, status STRING, reason STRING, rows BIGINT, run_id STRING, logged_at TIMESTAMP) USING DELTA")
    spark.sql("CREATE TABLE silver.member_plans (member_id STRING, plan STRING, valid_from DATE, valid_to DATE, is_current BOOLEAN) USING DELTA")
    spark.sql("INSERT INTO silver.member_plans VALUES ('M1', 'MEDICAID', DATE'2026-01-01', DATE'9999-12-31', true)")
  }

  test("a day is replaced as a whole or not at all: a missing or a broken file leaves bronze unchanged", Slow) {
    setup
    val day = "2026-11-06"
    csv(day, s"A,1,M1,2026-10-01,10.00,PAID,$day 10:00:00", s"B,1,M1,2026-10-01,20.00,PAID,$day 10:00:00"); portal(day, json("C", "30.00"))
    load(day); assert(bronze(day) == Seq("A", "B", "C"))

    portal(day, "this is not JSON\n")                                                  // re-run with a broken portal file
    assert(intercept[IllegalStateException](Ingest.run(spark, cat, "file:" + landing, day, "run-broken")).getMessage.contains("nothing loaded"))
    assert(bronze(day) == Seq("A", "B", "C"))
    assert(spark.table("ops.file_log").filter($"run_id" === "run-broken").select("status").as[String].collect().toSet == Set("WAITING", "REJECTED"))

    Files.delete(Paths.get(landing, "portal", s"portal_$day.jsonl"))                    // re-run without the portal file
    assert(intercept[IllegalStateException](Ingest.run(spark, cat, "file:" + landing, day, "run-missing")).getMessage.contains("would lose those rows"))
    assert(bronze(day) == Seq("A", "B", "C"))

    portal(day, json("C", "35.00", version = "2")); load(day)                           // a corrected file replaces the old one
    assert(bronze(day) == Seq("A", "B", "C"))
  }

  test("a rebuild compares every row: swapped amounts are found, and the published tables stay as they are", Slow) {
    setup
    val day = "2026-11-07"
    csv(day, s"D,1,M1,2026-10-01,10.00,PAID,$day 10:00:00", s"E,1,M1,2026-10-01,20.00,PAID,$day 10:00:00", s"F,1,,2026-10-01,20.00,PAID,$day 10:00:00")
    load(day); Gold.run(spark, cat)
    // the first test corrected claim C with a new file: the history still has the old version, bronze doesn't
    assert(intercept[IllegalStateException](Reprocess.run(spark, cat, "after-correction", accept = false)).getMessage.contains("silver.claims_history (1 rows only before, 0 only after)"))
    Reprocess.run(spark, cat, "correction-accepted", accept = true)
    Reprocess.run(spark, cat, "same", accept = false)                                   // nothing changed: passes
    val good = silver()
    spark.sql("UPDATE silver.claims SET amount = CASE claim_id WHEN 'D' THEN 20.00 ELSE 10.00 END WHERE claim_id IN ('D', 'E')")   // same count, same total
    val swapped = silver(); assert(swapped != good && swapped.map(_._2).sum == good.map(_._2).sum)
    assert(intercept[IllegalStateException](Reprocess.run(spark, cat, "different", accept = false)).getMessage.contains("silver.claims (2 rows only before, 2 only after)"))
    assert(silver() == swapped)                                                         // the failed rebuild changed nothing
    Reprocess.run(spark, cat, "accepted", accept = true); assert(silver() == good)      // a person looked, and said yes
  }

  test("the same claim, version and time with two amounts goes to quarantine: nobody can choose", Slow) {
    setup
    val day = "2026-11-08"
    csv(day, s"G,1,M1,2026-10-01,10.00,PAID,$day 10:00:00", s"G,1,M1,2026-10-01,11.00,PAID,$day 10:00:00", s"H,1,M1,2026-10-01,5.00,PAID,$day 10:00:00")
    val r = load(day); assert(r.read == 3 && r.valid == 1 && r.quarantined == 2); assert(!silver().map(_._1).contains("G"))
  }

  test("a file with only a header is rejected: it must not replace a full day with nothing", Slow) {
    setup
    val day = "2026-11-09"
    csv(day, s"I,1,M1,2026-10-01,10.00,PAID,$day 10:00:00", s"J,1,M1,2026-10-01,20.00,PAID,$day 10:00:00"); load(day)
    csv(day)                                                                            // the same name again, but no rows
    assert(intercept[IllegalStateException](Ingest.run(spark, cat, "file:" + landing, day, "run-empty")).getMessage.contains("a header, but no rows"))
    assert(bronze(day) == Seq("I", "J"))
  }

  test("two senders, the same claim, version and time: silver and its history always tell the same story", Slow) {
    setup
    def both(id: String) = Seq("silver.claims", "silver.claims_history").map(t => spark.table(t).filter($"claim_id" === id).select($"amount".cast("int"), $"source_file").as[(Int, String)].collect().toSeq)
    val day = "2026-11-10"; val at = "2026-11-06 11:00:00"                              // the time in json(...)
    csv(day, s"K,1,M1,2026-10-02,10.00,PAID,$at", s"L,1,M1,2026-10-02,30.00,PAID,$at", s"N,1,M1,2026-10-02,-5.00,PAID,$at")
    portal(day, json("K", "20.00") + json("L", "30.00") + json("N", "40.00"))
    val r = load(day); assert(r.valid == 3 && r.quarantined == 3)
    assert(both("K") == Seq(Nil, Nil))                                                  // different amounts: both rows wait for a person
    assert(both("L") == Seq.fill(2)(Seq((30, s"portal_$day.jsonl"))))                   // equal copies: one row, from the same file
    assert(both("N") == Seq.fill(2)(Seq((40, s"portal_$day.jsonl"))))                   // one copy was broken: the good one is loaded
    val next = "2026-11-11"; csv(next, s"L,1,M1,2026-10-02,99.00,PAID,$at"); load(next) // the other amount comes a day later
    assert(both("L") == Seq.fill(2)(Seq((30, s"portal_$day.jsonl"))))                   // the first one stays, in both tables
  }

  test("a changed plan closes the old period and opens a new one in one step; a change from the past stops", Slow) {
    setup
    def snap(plan: String, from: String) = Seq(("M1", plan, java.sql.Date.valueOf(from))).toDF("member_id", "plan", "effective_from")
    def periods() = spark.table("silver.member_plans").select($"plan", $"valid_to".cast("string"), $"is_current").as[(String, String, Boolean)].collect().toSet
    assert(Enrollment.applySnapshot(spark, "silver.member_plans", snap("COMMERCIAL", "2026-11-07")) == ((0L, 1L)))
    val expected = Set(("MEDICAID", "2026-11-06", false), ("COMMERCIAL", "9999-12-31", true)); assert(periods() == expected)
    intercept[IllegalArgumentException](Enrollment.applySnapshot(spark, "silver.member_plans", snap("MEDICAID", "2026-06-01")))
    assert(periods() == expected)
  }

  test("contract fields must be at the top level of the JSON record, not just somewhere in the text") {
    val f = Seq("claim_id", "amount")
    assert(FileTracker.hasFields("""{"claim_id":"C1","amount":"5"}""", f))
    assert(!FileTracker.hasFields("""{"note":"please send \\"claim_id\\" and \\"amount\\""}""", f) && !FileTracker.hasFields("""{"data":{"claim_id":"C1","amount":"5"}}""", f))
  }
}
