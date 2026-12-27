---
chapter: 23
lesson: 0
---

# 23. Kafka and Structured Streaming

A customer pays with a card at 10:02. The bank wants to know within seconds, not tomorrow morning. But some payments arrive ten minutes late, some are broken, and the machine that counts them can crash at any moment. In this chapter you process data that never ends.
{ .lead }



## What you will be able to do

- Say when streaming is worth the effort
- Explain Kafka: topics, partitions, keys, offsets, groups
- Write a producer and a consumer in Scala
- Use the DataFrame code that you know on a stream
- Explain event time, windows and watermarks, and choose an output mode
- Crash a stream, restart it, and prove that nothing is lost or counted twice
- Watch a stream, and see early that it falls behind

{{lessons}}
