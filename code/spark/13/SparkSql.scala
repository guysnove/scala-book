import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object SparkSql {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("SparkSql").getOrCreate()
    import spark.implicits._

    Seq(("O1", "C1", "WEB", 120.0), ("O2", "C2", "APP", 80.0), ("O3", "C1", "APP", 45.0), ("O4", "C3", "WEB", 210.0), ("O5", "C2", "WEB", 15.0))
      .toDF("order_id", "customer_id", "channel", "amount").createOrReplaceTempView("orders")

    spark.sql("""
      WITH totals AS (
        SELECT customer_id, SUM(amount) AS total, COUNT(*) AS orders
        FROM orders GROUP BY customer_id
      )
      SELECT *, RANK() OVER (ORDER BY total DESC) AS place FROM totals
    """).show()

    // QUALIFY filters on a window function. Not every database has it, but Spark does.
    spark.sql("""
      SELECT channel, order_id, amount FROM orders
      QUALIFY ROW_NUMBER() OVER (PARTITION BY channel ORDER BY amount DESC) = 1
    """).show()

    spark.stop()
  }
}
