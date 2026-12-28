package ingest

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.scalatest.funsuite.AnyFunSuite

/** Stop the program after each write, start it again, and compare with a run that was never stopped. */
class RecoverySpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[2]").appName("recovery").config("spark.sql.shuffle.partitions", "1")
    .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
    .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
    .config("spark.sql.warehouse.dir", java.nio.file.Files.createTempDirectory("recovery").toString).getOrCreate()

  /** Three good rows and one bad row, from one file, with a watermark. */
  case class Tiny(name: String) extends IngestSource {
    def extract(s: SparkSession, runId: String, watermark: Option[String]): Extract = {
      import s.implicits._
      val todo = !Framework.ingestedFiles(s, name)("day1.csv") && watermark.isEmpty
      val rows = Seq(1, 2, 3).toDF("id").filter(lit(todo)); val bad = Seq(("not a number", "x", "day1.csv")).toDF("reason", "raw", "source_file").filter(lit(todo))
      Extract(rows, bad, if (todo) 4 else 0, if (todo) Seq("day1.csv") else Nil, if (todo) Some("2026-11-01") else watermark)
    }
  }
  def state(src: String) = (spark.table(s"bronze.$src").select("id").collect().map(_.getInt(0)).sorted.toSeq,
    spark.table("ops.quarantine").filter(col("source") === src).count(), Framework.ingestedFiles(spark, src), Framework.watermark(spark, src))

  test("a run that is killed after any write leaves the same tables as a clean run") {
    Framework.setup(spark)
    Framework.run(spark, Tiny("clean"), "run-clean")
    val expected = (Seq(1, 2, 3), 1L, Set("day1.csv"), Some("2026-11-01"))
    assert(state("clean") == expected)
    for (point <- Seq("bronze", "quarantine", "files", "watermark")) {
      val src = Tiny(s"after_$point")
      intercept[InterruptedException](Framework.run(spark, src, s"run-$point", p => if (p == point) throw new InterruptedException("killed")))
      Framework.recover(spark)
      Framework.run(spark, src, s"run-$point-again")
      assert(state(src.name) == expected, s"killed after $point")
    }
    assert(spark.table("ops.attempts").isEmpty)
  }
}
