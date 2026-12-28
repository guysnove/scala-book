package fw

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite

/** The framework must account for every row, also after a crash and with a bad lookup table. */
class RecoverySpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[2]").appName("recovery").config("spark.sql.shuffle.partitions", "1")
    .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
    .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
    .config("spark.sql.warehouse.dir", java.nio.file.Files.createTempDirectory("recovery").toString).getOrCreate()
  val env = Env.load("conf/env/test.json")
  val dir = java.nio.file.Files.createTempDirectory("landing")
  val payments = Dataset("payments", Nil, Source("csv", Map("path" -> dir.toString)), Nil, Nil, Nil, Target("silver.payments", "append", Nil, None), "")
  def ctx(run: String, d: Dataset) = RunContext(run, env, PipelineSpec("small", "test", Seq(d)))

  test("an append that stopped before its progress was recorded is not doubled by the next run") {
    java.nio.file.Files.writeString(dir.resolve("day1.csv"), "id,amount\nA,10\nB,20\n")
    val c = ctx("run-1", payments); val table = env.table("silver.payments")
    assert(Lifecycle.run(spark, c).head.status == "SUCCEEDED")
    spark.sql(s"DELETE FROM ${Audit.ops(c, "fw_files")}")                     // as if run-1 was killed after the append
    assert(Lifecycle.run(spark, ctx("run-2", payments)).head.status == "SUCCEEDED")
    assert(spark.table(table).count() == 2)
    java.nio.file.Files.writeString(dir.resolve("day2.csv"), "id,amount\nC,30\n")
    assert(Lifecycle.run(spark, ctx("run-3", payments)).head.status == "SUCCEEDED")
    assert(spark.table(table).count() == 3)                                   // a new file is added to the others
  }
  test("a lookup table with a repeated key stops the run instead of multiplying rows") {
    import spark.implicits._
    Seq(("A", "Ben"), ("A", "Amara")).toDF("id", "owner").write.format("delta").saveAsTable(env.table("silver.owners"))
    val withLookup = payments.copy(name = "owned", transforms = Seq(Step("lookup", Map("table" -> "silver.owners", "on" -> "id", "select" -> "owner", "flag" -> "known"))),
      target = Target("silver.owned", "append", Nil, None))
    val m = Lifecycle.run(spark, ctx("run-4", withLookup)).head
    assert(m.status == "FAILED" && m.note.contains("appear more than once"))
  }
  test("append is only allowed for a source that remembers its progress") {
    val bad = payments.copy(source = Source("sql", Map("query" -> "SELECT 1")))
    assert(Validate(PipelineSpec("small", "test", Seq(bad)), env).exists(_.contains("mode append needs")))
  }
}
