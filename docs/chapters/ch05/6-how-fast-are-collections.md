---
chapter: 5
lesson: 6
---

# How fast are collections?

## Case study: the Therac-25, 1985-1987

Our case study is serious, and it’s taught in software engineering courses around the world. The Therac 25 was a radiation therapy machine, controlled by software. Between June 1985 and January 1987 there were six known accidents in which patients received massive overdoses of radiation. Patients died or were seriously injured. The definitive account is by Nancy Leveson and Clark Turner, published in IEEE Computer in 1993. Its findings are broad: management, testing, and the removal of hardware safety interlocks all played a part. Two of the software flaws, though, are directly about this chapter’s topic: changing shared state.

## Two software flaws about shared, changing state

<div class="cards"><div><h4>Tasks running at the same time</h4><p>a fast operator edited the treatment data while another task was still setting up the machine from the earlier values — the change was not noticed</p></div><div><h4>A counter instead of a flag</h4><p>a one-byte variable was increased on every pass instead of being set; every 256th pass it wrapped to 0, and a safety check was skipped</p></div></div>

First: several tasks ran at the same time, sharing variables. If an experienced operator edited the treatment settings quickly, while another task was still setting up the machine from the earlier values, which took about eight seconds, the change could go unnoticed. The machine and the screen no longer agreed. This is called a race condition: the result depends on timing.

Second: a variable meant to say whether a check was needed was increased by one on every pass, instead of being set to a value. It was a single byte, so every 250 sixth pass it wrapped around to zero, which meant: no check needed. If the operator pressed a key at exactly that moment, a safety check was skipped.

## Lessons for data engineers

| What happened | Lesson | In this chapter |
|---|---|---|
| tasks shared changing variables | share immutable values; keep mutation local | immutable collections; the aliasing demo |
| state changed behind another task’s back | make changes produce new values | updated, +, copy — new versions |
| a counter wrapped around silently | know your types' limits; test the edges | empty collections, reduce vs fold |
| software alone was trusted for safety | independent checks; report every rejection | the project lists every rejected line |

The lessons. Tasks shared variables that changed: share immutable values instead, and keep any mutation local, inside one function. State changed behind another task’s back: make changes produce new values, so nobody’s view changes underneath them. A counter silently wrapped around: know the limits of your types, and test the edges, like empty collections. And the software was trusted alone for safety: build independent checks, and never hide failures; our pipeline reports every rejected line. Nobody’s life depends on most data pipelines, but money, medical records and decisions often do.
