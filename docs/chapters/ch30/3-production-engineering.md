---
chapter: 30
lesson: 3
---

# Production engineering

## 64 tests on every change

{{output 30-015}}

64 tests run on every change: the rules of the pipeline from Chapter 25, governance from Chapter 27, monitoring from Chapter 29, and the tests of this chapter. (This run is from December 2026. Later, `WholePlatformSpec` was added: seven tests that run the steps together on real Delta tables, and break something on purpose. Now, with one more test for the policy, there are 72.)

## The new tests of this chapter

{{output 30-016}}

Each test is one sentence about what the program does. File names map to sources and days. Validation rejects an empty file, a wrong header, and a gzip file that was cut off, with the reason. A file that is sent again is a duplicate. Both readers produce one bronze shape. The plan history finds new and changed members. And the point-in-time join prices each claim by the right plan, with a broadcast join, checked in the plan itself. Two of these tests caught real bugs while we built them. One: an impossible date, month 13, threw a parsing error instead of our clear message.

## The policy found a mistake

{{output 30-017}}

The other bug was found by the policy of Chapter 27. The new tables with member plans were first marked as `internal`. But they contain member IDs, and the policy’s rules say a table with a sensitive column must be restricted. The build failed until they were. Governance as code catches the mistakes people make when they’re busy.

## Prepare each environment

{{output 30-018}}

Each environment was prepared as code, by the identity that owns the tables: the new tables, one new pair of bronze columns, and read access to the secret for the pipeline’s identity. In QA, one statement failed: permission denied on the bronze table.

## The wrong owner

{{output 30-019}}

In QA, six tables were owned by the CI identity, not by the platform. They had been created by QA’s very first automatic run in Chapter 28. The policy says the platform owns every table; this was drift nobody had noticed. Fixed by transferring ownership, as the current owner, and the setup then passed.

## Version 2.0.0, in dev and QA

{{output 30-020}}

Version 2.0.0, pushed to GitHub: built and tested, deployed to dev with all seven deployment checks, then to QA. The CI pipeline from Chapter 28, unchanged, now with the code of this chapter.
