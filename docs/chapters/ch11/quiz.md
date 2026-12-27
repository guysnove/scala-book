---
chapter: 11
---

# Quiz and summary for chapter 11

## What to remember

- Always declare the schema. One bad line can change a guessed type for the whole column.
- PERMISSIVE keeps every line. Put bad ones into quarantine, with a reason and the raw text.
- Null means unknown. Use `isNull` or `<=>`, never `= null`.
- For analysis, use Parquet or ORC: they read only the columns that a query needs.
- A gzip text file can’t be split, so one task must read all of it.
- Append is not safe to repeat. Overwriting only the day’s partition is.
- Partition by a column that queries filter on, and avoid small files.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Data sources overview (generic load/save, save modes, partitioning): <https://spark.apache.org/docs/latest/sql-data-sources.html>
- CSV options (`mode`, `columnNameOfCorruptRecord`, `nullValue`, `header`): <https://spark.apache.org/docs/latest/sql-data-sources-csv.html>
- JSON: <https://spark.apache.org/docs/latest/sql-data-sources-json.html>
- Text: <https://spark.apache.org/docs/latest/sql-data-sources-text.html>
- Parquet: <https://spark.apache.org/docs/latest/sql-data-sources-parquet.html>
- ORC: <https://spark.apache.org/docs/latest/sql-data-sources-orc.html>
- Avro (the `spark-avro` module): <https://spark.apache.org/docs/latest/sql-data-sources-avro.html>
- JDBC (`partitionColumn`, `lowerBound`, `upperBound`, `numPartitions`, `query`): <https://spark.apache.org/docs/latest/sql-data-sources-jdbc.html>
- Dynamic partition overwrite (`spark.sql.sources.partitionOverwriteMode`): <https://spark.apache.org/docs/latest/configuration.html>
- Apache Parquet: <https://parquet.apache.org/docs/>
- Apache ORC: <https://orc.apache.org/docs/>
- Apache Avro: <https://avro.apache.org/docs/>
- H2 Database: <https://www.h2database.com/>
- Spark and cloud object stores: <https://spark.apache.org/docs/latest/cloud-integration.html>
- Azure Data Lake Storage Gen2 overview: <https://learn.microsoft.com/azure/storage/blobs/data-lake-storage-introduction>
- M. Ziemann, Y. Eren, A. El-Osta, "Gene name errors are widespread in the scientific literature", *Genome Biology* 17:177 (2016): <https://doi.org/10.1186/s13059-016-1044-7>
- E. A. Bruford et al., "Guidelines for human gene nomenclature", *Nature Genetics* (2020); PubMed 32747822: <https://pubmed.ncbi.nlm.nih.gov/32747822/>
- The Verge / The Register coverage of the 2020 renaming, for example: <https://www.theregister.com/2020/08/06/excel_gene_names/>
