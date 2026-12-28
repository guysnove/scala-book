package platform

import cloud.{Args, Log, Schemas}
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Step 1 of the daily platform job: landing -> bronze, for one day, for every source.
  * For each file: fingerprint (SHA-256), validate, decide (LOADED / DUPLICATE / REJECTED), and record the decision in
  * <catalog>.ops.file_log. Then the day's loaded files are read by their source's reader and written to bronze, raw
  * (all text), with lineage: source_system, source_file, file_sha256, load_day, loaded_at.
  * Idempotent: bronze replaces the whole day. So it only starts when the day is complete: no file of the day was rejected,
  * and no file that bronze already holds for this day has gone missing. Otherwise the run fails and bronze is unchanged. */
object Ingest {
  def read(spark: SparkSession, d: FileDecision): DataFrame = {
    val r = spark.read.options(d.file.source.options).schema(Schemas.raw)
    (d.file.source.format match { case "csv" => r.csv(d.file.path); case "json" => r.json(d.file.path) })
      .withColumn("source_file", lit(d.file.name)).withColumn("source_system", lit(d.file.source.system)).withColumn("file_sha256", lit(d.sha256))
  }

  def run(spark: SparkSession, cat: String, landing: String, day: String, runId: String): Seq[FileDecision] = {
    import spark.implicits._
    spark.sparkContext.setJobDescription("files")
    val checked = FileTracker.arrivals(spark, landing, day)
    if (checked.isEmpty) throw new IllegalArgumentException(s"no input files for $day in $landing/{${Sources.all.map(_.prefix).mkString(",")}}")
    val loaded = spark.table(s"$cat.ops.file_log").filter($"status" === "LOADED").select("file_sha256", "file_name").as[(String, String)].collect().toMap
    val decisions = FileTracker.decide(checked, loaded)
    val rejected = decisions.filter(_.status == "REJECTED")
    if (rejected.nonEmpty) {
      record(spark, cat, day, runId, decisions.map(d => if (d.status == "LOADED") d.copy(status = "WAITING", reason = "another file of this day was rejected") else d), Map.empty)
      throw new IllegalStateException(s"${rejected.size} file(s) rejected for $day, nothing loaded: " + rejected.map(r => s"${r.file.name} (${r.reason})").mkString("; "))
    }
    val toLoad = decisions.filter(_.status == "LOADED")
    val before = spark.table(s"$cat.bronze.claims_raw").filter($"load_day" === day).select("source_file").distinct().as[String].collect().toSet
    val gone = before -- toLoad.map(_.file.name)
    if (toLoad.nonEmpty && gone.nonEmpty)
      throw new IllegalStateException(s"bronze holds ${gone.toSeq.sorted.mkString(", ")} for $day, but landing does not: replacing the day would lose those rows. Nothing loaded.")
    val counts = if (toLoad.isEmpty) Map.empty[String, Long] else {
      val raw = toLoad.map(read(spark, _)).reduce(_ unionByName _).withColumn("load_day", lit(day).cast("date")).withColumn("loaded_at", current_timestamp())
      spark.sparkContext.setJobDescription("bronze")
      raw.write.format("delta").mode("overwrite").option("replaceWhere", s"load_day = '$day'").saveAsTable(s"$cat.bronze.claims_raw")
      spark.table(s"$cat.bronze.claims_raw").filter($"load_day" === day).groupBy("source_file").count().as[(String, Long)].collect().toMap
    }
    record(spark, cat, day, runId, decisions, counts)
    if (toLoad.isEmpty) Log("level" -> "WARNING", "run" -> runId, "event" -> "no_new_data", "day" -> day, "detail" -> "every file was a duplicate; bronze unchanged")
    decisions
  }

  /** The decision for every file, in ops.file_log and in the log: also when the run is about to fail. */
  def record(spark: SparkSession, cat: String, day: String, runId: String, decisions: Seq[FileDecision], counts: Map[String, Long]): Unit = {
    import spark.implicits._
    decisions.map(d => (d.file.name, d.file.path, d.file.source.name, d.file.source.system, day, d.file.size, d.sha256, d.status, d.reason,
        counts.getOrElse(d.file.name, 0L), runId)).toDF("file_name", "path", "source", "system", "day", "size_bytes", "file_sha256", "status", "reason", "rows", "run_id")
      .withColumn("logged_at", current_timestamp()).write.mode("append").saveAsTable(s"$cat.ops.file_log")
    decisions.foreach(d => Log("level" -> (if (d.status == "REJECTED") "ERROR" else "INFO"), "run" -> runId, "event" -> "file", "day" -> day,
      "file" -> d.file.name, "system" -> d.file.source.system, "bytes" -> d.file.size, "sha256" -> d.sha256.take(16), "status" -> d.status,
      "reason" -> d.reason, "rows" -> counts.getOrElse(d.file.name, 0L)))
  }

  def main(argv: Array[String]): Unit = {
    val a = Args.parse(argv); val spark = SparkSession.builder().getOrCreate()
    run(spark, a("catalog"), a("landing"), cloud.Day(a), a.get("run_id").getOrElse("local"))
  }
}
