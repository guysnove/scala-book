package claims

import org.apache.spark.sql.{Column, DataFrame}
import org.apache.spark.sql.expressions.Window
import org.apache.spark.sql.functions._

/** Reusable transformations: small, named, testable functions from DataFrame to DataFrame. Chain them with .transform(...). */
object Transforms {
  /** The common shape every source is converted to. */
  val Columns = Seq("claim_id", "version", "member_id", "provider_id", "service_date", "amount", "status", "diagnoses", "updated_at", "source")

  /** "$1,234.50" -> 1234.50 as a decimal; anything unparseable -> null (try_cast never throws). */
  def money(c: String): Column = expr(s"try_cast(regexp_replace($c, '[$$,]', '') AS DECIMAL(12,2))")

  /** System A (CSV) -> the common shape. */
  def fromSystemA(df: DataFrame): DataFrame = df.select(
    trim(col("claim_id")).as("claim_id"), col("version").cast("int").as("version"),
    trim(col("member_id")).as("member_id"), trim(col("provider_id")).as("provider_id"),
    to_date(col("service_date"), "yyyy-MM-dd").as("service_date"),
    money("billed").as("amount"),
    upper(trim(col("status"))).as("status"),
    split(col("diagnosis_codes"), ";").as("diagnoses"),
    to_timestamp(col("updated_at"), "yyyy-MM-dd HH:mm:ss").as("updated_at"),
    lit("A").as("source"))

  /** System B (JSON) -> the common shape. Different names, a different date format. */
  def fromSystemB(df: DataFrame): DataFrame = df.select(
    col("claimId").as("claim_id"), col("ver").cast("int").as("version"), col("memberId").as("member_id"), col("providerId").as("provider_id"),
    expr("try_to_date(serviceDate, 'MM/dd/yyyy')").as("service_date"),
    col("amount").cast("decimal(12,2)").as("amount"), upper(trim(col("status"))).as("status"), col("diagnoses"),
    to_timestamp(col("lastUpdate"), "yyyy-MM-dd'T'HH:mm:ss'Z'").as("updated_at"), lit("B").as("source"))

  /** The first failing rule's message, or null when the record is valid. */
  def withValidation(df: DataFrame): DataFrame = df.withColumn("invalid_reason",
    when(col("member_id").isNull, "missing member")
      .when(col("service_date").isNull, "bad service date")
      .when(col("amount").isNull || col("amount") < 0, "bad amount"))

  /** Remove rows that are equal in every column (only the source may differ). Never by key alone: two rows with
    * the same key can hold different amounts, and we don't know yet which one is right. */
  def dropExactCopies(df: DataFrame): DataFrame = df.dropDuplicates(df.columns.filter(_ != "source").toSeq)

  /** Valid rows with the same claim, version AND time, but different content: nobody can choose, so set them all aside. */
  def flagConflicts(df: DataFrame): DataFrame = {
    val sameMoment = Window.partitionBy("claim_id", "version", "updated_at")
    val validRows = count(when(col("invalid_reason").isNull, 1)).over(sameMoment)
    df.withColumn("_n", validRows)
      .withColumn("invalid_reason", when(col("invalid_reason").isNull && col("_n") > 1, "conflicting copies").otherwise(col("invalid_reason")))
      .drop("_n")
  }

  /** For each claim: the latest VALID version (highest version, then latest update). */
  def latestValid(df: DataFrame): DataFrame = {
    val newestFirst = Window.partitionBy("claim_id").orderBy(col("version").desc, col("updated_at").desc)
    df.filter(col("invalid_reason").isNull)
      .withColumn("rn", row_number().over(newestFirst))
      .filter(col("rn") === 1).drop("rn")
  }
}
