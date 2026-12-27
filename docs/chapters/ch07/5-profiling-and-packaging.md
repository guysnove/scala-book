---
chapter: 7
lesson: 5
---

# Profiling and packaging

## Profiling fundamentals

### Measure before you improve

| Step | Tool here |
|---|---|
| 1. Make the problem big enough to measure | `Generate`: 200,000 invented transactions |
| 2. Record what the program does | Java Flight Recorder: `-XX:StartFlightRecording` |
| 3. Look at where the time goes | `jfr view hot-methods`, `jfr view gc` |
| 4. Change one thing, and measure again | keep the change only if the numbers improve |

Profiling means measuring where a program spends its time and memory, instead of guessing. First, make the problem big enough to measure: our generator writes 200,000 synthetic transactions. Then record: Java Flight Recorder is built into the JVM, and samples what every thread is doing, with very little overhead. Then look at the results, and only then change one thing at a time, and measure again.

{{output 07-058}}

{{output 07-059}}

The packaged application runs with Flight Recorder switched on, and with another input file given on the command line. 199,996 transactions are accepted, four rejected; and the whole run finishes in about 3.3 seconds.

### Where the time went

{{output 07-060}}

`jfr view hot-methods` lists the methods that were most often running when the recorder took a sample. Read it with care: the counts are small, because the whole run lasted about three seconds. At the top, with five samples, the sort key lambda for `largestPayments`: sorting 200,000 payments just to keep three. The rest is spread thinly: string comparisons, `BigDecimal` arithmetic, Scala’s sets, upper casing in the parser.

### Memory

{{output 07-061}}

`jfr view gc` lists each garbage collection, with the memory in use before and after, and the length of the pause. The heap grows to over a hundred megabytes, because the program holds every line, every transaction and every result in memory at once, as Lists.

### The honest conclusion

{{output 07-062}}

For 200,000 transactions, the application takes a few seconds, and that’s fine for a monthly job. While this chapter was written, the full sort in `largestPayments` was replaced by a single pass, and measured again. It made no measurable difference, so the simpler code stayed. That’s the discipline: measure, change, measure, and keep only what helps. And the bigger lesson: everything is held in one machine’s memory. At a hundred million transactions, no amount of tuning saves this design. That’s the problem Spark solves, by spreading data and work across many machines: the subject of Part 2.

## Packaging a JAR

### One file with everything inside

{{output 07-063}}

`sbt app/assembly` compiles everything, runs nothing else, and builds one fat JAR: our code, core, and every library, in a single file of about 11 megabytes, ready to copy to any machine with Java.

{{output 07-064}}

A JAR is a zip file. Inside: our Main class, the `application.conf` and `logback.xml` from resources, and the library classes, like Typesafe Config’s: thousands of files in total.

{{output 07-065}}

`java -jar` and the name of the file: no sbt needed. The same run as before, and exit code zero.

{{output 07-066}}

The same JAR, with a stricter rejection limit set on the command line: 5%. Now 14% is too many: exit code two.

{{output 07-067}}

And an environment variable pointing at a file that doesn’t exist: the failure is logged with its reason, and exit code one. Three outcomes, three exit codes, from one artifact, controlled entirely by configuration.
