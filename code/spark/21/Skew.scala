import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object Skew {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("Skew").getOrCreate()
    import spark.implicits._

    spark.conf.set("spark.sql.adaptive.enabled", "false")
    spark.conf.set("spark.sql.shuffle.partitions", "4")

    // 100,000 claims. Every third one belongs to the provider P00001.
    val claims = spark.range(100000).select($"id",
      when($"id" % 3 === 0, "P00001").otherwise(format_string("P%05d", $"id" % 200 + 2)).as("provider"))

    def show(title: String, column: org.apache.spark.sql.Column*): Unit = {
      println(title)
      claims.withColumn("salt", ($"id" / 3).cast("int") % 8).repartition(4, column: _*)
        .groupBy(spark_partition_id().as("partition")).count().orderBy("partition").show()
    }
    show("By provider: all rows of P00001 are in one partition", $"provider")
    show("By provider and salt: P00001 is now 8 smaller keys", $"provider", $"salt")

    spark.stop()
  }
}
