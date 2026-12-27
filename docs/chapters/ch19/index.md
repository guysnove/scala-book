---
chapter: 19
lesson: 0
---

# 19. Workflow Orchestration

It is 6:00 in the morning, and nobody is at work. A file should arrive, five Spark jobs should run in the right order, and a report should be ready at 8:00. What if the file is late? What if a job fails? In this chapter a program called an orchestrator takes care of that.
{ .lead }



## What you will be able to do

- Explain what an orchestrator does, and what it must not do
- Draw a workflow as a graph without cycles
- Turn each Spark job into something an orchestrator can start
- Read and write an Airflow DAG: schedule, sensor, branch, retries, limits
- Explain the logical date, and use it for a backfill
- Repair a failed run without starting again
- Decide what deserves a warning, and what doesn’t

{{lessons}}
