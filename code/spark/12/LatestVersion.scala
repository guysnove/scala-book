import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.apache.spark.sql.expressions.Window

object LatestVersion {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("LatestVersion").getOrCreate()
    import spark.implicits._

    val claims = Seq(
      ("C5", 1, 413.45, "SUBMITTED"), ("C5", 2, 415.95, "ADJUDICATED"), ("C5", 3, 418.45, "VOID"),
      ("C1", 1, 96.69, "SUBMITTED"), ("C1", 2, 99.19, "ADJUDICATED")
    ).toDF("claim", "version", "amount", "status")

    val oldest = Window.partitionBy("claim").orderBy("version")
    val newest = Window.partitionBy("claim").orderBy($"version".desc)

    claims.withColumn("before", lag("amount", 1).over(oldest))
      .withColumn("change", round($"amount" - $"before", 2)).show()

    println("The latest version of each claim:")
    claims.withColumn("n", row_number().over(newest)).filter($"n" === 1).drop("n").show()

    spark.stop()
  }
}
