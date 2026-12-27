---
chapter: 15
lesson: 0
---

# 15. Data Ingestion

Before you can analyze anything, the data has to arrive: from files, from an API that says “too many requests”, and from a database that never tells you what was deleted. In this chapter you build one framework for all of them. It may crash in the middle of a run, and still nothing is lost or loaded twice.
{ .lead }



## What you will be able to do

- Load files in different formats, and handle a schema that changes
- Read all pages of an API, and retry only when it makes sense
- Load only what is new from a database
- Explain what a watermark can never see, and what change data capture can
- Build a framework with audit, quarantine and recovery
- Keep passwords and tokens out of the code

{{lessons}}
