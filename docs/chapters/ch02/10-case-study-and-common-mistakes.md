---
chapter: 2
lesson: 10
---

# Case study and common mistakes

## Case study

### Ariane 5, flight 501

<p class="key">4 June 1996: a new rocket broke up about 37 seconds after lift-off. A number was too big for its data type.</p>

Our case study is about data types, and it’s one of the most famous software failures ever. On 4 June 1996, the first Ariane 5 rocket, Europe’s new heavy launcher, left the ground in French Guiana. About 37 seconds later it veered off course and broke up. No one was hurt, but the rocket and the four scientific satellites it carried were lost. An independent inquiry board published its report six weeks later. The cause was not a broken part. It was a number that was too big for its data type, exactly the kind of overflow you saw in this chapter.

### What the inquiry found

{{diagram 02-122}}

Here’s what the inquiry found. The rocket’s guidance system reused software from Ariane 4, its predecessor, which had worked perfectly for years. Part of that software converted a value related to the rocket’s horizontal velocity from a 64-bit floating point number, like a Double, into a 16-bit signed integer, a much smaller type than even our Int, holding only up to 32,767.

Ariane 5 flew faster than Ariane 4, so the value grew larger than a 16-bit integer can hold. The conversion failed. The inertial reference system shut itself down. Its backup had shut down for the same reason moments earlier, because it ran identical software. Diagnostic data was then interpreted as flight data, and the rocket steered itself to destruction.

### Lessons for data engineers

| What happened | Lesson |
|---|---|
| a type’s range was assumed, not checked | know the range of every type you use; use Long for counts and sizes |
| reused code met new data | when the data changes, re-test old code against the new range |
| the backup had the same flaw | copies of the same logic fail together |
| a value that “couldn’t happen” happened | validate inputs; decide what happens to the impossible ones |

The lessons translate directly to data. The range of a type was assumed, not checked. Know the range of every type you use; use Long for counts, sizes and identifiers that might grow. Code that worked for years met new data, from a faster rocket. In data engineering this happens constantly: a pipeline built for one country gets a second country’s data; a table grows past 2 billion rows.

When the data changes, re-test the old code. The backup failed in the same way, because it ran the same logic. And a value that couldn’t happen, happened. Like the impossible time 25 61 in Chapter 1: validate inputs, and decide in advance what happens to impossible values.

### A clock that drifted by a third of a second

A second, sadder story, about the other trap in this chapter: decimals that computers can’t store exactly. On 25 February 1991, during the Gulf War, a Patriot air defense battery in Dhahran, Saudi Arabia, failed to intercept an incoming Scud missile. It struck a barracks, and 28 American soldiers were killed.

The United States Government Accountability Office investigated. The system counted time in tenths of a second, and converted that count to seconds by multiplying by one tenth, stored in a fixed size binary number. But, as you saw in Chapter 1, one tenth cannot be stored exactly in binary; it was cut short, by a tiny amount.

### How a tiny error became a fatal one

| Running time | Error of the clock (GAO) | Effect |
|---|---|---|
| 1 hour | tiny | nobody notices |
| 8 hours | about 0.03 seconds | it still worked |
| about 100 hours | about 0.34 seconds | the system looked in the wrong place |

A tiny error, added up every tenth of a second, for hours. The battery had been running continuously for about a hundred hours. By then, according to the GAO, its clock was off by about a third of a second, about point three four seconds. For a missile traveling at more than a kilometre per second, that’s enough for the system to look for it in the wrong place, and conclude there was nothing there.

The lesson for us is the same as with money: small representation errors are harmless once, and dangerous when accumulated over millions of operations. In data engineering, that’s sums over millions of rows. Know when a type is approximate, use exact types where exactness matters, and test long runs, not just single values.

## Common mistakes and troubleshooting

### Common mistakes in this chapter

| Mistake | What you see | What to do |
|---|---|---|
| `Double` for money | `1234.5600000000001`, or pennies missing | `BigDecimal`, created from text |
| dividing `Int`s | `7 / 2` gives 3 | make one side a `Double`: `7 / 2.0` |
| `Int` overflow | a large total becomes negative | use `Long` for big counts |
| `=` instead of `==` | an error, or a value you didn’t mean to change | `==` compares, `=` gives a value |
| forgetting the `s` | the text shows `$name` | `s"… $name …"` |
| text in single quotes | “unclosed character literal” | double quotes for text |
| changing a `val` | “reassignment to val” | usually, make a new `val` with a new name |

### Troubleshooting your setup

| You see | Likely cause | What to do |
|---|---|---|
| `java` or `sbt`: command not found | the terminal is older than the installation, or the tool is not on the PATH | open a new terminal; install again with the PATH option |
| sbt: “No Java runtime present” | the JDK is missing, or `JAVA_HOME` is wrong | install JDK 21; set `JAVA_HOME` |
| Metals never offers “Import build” | you opened the wrong folder | File → Open Folder…, the folder that contains `build.sbt` |
| Metals: “build server not responding” | the first import is still downloading, or it is stuck | wait; then F1 → “Metals: Restart build server” |
| sbt stops at “waiting for lock” | another sbt is running in this project | close the other terminal, or wait for it |
| £ shows as ? or Â£ | the encoding of the terminal | keep `-Dstdout.encoding=UTF-8` in `build.sbt` |
