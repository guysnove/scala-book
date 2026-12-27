import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object WhichPlan {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("WhichPlan").getOrCreate()
    import spark.implicits._

    val members = Seq(
      (46, "M1", "SILVER", "2025-01-01", "2026-09-06"),
      (8010, "M1", "GOLD", "2026-09-07", "9999-12-31")
    ).toDF("member_sk", "member_id", "plan", "valid_from", "valid_to")
    val claims = Seq(("C1", "M1", "2026-03-10", 100.0), ("C2", "M1", "2026-10-02", 250.0))
      .toDF("claim", "member_id", "service_date", "paid")

    println("With the plan that was valid on the service date:")
    claims.as("c").join(members.as("m"), $"c.member_id" === $"m.member_id" && $"service_date".between($"valid_from", $"valid_to"))
      .groupBy("plan").agg(sum("paid").as("paid")).show()

    println("With the plan of today, which gives the wrong history:")
    claims.join(members.filter($"valid_to" === "9999-12-31"), "member_id")
      .groupBy("plan").agg(sum("paid").as("paid")).show()

    spark.stop()
  }
}
