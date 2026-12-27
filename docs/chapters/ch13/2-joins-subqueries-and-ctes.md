---
chapter: 13
lesson: 2
---

# Joins, subqueries and CTEs

## Joins and aggregations in SQL

### Join and group

{{code 13/spark-lakehouse/src/main/scala/lake/SqlJoins.scala 1-31}}

`SqlJoins`. An inner join: each order line, with its product. Short aliases, l and p, keep the query readable, and ON says how rows match. GROUP BY with aggregates: per country, the number of orders, the revenue and the average order, for orders that weren’t canceled or returned. HAVING then filters the groups: only countries with more than 70 million in revenue. WHERE filters rows before grouping; HAVING filters groups after. And a left join with IS NULL: customers with no matching order. The classic way to find what’s missing.

{{output 13-016}}

Order 4 has four lines, each with its product name and category, and a computed line total. Notice the lines aren’t in order: again, sort if order matters. By country: the UK first, with 265,000 orders and 135 million in revenue, then Germany and France. HAVING removed the five smaller countries. The average order is about 508 in all three: our generator gives every country the same basket sizes. And the left join found 2,000 customers with no orders: customers 18,001 to 20,000, exactly as planted.

{{sqlbox shop | SELECT p.category, COUNT(*) AS sales, ROUND(SUM(s.amount), 2) AS revenue ⏎ FROM sales s ⏎ JOIN products p ON p.product_id = s.product_id ⏎ GROUP BY p.category ⏎ HAVING SUM(s.amount) > 20 ⏎ ORDER BY revenue DESC;}}

### Three tables, subtotals, and a pivot

{{code 13/spark-lakehouse/src/main/scala/lake/SqlJoins.scala 32-47}}

Three tables at once: order lines, joined to orders for the date and status, and to products for the category. Revenue by category and year. GROUP BY ROLLUP adds subtotal rows: per channel and status, per channel, and a grand total. The `GROUPING` function returns 1 on the subtotal rows, so you can tell them from real nulls. And PIVOT turns the channel values into columns.

{{output 13-018}}

Revenue by category and year. 2026 is lower everywhere because it only has ten months.

{{output 13-019}}

The rollup: for the app, 20,224 canceled and 20,064 returned, then a subtotal row, where the status is null and `is_subtotal` is 1: 40,288. The store has half as many: our generator sends one order in five through the store. And the last row, both null, is the grand total: 100,377. The pivot: one row per year, one column per channel. Web and app are similar; the store is about half.

## Subqueries and CTEs

### A query inside a query

{{code 13/spark-lakehouse/src/main/scala/lake/SqlSubqueries.scala 1-31}}

`SqlSubqueries`. A subquery is a query inside a query. A scalar subquery returns one value: here, the average amount, used in WHERE. IN with a subquery: business customers who appear among the customers with a returned order. NOT EXISTS: customers for whom no order exists. It’s the SQL form of a left anti join. And a correlated subquery, which refers to the outer row: for each customer, their largest order. Spark rewrites it into a join and an aggregation, so it isn’t run once per row.

### Give each step a name

{{code 13/spark-lakehouse/src/main/scala/lake/SqlSubqueries.scala 32-51}}

A common table expression, or CTE, starts with WITH and gives each step a name. Delivered orders; then totals per customer; then a tier, using CASE. Then the final SELECT reads from the last step. Instead of nesting subqueries three deep, you read the logic top to bottom. And a recursive CTE. It starts with one row, 28 October, then repeatedly adds a day until 2 November. A generated calendar is useful because a GROUP BY can’t show days that have no rows: a left join from the calendar can.

{{output 13-022}}

452,000 orders are above the average of 508. 3,384 business customers have returned something. 2,000 customers never ordered: the same answer as the left join, as it should be. And each customer’s largest order, from the correlated subquery: customer 1, in Germany, once spent 1,345.

{{sqlbox claims | WITH paid AS ( ⏎   SELECT member_id, SUM(amount) AS total ⏎   FROM claims ⏎   WHERE status = 'PAID' ⏎   GROUP BY member_id ⏎ ) ⏎ SELECT m.name, COALESCE(p.total, 0) AS total ⏎ FROM members m ⏎ LEFT JOIN paid p ON p.member_id = m.member_id ⏎ ORDER BY total DESC;}}

{{output 13-023}}

The tiers: 8,300 gold customers with at least 20,000 of delivered orders, 7,800 silver, and 1,800 bronze. And the calendar: about 1,500 orders a day at the end of October, and zero on 1 and 2 November. Those zero rows exist only because the calendar generated them: the history ends on 31 October, and the November orders arrive later, through the daily changes.
