package etl

import org.apache.spark.sql.SparkSession
import org.scalatest.funsuite.AnyFunSuite

/** A correction moves a sale to another day, and the program stops right after silver is changed. */
class RecoverySpec extends AnyFunSuite {
  lazy val spark = SparkSession.builder().master("local[2]").appName("recovery").config("spark.sql.shuffle.partitions", "1")
    .config("spark.sql.extensions", "io.delta.sql.DeltaSparkSessionExtension")
    .config("spark.sql.catalog.spark_catalog", "org.apache.spark.sql.delta.catalog.DeltaCatalog")
    .config("spark.sql.warehouse.dir", java.nio.file.Files.createTempDirectory("recovery").toString).getOrCreate()
  val dir = java.nio.file.Files.createTempDirectory("landing")
  lazy val conf = Config.load().copy(landing = dir.toString)

  def write(path: String, text: String): Unit = { val p = dir.resolve(path); java.nio.file.Files.createDirectories(p.getParent); java.nio.file.Files.writeString(p, text) }
  def day(sold: String): Unit = write("dispensing/dispensing_2026-11-04.csv",
    s"TXN_ID,STORE,ITEM,QTY,PRICE,DISPENSED,PAYER,STATUS\nT0000001,s01,P001,1,10.00,$sold/11/2026 09:00,N,ok\n")
  def revenue() = spark.sql("SELECT event_date, CAST(revenue AS DECIMAL(10,2)) FROM gold.daily_store_sales").collect().map(r => r.getString(0) -> r.getDecimal(1).toString).toMap

  test("gold follows a corrected date, even when the run stops between silver and its record") {
    Seq("bronze", "silver", "gold", "ops").foreach(db => spark.sql(s"CREATE DATABASE $db"))
    write("reference/stores.json", """{"store_id":"S01","name":"Pharmacy 01","region":"North","opened":"2020-01-01"}""")
    write("reference/products.csv", "product_id,name,category,list_price\nP001,Product 001,Vitamin,10.00\n")
    day("04"); assert(Pipeline.run(spark, conf, Seq("2026-11-04"), force = false))
    assert(revenue() == Map("2026-11-04" -> "10.00"))

    day("03")                                                    // the source corrects the date: 3 November, not 4
    def ctx(step: String) = StepContext("run-killed", "2026-11-04", conf.step(step), conf)
    new steps.BronzeDispensing().run(spark, ctx("bronze_dispensing"))
    new steps.SilverDispensing().run(spark, ctx("silver_dispensing"))   // silver is merged; then the program is killed: no record in ops.step_runs

    assert(Pipeline.run(spark, conf, Seq("2026-11-04"), force = true))
    assert(revenue() == Map("2026-11-03" -> "10.00"))            // moved: nothing is left on 4 November
  }
}
