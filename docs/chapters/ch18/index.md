---
chapter: 18
lesson: 0
---

# 18. Incremental Processing and Change Data

A change from Monday arrives on Wednesday, after newer changes were already applied. Another change arrives twice. And one job crashes just before it finishes. In this chapter you build a pipeline that copies only what changed, and still ends with exactly the right table, and exactly the right history.
{ .lead }



## What you will be able to do

- Choose between full and incremental loads
- Find changes with snapshots, watermarks or a change feed
- Handle duplicates, wrong order, split transactions and late changes
- Write a `MERGE` that can run twice, in any order
- Keep the current state and the full history from the same changes
- Recover from a crash by running the same command again
- Prove that the result is right

{{lessons}}
