import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object BadLines {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("BadLines").getOrCreate()
    import spark.implicits._

    val lines = Seq(
      "O1,2026-11-01,2,9.99",
      "O2,2026-11-01,abc,4.50",
      "O3,2026-11-32,1,7.00",
      "O4,2026-11-02,3",
      "O5,2026-11-02,NA,3.20"
    ).toDS()
    val schema = "id STRING, day DATE, quantity INT, price DECIMAL(8,2)"

    println("PERMISSIVE keeps every line, and the raw text of the bad ones:")
    spark.read.schema(schema + ", _corrupt_record STRING").option("nullValue", "NA")
      .csv(lines).show(truncate = false)

    println("DROPMALFORMED says nothing about what it dropped:")
    spark.read.schema(schema).option("nullValue", "NA").option("mode", "DROPMALFORMED")
      .csv(lines).show()

    spark.stop()
  }
}
