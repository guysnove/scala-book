---
chapter: 24
lesson: 0
---

# 24. Stateful and Reliable Streaming

Eight payments in one second on the same card. A payment one minute after a card was blocked. Your system must notice both, and send exactly one warning for each, even if the program crashes right after sending it. In this chapter you build such a system, crash it on purpose, and count everything.
{ .lead }



## What you will be able to do

- Tell stateless from stateful processing
- Remove repeated events without keeping them forever
- Join a stream with a table, and with another stream
- Keep your own state for each key, with a time limit
- Explain “exactly once”, and where it ends
- Build writes and calls that are safe to repeat
- Choose limits for each batch, and a store for large state
- Watch a stream with rules that mean something

{{lessons}}
