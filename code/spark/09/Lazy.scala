import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object Lazy {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("Lazy").getOrCreate()
    import spark.implicits._

    val looked = spark.sparkContext.longAccumulator("rows that were looked at")
    val numbers = spark.sparkContext.parallelize(1 to 12, 4)

    val even = numbers.map { n => looked.add(1); n * 10 }.filter(_ % 20 == 0)
    println(s"After map and filter: ${looked.value} rows were looked at")

    println(s"count gives ${even.count()}")
    println(s"After the first action: ${looked.value}")

    println(s"sum gives ${even.sum()}")
    println(s"After the second action: ${looked.value}, because nothing was kept")

    even.cache()
    even.count()
    even.count()
    println(s"With cache, two more actions: ${looked.value}")

    spark.stop()
  }
}
