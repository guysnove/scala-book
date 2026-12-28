import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._
import org.apache.spark.sql.expressions.Window

object NullKey {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("NullKey").getOrCreate()
    import spark.implicits._

    val claims = Seq(("C1", 100), (null, 250), ("C2", 80)).toDF("claim_id", "amount")

    // First way: count the rows of each key, and join the counts back.
    val counts = claims.groupBy("claim_id").count()
    println("With a join:")
    claims.join(counts, "claim_id").show()

    // Second way: a window writes the count on every row.
    val sameKey = Window.partitionBy("claim_id")
    println("With a window:")
    claims.withColumn("count", count(lit(1)).over(sameKey)).show()

    spark.stop()
  }
}
