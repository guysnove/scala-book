import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object FirstSpark {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("FirstSpark").getOrCreate()
    import spark.implicits._

    val sales = Seq(
      ("S1", "FOOD", 20.0), ("S2", "RENT", 900.0), ("S3", "FOOD", 12.5),
      ("S4", "TRAVEL", 60.0), ("S5", "FOOD", 7.5), ("S6", "TRAVEL", 35.0)
    ).toDF("id", "category", "amount")

    println(s"Spark ${spark.version} runs with ${sales.rdd.getNumPartitions} partitions")
    sales.show()

    // Every partition adds up its own rows first. Then a shuffle brings equal categories together.
    sales.groupBy("category")
      .agg(count("*").as("sales"), sum("amount").as("total"))
      .orderBy(desc("total"))
      .show()

    spark.stop()
  }
}
