import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object Plans {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("Plans").getOrCreate()
    import spark.implicits._

    spark.conf.set("spark.sql.autoBroadcastJoinThreshold", "-1")
    val claims = Seq(("C1", "P1", "2026-02-01", 10.0, "a long note"), ("C2", "P2", "2025-12-01", 20.0, "another note"))
      .toDF("claim", "provider", "day", "amount", "notes").cache()
    val providers = Seq(("P1", "North"), ("P2", "East")).toDF("provider", "region").cache()

    val report = claims.join(providers, "provider").filter($"day" >= "2026-01-01" && lit(1) + 1 === 2).select("region", "amount")
    println("What you wrote:\n" + report.queryExecution.analyzed)
    println("What Spark made of it:\n" + report.queryExecution.optimizedPlan)

    val recent = udf((day: String) => day >= "2026-01-01")
    val slow = claims.join(providers, "provider").filter(recent($"day")).select("region", "amount")
    println("With a UDF, Spark can't see the condition:\n" + slow.queryExecution.optimizedPlan)

    spark.stop()
  }
}
