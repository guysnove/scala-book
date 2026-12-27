---
chapter: 13
lesson: 3
---

# Advanced SQL, windows and plans

## Advanced SQL functions

### Dates, cases, text and arrays

{{code 13/spark-lakehouse/src/main/scala/lake/SqlFunctions.scala 3-33}}

`SqlFunctions`. Date functions: the month as text, the day name, and the days between two dates. CASE WHEN classifies each order by size. And string functions: lower, right, lpad, joined with `||`. Arrays, with lambda functions, as in Chapter 12 but in SQL. `collect_list` gathers each order’s line totals into an array. `transform` applies `x -> x * 0.9` to every element; filter keeps the big ones; aggregate folds the array into a total. And conditional aggregation: `COUNT(*)` FILTER WHERE status is returned counts only the matching rows, inside a normal GROUP BY.

{{output 13-025}}

The first order was on a Wednesday in January 2025, 669 days before 1 November. The last, on Saturday 31 October, one day before. The arrays: the line totals of order 4, discounted by 10%, the big lines, and the total. Look at that total: 861.41, followed by a long tail of digits. The fold started at `0D`, a double, and doubles can’t store most decimal fractions exactly. For money, start with a decimal, `0BD`, or use `sum` on decimal columns.

{{output 13-026}}

And FILTER: about 5% of orders were returned, in both years.

### QUALIFY, pipes and parameters

{{code 13/spark-lakehouse/src/main/scala/lake/SqlFunctions.scala 35-50}}

Three newer features. QUALIFY filters on a window function directly, without wrapping the query in a subquery: here, the two largest orders per channel. SQL pipe syntax, new in Spark 4. Start FROM a table, then each step follows a pipe, `|>`: WHERE, then AGGREGATE, then ORDER BY. It reads in the order it runs, like a DataFrame chain. And parameters. Never build SQL by gluing user input into the text. That’s how SQL injection happens. Here, a hostile value, with a quote and a DROP TABLE, is passed as a named parameter, `:country`. Spark binds it as a value, never as SQL.

{{output 13-028}}

QUALIFY: the two largest orders per channel, the biggest at 2,364. The pipe query: delivered orders, aggregated by channel and sorted by revenue.

{{output 13-029}}

And the parameters. The hostile value matched no country: zero rows, and our customers table is still there. With two parameters, Ireland and BUSINESS, 233 customers.

## Window functions in SQL

### Windows in SQL

{{code 13/spark-lakehouse/src/main/scala/lake/SqlWindows.scala 13-44}}

`SqlWindows`: the window functions of Chapter 12, in SQL. OVER, PARTITION BY and ORDER BY define the window. `rank` per year, by revenue, and QUALIFY keeps the top three. Monthly revenue: a running total for the year, using a frame from unbounded preceding to the current row; lag for the change from the previous month; and the month’s share of the year, dividing by a sum over the whole year’s window. `NTILE(4)` splits customers into four equal groups by spend. And a named WINDOW clause: define the window once, and reuse it with OVER w.

{{spark 13/SparkSql | A CTE, a rank and `QUALIFY`, in the SQL of Spark. Change `RANK` to `DENSE_RANK`, or change the amounts so that two customers have the same total.}}

{{output 13-031}}

The UK, Germany and France are the top three in both years.

{{output 13-032}}

The monthly table: January 2025 had 16.4 million; the year to date grows month by month; February’s change is minus 1.6 million, which is simply because February is shorter; and each month is about eight and a half percent of the year.

{{output 13-033}}

The quartiles: four groups of 4,500 customers. The top quarter spent from 31,000 to 47,000 each. And customer 1’s first five orders, numbered, each with the date of the previous order: the gaps between purchases, a common input to customer analytics.

{{sqlbox claims | SELECT claim_id, version, status, amount ⏎ FROM ( ⏎   SELECT *, ROW_NUMBER() OVER (PARTITION BY claim_id ORDER BY version DESC) AS rn ⏎   FROM claims ⏎ ) ⏎ WHERE rn = 1;}}

## SQL vs. DataFrames, and plans

### The same question, twice

{{code 13/spark-lakehouse/src/main/scala/lake/SqlVsDataFrame.scala 1-31}}

SQL or DataFrames: which should you use? This program asks one question, revenue by country for delivered orders in 2026 in SQL. And the same question with the DataFrame API. We compare the two optimized plans, ignoring the internal column numbers, and the answers. They mix freely: a DataFrame can become a view, and SQL returns a DataFrame you can keep transforming in Scala. And EXPLAIN FORMATTED prints the physical plan in a readable form.

{{output 13-035}}

Identical optimized plans, and the same answer. SQL and the DataFrame API are two front ends to the same optimizer, Catalyst. So choose by readability and by who maintains the code: SQL for set based logic that analysts can read; Scala for logic that needs functions, tests and types. Many pipelines use both, as our project will. And mixing them: a SQL query over the DataFrame’s view, then a new column added in Scala.

### Read a plan from the bottom up

{{output 13-036}}

Read the plan from the bottom up. Operators one and four scan the two Parquet folders. Two and three filter and keep only needed columns. Six broadcasts the small customers table to every executor, and seven joins without a shuffle. Then nine is a partial aggregate inside each task; ten, the Exchange, is the shuffle; and 11 finishes the aggregation. Number 12, `AdaptiveSparkPlan`, means adaptive query execution may still change the plan at run time: `isFinalPlan` is false because we only explained it, without running it.

{{output 13-037}}

Each numbered operator has details. The orders scan shows `PushedFilters`: status equals delivered and order date from 2026 were handed to the Parquet reader, which can skip row groups using their statistics. And `ReadSchema` lists only four columns: column pruning. When a query is slow, this is where you look first: is the filter pushed down, and how much is read?
