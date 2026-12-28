---
chapter: 30
lesson: 2
---

# Bronze, silver and gold

## The layers and their tables

| Layer | Table | What it holds |
|---|---|---|
| bronze | claims_raw | every row as received, all text; source system, file, fingerprint, load day |
| bronze | member_plans_raw | each day’s extract of the enrollment system, as received |
| silver | claims | valid claims, latest version only (merged) |
| silver | claims_history | every valid version of every claim |
| silver | claims_quarantine | invalid rows, with every rule they broke |
| silver | member_plans | plan history: valid from, valid to, current |
| gold | member_month, paid_by_plan_month, ops_daily | reports: by member, by plan, and how each day went |
| ops | file_log, run_log, health, alerts, stage_metrics | the platform’s own records |

Bronze keeps everything as received, as text, with lineage: which system, which file, which fingerprint, which day. If anything goes wrong later, bronze is where we rebuild from. Silver holds clean data: the latest version of each valid claim; a new history table with every version; the quarantine of invalid rows, with their reasons; and members’ plans with their history. Gold holds the reports: per member, per plan, and an operations table, one row per day. And the ops schema keeps the platform’s own records, from Chapters 28 and 29, plus the new file log.

## Keep every version of a claim

{{code 30/claims-platform/src/main/scala/cloud/CloudPipeline.scala 37-71}}

The first part is the check from Chapter 26: landed, valid and quarantined are counted separately, and they must agree before silver changes.

Silver’s merge keeps only the latest version of a claim. That’s what reports want, but it forgets. So after the merge, every valid version is also merged into a history table, matched on the claim, its version and its update time, and only inserted, never updated. A rerun inserts nothing new. That’s historical data management at its simplest: never overwrite what was true.

### When two senders disagree

Now two systems send claims. Suppose both send claim C1, version 1, with the same update time. The clearinghouse says $10.00, and the portal says $20.00. Which one is right? The program can’t know.

The first version of this code did not notice it. It looked for conflicts only inside one file. So the claims table kept $20.00, and the history table kept $10.00: two tables of the same platform, with two different answers.

{{code 30/claims-platform/src/main/scala/cloud/Transform.scala 37-58}}

Now the file no longer matters. If the claim, the version and the time are the same, but the content is different, all these rows go to quarantine, and a person asks the senders. A row that already broke another rule doesn’t count: if one copy is broken and the other is good, the good one is loaded. And if the copies are equal, both tables choose the row in the same way: the one from the last file name.

Perhaps your team knows that one sender is always right. Then write that down as a rule, and use it once, before both tables.

One case is still quiet: the second amount arrives on another day. Then both tables keep the first one, so they agree, but nobody is told. To find it, compare the new rows with the history before you load them.

## The enrollment system

{{output 30-012}}

The third source needs a system to extract from. A small tool plays the part of the enrollment system: it writes 20,000 synthetic member plans into the Azure SQL database, over JDBC, with the password from Databricks’ secret scope, never in the code. The database is on the free offer and was paused; it woke up on the first connection.

## Keep every plan of a member

{{code 30/claims-platform/src/main/scala/platform/Enrollment.scala 21-61}}

The enrollment system only knows each member’s current plan. We keep the history ourselves, as a slowly changing dimension, type 2. Each day, we compare the extract with our open rows: a member we’ve never seen is NEW; a different plan is CHANGED. Then two things must happen: close the open row of every changed member, ending the day before the change, and open a new row for every new or changed plan, valid until further notice.

Both happen in one MERGE. With two statements, a stop between them would leave members with a closed plan and no new one, and the next run would treat them as new members. The trick is the column `close_id`: a changed member appears twice in the source, once with an id that matches the open row and closes it, and once with null, which matches nothing and is inserted.

And a change that starts before the current plan started is refused: it would create a period that ends before it begins. Nothing is ever deleted: on any date, we know which plan was valid.

## The plan of the day of service

{{code 30/claims-platform/src/main/scala/platform/Gold.scala 14-19}}

And that’s what gold uses. Paid by plan by month prices each claim by the plan valid on its service date: a point-in-time join. Equality on the member, so Spark can use a hash join, and the date range as a condition. The plan table is small, so it’s broadcast to every task: no shuffle of the claims at all. Test 9 measures what that is worth. After the join, `requireOnce` checks that as many claims came out as went in. If two periods of one member overlapped, a claim would count twice.
