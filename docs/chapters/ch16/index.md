---
chapter: 16
lesson: 0
---

# 16. Data Quality and Data Contracts

Three files arrive on three days. The first has a few mistakes. The second has ten times as many. In the third, a column has a new name, and nobody told you. Your pipeline should treat each of them differently, and explain why. In this chapter you build the rules, the contract and the gate that do this.
{ .lead }



## What you will be able to do

- Say what “good data” means, and measure it in seven dimensions
- Look at the data before you write rules
- Write a data contract that both people and programs can read
- Put bad rows into quarantine, with every reason
- Let a gate decide: publish, hold or reject
- Send useful warnings, and repair data honestly
- Check a new version of a contract before it breaks something

{{lessons}}
