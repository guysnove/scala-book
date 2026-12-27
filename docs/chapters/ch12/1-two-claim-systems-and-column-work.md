---
chapter: 12
lesson: 1
---

# Two claim systems, and column work

## The data: two claim systems

### Make the claims

{{code 12/spark-transform/src/main/scala/claims/MakeClaims.scala 21-51}}

The generator, `MakeClaims`. 600,000 claims, each with one, two or three versions: we explode a sequence of version numbers, giving 1.2 million rows. Some problems are planted on purpose. The first version of every thirteenth claim has no member. And every 10,007th claim points to a member that doesn’t exist. Version 2 of every 97th claim has a negative amount: invalid. And version 3 of some claims is a VOID: the claim was canceled. Further down, system A gets odd numbered claims and some even ones, as CSV, and system B gets the even ones, as JSON. The overlapping claims arrive from both.

### System A: CSV, everything is text

{{output 12-004}}

System A’s CSV. The amount arrives as text with a dollar sign and thousands separators. The status is lower case in one version and title case in the next. Diagnosis codes are one string separated by semicolons. These are not real diagnoses of anyone: they’re generic example codes, assigned by arithmetic. Claim 97: version 2 has a negative amount. And claim 2011: version 1 appears twice, an exact duplicate, as if the system sent the same record again.

### System B: JSON, with other names

{{output 12-005}}

System B’s JSON. Different names, camel case: `claimId`, `ver`, `memberId`. The date is in American month, day, year order. The amount is a number. Diagnoses are a real JSON array. And for claim six, the service date is 31 February, written with the day first: a date that can’t be parsed.

## Column transformations

### Text, dates and times

{{code 12/spark-transform/src/main/scala/claims/ColumnFunctions.scala 6-36}}

The program reads four of system A’s claims as raw strings, exactly as they are in the file. String functions. `substring`, then cast, to turn the claim id into a number. `upper` and `initcap` to normalize case. `regexp_replace` to strip the dollar sign and commas. `split` to turn the codes into an array.

`concat` with a separator. And `lpad` to pad a number with zeros. Date functions. `to_date` with an explicit pattern. `year`, month, and the weekday as text. `trunc` to the first of the month. `date_add`, and `datediff` to count days. And timestamps: the hour, `date_trunc` for the start of the hour, and `unix_timestamp`, the seconds since 1970.

### The raw rows

{{output 12-007}}

The raw rows. Everything is a string. Notice the first version of claim 13, with a null member, the negative amount of claim 97, and the duplicate of claim 2011.

{{output 12-008}}

After the string functions: a numeric claim number, a consistent upper case status, the amount as plain digits, the codes as an array, member and provider joined by a dash, and the version padded to three digits. Look at the first row of claim 13: `concat_ws` simply skipped the null member, where plain `concat` would have returned null.

{{output 12-009}}

Dates: the year, the month, the day of the week, the first of the month, 30 days later, and the days until Christmas. And timestamps: the hour, the start of the hour, and the epoch seconds. Use these to group by time periods, and to compare events.

### Change the type

{{code 12/spark-transform/src/main/scala/claims/ColumnFunctions.scala 37-50}}

There are four texts: 42, 4.2, $7 and x. `try_cast` converts them to an integer and a decimal, and returns null when it can’t. Then a plain cast to integer. And conditional expressions: when, otherwise, as a chain; coalesce, which returns the first value that isn’t null; and the SQL CASE expression, through expr.

### A failed cast stops the job

{{output 12-011}}

An important Spark 4 change. ANSI mode is on by default. `try_cast` gave 42, then null for 4.2 as an integer, but 4.20 as a decimal, and nulls for $7 and x. But the plain cast failed the whole job, at the first value that couldn’t be converted: 4.2 can’t be cast to INT.

In Spark 3, cast quietly returned null. In Spark 4, bad data stops the job, unless you use `try_cast` on purpose. Choose: fail loudly, or convert to null and validate. And the conditions: no member for the first version of claim 13, negative for claim 97, otherwise ok. `coalesce` replaced the null member with UNKNOWN. And CASE labeled original and adjustment versions.
