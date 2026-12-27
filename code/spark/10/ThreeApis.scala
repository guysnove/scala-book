import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

case class Sale(id: String, store: String, quantity: Int, price: Double)

object ThreeApis {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("ThreeApis").getOrCreate()
    import spark.implicits._

    val sales = Seq(Sale("S1", "ST01", 3, 2.5), Sale("S2", "ST02", -1, 9.0), Sale("S3", "ST01", 2, 4.0), Sale("S4", "ST02", 5, 1.5))

    // 1. RDD: Scala functions. BigDecimal adds money exactly.
    val rdd = spark.sparkContext.parallelize(sales)
      .filter(_.quantity > 0).map(s => (s.store, BigDecimal(s.price) * s.quantity)).reduceByKey(_ + _)
    println("RDD:       " + rdd.collect().sorted.mkString(" "))

    // 2. DataFrame: column expressions
    val df = sales.toDF().filter($"quantity" > 0).groupBy("store").agg(sum($"quantity" * $"price").as("revenue"))
    println("DataFrame: " + df.orderBy("store").collect().mkString(" "))

    // 3. Dataset: your own type, checked by the compiler
    val ds = sales.toDS().filter(s => s.quantity > 0).groupByKey(s => s.store)
      .mapValues(s => s.quantity * s.price).reduceGroups((a, b) => a + b)
    println("Dataset:   " + ds.collect().sorted.mkString(" "))

    spark.stop()
  }
}
