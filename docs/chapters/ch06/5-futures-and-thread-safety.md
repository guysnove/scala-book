---
chapter: 6
lesson: 5
---

# Futures and thread safety

## Futures and asynchronous execution

### Why do two things at once?

{{sim futures}}

Most of a data pipeline’s time is spent waiting: for files, databases, network calls. If you fetch two branch feeds one after the other, and each takes 800 milliseconds, you wait about 1,600. If you start both at once, on different threads, you wait about 800: the waits overlap. A Future represents a value that will be available later, computed on another thread. Meanwhile the main thread carries on, and you describe what to do with the results when they arrive, using map, `flatMap` and for comprehensions, just like Option. The threads come from an `ExecutionContext`: a pool of threads that runs your Futures.

### Futures in code

{{code 06/advanced-scala/src/main/scala/Futures.scala 4-31}}

The import brings in the global `ExecutionContext`, the default pool of threads, as an implicit value. Every `Future` needs one, and finds it implicitly. `fetchBranch` returns a `Future[Int]`. The work inside `Future { … }` runs on a thread of the pool: it sleeps, to stand in for a slow network, throws an error for Leeds, and prints which thread it ran on.

Calling `fetchBranch` twice starts both immediately. The for-comprehension combines them when both are done. `Await.result` blocks until then, with a timeout; use it only at the very edge of a program, like `main`. `Future.sequence` turns a list of `Future`s into one `Future` of a list. And `recover` turns a failed `Future` into a successful one, with another value.

{{output 06-039}}

Two jobs of 800 milliseconds took about 1,000 together: they overlapped. `Future.sequence` gives the results in the original order, whichever finished first. Leeds failed, and `recover` turned the failure into -1. And the slow job timed out after one second. Timeouts matter: without one, a program can wait forever for a server that will never answer.

## Concurrency and thread safety

### A race condition, step by step

{{sim race}}

Two threads, A and B, each add 1 to a shared variable, `total`, which is 10. Adding 1 is really three steps: read, add, write. A reads 10. Before A writes, B also reads 10. A writes 11. B writes 11. Two additions happened, but `total` is 11: one update was lost.

Whether this happens depends on timing, so it may pass every test and fail in production. There are three remedies: an atomic operation, which does read, add and write as one step that can’t be interrupted; a lock, so that only one thread at a time can be in that code; or, best of all, no shared variable that changes, so there’s nothing to race for.

### A real experiment

{{code 06/advanced-scala/src/main/scala/ThreadSafety.scala 9-33}}

`runAll` starts four workers, holds them at a start gate so that they truly run at the same time, and each performs 5 million steps. The first round adds to a plain `var`. The second uses an `AtomicLong`. The third puts `+=` inside `synchronized`, a lock. And in the last, each worker counts on its own, and the results are added at the end.

{{output 06-042}}

The right answer is 20 million. With the unprotected `var`, there are fewer: hundreds of thousands of updates were lost, silently, with no error at all. Run it again and you get a different wrong number. The `AtomicLong`, the synchronized version, and the version with no shared state: all exactly 20 million. The lesson for data engineers: never let parallel code change shared variables. Spark runs your functions on many threads and many machines at once; that’s exactly why it insists that they don’t share mutable state.

### Thread-safety rules

| Rule | Why |
|---|---|
| prefer immutable data and pure functions | nothing to race on |
| if you must share, use atomics or concurrent collections | updates can’t be lost |
| keep locks small; never wait inside a lock | avoid slowdowns and deadlocks |
| don’t block pool threads; Await only at the edge | a blocked pool stops everything |
| always set timeouts on remote calls | a missing answer must not hang the pipeline |

Five rules for thread safe code. Prefer immutable data and pure functions. If you must share, use atomic types or concurrent collections. Keep locks small, and never wait for something slow while holding one. Don’t block the pool’s threads: Await only at the edge of the program. And always set timeouts on anything remote.

{{ask 06-046}}

## Performance

### Does it make a calculation faster?

{{code 06/advanced-scala/src/main/scala/ParallelSpeed.scala 1-12}}

`work` is a heavy calculation for the processor: 20 million steps of arithmetic. We time four jobs one after another, then four jobs as Futures, twice, using the second round.

{{output 06-044}}

This computer has two processor cores. In round one, the version with `Future`s was a little faster. In round two there was no gain at all, because the two cores were also busy with other work.

Waiting, as in the first example with `Future`s, overlaps perfectly. But heavy calculation can only speed up as far as there are free cores. That’s why big data processing spreads work across many machines, which is precisely what Spark does. And always measure: parallel code adds work of its own, and for small jobs it can be slower.
