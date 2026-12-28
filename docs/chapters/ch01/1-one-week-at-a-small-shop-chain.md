---
chapter: 1
lesson: 1
---

# One week at a small shop chain

## A question from the managers

Let’s start with a problem. Northwind Corner Shops is a small chain with eight stores across Britain. Every night, the stores’ tills send the day’s sales to head office: about 150,000 sales a day, over a million a week. On Monday morning, the managers ask a simple question about last week: how much did each region sell, day by day? Simple to ask. But the answer is buried in a million lines of raw data, some of which are wrong. Northwind and its data are made up for this book. The problem is completely real, and solving it is what data engineers do.

## What the managers see, and what arrives

<div class="cards"><div><h4>What arrives (raw)</h4><ul><li>seven CSV files, about 7 MB each</li><li>1,050,016 lines of text</li><li>some sales sent twice</li><li>some with a missing store, a negative quantity, or a time of 25:61</li></ul></div><div><h4>What the managers need (a report)</h4><ul><li>one small table: region, revenue, number of sales</li><li>correct: no duplicates, no broken rows</li><li>on time: every Monday morning</li><li>and they must be able to trust it</li></ul></div></div>

Here’s the gap. What arrives is seven text files, one per day, about 7 megabytes each. Over a million lines. Some sales were sent twice. Some have a missing store, a negative quantity, or a time of day that doesn’t exist, like 25:61. What the managers need is one small table. Region, revenue, number of sales. Correct, on time, every week, and trustworthy. Closing that gap, reliably, at any size, is the job. At the end of this chapter, a real program does it in about a minute, and you’ll know what every step means.

## The journey of a sale

{{diagram 01-010}}

Follow one sale on its journey. Someone buys bread in Camden. The till records it. That night, it’s written into a file with all the other sales of the day, and sent to head office. A program, called a pipeline, reads the file, checks every record, removes the broken ones and the duplicates, and combines the sales with information about stores and products. It stores the clean result. And from there, the report is built. To understand that journey properly, we need to start much lower down: with what a computer is, and what a program is.
