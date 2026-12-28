package dq

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite

/** Unit tests for the framework itself: tiny hand-made inputs, known answers. They run in CI on every change. */
class ValidatorSpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[1]").appName("test").config("spark.sql.shuffle.partitions", "1").getOrCreate()
  val contract = Contract.load("contracts/claims.v1.json")

  test("thresholds: below fail -> FAIL, between -> WARN, above warn -> PASS") {
    val c = contract.checks.find(_.name == "member_id_complete").get
    assert(Validator.status(c, 0.98) == "FAIL"); assert(Validator.status(c, 0.995) == "WARN"); assert(Validator.status(c, 1.0) == "PASS")
  }
  test("schema check finds a renamed field") {
    import spark.implicits._
    val df = Seq(("CL0000001", "M00001")).toDF("claim_id", "patient_id")
    val p = Validator.schemaProblems(df, contract)
    assert(p.contains("missing required field 'member_id'")); assert(p.contains("unexpected field 'patient_id'"))
  }
  test("compatibility: a new optional field is fine, a renamed field is breaking") {
    assert(Contract.compatibility(contract, Contract.load("contracts/claims.v1.1.json"))._1)
    assert(!Contract.compatibility(contract, Contract.load("contracts/claims.v2.json"))._1)
  }

  // a tiny contract: the key and the amount are required, the note is optional
  private def field(name: String, dataType: String, required: Boolean) = Field(name, dataType, required, None, Nil, None, None)
  private val small = Contract("small", "1.0.0", "test", Seq("claim_id"),
    Seq(field("claim_id", "string", true), field("amount", "decimal(10,2)", true), field("note", "string", false)), Nil, Nil)

  test("rows without a key reach quarantine: no row disappears") {
    import spark.implicits._
    val df = Seq(("C1", "10", "a"), (null, "20", "b"), (null, "30", "c"), ("C2", "40", "d"), ("C2", "41", "d")).toDF("claim_id", "amount", "note")
    val o = Validator.validate(spark, df, small, "2026-11-01")
    assert(o.valid.select("claim_id").as[String].collect().toSeq == Seq("C1"))
    val errors = o.invalid.select("errors").as[Seq[String]].collect().toSeq.map(_.mkString(",")).sorted
    assert(errors == Seq("claim_id_required", "claim_id_required", "conflicting_duplicate", "conflicting_duplicate"))
    assert(o.input == o.valid.count() + o.invalid.count() + o.duplicatesRemoved)
  }
  test("old and new files both work: an optional field may be missing, a new field is only reported") {
    import spark.implicits._
    val older = Seq(("C1", "10")).toDF("claim_id", "amount")
    val newer = Seq(("C1", "10", "a", "x")).toDF("claim_id", "amount", "note", "claim_type")
    for (df <- Seq(older, newer)) {
      assert(!Validator.breaking(Validator.schemaProblems(df, small)))
      assert(Validator.validate(spark, df, small, "2026-11-01").valid.count() == 1)
    }
  }
}
