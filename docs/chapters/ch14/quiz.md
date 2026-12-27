---
chapter: 14
---

# Quiz and summary for chapter 14

## What to remember

- Normalized tables store each fact once. A warehouse repeats data on purpose, to make reading easy.
- Spark does not enforce keys here, so the pipeline must check them on every run.
- First decide the grain: what exactly is one row of the fact table?
- A star has one fact table in the middle, and every dimension is one join away.
- Type 1 overwrites. Type 2 closes the old version and adds a new one, with its own key.
- Each fact stores the key of the version that was valid on its date.
- Never average averages. Add the parts, and then divide.
- Write down every definition, and let the pipeline check it.

{{words}}

## Quiz

{{quiz}}

## Read more

These pages are the sources of this chapter, or go deeper.

- Kimball Group, "Dimensional Modeling Techniques" (four-step design, grain, fact table types, SCD types): <https://www.kimballgroup.com/data-warehouse-business-intelligence-resources/kimball-techniques/dimensional-modeling-techniques/>
- E. F. Codd, "A Relational Model of Data for Large Shared Data Banks", *Communications of the ACM* 13(6), 1970: <https://doi.org/10.1145/362384.362685>
- GROUP BY (GROUPING SETS, ROLLUP, CUBE): <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-groupby.html>
- Set operators (UNION, INTERSECT, EXCEPT): <https://spark.apache.org/docs/latest/sql-ref-syntax-qry-select-setops.html>
- Built-in functions (`percentile_approx`, `xxhash64`, `max_by`): <https://spark.apache.org/docs/latest/api/sql/index.html>
- Delta Lake: identity columns, MERGE, OptimizE / Z-order: <https://docs.delta.io/delta-batch/> · <https://docs.delta.io/delta-update/> · <https://docs.delta.io/optimizations-oss/>
- Delta Lake MERGE examples, including the SCD Type 2 pattern: <https://docs.delta.io/delta-update/>
- NASA, *Mars Climate Orbiter Mishap Investigation Board Phase I Report*, 10 November 1999: <https://llis.nasa.gov/llis_lib/pdf/1009464main1_0641-mr.pdf>
- NASA press release, 10 November 1999: <https://nssdc.gsfc.nasa.gov/planetary/text/mco_pr_19991110.txt>
