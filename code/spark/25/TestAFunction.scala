import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.apache.spark.sql.DataFrame
import org.apache.spark.sql.expressions.Window

object Claims {
  def latest(claims: DataFrame): DataFrame = {
    val w = Window.partitionBy("claim").orderBy(col("version").desc, col("updated").desc)
    claims.withColumn("n", row_number().over(w)).filter(col("n") === 1).drop("n")
  }
}

object TestAFunction {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("TestAFunction").getOrCreate()
    import spark.implicits._

    def check(name: String, found: Any, expected: Any): Unit =
      println((if (found == expected) "ok      " else "FAILED  ") + name + (if (found == expected) "" else s": found $found, expected $expected"))

    val raw = Seq(("C1", 1, "SUBMITTED", "08:00"), ("C1", 2, "PAID", "09:00"), ("C2", 1, "SUBMITTED", "08:00"), ("C2", 1, "APPROVED", "09:00"))
      .toDF("claim", "version", "status", "updated")
    val result = Claims.latest(raw).orderBy("claim").select("claim", "status").as[(String, String)].collect().toList

    check("one row for each claim", result.length, 2)
    check("the highest version wins", result.head, ("C1", "PAID"))
    check("same version: the later update wins", result.last, ("C2", "APPROVED"))
    check("doing it twice changes nothing", Claims.latest(Claims.latest(raw)).count(), 2L)

    spark.stop()
  }
}
