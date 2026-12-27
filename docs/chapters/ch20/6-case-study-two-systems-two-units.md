---
chapter: 20
lesson: 6
---

# Case study: two systems, two units

## Mars Climate Orbiter again

You met this case in Chapter 14. Here, look at the border between two systems. On 23 September 1999, NASA’s Mars Climate Orbiter was lost as it arrived at Mars. The investigation board found the root cause: a ground software file, called Small Forces, produced thruster data in English units, pound force seconds, while the software that consumed it expected metric, newton seconds. An interface specification defined both the format and the units, but it wasn’t followed, and end-to-end testing of that software didn’t appear to have been done. The numbers flowed through without errors, and they were wrong.

| Write the contract down | Let a program check it | Test from end to end |
|---|---|---|
| types, units and meanings belong in the description, not in somebody’s head | a document that nobody follows helps nobody | the whole way, with realistic data, before it matters |

A data framework makes these boundaries explicit. The schema mapping is a contract: every target column has a declared type and expression, and the unit belongs in its name or its mapping: amount in euros, not amount. Validation at the boundary: range rules catch values off by a factor, like a payment of minus 25, or a commission of 45%, before they’re published. And end-to-end tests: run the whole lifecycle on known inputs and check the outputs, not just each module. A specification nobody checks is a comment, not a contract.
