---
chapter: 29
lesson: 5
---

# Incident 1: fix it

## The obvious repair: load the file again

{{output 29-034}}

The sender fixes the file, and we do the obvious thing: run day 4 again. The loads are idempotent, so that’s safe. And the monitor says that the data is OK. Only the duration has a warning: 52.4 seconds, and that says nothing about the data. Is the incident over? No. Look at silver: 281,000 claims whose latest version came from day 4’s file still have a mean of $124,000. The rerun fixed bronze, and silver kept the bad rows.

## Why that didn’t repair silver

| The rule of the merge (Chapter 25) | A corrected file |
|---|---|
| update a claim only if the new row has a higher version | same claims, same versions, same times |
| or the same version and a later time | so the merge keeps the bad rows |
| right when a file is sent again: nothing changes | and the monitor looked only at the file |

The merge into silver updates a claim only when the incoming row has a higher version, or the same version and a later update time. That’s right for normal traffic: a re-sent file changes nothing, exactly as we wanted in Chapter 25. But a correction has the same claims, the same versions and the same times as the bad rows. So the merge kept the bad ones. And our monitor computed the mean from the file, which was now correct. Nothing compared silver with the file. A blind spot, found by a real recovery attempt.

## A new check: does silver agree with the file?

{{code 29/claims-platform/src/main/scala/obs/Checks.scala 72-81}}

So the monitor is repaired first. Version 1.4.1 adds a check: for each day, the mean amount of the silver claims whose latest version came from that day’s file must be within 5% of the file’s own mean. Lineage makes it possible: silver knows each claim’s file.

## The new check sees the damage

{{output 29-037}}

The new version ran on the data as it was. Every old check of the data says OK, and the warning about the duration is still there. The new one says critical: $124,000 in silver, against $1,251 in the file. Now the monitor sees the problem too.

## Restore silver, then load the day again

{{output 29-038}}

Now the data itself. Silver’s history says version 55 is the last version before the bad load. Delta can restore a table to any version it still keeps. This needs the table’s owner, the platform’s identity, not the pipeline’s: a deliberate, reviewed step. 742,000 claims, a mean of $1,250, exactly as before day 4. Then day 4 is loaded again from the corrected file. Here, day 4 was the last day. If day 5 and day 6 had already been loaded, the restore would have removed them from silver too, and they would have to be loaded again, in order. Bronze, quarantine and gold are rebuilt by the run itself.

## Is it right now?

{{output 29-039}}

Every check of the data is OK, including the new one. One warning is left: the run took 56.3 seconds, and the limit was 44.4. It says nothing about the data; the lesson on performance explains it. The claims of day 4 have a mean of $1,251.33 in silver and $1,251.16 in the file. Every day’s file now looks the same in silver. Gold is back to sensible numbers: $13.4 million paid for November, $249 million for October. The incident took 24 minutes from the alert to verified data.

## Write down the times

{{output 29-040}}

During an incident, keep a timeline as you go, with exact times. It’s the backbone of the report you write afterwards, and it’s very hard to rebuild from memory. In this timeline, “every check OK” means the checks of the data. The warning about the duration was still there. This one goes from the arrival of the bad file to the end of the incident.

## Ask why, five times

- Why were amounts wrong? The file’s amounts were in cents.
- Why were they accepted? The only rules: readable, and not negative.
- Why didn’t the re-run fix silver? The merge keeps rows with the same version.
- Why did the monitor say OK? It checked the file, not silver.
- Why no contract on the format? Only the header is agreed with the sender.

Why were the amounts wrong? The file was in cents. Why were they accepted? Our only amount rules were readable and not negative. Why didn’t the rerun fix silver? The merge keeps rows with the same version. Why did the monitor say OK? It looked at the file, not at silver. And why was there no protection against the format change? Because only the header is agreed with the sender, not the format of each value. Notice that no answer is a person’s name. A report without blame asks what allowed the error through, because people make mistakes in every system; good systems catch them.

## From findings to actions

| Action | Status |
|---|---|
| check that silver agrees with the file (silver_vs_bronze) | done in 1.4.1 |
| runbook: a correction needs restore, then reload | done |
| quarantine amounts above an agreed maximum | open: exercise A |
| agree the file format with the sender, and test it on arrival | open |
| let a correction replace rows with the same version | open |

Every finding becomes an action with a status. Two are done: the new check, and the runbook, which now says that a correction needs a restore, then a reload. Three are open, and one of them is an exercise of this chapter.
