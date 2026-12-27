---
chapter: 5
lesson: 8
---

# Case study and common mistakes

## Case study

### The Therac-25, 1985–1987

<p class="key">A radiation-therapy machine gave six known massive overdoses.</p>

This case study is serious, and it’s taught in software engineering courses around the world. The Therac-25 was a radiation therapy machine, controlled by software. Between June 1985 and January 1987 there were six known accidents in which patients received massive overdoses of radiation. Patients died or were seriously injured. The definitive account is by Nancy Leveson and Clark Turner, published in IEEE Computer in 1993. Its findings are broad: management, testing, and the removal of hardware safety interlocks all played a part. Two of the software flaws, though, are directly about this chapter’s topic: changing shared state.

### Two software flaws about shared, changing state

<div class="cards"><div><h4>Tasks that ran at the same time</h4><p>A fast operator edited the treatment data while another task was still setting up the machine with the earlier values. The change was not noticed.</p></div><div><h4>A counter instead of a yes or no</h4><p>A one-byte variable was increased on every pass, instead of being set. On every 256th pass it wrapped around to 0, and a safety check was skipped.</p></div></div>

First: several tasks ran at the same time, sharing variables. If an experienced operator edited the treatment settings quickly, while another task was still setting up the machine from the earlier values, which took about eight seconds, the change could go unnoticed. The machine and the screen no longer agreed. This is called a race condition: the result depends on timing.

Second: a variable meant to say whether a check was needed was increased by one on every pass, instead of being set to a value. It was a single byte, so on every 256th pass it wrapped around to zero, which meant: no check needed. If the operator pressed a key at exactly that moment, a safety check was skipped.

### Lessons for data engineers

| What happened | Lesson | In this chapter |
|---|---|---|
| tasks shared changing variables | share immutable values; keep mutation local | immutable collections; the aliasing demo |
| state changed behind another task’s back | make changes produce new values | updated, +, copy — new versions |
| a counter wrapped around silently | know your types’ limits; test the edges | empty collections, reduce vs fold |
| software alone was trusted for safety | independent checks; report every rejection | the project lists every rejected line |

The lessons. Tasks shared variables that changed: share immutable values instead, and keep any mutation local, inside one function. State changed behind another task’s back: make changes produce new values, so nobody’s view changes underneath them. A counter silently wrapped around: know the limits of your types, and test the edges, like empty collections. And the software was trusted alone for safety: build independent checks, and never hide failures; our pipeline reports every rejected line. Nobody’s life depends on most data pipelines, but money, medical records and decisions often do.

## In the real world

### Why Spark is built on immutable data

- Spark’s core abstraction, the RDD, is an immutable, partitioned collection
- you never change a dataset: map, filter, join... create a new one
- Spark records the lineage: which transformations made each dataset
- if a machine fails, the lost partitions are recomputed from their lineage
- this only works because the functions are pure and the data immutable
- source: Zaharia et al., “Resilient Distributed Datasets”, NSDI 2012

And the positive side of the same idea. Spark’s original core abstraction, the resilient distributed dataset, or RDD, is an immutable collection, split into partitions across many machines. You never change a dataset: map, filter and join create a new one. Spark records the lineage: which transformations, applied to which inputs, produced each dataset. If a machine fails and some partitions are lost, Spark simply recomputes them from their lineage.

That only works because the data is immutable and the functions are pure: rerunning them must give exactly the same result. Everything in this chapter is the foundation of how Spark recovers from failure. The design is described in the paper by Matei Zaharia and colleagues, from 2012, listed on the page “Quiz and summary”.

## Common mistakes and troubleshooting

### Common mistakes in this chapter

| Mistake | What you see | What to do |
|---|---|---|
| `reduce` on a collection that may be empty | `UnsupportedOperationException: empty.reduceLeft` | `foldLeft` with a start, or `reduceOption` |
| `map` where you needed `flatMap` | `List[List[…]]` or `List[Option[…]]` | `flatMap` |
| `map` or `filter` only for printing | a useless result, confusing code | `foreach` for side effects |
| adding at the end of a long `List`, in a loop | very slow | add at the front, then reverse; or `Vector`, `ListBuffer` |
| many `contains` on a big `List` | very slow | turn it into a `Set` first |
| `map(key)` on a `Map` | `NoSuchElementException: key not found` | `get` or `getOrElse` |
| two names for one mutable collection | values change “by themselves” | immutable collections |

### Troubleshooting

| You see | Likely cause | What to do |
|---|---|---|
| `value update is not a member of List[…]` | you try to change an immutable `List` | `updated`, or a `Vector`, `Array` or buffer |
| `type mismatch: found BigDecimal, required String` | `map` produced a different type | check the type after each step |
| `missing parameter type` | Scala can’t work out the type in a lambda | write it: `(x: Int) => …` |
| a `Set` or `Map` prints in a surprising order | they have no order | sort before printing: `.toList.sorted` |
