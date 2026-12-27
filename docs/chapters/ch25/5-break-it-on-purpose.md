---
chapter: 25
lesson: 5
---

# Break it on purpose

## Do the tests really protect you?

{{sim mutants}}

39 tests pass. Does that mean they protect us? A test you’ve never seen fail proves nothing: it might not even be checking what you think. So we make three changes that real developers make, and watch which tests catch them. The first is a simplification that brings BUG-17 back. The second is a well-meant change to a business rule. In the third, the producer adds a column, without telling anyone.

## Change 1: “the version is enough”

{{output 25-028}}

Someone reads the window, thinks ordering by version is enough, and deletes the other two columns. It compiles, and looks cleaner.

{{output 25-029}}

The BUG-17 unit test fails: SUBMITTED did not equal APPROVED. The tie went the wrong way. The regression test passes! Why? The tie is on claim C013, which is submitted or approved, and neither status counts as paid, so the gold numbers are identical. A golden file only protects what’s in its output. And the integration test for day 2 fails, on the same claim: same version, the later update wins. Two different tests caught it; a third, on its own, would have missed it. That’s why a suite has layers.

## Change 2: approved means paid?

{{output 25-030}}

Someone decides approved claims should count as paid too, and changes gold. Maybe it’s even right; but it changes reported numbers.

{{output 25-031}}

The gold unit tests pass: their rows are paid and denied, never approved, so the change doesn’t touch them. The regression test fails: member M02 has $33.10 in November, where the approved result had nothing. Now the change can’t slip in unnoticed: either it’s a mistake, or the team agrees, regenerates the golden file, and tells the people who read gold.

## Change 3: a new column

{{output 25-032}}

A new sample file arrives, with an extra column: currency. Our pipeline reads with an explicit schema, so it would silently ignore the column, and a euro amount would be treated as dollars. The contract test fails: the header has currency at position seven, which the contract doesn’t have. That’s a conversation with the producer, not a code fix.

{{output 25-033}}

All three changes undone: ten tests in the affected suites, all passing again.

## Which test noticed what?

| Change | Unit | Integration | Regression | Contract |
|---|---|---|---|---|
| 1. order only by version | **noticed** | **noticed** | missed | |
| 2. approved counts as paid | missed | | **noticed** | |
| 3. a new column | | | | **noticed** |

The summary. The ordering bug: caught by a unit test and an integration test, missed by the regression test. The business rule change: missed by the unit tests, caught by the regression test. The new column: caught only by the contract test. No single kind of test caught everything. Each layer covers what the others can’t see. And every one of those tests was written before we needed it.
