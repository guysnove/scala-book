package fw

import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions._

/** Reusable writers. Every mode is idempotent for a re-run of the same input: before an append, the rows of an unfinished
  * attempt are removed; overwrite replaces; merge compares a hash of the row. */
case class WriteResult(written: Long, inserted: Long, updated: Long)

object Writers {
  /** A run can stop after its append and before its progress is recorded. Then the next run reads the same input again, so
    * first remove what is already there: the rows of these files, or of runs that never recorded a watermark. */
  def removeLeftovers(spark: SparkSession, ctx: RunContext, d: Dataset, files: Seq[String], table: String): Unit =
    if (d.target.mode == "append" && spark.catalog.tableExists(table)) {
      def list(xs: Iterable[String]) = xs.map(x => s"'$x'").mkString("(", ", ", ")")
      val leftovers = if (files.nonEmpty) s"_source_file IN ${list(files.map(f => new java.io.File(f).getName))}"
                      else s"_run_id NOT IN ${list(Audit.committedRuns(spark, ctx, d.name) + "")}"
      val n = spark.sql(s"DELETE FROM $table WHERE $leftovers").first().getLong(0)
      if (n > 0) Log.event(ctx, d.name, "recovered", "rows_removed" -> n, "table" -> table)
    }

  def write(spark: SparkSession, df: DataFrame, table: String, t: Target): WriteResult = {
    val exists = spark.catalog.tableExists(table)
    def create(x: DataFrame) = { val w = x.write.format("delta"); t.partitionBy.fold(w)(p => w.partitionBy(p)).saveAsTable(table) }
    t.mode match {
      case "append" =>
        if (exists) df.write.format("delta").mode("append").option("mergeSchema", "true").saveAsTable(table) else create(df)
        val n = df.count(); WriteResult(n, n, 0)
      case "overwrite" =>
        df.write.format("delta").mode("overwrite").option("overwriteSchema", "true").saveAsTable(table)
        val n = spark.table(table).count(); WriteResult(n, n, 0)
      case "merge" =>
        val hashed = df.withColumn("_row_hash", sha2(to_json(struct(df.columns.filterNot(_.startsWith("_")).sorted.map(col): _*)), 256))
        if (!exists) create(hashed.limit(0))
        spark.conf.set("spark.databricks.delta.schema.autoMerge.enabled", "true")
        hashed.createOrReplaceTempView("_fw_source")
        val on = t.keys.map(k => s"t.$k = s.$k").mkString(" AND ")
        val m = spark.sql(s"MERGE INTO $table t USING _fw_source s ON $on WHEN MATCHED AND t._row_hash <> s._row_hash THEN UPDATE SET * WHEN NOT MATCHED THEN INSERT *").first()
        val (i, u) = (m.getAs[Long]("num_inserted_rows"), m.getAs[Long]("num_updated_rows"))
        WriteResult(i + u, i, u)
    }
  }
}
