---
chapter: 5
lesson: 6
---

# How fast are collections?

## Measure, don’t guess

{{code 05/collections-fp/src/main/scala/Performance.scala 1-19}}

Different collections are fast at different things, so let’s measure, rather than guess. `time` is a small helper: it notes the clock, runs the work, and prints how many milliseconds it took. The parameter `work` has a special type, `=> A`, which means: don’t run it yet, run it inside `time`. That’s another form of laziness. Everything runs twice. The first round warms up the Java virtual machine, which optimizes code as it runs; the second round is the fair one.

Three ways to build 50,000 elements: prepend to a List, append to a List, append to a Vector. And 10,000 lookups by position, from a List and a Vector, and 10,000 contains checks, on a List and a Set. These loops use vars deliberately: they measure, and the mutation stays inside.

{{output 05-062}}

These are real numbers from one computer. Yours will differ, but the picture will be the same. Look at round two. Prepending 50,000 elements to a List: about 2 milliseconds. Appending to a List: about 13 seconds, thousands of times slower, because every append copies the whole list. Appending to a Vector: about one and a half milliseconds.

10,000 lookups by position near the end: about one and a half seconds for the List, under a tenth of a millisecond for the Vector. And 10,000 contains checks: about two seconds for the List, which must scan, and under a millisecond for the Set, which jumps straight to the right place. The right collection can be thousands of times faster.

## How the cost grows

| Operation | List | Vector | Set, Map |
|---|---|---|---|
| add at the front | always the same | almost the same | |
| add at the end | grows with the size | almost the same | |
| read position i | grows with i | almost the same | |
| “is it in here?”, look up a key | grows with the size | grows with the size | almost the same |
| in plain words | great at the front | good everywhere | great for membership and keys |

Programmers describe this with how the cost grows as the collection grows. Constant: the same cost whatever the size. Grows with size: twice as many elements, roughly twice the time, for each operation. Do that operation in a loop, and the total grows with the square of the size, which is why appending to a list 50,000 times took 13 seconds. Membership and lookups by key are where sets and maps shine. The practical lessons: don’t append to a long List in a loop, use a Vector or a buffer; for repeated contains checks, convert to a Set first; and measure when it matters.

{{ask 05-064}}
