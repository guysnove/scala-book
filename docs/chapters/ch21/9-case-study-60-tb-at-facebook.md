---
chapter: 21
lesson: 9
---

# Case study: 60 TB at Facebook

## 60 terabytes at Facebook, 2016

Facebook’s engineering blog described this in 2016. A pipeline preparing features for entity ranking ran on Hive as hundreds of smaller jobs, sharded by entity id, and took roughly three days end-to-end, with no easy way to see its progress. The team rebuilt it as a single Spark job: 60 terabytes of compressed input, and a shuffle and sort of 90 terabytes.

Along the way, a 20-terabyte test run produced so many output files that three of its ten hours went to moving them: the small files problem, at scale. The comparison they report, between the two pipeline designs: four and a half to six times less CPU, three to four times less resource reservation, about five times lower latency.

| What they changed | The effect | In this chapter |
|---|---|---|
| pieces of 2 GB when reading | 8 times fewer tasks | the size of partitions |
| more tries when a shuffle file can’t be fetched (4 → 20) | long jobs survive machines that restart | shuffle read and write |
| a sorter that spills instead of crashing | 4 → 24 tasks on each machine | spilling |
| keep the index files of the shuffle in memory | half the time to fetch | the price of a shuffle |

Their changes map onto this chapter. Partition sizing: they raised the input split size to 2 gigabytes, eight times fewer tasks. Shuffle robustness: a stage could tolerate more fetch failures, four raised to 20, and shuffle files survived node restarts. Spilling: a sorter bug made executors run out of memory instead of spilling to disk; once fixed, a host could run 24 tasks instead of four.

And shuffle cost: caching shuffle index files halved total fetch time. Several of these fixes went into Apache Spark itself, which is the version you’re using. The lesson for us: at scale, the work is in partitions, shuffles and memory, and you find it by measuring.
