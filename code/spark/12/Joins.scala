import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.functions._

object Joins {
  def main(args: Array[String]): Unit = {
    val spark = SparkSession.builder().master("local[2]").appName("Joins").getOrCreate()
    import spark.implicits._

    val claims  = Seq(("C1", "M1"), ("C2", "M2"), ("C3", "M9"), ("C4", null)).toDF("claim", "member")
    val members = Seq(("M1", "GOLD"), ("M2", "SILVER"), ("M3", "GOLD")).toDF("member", "plan")

    for (how <- Seq("inner", "left", "full", "left_semi", "left_anti")) {
      val joined = claims.join(members, Seq("member"), how)
      println(s"$how: ${joined.count()} rows")
      joined.show()
    }

    spark.stop()
  }
}
