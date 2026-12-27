---
chapter: 4
lesson: 6
---

# Case study and common mistakes

## Case study

### Mars Climate Orbiter, 23 September 1999

This case study is about what a type means; you met it briefly in Chapter 1. On 23 September 1999, after nine and a half months traveling from Earth, NASA’s Mars Climate Orbiter fired its engine to enter orbit around Mars. Contact was lost, and never regained. NASA’s Mishap Investigation Board reported in November that year. The root cause: ground software supplied by a contractor produced thruster data in pound force seconds, the English unit. The navigation software that read it expected newton seconds, the metric unit that the interface specification required. Every value was too small by a factor of 4.45.

### Two programs, one number, two meanings

{{diagram 04-081}}

The problem in one picture. One program wrote a number. The number traveled through a file, with no unit attached: just a value. The other program read the same number with a different meaning. Each small error nudged the calculated path a little. The planned approach was about 226 kilometers above Mars. The board’s later estimate was about 57 kilometers: far too low for the spacecraft to survive. Navigators had noticed signs that something was off, but the concerns weren’t resolved in time.

### Lessons for data engineers

| What happened | Lesson | In this chapter |
|---|---|---|
| a plain number crossed an interface | give important values a type, not just Double or BigDecimal | class Money, not a bare number |
| the specification said metric; the code didn’t | check data against the agreed contract, automatically | Segment.parse fails loudly |
| nothing rejected the wrong values | make invalid states impossible | private constructor + safe factory |
| warning signs weren’t acted on | treat warnings as errors | non-exhaustive match → fix it |

Lessons. A plain number crossed an interface between two teams. Give important values their own type: in our code, money is a Money, not a bare number; a segment is a Segment, not a string. A type carries its meaning with it. The specification said metric, and nothing checked the data against it.

Check data against the agreed contract automatically, and fail loudly, as `Segment.parse` does. In Part 2 you’ll do this with schemas in Spark, and in Chapter 25 with data quality checks. Nothing rejected wrong values: make invalid states impossible. And warning signs weren’t acted on in time; in code, that means treating compiler warnings, like a non exhaustive match, as errors.

## In the real world

### Spark itself is built this way

- Spark SQL’s optimizer, Catalyst, represents a query as a tree of objects
- each node is a case class: Literal(1), Attribute(“x”), Add(left, right)...
- optimization rules are pattern matches on those trees
- e.g. case Add(Literal(a), Literal(b)) → Literal(a + b)
- source: Armbrust et al., “Spark SQL: Relational Data Processing in Spark”, SIGMOD 2015

And a reassurance that this chapter matters in the real world: Spark itself is built this way. When you write a Spark SQL query, its optimizer, called Catalyst, turns the query into a tree of objects. Each node in the tree is a case class: a literal value, a column, an addition of a left and a right side. And the optimizer’s rules are pattern matches over those trees.

For example: an addition of two literal numbers can be replaced, before the query ever runs, by one literal, their sum. The design is described in the Spark SQL paper from 2015 listed in your references. Case classes, sealed hierarchies and pattern matching aren’t academic features: they’re how one of the most widely used data engines in the world is written.

## Common mistakes and troubleshooting

### Common mistakes in this chapter

| Mistake | What you see | What to do |
|---|---|---|
| a public `var` for important state | anything can change it; the bug shows up far away | `private var`, and methods that check |
| a subclass of a sealed trait in another file | “illegal inheritance from sealed trait” | put it in the same file |
| ignoring “match may not be exhaustive” | a `MatchError` at run time | add the case; treat warnings as errors |
| comparing objects of a plain class with `==` | `false` for objects that look equal | a case class for data |
| deep inheritance to use code again | a change in the parent breaks the children | composition, with traits |
| forgetting `override` | “needs override modifier” | write `override` |

### Troubleshooting

| You see | Likely cause | What to do |
|---|---|---|
| `not found: type Customer` | the package line or an import is missing | the same `package bank`, or `import bank._` |
| `value balance is not a member of …` | the field isn’t a `val`, or it is private | add `val`, or use the public method |
| `class X needs to be abstract, since method … is not defined` | an abstract member has no body | write every abstract member |
| Metals shows old errors after a repair | the build hasn’t been compiled again yet | save; or F1 → “Metals: Restart build server” |

And troubleshooting. Not found, type Customer: the file is missing the package line, or an import. Value balance is not a member: the constructor parameter isn’t a val, or the field is private. Class needs to be abstract, since a method is not defined: you extended a trait or abstract class and forgot to implement one of its abstract members; the message names it. And if Metals still shows errors you’ve already fixed, save, and if necessary restart the build server.
