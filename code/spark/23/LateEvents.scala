import org.apache.spark.sql.{SQLContext, SparkSession}
import org.apache.spark.sql.functions._
import org.apache.spark.sql.execution.streaming.runtime.MemoryStream
import java.sql.Timestamp

object LateEvents {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("LateEvents").getOrCreate()
    import spark.implicits._
    spark.conf.set("spark.sql.shuffle.partitions", "1")
    implicit val sql: SQLContext = spark.sqlContext

    val events = MemoryStream[(Timestamp, Double)]
    val totals = events.toDF().toDF("time", "amount")
      .withWatermark("time", "10 minutes")
      .groupBy(window($"time", "5 minutes")).agg(count("*").as("events"), sum("amount").as("total"))
      .select(date_format($"window.start", "HH:mm").as("window"), $"events", $"total")
    val query = totals.writeStream.format("memory").queryName("totals").outputMode("append").start()

    def send(time: String, amount: Double): Unit = {
      events.addData((Timestamp.valueOf(s"2026-11-29 $time:00"), amount)); query.processAllAvailable()
      println(s"sent $time   final windows so far: " + spark.table("totals").collect().mkString(" "))
    }
    send("10:03", 10); send("10:07", 5); send("10:02", 1); send("10:21", 7); send("10:04", 100)
    query.stop()
    spark.stop()
  }
}
